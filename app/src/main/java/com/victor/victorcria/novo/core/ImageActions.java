package com.victor.victorcria.novo.core;
import android.app.*;import android.content.*;import android.graphics.*;import android.media.ExifInterface;
import android.net.*;import android.os.*;import android.provider.*;import android.view.*;import android.widget.*;
import java.io.*;import java.text.*;import java.util.*;
/** Menu de tocar e segurar numa imagem, onde ela estiver (pasta, mosaico,
 *  visualizador, prancheta, capa, foto de perfil, paleta):
 *  gerar paleta da imagem (1.88), renomear, girar, deletar para a
 *  lixeira, deletar definitivamente, adicionar a prancheta e enviar
 *  para a galeria do aparelho. Este menu e o caminho unico do gesto
 *  de segurar imagem no app inteiro: opcao nova aqui vale TOTAL em
 *  todo lugar onde o gesto aparece, sem remover opcao existente.
 *  A origem (imgs:<pasta>, board:<prancheta> ou chave simples como cover)
 *  diz de onde a imagem sai ao deletar; o arquivo so vai para a lixeira
 *  quando nenhuma outra referencia a ele resta no app — e a referencia
 *  so sai depois que o arquivo foi movido com sucesso. */
public final class ImageActions{
 private ImageActions(){}
 public static final String[] OPTIONS={"Notas","Gerar paleta da imagem","Renomear","Girar","Deletar para a lixeira",
  "Deletar definitivamente","Adicionar à prancheta","Enviar para a galeria do aparelho","Compartilhar","Editar em outro app"};
 static final String[] SIMPLE_KEYS={"cover","profile","bgphoto","paletteImage","homeLower"};

 /** Liga o menu ao segurar na view da imagem. afterChange roda apos
  *  qualquer acao que muda a imagem (padrao: reconstruir a tela no lugar). */
 public static void attach(Host h,View v,String path,String origin){
  attach(h,v,path,origin,null);
 }
 public static void attach(Host h,View v,String path,String origin,Runnable afterChange){
  if(v==null||path==null||path.isEmpty())return;
  v.setLongClickable(true);
  v.setOnLongClickListener(x->{
   x.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   show(h,path,origin,afterChange);return true;});
 }
 public static void show(Host h,String path,String origin){
  show(h,path,origin,null);}
 public static void show(Host h,String path,String origin,Runnable afterChange){
  if(path==null||path.isEmpty())return;
  final String org=normalizeOrigin(h.store(),origin);
  Runnable after=afterChange!=null?afterChange:h::rebuild;
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle(baseName(path))
   .setItems(OPTIONS,(d,w)->{
    switch(w){
     case 0:notes(h,path);break;
     // 1.88: gera a paleta DESTA imagem e abre a pagina nova com
     // cores+misturas dela, sem alterar imagem nem pasta de origem.
     case 1:h.openImagePalette(path);break;
     case 2:rename(h,path,after);break;
     case 3:rotate(h,path,after);break;
     case 4:toTrash(h,path,org,after,false);break;
     case 5:confirmDeleteForever(h,path,after);break;
     case 6:addToBoard(h,path);break;
     case 7:sendToGallery(h,path);break;
     case 8:shareOutside(h,path);break;
     case 9:editOutside(h,path);break;
    }}));
 }
 /** Origem crua ("Referências") vira imgs:/board: se for pasta/prancheta
  *  existente; chave simples conhecida fica como esta. */
 static String normalizeOrigin(Store st,String origin){
  if(origin==null||origin.isEmpty()
   ||origin.startsWith("imgs:")||origin.startsWith("board:"))return origin;
  for(String k:SIMPLE_KEYS)if(k.equals(origin))return origin;
  if(st.list("folders").contains(origin))return "imgs:"+origin;
  if(st.list("boards").contains(origin))return "board:"+origin;
  return origin;}

 // ---------- notas (por imagem, como no VICTOR CRIA) ----------
 public static void notes(Host h,String path){
  if(path==null||path.isEmpty())return;
  EditText e=new EditText(h.activity());
  e.setHint("Escreva suas notas sobre esta imagem…");
  e.setText(h.store().s("note:"+path,""));
  e.setMinLines(4);e.setGravity(Gravity.TOP);
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Notas — "+baseName(path)).setView(e)
   .setPositiveButton("Salvar",(d,w)->{
    h.store().putS("note:"+path,e.getText().toString());
    h.toast("Notas salvas");})
   .setNegativeButton("Fechar",null));
 }
 // ---------- renomear ----------
 static void rename(Host h,String path,Runnable after){
  File f=new File(path);
  if(!f.exists()){h.toast("Imagem não encontrada");return;}
  String ext=extension(f.getName());
  EditText e=new EditText(h.activity());
  e.setText(baseName(path));e.setSelectAllOnFocus(true);
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle("Renomear")
   .setView(e)
   .setPositiveButton("Renomear",(d,w)->{
    // \n separa as listas e \t separa os campos da lixeira: fora do nome
    String name=e.getText().toString()
     .replaceAll("[\\\\/:*?\"<>|\\n\\r\\t]"," ").trim();
    if(name.isEmpty()){h.toast("Nome vazio");return;}
    File target=new File(f.getParentFile(),name+ext);
    int n=2;
    while(target.exists()&&!target.getAbsolutePath().equals(path))
     target=new File(f.getParentFile(),name+" ("+(n++)+")"+ext);
    if(target.getAbsolutePath().equals(path))return;
    if(!f.renameTo(target)){h.toast("Não consegui renomear");return;}
    replaceInPrefs(h.store(),path,target.getAbsolutePath());
    h.toast("Renomeada para "+target.getName());
    after.run();})
   .setNegativeButton("Cancelar",null));
 }

 // ---------- girar ----------
 static void rotate(Host h,String path,Runnable after){
  String mime=mimeOf(path);
  if("image/gif".equals(mime)){h.toast("GIF animado não gira (perderia a animação)");return;}
  if(!"image/jpeg".equals(mime)&&!"image/png".equals(mime)
   &&!"image/webp".equals(mime)){
   h.toast("Este formato não gira no app");return;}
  h.toast("Girando…");
  com.victor.victorcria.novo.core.ActionNet.io(null,()->{
   boolean ok=rotateFile(path,mime);if(ok)ImageLoader.invalidate(path);
   h.activity().runOnUiThread(()->{
    h.toast(ok?"Imagem girada":"Não consegui girar");
    if(ok)after.run();});
  });
 }
 /** Gira 90° no sentido horario SEM estourar memoria e sem perder a
  *  orientacao EXIF: JPEG so troca a etiqueta EXIF numa copia
  *  temporaria (sem recomprimir, qualidade intacta); PNG/WebP decodifica
  *  com amostragem (teto de dimensao/pixels, retry menor se faltar
  *  memoria) aplicando EXIF + 90°. A troca pelo original e atomica
  *  (rename no mesmo diretorio); se algo falha, o original fica. */
 static boolean rotateFile(String path,String mime){
  File orig=new File(path);
  if(!orig.exists())return false;
  if("image/jpeg".equals(mime)&&rotateJpegExif(orig))return true;
  // JPEG sem EXIF gravavel cai aqui; PNG/WebP sempre.
  BitmapFactory.Options bounds=new BitmapFactory.Options();
  bounds.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(path,bounds);
  if(bounds.outWidth<=0||bounds.outHeight<=0)return false;
  int sample=1;
  while(bounds.outWidth/sample>4096||bounds.outHeight/sample>4096
   ||(long)(bounds.outWidth/sample)*(bounds.outHeight/sample)>12_000_000L)
   sample*=2;
  for(int attempt=0;attempt<4;attempt++,sample*=2){
   Bitmap src=null,out=null;
   try{
    BitmapFactory.Options o=new BitmapFactory.Options();
    o.inSampleSize=sample;
    src=BitmapFactory.decodeFile(path,o);
    if(src==null)return false;
    Matrix m=exifMatrix(path);
    m.postRotate(90);
    out=Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);
    Bitmap.CompressFormat fmt="image/png".equals(mime)?Bitmap.CompressFormat.PNG
     :"image/webp".equals(mime)?Bitmap.CompressFormat.WEBP:Bitmap.CompressFormat.JPEG;
    return writeAtomically(orig,out,fmt);
   }catch(OutOfMemoryError e){
    // tenta de novo decodificando menor em vez de derrubar o app
   }catch(Exception e){
    return false;
   }finally{
    if(out!=null&&out!=src)out.recycle();
    if(src!=null)src.recycle();
   }
  }
  return false;
 }
 /** JPEG: copia p/ temporario, gira so a etiqueta de orientacao e
  *  troca atomicamente. false = nao deu (quem chama tenta bitmap). */
 static boolean rotateJpegExif(File orig){
  File tmp=tmpSibling(orig);
  try{
   if(!copyFile(orig,tmp))return false;
   ExifInterface ex=new ExifInterface(tmp.getAbsolutePath());
   int ori=ex.getAttributeInt(ExifInterface.TAG_ORIENTATION,
    ExifInterface.ORIENTATION_NORMAL);
   int next;
   switch(ori){
    case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
     next=ExifInterface.ORIENTATION_TRANSVERSE;break;
    case ExifInterface.ORIENTATION_ROTATE_180:
     next=ExifInterface.ORIENTATION_ROTATE_270;break;
    case ExifInterface.ORIENTATION_FLIP_VERTICAL:
     next=ExifInterface.ORIENTATION_TRANSPOSE;break;
    case ExifInterface.ORIENTATION_TRANSPOSE:
     next=ExifInterface.ORIENTATION_FLIP_HORIZONTAL;break;
    case ExifInterface.ORIENTATION_ROTATE_90:
     next=ExifInterface.ORIENTATION_ROTATE_180;break;
    case ExifInterface.ORIENTATION_TRANSVERSE:
     next=ExifInterface.ORIENTATION_FLIP_VERTICAL;break;
    case ExifInterface.ORIENTATION_ROTATE_270:
     next=ExifInterface.ORIENTATION_NORMAL;break;
    default:
     next=ExifInterface.ORIENTATION_ROTATE_90;break;
   }
   ex.setAttribute(ExifInterface.TAG_ORIENTATION,String.valueOf(next));
   ex.saveAttributes();
   if(tmp.length()<=0)return false;
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inJustDecodeBounds=true;
   BitmapFactory.decodeFile(tmp.getAbsolutePath(),o);
   if(o.outWidth<=0||o.outHeight<=0)return false;
   return replaceAtomically(tmp,orig);
  }catch(Exception e){
   return false;
  }finally{
   if(tmp.exists())tmp.delete();
  }
 }
 /** Matriz da orientacao EXIF guardada (rotacao + espelho), p/ o
  *  caminho bitmap nao "desgirar" foto que ja vinha orientada. */
 static Matrix exifMatrix(String path){
  Matrix m=new Matrix();
  try{
   int ori=new ExifInterface(path).getAttributeInt(
    ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);
   switch(ori){
    case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:m.postScale(-1,1);break;
    case ExifInterface.ORIENTATION_ROTATE_180:m.postRotate(180);break;
    case ExifInterface.ORIENTATION_FLIP_VERTICAL:m.postScale(1,-1);break;
    case ExifInterface.ORIENTATION_TRANSPOSE:
     m.postRotate(90);m.postScale(-1,1);break;
    case ExifInterface.ORIENTATION_ROTATE_90:m.postRotate(90);break;
    case ExifInterface.ORIENTATION_TRANSVERSE:
     m.postRotate(270);m.postScale(-1,1);break;
    case ExifInterface.ORIENTATION_ROTATE_270:m.postRotate(270);break;
    default:break;
   }
  }catch(Exception ignored){}
  return m;
 }
 static File tmpSibling(File f){
  return new File(f.getParentFile(),
   f.getName()+".tmp"+System.nanoTime());}
 static boolean copyFile(File from,File to){
  try(InputStream in=new FileInputStream(from);
      FileOutputStream out=new FileOutputStream(to)){
   byte[]buf=new byte[65536];int n;
   while((n=in.read(buf))>0)out.write(buf,0,n);
   out.flush();out.getFD().sync();
   return to.length()==from.length();
  }catch(Exception e){return false;}
 }
 /** Grava o bitmap em temporario irmao, confere e troca atomicamente. */
 static boolean writeAtomically(File orig,Bitmap bmp,Bitmap.CompressFormat fmt){
  File tmp=tmpSibling(orig);
  try{
   try(FileOutputStream fos=new FileOutputStream(tmp)){
    if(!bmp.compress(fmt,95,fos))return false;
    fos.flush();fos.getFD().sync();
   }
   if(tmp.length()<=0)return false;
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inJustDecodeBounds=true;
   BitmapFactory.decodeFile(tmp.getAbsolutePath(),o);
   if(o.outWidth<=0||o.outHeight<=0)return false;
   return replaceAtomically(tmp,orig);
  }catch(Exception e){
   return false;
  }finally{
   if(tmp.exists())tmp.delete();
  }
 }
 /** rename no mesmo diretorio troca o arquivo de uma vez; sem
  *  truncar o original numa copia que pode falhar no meio. */
 static boolean replaceAtomically(File tmp,File orig){
  return tmp.renameTo(orig)&&orig.exists()&&orig.length()>0;
 }

 // ---------- lixeira / deletar ----------
 public static void toTrashPublic(Host h,String path,String origin){
  toTrash(h,path,normalizeOrigin(h.store(),origin),()->{},true);}
 static void toTrash(Host h,String path,String origin,Runnable after,boolean silent){
  Store st=h.store();
  // Ainda usada em outro lugar? So tira daqui, arquivo fica.
  if(referencedElsewhere(st,path,origin)){
   removeOrigin(st,path,origin);
   if(!silent)h.toast("Removida daqui; continua em outro lugar do app");
   after.run();return;
  }
  File f=new File(path);
  if(!f.exists()){
   // arquivo ja sumiu: limpar a referencia e o certo
   removeOrigin(st,path,origin);
   if(!silent)h.toast("Imagem não encontrada; referência removida");
   after.run();return;
  }
  // Move PRIMEIRO; a referencia so sai depois do sucesso. Antes ela
  // saia antes e, se o rename falhasse, a imagem sumia do app com o
  // arquivo orfao e o aviso dizia que tinha ido p/ lixeira.
  File dest=new File(st.dir("trash"),
   System.currentTimeMillis()+"_"+f.getName());
  int n=2;
  while(dest.exists())
   dest=new File(st.dir("trash"),
    System.currentTimeMillis()+"_"+(n++)+"_"+f.getName());
  if(!moveFile(f,dest)){
   if(!silent)h.toast("Não consegui mover para a lixeira");
   return;
  }
  removeOrigin(st,path,origin);
  clearStaleBoardSels(st,path);
  List<String> trash=st.list("trash");
  trash.add(dest.getAbsolutePath()+"\t"+System.currentTimeMillis()+"\t"
   +(origin==null?"":origin)+"\t"+path);
  st.list("trash",trash);
  purgeTrash(st);
  if(!silent)h.toast("Movida para a lixeira (30 dias)");
  after.run();
 }
 /** Move conferindo: rename, ou copia+confere tamanho+apaga origem.
  *  Se a origem nao apaga, desfaz o destino p/ nao duplicar. */
 static boolean moveFile(File from,File to){
  if(from.renameTo(to))return to.exists();
  if(!copyFile(from,to)){to.delete();return false;}
  if(!from.delete()){to.delete();return false;}
  return to.exists();
 }
 static void confirmDeleteForever(Host h,String path,Runnable after){
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Deletar definitivamente?")
   .setMessage("Apaga a imagem de todas as pastas e pranchetas e do aparelho, sem volta.")
   .setPositiveButton("Deletar",(d,w)->{
    File f=new File(path);
    // confere a exclusao: referencia so sai se o arquivo saiu (ou ja
    // nao existia); se nao apagou, nada muda e o aviso diz a verdade.
    if(f.exists()&&!f.delete()&&f.exists()){
     h.toast("Não consegui deletar o arquivo");return;}
    removeEverywhere(h.store(),path);
    h.store().p.edit().remove("note:"+path).apply();
    h.toast("Imagem deletada definitivamente");
    after.run();})
   .setNegativeButton("Cancelar",null));
 }
 /** Tira a imagem da origem onde ela foi segurada. Sem origem conhecida,
  *  tira de todas as listas (pastas/pranchetas) e chaves simples. */
 static void removeOrigin(Store st,String path,String origin){
  if(origin==null||origin.isEmpty()){removeEverywhere(st,path);return;}
  if(origin.startsWith("board:")){
   String board=origin.substring(6);
   List<String> imgs=st.list("board:"+board);
   for(int i=imgs.size()-1;i>=0;i--)
    if(imgs.get(i).equals(path))removeBoardIndex(st,board,i);
   clearBoardSelIf(st,board,path);
  }else if(origin.startsWith("imgs:")){
   List<String> imgs=st.list(origin);
   imgs.removeAll(Collections.singleton(path));
   st.list(origin,imgs);
  }else if(path.equals(st.s(origin,""))){
   st.putS(origin,"");
  }
 }
 static void removeEverywhere(Store st,String path){
  for(String folder:st.list("folders")){
   List<String> imgs=st.list("imgs:"+folder);
   if(imgs.removeAll(Collections.singleton(path)))st.list("imgs:"+folder,imgs);
  }
  for(String board:st.list("boards")){
   List<String> imgs=st.list("board:"+board);
   for(int i=imgs.size()-1;i>=0;i--)
    if(imgs.get(i).equals(path))removeBoardIndex(st,board,i);
   clearBoardSelIf(st,board,path);
  }
  for(String key:SIMPLE_KEYS)
   if(path.equals(st.s(key,"")))st.putS(key,"");
  // registro da lixeira apontando p/ este caminho nao ressuscita nada
  List<String> trash=st.list("trash"),keep=new ArrayList<>();
  for(String line:trash){
   String[] a=line.split("\t",-1);
   if(a.length>3&&a[3].equals(path))continue;
   keep.add(line);}
  if(keep.size()!=trash.size())st.list("trash",keep);
 }
 /** boardsel guardava o caminho da selecionada: sem limpar, a imagem
  *  "continuava referenciada" e nunca ia p/ lixeira de verdade. */
 static void clearStaleBoardSels(Store st,String path){
  for(String board:st.list("boards"))clearBoardSelIf(st,board,path);
 }
 static void clearBoardSelIf(Store st,String board,String path){
  if(path.equals(st.s("boardsel:"+board,""))
   &&!st.list("board:"+board).contains(path))
   st.putS("boardsel:"+board,"");
 }
 /** Remove item da prancheta deslocando posicoes/ids dos seguintes. */
 static void removeBoardIndex(Store st,String board,int idx){
  List<String> imgs=st.list("board:"+board);
  if(idx<0||idx>=imgs.size())return;
  String removed=imgs.remove(idx);st.list("board:"+board,imgs);
  List<String> ids=st.list("boardids:"+board);
  if(idx<ids.size()){ids.remove(idx);st.list("boardids:"+board,ids);}
  for(int i=idx;i<imgs.size();i++)
   st.putS("boardpos:"+board+":"+i,st.s("boardpos:"+board+":"+(i+1),""));
  st.p.edit().remove("boardpos:"+board+":"+imgs.size()).apply();
  clearBoardSelIf(st,board,removed);
 }
 /** Referencia viva fora da origem? Compara campo exato (linha da
  *  lista ou valor inteiro), nao substring: "img1.jpg" nao casa com
  *  "img1.jpg.bak" nem com nota que cita o caminho. Lixeira e a
  *  assinatura da paleta sao registro, nao uso. */
 static boolean referencedElsewhere(Store st,String path,String origin){
  if(origin==null||origin.isEmpty())return false; // sai de tudo
  String skipKey=origin.startsWith("imgs:")||origin.startsWith("board:")
   ?origin:origin;
  String skipSel=origin.startsWith("board:")
   ?"boardsel:"+origin.substring(6):null;
  for(Map.Entry<String,?> e:st.p.getAll().entrySet()){
   String k=e.getKey();
   // boardsel/note sao ponteiro/registro, nao uso da imagem
   if(k.equals("trash")||k.equals("paletteSavedSig")
    ||k.startsWith("boardsel:")||k.startsWith("note:")
    ||k.equals(skipKey)||k.equals(skipSel))continue;
   if(e.getValue() instanceof String
    &&valueReferences((String)e.getValue(),path))return true;
  }
  return false;
 }
 static boolean valueReferences(String value,String path){
  if(value.equals(path))return true;
  for(String line:value.split("\n"))if(line.equals(path))return true;
  return false;
 }
 /** Renomear troca o caminho onde ele e campo exato (valor, linha da
  *  lista, campo da lixeira ou sufixo de chave note:<caminho>), sem
  *  mexer em caminho parecido que so contem o antigo como trecho. */
 static void replaceInPrefs(Store st,String oldPath,String newPath){
  SharedPreferences.Editor ed=st.p.edit();
  for(Map.Entry<String,?> e:st.p.getAll().entrySet()){
   if(!(e.getValue() instanceof String))continue;
   String value=(String)e.getValue();
   String replaced=replacePathFields(value,oldPath,newPath);
   String key=e.getKey();
   String newKey=key;
   if(key.equals(oldPath))newKey=newPath;
   else if(key.endsWith(":"+oldPath))
    newKey=key.substring(0,key.length()-oldPath.length())+newPath;
   if(!newKey.equals(key)){
    ed.putString(newKey,replaced);ed.remove(key);
   }else if(!replaced.equals(value)){
    ed.putString(key,replaced);
   }
  }
  ed.apply();
 }
 static String replacePathFields(String value,String oldPath,String newPath){
  if(value.equals(oldPath))return newPath;
  String[] lines=value.split("\n",-1);
  boolean changed=false;
  for(int i=0;i<lines.length;i++){
   if(lines[i].equals(oldPath)){lines[i]=newPath;changed=true;continue;}
   String[] fields=lines[i].split("\t",-1);
   for(int j=0;j<fields.length;j++)
    if(fields[j].equals(oldPath)){fields[j]=newPath;changed=true;}
   if(changed)lines[i]=join(fields,"\t");
  }
  return changed?join(lines,"\n"):value;
 }
 static String join(String[] parts,String sep){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<parts.length;i++){if(i>0)b.append(sep);b.append(parts[i]);}
  return b.toString();
 }
 static void purgeTrash(Store st){
  long limit=System.currentTimeMillis()-30L*24*60*60*1000;
  List<String> trash=st.list("trash"),keep=new ArrayList<>();
  for(String line:trash){
   String[] a=line.split("\t",-1);
   long when=0;try{when=Long.parseLong(a[1]);}catch(Exception ignored){}
   if(when>0&&when<limit&&a.length>0){
    File f=new File(a[0]);
    // so sai do registro se apagou de verdade (ou ja nao existe)
    if(f.exists()&&!f.delete()&&f.exists())keep.add(line);
   }else keep.add(line);
  }
  if(keep.size()!=trash.size())st.list("trash",keep);
 }
 /** Lixeira (Perfil): tocar restaura para a origem; esvaziar apaga tudo. */
 public static void showTrash(Host h){
  Store st=h.store();purgeTrash(st);
  List<String> trash=st.list("trash");
  if(trash.isEmpty()){h.toast("Lixeira vazia");return;}
  SimpleDateFormat fmt=new SimpleDateFormat("dd/MM HH:mm",new Locale("pt","BR"));
  String[] labels=new String[trash.size()];
  for(int i=0;i<trash.size();i++){
   String[] a=trash.get(i).split("\t",-1);
   long when=0;try{when=Long.parseLong(a[1]);}catch(Exception ignored){}
   labels[i]=baseName(a.length>3?a[3]:a[0])+"  •  "+fmt.format(new Date(when));
  }
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Lixeira (30 dias) — toque para restaurar")
   .setItems(labels,(d,w)->restore(h,trash.get(w)))
   .setPositiveButton("Esvaziar",(d,w)->{
    List<String> keep=new ArrayList<>();
    for(String line:st.list("trash")){
     String[] a=line.split("\t",-1);
     File f=a.length>0?new File(a[0]):null;
     if(f!=null&&f.exists()&&!f.delete()&&f.exists())keep.add(line);}
    st.list("trash",keep);
    h.toast(keep.isEmpty()?"Lixeira esvaziada"
     :"Não consegui apagar "+keep.size()+" item(ns)");
    h.rebuild();})
   .setNegativeButton("Fechar",null));
 }
 /** Restaura garantindo destino vivo: pasta/prancheta que sumiu e
  *  recriada na lista; prancheta cheia ou chave simples ocupada cai
  *  p/ Referências — nunca arquivo restaurado sem referencia no app. */
 static void restore(Host h,String line){
  Store st=h.store();
  String[] a=line.split("\t",-1);
  if(a.length==0||a[0].isEmpty()){h.toast("Item da lixeira inválido");return;}
  File src=new File(a[0]);
  if(!src.exists()){h.toast("Arquivo da lixeira não encontrado");return;}
  String origin=a.length>2?a[2]:"";
  String original=a.length>3?a[3]:"";
  String name=original.isEmpty()?src.getName():new File(original).getName();
  File dir=st.dir("images");
  File dest=new File(dir,name);
  int n=2;
  while(dest.exists())dest=new File(dir,
   baseName(name)+" ("+(n++)+")"+extension(name));
  if(!moveFile(src,dest)){h.toast("Não consegui restaurar");return;}
  String path=dest.getAbsolutePath();
  String where=placeRestored(st,path,origin);
  List<String> trash=st.list("trash");trash.remove(line);st.list("trash",trash);
  h.toast("Imagem restaurada"+(where.isEmpty()?"":" para "+where));
  h.rebuild();
 }
 /** Coloca a restaurada na origem (recriando o destino se preciso) e
  *  diz onde ela ficou; "" quando foi p/ origem simples (capa etc.). */
 static String placeRestored(Store st,String path,String origin){
  if(origin.startsWith("imgs:")){
   String folder=origin.substring(5);
   ensureFolder(st,folder);
   addToList(st,"imgs:"+folder,path);
   return folder;
  }
  if(origin.startsWith("board:")){
   String board=origin.substring(6);
   List<String> imgs=st.list("board:"+board);
   if(imgs.size()<800){
    ensureBoard(st,board);
    if(!imgs.contains(path)){imgs.add(path);st.list("board:"+board,imgs);}
    return board;
   }
   // prancheta cheia: nao perde a imagem, vai p/ Referências
   ensureFolder(st,"Referências");
   addToList(st,"imgs:Referências",path);
   return "Referências (prancheta cheia)";
  }
  if(!origin.isEmpty()){
   String current=st.s(origin,"");
   if(current.isEmpty()||!new File(current).exists()){
    st.putS(origin,path);return "";}
   ensureFolder(st,"Referências");
   addToList(st,"imgs:Referências",path);
   return "Referências";
  }
  ensureFolder(st,"Referências");
  addToList(st,"imgs:Referências",path);
  return "Referências";
 }
 static void ensureFolder(Store st,String folder){
  if(folder==null||folder.isEmpty())return;
  List<String> folders=st.list("folders");
  if(!folders.contains(folder)){folders.add(folder);st.list("folders",folders);}
 }
 static void ensureBoard(Store st,String board){
  if(board==null||board.isEmpty())return;
  List<String> boards=st.list("boards");
  if(!boards.contains(board)){boards.add(board);st.list("boards",boards);}
 }
 static void addToList(Store st,String key,String path){
  List<String> imgs=st.list(key);
  if(!imgs.contains(path)){imgs.add(path);st.list(key,imgs);}
 }

 // ---------- adicionar a prancheta ----------
 static void addToBoard(Host h,String path){
  Store st=h.store();
  List<String> boards=st.list("boards");
  if(boards.isEmpty())boards.add("Prancheta 1"); // virtual ate escolher
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Adicionar à prancheta")
   .setItems(boards.toArray(new String[0]),(d,w)->{
    String board=boards.get(w);
    ensureBoard(st,board);
    List<String> imgs=st.list("board:"+board);
    if(imgs.size()>=800){h.toast("Prancheta cheia (800 imagens)");return;}
    imgs.add(path);st.list("board:"+board,imgs);
    h.toast("Adicionada à "+board);})
   .setNegativeButton("Cancelar",null));
 }

 static Uri shareUri(String path){
  return Uri.parse("content://com.victor.victorcria.novo.fileprovider/"
   +Uri.encode(new File(path).getName()));}
 static void shareOutside(Host h,String path){
  try{Intent i=new Intent(Intent.ACTION_SEND);
   i.setType(mimeOf(path));i.putExtra(Intent.EXTRA_STREAM,shareUri(path));
   i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   h.activity().startActivity(Intent.createChooser(i,"Compartilhar imagem"));
  }catch(Exception e){h.toast("Nenhum app para compartilhar");}}
 static void editOutside(Host h,String path){
  try{Intent i=new Intent(Intent.ACTION_EDIT);
   i.setDataAndType(shareUri(path),mimeOf(path));
   i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   h.activity().startActivity(Intent.createChooser(i,"Editar em outro app"));
  }catch(Exception e){h.toast("Nenhum editor de imagem encontrado");}}
 // ---------- enviar para a galeria ----------
 static void sendToGallery(Host h,String path){
  File f=new File(path);
  if(!f.exists()){h.toast("Imagem não encontrada");return;}
  com.victor.victorcria.novo.core.ActionNet.io(null,()->{
   boolean ok=exportToGalleryFolder(h.activity(),f,"Pictures/VICTOR CRIA");
   h.activity().runOnUiThread(()->
    h.toast(ok?"Enviada para a galeria (Pictures/VICTOR CRIA)":"Não consegui enviar para a galeria"));
  });
 }
 /** Exporta p/ pasta da galeria (Pictures/<pasta>) na qualidade
  *  original do arquivo, nome unico p/ lote nao sobrescrever. */
 public static boolean exportToGalleryFolder(Context c,File f,
   String relativeFolder){
  if(f==null||!f.exists())return false;
  String mime=mimeOf(f.getAbsolutePath());
  String name=DeviceFolders.sanitizeName(baseName(f.getName()),"imagem")
   +"-"+System.nanoTime()+extForMime(mime);
  String rel="Pictures/VICTOR CRIA";
  if(relativeFolder!=null&&!relativeFolder.trim().isEmpty()){
   StringBuilder b=new StringBuilder();
   for(String seg:relativeFolder.split("/")){
    seg=DeviceFolders.sanitizeSegment(seg,"");
    if(seg.isEmpty()||seg.equals(".."))continue;
    if(b.length()>0)b.append("/");b.append(seg);}
   if(b.length()>0)rel=b.toString();
   if(!rel.startsWith("Pictures/")&&!rel.equals("Pictures"))
    rel="Pictures/"+rel;}
  try{
   if(Build.VERSION.SDK_INT>=29){
    ContentValues v=new ContentValues();
    v.put(MediaStore.Images.Media.DISPLAY_NAME,name);
    v.put(MediaStore.Images.Media.MIME_TYPE,mime);
    v.put(MediaStore.Images.Media.RELATIVE_PATH,rel);
    v.put(MediaStore.Images.Media.IS_PENDING,1);
    Uri uri=c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
    if(uri==null)return false;
    try(InputStream in=new FileInputStream(f);
        OutputStream out=c.getContentResolver().openOutputStream(uri)){
     if(out==null)return false;
     byte[]buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
    }
    v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);
    c.getContentResolver().update(uri,v,null,null);
    return true;
   }
   return MediaStore.Images.Media.insertImage(c.getContentResolver(),
    f.getAbsolutePath(),baseName(f.getName()),"VICTOR CRIA")!=null;
  }catch(Exception e){return false;}
 }

 // ---------- util ----------
 public static String baseName(String path){
  String name=new File(path).getName();
  int dot=name.lastIndexOf('.');
  return dot>0?name.substring(0,dot):name;
 }
 static String extension(String name){
  int dot=name.lastIndexOf('.');
  return dot>0?name.substring(dot):"";
 }
 public static String mimeOf(String path){
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(path,o);
  return o.outMimeType==null?"image/jpeg":o.outMimeType;
 }
 public static String extForMime(String mime){
  switch(mime){
   case "image/png":return ".png";
   case "image/webp":return ".webp";
   case "image/gif":return ".gif";
   default:return ".jpg";
  }
 }
}
