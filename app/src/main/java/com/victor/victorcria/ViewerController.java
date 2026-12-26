package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Núcleo do visualizador de imagem: estado, abertura com zoom a
 *  partir da miniatura sobre fundo desfocado, camada sobre a grade
 *  VIVA (fechar só remove a camada, sem render() nem recarregar a
 *  grade), deslize próxima/anterior com prévias sincronizadas e
 *  fechamento encolhendo de volta à miniatura.
 *
 *  Extraído da MainActivity sem mudar comportamento: a Activity
 *  mantém só delegações finas (openViewer/showViewer/
 *  closeViewerAnimated/dismissViewerOverlay) e o estado viewer*
 *  mora aqui. */
final class ViewerController {
    private static final int VIEWER_MAX_SIZE = 2560;

    private final MainActivity host;

    Store.ImageItem image;
    private Store.Topic topic;
    private ZoomImageView zoom;
    // Deslize próxima/anterior: sequência na ordem da grade de onde
    // abriu (pasta ordenada ou aba Imagens filtrada).
    private final List<ImageRef> list = new ArrayList<>();
    private int index = -1;
    private int enterDirection = 0;
    private String enterBitmapId = null;
    // Prévias das vizinhas (1280px) reveladas durante o deslize; só
    // as da imagem atual e vizinhas ficam guardadas.
    private final java.util.Map<String, Bitmap> previewCache =
            new java.util.LinkedHashMap<>();
    // dedupe de decode de previa: deslize rapido nao enfileira
    // a mesma vizinha varias vezes atras das outras
    private final java.util.Set<String> previewLoading =
            new java.util.HashSet<>();
    private int lastSwipeDirection = 1;
    // fila propria do visualizador (2 fios): previa/hi-res nao
    // esperam atras das miniaturas da grade no thumbPool
    private java.util.concurrent.ExecutorService viewerPool = null;
    private ImageView prevPreviewView = null;
    private ImageView nextPreviewView = null;
    private ProgressBar progressView = null;
    private TextView titleView = null;
    private TextView hintView = null;

    private java.util.concurrent.ExecutorService viewerPool() {
        if (viewerPool == null || viewerPool.isShutdown()) {
            viewerPool = java.util.concurrent.Executors
                    .newFixedThreadPool(2);
        }
        return viewerPool;
    }

    void shutdownPool() {
        if (viewerPool != null) {
            viewerPool.shutdownNow();
            viewerPool = null;
        }
        previewLoading.clear();
    }
    boolean open = false;
    // fechamento em curso: segundo voltar/gesto não reinicia a
    // animação nem estica a espera do retorno
    private boolean closing = false;
    Button boardButton;
    Button editButton;
    Button notesButton;
    // Abertura com zoom da miniatura + fundo desfocado (mesmo vidro
    // fosco do menu): retângulo de origem, captura borrada da tela
    // anterior e miniatura para a animação começar já visível.
    private Rect fromRect = null;
    private String openedImageId = null;
    private Bitmap backdropBitmap = null;
    private Bitmap fromBitmap = null;
    private boolean openAnimPending = false;
    private ImageView backdropView = null;
    private View veilView = null;
    private FrameLayout overlay = null;
    private View topBar = null;
    private View dotsButton = null;
    private View hint = null;
    private float pendingZoom = 1.0f;
    private float currentZoom = 1.0f;
    // geracao da sessao do visualizador: deslize/decode de uma
    // sessao fechada nao age na proxima
    private int generation = 0;
    private String shownImageId = null;
    private int shownIndex = -1;
    private int shownWidth = -1;
    private int shownHeight = -1;
    private int shownChrome = 0;

    ViewerController(MainActivity host) {
        this.host = host;
    }

    /** Prévias só vivem no visualizador: fechado, o cache esvazia
     *  no render() (mesma regra de antes da extração). */
    void clearPreviewsIfClosed() {
        if (!open && !previewCache.isEmpty()) previewCache.clear();
    }

    /** Pressao de memoria: solta as previas das vizinhas (a
     *  atual fica, e a que esta na tela) em vez de segurar
     *  cinco bitmaps de 1280px ate o sistema matar o app. */
    void trimPreviews() {
        if (!open) {
            previewCache.clear();
            return;
        }
        String currentKey = image == null ? null : previewKey(image);
        java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it =
                previewCache.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, Bitmap> e = it.next();
            if (e.getKey().equals(currentKey)) continue;
            it.remove();
            Bitmap bmp = e.getValue();
            if (bmp != null && !bitmapInUse(bmp)) bmp.recycle();
        }
    }

    /** Rotação com o visualizador aberto: guarda o zoom atual para
     *  reaplicar no decode da nova camada. */
    void saveZoomForRotation() {
        if (open && image != null) {
            pendingZoom = zoom != null ? zoom.zoomFactor() : currentZoom;
        }
    }

    void open(Store.Topic topic, Store.ImageItem imageItem, View fromView) {
        // captura ANTES de trocar de tela: fundo desfocado + origem
        fromRect = null;
        fromBitmap = null;
        if (backdropBitmap != null) {
            try { backdropBitmap.recycle(); } catch (Exception ignored) { }
            backdropBitmap = null;
        }
        backdropBitmap = host.captureBlurredBackdrop();
        if (fromView != null && host.contentFrame != null
                && fromView.getWidth() > 0 && fromView.getHeight() > 0) {
            int[] loc = new int[2];
            int[] base = new int[2];
            fromView.getLocationOnScreen(loc);
            host.contentFrame.getLocationOnScreen(base);
            fromRect = new Rect(
                    loc[0] - base[0], loc[1] - base[1],
                    loc[0] - base[0] + fromView.getWidth(),
                    loc[1] - base[1] + fromView.getHeight());
            if (fromView.getTag() instanceof ViewHolders.ImageHolder) {
                android.graphics.drawable.Drawable d =
                        ((ViewHolders.ImageHolder) fromView.getTag())
                                .image.getDrawable();
                if (d instanceof android.graphics.drawable.BitmapDrawable) {
                    fromBitmap = ((android.graphics.drawable
                            .BitmapDrawable) d).getBitmap();
                }
            }
        }
        openAnimPending = true;
        this.topic = topic;
        image = imageItem;
        openedImageId = imageItem != null ? imageItem.id : null;
        // sequência do deslize: mesma ordem da grade de onde abriu
        list.clear();
        if (host.currentTopic != null && topic == host.currentTopic) {
            list.addAll(host.folderImageRefs(topic));
        } else if (host.tab == MainActivity.TAB_IMAGES
                && !host.filteredImages.isEmpty()) {
            list.addAll(host.filteredImages);
        } else if (topic != null) {
            for (Store.ImageItem item : topic.images) {
                list.add(new ImageRef(topic, item));
            }
        }
        index = ViewerSequence.indexOf(list, imageItem);
        if (index < 0) {
            list.clear();
            list.add(new ImageRef(topic, imageItem));
            index = 0;
        }
        enterDirection = 0;
        enterBitmapId = null;
        generation++;
        shownImageId = null;
        shownIndex = -1;
        open = true;
        closing = false;
        // abertura é o zoom a partir da miniatura, não a pose
        // de troca de tela por cima dele
        host.suppressNextTransition = true;
        host.render();
    }

    /** Troca para a próxima/anterior ao fim do deslize, sem piscada:
     *  a prévia já está no lugar e vira a imagem enquanto a versão
     *  em alta resolução carrega por cima. */
    private void swipeTo(int direction) {
        // fechar durante o assentamento do deslize: a troca
        // agendada nao reabre nem troca imagem atras do fechar
        if (!open) return;
        int target = index + direction;
        if (target < 0 || target >= list.size()) return;
        ImageRef ref = list.get(target);
        index = target;
        topic = ref.topic;
        image = ref.item;
        lastSwipeDirection = direction;
        enterDirection = direction;
        String key = previewKey(ref.item);
        enterBitmapId = previewCache.containsKey(key) ? key : null;
        // passagem imagem→imagem já animou no deslize, nos dois
        // lados e na transição escolhida: o render não anima de
        // novo por cima (era movimento duplo/piscada)
        host.suppressNextTransition = true;
        // troca NO LUGAR na camada viva: reconstruir o overlay
        // inteiro (backdrop, botoes, titulo) a cada deslize era
        // a trava/salto no fim da troca. Sem camada viva (ex.:
        // rotacao), cai no render completo de sempre.
        if (overlay != null && overlay.getParent() != null
                && zoom != null && prevPreviewView != null
                && nextPreviewView != null && progressView != null) {
            swapInPlace(direction);
        } else {
            host.render();
        }
    }

    /** Pinterest: tocar numa relacionada salta para ela na
     *  mesma camada, reconstruindo a sequencia para a pasta
     *  dela (deslize seguinte segue a pasta, nao a busca). */
    private void jumpToRelated(ImageRef ref) {
        if (!open || ref == null || ref.item == null) return;
        java.util.List<ImageRef> refs =
                host.folderImageRefs(ref.topic);
        int target = -1;
        for (int i = 0; i < refs.size(); i++) {
            if (refs.get(i).item != null
                    && ref.item.id.equals(refs.get(i).item.id)) {
                target = i;
                break;
            }
        }
        if (target < 0) return;
        list.clear();
        list.addAll(refs);
        index = target;
        topic = ref.topic;
        image = ref.item;
        enterBitmapId = null;
        enterDirection = 0;
        host.suppressNextTransition = true;
        if (overlay != null && overlay.getParent() != null
                && zoom != null && prevPreviewView != null
                && nextPreviewView != null && progressView != null) {
            swapInPlace(0);
        } else {
            host.render();
        }
    }

    /** Folha "Mais desta pasta" sobre o visualizador: nao
     *  encolhe a imagem nem toca no gesto de deslize/pinca;
     *  fechar devolve o visualizador identico. */
    private void showRelatedSheet(FrameLayout overlayRoot) {
        if (topic == null || image == null) return;
        java.util.List<ImageRef> refs =
                host.folderImageRefs(topic);
        LinearLayout sheet = new LinearLayout(host);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(host.dp(14), host.dp(12),
                host.dp(14), host.dp(14));
        sheet.setBackground(host.roundedBg(Ui.SURFACE, 26));
        sheet.setElevation(host.dp(24));
        TextView head = host.text("Mais desta pasta",
                16.0f, Ui.TEXT, true);
        sheet.addView(head);
        MasonryFeedView feed = new MasonryFeedView(host,
                new MasonryFeedView.Listener() {
            @Override public void onTap(ImageRef ref, View cell) {
                overlayRoot.removeView(sheet);
                jumpToRelated(ref);
            }
            @Override public void onLongPress(ImageRef ref, View cell) {
                host.imageOptions(ref.topic, ref.item, true);
            }
        });
        java.util.List<ImageRef> related = new ArrayList<>();
        for (ImageRef r : refs) {
            if (r.item != null && !image.id.equals(r.item.id)) {
                related.add(r);
            }
        }
        feed.setRefs(related);
        sheet.addView(feed, new LinearLayout.LayoutParams(
                -1, 0, 1.0f));
        Button close = host.bigButton("Fechar", false);
        close.setOnClickListener(v -> overlayRoot.removeView(sheet));
        sheet.addView(close, new LinearLayout.LayoutParams(
                -1, host.dp(50)));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                -1, (int) (host.getResources()
                        .getDisplayMetrics().heightPixels * 0.62f),
                android.view.Gravity.BOTTOM);
        lp.setMargins(host.dp(10), 0, host.dp(10), host.dp(10));
        overlayRoot.addView(sheet, lp);
    }

    /** Nova imagem na mesma camada: previa ja no lugar vira a
     *  imagem, titulo/dica atualizam no lugar, vizinhas
     *  pre-carregam e o hi-res entra por cima sem reconstruir
     *  nada nem mexer na grade atras. */
    private void swapInPlace(int direction) {
        shownImageId = image == null ? null : image.id;
        shownIndex = index;
        if (titleView != null) {
            titleView.setText(ViewerSequence.title(image, topic));
        }
        if (hintView != null) {
            hintView.setText(ViewerSequence.hint(index, list.size()));
        }
        if (notesButton != null) {
            notesButton.setText(
                    image.hasNote() ? "✎ Notas" : "+ Notas");
        }
        Bitmap enterBitmap = enterBitmapId != null
                ? previewCache.get(enterBitmapId) : null;
        if (enterBitmap != null && !enterBitmap.isRecycled()) {
            zoom.setImageBitmap(enterBitmap);
            zoom.resetZoom();
            progressView.setVisibility(8);
            enterBitmapId = null;
            enterDirection = 0;
        } else {
            Bitmap thumb = cachedThumb(image);
            if (thumb != null && !thumb.isRecycled()) {
                // miniatura da grade segura o lugar na hora,
                // sem tela vazia esperando o decode
                zoom.setImageBitmap(thumb);
                zoom.resetZoom();
                progressView.setVisibility(8);
                enterDirection = 0;
            } else {
                zoom.setImageBitmap(null);
                zoom.resetZoom();
                progressView.setVisibility(0);
                // enterDirection fica: o hi-res entra deslizando
            }
        }
        // vizinhas primeiro (proxima troca pronta), hi-res depois
        loadPreviews(prevPreviewView, nextPreviewView);
        queueHiRes(progressView, zoom, image);
        // titulo/dica novos entram esmaecendo no mesmo ritmo:
        // durante o deslize eles somem com o chrome (sem vazar
        // sobre a vizinha) e nao voltam de corte seco na troca
        if (topBar != null) {
            topBar.animate().cancel();
            topBar.setAlpha(0f);
            topBar.animate().alpha(1f)
                    .setDuration(Motion.duration(
                            Motion.TAB_SOFT_BASE_MS,
                            Motion.CAT_IMAGEM))
                    .setInterpolator(MotionCurves.OUT).start();
        }
        if (hint != null) {
            hint.animate().cancel();
            hint.setAlpha(0f);
            hint.animate().alpha(1f)
                    .setDuration(Motion.duration(
                            Motion.TAB_SOFT_BASE_MS,
                            Motion.CAT_IMAGEM))
                    .setInterpolator(MotionCurves.OUT).start();
        }
        if (progressView != null) progressView.setAlpha(1f);
    }

    private Bitmap cachedThumb(Store.ImageItem item) {
        if (item == null || item.id == null) return null;
        java.io.File source = host.store.imageFile(item);
        String key = BoardView.thumbKey(item.id,
                source.lastModified(), source.length());
        return host.thumbCache.get(key);
    }

    private void queueHiRes(final ProgressBar progressBar,
                            final ZoomImageView zoomImageView,
                            final Store.ImageItem decodeItem) {
        final int decodeGeneration = generation;
        try {
            viewerPool().execute(() -> {
                // deslize rapido: hi-res de imagem ja passada nao
                // decodifica (so descartava depois do decode)
                if (decodeGeneration != generation) return;
                Bitmap decodeSampled = ImageUtil.decodeSampled(
                        host.store.imageFile(decodeItem),
                        VIEWER_MAX_SIZE);
                host.runOnUiThread(() -> {
                    if (decodeGeneration != generation) {
                        if (decodeSampled != null
                                && !previewCache.containsValue(
                                        decodeSampled)) {
                            decodeSampled.recycle();
                        }
                        return;
                    }
                    onDecoded(progressBar, decodeSampled,
                            zoomImageView, decodeItem);
                });
            });
        } catch (RuntimeException ignored) {
            // fila encerrada no fechamento: nada a entregar
        }
    }

    /** Pre-carrega (1280px) atual + duas vizinhas de cada lado,
     *  na direcao do ultimo deslize primeiro, com dedupe: a
     *  troca seguinte ja nasce com a previa pronta mesmo em
     *  sequencia rapida. Decode fora da UI, na fila propria. */
    private String previewKey(Store.ImageItem item) {
        return item.id + ":" + host.store.imageFile(item).lastModified();
    }

    private boolean keyInWindow(String key) {
        for (int i = Math.max(0, index - 2);
                i <= Math.min(list.size() - 1, index + 2); i++) {
            if (ViewerSwipePolicy.inPreloadWindow(i, index)
                    && key.startsWith(list.get(i).item.id + ":")) {
                return true;
            }
        }
        return false;
    }

    private boolean bitmapInUse(Bitmap bmp) {
        if (bmp == null) return false;
        if (previewCache.containsValue(bmp)) return true;
        ImageView[] views = {zoom, prevPreviewView, nextPreviewView};
        for (ImageView view : views) {
            if (view != null
                    && view.getDrawable() instanceof android.graphics
                            .drawable.BitmapDrawable
                    && ((android.graphics.drawable.BitmapDrawable)
                            view.getDrawable()).getBitmap() == bmp) {
                return true;
            }
        }
        return false;
    }

    private void loadPreviews(final ImageView prevPreview,
                              final ImageView nextPreview) {
        java.util.Set<String> keep = new java.util.HashSet<>();
        keep.add(previewKey(image));
        // imediatas ganham a vista da previa; segundas so cache
        for (int direction = -1; direction <= 1; direction += 2) {
            int target = index + direction;
            if (target < 0 || target >= list.size()) {
                // ponta da lista: previa sem vizinha nao guarda
                // bitmap velho (arrastar na ponta revelava a
                // imagem errada como faixa lateral)
                ImageView stale = direction < 0
                        ? prevPreview : nextPreview;
                if (stale.getDrawable() != null) {
                    stale.setImageBitmap(null);
                }
                continue;
            }
            ImageRef ref = list.get(target);
            keep.add(previewKey(ref.item));
            Bitmap cached = previewCache.get(previewKey(ref.item));
            ImageView preview =
                    direction < 0 ? prevPreview : nextPreview;
            if (cached != null && !cached.isRecycled()) {
                if (preview.getDrawable() == null
                        || !(preview.getDrawable() instanceof
                                android.graphics.drawable.BitmapDrawable)
                        || ((android.graphics.drawable.BitmapDrawable)
                                preview.getDrawable()).getBitmap()
                                != cached) {
                    preview.setImageBitmap(cached);
                }
            } else {
                Bitmap thumb = cachedThumb(ref.item);
                if (thumb != null && !thumb.isRecycled()) {
                    // miniatura ja segura a previa enquanto o
                    // 1280 nao chega: deslize nunca revela vazio
                    preview.setImageBitmap(thumb);
                }
            }
        }
        for (int offset : ViewerSwipePolicy.preloadOffsets(
                lastSwipeDirection)) {
            int target = index + offset;
            if (target < 0 || target >= list.size()) continue;
            final ImageRef ref = list.get(target);
            final String key = previewKey(ref.item);
            keep.add(key);
            if (previewCache.containsKey(key)
                    || !previewLoading.add(key)) {
                continue; // pronta ou ja carregando: sem duplicar
            }
            final int decodeGeneration = generation;
            try {
                viewerPool().execute(() -> {
                    Bitmap bitmap = ImageUtil.decodeSampled(
                            host.store.imageFile(ref.item), 1280);
                    host.runOnUiThread(() -> {
                        previewLoading.remove(key);
                        if (bitmap == null) return;
                        // deslize rapido mudou o centro: se ainda
                        // esta na janela, guarda (antes reciclava
                        // e a proxima troca esperava de novo)
                        if (!open || decodeGeneration != generation
                                || !keyInWindow(key)) {
                            if (!bitmapInUse(bitmap)) bitmap.recycle();
                            return;
                        }
                        Bitmap old = previewCache.put(key, bitmap);
                        if (old != null && old != bitmap
                                && !bitmapInUse(old)) {
                            old.recycle();
                        }
                        int at = ViewerSequence.indexOf(list, ref.item);
                        if (at == index - 1) {
                            prevPreview.setImageBitmap(bitmap);
                        } else if (at == index + 1) {
                            nextPreview.setImageBitmap(bitmap);
                        }
                    });
                });
            } catch (RuntimeException e) {
                previewLoading.remove(key);
            }
        }
        java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it =
                previewCache.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, Bitmap> e = it.next();
            if (!keep.contains(e.getKey())) {
                it.remove();
                Bitmap bmp = e.getValue();
                if (bmp != null && !bitmapInUse(bmp)) {
                    bmp.recycle();
                }
            }
        }
    }

    void show() {
        // render com o visualizador aberto na MESMA imagem nao
        // reconstrói a camada (perdia zoom/posicao): so atualiza
        // titulo/botao de notas no lugar
        if (open && overlay != null && overlay.getParent() != null
                && image != null && image.id != null
                && image.id.equals(shownImageId)
                && index == shownIndex
                && host.contentFrame != null
                && host.contentFrame.getWidth() == shownWidth
                && host.contentFrame.getHeight() == shownHeight
                && shownChrome == (Ui.BG * 31 + Ui.ACCENT)
                && !openAnimPending && enterDirection == 0) {
            if (notesButton != null) {
                notesButton.setText(
                        image.hasNote() ? "✎ Notas" : "+ Notas");
            }
            return;
        }
        // camada sobre a grade VIVA: fechar só remove a camada e a
        // grade já está lá, sem reconstruir/recarregar tudo (era a
        // pausa/travada ao fechar a imagem)
        if (overlay != null && overlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlay.getParent()).removeView(overlay);
        }
        FrameLayout frameLayout = new FrameLayout(host);
        frameLayout.setClickable(true);
        frameLayout.setFocusable(true);
        overlay = frameLayout;
        frameLayout.setBackgroundColor(-16777216);
        // Fundo: tela anterior desfocada (vidro fosco do menu) com
        // véu escuro, em vez de preto seco — a imagem abre "sobre"
        // a grade.
        ViewerViews.Backdrop backdrop = ViewerViews.addBackdrop(
                host, frameLayout, backdropBitmap, openAnimPending);
        if (backdrop != null) {
            backdropView = backdrop.image;
            veilView = backdrop.veil;
        }
        // Prévias da anterior/próxima atrás da atual: reveladas
        // conforme o deslize, como nos apps sociais.
        final ImageView prevPreview =
                ViewerViews.addPreview(host, frameLayout);
        final ImageView nextPreview =
                ViewerViews.addPreview(host, frameLayout);
        prevPreviewView = prevPreview;
        nextPreviewView = nextPreview;
        final ZoomImageView zoomImageView = new ZoomImageView(host);
        zoom = zoomImageView;
        frameLayout.addView(zoomImageView,
                new FrameLayout.LayoutParams(-1, -1));
        final ZoomImageView.OnSwipePageListener pageListener =
                ViewerViews.swipeListener(
                zoomImageView, prevPreview, nextPreview,
                new ViewerViews.SwipeHost() {
                    @Override public boolean canSwipe(int direction) {
                        return ViewerSequence.canSwipe(
                                list, index, direction);
                    }
                    @Override public void onSwipePage(int direction) {
                        swipeTo(direction);
                    }
                });
        zoomImageView.setOnSwipePageListener(
                new ZoomImageView.OnSwipePageListener() {
                    @Override public boolean canSwipe(int direction) {
                        return pageListener.canSwipe(direction);
                    }
                    private float lastChromeAlpha = Float.NaN;
                    private boolean chromeAnimCancelled = false;
                    @Override public void onSwipeProgress(float dx, boolean revealNeighbor) {
                        pageListener.onSwipeProgress(dx, revealNeighbor);
                        // chrome no mesmo quadro do deslize:
                        // titulo/dica/progresso somem cedo em vez
                        // de vazar sobre a imagem vizinha. Cancelar
                        // animador e reaplicar alpha a CADA evento
                        // era trabalho por quadro no hold: cancela
                        // uma vez ao sair do repouso e so reaplica
                        // quando o alpha muda de verdade.
                        float alpha = ViewerSwipePolicy.chromeAlpha(
                                dx, zoomImageView.getWidth());
                        if (dx == 0f) chromeAnimCancelled = false;
                        else if (!chromeAnimCancelled) {
                            chromeAnimCancelled = true;
                            if (topBar != null) {
                                topBar.animate().cancel();
                            }
                            if (hint != null) hint.animate().cancel();
                            if (dotsButton != null) {
                                dotsButton.animate().cancel();
                            }
                        }
                        if (Math.abs(alpha - lastChromeAlpha) < 0.004f
                                && dx != 0f) return;
                        lastChromeAlpha = alpha;
                        if (topBar != null) topBar.setAlpha(alpha);
                        if (hint != null) hint.setAlpha(alpha);
                        if (progressView != null) {
                            progressView.setAlpha(alpha);
                        }
                        if (dotsButton != null) {
                            dotsButton.setAlpha(alpha);
                        }
                    }
                    @Override public void onSwipePage(int direction) {
                        pageListener.onSwipePage(direction);
                    }
                });
        final ProgressBar progressBar = new ProgressBar(host);
        progressView = progressBar;
        FrameLayout.LayoutParams layoutParams =
                new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 17;
        frameLayout.addView(progressBar, layoutParams);
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        FrameLayout.LayoutParams layoutParams2 =
                new FrameLayout.LayoutParams(-1, -2);
        layoutParams2.gravity = 48;
        layoutParams2.setMargins(host.dp(16), host.dp(16), host.dp(16), 0);
        linearLayout.setLayoutParams(layoutParams2);
        String str = ViewerSequence.title(image, topic);
        TextView text = host.text(str, 14.0f, Ui.TEXT_DIM, true);
        titleView = text;
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = host.bigButton("+ Prancheta", false);
        LinearLayout.LayoutParams layoutParams3 =
                new LinearLayout.LayoutParams(-2, host.dp(52));
        layoutParams3.rightMargin = host.dp(8);
        bigButton.setLayoutParams(layoutParams3);
        bigButton.setOnClickListener(
                view -> host.chooseBoardForImage(image));
        bigButton.setVisibility(8); // recolhido p/ submenu ☰
        boardButton = bigButton;
        linearLayout.addView(bigButton);
        Button externalEditButton = host.bigButton("🎨 Editar no Lightroom", false);
        LinearLayout.LayoutParams extLp =
                new LinearLayout.LayoutParams(-2, host.dp(52));
        extLp.rightMargin = host.dp(8);
        externalEditButton.setLayoutParams(extLp);
        externalEditButton.setOnClickListener(view -> {
            try {
                if (image.fileName == null || image.fileName.isEmpty()
                        || !host.store.imageFile(image).isFile()) {
                    host.toast("Não achei o arquivo desta foto no aparelho.");
                    return;
                }
                android.net.Uri uri = android.net.Uri.parse(
                        "content://com.victor.victorcria.novo.pdf/img/"
                                + android.net.Uri.encode(image.fileName));
                android.content.Intent intent = new android.content.Intent(
                        android.content.Intent.ACTION_EDIT);
                intent.setDataAndType(uri, "image/*");
                intent.addFlags(android.content.Intent
                        .FLAG_GRANT_READ_URI_PERMISSION
                        | android.content.Intent
                        .FLAG_GRANT_WRITE_URI_PERMISSION);
                intent.setClipData(android.content.ClipData
                        .newRawUri("foto", uri));
                // Direto no Lightroom, sem seletor, quando instalado.
                intent.setPackage("com.adobe.lrmobile");
                if (intent.resolveActivity(host.getPackageManager())
                        != null) {
                    try {
                        host.startActivity(intent);
                        return;
                    } catch (Exception ignored) {
                        // Lightroom presente mas recusou: cai no seletor.
                    }
                }
                intent.setPackage(null);
                if (intent.resolveActivity(host.getPackageManager())
                        == null) {
                    host.toast("Nenhum editor de imagem (ex.: Lightroom) encontrado no aparelho.");
                    return;
                }
                host.startActivity(android.content.Intent.createChooser(
                        intent, "Editar imagem com"));
            } catch (Exception e) {
                host.toast("Nenhum editor de imagem (ex.: Lightroom) encontrado no aparelho.");
            }
        });
        externalEditButton.setVisibility(8);
        editButton = externalEditButton;
        linearLayout.addView(externalEditButton);
        Button bigButton2 = host.bigButton(
                image.hasNote() ? "✎ Notas" : "+ Notas", false);
        LinearLayout.LayoutParams layoutParams4 =
                new LinearLayout.LayoutParams(-2, host.dp(52));
        layoutParams4.rightMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams4);
        bigButton2.setOnClickListener(view -> host.openNotes(
                image, () -> host.render()));
        bigButton2.setVisibility(8);
        notesButton = bigButton2;
        linearLayout.addView(bigButton2);
        // sem botão no topo: o único é o ☰ do canto
        // inferior direito (abaixo), tile de vidro
        // sem fechar/voltar: gesto nativo fecha o visualizador
        frameLayout.addView(linearLayout);
        topBar = linearLayout;
        String hintText = ViewerSequence.hint(index, list.size());
        TextView text2 = host.text(hintText, 13.0f, Ui.TEXT_DIM, false);
        text2.setGravity(17);
        FrameLayout.LayoutParams layoutParams5 =
                new FrameLayout.LayoutParams(-1, -2);
        layoutParams5.gravity = 80;
        layoutParams5.setMargins(host.dp(16), 0, host.dp(16), host.dp(16));
        layoutParams5.setMargins(host.dp(16), 0, host.dp(84),
                host.dp(16));
        frameLayout.addView(text2, layoutParams5);
        hint = text2;
        // único ☰ no canto inferior direito: com a imagem
        // aberta ele abre as opções DA IMAGEM (o mesmo botão
        // do feed abre as opções da aba sem imagem aberta)
        Button dots = host.bigButton("☰", false);
        dots.setTextSize(26.0f);
        dots.setContentDescription("Funções da imagem");
        dots.setBackground(UiChrome.buttonBg(null, Design.TILE_RADIUS_DP + 4, false, false));
        FrameLayout.LayoutParams dotsLp =
                new FrameLayout.LayoutParams(host.dp(60),
                        host.dp(60),
                        android.view.Gravity.BOTTOM
                                | android.view.Gravity.END);
        dotsLp.setMargins(0, 0, host.dp(14), host.dp(14));
        dots.setLayoutParams(dotsLp);
        dots.setElevation(host.dp(20));
        dots.setOnClickListener(view -> {
            if (MenuChromePolicy.dotsAction(open)
                    == MenuChromePolicy.DOTS_IMAGE) {
                host.showTabSubmenu();
            }
        });
        frameLayout.addView(dots);
        dotsButton = dots;
        // Pinterest: relacionadas da mesma pasta em folha
        // expansivel, sem encolher a imagem aberta
        Button related = host.bigButton("Mais desta pasta", false);
        related.setContentDescription("Mais desta pasta");
        FrameLayout.LayoutParams relLp =
                new FrameLayout.LayoutParams(-2, host.dp(48),
                        android.view.Gravity.BOTTOM
                                | android.view.Gravity.START);
        relLp.setMargins(host.dp(14), 0, 0, host.dp(64));
        related.setLayoutParams(relLp);
        related.setElevation(host.dp(20));
        final FrameLayout overlayRoot = frameLayout;
        related.setOnClickListener(v -> showRelatedSheet(overlayRoot));
        frameLayout.addView(related);
        hintView = text2;
        host.contentFrame.addView(frameLayout,
                new FrameLayout.LayoutParams(-1, -1));
        shownImageId = image == null ? null : image.id;
        shownIndex = index;
        shownWidth = host.contentFrame.getWidth();
        shownHeight = host.contentFrame.getHeight();
        shownChrome = Ui.BG * 31 + Ui.ACCENT;
        // Prévia já no lugar (veio do deslize): mostra na hora, sem
        // piscada, enquanto a alta resolução carrega por cima.
        Bitmap enterBitmap = enterBitmapId != null
                && enterBitmapId.equals(previewKey(image))
                ? previewCache.get(enterBitmapId) : null;
        if (enterBitmap != null) {
            zoomImageView.setImageBitmap(enterBitmap);
            zoomImageView.resetZoom();
            progressBar.setVisibility(8);
            enterBitmapId = null;
            enterDirection = 0;
        } else if (openAnimPending && fromBitmap != null
                && !fromBitmap.isRecycled()) {
            // miniatura já visível para o zoom de abertura não
            // começar vazio; a alta resolução entra por cima
            zoomImageView.setImageBitmap(fromBitmap);
            zoomImageView.resetZoom();
            progressBar.setVisibility(8);
        }
        if (openAnimPending) {
            openAnimPending = false;
            final Rect from = fromRect;
            TransitionAnim.applyEnter(host, linearLayout, 1, true,
                    Motion.CAT_IMAGEM);
            TransitionAnim.applyEnter(host, text2, 1, true,
                    Motion.CAT_IMAGEM);
            TransitionAnim.applyEnter(host, dots, 1, true,
                    Motion.CAT_IMAGEM);
            ViewerAnimation.animateOpen(zoomImageView, from);
        } else if (enterDirection != 0) {
            // título/dica acompanham a passagem de imagem na
            // transição escolhida, sem corte seco sobre a foto
            TransitionAnim.applyEnter(host, linearLayout,
                    enterDirection, true, Motion.CAT_IMAGEM);
            TransitionAnim.applyEnter(host, text2,
                    enterDirection, true, Motion.CAT_IMAGEM);
            TransitionAnim.applyEnter(host, dots,
                    enterDirection, true, Motion.CAT_IMAGEM);
        }
        // abertura: hi-res primeiro na fila propria, vizinhas
        // em seguida (troca no lugar inverte: vizinhas antes)
        queueHiRes(progressBar, zoomImageView, image);
        loadPreviews(prevPreview, nextPreview);
    }

    private void onDecoded(ProgressBar progressBar, Bitmap bitmap,
                           ZoomImageView zoomImageView,
                           Store.ImageItem decodeItem) {
        // deslize rápido troca a imagem: decode atrasado não
        // sobrescreve a atual
        if (!open || decodeItem != image || zoomImageView != zoom) {
            if (bitmap != null
                    && !previewCache.containsValue(bitmap)) {
                bitmap.recycle();
            }
            return;
        }
        progressBar.setVisibility(8);
        if (bitmap == null) {
            host.toast("Não consegui abrir esta imagem.");
            dismissOverlay();
            host.render();
            return;
        }
        zoomImageView.replaceBitmapPreservingFit(bitmap);
        if (enterDirection != 0) {
            // sem prévia pronta: entra deslizando do lado certo
            zoomImageView.animateEnterFrom(enterDirection);
            enterDirection = 0;
        }
        float f = pendingZoom;
        if (f > 1.01f) {
            zoomImageView.m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(f);
            pendingZoom = 1.0f;
        }
        currentZoom = zoomImageView.zoomFactor();
    }

    /** Remove só a camada do visualizador; a grade embaixo continua
     *  viva e intacta, sem recarregar (sem render()). */
    void dismissOverlay() {
        generation++;
        open = false;
        closing = false;
        shownImageId = null;
        shownIndex = -1;
        if (zoom != null) zoom.cancelAllAnimations();
        // sem suprimir a próxima transição: fechar sem render
        // vazava a supressão e comia a animação da troca seguinte
        if (overlay != null && overlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlay.getParent()).removeView(overlay);
        }
        overlay = null;
        host.restoreRetainedPointers();
        backdropView = null;
        veilView = null;
        // libera já: fechar evita render(), então esperar o próximo
        // render para limpar reteria prévias/backdrop à toa
        previewCache.clear();
        shutdownPool();
        prevPreviewView = null;
        nextPreviewView = null;
        progressView = null;
        titleView = null;
        hintView = null;
        dotsButton = null;
        list.clear();
        index = -1;
        zoom = null;
        fromRect = null;
        fromBitmap = null;
        openedImageId = null;
        if (backdropBitmap != null) {
            try { backdropBitmap.recycle(); } catch (Exception ignored) { }
            backdropBitmap = null;
        }
    }

    /** Fecha encolhendo de volta para a miniatura de origem. */
    void closeAnimated() {
        if (closing) return;
        closing = true;
        final ZoomImageView zv = zoom;
        final Rect from = fromRect;
        // deslizou para outra imagem ou deu zoom: encolher trocaria a
        // imagem atual pela miniatura de abertura (piscada) — fecha direto
        boolean sameImage = image != null && image.id != null
                && image.id.equals(openedImageId);
        if (zv == null || from == null || zv.getWidth() <= 0
                || zv.getTranslationX() != 0f || !sameImage
                || zv.zoomFactor() > 1.01f) {
            dismissOverlay();
            return;
        }
        ViewerAnimation.animateClose(zv, from, fromBitmap,
                topBar, hint, overlay, () -> dismissOverlay());
    }
}
