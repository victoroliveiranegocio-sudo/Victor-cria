package com.victor.victorcria.novo.sites;
import android.app.*;import android.content.*;import android.graphics.*;import android.view.*;import android.webkit.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.themes.HomeLowerImage;
import java.util.*;import java.io.*;import java.net.*;
import java.util.concurrent.*;
/** Sites salvos + navegador retido por site.
 *  1.38: WebView destruida de verdade ao excluir/editar o site (e
 *  teto de navegadores retidos, o mais antigo sai), leitura de
 *  imagens para ao sair da tela e nao acumula paradas, URL vazia/
 *  invalida nao entra, favicon com timeout/teto/thread, download
 *  rele a lista ao salvar (nao sobrescreve edicao concorrente),
 *  cookie nao segue redirect para outro host, WebChromeClient
 *  basico (alert/confirm/prompt, link em branco na mesma tela,
 *  esquemas externos) e bloqueador local de anuncios ligavel no
 *  + do site. (Historico de links nao e gravado: pedido novo.)
 *  1.56: crash "falhas continuas" ao abrir qualquer site — o
 *  shouldInterceptRequest roda FORA da thread da tela e chamava
 *  getUrl() na WebView a cada pedido de terceiro (metodo de View
 *  fora da UI derruba o processo). Agora o host da pagina e um
 *  snapshot volatile atualizado na UI e o interceptador nao toca
 *  na WebView; renderer morto tem teto de recarga (sem loop),
 *  navegador destruido retido na pilha reabre novo ao voltar e
 *  WebView escondida nao retoma JS/timer.
 *  1.58: retorno sem travadas duras fora de sincronismo (video
 *  dele: voltava ao ponto, mas em saltos visiveis). A tela da
 *  pagina e congelada (PixelCopy) no ato do toque que abre a
 *  imagem/outra aba e ao assentar a rolagem; ao voltar, esse
 *  congelado cobre a WebView no mesmo quadro do gesto, a
 *  restauracao acontece escondida embaixo dele e a revelacao
 *  so vem quando o ponto esta estavel — a tela ja retorna
 *  onde ele estava, sem pulo nenhum a vista.
 *  1.69: "Retornar ao app" sai direto (Host.leavePage), sem o
 *  interceptador de voltar andar no historico do site —
 *  Instagram nao executava e Google Imagens retrocedia.
 *  1.70: organizacao dos sites salvos no + (sitesLayout): Logo
 *  (grade atual, padrao), Conteudo Pinterest (masonry 2 colunas)
 *  e Conteudo Grade. Conteudo = snapshot da pagina atual onde
 *  ele estava (reaproveita o congelado PixelCopy da 1.58,
 *  persistido em files/site-snaps/<sha256(url)>.jpg, copia
 *  reduzida sem a faixa do +/chip; meta silenciosa
 *  sitesnap:<url>=millis), nome no canto inferior esquerdo
 *  dentro da miniatura, sombra difusa 50%, sem tile/borda.
 *  Sem snapshot: favicon/logo de reserva. So apresentacao:
 *  entrada/retorno/rolagem/login/lote nao mudam. Snapshot sai
 *  ao excluir/editar o site e orfaos sao podados.
 *  Seletor de pasta do aparelho (baixar lote/fonte) tenta
 *  ZArchiver antes do gestor nativo (zArchiverHost), mantendo
 *  o codigo 45/pending do DeviceFolders.
 *  1.72: Conteudo Pinterest vira o PADRAO dos Sites salvos
 *  (migracao unica sitesLayout172: quem estava em Logo pelo
 *  padrao antigo passa a ver o conteudo; depois a escolha no +
 *  volta a mandar). Site ainda sem snapshot nao fica so no
 *  icone: ao abrir Sites, a miniatura de conteudo e gerada
 *  sozinha (imagem principal da pagina atual salva, com os
 *  cookies do proprio site) e entra no cartao sem reabrir a
 *  tela; ao visitar o site, o snapshot real da pagina onde
 *  ele estava substitui essa previa. Captura reforçada:
 *  retangulo em coordenadas da janela, nova tentativa apos
 *  carregar, desenho da WebView como reserva se o PixelCopy
 *  falhar e quadro em branco nunca vira miniatura. */
public class SitesScreen{
 static final int MAX_BROWSERS=6;      // teto de WebViews retidas
 static final int MAX_SITES=200;
 static final int MAX_DOWNLOAD=1200;
 static final long MAX_FAVICON_BYTES=256L*1024;
 static final Object DOWNLOAD_LOCK=new Object();
 static final Set<String> favInFlight=
  Collections.synchronizedSet(new HashSet<>());
 static final Map<String,android.graphics.Bitmap> FAV_MEM=
  Collections.synchronizedMap(new LinkedHashMap<String,android.graphics.Bitmap>(32,0.75f,true){
   protected boolean removeEldestEntry(Map.Entry<String,android.graphics.Bitmap> e){
    return size()>80;}});
 static{ActionNet.registerCache("favicons",level->FAV_MEM.clear());}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);col.addView(Ui.text(c,t,"Sites salvos",28,true));
  List<String> sites=st.list("sites");
  if(sites.isEmpty())col.addView(Ui.sub(c,t,"Toque + para salvar um link"));
  // 1.72: migracao unica p/ o novo padrao. Silenciosa (sem
  // reconstruir a tela que esta nascendo); depois dela, a
  // organizacao escolhida no + e respeitada, inclusive Logo.
  if(!st.b("sitesLayout172",false))
   st.p.edit().putString("sitesLayout","conteudo")
    .putBoolean("sitesLayout172",true).apply();
  String layout=sitesLayout(st);
  if(!layout.equals("logo")&&!sites.isEmpty()){
   addContentTiles(h,col,sites,layout);
   pruneSnapshots(st,sites);
  }else{
  java.util.List<View> tiles=new ArrayList<>();
  for(int i=0;i<sites.size();i++){final String u=sites.get(i);final int idx=i;
   String host=hostOf(u);
   String label=st.s("sitename:"+u,host.isEmpty()?u:host)
    +(st.b("fontsite:"+u,false)?" · fontes":"");
   LinearLayout tile=Icons.tile(c,t,"◎",label,i,v->{
    if(cleanUrl(u).isEmpty()){h.toast("Endereço inválido — segure para editar ou excluir");return;}
    h.showNoFade(browser(h,u),label);});
   // favicon real com cache, fora da UI, sem mudar o layout
   ImageView iv=null; // procura, nao presume filho 0
   for(int k=0;k<tile.getChildCount();k++)
    if(tile.getChildAt(k) instanceof ImageView){iv=(ImageView)tile.getChildAt(k);break;}
   if(iv!=null&&!host.isEmpty())loadFavicon(h,host,iv);
   tile.setOnLongClickListener(v->{siteOptions(h,u,idx);return true;});
   tiles.add(tile);}
  Ui.grid(c,col,tiles,2);
  }
  h.setPlusOptions(
   new PlusOption("Salvar site","＋",()->saveSiteDialog(h,false)),
   new PlusOption("Salvar site de fontes","Aa",()->saveSiteDialog(h,true)),
   new PlusOption("Organização dos sites","▦",
    ()->sitesLayoutDialog(h)));
  return Ui.scroll(c,col);
 }
 static final String[][] SITE_LAYOUTS={
  {"conteudo","Conteúdo · Pinterest (padrão)"},
  {"conteudo-grade","Conteúdo · Grade"},
  {"logo","Logo"}};
 /** Organizacao guardada; sem chave/invalida = Conteudo
  *  Pinterest, o padrao desde a 1.72 (nunca volta p/ Logo
  *  sozinho: Logo so se ele escolher no +). */
 public static String sitesLayout(Store st){
  String v=st.s("sitesLayout","conteudo");
  for(String[] l:SITE_LAYOUTS)if(l[0].equals(v))return v;
  return "conteudo";}
 static void sitesLayoutDialog(Host h){
  Store st=h.store();String cur=sitesLayout(st);
  String[] labels=new String[SITE_LAYOUTS.length];
  for(int i=0;i<SITE_LAYOUTS.length;i++)
   labels[i]=(SITE_LAYOUTS[i][0].equals(cur)?"✓ ":"")
    +SITE_LAYOUTS[i][1];
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Organização dos sites salvos")
   .setItems(labels,(d,w)->{
    st.putS("sitesLayout",SITE_LAYOUTS[w][0]);
    h.toast("Sites: "+SITE_LAYOUTS[w][1]);h.rebuild();}));}
 // ---- snapshot da pagina atual (miniatura de conteudo) ----
 /** Chave canonica do snapshot: a lista pode guardar o endereco
  *  como veio de backup/compartilhamento e o navegador abre a
  *  forma limpa — sem canonicalizar, o snapshot gravado ao
  *  visitar nunca casava com o cartao e ficava so o icone. */
 static String snapshotKey(String url){
  String clean=cleanUrl(url);
  return clean.isEmpty()?(url==null?"":url.trim()):clean;}
 static File snapshotFile(Store st,String url){
  return new File(st.dir("site-snaps"),
   sha256(snapshotKey(url))+".jpg");}
 static String sha256(String v){
  try{byte[] h=java.security.MessageDigest.getInstance("SHA-256")
    .digest(v.getBytes("UTF-8"));
   StringBuilder b=new StringBuilder();
   for(byte x:h)b.append(String.format("%02x",x));
   return b.toString();}
  catch(Exception e){return Integer.toHexString(v.hashCode());}}
 static final Map<String,Long> SNAP_LAST=new ConcurrentHashMap<>();
 static final Set<String> SNAP_INFLIGHT=
  Collections.newSetFromMap(new ConcurrentHashMap<>());
 /** Persiste copia reduzida do congelado (sem a faixa inferior do
  *  +/chip). Throttle de 20s fora das saidas (force); escrita na
  *  lane IO, meta silenciosa (nunca reconstrói a tela do site). */
 static void persistSnapshot(Store st,String rootUrl,
   Bitmap frozen,boolean force){
  try{
   if(st==null||rootUrl==null||frozen==null||frozen.isRecycled())
    return;
   rootUrl=snapshotKey(rootUrl);
   if(rootUrl.isEmpty()||isBlankFrame(frozen))return;
   long now=System.currentTimeMillis();
   Long last=SNAP_LAST.get(rootUrl);
   if(!force&&last!=null&&now-last<20000)return;
   if(!SNAP_INFLIGHT.add(rootUrl))return;
   int w=frozen.getWidth(),hgt=(int)(frozen.getHeight()*0.90f);
   if(w<=0||hgt<=0){SNAP_INFLIGHT.remove(rootUrl);return;}
   int tw=Math.min(420,w);
   int th=Math.max(1,Math.round(hgt*(float)tw/w));
   Bitmap copy=Bitmap.createBitmap(tw,th,Bitmap.Config.ARGB_8888);
   Canvas cv=new Canvas(copy);
   Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
   cv.drawBitmap(frozen,new Rect(0,0,w,hgt),
    new Rect(0,0,tw,th),paint);
   final String snapUrl=rootUrl;
   File out=snapshotFile(st,rootUrl);
   ActionNet.io(null,()->{
    try{
     File tmp=new File(out.getParentFile(),
      out.getName()+"."+System.nanoTime()+".tmp");
     try(FileOutputStream fos=new FileOutputStream(tmp)){
      if(!copy.compress(Bitmap.CompressFormat.JPEG,78,fos))
       tmp.delete();}
     if(tmp.exists()&&tmp.length()>0){
      if(!tmp.renameTo(out)){out.delete();tmp.renameTo(out);}
      if(out.exists()&&out.length()>0){
       // So marca o throttle DEPOIS de gravar: falha de escrita
       // nao pode bloquear a proxima tentativa por 20s.
       SNAP_LAST.put(snapUrl,now);
       st.p.edit().putString("sitesnap:"+snapUrl,
        String.valueOf(now)).apply();
       ImageLoader.invalidate(out.getAbsolutePath());}}
     else tmp.delete();
    }catch(Exception ignored){}
    finally{copy.recycle();SNAP_INFLIGHT.remove(snapUrl);}});
  }catch(Throwable ignored){SNAP_INFLIGHT.remove(snapshotKey(rootUrl));}}
 /** Quadro em branco/transparente (pagina ainda carregando ou
  *  captura que falhou) nunca vira miniatura de conteudo. */
 static boolean isBlankFrame(Bitmap bmp){
  try{
   if(bmp==null||bmp.isRecycled())return true;
   int w=bmp.getWidth(),h=bmp.getHeight();
   if(w<8||h<8)return true;
   int opaque=0,samples=0,min=255,max=0;
   for(int gy=1;gy<32;gy++)for(int gx=1;gx<24;gx++){
    int px=bmp.getPixel(w*gx/24,h*gy/32);samples++;
    if(Color.alpha(px)>24){
     opaque++;
     int lum=(Color.red(px)*3+Color.green(px)*6+Color.blue(px))/10;
     if(lum<min)min=lum;if(lum>max)max=lum;}}
   return opaque<samples/2||max-min<6;
  }catch(Throwable ignored){return false;}}
 static void deleteSnapshot(Store st,String url){
  String key=snapshotKey(url);
  try{snapshotFile(st,url).delete();}catch(Exception ignored){}
  SNAP_LAST.remove(key);SNAP_FETCH_LAST.remove(key);
  st.p.edit().remove("sitesnap:"+key)
   .remove("sitesnaptry:"+key).apply();}
 /** Snapshot de site excluido/editado nao fica orfao escondido. */
 static void pruneSnapshots(Store st,List<String> sites){
  Set<String> keep=new HashSet<>();
  for(String u:sites)keep.add(sha256(snapshotKey(u))+".jpg");
  ActionNet.io("sitesnap:prune",()->{
   try{File[] files=st.dir("site-snaps").listFiles();
    if(files==null)return;
    for(File f:files){
     if(f.getName().endsWith(".tmp")){
      if(System.currentTimeMillis()-f.lastModified()>3600000L)
       f.delete(); // escrita em andamento nao e orfao
      continue;}
     if(!keep.contains(f.getName()))f.delete();}}
   catch(Exception ignored){}});}
 /** Miniaturas de conteudo: Pinterest (masonry, altura pelo
  *  aspecto do snapshot) ou grade 2 colunas de altura fixa. */
 static void addContentTiles(Host h,LinearLayout col,
   List<String> sites,String layout){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  boolean pinterest=layout.equals("conteudo");
  int usable=c.getResources().getDisplayMetrics().widthPixels-56;
  int cellW=pinterest?(usable-12)/2:usable/2-20;
  float[] fallback={1.15f,1.40f,1.25f,1.55f};
  List<View> tiles=new ArrayList<>();
  List<Integer> heights=new ArrayList<>();
  for(int i=0;i<sites.size();i++){
   String u=sites.get(i);String host=hostOf(u);
   String label=st.s("sitename:"+u,host.isEmpty()?u:host)
    +(st.b("fontsite:"+u,false)?" · fontes":"");
   File snap=snapshotFile(st,u);
   float ratio=fallback[i%fallback.length];boolean has=false;
   if(snap.exists()&&snap.length()>0){
    BitmapFactory.Options o=new BitmapFactory.Options();
    o.inJustDecodeBounds=true;
    BitmapFactory.decodeFile(snap.getAbsolutePath(),o);
    if(o.outWidth>0&&o.outHeight>0){has=true;
     ratio=Math.max(0.85f,Math.min(1.85f,
      (float)o.outHeight/o.outWidth));}
    else snap.delete(); // ilegivel: volta ao favicon, sem fantasma
   }
   int height=pinterest?Math.round(cellW*ratio)
    :Math.round(cellW*1.25f);
   tiles.add(contentTile(h,u,label,i,has?snap:null));
   heights.add(height);}
  if(!pinterest){
   for(int i=0;i<tiles.size();i++)
    tiles.get(i).setLayoutParams(
     new LinearLayout.LayoutParams(-1,heights.get(i)));
   Ui.grid(c,col,tiles,2);return;}
  LinearLayout row=Ui.row(c);row.setGravity(Gravity.TOP);
  LinearLayout[] cols={new LinearLayout(c),new LinearLayout(c)};
  int[] colH={0,0};
  for(int k=0;k<2;k++){
   cols[k].setOrientation(LinearLayout.VERTICAL);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
   lp.setMargins(k==0?0:6,0,k==0?6:0,0);
   row.addView(cols[k],lp);}
  for(int i=0;i<tiles.size();i++){
   int target=colH[0]<=colH[1]?0:1;
   LinearLayout.LayoutParams lp=
    new LinearLayout.LayoutParams(-1,heights.get(i));
   lp.setMargins(0,0,0,12);
   cols[target].addView(tiles.get(i),lp);
   colH[target]+=heights.get(i)+12;}
  col.addView(row);}
 /** Cartao de conteudo: snapshot preenchendo, nome no canto
  *  inferior esquerdo dentro da miniatura (sombra difusa 50% do
  *  Ui.text, sem tile/borda). Sem snapshot ainda: favicon so
  *  enquanto a miniatura de conteudo e gerada sozinha (1.72) —
  *  ela entra neste mesmo cartao, sem reabrir a tela. */
 static View contentTile(Host h,String u,String label,int idx,
   File snap){
  Context c=h.activity();Theme t=h.theme();
  FrameLayout f=new FrameLayout(c);
  f.setContentDescription(label);
  ImageView bg=new ImageView(c);
  bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
  f.addView(bg,new FrameLayout.LayoutParams(-1,-1));
  if(snap!=null)ImageLoader.into(bg,snap.getAbsolutePath(),420);
  else{
   bg.setImageDrawable(Icons.icon("◎",idx,t));
   String host=hostOf(u);
   ImageView fav=null;
   if(!host.isEmpty()){
    fav=new ImageView(c);
    fav.setScaleType(ImageView.ScaleType.CENTER_CROP);
    FrameLayout.LayoutParams fl=
     new FrameLayout.LayoutParams(110,110,Gravity.CENTER);
    f.addView(fav,fl);
    loadFavicon(h,host,fav);}
   // Conteudo de verdade, nao so o icone: gera a miniatura da
   // pagina atual salva e troca neste cartao quando chegar.
   ensureContentThumb(h,u,bg,fav);}
  TextView name=Ui.text(c,t,label,14,true);
  name.setMaxLines(2);
  name.setEllipsize(android.text.TextUtils.TruncateAt.END);
  name.setPadding(16,8,16,12);
  FrameLayout.LayoutParams nl=new FrameLayout.LayoutParams(
   -1,-2,Gravity.BOTTOM|Gravity.START);
  f.addView(name,nl);
  f.setOnClickListener(v->{
   if(cleanUrl(u).isEmpty()){
    h.toast("Endereço inválido — segure para editar ou excluir");
    return;}
   h.showNoFade(browser(h,u),label);});
  f.setOnLongClickListener(v->{siteOptions(h,u,idx);return true;});
  return f;}
 // ---- miniatura de conteudo gerada sozinha (1.72) ----
 // Site salvo antes da 1.70 (ou nunca aberto depois dela) nao tem
 // snapshot: sem isto o cartao Pinterest ficava so no icone, como
 // no print dele. Ao abrir Sites, busca a imagem principal da
 // pagina atual salva (og:image/twitter:image/imagem grande da
 // pagina, com os cookies do proprio site) e grava como previa
 // no mesmo arquivo do snapshot; visitar o site depois substitui
 // pela captura real da pagina onde ele estava. Tentativa com
 // respiro de 6h por site, tetos de tamanho/tempo e lane da rede:
 // nao vira dreno nem polling em segundo plano.
 static final Map<String,Long> SNAP_FETCH_LAST=new ConcurrentHashMap<>();
 static final Set<String> SNAP_FETCH_INFLIGHT=
  Collections.newSetFromMap(new ConcurrentHashMap<>());
 static void ensureContentThumb(Host h,String u,ImageView bg,
   ImageView fav){
  try{
   Store st=h.store();String key=snapshotKey(u);
   if(key.isEmpty()||cleanUrl(key).isEmpty())return;
   File out=snapshotFile(st,key);
   if(out.exists()&&out.length()>0){
    bg.post(()->{if(bg.isAttachedToWindow()){
     ImageLoader.into(bg,out.getAbsolutePath(),420);
     if(fav!=null)fav.setVisibility(View.GONE);}});
    return;}
   long now=System.currentTimeMillis();
   long last=Math.max(SNAP_FETCH_LAST.getOrDefault(key,0L),
    st.p.getLong("sitesnaptry:"+key,0L));
   if(now-last<6L*3600*1000)return;
   // Teto de geracoes simultaneas: lista grande nao baixa todas
   // as paginas de uma vez; as proximas entram ao reabrir Sites.
   if(SNAP_FETCH_INFLIGHT.size()>=12)return;
   if(!SNAP_FETCH_INFLIGHT.add(key))return;
   SNAP_FETCH_LAST.put(key,now);
   ActionNet.io("thumb:sitesnap:"+sha256(key),()->{
    boolean ok=false;
    try{ok=fetchContentThumb(st,key,out);}
    catch(Throwable ignored){}
    finally{
     SNAP_FETCH_INFLIGHT.remove(key);
     try{st.p.edit().putLong("sitesnaptry:"+key,now).apply();}
     catch(Exception ignored){}}
    if(ok)bg.post(()->{if(bg.isAttachedToWindow()){
     ImageLoader.invalidate(out.getAbsolutePath());
     ImageLoader.into(bg,out.getAbsolutePath(),420);
     if(fav!=null)fav.setVisibility(View.GONE);}});});
  }catch(Throwable ignored){}}
 static class FetchResult{String url;byte[] bytes;}
 /** Baixa com teto, redirect manual e cookie so p/ o host do
  *  proprio site (login dele nao vaza p/ terceiro). */
 static FetchResult fetchBytes(String url,String cookieHost,
   int maxBytes,String accept){
  String cur=cleanUrl(url);
  for(int hop=0;hop<6&&!cur.isEmpty();hop++){
   HttpURLConnection cn=null;
   try{
    cn=(HttpURLConnection)new URL(cur).openConnection();
    cn.setInstanceFollowRedirects(false);
    cn.setConnectTimeout(8000);cn.setReadTimeout(12000);
    cn.setRequestProperty("User-Agent",
     "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 "
     +"(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
    cn.setRequestProperty("Accept",accept);
    cn.setRequestProperty("Accept-Language","pt-BR,pt;q=0.9,en;q=0.7");
    if(cookieHost!=null&&cookieHost.equals(hostOf(cur))){
     try{String cookie=android.webkit.CookieManager
       .getInstance().getCookie(cur);
      if(cookie!=null&&!cookie.isEmpty())
       cn.setRequestProperty("Cookie",cookie);}
     catch(Throwable ignored){}}
    int code=cn.getResponseCode();
    if(code>=300&&code<400){
     String loc=cn.getHeaderField("Location");
     if(loc==null||loc.trim().isEmpty())return null;
     cur=resolveUrl(cur,loc.trim());continue;}
    if(code<200||code>=300)return null;
    long len=cn.getContentLengthLong();
    if(len>maxBytes)return null;
    try(InputStream in=cn.getInputStream();
        ByteArrayOutputStream bos=new ByteArrayOutputStream()){
     byte[] buf=new byte[32768];int n,total=0;
     while((n=in.read(buf))>0){
      total+=n;if(total>maxBytes)return null;
      bos.write(buf,0,n);}
     if(total==0)return null;
     FetchResult r=new FetchResult();r.url=cur;
     r.bytes=bos.toByteArray();return r;}
   }catch(Exception e){return null;}
   finally{if(cn!=null)cn.disconnect();}
  }
  return null;}
 static String resolveUrl(String base,String ref){
  try{
   if(ref==null)return "";
   String r=ref.trim().replace(" ","%20")
    .replace("&amp;","&").replace("&#38;","&");
   if(r.isEmpty()||r.startsWith("data:")||r.startsWith("blob:")
     ||r.startsWith("javascript:"))return "";
   String out=new URI(base).resolve(r).toString();
   return cleanUrl(out);
  }catch(Exception e){return "";}}
 static String attrOf(String tag,String name){
  java.util.regex.Matcher m=java.util.regex.Pattern.compile(
   "(?i)\\b"+name+"\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))")
   .matcher(tag);
  if(!m.find())return "";
  for(int i=1;i<=3;i++)if(m.group(i)!=null)return m.group(i);
  return "";}
 /** Imagens candidatas a conteudo, em ordem de preferencia. */
 static List<String> contentImageCandidates(String html,String base){
  LinkedHashSet<String> out=new LinkedHashSet<>();
  if(html==null)return new ArrayList<>(out);
  String[] metaKeys={"og:image:secure_url","og:image",
   "twitter:image","twitter:image:src"};
  java.util.regex.Matcher metas=java.util.regex.Pattern.compile(
   "(?is)<meta\\b[^>]*>").matcher(html);
  Map<String,String> meta=new HashMap<>();
  while(metas.find()){
   String tag=metas.group();
   String k=attrOf(tag,"property");
   if(k.isEmpty())k=attrOf(tag,"name");
   String v=attrOf(tag,"content");
   if(!k.isEmpty()&&!v.isEmpty()&&!meta.containsKey(k.toLowerCase(Locale.ROOT)))
    meta.put(k.toLowerCase(Locale.ROOT),v);}
  for(String k:metaKeys){
   String v=resolveUrl(base,meta.get(k));
   if(!v.isEmpty())out.add(v);}
  java.util.regex.Matcher links=java.util.regex.Pattern.compile(
   "(?is)<link\\b[^>]*>").matcher(html);
  while(links.find()){
   String tag=links.group();
   if(attrOf(tag,"rel").toLowerCase(Locale.ROOT).contains("image_src")){
    String v=resolveUrl(base,attrOf(tag,"href"));
    if(!v.isEmpty())out.add(v);}}
  // Imagens da pagina: maior area declarada primeiro, sem
  // logo/icone/sprite/avatar/placeholder virando "conteudo".
  List<String[]> imgs=new ArrayList<>();
  java.util.regex.Matcher tags=java.util.regex.Pattern.compile(
   "(?is)<img\\b[^>]*>").matcher(html);
  int order=0;
  while(tags.find()&&order<400){
   String tag=tags.group();order++;
   String src=attrOf(tag,"data-original");
   if(src.isEmpty())src=attrOf(tag,"data-src");
   if(src.isEmpty())src=attrOf(tag,"data-lazy-src");
   if(src.isEmpty())src=attrOf(tag,"src");
   if(src.isEmpty()){
    String ss=attrOf(tag,"srcset");
    if(!ss.isEmpty())src=ss.split(",")[0].trim().split("\\s+")[0];}
   String v=resolveUrl(base,src);
   if(v.isEmpty())continue;
   String low=v.toLowerCase(Locale.ROOT);
   if(low.contains("logo")||low.contains("favicon")
     ||low.contains("sprite")||low.contains("avatar")
     ||low.contains("placeholder")||low.contains("blank.")
     ||low.contains("pixel")||low.contains("tracking"))continue;
   int w=parseInt(attrOf(tag,"width")),hh=parseInt(attrOf(tag,"height"));
   if((w>0&&w<200)||(hh>0&&hh<120))continue;
   imgs.add(new String[]{String.valueOf((long)w*hh),String.valueOf(order),v});}
  imgs.sort((a,b)->{
   long d=Long.parseLong(b[0])-Long.parseLong(a[0]);
   return d!=0?(d>0?1:-1):Integer.compare(
    Integer.parseInt(a[1]),Integer.parseInt(b[1]));});
  for(String[] im:imgs)out.add(im[2]);
  return new ArrayList<>(out);}
 static int parseInt(String v){
  try{return Integer.parseInt(v.replaceAll("[^0-9]",""));}
  catch(Exception e){return 0;}}
 static boolean fetchContentThumb(Store st,String key,File out){
  String page=cleanUrl(st.s("lasturl:"+key,key));
  if(page.isEmpty())page=key;
  List<String> pages=new ArrayList<>();
  pages.add(page);if(!page.equals(key))pages.add(key);
  for(String p:pages){
   FetchResult html=fetchBytes(p,hostOf(p),1536*1024,
    "text/html,application/xhtml+xml");
   if(html==null)continue;
   String text=new String(html.bytes,java.nio.charset.StandardCharsets.UTF_8);
   List<String> cands=contentImageCandidates(text,html.url);
   int tried=0;
   for(String cand:cands){
    if(++tried>6)break;
    FetchResult img=fetchBytes(cand,hostOf(p),8*1024*1024,
     "image/avif,image/webp,image/png,image/jpeg,image/*");
    if(img==null)continue;
    if(saveContentThumb(st,key,out,img.bytes))return true;}}
  return false;}
 static boolean saveContentThumb(Store st,String key,File out,
   byte[] bytes){
  try{
   BitmapFactory.Options bo=new BitmapFactory.Options();
   bo.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(bytes,0,bytes.length,bo);
   if(bo.outWidth<240||bo.outHeight<160)return false;
   int sample=1;
   while(bo.outWidth/sample>840||bo.outHeight/sample>840)sample*=2;
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inSampleSize=sample;
   Bitmap bmp=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
   if(bmp==null||isBlankFrame(bmp)){
    if(bmp!=null)bmp.recycle();return false;}
   int tw=Math.min(420,bmp.getWidth());
   int th=Math.max(1,Math.round(
    bmp.getHeight()*(float)tw/bmp.getWidth()));
   Bitmap copy=Bitmap.createBitmap(tw,th,Bitmap.Config.ARGB_8888);
   Canvas cv=new Canvas(copy);cv.drawColor(Color.WHITE);
   cv.drawBitmap(bmp,new Rect(0,0,bmp.getWidth(),bmp.getHeight()),
    new Rect(0,0,tw,th),new Paint(Paint.FILTER_BITMAP_FLAG));
   bmp.recycle();
   File tmp=new File(out.getParentFile(),
    out.getName()+"."+System.nanoTime()+".tmp");
   boolean wrote=false;
   try(FileOutputStream fos=new FileOutputStream(tmp)){
    wrote=copy.compress(Bitmap.CompressFormat.JPEG,82,fos);}
   copy.recycle();
   if(!wrote||!tmp.exists()||tmp.length()==0){tmp.delete();return false;}
   if(!tmp.renameTo(out)){out.delete();tmp.renameTo(out);}
   if(!out.exists()||out.length()==0)return false;
   st.p.edit().putString("sitesnap:"+key,
    String.valueOf(System.currentTimeMillis())).apply();
   ImageLoader.invalidate(out.getAbsolutePath());
   return true;
  }catch(Throwable ignored){return false;}}
 /** Salvar link em Sites; site de fontes fica marcado e, ao baixar
  *  fonte dele, o app pergunta FONTES/nova pasta/instalar. */
 static void saveSiteDialog(Host h,boolean fontSite){
  EditText e=new EditText(h.activity());e.setHint("https://…");
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle(fontSite?"Salvar site de fontes":"Salvar site").setView(e)
   .setPositiveButton("Salvar",(d,w)->{
    String u=cleanUrl(e.getText().toString());
    if(u.isEmpty()){h.toast("Endereço inválido");return;}
    if(!saveSite(h,u)){h.toast("Limite de "+MAX_SITES+" sites salvos");return;}
    if(fontSite)h.store().putB("fontsite:"+u,true);
    h.toast(fontSite?"Site de fontes salvo":"Site salvo");h.rebuild();})
   .setNegativeButton("Cancelar",null));}
 /** Favicon: timeout curto, teto de bytes, thread limitada e marca
  *  de falha (7 dias) para nao tentar baixar de novo a cada abertura
  *  da pagina quando o site nao tem favicon legivel. */
 static void loadFavicon(Host h,String host,ImageView iv){
  iv.setTag(host);
  android.graphics.Bitmap mem=FAV_MEM.get(host);
  if(mem!=null){iv.setImageBitmap(mem);return;}
  Store st=h.store();
  String safe=host.replaceAll("[^A-Za-z0-9.-]","_");
  File fav=new File(st.dir("favicons"),safe+".img");
  File miss=new File(st.dir("favicons"),safe+".miss");
  // Lane da rede com chave por host: dedupe do mesmo favicon.
  com.victor.victorcria.novo.core.ActionNet.io("fav:"+host,()->{
   android.graphics.Bitmap bmp=null;
   if(fav.exists()&&fav.length()>0&&fav.length()<=MAX_FAVICON_BYTES)
    bmp=Ui.load(fav.getAbsolutePath(),128);
   if(bmp==null){
    if(fav.exists())fav.delete(); // ilegivel ou acima do teto
    boolean recentMiss=miss.exists()
     &&System.currentTimeMillis()-miss.lastModified()<7L*24*3600*1000;
    if(!recentMiss&&favInFlight.add(host)){
     try{
      for(String path:new String[]{"/favicon.ico","/favicon.png",
          "/apple-touch-icon.png"}){
       bmp=fetchFavicon(host,path,fav);
       if(bmp!=null)break;}
      if(bmp!=null)miss.delete();
      else{try{miss.createNewFile();
        miss.setLastModified(System.currentTimeMillis());}
       catch(Exception ignored){}}
     }finally{favInFlight.remove(host);}
    }
   }
   if(bmp!=null){FAV_MEM.put(host,bmp);
    final android.graphics.Bitmap done=bmp;
    iv.post(()->{if(host.equals(iv.getTag())){
     iv.setImageBitmap(done);
     if(iv.isShown()&&iv.getDrawable()!=null){
      iv.getDrawable().setAlpha(0);
      Motion.alphaAnimator(a->{if(iv.getDrawable()!=null)
       iv.getDrawable().setAlpha(
        Math.round(255f*(Float)a.getAnimatedValue()));}).start();}}});}
  });
 }
 static android.graphics.Bitmap fetchFavicon(String host,String path,File fav){
  File tmp=new File(fav.getParentFile(),fav.getName()+"."+System.nanoTime()+".tmp");
  HttpURLConnection cn=null;
  try{cn=(HttpURLConnection)new URL("https://"+host+path).openConnection();
   cn.setConnectTimeout(5000);cn.setReadTimeout(5000);
   cn.setInstanceFollowRedirects(true);
   cn.setRequestProperty("User-Agent",
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
   int code=cn.getResponseCode();
   if(code<200||code>=300)return null;
   if(cn.getContentLengthLong()>MAX_FAVICON_BYTES)return null;
   InputStream in=cn.getInputStream();
   FileOutputStream out=new FileOutputStream(tmp);
   byte[]buf=new byte[4096];int n;long total=0;boolean tooBig=false;
   while((n=in.read(buf))>0){total+=n;
    if(total>MAX_FAVICON_BYTES){tooBig=true;break;}out.write(buf,0,n);}
   out.close();in.close();
   if(tooBig||tmp.length()==0){tmp.delete();return null;}
   android.graphics.Bitmap bmp=Ui.load(tmp.getAbsolutePath(),128);
   if(bmp==null){tmp.delete();return null;} // .ico nao decodifica: tenta o proximo
   if(!tmp.renameTo(fav)){tmp.delete();return bmp;}
   return bmp;
  }catch(Exception e){tmp.delete();return null;}
  finally{if(cn!=null)cn.disconnect();}
 }
 static String hostOf(String u){
  if(u==null)return "";
  String s=u.trim();
  int scheme=s.indexOf("://");if(scheme>=0)s=s.substring(scheme+3);
  int end=s.length();
  for(char ch:new char[]{'/','?','#'}){
   int at=s.indexOf(ch);if(at>=0&&at<end)end=at;}
  s=s.substring(0,end);
  int at=s.lastIndexOf('@');if(at>=0)s=s.substring(at+1);
  if(s.startsWith("[")){int close=s.indexOf(']');
   return close>0?s.substring(1,close):"";}
  int colon=s.indexOf(':');if(colon>=0)s=s.substring(0,colon);
  return s.toLowerCase(Locale.ROOT);
 }
 /** URL vazia/invalida devolve "": sem esquema estranho
  *  (javascript:, file:, data:, intent:), host precisa existir e
  *  ter ponto (ou localhost). */
 public static String cleanUrl(String u){
  if(u==null)return "";u=u.trim();
  int sp=u.indexOf(' ');if(sp>0)u=u.substring(0,sp);
  if(u.isEmpty())return "";
  for(int i=0;i<u.length();i++){char ch=u.charAt(i);
   if(ch<=32||ch=='<'||ch=='>'||ch=='"'||ch=='\'')return "";}
  if(u.startsWith("//"))u="https:"+u;
  java.util.regex.Matcher m=java.util.regex.Pattern
   .compile("^([A-Za-z][A-Za-z0-9+.-]*):").matcher(u);
  if(m.find()){
   String scheme=m.group(1).toLowerCase(Locale.ROOT);
   if(!scheme.equals("http")&&!scheme.equals("https"))return "";
   if(!u.substring(m.end()).startsWith("//"))return "";
  }else u="https://"+u;
  String host=hostOf(u);
  if(host.isEmpty())return "";
  if(host.contains(":"))return u; // IPv6 entre colchetes
  if(!host.equals("localhost")&&!host.contains("."))return "";
  if(host.startsWith(".")||host.endsWith(".")||host.contains(".."))return "";
  for(String label:host.split("\\."))
   if(label.isEmpty()||label.startsWith("-")||label.endsWith("-")
     ||!label.matches("[A-Za-z0-9_-]+"))return "";
  // porta, se houver, precisa ser numero valido
  String authority=u.substring(u.indexOf("://")+3);
  int end=authority.length();
  for(char ch:new char[]{'/','?','#'}){
   int at=authority.indexOf(ch);if(at>=0&&at<end)end=at;}
  authority=authority.substring(0,end);
  int at=authority.lastIndexOf('@');
  if(at>=0)authority=authority.substring(at+1);
  if(!authority.startsWith("[")){
   int colon=authority.indexOf(':');
   if(colon>=0){String port=authority.substring(colon+1);
    try{int p=Integer.parseInt(port);
     if(p<1||p>65535)return "";}
    catch(Exception e){return "";}}}
  u=u.replaceAll("([?&])(utm_[^=&]+|fbclid|igshid|si)=[^&]*&?","$1")
     .replaceAll("[?&]$","");
  return u;}
 public static boolean saveSite(Host h,String raw){
  String u=cleanUrl(raw);if(u.isEmpty())return false;
  List<String> s=h.store().list("sites");
  if(s.contains(u))return true;
  if(s.size()>=MAX_SITES)return false;
  s.add(u);h.store().list("sites",s);return true;}
 public static void downloadUrls(Host h,List<String> urls){
  String origin=urls==null||urls.isEmpty()?"":urls.get(0);
  chooseFolder(h,urls,null,"",origin);}
 static void siteOptions(Host h,String u,int idx){
  Context c=h.activity();Store st=h.store();
  boolean fontSite=st.b("fontsite:"+u,false);
  String[] opts={"Renomear","Editar endereço","Copiar link","Mover para cima","Mover para baixo","Excluir site",
   fontSite?"Desmarcar site de fontes":"Marcar como site de fontes"};
  Motion.showDialog(new AlertDialog.Builder(c).setTitle(u)
   .setItems(opts,(d,w)->{List<String> s=st.list("sites");
    int at=s.indexOf(u); // indice real, nao o da tela velha
    if(w==0){EditText e=new EditText(c);e.setText(st.s("sitename:"+u,""));
     Motion.showDialog(new AlertDialog.Builder(c).setTitle("Nome do site").setView(e)
      .setPositiveButton("Salvar",(dd,ww)->{st.putS("sitename:"+u,e.getText().toString().trim());h.rebuild();})
      .setNegativeButton("Cancelar",null));}
    else if(w==1){EditText e=new EditText(c);e.setText(u);
     Motion.showDialog(new AlertDialog.Builder(c).setTitle("Editar endereço").setView(e)
      .setPositiveButton("Salvar",(dd,ww)->{
       String nu=cleanUrl(e.getText().toString());
       if(nu.isEmpty()){h.toast("Endereço inválido");return;}
       if(nu.equals(u))return;
       List<String> cur=st.list("sites");int pos=cur.indexOf(u);
       if(cur.contains(nu)){if(pos>=0)cur.remove(pos);} // sem duplicar
       else if(pos>=0)cur.set(pos,nu);else cur.add(nu);
       st.list("sites",cur);
       String nm=st.s("sitename:"+u,"");
       if(!nm.isEmpty())st.putS("sitename:"+nu,nm);
       st.putS("sitename:"+u,"");
       if(st.b("fontsite:"+u,false)){st.putB("fontsite:"+nu,true);
        st.putB("fontsite:"+u,false);}
       deleteSnapshot(st,u); // conteudo era do endereco velho
       destroyBrowser(u);destroyBrowser(nu); // WebView velha morre
       h.rebuild();})
      .setNegativeButton("Cancelar",null));}
    else if(w==2){android.content.ClipboardManager cm=
      (android.content.ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
     if(cm!=null)cm.setPrimaryClip(android.content.ClipData.newPlainText("link",u));
     h.toast("Link copiado");}
    else if(w==3&&at>0){Collections.swap(s,at,at-1);st.list("sites",s);h.rebuild();}
    else if(w==4&&at>=0&&at<s.size()-1){Collections.swap(s,at,at+1);st.list("sites",s);h.rebuild();}
    else if(w==5){s.remove(u);st.list("sites",s);st.putS("sitename:"+u,"");
     st.putB("fontsite:"+u,false);deleteSnapshot(st,u);
     destroyBrowser(u);h.rebuild();}
    else if(w==6){st.putB("fontsite:"+u,!fontSite);
     h.toast(fontSite?"Não é mais site de fontes":"Marcado como site de fontes");
     h.rebuild();}
   }));}
 // Uma parada por navegador retido (antes a lista so crescia, uma
 // entrada por abertura, e nunca limpava).
 static final Map<String,Runnable> readingStops=new HashMap<>();
 static volatile String activeUrl="";
 public static boolean isBrowserView(View v){
  return v!=null&&v.getTag() instanceof BrowserState;}
 /** Rede: pagina coberta nao roda JS/timer escondida; voltar retoma
  *  so o navegador ativo, nao todas as WebViews retidas. */
 public static void onPagePresented(View v){
  if(isBrowserView(v)){pauseAll(false);}
  else pauseAll(true);}
 public static void destroyAll(){
  List<String> urls;synchronized(browsers){urls=new ArrayList<>(browsers.keySet());}
  for(String u:urls)destroyBrowser(u);activeUrl="";}
 public static void pauseAll(boolean pause){
  // Leitura de imagens nao continua em segundo plano avaliando JS
  // numa WebView pausada (consumo escondido e caminho de crash).
  if(pause)for(Runnable stop:new ArrayList<>(readingStops.values()))
   try{stop.run();}catch(Exception ignored){}
  List<View> views;View activeView;
  synchronized(browsers){views=new ArrayList<>(browsers.values());activeView=browsers.get(activeUrl);}
  for(View v:views)try{
   BrowserState bs=v.getTag() instanceof BrowserState?(BrowserState)v.getTag():null;
   if(bs!=null&&bs.destroyed)continue;
   WebView w=bs!=null&&bs.web!=null?bs.web:(WebView)((FrameLayout)v).getChildAt(0);
   boolean active=v==activeView;
   if(pause||!active){w.onPause();w.pauseTimers();}
   else{w.resumeTimers();w.onResume();}
  }catch(Throwable ignored){}} // WebView morta nao derruba a navegacao
 static String upgrade(String u){return ImageCollector.upgrade(u);}
 // Navegador retido por site: sair e voltar reabre a MESMA WebView,
 // com URL, historico e rolagem exatamente onde parou. Teto de
 // MAX_BROWSERS: ao passar, o menos usado recentemente e destruido.
 static final Map<String,View> browsers=
  new LinkedHashMap<>(16,0.75f,true);
 static class BrowserState{Runnable plus;Runnable refreshPlus;
  java.util.function.BooleanSupplier back;
  WebView web;Runnable stopReading;boolean destroyed;String url="";}
 /** Pilha segurando navegador destruido (teto/editar/excluir/backup/
  *  renderer): voltar reabre um NOVO do mesmo site, nao mostra a
  *  WebView destruida (derruba ao desenhar/tocar). */
 public static View reopenDestroyed(Host h,View v){
  if(!(v!=null&&v.getTag() instanceof BrowserState))return null;
  BrowserState bs=(BrowserState)v.getTag();
  if(!bs.destroyed||bs.url==null||bs.url.isEmpty())return null;
  return browser(h,bs.url);}
 /** Destroi o navegador retido de um site: para a leitura, tira da
  *  tela e chama destroy() na WebView (excluir/editar nao deixa
  *  WebView viva escondida consumindo memoria). */
 static void destroyBrowser(String url){
  View v;
  synchronized(browsers){v=browsers.remove(url);}
  readingStops.remove(url);
  if(v==null)return;
  BrowserState bs=v.getTag() instanceof BrowserState?(BrowserState)v.getTag():null;
  if(bs!=null){bs.destroyed=true;
   if(bs.stopReading!=null)try{bs.stopReading.run();}catch(Exception ignored){}}
  if(v.getParent() instanceof ViewGroup)
   ((ViewGroup)v.getParent()).removeView(v);
  WebView w=bs!=null?bs.web:null;
  if(w==null&&v instanceof FrameLayout&&((FrameLayout)v).getChildCount()>0
    &&((FrameLayout)v).getChildAt(0) instanceof WebView)
   w=(WebView)((FrameLayout)v).getChildAt(0);
  if(w!=null)try{
   w.stopLoading();
   w.setWebViewClient(new WebViewClient());
   w.setWebChromeClient(null);
   w.setDownloadListener(null);
   if(w.getParent() instanceof ViewGroup)
    ((ViewGroup)w.getParent()).removeView(w);
   w.removeAllViews();
   w.destroy();
  }catch(Throwable ignored){}
 }
 static void evictBrowsers(String keep){
  while(true){
   String eldest=null;
   synchronized(browsers){
    if(browsers.size()<=MAX_BROWSERS)return;
    for(String k:browsers.keySet())if(!k.equals(keep)){eldest=k;break;}
   }
   if(eldest==null)return;
   destroyBrowser(eldest);
  }
 }
 public static View browser(Host h,String url){
  String clean=cleanUrl(url);
  if(clean.isEmpty()){
   Context c=h.activity();
   LinearLayout col=Ui.col(c);
   col.addView(Ui.text(c,h.theme(),"Endereço inválido",24,true));
   col.addView(Ui.sub(c,h.theme(),"Esse link não abre. Segure no site para editar ou excluir."));
   h.setPlus("Sites salvos",()->h.go("Sites"));
   return Ui.scroll(c,col);}
  url=clean;activeUrl=url;
  View kept;
  synchronized(browsers){kept=browsers.get(url);}
  if(kept!=null&&kept.getContext()==h.activity()&&kept.getTag() instanceof BrowserState
      &&!((BrowserState)kept.getTag()).destroyed){
   // Re-registra + e voltar DESTA tela com a mesma logica da criacao:
   // antes o voltar do navegador retido era um goBack seco, sem restaurar
   // a posicao — por isso o congelamento do ponto so funcionava uma vez.
   BrowserState bs=(BrowserState)kept.getTag();
   if(bs.refreshPlus!=null)bs.refreshPlus.run();
   else if(bs.plus!=null)h.setPlus("Funções do site",bs.plus);
   h.setBackInterceptor(bs.back);
   return kept;
  }
  if(kept!=null)destroyBrowser(url); // contexto velho ou destruido
  Context c=h.activity();Store st=h.store();
  FrameLayout f=new FrameLayout(c);
  WebView wv;
  try{wv=new WebView(c);}catch(Throwable t){return browserFallback(h,url);}
  WebSettings s=wv.getSettings();
  s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setLoadWithOverviewMode(true);
  s.setUseWideViewPort(true);s.setSupportZoom(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
  s.setSupportMultipleWindows(true);s.setJavaScriptCanOpenWindowsAutomatically(true);
  android.webkit.CookieManager.getInstance().setAcceptCookie(true);android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(wv,true);
  final String rootUrl=url;
  final String[] pageTitle={st.s("sitename:"+url,"")};
  final java.util.concurrent.atomic.AtomicBoolean adBlock=
   new java.util.concurrent.atomic.AtomicBoolean(st.b("adblock:"+url,true));
  // Snapshot volatile do host, escrito na UI e lido no interceptador
  // (fora da UI, nunca toca na WebView — era o crash em qualquer site).
  final java.util.concurrent.atomic.AtomicReference<String> pageHost=
   new java.util.concurrent.atomic.AtomicReference<>(hostOf(url));
  wv.setDownloadListener((u,ua,cd,mime,len)->{
   if(u==null||!(u.startsWith("http://")||u.startsWith("https://"))){
    h.toast("Esse download o site gera dentro da página e não dá para baixar direto");
    return;}
   if(isFontDownload(u,mime,cd)){chooseFontDestination(h,u,cd);return;}
   chooseFolder(h,Arrays.asList(upgrade(u)),null,pageTitle[0],
    wv.getUrl()==null?rootUrl:wv.getUrl());});
  wv.setAlpha(1f);wv.setBackgroundColor(h.theme().bg()); // sem fade: site nao pisca
  s.setCacheMode(WebSettings.LOAD_DEFAULT);wv.setOverScrollMode(View.OVER_SCROLL_NEVER);
  // Guarda de rolagem + retorno exato, TODA vez, sem travadas:
  // - so gesto real (arrasto/fling) grava posicao; reset do site ao abrir
  //   imagem/post (salto seco p/ topo) nunca apaga o ponto fundo;
  // - gravar no disco e limitado (antes: putI a cada evento de rolagem);
  // - restaurar espera a pagina ter altura, aplica no quadro certo e
  //   vigia desvios por ~1s (lista virtualizada), sem os saltos 350/900ms.
  final int[] lastY={st.i("scroll:"+url,0)};
  final String[] curUrl={cleanUrl(st.s("lasturl:"+url,url))};
  if(curUrl[0].isEmpty())curUrl[0]=url;
  final Map<String,Integer> pos=new HashMap<>();
  final ArrayDeque<String> trail=new ArrayDeque<>();
  trail.addLast(curUrl[0]);
  final float[] downY={0};final boolean[] moving={false};
  final long[] flingUntil={0},lastSave={0};
  final boolean[] expectReturn={false},restoring={false};
  final int[] restoreGen={0},restoreTarget={0};
  final long[] restoreDeadline={0};final int[] restoreStable={0};
  // 1.58: congelado da pagina (snapshot) + capa de retorno.
  final android.graphics.Bitmap[] frozen={null};
  final String[] frozenUrl={""};final int[] frozenY={0};
  final long[] frozenAt={0};final boolean[] covering={false};
  final ImageView cover=new ImageView(c);
  cover.setScaleType(ImageView.ScaleType.FIT_XY);
  cover.setVisibility(View.GONE);
  final android.os.Handler uiHandler=
   new android.os.Handler(android.os.Looper.getMainLooper());
  final BrowserState[] bsRef={null};final boolean[] freezeForce={false};
  final int RESTORE_CHECK_MS=90,RESTORE_TOLERANCE_PX=24,RESTORE_STABLE_CHECKS=2;
  java.util.function.BiConsumer<String,Integer> savePos=(u,y)->{
   if(u==null||u.isEmpty())return;pos.put(u,y);
   long now=System.currentTimeMillis();
   if(now-lastSave[0]>800){lastSave[0]=now;st.putI("scroll:"+u,y);}};
  Runnable flushPos=()->{st.putScrollState(rootUrl,curUrl[0],lastY[0]);
   lastSave[0]=System.currentTimeMillis();};
  final Runnable[] restoreLoop={null};
  // Revela a pagina ja restaurada: fade curto no relogio unico,
  // nunca corte seco nem salto a vista.
  Runnable revealCover=()->{
   if(!covering[0])return;covering[0]=false;
   cover.animate().cancel();
   cover.animate().alpha(0f)
    .setDuration(Motion.duration(Motion.CAT_PAGES,140))
    .withEndAction(()->{cover.setVisibility(View.GONE);
     cover.setAlpha(1f);cover.setImageBitmap(null);}).start();};
  // Congela a tela atual (metade da resolucao, PixelCopy na GPU,
  // sem travar a UI): e o quadro que volta a vista no retorno.
  Runnable freezePage=()->{
   try{
    if(bsRef[0]!=null&&bsRef[0].destroyed)return;
    if(!wv.isShown()||wv.getWidth()<=0||wv.getHeight()<=0)return;
    long now=System.currentTimeMillis();
    boolean force=freezeForce[0];freezeForce[0]=false;
    // Sem forcar, so atualiza o congelado da MESMA pagina: a
    // pagina da imagem nao pode sobrescrever o congelado da
    // galeria de onde ele saiu (e ele que volta a vista).
    if(!force&&frozen[0]!=null&&!curUrl[0].equals(frozenUrl[0]))return;
    if(now-frozenAt[0]<(force?250:600))return; // teto de captura
    final String atUrl=curUrl[0];final int atY=wv.getScrollY();
    java.util.function.Consumer<android.graphics.Bitmap> accept=bmp->{
     if(bmp==null||bmp.isRecycled()||isBlankFrame(bmp)){
      if(bmp!=null&&!bmp.isRecycled())bmp.recycle();return;}
     android.graphics.Bitmap old=frozen[0];
     frozen[0]=bmp;frozenUrl[0]=atUrl;frozenY[0]=atY;
     // Miniatura de conteudo acompanha a pagina atual (throttle).
     persistSnapshot(st,rootUrl,bmp,false);
     frozenAt[0]=System.currentTimeMillis();
     if(old!=null&&old!=bmp&&!cover.isShown())old.recycle();};
    // Reserva: desenhar a propria WebView em meia resolucao.
    // PixelCopy pode falhar/voltar em branco em alguns aparelhos
    // e a miniatura nao pode depender de um caminho so.
    Runnable drawFallback=()->{
     try{
      android.graphics.Bitmap bmp=android.graphics.Bitmap.createBitmap(
       Math.max(1,wv.getWidth()/2),Math.max(1,wv.getHeight()/2),
       android.graphics.Bitmap.Config.ARGB_8888);
      android.graphics.Canvas cv=new android.graphics.Canvas(bmp);
      cv.scale(0.5f,0.5f);wv.draw(cv);
      accept.accept(bmp);
     }catch(Throwable ignored){}};
    // PixelCopy pede o retangulo em coordenadas da JANELA, nao
    // da tela: com barra do sistema/recorte, getLocationOnScreen
    // deslocava a captura e ela podia falhar ou vir cortada.
    int[] loc=new int[2];wv.getLocationInWindow(loc);
    android.graphics.Rect rect=new android.graphics.Rect(
     loc[0],loc[1],loc[0]+wv.getWidth(),loc[1]+wv.getHeight());
    android.graphics.Bitmap bmp=android.graphics.Bitmap.createBitmap(
     Math.max(1,wv.getWidth()/2),Math.max(1,wv.getHeight()/2),
     android.graphics.Bitmap.Config.ARGB_8888);
    try{
     android.view.PixelCopy.request(h.activity().getWindow(),rect,bmp,
      result->{if(result==android.view.PixelCopy.SUCCESS
          &&!isBlankFrame(bmp))accept.accept(bmp);
       else{bmp.recycle();drawFallback.run();}},uiHandler);
    }catch(Throwable t){bmp.recycle();drawFallback.run();}
   }catch(Throwable ignored){}};
  java.util.function.Consumer<String> scheduleRestore=u->{
   int target=pos.containsKey(u)?pos.get(u):st.i("scroll:"+u,0);
   if(target<=0){wv.postDelayed(revealCover,120);return;}
   restoring[0]=true;restoreTarget[0]=target;restoreStable[0]=0;
   restoreDeadline[0]=System.currentTimeMillis()+(covering[0]?2600:1800);
   final int gen=++restoreGen[0];
   // Suave: nada de corrigir a cada quadro (era a travada no retorno —
   // scrollTo+getContentHeight por frame brigando com a galeria pesada).
   // Confere espacado, tolera desvio pequeno e para apos 2 conferencias
   // estaveis; so mexe se a lista virtualizada realmente tirou do ponto.
   restoreLoop[0]=()->{
    if(gen!=restoreGen[0]||moving[0]){if(gen==restoreGen[0]){restoring[0]=false;revealCover.run();}return;}
    long now=System.currentTimeMillis();
    int max=Math.max(0,(int)(wv.getContentHeight()*wv.getScale())-wv.getHeight());
    int y=wv.getScrollY(),target2=restoreTarget[0];
    if(target2<=max+RESTORE_TOLERANCE_PX){
     if(Math.abs(y-target2)>RESTORE_TOLERANCE_PX){wv.scrollTo(0,target2);restoreStable[0]=0;}
     else restoreStable[0]++;
     lastY[0]=target2;
     if(restoreStable[0]>=RESTORE_STABLE_CHECKS){restoring[0]=false;revealCover.run();return;}
     wv.postOnAnimationDelayed(restoreLoop[0],covering[0]?50:RESTORE_CHECK_MS);return;
    }
    if(now<restoreDeadline[0]){wv.postOnAnimationDelayed(restoreLoop[0],covering[0]?50:RESTORE_CHECK_MS);return;}
    if(max>0&&Math.abs(y-max)>RESTORE_TOLERANCE_PX)wv.scrollTo(0,max);
    restoring[0]=false;revealCover.run();
   };
   wv.postOnAnimation(restoreLoop[0]);
  };
  wv.setOnTouchListener((v,e)->{
   if(e.getActionMasked()==MotionEvent.ACTION_DOWN){downY[0]=e.getY();moving[0]=false;
    if(covering[0])revealCover.run(); // dedo manda: capa sai na hora
    else{freezeForce[0]=true;freezePage.run();}} // antes do clique navegar
   else if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
    if(Math.abs(e.getY()-downY[0])>14){moving[0]=true;
     if(restoring[0]){restoring[0]=false;restoreGen[0]++;}}}
   else if(e.getActionMasked()==MotionEvent.ACTION_UP||
     e.getActionMasked()==MotionEvent.ACTION_CANCEL){
    if(moving[0]){flingUntil[0]=System.currentTimeMillis()+1400;flushPos.run();
     // Rolagem assentando: congela o quadro ja parado p/ o retorno.
     uiHandler.postDelayed(freezePage,450);}
    else{
     // Ato de abrir a imagem/outra aba: ponto exato + tela
     // congelada ANTES de sair, p/ voltar ja onde estava.
     lastY[0]=wv.getScrollY();pos.put(curUrl[0],lastY[0]);
     savePos.accept(curUrl[0],lastY[0]);}
    moving[0]=false;}
   return false;});
  wv.setOnScrollChangeListener((v,x,y,ox,oy)->{
   if(restoring[0])return;
   boolean gesture=moving[0]||System.currentTimeMillis()<flingUntil[0];
   if(!gesture)return;
   // Salto seco p/ o topo vindo de fundo = reset do site, nao gesto dele.
   if(y==0&&lastY[0]>600&&Math.abs(y-lastY[0])>Math.max(900,wv.getHeight()))return;
   lastY[0]=y;savePos.accept(curUrl[0],y);pos.put(rootUrl,y);});
  java.util.function.Consumer<String> onUrl=u->{
   if(u==null)return;
   if(cleanUrl(u).isEmpty())return;
   pageHost.set(hostOf(u));
   if(u.equals(curUrl[0]))return;
   pos.put(curUrl[0],lastY[0]);
   String prev=trail.size()>=2?(String)trail.toArray()[trail.size()-2]:null;
   boolean returning=expectReturn[0]||u.equals(prev);
   expectReturn[0]=false;
   if(u.equals(prev)){trail.removeLast();}
   else if(!u.equals(trail.peekLast()))trail.addLast(u);
   while(trail.size()>100)trail.removeFirst(); // teto da trilha
   curUrl[0]=u;st.putScrollState(rootUrl,u,lastY[0]);
   if(bsRef[0]!=null&&bsRef[0].refreshPlus!=null)bsRef[0].refreshPlus.run();
   lastY[0]=pos.containsKey(u)?pos.get(u):st.i("scroll:"+u,0);
   if(returning)scheduleRestore.accept(u);
  };
  BrowserState bs=new BrowserState();bs.web=wv;bs.url=url;bsRef[0]=bs;
  pageHost.set(hostOf(curUrl[0]));
  final int[] renderFails={0};final long[] renderFailAt={0};
  wv.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
    String u=r.getUrl()==null?"":r.getUrl().toString();
    String scheme=r.getUrl()==null?"":r.getUrl().getScheme();
    if("http".equals(scheme)||"https".equals(scheme)
      ||"about".equals(scheme))return false; // dentro do app
    // Esquemas de fora (telefone, e-mail, mapa, outro app): abre no
    // app certo em vez de deixar a WebView mostrar pagina de erro.
    if(scheme!=null&&Arrays.asList("tel","mailto","sms","smsto","geo",
        "market","whatsapp","tg","intent").contains(scheme)){
     try{
      Intent out=scheme.equals("intent")
       ?Intent.parseUri(u,Intent.URI_INTENT_SCHEME)
       :new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(u));
      out.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(out);
     }catch(Exception e){h.toast("Nenhum app no aparelho abre esse link");}
     return true;}
    return true; // javascript:, data:, file:, blob: nao navegam
   }
   public WebResourceResponse shouldInterceptRequest(WebView v,
     WebResourceRequest r){
    // FORA da thread da tela: tocar na WebView aqui derruba o
    // processo (crash em qualquer site). So r + snapshot volatile.
    try{
     if(adBlock.get()&&r!=null&&!r.isForMainFrame()&&r.getUrl()!=null){
      String host=r.getUrl().getHost();String ph=pageHost.get();
      if(host!=null&&!host.equalsIgnoreCase(ph)
        &&AdBlock.isBlocked(host))return AdBlock.emptyResponse();}
    }catch(Throwable ignored){} // bloqueador nunca derruba o site
    return null;
   }
   public void onPageStarted(WebView v,String u,android.graphics.Bitmap fav){onUrl.accept(u);}
   public void doUpdateVisitedHistory(WebView v,String u,boolean reload){onUrl.accept(u);}
   public void onPageFinished(WebView v,String u){
    renderFails[0]=0; // carregou: zera teto de recarga do renderer
    // Restauracao de rolagem so nossa (congelado + ponto salvo):
    // a do navegador brigando com a nossa era parte dos saltos.
    try{v.evaluateJavascript(
     "try{history.scrollRestoration='manual'}catch(e){}",null);}
    catch(Throwable ignored){}
    uiHandler.postDelayed(freezePage,600);
    // Pagina que pinta tarde (SPA/imagens): segunda captura ja
    // com conteudo, p/ a miniatura nao ficar no quadro em branco.
    uiHandler.postDelayed(freezePage,2200);
    // Sem fade (era o piscar). Se era retorno, garante a restauracao mesmo
    // que o callback de URL tenha vindo antes da pagina ter altura.
    if(u!=null&&u.equals(curUrl[0])&&expectReturn[0]){
     expectReturn[0]=false;scheduleRestore.accept(u);}
   }
   public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){
    // Teto+respiro: recarregar pagina pesada na hora sem limite
    // vira loop de crash. Estourou: destroi e volta um nivel;
    // reabrir o site cria navegador novo e limpo.
    long now=System.currentTimeMillis();
    if(now-renderFailAt[0]>60000)renderFails[0]=0;
    renderFailAt[0]=now;renderFails[0]++;
    if(renderFails[0]>2){
     h.toast("Esse site derrubou o navegador — reabra para tentar de novo");
     // leavePage, nao back(): back() andaria no historico do
     // site morto (goBack) em vez de sair dele (1.69).
     v.post(()->{boolean shown=v.isShown();destroyBrowser(rootUrl);
      if(shown)h.leavePage(f);});
     return true;}
    expectReturn[0]=true;
    v.postDelayed(()->{if(!bs.destroyed&&v.isShown())
     try{v.loadUrl(curUrl[0]);}catch(Throwable ignored){}},600);
    return true;
   }
  });
  // WebChromeClient basico: alert/confirm/prompt do site viram janela
  // do app (antes sumiam ou travavam a pagina), link em branco
  // (target=_blank / window.open) abre na MESMA tela sem perder o
  // caminho, e o titulo da pagina fica guardado.
  wv.setWebChromeClient(new WebChromeClient(){
   public void onReceivedTitle(WebView v,String title){
    if(title!=null&&!title.trim().isEmpty())pageTitle[0]=title.trim();}
   public boolean onJsAlert(WebView v,String u,String message,
     final JsResult result){
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle(pageTitle[0].isEmpty()?hostOf(rootUrl):pageTitle[0])
     .setMessage(message==null?"":message)
     .setPositiveButton("OK",(d,w)->result.confirm())
     .setOnCancelListener(d->result.cancel()));
    return true;}
   public boolean onJsConfirm(WebView v,String u,String message,
     final JsResult result){
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle(pageTitle[0].isEmpty()?hostOf(rootUrl):pageTitle[0])
     .setMessage(message==null?"":message)
     .setPositiveButton("OK",(d,w)->result.confirm())
     .setNegativeButton("Cancelar",(d,w)->result.cancel())
     .setOnCancelListener(d->result.cancel()));
    return true;}
   public boolean onJsPrompt(WebView v,String u,String message,
     String def,final JsPromptResult result){
    EditText e=new EditText(c);e.setText(def==null?"":def);
    Motion.showDialog(new AlertDialog.Builder(c)
     .setTitle(pageTitle[0].isEmpty()?hostOf(rootUrl):pageTitle[0])
     .setMessage(message==null?"":message).setView(e)
     .setPositiveButton("OK",(d,w)->result.confirm(e.getText().toString()))
     .setNegativeButton("Cancelar",(d,w)->result.cancel())
     .setOnCancelListener(d->result.cancel()));
    return true;}
   public boolean onCreateWindow(WebView v,boolean isDialog,
     boolean isUserGesture,android.os.Message resultMsg){
    WebView popup;
    try{popup=new WebView(c);}catch(Throwable t){return false;}
    popup.setWebViewClient(new WebViewClient(){
     public boolean shouldOverrideUrlLoading(WebView pv,
       WebResourceRequest r){
      String target=r.getUrl()==null?"":r.getUrl().toString();
      if(target.startsWith("http://")||target.startsWith("https://")){
       savePos.accept(curUrl[0],lastY[0]);flushPos.run();
       wv.loadUrl(target);}
      pv.post(()->{try{pv.destroy();}catch(Throwable ignored){}});
      return true;}});
    WebView.WebViewTransport transport=
     (WebView.WebViewTransport)resultMsg.obj;
    transport.setWebView(popup);
    resultMsg.sendToTarget();
    return true;}
  });
  wv.setOnLongClickListener(v->{WebView.HitTestResult r=wv.getHitTestResult();
   if(r!=null&&r.getExtra()!=null&&(r.getType()==WebView.HitTestResult.IMAGE_TYPE||
    r.getType()==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)){
    String imgUrl=upgrade(r.getExtra());
    String pageUrl=wv.getUrl()==null?rootUrl:wv.getUrl();
    if(HomeLowerImage.pending(st,HomeLowerImage.PENDING_SITE)){
     Motion.showDialog(new AlertDialog.Builder(c).setTitle("Imagem do site")
      .setItems(new String[]{"Usar como imagem inferior de início","Guardar em pasta"},
       (d,w)->{if(w==0)downloadHomeLower(h,imgUrl,pageUrl);
        else chooseFolder(h,Arrays.asList(imgUrl),null,pageTitle[0],pageUrl);}));
    }else chooseFolder(h,Arrays.asList(imgUrl),null,pageTitle[0],pageUrl);
    return true;}return false;});
  // Voltar (gesto/botao) anda no historico do site e restaura o ponto
  // exato da pagina anterior, toda vez; so sai dele sem historico.
  bs.back=()->{
   if(wv.canGoBack()){savePos.accept(curUrl[0],lastY[0]);flushPos.run();
    // Capa congelada no MESMO quadro do gesto de voltar: a
    // restauracao (saltos da lista virtualizada) acontece
    // escondida embaixo e a revelacao vem ja no ponto.
    String dest=trail.size()>=2?(String)trail.toArray()[trail.size()-2]:curUrl[0];
    if(frozen[0]!=null&&!frozen[0].isRecycled()
        &&(dest.equals(frozenUrl[0])||curUrl[0].equals(frozenUrl[0]))){
     covering[0]=true;cover.animate().cancel();cover.setAlpha(1f);
     cover.setImageBitmap(frozen[0]);cover.setVisibility(View.VISIBLE);
     cover.bringToFront();
     uiHandler.postDelayed(revealCover,2800); // teto: nunca prende
    }
    expectReturn[0]=true;wv.goBack();
    // Modal SPA que fecha sem trocar URL: restaura o ponto mesmo assim.
    wv.postDelayed(()->{if(expectReturn[0]){expectReturn[0]=false;
     scheduleRestore.accept(curUrl[0]);}},700);
    wv.postDelayed(()->{if(covering[0]&&!restoring[0])revealCover.run();},1600);
    return true;}
   persistSnapshot(st,rootUrl,frozen[0],true);
   saveState(st,rootUrl,curUrl[0],lastY[0]);return false;};
  h.setBackInterceptor(bs.back);
  String last=cleanUrl(st.s("lasturl:"+url,""));
  expectReturn[0]=true;
  try{wv.loadUrl(last.isEmpty()?url:last);}
  catch(Throwable t){try{wv.destroy();}catch(Throwable ignored){}
   return browserFallback(h,url);}
  f.addView(wv);
  f.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  // Leitura de imagens da tela: seta comeca, X para (vira play), play retoma
  // continuando a inserir na lista de download sem perder as ja lidas.
  final LinkedHashSet<String> read=new LinkedHashSet<>();
  final boolean[] reading={false};
  final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
  Button chip=Ui.pill(c,h.theme(),"✕ Parar · 0",null);
  chip.setVisibility(View.GONE);
  final Runnable[] poll={null};
  Runnable updateChip=()->{chip.setText((reading[0]?"✕ Parar · ":"▶ Retomar · ")+read.size());
   if(bsRef[0]!=null&&bsRef[0].refreshPlus!=null)bsRef[0].refreshPlus.run();};
  final boolean[] pollBusy={false};
  Runnable stopSilent=()->{reading[0]=false;
   handler.removeCallbacks(poll[0]);updateChip.run();};
  bs.stopReading=stopSilent;
  poll[0]=()->{
   if(!reading[0]||pollBusy[0]||bs.destroyed)return;
   // Fora da tela (voltou p/ lista, trocou de pagina, app atras):
   // a leitura para sozinha em vez de avaliar JS escondida.
   if(!wv.isShown()){stopSilent.run();return;}
   if(read.size()>=ImageCollector.MAX_READ_TOTAL){
    reading[0]=false;updateChip.run();
    h.toast("Limite de "+read.size()+" imagens lidas");return;}
   pollBusy[0]=true;
   try{
    wv.evaluateJavascript(ImageCollector.JS,val->{
     pollBusy[0]=false;
     if(bs.destroyed||h.activity().isFinishing()||h.activity().isDestroyed())return;
     for(String u:ImageCollector.parse(val)){
      if(read.size()>=ImageCollector.MAX_READ_TOTAL)break;
      read.add(u);}
     updateChip.run();});
   }catch(Exception e){pollBusy[0]=false;}
   handler.postDelayed(poll[0],1800);
  };
  Runnable startReading=()->{reading[0]=true;chip.setVisibility(View.VISIBLE);chip.bringToFront();
   updateChip.run();handler.removeCallbacks(poll[0]);poll[0].run();
   h.toast("Lendo imagens da tela… role a pagina");};
  Runnable stopReading=()->{if(!reading[0])return;
   stopSilent.run();
   h.toast("Leitura parada: "+read.size()
    +" imagens. Toque + para baixar em lote ou selecionar.");};
  readingStops.put(url,stopSilent);
  // Saiu da tela (desanexou): para a leitura na hora.
  f.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){}
   public void onViewDetachedFromWindow(View v){
    if(reading[0])stopSilent.run();
    // Saiu da tela (voltar/menu/outra pagina): snapshot final da
    // pagina onde ele estava, do congelado ja capturado.
    persistSnapshot(st,rootUrl,frozen[0],true);}});
  chip.setOnClickListener(v->{if(reading[0])stopReading.run();else startReading.run();});
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);
  lp.setMargins(24,0,0,190);f.addView(chip,lp);
  // 1.69: "Retornar ao app (sem perder o caminho)" sai do site
  // DIRETO p/ a pagina anterior do app, sem andar no historico
  // do site. Antes chamava h.back(), que passa pelo
  // interceptador bs.back (wv.goBack()): no Instagram a funcao
  // nao executava (ficava retrocedendo dentro do SPA) e no
  // Google Imagens retrocedia paginas. Agora: grava URL/rolagem
  // exatas, para a leitura e leavePage(f) tira a entrada do
  // site da pilha sem destruir a WebView retida — reabrir o
  // site volta a mesma pagina, historico e ponto (login/cookies
  // e rolagem interna de SPA vivem na WebView retida).
  Runnable returnToApp=()->{
   if(reading[0])stopSilent.run();
   String cur=cleanUrl(wv.getUrl());
   if(cur.isEmpty())cur=curUrl[0];
   if(!cur.equals(curUrl[0])){
    // SPA trocou a URL sem callback (replaceState): sincroniza
    // a trilha sem perder o ponto da pagina anterior.
    pos.put(curUrl[0],lastY[0]);curUrl[0]=cur;
    if(!cur.equals(trail.peekLast()))trail.addLast(cur);
    while(trail.size()>100)trail.removeFirst();}
   int y=wv.getScrollY();
   // Rolagem real manda, menos o reset seco p/ o topo que o
   // site faz ao abrir modal/imagem (esse nao apaga o ponto).
   if(!(y==0&&lastY[0]>600))lastY[0]=y;
   pos.put(cur,lastY[0]);
   saveState(st,rootUrl,cur,lastY[0]);
   persistSnapshot(st,rootUrl,frozen[0],true);
   h.leavePage(f);};
  Runnable plus=()->{
   List<String> opts=new ArrayList<>();
   opts.add(reading[0]?"✕ Parar leitura de imagens":"⬇ Ler imagens da tela");
   if(!read.isEmpty()){
    opts.add("⬇ Baixar em lote as imagens lidas ("+read.size()+")");
    opts.add("☑ Selecionar imagens lidas manualmente ("+read.size()+")");}
   if(hostOf(wv.getUrl()==null?rootUrl:wv.getUrl()).contains("pinterest"))
    opts.add("⬇ Baixar pasta do Pinterest (selecionar imagens)");
   opts.add("Aa Baixar fonte desta página");
   opts.add("⟳ Recarregar página");
   if(wv.canGoForward())opts.add("→ Avançar");
   opts.add("⧉ Copiar link da página");
   opts.add("↗ Abrir no navegador");
   if(HomeLowerImage.pending(st,HomeLowerImage.PENDING_SITE))
    opts.add("▭ Usar imagem lida como inferior de início");
   opts.add(adBlock.get()?"🛡 Anúncios bloqueados: sim (tocar p/ desligar)"
                      :"🛡 Anúncios bloqueados: não (tocar p/ ligar)");
   opts.add("↩ Retornar ao app (sem perder o caminho)");
   Motion.showDialog(new AlertDialog.Builder(c).setTitle("Funções do site")
    .setItems(opts.toArray(new String[0]),(d,w)->{
     String o=opts.get(w);
     if(o.startsWith("✕"))stopReading.run();
     else if(o.startsWith("⬇ Ler"))startReading.run();
     else if(o.startsWith("⬇ Baixar pasta do Pinterest")){
      if(read.isEmpty()){startReading.run();
       h.toast("Lendo a pasta do Pinterest… role até o fim e toque +");}
      else ImagePickerScreen.show(h,new ArrayList<>(read),
       ()->{read.clear();updateChip.run();},
       pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}
     else if(o.startsWith("Aa Baixar fonte")){
      collectFontLinks(h,wv,rootUrl);}
     else if(o.startsWith("⬇ Baixar em lote")){
      List<String> urls=new ArrayList<>(read);
      chooseFolder(h,urls,()->{read.clear();updateChip.run();},
       pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}
     else if(o.startsWith("☑")){
      List<String> urls=new ArrayList<>(read);
      ImagePickerScreen.show(h,urls,()->{read.clear();updateChip.run();},
       pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}
     else if(o.startsWith("▭")){
      if(read.isEmpty()){startReading.run();
       h.toast("Role a página e toque no + de novo para escolher");}
      else ImagePickerScreen.showHomeLower(h,new ArrayList<>(read),
       pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}
     else if(o.startsWith("⟳"))wv.reload();
     else if(o.startsWith("→")){if(wv.canGoForward())wv.goForward();}
     else if(o.startsWith("⧉")){
      android.content.ClipboardManager cm=(android.content.ClipboardManager)
       c.getSystemService(Context.CLIPBOARD_SERVICE);
      if(cm!=null)cm.setPrimaryClip(android.content.ClipData.newPlainText(
       "link",wv.getUrl()==null?rootUrl:wv.getUrl()));
      h.toast("Link copiado");}
     else if(o.startsWith("↗")){
      try{c.startActivity(new Intent(Intent.ACTION_VIEW,
       android.net.Uri.parse(wv.getUrl()==null?rootUrl:wv.getUrl())));
      }catch(Exception e){h.toast("Sem navegador no aparelho");}}
     else if(o.startsWith("🛡")){
      adBlock.set(!adBlock.get());
      st.putB("adblock:"+rootUrl,adBlock.get());
      h.toast(adBlock.get()?"Bloqueio de anúncios ligado neste site"
                        :"Bloqueio de anúncios desligado neste site");
      savePos.accept(curUrl[0],lastY[0]);flushPos.run();
      expectReturn[0]=true;wv.reload();}
     else if(o.startsWith("↩"))returnToApp.run();
    }));};
  bs.plus=plus;f.setTag(bs);
  // 1.68: opcoes DIRETO no + do site (sem segundo nivel escondido):
  // parar a leitura e tocar + ja mostra baixar em lote/selecionar,
  // com contagem viva; vale p/ Pinterest, rede social, banco de
  // imagens e qualquer site.
  Runnable refreshPlus=()->{
   List<PlusOption> direct=new ArrayList<>();
   direct.add(new PlusOption(reading[0]
     ?"✕ Parar leitura de imagens ("+read.size()+")"
     :(read.isEmpty()?"⬇ Ler imagens da tela"
       :"▶ Retomar leitura ("+read.size()+" lidas)"),"⬇",
    ()->{if(reading[0])stopReading.run();else startReading.run();}));
   direct.add(new PlusOption(
    "⬇ Baixar em lote as imagens lidas ("+read.size()+")","⬇",()->{
     if(read.isEmpty()){startReading.run();
      h.toast("Lendo imagens… role a página, pare e toque + de novo");}
     else chooseFolder(h,new ArrayList<>(read),
      ()->{read.clear();updateChip.run();},
      pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}));
   direct.add(new PlusOption(
    "☑ Selecionar imagens lidas manualmente ("+read.size()+")","☑",()->{
     if(read.isEmpty()){startReading.run();
      h.toast("Lendo imagens… role a página, pare e toque + de novo");}
     else ImagePickerScreen.show(h,new ArrayList<>(read),
      ()->{read.clear();updateChip.run();},
      pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}));
   if(hostOf(wv.getUrl()==null?rootUrl:wv.getUrl()).contains("pinterest"))
    direct.add(new PlusOption(
     "⬇ Baixar pasta do Pinterest (selecionar imagens)","⬇",()->{
      if(read.isEmpty()){startReading.run();
       h.toast("Lendo a pasta do Pinterest… role até o fim e toque +");}
      else ImagePickerScreen.show(h,new ArrayList<>(read),
       ()->{read.clear();updateChip.run();},
       pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}));
   direct.add(new PlusOption("Aa Baixar fonte desta página","Aa",
    ()->collectFontLinks(h,wv,rootUrl)));
   if(HomeLowerImage.pending(st,HomeLowerImage.PENDING_SITE))
    direct.add(new PlusOption("▭ Usar imagem lida como inferior de início","▭",()->{
     if(read.isEmpty()){startReading.run();
      h.toast("Role a página e toque no + de novo para escolher");}
     else ImagePickerScreen.showHomeLower(h,new ArrayList<>(read),
      pageTitle[0],wv.getUrl()==null?rootUrl:wv.getUrl());}));
   direct.add(new PlusOption("⟳ Recarregar página","⟳",()->wv.reload()));
   if(wv.canGoForward())
    direct.add(new PlusOption("→ Avançar","→",()->{if(wv.canGoForward())wv.goForward();}));
   direct.add(new PlusOption("⧉ Copiar link da página","⧉",()->{
    android.content.ClipboardManager cm=(android.content.ClipboardManager)
     c.getSystemService(Context.CLIPBOARD_SERVICE);
    if(cm!=null)cm.setPrimaryClip(android.content.ClipData.newPlainText(
     "link",wv.getUrl()==null?rootUrl:wv.getUrl()));
    h.toast("Link copiado");}));
   direct.add(new PlusOption("↗ Abrir no navegador","↗",()->{
    try{c.startActivity(new Intent(Intent.ACTION_VIEW,
     android.net.Uri.parse(wv.getUrl()==null?rootUrl:wv.getUrl())));}
    catch(Exception e){h.toast("Sem navegador no aparelho");}}));
   direct.add(new PlusOption(adBlock.get()
     ?"🛡 Anúncios bloqueados: sim (tocar p/ desligar)"
     :"🛡 Anúncios bloqueados: não (tocar p/ ligar)","🛡",()->{
     adBlock.set(!adBlock.get());
     st.putB("adblock:"+rootUrl,adBlock.get());
     h.toast(adBlock.get()?"Bloqueio de anúncios ligado neste site"
                        :"Bloqueio de anúncios desligado neste site");
     savePos.accept(curUrl[0],lastY[0]);flushPos.run();
     expectReturn[0]=true;wv.reload();bs.refreshPlus.run();}));
   direct.add(new PlusOption("↩ Retornar ao app (sem perder o caminho)","↩",
    returnToApp));
   if(!h.updatePlusForView(f,direct))
    h.setPlusOptions(direct.toArray(new PlusOption[0]));};
  bs.refreshPlus=refreshPlus;refreshPlus.run();
  synchronized(browsers){browsers.put(url,f);}
  evictBrowsers(url);
  return f;
 }
 /** WebView quebrada/indisponivel: reserva com saida, nunca crash. */
 static View browserFallback(Host h,String url){
  Context c=h.activity();Theme t=h.theme();LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Não consegui abrir o navegador aqui",24,true));
  col.addView(Ui.sub(c,t,url));
  col.addView(Ui.pill(c,t,"Abrir no navegador do aparelho",v->{
   try{c.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)));}
   catch(Throwable e){h.toast("Sem navegador no aparelho");}}));
  col.addView(Ui.pill(c,t,"Sites salvos",v->h.go("Sites")));
  h.setPlus("Sites salvos",()->h.go("Sites"));
  return Ui.scroll(c,col);}
 static void saveState(Store st,String root,String cur,int y){
  st.putScrollState(root,cur,y);
 }
 /** Seletor de pasta do aparelho via ZArchiver quando instalado
  *  (arquivos internos), gestor nativo so de reserva. Mantem o
  *  fluxo do DeviceFolders (pending + codigo 45): so troca quem
  *  abre o seletor. Imagem continua galeria (pickImage do Host,
  *  sem passar por aqui); backup e de outro modulo. */
 static Host zArchiverHost(Host h){
  return new Host(){
   public Store store(){return h.store();}
   public Theme theme(){return h.theme();}
   public void show(View v,String title){h.show(v,title);}
   public void show(View v,String title,
     java.util.function.Supplier<View> f){h.show(v,title,f);}
   public void go(String name){h.go(name);}
   public void back(){h.back();}
   public void rebuild(){h.rebuild();}
   public void openImagePalette(String path){h.openImagePalette(path);}
   public void pickImage(int code){h.pickImage(code);}
   public void pickImages(int code){h.pickImages(code);}
   public void pickTree(int code){h.pickTree(code);}
   public void pickFolderTree(int code,String initial){
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
     |Intent.FLAG_GRANT_WRITE_URI_PERMISSION
     |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
     |Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
    try{i.putExtra(android.provider.DocumentsContract
      .EXTRA_INITIAL_URI,android.provider.DocumentsContract
      .buildDocumentUri("com.android.externalstorage.documents",
       initial==null||initial.isEmpty()?"primary:Pictures":initial));}
    catch(Exception ignored){}
    for(String pkg:new String[]{"ru.zdevs.zarchiver",
        "ru.zdevs.zarchiver.pro"}){
     Intent z=new Intent(i);z.setPackage(pkg);
     if(h.activity().getPackageManager()
         .resolveActivity(z,0)!=null){
      try{h.activity().startActivityForResult(z,code);return;}
      catch(Exception ignored){break;}}}
    h.pickFolderTree(code,initial);} // reserva: gestor nativo
   public void pickFile(int code,String mime){h.pickFile(code,mime);}
   public void pickFiles(int code,String mime){h.pickFiles(code,mime);}
   public void createDoc(int code,String name){h.createDoc(code,name);}
   public void toast(String s){h.toast(s);}
   public void previewBackground(int sharpness){
    h.previewBackground(sharpness);}
   public void setPlus(String label,Runnable r){h.setPlus(label,r);}
   public void setPlusOptions(PlusOption... options){
    h.setPlusOptions(options);}
   public boolean updatePlusForView(View v,List<PlusOption> options){
    return h.updatePlusForView(v,options);}
   public void setBackInterceptor(
     java.util.function.BooleanSupplier b){h.setBackInterceptor(b);}
   public void showNoFade(View v,String title){h.showNoFade(v,title);}
   public void leavePage(View v){h.leavePage(v);}
   public Activity activity(){return h.activity();}
  };}
 static void chooseFolder(Host h,List<String> urls){chooseFolder(h,urls,null);}
 public static void chooseFolder(Host h,List<String> urls,Runnable after){
  chooseFolder(h,urls,after,"","");}
 /** Destino do lote: pasta do app, pasta da galeria do celular
  *  (Pictures/<nome>) ou pasta do aparelho escolhida no seletor. */
 static class Dest{
  final String appFolder,galleryRel,label;final android.net.Uri tree;
  Dest(String app,String gal,android.net.Uri tree,String label){
   appFolder=app;galleryRel=gal;this.tree=tree;this.label=label;}
  static Dest app(String f){return new Dest(f,null,null,"pasta do app "+f);}
  static Dest gallery(String rel){return new Dest(null,rel,null,"galeria "+rel);}
  static Dest tree(android.net.Uri t){return new Dest(null,null,t,"pasta do aparelho escolhida");}}
 /** originTitle/originUrl: pagina de onde as imagens sairam
  *  (mantido p/ quem chama; historico nao e gravado). 1.68: o lote
  *  pergunta pasta do app OU galeria do celular/pasta do aparelho,
  *  sempre na maior qualidade que o site oferece. */
 public static void chooseFolder(Host h,List<String> urls,Runnable after,
   String originTitle,String originUrl){
  if(urls==null||urls.isEmpty()){h.toast("Nenhuma imagem para baixar");return;}
  Store st=h.store();List<String> folders=st.list("folders");
  List<String> opts=new ArrayList<>();List<Runnable> acts=new ArrayList<>();
  for(String f:folders){opts.add("Pasta do app · "+f);
   acts.add(()->{download(h,urls,Dest.app(f),originTitle,originUrl);
    if(after!=null)after.run();});}
  opts.add("+ Nova pasta do app");
  acts.add(()->promptName(h,"Nova pasta do app","Nome da pasta",n->{
   download(h,urls,Dest.app(n),originTitle,originUrl);
   if(after!=null)after.run();}));
  opts.add("Galeria do celular · Pictures/VICTOR CRIA");
  acts.add(()->{download(h,urls,Dest.gallery("Pictures/VICTOR CRIA"),
    originTitle,originUrl);if(after!=null)after.run();});
  opts.add("Galeria do celular · Nova pasta…");
  acts.add(()->promptName(h,"Nova pasta na galeria","Nome da pasta",n->{
   download(h,urls,Dest.gallery("Pictures/"
    +DeviceFolders.sanitizeSegment(n,"VICTOR CRIA")),originTitle,originUrl);
   if(after!=null)after.run();}));
  opts.add("Escolher pasta do aparelho…");
  acts.add(()->DeviceFolders.choose(zArchiverHost(h),"primary:Pictures",tree->{
   download(h,urls,Dest.tree(tree),originTitle,originUrl);
   if(after!=null)after.run();}));
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Baixar "+urls.size()+" imagem(ns) · melhor qualidade")
   .setItems(opts.toArray(new String[0]),(d,w)->acts.get(w).run()));
 }
 static void promptName(Host h,String title,String hint,
   java.util.function.Consumer<String> ok){
  EditText e=new EditText(h.activity());e.setHint(hint);
  Motion.showDialog(new AlertDialog.Builder(h.activity()).setTitle(title)
   .setView(e).setPositiveButton("Baixar",(d,w)->{
    String n=e.getText().toString().trim()
     .replace("\t"," ").replace("\n"," ");
    if(n.isEmpty()){h.toast("Dê um nome à pasta");return;}
    ok.accept(n);})
   .setNegativeButton("Cancelar",null));}
 /** Abre a URL seguindo redirect na mao: cookie da sessao so vai
  *  para o MESMO host da URL original (e nunca em downgrade
  *  https->http); redirect para outro host vai sem cookie. */
 static HttpURLConnection openFollowing(String start)throws IOException{
  String cur=start;
  String origHost=hostOf(start);
  boolean origHttps=start.startsWith("https://");
  for(int hop=0;hop<6;hop++){
   HttpURLConnection cn=(HttpURLConnection)new URL(cur).openConnection();
   cn.setInstanceFollowRedirects(false);
   cn.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
   cn.setConnectTimeout(15000);cn.setReadTimeout(30000);
   boolean sameHost=origHost.equalsIgnoreCase(hostOf(cur));
   boolean downgrade=origHttps&&cur.startsWith("http://");
   if(sameHost&&!downgrade){
    String cookie=android.webkit.CookieManager.getInstance().getCookie(cur);
    if(cookie!=null)cn.setRequestProperty("Cookie",cookie);}
   int code=cn.getResponseCode();
   if(code==301||code==302||code==303||code==307||code==308){
    String loc=cn.getHeaderField("Location");
    cn.disconnect();
    if(loc==null||loc.isEmpty())throw new IOException("redirect sem destino");
    cur=new URL(new URL(cur),loc).toString();
    if(!cur.startsWith("http://")&&!cur.startsWith("https://"))
     throw new IOException("redirect para esquema estranho");
    continue;}
   return cn;
  }
  throw new IOException("redirects demais");
 }
 static String cleanField(String s){
  return s==null?"":s.replace("\t"," ").replace("\n"," ").trim();}
 static void download(Host h,List<String> urls,Dest dest,
   String originTitle,String originUrl){
  final String folder=dest.appFolder;
  // dedupe pela URL exata (antes cortava a query e perdia imagem
  // assinada / juntava imagens diferentes), cookies da sessao so
  // no mesmo host, progresso, cancelar de verdade e teto por arquivo.
  LinkedHashSet<String> uniq=new LinkedHashSet<>();
  for(String u:urls)if(u!=null&&u.startsWith("http"))uniq.add(u);
  List<String> list=new ArrayList<>(uniq);
  if(list.size()>MAX_DOWNLOAD)list=new ArrayList<>(list.subList(0,MAX_DOWNLOAD));
  if(list.isEmpty()){h.toast("Nenhuma imagem para baixar");return;}
  final List<String> queue=list;
  final boolean[] cancel={false};
  ProgressDialog pd=new ProgressDialog(h.activity());
  pd.setTitle("Baixando imagens");pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
  pd.setMax(queue.size());pd.setCancelable(true);
  pd.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancelar",(d,w)->cancel[0]=true);
  pd.setOnCancelListener(d->cancel[0]=true);
  Motion.showProgress(pd);
  com.victor.victorcria.novo.core.ActionNet.heavy("download:batch",()->{int ok=0;
   // So os arquivos DESTE download; ao salvar, rele a lista da pasta
   // e mescla — imagem que outra tela adicionou/apagou no meio do
   // download nao e sobrescrita pela lista velha do comeco.
   List<String> downloaded=new ArrayList<>();
   Runnable mergeSave=()->{
    synchronized(DOWNLOAD_LOCK){
     if(folder==null||downloaded.isEmpty())return; // galeria/aparelho nao cria pasta do app
     List<String> cur=h.store().list("imgs:"+folder);
     for(String p:downloaded)if(!cur.contains(p))cur.add(p);
     List<String> f=h.store().list("folders");
     if(!f.contains(folder)){f.add(folder);h.store().list("folders",f);}
     h.store().list("imgs:"+folder,cur);}};
   for(int i=0;i<queue.size()&&!cancel[0];i++){String orig=queue.get(i);
    // maior qualidade primeiro; se falhar, a URL original
    List<String> attempts=new ArrayList<>();
    attempts.add(upgrade(orig));
    if(!attempts.contains(orig))attempts.add(orig);
    for(String u:attempts){if(cancel[0])break;
    final int prog=i+1;
    h.activity().runOnUiThread(()->{if(pd.isShowing())pd.setProgress(prog);});
    File f=null;HttpURLConnection cn=null;
    try{cn=openFollowing(u);
     int code=cn.getResponseCode();
     String type=cn.getContentType();
     if(code<200||code>=300)continue;
     if(type!=null&&!type.startsWith("image/")&&!type.contains("octet-stream"))continue;
     if(cn.getContentLengthLong()>80L*1024*1024)continue;
     InputStream in=cn.getInputStream();
     f=new File(h.store().dir("images"),"dl"+System.nanoTime()+".img");
     FileOutputStream out=new FileOutputStream(f);byte[]buf=new byte[8192];int n;
     long total=0;boolean tooBig=false;
     while((n=in.read(buf))>0){if(cancel[0])break;total+=n;
      if(total>80L*1024*1024){tooBig=true;break;}out.write(buf,0,n);}
     out.close();in.close();
     if(!cancel[0]&&!tooBig&&f.length()>2000
      &&com.victor.victorcria.novo.core.PhantomItems.validImage(f.getAbsolutePath(),true)){
      if(folder!=null){downloaded.add(f.getAbsolutePath());ok++;}
      else{
       boolean saved=dest.galleryRel!=null
        ?ImageActions.exportToGalleryFolder(h.activity(),f,dest.galleryRel)
        :DeviceFolders.writeFile(h.activity(),dest.tree,f,
          ImageActions.mimeOf(f.getAbsolutePath()),
          "victorcria-"+System.nanoTime()
           +ImageActions.extForMime(ImageActions.mimeOf(f.getAbsolutePath())));
       f.delete(); // destino externo: nao fica copia escondida no app
       if(saved)ok++;}
      break;}
     else f.delete();
    }catch(Exception e){if(f!=null)f.delete();}
    finally{if(cn!=null)cn.disconnect();}
    } // attempts
    if(i%20==19)mergeSave.run(); // nao perde o ja baixado
   }
   mergeSave.run();
   final int done=ok;
   h.activity().runOnUiThread(()->{try{if(pd.isShowing())pd.dismiss();}catch(Exception ignored){}
    if(!h.activity().isFinishing())
     h.toast(done+" de "+queue.size()+" imagens em "+dest.label);});});
 }

 // ---------- fontes de sites salvos ----------
 static boolean isFontDownload(String u,String mime,String cd){
  String x=((u==null?"":u)+" "+(mime==null?"":mime)+" "+(cd==null?"":cd))
   .toLowerCase(Locale.ROOT);
  return x.contains(".ttf")||x.contains(".otf")||x.contains(".ttc")
   ||x.contains("font/")||x.contains("x-font")
   ||(x.contains(".zip")&&(x.contains("font")||x.contains("fonte")));}
 static String fontFileName(String u,String cd){
  String name="";
  if(cd!=null){
   java.util.regex.Matcher m=java.util.regex.Pattern
    .compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)").matcher(cd);
   if(m.find())name=m.group(1);}
  if(name.isEmpty()&&u!=null){
   String path=u.split("[?#]")[0];
   name=path.substring(path.lastIndexOf('/')+1);
   try{name=URLDecoder.decode(name,"UTF-8");}catch(Exception ignored){}}
  name=DeviceFolders.sanitizeName(name,"fonte");
  if(!name.toLowerCase(Locale.ROOT).matches(".*\\.(ttf|otf|ttc|zip)$"))
   name+=".ttf";
  return name;}
 /** Ao baixar fonte de site salvo/de fontes, pergunta: FONTES na
  *  memoria interna, criar nova pasta, escolher a pasta FONTES do
  *  aparelho ou instalar direto no app. */
 static void chooseFontDestination(Host h,String url,String cd){
  String name=fontFileName(url,cd);
  String[] opts={"FONTES na memória interna (Download/FONTES)",
   "Criar nova pasta na memória interna…",
   "Escolher pasta FONTES do aparelho…",
   "Instalar fonte no app"};
  Motion.showDialog(new AlertDialog.Builder(h.activity())
   .setTitle("Baixar fonte · "+name).setItems(opts,(d,w)->{
    if(w==0)downloadFont(h,url,name,"FONTES",null,false);
    else if(w==1)promptName(h,"Nova pasta na memória interna",
     "Nome da pasta",n->downloadFont(h,url,name,
      DeviceFolders.sanitizeSegment(n,"FONTES"),null,false));
    else if(w==2)DeviceFolders.choose(zArchiverHost(h),"primary:FONTES",
      tree->downloadFont(h,url,name,null,tree,false));
    else downloadFont(h,url,name,null,null,true);}));
 }
 static void downloadFont(Host h,String url,String name,String folder,
   android.net.Uri tree,boolean install){
  ProgressDialog pd=new ProgressDialog(h.activity());
  pd.setMessage("Baixando fonte…");pd.setCancelable(false);
  Motion.showProgress(pd);
  ActionNet.heavy("download:font",()->{
   byte[] data=null;String mime="application/octet-stream";
   HttpURLConnection cn=null;
   try{cn=openFollowing(url);
    int code=cn.getResponseCode();
    if(code>=200&&code<300&&cn.getContentLengthLong()<=60L*1024*1024){
     if(cn.getContentType()!=null)mime=cn.getContentType();
     InputStream in=cn.getInputStream();
     ByteArrayOutputStream bos=new ByteArrayOutputStream();
     byte[] buf=new byte[32768];int n;long total=0;
     while((n=in.read(buf))>0){total+=n;
      if(total>60L*1024*1024){bos=null;break;}bos.write(buf,0,n);}
     in.close();if(bos!=null)data=bos.toByteArray();}
   }catch(Exception ignored){}
   finally{if(cn!=null)cn.disconnect();}
   boolean ok=false;String where="";
   if(data!=null&&data.length>100){
    if(install){
     List<String> got=com.victor.victorcria.novo.themes.Fonts
      .installBytes(h,name,data);
     ok=!got.isEmpty();where=ok?"instalada no app: "+String.join(", ",got):"";
    }else if(tree!=null){
     ok=DeviceFolders.writeBytes(h.activity(),tree,data,mime,name);
     where="pasta do aparelho escolhida";
    }else{
     ok=saveToDownloads(h.activity(),data,mime,name,folder);
     where="Download/"+folder;}}
   final boolean done=ok;final String dest=where;
   h.activity().runOnUiThread(()->{
    try{if(pd.isShowing())pd.dismiss();}catch(Exception ignored){}
    if(h.activity().isFinishing()||h.activity().isDestroyed())return;
    h.toast(done?"Fonte salva em "+dest
     :"Não consegui baixar/salvar essa fonte");});});
 }
 /** Download/<pasta> na memoria interna via MediaStore (sem
  *  permissao ampla); FONTES e o destino padrao pedido. */
 static boolean saveToDownloads(Context c,byte[] data,String mime,
   String name,String folder){
  if(android.os.Build.VERSION.SDK_INT<29)return false;
  try{
   ContentValues v=new ContentValues();
   v.put(android.provider.MediaStore.Downloads.DISPLAY_NAME,name);
   v.put(android.provider.MediaStore.Downloads.MIME_TYPE,mime);
   v.put(android.provider.MediaStore.Downloads.RELATIVE_PATH,
    "Download/"+DeviceFolders.sanitizeSegment(folder,"FONTES"));
   v.put(android.provider.MediaStore.Downloads.IS_PENDING,1);
   android.net.Uri uri=c.getContentResolver().insert(
    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
   if(uri==null)return false;
   try(OutputStream out=c.getContentResolver().openOutputStream(uri)){
    if(out==null)return false;out.write(data);out.flush();}
   v.clear();v.put(android.provider.MediaStore.Downloads.IS_PENDING,0);
   c.getContentResolver().update(uri,v,null,null);
   return true;
  }catch(Exception e){return false;}}
 /** Links de fonte da pagina atual (qualquer site de fontes):
  *  escolher um baixa perguntando o destino FONTES/nova/instalar. */
 static void collectFontLinks(Host h,WebView wv,String rootUrl){
  String cur=wv.getUrl()==null?rootUrl:wv.getUrl();
  if(isFontDownload(cur,null,null)){chooseFontDestination(h,cur,null);return;}
  String js="(function(){try{var out=[],seen={};"
   +"document.querySelectorAll('a[href]').forEach(function(a){"
   +"if(/\\.(ttf|otf|ttc|zip)(\\?|#|$)/i.test(a.href)&&!seen[a.href])"
   +"{seen[a.href]=1;out.push(a.href)}});"
   +"return JSON.stringify(out.slice(0,200))}catch(e){return '[]'}})()";
  try{wv.evaluateJavascript(js,val->{
   List<String> links=new ArrayList<>();
   try{Object first=new org.json.JSONTokener(val).nextValue();
    org.json.JSONArray arr=first instanceof org.json.JSONArray
     ?(org.json.JSONArray)first:new org.json.JSONArray(String.valueOf(first));
    for(int i=0;i<arr.length();i++){
     String u=arr.optString(i,"");
     if(u.startsWith("http"))links.add(u);}}
   catch(Exception ignored){}
   if(links.isEmpty()){
    h.toast("Nenhum link de fonte (.ttf/.otf/.zip) nesta página");return;}
   String[] labels=new String[links.size()];
   for(int i=0;i<links.size();i++)labels[i]=fontFileName(links.get(i),null);
   Motion.showDialog(new AlertDialog.Builder(h.activity())
    .setTitle("Fontes nesta página").setItems(labels,
     (d,w)->chooseFontDestination(h,links.get(w),null)));
  });}catch(Exception e){h.toast("Não consegui ler os links de fonte");}}
 /** Baixa UMA imagem do site (maior qualidade primeiro, original
  *  de reserva, cookie so no mesmo host) direto como imagem
  *  inferior de inicio, sem passar por pasta. */
 public static void downloadHomeLower(Host h,String url,String pageUrl){
  if(url==null||!url.startsWith("http")){h.toast("Imagem inválida");return;}
  ProgressDialog pd=new ProgressDialog(h.activity());
  pd.setMessage("Baixando imagem inferior…");pd.setCancelable(false);
  Motion.showProgress(pd);
  com.victor.victorcria.novo.core.ActionNet.heavy("download:homeLower",()->{
   String saved=null;
   List<String> attempts=new ArrayList<>();
   attempts.add(upgrade(url));
   if(!attempts.contains(url))attempts.add(url);
   for(String u:attempts){
    File f=null;HttpURLConnection cn=null;
    try{cn=openFollowing(u);
     int code=cn.getResponseCode();String type=cn.getContentType();
     if(code<200||code>=300)continue;
     if(type!=null&&!type.startsWith("image/")&&!type.contains("octet-stream"))continue;
     if(cn.getContentLengthLong()>80L*1024*1024)continue;
     InputStream in=cn.getInputStream();
     f=new File(h.store().dir("images"),"homelower"+System.nanoTime()+".img");
     FileOutputStream out=new FileOutputStream(f);byte[]buf=new byte[8192];int n;
     long total=0;boolean tooBig=false;
     while((n=in.read(buf))>0){total+=n;
      if(total>80L*1024*1024){tooBig=true;break;}out.write(buf,0,n);}
     out.close();in.close();
     if(!tooBig&&f.length()>2000&&Ui.load(f.getAbsolutePath(),64)!=null){
      saved=f.getAbsolutePath();break;}
     f.delete();
    }catch(Exception e){if(f!=null)f.delete();}
    finally{if(cn!=null)cn.disconnect();}
   }
   final String done=saved;
   h.activity().runOnUiThread(()->{
    try{if(pd.isShowing())pd.dismiss();}catch(Exception ignored){}
    if(h.activity().isFinishing()||h.activity().isDestroyed())return;
    if(done==null){h.toast("Não consegui baixar essa imagem");return;}
    String host=hostOf(pageUrl==null?"":pageUrl);
    HomeLowerImage.applyPath(h,done,"Site salvo"+(host.isEmpty()?"":" · "+host));
    h.toast("Imagem inferior aplicada");h.go("Início");});});
 }
}
