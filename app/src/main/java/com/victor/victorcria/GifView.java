package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

/** GIF animado com fundo transparente (assets), em loop. */
public class GifView extends View {
    private Movie movie;
    private Drawable webp;
    private long start;
    private float speed = 1.0f;

    /** GIF de pacote instalado (arquivo validado antes de aplicar). */
    public GifView(Context ctx, java.io.File file) {
        super(ctx);
        byte[] head = new byte[12];
        int read = 0;
        try (InputStream in = new java.io.FileInputStream(file)) {
            while (read < head.length) {
                int n = in.read(head, read, head.length - read);
                if (n <= 0) break;
                read += n;
            }
        } catch (Exception ignored) { }
        if (read == head.length && MascotPack.isWebpMagic(head)) {
            // WebP animado: AnimatedImageDrawable (Android 9+);
            // antes disso, primeiro quadro parado, sem crash.
            try {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    android.graphics.ImageDecoder.Source src =
                            android.graphics.ImageDecoder
                                    .createSource(file);
                    Drawable d = android.graphics.ImageDecoder
                            .decodeDrawable(src);
                    if (d instanceof AnimatedImageDrawable) {
                        AnimatedImageDrawable anim =
                                (AnimatedImageDrawable) d;
                        anim.setRepeatCount(
                                AnimatedImageDrawable.REPEAT_INFINITE);
                        webp = anim;
                        // sem callback o drawable animado nao
                        // pede redesenho e congela no 1o quadro
                        webp.setCallback(this);
                    } else {
                        webp = d;
                    }
                } else {
                    android.graphics.Bitmap bmp = android.graphics
                            .BitmapFactory.decodeFile(
                                    file.getAbsolutePath());
                    if (bmp != null) {
                        webp = new android.graphics.drawable
                                .BitmapDrawable(
                                        ctx.getResources(), bmp);
                    }
                }
            } catch (Exception ignored) { }
        } else {
            try (InputStream in = new java.io.FileInputStream(file)) {
                movie = Movie.decodeStream(in);
            } catch (Exception ignored) { }
        }
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    /** Acelera a animação (perda de paciência a cada ignorado). */
    void setSpeed(float speed) {
        this.speed = Math.max(0.25f, Math.min(3.0f, speed));
    }

    boolean hasMovie() {
        return (movie != null && movie.width() > 0)
                || (webp != null && webp.getIntrinsicWidth() > 0);
    }

    private void startWebp() {
        if (webp instanceof AnimatedImageDrawable) {
            AnimatedImageDrawable anim = (AnimatedImageDrawable) webp;
            if (!anim.isRunning()) anim.start();
        }
    }

    private void stopWebp() {
        if (webp instanceof AnimatedImageDrawable) {
            ((AnimatedImageDrawable) webp).stop();
        }
    }

    public GifView(Context ctx, String assetPath) {
        super(ctx);
        try (InputStream in = ctx.getAssets().open(assetPath)) {
            movie = Movie.decodeStream(in);
        } catch (Exception ignored) { }
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    @Override
    protected void onVisibilityChanged(android.view.View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) {
            startWebp();
            invalidate();
        } else {
            stopWebp();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            startWebp();
            invalidate();
        } else {
            stopWebp();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopWebp();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startWebp();
        invalidate();
    }

    @Override
    protected boolean verifyDrawable(Drawable who) {
        return who == webp || super.verifyDrawable(who);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!isShown()) return;
        if (webp != null) {
            int iw = webp.getIntrinsicWidth();
            int ih = webp.getIntrinsicHeight();
            if (getWidth() <= 0 || getHeight() <= 0
                    || iw <= 0 || ih <= 0) return;
            float scale = Math.min((float) getWidth() / iw,
                    (float) getHeight() / ih);
            int dw = Math.round(iw * scale);
            int dh = Math.round(ih * scale);
            int left = (getWidth() - dw) / 2;
            int top = (getHeight() - dh) / 2;
            webp.setBounds(left, top, left + dw, top + dh);
            startWebp();
            webp.draw(canvas);
            return;
        }
        if (movie == null) return;
        if (getWidth() <= 0 || getHeight() <= 0 || movie.width() <= 0 || movie.height() <= 0) return;
        long now = SystemClock.uptimeMillis();
        if (start == 0) start = now;
        int dur = movie.duration();
        if (dur <= 0) dur = 1000;
        movie.setTime((int) (((now - start) * speed) % dur));
        float scale = Math.min((float) getWidth() / movie.width(), (float) getHeight() / movie.height());
        canvas.save();
        canvas.translate((getWidth() - movie.width() * scale) / 2f,
                (getHeight() - movie.height() * scale) / 2f);
        canvas.scale(scale, scale);
        movie.draw(canvas, 0, 0);
        canvas.restore();
        if (isShown() && getWindowVisibility() == VISIBLE) {
            postInvalidateDelayed(40);
        }
    }
}
