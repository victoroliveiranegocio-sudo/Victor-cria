package com.victor.victorcria.novo.colors;
import android.app.*;import android.content.*;import android.graphics.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Paletas salvas nomeadas (1.38) + paleta gerada p/ Temas (1.70):
 *  toda paleta gerada/salva em Cores (harmonia, extraida da imagem,
 *  mescla, salva nomeada) e espelhada nas chaves themePalette*
 *  (ver mirrorThemePalette) p/ Temas aplicar sem depender desta
 *  tela. Tela nova pelo + de Cores,
 *  retorno por gesto. Guarda na chave "savedPalettes" (o backup ja
 *  leva essa chave): lista de "nome\t#HEX,#HEX,...", teto de 100
 *  paletas e 24 cores por paleta. Salvar a harmonia atual, a
 *  paleta extraida da imagem ou o resultado do Mesclar. */
public final class PalettesScreen{
 private PalettesScreen(){}
 public static final String KEY="savedPalettes";
 /** Contrato p/ Temas (1.70), leitura por Store:
  *  themePalette      lista (Store.list) de "#RRGGBB" na ORDEM
  *                    gerada; a 1a e a cor principal.
  *  themePaletteName  nome/modo da paleta (ex.: "Análogas").
  *  themePaletteSource harmonia|extraida|mescla|salva.
  *  themePaletteAt    millis da geracao (texto).
  *  Escritas silenciosas (sem bump da rede): quem le e Temas ao
  *  abrir/aplicar; espelhar nao pode reconstruir Cores em laco. */
 public static final String THEME_KEY="themePalette";
 public static final String THEME_NAME_KEY="themePaletteName";
 public static final String THEME_SOURCE_KEY="themePaletteSource";
 public static final String THEME_AT_KEY="themePaletteAt";
 static final int MAX_PALETTES=100,MAX_COLORS=24;
 /** Paleta gerada atual p/ Temas aplicar (ordem preservada). */
 public static List<String> themePalette(Store st){
  List<String> out=new ArrayList<>();
  for(String hx:st.list(THEME_KEY)){
   String n=normalizeHex(hx);
   if(n!=null&&!out.contains(n))out.add(n);}
  return out;}
 /** Cores de uma paleta salva pelo nome (ordem preservada). */
 public static List<String> paletteColors(Store st,String name){
  for(String[] e:palettes(st))
   if(e[0].equalsIgnoreCase(name==null?"":name.trim()))
    return colorsOf(e);
  return new ArrayList<>();}
 /** Espelha a paleta gerada nas chaves themePalette*.
  *  onlyIfNewExtraction: paleta extraida so espelha quando a
  *  extracao muda (abrir Cores nao apaga mescla/harmonia mais
  *  nova guardada depois da extracao). */
 public static void mirrorThemePalette(Store st,List<String> hexes,
   String name,String source,boolean onlyIfNewExtraction){
  if(st==null||hexes==null)return;
  List<String> colors=new ArrayList<>();
  for(String hx:hexes){
   String n=normalizeHex(hx);
   if(n!=null&&!colors.contains(n))colors.add(n);
   if(colors.size()>=MAX_COLORS)break;}
  if(colors.isEmpty())return;
  String sig=String.join(",",colors);
  if(onlyIfNewExtraction
      &&sig.equals(st.s("themePaletteExtractedSig","")))return;
  android.content.SharedPreferences.Editor ed=st.p.edit();
  ed.putString(THEME_KEY,String.join("\n",colors)+"\n");
  ed.putString(THEME_NAME_KEY,cleanName(name));
  ed.putString(THEME_SOURCE_KEY,source==null?"salva":source);
  ed.putString(THEME_AT_KEY,
   String.valueOf(System.currentTimeMillis()));
  ed.putString("themePaletteSig",sig);
  if(onlyIfNewExtraction)
   ed.putString("themePaletteExtractedSig",sig);
  ed.apply();}
 public static void open(Host h){
  h.show(build(h),"Paletas salvas",()->build(h));}
 /** Entradas {nome, "#HEX,#HEX"}. */
 public static List<String[]> palettes(Store st){
  List<String[]> out=new ArrayList<>();
  for(String e:st.list(KEY)){
   int tab=e.indexOf('\t');if(tab<=0)continue;
   out.add(new String[]{e.substring(0,tab),e.substring(tab+1)});}
  return out;}
 public static List<String> colorsOf(String[] entry){
  List<String> out=new ArrayList<>();
  if(entry==null||entry.length<2)return out;
  for(String hx:entry[1].split(",")){
   String n=normalizeHex(hx);if(n!=null&&!out.contains(n))out.add(n);}
  return out;}
 /** "#RRGGBB" ou null se nao for cor valida. */
 public static String normalizeHex(String raw){
  if(raw==null)return null;
  String s=raw.trim().toUpperCase(Locale.ROOT);
  if(!s.startsWith("#"))s="#"+s;
  if(!s.matches("#[0-9A-F]{6}"))return null;
  return s;}
 static String cleanName(String raw){
  String n=raw==null?"":raw.replace("\t"," ").replace("\n"," ").trim();
  return n.length()>60?n.substring(0,60):n;}
 /** Salva paleta nomeada; mesmo nome substitui as cores. */
 static String addPalette(Host h,String name,List<String> hexes){
  return addPalette(h,name,hexes,"salva");}
 static String addPalette(Host h,String name,List<String> hexes,
   String source){
  String n=cleanName(name);
  if(n.isEmpty())return "Dê um nome à paleta";
  List<String> colors=new ArrayList<>();
  for(String hx:hexes){
   String norm=normalizeHex(hx);
   if(norm!=null&&!colors.contains(norm))colors.add(norm);
   if(colors.size()>=MAX_COLORS)break;}
  if(colors.isEmpty())return "Nenhuma cor válida para salvar";
  Store st=h.store();
  List<String> entries=new ArrayList<>();
  boolean replaced=false;
  for(String[] e:palettes(st)){
   if(e[0].equalsIgnoreCase(n)){
    entries.add(n+"\t"+String.join(",",colors));replaced=true;}
   else entries.add(e[0]+"\t"+e[1]);}
  if(!replaced){
   if(entries.size()>=MAX_PALETTES)
    return "Limite de "+MAX_PALETTES+" paletas salvas";
   entries.add(n+"\t"+String.join(",",colors));}
  st.list(KEY,entries);
  mirrorThemePalette(st,colors,n,source,false);
  return "Paleta “"+n+"” salva ("+colors.size()+" cores)";}
 static void promptSave(Host h,List<String> hexes,String suggested){
  promptSave(h,hexes,suggested,true);}
 static void promptSave(Host h,List<String> hexes,String suggested,
   boolean rebuildAfter){promptSave(h,hexes,suggested,rebuildAfter,"salva");}
 static void promptSave(Host h,List<String> hexes,String suggested,
   boolean rebuildAfter,String source){
  Context c=h.activity();
  if(hexes==null||hexes.isEmpty()){h.toast("Nenhuma cor para salvar");return;}
  EditText e=new EditText(c);e.setHint("Nome da paleta");
  if(suggested!=null)e.setText(suggested);
  Motion.showDialog(new AlertDialog.Builder(c)
   .setTitle("Salvar paleta ("+hexes.size()+" cores)").setView(e)
   .setPositiveButton("Salvar",(d,w)->{
    h.toast(addPalette(h,e.getText().toString(),hexes,source));
    if(rebuildAfter)h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Paletas salvas",28,true));
  col.addView(Ui.sub(c,t,"Toque numa cor para copiar o hex. Arraste da borda para voltar."));
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Salvar harmonia atual",v->
   promptSave(h,ColorsScreen.harmonyHexes(st),
    st.s("colorMode","Análogas"),true,"harmonia")));
  col.addView(row);
  List<String> extracted=st.list("palette");
  if(!extracted.isEmpty()){
   LinearLayout row2=Ui.row(c);
   row2.addView(Ui.pill(c,t,"Salvar paleta extraída da imagem",v->
    promptSave(h,extracted,"Da imagem",true,"extraida")));
   col.addView(row2);}
  List<String[]> pals=palettes(st);
  if(pals.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhuma paleta salva ainda. Salve a harmonia ou a paleta extraída acima."));
  for(String[] entry:pals){
   final String name=entry[0];
   List<String> colors=colorsOf(entry);
   col.addView(Ui.text(c,t,name+" · "+colors.size()+" cores",19,true));
   List<View> sw=new ArrayList<>();
   for(int ci=0;ci<colors.size();ci++){String hx=colors.get(ci);
    ColorsScreen.Swatch s=new ColorsScreen.Swatch(c,t);
    s.setOrder(""+(ci+1)); // ordem guardada da paleta
    try{s.set(Color.parseColor(hx));}catch(Exception ignored){}
    s.root.setOnClickListener(v->copyHex(h,hx));
    sw.add(s.root);}
   Ui.grid(c,col,sw,4);
   LinearLayout actions=Ui.row(c);
   actions.addView(Ui.pill(c,t,"Mesclar",v->MergeScreen.openWith(h,colors)));
   actions.addView(Ui.pill(c,t,"Renomear",v->rename(h,name)));
   actions.addView(Ui.pill(c,t,"Excluir",v->delete(h,name)));
   col.addView(actions);
  }
  h.setPlusOptions(
   new PlusOption("Salvar harmonia atual","◐",()->
    promptSave(h,ColorsScreen.harmonyHexes(st),
     st.s("colorMode","Análogas"),true,"harmonia")),
   PlusOption.page("Mesclar cores","◑",()->MergeScreen.open(h)),
   PlusOption.page("Meu material","✎",()->MaterialScreen.open(h)));
  return Ui.scroll(c,col);
 }
 static void copyHex(Host h,String hx){
  ClipboardManager cm=(ClipboardManager)h.activity()
   .getSystemService(Context.CLIPBOARD_SERVICE);
  if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("cor",hx));
  h.toast(hx+" copiado");}
 static void rename(Host h,String name){
  Context c=h.activity();
  EditText e=new EditText(c);e.setText(name);e.setSelection(name.length());
  Motion.showDialog(new AlertDialog.Builder(c).setTitle("Renomear paleta")
   .setView(e).setPositiveButton("Salvar",(d,w)->{
    String n=cleanName(e.getText().toString());
    if(n.isEmpty())return;
    List<String> entries=new ArrayList<>();
    for(String[] p:palettes(h.store()))
     entries.add((p[0].equals(name)?n:p[0])+"\t"+p[1]);
    h.store().list(KEY,entries);h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 static void delete(Host h,String name){
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Excluir “"+name+"”?")
   .setPositiveButton("Excluir",(d,w)->{
    List<String> entries=new ArrayList<>();
    for(String[] p:palettes(h.store()))
     if(!p[0].equals(name))entries.add(p[0]+"\t"+p[1]);
    h.store().list(KEY,entries);h.toast("Paleta excluída");h.rebuild();})
   .setNegativeButton("Cancelar",null));}
}
