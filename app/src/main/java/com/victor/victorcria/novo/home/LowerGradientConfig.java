package com.victor.victorcria.novo.home;
import com.victor.victorcria.novo.core.Store;
/** Configuracao do gradiente de transparencia real da imagem
 *  inferior (1.51; ENCAIXE 1.53): formato da curva, intensidade
 *  geral e alcance em cada um dos quatro lados. Padrao 1.53 =
 *  imagem ENCAIXADA embaixo e nas laterais como a capa em cima
 *  (base 0, laterais 0: foto sangra ate as bordas da tela, sem
 *  contorno) e so o topo dissolve, com alcance 78 e intensidade
 *  110 — progressao mais longa e agressiva na transparencia.
 *  Os quatro lados continuam regulaveis na ferramenta; a
 *  migracao 1.53 zera base/laterais uma vez p/ o encaixe valer
 *  tambem p/ quem ja tinha mexido. Vale p/ toda imagem futura
 *  (galeria/pastas/sites/IA/backup), porque quem aplica e a
 *  LowerHomeImageView, nao a imagem. */
public class LowerGradientConfig{
 public static final String K_FORMAT="homeLowerGradFormat";
 public static final String K_INTENSITY="homeLowerGradIntensity";
 public static final String K_TOP="homeLowerGradTop";
 public static final String K_BOTTOM="homeLowerGradBottom";
 public static final String K_LEFT="homeLowerGradLeft";
 public static final String K_RIGHT="homeLowerGradRight";
 public static final String K_FITTED="homeLowerGradFitted153";
 public static final String[] KEYS={K_FORMAT,K_INTENSITY,K_TOP,
  K_BOTTOM,K_LEFT,K_RIGHT};
 public static final String[] FORMATS={"suave","linear","expansivo","concentrado"};
 public static final String[] FORMAT_LABELS={"Suave","Linear","Expansivo","Concentrado"};
 public static final int DEF_INTENSITY=110,DEF_TOP=78,DEF_BOTTOM=0,
  DEF_LEFT=0,DEF_RIGHT=0;
 public String format="suave";
 public int intensity=DEF_INTENSITY,top=DEF_TOP,bottom=DEF_BOTTOM,
  left=DEF_LEFT,right=DEF_RIGHT;
 public LowerGradientConfig(){}
 public LowerGradientConfig(LowerGradientConfig o){copyFrom(o);}
 public void copyFrom(LowerGradientConfig o){
  if(o==null)return;
  format=validFormat(o.format);intensity=clampIntensity(o.intensity);
  top=clampSide(o.top);bottom=clampSide(o.bottom);
  left=clampSide(o.left);right=clampSide(o.right);}
 public static LowerGradientConfig fromStore(Store st){
  LowerGradientConfig c=new LowerGradientConfig();
  if(st==null)return c;
  c.format=validFormat(st.s(K_FORMAT,"suave"));
  c.intensity=clampIntensity(st.i(K_INTENSITY,DEF_INTENSITY));
  c.top=clampSide(st.i(K_TOP,DEF_TOP));
  c.bottom=clampSide(st.i(K_BOTTOM,DEF_BOTTOM));
  c.left=clampSide(st.i(K_LEFT,DEF_LEFT));
  c.right=clampSide(st.i(K_RIGHT,DEF_RIGHT));
  // Migracao 1.53 (uma vez): encaixa embaixo/laterais como a capa
  // e reforca a dissolucao do topo. Depois disso o ajuste dele
  // na ferramenta manda de novo, sem a migracao desfazer.
  if(st.i(K_FITTED,0)==0){
   c.bottom=0;c.left=0;c.right=0;
   c.top=Math.max(c.top,DEF_TOP);
   c.intensity=Math.max(c.intensity,DEF_INTENSITY);
   c.save(st);st.putI(K_FITTED,1);}
  return c;}
 public void save(Store st){
  if(st==null)return;
  st.putS(K_FORMAT,validFormat(format));
  st.putI(K_INTENSITY,clampIntensity(intensity));
  st.putI(K_TOP,clampSide(top));st.putI(K_BOTTOM,clampSide(bottom));
  st.putI(K_LEFT,clampSide(left));st.putI(K_RIGHT,clampSide(right));}
 public void reset(){format="suave";intensity=DEF_INTENSITY;
  top=DEF_TOP;bottom=DEF_BOTTOM;left=DEF_LEFT;right=DEF_RIGHT;}
 public static String validFormat(String f){
  if(f!=null)for(String x:FORMATS)if(x.equals(f))return f;
  return "suave";}
 public static int clampIntensity(int v){return Math.max(0,Math.min(200,v));}
 public static int clampSide(int v){return Math.max(0,Math.min(95,v));}
 /** Alcance efetivo de um lado (0..0.95 da vista): o valor do lado
  *  multiplicado pela intensidade geral. */
 public float extent(int sideValue){
  return Math.min(0.95f,clampSide(sideValue)*clampIntensity(intensity)/10000f);}
 public float topExtent(){return extent(top);}
 public float bottomExtent(){return extent(bottom);}
 public float leftExtent(){return extent(left);}
 public float rightExtent(){return extent(right);}
 /** Formato da curva: como o alfa nasce da borda (0) ate o corpo
  *  da imagem (1). Suave = smootherstep (padrao 1.50); linear =
  *  rampa reta; expansivo = sobe rapido e dissolve numa cauda
  *  longa; concentrado = fica transparente e assume no fim. */
 public float curve(float x){
  x=Math.max(0f,Math.min(1f,x));
  if("linear".equals(format))return x;
  if("expansivo".equals(format)){float u=1f-x;return 1f-u*u*u;}
  if("concentrado".equals(format))return x*x*x;
  // Suave 1.53: smootherstep aplicado duas vezes — progressao
  // mais agressiva na transparencia (fica invisivel por mais
  // caminho perto da borda, sem quina nas pontas) e o corpo da
  // imagem assume decidido depois do meio do alcance.
  float a=x*x*x*(x*(x*6f-15f)+10f);
  return a*a*(3f-2f*a);}
 /** Alfa a uma distancia d (0..1) da borda, com alcance e:
  *  alcance 0 = sem dissolucao nesse lado (alfa cheio). */
 public float ramp(float d,float e){
  if(e<=0.001f)return 1f;
  return curve(d/e);}
 /** Alfa final da camada (0 nitida, 1 blur, 2 ambiente) no ponto
  *  (x,y) da vista (1.52). A TRANSPARENCIA REAL manda: quem
  *  dissolve as bordas e o alfa da camada nitida, regulado nos
  *  quatro lados. Blur e ambiente NAO tem alcance proprio nem
  *  invadem os cantos (antes chegavam a 90%/55% onde a imagem
  *  ja devia estar invisivel, desenhando um borrao colorido com
  *  borda propria — print dele na 1.51): vivem so na FAIXA de
  *  transicao, proporcionais a a*(1-a) — zero na borda (canto
  *  100% transparente, o fundo da pagina aparece), zero no corpo
  *  (imagem nitida manda) e um reforco suave so no meio do
  *  caminho. Ambiente e minimo (0,06), blur discreto (0,30). */
 public float alpha(int layer,float x,float y){
  float a=1f;
  a*=ramp(y,topExtent());
  a*=ramp(1f-y,bottomExtent());
  a*=ramp(x,leftExtent());
  a*=ramp(1f-x,rightExtent());
  if(layer==0)return a;
  float band=4f*a*(1f-a);
  return (layer==1?0.30f:0.06f)*band;}
}
