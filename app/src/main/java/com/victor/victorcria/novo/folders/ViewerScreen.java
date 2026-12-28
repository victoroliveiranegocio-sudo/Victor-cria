package com.victor.victorcria.novo.folders;
import android.content.*;import android.graphics.*;import android.graphics.drawable.*;
import android.os.Build;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.io.File;import java.util.*;
import java.util.concurrent.*;
/** Visualizador em tela cheia: deslizar troca de imagem (vizinha ja
 *  pre-carregada), pinca da zoom, segurar abre o menu da imagem.
 *  Decode sempre fora da UI: atual e vizinhas uma vez so por indice
 *  (antes cada ACTION_MOVE decodificava a vizinha na thread da UI).
 *  GIF/WebP animado anima de verdade no Android 9+ (API 28). */
public class ViewerScreen{
 private static final ExecutorService DECODE=com.victor.victorcria.novo.core.ActionNet.executor(com.victor.victorcria.novo.core.ActionNet.Lane.IO);
 public static View build(Host h,List<String> imgs,int start,String folder){
  if(imgs==null||imgs.isEmpty()){ // deletou a ultima: nao quebra, volta limpo
   LinearLayout l=Ui.col(h.activity());
   l.addView(Ui.text(h.activity(),h.theme(),"Nenhuma imagem nesta pasta",20,true));
   return Ui.scroll(h.activity(),l);}
  ZoomPager p=new ZoomPager(h,new ArrayList<>(imgs),start,folder);
  p.setBackgroundColor(0xFF000000);
  h.setPlus("Opções da imagem",()->p.showActions());return p;
 }
 static class ZoomPager extends View{
  Host host;String folder;
  List<String> imgs;int idx;
  // bitmaps por indice (atual + vizinhas), decodificados uma vez
  final Map<Integer,Bitmap> cache=new HashMap<>();
  final Set<Integer> loading=new HashSet<>(),failed=new HashSet<>();
  Bitmap shown,fadingFrom; // exibida e a que sai no crossfade
  Drawable anim;int animIdx=-1; // GIF/WebP animado da atual (API 28+)
  float dx=0,scale=1,tx=0,ty=0,lastX,lastY,lastDist=0,fade=1;
 float lastFocusX,lastFocusY;
  android.animation.ValueAnimator fadeAnim,settleAnim;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  boolean pinch=false;
  float downX,downY;boolean longFired=false;
  final android.os.Handler holdHandler=new android.os.Handler(android.os.Looper.getMainLooper());
  final Runnable holdRun=()->{if(idx<0||idx>=imgs.size())return;
   longFired=true;
   performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   ImageActions.show(host,imgs.get(idx),folder==null?null:"imgs:"+folder,null);};
  ZoomPager(Host h,List<String> imgs,int i,String folder){super(h.activity());
   host=h;this.imgs=imgs;this.folder=folder;
   idx=Math.max(0,Math.min(i,imgs.size()-1));
   request(idx);ensureNeighbors();}
  void showActions(){if(idx>=0&&idx<imgs.size())
   ImageActions.show(host,imgs.get(idx),folder==null?null:"imgs:"+folder,null);}
  /** Pre-carrega as vizinhas uma vez (cache/loading/failed evitam
   *  repetir); deslizar so usa o que ja chegou, sem decodificar. */
  void ensureNeighbors(){
   if(ActionNet.canPrefetch()){ // vizinha so com folga de memoria/bateria
    if(idx>0)request(idx-1);
    if(idx<imgs.size()-1)request(idx+1);}
   // fora da janela atual+-1 nao fica ocupando memoria
   cache.keySet().removeIf(k->Math.abs(k-idx)>1);
   failed.removeIf(k->Math.abs(k-idx)>1);
  }
  void request(final int i){
   if(i<0||i>=imgs.size()||cache.containsKey(i)
    ||loading.contains(i)||failed.contains(i))return;
   loading.add(i);
   final String path=imgs.get(i);
   // Atual na lane interativa (nao espera miniatura de outra pagina);
   // vizinha e prefetch na IO.
   ExecutorService lane=i==idx
    ?ActionNet.executor(ActionNet.Lane.INTERACTIVE):DECODE;
   lane.execute(()->{
    Bitmap b=Ui.load(path,1600);
    Drawable d=(i==idx)?decodeAnimated(path):null;
    post(()->{
     loading.remove(i);
     if(b!=null)cache.put(i,b);else failed.add(i);
     if(i==idx){showCurrent(b,d);if(d==null)fetchAnim(idx);}
     else ActionNet.invalidate(this); // vizinha pronta, redesenho coalescido
    });
   });
  }
  void showCurrent(Bitmap b,Drawable d){
   stopAnim();
   fadingFrom=(shown!=null&&shown!=b)?shown:null;
   shown=b;anim=d;animIdx=d!=null?idx:-1;
   if(anim!=null){anim.setCallback(this);startAnim();}
   if(fadingFrom!=null||shown!=null){
    fade=0;
    if(fadeAnim!=null)fadeAnim.cancel();
    fadeAnim=Motion.alphaAnimator(
     a->{fade=(Float)a.getAnimatedValue();invalidate();});
    fadeAnim.start();
   }
   invalidate();
  }
 /** Tamanho base (fit) da imagem atual, animada ou estatica. */
 float[] baseSize(){
  int iw,ih;
  if(anim!=null&&animIdx==idx){iw=Math.max(1,anim.getIntrinsicWidth());
   ih=Math.max(1,anim.getIntrinsicHeight());}
  else if(shown!=null){iw=shown.getWidth();ih=shown.getHeight();}
  else return null;
  float w=getWidth(),hh=getHeight();
  if(w<=0||hh<=0)return null;
  float s=Math.min(w/iw,hh/ih);
  return new float[]{iw*s,ih*s};}
 /** Pan nunca empurra a imagem para fora da tela: o deslocamento
  *  maximo e metade do excesso em cada eixo; sem excesso, zero.
  *  Era a falha do video: pinca diminuia a escala mas tx/ty ficavam
  *  grandes, a foto sumia no preto e "reconstruia" deslocada. */
 void clampPan(){
  float[] b=baseSize();if(b==null){tx=ty=0;return;}
  float mx=Math.max(0,(b[0]*scale-getWidth())/2);
  float my=Math.max(0,(b[1]*scale-getHeight())/2);
  tx=Math.max(-mx,Math.min(mx,tx));
  ty=Math.max(-my,Math.min(my,ty));}
 void cancelSettle(){if(settleAnim!=null){settleAnim.cancel();settleAnim=null;}}
 /** Ao soltar a pinca, assenta suave: escala volta a >=1 e o pan
  *  entra nos limites, sem salto nem imagem fora da tela. */
 void settleZoom(){
  float ts=Math.max(1,Math.min(6,scale));
  float[] b=baseSize();
  float ttx=tx,tty=ty;
  if(b!=null){
   float mx=Math.max(0,(b[0]*ts-getWidth())/2);
   float my=Math.max(0,(b[1]*ts-getHeight())/2);
   ttx=Math.max(-mx,Math.min(mx,tx));
   tty=Math.max(-my,Math.min(my,ty));}
  else ttx=tty=0;
  if(Math.abs(ts-scale)<.001f&&Math.abs(ttx-tx)<.5f&&Math.abs(tty-ty)<.5f){
   scale=ts;tx=ttx;ty=tty;invalidate();return;}
  cancelSettle();
  final float fs=scale,fx=tx,fy=ty,gs=ts,gx=ttx,gy=tty;
  settleAnim=Motion.alphaAnimator(a->{
   float t=(Float)a.getAnimatedValue();
   scale=fs+(gs-fs)*t;tx=fx+(gx-fx)*t;ty=fy+(gy-fy)*t;
   invalidate();});
  settleAnim.start();}
 void goTo(int i){
   cancelSettle();idx=i;scale=1;tx=ty=dx=0;
   Bitmap b=cache.get(idx);
   if(b!=null){
    // vizinha ja decodificada: troca na hora e busca o animado se for GIF
    showCurrent(b,null);
    fetchAnim(idx);
   }else{
    failed.remove(idx); // atual merece nova tentativa
    request(idx); // mantem a anterior na tela ate a nova chegar
   }
   ensureNeighbors();
   invalidate();
  }
  /** Busca a versao animada da atual (GIF/WebP) fora da UI. */
  void fetchAnim(final int at){
   if(at<0||at>=imgs.size())return;
   final String path=imgs.get(at);
   DECODE.execute(()->{
    Drawable d=decodeAnimated(path);
    if(d!=null)post(()->{if(idx==at&&animIdx!=at){stopAnim();anim=d;
     animIdx=at;anim.setCallback(this);startAnim();invalidate();}});
   });
  }
  void startAnim(){
   if(anim instanceof AnimatedImageDrawable)
    ((AnimatedImageDrawable)anim).start();}
  void stopAnim(){
   if(anim instanceof AnimatedImageDrawable)
    ((AnimatedImageDrawable)anim).stop();
   if(anim!=null)anim.setCallback(null);
   anim=null;animIdx=-1;}
  protected void onAttachedToWindow(){super.onAttachedToWindow();startAnim();}
  protected void onDetachedFromWindow(){
   holdHandler.removeCallbacks(holdRun);cancelSettle();
   if(anim instanceof AnimatedImageDrawable)
    ((AnimatedImageDrawable)anim).stop();
   super.onDetachedFromWindow();}
  public void invalidateDrawable(Drawable who){invalidate();}
  protected boolean verifyDrawable(Drawable who){
   return who==anim||super.verifyDrawable(who);}
  /** GIF/WebP animado via ImageDecoder (API 28+); estatico ou versao
   *  antiga devolve null e vale o bitmap (primeiro quadro). */
  static Drawable decodeAnimated(String path){
   if(Build.VERSION.SDK_INT<28)return null;
   try{
    BitmapFactory.Options o=new BitmapFactory.Options();
    o.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,o);
    if(!"image/gif".equals(o.outMimeType)
     &&!"image/webp".equals(o.outMimeType))return null;
    ImageDecoder.Source src=ImageDecoder.createSource(new File(path));
    Drawable d=ImageDecoder.decodeDrawable(src,(decoder,info,source)->{
     int max=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
     if(max>2048)decoder.setTargetSampleSize((max+2047)/2048);
    });
    if(d instanceof AnimatedImageDrawable){
     ((AnimatedImageDrawable)d).setRepeatCount(
      AnimatedImageDrawable.REPEAT_INFINITE);
     return d;
    }
    return null;
   }catch(Exception e){return null;}
  }
  protected void onDraw(Canvas cv){
   cv.drawColor(0xFF000000);
   float w=getWidth(),hh=getHeight();
   if(w<=0||hh<=0)return;
   if(dx!=0){ // previa da vizinha ja pre-carregada, sem decode aqui
    int ni=dx<0?idx+1:idx-1;
    Bitmap next=cache.get(ni);
    if(next!=null){
     float s2=Math.min(w/next.getWidth(),hh/next.getHeight());
     float dw2=next.getWidth()*s2,dh2=next.getHeight()*s2;
     float nx=dx<0?w+dx:-w+dx;
     cv.drawBitmap(next,null,
      new RectF(nx+(w-dw2)/2,(hh-dh2)/2,nx+(w+dw2)/2,(hh+dh2)/2),null);
    }
   }
    if(fadingFrom!=null&&fade<1){
    float s0=Math.min(w/fadingFrom.getWidth(),hh/fadingFrom.getHeight());
    float dw0=fadingFrom.getWidth()*s0,dh0=fadingFrom.getHeight()*s0;
    paint.setAlpha((int)(255*(1-fade)));
    cv.drawBitmap(fadingFrom,null,
     new RectF((w-dw0)/2,(hh-dh0)/2,(w+dw0)/2,(hh+dh0)/2),paint);
   }
   if(anim!=null&&animIdx==idx){
    int iw=Math.max(1,anim.getIntrinsicWidth());
    int ih=Math.max(1,anim.getIntrinsicHeight());
    float s=Math.min(w/iw,hh/ih)*scale;
    float dw=iw*s,dh=ih*s;
    anim.setAlpha((int)(255*fade));
    anim.setBounds(Math.round((w-dw)/2+tx+dx),Math.round((hh-dh)/2+ty),
     Math.round((w+dw)/2+tx+dx),Math.round((hh+dh)/2+ty));
    anim.draw(cv);
   }else if(shown!=null){
    float s=Math.min(w/shown.getWidth(),hh/shown.getHeight())*scale;
    float dw=shown.getWidth()*s,dh=shown.getHeight()*s;
    paint.setAlpha((int)(255*fade));
    cv.drawBitmap(shown,null,
     new RectF((w-dw)/2+tx+dx,(hh-dh)/2+ty,(w+dw)/2+tx+dx,(hh+dh)/2+ty),paint);
   }
  }
  public boolean onTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     cancelSettle();
     lastX=downX=e.getX();lastY=downY=e.getY();
     pinch=false;lastDist=0;longFired=false;
     holdHandler.removeCallbacks(holdRun);
     holdHandler.postDelayed(holdRun,500);return true; // segurar: menu
    case MotionEvent.ACTION_POINTER_DOWN:
     pinch=true;dx=0;lastDist=0;
     holdHandler.removeCallbacks(holdRun);return true;
    case MotionEvent.ACTION_MOVE:
     if(e.getPointerCount()>=2){
      pinch=true;holdHandler.removeCallbacks(holdRun);
      float d=(float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));
      float focusX=(e.getX(0)+e.getX(1))/2;
      float focusY=(e.getY(0)+e.getY(1))/2;
      if(lastDist>0&&d>0){
       // Zoom ancorado no ponto entre os dedos: o ponto da foto sob
       // os dedos fica parado, e tx/ty encolhem junto ao diminuir
       // (antes so a escala mudava e a foto saia da tela).
       float ns=Math.max(.85f,Math.min(6,scale*d/lastDist));
       float cx=getWidth()/2f,cy=getHeight()/2f;
       // movimento do foco tambem arrasta a foto (pinca + pan juntos)
       tx=focusX-cx-ns*(lastFocusX-cx-tx)/scale;
       ty=focusY-cy-ns*(lastFocusY-cy-ty)/scale;
       scale=ns;clampPan();}
      lastDist=d;lastFocusX=focusX;lastFocusY=focusY;
      invalidate();return true;
     }
     if(pinch){lastX=e.getX();lastY=e.getY();return true;} // pos-pinca
     float mx=e.getX()-lastX,my=e.getY()-lastY;
     lastX=e.getX();lastY=e.getY();
     if(Math.hypot(e.getX()-downX,e.getY()-downY)>36)
      holdHandler.removeCallbacks(holdRun);
     if(scale>1.05f){tx+=mx;ty+=my;clampPan();}
     else{
      dx+=mx;
      int ni=dx<0?idx+1:idx-1;
      if(ni<0||ni>=imgs.size())dx*=.35f; // resistencia na ponta
     }
     invalidate();return true;
    case MotionEvent.ACTION_POINTER_UP:
     holdHandler.removeCallbacks(holdRun);lastDist=0;
     // ancora no dedo que fica p/ nao dar salto no proximo move
     int up=e.getActionIndex();
     int keep=up==0&&e.getPointerCount()>1?1:0;
     lastX=e.getX(keep);lastY=e.getY(keep);
     return true;
    case MotionEvent.ACTION_UP:
     holdHandler.removeCallbacks(holdRun);
     if(pinch){pinch=false;dx=0;lastDist=0;settleZoom();return true;}
     if(longFired){longFired=false;dx=0;invalidate();return true;}
     if(scale<=1.05f){
      if(dx<-getWidth()*.22f&&idx<imgs.size()-1)goTo(idx+1);
      else if(dx>getWidth()*.22f&&idx>0)goTo(idx-1);
      else{dx=0;invalidate();}
     }
     return true;
    case MotionEvent.ACTION_CANCEL:
     // gesto interrompido (notificacao, pai interceptou): limpa tudo
     holdHandler.removeCallbacks(holdRun);
     dx=0;pinch=false;longFired=false;lastDist=0;
     settleZoom();return true;
   }
   return true;
  }
 }
}
