package com.victor.victorcria.novo.folders;
import android.graphics.RenderEffect;import android.graphics.Shader;import android.view.View;
/** So e carregado no Android 12+ (API 31), onde RenderEffect existe.
 *  Blur real na camada de encontro das miniaturas do mosaico: a
 *  borda de uma imagem se difunde na vizinha ate a fusao sumir. */
public class ThumbBlur31{
 static final float THUMB_BLUR_RADIUS=30f;
 public static void apply(View view){
  view.setRenderEffect(RenderEffect.createBlurEffect(
   THUMB_BLUR_RADIUS,THUMB_BLUR_RADIUS,Shader.TileMode.CLAMP));
 }
}
