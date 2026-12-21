package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/** Gráfico de curva de tons estilo Lightroom: grade, histograma
 *  de fundo, diagonal de referência e pontos arrastáveis.
 *  Tocar num espaço vazio cria um ponto e já arrasta; segurar um
 *  ponto (toque longo) ou arrastá-lo para bem fora do gráfico
 *  remove. Os pontos das pontas têm x fixo (0 e 255), só o y
 *  muda. A curva desenhada é a mesma LUT que o EditEngine
 *  aplica (monotone cubic), sem divergência gráfico/resultado. */
final class ToneCurveView extends View {
    interface Listener {
        /** Pontos atuais (cópia), dragging=true enquanto o dedo
         *  está no gráfico (prévia leve), false ao soltar. */
        void onCurveChanged(float[][] points, boolean dragging);
    }

    private final List<float[]> points = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int channelColor = 0xFFFFFFFF;
    private int[] histogram; // 256 bins normalizados 0..1000
    private Listener listener;
    private int dragIndex = -1;
    private boolean dragCreated = false;
    private float downX, downY;
    private boolean movedFar = false;
    private final Runnable longPressRemove = () -> {
        if (dragIndex > 0 && dragIndex < points.size() - 1
                && !movedFar && !dragCreated) {
            points.remove(dragIndex);
            dragIndex = -1;
            invalidate();
            notifyListener(true);
        }
    };

    ToneCurveView(Context context) {
        super(context);
        points.add(new float[]{0f, 0f});
        points.add(new float[]{255f, 255f});
        setClickable(true);
    }

    void setListener(Listener listener) { this.listener = listener; }

    void setChannelColor(int color) {
        channelColor = color;
        invalidate();
    }

    void setHistogram(int[] histogram) {
        this.histogram = histogram;
        invalidate();
    }

    /** null = reta (sem curva). */
    void setPoints(float[][] pts) {
        points.clear();
        if (pts == null || pts.length < 2) {
            points.add(new float[]{0f, 0f});
            points.add(new float[]{255f, 255f});
        } else {
            for (float[] p : pts) {
                points.add(new float[]{
                        clamp(p[0], 0f, 255f), clamp(p[1], 0f, 255f)});
            }
            points.sort((a, b) -> Float.compare(a[0], b[0]));
            // garante pontas ancoradas em x=0 e x=255
            if (points.get(0)[0] > 0f) {
                points.add(0, new float[]{0f, points.get(0)[1]});
            }
            if (points.get(points.size() - 1)[0] < 255f) {
                points.add(new float[]{255f,
                        points.get(points.size() - 1)[1]});
            }
        }
        invalidate();
    }

    float[][] getPoints() {
        float[][] out = new float[points.size()][2];
        for (int i = 0; i < points.size(); i++) {
            out[i][0] = points.get(i)[0];
            out[i][1] = points.get(i)[1];
        }
        return out;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int max = (int) (300 * getResources()
                .getDisplayMetrics().density);
        int size = Math.min(w, max);
        setMeasuredDimension(size, size);
    }

    private float pad() {
        return 14f * getResources().getDisplayMetrics().density;
    }

    private float plotW() { return getWidth() - pad() * 2f; }
    private float plotH() { return getHeight() - pad() * 2f; }
    private float toPxX(float v) { return pad() + v / 255f * plotW(); }
    private float toPxY(float v) {
        return pad() + (1f - v / 255f) * plotH();
    }
    private float toValX(float px) {
        return clamp((px - pad()) / plotW() * 255f, 0f, 255f);
    }
    private float toValY(float py) {
        return clamp((1f - (py - pad()) / plotH()) * 255f, 0f, 255f);
    }

    @Override protected void onDraw(Canvas canvas) {
        float density = getResources().getDisplayMetrics().density;
        float left = pad(), top = pad();
        float right = left + plotW(), bottom = top + plotH();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.SURFACE);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        // histograma de fundo
        if (histogram != null) {
            paint.setColor(0x55FFFFFF);
            float bw = plotW() / 256f;
            for (int i = 0; i < 256; i++) {
                if (histogram[i] <= 0) continue;
                float h = histogram[i] / 1000f * plotH();
                canvas.drawRect(left + i * bw, bottom - h,
                        left + (i + 1) * bw, bottom, paint);
            }
        }

        // grade 4x4
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        paint.setColor(0x33FFFFFF);
        for (int i = 0; i <= 4; i++) {
            float x = left + plotW() * i / 4f;
            float y = top + plotH() * i / 4f;
            canvas.drawLine(x, top, x, bottom, paint);
            canvas.drawLine(left, y, right, y, paint);
        }

        // diagonal de referência (sem curva)
        paint.setColor(0x66FFFFFF);
        paint.setPathEffect(new DashPathEffect(
                new float[]{6f * density, 6f * density}, 0f));
        canvas.drawLine(left, bottom, right, top, paint);
        paint.setPathEffect(null);

        // curva: mesma LUT do motor
        int[] lut = EditEngine.curveLut(getPoints());
        Path path = new Path();
        for (int i = 0; i < 256; i++) {
            float y = lut == null ? i : lut[i];
            float px = toPxX(i), py = toPxY(y);
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        paint.setColor(channelColor);
        paint.setStrokeWidth(2.5f * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawPath(path, paint);

        // pontos
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < points.size(); i++) {
            float[] p = points.get(i);
            float r = (i == dragIndex ? 10f : 7f) * density;
            paint.setColor(0xFF0A0A0A);
            canvas.drawCircle(toPxX(p[0]), toPxY(p[1]), r + density, paint);
            paint.setColor(channelColor);
            canvas.drawCircle(toPxX(p[0]), toPxY(p[1]), r, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float density = getResources().getDisplayMetrics().density;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                downX = e.getX();
                downY = e.getY();
                movedFar = false;
                dragCreated = false;
                dragIndex = nearestPoint(e.getX(), e.getY(), 34f * density);
                if (dragIndex < 0) {
                    float vx = toValX(e.getX());
                    float vy = toValY(e.getY());
                    int at = 1;
                    while (at < points.size() - 1
                            && points.get(at)[0] < vx) at++;
                    points.add(at, new float[]{vx, vy});
                    dragIndex = at;
                    dragCreated = true;
                }
                postDelayed(longPressRemove, 550);
                invalidate();
                notifyListener(true);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (dragIndex < 0) return true;
                if (Math.hypot(e.getX() - downX, e.getY() - downY)
                        > 12f * density) {
                    movedFar = true;
                    removeCallbacks(longPressRemove);
                }
                float[] p = points.get(dragIndex);
                boolean endpoint = dragIndex == 0
                        || dragIndex == points.size() - 1;
                if (!endpoint) {
                    float lo = points.get(dragIndex - 1)[0] + 2f;
                    float hi = points.get(dragIndex + 1)[0] - 2f;
                    p[0] = clamp(toValX(e.getX()), lo, Math.max(lo, hi));
                }
                p[1] = toValY(e.getY());
                invalidate();
                notifyListener(true);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                removeCallbacks(longPressRemove);
                // arrastar bem para fora (vertical) remove o ponto
                boolean outside = e.getY() < -plotH() * 0.18f
                        || e.getY() > getHeight() + plotH() * 0.18f;
                if (outside && dragIndex > 0
                        && dragIndex < points.size() - 1) {
                    points.remove(dragIndex);
                }
                dragIndex = -1;
                invalidate();
                notifyListener(false);
                return true;
            }
            default:
                return super.onTouchEvent(e);
        }
    }

    private int nearestPoint(float px, float py, float maxDist) {
        int best = -1;
        float bestD = maxDist;
        for (int i = 0; i < points.size(); i++) {
            float[] p = points.get(i);
            float d = (float) Math.hypot(
                    toPxX(p[0]) - px, toPxY(p[1]) - py);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    private void notifyListener(boolean dragging) {
        if (listener != null) listener.onCurveChanged(getPoints(), dragging);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }
}
