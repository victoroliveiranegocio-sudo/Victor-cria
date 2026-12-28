package com.victor.victorcria.novo.books;
import android.content.*;import android.content.pm.*;import android.net.*;
import com.victor.victorcria.novo.core.*;
/** Abertura de PDF (1.32): direto no leitor padrao da Xiaomi/HyperOS
 *  (Mi Doc Viewer/WPS e explorador nativo, nessa ordem), nunca no
 *  Xodo nem no padrao generico do sistema. URI direta com permissao,
 *  sem copiar o arquivo. Sem leitor Xiaomi, usa outro leitor que nao
 *  seja o Xodo; se so houver Xodo, avisa em vez de abrir nele. */
public final class PdfOpener{
 static final String[] XIAOMI_READERS={
  "cn.wps.xiaomi.abroad.lite",
  "com.android.fileexplorer",
  "com.mi.android.globalFileexplorer"};
 private PdfOpener(){}
 static boolean isXodo(String pkg){
  return pkg!=null&&(pkg.startsWith("com.xodo.")||pkg.contains(".xodo."));}
 public static void open(Host h,Uri doc){
  Context c=h.activity();
  Intent base=new Intent(Intent.ACTION_VIEW);
  base.setDataAndType(doc,"application/pdf");
  base.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  base.setClipData(ClipData.newRawUri("pdf",doc));
  Intent chosen=null;String chosenPkg=null;
  // 1) leitor Xiaomi conhecido que resolve o PDF, na ordem
  for(String pkg:XIAOMI_READERS){
   Intent direct=new Intent(base);direct.setPackage(pkg);
   if(direct.resolveActivity(c.getPackageManager())!=null){
    chosen=direct;chosenPkg=pkg;break;}}
  // 2) qualquer leitor instalado que nao seja o Xodo
  if(chosen==null){
   for(ResolveInfo ri:c.getPackageManager()
     .queryIntentActivities(base,PackageManager.MATCH_DEFAULT_ONLY)){
    String pkg=ri.activityInfo==null?null:ri.activityInfo.packageName;
    if(pkg==null||isXodo(pkg)||pkg.equals(c.getPackageName()))continue;
    Intent direct=new Intent(base);
    direct.setComponent(new ComponentName(pkg,ri.activityInfo.name));
    chosen=direct;chosenPkg=pkg;break;}}
  if(chosen==null){h.toast("Leitor PDF da Xiaomi não encontrado");return;}
  try{c.grantUriPermission(chosenPkg,doc,
   Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
  final Intent launch=chosen;
  // Proximo quadro: lancar dentro do clique deixava a janela atual
  // por cima do leitor da Xiaomi.
  h.activity().getWindow().getDecorView().post(()->{
   try{c.startActivity(launch);Motion.activityFade(h.activity());}
   catch(Exception e){h.toast("Não consegui abrir no leitor da Xiaomi");}});
 }
}
