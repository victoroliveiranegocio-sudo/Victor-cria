package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

/** Animações de abertura/fechamento do visualizador: zoom a partir
 *  da miniatura e encolhimento de volta, casando a escala com a
 *  miniatura (MathUtil.viewerThumbScale). No fechamento o fundo
 *  desfocado esmaece no MESMO relógio do encolhimento: a tela de
 *  baixo já está viva e posicionada, então segurá-lo opaco até o
 *  fim escondia o feed atrás de uma espera escura (retorno meio
 *  atrasado do vídeo dele) e só no último quadro o feed surgia. */
final class ViewerAnimation {
    private ViewerAnimation() { }

    /** Abertura: nasce no tamanho/posição da miniatura e cresce até
     *  o espaço natural; sem origem, zoom/fade central suave. */
    static void animateOpen(final ZoomImageView zoom, final Rect from) {
        // transform inicial ANTES do primeiro quadro: com zoom.post o
        // runnable podia rodar depois do primeiro desenho e a imagem
        // aparecia 1 quadro em tela cheia antes de encolher p/ a
        // miniatura. Já medido: aplica já; senão, OnPreDraw (roda
        // após o layout e antes do desenho) que se remove ao disparar.
        if (zoom.getWidth() > 0 && zoom.getHeight() > 0) {
            startOpen(zoom, from);
            return;
        }
        // esconde até o preDraw aplicar o transform: se algum quadro
        // escapar antes, é invisível em vez de tela cheia
        zoom.setAlpha(0f);
        final boolean[] started = {false};
        zoom.getViewTreeObserver().addOnPreDrawListener(
                new ViewTreeObserver.OnPreDrawListener() {
                    @Override public boolean onPreDraw() {
                        if (started[0]) return true;
                        if (zoom.getWidth() <= 0 || zoom.getHeight() <= 0) {
                            return true; // ainda sem layout: espera o próximo
                        }
                        started[0] = true;
                        ViewTreeObserver obs = zoom.getViewTreeObserver();
                        if (obs.isAlive()) obs.removeOnPreDrawListener(this);
                        startOpen(zoom, from);
                        return true;
                    }
                });
    }

    private static void startOpen(final ZoomImageView zoom, final Rect from) {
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
            // zoom in + fade sincronizados, mesmo relogio
            zoom.setAlpha(0f);
        } else {
            zoom.setScaleX(0.92f);
            zoom.setScaleY(0.92f);
            zoom.setAlpha(0f);
        }
        zoom.animate()
                .scaleX(1f).scaleY(1f)
                .translationX(0f).translationY(0f).alpha(1f)
                .setDuration(Motion.duration(Motion.TAB_BASE_MS,
                        Motion.CAT_IMAGEM))
                .setInterpolator(MotionCurves.OUT)
                .withEndAction(zoom::hideSwipePreviews)
                .start();
    }

    /** Fechamento: encolhe a miniatura leve de volta à origem.
     *  Barras somem no início e fundo/véu/prévias esmaecem junto,
     *  revelando o feed já posicionado desde o primeiro quadro —
     *  sem tela escura/vazia no meio. Ao assentar exatamente sobre
     *  a miniatura, chama onDone (remove a camada). */
    static void animateClose(ZoomImageView zv, Rect from,
                             Bitmap fromBitmap, View topBar, View hint,
                             ViewGroup overlay, Runnable onDone) {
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
        // zoom out + fade sincronizados com o fundo, mesmo
        // relogio da abertura; camada hardware segura o custo
        zv.setAlpha(1f);
        zv.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (topBar != null) topBar.setVisibility(8);
        if (hint != null) hint.setVisibility(8);
        long dur = Motion.duration(Motion.TAB_BASE_MS,
                Motion.CAT_IMAGEM); // mesmo relogio da abertura
        if (overlay != null) {
            // fundo preto da camada sai já: quem esmaece é o
            // desfoque/véu por cima dele, revelando o feed vivo
            overlay.setBackgroundColor(0);
            for (int i = 0; i < overlay.getChildCount(); i++) {
                View child = overlay.getChildAt(i);
                if (child == zv || child == topBar
                        || child == hint) continue;
                child.animate().cancel();
                child.animate().alpha(0f).setDuration(dur)
                        .setInterpolator(MotionCurves.OUT)
                        .start();
            }
        }
        float[] sc = MathUtil.viewerThumbScale(zv, from);
        zv.animate()
                .scaleX(sc[0])
                .scaleY(sc[1])
                .translationX(from.centerX() - w / 2f)
                .translationY(from.centerY() - h / 2f)
                .alpha(0f)
                .setDuration(dur)
                .setInterpolator(MotionCurves.OUT)
                .withEndAction(onDone)
                .start();
    }
}
