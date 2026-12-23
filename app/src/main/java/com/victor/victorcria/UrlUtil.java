package com.victor.victorcria;

import java.net.URL;
import java.util.Locale;

/** Regras de URL dos sites salvos: domínio, chave da grade densa e
 *  se uma página salva pertence mesmo àquele site (anti-contaminação
 *  entre abas). Extraído da MainActivity na refatoração. */
public final class UrlUtil {
    static final int[] DENSE_LEVELS = {2, 3, 4, 6, 8};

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





    /** Remove parametros sensiveis (token/code/auth/senha...)
     *  da URL que vai para o backup: a pagina onde parou volta,
     *  a credencial embutida na query nao. */
    public static String stripSensitiveParams(String url) {
        if (url == null) return null;
        int q = url.indexOf('?');
        if (q < 0) return url;
        int hash = url.indexOf('#', q);
        String base = url.substring(0, q);
        String query = hash >= 0 ? url.substring(q + 1, hash)
                : url.substring(q + 1);
        String frag = hash >= 0 ? url.substring(hash) : "";
        StringBuilder kept = new StringBuilder();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            String name = pair;
            int eq = pair.indexOf('=');
            if (eq >= 0) name = pair.substring(0, eq);
            String n = name.toLowerCase(Locale.ROOT);
            if (n.contains("token") || n.contains("auth")
                    || n.contains("password") || n.contains("passwd")
                    || n.contains("secret") || n.contains("session")
                    || n.equals("code") || n.equals("key")
                    || n.equals("sig") || n.equals("signature")) {
                continue;
            }
            if (kept.length() > 0) kept.append('&');
            kept.append(pair);
        }
        return kept.length() == 0 ? base + frag
                : base + "?" + kept + frag;
    }

    public static String extensionOfUrl(String str) {
        int lastIndexOf = str.lastIndexOf(46);
        if (lastIndexOf < 0) {
            return "jpg";
        }
        String lowerCase = str.substring(lastIndexOf + 1).toLowerCase(Locale.ROOT);
        int indexOf = lowerCase.indexOf(63);
        if (indexOf >= 0) {
            lowerCase = lowerCase.substring(0, indexOf);
        }
        if (lowerCase.equals("jpeg")) {
            lowerCase = "jpg";
        }
        return (lowerCase.equals("jpg") || lowerCase.equals("png") || lowerCase.equals("webp") || lowerCase.equals("gif")) ? lowerCase : "jpg";
    }

    public static int stepDenseLevel(int i, int i2) {
        int i3 = 0;
        int i4 = 0;
        while (true) {
            int[] iArr = DENSE_LEVELS;
            if (i3 >= iArr.length) {
                return iArr[Math.max(0, Math.min(iArr.length - 1, i4 + i2))];
            }
            if (iArr[i3] <= i) {
                i4 = i3;
            }
            i3++;
        }
    }
}
