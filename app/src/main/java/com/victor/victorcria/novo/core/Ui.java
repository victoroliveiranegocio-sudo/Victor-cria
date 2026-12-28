
package com.victor.victorcria.novo.core;
/** Fábrica visual comum: textos, vidro fosco, botões sem tile e grades. */
import android.content.Context;import android.graphics.*;import android.graphics.drawable.*;import android.view.*;import android.widget.*;
public class Ui{
 // Vidro fosco SO p/ superficies (janela flutuante), nunca atras de
 // icone/botao (1.70: sem tile/borda). 1.83: claro branco/rosa
 // pastel, escuro roxo profundo, sem contorno.
 public static GradientDrawable glass(Theme t,int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
  new int[]{t.dark?0xD92A1450:0xE6FFFFFF,t.dark?0xB30D0218:0xB3EFE6FF});g.setCornerRadius(r);return g;}
 // Texto FIXO pela cor do modo (1.66, pedido dele): a adaptatividade
 // trocava preto/branco conforme o trecho do fundo e incomodava.
 // Legibilidade sobre qualquer fundo vem da sombra difusa abaixo do
 // texto, na cor oposta com 50% de opacidade — sem contorno/halo e
 // sem a cor ficar trocando ao rolar.
 public static final int TEXT_SHADOW_ALPHA=128; // 50%
 public static void readableShadow(TextView v,Theme t){
  if(v==null||t==null)return;
  v.setShadowLayer(14f,0f,4f,
   (TEXT_SHADOW_ALPHA<<24)|(t.dark?0x000000:0xFFFFFF));}
 public static TextView text(Context c,Theme t,String s,int sp,boolean bold){
  TextView v=new TextView(c);
  v.setText(s);v.setTextSize(t.scaledText(sp));v.setTextColor(t.text());
  readableShadow(v,t);
  v.setTypeface(t.typeface(bold));v.setPadding(8,8,8,8);return v;}
 public static TextView sub(Context c,Theme t,String s){
  TextView v=text(c,t,s,14,false);v.setTextColor(t.sub());return v;}
 /** Botao padrao do app inteiro (1.70): SEM tile, fundo solido ou
  *  borda — so o texto/forma na cor dos botoes (fundo/tema/paleta/
  *  neutro) com sombra difusa de 50%. Selecionado se le por cor,
  *  negrito e escala contida; nao selecionado, texto do modo. */
 public static Button pill(Context c,Theme t,String s,View.OnClickListener cb){
  return pill(c,t,s,cb,0,true);}
 public static Button pill(Context c,Theme t,String s,View.OnClickListener cb,int idx,boolean selected){
  Button b=new Button(c);b.setText(s);b.setAllCaps(false);
  b.setGravity(Gravity.CENTER);b.setMinWidth(0);b.setMaxLines(3);
  readableShadow(b,t);b.setTypeface(t.typeface(true));
  b.setTextSize(t.scaledText(15));b.setMinHeight(t.scaled(t.a11y?132:96,t.buttonScale));
  if(t.a11y)b.setContentDescription(s);
  restylePill(b,t,idx,selected);b.setOnClickListener(cb);
  b.setPadding(t.scaled(28,t.buttonScale),t.scaled(16,t.buttonScale),
   t.scaled(28,t.buttonScale),t.scaled(16,t.buttonScale));return b;}
 /** Reaplica a cor do botao sem reconstruir a pagina (ex.: harmonia
  *  selecionada em Cores). Nao selecionado = mesma cor, discreta. */
 public static final int PILL_SELECTED_TAG=0x64767750;
 public static final int PILL_POPUP_TAG=0x64767751;
 public static void restylePill(Button b,Theme t,int idx,boolean selected){
  b.setTag(PILL_SELECTED_TAG,selected);
  // Dentro e fora de janela flutuante: mesmo desenho sem tile
  // (1.70) — so texto com sombra difusa de 50%.
  b.setBackgroundColor(Color.TRANSPARENT);
  int col=t.buttonColor(idx);
  if(selected){
   b.setTextColor(col);
   b.setTypeface(t.typeface(true));
   b.setScaleX(1.05f);b.setScaleY(1.05f); // contida no layout
   b.setShadowLayer(14f,0f,4f,ButtonColors.withAlpha(
    ButtonColors.blend(col,t.dark?0xFF000000:0xFF1B2A3A,.30f),
    TEXT_SHADOW_ALPHA));
  }else{
   b.setTextColor(t.sub());
   b.setTypeface(t.typeface(false));
   b.setScaleX(1f);b.setScaleY(1f);
   readableShadow(b,t);}
 }
 /** Barra deslizante na cor dos botoes, padrao do app. */
 public static SeekBar seek(Context c,Theme t){
  SeekBar sb=new SeekBar(c);
  sb.setProgressTintList(android.content.res.ColorStateList.valueOf(t.buttonColor(0)));
  sb.setThumbTintList(android.content.res.ColorStateList.valueOf(t.buttonColor(1)));
  sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
   ButtonColors.withAlpha(t.text(),70)));
  return sb;}
 /** Grade do MENU no estilo escolhido (grade2/3/4, lista, icones,
  *  texto); grades de conteudo (pastas 3x3, cores) nao usam isto. */
 public static void menuGrid(Context c,Theme t,LinearLayout parent,java.util.List<View> items){
  if(PinterestMenu.active(t)){for(View v:items)parent.addView(v,
   new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));return;}
  grid(c,parent,items,t.menuCols());}
 public static ScrollView scroll(Context c,View inner){ScrollView s=new ScrollView(c);s.setFillViewport(true);s.addView(inner);return s;}
 public static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(28,28,28,160);return l;}
 public static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 public static void grid(Context c,LinearLayout parent,java.util.List<View> items,int cols){
  for(int i=0;i<items.size();i+=cols){LinearLayout r=row(c);for(int j=0;j<cols;j++){View v=j+i<items.size()?items.get(i+j):new Space(c);
   int hh=v.getLayoutParams()!=null&&v.getLayoutParams().height>0?v.getLayoutParams().height:ViewGroup.LayoutParams.WRAP_CONTENT;
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,hh,1);lp.setMargins(10,10,10,10);r.addView(v,lp);}parent.addView(r);}}
 public static Bitmap load(String path,int max){try{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(path,o);int s=1;
  // amostra ate ficar <=2x o alvo: o passo seguinte cairia abaixo
  // do pedido (pixelado); a reducao exata com filtro vem depois
  while(o.outWidth/(s*2)>max||o.outHeight/(s*2)>max)s*=2;
  BitmapFactory.Options o2=new BitmapFactory.Options();o2.inSampleSize=s;
  Bitmap bmp=BitmapFactory.decodeFile(path,o2);
  try{android.media.ExifInterface ex=new android.media.ExifInterface(path);
   int ori=ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);
   int deg=ori==6?90:ori==3?180:ori==8?270:0;
   if(deg!=0&&bmp!=null){Matrix m=new Matrix();m.postRotate(deg);
    Bitmap rot=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);
    if(rot!=bmp)bmp.recycle();bmp=rot;}}
  catch(Exception ignored){}
  // 1.73: a amostragem e potencia de 2 (4000px p/ alvo 1536 vira
  // 1000px, abaixo do pedido e pixelado no zoom). Decodifica
  // acima do alvo e reduz exato com filtro: qualidade cheia no
  // tamanho pedido, sem guardar bitmap maior que o necessario.
  if(bmp!=null&&max>0){
   int bw=bmp.getWidth(),bh=bmp.getHeight(),big=Math.max(bw,bh);
   if(big>max*1.15f){
    float f=(float)max/big;
    Bitmap scaled=Bitmap.createScaledBitmap(bmp,
     Math.max(1,Math.round(bw*f)),Math.max(1,Math.round(bh*f)),true);
    if(scaled!=bmp)bmp.recycle();
    bmp=scaled;}}
  return bmp;}catch(Throwable e){return null;}} // OOM contido, nao crash
 public static String copyUri(Context c,android.net.Uri u,java.io.File dir,String prefix){
  java.io.File f=new java.io.File(dir,prefix+System.nanoTime()+".img");
  try(java.io.InputStream in=c.getContentResolver().openInputStream(u);
      java.io.FileOutputStream out=new java.io.FileOutputStream(f)){
   if(in==null)return null;
   byte[]buf=new byte[32768];int n;long total=0;
   while((n=in.read(buf))>0){total+=n;
    if(total>100L*1024*1024){out.close();f.delete();return null;} // teto
    out.write(buf,0,n);}
   return total>0?f.getAbsolutePath():null;
  }catch(Exception e){f.delete();return null;}} // sem parcial orfao
}
