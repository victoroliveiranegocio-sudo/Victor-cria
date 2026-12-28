package com.victor.victorcria.novo.colors;
import android.content.*;import android.graphics.*;import android.net.*;
import java.io.*;import java.util.*;
/** Extrai a paleta dominante de uma imagem (galeria ou pasta do aparelho). */
public class PaletteExtractor{
 // 1.79: eram 8 espacos e cores distintas da imagem ficavam de
 // fora; virou 14 (+6). 1.87 ("pode fazer" 2026-12-27, print
 // dele com a grade de 14 cheia): mais 6 espacos, ate 20 cores
 // unicas, preenchidos SO por cores realmente detectadas nos
 // pixels: imagem com poucas cores distintas devolve poucas,
 // sem duplicar nem inventar tom quase igual so para encher a
 // grade. Criterio/ordem os mesmos (frequencia, distancia 42
 // na escolha principal e 24 no preenchimento): as primeiras
 // cores nao mudam, os espacos novos so continuam a coleta.
 public static final int MAX_COLORS=20;
 // Distancia minima RGB da escolha principal (a mesma de antes:
 // as primeiras cores e a ordem por frequencia nao mudam).
 static final int MIN_DISTANCE=42;
 // Preenchimento dos espacos que sobrarem: so entra cor ainda
 // claramente distinta das ja escolhidas (distancia >= 24).
 static final int FILL_DISTANCE=24;
 public static List<Integer> extract(Context c,Uri uri){
  // 256 (antes 192): detalhe pequeno e cor de destaque tem mais
  // chance de sobreviver a reducao e ser coletado; continua leve.
  return fromBitmap(decode(c,uri,256));
 }
 /** 1.88: mesma coleta a partir de arquivo ja no app (imagem da
  *  pasta segurada -> "Gerar paleta da imagem"): mesmo decode
  *  256, mesmo criterio/ordem/teto 20, sem alterar o arquivo. */
 public static List<Integer> extractFile(String path){
  if(path==null||path.isEmpty())return new ArrayList<>();
  return fromBitmap(decodeFile(path,256));
 }
 static Bitmap decodeFile(String path,int max){
  try{
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inJustDecodeBounds=true;
   BitmapFactory.decodeFile(path,o);
   if(o.outWidth<=0||o.outHeight<=0)return null;
   int s=1;while(o.outWidth/s>max||o.outHeight/s>max)s*=2;
   BitmapFactory.Options o2=new BitmapFactory.Options();
   o2.inSampleSize=s;
   return BitmapFactory.decodeFile(path,o2);
  }catch(Exception e){return null;}}
 static List<Integer> fromBitmap(Bitmap bmp){
  if(bmp==null)return new ArrayList<>();
  // Agrupa pixels em baldes de 4 bits por canal, pesando pela frequencia
  // e guardando a soma real para a cor media de cada balde.
  Map<Integer,long[]> buckets=new HashMap<>();
  int w=bmp.getWidth(),h=bmp.getHeight();
  int[] px=new int[w*h];bmp.getPixels(px,0,w,0,0,w,h);
  for(int p:px){
   if(Color.alpha(p)<128)continue;
   int key=((Color.red(p)>>4)<<8)|((Color.green(p)>>4)<<4)|(Color.blue(p)>>4);
   long[] a=buckets.get(key);if(a==null){a=new long[4];buckets.put(key,a);}
   a[0]++;a[1]+=Color.red(p);a[2]+=Color.green(p);a[3]+=Color.blue(p);}
  List<long[]> sorted=new ArrayList<>(buckets.values());
  Collections.sort(sorted,(a,b)->Long.compare(b[0],a[0]));
  // Escolhe as mais frequentes mantendo distancia minima entre si,
  // para a paleta nao virar tons quase iguais da cor dominante.
  List<Integer> out=new ArrayList<>();
  pick(sorted,out,MIN_DISTANCE);
  // Espacos que sobrarem (a distancia principal barrou tons
  // distintos, mas proximos): completa com os proximos baldes
  // mais frequentes ainda claramente distintos dos escolhidos.
  // Sem cor distinta disponivel, o espaco fica vazio de verdade:
  // a paleta devolve menos de 20 em vez de repetir quase iguais.
  if(out.size()<MAX_COLORS)pick(sorted,out,FILL_DISTANCE);
  // Imagem quase monocromatica: completa com os baldes seguintes.
  for(long[] a:sorted){
   if(out.size()>=Math.min(4,sorted.size()))break;
   int col=Color.rgb((int)(a[1]/a[0]),(int)(a[2]/a[0]),(int)(a[3]/a[0]));
   if(!out.contains(col))out.add(col);}
  bmp.recycle();
  return out;
 }
 // Uma passada pela lista de baldes (ordem de frequencia): entra
 // quem esta a pelo menos minDist de TODAS as ja escolhidas.
 static void pick(List<long[]> sorted,List<Integer> out,int minDist){
  for(long[] a:sorted){
   if(out.size()>=MAX_COLORS)break;
   int col=Color.rgb((int)(a[1]/a[0]),(int)(a[2]/a[0]),(int)(a[3]/a[0]));
   boolean far=true;
   for(int o:out)if(distance(col,o)<minDist){far=false;break;}
   if(far)out.add(col);}}
 static double distance(int a,int b){
  int dr=Color.red(a)-Color.red(b),dg=Color.green(a)-Color.green(b),db=Color.blue(a)-Color.blue(b);
  return Math.sqrt(dr*dr+dg*dg+db*db);}
 static Bitmap decode(Context c,Uri uri,int max){
  try{
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
   InputStream in=c.getContentResolver().openInputStream(uri);
   BitmapFactory.decodeStream(in,null,o);if(in!=null)in.close();
   int s=1;while(o.outWidth/s>max||o.outHeight/s>max)s*=2;
   BitmapFactory.Options o2=new BitmapFactory.Options();o2.inSampleSize=s;
   in=c.getContentResolver().openInputStream(uri);
   Bitmap b=BitmapFactory.decodeStream(in,null,o2);if(in!=null)in.close();return b;
  }catch(Exception e){return null;}}
 public static String hex(int color){return String.format("#%06X",color&0xFFFFFF);}
}
