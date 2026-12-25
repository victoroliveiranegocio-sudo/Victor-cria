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
 * Loja interna de temas: temas prontos com prévia desenhada (aplicar
 * com um toque) e controles separados para mesclar cada dimensão da
 * aparência — forma dos botões, ícones, fonte, pastas e transição.
 * Tudo grátis e dentro do app; fontes são as do sistema Android
 * mais fontes livres embutidas no APK (OFL 1.1, sem rede — ver
 * FONTES-LICENCAS.md).
 */
final class ThemeStore {
    private ThemeStore() { }

    private static final String[][] DIMENSIONS = {
        {"Forma dos botões e cartões", "Atual arredondada", "Quadrada", "Suave"},
        {"Ícones (sem moldura)", "VICTOR CRIA (desenho próprio)"},
        {"Fonte", "Sistema", "Serifada", "Monoespaçada", "Casual", "Cursiva", "Condensada",
                "Manrope (embutida)", "Lora serifada (embutida)",
                "JetBrains Mono (embutida)", "Caveat manuscrita (embutida)"},
        {"Pastas", "Atual arredondada", "Quadradas", "Redondas", "Panorâmicas (fotos dentro)"},
        {"Transição de telas", "Atual (deslize + fade)", "Fade", "Deslize", "Zoom", "Sem animação",
                "Subir suave", "Deslize vertical", "Expandir do centro", "Esmaecer cruzado",
                "Deslize diagonal", "Virar página", "Assentar suave", "Íris"},
        {"Fundo da tela", "Do tema (sem estampa)", "Esferas suaves", "Gradiente de paisagem", "Geométrico", "Ondas translúcidas", "Brilho quente", "Editorial fosco", "Grade modular"},
        {"Tela de início", "Atual", "Relógio grande translúcido"},
    };

    // Prévia dos temas prontos: mockup de celular grande o
    // bastante para identificar o estilo só de olhar (capa,
    // foto, nome, cartões, botões e navegação naquele tema),
    // em grade de 2 colunas legível — nunca o quadradinho
    // abstrato antigo de 86dp.
    static final int PRESET_GRID_COLUMNS = 2;
    static final float PRESET_PREVIEW_ASPECT = 1.52f; // altura/largura do mockup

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
    // previa ao vivo da aba (coluna esquerda); as opcoes da
    // aba/submenus ficam a direita em todas as configuracoes
    private static VisualTuningPreview livePreview = null;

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

    /** Rascunho de cor (dialogo personalizado) na previa. */
    static void updateLivePreviewColors(int bg, int surface,
                                        int accent) {
        if (livePreview != null) {
            livePreview.setDraftColors(bg, surface, accent);
        }
    }

    /** Cancela rascunhos da previa (dialogo fechado). */
    static void clearLivePreviewDrafts() {
        if (livePreview != null) livePreview.syncWithApplied();
    }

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
        // previa ao vivo a esquerda + opcoes a direita, em
        // todas as configuracoes: a simulacao fica fixa
        // enquanto as opcoes rolam, refletindo a modificacao
        // na hora (aplicada ou rascunho do arrasto)
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(0);
        int screenWDp = Math.round(host.getResources()
                .getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        LinearLayout previewPane = new LinearLayout(host);
        previewPane.setOrientation(1);
        previewPane.setPadding(host.dp(12), host.dp(8),
                host.dp(2), host.dp(12));
        TextView previewLabel = host.text("Prévia ao vivo",
                12.5f, Ui.TEXT_DIM, true);
        previewLabel.setGravity(android.view.Gravity.CENTER);
        previewPane.addView(previewLabel);
        livePreview = new VisualTuningPreview(host);
        livePreview.syncWithApplied();
        LinearLayout.LayoutParams previewLp =
                new LinearLayout.LayoutParams(-1, 0, 1.0f);
        previewLp.topMargin = host.dp(6);
        previewPane.addView(livePreview, previewLp);
        body.addView(previewPane, new LinearLayout.LayoutParams(
                host.dp(StorePreviewLayout
                        .previewWidthDp(screenWDp)), -1));
        ScrollView scroll = new ElasticScrollView(host);
        host.currentScrollView = scroll;
        scroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> savedStoreScrollY = y);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(10), host.dp(8), host.dp(12), host.dp(32));
        scroll.addView(box);
        body.addView(scroll,
                new LinearLayout.LayoutParams(0, -1, 1.0f));
        screenLayout.addView(body,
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
            if (livePreview != null) {
                livePreview.syncWithApplied();
                // previa viva segue a secao em edicao
                livePreview.setFocusSection(openSection);
            }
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
                TransitionAnim.applyEnter(host, box, dir, true);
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
            case "temas":
                buildPresets(host, box, refresh, dismissDialog);
                break;
            case "geracao-ia":
                box.addView(sectionTitle(host, "✨ Geração por IA"));
                addAiBackgroundSection(host, box, refresh, dismissDialog);
                addBlurBar(host, box);
                break;
            case "tamanho-saturacao":
                buildVisualTuning(host, box, refresh);
                break;
            case "estilo-popup":
                buildPopupStyle(host, box, refresh);
                break;
            case "estilo-menu":
                buildMenuStyle(host, box, refresh);
                break;
            case "cores":
                ThemeDialogs.buildColorsSection(host, box, refresh);
                break;
            default:
                if (openSection.startsWith("dim-")) {
                    int d = Integer.parseInt(openSection.substring(4));
                    buildDimension(host, box, refresh, dismissDialog, d);
                    if (d == 2) {
                        box.addView(host.text("Embutidas são livres (OFL 1.1).",
                                12.0f, Ui.TEXT_DIM, false));
                    }
                } else {
                    openSection = null;
                    buildSectionList(host, box, refresh, dismissDialog);
                }
                break;
        }
    }

    /** Lista reduzida da loja: um botao por funcao, com o valor
     *  atual; tocar abre so aquela secao. */
    private static void buildSectionList(MainActivity host, LinearLayout box,
                                         Runnable refresh, Runnable dismissDialog) {
        box.addView(host.text("Loja de temas", 17.0f, Ui.TEXT, true));
        box.addView(host.text("Toque numa função. Vale na hora.",
                12.5f, Ui.TEXT_DIM, false));
        String presetName = !Appearance.installedPresetId.isEmpty()
                ? "tema instalado"
                : (Appearance.preset >= 0
                        && Appearance.preset < Appearance.PRESETS.length
                        ? Appearance.PRESETS[Appearance.preset].name : "");
        addSectionButton(host, box, refresh, "🎨 Temas prontos", presetName, "temas");
        for (int d = 0; d < DIMENSIONS.length; d++) {
            if (d == 5) {
                addSectionButton(host, box, refresh, "🖼️ Fundo da tela",
                        host.themePhotoActive ? "imagem em uso"
                                : DIMENSIONS[d][Appearance.dimensionValue(d) + 1],
                        "dim-5");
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
                continue;
            }
            String summary = DIMENSIONS[d][Appearance.dimensionValue(d) + 1];
            if (d == 1 && !Appearance.installedIconPackId.isEmpty()) {
                summary = "pacote de ícones em uso";
            }
            if (d == 2 && !Appearance.installedFontId.isEmpty()) {
                summary = "fonte instalada em uso";
            }
            addSectionButton(host, box, refresh, DIMENSIONS[d][0], summary,
                    "dim-" + d);
        }
        addSectionButton(host, box, refresh,
                "🌊 Estilo do menu",
                MenuChromePolicy.menuStyleName(
                        Appearance.menuStyle),
                "estilo-menu");
        addSectionButton(host, box, refresh,
                "🪟 Estilo do menu popup",
                MenuChromePolicy.popupStyleName(
                        Appearance.popupStyle),
                "estilo-popup");
        addSectionButton(host, box, refresh,
                "🎚️ Tamanho e saturação",
                "menu " + Appearance.navIconPercent
                        + "% · abas " + Appearance.tabIconPercent
                        + "% · últimos acessos "
                        + Appearance.recentIconPercent
                        + "% · saturação "
                        + Appearance.saturationPercent + "%",
                "tamanho-saturacao");
        addSectionButton(host, box, refresh, "🎨 Cores do app",
                host.themePhotoActive ? "tema por foto" : "", "cores");
    }

    private static void addSectionButton(MainActivity host, LinearLayout box,
                                         Runnable refresh, String title,
                                         String summary, String section) {
        Button b = host.bigButton(title
                + (summary == null || summary.isEmpty() ? "" : " · " + summary)
                + "  ›", false);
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


    /** Estilo do menu popup: dimensao mesclavel — atual
     *  mesclado reflexivo ou vidro fosco translucido (cartao
     *  arredondado sobre o desfoque, fio de luz no contorno),
     *  sempre na cor/fonte/tema atuais. Previa ao vivo a
     *  esquerda mostra o popup no estilo escolhido. */
    private static void buildPopupStyle(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(host.text("Estilo do menu popup",
                17.0f, Ui.TEXT, true));
        box.addView(host.text(
                "Vale para submenus e diálogos, na cor, fonte "
                        + "e tema atuais. Mescla com o resto.",
                12.5f, Ui.TEXT_DIM, false));
        String[] names = {
                MenuChromePolicy.popupStyleName(
                        MenuChromePolicy.POPUP_CURRENT),
                MenuChromePolicy.popupStyleName(
                        MenuChromePolicy.POPUP_GLASS)};
        String[] descs = {
                "Mescla reflexiva das cores do fundo",
                "Cartão translúcido sobre o desfoque, "
                        + "com fio de luz no contorno"};
        for (int i = 0; i < names.length; i++) {
            final int style = i;
            boolean selected = Appearance.popupStyle == style;
            Button chip = host.chip(
                    (selected ? "✓ " : "") + names[i]
                            + " · " + descs[i], selected);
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
                if (Appearance.popupStyle == style) return;
                Appearance.setPopupStyle(host, style);
                if (livePreview != null) {
                    livePreview.syncWithApplied();
                }
                host.render();
                refresh.run();
            });
            box.addView(chip);
        }
    }

    /** Estilo do menu: dimensao mesclavel — atual (tela
     *  total + popup) ou VICTOR 001, rodape ondulado com
     *  gradiente de transparencia real, abas lado a lado e
     *  a selecionada subindo e crescendo sem borda, com o recorte
     *  deslizando atras. Previa ao vivo a esquerda mostra
     *  o rodape no estilo escolhido; vale na hora. */
    private static void buildMenuStyle(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(host.text("Estilo do menu",
                17.0f, Ui.TEXT, true));
        box.addView(host.text(
                "Temas prontos e instalados acompanham a "
                        + "estética VICTOR 001 nas cores e "
                        + "fonte de cada um; aqui dá para "
                        + "voltar ao atual sem desmontar o tema.",
                12.5f, Ui.TEXT_DIM, false));
        String[] names = {
                MenuChromePolicy.menuStyleName(
                        MenuChromePolicy.MENU_CURRENT),
                MenuChromePolicy.menuStyleName(
                        MenuChromePolicy.MENU_WAVE_FOOTER)};
        String[] descs = {
                "Tela total, submenus no popup",
                "Rodapé ondulado: prévia da aba na "
                        + "capa, toque de novo expande"};
        for (int i = 0; i < names.length; i++) {
            final int style = i;
            boolean selected = Appearance.menuStyle == style;
            Button chip = host.chip(
                    (selected ? "✓ " : "") + names[i]
                            + " · " + descs[i], selected);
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
                if (Appearance.menuStyle == style) return;
                Appearance.setMenuStyle(host, style);
                if (livePreview != null) {
                    livePreview.syncWithApplied();
                }
                host.render();
                refresh.run();
            });
            box.addView(chip);
        }
    }

    /**
     * Tamanho e saturação: quatro ajustes separados — ícones do
     * menu, ícones das abas/menus, ícones dos últimos acessos
     * e saturação da interface — com simulação da tela do app
     * em tempo real. Mexer num não mistura nos outros; mídia
     * continua fiel, sem filtro.
     */
    private static void buildVisualTuning(MainActivity host,
            LinearLayout box, Runnable refresh) {
        Appearance.load(host);
        box.addView(host.text("Tamanho e saturação",
                17.0f, Ui.TEXT, true));
        box.addView(host.text(
                "Arraste e veja na prévia ao lado. Cada ajuste "
                        + "é separado; imagens e PDF ficam fiéis.",
                12.5f, Ui.TEXT_DIM, false));
        final int[] draft = {
                Appearance.navIconPercent,
                Appearance.tabIconPercent,
                Appearance.recentIconPercent,
                Appearance.saturationPercent};
        // a simulacao e a previa ao vivo da coluna esquerda:
        // arrastar atualiza ela na hora, sem reconstruir
        final VisualTuningPreview preview = livePreview != null
                ? livePreview : new VisualTuningPreview(host);
        preview.setValues(draft[0], draft[1], draft[2], draft[3]);

        final Runnable[] applyLive = new Runnable[1];
        applyLive[0] = () -> {
            Appearance.setNavIconPercent(host, draft[0]);
            Appearance.setTabIconPercent(host, draft[1]);
            Appearance.setRecentIconPercent(host, draft[2]);
            Appearance.setSaturationPercent(host, draft[3]);
            host.applySavedTheme();
            host.refreshFloatingThemeSurfaces();
        };
        addTuningSlider(host, box, "Ícones do menu",
                VisualTuning.ICON_MIN_PERCENT,
                VisualTuning.ICON_MAX_PERCENT, 0, draft, preview,
                applyLive[0], refresh);
        addTuningSlider(host, box, "Ícones das abas e menus",
                VisualTuning.ICON_MIN_PERCENT,
                VisualTuning.ICON_MAX_PERCENT, 1, draft, preview,
                applyLive[0], refresh);
        addTuningSlider(host, box, "Ícones dos últimos acessos",
                VisualTuning.ICON_MIN_PERCENT,
                VisualTuning.ICON_MAX_PERCENT, 2, draft, preview,
                applyLive[0], refresh);
        addTuningSlider(host, box, "Saturação da interface",
                VisualTuning.SATURATION_MIN_PERCENT,
                VisualTuning.SATURATION_MAX_PERCENT, 3, draft,
                preview, applyLive[0], refresh);

        Button reset = host.bigButton(
                "Voltar ao padrão", false);
        LinearLayout.LayoutParams resetLp =
                new LinearLayout.LayoutParams(-1, -2);
        resetLp.topMargin = host.dp(14);
        reset.setLayoutParams(resetLp);
        reset.setOnClickListener(v -> {
            draft[0] = VisualTuning.ICON_DEFAULT_PERCENT;
            draft[1] = VisualTuning.ICON_DEFAULT_PERCENT;
            draft[2] = VisualTuning.ICON_DEFAULT_PERCENT;
            draft[3] = VisualTuning.SATURATION_DEFAULT_PERCENT;
            applyLive[0].run();
            host.render();
        });
        box.addView(reset);
    }

    private static void addTuningSlider(MainActivity host,
            LinearLayout box, String title, int min, int max,
            int index, int[] draft, VisualTuningPreview preview,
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
                        // simulação em tempo real, sem
                        // reconstruir a seção no meio do arrasto
                        preview.setValues(draft[0], draft[1],
                                draft[2], draft[3]);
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

    private static void buildPresets(MainActivity host, LinearLayout box,
                                     Runnable refresh, Runnable dismissDialog) {
        box.addView(host.text("Temas prontos", 17.0f, Ui.TEXT, true));
        box.addView(host.text("Compare pelo mockup de celular: é assim que a tela fica. "
                        + "Um toque aplica; depois mescle do seu jeito.",
                12.5f, Ui.TEXT_DIM, false));
        Bitmap[] images = previewImages(host);
        // grade de 2 colunas: cada tema com mockup rico e
        // identificável antes de aplicar, nome e descrição
        // legíveis embaixo
        for (int i = 0; i < Appearance.PRESETS.length; i += PRESET_GRID_COLUMNS) {
            LinearLayout row = presetGridRow(host);
            for (int c = 0; c < PRESET_GRID_COLUMNS; c++) {
                int idx = i + c;
                if (idx >= Appearance.PRESETS.length) {
                    row.addView(new View(host),
                            new LinearLayout.LayoutParams(0, 1, 1.0f));
                    continue;
                }
                Appearance.Preset preset = Appearance.PRESETS[idx];
                boolean active = Appearance.preset == idx
                        && Appearance.installedPresetId.isEmpty();
                LinearLayout card = presetCard(host, preset, active, images, null, "");
                card.setOnClickListener(v -> {
                    if (Appearance.preset == idx
                            && Appearance.installedPresetId.isEmpty())
                        return; // já ativo: sem render à toa
                    Appearance.applyPreset(host, idx);
                    host.render();
                    host.toast("Tema aplicado: " + preset.name);
                    refresh.run();
                });
                addPresetGridCell(host, row, card, c);
            }
            box.addView(row);
        }

        addInstalledPresets(host, box, refresh, images);
        addMoreThemesButton(host, box, refresh, dismissDialog);

    }

    private static LinearLayout presetGridRow(MainActivity host) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = host.dp(10);
        row.setLayoutParams(lp);
        return row;
    }

    private static void addPresetGridCell(MainActivity host, LinearLayout row,
                                          View card, int column) {
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(0, -2, 1.0f);
        if (column > 0) lp.leftMargin = host.dp(10);
        card.setLayoutParams(lp);
        row.addView(card);
    }

    /** Cartão de tema pronto/instalado: mockup de celular rico
     *  em cima, nome e descrição legíveis embaixo. */
    private static LinearLayout presetCard(MainActivity host,
                                           Appearance.Preset preset,
                                           boolean active,
                                           Bitmap[] images,
                                           Button remove,
                                           String effectiveInstalledFontId) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(10));
        card.setBackground(UiChrome.looseButtonBg(host.dp(18))); // sem caixa: mockup + nome soltos
        String profileName = host.store.profileName == null
                || host.store.profileName.trim().isEmpty()
                ? "Victor" : host.store.profileName.trim();
        String profileFocus = host.store.profileFocus == null
                ? "" : host.store.profileFocus.trim();
        PresetPreview preview = new PresetPreview(host, preset,
                images == null ? null : images[0],
                images == null ? null : images[1],
                profileName, profileFocus, effectiveInstalledFontId);
        card.addView(preview, new LinearLayout.LayoutParams(-1, -2));
        TextView name = host.text(preset.name + (active ? "  ✓" : ""), 15.0f,
                active ? UiChrome.looseInk(host, true) : Ui.TEXT, true);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, host.dp(8), 0, 0);
        card.addView(name);
        TextView desc = host.text(preset.desc, 11.5f,
                active ? UiChrome.looseInk(host, true) : Ui.TEXT_DIM, false);
        desc.setMaxLines(3);
        desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(desc);
        if (active) {
            TextView badge = host.text("Em uso", 11.0f, UiChrome.looseInk(host, true), true);
            badge.setPadding(0, host.dp(4), 0, 0);
            card.addView(badge);
        }
        if (remove != null) {
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-1, -2);
            removeLp.topMargin = host.dp(8);
            remove.setLayoutParams(removeLp);
            card.addView(remove);
        }
        card.setContentDescription(host.accessibilityOn()
                ? "Aplicar tema " + preset.name + ". " + preset.desc
                + (active ? ". Tema em uso." : "") : null);
        return card;
    }

    /** Capa e foto reais do perfil para o mockup (decodificadas
     *  uma vez e compartilhadas por todas as prévias); sem elas,
     *  a prévia desenha o olho de capa e a inicial do avatar. */
    static Bitmap previewCover(MainActivity host) {
        return previewImages(host)[0];
    }

    static Bitmap previewPhoto(MainActivity host) {
        return previewImages(host)[1];
    }

    // decodificadas uma vez por carimbo do arquivo: a
    // previa viva redesenha em laco e nao pode reler a
    // foto/capa do disco a cada quadro nem a cada arrasto
    private static Bitmap previewCoverCache;
    private static Bitmap previewPhotoCache;
    private static long previewCoverStamp = Long.MIN_VALUE;
    private static long previewPhotoStamp = Long.MIN_VALUE;

    private static long previewStamp(java.io.File f) {
        return f.lastModified() * 31L + f.length();
    }

    private static Bitmap[] previewImages(MainActivity host) {
        Bitmap cover = host.coverCache;
        if (cover != null && cover.isRecycled()) cover = null;
        if (cover == null) {
            long stamp = previewStamp(
                    host.store.profileCoverFile());
            if (previewCoverCache != null
                    && !previewCoverCache.isRecycled()
                    && stamp == previewCoverStamp) {
                cover = previewCoverCache;
            } else {
                try {
                    cover = ImageUtil.decodeSampled(
                            host.store.profileCoverFile(), 480);
                } catch (Exception ignored) { cover = null; }
                previewCoverCache = cover;
                previewCoverStamp = stamp;
            }
        }
        long photoStamp = previewStamp(
                host.store.profilePhotoFile());
        Bitmap photo;
        if (previewPhotoCache != null
                && !previewPhotoCache.isRecycled()
                && photoStamp == previewPhotoStamp) {
            photo = previewPhotoCache;
        } else {
            try {
                photo = ImageUtil.decodeSampled(
                        host.store.profilePhotoFile(), 240);
            } catch (Exception ignored) { photo = null; }
            previewPhotoCache = photo;
            previewPhotoStamp = photoStamp;
        }
        return new Bitmap[]{cover, photo};
    }

    private static void buildDimension(MainActivity host, LinearLayout box,
                                       Runnable refresh, Runnable dismissDialog,
                                       int d) {
        final int dim = d;
        box.addView(sectionTitle(host, DIMENSIONS[d][0]));
        if (dim == 1) {
            // um só estilo embutido (chip desenhado em
            // addInstalledIconPacks) + pacotes instalados abaixo
            box.addView(host.text("Um só estilo embutido, bem desenhado. Pacotes instalados continuam abaixo.",
                    12.0f, Ui.TEXT_DIM, false));
            addInstalledIconPacks(host, box, refresh, dismissDialog);
            return;
        }
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(1);
        for (int o = 1; o < DIMENSIONS[d].length; o++) {
            final int value = o - 1;
            boolean selected = Appearance.dimensionValue(dim) == value
                    && !(dim == 5 && host.themePhotoActive)
                    && !(dim == 2 && !Appearance.installedFontId.isEmpty());
            Button chip = host.chip(DIMENSIONS[d][o], selected);
            chip.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            if (dim == 1) { // ícone: o botão mostra o glifo de verdade no estilo
                int savedStyle = Appearance.iconStyle;
                String savedPack = Appearance.installedIconPackId;
                try {
                    Appearance.iconStyle = value;
                    // prévia do estilo desenhado, mesmo com pacote em uso
                    Appearance.installedIconPackId = "";
                    chip.setCompoundDrawables(AppIcons.forGlyph(
                            AppIcons.PALETTE, host.dp(30),
                            0),
                            null, null, null);
                    chip.setCompoundDrawablePadding(host.dp(10));
                } finally {
                    Appearance.iconStyle = savedStyle;
                    Appearance.installedIconPackId = savedPack;
                }
            }
            if (dim == 2) { // fonte: o próprio botão mostra a fonte
                int saved = Appearance.font;
                String savedInstalled = Appearance.installedFontId;
                try {
                    Appearance.font = value;
                    // sem limpar a instalada, todos os botões
                    // mostravam a fonte instalada
                    Appearance.installedFontId = "";
                    chip.setTypeface(Appearance.typeface(false));
                } finally {
                    Appearance.font = saved;
                    Appearance.installedFontId = savedInstalled;
                }
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = host.dp(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (dim == 5) {
                    // fundo: estampa/"do tema" troca a imagem de
                    // fundo (arquivo e desfoque ficam salvos)
                    if (!host.themePhotoActive
                            && Appearance.dimensionValue(dim) == value) return;
                    ThemePhotoController.deactivateBackgroundImage(host);
                    Appearance.setDimension(host, dim, value);
                    host.render();
                    refresh.run();
                    return;
                }
                // fonte embutida já salva mas com instalada ativa:
                // tocar nela volta para a embutida (não é no-op)
                if (Appearance.dimensionValue(dim) == value
                        && !(dim == 2
                                && !Appearance.installedFontId.isEmpty()))
                    return;
                Appearance.setDimension(host, dim, value);
                host.render();
                refresh.run();
            });
            row.addView(chip);
        }
        box.addView(row);
        if (dim == 1) addInstalledIconPacks(host, box, refresh, dismissDialog);
        if (dim == 2) addInstalledFonts(host, box, refresh);
        if (dim == 5) addBackgroundImageControls(host, box, refresh, dismissDialog);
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

    /** Temas instalados: mesmo mockup rico dos prontos, em
     *  grade de 2 colunas, com remover. */
    private static void addInstalledPresets(MainActivity host, LinearLayout box,
                                            Runnable refresh, Bitmap[] images) {
        java.util.List<InstalledThemes.InstalledPreset> installed =
                InstalledThemes.presets(host);
        if (installed.isEmpty()) return;
        box.addView(sectionTitle(host, "Temas instalados"));
        for (int i = 0; i < installed.size(); i += PRESET_GRID_COLUMNS) {
            LinearLayout row = presetGridRow(host);
            for (int c = 0; c < PRESET_GRID_COLUMNS; c++) {
                int idx = i + c;
                if (idx >= installed.size()) {
                    row.addView(new View(host),
                            new LinearLayout.LayoutParams(0, 1, 1.0f));
                    continue;
                }
                InstalledThemes.InstalledPreset p = installed.get(idx);
                boolean active = p.id.equals(Appearance.installedPresetId);
                Appearance.Preset previewPreset = new Appearance.Preset(p.name, p.desc,
                        p.shape, p.icon, p.font, p.folder, p.transition,
                        p.backdrop, p.clock, p.bg, p.surface, p.accent);
                Button remove = host.chip("Remover", false);
                remove.setContentDescription(host.accessibilityOn()
                        ? "Remover tema instalado " + p.name : null);
                remove.setOnClickListener(v -> confirmRemove(host,
                        "Remover tema " + p.name + "?",
                        active ? "Ele está aplicado: o visual atual continua "
                                + "como mescla sua, só o tema sai da loja."
                                : "O tema sai da loja. Nada mais muda.",
                        () -> {
                            try {
                                InstalledThemes.removePreset(host, p);
                                host.toast("Tema removido: " + p.name);
                            } catch (Exception e) {
                                host.toast("Não consegui remover esse tema.");
                            }
                            host.render();
                            refresh.run();
                        }));
                LinearLayout card = presetCard(host, previewPreset, active,
                        images, remove, p.fontId == null ? "" : p.fontId);
                card.setOnClickListener(v -> {
                    if (active) return;
                    InstalledThemes.applyPreset(host, p);
                    host.render();
                    host.toast("Tema aplicado: " + p.name);
                    refresh.run();
                });
                addPresetGridCell(host, row, card, c);
            }
            box.addView(row);
        }
    }

    /** Pacotes de ícones instalados na dimensão Ícones, com prévia,
     *  remover e o botão "+ ícones". Dimensão independente: o pacote
     *  em uso combina com qualquer tema aplicado (o desenho próprio
     *  do app vale para os glifos que o pacote não traz);
     *  trocar de tema não troca os ícones e vice-versa. */
    private static void addInstalledIconPacks(MainActivity host, LinearLayout box,
                                              Runnable refresh, Runnable dismissDialog) {
        boolean drawnSelected = Appearance.installedIconPackId.isEmpty();
        Button drawn = host.chip("VICTOR CRIA (desenho próprio)", drawnSelected);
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
                    host.dp(30), drawnSelected ? Ui.ACCENT : Ui.SURFACE_ALT),
                    null, null, null);
            drawn.setCompoundDrawablePadding(host.dp(10));
        } finally {
            Appearance.installedIconPackId = savedPackForDrawn;
        }
        drawn.setContentDescription(host.accessibilityOn()
                ? "Usar o desenho próprio do app" : null);
        drawn.setOnClickListener(v -> {
            if (drawnSelected) return;
            InstalledIconPacks.clearPack(host);
            host.render();
            host.toast("Ícones do app de volta (o tema continua o mesmo).");
            refresh.run();
        });
        box.addView(drawn);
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
                    selected ? "Ele está em uso: voltam os ícones "
                            + "desenhados do app. O tema continua o mesmo."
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
                    selected ? "Ele está em uso: voltam os ícones "
                            + "desenhados do app. O tema continua o mesmo."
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
            row.setBackground(UiChrome.looseButtonBg(host.dp(14))); // sem caixa: icone + nome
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
                Appearance.preset = -1;
                Appearance.installedPresetId = "";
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
                // previa ao vivo acompanha o arrasto sem atraso
                // (aplicar no app continua ao soltar, sem
                // redecodificar a foto a cada pixel do dedo)
                if (livePreview != null) {
                    livePreview.setBlurDraft(prog);
                }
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
    private static final long AI_PREVIEW_CACHE_MAX = 8L * 1024 * 1024;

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
        card.setBackground(UiChrome.looseButtonBg(host.dp(18))); // sem caixa: mockup + nome soltos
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

    /** Mockup de celular do tema pronto, como nas referências
     *  de layout: moldura de aparelho, capa com olho/desenho
     *  (a capa real do perfil quando existe), foto de perfil,
     *  nome e foco, botões das abas, cartão "Estudando agora",
     *  faixa de pastas e navegação inferior — tudo nas cores,
     *  forma, fonte, estampa e acento daquele tema, para
     *  identificar o estilo só de olhar, antes de aplicar. */
    static final class PresetPreview extends View {
        private final Appearance.Preset preset;
        private final Bitmap cover;
        private final Bitmap photo;
        private final String profileName;
        private final String profileFocus;
        private final String effectiveInstalledFontId;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PresetPreview(Context ctx, Appearance.Preset preset,
                      Bitmap cover, Bitmap photo,
                      String profileName, String profileFocus,
                      String effectiveInstalledFontId) {
            super(ctx);
            this.preset = preset;
            this.cover = cover;
            this.photo = photo;
            this.profileName = profileName == null || profileName.isEmpty()
                    ? "Victor" : profileName;
            this.profileFocus = profileFocus == null ? "" : profileFocus;
            this.effectiveInstalledFontId =
                    effectiveInstalledFontId == null
                            ? "" : effectiveInstalledFontId;
            setContentDescription("Prévia do tema " + preset.name);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            if (width <= 0) {
                width = Math.round(140 * getResources()
                        .getDisplayMetrics().density);
            }
            // proporção fixa de celular em qualquer largura de
            // tela: o conteúdo do mockup nunca se sobrepõe
            setMeasuredDimension(width,
                    Math.round(width * PRESET_PREVIEW_ASPECT));
        }

        private float radius(int base, float u) {
            int saved = Appearance.shape;
            try {
                Appearance.shape = preset.shape;
                return Math.min(Appearance.radiusFor(base), 28) * u;
            } finally {
                Appearance.shape = saved;
            }
        }

        private Typeface presetTypeface(boolean bold) {
            int savedFont = Appearance.font;
            String savedInstalled = Appearance.installedFontId;
            try {
                Appearance.font = preset.font;
                // estado efetivo pós-aplicação: preset instalado
                // usa a fonte dele; embutido, nenhuma instalada
                Appearance.installedFontId = effectiveInstalledFontId;
                return Appearance.typeface(bold);
            } finally {
                Appearance.font = savedFont;
                Appearance.installedFontId = savedInstalled;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float u = w / 100f;
            float H = h / u; // altura em unidades (largura = 100)
            int bg = Color.parseColor(preset.bg);
            int surface = Color.parseColor(preset.surface);
            int accent = Color.parseColor(preset.accent);
            // previa ja com o grading analogico de 4 pontos:
            // tema pronto mescla com as cores da tela inicial
            if (getContext() instanceof MainActivity) {
                MainActivity host = (MainActivity) getContext();
                // com papel de parede, a previa mostra a
                // paleta gerada da imagem, igual a real
                int[] graded = UiChrome.hasBackgroundImage(host)
                        ? AnalogousGrading.gradePaletteFromImage(
                                bg, surface, accent,
                                UiChrome.backgroundBlendColors(host))
                        : AnalogousGrading.gradePalette(
                                bg, surface, accent,
                                new int[]{bg, surface, accent,
                                        TetradicColor.rotateHue(
                                                accent, 60f),
                                        TetradicColor.rotateHue(
                                                accent, 180f)});
                bg = graded[0];
                surface = graded[1];
                accent = graded[2];
            }
            boolean light = ColorUtil.luminance(bg) > 0.55f;
            int ink = light ? 0xFF1A1A1A : Color.WHITE;
            int dim = ColorUtil.withAlpha(ink, 165);
            int cardInk = ColorUtil.luminance(surface) > 0.55f
                    ? 0xFF1A1A1A : Color.WHITE;
            int cardDim = ColorUtil.withAlpha(cardInk, 165);
            float cardR = radius(18, u);

            // moldura do celular
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0B0B0D);
            canvas.drawRoundRect(new RectF(1 * u, 1 * u, 99 * u, h - 1 * u),
                    14 * u, 14 * u, paint);

            // tela recortada dentro da moldura
            RectF screen = new RectF(4.5f * u, 4.5f * u, 95.5f * u, h - 4.5f * u);
            canvas.save();
            android.graphics.Path screenPath = new android.graphics.Path();
            screenPath.addRoundRect(screen, 10 * u, 10 * u,
                    android.graphics.Path.Direction.CW);
            canvas.clipPath(screenPath);
            paint.setColor(bg);
            canvas.drawRect(screen, paint);
            drawBackdrop(canvas, u, H, bg, surface, accent, ink);

            // barra de status + câmera
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(4.6f * u);
            paint.setColor(dim);
            canvas.drawText("9:41", 9 * u, 10.5f * u, paint);
            paint.setColor(ColorUtil.withAlpha(ink, 70));
            canvas.drawRoundRect(new RectF(41 * u, 6.2f * u, 59 * u, 9.4f * u),
                    2 * u, 2 * u, paint);
            for (int i = 0; i < 3; i++) {
                paint.setColor(ColorUtil.withAlpha(ink, 150));
                canvas.drawCircle((82 + i * 4.5f) * u, 8.6f * u, 1.1f * u, paint);
            }

            // cabeçalho: marca + menu
            paint.setTypeface(presetTypeface(true));
            paint.setColor(ink);
            drawFittedText(canvas, "VICTOR CRIA", 9 * u, 17 * u,
                    58 * u, 5.6f * u, Paint.Align.LEFT);
            paint.setColor(dim);
            for (int i = 0; i < 3; i++) {
                canvas.drawRoundRect(new RectF(84 * u, (12.6f + i * 2.6f) * u,
                        91 * u, (13.7f + i * 2.6f) * u), u, u, paint);
            }

            // capa com olho/desenho (capa real quando existe)
            RectF coverRect = new RectF(8 * u, 20 * u, 92 * u, 52 * u);
            if (cover != null && !cover.isRecycled()) {
                drawBitmapCrop(canvas, cover, coverRect, cardR);
            } else {
                drawEyeCover(canvas, u, coverRect, bg, surface, accent, ink);
            }
            if (preset.clock) {
                paint.setTypeface(Typeface.create(
                        "sans-serif-condensed", Typeface.NORMAL));
                paint.setTextAlign(Paint.Align.RIGHT);
                paint.setTextSize(10 * u);
                paint.setColor(ColorUtil.withAlpha(Color.WHITE, 205));
                canvas.drawText("11:17", 88 * u, 31 * u, paint);
            }

            // foto de perfil sobre a capa + nome e foco
            float avatarCx = 21 * u, avatarCy = 56 * u, avatarR = 10.5f * u;
            paint.setColor(bg);
            canvas.drawCircle(avatarCx, avatarCy, avatarR + 1.6f * u, paint);
            if (photo != null && !photo.isRecycled()) {
                canvas.save();
                android.graphics.Path circle = new android.graphics.Path();
                circle.addCircle(avatarCx, avatarCy, avatarR,
                        android.graphics.Path.Direction.CW);
                canvas.clipPath(circle);
                drawBitmapCrop(canvas, photo, new RectF(
                        avatarCx - avatarR, avatarCy - avatarR,
                        avatarCx + avatarR, avatarCy + avatarR), 0);
                canvas.restore();
            } else {
                paint.setColor(surface);
                canvas.drawCircle(avatarCx, avatarCy, avatarR, paint);
                paint.setTypeface(presetTypeface(true));
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(10 * u);
                paint.setColor(accent);
                canvas.drawText(profileName.substring(0, 1).toUpperCase(),
                        avatarCx, avatarCy + 3.6f * u, paint);
            }

            paint.setTypeface(presetTypeface(true));
            paint.setColor(ink);
            drawFittedText(canvas, profileName, 35 * u, 55.5f * u,
                    57 * u, 7.2f * u, Paint.Align.LEFT);
            paint.setTypeface(presetTypeface(false));
            paint.setColor(dim);
            drawFittedText(canvas, profileFocus.isEmpty()
                            ? "Dominar gestual e desenho" : profileFocus,
                    35 * u, 61.5f * u, 57 * u, 4.3f * u, Paint.Align.LEFT);

            // botões das abas (2 x 2) no cartão fosco do tema
            String[] labels = {"Prancheta", "Pastas", "Livros", "Cores"};
            int[] glyphs = {AppIcons.BOARD, AppIcons.FOLDER,
                    AppIcons.BOOK, AppIcons.PALETTE};
            float gridTop = 68 * u;
            for (int i = 0; i < 4; i++) {
                float x = (i % 2 == 0 ? 8 : 51.5f) * u;
                float y = gridTop + (i / 2) * 13.5f * u;
                RectF btn = new RectF(x, y, x + 40.5f * u, y + 11.5f * u);
                drawFrostedCard(canvas, btn, cardR, surface, ink);
                drawIcon(canvas, x + 7.5f * u, y + 5.75f * u, 4.2f * u,
                        glyphs[i], surface);
                paint.setTypeface(presetTypeface(true));
                paint.setColor(cardInk);
                drawFittedText(canvas, labels[i], x + 13.5f * u,
                        y + 7.6f * u, 25 * u, 4.8f * u, Paint.Align.LEFT);
            }

            // cartão "Estudando agora" com prioridade e progresso
            float studyTop = gridTop + 29 * u;
            RectF study = new RectF(8 * u, studyTop, 92 * u, studyTop + 21 * u);
            drawFrostedCard(canvas, study, cardR, surface, ink);
            paint.setColor(accent);
            canvas.drawRoundRect(new RectF(8 * u, studyTop + 3 * u,
                    10.2f * u, studyTop + 18 * u), u, u, paint);
            paint.setTypeface(presetTypeface(true));
            paint.setColor(cardInk);
            drawFittedText(canvas, "Estudando agora", 14 * u,
                    studyTop + 7.5f * u, 48 * u, 5.2f * u, Paint.Align.LEFT);
            // selo de prioridade no acento
            RectF badge = new RectF(72 * u, studyTop + 3 * u,
                    88 * u, studyTop + 9.5f * u);
            paint.setColor(accent);
            canvas.drawRoundRect(badge, 3.2f * u, 3.2f * u, paint);
            paint.setColor(ColorUtil.luminance(accent) > 0.55f
                    ? Color.BLACK : Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(4.2f * u);
            canvas.drawText("Alta", 80 * u, studyTop + 7.8f * u, paint);
            paint.setTypeface(presetTypeface(false));
            paint.setColor(cardDim);
            drawFittedText(canvas, "Gestual · prioridade alta", 14 * u,
                    studyTop + 13.5f * u, 62 * u, 4.3f * u, Paint.Align.LEFT);
            // barra de progresso
            paint.setColor(ColorUtil.withAlpha(cardInk, 45));
            canvas.drawRoundRect(new RectF(14 * u, studyTop + 16.5f * u,
                    88 * u, studyTop + 18.6f * u), u, u, paint);
            paint.setColor(accent);
            canvas.drawRoundRect(new RectF(14 * u, studyTop + 16.5f * u,
                    58 * u, studyTop + 18.6f * u), u, u, paint);

            // faixa de pastas conforme a forma do tema
            float folderTop = studyTop + 24 * u;
            float folderR = preset.folder == Appearance.FOLDER_SQUARE ? 2.5f * u
                    : preset.folder == Appearance.FOLDER_ROUND ? 8 * u : cardR;
            if (preset.folder == Appearance.FOLDER_PANORAMA) {
                RectF strip = new RectF(8 * u, folderTop, 92 * u, folderTop + 15 * u);
                drawFrostedCard(canvas, strip, folderR, surface, ink);
                for (int k = 0; k < 3; k++) {
                    float x = (11 + k * 27) * u;
                    RectF tile = new RectF(x, folderTop + 2.5f * u,
                            x + 24 * u, folderTop + 12.5f * u);
                    if (cover != null && !cover.isRecycled()) {
                        drawBitmapCrop(canvas, cover, tile, 3 * u);
                    } else {
                        paint.setColor(ColorUtil.withAlpha(accent, 90 + k * 45));
                        canvas.drawRoundRect(tile, 3 * u, 3 * u, paint);
                    }
                }
            } else {
                for (int k = 0; k < 2; k++) {
                    float x = (k == 0 ? 8 : 51.5f) * u;
                    RectF tile = new RectF(x, folderTop,
                            x + 40.5f * u, folderTop + 15 * u);
                    drawFrostedCard(canvas, tile, folderR, surface, ink);
                    drawIcon(canvas, x + 8 * u, folderTop + 7.5f * u,
                            4.4f * u, AppIcons.FOLDER, surface);
                    paint.setTypeface(presetTypeface(true));
                    paint.setColor(cardInk);
                    drawFittedText(canvas, k == 0 ? "VICTOR 001" : "Anatomia",
                            x + 14.5f * u, folderTop + 9.3f * u,
                            24 * u, 4.4f * u, Paint.Align.LEFT);
                }
            }

            // rodape VICTOR 001 do tema: gradiente de
            // transparencia real, ondulacoes e bolha da
            // selecionada, nas cores do preset (sem casinha
            // no centro: retorno e a casinha dos submenus)
            float navTop = h - 17f * u;
            int waveBody = ColorUtil.blend(0xFFFFFFFF,
                    accent, 0.08f);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new android.graphics
                    .LinearGradient(0, navTop, 0, h,
                    new int[]{ColorUtil.withAlpha(waveBody, 0),
                            ColorUtil.withAlpha(waveBody, 235)},
                    new float[]{0f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRect(0, navTop, w, h, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 2; i++) {
                paint.setStrokeWidth((1.1f - i * 0.3f) * u);
                paint.setColor(ColorUtil.withAlpha(accent,
                        StartScreenPolicy.WAVE_ALPHAS[i]));
                android.graphics.Path wavePath =
                        new android.graphics.Path();
                float wy = navTop + (2f + i * 1.8f) * u;
                wavePath.moveTo(4 * u, wy);
                wavePath.cubicTo(28 * u, wy - 1.4f * u,
                        52 * u, wy + 1.4f * u, 74 * u, wy);
                wavePath.cubicTo(86 * u, wy - u,
                        94 * u, wy + 0.6f * u, 98 * u, wy);
                canvas.drawPath(wavePath, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            int[] navGlyphs = {AppIcons.BOARD, AppIcons.FOLDER,
                    AppIcons.BOOK, AppIcons.PALETTE,
                    AppIcons.PROFILE};
            for (int i = 0; i < navGlyphs.length; i++) {
                float cx = (17.5f + i * 16.25f) * u;
                float cy = navTop + 9.5f * u
                        - (i == 0 ? 2.6f * u : 0f);
                if (i == 0) {
                    paint.setColor(accent);
                    canvas.drawCircle(cx, cy, 5.6f * u, paint);
                }
                drawIcon(canvas, cx, cy, 3.6f * u,
                        navGlyphs[i],
                        i == 0 ? accent : surface);
            }
            canvas.restore();
        }

        /** Cartão fosco/vidro do tema: superfície translúcida sem
         *  linha de borda, separada do fundo só pelo tom. */
        private void drawFrostedCard(Canvas canvas, RectF rect, float r,
                                     int surface, int ink) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtil.withAlpha(surface, 232));
            canvas.drawRoundRect(rect, r, r, paint);
        }

        /** Estampa de fundo do preset dentro da tela do mockup. */
        private void drawBackdrop(Canvas canvas, float u, float H,
                                  int bg, int surface, int accent, int ink) {
            if (preset.backdrop == Appearance.BACKDROP_SPHERES) {
                paint.setColor(ColorUtil.withAlpha(accent, 80));
                canvas.drawCircle(84 * u, 30 * u, 30 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 52));
                canvas.drawCircle(10 * u, 92 * u, 26 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 36));
                canvas.drawCircle(88 * u, (H - 24) * u, 22 * u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GRADIENT
                    || preset.backdrop == Appearance.BACKDROP_WAVES) {
                paint.setColor(ColorUtil.withAlpha(accent, 62));
                android.graphics.Path hill = new android.graphics.Path();
                hill.moveTo(0, 104 * u);
                hill.cubicTo(30 * u, 88 * u, 62 * u, 116 * u, 100 * u, 96 * u);
                hill.lineTo(100 * u, H * u);
                hill.lineTo(0, H * u);
                hill.close();
                canvas.drawPath(hill, paint);
                if (preset.backdrop == Appearance.BACKDROP_WAVES) {
                    paint.setColor(ColorUtil.withAlpha(accent, 40));
                    android.graphics.Path wave = new android.graphics.Path();
                    wave.moveTo(0, 122 * u);
                    wave.cubicTo(32 * u, 108 * u, 64 * u, 132 * u, 100 * u, 116 * u);
                    wave.lineTo(100 * u, H * u);
                    wave.lineTo(0, H * u);
                    wave.close();
                    canvas.drawPath(wave, paint);
                }
            } else if (preset.backdrop == Appearance.BACKDROP_WARM_GLOW) {
                paint.setColor(ColorUtil.withAlpha(accent, 74));
                canvas.drawCircle(88 * u, 16 * u, 42 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 40));
                canvas.drawCircle(6 * u, (H - 18) * u, 36 * u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_EDITORIAL) {
                paint.setColor(ColorUtil.withAlpha(surface, 190));
                canvas.drawRect(0, 0, 100 * u, 19 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 150));
                canvas.drawRect(0, 19 * u, 100 * u, 20.1f * u, paint);
                canvas.drawRect(0, (H - 18) * u, 100 * u, (H - 17.2f) * u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GRID) {
                paint.setColor(ColorUtil.withAlpha(accent, 40));
                for (int gx = 1; gx < 4; gx++)
                    canvas.drawRect(gx * 25 * u, 0, gx * 25 * u + u, H * u, paint);
                for (int gy = 1; gy < 6; gy++)
                    canvas.drawRect(0, gy * 25 * u, 100 * u, gy * 25 * u + u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GEOMETRIC) {
                paint.setColor(ColorUtil.withAlpha(accent, 72));
                android.graphics.Path tri = new android.graphics.Path();
                tri.moveTo(4 * u, H * u);
                tri.lineTo(52 * u, 82 * u);
                tri.lineTo(98 * u, H * u);
                tri.close();
                canvas.drawPath(tri, paint);
            } else {
                // do tema: véu suave do acento no topo, centro calmo
                paint.setColor(ColorUtil.withAlpha(accent, 26));
                canvas.drawCircle(50 * u, -18 * u, 62 * u, paint);
            }
        }

        /** Capa desenhada de reserva: olho a lápis com hachuras,
         *  como nas referências, nas cores do tema. */
        private void drawEyeCover(Canvas canvas, float u, RectF rect,
                                  int bg, int surface, int accent, int ink) {
            canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(rect, radius(18, u), radius(18, u),
                    android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtil.luminance(bg) > 0.55f
                    ? 0xFFEDE6DA : ColorUtil.withAlpha(surface, 255));
            canvas.drawRect(rect, paint);
            paint.setColor(ColorUtil.withAlpha(accent, 46));
            canvas.drawCircle(rect.right - 12 * u, rect.top + 6 * u, 30 * u, paint);
            // hachuras de desenho
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.55f * u);
            paint.setColor(ColorUtil.withAlpha(ink, 72));
            for (int i = 0; i < 9; i++) {
                float y = rect.top + (4 + i * 3.4f) * u;
                canvas.drawLine(rect.left + 4 * u, y,
                        rect.left + (34 + (i % 3) * 9) * u, y - 3 * u, paint);
                canvas.drawLine(rect.right - (30 + (i % 4) * 7) * u, y,
                        rect.right - 4 * u, y - 2.4f * u, paint);
            }
            // olho: amêndoa, íris no acento, pupila e brilho
            float cx = rect.centerX(), cy = rect.centerY() + 1.5f * u;
            android.graphics.Path eye = new android.graphics.Path();
            eye.moveTo(cx - 27 * u, cy);
            eye.quadTo(cx, cy - 17 * u, cx + 27 * u, cy);
            eye.quadTo(cx, cy + 14 * u, cx - 27 * u, cy);
            eye.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtil.luminance(bg) > 0.55f
                    ? Color.WHITE : 0xFFE8E2D6);
            canvas.drawPath(eye, paint);
            canvas.save();
            canvas.clipPath(eye);
            paint.setColor(accent);
            canvas.drawCircle(cx, cy - 1 * u, 10.5f * u, paint);
            paint.setColor(0xFF14100C);
            canvas.drawCircle(cx, cy - 1 * u, 5.2f * u, paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx - 3.4f * u, cy - 4.6f * u, 1.9f * u, paint);
            canvas.restore();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * u);
            paint.setColor(ColorUtil.withAlpha(ink, 215));
            canvas.drawPath(eye, paint);
            // sobrancelha e cílios
            paint.setStrokeWidth(2.4f * u);
            android.graphics.Path brow = new android.graphics.Path();
            brow.moveTo(cx - 29 * u, cy - 13 * u);
            brow.quadTo(cx, cy - 24 * u, cx + 29 * u, cy - 12 * u);
            canvas.drawPath(brow, paint);
            paint.setStrokeWidth(1.1f * u);
            for (int i = -2; i <= 2; i++) {
                float x = cx + i * 10 * u;
                float y = cy - (13.5f - Math.abs(i) * 2.2f) * u;
                canvas.drawLine(x, y, x + i * 1.6f * u, y - 4.4f * u, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            canvas.restore();
        }

        /** Bitmap recortado (center-crop) num retângulo arredondado. */
        private void drawBitmapCrop(Canvas canvas, Bitmap bmp,
                                    RectF dest, float r) {
            if (bmp == null || bmp.isRecycled()
                    || bmp.getWidth() <= 0 || bmp.getHeight() <= 0) return;
            canvas.save();
            if (r > 0) {
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(dest, r, r, android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
            }
            float destAspect = dest.width() / Math.max(1f, dest.height());
            float srcAspect = (float) bmp.getWidth() / bmp.getHeight();
            android.graphics.Rect src;
            if (srcAspect > destAspect) {
                int sw = Math.round(bmp.getHeight() * destAspect);
                int left = (bmp.getWidth() - sw) / 2;
                src = new android.graphics.Rect(left, 0, left + sw, bmp.getHeight());
            } else {
                int sh = Math.round(bmp.getWidth() / destAspect);
                int top = (bmp.getHeight() - sh) / 2;
                src = new android.graphics.Rect(0, top, bmp.getWidth(), top + sh);
            }
            // sem alfa/filtro residual de desenho anterior
            paint.reset();
            paint.setAntiAlias(true);
            paint.setFilterBitmap(true);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawBitmap(bmp, src, dest, paint);
            canvas.restore();
        }

        /** Texto que encolhe até caber na largura do mockup. */
        private void drawFittedText(Canvas canvas, String text,
                                    float x, float y, float maxWidth,
                                    float size, Paint.Align align) {
            paint.setTextAlign(align);
            float s = size;
            paint.setTextSize(s);
            while (s > size * 0.55f && paint.measureText(text) > maxWidth) {
                s *= 0.92f;
                paint.setTextSize(s);
            }
            String shown = text;
            if (paint.measureText(shown) > maxWidth) {
                shown = android.text.TextUtils.ellipsize(text,
                        new android.text.TextPaint(paint), maxWidth,
                        android.text.TextUtils.TruncateAt.END).toString();
            }
            canvas.drawText(shown, x, y, paint);
        }

        private void drawIcon(Canvas canvas, float cx, float cy, float r,
                              int glyph, int behind) {
            // glifo de verdade, sem moldura, legível sobre a
            // superfície do tema (não sobre o tema aplicado)
            int savedStyle = Appearance.iconStyle;
            int savedBg = Ui.BG;
            try {
                // estado efetivo: aplicar preset mantém o pacote
                // de ícones atual e força o estilo embutido atual
                Appearance.iconStyle = Appearance.ICON_CURRENT;
                Ui.BG = behind;
                android.graphics.drawable.Drawable d =
                        AppIcons.forGlyph(glyph, Math.round(r * 2.6f),
                                behind);
                int half = Math.round(r * 1.3f);
                d.setBounds(Math.round(cx) - half,
                        Math.round(cy) - half,
                        Math.round(cx) + half, Math.round(cy) + half);
                d.draw(canvas);
            } finally {
                Appearance.iconStyle = savedStyle;
                Ui.BG = savedBg;
            }
        }
    }
}
