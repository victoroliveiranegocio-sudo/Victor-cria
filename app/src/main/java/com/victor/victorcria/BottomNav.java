package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** Menu no rodapé: só ícones, sem texto, um pouco maiores,
 *  rolando para o lado para alcançar todas as abas de funções.
 *  A ordem é a mesma salva do menu (mesclável/reordenável como
 *  o usuário quiser: segurar um ícone por 4 segundos levanta e
 *  arrastar reordena com animação em tempo real, igual à alça
 *  do menu em tela cheia). A logística continua a mesma: tocar
 *  troca de aba, o ☰ de cada aba abre o submenu dela e o voltar
 *  desce um nível até a tela inicial. Sem borda nem pílula
 *  atrás do ícone: a aba ativa se destaca só pelo tamanho
 *  maior do glifo, sem moldura em volta dele.
 *
 *  Vidro fosco igual ao cabeçalho, espelhado: a barra é fixa e
 *  fina (60dp) com uma zona de esmaecimento acima dela; atrás
 *  vai a faixa de baixo da tela capturada em 1/8 e desfocada
 *  (conteúdo e imagem de fundo borrados de verdade), tingida
 *  pela cor média do que está atrás, com gradiente de
 *  transparência real até totalmente transparente na borda de
 *  cima — sem linha, sem moldura, sem bloco chapado. */
final class BottomNav {
    private BottomNav() { }

    static int cellWidthDp() {
        return Math.max(84, Design.navIconDp(true,
                Appearance.navIconPercent) + 18);
    }

    static int cellHeightDp() {
        // fixa: nao acompanha o tamanho do icone
        return Design.NAV_CELL_HEIGHT_DP;
    }

    static int barHeightDp() {
        // barra fixa e fina, qualquer que seja o icone
        return Design.NAV_BAR_HEIGHT_DP;
    }

    /** Zona de esmaecimento acima da barra: o vidro fosco some
     *  em gradiente sobre o conteúdo até transparência total. */
    static final int NAV_FADE_DP = 28;

    /** Altura da vista da barra: barra fina + esmaecimento. O
     *  respiro do conteúdo continua só o da barra (60dp). */
    static int viewHeightDp() {
        return barHeightDp() + NAV_FADE_DP;
    }

    static final String[] TAB_LABELS = {
            "🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta",
            "📚  Livros", "🎓  Aulas", "🌈  Cores", "👤  Perfil",
            "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
            "💾  Backup", "🛍️  Loja de temas"};

    static String tabName(int tab) {
        if (tab < 0 || tab >= TAB_LABELS.length) return "VICTOR CRIA";
        return AppIcons.clean(TAB_LABELS[tab]);
    }

    /** Barra visível nas telas de navegação; some nas superfícies
     *  imersivas (visualizador, leitor, site, tela cheia), atrás
     *  da splash, com menu/submenu aberto e nos modos de
     *  seleção/reorganizar, que têm as próprias ações embaixo. */
    static boolean visible(MainActivity host) {
        return host.root != null
                && !host.splashShowing
                && host.menuFrames.isEmpty()
                && !host.viewerController.open
                && !host.readerController.readerOpen
                && !host.socialWebOpen
                && !host.appFullscreen
                && !host.boardFullscreen
                && !host.selectionMode
                && !host.reorderImagesMode
                && !host.reorderFoldersMode;
    }

    private static String stamp(MainActivity host) {
        return MainMenuViews.menuOrder(host) + "|" + host.tab
                + "|" + (host.currentTopic == null ? "" : host.currentTopic.id)
                + "|" + host.trashOpen
                + "|" + Ui.BG + "," + Ui.SURFACE + "," + Ui.ACCENT
                + "," + Ui.TEXT + "|" + Appearance.iconStyle
                + "|" + Appearance.navIconPercent
                + "|" + UiChrome.backgroundTint(host)
                + "|" + host.accessibilityOn();
    }

    /** Monta/atualiza a barra e o respiro do conteúdo acima
     *  dela. Chamado a cada render: só remonta quando ordem,
     *  aba ativa ou tema mudam; rolagem da barra é preservada. */
    static void sync(MainActivity host) {
        if (host.root == null || host.contentFrame == null) return;
        boolean show = visible(host);
        if (host.bottomNavView == null) {
            host.bottomNavView = build(host);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    -1, host.dp(viewHeightDp()),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            host.root.addView(host.bottomNavView, lp);
            host.bottomNavStamp = null;
        }
        String now = stamp(host);
        if (!now.equals(host.bottomNavStamp)) {
            int scrollX = host.bottomNavScroll == null
                    ? 0 : host.bottomNavScroll.getScrollX();
            host.bottomNavStamp = now;
            fill(host);
            if (host.bottomNavScroll != null) {
                final int keep = scrollX;
                host.bottomNavScroll.post(
                        () -> host.bottomNavScroll.scrollTo(keep, 0));
            }
        }
        if (host.bottomNavView.getLayoutParams() != null
                && host.bottomNavView.getLayoutParams().height
                        != host.dp(viewHeightDp())) {
            host.bottomNavView.getLayoutParams().height =
                    host.dp(viewHeightDp());
            host.bottomNavView.requestLayout();
        }
        if (show && host.bottomNavView instanceof BarView) {
            // tema/fundo/aba mudou: o vidro recaptura o que está
            // atrás em vez de mostrar a faixa da tela anterior
            ((BarView) host.bottomNavView).invalidateFrost();
        }
        host.bottomNavView.setVisibility(
                show ? View.VISIBLE : View.GONE);
        int pad = show ? host.dp(barHeightDp()) : 0;
        if (host.contentFrame.getPaddingBottom() != pad) {
            host.contentFrame.setPadding(0, 0, 0, pad);
        }
        if (show) {
            host.bottomNavView.bringToFront();
            // mini player e mascote de pausas continuam por cima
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
        }
    }

    private static FrameLayout build(MainActivity host) {
        BarView bar = new BarView(host);
        bar.setTag("vc-bottom-nav");
        // vidro fosco desenhado na propria vista (faixa de baixo
        // desfocada + veu tingido em gradiente): fundo
        // transparente, sem linha de borda nem sombra de cartao
        bar.setBackground(null);
        // icone maior que a barra cresce por cima dela,
        // sem engordar a barra nem ser cortado
        bar.setClipChildren(false);
        bar.setClipToPadding(false);
        bar.setElevation(0f);
        bar.setClickable(true);
        HorizontalScrollView scroll = new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFadingEdgeLength(host.dp(28));
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        host.bottomNavScroll = scroll;
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(host.dp(8), 0, host.dp(8), 0);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        host.bottomNavRow = row;
        scroll.addView(row, new FrameLayout.LayoutParams(-2, -1));
        // icones moram na barra fina de baixo; acima dela fica
        // so a zona de esmaecimento do vidro sobre o conteudo
        bar.addView(scroll, new FrameLayout.LayoutParams(
                -1, host.dp(barHeightDp()), Gravity.BOTTOM));
        return bar;
    }

    private static void fill(MainActivity host) {
        LinearLayout row = host.bottomNavRow;
        if (row == null) return;
        row.removeAllViews();
        // sem fundo chapado: o vidro fosco (BarView) tinge pela
        // cor media da imagem de fundo/conteudo atras da barra
        java.util.List<Integer> order = MainMenuViews.menuOrder(host);
        java.util.List<View> cells = new java.util.ArrayList<>();
        for (int pos = 0; pos < order.size(); pos++) {
            final int tabIndex = order.get(pos);
            final int myPos = pos;
            boolean active = host.tab == tabIndex && !host.trashOpen;
            String label = TAB_LABELS[tabIndex];
            String emoji = label.substring(0, label.indexOf(' '));
            Button item = host.chip(emoji, false);
            int bg = UiChrome.backgroundTint(host);
            // só o ícone, grande; a aba selecionada maior que
            // as outras; nome vai na descrição falada
            UiChrome.applyAppIconRaw(host, item, emoji,
                    Design.navIconDp(active,
                            Appearance.navIconPercent), bg);
            item.setContentDescription(tabName(tabIndex)
                    + (active ? " (aba atual)" : ""));
            // sem pílula/moldura atrás do ícone, ativa ou não:
            // seleção se lê pelo glifo maior
            item.setBackground(UiChrome.iconOnlyBg());
            item.setAlpha(active ? 1.0f : 0.88f);
            // altura do item acompanha o icone (cresce por cima
            // da barra fixa); a barra em si nunca engorda
            int iconDp = Design.navIconDp(active,
                    Appearance.navIconPercent);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    host.dp(cellWidthDp()),
                    host.dp(Math.max(cellHeightDp(), iconDp + 8)));
            lp.gravity = Gravity.CENTER_VERTICAL;
            item.setLayoutParams(lp);
            item.setOnTouchListener(new ReorderTouch(
                    host, order, cells, item, myPos, tabIndex));
            cells.add(item);
            row.addView(item);
            if (active) {
                // a selecionada assenta crescendo de leve, no
                // mesmo relógio 0,80x das transições
                item.setScaleX(0.90f);
                item.setScaleY(0.90f);
                item.animate().scaleX(1.0f).scaleY(1.0f)
                        .setDuration(Motion.duration(Motion.TAB_BASE_MS))
                        .setInterpolator(MotionCurves.OUT)
                        .start();
            }
        }
        // aba ativa visível na barra rolável, sem pular a rolagem
        // que o usuário fez para reordenar/explorar
        int activePos = order.indexOf(host.tab);
        if (activePos >= 0 && host.bottomNavScroll != null) {
            host.bottomNavScroll.post(() -> {
                int cell = host.dp(cellWidthDp());
                int target = activePos * cell
                        - (host.bottomNavScroll.getWidth() - cell) / 2;
                int cur = host.bottomNavScroll.getScrollX();
                int viewW = host.bottomNavScroll.getWidth();
                int left = activePos * cell;
                if (left < cur || left + cell > cur + viewW) {
                    host.bottomNavScroll.smoothScrollTo(
                            Math.max(0, target), 0);
                }
            });
        }
    }


    /** Barra do rodapé em vidro fosco, espelho do cabeçalho:
     *  faixa de baixo da tela capturada em 1/8 e desfocada
     *  (conteúdo rolando e imagem de fundo borrados de verdade
     *  por baixo), véu tingido pela cor média do que está
     *  atrás e gradiente de transparência real até totalmente
     *  transparente na borda de cima. Sem moldura, sem borda,
     *  sem sombra. A captura só refaz quando rolagem/fundo/aba
     *  muda (assinatura no pre-draw, respiro de 48ms na rolagem
     *  rápida + quadro final), nunca por quadro parado. */
    static final class BarView extends FrameLayout {
        private final MainActivity host;
        private Bitmap frostBmp;
        private int frostTint;
        private long frostSignature = Long.MIN_VALUE;
        private long frostCapturedAt;
        private boolean frostDirty = true;
        private final Paint frostPaint =
                new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint frostMaskPaint = new Paint();
        private final Paint frostVeilPaint = new Paint();
        private android.view.ViewTreeObserver.OnPreDrawListener
                frostListener;

        BarView(MainActivity host) {
            super(host);
            this.host = host;
            frostTint = UiChrome.backgroundTint(host);
        }

        void invalidateFrost() {
            frostDirty = true;
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            // zona de esmaecimento é só vidro: o toque cai para
            // o conteúdo atrás, como no gradiente do cabeçalho
            if (e.getY() < host.dp(NAV_FADE_DP)) return false;
            return super.onTouchEvent(e);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (frostListener == null) {
                frostListener = () -> {
                    refreshFrostIfNeeded();
                    return true;
                };
            }
            getViewTreeObserver().addOnPreDrawListener(frostListener);
        }

        @Override
        protected void onDetachedFromWindow() {
            if (frostListener != null
                    && getViewTreeObserver().isAlive()) {
                getViewTreeObserver()
                        .removeOnPreDrawListener(frostListener);
            }
            if (frostBmp != null && !frostBmp.isRecycled()) {
                frostBmp.recycle();
            }
            frostBmp = null;
            frostSignature = Long.MIN_VALUE;
            frostDirty = true;
            super.onDetachedFromWindow();
        }

        /** Rolável visível do conteúdo, para a assinatura saber
         *  quando o que passa atrás da barra mudou. */
        private View contentScrollable(View v, int depth) {
            if (v == null || depth > 4
                    || v.getVisibility() != View.VISIBLE) return null;
            if (v instanceof android.widget.ScrollView
                    || v instanceof android.widget.GridView) return v;
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                for (int i = g.getChildCount() - 1; i >= 0; i--) {
                    View found = contentScrollable(
                            g.getChildAt(i), depth + 1);
                    if (found != null) return found;
                }
            }
            return null;
        }

        private long frostSignatureNow() {
            long sig = getWidth() * 31L + Ui.BG;
            sig = sig * 31 + UiChrome.backgroundTint(host);
            sig = sig * 31 + host.tab;
            View scrollable = contentScrollable(host.contentFrame, 0);
            if (scrollable instanceof android.widget.GridView) {
                android.widget.GridView grid =
                        (android.widget.GridView) scrollable;
                sig = sig * 31 + grid.getFirstVisiblePosition();
                if (grid.getChildCount() > 0) {
                    sig = sig * 31 + grid.getChildAt(0).getTop();
                }
            } else if (scrollable != null) {
                sig = sig * 31 + scrollable.getScrollY();
            }
            View root = getRootView();
            if (root instanceof android.view.ViewGroup) {
                sig = sig * 31
                        + ((android.view.ViewGroup) root).getChildCount();
            }
            return sig;
        }

        private void refreshFrostIfNeeded() {
            if (getVisibility() != View.VISIBLE || getWidth() <= 0
                    || getHeight() <= 0 || host.root == null) {
                return;
            }
            long sig = frostSignatureNow();
            if (!frostDirty && sig == frostSignature
                    && frostBmp != null) return;
            long now = android.os.SystemClock.uptimeMillis();
            if (frostBmp != null && !frostDirty
                    && now - frostCapturedAt < 48L) {
                // rolagem rápida: agenda o quadro final para o
                // vidro assentar borrado certo ao parar
                postDelayed(this::invalidate, 60L);
                return;
            }
            Bitmap bmp = BlurUtil.captureBlurredBottomStrip(
                    host.root, getHeight(), Ui.BG, this,
                    host.miniPlayerView, host.mascotView);
            if (bmp == null) return;
            if (frostBmp != null && !frostBmp.isRecycled()) {
                frostBmp.recycle();
            }
            frostBmp = bmp;
            int avg = BlurUtil.averageColor(bmp, Ui.BG);
            // tinta da imagem de fundo/conteúdo atrás da barra,
            // puxada para a base do tema só o bastante para os
            // ícones não sumirem sobre trecho extremo da foto
            frostTint = FrostedGlass.tintFor(avg,
                    ColorUtil.blend(Ui.SURFACE, Ui.BG, 0.22f));
            frostSignature = sig;
            frostCapturedAt = now;
            frostDirty = false;
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            drawFrost(canvas);
            super.dispatchDraw(canvas);
        }

        private void drawFrost(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float fadeEnd = (float) host.dp(NAV_FADE_DP) / h;
            if (frostBmp != null && !frostBmp.isRecycled()) {
                int layer = canvas.saveLayer(0, 0, w, h, null);
                canvas.drawBitmap(frostBmp,
                        new Rect(0, 0, frostBmp.getWidth(),
                                frostBmp.getHeight()),
                        new RectF(0, 0, w, h), frostPaint);
                // máscara: transparente total na borda de cima,
                // vidro cheio (levemente translúcido) embaixo
                frostMaskPaint.setShader(new LinearGradient(
                        0, 0, 0, h,
                        new int[]{0x00000000, 0xE6FFFFFF, 0xE6FFFFFF},
                        new float[]{0f, fadeEnd, 1f},
                        Shader.TileMode.CLAMP));
                frostMaskPaint.setXfermode(new PorterDuffXfermode(
                        PorterDuff.Mode.DST_IN));
                canvas.drawRect(0, 0, w, h, frostMaskPaint);
                frostMaskPaint.setXfermode(null);
                frostMaskPaint.setShader(null);
                canvas.restoreToCount(layer);
            }
            // véu tingido pela cor do fundo, transparência real
            // sumindo em gradiente até zero na borda de cima
            int tint = frostBmp != null ? frostTint
                    : UiChrome.backgroundTint(host);
            int stops = 9;
            int[] colors = new int[stops];
            for (int i = 0; i < stops; i++) {
                float t = i / (float) (stops - 1);
                colors[i] = FrostedGlass.withAlpha(tint,
                        FrostedGlass.navAlpha(t, fadeEnd,
                                FrostedGlass.NAV_VEIL_ALPHA));
            }
            frostVeilPaint.setShader(new LinearGradient(0, 0, 0, h,
                    colors, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, frostVeilPaint);
            frostVeilPaint.setShader(null);
        }
    }

    /** Toque = trocar de aba; rolar para o lado = rolagem da
     *  barra (o pai intercepta); segurar 4 segundos levanta o
     *  ícone e arrastar reordena com prévia em tempo real. */
    private static final class ReorderTouch
            implements View.OnTouchListener {
        private final MainActivity host;
        private final java.util.List<Integer> order;
        private final java.util.List<View> cells;
        private final View cell;
        private final int myPos;
        private final int tabIndex;
        private float startX;
        private float startY;
        private boolean down;
        private boolean dragging;
        private int liveTarget;

        ReorderTouch(MainActivity host,
                     java.util.List<Integer> order,
                     java.util.List<View> cells, View cell,
                     int myPos, int tabIndex) {
            this.host = host;
            this.order = order;
            this.cells = cells;
            this.cell = cell;
            this.myPos = myPos;
            this.liveTarget = myPos;
            this.tabIndex = tabIndex;
            this.lift = makeLift();
        }

        private final Runnable lift;

        private Runnable makeLift() {
            return () -> {
            if (!down || dragging) return;
            dragging = true;
            liveTarget = myPos;
            cell.animate().cancel();
            cell.setAlpha(0.95f);
            cell.setScaleX(1.12f);
            cell.setScaleY(1.12f);
            cell.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
            cell.bringToFront();
            if (cell.getParent() != null
                    && cell.getParent().getParent() != null) {
                cell.getParent().getParent()
                        .requestDisallowInterceptTouchEvent(true);
            }
            host.toast("Arraste para reordenar · "
                    + tabName(tabIndex));
            };
        }

        private void preview(int target) {
            float cellW = host.dp(cellWidthDp());
            for (int p2 = 0; p2 < cells.size(); p2++) {
                if (p2 == myPos) continue;
                int previewPos = p2;
                if (myPos < target && p2 > myPos && p2 <= target) {
                    previewPos = p2 - 1;
                }
                if (myPos > target && p2 >= target && p2 < myPos) {
                    previewPos = p2 + 1;
                }
                View other = cells.get(p2);
                other.animate().cancel();
                other.animate()
                        .translationX((previewPos - p2) * cellW)
                        .setDuration(Motion.duration(220L))
                        .setInterpolator(MotionCurves.OUT)
                        .start();
            }
        }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = e.getRawX();
                    startY = e.getRawY();
                    down = true;
                    dragging = false;
                    liveTarget = myPos;
                    v.postDelayed(lift,
                            MenuNavigation.REORDER_HOLD_MS);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - startX;
                    float dy = e.getRawY() - startY;
                    if (!dragging) {
                        if (Math.hypot(dx, dy) > host.dp(24)) {
                            v.removeCallbacks(lift);
                        }
                        return true;
                    }
                    cell.setTranslationX(dx);
                    int shift = Math.round(
                            dx / host.dp(cellWidthDp()));
                    int target = Math.max(0, Math.min(
                            order.size() - 1, myPos + shift));
                    if (target != liveTarget) {
                        liveTarget = target;
                        preview(target);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    boolean cancelled = e.getActionMasked()
                            == MotionEvent.ACTION_CANCEL;
                    down = false;
                    v.removeCallbacks(lift);
                    if (dragging) {
                        dragging = false;
                        final int target = cancelled
                                ? myPos : liveTarget;
                        float settle = (target - myPos)
                                * host.dp(cellWidthDp());
                        cell.animate().cancel();
                        cell.animate().translationX(settle)
                                .alpha(1.0f).scaleX(1.0f).scaleY(1.0f)
                                .setDuration(Motion.duration(
                                        MenuNavigation.PAGE_BASE_MS))
                                .setInterpolator(MotionCurves.OUT)
                                .withEndAction(() -> {
                                    cell.setTranslationX(0f);
                                    cell.setElevation(0f);
                                    if (target != myPos) {
                                        order.remove(myPos);
                                        order.add(target, tabIndex);
                                        MainMenuViews.saveMenuOrder(
                                                host, order);
                                    }
                                    host.bottomNavStamp = null;
                                    sync(host);
                                }).start();
                        return true;
                    }
                    if (!cancelled
                            && Math.hypot(e.getRawX() - startX,
                                    e.getRawY() - startY)
                                    <= host.dp(24)) {
                        MainMenuViews.goTabFromBar(host, tabIndex);
                    }
                    return true;
                }
                default:
                    return true;
            }
        }
    }
}
