package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * Miniatura com transicao em gradiente nas bordas esquerda
 * e/ou superior: em vez de corte seco contra a imagem vizinha,
 * a borda dissolve sobre ela com transparencia REAL e continua
 * (mascara de alfa LinearGradient + DST_IN, rampa suave da
 * CoverFadePolicy, mesma largura em toda emenda). Usado nas
 * capas de pasta (faixa panoramica e colagem), onde as imagens
 * se sobrepoem pela largura do gradiente — sem espacamento e
 * sem vazar o fundo entre uma e outra.
 *
 * A versao anterior desenhava 5 faixas recortadas com alfa
 * constante em cada uma: a transicao aparecia em bandas, nao
 * uniforme. Camada isolada a cada desenho (saveLayer) tambem
 * nao volta: estourava memoria ao rolar com muitas pastas.
 * Aqui a mascara e aplicada UMA vez sobre uma copia em cache
 * do tamanho da miniatura, refeita so quando a imagem, o
 * tamanho ou o fade mudam; desenhar e um drawBitmap so.
 */
final class GradientImageView extends ImageView {
    private int fadeLeftPx;
    private int fadeTopPx;
    private float cornerRadiusPx;
    private final Paint blitPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    // copia com fade + cantos ja aplicados e a chave que a gerou
    private Bitmap fadedCache;
    private Drawable fadedSource;
    private int fadedW, fadedH, fadedLeft, fadedTop;
    private float fadedRadius = -1f;

    GradientImageView(Context context) {
        super(context);
    }

    /** Cantos arredondados recortados no desenho (canvas), sem
     *  depender de clipToOutline/outline — que em vista reciclada
     *  de grade as vezes nao reaplicava e a miniatura voltava
     *  quadrada enquanto as vizinhas arredondavam. */
    void setCornerRadiusPx(float px) {
        float v = Math.max(0f, px);
        if (cornerRadiusPx != v) {
            cornerRadiusPx = v;
            invalidate();
        }
    }

    void setFadeLeftPx(int px) {
        int v = Math.max(0, px);
        if (fadeLeftPx != v) {
            fadeLeftPx = v;
            invalidate();
        }
    }

    void setFadeTopPx(int px) {
        int v = Math.max(0, px);
        if (fadeTopPx != v) {
            fadeTopPx = v;
            invalidate();
        }
    }

    @Override
    public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        // imagem nova (thumb assincrona, reciclagem): a copia
        // com fade da anterior nao vale mais
        dropFadedCache();
    }

    private void dropFadedCache() {
        if (fadedCache != null && !fadedCache.isRecycled()) {
            fadedCache.recycle();
        }
        fadedCache = null;
        fadedSource = null;
        fadedW = fadedH = fadedLeft = fadedTop = 0;
        fadedRadius = -1f;
    }

    /** Mascara de alfa continua sobre a faixa do fade: DST_IN
     *  multiplica o alfa ja desenhado pela rampa do gradiente,
     *  0 na borda que entra e cheio no fim do fade. */
    private static Paint fadeMaskPaint(float x0, float y0,
                                       float x1, float y1) {
        int[] alphas = CoverFadePolicy.stopAlphas();
        int[] colors = new int[alphas.length];
        for (int i = 0; i < alphas.length; i++) {
            colors[i] = alphas[i] << 24;
        }
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(x0, y0, x1, y1, colors,
                CoverFadePolicy.STOP_POSITIONS, Shader.TileMode.CLAMP));
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        return paint;
    }

    @Override
    public void setScaleType(ScaleType scaleType) {
        super.setScaleType(scaleType);
        dropFadedCache();
    }

    /** Copia da miniatura com fade e cantos aplicados, em
     *  cache: desenhar na rolagem vira um drawBitmap so, sem
     *  clipPath por celula a cada quadro (clip de caminho na
     *  grade quebrava o lote da GPU e pesava o deslize). */
    private Bitmap fadedBitmap(Drawable d, int w, int h,
                               int fadeL, int fadeT, float radius) {
        if (fadedCache != null && !fadedCache.isRecycled()
                && fadedSource == d && fadedW == w && fadedH == h
                && fadedLeft == fadeL && fadedTop == fadeT
                && fadedRadius == radius) {
            return fadedCache;
        }
        // copia em resolucao limitada: feed em largura total
        // nao assa bitmap de tela cheia por celula; estica no
        // blit com filtro, sem perda visivel na rolagem
        float bakeScale = Math.min(1f, 720f / Math.max(w, h));
        int bakeW = Math.max(1, Math.round(w * bakeScale));
        int bakeH = Math.max(1, Math.round(h * bakeScale));
        Bitmap bmp = Bitmap.createBitmap(bakeW, bakeH,
                Bitmap.Config.ARGB_8888);
        Canvas off = new Canvas(bmp);
        off.scale(bakeScale, bakeScale);
        // mesmo desenho da ImageView (CENTER_CROP incluso), fora
        // da tela uma unica vez; a mascara entra por cima
        super.onDraw(off);
        if (fadeL > 0) {
            off.drawRect(0, 0, fadeL, h, fadeMaskPaint(0, 0, fadeL, 0));
        }
        if (fadeT > 0) {
            // canto esquerdo x superior: as duas mascaras se
            // multiplicam, sem emenda no encontro dos fades
            off.drawRect(0, 0, w, fadeT, fadeMaskPaint(0, 0, 0, fadeT));
        }
        if (radius > 0f) {
            // cantos arredondados assados na copia (DST_IN):
            // mesmo recorte de antes, sem clipPath por quadro
            Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
            mask.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.DST_IN));
            off.drawRoundRect(new android.graphics.RectF(0, 0, w, h),
                    radius, radius, mask);
        }
        dropFadedCache();
        fadedCache = bmp;
        fadedSource = d;
        fadedW = w;
        fadedH = h;
        fadedLeft = fadeL;
        fadedTop = fadeT;
        fadedRadius = radius;
        return bmp;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        Drawable d = getDrawable();
        // bitmap reciclado ainda referenciado: desenhar derruba o
        // app (Canvas: trying to use a recycled bitmap)
        if (d instanceof android.graphics.drawable.BitmapDrawable) {
            Bitmap bmp = ((android.graphics.drawable.BitmapDrawable) d)
                    .getBitmap();
            if (bmp != null && bmp.isRecycled()) {
                setImageBitmap(null);
                return;
            }
        }
        int fadeL = Math.min(fadeLeftPx, w);
        int fadeT = Math.min(fadeTopPx, h);
        float radius = Math.min(cornerRadiusPx,
                Math.min(w, h) / 2f);
        if ((fadeL <= 0 && fadeT <= 0 && radius <= 0f)
                || w <= 0 || h <= 0 || d == null) {
            dropFadedCache();
            super.onDraw(canvas);
            return;
        }
        try {
            blitPaint.setFilterBitmap(true);
            canvas.drawBitmap(
                    fadedBitmap(d, w, h, fadeL, fadeT, radius),
                    null, new android.graphics.Rect(0, 0, w, h),
                    blitPaint);
        } catch (OutOfMemoryError e) {
            // sem memoria para a copia: desenha sem fade em vez
            // de derrubar a grade de pastas
            dropFadedCache();
            super.onDraw(canvas);
        }
    }
}
