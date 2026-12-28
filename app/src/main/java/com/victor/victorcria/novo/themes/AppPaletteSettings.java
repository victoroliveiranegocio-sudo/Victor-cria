package com.victor.victorcria.novo.themes;
import android.content.*;import android.graphics.*;import android.graphics.drawable.GradientDrawable;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Temas > Paleta do app (1.70): paletas geradas/salvas em Cores
 *  viram a paleta do app inteiro (botoes, icones, acentos) de
 *  forma inteligente — core/ButtonColors.smartPalette escolhe
 *  cores distintas, ajusta ao claro pastel / escuro roxo-
 *  prata e garante contraste, em vez de aplicar qualquer cor de
 *  qualquer jeito. Fontes lidas das chaves existentes de Cores
 *  (sem tocar em colors/*): harmonia atual (colorHue/colorMode),
 *  paleta extraida (palette) e paletas salvas (savedPalettes,
 *  "nome\t#HEX,#HEX"). Aplicar grava snapshot em
 *  appPaletteColors/appPaletteName + modo "paleta": editar a
 *  paleta em Cores depois nao muda o app sozinho. */
public class AppPaletteSettings{
 static class Source{
  final String name;final List<Integer> colors;
  Source(String n,List<Integer> c){name=n;colors=c;}}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Paleta do app",28,true));
  col.addView(Ui.sub(c,t,"Escolha uma paleta de Cores para colorir botões, ícones e acentos do app inteiro. O app escolhe as cores mais presentes e distintas e ajusta ao modo claro/escuro com contraste — a paleta original em Cores não muda. Arraste da borda para voltar."));
  String currentName=st.s(ButtonColors.PALETTE_NAME_KEY,"");
  boolean active=ButtonColors.PALETA.equals(
   ButtonColors.valid(st.s(ButtonColors.KEY,ButtonColors.FUNDO)));
  if(active&&!currentName.isEmpty())
   col.addView(Ui.text(c,t,"Em uso: "+currentName,17,true));
  List<Source> sources=sources(st);
  if(sources.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhuma paleta ainda. Gere uma harmonia ou extraia de uma imagem em Cores e volte aqui."));
  for(int i=0;i<sources.size();i++){
   final Source src=sources.get(i);
   boolean inUse=active&&src.name.equals(currentName);
   col.addView(Ui.text(c,t,(inUse?"✓ ":"")+src.name,18,true));
   col.addView(swatches(c,t,src.colors));
   int[] smart=ButtonColors.smartPalette(src.colors,t.dark);
   if(smart!=null){
    col.addView(Ui.sub(c,t,"Como fica no app:"));
    List<Integer> smartList=new ArrayList<>();
    for(int colr:smart)smartList.add(colr);
    col.addView(swatches(c,t,smartList));
    LinearLayout preview=Ui.row(c);
    for(int j=0;j<3;j++){
     ImageView iv=new ImageView(c);
     iv.setImageDrawable(Icons.icon("✦",j,t.dark,smart));
     int icon=t.scaled(84,t.iconScale);
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(icon,icon);
     lp.setMargins(6,0,6,0);preview.addView(iv,lp);}
    col.addView(preview);
   }
   LinearLayout row=Ui.row(c);
   row.addView(Ui.pill(c,t,inUse?"Paleta em uso":"Usar no app",
    v->apply(h,src),i,!inUse));
   col.addView(row);
  }
  PinterestMenu.section(c,t,col,"Outras fontes",Arrays.asList(
   Icons.menuTile(c,t,"◐","Cores dos botões",0,
    v->h.show(ButtonColorSettings.build(h),"Cores dos botões",
     ()->ButtonColorSettings.build(h))),
   Icons.menuTile(c,t,"◐","Abrir Cores",1,v->h.go("Cores"))));
  h.setPlusOptions(
   PlusOption.page("Cores","◐",()->h.go("Cores")),
   PlusOption.page("Cores dos botões","◐",
    ()->h.show(ButtonColorSettings.build(h),"Cores dos botões",
     ()->ButtonColorSettings.build(h))),
   PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 static void apply(Host h,Source src){
  Store st=h.store();Theme t=h.theme();
  int[] smart=ButtonColors.smartPalette(src.colors,t.dark);
  if(smart==null){h.toast("Paleta sem cores válidas");return;}
  List<String> hexes=new ArrayList<>();
  for(int colr:src.colors)hexes.add(ButtonColors.hexOf(colr));
  st.putS(ButtonColors.PALETTE_COLORS_KEY,String.join(",",hexes));
  st.putS(ButtonColors.PALETTE_NAME_KEY,src.name);
  st.putS(ButtonColors.KEY,ButtonColors.PALETA);
  // Acentos acompanham (ondas/capa de reserva), ja ajustados.
  st.putI("accent",smart[0]);st.putI("accent2",smart[1]);
  h.toast("Paleta do app: "+src.name);
  h.rebuild();
 }
 static LinearLayout swatches(Context c,Theme t,List<Integer> colors){
  LinearLayout row=Ui.row(c);row.setPadding(4,8,4,8);
  int n=Math.min(colors.size(),12);
  for(int i=0;i<n;i++){
   View v=new View(c);GradientDrawable g=new GradientDrawable();
   g.setShape(GradientDrawable.OVAL);g.setColor(colors.get(i));
   v.setBackground(g); // amostra de cor, nao botao/tile
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,64,1);
   lp.setMargins(6,0,6,0);row.addView(v,lp);}
  return row;
 }
 static List<Source> sources(Store st){
  List<Source> out=new ArrayList<>();
  List<Integer> harmony=harmonyColors(st);
  if(!harmony.isEmpty())
   out.add(new Source("Harmonia atual de Cores ("
    +st.s("colorMode","Análogas")+")",harmony));
  List<Integer> extracted=ButtonColors.parseHexList(
   String.join(",",st.list("palette")));
  if(!extracted.isEmpty())
   out.add(new Source("Paleta extraída da imagem",extracted));
  for(String e:st.list("savedPalettes")){
   int tab=e.indexOf('\t');if(tab<=0)continue;
   List<Integer> cols=ButtonColors.parseHexList(e.substring(tab+1));
   if(!cols.isEmpty())out.add(new Source(e.substring(0,tab),cols));}
  return out;
 }
 /** Harmonia atual a partir das chaves de Cores (mesmos
  *  deslocamentos da roda; leitura apenas, colors/* intacto). */
 static List<Integer> harmonyColors(Store st){
  float hue=st.i("colorHue",210);
  String mode=st.s("colorMode","Análogas");
  float[] offs;
  switch(mode){
   case "Complementar":offs=new float[]{0,180};break;
   case "Tríade":offs=new float[]{0,120,240};break;
   case "Tetrádica":offs=new float[]{0,60,180,240};break;
   case "Quadrada":offs=new float[]{0,90,180,270};break;
   case "Monocromática":offs=new float[]{0,0,0,0};break;
   default:offs=new float[]{-30,0,30};break;}
  List<Integer> out=new ArrayList<>();
  for(int i=0;i<offs.length;i++){
   float[] hsv={(hue+offs[i]+360)%360,
    mode.equals("Monocromática")?.35f+.18f*i:.75f,
    mode.equals("Monocromática")?.55f+.13f*i:.92f};
   int col=Color.HSVToColor(hsv);
   if(!out.contains(col))out.add(col);}
  return out;
 }
}
