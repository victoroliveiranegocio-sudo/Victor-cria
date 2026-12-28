package com.victor.victorcria.novo.themes;
import android.app.*;import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;
/** Janelas flutuantes (1.75): intensidade do desfoque real dentro
 *  de cada janela flutuante do app inteiro (menus de opcoes,
 *  campos, mensagens e progresso — tudo que passa por
 *  Motion.showDialog/showProgress -> GlassPopup).
 *  1.85: desfoque REAL do sistema dentro da janela (fora nitido);
 *  captura alinhada so como reserva onde o sistema nao borra
 *  entre janelas. 0% = fundo real nitido atras do veu leve,
 *  70% padrao, 100% maximo; sombra desfocada 50% atras.
 *  Regulador em Temas > App inteiro, topico proprio. */
public class PopupBlurSettings{
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Janelas flutuantes",28,true));
  col.addView(Ui.sub(c,t,"Desfoque real do fundo atrás de cada janela flutuante do app, com sombra desfocada a 50% atrás dela. Vale para todas as janelas. Arraste da borda para voltar."));
  final int[] value={Theme.clampPopupBlur(st.i("popupBlur",70))};
  TextView label=Ui.text(c,t,"Intensidade do desfoque: "+value[0]+"%",17,true);
  col.addView(label);
  SeekBar sb=Ui.seek(c,t);sb.setMax(100);sb.setProgress(value[0]);
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    if(!u)return;value[0]=Theme.clampPopupBlur(p);
    label.setText("Intensidade do desfoque: "+value[0]+"%");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){
    st.putI("popupBlur",Theme.clampPopupBlur(s.getProgress()));}});
  col.addView(sb);
  col.addView(Ui.sub(c,t,"Esquerda: fundo real nítido atrás do véu • Direita: desfoque máximo (padrão 70%). Fora da janela tudo continua nítido."));
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Testar janela",v->{
   st.putI("popupBlur",value[0]);
   Motion.showDialog(new AlertDialog.Builder(c)
    .setTitle("Janela de teste")
    .setMessage("O fundo atrás desta janela está desfocado em "+value[0]+"%, com sombra desfocada a 50% atrás dela.")
    .setPositiveButton("Fechar",null));}));
  row.addView(Ui.pill(c,t,"Voltar ao padrão (70%)",v->{
   value[0]=70;sb.setProgress(70);
   label.setText("Intensidade do desfoque: 70%");
   st.putI("popupBlur",70);}));
  col.addView(row);
  h.setPlusOptions(PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
}
