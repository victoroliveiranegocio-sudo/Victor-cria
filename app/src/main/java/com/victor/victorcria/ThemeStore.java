package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Loja interna: temas atuando separadamente, uma escolha
 * ativa por vez — Bases de interface, Temas do Victor e
 * Tema de imagem — com prévia ao vivo (aplicar direto, ✓
 * só na escolha ativa), fundo/IA, ícones, fonte, estilo
 * das pastas, transição de telas, estilos de botões e tamanho dos ícones.
 * Pastas/transição são dimensões próprias: vestem a
 * colorimetria da fonte de tema ativa, sem mesclar fontes.
 * Tudo grátis e dentro do app; fontes são as do sistema Android
 * mais fontes livres embutidas no APK (OFL 1.1, sem rede — ver
 * FONTES-LICENCAS.md).
 */
final class ThemeStore {
    private ThemeStore() { }

    private static final String[][] DIMENSIONS = {
        {"Ícones", "VICTOR CRIA (monocromático branco/preto)"},
        {"Fonte", "Sistema", "Serifada", "Monoespaçada", "Casual", "Cursiva", "Condensada",
                "Manrope (embutida)", "Lora serifada (embutida)",
                "JetBrains Mono (embutida)", "Caveat manuscrita (embutida)"},
        {"Pastas", "Atual arredondada", "Quadradas", "Redondas",
                "Panorâmicas (fotos dentro)"},
        {"Transição de telas", "Atual (deslize + fade)", "Fade",
                "Deslize", "Zoom", "Sem animação", "Subir suave",
                "Deslize vertical", "Expandir do centro",
                "Esmaecer cruzado", "Deslize diagonal",
                "Virar página", "Assentar suave", "Íris"},
    };
    static final String[] UI_NAMES = {
        "Tema escuro", "Tema claro (branco frio)",
        "Preto AMOLED", "Tema do usuário"};


    // última posição da loja: voltar de janela de download ou
    // reabrir a loja retorna do ponto onde o usuário estava
    private static int savedStoreScrollY = 0;
    private static int savedMoreIconsScrollY = 0;
    private static int savedFunctionScrollY = 0;
    // loja por secoes reduzidas: null = lista de botoes de secao;
    // tocar abre so aquela secao (loja nao rola mais inteira)
    private static String openSection = null;
    private static String shownSection = null;
    private static boolean storeFirstBuild = true;
    private static boolean storeScrollToTop = false;

    /** Retorno de seletor/download/link: volta para a aba da
     *  loja na mesma seção. Com site aberto não arranca o usuário
     *  da página (congelada onde parou): o aviso já foi dado e a
     *  loja espera na aba dela, no menu. */
    static void show(MainActivity host) {
        if (host.socialWebOpen) return;
        host.openThemeStoreTab();
    }

    // downloads em andamento por conjunto/link: segundo toque
    // no mesmo não duplica rede nem instalação
    private static final java.util.Set<String> DOWNLOADS_IN_FLIGHT =
            java.util.Collections.synchronizedSet(
                    new java.util.HashSet<>());

    static boolean beginDownload(MainActivity host, String key) {
        if (DOWNLOADS_IN_FLIGHT.add(key)) return true;
        host.toast("Esse download já está em andamento.");
        return false;
    }

    static void endDownload(String key) {
        DOWNLOADS_IN_FLIGHT.remove(key);
    }

    private static boolean activityAlive(MainActivity host) {
        return host != null && !host.isFinishing()
                && !host.isDestroyed();
    }

    /** Conclusão de download: diálogo/loja só com Activity viva
     *  e usuário ainda no contexto da loja; fora disso (outra
     *  aba, site aberto) só toast, sem arrancar do lugar. */
    static void finishDownload(MainActivity host, String title,
                               String message) {
        if (!activityAlive(host)) return;
        if (host.socialWebOpen
                || host.tab != MainActivity.TAB_THEME_STORE) {
            host.toast(message);
            return;
        }
        show(host);
        if (!activityAlive(host)) return;
        host.themedDialog()
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private interface DownloadWork {
        String run() throws Exception;
    }

    private static void runDownload(MainActivity host, String key,
                                    String startToast,
                                    DownloadWork work,
                                    String failTitle, String okTitle) {
        if (!beginDownload(host, key)) return;
        host.toast(startToast);
        try {
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = work.run();
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "download inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                } finally {
                    endDownload(key);
                }
                final String done = message;
                host.runOnUiThread(() -> finishDownload(host,
                        done.startsWith("Não instalei")
                                ? failTitle : okTitle, done));
            });
        } catch (RuntimeException e) {
            endDownload(key);
            host.toast("Não consegui iniciar o download agora.");
        }
    }

    static boolean hasOpenSection() { return openSection != null; }

    /** Seção aberta, p/ a chave de transição do render. */
    static String sectionKey() {
        return openSection == null ? "" : openSection;
    }

    /** Tocar na aba pelo menu nasce na lista de funções. */
    static void resetSection() {
        openSection = null;
        shownSection = null;
        storeScrollToTop = true;
        savedStoreScrollY = 0;
    }

    /** Abre uma seção da loja (submenu ☰ da aba, Cores do app). */
    static void openSection(MainActivity host, String section) {
        // secao removida (mascotes de perfil) nao abre mais:
        // cai na lista de funcoes, sem quebrar atalho antigo
        openSection = "mascotes-perfil".equals(section) ? null : section;
        storeScrollToTop = true;
        show(host);
    }

    /** Voltar de uma seção: desce um nível, para a lista. */
    static void backToSectionList(MainActivity host) {
        openSection = null;
        storeScrollToTop = true;
        host.render();
    }

    /** Aba Loja de temas: tela própria, funções em seções
     *  reduzidas por botão; tocar abre só aquela seção e voltar
     *  retorna à lista, um nível, a 1x. */
    static void showTab(MainActivity host) {
        Appearance.load(host);
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        // previa mora nos cartoes (aplicar direto, sem
        // janela separada): opcoes na largura toda acima
        // do menu inferior direito
        ScrollView scroll = new ElasticScrollView(host);
        host.currentScrollView = scroll;
        scroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> savedStoreScrollY = y);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(8),
                host.dp(Design.PAGE_PAD_DP),
                host.dp(Design.STRIPES_CLEARANCE_DP)); // largura toda, acima das 3 listras
        scroll.addView(box);
        screenLayout.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        Runnable[] refresh = new Runnable[1];
        boolean[] firstRefresh = {true};
        refresh[0] = () -> {
            int y = storeScrollToTop ? 0
                    : Math.max(scroll.getScrollY(), savedStoreScrollY);
            storeScrollToTop = false;
            if (y == 0) savedStoreScrollY = 0;
            // sem diálogo para fechar: seletor/download/share abrem
            // por cima da aba e cancelar retorna a ela, na seção
            build(host, box, refresh[0], () -> { });
            // troca de seção DENTRO da aba anima na transição
            // escolhida, no sentido do caminho, a 1x; a
            // primeira montagem quem anima é o render central
            // (sem movimento duplo) e aplicar dentro da seção
            // não anima
            if (!firstRefresh[0] && !storeFirstBuild
                    && (openSection == null ? shownSection != null
                            : !openSection.equals(shownSection))) {
                int dir = openSection == null ? -1 : 1;
                TransitionAnim.applyEnter(host, box, dir, true,
                        Motion.CAT_TELAS);
            }
            firstRefresh[0] = false;
            storeFirstBuild = false;
            shownSection = openSection;
            // mesma ScrollView viva: só reposiciona visível e
            // instantâneo, sem nascer invisível (tela vazia)
            scroll.setAlpha(1.0f);
            scroll.scrollTo(0, y);
            scroll.post(() -> scroll.scrollTo(0, y));
        };
        boolean topped = storeScrollToTop;
        refresh[0].run();
        if (topped) host.consumePendingScroll();
        else host.applyPendingScroll(scroll);
        if (savedStoreScrollY > 0) {
            scroll.post(() -> scroll.scrollTo(0, savedStoreScrollY));
        }
    }

    private static void build(MainActivity host, LinearLayout box, Runnable refresh, Runnable dismissDialog) {
        box.removeAllViews();
        if (openSection == null) {
            buildSectionList(host, box, refresh, dismissDialog);
            return;
        }
        // secao aberta: so as opcoes; voltar e pelo gesto nativo
        switch (openSection) {
            case "ui":
            case "modo": // atalho antigo
                buildUiMode(host, box, refresh);
                break;
            case "geracao-ia":
                box.addView(sectionTitle(host, "✨ Geração por IA"));
                addAiBackgroundSection(host, box, refresh, dismissDialog);
                addBlurBar(host, box);
                break;
            case "fundo":
                box.addView(sectionTitle(host, "🖼️ Imagem de fundo"));
                addBackgroundImageControls(host, box, refresh,
                        dismissDialog);
                break;
            case "tamanho-icones":
                buildVisualTuning(host, box, refresh);
                break;
            case "botoes":
                buildButtonStyles(host, box, refresh);
                break;
            case "velocidade":
                buildMotionSpeeds(host, box, refresh);
                break;
            default:
                if (openSection.startsWith("dim-")) {
                    int d = Integer.parseInt(openSection.substring(4));
                    if (d < 0 || d >= DIMENSIONS.length) {
                        openSection = null;
                        buildSectionList(host, box, refresh, dismissDialog);
                        break;
                    }
                    buildDimension(host, box, refresh, dismissDialog, d);
                    if (d == 1) {
                        box.addView(host.text("Embutidas são livres (OFL 1.1).",
                                12.0f, Ui.TEXT_DIM, false));
                    }
                } else {
                    // seção antiga removida (cores/forma/etc.):
                    // cai na lista, sem quebrar atalho salvo
                    openSection = null;
                    buildSectionList(host, box, refresh, dismissDialog);
                }
                break;
        }
    }

    /** Lista reduzida da loja: um botao por funcao, com o valor
     *  atual; tocar abre so aquela secao. */
    /** Temas separados, uma escolha ativa por vez, sem
     *  mesclar: Bases de interface, Temas do Victor (o
     *  gradiente compõe o layout inteiro) e Tema de imagem
     *  (a imagem ambienta tudo). Tocar aplica na hora, ✓ só
     *  na escolha ativa. */
    private static void buildUiMode(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Runnable apply = () -> {
            host.applySavedTheme();
            host.refreshFloatingThemeSurfaces();
            host.render();
            refresh.run();
        };
        box.addView(sectionTitle(host, "Bases de interface"));
        box.addView(host.text(
                "Cada base na escala monocromática dela. "
                        + "Tocar aplica na hora no app inteiro.",
                12.5f, Ui.TEXT_DIM, false));
        String[] descs = {
            "Fundo escuro profundo, luz neon laranja, "
                    + "rosa, roxo, azul e turquesa; "
                    + "botões neon acesos",
            "Céu azul-gelo, sol lilás, rosa-pêssego e "
                    + "laranja suave, neve rosada; "
                    + "botões gelatina pastel",
            "Preto puro, linhas neon magenta, ciano e "
                    + "laranja; botões neon acesos"};
        for (int i = 0; i < 3; i++) {
            final int mode = i;
            boolean selected = Appearance.themeSource
                    == UiPalette.SOURCE_BASE
                    && Appearance.uiMode == i;
            UiPalette.Palette pal = UiPalette.palette(mode, null);
            box.addView(previewCard(host,
                    (selected ? "✓ " : "") + UI_NAMES[i],
                    descs[i], pal, selected, v -> {
                        Appearance.setBaseUi(host, mode);
                        apply.run();
                    }));
        }
        box.addView(sectionTitle(host,
                "Fundos extras do tema claro"));
        box.addView(host.text(
                "Duas imagens instaladas para o tema claro. "
                        + "Tocar aplica; ajuste a intensidade "
                        + "do blur logo abaixo.",
                12.5f, Ui.TEXT_DIM, false));
        for (int i = 0; i < LightBackgrounds.count(); i++) {
            final int index = i;
            Button bgBtn = host.bigButton(
                    "🖼️  " + LightBackgrounds.NAMES[i], false);
            android.graphics.Bitmap preview =
                    LightBackgrounds.preview(host, i);
            if (preview != null) {
                android.graphics.drawable.BitmapDrawable bd =
                        new android.graphics.drawable
                                .BitmapDrawable(
                                        host.getResources(),
                                        preview);
                bgBtn.setBackground(bd);
                bgBtn.setTextColor(0xFF10202E);
            }
            LinearLayout.LayoutParams bgLp =
                    new LinearLayout.LayoutParams(-1,
                            host.dp(96));
            bgLp.topMargin = host.dp(8);
            bgBtn.setLayoutParams(bgLp);
            bgBtn.setOnClickListener(v ->
                    LightBackgrounds.apply(host, index,
                            refresh));
            box.addView(bgBtn);
        }
        addBlurBar(host, box);
        box.addView(sectionTitle(host, "Temas do Victor"));
        box.addView(host.text(
                "Seus gradientes compondo o layout inteiro na "
                        + "colorimetria deles. Tocar aplica na hora.",
                12.5f, Ui.TEXT_DIM, false));
        for (int i = 0; i < VictorGradients.count(); i++) {
            final int index = i;
            VictorGradients.Gradient g = VictorGradients.get(i);
            boolean selected = Appearance.themeSource
                    == UiPalette.SOURCE_VICTOR
                    && Appearance.victorGradient == i;
            UiPalette.Palette pal = UiPalette.gradientPalette(i);
            box.addView(gradientCard(host,
                    (selected ? "✓ " : "") + g.name,
                    g, pal, selected, v -> {
                        Appearance.setVictorTheme(host, index);
                        apply.run();
                    }));
        }
        box.addView(sectionTitle(host, "Tema do usuário"));
        box.addView(host.text(
                "O papel de fundo que você selecionar vira "
                        + "o tema: o app baseia as cores dele "
                        + "nas cores do wallpaper, tudo "
                        + "ambientado. Galeria, Geração por IA, "
                        + "pré-instaladas, internet ou pastas.",
                12.5f, Ui.TEXT_DIM, false));
        boolean imageSelected = Appearance.themeSource
                == UiPalette.SOURCE_IMAGE;
        UiPalette.Palette imagePal = UiPalette.palette(
                UiPalette.UI_IMAGEM_FUNDO, savedDerivedColors(host));
        box.addView(previewCard(host,
                (imageSelected ? "✓ " : "") + "Tema do usuário",
                host.themePhotoActive
                        ? "App inteiro ambientado no seu wallpaper"
                        : "Escolha um wallpaper em Fundo da tela "
                                + "ou Geração por IA p/ ativar",
                imagePal, imageSelected, v -> {
                    Appearance.setImageTheme(host);
                    ThemePhotoController
                            .ensureDerivedColors(host, refresh);
                    apply.run();
                }));
        // tema a partir de imagem da galeria, junto da troca
        Button galleryTheme = host.bigButton(
                "🖼️  Tema a partir de imagem da galeria", false);
        galleryTheme.setOnClickListener(v ->
                ThemePhotoController.pickBackgroundImage(host));
        box.addView(galleryTheme);
        box.addView(host.text(
                "As cores vêm da foto; a foto não vira fundo "
                        + "das janelas. Desfoque e opacidade "
                        + "dela de 0 a 100% abaixo.",
                12.5f, Ui.TEXT_DIM, false));
        addBlurBar(host, box);
        addOpacityBar(host, box);
        // borda circular da foto de perfil: ate 40 cores
        box.addView(sectionTitle(host,
                "Borda da foto de perfil"));
        box.addView(host.text(
                "Cor do anel ao redor da sua foto no perfil "
                        + "e no rodapé. Automático segue o tema.",
                12.5f, Ui.TEXT_DIM, false));
        Button autoBorder = host.chip(
                (Appearance.profileBorderColor == 0 ? "✓ " : "")
                        + "Automático (tema)",
                Appearance.profileBorderColor == 0);
        autoBorder.setOnClickListener(v -> {
            Appearance.profileBorderColor = 0;
            Appearance.save(host);
            apply.run();
        });
        box.addView(autoBorder);
        for (int rowI = 0; rowI < 5; rowI++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setPadding(0, host.dp(6), 0, 0);
            for (int colI = 0; colI < 8; colI++) {
                int idx = rowI * 8 + colI;
                float[] hsv = {idx * 9.0f, 0.85f,
                        rowI % 2 == 0 ? 0.95f : 0.75f};
                final int color =
                        android.graphics.Color.HSVToColor(hsv);
                View swatch = new View(host);
                android.graphics.drawable.GradientDrawable gd =
                        new android.graphics.drawable
                                .GradientDrawable();
                gd.setShape(android.graphics.drawable
                        .GradientDrawable.OVAL);
                gd.setColor(color);
                if (Appearance.profileBorderColor == color) {
                    gd.setStroke(host.dp(3), Ui.TEXT);
                }
                swatch.setBackground(gd);
                swatch.setClickable(true);
                swatch.setContentDescription(
                        "Cor de borda " + (idx + 1));
                swatch.setOnClickListener(v -> {
                    Appearance.profileBorderColor = color;
                    Appearance.save(host);
                    apply.run();
                });
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(
                                host.dp(36), host.dp(36), 1.0f);
                lp.leftMargin = host.dp(3);
                lp.rightMargin = host.dp(3);
                row.addView(swatch, lp);
            }
            box.addView(row);
        }
    }

    /** Opacidade da foto do tema do usuario, 0 a 100%. */
    private static void addOpacityBar(MainActivity host,
            LinearLayout box) {
        final android.widget.TextView label = host.text(
                "Opacidade da foto: "
                        + Appearance.themePhotoOpacity + "%",
                14.0f, Ui.TEXT, true);
        label.setPadding(0, host.dp(14), 0, host.dp(2));
        box.addView(label);
        android.widget.SeekBar bar =
                new android.widget.SeekBar(host);
        bar.setMax(100);
        bar.setProgress(Appearance.themePhotoOpacity);
        bar.setOnSeekBarChangeListener(
                new android.widget.SeekBar
                        .OnSeekBarChangeListener() {
            @Override public void onProgressChanged(
                    android.widget.SeekBar sb, int prog,
                    boolean user) {
                label.setText("Opacidade da foto: "
                        + prog + "%");
                if (user) {
                    Appearance.themePhotoOpacity = prog;
                    if (host.themePhotoView != null) {
                        host.themePhotoView.setAlpha(
                                prog / 100f);
                    }
                }
            }
            @Override public void onStartTrackingTouch(
                    android.widget.SeekBar sb) { }
            @Override public void onStopTrackingTouch(
                    android.widget.SeekBar sb) {
                Appearance.save(host);
            }
        });
        box.addView(bar);
    }

    /** Cores derivadas salvas da imagem de fundo, p/ prévia
     *  ambientada de verdade; null sem imagem (cai Estilo A). */
    private static int[] savedDerivedColors(MainActivity host) {
        if (!host.themePhotoActive) return null;
        android.content.SharedPreferences prefs = host
                .getSharedPreferences("victorcria",
                        android.content.Context.MODE_PRIVATE);
        try {
            String bg = prefs.getString("theme_bg", null);
            String surface = prefs.getString("theme_surface", null);
            String accent = prefs.getString("theme_accent", null);
            if (bg == null || surface == null || accent == null) {
                return null;
            }
            return new int[]{
                    android.graphics.Color.parseColor(bg),
                    android.graphics.Color.parseColor(surface),
                    android.graphics.Color.parseColor(accent)};
        } catch (Exception e) {
            return null;
        }
    }

    /** Cartão de prévia de UI: escala monocromática real da
     *  base (fundo, superfície, degrau), sem tinta do
     *  gradiente; acento só na borda do selecionado. */
    private static View previewCard(MainActivity host, String title,
            String desc, UiPalette.Palette pal, boolean selected,
            View.OnClickListener click) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setPadding(host.dp(16), host.dp(14),
                host.dp(16), host.dp(14));
        android.graphics.drawable.GradientDrawable bg =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable
                                .Orientation.TOP_BOTTOM,
                        new int[]{pal.bg, pal.surface,
                                pal.surfaceAlt, pal.bg});
        bg.setCornerRadius(host.dp(Design.CARD_LARGE_DP));
        bg.setStroke(host.dp(1), ColorUtil.withAlpha(
                selected ? pal.accent : pal.border,
                selected ? 220 : 160));
        card.setBackground(bg);
        card.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        TextView t = host.text(title, 17.0f, pal.text, true);
        t.setTextColor(pal.text);
        card.addView(t);
        TextView d = host.text(desc, 12.5f, pal.textDim, false);
        d.setTextColor(pal.textDim);
        card.addView(d);
        LinearLayout chips = new LinearLayout(host);
        chips.setOrientation(0);
        chips.setPadding(0, host.dp(10), 0, 0);
        for (int c : new int[]{pal.surface, pal.surfaceAlt,
                pal.glowA, pal.glowB}) {
            View chip = new View(host);
            android.graphics.drawable.GradientDrawable cg =
                    new android.graphics.drawable.GradientDrawable();
            cg.setColor(ColorUtil.withAlpha(c, 225));
            cg.setCornerRadius(host.dp(14));
            cg.setStroke(host.dp(1),
                    ColorUtil.withAlpha(pal.border, 160));
            chip.setBackground(cg);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(host.dp(52), host.dp(32));
            lp.rightMargin = host.dp(8);
            chips.addView(chip, lp);
        }
        card.addView(chips);
        card.setClickable(true);
        card.setOnClickListener(click);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = host.dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    /** Cartão de prévia de gradiente do Victor: topo vivo →
     *  centro calmo → base viva, nome e ✓ no ativo. */
    private static View gradientCard(MainActivity host, String title,
            VictorGradients.Gradient g, UiPalette.Palette pal,
            boolean selected, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setPadding(host.dp(16), host.dp(14),
                host.dp(16), host.dp(14));
        android.graphics.drawable.GradientDrawable bg =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable
                                .Orientation.TOP_BOTTOM,
                        new int[]{g.topA, g.topB, g.center,
                                g.baseA, g.baseB});
        bg.setCornerRadius(host.dp(Design.CARD_LARGE_DP));
        bg.setStroke(host.dp(1), ColorUtil.withAlpha(
                selected ? 0xFFFFFFFF : 0xFFFFFFFF,
                selected ? 230 : 110));
        card.setBackground(bg);
        card.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        // nome sobre o centro calmo: tinta compensada da paleta
        TextView t = host.text(title, 17.0f, 0xFFFFFFFF, true);
        t.setTextColor(UiPalette.inkOn(g.center));
        t.setPadding(0, host.dp(18), 0, host.dp(18));
        card.addView(t);
        card.setClickable(true);
        card.setOnClickListener(click);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = host.dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    private static void buildSectionList(MainActivity host, LinearLayout box,
                                         Runnable refresh, Runnable dismissDialog) {
        box.addView(host.text("Loja de temas", 24.0f, Ui.TEXT, true));
        box.addView(host.text("Toque numa função. Vale na hora.",
                12.5f, Ui.TEXT_DIM, false));
        addSectionButton(host, box, refresh, "🎨 Temas",
                Appearance.themeSource == UiPalette.SOURCE_VICTOR
                        ? VictorGradients.get(
                                Appearance.victorGradient).name
                        : Appearance.themeSource
                                == UiPalette.SOURCE_IMAGE
                                ? "Tema do usuário"
                                : UI_NAMES[Appearance.uiMode],
                "ui");
        addSectionButton(host, box, refresh, "🖼️ Fundo da tela",
                host.themePhotoActive ? "imagem em uso" : "sem imagem",
                "fundo");
        String applied = InstalledAiBackgrounds.appliedId(host);
        String aiSummary = InstalledAiBackgrounds.items(host).size()
                + " fundos";
        for (InstalledAiBackgrounds.Item it
                : InstalledAiBackgrounds.items(host)) {
            if (it.id.equals(applied) && host.themePhotoActive) {
                aiSummary = it.name + " em uso";
                break;
            }
        }
        addSectionButton(host, box, refresh, "✨ Geração por IA",
                aiSummary, "geracao-ia");
        for (int d = 0; d < DIMENSIONS.length; d++) {
            String summary = d == 0
                    ? (!Appearance.installedIconPackId.isEmpty()
                            ? "pacote de ícones em uso"
                            : DIMENSIONS[d][1])
                    : d == 1
                    ? (!Appearance.installedFontId.isEmpty()
                            ? "fonte instalada em uso"
                            : DIMENSIONS[d][Appearance.font + 1])
                    : d == 2
                    ? DIMENSIONS[d][Appearance.folder + 1]
                    : DIMENSIONS[d][Appearance.transition + 1];
            addSectionButton(host, box, refresh, DIMENSIONS[d][0], summary,
                    "dim-" + d);
        }
        addSectionButton(host, box, refresh,
                "🔘 Estilos de botões",
                ButtonStyle.STYLE_NAMES[Appearance.buttonStyle]
                        + " · " + ButtonStyle.SHAPE_NAMES[
                                Appearance.buttonShape],
                "botoes");
        addSectionButton(host, box, refresh,
                "🎚️ Tamanho dos ícones",
                "menu " + Appearance.navIconPercent
                        + "% · abas " + Appearance.tabIconPercent + "%",
                "tamanho-icones");
        addSectionButton(host, box, refresh,
                "⏱️ Velocidade das animações",
                "geral " + speedLabel(Motion.CAT_GERAL)
                        + " · janelas " + speedLabel(Motion.CAT_JANELAS)
                        + " · abas " + speedLabel(Motion.CAT_TELAS)
                        + " · imagens " + speedLabel(Motion.CAT_IMAGEM)
                        + " · prancheta "
                        + speedLabel(Motion.CAT_PRANCHETA),
                "velocidade");
    }

    private static void addSectionButton(MainActivity host, LinearLayout box,
                                         Runnable refresh, String title,
                                         String summary, String section) {
        Button b = host.bigButton(title
                + (summary == null || summary.isEmpty() ? "" : " · " + summary)
                + "  ›", false);
        UiChrome.textRowStyle(b, false); // lista de textos, sem pilula
        b.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        b.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        // altura livre: na coluna da direita o nome + valor
        // atual quebra em linhas sem cortar
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = host.dp(8);
        b.setLayoutParams(lp);
        b.setContentDescription(host.accessibilityOn()
                ? "Abrir seção " + title : null);
        b.setOnClickListener(v -> {
            openSection = section;
            storeScrollToTop = true;
            refresh.run();
        });
        box.addView(b);
    }


    /** Estilos de botões (2026-12-26): ícone direto no
     *  botão, sem tile — Atual, Vidro claro, Neon escuro e
     *  Pastel do tema claro. GRÁFICO de exemplos na parte
     *  SUPERIOR respondendo em tempo real, sem atraso e
     *  sem animação: cada movimento dos controles de
     *  largura, altura, transparência e tamanho do ícone
     *  redesenha só os exemplos na hora (nada de reconstruir
     *  a tela nem animação pesada/dura/fora de sincronismo);
     *  ao soltar, vale no app inteiro. */
    private static void buildButtonStyles(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(sectionTitle(host, "🔘 Estilos de botões"));
        box.addView(host.text(
                "Ícone direto no botão, sem tile atrás. "
                        + "O gráfico abaixo responde na hora; "
                        + "vale em todas as telas e menus.",
                12.5f, Ui.TEXT_DIM, false));
        Runnable apply = () -> {
            host.applySavedTheme();
            host.refreshFloatingThemeSurfaces();
            host.render();
            refresh.run();
        };
        // ---- gráfico de exemplos (topo, tempo real) ----
        final String[] samples = {"🗂️  Pastas", "🖼️  Imagens",
                "🌈  Cores", "🎓  Aulas"};
        final Button[] cells = new Button[samples.length];
        LinearLayout preview = new LinearLayout(host);
        preview.setOrientation(0);
        preview.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        preview.setPadding(0, host.dp(14), 0, host.dp(6));
        for (int i = 0; i < samples.length; i++) {
            Button b = host.bigButton(samples[i], false);
            b.setTextSize(12.5f);
            b.setClickable(false);
            cells[i] = b;
            preview.addView(b);
        }
        box.addView(preview);
        LinearLayout previewRow = new LinearLayout(host);
        previewRow.setOrientation(0);
        previewRow.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        final Button sampleBig = host.bigButton("⬇  Baixar", true);
        final Button sampleChip = host.chip("✓  Confirmar", false);
        sampleBig.setClickable(false);
        sampleChip.setClickable(false);
        previewRow.addView(sampleBig,
                new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams chipLp =
                new LinearLayout.LayoutParams(-2, -2);
        chipLp.leftMargin = host.dp(Design.ROW_GAP_DP);
        previewRow.addView(sampleChip, chipLp);
        box.addView(previewRow);
        // redesenha SÓ os exemplos, direto, sem animação:
        // sincronizado com o dedo em cada movimento
        final Runnable updatePreview = () -> {
            int baseCell = 76;
            int cellW = ButtonStyle.cellWidthDp(baseCell,
                    Appearance.buttonSizePercent,
                    Appearance.buttonWidthPercent, 10000);
            int cellH = ButtonStyle.cellHeightDp(baseCell,
                    Appearance.buttonSizePercent,
                    Appearance.buttonWidthPercent,
                    Appearance.buttonHeightPercent);
            for (int i = 0; i < samples.length; i++) {
                UiChrome.styleFunctionCell(host, cells[i],
                        samples[i], false);
                cells[i].setTextSize(12.5f);
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(
                                host.dp(cellW), host.dp(cellH));
                lp.rightMargin = host.dp(Design.WINDOW_GAP_DP);
                cells[i].setLayoutParams(lp);
            }
            sampleBig.setBackground(UiChrome.buttonBg(
                    "⬇  Baixar", 18, true, false));
            sampleChip.setBackground(UiChrome.buttonBg(
                    "✓  Confirmar", 20, false, false));
            UiChrome.applyAppIcon(host, sampleBig, "⬇  Baixar",
                    Design.iconBaseDp(true, false, true), 0);
            UiChrome.applyAppIcon(host, sampleChip,
                    "✓  Confirmar",
                    Design.iconBaseDp(false, false, false), 0);
            preview.requestLayout();
            previewRow.requestLayout();
        };
        updatePreview.run();

        box.addView(host.text("Estilo", 14.0f, Ui.TEXT, true));
        for (int i = 0; i < ButtonStyle.STYLE_NAMES.length; i++) {
            if (i == ButtonStyle.NEON_ESCURO) continue; // sem neon
            final int value = i;
            boolean selected = Appearance.buttonStyle == i;
            Button chip = host.chip((selected ? "✓ " : "")
                    + ButtonStyle.STYLE_NAMES[i], selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.PAGE_PAD_DP),
                    host.dp(10), host.dp(Design.PAGE_PAD_DP),
                    host.dp(10));
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = host.dp(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                Appearance.setButtonStyle(host, value);
                apply.run();
            });
            box.addView(chip);
        }
        box.addView(host.text("Forma", 14.0f, Ui.TEXT, true));
        for (int i = 0; i < ButtonStyle.SHAPE_NAMES.length; i++) {
            final int value = i;
            boolean selected = Appearance.buttonShape == i;
            Button chip = host.chip((selected ? "✓ " : "")
                    + ButtonStyle.SHAPE_NAMES[i], selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.PAGE_PAD_DP),
                    host.dp(10), host.dp(Design.PAGE_PAD_DP),
                    host.dp(10));
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = host.dp(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                Appearance.setButtonShape(host, value);
                apply.run();
            });
            box.addView(chip);
        }
        // controles com gráfico: largura, altura,
        // transparência, tamanho do ícone (+ tamanho geral)
        addButtonSlider(host, box, "Largura do botão",
                ButtonStyle.WIDTH_MIN, ButtonStyle.WIDTH_MAX,
                Appearance.buttonWidthPercent,
                v -> Appearance.buttonWidthPercent =
                        ButtonStyle.clampWidth(v),
                updatePreview, apply);
        addButtonSlider(host, box, "Altura do botão",
                ButtonStyle.HEIGHT_MIN, ButtonStyle.HEIGHT_MAX,
                Appearance.buttonHeightPercent,
                v -> Appearance.buttonHeightPercent =
                        ButtonStyle.clampHeight(v),
                updatePreview, apply);
        addButtonSlider(host, box, "Transparência do botão",
                ButtonStyle.TRANSPARENCY_MIN,
                ButtonStyle.TRANSPARENCY_MAX,
                Appearance.buttonTransparencyPercent,
                v -> Appearance.buttonTransparencyPercent =
                        ButtonStyle.clampTransparency(v),
                updatePreview, apply);
        addButtonSlider(host, box, "Tamanho do ícone no botão",
                ButtonStyle.ICON_MIN, ButtonStyle.ICON_MAX,
                Appearance.buttonIconPercent,
                v -> Appearance.buttonIconPercent =
                        ButtonStyle.clampIcon(v),
                updatePreview, apply);
        addButtonSlider(host, box, "Tamanho dos botões",
                ButtonStyle.SIZE_MIN, ButtonStyle.SIZE_MAX,
                Appearance.buttonSizePercent,
                v -> Appearance.buttonSizePercent =
                        ButtonStyle.clampSize(v),
                updatePreview, apply);
        Button reset = host.bigButton(
                "Voltar ao padrão", false);
        LinearLayout.LayoutParams resetLp =
                new LinearLayout.LayoutParams(-1, -2);
        resetLp.topMargin = host.dp(14);
        reset.setLayoutParams(resetLp);
        reset.setOnClickListener(v -> {
            Appearance.setButtonShape(host,
                    ButtonStyle.SHAPE_SQUARE);
            Appearance.setButtonSizePercent(host,
                    ButtonStyle.SIZE_DEFAULT);
            Appearance.setButtonWidthPercent(host,
                    ButtonStyle.WIDTH_DEFAULT);
            Appearance.setButtonHeightPercent(host,
                    ButtonStyle.HEIGHT_DEFAULT);
            Appearance.setButtonTransparencyPercent(host,
                    ButtonStyle.TRANSPARENCY_DEFAULT);
            Appearance.setButtonIconPercent(host,
                    ButtonStyle.ICON_DEFAULT);
            apply.run();
        });
        box.addView(reset);
    }

    /** Controle com gráfico: mover atualiza o valor em
     *  memória e o exemplo do topo na mesma hora, sem
     *  animação nem reconstrução; soltar salva e aplica
     *  no app inteiro. */
    private static void addButtonSlider(MainActivity host,
            LinearLayout box, String title, int min, int max,
            int current,
            java.util.function.IntConsumer setter,
            Runnable updatePreview, Runnable apply) {
        final TextView label = host.text(
                title + ": " + current + "%",
                14.0f, Ui.TEXT, true);
        label.setPadding(0, host.dp(12), 0, host.dp(2));
        box.addView(label);
        android.widget.SeekBar bar =
                new android.widget.SeekBar(host);
        bar.setMax(max - min);
        bar.setProgress(current - min);
        bar.setContentDescription(title);
        final boolean[] tracking = {false};
        bar.setOnSeekBarChangeListener(
                new android.widget.SeekBar
                        .OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            android.widget.SeekBar seekBar,
                            int progress, boolean fromUser) {
                        int value = min + progress;
                        label.setText(title + ": " + value + "%");
                        if (!fromUser) return;
                        setter.accept(value);
                        updatePreview.run();
                        if (!tracking[0]) {
                            // acessibilidade/teclado: salva e
                            // aplica sem esperar arrasto
                            Appearance.save(host);
                            bar.postDelayed(apply, 350);
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(
                            android.widget.SeekBar seekBar) {
                        tracking[0] = true;
                    }

                    @Override
                    public void onStopTrackingTouch(
                            android.widget.SeekBar seekBar) {
                        tracking[0] = false;
                        Appearance.save(host);
                        apply.run();
                    }
                });
        box.addView(bar, new LinearLayout.LayoutParams(
                -1, host.touchDp(44)));
    }

    /** Tamanho dos icones: menu e abas/menus separados.
     *  Saturacao da interface removida (paleta fixa viva). */
    /** Rótulo da velocidade escolhida numa categoria. */
    private static String speedLabel(int category) {
        int percent = Motion.speedPercent(category);
        for (int i = 0; i < Motion.SPEED_OPTIONS.length; i++) {
            if (Motion.SPEED_OPTIONS[i] == percent) {
                return Motion.SPEED_LABELS[i];
            }
        }
        return "1×";
    }

    /** Velocidade das animações (Loja): geral + janelas/
     *  popups, abas/tela inicial, imagens e prancheta.
     *  Tocar aplica na hora no app inteiro pelo mecanismo
     *  compartilhado (Motion) e persiste; a prévia abaixo
     *  de cada grupo anda na velocidade escolhida. */
    private static void buildMotionSpeeds(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(sectionTitle(host,
                "⏱️ Velocidade das animações"));
        box.addView(host.text(
                "Vale na hora no app inteiro. 1× é o ritmo de "
                        + "sempre; a geral multiplica as outras.",
                12.5f, Ui.TEXT_DIM, false));
        String[] labels = new String[Motion.SPEED_OPTIONS.length];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = Motion.SPEED_LABELS[i] + " "
                    + Motion.SPEED_NAMES[i];
        }
        for (int c = 0; c < Motion.CAT_COUNT; c++) {
            final int category = c;
            TextView title = host.text(Motion.CAT_NAMES[c]
                    + " · " + speedLabel(c),
                    14.0f, Ui.TEXT, true);
            title.setPadding(0, host.dp(14), 0, 0);
            box.addView(title);
            box.addView(host.text(Motion.CAT_DESCS[c],
                    12.5f, Ui.TEXT_DIM, false));
            int selected = 2;
            for (int i = 0; i < Motion.SPEED_OPTIONS.length; i++) {
                if (Motion.SPEED_OPTIONS[i]
                        == Motion.speedPercent(c)) {
                    selected = i;
                }
            }
            box.addView(host.chipsRow(labels, selected, index -> {
                Appearance.setMotionSpeed(host, category,
                        Motion.SPEED_OPTIONS[index]);
                refresh.run();
                // prévia na hora, na velocidade nova da
                // categoria: a seção entra de novo no ritmo
                // escolhido, sem reconstruir a tela
                box.post(() -> TransitionAnim.applyEnter(host,
                        box, 1, true, category));
            }));
        }
        Button reset = host.bigButton(
                "Voltar tudo para 1×", false);
        LinearLayout.LayoutParams resetLp =
                new LinearLayout.LayoutParams(-1, -2);
        resetLp.topMargin = host.dp(16);
        reset.setLayoutParams(resetLp);
        reset.setOnClickListener(v -> {
            for (int c = 0; c < Motion.CAT_COUNT; c++) {
                Appearance.setMotionSpeed(host, c, 100);
            }
            refresh.run();
        });
        box.addView(reset);
    }

    private static void buildVisualTuning(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(host.text("Tamanho dos ícones",
                17.0f, Ui.TEXT, true));
        box.addView(host.text(
                "Arraste: vale na hora no app inteiro. Cada "
                        + "ajuste é separado; imagens e PDF "
                        + "ficam fiéis.",
                12.5f, Ui.TEXT_DIM, false));
        final int[] draft = {
                Appearance.navIconPercent,
                Appearance.tabIconPercent};
        final Runnable[] applyLive = new Runnable[1];
        applyLive[0] = () -> {
            Appearance.setNavIconPercent(host, draft[0]);
            Appearance.setTabIconPercent(host, draft[1]);
            host.applySavedTheme();
            host.refreshFloatingThemeSurfaces();
        };
        addTuningSlider(host, box, "Ícones do menu",
                VisualTuning.ICON_MIN_PERCENT,
                VisualTuning.ICON_MAX_PERCENT, 0, draft,
                applyLive[0], refresh);
        addTuningSlider(host, box, "Ícones das abas e menus",
                VisualTuning.ICON_MIN_PERCENT,
                VisualTuning.ICON_MAX_PERCENT, 1, draft,
                applyLive[0], refresh);

        Button reset = host.bigButton(
                "Voltar ao padrão", false);
        LinearLayout.LayoutParams resetLp =
                new LinearLayout.LayoutParams(-1, -2);
        resetLp.topMargin = host.dp(14);
        reset.setLayoutParams(resetLp);
        reset.setOnClickListener(v -> {
            draft[0] = VisualTuning.ICON_DEFAULT_PERCENT;
            draft[1] = VisualTuning.ICON_DEFAULT_PERCENT;
            applyLive[0].run();
            host.render();
        });
        box.addView(reset);
    }

    private static void addTuningSlider(MainActivity host,
            LinearLayout box, String title, int min, int max,
            int index, int[] draft,
            Runnable applyLive, Runnable refresh) {
        final TextView label = host.text(
                title + ": " + draft[index] + "%",
                14.0f, Ui.TEXT, true);
        label.setPadding(0, host.dp(12), 0, host.dp(2));
        box.addView(label);
        android.widget.SeekBar bar =
                new android.widget.SeekBar(host);
        bar.setMax(max - min);
        bar.setProgress(draft[index] - min);
        bar.setContentDescription(title);
        final boolean[] tracking = {false};
        bar.setOnSeekBarChangeListener(
                new android.widget.SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            android.widget.SeekBar seekBar,
                            int progress, boolean fromUser) {
                        draft[index] = min + progress;
                        label.setText(title + ": "
                                + draft[index] + "%");
                        // sem previa: o app inteiro e a
                        // simulacao; aplica ao soltar (e por
                        // acessibilidade, logo abaixo)
                        if (fromUser && !tracking[0]) {
                            // ajuste por acessibilidade/teclado:
                            // aplica e redesenha em seguida
                            applyLive.run();
                            bar.postDelayed(host::render, 350);
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(
                            android.widget.SeekBar seekBar) {
                        tracking[0] = true;
                    }

                    @Override
                    public void onStopTrackingTouch(
                            android.widget.SeekBar seekBar) {
                        tracking[0] = false;
                        // soltou: vale no app inteiro, na
                        // mesma seção e posição
                        applyLive.run();
                        host.render();
                    }
                });
        box.addView(bar, new LinearLayout.LayoutParams(
                -1, host.touchDp(44)));
    }




    private static void buildDimension(MainActivity host, LinearLayout box,
                                       Runnable refresh, Runnable dismissDialog,
                                       int d) {
        box.addView(sectionTitle(host, DIMENSIONS[d][0]));
        if (d == 0) {
            // ícones: pré-instalado gerado por modo + pacotes
            box.addView(host.text("Pré-instalado gerado por modo. Pacotes instalados continuam abaixo.",
                    12.0f, Ui.TEXT_DIM, false));
            addInstalledIconPacks(host, box, refresh, dismissDialog);
            return;
        }
        if (d >= 2) {
            // pastas (2) e transição de telas (3), restauradas:
            // chips na linguagem de vidro atual, ✓ no ativo,
            // vale na hora e salva na chave antiga dele
            if (d == 2) {
                box.addView(host.text(
                        "Panorâmicas: 4 fotos em faixa mescladas "
                                + "por gradiente. Vale em qualquer tema.",
                        12.0f, Ui.TEXT_DIM, false));
            } else {
                box.addView(host.text(
                        "Vale em trocas de tela/aba, menus e diálogos. "
                                + "Tocar mostra a transição aqui mesmo.",
                        12.0f, Ui.TEXT_DIM, false));
            }
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(1);
            int current = d == 2 ? Appearance.folder
                    : Appearance.transition;
            for (int o = 1; o < DIMENSIONS[d].length; o++) {
                final int value = o - 1;
                boolean selected = current == value;
                Button chip = host.chip(
                        (selected ? "✓ " : "") + DIMENSIONS[d][o],
                        selected);
                chip.setGravity(android.view.Gravity.START
                        | android.view.Gravity.CENTER_VERTICAL);
                chip.setPadding(host.dp(Design.PAGE_PAD_DP),
                        host.dp(10), host.dp(Design.PAGE_PAD_DP),
                        host.dp(10));
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = host.dp(6);
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    if (d == 2) {
                        if (Appearance.folder == value) return;
                        Appearance.setFolder(host, value);
                        host.render();
                        refresh.run();
                    } else {
                        Appearance.setTransition(host, value);
                        host.render();
                        refresh.run();
                        // prévia na hora, na transição escolhida
                        TransitionAnim.applyEnter(host, box, 1, true,
                        Motion.CAT_TELAS);
                    }
                });
                row.addView(chip);
            }
            box.addView(row);
            return;
        }
        // fonte: 10 opções (sistema + embutidas) + instaladas
        // + botão "+ fontes" religado (instalar de verdade)
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(1);
        for (int o = 1; o < DIMENSIONS[d].length; o++) {
            final int value = o - 1;
            boolean selected = Appearance.font == value
                    && Appearance.installedFontId.isEmpty();
            Button chip = host.chip(
                    (selected ? "✓ " : "") + DIMENSIONS[d][o], selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10),
                    host.dp(Design.PAGE_PAD_DP), host.dp(10));
            int saved = Appearance.font;
            String savedInstalled = Appearance.installedFontId;
            try {
                Appearance.font = value;
                Appearance.installedFontId = "";
                chip.setTypeface(Appearance.typeface(false));
            } finally {
                Appearance.font = saved;
                Appearance.installedFontId = savedInstalled;
            }
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = host.dp(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (Appearance.font == value
                        && Appearance.installedFontId.isEmpty()) return;
                Appearance.font = value;
                Appearance.installedFontId = "";
                Appearance.save(host);
                host.render();
                refresh.run();
            });
            row.addView(chip);
        }
        box.addView(row);
        addInstalledFonts(host, box, refresh);
        addMoreThemesButton(host, box, refresh, dismissDialog);
    }

    /** Botão de ação "+ fontes": instalar do celular ou buscar online. */
    private static void addMoreThemesButton(MainActivity host, LinearLayout box,
                                            Runnable refresh, Runnable dismissDialog) {
        Button more = host.chip("+ fontes", false);
        more.setGravity(android.view.Gravity.CENTER);
        more.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = host.dp(14);
        more.setLayoutParams(lp);
        more.setContentDescription(host.accessibilityOn()
                ? "Adicionar temas e fontes: instalar do celular ou buscar online" : null);
        more.setOnClickListener(v -> host.themedDialog()
                .setTitle("+ fontes")
                .setItems(new String[]{
                        "Colar link de site de fontes 🔍",
                        "Instalar do celular (.ttf/.otf/.zip)",
                        "Abrir Google Fonts"},
                        (d, w) -> {
                            if (w == 0) {
                                showFontLinkSearch(host, dismissDialog);
                            } else if (w == 1) {
                                dismissDialog.run();
                                pickThemeFile(host);
                            } else {
                                dismissDialog.run();
                                SocialBrowser.openSocialUrl(host,
                                        "Google Fonts",
                                        InstalledThemes.GOOGLE_FONTS_URL);
                            }
                        })
                .setNegativeButton("Cancelar", null)
                .show());
        box.addView(more);
        box.addView(host.text("Entram no backup. Use material livre.", 12.0f, Ui.TEXT_DIM, false));
    }


    /** Colar link de site de fontes + botão de pesquisa: baixa
     *  e instala pelo próprio app, com validação. */
    private static void showFontLinkSearch(MainActivity host,
                                           Runnable dismissDialog) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.addView(host.text("Cole o link da fonte (.ttf/.otf/.zip).", 12.5f, Ui.TEXT_DIM, false));
        android.widget.EditText input =
                new android.widget.EditText(host);
        input.setHint("https://…");
        input.setSingleLine(true);
        input.setTextSize(15f);
        box.addView(input);
        AlertDialog[] holder = new AlertDialog[1];
        Button search = host.bigButton("🔍 Buscar fontes", true);
        search.setOnClickListener(v -> {
            String link = input.getText() == null ? ""
                    : input.getText().toString().trim();
            if (link.isEmpty()) {
                host.toast("Cole um link primeiro.");
                return;
            }
            if (holder[0] != null) holder[0].dismiss();
            dismissDialog.run();
            runDownload(host, "fonte-link:" + link.toLowerCase(
                            java.util.Locale.ROOT),
                    "Buscando fontes compatíveis…",
                    () -> InstalledThemes.installFromLink(host, link),
                    "Fontes não instaladas", "Fontes do link");
        });
        box.addView(search);
        holder[0] = host.themedDialog()
                .setTitle("Colar link de fontes")
                .setView(box)
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static void pickThemeFile(MainActivity host) {
        android.content.Intent intent =
                new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES, new String[]{
                "font/ttf", "font/otf", "application/x-font-ttf",
                "application/x-font-otf", "application/json",
                "application/zip", "application/octet-stream"});
        try {
            host.startActivityForResult(intent, MainActivity.REQ_INSTALL_THEME);
        } catch (Exception e) {
            host.toast("Nenhum seletor de arquivos encontrado no celular.");
            show(host);
        }
    }

    /** Pacotes de ícones instalados na dimensão Ícones, com prévia,
     *  remover e o botão "+ ícones". Dimensão independente: o pacote
     *  em uso combina com qualquer tema aplicado (sem pacote
     *  aplicado, ou no glifo que ele não traz, vale o
     *  pré-instalado gerado do modo);
     *  trocar de tema não troca os ícones e vice-versa. */
    private static void addInstalledIconPacks(MainActivity host, LinearLayout box,
                                              Runnable refresh, Runnable dismissDialog) {
        boolean drawnSelected = Appearance.installedIconPackId.isEmpty();
        Button drawn = host.chip(
                "VICTOR CRIA (monocromático branco/preto)",
                drawnSelected);
        UiChrome.textRowStyle(drawn, drawnSelected);
        drawn.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        drawn.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams drawnLp =
                new LinearLayout.LayoutParams(-1, -2);
        drawnLp.topMargin = host.dp(6);
        drawn.setLayoutParams(drawnLp);
        String savedPackForDrawn = Appearance.installedIconPackId;
        try {
            Appearance.installedIconPackId = "";
            drawn.setCompoundDrawables(AppIcons.forGlyph(AppIcons.PALETTE,
                    host.dp(24), Ui.BG),
                    null, null, null);
            drawn.setCompoundDrawablePadding(host.dp(10));
        } finally {
            Appearance.installedIconPackId = savedPackForDrawn;
        }
        drawn.setContentDescription(host.accessibilityOn()
                ? "Usar ícones monocromáticos branco/preto" : null);
        drawn.setOnClickListener(v -> {
            if (drawnSelected) return;
            InstalledIconPacks.clearPack(host);
            host.render();
            host.toast("Ícones monocromáticos de volta (o tema continua o mesmo).");
            refresh.run();
        });
        box.addView(drawn);
        box.addView(host.text("Padrão monocromático: branco no "
                + "escuro/AMOLED, preto no claro, sem neon. "
                + "Pacote só vale se você escolher abaixo.",
                12.0f, Ui.TEXT_DIM, false));
        boolean generatedSelected = MonoIconPolicy
                .useGeneratedPack(Appearance.installedIconPackId);
        Button generated = host.chip(
                "Suave/Neon gerado (pacote opcional)",
                generatedSelected);
        UiChrome.textRowStyle(generated, generatedSelected);
        generated.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        generated.setPadding(host.dp(Design.PAGE_PAD_DP),
                host.dp(10), host.dp(Design.PAGE_PAD_DP),
                host.dp(10));
        LinearLayout.LayoutParams generatedLp =
                new LinearLayout.LayoutParams(-1, -2);
        generatedLp.topMargin = host.dp(6);
        generated.setLayoutParams(generatedLp);
        generated.setOnClickListener(v -> {
            if (generatedSelected) return;
            InstalledIconPacks.applyGeneratedPack(host);
            host.render();
            host.toast("Pacote gerado aplicado (o tema continua o mesmo).");
            refresh.run();
        });
        box.addView(generated);
        for (InstalledIconPacks.InstalledPack pack
                : InstalledIconPacks.packs(host)) {
            boolean selected = pack.id.equals(Appearance.installedIconPackId);
            // coluna de opcoes estreita: amostras em cima,
            // nome/remover embaixo — nada espremido lado a lado
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(1);
            LinearLayout samples = new LinearLayout(host);
            samples.setOrientation(0);
            samples.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.addView(samples);
            // prévia com glifos de verdade do pacote, sem aplicar
            String savedPack = Appearance.installedIconPackId;
            Appearance.installedIconPackId = pack.id;
            try {
                int shown = 0;
                for (String key : pack.keys) {
                    if (shown >= 4) break;
                    android.graphics.drawable.Drawable d = AppIcons.forGlyph(
                            IconPack.glyphForKey(key), host.dp(28),
                            0);
                    android.widget.ImageView preview =
                            new android.widget.ImageView(host);
                    preview.setImageDrawable(d);
                    LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(
                            host.dp(28), host.dp(28));
                    pvLp.rightMargin = host.dp(4);
                    samples.addView(preview, pvLp);
                    shown++;
                }
            } finally {
                Appearance.installedIconPackId = savedPack;
            }
            Button chip = host.chip(pack.name + " (instalado)"
                    + (selected ? "  ✓" : ""), selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.SPACE_L), host.dp(10), host.dp(Design.SPACE_L), host.dp(10));
            chip.setContentDescription(host.accessibilityOn()
                    ? "Usar pacote de ícones " + pack.name
                            + " com o tema atual" : null);
            chip.setOnClickListener(v -> {
                if (selected) return;
                InstalledIconPacks.applyPack(host, pack);
                host.render();
                host.toast("Ícones aplicados: " + pack.name
                        + " (com o tema atual).");
                refresh.run();
            });
            LinearLayout actions = new LinearLayout(host);
            actions.setOrientation(0);
            actions.setGravity(android.view.Gravity.CENTER_VERTICAL);
            actions.addView(chip, new LinearLayout.LayoutParams(
                    0, -2, 1.0f));
            Button remove = host.chip("Remover", false);
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, -2);
            removeLp.leftMargin = host.dp(6);
            remove.setLayoutParams(removeLp);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Remover pacote de ícones " + pack.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Remover ícones " + pack.name + "?",
                    selected ? "Ele está em uso: volta o pré-instalado "
                            + "do modo. O tema continua o mesmo."
                            : "O pacote sai da loja. Nada mais muda.",
                    () -> {
                        try {
                            InstalledIconPacks.removePack(host, pack);
                            host.toast("Ícones removidos: " + pack.name);
                        } catch (Exception e) {
                            host.toast("Não consegui remover esse pacote.");
                        }
                        host.render();
                        refresh.run();
                    }));
            actions.addView(remove);
            row.addView(actions);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = host.dp(6);
            row.setLayoutParams(rowLp);
            box.addView(row);
            // cobertura por função: faltante cai para o desenho atual,
            // nunca para desenho sem relação com a função
            box.addView(host.text("Cobre " + pack.keys.size() + " de "
                    + IconCatalog.ENTRIES.length + " funções do app"
                    + (pack.keys.size() < IconCatalog.ENTRIES.length
                            ? "; nas faltantes fica o desenho atual." : "."),
                    12.0f, Ui.TEXT_DIM, false));
        }
        int packCount = InstalledIconPacks.packs(host).size();
        Button moreIcons = host.chip("mais ícones"
                + (packCount > 0 ? " (" + packCount + " baixado"
                        + (packCount == 1 ? "" : "s") + ")" : ""), false);
        moreIcons.setGravity(android.view.Gravity.CENTER);
        moreIcons.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams moreIconsLp =
                new LinearLayout.LayoutParams(-1, -2);
        moreIconsLp.topMargin = host.dp(10);
        moreIcons.setLayoutParams(moreIconsLp);
        moreIcons.setContentDescription(host.accessibilityOn()
                ? "Ver todos os pacotes de ícones baixados: aplicar, "
                        + "apagar, instalar e reordenar" : null);
        moreIcons.setOnClickListener(v -> showMoreIcons(host, refresh,
                dismissDialog));
        box.addView(moreIcons);
        Button more = host.chip("+ ícones", false);
        more.setGravity(android.view.Gravity.CENTER);
        more.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams moreLp =
                new LinearLayout.LayoutParams(-1, -2);
        moreLp.topMargin = host.dp(10);
        more.setLayoutParams(moreLp);
        more.setContentDescription(host.accessibilityOn()
                ? "Adicionar pacote de ícones: instalar do celular ou "
                        + "buscar online" : null);
        more.setOnClickListener(v -> host.themedDialog()
                .setTitle("+ ícones")
                .setItems(new String[]{
                        "Baixar conjunto pronto (Lucide, Tabler, "
                                + "Phosphor, Iconify, Solar, "
                                + "Fluent artístico)",
                        "Conjuntos artísticos predefinidos (Samsung, "
                                + "Xiaomi, Apple, RedMagic, cartão "
                                + "vibrante, neon macinho, vidro colorido, brilho vibrante — inspiração)",
                        "Buscar por função nos sites livres",
                        "Colar link de site de ícones 🔍",
                        "Instalar do celular (.vcicones, ZIP, SVG/PNG transparente)",
                        "Instalar pasta de ícones",
                        "Abrir sites livres de ícones"},
                        (d, w) -> {
                            if (w == 0) {
                                showCatalogSets(host, dismissDialog);
                            } else if (w == 1) {
                                showArtisticSets(host, dismissDialog);
                            } else if (w == 2) {
                                showFunctionCatalog(host, dismissDialog);
                            } else if (w == 3) {
                                showIconLinkSearch(host, dismissDialog);
                            } else if (w == 4) {
                                dismissDialog.run();
                                pickIconPackFile(host);
                            } else if (w == 5) {
                                dismissDialog.run();
                                pickIconFolder(host);
                            } else {
                                showFreeIconSites(host, dismissDialog);
                            }
                        })
                .setNegativeButton("Cancelar", null)
                .show());
        box.addView(more);
        box.addView(host.text("Entram no backup. Use material livre.", 12.0f, Ui.TEXT_DIM, false));
    }


    /** Aba "mais ícones": janela com TODOS os pacotes baixados
     *  (amostra de glifos de cada um), aplicar, apagar com
     *  confirmação, instalar novos e reordenar com ↑/↓ — a ordem
     *  persiste no registro e entra no backup. */
    private static void showMoreIcons(MainActivity host, Runnable storeRefresh,
                                      Runnable dismissStore) {
        ScrollView scroll = new ElasticScrollView(host);
        scroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> savedMoreIconsScrollY = y);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        scroll.addView(box);
        final AlertDialog[] holder = new AlertDialog[1];
        Runnable[] self = new Runnable[1];
        self[0] = () -> {
            int y = Math.max(scroll.getScrollY(),
                    savedMoreIconsScrollY);
            buildMoreIcons(host, box, self[0], storeRefresh, dismissStore,
                    () -> { if (holder[0] != null) holder[0].dismiss(); });
            scroll.scrollTo(0, y);
            scroll.post(() -> scroll.scrollTo(0, y));
        };
        AlertDialog dialog = host.themedDialog()
                .setTitle("mais ícones")
                .setView(scroll)
                .setNegativeButton("✕ Fechar", null)
                .show();
        holder[0] = dialog;
        self[0].run();
        scroll.post(() -> scroll.scrollTo(0, savedMoreIconsScrollY));
    }

    private static void buildMoreIcons(MainActivity host, LinearLayout box,
                                       Runnable refresh, Runnable storeRefresh,
                                       Runnable dismissStore,
                                       Runnable dismissSelf) {
        box.removeAllViews();
        java.util.List<InstalledIconPacks.InstalledPack> packs =
                InstalledIconPacks.packs(host);
        box.addView(host.text(packs.isEmpty()
                ? "Nenhum pacote baixado ainda. Instale um conjunto "
                        + "pronto ou um pacote do celular aqui embaixo."
                : packs.size() + " pacote(s) baixado(s). Toque em "
                        + "Aplicar para usar com o tema atual; ↑/↓ "
                        + "reordena a lista (a ordem fica salva e entra "
                        + "no backup).",
                12.5f, Ui.TEXT_DIM, false));
        for (int i = 0; i < packs.size(); i++) {
            final int idx = i;
            InstalledIconPacks.InstalledPack pack = packs.get(i);
            boolean selected = pack.id.equals(Appearance.installedIconPackId);
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(1);
            card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
            card.setBackground(UiChrome.looseButtonBg(host.dp(18))); // sem caixa
            card.addView(host.text(pack.name + (selected ? "  ✓ em uso" : ""),
                    15.0f, selected ? UiChrome.looseInk(host, true) : Ui.TEXT, true));
            // amostra: até 8 glifos de verdade do pacote, sem aplicar
            LinearLayout sample = new LinearLayout(host);
            sample.setOrientation(0);
            String savedPack = Appearance.installedIconPackId;
            Appearance.installedIconPackId = pack.id;
            try {
                int shown = 0;
                for (String key : pack.keys) {
                    if (shown >= 8) break;
                    android.widget.ImageView preview =
                            new android.widget.ImageView(host);
                    preview.setImageDrawable(AppIcons.forGlyph(
                            IconPack.glyphForKey(key), host.dp(30),
                            0));
                    LinearLayout.LayoutParams pvLp =
                            new LinearLayout.LayoutParams(
                                    host.dp(30), host.dp(30));
                    pvLp.rightMargin = host.dp(4);
                    pvLp.topMargin = host.dp(6);
                    sample.addView(preview, pvLp);
                    shown++;
                }
            } finally {
                Appearance.installedIconPackId = savedPack;
            }
            card.addView(sample);
            card.addView(host.text("Cobre " + pack.keys.size() + " de "
                    + IconCatalog.ENTRIES.length + " funções do app"
                    + (pack.keys.size() < IconCatalog.ENTRIES.length
                            ? "; nas faltantes fica o desenho atual." : "."),
                    12.0f, selected ? UiChrome.looseInk(host, true) : Ui.TEXT_DIM, false));
            LinearLayout actions = new LinearLayout(host);
            actions.setOrientation(0);
            actions.setGravity(android.view.Gravity.CENTER_VERTICAL);
            Button apply = host.chip(selected ? "✓ Em uso" : "Aplicar",
                    selected);
            apply.setOnClickListener(v -> {
                if (selected) return;
                InstalledIconPacks.applyPack(host, pack);
                host.render();
                host.toast("Ícones aplicados: " + pack.name
                        + " (com o tema atual).");
                refresh.run();
                storeRefresh.run();
            });
            actions.addView(apply, new LinearLayout.LayoutParams(
                    0, host.touchDp(44), 1.0f));
            Button up = host.chip("↑", false);
            up.setContentDescription(host.accessibilityOn()
                    ? "Subir " + pack.name + " na lista" : null);
            up.setOnClickListener(v -> moveIconPack(host, pack, -1,
                    refresh, storeRefresh));
            LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(
                    host.dp(48), host.touchDp(44));
            upLp.leftMargin = host.dp(6);
            actions.addView(up, upLp);
            Button down = host.chip("↓", false);
            down.setContentDescription(host.accessibilityOn()
                    ? "Descer " + pack.name + " na lista" : null);
            down.setOnClickListener(v -> moveIconPack(host, pack, 1,
                    refresh, storeRefresh));
            LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(
                    host.dp(48), host.touchDp(44));
            downLp.leftMargin = host.dp(6);
            actions.addView(down, downLp);
            Button remove = host.chip("Apagar", false);
            LinearLayout.LayoutParams removeLp = new LinearLayout.LayoutParams(
                    -2, host.touchDp(44));
            removeLp.leftMargin = host.dp(6);
            remove.setLayoutParams(removeLp);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Apagar pacote de ícones " + pack.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Apagar ícones " + pack.name + "?",
                    selected ? "Ele está em uso: volta o pré-instalado "
                            + "do modo. O tema continua o mesmo."
                            : "O pacote sai da loja. Nada mais muda.",
                    () -> {
                        try {
                            InstalledIconPacks.removePack(host, pack);
                            host.toast("Ícones apagados: " + pack.name);
                        } catch (Exception e) {
                            host.toast("Não consegui apagar esse pacote.");
                        }
                        host.render();
                        refresh.run();
                        storeRefresh.run();
                    }));
            actions.addView(remove);
            LinearLayout.LayoutParams actLp =
                    new LinearLayout.LayoutParams(-1, -2);
            actLp.topMargin = host.dp(8);
            actions.setLayoutParams(actLp);
            card.addView(actions);
            LinearLayout.LayoutParams cardLp =
                    new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(8);
            card.setLayoutParams(cardLp);
            box.addView(card);
        }
        Button install = host.chip("Instalar ícones", false);
        install.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams instLp =
                new LinearLayout.LayoutParams(-1, -2);
        instLp.topMargin = host.dp(12);
        install.setLayoutParams(instLp);
        install.setOnClickListener(v -> host.themedDialog()
                .setTitle("Instalar ícones")
                .setItems(new String[]{
                        "Baixar conjunto pronto (Lucide, Tabler, "
                                + "Phosphor, Iconify, Solar, "
                                + "Fluent artístico)",
                        "Conjuntos artísticos predefinidos (Samsung, "
                                + "Xiaomi, Apple, RedMagic, cartão "
                                + "vibrante, neon macinho, vidro colorido, brilho vibrante — inspiração)",
                        "Instalar do celular (.vcicones, ZIP, SVG/PNG transparente)",
                        "Instalar pasta de ícones",
                        "Buscar por função nos sites livres",
                        "Abrir sites livres de ícones"},
                        (d, w) -> {
                            dismissSelf.run();
                            if (w == 0) {
                                showCatalogSets(host, dismissStore);
                            } else if (w == 1) {
                                showArtisticSets(host, dismissStore);
                            } else if (w == 2) {
                                dismissStore.run();
                                pickIconPackFile(host);
                            } else if (w == 3) {
                                dismissStore.run();
                                pickIconFolder(host);
                            } else if (w == 4) {
                                showFunctionCatalog(host, dismissStore);
                            } else {
                                showFreeIconSites(host, dismissStore);
                            }
                        })
                .setNegativeButton("Cancelar", null)
                .show());
        box.addView(install);
    }

    private static void moveIconPack(MainActivity host,
                                     InstalledIconPacks.InstalledPack pack,
                                     int delta, Runnable refresh,
                                     Runnable storeRefresh) {
        try {
            if (!InstalledIconPacks.movePack(host, pack, delta)) return;
        } catch (Exception e) {
            host.toast("Não consegui reordenar agora.");
            return;
        }
        refresh.run();
        storeRefresh.run();
    }

    /** Buscar online de ícones: abre diretamente os sites livres
     *  pré-configurados (Iconify, Lucide, Tabler, Phosphor, Solar, Fluent) — nunca
     *  busca genérica pelo formato do app (.vcicones), que não existe
     *  fora daqui e não encontra nada. */
    private static void showFreeIconSites(MainActivity host,
                                          Runnable dismissDialog) {
        String[] items = new String[IconCatalog.SET_COUNT];
        for (int i = 0; i < IconCatalog.SET_COUNT; i++) {
            IconCatalog.IconSet set = IconCatalog.SETS[i];
            items[i] = set.label + " — " + set.homeUrl
                    + " (licença " + set.license
                    + (set.attribution.isEmpty() ? "" : ", " + set.attribution)
                    + ")";
        }
        host.themedDialog()
                .setTitle("Sites livres de ícones")
                .setItems(items, (d, w) -> {
                    dismissDialog.run();
                    SocialBrowser.openSocialUrl(host,
                            IconCatalog.SETS[w].label,
                            IconCatalog.SETS[w].homeUrl);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }


    /** Colar link de site de ícones + botão de pesquisa: o
     *  resultado só traz ícones compatíveis com as funções do
     *  app, já instalados como pacote. */
    private static void showIconLinkSearch(MainActivity host,
                                           Runnable dismissDialog) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.addView(host.text("Cole o link. PNG de fundo transparente tem prioridade.",
                12.5f, Ui.TEXT_DIM, false));
        android.widget.EditText input =
                new android.widget.EditText(host);
        input.setHint("https://…");
        input.setSingleLine(true);
        input.setTextSize(15f);
        box.addView(input);
        AlertDialog[] holder = new AlertDialog[1];
        Button search = host.bigButton("🔍 Buscar ícones", true);
        search.setOnClickListener(v -> {
            String link = input.getText() == null ? ""
                    : input.getText().toString().trim();
            if (link.isEmpty()) {
                host.toast("Cole um link primeiro.");
                return;
            }
            if (holder[0] != null) holder[0].dismiss();
            dismissDialog.run();
            runDownload(host, "icone-link:" + link.toLowerCase(
                            java.util.Locale.ROOT),
                    "Buscando ícones compatíveis…",
                    () -> InstalledIconPacks.installFromLink(host, link),
                    "Ícones não instalados", "Ícones do link");
        });
        box.addView(search);
        holder[0] = host.themedDialog()
                .setTitle("Colar link de ícones")
                .setView(box)
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Conjuntos artísticos predefinidos inspirados em Samsung,
     *  Xiaomi, Apple, RedMagic, cartão vibrante, neon macinho,
     * vidro colorido análogo e brilho vibrante análogo
     *  (estilo, sem material proprietário):
     *  um toque gera localmente o pacote PNG transparente no
     *  tamanho padrão, casado com as funções do app. */
    static void showArtisticSets(MainActivity host,
                                 Runnable dismissDialog) {
        String[] items = new String[ArtisticIconSets.COUNT
                + CartoonIconSets.COUNT];
        for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
            ArtisticIconSets.Set set = ArtisticIconSets.SETS[i];
            items[i] = set.label + " — " + set.description;
        }
        for (int i = 0; i < CartoonIconSets.COUNT; i++) {
            CartoonIconSets.Set set = CartoonIconSets.SETS[i];
            items[ArtisticIconSets.COUNT + i] =
                    set.label + " — " + set.description;
        }
        host.themedDialog()
                .setTitle("Conjuntos artísticos e cartoon predefinidos")
                .setItems(items, (d, w) -> {
                    dismissDialog.run();
                    if (w < ArtisticIconSets.COUNT) {
                        runDownload(host, "artistico:" + w,
                                "Gerando conjunto artístico…",
                                () -> InstalledIconPacks
                                        .installArtisticSet(host, w),
                                "Ícones não instalados",
                                "Conjunto artístico");
                    } else {
                        int cartoon = w - ArtisticIconSets.COUNT;
                        runDownload(host, "cartoon:" + cartoon,
                                "Instalando conjunto cartoon…",
                                () -> InstalledIconPacks
                                        .installCartoonSet(host, cartoon),
                                "Ícones não instalados",
                                "Conjunto cartoon");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Conjuntos livres pré-configurados: um toque baixa só os
     *  ícones relacionados às funções do app (catálogo), valida e
     *  instala como pacote — nada manual. */
    static void showCatalogSets(MainActivity host,
                                        Runnable dismissDialog) {
        String[] items = new String[IconCatalog.SET_COUNT];
        for (int i = 0; i < IconCatalog.SET_COUNT; i++) {
            IconCatalog.IconSet set = IconCatalog.SETS[i];
            items[i] = set.label + " — " + IconCatalog.coverage(i)
                    + " de " + IconCatalog.ENTRIES.length
                    + " funções (licença " + set.license + ")";
        }
        host.themedDialog()
                .setTitle("Baixar conjunto pronto")
                .setItems(items, (d, w) -> {
                    dismissDialog.run();
                    runDownload(host, "catalogo:" + w,
                            "Baixando ícones relacionados às funções…",
                            () -> InstalledIconPacks
                                    .downloadCatalogSet(host, w),
                            "Ícones não instalados",
                            "Conjunto de ícones");
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Catálogo de funções do app: cada função identificada, com
     *  semântica e termos de busca pt/en. Tocar numa função abre o
     *  site livre escolhido já no ícone relacionado (ou na busca
     *  filtrada pelo termo da função) — nada de ícone nada a ver. */
    private static void showFunctionCatalog(MainActivity host,
                                            Runnable dismissDialog) {
        ScrollView scroll = new ElasticScrollView(host);
        scroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> savedFunctionScrollY = y);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        scroll.addView(box);
        box.addView(host.text("Toque numa função para buscar o ícone.", 12.5f, Ui.TEXT_DIM, false));
        final AlertDialog[] holder = new AlertDialog[1];
        for (IconCatalog.Entry entry : IconCatalog.ENTRIES) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8));
            row.setBackground(null); // so texto: icone mono + nome, sem tile
            // glifo desenhado atual da função (identificação visual)
            String savedPack = Appearance.installedIconPackId;
            android.widget.ImageView preview = new android.widget.ImageView(host);
            try {
                Appearance.installedIconPackId = "";
                preview.setImageDrawable(AppIcons.forGlyph(
                        IconPack.glyphForKey(entry.key), host.dp(32),
                        0));
            } finally {
                Appearance.installedIconPackId = savedPack;
            }
            LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(
                    host.dp(32), host.dp(32));
            pvLp.rightMargin = host.dp(10);
            row.addView(preview, pvLp);
            LinearLayout texts = new LinearLayout(host);
            texts.setOrientation(1);
            texts.addView(host.text(entry.label + "  ·  " + entry.key,
                    14.5f, Ui.TEXT, true));
            texts.addView(host.text(entry.semantic, 12.0f, Ui.TEXT_DIM, false));
            texts.addView(host.text("Buscar: " + entry.termsPt
                    + "  ·  " + entry.termsEn, 11.5f, Ui.TEXT_DIM, false));
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
            LinearLayout.LayoutParams rowLp =
                    new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = host.dp(6);
            row.setLayoutParams(rowLp);
            row.setContentDescription(host.accessibilityOn()
                    ? "Função " + entry.label + ": " + entry.semantic : null);
            row.setOnClickListener(v -> {
                String[] sites = new String[IconCatalog.SET_COUNT];
                for (int i = 0; i < IconCatalog.SET_COUNT; i++) {
                    String name = IconCatalog.iconName(i, entry);
                    sites[i] = IconCatalog.SETS[i].label
                            + (name != null ? " — " + name
                                    : " — buscar “"
                                            + entry.termsEn.split(" ")[0] + "”");
                }
                host.themedDialog()
                        .setTitle(entry.label + " (" + entry.key + ")")
                        .setItems(sites, (d, w) -> {
                            if (holder[0] != null) holder[0].dismiss();
                            dismissDialog.run();
                            SocialBrowser.openSocialUrl(host,
                                    IconCatalog.SETS[w].label,
                                    IconCatalog.siteUrl(w, entry));
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            });
            box.addView(row);
        }
        holder[0] = host.themedDialog()
                .setTitle("Funções do app")
                .setView(scroll)
                .setNegativeButton("✕ Fechar", null)
                .show();
        scroll.post(() -> scroll.scrollTo(0, savedFunctionScrollY));
    }

    private static void pickIconFolder(MainActivity host) {
        android.content.Intent intent = new android.content.Intent(
                android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);
        try {
            host.startActivityForResult(intent,
                    MainActivity.REQ_INSTALL_ICON_FOLDER);
        } catch (Exception e) {
            host.toast("Nenhum seletor de pastas encontrado no celular.");
            show(host);
        }
    }

    private static void pickIconPackFile(MainActivity host) {
        android.content.Intent intent =
                new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES, new String[]{
                "application/zip", "application/x-zip-compressed",
                "image/png", "image/svg+xml",
                "application/octet-stream"});
        try {
            host.startActivityForResult(intent, MainActivity.REQ_INSTALL_ICONS);
        } catch (Exception e) {
            host.toast("Nenhum seletor de arquivos encontrado no celular.");
            show(host);
        }
    }

    /** Fontes instaladas na dimensão Fonte, com prévia e remover. */
    private static void addInstalledFonts(MainActivity host, LinearLayout box,
                                          Runnable refresh) {
        java.util.List<InstalledThemes.InstalledFont> installed =
                InstalledThemes.fonts(host);
        if (installed.isEmpty()) return;
        for (InstalledThemes.InstalledFont f : installed) {
            boolean selected = f.id.equals(Appearance.installedFontId);
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            Button chip = host.chip(f.name + " (instalada)", selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            android.graphics.Typeface tf = InstalledThemes.typeface(host, f.id, false);
            if (tf != null) chip.setTypeface(tf);
            chip.setContentDescription(host.accessibilityOn()
                    ? "Usar fonte instalada " + f.name : null);
            chip.setOnClickListener(v -> {
                if (selected) return;
                Appearance.installedFontId = f.id;
                Appearance.save(host);
                host.render();
                refresh.run();
            });
            row.addView(chip, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button remove = host.chip("Remover", false);
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, -2);
            removeLp.leftMargin = host.dp(6);
            remove.setLayoutParams(removeLp);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Remover fonte instalada " + f.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Remover fonte " + f.name + "?",
                    selected ? "Ela está em uso: o app volta para a fonte "
                            + "do sistema."
                            : "A fonte sai da loja. Nada mais muda.",
                    () -> {
                        try {
                            InstalledThemes.removeFont(host, f);
                            host.toast("Fonte removida: " + f.name);
                        } catch (Exception e) {
                            host.toast("Não consegui remover essa fonte.");
                        }
                        host.render();
                        refresh.run();
                    }));
            row.addView(remove);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = host.dp(6);
            row.setLayoutParams(rowLp);
            box.addView(row);
        }
    }

    private static void confirmRemove(MainActivity host, String title,
                                      String message, Runnable action) {
        host.themedDialog().setTitle(title).setMessage(message)
                .setPositiveButton("Remover", (d, w) -> action.run())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Fundo com imagem da galeria + barra de desfoque logo abaixo,
     *  valendo para qualquer tema (e para a estampa também). */
    private static void addBackgroundImageControls(MainActivity host, LinearLayout box,
                                                   Runnable refresh, Runnable dismissDialog) {
        boolean imageActive = host.themePhotoActive;
        boolean hasSaved = host.store.hasThemePhoto();
        Button gallery = host.chip(imageActive
                ? "🖼️ Imagem da galeria (em uso) — trocar"
                : "🖼️ Imagem da galeria como fundo", imageActive);
        gallery.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        gallery.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams galleryLp =
                new LinearLayout.LayoutParams(-1, -2);
        galleryLp.topMargin = host.dp(6);
        gallery.setLayoutParams(galleryLp);
        gallery.setContentDescription(host.accessibilityOn()
                ? "Escolher imagem da galeria como fundo" : null);
        gallery.setOnClickListener(v -> {
            dismissDialog.run();
            ThemePhotoController.pickBackgroundImage(host);
        });
        box.addView(gallery);
        if (hasSaved && !imageActive) {
            Button saved = host.chip("Usar a imagem de fundo salva", false);
            saved.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            saved.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            LinearLayout.LayoutParams savedLp =
                    new LinearLayout.LayoutParams(-1, -2);
            savedLp.topMargin = host.dp(6);
            saved.setLayoutParams(savedLp);
            saved.setOnClickListener(v -> {
                ThemePhotoController.useSavedBackgroundImage(host);
                refresh.run();
            });
            box.addView(saved);
        }
        box.addView(host.text(imageActive
                ? "Vale em qualquer tema."
                : "Ou escolha da galeria.",
                12.0f, Ui.TEXT_DIM, false));
        // Geração por IA virou seção própria da loja (botão na lista)
        addBlurBar(host, box);
    }

    /** Barra de desfoque do fundo: mesma na galeria e na IA. */
    private static void addBlurBar(MainActivity host, LinearLayout box) {
        // barra de nível de desfoque do fundo (imagem, estampa ou IA)
        final android.widget.TextView blurLabel = host.text(
                blurLabelText(Appearance.backdropBlurLevel), 14.0f, Ui.TEXT, true);
        blurLabel.setPadding(0, host.dp(14), 0, host.dp(2));
        box.addView(blurLabel);
        android.widget.SeekBar bar = new android.widget.SeekBar(host);
        bar.setMax(100);
        bar.setProgress(Appearance.backdropBlurLevel);
        bar.setContentDescription(host.accessibilityOn()
                ? "Nível de desfoque do fundo" : null);
        final boolean[] tracking = {false};
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                blurLabel.setText(blurLabelText(prog));
                // aplicar no app ao soltar, sem redecodificar
                // a foto a cada pixel do dedo
                // ajuste por acessibilidade/teclado (sem arrastar) também aplica
                if (user && !tracking[0]) {
                    sb.removeCallbacks(null);
                    sb.postDelayed(() -> ThemePhotoController.setBackgroundBlurLevel(host, sb.getProgress()), 350L);
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { tracking[0] = true; }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                tracking[0] = false;
                // aplica ao soltar: arrastar não redecodifica a foto
                // nem redesenha a estampa a cada pixel do dedo
                ThemePhotoController.setBackgroundBlurLevel(host, sb.getProgress());
            }
        });
        box.addView(bar);
    }

    /** Lojinha "Geração por IA": fundos sob medida pedidos ao Muse.
     *  Sem chave/API no app e sem promessa de geração instantânea:
     *  o pedido sai daqui para a conversa com o Muse (prompt, com
     *  ou sem imagem de referência) e a imagem gerada volta como
     *  arquivo para a pasta GERAÇÃO POR IA, aplicável como fundo
     *  com a barra de desfoque logo abaixo, igual à galeria. */
    private static void addAiBackgroundSection(MainActivity host, LinearLayout box,
                                               Runnable refresh, Runnable dismissDialog) {
        box.addView(host.text("Escreva ou envie referência. Instale aqui e aplique.",
                12.0f, Ui.TEXT_DIM, false));
        final android.widget.EditText prompt = new android.widget.EditText(host);
        prompt.setHint("Ex.: floresta petróleo à noite, névoa, ponto âmbar");
        prompt.setMinLines(2);
        prompt.setMaxLines(4);
        // campo vivo dentro do dialogo rolavel da loja: foco de
        // toque, tipo de texto e teclado pedidos na mao — sem isso
        // o toque focava (cursor visivel) mas o teclado nao abria
        // e parecia que nada acontecia ao tentar escrever
        prompt.setFocusable(true);
        prompt.setFocusableInTouchMode(true);
        prompt.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        prompt.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NONE);
        prompt.setTextSize(15f);
        prompt.setTextColor(UiChrome.popupInk());
        prompt.setHintTextColor(UiChrome.popupInkDim());
        prompt.setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12));
        prompt.setMinHeight(host.dp(56));
        prompt.setBackground(host.roundedBg(Ui.SURFACE_ALT, 16));
        prompt.setOnClickListener(v -> showPromptKeyboard(host, prompt));
        prompt.setOnFocusChangeListener((v, has) -> {
            if (has) showPromptKeyboard(host, prompt);
        });
        prompt.setText(host.getSharedPreferences("victorcria",
                android.content.Context.MODE_PRIVATE)
                .getString("ai_bg_prompt", ""));
        // rascunho salvo ao digitar: sair da loja não perde o texto
        prompt.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a,
                                          int b, int c) { }
            public void onTextChanged(CharSequence s, int a,
                                      int b, int c) {
                host.getSharedPreferences("victorcria",
                        android.content.Context.MODE_PRIVATE).edit()
                        .putString("ai_bg_prompt",
                                s == null ? "" : s.toString()).apply();
            }
            public void afterTextChanged(android.text.Editable s) { }
        });
        prompt.setContentDescription(host.accessibilityOn()
                ? "Descreva o fundo que você quer gerar" : null);
        LinearLayout.LayoutParams promptLp =
                new LinearLayout.LayoutParams(-1, -2);
        promptLp.topMargin = host.dp(8);
        prompt.setLayoutParams(promptLp);
        box.addView(prompt);
        java.util.function.Supplier<String> currentPrompt = () -> {
            String p = AiBackgrounds.normalizePrompt(
                    prompt.getText() == null ? "" : prompt.getText().toString());
            host.getSharedPreferences("victorcria",
                    android.content.Context.MODE_PRIVATE).edit()
                    .putString("ai_bg_prompt", p).apply();
            return p;
        };
        Button sendPrompt = host.chip("✨ Pedir ao Muse (só o texto)", false);
        sendPrompt.setGravity(android.view.Gravity.CENTER);
        sendPrompt.setOnClickListener(v -> {
            String p = currentPrompt.get();
            if (p.isEmpty()) {
                host.toast("Escreva primeiro o fundo que você quer.");
                showPromptKeyboard(host, prompt);
                return;
            }
            String text = AiBackgrounds.requestText(p, false);
            host.copyToClipboard("Pedido de fundo por IA", text);
            android.content.Intent send = new android.content.Intent(
                    android.content.Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(android.content.Intent.EXTRA_TEXT, text);
            try {
                host.startActivity(android.content.Intent.createChooser(
                        send, "Enviar pedido ao Muse"));
            } catch (Exception e) {
                host.toast("Pedido copiado: cole na conversa com o Muse.");
            }
        });
        box.addView(sendPrompt);
        Button sendRef = host.chip("🖼️ Pedir com referência", false);
        sendRef.setGravity(android.view.Gravity.CENTER);
        sendRef.setOnClickListener(v -> {
            // referencia nao exige prompt antes: escolher a imagem
            // primeiro e o fluxo natural; prompt vazio vira pedido
            // com o espaco de descricao (nunca botao morto)
            currentPrompt.get();
            showAiImageSource(host, true, dismissDialog);
        });
        box.addView(sendRef);
        Button install = host.chip("📥 Instalar imagem gerada", false);
        install.setGravity(android.view.Gravity.CENTER);
        install.setOnClickListener(v -> {
            currentPrompt.get();
            showAiImageSource(host, false, dismissDialog);
        });
        box.addView(install);
        box.addView(host.text("Pré-instalados e seus fundos guardados na pasta "
                + AiBackgrounds.FOLDER_NAME + " — toque para aplicar:",
                12.0f, Ui.TEXT_DIM, false));
        String applied = InstalledAiBackgrounds.appliedId(host);
        for (InstalledAiBackgrounds.Item item : InstalledAiBackgrounds.items(host)) {
            box.addView(aiBackgroundCard(host, item,
                    host.themePhotoActive && item.id.equals(applied),
                    refresh, dismissDialog));
        }
    }

    // prévias de fundo IA: cache LRU em bytes, amostragem sempre
    private static final java.util.LinkedHashMap<String, Bitmap>
            AI_PREVIEW_CACHE = new java.util.LinkedHashMap<>(
                    16, 0.75f, true);
    private static long aiPreviewCacheBytes = 0;
    private static final long AI_PREVIEW_CACHE_MAX =
            CacheLimits.AI_PREVIEW_BYTES;

    /** Pressao de memoria: solta as previas de fundo IA. */
    static synchronized void trimAiPreviewCache() {
        AI_PREVIEW_CACHE.clear();
        aiPreviewCacheBytes = 0;
    }

    private static synchronized Bitmap aiPreviewCached(String key) {
        Bitmap b = AI_PREVIEW_CACHE.get(key);
        return b != null && !b.isRecycled() ? b : null;
    }

    private static synchronized void aiPreviewPut(String key, Bitmap b) {
        if (b == null || b.isRecycled()) return;
        Bitmap old = AI_PREVIEW_CACHE.put(key, b);
        aiPreviewCacheBytes += b.getByteCount()
                - (old == null ? 0 : old.getByteCount());
        java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it =
                AI_PREVIEW_CACHE.entrySet().iterator();
        while (aiPreviewCacheBytes > AI_PREVIEW_CACHE_MAX
                && AI_PREVIEW_CACHE.size() > 1 && it.hasNext()) {
            java.util.Map.Entry<String, Bitmap> e = it.next();
            if (e.getKey().equals(key)) continue;
            aiPreviewCacheBytes -= e.getValue().getByteCount();
            it.remove(); // só solta a referência, nunca recicla
        }
    }

    private static Bitmap decodeAssetSampled(MainActivity host,
                                             String asset, int maxSide)
            throws Exception {
        android.graphics.BitmapFactory.Options bounds =
                new android.graphics.BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (java.io.InputStream in = host.getAssets().open(asset)) {
            android.graphics.BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2)
                >= maxSide) {
            sample *= 2;
        }
        android.graphics.BitmapFactory.Options opts =
                new android.graphics.BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (java.io.InputStream in = host.getAssets().open(asset)) {
            return android.graphics.BitmapFactory.decodeStream(
                    in, null, opts);
        }
    }

    private static LinearLayout aiBackgroundCard(MainActivity host,
                                                 InstalledAiBackgrounds.Item item,
                                                 boolean active, Runnable refresh,
                                                 Runnable dismissDialog) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(0);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
        card.setBackground(UiChrome.looseButtonBg(host.dp(18))); // sem caixa: previa do fundo + nome soltos
        android.widget.ImageView preview = new android.widget.ImageView(host);
        preview.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams pvLp =
                new LinearLayout.LayoutParams(host.dp(54), host.dp(86));
        pvLp.rightMargin = host.dp(12);
        card.addView(preview, pvLp);
        java.io.File previewFile = item.builtin ? null
                : new java.io.File(InstalledAiBackgrounds.dir(host),
                        item.file);
        String previewKey = item.id + "|" + item.file + "|"
                + (previewFile == null ? "builtin"
                        : previewFile.lastModified() + ":"
                                + previewFile.length());
        Bitmap cached = aiPreviewCached(previewKey);
        if (cached != null) {
            preview.setImageBitmap(cached);
        } else {
            try {
                host.ioPool.execute(() -> {
                    android.graphics.Bitmap bmp = null;
                    try {
                        bmp = item.builtin
                                ? decodeAssetSampled(host,
                                        AiBackgrounds.builtinAsset(item.id),
                                        256)
                                : ImageUtil.decodeSampled(previewFile, 256);
                    } catch (Exception ignored) { }
                    if (bmp != null) {
                        aiPreviewPut(previewKey, bmp);
                        final android.graphics.Bitmap done = bmp;
                        host.runOnUiThread(() -> {
                            if (activityAlive(host)
                                    && !done.isRecycled()) {
                                preview.setImageBitmap(done);
                            }
                        });
                    }
                });
            } catch (RuntimeException ignored) { }
        }
        LinearLayout texts = new LinearLayout(host);
        texts.setOrientation(1);
        texts.addView(host.text(item.name + (active ? "  ✓" : ""), 15.0f,
                active ? UiChrome.looseInk(host, true) : Ui.TEXT, true));
        texts.addView(host.text(item.builtin
                        ? "Pré-instalado · " + item.prompt
                        : (item.prompt.isEmpty() ? "Guardado por você" : item.prompt),
                12.0f, active ? UiChrome.looseInk(host, true) : Ui.TEXT_DIM, false));
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (!item.builtin) {
            Button remove = host.chip("Apagar", false);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Apagar fundo " + item.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Apagar fundo " + item.name + "?",
                    active ? "Ele está em uso: o fundo atual continua, "
                            + "só o arquivo sai da pasta "
                            + AiBackgrounds.FOLDER_NAME + "."
                            : "O fundo sai da pasta "
                            + AiBackgrounds.FOLDER_NAME + ". Nada mais muda.",
                    () -> {
                        boolean ok = InstalledAiBackgrounds.remove(host, item);
                        host.toast(ok ? "Fundo apagado: " + item.name
                                : "Não consegui apagar esse fundo.");
                        refresh.run();
                    }));
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, -2);
            removeLp.topMargin = host.dp(6);
            remove.setLayoutParams(removeLp);
            texts.addView(remove);
        }
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.topMargin = host.dp(8);
        card.setLayoutParams(cardLp);
        card.setOnClickListener(v -> {
            dismissDialog.run();
            ThemePhotoController.applyAiBackground(host, item);
        });
        return card;
    }

    /** Teclado do prompt na mao + campo visivel na rolagem. */
    private static void showPromptKeyboard(MainActivity host,
                                           android.widget.EditText prompt) {
        prompt.requestFocus();
        prompt.post(() -> {
            prompt.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, prompt.getWidth(),
                            prompt.getHeight()), false);
            try {
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager)
                                host.getSystemService(
                                        android.content.Context
                                                .INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(prompt,
                            android.view.inputmethod.InputMethodManager
                                    .SHOW_IMPLICIT);
                }
            } catch (Exception ignored) { }
        });
    }

    /** De onde vem a imagem: galeria padrao do celular, pastas do
     *  app ou arquivos. Vale p/ referencia (pedido) e p/ instalar
     *  fundo gerado — mesmo caminho, sem botao morto. */
    private static void showAiImageSource(MainActivity host,
                                          boolean reference,
                                          Runnable dismissDialog) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        final AlertDialog[] holder = new AlertDialog[1];
        String[][] opts = {
            {"📱 Da galeria do celular", "phone"},
            {"🗂️ Das pastas do app", "folders"},
            {"📁 Dos arquivos do celular", "files"},
        };
        for (String[] o : opts) {
            Button b = host.bigButton(o[0], false);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = host.dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                dismissDialog.run();
                if ("phone".equals(o[1])) {
                    if (reference) pickAiReferenceImage(host);
                    else pickAiGalleryImage(host);
                } else if ("folders".equals(o[1])) {
                    askAiFolder(host, reference);
                } else {
                    pickAiFileImage(host, reference);
                }
            });
            box.addView(b);
        }
        holder[0] = host.themedDialog()
                .setTitle(reference ? "🖼️ Imagem de referência"
                        : "📥 Instalar imagem gerada")
                .setView(box)
                .setNegativeButton("✕ Fechar", null)
                .show();
    }

    private static void pickAiGalleryImage(MainActivity host) {
        android.content.Intent intent = new android.content.Intent(
                android.content.Intent.ACTION_PICK);
        intent.setDataAndType(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "image/*");
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivityForResult(intent, MainActivity.REQ_INSTALL_AI_BG);
        } catch (Exception e) {
            pickAiFileImage(host, false);
        }
    }

    private static void pickAiFileImage(MainActivity host, boolean reference) {
        android.content.Intent intent = new android.content.Intent(
                android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivityForResult(intent, reference
                    ? MainActivity.REQ_PICK_AI_REF
                    : MainActivity.REQ_INSTALL_AI_BG);
        } catch (Exception e) {
            host.toast("Nenhum seletor de imagens encontrado no celular.");
            show(host);
        }
    }

    private static void askAiFolder(MainActivity host, boolean reference) {
        if (host.store.topics.isEmpty()) {
            host.toast("Nenhuma pasta ainda.");
            show(host);
            return;
        }
        String[] names = new String[host.store.topics.size()];
        for (int i = 0; i < names.length; i++) {
            Store.Topic tp = host.store.topics.get(i);
            names[i] = tp.name + " (" + tp.images.size() + ")";
        }
        host.themedDialog().setTitle("🗂️ Qual pasta?")
                .setItems(names, (d, which) ->
                        askAiImageInFolder(host, host.store.topics.get(which),
                                reference))
                .setNegativeButton("✕ Fechar", (d, w) -> show(host))
                .show();
    }

    private static void askAiImageInFolder(MainActivity host,
                                           Store.Topic topic,
                                           boolean reference) {
        if (topic.images.isEmpty()) {
            host.toast("Essa pasta está vazia.");
            show(host);
            return;
        }
        android.widget.GridView grid = new ElasticGridView(host);
        grid.setNumColumns(3);
        grid.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        grid.setHorizontalSpacing(host.dp(6));
        grid.setVerticalSpacing(host.dp(6));
        grid.setAdapter(new android.widget.BaseAdapter() {
            @Override public int getCount() { return topic.images.size(); }
            @Override public Object getItem(int i) {
                return i >= 0 && i < topic.images.size()
                        ? topic.images.get(i) : null;
            }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View cv,
                                          android.view.ViewGroup parent) {
                android.widget.ImageView iv = cv instanceof android.widget.ImageView
                        ? (android.widget.ImageView) cv
                        : new android.widget.ImageView(host);
                iv.setLayoutParams(new android.widget.GridView.LayoutParams(
                        -1, host.dp(96)));
                iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                if (i >= 0 && i < topic.images.size()) {
                    host.loadThumbInto(iv, topic.images.get(i));
                }
                return iv;
            }
        });
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < 0 || pos >= topic.images.size()) return;
            if (holder[0] != null) holder[0].dismiss();
            java.io.File src = host.store.imageFile(topic.images.get(pos));
            if (reference) shareAiReferenceFile(host, src);
            else installAiFromAppFolder(host, src);
        });
        holder[0] = host.themedDialog()
                .setTitle(reference ? "🖼️ Escolha a referência"
                        : "📥 Escolha a imagem")
                .setView(grid)
                .setNegativeButton("✕ Fechar", (d, w) -> show(host))
                .show();
    }

    /** Referencia das pastas do app vai p/ conversa pelo provedor
     *  do app (content://.../img/), com o pedido copiado junto. */
    private static void shareAiReferenceFile(MainActivity host,
                                             java.io.File src) {
        String prompt = host.getSharedPreferences("victorcria",
                android.content.Context.MODE_PRIVATE)
                .getString("ai_bg_prompt", "");
        String text = AiBackgrounds.requestText(prompt, true);
        host.copyToClipboard("Pedido de fundo por IA", text);
        android.net.Uri uri = android.net.Uri.parse(
                "content://com.victor.victorcria.novo.pdf/img/"
                        + android.net.Uri.encode(src.getName()));
        android.content.Intent send = new android.content.Intent(
                android.content.Intent.ACTION_SEND);
        send.setType("image/*");
        send.putExtra(android.content.Intent.EXTRA_STREAM, uri);
        send.putExtra(android.content.Intent.EXTRA_TEXT, text);
        send.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivity(android.content.Intent.createChooser(
                    send, "Enviar referência ao Muse"));
        } catch (Exception e) {
            host.toast("Pedido copiado: cole na conversa com o Muse "
                    + "junto da imagem de referência.");
            show(host);
        }
    }

    private static void installAiFromAppFolder(MainActivity host,
                                               java.io.File src) {
        String prompt = host.getSharedPreferences("victorcria",
                android.content.Context.MODE_PRIVATE)
                .getString("ai_bg_prompt", "");
        if (!beginDownload(host, "fundo-ia:" + src.getAbsolutePath()))
            return;
        try {
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = InstalledAiBackgrounds
                            .installFromFile(host, src, prompt);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage());
                } finally {
                    endDownload("fundo-ia:" + src.getAbsolutePath());
                }
                final String done = message;
                host.runOnUiThread(() -> {
                    if (!activityAlive(host)) return;
                    host.toast(done);
                    if (!host.socialWebOpen
                            && host.tab == MainActivity.TAB_THEME_STORE) {
                        show(host);
                    }
                });
            });
        } catch (RuntimeException e) {
            endDownload("fundo-ia:" + src.getAbsolutePath());
        }
    }

    private static void pickAiReferenceImage(MainActivity host) {
        android.content.Intent intent = new android.content.Intent(
                android.content.Intent.ACTION_PICK);
        intent.setDataAndType(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "image/*");
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivityForResult(intent, MainActivity.REQ_PICK_AI_REF);
        } catch (Exception e) {
            android.content.Intent doc = new android.content.Intent(
                    android.content.Intent.ACTION_OPEN_DOCUMENT);
            doc.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            doc.setType("image/*");
            doc.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                host.startActivityForResult(doc, MainActivity.REQ_PICK_AI_REF);
            } catch (Exception e2) {
                host.toast("Nenhum seletor de imagens encontrado no celular.");
                show(host);
            }
        }
    }

    private static String blurLabelText(int level) {
        return level <= 0 ? "Desfoque do fundo: nítido"
                : "Desfoque do fundo: " + level + "%";
    }

    private static TextView sectionTitle(MainActivity host, String title) {
        TextView t = host.text(title, 15.0f, Ui.TEXT, true);
        t.setPadding(0, host.dp(18), 0, host.dp(2));
        return t;
    }

}
