package com.victor.victorcria;

/** Color grading analogico de 4 pontos dos TEMAS PRONTOS:
 *  as cores do tema mesclam com as cores da tela inicial
 *  (menu inicial/hero: pontos da imagem de fundo ou, sem
 *  imagem, as cores do proprio hero do tema). Dos pontos de
 *  partida nascem quatro pontos analogos (-45, -15, +15,
 *  +45 graus em volta do matiz dominante da tela inicial);
 *  fundo, superficie e acento do tema giram o matiz em
 *  direcao a esses pontos preservando luminosidade — tema
 *  claro continua claro, escuro continua escuro, e a
 *  identidade do tema pronto nao se perde. So interface:
 *  midia do usuario nunca passa por aqui. Logica pura. */
public final class AnalogousGrading {
    private AnalogousGrading() { }

    /** Deslocamentos analogos dos 4 pontos de grading. */
    public static final float[] HUE_OFFSETS = {-45f, -15f, 15f, 45f};

    private static float[] hsl(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float lig = (max + min) / 2f;
        if (max == min) return new float[]{-1f, 0f, lig};
        float d = max - min;
        float sat = lig > 0.5f ? d / (2f - max - min)
                : d / (max + min);
        float hue;
        if (max == r) hue = ((g - b) / d + (g < b ? 6f : 0f)) * 60f;
        else if (max == g) hue = ((b - r) / d + 2f) * 60f;
        else hue = ((r - g) / d + 4f) * 60f;
        return new float[]{hue, sat, lig};
    }

    private static int fromHsl(float hue, float sat, float lig,
                               int alpha) {
        float h = ((hue % 360f) + 360f) % 360f;
        float s = Math.max(0f, Math.min(1f, sat));
        float l = Math.max(0f, Math.min(1f, lig));
        float c = (1f - Math.abs(2f * l - 1f)) * s;
        float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
        float m = l - c / 2f;
        float r, g, b;
        if (h < 60f)       { r = c; g = x; b = 0f; }
        else if (h < 120f) { r = x; g = c; b = 0f; }
        else if (h < 180f) { r = 0f; g = c; b = x; }
        else if (h < 240f) { r = 0f; g = x; b = c; }
        else if (h < 300f) { r = x; g = 0f; b = c; }
        else               { r = c; g = 0f; b = x; }
        return (alpha << 24)
                | (Math.round((r + m) * 255f) << 16)
                | (Math.round((g + m) * 255f) << 8)
                | Math.round((b + m) * 255f);
    }

    private static int blend(int a, int b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int alpha = Math.round(((a >>> 24) & 0xFF) * (1f - k)
                + ((b >>> 24) & 0xFF) * k);
        int r = Math.round(((a >> 16) & 0xFF) * (1f - k)
                + ((b >> 16) & 0xFF) * k);
        int g = Math.round(((a >> 8) & 0xFF) * (1f - k)
                + ((b >> 8) & 0xFF) * k);
        int blue = Math.round((a & 0xFF) * (1f - k)
                + (b & 0xFF) * k);
        return (alpha << 24) | (r << 16) | (g << 8) | blue;
    }

    /** Os 4 pontos analogos a partir das cores da tela
     *  inicial: matiz dominante = cor de partida mais saturada;
     *  cada ponto mistura o analogico com a cor de partida
     *  correspondente, para a imagem de fundo continuar
     *  presente na mescla. */
    public static int[] fourPoints(int[] startColors) {
        int[] seeds = startColors == null || startColors.length == 0
                ? new int[]{0xFF808080} : startColors;
        // matiz dominante = centro do conjunto (media
        // circular ponderada pela saturacao), nao a cor
        // isolada mais saturada: numa imagem azul com um
        // ponto amarelo vivo, quem manda e o azul
        double sumX = 0, sumY = 0;
        float bestSat = -1f;
        for (int seed : seeds) {
            float[] h = hsl(seed);
            if (h[1] > bestSat) bestSat = h[1];
            if (h[0] < 0f || h[1] < 0.04f) continue;
            double rad = Math.toRadians(h[0]);
            sumX += Math.cos(rad) * h[1];
            sumY += Math.sin(rad) * h[1];
        }
        float meanHue = (float) Math.toDegrees(
                Math.atan2(sumY, sumX));
        int dominant = seeds[0];
        float bestDist = Float.MAX_VALUE;
        for (int seed : seeds) {
            float[] h = hsl(seed);
            if (h[0] < 0f || h[1] < 0.04f) continue;
            float dist = Math.abs(
                    ((h[0] - meanHue + 540f) % 360f) - 180f);
            if (dist < bestDist) {
                bestDist = dist;
                dominant = seed;
            }
        }
        float[] dom = hsl(dominant);
        int[] points = new int[HUE_OFFSETS.length];
        for (int i = 0; i < points.length; i++) {
            int seed = seeds[Math.min(i, seeds.length - 1)];
            if (dom[0] < 0f || bestSat < 0.04f) {
                points[i] = seed;
                continue;
            }
            int analogous = fromHsl(dom[0] + HUE_OFFSETS[i],
                    Math.max(0.35f, Math.min(0.85f, dom[1])),
                    Math.max(0.32f, Math.min(0.68f, dom[2])),
                    0xFF);
            points[i] = blend(analogous, seed, 0.42f);
        }
        return points;
    }

    /** Gira uma cor do tema em direcao a um ponto de grading:
     *  matiz anda uma fracao do caminho (arco curto),
     *  saturacao aproxima da do ponto sem estourar e a
     *  luminosidade fica — nada chapado, nada ilegivel. */
    public static int gradeColor(int color, int point,
                                 float strength) {
        return gradeColor(color, point, strength, 0.30f);
    }

    private static int gradeColor(int color, int point,
                                  float strength,
                                  float achromaticSatCap) {
        float k = Math.max(0f, Math.min(1f, strength));
        float[] c = hsl(color);
        float[] p = hsl(point);
        int alpha = (color >>> 24) & 0xFF;
        if (p[0] < 0f || p[1] < 0.04f) return color;
        if (c[0] < 0f || c[1] < 0.04f) {
            // cor sem matiz (mono/branco/preto do tema) ganha
            // o tingimento analogico sem mudar o tom
            float lig = Math.max(0.08f, Math.min(0.92f, c[2]));
            return fromHsl(p[0],
                    Math.min(achromaticSatCap, p[1] * k),
                    lig, alpha);
        }
        float delta = ((p[0] - c[0] + 540f) % 360f) - 180f;
        float hue = c[0] + delta * k;
        float sat = c[1] + (Math.max(c[1], p[1] * 0.85f) - c[1])
                * k * 0.55f;
        return fromHsl(hue, sat, c[2], alpha);
    }

    /** Paleta do tema pronto mesclada com a tela inicial:
     *  {fundo, superficie, acento, ponto0..ponto3}. Fundo vai
     *  ao ponto das sombras, superficie aos meios, acento ao
     *  ponto das luzes. */
    public static int[] gradePalette(int bg, int surface,
                                     int accent,
                                     int[] startColors) {
        int[] points = fourPoints(startColors);
        int mid = blend(points[1], points[2], 0.5f);
        return new int[]{
                gradeColor(bg, points[0], 0.42f),
                gradeColor(surface, mid, 0.38f),
                gradeColor(accent, points[3], 0.34f),
                points[0], points[1], points[2], points[3]};
    }

    /** Paleta gerada do papel de parede da galeria: a imagem
     *  manda nas cores da interface inteira (fundo/parte
     *  inferior, superficie/vidro e acento — dele nascem as
     *  ondas e o rodape), nao so um tingimento leve. Forca
     *  maior que a do tema pronto e cor sem matiz (cinza/
     *  branco/preto) ganha saturacao de verdade da imagem:
     *  nada de cinza chapado sobrando. Luminosidade fica,
     *  entao tema claro/escuro e legibilidade se mantem. */
    public static int[] gradePaletteFromImage(int bg,
                                              int surface,
                                              int accent,
                                              int[] imageColors) {
        int[] points = fourPoints(imageColors);
        int mid = blend(points[1], points[2], 0.5f);
        int gradedAccent = gradeColor(accent, points[3],
                0.62f, 0.52f);
        float accentLig = hsl(accent)[2];
        if (accentLig > 0.85f || accentLig < 0.15f) {
            // destaque quase branco/preto: puxa para o ponto
            // das luzes da imagem, senao ondas/destaques
            // nascem lavados mesmo com a cor certa
            gradedAccent = blend(gradedAccent, points[3], 0.5f);
        }
        return new int[]{
                gradeColor(bg, points[0], 0.72f, 0.48f),
                gradeColor(surface, mid, 0.66f, 0.44f),
                gradedAccent,
                points[0], points[1], points[2], points[3]};
    }
    /** Corpo do rodape VICTOR 001: nasce do fundo/parte
     *  inferior, da superficie e do acento — que, com papel
     *  de parede, ja sao a mescla analoga de 4 cores da
     *  imagem — harmonizando com inferior e ondas. Nunca
     *  branco misturado com acento: isso gerava lilas claro
     *  sobre fundo escuro azul/verde, fora do app. A
     *  luminosidade acompanha a do fundo (escuro continua
     *  escuro, claro continua claro) para o rotulo legivel. */
    public static int footerBody(int bg, int surface,
                                 int accent) {
        int body = blend(blend(bg, surface, 0.45f), accent,
                0.14f);
        float[] b = hsl(body);
        float bgLig = hsl(bg)[2];
        float lig = b[2];
        if (bgLig < 0.5f) {
            lig = Math.min(lig, Math.max(0.10f, bgLig + 0.14f));
        } else {
            lig = Math.max(lig, Math.min(0.92f, bgLig - 0.10f));
        }
        float sat = b[0] < 0f ? 0f
                : Math.max(0.18f, Math.min(0.72f, b[1]));
        return fromHsl(b[0] < 0f ? 0f : b[0], sat, lig, 0xFF);
    }
}
