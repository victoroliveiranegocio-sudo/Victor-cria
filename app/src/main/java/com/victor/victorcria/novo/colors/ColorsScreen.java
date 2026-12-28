package com.victor.victorcria.novo.colors;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.GradientDrawable;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
public class ColorsScreen{
 /** Estado DESTA tela de Cores. Antes era estatico (hue/mode/
  *  wheelRef/amostras): abrir Cores de novo sobrescrevia as
  *  referencias e a tela retida na pilha, ao voltar, girava a roda
  *  atualizando as amostras da OUTRA tela (invisivel). Agora cada
  *  build() tem o seu estado; hue/mode persistem no Store. */
 static class State{
  float hue=210;String mode="Análogas";Wheel wheel;Store store;
  final List<Swatch> harmonySwatches=new ArrayList<>();
  final List<MixCard> mixCards=new ArrayList<>();
  long lastHueSave=0;
  void saveHue(boolean force){
   // 1.54: grava SO ao soltar o dedo / trocar de harmonia. Gravar
   // durante o giro avisava a rede de acao e a pagina se
   // reconstruia debaixo do dedo: a roda se auto resetava.
   if(store!=null&&force){lastHueSave=System.currentTimeMillis();
    store.putI("colorHue",Math.round(hue)%360);}}
 }
 // Respiro entre os botoes de harmonia: sem margem eles encostavam um no
 // outro (print dele); cada botao ganha metade do vao de cada lado.
 static final int HARMONY_BUTTON_GAP=32;
 // Amostras vivas: girar a roda so troca cor/hex no lugar, sem reconstruir
 // a pagina (reconstruir a cada evento do dedo era a tremulacao: removeAllViews,
 // grade nova e decode da foto da paleta por quadro).
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();
  State st=new State();st.store=h.store();
  st.hue=h.store().i("colorHue",210);st.mode=h.store().s("colorMode","Análogas");
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Cores",28,true));
  LinearLayout results=new LinearLayout(c);results.setOrientation(LinearLayout.VERTICAL);
  Wheel wheel=new Wheel(c,st,()->updateColors(st));st.wheel=wheel;
  col.addView(wheel,new LinearLayout.LayoutParams(-1,760));
  String[] modes={"Análogas","Complementar","Tríade","Tetrádica","Quadrada","Monocromática"};
  LinearLayout row=Ui.row(c);row.setPadding(4,14,4,14);
  HorizontalScrollView hs=new HorizontalScrollView(c);hs.setClipToPadding(false);hs.addView(row);
  java.util.Map<String,Button> modeButtons=new java.util.HashMap<>();
  for(int mi=0;mi<modes.length;mi++){final String m=modes[mi];final int idx=mi;
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
   lp.setMargins(HARMONY_BUTTON_GAP/2,8,HARMONY_BUTTON_GAP/2,8);
   Button b=Ui.pill(c,t,m,v->{
    st.saveHue(true); // matiz atual gravada antes de trocar: sem reset
    st.mode=m;h.store().putS("colorMode",m);
    for(java.util.Map.Entry<String,Button> e:modeButtons.entrySet())
     Ui.restylePill(e.getValue(),t,java.util.Arrays.asList(modes).indexOf(e.getKey()),
      e.getKey().equals(m));
    wheel.invalidate();render(h,st,results);},idx,m.equals(st.mode));
   modeButtons.put(m,b);row.addView(b,lp);}
  col.addView(hs);
  // 1.88: coleta da foto mora em pagina propria e independente
  // (ImagePaletteScreen), com espaco p/ analisar a imagem, ate 20
  // cores e ate 20 misturas; Cores fica so com roda/harmonias/
  // mesclas, sem espremer a paleta embaixo da roda.
  LinearLayout extractRow=Ui.row(c);
  extractRow.addView(Ui.pill(c,t,"Extrair paleta de imagem",
   v->ImagePaletteScreen.open(h)));
  col.addView(extractRow);
  col.addView(results);
  render(h,st,results);
  // Opcoes da pagina na janela do + (o MainActivity junta "Inicio"):
  // extrair paleta e acesso direto a pasta Paletas do usuário.
  // Extras no + abrindo tela nova (retorno por gesto), sem poluir
  // a pagina de Cores: paletas nomeadas, mesclar e meu material.
  h.setPlusOptions(
   PlusOption.page("Extrair paleta de imagem","◐",()->ImagePaletteScreen.open(h)),
   PlusOption.page("Paletas salvas","▦",()->PalettesScreen.open(h)),
   PlusOption.page("Mesclar cores","◑",()->MergeScreen.open(h)),
   PlusOption.page("Meu material","✎",()->MaterialScreen.open(h)),
   new PlusOption("Usar harmonia atual nos Temas","◐",()->{
    PalettesScreen.mirrorThemePalette(h.store(),harmonyHexes(h.store()),
     h.store().s("colorMode","Análogas"),"harmonia",false);
    h.toast("Harmonia pronta para Temas aplicar");}),
   PlusOption.page("Paletas do usuário","▤",()->h.go(PaletteSaver.FOLDER)));
  return Ui.scroll(c,col);
 }
 // Fonte unica dos pontos da harmonia: a roda e as amostras leem daqui,
 // entao o numero de marcadores sempre bate com o numero de cores.
 static float[] harmonyOffsets(String mode){
  switch(mode){case "Complementar":return new float[]{0,180};
   case "Tríade":return new float[]{0,120,240};
   case "Tetrádica":return new float[]{0,60,180,240};
   case "Quadrada":return new float[]{0,90,180,270};
   case "Monocromática":return new float[]{0,0,0,0};
   default:return new float[]{-30,0,30};} // Analogas: base no meio
 }
 static int baseIndex(String mode){return mode.equals("Análogas")?1:0;}
 static int harmonyColor(State st,int i,float off,float[] hsv){
  hsv[0]=(st.hue+off+360)%360;
  hsv[1]=st.mode.equals("Monocromática")?.35f+.18f*i:.75f;
  hsv[2]=st.mode.equals("Monocromática")?.55f+.13f*i:.92f;
  return Color.HSVToColor(hsv);
 }
 static List<Integer> harmony(State st){
  float[] offs=harmonyOffsets(st.mode);float[] hsv=new float[3];List<Integer> o=new ArrayList<>();
  for(int i=0;i<offs.length;i++)o.add(harmonyColor(st,i,offs[i],hsv));
  return o;
 }
 /** Harmonia atual a partir do Store (p/ telas novas do pacote). */
 static List<String> harmonyHexes(Store store){
  State st=new State();st.store=store;
  st.hue=store.i("colorHue",210);st.mode=store.s("colorMode","Análogas");
  List<String> out=new ArrayList<>();
  for(int col:harmony(st))out.add(PaletteExtractor.hex(col));
  return out;
 }
 static String hexOf(int color){return String.format("#%06X",color&0xFFFFFF);}
 /** Receita de mescla (1.78, referencia dele): quais cores da
  *  harmonia entram, NA ORDEM numerada, e com que peso. O cartao
  *  mostra nome, pontinhos numerados e formula com hex+peso, e o
  *  resultado e a media ponderada EXATA dessa formula (mesma conta
  *  RGB das mesclas antigas: par 1+1 continua o mesmo resultado). */
 static class Recipe{
  final String name;final int[] idx;final int[] weight;
  Recipe(String name,int[] idx,int[] weight){
   this.name=name;this.idx=idx;this.weight=weight;}}
 // 1.88: mesclas da roda em 8 opcoes (3 e 4 cores) e 7 na
 // Complementar. 3 cores (Analogas/Triade): as 6 de antes +
 // Segunda dobrada (1+2x2+3) e Extremas dobradas (2x1+2+2x3).
 // 4 cores (Tetradica/Quadrada/Monocromatica): as 6 de antes +
 // Par 2+3 e Meio dobrado (1+2x2+2x3+4). Complementar: 7
 // proporcoes equilibradas entre as 2 cores, nome com a conta.
 // Resultado continua a media ponderada RGB exata da formula,
 // pontinhos numerados na ordem e hex verdadeiro, ao vivo no
 // giro da roda (updateColors no mesmo quadro), grade 2 colunas.
 static List<Recipe> recipes(int n){
  List<Recipe> out=new ArrayList<>();
  if(n<2)return out;
  if(n==2){
   out.add(new Recipe("Partes iguais · 1:1",new int[]{0,1},new int[]{1,1}));
   out.add(new Recipe("Primeira dobrada · 2:1",new int[]{0,1},new int[]{2,1}));
   out.add(new Recipe("Segunda dobrada · 1:2",new int[]{0,1},new int[]{1,2}));
   out.add(new Recipe("Primeira triplicada · 3:1",new int[]{0,1},new int[]{3,1}));
   out.add(new Recipe("Segunda triplicada · 1:3",new int[]{0,1},new int[]{1,3}));
   out.add(new Recipe("Primeira reforçada · 3:2",new int[]{0,1},new int[]{3,2}));
   out.add(new Recipe("Segunda reforçada · 2:3",new int[]{0,1},new int[]{2,3}));
   return out;}
  int[] all=new int[n],ones=new int[n],first=new int[n],last=new int[n];
  for(int i=0;i<n;i++){all[i]=i;ones[i]=1;first[i]=i==0?2:1;last[i]=i==n-1?2:1;}
  out.add(new Recipe("Todas · partes iguais",all,ones));
  out.add(new Recipe("Primeira dobrada",all,first));
  out.add(new Recipe("Última dobrada",all,last));
  out.add(new Recipe("Primeira + última",new int[]{0,n-1},new int[]{1,1}));
  out.add(new Recipe("Par 1 + 2",new int[]{0,1},new int[]{1,1}));
  if(n==3){
   out.add(new Recipe("Par 2 + 3",new int[]{1,2},new int[]{1,1}));
   out.add(new Recipe("Segunda dobrada",all,new int[]{1,2,1}));
   out.add(new Recipe("Extremas dobradas",all,new int[]{2,1,2}));}
  if(n>=4){
   out.add(new Recipe("Par 3 + 4",new int[]{2,3},new int[]{1,1}));
   out.add(new Recipe("Par 2 + 3",new int[]{1,2},new int[]{1,1}));
   out.add(new Recipe("Meio dobrado",all,new int[]{1,2,2,1}));}
  return out;}
 // 1.79/1.88: receitas da paleta DA IMAGEM, mesmo cartao/logica
 // das mesclas da roda, ate 20 cartoes quando a paleta coletada
 // tem cores p/ isso (pagina propria ImagePaletteScreen).
 // Coerentes e sem duplicar receita/conta (addRecipe barra idx+
 // pesos repetidos): principais em partes iguais, primeira/
 // ultima dobrada, primeira+ultima, pares vizinhos relevantes
 // (pontas, 2+3, 3+4, meio), segunda/extremas/meio dobrado,
 // trios das pontas, primeira/meio/ultima e proporcoes (2:1,
 // 1:2, triplicada). Paleta menor gera menos, sem inventar cor:
 // 2 cores = 7 proporcoes (como a Complementar), 3 = 8 (como a
 // roda de 3), 4 = 14, 5+ chega aos 20. Resultado = media
 // ponderada RGB exata da formula escrita no cartao.
 static final int MAX_PALETTE_MIXES=20;
 static List<Recipe> paletteRecipes(int n){
  List<Recipe> out=new ArrayList<>();
  if(n<2)return out;
  if(n==2){
   addRecipe(out,new Recipe("Partes iguais · 1:1",new int[]{0,1},new int[]{1,1}));
   addRecipe(out,new Recipe("Primeira dobrada · 2:1",new int[]{0,1},new int[]{2,1}));
   addRecipe(out,new Recipe("Segunda dobrada · 1:2",new int[]{0,1},new int[]{1,2}));
   addRecipe(out,new Recipe("Primeira triplicada · 3:1",new int[]{0,1},new int[]{3,1}));
   addRecipe(out,new Recipe("Segunda triplicada · 1:3",new int[]{0,1},new int[]{1,3}));
   addRecipe(out,new Recipe("Primeira reforçada · 3:2",new int[]{0,1},new int[]{3,2}));
   addRecipe(out,new Recipe("Segunda reforçada · 2:3",new int[]{0,1},new int[]{2,3}));
   return out;}
  int m=Math.min(4,n);
  int[] main=new int[m],ones=new int[m],first=new int[m];
  for(int i=0;i<m;i++){main[i]=i;ones[i]=1;first[i]=i==0?2:1;}
  addRecipe(out,new Recipe("Principais · partes iguais",main,ones));
  addRecipe(out,new Recipe("Primeira dobrada",main,first));
  int[] lastIdx=n>4?new int[]{0,1,2,n-1}:main;
  int[] lastW=new int[lastIdx.length];
  for(int i=0;i<lastIdx.length;i++)lastW[i]=i==lastIdx.length-1?2:1;
  addRecipe(out,new Recipe("Última dobrada",lastIdx,lastW));
  addRecipe(out,new Recipe("Primeira + última",
   new int[]{0,n-1},new int[]{1,1}));
  addRecipe(out,new Recipe("Par 1 + 2",new int[]{0,1},new int[]{1,1}));
  if(n>3)addRecipe(out,new Recipe("Par "+(n-1)+" + "+n,
   new int[]{n-2,n-1},new int[]{1,1}));
  else addRecipe(out,new Recipe("Par 2 + 3",
   new int[]{1,2},new int[]{1,1}));
  if(n==3){
   addRecipe(out,new Recipe("Segunda dobrada",main,new int[]{1,2,1}));
   addRecipe(out,new Recipe("Extremas dobradas",main,new int[]{2,1,2}));
   return out;}
  // 4+ cores: pares vizinhos do meio, dobradas e trios das pontas
  addRecipe(out,new Recipe("Par 2 + 3",new int[]{1,2},new int[]{1,1}));
  addRecipe(out,new Recipe("Par 3 + 4",new int[]{2,3},new int[]{1,1}));
  addRecipe(out,new Recipe("Segunda dobrada",main,new int[]{1,2,1,1}));
  addRecipe(out,new Recipe("Meio dobrado",main,new int[]{1,2,2,1}));
  addRecipe(out,new Recipe("Extremas dobradas",main,new int[]{2,1,1,2}));
  addRecipe(out,new Recipe("Trio 1 + 2 + 3",
   new int[]{0,1,2},new int[]{1,1,1}));
  addRecipe(out,new Recipe("Trio "+(n-2)+" + "+(n-1)+" + "+n,
   new int[]{n-3,n-2,n-1},new int[]{1,1,1}));
  int mid=n/2;
  if(n>=6){
   addRecipe(out,new Recipe("Par do meio · "+(mid+1)+" + "+(mid+2),
    new int[]{mid,mid+1},new int[]{1,1}));
   addRecipe(out,new Recipe("Primeira + meio · 1 + "+(mid+1),
    new int[]{0,mid},new int[]{1,1}));
   addRecipe(out,new Recipe("Meio + última · "+(mid+1)+" + "+n,
    new int[]{mid,n-1},new int[]{1,1}));}
  else if(n==5){
   addRecipe(out,new Recipe("Primeira + meio · 1 + 3",
    new int[]{0,2},new int[]{1,1}));
   addRecipe(out,new Recipe("Meio + última · 3 + 5",
    new int[]{2,4},new int[]{1,1}));}
  int[] first3=new int[m],last3=new int[lastIdx.length];
  for(int i=0;i<m;i++)first3[i]=i==0?3:1;
  for(int i=0;i<lastIdx.length;i++)last3[i]=i==lastIdx.length-1?3:1;
  addRecipe(out,new Recipe("Primeira triplicada",main,first3));
  addRecipe(out,new Recipe("Última triplicada",lastIdx,last3));
  // Proporcoes dos pares das pontas so com 5+ cores: paleta
  // menor nao enche cartao repetindo a mesma conta em outra razao.
  if(n>=5){
   addRecipe(out,new Recipe("Par 1 + 2 · 2:1",new int[]{0,1},new int[]{2,1}));
   addRecipe(out,new Recipe("Par 1 + 2 · 1:2",new int[]{0,1},new int[]{1,2}));
   addRecipe(out,new Recipe("Primeira + última · 2:1",
    new int[]{0,n-1},new int[]{2,1}));
   addRecipe(out,new Recipe("Primeira + última · 1:2",
    new int[]{0,n-1},new int[]{1,2}));
   addRecipe(out,new Recipe("Par "+(n-1)+" + "+n+" · 2:1",
    new int[]{n-2,n-1},new int[]{2,1}));
   addRecipe(out,new Recipe("Par "+(n-1)+" + "+n+" · 1:2",
    new int[]{n-2,n-1},new int[]{1,2}));}
  while(out.size()>MAX_PALETTE_MIXES)out.remove(out.size()-1);
  return out;}
 static void addRecipe(List<Recipe> out,Recipe r){
  for(Recipe o:out){
   if(java.util.Arrays.equals(o.idx,r.idx)
    &&java.util.Arrays.equals(o.weight,r.weight))return;}
  out.add(r);}
 static int weightedMix(int[] cols,Recipe r){
  long red=0,green=0,blue=0,total=0;
  for(int i=0;i<r.idx.length;i++){int col=cols[r.idx[i]],w=r.weight[i];
   red+=(long)Color.red(col)*w;green+=(long)Color.green(col)*w;
   blue+=(long)Color.blue(col)*w;total+=w;}
  // Divisao inteira como a mescla antiga (trunca): par 1+1 da
  // exatamente o mesmo hex de antes, sem mudar 1 unidade.
  return Color.rgb((int)(red/total),(int)(green/total),(int)(blue/total));}
 static String recipeFormula(int[] cols,Recipe r){
  StringBuilder f=new StringBuilder();
  for(int i=0;i<r.idx.length;i++){if(i>0)f.append(" + ");
   if(r.weight[i]>1)f.append(r.weight[i]).append("×");
   f.append(hexOf(cols[r.idx[i]]));}
  return f.toString();}
 // Estrutura (titulo + grades) so nasce ao abrir a pagina ou trocar a
 // harmonia; durante o giro quem muda e updateColors(), no lugar.
 static void render(Host h,State st,LinearLayout out){
  out.removeAllViews();Context c=h.activity();Theme t=h.theme();
  st.harmonySwatches.clear();st.mixCards.clear();
  out.addView(Ui.text(c,t,st.mode,20,true));
  int n=harmonyOffsets(st.mode).length;List<View> sw=new ArrayList<>();
  // 1.70: ordem das cores numerada (1 -> 2 -> 3) na harmonia, nos
  // pontos da roda e em cada mescla (ex.: 1+2), sem poluir: so o
  // numero pequeno acima da amostra. Vale p/ harmonias futuras,
  // pois nasce da mesma lista de deslocamentos.
  StringBuilder seq=new StringBuilder("Ordem das cores: ");
  for(int i=0;i<n;i++){if(i>0)seq.append(" → ");seq.append(i+1);}
  out.addView(Ui.sub(c,t,seq.toString()));
  for(int i=0;i<n;i++){Swatch s=new Swatch(c,t);s.setOrder(""+(i+1));
   st.harmonySwatches.add(s);sw.add(s.root);}
  Ui.grid(c,out,sw,Math.min(4,sw.size()));
  // 1.78: mesclas como cartoes de receita (referencia dele), 2 por
  // linha: cor resultante arredondada, hex, nome da receita,
  // pontinhos numerados na ordem e formula com hex e pesos.
  out.addView(Ui.text(c,t,"Mesclas desta combinação",20,true));
  out.addView(Ui.sub(c,t,
   "Cada cartão mostra a receita: cores na ordem e proporção usadas"));
  List<View> mx=new ArrayList<>();
  for(Recipe r:recipes(n)){MixCard card=new MixCard(c,t,r);
   st.mixCards.add(card);mx.add(card.root);}
  Ui.grid(c,out,mx,2);
  updateColors(st);
 }
 // Tempo real sincronizado: pontos da roda, amostras e mesclas leem o
 // mesmo hue no mesmo quadro; nada de layout novo, so cor e hex.
 static void updateColors(State st){
  float[] offs=harmonyOffsets(st.mode);float[] hsv=new float[3];
  int[] cols=new int[offs.length];
  for(int i=0;i<offs.length;i++){
   cols[i]=harmonyColor(st,i,offs[i],hsv);
   if(i<st.harmonySwatches.size())st.harmonySwatches.get(i).set(cols[i]);}
  // Cartoes de receita no mesmo quadro do giro: resultado, hex,
  // pontinhos e formula leem as cores atuais, sem layout novo.
  for(MixCard card:st.mixCards)card.set(cols);
 }
 /** Cartao de receita da mescla: nasce uma vez por harmonia; no
  *  giro so trocam cor resultante, hex, pontinhos e formula. */
 static class MixCard{
  final LinearLayout root;final Recipe recipe;
  final GradientDrawable resultBg;final TextView resultHex,formula;
  final GradientDrawable[] dotBgs;final TextView[] dots;
  MixCard(Context c,Theme t,Recipe recipe){this.recipe=recipe;
   root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);
   root.setPadding(26,26,26,22);root.setBackground(Ui.glass(t,44));
   View result=new View(c);resultBg=new GradientDrawable();
   resultBg.setCornerRadius(36);result.setBackground(resultBg);
   root.addView(result,new LinearLayout.LayoutParams(-1,150));
   resultHex=Ui.text(c,t,"#000000",18,true);
   resultHex.setPadding(2,14,2,0);root.addView(resultHex);
   TextView name=Ui.text(c,t,recipe.name,16,true);
   name.setPadding(2,0,2,8);name.setMinLines(2);root.addView(name);
   LinearLayout dotRow=Ui.row(c);
   dotBgs=new GradientDrawable[recipe.idx.length];
   dots=new TextView[recipe.idx.length];
   for(int i=0;i<recipe.idx.length;i++){
    TextView dot=Ui.text(c,t,""+(recipe.idx[i]+1),13,true);
    dot.setGravity(Gravity.CENTER);dot.setPadding(0,0,0,0);
    dotBgs[i]=new GradientDrawable();dotBgs[i].setShape(GradientDrawable.OVAL);
    dot.setBackground(dotBgs[i]);dots[i]=dot;
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(52,52);
    lp.setMargins(0,4,14,10);dotRow.addView(dot,lp);}
   root.addView(dotRow);
   formula=Ui.sub(c,t,"");formula.setPadding(2,2,2,2);
   formula.setMinLines(2);root.addView(formula);}
  void set(int[] cols){
   int result=weightedMix(cols,recipe);
   resultBg.setColor(result);
   String hx=hexOf(result);
   if(!hx.equals(resultHex.getText().toString()))resultHex.setText(hx);
   for(int i=0;i<recipe.idx.length;i++){int col=cols[recipe.idx[i]];
    dotBgs[i].setColor(col);
    double lum=(0.299*Color.red(col)+0.587*Color.green(col)
     +0.114*Color.blue(col))/255.0;
    dots[i].setTextColor(lum>0.62?0xFF111111:0xFFFFFFFF);}
   String f=recipeFormula(cols,recipe);
   if(!f.equals(formula.getText().toString())){
    formula.setText(f);
    root.setContentDescription(recipe.name+": "+f+" = "+hx);}}}
 static class Swatch{
  final LinearLayout root;final GradientDrawable bg;final TextView hex;
  TextView order; // numero da ordem, so nasce quando pedido
  /** Rotulo de ordem (1, 2, 1+2...) acima da amostra, pequeno e
   *  legivel com a sombra difusa padrao; sem tile/borda. */
  void setOrder(String label){
   if(order==null){
    order=Ui.text(root.getContext(),lastTheme,label,13,true);
    order.setGravity(Gravity.CENTER);order.setPadding(4,2,4,2);
    root.addView(order,0,new LinearLayout.LayoutParams(-1,-2));}
   else if(!label.equals(order.getText().toString()))
    order.setText(label);}
  Theme lastTheme;
  Swatch(Context c,Theme t){lastTheme=t;
   root=new LinearLayout(c);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);
   View v=new View(c);bg=new GradientDrawable();v.setBackground(bg); // amostra sem borda
   root.addView(v,new LinearLayout.LayoutParams(-1,180));
   hex=Ui.sub(c,t,"#000000");
   // Largura cheia: trocar o hex nao muda medida nem treme; fonte do app.
   hex.setGravity(Gravity.CENTER);
   root.addView(hex,new LinearLayout.LayoutParams(-1,-2));}
  void set(int color){bg.setColor(color);
   hex.setText(String.format("#%06X",color&0xFFFFFF));}
 }
 static class Wheel extends View{
  final State st;final Runnable cb;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path path=new Path();final float[] hsv=new float[3];
  float cx,cy,r;boolean framePending;
  Wheel(Context c,State st,Runnable cb){super(c);this.st=st;this.cb=cb;}
  protected void onSizeChanged(int w,int h,int ow,int oh){
   cx=w/2f;cy=h/2f;r=Math.min(cx,cy)-30;
   int[] cols=new int[13];for(int i=0;i<13;i++)cols[i]=Color.HSVToColor(new float[]{i*30,.8f,.95f});
   paint.setShader(new SweepGradient(cx,cy,cols,null));}
  // Posicao de cada marcador: angulo = matiz+deslocamento da harmonia;
  // monocromatica varia o raio (mesma matiz, saturacao/valor crescentes).
  float markerR(int i){return st.mode.equals("Monocromática")?r*(.34f+.16f*i):r*.82f;}
  void drawHarmonyMarkers(Canvas cv){
   float[] offs=harmonyOffsets(st.mode);
   float[] xs=new float[offs.length],ys=new float[offs.length];
   for(int i=0;i<offs.length;i++){
    double a=Math.toRadians(st.hue+offs[i]);float rr=markerR(i);
    xs[i]=cx+(float)Math.cos(a)*rr;ys[i]=cy+(float)Math.sin(a)*rr;}
   Paint p=paint;p.setShader(null);
   // Linhas ligando os pontos: poligono fechado (triade/tetradica/quadrada),
   // reta pelo centro (complementar), leque (analogas), raio (monocromatica).
   p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
   for(int pass=0;pass<2;pass++){
    p.setColor(pass==0?0x66000000:0xE6FFFFFF);p.setStrokeWidth(pass==0?9f:4.5f);
    path.reset();path.moveTo(xs[0],ys[0]);
    for(int i=1;i<xs.length;i++)path.lineTo(xs[i],ys[i]);
    if(xs.length>2&&!st.mode.equals("Análogas")&&!st.mode.equals("Monocromática"))path.close();
    cv.drawPath(path,p);}
   // Marcadores: anel branco, contorno escuro e miolo na cor da harmonia;
   // o ponto base e maior para se distinguir dos demais.
   for(int i=0;i<xs.length;i++){
    float mr=i==baseIndex(st.mode)?36f:29f;
    p.setStyle(Paint.Style.FILL);p.setColor(0xFFFFFFFF);
    cv.drawCircle(xs[i],ys[i],mr,p);
    p.setColor(harmonyColor(st,i,offs[i],hsv));cv.drawCircle(xs[i],ys[i],mr-8f,p);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3f);p.setColor(0x99000000);
    cv.drawCircle(xs[i],ys[i],mr-1.5f,p);
    // Numero da ordem dentro do ponto, contraste pela cor dele.
    int mc=harmonyColor(st,i,offs[i],hsv);
    double lum=(0.299*Color.red(mc)+0.587*Color.green(mc)
     +0.114*Color.blue(mc))/255.0;
    p.setStyle(Paint.Style.FILL);
    p.setColor(lum>0.62?0xFF111111:0xFFFFFFFF);
    p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);
    p.setTextSize(mr*0.95f);
    Paint.FontMetrics fm=p.getFontMetrics();
    cv.drawText(""+(i+1),xs[i],
     ys[i]-(fm.ascent+fm.descent)/2f,p);}}
  protected void onDraw(Canvas cv){
   paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFFFFF);
   if(paint.getShader()==null)onSizeChanged(getWidth(),getHeight(),0,0);
   cv.drawCircle(cx,cy,r,paint);
   Shader sh=paint.getShader();drawHarmonyMarkers(cv);paint.setShader(sh);}
  // Um quadro por vsync: eventos do dedo mais rapidos que a tela sao
  // juntados no proximo quadro, com o angulo mais recente (sem salto,
  // sem fila atrasada) e amostras/mesclas atualizando no mesmo quadro.
  void scheduleFrame(){
   if(framePending)return;framePending=true;
   postOnAnimation(()->{framePending=false;invalidate();cb.run();});}
  public boolean onTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
    if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    st.saveHue(true); // soltar o dedo grava a matiz final
    scheduleFrame();return true;}
   if(a!=MotionEvent.ACTION_DOWN&&a!=MotionEvent.ACTION_MOVE)return true;
   // A pagina nao rola junto com o giro (era parte da tremulacao).
   if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
   float dx=e.getX()-cx,dy=e.getY()-cy;
   // Perto do centro o angulo e instavel: mantem a matiz em vez de pirar.
   if(dx*dx+dy*dy>r*r*.0144f)
    st.hue=(float)(Math.toDegrees(Math.atan2(dy,dx))+360)%360;
   scheduleFrame();return true;}}
}
