package com.victor.victorcria.novo.folders;
import android.app.*;import android.content.*;import android.graphics.*;
import android.os.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;import java.util.concurrent.*;
/** Selecionar varias imagens da pasta (como no VICTOR CRIA): enviar
 *  para prancheta, mover para outra pasta ou lixeira, de uma vez.
 *  Extras no +, retorno por gesto. */
public class FolderSelect{
 public static View build(Host h,String folder){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  List<String> imgs=PhantomItems.cleanFolderImages(st,folder,false);
  Set<String> sel=new LinkedHashSet<>();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Selecionar — "+folder,24,true));
  TextView info=Ui.sub(c,t,"Toque nas imagens para selecionar");
  col.addView(info);
  // 1.68: miniaturas das selecionadas sempre visiveis (faixa fixa),
  // igual ao seletor de imagens lidas do site.
  LinearLayout stripRow=new LinearLayout(c);
  stripRow.setOrientation(LinearLayout.HORIZONTAL);
  stripRow.setGravity(Gravity.CENTER_VERTICAL);
  HorizontalScrollView stripScroll=new HorizontalScrollView(c);
  stripScroll.setHorizontalScrollBarEnabled(false);
  stripScroll.addView(stripRow);
  col.addView(Ui.sub(c,t,"Selecionadas:"));
  col.addView(stripScroll,new LinearLayout.LayoutParams(-1,150));
  Runnable refreshStrip=()->{
   stripRow.removeAllViews();
   if(sel.isEmpty()){stripRow.addView(Ui.sub(c,t,"nenhuma ainda"));return;}
   int shown=0;
   for(String path:sel){
    if(shown>=60)break;shown++;
    ImageView thumb=new ImageView(c);
    thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
    ImageLoader.into(thumb,path,160); // 1.89: celula da faixa 132px
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(132,132);
    lp.setMargins(6,6,6,6);stripRow.addView(thumb,lp);}
   if(sel.size()>shown)
    stripRow.addView(Ui.text(c,t,"+"+(sel.size()-shown),18,true));};
  Runnable refresh=()->{info.setText(sel.isEmpty()
   ?"Toque nas imagens para selecionar"
   :sel.size()+" selecionada(s) — ações no +");
   refreshStrip.run();};
  refreshStrip.run();
  int cell=(c.getResources().getDisplayMetrics().widthPixels-56)/3-20;
  // 1.62: pasta grande virtualiza (so visiveis existem, recicladas);
  // a selecao vive no conjunto, nao nas vistas.
  final VirtualGrid[] vgrid={null};
  Map<String,TextView> marks=new HashMap<>();
  Map<String,ImageView> ivs=new HashMap<>();
  if(imgs.size()>FoldersScreen.VIRTUAL_MIN){
   int n=imgs.size();int[][] rects=new int[n][];
   for(int i=0;i<n;i++)
    rects[i]=new int[]{(i%3)*(cell+20)+10,(i/3)*(cell+20)+10,cell,cell};
   int totalH=((n+2)/3)*(cell+20);
   VirtualGrid g=new VirtualGrid(c,new VirtualGrid.Adapter(){
    public int count(){return n;}
    public int[] rect(int i){return rects[i];}
    public int totalHeight(){return totalH;}
    public View create(){
     FrameLayout box=new FrameLayout(c);
     ImageView iv=new ImageView(c);
     iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
     box.addView(iv,new FrameLayout.LayoutParams(-1,-1));
     TextView mark=Ui.text(c,t,"✓",22,true);
     mark.setTextColor(0xFFFFFFFF);mark.setShadowLayer(14f,0f,4f,Ui.TEXT_SHADOW_ALPHA<<24); /* sombra difusa 50% */
     box.addView(mark,new FrameLayout.LayoutParams(-2,-2,
      Gravity.TOP|Gravity.END));
     return box;}
    public void bind(View v,int i){
     String path=imgs.get(i);
     ImageView iv=(ImageView)((FrameLayout)v).getChildAt(0);
     TextView mark=(TextView)((FrameLayout)v).getChildAt(1);
     ImageLoader.into(iv,path,340); // 1.89: celula ~321px
     boolean on=sel.contains(path);
     mark.setVisibility(on?View.VISIBLE:View.GONE);
     iv.setAlpha(on?0.75f:1f);
     v.setOnClickListener(x->{
      if(sel.contains(path))sel.remove(path);else sel.add(path);
      bind(v,i);refresh.run();});
    }});
   vgrid[0]=g;
   col.addView(g,new LinearLayout.LayoutParams(-1,totalH));
  }else{
  List<View> views=new ArrayList<>();
  for(String path:imgs){
   FrameLayout box=new FrameLayout(c);
   ImageView iv=new ImageView(c);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
   box.addView(iv,new FrameLayout.LayoutParams(-1,-1));
   TextView mark=Ui.text(c,t,"✓",22,true);
   mark.setTextColor(0xFFFFFFFF);mark.setShadowLayer(14f,0f,4f,Ui.TEXT_SHADOW_ALPHA<<24); /* sombra difusa 50% */mark.setVisibility(View.GONE);
   box.addView(mark,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
   ImageLoader.into(iv,path,340); // 1.89: celula ~321px
   box.setOnClickListener(v->{
    if(sel.contains(path)){sel.remove(path);mark.setVisibility(View.GONE);iv.setAlpha(1f);}
    else{sel.add(path);mark.setVisibility(View.VISIBLE);iv.setAlpha(0.75f);}
    refresh.run();});
   box.setLayoutParams(new LinearLayout.LayoutParams(-1,cell));
   marks.put(path,mark);ivs.put(path,iv);views.add(box);}
  if(imgs.isEmpty())col.addView(Ui.sub(c,t,"Esta pasta ainda não tem imagens."));
  Ui.grid(c,col,views,3);}
  h.setPlusOptions(
   new PlusOption("Baixar/exportar selecionadas em lote","⬇",()->{
    if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
    exportSelected(h,folder,new ArrayList<>(sel));}),
   new PlusOption("Copiar para pasta do app","▦",()->{
    if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
    List<String> folders=new ArrayList<>(st.list("folders"));
    folders.remove(folder);folders.add("+ Nova pasta do app");
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle("Copiar para qual pasta?")
     .setItems(folders.toArray(new String[0]),(d,w)->{
      if(w==folders.size()-1){
       EditText e=new EditText(c);e.setHint("Nome da pasta");
       Motion.showDialog(new AlertDialog.Builder(c)
        .setTitle("Nova pasta do app").setView(e)
        .setPositiveButton("Copiar",(dd,ww)->{
         String n=e.getText().toString().trim()
          .replace("\t"," ").replace("\n"," ");
         if(n.isEmpty()){h.toast("Dê um nome à pasta");return;}
         copySelected(h,sel,n);})
        .setNegativeButton("Cancelar",null));
      }else copySelected(h,sel,folders.get(w));}));}),
   new PlusOption("Enviar para prancheta","▣",()->{
    if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
    List<String> boards=st.list("boards");
    // Opcao virtual: so nasce se ele escolher (cancelar nao gera vazia).
    if(boards.isEmpty())boards.add("Prancheta 1");
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle("Enviar para qual prancheta?")
     .setItems(boards.toArray(new String[0]),(d,w)->{
      String b=boards.get(w);
      List<String> list=st.list("board:"+b);int added=0,dup=0;
      List<String> allBoards=st.list("boards");
      if(!allBoards.contains(b)){allBoards.add(b);st.list("boards",allBoards);}
      for(String p:sel){
       if(list.contains(p)){dup++;continue;}
       if(list.size()>=800)break;
       list.add(p);added++;}
      st.list("board:"+b,list);
      h.toast(added+" adicionada(s) à "+b+(dup>0?" · "+dup+" já estava(m) lá":""));
      h.back();}));}),
   new PlusOption("Mover para pasta","▦",()->{
    if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
    List<String> folders=new ArrayList<>(st.list("folders"));
    folders.remove(folder);
    if(folders.isEmpty()){h.toast("Não há outra pasta");return;}
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle("Mover para qual pasta?")
     .setItems(folders.toArray(new String[0]),(d,w)->{
      String dest=folders.get(w);
      List<String> from=st.list("imgs:"+folder);
      List<String> to=st.list("imgs:"+dest);
      for(String p:sel){from.remove(p);if(!to.contains(p))to.add(p);}
      st.list("imgs:"+folder,from);st.list("imgs:"+dest,to);
      h.toast(sel.size()+" imagem(ns) movida(s) para "+dest);
      h.back();}));}),
   new PlusOption("Lixeira","♻",()->{
    if(sel.isEmpty()){h.toast("Nenhuma imagem selecionada");return;}
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle("Mover "+sel.size()+" para a lixeira?")
     .setMessage("Ficam 30 dias na lixeira do Perfil.")
     .setPositiveButton("Mover",(d,w)->{
      for(String p:new ArrayList<>(sel))
       ImageActions.toTrashPublic(h,p,"imgs:"+folder);
      h.toast(sel.size()+" imagem(ns) na lixeira");
      h.back();})
     .setNegativeButton("Cancelar",null));}),
   new PlusOption("Selecionar todas","✓",()->{
    sel.addAll(imgs);
    if(vgrid[0]!=null)vgrid[0].refresh();
    else for(String p:imgs){
     marks.get(p).setVisibility(View.VISIBLE);ivs.get(p).setAlpha(0.75f);}
    refresh.run();}),
   new PlusOption("Limpar seleção","○",()->{
    if(vgrid[0]==null)for(String p:new ArrayList<>(sel)){
     marks.get(p).setVisibility(View.GONE);ivs.get(p).setAlpha(1f);}
    sel.clear();
    if(vgrid[0]!=null)vgrid[0].refresh();
    refresh.run();}));
  return Ui.scroll(c,col);
 }

 static void copySelected(Host h,Set<String> sel,String dest){
  Store st=h.store();
  List<String> to=st.list("imgs:"+dest);int added=0;
  for(String p:sel)if(!to.contains(p)){to.add(p);added++;}
  List<String> folders=st.list("folders");
  if(!folders.contains(dest)){folders.add(dest);st.list("folders",folders);}
  st.list("imgs:"+dest,to);
  h.toast(added+" imagem(ns) copiada(s) para "+dest);h.back();}
 /** Imagens ja baixadas: mesmo lote do site — galeria do celular
  *  (Pictures/VICTOR CRIA ou nova pasta) ou pasta do aparelho pelo
  *  ZArchiver (DeviceFolders.choose -> core pickFolderTree: o
  *  core deve tentar o ZArchiver primeiro e so cair no gestor
  *  nativo, com aviso, se ele nao estiver instalado; gestor
  *  nativo como escolha e so p/ backup/Drive). */
 static void exportSelected(Host h,String folder,List<String> paths){
  Context c=h.activity();
  String[] opts={"Galeria do celular · Pictures/VICTOR CRIA",
   "Galeria do celular · Pictures/"+folder,
   "Galeria do celular · Nova pasta…",
   "Pasta do aparelho pelo ZArchiver…"};
  Motion.showDialog(new AlertDialog.Builder(c)
   .setTitle("Exportar "+paths.size()+" imagem(ns) · qualidade original")
   .setItems(opts,(d,w)->{
    if(w==0)exportBatch(h,paths,"Pictures/VICTOR CRIA",null);
    else if(w==1)exportBatch(h,paths,
      "Pictures/"+DeviceFolders.sanitizeSegment(folder,"VICTOR CRIA"),null);
    else if(w==2){
     EditText e=new EditText(c);e.setHint("Nome da pasta na galeria");
     Motion.showDialog(new AlertDialog.Builder(c)
      .setTitle("Nova pasta na galeria").setView(e)
      .setPositiveButton("Exportar",(dd,ww)->{
       String n=e.getText().toString().trim();
       if(n.isEmpty()){h.toast("Dê um nome à pasta");return;}
       exportBatch(h,paths,"Pictures/"
        +DeviceFolders.sanitizeSegment(n,"VICTOR CRIA"),null);})
      .setNegativeButton("Cancelar",null));}
    else DeviceFolders.choose(h,"primary:Pictures",
      tree->exportBatch(h,paths,null,tree));}));}
 static void exportBatch(Host h,List<String> paths,String galleryRel,
   android.net.Uri tree){
  ProgressDialog pd=new ProgressDialog(h.activity());
  pd.setTitle("Exportando imagens");
  pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
  pd.setMax(paths.size());pd.setCancelable(false);
  Motion.showProgress(pd);
  ActionNet.heavy("export:batch",()->{int ok=0;
   for(int i=0;i<paths.size();i++){
    java.io.File f=new java.io.File(paths.get(i));
    boolean saved=galleryRel!=null
     ?ImageActions.exportToGalleryFolder(h.activity(),f,galleryRel)
     :DeviceFolders.writeFile(h.activity(),tree,f,
       ImageActions.mimeOf(f.getAbsolutePath()),
       DeviceFolders.sanitizeName(ImageActions.baseName(f.getName()),"imagem")
        +"-"+System.nanoTime()
        +ImageActions.extForMime(ImageActions.mimeOf(f.getAbsolutePath())));
    if(saved)ok++;
    final int prog=i+1;
    h.activity().runOnUiThread(()->{if(pd.isShowing())pd.setProgress(prog);});}
   final int done=ok;
   h.activity().runOnUiThread(()->{
    try{if(pd.isShowing())pd.dismiss();}catch(Exception ignored){}
    if(!h.activity().isFinishing())
     h.toast(done+" de "+paths.size()+" imagens exportadas");});});}
}
