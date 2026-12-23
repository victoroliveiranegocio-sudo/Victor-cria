package com.victor.victorcria;

import android.graphics.drawable.GradientDrawable;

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
    static GradientDrawable monoGradient(MainActivity host, int base, int cornerDp) {
        boolean light = ColorUtil.luminance(base) > 0.55f;
        // descida curta e suave (Design): a superfície respira sem
        // virar bloco pesado; sem linha de borda, o limite se lê
        // pelo degrau de tom contra o fundo
        float down = Design.surfaceDepth(light);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{
                        ColorUtil.toneOf(base, -down), ColorUtil.toneOf(base, -down * 0.66f),
                        ColorUtil.toneOf(base, -down * 0.33f), base});
        gd.setCornerRadius(host.dp(Appearance.radiusFor(cornerDp)));
        return gd;
    }

    /** Vidro fosco estilo iOS: mesmo gradiente de tons do tema,
     *  translúcido, para popups e gaveta deixarem o fundo desfocado
     *  aparecer atrás. */
    /** Raio exato, sem a forma geral: capas de pasta têm dimensão própria. */
    static GradientDrawable monoGradientExact(MainActivity host, int base, int cornerDp) {
        GradientDrawable gd = monoGradient(host, base, 0);
        gd.setCornerRadius(host.dp(cornerDp));
        return gd;
    }

    static GradientDrawable glassGradient(MainActivity host, int base, int cornerDp, int alpha) {
        boolean light = ColorUtil.luminance(base) > 0.55f;
        float down = Design.surfaceDepth(light);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{
                        ColorUtil.withAlpha(ColorUtil.toneOf(base, -down), alpha),
                        ColorUtil.withAlpha(ColorUtil.toneOf(base, -down * 0.5f), alpha),
                        ColorUtil.withAlpha(base, alpha)});
        gd.setCornerRadius(host.dp(Appearance.radiusFor(cornerDp)));
        return gd;
    }

    static int[] applySaved(MainActivity host) {
        android.content.SharedPreferences prefs = host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE);
        boolean photoActive; int photoBlur; String bg;
        try {
            photoActive = prefs.getBoolean("theme_photo", false);
            photoBlur = Math.max(0, Math.min(100, prefs.getInt("theme_photo_blur", 35)));
            bg = prefs.getString("theme_bg", null);
        } catch (ClassCastException e) {
            return new int[]{0, 35}; // pref com tipo errado não trava a abertura
        }
        if (bg == null) return new int[]{photoActive ? 1 : 0, photoBlur};
        String surface = prefs.getString("theme_surface", "#161616");
        String accent = prefs.getString("theme_accent", "#FFFFFF");
        try {
            // parseia os três antes de aplicar: tema parcial corrompido
            // não mistura cores novas com as do tema anterior
            int parsedBg = android.graphics.Color.parseColor(bg);
            int parsedSurface = android.graphics.Color.parseColor(surface);
            int parsedAccent = android.graphics.Color.parseColor(accent);
            // saturacao ajustavel da INTERFACE (padrao mais vivo
            // que o fator fixo anterior), sempre a partir das
            // cores salvas originais: arrastar nao acumula efeito
            // e midia do usuario nao e tocada
            Appearance.load(host);
            int[] palette = VisualTuning.palette(parsedBg,
                    parsedSurface, parsedAccent,
                    Appearance.saturationPercent);
            Ui.BG = palette[0];
            Ui.SURFACE = palette[1];
            Ui.ACCENT = palette[2];
            Ui.SURFACE_ALT = palette[3];
            if (palette.length > 6) {
                Ui.ACCENT_COMP = palette[4];
                Ui.ACCENT_PARTNER = palette[5];
                Ui.ACCENT_PARTNER_COMP = palette[6];
            }
        } catch (Exception e) {
            return new int[]{photoActive ? 1 : 0, photoBlur}; // tema salvo corrompido: mantém o padrão, não trava a abertura
        }
        Ui.SEARCH_BG = Ui.SURFACE_ALT;
        Ui.SELECT = Ui.ACCENT;
        // texto adaptativo ao fundo real (inclui estampa procedural,
        // que clareia o fundo): nunca ilegível em preset/mescla
        int effectiveBg = Appearance.backdrop != Appearance.BACKDROP_CURRENT
                ? ColorUtil.blend(Ui.BG, Ui.ACCENT, 0.30f) : Ui.BG;
        Ui.TEXT = ColorUtil.contrastText(effectiveBg);
        Ui.TEXT_DIM = ColorUtil.dimText(effectiveBg);
        Ui.ACCENT_TEXT = ColorUtil.contrastText(Ui.ACCENT);
        return new int[]{photoActive ? 1 : 0, photoBlur};
    }

    static void refreshFloating(MainActivity host) {
        if (host.root != null) host.root.setBackground(host.screenBg());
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

    static void saveColorTheme(MainActivity host, String bg, String surface, String accent) {
        // trocar de tema (pronto, cor rápida ou personalizado) NÃO
        // perde a imagem de fundo nem o desfoque escolhidos: a imagem
        // vale em qualquer tema. Só escolher estampa/"do tema" no
        // Fundo da loja troca o fundo (arquivo e nível ficam salvos).
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
            .putString("theme_bg", bg).putString("theme_surface", surface)
            .putString("theme_accent", accent).apply();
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
