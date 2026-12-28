package com.victor.victorcria.novo.board;
import android.content.*;import android.graphics.*;import android.os.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;import java.util.concurrent.*;
/** Adicionar imagens das pastas do app a prancheta (como o 📥 Pastas
 *  do VICTOR CRIA): escolhe a pasta, toca nas imagens para selecionar
 *  (ou selecionar todas) e importa sem duplicar as que ja estao la.
 *  Extras no +, retorno por gesto. */
public class BoardImport{

 public static View build(Host h,String board){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Adicionar à "+board,24,true));
  col.addView(Ui.sub(c,t,"De qual pasta você quer importar?"));
  PhantomItems.cleanFolders(st,false);
  List<String> folders=st.list("folders");
  if(folders.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhuma pasta com imagens ainda. Adicione da galeria pelo +."));
  List<View> tiles=new ArrayList<>();
  for(int i=0;i<folders.size();i++){final String f=folders.get(i);
   tiles.add(Icons.tile(c,t,"▦",f+"\n"+st.list("imgs:"+f).size()+" imagens",i,
    v->h.show(pick(h,board,f),"Importar de "+f,()->pick(h,board,f))));}
  Ui.grid(c,col,tiles,2);
  h.setPlusOptions(new PlusOption("Adicionar da galeria","＋",
   ()->{st.putS("importBoard",board);h.pickImages(42);}));
  return Ui.scroll(c,col);
 }
 static View pick(Host h,String board,String folder){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  List<String> imgs=PhantomItems.cleanFolderImages(st,folder,false);
  List<String> onBoard=st.list("board:"+board);
  Set<String> sel=new LinkedHashSet<>();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,folder,24,true));
  TextView info=Ui.sub(c,t,"Toque nas imagens para selecionar");
  col.addView(info);
  int cell=(c.getResources().getDisplayMetrics().widthPixels-56)/3-20;
  Map<String,TextView> marks=new HashMap<>();
  Map<String,ImageView> ivs=new HashMap<>();
  Runnable refreshInfo=()->info.setText(sel.isEmpty()
   ?"Toque nas imagens para selecionar"
   :sel.size()+" selecionada(s) — toque em Importar no +");
  List<View> views=new ArrayList<>();
  for(String path:imgs){
   FrameLayout box=new FrameLayout(c);
   ImageView iv=new ImageView(c);
   iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
   box.addView(iv,new FrameLayout.LayoutParams(-1,-1));
   TextView mark=Ui.text(c,t,"✓",22,true);
   mark.setTextColor(0xFFFFFFFF);mark.setShadowLayer(14f,0f,4f,Ui.TEXT_SHADOW_ALPHA<<24); /* sombra difusa 50% */mark.setVisibility(View.GONE);
   FrameLayout.LayoutParams mlp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
   box.addView(mark,mlp);
   boolean already=onBoard.contains(path);
   if(already){
    TextView tag=Ui.sub(c,t,"já está lá");
    tag.setTextColor(0xFFFFFFFF);tag.setShadowLayer(14f,0f,4f,Ui.TEXT_SHADOW_ALPHA<<24); /* sombra difusa 50% */
    box.addView(tag,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START));
    iv.setAlpha(0.45f);}
   ImageLoader.into(iv,path,360);
   box.setOnClickListener(v->{
    if(already){h.toast("Esta imagem já está na prancheta");return;}
    if(sel.contains(path)){sel.remove(path);mark.setVisibility(View.GONE);iv.setAlpha(1f);}
    else{sel.add(path);mark.setVisibility(View.VISIBLE);iv.setAlpha(0.75f);}
    refreshInfo.run();});
   box.setLayoutParams(new LinearLayout.LayoutParams(-1,cell));
   marks.put(path,mark);ivs.put(path,iv);
   views.add(box);}
  if(imgs.isEmpty())col.addView(Ui.sub(c,t,"Esta pasta ainda não tem imagens."));
  Ui.grid(c,col,views,3);
  Runnable doImport=()->{
   if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
   List<String> list=st.list("board:"+board);
   int added=0;
   for(String p:sel){
    if(list.size()>=BoardView.MAX_ITEMS)break;
    if(!list.contains(p)){list.add(p);added++;}}
   st.list("board:"+board,list);
   h.toast(added+" imagem(ns) adicionada(s) à "+board
    +(list.size()>=BoardView.MAX_ITEMS?" (prancheta cheia: 800)":""));
   h.back();};
  h.setPlusOptions(
   new PlusOption("Importar selecionadas","📥",doImport),
   new PlusOption("Selecionar todas","✓",()->{
    for(String p:imgs)if(!onBoard.contains(p)){sel.add(p);
     marks.get(p).setVisibility(View.VISIBLE);ivs.get(p).setAlpha(0.75f);}
    refreshInfo.run();}),
   new PlusOption("Limpar seleção","○",()->{
    for(String p:new ArrayList<>(sel)){
     marks.get(p).setVisibility(View.GONE);ivs.get(p).setAlpha(1f);}
    sel.clear();refreshInfo.run();}));
  return Ui.scroll(c,col);
 }
}
