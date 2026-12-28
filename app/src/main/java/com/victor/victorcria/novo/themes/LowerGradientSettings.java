package com.victor.victorcria.novo.themes;
import android.content.*;import android.graphics.*;import android.view.*;
import android.widget.*;
import com.victor.victorcria.novo.core.*;
import com.victor.victorcria.novo.home.*;
import java.io.File;import java.util.*;
/** Menus de configuracao do gradiente da imagem inferior (1.51):
 *  formato da curva, intensidade geral e alcance nos quatro lados,
 *  com GRAFICO das curvas de alfa e previa ao vivo. Tudo e
 *  transparencia real: o alfa da imagem nasce 0 na borda regulada
 *  e assume ate o corpo — nao e veu de cor por cima. Arrastar
 *  qualquer controle atualiza previa+grafico na hora e ja grava;
 *  voltar por gesto mostra o resultado na inicial. */
public class LowerGradientSettings{
 public static final String TITLE="Gradiente da imagem inferior";
 static final int[] SIDE_COLORS={0xFF22D3EE,0xFFFB923C,0xFF4ADE80,0xFFF472B6};
 static final String[] SIDE_NAMES={"Topo","Base","Esquerda","Direita"};
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LowerGradientConfig cfg=LowerGradientConfig.fromStore(st);
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,TITLE,28,true));
  col.addView(Ui.sub(c,t,"Transparência real no alfa da imagem: ela nasce "
   +"invisível na borda e assume aos poucos, mesclando com capa, ondas e "
   +"fundo. Padrão: encaixada embaixo e nas laterais como a capa, "
   +"só o topo dissolvendo. Regule o formato da curva, a intensidade e cada lado — a "
   +"prévia e o gráfico acompanham ao vivo. O desfoque de ambiente "
   +"não invade os cantos: só suaviza a faixa de transição, e onde "
   +"o gradiente manda sumir a imagem fica 100% transparente."));
  // Previa ao vivo sobre fundo quadriculado implicito da pagina:
  // usa a inferior atual; sem ela, capa/fundo; sem nada, amostra.
  LowerHomeImageView preview=new LowerHomeImageView(c);
  preview.setGradientConfig(cfg);
  col.addView(preview,new LinearLayout.LayoutParams(-1,620));
  String img=st.s(HomeLowerImage.KEY,"");
  if(img.isEmpty()||!new File(img).exists())img=st.s("cover","");
  if(img.isEmpty()||!new File(img).exists())img=st.s("bgphoto","");
  if(!img.isEmpty()&&new File(img).exists()){
   final String path=img;
   // 1.82: previa hi-res, mesmo pedido da Inicial/Perfil
   // (cache compartilhado, sem teto de miniatura).
   ImageLoader.loadHiResFor(preview,path,ImageLoader.DISPLAY_MAX,
    bmp->preview.post(()->{
     if(bmp!=null)preview.setImageBitmap(bmp);}));
  }else preview.setImageBitmap(sampleBitmap());
  GradientGraphView graph=new GradientGraphView(c,t,cfg);
  col.addView(graph,new LinearLayout.LayoutParams(-1,380));
  col.addView(Ui.sub(c,t,"Gráfico: distância da borda → alfa da imagem. "
   +"Topo (azul), base (laranja), esquerda (verde), direita (rosa). "
   +"Curva encostada embaixo = imagem transparente por mais caminho."));
  // Aplicar: grava, atualiza previa e grafico sem reconstruir a
  // pagina (arrastar nao perde o dedo nem a rolagem).
  Runnable apply=()->{cfg.save(st);preview.setGradientConfig(cfg);
   graph.setConfig(cfg);};
  // Formato da curva
  col.addView(Ui.text(c,t,"Formato do gradiente",19,true));
  col.addView(Ui.sub(c,t,"Suave dissolve sem quina; linear é rampa reta; "
   +"expansivo assume rápido com cauda longa; concentrado fica "
   +"transparente e assume no fim."));
  List<TextView> formatBtns=new ArrayList<>();
  LinearLayout frow=Ui.row(c);
  for(int i=0;i<LowerGradientConfig.FORMATS.length;i++){
   final String f=LowerGradientConfig.FORMATS[i];
   TextView b=Ui.text(c,t,"",16,false);
   b.setPadding(18,22,18,22);b.setGravity(Gravity.CENTER);
   b.setContentDescription("Formato "+LowerGradientConfig.FORMAT_LABELS[i]);
   b.setOnClickListener(v->{cfg.format=f;apply.run();
    refreshFormats(t,cfg,formatBtns);});
   formatBtns.add(b);
   frow.addView(b,new LinearLayout.LayoutParams(0,
    ViewGroup.LayoutParams.WRAP_CONTENT,1));}
  col.addView(frow);
  refreshFormats(t,cfg,formatBtns);
  // Intensidade geral
  Map<String,SeekBar> bars=new HashMap<>();
  Map<String,TextView> labels=new HashMap<>();
  addSlider(c,t,col,"Intensidade geral",
   "Multiplica o alcance dos quatro lados. 0% = sem gradiente "
   +"(borda seca); 200% = dissolução dobrada.",
   cfg.intensity,200,v->{cfg.intensity=v;apply.run();},bars,labels,"intensity");
  // Quatro lados
  col.addView(Ui.text(c,t,"Alcance em cada lado",19,true));
  col.addView(Ui.sub(c,t,"Quanto da imagem, a partir daquela borda, fica "
   +"dissolvendo. Base e laterais em 0% = foto encaixada nas "
   +"bordas da tela, sem contorno (padrão); só o topo dissolve."));
  addSlider(c,t,col,"Topo","Conexão com capa, ondas, data e objetivo.",
   cfg.top,95,v->{cfg.top=v;apply.run();},bars,labels,"top");
  addSlider(c,t,col,"Base","0% = encaixada na borda de baixo da tela (padrão).",
   cfg.bottom,95,v->{cfg.bottom=v;apply.run();},bars,labels,"bottom");
  addSlider(c,t,col,"Esquerda","Dissolução entrando pela lateral esquerda.",
   cfg.left,95,v->{cfg.left=v;apply.run();},bars,labels,"left");
  addSlider(c,t,col,"Direita","Dissolução entrando pela lateral direita.",
   cfg.right,95,v->{cfg.right=v;apply.run();},bars,labels,"right");
  // 1.52: sem botoes repetidos embaixo (predefinicoes/Ver na
  // inicial duplicavam as ferramentas de cima) — formato,
  // intensidade e os quatro lados acima sao as ferramentas;
  // voltar ao padrao/ver na inicial ficam so no menu +.
  h.setPlusOptions(
   PlusOption.page("Imagem inferior","▭",
    ()->h.show(HomeLowerImage.build(h),"Imagem inferior de início",
     ()->HomeLowerImage.build(h))),
   new PlusOption("Voltar ao padrão","↺",()->{
    cfg.reset();apply.run();syncAll(t,cfg,bars,labels,formatBtns);
    h.toast("Gradiente no padrão");}),
   new PlusOption("Ver na inicial","⌂",()->h.go("Início")));
  return Ui.scroll(c,col);
 }
 static void refreshFormats(Theme t,LowerGradientConfig cfg,
   List<TextView> btns){
  for(int i=0;i<btns.size();i++){
   boolean sel=LowerGradientConfig.FORMATS[i].equals(cfg.format);
   TextView b=btns.get(i);
   b.setText((sel?"✓ ":"")+LowerGradientConfig.FORMAT_LABELS[i]);
   b.setBackgroundColor(Color.TRANSPARENT); // sem tile (1.70)
   b.setTextColor(sel?t.buttonColor(i):t.text());
   b.setTypeface(t.typeface(sel));
   b.setScaleX(sel?1.04f:1f);b.setScaleY(sel?1.04f:1f);}}
 static void syncAll(Theme t,LowerGradientConfig cfg,
   Map<String,SeekBar> bars,Map<String,TextView> labels,
   List<TextView> formatBtns){
  setBar(bars,labels,"intensity",cfg.intensity);
  setBar(bars,labels,"top",cfg.top);
  setBar(bars,labels,"bottom",cfg.bottom);
  setBar(bars,labels,"left",cfg.left);
  setBar(bars,labels,"right",cfg.right);
  refreshFormats(t,cfg,formatBtns);}
 static void setBar(Map<String,SeekBar> bars,Map<String,TextView> labels,
   String key,int v){
  SeekBar sb=bars.get(key);if(sb!=null)sb.setProgress(v);
  TextView lb=labels.get(key);if(lb!=null)lb.setText(v+"%");}
 interface OnValue{void set(int v);}
 static void addSlider(Context c,Theme t,LinearLayout col,String name,
   String desc,int value,int max,OnValue onValue,
   Map<String,SeekBar> bars,Map<String,TextView> labels,String key){
  LinearLayout head=Ui.row(c);
  head.addView(Ui.text(c,t,name,17,true),
   new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
  TextView pct=Ui.text(c,t,value+"%",17,true);
  pct.setGravity(Gravity.END);head.addView(pct);
  col.addView(head);
  col.addView(Ui.sub(c,t,desc));
  SeekBar sb=Ui.seek(c,t);sb.setMax(max);sb.setProgress(value);
  sb.setContentDescription(name);
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    pct.setText(p+"%");if(u)onValue.set(p);}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}});
  col.addView(sb);
  bars.put(key,sb);labels.put(key,pct);}
 /** Amostra colorida quando ainda nao ha imagem: a previa mostra o
  *  gradiente do mesmo jeito. */
 static Bitmap sampleBitmap(){
  Bitmap bmp=Bitmap.createBitmap(800,520,Bitmap.Config.ARGB_8888);
  Canvas cv=new Canvas(bmp);Paint p=new Paint();
  LinearGradient g=new LinearGradient(0,0,800,520,
   new int[]{0xFF2563EB,0xFF9333EA,0xFFF97316},null,
   Shader.TileMode.CLAMP);
  p.setShader(g);cv.drawRect(0,0,800,520,p);
  p.setShader(null);p.setColor(0xCCFFFFFF);
  cv.drawCircle(400,260,120,p);
  return bmp;}
 /** Grafico das curvas de alfa dos quatro lados: eixo x = distancia
  *  da borda (0..100% da vista), eixo y = alfa (0..100%). */
 static class GradientGraphView extends View{
  private final Theme theme;private LowerGradientConfig cfg;
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  GradientGraphView(Context c,Theme t,LowerGradientConfig cfg){
   super(c);theme=t;this.cfg=new LowerGradientConfig(cfg);
   setContentDescription("Gráfico do gradiente dos quatro lados");}
  void setConfig(LowerGradientConfig c){
   cfg=new LowerGradientConfig(c);invalidate();}
  protected void onDraw(Canvas cv){
   int w=getWidth(),h=getHeight();if(w==0||h==0)return;
   float padL=56,padR=24,padT=28,padB=44;
   float gw=w-padL-padR,gh=h-padT-padB;
   // grade + eixos
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2f);
   for(int i=0;i<=4;i++){
    float y=padT+gh*i/4f,x=padL+gw*i/4f;
    paint.setColor(theme.dark?0x33FFFFFF:0x33000000);
    cv.drawLine(padL,y,padL+gw,y,paint);
    cv.drawLine(x,padT,x,padT+gh,paint);}
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(theme.text());paint.setTextSize(30f);
   cv.drawText("alfa",8,padT+8,paint);
   cv.drawText("borda",padL,h-10,paint);
   String right="corpo da imagem";
   cv.drawText(right,padL+gw-paint.measureText(right),h-10,paint);
   int[] sides={cfg.top,cfg.bottom,cfg.left,cfg.right};
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(6f);
   paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
   for(int s=0;s<4;s++){
    float extent=cfg.extent(sides[s]);
    paint.setColor(SIDE_COLORS[s]);
    Path path=new Path();
    for(int i=0;i<=64;i++){
     float d=i/64f;
     float a=extent<=0.001f?1f:cfg.curve(d/extent);
     float x=padL+gw*d,y=padT+gh*(1f-a);
     if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
    cv.drawPath(path,paint);}
   // legenda com alcance efetivo de cada lado
   paint.setStyle(Paint.Style.FILL);paint.setTextSize(30f);
   float lx=padL;
   for(int s=0;s<4;s++){
    String label=SIDE_NAMES[s]+" "+Math.round(cfg.extent(sides[s])*100)+"%";
    paint.setColor(SIDE_COLORS[s]);
    cv.drawCircle(lx+10,padT-8,9,paint);
    paint.setColor(theme.text());
    cv.drawText(label,lx+28,padT,paint);
    lx+=48+paint.measureText(label)+28;}}
 }
}
