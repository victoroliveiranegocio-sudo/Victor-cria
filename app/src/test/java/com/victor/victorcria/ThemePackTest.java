package com.victor.victorcria;

/** Validação de fonte instalável ("+ fontes"); presets de tema removidos na 3.48.0. */
public final class ThemePackTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        check(ThemePack.isFontMagic(new byte[]{0, 1, 0, 0}), "magic TTF");
        check(ThemePack.isFontMagic("OTTO".getBytes()), "magic OTF");
        check(ThemePack.isFontMagic("ttcf".getBytes()), "magic TTC");
        check(!ThemePack.isFontMagic("PK\u0003\u0004".getBytes()),
                "ZIP não é fonte");
        check(!ThemePack.isFontMagic(new byte[]{1, 2}), "curto não é fonte");
        check(!ThemePack.isFontMagic(null), "null não é fonte");

        check(ThemePack.isFontExtension("ttf"), "extensão ttf");
        check(ThemePack.isFontExtension("otf"), "extensão otf");
        check(!ThemePack.isFontExtension("exe"), "exe recusado");
        check(!ThemePack.isFontExtension("json"), "json de tema não instala");

        check("Minha Fonte".equals(
                ThemePack.nameFromFileName("Minha-Fonte_700.ttf")),
                "nome do arquivo limpo");
        check("Inter".equals(ThemePack.nameFromFileName(
                "/Download/Inter-Regular.otf")), "nome sem caminho/peso");
        check(ThemePack.cleanName("a/b\\c", 40).equals("a b c"),
                "nome sem caminho");
        check(ThemePack.cleanName("   ", 40) == null, "nome branco recusado");

        String id = ThemePack.makeId("Minha Fonte!", "abcdef0123456789");
        check("minha-fonte-abcdef01".equals(id), "id estável");
        check(ThemePack.isSafeId(id), "id seguro");
        check(!ThemePack.isSafeId("../etc"), "id travessia recusado");
        check(!ThemePack.isSafeId(""), "id vazio recusado");
        check(!ThemePack.isSafeId(null), "id null recusado");

        // download do Google Fonts: endpoint sem .zip no caminho
        check(ThemePack.looksLikeThemeDownload(
                "https://fonts.google.com/download?family=Cherry+Cream+Soda",
                null, "application/zip"),
                "google fonts /download sem extensão (mime zip)");
        check(ThemePack.looksLikeThemeDownload(
                "https://fonts.google.com/download?family=Cherry+Cream+Soda",
                "attachment", "application/octet-stream"),
                "google fonts /download sem filename (octet-stream)");
        check(ThemePack.looksLikeThemeDownload(
                "https://fonts.googleapis.com/download?family=Lato",
                null, null), "googleapis /download sem mime");
        check(ThemePack.looksLikeThemeDownload(
                "https://fonts.gstatic.com/s/lato/v24/abc.ttf",
                null, "font/ttf"), "gstatic fonte direta");
        check(!ThemePack.looksLikeThemeDownload(
                "https://fonts.google.com.evil.com/download?family=Lato",
                null, "application/octet-stream"),
                "host parecido não passa");
        check(ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/pacote.zip", null, null),
                "zip de outro site cai no fluxo validado");
        check(ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/baixar?id=1", null, "application/zip"),
                "mime zip sem extensão cai no fluxo validado");
        check(ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/Fonte.ttf", null, null),
                "ttf direto");
        check(ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/meu.vctema", null, null),
                "vctema direto");
        check(!ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/programa.exe", null,
                "application/octet-stream"), "exe continua ignorado");
        check(!ThemePack.looksLikeThemeDownload(
                "https://exemplo.com/foto.png", null, "image/png"),
                "imagem não é fonte/tema");
        check(!ThemePack.looksLikeThemeDownload(null, null, null),
                "null não é download de fonte");
        check(ThemePack.isZipMagic(new byte[]{'P', 'K', 3, 4}),
                "magic ZIP");
        check(!ThemePack.isZipMagic(new byte[]{0, 1, 0, 0}),
                "TTF não é ZIP");
        check(ThemePack.isGoogleFontsHost("fonts.google.com"),
                "host google fonts");
        check(!ThemePack.isGoogleFontsHost("fonts.google.com.evil.com"),
                "host google fonts exato");

        System.out.println("ThemePackTest ok (" + checks + " checagens)");
    }
}
