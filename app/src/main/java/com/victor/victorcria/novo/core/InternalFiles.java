package com.victor.victorcria.novo.core;
import android.app.Activity;import android.content.*;
/** Arquivos internos (1.70): abrir arquivo da memoria interna
 *  vai pelo ZArchiver (gestor dele), nao pelo gestor nativo —
 *  o nativo fica so p/ backup/Drive (createDoc/pickFile do
 *  Backup, outro pacote) e p/ pasta de destino com escrita
 *  persistida (SAF, core/DeviceFolders), que o ZArchiver nao
 *  concede. Sem ZArchiver instalado, cai no seletor do sistema
 *  (nunca fica sem caminho). Imagem continua pela galeria
 *  (Host.pickImage), PDF pela pasta raiz (Host.pickTree, que ja
 *  tenta ZArchiver primeiro). */
public final class InternalFiles{
 private InternalFiles(){}
 public static final String[] ZARCHIVER=
  {"ru.zdevs.zarchiver","ru.zdevs.zarchiver.pro"};
 /** Abre arquivo(s) interno(s) pelo ZArchiver; resultado volta
  *  no onActivityResult com o mesmo codigo de sempre. */
 public static void open(Host h,int code,String mime,boolean multiple){
  Activity a=h.activity();
  Intent base=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  base.setType(mime==null?"*/*":mime);
  base.addCategory(Intent.CATEGORY_OPENABLE);
  base.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(multiple)base.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  for(String pkg:ZARCHIVER){
   Intent z=new Intent(base);z.setPackage(pkg);
   if(a.getPackageManager().resolveActivity(z,0)!=null){
    try{a.startActivityForResult(z,code);
     Motion.activityFade(a);return;}
    catch(ActivityNotFoundException|SecurityException ignored){break;}}}
  // Sem ZArchiver: seletor do sistema como reserva.
  if(multiple)h.pickFiles(code,mime);else h.pickFile(code,mime);
 }
}
