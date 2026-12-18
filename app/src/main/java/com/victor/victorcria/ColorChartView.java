package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Grade de cores numerada estilo tabela de caixa de lápis
 * (ex.: "240 EXCLUSIVE COLORS"): colunas de amostras com número ao lado,
 * numeração descendo por cada coluna. Desenha tudo numa View só, então
 * aguenta ~800 cores sem criar centenas de botões.
 */
public class ColorChartView extends View {
    public interface Listener {
        void onColorTap(int index);
    }

    private int[] colors = new int[0];
    private final List<Integer> selectedOrder = new ArrayList<>();
    private int columns = 6;
    private int cellWidthPx = 0; // 0 = divide a largura disponível
    private int cellHeightPx = 64;
    private float numberTextPx = 30f;
    private int numberColor = Color.WHITE;
    private int badgeColor = Color.parseColor("#FFB300");
    private int badgeTextColor = Color.BLACK;
    private Listener listener;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public ColorChartView(Context context) {
        super(context);
        setClickable(true);
    }

    public void setCellWidthPx(int px) { this.cellWidthPx = px; }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setChart(int[] colors, List<Integer> selectedOrder, int columns,
                         int cellHeightPx, float numberTextPx,
                         int numberColor, int badgeColor, int badgeTextColor) {
        this.colors = colors != null ? colors : new int[0];
        this.selectedOrder.clear();
        if (selectedOrder != null) this.selectedOrder.addAll(selectedOrder);
        this.columns = Math.max(1, columns);
        this.cellHeightPx = Math.max(24, cellHeightPx);
        this.numberTextPx = numberTextPx;
        this.numberColor = numberColor;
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

    private int rows() {
        if (colors.length == 0) return 0;
        return (colors.length + columns - 1) / columns;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = cellWidthPx > 0
                ? columns * cellWidthPx + getPaddingLeft() + getPaddingRight()
                : MeasureSpec.getSize(widthMeasureSpec);
        int height = rows() * cellHeightPx + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int rows = rows();
        if (rows == 0) return;
        float availW = getWidth() - getPaddingLeft() - getPaddingRight();
        float cellW = cellWidthPx > 0 ? cellWidthPx : availW / columns;
        // recorte: só desenha colunas/linhas visíveis (800 células -> ~100)
        android.graphics.Rect clip = canvas.getClipBounds();
        int colFrom = Math.max(0, (int) ((clip.left - getPaddingLeft()) / cellW));
        int colTo = Math.min(columns - 1, (int) ((clip.right - getPaddingLeft()) / cellW));
        int rowFrom = Math.max(0, (clip.top - getPaddingTop()) / cellHeightPx);
        int rowTo = Math.min(rows - 1, (clip.bottom - getPaddingTop()) / cellHeightPx);
        java.util.Map<Integer, Integer> selPos = new java.util.HashMap<>();
        for (int i = 0; i < selectedOrder.size(); i++) selPos.put(selectedOrder.get(i), i);
        float gap = Math.max(2f, cellW * 0.04f);
        textPaint.setTextSize(numberTextPx);
        textPaint.setFakeBoldText(false);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        for (int col = colFrom; col <= colTo; col++) {
          for (int row = rowFrom; row <= rowTo; row++) {
            int index = col * rows + row;
            if (index >= colors.length) continue;
            float left = getPaddingLeft() + col * cellW;
            float top = getPaddingTop() + row * cellHeightPx;
            float swatchW = cellW * 0.52f;
            // amostra de cor (retângulo arredondado, como na tabela impressa)
            rect.set(left + gap, top + gap, left + swatchW - gap, top + cellHeightPx - gap);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colors[index]);
            float radius = Math.min(8f, cellHeightPx * 0.18f);
            canvas.drawRoundRect(rect, radius, radius, paint);
            Integer sel = selPos.get(index);
            int orderPos = sel == null ? -1 : sel;
            if (orderPos >= 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(3f, cellHeightPx * 0.09f));
                paint.setColor(badgeColor);
                canvas.drawRoundRect(rect, radius, radius, paint);
                // selo com a posição na ordem das camadas
                float badgeR = cellHeightPx * 0.30f;
                float bx = rect.right - badgeR * 0.4f;
                float by = rect.top + badgeR * 0.4f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(badgeColor);
                canvas.drawCircle(bx, by, badgeR, paint);
                textPaint.setColor(badgeTextColor);
                textPaint.setFakeBoldText(true);
                textPaint.setTextAlign(Paint.Align.CENTER);
                float badgeTextPx = numberTextPx * 0.95f;
                textPaint.setTextSize(badgeTextPx);
                Paint.FontMetrics bfm = textPaint.getFontMetrics();
                canvas.drawText(String.valueOf(orderPos + 1), bx,
                        by - (bfm.ascent + bfm.descent) / 2f, textPaint);
                textPaint.setTextSize(numberTextPx);
                textPaint.setFakeBoldText(false);
            }
            // número da cor ao lado da amostra
            textPaint.setColor(numberColor);
            textPaint.setTextAlign(Paint.Align.LEFT);
            String number = String.format(Locale.ROOT, "%03d", index + 1);
            float textX = left + swatchW + gap;
            float textY = top + cellHeightPx / 2f - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(number, textX, textY, textPaint);
          }
        }
    }

    private float downX = -1, downY = -1;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = event.getX(); downY = event.getY();
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            // arrasto não seleciona: só toque parado (dentro do slop)
            float slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
            if (downX < 0 || Math.hypot(event.getX() - downX, event.getY() - downY) > slop
                    || event.getPointerCount() > 1) {
                downX = -1;
                return true;
            }
            downX = -1;
            int rows = rows();
            if (rows > 0 && listener != null) {
                float availW = getWidth() - getPaddingLeft() - getPaddingRight();
                float cellW = cellWidthPx > 0 ? cellWidthPx : availW / columns;
                int col = (int) ((event.getX() - getPaddingLeft()) / cellW);
                int row = (int) ((event.getY() - getPaddingTop()) / cellHeightPx);
                if (col >= 0 && col < columns && row >= 0 && row < rows) {
                    int index = col * rows + row;
                    if (index < colors.length) {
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
