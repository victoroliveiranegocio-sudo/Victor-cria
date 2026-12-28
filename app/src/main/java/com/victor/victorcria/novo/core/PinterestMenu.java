package com.victor.victorcria.novo.core;
import android.content.Context;import android.view.*;import android.widget.*;
/** Layout Pinterest (1.35): menu como as configuracoes dele — lista
 *  de linhas com icone a esquerda, texto, chevron a direita, respiro
 *  generoso e secoes agrupadas. Sem cartao/borda/divisoria atras
 *  (extincao de bordas continua): quem separa e o espaco. Vale para
 *  o menu do +, Temas, Perfil, Backup e compartilhado; conteudo
 *  (pastas 3x3, imagens, cores) nao muda. Tamanhos de botoes, icones
 *  e textos e a fonte do usuario continuam mandando. */
public class PinterestMenu{
 public static final String STYLE="pinterest";
 public static boolean active(Theme t){return STYLE.equals(t.menuStyle);}
 public static LinearLayout row(Context ctx,Theme t,String glyph,String label,int idx,View.OnClickListener cb){
  LinearLayout l=new LinearLayout(ctx);
  l.setOrientation(LinearLayout.HORIZONTAL);
  l.setGravity(Gravity.CENTER_VERTICAL);
  int padV=t.scaled(20,t.buttonScale),padH=t.scaled(12,t.buttonScale);
  l.setPadding(padH,padV,padH,padV);
  l.setBackgroundColor(android.graphics.Color.TRANSPARENT); // sem tile/borda (1.70)
  l.setOnClickListener(cb);l.setContentDescription(label);
  l.setMinimumHeight(t.scaled(t.a11y?196:152,t.buttonScale));
  ImageView iv=new ImageView(ctx);iv.setImageDrawable(Icons.icon(glyph,idx,t));
  int icon=t.scaled(92,t.iconScale);
  LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(icon,icon);
  il.setMargins(0,0,t.scaled(28,t.buttonScale),0);l.addView(iv,il);
  TextView tv=Ui.text(ctx,t,label,17,false);
  tv.setGravity(Gravity.CENTER_VERTICAL);
  l.addView(tv,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
  TextView chev=Ui.sub(ctx,t,"›");chev.setTextSize(t.scaledText(26));
  chev.setGravity(Gravity.CENTER);l.addView(chev);
  return l;}
 /** Secao agrupada estilo configuracoes: titulo pequeno + itens.
  *  Nos outros estilos de menu, o titulo agrupa a grade escolhida. */
 public static void section(Context ctx,Theme t,LinearLayout parent,String title,java.util.List<View> items){
  if(items==null||items.isEmpty())return;
  TextView h=Ui.text(ctx,t,title,13,true);h.setAllCaps(true);
  h.setPadding(12,t.scaled(40,t.buttonScale),12,6);
  parent.addView(h);
  Ui.menuGrid(ctx,t,parent,items);}
}
