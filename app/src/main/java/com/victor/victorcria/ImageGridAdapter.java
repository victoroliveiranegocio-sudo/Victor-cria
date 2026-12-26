package com.victor.victorcria;

import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.List;

/** Grade de imagens (seleção e reordenação). Extraído da MainActivity na refatoração. */
final class ImageGridAdapter extends BaseAdapter {
    private final MainActivity host;
    private final List<ImageRef> refs;
    private final boolean selectable;

    /** Assinatura de tema por célula: fundo/raio/fonte só são
     *  reaplicados quando o tema muda, não a cada bind da rolagem
     *  (alocar 4 GradientDrawable por célula travava a grade).
     *  Miniaturas continuam coladas e com o mesmo canto. */
    private final java.util.WeakHashMap<View, String> styleSigs =
            new java.util.WeakHashMap<>();

    ImageGridAdapter(MainActivity host, List<ImageRef> list, boolean z) {
        this.host = host;
        this.refs = list;
        this.selectable = z;
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.refs.size();
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        return i >= 0 && i < this.refs.size() ? this.refs.get(i) : null;
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        FrameLayout frameLayout;
        ViewHolders.ImageHolder imageHolder;
        int imageColumns = (this.selectable && host.selectionMode) ? MainActivity.TAB_LESSONS : host.imageColumns();
        int dp = host.getResources().getDisplayMetrics().widthPixels / imageColumns;
        int min = (this.selectable && host.selectionMode) ? Math.min(dp, Math.max(host.dp(56), ((int) (host.getResources().getDisplayMetrics().heightPixels * 0.62f)) / MainActivity.TAB_LESSONS)) : dp;
        int i2 = 8;
        if ((view instanceof FrameLayout) && (view.getTag() instanceof ViewHolders.ImageHolder)) {
            frameLayout = (FrameLayout) view;
            imageHolder = (ViewHolders.ImageHolder) view.getTag();
        } else {
            frameLayout = new FrameLayout(host);
            imageHolder = new ViewHolders.ImageHolder();
            // cantos arredondados recortados no desenho (canvas),
            // raio reaplicado a cada bind: clipToOutline falhava em
            // vista reciclada e algumas miniaturas voltavam quadradas
            GradientImageView thumb = new GradientImageView(host);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageHolder.image = thumb;
            frameLayout.addView(imageHolder.image, new FrameLayout.LayoutParams(-1, -1));
            imageHolder.check = host.text("✓", 18.0f, Ui.ACCENT_TEXT, true);
            imageHolder.check.setGravity(17);
            imageHolder.check.setBackground(host.roundedBg(Ui.SELECT, 20));
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(host.dp(34), host.dp(34));
            layoutParams.gravity = 8388661;
            layoutParams.setMargins(0, host.dp(MainActivity.TAB_PROFILE), host.dp(MainActivity.TAB_PROFILE), 0);
            imageHolder.check.setLayoutParams(layoutParams);
            frameLayout.addView(imageHolder.check);
            imageHolder.noteBadge = host.text("✎", 15.0f, Ui.ACCENT_TEXT, true);
            imageHolder.noteBadge.setGravity(17);
            imageHolder.noteBadge.setBackground(host.roundedBg(Ui.SELECT, 16));
            FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(host.dp(28), host.dp(28));
            layoutParams2.gravity = 8388659;
            layoutParams2.setMargins(host.dp(MainActivity.TAB_PROFILE), host.dp(MainActivity.TAB_PROFILE), 0, 0);
            imageHolder.noteBadge.setLayoutParams(layoutParams2);
            frameLayout.addView(imageHolder.noteBadge);
            imageHolder.titleLabel = host.text("", 12.0f, 0xFFFFFFFF, true);
            imageHolder.titleLabel.setSingleLine(true);
            imageHolder.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
            imageHolder.titleLabel.setPadding(host.dp(8), host.dp(3), host.dp(8), host.dp(3));
            imageHolder.titleLabel.setBackground(host.roundedBg(-1291845632, 8));
            FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(-2, -2);
            layoutParams3.gravity = 8388691;
            layoutParams3.setMargins(host.dp(MainActivity.TAB_PROFILE), 0, host.dp(MainActivity.TAB_PROFILE), host.dp(MainActivity.TAB_PROFILE));
            imageHolder.titleLabel.setLayoutParams(layoutParams3);
            frameLayout.addView(imageHolder.titleLabel);
            imageHolder.dragBadge = host.text("⠿", 17.0f, Ui.ACCENT_TEXT, true);
            imageHolder.dragBadge.setGravity(17);
            imageHolder.dragBadge.setBackground(host.roundedBg(Ui.SELECT, 18));
            FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(host.dp(32), host.dp(32));
            layoutParams4.gravity = 8388661;
            layoutParams4.setMargins(0, host.dp(MainActivity.TAB_PROFILE), host.dp(MainActivity.TAB_PROFILE), 0);
            imageHolder.dragBadge.setLayoutParams(layoutParams4);
            frameLayout.addView(imageHolder.dragBadge);
            frameLayout.setTag(imageHolder);
        }
        String styleSig = Ui.SURFACE_ALT + ":" + Ui.SELECT + ":"
                + Appearance.radiusFor(10) + ":" + Appearance.font;
        if (!styleSig.equals(styleSigs.get(frameLayout))) {
            styleSigs.put(frameLayout, styleSig);
            imageHolder.image.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
            if (imageHolder.image instanceof GradientImageView) {
                ((GradientImageView) imageHolder.image).setCornerRadiusPx(
                        host.dp(Math.min(Appearance.radiusFor(10), 16)));
            }
            imageHolder.check.setBackground(host.roundedBg(Ui.SELECT, 20));
            imageHolder.noteBadge.setBackground(host.roundedBg(Ui.SELECT, 16));
            imageHolder.dragBadge.setBackground(host.roundedBg(Ui.SELECT, 18));
            imageHolder.titleLabel.setTypeface(Appearance.typeface(true));
            imageHolder.titleLabel.setTextColor(0xFFFFFFFF); // faixa preta: texto branco em qualquer tema
        }
        if (!(frameLayout.getLayoutParams() instanceof AbsListView.LayoutParams)
                || frameLayout.getLayoutParams().width != dp
                || frameLayout.getLayoutParams().height != min) {
            frameLayout.setLayoutParams(new AbsListView.LayoutParams(dp, min));
        }
        // guarda de índice/nulo: refs pode mudar entre contagem e bind
        ImageRef imageRef = i >= 0 && i < this.refs.size() ? this.refs.get(i) : null;
        if (imageRef == null || imageRef.item == null) {
            imageHolder.image.setTag(null);
            imageHolder.image.setImageBitmap(null);
            imageHolder.check.setVisibility(8);
            imageHolder.noteBadge.setVisibility(8);
            imageHolder.titleLabel.setVisibility(8);
            imageHolder.dragBadge.setVisibility(8);
            return frameLayout;
        }
        host.loadThumbInto(imageHolder.image, imageRef.item);
        for (int k = 1; k <= 12; k++) {
            int j = i + k;
            if (j < this.refs.size() && this.refs.get(j) != null) {
                host.thumbLoader.prefetchImage(this.refs.get(j).item);
            }
        }
        imageHolder.noteBadge.setVisibility(imageRef.item.hasNote() ? 0 : 8);
        if (imageRef.item.hasTitle()) {
            String title = imageRef.item.title.trim();
            if (!title.contentEquals(imageHolder.titleLabel.getText())) {
                imageHolder.titleLabel.setText(title);
            }
            imageHolder.titleLabel.setVisibility(0);
        } else {
            imageHolder.titleLabel.setVisibility(8);
        }
        boolean z = this.selectable && host.selectionMode && host.selectedIds.contains(imageRef.item.id);
        imageHolder.check.setVisibility(z ? 0 : 8);
        boolean z2 = this.selectable && host.reorderImagesMode && i == host.dragFromPosition;
        TextView textView = imageHolder.dragBadge;
        if (this.selectable && host.reorderImagesMode) {
            i2 = 0;
        }
        textView.setVisibility(i2);
        imageHolder.image.setAlpha(z2 ? 0.35f : (host.selectionMode && this.selectable && !z) ? 0.55f : 1.0f);
        return frameLayout;
    }
}
