package com.victor.victorcria.novo.home;
import android.graphics.RenderEffect;import android.graphics.Shader;import android.view.View;
/** So e carregado no Android 12+ (API 31), onde RenderEffect existe.
 *  Blur forte e fixo nas ondas da capa: difunde a borda de cada onda
 *  na foto de capa e no papel de fundo ate a transicao sumir. */
public class WavesBlur31{
 static final float WAVE_BLUR_RADIUS=58f;
 public static void apply(View view){apply(view,WAVE_BLUR_RADIUS);}
 /** Raio menor p/ a imagem inferior (1.52): o blur so suaviza a
  *  faixa de transicao, nao invade a imagem nem os cantos. */
 public static void apply(View view,float radius){
  view.setRenderEffect(RenderEffect.createBlurEffect(
   radius,radius,Shader.TileMode.CLAMP));
 }
}
