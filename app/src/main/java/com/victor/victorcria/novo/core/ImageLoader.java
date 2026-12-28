package com.victor.victorcria.novo.core;
/** Carregador único de imagens: coalescência, prioridade, caches e hi-res da prancheta. */
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Choreographer;
import android.view.View;
import android.widget.ImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Consumer;
/**
 * Carregador unico de imagens da rede de acao (1.61: fila por
 * VISIBILIDADE p/ todas as paginas/funcoes).
 *
 * Antes era FIFO: abrir Pastas/Livros/selecao enfileirava TODAS as
 * miniaturas na ordem da lista nas 2 threads da lane; rolando rapido
 * (ou voltando a posicao guardada no fundo da lista), a tela esperava
 * centenas de decodes fora da tela e as visiveis chegavam duras, em
 * rajada, com a vista em alfa 0 ate la. Agora:
 * - fila propria limitada (2 decodes por vez, na lane IO da rede):
 *   a cada vaga livre escolhe o pedido cuja vista esta NA TELA e mais
 *   perto do centro; fora da tela e tela escondida esperam atras.
 *   Rolar reordena a fila sozinho, sem cancelar o que ja decodifica.
 * - coalesce de verdade: N pedidos da mesma imagem/tamanho = 1 decode,
 *   todos avisados (espera com referencia FORTE ate entregar — antes
 *   a referencia fraca do callback podia sumir e a imagem nunca vir).
 * - cache de memoria LRU por bytes + cache em DISCO da miniatura
 *   (files/thumb-cache, chave caminho@mtime:tamanho:tamanho pedido):
 *   reabrir o app/pagina nao redecodifica o original grande.
 * - entrega em lote por quadro (max 6/frame) com crossfade do
 *   DESENHO sobre um placeholder discreto: nunca alfa 0 da vista
 *   inteira nem troca seca; vista fora da tela recebe pronta, sem fade.
 * - chave com mtime/tamanho: girar/editar troca a miniatura.
 */
public final class ImageLoader{
 private ImageLoader(){}
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 /** 1.82: imagem grande de exibicao (capa do Perfil/Inicial,
  *  imagem inferior e previas delas em Temas) pede este tamanho
  *  pelo caminho hi-res: sem teto de miniatura (384px no POCO)
  *  e sem cache em disco recomprimido. 2560 cobre a largura de
  *  1080 e a altura da capa estendida no POCO mesmo com foto
  *  paisagem recortada (CENTER_CROP), com bitmap tipico de
  *  ~15MB no maximo em paisagem/retrato. */
 public static final int DISPLAY_MAX=2560;
 /** Foto de perfil (Inicial, Perfil e previa em Temas): mesmo
  *  pedido nos tres lugares p/ compartilhar cache, acima do
  *  maior tamanho exibido (420px) sem gastar memoria a toa. */
 public static final int PROFILE_MAX=768;
 private static final int MAX_ACTIVE=2;      // decodes simultaneos
 private static final int DELIVER_PER_FRAME=6;
 private static final long DISK_CAP_BYTES=64L*1024*1024;
 private static final int DISK_CAP_FILES=700;
 private static volatile Context appCtx;
 private static final LruCache<String,Bitmap> CACHE=
  new LruCache<String,Bitmap>((int)Math.max(8*1024*1024,
   ActionNet.bitmapBudgetBytes()/2)){
   protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 static{ActionNet.registerCache("images",level->{
  if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
   CACHE.evictAll();
  else CACHE.trimToSize(CACHE.maxSize()/2);});}
 public static void init(Context c){
  if(c!=null)appCtx=c.getApplicationContext();}
 static class Waiter{
  final Consumer<Bitmap> done;               // forte ate entregar
  final WeakReference<View> target;         // vista p/ prioridade
  Waiter(Consumer<Bitmap> d,View t){
   done=d;target=t==null?null:new WeakReference<>(t);}}
 static class Request{
  final String key,path;final int wanted;final long seq;final boolean hi;
  final List<Waiter> waiters=new ArrayList<>();
  Request(String k,String p,int w,long s,boolean h){key=k;path=p;wanted=w;seq=s;hi=h;}}
 private static final Map<String,Request> PENDING=new LinkedHashMap<>();
 private static int active=0;private static long nextSeq=0;
 private static final List<Runnable> DELIVERY=new ArrayList<>();
 private static boolean deliveryQueued=false;
 private static final Map<View,ValueAnimator> FADES=new WeakHashMap<>();

 public static String key(String path,int max){
  File f=new File(path==null?"":path);
  return path+"@"+f.lastModified()+":"+f.length()+":"+max;}
 public static Bitmap cached(String path,int max){
  if(path==null||path.isEmpty())return null;
  return CACHE.get(key(path,ActionNet.thumbMax(max)));}
 /** 1.73: alta resolucao p/ prancheta/zoom. NAO passa pelo teto de
  *  miniatura do aparelho (thumbCap: 384px no POCO) — era ele que
  *  pixelava a prancheta: pedia 1080, recebia 384 e esticava no
  *  zoom. Tambem nao le/grava o cache em disco de miniatura
  *  (JPEG 82 + RGB_565 recomprimia e lavava a imagem): decode
  *  direto do original, so cache de memoria por bytes. */
 public static Bitmap cachedHiRes(String path,int max){
  if(path==null||path.isEmpty())return null;
  return CACHE.get(key(path,hiWanted(max)));}
 static int hiWanted(int max){return Math.max(64,Math.min(4096,max));}
 public static void load(String path,int max,Consumer<Bitmap> done){
  loadFor(null,path,max,done);}
 /** Pedido amarrado a uma vista: a prioridade segue a vista na tela. */
 public static void loadFor(View target,String path,int max,
   Consumer<Bitmap> done){loadInternal(target,path,max,done,false);}
 /** Como loadFor, mas em alta resolucao (ver cachedHiRes). */
 public static void loadHiResFor(View target,String path,int max,
   Consumer<Bitmap> done){loadInternal(target,path,max,done,true);}
 private static void loadInternal(View target,String path,int max,
   Consumer<Bitmap> done,boolean hi){
  if(path==null||path.isEmpty()||done==null)return;
  int wanted=hi?hiWanted(max):ActionNet.thumbMax(max);
  String k=key(path,wanted);
  Bitmap hit=CACHE.get(k);
  if(hit!=null){done.accept(hit);return;}
  synchronized(PENDING){
   Request r=PENDING.get(k);
   if(r==null&&hi){
    // 1.74: pedido hi-res novo da mesma imagem substitui o pendente
    // menor (faixa velha do zoom nao fica na fila decodificando a
    // toa) e reaproveita um pendente maior se ja houver.
    List<Waiter> carried=new ArrayList<>();
    Iterator<Request> it=PENDING.values().iterator();
    while(it.hasNext()){Request o=it.next();
     if(o.hi&&o.path.equals(path)){
      if(o.wanted>=wanted){r=o;break;}
      carried.addAll(o.waiters);it.remove();}}
    if(r==null){r=new Request(k,path,wanted,nextSeq++,hi);
     r.waiters.addAll(carried);PENDING.put(k,r);}}
   if(r==null){r=new Request(k,path,wanted,nextSeq++,hi);PENDING.put(k,r);}
   r.waiters.add(new Waiter(done,target));}
  pump();}
 /** Vaga livre: entra o pedido mais visivel agora (recalculado a cada
  *  vaga, entao a rolagem reordena a fila sem trabalho extra). */
 private static void pump(){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   MAIN.post(ImageLoader::pump);return;}
  while(true){
   Request next=null;
   synchronized(PENDING){
    if(active>=MAX_ACTIVE||PENDING.isEmpty())return;
    double best=Double.MAX_VALUE;
    for(Request r:PENDING.values()){
     if(!eligible(r))continue; // tela escondida espera voltar
     double s=score(r);
     if(s<best){best=s;next=r;}}
    if(next==null)return;
    PENDING.remove(next.key);active++;}
   final Request job=next;
   // Lane IO da rede; chave unica por pedido ja coalescido aqui.
   ActionNet.io(null,()->runJob(job));}}
 /** Elegivel: algum pedido sem vista ou com vista mostrada. Pedido
  *  so de tela escondida (pagina retida embaixo do menu) nao gasta
  *  decode/bateria ate ela voltar (wake na apresentacao). */
 private static boolean eligible(Request r){
  for(Waiter w:r.waiters){
   if(w.target==null)return true;
   View v=w.target.get();
   if(v!=null&&v.isShown())return true;}
  return false;}
 /** Pagina voltou a tela: retoma a fila pelo que esta visivel. */
 public static void wake(){pump();}
 /** Menor = mais urgente: na tela perto do centro, depois perto da
  *  tela, depois fora da tela, por ultimo tela escondida/sem vista. */
 private static double score(Request r){
  double best=900000+r.seq; // sem vista: ordem de chegada, atras
  Rect vis=new Rect();int[] loc=new int[2];
  for(Waiter w:r.waiters){
   View v=w.target==null?null:w.target.get();
   if(v==null)continue;
   if(!v.isShown()){best=Math.min(best,600000+r.seq);continue;}
   v.getLocationOnScreen(loc);
   int cx=loc[0]+v.getWidth()/2,cy=loc[1]+v.getHeight()/2;
   int sw=v.getResources().getDisplayMetrics().widthPixels;
   int sh=v.getResources().getDisplayMetrics().heightPixels;
   double dist=Math.hypot(cx-sw/2.0,cy-sh/2.0);
   boolean onScreen=v.getGlobalVisibleRect(vis)&&vis.width()>0
    &&vis.height()>0;
   double s=onScreen?dist:10000+dist;
   if(s<best)best=s;}
  return best;}
 private static void runJob(Request job){
  Bitmap bmp=null;boolean fromDisk=false;
  try{
   if(!job.hi){bmp=readDisk(job.key);if(bmp!=null)fromDisk=true;}
   if(bmp==null)bmp=Ui.load(job.path,job.wanted);
  }catch(Throwable ignored){}
  // Bitmap gigante (prancheta) nao entra no LRU compartilhado:
  // expulsava todas as miniaturas/vizinhas (piscar da 1.73); quem
  // segura ele e a propria prancheta, com referencia forte.
  // 1.82: hi-res de exibicao (capa/inferior, ate ~15MB) PRECISA
  // entrar, senao cada retorno/reconstrucao redecodifica e a
  // capa pisca no placeholder; teto de 20MB e 2/3 do cache
  // mantem o gigante da prancheta fora e o LRU limitado.
  int admit=job.hi?Math.min(20*1024*1024,CACHE.maxSize()*2/3)
   :CACHE.maxSize()/3;
  if(bmp!=null&&bmp.getByteCount()<=admit)
   CACHE.put(job.key,bmp);
  final Bitmap out=bmp;
  MAIN.post(()->{
   synchronized(PENDING){active=Math.max(0,active-1);}
   for(Waiter w:job.waiters)
    enqueueDelivery(()->{try{w.done.accept(out);}catch(Throwable ignored){}});
   pump();});
  // Grava a miniatura em disco DEPOIS de entregar e liberar a vaga:
  // a escrita nao segura a fila nem atrasa quem esta na tela.
  if(out!=null&&!fromDisk&&!job.hi&&job.wanted<=900)
   ActionNet.heavy("thumbcache:"+job.key,()->writeDisk(job.key,out));}
 /** Entrega agrupada por quadro: rajada de decodes nao vira rajada
  *  de invalidates/fades no mesmo frame (a "chegada dura"). */
 public static void deliverBatched(Runnable r){enqueueDelivery(r);}
 private static void enqueueDelivery(Runnable r){
  synchronized(DELIVERY){DELIVERY.add(r);
   if(deliveryQueued)return;deliveryQueued=true;}
  scheduleDelivery();}
 private static void scheduleDelivery(){
  Choreographer.getInstance().postFrameCallback(t->{
   List<Runnable> batch=new ArrayList<>();
   synchronized(DELIVERY){
    int n=Math.min(DELIVER_PER_FRAME,DELIVERY.size());
    for(int i=0;i<n;i++)batch.add(DELIVERY.remove(0));
    deliveryQueued=!DELIVERY.isEmpty();}
   for(Runnable x:batch)x.run();
   if(deliveryQueued)scheduleDelivery();});}
 /** Poe a imagem na view com crossfade sobre placeholder discreto,
  *  sem segurar a tela: se a view saiu ou trocou de imagem no meio,
  *  o resultado e descartado. Vista fora da tela: pronta, sem fade. */
 public static void into(ImageView iv,String path,int max){
  if(iv==null)return;
  final Object token=new Object();iv.setTag(token);
  cancelFade(iv);
  Bitmap hit=cached(path,max);
  if(hit!=null){iv.setAlpha(1f);iv.setImageBitmap(hit);return;}
  iv.setAlpha(1f);
  if(iv.getBackground()==null)
   iv.setBackground(new ColorDrawable(Color.argb(26,128,128,128)));
  WeakReference<ImageView> ref=new WeakReference<>(iv);
  loadFor(iv,path,max,bmp->{ImageView v=ref.get();
   if(v==null||v.getTag()!=token)return;
   if(bmp==null){ // sem tile invisivel esperando para sempre
    v.setImageDrawable(null);
    v.setBackgroundColor(Color.TRANSPARENT);return;}
   v.setImageBitmap(bmp);
   Drawable d=v.getDrawable();
   Rect vis=new Rect();
   boolean onScreen=v.isShown()&&v.getGlobalVisibleRect(vis)
    &&vis.width()>0&&vis.height()>0;
   if(d==null||!onScreen){if(d!=null)d.setAlpha(255);return;}
   d.setAlpha(0);
   ValueAnimator a=Motion.alphaAnimator(
    an->{Drawable dd=v.getDrawable();
     if(dd!=null&&v.getTag()==token)
      dd.setAlpha(Math.round(255f*(Float)an.getAnimatedValue()));});
   synchronized(FADES){FADES.put(v,a);}
   a.start();});}
 private static void cancelFade(View v){
  ValueAnimator a;
  synchronized(FADES){a=FADES.remove(v);}
  if(a!=null)a.cancel();}
 // ---- cache em disco da miniatura ----
 private static File diskDir(){
  Context c=appCtx;if(c==null)return null;
  File d=new File(c.getFilesDir(),"thumb-cache");d.mkdirs();return d;}
 private static String hash(String key){
  try{MessageDigest md=MessageDigest.getInstance("SHA-256");
   byte[] h=md.digest(key.getBytes("UTF-8"));
   StringBuilder b=new StringBuilder();
   for(byte x:h)b.append(String.format("%02x",x));
   return b.toString();}
  catch(Exception e){return Integer.toHexString(key.hashCode());}}
 private static Bitmap readDisk(String key){
  File dir=diskDir();if(dir==null)return null;
  String name=hash(key);
  for(String ext:new String[]{".jpg",".png"}){
   File f=new File(dir,name+ext);
   if(!f.exists()||f.length()==0)continue;
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inPreferredConfig=Bitmap.Config.RGB_565;
   Bitmap b=BitmapFactory.decodeFile(f.getAbsolutePath(),o);
   if(b!=null){
    if(System.currentTimeMillis()-f.lastModified()>86400000L)
     f.setLastModified(System.currentTimeMillis()); // LRU grosseiro
    return b;}
   f.delete();} // corrompido nao fica tentando
  return null;}
 private static int writesSincePrune=0;
 private static void writeDisk(String key,Bitmap bmp){
  File dir=diskDir();if(dir==null||bmp==null||bmp.isRecycled())return;
  boolean alpha=bmp.hasAlpha();
  File out=new File(dir,hash(key)+(alpha?".png":".jpg"));
  if(out.exists())return;
  File tmp=new File(dir,out.getName()+"."+System.nanoTime()+".tmp");
  try{
   FileOutputStream os=new FileOutputStream(tmp);
   bmp.compress(alpha?Bitmap.CompressFormat.PNG
     :Bitmap.CompressFormat.JPEG,alpha?100:82,os);
   os.close();
   if(!tmp.renameTo(out))tmp.delete();
  }catch(Exception e){tmp.delete();}
  synchronized(ImageLoader.class){
   if(++writesSincePrune>=50){writesSincePrune=0;pruneDisk(dir);}}}
 private static void pruneDisk(File dir){
  try{
   File[] files=dir.listFiles();
   if(files==null)return;
   long total=0;List<File> imgs=new ArrayList<>();
   for(File f:files){
    if(f.getName().endsWith(".tmp")){
     if(System.currentTimeMillis()-f.lastModified()>3600000L)f.delete();
     continue;}
    imgs.add(f);total+=f.length();}
   if(imgs.size()<=DISK_CAP_FILES&&total<=DISK_CAP_BYTES)return;
   imgs.sort(Comparator.comparingLong(File::lastModified));
   int count=imgs.size();
   for(File f:imgs){
    if(count<=DISK_CAP_FILES&&total<=DISK_CAP_BYTES)break;
    total-=f.length();count--;f.delete();}
  }catch(Exception ignored){}}
 /** Imagem editada/girada/apagada: tira do cache de memoria (a de
  *  disco orfa sai na poda; mtime novo ja gera chave nova). */
 public static void invalidate(String path){
  if(path==null)return;
  for(String k:new ArrayList<>(CACHE.snapshot().keySet()))
   if(k.startsWith(path+"@"))CACHE.remove(k);}
 public static void clear(){
  CACHE.evictAll();
  ActionNet.io("thumbcache:clear",()->{
   File dir=diskDir();if(dir==null)return;
   File[] files=dir.listFiles();
   if(files!=null)for(File f:files)f.delete();});}
}
