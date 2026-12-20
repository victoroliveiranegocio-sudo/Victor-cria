package com.victor.victorcria;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lógica pura do favicon dos sites salvos: qual domínio manda no
 * cache, quais URLs candidatas tentar (apple-touch-icon, icon,
 * favicon.ico) e se o conteúdo baixado é mesmo uma imagem de ícone.
 * Sem filtro de conteúdo: o ícone real do site é usado como ele é,
 * para qualquer site salvo; só cai para a letra quando não há ícone
 * válido. Só https é buscado (site http tenta o mesmo host em https).
 */
final class SiteFavicon {
    private SiteFavicon() { }

    static final int MAX_ICON_BYTES = 512 * 1024;
    static final int MAX_HTML_BYTES = 512 * 1024;

    private static final Pattern LINK_TAG = Pattern.compile(
            "<link\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ATTR = Pattern.compile(
            "([a-zA-Z-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");

    /** Host que identifica o site no cache: minúsculo, sem www.,
     *  sem porta/userinfo. "" se a URL não tem host válido. */
    static String hostKey(String url) {
        if (url == null) return "";
        try {
            URI uri = new URI(url.trim());
            String host = uri.getHost();
            if (host == null || host.isEmpty()) return "";
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("www.")) host = host.substring(4);
            if (!host.contains(".") || host.length() > 253) return "";
            for (int i = 0; i < host.length(); i++) {
                char c = host.charAt(i);
                boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                        || c == '.' || c == '-';
                if (!ok) return "";
            }
            if (host.startsWith(".") || host.endsWith(".")
                    || host.contains("..")) return "";
            return host;
        } catch (Exception e) {
            return "";
        }
    }

    /** Nome do arquivo de cache/backup: <host>.png (sempre PNG já
     *  normalizado, qualquer que seja o formato de origem). */
    static String cacheFileName(String hostKey) {
        if (hostKey == null || hostKey.isEmpty()) return "";
        return hostKey + ".png";
    }

    static boolean isHttpsUrl(String url) {
        return url != null
                && url.toLowerCase(Locale.ROOT).startsWith("https://")
                && !hostKey(url).isEmpty();
    }

    /** Página inicial https do host, para farejar os <link rel=icon>. */
    static String homeUrl(String url) {
        String host = hostKey(url);
        return host.isEmpty() ? "" : "https://" + host + "/";
    }

    /** Candidatos padrão quando a página não declara ícone. */
    static List<String> defaultCandidates(String url) {
        List<String> out = new ArrayList<>();
        String host = hostKey(url);
        if (host.isEmpty()) return out;
        out.add("https://" + host + "/apple-touch-icon.png");
        out.add("https://" + host + "/favicon.ico");
        out.add("https://" + host + "/favicon.png");
        return out;
    }

    /**
     * Extrai os ícones declarados no HTML, do melhor para o pior:
     * apple-touch-icon maior primeiro, depois icon/shortcut icon por
     * tamanho declarado (sem tamanho = 32), mask-icon por último.
     * Só https (href http do mesmo host sobe para https; http de
     * outro host é descartado). SVG entra na lista: o rasterizador
     * seguro decide se aceita.
     */
    static List<String> parseIconLinks(String html, String pageUrl) {
        List<String[]> scored = new ArrayList<>(); // {score, url}
        if (html == null || pageUrl == null) return new ArrayList<>();
        String pageHost = hostKey(pageUrl);
        Matcher tags = LINK_TAG.matcher(html);
        while (tags.find()) {
            String tag = tags.group();
            String rel = "", href = "", sizes = "", type = "";
            Matcher attrs = ATTR.matcher(tag);
            while (attrs.find()) {
                String name = attrs.group(1).toLowerCase(Locale.ROOT);
                String value = attrs.group(2) != null ? attrs.group(2)
                        : attrs.group(3) != null ? attrs.group(3)
                        : attrs.group(4);
                if (value == null) value = "";
                if (name.equals("rel")) rel = value.toLowerCase(Locale.ROOT);
                else if (name.equals("href")) href = value.trim();
                else if (name.equals("sizes")) sizes = value;
                else if (name.equals("type")) {
                    type = value.toLowerCase(Locale.ROOT);
                }
            }
            if (href.isEmpty() || !rel.contains("icon")) continue;
            int rank;
            if (rel.contains("apple-touch-icon")) rank = 300;
            else if (rel.contains("mask-icon")) rank = 50;
            else rank = 200; // icon / shortcut icon
            int size = declaredSize(sizes);
            if (size <= 0) size = rank == 300 ? 180 : 32;
            // ícone minúsculo (16) perde para um maior do mesmo tipo;
            // gigante de manifesto (>512) também não é o alvo
            int score = rank + Math.min(size, 256);
            if (type.contains("svg")) score -= 5; // rasterizador pode recusar
            String abs = resolveHttps(href, pageUrl, pageHost);
            if (!abs.isEmpty()) {
                scored.add(new String[]{String.valueOf(score), abs});
            }
        }
        scored.sort(Comparator.comparingInt(
                (String[] a) -> Integer.parseInt(a[0])).reversed());
        List<String> out = new ArrayList<>();
        for (String[] s : scored) {
            if (!out.contains(s[1])) out.add(s[1]);
            if (out.size() >= 6) break;
        }
        return out;
    }

    private static int declaredSize(String sizes) {
        if (sizes == null) return 0;
        Matcher m = Pattern.compile("(\\d+)x(\\d+)").matcher(sizes);
        int best = 0;
        while (m.find()) {
            try {
                best = Math.max(best, Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) { }
        }
        return best;
    }

    /** Resolve href relativo e garante https; "" se não der. */
    static String resolveHttps(String href, String pageUrl, String pageHost) {
        if (href == null) return "";
        String h = href.trim();
        if (h.isEmpty() || h.startsWith("data:")
                || h.toLowerCase(Locale.ROOT).startsWith("javascript:")) {
            return "";
        }
        try {
            URI resolved = new URI(pageUrl).resolve(h);
            String scheme = resolved.getScheme();
            if (scheme == null) return "";
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (scheme.equals("http")) {
                // só sobe para https se for o próprio host da página
                if (!hostKey(resolved.toString()).equals(pageHost)) return "";
                resolved = new URI("https", resolved.getAuthority(),
                        resolved.getPath(), resolved.getQuery(), null);
            } else if (!scheme.equals("https")) {
                return "";
            }
            String out = resolved.toString();
            return isHttpsUrl(out) ? out : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** Fareja o formato real pelos magic bytes, sem confiar no
     *  Content-Type nem na extensão: png/jpeg/webp/gif/ico/svg. */
    static String sniffFormat(byte[] data) {
        if (data == null || data.length < 4) return "";
        if (data.length >= 8
                && (data[0] & 0xFF) == 0x89 && data[1] == 'P'
                && data[2] == 'N' && data[3] == 'G') return "png";
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF) return "jpeg";
        if (data.length >= 12 && data[0] == 'R' && data[1] == 'I'
                && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E'
                && data[10] == 'B' && data[11] == 'P') return "webp";
        if (data[0] == 'G' && data[1] == 'I' && data[2] == 'F'
                && data[3] == '8') return "gif";
        if (data[0] == 0 && data[1] == 0 && data[2] == 1 && data[3] == 0) {
            return "ico";
        }
        // SVG é texto: procura <svg no começo (com BOM/espaços/xml)
        int limit = Math.min(data.length, 1024);
        String head = new String(data, 0, limit,
                java.nio.charset.StandardCharsets.UTF_8)
                .toLowerCase(Locale.ROOT);
        if (head.contains("<svg")) return "svg";
        return "";
    }

    /**
     * Melhor entrada de um .ico: maior imagem embutida. Devolve
     * {offset, tamanho, largura} ou null. A entrada pode ser PNG
     * embutido ou BMP/DIB — quem decodifica decide pelo magic.
     */
    static int[] bestIcoEntry(byte[] data) {
        if (data == null || data.length < 6) return null;
        if (data[0] != 0 || data[1] != 0 || data[2] != 1 || data[3] != 0) {
            return null;
        }
        int count = u16(data, 4);
        if (count <= 0 || count > 64) return null;
        int[] best = null;
        for (int i = 0; i < count; i++) {
            int at = 6 + i * 16;
            if (at + 16 > data.length) break;
            int w = data[at] & 0xFF;
            if (w == 0) w = 256;
            int size = (int) u32(data, at + 8);
            int offset = (int) u32(data, at + 12);
            if (size <= 0 || offset < 0 || offset + size > data.length) {
                continue;
            }
            if (best == null || w > best[2]) {
                best = new int[]{offset, size, w};
            }
        }
        return best;
    }

    static int u16(byte[] d, int at) {
        return (d[at] & 0xFF) | ((d[at + 1] & 0xFF) << 8);
    }

    static long u32(byte[] d, int at) {
        return (d[at] & 0xFFL) | ((d[at + 1] & 0xFFL) << 8)
                | ((d[at + 2] & 0xFFL) << 16) | ((d[at + 3] & 0xFFL) << 24);
    }


    /** URL exata (caminho/query preservados) forçada para https:
     *  é ela que resolve o redirect de encurtador (pin.it/xyz ->
     *  pinterest.com/...), não a raiz do encurtador. "" se inválida. */
    static String httpsExactUrl(String url) {
        if (url == null) return "";
        try {
            URI uri = new URI(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null) return "";
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!scheme.equals("https") && !scheme.equals("http")) return "";
            if (hostKey(url).isEmpty() || uri.getHost() == null) return "";
            String path = uri.getRawPath();
            if (path == null || path.isEmpty()) path = "/";
            StringBuilder out = new StringBuilder("https://")
                    .append(uri.getHost().toLowerCase(Locale.ROOT));
            if (uri.getPort() > 0 && uri.getPort() != 443
                    && uri.getPort() != 80) {
                out.append(':').append(uri.getPort());
            }
            out.append(path);
            if (uri.getRawQuery() != null) {
                out.append('?').append(uri.getRawQuery());
            }
            String result = out.toString();
            return isHttpsUrl(result) ? result : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** Encurtadores conhecidos: o ícone do site salvo é o do destino,
     *  não o do encurtador. A resolução por redirect vale para
     *  qualquer host; esta lista só libera também o favicon entregue
     *  pela WebView já no domínio final. */
    static boolean isShortenerHost(String hostKey) {
        if (hostKey == null) return false;
        switch (hostKey) {
            case "pin.it": case "bit.ly": case "t.co": case "goo.gl":
            case "tinyurl.com": case "rb.gy": case "cutt.ly":
            case "is.gd": case "v.gd": case "s.id": case "ow.ly":
            case "buff.ly": case "lnkd.in": case "fb.me":
            case "shorturl.at": case "rebrand.ly": case "youtu.be":
                return true;
            default:
                return false;
        }
    }

    /**
     * O destino de um redirect pode mandar no favicon do site salvo?
     * Sim para encurtador -> site real; não para tela de login/auth
     * (site que redireciona p/ accounts./login. não vira esse ícone).
     */
    static boolean acceptResolvedSite(String savedUrl, String finalUrl) {
        String savedHost = hostKey(savedUrl);
        String finalHost = hostKey(finalUrl);
        if (savedHost.isEmpty() || finalHost.isEmpty()
                || !isHttpsUrl(finalUrl)) {
            return false;
        }
        if (savedHost.equals(finalHost)) return true;
        if (finalHost.startsWith("accounts.") || finalHost.startsWith("login.")
                || finalHost.startsWith("auth.")
                || finalHost.startsWith("signin.")) {
            return false;
        }
        try {
            String path = new URI(finalUrl).getPath();
            if (path != null) {
                String low = path.toLowerCase(Locale.ROOT);
                if (low.contains("/login") || low.contains("/signin")
                        || low.contains("/sign-in") || low.contains("/auth/")
                        || low.contains("/oauth")) {
                    return false;
                }
            }
        } catch (Exception ignored) { }
        return true;
    }

    /** Favicon entregue pela WebView pode ser guardado sob a
     *  identidade do site salvo? Mesmo host sempre; host final de
     *  encurtador também; navegar p/ outro domínio, nunca. */
    static boolean receivedIconAccepted(String savedUrl, String pageUrl) {
        String savedHost = hostKey(savedUrl);
        String pageHost = hostKey(pageUrl);
        if (savedHost.isEmpty() || pageHost.isEmpty()) return false;
        if (savedHost.equals(pageHost)) return true;
        return isShortenerHost(savedHost)
                && acceptResolvedSite(savedUrl, pageUrl);
    }

    /** <link rel="canonical"> da página: outro caminho p/ descobrir
     *  o site real atrás de um encurtador/espelho. "" se não houver. */
    static String parseCanonical(String html, String pageUrl) {
        if (html == null || pageUrl == null) return "";
        Matcher tags = LINK_TAG.matcher(html);
        while (tags.find()) {
            String rel = "", href = "";
            Matcher attrs = ATTR.matcher(tags.group());
            while (attrs.find()) {
                String name = attrs.group(1).toLowerCase(Locale.ROOT);
                String value = attrs.group(2) != null ? attrs.group(2)
                        : attrs.group(3) != null ? attrs.group(3)
                        : attrs.group(4);
                if (value == null) value = "";
                if (name.equals("rel")) rel = value.toLowerCase(Locale.ROOT);
                else if (name.equals("href")) href = value.trim();
            }
            if (rel.contains("canonical") && !href.isEmpty()) {
                return resolveHttps(href, pageUrl, hostKey(pageUrl));
            }
        }
        return "";
    }

    /**
     * Exibição circular preenchendo o círculo: ícone opaco de fundo
     * cheio (quadrado colorido) cobre o círculo inteiro (cantos do
     * fundo são recortados, desenho central intacto); glifo com
     * transparência é escalado pelo raio máximo do desenho, tocando
     * o círculo sem cortar nada e sem sobrar margem.
     */
    static boolean circleCover(int w, int h, double opaqueRatio) {
        if (w <= 0 || h <= 0) return false;
        double aspect = (double) w / h;
        return aspect >= 0.8 && aspect <= 1.25 && opaqueRatio >= 0.92;
    }

    static double circleScale(int px, int w, int h, double opaqueRatio,
                              double maxRadius) {
        if (px <= 0 || w <= 0 || h <= 0) return 0;
        if (circleCover(w, h, opaqueRatio)) {
            return Math.max((double) px / w, (double) px / h);
        }
        if (maxRadius > 0) return (px / 2.0) / maxRadius;
        return Math.min((double) px / w, (double) px / h);
    }

    /** Dimensão aceitável de favicon decodificado. */
    static boolean dimensionOk(int w, int h) {
        return w >= 8 && h >= 8 && w <= 1024 && h <= 1024;
    }
}
