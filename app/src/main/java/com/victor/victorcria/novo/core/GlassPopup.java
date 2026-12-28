package com.victor.victorcria.novo.core;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.graphics.PixelFormat;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.*;
import android.widget.*;
/** Janela popup unica do VICTOR CRIA: vidro fosco com desfoque
 *  REAL do fundo atras dela, SO dentro da janela; atras/fora a
 *  tela fica NITIDA, sem veu (dimAmount 0, sem FLAG_DIM_BEHIND,
 *  sem FLAG_BLUR_BEHIND que borraria a tela inteira). 1.85: o
 *  caminho principal e o blur do sistema (GlassPopup31,
 *  setBackgroundBlurRadius no Android 12+ com janela translucida
 *  e flutuante): formas/cores dentro = as de fora borradas, com
 *  continuidade nas bordas, ao vivo. Ate a 1.84 era simulado
 *  (captura reduzida+box blur opaca por cima, manchas que nao
 *  batiam com o fundo — relato dele). Captura so como RESERVA
 *  alinhada onde o sistema nao borra entre janelas
 *  (PopupBackdrop.applyFallback). Regulador 0-100% (padrao 70%)
 *  manda no raio: 0% fundo real nitido atras do veu leve, 70%
 *  raio 140px, 100% maximo 200px; sombra desfocada 50% mantida.
 *  Formato da referencia dele (1.80): retangulo grande
 *  centralizado, cantos bem arredondados, 88% da largura e ate
 *  64% da altura da tela do POCO quando ha funcoes extras demais
 *  — a grade 3 colunas rola dentro da janela ate a ultima
 *  funcao, sem a janela crescer nem empurrar a tela. Poucas
 *  opcoes/campo/mensagem/progresso abracam o conteudo (nunca
 *  janela gigante vazia). TODA janela do app passa por aqui via
 *  Motion.showDialog/showProgress — atuais e futuras. REGRA
 *  PERMANENTE (1.81, ordem dele): atualizacao de
 *  janela e TOTAL ou nao e - toda janela de toda pagina pelo
 *  unico, sem excecao; a trava reprova janela fora e captura
 *  falsa como caminho principal. Dentro dela NAO ha tiles
 *  (1.66, pedido dele): botoes, opcoes e campos sao so texto,
 *  com sombra difusa de 50% abaixo p/ leitura. 1.86: TODAS
 *  as camadas recortadas pelo mesmo canto 36dp - blur real
 *  (outline arredondado do fundo da janela, PopupBackdrop),
 *  veu, reserva, sombra (outline do decor) e conteudo/
 *  rolagem (clipToOutline do decor); camada quadrada fora
 *  do outline reprova na trava (esporas nos cantos). */
public final class GlassPopup{
 public static final int POPUP_GRID_COLS=3;
 public static final int POPUP_GRID_ROWS=3; // minimo visivel sem rolar
 public static final int POPUP_BLUR_RADIUS=140; // raio no padrao 70%
 public static final int POPUP_SHADOW_ALPHA=0x80; // sombra desfocada 50% (1.75)
 // 1.80 (referencia dele): proporcao da tela do POCO — 88% da
 // largura com respiro dos dois lados, cantos generosos e, com
 // funcoes extras que nao cabem, altura-alvo de 64% da tela com
 // rolagem interna da grade. Conteudo pequeno abraca o que tem
 // (1.60, nunca quadrado vazio); teto geral de 72% p/ formulario/
 // mensagem longa rolarem dentro sem passar da tela.
 public static final int POPUP_WIDTH_PCT=88;
 public static final int POPUP_RADIUS_DP=36;
 public static final int POPUP_OPTIONS_HEIGHT_PCT=64;
 public static final int POPUP_OPTIONS_MAX_DP=640;
 public static final int POPUP_FORM_MAX_DP=560;
 public static final int POPUP_MAX_HEIGHT_PCT=72;
 private GlassPopup(){}
 public static void apply(Dialog d,Theme t){
  if(d==null||d.getWindow()==null)return;
  Context c=d.getContext();
  DisplayMetrics dm=c.getResources().getDisplayMetrics();
  float dens=dm.density;
  boolean hasOptions=findList(d.getWindow().getDecorView())!=null;
  int side=Math.min(dm.widthPixels*POPUP_WIDTH_PCT/100,
   Math.round((hasOptions?POPUP_OPTIONS_MAX_DP:POPUP_FORM_MAX_DP)*dens));
  side=Math.max(Math.round(280*dens),side);
  Window w=d.getWindow();
  WindowManager.LayoutParams a=w.getAttributes();
  a.gravity=Gravity.CENTER;a.dimAmount=0f;
  // Teclado aberto encolhe a janela em vez de empurrar/cortar.
  a.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
  a.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
  // 1.85: janela TRANSLUCIDA (tema Theme.VictorCria.Dialog tambem
  // declara windowIsTranslucent/windowIsFloating) — sem isso o
  // blur real do sistema nao aparece e sobrava so a simulacao.
  a.format=PixelFormat.TRANSLUCENT;
  // Fundo da JANELA = veu leve arredondado: o sistema borra o
  // fundo real atras dele, recortado nos mesmos cantos 36dp.
  // Nada opaco por cima escondendo o desfoque.
  w.setBackgroundDrawable(PopupBackdrop.veil(t,
   Math.round(POPUP_RADIUS_DP*dens)));
  View decor=w.getDecorView();
  decor.setBackgroundColor(Color.TRANSPARENT);
  decor.setClipToOutline(true);decor.setElevation(24f*dens);
  // 1.75: sombra desfocada com 50% de opacidade atras da janela.
  if(Build.VERSION.SDK_INT>=28){
   decor.setOutlineAmbientShadowColor(POPUP_SHADOW_ALPHA<<24);
   decor.setOutlineSpotShadowColor(POPUP_SHADOW_ALPHA<<24);}
  final float radiusPx=POPUP_RADIUS_DP*dens;
  decor.setOutlineProvider(new ViewOutlineProvider(){
   public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),radiusPx);}});
  decor.invalidateOutline(); // sombra/recorte no canto novo
  if(decor instanceof ViewGroup)
   ((ViewGroup)decor).setClipChildren(true);
  // A lista de opcoes so existe depois do show (o AlertDialog monta o
  // conteudo ao mostrar). Antes a tag era marcada ja na passada
  // pre-show, a transformacao nao achava lista nenhuma e a passada
  // pos-show desistia pela tag: a grade 3x3 nunca aparecia. Agora a
  // tag so entra quando a grade foi montada de verdade.
  boolean grid=Boolean.TRUE.equals(decor.getTag(0x64767731));
  if(d.isShowing()&&!grid){
   grid=transformList(d,decor,t,side,dm.heightPixels);
   if(grid)decor.setTag(0x64767731,Boolean.TRUE);
  }else if(!d.isShowing()){
   // garante a passada pos-show mesmo se quem chamou so aplicou antes
   decor.post(()->{if(d.isShowing())apply(d,t);});
  }
  // Altura SEMPRE do conteudo: grade com poucas opcoes nao vira
  // quadrado vazio, campo/mensagem abracam o que tem. O teto de
  // altura entra no pos-layout (refit), p/ nunca passar da tela.
  a.width=side;
  a.height=WindowManager.LayoutParams.WRAP_CONTENT;
  w.setAttributes(a);
  // 1.85: blur REAL do sistema no raio do regulador (0%=0 nitido
  // atras do veu, 70%=140px, 100%=200px), ligado ANTES do show
  // p/ ja nascer borrado. Sem blur do sistema neste aparelho/
  // momento, a reserva alinhada entra no pos-layout (refit).
  int blur=Theme.clampPopupBlur(t.popupBlur);
  int blurRadiusPx=Math.round(POPUP_BLUR_RADIUS*blur/70f);
  boolean systemBlur=Build.VERSION.SDK_INT>=31
   &&GlassPopup31.apply(w,blurRadiusPx);
  final int fside=side;
  if(!Boolean.TRUE.equals(decor.getTag(0x64767734))){
   decor.setTag(0x64767734,Boolean.TRUE);
   // Teclado/redimensionar muda o tamanho: refit recaptura a
   // reserva no lugar novo (no blur real o sistema acompanha).
   decor.addOnLayoutChangeListener((v,l,tp,r,b,ol,ot,or,ob)->{
    if(d.isShowing()&&(r-l!=or-ol||b-tp!=ob-ot))
     v.post(()->refit(d,t,fside));});
  }
  if(d.isShowing())decor.post(()->{wrapCustomIfNeeded(d,dm);refit(d,t,fside);});
  style(decor,t);
  decor.setBackgroundColor(Color.TRANSPARENT);
  paintBackdrop(d,t,systemBlur,blur,dens);
  if(d instanceof AlertDialog){
   AlertDialog ad=(AlertDialog)d;
   for(int which:new int[]{DialogInterface.BUTTON_POSITIVE,
     DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL}){
    Button b=ad.getButton(which);
    if(b!=null)styleActionButton(b,t,
     which==DialogInterface.BUTTON_POSITIVE,dm.density);
   }
  }
 }
 /** Pos-layout: teto de altura da tela e fundo desfocado no
  *  tamanho real medido (sem vazio, sem corte). Idempotente. */
 static void refit(Dialog d,Theme t,int side){
  try{
   if(d==null||!d.isShowing()||d.getWindow()==null)return;
   View decor=d.getWindow().getDecorView();
   DisplayMetrics dm=decor.getResources().getDisplayMetrics();
   int cap=dm.heightPixels*POPUP_MAX_HEIGHT_PCT/100;
   WindowManager.LayoutParams a=d.getWindow().getAttributes();
   if(decor.getHeight()>cap&&a.height!=cap){
    a.height=cap;d.getWindow().setAttributes(a);
    decor.post(()->refit(d,t,side));return;}
   if(decor.getHeight()>1){
    int blur=Theme.clampPopupBlur(t.popupBlur);
    boolean systemBlur=Build.VERSION.SDK_INT>=31
     &&GlassPopup31.enabled(d.getWindow());
    paintBackdrop(d,t,systemBlur,blur,
     decor.getResources().getDisplayMetrics().density);
   }
  }catch(Exception ignored){}}
 /** Pinta o fundo da janela conforme o caminho: blur real do
  *  sistema (veu leve por cima) ou, so sem ele e com regulador
  *  > 0, a reserva alinhada; sem captura possivel, vidro quase
  *  opaco do tema. Regulador 0% e sempre veu sobre o fundo real
  *  nitido — nunca captura, nunca fundo falso. */
 static void paintBackdrop(Dialog d,Theme t,boolean systemBlur,
   int blur,float dens){
  View decor=d.getWindow().getDecorView();
  if(systemBlur||blur<=0){
   // Blur real (ou 0% nitido): veu leve sobre o fundo de verdade.
   // Se a reserva estava pintada e o sistema voltou a borrar,
   // o veu retoma e a captura sai da frente.
   decor.setTag(0x64767735,Boolean.FALSE);
   decor.setTag(0x64767732,null);
   d.getWindow().setBackgroundDrawable(PopupBackdrop.veil(t,
    Math.round(POPUP_RADIUS_DP*dens)));
   return;
  }
  if(!d.isShowing()||decor.getHeight()<=1){
   // Pre-show/sem layout ainda: veu pronto p/ nascer certo no
   // primeiro quadro; a reserva espera a posicao real da janela.
   if(!Boolean.TRUE.equals(decor.getTag(0x64767735)))
    d.getWindow().setBackgroundDrawable(PopupBackdrop.veil(t,
     Math.round(POPUP_RADIUS_DP*dens)));
   return;
  }
  if(PopupBackdrop.applyFallback(d,t)){
   d.getWindow().getDecorView().setTag(0x64767735,Boolean.TRUE);
  }else{
   d.getWindow().setBackgroundDrawable(
    glass(t,Math.round(POPUP_RADIUS_DP*dens)));
  }
 }
 /** Conteudo personalizado longo (formulario com muitos campos/
  *  botoes) ganha rolagem DENTRO da janela quando passa do teto,
  *  em vez de cortar: envolve uma unica vez em ScrollView, sem
  *  mexer em campo solto, lista/grade (ja rolam) nem no que cabe.
  *  Titulo e botoes de acao do dialogo ficam fora da rolagem. */
 static void wrapCustomIfNeeded(Dialog d,DisplayMetrics dm){
  try{
   if(d==null||!d.isShowing()||d.getWindow()==null)return;
   View decor=d.getWindow().getDecorView();
   if(Boolean.TRUE.equals(decor.getTag(0x64767733)))return;
   View custom=decor.findViewById(android.R.id.custom);
   if(!(custom instanceof ViewGroup))return;
   ViewGroup frame=(ViewGroup)custom;
   if(frame.getChildCount()!=1)return;
   View child=frame.getChildAt(0);
   if(child instanceof ScrollView||child instanceof AbsListView
    ||child instanceof EditText)return;
   int cap=dm.heightPixels*POPUP_MAX_HEIGHT_PCT/100;
   int avail=cap-Math.round(170*dm.density);
   if(avail<Math.round(240*dm.density))return;
   child.measure(View.MeasureSpec.makeMeasureSpec(
    Math.max(1,frame.getWidth()),View.MeasureSpec.AT_MOST),
    View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
   if(child.getMeasuredHeight()<=avail)return;
   frame.removeView(child);
   ScrollView sv=new ScrollView(child.getContext());
   sv.setFillViewport(true);
   sv.setVerticalScrollBarEnabled(true);
   sv.setScrollbarFadingEnabled(true);
   sv.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
   sv.addView(child,new ViewGroup.LayoutParams(
    ViewGroup.LayoutParams.MATCH_PARENT,
    ViewGroup.LayoutParams.WRAP_CONTENT));
   frame.addView(sv,new ViewGroup.LayoutParams(
    ViewGroup.LayoutParams.MATCH_PARENT,avail));
   decor.setTag(0x64767733,Boolean.TRUE);
  }catch(Exception ignored){}}
 /** Botoes de acao da janela (1.70): sem tile/pilula — principal
  *  em cor dos botoes + negrito + sombra difusa 50%, secundarios
  *  discretos, altura de toque confortavel e respiro. */
 static void styleActionButton(Button b,Theme t,boolean primary,float dens){
  // Sem tile: so o texto sobre o vidro fosco, sombra difusa 50%.
  b.setAllCaps(false);
  b.setMinHeight(Math.round(48*dens));
  b.setPadding(Math.round(20*dens),Math.round(10*dens),
   Math.round(20*dens),Math.round(10*dens));
  b.setBackgroundColor(Color.TRANSPARENT);
  // Principal na cor dos botoes + negrito, sem tile (1.70).
  b.setTextColor(primary?t.buttonColor(0):t.sub());
  b.setTypeface(t.typeface(primary));
  if(primary)b.setShadowLayer(14f,0f,4f,ButtonColors.withAlpha(
   t.buttonColor(0),Ui.TEXT_SHADOW_ALPHA));
  else Ui.readableShadow(b,t);
  ViewGroup.LayoutParams lp=b.getLayoutParams();
  if(lp instanceof ViewGroup.MarginLayoutParams){
   ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)lp;
   int mg=Math.round(6*dens);
   m.setMargins(mg,mg,mg,mg);b.setLayoutParams(m);}}
 static GradientDrawable glass(Theme t,int radius){
  // Reserva sem captura: quase opaco na cor do tema, para o texto
  // nunca ficar sobre fundo nitido. Sem borda/contorno.
  // GradientDrawable declara getOutline com o corner radius:
  // blur/sombra arredondados igual ao veu/reserva (1.86).
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   new int[]{t.dark?0xF21D0A38:0xF7FFFFFF,t.dark?0xED0D0218:0xF2EFE6FF}); // 1.83 identidade
  g.setCornerRadius(radius);return g;
 }
 /** Opcoes do dialogo viram grade 3x3 (3 colunas, 3 linhas visiveis,
  *  rolando para as proximas), mantendo o clique original. */
 static boolean transformList(Dialog d,View root,Theme t,int side,int screenH){
  ListView list=findList(root);
  if(list==null||list.getParent()==null||list.getAdapter()==null
   ||list.getAdapter().getCount()==0)return false;
  ListAdapter adapter=list.getAdapter();
  final AdapterView.OnItemClickListener listener=list.getOnItemClickListener();
  final String[] items=new String[adapter.getCount()];
  for(int i=0;i<items.length;i++){
   Object o=adapter.getItem(i);items[i]=o==null?"":o.toString();}
  Context c=root.getContext();
  final int cellH=Math.max(104,Math.min(150,side/6)),spacing=14,pad=20;
  GridView grid=new GridView(c);
  grid.setNumColumns(POPUP_GRID_COLS);
  grid.setHorizontalSpacing(spacing);grid.setVerticalSpacing(spacing);
  grid.setPadding(pad,pad,pad,pad);grid.setClipToPadding(false);
  grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
  // 1.80: rolagem interna das funcoes extras — suave, com barra
  // discreta, sem prender o toque nos botoes da grade.
  grid.setVerticalScrollBarEnabled(true);
  grid.setScrollbarFadingEnabled(true);
  grid.setSmoothScrollbarEnabled(true);
  grid.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return items.length;}
   public Object getItem(int i){return items[i];}
   public long getItemId(int i){return i;}
   public View getView(int i,View convert,ViewGroup parent){
    TextView tv;
    if(convert instanceof TextView)tv=(TextView)convert;
    else{tv=new TextView(c);tv.setTag("glassPopupCell");
     tv.setGravity(Gravity.CENTER);tv.setPadding(14,10,14,10);
     tv.setMaxLines(3);tv.setEllipsize(TextUtils.TruncateAt.END);
     tv.setTextSize(t.scaledText(15));tv.setTextColor(t.text());
     tv.setTypeface(t.typeface(true));
     tv.setBackgroundColor(Color.TRANSPARENT); // sem tile, so texto
     Ui.readableShadow(tv,t);}
    tv.setMinHeight(cellH);tv.setText(items[i]);return tv;
   }});
  grid.setOnItemClickListener((parent,view,pos,id)->{
   if(listener!=null)listener.onItemClick(parent,view,pos,id);
   if(d.isShowing())d.dismiss();
  });
  ViewGroup parent=(ViewGroup)list.getParent();
  int index=parent.indexOfChild(list);
  ViewGroup.LayoutParams lp=list.getLayoutParams();
  if(lp==null)lp=new ViewGroup.LayoutParams(
   ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
  int totalRows=Math.max(1,
   (items.length+POPUP_GRID_COLS-1)/POPUP_GRID_COLS);
  int contentH=totalRows*cellH+(totalRows-1)*spacing+pad*2;
  // Cabe tudo: abraca o conteudo. Nao cabe: grade ocupa a
  // proporcao da referencia (janela ~64% da tela, descontando
  // titulo/botoes) e o resto alcanca rolando dentro dela.
  int gridCap=Math.max(POPUP_GRID_ROWS*cellH+pad*2,
   screenH*POPUP_OPTIONS_HEIGHT_PCT/100-Math.round(170*root.getResources().getDisplayMetrics().density));
  lp.width=ViewGroup.LayoutParams.MATCH_PARENT;
  lp.height=Math.min(contentH,gridCap); // rolagem interna se passar
  parent.removeView(list);
  parent.addView(grid,index,lp);
  return true;
 }
 static ListView findList(View v){
  if(v instanceof ListView&&!(v instanceof GridView))return (ListView)v;
  if(v instanceof ViewGroup){
   ViewGroup g=(ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++){
    ListView found=findList(g.getChildAt(i));
    if(found!=null)return found;
   }
  }
  return null;
 }
 /** Conteudo transparente sobre o vidro; textos na cor do modo,
  *  legiveis sobre o fundo desfocado. */
 static void style(View v,Theme t){
  if("glassPopupCell".equals(v.getTag())){
   v.setBackgroundColor(Color.TRANSPARENT);
   if(v instanceof TextView)Ui.readableShadow((TextView)v,t);
   return;}
  if(v instanceof EditText){
   EditText e=(EditText)v;e.setTextColor(t.text());
   e.setHintTextColor(t.sub());
   e.setBackgroundColor(Color.TRANSPARENT); // campo sem tile
   Ui.readableShadow(e,t);
   e.setMinHeight(132);e.setPadding(28,20,28,20);return;
  }
  if(v instanceof ProgressBar){
   ((ProgressBar)v).setProgressTintList(
    android.content.res.ColorStateList.valueOf(t.buttonColor(0)));
   v.setBackgroundColor(Color.TRANSPARENT);
   return;
  }
  if(v instanceof Button){
   Button b=(Button)v;
   b.setTag(Ui.PILL_POPUP_TAG,Boolean.TRUE);
   boolean selected=!Boolean.FALSE.equals(
    b.getTag(Ui.PILL_SELECTED_TAG));
   // Reaplica pela fonte unica: texto sem tile, selecionado em cor.
   Ui.restylePill(b,t,0,selected);
   return;
  }
  if(v instanceof TextView){
   TextView tv=(TextView)v;
   tv.setTextColor(tv.getId()==android.R.id.message?t.sub():t.text());
   tv.setBackgroundColor(Color.TRANSPARENT);
   Ui.readableShadow(tv,t);
   if(tv.getId()==android.R.id.title){
    tv.setTypeface(t.typeface(true));tv.setTextSize(t.scaledText(19));}
   else if(tv.getId()==android.R.id.message){
    tv.setTextSize(t.scaledText(15));tv.setLineSpacing(0,1.15f);}
   return;
  }
  if(v instanceof ViewGroup){
   v.setBackgroundColor(Color.TRANSPARENT);
   ViewGroup g=(ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++)style(g.getChildAt(i),t);
  }
 }
}
