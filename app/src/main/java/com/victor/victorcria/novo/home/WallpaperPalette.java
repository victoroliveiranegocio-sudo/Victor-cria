package com.victor.victorcria.novo.home;
import android.graphics.*;
import com.victor.victorcria.novo.core.Theme;
import java.util.*;

/**
 * Cores das ondas tiradas do papel de fundo (foto de fundo do app).
 * Escolhe tres cores dominantes e distintas da imagem, com peso para
 * cores presentes e saturadas, em vez de uma media unica que apaga a
 * identidade da foto. Sem foto de fundo, quem chama passa a capa; sem
 * imagem nenhuma, caem os acentos do tema.
 */
public class WallpaperPalette{
 static final int WAVE_COLOR_COUNT=3;
 static final double MIN_WAVE_DISTANCE=56;

 public static int[] waveColors(Bitmap bmp,Theme t){
  int[] fallback={t.accent,t.accent2,t.bg()};
  if(bmp==null||bmp.getWidth()==0||bmp.getHeight()==0)return fallback;

  // Amostra espacada: rapido mesmo com foto grande, sem decode extra.
  int step=Math.max(1,Math.min(bmp.getWidth(),bmp.getHeight())/96);
  Map<Integer,long[]> buckets=new HashMap<>();
  for(int y=0;y<bmp.getHeight();y+=step){
   for(int x=0;x<bmp.getWidth();x+=step){
    int p=bmp.getPixel(x,y);
    if(Color.alpha(p)<128)continue;
    int key=((Color.red(p)>>4)<<8)|((Color.green(p)>>4)<<4)|(Color.blue(p)>>4);
    long[] a=buckets.get(key);
    if(a==null){a=new long[4];buckets.put(key,a);}
    a[0]++;a[1]+=Color.red(p);a[2]+=Color.green(p);a[3]+=Color.blue(p);
   }
  }
  if(buckets.isEmpty())return fallback;

  List<Integer> candidates=new ArrayList<>();
  List<Double> scores=new ArrayList<>();
  for(long[] a:buckets.values()){
   int col=Color.rgb((int)(a[1]/a[0]),(int)(a[2]/a[0]),(int)(a[3]/a[0]));
   float[] hsv=new float[3];Color.colorToHSV(col,hsv);
   // Frequencia manda, mas cor viva e legivel ganha peso: evita que
   // preto/branco/cinza de fundo dominem as tres ondas.
   double light=1-Math.abs(hsv[2]-0.58)*1.15;
   double score=Math.sqrt(a[0])*(0.30+hsv[1])*(0.45+Math.max(0,light));
   candidates.add(col);scores.add(score);
  }
  List<Integer> order=new ArrayList<>();
  for(int i=0;i<candidates.size();i++)order.add(i);
  Collections.sort(order,(a,b)->Double.compare(scores.get(b),scores.get(a)));

  List<Integer> picked=new ArrayList<>();
  for(int i:order){
   if(picked.size()>=WAVE_COLOR_COUNT)break;
   int col=vivid(candidates.get(i),t.dark);
   boolean far=true;
   for(int o:picked)if(distance(col,o)<MIN_WAVE_DISTANCE){far=false;break;}
   if(far)picked.add(col);
  }
  // Foto quase monocromatica: completa com variacoes analogas da cor
  // principal da propria foto, nunca com cor estranha ao papel.
  if(!picked.isEmpty()){
   float[] hsv=new float[3];Color.colorToHSV(picked.get(0),hsv);
   float[] shifts={38f,-38f};
   for(float shift:shifts){
    if(picked.size()>=WAVE_COLOR_COUNT)break;
    int col=Color.HSVToColor(new float[]{(hsv[0]+shift+360)%360,
      Math.max(0.45f,Math.min(0.90f,hsv[1])),
      Math.max(0.42f,Math.min(0.92f,hsv[2]))});
    if(!picked.contains(col))picked.add(col);
   }
  }
  int[] out=new int[WAVE_COLOR_COUNT];
  for(int i=0;i<WAVE_COLOR_COUNT;i++)
   out[i]=i<picked.size()?blend(picked.get(i),t.bg(),0.12f):fallback[i];
  return out;
 }

 /** Mantem a cor da foto, so garante presenca na onda translucida. */
 static int vivid(int col,boolean dark){
  float[] hsv=new float[3];Color.colorToHSV(col,hsv);
  hsv[1]=Math.max(0.42f,Math.min(0.92f,hsv[1]));
  hsv[2]=Math.max(dark?0.40f:0.48f,Math.min(0.94f,hsv[2]));
  return Color.HSVToColor(hsv);
 }
 static int blend(int col,int other,float amount){
  return Color.rgb(
   Math.round(Color.red(col)*(1-amount)+Color.red(other)*amount),
   Math.round(Color.green(col)*(1-amount)+Color.green(other)*amount),
   Math.round(Color.blue(col)*(1-amount)+Color.blue(other)*amount));
 }
 static double distance(int a,int b){
  int dr=Color.red(a)-Color.red(b),dg=Color.green(a)-Color.green(b),db=Color.blue(a)-Color.blue(b);
  return Math.sqrt(dr*dr+dg*dg+db*db);
 }
}
