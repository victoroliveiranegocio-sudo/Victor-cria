package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Animações de abertura/fechamento do visualizador: zoom a partir
 *  da miniatura e encolhimento de volta, casando a escala com a
 *  miniatura (MathUtil.viewerThumbScale). Extraído da MainActivity
 *  sem mudar durações, interpoladores nem a regra de não esmaecer
 *  o fundo no fechamento (esmaecer revelava o preto e piscava). */
final class ViewerAnimation {
    private ViewerAnimation() { }

    /** Abertura: nasce no tamanho/posição da miniatura e cresce até
     *  o espaço natural; sem origem, zoom/fade central suave. */
    static void animateOpen(final ZoomImageView zoom, final Rect from) {
        zoom.post(() -> {
            int w = zoom.getWidth();
            int h = zoom.getHeight();
            if (w <= 0 || h <= 0) return;
            if (from != null && from.width() > 0 && from.height() > 0) {
                zoom.setPivotX(w / 2f);
                zoom.setPivotY(h / 2f);
                float[] sc = MathUtil.viewerThumbScale(zoom, from);
                zoom.setScaleX(sc[0]);
                zoom.setScaleY(sc[1]);
                zoom.setTranslationX(from.centerX() - w / 2f);
                zoom.setTranslationY(from.centerY() - h / 2f);
            } else {
                zoom.setScaleX(0.92f);
                zoom.setScaleY(0.92f);
                zoom.setAlpha(0f);
            }
            zoom.animate()
                    .scaleX(1f).scaleY(1f)
                    .translationX(0f).translationY(0f).alpha(1f)
                    .setDuration(340L)
                    .setInterpolator(new DecelerateInterpolator(1.6f))
                    .withEndAction(zoom::hideSwipePreviews)
                    .start();
        });
    }

    /** Fechamento: encolhe a miniatura leve de volta à origem.
     *  Barras somem no início; fundo NÃO esmaece. Ao assentar
     *  exatamente sobre a miniatura, chama onDone (remove a camada). */
    static void animateClose(ZoomImageView zv, Rect from,
                             Bitmap fromBitmap, View topBar, View hint,
                             Runnable onDone) {
        int w = zv.getWidth();
        int h = zv.getHeight();
        // encolhe a miniatura leve, não o bitmap em alta resolução:
        // escalar o grande a cada quadro era a travada do fechamento
        if (fromBitmap != null && !fromBitmap.isRecycled()) {
            zv.setImageBitmap(fromBitmap);
            zv.resetZoom();
        }
        zv.setPivotX(w / 2f);
        zv.setPivotY(h / 2f);
        // sem alpha na imagem (transparência em bitmap grande é o que
        // mais pesa)
        zv.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (topBar != null) topBar.setVisibility(8);
        if (hint != null) hint.setVisibility(8);
        float[] sc = MathUtil.viewerThumbScale(zv, from);
        zv.animate()
                .scaleX(sc[0])
                .scaleY(sc[1])
                .translationX(from.centerX() - w / 2f)
                .translationY(from.centerY() - h / 2f)
                .setDuration(220L)
                .setInterpolator(new DecelerateInterpolator(1.4f))
                .withEndAction(onDone)
                .start();
    }
}
