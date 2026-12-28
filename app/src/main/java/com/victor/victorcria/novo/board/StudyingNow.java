package com.victor.victorcria.novo.board;
/** Estudando agora (1.84): mora na pagina de Pranchetas, ACIMA
 *  das miniaturas, onde ele estuda as referencias — saiu do
 *  Perfil/ESTUDO (remocao TOTAL, sem residuo). Ate 6 estudos,
 *  como no print de referencia MAS sem molduras e sem tiles de
 *  botao: so o nome do estudo (preto no claro, branco no escuro)
 *  e a cor da prioridade — VERMELHO prioridade total/alta,
 *  AMARELO mediana/media, VERDE nao prioridade/baixa. Setas
 *  para organizar a ordem, toque edita, Adicionar/Excluir e
 *  Ordenar por prioridade. Dados na MESMA chave de sempre
 *  ("studying", formato "nome — alta"): estudos/prioridades/
 *  ordem atuais migram sem perda, backup antigo restaura e
 *  aparece aqui, backup novo guarda igual. Se ja houver mais
 *  de 6 (migracao/backup), nada e apagado: todos aparecem e o
 *  limite vale so p/ adicionar novos. */
import android.app.*;import android.content.*;import android.graphics.Color;
import android.text.TextUtils;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
public final class StudyingNow{
 private StudyingNow(){}
 static final int MAX_STUDIES=6;
 // Prioridade por BOTAO de nivel (1.60): ninguem digita sufixo.
 static final String[] LEVEL_SUFFIX={"","baixa","média","alta"};
 static final String[] LEVEL_LABEL={"Sem","Baixa","Média","Alta"};
 // Cores da prioridade (1.84, print dele): alta vermelha,
 // media amarela, baixa verde. Amarelo/verde aprofundados no
 // claro p/ ler sobre o pastel; vivos no escuro.
 static final int COLOR_ALTA=0xFFE53935;
 static final int COLOR_MEDIA_DARK=0xFFFFC400;
 static final int COLOR_MEDIA_LIGHT=0xFFC77700;
 static final int COLOR_BAIXA_DARK=0xFF35D07F;
 static final int COLOR_BAIXA_LIGHT=0xFF178A4C;
 static int levelColor(Theme t,int level){
  switch(level){
   case 3:return COLOR_ALTA;
   case 2:return t.dark?COLOR_MEDIA_DARK:COLOR_MEDIA_LIGHT;
   case 1:return t.dark?COLOR_BAIXA_DARK:COLOR_BAIXA_LIGHT;
   default:return t.sub();}}
 static String studyBase(String item){
  return item==null?"":item.replaceAll(" — (alta|média|baixa)$","");}
 static int studyLevel(String item){
  if(item==null)return 0;
  for(int i=1;i<LEVEL_SUFFIX.length;i++)
   if(item.endsWith(" — "+LEVEL_SUFFIX[i]))return i;
  return 0;}
 static String studyItem(String base,int level){
  String b=studyBase(base==null?"":base.trim())
   .replaceAll("[\\n\\r\\t]"," ").trim();
  int lv=Math.max(0,Math.min(LEVEL_SUFFIX.length-1,level));
  return lv==0?b:b+" — "+LEVEL_SUFFIX[lv];}
 /** Secao completa, sem moldura/tile/fundo: so texto e cor. */
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout box=Ui.col(c);box.setPadding(0,18,0,10);
  List<String> items=st.list("studying");
  // Cabecalho: titulo + Adicionar (texto, sem tile).
  LinearLayout head=Ui.row(c);
  TextView title=Ui.text(c,t,"Estudando agora",21,true);
  head.addView(title,new LinearLayout.LayoutParams(0,-2,1f));
  TextView add=Ui.text(c,t,"＋ Adicionar",16,true);
  add.setContentDescription("Adicionar estudo");
  add.setPadding(18,14,8,14);
  add.setOnClickListener(v->addStudy(h));
  head.addView(add);
  box.addView(head);
  if(items.isEmpty()){
   box.addView(Ui.sub(c,t,
    "Nenhum estudo ainda — toque Adicionar (até "+MAX_STUDIES+")."));
   return box;}
  // Contadores por prioridade + Ordenar por prioridade.
  int[] counts=new int[4];
  for(String s:items)counts[studyLevel(s)]++;
  LinearLayout meta=Ui.row(c);
  String[] counterLabel={"sem","baixa","média","alta"};
  boolean first=true;
  for(int lv=3;lv>=0;lv--){
   if(counts[lv]==0)continue;
   TextView n=Ui.text(c,t,counts[lv]+" "+counterLabel[lv],15,true);
   n.setTextColor(levelColor(t,lv));
   n.setPadding(first?8:20,8,0,8);first=false;
   meta.addView(n);}
  meta.addView(new Space(c),new LinearLayout.LayoutParams(0,-2,1f));
  TextView sort=Ui.text(c,t,"Ordenar por prioridade",15,true);
  sort.setContentDescription("Ordenar por prioridade");
  sort.setPadding(18,12,8,12);
  sort.setOnClickListener(v->sortByPriority(h));
  meta.addView(sort);
  box.addView(meta);
  // Itens: nome + cor da prioridade + setas. Sem moldura/tile.
  for(int i=0;i<items.size();i++){
   final int at=i;final String item=items.get(i);
   int lv=studyLevel(item);
   LinearLayout row=Ui.row(c);
   row.setPadding(0,6,0,6);
   TextView name=Ui.text(c,t,studyBase(item),18,true);
   name.setSingleLine(true);
   name.setEllipsize(TextUtils.TruncateAt.END);
   row.addView(name,new LinearLayout.LayoutParams(0,-2,1f));
   TextView pri=Ui.text(c,t,lv==0?"Sem prioridade":LEVEL_LABEL[lv],16,true);
   pri.setTextColor(levelColor(t,lv));
   pri.setPadding(14,10,6,10);
   row.addView(pri);
   row.addView(arrow(h,t,"↑","Mover para cima",at>0,
    ()->move(h,at,-1)));
   row.addView(arrow(h,t,"↓","Mover para baixo",at<items.size()-1,
    ()->move(h,at,1)));
   row.setContentDescription(studyBase(item)+", prioridade "
    +(lv==0?"sem":LEVEL_SUFFIX[lv])+". Toque para editar");
   row.setOnClickListener(v->editStudy(h,item));
   box.addView(row);}
  box.addView(Ui.sub(c,t,
   "Use ↑ ↓ para reordenar · toque num item para editar"));
  if(items.size()>MAX_STUDIES)
   box.addView(Ui.sub(c,t,items.size()
    +" estudos guardados — o limite de "+MAX_STUDIES
    +" vale só para adicionar novos; nada foi apagado."));
  return box;}
 /** Seta de reordenar: so o glifo, sem tile/moldura. */
 private static TextView arrow(Host h,Theme t,String glyph,
    String desc,boolean enabled,Runnable action){
  TextView a=Ui.text(h.activity(),t,glyph,22,true);
  a.setGravity(Gravity.CENTER);
  a.setPadding(20,10,20,10);
  a.setContentDescription(desc);
  if(enabled)a.setOnClickListener(v->action.run());
  else{a.setAlpha(0.30f);a.setClickable(false);}
  return a;}
 private static void move(Host h,int at,int delta){
  Store st=h.store();List<String> l=st.list("studying");
  int to=at+delta;
  if(at<0||at>=l.size()||to<0||to>=l.size())return;
  Collections.swap(l,at,to);
  st.list("studying",l);h.rebuild();}
 /** Ordenar por prioridade: alta, media, baixa, sem — estavel,
  *  a ordem manual dentro de cada nivel fica como esta. */
 private static void sortByPriority(Host h){
  Store st=h.store();List<String> l=st.list("studying");
  List<String> sorted=new ArrayList<>(l);
  sorted.sort((a,b)->Integer.compare(studyLevel(b),studyLevel(a)));
  if(sorted.equals(l)){h.toast("Já está por prioridade");return;}
  st.list("studying",sorted);h.rebuild();}
 private static void addStudy(Host h){
  if(h.store().list("studying").size()>=MAX_STUDIES){
   h.toast("Limite de "+MAX_STUDIES
    +" estudos — exclua um para adicionar outro");return;}
  studyForm(h,"Adicionar estudo","",(txt,lv)->{
   Store st=h.store();List<String> l=st.list("studying");
   if(l.size()>=MAX_STUDIES){
    h.toast("Limite de "+MAX_STUDIES+" estudos");return;}
   l.add(studyItem(txt,lv));st.list("studying",l);h.rebuild();});}
 private static void editStudy(Host h,String chosen){
  Context c=h.activity();
  studyForm(h,"Editar estudo",chosen,(txt,lv)->{
   Store st=h.store();List<String> l=st.list("studying");
   int at=l.indexOf(chosen);
   if(at<0){h.toast("Esse estudo já saiu da lista");h.rebuild();return;}
   l.set(at,studyItem(txt,lv));st.list("studying",l);h.rebuild();},
   ()->Motion.showDialog(new AlertDialog.Builder(c)
    .setTitle("Excluir estudo?")
    .setMessage("\""+studyBase(chosen)+"\" sai de Estudando agora.")
    .setPositiveButton("Excluir",(d,w)->{
     Store st=h.store();List<String> l=st.list("studying");
     l.remove(chosen);st.list("studying",l);h.rebuild();})
    .setNegativeButton("Cancelar",null)));}
 private static void studyForm(Host h,String title,String initial,
    java.util.function.BiConsumer<String,Integer> onSave){
  studyForm(h,title,initial,onSave,null);}
 /** Formulario compacto: campo + niveis tocaveis na cor da
  *  prioridade (selecionado em negrito cheio, resto discreto),
  *  cabendo na janela flutuante mesmo com o teclado aberto. */
 private static void studyForm(Host h,String title,String initial,
    java.util.function.BiConsumer<String,Integer> onSave,
    Runnable onDelete){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout box=new LinearLayout(c);
  box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(28,8,28,4);
  EditText e=new EditText(c);e.setHint("Ex.: gestual");
  e.setText(studyBase(initial));e.setSelection(e.getText().length());
  e.setSingleLine(true);
  box.addView(e,new LinearLayout.LayoutParams(-1,-2));
  TextView lab=Ui.sub(c,t,"Prioridade");lab.setPadding(8,18,8,6);
  box.addView(lab);
  LinearLayout row=Ui.row(c);
  final int[] level={studyLevel(initial)};
  final TextView[] btns=new TextView[LEVEL_LABEL.length];
  // Ordem do print: Alta, Media, Baixa (+ Sem p/ dados antigos).
  int[] order={3,2,1,0};
  for(int oi=0;oi<order.length;oi++){
   final int lv=order[oi];
   TextView b=Ui.text(c,t,lv==0?"Sem prioridade":LEVEL_LABEL[lv],16,true);
   b.setGravity(Gravity.CENTER);
   b.setTextColor(levelColor(t,lv));
   b.setBackgroundColor(Color.TRANSPARENT); // sem tile/moldura
   b.setPadding(8,16,8,16);
   b.setOnClickListener(v->{level[0]=lv;restyleLevels(btns,order,lv);});
   btns[oi]=b;
   row.addView(b,new LinearLayout.LayoutParams(0,-2,1f));}
  restyleLevels(btns,order,level[0]);
  box.addView(row,new LinearLayout.LayoutParams(-1,-2));
  AlertDialog.Builder b=new AlertDialog.Builder(c).setTitle(title)
   .setView(box)
   .setPositiveButton("Salvar",(d,w)->{
    String txt=e.getText().toString().trim();
    if(txt.isEmpty()){h.toast("Escreva o que está estudando");return;}
    onSave.accept(txt,level[0]);})
   .setNegativeButton("Cancelar",null);
  if(onDelete!=null)b.setNeutralButton("Excluir",(d,w)->onDelete.run());
  Motion.showDialog(b);}
 private static void restyleLevels(TextView[] btns,int[] order,int sel){
  for(int i=0;i<btns.length;i++){
   boolean on=order[i]==sel;
   btns[i].setAlpha(on?1f:0.45f);
   btns[i].setScaleX(on?1.08f:1f);
   btns[i].setScaleY(on?1.08f:1f);}}
}
