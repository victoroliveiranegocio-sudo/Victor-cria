package com.victor.victorcria.novo.themes;
import android.app.*;import android.content.*;import android.text.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.home.*;
import com.victor.victorcria.novo.sites.SitesScreen;
import java.io.*;import java.util.*;
/** Imagem inferior de inicio (1.42), escolhida direto na loja de
 *  Temas: galeria do aparelho, pastas salvas no app, busca nos sites
 *  salvos (imagem lida vira inferior sem passar por pasta) ou
 *  geracao por IA linkada ao Muse pelo compartilhamento do Android
 *  (o app nao tem login/chave do Muse: monta o pedido, abre o
 *  compartilhamento p/ escolher o Muse e a imagem que voltar
 *  compartilhada p/ ca entra como inferior). Na inicial ela ocupa o
 *  espaco vazio abaixo de data/objetivo, conectada a capa/ondas/
 *  fundo por blur + gradiente transparente (LowerHomeImageView). */
public class HomeLowerImage{
 public static final String KEY="homeLower";
 public static final String SOURCE_KEY="homeLowerSource";
 public static final String PENDING_AI="homeLowerPendingAi";
 public static final String PENDING_SITE="homeLowerPendingSite";
 static final String PENDING_AT="homeLowerPendingAt";
 static final long PENDING_MS=30L*60*1000;
 static final String DEFAULT_PROMPT=
  "Gere uma imagem vertical para a parte inferior da tela inicial do meu app VICTOR CRIA. "+
  "O app aplica sozinho a ambientação padrão (blur e gradiente transparente no topo, "+
  "embaixo e nas laterais, como a foto de capa), então não desenhe esse desfoque na imagem. "+
  "Deixe respiro nas bordas e o assunto principal do meio para baixo, nítido e bem composto. "+
  "Sem texto, sem logo, sem moldura e sem borda. Alta qualidade.";
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Imagem inferior de início",28,true));
  col.addView(Ui.sub(c,t,"Ocupa o espaço vazio abaixo de data e objetivo na tela inicial, "
   +"ambientada como a capa, por blur e gradiente transparente em todas as bordas. Escolha de onde ela vem:"));
  String cur=st.s(KEY,"");
  if(!cur.isEmpty()&&new File(cur).exists()){
   LowerHomeImageView preview=new LowerHomeImageView(c);
   preview.setGradientConfig(LowerGradientConfig.fromStore(st));
   col.addView(preview,new LinearLayout.LayoutParams(-1,560));
   // 1.82: previa hi-res, mesmo pedido da Inicial (cache
   // compartilhado, sem teto de miniatura/recompressao).
   boolean cached=ImageLoader.cachedHiRes(cur,
    ImageLoader.DISPLAY_MAX)!=null;
   ImageLoader.loadHiResFor(preview,cur,ImageLoader.DISPLAY_MAX,
    bmp->preview.post(()->{if(bmp==null)return;
     preview.setImageBitmap(bmp);
     if(!cached)Motion.fadeIn(preview);}));
   String src=st.s(SOURCE_KEY,"");
   col.addView(Ui.sub(c,t,"Atual"+(src.isEmpty()?"":" · "+src)
    +" — segure na imagem da inicial para notas, girar, lixeira e demais opções."));
  }else col.addView(Ui.sub(c,t,"Nenhuma imagem inferior ainda — a inicial fica como está até você escolher uma."));
  List<View> choose=new ArrayList<>();
  choose.add(Icons.menuTile(c,t,"▣","Galeria do aparelho",0,v->h.pickImage(37)));
  choose.add(Icons.menuTile(c,t,"▦","Pastas do app",1,
   v->h.show(folders(h),"Pastas do app",()->folders(h))));
  choose.add(Icons.menuTile(c,t,"◎","Buscar nos sites salvos",2,
   v->h.show(sites(h),"Sites salvos",()->sites(h))));
  choose.add(Icons.menuTile(c,t,"✦","Gerar com IA no Muse",3,
   v->h.show(ai(h),"Gerar com IA no Muse",()->ai(h))));
  PinterestMenu.section(c,t,col,"Escolher imagem",choose);
  List<View> grad=new ArrayList<>();
  grad.add(Icons.menuTile(c,t,"◐","Regular gradiente",8,
   v->h.show(LowerGradientSettings.build(h),LowerGradientSettings.TITLE,
    ()->LowerGradientSettings.build(h))));
  PinterestMenu.section(c,t,col,"Gradiente",grad);
  List<View> now=new ArrayList<>();
  now.add(Icons.menuTile(c,t,"⌂","Ver na inicial",4,v->h.go("Início")));
  if(!cur.isEmpty())now.add(Icons.menuTile(c,t,"✕","Remover imagem inferior",5,v->{
   st.putS(KEY,"");st.putS(SOURCE_KEY,"");clearPending(st);
   h.toast("Imagem inferior removida");h.rebuild();}));
  PinterestMenu.section(c,t,col,"Atual",now);
  h.setPlusOptions(
   new PlusOption("Galeria do aparelho","▣",()->h.pickImage(37)),
   PlusOption.page("Pastas do app","▦",()->h.show(folders(h),"Pastas do app",()->folders(h))),
   PlusOption.page("Buscar nos sites salvos","◎",()->h.show(sites(h),"Sites salvos",()->sites(h))),
   PlusOption.page("Gerar com IA no Muse","✦",()->h.show(ai(h),"Gerar com IA no Muse",()->ai(h))),
   PlusOption.page("Regular gradiente","◐",
    ()->h.show(LowerGradientSettings.build(h),LowerGradientSettings.TITLE,
     ()->LowerGradientSettings.build(h))),
   PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 /** Pastas salvas: escolher pasta e tocar na imagem aplica. */
 static View folders(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Pastas do app",28,true));
  col.addView(Ui.sub(c,t,"Escolha a pasta; tocar numa imagem coloca ela como inferior de início."));
  List<String> folders=st.list("folders");
  if(folders.isEmpty())col.addView(Ui.sub(c,t,"Nenhuma pasta ainda — baixe imagens de um site ou importe em Pastas."));
  List<View> tiles=new ArrayList<>();
  for(int i=0;i<folders.size();i++){final String f=folders.get(i);
   int n=st.list("imgs:"+f).size();
   tiles.add(Icons.menuTile(c,t,"▦",f+" ("+n+")",i,
    v->h.show(folderImages(h,f),f,()->folderImages(h,f))));}
  PinterestMenu.section(c,t,col,"Pastas",tiles);
  h.setPlusOptions(PlusOption.page("Imagem inferior","▭",
   ()->h.show(build(h),"Imagem inferior de início",()->build(h))));
  return Ui.scroll(c,col);
 }
 static View folderImages(Host h,String folder){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,folder,28,true));
  col.addView(Ui.sub(c,t,"Toque numa imagem para usar como inferior de início."));
  List<String> imgs=new ArrayList<>();
  for(String p:st.list("imgs:"+folder))if(new File(p).exists())imgs.add(p);
  if(imgs.isEmpty())col.addView(Ui.sub(c,t,"Pasta vazia."));
  // Grade reciclada: pasta grande nao cria uma view por imagem.
  GridView grid=new GridView(c);
  grid.setNumColumns(3);grid.setHorizontalSpacing(10);grid.setVerticalSpacing(10);
  grid.setSelector(new android.graphics.drawable.ColorDrawable(
   android.graphics.Color.TRANSPARENT));
  int cell=Math.max(240,c.getResources().getDisplayMetrics().widthPixels/3-36);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return imgs.size();}
   public Object getItem(int i){return imgs.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View convert,ViewGroup parent){
    ImageView iv=convert instanceof ImageView?(ImageView)convert:new ImageView(c);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    iv.setLayoutParams(new GridView.LayoutParams(-1,cell));
    iv.setContentDescription("Usar como imagem inferior");
    ImageLoader.into(iv,imgs.get(i),420);
    return iv;}});
  grid.setOnItemClickListener((parent,view,pos,id)->
   applyLocal(h,imgs.get(pos),"Pasta "+folder));
  col.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
  h.setPlusOptions(PlusOption.page("Pastas do app","▦",
   ()->h.show(folders(h),"Pastas do app",()->folders(h))));
  return col;
 }
 /** Busca nos sites salvos: filtra pelo nome/endereco e abre o site
  *  ja mirando a inferior — no + do site, "Usar imagem lida como
  *  inferior"; segurar numa imagem do site tambem oferece. */
 static View sites(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Buscar nos sites salvos",28,true));
  col.addView(Ui.sub(c,t,"Abra um site, role até a imagem e toque no + → "
   +"“Usar imagem lida como inferior” (ou segure numa imagem). "
   +"Ela baixa na maior qualidade e entra direto, sem passar por pasta."));
  EditText search=new EditText(c);
  search.setHint("Buscar site salvo…");
  search.setTextColor(t.text());search.setHintTextColor(t.sub());Ui.readableShadow(search,t);
  search.setSingleLine(true);search.setTextSize(t.scaledText(16));
  search.setTypeface(t.typeface(false));search.setPadding(24,20,24,20);
  col.addView(search);
  LinearLayout listBox=Ui.col(c);listBox.setPadding(0,0,0,0);col.addView(listBox);
  Runnable render=()->{
   listBox.removeAllViews();
   String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
   List<View> tiles=new ArrayList<>();int idx=0;
   for(String u:st.list("sites")){
    String label=st.s("sitename:"+u,"");
    if(label.isEmpty())label=u;
    if(!q.isEmpty()&&!label.toLowerCase(Locale.ROOT).contains(q)
     &&!u.toLowerCase(Locale.ROOT).contains(q))continue;
    final String url=u;final String name=label;
    tiles.add(Icons.menuTile(c,t,"◎",name,idx++,v->{
     if(SitesScreen.cleanUrl(url).isEmpty()){
      h.toast("Endereço inválido — edite em Sites");return;}
     markPending(st,PENDING_SITE);
     h.showNoFade(SitesScreen.browser(h,url),name);}));}
   if(tiles.isEmpty())listBox.addView(Ui.sub(c,t,
    st.list("sites").isEmpty()?"Nenhum site salvo ainda — salve em Sites pelo +."
     :"Nenhum site salvo com esse nome."));
   else PinterestMenu.section(c,t,listBox,"Sites salvos",tiles);};
  render.run();
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int n){}
   public void onTextChanged(CharSequence s,int a,int b,int n){render.run();}
   public void afterTextChanged(Editable s){}});
  h.setPlusOptions(PlusOption.page("Imagem inferior","▭",
   ()->h.show(build(h),"Imagem inferior de início",()->build(h))));
  return Ui.scroll(c,col);
 }
 /** Geracao por IA linkada ao Muse: pedido montado aqui, enviado
  *  pelo compartilhamento (escolher o Muse); a imagem gerada volta
  *  compartilhada p/ o VICTOR CRIA e entra como inferior, ou instala
  *  da galeria. Sem fingir conexao direta/login que o app nao tem. */
 static View ai(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Gerar com IA no Muse",28,true));
  col.addView(Ui.sub(c,t,"Descreva a imagem e envie o pedido ao Muse. "
   +"Quando ela ficar pronta lá, compartilhe a imagem de volta para o VICTOR CRIA — "
   +"ela entra direto como imagem inferior. Se preferir, salve na galeria e instale por aqui."));
  EditText prompt=new EditText(c);
  prompt.setHint("Descreva a imagem inferior…");
  prompt.setText(st.s("homeLowerAiPrompt",DEFAULT_PROMPT));
  prompt.setTextColor(t.text());prompt.setHintTextColor(t.sub());Ui.readableShadow(prompt,t);
  prompt.setMinLines(5);prompt.setGravity(Gravity.TOP);
  prompt.setTextSize(t.scaledText(16));prompt.setTypeface(t.typeface(false));
  prompt.setPadding(24,20,24,20);
  col.addView(prompt);
  boolean[] useCover={!st.s("cover","").isEmpty()
   &&new File(st.s("cover","")).exists()};
  Button coverBtn=Ui.pill(c,t,"",null);
  Runnable coverLabel=()->{coverBtn.setText(useCover[0]
   ?"✓ Enviar a capa como referência":"Enviar a capa como referência");
   Ui.restylePill(coverBtn,t,0,useCover[0]);};
  coverLabel.run();
  coverBtn.setOnClickListener(v->{
   if(st.s("cover","").isEmpty()||!new File(st.s("cover","")).exists()){
    h.toast("Sem foto de capa para referenciar");return;}
   useCover[0]=!useCover[0];coverLabel.run();});
  col.addView(coverBtn,new LinearLayout.LayoutParams(-1,-2));
  Button send=Ui.pill(c,t,"Enviar pedido ao Muse",v->{
   String text=prompt.getText().toString().trim();
   if(text.isEmpty()){h.toast("Descreva a imagem primeiro");return;}
   st.putS("homeLowerAiPrompt",text);
   markPending(st,PENDING_AI);
   try{
    Intent i=new Intent(Intent.ACTION_SEND);
    String cover=st.s("cover","");
    if(useCover[0]&&!cover.isEmpty()&&new File(cover).exists()){
     i.setType("image/*");
     i.putExtra(Intent.EXTRA_STREAM,android.net.Uri.parse(
      "content://com.victor.victorcria.novo.fileprovider/"
      +android.net.Uri.encode(new File(cover).getName())));
     i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }else i.setType("text/plain");
    i.putExtra(Intent.EXTRA_SUBJECT,"Imagem inferior — VICTOR CRIA");
    i.putExtra(Intent.EXTRA_TEXT,text);
    c.startActivity(Intent.createChooser(i,"Gerar no Muse"));
    Motion.activityFade(h.activity());
    h.toast("Escolha o Muse; a imagem que voltar entra como inferior");
   }catch(Exception e){h.toast("Sem app para enviar o pedido");}
  });
  col.addView(send,new LinearLayout.LayoutParams(-1,-2));
  Button install=Ui.pill(c,t,"Instalar imagem gerada da galeria",
   v->h.pickImage(37));
  col.addView(install,new LinearLayout.LayoutParams(-1,-2));
  if(pending(st,PENDING_AI)){
   col.addView(Ui.sub(c,t,"Aguardando a imagem do Muse — compartilhe ela para o VICTOR CRIA."));
   Button cancel=Ui.pill(c,t,"Cancelar espera",v->{
    clearPending(st);h.toast("Espera cancelada");h.rebuild();});
   col.addView(cancel,new LinearLayout.LayoutParams(-1,-2));}
  h.setPlusOptions(new PlusOption("Instalar da galeria","▣",()->h.pickImage(37)),
   PlusOption.page("Imagem inferior","▭",
    ()->h.show(build(h),"Imagem inferior de início",()->build(h))));
  return Ui.scroll(c,col);
 }
 /** Copia a escolhida p/ arquivo proprio (apagar da pasta nao apaga
  *  a inferior) validando que e imagem de verdade, fora da UI. */
 public static void applyLocal(Host h,String path,String source){
  ActionNet.io("homeLower:apply",()->{
   String saved=copyImage(h,path);
   h.activity().runOnUiThread(()->{
    if(h.activity().isFinishing()||h.activity().isDestroyed())return;
    if(saved==null){h.toast("Não consegui usar essa imagem");return;}
    applyPath(h,saved,source);
    h.toast("Imagem inferior aplicada");h.back();});});
 }
 static String copyImage(Host h,String path){
  File src=new File(path==null?"":path);
  if(!src.exists()||src.length()==0||src.length()>100L*1024*1024)return null;
  if(Ui.load(path,64)==null)return null; // nao e imagem legivel
  File dest=new File(h.store().dir("images"),"homelower"+System.nanoTime()+".img");
  try(InputStream in=new FileInputStream(src);
      OutputStream out=new FileOutputStream(dest)){
   byte[]buf=new byte[32768];int n;long total=0;
   while((n=in.read(buf))>0){total+=n;
    if(total>100L*1024*1024){out.close();dest.delete();return null;}
    out.write(buf,0,n);}
   return total>0?dest.getAbsolutePath():null;
  }catch(Exception e){dest.delete();return null;}
 }
 public static void applyPath(Host h,String path,String source){
  Store st=h.store();
  st.putS(KEY,path);st.putS(SOURCE_KEY,source==null?"":source);
  clearPending(st);
 }
 public static void markPending(Store st,String which){
  clearPending(st);
  st.putB(which,true);
  st.putS(PENDING_AT,String.valueOf(System.currentTimeMillis()));
 }
 public static boolean pending(Store st,String which){
  if(!st.b(which,false))return false;
  long at=0;try{at=Long.parseLong(st.s(PENDING_AT,"0"));}catch(Exception ignored){}
  if(at<=0||System.currentTimeMillis()-at>PENDING_MS){clearPending(st);return false;}
  return true;
 }
 public static void clearPending(Store st){
  st.putB(PENDING_AI,false);st.putB(PENDING_SITE,false);st.putS(PENDING_AT,"");
 }
}
