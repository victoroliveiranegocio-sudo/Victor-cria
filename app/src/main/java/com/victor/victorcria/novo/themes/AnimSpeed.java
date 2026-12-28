package com.victor.victorcria.novo.themes;
import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Animacoes e transicoes (1.40 velocidades + 1.70 estilos): um
 *  relogio so (core/Motion), categorias Geral / Paginas / Janelas
 *  e popups / Imagens e prancheta, opcoes 0,5x a 2x, padrao 1x.
 *  Estilo de transicao (suave sequencial padrao, deslize, zoom,
 *  desvanecer) no mesmo relogio e nas mesmas velocidades, ida e
 *  volta, janelas abrindo/fechando e previa ao vivo. Nunca duas
 *  telas visiveis ao mesmo tempo. So gesto 1:1 e GIF (conteudo)
 *  nao escalam: quem manda e o dedo e o arquivo. */
public class AnimSpeed{
 static final int[] OPTIONS={50,75,100,150,200};
 static final String[][] CATS={
  {"animGeral","Geral","Multiplica todas as outras categorias."},
  {"animPages","Páginas","Ir e voltar entre páginas e tela inicial."},
  {"animWindows","Janelas e popups","Abrir e fechar janelas de funções e avisos."},
  {"animMedia","Imagens e prancheta","Miniaturas, visualizador, enquadrar e inércia da prancheta."}};
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Animações e transições",28,true));
  col.addView(Ui.sub(c,t,"Calma e sincronizada em 1×, valendo para o app inteiro: páginas ida e volta, janelas abrindo e fechando, imagens, inércia e ondas. A velocidade da categoria continua mandando em qualquer estilo. Arraste da borda para voltar."));
  // Prévia ao vivo: um cartão que entra/sai no relógio das páginas.
  final TextView sample=Ui.text(c,t,"✦  Prévia da transição",20,true);
  sample.setPadding(28,36,28,36); // sem tile atras (1.70)
  sample.setGravity(Gravity.CENTER);
  col.addView(sample);
  // Estilo de transicao: tocar aplica na hora e mostra a previa
  // no relogio real (sem reconstruir e matar a previa).
  col.addView(Ui.text(c,t,"Transição entre telas e janelas",19,true));
  col.addView(Ui.sub(c,t,"Suave sequencial é o padrão. Deslize acompanha a direção (ida e volta invertem), zoom dá profundidade e desvanecer é só o alfa. Nunca duas telas juntas."));
  final TextView[] styleBtns=new TextView[Motion.TRANSITION_STYLES.length];
  for(int i=0;i<Motion.TRANSITION_STYLES.length;i++){
   final int at=i;final String key=Motion.TRANSITION_STYLES[i];
   boolean sel=key.equals(Motion.transitionStyle());
   TextView b=Ui.text(c,t,(sel?"✓ ":"")+Motion.TRANSITION_LABELS[i],
    17,sel);
   b.setPadding(26,20,26,20);
   if(sel){b.setTextColor(t.buttonColor(i));
    b.setScaleX(1.04f);b.setScaleY(1.04f);}
   b.setContentDescription("Transição "+Motion.TRANSITION_LABELS[i]);
   b.setOnClickListener(v->{
    st.putS(Motion.TRANSITION_KEY,key);Motion.configure(st);
    for(int j=0;j<styleBtns.length;j++){
     boolean on=j==at;
     styleBtns[j].setText((on?"✓ ":"")+Motion.TRANSITION_LABELS[j]);
     styleBtns[j].setTypeface(t.typeface(on));
     styleBtns[j].setTextColor(on?t.buttonColor(j):t.text());
     styleBtns[j].setScaleX(on?1.04f:1f);
     styleBtns[j].setScaleY(on?1.04f:1f);}
    h.toast("Transição: "+Motion.TRANSITION_LABELS[at]);
    Motion.previewPageTransition(sample);});
   styleBtns[i]=b;col.addView(b);}
  col.addView(Ui.text(c,t,"Velocidades",19,true));
  LinearLayout prow=Ui.row(c);
  prow.addView(Ui.pill(c,t,"Testar prévia",
   v->Motion.previewPageTransition(sample)));
  col.addView(prow);
  for(String[] cat:CATS){
   final String key=cat[0];
   int cur=Motion.clampSpeed(st.i(key,100));
   col.addView(Ui.text(c,t,cat[1],19,true));
   col.addView(Ui.sub(c,t,cat[2]));
   LinearLayout row=Ui.row(c);
   for(int opt:OPTIONS){
    final int value=opt;
    String label=(value==cur?"✓ ":"")+label(value);
    TextView b=Ui.text(c,t,label,17,value==cur);
    b.setPadding(26,20,26,20);b.setGravity(Gravity.CENTER);
    if(value==cur){b.setTextColor(t.buttonColor(0));
     b.setScaleX(1.05f);b.setScaleY(1.05f);} // sem tile (1.70)
    b.setContentDescription(cat[1]+" "+label(value));
    b.setOnClickListener(v->{
     st.putI(key,value);Motion.configure(st);
     h.toast(cat[1]+": "+label(value));h.rebuild();});
    row.addView(b,new LinearLayout.LayoutParams(0,
     ViewGroup.LayoutParams.WRAP_CONTENT,1));}
   col.addView(row);}
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Voltar ao padrão (1×)",v->{
   for(String k:Motion.SPEED_KEYS)st.putI(k,100);
   Motion.configure(st);h.toast("Animações no padrão");h.rebuild();}));
  col.addView(row);
  h.setPlusOptions(
   PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 static String label(int pct){
  return pct==50?"0,5×":pct==75?"0,75×":pct==100?"1×"
   :pct==150?"1,5×":"2×";}
}
