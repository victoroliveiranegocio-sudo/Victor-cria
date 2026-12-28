package com.victor.victorcria.novo.colors;
import android.content.*;import android.graphics.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Mesclar cores (1.38), tela nova pelo + de Cores, retorno por
 *  gesto. Seleciona cores salvas/extraidas (e da harmonia/material),
 *  ordena as camadas e ajusta a intensidade de cada uma; mostra 4
 *  possibilidades de mistura e salva como paleta nomeada:
 *  1 media ponderada, 2 camadas sobrepostas na ordem (alfa),
 *  3 pigmento (media geometrica, escurece como tinta),
 *  4 luz (screen, clareia como luz). */
public final class MergeScreen{
 private MergeScreen(){}
 static final int MAX_LAYERS=12;
 public static void open(Host h){openWith(h,null);}
 public static void openWith(Host h,List<String> preselect){
  h.show(build(h,preselect),"Mesclar cores",()->build(h,preselect));}
 public static View build(Host h,List<String> preselect){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  // Camadas na ordem escolhida: hex -> intensidade 0..100.
  final LinkedHashMap<String,Integer> layers=new LinkedHashMap<>();
  if(preselect!=null)for(String hx:preselect){
   String n=PalettesScreen.normalizeHex(hx);
   if(n!=null&&layers.size()<MAX_LAYERS)layers.put(n,100);}
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Mesclar cores",28,true));
  col.addView(Ui.sub(c,t,"Toque nas cores para montar as camadas, ordene e ajuste a intensidade. Arraste da borda para voltar."));
  LinearLayout layersBox=new LinearLayout(c);
  layersBox.setOrientation(LinearLayout.VERTICAL);
  LinearLayout resultsBox=new LinearLayout(c);
  resultsBox.setOrientation(LinearLayout.VERTICAL);
  final Runnable[] refresh={null};
  // Fontes de cores: extraida, salvas, harmonia, material.
  Map<String,List<String>> sources=new LinkedHashMap<>();
  List<String> extracted=new ArrayList<>();
  for(String hx:st.list("palette")){
   String n=PalettesScreen.normalizeHex(hx);
   if(n!=null&&!extracted.contains(n))extracted.add(n);}
  if(!extracted.isEmpty())sources.put("Da imagem extraída",extracted);
  List<String> saved=new ArrayList<>();
  for(String[] p:PalettesScreen.palettes(st))
   for(String hx:PalettesScreen.colorsOf(p))
    if(!saved.contains(hx))saved.add(hx);
  if(!saved.isEmpty())sources.put("Das paletas salvas",saved);
  sources.put("Da harmonia atual",ColorsScreen.harmonyHexes(st));
  List<String> material=new ArrayList<>();
  for(String[] m:MaterialScreen.materials(st))
   for(String hx:MaterialScreen.colorsOf(m))
    if(!material.contains(hx))material.add(hx);
  if(!material.isEmpty())sources.put("Do meu material",material);
  final List<Runnable> marks=new ArrayList<>();
  for(Map.Entry<String,List<String>> src:sources.entrySet()){
   col.addView(Ui.text(c,t,src.getKey(),19,true));
   List<View> sw=new ArrayList<>();
   for(String hx:src.getValue()){
    ColorsScreen.Swatch s=new ColorsScreen.Swatch(c,t);
    try{s.set(Color.parseColor(hx));}catch(Exception ignored){}
    Runnable mark=()->{
     boolean on=layers.containsKey(hx);
     // 1.70: numero = posicao na sequencia da mistura (1, 2, 3...)
     int pos=on?new ArrayList<>(layers.keySet()).indexOf(hx)+1:0;
     s.hex.setText(hx+(on?" · "+pos:""));
     s.setOrder(on?""+pos:"·");
     s.root.setAlpha(on?1f:0.55f);};
    mark.run();marks.add(mark);
    s.root.setOnClickListener(v->{
     if(layers.containsKey(hx))layers.remove(hx);
     else if(layers.size()>=MAX_LAYERS){
      h.toast("Limite de "+MAX_LAYERS+" camadas");return;}
     else layers.put(hx,100);
     mark.run();refresh[0].run();});
    sw.add(s.root);}
   Ui.grid(c,col,sw,4);
  }
  col.addView(Ui.text(c,t,"Camadas (ordem e intensidade)",20,true));
  col.addView(layersBox);
  col.addView(Ui.text(c,t,"4 possibilidades",20,true));
  col.addView(resultsBox);
  LinearLayout saveRow=Ui.row(c);
  saveRow.addView(Ui.pill(c,t,"Salvar possibilidades",v->
   PalettesScreen.promptSave(h,possibilities(layers),"Mescla",false,"mescla")));
  saveRow.addView(Ui.pill(c,t,"Salvar cores escolhidas",v->
   PalettesScreen.promptSave(h,new ArrayList<>(layers.keySet()),"Mescla",false,"mescla")));
  col.addView(saveRow);
  refresh[0]=()->{
   for(Runnable m:marks)m.run(); // ✓ acompanha remover/reordenar
   layersBox.removeAllViews();
   if(layers.isEmpty()){
    layersBox.addView(Ui.sub(c,t,"Nenhuma cor escolhida ainda — toque nas cores acima."));
   }
   List<String> order=new ArrayList<>(layers.keySet());
   if(!order.isEmpty()){
    StringBuilder seq=new StringBuilder("Sequência da mistura: ");
    for(int i=0;i<order.size();i++){
     if(i>0)seq.append(" → ");seq.append(i+1);}
    seq.append("  (↑↓ muda a ordem)");
    layersBox.addView(Ui.sub(c,t,seq.toString()));}
   for(int i=0;i<order.size();i++){
    final String hx=order.get(i);final int idx=i;
    LinearLayout rowL=Ui.row(c);
    View chip=new View(c);
    android.graphics.drawable.GradientDrawable bg=
     new android.graphics.drawable.GradientDrawable();
    try{bg.setColor(Color.parseColor(hx));}catch(Exception ignored){}
    chip.setBackground(bg);
    rowL.addView(chip,new LinearLayout.LayoutParams(84,84));
    TextView label=Ui.text(c,t,(idx+1)+". "+hx,16,true);
    rowL.addView(label,new LinearLayout.LayoutParams(0,-2,1));
    rowL.addView(Ui.pill(c,t,"↑",v->move(layers,idx,-1,refresh[0])));
    rowL.addView(Ui.pill(c,t,"↓",v->move(layers,idx,1,refresh[0])));
    rowL.addView(Ui.pill(c,t,"✕",v->{layers.remove(hx);refresh[0].run();}));
    layersBox.addView(rowL);
    LinearLayout intRow=Ui.row(c);
    TextView intLabel=Ui.sub(c,t,"Intensidade "+layers.get(hx)+"%");
    SeekBar sb=Ui.seek(c,t);sb.setMax(100);
    sb.setProgress(layers.get(hx));
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onProgressChanged(SeekBar s,int p,boolean user){
      if(!user)return;
      layers.put(hx,p);intLabel.setText("Intensidade "+p+"%");
      refreshResults(h,resultsBox,layers);}
     public void onStartTrackingTouch(SeekBar s){}
     public void onStopTrackingTouch(SeekBar s){}});
    intRow.addView(intLabel);
    intRow.addView(sb,new LinearLayout.LayoutParams(0,-2,1));
    layersBox.addView(intRow);
   }
   refreshResults(h,resultsBox,layers);
  };
  refresh[0].run();
  h.setPlusOptions(
   new PlusOption("Salvar possibilidades","▦",()->
    PalettesScreen.promptSave(h,possibilities(layers),"Mescla",false,"mescla")),
   new PlusOption("Salvar cores escolhidas","◐",()->
    PalettesScreen.promptSave(h,new ArrayList<>(layers.keySet()),"Mescla",false,"mescla")),
   PlusOption.page("Paletas salvas","▤",()->PalettesScreen.open(h)),
   PlusOption.page("Meu material","✎",()->MaterialScreen.open(h)));
  return Ui.scroll(c,col);
 }
 static void move(LinkedHashMap<String,Integer> layers,int idx,int dir,
   Runnable refresh){
  List<String> order=new ArrayList<>(layers.keySet());
  int to=idx+dir;
  if(to<0||to>=order.size())return;
  Collections.swap(order,idx,to);
  LinkedHashMap<String,Integer> next=new LinkedHashMap<>();
  for(String hx:order)next.put(hx,layers.get(hx));
  layers.clear();layers.putAll(next);
  refresh.run();}
 static void refreshResults(Host h,LinearLayout box,
   LinkedHashMap<String,Integer> layers){
  Context c=h.activity();Theme t=h.theme();
  box.removeAllViews();
  List<String> results=possibilities(layers);
  if(results.isEmpty()){
   box.addView(Ui.sub(c,t,"Escolha ao menos uma cor para ver as misturas."));
   return;}
  String[] names={"1 · Média ponderada","2 · Camadas sobrepostas",
   "3 · Pigmento (tinta)","4 · Luz (screen)"};
  List<View> cells=new ArrayList<>();
  for(int i=0;i<results.size();i++){
   String hx=results.get(i);
   LinearLayout cell=new LinearLayout(c);
   cell.setOrientation(LinearLayout.VERTICAL);
   cell.addView(Ui.sub(c,t,names[i]));
   ColorsScreen.Swatch s=new ColorsScreen.Swatch(c,t);
   try{s.set(Color.parseColor(hx));}catch(Exception ignored){}
   s.root.setOnClickListener(v->PalettesScreen.copyHex(h,hx));
   cell.addView(s.root);
   cells.add(cell);}
  Ui.grid(c,box,cells,2);
  StringBuilder seq=new StringBuilder("Ordem das cores usadas: ");
  int li=0;boolean anyIntensity=false;
  for(Map.Entry<String,Integer> e:layers.entrySet()){
   if(li>0)seq.append(" → ");
   seq.append(++li);
   if(e.getValue()!=100){anyIntensity=true;
    seq.append(" (").append(e.getValue()).append("%)");}}
  if(anyIntensity)seq.append(" — % = intensidade da camada");
  box.addView(Ui.sub(c,t,seq.toString()));
  box.addView(Ui.sub(c,t,"Toque numa possibilidade para copiar o hex."));
 }
 /** As 4 misturas das camadas (ordem e intensidade valem). */
 static List<String> possibilities(LinkedHashMap<String,Integer> layers){
  List<String> out=new ArrayList<>();
  if(layers.isEmpty())return out;
  List<int[]> cols=new ArrayList<>();List<Double> w=new ArrayList<>();
  for(Map.Entry<String,Integer> e:layers.entrySet()){
   int col=Color.parseColor(e.getKey());
   cols.add(new int[]{Color.red(col),Color.green(col),Color.blue(col)});
   w.add(Math.max(0,e.getValue())/100.0);}
  double totalW=0;for(double x:w)totalW+=x;
  if(totalW<=0){ // tudo em 0%: possibilidades = primeira cor
   for(int i=0;i<4;i++)out.add(layers.keySet().iterator().next());
   return out;}
  // 1) media ponderada
  double[] avg=new double[3];
  for(int i=0;i<cols.size();i++)
   for(int ch=0;ch<3;ch++)avg[ch]+=cols.get(i)[ch]*w.get(i)/totalW;
  out.add(hexOf(avg));
  // 2) camadas sobrepostas na ordem: cada cor entra com alfa=intensidade
  double[] over={cols.get(0)[0],cols.get(0)[1],cols.get(0)[2]};
  for(int i=1;i<cols.size();i++){
   double a=w.get(i);
   for(int ch=0;ch<3;ch++)over[ch]=cols.get(i)[ch]*a+over[ch]*(1-a);}
  out.add(hexOf(over));
  // 3) pigmento: media geometrica ponderada (como tinta, escurece)
  double[] pig=new double[3];
  for(int ch=0;ch<3;ch++){
   double log=0;
   for(int i=0;i<cols.size();i++)
    log+=Math.log(cols.get(i)[ch]+1)*w.get(i)/totalW;
   pig[ch]=Math.exp(log)-1;}
  out.add(hexOf(pig));
  // 4) luz: screen acumulado com intensidade
  double[] light={cols.get(0)[0],cols.get(0)[1],cols.get(0)[2]};
  for(int i=1;i<cols.size();i++){
   double a=w.get(i);
   for(int ch=0;ch<3;ch++){
    double screen=255-(255-light[ch])*(255-cols.get(i)[ch])/255.0;
    light[ch]=screen*a+light[ch]*(1-a);}}
  out.add(hexOf(light));
  return out;}
 static String hexOf(double[] rgb){
  int r=clamp(rgb[0]),g=clamp(rgb[1]),b=clamp(rgb[2]);
  return String.format("#%06X",(r<<16)|(g<<8)|b);}
 static int clamp(double v){
  return Math.max(0,Math.min(255,(int)Math.round(v)));}
}
