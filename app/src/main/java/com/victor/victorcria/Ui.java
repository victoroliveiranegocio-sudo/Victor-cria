package com.victor.victorcria;

import android.graphics.Color;

public final class Ui {
    public static int BG = Color.parseColor("#000000");
    public static int SURFACE = Color.parseColor("#161616");
    public static int SURFACE_ALT = Color.parseColor("#262626");
    public static int SEARCH_BG = Color.parseColor("#1F1F1F");
    // tinta FIXA por modo (texto adaptativo removido):
    // claro = tinta escura, noturno = branca; nunca nasce
    // da cor do fundo/papel de parede
    public static final int INK_LIGHT = Color.parseColor("#05070A");
    public static final int INK_LIGHT_DIM = Color.parseColor("#343B46");
    public static final int INK_DARK = Color.parseColor("#FFFFFF");
    public static final int INK_DARK_DIM = Color.parseColor("#D6DBE3");
    public static int TEXT = INK_LIGHT;
    public static int TEXT_DIM = INK_LIGHT_DIM;
    public static int ACCENT = Color.parseColor("#FFFFFF");
    // tetrade do acento (complementacao quadrupla): doses
    // pequenas na interface — ondas/picos do hero, tingimentos
    public static int ACCENT_PARTNER = Color.parseColor("#FFFFFF");
    public static int ACCENT_COMP = Color.parseColor("#FFFFFF");
    public static int ACCENT_PARTNER_COMP =
            Color.parseColor("#FFFFFF");
    public static int ACCENT_TEXT = Color.parseColor("#000000");
    public static int SELECT = Color.parseColor("#FFB300");
    public static final int DANGER = Color.parseColor("#E53935");

    private Ui() {
    }
}
