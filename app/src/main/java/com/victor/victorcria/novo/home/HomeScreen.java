package com.victor.victorcria.novo.home;
/** Tela inicial limpa: capa, ondas, foto de perfil e imagem inferior. */
import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.text.*;import java.util.*;
public class HomeScreen{
 // Capa grande, proporcional a tela do aparelho.
 static final float COVER_SCREEN_FRACTION=0.54f;
 // Decode fora da UI com cache por arquivo (caminho@modificado:
 // tamanho): abrir a inicial nao trava decodificando capa, foto,
 // papel de fundo na thread principal.
 // decode/cache: core/ImageLoader (rede), sem pool/cache proprios
 static void loadAsync(String path,int max,
   java.util.function.Consumer<Bitmap> done){
  if(path==null||path.isEmpty())return;
  ImageLoader.load(path,max,bmp->{if(bmp!=null)done.accept(bmp);});
 }
 /** 1.82: imagem grande de exibicao (capa, inferior, foto de
  *  perfil) pelo caminho hi-res da prancheta (1.73/1.74): sem
  *  o teto de miniatura de 384px do POCO nem o cache em disco
  *  recomprimido (JPEG 82/RGB_565) — era isso que lavava a
  *  capa pedida a 1600px e a inferior a 1400px. Em cache,
  *  entra pronta sem fade (sem piscar no retorno). */
 static void loadHiAsync(View target,String path,int max,
   java.util.function.BiConsumer<Bitmap,Boolean> done){
  if(path==null||path.isEmpty())return;
  boolean cached=ImageLoader.cachedHiRes(path,max)!=null;
  ImageLoader.loadHiResFor(target,path,max,
   bmp->{if(bmp!=null)done.accept(bmp,cached);});
 }
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  int screenH=c.getResources().getDisplayMetrics().heightPixels;
  int heroH=Math.max(920,Math.min(1440,Math.round(screenH*COVER_SCREEN_FRACTION)));
  int wavesH=Math.round(heroH*0.36f);
  String lowerPath=st.s("homeLower","");
  boolean hasLower=!lowerPath.isEmpty()&&new java.io.File(lowerPath).exists();
  LinearLayout col=Ui.col(c);
  // 1.53: com imagem inferior ela encaixa ate a borda de baixo
  // da tela (sem respiro final revelando o fim da foto).
  col.setPadding(0,0,0,hasLower?0:160);
  FrameLayout hero=new FrameLayout(c);
  // Capa com mascara de gradiente/transparencia real: esmaece ate alfa 0
  // revelando o fundo desfocado, sem faixa opaca nem corte seco embaixo.
  CoverFadeView cover=new CoverFadeView(c);
  cover.setFallbackColor(t.accent);
  hero.addView(cover,new FrameLayout.LayoutParams(-1,heroH)); // 1.67: entrada e da pagina (relogio unico), sem fade proprio dessincronizado
  loadHiAsync(cover,st.s("cover",""),ImageLoader.DISPLAY_MAX,
   (bmp,cached)->cover.post(()->{
    cover.setImageBitmap(bmp);if(!cached)Motion.fadeIn(cover);}));
  ImageActions.attach(h,cover,st.s("cover",""),"cover");
  // Nome do app no canto superior esquerdo, sobre a capa, com veu em
  // gradiente transparente no topo para ler sobre qualquer foto.
  View topScrim=new View(c);topScrim.setBackground(new android.graphics.drawable.GradientDrawable(
   android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
   new int[]{t.dark?0x59000000:0x59FFFFFF,0x00000000}));
  hero.addView(topScrim,new FrameLayout.LayoutParams(-1,Math.round(heroH*0.22f),Gravity.TOP));
  TextView appName=Ui.text(c,t,"VICTOR CRIA",17,true);
  appName.setLetterSpacing(0.22f);
  appName.setPadding(0,0,0,0);
  FrameLayout.LayoutParams an=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);
  an.setMargins(40,88,0,0);hero.addView(appName,an); // 1.67: entrada e da pagina (relogio unico), sem fade proprio dessincronizado
  // Versao do app no canto superior direito, lida do proprio app.
  TextView appVersion=Ui.text(c,t,version(c),15,true);
  appVersion.setPadding(0,0,0,0);
  FrameLayout.LayoutParams av=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
  av.setMargins(0,88,40,0);hero.addView(appVersion,av); // 1.67: entrada e da pagina (relogio unico), sem fade proprio dessincronizado
  // Ondas desfocadas em gradiente, atras da foto de perfil, animadas
  // suaves e com cores tiradas do papel de fundo (bgphoto). Sem foto de
  // fundo, a capa vira a fonte das cores; sem imagem, acentos do tema.
  CoverWaves waves=new CoverWaves(c,t,null); // acentos ate a foto chegar
  // Cores das ondas fora da UI: papel de fundo, senao a capa.
  String wallpaperPath=st.s("bgphoto","");
  if(!wallpaperPath.isEmpty())
   loadAsync(wallpaperPath,256,bmp->{
    int[] cols=WallpaperPalette.waveColors(bmp,t);
    waves.post(()->waves.setWaveColors(cols));});
  else loadAsync(st.s("cover",""),256,bmp->{
   int[] cols=WallpaperPalette.waveColors(bmp,t);
   waves.post(()->waves.setWaveColors(cols));});
  // Vista das ondas mais alta que a faixa visual: folga em cima para o
  // blur difundir sem ser cortado na borda da vista (linha marcada).
  hero.addView(waves,new FrameLayout.LayoutParams(-1,Math.round(wavesH*1.45f),Gravity.BOTTOM));
  // Foto de perfil configuravel (1.70): formato/tamanho/borda de
  // Temas valem aqui e no perfil, sombra difusa 50% do tema.
  ProfilePhotoView prof=new ProfilePhotoView(c);prof.configure(t);
  loadHiAsync(prof,st.s("profile",""),ImageLoader.PROFILE_MAX,
   (bmp,cached)->prof.post(()->{
    prof.setImageBitmap(bmp);if(!cached)Motion.fadeIn(prof);}));
  int profH=Math.round(260*t.profileSize/100f);
  int profW=ProfilePhotoView.widthFor(t.profileShape,profH);
  FrameLayout.LayoutParams pl=new FrameLayout.LayoutParams(profW,profH,Gravity.BOTTOM|Gravity.START);
  pl.setMargins(40,0,0,Math.round(wavesH*0.22f));hero.addView(prof,pl);
  ImageActions.attach(h,prof,st.s("profile",""),"profile");
  // Nome do usuario ao lado da foto de perfil, sobre as ondas.
  LinearLayout userBox=Ui.col(c);userBox.setPadding(0,0,0,0);
  TextView userName=Ui.text(c,t,st.s("name","Victor Oliveira"),28,true);
  userBox.addView(userName);
  TextView userFocus=Ui.sub(c,t,st.s("focus","Dominar gestual e desenho de imaginação"));
  userBox.addView(userFocus);
  FrameLayout.LayoutParams ub=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.START);
  ub.setMargins(40+profW+24,0,36,Math.round(wavesH*0.22f));hero.addView(userBox,ub); // 1.67: entrada e da pagina (relogio unico), sem fade proprio dessincronizado
  // 1.71: foto de perfil NA FRENTE de capa/ondas/gradientes,
  // nitida e opaca — nenhum blur ou veu desenhado por cima dela.
  prof.setAlpha(1f);prof.bringToFront();
  col.addView(hero);
  LinearLayout info=Ui.col(c);info.setPadding(36,10,36,0);
  TextView dateView=Ui.sub(c,t,dateText());
  info.addView(dateView);
  // Data/hora vivas enquanto a inicial esta na tela (antes ficava
  // a hora da abertura ate reconstruir a pagina).
  android.os.Handler dateHandler=
   new android.os.Handler(android.os.Looper.getMainLooper());
  Runnable[] dateTick={null};
  dateTick[0]=()->{
   if(!dateView.isAttachedToWindow())return;
   if(dateView.isShown())dateView.setText(dateText());
   dateHandler.postDelayed(dateTick[0],20000);};
  col.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){
    dateHandler.removeCallbacks(dateTick[0]);dateTick[0].run();}
   public void onViewDetachedFromWindow(View v){
    dateHandler.removeCallbacks(dateTick[0]);}});
  info.addView(Ui.text(c,t,"Objetivo: "+st.s("goal","Estudar desenho todos os dias"),16,false));
  // Inicial limpa, sem tiles de funcoes: as opcoes do app vivem no
  // botao + (nova tela de Funcoes). "Inicio" volta para ca assim.
  col.addView(info);
  // Imagem inferior de inicio (1.42): ocupa o espaco vazio abaixo
  // de data/objetivo, conectada a capa/ondas/fundo por blur +
  // gradiente transparente. Sem imagem escolhida, nada muda.
  String lower=lowerPath;
  if(hasLower){
   LowerHomeImageView lowerView=new LowerHomeImageView(c);
   lowerView.setGradientConfig(LowerGradientConfig.fromStore(st)); // 1.51: gradiente regulado
   // Ambientacao padrao (1.45): a vista sobe e se sobrepoe ao fim
   // da area de data/objetivo com alfa 0 no topo, como a capa se
   // dissolve nas ondas/fundo — sem linha onde a imagem comeca.
   // 1.53: metade da tela, subindo sobre data/objetivo so com o
   // topo dissolvendo; base e laterais encaixadas nas bordas.
   int lowerH=Math.max(860,Math.min(1320,Math.round(screenH*0.50f)));
   LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,lowerH);
   llp.setMargins(0,-220,0,0);
   col.addView(lowerView,llp);
   // 1.55: a inferior DESCE ate cobrir o rodape da tela. As
   // fracoes fixas (capa 0,54 + inferior 0,50 - sobreposicao)
   // somavam menos que a altura real da janela no POCO e sobrava
   // uma faixa do fundo embaixo da foto (print da 1.53). Agora,
   // medido o layout real, a vista cresce exatamente a folga que
   // falta p/ a base dela coincidir com a base da tela — laterais
   // e gradiente intactos (a mascara/matriz ancorada na base se
   // recalculam no novo tamanho). Conteudo mais alto que a tela
   // Conteudo mais alto que a tela nao encolhe: folga <= 0 nao mexe.
   col.addOnLayoutChangeListener((v,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
    int gap=col.getHeight()-lowerView.getBottom();
    if(gap>0){llp.height+=gap;lowerView.setLayoutParams(llp);}});
   loadHiAsync(lowerView,lower,ImageLoader.DISPLAY_MAX,
    (bmp,cached)->lowerView.post(()->{
     lowerView.setImageBitmap(bmp);
     if(!cached)Motion.fadeIn(lowerView);}));
   ImageActions.attach(h,lowerView,lower,"homeLower");
   // 1.59: tocar na imagem inferior NAO abre as configuracoes
   // dela (pedido dele) — a imagem e so ambientacao da inicial.
   // O acesso as configuracoes fica onde foi criado: botao + >
   // Temas > Imagem inferior de inicio (tile e opcao do + de
   // Temas). Segurar continua o menu geral da imagem, como em
   // qualquer imagem do app.
   lowerView.setClickable(false);
  }
  return Ui.scroll(c,col);
 }
 static String dateText(){
  return new SimpleDateFormat("EEEE, d 'de' MMMM • HH:mm",
   new Locale("pt","BR")).format(new Date());}
 static String version(Context c){try{return c.getPackageManager()
  .getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception e){return "";}}
}
