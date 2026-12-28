package com.victor.victorcria.novo.board;
import android.graphics.*;import android.os.*;import android.util.LruCache;
import android.view.*;import com.victor.victorcria.novo.core.*;import java.util.*;
import java.util.concurrent.*;
/** Prancheta (canvas) com o comportamento do VICTOR CRIA adaptado:
 *  um dedo arrastando uma imagem move so ela; um dedo no vazio passeia
 *  pelo quadro; pinca 1:1 com os dedos (zoom no foco + passeio pelo
 *  meio, numa conta so, sem salto); inercia suave ao soltar (quadro e
 *  imagem); toque seleciona (alca ⤡ no canto redimensiona so ela);
 *  toque duplo abre notas; segurar abre opcoes (notas/camadas/...);
 *  modo conectar liga duas imagens. Miniaturas decodificam fora da UI
 *  com cache limitado e so o que esta na tela e desenhado, entao
 *  prancheta grande (ate 800) nao trava nem estoura memoria.
 *  Posicoes/camera/conexoes/ids persistem nas mesmas chaves de antes
 *  (board:/boardpos:/boardcam:/boardids:/boardconn:) — dados intactos. */
public class BoardView extends View{
 public interface Listener{
  void onSelectionChanged(int index);
  void onItemOptions(int index);
  void onOpenNotes(int index);
  void onConnectChanged(boolean on);
 }
 static final int MAX_ITEMS=800;
 static final float MIN_ZOOM=0.12f,MAX_ZOOM=6f,TOUCH_SLOP=14f;
 static final ExecutorService DECODE=com.victor.victorcria.novo.core.ActionNet.executor(com.victor.victorcria.novo.core.ActionNet.Lane.IO);
 static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>((int)Math.max(8*1024*1024,ActionNet.bitmapBudgetBytes()/2)){
  protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 static{ActionNet.registerCache("board",level->{
   if(level>=80)CACHE.evictAll();else CACHE.trimToSize(CACHE.maxSize()/2);});}
 final Host h;final String name;Listener listener;
 List<String> imgs;List<String> ids;List<String> conn;
 final List<float[]> pos=new ArrayList<>(); // x,y,w,h(0=proporcional)
 final Map<String,Float> aspects=new HashMap<>(); // path -> h/w
 final Set<String> loading=new HashSet<>();
 // 1.74: bitmap JA MOSTRADO de cada imagem, referencia forte fora
 // do LRU compartilhado. Na 1.73 o zoom trocava de faixa a cada
 // movimento, disparava decode novo e o cache (com bitmaps de
 // 2048-3200px) expulsava a imagem vizinha: ela sumia p/
 // placeholder e voltava quando o decode chegava = piscar.
 // Agora, como numa galeria: o que ja esta na tela NUNCA some;
 // a resolucao so sobe em segundo plano, com o gesto assentado,
 // e a troca e atomica (so entra bitmap maior que o atual).
 final LinkedHashMap<String,Bitmap> shown=
  new LinkedHashMap<>(16,0.75f,true);
 final Map<String,Integer> shownBucket=new HashMap<>();
 final Map<String,Object[]> visibleNeed=new HashMap<>(); // chave->{path,bucket}
 final Handler settleHandler=new Handler(Looper.getMainLooper());
 final Runnable settleRun=()->upgradeVisible();
 float panX=0,panY=0,zoom=1,fade=0f;
 int selected=-1;boolean connectMode=false;int connectFirst=-1;
 String connectFirstId=null; // id acompanha o item em remover/camada
 // carimbo mtime/tamanho por caminho p/ chave do cache de miniaturas
 static final Map<String,String> STAMPS=new HashMap<>();
 final Set<String> stampChecked=new HashSet<>();
 // gesto de um dedo: 0 nada, 1 imagem, 2 passeio, 3 alca
 int dragMode=0,drag=-1;float lastX,lastY,downX,downY;long downTime;
 boolean moved=false,longFired=false;
 int lastTap=-1;long lastTapTime=0;
 VelocityTracker velocity;
 final Handler holdHandler=new Handler(Looper.getMainLooper());
 final Runnable holdRun=()->{
  if(dragMode!=1||drag<0||moved)return;
  longFired=true;dragMode=0;
  performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  if(listener!=null)listener.onItemOptions(drag);};
 // pinca: dedos acompanhados por id, re-ancora sem salto
 boolean pinching=false;int pinchId0=-1,pinchId1=-1;
 float pinchMidX,pinchMidY,pinchSpan,pinchStartZoom,pinchPanDist;
 // inercia (quadro ou imagem) com desaceleracao suave
 android.animation.ValueAnimator inertia,fadeAnim;
 final Paint bmpPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Paint linePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Paint selPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Paint handlePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Paint textPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final RectF tmpRect=new RectF();

 public BoardView(Host h,String name,Listener listener){
  super(h.activity());this.h=h;this.name=name;this.listener=listener;
  setFocusable(true);
  reload();
  String cam=h.store().s("boardcam:"+name,"");
  if(!cam.isEmpty())try{String[]a=cam.split(",");
   // NaN/Infinity guardados nao podem envenenar a camera p/ sempre
   zoom=clamp(finite(Float.parseFloat(a[0]),1),MIN_ZOOM,MAX_ZOOM);
   panX=finite(Float.parseFloat(a[1]),0);
   panY=finite(Float.parseFloat(a[2]),0);}catch(Exception ignored){}
  fadeAnim=Motion.alphaAnimator(a->{fade=(Float)a.getAnimatedValue();invalidate();});
  fadeAnim.start(); // antes o animator era descartado sem start: fade ficava 0
 }
 /** Recarrega itens/posicoes do Store (importar, camadas, tirar). */
 public void reload(){
  Store st=h.store();
  // Sem truncar: prancheta com mais de 800 (backup/importacao) mantem
  // tudo em memoria; truncar aqui fazia persistAll() gravar a lista
  // cortada e apagar o resto p/ sempre. Adicionar continua com teto.
  imgs=new ArrayList<>(st.list("board:"+name));
  ids=new ArrayList<>(st.list("boardids:"+name));
  conn=new ArrayList<>(st.list("boardconn:"+name));
  boolean idsDirty=false;
  while(ids.size()<imgs.size()){ids.add(UUID.randomUUID().toString());idsDirty=true;}
  if(ids.size()>imgs.size()){ids=new ArrayList<>(ids.subList(0,imgs.size()));idsDirty=true;}
  for(int i=0;i<ids.size();i++)
   if(ids.get(i)==null||ids.get(i).isEmpty()){ids.set(i,UUID.randomUUID().toString());idsDirty=true;}
  if(idsDirty)st.list("boardids:"+name,ids);
  pos.clear();
  for(int i=0;i<imgs.size();i++){
   String p=st.s("boardpos:"+name+":"+i,"");
   float[] v=null;
   if(!p.isEmpty())try{String[]a=p.split(",");
    float px=finite(Float.parseFloat(a[0]),Float.NaN);
    float py=finite(Float.parseFloat(a[1]),Float.NaN);
    float pw=clamp(finite(Float.parseFloat(a[2]),320),40,10000);
    float ph=a.length>3?finite(Float.parseFloat(a[3]),0):0;
    if(!Float.isNaN(px)&&!Float.isNaN(py))
     v=new float[]{px,py,pw,ph>0?Math.min(ph,10000):0};
   }catch(Exception ignored){}
   if(v==null)v=new float[]{40+(i%3)*360,120+(i/3)*360,320,0};
   pos.add(v);}
  // selecao e primeiro do conectar acompanham o item, nao o indice:
  // remover item anterior nao pode trocar o alvo em silencio
  String selPath=st.s("boardsel:"+name,"");
  int selIdx=selPath.isEmpty()?-1:imgs.indexOf(selPath);
  selected=selIdx>=0?selIdx:(selected<imgs.size()?selected:-1);
  if(connectFirstId!=null){
   int ci=ids.indexOf(connectFirstId);
   connectFirst=ci;
   if(ci<0)connectFirstId=null;
  }else if(connectFirst>=imgs.size())connectFirst=-1;
  if(lastTap>=imgs.size())lastTap=-1;
  stampChecked.clear(); // girar/renomear fora daqui troca o carimbo
  invalidate();
 }
 public int count(){return imgs.size();}
 public int selected(){return selected;}
 public String pathAt(int i){return i>=0&&i<imgs.size()?imgs.get(i):null;}
 public boolean connectMode(){return connectMode;}
 public void setConnectMode(boolean on){
  connectMode=on;connectFirst=-1;connectFirstId=null;invalidate();
  if(listener!=null)listener.onConnectChanged(on);}
 void select(int i){
  if(i>=imgs.size())i=-1;
  if(selected==i)return;selected=i;
  h.store().putS("boardsel:"+name,i>=0?imgs.get(i):"");
  if(listener!=null)listener.onSelectionChanged(i);
  invalidate();}
 float itemH(int i){
  float[]p=pos.get(i);if(p[3]>0&&Float.isFinite(p[3]))return p[3];
  Float a=aspects.get(imgs.get(i)+"@"+stamp(imgs.get(i)));
  float ratio=(a!=null&&Float.isFinite(a)&&a>0)?a:0.75f;
  return finite(p[2],320)*ratio;}
 /** Carimbo mtime/tamanho do arquivo (stat uma vez por reload, nao a
  *  cada desenho): imagem girada/substituida nao serve miniatura velha. */
 String stamp(String path){
  synchronized(STAMPS){
   String known=STAMPS.get(path);
   if(known!=null&&stampChecked.contains(path))return known;
   java.io.File f=new java.io.File(path);
   String stamp=f.lastModified()+"_"+f.length();
   STAMPS.put(path,stamp);stampChecked.add(path);
   return stamp;
  }
 }
 // 1.73: tamanhos de decode da prancheta, do menor p/ o maior.
 // O teto antigo era 1080 E o carregador cortava p/ 384px no
 // POCO (thumbCap de miniatura): no zoom a imagem esticava e
 // pixelava. Agora o decode acompanha o tamanho NA TELA
 // (largura/altura do item x zoom) em alta resolucao, direto do
 // original; so o que esta visivel decodifica, e o cache LRU por
 // bytes segura o teto de memoria (prancheta de 800 nao estoura).
 static final int[] BUCKETS={512,1024,1536,2048,2560,3200};
 int bucketFor(float need){
  for(int bk:BUCKETS)if(need*1.1f<=bk)return bk;
  return BUCKETS[BUCKETS.length-1];}
 boolean interacting(){
  return pinching||dragMode!=0||inertia!=null;}
 /** Agenda a subida de resolucao p/ quando o gesto assentar:
  *  durante pinca/arrasto/redimensionar/inercia nenhum decode
  *  novo entra (era a fila de faixas velhas que piscava). */
 void scheduleUpgrade(){
  settleHandler.removeCallbacks(settleRun);
  settleHandler.postDelayed(settleRun,220);}
 void upgradeVisible(){
  if(interacting()){scheduleUpgrade();return;}
  for(Map.Entry<String,Object[]> en:
      new ArrayList<>(visibleNeed.entrySet())){
   String key=en.getKey();String path=(String)en.getValue()[0];
   int want=(Integer)en.getValue()[1];
   int have=shownBucket.getOrDefault(key,0);
   if(want<=have||loading.contains(key))continue;
   requestHiRes(key,path,want);}
  trimShown();}
 void requestHiRes(final String key,final String path,int bucket){
  if(!loading.add(key))return;
  ImageLoader.loadHiResFor(this,path,bucket,dec->{
   loading.remove(key);
   if(dec!=null){
    Bitmap cur=shown.get(key);
    // troca atomica e so p/ maior: nunca volta p/ menor/placeholder
    if(cur==null||Math.max(dec.getWidth(),dec.getHeight())
        >=Math.max(cur.getWidth(),cur.getHeight())){
     shown.put(key,dec);shownBucket.put(key,bucket);
     aspects.put(key,(float)dec.getHeight()
      /Math.max(1,dec.getWidth()));}
    trimShown();}
   invalidate();});}
 /** Memoria: segura o visivel; fora da tela sai do mais velho
  *  quando passa do orcamento (prancheta de 800 nao estoura). */
 void trimShown(){
  long budget=Math.max(48L*1024*1024,
   Math.min(160L*1024*1024,ActionNet.bitmapBudgetBytes()/2));
  long total=0;for(Bitmap b:shown.values())total+=b.getByteCount();
  if(total<=budget)return;
  Iterator<Map.Entry<String,Bitmap>> it=shown.entrySet().iterator();
  while(it.hasNext()&&total>budget){
   Map.Entry<String,Bitmap> en=it.next();
   if(visibleNeed.containsKey(en.getKey()))continue;
   total-=en.getValue().getByteCount();
   shownBucket.remove(en.getKey());it.remove();}}
 Bitmap thumb(int i){
  String path=imgs.get(i);
  String key=path+"@"+stamp(path);
  float need=Math.max(finite(pos.get(i)[2],320),itemH(i))
   *finite(zoom,1);
  int bucket=bucketFor(need);
  visibleNeed.put(key,new Object[]{path,bucket});
  Bitmap cur=shown.get(key); // toque no LRU proprio: visivel fica
  if(cur!=null){
   if(bucket>shownBucket.getOrDefault(key,0))scheduleUpgrade();
   return cur;}
  // primeira vez nesta sessao: adota o maior ja decodificado
  for(int j=BUCKETS.length-1;j>=0;j--){
   Bitmap o=ImageLoader.cachedHiRes(path,BUCKETS[j]);
   if(o!=null){shown.put(key,o);shownBucket.put(key,BUCKETS[j]);
    aspects.put(key,(float)o.getHeight()/Math.max(1,o.getWidth()));
    if(bucket>BUCKETS[j])scheduleUpgrade();
    return o;}}
  // nunca mostrada: placeholder so ate o primeiro decode
  requestHiRes(key,path,bucket);
  return null;}
 protected void onDraw(Canvas cv){
  cv.drawColor(h.theme().bg());
  if(imgs.isEmpty()){
   textPaint.setColor(h.theme().sub());textPaint.setTextAlign(Paint.Align.CENTER);
   textPaint.setTypeface(h.theme().typeface(false));textPaint.setTextSize(44);
   textPaint.setAlpha((int)(255*fade));
   cv.drawText("Prancheta vazia",getWidth()/2f,getHeight()/2f-30,textPaint);
   textPaint.setTextSize(34);
   cv.drawText("Toque no + para adicionar imagens",getWidth()/2f,getHeight()/2f+30,textPaint);
   return;}
  cv.save();cv.translate(panX,panY);cv.scale(zoom,zoom);
  float vx0=-panX/zoom-80,vy0=-panY/zoom-80;
  float vx1=(getWidth()-panX)/zoom+80,vy1=(getHeight()-panY)/zoom+80;
  bmpPaint.setAlpha((int)(255*fade));
  visibleNeed.clear(); // so o visivel deste quadro fica protegido
  // conexoes (arvore de ideias) entre centros, atras das imagens
  linePaint.setColor(h.theme().accent);linePaint.setStrokeWidth(3f/zoom);
  linePaint.setAlpha((int)(170*fade));
  for(String c:conn){String[]ab=c.split(">");if(ab.length<2)continue;
   int ia=ids.indexOf(ab[0]),ib=ids.indexOf(ab[1]);
   if(ia<0||ib<0||ia>=pos.size()||ib>=pos.size())continue;
   float[]pa=pos.get(ia),pb=pos.get(ib);
   cv.drawLine(pa[0]+pa[2]/2,pa[1]+itemH(ia)/2,pb[0]+pb[2]/2,pb[1]+itemH(ib)/2,linePaint);}
  for(int i=0;i<imgs.size();i++){
   float[]p=pos.get(i);float ih=itemH(i);
   if(p[0]+p[2]<vx0||p[0]>vx1||p[1]+ih<vy0||p[1]>vy1)continue; // fora da tela
   Bitmap b=thumb(i);
   if(b==null){ // placeholder enquanto decodifica fora da UI
    selPaint.setStyle(Paint.Style.FILL);selPaint.setColor(h.theme().glass());
    selPaint.setAlpha((int)(120*fade));
    cv.drawRect(p[0],p[1],p[0]+p[2],p[1]+ih,selPaint);continue;}
   tmpRect.set(p[0],p[1],p[0]+p[2],p[1]+ih);
   cv.drawBitmap(b,null,tmpRect,bmpPaint);
   if(!h.store().s("note:"+imgs.get(i),"").isEmpty()){ // selo de nota
    float r=20f/zoom,nx=p[0]+p[2]-r,ny=p[1]+r;
    handlePaint.setStyle(Paint.Style.FILL);handlePaint.setColor(h.theme().accent2);
    handlePaint.setAlpha((int)(255*fade));cv.drawCircle(nx,ny,r,handlePaint);
    textPaint.setColor(0xFFFFFFFF);textPaint.setTextAlign(Paint.Align.CENTER);
    textPaint.setTypeface(Typeface.DEFAULT_BOLD);textPaint.setTextSize(26f/zoom);
    textPaint.setAlpha((int)(255*fade));
    cv.drawText("✎",nx,ny+9f/zoom,textPaint);}
   if(i==connectFirst){ // primeira do par no modo conectar
    selPaint.setStyle(Paint.Style.STROKE);selPaint.setColor(h.theme().accent2);
    selPaint.setStrokeWidth(5f/zoom);selPaint.setAlpha((int)(255*fade));
    cv.drawRect(tmpRect,selPaint);}}
  // selecao + alca de redimensionar no canto inferior direito
  if(selected>=0&&selected<pos.size()&&!connectMode){
   float[]p=pos.get(selected);float ih=itemH(selected);
   selPaint.setStyle(Paint.Style.STROKE);selPaint.setColor(h.theme().accent);
   selPaint.setStrokeWidth(4f/zoom);selPaint.setAlpha((int)(255*fade));
   cv.drawRect(p[0],p[1],p[0]+p[2],p[1]+ih,selPaint);
   float hs=34f/zoom,hx=p[0]+p[2],hy=p[1]+ih;
   handlePaint.setStyle(Paint.Style.FILL);handlePaint.setColor(h.theme().accent);
   handlePaint.setAlpha((int)(255*fade));
   cv.drawCircle(hx,hy,hs/2,handlePaint);
   textPaint.setColor(0xFFFFFFFF);textPaint.setTextAlign(Paint.Align.CENTER);
   textPaint.setTypeface(Typeface.DEFAULT_BOLD);textPaint.setTextSize(30f/zoom);
   textPaint.setAlpha((int)(255*fade));
   cv.drawText("⤡",hx,hy+11f/zoom,textPaint);}
  cv.restore();}
 int hit(float cx,float cy){
  for(int i=pos.size()-1;i>=0;i--){float[]p=pos.get(i);
   if(cx>=p[0]&&cx<=p[0]+p[2]&&cy>=p[1]&&cy<=p[1]+itemH(i))return i;}
  return -1;}
 boolean hitHandle(float cx,float cy){
  if(selected<0||selected>=pos.size()||connectMode)return false;
  float[]p=pos.get(selected);
  float r=44f/zoom;
  return Math.abs(cx-(p[0]+p[2]))<=r&&Math.abs(cy-(p[1]+itemH(selected)))<=r;}
 void persistItem(int i){
  if(i<0||i>=pos.size())return;float[]p=pos.get(i);
  // nunca grava NaN/Infinity: o que volta na leitura e sempre valido
  h.store().putS("boardpos:"+name+":"+i,
   finite(p[0],0)+","+finite(p[1],0)+","
   +clamp(finite(p[2],320),40,10000)+","
   +(Float.isFinite(p[3])&&p[3]>0?Math.min(p[3],10000):0));}
 public void persistAll(){
  Store st=h.store();
  st.list("board:"+name,imgs);st.list("boardids:"+name,ids);
  st.list("boardconn:"+name,conn);
  for(int i=0;i<pos.size();i++)persistItem(i);
  persistCam();}
 void persistCam(){h.store().putS("boardcam:"+name,
  clamp(finite(zoom,1),MIN_ZOOM,MAX_ZOOM)+","
  +finite(panX,0)+","+finite(panY,0));}
 static float finite(float v,float fallback){
  return Float.isFinite(v)?v:fallback;}
 static float clamp(float v,float lo,float hi){
  if(Float.isNaN(v))return lo;
  return Math.max(lo,Math.min(hi,v));}
 static float capped(float v,float max){
  return Float.isFinite(v)?clamp(v,-max,max):0;}
 void cancelInertia(){if(inertia!=null){inertia.cancel();inertia=null;}}
 /** Inercia curta e suave: item>=0 move a imagem, -1 passeia o quadro. */
 void glide(final int item,float vx,float vy){
  if(!Float.isFinite(vx)||!Float.isFinite(vy))return;
  cancelInertia();
  final float[] last={0,0};
  final float distX=vx*0.20f,distY=vy*0.20f;
  inertia=android.animation.ValueAnimator.ofFloat(0f,1f);
  // 1.67: inercia na velocidade selecionada (Imagens e prancheta
  // x Geral), como a propria pagina de ajuste promete — antes era
  // 650ms fixos e o interpolador nem era aplicado (comentario
  // engolia o setInterpolator na mesma linha).
  inertia.setDuration(Motion.duration(Motion.CAT_MEDIA,650));
  inertia.setInterpolator(Motion.CURVE);
  inertia.addUpdateListener(a->{
   float f=(Float)a.getAnimatedValue();
   float dx=distX*f-last[0],dy=distY*f-last[1];last[0]=distX*f;last[1]=distY*f;
   if(item>=0&&item<pos.size()){pos.get(item)[0]+=dx;pos.get(item)[1]+=dy;}
   else{panX+=dx;panY+=dy;}
   postInvalidateOnAnimation();});
  inertia.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator a){
    if(item>=0)persistItem(item);else persistCam();
    scheduleUpgrade();}});
  inertia.start();}
 /** ⌖ volta zoom/posicao ao normal, animado no relogio do app. */
 public void resetView(){
  cancelInertia();
  final float z0=zoom,x0=panX,y0=panY;
  android.animation.ValueAnimator a=android.animation.ValueAnimator.ofFloat(0f,1f);
  a.setDuration(Motion.fadeMs(Motion.CAT_MEDIA));a.setInterpolator(Motion.CURVE);
  a.addUpdateListener(v->{float f=(Float)v.getAnimatedValue();
   zoom=z0+(1f-z0)*f;panX=x0*(1-f);panY=y0*(1-f);invalidate();});
  a.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator an){persistCam();}});
  a.start();}
 /** Enquadra todas as imagens na tela, animado. */
 public void fitAll(){
  if(pos.isEmpty()||getWidth()==0)return;
  cancelInertia();
  float x0=Float.MAX_VALUE,y0=Float.MAX_VALUE,x1=-Float.MAX_VALUE,y1=-Float.MAX_VALUE;
  for(int i=0;i<pos.size();i++){float[]p=pos.get(i);
   x0=Math.min(x0,p[0]);y0=Math.min(y0,p[1]);
   x1=Math.max(x1,p[0]+p[2]);y1=Math.max(y1,p[1]+itemH(i));}
  float pad=60;
  float z=clamp(Math.min(getWidth()/Math.max(1,x1-x0+pad*2),
   getHeight()/Math.max(1,y1-y0+pad*2)),MIN_ZOOM,MAX_ZOOM);
  final float tz=z,tx=getWidth()/2f-(x0+x1)/2f*z,ty=getHeight()/2f-(y0+y1)/2f*z;
  final float z0=zoom,px0=panX,py0=panY;
  android.animation.ValueAnimator a=android.animation.ValueAnimator.ofFloat(0f,1f);
  a.setDuration(Motion.fadeMs(Motion.CAT_MEDIA));a.setInterpolator(Motion.CURVE);
  a.addUpdateListener(v->{float f=(Float)v.getAnimatedValue();
   zoom=z0+(tz-z0)*f;panX=px0+(tx-px0)*f;panY=py0+(ty-py0)*f;invalidate();});
  a.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator an){persistCam();}});
  a.start();}
 protected void onSizeChanged(int w,int hgt,int ow,int oh){
  super.onSizeChanged(w,hgt,ow,oh);
  // girar a tela mantem o centro do quadro onde estava
  if(ow>0&&oh>0&&(w!=ow||hgt!=oh)){panX+=(w-ow)/2f;panY+=(hgt-oh)/2f;persistCam();}}
 protected void onDetachedFromWindow(){
  super.onDetachedFromWindow();
  holdHandler.removeCallbacks(holdRun);
  settleHandler.removeCallbacks(settleRun);cancelInertia();
  if(fadeAnim!=null){fadeAnim.cancel();fadeAnim=null;fade=1f;}
  if(velocity!=null){velocity.recycle();velocity=null;}
  persistCam();}
 void handleConnectTap(int i){
  if(i<0||i>=imgs.size()){
   connectFirst=-1;connectFirstId=null;invalidate();return;}
  if(connectFirst<0||connectFirst>=imgs.size()){
   connectFirst=i;
   connectFirstId=i<ids.size()?ids.get(i):null;
   select(i);invalidate();
   h.toast("Agora toque na outra imagem para conectar");return;}
  if(connectFirst==i){
   connectFirst=-1;connectFirstId=null;invalidate();return;}
  String a=ids.get(connectFirst),b=ids.get(i);
  String ab=a+">"+b,ba=b+">"+a;
  if(conn.remove(ab)||conn.remove(ba))h.toast("Linha removida");
  else{conn.add(ab);h.toast("Imagens conectadas");}
  connectFirst=-1;connectFirstId=null;
  h.store().list("boardconn:"+name,conn);
  invalidate();}
 public boolean onTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN)
   cancelInertia();
  if(action==MotionEvent.ACTION_DOWN){
   if(velocity==null)velocity=VelocityTracker.obtain();else velocity.clear();}
  if(velocity==null)velocity=VelocityTracker.obtain();
  velocity.addMovement(e);
  // ---- dois dedos: pinca 1:1 + passeio pelo meio, conta unica ----
  if(e.getPointerCount()>=2){
   holdHandler.removeCallbacks(holdRun);
   if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_UP
    ||action==MotionEvent.ACTION_CANCEL){
    int upId=e.getPointerId(e.getActionIndex());
    boolean tracked=upId==pinchId0||upId==pinchId1;
    if(action==MotionEvent.ACTION_POINTER_UP&&!tracked)return true; // 3o dedo fora
    if(action==MotionEvent.ACTION_POINTER_UP&&tracked&&e.getPointerCount()>2){
     // sobram 2+ dedos: re-ancora nos que ficam, sem salto
     int kept=0;
     for(int i=0;i<e.getPointerCount()&&kept<2;i++){
      if(e.getPointerId(i)==upId)continue;
      if(kept==0)pinchId0=e.getPointerId(i);else pinchId1=e.getPointerId(i);
      kept++;}
     int i0=e.findPointerIndex(pinchId0),i1=e.findPointerIndex(pinchId1);
     if(i0>=0&&i1>=0){
      pinchMidX=(e.getX(i0)+e.getX(i1))/2;pinchMidY=(e.getY(i0)+e.getY(i1))/2;
      pinchSpan=(float)Math.hypot(e.getX(i1)-e.getX(i0),e.getY(i1)-e.getY(i0));}
     return true;}
    if(pinching){
     pinching=false;dragMode=0;moved=true;scheduleUpgrade();
     float vx=0,vy=0;
     if(action!=MotionEvent.ACTION_CANCEL){
      velocity.computeCurrentVelocity(1000);
      vx=capped(velocity.getXVelocity(),2600);vy=capped(velocity.getYVelocity(),2600);}
     velocity.recycle();velocity=null;
     boolean mostlyPan=pinchPanDist>24
      &&Math.abs(zoom/Math.max(0.01f,pinchStartZoom)-1f)<0.08f;
     if(mostlyPan&&Math.hypot(vx,vy)>220)glide(-1,vx,vy);else persistCam();
     pinchId0=pinchId1=-1;pinchSpan=0;invalidate();}
    return true;}
   int i0=pinchId0>=0?e.findPointerIndex(pinchId0):-1;
   int i1=pinchId1>=0?e.findPointerIndex(pinchId1):-1;
   if(!pinching||i0<0||i1<0){
    // comeca/re-ancora: guarda dedos/meio/distancia, sem mover nada
    pinching=true;dragMode=0;
    pinchId0=e.getPointerId(0);pinchId1=e.getPointerId(1);i0=0;i1=1;
    pinchMidX=(e.getX(0)+e.getX(1))/2;pinchMidY=(e.getY(0)+e.getY(1))/2;
    pinchSpan=(float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));
    pinchStartZoom=zoom;pinchPanDist=0;
    return true;}
   if(action==MotionEvent.ACTION_MOVE){
    float midX=(e.getX(i0)+e.getX(i1))/2,midY=(e.getY(i0)+e.getY(i1))/2;
    float span=(float)Math.hypot(e.getX(i1)-e.getX(i0),e.getY(i1)-e.getY(i0));
    if(pinchSpan>0&&span>0){
     // o ponto do quadro sob o meio dos dedos continua sob ele:
     // zoom acompanha a distancia exata e o passeio entra junto
     float nz=clamp(zoom*span/pinchSpan,MIN_ZOOM,MAX_ZOOM);
     float cx=(pinchMidX-panX)/zoom,cy=(pinchMidY-panY)/zoom;
     zoom=nz;panX=midX-cx*zoom;panY=midY-cy*zoom;}
    pinchPanDist+=(float)Math.hypot(midX-pinchMidX,midY-pinchMidY);
    pinchMidX=midX;pinchMidY=midY;pinchSpan=span;
    postInvalidateOnAnimation();}
   return true;}
  if(pinching){ // caiu para um dedo: encerra sem virar toque/arrasto
   pinching=false;moved=true;dragMode=0;pinchId0=pinchId1=-1;pinchSpan=0;
   persistCam();invalidate();return true;}
  // ---- um dedo ----
  float x=e.getX(),y=e.getY();
  float cx=(x-panX)/zoom,cy=(y-panY)/zoom;
  switch(action){
   case MotionEvent.ACTION_DOWN:
    lastX=downX=x;lastY=downY=y;downTime=System.currentTimeMillis();
    moved=false;longFired=false;drag=-1;
    if(hitHandle(cx,cy)){dragMode=3;drag=selected;}
    else{
     int hit=hit(cx,cy);
     if(hit>=0){
      select(hit);drag=hit;dragMode=1;
      // arrastar NAO traz para a frente: camada e escolha do usuario
      if(!connectMode){
       holdHandler.removeCallbacks(holdRun);
       holdHandler.postDelayed(holdRun,500);}}
     else dragMode=2;} // vazio: passeia pelo quadro
    invalidate();return true;
   case MotionEvent.ACTION_MOVE:{
    float dx=x-lastX,dy=y-lastY;lastX=x;lastY=y;
    if(Math.abs(x-downX)>TOUCH_SLOP||Math.abs(y-downY)>TOUCH_SLOP){
     if(!moved){moved=true;holdHandler.removeCallbacks(holdRun);}}
    if(dragMode==1&&drag>=0&&!connectMode){
     pos.get(drag)[0]+=dx/zoom;pos.get(drag)[1]+=dy/zoom;}
    else if(dragMode==3&&drag>=0){
     float[]p=pos.get(drag);float ratio=itemH(drag)/Math.max(1,p[2]);
     p[2]=clamp(p[2]+dx/zoom,60,2400);p[3]=p[2]*ratio;}
    else if(dragMode==2){panX+=dx;panY+=dy;}
    postInvalidateOnAnimation();return true;}
   case MotionEvent.ACTION_UP:{
    holdHandler.removeCallbacks(holdRun);
    boolean tap=!longFired&&!moved&&System.currentTimeMillis()-downTime<400;
    int hit=hit(cx,cy);
    if(tap){
     if(connectMode)handleConnectTap(hit);
     else if(hit>=0){
      long now=System.currentTimeMillis();
      if(hit==lastTap&&now-lastTapTime<380){
       lastTap=-1;
       if(listener!=null)listener.onOpenNotes(hit);}
      else{lastTap=hit;lastTapTime=now;}}
     else{select(-1);lastTap=-1;}}
    float vx=0,vy=0;
    if(velocity!=null){velocity.computeCurrentVelocity(1000);
     vx=velocity.getXVelocity();vy=velocity.getYVelocity();
     velocity.recycle();velocity=null;}
    double speed=Math.hypot(vx,vy);
    if(dragMode==1&&moved&&!connectMode&&drag>=0&&speed>260)
     glide(drag,capped(vx,1200)/zoom,capped(vy,1200)/zoom);
    else if(dragMode==2&&moved&&speed>220)
     glide(-1,capped(vx,2600),capped(vy,2600));
    else if(dragMode==1||dragMode==3)persistItem(drag);
    else if(dragMode==2&&moved)persistCam();
    dragMode=0;drag=-1;invalidate();return true;}
   case MotionEvent.ACTION_CANCEL:
    holdHandler.removeCallbacks(holdRun);
    if(dragMode==1||dragMode==3)persistItem(drag);
    else if(dragMode==2&&moved)persistCam();
    if(velocity!=null){velocity.recycle();velocity=null;}
    dragMode=0;drag=-1;invalidate();return true;
   default:return true;}}
 // ---- camadas / tirar (ordem da lista = ordem de desenho) ----
 public void moveLayer(int i,int delta){ // +1 frente, -1 tras, ±MAX ponta
  if(i<0||i>=imgs.size())return;
  int to=delta>900?imgs.size()-1:delta<-900?0:clampI(i+delta,0,imgs.size()-1);
  if(to==i){h.toast(delta>0?"Já está na frente":"Já está atrás");return;}
  String img=imgs.remove(i),id=ids.remove(i);float[]p=pos.remove(i);
  imgs.add(to,img);ids.add(to,id);pos.add(to,p);
  connectFirst=remapIndex(connectFirst,i,to);
  lastTap=remapIndex(lastTap,i,to);
  selected=to;persistAll();
  h.store().putS("boardsel:"+name,imgs.get(to));
  if(listener!=null)listener.onSelectionChanged(to);
  invalidate();}
 static int clampI(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
 /** Indice depois de mover o item de "from" p/ "to" (camadas). */
 static int remapIndex(int idx,int from,int to){
  if(idx<0)return idx;
  if(idx==from)return to;
  if(from<to&&idx>from&&idx<=to)return idx-1;
  if(to<from&&idx>=to&&idx<from)return idx+1;
  return idx;}
 public void removeItem(int i){
  if(i<0||i>=imgs.size())return;
  String id=ids.get(i);
  imgs.remove(i);ids.remove(i);pos.remove(i);
  conn.removeIf(c->c.startsWith(id+">")||c.endsWith(">"+id));
  if(selected==i)selected=-1;else if(selected>i)selected--;
  // connectFirst/lastTap descem junto, nao apontam p/ o vizinho
  if(connectFirst==i){connectFirst=-1;connectFirstId=null;}
  else if(connectFirst>i)connectFirst--;
  if(lastTap==i)lastTap=-1;else if(lastTap>i)lastTap--;
  // limpa posicao orfa do fim para nao ressuscitar em item futuro
  h.store().p.edit().remove("boardpos:"+name+":"+imgs.size()).apply();
  persistAll();
  h.store().putS("boardsel:"+name,selected>=0?imgs.get(selected):"");
  if(listener!=null)listener.onSelectionChanged(selected);
  invalidate();}
}
