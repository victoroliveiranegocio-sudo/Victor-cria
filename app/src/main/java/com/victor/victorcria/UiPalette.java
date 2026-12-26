package com.victor.victorcria;

/** Paletas das quatro UIs do app (única dimensão de tema) e a
 *  lógica pura de contraste que garante texto/acento legíveis
 *  em qualquer uma delas — inclusive cores derivadas de foto.
 *  Sem Android: testável na JVM (UiPaletteTest). */
final class UiPalette {
    private UiPalette() { }

    static final int UI_ESTILO_A = 0;       // padrão atual
    static final int UI_BRANCO_FRIO = 1;
    static final int UI_PRETO_AMOLED = 2;
    static final int UI_IMAGEM_FUNDO = 3;
    static final int UI_MAX = UI_IMAGEM_FUNDO;

    static int clampMode(int mode) {
        return mode < 0 || mode > UI_MAX ? UI_ESTILO_A : mode;
    }

    /** Paleta resolvida de uma UI. */
    static final class Palette {
        final int bg;          // base da tela
        final int surface;     // cartão de vidro (cor base, alfa entra no desenho)
        final int surfaceAlt;  // vidro um degrau acima
        final int text;
        final int textDim;
        final int accent;      // já ajustado p/ contraste >= 4.5 sobre bg/surface
        final int accentText;  // tinta sobre o acento cheio
        final int glowA;       // brilho de gradiente do fundo (topo)
        final int glowB;       // brilho de gradiente do fundo (base)
        final boolean light;

        Palette(int bg, int surface, int surfaceAlt, int accent,
                int glowA, int glowB) {
            // foto média: nem branco nem preto leem sobre fundo e
            // superfície crus — afasta os dois da tinta até 4.5
            int ink = inkOnBoth(bg, surface);
            bg = awayFromInk(bg, ink);
            surface = awayFromInk(surface, ink);
            surfaceAlt = awayFromInk(surfaceAlt, ink);
            this.bg = bg;
            this.surface = surface;
            this.surfaceAlt = surfaceAlt;
            this.light = relativeLuminance(bg) > 0.35f;
            this.text = ink;
            this.textDim = dimInkOnBoth(bg, surface, this.text);
            this.accent = readableAccent(accent, bg, surface);
            this.accentText = inkOn(this.accent);
            this.glowA = glowA;
            this.glowB = glowB;
        }
    }

    /** Paleta da UI pedida com o gradiente do Victor por cima:
     *  brilho do fundo, tinta do vidro e acento vêm do
     *  gradiente; texto/acento passam pela compensação de
     *  contraste (Palette). Na UI de imagem, as cores derivadas
     *  da foto mandam e o gradiente só tinge o brilho. */
    static Palette palette(int mode, int[] derived, int gradientIndex) {
        Palette base = palette(mode, derived);
        VictorGradients.Gradient g = VictorGradients.get(gradientIndex);
        int m = clampMode(mode);
        boolean photo = m == UI_IMAGEM_FUNDO
                && derived != null && derived.length >= 3;
        // desenho dos gradientes dele: centro calmo e escuro é o
        // fundo do Estilo A; AMOLED fica preto puro e o branco
        // frio fica claro (glow entra pastel, compensado);
        // foto manda nas cores e o gradiente só tinge o brilho
        int bg = (m == UI_ESTILO_A || (m == UI_IMAGEM_FUNDO && !photo))
                ? g.center : base.bg;
        int tint = base.light ? 0xFFFFFFFF : 0xFF000000;
        int surface = photo ? base.surface
                : blend(base.surface,
                        blend(g.center, g.glowTop(), 0.35f),
                        base.light ? 0.18f : 0.65f);
        int alt = photo ? base.surfaceAlt
                : blend(base.surfaceAlt,
                        blend(g.center, g.glowBase(), 0.45f),
                        base.light ? 0.22f : 0.65f);
        if (base.light && !photo) {
            surface = blend(0xFFFFFFFF, g.glowTop(), 0.14f);
            alt = blend(0xFFFFFFFF, g.glowBase(), 0.20f);
        }
        int accent = photo ? base.accent : g.accentSeed();
        return new Palette(bg, surface, alt, accent,
                g.glowTop(), g.glowBase());
    }

    /** Paleta da UI pedida. derived = {bg, surface, accent} da
     *  imagem de fundo (deriveThemeColors) ou null; sem imagem,
     *  a UI de imagem cai no Estilo A. */
    static Palette palette(int mode, int[] derived) {
        switch (clampMode(mode)) {
            case UI_BRANCO_FRIO:
                // branco frio (azulado), vidro claro, acento vivo
                return new Palette(0xFFF4F7FA, 0xFFFFFFFF, 0xFFE7EEF5,
                        0xFF6D28D9, 0xFFB7C9F2, 0xFFF3C6E3);
            case UI_PRETO_AMOLED:
                // preto puro, superfícies neutras, acento contido
                return new Palette(0xFF000000, 0xFF101114, 0xFF1A1C20,
                        0xFFB9C2CE, 0xFF1A1C20, 0xFF101114);
            case UI_IMAGEM_FUNDO:
                if (derived != null && derived.length >= 3) {
                    int bg = derived[0], surface = derived[1];
                    boolean light = relativeLuminance(bg) > 0.35f;
                    int alt = blend(surface, light ? 0xFF000000 : 0xFFFFFFFF,
                            light ? 0.06f : 0.10f);
                    return new Palette(bg, surface, alt, derived[2],
                            derived[2], derived[2]);
                }
                return estiloA();
            default:
                return estiloA();
        }
    }

    private static Palette estiloA() {
        // preto AMOLED + ultravioleta/rosa vivos no brilho do
        // fundo e no acento; vidro escuro tingido de violeta
        return new Palette(0xFF000000, 0xFF17102B, 0xFF241640,
                0xFF4361EE, 0xFF7B2D8E, 0xFF4CC9F0);
    }

    // ---- contraste WCAG ------------------------------------------

    static float relativeLuminance(int c) {
        float r = channel(((c >> 16) & 0xFF) / 255f);
        float g = channel(((c >> 8) & 0xFF) / 255f);
        float b = channel((c & 0xFF) / 255f);
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    private static float channel(float v) {
        return v <= 0.03928f ? v / 12.92f
                : (float) Math.pow((v + 0.055f) / 1.055f, 2.4);
    }

    static float contrastRatio(int a, int b) {
        float la = relativeLuminance(a), lb = relativeLuminance(b);
        float hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05f) / (lo + 0.05f);
    }

    /** Tinta (quase branca ou quase preta) legível sobre bg. */
    static int inkOn(int bg) {
        return contrastRatio(0xFFFFFFFF, bg)
                >= contrastRatio(0xFF0A0E14, bg)
                ? 0xFFFFFFFF : 0xFF0A0E14;
    }

    /** Tinta legível sobre fundo E superfície (foto média pode
     *  pedir preto num e branco no outro: vence o pior caso). */
    static int inkOnBoth(int bg, int surface) {
        float white = Math.min(contrastRatio(0xFFFFFFFF, bg),
                contrastRatio(0xFFFFFFFF, surface));
        float black = Math.min(contrastRatio(0xFF0A0E14, bg),
                contrastRatio(0xFF0A0E14, surface));
        return white >= black ? 0xFFFFFFFF : 0xFF0A0E14;
    }

    /** Afasta uma cor da tinta (escurece p/ tinta branca,
     *  clareia p/ tinta preta) até contraste 4.5. */
    static int awayFromInk(int color, int ink) {
        if (contrastRatio(color, ink) >= 4.5f) return color;
        int toward = ink == 0xFFFFFFFF ? 0xFF000000 : 0xFFFFFFFF;
        int out = color;
        for (int i = 1; i <= 40; i++) {
            out = blend(color, toward, i / 40f);
            if (contrastRatio(out, ink) >= 4.5f) break;
        }
        return out;
    }

    static int dimInkOnBoth(int bg, int surface, int ink) {
        int dim = blend(ink, bg, 0.28f);
        if (contrastRatio(dim, bg) >= 4.5f
                && contrastRatio(dim, surface) >= 4.5f) return dim;
        return ink;
    }

    /** Tinta secundária: mistura da tinta principal com o fundo,
     *  mas nunca abaixo de 4.5 de contraste. */
    static int dimInkOn(int bg) {
        int ink = inkOn(bg);
        int dim = blend(ink, bg, 0.28f);
        return contrastRatio(dim, bg) >= 4.5f ? dim
                : adjustToContrast(dim, bg, 4.5f);
    }

    /** Ajusta o acento (clareia em fundo escuro, escurece em
     *  fundo claro) até ler sobre bg E sobre a superfície. */
    static int readableAccent(int accent, int bg, int surface) {
        int out = adjustToContrast(accent, bg, 4.5f);
        out = adjustToContrast(out, surface, 4.5f);
        // segunda passada: ajustar p/ superfície não pode
        // quebrar o fundo (superfície e fundo são vizinhos)
        if (contrastRatio(out, bg) < 4.5f) {
            out = adjustToContrast(out, bg, 4.5f);
        }
        return out;
    }

    /** Move a cor em direção ao branco ou ao preto (o lado que
     *  aumenta o contraste) até atingir o alvo. */
    static int adjustToContrast(int color, int bg, float target) {
        if (contrastRatio(color, bg) >= target) return color;
        int toward = relativeLuminance(bg) > 0.35f
                ? 0xFF000000 : 0xFFFFFFFF;
        int out = color;
        for (int i = 1; i <= 40; i++) {
            out = blend(color, toward, i / 40f);
            if (contrastRatio(out, bg) >= target) break;
        }
        return out;
    }

    static int blend(int a, int b, float t) {
        float u = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 0xFF) * (1 - u)
                + ((b >> 16) & 0xFF) * u);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - u)
                + ((b >> 8) & 0xFF) * u);
        int bl = Math.round((a & 0xFF) * (1 - u) + (b & 0xFF) * u);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24)
                | (color & 0x00FFFFFF);
    }
}
