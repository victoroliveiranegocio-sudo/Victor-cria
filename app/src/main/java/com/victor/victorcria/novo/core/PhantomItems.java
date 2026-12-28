package com.victor.victorcria.novo.core;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import java.io.File;
import java.util.*;
/** Itens invisiveis (1.66): referencias a imagem que nao existe/nao
 *  decodifica viravam miniatura vazia na pasta (print Paletas do
 *  usuario: 5 imagens, 2 espacos vazios), pasta/prancheta vazia
 *  gerada sozinha (Prancheta 1 ao abrir a lista, Referencias ao
 *  abrir importar, Paletas ao abrir a rota) e listas orfas.
 *  Limpeza unica, na raiz, valendo p/ itens atuais e futuros:
 *  - imagem so fica se o arquivo existe, tem tamanho e decodifica
 *    (decode amostrado conferido, cache por caminho@mtime:tamanho);
 *  - pasta/prancheta com imagens orfas (fora da lista) volta a
 *    aparecer em vez de sumir com as imagens;
 *  - pasta/prancheta vazia so fica se foi criada de proposito
 *    (marca folderKeep/boardKeep); vazia sem marca sai de vez,
 *    com as chaves dela;
 *  - lixeira, sites, estudo, paletas/materiais e chaves simples de
 *    imagem sem arquivo valido saem tambem.
 *  So grava quando algo muda: sem laco de reconstrucao na rede. */
public final class PhantomItems{
 private PhantomItems(){}
 private static final Map<String,Boolean> VALID=
  Collections.synchronizedMap(new LinkedHashMap<String,Boolean>(){
   protected boolean removeEldestEntry(Map.Entry<String,Boolean> e){
    return size()>2048;}});
 /** Arquivo de imagem de verdade? deep=false so existencia/tamanho
  *  (barato, p/ tela); deep=true confere o cabecalho (fundo). */
 public static boolean validImage(String path,boolean deep){
  if(path==null||path.trim().isEmpty())return false;
  File f=new File(path);
  if(!f.isFile()||f.length()<=0)return false;
  if(!deep)return true;
  String key=path+"@"+f.lastModified()+":"+f.length();
  synchronized(VALID){
   Boolean hit=VALID.get(key);if(hit!=null)return hit;}
  // Decode amostrado de verdade: cabecalho ok com arquivo truncado
  // tambem virava miniatura vazia.
  Bitmap bmp=Ui.load(path,64);
  boolean ok=bmp!=null;
  if(bmp!=null)bmp.recycle();
  synchronized(VALID){VALID.put(key,ok);}
  return ok;
 }
 /** Lista de imagens da pasta limpa (sem fantasma/duplicada),
  *  gravando so se mudou. */
 public static List<String> cleanFolderImages(Store st,String folder,
   boolean deep){
  String key="imgs:"+folder;
  List<String> raw=st.list(key),out=new ArrayList<>();
  // 1.89: dedupe com conjunto (contains na lista era O(n^2):
  // pasta de 1000 = ~500 mil comparacoes a cada abertura/busca)
  Set<String> seen=new HashSet<>();
  for(String p:raw)
   if(validImage(p,deep)&&seen.add(p))out.add(p);
  if(!out.equals(raw))st.list(key,out);
  return out;
 }
 /** Prancheta limpa preservando o alinhamento imagens/ids/posicoes/
  *  conexoes/selecao (duplicada de proposito na prancheta fica). */
 public static List<String> cleanBoardImages(Store st,String board,
   boolean deep){
  String key="board:"+board;
  List<String> raw=st.list(key),out=new ArrayList<>();
  List<Integer> kept=new ArrayList<>();
  for(int i=0;i<raw.size();i++)
   if(validImage(raw.get(i),deep)){out.add(raw.get(i));kept.add(i);}
  if(out.size()==raw.size())return out;
  List<String> ids=st.list("boardids:"+board),newIds=new ArrayList<>();
  for(int i:kept)
   newIds.add(i<ids.size()&&!ids.get(i).isEmpty()
    ?ids.get(i):UUID.randomUUID().toString());
  SharedPreferences.Editor ed=st.p.edit();
  for(int n=0;n<kept.size();n++){
   String pos=st.s("boardpos:"+board+":"+kept.get(n),"");
   if(pos.isEmpty())ed.remove("boardpos:"+board+":"+n);
   else ed.putString("boardpos:"+board+":"+n,pos);}
  for(String k:new ArrayList<>(st.p.getAll().keySet()))
   if(k.startsWith("boardpos:"+board+":")){
    String rest=k.substring(("boardpos:"+board+":").length());
    try{if(Integer.parseInt(rest)>=kept.size())ed.remove(k);}
    catch(Exception ignored){ed.remove(k);}}
  String sel=st.s("boardsel:"+board,"");
  if(!sel.isEmpty()&&!out.contains(sel))ed.remove("boardsel:"+board);
  ed.apply();
  st.list(key,out);
  st.list("boardids:"+board,newIds);
  List<String> conn=st.list("boardconn:"+board),newConn=new ArrayList<>();
  for(String c:conn){String[] ab=c.split(">");
   if(ab.length>=2&&newIds.contains(ab[0])&&newIds.contains(ab[1])
    &&!newConn.contains(c))newConn.add(c);}
  if(!newConn.equals(conn))st.list("boardconn:"+board,newConn);
  return out;
 }
 /** Marca prancheta criada de proposito: vazia ela nao e removida
  *  (mesma regra das pastas, folderKeep). */
 public static void keepEmptyBoard(Store st,String name){
  if(name!=null&&!name.trim().isEmpty())
   st.putB("boardKeep:"+name.trim(),true);
 }
 /** Limpeza geral. deep=true roda fora da UI na abertura e depois
  *  de importar backup; as telas chamam deep=false ao abrir. */
 public static void cleanAll(Store st,boolean deep){
  if(st==null)return;
  SharedPreferences.Editor ed=st.p.edit();boolean edUsed=false;
  // GIF mascote descartado (1.66): a chave antiga sai na migracao.
  if(st.p.contains("mascot")){ed.remove("mascot");edUsed=true;}
  // Chaves simples de imagem apontando p/ nada: limpa a referencia.
  for(String k:new String[]{"cover","profile","bgphoto",
      "paletteImage","homeLower"})
   if(!st.s(k,"").isEmpty()&&!validImage(st.s(k,""),deep)){
    ed.remove(k);edUsed=true;
    if(k.equals("homeLower"))ed.remove("homeLowerSource");}
  if(edUsed)ed.apply();
  cleanFolders(st,deep);
  cleanBoards(st,deep);
  cleanLists(st);
 }
 public static void cleanFolders(Store st,boolean deep){
  // Orfas com imagens voltam p/ a lista (nao somem com o conteudo).
  List<String> names=new ArrayList<>();
  for(String f:st.list("folders")){
   String n=f==null?"":f.trim();
   if(!n.isEmpty()&&!names.contains(n))names.add(n);}
  for(String k:new ArrayList<>(st.p.getAll().keySet()))
   if(k.startsWith("imgs:")){
    String n=k.substring(5).trim();
    if(!n.isEmpty()&&!names.contains(n)
     &&!cleanFolderImages(st,n,deep).isEmpty())names.add(n);}
  List<String> keep=new ArrayList<>();
  SharedPreferences.Editor ed=st.p.edit();boolean edUsed=false;
  for(String n:names){
   List<String> imgs=cleanFolderImages(st,n,deep);
   if(!imgs.isEmpty()){
    keep.add(n);
    if(st.p.contains("folderKeep:"+n)){
     ed.remove("folderKeep:"+n);edUsed=true;}
    continue;}
   if(st.b("folderKeep:"+n,false)){keep.add(n);continue;}
   ed.remove("imgs:"+n).remove("folderKeep:"+n)
     .remove("folderRenamedFrom:"+n);edUsed=true;
   if(n.equals(st.s("importFolder","")))ed.remove("importFolder");
  }
  // Chaves de pasta que nao existe mais (vazias ou apelido morto).
  for(String k:new ArrayList<>(st.p.getAll().keySet())){
   if(k.startsWith("imgs:")&&!keep.contains(k.substring(5))){
    ed.remove(k);edUsed=true;}
   else if(k.startsWith("folderKeep:")
    &&!keep.contains(k.substring(11))){
    ed.remove(k);edUsed=true;}
   else if(k.startsWith("folderRenamedFrom:")
    &&!keep.contains(String.valueOf(st.p.getAll().get(k)))){
    ed.remove(k);edUsed=true;}}
  if(edUsed)ed.apply();
  if(!keep.equals(st.list("folders")))st.list("folders",keep);
 }
 public static void cleanBoards(Store st,boolean deep){
  List<String> names=new ArrayList<>();
  for(String b:st.list("boards")){
   String n=b==null?"":b.trim();
   if(!n.isEmpty()&&!names.contains(n))names.add(n);}
  for(String k:new ArrayList<>(st.p.getAll().keySet()))
   if(k.startsWith("board:")&&!k.startsWith("boardpos:")){
    String n=k.substring(6).trim();
    if(!n.isEmpty()&&!names.contains(n)
     &&!cleanBoardImages(st,n,deep).isEmpty())names.add(n);}
  List<String> keep=new ArrayList<>();
  SharedPreferences.Editor ed=st.p.edit();boolean edUsed=false;
  for(String n:names){
   List<String> imgs=cleanBoardImages(st,n,deep);
   if(!imgs.isEmpty()){
    keep.add(n);
    if(st.p.contains("boardKeep:"+n)){
     ed.remove("boardKeep:"+n);edUsed=true;}
    continue;}
   if(st.b("boardKeep:"+n,false)){keep.add(n);continue;}
   // Vazia sem marca: gerada sozinha, sai com todas as chaves.
   for(String k:new ArrayList<>(st.p.getAll().keySet()))
    if(isBoardKey(k,n)){ed.remove(k);edUsed=true;}
   if(n.equals(st.s("importBoard","")))ed.remove("importBoard");
  }
  for(String k:new ArrayList<>(st.p.getAll().keySet())){
   String owner=boardKeyOwner(k);
   if(owner!=null&&!keep.contains(owner)){ed.remove(k);edUsed=true;}
   else if(k.startsWith("boardRenamedFrom:")
    &&!keep.contains(String.valueOf(st.p.getAll().get(k)))){
    ed.remove(k);edUsed=true;}}
  if(edUsed)ed.apply();
  if(!keep.equals(st.list("boards")))st.list("boards",keep);
 }
 static boolean isBoardKey(String k,String n){
  return n.equals(boardKeyOwner(k))
   ||k.equals("boardRenamedFrom:"+n);
 }
 /** Dono de uma chave de prancheta, ou null se nao e de prancheta. */
 static String boardKeyOwner(String k){
  for(String p:new String[]{"board:","boardids:","boardconn:",
      "boardcam:","boardsel:","boardorient:","boardKeep:"})
   if(k.startsWith(p))return k.substring(p.length());
  if(k.startsWith("boardpos:")){
   String rest=k.substring(9);
   int cut=rest.lastIndexOf(':');
   if(cut>0&&rest.substring(cut+1).matches("[0-9]+"))
    return rest.substring(0,cut);}
  if(k.startsWith("boardtime:")){
   String rest=k.substring(10);
   int cut=rest.lastIndexOf(':');
   if(cut>0&&rest.substring(cut+1).matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))
    return rest.substring(0,cut);
   return rest;}
  return null;
 }
 static void cleanLists(Store st){
  // Lixeira: entrada sem arquivo nao restaura nada, sai.
  List<String> trash=st.list("trash"),keepTrash=new ArrayList<>();
  for(String line:trash){
   String[] a=line.split("\t",-1);
   if(a.length>0&&validImage(a[0],false)&&!keepTrash.contains(line))
    keepTrash.add(line);}
  if(!keepTrash.equals(trash))st.list("trash",keepTrash);
  // Sites: so URL http(s) de verdade, sem duplicada.
  List<String> sites=st.list("sites"),keepSites=new ArrayList<>();
  for(String u:sites){
   String s=u==null?"":u.trim();
   if((s.startsWith("http://")||s.startsWith("https://"))
    &&!keepSites.contains(s))keepSites.add(s);}
  if(!keepSites.equals(sites))st.list("sites",keepSites);
  // Estudo/paletas/materiais: linha vazia ou duplicada exata sai.
  for(String key:new String[]{"studying","savedPalettes","materials"}){
   List<String> raw=st.list(key),out=new ArrayList<>();
   for(String x:raw){
    String s=x==null?"":x.trim();
    if(!s.isEmpty()&&!out.contains(x))out.add(x);}
   if(!out.equals(raw))st.list(key,out);}
 }
}
