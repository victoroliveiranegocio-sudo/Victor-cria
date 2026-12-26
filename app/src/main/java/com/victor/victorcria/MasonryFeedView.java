package com.victor.victorcria;

import android.graphics.BitmapFactory;
import android.media.ExifInterface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Feed de alvenaria estilo Pinterest: 2 colunas, altura de
 *  cada celula pela proporcao real da imagem (MasonryPolicy),
 *  rolagem infinita em lotes (nunca infla a biblioteca toda),
 *  toque abre o visualizador e segurar abre as opcoes da
 *  imagem (menu de contexto). Reusa ThumbLoader/cache do app;
 *  dados e links nao mudam. */
final class MasonryFeedView extends ElasticScrollView {
    interface Listener {
        void onTap(ImageRef ref, View cell);
        void onLongPress(ImageRef ref, View cell);
    }

    private final MainActivity host;
    private final Listener listener;
    private final LinearLayout[] columns = new LinearLayout[2];
    private final int[] columnHeights = new int[2];
    private List<ImageRef> refs = new ArrayList<>();
    private int shown = 0;
    private String refsSignature = "";
    private boolean backfilling = false;

    MasonryFeedView(MainActivity host, Listener listener) {
        super(host);
        this.host = host;
        this.listener = listener;
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(host.dp(8), host.dp(6), host.dp(8),
                host.dp(24));
        for (int i = 0; i < 2; i++) {
            columns[i] = new LinearLayout(host);
            columns[i].setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            if (i == 0) lp.rightMargin = host.dp(3);
            else lp.leftMargin = host.dp(3);
            row.addView(columns[i], lp);
        }
        addView(row, new LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT));
        setOnScrollChangeListener((v, x, y, ox, oy) -> maybeGrow());
    }

    void setRefs(List<ImageRef> newRefs) {
        String sig = signature(newRefs);
        if (sig.equals(refsSignature)) return;
        refsSignature = sig;
        refs = new ArrayList<>(newRefs);
        int keepY = getScrollY();
        rebuild();
        if (keepY > 0) post(() -> scrollTo(0, keepY));
        backfillAspects();
    }

    private static String signature(List<ImageRef> list) {
        StringBuilder sb = new StringBuilder();
        sb.append(list.size());
        for (ImageRef r : list) {
            if (r != null && r.item != null) {
                sb.append('|').append(r.item.id)
                        .append(':').append(r.item.width)
                        .append('x').append(r.item.height)
                        .append(':').append(r.item.title)
                        .append(':').append(r.item.hasNote());
            }
        }
        return sb.toString();
    }

    private int columnWidthPx() {
        int w = getWidth();
        if (w <= 0) {
            w = host.getResources().getDisplayMetrics().widthPixels;
        }
        return Math.max(1, (w - host.dp(22)) / 2);
    }

    private void rebuild() {
        for (LinearLayout c : columns) c.removeAllViews();
        columnHeights[0] = 0;
        columnHeights[1] = 0;
        shown = 0;
        grow();
    }

    private void maybeGrow() {
        View child = getChildAt(0);
        if (child == null || shown >= refs.size()) return;
        if (MasonryPolicy.nearBottom(getScrollY(), getHeight(),
                child.getHeight(), host.dp(900))) {
            grow();
        }
    }

    private void grow() {
        int end = MasonryPolicy.batchEnd(shown, refs.size());
        int colW = columnWidthPx();
        for (int i = shown; i < end; i++) {
            ImageRef ref = refs.get(i);
            if (ref == null || ref.item == null) continue;
            int h = MasonryPolicy.cellHeight(colW,
                    ref.item.width, ref.item.height);
            int col = MasonryPolicy.nextColumn(columnHeights);
            View cell = cell(ref, colW, h);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, h);
            lp.bottomMargin = host.dp(6);
            columns[col].addView(cell, lp);
            columnHeights[col] += h + host.dp(6);
            for (int k = 1; k <= 8; k++) {
                int j = i + k;
                if (j < refs.size() && refs.get(j) != null) {
                    host.thumbLoader.prefetchImage(refs.get(j).item);
                }
            }
        }
        shown = end;
    }

    private View cell(final ImageRef ref, int colW, int h) {
        FrameLayout frame = new FrameLayout(host);
        GradientImageView thumb = new GradientImageView(host);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setBackground(host.roundedBg(Ui.SURFACE_ALT, 22));
        thumb.setCornerRadiusPx(host.dp(22));
        frame.addView(thumb, new FrameLayout.LayoutParams(-1, -1));
        host.loadThumbInto(thumb, ref.item);
        if (ref.item.hasNote()) {
            TextView badge = host.text("✎", 15.0f,
                    Ui.ACCENT_TEXT, true);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(host.roundedBg(Ui.SELECT, 16));
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                    host.dp(28), host.dp(28),
                    Gravity.TOP | Gravity.START);
            blp.setMargins(host.dp(6), host.dp(6), 0, 0);
            frame.addView(badge, blp);
        }
        if (ref.item.hasTitle()) {
            TextView title = host.text(ref.item.title.trim(),
                    12.0f, 0xFFFFFFFF, true);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(host.dp(8), host.dp(3),
                    host.dp(8), host.dp(3));
            title.setBackground(host.roundedBg(-1291845632, 8));
            FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                    -2, -2, Gravity.BOTTOM | Gravity.START);
            tlp.setMargins(host.dp(6), 0, host.dp(6), host.dp(6));
            frame.addView(title, tlp);
        }
        frame.setOnClickListener(v -> listener.onTap(ref, v));
        frame.setOnLongClickListener(v -> {
            listener.onLongPress(ref, v);
            return true;
        });
        return frame;
    }

    /** Proporcoes antigas nao persistidas: le os limites do
     *  arquivo fora da UI uma vez, grava no item (JSON ganha
     *  w/h opcionais, backup antigo continua valendo) e
     *  remonta o feed ja na altura certa. */
    private void backfillAspects() {
        if (backfilling) return;
        final List<ImageRef> pending = new ArrayList<>();
        for (ImageRef r : refs) {
            if (r != null && r.item != null
                    && (r.item.width <= 0 || r.item.height <= 0)) {
                pending.add(r);
            }
        }
        if (pending.isEmpty()) return;
        backfilling = true;
        new Thread(() -> {
            boolean changed = false;
            for (ImageRef r : pending) {
                try {
                    File f = host.store.imageFile(r.item);
                    BitmapFactory.Options o =
                            new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                    int w = o.outWidth;
                    int h = o.outHeight;
                    try {
                        int ori = new ExifInterface(
                                f.getAbsolutePath()).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL);
                        if (ori >= 5 && ori <= 8) {
                            int t = w; w = h; h = t;
                        }
                    } catch (Exception ignored) { }
                    if (w > 0 && h > 0) {
                        r.item.width = w;
                        r.item.height = h;
                        changed = true;
                    }
                } catch (Exception ignored) { }
            }
            final boolean didChange = changed;
            host.runOnUiThread(() -> {
                backfilling = false;
                if (didChange) {
                    host.store.save();
                    refsSignature = "";
                    setRefs(refs);
                }
            });
        }, "vc-masonry-aspect").start();
    }
}
