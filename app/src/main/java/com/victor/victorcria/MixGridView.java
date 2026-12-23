package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Grade do Mesclar: cores em quadrados de cantos arredondados,
 * como amostras soltas, sem número nem borda. Desenha tudo numa
 * View só (a roda completa tem 876 cores) e marca a seleção com
 * selo da ordem da camada. Fontes por família (roda, tabela)
 * leem coluna a coluna; fontes comuns leem linha a linha.
 */
public class MixGridView extends View {
    public interface Listener {
        void onColorTap(int index);
    }

    private int[] colors = new int[0];
    private final List<Integer> selectedOrder = new ArrayList<>();
    private int columns = 1;
    private int rows = 1;
    private boolean columnMajor = false;
    private int cellPx = 96;
    private int badgeColor = Color.parseColor("#FFB300");
    private int badgeTextColor = Color.BLACK;
    private Listener listener;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public MixGridView(Context context) {
        super(context);
        setClickable(true);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setGrid(int[] colors, List<Integer> selectedOrder,
                        int columns, int rows, boolean columnMajor,
                        int cellPx, int badgeColor, int badgeTextColor) {
        this.colors = colors != null ? colors : new int[0];
        this.selectedOrder.clear();
        if (selectedOrder != null) this.selectedOrder.addAll(selectedOrder);
        this.columns = Math.max(1, columns);
        this.rows = Math.max(1, rows);
        this.columnMajor = columnMajor;
        this.cellPx = Math.max(24, cellPx);
        this.badgeColor = badgeColor;
        this.badgeTextColor = badgeTextColor;
        requestLayout();
        invalidate();
    }

    public void refreshSelection(List<Integer> selectedOrder) {
        this.selectedOrder.clear();
        if (selectedOrder != null) this.selectedOrder.addAll(selectedOrder);
        invalidate();
    }

    private int indexAt(int col, int row) {
        return columnMajor ? col * rows + row : row * columns + col;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(
                columns * cellPx + getPaddingLeft() + getPaddingRight(),
                rows * cellPx + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (colors.length == 0) return;
        // recorte: só desenha as células visíveis
        android.graphics.Rect clip = canvas.getClipBounds();
        int colFrom = Math.max(0, (clip.left - getPaddingLeft()) / cellPx);
        int colTo = Math.min(columns - 1, (clip.right - getPaddingLeft()) / cellPx);
        int rowFrom = Math.max(0, (clip.top - getPaddingTop()) / cellPx);
        int rowTo = Math.min(rows - 1, (clip.bottom - getPaddingTop()) / cellPx);
        Map<Integer, Integer> selPos = new HashMap<>();
        for (int i = 0; i < selectedOrder.size(); i++) selPos.put(selectedOrder.get(i), i);
        float gap = Math.max(2f, cellPx * 0.07f);
        float radius = cellPx * 0.24f;
        for (int col = colFrom; col <= colTo; col++) {
            for (int row = rowFrom; row <= rowTo; row++) {
                int index = indexAt(col, row);
                if (index < 0 || index >= colors.length) continue;
                float left = getPaddingLeft() + col * cellPx;
                float top = getPaddingTop() + row * cellPx;
                rect.set(left + gap, top + gap,
                        left + cellPx - gap, top + cellPx - gap);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(colors[index]);
                canvas.drawRoundRect(rect, radius, radius, paint);
                Integer sel = selPos.get(index);
                if (sel != null) {
                    // selo com a ordem da camada, sem linha de borda
                    float badgeR = cellPx * 0.26f;
                    float bx = rect.right - badgeR * 0.55f;
                    float by = rect.top + badgeR * 0.55f;
                    paint.setColor(badgeColor);
                    canvas.drawCircle(bx, by, badgeR, paint);
                    textPaint.setColor(badgeTextColor);
                    textPaint.setFakeBoldText(true);
                    textPaint.setTextAlign(Paint.Align.CENTER);
                    textPaint.setTextSize(badgeR * 1.15f);
                    Paint.FontMetrics fm = textPaint.getFontMetrics();
                    canvas.drawText(String.valueOf(sel + 1), bx,
                            by - (fm.ascent + fm.descent) / 2f, textPaint);
                }
            }
        }
    }

    private float downX = -1, downY = -1;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            // arrasto (rolar a grade) não seleciona: só toque parado
            float slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
            if (downX < 0 || Math.hypot(event.getX() - downX, event.getY() - downY) > slop
                    || event.getPointerCount() > 1) {
                downX = -1;
                return true;
            }
            downX = -1;
            if (listener != null) {
                int col = (int) ((event.getX() - getPaddingLeft()) / cellPx);
                int row = (int) ((event.getY() - getPaddingTop()) / cellPx);
                if (col >= 0 && col < columns && row >= 0 && row < rows) {
                    int index = indexAt(col, row);
                    if (index >= 0 && index < colors.length) {
                        performClick();
                        listener.onColorTap(index);
                        return true;
                    }
                }
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
