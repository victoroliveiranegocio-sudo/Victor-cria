package com.victor.victorcria.novo.home;
import android.content.Context;import android.graphics.*;import android.widget.ImageView;
/**
 * Foto de capa com mascara de gradiente e transparencia REAL na parte de
 * baixo: a capa esmaece ate alfa 0 e o fundo desfocado do app aparece por
 * tras, misturando capa, ondas e fundo sem corte seco nem faixa opaca.
 */
public class CoverFadeView extends ImageView{
 public static final float FADE_START=0.34f; // inicial: esmaece daqui
 private float fadeStart=FADE_START;
 private final Paint maskPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Paint fillPaint=new Paint();
 private Shader mask;private int fallbackColor;
 public CoverFadeView(Context c){super(c);setScaleType(ScaleType.CENTER_CROP);}
 public void setFallbackColor(int color){fallbackColor=color;invalidate();}
 /** 1.82 (Perfil): onde o esmaecimento comeca, fracao da altura
  *  da vista; o alfa chega a 0 exato na base (limite pedido),
  *  sempre por mascara DST_IN — nunca veu de cor por cima. */
 public void setFadeStart(float f){
  fadeStart=Math.max(0f,Math.min(0.95f,f));
  if(getWidth()>0&&getHeight()>0)buildMask(getWidth(),getHeight());
  invalidate();}
 protected void onSizeChanged(int w,int h,int ow,int oh){
  super.onSizeChanged(w,h,ow,oh);buildMask(w,h);}
 private void buildMask(int w,int h){
  // Curva smoothstep com muitas paradas: derivada zero no comeco e no
  // fim do esmaecimento, sem quina/linha de gradiente perceptivel.
  int n=25;int[] cols=new int[n];float[] pos=new float[n];
  for(int i=0;i<n;i++){float x=i/(float)(n-1);pos[i]=x;
   float smooth=x*x*x*(x*(x*6f-15f)+10f); // smootherstep
   cols[i]=Color.argb(Math.round(255f*(1f-smooth)),0,0,0);}
  mask=new LinearGradient(0,h*fadeStart,0,h,cols,pos,Shader.TileMode.CLAMP);
 }
 protected void onDraw(Canvas cv){
  int w=getWidth(),h=getHeight();if(w==0||h==0)return;
  int layer=cv.saveLayer(0,0,w,h,null);
  if(getDrawable()==null){fillPaint.setColor(fallbackColor);cv.drawRect(0,0,w,h,fillPaint);}
  else super.onDraw(cv);
  maskPaint.setShader(mask);
  maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
  cv.drawRect(0,0,w,h,maskPaint);
  maskPaint.setXfermode(null);maskPaint.setShader(null);
  cv.restoreToCount(layer);
 }
}
