package com.victor.victorcria.novo.themes;
import android.content.*;import android.graphics.*;import android.graphics.drawable.GradientDrawable;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;

/** Temas > Cores dos botoes (1.54): padrao unico do app inteiro.
 *  Fundo (padrao) extrai as cores da imagem de fundo sozinho;
 *  Tema usa os acentos do tema em uso; Neutro volta ao preto/branco.
 *  Pagina nova, retorno por gesto; extras tambem no +. */
public class ButtonColorSettings{
 static final String[][] OPTIONS={
  {ButtonColors.FUNDO,"Imagem de fundo","Botões e ícones nas cores dominantes da sua foto de fundo, extraídas automaticamente ao trocar a foto."},
  {ButtonColors.TEMA,"Tema em uso","Botões e ícones nos acentos do tema (os de \"Paleta da foto\" em Temas)."},
  {ButtonColors.NEUTRO,"Neutro","Preto no modo claro e branco no escuro, como era antes."}};
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  String current=ButtonColors.valid(st.s(ButtonColors.KEY,ButtonColors.FUNDO));
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Cores dos botões",28,true));
  col.addView(Ui.sub(c,t,"Vale para todos os botões e ícones do app: menu do +, "
   +"páginas, janelas e o botão + flutuante. O texto do botão muda sozinho "
   +"para preto ou branco conforme o contraste."));
  col.addView(Ui.text(c,t,"Prévia",18,true));
  LinearLayout preview=Ui.row(c);preview.setPadding(4,10,4,10);
  for(int i=0;i<3;i++){
   ImageView iv=new ImageView(c);
   iv.setImageDrawable(Icons.icon("✦",i,t));
   int icon=t.scaled(96,t.iconScale);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(icon,icon);
   lp.setMargins(8,0,8,0);preview.addView(iv,lp);}
  preview.addView(Ui.pill(c,t,"Botão",v->h.toast("Prévia")));
  col.addView(preview);
  LinearLayout swatches=Ui.row(c);swatches.setPadding(4,6,4,18);
  for(int colr:t.buttonPalette){
   View v=new View(c);GradientDrawable g=new GradientDrawable();
   g.setColor(colr);g.setCornerRadius(18);v.setBackground(g);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,72,1);
   lp.setMargins(8,0,8,0);swatches.addView(v,lp);}
  col.addView(swatches);
  List<View> items=new ArrayList<>();
  for(int i=0;i<OPTIONS.length;i++){
   final String key=OPTIONS[i][0],label=OPTIONS[i][1];
   items.add(Icons.menuTile(c,t,"◐",
    (key.equals(current)?"✓ ":"")+label,i,
    v->{st.putS(ButtonColors.KEY,key);h.toast("Botões: "+label);h.rebuild();}));}
  PinterestMenu.section(c,t,col,"Fonte das cores",items);
  List<View> paleta=new ArrayList<>();
  paleta.add(Icons.menuTile(c,t,"◐",
   (ButtonColors.PALETA.equals(current)?"✓ ":"")
    +"Paleta de Cores no app",3,
   v->h.show(AppPaletteSettings.build(h),"Paleta do app",
    ()->AppPaletteSettings.build(h))));
  PinterestMenu.section(c,t,col,"Paleta do app",paleta);
  for(String[] o:OPTIONS){
   col.addView(Ui.text(c,t,o[1],16,true));
   col.addView(Ui.sub(c,t,o[2]));}
  h.setPlusOptions(
   new PlusOption("Imagem de fundo","▣",()->choose(h,ButtonColors.FUNDO,"Imagem de fundo")),
   new PlusOption("Tema em uso","◐",()->choose(h,ButtonColors.TEMA,"Tema em uso")),
   new PlusOption("Neutro","○",()->choose(h,ButtonColors.NEUTRO,"Neutro")),
   PlusOption.page("Paleta do app","◐",()->h.show(AppPaletteSettings.build(h),"Paleta do app",()->AppPaletteSettings.build(h))),
   new PlusOption("Foto de fundo","▣",()->h.pickImage(33)));
  return Ui.scroll(c,col);
 }
 static void choose(Host h,String key,String label){
  h.store().putS(ButtonColors.KEY,key);h.toast("Botões: "+label);h.rebuild();}
}
