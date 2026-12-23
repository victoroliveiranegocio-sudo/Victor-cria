package com.victor.victorcria;

/** Vivacidade da INTERFACE: sobe a saturacao mantendo matiz,
 *  luminosidade e alfa. Cinza/branco/preto puros ficam como
 *  estao. NUNCA aplicar em conteudo de midia do usuario. */
public final class VividColor {
    private VividColor() { }

    public static int vivid(int color, float factor, float floor) {
        int a = (color >>> 24) & 0xFF;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float lig = (max + min) / 2f;
        if (max == min) return color;
        float d = max - min;
        float sat = lig > 0.5f ? d / (2f - max - min) : d / (max + min);
        if (sat < 0.04f) return color;
        float hue;
        if (max == r) hue = ((g - b) / d + (g < b ? 6f : 0f)) * 60f;
        else if (max == g) hue = ((b - r) / d + 2f) * 60f;
        else hue = ((r - g) / d + 4f) * 60f;
        float ns = Math.min(1f, Math.max(sat * factor, sat + floor));
        float c = (1f - Math.abs(2f * lig - 1f)) * ns;
        float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
        float m = lig - c / 2f;
        float nr, ng, nb;
        if (hue < 60f)       { nr = c; ng = x; nb = 0f; }
        else if (hue < 120f) { nr = x; ng = c; nb = 0f; }
        else if (hue < 180f) { nr = 0f; ng = c; nb = x; }
        else if (hue < 240f) { nr = 0f; ng = x; nb = c; }
        else if (hue < 300f) { nr = x; ng = 0f; nb = c; }
        else                 { nr = c; ng = 0f; nb = x; }
        return (a << 24)
                | (Math.round((nr + m) * 255f) << 16)
                | (Math.round((ng + m) * 255f) << 8)
                | Math.round((nb + m) * 255f);
    }

    /** Saturacao HSL 0..1 (para teste/conferencia). */
    public static float saturation(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        if (max == min) return 0f;
        float lig = (max + min) / 2f;
        float d = max - min;
        return lig > 0.5f ? d / (2f - max - min) : d / (max + min);
    }
}
