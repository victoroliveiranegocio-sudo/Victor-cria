package com.victor.victorcria.novo.board;
import android.app.*;import android.content.*;import android.content.pm.*;
import android.graphics.*;import android.text.TextUtils;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.folders.CoverMosaic;
import java.io.File;import java.util.*;
/** Pranchetas: lista (criar, segurar p/ renomear/como usar/excluir) e
 *  quadro aberto com todas as opcoes do VICTOR CRIA adaptadas ao
 *  VICTOR CRIA — extras sempre no botao + (nova tela, retorno por
 *  gesto), popup 3x3 com blur, aparencia atual intacta. */
public class BoardScreen{
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Pranchetas",28,true));
  col.addView(Ui.sub(c,t,"Toque para abrir · segure para renomear ou excluir"));
  // 1.84: Estudando agora mora aqui, ACIMA das miniaturas
  // das pranchetas (saiu do Perfil/ESTUDO).
  col.addView(StudyingNow.build(h));
  PhantomItems.cleanBoards(st,false);
  List<String> boards=st.list("boards");
  // Sem gerar prancheta vazia so por abrir a lista (1.66).
  if(boards.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhuma prancheta. Crie pelo botão +."));
  // Mesmas opcoes de estilo da mostra de pastas (1.44): a mostra de
  // pranchetas expoe as miniaturas contidas, fundidas por gradiente
  // com blur real, p/ reconhecer o conteudo sem abrir o quadro.
  String style=boardStyle(st);
  int cols=("panoramica".equals(style)||"detalhada".equals(style))?1:3;
  List<View> tiles=new ArrayList<>();
  for(int i=0;i<boards.size();i++){final String b=boards.get(i);
   tiles.add(boardTile(h,b,st.list("board:"+b),i,style));}
  Ui.grid(c,col,tiles,cols);
  h.setPlusOptions(
   new PlusOption("Nova prancheta","＋",()->newBoard(h)),
   new PlusOption("Estilo das pranchetas","▦",()->styleBoards(h)),
   new PlusOption("Como usar (gestos)","?",()->howTo(h)));
  return Ui.scroll(c,col);
 }
 /** Estilo guardado em chave simples (boardStyle), como folderStyle,
  *  p/ entrar no backup; sem chave = quadrada com miniaturas. */
 public static String boardStyle(Store st){
  String s=st.s("boardStyle","quadrada");
  switch(s){
   case "arredondada":case "redonda":
   case "panoramica":case "detalhada":return s;
   default:return "quadrada";
  }
 }
 public static void styleBoards(Host h){
  Store st=h.store();
  String[][] styles={{"quadrada","Quadrada (padrão)"},
   {"arredondada","Arredondada"},{"redonda","Redonda"},
   {"panoramica","Panorâmica"},{"detalhada","Detalhada"}};
  String cur=boardStyle(st);
  String[] labels=new String[styles.length];
  for(int i=0;i<styles.length;i++)
   labels[i]=(styles[i][0].equals(cur)?"✓ ":"")+styles[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Estilo das pranchetas").setItems(labels,(d,w)->{
    st.putS("boardStyle",styles[w][0]);
    h.toast("Estilo: "+styles[w][1]);h.rebuild();}));
 }
 /** Cartao da prancheta: mosaico das miniaturas contidas + nome e
  *  contagem, nos mesmos estilos das pastas. Toque em qualquer
  *  ponto (inclusive miniatura) abre; segurar no cartao traz as
  *  opcoes da prancheta e segurar numa miniatura o menu da imagem. */
 private static View boardTile(Host h,String board,List<String> imgs,int idx,String style){
  Context c=h.activity();Theme t=h.theme();
  Runnable open=()->h.show(canvas(h,board),"Prancheta:"+board,()->canvas(h,board));
  if("detalhada".equals(style))return detailedBoardTile(h,board,imgs,idx,open);
  LinearLayout tile=new LinearLayout(c);tile.setOrientation(LinearLayout.VERTICAL);
  tile.setPadding(0,0,0,6); // sem cartao/borda: so miniaturas + nome
  tile.setOnClickListener(v->open.run());
  tile.setLongClickable(true);
  tile.setOnLongClickListener(v->{
   v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   boardOptions(h,board);return true;});
  int width=c.getResources().getDisplayMetrics().widthPixels;
  int scale=CoverMosaic.coverScale(h.store());
  int previewW,previewH;
  if("panoramica".equals(style)){
   previewW=Math.max(200,width-56-20);
   previewH=Math.max(90,(int)(previewW*CoverMosaic.PANORAMA_RATIO
    *scale/100f));
  }else{
   previewW=Math.max(120,(width-56)/3-20);
   previewH=Math.max(84,previewW*scale/100);
  }
  tile.addView(boardThumbs(h,c,t,board,imgs,idx,previewW,previewH,style,open),
   new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,previewH));
  TextView name=Ui.text(c,t,board,14,true);
  name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
  name.setPadding(4,10,4,0);tile.addView(name);
  TextView count=Ui.sub(c,t,CoverMosaic.countLabel(imgs));
  count.setTextSize(t.scaledText(12));count.setPadding(4,0,4,2);tile.addView(count);
  // 1.67: sem fade proprio do tile — quem entra e a pagina,
  // no relogio unico; fade separado dessincronizava do valor.
  return tile;
 }
 /** Detalhada: linha com mosaico, nome, contagem e imagem recente. */
 private static View detailedBoardTile(Host h,String board,List<String> imgs,int idx,Runnable open){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout tile=new LinearLayout(c);
  tile.setOrientation(LinearLayout.HORIZONTAL);
  tile.setGravity(Gravity.CENTER_VERTICAL);
  tile.setPadding(0,10,0,10);
  tile.setOnClickListener(v->open.run());
  tile.setLongClickable(true);
  tile.setOnLongClickListener(v->{
   v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   boardOptions(h,board);return true;});
  int ds=Math.max(90,150*CoverMosaic.coverScale(h.store())/100);
  tile.addView(boardThumbs(h,c,t,board,imgs,idx,ds,ds,"arredondada",open),
   new LinearLayout.LayoutParams(ds,ds));
  LinearLayout texts=new LinearLayout(c);
  texts.setOrientation(LinearLayout.VERTICAL);
  texts.setPadding(24,0,0,0);
  TextView name=Ui.text(c,t,board,17,true);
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
  *  igual as pastas e ao VICTOR CRIA em todos os estilos, com
  *  conexoes por sobreposicao do fade + blur real. Segurar numa
  *  miniatura abre o menu da imagem com origem board:<nome>;
  *  prancheta vazia mostra o icone e segurar traz as opcoes. */
 private static View boardThumbs(Host h,Context c,Theme t,String board,List<String> imgs,int idx,int w,int hgt,String style,Runnable open){
  return CoverMosaic.build(h,imgs,idx,style,w,hgt,"board:"+board,"▣",
   open,()->boardOptions(h,board));
 }
 static void newBoard(Host h){
  Context c=h.activity();Store st=h.store();
  EditText e=new EditText(c);e.setHint("Nome");
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Nova prancheta").setView(e)
   .setPositiveButton("Criar",(d,w)->{
    String n=cleanName(e.getText().toString());
    List<String> b=st.list("boards");
    if(n.isEmpty()||b.contains(n)){h.toast("Nome vazio ou já existe");return;}
    b.add(n);st.list("boards",b);
    PhantomItems.keepEmptyBoard(st,n); // criada de proposito fica
    st.p.edit().remove("boardRenamedFrom:"+n).apply();
    h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 static void boardOptions(Host h,String name){
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle(name)
   .setItems(new String[]{"Abrir","Renomear prancheta","Como usar (gestos)","Excluir prancheta"},
    (d,w)->{
     if(w==0)h.show(canvas(h,name),"Prancheta:"+name,()->canvas(h,name));
     else if(w==1)renameBoard(h,name);
     else if(w==2)howTo(h);
     else deleteBoard(h,name);}));
 }
 static String cleanName(String n){
  // \n separa as listas do Store e \t os campos da lixeira
  return n==null?"":n.replaceAll("[\\n\\r\\t]"," ").trim();}
 /** Chave da prancheta "name" renomeada p/ "next", ou null se a chave
  *  nao e dela: imagens, ids, conexoes, camera, selecao, orientacao,
  *  posicoes e tempo de estudo (total e por dia). */
 static String renamedBoardKey(String key,String name,String next){
  for(String prefix:new String[]{"board:","boardids:","boardconn:",
    "boardcam:","boardsel:","boardorient:","boardKeep:"})
   if(key.equals(prefix+name))return prefix+next;
  if(key.equals("boardtime:"+name))return "boardtime:"+next;
  if(key.startsWith("boardtime:"+name+":"))
   return "boardtime:"+next+key.substring(("boardtime:"+name).length());
  if(key.startsWith("boardpos:"+name+":")){
   String rest=key.substring(("boardpos:"+name+":").length());
   if(rest.matches("[0-9]+"))return "boardpos:"+next+":"+rest;
  }
  return null;
 }
 static void renameBoard(Host h,String old){
  Context c=h.activity();Store st=h.store();
  EditText e=new EditText(c);e.setText(old);e.setSelectAllOnFocus(true);
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Renomear prancheta").setView(e)
   .setPositiveButton("Renomear",(d,w)->{
    String n=cleanName(e.getText().toString());
    List<String> boards=st.list("boards");
    int index=boards.indexOf(old);
    if(index<0){h.toast("Prancheta não encontrada");h.rebuild();return;}
    if(n.isEmpty()||(boards.contains(n)&&!n.equals(old))){
     h.toast("Nome vazio ou já existe");return;}
    if(n.equals(old))return;
    // migra TODAS as chaves da prancheta, sem perder nada (antes
    // tempo de estudo, orientacao e importacao pendente ficavam p/ tras)
    SharedPreferences.Editor ed=st.p.edit();
    for(Map.Entry<String,?> entry:st.p.getAll().entrySet()){
     String nk=renamedBoardKey(entry.getKey(),old,n);
     if(nk!=null&&entry.getValue() instanceof String){
      ed.putString(nk,(String)entry.getValue());
      ed.remove(entry.getKey());}
     else if(nk!=null&&entry.getValue() instanceof Integer){
      ed.putInt(nk,(Integer)entry.getValue());
      ed.remove(entry.getKey());}
    }
    if(old.equals(st.s("importBoard","")))ed.putString("importBoard",n);
    ed.putString("boardRenamedFrom:"+old,n)
      .remove("boardRenamedFrom:"+n);
    ed.apply();
    List<String> trash=st.list("trash");boolean trashChanged=false;
    for(int i=0;i<trash.size();i++){
     String[] a=trash.get(i).split("\t",-1);
     if(a.length>2&&a[2].equals("board:"+old)){
      a[2]="board:"+n;
      trash.set(i,String.join("\t",a));trashChanged=true;}}
    if(trashChanged)st.list("trash",trash);
    boards.set(index,n);st.list("boards",boards);
    h.toast("Prancheta renomeada");
    h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 static void deleteBoard(Host h,String name){
  Store st=h.store();
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Excluir prancheta?")
   .setMessage("\""+name+"\" sai do app. As imagens continuam nas pastas.")
   .setPositiveButton("Excluir",(d,w)->{
    if(!st.list("boards").contains(name)){
     h.toast("Prancheta não encontrada");h.rebuild();return;}
    SharedPreferences.Editor ed=st.p.edit();
    for(String key:st.p.getAll().keySet())
     if(renamedBoardKey(key,name,name)!=null)ed.remove(key);
    if(name.equals(st.s("importBoard","")))ed.remove("importBoard");
    ed.remove("boardRenamedFrom:"+name);
    for(Map.Entry<String,?> e:st.p.getAll().entrySet())
     if(e.getKey().startsWith("boardRenamedFrom:")
      &&name.equals(e.getValue()))ed.remove(e.getKey());
    ed.apply();
    List<String> boards=st.list("boards");boards.remove(name);
    st.list("boards",boards);
    h.toast("Prancheta excluída");
    h.rebuild();})
   .setNegativeButton("Cancelar",null));
 }
 /** Prancheta renomeada com o quadro aberto: a fabrica guarda o nome
  *  antigo; o apelido leva ao novo em vez de abrir quadro vazio. */
 static String resolveBoard(Store st,String name){
  String cur=name;
  for(int i=0;i<8;i++){
   if(st.list("boards").contains(cur))return cur;
   String next=st.s("boardRenamedFrom:"+cur,"");
   if(next.isEmpty()||next.equals(cur))return cur;
   cur=next;
  }
  return cur;
 }
 static void howTo(Host h){
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Como usar a prancheta")
   .setMessage("• Um dedo arrastando uma imagem: move só ela de lugar.\n"
    +"• Um dedo no vazio: passeia pelo quadro.\n"
    +"• Pinça (aproximar/afastar os dedos): zoom suave acompanhando os dedos; dois dedos arrastando juntos passeiam pela tela.\n"
    +"• Toque numa imagem para selecionar; arraste a alça ⤡ no canto para aumentar/diminuir só ela.\n"
    +"• Botão +: adicionar imagens das pastas do app ou do celular, notas, conectar, tirar, enquadrar e girar a tela.\n"
    +"• Segurar numa imagem: opções dela — notas e camadas (trazer para frente / jogar para trás, ou uma camada por vez). Toque duplo também abre as notas.\n"
    +"• Conectar: toque numa imagem e depois em outra para criar a linha da árvore de ideias. Repetir o par remove a linha.\n"
    +"• Tirar da prancheta: a imagem sai do quadro e continua na pasta.")
   .setPositiveButton("Entendi",null));
 }
 /** Notas da imagem (como no VICTOR CRIA): texto guardado por imagem,
  *  vale em qualquer prancheta e entra no backup. */
 static void notes(Host h,String path){ImageActions.notes(h,path);}
 static View canvas(Host h,String nameIn){
  final String name=resolveBoard(h.store(),nameIn);
  if(!h.store().list("boards").contains(name)){
   LinearLayout col=Ui.col(h.activity());
   col.addView(Ui.text(h.activity(),h.theme(),name,26,true));
   col.addView(Ui.sub(h.activity(),h.theme(),
    "Esta prancheta não existe mais."));
   h.setPlusOptions(new PlusOption("Nova prancheta","＋",
    ()->newBoard(h)));
   return Ui.scroll(h.activity(),col);
  }
  PhantomItems.cleanBoardImages(h.store(),name,false);
  FrameLayout f=new FrameLayout(h.activity());
  final BoardView[] ref=new BoardView[1];
  BoardView bv=new BoardView(h,name,new BoardView.Listener(){
   public void onSelectionChanged(int i){}
   public void onItemOptions(int i){itemOptions(h,name,ref[0],i);}
   public void onOpenNotes(int i){notes(h,ref[0].pathAt(i));}
   public void onConnectChanged(boolean on){}});
  ref[0]=bv;f.addView(bv);
  Button rot=Ui.pill(h.activity(),h.theme(),"⟳ Girar",v->toggleOrientation(h,name));
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);
  lp.setMargins(24,24,24,24);f.addView(rot,lp);
  // extras sempre no + (nova tela de Funcoes, retorno por gesto)
  h.setPlusOptions(
   PlusOption.page("Adicionar das pastas","📥",
    ()->h.show(BoardImport.build(h,name),"Adicionar à prancheta",
     ()->BoardImport.build(h,name))),
   new PlusOption("Adicionar da galeria","＋",
    ()->{h.store().putS("importBoard",name);h.pickImages(42);}),
   new PlusOption("Notas da selecionada","✎",()->{
    String p=bv.pathAt(bv.selected());
    if(p==null)h.toast("Toque numa imagem para selecionar primeiro");
    else notes(h,p);}),
   new PlusOption("Conectar imagens","🔗",()->{
    bv.setConnectMode(!bv.connectMode());
    h.toast(bv.connectMode()
     ?"Modo conectar: toque numa imagem e depois em outra"
     :"Modo conectar desligado");}),
   new PlusOption("Tirar selecionada","−",()->{
    int i=bv.selected();
    if(i<0)h.toast("Toque numa imagem para selecionar primeiro");
    else{bv.removeItem(i);h.toast("Imagem tirada da prancheta (continua na pasta)");}}),
   new PlusOption("Enquadrar tudo","⌖",bv::fitAll),
   new PlusOption("Zoom normal","◎",bv::resetView),
   new PlusOption("Girar tela","⟳",()->toggleOrientation(h,name)),
   new PlusOption("Como usar (gestos)","?",()->howTo(h)),
   new PlusOption("Tempo de estudo","◷",()->studyTime(h,name)),
   PlusOption.page("Sites salvos","◎",()->h.go("Sites")),
   new PlusOption("Trocar de prancheta","▣",()->switchBoard(h,name)),
   new PlusOption("Nova prancheta","＋",()->newBoard(h)),
   new PlusOption("Renomear prancheta","✎",()->renameBoard(h,name)),
   new PlusOption("Excluir prancheta","🗑",()->deleteBoard(h,name)));
  final long[] openedAt={System.currentTimeMillis()};
  f.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){
    openedAt[0]=System.currentTimeMillis();
    int o=h.store().i("boardorient:"+name,0); // reaplica ao voltar
    if(o!=0)h.activity().setRequestedOrientation(o);}
   public void onViewDetachedFromWindow(View v){
    long secs=(System.currentTimeMillis()-openedAt[0])/1000;
    if(secs>0){Store st=h.store();
     String day=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US)
      .format(new java.util.Date());
     st.putI("boardtime:"+name,st.i("boardtime:"+name,0)+(int)secs);
     st.putI("boardtime:"+name+":"+day,
      st.i("boardtime:"+name+":"+day,0)+(int)secs);}
    h.activity().setRequestedOrientation(
     ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);}});
  return f;
 }
 static void switchBoard(Host h,String current){
  List<String> boards=h.store().list("boards");
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Qual prancheta você quer abrir?")
   .setItems(boards.toArray(new String[0]),(d,w)->{
    String b=boards.get(w);
    if(!b.equals(current))
     h.show(canvas(h,b),"Prancheta:"+b,()->canvas(h,b));}));
 }
 static void studyTime(Host h,String name){
  Store st=h.store();
  String day=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US)
   .format(new java.util.Date());
  int today=st.i("boardtime:"+name+":"+day,0);
  int total=st.i("boardtime:"+name,0);
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Tempo de estudo — "+name)
   .setMessage("Hoje: "+fmtTime(today)+"\nTotal nesta prancheta: "+fmtTime(total)
    +"\n\nO tempo conta com a prancheta aberta. O lembrete de pausa fica em Perfil → Tempo de estudo.")
   .setPositiveButton("Entendi",null));
 }
 static String fmtTime(int secs){
  if(secs<60)return secs+"s";
  int m=secs/60;if(m<60)return m+" min";
  return (m/60)+"h "+(m%60)+"min";}
 static void toggleOrientation(Host h,String name){
  int o=h.activity().getRequestedOrientation();
  int next=o==ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
   ?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
   :ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
  h.store().putI("boardorient:"+name,next);
  h.activity().setRequestedOrientation(next);
 }
 /** Segurar numa imagem da prancheta: notas e camadas do VICTOR CRIA
  *  + o menu geral da imagem (renomear/girar/lixeira/...). */
 static void itemOptions(Host h,String name,BoardView bv,int i){
  String path=bv.pathAt(i);if(path==null)return;
  String layer=bv.count()<=1?"Imagem"
   :"Imagem · camada "+(i+1)+" de "+bv.count();
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle(layer)
   .setItems(new String[]{"Notas","Trazer para a frente","Uma camada para a frente",
     "Uma camada para trás","Jogar para trás","Tirar da prancheta",
     "Gerar paleta da imagem","Opções da imagem"},
    (d,w)->{
     switch(w){
      case 0:notes(h,path);break;
      case 1:bv.moveLayer(i,1000);h.toast("Imagem na frente");break;
      case 2:bv.moveLayer(i,1);break;
      case 3:bv.moveLayer(i,-1);break;
      case 4:bv.moveLayer(i,-1000);h.toast("Imagem atrás");break;
      case 5:bv.removeItem(i);
       h.toast("Imagem tirada da prancheta (continua na pasta)");break;
      case 6:h.openImagePalette(path);break;
      case 7:ImageActions.show(h,path,"board:"+name,()->{
       bv.reload();h.rebuild();});break;
     }}));
 }
}
