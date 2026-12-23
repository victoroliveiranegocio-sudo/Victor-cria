package com.victor.victorcria;

/** Complementacao de cor quadrupla (tetradica retangular) da
 *  INTERFACE, pela teoria das cores: do matiz base do acento
 *  nascem dois pares complementares — base, base+60,
 *  base+180 (complementar) e base+240. O acento continua
 *  dominante; as outras tres entram em doses pequenas
 *  (superficies tingidas, ondas/picos do hero), nunca em
 *  texto corrido, para a legibilidade nao cair. Midia do
 *  usuario nunca passa por aqui. Logica pura, testavel. */
public final class TetradicColor {
    private TetradicColor() { }

    /** Deslocamentos de matiz do retangulo tetradico. */
    public static final float[] HUE_OFFSETS = {0f, 60f, 180f, 240f};

    /** Matiz HSL 0..360; -1 para cor sem matiz (cinza/branco/
     *  preto puros, onde girar nao muda nada). */
    public static float hue(int color) {
        float[] hsl = hsl(color);
        return hsl == null ? -1f : hsl[0];
    }

    private static float[] hsl(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        if (max == min) return null;
        float lig = (max + min) / 2f;
        float d = max - min;
        float sat = lig > 0.5f ? d / (2f - max - min)
                : d / (max + min);
        if (sat < 0.04f) return null;
        float hue;
        if (max == r) hue = ((g - b) / d + (g < b ? 6f : 0f)) * 60f;
        else if (max == g) hue = ((b - r) / d + 2f) * 60f;
        else hue = ((r - g) / d + 4f) * 60f;
        return new float[]{hue, sat, lig};
    }

    /** Gira o matiz mantendo saturacao, luminosidade e alfa.
     *  Cor sem matiz volta como esta. */
    public static int rotateHue(int color, float degrees) {
        float[] hsl = hsl(color);
        if (hsl == null) return color;
        float hue = ((hsl[0] + degrees) % 360f + 360f) % 360f;
        float sat = hsl[1];
        float lig = hsl[2];
        float c = (1f - Math.abs(2f * lig - 1f)) * sat;
        float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
        float m = lig - c / 2f;
        float r, g, b;
        if (hue < 60f)       { r = c; g = x; b = 0f; }
        else if (hue < 120f) { r = x; g = c; b = 0f; }
        else if (hue < 180f) { r = 0f; g = c; b = x; }
        else if (hue < 240f) { r = 0f; g = x; b = c; }
        else if (hue < 300f) { r = x; g = 0f; b = c; }
        else                 { r = c; g = 0f; b = x; }
        int a = (color >>> 24) & 0xFF;
        return (a << 24)
                | (Math.round((r + m) * 255f) << 16)
                | (Math.round((g + m) * 255f) << 8)
                | Math.round((b + m) * 255f);
    }

    /** As quatro cores tetradicas do acento:
     *  {base, +60, complementar +180, +240}. */
    public static int[] tetrad(int accent) {
        int[] out = new int[HUE_OFFSETS.length];
        for (int i = 0; i < HUE_OFFSETS.length; i++) {
            out[i] = rotateHue(accent, HUE_OFFSETS[i]);
        }
        return out;
    }
}
