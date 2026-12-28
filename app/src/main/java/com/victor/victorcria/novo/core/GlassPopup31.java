package com.victor.victorcria.novo.core;
import android.content.Context;
import android.view.Window;
import android.view.WindowManager;
/** So e carregado no Android 12+ (API 31): desfoque REAL do fundo
 *  atras da janela flutuante, feito pelo compositor do sistema
 *  (1.85). E o caminho principal de TODA janela do app.
 *
 *  setBackgroundBlurRadius borra SOMENTE dentro dos limites da
 *  janela (o vidro fosco): as formas/cores dentro sao exatamente
 *  as de fora, borradas, com continuidade nas bordas, ao vivo
 *  (teclado/rolagem/movimento acompanham). Atras/fora da janela a
 *  tela fica NITIDA. NAO usar FLAG_BLUR_BEHIND/blurBehindRadius:
 *  esse borra a tela INTEIRA atras da janela, fora incluido, o
 *  que o dono nao quer; aqui a flag e explicitamente limpa.
 *
 *  Para a regiao de blur aparecer, a janela precisa ser
 *  translucida e flutuante (tema Theme.VictorCria.Dialog em
 *  res/values/styles.xml + formato TRANSLUCENT no GlassPopup) e
 *  o fundo da janela e o veu arredondado do PopupBackdrop: os
 *  limites/cantos do blur imitam os do OUTLINE do fundo da
 *  janela - por isso ele declara getOutline arredondado
 *  (1.86; sem declarar, o padrao quadrado vazava blur claro
 *  nos 4 cantos, as esporas do print dele).
 *
 *  O aparelho pode nao suportar blur entre janelas (GPU/
 *  SurfaceFlinger) ou o sistema pode desliga-lo (economia de
 *  bateria, opcao do desenvolvedor, HyperOS): isCrossWindowBlur-
 *  Enabled diz o estado real. Sem ele, quem chama usa a reserva
 *  alinhada do PopupBackdrop (captura da regiao exata da janela),
 *  nunca um fundo falso. O POCO M6 Pro 4G (Android 13/14+) tem a
 *  API; se o HyperOS dele mantem o blur ligado, so o teste no
 *  aparelho confirma. */
class GlassPopup31{
 /** Liga o blur real com o raio do regulador e devolve se o
  *  sistema esta de fato borrando entre janelas agora. */
 static boolean apply(Window w,int radiusPx){
  try{
   WindowManager.LayoutParams a=w.getAttributes();
   if((a.flags&WindowManager.LayoutParams.FLAG_BLUR_BEHIND)!=0){
    a.flags&=~WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
    w.setAttributes(a);}
   w.setBackgroundBlurRadius(Math.max(0,radiusPx));
   return enabled(w);
  }catch(Exception e){return false;}
 }
 /** Estado real do blur entre janelas neste aparelho/momento. */
 static boolean enabled(Window w){
  try{
   WindowManager wm=(WindowManager)w.getContext()
    .getSystemService(Context.WINDOW_SERVICE);
   return wm!=null&&wm.isCrossWindowBlurEnabled();
  }catch(Exception e){return false;}
 }
}
