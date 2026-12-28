package com.victor.victorcria.novo.core;
import android.graphics.*;import android.os.Build;import android.widget.ImageView;
/** Nitidez do fundo: 100 = foto nitida, 0 = desfoque maximo.
 *  E blur de verdade na imagem, nunca transparencia/alpha.
 *  1.35: desfoque bem mais agressivo no extremo esquerdo da barra
 *  (pedido dele com o fundo ainda reconhecivel): raio ate 160,
 *  curva que ja entrega blur forte na metade esquerda, reducao da
 *  foto antes do blur (some o detalhe, fica so a cor) e leve zoom
 *  da vista p/ a borda do blur nao marcar. */
public class BackgroundBlur{
 static Bitmap lastSource,lastBlurred,lastScaled;static int lastSharpness=-1,lastScaledBucket=-1;
 public static final float MAX_BLUR_RADIUS=160f;
 static{ActionNet.registerCache("bg-blur",level->{
  lastBlurred=null;lastScaled=null;lastScaledBucket=-1;});}
 public static float radius(int sharpness){
  int s=Math.max(0,Math.min(100,sharpness));
  if(s>=100)return 0f;
  return (float)(Math.pow((100-s)/100.0,1.6)*MAX_BLUR_RADIUS);
 }
 /** Foto reduzida antes do blur: quanto mais desfocado, menor a
  *  copia (cache por faixa de 5 da barra, p/ previa sem engasgo);
  *  a vista amplia de volta e o detalhe nao retorna. */
 static Bitmap reduced(Bitmap src,int sharpness,float radius){
  if(radius<24f)return src;
  int bucket=Math.round(sharpness/5f)*5;
  if(src==lastSource&&bucket==lastScaledBucket&&lastScaled!=null)return lastScaled;
  float scale=1f/(1f+radius/26f);
  int w=Math.max(32,Math.round(src.getWidth()*scale));
  int h=Math.max(32,Math.round(src.getHeight()*scale));
  Bitmap out=Bitmap.createScaledBitmap(src,w,h,true);
  lastSource=src;lastScaledBucket=bucket;lastScaled=out;
  return out;
 }
 public static void apply(ImageView view,Bitmap bitmap,int sharpness){
  view.setAlpha(1f); // fundo sempre opaco: quem muda e o desfoque
  if(bitmap==null){view.setImageBitmap(null);clearEffect(view);return;}
  float r=radius(sharpness);
  float zoom=1f+Math.min(0.14f,r/1100f); // borda do blur fora da tela
  view.setScaleX(zoom);view.setScaleY(zoom);
  if(Build.VERSION.SDK_INT>=31){
   view.setImageBitmap(reduced(bitmap,sharpness,r));
   BackgroundBlur31.apply(view,r); // blur GPU em tempo real
  }else{
   clearEffect(view);
   view.setImageBitmap(r<1f?bitmap:fallback(bitmap,sharpness,r));
  }
 }
 static void clearEffect(ImageView view){
  if(Build.VERSION.SDK_INT>=31)BackgroundBlur31.apply(view,0f);
 }
 /** Android antigo: reduz, aplica box blur separavel e devolve para
  *  a ImageView ampliar com filtragem. Cache por foto+nitidez. */
 static Bitmap fallback(Bitmap src,int sharpness,float radius){
  int q=Math.round(sharpness/5f)*5;
  if(src==lastSource&&q==lastSharpness&&lastBlurred!=null)return lastBlurred;
  float scale=1f/(1f+radius/10f);
  int w=Math.max(24,Math.round(src.getWidth()*scale));
  int h=Math.max(24,Math.round(src.getHeight()*scale));
  Bitmap small=Bitmap.createScaledBitmap(src,w,h,true);
  int r=Math.max(1,Math.min(14,Math.round(radius*scale/2f)));
  Bitmap out=small;
  for(int i=0;i<5;i++)out=boxBlur(out,r);
  lastSource=src;lastSharpness=q;lastBlurred=out;
  return out;
 }
 static Bitmap boxBlur(Bitmap src,int r){
  int w=src.getWidth(),h=src.getHeight();
  int[] in=new int[w*h],tmp=new int[w*h],out=new int[w*h];
  src.getPixels(in,0,w,0,0,w,h);
  blurAxis(in,tmp,w,h,r,true);
  blurAxis(tmp,out,w,h,r,false);
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  b.setPixels(out,0,w,0,0,w,h);
  return b;
 }
 static void blurAxis(int[] in,int[] out,int w,int h,int r,boolean horizontal){
  int n=2*r+1;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){
   int a=0,red=0,g=0,b=0;
   for(int k=-r;k<=r;k++){
    int xx=horizontal?Math.max(0,Math.min(w-1,x+k)):x;
    int yy=horizontal?y:Math.max(0,Math.min(h-1,y+k));
    int px=in[yy*w+xx];
    a+=Color.alpha(px);red+=Color.red(px);g+=Color.green(px);b+=Color.blue(px);
   }
   out[y*w+x]=Color.argb(a/n,red/n,g/n,b/n);
  }
 }
}
