package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

/** GIF animado com fundo transparente (assets), em loop. */
public class GifView extends View {
    private Movie movie;
    private long start;
    private float speed = 1.0f;

    /** GIF de pacote instalado (arquivo validado antes de aplicar). */
    public GifView(Context ctx, java.io.File file) {
        super(ctx);
        try (InputStream in = new java.io.FileInputStream(file)) {
            movie = Movie.decodeStream(in);
        } catch (Exception ignored) { }
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    /** Acelera a animação (perda de paciência a cada ignorado). */
    void setSpeed(float speed) {
        this.speed = Math.max(0.25f, Math.min(3.0f, speed));
    }

    boolean hasMovie() {
        return movie != null && movie.width() > 0;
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
        if (visibility == VISIBLE) invalidate();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (movie == null || !isShown()) return;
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
