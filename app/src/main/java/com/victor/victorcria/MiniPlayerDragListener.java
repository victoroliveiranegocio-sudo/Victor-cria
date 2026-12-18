package com.victor.victorcria;

import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/** Arrastar o mini player (e toque na pílula para expandir). Extraído da MainActivity na refatoração. */
final class MiniPlayerDragListener implements View.OnTouchListener {
    private final MainActivity host;
    private float downRawX;
    private float downRawY;
    private final boolean isPill;
    private boolean moved;
    private int startLeft;
    private int startTop;

    MiniPlayerDragListener(MainActivity host, boolean z) {
        this.host = host;
        this.isPill = z;
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View view, MotionEvent motionEvent) {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) host.miniPlayerView.getLayoutParams();
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            this.downRawX = motionEvent.getRawX();
            this.downRawY = motionEvent.getRawY();
            this.startLeft = layoutParams.leftMargin;
            this.startTop = layoutParams.topMargin;
            this.moved = false;
            return true;
        }
        if (actionMasked != 1) {
            if (actionMasked == 2) {
                float rawX = motionEvent.getRawX() - this.downRawX;
                float rawY = motionEvent.getRawY() - this.downRawY;
                if (!this.moved && Math.hypot(rawX, rawY) > host.dp(8)) {
                    this.moved = true;
                }
                if (this.moved) {
                    int max = Math.max(0, host.root.getWidth() - host.miniPlayerView.getWidth());
                    int max2 = Math.max(0, host.root.getHeight() - host.miniPlayerView.getHeight());
                    layoutParams.leftMargin = MathUtil.clampInt(Math.round(this.startLeft + rawX), 0, max);
                    layoutParams.topMargin = MathUtil.clampInt(Math.round(this.startTop + rawY), 0, max2);
                    host.miniPlayerView.setLayoutParams(layoutParams);
                }
                return true;
            }
            if (actionMasked != 3) {
                return false;
            }
        }
        if (this.moved) {
            host.snapMiniPlayerToEdge();
        } else if (this.isPill && motionEvent.getActionMasked() == 1) {
            host.setMiniPlayerCollapsed(false);
        }
        return true;
    }
}
