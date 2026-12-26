package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Peças visuais do visualizador: fundo desfocado com véu, prévias
 *  da anterior/próxima e o listener de deslize entre imagens.
 *  O deslize só translada/recorta as prévias (camada de
 *  hardware, sem redesenho por quadro) sobre o backdrop
 *  estacionário; visibilidade só muda quando muda. */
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
        // sem animacao: veu/backdrop tambem diretos
        if (fadeIn && ctx instanceof MainActivity
                && TransitionAnim.enabled((MainActivity) ctx)) {
            b.image.setAlpha(0f);
            b.veil.setAlpha(0f);
            b.image.animate().alpha(1f).setDuration(Motion.duration(
                            Motion.TAB_BASE_MS, Motion.CAT_IMAGEM))
                    .setInterpolator(MotionCurves.OUT).start();
            b.veil.animate().alpha(1f).setDuration(Motion.duration(
                            Motion.TAB_BASE_MS, Motion.CAT_IMAGEM))
                    .setInterpolator(MotionCurves.OUT).start();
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
        preview.setAlpha(0f);
        preview.setTranslationX(100000f);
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
            private ImageView shownPreview = null;
            @Override public boolean canSwipe(int direction) {
                return host.canSwipe(direction);
            }
                        private void hide(ImageView preview) {
                // ja escondida: nao tocar em nada. Antes cada
                // evento do dedo reaplicava alpha/translacao/
                // escala/camada na previa escondida, invalidando
                // a tela no meio do gesto
                if (shownPreview != preview
                        && preview.getVisibility() == 8) return;
                if (shownPreview == preview) shownPreview = null;
                // defesa em profundidade: GONE + alpha 0 + fora da
                // tela + sem camada de hardware (camada cacheada já
                // vazou fragmento nítido no letterbox mesmo GONE)
                preview.setVisibility(8);
                preview.setAlpha(0f);
                preview.setTranslationX(100000f);
                preview.setTranslationY(0f);
                preview.setScaleX(1f);
                preview.setScaleY(1f);
                preview.setRotationY(0f);
                preview.setClipBounds(null);
                preview.setLayerType(View.LAYER_TYPE_NONE, null);
                preview.setBackground(null);
            }
            private void show(ImageView preview, float dx,
                              int direction) {
                // previa COLADA na atual (borda com borda, mesma
                // velocidade 1:1) e RECORTADA a faixa ja exposta:
                // o letterbox das duas paginas e transparente e
                // mostra o backdrop+veu ESTACIONARIOS de tras —
                // fundo parado de verdade, sem placa opaca com
                // veu dobrado (faixa escura lateral) e sem
                // redesenhar placa de tela cheia a cada quadro
                // (a placa compensava o fundo com invalidateSelf
                // por evento: as duas camadas de tela cheia eram
                // redesenhadas no hold, imagem pirando e gesto
                // pesado). Por quadro so mudam translationX e
                // clipBounds, propriedades do compositor: a
                // camada cacheada nao redesenha.
                int width = Math.max(1, zoom.getWidth());
                float offset = ViewerSwipePolicy
                        .previewOffset(dx, direction, width);
                preview.setTranslationX(offset);
                int h = Math.max(1, preview.getHeight());
                // Rect novo a cada quadro: reusar o mesmo objeto
                // fazia o clipBounds nao invalidar a camada e a
                // faixa da vizinha ficar com a largura velha
                preview.setClipBounds(new Rect(
                        ViewerSwipePolicy.previewClipLeft(
                                dx, direction, width), 0,
                        ViewerSwipePolicy.previewClipRight(
                                dx, direction, width), h));
                if (shownPreview != preview) {
                    // identidade/camada so na virada para visivel,
                    // nao a cada evento do dedo
                    shownPreview = preview;
                    preview.setTranslationY(0f);
                    preview.setAlpha(1f);
                    preview.setScaleX(1f);
                    preview.setScaleY(1f);
                    preview.setRotationY(0f);
                    preview.setBackground(null);
                    preview.setLayerType(
                            View.LAYER_TYPE_HARDWARE, null);
                    preview.setVisibility(0);
                }
            }
            @Override public void onSwipeProgress(float dx, boolean revealNeighbor) {
                int width = zoom.getWidth();
                // sem placa na atual: letterbox transparente
                // sobre o backdrop estacionario, deslizando ou
                // parado (fundo nao se move nem escurece)
                if (zoom.getBackground() != null) {
                    zoom.setBackground(null);
                }
                // sem vizinha nessa direcao (ponta da lista,
                // resistencia elastica) nenhuma previa aparece:
                // antes a previa sem bitmap/velha virava faixa
                // escura lateral ao arrastar e segurar na ponta
                // vizinha NUNCA durante arrasto/segurar/retorno:
                // so no assentamento da troca ela entra colada.
                // Antes a faixa dela aparecia a direita com a
                // costura dura enquanto ele segurava a imagem
                if (!revealNeighbor || width == 0 || dx == 0f) {
                    hide(prevPreview);
                    hide(nextPreview);
                } else if (dx < 0) {
                    hide(prevPreview);
                    if (host.canSwipe(1)) show(nextPreview, dx, 1);
                    else hide(nextPreview);
                } else {
                    hide(nextPreview);
                    if (host.canSwipe(-1)) show(prevPreview, dx, -1);
                    else hide(prevPreview);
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
