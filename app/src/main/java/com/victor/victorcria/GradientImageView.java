package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * Miniatura com transição em gradiente (crossfade) nas bordas esquerda
 * e/ou superior: em vez de corte seco contra a imagem vizinha, a borda
 * esmaece sobre ela. Usado nas capas de pasta (faixa panorâmica e
 * colagem), onde as imagens se sobrepõem pela largura do gradiente —
 * sem espaçamento e sem vazar o fundo entre uma e outra.
 *
 * Implementação segura: desenha em faixas recortadas com alpha
 * crescente, SEM saveLayer. A versão anterior criava uma camada
 * isolada (bitmap fora da tela do tamanho da miniatura) a cada
 * desenho de cada imagem da capa; ao rolar/trocar de tema com muitas
 * pastas isso estourava memória (fechamento com "falhas contínuas")
 * e ainda furava o recorte arredondado do recipiente em algumas
 * pastas. Faixas com alpha não alocam bitmap nenhum.
 */
final class GradientImageView extends ImageView {
    private int fadeLeftPx;
    private int fadeTopPx;
    private float cornerRadiusPx;
    private final android.graphics.Path cornerPath = new android.graphics.Path();
    private int cornerPathW, cornerPathH;
    private float cornerPathR = -1f;

    /** Cantos arredondados recortados no desenho (canvas), sem
     *  depender de clipToOutline/outline — que em vista reciclada
     *  de grade às vezes não reaplicava e a miniatura voltava
     *  quadrada enquanto as vizinhas arredondavam. */
    void setCornerRadiusPx(float px) {
        float v = Math.max(0f, px);
        if (cornerRadiusPx != v) {
            cornerRadiusPx = v;
            invalidate();
        }
    }
    private static final int STEPS = 5; // 36 desenhos recortados, nao 121

    GradientImageView(Context context) {
        super(context);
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
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (cornerRadiusPx > 0f && w > 0 && h > 0) {
            float r = Math.min(cornerRadiusPx, Math.min(w, h) / 2f);
            if (cornerPathW != w || cornerPathH != h || cornerPathR != r) {
                cornerPath.reset();
                cornerPath.addRoundRect(new android.graphics.RectF(0, 0, w, h),
                        r, r, android.graphics.Path.Direction.CW);
                cornerPathW = w; cornerPathH = h; cornerPathR = r;
            }
            canvas.clipPath(cornerPath);
        }
        Drawable d = getDrawable();
        // bitmap reciclado ainda referenciado: desenhar derruba o
        // app (Canvas: trying to use a recycled bitmap)
        if (d instanceof android.graphics.drawable.BitmapDrawable) {
            android.graphics.Bitmap bmp =
                    ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
            if (bmp != null && bmp.isRecycled()) {
                setImageBitmap(null);
                return;
            }
        }
        int fadeL = Math.min(fadeLeftPx, w);
        int fadeT = Math.min(fadeTopPx, h);
        if ((fadeL <= 0 && fadeT <= 0) || w <= 0 || h <= 0 || d == null) {
            super.onDraw(canvas);
            return;
        }
        int originalAlpha = d.getAlpha();
        try {
            // grade de células: faixa de fade subdividida + região plena.
            // alpha de cada célula = rampa horizontal × rampa vertical.
            int[] xs = edges(fadeL, w);
            int[] ys = edges(fadeT, h);
            for (int yi = 0; yi + 1 < ys.length; yi++) {
                float ay = ramp(ys[yi], ys[yi + 1], fadeT);
                if (ay <= 0f) continue;
                for (int xi = 0; xi + 1 < xs.length; xi++) {
                    float ax = ramp(xs[xi], xs[xi + 1], fadeL);
                    if (ax <= 0f) continue;
                    int alpha = Math.round(originalAlpha * ax * ay);
                    if (alpha <= 0) continue;
                    int save = canvas.save();
                    canvas.clipRect(xs[xi], ys[yi], xs[xi + 1], ys[yi + 1]);
                    d.setAlpha(alpha);
                    super.onDraw(canvas);
                    canvas.restoreToCount(save);
                }
            }
        } finally {
            d.setAlpha(originalAlpha);
        }
    }

    /** Bordas das células num eixo: subdivisões do fade + fim pleno. */
    private static int[] edges(int fade, int size) {
        if (fade <= 0) return new int[]{0, size};
        int steps = Math.min(STEPS, fade);
        int[] e = new int[steps + 2];
        for (int i = 0; i <= steps; i++) e[i] = fade * i / steps;
        e[steps + 1] = size;
        return e;
    }

    /** Alpha médio da célula [start,end) na rampa 0→1 ao longo do fade. */
    private static float ramp(int start, int end, int fade) {
        if (fade <= 0 || start >= fade) return 1f;
        float mid = (start + end) / 2f / fade;
        // curva suave (smoothstep) no lugar do corte linear
        float t = Math.max(0f, Math.min(1f, mid));
        return t * t * (3f - 2f * t);
    }
}
