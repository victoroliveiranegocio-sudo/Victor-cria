package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.widget.ImageView;

/**
 * Miniatura com transição em gradiente (crossfade) nas bordas esquerda
 * e/ou superior: em vez de corte seco contra a imagem vizinha, a borda
 * esmaece sobre ela. Usado nas capas de pasta (faixa panorâmica e
 * colagem), onde as imagens se sobrepõem pela largura do gradiente —
 * sem espaçamento e sem vazar o fundo entre uma e outra.
 */
final class GradientImageView extends ImageView {
    private int fadeLeftPx;
    private int fadeTopPx;
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    GradientImageView(Context context) {
        super(context);
        maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    void setFadeLeftPx(int px) {
        if (fadeLeftPx != px) {
            fadeLeftPx = px;
            invalidate();
        }
    }

    void setFadeTopPx(int px) {
        if (fadeTopPx != px) {
            fadeTopPx = px;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if ((fadeLeftPx <= 0 && fadeTopPx <= 0) || w <= 0 || h <= 0
                || getDrawable() == null) {
            super.onDraw(canvas);
            return;
        }
        // camada isolada: a máscara DST_IN só apaga esta imagem,
        // revelando a vizinha desenhada embaixo (crossfade)
        int save = canvas.saveLayer(0, 0, w, h, null);
        super.onDraw(canvas);
        if (fadeLeftPx > 0) {
            int fade = Math.min(fadeLeftPx, w);
            maskPaint.setShader(new LinearGradient(0, 0, fade, 0,
                    new int[]{0x00000000, 0x59000000, 0xFF000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, maskPaint);
        }
        if (fadeTopPx > 0) {
            int fade = Math.min(fadeTopPx, h);
            maskPaint.setShader(new LinearGradient(0, 0, 0, fade,
                    new int[]{0x00000000, 0x59000000, 0xFF000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, maskPaint);
        }
        maskPaint.setShader(null);
        canvas.restoreToCount(save);
    }
}
