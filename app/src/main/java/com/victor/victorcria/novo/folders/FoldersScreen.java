package com.victor.victorcria.novo.folders;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;
import android.text.TextUtils;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.io.File;import java.util.*;
import java.util.concurrent.*;
/** Pastas em grade 3x3: cada pasta mostra as miniaturas contidas nela
 *  (mosaico de até 4 prévias) e, aberta, as imagens também ficam em
 *  grade 3x3 quadrada com brecha entre elas. Busca, ordenação e estilo
 *  das pastas (quadrada padrão, arredondada, redonda, panorâmica,
 *  detalhada) são extras do botão +; o padrão não muda. */
public class FoldersScreen{
 // Grade 3x3 das pastas e das imagens dentro da pasta.
 static final int FOLDER_GRID_COLS=3;
 // miniaturas: core/ImageLoader (coalesce + cache por bytes + poda)
 // busca da sessao (nao persiste: reabrir o app volta a lista inteira)
 private static String folderQuery="",imgQuery="",imgQueryFolder=null;

 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  prewarmRatios(h); // 1.89: proporcoes fora da UI (ver abaixo)
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Pastas",28,true));
  List<String> all=pruneEmptyFolders(st);
  List<String> folders=displayFolders(st,all);
  if(!folderQuery.isEmpty())
   col.addView(Ui.sub(c,t,"Busca: "+folderQuery+" · "+folders.size()
    +(folders.size()==1?" pasta":" pastas")));
  String style=folderStyle(st);
  int cols=("panoramica".equals(style)||"detalhada".equals(style))?1:FOLDER_GRID_COLS;
  List<View> tiles=new ArrayList<>();
  for(int i=0;i<folders.size();i++){final String f=folders.get(i);
   tiles.add(folderTile(h,f,st.list("imgs:"+f),i,style));}
  if(folders.isEmpty())
   col.addView(Ui.sub(c,t,all.isEmpty()
    ?"Nenhuma pasta. Crie pelo botão +."
    :"Nenhuma pasta encontrada."));
  Ui.grid(c,col,tiles,cols);
  List<PlusOption> opts=new ArrayList<>();
  opts.add(new PlusOption("Nova pasta","＋",()->newFolder(h)));
  opts.add(new PlusOption("Estilo das pastas","▦",()->styleFolders(h)));
  opts.add(PlusOption.page("Pastas e miniaturas (Temas)","▭",
   ()->h.show(com.victor.victorcria.novo.themes.FolderLayout.build(h),
    "Pastas e miniaturas",
    ()->com.victor.victorcria.novo.themes.FolderLayout.build(h))));
  opts.add(new PlusOption("Buscar pasta","⌕",()->searchFolders(h)));
  opts.add(new PlusOption("Ordenar pastas","⇅",()->sortFolders(h)));
  if(!folderQuery.isEmpty())
   opts.add(new PlusOption("Limpar busca","○",
    ()->{folderQuery="";h.rebuild();}));
  h.setPlusOptions(opts.toArray(new PlusOption[0]));
  return Ui.scroll(c,col);
 }
 /** Remove pastas vazias (1.43, pedido dele: as duas vazias do
  *  print) e duplicadas/sem nome. Pasta recem-criada de proposito
  *  pelo usuario ganha a marca folderKeep:<nome> e fica ate receber
  *  imagem (ai a marca sai; se esvaziar depois, sai na proxima
  *  visita). Pastas de sistema vazias (Referencias, Paletas,
  *  etc.) saem e renascem sozinhas quando usadas.
  *  So grava se algo mudou: sem laco de reconstrucao na rede. */
 static List<String> pruneEmptyFolders(Store st){
  // 1.66: fonte unica core/PhantomItems — imagem fantasma sai,
  // pasta vazia sem marca sai, orfa com imagens volta a aparecer.
  PhantomItems.cleanFolders(st,false);
  return st.list("folders");
 }
 /** Marca pasta criada de proposito: vazia ela nao e removida. */
 public static void keepEmpty(Store st,String name){
  if(name!=null&&!name.trim().isEmpty())
   st.putB("folderKeep:"+name.trim(),true);
 }
 /** Estilo guardado em chave simples (folderStyle) p/ entrar no
  *  backup como as outras preferencias; sem chave = quadrada atual. */
 public static String folderStyle(Store st){
  String s=st.s("folderStyle","quadrada");
  switch(s){
   case "arredondada":case "redonda":
   case "panoramica":case "detalhada":return s;
   default:return "quadrada";
  }
 }
 public static void styleFolders(Host h){
  Store st=h.store();
  String[][] styles={{"quadrada","Quadrada (padrão)"},
   {"arredondada","Arredondada"},{"redonda","Redonda"},
   {"panoramica","Panorâmica"},{"detalhada","Detalhada"}};
  String cur=folderStyle(st);
  String[] labels=new String[styles.length];
  for(int i=0;i<styles.length;i++)
   labels[i]=(styles[i][0].equals(cur)?"✓ ":"")+styles[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Estilo das pastas").setItems(labels,(d,w)->{
    st.putS("folderStyle",styles[w][0]);
    h.toast("Estilo: "+styles[w][1]);h.rebuild();}));
 }
 static String cleanName(String n){
  // \n separa as listas do Store e \t os campos da lixeira
  return n==null?"":n.replaceAll("[\\n\\r\\t]"," ").trim();}
 static void newFolder(Host h){
  Context c=h.activity();Store st=h.store();
  EditText e=new EditText(c);e.setHint("Nome da pasta");
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Nova pasta").setView(e)
   .setPositiveButton("Criar",(d,w)->{
    String n=cleanName(e.getText().toString());
    if(n.isEmpty()){h.toast("Nome vazio");return;}
    List<String> f=st.list("folders");
    if(f.contains(n)){h.toast("Pasta já existe");return;}
    f.add(n);st.list("folders",f);keepEmpty(st,n);
    st.p.edit().remove("folderRenamedFrom:"+n).apply();
    h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 // ---------- busca / ordenacao (so exibicao, nao mexe nos dados) ----------
 static List<String> displayFolders(Store st,List<String> all){
  List<String> out=new ArrayList<>();
  String q=folderQuery.toLowerCase(Locale.ROOT);
  for(String f:all)
   if(q.isEmpty()||f.toLowerCase(Locale.ROOT).contains(q))out.add(f);
  String sort=st.s("folderSort","padrao");
  if("nome".equals(sort))
   out.sort(String.CASE_INSENSITIVE_ORDER);
  else if("nome-desc".equals(sort))
   out.sort(Collections.reverseOrder(String.CASE_INSENSITIVE_ORDER));
  else if("mais".equals(sort)||"menos".equals(sort)){
   Map<String,Integer> counts=new HashMap<>();
   for(String f:out)counts.put(f,st.list("imgs:"+f).size());
   out.sort((a,b)->"mais".equals(sort)
    ?Integer.compare(counts.get(b),counts.get(a))
    :Integer.compare(counts.get(a),counts.get(b)));
  }
  return out;
 }
 static List<String> displayImgs(Store st,String folder){
  List<String> all=PhantomItems.cleanFolderImages(st,folder,false);
  List<String> out=new ArrayList<>();
  String q=folder.equals(imgQueryFolder)
   ?imgQuery.toLowerCase(Locale.ROOT):"";
  for(String p:all)
   if(q.isEmpty()||ImageActions.baseName(p)
    .toLowerCase(Locale.ROOT).contains(q))out.add(p);
  String sort=st.s("imgSort","padrao");
  if("nome".equals(sort))
   out.sort((a,b)->ImageActions.baseName(a)
    .compareToIgnoreCase(ImageActions.baseName(b)));
  else if("recentes".equals(sort)||"antigas".equals(sort)){
   Map<String,Long> times=new HashMap<>();
   for(String p:out)times.put(p,new File(p).lastModified());
   out.sort((a,b)->"recentes".equals(sort)
    ?Long.compare(times.get(b),times.get(a))
    :Long.compare(times.get(a),times.get(b)));
  }
  return out;
 }
 static void searchFolders(Host h){
  Context c=h.activity();
  EditText e=new EditText(c);e.setHint("Nome da pasta");
  e.setText(folderQuery);e.setSelectAllOnFocus(true);
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Buscar pasta")
   .setView(e)
   .setPositiveButton("Buscar",(d,w)->{
    folderQuery=cleanName(e.getText().toString());h.rebuild();})
   .setNeutralButton("Limpar",(d,w)->{folderQuery="";h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 static void sortFolders(Host h){
  Store st=h.store();
  String[][] opts={{"padrao","Padrão"},{"nome","Nome (A–Z)"},
   {"nome-desc","Nome (Z–A)"},{"mais","Mais imagens"},
   {"menos","Menos imagens"}};
  String cur=st.s("folderSort","padrao");
  String[] labels=new String[opts.length];
  for(int i=0;i<opts.length;i++)
   labels[i]=(opts[i][0].equals(cur)?"✓ ":"")+opts[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Ordenar pastas").setItems(labels,(d,w)->{
    st.putS("folderSort",opts[w][0]);h.rebuild();}));
 }
 static void searchImages(Host h,String folder){
  Context c=h.activity();
  EditText e=new EditText(c);e.setHint("Nome da imagem");
  e.setText(folder.equals(imgQueryFolder)?imgQuery:"");
  e.setSelectAllOnFocus(true);
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Buscar imagem")
   .setView(e)
   .setPositiveButton("Buscar",(d,w)->{
    imgQuery=cleanName(e.getText().toString());
    imgQueryFolder=folder;h.rebuild();})
   .setNeutralButton("Limpar",(d,w)->{imgQuery="";h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 static void sortImages(Host h){
  Store st=h.store();
  String[][] opts={{"padrao","Padrão"},{"nome","Nome (A–Z)"},
   {"recentes","Mais recentes"},{"antigas","Mais antigas"}};
  String cur=st.s("imgSort","padrao");
  String[] labels=new String[opts.length];
  for(int i=0;i<opts.length;i++)
   labels[i]=(opts[i][0].equals(cur)?"✓ ":"")+opts[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Ordenar imagens").setItems(labels,(d,w)->{
    st.putS("imgSort",opts[w][0]);h.rebuild();}));
 }

 /** Cartão da pasta: mosaico com as miniaturas contidas + nome e contagem.
  *  Quadrada (padrão) é o visual de sempre; os outros estilos só
  *  mudam forma/tamanho do mosaico quando escolhidos no +. */
 private static View folderTile(Host h,String folder,List<String> imgs,int idx,String style){
  Context c=h.activity();Theme t=h.theme();
  if("detalhada".equals(style))return detailedTile(h,folder,imgs,idx);
  LinearLayout tile=new LinearLayout(c);tile.setOrientation(LinearLayout.VERTICAL);
  tile.setPadding(0,0,0,6); // sem cartao/borda: so miniaturas + nome
  Runnable open=()->h.show(detail(h,folder),"Pasta:"+folder,()->detail(h,folder));
  tile.setOnClickListener(v->open.run());
  tile.setLongClickable(true);
  tile.setOnLongClickListener(v->{
   v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   folderOptions(h,folder);return true;});
  int width=c.getResources().getDisplayMetrics().widthPixels;
  int scale=CoverMosaic.coverScale(h.store());
  int previewW,previewH;
  if("panoramica".equals(style)){
   // Faixa larga igual ao VICTOR CRIA: 1 coluna, 4 fotos, altura
   // 0,36 da largura, tamanho ajustavel em Temas.
   previewW=Math.max(200,width-56-20);
   previewH=Math.max(90,(int)(previewW*CoverMosaic.PANORAMA_RATIO
    *scale/100f));
  }else{
   // Largura útil da célula da grade 3x3 (padding 28+28, margens 10+10).
   previewW=Math.max(120,(width-56)/FOLDER_GRID_COLS-20);
   previewH=Math.max(84,previewW*scale/100);
  }
  tile.addView(folderThumbs(h,c,t,folder,imgs,idx,previewW,previewH,style,open),
   new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,previewH));
  TextView name=Ui.text(c,t,folder,14,true);
  name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
  name.setPadding(4,10,4,0);tile.addView(name);
  TextView count=Ui.sub(c,t,CoverMosaic.countLabel(imgs));
  count.setTextSize(t.scaledText(12));count.setPadding(4,0,4,2);tile.addView(count);
  // 1.67: sem fade proprio do tile — quem entra e a pagina,
  // no relogio unico; fade separado dessincronizava do valor.
  return tile;
 }
 /** Detalhada: linha com mosaico, nome, contagem e imagem mais recente. */
 private static View detailedTile(Host h,String folder,List<String> imgs,int idx){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout tile=new LinearLayout(c);
  tile.setOrientation(LinearLayout.HORIZONTAL);
  tile.setGravity(Gravity.CENTER_VERTICAL);
  tile.setPadding(0,10,0,10);
  Runnable open=()->h.show(detail(h,folder),"Pasta:"+folder,()->detail(h,folder));
  tile.setOnClickListener(v->open.run());
  tile.setLongClickable(true);
  tile.setOnLongClickListener(v->{
   v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   folderOptions(h,folder);return true;});
  int ds=Math.max(90,150*CoverMosaic.coverScale(h.store())/100);
  tile.addView(folderThumbs(h,c,t,folder,imgs,idx,ds,ds,"arredondada",open),
   new LinearLayout.LayoutParams(ds,ds));
  LinearLayout texts=new LinearLayout(c);
  texts.setOrientation(LinearLayout.VERTICAL);
  texts.setPadding(24,0,0,0);
  TextView name=Ui.text(c,t,folder,17,true);
  name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
  texts.addView(name);
  texts.addView(Ui.sub(c,t,imgs.size()
   +(imgs.size()==1?" imagem":" imagens")));
  if(!imgs.isEmpty()){
   String newest=null;long when=-1;
   for(String p:imgs){
    long m=new File(p).lastModified();
    if(m>when){when=m;newest=p;}}
   if(newest!=null){
    TextView last=Ui.sub(c,t,"Última: "+ImageActions.baseName(newest));
    last.setSingleLine(true);last.setEllipsize(TextUtils.TruncateAt.END);
    texts.addView(last);}
  }
  tile.addView(texts,new LinearLayout.LayoutParams(0,
   ViewGroup.LayoutParams.WRAP_CONTENT,1));
  // 1.67: sem fade proprio do tile — quem entra e a pagina,
  // no relogio unico; fade separado dessincronizava do valor.
  return tile;
 }

 /** Mosaico das miniaturas contidas: fonte unica CoverMosaic,
  *  igual ao VICTOR CRIA em todos os estilos (panoramica faixa de
  *  4; demais mosaico 1/2/3/4), conexoes por sobreposicao do fade
  *  com gradiente + blur real, sem brecha nem fundo vazando. */
 private static View folderThumbs(Host h,Context c,Theme t,String folder,List<String> imgs,int idx,int w,int hgt,String style,Runnable open){
  return CoverMosaic.build(h,imgs,idx,style,w,hgt,"imgs:"+folder,"▦",open,null,true);
 }
 /** Miniatura carregada fora da UI (cache pequeno), com fade ao chegar.
  *  Chave com mtime/tamanho: girar a imagem troca a miniatura, nao
  *  serve a antiga do cache. */
 private static ImageView thumb(Context c,String path){
  return thumb(c,path,320);}
 private static ImageView thumb(Context c,String path,int wanted){
  ImageView iv=new ImageView(c);
  iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
  ImageLoader.into(iv,path,wanted); // 1.89: tamanho da celula
  return iv;
 }
 /** Pasta renomeada com a tela aberta: a fabrica da tela guarda o nome
  *  antigo; o apelido leva ao nome novo em vez de abrir pasta vazia. */
 static String resolveFolder(Store st,String folder){
  String cur=folder;
  for(int i=0;i<8;i++){
   if(st.list("folders").contains(cur))return cur;
   String next=st.s("folderRenamedFrom:"+cur,"");
   if(next.isEmpty()||next.equals(cur))return cur;
   cur=next;
  }
  return cur;
 }
 public static View detail(Host h,String folderIn){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  final String folder=resolveFolder(st,folderIn);
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,folder,26,true));
  if(!st.list("folders").contains(folder)){
   col.addView(Ui.sub(c,t,"Esta pasta não existe mais."));
   h.setPlusOptions(new PlusOption("Nova pasta","＋",()->newFolder(h)));
   return Ui.scroll(c,col);
  }
  int total=PhantomItems.cleanFolderImages(st,folder,false).size();
  List<String> imgs=displayImgs(st,folder);
  boolean filtering=folder.equals(imgQueryFolder)&&!imgQuery.isEmpty();
  col.addView(Ui.sub(c,t,filtering
   ?imgs.size()+" de "+total+" imagens · busca: "+imgQuery
   :total+" imagens"));
  // Organizacao das miniaturas dentro da pasta (1.46): padrao
  // Pinterest (masonry 2 colunas, altura natural de cada foto,
  // como ele mostra); outras opcoes no + e em Temas.
  addThumbs(h,col,folder,imgs);
  if(imgs.isEmpty()&&filtering)
   col.addView(Ui.sub(c,t,"Nenhuma imagem encontrada."));
  List<PlusOption> opts=new ArrayList<>();
  opts.add(new PlusOption("Importar imagens da galeria","＋",
   ()->{st.putS("importFolder",folder);h.pickImages(41);}));
  opts.add(PlusOption.page("Baixar/exportar em lote","⬇",
   ()->h.show(FolderSelect.build(h,folder),"Selecionar:"+folder,
    ()->FolderSelect.build(h,folder))));
  opts.add(PlusOption.page("Selecionar imagens","✓",
   ()->h.show(FolderSelect.build(h,folder),"Selecionar:"+folder,
    ()->FolderSelect.build(h,folder))));
  opts.add(new PlusOption("Buscar imagem","⌕",()->searchImages(h,folder)));
  opts.add(new PlusOption("Ordenar imagens","⇅",()->sortImages(h)));
  opts.add(new PlusOption("Organização das miniaturas","▦",
   ()->thumbLayoutDialog(h)));
  opts.add(new PlusOption("Renomear pasta","✎",()->renameFolder(h,folder)));
  opts.add(new PlusOption("Excluir pasta","🗑",()->deleteFolder(h,folder)));
  if(filtering)
   opts.add(new PlusOption("Limpar busca","○",
    ()->{imgQuery="";h.rebuild();}));
  h.setPlusOptions(opts.toArray(new PlusOption[0]));
  return Ui.scroll(c,col);
 }

 /** Organizacao das miniaturas dentro das pastas: padrao Pinterest. */
 public static String thumbLayout(Store st){
  String s=st.s("thumbLayout","pinterest");
  switch(s){
   case "grade3":case "grade2":case "grade4":
   case "lista":case "panoramica":return s;
   default:return "pinterest";
  }
 }
 public static final String[][] THUMB_LAYOUTS={
  {"pinterest","Pinterest (padrão)"},{"grade3","Grade 3×3"},
  {"grade2","Grade 2 colunas"},{"grade4","Grade 4 colunas"},
  {"lista","Lista"},{"panoramica","Panorâmica (faixa larga)"}};
 public static void thumbLayoutDialog(Host h){
  Store st=h.store();String cur=thumbLayout(st);
  String[] labels=new String[THUMB_LAYOUTS.length];
  for(int i=0;i<THUMB_LAYOUTS.length;i++)
   labels[i]=(THUMB_LAYOUTS[i][0].equals(cur)?"✓ ":"")
    +THUMB_LAYOUTS[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Organização das miniaturas").setItems(labels,(d,w)->{
    st.putS("thumbLayout",THUMB_LAYOUTS[w][0]);
    h.toast("Miniaturas: "+THUMB_LAYOUTS[w][1]);h.rebuild();}));
 }
 public static int thumbScale(Store st){
  return Theme.clampScale(st.i("thumbScale",100));}
 // 1.89 biblioteca grande: proporcao (altura/largura) por
 // arquivo, so cabecalho. Antes: teto de 512 em memoria e chave
 // so pelo caminho — pasta de 1000 imagens relia o cabecalho+
 // EXIF de ~metade das imagens NA THREAD PRINCIPAL a cada
 // abertura/busca (soluco medido: 1000 aberturas de cabecalho
 // em sequencia antes do primeiro quadro), e girar uma imagem
 // mantinha a proporcao velha. Agora: chave caminho@mtime:
 // tamanho (girar/editar invalida), teto 4096, cache persistido
 // em files/ratio-cache.txt e pre-aquecimento fora da UI ao
 // abrir Pastas — abrir a pasta grande so consulta o cache.
 static final int RATIO_CAP=4096;
 private static final Map<String,Float> RATIOS=new LinkedHashMap<>();
 private static boolean ratioCacheLoaded=false,ratioCacheDirty=false;
 private static String ratioKey(String path){
  File f=new File(path);
  return path+"@"+f.lastModified()+":"+f.length();}
 static synchronized void ensureRatioCache(Context c){
  if(ratioCacheLoaded||c==null)return;ratioCacheLoaded=true;
  try{File f=new File(c.getFilesDir(),"ratio-cache.txt");
   if(!f.exists())return;
   for(String line:java.nio.file.Files.readAllLines(f.toPath())){
    int tab=line.lastIndexOf('\t');if(tab<=0)continue;
    try{RATIOS.put(line.substring(0,tab),
     Float.parseFloat(line.substring(tab+1)));}catch(Exception ignored){}}
   trimRatiosLocked();}
  catch(Exception ignored){}}
 private static void trimRatiosLocked(){
  while(RATIOS.size()>RATIO_CAP){
   Iterator<String> it=RATIOS.keySet().iterator();
   if(!it.hasNext())break;it.next();it.remove();}}
 private static void saveRatioCacheSoon(Context c){
  if(c==null)return;
  final File out=new File(c.getFilesDir(),"ratio-cache.txt");
  ActionNet.io("ratio-cache",()->{
   List<String> lines=new ArrayList<>();
   synchronized(FoldersScreen.class){
    if(!ratioCacheDirty)return;ratioCacheDirty=false;
    for(Map.Entry<String,Float> e:RATIOS.entrySet())
     lines.add(e.getKey()+"\t"+e.getValue());}
   try{File tmp=new File(out.getParent(),"ratio-cache.tmp");
    java.nio.file.Files.write(tmp.toPath(),lines);
    if(out.exists())out.delete();tmp.renameTo(out);}
   catch(Exception ignored){}});}
 /** Pre-aquece as proporcoes de todas as pastas fora da UI,
  *  uma vez por abertura de Pastas (chave dedupe da rede). */
 static void prewarmRatios(Host h){
  if(!ActionNet.canPrefetch())return;
  Context c=h.activity();Store st=h.store();
  ensureRatioCache(c);
  ActionNet.heavy("ratio-prewarm",()->{
   for(String folder:st.list("folders"))
    for(String path:st.list("imgs:"+folder))
     aspectRatio(path);
   saveRatioCacheSoon(c);});}
 static float aspectRatio(String path){
  String key=ratioKey(path);
  synchronized(FoldersScreen.class){
   Float hit=RATIOS.get(key);if(hit!=null)return hit;}
  Bitmap thumb=ImageLoader.cached(path,320);
  if(thumb!=null&&thumb.getWidth()>0){
   float r=Math.max(0.45f,Math.min(2.0f,
    thumb.getHeight()/(float)thumb.getWidth()));
   putRatio(key,r);return r;}
  float r=1f;
  try{
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,o);
   if(o.outWidth>0&&o.outHeight>0){
    int w=o.outWidth,hh=o.outHeight;
    try{
     android.media.ExifInterface ex=new android.media.ExifInterface(path);
     int ori=ex.getAttributeInt(
      android.media.ExifInterface.TAG_ORIENTATION,1);
     if(ori==6||ori==8){int tmp=w;w=hh;hh=tmp;}
    }catch(Exception ignored){}
    r=Math.max(0.45f,Math.min(2.0f,hh/(float)w));
   }
  }catch(Throwable ignored){}
  putRatio(key,r);return r;
 }
 private static void putRatio(String key,float r){
  synchronized(FoldersScreen.class){
   RATIOS.put(key,r);trimRatiosLocked();ratioCacheDirty=true;}}
 private static ImageView folderThumb(Host h,String folder,
   List<String> imgs,int idx,int radiusPx){
  return folderThumb(h,folder,imgs,idx,radiusPx,320);}
 private static ImageView folderThumb(Host h,String folder,
   List<String> imgs,int idx,int radiusPx,int wanted){
  Context c=h.activity();
  ImageView iv=thumb(c,imgs.get(idx),wanted);
  if(radiusPx>0){
   iv.setClipToOutline(true);
   final int rad=radiusPx;
   iv.setOutlineProvider(new ViewOutlineProvider(){
    public void getOutline(View v,Outline o){
     o.setRoundRect(0,0,v.getWidth(),v.getHeight(),rad);}});}
  ImageActions.attach(h,iv,imgs.get(idx),"imgs:"+folder);
  iv.setOnClickListener(v->h.show(ViewerScreen.build(h,imgs,idx,folder),
   "Imagem:"+folder+":"+idx,
   ()->ViewerScreen.build(h,displayImgs(h.store(),folder),idx,folder)));
  return iv;
 }

 /** Grade grande virtualizada: mesmas posicoes/organizacoes do
  *  caminho comum (Pinterest/grade/lista/panoramica), mas so as
  *  miniaturas visiveis existem como vista; o resto e posicao
  *  calculada. Rolagem, altura total, toque, segurar e zoom
  *  seguem os mesmos. */
 private static void addThumbsVirtual(Host h,LinearLayout col,
   String folder,List<String> imgs,String layout){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  ensureRatioCache(c);
  int scale=thumbScale(st);
  int usable=c.getResources().getDisplayMetrics().widthPixels-56;
  float dens=c.getResources().getDisplayMetrics().density;
  final int radius=Math.round(12*dens);
  final int n=imgs.size();
  final int[][] rects=new int[n][];
  int total=0;
  if("pinterest".equals(layout)){
   int colW=(usable-12)/2;int[] heights={0,0};
   for(int i=0;i<n;i++){
    int hh=Math.max(80,(int)(colW*aspectRatio(imgs.get(i))*scale/100f));
    int target=heights[0]<=heights[1]?0:1;
    rects[i]=new int[]{target==0?0:colW+12,heights[target],colW,hh};
    heights[target]+=hh+12;}
   total=Math.max(heights[0],heights[1])-12;
  }else if("lista".equals(layout)){
   int s=Math.max(90,170*scale/100);int rh=s+16;
   for(int i=0;i<n;i++)rects[i]=new int[]{0,i*rh,usable,rh};
   total=n*rh;
  }else if("panoramica".equals(layout)){
   int hh=Math.max(90,(int)(usable*CoverMosaic.PANORAMA_RATIO*scale/100f));
   for(int i=0;i<n;i++)rects[i]=new int[]{0,i*(hh+12),usable,hh};
   total=n*hh+(n-1)*12;
  }else{
   int colsN="grade2".equals(layout)?2:"grade4".equals(layout)?4:3;
   int cell=usable/colsN-20;
   int hh=Math.max(70,cell*scale/100);
   for(int i=0;i<n;i++)
    rects[i]=new int[]{(i%colsN)*(cell+20)+10,(i/colsN)*(hh+20)+10,cell,hh};
   total=((n+colsN-1)/colsN)*(hh+20);
  }
  final int totalH=Math.max(0,total);
  final boolean lista="lista".equals(layout);
  // 1.89: miniatura dimensionada a celula (antes 320 fixo:
  // Pinterest esticava 320 numa coluna de ~506px e lista/grade4
  // decodificava maior que a celula). Teto do aparelho segue
  // no ImageLoader (thumbCap 384 no POCO).
  final int thumbWanted=thumbWantedFor(layout,usable,scale);
  final int rad="grade2".equals(layout)||"grade3".equals(layout)
   ||"grade4".equals(layout)?0:radius;
  VirtualGrid grid=new VirtualGrid(c,new VirtualGrid.Adapter(){
   public int count(){return n;}
   public int[] rect(int i){return rects[i];}
   public int totalHeight(){return totalH;}
   public View create(){
    if(!lista){
     ImageView iv=new ImageView(c);
     iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
     if(rad>0){iv.setClipToOutline(true);
      iv.setOutlineProvider(new ViewOutlineProvider(){
       public void getOutline(View v,Outline o){
        o.setRoundRect(0,0,v.getWidth(),v.getHeight(),rad);}});}
     return iv;}
    LinearLayout row=new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0,8,0,8);
    ImageView iv=new ImageView(c);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    iv.setClipToOutline(true);
    iv.setOutlineProvider(new ViewOutlineProvider(){
     public void getOutline(View v,Outline o){
      o.setRoundRect(0,0,v.getWidth(),v.getHeight(),radius);}});
    int s=Math.max(90,170*scale/100);
    row.addView(iv,new LinearLayout.LayoutParams(s,s));
    TextView name=Ui.text(c,t,"",15,false);
    name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
    name.setPadding(24,8,8,8);
    row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
    return row;
   }
   public void bind(View v,int i){
    // Rebind completo: vista reciclada nao guarda nada do item
    // anterior (imagem, toque e segurar trocam juntos).
    ImageView iv=lista?(ImageView)((LinearLayout)v).getChildAt(0)
     :(ImageView)v;
    if(lista)((TextView)((LinearLayout)v).getChildAt(1))
     .setText(ImageActions.baseName(imgs.get(i)));
    ImageLoader.into(iv,imgs.get(i),thumbWanted);
    ImageActions.attach(h,iv,imgs.get(i),"imgs:"+folder);
    final int idx=i;
    iv.setOnClickListener(x->h.show(
     ViewerScreen.build(h,imgs,idx,folder),
     "Imagem:"+folder+":"+idx,
     ()->ViewerScreen.build(h,displayImgs(h.store(),folder),idx,folder)));
   }});
  col.addView(grid,new LinearLayout.LayoutParams(-1,totalH));
 }
 /** Miniaturas da pasta aberta na organizacao escolhida. Pinterest:
  *  2 colunas masonry, cada foto na altura natural, distribuida na
  *  coluna mais curta, cantos arredondados e respiro entre elas. */
 // Acima disto a grade virtualiza (1.62): so existem vistas do
 // que esta na tela + folga, recicladas ao rolar. Abaixo, o
 // caminho de sempre, identico.
 static final int VIRTUAL_MIN=60;
 /** Lado maior pedido p/ miniatura de cada organizacao,
  *  dimensionado a celula real na tela de 1080 do POCO:
  *  Pinterest coluna ~506 -> 384 (teto), grade2 ~502 -> 384,
  *  grade3 ~321 -> 340, grade4 ~235 -> 256, lista 170 -> 192,
  *  panoramica faixa larga -> 384. Um valor por grade (cache
  *  coerente), nunca o original. */
 static int thumbWantedFor(String layout,int usable,int scale){
  switch(layout){
   case "lista":return Math.max(128,Math.min(256,
    Math.round(170*scale/100f)+32));
   case "grade4":return 256;
   case "grade3":return 340;
   default:return 384;}}
 public static void addThumbs(Host h,LinearLayout col,String folder,List<String> imgs){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  String layout=thumbLayout(st);
  ensureRatioCache(c);
  if(imgs.size()>VIRTUAL_MIN){addThumbsVirtual(h,col,folder,imgs,layout);
   saveRatioCacheSoon(c);return;}
  int scale=thumbScale(st);
  int usable=c.getResources().getDisplayMetrics().widthPixels-56;
  float dens=c.getResources().getDisplayMetrics().density;
  int radius=Math.round(12*dens);
  if("pinterest".equals(layout)){
   int colW=(usable-12)/2;
   LinearLayout row=new LinearLayout(c);
   row.setOrientation(LinearLayout.HORIZONTAL);
   LinearLayout[] cols={new LinearLayout(c),new LinearLayout(c)};
   int[] heights={0,0};
   for(int k=0;k<2;k++){
    cols[k].setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
    lp.setMargins(k==0?0:6,0,k==0?6:0,0);
    row.addView(cols[k],lp);}
   for(int i=0;i<imgs.size();i++){
    int hh=Math.max(80,(int)(colW*aspectRatio(imgs.get(i))*scale/100f));
    ImageView iv=folderThumb(h,folder,imgs,i,radius,
     thumbWantedFor(layout,usable,scale));
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,hh);
    lp.setMargins(0,0,0,12);
    int target=heights[0]<=heights[1]?0:1;
    cols[target].addView(iv,lp);
    heights[target]+=hh+12;
   }
   col.addView(row);
   return;
  }
  if("lista".equals(layout)){
   int s=Math.max(90,170*scale/100);
   for(int i=0;i<imgs.size();i++){
    LinearLayout row=new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0,8,0,8);
    row.addView(folderThumb(h,folder,imgs,i,radius,
     thumbWantedFor(layout,usable,scale)),
     new LinearLayout.LayoutParams(s,s));
    TextView name=Ui.text(c,t,ImageActions.baseName(imgs.get(i)),15,false);
    name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
    name.setPadding(24,8,8,8);
    row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
    col.addView(row);
   }
   return;
  }
  if("panoramica".equals(layout)){
   int hh=Math.max(90,(int)(usable*CoverMosaic.PANORAMA_RATIO*scale/100f));
   for(int i=0;i<imgs.size();i++){
    ImageView iv=folderThumb(h,folder,imgs,i,radius,
     thumbWantedFor(layout,usable,scale));
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,hh);
    lp.setMargins(0,0,0,12);
    col.addView(iv,lp);
   }
   return;
  }
  int colsN="grade2".equals(layout)?2:"grade4".equals(layout)?4:3;
  int cell=usable/colsN-20;
  int hh=Math.max(70,cell*scale/100);
  List<View> cells=new ArrayList<>();
  for(int i=0;i<imgs.size();i++){
   ImageView iv=folderThumb(h,folder,imgs,i,0,
   thumbWantedFor(layout,usable,scale));
   iv.setLayoutParams(new LinearLayout.LayoutParams(-1,hh));
   cells.add(iv);}
  Ui.grid(c,col,cells,colsN);
 }
 static void folderOptions(Host h,String folder){
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle(folder)
   .setItems(new String[]{"Abrir","Selecionar imagens","Renomear pasta","Excluir pasta"},
    (d,w)->{
     if(w==0)h.show(detail(h,folder),"Pasta:"+folder,()->detail(h,folder));
     else if(w==1)h.show(FolderSelect.build(h,folder),"Selecionar:"+folder,
      ()->FolderSelect.build(h,folder));
     else if(w==2)renameFolder(h,folder);
     else deleteFolder(h,folder);}));
 }
 static void renameFolder(Host h,String old){
  Context c=h.activity();Store st=h.store();
  EditText e=new EditText(c);e.setText(old);e.setSelectAllOnFocus(true);
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Renomear pasta").setView(e)
   .setPositiveButton("Renomear",(d,w)->{
    String n=cleanName(e.getText().toString());
    List<String> folders=st.list("folders");
    int index=folders.indexOf(old);
    if(index<0){h.toast("Pasta não encontrada");h.rebuild();return;}
    if(n.isEmpty()||(folders.contains(n)&&!n.equals(old))){
     h.toast("Nome vazio ou já existe");return;}
    if(n.equals(old))return;
    // migra as chaves da pasta: imagens, importacao pendente, origem
    // registrada na lixeira e apelido p/ tela aberta com nome antigo
    SharedPreferences.Editor ed=st.p.edit();
    ed.putString("imgs:"+n,st.s("imgs:"+old,"")).remove("imgs:"+old);
    if(old.equals(st.s("importFolder","")))ed.putString("importFolder",n);
    ed.putString("folderRenamedFrom:"+old,n)
      .remove("folderRenamedFrom:"+n);
    if(st.b("folderKeep:"+old,false))
     ed.putBoolean("folderKeep:"+n,true).remove("folderKeep:"+old);
    ed.apply();
    List<String> trash=st.list("trash");boolean trashChanged=false;
    for(int i=0;i<trash.size();i++){
     String[] a=trash.get(i).split("\t",-1);
     if(a.length>2&&a[2].equals("imgs:"+old)){
      a[2]="imgs:"+n;trash.set(i,joinTabs(a));trashChanged=true;}}
    if(trashChanged)st.list("trash",trash);
    if(old.equals(imgQueryFolder))imgQueryFolder=n;
    folders.set(index,n);st.list("folders",folders);
    h.toast("Pasta renomeada");h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 static String joinTabs(String[] parts){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<parts.length;i++){if(i>0)b.append("\t");b.append(parts[i]);}
  return b.toString();}
 static void deleteFolder(Host h,String folder){
  Store st=h.store();
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Excluir pasta?")
   .setMessage("\""+folder+"\" sai do app. As imagens que só estão nela "
    +"vão para a lixeira (30 dias); as que estão em pranchetas/outras pastas ficam.")
   .setPositiveButton("Excluir",(d,w)->{
    if(!st.list("folders").contains(folder)){
     h.toast("Pasta não encontrada");h.rebuild();return;}
    for(String p:new ArrayList<>(st.list("imgs:"+folder)))
     ImageActions.toTrashPublic(h,p,"imgs:"+folder);
    List<String> folders=st.list("folders");folders.remove(folder);
    st.list("folders",folders);
    SharedPreferences.Editor ed=st.p.edit();
    ed.remove("imgs:"+folder).remove("folderRenamedFrom:"+folder).remove("folderKeep:"+folder);
    if(folder.equals(st.s("importFolder","")))ed.remove("importFolder");
    // apelidos que apontavam p/ ela nao ressuscitam pasta excluida
    for(Map.Entry<String,?> e:st.p.getAll().entrySet())
     if(e.getKey().startsWith("folderRenamedFrom:")
      &&folder.equals(e.getValue()))ed.remove(e.getKey());
    ed.apply();
    if(folder.equals(imgQueryFolder)){imgQuery="";imgQueryFolder=null;}
    h.toast("Pasta excluída");h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
}
