package com.victor.victorcria;

/** Ajustes visuais finos da loja de temas: tamanho dos icones
 *  (menu cascata separado das abas/menus) e saturacao da INTERFACE.
 *  Logica pura: a simulacao e a tela real usam exatamente as
 *  mesmas contas. Midia do usuario nunca passa por aqui. */
public final class VisualTuning {
    private VisualTuning() { }

    public static final int ICON_MIN_PERCENT = 70;
    public static final int ICON_MAX_PERCENT = 220;
    public static final int ICON_DEFAULT_PERCENT = 115;
    public static final int SATURATION_MIN_PERCENT = 80;
    public static final int SATURATION_MAX_PERCENT = 220;
    /** Padrao mais vivo que o fator fixo anterior (1,30). */
    public static final int SATURATION_DEFAULT_PERCENT = 160;

    public static int clampIconPercent(int percent) {
        return Math.max(ICON_MIN_PERCENT,
                Math.min(ICON_MAX_PERCENT, percent));
    }

    public static int clampSaturationPercent(int percent) {
        return Math.max(SATURATION_MIN_PERCENT,
                Math.min(SATURATION_MAX_PERCENT, percent));
    }

    public static int scaleDp(int baseDp, int percent) {
        return Math.max(1, Math.round(
                baseDp * clampIconPercent(percent) / 100f));
    }

    /** Fator de saturacao dos glifos desenhados do app. */
    public static float iconSaturationFactor(int percent) {
        return 0.75f + clampSaturationPercent(percent) / 200f;
    }

    public static float iconSaturationFloor(int percent) {
        return 0.03f + clampSaturationPercent(percent) / 4000f;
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

    /** Paleta efetiva da interface a partir das cores salvas do
     *  tema, sem reescrever as cores originais: arrastar a barra
     *  nao acumula efeito. Complementacao quadrupla (tetradica
     *  retangular) do acento: ele continua dominante, a
     *  complementar (+180) tinge a superficie, a parceira (+60)
     *  a superficie alternativa e a parceira da complementar
     *  (+240) o fundo — doses pequenas, so na interface, para
     *  a legibilidade e a identidade do tema nao cairem.
     *  Retorna {fundo, superficie, acento, superficie
     *  alternativa, complementar, parceira, parceiraComp}. */
    public static int[] palette(int rawBg, int rawSurface,
                                int rawAccent, int percent) {
        int p = clampSaturationPercent(percent);
        float factor = p / 100f;
        float lift = (p - SATURATION_MIN_PERCENT)
                / (float) (SATURATION_MAX_PERCENT
                        - SATURATION_MIN_PERCENT);
        int accent = VividColor.vivid(rawAccent, factor,
                0.05f + lift * 0.08f);
        int[] tetrad = TetradicColor.tetrad(accent);
        int partner = tetrad[1];
        int complement = tetrad[2];
        int partnerComp = tetrad[3];
        // dose pequena da complementar: dose grande neutraliza
        // a superficie (cor oposta mistura cinza) e apaga o tema
        int surface = VividColor.vivid(
                blend(blend(rawSurface, accent,
                                0.03f + lift * 0.05f),
                        complement, 0.015f + lift * 0.03f),
                factor + 0.10f, 0.06f + lift * 0.08f);
        int bg = VividColor.vivid(
                blend(rawBg, partnerComp, 0.02f + lift * 0.05f),
                factor, 0.04f + lift * 0.06f);
        int surfaceAlt = VividColor.vivid(
                blend(blend(surface, bg, 0.38f), partner,
                        0.03f + lift * 0.05f),
                factor, 0.03f + lift * 0.04f);
        return new int[]{bg, surface, accent, surfaceAlt,
                complement, partner, partnerComp};
    }
}
