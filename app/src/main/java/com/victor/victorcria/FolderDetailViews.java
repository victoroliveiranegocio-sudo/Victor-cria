package com.victor.victorcria;

import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntBinaryOperator;

/** Tela da pasta aberta: grade de imagens, ordenação, seleção
 *  múltipla para a prancheta e reorganização. Extraído da
 *  MainActivity sem mudar comportamento. */
final class FolderDetailViews {
    private FolderDetailViews() { }

    static void showFolderDetail(MainActivity host) {
        final Store.Topic topic = host.currentTopic;
        String sig = host.retainedSignatureCore("pasta-feed1|" + host.imageSortMode
                + "|" + host.selectionMode + "|" + host.reorderImagesMode
                + "|" + topic.images.isEmpty());
        if (host.revealRetained("pasta:" + topic.id, sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(16), host.dp(14), host.dp(16), host.dp(8));
        // sem botao de voltar: retorno pelo gesto/botao nativo
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        TextView text = host.text(topic.name.toUpperCase(Locale.ROOT), 22.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text);
        int size = topic.images.size();
        StringBuilder sb = new StringBuilder();
        sb.append(size);
        sb.append(size == 1 ? " imagem" : " imagens");
        if (host.reorderImagesMode) sb.append(" · reorganizando");
        final TextView subtitle = host.text(sb.toString(), 13.0f, Ui.TEXT_DIM, false);
        linearLayout2.addView(subtitle);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        boolean feedMode = !host.selectionMode && !host.reorderImagesMode;
        if (!feedMode) {
            // seleção/reorganização: ☰ continua no topo; no feed
            // os submenus moram no ⋮ do canto inferior direito
            Button bigButton2 = host.bigButton("☰", false);
            bigButton2.setTextSize(20.0f);
            bigButton2.setLayoutParams(new LinearLayout.LayoutParams(host.dp(52), host.dp(52)));
            bigButton2.setOnClickListener(v -> host.showTabSubmenu());
            linearLayout.addView(bigButton2);
        }
        screenLayout.addView(linearLayout);
        // fileira das pastas: miniatura da primeira imagem +
        // nome embaixo, a atual maior e em negrito; tocar em
        // outra troca de pasta um nível (voltar retorna)
        final LinearLayout folderRow = new LinearLayout(host);
        folderRow.setOrientation(0);
        folderRow.setGravity(Gravity.CENTER_VERTICAL);
        folderRow.setPadding(host.dp(16), host.dp(6), host.dp(16), host.dp(10));
        if (feedMode) {
            ElasticHorizontalScrollView rowScroll =
                    new ElasticHorizontalScrollView(host);
            rowScroll.setHorizontalScrollBarEnabled(false);
            // bordas da fileira somem em transparencia real,
            // sem corte duro da miniatura na lateral
            rowScroll.setSideFadePx(host.dp(28));
            rowScroll.addView(folderRow);
            screenLayout.addView(rowScroll);
            fillFolderRow(host, topic, folderRow);
        }
        if (host.reorderImagesMode) {
            screenLayout.addView(host.reorderBanner("Reorganizando imagens\nSegure e arraste para mover"));
        }
        final ArrayList arrayList = host.folderImageRefs(topic);
        final GridView[] detailGrid = new GridView[1];
        final BaseAdapter[] detailAdapter = new BaseAdapter[1];
        if (arrayList.isEmpty()) {
            FrameLayout emptyBox = new FrameLayout(host);
            emptyBox.addView(host.emptyMessage("Esta pasta ainda não tem imagens.\n\nToque no ⋮ e em \"Adicionar imagens\" para abrir a galeria padrão do seu celular e escolher quantas quiser. Elas são copiadas para o app e ficam disponíveis offline (inclusive na Prancheta)."), new FrameLayout.LayoutParams(-1, -1));
            if (feedMode) emptyBox.addView(dotsButton(host));
            screenLayout.addView(emptyBox, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        } else {
            GridView imageGrid = feedMode
                    ? feedGrid(host) : host.imageGrid();
            detailGrid[0] = imageGrid;
            if (host.selectionMode) {
                imageGrid.setNumColumns(MainActivity.TAB_LESSONS);
            }
            final BaseAdapter imageGridAdapter = feedMode
                    ? new ImageFeedAdapter(host, arrayList, true)
                    : new ImageGridAdapter(host, arrayList, true);
            detailAdapter[0] = imageGridAdapter;
            host.folderDetailAdapter = imageGridAdapter;
            imageGrid.setAdapter((ListAdapter) imageGridAdapter);
            host.registerGrid(imageGrid);
            host.trackGridTouch(imageGrid);
            imageGrid.setOnDragListener(host.reorderDragListener(imageGrid, imageGridAdapter, new IntBinaryOperator() {
                @Override // java.util.function.IntBinaryOperator
                public final int applyAsInt(int i, int i2) {
                    return m191lambda$showFolderDetail$37$comvictorvictorcriaMainActivity(host, topic, arrayList, i, i2);
                }
            }));
            imageGrid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override // android.widget.AdapterView.OnItemClickListener
                public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                    m192lambda$showFolderDetail$38$comvictorvictorcriaMainActivity(host, arrayList, imageGridAdapter, adapterView, view, i, j);
                }
            });
            imageGrid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override // android.widget.AdapterView.OnItemLongClickListener
                public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                    return m193lambda$showFolderDetail$39$comvictorvictorcriaMainActivity(host, imageGridAdapter, arrayList, adapterView, view, i, j);
                }
            });
            if (feedMode) {
                FrameLayout feedBox = new FrameLayout(host);
                feedBox.addView(imageGrid,
                        new FrameLayout.LayoutParams(-1, -1));
                feedBox.addView(dotsButton(host));
                screenLayout.addView(feedBox,
                        new LinearLayout.LayoutParams(-1, 0, 1.0f));
            } else {
                screenLayout.addView(imageGrid, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            }
        }
        if (!host.reorderImagesMode) {
            if (host.selectionMode) {
                LinearLayout linearLayout3 = new LinearLayout(host);
                linearLayout3.setOrientation(1);
                linearLayout3.setPadding(host.dp(16), host.dp(MainActivity.TAB_LESSONS), host.dp(16), host.dp(16));
                LinearLayout linearLayout4 = new LinearLayout(host);
                linearLayout4.setOrientation(0);
                linearLayout4.setGravity(16);
                TextView text2 = host.text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
                host.selectionCounterView = text2;
                linearLayout4.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                Button chip = host.chip("Selecionar todas", false);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        m194lambda$showFolderDetail$40$comvictorvictorcriaMainActivity(host, topic, view);
                    }
                });
                linearLayout4.addView(chip);
                Button chip2 = host.chip("Nenhuma", false);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
                layoutParams2.leftMargin = host.dp(8);
                chip2.setLayoutParams(layoutParams2);
                chip2.setOnClickListener(new View.OnClickListener() {
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        m195lambda$showFolderDetail$41$comvictorvictorcriaMainActivity(host, view);
                    }
                });
                linearLayout4.addView(chip2);
                linearLayout3.addView(linearLayout4);
                TextView text3 = host.text("Toque curto seleciona · arraste para rolar", 12.0f, Ui.TEXT_DIM, false);
                text3.setGravity(17);
                text3.setPadding(0, host.dp(2), 0, 0);
                linearLayout3.addView(text3);
                LinearLayout linearLayout5 = new LinearLayout(host);
                linearLayout5.setOrientation(0);
                linearLayout5.setPadding(0, host.dp(8), 0, 0);
                Button bigButton3 = host.bigButton("Cancelar", false);
                bigButton3.setOnClickListener(new View.OnClickListener() {
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        m196lambda$showFolderDetail$42$comvictorvictorcriaMainActivity(host, view);
                    }
                });
                linearLayout5.addView(bigButton3, new LinearLayout.LayoutParams(0, host.dp(54), 1.0f));
                host.sendToBoardButton = host.bigButton("", true);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, host.dp(54), 1.4f);
                layoutParams3.leftMargin = host.dp(8);
                host.sendToBoardButton.setLayoutParams(layoutParams3);
                updateSendButton(host);
                host.sendToBoardButton.setOnClickListener(new View.OnClickListener() {
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        m197lambda$showFolderDetail$43$comvictorvictorcriaMainActivity(host, topic, view);
                    }
                });
                linearLayout5.addView(host.sendToBoardButton);
                linearLayout3.addView(linearLayout5);
                screenLayout.addView(linearLayout3);
            }
        }
        host.contentFrame.addView(screenLayout);
        host.retainScreen("pasta:" + topic.id, sig, screenLayout,
                detailGrid[0], detailAdapter[0], null, null, () -> {
                    // dados no lugar: lista e contagem atualizam sem
                    // reconstruir a tela nem perder a rolagem
                    arrayList.clear();
                    arrayList.addAll(host.folderImageRefs(topic));
                    if (detailAdapter[0] != null) {
                        detailAdapter[0].notifyDataSetChanged();
                    }
                    int n = topic.images.size();
                    subtitle.setText(n + (n == 1 ? " imagem" : " imagens")
                            + (host.reorderImagesMode
                                    ? " \u00b7 reorganizando" : ""));
                    text.setText(topic.name.toUpperCase(Locale.ROOT));
                    if (!host.selectionMode && !host.reorderImagesMode) {
                        fillFolderRow(host, topic, folderRow);
                    }
                    updateSendButton(host);
                });
    }

    /** Grade de uma coluna só: o feed grande rola na vertical
     *  reaproveitando rolagem/posição/tela viva da grade. */
    static GridView feedGrid(MainActivity host) {
        GridView grid = new ElasticGridView(host);
        grid.setNumColumns(1);
        grid.setHorizontalSpacing(0);
        grid.setVerticalSpacing(0);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setPadding(0, host.dp(4), 0, host.dp(84));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(true);
        grid.setScrollbarFadingEnabled(false);
        grid.setSmoothScrollbarEnabled(true);
        grid.setFastScrollEnabled(true);
        grid.setOverScrollMode(0);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        return grid;
    }

    /** Único ⋮ flutuante no canto inferior direito: sem
     *  imagem aberta abre as opções da pasta/aba; com a
     *  imagem aberta, o mesmo botão (no visualizador) abre
     *  as opções da imagem. Sem caixa. */
    static Button dotsButton(MainActivity host) {
        Button dots = host.bigButton("⋮", false);
        dots.setTextSize(26.0f);
        dots.setContentDescription("Opções da aba");
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                host.dp(60), host.dp(60),
                Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, host.dp(14), host.dp(14));
        dots.setLayoutParams(lp);
        dots.setOnClickListener(v -> host.showTabSubmenu());
        return dots;
    }

    /** Fileira de pastas do feed: primeira imagem de cada
     *  pasta em círculo, nome embaixo; a atual maior, em
     *  negrito e na cor de destaque, sem moldura nem caixa. */
    static void fillFolderRow(MainActivity host, Store.Topic current,
            LinearLayout row) {
        row.removeAllViews();
        for (Store.Topic t : host.store.topics) {
            if (t == null) continue;
            boolean isCurrent = current != null
                    && FeedPolicy.switchesFolder(t.id, current.id)
                            == false;
            int sizeDp = FeedPolicy.folderThumbDp(isCurrent);
            LinearLayout cell = new LinearLayout(host);
            cell.setOrientation(1);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(host.dp(7), 0, host.dp(7), 0);
            FrameLayout thumbBox = new FrameLayout(host);
            if (t.images != null && !t.images.isEmpty()) {
                GradientImageView thumb = new GradientImageView(host);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                thumb.setBackground(host.roundedBg(Ui.SURFACE_ALT, 999));
                thumb.setCornerRadiusPx(host.dp(sizeDp) / 2.0f);
                host.loadThumbInto(thumb, t.images.get(0));
                thumbBox.addView(thumb,
                        new FrameLayout.LayoutParams(-1, -1));
            } else {
                TextView letter = host.text(
                        t.name == null || t.name.isEmpty() ? "?"
                                : t.name.substring(0, 1)
                                        .toUpperCase(Locale.ROOT),
                        20.0f, Ui.TEXT, true);
                letter.setGravity(Gravity.CENTER);
                letter.setBackground(host.roundedBg(Ui.SURFACE_ALT, 999));
                thumbBox.addView(letter,
                        new FrameLayout.LayoutParams(-1, -1));
            }
            cell.addView(thumbBox, new LinearLayout.LayoutParams(
                    host.dp(sizeDp), host.dp(sizeDp)));
            TextView name = host.text(t.name == null ? "" : t.name,
                    12.0f, isCurrent ? Ui.ACCENT : Ui.TEXT, isCurrent);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setGravity(Gravity.CENTER);
            name.setMaxWidth(host.dp(sizeDp + 14));
            name.setPadding(0, host.dp(5), 0, 0);
            cell.addView(name);
            cell.setContentDescription("Pasta " + t.name);
            final Store.Topic tapped = t;
            cell.setOnClickListener(v -> {
                if (!FeedPolicy.switchesFolder(
                        host.currentTopic == null ? null
                                : host.currentTopic.id, tapped.id)) {
                    return;
                }
                host.captureCurrentGridScroll();
                host.currentTopic = tapped;
                host.exitSelection();
                host.render();
            });
            row.addView(cell);
        }
    }

    static void updateSendButton(MainActivity host) {
        TextView textView = host.selectionCounterView;
        if (textView != null) {
            StringBuilder sb = new StringBuilder();
            host.selectedIds.retainAll(host.currentTopicImageIds());
            sb.append(host.selectedIds.size());
            sb.append(host.selectedIds.size() == 1 ? " selecionada" : " selecionadas");
            textView.setText(sb.toString());
        }
        Button button = host.sendToBoardButton;
        if (button != null) {
            button.setText("Enviar para prancheta (" + host.selectedIds.size() + ")");
            host.sendToBoardButton.setEnabled(true ^ host.selectedIds.isEmpty());
            host.sendToBoardButton.setAlpha(host.selectedIds.isEmpty() ? 0.5f : 1.0f);
        }
    }

    static void m189lambda$showFolderDetail$35$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        if (host.reorderImagesMode) {
            host.finishReorder();
            return;
        }
        host.hierarchicalBack(() -> {
            host.currentTopic = null;
            host.exitSelection();
            host.tab = 1;
            host.render();
        });
    }

    static void m190lambda$showFolderDetail$36$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, View view) {
        host.folderOptions(topic);
    }

    static int m191lambda$showFolderDetail$37$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, List list, int i, int i2) {
        int moveImage = host.store.moveImage(topic, i, i2);
        if (moveImage >= 0) {
            OrderUtil.move(list, i, i2);
        }
        return moveImage;
    }

    static void m192lambda$showFolderDetail$38$comvictorvictorcriaMainActivity(MainActivity host, List list, BaseAdapter imageGridAdapter, AdapterView adapterView, View view, int i, long j) {
        if (host.reorderImagesMode) {
            return;
        }
        if (i < 0 || i >= list.size()) return;
        ImageRef imageRef = (ImageRef) list.get(i);
        if (!host.selectionMode) {
            host.captureCurrentGridScroll(); // voltar retorna nesta posição
            host.captureGridAnchor(imageRef.item.id);
            host.openViewer(imageRef.topic, imageRef.item, view);
            return;
        }
        if (!host.selectedIds.remove(imageRef.item.id)) {
            host.selectedIds.add(imageRef.item.id);
        }
        imageGridAdapter.notifyDataSetChanged();
        updateSendButton(host);
    }

    static boolean m193lambda$showFolderDetail$39$comvictorvictorcriaMainActivity(MainActivity host, BaseAdapter imageGridAdapter, List list, AdapterView adapterView, View view, int i, long j) {
        if (host.reorderImagesMode) {
            host.startReorderDrag(view, i, imageGridAdapter);
        } else if (!host.selectionMode) {
            if (i < 0 || i >= list.size()) return true;
            ImageRef imageRef = (ImageRef) list.get(i);
            host.imageOptions(imageRef.topic, imageRef.item, true);
        }
        return true;
    }

    static void m194lambda$showFolderDetail$40$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, View view) {
        Iterator<Store.ImageItem> it = topic.images.iterator();
        while (it.hasNext()) {
            host.selectedIds.add(it.next().id);
        }
        BaseAdapter baseAdapter = host.folderDetailAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateSendButton(host);
    }

    static void m195lambda$showFolderDetail$41$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.selectedIds.clear();
        BaseAdapter baseAdapter = host.folderDetailAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateSendButton(host);
    }

    static void m196lambda$showFolderDetail$42$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.exitSelection();
        host.render();
    }

    static void m197lambda$showFolderDetail$43$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, View view) {
        host.chooseBoardForSelection(topic);
    }

    static void m198lambda$showFolderDetail$44$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, View view) {
        host.pickImagesFor(topic);
    }

    static void m199lambda$showFolderDetail$45$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, View view) {
        host.pickImagesFromFiles(topic);
    }

    static void m200lambda$showFolderDetail$46$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.selectionMode = true;
        host.selectedIds.clear();
        host.render();
    }
}
