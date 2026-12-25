package com.victor.victorcria;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Feed de imagens grandes (pasta aberta e aba Imagens):
 *  uma imagem por linha, rolando na vertical como no print,
 *  nota do usuário abaixo quando houver e ⋮ no canto inferior
 *  direito da imagem com as opções dela. Sem caixa nem borda:
 *  só a imagem de cantos arredondados e o texto solto embaixo.
 *  Tocar na imagem abre o visualizador existente (tela cheia,
 *  fundo desfocado, paginação colada) pelo clique do item. */
final class ImageFeedAdapter extends BaseAdapter {
    private final MainActivity host;
    private final List<ImageRef> refs;
    private final boolean inFolder;

    private static final class Holder {
        GradientImageView image;
        TextView folder;
        TextView title;
        TextView note;
        Button dots;
        FrameLayout imageBox;
    }

    ImageFeedAdapter(MainActivity host, List<ImageRef> refs,
            boolean inFolder) {
        this.host = host;
        this.refs = refs;
        this.inFolder = inFolder;
    }

    @Override public int getCount() { return refs.size(); }

    @Override public Object getItem(int i) {
        return i >= 0 && i < refs.size() ? refs.get(i) : null;
    }

    @Override public long getItemId(int i) { return i; }

    @Override
    public View getView(int i, View view, ViewGroup parent) {
        Holder h;
        LinearLayout root;
        if (view instanceof LinearLayout
                && view.getTag() instanceof Holder) {
            root = (LinearLayout) view;
            h = (Holder) view.getTag();
        } else {
            root = new LinearLayout(host);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(host.dp(16), host.dp(10),
                    host.dp(16), host.dp(14));
            h = new Holder();
            h.imageBox = new FrameLayout(host);
            h.image = new GradientImageView(host);
            h.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            h.image.setBackground(host.roundedBg(Ui.SURFACE_ALT, 24));
            h.image.setCornerRadiusPx(host.dp(24));
            h.imageBox.addView(h.image,
                    new FrameLayout.LayoutParams(-1, -1));
            // ⋮ solto no canto inferior direito da imagem, sem
            // caixa: só o glifo com sombra para ler sobre a foto
            h.dots = host.chip("⋮", false);
            h.dots.setTextSize(24.0f);
            h.dots.setTextColor(0xFFFFFFFF);
            h.dots.setShadowLayer(host.dp(3), 0, host.dp(1),
                    0xCC000000);
            h.dots.setContentDescription("Opções da imagem");
            FrameLayout.LayoutParams dotsLp =
                    new FrameLayout.LayoutParams(
                            host.dp(52), host.dp(52),
                            Gravity.BOTTOM | Gravity.END);
            dotsLp.setMargins(0, 0, host.dp(4), host.dp(4));
            h.dots.setLayoutParams(dotsLp);
            h.imageBox.addView(h.dots);
            root.addView(h.imageBox,
                    new LinearLayout.LayoutParams(-1, -2));
            h.folder = host.text("", 13.0f, Ui.TEXT, true);
            h.folder.setSingleLine(true);
            h.folder.setEllipsize(TextUtils.TruncateAt.END);
            h.folder.setPadding(host.dp(2), host.dp(10), 0, 0);
            root.addView(h.folder);
            h.title = host.text("", 15.0f, Ui.TEXT, true);
            h.title.setPadding(host.dp(2), host.dp(8), 0, 0);
            root.addView(h.title);
            h.note = host.text("", 14.0f, Ui.TEXT_DIM, false);
            h.note.setPadding(host.dp(2), host.dp(4), host.dp(2), 0);
            root.addView(h.note);
            root.setTag(h);
        }
        int width = host.getResources().getDisplayMetrics().widthPixels
                - host.dp(32);
        int height = FeedPolicy.imageHeightPx(width,
                Math.round(host.getResources()
                        .getDisplayMetrics().heightPixels * 0.62f));
        LinearLayout.LayoutParams boxLp =
                (LinearLayout.LayoutParams) h.imageBox.getLayoutParams();
        if (boxLp == null || boxLp.height != height) {
            h.imageBox.setLayoutParams(
                    new LinearLayout.LayoutParams(-1, height));
        }
        if (!(root.getLayoutParams() instanceof AbsListView.LayoutParams)) {
            root.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        }
        ImageRef ref = i >= 0 && i < refs.size() ? refs.get(i) : null;
        if (ref == null || ref.item == null) {
            h.image.setTag(null);
            h.image.setImageBitmap(null);
            h.folder.setVisibility(View.GONE);
            h.title.setVisibility(View.GONE);
            h.note.setVisibility(View.GONE);
            h.dots.setVisibility(View.GONE);
            h.dots.setOnClickListener(null);
            return root;
        }
        host.thumbLoader.loadFeedInto(h.image, ref.item);
        h.dots.setVisibility(View.VISIBLE);
        final ImageRef tapped = ref;
        h.dots.setOnClickListener(v ->
                host.imageOptions(tapped.topic, tapped.item, inFolder));
        if (!inFolder && ref.topic != null
                && FeedPolicy.titleVisible(ref.topic.name)) {
            h.folder.setText(ref.topic.name);
            h.folder.setVisibility(View.VISIBLE);
        } else {
            h.folder.setVisibility(View.GONE);
        }
        if (FeedPolicy.titleVisible(ref.item.title)) {
            h.title.setText(ref.item.title.trim());
            h.title.setVisibility(View.VISIBLE);
        } else {
            h.title.setVisibility(View.GONE);
        }
        if (FeedPolicy.noteVisible(ref.item.note)) {
            h.note.setText(ref.item.note.trim());
            h.note.setVisibility(View.VISIBLE);
        } else {
            h.note.setVisibility(View.GONE);
        }
        return root;
    }
}
