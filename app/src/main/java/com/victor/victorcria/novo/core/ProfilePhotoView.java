package com.victor.victorcria.novo.core;
import android.content.Context;import android.graphics.*;import android.view.View;
/** Foto de perfil (1.70): formato escolhido em Temas > Foto de
 *  perfil (quadrada arredondada, circulo, oval ou squircle),
 *  tamanho configuravel, sombra difusa de 50% nas cores do
 *  fundo/tema e borda nenhuma ou na cor da roda com espessura
 *  escolhida. Mesma vista na inicial e no perfil — o que muda
 *  num lugar muda no outro. Sem foto, glifo "V" em gradiente
 *  (sem tile, como os icones). */
public class ProfilePhotoView extends View{
 public static final String[] SHAPES={"quadrada","circulo","oval","squircle"};
 public static final String[] SHAPE_LABELS=
  {"Quadrada arredondada","Círculo","Oval","Squircle"};
 public static String validShape(String s){
  for(String x:SHAPES)if(x.equals(s))return s;
  return "quadrada";}
 private Bitmap bitmap;
 private String shape="quadrada";
 private int borderHue=-1,borderWidth=0;
 private int[] palette={ThemeIdentity.PALETTE_LIGHT[0],ThemeIdentity.PALETTE_LIGHT[1]}; // reserva; tema manda
 private boolean dark;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 // 1.71: pincel PROPRIO da sombra (alfa 50%). Antes a sombra e a
 // foto dividiam o mesmo Paint: o alfa 128 da sombra vazava p/
 // drawBitmap e a foto nascia com metade da opacidade — interior
 // lavado/opaco, como se estivesse atras dos gradientes/blur,
 // com a borda (cor opaca, desenhada depois) viva por cima.
 private final Paint shadowPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 public ProfilePhotoView(Context c){super(c);
  // Sombra difusa de forma recortada: camada de software so
  // nesta vista pequena, p/ o blur da sombra nao sumir.
  setLayerType(LAYER_TYPE_SOFTWARE,null);
  setAlpha(1f);
  setContentDescription("Foto de perfil");}
 public void configure(Theme t){
  if(t==null)return;
  shape=validShape(t.profileShape);
  borderHue=t.profileBorderHue;borderWidth=t.profileBorderWidth;
  palette=t.buttonPalette.clone();dark=t.dark;
  invalidate();}
 public void setImageBitmap(Bitmap b){bitmap=b;invalidate();}
 public Bitmap bitmap(){return bitmap;}
 /** Largura p/ uma altura dada: oval e mais estreita. */
 public static int widthFor(String shape,int height){
  return "oval".equals(validShape(shape))
   ?Math.round(height*0.78f):height;}
 Path shapePath(float l,float t,float r,float b){
  Path p=new Path();float w=r-l,h=b-t;
  switch(shape){
   case "circulo": case "oval":
    p.addOval(new RectF(l,t,r,b),Path.Direction.CW);break;
   case "squircle": {
    float rad=Math.min(w,h)*0.42f;
    p.addRoundRect(new RectF(l,t,r,b),rad,rad,Path.Direction.CW);break;}
   default: {
    float rad=Math.min(w,h)*0.20f;
    p.addRoundRect(new RectF(l,t,r,b),rad,rad,Path.Direction.CW);break;}
  }
  return p;}
 protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight();
  if(w<=0||h<=0)return;
  // Margem interna p/ sombra e borda nao serem cortadas.
  float pad=Math.max(14f,Math.min(w,h)*0.07f);
  float l=pad,t=pad*0.55f,r=w-pad,b=h-pad*1.25f;
  Path path=shapePath(l,t,r,b);
  // Sombra difusa 50% nas cores do fundo/tema (paleta dos botoes),
  // no pincel proprio: o alfa dela nunca alcanca a foto.
  shadowPaint.setStyle(Paint.Style.FILL);shadowPaint.setShader(null);
  shadowPaint.setColor(ButtonColors.withAlpha(
   ButtonColors.blend(palette[0],dark?0xFF000000:0xFF1B2A3A,.30f),128));
  shadowPaint.setMaskFilter(new BlurMaskFilter(
   Math.max(10f,Math.min(w,h)*0.07f),BlurMaskFilter.Blur.NORMAL));
  c.save();c.translate(0,Math.max(5f,h*0.028f));
  c.drawPath(path,shadowPaint);c.restore();
  shadowPaint.setMaskFilter(null);
  // Foto NA FRENTE e NITIDA (1.71): pincel da foto sempre opaco,
  // sem mascara/shader/alfa herdados da sombra ou de desenho
  // anterior — nada de gradiente/blur por cima dela.
  paint.setStyle(Paint.Style.FILL);paint.setShader(null);
  paint.setMaskFilter(null);paint.setXfermode(null);
  paint.setColor(0xFFFFFFFF);paint.setAlpha(255);
  // Foto recortada no formato (center-crop), ou glifo sem tile.
  c.save();c.clipPath(path);
  if(bitmap!=null&&!bitmap.isRecycled()){
   float scale=Math.max((r-l)/bitmap.getWidth(),(b-t)/bitmap.getHeight());
   float dw=bitmap.getWidth()*scale,dh=bitmap.getHeight()*scale;
   float dl=l+((r-l)-dw)/2f,dt=t+((b-t)-dh)/2f;
   c.drawBitmap(bitmap,null,new RectF(dl,dt,dl+dw,dt+dh),paint);
  }else{
   paint.setShader(new LinearGradient(l,t,r,b,
    palette[0],palette[Math.min(1,palette.length-1)],
    Shader.TileMode.CLAMP));
   c.drawRect(l,t,r,b,paint);paint.setShader(null);
   paint.setColor(0xFFFFFFFF);paint.setTextAlign(Paint.Align.CENTER);
   paint.setFakeBoldText(true);paint.setTextSize(Math.min(w,h)*0.42f);
   Paint.FontMetrics fm=paint.getFontMetrics();
   c.drawText("V",(l+r)/2f,(t+b)/2f-(fm.ascent+fm.descent)/2f,paint);
  }
  c.restore();
  // Borda opcional: cor da roda (matiz) + espessura, por dentro
  // do formato p/ nao vazar nem cortar a sombra.
  if(borderHue>=0&&borderWidth>0){
   float inset=borderWidth/2f;
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(borderWidth);
   paint.setColor(Color.HSVToColor(
    new float[]{borderHue%360,.78f,.92f}));
   c.drawPath(shapePath(l+inset,t+inset,r-inset,b-inset),paint);
   paint.setStyle(Paint.Style.FILL);}
 }
}
