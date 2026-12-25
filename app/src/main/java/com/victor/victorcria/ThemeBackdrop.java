package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Fundo procedural dos temas inspirados nas referências enviadas pelo
 * usuário (esferas pastel, gradiente de paisagem, formas geométricas,
 * ondas translúcidas, brilho quente, editorial fosco e grade
 * modular das referências dark premium): tudo desenhado a partir das cores do tema
 * atual, sem imagem externa, sem papel de parede copiado. Só aparece
 * quando a dimensão "fundo" da loja está numa estampa; imagem de
 * fundo da galeria é a outra opção do mesmo Fundo (uma ou outra).
 */
final class ThemeBackdrop extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blitPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private int alpha = 255;

    /** Estampa assada em bitmap: desenhar a estampa (gradiente
     *  + formas com BlurMaskFilter de raio enorme) a cada
     *  redesenho da regiao rolada era custo de tela cheia por
     *  quadro em toda aba. Assa uma vez por tamanho/cores em
     *  resolucao reduzida (formas suaves esticam sem perda) e
     *  desenhar vira um blit. */
    private static final java.util.LinkedHashMap<Long, Bitmap>
            BAKE_CACHE = new java.util.LinkedHashMap<Long, Bitmap>(
                    8, 0.75f, true) {
                @Override protected boolean removeEldestEntry(
                        java.util.Map.Entry<Long, Bitmap> e) {
                    return size() > 8;
                }
            };

    private long bakeKey(int bakeW, int bakeH) {
        long key = bakeW * 1000003L + bakeH;
        key = key * 1000003L + Ui.BG;
        key = key * 1000003L + Ui.ACCENT;
        key = key * 1000003L + Ui.SURFACE;
        key = key * 31L + Appearance.backdrop;
        key = key * 31L + Appearance.backdropBlur;
        key = key * 31L + Appearance.backdropBlurLevel;
        return key;
    }

    /** Alfa efetivo: translucidez da forma × alfa do drawable.
     *  paint.setAlpha() sobrescrevia o alfa da cor e a estampa
     *  ficava opaca demais (ou perdia a proporção). */
    static int multiplyAlpha(int colorAlpha, int drawableAlpha) {
        int a = Math.max(0, Math.min(255, colorAlpha));
        int d = Math.max(0, Math.min(255, drawableAlpha));
        return (a * d + 127) / 255;
    }

    private int translucent(int color, int colorAlpha) {
        return ColorUtil.withAlpha(color, multiplyAlpha(colorAlpha, alpha));
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;
        float scale = Math.min(1f, 640f
                / Math.max(b.width(), b.height()));
        int bakeW = Math.max(32, Math.round(b.width() * scale));
        int bakeH = Math.max(32, Math.round(b.height() * scale));
        long key = bakeKey(bakeW, bakeH);
        Bitmap bmp;
        synchronized (BAKE_CACHE) { bmp = BAKE_CACHE.get(key); }
        if (bmp == null || bmp.isRecycled()) {
            bmp = Bitmap.createBitmap(bakeW, bakeH,
                    Bitmap.Config.ARGB_8888);
            int savedAlpha = alpha;
            alpha = 255; // alfa entra so no blit, fora do cache
            try {
                drawContent(new Canvas(bmp), bakeW, bakeH);
            } finally {
                alpha = savedAlpha;
            }
            synchronized (BAKE_CACHE) { BAKE_CACHE.put(key, bmp); }
        }
        blitPaint.setAlpha(alpha);
        canvas.drawBitmap(bmp, null, b, blitPaint);
    }

    private void drawContent(Canvas canvas, float w, float h) {
        Rect b = new Rect(0, 0, Math.round(w), Math.round(h));
        int bg = Ui.BG;
        int accent = Ui.ACCENT;
        boolean light = ColorUtil.luminance(bg) > 0.55f;
        // base: gradiente suave do fundo até um tom do destaque
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(0, 0, 0, h,
                translucent(ColorUtil.blend(bg, accent, light ? 0.18f : 0.10f), 255),
                translucent(ColorUtil.toneOf(bg, light ? -0.03f : -0.02f), 255),
                Shader.TileMode.CLAMP));
        canvas.drawRect(b, paint);
        paint.setShader(null);

        // barra de desfoque do fundo (loja): nível contínuo 0..100
        // borra as formas da estampa; a base em gradiente continua
        // nítida. backdropBlur é o legado sincronizado (>0 = ligado)
        if (Appearance.backdropBlur == 1 && Appearance.backdropBlurLevel > 0) {
            float level = Appearance.backdropBlurLevel / 100f;
            paint.setMaskFilter(new BlurMaskFilter(
                    Math.max(2f, w * 0.075f * level), BlurMaskFilter.Blur.NORMAL));
        }
        switch (Appearance.backdrop) {
            case Appearance.BACKDROP_SPHERES: {
                // esferas grandes e suaves, como nos temas pastel/vidro
                sphere(canvas, w * 0.78f, h * 0.20f, w * 0.55f, accent, light ? 52 : 36);
                sphere(canvas, w * 0.15f, h * 0.52f, w * 0.42f,
                        ColorUtil.blend(accent, Ui.SURFACE, 0.4f), light ? 44 : 30);
                sphere(canvas, w * 0.85f, h * 0.88f, w * 0.62f, accent, light ? 40 : 26);
                break;
            }
            case Appearance.BACKDROP_GRADIENT: {
                // faixa de "horizonte" translúcida na parte baixa
                paint.setColor(translucent(accent, light ? 44 : 32));
                Path hill = new Path();
                hill.moveTo(0, h * 0.78f);
                hill.cubicTo(w * 0.30f, h * 0.66f, w * 0.55f, h * 0.86f, w, h * 0.72f);
                hill.lineTo(w, h);
                hill.lineTo(0, h);
                hill.close();
                canvas.drawPath(hill, paint);
                paint.setColor(translucent(accent, light ? 40 : 28));
                Path hill2 = new Path();
                hill2.moveTo(0, h * 0.88f);
                hill2.cubicTo(w * 0.35f, h * 0.78f, w * 0.65f, h * 0.94f, w, h * 0.84f);
                hill2.lineTo(w, h);
                hill2.lineTo(0, h);
                hill2.close();
                canvas.drawPath(hill2, paint);
                break;
            }
            case Appearance.BACKDROP_GEOMETRIC: {
                // prisma/polígonos translúcidos no canto inferior
                paint.setColor(translucent(accent, 52));
                Path tri = new Path();
                tri.moveTo(w * 0.08f, h);
                tri.lineTo(w * 0.52f, h * 0.52f);
                tri.lineTo(w * 0.92f, h);
                tri.close();
                canvas.drawPath(tri, paint);
                paint.setColor(translucent(accent, 34));
                Path tri2 = new Path();
                tri2.moveTo(w * 0.52f, h * 0.52f);
                tri2.lineTo(w * 0.92f, h);
                tri2.lineTo(w * 0.52f, h);
                tri2.close();
                canvas.drawPath(tri2, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.5f, w * 0.004f));
                paint.setColor(translucent(accent, 90));
                canvas.drawLine(w * 0.08f, h, w * 0.52f, h * 0.52f, paint);
                canvas.drawLine(w * 0.52f, h * 0.52f, w * 0.92f, h, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
            }
            case Appearance.BACKDROP_WAVES: {
                for (int i = 0; i < 3; i++) {
                    float baseY = h * (0.62f + i * 0.13f);
                    paint.setColor(translucent(accent, 22 + i * 10));
                    Path wave = new Path();
                    wave.moveTo(0, baseY);
                    wave.cubicTo(w * 0.25f, baseY - h * 0.07f,
                            w * 0.45f, baseY + h * 0.05f, w * 0.68f, baseY - h * 0.02f);
                    wave.cubicTo(w * 0.85f, baseY - h * 0.07f, w * 0.95f, baseY, w, baseY - h * 0.03f);
                    wave.lineTo(w, h);
                    wave.lineTo(0, h);
                    wave.close();
                    canvas.drawPath(wave, paint);
                }
                break;
            }
            case Appearance.BACKDROP_WARM_GLOW: {
                // halo quente das referências dark premium: brilho
                // coral/âmbar no canto alto e eco baixo, centro
                // calmo para texto e ícones continuarem legíveis
                glow(canvas, w * 0.86f, h * 0.08f, w * 0.85f,
                        accent, light ? 46 : 58);
                glow(canvas, w * 0.05f, h * 0.96f, w * 0.70f,
                        ColorUtil.blend(accent, Ui.SURFACE, 0.35f),
                        light ? 30 : 38);
                break;
            }
            case Appearance.BACKDROP_EDITORIAL: {
                // faixa superior fosca + fios finos de destaque,
                // hierarquia editorial sem bloco pesado
                paint.setColor(translucent(Ui.SURFACE,
                        light ? 120 : 150));
                canvas.drawRect(0, 0, w, h * 0.16f, paint);
                paint.setColor(translucent(accent, 120));
                float rule = Math.max(1f, w * 0.003f);
                canvas.drawRect(0, h * 0.16f, w, h * 0.16f + rule, paint);
                paint.setColor(translucent(accent, 54));
                canvas.drawRect(0, h * 0.84f, w, h * 0.84f + rule, paint);
                // anel fino deslocado, leitura de capa editorial
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(rule);
                paint.setColor(translucent(accent, 46));
                canvas.drawCircle(w * 0.88f, h * 0.30f, w * 0.30f, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
            }
            case Appearance.BACKDROP_GRID: {
                // grade modular discreta do dashboard/split-hub:
                // linhas finas bem translúcidas, sem competir com
                // os cartões foscos por cima
                paint.setColor(translucent(
                        light ? 0xFF000000 : 0xFFFFFFFF, 14));
                float line = Math.max(1f, w * 0.0025f);
                for (int gx = 1; gx < 4; gx++)
                    canvas.drawRect(w * gx / 4f, 0,
                            w * gx / 4f + line, h, paint);
                for (int gy = 1; gy < 8; gy++)
                    canvas.drawRect(0, h * gy / 8f, w,
                            h * gy / 8f + line, paint);
                paint.setColor(translucent(accent, 30));
                canvas.drawCircle(w * 0.75f, h * 0.125f,
                        Math.max(2f, w * 0.008f), paint);
                break;
            }
            default:
                break;
        }
        paint.setMaskFilter(null);
    }

    /** Brilho radial que nasce no acento e some no fundo. */
    private void glow(Canvas canvas, float cx, float cy, float r,
                      int color, int a) {
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        paint.setShader(new RadialGradient(cx, cy, Math.max(1f, r),
                translucent(color, a),
                translucent(color, 0),
                Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
    }

    private void sphere(Canvas canvas, float cx, float cy, float r, int color, int a) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(translucent(color, a));
        canvas.drawCircle(cx, cy, r, paint);
        // brilho deslocado, leitura de esfera de vidro
        paint.setColor(translucent(0xFFFFFFFF, Math.min(90, a + 24)));
        canvas.drawCircle(cx - r * 0.32f, cy - r * 0.36f, r * 0.42f, paint);
    }

    @Override public void setAlpha(int a) {
        alpha = Math.max(0, Math.min(255, a));
        invalidateSelf();
    }
    @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
    @Override public int getOpacity() {
        return alpha >= 255 ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }
}
