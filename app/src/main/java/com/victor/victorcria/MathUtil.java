package com.victor.victorcria;

/** Matemática simples compartilhada (limites de valores).
 *  Extraído da MainActivity na refatoração de arquitetura. */
public final class MathUtil {
    private MathUtil() { }

    public static float clampFloat(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    public static int clampInt(int i, int i2, int i3) {
        return Math.max(i2, Math.min(i3, i));
    }

    public static float[] viewerThumbScale(ZoomImageView zv,
            android.graphics.Rect from) {
        int w = zv.getWidth();
        int h = zv.getHeight();
        float dispW = w;
        float dispH = h;
        android.graphics.drawable.Drawable d = zv.getDrawable();
        if (d != null && d.getIntrinsicWidth() > 0
                && d.getIntrinsicHeight() > 0) {
            float aspect = (float) d.getIntrinsicWidth()
                    / d.getIntrinsicHeight();
            dispW = Math.min(w, h * aspect);
            dispH = dispW / aspect;
        }
        return new float[]{
                Math.max(0.05f, from.width() / Math.max(1f, dispW)),
                Math.max(0.05f, from.height() / Math.max(1f, dispH))};
    }
}
