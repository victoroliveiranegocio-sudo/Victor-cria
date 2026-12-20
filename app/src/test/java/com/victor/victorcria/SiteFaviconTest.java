package com.victor.victorcria;

import java.util.List;

/** Favicon dos sites salvos: host do cache, candidatos declarados,
 *  https, farejo de formato e entrada do .ico. Sem filtro de
 *  conteúdo: qualquer site salvo usa o ícone real dele. */
public final class SiteFaviconTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        // host do cache: sem www/porta/userinfo, minúsculo
        check("pinterest.com".equals(
                SiteFavicon.hostKey("https://www.pinterest.com/eu/")),
                "host sem www");
        check("pornpics.com".equals(
                SiteFavicon.hostKey("https://www.pornpics.com/")),
                "host do site adulto igual aos demais, sem filtro");
        check("pin.it".equals(SiteFavicon.hostKey("https://pin.it/abc")),
                "host curto");
        check("exemplo.com".equals(SiteFavicon.hostKey(
                "https://user:senha@www.exemplo.com:8443/x")), "host limpo");
        check(SiteFavicon.hostKey("não é url").isEmpty(), "host inválido");
        check(SiteFavicon.hostKey("https://localhost/").isEmpty(),
                "sem domínio não cacheia");
        check("pinterest.com.png".equals(
                SiteFavicon.cacheFileName("pinterest.com")), "nome do cache");

        // https: só busca https; http do mesmo host sobe, outro cai
        check(SiteFavicon.isHttpsUrl("https://www.pinterest.com/"),
                "https aceito");
        check(!SiteFavicon.isHttpsUrl("http://www.pinterest.com/"),
                "http não busca direto");
        check("https://exemplo.com/favicon.png".equals(
                SiteFavicon.resolveHttps("http://exemplo.com/favicon.png",
                        "https://exemplo.com/", "exemplo.com")),
                "http do mesmo host sobe p/ https");
        check(SiteFavicon.resolveHttps("http://outro.com/favicon.png",
                "https://exemplo.com/", "exemplo.com").isEmpty(),
                "http de outro host descartado");
        check(SiteFavicon.resolveHttps("data:image/png;base64,xx",
                "https://exemplo.com/", "exemplo.com").isEmpty(),
                "data: descartado");
        check("https://cdn.exemplo.com/i.png".equals(
                SiteFavicon.resolveHttps("//cdn.exemplo.com/i.png",
                        "https://exemplo.com/", "exemplo.com")),
                "protocol-relative vira https");
        check("https://exemplo.com/icon.png".equals(
                SiteFavicon.resolveHttps("/icon.png",
                        "https://exemplo.com/pagina", "exemplo.com")),
                "relativo resolve na raiz");

        // candidatos declarados: apple-touch maior primeiro
        String html = "<html><head>"
                + "<link rel=\"icon\" sizes=\"16x16\" href=\"/f16.png\">"
                + "<link rel=\"apple-touch-icon\" sizes=\"180x180\""
                + " href=\"/apple.png\">"
                + "<link rel=\"shortcut icon\" href=\"/favicon.ico\">"
                + "<link rel=\"mask-icon\" href=\"/mask.svg\">"
                + "<link rel=\"stylesheet\" href=\"/style.css\">"
                + "</head></html>";
        List<String> cands = SiteFavicon.parseIconLinks(
                html, "https://exemplo.com/");
        check(cands.size() == 4, "só links de ícone: " + cands);
        check(cands.get(0).endsWith("/apple.png"),
                "apple-touch-icon primeiro: " + cands);
        check(cands.get(cands.size() - 1).endsWith("/mask.svg"),
                "mask-icon por último: " + cands);
        check(!cands.toString().contains("style.css"),
                "stylesheet fora");

        // padrões quando a página não declara nada
        List<String> def = SiteFavicon.defaultCandidates(
                "https://www.exemplo.com/perfil");
        check(def.contains("https://exemplo.com/apple-touch-icon.png")
                && def.contains("https://exemplo.com/favicon.ico"),
                "candidatos padrão: " + def);
        check("https://exemplo.com/".equals(
                SiteFavicon.homeUrl("http://www.exemplo.com/x")),
                "home https p/ farejar");

        // farejo de formato pelos magic bytes
        check("png".equals(SiteFavicon.sniffFormat(new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10})), "magic png");
        check("ico".equals(SiteFavicon.sniffFormat(
                new byte[]{0, 0, 1, 0, 1, 0})), "magic ico");
        check("jpeg".equals(SiteFavicon.sniffFormat(new byte[]{
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})), "magic jpeg");
        check("webp".equals(SiteFavicon.sniffFormat(
                "RIFFxxxxWEBP".getBytes(java.nio.charset.StandardCharsets.UTF_8))),
                "magic webp");
        check("svg".equals(SiteFavicon.sniffFormat(
                "<?xml?><svg xmlns='x'></svg>"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8))),
                "magic svg");
        check(SiteFavicon.sniffFormat(
                "<html>erro</html>"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .isEmpty(), "html de erro não é ícone");
        check(SiteFavicon.sniffFormat(null).isEmpty(), "nulo não é ícone");

        // .ico: maior entrada vence, fora dos limites é ignorada
        byte[] ico = new byte[6 + 32 + 8];
        ico[2] = 1; ico[4] = 2; // tipo ícone, 2 entradas
        ico[6] = 16; // entrada 0: 16px
        put32(ico, 6 + 8, 4); put32(ico, 6 + 12, 38);
        ico[22] = 32; // entrada 1: 32px
        put32(ico, 22 + 8, 4); put32(ico, 22 + 12, 42);
        int[] best = SiteFavicon.bestIcoEntry(ico);
        check(best != null && best[2] == 32 && best[0] == 42,
                "maior entrada do ico");
        check(SiteFavicon.bestIcoEntry(new byte[]{0, 0, 2, 0, 1, 0}) == null,
                "cursor não é favicon");
        check(SiteFavicon.bestIcoEntry(null) == null, "ico nulo");

        // dimensão aceitável
        check(SiteFavicon.dimensionOk(180, 180), "180 ok");
        check(!SiteFavicon.dimensionOk(4, 4), "minúsculo fora");
        check(!SiteFavicon.dimensionOk(2048, 2048), "gigante fora");


        // encurtador: favicon é o do site real, cache é do site salvo
        check("https://pin.it/4Va8wmO75".equals(
                SiteFavicon.httpsExactUrl("https://pin.it/4Va8wmO75")),
                "URL exata do encurtador preservada p/ redirect");
        check("https://pin.it/abc?x=1".equals(
                SiteFavicon.httpsExactUrl("http://pin.it/abc?x=1")),
                "URL exata sobe p/ https com query");
        check(SiteFavicon.httpsExactUrl("javascript:alert(1)").isEmpty(),
                "esquema estranho fora");
        check(SiteFavicon.isShortenerHost("pin.it"), "pin.it encurtador");
        check(!SiteFavicon.isShortenerHost("pinterest.com"),
                "pinterest não é encurtador");
        check(SiteFavicon.acceptResolvedSite("https://pin.it/abc",
                "https://www.pinterest.com/pin/123/"),
                "destino real do encurtador aceito");
        check(!SiteFavicon.acceptResolvedSite("https://exemplo.com/",
                "https://accounts.google.com/login"),
                "login não vira ícone do site");
        check(SiteFavicon.acceptResolvedSite("https://exemplo.com/",
                "https://exemplo.com/login"),
                "mesmo host é o próprio site");
        check(SiteFavicon.receivedIconAccepted("https://pin.it/abc",
                "https://www.pinterest.com/pin/123/"),
                "WebView: ícone do destino entra no site salvo");
        check(!SiteFavicon.receivedIconAccepted(
                "https://www.pinterest.com/",
                "https://www.pornpics.com/"),
                "WebView: outro domínio não sobrescreve");
        check(SiteFavicon.receivedIconAccepted(
                "https://www.pornpics.com/", "https://pornpics.com/x"),
                "WebView: mesmo site sem www aceito");
        check("https://www.pinterest.com/pin/1/".equals(
                SiteFavicon.parseCanonical(
                        "<link rel=\"canonical\""
                        + " href=\"https://www.pinterest.com/pin/1/\">",
                        "https://pin.it/abc")),
                "canonical revela site real");

        // círculo cheio: opaco cobre, glifo escala pelo raio
        check(SiteFavicon.circleCover(144, 144, 1.0),
                "quadrado opaco cobre o círculo");
        check(!SiteFavicon.circleCover(144, 144, 0.78),
                "logo redondo transparente não é cobertura");
        check(!SiteFavicon.circleCover(288, 144, 1.0),
                "retângulo largo não cobre cortando desenho");
        check(Math.abs(SiteFavicon.circleScale(100, 144, 144, 1.0, 102)
                - 100.0 / 144) < 0.001, "cobertura escala p/ preencher");
        check(Math.abs(SiteFavicon.circleScale(100, 144, 144, 0.78, 72)
                - 50.0 / 72) < 0.001,
                "glifo toca o círculo sem cortar");

        System.out.println("SiteFaviconTest ok (" + checks + " checagens)");
    }

    private static void put32(byte[] d, int at, int v) {
        d[at] = (byte) v;
        d[at + 1] = (byte) (v >> 8);
        d[at + 2] = (byte) (v >> 16);
        d[at + 3] = (byte) (v >> 24);
    }
}
