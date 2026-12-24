package com.victor.victorcria;

import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Grade de pastas com colagem de capas. Extraído da MainActivity na refatoração.
 *
 *  Layout da capa em coordenadas proporcionais absolutas (FrameLayout),
 *  reaplicado a cada bind: a versão anterior usava pesos de LinearLayout
 *  com margens negativas para o gradiente, e a distribuição de pesos
 *  deformava a colagem (imagens de tamanhos irregulares, buracos e
 *  cantos inconsistentes entre pastas, em todos os estilos). */
final class FolderAdapter extends BaseAdapter {
    private final MainActivity host;

    /** Assinatura de estilo por faixa/célula: gradiente da capa,
     *  selo e fontes só reaplicam quando o tema muda. */
    private final java.util.WeakHashMap<View, String> styleSigs =
            new java.util.WeakHashMap<>();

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

    /** Fundo da faixa lendo o estilo ATUAL. O recorte arredondado
     *  é feito no desenho (CoverStripLayout.draw), não por
     *  clipToOutline: o outline era calculado fora do bind/layout
     *  e em holders reciclados algumas pastas ficavam quadradas
     *  enquanto as vizinhas arredondavam, em qualquer tema. */
    private void applyStripStyle(final FrameLayout strip, final int frameH) {
        String sig = Ui.SURFACE_ALT + ":" + Appearance.folderRadiusDp()
                + ":" + Appearance.folder;
        if (sig.equals(styleSigs.get(strip))) return;
        styleSigs.put(strip, sig);
        strip.setBackground(host.monoGradientExact(Ui.SURFACE_ALT,
                Appearance.folderRadiusDp()));
        strip.invalidate();
    }

    /** Faixa da capa: recorta fundo + colagem nos cantos do estilo
     *  de pasta ATUAL a cada desenho, em toda pasta, rolando ou
     *  trocando de tema — sem depender de outline/reciclagem. */
    static final class CoverStripLayout extends FrameLayout {
        private final android.graphics.Path clipPath = new android.graphics.Path();
        private int pathW, pathH;
        private float pathR = -1f;

        CoverStripLayout(android.content.Context ctx) {
            super(ctx);
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) {
                super.draw(canvas);
                return;
            }
            float density = getResources().getDisplayMetrics().density;
            float r = Math.min(Appearance.folderRadiusDp() * density,
                    Math.min(w, h) / 2f);
            if (r <= 0f) {
                super.draw(canvas);
                return;
            }
            if (pathW != w || pathH != h || pathR != r) {
                clipPath.reset();
                clipPath.addRoundRect(new android.graphics.RectF(0, 0, w, h),
                        r, r, android.graphics.Path.Direction.CW);
                pathW = w; pathH = h; pathR = r;
            }
            int save = canvas.save();
            canvas.clipPath(clipPath);
            super.draw(canvas);
            canvas.restoreToCount(save);
        }
    }

    private void place(GradientImageView v, int x, int y, int w, int h) {
        int width = Math.max(1, w);
        int height = Math.max(1, h);
        android.view.ViewGroup.LayoutParams current = v.getLayoutParams();
        if (current instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) current;
            if (lp.width == width && lp.height == height
                    && lp.leftMargin == x && lp.topMargin == y) {
                return; // mesma posição: sem relayout na rolagem
            }
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                width, height);
        lp.leftMargin = x;
        lp.topMargin = y;
        v.setLayoutParams(lp);
    }

    /** Posições proporcionais da capa, iguais para toda pasta do mesmo
     *  estilo; a sobreposição é só a largura do gradiente. */
    private void layoutCover(ViewHolders.FolderHolder holder, int cellW, int frameH) {
        int fade = host.dp(CoverFadePolicy.FADE_DP);
        if (Appearance.folderPanorama()) {
            GradientImageView[] strip = {holder.big, holder.top,
                    holder.bottom, holder.extra1};
            int quarter = cellW / 4;
            for (int k = 0; k < strip.length; k++) {
                int x = k * quarter - (k > 0 ? fade : 0);
                int w = (k == strip.length - 1 ? cellW - k * quarter : quarter)
                        + (k > 0 ? fade : 0);
                place(strip[k], x, 0, w, frameH);
                strip[k].setVisibility(View.VISIBLE);
            }
            if (holder.extra2 != null) holder.extra2.setVisibility(View.GONE);
        } else {
            int bigW = cellW * 2 / 3;
            int sideX = bigW - fade;
            int sideW = cellW - bigW + fade;
            int halfH = frameH / 2;
            place(holder.big, 0, 0, bigW, frameH);
            place(holder.top, sideX, 0, sideW, halfH);
            place(holder.bottom, sideX, halfH - fade, sideW, frameH - halfH + fade);
            if (holder.extra1 != null) holder.extra1.setVisibility(View.GONE);
            if (holder.extra2 != null) holder.extra2.setVisibility(View.GONE);
        }
    }

    private void loadCover(ImageView imageView, Store.Topic topic, int i) {
        if (imageView == null) return;
        if (topic != null && topic.images != null && i < topic.images.size()
                && topic.images.get(i) != null) {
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
        return i >= 0 && i < host.filteredTopics.size()
                ? host.filteredTopics.get(i) : null;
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
            // holder de qualquer estilo serve: layout, fundo e
            // recorte são reaplicados abaixo com o estilo ATUAL
            linearLayout = (LinearLayout) view;
            folderHolder = (ViewHolders.FolderHolder) view.getTag();
            folderHolder.folderStyle = Appearance.folder;
        } else {
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            folderHolder = new ViewHolders.FolderHolder();
            folderHolder.folderStyle = Appearance.folder;
            FrameLayout strip = new CoverStripLayout(host);
            folderHolder.strip = strip;
            folderHolder.big = collageImage();
            folderHolder.top = collageImage();
            folderHolder.bottom = collageImage();
            folderHolder.extra1 = collageImage();
            folderHolder.extra2 = collageImage();
            strip.addView(folderHolder.big);
            strip.addView(folderHolder.top);
            strip.addView(folderHolder.bottom);
            strip.addView(folderHolder.extra1);
            strip.addView(folderHolder.extra2);
            FrameLayout frameLayout = new FrameLayout(host);
            folderHolder.coverFrame = frameLayout;
            strip.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
            frameLayout.addView(strip);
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
        int folderColumns = host.folderColumns();
        int cellW = ((host.getResources().getDisplayMetrics().widthPixels - host.dp(32))
                - host.dp((folderColumns - 1) * 12)) / folderColumns;
        int frameH = (int) (cellW * (Appearance.folderPanorama() ? 0.36f : 0.82f));
        if (folderHolder.coverFrame != null
                && (folderHolder.coverFrame.getLayoutParams() == null
                        || folderHolder.coverFrame.getLayoutParams().height
                                != frameH)) {
            folderHolder.coverFrame.setLayoutParams(
                    new LinearLayout.LayoutParams(-1, frameH));
        }
        // estilo + layout reaplicados a cada bind: vista reciclada ou
        // troca de tema nunca fica com raio/posições antigos (algumas
        // pastas apareciam sem o estilo enquanto outras pegavam)
        if (folderHolder.strip != null) applyStripStyle(folderHolder.strip, frameH);
        layoutCover(folderHolder, cellW, frameH);
        String cellSig = Ui.SELECT + ":" + Ui.BG + ":" + Ui.ACCENT
                + ":" + Appearance.backdrop + ":" + Appearance.font;
        boolean styleChanged = !cellSig.equals(styleSigs.get(linearLayout));
        if (styleChanged) {
            styleSigs.put(linearLayout, cellSig);
            folderHolder.dragBadge.setBackground(host.roundedBg(Ui.SELECT, 20));
        }
        // guarda de índice/nulo: a lista pode ter mudado entre a
        // contagem do adapter e este bind (refresh ao voltar)
        Store.Topic topic = i >= 0 && i < host.filteredTopics.size()
                ? host.filteredTopics.get(i) : null;
        if (topic == null) {
            folderHolder.name.setText("");
            folderHolder.count.setText("");
            loadCover(folderHolder.big, null, 0);
            loadCover(folderHolder.top, null, 1);
            loadCover(folderHolder.bottom, null, 2);
            if (folderHolder.extra1 != null) loadCover(folderHolder.extra1, null, 3);
            if (!(linearLayout.getLayoutParams() instanceof AbsListView.LayoutParams)) {
                linearLayout.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            }
            return linearLayout;
        }
        String folderName = topic.name == null ? ""
                : topic.name.toUpperCase(Locale.ROOT);
        if (!folderName.contentEquals(folderHolder.name.getText())) {
            folderHolder.name.setText(folderName);
        }
        int size = topic.images == null ? 0 : topic.images.size();
        TextView textView = folderHolder.count;
        StringBuilder sb = new StringBuilder();
        sb.append(size);
        sb.append(size == 1 ? " imagem" : " imagens");
        sb.append(" · ");
        sb.append(FormatUtil.relativeTime(topic.updatedAt));
        String countText = sb.toString();
        if (!countText.contentEquals(textView.getText())) {
            textView.setText(countText);
        }
        loadCover(folderHolder.big, topic, 0);
        loadCover(folderHolder.top, topic, 1);
        loadCover(folderHolder.bottom, topic, 2);
        if (folderHolder.extra1 != null) loadCover(folderHolder.extra1, topic, 3);
        // gradiente só onde há imagem dos dois lados da junção; slot
        // vazio continua mostrando a superfície da faixa, sem vazar fundo
        int fade = host.dp(CoverFadePolicy.FADE_DP);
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
        // nome/contagem acompanham fonte e contraste mesmo em vista
        // reciclada (só reaplica quando o tema muda)
        if (styleChanged) {
            folderHolder.name.setTypeface(Appearance.typeface(true));
            folderHolder.count.setTypeface(Appearance.typeface(false));
            int effectiveBg = Appearance.backdrop != Appearance.BACKDROP_CURRENT
                    ? ColorUtil.blend(Ui.BG, Ui.ACCENT, 0.30f) : Ui.BG;
            folderHolder.name.setTextColor(ColorUtil.contrastText(effectiveBg));
            folderHolder.count.setTextColor(ColorUtil.dimText(effectiveBg));
        }
        folderHolder.dragBadge.setVisibility(host.reorderFoldersMode ? 0 : 8);
        if (host.reorderFoldersMode && i == host.dragFromPosition) {
            f = 0.35f;
        }
        if (linearLayout.getAlpha() != f) linearLayout.setAlpha(f);
        if (!(linearLayout.getLayoutParams() instanceof AbsListView.LayoutParams)) {
            linearLayout.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        }
        return linearLayout;
    }
}
