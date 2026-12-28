
package com.victor.victorcria.novo.themes;
/** Página Temas: seções por página do app (ThemeSections) + acesso rápido ao modo/fundo. */
import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
public class ThemesScreen{
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Temas",28,true));
  col.addView(Ui.sub(c,t,t.dark
   ?"Escuro roxo profundo, textos brancos. Claro é branco com rosa e azul pastel, textos pretos."
   :"Claro branco com rosa e azul pastel, textos pretos. Escuro é roxo profundo, textos brancos."));
  // Acesso rapido ao modo/fundo; o resto vive nas secoes por
  // pagina abaixo (loja organizada, sem duplicar funcao).
  java.util.List<View> aparencia=new ArrayList<>();
  aparencia.add(Icons.menuTile(c,t,"☀","Claro",0,v->{st.putB("dark",false);h.rebuild();}));
  aparencia.add(Icons.menuTile(c,t,"☾","Escuro",1,v->{st.putB("dark",true);h.rebuild();}));
  aparencia.add(Icons.menuTile(c,t,"▣","Foto de fundo",2,v->h.pickImage(33)));
  aparencia.add(Icons.menuTile(c,t,"◐","Paleta da foto",5,v->palette(h)));
  PinterestMenu.section(c,t,col,"Aparência",aparencia);
  java.util.List<View> porPagina=new ArrayList<>();
  for(int i=0;i<ThemeSections.SECTIONS.length;i++){
   final String key=ThemeSections.SECTIONS[i][0];
   porPagina.add(Icons.menuTile(c,t,ThemeSections.SECTIONS[i][1],
    ThemeSections.SECTIONS[i][2],i,
    v->ThemeSections.open(h,key)));}
  PinterestMenu.section(c,t,col,"Configurações por página",porPagina);
  {TextView fh=Ui.text(c,t,"Fundo",13,true);fh.setAllCaps(true);fh.setPadding(12,40,12,6);col.addView(fh);}
  col.addView(Ui.text(c,t,"Nitidez do fundo",18,true));
  SeekBar sb=Ui.seek(c,t);sb.setMax(100);sb.setProgress(t.bgSharpness);
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   final long[] lastSave={0};
   public void onProgressChanged(SeekBar s,int p,boolean u){if(!u)return;
    long now=System.currentTimeMillis();
    if(now-lastSave[0]>300){lastSave[0]=now;st.putI("bgsharp",p);st.putI("bgop",p);}
    h.previewBackground(p);}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){
    st.putI("bgsharp",s.getProgress());st.putI("bgop",s.getProgress());
    h.rebuild();}});
  col.addView(sb);
  col.addView(Ui.sub(c,t,"Esquerda: desfoque máximo • Direita: nítido. Sem foto própria, o fundo é a imagem do tema (claro pastel, escuro roxo); a nitidez vale para a foto de fundo escolhida."));
  h.setPlusOptions(
   PlusOption.page("App inteiro","✦",()->ThemeSections.open(h,"app")),
   PlusOption.page("Início","⌂",()->ThemeSections.open(h,"inicio")),
   PlusOption.page("Paleta do app","◐",()->h.show(AppPaletteSettings.build(h),"Paleta do app",()->AppPaletteSettings.build(h))),
   PlusOption.page("Foto de perfil","◉",()->h.show(ProfilePhotoSettings.build(h),"Foto de perfil",()->ProfilePhotoSettings.build(h))),
   PlusOption.page("Animações e transições","◷",()->h.show(AnimSpeed.build(h),"Animações e transições",()->AnimSpeed.build(h))),
   new PlusOption("Foto de fundo","▣",()->h.pickImage(33)),
   new PlusOption("Remover foto de fundo","▣",()->{h.store().putS("bgphoto","");h.toast("Fundo do tema restaurado");h.rebuild();}));
  return Ui.scroll(c,col);
 }
 static void palette(Host h){
  // Decode + amostragem fora da UI (antes travava ao tocar).
  String path=h.store().s("bgphoto",h.store().s("cover",""));
  com.victor.victorcria.novo.core.ActionNet.io(null,()->{
   Bitmap b=Ui.load(path,200);
   if(b==null){h.activity().runOnUiThread(()->
    h.toast("Escolha uma foto de fundo primeiro"));return;}
   long r=0,g=0,bl=0;int n=0;
   for(int x=0;x<b.getWidth();x+=8)for(int y=0;y<b.getHeight();y+=8){int px=b.getPixel(x,y);
    r+=Color.red(px);g+=Color.green(px);bl+=Color.blue(px);n++;}
   if(n==0)return;
   int avg=Color.rgb((int)(r/n),(int)(g/n),(int)(bl/n));
   float[] hsv=new float[3];Color.colorToHSV(avg,hsv);
   h.store().putI("accent",Color.HSVToColor(new float[]{hsv[0],.8f,.95f}));
   h.store().putI("accent2",Color.HSVToColor(new float[]{(hsv[0]+60)%360,.8f,.95f}));
   h.activity().runOnUiThread(()->{
    if(h.activity().isFinishing())return;
    h.toast("Paleta aplicada da foto");h.rebuild();});
  });}
}
