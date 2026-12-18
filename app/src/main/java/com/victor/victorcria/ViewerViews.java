package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Peças visuais do visualizador: fundo desfocado com véu, prévias
 *  da anterior/próxima e o listener de deslize entre imagens.
 *  Extraído da MainActivity sem mudar comportamento: o deslize só
 *  translada as prévias (camada de hardware), visibilidade só muda
 *  quando muda — era fonte da tremulação. */
final class ViewerViews {
    private ViewerViews() { }

    static final class Backdrop {
        ImageView image;
        View veil;
    }

    /** Fundo: tela anterior desfocada (vidro fosco) com véu escuro.
     *  Null se não há bitmap válido. Na abertura, entra com fade. */
    static Backdrop addBackdrop(Context ctx, FrameLayout parent,
                                Bitmap bitmap, boolean fadeIn) {
        if (bitmap == null || bitmap.isRecycled()) return null;
        Backdrop b = new Backdrop();
        b.image = new ImageView(ctx);
        b.image.setImageBitmap(bitmap);
        b.image.setScaleType(ImageView.ScaleType.FIT_XY);
        parent.addView(b.image, new FrameLayout.LayoutParams(-1, -1));
        b.veil = new View(ctx);
        b.veil.setBackgroundColor(0x66000000);
        parent.addView(b.veil, new FrameLayout.LayoutParams(-1, -1));
        if (fadeIn) {
            b.image.setAlpha(0f);
            b.veil.setAlpha(0f);
            b.image.animate().alpha(1f).setDuration(300L).start();
            b.veil.animate().alpha(1f).setDuration(300L).start();
        }
        return b;
    }

    /** Prévia da anterior/próxima atrás da atual, revelada no deslize.
     *  Nasce escondida E fora da tela: prévia visível com
     *  translationX 0 aparecia nos cantos de letterbox da atual. */
    static ImageView addPreview(Context ctx, FrameLayout parent) {
        ImageView preview = new ImageView(ctx);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setVisibility(8);
        preview.setTranslationX(100000f);
        preview.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        parent.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        return preview;
    }

    interface SwipeHost {
        boolean canSwipe(int direction);
        void onSwipePage(int direction);
    }

    static ZoomImageView.OnSwipePageListener swipeListener(
            final ZoomImageView zoom, final ImageView prevPreview,
            final ImageView nextPreview, final SwipeHost host) {
        return new ZoomImageView.OnSwipePageListener() {
            @Override public boolean canSwipe(int direction) {
                return host.canSwipe(direction);
            }
            private void hide(ImageView preview) {
                if (preview.getVisibility() != 8) {
                    preview.setVisibility(8);
                }
                // escondida sempre fora da tela: se voltar a ficar
                // visível sem novo progresso, não aparece no letterbox
                preview.setTranslationX(100000f);
            }
            @Override public void onSwipeProgress(float dx) {
                int width = zoom.getWidth();
                if (width == 0 || dx == 0f) {
                    hide(prevPreview);
                    hide(nextPreview);
                } else if (dx < 0) {
                    hide(prevPreview);
                    // posição fora da tela ANTES de mostrar
                    nextPreview.setTranslationX(width + dx);
                    if (nextPreview.getVisibility() != 0) {
                        nextPreview.setVisibility(0);
                    }
                } else {
                    hide(nextPreview);
                    prevPreview.setTranslationX(-width + dx);
                    if (prevPreview.getVisibility() != 0) {
                        prevPreview.setVisibility(0);
                    }
                }
            }
            @Override public void onSwipePage(int direction) {
                // trocou de página: as prévias somem na hora (o
                // progresso pode não voltar a 0, e a prévia visível
                // com translationX antigo vazava atrás da nova atual)
                hide(prevPreview);
                hide(nextPreview);
                host.onSwipePage(direction);
            }
        };
    }
}
