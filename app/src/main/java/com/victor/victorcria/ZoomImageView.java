package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Matrix;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;
import android.widget.ImageView;
import android.widget.OverScroller;

/** Zoom com pinça + arraste fluido 1:1 com o dedo, inércia e limites nas bordas. */
public class ZoomImageView extends ImageView {
    private float baseScale = 1f;
    private boolean fitted = false;
    private final Matrix matrix = new Matrix();
    private final GestureDetector gestureDetector;
    private final OverScroller scroller;
    private VelocityTracker velocity;
    // Inércia do PDF (fitMode != 0): decaimento exponencial próprio
    // (FlingPhysics), desacelerando até pousar suavemente. O
    // OverScroller cortava de vez ao bater no fim da faixa de
    // páginas antes de a próxima renderizar, perdendo a inércia.
    // Aqui a velocidade vive na vista: atravessa o avanço de faixa
    // (keepViewWithShift) e, encostada na borda, só decai — se a
    // faixa avançar, retoma; se é o fim do livro, pousa na borda.
    private boolean inertiaActive = false;
    private float inertiaVx = 0f, inertiaVy = 0f;
    private long inertiaLastMs = 0L;
    private boolean inertiaFramePosted = false;
    private final Runnable inertiaFrame = new Runnable() {
        @Override public void run() {
            inertiaFramePosted = false;
            if (!inertiaActive) return;
            long now = android.os.SystemClock.uptimeMillis();
            float dt = inertiaLastMs == 0L ? 16f
                    : Math.min(34f, Math.max(1f, now - inertiaLastMs));
            inertiaLastMs = now;
            float[] v = new float[9];
            matrix.getValues(v);
            float scale = v[Matrix.MSCALE_X];
            float iw = contentWidth() * scale;
            float ih = contentHeight() * scale;
            float minX = Math.min(0f, getWidth() - iw);
            float minY = Math.min(0f, getHeight() - ih);
            float dx = FlingPhysics.axisStep(v[Matrix.MTRANS_X],
                    inertiaVx, dt, minX, 0f);
            float dy = FlingPhysics.axisStep(v[Matrix.MTRANS_Y],
                    inertiaVy, dt, minY, 0f);
            inertiaVx = FlingPhysics.braking(dx, inertiaVx, dt)
                    ? FlingPhysics.decayAtEdge(inertiaVx, dt)
                    : FlingPhysics.decay(inertiaVx, dt);
            inertiaVy = FlingPhysics.braking(dy, inertiaVy, dt)
                    ? FlingPhysics.decayAtEdge(inertiaVy, dt)
                    : FlingPhysics.decay(inertiaVy, dt);
            if (dx != 0f || dy != 0f) {
                matrix.postTranslate(dx, dy);
                clampTranslation();
                setImageMatrix(matrix);
                invalidate();
                notifyPan(); // avanço de faixa reavalia a cada quadro
            }
            if (FlingPhysics.settled(inertiaVx, inertiaVy)) {
                cancelInertia();
                return;
            }
            inertiaFramePosted = true;
            postOnAnimation(this);
        }
    };

    private void startInertia(float vx, float vy) {
        float[] capped = FlingPhysics.cap(vx, vy);
        inertiaVx = capped[0];
        inertiaVy = capped[1];
        if (FlingPhysics.settled(inertiaVx, inertiaVy)) return;
        inertiaActive = true;
        inertiaLastMs = 0L;
        if (!inertiaFramePosted) {
            inertiaFramePosted = true;
            postOnAnimation(inertiaFrame);
        }
    }

    /** Toque/pinça interrompe a inércia na hora, sem pouso forçado. */
    private void cancelInertia() {
        inertiaActive = false;
        inertiaVx = 0f;
        inertiaVy = 0f;
        inertiaLastMs = 0L;
        if (inertiaFramePosted) {
            removeCallbacks(inertiaFrame);
            inertiaFramePosted = false;
        }
    }
    private float lastX, lastY;
    private boolean dragging = false;
    // Leitura contínua de PDF: 0 = imagem inteira, 1 = largura da tela (rola na vertical),
    // 2 = altura da tela (rola na horizontal). focus = ponto do bitmap que abre no canto.
    private int fitMode = 0; // 3 = página inteira em rolagem vertical contínua
    private float focusX = 0f, focusY = 0f;
    private float pageCross = 0f, pageMain = 0f; // tamanho de UMA página (modo 3)
    private int panAxisLock = 0; // 0 livre, 1 horizontal, 2 vertical (gesto atual)
    // Faixa de páginas do PDF desenhada página a página (sem bitmap
    // composto gigante): avançar só troca a lista, reusando as
    // texturas já na GPU — era o composto que travava a rolagem.
    private java.util.List<android.graphics.Bitmap> stripPages;
    private int[] stripOffsets;
    private boolean stripVertical = true;
    private int stripGap = 24;
    private float contentW = 0f, contentH = 0f;
    private final android.graphics.Paint stripPaint = new android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG
                    | android.graphics.Paint.FILTER_BITMAP_FLAG
                    | android.graphics.Paint.DITHER_FLAG);

    private boolean hasContent() {
        return contentW > 0f || getDrawable() != null;
    }
    private float contentWidth() {
        return contentW > 0f ? contentW
                : getDrawable() != null ? getDrawable().getIntrinsicWidth() : 0f;
    }
    private float contentHeight() {
        return contentH > 0f ? contentH
                : getDrawable() != null ? getDrawable().getIntrinsicHeight() : 0f;
    }
    private boolean verticalContinuous() { return fitMode == 1 || fitMode == 3; }

    /** Instala a faixa de páginas (anteriores+atual+próximas). */
    public void setPageStrip(java.util.List<android.graphics.Bitmap> pages,
                             boolean vertical, int gap) {
        stripPages = pages;
        stripVertical = vertical;
        stripGap = gap;
        stripOffsets = new int[pages.size()];
        int total = 0, cross = 0;
        boolean first = true;
        for (int i = 0; i < pages.size(); i++) {
            android.graphics.Bitmap b = pages.get(i);
            stripOffsets[i] = total;
            if (b == null) continue;
            if (!first) { total += gap; stripOffsets[i] = total; }
            first = false;
            total += vertical ? b.getHeight() : b.getWidth();
            cross = Math.max(cross, vertical ? b.getWidth() : b.getHeight());
        }
        contentW = vertical ? cross : total;
        contentH = vertical ? total : cross;
        super.setImageBitmap(null);
        invalidate();
    }

    @Override
    public void setImageBitmap(android.graphics.Bitmap bitmap) {
        if (bitmap != null) { // visualizador de imagens: sem faixa
            stripPages = null;
            contentW = 0f; contentH = 0f;
        }
        super.setImageBitmap(bitmap);
    }

    @Override
    protected void onDraw(android.graphics.Canvas canvas) {
        if (stripPages == null) {
            super.onDraw(canvas);
            return;
        }
        canvas.save();
        canvas.concat(matrix);
        stripPaint.setStyle(android.graphics.Paint.Style.FILL);
        stripPaint.setColor(0xFF000000);
        float scale = currentScale();
        float[] v = new float[9];
        matrix.getValues(v);
        for (int i = 0; i < stripPages.size(); i++) {
            android.graphics.Bitmap b = stripPages.get(i);
            if (b == null || b.isRecycled()) continue;
            float left = stripVertical ? (contentW - b.getWidth()) / 2f : stripOffsets[i];
            float top = stripVertical ? stripOffsets[i] : (contentH - b.getHeight()) / 2f;
            // só desenha (e sobe textura) do que está perto da tela
            float screenLeft = left * scale + v[Matrix.MTRANS_X];
            float screenTop = top * scale + v[Matrix.MTRANS_Y];
            if (screenLeft + b.getWidth() * scale < -getWidth()
                    || screenLeft > getWidth() * 2f
                    || screenTop + b.getHeight() * scale < -getHeight()
                    || screenTop > getHeight() * 2f) continue;
            canvas.drawBitmap(b, left, top, stripPaint);
        }
        canvas.restore();
    }
    private Runnable panListener;
    private boolean pinching = false;
    private ValueAnimator zoomAnimator;
    private boolean pinchedThisGesture = false;
    private float lastSpan = 0f, lastFocusX = 0f, lastFocusY = 0f;
    // dedos da pinça por ID (índice muda quando um dedo sai/entra;
    // seguir índice fazia a pinça trocar de dedos e travar/saltar)
    private int pinchId0 = -1, pinchId1 = -1;
    public boolean isPinching() { return pinching; }

    // Deslize para próxima/anterior (visualizador de imagens): só sem zoom.
    // direction: +1 = próxima (deslizar para a esquerda), -1 = anterior.
    public interface OnSwipePageListener {
        boolean canSwipe(int direction);
        void onSwipeProgress(float dx, boolean revealNeighbor);
        void onSwipePage(int direction);
    }
    private OnSwipePageListener swipeListener;
    private float swipeDx = 0f;
    // Origem do deslize em coordenadas CRUAS da tela: a vista se
    // translada com o dedo e a coordenada local entregue no
    // MOVE ja vem descontada dessa translacao (o pai transforma
    // pela matriz inversa). Medir o total na local realimentava
    // o gesto: arrastando andava metade em degraus e, segurando
    // parado, cada MOVE de ruido alternava a imagem entre a
    // posicao arrastada e o repouso (tremor ao arrastar/segurar).
    private float swipeDownRawX = 0f, swipeDownRawY = 0f;
    // deslocamento já percorrido quando o deslize é reconhecido:
    // sem descontar, a imagem dava um salto (tremulação) ao começar
    private float swipeOriginDx = 0f;
    private boolean swipeTracking = false;
    private boolean swipeSettling = false;
    private ValueAnimator swipeAnimator;
    // Deslize 1:1 com o dedo, aplicado no proprio ACTION_MOVE.
    // Antes um laco por quadro perseguia o alvo com constante
    // de ~45 ms: a imagem andava atras do dedo (gesto tardio)
    // e cada evento esperava o proximo quadro para aparecer.
    private float swipeTargetX = 0f;
    private float swipeShownX = 0f;
    private float swipeBaseX = 0f;
    private int swipeEnteringDirection = 0;
    private int swipeGrabbedEntering = 0;
    private int swipePointerId = -1;
    private final float[] swipeStyleScratch = new float[5];
    // densidades/slop lidos uma vez: getResources/ViewConfiguration
    // a cada MOVE era trabalho repetido no meio do gesto
    private float cachedDensity = 0f;
    private int cachedTouchSlop = -1;
    private float density() {
        if (cachedDensity <= 0f) {
            cachedDensity = getResources().getDisplayMetrics().density;
        }
        return cachedDensity;
    }
    private int touchSlop() {
        if (cachedTouchSlop < 0) {
            cachedTouchSlop = ViewConfiguration.get(getContext())
                    .getScaledTouchSlop();
        }
        return cachedTouchSlop;
    }
    /** Velocidade no referencial da tela: o evento local ja vem
     *  descontado da translacao da vista; sem devolver esse
     *  deslocamento, o rastreador media o vai-e-vem da propria
     *  vista e a decisao de troca recebia velocidade falsa. */
    private void addVelocityMovement(MotionEvent e) {
        if (velocity == null) velocity = VelocityTracker.obtain();
        float tx = getTranslationX(), ty = getTranslationY();
        if (tx == 0f && ty == 0f) {
            velocity.addMovement(e);
            return;
        }
        MotionEvent copy = MotionEvent.obtain(e);
        copy.offsetLocation(tx, ty);
        velocity.addMovement(copy);
        copy.recycle();
    }

    // ultimo estilo aplicado: identidade repetida nao chama
    // setter nenhum por quadro (segurar parado = zero trabalho)
    private float lastStyleAlpha = Float.NaN;
    private float lastStyleScale = Float.NaN;
    private float lastStyleTy = Float.NaN;
    private float lastStyleRotY = Float.NaN;

    /** Aplica o deslocamento agora, no evento do dedo: imagem
     *  que sai e previa que entra no mesmo quadro. */
    private void applySwipeOffset(float offset) {
        swipeShownX = offset;
        swipeTargetX = offset;
        setTranslationX(offset);
        // pegou a imagem ainda entrando: o estilo de entrada
        // segue a posicao real (arrastar de volta desfaz a
        // entrada; chegar ao centro e identidade), sem salto
        if (swipeGrabbedEntering != 0) {
            applyIncomingStyle(ViewerSwipePolicy
                    .enteringProgress(offset, getWidth()),
                    swipeGrabbedEntering);
        } else {
            applySwipeStyle(offset);
        }
        if (swipeListener != null) {
            swipeListener.onSwipeProgress(offset, false);
        }
    }

    /** Pegar a imagem no meio do assentamento (saindo, voltando
     *  ou entrando) interrompe a animacao onde ela esta e o
     *  dedo assume dali: antes o toque era ignorado ate assentar
     *  e o gesto seguinte nao pegava. */
    private void interruptSwipeSettling() {
        if (swipeAnimator == null && !swipeSettling) return;
        float current = getTranslationX();
        if (swipeAnimator != null) {
            ValueAnimator animator = swipeAnimator;
            swipeAnimator = null;
            animator.cancel();
        }
        swipeSettling = false;
        swipeGrabbedEntering = swipeEnteringDirection;
        swipeEnteringDirection = 0;
        swipeBaseX = current;
        swipeShownX = current;
        swipeTargetX = current;
        setTranslationX(current);
        if (swipeGrabbedEntering != 0) {
            applyIncomingStyle(ViewerSwipePolicy
                    .enteringProgress(current, getWidth()),
                    swipeGrabbedEntering);
        } else {
            applySwipeStyle(current);
        }
        if (swipeListener != null) {
            swipeListener.onSwipeProgress(current, false);
        }
    }

    public void setOnSwipePageListener(OnSwipePageListener listener) {
        swipeListener = listener;
        // camada de hardware no visualizador: o deslize só translada a
        // camada, sem redesenhar o bitmap grande a cada quadro
        if (listener != null) setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    /** Troca pela versão em alta resolução sem cancelar o deslize nem
     *  zerar a translação (resetZoom aqui fazia a imagem tremer). */
    public void replaceBitmapPreservingFit(android.graphics.Bitmap bitmap) {
        if (bitmap == null) return;
        float keepTranslationX = getTranslationX();
        // pinca feita antes do hi-res chegar nao e desfeita:
        // guarda zoom e o ponto da imagem no centro da tela
        float keepZoom = zoomFactor();
        float[] before = new float[9];
        matrix.getValues(before);
        float centerFx = 0.5f, centerFy = 0.5f;
        if (hasContent() && before[Matrix.MSCALE_X] > 0f) {
            centerFx = (getWidth() / 2f - before[Matrix.MTRANS_X])
                    / (contentWidth() * before[Matrix.MSCALE_X]);
            centerFy = (getHeight() / 2f - before[Matrix.MTRANS_Y])
                    / (contentHeight() * before[Matrix.MSCALE_X]);
        }
        setImageBitmap(bitmap);
        fitted = false;
        if (getWidth() > 0 && getHeight() > 0) {
            fitToScreen();
            fitted = true;
            if (keepZoom > 1.01f && hasContent()) {
                matrix.postScale(keepZoom, keepZoom,
                        getWidth() / 2f, getHeight() / 2f);
                float[] after = new float[9];
                matrix.getValues(after);
                float wantTx = getWidth() / 2f - centerFx
                        * contentWidth() * after[Matrix.MSCALE_X];
                float wantTy = getHeight() / 2f - centerFy
                        * contentHeight() * after[Matrix.MSCALE_X];
                matrix.postTranslate(wantTx - after[Matrix.MTRANS_X],
                        wantTy - after[Matrix.MTRANS_Y]);
                clampTranslation();
                setImageMatrix(matrix);
            }
        }
        swipeShownX = keepTranslationX;
        setTranslationX(keepTranslationX);
        // só sincroniza prévia se o deslocamento é de deslize; na
        // abertura (zoom da miniatura) a translação é da animação
        // de entrada e mostrar a prévia ali vazava atrás da imagem
        if (swipeListener != null && keepTranslationX != 0f
                && (swipeTracking || swipeSettling)) {
            swipeListener.onSwipeProgress(keepTranslationX, false);
        }
    }

    /** Esconde as prévias (posição de repouso). */
    public void hideSwipePreviews() {
        if (swipeListener != null) swipeListener.onSwipeProgress(0f, false);
    }

    private boolean swipeEnabled() {
        return swipeListener != null && fitMode == 0 && !isZoomed();
    }

    /** Saida do deslize em identidade (Motion.swipeStyleInto):
     *  a atual nao encolhe nem esmaece sobre a vizinha colada;
     *  so translada 1:1 com o dedo/assentamento. */
    private void applySwipeStyle(float dx) {
        float w = Math.max(1f, getWidth());
        float p = Math.min(1f, Math.abs(dx) / w);
        float[] style = Motion.swipeStyleInto(
                Appearance.transition, p, swipeStyleScratch);
        applyStyleValues(style[0], style[1],
                style[2] * density(), 0f);
    }

    private void applyStyleValues(float alpha, float scale,
                                  float ty, float rotY) {
        if (alpha != lastStyleAlpha) {
            lastStyleAlpha = alpha; setAlpha(alpha);
        }
        if (scale != lastStyleScale) {
            lastStyleScale = scale;
            setScaleX(scale); setScaleY(scale);
        }
        if (ty != lastStyleTy) {
            lastStyleTy = ty; setTranslationY(ty);
        }
        if (rotY != lastStyleRotY) {
            lastStyleRotY = rotY;
            if (rotY != 0f) setCameraDistance(900f * density());
            setRotationY(rotY);
        }
    }

    private void clearSwipeStyle() {
        // identidade forcada conferindo o valor REAL da vista
        // (animacao de abertura/fechamento mexe direto nela)
        if (getAlpha() != 1f) setAlpha(1f);
        if (getScaleX() != 1f) setScaleX(1f);
        if (getScaleY() != 1f) setScaleY(1f);
        if (getTranslationY() != 0f) setTranslationY(0f);
        if (getRotationY() != 0f) setRotationY(0f);
        lastStyleAlpha = 1f; lastStyleScale = 1f;
        lastStyleTy = 0f; lastStyleRotY = 0f;
    }

    /** Estilo da imagem que entra (sem prévia pronta), na mesma
     *  transição escolhida: alpha/escala/ty/rotação pelo
     *  progresso, assentando em identidade exata. */
    private void applyIncomingStyle(float progress, int direction) {
        float[] style = Motion.incomingSwipeStyleInto(
                Appearance.transition, progress, direction,
                swipeStyleScratch);
        applyStyleValues(style[0], style[1],
                style[2] * density(), style[4]);
    }

    /** Assenta o deslize: sai da tela (troca) ou volta ao lugar (curto). */
    private void animateSwipeTo(float target, long duration,
                                Runnable endAction) {
        animateSwipeTo(target, duration, endAction, 0);
    }

    private void animateSwipeTo(float target, long duration,
                                Runnable endAction,
                                int enteringDirection) {
        if (Appearance.transition == Appearance.TRANS_NONE) {
            swipeShownX = target; swipeTargetX = target;
            setTranslationX(target);
            clearSwipeStyle();
            if (swipeListener != null) {
                swipeListener.onSwipeProgress(target,
                        target != 0f && enteringDirection == 0);
            }
            if (endAction != null) endAction.run();
            return;
        }
        if (swipeAnimator != null) swipeAnimator.cancel();
        swipeSettling = true;
        swipeEnteringDirection = enteringDirection;
        final float from = getTranslationX();
        final ValueAnimator animator = ValueAnimator.ofFloat(from, target);
        swipeAnimator = animator;
        animator.setDuration(Motion.duration(duration,
                Motion.CAT_IMAGEM));
        animator.setInterpolator(MotionCurves.OUT);
        animator.addUpdateListener(animation -> {
            float value = (Float) animation.getAnimatedValue();
            swipeShownX = value;
            swipeTargetX = value;
            setTranslationX(value);
            // um relogio so: atual, previa colada e chrome no
            // mesmo valor/quadro; estilo de entrada pela
            // posicao real, nao pela fracao do animador (pegar
            // entrando e soltar saltava a pose inicial)
            if (enteringDirection != 0) {
                applyIncomingStyle(ViewerSwipePolicy
                        .enteringProgress(value, getWidth()),
                        enteringDirection);
            } else {
                applySwipeStyle(value);
            }
            if (swipeListener != null) {
                swipeListener.onSwipeProgress(value,
                        target != 0f && enteringDirection == 0);
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;
            @Override public void onAnimationEnd(Animator animation) {
                if (swipeAnimator == animator) swipeAnimator = null;
                swipeSettling = false;
                swipeEnteringDirection = 0;
                if (cancelled) return;
                swipeShownX = target;
                swipeTargetX = target;
                setTranslationX(target);
                clearSwipeStyle();
                // sincroniza a prévia com a posição FINAL no
                // mesmo quadro da troca: em 0 ela some (repouso),
                // em +-largura ela esta exatamente no lugar da
                // nova atual e o onSwipePage troca sem salto
                if (swipeListener != null) {
                    swipeListener.onSwipeProgress(target,
                            target != 0f && enteringDirection == 0);
                }
                if (endAction != null) endAction.run();
            }
            @Override public void onAnimationCancel(Animator animation) {
                cancelled = true;
                if (swipeAnimator == animator) swipeAnimator = null;
                swipeSettling = false;
                // cancelado no meio: sincroniza a prévia com a
                // posição real (sem isso ela ficava visível e
                // deslocada atrás da imagem, vazando no letterbox)
                if (swipeListener != null) {
                    swipeListener.onSwipeProgress(getTranslationX(), false);
                }
            }
        });
        animator.start();
    }

    private void cancelSwipeTracking(boolean animateBack) {
        if (!swipeTracking) return;
        swipeTracking = false;
        swipeDx = 0f;
        swipeOriginDx = 0f;
        swipeBaseX = 0f;
        int grabbedEntering = swipeGrabbedEntering;
        swipeGrabbedEntering = 0;
        if (animateBack && getTranslationX() != 0f) {
            animateSwipeTo(0f, ViewerSwipePolicy.returnDurationMs(
                    getTranslationX(), getWidth()), null,
                    grabbedEntering);
        } else {
            swipeShownX = 0f;
            swipeTargetX = 0f;
            setTranslationX(0f);
            if (swipeListener != null) swipeListener.onSwipeProgress(0f, false);
        }
    }

    /** Entrada na transição escolhida (sem prévia já no lugar):
     *  nasce na pose de entrada dela — Fade esmaece no lugar,
     *  Zoom/Íris expandem, Deslize vem do lado — e assenta no
     *  mesmo relógio 1x do deslize. */
    public void animateEnterFrom(int direction) {
        if (direction == 0 || getWidth() == 0) return;
        // nasce colada fora da tela (largura inteira, como a
        // previa do deslize) e entra no mesmo relogio 1x com
        // a vizinha ao lado: antes nascia por fracao da
        // largura sobre o fundo, descolada da paginacao
        setTranslationX(direction * getWidth());
        swipeShownX = getTranslationX();
        swipeTargetX = getTranslationX();
        applyIncomingStyle(0f, direction);
        if (swipeListener != null) {
            swipeListener.onSwipeProgress(getTranslationX(), false);
        }
        animateSwipeTo(0f, Motion.IMAGE_BASE_MS, null, direction);
    }

    public void setContinuous(int mode, float fx, float fy) {
        setContinuous(mode, fx, fy, 0f, 0f);
    }
    public void setContinuous(int mode, float fx, float fy, float cross, float main) {
        fitMode = mode; focusX = fx; focusY = fy;
        pageCross = cross; pageMain = main;
    }
    public void setOnPanListener(Runnable r) { panListener = r; }
    public float translationX() { float[] v=new float[9]; matrix.getValues(v); return v[Matrix.MTRANS_X]; }
    public float translationY() { float[] v=new float[9]; matrix.getValues(v); return v[Matrix.MTRANS_Y]; }
    private void notifyPan() { if (panListener != null) panListener.run(); }
    /** Troca o bitmap mantendo escala/posição visual, só deslocando (avanço contínuo de página). */
    public void keepViewWithShift(float dx, float dy) {
        if (!hasContent() || getWidth() == 0 || getHeight() == 0) { resetZoom(); return; }
        float iw = contentWidth(), ih = contentHeight();
        baseScale = computeBaseScale(iw, ih);
        // inércia do PDF atravessa o avanço de faixa com a velocidade
        // que tinha (inclusive se estava encostada freando na borda
        // da faixa antiga): só desloca o ponto visual, sem relançar
        // nem zerar — era o relançamento/corte que parava a rolagem
        if (inertiaActive) {
            matrix.postTranslate(dx, dy);
            clampTranslation();
            setImageMatrix(matrix);
            fitted = true;
            if (!inertiaFramePosted) {
                inertiaFramePosted = true;
                inertiaLastMs = 0L;
                postOnAnimation(inertiaFrame);
            }
            return;
        }
        // preserva a inércia: captura a velocidade e relança no composto novo,
        // senão a rolagem "morre" a cada avanço de página
        float flingVx = 0f, flingVy = 0f;
        boolean wasFlinging = !scroller.isFinished();
        if (wasFlinging) {
            float vel = scroller.getCurrVelocity();
            float ddx = scroller.getFinalX() - scroller.getStartX();
            float ddy = scroller.getFinalY() - scroller.getStartY();
            float len = (float) Math.hypot(ddx, ddy);
            if (len > 0f && vel > 0f) { flingVx = vel * ddx / len; flingVy = vel * ddy / len; }
        }
        scroller.forceFinished(true);
        matrix.postTranslate(dx, dy);
        clampTranslation();
        setImageMatrix(matrix);
        fitted = true;
        if (wasFlinging && (flingVx != 0f || flingVy != 0f)) {
            float[] v = new float[9]; matrix.getValues(v);
            float iw2 = contentWidth() * v[Matrix.MSCALE_X];
            float ih2 = contentHeight() * v[Matrix.MSCALE_X];
            int minX = (int) Math.min(0, getWidth() - iw2);
            int minY = (int) Math.min(0, getHeight() - ih2);
            scroller.fling((int) v[Matrix.MTRANS_X], (int) v[Matrix.MTRANS_Y],
                    (int) flingVx, (int) flingVy, minX, 0, minY, 0);
            postInvalidateOnAnimation();
        }
    }

    public ZoomImageView(Context context) {
        super(context);
        setScaleType(ImageView.ScaleType.MATRIX);
        scroller = new OverScroller(context);
        gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        if (currentScale() > baseScale * 1.05f) {
                            animateFitToScreen();
                        } else {
                            Matrix target = new Matrix(matrix);
                            target.postScale(2.5f, 2.5f, e.getX(), e.getY());
                            clampTranslation(target);
                            animateMatrixTo(target);
                        }
                        return true;
                    }
                });
    }

    public float currentScale() {
        float[] v = new float[9];
        matrix.getValues(v);
        return v[Matrix.MSCALE_X];
    }

    public boolean isZoomed() {
        return currentScale() > baseScale * 1.05f;
    }

    public float zoomFactor() {
        return baseScale > 0 ? currentScale() / baseScale : 1f;
    }

    private float computeBaseScale(float iw, float ih) {
        if (fitMode == 1) return getWidth() / iw;
        if (fitMode == 2) return getHeight() / ih;
        if (fitMode == 3 && pageCross > 0f && pageMain > 0f) {
            // página inteira: cabe UMA página na tela, mas a faixa
            // continua rolando livre para as vizinhas
            return Math.min(getWidth() / pageCross, getHeight() / pageMain);
        }
        return Math.min(getWidth() / iw, getHeight() / ih);
    }

    private Matrix fitMatrix() {
        Matrix target = new Matrix();
        if (!hasContent() || getWidth() == 0 || getHeight() == 0) return target;
        float iw = contentWidth();
        float ih = contentHeight();
        baseScale = computeBaseScale(iw, ih);
        target.postScale(baseScale, baseScale);
        float tx = fitMode == 2 ? -focusX * baseScale : (getWidth() - iw * baseScale) / 2f;
        float ty = verticalContinuous() ? -focusY * baseScale
                : (getHeight() - ih * baseScale) / 2f;
        target.postTranslate(tx, ty);
        clampTranslation(target);
        return target;
    }

    /** Volta à escala base mantendo o ponto central da tela: sem
     *  encaixar/saltar para o início da página (trava relatada). */
    private Matrix fitMatrixPreservingCenter() {
        Matrix target = new Matrix();
        if (!hasContent() || getWidth() == 0 || getHeight() == 0) return target;
        float iw = contentWidth(), ih = contentHeight();
        float cur = currentScale();
        float[] v = new float[9];
        matrix.getValues(v);
        baseScale = computeBaseScale(iw, ih);
        float centerBitmapX = cur > 0f ? (getWidth() / 2f - v[Matrix.MTRANS_X]) / cur : iw / 2f;
        float centerBitmapY = cur > 0f ? (getHeight() / 2f - v[Matrix.MTRANS_Y]) / cur : ih / 2f;
        target.postScale(baseScale, baseScale);
        target.postTranslate(getWidth() / 2f - centerBitmapX * baseScale,
                getHeight() / 2f - centerBitmapY * baseScale);
        clampTranslation(target);
        return target;
    }

    public void fitToScreen() {
        cancelZoomAnimation();
        if (!hasContent() || getWidth() == 0 || getHeight() == 0) return;
        matrix.set(fitMatrix());
        setImageMatrix(matrix);
    }

    private void animateFitToScreen() {
        if (!hasContent() || getWidth() == 0 || getHeight() == 0) return;
        // sem snap: mantém o ponto que estava no centro da tela
        animateMatrixTo(fitMatrixPreservingCenter());
    }

    private void cancelZoomAnimation() {
        if (zoomAnimator != null) {
            zoomAnimator.cancel();
            zoomAnimator = null;
        }
    }

    /** Zoom do toque duplo deslizando até o alvo, sem salto seco. */
    private void animateMatrixTo(Matrix target) {
        cancelZoomAnimation();
        cancelInertia();
        scroller.forceFinished(true);
        final float[] from = new float[9];
        final float[] to = new float[9];
        matrix.getValues(from);
        target.getValues(to);
        final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        zoomAnimator = animator;
        animator.setDuration(Motion.duration(Motion.IMAGE_ZOOM_BASE_MS,
                Motion.CAT_IMAGEM));
        animator.setInterpolator(MotionCurves.OUT);
        animator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            float[] values = new float[9];
            for (int i = 0; i < 9; i++) {
                values[i] = from[i] + (to[i] - from[i]) * fraction;
            }
            matrix.setValues(values);
            setImageMatrix(matrix);
            notifyPan();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;
            @Override public void onAnimationEnd(Animator animation) {
                if (zoomAnimator == animator) zoomAnimator = null;
                if (cancelled) return; // toque interrompeu: fica onde está
                matrix.set(target);
                setImageMatrix(matrix);
                notifyPan(); // avanço contínuo reavalia após o double-tap
            }
            @Override public void onAnimationCancel(Animator animation) {
                cancelled = true;
                if (zoomAnimator == animator) zoomAnimator = null;
            }
        });
        animator.start();
    }

    /** Mantém a imagem dentro da tela: sem buracos nas bordas. */
    private void clampTranslation() {
        clampTranslation(matrix);
    }

    private void clampTranslation(Matrix target) {
        if (!hasContent()) return;
        float[] v = new float[9];
        target.getValues(v);
        float scale = v[Matrix.MSCALE_X];
        float iw = contentWidth() * scale;
        float ih = contentHeight() * scale;
        float tx = v[Matrix.MTRANS_X], ty = v[Matrix.MTRANS_Y];
        // rolagem livre no PDF contínuo: o eixo da rolagem NÃO
        // centraliza/encaixa a página no meio da tela (era isso que
        // fazia a página "parar encaixada" ao trocar); só limita às
        // bordas do composto. O eixo transversal continua centrado.
        float newTx = fitMode == 2
                ? Math.max(Math.min(0, getWidth() - iw), Math.min(0, tx))
                : iw <= getWidth() ? (getWidth() - iw) / 2f
                : Math.max(getWidth() - iw, Math.min(0, tx));
        float newTy = verticalContinuous()
                ? Math.max(Math.min(0, getHeight() - ih), Math.min(0, ty))
                : ih <= getHeight() ? (getHeight() - ih) / 2f
                : Math.max(getHeight() - ih, Math.min(0, ty));
        if (newTx != tx || newTy != ty) target.postTranslate(newTx - tx, newTy - ty);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!fitted && hasContent() && getWidth() > 0) {
            fitToScreen();
            fitted = true;
        }
    }

    private static float spanOf(MotionEvent e, int i0, int i1) {
        return (float) Math.hypot(e.getX(i1) - e.getX(i0),
                e.getY(i1) - e.getY(i0));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN
                || e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) {
            cancelZoomAnimation();
        }
        // Pinça manual por ID de dedo: determinística em todos os
        // modos. Máquina de estados: entra com 2 dedos, re-baselineia
        // quando um dedo troca (3º dedo, dedo que sai e volta) sem
        // encerrar a pinça, e só sai quando resta menos de 2 dedos
        // ou o sistema cancela. Cada movimento avisa o ouvinte: sem
        // isso a camada de detalhe do PDF ficava congelada sobre a
        // página (imagem "travada", só o fundo diminuía) e sumia de
        // corte seco ao soltar.
        if (e.getPointerCount() >= 2
                && e.getActionMasked() != MotionEvent.ACTION_CANCEL) {
            cancelSwipeTracking(true); // pinça cancela o deslize de página
            int action = e.getActionMasked();
            boolean trackedPresent = pinching
                    && e.findPointerIndex(pinchId0) >= 0
                    && e.findPointerIndex(pinchId1) >= 0;
            if (!pinching || !trackedPresent) {
                // (re)começo: os dois primeiros dedos mandam; o resto
                // é ignorado até um deles sair. 3o dedo descendo NAO
                // re-baselineia nem encerra a pinca em curso.
                pinchId0 = e.getPointerId(0);
                pinchId1 = e.getPointerId(1);
                int i0 = e.findPointerIndex(pinchId0);
                int i1 = e.findPointerIndex(pinchId1);
                lastSpan = spanOf(e, i0, i1);
                lastFocusX = (e.getX(i0) + e.getX(i1)) / 2f;
                lastFocusY = (e.getY(i0) + e.getY(i1)) / 2f;
                pinching = true; pinchedThisGesture = true; dragging = false;
                cancelInertia(); // pinça assume: inércia para na hora
                scroller.forceFinished(true);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            } else if (action == MotionEvent.ACTION_POINTER_UP) {
                int upId = e.getPointerId(e.getActionIndex());
                if (upId == pinchId0 || upId == pinchId1) {
                    // um dedo da pinça saiu mas restam 2+: o dedo que
                    // sobrou pareia com o próximo e a referência é
                    // refeita — a pinça continua, sem salto nem fim
                    int keepId = upId == pinchId0 ? pinchId1 : pinchId0;
                    int otherId = -1;
                    for (int i = 0; i < e.getPointerCount(); i++) {
                        int id = e.getPointerId(i);
                        if (id != upId && id != keepId) { otherId = id; break; }
                    }
                    if (otherId >= 0) {
                        pinchId0 = keepId; pinchId1 = otherId;
                        int i0 = e.findPointerIndex(pinchId0);
                        int i1 = e.findPointerIndex(pinchId1);
                        lastSpan = spanOf(e, i0, i1);
                        lastFocusX = (e.getX(i0) + e.getX(i1)) / 2f;
                        lastFocusY = (e.getY(i0) + e.getY(i1)) / 2f;
                    }
                }
                // dedo fora da pinça saindo: nada muda
            } else if (action == MotionEvent.ACTION_MOVE) {
                int i0 = e.findPointerIndex(pinchId0);
                int i1 = e.findPointerIndex(pinchId1);
                if (i0 < 0 || i1 < 0) {
                    // IDs sumiram sem POINTER_UP (cancelamento parcial
                    // do sistema): re-baselineia com os dedos atuais
                    pinchId0 = e.getPointerId(0);
                    pinchId1 = e.getPointerId(1);
                    i0 = 0; i1 = 1;
                    lastSpan = spanOf(e, i0, i1);
                    lastFocusX = (e.getX(i0) + e.getX(i1)) / 2f;
                    lastFocusY = (e.getY(i0) + e.getY(i1)) / 2f;
                } else {
                    float span = spanOf(e, i0, i1);
                    float fx = (e.getX(i0) + e.getX(i1)) / 2f;
                    float fy = (e.getY(i0) + e.getY(i1)) / 2f;
                    if (baseScale <= 0f || !hasContent()) fitToScreen();
                    float factor = PinchZoom.factor(lastSpan, span,
                            currentScale(), baseScale, baseScale * 8f);
                    if (factor != 1f || fx != lastFocusX || fy != lastFocusY) {
                        matrix.postScale(factor, factor, fx, fy);
                        matrix.postTranslate(fx - lastFocusX, fy - lastFocusY);
                        clampTranslation();
                        setImageMatrix(matrix);
                        invalidate();
                        // detalhe do PDF acompanha a geometria neste
                        // mesmo quadro; avanço de faixa continua
                        // bloqueado enquanto pinching (isPinching)
                        notifyPan();
                    }
                    // referência sempre do movimento anterior: bater
                    // no limite e inverter responde na hora, nos dois
                    // sentidos, sem "gastar" o gesto
                    lastSpan = span; lastFocusX = fx; lastFocusY = fy;
                }
            }
            addVelocityMovement(e);
            return true;
        }
        if (pinching) {
            // restou menos de 2 dedos (ou ACTION_CANCEL): a pinça
            // acabou. O dedo que sobrou continua o arraste de onde
            // está — referência refeita nele, sem eixo travado velho
            // nem origem de deslize antiga (era o arraste que não
            // pegava / saltava depois de pinçar).
            pinching = false; lastSpan = 0f; pinchId0 = -1; pinchId1 = -1;
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                dragging = false;
                cancelSwipeTracking(true);
                if (velocity != null) { velocity.recycle(); velocity = null; }
                notifyPan();
                return true;
            }
            int idx = e.getActionMasked() == MotionEvent.ACTION_POINTER_UP
                    ? (e.getActionIndex() == 0 ? 1 : 0) : 0;
            if (idx < e.getPointerCount()) {
                lastX = e.getX(idx); lastY = e.getY(idx);
                swipeDownRawX = e.getRawX(); swipeDownRawY = e.getRawY();
            }
            swipeDx = 0f; swipeOriginDx = 0f; panAxisLock = 0;
            dragging = true;
            if (velocity != null) { velocity.recycle(); velocity = null; }
            notifyPan(); // só agora o avanço contínuo pode reavaliar
            if (e.getActionMasked() == MotionEvent.ACTION_POINTER_UP) {
                return true; // o gesto continua com o dedo restante
            }
        }
        // gesto que pinçou nunca alimenta o detector de toque duplo:
        // DOWN+UP de uma pinça contava como toque e a pinça seguinte
        // virava "toque duplo", voltando ao tamanho original sozinha
        // deslize ja reconhecido: detector de toque duplo nao
        // recebe os MOVE (trabalho e long-press no meio do hold)
        if (!pinchedThisGesture && !(swipeTracking
                && e.getActionMasked() == MotionEvent.ACTION_MOVE)) {
            gestureDetector.onTouchEvent(e);
        }
        addVelocityMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelInertia(); // toque segura a página onde está
                scroller.forceFinished(true);
                // pegar no meio do assentamento: o dedo assume
                // a imagem onde ela esta, sem esperar assentar
                interruptSwipeSettling();
                pinchedThisGesture = false;
                pinchId0 = -1; pinchId1 = -1; lastSpan = 0f;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                lastX = e.getX();
                lastY = e.getY();
                swipeDownRawX = e.getRawX();
                swipeDownRawY = e.getRawY();
                swipeDx = 0f;
                swipeOriginDx = 0f;
                swipePointerId = e.getPointerId(0);
                // ja deslocada (pegou assentando): o deslize
                // continua valendo desde o primeiro movimento
                swipeTracking = swipeEnabled() && swipeBaseX != 0f;
                panAxisLock = 0;
                swipeShownX = getTranslationX();
                swipeTargetX = swipeShownX;
                dragging = true;
                break;
            case MotionEvent.ACTION_MOVE:
                if (dragging && e.getPointerCount() == 1 && !pinching) {
                    // total em coordenadas cruas: imune a
                    // translacao da propria vista (local
                    // realimentava e tremia ao segurar)
                    float totalDx = e.getRawX() - swipeDownRawX;
                    float totalDy = e.getRawY() - swipeDownRawY;
                    if (!swipeTracking && swipeEnabled() && !pinchedThisGesture
                            && !swipeSettling) {
                        float recognition = ViewerSwipePolicy.recognitionPx(
                                touchSlop(), density());
                        // reconhecimento cedo e diagonal claro pega:
                        // esperar o slop inteiro + 1,2x o vertical
                        // fazia o gesto parecer tardio/nao pegar
                        if (ViewerSwipePolicy.isHorizontalIntent(
                                totalDx, totalDy, recognition)) {
                            swipeTracking = true;
                            swipeOriginDx = Math.signum(totalDx)
                                    * recognition;
                            if (getParent() != null) {
                                getParent().requestDisallowInterceptTouchEvent(true);
                            }
                        }
                    }
                    if (swipeTracking) {
                        // 1:1 com o dedo, aplicado neste evento:
                        // sem suavizacao nem espera de quadro;
                        // nas pontas ha resistencia elastica
                        swipeDx = totalDx;
                        float effectiveDx = ViewerSwipePolicy.dragOffset(
                                totalDx, swipeOriginDx, swipeBaseX);
                        int direction = effectiveDx < 0 ? 1 : -1;
                        float offset = swipeListener.canSwipe(direction)
                                ? effectiveDx
                                : swipeBaseX + (effectiveDx - swipeBaseX)
                                        * 0.35f;
                        // segurar parado: ruido sub-pixel nao
                        // reaplica nem redesenha; passar do
                        // limiar aplica o total acumulado (1:1)
                        if (ViewerSwipePolicy.shouldApplyOffset(
                                swipeShownX, offset)) {
                            applySwipeOffset(offset);
                        }
                    } else if (!swipeSettling && !swipeEnabled()) {
                        float dx = e.getX() - lastX;
                        float dy = e.getY() - lastY;
                        // leitura contínua sem zoom: só o eixo da
                        // rolagem se move (nada de deslizar de lado
                        // lendo na vertical e vice-versa). Com zoom,
                        // trava no eixo dominante do gesto.
                        if (fitMode != 0 && !isZoomed()) {
                            if (verticalContinuous()) dx = 0f; else dy = 0f;
                        } else if (fitMode != 0) {
                            if (panAxisLock == 0) {
                                int slop = touchSlop();
                                if (Math.abs(totalDx) > slop || Math.abs(totalDy) > slop) {
                                    panAxisLock = Math.abs(totalDx) >= Math.abs(totalDy) ? 1 : 2;
                                }
                            }
                            if (panAxisLock == 1) dy = 0f;
                            else if (panAxisLock == 2) dx = 0f;
                        }
                        // 1:1 com o dedo, sem suavização que atrasa
                        matrix.postTranslate(dx, dy);
                        clampTranslation();
                        setImageMatrix(matrix);
                        notifyPan();
                    }
                }
                lastX = e.getX();
                lastY = e.getY();
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                dragging = false;
                break;
            case MotionEvent.ACTION_POINTER_UP:
                // dedo restante continua de onde está, sem salto
                int idx = e.getActionIndex() == 0 ? 1 : 0;
                if (idx < e.getPointerCount()) {
                    lastX = e.getX(idx);
                    lastY = e.getY(idx);
                }
                dragging = true;
                break;
            case MotionEvent.ACTION_CANCEL:
                // cancelar não é soltar: sem fling; deslize volta ao lugar
                dragging = false;
                cancelSwipeTracking(true);
                if (velocity != null) { velocity.recycle(); velocity = null; }
                break;
            case MotionEvent.ACTION_UP:
                dragging = false;
                if (swipeTracking) {
                    swipeTracking = false;
                    velocity.computeCurrentVelocity(1000,
                            ViewConfiguration.get(getContext())
                                    .getScaledMaximumFlingVelocity());
                    float vx = swipePointerId >= 0
                            ? velocity.getXVelocity(swipePointerId)
                            : velocity.getXVelocity();
                    float effectiveDx = getTranslationX();
                    // pegou a imagem ainda entrando: o deslocamento
                    // da entrada nao conta como deslize; so o que
                    // o dedo andou a partir da pegada decide
                    float decisionDx = swipeGrabbedEntering != 0
                            ? effectiveDx - swipeBaseX : effectiveDx;
                    int direction = decisionDx < 0 ? 1 : -1;
                    boolean commit = ViewerSwipePolicy.shouldCommit(
                            decisionDx, vx, getWidth(), density());
                    int grabbedEntering = swipeGrabbedEntering;
                    swipeGrabbedEntering = 0;
                    swipeBaseX = 0f;
                    if (commit && swipeListener.canSwipe(direction)) {
                        // assenta saindo no tempo do que falta e
                        // da velocidade, nao 660ms sempre; se
                        // pegou entrando, o estilo de entrada
                        // desfaz pela posicao, sem salto p/ opaco
                        final int dir = direction;
                        animateSwipeTo(-dir * getWidth(),
                                ViewerSwipePolicy.exitDurationMs(
                                        effectiveDx, vx, getWidth()),
                                () -> swipeListener.onSwipePage(dir),
                                grabbedEntering);
                    } else if (grabbedEntering != 0) {
                        // solta a entrada pegada: ela termina de
                        // entrar, no estilo de entrada
                        animateSwipeTo(0f,
                                ViewerSwipePolicy.returnDurationMs(
                                        effectiveDx, getWidth()), null,
                                grabbedEntering);
                    } else {
                        // deslize curto: volta no tempo do que saiu
                        animateSwipeTo(0f,
                                ViewerSwipePolicy.returnDurationMs(
                                        effectiveDx, getWidth()), null);
                    }
                    swipeDx = 0f;
                    swipeOriginDx = 0f;
                    swipePointerId = -1;
                } else if (currentScale() < baseScale) {
                    // sem encaixe: assenta na escala base onde está
                    matrix.set(fitMatrixPreservingCenter());
                    setImageMatrix(matrix);
                    notifyPan();
                } else if (!pinchedThisGesture && (isZoomed() || fitMode != 0)) {
                    velocity.computeCurrentVelocity(1000);
                    float vx = velocity.getXVelocity(), vy = velocity.getYVelocity();
                    float[] v = new float[9];
                    matrix.getValues(v);
                    float iw = contentWidth() * v[Matrix.MSCALE_X];
                    float ih = contentHeight() * v[Matrix.MSCALE_X];
                    // inércia só no eixo da rolagem (sem zoom) ou no
                    // eixo travado do gesto (com zoom)
                    if (fitMode != 0 && !isZoomed()) {
                        if (verticalContinuous()) vx = 0f; else vy = 0f;
                    } else if (panAxisLock == 1) vy = 0f;
                    else if (panAxisLock == 2) vx = 0f;
                    if (fitMode != 0) {
                        // PDF: inércia com desaceleração gradual até
                        // pousar suavemente (FlingPhysics), em todos
                        // os modos de leitura; eixo sem rolagem não
                        // ganha velocidade e a borda do livro pousa
                        // em curva, sem bater nem encaixar página
                        int minFling = ViewConfiguration.get(getContext())
                                .getScaledMinimumFlingVelocity();
                        if (iw <= getWidth()) vx = 0f;
                        if (ih <= getHeight()) vy = 0f;
                        if (Math.hypot(vx, vy) >= minFling) {
                            startInertia(vx, vy);
                        }
                    } else {
                        int minX = (int) Math.min(0, getWidth() - iw);
                        int minY = (int) Math.min(0, getHeight() - ih);
                        scroller.fling((int) v[Matrix.MTRANS_X], (int) v[Matrix.MTRANS_Y],
                                (int) vx, (int) vy, minX, 0, minY, 0);
                        postInvalidateOnAnimation();
                    }
                }
                if (pinchedThisGesture) notifyPan();
                if (velocity != null) {
                    velocity.recycle();
                    velocity = null;
                }
                break;
        }
        return true;
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            float[] v = new float[9];
            matrix.getValues(v);
            matrix.postTranslate(scroller.getCurrX() - v[Matrix.MTRANS_X],
                    scroller.getCurrY() - v[Matrix.MTRANS_Y]);
            clampTranslation();
            setImageMatrix(matrix);
            notifyPan();
            postInvalidateOnAnimation();
        }
    }

    /** Fecha/desanexa: nenhum animador/velocity sobrevive para
     *  disparar troca de pagina depois do fechamento. */
    public void cancelAllAnimations() {
        cancelInertia();
        cancelZoomAnimation();
        if (swipeAnimator != null) {
            swipeAnimator.cancel();
            swipeAnimator = null;
        }
        swipeTracking = false;
        swipeSettling = false;
        scroller.forceFinished(true);
        if (velocity != null) {
            velocity.recycle();
            velocity = null;
        }
        animate().cancel();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAllAnimations();
        super.onDetachedFromWindow();
    }

    public void resetZoom() {
        cancelZoomAnimation();
        cancelInertia();
        if (swipeAnimator != null) swipeAnimator.cancel();
        swipeTracking = false;
        swipeSettling = false;
        pinching = false; pinchedThisGesture = false;
        pinchId0 = -1; pinchId1 = -1; lastSpan = 0f;
        swipeDx = 0f;
        swipeOriginDx = 0f;
        swipeBaseX = 0f;
        swipeEnteringDirection = 0;
        swipeGrabbedEntering = 0;
        swipePointerId = -1;
        swipeShownX = 0f;
        swipeTargetX = 0f;
        setTranslationX(0f);
        clearSwipeStyle();
        // reset também esconde as prévias: zerar a translação sem
        // avisar deixava a prévia congelada atrás da imagem
        if (swipeListener != null) swipeListener.onSwipeProgress(0f, false);
        fitted = false;
        if (getWidth() > 0 && hasContent()) {
            fitToScreen();
            fitted = true;
        }
    }

    public void m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(final float f) {
        if (f <= 1.01f || !hasContent()) return;
        if (getWidth() == 0 || getHeight() == 0) {
            post(() -> m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(f));
            return;
        }
        if (!fitted) {
            fitToScreen();
            fitted = true;
        }
        float min = Math.min(f, 6f);
        matrix.postScale(min, min, getWidth() / 2f, getHeight() / 2f);
        clampTranslation();
        setImageMatrix(matrix);
    }
}
