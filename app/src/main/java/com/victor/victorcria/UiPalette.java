package com.victor.victorcria;

/** Paletas das escolhas de tema separadas do app e a
 *  lógica pura de contraste que garante texto/acento legíveis
 *  em qualquer uma delas — inclusive cores derivadas de foto.
 *  Sem Android: testável na JVM (UiPaletteTest).
 *
 *  Temas atuando SEPARADAMENTE (correção do Victor,
 *  2026-12-26): três fontes, UMA escolha ativa por vez, sem
 *  mesclar — Bases de interface (Estilo A, branco frio,
 *  preto AMOLED), Temas do Victor (o gradiente compõe o
 *  layout inteiro na colorimetria dele, variantes
 *  monocromáticas) e Tema do usuário (o wallpaper selecionado
 *  ambienta o app inteiro). Cada escolha é uma escala
 *  monocromática da própria cor. Essência dos exemplos
 *  dele: o branco/claro carrega cores suaves na medida —
 *  tints pastel bem diluídos no vidro e glow pastel
 *  contido, nada saturado nem estranho; o mesmo cuidado
 *  de medida nas outras escolhas. */
final class UiPalette {
    private UiPalette() { }

    static final int UI_ESTILO_A = 0;       // padrão atual
    static final int UI_BRANCO_FRIO = 1;
    static final int UI_PRETO_AMOLED = 2;
    static final int UI_IMAGEM_FUNDO = 3;
    static final int UI_MAX = UI_IMAGEM_FUNDO;

    // fontes de tema: uma ativa por vez, sem mescla
    static final int SOURCE_BASE = 0;   // bases de interface
    static final int SOURCE_VICTOR = 1; // temas do Victor
    static final int SOURCE_IMAGE = 2;  // tema do usuário

    /** Migração do estado salvo (ui_modo + tema_victor):
     *  sem tema_fonte salvo, ui_modo=imagem vira tema do
     *  usuário; o resto vira a base que estava ativa (o
     *  gradiente era só acento e fica lembrado p/ quando
     *  ele escolher um tema do Victor). */
    static int resolveSource(int savedSource, int uiMode) {
        if (savedSource >= SOURCE_BASE && savedSource <= SOURCE_IMAGE) {
            return savedSource;
        }
        return clampMode(uiMode) == UI_IMAGEM_FUNDO
                ? SOURCE_IMAGE : SOURCE_BASE;
    }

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

    /** Paleta da escolha ativa, sem mesclar fontes:
     *  base = escala da base; Victor = layout inteiro na
     *  colorimetria do gradiente; imagem = app ambientado
     *  na imagem. derived só vale na fonte imagem. */
    static Palette paletteFor(int source, int baseMode,
                              int[] derived, int gradientIndex) {
        switch (resolveSource(source, baseMode)) {
            case SOURCE_VICTOR:
                return gradientPalette(gradientIndex);
            case SOURCE_IMAGE:
                return palette(UI_IMAGEM_FUNDO, derived);
            default:
                return palette(baseMode, null);
        }
    }

    /** Tema do Victor ativo: o gradiente compõe o layout
     *  INTEIRO — fundo no centro calmo dele, superfícies/
     *  botões/borda/textos em variantes monocromáticas da
     *  colorimetria do gradiente, brilho vivo topo/base
     *  como glow. Não é acento sobre outra base. */
    static Palette gradientPalette(int gradientIndex) {
        VictorGradients.Gradient g = VictorGradients.get(gradientIndex);
        int bg = blend(g.center, 0xFF000000, 0.18f);
        int surface = blend(g.center, g.glowBase(), 0.16f);
        int alt = blend(g.center, g.glowTop(), 0.26f);
        return new Palette(bg, surface, alt, g.accentSeed(),
                g.glowTop(), g.glowBase());
    }

    /** Paleta da UI pedida: escala monocromática da própria
     *  base. derived = {bg, surface, accent} derivados da
     *  imagem de fundo selecionada; sem imagem, a UI de
     *  imagem cai no Estilo A (e a loja orienta a escolher). */
    static Palette palette(int mode, int[] derived) {
        switch (clampMode(mode)) {
            case UI_BRANCO_FRIO:
                // tema claro (branco frio) nas cores da
                // montanha pastel dele (ref-08): céu azul-gelo,
                // sol lilás -> rosa-pêssego -> laranja suave,
                // neve branco azulado/rosado, sombra azul
                // pastel; só as cores dele, por todo o app
                // harmonizado ref-19 (branco azulado suave,
                // azul vivo, superficies macias) com ref-16/08
                // (brilhos pastel complementando)
                return new Palette(0xFFF2F7FC, 0xFFE8F1F9,
                        0xFFDCEAF6, 0xFF2478FF,
                        0xFFCDEFF5, 0xFFFFE0EF);
            case UI_PRETO_AMOLED:
                // preto AMOLED no corredor neon dele
                // (ref-11): preto puro, superfícies quase
                // pretas e luz neon magenta/ciano/laranja
                // de contraste máximo, só as cores dele
                // harmonizado ref-20 (preto profundo, azul
                // luminoso, toque quente) com ref-11/17
                return new Palette(0xFF000000, 0xFF05070D,
                        0xFF0B1220, 0xFF2EA8FF,
                        0xFFFF00E5, 0xFFFF7A00);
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
        // tema escuro nas cores das barras neon dele
        // (ref-10): fundo escuro profundo arroxeado, luz
        // neon laranja/rosa/roxo/azul/turquesa com brilho
        // difuso e contraste alto; só as cores dele
        return new Palette(0xFF17121F, 0xFF241A33,
                0xFF32224A, 0xFFFF8A3D,
                0xFF7C3AED, 0xFF14B8A6);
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

    /** Cor do cartao/folha popup: superficie do modo um
     *  pouco clareada (escuro +7% p/ branco, claro +30%),
     *  neutra do modo, sem tinta da imagem/acento. Regra
     *  pura unica (UiChrome delega); aritmetica identica
     *  a de sempre (luminancia simples, truncamento). */
    static int popupCardColor(int surface) {
        float lum = (0.299f * ((surface >> 16) & 0xFF)
                + 0.587f * ((surface >> 8) & 0xFF)
                + 0.114f * (surface & 0xFF)) / 255f;
        float t = lum < 0.5f ? 0.07f : 0.30f;
        int r = (int) (((surface >> 16) & 0xFF) * (1 - t)
                + 255 * t);
        int g = (int) (((surface >> 8) & 0xFF) * (1 - t)
                + 255 * t);
        int b = (int) ((surface & 0xFF) * (1 - t) + 255 * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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
