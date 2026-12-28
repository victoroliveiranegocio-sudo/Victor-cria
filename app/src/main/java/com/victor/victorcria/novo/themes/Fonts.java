
package com.victor.victorcria.novo.themes;
import android.app.*;import android.content.*;import android.database.*;import android.graphics.*;import android.net.*;import android.provider.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.io.*;import java.net.*;import java.util.*;import java.util.zip.*;
/** Fontes externas (1.30): instalar da memoria interna (ttf/otf/ttc,
 *  varias de uma vez, ou zip com fontes), de site por link direto
 *  (ttf/otf/zip) ou pelo nome no Google Fonts; gerenciar (aplicar,
 *  renomear, excluir) com previa na propria fonte. Arquivos ficam em
 *  files/fonts e entram no backup total; a escolha guarda "ext:<arq>". */
public class Fonts{
 static final long MAX_FONT_BYTES=30L*1024*1024;
 // Tetos do zip de fontes: entradas varridas, fontes instaladas
 // por zip e total descomprimido (zip-bomb nao derruba o app).
 static final int MAX_ZIP_ENTRIES=200;
 static final int MAX_ZIP_FONTS=50;
 static final long MAX_ZIP_TOTAL_BYTES=120L*1024*1024;
 static final java.util.concurrent.ExecutorService PREVIEW_POOL=
  com.victor.victorcria.novo.core.ActionNet.executor(com.victor.victorcria.novo.core.ActionNet.Lane.IO);
 static final Map<String,Typeface> PREVIEW_CACHE=
  Collections.synchronizedMap(new LinkedHashMap<String,Typeface>(32,.75f,true){
   protected boolean removeEldestEntry(Map.Entry<String,Typeface> e){
    return size()>40;}});
 public static final String[] BUILTIN={"Padrão","Serifada","Monoespaçada","Condensada","Arredondada"};
 static{com.victor.victorcria.novo.core.ActionNet.registerCache("fonts",level->PREVIEW_CACHE.clear());}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Fontes",28,true));
  col.addView(Ui.sub(c,t,"Toque para aplicar. Segure numa instalada para renomear ou excluir. Arraste da borda para voltar."));
  // Instalar: memoria interna + site/Google Fonts
  col.addView(Ui.text(c,t,"Instalar fonte externa",19,true));
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Da memória interna",v->InternalFiles.open(h,36,"*/*",true))); // ZArchiver (1.70)
  col.addView(row);
  col.addView(Ui.sub(c,t,"Aceita .ttf, .otf, .ttc e .zip com fontes — pode escolher várias de uma vez."));
  EditText input=new EditText(c);
  input.setHint("Link direto (.ttf/.otf/.zip) ou nome no Google Fonts, ex.: Poppins");
  input.setTextColor(t.text());input.setHintTextColor(t.sub());Ui.readableShadow(input,t);
  input.setSingleLine(true);input.setTextSize(t.scaledText(16));input.setTypeface(t.typeface(false));input.setPadding(24,20,24,20);
  col.addView(input);
  LinearLayout row2=Ui.row(c);
  row2.addView(Ui.pill(c,t,"Instalar do site",v->installFromSite(h,input.getText().toString())));
  col.addView(row2);
  // Embutidas
  col.addView(Ui.text(c,t,"Do app",19,true));
  for(String f:BUILTIN){
   TextView tv=preview(c,t,f,Typeface.create(
    "Serifada".equals(f)?Typeface.SERIF:"Monoespaçada".equals(f)?Typeface.MONOSPACE:
    "Condensada".equals(f)?Typeface.create("sans-serif-condensed",Typeface.NORMAL):
    "Arredondada".equals(f)?Typeface.create("sans-serif-rounded",Typeface.NORMAL):Typeface.DEFAULT,
    Typeface.NORMAL),f.equals(st.s("font","Padrão")));
   tv.setOnClickListener(v->{st.putS("font",f);h.toast("Fonte "+f);h.rebuild();});
   col.addView(tv);}
  // Instaladas
  List<String[]> fonts=installed(st);
  col.addView(Ui.text(c,t,"Instaladas ("+fonts.size()+")",19,true));
  if(fonts.isEmpty())col.addView(Ui.sub(c,t,"Nenhuma ainda — instale da memória ou de um site acima."));
  for(String[] e:fonts){
   final String name=e[0],file=e[1];
   File ff=new File(st.dir("fonts"),file);
   boolean exists=ff.exists();
   // Arquivo ausente continua na lista (nao some sozinho): mostra
   // marcado e segurar permite excluir de verdade.
   TextView tv=preview(c,t,exists?name:name+" (arquivo ausente)",null,
    ("ext:"+file).equals(st.s("font","")));
   if(exists)loadPreview(ff,tv); // Typeface fora da UI, com cache
   tv.setOnClickListener(v->{
    if(!ff.exists()){h.toast("Arquivo dessa fonte não está no aparelho");return;}
    st.putS("font","ext:"+file);h.toast("Fonte "+name);h.rebuild();});
   tv.setOnLongClickListener(v->{manage(h,name,file);return true;});
   col.addView(tv);}
  h.setPlusOptions(
   new PlusOption("Instalar da memória","⬇",()->InternalFiles.open(h,36,"*/*",true)),
   PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 /** Previa na propria fonte sem travar a abertura da pagina:
  *  createFromFile de varias fontes na UI era a travada. */
 static void loadPreview(File ff,TextView tv){
  String key=ff.getAbsolutePath()+"@"+ff.lastModified()+":"+ff.length();
  Typeface cached=PREVIEW_CACHE.get(key);
  if(cached!=null){tv.setTypeface(cached);return;}
  tv.setTag(key);
  try{PREVIEW_POOL.execute(()->{
   Typeface tf=null;
   try{tf=Typeface.createFromFile(ff);}catch(Exception ignored){}
   if(tf==null)return;
   PREVIEW_CACHE.put(key,tf);
   final Typeface done=tf;
   tv.post(()->{if(key.equals(tv.getTag()))tv.setTypeface(done);});
  });}catch(Exception ignored){}
 }
 static TextView preview(Context c,Theme t,String name,Typeface tf,boolean active){
  TextView tv=Ui.text(c,t,(active?"✓ ":"")+name+"\nAaBbGg 0123456789 — Desenho",18,active);
  if(tf!=null)tv.setTypeface(tf);tv.setPadding(16,18,16,18);return tv;}
 static void manage(Host h,String name,String file){
  String[] opts={"Aplicar","Renomear","Excluir"};
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle(name)
   .setItems(opts,(d,w)->{
    if(w==0){h.store().putS("font","ext:"+file);h.toast("Fonte "+name);h.rebuild();}
    else if(w==1)rename(h,name,file);
    else delete(h,name,file);}));}
 static void rename(Host h,String name,String file){
  EditText et=new EditText(h.activity());et.setText(name);et.setSelection(name.length());
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle("Renomear fonte")
   .setView(et).setPositiveButton("Salvar",(d,w)->{
    String n=et.getText().toString().trim().replace("|"," ").replace("\n"," ");
    if(n.isEmpty())return;
    List<String> out=new ArrayList<>();
    for(String[] e:installed(h.store()))
     out.add((e[1].equals(file)?n:e[0])+"|"+e[1]);
    h.store().list("fonts",out);h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 static void delete(Host h,String name,String file){
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle("Excluir "+name+"?")
   .setMessage("A fonte sai do app e do backup. Se estiver em uso, volta para Padrão.")
   .setPositiveButton("Excluir",(d,w)->{
    new File(h.store().dir("fonts"),file).delete();
    List<String> out=new ArrayList<>();
    for(String[] e:installed(h.store()))if(!e[1].equals(file))out.add(e[0]+"|"+e[1]);
    h.store().list("fonts",out);
    if(("ext:"+file).equals(h.store().s("font","")))h.store().putS("font","Padrão");
    Theme.clearFontCache();h.toast("Fonte excluída");h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 /** Entradas "nome|arquivo" registradas, TODAS — inclusive as de
  *  arquivo ausente no momento. Antes a lista filtrava as ausentes
  *  e qualquer salvar/renomear/excluir reescrevia a lista sem elas:
  *  a fonte sumia do registro sozinha (ex.: backup parcial). Quem
  *  usa confere exists() antes de aplicar/exportar. */
 public static List<String[]> installed(Store st){
  List<String[]> out=new ArrayList<>();
  for(String e:st.list("fonts")){int i=e.lastIndexOf('|');if(i<=0)continue;
   out.add(new String[]{e.substring(0,i),e.substring(i+1)});}
  return out;}
 static String cleanName(String raw){
  String n=raw==null?"":raw.replaceAll("\\.(ttf|otf|ttc|zip)$","")
   .replaceAll("[-_]+"," ").replaceAll("\\s+"," ").trim();
  if(n.isEmpty())n="Fonte";
  return n.length()>60?n.substring(0,60):n;}
 static boolean isFontMagic(byte[] b){
  if(b.length<4)return false;
  int m=((b[0]&255)<<24)|((b[1]&255)<<16)|((b[2]&255)<<8)|(b[3]&255);
  return m==0x00010000||m==0x4F54544F /*OTTO*/||m==0x74727565 /*true*/
   ||m==0x74746366 /*ttcf*/||m==0x74797031 /*typ1*/;}
 static String extOf(String name){
  String n=name==null?"":name.toLowerCase(Locale.ROOT);
  if(n.endsWith(".otf"))return ".otf";if(n.endsWith(".ttc"))return ".ttc";
  return ".ttf";}
 /** Grava bytes validados como fonte instalada; devolve o nome ou null. */
 static String saveFont(Host h,String displayName,byte[] data){
  if(data==null||data.length<100||data.length>MAX_FONT_BYTES||!isFontMagic(data))return null;
  Store st=h.store();String name=cleanName(displayName);
  String file="font"+System.nanoTime()+extOf(displayName);
  File f=new File(st.dir("fonts"),file);
  try{FileOutputStream o=new FileOutputStream(f);o.write(data);o.close();
   Typeface tf=Typeface.createFromFile(f);
   if(tf==null)throw new IOException("fonte ilegivel");
  }catch(Exception e){f.delete();return null;}
  List<String> list=new ArrayList<>();
  boolean dup=false;
  for(String[] e:installed(st)){list.add(e[0]+"|"+e[1]);
   if(e[0].equalsIgnoreCase(name))dup=true;}
  if(dup){int n=2;while(true){String cand=name+" "+n;boolean clash=false;
    for(String[] e:installed(st))if(e[0].equalsIgnoreCase(cand))clash=true;
    if(!clash){name=cand;break;}n++;}}
  list.add(name+"|"+file);st.list("fonts",list);
  return name;}
 static byte[] readAll(InputStream in,long max)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[16384];int n;
  while((n=in.read(buf))>0){b.write(buf,0,n);
   if(b.size()>max)throw new IOException("arquivo grande demais");}
  return b.toByteArray();}
 /** Instala de um Uri da memoria (fonte ou zip com fontes). */
 public static List<String> installFromUri(Host h,Uri uri){
  List<String> ok=new ArrayList<>();
  try{
   String disp=null;
   Cursor cur=h.activity().getContentResolver().query(uri,
    new String[]{OpenableColumns.DISPLAY_NAME},null,null,null);
   if(cur!=null){if(cur.moveToFirst())disp=cur.getString(0);cur.close();}
   InputStream in=h.activity().getContentResolver().openInputStream(uri);
   if(in==null)return ok;
   byte[] data=readAll(in,MAX_FONT_BYTES*2);in.close();
   ok.addAll(installBytes(h,disp==null?"Fonte":disp,data));
  }catch(Exception ignored){}
  return ok;}
 public static List<String> installBytes(Host h,String name,byte[] data){
  List<String> ok=new ArrayList<>();
  if(data.length>=2&&data[0]=='P'&&data[1]=='K'){ // zip com fontes dentro
   try{ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(data));
    ZipEntry e;int entries=0;long totalBytes=0;
    while((e=z.getNextEntry())!=null){
     if(++entries>MAX_ZIP_ENTRIES)break;         // teto de entradas
     if(ok.size()>=MAX_ZIP_FONTS)break;           // teto de fontes
     if(totalBytes>MAX_ZIP_TOTAL_BYTES)break;     // teto descomprimido
     String en=e.getName().toLowerCase(Locale.ROOT);
     if(e.isDirectory()||!(en.endsWith(".ttf")||en.endsWith(".otf")||en.endsWith(".ttc")))continue;
     if(e.getSize()>MAX_FONT_BYTES)continue;      // declarada grande: pula
     byte[] entry;
     try{entry=readAll(z,MAX_FONT_BYTES);}
     catch(IOException tooBig){
      // Entrada acima do teto: drena o resto (limitado) e segue
      // para a proxima em vez de abortar o zip inteiro.
      if(!drainEntry(z))break;
      continue;}
     totalBytes+=entry.length;
     String got=saveFont(h,new File(e.getName()).getName(),entry);
     if(got!=null)ok.add(got);}
    z.close();}catch(Exception ignored){}
   return ok;}
  String got=saveFont(h,name,data);if(got!=null)ok.add(got);return ok;}
 /** Drena o resto da entrada atual com teto; false se estourou. */
 static boolean drainEntry(ZipInputStream z){
  try{byte[] buf=new byte[16384];int n;long total=0;
   while((n=z.read(buf))>0){total+=n;
    if(total>MAX_FONT_BYTES*2)return false;}
   return true;
  }catch(Exception e){return false;}}
 static void installFromSite(Host h,String raw){
  String q=raw==null?"":raw.trim();
  if(q.isEmpty()){h.toast("Cole o link da fonte ou o nome no Google Fonts");return;}
  ProgressDialog pd=new ProgressDialog(h.activity());
  pd.setMessage("Baixando fonte…");pd.setCancelable(false);Motion.showProgress(pd);
  com.victor.victorcria.novo.core.ActionNet.heavy("fonts:site",()->{List<String> ok=new ArrayList<>();String err=null;
   try{
    if(q.startsWith("http://")||q.startsWith("https://")){
     if(q.startsWith("http://"))throw new IOException("use link https");
     String path=Uri.parse(q).getLastPathSegment();
     ok.addAll(installBytes(h,path==null?"Fonte":path,download(q)));
    }else{ // nome -> Google Fonts (CSS com ttf p/ agente antigo)
     String fam=URLEncoder.encode(q,"UTF-8").replace("+","%20");
     String css=new String(download(
      "https://fonts.googleapis.com/css2?family="+fam+"&display=swap"),"UTF-8");
     java.util.regex.Matcher m=java.util.regex.Pattern
      .compile("url\\((https://[^)]+\\.(?:ttf|otf))\\)").matcher(css);
     Set<String> seen=new HashSet<>();
     while(m.find()&&ok.size()<4){
      if(!seen.add(m.group(1)))continue;
      ok.addAll(installBytes(h,q,download(m.group(1))));}
     if(ok.isEmpty())throw new IOException("não achei “"+q+"” no Google Fonts");
    }
   }catch(Exception e){err=e.getMessage();}
   final List<String> done=ok;final String em=err;
   h.activity().runOnUiThread(()->{pd.dismiss();
    if(done.isEmpty())h.toast("Não instalou: "+(em==null?"arquivo não é fonte ttf/otf":em));
    else{h.toast("Instalada: "+String.join(", ",done));h.rebuild();}});
  });}
 static byte[] download(String url)throws IOException{
  String cur=url;
  for(int hop=0;hop<6;hop++){
   HttpURLConnection con=(HttpURLConnection)new URL(cur).openConnection();
   con.setInstanceFollowRedirects(false);
   con.setConnectTimeout(15000);con.setReadTimeout(30000);
   con.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android) DRAWINGV");
   int code=con.getResponseCode();
   if(code>=300&&code<400){String loc=con.getHeaderField("Location");
    con.disconnect();
    if(loc==null)throw new IOException("redirecionamento sem destino");
    cur=new URL(new URL(cur),loc).toString();
    if(cur.startsWith("http://"))throw new IOException("site redirecionou para http");
    continue;}
   if(code!=200)throw new IOException("site respondeu "+code);
   InputStream in=con.getInputStream();
   byte[] data=readAll(in,MAX_FONT_BYTES*2);in.close();con.disconnect();
   return data;}
  throw new IOException("redirecionamentos demais");}
}
