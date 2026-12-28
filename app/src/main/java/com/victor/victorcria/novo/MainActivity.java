package com.victor.victorcria.novo;
/** Hospeda navegação/chrome, seletores e intents; telas vivem nos pacotes. Ver ARQUITETURA.md. */
import android.app.*;import android.content.*;import android.graphics.*;import android.net.*;import android.os.*;
import android.provider.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.home.*;import com.victor.victorcria.novo.profile.*;
import com.victor.victorcria.novo.backup.*;import com.victor.victorcria.novo.folders.*;import com.victor.victorcria.novo.board.*;
import com.victor.victorcria.novo.sites.*;import com.victor.victorcria.novo.colors.*;import com.victor.victorcria.novo.books.*;
import com.victor.victorcria.novo.themes.*;import com.victor.victorcria.novo.extras.*;import java.io.*;import java.util.*;
public class MainActivity extends Activity implements Host{
 Store store;Theme theme;Nav nav=new Nav();FrameLayout content;
 List<PlusOption> plusOptions;
 String currentTitle="Início";int themeGen=0;ImageView bgView;Bitmap bgBitmap;String bgPath="\0";
 List<PlusOption> pendingPlus;java.util.function.BooleanSupplier pendingBack;
 View plusFab;float edgeDownX=-1,edgeDownY;
 long lastRebuildAt=0;boolean netRebuildQueued=false;
 void onNetEvent(ActionNet.Event e){
  if("gen".equals(e.key))return; // aviso real vem junto, com a chave
  if(ActionNet.T_THEME.equals(e.topic)||ActionNet.T_PROFILE.equals(e.topic)
   ||ActionNet.T_BACKUP.equals(e.topic)){
   theme=new Theme(store);Motion.configure(store);applyBackground();refreshChrome();}
  Nav.Entry top=nav.top();
  if(top==null||top.factory==null||netRebuildQueued)return;
  if(!relevant(top.title,e.topic))return;
  // 1.63: pagina recem-aberta ja nasceu com esta geracao (snapshot
  // no bindPending, depois de construir): aviso da propria abertura
  // nao reconstrói a pagina de novo no meio do fade de entrada —
  // era a tela abrindo "meio quebrada" e trocando em seguida.
  if(!stale(top))return;
  if(System.currentTimeMillis()-lastRebuildAt<250)return; // ja reconstruida
  netRebuildQueued=true;
  scheduleNetRebuild(e.topic);
 }
 void scheduleNetRebuild(String topic){
  ActionNet.uiDelayed(this,140,()->{
   // Entrada/saida padrao em curso: espera o relogio terminar em
   // vez de sobrescrever a animacao trocando a vista no meio.
   long wait=Motion.pageTransitionRemainingMs();
   if(wait>0){ActionNet.uiDelayed(this,wait+40,
     ()->scheduleNetRebuild(topic));return;}
   netRebuildQueued=false;
   Nav.Entry t=nav.top();
   if(t!=null&&t.factory!=null&&relevant(t.title,topic)&&stale(t)
    &&System.currentTimeMillis()-lastRebuildAt>=250){
    rebuildEntry(t);swapInstant(t.view);plusOptions=t.plusOptions;
    currentTitle=t.title;updateChrome(t);lastRebuildAt=System.currentTimeMillis();}});
 }
 /** Quais topicos cada pagina ouve: o encaixe da rede, pagina a pagina. */
 static boolean relevant(String title,String topic){
  if(title==null)return false;
  // 1.51: pagina do gradiente nao se reconstrói ao arrastar os
  // controles (previa/grafico vivos); a inicial, relevante ao
  // tema, volta atualizada pelo gesto.
  if(title.equals("Gradiente da imagem inferior"))return false;
  if(title.startsWith("Prancheta:")||title.equals("Site")
   ||title.equals("Selecionar imagens")||title.equals("Compartilhado"))
   return ActionNet.T_THEME.equals(topic)&&false; // nunca no meio do uso
  if(title.equals("Início"))return !ActionNet.T_COLORS.equals(topic);
  // 1.54: Cores NAO se reconstrói pelo topico cores — quem grava
  // colorHue/colorMode e a propria pagina (girar a roda/trocar a
  // harmonia); reconstruir no meio do uso trocava a vista debaixo
  // do dedo e a roda "se auto resetava" em todas as opcoes. A
  // geracao sobe igual, entao Paletas/Mesclar retidas voltam novas.
  if(title.equals("Cores"))
   return ActionNet.T_THEME.equals(topic)||ActionNet.T_DATA.equals(topic);
  // 1.88: pagina da paleta da imagem igual a Cores: tocar numa cor
  // grava colorHue (T_COLORS) e nao pode reconstruir a pagina
  // debaixo do dedo; extracao nova reconstrói explicita no
  // retorno do seletor / abre pagina nova pelo segurar imagem.
  if(title.equals(ImagePaletteScreen.TITLE))
   return ActionNet.T_THEME.equals(topic)||ActionNet.T_DATA.equals(topic);
  if(title.startsWith("Paletas")||title.startsWith("Mesclar")
   ||title.equals("Meu material"))
   return ActionNet.T_COLORS.equals(topic)||ActionNet.T_THEME.equals(topic)
    ||ActionNet.T_DATA.equals(topic);
  if(title.equals("Perfil")||title.startsWith("Estatísticas"))
   return !ActionNet.T_COLORS.equals(topic);
  if(title.equals("Backup"))return true;
  return ActionNet.T_DATA.equals(topic)||ActionNet.T_THEME.equals(topic)
   ||ActionNet.T_BACKUP.equals(topic);}
 void snapshotGens(Nav.Entry e){
  for(String t:new String[]{ActionNet.T_DATA,ActionNet.T_THEME,
   ActionNet.T_PROFILE,ActionNet.T_COLORS,ActionNet.T_STUDY,ActionNet.T_BACKUP})
   e.gens.put(t,ActionNet.generation(t));}
 boolean stale(Nav.Entry e){
  if(e.factory==null)return false;
  for(java.util.Map.Entry<String,Long> g:e.gens.entrySet())
   if(relevant(e.title,g.getKey())
    &&ActionNet.generation(g.getKey())!=g.getValue())return true;
  return e.themeGen!=themeGen;}
 public Store store(){return store;} public Theme theme(){return theme;}
 public Activity activity(){return this;}
 public void toast(String s){
  if(Looper.myLooper()==Looper.getMainLooper())
   Toast.makeText(this,s,Toast.LENGTH_LONG).show();
  else ActionNet.ui(this,()->toast(s));}
 public void setPlus(String label,Runnable r){
  pendingPlus=new ArrayList<>();pendingPlus.add(new PlusOption(label,r));}
 public void setPlusOptions(PlusOption... options){
  pendingPlus=new ArrayList<>(Arrays.asList(options));}
 /** Atualiza as opcoes do + de uma tela ja na pilha (site lendo
  *  imagens: contagem/opcoes mudam sem reconstruir a pagina). */
 public boolean updatePlusForView(View v,List<PlusOption> options){
  for(Nav.Entry e:nav.stack)if(e.view==v){
   e.plusOptions=options;
   if(e==nav.top())plusOptions=options;
   return true;}
  return false;}
 public void setBackInterceptor(java.util.function.BooleanSupplier b){pendingBack=b;}
 protected void onCreate(Bundle b){super.onCreate(b);CrashReport.install(this);Fullscreen.apply(this);
  ActionNet.init(this);ImageLoader.init(this);ActionNet.setForeground(true);
  // Rede de acao: dados/tema/perfil/cores/estudo mudando em qualquer
  // funcao avisam aqui; a tela atual relevante se atualiza coalescida
  // (preservando rolagem) e as retidas se reconstroem ao voltar se a
  // geracao do topico delas avancou. Site/prancheta abertos nao sao
  // reconstruidos no meio do uso.
  for(String topic:new String[]{ActionNet.T_DATA,ActionNet.T_THEME,
   ActionNet.T_PROFILE,ActionNet.T_COLORS,ActionNet.T_STUDY,ActionNet.T_BACKUP})
   ActionNet.subscribe(topic,this,e->onNetEvent(e));
  // Economia/calor mudando: taxa da tela se reajusta (120<->60Hz)
  ActionNet.subscribe(ActionNet.T_POWER,this,e->Fullscreen.apply(this));
  store=new Store(this);
  // 4.0: primeira abertura sobre o VICTOR CRIA antigo migra os
  // dados (pastas/pranchetas/sites/perfil/livros/paletas/estudo)
  // fora da UI; original preservado como reserva.
  if(BackupUtil.needsLocalMigration(this)){
   ActionNet.io("migrate40",()->{try{
     String r=BackupUtil.migrateLocalVictor(this);
     ActionNet.ui(this,()->{toast("Dados migrados: "+r);
      theme=new Theme(store);applyBackground();go("Início");
      Nav.Entry top=nav.top();if(top!=null&&top.factory!=null)
       rebuildEntry(top);});
    }catch(Exception e){
     ActionNet.ui(this,()->toast(
      "Migração não concluiu; dados antigos preservados"));}});}
  PhantomItems.cleanAll(store,false);theme=new Theme(store);Motion.configure(store);
  // Conferencia profunda (cabecalho) fora da UI: imagem corrompida
  // tambem sai, sem travar a abertura.
  ActionNet.io("phantom:clean",()->PhantomItems.cleanAll(store,true));
  FrameLayout root=new FrameLayout(this);
  bgView=new ImageView(this);bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
  applyBackground();root.addView(bgView);
  content=new FrameLayout(this);root.addView(content); // pagina ocupa a tela toda
  // Sem rodape em nenhuma pagina: so o + flutuante no canto inferior
  // direito, presente em todas, abrindo as opcoes da pagina + Inicio.
  plusFab=fab("＋",1,36,v->openPlusMenu());root.addView(plusFab);
  setContentView(root);
  go("Início"); // sempre comeca na inicial; dai a pilha manda
  // 1.68: capas de Livros pre-aquecidas (disco->memoria, fila
  // limitada) p/ a miniatura ja estar pronta ao abrir a pagina,
  // sem surgir depois da transicao.
  ActionNet.uiDelayed(this,400,()->BooksScreen.prewarm(this));
  handleShare(getIntent());
  // Falha da sessao anterior: oferece o relatorio guardado.
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   if(!isFinishing()&&!isDestroyed())CrashReport.offerIfAny(this);},700);
 }
 void handleShare(Intent i){
  if(i==null)return;String a=i.getAction();
  if(!Intent.ACTION_SEND.equals(a)&&!Intent.ACTION_SEND_MULTIPLE.equals(a))return;
  String text=i.getStringExtra(Intent.EXTRA_TEXT);
  List<Uri> streams=new ArrayList<>();
  if(Intent.ACTION_SEND_MULTIPLE.equals(a)){
   ArrayList<Uri> multi=i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
   if(multi!=null)for(Uri u:multi)if(u!=null)streams.add(u);
  }else{
   Object extra=i.getExtras()==null?null:i.getExtras().get(Intent.EXTRA_STREAM);
   if(extra instanceof Uri)streams.add((Uri)extra);}
  if(!streams.isEmpty()&&HomeLowerImage.pending(store,HomeLowerImage.PENDING_AI)){
   // Imagem gerada no Muse compartilhada de volta: entra direto
   // como inferior de inicio (primeira imagem), nao em Referencias.
   final Uri first=streams.get(0);
   ActionNet.io("share:homeLower",()->{
    String p=Ui.copyUri(this,first,store.dir("images"),"homelower");
    if(p!=null&&Ui.load(p,64)!=null){
     HomeLowerImage.applyPath(this,p,"Gerada com IA no Muse");
     ActionNet.ui(this,()->{toast("Imagem inferior aplicada");go("Início");});}
    else ActionNet.ui(this,()->toast("Não consegui usar a imagem compartilhada"));});
   return;}
  if(!streams.isEmpty()){
   final List<Uri> toCopy=new ArrayList<>(streams);
   ActionNet.io("share:import",()->{
    List<String> imgs=store.list("imgs:Referências");
    int saved=0;
    for(Uri u:toCopy){String path=Ui.copyUri(this,u,store.dir("images"),"share");
     if(path!=null&&PhantomItems.validImage(path,true)&&!imgs.contains(path)){imgs.add(path);saved++;}}
    if(saved>0){List<String> f=store.list("folders");
     if(!f.contains("Referências")){f.add("Referências");store.list("folders",f);}
     store.list("imgs:Referências",imgs);}
    final int n=saved;
    if(n>0)ActionNet.ui(this,()->toast(n+" imagem(ns) guardada(s) em Referências"));});}
  if(text!=null&&text.contains("http")){
   String url=SitesScreen.cleanUrl(text.substring(text.indexOf("http")));
   LinearLayout col=Ui.col(this);
   col.addView(Ui.text(this,theme,"Link compartilhado",28,true));
   col.addView(Ui.sub(this,theme,url));
   List<View> tiles=new ArrayList<>();
   tiles.add(Icons.menuTile(this,theme,"⬇","Baixar imagens",0,
    v->SitesScreen.downloadUrls(this,Arrays.asList(url))));
   tiles.add(Icons.menuTile(this,theme,"◎","Salvar nos sites",1,
    v->{SitesScreen.saveSite(this,url);toast("Salvo nos sites");back();}));
   tiles.add(Icons.menuTile(this,theme,"↗","Abrir o link",2,
    v->showNoFade(SitesScreen.browser(this,url),"Site")));
   PinterestMenu.section(this,theme,col,"O que fazer",tiles);
   show(Ui.scroll(this,col),"Compartilhado");}}
 View buildRoute(String name){
  switch(name){
   case "Pastas":return FoldersScreen.build(this);
   case "Pranchetas":return BoardScreen.build(this);
   case "Sites":return SitesScreen.build(this);
   case "Cores":return ColorsScreen.build(this);
   case PaletteSaver.FOLDER: // aba do + em Cores: abre a pasta das paletas
    // sem criar pasta vazia so por abrir a rota (1.66)
    return FoldersScreen.detail(this,PaletteSaver.FOLDER);
   case "Livros":return BooksScreen.build(this);
   case "Temas":case "Loja":return ThemesScreen.build(this);
   case "Backup":return BackupScreen.build(this);
   case "Perfil":return ProfileScreen.build(this);
   case "Aulas":return ExtraScreens.lessons(this);
   case "Inspiração":return ExtraScreens.inspiration(this);
   case "Ajuda":return ExtraScreens.help(this);
   case "Sobre":return ExtraScreens.about(this); // 1.89
   case "Início":return HomeScreen.build(this);
   default:return null;} // nome desconhecido nunca vira inicial
 }
 /** Rota de pagina: se ja esta na pilha, volta ate ela retida (estado e
  *  rolagem intactos); se ja e a atual, permanece; senao empilha uma vez. */
 public void go(String name){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   ActionNet.ui(this,()->go(name));return;}
  String key=name.equals("Loja")?"Temas":name;
  Nav.Entry e=nav.find(key);
  // Rota ja na pilha = VOLTA (deslize/zoom invertem); rota nova = ida.
  if(e!=null){if(e==nav.top())return;nav.popTo(key);present(e,true,false);return;}
  View v=buildRoute(key);if(v==null)return;
  e=new Nav.Entry(key,key,v,()->buildRoute(key));bindPending(e);nav.push(e);
  present(e,true,true);
 }
 public void show(View v,String title){show(v,title,null);}
 public void show(View v,String title,java.util.function.Supplier<View> factory){
  Nav.Entry e=new Nav.Entry(title,title,v,factory);bindPending(e);nav.push(e);
  present(e,true,true);
 }
 public void showNoFade(View v,String title){ // sites: sem fade, sem piscar
  Nav.Entry e=new Nav.Entry(title,title,v,null);bindPending(e);nav.push(e);
  present(e,false,true);
 }
 void bindPending(Nav.Entry e){
  e.plusOptions=pendingPlus;e.back=pendingBack;e.themeGen=themeGen;snapshotGens(e);
  pendingPlus=null;pendingBack=null;
 }
 /** Mostra a entrada do topo; se o tema mudou desde que ela nasceu e ela
  *  tem fabrica, reconstrói no lugar preservando a rolagem. */
 void present(Nav.Entry e,boolean fade,boolean forward){
  // Navegador destruido retido na pilha (teto/editar/backup/renderer)
  // reabre novo do mesmo site; mostrar WebView destruida derrubava.
  View fresh=SitesScreen.reopenDestroyed(this,e.view);
  if(fresh!=null){e.view=fresh;bindPending(e);}
  if(stale(e))rebuildEntry(e);
  ActionNet.publish(ActionNet.T_NAV,e.title,nav.path());
  SitesScreen.onPagePresented(e.view);
  currentTitle=e.title;plusOptions=e.plusOptions;updateChrome(e);
  if(fade)Motion.crossFade(content,e.view,forward);else swapInstant(e.view);
  ImageLoader.wake(); // fila de imagens retoma pelo visivel
 }
 void rebuildEntry(Nav.Entry e){
  java.util.List<Integer> scrolls=new ArrayList<>();collectScrolls(e.view,scrolls);
  View v=e.factory.get();if(v==null)return;
  e.view=v;bindPending(e);
  java.util.List<ScrollView> svs=new ArrayList<>();collectScrollViews(v,svs);
  for(int i=0;i<Math.min(scrolls.size(),svs.size());i++){
   final ScrollView sv=svs.get(i);final int y=scrolls.get(i);
   sv.post(()->sv.scrollTo(0,y));}
  e.themeGen=themeGen;snapshotGens(e);
 }
 void collectScrolls(View v,java.util.List<Integer> out){
  if(v instanceof ScrollView)out.add(((ScrollView)v).getScrollY());
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)
   collectScrolls(((ViewGroup)v).getChildAt(i),out);
 }
 void collectScrollViews(View v,java.util.List<ScrollView> out){
  if(v instanceof ScrollView)out.add((ScrollView)v);
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)
   collectScrollViews(((ViewGroup)v).getChildAt(i),out);
 }
 void swapInstant(View v){
  Motion.cancelPageTransition(content); // fim velho nao sobrescreve
  for(int i=content.getChildCount()-1;i>=0;i--){View ch=content.getChildAt(i);
   ch.animate().cancel();content.removeView(ch);ch.setAlpha(1f);
   ch.setScaleX(1f);ch.setScaleY(1f);ch.setTranslationX(0f);}
  if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v);
  v.animate().cancel();v.setAlpha(1f);v.setScaleX(1f);v.setScaleY(1f);
  v.setTranslationX(0f);content.addView(v);
 }
 /** Voltar um nivel pelo caminho anterior; interceptador da tela (site)
  *  anda dentro dela primeiro. Na raiz, sai do app. */
 public void back(){
  Nav.Entry top=nav.top();if(top==null){finish();return;}
  if(top.back!=null&&top.back.getAsBoolean())return;
  Nav.Entry e=nav.pop();if(e==null){finish();return;}
  present(e,top.back==null&&e.back==null,false); // volta: gesto inverso
 }
 /** 1.69: sair da pagina v direto p/ a anterior do APP, sem o
  *  interceptador de voltar dela. Era o defeito do "Retornar ao
  *  app (sem perder o caminho)": ele chamava back(), que primeiro
  *  anda no historico do SITE (bs.back -> wv.goBack()) — no
  *  Instagram nunca saia e no Google Imagens retrocedia paginas.
  *  Aqui a entrada do site sai da pilha de uma vez (com o menu
  *  Funcoes se ele ainda estiver acima), a WebView retida NAO e
  *  destruida e reabrir o site volta a mesma pagina/rolagem.
  *  Se v nao esta na pilha, nao mexe em nada (nunca fecha a
  *  pagina errada por um toque atrasado). */
 public void leavePage(View v){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   ActionNet.ui(this,()->leavePage(v));return;}
  int at=-1;
  for(int i=nav.stack.size()-1;i>=0;i--)
   if(nav.stack.get(i).view==v){at=i;break;}
  if(at<0)return;
  Nav.Entry leaving=nav.stack.get(at);
  while(nav.stack.size()>at)nav.stack.remove(nav.stack.size()-1);
  Nav.Entry e=nav.top();
  if(e==null){go("Início");return;}
  present(e,leaving.back==null&&e.back==null,false);
 }
 protected void onResume(){super.onResume();Fullscreen.apply(this);ActionNet.setForeground(true);
  // So o navegador DA TELA ATUAL retoma; coberto continua pausado
  // (antes pauseAll(false) retomava o site escondido atras de outra pagina).
  SitesScreen.onPagePresented(nav.top()==null?null:nav.top().view);}
 protected void onPause(){SitesScreen.pauseAll(true);ActionNet.setForeground(false);super.onPause();}
 public void onTrimMemory(int level){super.onTrimMemory(level);ActionNet.onTrim(level);}
 public void onLowMemory(){super.onLowMemory();ActionNet.onTrim(80);}
 protected void onDestroy(){ActionNet.unsubscribeScope(this);super.onDestroy();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleShare(i);}
 public void onWindowFocusChanged(boolean hasFocus){
  super.onWindowFocusChanged(hasFocus);
  if(hasFocus)Fullscreen.apply(this);}
 public void onBackPressed(){back();}
 /** Permanencia: aplicar tema/fonte/dado reconstrói a tela ATUAL no lugar
  *  (e fundo/+), nunca recria a Activity nem volta a inicial. As
  *  telas abaixo na pilha se reconstroem ao retornar, com rolagem. */
 public void rebuild(){
  if(Looper.myLooper()!=Looper.getMainLooper()){
   ActionNet.ui(this,this::rebuild);return;}
  lastRebuildAt=System.currentTimeMillis();
  theme=new Theme(store);Motion.configure(store);themeGen++;applyBackground();refreshChrome();
  Nav.Entry e=nav.top();if(e==null)return;
  if(e.factory!=null){rebuildEntry(e);swapInstant(e.view);plusOptions=e.plusOptions;currentTitle=e.title;updateChrome(e);ImageLoader.wake();}
 }
 void applyBackground(){
  if(bgView==null)return;
  String path=store.s("bgphoto","");
  // 1.83: sem foto propria, o fundo predominante e a imagem da
  // identidade do tema (claro pastel/escuro roxo, embutida),
  // nitida; com foto propria, ela predomina como sempre (com a
  // nitidez/desfoque regulavel). Trocar claro/escuro troca a
  // imagem; a foto propria guardada nao se perde.
  boolean identity=path.isEmpty();
  String stamp=identity?("tema:"+(theme.dark?"escuro":"claro"))
   :path+"|"+new java.io.File(path).lastModified();
  if(!stamp.equals(bgPath)){bgPath=stamp;
   final String want=stamp; // decode fora da UI, fundo antigo fica
   if(identity)ThemeIdentity.loadBackground(this,theme.dark,bmp->{
     if(bmp!=null&&want.equals(bgPath)){bgBitmap=bmp;applyBackground();}});
   else ImageLoader.load(path,1200,bmp->{
     if(bmp!=null&&want.equals(bgPath)){bgBitmap=bmp;applyBackground();}});}
  bgView.setBackgroundColor(theme.bg());
  // blur real so na foto propria; identidade entra nitida
  BackgroundBlur.apply(bgView,bgBitmap,identity?100:theme.bgSharpness);
 }
 /** Previa ao arrastar a barra em Temas, sem reconstruir a pagina. */
 public void previewBackground(int sharpness){
  theme.bgSharpness=Math.max(0,Math.min(100,sharpness));
  // previa da nitidez so com foto propria; fundo do tema e nitido
  if(bgView!=null&&bgBitmap!=null&&!store.s("bgphoto","").isEmpty())
   BackgroundBlur.apply(bgView,bgBitmap,theme.bgSharpness);
 }
 void refreshChrome(){ // tema novo: recria so o + com a cor do tema
  if(plusFab==null)return;ViewGroup parent=(ViewGroup)plusFab.getParent();
  if(parent==null)return;
  parent.removeView(plusFab);
  plusFab=fab("＋",1,36,v->openPlusMenu());parent.addView(plusFab);
  Nav.Entry e=nav.top();if(e!=null)updateChrome(e);
 }
 /** Sem rodape em nenhuma pagina: a pagina atual ocupa a tela toda e
  *  o + fica sempre visivel no canto inferior direito. Retornar uma
  *  etapa e pelo gesto de borda / voltar nativo. */
 void updateChrome(Nav.Entry e){
  if(plusFab!=null)plusFab.setVisibility(View.VISIBLE);
 }
 /** Janela do +: na inicial (limpa, sem tiles) leva as opcoes de
  *  funcao do app; nas paginas internas, as opcoes da pagina e por
  *  ultimo "Inicio", que traz de volta a inicial sem funcoes (pela
  *  pilha, sem duplicar). */
 void openPlusMenu(){
  BooksScreen.prewarm(this); // capas prontas antes de tocar Livros
  // Funcoes extras sempre no botao +: abre NOVA TELA de funcoes,
  // retorno pelo gesto de borda / voltar (um nivel na pilha).
  if("Funções".equals(currentTitle))return;
  boolean home="Início".equals(currentTitle);
  List<PlusOption> opts=new ArrayList<>();
  if(home)opts.addAll(appFunctions());
  else{
   if(plusOptions!=null)opts.addAll(plusOptions);
   opts.add(new PlusOption("Início","⌂",()->go("Início")));}
  LinearLayout col=Ui.col(this);col.addView(Ui.text(this,theme,"Funções",28,true));
  col.addView(Ui.sub(this,theme,(home?"Escolha uma função":currentTitle)
   +" — arraste da borda para voltar"));
  // Layout Pinterest: secoes agrupadas como as configuracoes dele.
  if(home){
   PinterestMenu.section(this,theme,col,"Estudar",plusTiles(opts,0,6));
   PinterestMenu.section(this,theme,col,"Descobrir",plusTiles(opts,6,8));
   PinterestMenu.section(this,theme,col,"Conta e ajustes",plusTiles(opts,8,11));
  }else{
   PinterestMenu.section(this,theme,col,"Nesta página",
    plusTiles(opts,0,opts.size()-1));
   PinterestMenu.section(this,theme,col,"Navegação",
    plusTiles(opts,opts.size()-1,opts.size()));}
  pendingPlus=null;pendingBack=null;
  show(Ui.scroll(this,col),"Funções");
 }
 /** Opcoes de funcao do app, acessadas pelo + da inicial limpa. */
 List<View> plusTiles(List<PlusOption> opts,int from,int to){
  List<View> tiles=new ArrayList<>();
  for(int i=from;i<Math.min(to,opts.size());i++){final PlusOption o=opts.get(i);
   tiles.add(Icons.menuTile(this,theme,o.glyph,o.label,i,v->{
    // 1.63: SEM trava permanente no tile. Desde a 1.61 o menu
    // Funcoes fica RETIDO embaixo da pagina escolhida; marcar o
    // tile como "ja usado" (tag) fazia a pagina abrir uma vez e
    // nunca mais reabrir ao voltar ao menu, em todas as telas.
    // Toque duplo nao duplica: a navegacao e sincrona, a pagina
    // nova cobre o menu no mesmo toque e go() na rota atual volta.
    // 1.61: pagina escolhida no menu empilha SOBRE o menu Funcoes:
    // sair dela volta ao menu, nao a tela inicial (pedido dele).
    if(o.opensPage||"Início".equals(o.label))o.action.run();
    // Handler da UI, nao v.postDelayed: ao voltar p/ um site a tela
    // Funcoes sai na hora (sem fade) e o tile desanexado nunca mais
    // executava a acao do + (janela de funcoes do site nao abria).
    else{back();new android.os.Handler(android.os.Looper.getMainLooper())
     .postDelayed(()->{if(!isFinishing()&&!isDestroyed())o.action.run();},60);}}));}
  return tiles;}
 List<PlusOption> appFunctions(){
  // Ordem = secoes do menu Pinterest: Estudar, Descobrir, Conta e ajustes
  String[][] pages={{"▦","Pastas"},{"▣","Pranchetas"},{"◐","Cores"},
   {"▤","Livros"},{"▶","Aulas"},{"✦","Inspiração"},
   {"◎","Sites"},{"?","Ajuda"},
   {"✎","Temas"},{"⬇","Backup"},{"◉","Perfil"}};
  List<PlusOption> opts=new ArrayList<>();
  for(String[] p:pages){final String name=p[1];
   opts.add(PlusOption.page(name,p[0],()->go(name)));}
  return opts;
 }
 View fab(String glyph,int idx,int bottomMargin,View.OnClickListener cb){
  LinearLayout cell=new LinearLayout(this);cell.setGravity(Gravity.CENTER);
  // 1.70: flutuante SEM tile/vidro/borda — so o glifo em gradiente
  // com sombra difusa de 50% (core/Icons), como icones e botoes.
  cell.setBackgroundColor(Color.TRANSPARENT);
  cell.setContentDescription("Funções da página");
  cell.setOnClickListener(cb);
  ImageView iv=new ImageView(this);iv.setImageDrawable(Icons.icon(glyph,idx,theme));
  int icon=theme.scaled(96,theme.iconScale);cell.addView(iv,new LinearLayout.LayoutParams(icon,icon));
  int box=theme.scaled(120,theme.buttonScale);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(box,box,Gravity.BOTTOM|Gravity.END);
  lp.setMargins(0,0,28,bottomMargin);cell.setLayoutParams(lp);return cell;
 }
 /** Gesto de borda: arrastar da borda para dentro retorna uma etapa
  *  anterior da navegacao, em qualquer pagina interna. */
 public boolean dispatchTouchEvent(MotionEvent ev){
  int w=getWindow().getDecorView().getWidth();
  switch(ev.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    edgeDownX=(ev.getX()<72||ev.getX()>w-72)?ev.getX():-1;edgeDownY=ev.getY();break;
   case MotionEvent.ACTION_UP:
    if(edgeDownX>=0&&nav.stack.size()>1){
     float dx=ev.getX()-edgeDownX,dy=Math.abs(ev.getY()-edgeDownY);
     boolean inward=edgeDownX<72?dx>140:dx<-140;
     if(inward&&dy<110){edgeDownX=-1;back();return true;}}
    edgeDownX=-1;break;
   case MotionEvent.ACTION_CANCEL:edgeDownX=-1;break;}
  return super.dispatchTouchEvent(ev);
 }
 // Imagem sempre pela galeria de fotos (ACTION_PICK/MediaStore), nunca gestor de ficheiros.
 void pickGallery(int code,String mime,boolean multiple){
  Intent i=new Intent(Intent.ACTION_PICK);
  i.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,mime);
  if(multiple)i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  try{startActivityForResult(i,code);}
  catch(ActivityNotFoundException e){
   Intent f=new Intent(Intent.ACTION_GET_CONTENT);f.setType(mime);
   f.addCategory(Intent.CATEGORY_OPENABLE);
   if(multiple)f.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
   startActivityForResult(Intent.createChooser(f,"Galeria"),code);}
  Motion.activityFade(this);}
 /** 1.88: segurar numa imagem (pasta/prancheta/visualizador/capa/
  *  perfil/paleta, menu unico core/ImageActions) -> "Gerar paleta
  *  da imagem": coleta ate 20 cores do arquivo como ele esta, sem
  *  alterar imagem nem pasta, e abre a pagina nova da paleta com
  *  cores+misturas dela sobre a pagina atual (voltar retorna onde
  *  estava). paletteImage ganha copia propria como no seletor da
  *  galeria, p/ salvar a paleta nao depender do arquivo da pasta. */
 public void openImagePalette(String path){
  if(path==null||path.isEmpty())return;
  ActionNet.io("palette:fromImage",()->{
   java.util.List<Integer> pal=PaletteExtractor.extractFile(path);
   if(pal.isEmpty()){
    toast("Não consegui ler as cores dessa imagem");return;}
   java.util.List<String> hexes=new ArrayList<>();
   for(int col:pal)hexes.add(PaletteExtractor.hex(col));
   store.list("palette",hexes);
   String p=copyFileToImages(path);
   store.putS("paletteImage",p!=null?p:path);
   toast("Paleta gerada: "+hexes.size()+" cores");
   ActionNet.ui(this,()->ImagePaletteScreen.open(this));});
 }
 String copyFileToImages(String path){
  java.io.File src=new java.io.File(path);
  java.io.File dst=new java.io.File(store.dir("images"),
   "palette"+System.nanoTime()+".img");
  try(java.io.InputStream in=new java.io.FileInputStream(src);
      java.io.FileOutputStream out=new java.io.FileOutputStream(dst)){
   byte[]buf=new byte[32768];int n;long total=0;
   while((n=in.read(buf))>0){total+=n;
    if(total>100L*1024*1024){out.close();dst.delete();return null;}
    out.write(buf,0,n);}
   return total>0?dst.getAbsolutePath():null;
  }catch(Exception e){dst.delete();return null;}}
 public void pickImage(int code){pickGallery(code,"image/*",false);}
 public void pickImages(int code){pickGallery(code,"image/*",true);}
 // So PDF usa gestor de ficheiros: tenta ZArchiver e a pasta escolhida vira raiz padrao.
 public void pickTree(int code){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  String saved=store.s("booksTree","");
  Uri initial=!saved.isEmpty()?Uri.parse(saved)
   :DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Download");
  i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,initial);
  String[] zarchiver={"ru.zdevs.zarchiver","ru.zdevs.zarchiver.pro"};
  for(String pkg:zarchiver){
   Intent z=new Intent(i);z.setPackage(pkg);
   if(getPackageManager().resolveActivity(z,0)!=null){
    try{startActivityForResult(z,code);Motion.activityFade(this);return;}
    catch(ActivityNotFoundException|SecurityException ignored){break;}}}
  try{startActivityForResult(i,code);}catch(Exception e){toast("Sem gestor de arquivos");}
  Motion.activityFade(this);}
 /** Pasta do aparelho (SAF) p/ baixar imagens/fontes: seletor do
  *  sistema com escrita persistida, sem permissao ampla. */
 public void pickFolderTree(int code,String initial){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
   |Intent.FLAG_GRANT_WRITE_URI_PERMISSION
   |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
   |Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
  try{i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,
   DocumentsContract.buildDocumentUri(
    "com.android.externalstorage.documents",
    initial==null||initial.isEmpty()?"primary:Pictures":initial));}
  catch(Exception ignored){}
  // 1.70: arquivos internos pelo ZArchiver primeiro; gestor
  // nativo so reserva (backup continua nativo p/ Drive/local).
  for(String pkg:new String[]{"ru.zdevs.zarchiver","ru.zdevs.zarchiver.pro"}){
   Intent z=new Intent(i);z.setPackage(pkg);
   if(getPackageManager().resolveActivity(z,0)!=null){
    try{startActivityForResult(z,code);Motion.activityFade(this);return;}
    catch(ActivityNotFoundException|SecurityException ignored){break;}}}
  toast("ZArchiver não encontrado — abrindo gestor do sistema");
  try{startActivityForResult(i,code);}catch(Exception e){toast("Sem gestor de arquivos");}
  Motion.activityFade(this);}
 public void pickFile(int code,String mime){
  if(mime!=null&&mime.startsWith("image/")){pickGallery(code,mime,false);return;}
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType(mime);i.addCategory(Intent.CATEGORY_OPENABLE);
  try{startActivityForResult(i,code);}catch(Exception e){toast("Sem app para abrir");}
  Motion.activityFade(this);}
 public void pickFiles(int code,String mime){ // memoria interna, varias (fontes)
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType(mime);i.addCategory(Intent.CATEGORY_OPENABLE);
  i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"font/ttf","font/otf","font/collection","application/x-font-ttf","application/x-font-otf","application/zip","*/*"});
  try{startActivityForResult(i,code);}catch(ActivityNotFoundException e){toast("Sem gestor de arquivos");}
  Motion.activityFade(this);}
 public void createDoc(int code,String name){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
  i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,name);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  try{startActivityForResult(i,code);}catch(Exception e){toast("Sem app para salvar");}
  Motion.activityFade(this);}
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(result!=RESULT_OK||data==null)return;
  if(code==45){Uri tree=data.getData();
   try{getContentResolver().takePersistableUriPermission(tree,
    Intent.FLAG_GRANT_READ_URI_PERMISSION
    |Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}
   catch(SecurityException ignored){}
   DeviceFolders.deliver(tree);return;}
  // Copiar imagem/paleta/importar varias: fora da UI (antes
  // congelava ao voltar da galeria); toast/rebuild/go ja sao seguros
  // de qualquer thread pela rede.
  if(code==31||code==32||code==33||code==35||code==37||code==41||code==42){
   final int cc=code;final Intent dd=data;
   ActionNet.io("pick:"+cc,()->handleResult(cc,dd));return;}
  handleResult(code,data);}
 void handleResult(int code,Intent data){
  try{
   if(code==31||code==32||code==33){String p=Ui.copyUri(this,data.getData(),store.dir("images"),"pick");
    if(p!=null){store.putS(code==31?"cover":code==32?"profile":"bgphoto",p);rebuild();}}
   else if(code==37){ // imagem inferior da galeria / gerada salva
    String p=Ui.copyUri(this,data.getData(),store.dir("images"),"homelower");
    if(p!=null&&Ui.load(p,64)!=null){
     boolean ai=HomeLowerImage.pending(store,HomeLowerImage.PENDING_AI);
     HomeLowerImage.applyPath(this,p,ai?"Gerada com IA no Muse":"Galeria do aparelho");
     toast("Imagem inferior aplicada");rebuild();}
    else toast("Não consegui usar essa imagem");}
   else if(code==35){Uri u=data.getData();
    java.util.List<Integer> pal=PaletteExtractor.extract(this,u);
    if(pal.isEmpty()){toast("Nao consegui ler as cores dessa imagem");}
    else{java.util.List<String> hexes=new ArrayList<>();
     for(int col:pal)hexes.add(PaletteExtractor.hex(col));
     store.list("palette",hexes);
     String p=Ui.copyUri(this,u,store.dir("images"),"palette");
     if(p!=null)store.putS("paletteImage",p);
     toast("Paleta extraída: "+hexes.size()+" cores");}
    // 1.88: destino e a pagina nova da paleta, nao mais a pagina
    // Cores espremida; ja nela, reconstrói no lugar (rolagem
    // preservada), fora dela empilha a pagina nova sobre onde
    // estava (voltar retorna onde estava).
    if(nav.top()!=null&&nav.top().key.equals(ImagePaletteScreen.TITLE))
     rebuild();
    else ActionNet.ui(this,()->ImagePaletteScreen.open(this));}
   else if(code==41||code==42){
    List<Uri> uris=new ArrayList<>();
    if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)
     uris.add(data.getClipData().getItemAt(i).getUri());
    else if(data.getData()!=null)uris.add(data.getData());
    String key=code==41?"imgs:"+store.s("importFolder","Referências")
                       :"board:"+store.s("importBoard","Prancheta 1");
    List<String> list=store.list(key);int added=0;
    for(Uri u:uris){String p=Ui.copyUri(this,u,store.dir("images"),"imp");
     if(p!=null&&PhantomItems.validImage(p,true)&&list.size()<800&&!list.contains(p)){list.add(p);added++;}}
    if(added>0){
     // Pasta/prancheta de destino so entra na lista com imagem de
     // verdade — cancelar/falhar nao gera item vazio invisivel.
     if(code==41){String folder=store.s("importFolder","Referências");
      List<String> f=store.list("folders");
      if(!f.contains(folder)){f.add(folder);store.list("folders",f);}}
     else{String board=store.s("importBoard","Prancheta 1");
      List<String> b=store.list("boards");
      if(!b.contains(board)){b.add(board);store.list("boards",b);}}
     store.list(key,list);}
    toast(added+" imagens importadas");rebuild();} // permanece na pasta/prancheta aberta
   else if(code==43){Uri u=data.getData();
    try{getContentResolver().takePersistableUriPermission(u,
     Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
    store.putS("booksTree",u.toString());rebuild();} // permanece em Livros
   else if(code==36){ // fontes da memoria interna (varias / zip)
    List<Uri> uris=new ArrayList<>();
    if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)
     uris.add(data.getClipData().getItemAt(i).getUri());
    else if(data.getData()!=null)uris.add(data.getData());
    ProgressDialog pd=new ProgressDialog(this);
    pd.setMessage("Instalando fontes…");pd.setCancelable(false);Motion.showProgress(pd);
    ActionNet.heavy("fonts:install",()->{List<String> ok=new ArrayList<>();
     for(Uri u:uris)ok.addAll(Fonts.installFromUri(this,u));
     runOnUiThread(()->{if(isFinishing()||isDestroyed())return;pd.dismiss();
      toast(ok.isEmpty()?"Nenhum arquivo era fonte ttf/otf (ou zip com fontes)"
       :"Instalada(s): "+String.join(", ",ok));
      rebuild();});});}
   else if(code>=51&&code<=56){
    ProgressDialog pd=new ProgressDialog(this);
    pd.setMessage("Processando backup…");pd.setCancelable(false);Motion.showProgress(pd);
    final Uri uri=data.getData();final int cc=code;
    ActionNet.heavy("backup:process",()->{String msg;try{
      if(cc==51||cc==52){BackupUtil.exportZip(this,uri,cc==51);msg="Backup exportado";}
      else if(cc==53)msg=BackupUtil.importProprio(this,uri);
      else if(cc==55){BackupCrypto.exportEncrypted(this,uri,BackupCrypto.pendingPassword);
       BackupCrypto.pendingPassword=null;msg="Backup com senha exportado";}
      else if(cc==56){msg=BackupCrypto.importEncrypted(this,uri,BackupCrypto.pendingPassword);
       BackupCrypto.pendingPassword=null;}
      else msg=BackupUtil.importVictorCria(this,uri);
     }catch(Exception e){msg="Erro: "+e.getMessage();}
     final String m=msg;runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
      pd.dismiss();toast(m);
      // import/export mexe em tudo: caches e navegadores velhos morrem,
      // a rede avisa todas as paginas e a atual se reconstroi limpa.
      ImageLoader.clear();SitesScreen.destroyAll();
      ActionNet.bump(ActionNet.T_BACKUP);ActionNet.bump(ActionNet.T_DATA);
      ActionNet.bump(ActionNet.T_THEME);ActionNet.bump(ActionNet.T_PROFILE);
      rebuild();});
    });}
  }catch(Exception e){toast("Erro: "+e.getMessage());}
 }
}
