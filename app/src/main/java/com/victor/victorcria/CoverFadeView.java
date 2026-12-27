package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.widget.ImageView;

/**
 * Capa do Perfil estendida (padrao DRAWING V): a imagem desce
 * atras do conteudo e dissolve no fundo com transparencia
 * REAL em gradiente — mascara DST_IN com curva smootherstep
 * ate alfa 0 exato na base, nunca veu de cor por cima nem
 * faixa opaca. O fundo predominante (identidade ou foto
 * propria) aparece por tras da dissolucao.
 */
final class CoverFadeView extends ImageView {
    /** Onde o esmaecimento comeca (fracao da altura): capa
     *  presente atras de foto/nome, sumindo ao longo do
     *  conteudo de baixo. */
    static final float FADE_START = 0.48f;

    private float fadeStart = FADE_START;
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint();
    private Shader mask;
    private int fallbackColor;

    CoverFadeView(Context c) {
        super(c);
        setScaleType(ScaleType.CENTER_CROP);
    }

    void setFallbackColor(int color) {
        fallbackColor = color;
        invalidate();
    }

    void setFadeStart(float f) {
        fadeStart = Math.max(0f, Math.min(0.95f, f));
        if (getWidth() > 0 && getHeight() > 0) {
            buildMask(getWidth(), getHeight());
        }
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h,
            int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        buildMask(w, h);
    }

    private void buildMask(int w, int h) {
        // smootherstep com muitas paradas: derivada zero no
        // comeco e no fim, sem quina/linha perceptivel
        int n = 25;
        int[] cols = new int[n];
        float[] pos = new float[n];
        for (int i = 0; i < n; i++) {
            float x = i / (float) (n - 1);
            pos[i] = x;
            float smooth = x * x * x * (x * (x * 6f - 15f) + 10f);
            cols[i] = Color.argb(
                    Math.round(255f * (1f - smooth)), 0, 0, 0);
        }
        mask = new LinearGradient(0, h * fadeStart, 0, h,
                cols, pos, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        int layer = cv.saveLayer(0, 0, w, h, null);
        if (getDrawable() == null) {
            fillPaint.setColor(fallbackColor);
            cv.drawRect(0, 0, w, h, fillPaint);
        } else {
            super.onDraw(cv);
        }
        maskPaint.setShader(mask);
        maskPaint.setXfermode(new PorterDuffXfermode(
                PorterDuff.Mode.DST_IN));
        cv.drawRect(0, 0, w, h, maskPaint);
        maskPaint.setXfermode(null);
        maskPaint.setShader(null);
        cv.restoreToCount(layer);
    }
}
