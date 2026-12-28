
package com.victor.victorcria.novo.backup;
/** Página Backup: exportar/importar total e parcial (motor em BackupUtil). */
import android.app.*;import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
public class BackupScreen{
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Backup",28,true));
  // Backup e o unico caminho pelo gestor nativo (escolher conta
  // do Drive ou local); enviar e pelo compartilhar. Arquivos
  // internos do aparelho sao pelo ZArchiver, imagens pela galeria.
  col.addView(Ui.sub(c,t,"Total: mídias, dados, links. Parcial: conta e links. Exportar/importar pelo gestor nativo (Drive ou local); enviar pelo compartilhar."));
  java.util.List<View> tiles=new ArrayList<>();
  tiles.add(Icons.menuTile(c,t,"⬇","Exportar total",0,v->h.createDoc(51,"victor-cria-backup-total.zip")));
  tiles.add(Icons.menuTile(c,t,"⬇","Exportar parcial",1,v->h.createDoc(52,"victor-cria-backup-parcial.zip")));
  tiles.add(Icons.menuTile(c,t,"🔒","Exportar com senha",6,v->askPassword(h,true)));
    tiles.add(Icons.menuTile(c,t,"☁","Enviar p/ Drive",4,v->{
   h.toast("Gerando backup…");
   com.victor.victorcria.novo.core.ActionNet.heavy("backup:drive",()->{try{java.io.File f=BackupUtil.exportToCache(h,true);
    android.net.Uri uri=android.net.Uri.parse(
     "content://com.victor.victorcria.novo.fileprovider/"+f.getName());
    Intent in=new Intent(Intent.ACTION_SEND);in.setType("application/zip");
    in.putExtra(Intent.EXTRA_STREAM,uri);
    in.putExtra(Intent.EXTRA_SUBJECT,"VICTOR CRIA backup");
    in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    h.activity().runOnUiThread(()->{try{
     c.startActivity(Intent.createChooser(in,"Enviar backup"));
     Motion.activityFade(h.activity());}catch(Exception e){h.toast("Sem app para enviar");}});
   }catch(Exception e){h.activity().runOnUiThread(
     ()->h.toast("Erro: "+e.getMessage()));}});}));
  PinterestMenu.section(c,t,col,"Exportar",tiles);tiles=new ArrayList<>();
  tiles.add(Icons.menuTile(c,t,"⬆","Importar VICTOR CRIA",2,v->h.pickFile(53,"application/zip")));
  tiles.add(Icons.menuTile(c,t,"⬆","Importar VICTOR CRIA",3,v->h.pickFile(54,"application/zip")));
  tiles.add(Icons.menuTile(c,t,"🔒","Importar com senha",5,v->askPassword(h,false)));
  PinterestMenu.section(c,t,col,"Importar",tiles);
  h.setPlusOptions(new PlusOption("Exportar backup total","⬇",()->h.createDoc(51,"victor-cria-backup-total.zip")),
   new PlusOption("Exportar com senha","🔒",()->askPassword(h,true)),
   new PlusOption("Importar com senha","🔒",()->askPassword(h,false)));
  return Ui.scroll(c,col);
 }
 static void askPassword(Host h,boolean export){
  Context c=h.activity();EditText e=new EditText(c);
  e.setHint("Senha (mínimo 8)");e.setInputType(129);
  Motion.showDialog(new AlertDialog.Builder(c)
   .setTitle(export?"Exportar com senha":"Importar com senha")
   .setMessage("A senha não fica guardada. Sem ela, o backup não abre.")
   .setView(e)
   .setPositiveButton("Continuar",(d,w)->{String pw=e.getText().toString();
    if(pw.length()<8){h.toast("Senha com pelo menos 8 caracteres");return;}
    BackupCrypto.pendingPassword=pw;
    if(export)h.createDoc(55,"victor-cria-backup-senha.dvcr");
    else h.pickFile(56,"*/*");})
   .setNegativeButton("Cancelar",null));
 }
}
