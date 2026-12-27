package com.victor.victorcria;

import android.graphics.Color;

public final class Ui {
    public static int BG = 0xFF0D0218;
    public static int SURFACE = 0xFF1D0A38;
    public static int SURFACE_ALT = 0xFF2B1452;
    public static int SEARCH_BG = 0xFF2B1452;
    // tinta pura do modo (preto no claro, branco no escuro;
    // contraste travado em teste); partida = escuro
    public static final int INK_LIGHT = 0xFF000000;
    public static final int INK_LIGHT_DIM = 0xFF3A2E4F;
    public static final int INK_DARK = Color.parseColor("#FFFFFF");
    public static final int INK_DARK_DIM = 0xFFE4D8F5;
    public static int TEXT = INK_DARK; // escuro padrao
    public static int TEXT_DIM = INK_DARK_DIM;
    public static int ACCENT = 0xFFB07CFF;
    // acento vivo compensado p/ contraste sobre fundo/superficie
    public static int ACCENT_TEXT = Color.parseColor("#000000");
    public static int SELECT = 0xFFB07CFF;
    public static final int DANGER = Color.parseColor("#E53935");
    // borda da familia da identidade/foto ativa (UiPalette)
    public static int BORDER = 0xFF4A2A7A;
    // glow da identidade/foto ativa (mesmo caminho unico)
    public static int GLOW_A = 0xFFC86BFF;
    public static int GLOW_B = 0xFF7C8CFF;
    public static boolean LIGHT = false;
    // cores do caminho unico ativo (brilho dos icones)
    public static int GRADIENT_A = 0xFFC86BFF;
    public static int GRADIENT_B = 0xFF7C8CFF;
    public static int GRADIENT_C = 0xFFB07CFF;

    private Ui() {
    }
}
