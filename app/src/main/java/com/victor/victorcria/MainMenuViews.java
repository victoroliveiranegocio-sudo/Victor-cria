package com.victor.victorcria;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Menu unificado do ☰ (canto superior direito): gaveta vinda da
 *  direita com, na primeira parte, as funções da tela atual e, após
 *  uma linha separadora, as abas do app (ordem salva, reordenável
 *  segurando e arrastando).
 *
 *  Mesmo estilo de todos os menus do app (referência do usuário):
 *  cartão flutuante fosco translúcido na cor do tema, cantos arredondados e
 *  sombra, sobre o conteúdo da tela desfocado (capturado uma única
 *  vez ao abrir) com véu leve. Tinta escura nos textos e glifos. */
final class MainMenuViews {
    private MainMenuViews() { }

    static java.util.List<Integer> menuOrder(MainActivity host) {
        java.util.List<Integer> order = new java.util.ArrayList<>();
        String saved;
        try {
            saved = host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).getString("menu_order", "");
        } catch (ClassCastException e) { saved = ""; }
        if (saved != null && !saved.isEmpty()) {
            for (String part : saved.split(",")) {
                try { int v = Integer.parseInt(part.trim()); if (v >= 0 && v < 11 && !order.contains(v)) order.add(v); }
                catch (Exception ignored) {}
            }
        }
        for (int i = 0; i < 11; i++) if (!order.contains(i)) order.add(i);
        return order;
    }

    static void saveMenuOrder(MainActivity host, java.util.List<Integer> order) {
        StringBuilder sb = new StringBuilder();
        for (int v : order) { if (sb.length() > 0) sb.append(","); sb.append(v); }
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit().putString("menu_order", sb.toString()).apply();
    }

    static void closeMainMenuImmediately(MainActivity host) {
        if (host.mainMenuOverlay != null && host.mainMenuOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) host.mainMenuOverlay.getParent()).removeView(host.mainMenuOverlay);
        }
        host.mainMenuOverlay = null;
        host.mainMenuDrawer = null;
        host.mainMenuScrim = null;
        host.mainMenuClosing = false;
        host.recycleMenuBlur();
    }

    static void closeMainMenuAnimated(MainActivity host, Runnable after) {
        if (host.mainMenuOverlay == null) {
            if (after != null) after.run();
            return;
        }
        if (host.mainMenuClosing) {
            if (after != null) host.mainHandler.postDelayed(after, 240L);
            return;
        }
        host.mainMenuClosing = true;
        // durante a saída o overlay CONSOME o toque: nada vaza
        // para a grade atrás nem dispara ação dupla
        if (host.mainMenuOverlay != null) {
            disableClicks(host.mainMenuOverlay);
            host.mainMenuOverlay.setClickable(true);
            host.mainMenuOverlay.setOnTouchListener((v, e) -> true);
        }
        // retorno suave: a gaveta sai desacelerando e a tela nova só
        // começa a assentar no fim do movimento (antes eram 110ms com
        // aceleração dura e as duas animações brigavam)
        final FrameLayout overlay = host.mainMenuOverlay;
        final LinearLayout drawer = host.mainMenuDrawer;
        final View scrim = host.mainMenuScrim;
        // a tela nova começa a assentar enquanto a gaveta sai por cima:
        // movimento coordenado, sem esperar a gaveta sumir para trocar
        if (after != null) host.mainHandler.postDelayed(after, 170L);
        if (scrim != null) {
            scrim.animate().cancel();
            scrim.animate().alpha(0.0f).setDuration(300L)
                    .setInterpolator(host.motionDecelerate()).start();
        }
        // fundo desfocado esmaece junto: a tela nova não fica
        // escondida atrás dele até o overlay sumir de repente
        for (int i = 0; i < overlay.getChildCount(); i++) {
            android.view.View child = overlay.getChildAt(i);
            if (child instanceof android.widget.ImageView) {
                child.animate().cancel();
                child.animate().alpha(0.0f).setDuration(300L)
                        .setInterpolator(host.motionDecelerate()).start();
            }
        }
        if (drawer == null) {
            closeMainMenuImmediately(host);
            return;
        }
        float outX = (drawer.getWidth() > 0 ? drawer.getWidth()
                : host.getResources().getDisplayMetrics().widthPixels * 0.82f)
                + host.dp(24);
        drawer.animate().cancel();
        drawer.animate().translationX(outX)
                .setDuration(300L).setInterpolator(host.motionDecelerate())
                .withEndAction(() -> {
                    if (overlay.getParent() instanceof ViewGroup) {
                        ((ViewGroup) overlay.getParent()).removeView(overlay);
                    }
                    if (host.mainMenuOverlay == overlay) {
                        host.mainMenuOverlay = null;
                        host.mainMenuDrawer = null;
                        host.mainMenuScrim = null;
                        host.mainMenuClosing = false;
                        host.recycleMenuBlur();
                    }
                }).start();
    }

    private static void disableClicks(View v) {
        v.setClickable(false);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) disableClicks(g.getChildAt(i));
        }
    }

    /** Uma função da tela atual no menu unificado. */
    private static final class MenuAction {
        final String label; final boolean selected; final Runnable run;
        MenuAction(String label, boolean selected, Runnable run) {
            this.label = label; this.selected = selected; this.run = run;
        }
    }

    private static String currentScreenName(MainActivity host) {
        if (host.socialWebOpen) return host.socialWebName == null ? "Site" : host.socialWebName;
        if (host.trashOpen) return "Lixeira";
        if (host.currentTopic != null) return host.currentTopic.name;
        String[] names = {"Imagens", "Pastas", "Prancheta", "Livros", "Aulas", "Cores",
                "Perfil", "Inspiração", "Ajuda", "Histórico de links", "Backup"};
        return (host.tab >= 0 && host.tab < names.length) ? names[host.tab] : "VICTOR CRIA";
    }

    private static void goTab(MainActivity host, int tabIndex) {
        host.trashOpen = false;
        host.exitSelection();
        host.reorderImagesMode = false;
        host.reorderFoldersMode = false;
        if (host.socialWebOpen) {
            // fecha o site já mirando a aba escolhida (página/rolagem salvas)
            host.socialReturnTab = tabIndex;
            host.socialReturnTopic = null;
            host.socialReturnBoardOpen = false;
            SocialBrowser.closeSocialBrowser(host);
            return;
        }
        host.tab = tabIndex;
        host.currentTopic = null;
        host.render();
    }

    private static void sortDialog(MainActivity host, String title, String[] options,
                                   int current, java.util.function.IntConsumer pick) {
        host.themedDialog().setTitle(title).setItems(options, (d, w) -> pick.accept(w)).show();
    }

    /** Funções da tela em uso (primeira parte do menu). As barras de
     *  trabalho continuam na tela; aqui elas ficam reunidas num lugar só. */
    private static java.util.List<MenuAction> contextualActions(MainActivity host) {
        java.util.List<MenuAction> a = new java.util.ArrayList<>();
        if (host.socialWebOpen) {
            a.add(new MenuAction("⬇  Baixar imagens da página", false, host::collectImagesFromPage));
            a.add(new MenuAction("⟳  Recarregar", false, () -> SocialBrowser.reloadSocial(host)));
            a.add(new MenuAction("▦  Grade (quantidade de colunas)", false, host::toggleDenseGrid));
            a.add(new MenuAction("↗  Abrir no navegador", false, () -> SocialBrowser.openSocialOutside(host)));
            a.add(new MenuAction("✕  Voltar ao app", false, host::closeSocialBrowser));
            return a;
        }
        if (host.trashOpen) {
            int count = host.store.trashCount();
            if (count > 0) a.add(new MenuAction("🗑️  Esvaziar a lixeira", false,
                    () -> host.tabsController.m240lambda$showTrashScreen$148$comvictorvictorcriaMainActivity(count, null)));
            a.add(new MenuAction("‹  Voltar ao Perfil", false, () -> {
                host.trashOpen = false; host.tab = MainActivity.TAB_PROFILE; host.render();
            }));
            return a;
        }
        if (host.currentTopic != null) {
            final Store.Topic topic = host.currentTopic;
            a.add(new MenuAction("＋  Adicionar imagens", false, () -> host.pickImagesFor(topic)));
            a.add(new MenuAction("📁  Adicionar de arquivos", false, () -> host.pickImagesFromFiles(topic)));
            a.add(new MenuAction("☑  Selecionar imagens", host.selectionMode, () -> {
                host.selectionMode = true; host.selectedIds.clear(); host.render();
            }));
            if (!host.reorderImagesMode) a.add(new MenuAction("⇅  Ordenação das imagens", false, () -> sortDialog(host,
                    "Ordenação das imagens",
                    new String[]{"Minha ordem", "A–Z", "Z–A", "Criação ↑", "Criação ↓", "Data ↑", "Data ↓"},
                    host.imageSortMode, mode -> { host.imageSortMode = mode; host.render(); })));
            a.add(new MenuAction("↕  Reorganizar imagens", host.reorderImagesMode, () -> {
                if (host.reorderImagesMode) host.finishReorder(); else host.enterImageReorder(topic);
            }));
            a.add(new MenuAction("⋮  Opções da pasta", false, () -> host.folderOptions(topic)));
            a.add(new MenuAction("‹  Voltar às Pastas", false, () -> {
                host.currentTopic = null; host.tab = 1; host.render();
            }));
            return a;
        }
        switch (host.tab) {
            case 0: // Imagens
                a.add(new MenuAction("＋  Adicionar imagens", false, host::pickFolderThenImages));
                a.add(new MenuAction("Todas as imagens", !host.onlyWithNotes,
                        () -> { host.onlyWithNotes = false; host.render(); }));
                a.add(new MenuAction("Com notas", host.onlyWithNotes,
                        () -> { host.onlyWithNotes = true; host.render(); }));
                if (!host.query.isEmpty()) a.add(new MenuAction("✕  Limpar busca", false,
                        () -> { host.query = ""; host.refreshFilteredImages(); host.render(); }));
                break;
            case 1: // Pastas
                a.add(new MenuAction("＋  Nova pasta", false, () -> host.promptName("Nova pasta", "",
                        name -> { host.currentTopic = host.store.addTopic(name); host.render(); })));
                a.add(new MenuAction("⇅  Ordenação das pastas", false, () -> sortDialog(host,
                        "Ordenação das pastas",
                        new String[]{"Recentes", "A–Z", "Mais imagens", "Minha ordem"},
                        host.sortMode, mode -> {
                            host.sortMode = mode; host.store.folderSortMode = mode;
                            host.store.save(); host.render();
                        })));
                a.add(new MenuAction("↕  Reorganizar pastas", host.reorderFoldersMode, () -> {
                    if (host.reorderFoldersMode) host.finishReorder(); else host.enterFolderReorder();
                }));
                if (!host.query.isEmpty()) a.add(new MenuAction("✕  Limpar busca", false,
                        () -> { host.query = ""; host.refreshFilteredTopics(); host.render(); }));
                break;
            case 2: // Prancheta
                if (host.boardOpen && host.currentBoard != null) {
                    final Store.Board board = host.currentBoard;
                    a.add(new MenuAction("＋  Adicionar imagem", false, () -> host.askAddImageSource(board)));
                    a.add(new MenuAction("📥  Importar das Pastas", false, () -> host.askFolderToImportToBoard(board)));
                    a.add(new MenuAction("✎  Notas da imagem selecionada", false, () ->
                            BoardController.m147lambda$showBoardTab$171$comvictorvictorcriaMainActivity(host, null)));
                    a.add(new MenuAction("🔗  Conectar imagens",
                            host.boardView != null && host.boardView.connectMode, () ->
                            BoardController.m148lambda$showBoardTab$172$comvictorvictorcriaMainActivity(host, null)));
                    a.add(new MenuAction("Tirar imagem selecionada", false, () ->
                            BoardController.m149lambda$showBoardTab$173$comvictorvictorcriaMainActivity(host, board, null)));
                    a.add(new MenuAction("⌖  Enquadrar", false, () -> {
                        if (host.boardView != null) host.boardView.resetView();
                    }));
                    a.add(new MenuAction(host.boardFullscreen ? "⛶  Sair da tela cheia" : "⛶  Tela cheia",
                            host.boardFullscreen,
                            () -> { host.boardFullscreen = !host.boardFullscreen; host.render(); }));
                    a.add(new MenuAction("⋮  Opções da prancheta", false, () -> host.boardOptions(board)));
                }
                a.add(new MenuAction("＋  Nova prancheta", false, () -> host.promptName("Nova prancheta", "",
                        name -> host.openBoard(host.store.addBoard(name)))));
                a.add(new MenuAction("❓  Ajuda da prancheta", false, host::showBoardHelp));
                if (host.boardOpen) a.add(new MenuAction("‹  Voltar às pranchetas", false,
                        () -> { host.boardOpen = false; host.render(); }));
                break;
            case 3: // Livros
                a.add(new MenuAction("＋  Adicionar livros", false, () -> host.readerController.bookAddOptions()));
                a.add(new MenuAction("📁  Escolher/trocar pasta de PDFs", false,
                        () -> host.readerController.pickBookFolder()));
                a.add(new MenuAction("↻  Atualizar pasta", false, () -> host.readerController.scanBookFolder()));
                a.add(new MenuAction("⇅  Ordenação dos livros", false, () -> sortDialog(host,
                        "Ordenação dos livros", new String[]{"Recentes", "A–Z", "Mais páginas"},
                        host.readerController.bookSortMode,
                        mode -> { host.readerController.bookSortMode = mode; host.render(); })));
                break;
            case 4: // Aulas
                a.add(new MenuAction("🔎  Pesquisar por aulas", false, () -> {
                    if (host.lessonsController.lessonQuery.trim().isEmpty()) {
                        host.toast("Digite um assunto na aba Aulas primeiro.");
                    } else {
                        host.lessonsController.searchLessons(host.lessonsController.lessonQuery);
                    }
                }));
                a.add(new MenuAction("Priorizar português", host.lessonsController.prioritizePt,
                        () -> { host.lessonsController.prioritizePt = !host.lessonsController.prioritizePt; host.render(); }));
                a.add(new MenuAction("★  Aulas favoritas", host.lessonsController.showFavoriteLessons,
                        () -> { host.lessonsController.showFavoriteLessons = !host.lessonsController.showFavoriteLessons; host.render(); }));
                break;
            case 5: // Cores
                String[] topics = {"🎡  Roda", "🎨  Paletas salvas", "👤  Paletas do usuário",
                        "✏️  Meu material", "🧪  Mesclar"};
                for (int i = 0; i < topics.length; i++) {
                    final int topicIndex = i;
                    a.add(new MenuAction(topics[i], host.colorsController.colorsTopic == i,
                            () -> { host.colorsController.colorsTopic = topicIndex; host.render(); }));
                }
                a.add(new MenuAction("🛍️  Loja de temas", false, host::showThemePicker));
                break;
            case 6: // Perfil
                a.add(new MenuAction("🖼️  Foto de capa", false, host::askCoverSource));
                a.add(new MenuAction("👤  Foto de perfil", false, host::pickProfilePhoto));
                a.add(new MenuAction("🛍️  Loja de temas", false, host::showThemePicker));
                a.add(new MenuAction("♿  Acessibilidade", host.accessibilityOn(),
                        () -> host.setAccessibilityOn(!host.accessibilityOn())));
                a.add(new MenuAction("🗑️  Lixeira", false,
                        () -> { host.trashOpen = true; host.render(); }));
                a.add(new MenuAction("💾  Backup", false, () -> goTab(host, MainActivity.TAB_BACKUP)));
                a.add(new MenuAction("🚪  Sair do app", false, host::confirmExit));
                break;
            case 7: // Inspiração
                a.add(new MenuAction("🌐  Sites e redes no Perfil", false,
                        () -> goTab(host, MainActivity.TAB_PROFILE)));
                break;
            case 9: // Histórico de links
                a.add(new MenuAction("↻  Atualizar lista", false, host::render));
                a.add(new MenuAction("🌐  Sites salvos no Perfil", false,
                        () -> goTab(host, MainActivity.TAB_PROFILE)));
                break;
            case 10: // Backup
                a.add(new MenuAction("⬆  Exportar backup…", false, () ->
                        BackupViews.showScopeDialog(host, "Exportar backup", (scope, leve) -> {
                            host.pendingExportScope = scope;
                            host.pendingExportLeve = leve;
                            android.content.Intent intent = new android.content.Intent(
                                    android.content.Intent.ACTION_CREATE_DOCUMENT);
                            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                            intent.setType("application/zip");
                            intent.putExtra(android.content.Intent.EXTRA_TITLE,
                                    BackupUtil.fileNameFor(scope, leve));
                            host.startActivityForResult(intent, MainActivity.REQ_EXPORT_BACKUP);
                        })));
                a.add(new MenuAction("⬇  Importar backup e restaurar", false, () -> {
                    android.content.Intent intent = new android.content.Intent(
                            android.content.Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    intent.setType("application/zip");
                    host.startActivityForResult(intent, MainActivity.REQ_IMPORT_BACKUP);
                }));
                a.add(new MenuAction("🔄  Verificar atualização (GitHub)", false,
                        () -> UpdateUtil.checkForUpdate(host, true)));
                a.add(new MenuAction("🔄  Verificar atualização (Muse)", false,
                        () -> UpdateUtil.checkMuseUpdate(host, true)));
                a.add(new MenuAction("🧹  Limpar cache", false, () -> BackupViews.askClearCache(host)));
                break;
            default: // Ajuda e demais: loja/tela cheia vêm dos globais abaixo
                break;
        }
        // globais úteis em qualquer tela (sem duplicar onde já estão)
        if (host.tab != 6 && host.tab != 5) {
            a.add(new MenuAction("🛍️  Loja de temas", false, host::showThemePicker));
        }
        a.add(new MenuAction(host.appFullscreen ? "👁️  Sair da tela cheia" : "👁️  Tela cheia",
                host.appFullscreen, host::toggleAppFullscreen));
        return a;
    }

    /** Item do menu SEM faixa/chip/contorno atrás do glifo: fundo
     *  transparente (só ripple ao tocar), glifo e texto soltos sobre
     *  o desfoque. Selecionado se marca por negrito + cor de destaque
     *  adaptada, não por faixa colorida atrás. */
    private static void menuItemStyle(MainActivity host, Button item, boolean selected) {
        item.setBackground(UiChrome.iconOnlyBg());
        item.setElevation(0f);
        item.setStateListAnimator(null);
        item.setSelected(selected);
        item.setTypeface(Appearance.typeface(selected));
    }

    /** Fundo atrás do cartão: bitmap desfocado da tela (vidro
     *  fosco) com véu leve; sem bitmap (sobre site), véu de
     *  fallback sobre o fundo do tema. */
    private static final class MenuBackdrop {
        android.graphics.Bitmap bmp;
        int fallback;
    }

    private static MenuBackdrop captureMenuBackdrop(MainActivity host) {
        MenuBackdrop bd = new MenuBackdrop();
        host.recycleMenuBlur();
        // sobre site: capturar/desfocar a WebView na UI travava a
        // abertura do menu; usa o véu de fallback
        bd.bmp = host.socialWebOpen ? null : host.captureBlurredBackdrop();
        if (bd.bmp != null) BlurUtil.boxBlur(bd.bmp, 4);
        host.mainMenuBlurBitmap = bd.bmp;
        bd.fallback = ColorUtil.blend(Ui.BG, 0xFF000000, 0.55f);
        return bd;
    }

    private static final class MenuRef {
        final View view; final boolean selected; final boolean dim;
        MenuRef(View view, boolean selected, boolean dim) {
            this.view = view; this.selected = selected; this.dim = dim;
        }
    }

    /** Tinta do tema no cartão em cada item (texto, glifo e
     *  divisória), igual aos diálogos popup; selecionado em cor de
     *  destaque legível sobre o cartão. */
    private static void adaptMenuItems(MainActivity host,
            java.util.List<MenuRef> refs) {
        int card = UiChrome.popupCardColor();
        for (MenuRef ref : refs) {
            if (ref.view.getParent() == null) continue;
            if (ref.view instanceof Button) {
                Button item = (Button) ref.view;
                item.setTextColor(ref.selected
                        ? ColorUtil.readableColor(Ui.ACCENT, card, 4.5f)
                        : UiChrome.popupInk());
                UiChrome.refreshIconBg(host, item, card);
            } else if (ref.view instanceof android.widget.TextView) {
                ((android.widget.TextView) ref.view).setTextColor(
                        ref.dim ? UiChrome.popupInkDim()
                                : UiChrome.popupInk());
            } else {
                ref.view.setBackgroundColor(
                        ColorUtil.withAlpha(UiChrome.popupInk(), 34));
            }
        }
    }

    static void showMainMenu(MainActivity host) {
        if (host.mainMenuOverlay != null || host.root == null) return;
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
                          "💾  Backup"};
        final MenuBackdrop backdrop = captureMenuBackdrop(host);
        final java.util.List<MenuRef> menuRefs = new java.util.ArrayList<>();
        LinearLayout drawer = new LinearLayout(host);
        drawer.setOrientation(1);
        drawer.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(16));
        // cartão flutuante fosco do tema, igual aos diálogos popup:
        // cantos arredondados, sombra e recorte do conteúdo rolável
        drawer.setBackground(UiChrome.popupBg(host));
        drawer.setElevation(host.dp(16));
        drawer.setClipToOutline(true);
        LinearLayout head = new LinearLayout(host);
        head.setOrientation(0);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(host.avatarView(54, 22.0f));
        LinearLayout who = new LinearLayout(host);
        who.setOrientation(1);
        who.setPadding(host.dp(12), 0, 0, 0);
        android.widget.TextView whoName = host.text(
                host.store.profileName == null || host.store.profileName.trim().isEmpty()
                        ? "Victor" : host.store.profileName.trim(), 18.0f, Ui.TEXT, true);
        android.widget.TextView whoSub = host.text(
                currentScreenName(host) + " · VICTOR CRIA", 11.0f, Ui.TEXT_DIM, false);
        who.addView(whoName);
        who.addView(whoSub);
        menuRefs.add(new MenuRef(whoName, false, false));
        menuRefs.add(new MenuRef(whoSub, false, true));
        head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
        drawer.addView(head);
        ScrollView drawerScroll = new ElasticScrollView(host);
        drawerScroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        drawerScroll.addView(listBox);
        drawer.addView(drawerScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // ---- secoes reduzidas por botao: menu nao rola inteiro;
        // tocar abre so aquela parte, tocar de novo fecha ----
        final LinearLayout actionsBox = new LinearLayout(host);
        actionsBox.setOrientation(1);
        actionsBox.setVisibility(View.GONE);
        Button section1 = host.bigButton(
                "Nesta tela · " + currentScreenName(host) + "  ›", false);
        menuItemStyle(host, section1, false);
        section1.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        section1.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        LinearLayout.LayoutParams s1Lp = new LinearLayout.LayoutParams(
                -1, LinearLayout.LayoutParams.WRAP_CONTENT);
        s1Lp.topMargin = host.dp(12);
        s1Lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
        section1.setLayoutParams(s1Lp);
        section1.setOnClickListener(v -> {
            boolean open = actionsBox.getVisibility() != View.VISIBLE;
            actionsBox.setVisibility(open ? View.VISIBLE : View.GONE);
            UiChrome.applyAppIcon(host, section1,
                    "Nesta tela · " + currentScreenName(host)
                            + (open ? "  ▾" : "  ›"), 32,
                    UiChrome.popupCardColor());
            menuItemStyle(host, section1, false);
            section1.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            section1.setTextColor(UiChrome.popupInk());
        });
        listBox.addView(section1);
        listBox.addView(actionsBox);
        menuRefs.add(new MenuRef(section1, false, false));
        for (MenuAction action : contextualActions(host)) {
            Button item = host.bigButton((action.selected ? "✓ " : "") + action.label, action.selected);
            menuItemStyle(host, item, action.selected);
            item.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            item.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
            item.setLayoutParams(lp);
            item.setOnClickListener(v -> closeMainMenuAnimated(host, action.run));
            actionsBox.addView(item);
            menuRefs.add(new MenuRef(item, action.selected, false));
        }
        // ---- linha separadora ----
        View divider = new View(host);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, host.dp(1));
        divLp.setMargins(0, host.dp(12), 0, host.dp(4));
        listBox.addView(divider, divLp);
        menuRefs.add(new MenuRef(divider, false, true));
        // ---- segunda parte: abas do app (reordenável), reduzida ----
        final java.util.List<Integer> order = menuOrder(host);
        final LinearLayout tabsBox = new LinearLayout(host);
        tabsBox.setOrientation(1);
        tabsBox.setVisibility(View.GONE);
        Button section2 = host.bigButton("Abas do app  ›", false);
        menuItemStyle(host, section2, false);
        section2.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        section2.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(
                -1, LinearLayout.LayoutParams.WRAP_CONTENT);
        s2Lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
        section2.setLayoutParams(s2Lp);
        section2.setOnClickListener(v -> {
            boolean open = tabsBox.getVisibility() != View.VISIBLE;
            tabsBox.setVisibility(open ? View.VISIBLE : View.GONE);
            UiChrome.applyAppIcon(host, section2,
                    open ? "Abas do app · segure e arraste para reordenar  ▾"
                            : "Abas do app  ›", 32,
                    UiChrome.popupCardColor());
            menuItemStyle(host, section2, false);
            section2.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            section2.setTextColor(UiChrome.popupInk());
        });
        listBox.addView(section2);
        listBox.addView(tabsBox);
        menuRefs.add(new MenuRef(section2, false, false));
        final Runnable[] rebuild = new Runnable[1];
        final Runnable[] adaptRef = new Runnable[1];
        rebuild[0] = () -> {
            menuRefs.removeIf(ref -> ref.view.getParent() == tabsBox);
            tabsBox.removeAllViews();
            for (int pos = 0; pos < order.size(); pos++) {
                final int tabIndex = order.get(pos);
                final int myPos = pos;
                boolean current = host.tab == tabIndex && host.currentTopic == null
                        && !host.trashOpen && !host.socialWebOpen;
                Button item = host.bigButton(names[tabIndex], current);
                menuItemStyle(host, item, current);
                item.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                item.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                item.setLayoutParams(lp);
                item.setOnClickListener(v -> closeMainMenuAnimated(host, () -> goTab(host, tabIndex)));
                // segurar e arrastar para cima/baixo reordena (salvo ao soltar;
                // reconstruir a lista no meio do toque matava o gesto)
                item.setOnTouchListener(new View.OnTouchListener() {
                    private float startY; private float lastDy; private boolean dragging;
                    @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                            startY = e.getRawY(); lastDy = 0f; dragging = false;
                        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                            float dy = e.getRawY() - startY;
                            // desarma a interceptação da rolagem antes que
                            // ela roube o gesto de reordenar
                            if (Math.abs(dy) > host.dp(6) && v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                            if (!dragging && Math.abs(dy) > host.dp(24)) {
                                dragging = true;
                                v.animate().cancel();
                                v.setAlpha(0.88f);
                                v.setScaleX(1.015f);
                                v.setScaleY(1.015f);
                                v.setElevation(host.dp(6));
                                v.bringToFront();
                            }
                            if (dragging) {
                                lastDy = dy;
                                int step = (v.getHeight() > 0 ? v.getHeight() : host.dp(56)) + host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                                float maxDy = (order.size() - 1 - myPos) * step;
                                float minDy = -myPos * step;
                                v.setTranslationY(Math.max(minDy, Math.min(maxDy, dy)));
                                return true;
                            }
                        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP
                                || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                            if (dragging) {
                                boolean cancelled = e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL;
                                int stepUp = (v.getHeight() > 0 ? v.getHeight() : host.dp(56)) + host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                                int shift = cancelled ? 0 : Math.round(lastDy / stepUp);
                                final int target = Math.max(0, Math.min(order.size() - 1, myPos + shift));
                                float settleY = (target - myPos) * stepUp;
                                v.animate().cancel();
                                v.animate().translationY(settleY).alpha(1.0f)
                                        .scaleX(1.0f).scaleY(1.0f)
                                        .setDuration(170L).setInterpolator(host.motionDecelerate())
                                        .withEndAction(() -> {
                                            v.setTranslationY(0f);
                                            v.setElevation(0f);
                                            if (target != myPos) {
                                                order.remove(myPos);
                                                order.add(target, tabIndex);
                                                saveMenuOrder(host, order);
                                            }
                                            rebuild[0].run();
                                        }).start();
                                dragging = false;
                                return true;
                            }
                            v.setAlpha(1.0f);
                            v.setTranslationY(0f);
                        }
                        return false;
                    }
                });
                tabsBox.addView(item);
                menuRefs.add(new MenuRef(item, current, false));
            }
            // itens recriados reaplicam a tinta do cartão já
            if (adaptRef[0] != null) tabsBox.post(adaptRef[0]);
        };
        rebuild[0].run();
        Button close = host.chip("✕ Fechar menu", false);
        menuItemStyle(host, close, false);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(-1, host.touchDp(44));
        closeLp.topMargin = host.dp(10);
        close.setLayoutParams(closeLp);
        close.setOnClickListener(v -> closeMainMenuAnimated(host, null));
        drawer.addView(close);
        menuRefs.add(new MenuRef(close, false, false));
        int width = Math.min(host.dp(360), (int) (host.getResources().getDisplayMetrics().widthPixels * 0.82f));
        FrameLayout overlay = new FrameLayout(host);
        overlay.setElevation(host.dp(24));
        // fundo desfocado (vidro fosco) já capturado/amostrado acima
        if (host.mainMenuBlurBitmap != null) {
            ImageView blurBg = new ImageView(host);
            blurBg.setImageBitmap(host.mainMenuBlurBitmap);
            blurBg.setScaleType(ImageView.ScaleType.FIT_XY);
            blurBg.setAlpha(0.0f);
            overlay.addView(blurBg, new FrameLayout.LayoutParams(-1, -1));
            blurBg.animate().alpha(1.0f).setDuration(260L)
                    .setInterpolator(host.motionDecelerate()).start();
        }
        View scrim = new View(host);
        // véu leve sobre o desfoque (o cartão já garante a leitura);
        // sem bitmap de desfoque, véu de fallback mais presente
        scrim.setBackgroundColor(backdrop.bmp != null
                ? ColorUtil.withAlpha(0xFF000000, 56)
                : ColorUtil.withAlpha(backdrop.fallback, 235));
        scrim.setAlpha(0.0f);
        scrim.setOnClickListener(v -> closeMainMenuAnimated(host, null));
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        drawer.setTranslationX(width + host.dp(24));
        FrameLayout.LayoutParams drawerLp = new FrameLayout.LayoutParams(
                width, android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.Gravity.END | android.view.Gravity.TOP);
        drawerLp.setMargins(host.dp(12), host.dp(12), host.dp(12), host.dp(12));
        overlay.addView(drawer, drawerLp);
        host.mainMenuOverlay = overlay;
        host.mainMenuDrawer = drawer;
        host.mainMenuScrim = scrim;
        host.mainMenuClosing = false;
        host.root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        scrim.animate().alpha(1.0f).setDuration(260L)
                .setInterpolator(host.motionDecelerate()).start();
        drawer.animate().translationX(0.0f).alpha(1.0f)
                .setDuration(300L).setInterpolator(host.motionDecelerate()).start();
        // tinta escura do cartão em todos os itens ao abrir
        Runnable adapt = () -> adaptMenuItems(host, menuRefs);
        adaptRef[0] = adapt;
        overlay.post(adapt);
    }

    /** Seção "Abas do app" reutilizável (linha separadora + abas na
     *  ordem salva), para diálogos como Cores/Loja também terem a
     *  continuidade de navegação do menu unificado. */
    static void addTabsSection(MainActivity host, LinearLayout box, Runnable beforeNavigate) {
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda",
                          "🔗  Histórico de links", "💾  Backup"};
        View divider = new View(host);
        divider.setBackgroundColor(
                ColorUtil.withAlpha(UiChrome.popupInk(), 34));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, host.dp(1));
        divLp.setMargins(0, host.dp(16), 0, host.dp(4));
        box.addView(divider, divLp);
        // secao reduzida por botao tambem nos dialogos: abas so
        // aparecem ao tocar, sem alongar a janela
        final LinearLayout tabsBox = new LinearLayout(host);
        tabsBox.setOrientation(1);
        tabsBox.setVisibility(View.GONE);
        Button section = host.bigButton("🧭 Abas do app  ›", false);
        menuItemStyle(host, section, false);
        section.setTextColor(UiChrome.popupInk());
        UiChrome.refreshIconBg(host, section, UiChrome.popupCardColor());
        section.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        section.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                -1, LinearLayout.LayoutParams.WRAP_CONTENT);
        secLp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
        section.setLayoutParams(secLp);
        section.setOnClickListener(v -> {
            boolean open = tabsBox.getVisibility() != View.VISIBLE;
            tabsBox.setVisibility(open ? View.VISIBLE : View.GONE);
            UiChrome.applyAppIcon(host, section,
                    open ? "🧭 Abas do app  ▾" : "🧭 Abas do app  ›", 32,
                    UiChrome.popupCardColor());
            menuItemStyle(host, section, false);
            section.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            section.setTextColor(UiChrome.popupInk());
        });
        box.addView(section);
        box.addView(tabsBox);
        for (int tabIndex : menuOrder(host)) {
            final int target = tabIndex;
            boolean current = host.tab == tabIndex && host.currentTopic == null
                    && !host.trashOpen && !host.socialWebOpen;
            Button item = host.bigButton(names[tabIndex], current);
            menuItemStyle(host, item, current);
            // seção vive dentro de diálogo cartão do tema: tinta e
            // glifo na tinta do cartão, não sobre a superfície
            item.setTextColor(current
                    ? ColorUtil.readableColor(Ui.ACCENT,
                            UiChrome.popupCardColor(), 4.5f)
                    : UiChrome.popupInk());
            UiChrome.refreshIconBg(host, item, UiChrome.popupCardColor());
            item.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            item.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
            item.setLayoutParams(lp);
            item.setOnClickListener(v -> {
                if (beforeNavigate != null) beforeNavigate.run();
                // espera a saída suave do diálogo antes de trocar de tela
                host.mainHandler.postDelayed(() -> goTab(host, target), 180L);
            });
            tabsBox.addView(item);
        }
    }
}
