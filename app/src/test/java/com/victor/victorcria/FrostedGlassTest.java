package com.victor.victorcria;

/** Vidro fosco: tinta nasce da cor média do fundo, alfa some
 *  até transparente total e extremos não quebram a legibilidade. */
public final class FrostedGlassTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int avg = FrostedGlass.averageColor(
                new int[]{0xFFFF0000, 0xFF0000FF, 0x0000FF00},
                0xFF000000);
        ok(((avg >> 16) & 0xFF) == 127 && (avg & 0xFF) == 127,
                "media ignora transparente");
        ok(FrostedGlass.averageColor(null, 0xFF112233) == 0xFF112233,
                "sem pixels usa fallback");
        ok(FrostedGlass.averageColor(new int[]{0x00112233},
                0xFF445566) == 0xFF445566,
                "so transparente usa fallback");

        int darkTheme = 0xFF101014;
        int warmPhoto = 0xFFB06030;
        int tint = FrostedGlass.tintFor(warmPhoto, darkTheme);
        ok(((tint >> 16) & 0xFF) > ((tint >> 8) & 0xFF)
                && ((tint >> 8) & 0xFF) > (tint & 0xFF),
                "tinta mantem o calor da foto de fundo");
        ok(FrostedGlass.luminance(tint)
                < FrostedGlass.luminance(warmPhoto),
                "tinta puxada para a base escura do tema");
        int lightTint = FrostedGlass.tintFor(0xFFF2E8D8, 0xFFF7F7F7);
        ok(FrostedGlass.luminance(lightTint) > 0.8f,
                "tema claro continua claro sobre foto clara");
        int extreme = FrostedGlass.tintFor(0xFFFFFFFF, darkTheme);
        ok(FrostedGlass.luminance(extreme) < 0.55f,
                "foto branca nao apaga texto de tema escuro");

        float fadeStart = 60f / 82f;
        ok(FrostedGlass.headerAlpha(0f, fadeStart, 132) == 132,
                "alfa cheio no topo");
        ok(FrostedGlass.headerAlpha(fadeStart, fadeStart, 132) == 132,
                "alfa cheio ate a zona do titulo");
        int mid = FrostedGlass.headerAlpha(0.86f, fadeStart, 132);
        ok(mid > 0 && mid < 132, "alfa parcial no esmaecimento");
        ok(FrostedGlass.headerAlpha(1f, fadeStart, 132) == 0,
                "transparente total na borda");
        ok(FrostedGlass.withAlpha(0xFF112233, 300) >>> 24 == 255,
                "alfa limitado a 255");
        ok(FrostedGlass.MENU_CARD_ALPHA < 255
                && FrostedGlass.SPLASH_VEIL_ALPHA < 255
                && FrostedGlass.HEADER_VEIL_ALPHA < 255
                && FrostedGlass.NAV_VEIL_ALPHA < 255,
                "transparencia real em cabecalho, menu, abertura e rodape");
        float navFade = 28f / 88f;
        ok(FrostedGlass.navAlpha(0f, navFade, 140) == 0,
                "rodape transparente total na borda de cima");
        int navMid = FrostedGlass.navAlpha(navFade / 2f, navFade, 140);
        ok(navMid > 0 && navMid < 140,
                "rodape alfa parcial no esmaecimento");
        ok(FrostedGlass.navAlpha(navFade, navFade, 140) == 140
                && FrostedGlass.navAlpha(1f, navFade, 140) == 140,
                "rodape alfa cheio da barra ate embaixo");
        System.out.println("FrostedGlassTest: " + checks
                + " checagens ok");
    }
}
