package com.victor.victorcria.novo.core;
import android.app.*;
import android.os.*;
import android.view.*;
/** Tela toda (POCO M6 Pro 4G, 20:9 com furo de câmera): imersivo,
 *  conteúdo sob as barras e ao redor do recorte, barras voltam com
 *  gesto da borda e somem de novo sozinhas. */
public final class Fullscreen{
 private Fullscreen(){}
 public static void apply(Activity a){
  if(a==null)return;
  DeviceProfile.applyDisplay(a); // 120Hz adaptativo (POCO M6 Pro 4G)
  Window w=a.getWindow();
  w.setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
             WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
  w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
           |WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  if(Build.VERSION.SDK_INT>=28){
   WindowManager.LayoutParams lp=w.getAttributes();
   lp.layoutInDisplayCutoutMode=
    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
   w.setAttributes(lp);
  }
  View decor=w.getDecorView();
  if(Build.VERSION.SDK_INT>=30){
   w.setDecorFitsSystemWindows(false);
   WindowInsetsController ctl=decor.getWindowInsetsController();
   if(ctl!=null){
    ctl.hide(WindowInsets.Type.statusBars()|WindowInsets.Type.navigationBars());
    ctl.setSystemBarsBehavior(
     WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
   }
  }else{
   decor.setSystemUiVisibility(
    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    |View.SYSTEM_UI_FLAG_FULLSCREEN
    |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    |View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
    |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    |View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }
 }
}
