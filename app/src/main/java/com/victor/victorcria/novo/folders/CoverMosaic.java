package com.victor.victorcria.novo.folders;
import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.io.File;import java.util.*;
/** Capa de pasta/prancheta, UMA fonte p/ todos os estilos. Nas
 *  pastas (1.48) a emenda e um gradiente EXPANSIVO de
 *  transparencia real: a miniatura que entra se sobrepoe a vizinha
 *  por uma faixa larga proporcional a celula e nasce em alfa 0,
 *  dissolvendo aos poucos sobre ela (ThumbBlendView); pranchetas
 *  mantem a emenda curta anterior. Sem brecha nem corte seco.
 *  Panoramica = faixa larga de 4 fotos lado a lado (print dele);
 *  quadrada/arredondada/redonda/detalhada = mosaico 1/2/3/4 com a
 *  mesma conexao nas bordas compartilhadas. Toque abre, segurar
 *  abre o menu da imagem. */
public class CoverMosaic{
 /** Largura unica do fade em toda emenda (CoverFadePolicy). */
 static final int FADE_DP=18;
 /** 1.48: faixa expansiva das pastas, fracao da menor dimensao
  *  da celula (com teto p/ nao engolir a miniatura). */
 static final float EXPANSIVE_FRACTION=0.60f;
 static final float EXPANSIVE_MAX_FRACTION=0.68f;
 static final int EXPANSIVE_MIN_DP=42;
 static final int EXPANSIVE_MAX_DP=76;
 /** Altura da faixa panoramica em fracao da largura (VICTOR CRIA). */
 public static final float PANORAMA_RATIO=0.36f;

 public static View build(Host h,List<String> imgs,int idx,String style,
   int w,int hgt,String origin,String emptyGlyph,Runnable open,
   Runnable emptyLong){
  return build(h,imgs,idx,style,w,hgt,origin,emptyGlyph,open,emptyLong,false);
 }
 /** expansiveGradient=true so nas pastas (e na previa delas em
  *  Temas); o restante do app nao muda. */
 public static View build(Host h,List<String> imgs,int idx,String style,
   int w,int hgt,String origin,String emptyGlyph,Runnable open,
   Runnable emptyLong,boolean expansiveGradient){
  Context c=h.activity();Theme t=h.theme();
  FrameLayout box=new FrameLayout(c);
  float dens=c.getResources().getDisplayMetrics().density;
  final boolean round="redonda".equals(style);
  final float radius="panoramica".equals(style)?16f*dens
   :"arredondada".equals(style)?13f*dens:0f;
  if(round||radius>0){
   box.setClipToOutline(true);
   box.setOutlineProvider(new ViewOutlineProvider(){
    public void getOutline(View v,Outline o){
     if(round)o.setOval(0,0,v.getWidth(),v.getHeight());
     else o.setRoundRect(0,0,v.getWidth(),v.getHeight(),radius);}});
  }
  if(imgs.isEmpty()){
   ImageView iv=new ImageView(c);
   iv.setImageDrawable(Icons.icon(emptyGlyph,idx,t.dark));
   iv.setOnClickListener(v->open.run());
   if(emptyLong!=null){
    iv.setLongClickable(true);
    iv.setOnLongClickListener(v->{
     v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
     emptyLong.run();return true;});}
   int s=Math.min(w,hgt)*55/100;
   box.addView(iv,new FrameLayout.LayoutParams(s,s,Gravity.CENTER));
   return box;
  }
  int shortFade=Math.max(12,Math.round(FADE_DP*dens));
  int n=Math.min(4,imgs.size());
  List<int[]> rects=new ArrayList<>(); // x,y,largura,altura (celula)
  if("panoramica".equals(style)){
   int quarter=w/Math.max(1,n);
   for(int k=0;k<n;k++){
    int x=k*quarter;
    int cw=(k==n-1?w-x:quarter);
    rects.add(new int[]{x,0,cw,hgt});}
  }else if(n==1){
   rects.add(new int[]{0,0,w,hgt});
  }else if(n==2){
   rects.add(new int[]{0,0,w/2,hgt});
   rects.add(new int[]{w/2,0,w-w/2,hgt});
  }else if(n==3){
   rects.add(new int[]{0,0,w,hgt/2});
   rects.add(new int[]{0,hgt/2,w/2,hgt-hgt/2});
   rects.add(new int[]{w/2,hgt/2,w-w/2,hgt-hgt/2});
  }else{
   rects.add(new int[]{0,0,w/2,hgt/2});
   rects.add(new int[]{w/2,0,w-w/2,hgt/2});
   rects.add(new int[]{0,hgt/2,w/2,hgt-hgt/2});
   rects.add(new int[]{w/2,hgt/2,w-w/2,hgt-hgt/2});
  }
  for(int i=0;i<rects.size();i++){
   int[] r=rects.get(i);
   // sobreposicao pela largura do fade: quem entra por cima
   // dissolve na vizinha. Nas pastas a faixa e expansiva,
   // proporcional a celula, p/ o gradiente ser bem visivel.
   int x=r[0],y=r[1],cw=r[2],ch=r[3],edges=0;
   int fade=shortFade;
   if(expansiveGradient){
    int cell=Math.max(1,Math.min(cw,ch));
    int desired=Math.max(Math.round(EXPANSIVE_MIN_DP*dens),
     Math.round(cell*EXPANSIVE_FRACTION));
    int cap=Math.min(Math.round(EXPANSIVE_MAX_DP*dens),
     Math.max(Math.round(24*dens),
      Math.round(cell*EXPANSIVE_MAX_FRACTION)));
    fade=Math.max(12,Math.min(desired,cap));
   }
   if(x>0){x-=fade;cw+=fade;edges|=ThumbBlendView.EDGE_LEFT;}
   if(y>0){y-=fade;ch+=fade;edges|=ThumbBlendView.EDGE_TOP;}
   ThumbBlendView v=new ThumbBlendView(c,edges,fade,expansiveGradient);
   v.load(imgs.get(i));
   v.setOnClickListener(z->open.run());
   ImageActions.attach(h,v,imgs.get(i),origin);
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(cw,ch);
   lp.leftMargin=x;lp.topMargin=y;
   box.addView(v,lp);
  }
  return box;
 }
 /** "18 imagens · 11h" como no VICTOR CRIA: contagem + tempo da
  *  imagem mais recente da pasta/prancheta. */
 private static final Map<String,String> COUNT_CACHE=new HashMap<>();
 public static String countLabel(List<String> imgs){
  // 1.61: stat de cada imagem a cada montagem travava Pastas/
  // Pranchetas grandes; rotulo em cache por lista+hora.
  String ck=imgs.size()+":"+(imgs.isEmpty()?"":imgs.get(0))
   +":"+(imgs.isEmpty()?"":imgs.get(imgs.size()-1))
   +":"+imgs.hashCode()+":"+(System.currentTimeMillis()/3600000L);
  synchronized(COUNT_CACHE){
   String hit=COUNT_CACHE.get(ck);if(hit!=null)return hit;}
  String base=imgs.size()+(imgs.size()==1?" imagem":" imagens");
  long newest=0;
  for(String p:imgs){
   long m=new File(p).lastModified();
   if(m>newest)newest=m;}
  if(newest<=0){
   synchronized(COUNT_CACHE){
    if(COUNT_CACHE.size()>256)COUNT_CACHE.clear();
    COUNT_CACHE.put(ck,base);}
   return base;}
  long diff=Math.max(0,System.currentTimeMillis()-newest);
  long min=diff/60000,hora=min/60,dia=hora/24;
  String rel;
  if(min<1)rel="agora";
  else if(min<60)rel=min+"min";
  else if(hora<24)rel=hora+"h";
  else if(dia<7)rel=dia+"d";
  else if(dia<30)rel=(dia/7)+"sem";
  else if(dia<365)rel=(dia/30)+"mes";
  else rel=(dia/365)+"a";
  return base+" · "+rel;
 }
 /** Tamanho das capas (Temas > Pastas e miniaturas), 70-160%. */
 public static int coverScale(Store st){
  return Theme.clampScale(st.i("coverScale",100));}
}
