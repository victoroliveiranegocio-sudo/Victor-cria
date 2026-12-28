package com.victor.victorcria.novo.core;
import android.graphics.*;
import java.io.File;
import java.util.*;

/**
 * Cores dos botoes do app inteiro (1.54), padrao unico:
 *  - "fundo" (padrao): tres cores dominantes e distintas extraidas
 *    automaticamente da imagem de fundo (bgphoto do usuario
 *    predomina; sem ela, vale a identidade do tema claro/escuro
 *    e sua imagem embutida, 1.83), sem precisar tocar em
 *    "Paleta da foto";
 *  - "tema": acentos do tema em uso (accent/accent2 + analoga);
 *  - "paleta" (1.70): paleta salva/gerada em Cores escolhida em
 *    Temas > Paleta do app, aplicada de forma inteligente (cores
 *    distintas, contraste com o modo claro/escuro, neutros
 *    preservados) — nunca qualquer cor de qualquer jeito;
 *  - "neutro": preto no claro / lavanda clara no escuro.
 * A extracao e pequena (decode <=128px) e fica em cache por
 * caminho+mtime+modo, entao reconstruir paginas nao decodifica de novo.
 * Configuracao em Temas > Cores dos botoes.
 */
public final class ButtonColors{
 public static final String KEY="buttonColorMode";
 public static final String FUNDO="fundo",TEMA="tema",NEUTRO="neutro",
  PALETA="paleta";
 // Snapshot da paleta aplicada ao app (1.70): "#HEX,#HEX,..." +
 // nome de origem. Backup: incluir as duas chaves (o modo ja vai).
 public static final String PALETTE_COLORS_KEY="appPaletteColors";
 public static final String PALETTE_NAME_KEY="appPaletteName";
 private static final Map<String,int[]> CACHE=new HashMap<>();
 static{ActionNet.registerCache("button-colors",level->{synchronized(CACHE){CACHE.clear();}});}
 private ButtonColors(){}
 public static String valid(String m){
  return TEMA.equals(m)||NEUTRO.equals(m)||PALETA.equals(m)?m:FUNDO;}
 public static int[] palette(Store st,boolean dark,int accent,int accent2){
  return paletteFor(st,valid(st==null?FUNDO:st.s(KEY,FUNDO)),dark,accent,accent2);}
 public static int[] paletteFor(Store st,String mode,boolean dark,int accent,int accent2){
  mode=valid(mode);
  if(NEUTRO.equals(mode)){
   int base=dark?ThemeIdentity.SUB_DARK:ThemeIdentity.TEXT_LIGHT; // lavanda / preto
   return new int[]{base,base,base};}
  if(PALETA.equals(mode)&&st!=null){
   int[] smart=smartPalette(parseHexList(st.s(PALETTE_COLORS_KEY,"")),dark);
   if(smart!=null)return smart;
   return themePalette(accent,accent2,dark);} // sem snapshot: acentos
  if(TEMA.equals(mode)||st==null)return themePalette(accent,accent2,dark);
  String path=st.s("bgphoto","");
  // 1.83: sem foto propria, o fundo e a imagem da identidade do
  // tema e o grading nasce dela (nao mais da capa).
  if(path.isEmpty())return ThemeIdentity.palette(dark);
  File f=new File(path);
  String key=path+"@"+f.lastModified()+"@"+dark;
  synchronized(CACHE){int[] hit=CACHE.get(key);if(hit!=null)return hit.clone();}
  // 1.61: nada de decode na UI ao montar pagina/tema. Paleta
  // guardada abre na hora; sem ela, extrai atras pelo carregador
  // central e guarda p/ proximas aberturas (acentos ate chegar).
  int[] saved=readSaved(st,key);
  if(saved!=null){
   synchronized(CACHE){CACHE.put(key,saved.clone());}
   return saved;}
  Bitmap bmp=ImageLoader.cached(path,128);
  if(bmp!=null){
   int[] out=extract(bmp,dark,accent,accent2);
   synchronized(CACHE){if(CACHE.size()>8)CACHE.clear();CACHE.put(key,out.clone());}
   save(st,key,out);
   return out;}
  ImageLoader.load(path,128,b->{
   if(b==null)return;
   int[] out=extract(b,dark,accent,accent2);
   synchronized(CACHE){if(CACHE.size()>8)CACHE.clear();CACHE.put(key,out.clone());}
   save(st,key,out);});
  return themePalette(accent,accent2,dark);
 }
 private static int[] readSaved(Store st,String key){
  try{
   String raw=st.s("buttonPaletteCache","");
   String[] a=raw.split("\\|",-1);
   if(a.length==4&&a[0].equals(key))
    return new int[]{Integer.parseInt(a[1]),Integer.parseInt(a[2]),
     Integer.parseInt(a[3])};
  }catch(Exception ignored){}
  return null;}
 private static void save(Store st,String key,int[] pal){
  try{st.p.edit().putString("buttonPaletteCache",
   key+"|"+pal[0]+"|"+pal[1]+"|"+pal[2]).apply();}
  catch(Exception ignored){}}
 static int[] themePalette(int accent,int accent2,boolean dark){
  float[] hsv=new float[3];Color.colorToHSV(accent,hsv);
  int third=Color.HSVToColor(new float[]{(hsv[0]+38f)%360,
   Math.max(.45f,Math.min(.9f,hsv[1])),Math.max(.42f,Math.min(.92f,hsv[2]))});
  return new int[]{vivid(accent,dark),vivid(accent2,dark),vivid(third,dark)};}
 /** Mesma leitura das ondas: frequencia + saturacao, tres cores
  *  distintas; foto monocromatica completa com analogas dela. */
 static int[] extract(Bitmap bmp,boolean dark,int accent,int accent2){
  int step=Math.max(1,Math.min(bmp.getWidth(),bmp.getHeight())/64);
  Map<Integer,long[]> buckets=new HashMap<>();
  for(int y=0;y<bmp.getHeight();y+=step)for(int x=0;x<bmp.getWidth();x+=step){
   int p=bmp.getPixel(x,y);if(Color.alpha(p)<128)continue;
   int k=((Color.red(p)>>4)<<8)|((Color.green(p)>>4)<<4)|(Color.blue(p)>>4);
   long[] a=buckets.get(k);if(a==null){a=new long[4];buckets.put(k,a);}
   a[0]++;a[1]+=Color.red(p);a[2]+=Color.green(p);a[3]+=Color.blue(p);}
  if(buckets.isEmpty())return themePalette(accent,accent2,dark);
  List<Integer> cand=new ArrayList<>();List<Double> score=new ArrayList<>();
  for(long[] a:buckets.values()){
   int col=Color.rgb((int)(a[1]/a[0]),(int)(a[2]/a[0]),(int)(a[3]/a[0]));
   float[] hsv=new float[3];Color.colorToHSV(col,hsv);
   double light=1-Math.abs(hsv[2]-0.58)*1.15;
   cand.add(col);score.add(Math.sqrt(a[0])*(0.30+hsv[1])*(0.45+Math.max(0,light)));}
  List<Integer> order=new ArrayList<>();
  for(int i=0;i<cand.size();i++)order.add(i);
  Collections.sort(order,(a,b)->Double.compare(score.get(b),score.get(a)));
  List<Integer> picked=new ArrayList<>();
  for(int i:order){
   if(picked.size()>=3)break;
   int col=vivid(cand.get(i),dark);boolean far=true;
   for(int o:picked)if(distance(col,o)<56){far=false;break;}
   if(far)picked.add(col);}
  if(!picked.isEmpty()){
   float[] hsv=new float[3];Color.colorToHSV(picked.get(0),hsv);
   for(float shift:new float[]{38f,-38f}){
    if(picked.size()>=3)break;
    int col=Color.HSVToColor(new float[]{(hsv[0]+shift+360)%360,
     Math.max(.45f,Math.min(.9f,hsv[1])),Math.max(.42f,Math.min(.92f,hsv[2]))});
    if(!picked.contains(col))picked.add(col);}}
  int[] fb=themePalette(accent,accent2,dark);int[] out=new int[3];
  for(int i=0;i<3;i++)out[i]=i<picked.size()?picked.get(i):fb[i];
  return out;
 }
 /** Cor da foto/tema com presenca de botao, sem virar outra cor. */
 static int vivid(int col,boolean dark){
  float[] hsv=new float[3];Color.colorToHSV(col,hsv);
  if(hsv[1]<.14f){ // neutro da foto/paleta: lavanda no escuro, pastel
   // no claro — nao inventa cor onde o fundo e cinza/branco/preto
   hsv[1]=Math.min(hsv[1],.10f);
   hsv[2]=dark?Math.max(.62f,Math.min(.92f,hsv[2]))
              :Math.max(.28f,Math.min(.55f,hsv[2]));
   return Color.HSVToColor(hsv);}
  hsv[1]=Math.max(.42f,Math.min(.92f,hsv[1]));
  hsv[2]=Math.max(dark?.50f:.42f,Math.min(dark?.96f:.84f,hsv[2]));
  return Color.HSVToColor(hsv);}
 /** "#HEX,#HEX" -> cores (invalidas fora, sem duplicar). */
 public static List<Integer> parseHexList(String raw){
  List<Integer> out=new ArrayList<>();
  if(raw==null)return out;
  for(String hx:raw.split(",")){
   String n=hx.trim().toUpperCase(Locale.ROOT);
   if(!n.startsWith("#"))n="#"+n;
   if(!n.matches("#[0-9A-F]{6}"))continue;
   int c=Color.parseColor(n);
   if(!out.contains(c))out.add(c);}
  return out;}
 public static String hexOf(int c){
  return String.format(Locale.ROOT,"#%06X",c&0xFFFFFF);}
 /** Paleta de Cores virando paleta do app, com criterio: escolhe
  *  ate 3 cores distintas e presentes, ajusta cada uma ao modo
  *  (claro rosa/azul pastel / escuro roxo profundo) garantindo contraste
  *  minimo com o fundo do modo, preserva neutros e completa com
  *  analogas da principal quando a paleta e monocromatica.
  *  Devolve null sem nenhuma cor valida (quem chama cai no tema). */
 public static int[] smartPalette(List<Integer> colors,boolean dark){
  if(colors==null||colors.isEmpty())return null;
  List<Integer> cand=new ArrayList<>();
  for(int c:colors)if(!cand.contains(c))cand.add(c);
  // Presenca: saturacao e distancia do fundo do modo mandam;
  // cor quase igual ao fundo nao vira botao invisivel.
  int bg=ThemeIdentity.bg(dark);
  cand.sort((a,b)->Double.compare(presence(b,bg),presence(a,bg)));
  List<Integer> picked=new ArrayList<>();
  for(int c:cand){
   if(picked.size()>=3)break;
   int adj=adjustForMode(c,dark);
   boolean far=true;
   for(int o:picked)if(distance(adj,o)<48){far=false;break;}
   if(far)picked.add(adj);}
  if(picked.isEmpty())return null;
  float[] hsv=new float[3];Color.colorToHSV(picked.get(0),hsv);
  for(float shift:new float[]{38f,-38f}){
   if(picked.size()>=3)break;
   int col=Color.HSVToColor(new float[]{(hsv[0]+shift+360)%360,
    Math.max(.45f,Math.min(.9f,hsv[1])),
    Math.max(.45f,Math.min(.9f,hsv[2]))});
   col=adjustForMode(col,dark);
   if(!picked.contains(col))picked.add(col);}
  int[] out=new int[3];
  for(int i=0;i<3;i++)out[i]=picked.get(Math.min(i,picked.size()-1));
  return out;}
 static double presence(int c,int bg){
  float[] hsv=new float[3];Color.colorToHSV(c,hsv);
  return distance(c,bg)/441.0+hsv[1]*0.9
   +(1-Math.abs(hsv[2]-0.58))*0.35;}
 /** Ajusta brilho/saturacao ao modo ate contraste >= ~2,4:1 com o
  *  fundo do modo (botao/icone legivel sem virar outra cor). */
 static int adjustForMode(int col,boolean dark){
  int out=vivid(col,dark);
  double bgLum=luminance(ThemeIdentity.bg(dark));
  for(int i=0;i<12;i++){
   double l=luminance(out);
   double ratio=(Math.max(l,bgLum)+0.05)/(Math.min(l,bgLum)+0.05);
   if(ratio>=2.4)break;
   float[] hsv=new float[3];Color.colorToHSV(out,hsv);
   hsv[2]=dark?Math.min(.97f,hsv[2]+.06f):Math.max(.18f,hsv[2]-.06f);
   out=Color.HSVToColor(hsv);}
  return out;}
 static double distance(int a,int b){
  int dr=Color.red(a)-Color.red(b),dg=Color.green(a)-Color.green(b),
   db=Color.blue(a)-Color.blue(b);
  return Math.sqrt(dr*dr+dg*dg+db*db);}
 /** Texto legivel sobre a cor do botao: preto ou branco pelo
  *  contraste real (luminancia relativa), sem contorno. */
 public static int onColor(int bg){
  double l=luminance(bg);
  double withBlack=(l+0.05)/0.05,withWhite=1.05/(l+0.05);
  return withBlack>=withWhite?0xFF111827:0xFFFFFFFF;}
 public static double luminance(int c){
  return 0.2126*lin(Color.red(c))+0.7152*lin(Color.green(c))+0.0722*lin(Color.blue(c));}
 static double lin(int v){double s=v/255.0;
  return s<=0.03928?s/12.92:Math.pow((s+0.055)/1.055,2.4);}
 public static int blend(int a,int b,float f){
  return Color.rgb(Math.round(Color.red(a)+(Color.red(b)-Color.red(a))*f),
   Math.round(Color.green(a)+(Color.green(b)-Color.green(a))*f),
   Math.round(Color.blue(a)+(Color.blue(b)-Color.blue(b))*f));}
 public static int withAlpha(int c,int alpha){
  return Color.argb(Math.max(0,Math.min(255,alpha)),
   Color.red(c),Color.green(c),Color.blue(c));}
}
