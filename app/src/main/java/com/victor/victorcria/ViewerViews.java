package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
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

    /** Fundo opaco da pagina do deslize: o mesmo backdrop
     *  desfocado + veu da tela, preso a pagina. Sem ele a
     *  pagina e so o bitmap ajustado (letterbox transparente):
     *  imagem mais estreita que a tela deixava a vizinha
     *  aparecer como faixa lateral e um vao de backdrop entre
     *  as duas (video dele, regressao recorrente). Com a
     *  pagina opaca de largura total, atual e vizinha sao
     *  placas coladas borda a borda, 1:1 com o dedo, e a
     *  vizinha so aparece quando a placa dela entra. */
    static Drawable pageSlab(Context ctx, Bitmap backdrop) {
        if (backdrop == null || backdrop.isRecycled()) {
            return new ColorDrawable(0xFF000000);
        }
        BitmapDrawable image = new BitmapDrawable(
                ctx.getResources(), backdrop);
        image.setGravity(android.view.Gravity.FILL);
        return new LayerDrawable(new Drawable[] {
                image, new ColorDrawable(0x66000000) });
    }

    static ZoomImageView.OnSwipePageListener swipeListener(
            final ZoomImageView zoom, final ImageView prevPreview,
            final ImageView nextPreview, final SwipeHost host,
            final Bitmap backdrop) {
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
                preview.setLayerType(View.LAYER_TYPE_NONE, null);
                preview.setBackground(null);
            }
            private void show(ImageView preview, float dx,
                              int direction) {
                // previa COLADA na atual (borda com borda, mesma
                // velocidade 1:1), opaca e em identidade: antes
                // ela entrava por fracao da largura com alpha/
                // escala/rotação proprios atras da atual que
                // encolhia, e a faixa dela vazava atraves da
                // atual e pelos cantos (video dele). Colada, no
                // fim do assentamento ela esta exatamente onde
                // a nova atual nasce: troca sem salto nem faixa.
                int width = Math.max(1, zoom.getWidth());
                preview.setTranslationX(ViewerSwipePolicy
                        .previewOffset(dx, direction, width));
                preview.setTranslationY(0f);
                preview.setAlpha(1f);
                preview.setScaleX(1f);
                preview.setScaleY(1f);
                preview.setRotationY(0f);
                if (preview.getBackground() == null) {
                    preview.setBackground(pageSlab(
                            preview.getContext(), backdrop));
                }
                if (shownPreview != preview) {
                    // camada so na virada para visivel, nao a
                    // cada evento do dedo
                    shownPreview = preview;
                    preview.setLayerType(
                            View.LAYER_TYPE_HARDWARE, null);
                    preview.setVisibility(0);
                }
            }
            @Override public void onSwipeProgress(float dx) {
                int width = zoom.getWidth();
                // placa opaca na atual so durante o deslize:
                // em repouso o letterbox mostra o backdrop da
                // tela; deslizando, a placa (mesmo backdrop+veu)
                // cobre a largura toda e nada vaza pelo lado
                if (dx == 0f) {
                    if (zoom.getBackground() != null) {
                        zoom.setBackground(null);
                    }
                } else if (zoom.getBackground() == null) {
                    zoom.setBackground(pageSlab(
                            zoom.getContext(), backdrop));
                }
                if (width == 0 || dx == 0f) {
                    hide(prevPreview);
                    hide(nextPreview);
                } else if (dx < 0) {
                    hide(prevPreview);
                    show(nextPreview, dx, 1);
                } else {
                    hide(nextPreview);
                    show(prevPreview, dx, -1);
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
