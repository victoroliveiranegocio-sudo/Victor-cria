package com.victor.victorcria.novo.core;
import android.app.AlertDialog;import android.content.*;
import android.os.Build;import java.io.*;
import java.text.SimpleDateFormat;import java.util.*;
/** Relatorio de falha proprio (1.62, linguagem simples 1.89):
 *  se algo inesperado escapar das contencoes e derrubar o app,
 *  o motivo fica gravado num arquivo pequeno no aparelho, em
 *  palavras simples primeiro (o que aconteceu, quando, versao
 *  e onde quebrou) e o detalhe tecnico depois — texto que ele
 *  pode copiar/compartilhar e mandar. Na proxima abertura o
 *  app mostra o resumo e oferece enviar/copiar/depois. Sem
 *  notificacao, sem rodar em segundo plano, sem enviar nada
 *  sozinho: so sai do aparelho se ele tocar em enviar/copiar.
 *  O handler nunca engole o crash: grava e delega ao sistema. */
public final class CrashReport{
 private CrashReport(){}
 private static boolean installed=false;
 private static boolean shownThisSession=false;
 static File file(Context c){
  File d=new File(c.getFilesDir(),"crash");d.mkdirs();
  return new File(d,"last-crash.txt");}
 public static synchronized void install(Context ctx){
  if(installed)return;installed=true;
  final Context app=ctx.getApplicationContext();
  final Thread.UncaughtExceptionHandler prev=
   Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   try{write(app,thread,error);}catch(Throwable ignored){}
   if(prev!=null)prev.uncaughtException(thread,error);
   else{android.os.Process.killProcess(android.os.Process.myPid());
    System.exit(10);}});
 }
 static void write(Context c,Thread thread,Throwable error)
   throws Exception{
  StringWriter sw=new StringWriter();
  PrintWriter pw=new PrintWriter(sw);
  String when=new SimpleDateFormat(
   "dd/MM/yyyy 'às' HH:mm:ss",Locale.ROOT).format(new Date());
  String version="?";
  try{version=c.getPackageManager()
   .getPackageInfo(c.getPackageName(),0).versionName;}
  catch(Exception ignored){}
  // 1.89: resumo em linguagem simples primeiro — e este texto
  // que ele le, copia e manda; a pilha tecnica vai depois.
  pw.println("VICTOR CRIA — o app fechou sozinho");
  pw.println();
  pw.println("O que aconteceu, em palavras simples:");
  pw.println("O VICTOR CRIA fechou sozinho em "+when
   +", na versão "+version+".");
  pw.println("Motivo: "+plainReason(error)+".");
  String where=plainWhere(error);
  if(!where.isEmpty())pw.println("Onde quebrou: "+where+".");
  pw.println("Suas pastas, pranchetas e dados não foram "
   +"apagados por este relatório.");
  pw.println("Mande este texto para corrigir o erro na raiz.");
  pw.println();
  pw.println("— Detalhe técnico (para a correção) —");
  pw.println("Quando: "+when);
  pw.println("Versão: "+version);
  pw.println("Aparelho: "+Build.MANUFACTURER+" "+Build.MODEL
   +" · Android "+Build.VERSION.RELEASE+" (API "
   +Build.VERSION.SDK_INT+")");
  pw.println("Thread: "+(thread==null?"?":thread.getName()));
  pw.println();
  if(error!=null)error.printStackTrace(pw);
  pw.flush();
  String text=sw.toString();
  if(text.length()>32768)text=text.substring(0,32768)+"\n…(cortado)";
  File f=file(c);
  try(FileOutputStream o=new FileOutputStream(f)){
   o.write(text.getBytes("UTF-8"));}
 }
 /** Motivo em palavras simples, sem nome tecnico cru. */
 static String plainReason(Throwable e){
  if(e==null)return "um erro inesperado";
  String n=e.getClass().getSimpleName();
  String msg=e.getMessage();
  String base;
  switch(n){
   case "NullPointerException":
    base="o app tentou usar algo que não estava lá";break;
   case "OutOfMemoryError":
    base="faltou memória para uma imagem ou tarefa grande";break;
   case "IndexOutOfBoundsException":
   case "ArrayIndexOutOfBoundsException":
    base="o app procurou um item numa posição que não existe";break;
   case "ClassCastException":
    base="um dado guardado estava num formato inesperado";break;
   case "NumberFormatException":
    base="um número guardado estava escrito de um jeito inválido";break;
   case "IllegalStateException":
    base="o app tentou fazer algo fora da hora certa";break;
   case "SecurityException":
    base="o Android negou uma permissão";break;
   case "StackOverflowError":
    base="uma tarefa chamou a si mesma vezes demais";break;
   default:
    base="um erro inesperado ("+n+")";break;}
  if(msg!=null&&!msg.trim().isEmpty()&&msg.length()<=120)
   base+=" — "+msg.trim();
  return base;}
 /** Primeiro ponto do nosso codigo na pilha, legivel. */
 static String plainWhere(Throwable e){
  if(e==null)return "";
  for(StackTraceElement f:e.getStackTrace()){
   String cn=f.getClassName();
   if(cn.startsWith("com.victor.victorcria.novo")){
    String simple=cn.substring(cn.lastIndexOf('.')+1);
    int dollar=simple.indexOf('$');
    if(dollar>0)simple=simple.substring(0,dollar);
    return simple+"."+f.getMethodName()
     +(f.getLineNumber()>0?" (linha "+f.getLineNumber()+")":"");}}
  return "";}
 /** So o resumo simples (ate o detalhe tecnico), p/ a janela
  *  da proxima abertura. Relatorio antigo sem resumo: primeiras
  *  linhas do texto guardado. */
 public static String summary(Context c){
  String text=read(c);
  int cut=text.indexOf("— Detalhe técnico");
  String head=cut>0?text.substring(0,cut).trim():text.trim();
  if(head.length()>700)head=head.substring(0,700)+"…";
  return head;}
 public static boolean has(Context c){
  File f=file(c);return f.exists()&&f.length()>0;}
 public static String read(Context c){
  try(FileInputStream in=new FileInputStream(file(c));
      ByteArrayOutputStream b=new ByteArrayOutputStream()){
   byte[]buf=new byte[8192];int n;
   while((n=in.read(buf))>0&&b.size()<=32768)b.write(buf,0,n);
   return b.toString("UTF-8");}
  catch(Exception e){return "";}}
 public static void clear(Context c){file(c).delete();}
 public static void share(Host h){
  String text=read(h.activity());
  if(text.isEmpty()){h.toast("Nenhum relatório guardado");return;}
  Intent i=new Intent(Intent.ACTION_SEND);
  i.setType("text/plain");
  i.putExtra(Intent.EXTRA_SUBJECT,"VICTOR CRIA — relatório de falha");
  i.putExtra(Intent.EXTRA_TEXT,text);
  try{h.activity().startActivity(
   Intent.createChooser(i,"Enviar relatório de falha"));}
  catch(Exception e){h.toast("Sem app para enviar");}
  Motion.activityFade(h.activity());
 }
 public static void copy(Host h){
  String text=read(h.activity());
  if(text.isEmpty()){h.toast("Nenhum relatório guardado");return;}
  ClipboardManager cm=(ClipboardManager)h.activity()
   .getSystemService(Context.CLIPBOARD_SERVICE);
  if(cm!=null)cm.setPrimaryClip(
   ClipData.newPlainText("VICTOR CRIA — relatório de falha",text));
  h.toast("Relatório copiado");
 }
 /** Na abertura seguinte a uma falha: oferece enviar, uma vez
  *  por sessao. "Depois" mantem o arquivo (volta na proxima
  *  abertura e fica na Ajuda); compartilhar/apagar limpa. */
 public static void offerIfAny(Host h){
  if(shownThisSession||!has(h.activity()))return;
  shownThisSession=true;
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("O app fechou sozinho")
   .setMessage(summary(h.activity())
    +"\n\nEnviar este texto para corrigir? Nada é enviado "
    +"sem você tocar em enviar.")
   .setPositiveButton("Enviar relatório",(d,w)->{
    share(h);clear(h.activity());})
   .setNeutralButton("Copiar",(d,w)->copy(h))
   .setNegativeButton("Depois",null));
 }
}
