package com.victor.victorcria;

/** Ajustes visuais finos da loja de temas: tamanho dos icones
 *  (menu separado das abas/menus). Paleta fixa viva da
 *  UI de vidro (sem ajuste de saturacao: removido).
 *  Logica pura: a simulacao e a tela real usam exatamente as
 *  mesmas contas. Midia do usuario nunca passa por aqui. */
public final class VisualTuning {
    private VisualTuning() { }

    public static final int ICON_MIN_PERCENT = 70;
    public static final int ICON_MAX_PERCENT = 220;
    public static final int ICON_DEFAULT_PERCENT = 115;

    public static int clampIconPercent(int percent) {
        return Math.max(ICON_MIN_PERCENT,
                Math.min(ICON_MAX_PERCENT, percent));
    }

    public static int scaleDp(int baseDp, int percent) {
        return Math.max(1, Math.round(
                baseDp * clampIconPercent(percent) / 100f));
    }

    /** Fator fixo dos glifos desenhados (cores proprias vivas). */
    public static float iconVividFactor() { return 1.55f; }

    public static float iconVividFloor() { return 0.07f; }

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
     *  tema, sem reescrever as cores originais: sem ajuste do usuario. Complementacao quadrupla (tetradica
     *  retangular) do acento: ele continua dominante, a
     *  complementar (+180) tinge a superficie, a parceira (+60)
     *  a superficie alternativa e a parceira da complementar
     *  (+240) o fundo — doses pequenas, so na interface, para
     *  a legibilidade e a identidade do tema nao cairem.
     *  Retorna {fundo, superficie, acento, superficie
     *  alternativa, complementar, parceira, parceiraComp}. */
    public static int[] palette(int rawBg, int rawSurface,
                                int rawAccent) {
        float factor = 1.60f;
        float lift = 0.57f;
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
                                0.10f + lift * 0.10f),
                        complement, 0.04f + lift * 0.05f),
                factor + 0.10f, 0.06f + lift * 0.08f);
        int bg = VividColor.vivid(
                blend(rawBg, partnerComp, 0.08f + lift * 0.08f),
                factor, 0.04f + lift * 0.06f);
        int surfaceAlt = VividColor.vivid(
                blend(blend(surface, bg, 0.38f), partner,
                        0.10f + lift * 0.08f),
                factor, 0.03f + lift * 0.04f);
        return new int[]{bg, surface, accent, surfaceAlt,
                complement, partner, partnerComp};
    }
}
