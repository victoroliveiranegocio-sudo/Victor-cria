
package com.victor.victorcria.novo.core;
/** Dados persistidos (SharedPreferences tolerante a tipo); avisa a ActionNet ao mudar. */
import android.content.*;import java.io.*;import java.util.*;
public class Store{
 public final Context ctx; public final SharedPreferences p;
 public Store(Context c){ctx=c;p=c.getSharedPreferences("victorcria",0);}
 public String s(String k,String d){try{return p.getString(k,d);}catch(ClassCastException e){Object v=p.getAll().get(k);return v==null?d:String.valueOf(v);}}
 public void putS(String k,String v){String old=s(k,null);p.edit().putString(k,v).apply();
  if(old==null?!"".equals(v):!old.equals(v))changed(k);}
 public boolean b(String k,boolean d){try{return p.getBoolean(k,d);}catch(ClassCastException e){return Boolean.parseBoolean(s(k,""+d));}}
 public void putB(String k,boolean v){boolean old=b(k,!v);p.edit().putBoolean(k,v).apply();if(old!=v)changed(k);}
 public int i(String k,int d){try{return p.getInt(k,d);}catch(ClassCastException e){try{return Integer.parseInt(s(k,""+d));}catch(Exception x){return d;}}}
 public void putI(String k,int v){int old=i(k,Integer.MIN_VALUE);p.edit().putInt(k,v).apply();if(old!=v)changed(k);}
 // Uma so escrita (edit/apply) p/ estado de rolagem do site: varias
 // escritas seguidas no retorno geravam a travada percebida.
 public void putScrollState(String root,String cur,int y){
  SharedPreferences.Editor e=p.edit();
  if(cur!=null&&!cur.isEmpty()){e.putString("lasturl:"+root,cur);e.putInt("scroll:"+cur,y);}
  e.putInt("scroll:"+root,y);e.apply();}
 // list() via s(): chave gravada com outro tipo (int/bool/set de uma
 // versao antiga ou backup) nao derruba com ClassCastException.
 public List<String> list(String k){String v=s(k,"");List<String>o=new ArrayList<>();
  if(v!=null&&!v.isEmpty())for(String x:v.split("\n"))if(!x.isEmpty())o.add(x);return o;}
 public void list(String k,List<String>v){StringBuilder b=new StringBuilder();
  if(v!=null)for(String x:v)if(x!=null)b.append(x.replace("\n"," ").replace("\r"," ")).append("\n");
  String nv=b.toString(),old=s(k,"");p.edit().putString(k,nv).apply();
  if(!old.equals(nv))changed(k);}
 /** Rede de acao: toda gravacao real avisa o topico dono da chave.
  *  Rolagem/posicao/transitorio nao avisa (seria reconstruir a toa e
  *  gastar bateria); tema/perfil/cores/estudo/dados avisam coalescidos
  *  e sobem a geracao, p/ tela retida nunca voltar velha. */
 static void changed(String k){
  if(k==null||k.startsWith("scroll:")||k.startsWith("lasturl:")
   ||k.startsWith("boardcam:")||k.startsWith("boardpos:")
   ||k.startsWith("boardsel:")||k.startsWith("pdfpage:")
   ||k.equals("lessonsQuery")||k.equals("lessonsScroll")
   ||k.equals("lessonsAppPkg")||k.equals("lessonsAppLabel")
   ||k.equals("booksScroll")||k.startsWith("booksIndex")||k.equals("importFolder")||k.startsWith("anim")
   ||k.equals("importBoard")
   ||k.startsWith("homeLowerPending")||k.equals("homeLowerAiPrompt"))return;
  String topic;
  if(k.equals("dark")||k.equals("font")||k.equals("fonts")||k.equals("bgphoto")
   ||k.equals("bgsharp")||k.equals("bgop")||k.equals("popupBlur")||k.equals("accent")||k.equals("accent2")
   ||k.equals("menuStyle")||k.equals("menuStyleV135")||k.equals("buttonScale")
   ||k.equals("iconScale")||k.equals("textScale")||k.equals("a11y")
   ||k.equals("folderStyle")
   ||k.equals("boardStyle")||k.equals("coverScale")
   ||k.equals("thumbLayout")||k.equals("thumbScale")
   ||k.equals(ButtonColors.KEY)||k.equals(ButtonColors.PALETTE_COLORS_KEY)
   ||k.equals(ButtonColors.PALETTE_NAME_KEY)
   ||k.equals("profileShape")||k.equals("profileSize")
   ||k.equals("profileBorderHue")||k.equals("profileBorderWidth")
   ||k.equals("homeLower")||k.equals("homeLowerSource")
   ||k.startsWith("homeLowerGrad"))
   topic=ActionNet.T_THEME;
  else if(k.equals("name")||k.equals("focus")||k.equals("cover")
   ||k.equals("profile")||k.equals("goal"))topic=ActionNet.T_PROFILE;
  else if(k.equals("palette")||k.equals("paletteImage")||k.equals("savedPalettes")
   ||k.equals("materials")||k.equals("colorHue")||k.equals("colorMode")
   ||k.equals("paletteSavedSig"))topic=ActionNet.T_COLORS;
  else if(k.equals("studying")||k.equals("breakMins")||k.startsWith("boardtime:"))
   topic=ActionNet.T_STUDY;
  else topic=ActionNet.T_DATA;
  ActionNet.bump(topic);ActionNet.publish(topic,k,"");}
 public File dir(String n){File f=new File(ctx.getFilesDir(),n);f.mkdirs();return f;}
}
