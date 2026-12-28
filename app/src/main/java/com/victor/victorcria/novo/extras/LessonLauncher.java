package com.victor.victorcria.novo.extras;
import android.app.*;import android.content.*;import android.content.pm.*;import android.net.*;
import com.victor.victorcria.novo.core.*;
import java.util.*;
/** Abertura das Aulas no app escolhido pelo dono (1.76, ex.: YouTube
 *  Morphe). Primeira vez ele escolhe uma vez entre os apps instalados
 *  que abrem links do YouTube e a escolha fica guardada como padrao;
 *  depois abre direto, sem perguntar. Lancamento SEM
 *  FLAG_ACTIVITY_NEW_TASK de proposito: o app externo entra na mesma
 *  pilha da tarefa e o voltar/gesto (ou apps recentes) retorna ao
 *  VICTOR CRIA exatamente na pagina de Aulas, que continua viva atras.
 *  App sumido/recusando o link cai no seletor normal do Android.
 *  Isolado nas Aulas: sem permissao nova, sem overlay, sem tocar em
 *  navegacao/temas/prancheta/sites. */
public final class LessonLauncher{
 public static final String K_PKG="lessonsAppPkg";
 public static final String K_LABEL="lessonsAppLabel";
 private LessonLauncher(){}
 /** Pacote valido p/ guardar/importar (backup nao injeta lixo). */
 public static boolean validPkg(String pkg){
  return pkg!=null&&pkg.length()>=3&&pkg.length()<=128
   &&pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");}
 public static String validLabel(String label){
  if(label==null)return "";
  String s=label.replaceAll("[\\r\\n\\t]+"," ").trim();
  return s.length()>60?s.substring(0,60):s;}
 public static boolean isYouTube(String url){
  if(url==null)return false;
  try{String host=Uri.parse(url).getHost();
   if(host==null)return false;host=host.toLowerCase(Locale.US);
   return host.equals("youtu.be")||host.equals("youtube.com")
    ||host.endsWith(".youtube.com");}
  catch(Exception e){return false;}}
 static Intent viewIntent(String url){
  Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
  i.addCategory(Intent.CATEGORY_BROWSABLE);
  return i;}
 static final class Candidate{String pkg;String label;}
 /** Apps instalados que abrem link do YouTube (visibilidade via
  *  <queries> minimo no manifesto), Morphe/YouTube primeiro. */
 static List<Candidate> candidates(Context c){
  LinkedHashMap<String,Candidate> byPkg=new LinkedHashMap<>();
  try{
   for(ResolveInfo ri:c.getPackageManager().queryIntentActivities(
     viewIntent("https://www.youtube.com/results?search_query=aula"),
     PackageManager.MATCH_DEFAULT_ONLY)){
    if(ri.activityInfo==null)continue;
    String pkg=ri.activityInfo.packageName;
    if(pkg==null||pkg.equals(c.getPackageName())||byPkg.containsKey(pkg))
     continue;
    Candidate cd=new Candidate();cd.pkg=pkg;
    CharSequence lb=ri.loadLabel(c.getPackageManager());
    cd.label=lb==null||lb.toString().trim().isEmpty()?pkg:lb.toString().trim();
    byPkg.put(pkg,cd);}}
  catch(Exception ignored){}
  List<Candidate> out=new ArrayList<>(byPkg.values());
  Collections.sort(out,(a,b)->{
   int ra=rank(a),rb=rank(b);
   if(ra!=rb)return ra-rb;
   return a.label.compareToIgnoreCase(b.label);});
  if(out.size()>12)out=new ArrayList<>(out.subList(0,12));
  return out;}
 static int rank(Candidate cd){
  String s=(cd.label+" "+cd.pkg).toLowerCase(Locale.US);
  if(s.contains("morphe"))return 0;
  if(s.contains("youtube"))return 1;
  return 2;}
 public static String savedLabel(Host h){
  String pkg=h.store().s(K_PKG,"");
  if(!validPkg(pkg))return "";
  String label=validLabel(h.store().s(K_LABEL,""));
  return label.isEmpty()?pkg:label;}
 /** Abre a aula: padrao guardado direto; sem padrao, escolha unica;
  *  qualquer falha cai no seletor do Android. saveState guarda
  *  busca/rolagem da pagina antes de sair. */
 public static void open(Host h,String url,Runnable saveState){
  if(saveState!=null)try{saveState.run();}catch(Exception ignored){}
  String pkg=h.store().s(K_PKG,"");
  if(validPkg(pkg)&&launch(h,url,pkg))return;
  if(validPkg(pkg)){fallback(h,url);return;} // app sumiu/recusou
  choose(h,url,saveState);}
 static boolean launch(Host h,String url,String pkg){
  Context c=h.activity();
  Intent i=viewIntent(url);i.setPackage(pkg);
  try{
   if(i.resolveActivity(c.getPackageManager())==null)return false;}
  catch(Exception e){return false;}
  // Proximo quadro, como no leitor de PDF: lancar dentro do clique
  // deixava a janela atual por cima do app externo.
  h.activity().getWindow().getDecorView().post(()->{
   try{c.startActivity(i);Motion.activityFade(h.activity());}
   catch(Exception e){fallback(h,url);}});
  return true;}
 static void fallback(Host h,String url){
  Context c=h.activity();
  h.activity().getWindow().getDecorView().post(()->{
   try{c.startActivity(Intent.createChooser(viewIntent(url),
     "Abrir aula com"));Motion.activityFade(h.activity());}
   catch(Exception e){h.toast("Sem app para abrir a aula");}});}
 /** Escolha unica (primeira vez) ou troca do padrao. url!=null abre a
  *  aula logo apos escolher; url==null so guarda/troca/limpa. */
 public static void choose(Host h,String url,Runnable saveState){
  Context c=h.activity();Store st=h.store();
  List<Candidate> list=candidates(c);
  if(list.isEmpty()){
   if(url!=null)fallback(h,url);
   else h.toast("Nenhum app de YouTube encontrado no aparelho");
   return;}
  boolean hasSaved=validPkg(st.s(K_PKG,""));
  List<String> labels=new ArrayList<>();
  for(Candidate cd:list)
   labels.add(cd.label+(cd.pkg.equals(st.s(K_PKG,""))?"  ✓":""));
  if(hasSaved)labels.add("Limpar padrão (perguntar de novo)");
  AlertDialog.Builder b=new AlertDialog.Builder(c)
   .setTitle(url!=null?"Abrir aulas com":"App das aulas")
   .setItems(labels.toArray(new String[0]),(d,w)->{
    if(hasSaved&&w==list.size()){
     st.putS(K_PKG,"");st.putS(K_LABEL,"");
     h.toast("Padrão limpo: vou perguntar na próxima aula");
     h.rebuild();return;}
    Candidate cd=list.get(w);
    st.putS(K_PKG,cd.pkg);st.putS(K_LABEL,validLabel(cd.label));
    if(url!=null){
     if(!launch(h,url,cd.pkg))fallback(h,url);
    }else{h.toast("Aulas abrirão em "+cd.label);h.rebuild();}});
  if(url!=null)b.setNegativeButton("Seletor do Android",
   (d,w)->fallback(h,url));
  else b.setNegativeButton("Cancelar",null);
  Motion.showDialog(b);}
}
