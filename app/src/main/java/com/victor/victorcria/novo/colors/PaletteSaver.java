package com.victor.victorcria.novo.colors;
import android.graphics.*;
import com.victor.victorcria.novo.core.*;
import java.io.*;import java.util.*;
/** Salva a paleta extraida como imagem (foto + amostras + hex) na pasta
 *  "Paletas do usuário", criando a pasta se ela ainda nao existir. */
public class PaletteSaver{
 public static final String FOLDER="Paletas do usuário";

 public static String save(Host h,List<String> hexes){
  Store st=h.store();
  if(hexes==null||hexes.isEmpty())return "Nenhuma paleta para salvar";
  String imagePath=st.s("paletteImage","");
  // Nao duplicar a mesma paleta ao tocar de novo no botao.
  String sig=imagePath+"|"+String.join(",",hexes);
  List<String> imgs=PhantomItems.cleanFolderImages(st,FOLDER,true);
  if(sig.equals(st.s("paletteSavedSig",""))&&!imgs.isEmpty())
   return "Paleta já está em "+FOLDER;
  Bitmap card=renderCard(imagePath,hexes,h.theme());
  if(card==null)return "Não consegui gerar a imagem da paleta";
  File out=new File(st.dir("images"),"paleta"+System.currentTimeMillis()+".png");
  try(FileOutputStream fos=new FileOutputStream(out)){
   if(!card.compress(Bitmap.CompressFormat.PNG,100,fos))return "Não consegui salvar a paleta";
  }catch(Exception e){return "Não consegui salvar a paleta";}
  finally{card.recycle();}
  List<String> folders=st.list("folders");
  if(!folders.contains(FOLDER)){folders.add(FOLDER);st.list("folders",folders);}
  imgs.add(out.getAbsolutePath());st.list("imgs:"+FOLDER,imgs);
  st.putS("paletteSavedSig",sig);
  PalettesScreen.mirrorThemePalette(st,hexes,
   "Paleta da imagem","extraida",false);
  return "Paleta salva em "+FOLDER;
 }

 /** Imagem da paleta: foto de origem no topo e, abaixo, cada cor com
  *  sua amostra e o hex escrito, para consultar depois na pasta. */
 static Bitmap renderCard(String imagePath,List<String> hexes,Theme theme){
  int w=1080,pad=48,cols=4;
  Bitmap src=imagePath==null||imagePath.isEmpty()?null:Ui.load(imagePath,1080);
  int photoH=src==null?0:540;
  int rows=(hexes.size()+cols-1)/cols;
  int cellW=(w-pad*2-(cols-1)*24)/cols,swH=170,hexH=64,rowH=swH+hexH+28;
  int titleH=104;
  int hgt=photoH+titleH+rows*rowH+pad;
  Bitmap card=Bitmap.createBitmap(w,hgt,Bitmap.Config.ARGB_8888);
  Canvas cv=new Canvas(card);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setColor(0xFF10141C);cv.drawRect(0,0,w,hgt,p);
  if(src!=null){
   // Recorte central da foto ocupando toda a largura do topo.
   float scale=Math.max((float)w/src.getWidth(),(float)photoH/src.getHeight());
   int sw=Math.round(w/scale),sh=Math.round(photoH/scale);
   int sx=Math.max(0,(src.getWidth()-sw)/2),sy=Math.max(0,(src.getHeight()-sh)/2);
   cv.drawBitmap(src,new Rect(sx,sy,sx+Math.min(sw,src.getWidth()),sy+Math.min(sh,src.getHeight())),
    new Rect(0,0,w,photoH),p);
   src.recycle();
  }
  p.setColor(0xFFFFFFFF);p.setTextSize(52);p.setTypeface(theme.typeface(true));
  cv.drawText("Paleta da imagem",pad,photoH+68,p);
  p.setTypeface(theme.typeface(false));p.setTextSize(38);
  for(int i=0;i<hexes.size();i++){
   String hx=hexes.get(i);int color;
   try{color=Color.parseColor(hx);}catch(Exception e){continue;}
   int x=pad+(i%cols)*(cellW+24);
   int y=photoH+titleH+(i/cols)*rowH;
   p.setColor(color);cv.drawRect(x,y,x+cellW,y+swH,p); // amostra sem borda
   // Numero da ordem no canto da amostra, sombra difusa 50%.
   p.setColor(0xFFFFFFFF);p.setTextSize(44);p.setTypeface(theme.typeface(true));
   p.setShadowLayer(10f,0f,3f,0x80000000);
   cv.drawText(""+(i+1),x+14,y+52,p);
   p.clearShadowLayer();p.setTypeface(theme.typeface(false));p.setTextSize(38);
   cv.drawText(hx.toUpperCase(Locale.US),x+4,y+swH+46,p);
  }
  return card;
 }
}
