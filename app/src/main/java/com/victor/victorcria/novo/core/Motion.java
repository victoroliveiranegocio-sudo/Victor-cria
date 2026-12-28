package com.victor.victorcria.novo.core;
import android.animation.*;
import android.app.*;
import android.view.*;
import android.view.animation.*;import android.widget.*;/** Relógio único de fade do VICTOR CRIA: páginas, mídias, diálogos e PDF
 *  usam a mesma duração e a mesma curva, sincronizados. */
public final class Motion{
 public static final long FADE_MS=320;
 // Velocidades das animacoes (1.40): um relogio so, categorias do
 // VICTOR CRIA adaptadas. Valor = percentual (50=metade da velocidade,
 // duracao dobra; 200=dobro, duracao cai pela metade). Geral multiplica
 // todas. Gesto 1:1 e GIF (conteudo) nao escalam; inercia segue
 // Imagens e prancheta e as ondas seguem o Geral (1.67).
 public static final int CAT_PAGES=0,CAT_WINDOWS=1,CAT_MEDIA=2;
 public static final String[] SPEED_KEYS={"animGeral","animPages","animWindows","animMedia"};
 private static volatile int[] speeds={100,100,100,100};
 public static final int[] SPEED_OPTIONS={50,75,100,150,200};
 // Estilo de transicao (1.70): escolhido em Temas > Animacoes e
 // transicoes, no MESMO relogio unico e nas velocidades por
 // categoria ja existentes (Geral x Paginas/Janelas/Imagens).
 // Todos os estilos sao SEQUENCIAIS (sai na 1a metade, entra na
 // 2a): nunca duas telas visiveis ao mesmo tempo, sem fantasma
 // sobre o papel de parede transparente. O que muda e o gesto:
 // sequencial (padrao, fade+escala minima), deslize (desloca na
 // direcao da navegacao), zoom (profundidade) e desvanecer (so
 // alfa). Chave Store: animTransitionStyle (backup: incluir).
 public static final String TRANSITION_KEY="animTransitionStyle";
 public static final String TR_SEQUENCIAL="sequencial",
  TR_DESLIZE="deslize",TR_ZOOM="zoom",TR_DESVANECER="desvanecer";
 public static final String[] TRANSITION_STYLES=
  {TR_SEQUENCIAL,TR_DESLIZE,TR_ZOOM,TR_DESVANECER};
 public static final String[] TRANSITION_LABELS=
  {"Suave sequencial","Deslize sincronizado","Zoom suave","Desvanecer"};
 private static volatile String transitionStyle=TR_SEQUENCIAL;
 public static String validTransition(String v){
  for(String x:TRANSITION_STYLES)if(x.equals(v))return v;
  return TR_SEQUENCIAL;}
 public static String transitionStyle(){return transitionStyle;}
 public static int clampSpeed(int v){ // encaixa na opcao mais proxima
  int best=100,bd=Integer.MAX_VALUE;
  for(int o:SPEED_OPTIONS){int d=Math.abs(o-v);if(d<bd){bd=d;best=o;}}
  return best;}
 public static void configure(Store st){
  if(st==null)return;int[] n=new int[4];
  for(int i=0;i<4;i++)n[i]=clampSpeed(st.i(SPEED_KEYS[i],100));
  speeds=n;
  transitionStyle=validTransition(st.s(TRANSITION_KEY,TR_SEQUENCIAL));}
 public static int speed(int cat){int[] s=speeds;
  return cat<0||cat>2?s[0]:s[cat+1];}
 public static int generalSpeed(){return speeds[0];}
 /** Fator efetivo da categoria: Geral x categoria (1.67). */
 public static double factor(int cat){
  return Math.max(0.25,Math.min(4.0,(speeds[0]/100.0)*(speed(cat)/100.0)));}
 public static double generalFactor(){return speeds[0]/100.0;}
 /** Duracao real de uma animacao da categoria, ja com o Geral.
  *  1.67: SEM piso/teto absolutos distorcendo o valor selecionado
  *  (antes 60..1600ms cortava os extremos: inercia lenta e fade
  *  rapido nao obedeciam ao ajuste). So sanidade larga. */
 public static long duration(int cat,long baseMs){
  long d=Math.round(baseMs/factor(cat));
  return Math.max(16,Math.min(8000,d));}
 /** Recurso de animacao do sistema com a duracao EXATA do valor
  *  selecionado (janela/app externo nao aceitam duracao dinamica:
  *  ha um fade_in/fade_out por duracao possivel das combinacoes
  *  Geral x categoria, gerados em res/anim). */
 static String animPrefix(boolean in){
  String st=transitionStyle;
  if(TR_DESLIZE.equals(st))return in?"slide_in_":"slide_out_";
  if(TR_ZOOM.equals(st))return in?"zoom_in_":"zoom_out_";
  return in?"fade_in_":"fade_out_";} // sequencial/desvanecer: fade
 static int animRes(android.content.Context c,int cat,boolean in){
  long ms=fadeMs(cat);
  int id=c.getResources().getIdentifier(
   animPrefix(in)+ms,"anim",c.getPackageName());
  if(id==0)id=c.getResources().getIdentifier(
   (in?"fade_in_":"fade_out_")+ms,"anim",c.getPackageName());
  return id;}
 static int windowStyleRes(android.content.Context c){
  long ms=fadeMs(CAT_WINDOWS);
  String st=transitionStyle;
  String name=TR_DESLIZE.equals(st)?"WindowAnimSlide_"
   :TR_ZOOM.equals(st)?"WindowAnimZoom_":"WindowAnim_";
  int id=c.getResources().getIdentifier(name+ms,"style",c.getPackageName());
  if(id==0)id=c.getResources().getIdentifier(
   "WindowAnim_"+ms,"style",c.getPackageName());
  return id;}
 public static long fadeMs(int cat){return duration(cat,FADE_MS);}
 public static final Interpolator CURVE=new DecelerateInterpolator(1.6f);
 private Motion(){}
 public static void fadeIn(View v){
  if(v==null)return;
  v.animate().cancel();
  v.setAlpha(0f);
  String st=transitionStyle;
  android.view.ViewPropertyAnimator a=v.animate().alpha(1f)
   .setDuration(fadeMs(CAT_MEDIA)).setInterpolator(CURVE);
  if(TR_ZOOM.equals(st)){v.setScaleX(.985f);v.setScaleY(.985f);
   a.scaleX(1f).scaleY(1f);}
  else if(TR_DESLIZE.equals(st)){v.setTranslationX(28f);
   a.translationX(0f);}
  else{v.setScaleX(1f);v.setScaleY(1f);v.setTranslationX(0f);}
  a.start();
 }
 static void resetTransform(View v){
  v.setAlpha(1f);v.setScaleX(1f);v.setScaleY(1f);
  v.setTranslationX(0f);v.setTranslationY(0f);}
 // Geracao da transicao de pagina em curso: navegar de novo no meio
 // da animacao invalida a anterior ANTES de cancelar qualquer
 // animator, entao a acao de fim velha nunca remove nem apaga a
 // pagina nova (uma animacao nao sobrescreve a outra).
 private static int crossFadeGen=0;
 private static long crossFadeEndsAt=0;
 /** Quanto falta da transicao de pagina em curso (0 = parada):
  *  quem quer reconstruir a pagina espera o fade terminar, em vez
  *  de trocar a vista no meio da entrada. */
 public static long pageTransitionRemainingMs(){
  return Math.max(0,crossFadeEndsAt-System.currentTimeMillis());}
 /** Cancela a transicao de pagina em curso sem deixar alfa/escala
  *  presos: toda vista do palco volta ao estado limpo e a geracao
  *  avanca (o fim da animacao velha nao sobrescreve a nova). */
 public static void cancelPageTransition(ViewGroup parent){
  crossFadeGen++;crossFadeEndsAt=0;
  if(pageAnimator!=null){pageAnimator.cancel();pageAnimator=null;}
  pageNextView=null;
  if(parent==null)return;
  for(int i=0;i<parent.getChildCount();i++){
   View ch=parent.getChildAt(i);ch.animate().cancel();
   resetTransform(ch);}
 }
 private static ValueAnimator pageAnimator=null;
 private static View pageNextView=null;
 private static float smooth(float u){u=Math.max(0f,Math.min(1f,u));
  return u*u*(3f-2f*u);}
 /** Animacao PADRAO de entrada/saida de pagina, no app inteiro,
  *  num RELOGIO UNICO (um so animator manda nas duas vistas):
  *  primeira metade a pagina antiga sai, segunda metade a nova
  *  entra — NUNCA as duas visiveis ao mesmo tempo, em NENHUM
  *  estilo. As paginas tem fundo transparente sobre o papel de
  *  parede, entao qualquer sobreposicao mostra os dois textos
  *  fantasma um sobre o outro (video da 1.63). O estilo escolhido
  *  em Temas muda so o gesto dentro das duas metades:
  *  sequencial = fade + escala minima de profundidade;
  *  deslize = desloca na direcao da navegacao (ida p/ esquerda,
  *  volta p/ direita) com fade; zoom = sai encolhendo e entra
  *  assentando (volta inverte); desvanecer = so alfa.
  *  Duracao = Paginas x Geral, a velocidade da categoria manda.
  *  Navegar no meio assenta a anterior na hora (deterministico)
  *  e comeca a nova limpa; escudo transparente segura toques
  *  durante a transicao p/ nao cair na pagina que esta saindo. */
 public static void crossFade(ViewGroup parent,View next){
  crossFade(parent,next,true);}
 public static void crossFade(ViewGroup parent,View next,boolean forward){
  if(parent==null||next==null)return;
  final int gen=++crossFadeGen;
  if(pageAnimator!=null){ // assenta a transicao anterior
   pageAnimator.cancel();pageAnimator=null;
   for(int i=parent.getChildCount()-1;i>=0;i--){
    View ch=parent.getChildAt(i);
    if(ch!=pageNextView)parent.removeView(ch);
    ch.animate().cancel();resetTransform(ch);}}
  View old=null;
  for(int i=parent.getChildCount()-1;i>=0;i--){
   View ch=parent.getChildAt(i);
   if(ch!=next){
    if(old==null)old=ch;
    else{ch.animate().cancel();parent.removeView(ch);
     resetTransform(ch);}}}
  if(next.getParent()!=null&&next.getParent()!=parent)
   ((ViewGroup)next.getParent()).removeView(next);
  if(next.getParent()!=parent)parent.addView(next);
  else next.bringToFront();
  final long ms=fadeMs(CAT_PAGES);
  crossFadeEndsAt=System.currentTimeMillis()+ms;
  final View gone=old;
  pageNextView=next;
  final String style=transitionStyle;
  final float dir=forward?1f:-1f;
  final float slide=Math.max(48f,parent.getWidth()*0.07f);
  if(gone!=null){gone.animate().cancel();resetTransform(gone);}
  next.animate().cancel();next.setAlpha(0f);
  applyEnter(next,style,dir,slide,0f);
  final View shield=new View(parent.getContext());
  shield.setClickable(true);shield.setFocusable(false);
  parent.addView(shield,new ViewGroup.LayoutParams(-1,-1));
  ValueAnimator a=ValueAnimator.ofFloat(0f,1f);
  a.setDuration(ms);a.setInterpolator(new LinearInterpolator());
  a.addUpdateListener(an->{
   if(gen!=crossFadeGen)return;
   float t=(Float)an.getAnimatedValue();
   if(gone!=null&&t<0.5f){ // saida: so a antiga visivel
    applyExit(gone,style,dir,slide,smooth(t*2f));
    next.setAlpha(0f);
   }else{ // entrada: antiga fora, so a nova visivel
    if(gone!=null&&gone.getParent()==parent){
     parent.removeView(gone);resetTransform(gone);}
    applyEnter(next,style,dir,slide,
     smooth(gone==null?t:(t-0.5f)*2f));
   }});
  a.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator an){
    if(gen!=crossFadeGen)return;
    pageAnimator=null;pageNextView=null;crossFadeEndsAt=0;
    if(shield.getParent()==parent)parent.removeView(shield);
    if(gone!=null&&gone.getParent()==parent)parent.removeView(gone);
    if(gone!=null)resetTransform(gone);
    resetTransform(next);}});
  pageAnimator=a;a.start();
 }
 /** Saida da pagina antiga, e=0..1 (1a metade do relogio). */
 static void applyExit(View v,String style,float dir,float slide,float e){
  v.setAlpha(1f-e);
  if(TR_DESLIZE.equals(style)){
   v.setTranslationX(-dir*slide*e);
   v.setScaleX(1f);v.setScaleY(1f);}
  else if(TR_ZOOM.equals(style)){
   float sc=dir>0?1f-0.045f*e:1f+0.035f*e;
   v.setScaleX(sc);v.setScaleY(sc);v.setTranslationX(0f);}
  else if(TR_DESVANECER.equals(style)){
   v.setScaleX(1f);v.setScaleY(1f);v.setTranslationX(0f);}
  else{float sc=1f-0.008f*e;
   v.setScaleX(sc);v.setScaleY(sc);v.setTranslationX(0f);}}
 /** Entrada da pagina nova, e=0..1 (2a metade do relogio). */
 static void applyEnter(View v,String style,float dir,float slide,float e){
  v.setAlpha(e);
  if(TR_DESLIZE.equals(style)){
   v.setTranslationX(dir*slide*(1f-e));
   v.setScaleX(1f);v.setScaleY(1f);}
  else if(TR_ZOOM.equals(style)){
   float from=dir>0?0.955f:1.035f;
   float sc=from+(1f-from)*e;
   v.setScaleX(sc);v.setScaleY(sc);v.setTranslationX(0f);}
  else if(TR_DESVANECER.equals(style)){
   v.setScaleX(1f);v.setScaleY(1f);v.setTranslationX(0f);}
  else{float sc=1.012f-0.012f*e;
   v.setScaleX(sc);v.setScaleY(sc);v.setTranslationX(0f);}}
 /** Previa da transicao (Temas): mesmo relogio sequencial e mesmo
  *  estilo escolhido — sai na primeira metade, entra na segunda,
  *  na duracao de Paginas x Geral. */
 public static void previewPageTransition(View v){
  if(v==null)return;v.animate().cancel();
  final String style=transitionStyle;
  final float slide=Math.max(36f,v.getWidth()*0.07f);
  ValueAnimator a=ValueAnimator.ofFloat(0f,1f);
  a.setDuration(fadeMs(CAT_PAGES));
  a.setInterpolator(new LinearInterpolator());
  a.addUpdateListener(an->{float t=(Float)an.getAnimatedValue();
   if(t<0.5f)applyExit(v,style,1f,slide,smooth(t*2f));
   else applyEnter(v,style,1f,slide,smooth((t-0.5f)*2f));});
  a.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator an){resetTransform(v);}});
  a.start();}
 /** Fonte escolhida (embutida ou externa) em TODOS os textos do
  *  dialogo: titulo, mensagem, itens, botoes e campos. */
 public static void applyFont(View v,Theme t){
  if(v instanceof TextView){TextView tv=(TextView)v;
   boolean bold=tv.getTypeface()!=null&&tv.getTypeface().isBold();
   tv.setTypeface(t.typeface(bold));tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,tv.getTextSize()*Theme.clampScale(t.textScale)/100f);}
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)
   applyFont(((ViewGroup)v).getChildAt(i),t);}
 static void fontDialog(Dialog d){
  if(d.getWindow()==null)return;
  try{applyFont(d.getWindow().getDecorView(),
   new Theme(new Store(d.getContext())));}catch(Exception ignored){}}
 /** Toda janela popup do app nasce aqui: quadrada 3x3, vidro
  *  transparente desfocando atras (core/GlassPopup), fonte do app
  *  e fade sincronizado — sem piscar o dialogo padrao antes. */
 static Theme themeOf(Dialog d){
  try{return new Theme(new Store(d.getContext()));}
  catch(Exception e){return null;}
 }
 static void present(Dialog d){
  if(d==null)return;
  Theme t=themeOf(d);
  // Popup nunca derruba o app: se o vidro 3x3 falhar neste aparelho,
  // a janela abre simples em vez de fechar tudo (falhas continuas).
  try{if(t!=null)GlassPopup.apply(d,t);}catch(Exception ignored){}
  // 1.67: entrar E sair da janela na duracao do valor selecionado
  // (Janelas e popups x Geral), pela animacao de janela do sistema
  // com recurso da duracao exata — antes era Animation_Dialog fixa
  // do Android + fade do decor por cima (duplo e fora do ajuste),
  // e o fechar era seco. Definido ANTES do show p/ valer na entrada.
  if(d.getWindow()!=null){
   int style=windowStyleRes(d.getContext());
   if(style!=0)d.getWindow().setWindowAnimations(style);
   d.getWindow().getDecorView().setAlpha(1f);}
  if(!d.isShowing())d.show();
  try{if(t!=null)GlassPopup.apply(d,t);}catch(Exception ignored){} // pos-show
  fontDialog(d);
 }
 public static void showProgress(ProgressDialog d){present(d);}
 public static AlertDialog showDialog(AlertDialog.Builder b){
  if(b==null)return null;
  AlertDialog d=b.create();present(d);return d;
 }
 public static void showDialog(AlertDialog d){present(d);}
 /** Fade da janela ao sair para app externo (leitor PDF nativo) e voltar. */
 public static void activityFade(Activity a){
  if(a==null)return;
  // 1.67: sair p/ app externo (PDF/compartilhar) e voltar na
  // duracao de Paginas x Geral, nao no fade fixo do Android.
  int in=animRes(a,CAT_PAGES,true),out=animRes(a,CAT_PAGES,false);
  if(in!=0&&out!=0)a.overridePendingTransition(in,out);
  else a.overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);
 }
 public static ValueAnimator alphaAnimator(ValueAnimator.AnimatorUpdateListener l){
  return alphaAnimator(CAT_MEDIA,l);}
 public static ValueAnimator alphaAnimator(int cat,ValueAnimator.AnimatorUpdateListener l){
  ValueAnimator a=ValueAnimator.ofFloat(0f,1f);
  a.setDuration(fadeMs(cat));a.setInterpolator(CURVE);a.addUpdateListener(l);
  return a;
 }
}
