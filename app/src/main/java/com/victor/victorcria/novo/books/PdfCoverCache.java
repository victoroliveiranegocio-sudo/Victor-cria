package com.victor.victorcria.novo.books;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;
import com.victor.victorcria.novo.core.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.security.MessageDigest;
import java.util.*;
/** Capas de PDF (1.61): fila por visibilidade + cache em disco.
 *
 * Antes TODAS as capas entravam FIFO na lane IO ao montar Livros:
 * voltando a posicao guardada no fundo da lista (ou rolando rapido),
 * a tela esperava renderizar dezenas de PDFs fora da tela, a fila
 * passava do teto e pedidos caiam, e cada reabertura do app
 * renderizava tudo de novo (cache so em memoria, por contagem).
 * Agora: 2 renders por vez escolhendo a capa NA TELA mais perto do
 * centro (rolar reordena a fila), coalesce por livro, cache de
 * memoria por bytes, capa em disco (files/pdf-covers, chave com
 * mtime/tamanho do PDF) p/ reabrir instantaneo, entrega em lote por
 * quadro com crossfade sobre o placeholder e falha com respiro
 * (nao tenta de novo a cada rolagem). Tela escondida nao renderiza.
 * 1.69 (atraso persistia): capa pre-aquecida que ganha vista na
 * tela e PROMOVIDA a demanda (antes continuava "prewarm" com
 * prioridade 500000 e as capas abaixo da dobra passavam na
 * frente das visiveis); pedido coalesce tambem no job ATIVO
 * (antes renderizava a mesma capa 2x); capa NA TELA roda na lane
 * interativa (dedicada, vazia) em vez da fila IO atras da
 * varredura da pasta/miniaturas; ate 4 renders (prewarm no
 * maximo 1-2, nunca ocupa as vagas da tela); livro longe da
 * tela (alem de 1 tela de margem) nao renderiza ate rolar
 * perto — vaga nao gasta com o topo da lista quando a posicao
 * guardada e no fundo. */
final class PdfCoverCache{
 private PdfCoverCache(){}
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final int MAX_ACTIVE=4; // com folga; 2 em economia/calor
 private static final int MAX_PREWARM_ACTIVE=2;
 private static final int COVER_W=320;
 private static final long DISK_CAP_BYTES=48L*1024*1024;
 private static final int DISK_CAP_FILES=450;
 private static final LruCache<String,Bitmap> CACHE=
  new LruCache<String,Bitmap>((int)Math.max(6*1024*1024,
   Math.min(28*1024*1024,ActionNet.bitmapBudgetBytes()/3))){
   protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 private static final Map<String,Long> FAILED=new HashMap<>();
 static{ActionNet.registerCache("books",level->{
  if(level>=80)CACHE.evictAll();else CACHE.trimToSize(CACHE.maxSize()/2);});}
 static class Waiter{
  final WeakReference<ImageView> target;final Object token;
  Waiter(ImageView t,Object tok){target=new WeakReference<>(t);token=tok;}}
 static class Request{
  final Context ctx;final Uri doc;final String key;final long seq;
  final List<Waiter> waiters=new ArrayList<>();
  boolean prewarm=false;boolean startedAsPrewarm=false;
  Request(Context c,Uri d,String k,long s){ctx=c;doc=d;key=k;seq=s;}}
 private static final Map<String,Request> PENDING=new LinkedHashMap<>();
 private static final Map<String,Request> ACTIVE=new LinkedHashMap<>();
 private static long nextSeq=0;
 private static final Map<View,ValueAnimator> FADES=new WeakHashMap<>();

 static Bitmap peek(String key){return CACHE.get(key);}
 static void request(Context c,Uri doc,String key,ImageView cover){
  Bitmap hit=CACHE.get(key);
  if(hit!=null){cover.setImageBitmap(hit);return;}
  synchronized(FAILED){
   Long at=FAILED.get(key);
   if(at!=null&&System.currentTimeMillis()-at<5*60*1000)return;}
  Object token=new Object();cover.setTag(token);
  synchronized(PENDING){
   Request r=PENDING.get(key);
   if(r==null)r=ACTIVE.get(key); // coalesce no ativo: sem render 2x
   if(r==null){
    r=new Request(c.getApplicationContext(),doc,key,nextSeq++);
    PENDING.put(key,r);}
   r.prewarm=false; // vista na tela promove: demanda, nao prewarm
   r.waiters.add(new Waiter(cover,token));}
  pump();}
 static void wake(){pump();}
 /** 1.68: pre-aquece capas (disco->memoria, render se faltar) ANTES
  *  de entrar em Livros, p/ a miniatura ja estar pronta na abertura
  *  em sincronia com a transicao, sem surgir depois. Fila limitada
  *  compartilhada (2 renders), dedupe e teto de itens. */
 static void prewarm(Context c,List<String[]> items){
  if(c==null||items==null||items.isEmpty())return;
  if(!ActionNet.canPrefetch())return;
  int added=0;
  synchronized(PENDING){
   for(String[] f:items){
    if(added>=24)break;
    if(f==null||f.length<3||CACHE.get(f[2])!=null
      ||PENDING.containsKey(f[2])||ACTIVE.containsKey(f[2]))continue;
    synchronized(FAILED){
     Long at=FAILED.get(f[2]);
     if(at!=null&&System.currentTimeMillis()-at<5*60*1000)continue;}
    Request r=new Request(c.getApplicationContext(),
     Uri.parse(f[0]),f[2],nextSeq++);
    r.prewarm=true;PENDING.put(f[2],r);added++;}}
  if(added>0)pump();}
 private static void pump(){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   MAIN.post(PdfCoverCache::pump);return;}
  while(true){
   Request next=null;boolean nextOnScreen=false;
   synchronized(PENDING){
    int cap=ActionNet.canPrefetch()?MAX_ACTIVE:2;
    if(ACTIVE.size()>=cap||PENDING.isEmpty())return;
    boolean demandWaiting=false;int activePrewarm=0;
    for(Request r:ACTIVE.values())if(r.startedAsPrewarm)activePrewarm++;
    for(Request r:PENDING.values())
     if(!r.prewarm&&eligible(r)){demandWaiting=true;break;}
    // Prewarm nunca ocupa as vagas da tela: com demanda esperando,
    // no maximo 1 prewarm ativo; sem demanda, ate 2 adiantando.
    int prewarmCap=demandWaiting?1:MAX_PREWARM_ACTIVE;
    double best=Double.MAX_VALUE;
    for(Request r:PENDING.values()){
     if(!eligible(r))continue;
     if(r.prewarm&&activePrewarm>=prewarmCap)continue;
     double sc=score(r);
     if(sc<best){best=sc;next=r;}}
    if(next==null)return;
    PENDING.remove(next.key);
    next.startedAsPrewarm=next.prewarm;
    ACTIVE.put(next.key,next);
    nextOnScreen=!next.prewarm&&waiterState(next)==0;}
   final Request job=next;
   // Capa NA TELA: lane interativa (resposta ao toque, dedicada e
   // vazia) — nao espera na fila IO atras da varredura da pasta,
   // miniaturas de imagem e favicons. Perto/prewarm: lane IO.
   if(nextOnScreen)ActionNet.interactive(null,()->runJob(job));
   else ActionNet.io(null,()->runJob(job));}}
 /** 0 = na tela, 1 = perto (ate 1 tela de margem), 2 = longe ou
  *  escondida/sem layout. Longe nao renderiza: rolar chama wake()
  *  e ai ela entra na fila pelo que esta visivel. */
 private static int waiterState(Request r){
  int best=2;Rect vis=new Rect();int[] loc=new int[2];
  for(Waiter w:r.waiters){
   ImageView v=w.target.get();
   if(v==null||!v.isAttachedToWindow()||!v.isShown()
     ||v.getHeight()<=0)continue;
   if(v.getGlobalVisibleRect(vis)&&vis.width()>0&&vis.height()>0)
    return 0;
   v.getLocationOnScreen(loc);
   int sh=v.getResources().getDisplayMetrics().heightPixels;
   int cy=loc[1]+v.getHeight()/2;
   if(cy>=-sh&&cy<=2*sh)best=1;}
  return best;}
 private static boolean eligible(Request r){
  if(r.prewarm)return ActionNet.foreground();
  return waiterState(r)<2;}
 private static double score(Request r){
  if(r.prewarm)return 20000+r.seq; // depois da tela/perto, antes do longe
  double best=900000+r.seq;
  Rect vis=new Rect();int[] loc=new int[2];
  for(Waiter w:r.waiters){
   ImageView v=w.target.get();
   if(v==null||!v.isAttachedToWindow()||!v.isShown()
     ||v.getHeight()<=0)continue;
   v.getLocationOnScreen(loc);
   int cx=loc[0]+v.getWidth()/2,cy=loc[1]+v.getHeight()/2;
   int sw=v.getResources().getDisplayMetrics().widthPixels;
   int sh=v.getResources().getDisplayMetrics().heightPixels;
   double dist=Math.hypot(cx-sw/2.0,cy-sh/2.0);
   boolean on=v.getGlobalVisibleRect(vis)&&vis.width()>0&&vis.height()>0;
   best=Math.min(best,on?dist:10000+dist);}
  return best;}
 private static void runJob(Request job){
  Bitmap bmp=null;boolean fromDisk=false;
  try{
   bmp=readDisk(job.ctx,job.key);
   if(bmp!=null)fromDisk=true;
   else bmp=renderFirstPage(job.ctx,job.doc);
  }catch(Throwable ignored){}
  if(bmp!=null){
   CACHE.put(job.key,bmp);
   synchronized(FAILED){FAILED.remove(job.key);}}
  else synchronized(FAILED){FAILED.put(job.key,System.currentTimeMillis());}
  final Bitmap out=bmp;
  MAIN.post(()->{
   synchronized(PENDING){ACTIVE.remove(job.key);}
   if(out!=null)for(Waiter w:job.waiters)
    ImageLoader.deliverBatched(()->deliver(w,out));
   pump();});
  if(out!=null&&!fromDisk)
   ActionNet.heavy("pdfcover:"+job.key,()->writeDisk(job.ctx,job.key,out));}
 private static void deliver(Waiter w,Bitmap bmp){
  ImageView v=w.target.get();
  if(v==null||v.getTag()!=w.token)return;
  v.setImageBitmap(bmp);
  if(v.getDrawable()==null)return;
  Rect vis=new Rect();
  boolean on=v.isShown()&&v.getGlobalVisibleRect(vis)
   &&vis.width()>0&&vis.height()>0;
  if(!on){v.getDrawable().setAlpha(255);return;}
  v.getDrawable().setAlpha(0);
  ValueAnimator a=Motion.alphaAnimator(an->{
   if(v.getDrawable()!=null&&v.getTag()==w.token)
    v.getDrawable().setAlpha(
     Math.round(255f*(Float)an.getAnimatedValue()));});
  synchronized(FADES){
   ValueAnimator old=FADES.put(v,a);
   if(old!=null)old.cancel();}
  a.start();}
 static Bitmap renderFirstPage(Context c,Uri doc){
  ParcelFileDescriptor pfd=null;PdfRenderer renderer=null;
  PdfRenderer.Page page=null;
  try{
   pfd=c.getContentResolver().openFileDescriptor(doc,"r");
   if(pfd==null)return null;
   renderer=new PdfRenderer(pfd);
   if(renderer.getPageCount()<1)return null;
   page=renderer.openPage(0);
   int w=ActionNet.thumbMax(COVER_W);
   int hh=Math.max(120,Math.min(460,
    Math.round(w*(float)page.getHeight()/Math.max(1,page.getWidth()))));
   Bitmap bmp=Bitmap.createBitmap(w,hh,Bitmap.Config.ARGB_8888);
   bmp.eraseColor(Color.WHITE);
   page.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
   return bmp;
  }catch(Throwable e){return null;}
  finally{
   if(page!=null)try{page.close();}catch(Exception ignored){}
   if(renderer!=null)try{renderer.close();}catch(Exception ignored){}
   if(pfd!=null)try{pfd.close();}catch(Exception ignored){}}}
 // ---- disco ----
 private static File diskDir(Context c){
  File d=new File(c.getFilesDir(),"pdf-covers");d.mkdirs();return d;}
 private static String hash(String key){
  try{MessageDigest md=MessageDigest.getInstance("SHA-256");
   byte[] h=md.digest(key.getBytes("UTF-8"));
   StringBuilder b=new StringBuilder();
   for(byte x:h)b.append(String.format("%02x",x));
   return b.toString();}
  catch(Exception e){return Integer.toHexString(key.hashCode());}}
 private static Bitmap readDisk(Context c,String key){
  File f=new File(diskDir(c),hash(key)+".jpg");
  if(!f.exists()||f.length()==0)return null;
  BitmapFactory.Options o=new BitmapFactory.Options();
  o.inPreferredConfig=Bitmap.Config.RGB_565;
  Bitmap b=BitmapFactory.decodeFile(f.getAbsolutePath(),o);
  if(b==null){f.delete();return null;}
  if(System.currentTimeMillis()-f.lastModified()>86400000L)
   f.setLastModified(System.currentTimeMillis());
  return b;}
 private static int writesSincePrune=0;
 private static void writeDisk(Context c,String key,Bitmap bmp){
  if(bmp==null||bmp.isRecycled())return;
  File dir=diskDir(c);
  File out=new File(dir,hash(key)+".jpg");
  if(out.exists())return;
  File tmp=new File(dir,out.getName()+"."+System.nanoTime()+".tmp");
  try{
   FileOutputStream os=new FileOutputStream(tmp);
   bmp.compress(Bitmap.CompressFormat.JPEG,82,os);os.close();
   if(!tmp.renameTo(out))tmp.delete();
  }catch(Exception e){tmp.delete();}
  synchronized(PdfCoverCache.class){
   if(++writesSincePrune>=40){writesSincePrune=0;pruneDisk(dir);}}}
 private static void pruneDisk(File dir){
  try{
   File[] files=dir.listFiles();if(files==null)return;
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
}
