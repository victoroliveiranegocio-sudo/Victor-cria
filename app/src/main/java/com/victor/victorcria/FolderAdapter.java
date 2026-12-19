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

    private GradientImageView collageImage() {
        GradientImageView imageView = new GradientImageView(host);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        // sem fundo próprio: o recipiente já tem a superfície e recorta
        // a faixa inteira nos cantos arredondados; fundo aqui vazaria
        // no gradiente de transição entre imagens vizinhas
        return imageView;
    }

    /** Fundo + recorte arredondado da faixa, lendo o estilo ATUAL. */
    private void applyStripStyle(final LinearLayout strip) {
        strip.setBackground(host.monoGradientExact(Ui.SURFACE_ALT,
                Appearance.folderRadiusDp()));
        strip.setClipToOutline(true);
        strip.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view2, Outline outline) {
                outline.setRoundRect(0, 0, view2.getWidth(), view2.getHeight(),
                        host.dp(Appearance.folderRadiusDp()));
            }
        });
        strip.invalidateOutline();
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
        if ((view instanceof LinearLayout) && (view.getTag() instanceof ViewHolders.FolderHolder)
                && ((ViewHolders.FolderHolder) view.getTag()).folderStyle == Appearance.folder) {
            linearLayout = (LinearLayout) view;
            folderHolder = (ViewHolders.FolderHolder) view.getTag();
        } else {
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            folderHolder = new ViewHolders.FolderHolder();
            folderHolder.folderStyle = Appearance.folder;
            LinearLayout linearLayout2 = new LinearLayout(host);
            linearLayout2.setOrientation(0);
            folderHolder.strip = linearLayout2;
            applyStripStyle(linearLayout2);
            int folderColumns = host.folderColumns();
            int dp = ((host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) - host.dp((folderColumns - 1) * 12)) / folderColumns;
            linearLayout2.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
            folderHolder.big = collageImage();
            folderHolder.top = collageImage();
            folderHolder.bottom = collageImage();
            folderHolder.extra1 = collageImage();
            folderHolder.extra2 = collageImage();
            // miniaturas coladas, sem espaçamento: cada imagem se
            // sobrepõe à vizinha pela largura do gradiente e esmaece
            // sobre ela (crossfade), sem corte seco entre uma e outra
            int fade = host.dp(18);
            if (Appearance.folderPanorama()) {
                // panorâmica: faixa larga com as fotos internas lado a lado
                GradientImageView[] strip = {folderHolder.big, folderHolder.top,
                        folderHolder.bottom, folderHolder.extra1};
                for (int k = 0; k < strip.length; k++) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1.0f);
                    if (k > 0) lp.leftMargin = -fade;
                    strip[k].setLayoutParams(lp);
                    linearLayout2.addView(strip[k]);
                }
            } else {
                folderHolder.big.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 2.0f));
                linearLayout2.addView(folderHolder.big);
                LinearLayout linearLayout3 = new LinearLayout(host);
                linearLayout3.setOrientation(1);
                folderHolder.top.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
                linearLayout3.addView(folderHolder.top);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
                layoutParams2.topMargin = -fade;
                folderHolder.bottom.setLayoutParams(layoutParams2);
                linearLayout3.addView(folderHolder.bottom);
                LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
                columnParams.leftMargin = -fade;
                linearLayout2.addView(linearLayout3, columnParams);
            }
            FrameLayout frameLayout = new FrameLayout(host);
            frameLayout.setLayoutParams(new LinearLayout.LayoutParams(-1,
                    (int) (dp * (Appearance.folderPanorama() ? 0.36f : 0.82f))));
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
        // estilo reaplicado a cada bind: vista reciclada ou troca de
        // tema nunca fica com raio/fundo antigos (algumas pastas
        // apareciam quadradas enquanto outras arredondavam)
        if (folderHolder.strip != null) applyStripStyle(folderHolder.strip);
        folderHolder.dragBadge.setBackground(host.roundedBg(Ui.SELECT, 20));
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
        if (folderHolder.extra1 != null) loadCover(folderHolder.extra1, topic, 3);
        // gradiente só onde há imagem dos dois lados da junção; slot
        // vazio continua mostrando a superfície da faixa, sem vazar fundo
        int fade = host.dp(18);
        folderHolder.big.setFadeLeftPx(0);
        folderHolder.big.setFadeTopPx(0);
        folderHolder.top.setFadeLeftPx(size > 1 ? fade : 0);
        folderHolder.top.setFadeTopPx(0);
        folderHolder.bottom.setFadeLeftPx(size > 2 ? fade : 0);
        folderHolder.bottom.setFadeTopPx(
                !Appearance.folderPanorama() && size > 2 ? fade : 0);
        if (folderHolder.extra1 != null) {
            folderHolder.extra1.setFadeLeftPx(size > 3 ? fade : 0);
            folderHolder.extra1.setFadeTopPx(0);
        }
        // nome/contagem acompanham a fonte escolhida mesmo em vista reciclada
        folderHolder.name.setTypeface(Appearance.typeface(true));
        folderHolder.count.setTypeface(Appearance.typeface(false));
        folderHolder.dragBadge.setVisibility(host.reorderFoldersMode ? 0 : 8);
        if (host.reorderFoldersMode && i == host.dragFromPosition) {
            f = 0.35f;
        }
        linearLayout.setAlpha(f);
        linearLayout.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        return linearLayout;
    }
}
