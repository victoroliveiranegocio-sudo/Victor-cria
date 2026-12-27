package com.victor.victorcria;

/** Caminho unico de cor (transplante DRAWING V 1.83):
 *  a imagem de fundo manda — identidade claro/escuro dele
 *  sem foto propria, foto propria predominando com grading
 *  nascendo dela — e telas/menus/botoes/janelas/cartoes/
 *  icones saem daqui. Sem Android: testavel na JVM
 *  (UiPaletteTest trava contraste e identidades). */
final class UiPalette {
    private UiPalette() { }

    // valores legados salvos/backup: so p/ migracao de
    // preferencia antiga, nao sao mais fontes de cor
    static final int UI_ESTILO_A = 0;
    static final int UI_BRANCO_FRIO = 1;
    static final int UI_PRETO_AMOLED = 2;
    static final int UI_IMAGEM_FUNDO = 3;
    static final int UI_MAX = UI_IMAGEM_FUNDO;
    static final int SOURCE_BASE = 0;
    static final int SOURCE_VICTOR = 1;
    static final int SOURCE_IMAGE = 2;

    // identidades amostradas das imagens dele (puro, JVM)
    static final int BG_LIGHT = 0xFFFBF7FF;
    static final int BG_DARK = 0xFF0D0218;
    static final int TEXT_LIGHT = 0xFF000000;
    static final int TEXT_DARK = 0xFFFFFFFF;
    static final int SUB_LIGHT = 0xFF3A2E4F;
    static final int SUB_DARK = 0xFFE4D8F5;
    static final int SURFACE_LIGHT = 0xFFFFFBFF;
    static final int SURFACE_ALT_LIGHT = 0xFFF1E7FF;
    static final int SURFACE_DARK = 0xFF1D0A38;
    static final int SURFACE_ALT_DARK = 0xFF2B1452;
    static final int[] PALETTE_LIGHT = {
            0xFF5B54D6, 0xFFC24FA6, 0xFF7C4DE0};
    static final int[] PALETTE_DARK = {
            0xFFB07CFF, 0xFFC86BFF, 0xFF7C8CFF};

    /** Migracao do estado salvo p/ o modo unico claro/escuro:
     *  branco frio vira CLARO; estilo A, preto AMOLED, temas
     *  do Victor e tema de imagem viram ESCURO lembrado (com
     *  foto propria ativa, quem manda e a foto). */
    static boolean migrateDark(int savedSource, int uiMode) {
        return clampMode(uiMode) != UI_BRANCO_FRIO;
    }

    static int resolveSource(int savedSource, int uiMode) {
        if (savedSource >= SOURCE_BASE
                && savedSource <= SOURCE_IMAGE) {
            return savedSource;
        }
        return clampMode(uiMode) == UI_IMAGEM_FUNDO
                ? SOURCE_IMAGE : SOURCE_BASE;
    }

    static int clampMode(int mode) {
        return mode < 0 || mode > UI_MAX ? UI_ESTILO_A : mode;
    }

    /** Paleta resolvida do caminho unico. */
    static final class Palette {
        final int bg;
        final int surface;
        final int surfaceAlt;
        final int text;
        final int textDim;
        final int accent;
        final int accentText;
        final int border;
        final int glowA;
        final int glowB;
        final boolean light;

        /** Identidade: cores exatas amostradas da imagem do
         *  modo, texto preto/branco puro, sem afastar fundo. */
        Palette(int bg, int surface, int surfaceAlt, int accent,
                int glowA, int glowB, int text, int textDim) {
            this.bg = bg;
            this.surface = surface;
            this.surfaceAlt = surfaceAlt;
            this.light = relativeLuminance(bg) > 0.35f;
            this.text = text;
            this.textDim = textDim;
            this.accent = readableAccent(accent, bg, surface);
            this.accentText = contrastRatio(0xFFFFFFFF, this.accent)
                    >= contrastRatio(0xFF000000, this.accent)
                    ? 0xFFFFFFFF : 0xFF000000;
            this.border = blend(surfaceAlt, text,
                    this.light ? 0.18f : 0.24f);
            this.glowA = glowA;
            this.glowB = glowB;
        }

        /** Foto propria: tinta pura preto/branco pelo pior
         *  contraste fundo/superficie, superficies afastadas
         *  da tinta ate 4.5 — grading nasce da foto e le. */
        Palette(int bg, int surface, int surfaceAlt, int accent,
                int glowA, int glowB) {
            int ink = inkOnBoth(bg, surface);
            bg = awayFromInk(bg, ink);
            surface = awayFromInk(surface, ink);
            surfaceAlt = awayFromInk(surfaceAlt, ink);
            this.bg = bg;
            this.surface = surface;
            this.surfaceAlt = surfaceAlt;
            this.light = relativeLuminance(bg) > 0.35f;
            this.text = ink;
            this.textDim = dimInkOnBoth(bg, surface, ink);
            this.accent = readableAccent(accent, bg, surface);
            this.accentText = contrastRatio(0xFFFFFFFF, this.accent)
                    >= contrastRatio(0xFF000000, this.accent)
                    ? 0xFFFFFFFF : 0xFF000000;
            this.border = blend(surfaceAlt, ink,
                    this.light ? 0.18f : 0.24f);
            this.glowA = glowA;
            this.glowB = glowB;
        }
    }

    /** Caminho unico: com foto propria, grading dela; sem
     *  foto, identidade do modo (claro pastel/preto ou
     *  escuro roxo/branco). Nada mais entra. */
    static Palette paletteFor(boolean dark, int[] derived) {
        if (derived != null && derived.length >= 3) {
            return photoPalette(derived);
        }
        return identityPalette(dark);
    }

    static Palette identityPalette(boolean dark) {
        int[] pal = dark ? PALETTE_DARK : PALETTE_LIGHT;
        return new Palette(
                dark ? BG_DARK : BG_LIGHT,
                dark ? SURFACE_DARK : SURFACE_LIGHT,
                dark ? SURFACE_ALT_DARK : SURFACE_ALT_LIGHT,
                pal[0], pal[1], pal[2],
                dark ? TEXT_DARK : TEXT_LIGHT,
                dark ? SUB_DARK : SUB_LIGHT);
    }

    /** Foto de fundo propria predomina: fundo na cor
     *  dominante dela, superficies degraus da mesma familia,
     *  acento dela compensado p/ contraste. */
    static Palette photoPalette(int[] derived) {
        int bg = derived[0];
        boolean light = relativeLuminance(bg) > 0.35f;
        int surface = blend(bg, 0xFF000000, light ? 0.07f : 0.18f);
        int alt = blend(bg, 0xFF000000, light ? 0.14f : 0.32f);
        return new Palette(bg, surface, alt, derived[2],
                alt, surface);
    }

    // ---- compatibilidade de leitura (backup/preview antigo):
    // tudo cai no caminho unico, sem fonte antiga de cor ----
    static Palette paletteFor(int source, int baseMode,
                              int[] derived, int gradientIndex) {
        return paletteFor(migrateDark(source, baseMode),
                source == SOURCE_IMAGE ? derived : null);
    }

    static Palette gradientPalette(int gradientIndex) {
        return identityPalette(true);
    }

    static Palette palette(int mode, int[] derived) {
        if (clampMode(mode) == UI_IMAGEM_FUNDO
                && derived != null && derived.length >= 3) {
            return photoPalette(derived);
        }
        return identityPalette(clampMode(mode) != UI_BRANCO_FRIO);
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

    // tinta pura do modo: branco no escuro, preto no claro
    static final int INK_ON_DARK = 0xFFFFFFFF;
    static final int INK_ON_LIGHT = 0xFF000000;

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
