
package com.victor.victorcria.novo.profile;
/** Página Perfil: capa, foto, dados e funções do perfil. */
import android.app.*;import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.home.CoverFadeView;import java.util.*;
public class ProfileScreen{
 /** 1.82: a capa do Perfil desce ate ~62% da altura do POCO
  *  (linha magenta do print dele) e chega nesse limite com
  *  alfa 0 exato, dissolvendo no fundo. 1.84: Estudando agora saiu do Perfil p/ Pranchetas; o limite da capa e
  *  medido no fim real de "Tempo de estudo" (item seguinte
  *  de ESTUDO), mantendo a capa atras de nome/CONTA/ESTUDO.
  *  A altura inicial e essa fracao da tela (sem salto no
  *  primeiro quadro); depois do layout ela e ajustada p/ a
  *  posicao real do item, valendo com qualquer tamanho de
  *  fonte/botao/acessibilidade. */
 static final float COVER_END_SCREEN_FRACTION=0.62f;
 static final float COVER_FADE_START=0.48f;
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  // Pilha dentro da rolagem: capa atras, conteudo na frente.
  // Rolar leva a capa junto (ela nao fica fixa atras dos itens
  // de baixo) e os toques dos itens continuam os mesmos; area
  // livre sobre a capa mantem o segurar-p/-opcoes da imagem.
  FrameLayout stack=new FrameLayout(c);
  LinearLayout col=Ui.col(c);col.setPadding(0,0,0,160);
  int screenH=c.getResources().getDisplayMetrics().heightPixels;
  int coverH=Math.max(560,Math.round(screenH*COVER_END_SCREEN_FRACTION));
  // Mesma vista da capa da Inicial: mascara de alfa REAL
  // (DST_IN, smootherstep), nunca veu de cor por cima — o
  // veu opaco ate t.bg() que havia aqui saiu.
  CoverFadeView cover=new CoverFadeView(c);
  cover.setFallbackColor(t.accent2);
  cover.setFadeStart(COVER_FADE_START);
  stack.addView(cover,new FrameLayout.LayoutParams(-1,coverH,Gravity.TOP));
  loadCover(cover,st.s("cover",""));
  ImageActions.attach(h,cover,st.s("cover",""),"cover");
  FrameLayout hero=new FrameLayout(c);
  // Foto de perfil configuravel (1.70): mesmo formato/tamanho/
  // borda/sombra da inicial, vindos de Temas > Foto de perfil.
  ProfilePhotoView prof=new ProfilePhotoView(c);prof.configure(t);
  // 1.82: foto de perfil hi-res (sem teto de miniatura), mesmo
  // pedido da Inicial/previa em Temas p/ compartilhar cache.
  ImageLoader.loadHiResFor(prof,st.s("profile",""),
   ImageLoader.PROFILE_MAX,bmp->prof.post(()->
   prof.setImageBitmap(bmp)));
  int profH=Math.round(240*t.profileSize/100f);
  int profW=ProfilePhotoView.widthFor(t.profileShape,profH);
  FrameLayout.LayoutParams pl=new FrameLayout.LayoutParams(profW,profH,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
  pl.setMargins(0,0,0,20);hero.addView(prof,pl);
  // 1.71: foto na frente da capa e do gradiente de fade, nitida.
  prof.setAlpha(1f);prof.bringToFront();
  col.addView(hero,new LinearLayout.LayoutParams(-1,560));
  ImageActions.attach(h,prof,st.s("profile",""),"profile");
  TextView nm=Ui.text(c,t,st.s("name","Victor Oliveira"),26,true);nm.setGravity(Gravity.CENTER);col.addView(nm);
  TextView fc=Ui.sub(c,t,st.s("focus",""));fc.setGravity(Gravity.CENTER);col.addView(fc);
  LinearLayout inner=Ui.col(c);inner.setPadding(18,10,18,160);
  java.util.List<View> tiles=new ArrayList<>(); // Conta
  tiles.add(Icons.menuTile(c,t,"▣","Trocar capa",0,v->h.pickImage(31)));
  tiles.add(Icons.menuTile(c,t,"◉","Trocar foto",1,v->h.pickImage(32)));
  tiles.add(Icons.menuTile(c,t,"✎","Nome e foco",2,v->edit(h)));
  PinterestMenu.section(c,t,inner,"Conta",tiles);tiles=new ArrayList<>(); // Estudo
  View studyAnchorTile=Icons.menuTile(c,t,"◷","Tempo de estudo",11,v->studyTimer(h));
  tiles.add(studyAnchorTile);
  tiles.add(Icons.menuTile(c,t,"♪","Mini player",10,v->miniPlayer(h)));
  PinterestMenu.section(c,t,inner,"Estudo",tiles);tiles=new ArrayList<>(); // Referências
  tiles.add(Icons.menuTile(c,t,"◎","Redes e sites",4,v->h.go("Sites")));
  tiles.add(Icons.menuTile(c,t,"▦","Bancos referência",5,v->banks(h)));
  tiles.add(Icons.menuTile(c,t,"⬆","Importar pasta",6,v->importFolder(h)));
  PinterestMenu.section(c,t,inner,"Referências",tiles);tiles=new ArrayList<>(); // Aparelho e ajuda
  tiles.add(Icons.menuTile(c,t,"♻","Lixeira 30 dias",7,v->ImageActions.showTrash(h)));
  tiles.add(Icons.menuTile(c,t,"♿","Acessibilidade",8,v->{boolean b=!st.b("a11y",false);st.putB("a11y",b);h.toast("Acessibilidade "+(b?"ligada":"desligada"));h.rebuild();}));
  tiles.add(Icons.menuTile(c,t,"🧹","Limpar cache",9,v->clearCache(h)));
  tiles.add(Icons.menuTile(c,t,"?","Como usar",12,v->Motion.showDialog(new AlertDialog.Builder(c).setTitle("VICTOR CRIA")
   .setMessage("Botão + em qualquer página abre a tela de Funções da página, com Início para voltar à tela inicial; arraste da borda para retornar uma etapa.\n\nSites: segurar baixa a imagem; no + do site, ler imagens da tela, X para e vira play para retomar. Compartilhar link ou imagem de outro app cai direto aqui.\n\nPastas e pranchetas funcionam offline. Backup total guarda mídias, dados e links; importar mescla sem apagar o que já existe.\n\nSegurar uma imagem em qualquer lugar abre renomear, girar, lixeira, prancheta e galeria.")
   .setPositiveButton("OK",null))));
  PinterestMenu.section(c,t,inner,"Aparelho e ajuda",tiles);col.addView(inner);
  stack.addView(col,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
  // Limite exato da capa = fim real de "Tempo de estudo" na
  // coluna (1.84: ancora apos a saida de Estudando agora).
  // Medido no layout, nao chutado: fonte/botao maiores descem
  // a capa junto. Mudar a
  // altura da capa nao muda a posicao do item (coluna ancorada
  // no topo), entao o ajuste converge sem laco nem salto de
  // rolagem; o alfa ja e 0 nessa borda, sem corte seco.
  studyAnchorTile.addOnLayoutChangeListener(
   (v,l,tp,r,b,ol,ot,or,ob)->{
    int end=b;View cur=v;
    while(cur.getParent() instanceof View&&cur.getParent()!=stack){
     cur=(View)cur.getParent();end+=cur.getTop();}
    FrameLayout.LayoutParams lp=
     (FrameLayout.LayoutParams)cover.getLayoutParams();
    if(end>560&&lp.height!=end){lp.height=end;
     cover.setLayoutParams(lp);}});
  h.setPlusOptions(
   PlusOption.page("Estatísticas de estudo","◷",()->StudyStatsScreen.open(h)),
   new PlusOption("Editar perfil","✎",()->edit(h)),
   new PlusOption("Remover capa","▣",()->{st.putS("cover","");h.toast("Capa removida");h.rebuild();}),
   new PlusOption("Remover foto","◉",()->{st.putS("profile","");h.toast("Foto removida");h.rebuild();}));
  return Ui.scroll(c,stack);
 }
 /** Capa em alta resolucao (1.82): caminho hi-res da prancheta
  *  (1.73/1.74), sem o teto de miniatura de 384px do POCO nem
  *  o cache em disco recomprimido (JPEG 82/RGB_565) que
  *  lavavam a capa pedida a 1200px. Em cache, entra pronta
  *  sem fade (sem piscar no retorno); fora dele, fade suave
  *  so da capa, conteudo na frente intacto. */
 static void loadCover(CoverFadeView cover,String path){
  if(path==null||path.isEmpty())return;
  boolean cached=ImageLoader.cachedHiRes(path,
   ImageLoader.DISPLAY_MAX)!=null;
  ImageLoader.loadHiResFor(cover,path,ImageLoader.DISPLAY_MAX,
   bmp->{if(bmp==null)return;
    cover.post(()->{cover.setImageBitmap(bmp);
     if(!cached)Motion.fadeIn(cover);});});}
 /** Mini player: controla a musica que ja toca no aparelho. */
 static void miniPlayer(Host h){
  Context c=h.activity();
  android.media.AudioManager am=(android.media.AudioManager)
   c.getSystemService(Context.AUDIO_SERVICE);
  boolean playing=am!=null&&am.isMusicActive();
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Mini player")
   .setMessage(playing?"Música tocando no aparelho."
    :"Nenhuma música tocando agora. Abra seu app de música e volte aqui.")
   .setItems(new String[]{"⏮ Anterior","⏯ Tocar / Pausar","⏭ Próxima"},(d,w)->{
    int code=w==0?android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
     :w==1?android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
     :android.view.KeyEvent.KEYCODE_MEDIA_NEXT;
    if(am!=null){
     am.dispatchMediaKeyEvent(new android.view.KeyEvent(
      android.view.KeyEvent.ACTION_DOWN,code));
     am.dispatchMediaKeyEvent(new android.view.KeyEvent(
      android.view.KeyEvent.ACTION_UP,code));}
    miniPlayer(h);})
   .setNegativeButton("Fechar",null));
 }
 static final boolean[] clearingCache={false};
 /** Limpar cache fora da UI, com resultado real (bytes e arquivos
  *  que sairam de verdade; falha parcial e dita, nao escondida).
  *  So cache do app (interno/externo), nunca dados do usuario. */
 static void clearCache(Host h){
  if(clearingCache[0]){h.toast("Já estou limpando o cache…");return;}
  clearingCache[0]=true;
  h.toast("Limpando cache…");
  com.victor.victorcria.novo.core.ActionNet.io("cache:clear",()->{
   long[] stats={0,0,0}; // bytes, arquivos, falhas
   deleteCounted(h.activity().getCacheDir(),stats,false);
   try{deleteCounted(h.activity().getExternalCacheDir(),stats,false);}
   catch(Exception ignored){}
   clearingCache[0]=false;
   final long bytes=stats[0],files=stats[1],failed=stats[2];
   h.activity().runOnUiThread(()->{
    if(h.activity().isFinishing())return;
    String size=bytes>=1024*1024
     ?String.format(Locale.US,"%.1f MB",bytes/1048576.0)
     :Math.max(0,bytes/1024)+" KB";
    h.toast(files==0?"Cache já estava limpo"
     :"Cache limpo: "+size+" ("+files+" arquivos)"
      +(failed>0?" · "+failed+" não saíram":""));});
  });}
 static void deleteCounted(java.io.File f,long[] stats,boolean self){
  if(f==null||!f.exists())return;
  if(f.isDirectory()){
   java.io.File[] a=f.listFiles();
   if(a!=null)for(java.io.File x:a)deleteCounted(x,stats,true);
   if(self&&!f.delete())stats[2]++;
   return;}
  long len=f.length();
  if(f.delete()){stats[0]+=len;stats[1]++;}
  else stats[2]++;}
 /** Importar pasta: destino definido ANTES de abrir a galeria
  *  (antes importFolder podia estar velho de outra tela e as
  *  imagens caiam na pasta errada). */
 static void importFolder(Host h){
  Context c=h.activity();Store st=h.store();
  PhantomItems.cleanFolders(st,false);
  List<String> folders=st.list("folders");
  // Referencias virtual: so nasce se importar de verdade.
  if(folders.isEmpty())folders.add("Referências");
  List<String> opts=new ArrayList<>(folders);opts.add("+ Nova pasta");
  Motion.showDialog(new AlertDialog.Builder(c)
   .setTitle("Importar para qual pasta?")
   .setItems(opts.toArray(new String[0]),(d,w)->{
    if(w==opts.size()-1){
     EditText e=new EditText(c);e.setHint("Nome da pasta");
     Motion.showDialog(new AlertDialog.Builder(c).setTitle("Nova pasta")
      .setView(e).setPositiveButton("Importar",(dd,ww)->{
       String n=e.getText().toString().trim();
       if(n.isEmpty()){h.toast("Dê um nome à pasta");return;}
       // Nao cria ainda: cancelar a galeria nao gera pasta vazia.
       st.putS("importFolder",n);h.pickImages(41);})
      .setNegativeButton("Cancelar",null));
    }else{
     st.putS("importFolder",folders.get(w));
     h.pickImages(41);}}));}
 static void edit(Host h){Context c=h.activity();Store st=h.store();
  LinearLayout l=Ui.col(c);l.setPadding(28,8,28,4);EditText n=new EditText(c);n.setText(st.s("name",""));n.setHint("Nome");
  EditText f=new EditText(c);f.setText(st.s("focus",""));f.setHint("Foco/objetivo");
  EditText g=new EditText(c);g.setText(st.s("goal",""));g.setHint("Objetivo ao usar o app");
  l.addView(n);l.addView(f);l.addView(g);
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Perfil").setView(l)
   .setPositiveButton("Salvar",(d,w)->{st.putS("name",n.getText().toString());
    st.putS("focus",f.getText().toString());st.putS("goal",g.getText().toString());h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 static final android.os.Handler timerHandler=
  new android.os.Handler(android.os.Looper.getMainLooper());
 static Runnable timerRun;
 static void studyTimer(Host h){Context c=h.activity();Store st=h.store();
  int mins=st.i("breakMins",50);
  EditText e=new EditText(c);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  e.setText(""+mins);e.setHint("Minutos até a pausa (1-480)");
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Tempo de estudo")
   .setMessage("Lembrete de pausa enquanto o app estiver aberto.")
   .setView(e)
   .setPositiveButton("Começar",(d,w)->{int m=50;
    try{m=Integer.parseInt(e.getText().toString());}catch(Exception ignored){}
    m=Math.max(1,Math.min(480,m));st.putI("breakMins",m);
    if(timerRun!=null)timerHandler.removeCallbacks(timerRun);
    final int mm=m;
    // Aviso flutuante de pausa (sem mascote, 1.65).
    timerRun=()->PauseNotice.show(h,
     ()->timerHandler.postDelayed(timerRun,5*60000L));
    timerHandler.postDelayed(timerRun,m*60000L);
    h.toast("Pausa em "+m+" min");})
   .setNeutralButton("Parar",(d,w)->{if(timerRun!=null)
    timerHandler.removeCallbacks(timerRun);h.toast("Timer parado");})
   .setNegativeButton("Cancelar",null));}
 static void banks(Host h){String[] b={"Poses gestuais","Mãos e anatomia","Rostos e expressões",
   "Anatomia humana","Roupas e dobras","Perspectiva e cenários"};
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle("Bancos de referência")
   .setItems(b,(d,w)->{Store st=h.store();List<String> f=st.list("folders");
    if(!f.contains(b[w]))f.add(b[w]);st.list("folders",f);
    com.victor.victorcria.novo.folders.FoldersScreen.keepEmpty(st,b[w]);
    h.toast("Pasta "+b[w]+" criada");}));}
}
