package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import com.victor.victorcria.Store;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* loaded from: classes.dex */
public class BoardView extends View {
    private final Paint bitmapPaint;
    private Store.Board board;
    private final LruCache<String, Bitmap> cache;
    public boolean connectMode;
    private Store.BoardItem connectSource;
    private long downTime;
    private float downX;
    private float downY;
    private int dragMode;
    private Map<String, Store.ImageItem> imageIndex;
    private String lastTapItemId;
    private long lastTapTime;
    private float lastX;
    private float lastY;
    private Listener listener;
    private final Set<String> loading;
    // id -> quando o decode falhou: expira em 30 s para tentar de novo
    // (arquivo pode ter voltado/restaurado) sem reenfileirar a cada desenho
    private final Map<String, Long> failedThumbs = new HashMap();
    private final Map<String, Store.BoardItem> itemById = new HashMap();
    private boolean thumbInvalidatePending;
    private boolean moved;
    // segurar numa imagem abre as opções dela (notas/camadas);
    // mover, soltar, cancelar ou pôr o 2º dedo cancela o disparo
    private Runnable longPressRunnable;
    private boolean longPressFired;
    private final Paint paint;
    private float scale;
    public Store.BoardItem selected;
    private Store store;
    private final ExecutorService thumbPool;
    private float tx;
    private boolean twoFingerDrag;
    private float twoFingerMidX;
    private float twoFingerMidY;
    private float ty;
    private final RectF tmpRect = new RectF();
    private final RectF tmpRect2 = new RectF();
    private final Path tmpPath = new Path();
    private VelocityTracker velocityTracker;
    private ValueAnimator inertiaAnimator;
    private Store.BoardItem inertiaItem;
    private Runnable inertiaOnEnd;
    private float twoFingerStartScale = 1.0f;
    private float twoFingerPanDistance = 0.0f;
    // pinça manual 1:1: distância/meio anteriores dos dois dedos
    // (por id, para troca de índice não dar salto)
    private int pinchId0 = -1;
    private int pinchId1 = -1;
    private float pinchLastSpan = 0.0f;
    private float pinchLastMidX = 0.0f;
    private float pinchLastMidY = 0.0f;
    // rotação p/ paisagem/retrato: ponto do quadro que estava no
    // centro antes de girar, reaplicado no novo tamanho com o
    // mesmo zoom (BoardOrientation) — sem pular de lugar
    private boolean pendingCenter;
    private String pendingCenterBoardId;
    private float pendingCenterX;
    private float pendingCenterY;
    private float pendingCenterScale = 1.0f;
    private static final int GRID_COLOR = 0xFF2A2A2A;
    private static final int CONNECT_COLOR = 0xFF42A5F5;
    private float[] gridPoints = new float[0];

    public interface Listener {
        void onChanged();

        void onOpenNotes(Store.ImageItem imageItem);

        /** Segurar numa imagem: opções dela (notas e camadas —
         *  trazer para frente / jogar para trás). */
        void onItemOptions(Store.BoardItem boardItem,
                           Store.ImageItem imageItem);

        void onSelectionChanged(Store.BoardItem boardItem);
    }

    public BoardView(Context context) {
        super(context);
        this.scale = 1.0f;
        this.tx = 0.0f;
        this.ty = 0.0f;
        this.connectMode = false;
        this.paint = new Paint(1);
        this.bitmapPaint = new Paint(3);
        this.thumbPool = Executors.newFixedThreadPool(4);
        this.cache = new LruCache<String, Bitmap>(CacheLimits.BOARD_BYTES) { // from class: com.victor.victorcria.BoardView.1
            /* JADX INFO: Access modifiers changed from: protected */
            @Override // android.util.LruCache
            public int sizeOf(String str, Bitmap bitmap) {
                return bitmap.getByteCount();
            }
        };
        this.loading = new HashSet();
        this.dragMode = 0;
        setBackgroundColor(Color.parseColor("#0A0A0A"));
    }

    private void cancelInertia() {
        if (this.inertiaAnimator != null) {
            ValueAnimator animator = this.inertiaAnimator;
            this.inertiaAnimator = null;
            animator.cancel();
            // cancelar a inercia persiste onde parou (item/camera):
            // render/toque no meio nao volta a posicao antiga
            if (this.inertiaItem != null) {
                this.inertiaItem = null;
                if (this.listener != null) this.listener.onChanged();
            } else if (this.inertiaOnEnd != null) {
                Runnable onEnd = this.inertiaOnEnd;
                this.inertiaOnEnd = null;
                onEnd.run();
            }
        }
    }

    private void cancelItemLongPress() {
        if (this.longPressRunnable != null) {
            removeCallbacks(this.longPressRunnable);
            this.longPressRunnable = null;
        }
    }

    private void recycleVelocity() {
        if (this.velocityTracker != null) {
            this.velocityTracker.recycle();
            this.velocityTracker = null;
        }
    }

    private float cappedVelocity(float velocity, float max) {
        return Math.max(-max, Math.min(max, velocity));
    }

    /** Deslize ao soltar: velocidade inicial com freio exponencial suave.
     *  Item = glide curto (não foge do lugar); visão = passeio mais longo. */
    private void animateInertia(final Store.BoardItem item, float velocityX, float velocityY,
                                float tauSeconds, long durationMs, final Runnable onEnd) {
        cancelInertia();
        this.inertiaItem = item;
        this.inertiaOnEnd = onEnd;
        final float startTx = this.tx;
        final float startTy = this.ty;
        final float startX = item == null ? 0.0f : item.x;
        final float startY = item == null ? 0.0f : item.y;
        final ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        this.inertiaAnimator = animator;
        animator.setDuration(durationMs);
        animator.setInterpolator(MotionCurves.LINEAR);
        animator.addUpdateListener(animation -> {
            float elapsed = animation.getAnimatedFraction() * durationMs / 1000.0f;
            float travel = tauSeconds * (1.0f - (float) Math.exp(-elapsed / tauSeconds));
            if (item != null) {
                item.x = startX + velocityX * travel;
                item.y = startY + velocityY * travel;
            } else {
                this.tx = startTx + velocityX * travel;
                this.ty = startTy + velocityY * travel;
            }
            postInvalidateOnAnimation();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (BoardView.this.inertiaAnimator == animator) {
                    BoardView.this.inertiaAnimator = null;
                    BoardView.this.inertiaItem = null;
                    BoardView.this.inertiaOnEnd = null;
                }
                if (onEnd != null) onEnd.run();
            }
            @Override public void onAnimationCancel(Animator animation) {
                if (BoardView.this.inertiaAnimator == animator) {
                    BoardView.this.inertiaAnimator = null;
                }
                // persistencia do cancelamento fica no
                // cancelInertia (quem cancelou decide a ordem)
            }
        });
        animator.start();
    }

    /** Pinça 1:1 exata: o ponto do quadro que estava sob o meio
     *  anterior dos dedos fica sob o meio novo, e a escala multiplica
     *  pela razão exata das distâncias (sem amortecimento que atrasa
     *  nem pan aplicado duas vezes). Devolve {scale, tx, ty}. */
    static float[] pinchTransform(float scale, float tx, float ty,
            float prevMidX, float prevMidY, float prevSpan,
            float midX, float midY, float span) {
        if (!(prevSpan > 0f) || !(span > 0f) || !(scale > 0f)) {
            return new float[]{scale, tx, ty};
        }
        float newScale = clamp(scale * (span / prevSpan), 0.15f, 5.0f);
        float factor = newScale / scale;
        return new float[]{newScale,
                midX - (prevMidX - tx) * factor,
                midY - (prevMidY - ty) * factor};
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static float clamp(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    private void handleConnectTap(Store.BoardItem boardItem) {
        if (boardItem == null) {
            this.connectSource = null;
            invalidate();
            return;
        }
        select(boardItem);
        Store.BoardItem boardItem2 = this.connectSource;
        if (boardItem2 == null) {
            this.connectSource = boardItem;
        } else if (boardItem2 == boardItem) {
            this.connectSource = null;
        } else {
            this.board.toggleConnection(boardItem2.id, boardItem.id);
            this.connectSource = null;
            Listener listener = this.listener;
            if (listener != null) {
                listener.onChanged();
            }
        }
        invalidate();
    }

    private boolean hitHandle(float f, float f2) {
        Store.BoardItem boardItem = this.selected;
        if (boardItem == null || this.connectMode) {
            return false;
        }
        float f3 = (34.0f / this.scale) + 14.0f;
        return Math.abs(f - (boardItem.x + this.selected.w)) <= f3 && Math.abs(f2 - (this.selected.y + this.selected.h)) <= f3;
    }

    private Store.BoardItem hitItem(float f, float f2) {
        Store.Board board = this.board;
        if (board == null) {
            return null;
        }
        for (int size = board.items.size() - 1; size >= 0; size--) {
            Store.BoardItem boardItem = this.board.items.get(size);
            if (f >= boardItem.x && f <= boardItem.x + boardItem.w && f2 >= boardItem.y && f2 <= boardItem.y + boardItem.h) {
                return boardItem;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void persistView() {
        Store.Board board = this.board;
        if (board != null) {
            board.scale = this.scale;
            this.board.tx = this.tx;
            this.board.ty = this.ty;
        }
        Listener listener = this.listener;
        if (listener != null) {
            listener.onChanged();
        }
    }

    private void select(Store.BoardItem boardItem) {
        if (this.selected != boardItem) {
            this.selected = boardItem;
            Listener listener = this.listener;
            if (listener != null) {
                listener.onSelectionChanged(boardItem);
            }
        }
    }

    /** Chave com mtime/tamanho: editar fora (Lightroom) troca a
     *  chave e a capa velha nunca volta. */
    static String thumbKey(String id, long mtime, long length) {
        return MenuNavigation.thumbKey(id, mtime, length);
    }

    // id -> chave conhecida: onDraw nao faz stat por item/quadro;
    // edicao externa invalida (invalidateImage) e a chave relê
    private final Map<String, String> thumbKeys = new HashMap<>();

    private String thumbKeyFor(Store.ImageItem imageItem) {
        String known = this.thumbKeys.get(imageItem.id);
        // chave conhecida vale mesmo sem bitmap em cache: stat
        // a cada onDraw de item despejado era ciclo decode/stat;
        // edicao externa passa por invalidateImage
        if (known != null) {
            return known;
        }
        java.io.File file = this.store == null ? null
                : this.store.imageFile(imageItem);
        String key = thumbKey(imageItem.id,
                file == null ? 0L : file.lastModified(),
                file == null ? 0L : file.length());
        if (this.thumbKeys.size() > 4000) this.thumbKeys.clear();
        this.thumbKeys.put(imageItem.id, key);
        return key;
    }

    /** Invalida todas as versoes em cache desta imagem. */
    public void invalidateImage(String imageId) {
        if (imageId == null) return;
        this.thumbKeys.remove(imageId);
        for (String key : new java.util.ArrayList<>(
                this.cache.snapshot().keySet())) {
            if (key.equals(imageId)
                    || key.startsWith(imageId + ":")) {
                this.cache.remove(key);
            }
        }
        synchronized (this.loading) {
            this.failedThumbs.remove(imageId);
        }
        postInvalidate();
    }

    private Bitmap thumbFor(final Store.ImageItem imageItem) {
        final String key = thumbKeyFor(imageItem);
        Bitmap bitmap = this.cache.get(key);
        if (bitmap != null) {
            return bitmap;
        }
        synchronized (this.loading) {
            // imagem quebrada não reenfileira decode a cada desenho, e
            // pool já liberado não derruba o onDraw
            Long failedAt = this.failedThumbs.get(imageItem.id);
            if (failedAt != null
                    && System.currentTimeMillis() - failedAt < 30000L) {
                return null;
            }
            if (failedAt != null) this.failedThumbs.remove(imageItem.id);
            if (this.loading.contains(key)
                    || this.thumbPool.isShutdown()) {
                return null;
            }
            this.loading.add(key);
            try {
                this.thumbPool.execute(new Runnable() {
                    @Override // java.lang.Runnable
                    public final void run() {
                        BoardView.this.m0lambda$thumbFor$0$comvictorvictorcriaBoardView(imageItem, key);
                    }
                });
            } catch (Exception rejected) {
                this.loading.remove(key);
            }
            return null;
        }
    }

    private float toCanvasX(float f) {
        return (f - this.tx) / this.scale;
    }

    private float toCanvasY(float f) {
        return (f - this.ty) / this.scale;
    }

    public void clearSelection() {
        select(null);
        this.connectSource = null;
        invalidate();
    }

    /** Antes de girar a tela (paisagem/retrato): encerra gesto e
     *  inércia no ponto atual, salva posição/zoom/edição e, se a
     *  tela vai mesmo girar, guarda o centro do quadro para
     *  reaplicar no novo tamanho. Centro já guardado não é
     *  sobrescrito (rotação em andamento) e sem rotação nenhum
     *  centro velho fica esperando um resize qualquer. */
    public void prepareForOrientationChange(boolean captureCenter) {
        cancelItemLongPress();
        cancelInertia();
        recycleVelocity();
        this.dragMode = 0;
        this.twoFingerDrag = false;
        this.pinchId0 = -1;
        this.pinchId1 = -1;
        this.pinchLastSpan = 0.0f;
        persistView();
        if (!captureCenter) {
            // sem rotacao: centro velho nao espera um resize
            // qualquer para teleportar a camera
            this.pendingCenter = false;
            this.pendingCenterBoardId = null;
            return;
        }
        if (this.pendingCenter
                || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        float[] center = BoardOrientation.centerCanvas(
                getWidth(), getHeight(), this.tx, this.ty, this.scale);
        this.pendingCenterX = center[0];
        this.pendingCenterY = center[1];
        this.pendingCenterScale = this.scale;
        this.pendingCenterBoardId = this.board == null ? null : this.board.id;
        this.pendingCenter = true;
    }

    @Override // android.view.View
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (!this.pendingCenter || w <= 0 || h <= 0
                || (w == oldw && h == oldh)) {
            return;
        }
        String boardId = this.board == null ? null : this.board.id;
        boolean sameBoard = this.pendingCenterBoardId == null
                ? boardId == null
                : this.pendingCenterBoardId.equals(boardId);
        this.pendingCenter = false;
        this.pendingCenterBoardId = null;
        if (!sameBoard) return;
        this.scale = this.pendingCenterScale;
        float[] t = BoardOrientation.translationForCenter(
                w, h, this.pendingCenterX, this.pendingCenterY,
                this.scale);
        this.tx = t[0];
        this.ty = t[1];
        persistView();
        invalidate();
    }

    /* renamed from: lambda$thumbFor$0$com-victor-victorcria-BoardView, reason: not valid java name */
    /* synthetic */ void m0lambda$thumbFor$0$comvictorvictorcriaBoardView(Store.ImageItem imageItem, String key) {
        Bitmap decodeSampled = null;
        try {
            decodeSampled = ImageUtil.decodeSampled(this.store.imageFile(imageItem), 1024);
        } catch (Throwable ignored) {
        } finally {
            synchronized (this.loading) {
                this.loading.remove(key);
            }
        }
        // arquivo mudou durante o decode: bitmap obsoleto nao
        // entra no cache (e e reciclado, nao exibido)
        if (decodeSampled != null && !key.equals(thumbKeyFor(imageItem))) {
            decodeSampled.recycle();
            decodeSampled = null;
            postInvalidate();
            return;
        }
        if (decodeSampled != null) {
            this.cache.put(key, decodeSampled);
            synchronized (this.loading) { this.failedThumbs.remove(imageItem.id); }
            requestThumbInvalidate();
        } else {
            synchronized (this.loading) {
                this.failedThumbs.put(imageItem.id, System.currentTimeMillis());
            }
        }
    }

    /** Vários thumbs prontos no mesmo quadro viram um invalidate só. */
    private void requestThumbInvalidate() {
        synchronized (this.loading) {
            if (this.thumbInvalidatePending) return;
            this.thumbInvalidatePending = true;
        }
        postOnAnimation(() -> {
            synchronized (this.loading) { this.thumbInvalidatePending = false; }
            invalidate();
        });
    }

    /** Libera cache/threads quando a Activity morre (a view é reutilizada entre renders). */
    public void release() {
        cancelItemLongPress();
        cancelInertia();
        recycleVelocity();
        this.thumbPool.shutdownNow();
        this.cache.evictAll();
    }

    public void trimCache() {
        this.cache.trimToSize(this.cache.size() / 2);
    }

    /** Bytes ocupados pelo cache de imagens da prancheta. */
    public int cacheBytes() {
        return this.cache.size();
    }

    /** Esvazia o cache (botão Limpar cache): as imagens recarregam dos
     *  arquivos do app quando a prancheta abrir de novo. */
    public void clearCache() {
        synchronized (this.loading) { this.failedThumbs.clear(); }
        this.cache.evictAll();
        postInvalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (this.board == null) {
            return;
        }
        this.paint.setColor(GRID_COLOR);
        float f = this.scale * 48.0f;
        if (f > 14.0f) {
            float startX = ((this.tx % f) + f) % f;
            float startY = ((this.ty % f) + f) % f;
            int cols = (int) Math.ceil((getWidth() - startX) / f) + 1;
            int rows = (int) Math.ceil((getHeight() - startY) / f) + 1;
            int needed = Math.max(0, cols * rows * 2);
            if (this.gridPoints.length < needed) this.gridPoints = new float[needed];
            int pointIndex = 0;
            for (int col = 0; col < cols; col++) {
                for (int row = 0; row < rows; row++) {
                    this.gridPoints[pointIndex++] = startX + col * f;
                    this.gridPoints[pointIndex++] = startY + row * f;
                }
            }
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(4.0f);
            this.paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawPoints(this.gridPoints, 0, pointIndex, this.paint);
            this.paint.setStrokeCap(Paint.Cap.BUTT);
            this.paint.setStyle(Paint.Style.FILL);
        }
        canvas.save();
        canvas.translate(this.tx, this.ty);
        float f5 = this.scale;
        canvas.scale(f5, f5);
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth((3.0f / this.scale) + 1.5f);
        this.paint.setColor(Ui.SELECT);
        // mapa id->item uma vez por desenho: conexão não faz busca
        // linear na lista de itens (era conexões x itens por quadro)
        if (!this.board.connections.isEmpty()) {
            this.itemById.clear();
            for (Store.BoardItem item : this.board.items) {
                if (item.id != null && !this.itemById.containsKey(item.id)) {
                    this.itemById.put(item.id, item);
                }
            }
        }
        for (Store.Connection connection : this.board.connections) {
            Store.BoardItem findItem = this.itemById.get(connection.fromId);
            Store.BoardItem findItem2 = this.itemById.get(connection.toId);
            if (findItem != null && findItem2 != null) {
                float cullLeft = toCanvasX(0) - 120.0f;
                float cullTop = toCanvasY(0) - 120.0f;
                float cullRight = toCanvasX(getWidth()) + 120.0f;
                float cullBottom = toCanvasY(getHeight()) + 120.0f;
                float ax = findItem.x + (findItem.w / 2.0f);
                float ay = findItem.y + (findItem.h / 2.0f);
                float bx = findItem2.x + (findItem2.w / 2.0f);
                float by = findItem2.y + (findItem2.h / 2.0f);
                if ((ax < cullLeft && bx < cullLeft)
                        || (ax > cullRight && bx > cullRight)
                        || (ay < cullTop && by < cullTop)
                        || (ay > cullBottom && by > cullBottom)) {
                    continue;
                }
                float f6 = findItem.x + (findItem.w / 2.0f);
                float f7 = findItem.y + (findItem.h / 2.0f);
                float f8 = findItem2.x + (findItem2.w / 2.0f);
                float f9 = (findItem2.h / 2.0f) + findItem2.y;
                canvas.drawLine(f6, f7, f8, f9, this.paint);
                canvas.drawCircle(f6, f7, (5.0f / this.scale) + 2.0f, this.paint);
                canvas.drawCircle(f8, f9, (5.0f / this.scale) + 2.0f, this.paint);
            }
        }
        this.paint.setStyle(Paint.Style.FILL);
        // recorte: só desenha/decodifica o que está na área visível (+ margem)
        float visLeft = toCanvasX(0) - 80.0f;
        float visTop = toCanvasY(0) - 80.0f;
        float visRight = toCanvasX(getWidth()) + 80.0f;
        float visBottom = toCanvasY(getHeight()) + 80.0f;
        Iterator<Store.BoardItem> it = this.board.items.iterator();
        while (it.hasNext()) {
            Store.BoardItem next = it.next();
            if (next.x + next.w < visLeft || next.x > visRight
                    || next.y + next.h < visTop || next.y > visBottom) {
                continue;
            }
            Map<String, Store.ImageItem> map = this.imageIndex;
            Store.ImageItem imageItem = map != null ? map.get(next.imageId) : null;
            RectF rectF = this.tmpRect;
            rectF.set(next.x, next.y, next.x + next.w, next.y + next.h);
            if (next == this.selected && this.dragMode == 1) {
                RectF shadow = this.tmpRect2;
                float shadowOffset = 7.0f / this.scale;
                shadow.set(rectF.left + shadowOffset, rectF.top + shadowOffset * 1.6f,
                        rectF.right + shadowOffset, rectF.bottom + shadowOffset * 1.6f);
                this.paint.setColor(0x55000000);
                canvas.drawRoundRect(shadow, 14.0f, 14.0f, this.paint);
            }
            Bitmap thumbFor = imageItem != null ? thumbFor(imageItem) : null;
            if (thumbFor == null) {
                this.paint.setColor(Ui.SURFACE_ALT);
                canvas.drawRoundRect(rectF, 14.0f, 14.0f, this.paint);
            }
            if (thumbFor != null) {
                canvas.save();
                Path path = this.tmpPath;
                path.reset();
                path.addRoundRect(rectF, 14.0f, 14.0f, Path.Direction.CW);
                canvas.clipPath(path);
                float width = (float) thumbFor.getWidth() / Math.max(1, thumbFor.getHeight());
                float f10 = next.w / next.h;
                RectF rectF2 = this.tmpRect2;
                rectF2.set(rectF);
                if (width > f10) {
                    float f11 = next.h * width;
                    rectF2.left = next.x - ((f11 - next.w) / 2.0f);
                    rectF2.right = rectF2.left + f11;
                } else {
                    float f12 = next.w / width;
                    rectF2.top = next.y - ((f12 - next.h) / 2.0f);
                    rectF2.bottom = rectF2.top + f12;
                }
                canvas.drawBitmap(thumbFor, (Rect) null, rectF2, this.bitmapPaint);
                canvas.restore();
            }
            boolean z = next == this.selected;
            boolean z2 = next == this.connectSource;
            if (z || z2) {
                this.paint.setStyle(Paint.Style.STROKE);
                this.paint.setStrokeWidth((3.5f / this.scale) + 1.0f);
                this.paint.setColor(z2 ? CONNECT_COLOR : Ui.SELECT);
                canvas.drawRoundRect(rectF, 14.0f, 14.0f, this.paint);
                this.paint.setStyle(Paint.Style.FILL);
            }
            if (imageItem != null && imageItem.hasNote()) {
                float f13 = (15.0f / this.scale) + 6.0f;
                float f14 = 0.4f * f13;
                float f15 = (next.x + next.w) - f14;
                float f16 = next.y + f14;
                this.paint.setColor(Ui.SELECT);
                canvas.drawCircle(f15, f16, f13, this.paint);
                this.paint.setColor(-16777216);
                this.paint.setTextSize(1.15f * f13);
                this.paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("✎", f15, f16 + (f13 * 0.42f), this.paint);
            }
            if (z && !this.connectMode) {
                float f17 = (16.0f / this.scale) + 7.0f;
                float f18 = next.x + next.w;
                float f19 = next.y + next.h;
                this.paint.setColor(Ui.SELECT);
                canvas.drawCircle(f18, f19, f17, this.paint);
                this.paint.setColor(-16777216);
                this.paint.setTextSize(1.2f * f17);
                this.paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("⤡", f18, f19 + (f17 * 0.45f), this.paint);
            }
        }
        canvas.restore();
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        Listener listener;
        Store.BoardItem boardItem;
        Store.BoardItem boardItem2;
        if (this.board == null) {
            return true;
        }
        int rawAction = motionEvent.getActionMasked();
        if (rawAction == MotionEvent.ACTION_DOWN
                || rawAction == MotionEvent.ACTION_POINTER_DOWN) {
            cancelInertia();
        }
        if (rawAction == MotionEvent.ACTION_DOWN) {
            if (this.velocityTracker == null) this.velocityTracker = VelocityTracker.obtain();
            else this.velocityTracker.clear();
        }
        if (this.velocityTracker == null) this.velocityTracker = VelocityTracker.obtain();
        this.velocityTracker.addMovement(motionEvent);
        // Dois dedos: pinça 1:1 (zoom acompanha a distância exata
        // dos dedos) + passeio pelo meio deles, numa conta só
        // (pinchTransform). Antes o detector de escala amortecia
        // 0,85x (zoom atrasava o dedo) e o pan do meio era somado
        // de novo por cima do foco do detector (visão fugia/saltava).
        // Um dedo = mover a imagem de lugar.
        if (motionEvent.getPointerCount() >= 2) {
            cancelItemLongPress();
            int action = motionEvent.getActionMasked();
            if (action == MotionEvent.ACTION_POINTER_UP
                    || action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                int upId = motionEvent.getPointerId(
                        motionEvent.getActionIndex());
                boolean trackedUp = upId == this.pinchId0
                        || upId == this.pinchId1;
                if (!trackedUp
                        && !MenuNavigation.pinchShouldEnd(
                                motionEvent.getPointerCount(),
                                trackedUp)
                        && action == MotionEvent.ACTION_POINTER_UP) {
                    // 3o dedo (fora da pinca) saiu: pinca continua
                    return true;
                }
                if (motionEvent.getPointerCount() > 2 && trackedUp
                        && action == MotionEvent.ACTION_POINTER_UP) {
                    // sobram 2+ dedos: re-ancora nos que ficam, sem
                    // salto (a próxima conta parte da posição atual)
                    int kept = 0;
                    for (int i = 0; i < motionEvent.getPointerCount()
                            && kept < 2; i++) {
                        if (motionEvent.getPointerId(i) == upId) continue;
                        if (kept == 0) this.pinchId0 = motionEvent.getPointerId(i);
                        else this.pinchId1 = motionEvent.getPointerId(i);
                        kept++;
                    }
                    int i0 = motionEvent.findPointerIndex(this.pinchId0);
                    int i1 = motionEvent.findPointerIndex(this.pinchId1);
                    if (i0 >= 0 && i1 >= 0) {
                        this.pinchLastMidX = (motionEvent.getX(i0)
                                + motionEvent.getX(i1)) / 2.0f;
                        this.pinchLastMidY = (motionEvent.getY(i0)
                                + motionEvent.getY(i1)) / 2.0f;
                        this.pinchLastSpan = (float) Math.hypot(
                                motionEvent.getX(i1) - motionEvent.getX(i0),
                                motionEvent.getY(i1) - motionEvent.getY(i0));
                    }
                    return true;
                }
                if (this.twoFingerDrag) {
                    this.twoFingerDrag = false;
                    this.dragMode = 0;
                    this.moved = true; // dedo restante não vira toque
                    boolean cancelled = action == MotionEvent.ACTION_CANCEL;
                    float velocityX = 0.0f;
                    float velocityY = 0.0f;
                    if (!cancelled && this.velocityTracker != null) {
                        this.velocityTracker.computeCurrentVelocity(1000);
                        velocityX = cappedVelocity(
                                this.velocityTracker.getXVelocity(), 2600.0f);
                        velocityY = cappedVelocity(
                                this.velocityTracker.getYVelocity(), 2600.0f);
                    }
                    recycleVelocity();
                    boolean mostlyPan = this.twoFingerPanDistance > 24.0f
                            && Math.abs(this.scale
                                    / Math.max(0.01f, this.twoFingerStartScale)
                                    - 1.0f) < 0.08f;
                    if (mostlyPan
                            && Math.hypot(velocityX, velocityY) > 220.0f) {
                        animateInertia(null, velocityX, velocityY,
                                0.20f, 650L, this::persistView);
                    } else {
                        persistView();
                    }
                    this.pinchId0 = -1;
                    this.pinchId1 = -1;
                    this.pinchLastSpan = 0.0f;
                    invalidate();
                }
                return true;
            }
            int idx0 = this.pinchId0 >= 0
                    ? motionEvent.findPointerIndex(this.pinchId0) : -1;
            int idx1 = this.pinchId1 >= 0
                    ? motionEvent.findPointerIndex(this.pinchId1) : -1;
            if (!this.twoFingerDrag || idx0 < 0 || idx1 < 0) {
                // começa (ou re-ancora): guarda dedos/meio/distância
                // de agora; nenhum movimento neste evento = sem salto
                this.twoFingerDrag = true;
                this.dragMode = 0;
                this.pinchId0 = motionEvent.getPointerId(0);
                this.pinchId1 = motionEvent.getPointerId(1);
                idx0 = 0;
                idx1 = 1;
                this.pinchLastMidX = (motionEvent.getX(0)
                        + motionEvent.getX(1)) / 2.0f;
                this.pinchLastMidY = (motionEvent.getY(0)
                        + motionEvent.getY(1)) / 2.0f;
                this.pinchLastSpan = (float) Math.hypot(
                        motionEvent.getX(1) - motionEvent.getX(0),
                        motionEvent.getY(1) - motionEvent.getY(0));
                this.twoFingerMidX = this.pinchLastMidX;
                this.twoFingerMidY = this.pinchLastMidY;
                this.twoFingerStartScale = this.scale;
                this.twoFingerPanDistance = 0.0f;
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                float midX = (motionEvent.getX(idx0)
                        + motionEvent.getX(idx1)) / 2.0f;
                float midY = (motionEvent.getY(idx0)
                        + motionEvent.getY(idx1)) / 2.0f;
                float span = (float) Math.hypot(
                        motionEvent.getX(idx1) - motionEvent.getX(idx0),
                        motionEvent.getY(idx1) - motionEvent.getY(idx0));
                float[] t = pinchTransform(this.scale, this.tx, this.ty,
                        this.pinchLastMidX, this.pinchLastMidY,
                        this.pinchLastSpan, midX, midY, span);
                this.scale = t[0];
                this.tx = t[1];
                this.ty = t[2];
                this.twoFingerPanDistance += (float) Math.hypot(
                        midX - this.pinchLastMidX,
                        midY - this.pinchLastMidY);
                this.pinchLastMidX = midX;
                this.pinchLastMidY = midY;
                this.pinchLastSpan = span;
                this.twoFingerMidX = midX;
                this.twoFingerMidY = midY;
                // coalesce no vsync: vários MOVE por quadro viram
                // um desenho só, sem atrasar o dedo
                postInvalidateOnAnimation();
            }
            return true;
        }
        if (this.twoFingerDrag) {
            this.twoFingerDrag = false;
            this.moved = true;
            persistView();
            this.dragMode = 0;
            this.pinchId0 = -1;
            this.pinchId1 = -1;
            this.pinchLastSpan = 0.0f;
            invalidate();
            return true;
        }
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        float canvasX = toCanvasX(x);
        float canvasY = toCanvasY(y);
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            this.lastX = x;
            this.downX = x;
            this.lastY = y;
            this.downY = y;
            this.downTime = System.currentTimeMillis();
            this.moved = false;
            this.longPressFired = false;
            if (hitHandle(canvasX, canvasY)) {
                this.dragMode = 3;
            } else {
                Store.BoardItem hitItem = hitItem(canvasX, canvasY);
                if (hitItem != null) {
                    select(hitItem);
                    // tocar/arrastar NÃO traz mais para a frente:
                    // a camada é escolha do usuário (segurar ->
                    // trazer p/ frente / jogar p/ trás) e fica
                    this.dragMode = 1;
                    if (!this.connectMode) {
                        final Store.BoardItem pressed = hitItem;
                        cancelItemLongPress();
                        this.longPressRunnable = () -> {
                            this.longPressRunnable = null;
                            if (this.moved || this.dragMode != 1
                                    || this.selected != pressed
                                    || this.board == null
                                    || !this.board.items.contains(pressed)) {
                                return;
                            }
                            this.longPressFired = true;
                            this.dragMode = 0; // não arrasta ao soltar
                            performHapticFeedback(
                                    android.view.HapticFeedbackConstants
                                            .LONG_PRESS);
                            Map<String, Store.ImageItem> map =
                                    this.imageIndex;
                            Store.ImageItem imageItem = map != null
                                    ? map.get(pressed.imageId) : null;
                            if (this.listener != null) {
                                this.listener.onItemOptions(pressed,
                                        imageItem);
                            }
                            invalidate();
                        };
                        postDelayed(this.longPressRunnable, 500L);
                    }
                } else {
                    this.dragMode = 2;
                }
            }
            invalidate();
        } else if (actionMasked == 1) {
            cancelItemLongPress();
            boolean z = !this.longPressFired && !this.moved && System.currentTimeMillis() - this.downTime < 400;
            Store.BoardItem hitItem2 = hitItem(canvasX, canvasY);
            if (z) {
                if (this.connectMode) {
                    handleConnectTap(hitItem2);
                } else {
                    if (hitItem2 != null) {
                        long currentTimeMillis = System.currentTimeMillis();
                        if (!hitItem2.id.equals(this.lastTapItemId) || currentTimeMillis - this.lastTapTime >= 380) {
                            this.lastTapItemId = hitItem2.id;
                            this.lastTapTime = currentTimeMillis;
                        } else {
                            this.lastTapItemId = null;
                            Map<String, Store.ImageItem> map = this.imageIndex;
                            Store.ImageItem imageItem = map != null ? map.get(hitItem2.imageId) : null;
                            if (imageItem != null && (listener = this.listener) != null) {
                                listener.onOpenNotes(imageItem);
                            }
                        }
                    } else {
                        select(null);
                        this.lastTapItemId = null;
                    }
                }
            }
            int i = this.dragMode;
            float velocityX = 0.0f;
            float velocityY = 0.0f;
            if (this.velocityTracker != null) {
                this.velocityTracker.computeCurrentVelocity(1000);
                velocityX = this.velocityTracker.getXVelocity();
                velocityY = this.velocityTracker.getYVelocity();
            }
            recycleVelocity();
            double speed = Math.hypot(velocityX, velocityY);
            if (i == 1 && this.moved && !this.connectMode && this.selected != null && speed > 260.0) {
                // glide curto da imagem: assenta suave sem fugir do lugar
                final Store.BoardItem gliding = this.selected;
                final Listener changed = this.listener;
                animateInertia(gliding,
                        cappedVelocity(velocityX, 1200.0f) / this.scale,
                        cappedVelocity(velocityY, 1200.0f) / this.scale,
                        0.12f, 450L,
                        () -> { if (changed != null) changed.onChanged(); });
            } else if (i == 2 && this.moved && speed > 220.0) {
                animateInertia(null,
                        cappedVelocity(velocityX, 2600.0f),
                        cappedVelocity(velocityY, 2600.0f),
                        0.20f, 650L, this::persistView);
            } else if (i == 1 || i == 3) {
                Listener listener2 = this.listener;
                if (listener2 != null) {
                    listener2.onChanged();
                }
            } else if (i == 2 && this.moved) {
                persistView();
            }
            this.dragMode = 0;
            invalidate();
        } else if (actionMasked == 2) {
            float f = x - this.lastX;
            float f2 = y - this.lastY;
            if (Math.abs(x - this.downX) > 12.0f || Math.abs(y - this.downY) > 12.0f) {
                this.moved = true;
                cancelItemLongPress();
            }
            int i2 = this.dragMode;
            if (i2 == 1 && (boardItem2 = this.selected) != null && !this.connectMode) {
                boardItem2.x += f / this.scale;
                this.selected.y += f2 / this.scale;
            } else if (i2 == 3 && (boardItem = this.selected) != null) {
                float max = boardItem.h / Math.max(1.0f, this.selected.w);
                Store.BoardItem boardItem3 = this.selected;
                boardItem3.w = clamp(boardItem3.w + (f / this.scale), 60.0f, 1600.0f);
                Store.BoardItem boardItem4 = this.selected;
                boardItem4.h = boardItem4.w * max;
            } else if (i2 == 2) {
                this.tx += f;
                this.ty += f2;
            }
            this.lastX = x;
            this.lastY = y;
            postInvalidateOnAnimation();
        } else if (actionMasked == 3) {
            cancelItemLongPress();
            // cancelar não é soltar: sem inércia, mas salva onde parou
            if (this.dragMode == 1 || this.dragMode == 3) {
                if (this.listener != null) this.listener.onChanged();
            } else if (this.dragMode == 2 && this.moved) {
                persistView();
            }
            this.dragMode = 0;
            recycleVelocity();
            invalidate();
        } else if (actionMasked == 5 || actionMasked == 6) {
            this.dragMode = 0;
            this.lastX = x;
            this.lastY = y;
        }
        return true;
    }

    public void refreshIndex() {
        Store store = this.store;
        if (store != null) {
            this.imageIndex = store.imageIndex();
        }
        invalidate();
    }

    public void resetView() {
        cancelInertia();
        this.pendingCenter = false;
        this.pendingCenterBoardId = null;
        if (getWidth() == 0 || (this.scale == 1.0f && this.tx == 0.0f && this.ty == 0.0f)) {
            this.scale = 1.0f;
            this.tx = 0.0f;
            this.ty = 0.0f;
            persistView();
            invalidate();
            return;
        }
        final float startScale = this.scale;
        final float startTx = this.tx;
        final float startTy = this.ty;
        final ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        this.inertiaAnimator = animator;
        animator.setDuration(Motion.duration(340L));
        animator.setInterpolator(MotionCurves.OUT);
        animator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            this.scale = startScale + (1.0f - startScale) * fraction;
            this.tx = startTx * (1.0f - fraction);
            this.ty = startTy * (1.0f - fraction);
            postInvalidateOnAnimation();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (BoardView.this.inertiaAnimator == animator) {
                    BoardView.this.inertiaAnimator = null;
                }
                BoardView.this.persistView();
            }
            @Override public void onAnimationCancel(Animator animation) {
                if (BoardView.this.inertiaAnimator == animator) {
                    BoardView.this.inertiaAnimator = null;
                }
                BoardView.this.persistView();
            }
        });
        animator.start();
    }

    public void restoreSelection(String str, boolean z) {
        this.selected = null;
        Store.Board board = this.board;
        if (board != null && str != null) {
            Iterator<Store.BoardItem> it = board.items.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Store.BoardItem next = it.next();
                if (next.id.equals(str)) {
                    this.selected = next;
                    break;
                }
            }
        }
        this.connectMode = z;
        this.connectSource = null;
        invalidate();
        Listener listener = this.listener;
        if (listener != null) {
            listener.onSelectionChanged(this.selected);
        }
    }

    public void setBoard(Store store, Store.Board board, Listener listener) {
        // render na MESMA prancheta: nao cancela inercia nem
        // volta a camera/selecao — so atualiza indice/listener
        if (board != null && this.board != null
                && board.id != null && board.id.equals(this.board.id)
                && store == this.store) {
            this.board = board;
            this.listener = listener;
            this.imageIndex = store.imageIndex();
            invalidate();
            return;
        }
        synchronized (this.loading) { this.failedThumbs.clear(); }
        cancelInertia();
        recycleVelocity();
        // centro guardado é da prancheta que girou: outra prancheta
        // abre na posição dela, sem herdar o centro da anterior
        String newBoardId = board == null ? null : board.id;
        if (this.pendingCenter && (this.pendingCenterBoardId == null
                ? newBoardId != null
                : !this.pendingCenterBoardId.equals(newBoardId))) {
            this.pendingCenter = false;
            this.pendingCenterBoardId = null;
        }
        this.store = store;
        this.board = board;
        this.listener = listener;
        this.imageIndex = store.imageIndex();
        this.selected = null;
        this.connectSource = null;
        this.connectMode = false;
        if (board != null) {
            this.scale = (board.scale <= 0.0f || Float.isNaN(board.scale)
                    || Float.isInfinite(board.scale)) ? 1.0f : board.scale;
            this.tx = board.tx;
            this.ty = board.ty;
        }
        invalidate();
    }

    public void setConnectMode(boolean z) {
        this.connectMode = z;
        this.connectSource = null;
        invalidate();
    }
}
