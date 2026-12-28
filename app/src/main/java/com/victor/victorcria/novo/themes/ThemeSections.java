package com.victor.victorcria.novo.themes;
import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Loja de Temas organizada por pagina (1.70): cada pagina do app
 *  tem sua secao ramificada de configuracoes, reaproveitando as
 *  telas que ja existem (sem duplicar funcao nem criar ajuste
 *  paralelo). App inteiro, Inicio, Pastas, Pranchetas, Sites,
 *  Cores, Livros e Perfil. Retorno por gesto, um nivel. */
public class ThemeSections{
 public static final String[][] SECTIONS={
  {"app","✦","App inteiro"},
  {"inicio","⌂","Início"},
  {"pastas","▦","Pastas"},
  {"pranchetas","▣","Pranchetas"},
  {"sites","◎","Sites"},
  {"cores","◐","Cores"},
  {"livros","▤","Livros"},
  {"perfil","◉","Perfil"}};
 static IconsTile tile(Host h,String glyph,String label,int idx,Runnable r){
  return new IconsTile(glyph,label,idx,r);}
 static class IconsTile{
  final String glyph,label;final int idx;final Runnable action;
  IconsTile(String g,String l,int i,Runnable a){
   glyph=g;label=l;idx=i;action=a;}}
 public static View build(Host h,String section){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  String title="Temas";
  for(String[] s:SECTIONS)if(s[0].equals(section))title="Temas · "+s[2];
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,title,28,true));
  col.addView(Ui.sub(c,t,subtitle(section)));
  List<IconsTile> items=new ArrayList<>();
  switch(section){
   case "app":
    items.add(tile(h,"☀","Claro (rosa/azul pastel)",0,
     ()->{st.putB("dark",false);h.rebuild();}));
    items.add(tile(h,"☾","Escuro (roxo profundo)",1,
     ()->{st.putB("dark",true);h.rebuild();}));
    items.add(tile(h,"▣","Foto de fundo",2,()->h.pickImage(33)));
    items.add(tile(h,"◐","Paleta da foto",3,()->ThemesScreen.palette(h)));
    items.add(tile(h,"◐","Paleta do app",4,
     ()->h.show(AppPaletteSettings.build(h),"Paleta do app",
      ()->AppPaletteSettings.build(h))));
    items.add(tile(h,"◐","Cores dos botões",5,
     ()->h.show(ButtonColorSettings.build(h),"Cores dos botões",
      ()->ButtonColorSettings.build(h))));
    items.add(tile(h,"Aa","Fonte",6,
     ()->h.show(Fonts.build(h),"Fontes",()->Fonts.build(h))));
    items.add(tile(h,"☰","Menu e tamanhos",7,
     ()->h.show(MenuLayout.build(h),"Menu e tamanhos",
      ()->MenuLayout.build(h))));
    items.add(tile(h,"◷","Animações e transições",8,
     ()->h.show(AnimSpeed.build(h),"Animações e transições",
      ()->AnimSpeed.build(h))));
    items.add(tile(h,"▭","Janelas flutuantes",9,
     ()->h.show(PopupBlurSettings.build(h),"Janelas flutuantes",
      ()->PopupBlurSettings.build(h))));
    break;
   case "inicio":
    items.add(tile(h,"▭","Imagem inferior de início",0,
     ()->h.show(HomeLowerImage.build(h),"Imagem inferior de início",
      ()->HomeLowerImage.build(h))));
    items.add(tile(h,"◉","Foto de perfil",1,
     ()->h.show(ProfilePhotoSettings.build(h),"Foto de perfil",
      ()->ProfilePhotoSettings.build(h))));
    items.add(tile(h,"▣","Foto de fundo",2,()->h.pickImage(33)));
    items.add(tile(h,"◐","Paleta da foto",3,()->ThemesScreen.palette(h)));
    items.add(tile(h,"⌂","Ver inicial",4,()->h.go("Início")));
    break;
   case "pastas":
    items.add(tile(h,"▭","Pastas e miniaturas",0,
     ()->h.show(FolderLayout.build(h),"Pastas e miniaturas",
      ()->FolderLayout.build(h))));
    items.add(tile(h,"☰","Menu e tamanhos",1,
     ()->h.show(MenuLayout.build(h),"Menu e tamanhos",
      ()->MenuLayout.build(h))));
    items.add(tile(h,"◷","Animações e transições",2,
     ()->h.show(AnimSpeed.build(h),"Animações e transições",
      ()->AnimSpeed.build(h))));
    items.add(tile(h,"▦","Abrir Pastas",3,()->h.go("Pastas")));
    break;
   case "pranchetas":
    items.add(tile(h,"▭","Estilo das pranchetas",0,
     ()->h.show(FolderLayout.build(h),"Pastas e miniaturas",
      ()->FolderLayout.build(h))));
    items.add(tile(h,"◷","Animações e transições",1,
     ()->h.show(AnimSpeed.build(h),"Animações e transições",
      ()->AnimSpeed.build(h))));
    items.add(tile(h,"▣","Abrir Pranchetas",2,()->h.go("Pranchetas")));
    break;
   case "sites":
    items.add(tile(h,"◐","Cores dos botões e ícones",0,
     ()->h.show(ButtonColorSettings.build(h),"Cores dos botões",
      ()->ButtonColorSettings.build(h))));
    items.add(tile(h,"☰","Menu e tamanhos",1,
     ()->h.show(MenuLayout.build(h),"Menu e tamanhos",
      ()->MenuLayout.build(h))));
    items.add(tile(h,"◷","Animações e retorno",2,
     ()->h.show(AnimSpeed.build(h),"Animações e transições",
      ()->AnimSpeed.build(h))));
    items.add(tile(h,"Aa","Fonte",3,
     ()->h.show(Fonts.build(h),"Fontes",()->Fonts.build(h))));
    items.add(tile(h,"◎","Abrir Sites",4,()->h.go("Sites")));
    break;
   case "cores":
    items.add(tile(h,"◐","Paleta do app",0,
     ()->h.show(AppPaletteSettings.build(h),"Paleta do app",
      ()->AppPaletteSettings.build(h))));
    items.add(tile(h,"◐","Cores dos botões",1,
     ()->h.show(ButtonColorSettings.build(h),"Cores dos botões",
      ()->ButtonColorSettings.build(h))));
    items.add(tile(h,"◐","Abrir Cores",2,()->h.go("Cores")));
    break;
   case "livros":
    items.add(tile(h,"▭","Capas e miniaturas",0,
     ()->h.show(FolderLayout.build(h),"Pastas e miniaturas",
      ()->FolderLayout.build(h))));
    items.add(tile(h,"Aa","Fonte",1,
     ()->h.show(Fonts.build(h),"Fontes",()->Fonts.build(h))));
    items.add(tile(h,"◷","Animações e transições",2,
     ()->h.show(AnimSpeed.build(h),"Animações e transições",
      ()->AnimSpeed.build(h))));
    items.add(tile(h,"▤","Abrir Livros",3,()->h.go("Livros")));
    break;
   case "perfil":
    items.add(tile(h,"◉","Foto de perfil",0,
     ()->h.show(ProfilePhotoSettings.build(h),"Foto de perfil",
      ()->ProfilePhotoSettings.build(h))));
    items.add(tile(h,"Aa","Fonte",1,
     ()->h.show(Fonts.build(h),"Fontes",()->Fonts.build(h))));
    items.add(tile(h,"☰","Menu e tamanhos",2,
     ()->h.show(MenuLayout.build(h),"Menu e tamanhos",
      ()->MenuLayout.build(h))));
    items.add(tile(h,"◉","Abrir Perfil",3,()->h.go("Perfil")));
    break;
   default:
    break;
  }
  List<View> views=new ArrayList<>();
  for(IconsTile it:items)
   views.add(Icons.menuTile(c,t,it.glyph,it.label,it.idx,
    v->it.action.run()));
  PinterestMenu.section(c,t,col,"Configurações",views);
  h.setPlusOptions(PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 static String subtitle(String section){
  switch(section){
   case "app":return "Modo, fundo, paleta, fonte, menu, animações e janelas flutuantes de tudo. Arraste da borda para voltar.";
   case "inicio":return "Capa, imagem inferior e foto de perfil da tela inicial.";
   case "pastas":return "Capas, miniaturas e navegação das pastas.";
   case "pranchetas":return "Estilo das pranchetas e ritmo das animações.";
   case "sites":return "Botões, menu, fonte e retorno dos sites salvos.";
   case "cores":return "Paletas de Cores colorindo o app, com contraste.";
   case "livros":return "Capas, fonte e animações dos Livros.";
   case "perfil":return "Foto, fonte e menu do Perfil.";
   default:return "Arraste da borda para voltar.";}
 }
 /** Abre a secao ramificada mantendo fabrica p/ reconstruir. */
 public static void open(Host h,String section){
  String title="Temas";
  for(String[] s:SECTIONS)if(s[0].equals(section))title="Temas · "+s[2];
  h.show(build(h,section),title,()->build(h,section));
 }
}
