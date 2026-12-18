package com.victor.victorcria;

import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Pinça na grade densa/sites: ajusta colunas por gesto. Extraído da MainActivity na refatoração. */
final class DensePinchListener implements View.OnTouchListener {
    private final MainActivity host;
    private final Supplier<Integer> currentColumns;
    private final ScaleGestureDetector detector;
    private final Consumer<Integer> onColumns;
    private boolean pinching = false;
    private float startSpan = 0.0f;

    DensePinchListener(MainActivity host, Supplier<Integer> supplier, Consumer<Integer> consumer) {
        this.host = host;
        this.currentColumns = supplier;
        this.onColumns = consumer;
        this.detector = new ScaleGestureDetector(host, new ScaleGestureDetector.SimpleOnScaleGestureListener() { // from class: com.victor.victorcria.MainActivity.DensePinchListener.1
            @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
            public boolean onScale(ScaleGestureDetector scaleGestureDetector) {
                if (DensePinchListener.this.startSpan <= 0.0f) {
                    DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                    return true;
                }
                float currentSpan = scaleGestureDetector.getCurrentSpan() / DensePinchListener.this.startSpan;
                if (currentSpan < 0.8f) {
                    DensePinchListener.this.step(1);
                    DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                } else if (currentSpan > 1.25f) {
                    DensePinchListener.this.step(-1);
                    DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                }
                return true;
            }

            @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
            public boolean onScaleBegin(ScaleGestureDetector scaleGestureDetector) {
                DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                return true;
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void step(int i) {
        int intValue = this.currentColumns.get().intValue();
        int stepDenseLevel = UrlUtil.stepDenseLevel(intValue, i);
        if (stepDenseLevel != intValue) {
            this.onColumns.accept(Integer.valueOf(stepDenseLevel));
        }
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 0 && !view.hasFocus()) {
            view.requestFocus();
        }
        this.detector.onTouchEvent(motionEvent);
        if (motionEvent.getPointerCount() >= 2) {
            if (!this.pinching) {
                this.pinching = true;
                MotionEvent obtain = MotionEvent.obtain(motionEvent.getDownTime(), motionEvent.getEventTime(), 3, motionEvent.getX(), motionEvent.getY(), motionEvent.getMetaState());
                view.onTouchEvent(obtain);
                obtain.recycle();
            }
            return true;
        }
        if (!this.pinching) {
            return false;
        }
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 1 || actionMasked == 3) {
            this.pinching = false;
        }
        return true;
    }
}
