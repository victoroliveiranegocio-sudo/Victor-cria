
package com.victor.victorcria.novo.backup;
/** Motor do backup: exportar/importar streaming, mescla sem apagar, lê VICTOR CRIA. */
import android.content.*;import android.net.*;import com.victor.victorcria.novo.core.*;
import java.io.*;import java.util.*;import java.util.zip.*;import org.json.*;
public class BackupUtil{
 public static void exportZip(Host h,Uri dest,boolean total)throws Exception{
  Store st=h.store();OutputStream os=h.activity().getContentResolver().openOutputStream(dest);
  ZipOutputStream z=new ZipOutputStream(os);
  JSONObject root=new JSONObject();
  root.put("app","VICTOR CRIA");root.put("total",total);
  for(String k:new String[]{"name","focus","goal","font","booksTree","paletteImage","paletteSavedSig","themePaletteExtractedSig","homeLowerAiPrompt"})
   root.put(k,st.s(k,""));
  root.put("booksDesc",st.b("booksDesc",false)); // 1.89
  // 1.89: flag da migracao do gradiente; sem ela restaurar
  // zerava base/laterais ajustados (fromStore remigraria).
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_FITTED,
   st.i(com.victor.victorcria.novo.home.LowerGradientConfig.K_FITTED,0));
  root.put("dark",st.b("dark",false));root.put("a11y",st.b("a11y",false));
  root.put("accent",st.i("accent",0));root.put("accent2",st.i("accent2",0));
  root.put("bgsharp",st.i("bgsharp",st.i("bgop",55)));
  root.put("popupBlur",Theme.clampPopupBlur(st.i("popupBlur",70))); // 1.75
  root.put("menuStyle",st.s("menuStyle","pinterest"));root.put(ButtonColors.KEY,st.s(ButtonColors.KEY,ButtonColors.FUNDO));root.put("folderStyle",st.s("folderStyle","quadrada"));root.put("boardStyle",st.s("boardStyle","quadrada"));root.put("thumbLayout",st.s("thumbLayout","pinterest"));root.put("coverScale",st.i("coverScale",100));root.put("thumbScale",st.i("thumbScale",100));root.put("folderSort",st.s("folderSort",""));root.put("imgSort",st.s("imgSort",""));root.put("buttonScale",st.i("buttonScale",100));root.put("iconScale",st.i("iconScale",100));root.put("textScale",st.i("textScale",100));
  root.put("studying",new JSONArray(st.list("studying")));
  root.put("palette",new JSONArray(st.list("palette")));
  root.put("trash",new JSONArray(total?st.list("trash"):new ArrayList<>()));
  JSONObject mediaMap=new JSONObject();
  for(String k:new String[]{"cover","profile","bgphoto","paletteImage","homeLower"}){
   // 1.89: caminho original (antes nome-base, que colidia com
   // imagem homonima de pasta e restaurava o arquivo errado).
   String path=st.s(k,"");if(!path.isEmpty())mediaMap.put(k,path);}
  root.put("mediaMap",mediaMap);root.put("homeLowerSource",st.s("homeLowerSource",""));
  // 1.51: gradiente da inferior (formato/intensidade/quatro lados)
  com.victor.victorcria.novo.home.LowerGradientConfig lgc=
   com.victor.victorcria.novo.home.LowerGradientConfig.fromStore(st);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_FORMAT,lgc.format);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_INTENSITY,lgc.intensity);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_TOP,lgc.top);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_BOTTOM,lgc.bottom);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_LEFT,lgc.left);
  root.put(com.victor.victorcria.novo.home.LowerGradientConfig.K_RIGHT,lgc.right);
  root.put("folders",new JSONArray(st.list("folders")));
  root.put("boards",new JSONArray(st.list("boards")));
  root.put("sites",new JSONArray(st.list("sites")));
  root.put("fonts",new JSONArray(st.list("fonts"))); // fontes externas instaladas
  root.put("history",new JSONArray(st.list("history")));
  root.put("favLessons",new JSONArray(st.list("favLessons")));
  root.put("lessonsAppPkg",st.s("lessonsAppPkg",""));root.put("lessonsAppLabel",st.s("lessonsAppLabel",""));root.put("lessonsPt",st.b("lessonsPt",true)); // 1.76
  root.put("savedPalettes",new JSONArray(st.list("savedPalettes")));
  root.put("materials",new JSONArray(st.list("materials")));
  root.put("booksInternalReader",st.b("booksInternalReader",false));
  for(String ak:Motion.SPEED_KEYS)root.put(ak,st.i(ak,100)); // velocidades
  root.put("breakMins",st.i("breakMins",0));root.put("colorHue",st.i("colorHue",0));
  root.put("colorMode",st.s("colorMode",""));root.put("menuStyleV135",st.b("menuStyleV135",false));
  // 1.70 planilha: transicao, paleta do app, foto de perfil,
  // organizacao de Sites/Livros e paleta gerada em Cores
  for(String k:new String[]{"animTransitionStyle","appPaletteColors","appPaletteName","profileShape","sitesLayout","booksLayout","themePaletteName","themePaletteSource","themePaletteAt"})
   root.put(k,st.s(k,""));
  root.put("sitesLayout172",st.b("sitesLayout172",false));
  root.put("profileSize",st.i("profileSize",100));
  root.put("profileBorderHue",st.i("profileBorderHue",-1));
  root.put("profileBorderWidth",st.i("profileBorderWidth",0));
  root.put("themePalette",new JSONArray(st.list("themePalette")));
  JSONObject siteNames=new JSONObject();
  for(Map.Entry<String,?> e:st.p.getAll().entrySet())
   if(e.getKey().startsWith("sitename:")&&e.getValue() instanceof String)
    siteNames.put(e.getKey().substring(9),e.getValue());
  root.put("siteNames",siteNames);
  JSONArray fontSites=new JSONArray();
  for(Map.Entry<String,?> e:st.p.getAll().entrySet())
   if(e.getKey().startsWith("fontsite:")
    &&Boolean.TRUE.equals(e.getValue()))
    fontSites.put(e.getKey().substring(9));
  root.put("fontSites",fontSites);
  // 1.89: pasta/prancheta vazia criada de proposito (marca
  // folderKeep/boardKeep) — sem a marca a limpeza da importacao
  // apagava a vazia restaurada.
  JSONArray folderKeep=new JSONArray(),boardKeep=new JSONArray();
  for(String f:st.list("folders"))
   if(st.b("folderKeep:"+f,false))folderKeep.put(f);
  for(String b:st.list("boards"))
   if(st.b("boardKeep:"+b,false))boardKeep.put(b);
  root.put("folderKeep",folderKeep);root.put("boardKeep",boardKeep);
  // 1.89: bloqueio de anuncios por site e pagina onde parou
  // em cada livro (chaves dinamicas, como siteNames).
  JSONObject adblock=new JSONObject(),pdfPages=new JSONObject();
  for(Map.Entry<String,?> e:st.p.getAll().entrySet()){
   if(e.getKey().startsWith("adblock:")
    &&e.getValue() instanceof Boolean)
    adblock.put(e.getKey().substring(8),e.getValue());
   if(e.getKey().startsWith("pdfpage:")
    &&e.getValue() instanceof Integer)
    pdfPages.put(e.getKey().substring(8),e.getValue());}
  root.put("adblock",adblock);root.put("pdfPages",pdfPages);
  JSONObject imgs=new JSONObject();
  if(total){for(String f:st.list("folders"))imgs.put(f,new JSONArray(st.list("imgs:"+f)));
   for(String b:st.list("boards"))imgs.put("board:"+b,new JSONArray(st.list("board:"+b)));}
  root.put("images",imgs);
  JSONObject boardMeta=new JSONObject();
  for(String b:total?st.list("boards"):new ArrayList<String>()){JSONObject m=new JSONObject();
   JSONArray pos=new JSONArray();
   for(int i=0;i<st.list("board:"+b).size();i++)
    pos.put(st.s("boardpos:"+b+":"+i,""));
   m.put("pos",pos);m.put("cam",st.s("boardcam:"+b,""));
   m.put("conn",new JSONArray(st.list("boardconn:"+b)));
   m.put("ids",new JSONArray(st.list("boardids:"+b)));
   // 1.89: orientacao, selecionada e tempo de estudo da
   // prancheta (total + por dia) tambem sao dados dela.
   m.put("orient",st.i("boardorient:"+b,0));
   m.put("sel",st.s("boardsel:"+b,""));
   JSONObject times=new JSONObject();
   for(Map.Entry<String,?> e:st.p.getAll().entrySet()){
    String k=e.getKey(),pre="boardtime:"+b;
    if((k.equals(pre)||k.startsWith(pre+":"))
     &&e.getValue() instanceof Integer)
     times.put(k.substring(pre.length()),e.getValue());}
   m.put("times",times);
   boardMeta.put(b,m);}
  root.put("boardMeta",boardMeta);
  JSONObject notes=new JSONObject(); // notas das imagens (prancheta)
  for(Map.Entry<String,?> e:st.p.getAll().entrySet()){
   if(e.getKey().startsWith("note:")&&e.getValue() instanceof String
    &&!((String)e.getValue()).isEmpty())
    // 1.89: chave e o caminho inteiro; por nome-base, nota de
    // duas imagens homonimas colidia e uma sobrescrevia a outra.
    notes.put(e.getKey().substring(5),e.getValue());}
  root.put("notes",notes);
  List<String[]> toWrite=new ArrayList<>();
  if(total){Set<String> done=new HashSet<>();
   List<String> all=new ArrayList<>();
   for(String f:st.list("folders"))all.addAll(st.list("imgs:"+f));
   for(String b:st.list("boards"))all.addAll(st.list("board:"+b));
   for(String[] fe:com.victor.victorcria.novo.themes.Fonts.installed(st))
    all.add(new File(st.dir("fonts"),fe[1]).getAbsolutePath());
   all.add(st.s("cover",""));all.add(st.s("profile",""));all.add(st.s("bgphoto",""));all.add(st.s("paletteImage",""));all.add(st.s("homeLower",""));
   // 1.89: arquivo da lixeira e imagem com nota tambem viajam
   // (antes a lixeira era exportada sem o arquivo e nem era
   // importada: restaurar perdia a lixeira inteira).
   for(String line:st.list("trash")){
    String[] a=line.split("\t",-1);if(a.length>0)all.add(a[0]);}
   for(Map.Entry<String,?> e:st.p.getAll().entrySet())
    if(e.getKey().startsWith("note:")
     &&e.getValue() instanceof String
     &&!((String)e.getValue()).isEmpty())
     all.add(e.getKey().substring(5));
   // 1.89: entrada unica por arquivo. Duas imagens com o mesmo
   // nome-base (foto.jpg em pastas diferentes) derrubavam a
   // exportacao inteira com ZipException duplicate entry.
   // mediaEntries mapeia caminho original -> entrada no zip;
   // backup antigo nao tem o mapa e importa pelo nome-base.
   JSONObject mediaEntries=new JSONObject();
   Set<String> usedNames=new HashSet<>();int dup=0;
   for(String p:all){if(p==null||p.isEmpty()||!done.add(p))continue;
    File f=new File(p);if(!f.exists())continue;
    String name=f.getName();
    if(!usedNames.add(name)){dup++;name=dup+"-"+name;usedNames.add(name);}
    mediaEntries.put(p,"media/"+name);
    toWrite.add(new String[]{p,"media/"+name});}
   root.put("mediaEntries",mediaEntries);}
  // Indice depois do mapa de midia, antes dos arquivos.
  z.putNextEntry(new ZipEntry("victor-cria.json"));
  z.write(root.toString().getBytes("UTF-8"));z.closeEntry();
  if(total){
   for(String[] tw:toWrite){File f=new File(tw[0]);
    z.putNextEntry(new ZipEntry(tw[1]));
    FileInputStream in=new FileInputStream(f);byte[]buf=new byte[8192];int n;
    while((n=in.read(buf))>0)z.write(buf,0,n);in.close();z.closeEntry();}}
  z.close();if(os!=null)os.close();
 }
 public static java.io.File exportToCache(Host h,boolean total)throws Exception{
  java.io.File f=new java.io.File(h.activity().getCacheDir(),
   "victor-cria-backup-"+(total?"total":"parcial")+".zip");
  exportZip(h,Uri.fromFile(f),total);return f;}
 /** 1.62: importacao em STREAMING. Antes o zip inteiro era lido
  *  para um mapa de byte[] em memoria (ate o teto de 768MB) —
  *  backup gigante podia derrubar por falta de memoria. Agora
  *  cada entrada e extraida em fluxo para um arquivo temporario
  *  na area de preparo (cache), com os mesmos tetos anti
  *  zip-bomb/traversal, e quem usa copia do arquivo em fluxo.
  *  A area e apagada ao fim da importacao (sucesso ou erro). */
 static class Staged{
  final Map<String,File> map=new LinkedHashMap<>();
  File dir;
  void cleanup(){
   if(dir==null)return;
   File[] fs=dir.listFiles();
   if(fs!=null)for(File f:fs)f.delete();
   dir.delete();dir=null;map.clear();}
 }
 static Staged readZip(Host h,Uri src)throws Exception{
  InputStream is=h.activity().getContentResolver().openInputStream(src);
  if(is==null)throw new IOException("Não consegui abrir o arquivo");
  // Preparo orfao de importacao interrompida (processo morto no
  // meio) nao acumula no cache.
  File[] stale=h.activity().getCacheDir().listFiles(
   (d,n)->n.startsWith("backup-import-"));
  if(stale!=null)for(File d:stale){
   File[] fs=d.listFiles();if(fs!=null)for(File f:fs)f.delete();
   d.delete();}
  Staged st=new Staged();
  st.dir=new File(h.activity().getCacheDir(),
   "backup-import-"+System.nanoTime());
  if(!st.dir.mkdirs()){try{is.close();}catch(Exception ignored){}
   throw new IOException("Sem espaço para preparar a importação");}
  ZipInputStream z=new ZipInputStream(is);
  long totalBytes=0;int count=0;
  try{ZipEntry e;
   while((e=z.getNextEntry())!=null){if(e.isDirectory())continue;
    if(++count>20000)throw new IOException("Backup com itens demais");
    String name=e.getName().replace("\\","/");
    if(name.contains("../")||name.startsWith("/"))continue;
    // Nome no disco e so o indice: entrada nenhuma escolhe caminho.
    File out=new File(st.dir,count+".bin");
    long item=0;
    try(FileOutputStream o=new FileOutputStream(out)){
     byte[]buf=new byte[32768];int n;
     while((n=z.read(buf))>0){item+=n;totalBytes+=n;
      if(item>200L*1024*1024)throw new IOException("Item grande demais no backup");
      if(totalBytes>768L*1024*1024)throw new IOException("Backup grande demais");
      o.write(buf,0,n);}}
    st.map.put(name,out);}
  }catch(Exception ex){st.cleanup();throw ex;}
  finally{try{z.close();}catch(Exception ignored){}
   try{is.close();}catch(Exception ignored){}}
  return st;
 }
 /** JSON do backup: unico item lido inteiro (e texto de listas,
  *  nao midia), com teto proprio bem abaixo do total. */
 static byte[] readJson(File f)throws Exception{
  if(f==null)return null;
  if(f.length()>64L*1024*1024)
   throw new IOException("Índice do backup grande demais");
  try(FileInputStream in=new FileInputStream(f);
      ByteArrayOutputStream b=new ByteArrayOutputStream()){
   byte[]buf=new byte[32768];int n;
   while((n=in.read(buf))>0)b.write(buf,0,n);
   return b.toByteArray();}}
 static void copyFile(File from,File to)throws Exception{
  try(FileInputStream in=new FileInputStream(from);
      FileOutputStream o=new FileOutputStream(to)){
   byte[]buf=new byte[32768];int n;
   while((n=in.read(buf))>0)o.write(buf,0,n);}}
 static String safeBase(String name){
  String base=new File(name==null?"":name).getName();
  return base.replaceAll("[^A-Za-z0-9._-]","_");}
 static final Map<String,String> mediaCache=new HashMap<>();
 // 1.89: mapa caminho original -> entrada no zip (backup novo);
 // backup antigo nao tem e cai no nome-base de sempre.
 static JSONObject currentMediaEntries=null;
 static String saveByOriginalPath(Host h,Map<String,File> map,String path){
  if(path==null||path.isEmpty())return null;
  if(currentMediaEntries!=null&&currentMediaEntries.has(path)){
   String saved=saveMedia(h,map,currentMediaEntries.optString(path));
   if(saved!=null)return saved;}
  return saveMedia(h,map,"media/"+new File(path).getName());}
 static String saveMedia(Host h,Map<String,File> map,String entry){
  if(entry==null||entry.isEmpty())return null;
  String key=null;File data=map.get(entry);
  if(data!=null)key=entry;
  if(data==null){ // tenta por nome do arquivo em qualquer pasta do zip
   String base=new File(entry).getName();
   for(String k:map.keySet())if(k.endsWith("/"+base)||k.equals(base)){data=map.get(k);key=k;break;}}
  if(data==null||!data.exists())return null;
  String cached=mediaCache.get(key);
  if(cached!=null&&new File(cached).exists())return cached;
  try{
   // 1.89: nome deterministico (entrada+conteudo). Antes era
   // imp<nanoTime>: importar o mesmo backup de novo duplicava
   // todas as imagens com caminho novo. Mesmo arquivo do mesmo
   // backup volta p/ o mesmo caminho e a mescla nao duplica;
   // entradas diferentes com conteudo igual ficam separadas.
   String name="imp"+sha256(key,data)+".img";
   File f=new File(h.store().dir("images"),name);
   if(!f.exists()||f.length()!=data.length()){
    File tmp=new File(h.store().dir("images"),name+".tmp");
    copyFile(data,tmp); // fluxo arquivo->arquivo, sem byte[] da midia
    if(f.exists())f.delete();
    if(!tmp.renameTo(f)){tmp.delete();return null;}}
   mediaCache.put(key,f.getAbsolutePath());return f.getAbsolutePath();}
  catch(Exception e){return null;}
 }
 static String sha256(String seed,File data)throws Exception{
  java.security.MessageDigest md=
   java.security.MessageDigest.getInstance("SHA-256");
  md.update(seed.getBytes("UTF-8"));md.update((byte)0);
  try(FileInputStream in=new FileInputStream(data)){
   byte[]buf=new byte[32768];int n;
   while((n=in.read(buf))>0)md.update(buf,0,n);}
  StringBuilder b=new StringBuilder();
  for(byte x:md.digest())b.append(String.format("%02x",x));
  return b.substring(0,32);}
 /** Acha a mídia de um imageId do VICTOR CRIA mesmo fora das pastas:
  *  procura images/<id>.* ou qualquer entrada com esse nome-base. */
 static String saveByImageId(Host h,Map<String,File> map,String imageId){
  if(imageId==null||imageId.isEmpty())return null;
  for(String k:map.keySet()){
   String base=new File(k).getName();
   int dot=base.lastIndexOf('.');
   String stem=dot>0?base.substring(0,dot):base;
   if(stem.equals(imageId))return saveMedia(h,map,k);}
  return null;
 }
 public static String importProprio(Host h,Uri src)throws Exception{
  mediaCache.clear();
  Staged staged=readZip(h,src);
  try{return importProprioStaged(h,staged.map);}
  finally{staged.cleanup();}
 }
 static String importProprioStaged(Host h,Map<String,File> map)throws Exception{
  byte[] j=readJson(map.get("victor-cria.json"));
  if(j==null)j=readJson(map.get("drawing-v.json"));
  if(j==null)throw new IOException("Não é backup VICTOR CRIA");
  JSONObject r=new JSONObject(new String(j,"UTF-8"));Store st=h.store();
  currentMediaEntries=r.optJSONObject("mediaEntries");
  st.putS("name",r.optString("name",st.s("name","Victor Oliveira")));
  st.putS("focus",r.optString("focus",""));st.putS("goal",r.optString("goal",""));
  // 1.89: assinaturas/prompt/ordenacao que ja eram exportados
  // (ou nem isso) e nao voltavam na restauracao.
  for(String k:new String[]{"paletteSavedSig",
    "themePaletteExtractedSig","homeLowerAiPrompt"})
   if(!r.optString(k).isEmpty())st.putS(k,r.optString(k));
  if(r.has("booksDesc"))st.putB("booksDesc",r.optBoolean("booksDesc"));
  if(r.has(com.victor.victorcria.novo.home.LowerGradientConfig.K_FITTED))
   st.putI(com.victor.victorcria.novo.home.LowerGradientConfig.K_FITTED,
    r.optInt(com.victor.victorcria.novo.home.LowerGradientConfig.K_FITTED));
  if(r.has("dark"))st.putB("dark",r.optBoolean("dark"));
  if(r.has("a11y"))st.putB("a11y",r.optBoolean("a11y"));
  if(r.optInt("accent",0)!=0)st.putI("accent",r.optInt("accent"));
  if(r.optInt("accent2",0)!=0)st.putI("accent2",r.optInt("accent2"));
  if(r.has("bgsharp")){st.putI("bgsharp",r.optInt("bgsharp",55));st.putI("bgop",r.optInt("bgsharp",55));}
  if(r.has("popupBlur"))st.putI("popupBlur",Theme.clampPopupBlur(r.optInt("popupBlur",70)));
  // 1.76 app das aulas: so entra pacote valido; backup antigo ou
  // vazio mantem a escolha atual (mescla, nao apaga).
  if(com.victor.victorcria.novo.extras.LessonLauncher.validPkg(r.optString("lessonsAppPkg"))){
   st.putS("lessonsAppPkg",r.optString("lessonsAppPkg"));
   st.putS("lessonsAppLabel",com.victor.victorcria.novo.extras.LessonLauncher.validLabel(r.optString("lessonsAppLabel")));}
  if(r.has("lessonsPt"))st.putB("lessonsPt",r.optBoolean("lessonsPt",true));
  if(!r.optString("menuStyle").isEmpty())st.putS("menuStyle",r.optString("menuStyle"));
  if(r.has(ButtonColors.KEY))st.putS(ButtonColors.KEY,ButtonColors.valid(r.optString(ButtonColors.KEY)));
  for(String fk:new String[]{"folderStyle","boardStyle","thumbLayout","folderSort","imgSort","animTransitionStyle","appPaletteColors","appPaletteName","profileShape","sitesLayout","booksLayout","themePaletteName","themePaletteSource","themePaletteAt"})
   if(!r.optString(fk).isEmpty())st.putS(fk,r.optString(fk));
  if(r.has("sitesLayout172"))st.putB("sitesLayout172",r.optBoolean("sitesLayout172"));
  for(String sk:new String[]{"buttonScale","iconScale","textScale","coverScale","thumbScale"})if(r.has(sk))st.putI(sk,Theme.clampScale(r.optInt(sk,100)));
  if(!r.optString("font").isEmpty())st.putS("font",r.optString("font"));
  if(!r.optString("booksTree").isEmpty())st.putS("booksTree",r.optString("booksTree"));
  for(String lk:new String[]{"studying","palette","history","favLessons","savedPalettes","materials","themePalette"}){
   List<String> cur=st.list(lk);
   for(String x:toList(r.optJSONArray(lk)))if(!cur.contains(x))cur.add(x);
   st.list(lk,cur);}
  JSONObject mm=r.optJSONObject("mediaMap");
  if(mm!=null)for(String k:new String[]{"cover","profile","bgphoto","paletteImage","homeLower"}){
    if(!mm.has(k))continue;
    String mv=mm.optString(k);
    String saved=mv.contains("/")
     ?saveByOriginalPath(h,map,mv)
     :saveMedia(h,map,"media/"+safeBase(mv));
    if(saved!=null)st.putS(k,saved);}
  if(mm!=null&&mm.has("homeLower")&&!r.optString("homeLowerSource").isEmpty())st.putS("homeLowerSource",r.optString("homeLowerSource"));
  // 1.51: gradiente da inferior volta com clamp (backup velho sem
  // as chaves mantem o ajuste atual).
  if(r.has(com.victor.victorcria.novo.home.LowerGradientConfig.K_FORMAT))
   st.putS(com.victor.victorcria.novo.home.LowerGradientConfig.K_FORMAT,
    com.victor.victorcria.novo.home.LowerGradientConfig.validFormat(
     r.optString(com.victor.victorcria.novo.home.LowerGradientConfig.K_FORMAT)));
  if(r.has(com.victor.victorcria.novo.home.LowerGradientConfig.K_INTENSITY))
   st.putI(com.victor.victorcria.novo.home.LowerGradientConfig.K_INTENSITY,
    com.victor.victorcria.novo.home.LowerGradientConfig.clampIntensity(
     r.optInt(com.victor.victorcria.novo.home.LowerGradientConfig.K_INTENSITY,100)));
  for(String gk:new String[]{com.victor.victorcria.novo.home.LowerGradientConfig.K_TOP,
    com.victor.victorcria.novo.home.LowerGradientConfig.K_BOTTOM,
    com.victor.victorcria.novo.home.LowerGradientConfig.K_LEFT,
    com.victor.victorcria.novo.home.LowerGradientConfig.K_RIGHT})
   if(r.has(gk))st.putI(gk,
    com.victor.victorcria.novo.home.LowerGradientConfig.clampSide(r.optInt(gk,0)));
  JSONObject sn=r.optJSONObject("siteNames");
  if(sn!=null){Iterator<String> si=sn.keys();
   while(si.hasNext()){String k=si.next();st.putS("sitename:"+k,sn.optString(k));}}
  for(String u:toList(r.optJSONArray("fontSites")))
   st.putB("fontsite:"+u,true);
  // 1.89: marcas de vazia intencional + adblock/pdfpage.
  for(String f:toList(r.optJSONArray("folderKeep")))
   st.putB("folderKeep:"+f,true);
  for(String b:toList(r.optJSONArray("boardKeep")))
   st.putB("boardKeep:"+b,true);
  JSONObject adb=r.optJSONObject("adblock");
  if(adb!=null){Iterator<String> ai=adb.keys();
   while(ai.hasNext()){String k=ai.next();
    st.putB("adblock:"+k,adb.optBoolean(k,true));}}
  JSONObject pdfp=r.optJSONObject("pdfPages");
  if(pdfp!=null){Iterator<String> pi=pdfp.keys();
   while(pi.hasNext()){String k=pi.next();
    st.putI("pdfpage:"+k,Math.max(0,pdfp.optInt(k)));}}
  if(r.has("breakMins"))st.putI("breakMins",r.optInt("breakMins"));
  if(r.has("colorHue"))st.putI("colorHue",r.optInt("colorHue"));
  if(!r.optString("colorMode").isEmpty())st.putS("colorMode",r.optString("colorMode"));
  if(r.has("menuStyleV135"))st.putB("menuStyleV135",r.optBoolean("menuStyleV135"));
  if(r.has("booksInternalReader"))st.putB("booksInternalReader",r.optBoolean("booksInternalReader"));
  for(String ak:Motion.SPEED_KEYS)if(r.has(ak))st.putI(ak,Motion.clampSpeed(r.optInt(ak,100)));
  if(r.has("profileSize"))st.putI("profileSize",Math.max(70,Math.min(140,r.optInt("profileSize",100))));
  if(r.has("profileBorderHue"))st.putI("profileBorderHue",Math.max(-1,Math.min(359,r.optInt("profileBorderHue",-1))));
  if(r.has("profileBorderWidth"))st.putI("profileBorderWidth",Math.max(0,Math.min(28,r.optInt("profileBorderWidth",0))));
  Motion.configure(st);
  // mescla, nunca apaga o existente em silencio
  List<String> folders=new ArrayList<>(st.list("folders"));
  for(String f:toList(r.optJSONArray("folders")))if(!folders.contains(f))folders.add(f);
  st.list("folders",folders);
  List<String> boardsM=new ArrayList<>(st.list("boards"));
  for(String b:toList(r.optJSONArray("boards")))if(!boardsM.contains(b))boardsM.add(b);
  st.list("boards",boardsM);
  // fontes externas: mescla sem apagar; arquivo volta p/ files/fonts
  List<String> fontsM=new ArrayList<>(st.list("fonts"));
  for(String fe:toList(r.optJSONArray("fonts"))){int i=fe.lastIndexOf('|');if(i<=0)continue;
   String fname=safeBase(fe.substring(i+1));
   // 1.89: entrada certa mesmo se imagem homonima colidiu
   File fd=null;
   if(currentMediaEntries!=null){
    Iterator<String> mi=currentMediaEntries.keys();
    while(mi.hasNext()){String orig=mi.next();
     if(orig.endsWith("/fonts/"+fname)){
      fd=map.get(currentMediaEntries.optString(orig));break;}}}
   if(fd==null)fd=map.get("media/"+fname);
   File ff=new File(st.dir("fonts"),fname);
   if(fd==null&&!ff.exists())continue; // parcial sem arquivo e sem fonte local
   if(fd!=null&&!ff.exists()){try{copyFile(fd,ff);}catch(Exception ignored){}}
   if(ff.exists()&&!fontsM.contains(fe))fontsM.add(fe);}
  st.list("fonts",fontsM);
  List<String> sitesM=new ArrayList<>(st.list("sites"));
  for(String s:toList(r.optJSONArray("sites")))if(!sitesM.contains(s))sitesM.add(s);
  st.list("sites",sitesM);
  JSONObject imgs=r.optJSONObject("images");int n=0;
  if(imgs!=null){Iterator<String> it=imgs.keys();
   while(it.hasNext()){String k=it.next();
    String key=k.startsWith("board:")?k:"imgs:"+k;
    List<String> out=new ArrayList<>(st.list(key));
    for(String p:toList(imgs.optJSONArray(k))){String s=saveByOriginalPath(h,map,p);
     if(s!=null&&!out.contains(s)){out.add(s);n++;}}
    st.list(key,out);}}
  JSONObject bm=r.optJSONObject("boardMeta");
  if(bm!=null){Iterator<String> it=bm.keys();
   while(it.hasNext()){String b=it.next();JSONObject m=bm.optJSONObject(b);if(m==null)continue;
    // Prancheta existente com itens: nao sobrescrever posicoes/conexoes
    // (desalinharia das imagens mescladas).
    if(!st.list("boardids:"+b).isEmpty()&&st.list("board:"+b).size()!=toList(m.optJSONArray("ids")).size())continue;
    JSONArray pos=m.optJSONArray("pos");
    if(pos!=null)for(int i=0;i<pos.length();i++)
     if(!pos.optString(i).isEmpty())st.putS("boardpos:"+b+":"+i,pos.optString(i));
    if(!m.optString("cam").isEmpty())st.putS("boardcam:"+b,m.optString("cam"));
    st.list("boardconn:"+b,toList(m.optJSONArray("conn")));
    st.list("boardids:"+b,toList(m.optJSONArray("ids")));
    // 1.89: orientacao/selecionada/tempo de estudo.
    if(m.has("orient"))st.putI("boardorient:"+b,
     Math.max(0,Math.min(3,m.optInt("orient"))));
    String sel=m.optString("sel","");
    if(!sel.isEmpty()){String saved=saveByOriginalPath(h,map,sel);
     if(saved!=null)st.putS("boardsel:"+b,saved);}
    JSONObject times=m.optJSONObject("times");
    if(times!=null){Iterator<String> ti=times.keys();
     while(ti.hasNext()){String suf=ti.next();
      String key="boardtime:"+b+suf;
      // mescla sem regredir: fica o maior tempo conhecido
      st.putI(key,Math.max(st.i(key,0),
       Math.max(0,times.optInt(suf))));}}}}
  JSONObject notes=r.optJSONObject("notes");
  if(notes!=null){Iterator<String> ni=notes.keys();
   while(ni.hasNext()){String fname=ni.next();
    // 1.89: chave nova e caminho inteiro; antiga, nome-base.
    String saved=fname.contains("/")
     ?saveByOriginalPath(h,map,fname)
     :saveMedia(h,map,"media/"+fname);
    if(saved!=null&&st.s("note:"+saved,"").isEmpty())
     st.putS("note:"+saved,notes.optString(fname));}}
  // 1.89: lixeira volta (arquivo + quando + origem), mesclando
  // sem duplicar. Backup parcial/antigo sem arquivo: linha sem
  // midia nao entra (nada de entrada fantasma).
  List<String> trashM=new ArrayList<>(st.list("trash"));
  for(String line:toList(r.optJSONArray("trash"))){
   String[] a=line.split("\t",-1);if(a.length==0)continue;
   String saved=saveByOriginalPath(h,map,a[0]);
   if(saved==null)continue;
   String merged=saved+"\t"+(a.length>1?a[1]:"")
    +"\t"+(a.length>2?a[2]:"");
   boolean dup=false;
   for(String x:trashM){String[] xa=x.split("\t",-1);
    if(xa.length>0&&xa[0].equals(saved))dup=true;}
   if(!dup)trashM.add(merged);}
  st.list("trash",trashM);
  currentMediaEntries=null;
  PhantomItems.cleanAll(st,true);
  return st.list("folders").size()+" pastas, "+n+" imagens importadas";
 }
 /** Compatível VICTOR CRIA: zip com data.json + images/<file>.
  *  Formato real: topics[].images[]={id,file}; boards[].items[]=
  *  {id,imageId,x,y,w,h} (imageId aponta p/ a imagem da pasta),
  *  boards[]={name,scale,tx,ty,connections[{from,to}]}. */
 public static String importVictorCria(Host h,Uri src)throws Exception{
  mediaCache.clear();
  Staged staged=readZip(h,src);
  try{return importVictorCriaStaged(h,staged.map);}
  finally{staged.cleanup();}
 }
 /** 4.0: migracao automatica dos dados do VICTOR CRIA antigo
  *  (mesmo pacote, instalacao por cima): le data.json + images/
  *  + fotos do perfil direto do filesDir, sem apagar o original
  *  (fica como reserva) e uma unica vez (marca migrated40). */
 public static boolean needsLocalMigration(Host h){
  Store st=h.store();
  if(st.b("migrated40",false))return false;
  File data=new File(h.activity().getFilesDir(),"data.json");
  return data.exists()&&data.length()>2;}
 public static String migrateLocalVictor(Host h)throws Exception{
  File base=h.activity().getFilesDir();
  Map<String,File> map=new HashMap<>();
  map.put("data.json",new File(base,"data.json"));
  for(String n:new String[]{"profile-cover.img","profile-photo.img",
    "theme-photo.img"}){
   File f=new File(base,n);if(f.exists())map.put(n,f);}
  File imgs=new File(base,"images");
  File[] fs=imgs.listFiles();
  if(fs!=null)for(File f:fs)if(f.isFile())map.put("images/"+f.getName(),f);
  mediaCache.clear();
  String r=importVictorCriaStaged(h,map);
  h.store().putB("migrated40",true);
  return r;}
 static String importVictorCriaStaged(Host h,Map<String,File> map)throws Exception{
  byte[] j=readJson(map.get("data.json"));
  if(j==null)for(String k:map.keySet())
   if(k.endsWith("data.json")){j=readJson(map.get(k));break;}
  if(j==null)throw new IOException("Não achei data.json do VICTOR CRIA");
  JSONObject r=new JSONObject(new String(j,"UTF-8"));Store st=h.store();
  JSONObject prof=r.optJSONObject("profile");
  if(prof!=null){st.putS("name",prof.optString("name",st.s("name","Victor Oliveira")));
   st.putS("focus",prof.optString("focus",""));}
  String cover=saveMedia(h,map,"profile-cover.img");if(cover!=null)st.putS("cover",cover);
  String photo=saveMedia(h,map,"profile-photo.img");if(photo!=null)st.putS("profile",photo);
  String theme=saveMedia(h,map,"theme-photo.img");if(theme!=null)st.putS("bgphoto",theme);
  // sites
  List<String> sites=new ArrayList<>(st.list("sites"));
  collectUrls(r.optJSONArray("socialLinks"),sites);collectUrls(r.optJSONArray("sites"),sites);
  st.list("sites",sites);
  // pastas (topics): id da imagem -> caminho salvo (a prancheta usa o id)
  Map<String,String> byImageId=new HashMap<>();
  List<String> folders=new ArrayList<>(st.list("folders"));int imgCount=0,folderCount=0;
  JSONArray topics=r.optJSONArray("topics");
  if(topics!=null)for(int i=0;i<topics.length();i++){JSONObject tp=topics.optJSONObject(i);if(tp==null)continue;
   String name=tp.optString("name",tp.optString("title","Pasta "+(i+1)));
   if(!folders.contains(name))folders.add(name);folderCount++;
   List<String> out=new ArrayList<>(st.list("imgs:"+name));
   JSONArray arr=tp.optJSONArray("images");if(arr==null)arr=tp.optJSONArray("items");
   if(arr!=null)for(int k=0;k<arr.length();k++){Object o=arr.opt(k);
    String id="",file="";
    if(o instanceof JSONObject){JSONObject io=(JSONObject)o;
     id=io.optString("id","");
     file=io.optString("file",io.optString("path",io.optString("uri","")));}
    else if(o!=null)file=o.toString();
    String saved=null;
    if(!file.isEmpty())saved=saveMedia(h,map,"images/"+new File(file).getName());
    if(saved==null&&!file.isEmpty())saved=saveMedia(h,map,file);
    if(saved==null&&!id.isEmpty())saved=saveByImageId(h,map,id);
    if(saved!=null){if(!out.contains(saved)){out.add(saved);imgCount++;}
     if(!id.isEmpty())byImageId.put(id,saved);
     if(o instanceof JSONObject){String nt=((JSONObject)o).optString("note","");
      if(!nt.isEmpty()&&st.s("note:"+saved,"").isEmpty())
       st.putS("note:"+saved,nt);}}}
   st.list("imgs:"+name,out);}
  st.list("folders",folders);
  // pranchetas: item.imageId -> imagem; posição x,y,w,h; câmera; conexões
  List<String> boards=new ArrayList<>(st.list("boards"));int boardCount=0,boardImgs=0;
  JSONArray bs=r.optJSONArray("boards");
  if(bs!=null)for(int i=0;i<bs.length();i++){JSONObject b=bs.optJSONObject(i);if(b==null)continue;
   String name=b.optString("name",b.optString("title","Prancheta "+(i+1)));
   // não sobrescreve prancheta existente com itens: agrega com sufixo
   if(boards.contains(name)&&!st.list("board:"+name).isEmpty()){
    String base=name;int n=2;
    while(boards.contains(name)){name=base+" (VICTOR CRIA"+(n>2?" "+n:"")+")";n++;}}
   if(!boards.contains(name))boards.add(name);boardCount++;
   List<String> out=new ArrayList<>();List<String> ids=new ArrayList<>();
   JSONArray items=b.optJSONArray("items");
   if(items!=null)for(int k=0;k<items.length()&&out.size()<800;k++){
    JSONObject io=items.optJSONObject(k);if(io==null)continue;
    String imageId=io.optString("imageId","");
    String file=io.optString("file",io.optString("path",io.optString("image","")));
    String saved=byImageId.get(imageId);
    if(saved==null&&!file.isEmpty())saved=saveMedia(h,map,"images/"+new File(file).getName());
    if(saved==null)saved=saveByImageId(h,map,imageId);
    if(saved==null)continue;
    int idx=out.size();out.add(saved);boardImgs++;
    ids.add(io.optString("id","item"+idx));
    st.putS("boardpos:"+name+":"+idx,
     io.optDouble("x",40)+","+io.optDouble("y",120)+","
     +io.optDouble("w",320)+","+io.optDouble("h",320));}
   st.list("board:"+name,out);
   st.list("boardids:"+name,ids);
   st.putS("boardcam:"+name,
    b.optDouble("scale",1)+","+b.optDouble("tx",0)+","+b.optDouble("ty",0));
   List<String> conn=new ArrayList<>();
   JSONArray cs=b.optJSONArray("connections");
   if(cs!=null)for(int k=0;k<cs.length();k++){JSONObject co=cs.optJSONObject(k);
    if(co==null)continue;
    String from=co.optString("from",""),to=co.optString("to","");
    if(ids.contains(from)&&ids.contains(to))conn.add(from+">"+to);}
   st.list("boardconn:"+name,conn);}
  st.list("boards",boards);
  // 4.0: o que o import antigo nao trazia — pasta de livros,
  // paletas salvas e estudando agora (funcoes do VICTOR CRIA).
  String booksUri=r.optString("booksFolderUri","");
  if(!booksUri.isEmpty()&&st.s("booksTree","").isEmpty())
   st.putS("booksTree",booksUri);
  JSONArray pals=r.optJSONArray("palettes");
  if(pals!=null){List<String> sp=new ArrayList<>(st.list("savedPalettes"));
   for(int i=0;i<pals.length();i++){JSONObject po=pals.optJSONObject(i);
    if(po==null)continue;JSONArray cols=po.optJSONArray("colors");
    if(cols==null||cols.length()==0)continue;
    StringBuilder cb=new StringBuilder();
    for(int k=0;k<cols.length();k++){String hx=cols.optString(k,"");
     if(hx.isEmpty())continue;if(cb.length()>0)cb.append(",");
     cb.append(hx.startsWith("#")?hx:"#"+hx);}
    if(cb.length()==0)continue;
    String entry=po.optString("name","Paleta").replace("\t"," ")
     +"\t"+cb;
    if(!sp.contains(entry))sp.add(entry);}
   st.list("savedPalettes",sp);}
  if(prof!=null){JSONArray si=prof.optJSONArray("studyItems");
   if(si!=null&&st.list("studying").isEmpty()){
    List<String> studying=new ArrayList<>();
    String[] lv={"baixa","média","alta"};
    for(int i=0;i<si.length();i++){JSONObject so=si.optJSONObject(i);
     if(so==null)continue;String title=so.optString("title","").trim();
     if(title.isEmpty())continue;
     int pr=Math.max(0,Math.min(2,so.optInt("priority",1)));
     studying.add(title+" — "+lv[pr]);}
    if(!studying.isEmpty())st.list("studying",studying);}}
  PhantomItems.cleanAll(st,true);
  return "VICTOR CRIA: "+folderCount+" pastas, "+boardCount+" pranchetas ("
   +boardImgs+" imagens nas pranchetas), "+imgCount+" imagens, "
   +sites.size()+" sites";
 }
 static void collectUrls(JSONArray a,List<String> out){
  if(a==null)return;for(int i=0;i<a.length();i++){Object o=a.opt(i);String u=null;
   if(o instanceof JSONObject){JSONObject jo=(JSONObject)o;
    u=jo.optString("url",jo.optString("link",jo.optString("href","")));}
   else if(o!=null)u=o.toString();
   if(u!=null&&u.startsWith("http")&&!out.contains(u))out.add(u);}}
 static List<String> toList(JSONArray a){List<String> o=new ArrayList<>();
  if(a!=null)for(int i=0;i<a.length();i++){String v=a.optString(i);if(v!=null&&!v.equals("null"))o.add(v);}return o;}
}
