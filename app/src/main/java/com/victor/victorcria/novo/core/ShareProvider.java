package com.victor.victorcria.novo.core;
import android.content.*;import android.database.*;import android.net.*;import android.os.*;
import java.io.*;
/** Compartilha o zip de backup e imagens do cache sem androidx/FileProvider.
 *  So o basename da URI vale: "..%2Fshared_prefs%2F..." nao escapa das
 *  pastas permitidas (cache e files/images), conferido pelo caminho
 *  canonico antes de abrir. */
public class ShareProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 static String baseName(Uri u){
  String name=u==null?null:u.getLastPathSegment();
  if(name==null)return "";
  // basename puro, sem separador nem travessia
  name=name.replace('\\','/');
  int slash=name.lastIndexOf('/');
  if(slash>=0)name=name.substring(slash+1);
  if(name.equals(".")||name.equals(".."))return "";
  return name;}
 File file(Uri u){
  String name=baseName(u);
  Context c=getContext();
  if(c==null||name.isEmpty())return new File(name);
  File f=inside(c.getCacheDir(),name);
  if(f!=null&&f.exists())return f;
  f=inside(new File(c.getFilesDir(),"images"),name);
  if(f!=null&&f.exists())return f;
  File fallback=inside(c.getCacheDir(),name);
  return fallback!=null?fallback:new File(c.getCacheDir(),"_");}
 static File inside(File dir,String name){
  try{
   File f=new File(dir,name);
   String base=dir.getCanonicalPath();
   String path=f.getCanonicalPath();
   // so filho direto da pasta permitida, nunca fora dela
   return path.startsWith(base+File.separator)?f:null;
  }catch(IOException e){return null;}}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){
  MatrixCursor c=new MatrixCursor(new String[]{"_display_name","_size"});
  File f=file(u);c.addRow(new Object[]{f.getName(),f.length()});return c;}
 public String getType(Uri u){
  String n=baseName(u).toLowerCase();
  if(n.endsWith(".zip"))return "application/zip";
  if(n.endsWith(".png"))return "image/png";
  if(n.endsWith(".gif"))return "image/gif";
  if(n.endsWith(".webp"))return "image/webp";
  return "image/jpeg";}
 public Uri insert(Uri u,ContentValues v){return null;}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(mode!=null&&(mode.contains("w")||mode.contains("t")))
   throw new FileNotFoundException("somente leitura");
  return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);}
}
