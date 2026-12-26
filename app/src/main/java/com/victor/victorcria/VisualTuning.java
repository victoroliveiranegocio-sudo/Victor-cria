package com.victor.victorcria;

/** Ajustes visuais finos da loja de temas: tamanho dos
 *  icones (menu separado das abas/menus), sem ajuste de
 *  saturacao e sem paleta derivada do acento. Logica
 *  pura. Midia do usuario nunca passa por aqui. */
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

}
