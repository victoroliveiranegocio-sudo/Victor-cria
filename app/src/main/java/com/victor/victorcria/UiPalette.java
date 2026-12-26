package com.victor.victorcria;

/** Paletas das quatro UIs do app (única dimensão de tema) e a
 *  lógica pura de contraste que garante texto/acento legíveis
 *  em qualquer uma delas — inclusive cores derivadas de foto.
 *  Sem Android: testável na JVM (UiPaletteTest).
 *
 *  Bases monocromáticas (correção do Victor, 2026-12-26):
 *  cada UI é uma escala da própria cor — fundo, superfícies/
 *  botões, borda e textos em variações da mesma família.
 *  Branco frio: fundo mais aberto, botões num branco menos
 *  aberto. Preto AMOLED: preto/cinza neutro. Estilo A: escala
 *  escura própria. Imagem de fundo: o app inteiro se
 *  ambienta na imagem selecionada, escala monocromática
 *  derivada dela. O gradiente do tema entra só como
 *  acento e glow contido; nunca recolore a base. */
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
        final int border;      // borda da mesma escala monocromática
        final int glowA;       // glow contido do gradiente (topo)
        final int glowB;       // glow contido do gradiente (base)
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
            // sobre acento vivo a tinta vai ao extremo
            // preto/branco: a tinta da escala pode ficar
            // abaixo de 4.5 num acento de luminância média
            this.accentText = contrastRatio(0xFFFFFFFF, this.accent)
                    >= contrastRatio(0xFF000000, this.accent)
                    ? 0xFFFFFFFF : 0xFF000000;
            this.border = blend(surfaceAlt, this.text,
                    this.light ? 0.18f : 0.24f);
            this.glowA = glowA;
            this.glowB = glowB;
        }
    }

    /** Paleta da UI pedida com o gradiente do Victor por cima.
     *  A base monocromática NÃO muda com o gradiente: fundo,
     *  superfícies/botões, borda e textos são os da UI (na
     *  Imagem de fundo, escala ambientada na imagem).
     *  O gradiente só fornece o acento (compensado p/
     *  contraste) e um glow contido — uma pitada da cor dele
     *  misturada na superfície da base, desenhada com alfa
     *  baixo no GlassDrawable. Trocar o gradiente nunca
     *  transforma o branco frio nem o preto em roxo. */
    static Palette palette(int mode, int[] derived, int gradientIndex) {
        Palette base = palette(mode, derived);
        VictorGradients.Gradient g = VictorGradients.get(gradientIndex);
        float glowMix = base.light ? 0.10f : 0.20f;
        return new Palette(base.bg, base.surface, base.surfaceAlt,
                g.accentSeed(),
                blend(base.surfaceAlt, g.glowTop(), glowMix),
                blend(base.surfaceAlt, g.glowBase(), glowMix));
    }

    /** Paleta da UI pedida: escala monocromática da própria
     *  base. derived = {bg, surface, accent} derivados da
     *  imagem de fundo selecionada; sem imagem, a UI de
     *  imagem cai no Estilo A (e a loja orienta a escolher). */
    static Palette palette(int mode, int[] derived) {
        switch (clampMode(mode)) {
            case UI_BRANCO_FRIO:
                // branco frio (azulado): fundo mais aberto,
                // botões/cartões num branco menos aberto,
                // degrau seguinte ainda menos aberto
                return new Palette(0xFFF4F7FA, 0xFFE8EEF5,
                        0xFFDCE6F0, 0xFF33566E,
                        0xFFDCE6F0, 0xFFE8EEF5);
            case UI_PRETO_AMOLED:
                // preto puro, superfícies em cinza neutro
                return new Palette(0xFF000000, 0xFF101114, 0xFF1A1C20,
                        0xFFB9C2CE, 0xFF1A1C20, 0xFF101114);
            case UI_IMAGEM_FUNDO:
                if (derived != null && derived.length >= 3) {
                    return imagePalette(derived);
                }
                return estiloA();
            default:
                return estiloA();
        }
    }

    /** Imagem de fundo, conceito do Victor: selecionar uma
     *  imagem como plano de fundo e o app basear as cores do
     *  app INTEIRO nela, tudo ambientado. Escala
     *  monocromática derivada da imagem: fundo na cor
     *  dominante, superfícies/botões menos abertos (degraus
     *  da mesma família, normalizados aqui mesmo p/ cores
     *  derivadas salvas por versões antigas), borda e textos
     *  da escala, vidro tingido sobre a foto com véu
     *  (UiChrome) e tinta adaptativa ao brilho da imagem
     *  (Palette) p/ legibilidade. */
    private static Palette imagePalette(int[] derived) {
        int bg = derived[0];
        boolean light = relativeLuminance(bg) > 0.35f;
        int surface = blend(bg, 0xFF000000, light ? 0.07f : 0.18f);
        int alt = blend(bg, 0xFF000000, light ? 0.14f : 0.32f);
        return new Palette(bg, surface, alt, derived[2],
                alt, surface);
    }

    private static Palette estiloA() {
        // escala escura própria (grafite azulado calmo):
        // fundo, vidro e degrau seguinte da mesma família;
        // a cor viva mora nos ícones e no acento do gradiente
        return new Palette(0xFF05070D, 0xFF111722, 0xFF1B2433,
                0xFFA8B6C8, 0xFF1B2433, 0xFF111722);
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

    // tintas da escala: branco frio-azulado / azul-marinho
    // profundo, nunca preto ou branco crus fora da família
    static final int INK_ON_DARK = 0xFFF7F9FC;
    static final int INK_ON_LIGHT = 0xFF10202E;

    /** Tinta (clara ou escura da escala) legível sobre bg. */
    static int inkOn(int bg) {
        return contrastRatio(INK_ON_DARK, bg)
                >= contrastRatio(INK_ON_LIGHT, bg)
                ? INK_ON_DARK : INK_ON_LIGHT;
    }

    /** Tinta legível sobre fundo E superfície (foto média pode
     *  pedir preto num e branco no outro: vence o pior caso). */
    static int inkOnBoth(int bg, int surface) {
        float white = Math.min(contrastRatio(INK_ON_DARK, bg),
                contrastRatio(INK_ON_DARK, surface));
        float black = Math.min(contrastRatio(INK_ON_LIGHT, bg),
                contrastRatio(INK_ON_LIGHT, surface));
        return white >= black ? INK_ON_DARK : INK_ON_LIGHT;
    }

    /** Afasta uma cor da tinta (escurece p/ tinta branca,
     *  clareia p/ tinta preta) até contraste 4.5. */
    static int awayFromInk(int color, int ink) {
        if (contrastRatio(color, ink) >= 4.5f) return color;
        int toward = relativeLuminance(ink) > 0.35f
                ? 0xFF000000 : 0xFFFFFFFF;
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
