package com.victor.victorcria.novo.sites;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
/** Bloqueador local de anuncios/rastreadores (1.38), sem rede e sem
 *  lista baixada: so dominios conhecidos de rede de anuncio e de
 *  rastreio. Nunca bloqueia a pagina principal (main frame), nem o
 *  proprio dominio do site aberto, nem conteudo — site adulto ou
 *  qualquer outro abre normal; o que cai e o pedido de anuncio de
 *  terceiro. Liga/desliga por site no + do site (chave
 *  "adblock:<url do site>", ligado por padrao). */
public final class AdBlock{
 private AdBlock(){}
 static final String[] BLOCKED={
  // redes de anuncio
  "doubleclick.net","googlesyndication.com","googleadservices.com",
  "adservice.google.com","amazon-adsystem.com","adsrvr.org",
  "adnxs.com","criteo.com","criteo.net","taboola.com","outbrain.com",
  "rubiconproject.com","pubmatic.com","openx.net","smartadserver.com",
  "casalemedia.com","advertising.com","yieldmo.com","sharethrough.com",
  "triplelift.com","33across.com","contextweb.com","lijit.com",
  "teads.tv","spotxchange.com","springserve.com","connatix.com",
  "revcontent.com","mgid.com","bidswitch.net","indexww.com",
  "sovrn.com","gumgum.com","media.net","inmobi.com","applovin.com",
  "unityads.unity3d.com","vungle.com","chartboost.com","ironsrc.com",
  "adcolony.com","startapp.com","mopub.com","smaato.net",
  "popads.net","popcash.net","propellerads.com","adsterra.com",
  "hilltopads.net","clickadu.com","pushground.com","evadav.com",
  // rastreadores / medicao
  "google-analytics.com","googletagmanager.com","connect.facebook.net",
  "scorecardresearch.com","quantserve.com","moatads.com",
  "hotjar.com","mixpanel.com","segment.io","segment.com",
  "amplitude.com","fullstory.com","clarity.ms","bat.bing.com",
  "analytics.twitter.com","ads-twitter.com","snap.licdn.com",
  "analytics.tiktok.com","mc.yandex.ru","hotjar.io",
  "optimizely.com","crazyegg.com","mouseflow.com","inspectlet.com",
  "branch.io","appsflyer.com","adjust.com","kochava.com",
  "demdex.net","omtrdc.net","everesttech.net","bluekai.com",
  "krxd.net","exelator.com","rlcdn.com","agkn.com","mathtag.com",
  "turn.com","dotomi.com","eyeota.net","id5-sync.com","liveramp.com",
  "adsymptotic.com","yieldlab.net","adform.net","weborama.com"};
 public static boolean isBlocked(String host){
  if(host==null||host.isEmpty())return false;
  String h=host.toLowerCase(Locale.ROOT);
  for(String d:BLOCKED)
   if(h.equals(d)||h.endsWith("."+d))return true;
  return false;}
 /** Resposta vazia 204: o pedido morre sem erro visivel na pagina. */
 public static WebResourceResponse emptyResponse(){
  Map<String,String> headers=new HashMap<>();
  headers.put("Access-Control-Allow-Origin","*");
  return new WebResourceResponse("text/plain","utf-8",204,
   "No Content",headers,new ByteArrayInputStream(new byte[0]));}
}
