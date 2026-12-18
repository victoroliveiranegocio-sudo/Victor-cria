package com.victor.victorcria;

import java.net.URL;
import java.util.Locale;

/** Regras de URL dos sites salvos: domínio, chave da grade densa e
 *  se uma página salva pertence mesmo àquele site (anti-contaminação
 *  entre abas). Extraído da MainActivity na refatoração. */
public final class UrlUtil {
    private UrlUtil() { }

    public static String domainOf(String str) {
        try {
            String host = new URL(str).getHost();
            return host == null ? "" : host.replaceFirst("^www\\.", "");
        } catch (Exception unused) {
            return "";
        }
    }

    public static String denseDomainKey(String str) {
        if (str == null) str = "";
        String domainOf = domainOf(str);
        return domainOf.contains("pinterest.") ? "pinterest.com"
                : domainOf.contains("instagram.") ? "instagram.com" : domainOf;
    }

    public static boolean plausibleResumeUrl(String homeUrl, String url) {
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return false;
        String home = domainOf(homeUrl == null ? "" : homeUrl)
                .toLowerCase(Locale.ROOT);
        String host = domainOf(url).toLowerCase(Locale.ROOT);
        if (home.isEmpty() || host.isEmpty()) return true;
        if (host.equals(home) || host.endsWith("." + home)
                || home.endsWith("." + host)) {
            return true;
        }
        if (home.equals("pin.it") && host.contains("pinterest.")) return true;
        if (home.contains("pinterest.") && host.equals("pin.it")) return true;
        return false;
    }
}
