package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.Point;
import android.view.View;

/** Sombra do item arrastado ao reordenar grades. */
final class ReorderShadowBuilder extends View.DragShadowBuilder {
    private final int touchX;
    private final int touchY;

    ReorderShadowBuilder(View view, int i, int i2) {
        super(view);
        this.touchX = i;
        this.touchY = i2;
    }

    @Override // android.view.View.DragShadowBuilder
    public void onDrawShadow(Canvas canvas) {
        View view = getView();
        float alpha = view.getAlpha();
        view.setAlpha(1.0f);
        view.draw(canvas);
        view.setAlpha(alpha);
    }

    @Override // android.view.View.DragShadowBuilder
    public void onProvideShadowMetrics(Point point, Point point2) {
        View view = getView();
        point.set(view.getWidth(), view.getHeight());
        point2.set(Math.max(0, Math.min(view.getWidth(), this.touchX)), Math.max(0, Math.min(view.getHeight(), this.touchY)));
    }
}
