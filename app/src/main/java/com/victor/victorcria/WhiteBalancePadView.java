package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

/** Pad 2D de balanço de branco estilo Lightroom: eixo X =
 *  temperatura (2000K azul à esquerda, 10000K amarelo à
 *  direita), eixo Y = matiz/tint (magenta em cima, verde
 *  embaixo). O ponto marca a posição atual; arrastar atualiza
 *  temperatura e matiz ao mesmo tempo. */
final class WhiteBalancePadView extends View {
    interface Listener {
        void onWhiteBalanceChanged(float temperatureK, float tint,
                boolean dragging);
    }

    static final float TEMP_MIN = 2000f;
    static final float TEMP_MAX = 10000f;
    static final float TEMP_NEUTRAL = 6500f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap gradient;
    private Listener listener;
    private float temperature = TEMP_NEUTRAL;
    private float tint = 0f;

    WhiteBalancePadView(Context context) {
        super(context);
        setClickable(true);
    }

    void setListener(Listener listener) { this.listener = listener; }

    /** temperature 0 = neutro (6500K), como no PhotoAdjust. */
    void setValues(float temperatureK, float tint) {
        temperature = temperatureK > 0 ? temperatureK : TEMP_NEUTRAL;
        this.tint = clamp(tint, -100f, 100f);
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float density = getResources().getDisplayMetrics().density;
        setMeasuredDimension(w, (int) (150 * density));
    }

    private float pad() {
        return 14f * getResources().getDisplayMetrics().density;
    }

    private float plotW() { return getWidth() - pad() * 2f; }
    private float plotH() { return getHeight() - pad() * 2f; }

    private Bitmap makeGradient(int w, int h) {
        int gw = 160, gh = 96;
        int[] px = new int[gw * gh];
        for (int y = 0; y < gh; y++) {
            float tintF = 1f - y / (float) (gh - 1); // 1 topo .. 0 base
            float tintAmt = (tintF - 0.5f) * 2f;     // +1 magenta, -1 verde
            for (int x = 0; x < gw; x++) {
                float tempF = x / (float) (gw - 1);   // 0 frio .. 1 quente
                // base azul -> neutro -> amarelo
                float r, g, b;
                if (tempF < 0.5625f) { // até 6500K
                    float t = tempF / 0.5625f;
                    r = lerp(70f, 235f, t);
                    g = lerp(130f, 235f, t);
                    b = lerp(255f, 235f, t);
                } else {
                    float t = (tempF - 0.5625f) / 0.4375f;
                    r = lerp(235f, 255f, t);
                    g = lerp(235f, 175f, t);
                    b = lerp(235f, 60f, t);
                }
                // matiz: magenta (sobe R+B) / verde (sobe G)
                float k = Math.abs(tintAmt) * 0.55f;
                if (tintAmt > 0) {
                    r = lerp(r, 255f, k);
                    b = lerp(b, 255f, k);
                    g = lerp(g, 90f, k);
                } else {
                    g = lerp(g, 255f, k);
                    r = lerp(r, 90f, k);
                    b = lerp(b, 90f, k);
                }
                px[y * gw + x] = 0xFF000000
                        | ((int) r << 16) | ((int) g << 8) | (int) b;
            }
        }
        return Bitmap.createBitmap(px, gw, gh, Bitmap.Config.ARGB_8888);
    }

    @Override protected void onDraw(Canvas canvas) {
        float density = getResources().getDisplayMetrics().density;
        float left = pad(), top = pad();
        float right = left + plotW(), bottom = top + plotH();
        if (gradient == null) gradient = makeGradient(getWidth(), getHeight());
        canvas.drawBitmap(gradient, null,
                new Rect((int) left, (int) top, (int) right, (int) bottom),
                paint);

        // linhas do neutro (6500K / matiz 0)
        float neutralX = left + (TEMP_NEUTRAL - TEMP_MIN)
                / (TEMP_MAX - TEMP_MIN) * plotW();
        float neutralY = top + plotH() / 2f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        paint.setColor(0xAA000000);
        canvas.drawLine(neutralX, top, neutralX, bottom, paint);
        canvas.drawLine(left, neutralY, right, neutralY, paint);
        paint.setColor(0x66000000);
        canvas.drawRect(left, top, right, bottom, paint);

        // ponto atual
        float px = left + (clamp(temperature, TEMP_MIN, TEMP_MAX) - TEMP_MIN)
                / (TEMP_MAX - TEMP_MIN) * plotW();
        float py = top + (1f - (tint + 100f) / 200f) * plotH();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        canvas.drawCircle(px, py, 11f * density, paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(px, py, 8f * density, paint);
        paint.setColor(0xFF000000);
        canvas.drawCircle(px, py, 3f * density, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE: {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                updateFromTouch(e.getX(), e.getY(), true);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                updateFromTouch(e.getX(), e.getY(), false);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private void updateFromTouch(float px, float py, boolean dragging) {
        float fx = clamp((px - pad()) / plotW(), 0f, 1f);
        float fy = clamp((py - pad()) / plotH(), 0f, 1f);
        temperature = TEMP_MIN + fx * (TEMP_MAX - TEMP_MIN);
        // ímã suave no neutro para voltar fácil ao "como fotografado"
        if (Math.abs(temperature - TEMP_NEUTRAL) < 120f) {
            temperature = TEMP_NEUTRAL;
        }
        tint = (1f - fy) * 200f - 100f;
        if (Math.abs(tint) < 4f) tint = 0f;
        invalidate();
        if (listener != null) {
            listener.onWhiteBalanceChanged(temperature, tint, dragging);
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }
}
