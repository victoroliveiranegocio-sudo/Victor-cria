package com.victor.victorcria.novo.profile;
import android.app.*;import android.content.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;
/** Aviso flutuante de pausa (1.65): so a janela com o lembrete.
 *  O pacote de mascote de pausas (emocoes instalaveis, tela e
 *  opcoes no +) foi removido a pedido dele; o tempo de estudo
 *  continua avisando por esta janela, com +5 min opcional. */
public final class PauseNotice{
 private PauseNotice(){}
 public static void show(Host h,Runnable onMore){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout box=Ui.col(c);box.setPadding(28,10,28,10);
  box.addView(Ui.sub(c,t,"Descanse os olhos, levante e tome uma água."));
  AlertDialog.Builder b=new AlertDialog.Builder(c)
   .setTitle("Pausa").setView(box)
   .setPositiveButton("Voltar ao desenho",null);
  if(onMore!=null)b.setNeutralButton("+5 min",(d,w)->onMore.run());
  Motion.showDialog(b);}
}
