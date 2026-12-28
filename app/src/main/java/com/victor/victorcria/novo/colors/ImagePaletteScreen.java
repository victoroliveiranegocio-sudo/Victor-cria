package com.victor.victorcria.novo.colors;
import android.content.*;import android.graphics.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Pagina NOVA e independente da coleta de paleta a partir de foto
 *  (1.88, pedido dele): antes a paleta da imagem morava espremida
 *  embaixo da roda na pagina Cores. Aqui a foto tem espaco de tela
 *  p/ analisar, com ate 20 cores unicas coletadas e ate 20 cartoes
 *  de mistura das cores coletadas (mesmo MixCard da roda: resultado,
 *  hex, receita, pontinhos numerados na ordem e formula com pesos,
 *  conta verdadeira). Entrada pela pagina Cores ("Extrair paleta de
 *  imagem", botao e +) e segurando numa imagem de pasta/prancheta/
 *  visualizador ("Gerar paleta da imagem", core/ImageActions ->
 *  Host.openImagePalette). Voltar retorna onde estava (pilha de
 *  telas vivas retidas, rolagem/estado da pagina de tras intactos).
 *  Salvar em Paletas do usuario e EXATAMENTE o de antes
 *  (PaletteSaver sem mudar): a imagem gerada salva nas pastas do
 *  app permanece igual, paletas antigas e backup antigo intactos,
 *  backup novo guarda as mesmas chaves palette/paletteImage. */
public final class ImagePaletteScreen{
 private ImagePaletteScreen(){}
 public static final String TITLE="Paleta da imagem";

 public static void open(Host h){
  h.show(build(h),TITLE,()->build(h));}

 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,TITLE,28,true));
  col.addView(Ui.sub(c,t,
   "Colete as cores de uma foto: até 20 cores únicas e até 20 "
   +"misturas delas, com receita e fórmula de cada resultado. "
   +"Arraste da borda para voltar."));
  LinearLayout pickRow=Ui.row(c);pickRow.setPadding(4,14,4,6);
  pickRow.addView(Ui.pill(c,t,"Escolher foto da galeria",
   v->h.pickImage(35)));
  col.addView(pickRow);
  List<String> hexes=h.store().list("palette");
  if(hexes.isEmpty()){
   col.addView(Ui.sub(c,t,
    "Nenhuma paleta coletada ainda. Escolha uma foto acima, ou "
    +"segure numa imagem de uma pasta e toque em "
    +"“Gerar paleta da imagem”."));
   plusOptions(h,hexes);
   return Ui.scroll(c,col);}
  String palettePath=h.store().s("paletteImage","");
  if(!palettePath.isEmpty()){
   ImageView iv=new ImageView(c);
   // Espaco de tela p/ analisar a foto inteira (sem recorte):
   // altura grande, foto contida, decode fora da UI.
   iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
   ImageActions.attach(h,iv,palettePath,"paletteImage");
   col.addView(iv,new LinearLayout.LayoutParams(-1,780));
   ImageLoader.into(iv,palettePath,1080);}
  // Paleta gerada acessivel p/ Temas aplicar (chave themePalette),
  // so quando a extracao muda: abrir a pagina nao sobrescreve uma
  // mescla/harmonia guardada depois dela (mesmo comportamento de
  // quando a paleta morava na pagina Cores).
  PalettesScreen.mirrorThemePalette(h.store(),hexes,
   "Paleta da imagem","extraida",true);
  col.addView(Ui.text(c,t,"Cores coletadas · "+hexes.size(),20,true));
  List<View> sw=new ArrayList<>();
  // Cores validas na ordem numerada da grade: os pontinhos dos
  // cartoes de mistura leem esta mesma lista, numero bate numero
  // (hex invalido de backup antigo nao abre buraco na numeracao).
  List<Integer> cols=new ArrayList<>();
  for(int hi=0;hi<hexes.size();hi++){String hx=hexes.get(hi);
   int color;try{color=Color.parseColor(hx);}catch(Exception e){continue;}
   cols.add(color);
   ColorsScreen.Swatch s=new ColorsScreen.Swatch(c,t);
   s.set(color);s.setOrder(""+cols.size());
   s.root.setOnClickListener(x->{
    ClipboardManager cm=(ClipboardManager)c
     .getSystemService(Context.CLIPBOARD_SERVICE);
    if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("cor",hx));
    float[] hsv=new float[3];Color.colorToHSV(color,hsv);
    // Matiz guardada p/ a roda de Cores abrir nela (como antes,
    // quando tocar na cor usava a matiz na roda da mesma pagina).
    h.store().putI("colorHue",Math.round(hsv[0])%360);
    h.toast(hx+" copiado");});
   sw.add(s.root);}
  LinearLayout saveRow=Ui.row(c);saveRow.setPadding(4,18,4,6);
  saveRow.addView(Ui.pill(c,t,"Salvar em Paletas do usuário",
   v->h.toast(PaletteSaver.save(h,hexes))));
  col.addView(saveRow);
  Ui.grid(c,col,sw,4);
  col.addView(Ui.sub(c,t,
   "Toque numa cor para copiar o hex e usar a matiz na roda de Cores"));
  // Misturas da paleta coletada: ate 20 cartoes de receita iguais
  // aos da roda (resultado, hex, pontinhos numerados na ordem,
  // formula com pesos; resultado = media ponderada exata da
  // formula). Paleta menor gera menos cartoes, sem inventar cor
  // nem duplicar receita/conta (ColorsScreen.paletteRecipes).
  if(cols.size()>=2){
   int[] arr=new int[cols.size()];
   for(int i=0;i<arr.length;i++)arr[i]=cols.get(i);
   List<ColorsScreen.Recipe> mixes=ColorsScreen.paletteRecipes(arr.length);
   col.addView(Ui.text(c,t,"Misturas da paleta da imagem",20,true));
   col.addView(Ui.sub(c,t,
    mixes.size()+" misturas das cores coletadas: receita, ordem e "
    +"proporção de cada uma"));
   List<View> mx=new ArrayList<>();
   for(ColorsScreen.Recipe r:mixes){
    ColorsScreen.MixCard card=new ColorsScreen.MixCard(c,t,r);
    card.set(arr);mx.add(card.root);}
   Ui.grid(c,col,mx,2);}
  plusOptions(h,hexes);
  return Ui.scroll(c,col);
 }

 static void plusOptions(Host h,List<String> hexes){
  h.setPlusOptions(
   new PlusOption("Escolher foto da galeria","◐",()->h.pickImage(35)),
   new PlusOption("Salvar em Paletas do usuário","▤",
    ()->h.toast(PaletteSaver.save(h,hexes))),
   PlusOption.page("Paletas salvas","▦",()->PalettesScreen.open(h)),
   PlusOption.page("Paletas do usuário","▤",
    ()->h.go(PaletteSaver.FOLDER)));}
}
