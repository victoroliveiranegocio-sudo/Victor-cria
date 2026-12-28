package com.victor.victorcria.novo.core;
import android.content.*;import android.net.Uri;import android.provider.DocumentsContract;
import java.io.*;import java.util.function.Consumer;
/** Pasta do aparelho escolhida pelo usuario (SAF): galeria, FONTES
 *  na memoria interna ou qualquer pasta que ele apontar. O app nao
 *  pede permissao ampla de armazenamento — escreve so na pasta que
 *  ele escolheu no seletor do sistema, com permissao persistida. */
public final class DeviceFolders{
 private DeviceFolders(){}
 private static Consumer<Uri> pending;
 /** Abre o seletor de pasta do sistema (initial ex.: primary:Pictures,
  *  primary:Download, primary:FONTES) e entrega a Uri escolhida. */
 public static void choose(Host h,String initial,Consumer<Uri> cb){
  pending=cb;h.pickFolderTree(45,initial);}
 public static void deliver(Uri tree){
  Consumer<Uri> cb=pending;pending=null;
  if(cb!=null&&tree!=null)cb.accept(tree);}
 public static String sanitizeName(String raw,String fallback){
  String n=raw==null?"":raw.replaceAll("[\\\\/:*?\"<>|\\n\\r\\t]"," ")
   .replaceAll("\\s+"," ").trim();
  if(n.isEmpty()||n.equals(".")||n.equals(".."))n=fallback;
  return n.length()>80?n.substring(0,80):n;}
 /** Segmento de pasta seguro p/ RELATIVE_PATH (sem .. nem barra). */
 public static String sanitizeSegment(String raw,String fallback){
  return sanitizeName(raw==null?"":raw.replace("/"," "),fallback);}
 public static boolean writeFile(Context c,Uri tree,File src,
   String mime,String displayName){
  if(src==null||!src.exists())return false;
  try(InputStream in=new FileInputStream(src)){
   return writeStream(c,tree,in,mime,displayName);}
  catch(Exception e){return false;}}
 public static boolean writeBytes(Context c,Uri tree,byte[] data,
   String mime,String displayName){
  if(data==null)return false;
  return writeStream(c,tree,new ByteArrayInputStream(data),mime,displayName);}
 static boolean writeStream(Context c,Uri tree,InputStream in,
   String mime,String displayName){
  try{
   Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,
    DocumentsContract.getTreeDocumentId(tree));
   Uri doc=DocumentsContract.createDocument(c.getContentResolver(),
    parent,mime==null?"application/octet-stream":mime,
    sanitizeName(displayName,"arquivo"));
   if(doc==null)return false;
   try(OutputStream out=c.getContentResolver().openOutputStream(doc)){
    if(out==null)return false;
    byte[] buf=new byte[65536];int n;
    while((n=in.read(buf))>0)out.write(buf,0,n);
    out.flush();}
   return true;
  }catch(Exception e){return false;}}
}
