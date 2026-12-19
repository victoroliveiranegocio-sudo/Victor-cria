package com.victor.victorcria;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Fundo procedural dos temas inspirados nas referências enviadas pelo
 * usuário (esferas pastel, gradiente de paisagem, formas geométricas,
 * ondas translúcidas): tudo desenhado a partir das cores do tema
 * atual, sem imagem externa, sem papel de parede copiado. Só aparece
 * quando a dimensão "fundo" da loja está numa estampa; imagem de
 * fundo da galeria é a outra opção do mesmo Fundo (uma ou outra).
 */
final class ThemeBackdrop extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float w = b.width(), h = b.height();
        if (w <= 0 || h <= 0) return;
        int bg = Ui.BG;
        int accent = Ui.ACCENT;
        boolean light = ColorUtil.luminance(bg) > 0.55f;
        // base: gradiente suave do fundo até um tom do destaque
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, h,
                ColorUtil.blend(bg, accent, light ? 0.18f : 0.10f),
                ColorUtil.toneOf(bg, light ? -0.03f : -0.02f),
                Shader.TileMode.CLAMP));
        paint.setAlpha(alpha);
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
                paint.setColor(ColorUtil.withAlpha(accent, light ? 44 : 32));
                paint.setAlpha(alpha);
                Path hill = new Path();
                hill.moveTo(0, h * 0.78f);
                hill.cubicTo(w * 0.30f, h * 0.66f, w * 0.55f, h * 0.86f, w, h * 0.72f);
                hill.lineTo(w, h);
                hill.lineTo(0, h);
                hill.close();
                canvas.drawPath(hill, paint);
                paint.setColor(ColorUtil.withAlpha(accent, light ? 40 : 28));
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
                paint.setColor(ColorUtil.withAlpha(accent, 52));
                paint.setAlpha(alpha);
                Path tri = new Path();
                tri.moveTo(w * 0.08f, h);
                tri.lineTo(w * 0.52f, h * 0.52f);
                tri.lineTo(w * 0.92f, h);
                tri.close();
                canvas.drawPath(tri, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 34));
                Path tri2 = new Path();
                tri2.moveTo(w * 0.52f, h * 0.52f);
                tri2.lineTo(w * 0.92f, h);
                tri2.lineTo(w * 0.52f, h);
                tri2.close();
                canvas.drawPath(tri2, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.5f, w * 0.004f));
                paint.setColor(ColorUtil.withAlpha(accent, 90));
                canvas.drawLine(w * 0.08f, h, w * 0.52f, h * 0.52f, paint);
                canvas.drawLine(w * 0.52f, h * 0.52f, w * 0.92f, h, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
            }
            case Appearance.BACKDROP_WAVES: {
                for (int i = 0; i < 3; i++) {
                    float baseY = h * (0.62f + i * 0.13f);
                    paint.setColor(ColorUtil.withAlpha(accent, 22 + i * 10));
                    paint.setAlpha(alpha);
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
            default:
                break;
        }
        paint.setMaskFilter(null);
    }

    private void sphere(Canvas canvas, float cx, float cy, float r, int color, int a) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ColorUtil.withAlpha(color, a));
        paint.setAlpha(alpha);
        canvas.drawCircle(cx, cy, r, paint);
        // brilho deslocado, leitura de esfera de vidro
        paint.setColor(ColorUtil.withAlpha(0xFFFFFFFF, Math.min(90, a + 24)));
        canvas.drawCircle(cx - r * 0.32f, cy - r * 0.36f, r * 0.42f, paint);
    }

    @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
