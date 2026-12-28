package com.victor.victorcria.novo.core;
import android.app.*;
import android.content.Context;
import android.os.*;
import android.view.*;
/** Perfil adaptativo do aparelho (1.44), segmentado e ligado a rede
 *  de acao. Referencia: POCO M6 Pro 4G — Helio G99 Ultra (2x Cortex-
 *  A76 + 6x Cortex-A55, Mali-G57 MC2), AMOLED 6,67" 1080x2400 a
 *  120Hz, 8/12GB LPDDR4X, UFS 2.2, 5000mAh, HyperOS. O app tira o
 *  melhor dele sem forcar o que custa bateria/calor:
 *  - tela: pede o modo de maior taxa na MESMA resolucao (120Hz no
 *    POCO) em uso normal; em economia de bateria ou termico alto
 *    desce p/ 60Hz e volta sozinho quando a folga retorna;
 *  - trabalho: lanes dimensionadas pelos nucleos reais, deixando
 *    nucleo grande livre p/ UI/render (decode nao disputa com o
 *    dedo); UFS 2.2 = escrita pesada serializada na lane heavy;
 *  - cache de bitmaps pela RAM/classe de memoria reais, com teto
 *    que nao estoura o heap, encolhendo sob economia/termico/trim.
 *  Aparelho desconhecido cai no comportamento generico anterior. */
public final class DeviceProfile{
 private DeviceProfile(){}
 private static volatile boolean ready=false,pocoM6Pro4g=false,lowRam=false;
 private static volatile int cores=4,memoryClassMb=256,largeMemoryClassMb=512;
 private static volatile long totalRamMb=0;
 private static volatile float maxRefresh=60f;
 private static volatile int appliedModeId=-1;
 private static volatile float appliedRefresh=0f;

 public static synchronized void init(Context c){
  if(ready||c==null)return;ready=true;
  Context app=c.getApplicationContext();
  cores=Math.max(1,Runtime.getRuntime().availableProcessors());
  String model=(Build.MANUFACTURER+" "+Build.MODEL+" "+Build.DEVICE+" "
   +Build.BOARD+" "+Build.HARDWARE).toLowerCase(java.util.Locale.ROOT);
  String soc="";
  if(Build.VERSION.SDK_INT>=31&&Build.SOC_MODEL!=null)
   soc=Build.SOC_MODEL.toLowerCase(java.util.Locale.ROOT);
  // POCO M6 Pro 4G: nome/codigos do modelo ou Helio G99 (MT6789).
  pocoM6Pro4g=model.contains("m6 pro")||model.contains("2311drn14")
   ||model.contains("mt6789")||soc.contains("mt6789")
   ||soc.contains("helio g99")||model.contains("helio g99");
  try{ActivityManager am=(ActivityManager)app.getSystemService(
    Context.ACTIVITY_SERVICE);
   if(am!=null){memoryClassMb=Math.max(64,am.getMemoryClass());
    largeMemoryClassMb=Math.max(memoryClassMb,am.getLargeMemoryClass());
    lowRam=am.isLowRamDevice();
    ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();
    am.getMemoryInfo(mi);totalRamMb=mi.totalMem/(1024*1024);}}
  catch(Exception ignored){}
  maxRefresh=bestRefresh(app);
 }
 public static boolean isPocoM6Pro4g(){return pocoM6Pro4g;}
 public static int cores(){return cores;}
 public static long totalRamMb(){return totalRamMb;}
 public static float maxRefresh(){return maxRefresh;}
 public static float appliedRefresh(){return appliedRefresh;}

 private static Display displayOf(Context c){
  try{
   if(c instanceof Activity&&Build.VERSION.SDK_INT>=30){
    Display d=((Activity)c).getDisplay();if(d!=null)return d;}
   WindowManager wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);
   return wm==null?null:wm.getDefaultDisplay();
  }catch(Exception ignored){return null;}
 }
 private static float bestRefresh(Context c){
  Display d=displayOf(c);if(d==null)return 60f;
  float best=60f;
  try{for(Display.Mode m:d.getSupportedModes())
   best=Math.max(best,m.getRefreshRate());}
  catch(Exception ignored){}
  return best;
 }
 /** Taxa alvo agora: cheia (120Hz no POCO) com folga; 60Hz em
  *  economia de bateria ou termico moderado p/ cima — fluidez onde
  *  importa (gesto/rolagem), sem drenar nem esquentar a toa. */
 static float targetRefresh(Context c){
  try{PowerManager pm=(PowerManager)c.getSystemService(
    Context.POWER_SERVICE);
   if(pm!=null&&(pm.isPowerSaveMode()
    ||(Build.VERSION.SDK_INT>=29
     &&pm.getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_MODERATE)))
    return 60f;}
  catch(Exception ignored){}
  return Math.min(120f,maxRefresh);
 }
 /** Aplica o modo de tela: maior taxa ate o alvo, sempre na mesma
  *  resolucao fisica (nunca troca 1080x2400 por resolucao menor).
  *  Idempotente: so mexe na janela quando o modo muda. */
 public static void applyDisplay(Activity a){
  if(a==null)return;init(a);
  Display d=displayOf(a);if(d==null)return;
  Display.Mode cur=null;
  try{cur=d.getMode();}catch(Exception ignored){}
  if(cur==null)return;
  float target=targetRefresh(a);
  Display.Mode best=null;
  try{for(Display.Mode m:d.getSupportedModes()){
   if(m.getPhysicalWidth()!=cur.getPhysicalWidth()
    ||m.getPhysicalHeight()!=cur.getPhysicalHeight())continue;
   if(m.getRefreshRate()>target+0.5f)continue;
   if(best==null||m.getRefreshRate()>best.getRefreshRate())best=m;}}
  catch(Exception ignored){}
  if(best==null)return;
  appliedRefresh=best.getRefreshRate();
  if(best.getModeId()==appliedModeId
   &&cur.getModeId()==best.getModeId())return;
  appliedModeId=best.getModeId();
  Window w=a.getWindow();if(w==null)return;
  WindowManager.LayoutParams lp=w.getAttributes();
  lp.preferredDisplayModeId=best.getModeId();
  if(Build.VERSION.SDK_INT>=30)lp.preferredRefreshRate=best.getRefreshRate();
  w.setAttributes(lp);
 }
 /** Lanes pelo aparelho: no Helio G99 Ultra (2 grandes + 6
  *  eficientes) 2 interativas + 2 de decode/io + 1 pesada deixam
  *  nucleo grande p/ UI e GPU; aparelho fraco encolhe, forte
  *  mantem o teto de 6 threads do app inteiro. */
 static int[] laneSizes(){ // interactive, io, heavy
  if(lowRam||cores<=4)return new int[]{1,2,1};
  if(pocoM6Pro4g)return new int[]{2,2,1};
  return new int[]{2,3,1};
 }
 /** Fracao da classe de memoria p/ cache de bitmaps: POCO com
  *  8/12GB aguenta mais cache (miniatura nao redecodifica a toa),
  *  com teto absoluto p/ nao pressionar o heap nem o GC. */
 static long bitmapBudget(long baseBytes,boolean powerSave,int thermal,
   boolean trimLow){
  double f=lowRam?0.10:(pocoM6Pro4g&&totalRamMb>=7000?0.22:0.18);
  if(trimLow)f*=0.6;
  if(powerSave)f*=0.8;
  if(thermal>=3)f*=0.75; // esquentando: menos decode/cache novo
  long cap=pocoM6Pro4g?96L*1024*1024:128L*1024*1024;
  return Math.max(12L*1024*1024,Math.min(cap,(long)(baseBytes*f)));
 }
 /** Miniatura no tamanho da celula real da tela 1080p (~320px):
  *  decodificar maior que a celula so gasta memoria/banda UFS. */
 static int thumbCap(int wanted,boolean constrained){
  if(constrained)return Math.min(wanted,320);
  if(pocoM6Pro4g)return Math.min(wanted,384);
  return wanted;
 }
 public static String summary(){
  String name=pocoM6Pro4g?"POCO M6 Pro 4G (Helio G99 Ultra)"
   :(Build.MANUFACTURER+" "+Build.MODEL);
  return name+" · "+cores+" núcleos"
   +(totalRamMb>0?" · "+Math.round(totalRamMb/1024f)+"GB RAM":"")
   +" · tela "+Math.round(appliedRefresh>0?appliedRefresh:maxRefresh)
   +"/"+Math.round(maxRefresh)+"Hz"
   +" · classe de memória "+memoryClassMb+"MB";
 }
}
