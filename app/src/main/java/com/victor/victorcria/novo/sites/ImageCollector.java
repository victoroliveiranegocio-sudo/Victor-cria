package com.victor.victorcria.novo.sites;
import java.util.*;
import org.json.JSONArray;
/** Coletor de imagens da tela (1.36), segmentado e limitado.
 *  Antes: querySelectorAll('*') + getComputedStyle em TODOS os
 *  elementos a cada 1,2s, sem trava de execucao simultanea — em
 *  galeria pesada isso forcava layout sem parar, acumulava
 *  avaliacoes de JS e derrubava o app (falhas continuas).
 *  Agora: so img/picture/video[poster]/a[href de imagem] e fundo
 *  inline, teto por leitura, retorno em JSON de verdade e, para
 *  cada imagem, a MAIOR qualidade que o site oferece (srcset pelo
 *  maior descritor, data-original/full/large, link pai p/ arquivo). */
public final class ImageCollector{
 public static final int MAX_PER_READ=800;
 public static final int MAX_READ_TOTAL=1200;
 private ImageCollector(){}
 /** Maior qualidade possivel a partir da URL da miniatura:
  *  Pinterest originals, WordPress/Shopify sem sufixo de tamanho,
  *  Blogger/Google s0, thumb->full. Se a versao grande falhar, o
  *  download tenta a URL original (nunca perde a imagem). */
 public static String upgrade(String u){
  if(u==null)return "";
  String o=u;
  o=o.replaceAll("/(236x|474x|564x|736x)/","/originals/"); // Pinterest
  o=o.replaceAll("-(\\d{2,4})x(\\d{2,4})(\\.(jpe?g|png|webp|gif))","$3"); // WP
  o=o.replaceAll("_(\\d{2,4})x(\\d{2,4})(\\.(jpe?g|png|webp|gif))","$3"); // Shopify
  o=o.replaceAll("/s\\d{2,4}(-c)?/","/s0/"); // Blogger
  o=o.replaceAll("=w\\d{2,4}(-h\\d{2,4})?(-[a-z]+)?$","=s0"); // googleusercontent
  o=o.replaceAll("(?i)/thumbs?/","/full/");
  o=o.replaceAll("(?i)([_-])thumb(\\.(jpe?g|png|webp|gif))","$2");
  // Pinterest qualquer tamanho conhecido -> originals (fallback: original)
  o=o.replaceAll("(?i)(i\\.pinimg\\.com/)(?:\\d+x|\\d+x\\d+|originals)/","$1originals/");
  return o;}
 public static final String JS=
  "(function(){try{var out=[],seen={};"
  +"function abs(u){try{return new URL(u,location.href).href}catch(e){return ''}}"
  +"function push(u){if(!u||out.length>="+MAX_PER_READ+")return;"
  +"u=abs(u);if(!/^https?:/i.test(u)||/\\.svg(\\?|#|$)/i.test(u))return;"
  +"if(seen[u])return;seen[u]=1;out.push(u)}"
  +"function bestSrcset(ss,cands){if(!ss)return;"
  +"ss.split(',').forEach(function(p){var m=p.trim().match(/^(\\S+)(?:\\s+(\\d+)w|\\s+([\\d.]+)x)?/);"
  +"if(m)cands.push([m[2]?+m[2]:(m[3]?+m[3]*1000:1),m[1]])})}"
  +"document.querySelectorAll('img').forEach(function(i){"
  +"if(out.length>="+MAX_PER_READ+")return;var cands=[];"
  +"['data-original','data-full','data-large','data-zoom-src','data-src','data-lazy-src']"
  +".forEach(function(a){var v=i.getAttribute(a);if(v)cands.push([90000,v])});"
  +"bestSrcset(i.getAttribute('srcset'),cands);"
  +"bestSrcset(i.getAttribute('data-srcset'),cands);"
  +"var pic=i.closest?i.closest('picture'):null;"
  +"if(pic)pic.querySelectorAll('source').forEach(function(s){"
  +"bestSrcset(s.getAttribute('srcset'),cands)});"
  +"var a=i.closest?i.closest('a[href]'):null;"
  +"if(a&&/\\.(jpe?g|png|webp|gif|avif)(\\?|#|$)/i.test(a.href))"
  +"cands.push([100000,a.href]);"
  +"var cur=i.currentSrc||i.src;if(cur)cands.push([i.naturalWidth||1,cur]);"
  +"if(!cands.length)return;"
  +"cands.sort(function(x,y){return y[0]-x[0]});"
  // icone/pixel de rastreio: sem candidato grande, fora
  +"if(cands[0][0]<80&&(i.naturalWidth>0&&i.naturalWidth<80))return;"
  +"push(cands[0][1])});"
  +"document.querySelectorAll('video[poster]').forEach(function(v){push(v.poster)});"
  // Qualquer site/rede social/banco de imagens: capa social, link
  // de imagem, preload e links diretos p/ arquivo de imagem.
  +"document.querySelectorAll('meta[property=\"og:image\"],meta[name=\"twitter:image\"],meta[itemprop=\"image\"]')"
  +".forEach(function(m){push(m.getAttribute('content'))});"
  +"document.querySelectorAll('link[rel=\"image_src\"],link[rel=\"preload\"][as=\"image\"]')"
  +".forEach(function(m){push(m.getAttribute('href'))});"
  +"document.querySelectorAll('source[src]').forEach(function(m){push(m.getAttribute('src'))});"
  +"document.querySelectorAll('a[href]').forEach(function(a){"
  +"if(/\\.(jpe?g|png|webp|gif|avif)(\\?|#|$)/i.test(a.href))push(a.href)});"
  +"var bg=document.querySelectorAll('[style*=\"background\"]');"
  +"for(var k=0;k<bg.length&&k<300;k++){"
  +"var m=(bg[k].getAttribute('style')||'').match(/url\\(['\\\"]?([^'\\\")]+)/);"
  +"if(m)push(m[1])}"
  +"return JSON.stringify(out)}catch(e){return '[]'}})()";
 /** evaluateJavascript devolve JSON (string com array dentro);
  *  parse de verdade, sem replace que corrompia URL com escape. */
 public static List<String> parse(String val){
  List<String> out=new ArrayList<>();
  if(val==null||val.equals("null"))return out;
  try{
   String s=val;
   // valor vem como string JSON: "\"[\\\"http...\\\"]\""
   Object first=new org.json.JSONTokener(s).nextValue();
   JSONArray arr=first instanceof JSONArray?(JSONArray)first
     :new JSONArray(String.valueOf(first));
   for(int i=0;i<arr.length()&&out.size()<MAX_PER_READ;i++){
    String u=upgrade(arr.optString(i,"").trim());
    if(u.startsWith("http")&&!out.contains(u))out.add(u);}
  }catch(Exception ignored){}
  return out;
 }
}
