package com.victor.victorcria;

/** Lógica pura do Mesclar completo: a roda de cores inteira como
 *  fonte selecionável e as mesmas possibilidades de mistura do
 *  simulador da paleta (pigmento, sobreposição em camadas com
 *  intensidade e ajustes de prévia). Sem Android: testável na JVM. */
public final class MixColors {
    private MixColors() { }

    /** Matizes da roda completa: um a cada 5 graus. */
    public static final int WHEEL_HUES = 72;
    /** Tons por matiz, do pastel claro ao saturado escuro. */
    public static final int WHEEL_ROWS = 12;
    /** Colunas da roda: 72 matizes + 1 de neutros (branco→preto). */
    public static final int WHEEL_COLUMNS = WHEEL_HUES + 1;
    public static final int WHEEL_COUNT = WHEEL_COLUMNS * WHEEL_ROWS;

    /** Todas as cores da roda em ordem de coluna (a grade numerada
     *  lê coluna a coluna): cada coluna é um matiz com os tons
     *  descendo, e a última coluna é a escala de neutros. */
    public static int[] wheelColors() {
        int[] out = new int[WHEEL_COUNT];
        for (int col = 0; col < WHEEL_HUES; col++) {
            float hue = col * (360f / WHEEL_HUES);
            for (int row = 0; row < WHEEL_ROWS; row++) {
                float t = WHEEL_ROWS == 1 ? 0f : row / (float) (WHEEL_ROWS - 1);
                float val = 0.98f - 0.73f * t;   // claro -> escuro
                float sat = 0.12f + 0.88f * t;   // pastel -> saturado
                out[col * WHEEL_ROWS + row] = hsvToRgb(hue, sat, val);
            }
        }
        for (int row = 0; row < WHEEL_ROWS; row++) {
            float t = WHEEL_ROWS == 1 ? 0f : row / (float) (WHEEL_ROWS - 1);
            out[WHEEL_HUES * WHEEL_ROWS + row] = hsvToRgb(0f, 0f, 1f - t);
        }
        return out;
    }

    /** Linhas da grade para uma fonte com {@code count} cores:
     *  fontes grandes descem 20 por coluna (como a tabela da
     *  paleta); fontes pequenas não viram uma tirinha só. */
    public static int rowsForCount(int count) {
        if (count <= 0) return 1;
        if (count > 240) return 20;
        if (count > 72) return 12;
        if (count > 24) return 8;
        return Math.max(1, Math.min(6, count));
    }

    public static int columnsForCount(int count) {
        if (count <= 0) return 1;
        int rows = rowsForCount(count);
        return Math.max(1, (count + rows - 1) / rows);
    }

    /** Soma de pigmento das camadas, pesada pela intensidade. */
    public static int pigmentColor(int[] colors, float[] weights) {
        if (colors == null || colors.length == 0) return 0xFF000000;
        return parseHex(BrandColors.mix(colors, weights));
    }

    /** Sobreposição na ordem das camadas sobre o papel branco:
     *  a 1ª fica embaixo e cada camada seguinte tinge por cima
     *  conforme a intensidade (mesma conta do simulador). */
    public static int overlayColor(int[] colors, float[] weights) {
        int current = 0xFFFFFFFF;
        if (colors == null) return current;
        for (int i = 0; i < colors.length; i++) {
            float intensity = weights != null && i < weights.length ? weights[i] : 1f;
            if (!(intensity > 0f)) continue;
            float alpha = Math.max(0.08f, Math.min(0.92f, 0.18f + 0.62f * intensity));
            current = parseHex(BrandColors.mix(
                    new int[]{current, colors[i]}, new float[]{1f - alpha, alpha}));
        }
        return current;
    }

    /** Ajustes de prévia do simulador: saturação e brilho em HSV,
     *  contraste em RGB ao redor do cinza médio. */
    public static int adjust(int color, int contrast, int brightness, int saturation) {
        float[] hsv = rgbToHsv(color);
        hsv[1] = clamp01(hsv[1] * (1f + saturation / 100f));
        hsv[2] = clamp01(hsv[2] * (1f + brightness / 100f));
        int adjusted = hsvToRgb(hsv[0], hsv[1], hsv[2]);
        float factor = (100f + contrast) / 100f;
        int r = clamp255(Math.round((((adjusted >> 16) & 0xFF) - 128) * factor + 128));
        int g = clamp255(Math.round((((adjusted >> 8) & 0xFF) - 128) * factor + 128));
        int b = clamp255(Math.round(((adjusted & 0xFF) - 128) * factor + 128));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Pesos das quatro possibilidades sobre as intensidades das
     *  camadas: 0 = todas em partes iguais, 1 = primeira dobrada,
     *  2 = última dobrada, 3 = primeira triplicada (a quarta
     *  possibilidade com 3+ cores, primeira + última, usa só os
     *  extremos e é montada por quem chama). */
    public static float[] possibilityWeights(float[] weights, int possibility) {
        int n = weights == null ? 0 : weights.length;
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            float w = weights[i] > 0f ? weights[i] : 1f;
            if (possibility == 1 && i == 0) w *= 2f;
            if (possibility == 2 && i == n - 1) w *= 2f;
            if (possibility == 3 && i == 0) w *= 3f;
            out[i] = w;
        }
        return out;
    }

    public static int hsvToRgb(float hue, float sat, float val) {
        float h = ((hue % 360f) + 360f) % 360f;
        float s = clamp01(sat);
        float v = clamp01(val);
        float c = v * s;
        float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
        float m = v - c;
        float r, g, b;
        if (h < 60f)      { r = c; g = x; b = 0f; }
        else if (h < 120f) { r = x; g = c; b = 0f; }
        else if (h < 180f) { r = 0f; g = c; b = x; }
        else if (h < 240f) { r = 0f; g = x; b = c; }
        else if (h < 300f) { r = x; g = 0f; b = c; }
        else               { r = c; g = 0f; b = x; }
        return 0xFF000000
                | (clamp255(Math.round((r + m) * 255f)) << 16)
                | (clamp255(Math.round((g + m) * 255f)) << 8)
                | clamp255(Math.round((b + m) * 255f));
    }

    public static float[] rgbToHsv(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue;
        if (delta == 0f) hue = 0f;
        else if (max == r) hue = 60f * (((g - b) / delta) % 6f);
        else if (max == g) hue = 60f * ((b - r) / delta + 2f);
        else hue = 60f * ((r - g) / delta + 4f);
        if (hue < 0f) hue += 360f;
        float sat = max == 0f ? 0f : delta / max;
        return new float[]{hue, sat, max};
    }

    static int parseHex(String hex) {
        if (hex == null) return 0xFF000000;
        String s = hex.startsWith("#") ? hex.substring(1) : hex;
        try {
            return 0xFF000000 | (Integer.parseInt(s, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return 0xFF000000;
        }
    }

    private static float clamp01(float v) {
        if (!(v >= 0f)) return 0f;
        return Math.min(1f, v);
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
