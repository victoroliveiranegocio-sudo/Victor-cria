package com.victor.victorcria;

import android.content.Intent;
import android.net.Uri;
import java.util.Locale;

/** URLs dos sites salvos que dependem do Android (deep links,
 *  identidade da aba, fallback de intent). Separado do UrlUtil
 *  puro para os testes rodarem sem emulador. */
public final class SocialUrlUtil {
    private SocialUrlUtil() { }

    public static String deepLinkToWeb(String str) {
        try {
            Uri parse = Uri.parse(str);
            String str2 = "";
            String lowerCase = parse.getScheme() == null ? "" : parse.getScheme().toLowerCase(Locale.ROOT);
            String host = parse.getHost() == null ? "" : parse.getHost();
            if (parse.getPath() != null) {
                str2 = parse.getPath();
            }
            if (!"pinterest".equals(lowerCase)) {
                if (!"instagram".equals(lowerCase)) {
                    return null;
                }
                StringBuilder sb = new StringBuilder("https://www.instagram.com");
                if (str2.isEmpty()) {
                    str2 = "/";
                }
                sb.append(str2);
                return sb.toString();
            }
            StringBuilder sb2 = new StringBuilder("https://www.pinterest.com");
            if (str2.isEmpty()) {
                str2 = "/" + host + "/";
            }
            sb2.append(str2);
            return sb2.toString();
        } catch (Exception unused) {
            return null;
        }
    }
    public static String socialTabKey(String homeUrl, Store.SocialLink link) {
        if (link != null && link.id != null && !link.id.isEmpty()
                && link.url != null && link.url.equals(homeUrl)) {
            // id de banco efêmero é aleatório a cada toque; ele só vale
            // como identidade se o link estiver salvo (checado no open)
            return "link:" + link.id;
        }
        return "url:" + (homeUrl == null ? "" : homeUrl);
    }
    public static String socialScrollKey(SocialTab tab, String url) {
        return (tab == null ? "" : tab.key) + "\n" + normalizeScrollUrl(url);
    }

    /** Chave antiga (URL crua), só para migrar rolagem já salva. */
    static String legacySocialScrollKey(SocialTab tab, String url) {
        return (tab == null ? "" : tab.key) + "\n" + (url == null ? "" : url);
    }

    /**
     * URL estável para a chave de rolagem: sem fragmento e sem
     * parâmetros voláteis de campanha/clique/sessão, com a query
     * ordenada. Parâmetros significativos (página, busca, id) ficam:
     * são páginas diferentes e merecem rolagem própria. Sem isso,
     * cada link com utm/fbclid novo criava uma entrada eterna.
     */
    static String normalizeScrollUrl(String url) {
        if (url == null) return "";
        String u = url.trim();
        int hash = u.indexOf('#');
        if (hash >= 0) u = u.substring(0, hash);
        int q = u.indexOf('?');
        if (q < 0) return u;
        String base = u.substring(0, q);
        String query = u.substring(q + 1);
        if (query.isEmpty()) return base;
        java.util.List<String> kept = new java.util.ArrayList<>();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            String name = pair;
            int eq = pair.indexOf('=');
            if (eq >= 0) name = pair.substring(0, eq);
            String n = name.toLowerCase(Locale.ROOT);
            if (n.startsWith("utm_") || n.equals("fbclid")
                    || n.equals("gclid") || n.equals("dclid")
                    || n.equals("msclkid") || n.equals("mc_cid")
                    || n.equals("mc_eid") || n.equals("igshid")
                    || n.equals("yclid") || n.equals("twclid")
                    || n.equals("_ga") || n.equals("_gl")
                    || n.equals("ref_src") || n.equals("ref_url")
                    || n.equals("spm") || n.equals("srsltid")) {
                continue;
            }
            kept.add(pair);
        }
        if (kept.isEmpty()) return base;
        java.util.Collections.sort(kept);
        return base + "?" + String.join("&", kept);
    }
    public static String intentFallbackUrl(String str) {
        try {
            String queryParameter = Uri.parse(str).getQueryParameter("browser_fallback_url");
            if (queryParameter != null) {
                if (!queryParameter.isEmpty()) {
                    return queryParameter;
                }
            }
        } catch (Exception unused) {
        }
        try {
            String stringExtra = Intent.parseUri(str, 1).getStringExtra("browser_fallback_url");
            if (stringExtra == null) {
                return null;
            }
            if (stringExtra.isEmpty()) {
                return null;
            }
            return stringExtra;
        } catch (Exception unused2) {
            return null;
        }
    }

    /** Só recarrega a página principal após popup de login/autenticação.
     *  Janela do mesmo site (abrir imagem) NÃO recarrega: era isso que
     *  fazia a rolagem voltar ao topo e a lista infinita recomeçar. */
    static boolean shouldReloadAfterPopup(String popupUrl) {
        String domain = UrlUtil.domainOf(popupUrl == null ? "" : popupUrl)
                .toLowerCase(java.util.Locale.ROOT);
        if (domain.isEmpty()) return false;
        return domain.contains("accounts.google.")
                || domain.contains("facebook.")
                || domain.contains("appleid.apple.")
                || domain.contains("login.")
                || domain.contains("auth.")
                || domain.contains("oauth");
    }
}
