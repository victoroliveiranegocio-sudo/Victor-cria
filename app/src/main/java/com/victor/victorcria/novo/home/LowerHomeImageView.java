package com.victor.victorcria.novo.home;
import android.content.Context;import android.graphics.*;import android.os.Build;
import android.widget.*;
/** PADRAO DE AMBIENTACAO da imagem inferior (1.45; invasao do
 *  desfoque ampliada na 1.47; gradiente de TRANSPARENCIA REAL
 *  expansivo na 1.49; SEM CONTORNO na 1.50), o mesmo principio da capa: a imagem nunca
 *  comeca nem termina numa borda. TODA troca futura (galeria,
 *  pastas, sites, IA ou backup) passa por esta vista, entao o
 *  padrao nao depende da imagem escolhida nem de ela ja vir
 *  desfocada.
 *  1.50: a mascara em superelipse da 1.49 desenhava um OVAL de
 *  vinheta — as curvas de mesmo alfa formavam um contorno
 *  fechado e a borda da foto continuava visivel (print da 1.49).
 *  Agora NAO existe mascara lateral nem contorno fechado: a
 *  foto sangra ate as laterais da tela com alfa cheio (borda
 *  lateral coincide com a borda da tela, invisivel) e o alfa
 *  depende SO da altura — dissolucao horizontal longa e
 *  expansiva no topo, conectando com capa/ondas/data/objetivo,
 *  e dissolucao horizontal na base, mesclando com o papel de
 *  fundo. Halo ambiente bem desfocado nasce primeiro, camada
 *  de conexao desfocada dissolve antes da nitida, e a nitida
 *  assume por ultimo. Sem oval, sem vinheta, sem retangulo. */
public class LowerHomeImageView extends FrameLayout{
 // Alfa so depende de y (0..1): topo dissolve ate TOP_FULL,
 // base dissolve a partir de BOTTOM_START. Nenhuma dependencia
 // de x — e isso que elimina o contorno oval/lateral.
 static final float SHARP_TOP_FULL=0.78f,SHARP_BOTTOM_START=1.0f;
 static final float BLUR_TOP_FULL=0.40f,BLUR_BOTTOM_START=0.78f;
 static final float AMBIENT_TOP_FULL=0.24f,AMBIENT_BOTTOM_START=0.70f;
 private final FadeImageView sharp,blurred,ambient;
 private final LowerGradientConfig config=new LowerGradientConfig();
 public LowerHomeImageView(Context c){
  super(c);
  ambient=new FadeImageView(c,2);blurred=new FadeImageView(c,1);
  sharp=new FadeImageView(c,0);
  addView(ambient,new LayoutParams(-1,-1));
  addView(blurred,new LayoutParams(-1,-1));
  addView(sharp,new LayoutParams(-1,-1));
  setContentDescription("Imagem inferior de início");
 }
 /** Gradiente regulavel (1.51): formato/intensidade/quatro lados
  *  com TRANSPARENCIA REAL no alfa (mascara DST_IN). Padrao =
  *  ambientacao da 1.50; aplicar nao troca a imagem, so a mascara. */
 public void setGradientConfig(LowerGradientConfig cfg){
  config.copyFrom(cfg);
  sharp.rebuildMask();blurred.rebuildMask();ambient.rebuildMask();}
 public LowerGradientConfig gradientConfig(){
  return new LowerGradientConfig(config);}
 public void setImageBitmap(Bitmap bmp){
  sharp.setImageBitmap(bmp);
  if(bmp==null){blurred.setImageBitmap(null);ambient.setImageBitmap(null);return;}
  int w=Math.max(24,bmp.getWidth()/4),h=Math.max(24,bmp.getHeight()/4);
  Bitmap small=null;
  try{small=Bitmap.createScaledBitmap(bmp,w,h,true);}catch(Throwable ignored){}
  Bitmap soft=small==null?bmp:small;
  blurred.setImageBitmap(soft);ambient.setImageBitmap(soft);
  if(Build.VERSION.SDK_INT>=31){WavesBlur31.apply(blurred,18f);WavesBlur31.apply(ambient,28f);}
 }
 static float smoother(float x){
  x=Math.max(0f,Math.min(1f,x));return x*x*x*(x*(x*6f-15f)+10f);}
 static float ramp(float x,float a,float b){return smoother((x-a)/(b-a));}
 /** Alfa do gradiente de transparencia real na altura y (0..1)
  *  da vista: 0 exato no topo e na base, cheio no corpo, e o
  *  MESMO em toda a largura — sem contorno lateral/oval. */
 static float alphaFor(int layer,float y){
  return new LowerGradientConfig().alpha(layer,0.5f,y);}
 float alphaFor(int layer,float x,float y){
  return config.alpha(layer,x,y);}
 class FadeImageView extends ImageView{
  private final int layerKind;
  private final Paint maskPaint=new Paint(Paint.ANTI_ALIAS_FLAG
   |Paint.FILTER_BITMAP_FLAG);
  private Bitmap mask;
  FadeImageView(Context c,int layerKind){
   super(c);this.layerKind=layerKind;
   // 1.53: ENCAIXE embaixo/laterais como a capa em cima — matriz
   // propria ancorada na BASE (ver fitMatrix), sem ampliacao de
   // blur/ambiente deslocando a foto das bordas da tela.
   setScaleType(ScaleType.MATRIX);}
  public void setImageBitmap(Bitmap bmp){
   super.setImageBitmap(bmp);fitMatrix();}
  /** Preenche largura e altura e ancora a foto na base: a borda
   *  de baixo da imagem coincide com a borda de baixo da vista
   *  (e as laterais com as da tela) — nao sobra borda p/ ver,
   *  so o topo dissolve no gradiente. */
  void fitMatrix(){
   int w=getWidth(),h=getHeight();
   if(w==0||h==0||getDrawable()==null)return;
   int bw=getDrawable().getIntrinsicWidth();
   int bh=getDrawable().getIntrinsicHeight();
   if(bw<=0||bh<=0)return;
   float scale=Math.max(w/(float)bw,h/(float)bh);
   Matrix m=new Matrix();
   m.setScale(scale,scale);
   m.postTranslate((w-bw*scale)/2f,h-bh*scale);
   setImageMatrix(m);}
  protected void onSizeChanged(int w,int h,int ow,int oh){
   super.onSizeChanged(w,h,ow,oh);fitMatrix();rebuildMask();}
  /** Mascara de alfa real: sem dissolucao lateral ela e so
   *  vertical (4x256, como na 1.50); com lateral regulada vira
   *  192x192. Calculada uma vez por tamanho/configuracao e
   *  ampliada com filtro — gradiente continuo, sem degrau e
   *  sem custo por quadro. */
  void rebuildMask(){
   int w=getWidth(),h=getHeight();
   if(w==0||h==0)return;
   boolean sides=config.leftExtent()>0.001f||config.rightExtent()>0.001f;
   int mw=sides?192:4,mh=sides?192:256;
   int[] px=new int[mw*mh];
   for(int j=0;j<mh;j++){float y=(j+0.5f)/mh;
    for(int i=0;i<mw;i++){float x=sides?(i+0.5f)/mw:0.5f;
     int alpha=Math.round(255f*alphaFor(layerKind,x,y));
     px[j*mw+i]=Color.argb(alpha,0,0,0);}}
   Bitmap next=Bitmap.createBitmap(px,mw,mh,Bitmap.Config.ARGB_8888);
   if(mask!=null&&!mask.isRecycled())mask.recycle();
   mask=next;invalidate();}
  protected void onDraw(Canvas cv){
   int w=getWidth(),h=getHeight();
   if(w==0||h==0||getDrawable()==null||mask==null)return;
   int layer=cv.saveLayer(0,0,w,h,null);
   super.onDraw(cv);
   maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
   cv.drawBitmap(mask,null,new RectF(0,0,w,h),maskPaint);
   maskPaint.setXfermode(null);
   cv.restoreToCount(layer);
  }
 }
}
