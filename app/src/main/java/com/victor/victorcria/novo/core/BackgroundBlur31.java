package com.victor.victorcria.novo.core;
import android.graphics.RenderEffect;import android.graphics.Shader;import android.widget.ImageView;
/** So e carregado no Android 12+ (API 31), onde RenderEffect existe. */
class BackgroundBlur31{
 static void apply(ImageView view,float radius){
  if(radius<0.5f)view.setRenderEffect(null);
  else view.setRenderEffect(RenderEffect.createBlurEffect(
   radius,radius,Shader.TileMode.CLAMP));
 }
}
