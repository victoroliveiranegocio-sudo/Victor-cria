package com.victor.victorcria.novo.themes;
import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.board.BoardScreen;
import com.victor.victorcria.novo.folders.*;import java.util.*;
/** Pastas e miniaturas na loja de Temas (1.46): estilo das capas
 *  (panoramica igual ao VICTOR CRIA e os demais, conexoes por
 *  gradiente + blur real em todos), TAMANHO das capas, organizacao
 *  das miniaturas dentro das pastas (padrao Pinterest masonry) e
 *  tamanho das miniaturas, com previa ao vivo usando uma pasta
 *  real. Pagina nova, retorno por gesto de borda. */
public class FolderLayout{
 static final String[][] STYLES={
  {"quadrada","▦","Quadrada"},{"arredondada","▣","Arredondada"},
  {"redonda","◉","Redonda"},{"panoramica","▭","Panorâmica"},
  {"detalhada","☰","Detalhada"}};
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Pastas e miniaturas",28,true));
  col.addView(Ui.sub(c,t,"Capas como no VICTOR CRIA: miniaturas "
   +"conectadas por gradiente com blur real em todos os estilos. "
   +"Dentro da pasta, o padrão é o Pinterest. Arraste da borda "
   +"para voltar."));
  col.addView(Ui.text(c,t,"Estilo das pastas",19,true));
  String curF=FoldersScreen.folderStyle(st);
  List<View> fs=new ArrayList<>();
  for(int i=0;i<STYLES.length;i++){
   final String key=STYLES[i][0];final String name=STYLES[i][2];
   fs.add(Icons.tile(c,t,STYLES[i][1],
    (key.equals(curF)?"✓ ":"")+name,i,v->{
     st.putS("folderStyle",key);h.toast("Pastas: "+name);h.rebuild();}));}
  Ui.grid(c,col,fs,3);
  col.addView(Ui.text(c,t,"Estilo das pranchetas",19,true));
  String curB=BoardScreen.boardStyle(st);
  List<View> bs=new ArrayList<>();
  for(int i=0;i<STYLES.length;i++){
   final String key=STYLES[i][0];final String name=STYLES[i][2];
   bs.add(Icons.tile(c,t,STYLES[i][1],
    (key.equals(curB)?"✓ ":"")+name,i,v->{
     st.putS("boardStyle",key);h.toast("Pranchetas: "+name);
     h.rebuild();}));}
  Ui.grid(c,col,bs,3);
  col.addView(Ui.text(c,t,"Tamanhos",19,true));
  slider(h,col,"Tamanho das capas (pastas e pranchetas)",
   "coverScale",CoverMosaic.coverScale(st));
  slider(h,col,"Tamanho das miniaturas dentro da pasta",
   "thumbScale",FoldersScreen.thumbScale(st));
  col.addView(Ui.text(c,t,"Miniaturas dentro da pasta",19,true));
  String curL=FoldersScreen.thumbLayout(st);
  List<View> ls=new ArrayList<>();
  String[] glyphs={"▦","▦","▦","▦","☰","▭"};
  for(int i=0;i<FoldersScreen.THUMB_LAYOUTS.length;i++){
   final String key=FoldersScreen.THUMB_LAYOUTS[i][0];
   final String name=FoldersScreen.THUMB_LAYOUTS[i][1];
   ls.add(Icons.tile(c,t,glyphs[i],
    (key.equals(curL)?"✓ ":"")+name,i,v->{
     st.putS("thumbLayout",key);h.toast("Miniaturas: "+name);
     h.rebuild();}));}
  Ui.grid(c,col,ls,3);
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Voltar ao padrão",v->{
   st.putS("folderStyle","quadrada");st.putS("boardStyle","quadrada");
   st.putS("thumbLayout","pinterest");
   st.putI("coverScale",100);st.putI("thumbScale",100);
   h.toast("Pastas no padrão");h.rebuild();}));
  col.addView(row);
  // Previa ao vivo com a primeira pasta que tem imagens.
  String sample=null;List<String> sampleImgs=null;
  for(String f:st.list("folders")){
   List<String> imgs=st.list("imgs:"+f);
   if(!imgs.isEmpty()){sample=f;sampleImgs=imgs;break;}}
  if(sample!=null){
   col.addView(Ui.text(c,t,"Prévia — "+sample,19,true));
   int usable=c.getResources().getDisplayMetrics().widthPixels-56;
   int scale=CoverMosaic.coverScale(st);
   int pw,ph;
   if("panoramica".equals(curF)){
    pw=usable-20;
    ph=Math.max(90,(int)(pw*CoverMosaic.PANORAMA_RATIO*scale/100f));
   }else if("detalhada".equals(curF)){
    pw=ph=Math.max(90,150*scale/100);
   }else{
    pw=usable/3-20;ph=Math.max(84,pw*scale/100);
   }
   final String sf=sample;
   Runnable open=()->h.show(FoldersScreen.detail(h,sf),
    "Pasta:"+sf,()->FoldersScreen.detail(h,sf));
   col.addView(CoverMosaic.build(h,sampleImgs,0,curF,pw,ph,
     "imgs:"+sample,"▦",open,null,true),
    new LinearLayout.LayoutParams(pw,ph));
   col.addView(Ui.sub(c,t,CoverMosaic.countLabel(sampleImgs)));
   col.addView(Ui.text(c,t,"Dentro da pasta",17,true));
   FoldersScreen.addThumbs(h,col,sample,
    sampleImgs.subList(0,Math.min(8,sampleImgs.size())));
  }
  h.setPlusOptions(PlusOption.page("Temas","✎",()->h.go("Temas")),
   PlusOption.page("Pastas","▦",()->h.go("Pastas")));
  return Ui.scroll(c,col);
 }
 static void slider(Host h,LinearLayout col,String label,
   String key,int value){
  Context c=h.activity();Theme t=h.theme();
  TextView tv=Ui.text(c,t,label+": "+value+"%",17,true);col.addView(tv);
  SeekBar sb=Ui.seek(c,t);sb.setMax(90); // 70% a 160%
  sb.setProgress(Theme.clampScale(value)-70);
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    if(!u)return;
    tv.setText(label+": "+Theme.clampScale(p+70)+"%");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){
    h.store().putI(key,Theme.clampScale(s.getProgress()+70));
    h.rebuild();}});
  col.addView(sb);
  col.addView(Ui.sub(c,t,"Esquerda: menor • Direita: maior"));
 }
}
