package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

/** Desfoque de fundo (vidro fosco) usado no menu, na abertura de
 *  imagem e na tela de início. Extraído da MainActivity na
 *  refatoração de arquitetura: uma responsabilidade por arquivo. */
public final class BlurUtil {
    private BlurUtil() { }

    /** Captura a view em 1/8 do tamanho e desfoca. Null se a view
     *  ainda não tem tamanho (antes do layout). */
    public static Bitmap captureBlurred(View src, int bgColor) {
        return captureBlurredExcluding(src, bgColor);
    }

    /** Captura a raiz atual (tema, foto de fundo e layout vigentes)
     *  sem as camadas excluídas — ex.: menu/splash fora do fundo do
     *  próprio menu; splash fora, mas menu atual dentro, no fundo
     *  da abertura. A exclusão é só durante o desenho síncrono no
     *  bitmap: nada pisca na tela e a visibilidade volta igual. */
    public static Bitmap captureBlurredExcluding(View src, int bgColor,
                                                 View... excluded) {
        int[] visibility = new int[excluded == null ? 0 : excluded.length];
        try {
            if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) {
                return null;
            }
            if (excluded != null) {
                for (int i = 0; i < excluded.length; i++) {
                    if (excluded[i] == null) continue;
                    visibility[i] = excluded[i].getVisibility();
                    excluded[i].setVisibility(View.INVISIBLE);
                }
            }
            int w = Math.max(24, src.getWidth() / 8);
            int h = Math.max(24, src.getHeight() / 8);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(bgColor);
            canvas.scale((float) w / src.getWidth(),
                    (float) h / src.getHeight());
            src.draw(canvas);
            boxBlur(bmp, 3);
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            if (excluded != null) {
                for (int i = 0; i < excluded.length; i++) {
                    if (excluded[i] != null) {
                        excluded[i].setVisibility(visibility[i]);
                    }
                }
            }
        }
    }

    /** Box blur simples sobre bitmap pequeno (2 passadas = suave). */
    public static void boxBlur(Bitmap bmp, int radius) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int xx = Math.max(0, Math.min(w - 1, x + k));
                    int c = px[y * w + xx];
                    a += Color.alpha(c); r += Color.red(c);
                    g += Color.green(c); b += Color.blue(c); n++;
                }
                tmp[y * w + x] = Color.argb(a / n, r / n, g / n, b / n);
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int yy = Math.max(0, Math.min(h - 1, y + k));
                    int c = tmp[yy * w + x];
                    a += Color.alpha(c); r += Color.red(c);
                    g += Color.green(c); b += Color.blue(c); n++;
                }
                px[y * w + x] = Color.argb(a / n, r / n, g / n, b / n);
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
    }
}
