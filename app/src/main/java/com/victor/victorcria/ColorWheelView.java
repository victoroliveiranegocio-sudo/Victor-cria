package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class ColorWheelView extends View {
    private final Paint bitmapPaint;
    private float hue;
    private Listener listener;
    private final List<float[]> markers;
    private final Paint paint;
    private float saturation;
    private float value;
    private Bitmap wheelBitmap;
    private float wheelValue;
    private static Bitmap cachedWheel;
    private static float cachedWheelValue = -1.0f;
    private static final int[] wheelPixels = new int[176400];

    /** Bytes da roda em cache (420x420, abaixo do teto de 1 MB). */
    static int cachedWheelBytes() {
        synchronized (ColorWheelView.class) {
            return cachedWheel != null ? cachedWheel.getByteCount() : 0;
        }
    }

    /** Esvazia a roda em cache (botão Limpar cache). */
    static void clearCachedWheel() {
        synchronized (ColorWheelView.class) {
            cachedWheel = null;
            cachedWheelValue = -1.0f;
        }
    }

    public interface Listener {
        void onBaseChanged(float f, float f2);
    }

    public ColorWheelView(Context context) {
        super(context);
        this.hue = 40.0f;
        this.saturation = 0.85f;
        this.value = 0.95f;
        this.markers = new ArrayList();
        this.wheelValue = -1.0f;
        this.paint = new Paint(1);
        this.bitmapPaint = new Paint(3);
    }

    private Bitmap buildWheel(float f) {
        // valor quantizado + cache compartilhado: arrastar o brilho não
        // reconstrói a roda a cada passo nem a cada entrada na aba Cores
        float q = Math.round(f * 20.0f) / 20.0f;
        synchronized (ColorWheelView.class) {
            if (cachedWheel != null && Math.abs(cachedWheelValue - q) < 0.001f) {
                return cachedWheel;
            }
        }
        Bitmap createBitmap = Bitmap.createBitmap(420, 420, Bitmap.Config.ARGB_8888);
        float f2 = 420 / 2.0f;
        float f3 = f2 - 2.0f;
        int[] iArr = wheelPixels;
        f = q;
        float[] fArr = new float[3];
        fArr[2] = f;
        for (int i = 0; i < 420; i++) {
            for (int i2 = 0; i2 < 420; i2++) {
                float f4 = i2 - f2;
                float f5 = i - f2;
                float sqrt = (float) Math.sqrt((f4 * f4) + (f5 * f5));
                if (sqrt > f3) {
                    iArr[(i * 420) + i2] = 0;
                } else {
                    float degrees = (float) Math.toDegrees(Math.atan2(f5, f4));
                    if (degrees < 0.0f) {
                        degrees += 360.0f;
                    }
                    fArr[0] = degrees;
                    fArr[1] = Math.min(1.0f, sqrt / f3);
                    iArr[(i * 420) + i2] = Color.HSVToColor(fArr);
                }
            }
        }
        createBitmap.setPixels(iArr, 0, 420, 0, 0, 420, 420);
        synchronized (ColorWheelView.class) {
            cachedWheel = createBitmap;
            cachedWheelValue = q;
        }
        return createBitmap;
    }

    private void drawMarker(Canvas canvas, float f, float f2, float f3, float f4, float f5, boolean z) {
        double radians = Math.toRadians(f4);
        double d = f3 * f5;
        float cos = f + ((float) (Math.cos(radians) * d));
        float sin = f2 + ((float) (Math.sin(radians) * d));
        float f6 = z ? 17.0f : 12.0f;
        float[] fArr = {f4, f5, this.value};
        this.paint.setStyle(Paint.Style.FILL);
        this.paint.setColor(Color.HSVToColor(fArr));
        canvas.drawCircle(cos, sin, f6, this.paint);
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth(z ? 4.0f : 3.0f);
        this.paint.setColor(-1);
        canvas.drawCircle(cos, sin, f6, this.paint);
        this.paint.setColor(-16777216);
        this.paint.setStrokeWidth(1.5f);
        canvas.drawCircle(cos, sin, f6 + 2.5f, this.paint);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth() / 2.0f;
        float height = getHeight() / 2.0f;
        float min = (Math.min(getWidth(), getHeight()) / 2.0f) - 6.0f;
        if (this.wheelBitmap == null || Math.abs(this.wheelValue - this.value) > 0.05f) {
            this.wheelBitmap = buildWheel(this.value);
            this.wheelValue = this.value;
        }
        canvas.drawBitmap(this.wheelBitmap, (Rect) null, new RectF(width - min, height - min, width + min, height + min), this.bitmapPaint);
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth(2.0f);
        this.paint.setColor(Color.parseColor("#444444"));
        canvas.drawCircle(width, height, min, this.paint);
        for (float[] fArr : this.markers) {
            drawMarker(canvas, width, height, min, fArr[0], fArr[1], false);
        }
        drawMarker(canvas, width, height, min, this.hue, this.saturation, true);
        this.paint.setStyle(Paint.Style.FILL);
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0 && getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (actionMasked != 0 && actionMasked != 2) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        float min = (Math.min(getWidth(), getHeight()) / 2.0f) - 6.0f;
        float x = motionEvent.getX() - (getWidth() / 2.0f);
        float y = motionEvent.getY() - (getHeight() / 2.0f);
        float sqrt = (float) Math.sqrt((x * x) + (y * y));
        float degrees = (float) Math.toDegrees(Math.atan2(y, x));
        if (degrees < 0.0f) {
            degrees += 360.0f;
        }
        this.hue = degrees;
        this.saturation = Math.max(0.0f, Math.min(1.0f, sqrt / min));
        invalidate();
        Listener listener = this.listener;
        if (listener != null) {
            listener.onBaseChanged(this.hue, this.saturation);
        }
        return true;
    }

    public void setBase(float f, float f2, float f3) {
        this.hue = f;
        this.saturation = f2;
        this.value = f3;
        invalidate();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setMarkerColors(List<Integer> list) {
        this.markers.clear();
        float[] fArr = new float[3];
        Iterator<Integer> it = list.iterator();
        while (it.hasNext()) {
            Color.colorToHSV(it.next().intValue(), fArr);
            this.markers.add(new float[]{fArr[0], fArr[1]});
        }
        invalidate();
    }

    public void setValue(float f) {
        this.value = f;
        invalidate();
    }
}
