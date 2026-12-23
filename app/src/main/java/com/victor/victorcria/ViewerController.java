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
    boolean open = false;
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
        enterDirection = direction;
        String key = previewKey(ref.item);
        enterBitmapId = previewCache.containsKey(key) ? key : null;
        // passagem imagem→imagem já animou no deslize, nos dois
        // lados e na transição escolhida: o render não anima de
        // novo por cima (era movimento duplo/piscada)
        host.suppressNextTransition = true;
        host.render();
    }

    /** Carrega (1280px) as prévias da anterior/próxima e poda o
     *  cache para só atual + vizinhas, sem estourar a memória. */
    private String previewKey(Store.ImageItem item) {
        return item.id + ":" + host.store.imageFile(item).lastModified();
    }

    private void loadPreviews(final ImageView prevPreview,
                              final ImageView nextPreview) {
        final String currentId = image.id;
        java.util.Set<String> keep = new java.util.HashSet<>();
        keep.add(previewKey(image));
        for (int direction = -1; direction <= 1; direction += 2) {
            int target = index + direction;
            if (target < 0 || target >= list.size()) continue;
            final ImageRef ref = list.get(target);
            final String key = previewKey(ref.item);
            keep.add(key);
            final ImageView preview =
                    direction < 0 ? prevPreview : nextPreview;
            Bitmap cached = previewCache.get(key);
            if (cached != null) {
                preview.setImageBitmap(cached);
                continue;
            }
            host.thumbPool.execute(() -> {
                Bitmap bitmap = ImageUtil.decodeSampled(
                        host.store.imageFile(ref.item), 1280);
                if (bitmap == null) return;
                host.runOnUiThread(() -> {
                    if (!open || image == null
                            || !currentId.equals(image.id)) {
                        if (!previewCache.containsValue(bitmap)) {
                            bitmap.recycle();
                        }
                        return;
                    }
                    previewCache.put(key, bitmap);
                    preview.setImageBitmap(bitmap);
                });
            });
        }
        java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it =
                previewCache.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, Bitmap> e = it.next();
            if (!keep.contains(e.getKey())) {
                it.remove();
                Bitmap bmp = e.getValue();
                if (bmp != null && !previewCache.containsValue(bmp)
                        && (zoom == null
                                || !(zoom.getDrawable()
                                        instanceof android.graphics
                                                .drawable.BitmapDrawable)
                                || ((android.graphics.drawable
                                        .BitmapDrawable) zoom
                                        .getDrawable()).getBitmap()
                                        != bmp)) {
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
        final ZoomImageView zoomImageView = new ZoomImageView(host);
        zoom = zoomImageView;
        frameLayout.addView(zoomImageView,
                new FrameLayout.LayoutParams(-1, -1));
        zoomImageView.setOnSwipePageListener(ViewerViews.swipeListener(
                zoomImageView, prevPreview, nextPreview,
                new ViewerViews.SwipeHost() {
                    @Override public boolean canSwipe(int direction) {
                        return ViewerSequence.canSwipe(
                                list, index, direction);
                    }
                    @Override public void onSwipePage(int direction) {
                        swipeTo(direction);
                    }
                }));
        final ProgressBar progressBar = new ProgressBar(host);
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
        // ☰ sempre presente: volta à tela de navegação p/ outra aba
        Button menuButton = host.bigButton("☰", false);
        menuButton.setTextSize(20.0f);
        LinearLayout.LayoutParams menuLp =
                new LinearLayout.LayoutParams(host.dp(52), host.dp(52));
        menuLp.rightMargin = host.dp(8);
        menuButton.setLayoutParams(menuLp);
        menuButton.setOnClickListener(view -> host.showTabSubmenu());
        linearLayout.addView(menuButton);
        Button bigButton3 = host.bigButton("✕ Fechar", false);
        bigButton3.setLayoutParams(
                new LinearLayout.LayoutParams(-2, host.dp(52)));
        bigButton3.setOnClickListener(view -> closeAnimated());
        linearLayout.addView(bigButton3);
        frameLayout.addView(linearLayout);
        topBar = linearLayout;
        String hintText = ViewerSequence.hint(index, list.size());
        TextView text2 = host.text(hintText, 13.0f, Ui.TEXT_DIM, false);
        text2.setGravity(17);
        FrameLayout.LayoutParams layoutParams5 =
                new FrameLayout.LayoutParams(-1, -2);
        layoutParams5.gravity = 80;
        layoutParams5.setMargins(host.dp(16), 0, host.dp(16), host.dp(16));
        frameLayout.addView(text2, layoutParams5);
        hint = text2;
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
            TransitionAnim.applyEnter(host, linearLayout, 1, true);
            TransitionAnim.applyEnter(host, text2, 1, true);
            ViewerAnimation.animateOpen(zoomImageView, from);
        } else if (enterDirection != 0) {
            // título/dica acompanham a passagem de imagem na
            // transição escolhida, sem corte seco sobre a foto
            TransitionAnim.applyEnter(host, linearLayout,
                    enterDirection, true);
            TransitionAnim.applyEnter(host, text2,
                    enterDirection, true);
        }
        // decode principal PRIMEIRO na fila do thumbPool: as prévias
        // das vizinhas entravam antes e atrasavam justamente a
        // imagem que o usuário está esperando ver
        final Store.ImageItem decodeItem = image;
        final int decodeGeneration = generation;
        host.thumbPool.execute(() -> {
            Bitmap decodeSampled = ImageUtil.decodeSampled(
                    host.store.imageFile(decodeItem), VIEWER_MAX_SIZE);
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
                topBar, hint, () -> dismissOverlay());
    }
}
