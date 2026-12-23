package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Tela com cabeçalho comum sobreposto ao conteúdo.
 *
 *  Antes o cabeçalho ficava no fluxo (LinearLayout) e o conteúdo
 *  nascia abaixo dele: o gradiente da borda inferior era só uma
 *  simulação sobre o fundo da tela e, ao rolar, ícones/textos
 *  passando sob a borda mostravam o corte duro da viewport.
 *
 *  Aqui o cabeçalho (tag "vc-tabs-header") é uma camada por cima:
 *  o fundo dele é um gradiente de alpha real (opaco na zona do
 *  título, sumindo até totalmente transparente na borda) e o
 *  conteúdo rolável passa por baixo, esmaecendo de verdade nessa
 *  zona. Um respiro inicial (espaçador + inset no rolável) faz o
 *  conteúdo não nascer escondido atrás do título.
 *
 *  Telas com barra fixa logo abaixo do cabeçalho (busca, chips,
 *  barra da prancheta): o respiro cobre o cabeçalho inteiro e o
 *  rolável abaixo ganha fading edge no topo, para o conteúdo
 *  também esmaecer ao passar sob a barra fixa, sem corte seco.
 *
 *  Vidro fosco de verdade: atrás do título vai a faixa do topo
 *  da tela capturada em 1/8 e desfocada (conteúdo rolando por
 *  baixo aparece borrado), tingida pela cor média da imagem de
 *  fundo atrás, com transparência real sumindo em gradiente até
 *  totalmente transparente na borda. A captura só refaz quando a
 *  rolagem/fundo muda (assinatura no pre-draw), nunca por quadro
 *  parado. */
final class HeaderScreenLayout extends LinearLayout {
    static final String HEADER_TAG = "vc-tabs-header";
    // cabeçalho enxuto fora do Perfil: só o ☰ flutuando sobre o
    // conteúdo, sem bloco foto/título/VICTOR CRIA nem faixa vazia
    static final String HEADER_COMPACT_TAG = "vc-tabs-header-compact";

    private final LinearLayout stack;
    private final View spacer;
    private final int contentZonePx; // zona do título/avatar/ícones
    private final int fadePx;        // zona de esmaecimento abaixo dela
    private View header;
    private boolean headerEmpty;
    private boolean headerCompact;
    // vidro fosco do cabeçalho completo (Perfil): faixa desfocada
    // do que está atrás + tinta da cor média do fundo
    private Bitmap frostBmp;
    private int frostTint;
    private long frostSignature = Long.MIN_VALUE;
    private long frostCapturedAt;
    private final Paint frostPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint frostMaskPaint = new Paint();
    private final Paint frostVeilPaint = new Paint();
    private android.view.ViewTreeObserver.OnPreDrawListener frostListener;

    HeaderScreenLayout(Context context, int contentZonePx, int fadePx) {
        super(context);
        this.contentZonePx = contentZonePx;
        this.fadePx = fadePx;
        setOrientation(VERTICAL);
        stack = new LinearLayout(context);
        stack.setOrientation(VERTICAL);
        stack.setId(View.generateViewId());
        spacer = new View(context);
        spacer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        stack.addView(spacer, new LayoutParams(-1, 0));
        // CRÍTICO: sempre a forma de 3 argumentos. A de 2 argumentos
        // do ViewGroup despacha virtualmente para o addView
        // sobrescrito abaixo, que tentaria pôr a pilha dentro dela
        // mesma (crash na abertura, 3.4.2: app nem abria).
        super.addView(stack, -1, new LayoutParams(-1, 0, 1.0f));
    }

    @Override
    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        if (child != null && (HEADER_TAG.equals(child.getTag())
                || HEADER_COMPACT_TAG.equals(child.getTag()))) {
            header = child;
            headerCompact = HEADER_COMPACT_TAG.equals(child.getTag());
            headerEmpty = child.getLayoutParams() != null
                    && child.getLayoutParams().height == 0;
            // leitor de tela: cabeçalho antes do conteúdo, como no fluxo
            child.setAccessibilityTraversalBefore(stack.getId());
            // por cima do conteúdo (último filho = desenhado por último,
            // recebe o toque primeiro; a zona do gradiente, sem botão,
            // deixa o toque cair para o conteúdo e rolar dali)
            super.addView(child, -1, new LayoutParams(-1, -2));
            return;
        }
        // todo o resto continua empilhando na vertical, como antes
        // (índice deslocado pelo espaçador, que é o filho 0 da pilha)
        if (params == null) params = new LayoutParams(-1, -2);
        stack.addView(child, index < 0 ? -1 : index + 1, params);
    }

    /** Primeiro conteúdo de verdade (depois do espaçador). */
    private View firstContent() {
        for (int i = 1; i < stack.getChildCount(); i++) {
            View c = stack.getChildAt(i);
            if (c.getVisibility() != GONE) return c;
        }
        return null;
    }

    /** Rolável que pode passar sob o cabeçalho, se o primeiro
     *  conteúdo for ele (direto ou dentro da moldura com o botão +). */
    private View overlayScrollable(View first) {
        if (first instanceof ScrollView || first instanceof GridView
                || first instanceof PerspectiveView) return first;
        if (first instanceof FrameLayout) {
            FrameLayout frame = (FrameLayout) first;
            for (int i = 0; i < frame.getChildCount(); i++) {
                View c = frame.getChildAt(i);
                if (c instanceof GridView || c instanceof BoardView) return c;
            }
        }
        return null;
    }

    /** Rolável em qualquer posição da pilha (telas com barra fixa). */
    private View anyScrollable() {
        for (int i = 1; i < stack.getChildCount(); i++) {
            View c = stack.getChildAt(i);
            if (c instanceof ScrollView || c instanceof GridView) return c;
            if (c instanceof FrameLayout) {
                FrameLayout frame = (FrameLayout) c;
                for (int j = 0; j < frame.getChildCount(); j++) {
                    View inner = frame.getChildAt(j);
                    if (inner instanceof GridView) return inner;
                }
            }
        }
        return null;
    }

    /** Ajusta respiro/inset conforme o tipo de tela. Idempotente:
     *  roda a cada measure, mas só mexe quando algo muda. */
    private void prepare() { prepare(false); }

    /** fromMeasure: durante o measure só o espaçador pode mudar
     *  (mutação direta). setPadding/fading edge chamam
     *  requestLayout e dentro do measure isso repete a travessia
     *  e pode derrubar o layout em aparelhos/ROMs mais rígidos —
     *  inset e fading edge são aplicados no attach, antes do
     *  primeiro measure. */
    private void prepare(boolean fromMeasure) {
        int spacerH = 0;
        if (header == null && !fromMeasure) {
            // tela com cabeçalho próprio no fluxo (pasta aberta,
            // lixeira): sem camada, mas o rolável ainda esmaece
            // no topo em vez de cortar seco sob a barra dela
            View any = anyScrollable();
            if (any != null && !any.isVerticalFadingEdgeEnabled()) {
                any.setVerticalFadingEdgeEnabled(true);
                any.setFadingEdgeLength(fadePx);
            }
        }
        if (header != null && !headerEmpty) {
            View first = firstContent();
            View scrollable = first == null ? null : overlayScrollable(first);
            if (headerCompact && scrollable != null) {
                // só o ☰ sobre o conteúdo: nenhum respiro empurrando
                // a tela; o primeiro item nasce abaixo do botão pelo
                // inset e, ao rolar, passa por baixo dele. Na
                // prancheta o quadro ganha a tela inteira (rodar à
                // esquerda, ☰ à direita).
                spacerH = 0;
                if (!fromMeasure) applyInset(first, scrollable, contentZonePx);
            } else if (headerCompact) {
                // barra fixa logo abaixo (busca/banner): respiro só
                // até abaixo do ☰, para ela não nascer sob o botão
                spacerH = contentZonePx;
                View any = fromMeasure ? null : anyScrollable();
                if (any != null && !any.isVerticalFadingEdgeEnabled()) {
                    any.setVerticalFadingEdgeEnabled(true);
                    any.setFadingEdgeLength(fadePx);
                }
            } else if (scrollable != null) {
                // viewport sobe até a zona do título; o conteúdo
                // nasce abaixo da zona de esmaecimento (inset) e,
                // ao rolar, passa por baixo do gradiente sumindo
                spacerH = contentZonePx;
                if (!fromMeasure) applyInset(first, scrollable, fadePx - fadePx / 10);
            } else {
                // barra fixa abaixo do cabeçalho: respiro só até
                // logo abaixo da zona do título; a cauda do
                // gradiente (alpha real) cai sobre o respiro da
                // própria barra. Cobrir o cabeçalho inteiro criava
                // a faixa vazia escura abaixo do título (bloco
                // negro do vídeo). O rolável esmaece no topo.
                spacerH = contentZonePx + fadePx / 4;
                View any = fromMeasure ? null : anyScrollable();
                if (any != null && !any.isVerticalFadingEdgeEnabled()) {
                    any.setVerticalFadingEdgeEnabled(true);
                    any.setFadingEdgeLength(fadePx);
                }
            }
        }
        LayoutParams lp = (LayoutParams) spacer.getLayoutParams();
        if (lp.height != spacerH) {
            // mutação direta, sem setLayoutParams: prepare() roda
            // dentro do onMeasure e pedir relayout ali dentro faz
            // o Android repetir a travessia sem parar
            lp.height = spacerH;
        }
    }


    /** Respiro inicial dentro do rolável sobreposto: o primeiro
     *  item nasce logo abaixo da zona de esmaecimento. */
    private void applyInset(View first, View scrollable, int targetPad) {
        // targetPad: onde o primeiro item nasce (abaixo do gradiente
        // no Perfil; abaixo do ☰ flutuante nas demais abas)
        if (scrollable instanceof ScrollView) {
            ScrollView sv = (ScrollView) scrollable;
            if (sv.getChildCount() > 0) {
                View inner = sv.getChildAt(0);
                int want = targetPad - inner.getPaddingTop();
                if (want > 0 && sv.getPaddingTop() < want) {
                    sv.setPadding(sv.getPaddingLeft(), want,
                            sv.getPaddingRight(), sv.getPaddingBottom());
                    sv.setClipToPadding(false);
                }
            }
        } else if (scrollable instanceof GridView) {
            GridView grid = (GridView) scrollable;
            if (grid.getPaddingTop() < targetPad) {
                grid.setPadding(grid.getPaddingLeft(), targetPad,
                        grid.getPaddingRight(), grid.getPaddingBottom());
                grid.setClipToPadding(false);
            }
            // mensagem de vazio da moldura também nasce abaixo do gradiente
            if (first instanceof FrameLayout) {
                FrameLayout frame = (FrameLayout) first;
                for (int i = 0; i < frame.getChildCount(); i++) {
                    View c = frame.getChildAt(i);
                    if (c != scrollable
                            && c.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                        FrameLayout.LayoutParams flp =
                                (FrameLayout.LayoutParams) c.getLayoutParams();
                        int vg = flp.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK;
                        boolean topAligned = vg == 0
                                || vg == android.view.Gravity.TOP;
                        if (topAligned && flp.topMargin < targetPad) {
                            // mutação direta: setLayoutParams aqui
                            // pediria relayout dentro do measure
                            flp.topMargin = targetPad;
                        }
                    }
                }
            }
        }
        // BoardView/PerspectiveView: canvas ganha a faixa sob o
        // gradiente como área útil; nada a deslocar
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // respiro/inset/fading edge já prontos antes do primeiro
        // measure: nenhuma mutação com requestLayout durante ele
        prepare();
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
            getViewTreeObserver().removeOnPreDrawListener(frostListener);
        }
        if (frostBmp != null && !frostBmp.isRecycled()) {
            frostBmp.recycle();
        }
        frostBmp = null;
        frostSignature = Long.MIN_VALUE;
        super.onDetachedFromWindow();
    }

    /** Assinatura do que está atrás do cabeçalho: rolagem, largura,
     *  cor do tema e camadas da raiz (menu/splash por cima). */
    private long frostSignatureNow() {
        long sig = getWidth() * 31L + Ui.BG;
        View scrollable = anyScrollable();
        if (scrollable instanceof GridView) {
            GridView grid = (GridView) scrollable;
            sig = sig * 31 + grid.getFirstVisiblePosition();
            if (grid.getChildCount() > 0) {
                sig = sig * 31 + grid.getChildAt(0).getTop();
            }
        } else if (scrollable != null) {
            sig = sig * 31 + scrollable.getScrollY();
        }
        View root = getRootView();
        if (root instanceof ViewGroup) {
            sig = sig * 31 + ((ViewGroup) root).getChildCount();
        }
        return sig;
    }

    private void refreshFrostIfNeeded() {
        if (header == null || headerEmpty || headerCompact
                || getWidth() <= 0 || header.getMeasuredHeight() <= 0) {
            return;
        }
        long sig = frostSignatureNow();
        if (sig == frostSignature && frostBmp != null) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (frostBmp != null && now - frostCapturedAt < 48L) {
            // rolagem rápida: não captura a cada quadro, mas agenda
            // o quadro final para o vidro assentar borrado certo
            postDelayed(this::invalidate, 60L);
            return;
        }
        View root = getRootView();
        Bitmap bmp = BlurUtil.captureBlurredTopStrip(root,
                header.getMeasuredHeight(), Ui.BG, header);
        if (bmp == null) return;
        if (frostBmp != null && !frostBmp.isRecycled()) {
            frostBmp.recycle();
        }
        frostBmp = bmp;
        int avg = BlurUtil.averageColor(bmp, Ui.BG);
        frostTint = FrostedGlass.tintFor(avg, Ui.BG);
        frostSignature = sig;
        frostCapturedAt = now;
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        // pilha primeiro, vidro fosco sobre ela, cabeçalho por cima:
        // ordem manual porque o vidro mora entre os dois
        stack.draw(canvas);
        if (header != null && header.getVisibility() != GONE) {
            if (!headerCompact && !headerEmpty) drawFrost(canvas);
            header.draw(canvas);
        }
    }

    private void drawFrost(Canvas canvas) {
        int w = getWidth();
        int h = header.getMeasuredHeight();
        if (w <= 0 || h <= 0) return;
        float fadeStart = (float) contentZonePx
                / Math.max(1, contentZonePx + fadePx);
        if (frostBmp != null && !frostBmp.isRecycled()) {
            int layer = canvas.saveLayer(0, 0, w, h, null);
            canvas.drawBitmap(frostBmp,
                    new Rect(0, 0, frostBmp.getWidth(),
                            frostBmp.getHeight()),
                    new RectF(0, 0, w, h), frostPaint);
            frostMaskPaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0x00000000},
                    new float[]{0f, fadeStart, 1f},
                    Shader.TileMode.CLAMP));
            frostMaskPaint.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.DST_IN));
            canvas.drawRect(0, 0, w, h, frostMaskPaint);
            frostMaskPaint.setXfermode(null);
            frostMaskPaint.setShader(null);
            canvas.restoreToCount(layer);
        }
        // véu tingido pela cor média da imagem de fundo, com
        // transparência real sumindo até zero na borda inferior
        int tint = frostBmp != null ? frostTint : Ui.BG;
        int stops = 9;
        int[] colors = new int[stops];
        for (int i = 0; i < stops; i++) {
            float t = i / (float) (stops - 1);
            colors[i] = FrostedGlass.withAlpha(tint,
                    FrostedGlass.headerAlpha(t, fadeStart,
                            FrostedGlass.HEADER_VEIL_ALPHA));
        }
        frostVeilPaint.setShader(new LinearGradient(0, 0, 0, h,
                colors, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, frostVeilPaint);
        frostVeilPaint.setShader(null);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        prepare(true);
        // Mede pilha e cabeçalho à mão, sem alternar visibilidade:
        // setVisibility dentro de measure/layout chama
        // requestLayout a cada travessia e o Android repete o
        // layout sem parar (app travado/nem abre).
        // A pilha ocupa a tela inteira; o cabeçalho é camada por
        // cima e não empurra nada.
        // tela cheia: ocupa o espaço oferecido (EXACTLY ou AT_MOST)
        int w = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                ? getSuggestedMinimumWidth() : MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
                ? getSuggestedMinimumHeight() : MeasureSpec.getSize(heightSpec);
        stack.measure(
                MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        if (header != null && header.getVisibility() != GONE) {
            header.measure(
                    MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST));
        }
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        stack.layout(0, 0, r - l, b - t);
        if (header != null && header.getVisibility() != GONE) {
            header.layout(0, 0, r - l, header.getMeasuredHeight());
        }
    }
}
