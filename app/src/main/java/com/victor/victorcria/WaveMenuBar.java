package com.victor.victorcria;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Estilo de menu VICTOR 001 (rodapé ondulado) (opção da Loja de temas,
 *  padrão atual preservado): rodapé com gradiente de
 *  transparência real, abas lado a lado rolando, a
 *  selecionada sobe crescendo (sem borda/circulo atras)
 *  e o recorte ondulado desliza
 *  atrás dela (animação do vídeo de referência), separado
 *  do conteúdo pelas ondulações da tela inicial. Acima do
 *  rodapé fica o conteúdo da aba, com o nome dela no canto
 *  superior esquerdo na fonte do app. No hero, tocar ou
 *  deslizar ate uma aba mostra a previa dela no espaco da
 *  capa e tocar de novo entra expandindo a previa. Trocar
 *  esmaece o conteúdo; voltar a uma aba revela a tela viva
 *  exatamente onde parou. Sem caixas nem bordas: a
 *  selecao se le pelo icone maior, negrito e destaque. */
final class WaveMenuBar {
    private WaveMenuBar() { }

    private static final int LIFT_DP = 18;

    private static int selectedReqDp() {
        return Design.navIconDp(true,
                Appearance.navIconPercent);
    }

    private static int bubbleDp() {
        return MenuChromePolicy.waveBubbleDp(selectedReqDp());
    }

    private static int barHeightDp() {
        return MenuChromePolicy.waveBarHeightDp(
                selectedReqDp());
    }

    private static FrameLayout bar;
    private static Button returnBtn;
    private static boolean footerHidden;
    private static boolean footerAnimating;
    private static int scrollAccumPx;
    private static int lastContentTab = -999;
    private static TextView title;
    private static HorizontalScrollView scroll;
    private static LinearLayout row;
    private static Backdrop backdrop;
    private static final java.util.Map<Integer, Button> buttons =
            new java.util.HashMap<>();
    private static final java.util.Map<Integer, TextView> labels =
            new java.util.HashMap<>();
    private static String signature = "";
    private static int shownTab = -1;
    private static float notchX = -1f;
    private static ValueAnimator animator;
    private static int iconTab = -999;
    private static final java.util.Set<Integer> tintedTabs =
            new java.util.HashSet<>();
    private static boolean userSliding;
    private static int slideToken;
    private static int prevTab = -999;
    private static boolean selectionCentered;
    private static int lastLabelTab = -999;
    // retratos reais das abas visitadas: a previa no espaco
    // da capa mostra o conteudo de verdade da aba, nao um
    // resumo; capturados fora do caminho da animacao
    private static final java.util.Map<Integer,
            android.graphics.Bitmap> snapshots =
            new java.util.HashMap<>();
    private static int captureToken;
    private static int captureScheduledTab = -999;
    private static long lastCaptureScheduleMs;
    // retrato ASSENTADO: fotografado depois que as
    // miniaturas carregaram. Retrato provisório (tirado
    // na hora da montagem, capas ainda vazias) pode ser
    // mostrado, mas NUNCA encerra a captura: era ele que
    // envenenava o cache e as prévias sumiam de novo
    // (Pastas/Imagens/Livros só com textos e capas roxas
    // vazias), porque com retrato em cache ninguém
    // fotografava de novo.
    private static final java.util.Set<Integer>
            settledSnapshots = new java.util.HashSet<>();

    static boolean snapshotSettled(int tab) {
        return settledSnapshots.contains(tab)
                && snapshots.containsKey(tab);
    }

    static android.graphics.Bitmap snapshotFor(int tab) {
        return snapshots.get(tab);
    }

    /** Guarda o retrato real da aba: transitar de volta a
     *  ela mostra a previa na hora, sem remontar/fotografar
     *  a tela no caminho da animacao (era o travamento e o
     *  atraso a cada deslizada). */
    static void cacheSnapshot(int tab,
            android.graphics.Bitmap bmp) {
        cacheSnapshot(tab, bmp, false);
    }

    static void cacheSnapshot(int tab,
            android.graphics.Bitmap bmp, boolean settled) {
        if (bmp == null || bmp.isRecycled()) return;
        // assentado nunca e rebaixado por provisorio:
        // rebaixar fazia a previa recarregar/recapturar
        // muito depois da selecao, fora de sincronismo
        if (!settled && snapshotSettled(tab)) return;
        // sem recycle do retrato anterior: ele pode estar
        // na tela como prévia neste instante, e reciclar
        // apaga a prévia (bitmap reciclado desenha nada)
        snapshots.put(tab, bmp);
        if (settled) {
            settledSnapshots.add(tab);
        } else {
            settledSnapshots.remove(tab);
        }
    }

    private static void scheduleCapture(MainActivity host) {
        if (host.splashShowing || host.contentFrame == null
                || host.contentFrame.getWidth() <= 0) return;
        final int tab = host.tab;
        // nao reagendar/invalidar a cada sync: era por isso
        // que o retrato nunca assentava e a previa caia no
        // resumo vazio
        // revisitar a aba renova o retrato assentado
        // (conteudo novo nao fica preso no cache), mas
        // sync repetido em rajada nao reagenda sem parar
        long nowMs = android.os.SystemClock.uptimeMillis();
        if (captureScheduledTab == tab
                && nowMs - lastCaptureScheduleMs < 2000L) {
            return;
        }
        lastCaptureScheduleMs = nowMs;
        captureScheduledTab = tab;
        final int token = ++captureToken;
        // duas fotos: a primeira provisória e a segunda
        // assentada, depois que as miniaturas da aba
        // visitada carregaram; só a assentada encerra
        long[] delays = {160L, 1100L};
        for (int i = 0; i < delays.length; i++) {
            final boolean settled = i == delays.length - 1;
            host.contentFrame.postDelayed(() -> {
                if (token != captureToken || host.splashShowing
                        || host.tab != tab
                        || host.contentFrame.getWidth() <= 0) return;
                try {
                    int w = 540;
                    int h = Math.max(1, Math.round(w
                            * (float) host.contentFrame.getHeight()
                            / host.contentFrame.getWidth()));
                    android.graphics.Bitmap bmp =
                            android.graphics.Bitmap.createBitmap(
                                    w, h, android.graphics.Bitmap
                                            .Config.ARGB_8888);
                    Canvas c = new Canvas(bmp);
                    c.scale((float) w
                            / host.contentFrame.getWidth(),
                            (float) h
                            / host.contentFrame.getHeight());
                    host.contentFrame.draw(c);
                    cacheSnapshot(tab, bmp, settled);
                } catch (Exception ignored) { }
            }, delays[i]);
        }
    }

    /** Fundo do rodapé: gradiente de transparência real
     *  (some no topo, corpo no fim) e recorte ondulado
     *  que acompanha a bolha, sem linhas acima dos
     *  ícones. */
    private static final class Backdrop extends View {
        private final MainActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        float notchCenterPx = -1f;
        int bubbleDp = 58;
        private LinearGradient cachedShader;
        private int cachedH = -1;
        private int cachedBody;

        Backdrop(MainActivity host) {
            super(host);
            this.host = host;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float density = getResources().getDisplayMetrics().density;
            float top = 34f * density;
            float cx = notchCenterPx < 0 ? w / 2f : notchCenterPx;
            // recorte acompanha a bolha, sem comer o icone
            float notchR = (bubbleDp / 2f + 10f) * density;
            float notchDepth = 26f * density;
            // corpo do rodapé com recorte côncavo na bolha
            path.reset();
            path.moveTo(0, top);
            path.lineTo(cx - notchR, top);
            path.cubicTo(cx - notchR * 0.55f, top,
                    cx - notchR * 0.72f, top + notchDepth,
                    cx, top + notchDepth);
            path.cubicTo(cx + notchR * 0.72f, top + notchDepth,
                    cx + notchR * 0.55f, top,
                    cx + notchR, top);
            path.lineTo(w, top);
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            // corpo pega as cores da imagem: fundo/inferior,
            // superficie e acento ja sao a mescla analoga de
            // 4 cores do papel de parede; sem branco+acento
            // (lilas claro fora do app sobre fundo escuro)
            int body = footerBodyColor();
            paint.setStyle(Paint.Style.FILL);
            // gradiente com transparencia real: alfa ZERO na
            // borda de cima do corpo (top) e fechando so no
            // fim da faixa de esmaecido, com o conteudo
            // aparecendo atras; antes o shader comecava no
            // topo da view e o corpo nascia ja com ~metade
            // da opacidade na borda = corte duro de barra
            float fadeEnd = Math.min(h, top + 46f * density);
            if (cachedShader == null || cachedH != h
                    || cachedBody != body) {
                cachedH = h;
                cachedBody = body;
                cachedShader = new LinearGradient(0, top, 0,
                    fadeEnd,
                    new int[]{
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(0f)),
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(0.5f)),
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(1f))},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP);
            }
            paint.setShader(cachedShader);
            canvas.drawPath(path, paint);
            paint.setShader(null);
            // sem linhas/ondulações acima dos ícones do
            // rodapé (pedido dele): só o gradiente real e
            // o recorte da bolha; as ondulações ficam na
            // tela inicial, atrás da capa/prévia
            paint.setStyle(Paint.Style.FILL);
        }
    }

    static int footerBodyColor() {
        return AnalogousGrading.footerBody(Ui.BG, Ui.SURFACE,
                Ui.ACCENT);
    }

    private static boolean visible(MainActivity host) {
        boolean heavy = host.socialWebOpen
                || host.readerController.readerOpen
                || host.viewerController.open;
        boolean fullscreen = host.appFullscreen
                || host.boardFullscreen;
        boolean mode = host.selectionMode
                || host.reorderImagesMode
                || host.reorderFoldersMode;
        return MenuChromePolicy.waveBarVisible(
                Appearance.menuStyle, host.splashShowing,
                heavy, fullscreen, mode);
    }

    /** Sincroniza rodapé + nome da aba com a tela atual.
     *  Chamado no fim de todo render e na entrada/saída da
     *  tela inicial; no estilo atual some por completo e o
     *  conteúdo volta a tela total, sem respiro reservado. */
    static void sync(MainActivity host) {
        if (host.root == null || host.contentFrame == null) return;
        Appearance.load(host);
        boolean show = visible(host);
        if (!show) {
            footerHidden = false;
            footerAnimating = false;
            scrollAccumPx = 0;
            lastContentTab = -999;
            if (bar != null) {
                bar.animate().cancel();
                bar.setTranslationY(0f);
                bar.setAlpha(1f);
                bar.setVisibility(View.GONE);
            }
            if (returnBtn != null) {
                returnBtn.setVisibility(View.GONE);
            }
            if (title != null) title.setVisibility(View.GONE);
            if (host.contentFrame.getPaddingBottom() != 0) {
                host.contentFrame.setPadding(0, 0, 0, 0);
            }
            shownTab = -1;
            return;
        }
        ensureBuilt(host);
        // hero e troca de aba: rodape sempre de volta
        // (ocultar so vale dentro da aba em uso)
        if (host.splashShowing) {
            // hero sempre com rodape: cancela ocultar em
            // andamento (voltar de site/link nao pode deixar
            // alpha 0/deslocado preso) e restaura na hora
            footerHidden = false;
            footerAnimating = false;
            bar.animate().cancel();
            bar.setTranslationY(0f);
            bar.setAlpha(1f);
            scrollAccumPx = 0;
            lastContentTab = -999;
        } else if (lastContentTab != host.tab) {
            footerHidden = false;
            footerAnimating = false;
            bar.animate().cancel();
            bar.setTranslationY(0f);
            bar.setAlpha(1f);
            scrollAccumPx = 0;
            lastContentTab = host.tab;
        }
        if (!footerAnimating) {
            bar.setTranslationY(footerHidden
                    ? host.dp(barHeightDp()) : 0f);
            bar.setAlpha(footerHidden ? 0f : 1f);
        }
        String sig = MainMenuViews.menuOrder(host).toString()
                + "|" + Appearance.navIconPercent
                + "|" + Ui.BG + "|" + Ui.SURFACE + "|" + Ui.ACCENT
                + "|" + Appearance.font
                + "|" + Appearance.installedIconPackId;
        if (!sig.equals(signature)) {
            signature = sig;
            // tema/fonte/icones mudaram: retrato velho nao
            // pode voltar como previa da aba
            snapshots.clear();
            settledSnapshots.clear();
            captureScheduledTab = -999;
            rebuild(host);
            shownTab = -1;
        }
        bar.setVisibility(footerHidden && !footerAnimating
                ? View.INVISIBLE : View.VISIBLE);
        // botao de retorno no canto inferior esquerdo:
        // so aparece com o rodape oculto, sem duplicar
        // funcao (some assim que o rodape volta)
        returnBtn.setVisibility(footerHidden
                && !host.splashShowing
                ? View.VISIBLE : View.GONE);
        returnBtn.setTextColor(Ui.ACCENT);
        returnBtn.setElevation(host.dp(13));
        // tela inicial tem elevacao 32: sem passar dela o
        // rodape nascia atras do hero e sumia na abertura;
        // dentro da aba fica abaixo do popup de submenus
        bar.setElevation(host.dp(host.splashShowing
                ? MenuNavigation.SPLASH_ELEVATION_DP + 4 : 12));
        title.setElevation(host.dp(12));
        // Perfil/pasta aberta ja trazem o nome no cabecalho
        // e o hero ja e a tela inicial: nao duplicar o
        // titulo (auditoria de redundancia)
        title.setVisibility(host.splashShowing
                || host.tab == MainActivity.TAB_PROFILE
                || host.currentTopic != null
                ? View.GONE : View.VISIBLE);
        title.setText(TabLabels.tabName(host.tab));
        title.setTextColor(UiChrome.adaptiveInk(host, false));
        title.setTypeface(Appearance.typeface(true));
        // oculto, o respiro sai junto: as funcoes que
        // ficavam atras do rodape aparecem por inteiro
        // respiro menor que a barra: o conteudo passa
        // atras da faixa transparente do gradiente (e so
        // some sob o corpo fechado), sem funcao escondida
        int pad = host.splashShowing || footerHidden ? 0
                : Math.max(0, host.dp(barHeightDp())
                        - host.dp(52));
        FrameLayout.LayoutParams barLp =
                (FrameLayout.LayoutParams) bar.getLayoutParams();
        int barH = host.dp(barHeightDp());
        if (barLp.height != barH) {
            barLp.height = barH;
            bar.setLayoutParams(barLp);
        }
        if (backdrop != null) backdrop.bubbleDp = bubbleDp();
        if (host.contentFrame.getPaddingBottom() != pad) {
            host.contentFrame.setPadding(0, 0, 0, pad);
        }
        bar.bringToFront();
        returnBtn.bringToFront();
        title.bringToFront();
        // mini player/mascote continuam acima do rodape
        if (host.miniPlayerView != null
                && host.miniPlayerView.getVisibility()
                        == View.VISIBLE) {
            host.miniPlayerView.bringToFront();
        }
        if (host.mascotView != null
                && host.mascotView.getVisibility()
                        == View.VISIBLE) {
            host.mascotView.bringToFront();
        }
        // popup de submenus fica por cima do rodapé
        if (host.mainMenuOverlay != null) {
            host.mainMenuOverlay.bringToFront();
        }
        if (host.splashView != null
                && host.splashView.getParent() == host.root) {
            host.splashView.bringToFront();
            // rodape substitui os 3 botoes do hero: fica
            // por cima dele, previa da aba na capa
            bar.bringToFront();
        }
        scheduleCapture(host);
        int sel = MenuChromePolicy.waveSelected(
                host.splashShowing, host.tab,
                host.wavePreviewTab);
        select(host, sel, shownTab != -1 && shownTab != sel);
        shownTab = sel;
    }

    /** Rolagem vertical do conteudo (ElasticScroll):
     *  para baixo oculta o rodape que escondia funcoes,
     *  para cima ele retorna pelo movimento. */
    static void onContentScroll(MainActivity host, int dy) {
        if (host == null || bar == null || dy == 0
                || host.splashShowing || !visible(host)) {
            return;
        }
        if ((scrollAccumPx > 0) != (dy > 0)) {
            scrollAccumPx = dy;
        } else {
            scrollAccumPx += dy;
        }
        int action = MenuChromePolicy
                .waveFooterScrollAction(footerHidden,
                        scrollAccumPx, host.dp(28));
        if (action == MenuChromePolicy.WAVE_FOOTER_HIDE) {
            scrollAccumPx = 0;
            hideFooter(host);
        } else if (action
                == MenuChromePolicy.WAVE_FOOTER_SHOW) {
            scrollAccumPx = 0;
            showFooter(host);
        }
    }

    private static void hideFooter(MainActivity host) {
        if (footerHidden || bar == null) return;
        footerHidden = true;
        if (host.contentFrame.getPaddingBottom() != 0) {
            host.contentFrame.setPadding(0, 0, 0, 0);
        }
        returnBtn.setVisibility(View.VISIBLE);
        returnBtn.bringToFront();
        if (host.mainMenuOverlay != null) {
            host.mainMenuOverlay.bringToFront();
        }
        bar.animate().cancel();
        if (!TransitionAnim.enabled(host)) {
            bar.setTranslationY(host.dp(barHeightDp()));
            bar.setAlpha(0f);
            bar.setVisibility(View.INVISIBLE);
            return;
        }
        footerAnimating = true;
        bar.setVisibility(View.VISIBLE);
        bar.animate()
                .translationY(host.dp(barHeightDp()))
                .alpha(0f)
                .setDuration(Motion.duration(380L))
                .setInterpolator(MotionCurves.OUT)
                .withEndAction(() -> {
                    footerAnimating = false;
                    if (footerHidden) {
                        bar.setVisibility(View.INVISIBLE);
                    }
                })
                .start();
    }

    private static void showFooter(MainActivity host) {
        if (!footerHidden || bar == null) return;
        footerHidden = false;
        scrollAccumPx = 0;
        returnBtn.setVisibility(View.GONE);
        if (!host.splashShowing) {
            int pad = Math.max(0, host.dp(barHeightDp())
                    - host.dp(52));
            if (host.contentFrame.getPaddingBottom() != pad) {
                host.contentFrame.setPadding(0, 0, 0, pad);
            }
        }
        bar.animate().cancel();
        bar.setVisibility(View.VISIBLE);
        if (!TransitionAnim.enabled(host)) {
            bar.setTranslationY(0f);
            bar.setAlpha(1f);
            return;
        }
        footerAnimating = true;
        bar.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(Motion.duration(380L))
                .setInterpolator(MotionCurves.OUT)
                .withEndAction(() -> footerAnimating = false)
                .start();
    }

    private static void ensureBuilt(MainActivity host) {
        if (bar != null && bar.getParent() == host.root) return;
        bar = new FrameLayout(host);
        bar.setTag("vc-wave-menu");
        backdrop = new Backdrop(host);
        bar.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        scroll = new HorizontalScrollView(host) {
            @Override protected void onScrollChanged(
                    int l, int t, int oldl, int oldt) {
                super.onScrollChanged(l, t, oldl, oldt);
                if (userSliding && host.splashShowing) {
                    // previa acompanha o dedo: aba mais perto
                    // do centro vira a previa na hora, sem
                    // esperar assentar
                    int center = l + getWidth() / 2;
                    int best = -999;
                    int bestDist = Integer.MAX_VALUE;
                    for (java.util.Map.Entry<Integer, Button> e
                            : buttons.entrySet()) {
                        View cell = (View) e.getValue()
                                .getParent();
                        if (cell == null) continue;
                        int c = cell.getLeft()
                                + cell.getWidth() / 2;
                        int d = Math.abs(c - center);
                        if (d < bestDist) {
                            bestDist = d;
                            best = e.getKey();
                        }
                    }
                    if (best != -999
                            && best != host.wavePreviewTab
                            && host.wavePreviewAction != null) {
                        host.wavePreviewAction.accept(best);
                    }
                }
            }
        };
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // deslizar a fileira no hero: ao assentar, a aba que
        // ficou no centro ganha a previa no espaco da capa
        scroll.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_MOVE) {
                userSliding = true;
            } else if (a == android.view.MotionEvent.ACTION_UP
                    || a == android.view.MotionEvent
                            .ACTION_CANCEL) {
                if (userSliding) scheduleSlidePreview(host);
                userSliding = false;
            }
            return false;
        });
        row = new LinearLayout(host);
        row.setOrientation(0);
        row.setGravity(Gravity.BOTTOM);
        row.setPadding(host.dp(10), 0, host.dp(10), host.dp(8));
        scroll.addView(row, new FrameLayout.LayoutParams(-2, -1));
        FrameLayout.LayoutParams scrollLp =
                new FrameLayout.LayoutParams(-1, -1);
        scrollLp.topMargin = host.dp(22);
        bar.addView(scroll, scrollLp);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                -1, host.dp(barHeightDp()), Gravity.BOTTOM);
        host.root.addView(bar, barLp);
        // retorno do rodape oculto: canto inferior
        // esquerdo, so icone solto (sem caixa/borda)
        returnBtn = host.bigButton("\u2303", false);
        returnBtn.setTag("vc-wave-return");
        returnBtn.setBackground(UiChrome.iconOnlyBg());
        returnBtn.setContentDescription("Mostrar rodap\u00E9");
        returnBtn.setVisibility(View.GONE);
        returnBtn.setOnClickListener(v -> showFooter(host));
        FrameLayout.LayoutParams returnLp =
                new FrameLayout.LayoutParams(
                        host.dp(52), host.dp(52),
                        Gravity.BOTTOM | Gravity.START);
        returnLp.setMargins(host.dp(14), 0, 0, host.dp(14));
        host.root.addView(returnBtn, returnLp);
        title = host.text("", 19.0f, Ui.TEXT, true);
        title.setTag("vc-wave-title");
        FrameLayout.LayoutParams titleLp =
                new FrameLayout.LayoutParams(-2, -2,
                        Gravity.TOP | Gravity.START);
        titleLp.setMargins(host.dp(20), host.dp(16), 0, 0);
        host.root.addView(title, titleLp);
        signature = "";
    }

    /** Icone do rodape com as CORES PROPRIAS do desenho
     *  (padrao embutido ou pacote instalado), sem tingir
     *  pela cor de destaque/paleta gerada do papel de
     *  parede — era o que virava tudo silhueta roxa quando
     *  a imagem de fundo gerava as cores. Selecionada se
     *  le por icone maior crescendo, rotulo em negrito e
     *  cor de destaque no rotulo, sem borda nem circulo. */
    private static void applyWaveIcon(MainActivity host,
            Button btn, String glyph, int iconDp,
            boolean selected) {
        int sizePx = Math.max(1, host.dp(iconDp));
        // fundo claro da barra: desenho proprio legivel,
        // igual selecionada ou nao (quem muda e o tamanho)
        android.graphics.drawable.Drawable icon =
                AppIcons.forLabel(glyph, sizePx, 0xFFFFFFFF);
        if (icon == null) {
            btn.setText(AppIcons.clean(glyph));
            return;
        }
        android.graphics.Bitmap bmp = android.graphics.Bitmap
                .createBitmap(sizePx, sizePx,
                        android.graphics.Bitmap.Config
                                .ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        icon.setBounds(0, 0, sizePx, sizePx);
        icon.draw(canvas);
        android.graphics.drawable.BitmapDrawable drawable =
                new android.graphics.drawable.BitmapDrawable(
                        host.getResources(), bmp);
        drawable.setBounds(0, 0, sizePx, sizePx);
        android.text.SpannableString ss =
                new android.text.SpannableString("\uFFFC");
        ss.setSpan(new IconSpan(drawable, 0), 0, 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        btn.setText(ss);
    }

    private static void rebuild(MainActivity host) {
        row.removeAllViews();
        buttons.clear();
        labels.clear();
        iconTab = -999;
        tintedTabs.clear();
        prevTab = -999;
        selectionCentered = false;
        notchX = -1f;
        java.util.List<Integer> order =
                new java.util.ArrayList<>();
        // casinha no inicio do rodape, para selecionar a
        // tela inicial (pedido dele no video de 25/12)
        order.add(MenuChromePolicy.WAVE_HOME);
        order.addAll(MainMenuViews.menuOrder(host));
        for (int tab : order) {
            final int t = tab;
            String glyph = t == MenuChromePolicy.WAVE_HOME
                    ? "\uD83C\uDFE0" : TabLabels.TAB_LABELS[t];
            String name = t == MenuChromePolicy.WAVE_HOME
                    ? "In\u00EDcio" : TabLabels.tabName(t);
            LinearLayout cell = new LinearLayout(host);
            cell.setOrientation(1);
            cell.setGravity(Gravity.CENTER_HORIZONTAL
                    | Gravity.BOTTOM);
            Button btn = host.bigButton(glyph, false);
            btn.setBackground(UiChrome.iconOnlyBg());
            btn.setElevation(0f);
            btn.setContentDescription(name);
            // so o icone no botao (nome embaixo, fora dele)
            // e contido na bolha/celula em qualquer tamanho
            applyWaveIcon(host, btn, glyph,
                    MenuChromePolicy.waveIconDp(false,
                            Design.navIconDp(false,
                                    Appearance.navIconPercent),
                            selectedReqDp()),
                    false);
            btn.setOnClickListener(v -> {
                if (t == MenuChromePolicy.WAVE_HOME) {
                    if (host.splashShowing) {
                        if (host.wavePreviewAction != null) {
                            host.wavePreviewAction.accept(
                                    MenuChromePolicy.WAVE_HOME);
                        }
                    } else {
                        host.showStartHubBase();
                    }
                    return;
                }
                if (host.splashShowing) {
                    // hero: 1o toque previa na capa, 2o toque
                    // no mesmo icone entra expandindo a previa
                    int action = MenuChromePolicy.waveTapAction(
                            true, host.wavePreviewTab, t);
                    if (action == MenuChromePolicy
                                    .WAVE_TAP_ENTER
                            && host.waveEnterTab != null) {
                        host.waveEnterTab.accept(t);
                    } else if (host.wavePreviewAction != null) {
                        host.wavePreviewAction.accept(t);
                    }
                    return;
                }
                if (host.tab == t && host.currentTopic == null
                        && !host.trashOpen) return;
                // troca na hora: aba nova ja entra, so o
                // esmaecer de chegada (antes esperava o
                // fade-out inteiro — atraso no rodape)
                host.suppressNextTransition = true;
                MainMenuViews.goTabFromBar(host, t);
                if (TransitionAnim.enabled(host)) {
                    host.contentFrame.animate().cancel();
                    host.contentFrame.setAlpha(0.65f);
                    host.contentFrame.animate().alpha(1f)
                            .setDuration(Motion.duration(380L))
                            .setInterpolator(MotionCurves.OUT)
                            .start();
                }
            });
            LinearLayout.LayoutParams btnLp =
                    new LinearLayout.LayoutParams(
                            host.dp(bubbleDp()),
                            host.dp(bubbleDp()));
            cell.addView(btn, btnLp);
            TextView label = host.text(name, 10.5f,
                    ColorUtil.dimText(footerBodyColor()), false);
            labels.put(t, label);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils
                    .TruncateAt.END);
            int cellDp = MenuChromePolicy.waveCellDp(
                    selectedReqDp());
            cell.addView(label, new LinearLayout.LayoutParams(
                    host.dp(cellDp), -2));
            row.addView(cell, new LinearLayout.LayoutParams(
                    host.dp(cellDp), -1));
            buttons.put(t, btn);
        }
    }

    /** Bolha/recorte deslizam até a aba e ela sobe; as
     *  outras descem. Sem animação na primeira montagem. */
    /** Deslize assentou no hero: previa da aba centrada. */
    private static void scheduleSlidePreview(
            MainActivity host) {
        final int token = ++slideToken;
        final int[] lastX = {scroll == null ? 0
                : scroll.getScrollX()};
        Runnable[] check = new Runnable[1];
        check[0] = () -> {
            if (token != slideToken || scroll == null
                    || row == null || !host.splashShowing
                    || host.wavePreviewAction == null) return;
            int x = scroll.getScrollX();
            if (x != lastX[0]) {
                lastX[0] = x;
                scroll.postDelayed(check[0], 70L);
                return;
            }
            int center = x + scroll.getWidth() / 2;
            int best = -1;
            int bestDist = Integer.MAX_VALUE;
            for (java.util.Map.Entry<Integer, Button> e
                    : buttons.entrySet()) {
                View cell = (View) e.getValue().getParent();
                if (cell == null) continue;
                int c = cell.getLeft() + cell.getWidth() / 2;
                int d = Math.abs(c - center);
                if (d < bestDist) {
                    bestDist = d;
                    best = e.getKey();
                }
            }
            if (best >= 0 && best != host.wavePreviewTab) {
                host.wavePreviewAction.accept(best);
            }
        };
        if (scroll != null) scroll.postDelayed(check[0], 90L);
    }

    private static void select(MainActivity host, int tab,
            boolean animate) {
        if (bar == null) return;
        Button target = buttons.get(tab);
        if (target == null) return;
        Runnable run = () -> {
            if (bar == null || target.getParent() == null) return;
            View cell = (View) target.getParent();
            float cellCenter = cell.getLeft()
                    + cell.getWidth() / 2f;
            int viewW = scroll.getWidth();
            int want = Math.round(cellCenter - viewW / 2f);
            int maxScroll = Math.max(0, row.getWidth() - viewW);
            want = Math.max(0, Math.min(maxScroll, want));
            // UM relogio so: rolagem da fileira, recorte,
            // bolha e subida/descida dos icones andam juntos
            // no mesmo quadro e na mesma curva suave (antes
            // smoothScrollTo tinha relogio proprio, o post
            // atrasava e a bolha trocava de corte seco no
            // meio — era a falta de fluidez do video dele)
            final int fromScroll = scroll.getScrollX();
            final float fromNotch = notchX;
            final int toScroll = want;
            final int fromTab = prevTab;
            if (animator != null) animator.cancel();
            if (MenuChromePolicy.waveKeepFooterScroll(
                    fromTab, tab, selectionCentered)) {
                // regresso de onde parou: mesma selecao nao
                // recentraliza nem rola a fileira; so o
                // recorte acompanha a posicao atual
                applySelection(host, tab,
                        cellCenter - scroll.getScrollX()
                                + scroll.getLeft(),
                        1f, fromTab);
                prevTab = tab;
                return;
            }
            if (userSliding) {
                // dedo deslizando: bolha/recorte acompanham
                // na hora, sem animacao brigando com a
                // rolagem (era o atraso atras do dedo)
                applySelection(host, tab,
                        cellCenter - scroll.getScrollX()
                                + scroll.getLeft(),
                        1f, fromTab);
                prevTab = tab;
                selectionCentered = true;
                return;
            }
            if (!animate || !TransitionAnim.enabled(host)) {
                scroll.scrollTo(toScroll, 0);
                applySelection(host, tab,
                        cellCenter - toScroll + scroll.getLeft(),
                        1f, fromTab);
                prevTab = tab;
                selectionCentered = true;
                return;
            }
            animator = ValueAnimator.ofFloat(0f, 1f);
            // mesmo relogio da previa/ondas/desfoque, easing
            // unico: antes OUT + smoothstep por cima (duplo)
            // e o recorte em t*1.6 dessincronizavam do resto
            animator.setDuration(
                    Motion.duration(Motion.WAVE_SWITCH_MS));
            animator.setInterpolator(MotionCurves.OUT);
            animator.addUpdateListener(a -> {
                float t = (Float) a.getAnimatedValue();
                float smooth = t;
                int sx = Math.round(fromScroll
                        + (toScroll - fromScroll) * smooth);
                scroll.scrollTo(sx, 0);
                // recorte/bolha colados no centro real da
                // celula durante toda a deslizada (1:1)
                float center = cellCenter - sx
                        + scroll.getLeft();
                // durante a viagem o recorte interpola entre
                // a posicao anterior e a celula, sem salto
                // do ponto de partida ao centro no mesmo t
                // do resto (interpolar sobre o quadro
                // anterior atrasava e saltava no fim)
                float from = fromNotch < 0 ? center : fromNotch;
                float shown = from + (center - from) * t;
                applySelection(host, tab, shown, t, fromTab);
                if (t >= 1f) {
                    prevTab = tab;
                    selectionCentered = true;
                }
            });
            animator.start();
        };
        if (scroll.getWidth() > 0 && row.getWidth() > 0) {
            run.run();
        } else {
            bar.post(run);
        }
    }

    private static void applySelection(MainActivity host,
            int tab, float center, float lift, int fromTab) {
        notchX = center;
        if (backdrop != null) {
            backdrop.notchCenterPx = center;
            backdrop.invalidate();
        }
        for (java.util.Map.Entry<Integer, Button> e
                : buttons.entrySet()) {
            boolean sel = e.getKey() == tab;
            boolean was = e.getKey() == fromTab && !sel;
            Button btn = e.getValue();
            // so a que entra sobe e a que sai desce, no
            // mesmo relogio; as outras ficam assentadas
            // quem estava crescida e nao e mais a selecao
            // encolhe junto, mesmo se a troca anterior foi
            // interrompida no meio
            boolean shrinking = was
                    || (!sel && tintedTabs.contains(
                            e.getKey()));
            float up = sel ? lift
                    : shrinking ? 1f - lift : 0f;
            btn.setTranslationY(-host.dp(LIFT_DP) * up);
            // crescimento sincronizado no mesmo relogio da
            // subida/recorte: escala da view (GPU), sem
            // borda/circulo atras e sem trocar o bitmap
            // por um maior de corte seco (era a troca sem
            // animacao que ele apontou)
            int normalDp = MenuChromePolicy.waveIconDp(
                    false, Design.navIconDp(false,
                            Appearance.navIconPercent),
                    selectedReqDp());
            int selDp = MenuChromePolicy.waveIconDp(true,
                    selectedReqDp(), selectedReqDp());
            float grow = MenuChromePolicy
                    .waveIconGrowScale(normalDp, selDp, up);
            btn.setScaleX(grow);
            btn.setScaleY(grow);
            if (sel && iconTab != tab) {
                iconTab = tab;
                tintedTabs.add(tab);
                btn.setBackground(UiChrome.iconOnlyBg());
                applyWaveIcon(host, btn,
                        tab == MenuChromePolicy.WAVE_HOME
                                ? "\uD83C\uDFE0"
                                : TabLabels.TAB_LABELS[tab],
                        normalDp, true);
            }
            if (!sel && e.getKey() == iconTab && lift >= 1f) {
                iconTab = tab;
            }
            if (shrinking && lift >= 1f) {
                tintedTabs.remove(e.getKey());
                btn.setScaleX(1f);
                btn.setScaleY(1f);
                btn.setTranslationY(0f);
                btn.setBackground(UiChrome.iconOnlyBg());
                applyWaveIcon(host, btn,
                        e.getKey() == MenuChromePolicy.WAVE_HOME
                                ? "\uD83C\uDFE0"
                                : TabLabels.TAB_LABELS[e.getKey()],
                        normalDp, false);
            }
            if (lastLabelTab == tab && lift < 1f) continue;
            btn.setContentDescription(
                    (e.getKey() == MenuChromePolicy.WAVE_HOME
                            ? "In\u00EDcio"
                            : TabLabels.tabName(e.getKey()))
                    + (sel ? ", selecionada" : ""));
            TextView label = labels.get(e.getKey());
            if (label != null) {
                label.setTextColor(sel
                        ? UiChrome.readableOn(footerBodyColor(),
                                Ui.ACCENT)
                        : ColorUtil.dimText(footerBodyColor()));
                label.setTypeface(Appearance.typeface(sel));
            }
        }
        lastLabelTab = tab;
    }

}
