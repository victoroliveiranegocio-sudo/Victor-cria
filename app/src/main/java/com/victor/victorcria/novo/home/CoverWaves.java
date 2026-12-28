package com.victor.victorcria.novo.home;
import android.content.Context;import android.graphics.*;import android.view.*;
import com.victor.victorcria.novo.core.ActionNet;import com.victor.victorcria.novo.core.Motion;import com.victor.victorcria.novo.core.Theme;
/**
 * Ondas de transicao da capa: gradiente com transparencia REAL (alfa 0 no
 * topo de cada onda ate o fundo opaco embaixo), atras da foto de perfil.
 * Animacao leve e perpetua por fase continua: a fase avanca pelo tempo de
 * cada quadro e volta modulo 2PI com velocidades inteiras por periodo,
 * entao o desenho no fim do ciclo e identico ao do comeco — sem reinicio,
 * sem salto e sem trava. Pausa fora da tela e retoma da mesma fase.
 */
public class CoverWaves extends View implements Choreographer.FrameCallback{
 static final long WAVE_PERIOD_MS=14000; // um ciclo completo, sem emenda
 private final Theme t;private int[] waveColors;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path path=new Path();private final Shader[] shaders=new Shader[3];
 private double phase;private long lastFrame;private boolean running;
 public CoverWaves(Context c,Theme t,int[] waveColors){super(c);this.t=t;
  this.waveColors=waveColors!=null&&waveColors.length>=3?waveColors.clone()
   :new int[]{t.accent,t.accent2,t.bg()};setWillNotDraw(false);
  // Blur REAL sobre as ondas (Android 12+): a borda de cada onda se
  // difunde na capa e no fundo, sem linha de gradiente marcada.
  if(android.os.Build.VERSION.SDK_INT>=31)WavesBlur31.apply(this);}
 /** Cores novas (papel de fundo decodificado fora da UI): troca
  *  os gradientes sem reconstruir a tela. */
 public void setWaveColors(int[] colors){
  if(colors==null||colors.length<3)return;
  waveColors=colors.clone();
  if(getWidth()>0&&getHeight()>0)onSizeChanged(getWidth(),getHeight(),0,0);
  invalidate();}
 protected void onSizeChanged(int w,int h,int ow,int oh){
  super.onSizeChanged(w,h,ow,oh);
  // Gradiente vertical por camada: alfa 0 -> cor -> alfa 0 de novo na
  // base. Nenhuma camada termina opaca: as ondas se misturam com a capa
  // esmaecendo e com o fundo desfocado por tras, sem corte seco.
  int[] cols=waveColors; // cores do papel de fundo, nao acentos fixos
  int[] alpha={95,120,145};
  for(int i=0;i<3;i++){
   int c=cols[i];
   // Sino suave com muitas paradas (derivada zero nas pontas): a cor
   // nasce e morre sem quina, somando ao blur real da vista inteira.
   int n=25;int[] gc=new int[n];float[] pos=new float[n];
   for(int j=0;j<n;j++){float x=j/(float)(n-1);pos[j]=x;
    double bell=Math.sin(Math.PI*Math.pow(x,0.82)); // pico deslocado p/ baixo
    gc[j]=Color.argb((int)Math.round(alpha[i]*bell*bell),
     Color.red(c),Color.green(c),Color.blue(c));}
   shaders[i]=new LinearGradient(0,0,0,h,gc,pos,Shader.TileMode.CLAMP);
  }
 }
 protected void onDraw(Canvas cv){
  int w=getWidth(),h=getHeight();if(w==0||h==0)return;
  for(int i=0;i<3;i++){
   float baseY=h*(0.544f+i*0.139f);
   float amp=h*(0.052f-i*0.008f);
   double speed=i+1;              // inteiro: ciclo fecha sem emenda
   double off=i*1.7;
   path.reset();path.moveTo(0,h);
   for(int x=0;x<=w;x+=24){
    double y=baseY
     +Math.sin(x/(w*0.92)*Math.PI*2+phase*speed+off)*amp
     +Math.sin(x/(w*0.43)*Math.PI*2-phase*(speed+1)+off*2)*amp*0.35;
    path.lineTo(x,(float)y);
   }
   path.lineTo(w,h);path.close();
   paint.setShader(shaders[i]);cv.drawPath(path,paint);
  }
  paint.setShader(null);
 }
 // --- relogio da animacao: fase continua, nunca reinicia do zero ---
 public void doFrame(long frameTimeNanos){
  if(!running)return;
  // Invisivel de verdade (coberta, fora da janela, tela apagada):
  // para o relogio em vez de desenhar escondida.
  if(!isShown()||getWindowVisibility()!=VISIBLE||!ActionNet.canAnimate()
   ||!getGlobalVisibleRect(new android.graphics.Rect())){
   stop();return;} // escondida/economia/termico: congela sem gastar
  if(lastFrame!=0&&(frameTimeNanos-lastFrame)<30000000L){
   Choreographer.getInstance().postFrameCallback(this);return;} // ~30fps
  if(lastFrame!=0){
   long deltaMs=Math.min(50,(frameTimeNanos-lastFrame)/1000000L);
   // 1.67: ondas no ritmo do Geral selecionado (0,5x metade,
   // 2x dobro), sem salto: so a velocidade da fase muda.
   phase+=deltaMs*Motion.generalFactor()*2*Math.PI/WAVE_PERIOD_MS;
   if(phase>=2*Math.PI)phase-=2*Math.PI; // mesmo desenho, sem salto
  }
  lastFrame=frameTimeNanos;
  invalidate();
  Choreographer.getInstance().postFrameCallback(this);
 }
 private void start(){
  if(running||getVisibility()!=VISIBLE||getWindowVisibility()!=VISIBLE
    ||!isShown()||!ActionNet.canAnimate())return;
  running=true;lastFrame=0; // retoma da fase guardada, sem pulo
  Choreographer.getInstance().postFrameCallback(this);
 }
 private void stop(){
  running=false;lastFrame=0;
  Choreographer.getInstance().removeFrameCallback(this);
 }
 protected void onAttachedToWindow(){super.onAttachedToWindow();start();}
 protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
 protected void onVisibilityChanged(View v,int vis){super.onVisibilityChanged(v,vis);if(vis==VISIBLE)start();else stop();}
 protected void onWindowVisibilityChanged(int vis){super.onWindowVisibilityChanged(vis);if(vis==VISIBLE)start();else stop();}
 public void onWindowFocusChanged(boolean hasFocus){
  super.onWindowFocusChanged(hasFocus);
  if(hasFocus)start();else stop();}
 public void onScreenStateChanged(int screenState){
  super.onScreenStateChanged(screenState);
  if(screenState==SCREEN_STATE_ON)start();else stop();}
}
