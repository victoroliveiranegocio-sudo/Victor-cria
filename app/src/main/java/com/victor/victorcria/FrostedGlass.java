package com.victor.victorcria;

/** Vidro fosco de verdade: cor derivada da imagem de fundo e
 *  transparencia real desfocada. Logica pura (sem Android) para
 *  cabecalho, tela inicial e menu inicial usarem a mesma regra:
 *  a tinta nasce da cor media do fundo atras, puxada para a cor
 *  do tema o bastante para o texto continuar legivel, e o alfa
 *  some em curva suave ate transparente total na borda. */
public final class FrostedGlass {
    private FrostedGlass() { }

    /** Alfa do veu tingido no topo do cabecalho (sobre o desfoque). */
    static final int HEADER_VEIL_ALPHA = 132;
    /** Alfa do cartao do menu inicial sobre o desfoque. */
    static final int MENU_CARD_ALPHA = 208;
    /** Alfa do veu da tela inicial sobre o fundo desfocado. */
    static final int SPLASH_VEIL_ALPHA = 104;
    /** Alfa do veu tingido embaixo da barra do rodape. */
    static final int NAV_VEIL_ALPHA = 140;

    /** Cor media de pixels ARGB (ignora transparentes). */
    public static int averageColor(int[] pixels, int fallback) {
        if (pixels == null || pixels.length == 0) return fallback;
        long r = 0, g = 0, b = 0, n = 0;
        for (int p : pixels) {
            int a = (p >>> 24) & 0xFF;
            if (a < 16) continue;
            r += ((p >> 16) & 0xFF) * a;
            g += ((p >> 8) & 0xFF) * a;
            b += (p & 0xFF) * a;
            n += a;
        }
        if (n == 0) return fallback;
        return 0xFF000000 | ((int) (r / n) << 16)
                | ((int) (g / n) << 8) | (int) (b / n);
    }

    public static int blend(int a, int b, float t) {
        float u = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 0xFF) * (1f - u)
                + ((b >> 16) & 0xFF) * u);
        int g = Math.round(((a >> 8) & 0xFF) * (1f - u)
                + ((b >> 8) & 0xFF) * u);
        int bl = Math.round((a & 0xFF) * (1f - u) + (b & 0xFF) * u);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static float luminance(int c) {
        return (0.2126f * ((c >> 16) & 0xFF)
                + 0.7152f * ((c >> 8) & 0xFF)
                + 0.0722f * (c & 0xFF)) / 255f;
    }

    /** Tinta do vidro: cor media do fundo puxada para a base do
     *  tema. Fundo claro com tema escuro (ou o contrario) puxa
     *  mais, para o texto nao sumir sobre trecho extremo da foto. */
    public static int tintFor(int backgroundAverage, int themeBase) {
        float diff = Math.abs(luminance(backgroundAverage)
                - luminance(themeBase));
        float pull = 0.42f + 0.38f * diff;
        return blend(backgroundAverage, themeBase, pull);
    }

    /** Alfa em cada ponto do cabecalho: cheio na zona do titulo,
     *  sumindo em smoothstep ate 0 na borda inferior. */
    public static int headerAlpha(float t, float fadeStart, int topAlpha) {
        float x = Math.max(0f, Math.min(1f, t));
        if (x <= fadeStart) return topAlpha;
        float u = (x - fadeStart) / Math.max(0.0001f, 1f - fadeStart);
        float smooth = u * u * (3f - 2f * u);
        return Math.round(topAlpha * (1f - smooth));
    }

    /** Alfa em cada ponto da barra do rodape, espelho do
     *  cabecalho: transparente total na borda de cima, subindo
     *  em smoothstep ate cheio em fadeEnd e cheio ate embaixo. */
    public static int navAlpha(float t, float fadeEnd, int bottomAlpha) {
        float x = Math.max(0f, Math.min(1f, t));
        if (x >= fadeEnd) return bottomAlpha;
        float u = x / Math.max(0.0001f, fadeEnd);
        float smooth = u * u * (3f - 2f * u);
        return Math.round(bottomAlpha * smooth);
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
