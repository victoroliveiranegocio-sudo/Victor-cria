package com.victor.victorcria;

import android.graphics.Color;

public final class Ui {
    public static int BG = Color.parseColor("#05070D");
    public static int SURFACE = Color.parseColor("#111722");
    public static int SURFACE_ALT = Color.parseColor("#1B2433");
    public static int SEARCH_BG = Color.parseColor("#1B2433");
    // tinta adaptativa da UI ativa (UiPalette, contraste
    // WCAG >= 4.5 verificado em teste); constantes abaixo
    // sao so os extremos claro/escuro de partida
    public static final int INK_LIGHT = Color.parseColor("#05070A");
    public static final int INK_LIGHT_DIM = Color.parseColor("#343B46");
    public static final int INK_DARK = Color.parseColor("#FFFFFF");
    public static final int INK_DARK_DIM = Color.parseColor("#D6DBE3");
    public static int TEXT = INK_DARK; // Estilo A padrao
    public static int TEXT_DIM = INK_DARK_DIM;
    public static int ACCENT = Color.parseColor("#FFFFFF");
    // acento vivo compensado p/ contraste sobre fundo/superficie
    public static int ACCENT_TEXT = Color.parseColor("#000000");
    public static int SELECT = Color.parseColor("#FFB300");
    public static final int DANGER = Color.parseColor("#E53935");
    // borda da escala monocromatica da UI ativa (UiPalette)
    public static int BORDER = Color.parseColor("#3A4658");
    // glow contido do gradiente do Victor (acento, nunca tinta
    // da base): pitada da cor dele na superficie da escala
    public static int GLOW_A = Color.parseColor("#2A2440");
    public static int GLOW_B = Color.parseColor("#232C42");
    public static boolean LIGHT = false;
    // paradas do gradiente do Victor ativo (tile/brilho dos ícones)
    public static int GRADIENT_A = Color.parseColor("#7B2D8E");
    public static int GRADIENT_B = Color.parseColor("#4361EE");
    public static int GRADIENT_C = Color.parseColor("#4CC9F0");

    private Ui() {
    }
}
