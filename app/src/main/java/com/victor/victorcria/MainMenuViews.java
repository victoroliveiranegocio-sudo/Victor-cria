package com.victor.victorcria;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Menu unificado do ☰ (canto superior direito), por padrão em
 *  tela cheia com o mesmo desenho aprovado: cabeçalho com foto
 *  circular sobre a capa e nome abaixo; voltar/avançar; funções e abas como
 *  botões com ícones lado a lado (ordem salva, reordenável
 *  segurando e arrastando); rodapé centralizado com data, nome do
 *  app e versão. Fundo fosco translúcido na cor do tema sobre o
 *  conteúdo da tela desfocado, sem moldura atrás dos glifos. */
final class MainMenuViews {
    private MainMenuViews() { }

    private static int tabsSectionGeneration = 0;
    // voltar apertado durante o fechamento (560ms) nao some:
    // fica pendente e desce o proximo nivel ao assentar
    private static boolean pendingMenuBack = false;
    // fechar-tudo pedido durante fechamento de um nivel promove
    // o fechamento em curso (sem camada orfa sobre a tela nova)
    private static boolean promoteCloseAll = false;
    private static Runnable pendingCloseAfter = null;

    static java.util.List<Integer> menuOrder(MainActivity host) {
        java.util.List<Integer> order = new java.util.ArrayList<>();
        String saved;
        try {
            saved = host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).getString("menu_order", "");
        } catch (ClassCastException e) { saved = ""; }
        if (saved != null && !saved.isEmpty()) {
            for (String part : saved.split(",")) {
                try { int v = Integer.parseInt(part.trim()); if (v >= 0 && v < 12 && !order.contains(v)) order.add(v); }
                catch (Exception ignored) {}
            }
        }
        // Loja de temas virou aba: entra depois de Cores sem
        // bagunçar a ordem que o usuário já tinha reordenado
        return MenuNavigation.normalizeTabOrder(order, 12,
                MainActivity.TAB_THEME_STORE, 5);
    }

    static void saveMenuOrder(MainActivity host, java.util.List<Integer> order) {
        StringBuilder sb = new StringBuilder();
        for (int v : order) { if (sb.length() > 0) sb.append(","); sb.append(v); }
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit().putString("menu_order", sb.toString()).apply();
    }

    /** Overlay do menu entra ABAIXO da splash quando ela está na
     *  tela: o menu atual já nasce montado atrás da abertura opaca
     *  (fundo desfocado rastreável a ele) sem piscar por cima. */
    private static void addMenuOverlay(MainActivity host,
                                       FrameLayout overlay) {
        FrameLayout.LayoutParams lp =
                new FrameLayout.LayoutParams(-1, -1);
        if (host.splashShowing && host.splashView != null
                && host.splashView.getParent() == host.root) {
            host.root.addView(overlay,
                    host.root.indexOfChild(host.splashView), lp);
            // elevação vence a ordem dos filhos: reafirma a
            // splash na frente de qualquer camada do menu
            host.splashView.setElevation(host.dp(
                    MenuNavigation.SPLASH_ELEVATION_DP));
            host.splashView.bringToFront();
        } else {
            host.root.addView(overlay, lp);
        }
    }

    /** Uma camada da pilha do menu: submenu da aba (base), menu
     *  em tela cheia ou escolha (ordenação etc.) por cima. A camada
     *  anterior fica montada embaixo, já assentada: retroceder só
     *  revela ela com a animação inversa, sem reconstruir nada,
     *  sem recapturar desfoque e sem piscar o conteúdo. */
    static final class MenuFrame {
        final int level;
        FrameLayout overlay;
        LinearLayout drawer;
        View scrim;
        MenuNavigation nav;
        Runnable renderPage;
        final int[] pageDirection = {0};
        boolean ownsBackdrop;
        // menu-base (abertura ou retorno da aba): só dele o voltar
        // pede confirmação de saída; dos demais níveis, desce um
        boolean base;
        MenuFrame(int level) { this.level = level; }
    }

    private static MenuFrame topFrame(MainActivity host) {
        return host.menuFrames.isEmpty() ? null
                : host.menuFrames.get(host.menuFrames.size() - 1);
    }

    private static void syncMenuTop(MainActivity host) {
        MenuFrame top = topFrame(host);
        host.mainMenuOverlay = top == null ? null : top.overlay;
        host.mainMenuDrawer = top == null ? null : top.drawer;
        host.mainMenuScrim = top == null ? null : top.scrim;
    }

    /** Empilha uma camada e anima a entrada no ritmo único de
     *  1x; a camada de baixo recua de leve (escala/alpha) no
     *  mesmo movimento, para a troca ser sincronizada e não um
     *  aparecer do nada. settled = menu da abertura, já assentado
     *  atrás da splash opaca, sem animação. */
    private static void pushFrame(MainActivity host, MenuFrame frame,
                                  boolean settled) {
        MenuFrame below = topFrame(host);
        host.menuFrames.add(frame);
        host.menuLevels.pushLevel(frame.level);
        syncMenuTop(host);
        host.mainMenuClosing = false;
        addMenuOverlay(host, frame.overlay);
        if (settled || !TransitionAnim.enabled(host)) {
            frame.overlay.setAlpha(1.0f);
            if (frame.scrim != null) frame.scrim.setAlpha(1.0f);
            for (int i = 0; i < frame.overlay.getChildCount(); i++) {
                frame.overlay.getChildAt(i).setAlpha(1.0f);
            }
            frame.drawer.setAlpha(1.0f);
            frame.drawer.setTranslationX(0.0f);
            frame.drawer.setTranslationY(0.0f);
            frame.drawer.setScaleX(1.0f);
            frame.drawer.setScaleY(1.0f);
            return;
        }
        long dur = Motion.duration(MenuNavigation.OPEN_BASE_MS);
        // desfoque/veu JA no primeiro quadro (alpha cheio):
        // esmaecer o fundo de 0 a 1 deixava o conteudo nitido
        // atras do submenu e o blur parecia chegar atrasado.
        // So o cartao anima na transicao escolhida.
        for (int i = 0; i < frame.overlay.getChildCount(); i++) {
            View child = frame.overlay.getChildAt(i);
            if (child instanceof ImageView || child == frame.scrim) {
                child.animate().cancel();
                child.setAlpha(1.0f);
            }
        }
        // camada entra na transição escolhida na loja, no mesmo
        // relógio da aba; a de baixo recua na pose espelhada
        // (parcial, sem sumir) sincronizada com ela
        TransitionAnim.applyEnter(host, frame.drawer, 1, false);
        if (below != null && below.drawer != null) {
            TransitionAnim.applyExit(host, below.drawer, -1, false, null);
            below.drawer.animate().alpha(0.55f);
        }
        // aba→menu: o conteúdo recua no mesmo relógio em que o
        // menu entra (só na primeira camada; empilhar não recua
        // de novo)
        if (below == null) host.animateContentForMenu(true, dur);
    }

    /** Anima a saída da camada do topo (inversa da entrada, mesmo
     *  ritmo) e, ao fim, remove só ela — ou todas, no fechamento
     *  explícito — revelando o acesso anterior já montado. */
    private static void animateTopOut(MainActivity host,
                                      boolean closeAll,
                                      Runnable after) {
        MenuFrame top = topFrame(host);
        if (top == null) {
            if (after != null) after.run();
            return;
        }
        if (host.mainMenuClosing) {
            if (closeAll) promoteCloseAll = true;
            // a troca de tela roda ja, animando junto com a
            // saida em curso (igual ao fechamento inteiro)
            if (after != null) after.run();
            return;
        }
        host.mainMenuClosing = true;
        // durante a saída a camada consome o toque: nada vaza
        // para trás nem dispara ação dupla
        disableClicks(top.overlay);
        top.overlay.setClickable(true);
        top.overlay.setOnTouchListener((v, e) -> true);
        long dur = Motion.duration(MenuNavigation.CLOSE_BASE_MS);
        android.view.animation.Interpolator curve =
                MotionCurves.forKind(Math.round(Motion.pose(
                        Appearance.transition, -1, false, false)
                        [Motion.POSE_CURVE]));
        MenuFrame below = host.menuFrames.size() > 1
                ? host.menuFrames.get(host.menuFrames.size() - 2) : null;
        if (!closeAll && below != null && below.drawer != null) {
            TransitionAnim.applyEnter(host, below.drawer, -1, false);
        }
        // desfoque/véu só esmaecem quando a pilha inteira fecha;
        // descer um nível mantém o fundo da camada anterior
        if ((closeAll || below == null)
                && TransitionAnim.enabled(host)) {
            for (MenuFrame f : host.menuFrames) {
                if (f.scrim != null) {
                    f.scrim.animate().cancel();
                    f.scrim.animate().alpha(0.0f).setDuration(dur)
                            .setInterpolator(curve).start();
                }
                for (int i = 0; i < f.overlay.getChildCount(); i++) {
                    View child = f.overlay.getChildAt(i);
                    if (child instanceof ImageView) {
                        child.animate().cancel();
                        child.animate().alpha(0.0f).setDuration(dur)
                                .setInterpolator(curve)
                                .start();
                    }
                }
            }
        } else if (top.scrim != null
                && TransitionAnim.enabled(host)) {
            top.scrim.animate().cancel();
            top.scrim.animate().alpha(0.0f).setDuration(dur)
                    .setInterpolator(curve).start();
        }
        final boolean[] finishDone = {false};
        Runnable finish = () -> {
            if (finishDone[0]) return;
            finishDone[0] = true;
            boolean all = closeAll || promoteCloseAll;
            promoteCloseAll = false;
            if (all) {
                for (MenuFrame f : host.menuFrames) {
                    if (f.overlay.getParent() instanceof ViewGroup) {
                        ((ViewGroup) f.overlay.getParent())
                                .removeView(f.overlay);
                    }
                }
                host.menuFrames.clear();
                host.menuLevels.clearLevels();
                host.menuStayNavKey = null;
                host.recycleMenuBlur();
            } else {
                if (top.overlay.getParent() instanceof ViewGroup) {
                    ((ViewGroup) top.overlay.getParent())
                            .removeView(top.overlay);
                }
                host.menuFrames.remove(top);
                host.menuLevels.popLevel();
                if (host.menuFrames.isEmpty()) {
                    host.menuStayNavKey = null;
                    host.recycleMenuBlur();
                }
            }
            syncMenuTop(host);
            host.mainMenuClosing = false;
            Runnable chained = pendingCloseAfter;
            pendingCloseAfter = null;
            if (chained != null) chained.run();
            if (pendingMenuBack) {
                pendingMenuBack = false;
                // segundo voltar legitimo durante o fechamento:
                // desce o proximo nivel (menu ou conteudo)
                host.mainHandler.post(() -> {
                    if (!host.menuFrames.isEmpty()) {
                        backMenuLevel(host);
                    } else {
                        host.handleBack();
                    }
                });
            }
        };
        // watchdog: se o fim da animacao se perder (geracao
        // invalidada), o menu nao fica fechando para sempre
        host.mainHandler.postDelayed(() -> {
            if (host.mainMenuClosing && !finishDone[0]) finish.run();
        }, 1500L);
        if (!TransitionAnim.enabled(host) || top.drawer == null) {
            finish.run();
            if (after != null) after.run();
            if (closeAll || below == null) {
                host.animateContentForMenu(false, dur);
            }
            return;
        }
        // TODAS as camadas saem juntas no fechamento inteiro,
        // na transição escolhida espelhada e no mesmo relógio
        // em que a aba nova assenta: antes só a do topo animava
        // e as de baixo ficavam congeladas como fantasma
        java.util.List<MenuFrame> leaving = closeAll
                ? new java.util.ArrayList<>(host.menuFrames)
                : java.util.Collections.singletonList(top);
        for (MenuFrame f : leaving) {
            if (f.drawer == null) continue;
            TransitionAnim.applyExit(host, f.drawer, -1, false,
                    f == top ? finish : null);
        }
        // a troca de tela acontece AGORA e anima junto: retrato
        // da anterior + aba nova na transição escolhida, no
        // mesmo relógio da saída do menu — sem suprimir a pose
        // (era por isso que menu→aba não mostrava a transição)
        if (after != null) {
            after.run();
        }
        // menu→aba: o conteúdo volta ao repouso no mesmo relógio
        // em que o menu sai, revelando a aba já assentada (depois
        // da troca, p/ site/PDF novo nunca receber transform)
        if (closeAll || below == null) {
            host.animateContentForMenu(false, dur);
        }
    }

    /** Retrocesso de um nível no menu (botão/gesto do celular,
     *  toque fora, Voltar do cartão): página anterior do menu em
     *  tela cheia, senão a camada anterior da pilha — nunca pula
     *  direto ao conteúdo havendo camada anterior. */
    static void backMenuLevel(MainActivity host) {
        MenuFrame top = topFrame(host);
        if (top == null) return;
        if (host.mainMenuClosing) {
            pendingMenuBack = true;
            return;
        }
        if (top.level == MenuNavigation.LEVEL_MAIN
                && top.nav != null && top.nav.canBack()) {
            top.pageDirection[0] = top.nav.back();
            if (top.renderPage != null) top.renderPage.run();
            return;
        }
        // confirmação de saída só a partir do menu-base, sem
        // camada anterior: voltar de uma aba cai no menu, nunca
        // direto no "Tem certeza que quer sair?"
        if (top.level == MenuNavigation.LEVEL_MAIN && top.base
                && host.menuFrames.size() == 1) {
            host.confirmExit();
            return;
        }
        animateTopOut(host, false, null);
    }

    static void closeMainMenuImmediately(MainActivity host) {
        host.menuStayGeneration++;
        for (MenuFrame f : host.menuFrames) {
            if (f.drawer != null) {
                TransitionAnim.cancelPending(f.drawer);
            }
            if (f.scrim != null) f.scrim.animate().cancel();
            if (f.overlay != null) {
                f.overlay.animate().cancel();
                for (int i = 0; i < f.overlay.getChildCount(); i++) {
                    f.overlay.getChildAt(i).animate().cancel();
                }
                if (f.overlay.getParent() instanceof ViewGroup) {
                    ((ViewGroup) f.overlay.getParent())
                            .removeView(f.overlay);
                }
            }
        }
        // girar com menu aberto: conteudo nao fica recuado
        host.resetContentAfterMenuClose();
        host.menuFrames.clear();
        host.menuLevels.clearLevels();
        host.menuStayNavKey = null;
        host.mainMenuOverlay = null;
        host.mainMenuDrawer = null;
        host.mainMenuScrim = null;
        host.mainMenuClosing = false;
        pendingMenuBack = false;
        promoteCloseAll = false;
        pendingCloseAfter = null;
        host.recycleMenuBlur();
    }

    /** Fechamento explícito da pilha inteira (Fechar, escolher
     *  aba, executar função que age na tela). */
    static void closeMainMenuAnimated(MainActivity host, Runnable after) {
        animateTopOut(host, true, after);
    }

    /** Diálogo aberto a partir do menu fechou: se a tela mudou
     *  (função concluída navegando), a pilha fecha e revela a
     *  tela nova; se não mudou (cancelou/voltou), o menu continua
     *  como acesso anterior, exatamente onde estava. */
    static void onMenuStayDialogClosed(MainActivity host) {
        if (host.menuFrames.isEmpty()) return;
        final int generation = host.menuStayGeneration;
        host.mainHandler.postDelayed(() -> {
            // outro dialogo/acao STAY abriu no meio dos 180ms:
            // este fechamento velho nao fecha o menu novo
            if (generation != host.menuStayGeneration
                    || host.menuFrames.isEmpty()
                    || host.menuStayDialogs > 0) return;
            String key = host.menuStayNavKey;
            host.menuStayNavKey = null;
            if (key != null && !key.equals(host.navKeyNow())) {
                closeMainMenuAnimated(host, null);
            }
        }, Motion.delay(180L));
    }

    private static void disableClicks(View v) {
        v.setClickable(false);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) disableClicks(g.getChildAt(i));
        }
    }

    /** Uma função da tela atual no menu unificado.
     *  kind: fecha a pilha e executa (age na tela), fica embaixo
     *  do diálogo/seletor que abre (voltar dele revela o menu) ou
     *  abre uma camada de escolha por cima (voltar revela o menu). */
    private static final class MenuAction {
        static final int CLOSE = 0;
        static final int STAY = 1;
        static final int CHOICE = 2;
        final String label; final boolean selected; final Runnable run;
        final int kind;
        final String[] options; final int current;
        final java.util.function.IntConsumer pick;
        MenuAction(String label, boolean selected, Runnable run) {
            this(label, selected, run, CLOSE, null, -1, null);
        }
        private MenuAction(String label, boolean selected, Runnable run,
                           int kind, String[] options, int current,
                           java.util.function.IntConsumer pick) {
            this.label = label; this.selected = selected; this.run = run;
            this.kind = kind; this.options = options;
            this.current = current; this.pick = pick;
        }
        static MenuAction stay(String label, boolean selected, Runnable run) {
            return new MenuAction(label, selected, run, STAY, null, -1, null);
        }
        static MenuAction choice(String label, String[] options,
                                 int current,
                                 java.util.function.IntConsumer pick) {
            return new MenuAction(label, false, null, CHOICE,
                    options, current, pick);
        }
    }

    /** Executa uma função respeitando a pilha: escolha empilha,
     *  diálogo/seletor fica por cima do menu, o resto fecha a
     *  pilha com a saída suave e age na tela. */
    private static void runMenuAction(MainActivity host, MenuAction action) {
        if (action.kind == MenuAction.CHOICE) {
            showChoice(host, action);
        } else if (action.kind == MenuAction.STAY) {
            final int generation = ++host.menuStayGeneration;
            host.menuStayNavKey = host.navKeyNow();
            action.run.run();
            // nada rastreado abriu (sem dialogo/notas/pop-up):
            // a chave nao fica orfa para fechar o menu depois
            if (host.root != null) {
                host.root.post(() -> {
                    boolean tracked = host.menuStayDialogs > 0
                            || (host.notesPopup != null
                                    && host.notesPopup.isShowing())
                            || (host.tabsController.jointPopup != null
                                    && host.tabsController.jointPopup
                                            .isShowing());
                    if (!tracked
                            && generation == host.menuStayGeneration) {
                        host.menuStayNavKey = null;
                    }
                });
            }
        } else {
            closeMainMenuAnimated(host, action.run);
        }
    }

    /** Camada de escolha (ordenação etc.) como pop-up de canto
     *  por cima do menu: opção atual marcada, Voltar/toque fora/
     *  botão do celular retornam ao menu anterior; escolher
     *  fecha a pilha e aplica na tela. */
    private static void showChoice(MainActivity host, MenuAction action) {
        if (host.root == null || host.mainMenuClosing) return;
        final java.util.List<MenuRef> refs = new java.util.ArrayList<>();
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setPadding(host.dp(Design.CARD_PAD_H_DP), host.dp(Design.CARD_PAD_V_DP), host.dp(Design.CARD_PAD_H_DP), host.dp(Design.SPACE_M));
        card.setBackground(UiChrome.popupBg(host));
        card.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        card.setClipToOutline(true);
        // area vazia do cartao consome o toque (nao cai no scrim)
        card.setClickable(true);
        android.widget.TextView title = host.text(
                AppIcons.clean(action.label), 17.0f, Ui.TEXT, true);
        card.addView(title);
        refs.add(new MenuRef(title, false, false));
        ScrollView listScroll = new ElasticScrollView(host);
        listScroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        listScroll.addView(listBox);
        for (int i = 0; i < action.options.length; i++) {
            final int index = i;
            boolean selected = i == action.current;
            Button item = host.bigButton(
                    (selected ? "✓ " : "") + action.options[i], selected);
            menuItemStyle(host, item, selected);
            item.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            item.setPadding(host.dp(Design.SPACE_L), host.dp(10), host.dp(Design.SPACE_L), host.dp(10));
            item.setMinHeight(host.touchDp(Math.max(64, Design.iconDp(true, false, true, Appearance.tabIconPercent) + 28)));
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    -1, LinearLayout.LayoutParams.WRAP_CONTENT);
            itemLp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
            item.setLayoutParams(itemLp);
            item.setOnClickListener(v -> closeMainMenuAnimated(host,
                    () -> action.pick.accept(index)));
            listBox.addView(item);
            refs.add(new MenuRef(item, selected, false));
        }
        int screenWDp = Math.round(host.getResources().getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        int screenHDp = Math.round(host.getResources().getDisplayMetrics().heightPixels
                / host.getResources().getDisplayMetrics().density);
        int listH = Math.max(58, Math.min(action.options.length * Math.max(84, Design.iconDp(true, false, true, Appearance.tabIconPercent) + 40),
                MenuNavigation.submenuMaxHeightDp(screenHDp) - 170));
        LinearLayout.LayoutParams listLp =
                new LinearLayout.LayoutParams(-1, host.dp(listH));
        listLp.topMargin = host.dp(8);
        card.addView(listScroll, listLp);
        // sem botao de voltar: gesto nativo desce um nivel
        FrameLayout overlay = new FrameLayout(host);
        overlay.setElevation(host.dp(
                MenuNavigation.MENU_OVERLAY_ELEVATION_DP));
        View scrim = new View(host);
        scrim.setBackgroundColor(ColorUtil.withAlpha(UiChrome.backgroundTint(host), 72));
        scrim.setClickable(true);
        scrim.setOnClickListener(v -> { }); // tocar fora nao fecha
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                host.dp(MenuNavigation.submenuWidthDp(screenWDp)),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.TOP | android.view.Gravity.END);
        cardLp.setMargins(host.dp(12), host.dp(10), host.dp(12), host.dp(12));
        overlay.addView(card, cardLp);
        MenuFrame frame = new MenuFrame(MenuNavigation.LEVEL_CHOICE);
        frame.overlay = overlay;
        frame.drawer = card;
        frame.scrim = scrim;
        pushFrame(host, frame, false);
        overlay.post(() -> adaptMenuItems(host, refs));
    }

    private static String currentScreenName(MainActivity host) {
        if (host.socialWebOpen) return host.socialWebName == null ? "Site" : host.socialWebName;
        if (host.viewerController.open) return "Imagem";
        if (host.readerController.readerOpen) {
            return host.readerController.readerBook == null
                    ? "Livro" : host.readerController.readerBook.title;
        }
        if (host.trashOpen) return "Lixeira";
        if (host.currentTopic != null) return host.currentTopic.name;
        if (host.tab == 2 && host.boardOpen && host.currentBoard != null) {
            return host.currentBoard.name;
        }
        String[] names = {"Imagens", "Pastas", "Prancheta", "Livros", "Aulas", "Cores",
                "Perfil", "Inspiração", "Ajuda", "Histórico de links", "Backup",
                "Loja de temas"};
        return (host.tab >= 0 && host.tab < names.length) ? names[host.tab] : "VICTOR CRIA";
    }

    /** Tocar num ícone da cascata (ou numa aba do menu): troca
     *  de aba com a tela inicial como raiz da pilha. */
    static void goTabFromBar(MainActivity host, int tabIndex) {
        if (host.tab == tabIndex && host.currentTopic == null
                && !host.trashOpen && !host.socialWebOpen
                && !host.viewerController.open
                && !host.readerController.readerOpen) {
            // consome a supressao: sem render ela vazava e o
            // proximo avanco nao empilhava (voltar pulava nivel)
            host.suppressNavPush = false;
            return; // já está nesta aba: nada a trocar
        }
        goTab(host, tabIndex);
    }

    private static void goTab(MainActivity host, int tabIndex) {
        // acesso anterior é a tela inicial: voltar da aba
        // escolhida retorna a ela (um nível), não fecha nem pula
        // ao conteúdo. Pilha reescrita para [início]: empilhar
        // sobre a pilha velha enterrava telas inalcancaveis.
        host.suppressNavPush = true;
        host.navStack.resetToHome(MainActivity.TAB_PROFILE);
        host.clearSearchState();
        host.appFullscreen = false;
        host.boardFullscreen = false;
        // trocar de aba pelo menu fecha visualizador/leitor com
        // segurança (página do livro salva, grade viva intacta)
        if (host.viewerController.open) {
            host.viewerController.dismissOverlay();
        }
        if (host.readerController.readerOpen) {
            host.readerController.closeReaderForNavigation();
        }
        if (tabIndex == MainActivity.TAB_THEME_STORE) {
            ThemeStore.resetSection();
        }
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
        if (tabIndex == MainActivity.TAB_BOARD) {
            host.boardOpen = false;
        }
        host.render();
    }

    /** Funções da tela em uso: moram aqui, no submenu ☰ — as
     *  barras/chips/botões antigos foram recolhidos da tela, que
     *  fica limpa só com o conteúdo (e modos ativos). */
    private static java.util.List<MenuAction> contextualActions(MainActivity host) {
        java.util.List<MenuAction> a = new java.util.ArrayList<>();
        if (host.socialWebOpen) {
            a.add(new MenuAction("⬇  Baixar imagens da página", false, host::collectImagesFromPage));
            a.add(new MenuAction("⟳  Recarregar", false, () -> SocialBrowser.reloadSocial(host)));
            a.add(new MenuAction("▦  Grade (quantidade de colunas)", false, host::toggleDenseGrid));
            a.add(new MenuAction("↗  Abrir no navegador", false, () -> SocialBrowser.openSocialOutside(host)));
            return a;
        }
        if (host.readerController.readerOpen) {
            a.add(new MenuAction("⏮  Página anterior", false,
                    () -> host.readerController.readerPrevButton.performClick()));
            a.add(new MenuAction("Próxima página  ›", false,
                    () -> host.readerController.readerNextButton.performClick()));
            a.add(MenuAction.stay("📖  Opções de leitura", false,
                    () -> host.readerController.showReaderOptions()));
            a.add(MenuAction.stay("🔢  Ir para página…", false,
                    () -> host.readerController.promptGoToPage()));
            return a;
        }
        if (host.viewerController.open) {
            a.add(MenuAction.stay("＋  Enviar para prancheta", false, () -> {
                if (host.viewerController.boardButton != null) {
                    host.viewerController.boardButton.performClick();
                }
            }));
            a.add(MenuAction.stay("🎨  Editar no Lightroom", false, () -> {
                if (host.viewerController.editButton != null) {
                    host.viewerController.editButton.performClick();
                }
            }));
            a.add(MenuAction.stay("✎  Notas da imagem", false, () -> {
                if (host.viewerController.notesButton != null) {
                    host.viewerController.notesButton.performClick();
                }
            }));
            return a;
        }
        if (host.trashOpen) {
            int count = host.store.trashCount();
            if (count > 0) a.add(MenuAction.stay("🗑️  Esvaziar a lixeira", false,
                    () -> host.tabsController.m240lambda$showTrashScreen$148$comvictorvictorcriaMainActivity(count, null)));
        // sem acao voltar: gesto nativo
            return a;
        }
        if (host.currentTopic != null) {
            final Store.Topic topic = host.currentTopic;
            a.add(MenuAction.stay("＋  Adicionar imagens", false, () -> host.pickImagesFor(topic)));
            a.add(MenuAction.stay("📁  Adicionar de arquivos", false, () -> host.pickImagesFromFiles(topic)));
            a.add(new MenuAction("☑  Selecionar imagens", host.selectionMode, () -> {
                host.selectionMode = true; host.selectedIds.clear(); host.render();
            }));
            if (!host.reorderImagesMode) a.add(MenuAction.choice("⇅  Ordenação das imagens",
                    new String[]{"Minha ordem", "A–Z", "Z–A", "Criação ↑", "Criação ↓", "Data ↑", "Data ↓"},
                    host.imageSortMode, mode -> { host.imageSortMode = mode; host.render(); }));
            a.add(new MenuAction("↕  Reorganizar imagens", host.reorderImagesMode, () -> {
                if (host.reorderImagesMode) host.finishReorder(); else host.enterImageReorder(topic);
            }));
            a.add(MenuAction.stay("⋮  Opções da pasta", false, () -> host.folderOptions(topic)));
        // sem acao voltar: gesto nativo
            return a;
        }
        switch (host.tab) {
            case 0: // Imagens
                a.add(new MenuAction("🔎  Buscar imagens ou notas",
                        host.openMenus.contains("imagens"), () -> {
                    host.openSearch("imagens");
                }));
                a.add(MenuAction.stay("＋  Adicionar imagens", false, host::pickFolderThenImages));
                a.add(new MenuAction("Todas as imagens", !host.onlyWithNotes,
                        () -> { host.onlyWithNotes = false; host.render(); }));
                a.add(new MenuAction("Com notas", host.onlyWithNotes,
                        () -> { host.onlyWithNotes = true; host.render(); }));
                if (!host.query.isEmpty()) a.add(new MenuAction("✕  Limpar busca", false,
                        () -> { host.query = ""; host.openMenus.remove("imagens");
                            host.refreshFilteredImages(); host.render(); }));
                break;
            case 1: // Pastas
                a.add(new MenuAction("🔎  Buscar nas suas pastas",
                        host.openMenus.contains("pastas"), () -> {
                    host.openSearch("pastas");
                }));
                a.add(MenuAction.stay("＋  Nova pasta", false, () -> host.promptName("Nova pasta", "",
                        name -> { host.currentTopic = host.store.addTopic(name); host.render(); })));
                a.add(MenuAction.choice("⇅  Ordenação das pastas",
                        new String[]{"Recentes", "A–Z", "Mais imagens", "Minha ordem"},
                        host.sortMode, mode -> {
                            host.sortMode = mode; host.store.folderSortMode = mode;
                            host.store.save(); host.render();
                        }));
                a.add(new MenuAction("↕  Reorganizar pastas", host.reorderFoldersMode, () -> {
                    if (host.reorderFoldersMode) host.finishReorder(); else host.enterFolderReorder();
                }));
                if (!host.query.isEmpty()) a.add(new MenuAction("✕  Limpar busca", false,
                        () -> { host.query = ""; host.openMenus.remove("pastas");
                            host.refreshFilteredTopics(); host.render(); }));
                break;
            case 2: // Prancheta
                if (host.boardOpen && host.currentBoard != null) {
                    final Store.Board board = host.currentBoard;
                    a.add(MenuAction.stay("＋  Adicionar imagem", false, () -> host.askAddImageSource(board)));
                    a.add(MenuAction.stay("📥  Importar das Pastas", false, () -> host.askFolderToImportToBoard(board)));
                    a.add(MenuAction.stay("✎  Notas da imagem selecionada", false, () ->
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
                    a.add(new MenuAction("🔃  Rodar para paisagem",
                            host.boardLandscape, host::toggleBoardLandscape));
                    a.add(MenuAction.stay("⋮  Opções da prancheta", false, () -> host.boardOptions(board)));
                }
                a.add(MenuAction.stay("＋  Nova prancheta", false, () -> host.promptName("Nova prancheta", "",
                        name -> host.openBoard(host.store.addBoard(name)))));
                a.add(MenuAction.stay("❓  Ajuda da prancheta", false, host::showBoardHelp));
                if (host.boardOpen) a.add(new MenuAction("⇄  Trocar de prancheta", false,
                        () -> host.hierarchicalBack(() -> {
                            host.boardOpen = false; host.render();
                        })));
                // sem acao voltar: gesto nativo (Trocar fica)
                break;
            case 3: // Livros
                a.add(new MenuAction("🔎  Buscar nos seus livros",
                        host.openMenus.contains("livros"), () -> {
                    host.openSearch("livros");
                }));
                a.add(MenuAction.stay("＋  Adicionar livros", false, () -> host.readerController.bookAddOptions()));
                a.add(MenuAction.stay("📁  Escolher/trocar pasta de PDFs", false,
                        () -> host.readerController.pickBookFolder()));
                boolean hasBookFolder = host.store.booksFolderUri != null
                        && !host.store.booksFolderUri.isEmpty();
                if (hasBookFolder) {
                    a.add(new MenuAction("↻  Atualizar pasta", false,
                            () -> host.readerController.scanBookFolder()));
                    a.add(MenuAction.stay("Remover pasta", false,
                            () -> host.readerController.confirmRemoveBookFolder()));
                }
                a.add(MenuAction.choice("⇅  Ordenação dos livros",
                        new String[]{"Recentes", "A–Z", "Mais páginas"},
                        host.readerController.bookSortMode,
                        mode -> { host.readerController.bookSortMode = mode; host.render(); }));
                if (!host.query.isEmpty()) a.add(new MenuAction("✕  Limpar busca", false,
                        () -> { host.query = ""; host.openMenus.remove("livros");
                            host.readerController.refreshFilteredBooks();
                            host.render(); }));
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
                if (!host.lessonsController.lessonQuery.trim().isEmpty()) {
                    a.add(new MenuAction("▶  Abrir busca no YouTube", false, () ->
                            host.openUrl(NetUtil.youtubeSearchFallbackUrl(
                                    host.lessonsController.lessonQuery))));
                }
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
                a.add(new MenuAction("🌈  Todas as seções",
                        host.colorsController.colorsTopic == -1,
                        () -> { host.colorsController.colorsTopic = -1; host.render(); }));
                break;
            case 6: // Perfil
                a.add(MenuAction.stay("🖼️  Foto de capa", false, host::askCoverSource));
                a.add(MenuAction.stay("👤  Foto de perfil", false, host::pickProfilePhoto));
                a.add(new MenuAction("♿  Acessibilidade", host.accessibilityOn(),
                        () -> host.setAccessibilityOn(!host.accessibilityOn())));
                a.add(new MenuAction("🗑️  Lixeira", false,
                        () -> { host.trashOpen = true; host.render(); }));
                a.add(new MenuAction("💾  Backup", false, () -> goTab(host, MainActivity.TAB_BACKUP)));
                a.add(MenuAction.stay("🚪  Sair do app", false, host::confirmExit));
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
            case 11: // Loja de temas: funções em submenus
                a.add(new MenuAction("🎨  Temas prontos", false,
                        () -> ThemeStore.openSection(host, "temas")));
                a.add(new MenuAction("🎨  Cores do app", false,
                        () -> ThemeStore.openSection(host, "cores")));
                a.add(new MenuAction("Forma dos botões e cartões", false,
                        () -> ThemeStore.openSection(host, "dim-0")));
                a.add(new MenuAction("Ícones", false,
                        () -> ThemeStore.openSection(host, "dim-1")));
                a.add(new MenuAction("Fonte", false,
                        () -> ThemeStore.openSection(host, "dim-2")));
                a.add(new MenuAction("Pastas", false,
                        () -> ThemeStore.openSection(host, "dim-3")));
                a.add(new MenuAction("Transição de telas", false,
                        () -> ThemeStore.openSection(host, "dim-4")));
                a.add(new MenuAction("🖼️  Fundo da tela", false,
                        () -> ThemeStore.openSection(host, "dim-5")));
                a.add(new MenuAction("✨  Geração por IA", false,
                        () -> ThemeStore.openSection(host, "geracao-ia")));
                a.add(new MenuAction("Tela de início", false,
                        () -> ThemeStore.openSection(host, "dim-6")));
                a.add(new MenuAction("🎚️  Tamanho e saturação", false,
                        () -> ThemeStore.openSection(host,
                                "tamanho-saturacao")));
                break;
            case 10: // Backup
                a.add(MenuAction.stay("⬆  Exportar backup…", false, () ->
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
                a.add(MenuAction.stay("⬇  Importar backup e restaurar", false, () -> {
                    android.content.Intent intent = new android.content.Intent(
                            android.content.Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    intent.setType("application/zip");
                    host.startActivityForResult(intent, MainActivity.REQ_IMPORT_BACKUP);
                }));
                a.add(MenuAction.stay("🔄  Verificar atualização (GitHub)", false,
                        () -> UpdateUtil.checkForUpdate(host, true)));
                a.add(MenuAction.stay("🔄  Verificar atualização (Muse)", false,
                        () -> UpdateUtil.checkMuseUpdate(host, true)));
                a.add(MenuAction.stay("🧹  Limpar cache", false, () -> BackupViews.askClearCache(host)));
                break;
            default: // Ajuda e demais: tela cheia vem do global abaixo
                break;
        }
        // global útil em qualquer tela (a Loja de temas é aba do
        // menu agora, não função espalhada no submenu das outras)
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
        // sem segundo boxBlur aqui: a captura ja desfoca; o
        // blur extra na UI era travamento na abertura do popup
        host.mainMenuBlurBitmap = bd.bmp;
        bd.fallback = UiChrome.backgroundTint(host);
        return bd;
    }

    /** Recaptura do fundo ao trocar de aba na cascata: o
     *  desfoque anterior ja cobre a tela (nada nitido), entao
     *  a troca do bitmap pode esperar a aba nova assentar;
     *  toques seguidos coalescem pelo token. A ABERTURA nao
     *  usa isto: captura barata sincrona no primeiro quadro. */
    private static void scheduleMenuBackdrop(MainActivity host,
            MenuFrame frame, ImageView blurBg, View scrim,
            int[] token, long delayMs) {
        final int my = ++token[0];
        frame.overlay.postDelayed(() -> {
            if (my != token[0] || blurBg == null
                    || !host.menuFrames.contains(frame)) return;
            MenuBackdrop bd = captureMenuBackdrop(host);
            if (bd.bmp != null) {
                blurBg.setImageBitmap(bd.bmp);
                blurBg.setAlpha(1.0f);
                scrim.setBackgroundColor(ColorUtil.withAlpha(
                        UiChrome.backgroundTint(host), 64));
            }
        }, delayMs);
    }

    /** Fundo da camada empilhada: o mesmo desfoque da camada de
     *  baixo, sem recapturar (pegaria o submenu) nem reciclar o
     *  bitmap que ela ainda usa ao ser revelada no retrocesso. */
    private static MenuBackdrop reuseBackdrop(MainActivity host) {
        MenuBackdrop bd = new MenuBackdrop();
        bd.bmp = host.mainMenuBlurBitmap;
        bd.fallback = UiChrome.backgroundTint(host);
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
        int card = UiChrome.popupCardColor(host);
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
                // separador é só respiro: nenhuma linha fina
                // desenhada no submenu (tom/sombra/desfoque)
                ref.view.setBackgroundColor(0x00000000);
            }
        }
    }

    /** Versão instalada, para o cabeçalho do menu. */
    private static String appVersion(MainActivity host) {
        try {
            String v = host.getPackageManager()
                    .getPackageInfo(host.getPackageName(), 0).versionName;
            return v == null ? "" : v;
        } catch (Exception e) { return ""; }
    }

    /** Botão de grade do menu: ícone + rótulo, sem moldura/chip
     *  atrás do glifo, tinta do cartão fosco. */
    private static Button menuGridButton(MainActivity host, String label,
                                         boolean selected, int minHeightDp) {
        Button item = host.bigButton(label, selected);
        int screenWDp = Math.round(host.getResources()
                .getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        UiChrome.capButtonIcon(host, item,
                StartScreenPolicy.panelIconDp(
                        Appearance.tabIconPercent, screenWDp));
        menuItemStyle(host, item, selected);
        item.setGravity(android.view.Gravity.CENTER);
        item.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));
        item.setTextSize(14.0f * Appearance.fontScaleFactor(false));
        item.setMinHeight(host.dp(Math.max(minHeightDp,
                Design.iconDp(true, false, selected,
                        Appearance.tabIconPercent) + 38)));
        return item;
    }


    /** Menu do ☰ flutuante (canto superior direito, sobre o
     *  conteúdo em tela total): popup à direita com o fundo
     *  desfocado atrás, submenus da aba em uso à direita e, em
     *  paralelo à esquerda deles, a cascata só de ícones das
     *  outras abas. Tocar numa aba da cascata vai direto para
     *  ela AINDA com o menu aberto: o conteúdo atrás troca, o
     *  destaque anda e os submenus passam a ser os da aba nova.
     *  O popup só fecha pelo gesto/botão nativo de retorno
     *  (Xiaomi/POCO/Redmi), um nível por vez — tocar fora não
     *  fecha e não há botão de voltar. Sem caixas
     *  nem bordas: só ícone e nome resumido. */
    static void showTabSubmenu(MainActivity host) {
        if (host.mainMenuOverlay != null || host.root == null) return;
        // desfoque ja no primeiro quadro: captura barata
        // sincrona (1/24, sem segundo blur), nada de adiamento
        final MenuBackdrop backdrop = captureMenuBackdrop(host);
        final java.util.List<MenuRef> refs = new java.util.ArrayList<>();
        int screenWDp = Math.round(host.getResources().getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        int screenHDp = Math.round(host.getResources().getDisplayMetrics().heightPixels
                / host.getResources().getDisplayMetrics().density);
        // popup mais estreito e mais longo: largura total da
        // regra pura (cascata + submenus dentro dela), altura
        // quase a tela toda; cascata inteira, sem corte
        int popupW = MenuNavigation.popupWidthDp(screenWDp,
                Design.navIconDp(true, Appearance.navIconPercent));
        int cascadeW = MenuNavigation.cascadeWidthDp(popupW,
                Design.navIconDp(true, Appearance.navIconPercent));
        int popupH = MenuNavigation.submenuMaxHeightDp(screenHDp);
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setPadding(host.dp(10), host.dp(Design.CARD_PAD_V_DP),
                host.dp(12), host.dp(Design.SPACE_M));
        card.setBackground(UiChrome.popupBg(host));
        card.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        card.setClipToOutline(true);
        card.setClickable(true);
        LinearLayout columns = new LinearLayout(host);
        columns.setOrientation(0);
        // --- cascata das abas: só ícones, ordem salva ---
        ScrollView cascadeScroll = new ElasticScrollView(host);
        cascadeScroll.setVerticalScrollBarEnabled(false);
        cascadeScroll.setClipToPadding(false);
        cascadeScroll.setPadding(0, 0, 0, 0);
        LinearLayout cascade = new LinearLayout(host);
        cascade.setOrientation(1);
        cascade.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        cascade.setPadding(0, 0, 0, 0);
        cascade.setClipChildren(true);
        cascade.setClipToPadding(true);
        cascadeScroll.addView(cascade);
        columns.addView(cascadeScroll, new LinearLayout.LayoutParams(
                host.dp(cascadeW), -1));
        // --- submenus da aba em uso, à direita ---
        LinearLayout right = new LinearLayout(host);
        right.setOrientation(1);
        android.widget.TextView title = host.text(
                currentScreenName(host), 17.0f, Ui.TEXT, true);
        right.addView(title);
        android.widget.TextView sub = host.text(
                "Funções desta aba", 11.0f, Ui.TEXT_DIM, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.bottomMargin = host.dp(8);
        sub.setLayoutParams(subLp);
        right.addView(sub);
        ScrollView listScroll = new ElasticScrollView(host);
        listScroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        listScroll.addView(listBox);
        right.addView(listScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        columns.addView(right, new LinearLayout.LayoutParams(0, -1, 1.0f));
        card.addView(columns, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // fim do popup: casinha no canto inferior direito
        // (onde ficava, abaixo da antiga seta). Sem botao de
        // voltar nem toque fora: sair e pelo gesto/botao
        // nativo de retorno, um nivel por vez.
        LinearLayout foot = new LinearLayout(host);
        foot.setOrientation(0);
        foot.setGravity(android.view.Gravity.BOTTOM);
        View footSpacer = new View(host);
        foot.addView(footSpacer, new LinearLayout.LayoutParams(0, 1, 1.0f));
        LinearLayout footStack = new LinearLayout(host);
        footStack.setOrientation(1);
        footStack.setGravity(android.view.Gravity.END);
        // sem seta de voltar: gesto nativo fecha um nivel;
        // casinha fica no canto inferior direito do popup
        Button home = host.chip("🏠", false);
        menuItemStyle(host, home, false);
        UiChrome.applyAppIconRaw(host, home, "🏠",
                Design.navIconDp(false, Appearance.navIconPercent),
                UiChrome.popupCardColor());
        home.setContentDescription("Voltar à tela inicial");
        home.setOnClickListener(v -> closeMainMenuAnimated(host,
                () -> host.showStartHubBase()));
        int footHomeCell = Math.max(64,
                Design.navIconDp(false,
                        Appearance.navIconPercent) + 12);
        LinearLayout.LayoutParams homeLp = new LinearLayout.LayoutParams(
                host.touchDp(footHomeCell),
                host.touchDp(footHomeCell));
        homeLp.gravity = android.view.Gravity.END;
        footStack.addView(home, homeLp);
        foot.addView(footStack);
        card.addView(foot);
        FrameLayout overlay = new FrameLayout(host);
        overlay.setElevation(host.dp(
                MenuNavigation.MENU_OVERLAY_ELEVATION_DP));
        final ImageView[] blurBgRef = {null};
        {
            ImageView blurBg = new ImageView(host);
            blurBg.setScaleType(ImageView.ScaleType.FIT_XY);
            if (backdrop.bmp != null) {
                blurBg.setImageBitmap(backdrop.bmp);
            }
            blurBg.setAlpha(1.0f);
            overlay.addView(blurBg, new FrameLayout.LayoutParams(-1, -1));
            blurBgRef[0] = blurBg;
        }
        View scrim = new View(host);
        scrim.setBackgroundColor(backdrop.bmp != null
                ? ColorUtil.withAlpha(
                        UiChrome.backgroundTint(host), 64)
                : ColorUtil.withAlpha(backdrop.fallback, 235));
        scrim.setAlpha(1.0f);
        // tocar fora NÃO fecha: só o Voltar do fim do popup ou
        // o gesto/botão nativo de retorno fecham
        scrim.setClickable(true);
        scrim.setOnClickListener(v -> { });
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        // popup encostado no superior direito, do mesmo lado do
        // ☰ flutuante que o chamou, sobre o conteúdo desfocado
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                host.dp(popupW), host.dp(popupH),
                android.view.Gravity.TOP | android.view.Gravity.END);
        cardLp.setMargins(host.dp(8), host.dp(10), host.dp(8), host.dp(12));
        overlay.addView(card, cardLp);
        MenuFrame frame = new MenuFrame(MenuNavigation.LEVEL_SUBMENU);
        frame.overlay = overlay;
        frame.drawer = card;
        frame.scrim = scrim;
        frame.ownsBackdrop = true;
        // (re)monta cascata + submenus para a aba em uso; ao
        // trocar de aba pela cascata o menu continua aberto e
        // só este conteúdo se refaz, no mesmo popup
        final Runnable[] refresh = new Runnable[1];
        final int[] backdropToken = {0};
        refresh[0] = () -> {
            refs.clear();
            refs.add(new MenuRef(title, false, false));
            refs.add(new MenuRef(sub, false, true));
            refs.add(new MenuRef(home, false, false));
            title.setText(currentScreenName(host));
            cascade.removeAllViews();
            for (int tabIndex : menuOrder(host)) {
                final int target = tabIndex;
                boolean active = host.tab == tabIndex
                        && host.currentTopic == null && !host.trashOpen
                        && !host.socialWebOpen
                        && !host.viewerController.open
                        && !host.readerController.readerOpen
                        // prancheta aberta e detalhe, igual pasta:
                        // tocar em Prancheta volta a lista
                        && !(tabIndex == MainActivity.TAB_BOARD
                                && host.boardOpen);
                String label = BottomNav.TAB_LABELS[tabIndex];
                String emoji = label.substring(0, label.indexOf(' '));
                Button item = host.chip(emoji, false);
                menuItemStyle(host, item, active);
                // só o ícone, sem caixa: a aba em uso maior que
                // as outras; nome resumido na descrição falada
                UiChrome.applyAppIconRaw(host, item, emoji,
                        MenuNavigation.cascadeIconDp(cascadeW,
                                Design.navIconDp(active,
                                        Appearance.navIconPercent)),
                        UiChrome.popupCardColor());
                // sem padding/minimo do botao estourando a
                // coluna: era o corte dos icones na esquerda
                item.setPadding(0, 0, 0, 0);
                item.setMinWidth(0);
                item.setMinimumWidth(0);
                item.setIncludeFontPadding(false);
                item.setContentDescription(BottomNav.tabName(tabIndex)
                        + (active ? " (aba atual)" : ""));
                item.setAlpha(active ? 1.0f : 0.88f);
                int cellH = MenuNavigation.cascadeCellHeightDp(
                        MenuNavigation.cascadeIconDp(cascadeW,
                                Design.navIconDp(active,
                                        Appearance.navIconPercent)));
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(
                                host.dp(cascadeW), host.dp(cellH));
                lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
                item.setLayoutParams(lp);
                item.setOnClickListener(v -> {
                    if (active) return;
                    // vai direto para a aba ainda com o menu
                    // aberto; o popup se refaz para ela
                    goTabFromBar(host, target);
                    overlay.post(() -> {
                        if (host.menuFrames.contains(frame)) {
                            refresh[0].run();
                        }
                    });
                    // fundo desfocado acompanha a aba nova atras,
                    // mas NAO no clique: capturar+desfocar a tela
                    // inteira na UI travava a troca. Agenda uma
                    // recaptura so, depois da transicao assentar;
                    // toques seguidos na cascata coalescem nela.
                    scheduleMenuBackdrop(host, frame, blurBgRef[0],
                            scrim, backdropToken, 90L);
                });
                cascade.addView(item);
                refs.add(new MenuRef(item, active, false));
            }
            listBox.removeAllViews();
            listScroll.scrollTo(0, 0);
            for (MenuAction action : contextualActions(host)) {
                Button item = host.bigButton(
                        (action.selected ? "✓ " : "") + action.label,
                        action.selected);
                menuItemStyle(host, item, action.selected);
                item.setGravity(android.view.Gravity.START
                        | android.view.Gravity.CENTER_VERTICAL);
                UiChrome.capButtonIcon(host, item,
                        IconFitPolicy.fitBesideLabelDp(
                                Design.iconDp(true, false,
                                        action.selected,
                                        Appearance.tabIconPercent),
                                popupW - cascadeW
                                        - MenuNavigation.POPUP_PAD_DP,
                                Design.SPACE_M, 64));
                item.setPadding(host.dp(Design.SPACE_M), host.dp(10), host.dp(Design.SPACE_S), host.dp(10));
                item.setMinHeight(host.touchDp(Math.max(64, Design.iconDp(true, false, true, Appearance.tabIconPercent) + 28)));
                LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                        -1, LinearLayout.LayoutParams.WRAP_CONTENT);
                itemLp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                item.setLayoutParams(itemLp);
                item.setOnClickListener(v -> runMenuAction(host, action));
                listBox.addView(item);
                refs.add(new MenuRef(item, action.selected, false));
            }
            adaptMenuItems(host, refs);
        };
        refresh[0].run();
        pushFrame(host, frame, false);
        overlay.post(() -> adaptMenuItems(host, refs));
    }

    static void showMainMenu(MainActivity host) {
        showMainMenu(host, false);
    }

    /** Menu antigo em tela cheia, agora só camada interna
     *  (reordenar abas pela alça e ações da tela), empilhado
     *  sobre o acesso anterior: voltar retorna a ele. Não é
     *  mais abertura, voltar da raiz nem "Abas do app". */
    static void showMainMenu(MainActivity host, boolean base) {
        if (host.root == null || host.mainMenuClosing) {
            host.menuSettledOnce = false; // nao vaza p/ proximo menu
            return;
        }
        MenuFrame top = topFrame(host);
        if (top != null && top.level == MenuNavigation.LEVEL_MAIN) {
            host.menuSettledOnce = false;
            return;
        }
        final boolean stacked = top != null;
        // menu da abertura: já nasce assentado atrás da splash
        // opaca, para o fundo desfocado ser ele de verdade
        final boolean settled = host.menuSettledOnce;
        host.menuSettledOnce = false;
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
                          "💾  Backup", "🛍️  Loja de temas"};
        // empilhado sobre o submenu, reaproveita o desfoque dele:
        // recapturar pegaria o submenu e reciclava o bitmap em uso
        final MenuBackdrop backdrop = stacked
                ? reuseBackdrop(host) : captureMenuBackdrop(host);
        final java.util.List<MenuRef> menuRefs = new java.util.ArrayList<>();
        LinearLayout drawer = new LinearLayout(host);
        drawer.setOrientation(1);
        drawer.setPadding(host.dp(Design.SPACE_XXL), host.dp(Design.SPACE_XXL), host.dp(Design.SPACE_XXL), host.dp(Design.SPACE_L));
        // tela cheia por padrão, mesmo desenho fosco do tema:
        // o conteúdo rola por dentro e o rodapé fica no fim da tela
        drawer.setBackground(UiChrome.popupBg(host));
        drawer.setElevation(0f);
        drawer.setClipToOutline(true);
        // area vazia da gaveta consome o toque: nao cai no scrim
        // (no menu-base isso abria a confirmacao de saida)
        drawer.setClickable(true);
        // cabeçalho em todas as abas, igual ao Perfil: só a foto
        // do usuário com a capa por trás e, abaixo, o nome dele
        // (versão/data/nome do app ficam no rodapé centralizado)
        String version = appVersion(host);
        FrameLayout coverFrame = new FrameLayout(host);
        coverFrame.setBackground(host.roundedBg(Ui.SURFACE, 18));
        coverFrame.setClipToOutline(true);
        coverFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view,
                    android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(),
                        view.getHeight(), host.dp(18));
            }
        });
        LinearLayout.LayoutParams coverLp =
                new LinearLayout.LayoutParams(-1, host.dp(150));
        coverLp.bottomMargin = host.dp(-46);
        coverFrame.setLayoutParams(coverLp);
        ImageView coverImg = new ImageView(host);
        coverImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ProfileTab.loadCoverInto(host, coverImg);
        coverFrame.addView(coverImg, new FrameLayout.LayoutParams(-1, -1));
        drawer.addView(coverFrame);
        LinearLayout who = new LinearLayout(host);
        who.setOrientation(1);
        who.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        android.view.View menuAvatar = host.avatarView(128, 52.0f);
        who.addView(menuAvatar);
        // foto de perfil comum e parada no menu
        android.widget.TextView whoName = host.text(
                host.store.profileName == null || host.store.profileName.trim().isEmpty()
                        ? "Victor" : host.store.profileName.trim(), 24.0f, Ui.TEXT, true);
        whoName.setGravity(android.view.Gravity.CENTER);
        whoName.setPadding(0, host.dp(12), 0, 0);
        who.addView(whoName);
        menuRefs.add(new MenuRef(whoName, false, false));
        drawer.addView(who);
        // caminho do menu: voltar / título da seção / avançar, sem
        // perder o caminho anterior (MenuNavigation)
        // abre direto na grade de abas como raiz do caminho:
        // voltar dela desce um nível da pilha (submenu ou, no
        // menu-base, confirmação de saída), sem página invisível
        final MenuNavigation nav =
                new MenuNavigation(MenuNavigation.TABS);
        LinearLayout navRow = new LinearLayout(host);
        navRow.setOrientation(0);
        navRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(-1, -2);
        navLp.topMargin = host.dp(10);
        navRow.setLayoutParams(navLp);
        // sem botao de voltar: gesto nativo desce um nivel
        final android.widget.TextView navTitle = host.text("Menu", 14.0f, Ui.TEXT, true);
        navTitle.setGravity(android.view.Gravity.CENTER);
        final Button fwdBtn = host.chip("Avançar ›", false);
        menuItemStyle(host, fwdBtn, false);
        navRow.addView(navTitle, new LinearLayout.LayoutParams(0, -2, 1.0f));
        navRow.addView(fwdBtn, new LinearLayout.LayoutParams(-2, host.touchDp(44)));
        drawer.addView(navRow);
        menuRefs.add(new MenuRef(navTitle, false, false));
        menuRefs.add(new MenuRef(fwdBtn, false, false));
        ScrollView drawerScroll = new ElasticScrollView(host);
        drawerScroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        drawerScroll.addView(listBox);
        // peso 1: a grade ocupa o meio da tela cheia e empurra
        // fechar + rodapé para o fim, em qualquer seção
        drawer.addView(drawerScroll,
                new LinearLayout.LayoutParams(-1, 0, 1.0f));
        final java.util.List<Integer> order = menuOrder(host);
        final Runnable[] renderPage = new Runnable[1];
        final int[] pageDirection = {0};
        final java.util.List<MenuRef> pageRefs =
                new java.util.ArrayList<>();
        final Runnable adapt = () -> {
            java.util.List<MenuRef> all =
                    new java.util.ArrayList<>(menuRefs);
            all.addAll(pageRefs);
            adaptMenuItems(host, all);
        };
        // grade 2 colunas de botões com ícone lado a lado
        java.util.function.BiConsumer<java.util.List<? extends View>, Integer> addGrid =
                (buttons, minHeightDp) -> {
            for (int i = 0; i < buttons.size(); i += 2) {
                LinearLayout row = new LinearLayout(host);
                row.setOrientation(0);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
                rowLp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                row.setLayoutParams(rowLp);
                for (int j = i; j < Math.min(i + 2, buttons.size()); j++) {
                    LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
                    if (j == i) cell.rightMargin = host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                    buttons.get(j).setLayoutParams(cell);
                    row.addView(buttons.get(j));
                }
                if (buttons.size() - i == 1) {
                    // ímpar: célula vazia mantém a grade alinhada
                    View spacer = new View(host);
                    LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(
                            0, 1, 1.0f);
                    cell.leftMargin = host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                    spacer.setLayoutParams(cell);
                    row.addView(spacer);
                }
                listBox.addView(row);
            }
        };
        renderPage[0] = () -> {
            // refs da pagina anterior saem junto com as vistas:
            // menuRefs nao cresce a cada troca de pagina
            pageRefs.clear();
            listBox.removeAllViews();
            drawerScroll.scrollTo(0, 0);
            String page = nav.current();
            navTitle.setText(MenuNavigation.ACTIONS.equals(page)
                    ? "Nesta tela · " + currentScreenName(host)
                    : MenuNavigation.TABS.equals(page) ? "Abas do app" : "Menu");
            fwdBtn.setEnabled(nav.canForward());
            fwdBtn.setAlpha(nav.canForward() ? 1.0f : 0.35f);
            if (MenuNavigation.HOME.equals(page)) {
                // abas de funções como botões com ícone lado a lado;
                // tocar troca o conteúdo pela seção, na mesma tela
                java.util.List<Button> sections = new java.util.ArrayList<>();
                Button toActions = menuGridButton(host,
                        "🎨  Nesta tela\n" + currentScreenName(host), false, 84);
                toActions.setOnClickListener(v -> {
                    pageDirection[0] = nav.open(MenuNavigation.ACTIONS);
                    renderPage[0].run();
                });
                sections.add(toActions);
                pageRefs.add(new MenuRef(toActions, false, false));
                Button toTabs = menuGridButton(host,
                        "🧭  Abas do app\n" + names.length + " abas", false, 84);
                toTabs.setOnClickListener(v -> {
                    pageDirection[0] = nav.open(MenuNavigation.TABS);
                    renderPage[0].run();
                });
                sections.add(toTabs);
                pageRefs.add(new MenuRef(toTabs, false, false));
                addGrid.accept(sections, 84);
            } else if (MenuNavigation.ACTIONS.equals(page)) {
                java.util.List<Button> buttons = new java.util.ArrayList<>();
                for (MenuAction action : contextualActions(host)) {
                    Button item = menuGridButton(host,
                            (action.selected ? "✓ " : "") + action.label,
                            action.selected, 76);
                    item.setOnClickListener(v -> runMenuAction(host, action));
                    buttons.add(item);
                    pageRefs.add(new MenuRef(item, action.selected, false));
                }
                addGrid.accept(buttons, 76);
            } else {
                android.widget.TextView hint = host.text(
                        "Segure a alça ≡ por 4 segundos e arraste para reordenar", 11.0f, Ui.TEXT_DIM, false);
                hint.setGravity(android.view.Gravity.CENTER);
                LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
                hintLp.bottomMargin = host.dp(6);
                hint.setLayoutParams(hintLp);
                listBox.addView(hint);
                pageRefs.add(new MenuRef(hint, false, true));
                Button toActions = menuGridButton(host,
                        "🎨  Nesta tela · " + currentScreenName(host)
                                + "  ›", false, 64);
                toActions.setOnClickListener(v -> {
                    pageDirection[0] =
                            nav.open(MenuNavigation.ACTIONS);
                    renderPage[0].run();
                });
                LinearLayout.LayoutParams toActionsLp =
                        new LinearLayout.LayoutParams(-1, -2);
                toActionsLp.bottomMargin =
                        host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                toActions.setLayoutParams(toActionsLp);
                listBox.addView(toActions);
                pageRefs.add(new MenuRef(toActions, false, false));
                final java.util.List<View> buttons = new java.util.ArrayList<>();
                for (int pos = 0; pos < order.size(); pos++) {
                    final int tabIndex = order.get(pos);
                    final int myPos = pos;
                    boolean current = host.tab == tabIndex && host.currentTopic == null
                            && !host.trashOpen && !host.socialWebOpen;
                    Button item = menuGridButton(host, names[tabIndex], current, 72);
                    item.setOnClickListener(v ->
                            closeMainMenuAnimated(host, () -> goTab(host, tabIndex)));
                    // alça de 3 tracinhos no canto: segurar por
                    // 4 segundos levanta a aba; arrastar pela alça
                    // reordena com animação em tempo real (as outras
                    // abas deslizam para a posição prevista)
                    FrameLayout cell = new FrameLayout(host);
                    cell.addView(item, new FrameLayout.LayoutParams(-1, -1));
                    android.widget.TextView handle = host.text(
                            "≡", 16.0f, Ui.TEXT_DIM, true);
                    handle.setGravity(android.view.Gravity.CENTER);
                    handle.setAlpha(0.65f);
                    FrameLayout.LayoutParams handleLp =
                            new FrameLayout.LayoutParams(
                                    host.dp(36), host.dp(36),
                                    android.view.Gravity.TOP
                                            | android.view.Gravity.END);
                    handleLp.setMargins(0, host.dp(2), host.dp(4), 0);
                    handle.setLayoutParams(handleLp);
                    if (host.accessibilityOn()) {
                        handle.setContentDescription(
                                "Segurar para reordenar " + names[tabIndex]);
                    }
                    cell.addView(handle);
                    handle.setOnTouchListener(new View.OnTouchListener() {
                        private float startX; private float startY;
                        private float lastDx; private float lastDy;
                        private boolean dragging; private boolean down;
                        private int liveTarget = myPos;
                        private final Runnable lift = () -> {
                            if (!down || dragging) return;
                            dragging = true;
                            liveTarget = myPos;
                            cell.animate().cancel();
                            cell.setAlpha(0.92f);
                            cell.setScaleX(1.03f);
                            cell.setScaleY(1.03f);
                            cell.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
                            cell.bringToFront();
                            handle.setAlpha(1.0f);
                            // so depois de levantar a rolagem e
                            // bloqueada; antes, arrastar a alca
                            // rola a lista normalmente
                            if (handle.getParent() != null
                                    && handle.getParent().getParent()
                                            != null
                                    && handle.getParent().getParent()
                                            .getParent() != null) {
                                handle.getParent().getParent()
                                        .getParent()
                                        .requestDisallowInterceptTouchEvent(
                                                true);
                            }
                        };
                        private void preview(int target) {
                            float cellW = cell.getWidth()
                                    + host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                            float cellH = cell.getHeight()
                                    + host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                            for (int p2 = 0; p2 < buttons.size(); p2++) {
                                if (p2 == myPos) continue;
                                int previewPos = p2;
                                if (myPos < target && p2 > myPos
                                        && p2 <= target) previewPos = p2 - 1;
                                if (myPos > target && p2 >= target
                                        && p2 < myPos) previewPos = p2 + 1;
                                View other = buttons.get(p2);
                                other.animate().cancel();
                                other.animate()
                                        .translationX(((previewPos % 2)
                                                - (p2 % 2)) * cellW)
                                        .translationY(((previewPos / 2)
                                                - (p2 / 2)) * cellH)
                                        .setDuration(Motion.duration(220L))
                                        .setInterpolator(MotionCurves.OUT)
                                        .start();
                            }
                        }
                        @Override public boolean onTouch(View v,
                                android.view.MotionEvent e) {
                            if (e.getActionMasked()
                                    == android.view.MotionEvent.ACTION_DOWN) {
                                startX = e.getRawX(); startY = e.getRawY();
                                lastDx = 0f; lastDy = 0f;
                                dragging = false; down = true;
                                liveTarget = myPos;
                                // tempo de segurança: 4 segundos
                                // segurando a alça antes de reordenar
                                v.postDelayed(lift,
                                        MenuNavigation.REORDER_HOLD_MS);
                                return true;
                            } else if (e.getActionMasked()
                                    == android.view.MotionEvent.ACTION_MOVE) {
                                float dx = e.getRawX() - startX;
                                float dy = e.getRawY() - startY;
                                if (!dragging) {
                                    // mover antes dos 4s cancela:
                                    // é rolagem/toque, não reordenar
                                    if (Math.hypot(dx, dy) > host.dp(24)) {
                                        v.removeCallbacks(lift);
                                    }
                                    return true;
                                }
                                lastDx = dx; lastDy = dy;
                                cell.setTranslationX(dx);
                                cell.setTranslationY(dy);
                                float cellW = cell.getWidth()
                                        + host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                                float cellH = cell.getHeight()
                                        + host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                                int target = MenuNavigation.gridTarget(
                                        myPos, order.size(), 2,
                                        dx, dy, cellW, cellH);
                                if (target != liveTarget) {
                                    liveTarget = target;
                                    preview(target);
                                }
                                return true;
                            } else if (e.getActionMasked()
                                    == android.view.MotionEvent.ACTION_UP
                                    || e.getActionMasked()
                                            == android.view.MotionEvent.ACTION_CANCEL) {
                                down = false;
                                v.removeCallbacks(lift);
                                if (dragging) {
                                    boolean cancelled = e.getActionMasked()
                                            == android.view.MotionEvent.ACTION_CANCEL;
                                    final int target = cancelled
                                            ? myPos : liveTarget;
                                    float cellW = cell.getWidth()
                                            + host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                                    float cellH = cell.getHeight()
                                            + host.dp(ButtonLayoutStandard.STACK_GAP_DP);
                                    float settleX = ((target % 2)
                                            - (myPos % 2)) * cellW;
                                    float settleY = ((target / 2)
                                            - (myPos / 2)) * cellH;
                                    cell.animate().cancel();
                                    cell.animate()
                                            .translationX(settleX)
                                            .translationY(settleY)
                                            .alpha(1.0f).scaleX(1.0f)
                                            .scaleY(1.0f)
                                            .setDuration(Motion.duration(
                                                    MenuNavigation.PAGE_BASE_MS))
                                            .setInterpolator(MotionCurves.OUT)
                                            .withEndAction(() -> {
                                                cell.setTranslationX(0f);
                                                cell.setTranslationY(0f);
                                                cell.setElevation(0f);
                                                if (target != myPos) {
                                                    order.remove(myPos);
                                                    order.add(target, tabIndex);
                                                    saveMenuOrder(host, order);
                                                }
                                                renderPage[0].run();
                                            }).start();
                                    dragging = false;
                                    return true;
                                }
                            }
                            return true;
                        }
                    });
                    buttons.add(cell);
                    pageRefs.add(new MenuRef(item, current, false));
                }
                addGrid.accept(buttons, 72);
            }
            // troca de página do menu na transição escolhida,
            // no sentido do caminho, a 1x, sem bloquear o
            // toque nem reconstruir a tela atrás
            if (pageDirection[0] != 0) {
                TransitionAnim.applyEnter(host, listBox,
                        pageDirection[0], true);
            }
            pageDirection[0] = 0;
            listBox.post(adapt);
        };
        fwdBtn.setOnClickListener(v -> {
            pageDirection[0] = nav.forward();
            if (pageDirection[0] != 0) renderPage[0].run();
        });
        renderPage[0].run();
        // sem fechar/voltar: gesto nativo fecha o menu
        // rodapé centralizado: data por cima, nome do app no meio
        // e versão no final
        LinearLayout footer = new LinearLayout(host);
        footer.setOrientation(1);
        footer.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams footerLp =
                new LinearLayout.LayoutParams(-1, -2);
        footerLp.topMargin = host.dp(14);
        footer.setLayoutParams(footerLp);
        String today = new java.text.SimpleDateFormat(
                "EEEE, d 'de' MMMM 'de' yyyy", new java.util.Locale("pt", "BR"))
                .format(new java.util.Date());
        if (!today.isEmpty()) {
            today = Character.toUpperCase(today.charAt(0))
                    + today.substring(1);
        }
        android.widget.TextView footerDate = host.text(
                today, 11.0f, Ui.TEXT_DIM, false);
        footerDate.setGravity(android.view.Gravity.CENTER);
        android.widget.TextView footerName = host.text(
                "VICTOR CRIA", 13.0f, Ui.TEXT, true);
        footerName.setGravity(android.view.Gravity.CENTER);
        android.widget.TextView footerVersion = host.text(
                version.isEmpty() ? "" : "versão " + version,
                11.0f, Ui.TEXT_DIM, false);
        footerVersion.setGravity(android.view.Gravity.CENTER);
        footer.addView(footerDate);
        footer.addView(footerName);
        footer.addView(footerVersion);
        drawer.addView(footer);
        menuRefs.add(new MenuRef(footerDate, false, true));
        menuRefs.add(new MenuRef(footerName, false, false));
        menuRefs.add(new MenuRef(footerVersion, false, true));
        FrameLayout overlay = new FrameLayout(host);
        overlay.setElevation(host.dp(
                MenuNavigation.MENU_OVERLAY_ELEVATION_DP));
        // fundo desfocado entra depois da transicao (captura
        // adiada); empilhado reusa o bitmap da camada de baixo
        final ImageView blurBg = new ImageView(host);
        if (host.mainMenuBlurBitmap != null) {
            blurBg.setImageBitmap(host.mainMenuBlurBitmap);
        }
        blurBg.setScaleType(ImageView.ScaleType.FIT_XY);
        blurBg.setAlpha(1.0f); // desfoque no primeiro quadro
        overlay.addView(blurBg, new FrameLayout.LayoutParams(-1, -1));
        View scrim = new View(host);
        // véu leve sobre o desfoque (o cartão já garante a leitura);
        // sem bitmap de desfoque, véu de fallback mais presente
        scrim.setBackgroundColor(backdrop.bmp != null
                ? ColorUtil.withAlpha(
                        UiChrome.backgroundTint(host), 64)
                : ColorUtil.withAlpha(backdrop.fallback, 235));
        scrim.setAlpha(1.0f);
        scrim.setClickable(true);
        scrim.setOnClickListener(v -> { }); // tocar fora nao fecha
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        drawer.setTranslationX(0.0f);
        drawer.setAlpha(1.0f);
        // por padrão ocupa a tela toda, com o mesmo desenho
        FrameLayout.LayoutParams drawerLp = new FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT);
        overlay.addView(drawer, drawerLp);
        MenuFrame frame = new MenuFrame(MenuNavigation.LEVEL_MAIN);
        frame.overlay = overlay;
        frame.drawer = drawer;
        frame.scrim = scrim;
        frame.nav = nav;
        frame.renderPage = renderPage[0];
        // pageDirection da camada é o mesmo array da página:
        // backMenuLevel escreve nele antes de renderizar
        System.arraycopy(pageDirection, 0, frame.pageDirection, 0, 1);
        frame.pageDirection[0] = 0;
        frame.ownsBackdrop = !stacked;
        frame.base = base && !stacked;
        // renderPage lê pageDirection local; sincroniza via frame
        frame.renderPage = () -> {
            pageDirection[0] = frame.pageDirection[0];
            renderPage[0].run();
            frame.pageDirection[0] = pageDirection[0];
        };
        pushFrame(host, frame, settled);
        // tinta do cartão em todos os itens ao abrir; assentado
        // atrás da splash, já vale para a captura do fundo
        adapt.run();
        overlay.post(adapt);
    }

    /** Seção "Abas do app" reutilizável (respiro + abas na
     *  ordem salva), para diálogos como Cores/Loja também terem a
     *  continuidade de navegação do menu unificado. */
    static void addTabsSection(MainActivity host, LinearLayout box, Runnable beforeNavigate) {
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda",
                          "🔗  Histórico de links", "💾  Backup",
                          "🛍️  Loja de temas"};
        // sem linha separadora: só o respiro marca a seção
        View spacer = new View(host);
        box.addView(spacer, new LinearLayout.LayoutParams(-1, host.dp(20)));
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
        section.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                -1, LinearLayout.LayoutParams.WRAP_CONTENT);
        secLp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
        section.setLayoutParams(secLp);
        section.setOnClickListener(v -> {
            boolean open = tabsBox.getVisibility() != View.VISIBLE;
            UiChrome.animateSectionToggle(host, tabsBox, open);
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
            item.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = host.dp(ButtonLayoutStandard.STACK_GAP_DP);
            item.setLayoutParams(lp);
            item.setOnClickListener(v -> {
                if (beforeNavigate != null) beforeNavigate.run();
                // espera a saida do dialogo, mas com token: outro
                // toque/navegacao no meio cancela este destino
                // (postDelayed cego trocava de aba por cima)
                final int generation = ++tabsSectionGeneration;
                final String navKey = host.navKeyNow();
                host.mainHandler.postDelayed(() -> {
                    if (generation == tabsSectionGeneration
                            && navKey.equals(host.navKeyNow())) {
                        goTab(host, target);
                    }
                }, Motion.delay(200L));
            });
            tabsBox.addView(item);
        }
    }
}
