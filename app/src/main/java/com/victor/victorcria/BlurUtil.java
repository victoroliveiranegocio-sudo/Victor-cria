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
            // 1/24: captura barata o bastante para ser sincrona
            // na abertura do submenu (desfoque no 1o quadro, sem
            // gargalo); ao ampliar, o desfoque continua macio
            int w = Math.max(20, src.getWidth() / 24);
            int h = Math.max(20, src.getHeight() / 24);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(bgColor);
            canvas.scale((float) w / src.getWidth(),
                    (float) h / src.getHeight());
            src.draw(canvas);
            boxBlur(bmp, 1);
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

    /** Captura so a faixa do topo da raiz (atras do cabecalho) em
     *  1/8 e desfoca: e o vidro fosco real do cabecalho, com o
     *  conteudo rolando por baixo aparecendo borrado, nao uma cor
     *  chapada simulando transparencia. A camada excluida (o
     *  proprio cabecalho) some so durante o desenho sincrono. */
    public static Bitmap captureBlurredTopStrip(View src, int stripPx,
                                                int bgColor,
                                                View excluded) {
        int visibility = excluded == null ? View.VISIBLE
                : excluded.getVisibility();
        try {
            if (src == null || src.getWidth() <= 0
                    || src.getHeight() <= 0 || stripPx <= 0) {
                return null;
            }
            if (excluded != null) excluded.setVisibility(View.INVISIBLE);
            int w = Math.max(24, src.getWidth() / 12);
            int h = Math.max(8, stripPx / 12);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(bgColor);
            canvas.scale((float) w / src.getWidth(),
                    (float) h / stripPx);
            canvas.clipRect(0, 0, src.getWidth(), stripPx);
            src.draw(canvas);
            boxBlur(bmp, 2);
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            if (excluded != null) excluded.setVisibility(visibility);
        }
    }


    /** Cor media de um bitmap (amostrado), para tingir o vidro
     *  fosco com a cor da imagem de fundo atras dele. */
    public static int averageColor(Bitmap bmp, int fallback) {
        return averageColor(bmp, fallback, 1.0f);
    }

    /** Cor media so da faixa superior (topFraction da altura). */
    public static int averageColor(Bitmap bmp, int fallback,
                                   float topFraction) {
        try {
            if (bmp == null || bmp.isRecycled()
                    || bmp.getWidth() <= 0 || bmp.getHeight() <= 0) {
                return fallback;
            }
            int rows = Math.max(1, Math.round(bmp.getHeight()
                    * Math.max(0.05f, Math.min(1f, topFraction))));
            int stepX = Math.max(1, bmp.getWidth() / 48);
            int stepY = Math.max(1, rows / 24);
            int cols = (bmp.getWidth() + stepX - 1) / stepX;
            int[] px = new int[cols * ((rows + stepY - 1) / stepY)];
            int i = 0;
            for (int y = 0; y < rows; y += stepY) {
                for (int x = 0; x < bmp.getWidth(); x += stepX) {
                    if (i < px.length) px[i++] = bmp.getPixel(x, y);
                }
            }
            if (i < px.length) {
                int[] trimmed = new int[i];
                System.arraycopy(px, 0, trimmed, 0, i);
                px = trimmed;
            }
            return FrostedGlass.averageColor(px, fallback);
        } catch (Throwable t) {
            return fallback;
        }
    }

    /** Cor media de uma regiao da imagem de fundo (fracoes
     *  0..1): pontos de mescla dos popups, como os picos de
     *  luz da tela inicial, em vez de uma cor chapada so. */
    public static int averageColorRegion(Bitmap bmp, int fallback,
            float leftFrac, float topFrac,
            float rightFrac, float bottomFrac) {
        try {
            if (bmp == null || bmp.isRecycled()
                    || bmp.getWidth() <= 0 || bmp.getHeight() <= 0) {
                return fallback;
            }
            int x0 = Math.max(0, Math.min(bmp.getWidth() - 1,
                    Math.round(bmp.getWidth() * leftFrac)));
            int x1 = Math.max(x0 + 1, Math.min(bmp.getWidth(),
                    Math.round(bmp.getWidth() * rightFrac)));
            int y0 = Math.max(0, Math.min(bmp.getHeight() - 1,
                    Math.round(bmp.getHeight() * topFrac)));
            int y1 = Math.max(y0 + 1, Math.min(bmp.getHeight(),
                    Math.round(bmp.getHeight() * bottomFrac)));
            int stepX = Math.max(1, (x1 - x0) / 24);
            int stepY = Math.max(1, (y1 - y0) / 24);
            int cols = (x1 - x0 + stepX - 1) / stepX;
            int rows = (y1 - y0 + stepY - 1) / stepY;
            int[] px = new int[cols * rows];
            int i = 0;
            for (int y = y0; y < y1; y += stepY) {
                for (int x = x0; x < x1; x += stepX) {
                    if (i < px.length) px[i++] = bmp.getPixel(x, y);
                }
            }
            if (i < px.length) {
                int[] trimmed = new int[i];
                System.arraycopy(px, 0, trimmed, 0, i);
                px = trimmed;
            }
            return FrostedGlass.averageColor(px, fallback);
        } catch (Throwable t) {
            return fallback;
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
