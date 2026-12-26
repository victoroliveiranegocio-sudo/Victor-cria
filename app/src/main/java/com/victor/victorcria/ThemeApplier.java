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
        // superficie reflexiva, nada chapado: mescla dos pontos
        // da imagem de fundo + tetrade, picos de luz e reflexo
        // especular diagonal, sem linha de borda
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
        // vidro reflexivo translucido: o desfoque de tras e os
        // pontos de mescla do fundo aparecem na superficie
        return UiChrome.reflectiveSurfaceBg(host, base,
                host.dp(Appearance.radiusFor(cornerDp)), alpha);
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
            int rawBg = parsedBg, rawSurface = parsedSurface,
                    rawAccent = parsedAccent;
            if (UiChrome.hasBackgroundImage(host)) {
                // papel de parede da galeria GERA as cores da
                // interface (ondas, parte inferior, rodape,
                // vidro e textos nascem desta paleta), valendo
                // em qualquer tema/mescla — nao so com tema
                // pronto ativo: mescla manual nao pode deixar
                // a imagem sem gerar cor nenhuma
                int[] graded = AnalogousGrading
                        .gradePaletteFromImage(rawBg, rawSurface,
                                rawAccent,
                                UiChrome.backgroundBlendColors(host));
                rawBg = graded[0];
                rawSurface = graded[1];
                rawAccent = graded[2];
            } else if (Appearance.readyThemeGrading) {
                // todo tema pronto mescla com a tela inicial:
                // color grading analogico de 4 pontos partindo
                // das cores do hero do proprio tema, sempre
                // das cores salvas originais, sem acumular
                int[] startColors = new int[]{rawBg, rawSurface,
                        rawAccent,
                        TetradicColor.rotateHue(rawAccent, 60f),
                        TetradicColor.rotateHue(rawAccent, 180f)};
                int[] graded = AnalogousGrading.gradePalette(
                        rawBg, rawSurface, rawAccent, startColors);
                rawBg = graded[0];
                rawSurface = graded[1];
                rawAccent = graded[2];
            }
            // UI vidro: claro pastel iridescente ou noturno
            // roxo-azul escuro; splashes = mescla analoga de
            // 4 cores do plano de fundo (rawAccent ja gerado
            // da imagem quando ha papel de parede)
            // splashes vivos da mescla: dose maior do acento
            // gerado da imagem (antes 8-22% lavava tudo em
            // cor chapada sem vida)
            if (Appearance.glassMode == Appearance.GLASS_DARK) {
                rawBg = ColorUtil.blend(0xFF17122E, rawAccent, 0.38f);
                rawSurface = ColorUtil.blend(0xFF241B45, rawAccent, 0.42f);
            } else {
                rawBg = ColorUtil.blend(0xFFF6F1FA, rawAccent, 0.30f);
                rawSurface = ColorUtil.blend(0xFFFFFFFF, rawAccent, 0.26f);
            }
            int[] palette = VisualTuning.palette(rawBg,
                    rawSurface, rawAccent,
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
        // texto nasce do ambiente real (foto sob veu /
        // estampa), nao so do BG: era a cor do fundo vazando
        // para a fonte e apagando a leitura
        int effectiveBg = UiChrome.environmentBg(host);
        Ui.TEXT = ColorUtil.contrastText(effectiveBg);
        Ui.TEXT_DIM = ColorUtil.dimText(effectiveBg);
        Ui.ACCENT_TEXT = ColorUtil.contrastText(Ui.ACCENT);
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
