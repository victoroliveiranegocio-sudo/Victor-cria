package com.victor.victorcria.novo.folders;
import android.content.Context;import android.graphics.*;import android.os.Build;
import android.widget.*;
import com.victor.victorcria.novo.core.*;
import java.util.*;
import java.util.function.Consumer;
/** Miniatura do mosaico de pastas conectada as vizinhas por gradiente
 *  com blur REAL (1.43), em todos os formatos de pasta (quadrada,
 *  arredondada, redonda, panoramica, detalhada): a camada nitida
 *  nasce transparente na borda compartilhada e ganha corpo para
 *  dentro (smootherstep, sem quina); a camada desfocada (copia bem
 *  reduzida + RenderEffect no Android 12+) vive so na faixa de
 *  encontro e morre onde a nitida assume. As duas vizinhas fazem o
 *  mesmo dos dois lados, entao uma imagem se funde na outra sem
 *  brecha, faixa nem corte seco. Mascara calculada uma vez por
 *  tamanho/bordas em resolucao reduzida e reaproveitada (memoria). */
public class ThumbBlendView extends FrameLayout{
 public static final int EDGE_LEFT=1,EDGE_RIGHT=2,EDGE_TOP=4,EDGE_BOTTOM=8;
 static final float CONNECT_FRACTION=0.26f; // faixa de fusao c/ vizinha
 private static final Map<String,Bitmap[]> MASKS=new LinkedHashMap<>();
 private final MaskedImage sharp,blurred;
 private final int fadePx; // largura da emenda (0 = fracao antiga)
 private final boolean expansive; // gradiente largo c/ alfa real
 private Consumer<Bitmap> pending; // referencia forte ate o callback
 public ThumbBlendView(Context c,int edges){this(c,edges,0);}
 /** fadePx>0: a fusao ocupa exatamente essa largura a partir da
  *  borda compartilhada (sobreposicao da vizinha), igual a faixa
  *  panoramica do VICTOR CRIA (CoverFadePolicy: uma largura de
  *  fade p/ toda emenda, alfa continuo sem degrau). */
 public ThumbBlendView(Context c,int edges,int fadePx){
  this(c,edges,fadePx,false);
 }
 public ThumbBlendView(Context c,int edges,int fadePx,boolean expansive){
  super(c);this.fadePx=Math.max(0,fadePx);this.expansive=expansive;
  sharp=new MaskedImage(c,edges,false,fadePx,expansive);
  blurred=new MaskedImage(c,edges,true,fadePx,expansive);
  addView(sharp,new LayoutParams(-1,-1));
  addView(blurred,new LayoutParams(-1,-1));
  if(Build.VERSION.SDK_INT>=31&&edges!=0)ThumbBlur31.apply(blurred);
 }
 /** Carrega pelo carregador unico da rede (coalesce + cache por
  *  bytes); a copia desfocada deriva da mesma miniatura, sem decode
  *  extra. Trocar de imagem no meio descarta o resultado velho. */
 public void load(String path){
  final Object token=new Object();setTag(token);
  Bitmap hit=ImageLoader.cached(path,320);
  if(hit!=null){setAlpha(1f);apply(hit);return;}
  setAlpha(1f); // sem buraco: funde com vizinhas/fundo ate chegar
  pending=bmp->{if(bmp==null||getTag()!=token)return;
   apply(bmp);
   if(isShown())Motion.fadeIn(this);};
  ImageLoader.loadFor(this,path,320,pending);
 }
 private void apply(Bitmap bmp){
  sharp.setImageBitmap(bmp);
  int w=Math.max(16,bmp.getWidth()/10),h=Math.max(16,bmp.getHeight()/10);
  Bitmap small=null;
  try{small=Bitmap.createScaledBitmap(bmp,w,h,true);}catch(Throwable ignored){}
  blurred.setImageBitmap(small==null?bmp:small);
 }
 /** Mascara (nitida,desfocada) por tamanho+bordas: alfa da nitida e
  *  o produto das rampas das bordas compartilhadas (0 na borda, 1
  *  dentro); a desfocada e o complemento, forte so no encontro. */
 static Bitmap[] masks(int w,int h,int edges,int fadePx,boolean expansive){
  String key=w+"x"+h+":"+edges+":"+fadePx+":"+(expansive?1:0);
  synchronized(MASKS){
   Bitmap[] hit=MASKS.get(key);if(hit!=null)return hit;
   int mw=Math.max(16,Math.min(96,w/3)),mh=Math.max(16,Math.min(96,h/3));
   Bitmap sharpM=Bitmap.createBitmap(mw,mh,Bitmap.Config.ARGB_8888);
   Bitmap blurM=Bitmap.createBitmap(mw,mh,Bitmap.Config.ARGB_8888);
   int[] sp=new int[mw*mh],bp=new int[mw*mh];
   for(int y=0;y<mh;y++)for(int x=0;x<mw;x++){
    float fx=mw<=1?0.5f:x/(float)(mw-1),fy=mh<=1?0.5f:y/(float)(mh-1);
    float a=1f;
    if(fadePx>0){ // distancia real em px ate a borda compartilhada
     if((edges&EDGE_LEFT)!=0)a*=rampPx(fx*w,fadePx);
     if((edges&EDGE_RIGHT)!=0)a*=rampPx((1f-fx)*w,fadePx);
     if((edges&EDGE_TOP)!=0)a*=rampPx(fy*h,fadePx);
     if((edges&EDGE_BOTTOM)!=0)a*=rampPx((1f-fy)*h,fadePx);
    }else{
     if((edges&EDGE_LEFT)!=0)a*=ramp(fx);
     if((edges&EDGE_RIGHT)!=0)a*=ramp(1f-fx);
     if((edges&EDGE_TOP)!=0)a*=ramp(fy);
     if((edges&EDGE_BOTTOM)!=0)a*=ramp(1f-fy);
    }
    int i=y*mw+x;
    sp[i]=Color.argb(Math.round(255f*a),0,0,0);
    // expansivo: transparencia REAL — as duas camadas nascem em
    // alfa 0 revelando a vizinha; o blur so reforca o meio da
    // faixa (a*(1-a)) e some onde a nitida assume. Antes o blur
    // nascia quase opaco e escondia o gradiente.
    float ba=expansive?a*(1f-a)*0.90f:(1f-a)*0.96f;
    bp[i]=Color.argb(Math.round(255f*ba),0,0,0);
   }
   sharpM.setPixels(sp,0,mw,0,0,mw,mh);
   blurM.setPixels(bp,0,mw,0,0,mw,mh);
   Bitmap[] out={sharpM,blurM};
   if(MASKS.size()>24){ // teto: mascara velha nao acumula memoria
    Iterator<String> it=MASKS.keySet().iterator();
    while(MASKS.size()>24&&it.hasNext()){it.next();it.remove();}}
   MASKS.put(key,out);return out;
  }
 }
 private static float rampPx(float distPx,int fadePx){
  float k=Math.min(1f,Math.max(0f,distPx/Math.max(1,fadePx)));
  return k*k*k*(k*(k*6f-15f)+10f); // smootherstep, sem quina
 }
 private static float ramp(float d){ // 0 na borda -> 1 apos a faixa
  float k=Math.min(1f,Math.max(0f,d/CONNECT_FRACTION));
  return k*k*k*(k*(k*6f-15f)+10f); // smootherstep, sem quina
 }
 static class MaskedImage extends ImageView{
  private final int edges;private final boolean blurLayer;
  private final int fadePx;private final boolean expansive;
  private final Paint maskPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
  private final Rect dst=new Rect();
  MaskedImage(Context c,int edges,boolean blurLayer,int fadePx,
   boolean expansive){
   super(c);this.edges=edges;this.blurLayer=blurLayer;
   this.fadePx=fadePx;this.expansive=expansive;
   setScaleType(ScaleType.CENTER_CROP);}
  protected void onDraw(Canvas cv){
   int w=getWidth(),h=getHeight();
   if(w==0||h==0||getDrawable()==null)return;
   if(edges==0){if(!blurLayer)super.onDraw(cv);return;}
   Bitmap mask=masks(w,h,edges,fadePx,expansive)[blurLayer?1:0];
   int layer=cv.saveLayer(0,0,w,h,null);
   super.onDraw(cv);
   maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
   dst.set(0,0,w,h);cv.drawBitmap(mask,null,dst,maskPaint);
   maskPaint.setXfermode(null);
   cv.restoreToCount(layer);
  }
 }
}
