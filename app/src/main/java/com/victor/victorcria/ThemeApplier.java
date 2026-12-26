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
        // superficie neutra do modo, sem linha de borda e
        // sem brilho colorido de canto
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
        boolean photoActive; int photoBlur; String accent;
        try {
            photoActive = prefs.getBoolean("theme_photo", false);
            photoBlur = Math.max(0, Math.min(100, prefs.getInt("theme_photo_blur", 35)));
            accent = prefs.getString("theme_accent", null);
        } catch (ClassCastException e) {
            return new int[]{0, 35}; // pref com tipo errado não trava a abertura
        }
        Appearance.load(host);
        boolean dark = Appearance.glassMode
                == Appearance.GLASS_DARK;
        // claro = branco quente ambientado/texto negro; escuro = preto
        // AMOLED/texto branco. Nenhuma mescla da imagem de
        // fundo nem do acento tinge fundo/superficie: a
        // imagem aparece mesclada por baixo (screenBg
        // translucido), nas cores reais dela, sem neblina
        // nem brilho verde/roxo de canto. O acento salvo
        // fica so como tinta pequena de selecao.
        if (dark) {
            Ui.BG = 0xFF000000;
            Ui.SURFACE = 0xFF0B0D10;
            Ui.SURFACE_ALT = 0xFF15181D;
        } else {
            Ui.BG = 0xFFFFF9F2; // branco quente ambientado
            Ui.SURFACE = 0xFFFFFDF9;
            Ui.SURFACE_ALT = 0xFFF3E9DC;
        }
        try {
            Ui.ACCENT = accent == null
                    ? (dark ? 0xFFFFFFFF : 0xFF05070A)
                    : android.graphics.Color.parseColor(accent);
        } catch (Exception e) {
            Ui.ACCENT = dark ? 0xFFFFFFFF : 0xFF05070A;
        }
        Ui.SEARCH_BG = Ui.SURFACE_ALT;
        Ui.SELECT = Ui.ACCENT;
        // tinta fixa por modo claro/noturno (sem texto
        // adaptativo): legivel sobre o vidro do modo
        Ui.TEXT = dark ? Ui.INK_DARK : Ui.INK_LIGHT;
        Ui.TEXT_DIM = dark ? Ui.INK_DARK_DIM : Ui.INK_LIGHT_DIM;
        Ui.ACCENT_TEXT = Ui.INK_DARK;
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
