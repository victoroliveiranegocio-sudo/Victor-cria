package com.victor.victorcria.novo.books;
import android.content.*;import android.graphics.*;import android.net.*;import android.provider.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Livros: PDFs da pasta raiz guardada (e subpastas), capa da
 *  primeira pagina. 1.61 (video dele: miniaturas demoravam e
 *  carregavam duras): indice da pasta GUARDADO abre na hora e a
 *  varredura confere atras (mudou, atualiza sem pulo); cartoes
 *  montam em lotes por quadro (primeira pintura nao espera 500
 *  vistas); capas pela fila por visibilidade com cache em disco
 *  (books/PdfCoverCache) — a capa da tela vem antes da do fundo
 *  da lista e reabrir nao renderiza tudo de novo. Leitor padrao
 *  continua o da Xiaomi (PdfOpener); interno opcional pelo +.
 *  1.69: com indice guardado, a varredura de conferencia espera
 *  1,2s e so roda com a tela visivel — ela competia (lane IO +
 *  provedor SAF) com o render das capas visiveis na abertura.
 *  1.70: organizacoes das miniaturas no + (grade 2x2 padrao atual,
 *  3x3, 4x4, 6x6 = colunas/densidade, lista e Pinterest masonry
 *  2 colunas), persistidas em booksLayout; trocar preserva o
 *  livro ancora (booksAnchorIdx silencioso) em vez do pixel, que
 *  muda de sentido com a densidade. Capas/fila/posicao seguem o
 *  mesmo mecanismo; sem tile/borda, nome legivel abaixo da capa.
 *  Pasta de PDFs continua pelo ZArchiver (Host.pickTree tenta
 *  ru.zdevs.zarchiver/.pro antes do gestor nativo). */
public class BooksScreen{
 static final int MAX_PDFS=500;
 static final int MAX_DIRS=2000;
 static final int TILE_BATCH=36; // cartoes por quadro na montagem
 static final String[][] BOOK_LAYOUTS={
  {"grade2","Grade 2×2"},{"grade3","Grade 3×3"},
  {"grade4","Grade 4×4"},{"grade6","Grade 6×6"},
  {"lista","Lista"},{"pinterest","Pinterest"}};
 /** Organizacao guardada; sem chave = grade 2 colunas atual. */
 public static String booksLayout(Store st){
  String v=st.s("booksLayout","grade2");
  for(String[] l:BOOK_LAYOUTS)if(l[0].equals(v))return v;
  return "grade2";}
 static String layoutLabel(String layout){
  for(String[] l:BOOK_LAYOUTS)if(l[0].equals(layout))return l[1];
  return "Grade 2×2";}
 static int layoutCols(String layout){
  switch(layout){
   case "grade3":return 3;case "grade4":return 4;
   case "grade6":return 6;case "lista":return 1;
   default:return 2;}} // grade2 e pinterest: 2 colunas
 static int cellW(Context c,String layout){
  int usable=c.getResources().getDisplayMetrics().widthPixels-56;
  return Math.max(60,usable/layoutCols(layout)-20);}
 /** Altura da capa na organizacao (lista fixa; grade ~quadrada;
  *  pinterest varia por livro, ver pinterestCoverH). */
 static int coverH(Context c,String layout){
  if(layout.equals("lista"))return 190;
  return Math.max(80,Math.round(cellW(c,layout)*0.92f));}
 static int nameH(String layout){
  int cols=layoutCols(layout);
  return cols>=6?64:cols>=4?80:100;}
 /** Passo vertical estimado de uma fileira (ancora/prewarm). */
 static int estRowH(Context c,String layout){
  if(layout.equals("lista"))return 214;
  if(layout.equals("pinterest"))
   return Math.round(cellW(c,layout)*1.34f)+nameH(layout)+20;
  return coverH(c,layout)+nameH(layout)+20;}
 /** Pinterest: altura estavel por livro (aspecto da capa em
  *  memoria se houver; senao variacao deterministica pela chave,
  *  sem reflow quando a capa chega — CENTER_CROP preenche). */
 static int pinterestCoverH(Context c,String coverKey){
  float ratio;
  Bitmap hit=PdfCoverCache.peek(coverKey);
  if(hit!=null&&hit.getWidth()>0)
   ratio=Math.max(1.0f,Math.min(1.65f,
    (float)hit.getHeight()/hit.getWidth()));
  else ratio=1.08f+(Math.floorMod(coverKey.hashCode(),5))*0.13f;
  return Math.round(cellW(c,"pinterest")*ratio);}
 /** Dialogo de organizacao; beforeSwitch grava o livro ancora. */
 static void layoutDialog(Host h,Runnable beforeSwitch){
  Store st=h.store();String cur=booksLayout(st);
  String[] labels=new String[BOOK_LAYOUTS.length];
  for(int i=0;i<BOOK_LAYOUTS.length;i++)
   labels[i]=(BOOK_LAYOUTS[i][0].equals(cur)?"✓ ":"")
    +BOOK_LAYOUTS[i][1];
  Motion.showDialog(new android.app.AlertDialog.Builder(h.activity())
   .setTitle("Organização das miniaturas")
   .setItems(labels,(d,w)->{
    String key=BOOK_LAYOUTS[w][0];
    if(key.equals(cur))return;
    if(beforeSwitch!=null)beforeSwitch.run();
    st.putS("booksLayout",key);
    h.toast("Livros: "+BOOK_LAYOUTS[w][1]);h.rebuild();}));}
 /** Pre-aquece as capas da posicao guardada (chamado na abertura do
  *  app e ao abrir o menu Funcoes): ao tocar Livros, a miniatura ja
  *  esta em memoria e entra junto com a pagina. */
 public static void prewarm(Host h){
  try{
   Store st=h.store();String tree=st.s("booksTree","");
   if(tree.isEmpty())return;
   List<String[]> cached=readIndex(st,tree);
   if(cached==null||cached.isEmpty())return;
   boolean desc=st.b("booksDesc",false);
   List<String[]> found=new ArrayList<>(cached);
   found.sort((a,b)->desc?b[1].compareToIgnoreCase(a[1])
    :a[1].compareToIgnoreCase(b[1]));
   int savedY=st.i("booksScroll",0);
   String layout=booksLayout(st);
   int start=Math.max(0,Math.min(found.size()-1,
    (savedY/Math.max(1,estRowH(h.activity(),layout)))
     *layoutCols(layout)-4));
   int end=Math.min(found.size(),start+24);
   PdfCoverCache.prewarm(h.activity(),
    new ArrayList<>(found.subList(start,end)));
  }catch(Throwable ignored){}}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Livros",28,true));
  String tree=st.s("booksTree","");
  boolean internal=st.b("booksInternalReader",false);
  ScrollView sv=Ui.scroll(c,col);
  TextView footer=Ui.sub(c,t,
   "Pasta raiz guardada; toque + para trocar pelo ZArchiver/gestor");
  final long[] lastScrollAt={0},lastSave={0};
  final boolean[] userScrolled={false},restoring={false};
  final String[] shownSig={null};
  final boolean[] pendingRefresh={false};
  if(tree.isEmpty()){
   col.addView(Ui.sub(c,t,"Toque + e escolha a pasta de PDFs do celular ou SD"));
   col.addView(footer);
  }else{
   List<String[]> cached=readIndex(st,tree);
   TextView status=null;
   if(cached!=null){
    // Abertura instantanea pelo indice guardado; varredura atras.
    shownSig[0]=signature(cached);
    status=showList(h,col,footer,cached,internal,sv,userScrolled,restoring);
    if(status!=null)status.setText(status.getText()+" · atualizando…");
   }else{
    status=Ui.sub(c,t,"Procurando PDFs na pasta…");
    col.addView(status);col.addView(footer);
   }
   final TextView statusRef=status;
   final boolean hadCache=cached!=null;
   Runnable scan=()->ActionNet.io("books:scan",()->{
    List<String[]> found=new ArrayList<>();
    boolean[] truncated={false};String error=null;
    try{Uri uri=Uri.parse(tree);
     collectPdfs(c,uri,DocumentsContract.getTreeDocumentId(uri),
      found,0,new HashSet<>(),truncated);
    }catch(Exception e){
     error="Pasta guardada inacessível; toque + para escolher de novo";}
    final String err=error;final boolean trunc=truncated[0];
    if(err==null)writeIndex(st,tree,found,trunc);
    String sig=err==null?signature(found):null;
    ActionNet.ui(col,()->{
     if(h.activity().isFinishing()||h.activity().isDestroyed())return;
     if(err!=null){
      if(statusRef!=null)statusRef.setText(hadCache
       ?statusRef.getText().toString().replace(" · atualizando…",
         " · pasta inacessível no momento")
       :err);
      return;}
     if(!hadCache){
      shownSig[0]=sig;
      if(statusRef!=null)col.removeView(statusRef);
      col.removeView(footer);
      showList(h,col,footer,found,internal,sv,userScrolled,restoring);
      return;}
     if(sig!=null&&sig.equals(shownSig[0])){
      if(statusRef!=null)statusRef.setText(
       statusRef.getText().toString().replace(" · atualizando…",""));
      return;}
     // Pasta mudou: atualiza sem arrancar a tela debaixo do dedo.
     pendingRefresh[0]=true;
     refreshWhenIdle(h,sv,lastScrollAt,pendingRefresh);
    });});
   // Indice guardado ja mostrou a lista: conferir a pasta depois
   // das capas visiveis, e so se ele continuar em Livros.
   if(hadCache)ActionNet.uiDelayed(col,1200,
    ()->{if(col.isShown())scan.run();});
   else scan.run();
   // Voltou a tela com mudanca pendente: atualiza agora.
   sv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
    public void onViewAttachedToWindow(View v){
     sv.post(PdfCoverCache::wake); // apos layout: posicao real
     if(pendingRefresh[0])
      refreshWhenIdle(h,sv,lastScrollAt,pendingRefresh);}
    public void onViewDetachedFromWindow(View v){}});
  }
  h.setPlusOptions(
   new PlusOption("Trocar pasta de PDFs (ZArchiver)","▤",
    ()->h.pickTree(43)),
   new PlusOption("Organização das miniaturas","▦",()->
    layoutDialog(h,()->{
     // Livro ancora = primeiro visivel na organizacao atual;
     // gravacao silenciosa (nao reconstrói Livros no meio).
     String cur=booksLayout(st);
     int row=Math.max(0,(sv.getScrollY()-300)
      /Math.max(1,estRowH(c,cur)));
     st.p.edit().putInt("booksAnchorIdx",
      row*layoutCols(cur)).apply();})),
   new PlusOption("Ordenar A-Z / Z-A","⇅",()->{
    st.putB("booksDesc",!st.b("booksDesc",false));h.rebuild();}),
   new PlusOption(internal?"Leitor interno ao tocar: ligado (desligar)"
                           :"Leitor interno ao tocar: desligado (ligar)","▦",()->{
    boolean now=!st.b("booksInternalReader",false);
    st.putB("booksInternalReader",now);
    h.toast(now?"Toque abre no leitor interno (segurar abre na Xiaomi)"
               :"Toque volta ao leitor da Xiaomi (segurar abre no interno)");
    h.rebuild();}));
  sv.setOnScrollChangeListener((v,x,y,ox,oy)->{
   long now=System.currentTimeMillis();
   if(Math.abs(y-oy)>2){lastScrollAt[0]=now;if(!restoring[0])userScrolled[0]=true;}
   PdfCoverCache.wake(); // fila reordena pelo que entrou na tela
   if(now-lastSave[0]>800){lastSave[0]=now;st.putI("booksScroll",y);}});
  return sv;
 }
 /** Reconstroi (indice novo ja guardado, abre instantaneo) so com a
  *  tela parada e visivel: nunca no meio da rolagem nem escondida. */
 static void refreshWhenIdle(Host h,ScrollView sv,long[] lastScrollAt,
   boolean[] pending){
  if(!pending[0])return;
  if(!sv.isShown())return; // attach chama de novo ao voltar
  long idle=System.currentTimeMillis()-lastScrollAt[0];
  if(idle<700){
   sv.postDelayed(()->refreshWhenIdle(h,sv,lastScrollAt,pending),
    720-idle);
   return;}
  pending[0]=false;h.rebuild();
 }
 /** Lista (ordenada p/ exibicao) com cartoes em lotes por quadro:
  *  a primeira pintura mostra o comeco/posicao guardada sem esperar
  *  montar centenas de vistas; o resto entra atras, sem deslocar
  *  o que ja esta na tela. Devolve a linha de status. */
 static TextView showList(Host h,LinearLayout col,TextView footer,
   List<String[]> foundIn,boolean internal,ScrollView sv,
   boolean[] userScrolled,boolean[] restoring){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  boolean desc=st.b("booksDesc",false);
  boolean trunc=st.b("booksIndexTrunc",false);
  String layout=booksLayout(st);
  int cols=layoutCols(layout);
  boolean pinterest=layout.equals("pinterest");
  List<String[]> found=new ArrayList<>(foundIn);
  found.sort((a,b)->desc?b[1].compareToIgnoreCase(a[1])
   :a[1].compareToIgnoreCase(b[1]));
  TextView status;
  if(found.isEmpty()){
   status=Ui.sub(c,t,"Nenhum PDF nessa pasta");
   col.addView(status);col.addView(footer);return status;}
  status=Ui.sub(c,t,found.size()+" PDFs · ordem "+(desc?"Z-A":"A-Z")
   +" · "+layoutLabel(layout)
   +(internal?" · leitor interno ligado":""));
  col.addView(status);
  if(trunc)col.addView(Ui.sub(c,t,
   "Mostrando os primeiros "+MAX_PDFS+" PDFs (limite da busca). "
   +"Escolha uma subpasta no + para ver o resto."));
  col.addView(footer);
  final int savedY=st.i("booksScroll",0);
  // Ancora da troca de organizacao (1.70): volta ao mesmo livro,
  // nao ao mesmo pixel. Consumida ao fim da montagem.
  final int anchorIdx=st.i("booksAnchorIdx",-1);
  final int[] next={0};
  final boolean[] scheduled={false};
  final View[] firstRow={null};
  final LinearLayout[] pinCols={null,null};
  final int[] pinHeights={0,0};
  final Choreographer.FrameCallback[] step={null};
  step[0]=frame->{
   scheduled[0]=false;
   if(!col.isAttachedToWindow())return; // attach retoma
   int end=Math.min(found.size(),next[0]+TILE_BATCH);
   if(pinterest){
    if(pinCols[0]==null){
     LinearLayout row=Ui.row(c);row.setGravity(Gravity.TOP);
     for(int k=0;k<2;k++){
      pinCols[k]=new LinearLayout(c);
      pinCols[k].setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
      lp.setMargins(k==0?0:6,0,k==0?6:0,0);
      row.addView(pinCols[k],lp);}
     int at=col.indexOfChild(footer);
     col.addView(row,at<0?col.getChildCount():at);
     firstRow[0]=row;}
    for(int i=next[0];i<end;i++){
     String[] f=found.get(i);
     View tile=bookTile(c,h,t,Uri.parse(f[0]),f[1],i,f[2],layout);
     int target=pinHeights[0]<=pinHeights[1]?0:1;
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
     lp.setMargins(0,0,0,12);
     pinCols[target].addView(tile,lp);
     pinHeights[target]+=pinterestCoverH(c,f[2])+nameH(layout)+12;}
   }else{
    int insertAt=col.indexOfChild(footer);
    if(insertAt<0)insertAt=col.getChildCount();
    for(int i=next[0];i<end;i+=cols){
     LinearLayout row=Ui.row(c);
     row.setGravity(Gravity.TOP);
     for(int j=0;j<cols;j++){
      View tile;
      if(i+j<found.size()){
       String[] f=found.get(i+j);
       tile=bookTile(c,h,t,Uri.parse(f[0]),f[1],i+j,f[2],layout);
      }else tile=new Space(c);
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,
       ViewGroup.LayoutParams.WRAP_CONTENT,1);
      lp.setMargins(10,10,10,10);row.addView(tile,lp);}
     col.addView(row,insertAt++);
     if(firstRow[0]==null)firstRow[0]=row;}}
   next[0]=end;
   // Posicao: ancora (troca de organizacao) manda sobre o pixel
   // guardado; aproxima a cada lote ate o conteudo alcancar, sem
   // brigar com rolagem do usuario.
   if(!userScrolled[0]&&(anchorIdx>=0||savedY>0))
    sv.post(()->{if(userScrolled[0])return;
     int target=savedY;
     if(anchorIdx>=0){
      int header=firstRow[0]!=null&&firstRow[0].getTop()>0
       ?firstRow[0].getTop():300;
      int stride=firstRow[0]!=null&&firstRow[0].getHeight()>0
        &&!pinterest?firstRow[0].getHeight():estRowH(c,layout);
      int rowIdx=pinterest?anchorIdx/2:anchorIdx/cols;
      target=header+rowIdx*stride;}
     restoring[0]=true;sv.scrollTo(0,target);restoring[0]=false;});
   col.post(PdfCoverCache::wake); // apos layout do lote
   if(next[0]<found.size()&&!scheduled[0]){
    scheduled[0]=true;
    Choreographer.getInstance().postFrameCallback(step[0]);}
   else if(anchorIdx>=0)
    // Ancora consumida: reabrir depois usa o pixel guardado.
    st.p.edit().remove("booksAnchorIdx").apply();};
  col.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){
    if(next[0]<found.size()&&!scheduled[0]){
     scheduled[0]=true;
     Choreographer.getInstance().postFrameCallback(step[0]);}}
   public void onViewDetachedFromWindow(View v){
    if(scheduled[0]){
     Choreographer.getInstance().removeFrameCallback(step[0]);
     scheduled[0]=false;}}});
  // 1.68: primeiro lote SINCRONO, antes da transicao de entrada —
  // cartao+placeholder/capa ja nascem com a pagina (sem miniatura
  // surgindo depois); o resto segue em lotes por quadro.
  step[0].doFrame(0);
  return status;
 }
 // ---- indice guardado da pasta (abertura instantanea) ----
 static String signature(List<String[]> found){
  List<String> lines=new ArrayList<>();
  for(String[] f:found)lines.add(f[0]+"\t"+f[1]+"\t"+f[2]);
  Collections.sort(lines);
  return Integer.toHexString(String.join("\n",lines).hashCode())
   +":"+found.size();}
 static List<String[]> readIndex(Store st,String tree){
  if(!tree.equals(st.s("booksIndexTree","")))return null;
  String raw=st.s("booksIndex","");
  if(raw.isEmpty())return null;
  List<String[]> out=new ArrayList<>();
  for(String line:raw.split("\n")){
   String[] a=line.split("\t",-1);
   if(a.length>=3)out.add(new String[]{a[0],a[1],a[2]});}
  return out;}
 static void writeIndex(Store st,String tree,List<String[]> found,
   boolean trunc){
  StringBuilder b=new StringBuilder();
  for(String[] f:found)
   b.append(f[0]).append('\t')
    .append(f[1].replace('\t',' ').replace('\n',' '))
    .append('\t').append(f[2]).append('\n');
  // Escrita silenciosa (Store.changed ignora booksIndex*): guardar
  // o indice nao pode reconstruir a pagina em laco.
  st.p.edit().putString("booksIndexTree",tree)
   .putString("booksIndex",b.toString())
   .putBoolean("booksIndexTrunc",trunc).apply();}
 /** found: {uri, nome, chaveDaCapa(uri@modificado:tamanho)}. */
 static void collectPdfs(Context c,Uri tree,String parentId,
   java.util.List<String[]> found,int depth,Set<String> seen,
   boolean[] truncated){
  if(depth>8||!seen.add(parentId))return;
  if(seen.size()>MAX_DIRS){truncated[0]=true;return;}
  if(found.size()>=MAX_PDFS){truncated[0]=true;return;}
  android.database.Cursor cur=null;
  try{cur=c.getContentResolver().query(
    DocumentsContract.buildChildDocumentsUriUsingTree(tree,parentId),
    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
     DocumentsContract.Document.COLUMN_DISPLAY_NAME,
     DocumentsContract.Document.COLUMN_MIME_TYPE,
     DocumentsContract.Document.COLUMN_LAST_MODIFIED,
     DocumentsContract.Document.COLUMN_SIZE},null,null,null);
   java.util.List<String[]> dirs=new ArrayList<>();
   while(cur!=null&&cur.moveToNext()){
    String id=cur.getString(0),name=cur.getString(1),mime=cur.getString(2);
    if(id==null||name==null)continue;
    if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){dirs.add(new String[]{id,name});continue;}
    if(!name.toLowerCase().endsWith(".pdf")&&!"application/pdf".equals(mime))continue;
    Uri doc=DocumentsContract.buildDocumentUriUsingTree(tree,id);
    long modified=0,size=0;
    try{if(!cur.isNull(3))modified=cur.getLong(3);}catch(Exception ignored){}
    try{if(!cur.isNull(4))size=cur.getLong(4);}catch(Exception ignored){}
    // Capa amarrada ao arquivo atual: trocou o PDF (mtime/tamanho),
    // a chave muda e a capa renderiza de novo em vez da velha.
    found.add(new String[]{doc.toString(),name,
     doc+"@"+modified+":"+size});
    if(found.size()>=MAX_PDFS){truncated[0]=true;break;}}
   for(String[] d:dirs){
    if(found.size()>=MAX_PDFS){truncated[0]=true;break;}
    collectPdfs(c,tree,d[0],found,depth+1,seen,truncated);}
  }catch(Exception ignored){}finally{if(cur!=null)cur.close();}
 }
 /** Cartao do livro: placeholder embaixo, capa por cima em
  *  crossfade (sem troca seca). Toque: leitor da Xiaomi (padrao)
  *  ou interno se ligado no +. Segurar: o outro leitor. */
 static View bookTile(Context c,Host h,Theme t,Uri doc,String name,int idx,
   String coverKey,String layout){
  int cols=layoutCols(layout);
  boolean lista=layout.equals("lista");
  FrameLayout box=new FrameLayout(c);
  ImageView placeholder=new ImageView(c);
  placeholder.setScaleType(ImageView.ScaleType.CENTER_CROP);
  placeholder.setImageDrawable(Icons.icon("▤",idx,t.dark));
  box.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
  ImageView cover=new ImageView(c);
  cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
  Bitmap hit=PdfCoverCache.peek(coverKey);
  if(hit!=null)cover.setImageBitmap(hit);
  box.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  int nameSp=cols>=6?11:cols>=4?12:cols>=3?13:14;
  TextView tv=Ui.text(c,t,name,lista?16:nameSp,true);
  tv.setMaxLines(lista?3:cols>=4?2:3);
  tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
  View root;
  if(lista){
   LinearLayout l=new LinearLayout(c);
   l.setOrientation(LinearLayout.HORIZONTAL);
   l.setGravity(Gravity.CENTER_VERTICAL);l.setPadding(0,6,0,6);
   l.addView(box,new LinearLayout.LayoutParams(150,coverH(c,layout)));
   tv.setGravity(Gravity.CENTER_VERTICAL);
   tv.setPadding(24,8,8,8);
   l.addView(tv,new LinearLayout.LayoutParams(0,-2,1));
   root=l;
  }else{
   LinearLayout l=new LinearLayout(c);
   l.setOrientation(LinearLayout.VERTICAL);
   l.setGravity(Gravity.CENTER_HORIZONTAL);l.setPadding(0,0,0,8);
   int hh=layout.equals("pinterest")
    ?pinterestCoverH(c,coverKey):coverH(c,layout);
   l.addView(box,new LinearLayout.LayoutParams(-1,hh));
   tv.setGravity(Gravity.CENTER);
   l.addView(tv);
   root=l;}
  root.setContentDescription(name);
  root.setOnClickListener(v->{
   if(h.store().b("booksInternalReader",false))PdfReaderScreen.open(h,doc,name);
   else PdfOpener.open(h,doc);});
  root.setOnLongClickListener(v->{
   if(h.store().b("booksInternalReader",false))PdfOpener.open(h,doc);
   else PdfReaderScreen.open(h,doc,name);
   return true;});
  if(hit==null)PdfCoverCache.request(c,doc,coverKey,cover);
  return root;
 }
}
