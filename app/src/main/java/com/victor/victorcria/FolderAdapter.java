package com.victor.victorcria;

import android.graphics.Outline;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Grade de pastas com colagem de capas. Extraído da MainActivity na refatoração. */
final class FolderAdapter extends BaseAdapter {
    private final MainActivity host;
    FolderAdapter(MainActivity host) {
        this.host = host;
    }

    private ImageView collageImage() {
        ImageView imageView = new ImageView(host);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
        return imageView;
    }

    private void loadCover(ImageView imageView, Store.Topic topic, int i) {
        if (i < topic.images.size()) {
            host.loadThumbInto(imageView, topic.images.get(i));
        } else {
            imageView.setTag(null);
            imageView.setImageBitmap(null);
        }
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return host.filteredTopics.size();
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        return host.filteredTopics.get(i);
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        LinearLayout linearLayout;
        ViewHolders.FolderHolder folderHolder;
        float f = 1.0f;
        if ((view instanceof LinearLayout) && (view.getTag() instanceof ViewHolders.FolderHolder)) {
            linearLayout = (LinearLayout) view;
            folderHolder = (ViewHolders.FolderHolder) view.getTag();
        } else {
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            folderHolder = new ViewHolders.FolderHolder();
            LinearLayout linearLayout2 = new LinearLayout(host);
            linearLayout2.setOrientation(0);
            linearLayout2.setBackground(host.monoGradient(Ui.SURFACE_ALT, 18));
            linearLayout2.setClipToOutline(true);
            linearLayout2.setOutlineProvider(new ViewOutlineProvider() { // from class: com.victor.victorcria.MainActivity.FolderAdapter.1
                @Override // android.view.ViewOutlineProvider
                public void getOutline(View view2, Outline outline) {
                    outline.setRoundRect(0, 0, view2.getWidth(), view2.getHeight(), host.dp(18));
                }
            });
            int folderColumns = host.folderColumns();
            int dp = ((host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) - host.dp((folderColumns - 1) * 12)) / folderColumns;
            linearLayout2.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
            folderHolder.big = collageImage();
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -1, 2.0f);
            layoutParams.rightMargin = host.dp(2);
            folderHolder.big.setLayoutParams(layoutParams);
            linearLayout2.addView(folderHolder.big);
            LinearLayout linearLayout3 = new LinearLayout(host);
            linearLayout3.setOrientation(1);
            folderHolder.top = collageImage();
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
            layoutParams2.bottomMargin = host.dp(2);
            folderHolder.top.setLayoutParams(layoutParams2);
            linearLayout3.addView(folderHolder.top);
            folderHolder.bottom = collageImage();
            folderHolder.bottom.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
            linearLayout3.addView(folderHolder.bottom);
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -1, 1.0f));
            FrameLayout frameLayout = new FrameLayout(host);
            frameLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, (int) (dp * 0.82f)));
            frameLayout.addView(linearLayout2);
            folderHolder.dragBadge = host.text("⠿", 18.0f, Ui.ACCENT_TEXT, true);
            folderHolder.dragBadge.setGravity(17);
            folderHolder.dragBadge.setBackground(host.roundedBg(Ui.SELECT, 20));
            FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(host.dp(36), host.dp(36));
            layoutParams3.gravity = 8388661;
            layoutParams3.setMargins(0, host.dp(MainActivity.TAB_PROFILE), host.dp(MainActivity.TAB_PROFILE), 0);
            folderHolder.dragBadge.setLayoutParams(layoutParams3);
            frameLayout.addView(folderHolder.dragBadge);
            linearLayout.addView(frameLayout);
            folderHolder.name = host.text("", 15.0f, Ui.TEXT, true);
            folderHolder.name.setSingleLine(true);
            folderHolder.name.setEllipsize(TextUtils.TruncateAt.END);
            folderHolder.name.setPadding(0, host.dp(8), 0, 0);
            linearLayout.addView(folderHolder.name);
            folderHolder.count = host.text("", 13.0f, Ui.TEXT_DIM, false);
            linearLayout.addView(folderHolder.count);
            linearLayout.setTag(folderHolder);
        }
        Store.Topic topic = (Store.Topic) host.filteredTopics.get(i);
        folderHolder.name.setText(topic.name.toUpperCase(Locale.ROOT));
        int size = topic.images.size();
        TextView textView = folderHolder.count;
        StringBuilder sb = new StringBuilder();
        sb.append(size);
        sb.append(size == 1 ? " imagem" : " imagens");
        sb.append(" · ");
        sb.append(FormatUtil.relativeTime(topic.updatedAt));
        textView.setText(sb.toString());
        loadCover(folderHolder.big, topic, 0);
        loadCover(folderHolder.top, topic, 1);
        loadCover(folderHolder.bottom, topic, 2);
        folderHolder.dragBadge.setVisibility(host.reorderFoldersMode ? 0 : 8);
        if (host.reorderFoldersMode && i == host.dragFromPosition) {
            f = 0.35f;
        }
        linearLayout.setAlpha(f);
        linearLayout.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        return linearLayout;
    }
}
