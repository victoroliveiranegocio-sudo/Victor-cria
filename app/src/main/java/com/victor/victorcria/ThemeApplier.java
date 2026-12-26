package com.victor.victorcria;


/** Tema do perfil: cores salvas aplicadas ao Ui, gradientes das
 *  superfícies (monocromático e vidro fosco) e atualização das
 *  superfícies flutuantes ao trocar de tema. Extraído da
 *  MainActivity sem mudar comportamento: tema corrompido mantém o
 *  padrão e não trava a abertura. */
final class ThemeApplier {
    private ThemeApplier() { }

    /** Gradiente monocromático do tom escuro da própria cor até o
     *  tom base, sem misturar preto: escurecer é só reduzir o brilho
     *  (luminosidade HSL) da cor do tema. */
    static android.graphics.drawable.Drawable monoGradient(
            MainActivity host, int base, int cornerDp) {
        // vidro da UI ativa: borda clara fina + glow do gradiente
        return UiChrome.reflectiveSurfaceBg(host, base,
                host.dp(Appearance.radiusFor(cornerDp)), 255);
    }

    /** Vidro fosco estilo iOS: mesmo gradiente de tons do tema,
     *  translúcido, para popups e gaveta deixarem o fundo desfocado
     *  aparecer atrás. */
    /** Raio exato, sem a forma geral: capas de pasta têm dimensão própria. */
    static android.graphics.drawable.Drawable monoGradientExact(
            MainActivity host, int base, int cornerDp) {
        return UiChrome.reflectiveSurfaceBg(host, base,
                host.dp(cornerDp), 255);
    }

    static android.graphics.drawable.Drawable glassGradient(
            MainActivity host, int base, int cornerDp, int alpha) {
        // vidro neutro translucido: o desfoque de tras
        // aparece, sem tinta colorida por cima
        return UiChrome.reflectiveSurfaceBg(host, base,
                host.dp(Appearance.radiusFor(cornerDp)), alpha);
    }

    static int[] applySaved(MainActivity host) {
        android.content.SharedPreferences prefs = host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE);
        boolean photoActive; int photoBlur;
        String bgHex, surfaceHex, accentHex;
        try {
            photoActive = prefs.getBoolean("theme_photo", false);
            photoBlur = Math.max(0, Math.min(100, prefs.getInt("theme_photo_blur", 35)));
            bgHex = prefs.getString("theme_bg", null);
            surfaceHex = prefs.getString("theme_surface", null);
            accentHex = prefs.getString("theme_accent", null);
        } catch (ClassCastException e) {
            return new int[]{0, 35}; // pref com tipo errado não trava a abertura
        }
        Appearance.load(host);
        // cores derivadas da imagem (deriveThemeColors, salvas
        // ao aplicar a foto): só mandam quando a fonte ativa
        // é o tema de imagem; nas outras escolhas a imagem é
        // só fundo sob o vidro da escolha ativa, sem mesclar
        int[] derived = null;
        if (photoActive && bgHex != null && surfaceHex != null
                && accentHex != null) {
            try {
                derived = new int[]{
                        android.graphics.Color.parseColor(bgHex),
                        android.graphics.Color.parseColor(surfaceHex),
                        android.graphics.Color.parseColor(accentHex)};
            } catch (Exception ignored) { derived = null; }
        }
        UiPalette.Palette pal = UiPalette.paletteFor(
                Appearance.themeSource, Appearance.uiMode,
                derived, Appearance.victorGradient);
        Ui.BG = pal.bg;
        Ui.SURFACE = pal.surface;
        Ui.SURFACE_ALT = pal.surfaceAlt;
        Ui.SEARCH_BG = pal.surfaceAlt;
        Ui.BORDER = pal.border;
        Ui.ACCENT = pal.accent;
        Ui.SELECT = pal.accent;
        Ui.TEXT = pal.text;
        Ui.TEXT_DIM = pal.textDim;
        Ui.ACCENT_TEXT = pal.accentText;
        Ui.GLOW_A = pal.glowA;
        Ui.GLOW_B = pal.glowB;
        Ui.LIGHT = pal.light;
        // glow/brilho saem da escolha ativa (base pastel,
        // gradiente do Victor ou imagem), nunca de outra fonte
        Ui.GRADIENT_A = pal.glowA;
        Ui.GRADIENT_B = pal.glowB;
        Ui.GRADIENT_C = pal.accent;
        return new int[]{photoActive ? 1 : 0, photoBlur};
    }

    static void refreshFloating(MainActivity host) {
        // raiz solida (overdraw): fundo real e o da tela
        if (host.root != null) host.root.setBackgroundColor(Ui.BG);
        if (host.miniPlayerExpanded != null)
            host.miniPlayerExpanded.setBackground(glassGradient(host, Ui.SURFACE, 24, 242));
        if (host.miniPlayerPill != null)
            host.miniPlayerPill.setBackground(glassGradient(host, Ui.SURFACE, 26, 242));
        if (host.mascotContent != null)
            host.mascotContent.setBackground(glassGradient(host, Ui.SURFACE, 26, 242));
        if (host.miniPlayerTitle != null) host.miniPlayerTitle.setTextColor(Ui.TEXT);
        if (host.miniPlayerArtist != null) host.miniPlayerArtist.setTextColor(Ui.TEXT_DIM);
        if (host.miniPlayerTime != null) host.miniPlayerTime.setTextColor(Ui.TEXT_DIM);
        if (host.miniPlayerPill != null) host.miniPlayerPill.setTextColor(Ui.TEXT);
    }


    /** Borrão leve: reduz a cópia conforme o nível e passa box blur;
     *  ao esticar para a tela o próprio Android suaviza o resto.
     *  Nível 0 devolve a foto nítida, sem cópia. */
    static android.graphics.Bitmap makeBlurredDisplay(
            android.graphics.Bitmap base, int blur) {
        if (base == null || blur <= 0) return base;
        int maxDim = Math.max(120, 720 - blur * 5);
        float scale = Math.min(1.0f, (float) maxDim
                / Math.max(base.getWidth(), base.getHeight()));
        android.graphics.Bitmap small = scale < 1.0f
                ? android.graphics.Bitmap.createScaledBitmap(base,
                        Math.max(1, Math.round(base.getWidth() * scale)),
                        Math.max(1, Math.round(base.getHeight() * scale)), true)
                : base.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        if (small == null) return base;
        int radius = 1 + blur / 12;
        BlurUtil.boxBlur(small, radius);
        BlurUtil.boxBlur(small, radius);
        return small;
    }
}
