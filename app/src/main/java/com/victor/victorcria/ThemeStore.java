package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.Context;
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
        {"Fundo da tela", "Do tema (sem estampa)", "Esferas suaves", "Gradiente de paisagem", "Geométrico", "Ondas translúcidas"},
        {"Tela de início", "Atual", "Relógio grande translúcido"},
    };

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

    static boolean hasOpenSection() { return openSection != null; }

    /** Tocar na aba pelo menu nasce na lista de funções. */
    static void resetSection() {
        openSection = null;
        shownSection = null;
        storeScrollToTop = true;
        savedStoreScrollY = 0;
    }

    /** Abre uma seção da loja (submenu ☰ da aba, Cores do app). */
    static void openSection(MainActivity host, String section) {
        openSection = section;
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
     *  retorna à lista, um nível, a 0,80x. */
    static void showTab(MainActivity host) {
        Appearance.load(host);
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        ScrollView scroll = new ElasticScrollView(host);
        host.currentScrollView = scroll;
        scroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> savedStoreScrollY = y);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(32));
        scroll.addView(box);
        screenLayout.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            int y = storeScrollToTop ? 0
                    : Math.max(scroll.getScrollY(), savedStoreScrollY);
            storeScrollToTop = false;
            if (y == 0) savedStoreScrollY = 0;
            // sem diálogo para fechar: seletor/download/share abrem
            // por cima da aba e cancelar retorna a ela, na seção
            build(host, box, refresh[0], () -> { });
            // troca de seção desliza no sentido do caminho (ida
            // entra da direita, volta da esquerda), a 0,80x e sem
            // esconder a loja; aplicar dentro da seção não anima
            if (!storeFirstBuild && !host.animationsReduced()
                    && (openSection == null ? shownSection != null
                            : !openSection.equals(shownSection))) {
                int dir = openSection == null ? -1 : 1;
                box.animate().cancel();
                box.setAlpha(0.35f);
                box.setTranslationX(dir * host.dp(16));
                box.animate().alpha(1.0f).translationX(0.0f)
                        .setDuration(Motion.duration(240L))
                        .setInterpolator(MotionCurves.OUT).start();
            }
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
        // secao aberta: voltar + so as opcoes daquela funcao
        Button back = host.chip("‹ Loja de temas", false);
        back.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        back.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams backLp =
                new LinearLayout.LayoutParams(-1, host.touchDp(44));
        backLp.bottomMargin = host.dp(6);
        back.setLayoutParams(backLp);
        back.setOnClickListener(v -> {
            openSection = null;
            storeScrollToTop = true;
            refresh.run();
        });
        box.addView(back);
        switch (openSection) {
            case "temas":
                buildPresets(host, box, refresh, dismissDialog);
                break;
            case "geracao-ia":
                box.addView(sectionTitle(host, "✨ Geração por IA"));
                addAiBackgroundSection(host, box, refresh, dismissDialog);
                addBlurBar(host, box);
                break;
            case "cores":
                ThemeDialogs.buildColorsSection(host, box, refresh);
                break;
            case "mascotes-perfil":
                buildProfileMascotsSection(host, box, refresh);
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
        addSectionButton(host, box, refresh, "🎨 Cores do app",
                host.themePhotoActive ? "tema por foto" : "", "cores");
        addSectionButton(host, box, refresh, "🐾 Mascotes de perfil",
                ProfileMascots.nameFor(ProfileMascots.normalize(
                        host.store.profileMascotId)) + " em uso",
                "mascotes-perfil");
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
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, host.touchDp(52));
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

    private static void buildPresets(MainActivity host, LinearLayout box,
                                     Runnable refresh, Runnable dismissDialog) {
        box.addView(host.text("Temas prontos", 17.0f, Ui.TEXT, true));
        box.addView(host.text("Um toque aplica. Depois mescle do seu jeito.",
                12.5f, Ui.TEXT_DIM, false));
        for (int i = 0; i < Appearance.PRESETS.length; i++) {
            final int idx = i;
            Appearance.Preset p = Appearance.PRESETS[i];
            boolean active = Appearance.preset == i && Appearance.installedPresetId.isEmpty();
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(0);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
            card.setBackground(host.roundedBg(active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
            PresetPreview preview = new PresetPreview(host, p);
            LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(host.dp(86), host.dp(86));
            pvLp.rightMargin = host.dp(12);
            card.addView(preview, pvLp);
            LinearLayout texts = new LinearLayout(host);
            texts.setOrientation(1);
            TextView name = host.text(p.name + (active ? "  ✓" : ""), 15.5f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT, true);
            texts.addView(name);
            texts.addView(host.text(p.desc, 12.0f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(8);
            card.setLayoutParams(cardLp);
            card.setOnClickListener(v -> {
                if (Appearance.preset == idx) return; // já ativo: sem render à toa
                Appearance.applyPreset(host, idx);
                host.render();
                host.toast("Tema aplicado: " + p.name);
                refresh.run();
            });
            box.addView(card);
        }

        addInstalledPresets(host, box, refresh);
        addMoreThemesButton(host, box, refresh, dismissDialog);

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
                Appearance.iconStyle = value;
                // prévia do estilo desenhado, mesmo com pacote em uso
                Appearance.installedIconPackId = "";
                chip.setCompoundDrawables(AppIcons.forGlyph(AppIcons.PALETTE,
                        host.dp(30), selected ? Ui.ACCENT : Ui.SURFACE_ALT),
                        null, null, null);
                chip.setCompoundDrawablePadding(host.dp(10));
                Appearance.iconStyle = savedStyle;
                Appearance.installedIconPackId = savedPack;
            }
            if (dim == 2) { // fonte: o próprio botão mostra a fonte
                int saved = Appearance.font;
                Appearance.font = value;
                chip.setTypeface(Appearance.typeface(false));
                Appearance.font = saved;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.touchDp(44));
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
                if (Appearance.dimensionValue(dim) == value) return;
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
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.touchDp(48));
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
            host.toast("Buscando fontes compatíveis…");
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = InstalledThemes
                            .installFromLink(host, link);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "link inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                }
                final String done = message;
                host.runOnUiThread(() -> {
                    ThemeStore.show(host);
                    host.themedDialog()
                            .setTitle(done.startsWith("Não instalei")
                                    ? "Fontes não instaladas"
                                    : "Fontes do link")
                            .setMessage(done)
                            .setPositiveButton("OK", null)
                            .show();
                });
            });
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

    /** Temas instalados: mesmo cartão dos prontos, com remover. */
    private static void addInstalledPresets(MainActivity host, LinearLayout box,
                                            Runnable refresh) {
        java.util.List<InstalledThemes.InstalledPreset> installed =
                InstalledThemes.presets(host);
        if (installed.isEmpty()) return;
        box.addView(sectionTitle(host, "Temas instalados"));
        for (InstalledThemes.InstalledPreset p : installed) {
            boolean active = p.id.equals(Appearance.installedPresetId);
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(0);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
            card.setBackground(host.roundedBg(active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
            Appearance.Preset previewPreset = new Appearance.Preset(p.name, p.desc,
                    p.shape, p.icon, p.font, p.folder, p.transition,
                    p.backdrop, p.clock, p.bg, p.surface, p.accent);
            PresetPreview preview = new PresetPreview(host, previewPreset);
            LinearLayout.LayoutParams pvLp =
                    new LinearLayout.LayoutParams(host.dp(86), host.dp(86));
            pvLp.rightMargin = host.dp(12);
            card.addView(preview, pvLp);
            LinearLayout texts = new LinearLayout(host);
            texts.setOrientation(1);
            texts.addView(host.text(p.name + (active ? "  ✓" : ""), 15.5f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT, true));
            texts.addView(host.text(p.desc, 12.0f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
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
            card.addView(remove);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(8);
            card.setLayoutParams(cardLp);
            card.setOnClickListener(v -> {
                if (active) return;
                InstalledThemes.applyPreset(host, p);
                host.render();
                host.toast("Tema aplicado: " + p.name);
                refresh.run();
            });
            box.addView(card);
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
                new LinearLayout.LayoutParams(-1, host.touchDp(44));
        drawnLp.topMargin = host.dp(6);
        drawn.setLayoutParams(drawnLp);
        String savedPackForDrawn = Appearance.installedIconPackId;
        Appearance.installedIconPackId = "";
        drawn.setCompoundDrawables(AppIcons.forGlyph(AppIcons.PALETTE,
                host.dp(30), drawnSelected ? Ui.ACCENT : Ui.SURFACE_ALT),
                null, null, null);
        drawn.setCompoundDrawablePadding(host.dp(10));
        Appearance.installedIconPackId = savedPackForDrawn;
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
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            // prévia com glifos de verdade do pacote, sem aplicar
            String savedPack = Appearance.installedIconPackId;
            Appearance.installedIconPackId = pack.id;
            try {
                int shown = 0;
                for (String key : pack.keys) {
                    if (shown >= 4) break;
                    android.graphics.drawable.Drawable d = AppIcons.forGlyph(
                            IconPack.glyphForKey(key), host.dp(28),
                            selected ? Ui.ACCENT : Ui.SURFACE_ALT);
                    android.widget.ImageView preview =
                            new android.widget.ImageView(host);
                    preview.setImageDrawable(d);
                    LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(
                            host.dp(28), host.dp(28));
                    pvLp.rightMargin = host.dp(4);
                    row.addView(preview, pvLp);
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
            row.addView(chip, new LinearLayout.LayoutParams(
                    0, host.touchDp(44), 1.0f));
            Button remove = host.chip("Remover", false);
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, host.touchDp(44));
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
            row.addView(remove);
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
                new LinearLayout.LayoutParams(-1, host.touchDp(48));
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
                new LinearLayout.LayoutParams(-1, host.touchDp(48));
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
                                + "Xiaomi, Apple, RedMagic — inspiração)",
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
            card.setBackground(host.roundedBg(
                    selected ? Ui.SELECT : Ui.SURFACE_ALT, 18));
            card.addView(host.text(pack.name + (selected ? "  ✓ em uso" : ""),
                    15.0f, selected ? Ui.ACCENT_TEXT : Ui.TEXT, true));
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
                            selected ? Ui.ACCENT : Ui.SURFACE_ALT));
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
                    12.0f, selected ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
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
                new LinearLayout.LayoutParams(-1, host.touchDp(48));
        instLp.topMargin = host.dp(12);
        install.setLayoutParams(instLp);
        install.setOnClickListener(v -> host.themedDialog()
                .setTitle("Instalar ícones")
                .setItems(new String[]{
                        "Baixar conjunto pronto (Lucide, Tabler, "
                                + "Phosphor, Iconify, Solar, "
                                + "Fluent artístico)",
                        "Conjuntos artísticos predefinidos (Samsung, "
                                + "Xiaomi, Apple, RedMagic — inspiração)",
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
            host.toast("Buscando ícones compatíveis…");
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = InstalledIconPacks
                            .installFromLink(host, link);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "link inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                }
                final String done = message;
                host.runOnUiThread(() -> {
                    ThemeStore.show(host);
                    host.themedDialog()
                            .setTitle(done.startsWith("Não instalei")
                                    ? "Ícones não instalados"
                                    : "Ícones do link")
                            .setMessage(done)
                            .setPositiveButton("OK", null)
                            .show();
                });
            });
        });
        box.addView(search);
        holder[0] = host.themedDialog()
                .setTitle("Colar link de ícones")
                .setView(box)
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Conjuntos artísticos predefinidos inspirados em Samsung,
     *  Xiaomi, Apple e RedMagic (estilo, sem material proprietário):
     *  um toque gera localmente o pacote PNG transparente no
     *  tamanho padrão, casado com as funções do app. */
    static void showArtisticSets(MainActivity host,
                                 Runnable dismissDialog) {
        String[] items = new String[ArtisticIconSets.COUNT];
        for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
            ArtisticIconSets.Set set = ArtisticIconSets.SETS[i];
            items[i] = set.label + " — " + set.description;
        }
        host.themedDialog()
                .setTitle("Conjuntos artísticos predefinidos")
                .setItems(items, (d, w) -> {
                    dismissDialog.run();
                    host.toast("Gerando conjunto artístico…");
                    host.ioPool.execute(() -> {
                        String message;
                        try {
                            message = InstalledIconPacks
                                    .installArtisticSet(host, w);
                        } catch (Exception e) {
                            message = "Não instalei: "
                                    + (e.getMessage() == null
                                            ? "geração inválida"
                                            : e.getMessage())
                                    + ". Nada foi alterado.";
                        }
                        final String done = message;
                        host.runOnUiThread(() -> {
                            ThemeStore.show(host);
                            host.themedDialog()
                                    .setTitle(done.startsWith("Não instalei")
                                            ? "Ícones não instalados"
                                            : "Conjunto artístico")
                                    .setMessage(done)
                                    .setPositiveButton("OK", null)
                                    .show();
                        });
                    });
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
                    host.toast("Baixando ícones relacionados às funções…");
                    host.ioPool.execute(() -> {
                        String message;
                        try {
                            message = InstalledIconPacks
                                    .downloadCatalogSet(host, w);
                        } catch (Exception e) {
                            message = "Não instalei: " + (e.getMessage() == null
                                    ? "download inválido" : e.getMessage())
                                    + ". Nada foi alterado.";
                        }
                        final String done = message;
                        host.runOnUiThread(() -> {
                            // resultado em diálogo, nunca só toast
                            // curto atrás da loja reaberta: sucesso e
                            // falha (com motivo) ficam visíveis até
                            // o usuário fechar
                            ThemeStore.show(host);
                            host.themedDialog()
                                    .setTitle(done.startsWith("Não instalei")
                                            ? "Ícones não instalados"
                                            : "Conjunto de ícones")
                                    .setMessage(done)
                                    .setPositiveButton("OK", null)
                                    .show();
                        });
                    });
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
            row.setBackground(host.roundedBg(Ui.SURFACE_ALT, 14));
            // glifo desenhado atual da função (identificação visual)
            String savedPack = Appearance.installedIconPackId;
            Appearance.installedIconPackId = "";
            android.widget.ImageView preview = new android.widget.ImageView(host);
            preview.setImageDrawable(AppIcons.forGlyph(
                    IconPack.glyphForKey(entry.key), host.dp(32),
                    Ui.SURFACE_ALT));
            Appearance.installedIconPackId = savedPack;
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
            row.addView(chip, new LinearLayout.LayoutParams(0, host.touchDp(44), 1.0f));
            Button remove = host.chip("Remover", false);
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, host.touchDp(44));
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
                new LinearLayout.LayoutParams(-1, host.touchDp(44));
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
                    new LinearLayout.LayoutParams(-1, host.touchDp(44));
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
    /** Mascotes de perfil: personagens pré-instalados, fundo
     *  branco, animados em ciclo acolhedor (olha pros lados,
     *  sorri, dá tchau, pisca sacana). Escolhido vira o avatar
     *  do Perfil; "Minha foto" volta ao que era. Diferente do
     *  mascote de pausas, que continua na Prancheta. */
    private static void buildProfileMascotsSection(MainActivity host,
            LinearLayout box, Runnable refresh) {
        box.addView(sectionTitle(host, "🐾 Mascotes de perfil"));
        box.addView(host.text("Um toque aplica no Perfil. Fundo branco, "
                + "animação acolhedora. O mascote de pausas é outro, "
                + "na Prancheta.", 12.0f, Ui.TEXT_DIM, false));
        String current = ProfileMascots.normalize(
                host.store.profileMascotId);
        // grade de 2 colunas: minha foto + personagens
        int total = ProfileMascots.count() + 1;
        for (int rowStart = 0; rowStart < total; rowStart += 2) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            LinearLayout.LayoutParams rowLp =
                    new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = host.dp(10);
            row.setLayoutParams(rowLp);
            for (int col = 0; col < 2; col++) {
                int idx = rowStart + col;
                if (idx >= total) {
                    row.addView(new android.view.View(host),
                            new LinearLayout.LayoutParams(0, 1, 1.0f));
                    continue;
                }
                final String id = idx == 0 ? ""
                        : ProfileMascots.IDS[idx - 1];
                final String name = idx == 0 ? "Minha foto"
                        : ProfileMascots.NAMES[idx - 1];
                String desc = idx == 0 ? "foto ou inicial do perfil"
                        : ProfileMascots.DESCS[idx - 1];
                boolean active = id.equals(current);
                LinearLayout card = new LinearLayout(host);
                card.setOrientation(1);
                card.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                card.setPadding(host.dp(10), host.dp(12),
                        host.dp(10), host.dp(12));
                card.setBackground(host.roundedBg(
                        active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
                android.view.View preview;
                if (id.isEmpty()) {
                    // prévia da foto sem o mascote: inicial/foto
                    android.widget.FrameLayout frame =
                            new android.widget.FrameLayout(host);
                    frame.setBackground(host.roundedBg(Ui.SURFACE, 48));
                    frame.setClipToOutline(true);
                    frame.setOutlineProvider(
                            new android.view.ViewOutlineProvider() {
                        @Override public void getOutline(
                                android.view.View v,
                                android.graphics.Outline o) {
                            o.setOval(0, 0, v.getWidth(), v.getHeight());
                        }
                    });
                    String nome = host.store.profileName == null ? ""
                            : host.store.profileName.trim();
                    TextView initial = host.text(nome.isEmpty() ? "?"
                            : nome.substring(0, 1).toUpperCase(
                                    java.util.Locale.ROOT),
                            34.0f, Ui.TEXT, true);
                    initial.setGravity(17);
                    frame.addView(initial,
                            new android.widget.FrameLayout.LayoutParams(
                                    -1, -1));
                    android.widget.ImageView photo =
                            new android.widget.ImageView(host);
                    photo.setScaleType(
                            android.widget.ImageView.ScaleType.CENTER_CROP);
                    frame.addView(photo,
                            new android.widget.FrameLayout.LayoutParams(
                                    -1, -1));
                    host.loadProfilePhotoInto(photo, initial);
                    preview = frame;
                } else {
                    ProfileMascotView mascot =
                            new ProfileMascotView(host, id);
                    // fases deslocadas: a grade não acena em coro
                    mascot.setPhaseOffsetMs((idx - 1) * 1400L);
                    mascot.setBackground(host.roundedBg(
                            android.graphics.Color.WHITE, 18));
                    mascot.setClipToOutline(true);
                    mascot.setOutlineProvider(
                            new android.view.ViewOutlineProvider() {
                        @Override public void getOutline(
                                android.view.View v,
                                android.graphics.Outline o) {
                            float r = host.dp(18);
                            o.setRoundRect(0, 0, v.getWidth(),
                                    v.getHeight(), r);
                        }
                    });
                    preview = mascot;
                }
                card.addView(preview, new LinearLayout.LayoutParams(
                        host.dp(96), host.dp(96)));
                TextView nameView = host.text(
                        name + (active ? "  ✓" : ""), 15.0f,
                        active ? Ui.ACCENT_TEXT : Ui.TEXT, true);
                nameView.setGravity(17);
                nameView.setPadding(0, host.dp(8), 0, 0);
                card.addView(nameView);
                TextView descView = host.text(desc, 11.5f,
                        active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false);
                descView.setGravity(17);
                card.addView(descView);
                LinearLayout.LayoutParams cardLp =
                        new LinearLayout.LayoutParams(0, -2, 1.0f);
                if (col == 0) cardLp.rightMargin = host.dp(5);
                else cardLp.leftMargin = host.dp(5);
                card.setLayoutParams(cardLp);
                card.setContentDescription(host.accessibilityOn()
                        ? (active ? name + ", em uso no perfil"
                                : "Usar " + name + " no perfil")
                        : null);
                card.setOnClickListener(v -> {
                    if (id.equals(ProfileMascots.normalize(
                            host.store.profileMascotId))) return;
                    host.store.profileMascotId = id;
                    host.store.save();
                    host.toast(id.isEmpty()
                            ? "Perfil voltou para a sua foto."
                            : "Mascote de perfil: " + name);
                    refresh.run();
                });
                row.addView(card);
            }
            box.addView(row);
        }
    }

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

    private static LinearLayout aiBackgroundCard(MainActivity host,
                                                 InstalledAiBackgrounds.Item item,
                                                 boolean active, Runnable refresh,
                                                 Runnable dismissDialog) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(0);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
        card.setBackground(host.roundedBg(active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
        android.widget.ImageView preview = new android.widget.ImageView(host);
        preview.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams pvLp =
                new LinearLayout.LayoutParams(host.dp(54), host.dp(86));
        pvLp.rightMargin = host.dp(12);
        card.addView(preview, pvLp);
        host.ioPool.execute(() -> {
            android.graphics.Bitmap bmp = null;
            try {
                if (item.builtin) {
                    try (java.io.InputStream in = host.getAssets().open(
                            AiBackgrounds.builtinAsset(item.id))) {
                        bmp = android.graphics.BitmapFactory.decodeStream(in);
                    }
                } else {
                    bmp = ImageUtil.decodeSampled(
                            new java.io.File(InstalledAiBackgrounds.dir(host),
                                    item.file), 256);
                }
            } catch (Exception ignored) { }
            final android.graphics.Bitmap done = bmp;
            if (done != null) {
                host.runOnUiThread(() -> preview.setImageBitmap(done));
            }
        });
        LinearLayout texts = new LinearLayout(host);
        texts.setOrientation(1);
        texts.addView(host.text(item.name + (active ? "  ✓" : ""), 15.0f,
                active ? Ui.ACCENT_TEXT : Ui.TEXT, true));
        texts.addView(host.text(item.builtin
                        ? "Pré-instalado · " + item.prompt
                        : (item.prompt.isEmpty() ? "Guardado por você" : item.prompt),
                12.0f, active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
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
            card.addView(remove);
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
                    new LinearLayout.LayoutParams(-1, host.dp(52));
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
        host.ioPool.execute(() -> {
            String message;
            try {
                message = InstalledAiBackgrounds
                        .installFromFile(host, src, prompt);
            } catch (Exception e) {
                message = "Não instalei: " + (e.getMessage() == null
                        ? "arquivo inválido" : e.getMessage());
            }
            final String done = message;
            host.runOnUiThread(() -> {
                host.toast(done);
                show(host);
            });
        });
    }

    private static void pickAiBackgroundImage(MainActivity host) {
        android.content.Intent intent = new android.content.Intent(
                android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        try {
            host.startActivityForResult(intent, MainActivity.REQ_INSTALL_AI_BG);
        } catch (Exception e) {
            host.toast("Nenhum seletor de imagens encontrado no celular.");
            show(host);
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

    /** Miniatura desenhada do preset: fundo, barra, botão, pasta e
     *  ícones nas formas/cores daquele tema. */
    static final class PresetPreview extends View {
        private final Appearance.Preset preset;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PresetPreview(Context ctx, Appearance.Preset preset) {
            super(ctx);
            this.preset = preset;
        }

        private float radius(int base, float scale) {
            int saved = Appearance.shape;
            Appearance.shape = preset.shape;
            int r = Appearance.radiusFor(base);
            Appearance.shape = saved;
            return Math.min(r, 40) * scale;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float u = w / 100f;
            int bg = Color.parseColor(preset.bg);
            int surface = Color.parseColor(preset.surface);
            int accent = Color.parseColor(preset.accent);
            boolean light = ColorUtil.luminance(bg) > 0.55f;
            int ink = light ? 0xFF1A1A1A : Color.WHITE;
            // fundo + barra do topo
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(bg);
            canvas.drawRoundRect(new RectF(0, 0, w, h), 12 * u, 12 * u, paint);
            // fundo procedural do preset na miniatura
            if (preset.backdrop == Appearance.BACKDROP_SPHERES) {
                paint.setColor(ColorUtil.withAlpha(accent, 90));
                canvas.drawCircle(78 * u, 26 * u, 30 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 60));
                canvas.drawCircle(16 * u, 62 * u, 24 * u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GRADIENT
                    || preset.backdrop == Appearance.BACKDROP_WAVES) {
                paint.setColor(ColorUtil.withAlpha(accent, 70));
                android.graphics.Path hill = new android.graphics.Path();
                hill.moveTo(0, 72 * u);
                hill.cubicTo(30 * u, 58 * u, 60 * u, 82 * u, 100 * u, 66 * u);
                hill.lineTo(100 * u, 100 * u);
                hill.lineTo(0, 100 * u);
                hill.close();
                canvas.drawPath(hill, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GEOMETRIC) {
                paint.setColor(ColorUtil.withAlpha(accent, 80));
                android.graphics.Path tri = new android.graphics.Path();
                tri.moveTo(8 * u, 100 * u);
                tri.lineTo(52 * u, 46 * u);
                tri.lineTo(94 * u, 100 * u);
                tri.close();
                canvas.drawPath(tri, paint);
            }
            paint.setColor(surface);
            canvas.drawRoundRect(new RectF(4 * u, 4 * u, 96 * u, 22 * u),
                    radius(18, u), radius(18, u), paint);
            if (preset.clock) {
                paint.setColor(ColorUtil.withAlpha(ink, 140));
                paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
                paint.setTextSize(17 * u);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("11:17", 50 * u, 20 * u, paint);
            }
            // ícones da barra no único desenho próprio do app
            drawIcon(canvas, 14 * u, 13 * u, 7.5f * u, AppIcons.PALETTE);
            drawIcon(canvas, 86 * u, 13 * u, 7.5f * u, AppIcons.FOLDER);
            // pasta conforme a forma
            float folderR = preset.folder == Appearance.FOLDER_SQUARE ? 3 * u
                    : preset.folder == Appearance.FOLDER_ROUND ? 18 * u : 10 * u;
            paint.setColor(accent);
            if (preset.folder == Appearance.FOLDER_PANORAMA) {
                canvas.drawRoundRect(new RectF(8 * u, 30 * u, 92 * u, 58 * u),
                        folderR, folderR, paint);
                paint.setColor(surface);
                for (int k = 0; k < 3; k++) {
                    float x = (12 + k * 27) * u;
                    canvas.drawRoundRect(new RectF(x, 34 * u, x + 23 * u, 54 * u),
                            4 * u, 4 * u, paint);
                }
            } else {
                canvas.drawRoundRect(new RectF(8 * u, 30 * u, 52 * u, 66 * u),
                        folderR, folderR, paint);
                paint.setColor(surface);
                canvas.drawRoundRect(new RectF(58 * u, 30 * u, 92 * u, 46 * u),
                        folderR, folderR, paint);
                canvas.drawRoundRect(new RectF(58 * u, 50 * u, 92 * u, 66 * u),
                        folderR, folderR, paint);
            }
            // botão principal na forma do tema + texto na fonte do tema
            paint.setColor(accent);
            canvas.drawRoundRect(new RectF(8 * u, 74 * u, 92 * u, 92 * u),
                    radius(18, u), radius(18, u), paint);
            int savedFont = Appearance.font;
            Appearance.font = preset.font;
            paint.setTypeface(Appearance.typeface(true));
            Appearance.font = savedFont;
            paint.setColor(ColorUtil.luminance(accent) > 0.55f ? Color.BLACK : Color.WHITE);
            paint.setTextSize(11 * u);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Aa", 50 * u, 87 * u, paint);
        }

        private void drawIcon(Canvas canvas, float cx, float cy, float r, int glyph) {
            // prévia com o glifo de verdade, sem moldura, no desenho
            // próprio que o app inteiro usa
            int savedStyle = Appearance.iconStyle;
            int savedBg = Ui.BG;
            Appearance.iconStyle = preset.icon;
            Ui.BG = Color.parseColor(preset.bg);
            android.graphics.drawable.Drawable d =
                    AppIcons.forGlyph(glyph, Math.round(r * 2.6f), Ui.BG);
            int half = Math.round(r * 1.3f);
            d.setBounds(Math.round(cx) - half, Math.round(cy) - half,
                    Math.round(cx) + half, Math.round(cy) + half);
            d.draw(canvas);
            Appearance.iconStyle = savedStyle;
            Ui.BG = savedBg;
        }
    }
}
