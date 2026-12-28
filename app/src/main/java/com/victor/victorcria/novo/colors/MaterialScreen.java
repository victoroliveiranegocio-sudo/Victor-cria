package com.victor.victorcria.novo.colors;
import android.app.*;import android.content.*;import android.graphics.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Meu material (1.38), tela nova pelo + de Cores, retorno por
 *  gesto: marca, modelo, quantidade e as cores de cada material
 *  (digitadas na mao ou vindas da foto/paleta extraida). Guarda na
 *  chave "materials" (o backup ja leva essa chave): lista de
 *  "marca\tmodelo\tquantidade\t#HEX,#HEX\tfoto(opcional)". */
public final class MaterialScreen{
 private MaterialScreen(){}
 static final String KEY="materials";
 static final int MAX_MATERIALS=100,MAX_COLORS=24;
 public static void open(Host h){
  h.show(build(h),"Meu material",()->build(h));}
 /** Entradas {marca, modelo, quantidade, coresCsv, foto}. */
 static List<String[]> materials(Store st){
  List<String[]> out=new ArrayList<>();
  for(String e:st.list(KEY)){
   String[] p=e.split("\t",-1);
   if(p.length<4)continue;
   out.add(new String[]{p[0],p[1],p[2],p[3],p.length>4?p[4]:""});}
  return out;}
 static List<String> colorsOf(String[] m){
  List<String> out=new ArrayList<>();
  if(m==null||m.length<4)return out;
  for(String hx:m[3].split(",")){
   String n=PalettesScreen.normalizeHex(hx);
   if(n!=null&&!out.contains(n))out.add(n);}
  return out;}
 static void saveAll(Store st,List<String[]> mats){
  List<String> entries=new ArrayList<>();
  for(String[] m:mats)entries.add(String.join("\t",m));
  st.list(KEY,entries);}
 static String clean(String raw){
  String n=raw==null?"":raw.replace("\t"," ").replace("\n"," ").trim();
  return n.length()>60?n.substring(0,60):n;}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Meu material",28,true));
  col.addView(Ui.sub(c,t,"Marca, modelo, quantidade e cores do que você tem. Arraste da borda para voltar."));
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Adicionar material",v->edit(h,-1)));
  col.addView(row);
  List<String[]> mats=materials(st);
  if(mats.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhum material ainda. Adicione o primeiro acima — cores na mão ou da paleta extraída da foto."));
  for(int i=0;i<mats.size();i++){
   final int idx=i;String[] m=mats.get(i);
   String title=(m[0]+" "+m[1]).trim();
   if(title.isEmpty())title="Material";
   col.addView(Ui.text(c,t,title+" · qtd "+m[2],19,true));
   if(!m[4].isEmpty()){
    ImageView iv=new ImageView(c);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    col.addView(iv,new LinearLayout.LayoutParams(-1,320));
    final String photo=m[4];
    ImageLoader.into(iv,photo,800);}
   List<String> colors=colorsOf(m);
   List<View> sw=new ArrayList<>();
   for(int ci=0;ci<colors.size();ci++){String hx=colors.get(ci);
    ColorsScreen.Swatch s=new ColorsScreen.Swatch(c,t);
    s.setOrder(""+(ci+1));
    try{s.set(Color.parseColor(hx));}catch(Exception ignored){}
    s.root.setOnClickListener(v->PalettesScreen.copyHex(h,hx));
    sw.add(s.root);}
   if(!sw.isEmpty())Ui.grid(c,col,sw,4);
   LinearLayout actions=Ui.row(c);
   actions.addView(Ui.pill(c,t,"+1",v->changeQty(h,idx,1)));
   actions.addView(Ui.pill(c,t,"−1",v->changeQty(h,idx,-1)));
   actions.addView(Ui.pill(c,t,"Editar",v->edit(h,idx)));
   if(!colors.isEmpty())
    actions.addView(Ui.pill(c,t,"Mesclar",v->MergeScreen.openWith(h,colors)));
   actions.addView(Ui.pill(c,t,"Excluir",v->delete(h,idx)));
   col.addView(actions);
  }
  h.setPlusOptions(
   new PlusOption("Adicionar material","✎",()->edit(h,-1)),
   PlusOption.page("Paletas salvas","▦",()->PalettesScreen.open(h)),
   PlusOption.page("Mesclar cores","◑",()->MergeScreen.open(h)));
  return Ui.scroll(c,col);
 }
 static void changeQty(Host h,int idx,int delta){
  List<String[]> mats=materials(h.store());
  if(idx<0||idx>=mats.size())return; // indice seguro
  int q=0;try{q=Integer.parseInt(mats.get(idx)[2]);}catch(Exception ignored){}
  q=Math.max(0,Math.min(9999,q+delta));
  mats.get(idx)[2]=""+q;
  saveAll(h.store(),mats);h.rebuild();}
 static void delete(Host h,int idx){
  List<String[]> mats=materials(h.store());
  if(idx<0||idx>=mats.size())return;
  String title=(mats.get(idx)[0]+" "+mats.get(idx)[1]).trim();
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Excluir “"+title+"”?")
   .setPositiveButton("Excluir",(d,w)->{
    List<String[]> cur=materials(h.store());
    if(idx<cur.size())cur.remove(idx);
    saveAll(h.store(),cur);h.toast("Material excluído");h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 /** idx=-1 adiciona; senao edita o material daquele indice. */
 static void edit(Host h,int idx){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  List<String[]> mats=materials(st);
  String[] cur=idx>=0&&idx<mats.size()?mats.get(idx):null;
  LinearLayout form=Ui.col(c);form.setPadding(28,10,28,10);
  EditText brand=new EditText(c);brand.setHint("Marca (ex.: Faber-Castell)");
  EditText model=new EditText(c);model.setHint("Modelo (ex.: EcoLápis 48 cores)");
  EditText qty=new EditText(c);qty.setHint("Quantidade");
  qty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  EditText colors=new EditText(c);
  colors.setHint("Cores: #FF0000, #00FF00, …");
  final String[] photo={cur!=null?cur[4]:""};
  if(cur!=null){
   brand.setText(cur[0]);model.setText(cur[1]);qty.setText(cur[2]);
   colors.setText(String.join(", ",colorsOf(cur)));}
  else qty.setText("1");
  form.addView(brand);form.addView(model);form.addView(qty);form.addView(colors);
  List<String> extracted=st.list("palette");
  if(!extracted.isEmpty()){
   // Cores da foto: usa a paleta ja extraida da imagem (Cores >
   // Extrair paleta) e guarda a foto junto do material.
   form.addView(Ui.pill(c,t,"Usar cores da paleta extraída da foto",v->{
    colors.setText(String.join(", ",extracted));
    photo[0]=st.s("paletteImage","");
    h.toast("Cores da foto preenchidas");}));}
  Motion.showDialog(new AlertDialog.Builder(c)
   .setTitle(cur==null?"Adicionar material":"Editar material")
   .setView(Ui.scroll(c,form))
   .setPositiveButton("Salvar",(d,w)->{
    String b=clean(brand.getText().toString());
    String mo=clean(model.getText().toString());
    if(b.isEmpty()&&mo.isEmpty()){
     h.toast("Informe marca ou modelo");return;}
    int q=1;try{q=Integer.parseInt(qty.getText().toString().trim());}
    catch(Exception ignored){}
    q=Math.max(0,Math.min(9999,q));
    List<String> cols=new ArrayList<>();
    for(String part:colors.getText().toString().split("[,;\\s]+")){
     String n=PalettesScreen.normalizeHex(part);
     if(n!=null&&!cols.contains(n))cols.add(n);
     if(cols.size()>=MAX_COLORS)break;}
    List<String[]> all=materials(st); // rele antes de salvar
    String[] entry={b,mo,""+q,String.join(",",cols),photo[0]};
    if(cur!=null&&idx<all.size())all.set(idx,entry);
    else{
     if(all.size()>=MAX_MATERIALS){
      h.toast("Limite de "+MAX_MATERIALS+" materiais");return;}
     all.add(entry);}
    saveAll(st,all);h.toast("Material salvo");h.rebuild();})
   .setNegativeButton("Cancelar",null));}
}
