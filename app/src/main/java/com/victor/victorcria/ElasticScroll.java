package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;

/**
 * Overscroll elástico sutil, estilo WhatsApp: ao chegar no fim da rolagem
 * (para baixo, para cima e para os lados), o conteúdo dá um puxãozinho
 * acompanhando o dedo, com resistência progressiva, e retorna num único
 * assentamento suave ao soltar — sem tremulação e sem repique de arremesso
 * (o repique redisparava durante o fling e brigava com o retorno).
 *
 * Só entra nas listas/grades roláveis (ScrollView, HorizontalScrollView e
 * GridView). Prancheta, PDF, sites e visualizador de imagens não usam
 * estas classes, então os gestos deles ficam intactos.
 */
final class Elastic {
    private Elastic() {
    }

    /** Ultimo instante em que alguma rolagem do app se moveu.
     *  Animacoes decorativas (previa viva da Loja) pausam o
     *  redesenho enquanto o dedo/fling rola: o quadro vai todo
     *  para a rolagem, sem disputar com a simulacao ao lado. */
    static volatile long lastScrollAt;

    static void markScrolling() {
        lastScrollAt = android.os.SystemClock.uptimeMillis();
    }

    static boolean scrollingRecently(long windowMs) {
        return android.os.SystemClock.uptimeMillis()
                - lastScrollAt < windowMs;
    }

    /** Esmaecimento em transparencia REAL do conteudo sob barra
     *  fixa (cabecalho da pasta aberta, busca, titulo do feed):
     *  a faixa do topo e redesenhada numa camada so dela e
     *  apagada com gradiente DST_OUT, revelando o fundo da tela
     *  atras. O veu de cor unica anterior nao casava com o
     *  gradiente/foto do fundo e virava faixa escura com emenda
     *  dura logo abaixo do cabecalho (video da pasta aberta).
     *  So a faixa entra em camada (nunca a tela inteira, que era
     *  o custo do fading edge nativo), e o resto do conteudo
     *  desenha uma vez so, recortado abaixo da faixa. */
    static final class AlphaFade {
        private final Paint paint = new Paint();
        private final Matrix matrix = new Matrix();
        private LinearGradient shader;
        private long key = Long.MIN_VALUE;

        AlphaFade() {
            paint.setXfermode(
                    new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        }

        private LinearGradient gradient(int fadePx, boolean horizontal,
                boolean reverse) {
            long k = fadePx * 4L + (horizontal ? 2 : 0)
                    + (reverse ? 1 : 0);
            if (k != key || shader == null) {
                key = k;
                int stops = 9;
                int[] colors = new int[stops];
                for (int i = 0; i < stops; i++) {
                    float t = i / (float) (stops - 1);
                    int a = FrostedGlass.contentFadeAlpha(
                            reverse ? 1f - t : t);
                    colors[i] = a << 24;
                }
                shader = horizontal
                        ? new LinearGradient(0, 0, fadePx, 0,
                                colors, null, Shader.TileMode.CLAMP)
                        : new LinearGradient(0, 0, 0, fadePx,
                                colors, null, Shader.TileMode.CLAMP);
            }
            return shader;
        }

        /** Apaga a faixa [top, top+fadePx) da camada atual. */
        void eraseTop(Canvas canvas, int width, int top, int fadePx) {
            LinearGradient g = gradient(fadePx, false, false);
            matrix.setTranslate(0, top);
            g.setLocalMatrix(matrix);
            paint.setShader(g);
            canvas.drawRect(0, top, width, top + fadePx, paint);
            paint.setShader(null);
        }

        /** Apaga a faixa lateral [left, left+fadePx). */
        void eraseSide(Canvas canvas, int height, int left,
                int fadePx, boolean leftSide) {
            LinearGradient g = gradient(fadePx, true, !leftSide);
            matrix.setTranslate(left, 0);
            g.setLocalMatrix(matrix);
            paint.setShader(g);
            canvas.drawRect(left, 0, left + fadePx, height, paint);
            paint.setShader(null);
        }
    }

    /** Puxão máximo visual (px): sutil, nunca passa disso por mais que puxe. */
    static float maxPull(View host) {
        return 58f * host.getResources().getDisplayMetrics().density;
    }

    /** Resistência progressiva: no começo acompanha o dedo, depois endurece. */
    static float resist(float raw, float max) {
        float a = Math.abs(raw);
        return Math.signum(raw) * (max * a) / (a + max);
    }

    /** Inverso de resist(), para retomar um retorno elástico no meio. */
    static float inverseResist(float shown, float max) {
        float a = Math.min(Math.abs(shown), max * 0.95f);
        return Math.signum(shown) * (max * a) / (max - a);
    }

    /**
     * Retorno elástico: um único assentamento suave, passando só um
     * pouquinho do ponto. Overshoot baixo e duração curta para não
     * oscilar nem tremular ao soltar.
     */
    static void rebound(View target, boolean vertical) {
        float from = vertical ? target.getTranslationY() : target.getTranslationX();
        if (Math.abs(from) < 0.5f) {
            target.animate().cancel();
            if (vertical) target.setTranslationY(0f);
            else target.setTranslationX(0f);
            return;
        }
        long duration = Motion.duration(560L);
        target.animate().cancel();
        if (vertical) {
            target.animate().translationY(0f)
                    .setDuration(duration)
                    .setInterpolator(MotionCurves.ELASTIC)
                    .start();
        } else {
            target.animate().translationX(0f)
                    .setDuration(duration)
                    .setInterpolator(MotionCurves.ELASTIC)
                    .start();
        }
    }
}

/**
 * Cérebro do gesto, compartilhado pelas três views roláveis.
 *
 * Enquanto o conteúdo está "puxado" para além da borda, o evento entregue
 * à rolagem nativa é deslocado de volta (finger - raw): a rolagem enxerga o
 * dedo parado no ponto da borda, então ela não rola junto com o puxão nem
 * dispara fling ao soltar puxado. Isso vale também para o UP/CANCEL: se ele
 * chegasse sem deslocamento, o rastreador de velocidade nativo veria um
 * salto de `raw` px num instante e dispararia um fling forte brigando com
 * o retorno elástico (a tremulação ao soltar).
 */
final class ElasticTracker {
    static final int MODE_VERTICAL_CHILD = 0;
    static final int MODE_HORIZONTAL_CHILD = 1;
    static final int MODE_VERTICAL_GRID = 2;

    private final int mode;
    private float downX;
    private float downY;
    private float lastX;
    private float lastY;
    private float raw;          // px puxados além da borda (com sinal)
    private boolean engaged;    // puxão ativo neste toque
    private long lastMoveTime = -1L;
    // Deslocamento a manter nos eventos depois que o puxão é encerrado no
    // meio do gesto (segundo dedo), para a rolagem nativa não ver salto.
    private float frozenShift;
    // O mesmo UP passa pela interceptação e pelo toque direto: a segunda
    // passagem precisa do mesmo deslocamento, sem reiniciar o retorno.
    private float releasedRaw;
    private long releasedTime = -1L;
    private float lastShown = Float.NaN;
    private float lastMoveRawX;
    private float lastMoveRawY;
    // Um único dono do puxão por gesto: sem isso, uma rolagem horizontal
    // de chips dentro de uma página vertical (ou vice-versa) engatava os
    // dois trackers ao mesmo tempo e os dois deslocamentos brigavam.
    private static ElasticTracker activeOwner;

    ElasticTracker(int mode) {
        this.mode = mode;
    }

    private boolean vertical() {
        return mode != MODE_HORIZONTAL_CHILD;
    }

    /**
     * Quem se move visualmente. Na grade é a própria grade (todas as
     * células juntas, constantes): animar célula por célula tremulava
     * quando uma célula era reciclada no meio do retorno.
     */
    private View targetOf(View host) {
        if (mode == MODE_VERTICAL_GRID) return host;
        if (host instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) host;
            if (group.getChildCount() > 0) return group.getChildAt(0);
        }
        return null;
    }

    private float currentShown(View host) {
        View target = targetOf(host);
        if (target == null) return 0f;
        return vertical() ? target.getTranslationY() : target.getTranslationX();
    }

    private void applyShown(View host, float shown) {
        View target = targetOf(host);
        if (target == null) return;
        // Segurando parado, micro-variações do dedo não reaplicam o mesmo
        // deslocamento: conteúdo estável, sem tremulação.
        if (!Float.isNaN(lastShown) && Math.abs(shown - lastShown) < 0.05f
                && Math.abs(currentShown(host) - shown) < 0.05f) return;
        lastShown = shown;
        target.animate().cancel();
        if (vertical()) target.setTranslationY(shown);
        else target.setTranslationX(shown);
    }

    private void rebound(View host) {
        lastShown = Float.NaN;
        View target = targetOf(host);
        if (target != null) Elastic.rebound(target, vertical());
    }

    private void releaseOwner() {
        if (activeOwner == this) activeOwner = null;
    }

    private boolean canScroll(View host, int direction) {
        return vertical()
                ? host.canScrollVertically(direction)
                : host.canScrollHorizontally(direction);
    }

    /**
     * Observa o toque (interceptação e toque direto). Retorna o
     * deslocamento atual para a view deslocar o evento entregue à
     * rolagem nativa — inclusive no UP/CANCEL que encerra o puxão.
     */
    float observe(MotionEvent event, View host) {
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                engaged = false;
                frozenShift = 0f;
                lastShown = Float.NaN;
                // Coordenadas cruas da tela: imunes ao deslocamento visual
                // do conteúdo (coordenada local realimentaria o puxão).
                downX = lastX = event.getRawX();
                downY = lastY = event.getRawY();
                lastMoveTime = -1L;
                // Se pegou o conteúdo ainda voltando do puxão anterior,
                // congela o retorno onde está e retoma dali: sem a
                // animação continuar por baixo do dedo parado e depois
                // saltar de volta no primeiro MOVE.
                float shown = currentShown(host);
                if (Math.abs(shown) > 0.5f) {
                    applyShown(host, shown);
                    raw = Elastic.inverseResist(shown, Elastic.maxPull(host));
                    engaged = true;
                    activeOwner = this;
                } else {
                    raw = 0f;
                }
                break;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                // Segundo dedo (pinça etc.): o puxão não é mais do gesto.
                // Retorna suave e mantém o deslocamento congelado até o
                // fim do gesto, para a rolagem nativa não ver salto.
                if (raw != 0f) {
                    rebound(host);
                    frozenShift = raw;
                }
                raw = 0f;
                engaged = false;
                releaseOwner();
                return frozenShift;
            }
            case MotionEvent.ACTION_MOVE: {
                if (event.getPointerCount() > 1) return frozenShift;
                // O mesmo MOVE pode passar pela interceptação e pelo toque
                // direto; conta uma vez só (mesmo instante E mesma posição:
                // dois MOVEs reais no mesmo milissegundo não são duplicata).
                float x = event.getRawX();
                float y = event.getRawY();
                if (event.getEventTime() == lastMoveTime
                        && x == lastMoveRawX && y == lastMoveRawY) return raw;
                lastMoveTime = event.getEventTime();
                lastMoveRawX = x;
                lastMoveRawY = y;
                float delta = vertical() ? (y - lastY) : (x - lastX);
                lastX = x;
                lastY = y;
                if (raw != 0f) {
                    float next = raw + delta;
                    // Desfez o puxão e passou do ponto: zera e a rolagem
                    // nativa assume o restante do movimento.
                    if ((raw > 0f && next <= 0f) || (raw < 0f && next >= 0f)) {
                        raw = 0f;
                        engaged = false;
                        releaseOwner();
                        applyShown(host, 0f);
                    } else {
                        raw = next;
                        applyShown(host, Elastic.resist(raw, Elastic.maxPull(host)));
                    }
                } else if (!engaged) {
                    // Só engata com o gesto na direção da rolagem (um deslize
                    // horizontal sobre chips não puxa a página na vertical,
                    // arrastar um slider idem) e já encostado na borda.
                    float totalMain = vertical() ? (y - downY) : (x - downX);
                    float totalCross = vertical() ? (x - downX) : (y - downY);
                    boolean dominant = Math.abs(totalMain) > Math.abs(totalCross) * 1.15f;
                    boolean atStart = !canScroll(host, -1);
                    boolean atEnd = !canScroll(host, 1);
                    // Só engata depois do limiar de arrasto (a rolagem
                    // nativa já assumiu o gesto e parou qualquer fling) e
                    // se nenhum outro tracker já é dono deste gesto.
                    int slop = ViewConfiguration.get(host.getContext())
                            .getScaledTouchSlop();
                    if (dominant && Math.abs(totalMain) > slop
                            && (activeOwner == null || activeOwner == this)
                            && ((atStart && delta > 0f) || (atEnd && delta < 0f))) {
                        engaged = true;
                        activeOwner = this;
                        // Semeia só com o movimento atual: quem rolou até a
                        // borda no mesmo gesto não salta para o puxão máximo.
                        raw = delta;
                        applyShown(host, Elastic.resist(raw, Elastic.maxPull(host)));
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (event.getEventTime() == releasedTime) return releasedRaw;
                releasedTime = event.getEventTime();
                releasedRaw = raw != 0f ? raw : frozenShift;
                if (raw != 0f) rebound(host);
                raw = 0f;
                engaged = false;
                releaseOwner();
                // Devolve o deslocamento do puxão para o UP também ser
                // deslocado: sem isso, fling nativo + retorno = tremulação.
                return releasedRaw;
            }
            default:
                break;
        }
        return raw;
    }
}

class ElasticScrollView extends ScrollView {
    private boolean contentTouching;
    private long lastContentTouchMs;
    private final ElasticTracker tracker = new ElasticTracker(ElasticTracker.MODE_VERTICAL_CHILD);
    private final Elastic.AlphaFade topFade = new Elastic.AlphaFade();
    private int topFadePx;

    /** Esmaecimento do topo sob barra fixa, sem fading edge. */
    void setTopFadePx(int px) { topFadePx = Math.max(0, px); }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        Elastic.markScrolling();
        // rodape VICTOR 001 oculta/retorna pela rolagem:
        // so pelo movimento do dedo/embalo, nunca pela
        // restauracao de posicao ao voltar a aba
        if ((contentTouching || System.currentTimeMillis()
                        - lastContentTouchMs < 1200L)
                && getContext() instanceof MainActivity) {
            WaveMenuBar.onContentScroll(
                    (MainActivity) getContext(), t - oldt);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int fadePx = Math.min(topFadePx, getHeight());
        if (fadePx <= 0 || getScrollY() <= 0) {
            super.dispatchDraw(canvas);
            return;
        }
        // canvas ja vem transladado por -scrollY: o topo da
        // viewport mora em y=scrollY nas coordenadas daqui.
        // Abaixo da faixa desenha uma vez; a faixa vai numa
        // camada so dela e some em transparencia real sob a
        // barra fixa, sem emenda dura.
        int top = getScrollY();
        int save = canvas.save();
        canvas.clipRect(0, top + fadePx, getWidth(),
                top + getHeight());
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
        save = canvas.saveLayer(0, top, getWidth(), top + fadePx,
                null);
        canvas.clipRect(0, top, getWidth(), top + fadePx);
        super.dispatchDraw(canvas);
        topFade.eraseTop(canvas, getWidth(), top, fadePx);
        canvas.restoreToCount(save);
    }

    ElasticScrollView(Context context) {
        super(context);
        setOverScrollMode(OVER_SCROLL_NEVER);
    }
    // Trava de restauração: enquanto a vista nasce invisível até
    // assentar na posição exata, um toque revela e cancela a
    // restauração (consumindo esse toque, para não clicar às cegas
    // num item que o usuário ainda não viu).
    private Runnable restoreGateCallback;
    private boolean restoreGateTouchActive;

    void setRestoreGate(Runnable callback) {
        this.restoreGateCallback = callback;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int act = event.getActionMasked();
        contentTouching = act != MotionEvent.ACTION_UP
                && act != MotionEvent.ACTION_CANCEL;
        lastContentTouchMs = System.currentTimeMillis();
        if (restoreGateCallback != null) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                Runnable cb = restoreGateCallback;
                restoreGateCallback = null;
                restoreGateTouchActive = true;
                cb.run();
                return true;
            }
            if (restoreGateTouchActive) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    restoreGateTouchActive = false;
                }
                return true;
            }
        } else if (restoreGateTouchActive) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                restoreGateTouchActive = false;
            }
            return true;
        }
        return super.dispatchTouchEvent(event);
    }


    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        tracker.observe(event, this);
        return super.onInterceptTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float raw = tracker.observe(event, this);
        if (raw == 0f) return super.onTouchEvent(event);
        MotionEvent shifted = MotionEvent.obtain(event);
        shifted.setLocation(event.getX(), event.getY() - raw);
        boolean handled = super.onTouchEvent(shifted);
        shifted.recycle();
        return handled;
    }
}

class ElasticHorizontalScrollView extends HorizontalScrollView {
    private final ElasticTracker tracker = new ElasticTracker(ElasticTracker.MODE_HORIZONTAL_CHILD);
    private final Elastic.AlphaFade sideFade = new Elastic.AlphaFade();
    private int sideFadePx;

    /** Esmaecimento das bordas laterais, sem fading edge. */
    void setSideFadePx(int px) { sideFadePx = Math.max(0, px); }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        Elastic.markScrolling();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int fadePx = Math.min(sideFadePx, getWidth() / 2);
        boolean left = fadePx > 0 && getScrollX() > 0;
        boolean right = fadePx > 0 && canScrollHorizontally(1);
        if (!left && !right) {
            super.dispatchDraw(canvas);
            return;
        }
        // canvas transladado por -scrollX: a viewport mora em
        // x=scrollX; bordas somem em transparencia real
        int x0 = getScrollX();
        int save = canvas.save();
        canvas.clipRect(x0 + (left ? fadePx : 0), 0,
                x0 + getWidth() - (right ? fadePx : 0), getHeight());
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
        if (left) {
            save = canvas.saveLayer(x0, 0, x0 + fadePx, getHeight(),
                    null);
            canvas.clipRect(x0, 0, x0 + fadePx, getHeight());
            super.dispatchDraw(canvas);
            sideFade.eraseSide(canvas, getHeight(), x0, fadePx, true);
            canvas.restoreToCount(save);
        }
        if (right) {
            int rx = x0 + getWidth() - fadePx;
            save = canvas.saveLayer(rx, 0, rx + fadePx, getHeight(),
                    null);
            canvas.clipRect(rx, 0, rx + fadePx, getHeight());
            super.dispatchDraw(canvas);
            sideFade.eraseSide(canvas, getHeight(), rx, fadePx,
                    false);
            canvas.restoreToCount(save);
        }
    }

    ElasticHorizontalScrollView(Context context) {
        super(context);
        setOverScrollMode(OVER_SCROLL_NEVER);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        tracker.observe(event, this);
        return super.onInterceptTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float raw = tracker.observe(event, this);
        if (raw == 0f) return super.onTouchEvent(event);
        MotionEvent shifted = MotionEvent.obtain(event);
        shifted.setLocation(event.getX() - raw, event.getY());
        boolean handled = super.onTouchEvent(shifted);
        shifted.recycle();
        return handled;
    }
}

class ElasticGridView extends GridView {
    private boolean contentTouching;
    private long lastContentTouchMs;
    private final ElasticTracker tracker = new ElasticTracker(ElasticTracker.MODE_VERTICAL_GRID);
    private final Elastic.AlphaFade topFade = new Elastic.AlphaFade();
    private int topFadePx;
    private long lastGridPos = Long.MIN_VALUE;
    private int lastGridScrollPx = Integer.MIN_VALUE;

    /** Esmaecimento do topo sob barra fixa, sem fading edge. */
    void setTopFadePx(int px) { topFadePx = Math.max(0, px); }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int fadePx = Math.min(topFadePx, getHeight());
        boolean scrolled = fadePx > 0 && getChildCount() > 0
                && (getFirstVisiblePosition() > 0
                        || getChildAt(0).getTop() < getPaddingTop());
        if (!scrolled) {
            super.dispatchDraw(canvas);
        } else {
            // abaixo da faixa uma vez; a faixa numa camada so
            // dela, sumindo em transparencia real sob o
            // cabecalho/barra fixa, sem corte duro
            int save = canvas.save();
            canvas.clipRect(0, fadePx, getWidth(), getHeight());
            super.dispatchDraw(canvas);
            canvas.restoreToCount(save);
            save = canvas.saveLayer(0, 0, getWidth(), fadePx, null);
            canvas.clipRect(0, 0, getWidth(), fadePx);
            super.dispatchDraw(canvas);
            topFade.eraseTop(canvas, getWidth(), 0, fadePx);
            canvas.restoreToCount(save);
        }
        // grade nao muda scrollY: posicao da primeira celula e
        // o sinal de rolagem para pausar animacao decorativa
        if (getChildCount() > 0) {
            long pos = getFirstVisiblePosition() * 1000003L
                    + getChildAt(0).getTop();
            if (pos != lastGridPos) {
                lastGridPos = pos;
                Elastic.markScrolling();
                // grade tambem oculta/retorna o rodape
                int cellH = Math.max(1,
                        getChildAt(0).getHeight());
                int scrollPx = getFirstVisiblePosition()
                        * cellH - getChildAt(0).getTop();
                if (lastGridScrollPx != Integer.MIN_VALUE
                        && (contentTouching
                                || System.currentTimeMillis()
                                        - lastContentTouchMs
                                                < 1200L)
                        && getContext()
                                instanceof MainActivity) {
                    WaveMenuBar.onContentScroll(
                            (MainActivity) getContext(),
                            scrollPx - lastGridScrollPx);
                }
                lastGridScrollPx = scrollPx;
            }
        }
    }

    ElasticGridView(Context context) {
        super(context);
        setOverScrollMode(OVER_SCROLL_NEVER);
    }
    // Trava de restauração: enquanto a vista nasce invisível até
    // assentar na posição exata, um toque revela e cancela a
    // restauração (consumindo esse toque, para não clicar às cegas
    // num item que o usuário ainda não viu).
    private Runnable restoreGateCallback;
    private boolean restoreGateTouchActive;

    void setRestoreGate(Runnable callback) {
        this.restoreGateCallback = callback;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int act = event.getActionMasked();
        contentTouching = act != MotionEvent.ACTION_UP
                && act != MotionEvent.ACTION_CANCEL;
        lastContentTouchMs = System.currentTimeMillis();
        if (restoreGateCallback != null) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                Runnable cb = restoreGateCallback;
                restoreGateCallback = null;
                restoreGateTouchActive = true;
                cb.run();
                return true;
            }
            if (restoreGateTouchActive) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    restoreGateTouchActive = false;
                }
                return true;
            }
        } else if (restoreGateTouchActive) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                restoreGateTouchActive = false;
            }
            return true;
        }
        return super.dispatchTouchEvent(event);
    }


    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        tracker.observe(event, this);
        return super.onInterceptTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float raw = tracker.observe(event, this);
        if (raw == 0f) return super.onTouchEvent(event);
        MotionEvent shifted = MotionEvent.obtain(event);
        shifted.setLocation(event.getX(), event.getY() - raw);
        boolean handled = super.onTouchEvent(shifted);
        shifted.recycle();
        return handled;
    }
}
