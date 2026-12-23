package com.victor.victorcria;

import java.util.Locale;

/** Bloqueador de anúncios/rastreadores dos sites salvos.
 *  Duas camadas: (1) rede — pedidos para domínios de anúncio são
 *  cortados antes de baixar; (2) visual — CSS esconde os espaços
 *  de anúncio que sobrarem na página. */
public final class AdBlock {
    private AdBlock() { }

    private static final String[] BLOCKED_HOSTS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagmanager.com", "google-analytics.com", "adservice.google.",
        "amazon-adsystem.com", "adsystem.amazon.", "taboola.com",
        "outbrain.com", "criteo.com", "criteo.net", "adnxs.com",
        "adsrvr.org", "rubiconproject.com", "pubmatic.com", "openx.net",
        "smartadserver.com", "adform.net", "adroll.com", "quantserve.com",
        "scorecardresearch.com", "moatads.com", "doubleverify.com",
        "adsafeprotected.com", "casalemedia.com", "contextweb.com",
        "lijit.com", "sovrn.com", "yieldmo.com", "sharethrough.com",
        "teads.tv", "spotxchange.com", "springserve.com", "indexww.com",
        "33across.com", "triplelift.com", "gumgum.com", "zedo.com",
        "exoclick.com", "exosrv.com", "juicyads.com", "trafficjunky.net",
        "trafficfactory.biz", "adsterra.com", "propellerads.com",
        "popads.net", "popcash.net", "hilltopads.net", "clickadu.com",
        "mgid.com", "revcontent.com", "ad-maven.com", "pushground.com",
        "adcash.com", "bidvertiser.com", "infolinks.com", "vibrantmedia.com",
        "media.net", "chitika.net", "kontera.com", "popunder.net",
        "adskeeper.com", "adblade.com", "content.ad", "zergnet.com",
        "analytics.twitter.com",
        "ads.twitter.com", "ads.linkedin.com", "snap.licdn.com",
        "bat.bing.com", "ads.yahoo.com", "analytics.yahoo.com",
        "hotjar.com", "fullstory.com", "mixpanel.com",
        "amplitude.com", "heapanalytics.com",
        "clarity.ms", "mouseflow.com", "smartlook.com", "luckyorange.com",
        "onesignal.com", "pushwoosh.com", "addthis.com", "sharethis.com",
        "disqusads.com", "yieldlab.net", "adition.com", "stroeer.com",
        "plista.com", "ligatus.com", "seedtag.com", "sunmedia.tv",
        "kiosked.com", "improvedigital.com", "freewheel.tv",
        "ads.stickyadstv.com", "stickyadstv.com", "innovid.com",
        "flashtalking.com", "sizmek.com", "mediamath.com", "turn.com",
        "bluekai.com", "krxd.net", "demdex.net", "omtrdc.net",
        "everesttech.net", "mathtag.com", "agkn.com", "adsymptotic.com",
        "tribalfusion.com", "yieldmanager.com", "adbrite.com",
        "fastclick.net", "valueclick.com", "burstnet.com", "casale.com",
        "advertising.com", "atdmt.com", "specificclick.net",
        "zedo.com", "undertone.com", "adfusion.com", "clicksor.com",
        "adversal.com", "glijit.com", "popmyads.com", "adreactor.com",
        "ero-advertising.com", "adultadworld.com", "plugrush.com",
        "tsyndicate.com", "clickaine.com", "adincube.com", "a-ads.com",
        "coinzilla.com", "bitmedia.io", "cointraffic.io", "adbtc.top",
        "popunder.ru", "adpopunder.com", "onclickads.net", "onclkds.com",
        "mondiad.com", "richads.com", "push.house", "evadav.com",
        "galaksion.com", "rollerads.com", "ad.plus", "adxad.com",
        "bet365affiliates.com", "affiliates.", "go2cloud.org",
        "trk.", "tracking.", "tracker.", "analytics.", "ads.",
        "adserver.", "adservice.", "bannerads.", "popunder.",
        "doubleclick.", "syndication.", "ad-delivery.", "adskeeper."
    };

    private static final String[] BLOCKED_PATH_PARTS = {
        "/pagead/", "/adsbygoogle", "/adservice/", "/banner_ad",
        "/ad_banner", "/popup_ad", "/popunder", "/prebid", "/gpt.js",
        "/ads.js", "/ad.js?", "/advertisement", "/sponsored/",
        "/outbrain", "/taboola", "/criteo", "/smartadserver",
        "/adnxs", "/doubleclick", "/googlesyndication"
    };

    /** true se o pedido é de anúncio/rastreador e deve ser cortado.
     *  Nunca bloqueia a página principal (main frame). */
    public static boolean shouldBlock(String url, boolean isMainFrame) {
        if (isMainFrame || url == null) return false;
        String u = url.toLowerCase(Locale.ROOT);
        if (!u.startsWith("http://") && !u.startsWith("https://")) return false;
        int hostStart = u.indexOf("://") + 3;
        int hostEnd = u.length();
        for (char sep : new char[]{'/', '?', '#'}) {
            int atSep = u.indexOf(sep, hostStart);
            if (atSep >= 0 && atSep < hostEnd) hostEnd = atSep;
        }
        String host = u.substring(hostStart, hostEnd);
        int at = host.lastIndexOf('@'); // userinfo não é o host de verdade
        if (at >= 0) host = host.substring(at + 1);
        if (host.startsWith("[")) {
            int close = host.indexOf(']');
            if (close >= 0) host = host.substring(0, close + 1);
        } else {
            int port = host.indexOf(':');
            if (port >= 0) host = host.substring(0, port);
        }
        // FQDN com ponto final é o mesmo host: doubleclick.net. casa.
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        for (String blocked : BLOCKED_HOSTS) {
            // entrada terminada em "." é prefixo de subdomínio (ads., trk.);
            // domínio completo só casa exato ou como sufixo de subdomínio,
            // nunca como prefixo (content.ad != content.advantage.com)
            boolean hit = blocked.endsWith(".")
                    ? host.startsWith(blocked)
                    : host.equals(blocked) || host.endsWith("." + blocked);
            if (hit) return true;
        }
        String path = hostEnd < 0 ? "" : u.substring(hostEnd);
        for (String part : BLOCKED_PATH_PARTS) {
            if (path.contains(part)) return true;
        }
        return false;
    }

    /** CSS que esconde espaços de anúncio comuns na página. */
    public static final String COSMETIC_JS =
        "(function(){try{"
        + "if(document.getElementById('vc-adblock'))return;"
        + "var s=document.createElement('style');s.id='vc-adblock';"
        + "s.textContent="
        + "'ins.adsbygoogle,.adsbygoogle,.ads,#ads,[class*=\"ads-\"],[id*=\"ads-\"],[id^=\"google_ads\"],"
        + "[id*=\"taboola\"],[class*=\"taboola\"],[id*=\"outbrain\"],"
        + "[class*=\"outbrain\"],[class*=\"advert\"],[id*=\"advert\"],"
        + "[class*=\"ad-banner\"],[id*=\"ad-banner\"],[class*=\"banner-ad\"],"
        + "[class*=\"ad-container\"],[id*=\"ad-container\"],"
        + "[class*=\"ad-slot\"],[class*=\"adslot\"],[data-ad-slot],"
        + "[data-ad-client],[aria-label=\"Advertisement\"],"
        + "[aria-label=\"Anúncio\"],[class*=\"sponsored\"],"
        + "[id*=\"sponsored\"],[class*=\"mgid\"],[class*=\"revcontent\"],"
        + "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"],"
        + "iframe[src*=\"amazon-adsystem\"],iframe[src*=\"taboola\"],"
        + "iframe[src*=\"outbrain\"],iframe[src*=\"criteo\"]"
        + "{display:none!important;visibility:hidden!important;"
        + "height:0!important;min-height:0!important}';"
        + "(document.head||document.documentElement).appendChild(s);"
        + "}catch(e){}})();";
}
