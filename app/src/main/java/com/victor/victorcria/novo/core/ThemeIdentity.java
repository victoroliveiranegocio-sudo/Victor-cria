package com.victor.victorcria.novo.core;
import android.content.Context;
import android.graphics.*;
import java.io.InputStream;

/**
 * Identidades visuais dos temas claro/escuro (1.83, imagens dele):
 *  - CLARO: branco com manchas suaves rosa pastel e azul/violeta
 *    pastel (assets/fundo-claro.jpg.b64); textos PRETOS.
 *  - ESCURO: roxo profundo sobre preto, brilho violeta central
 *    (assets/fundo-escuro.jpg.b64); textos BRANCOS.
 * As imagens sao o fundo predominante quando o tema e selecionado
 * e nao ha foto de fundo propria (bgphoto): com bgphoto, a imagem
 * do usuario predomina e o grading segue ela (ButtonColors modo
 * fundo extrai dela, como sempre). Sem bgphoto, o grading geral
 * (botoes/icones/menus/janelas/cartoes/destaques) nasce destas
 * paletas, amostradas das imagens e aprofundadas so o bastante
 * p/ contraste de botao (texto do modo ja contrasta: preto sobre
 * a mancha azul mais forte = 8:1; branco sobre o brilho roxo
 * central = 9,6:1). Atualizacao TOTAL: nenhum lugar do app usa
 * cor de tema fora daqui/Theme/ButtonColors.
 */
public final class ThemeIdentity{
 private ThemeIdentity(){}
 public static final String ASSET_LIGHT="fundo-claro.jpg.b64";
 public static final String ASSET_DARK="fundo-escuro.jpg.b64";
 // Bases amostradas das imagens dele.
 public static final int BG_LIGHT=0xFFFBF7FF;   // branco lavanda
 public static final int BG_DARK=0xFF0D0218;    // preto roxo
 public static final int TEXT_LIGHT=0xFF000000; // preto (pedido dele)
 public static final int TEXT_DARK=0xFFFFFFFF;  // branco (pedido dele)
 public static final int SUB_LIGHT=0xFF3A2E4F;  // violeta escuro
 public static final int SUB_DARK=0xFFE4D8F5;   // lavanda clara
 public static final int CARD_LIGHT=0xCCFFFBFF;
 public static final int CARD_DARK=0xCC1D0A38;
 public static final int GLASS_LIGHT=0xB3FDF4FF;
 public static final int GLASS_DARK=0xB31D0A38;
 // Acentos/botoes: rosa e azul/violeta pastel aprofundados (claro);
 // violeta, magenta-violeta e azul-violeta do brilho (escuro).
 public static final int[] PALETTE_LIGHT=
  {0xFF5B54D6,0xFFC24FA6,0xFF7C4DE0};
 public static final int[] PALETTE_DARK=
  {0xFFB07CFF,0xFFC86BFF,0xFF7C8CFF};
 public static int bg(boolean dark){return dark?BG_DARK:BG_LIGHT;}
 public static int[] palette(boolean dark){
  return (dark?PALETTE_DARK:PALETTE_LIGHT).clone();}
 public static String asset(boolean dark){
  return dark?ASSET_DARK:ASSET_LIGHT;}

 private static Bitmap cachedLight,cachedDark;
 static{ActionNet.registerCache("theme-identity",level->{
  cachedLight=null;cachedDark=null;});}
 /** Fundo do tema decodificado fora da UI (cache por modo);
  *  devolve ja se estiver em memoria, senao chama de volta. */
 public static void loadBackground(Context c,boolean dark,
  java.util.function.Consumer<Bitmap> cb){
  Bitmap hit=dark?cachedDark:cachedLight;
  if(hit!=null){cb.accept(hit);return;}
  final Context app=c.getApplicationContext();
  ActionNet.io(null,()->{
   Bitmap b=null;
   // Imagens viajam em base64 (repositorio/push so aceita texto,
   // mesmo caminho dos icones launcher); decode fora da UI.
   try(InputStream in=app.getAssets().open(asset(dark))){
    java.io.ByteArrayOutputStream txt=new java.io.ByteArrayOutputStream();
    byte[] buf=new byte[8192];int n;
    while((n=in.read(buf))>0)txt.write(buf,0,n);
    byte[] jpg=android.util.Base64.decode(txt.toByteArray(),
     android.util.Base64.DEFAULT);
    b=BitmapFactory.decodeByteArray(jpg,0,jpg.length);
   }catch(Exception ignored){}
   if(b!=null){if(dark)cachedDark=b;else cachedLight=b;}
   final Bitmap out=b;
   ActionNet.ui(null,()->cb.accept(out));
  });
 }
}
