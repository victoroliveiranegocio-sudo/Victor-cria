package com.victor.victorcria;


/** Ícone desenhado dentro do texto (botões e títulos). */
final class IconSpan extends android.text.style.ReplacementSpan {
    private final android.graphics.drawable.Drawable icon;
    private final int gapPx;
    IconSpan(android.graphics.drawable.Drawable icon, int gapPx) {
        this.icon = icon; this.gapPx = gapPx;
    }
    @Override public int getSize(android.graphics.Paint paint, CharSequence text,
            int start, int end, android.graphics.Paint.FontMetricsInt fm) {
        if (fm != null) {
            int half = icon.getBounds().height() / 2;
            fm.ascent = Math.min(fm.ascent, -half);
            fm.descent = Math.max(fm.descent, half);
            fm.top = Math.min(fm.top, fm.ascent);
            fm.bottom = Math.max(fm.bottom, fm.descent);
        }
        return icon.getBounds().width() + gapPx;
    }
    @Override public void draw(android.graphics.Canvas canvas, CharSequence text,
            int start, int end, float x, int top, int y, int bottom,
            android.graphics.Paint paint) {
        int h = icon.getBounds().height();
        int cy = (top + bottom) / 2;
        icon.setBounds((int) x, cy - h / 2, (int) x + icon.getBounds().width(), cy + h / 2);
        icon.draw(canvas);
    }
}
