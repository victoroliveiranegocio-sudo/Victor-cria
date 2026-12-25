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
 *  selecionada sobe em bolha e o recorte ondulado desliza
 *  atrás dela (animação do vídeo de referência), separado
 *  do conteúdo pelas ondulações da tela inicial. Acima do
 *  rodapé fica o conteúdo da aba, com o nome dela no canto
 *  superior esquerdo na fonte do app. No hero, tocar ou
 *  deslizar ate uma aba mostra a previa dela no espaco da
 *  capa e tocar de novo entra expandindo a previa. Trocar
 *  esmaece o conteúdo; voltar a uma aba revela a tela viva
 *  exatamente onde parou. Sem caixas nem bordas: a bolha é
 *  o próprio estilo escolhido. */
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
    private static int bubbleTab = -1;
    private static boolean userSliding;
    private static int slideToken;

    /** Fundo do rodapé: gradiente de transparência real
     *  (some no topo, corpo no fim), recorte ondulado que
     *  acompanha a bolha e as duas ondulações da tela
     *  inicial separando o conteúdo do gradiente. */
    private static final class Backdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        float notchCenterPx = -1f;
        int bubbleDp = 58;

        Backdrop(MainActivity host) { super(host); }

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
            // barra branca/clara como no video, tingida
            // de leve pela cor do tema vigente
            int body = ColorUtil.blend(0xFFFFFFFF,
                    Ui.ACCENT, 0.08f);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(0f)),
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(0.45f)),
                            ColorUtil.withAlpha(body,
                                    MenuChromePolicy
                                            .footerGradientAlpha(1f))},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawPath(path, paint);
            paint.setShader(null);
            // ondulações da tela inicial, nas cores
            // complementares, separando conteúdo e rodapé
            int[] waveColors = {Ui.ACCENT_COMP,
                    Ui.ACCENT_PARTNER_COMP};
            for (int i = 0; i < 2; i++) {
                float baseY = (16f + i * 11f) * density;
                float amp = (7f - i * 2f) * density;
                path.reset();
                path.moveTo(-w * 0.04f, baseY);
                path.cubicTo(w * 0.22f, baseY - amp,
                        w * 0.48f, baseY + amp,
                        w * 0.74f, baseY - amp * 0.6f);
                path.cubicTo(w * 0.90f, baseY - amp,
                        w * 1.0f, baseY + amp * 0.4f,
                        w * 1.04f, baseY);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth((5.5f - i * 1.5f) * density);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(ColorUtil.withAlpha(waveColors[i],
                        StartScreenPolicy.WAVE_ALPHAS[i]));
                canvas.drawPath(path, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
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
            if (bar != null) bar.setVisibility(View.GONE);
            if (title != null) title.setVisibility(View.GONE);
            if (host.contentFrame.getPaddingBottom() != 0) {
                host.contentFrame.setPadding(0, 0, 0, 0);
            }
            shownTab = -1;
            return;
        }
        ensureBuilt(host);
        String sig = MainMenuViews.menuOrder(host).toString()
                + "|" + Appearance.navIconPercent
                + "|" + Ui.BG + "|" + Ui.SURFACE + "|" + Ui.ACCENT
                + "|" + Appearance.font
                + "|" + Appearance.installedIconPackId;
        if (!sig.equals(signature)) {
            signature = sig;
            rebuild(host);
            shownTab = -1;
        }
        bar.setVisibility(View.VISIBLE);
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
        int pad = host.splashShowing ? 0
                : host.dp(barHeightDp());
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
        int sel = MenuChromePolicy.waveSelected(
                host.splashShowing, host.tab,
                host.wavePreviewTab);
        select(host, sel, shownTab != -1 && shownTab != sel);
        shownTab = sel;
    }

    private static void ensureBuilt(MainActivity host) {
        if (bar != null && bar.getParent() == host.root) return;
        bar = new FrameLayout(host);
        bar.setTag("vc-wave-menu");
        backdrop = new Backdrop(host);
        bar.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        scroll = new HorizontalScrollView(host);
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
        title = host.text("", 19.0f, Ui.TEXT, true);
        title.setTag("vc-wave-title");
        FrameLayout.LayoutParams titleLp =
                new FrameLayout.LayoutParams(-2, -2,
                        Gravity.TOP | Gravity.START);
        titleLp.setMargins(host.dp(20), host.dp(16), 0, 0);
        host.root.addView(title, titleLp);
        signature = "";
    }

    /** Icone do rodape como no video: selecionada branca
     *  dentro da bolha colorida; as outras em linha/tinta
     *  escura sobre a barra clara (monocromatico que
     *  preserva o desenho, pacote instalado incluso). */
    private static void applyWaveIcon(MainActivity host,
            Button btn, String glyph, int iconDp,
            boolean selected) {
        int sizePx = Math.max(1, host.dp(iconDp));
        android.graphics.drawable.Drawable icon =
                AppIcons.forLabel(glyph, sizePx,
                        selected ? Ui.ACCENT : 0xFFFFFFFF);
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
        int tint = selected ? 0xFFFFFFFF
                : ColorUtil.blend(0xFF3A3F4A, Ui.ACCENT, 0.35f);
        android.graphics.Bitmap tinted = android.graphics
                .Bitmap.createBitmap(sizePx, sizePx,
                        android.graphics.Bitmap.Config
                                .ARGB_8888);
        Canvas tintCanvas = new Canvas(tinted);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
                | Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new android.graphics
                .ColorMatrixColorFilter(
                        IconPack.monoMatrix(tint)));
        tintCanvas.drawBitmap(bmp, 0, 0, paint);
        bmp.recycle();
        android.graphics.drawable.BitmapDrawable drawable =
                new android.graphics.drawable.BitmapDrawable(
                        host.getResources(), tinted);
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
        bubbleTab = -1;
        notchX = -1f;
        java.util.List<Integer> order =
                MainMenuViews.menuOrder(host);
        // sem casinha no rodape: retorno a tela inicial e a
        // casinha no canto inferior direito dos submenus
        for (int tab : order) {
            final int t = tab;
            String glyph = TabLabels.TAB_LABELS[t];
            String name = TabLabels.tabName(t);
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
                // troca esmaecendo, no relógio 1x; a tela
                // viva da aba de destino volta onde parou
                host.suppressNextTransition = true;
                if (TransitionAnim.enabled(host)) {
                    host.contentFrame.animate().cancel();
                    host.contentFrame.animate().alpha(0.25f)
                            .setDuration(Motion.duration(180L))
                            .setInterpolator(MotionCurves.IN)
                            .withEndAction(() -> {
                                MainMenuViews.goTabFromBar(host, t);
                                host.contentFrame.animate()
                                        .alpha(1f)
                                        .setDuration(Motion.duration(
                                                Motion.TAB_BASE_MS
                                                        - 180L))
                                        .setInterpolator(
                                                MotionCurves.OUT)
                                        .start();
                            }).start();
                } else {
                    MainMenuViews.goTabFromBar(host, t);
                }
            });
            LinearLayout.LayoutParams btnLp =
                    new LinearLayout.LayoutParams(
                            host.dp(bubbleDp()),
                            host.dp(bubbleDp()));
            cell.addView(btn, btnLp);
            TextView label = host.text(name, 10.5f,
                    ColorUtil.blend(0xFF3A3F4A,
                            Ui.ACCENT, 0.35f), false);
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
                scroll.postDelayed(check[0], 140L);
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
        if (scroll != null) scroll.postDelayed(check[0], 220L);
    }

    private static void select(MainActivity host, int tab,
            boolean animate) {
        if (bar == null) return;
        if (tab < 0) {
            // hero sem previa: capa normal, nenhuma bolha
            if (animator != null) animator.cancel();
            applySelection(host, -1,
                    notchX < 0 ? bar.getWidth() / 2f : notchX,
                    0f);
            return;
        }
        Button target = buttons.get(tab);
        if (target == null) return;
        bar.post(() -> {
            if (bar == null || target.getParent() == null) return;
            View cell = (View) target.getParent();
            float cellCenter = cell.getLeft()
                    + cell.getWidth() / 2f;
            // rola a fileira para a selecionada caber inteira
            int viewW = scroll.getWidth();
            int want = Math.round(cellCenter - viewW / 2f);
            int maxScroll = Math.max(0, row.getWidth() - viewW);
            want = Math.max(0, Math.min(maxScroll, want));
            if (animate && TransitionAnim.enabled(host)) {
                scroll.smoothScrollTo(want, 0);
            } else {
                scroll.scrollTo(want, 0);
            }
            final int scrollTo = want;
            bar.post(() -> {
                float center = cellCenter - scrollTo
                        + scroll.getLeft();
                float from = notchX < 0 ? center : notchX;
                if (animator != null) animator.cancel();
                if (!animate || !TransitionAnim.enabled(host)) {
                    applySelection(host, tab, center, 1f);
                    return;
                }
                animator = ValueAnimator.ofFloat(0f, 1f);
                animator.setDuration(
                        Motion.duration(Motion.TAB_BASE_MS));
                animator.setInterpolator(MotionCurves.OUT);
                animator.addUpdateListener(a -> {
                    float t = (Float) a.getAnimatedValue();
                    applySelection(host, tab,
                            MenuChromePolicy.notchCenter(
                                    from, center, t),
                            MenuChromePolicy.bubbleLift(t));
                });
                animator.start();
            });
        });
    }

    private static void applySelection(MainActivity host,
            int tab, float center, float lift) {
        notchX = center;
        if (backdrop != null) {
            backdrop.notchCenterPx = center;
            backdrop.invalidate();
        }
        for (java.util.Map.Entry<Integer, Button> e
                : buttons.entrySet()) {
            boolean sel = e.getKey() == tab;
            Button btn = e.getValue();
            float up = tab < 0 ? 0f : sel ? lift : 1f - lift;
            btn.setTranslationY(-host.dp(LIFT_DP) * up);
            // sem escala por cima: ela vazava da celula e
            // cortava o icone; a selecionada ja e maior
            // pelo icone/bolha contidos da regra
            // bolha do estilo: círculo na cor de destaque
            // atrás do ícone que subiu; sem caixa nas outras
            if (sel && lift > 0.5f && bubbleTab != tab) {
                bubbleTab = tab;
                android.graphics.drawable.GradientDrawable d =
                        new android.graphics.drawable
                                .GradientDrawable();
                d.setShape(android.graphics.drawable
                        .GradientDrawable.OVAL);
                d.setColor(Ui.ACCENT);
                btn.setBackground(d);
                applyWaveIcon(host, btn,
                        TabLabels.TAB_LABELS[tab],
                        MenuChromePolicy.waveIconDp(true,
                                selectedReqDp(),
                                selectedReqDp()),
                        true);
            } else if (!sel && bubbleTab == e.getKey()) {
                bubbleTab = -1;
                btn.setBackground(UiChrome.iconOnlyBg());
                applyWaveIcon(host, btn,
                        TabLabels.TAB_LABELS[e.getKey()],
                        MenuChromePolicy.waveIconDp(false,
                                Design.navIconDp(false,
                                        Appearance.navIconPercent),
                                selectedReqDp()),
                        false);
            }
            btn.setContentDescription(
                    TabLabels.tabName(e.getKey())
                    + (sel ? ", selecionada" : ""));
            TextView label = labels.get(e.getKey());
            if (label != null) {
                label.setTextColor(sel ? Ui.ACCENT
                        : ColorUtil.blend(0xFF3A3F4A,
                                Ui.ACCENT, 0.35f));
                label.setTypeface(Appearance.typeface(sel));
            }
        }
    }
}
