package com.victor.victorcria;

import android.view.View;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.TextView;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;

/** Abas Pastas e Imagens: grade, busca, ordenação/filtro e
 *  reorganização por arrastar. Extraído da MainActivity sem
 *  mudar comportamento; estado continua na Activity (host). */
final class FolderImageTabs {
    private FolderImageTabs() { }

    static void showFoldersTab(MainActivity host) {
        String sig = host.retainedSignatureCore("pastas|"
                + host.sortMode + "|" + host.reorderFoldersMode + "|"
                + Appearance.folderViewMode + "|"
                + host.openMenus.contains("pastas"));
        if (Appearance.folderViewMode
                == Appearance.FOLDER_VIEW_DETALHADA
                && !host.reorderFoldersMode) {
            showFoldersDetalhada(host, sig);
            return;
        }
        if (host.revealRetained("pastas", sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        if (host.reorderFoldersMode) {
            screenLayout.addView(host.reorderBanner("Reorganizando pastas\nSegure e arraste para mover"));
        } else {
            if (host.openMenus.contains("pastas")) screenLayout.addView(host.searchRow("Buscar nas suas pastas", new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity(host);
                }
            }, new Consumer() {
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m203lambda$showFoldersTab$14$comvictorvictorcriaMainActivity(host, (String) obj);
                }
            }));
        }
        FrameLayout frameLayout = new FrameLayout(host);
        GridView gridView = new ElasticGridView(host);
        gridView.setNumColumns(host.folderColumns());
        gridView.setHorizontalSpacing(host.dp(12));
        gridView.setVerticalSpacing(host.dp(18));
        gridView.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        gridView.setClipToPadding(false);
        FolderAdapter folderAdapter = new FolderAdapter(host);
        host.folderAdapter = folderAdapter;
        gridView.setAdapter((ListAdapter) folderAdapter);
        host.registerGrid(gridView);
        host.trackGridTouch(gridView);
        gridView.setOnDragListener(host.reorderDragListener(gridView, host.folderAdapter, new IntBinaryOperator() {
            @Override // java.util.function.IntBinaryOperator
            public final int applyAsInt(int i, int i2) {
                return m205lambda$showFoldersTab$16$comvictorvictorcriaMainActivity(host, i, i2);
            }
        }));
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                m206lambda$showFoldersTab$17$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return m207lambda$showFoldersTab$18$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        frameLayout.addView(gridView, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = host.emptyMessage(host.store.topics.isEmpty() ? "Nenhuma pasta ainda.\n\nToque no ☰ e em \"Nova pasta\" para criar sua primeira pasta e encher de referências da galeria." : "Nenhuma pasta encontrada para essa busca.");
        host.folderEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        host.refreshFilteredTopics();
        host.retainScreen("pastas", sig, screenLayout, gridView,
                folderAdapter, emptyMessage, null,
                () -> host.refreshFilteredTopics(),
                host::hideKeyboard);
    }


    /** Visao detalhada (ref-12): pastas em fileira no topo,
     *  arrastando pros lados, posicao e pasta selecionada
     *  gravadas mesmo saindo da aba; conteudo da pasta em
     *  alvenaria organica de cantos arredondados. Segurar
     *  numa pasta abre ela inteira. */
    private static void showFoldersDetalhada(MainActivity host,
            String sig) {
        if (host.revealRetained("pastas", sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        android.content.SharedPreferences prefs =
                host.getSharedPreferences("victorcria_ui",
                        android.content.Context.MODE_PRIVATE);
        String selectedId = prefs.getString(
                "pastas_detalhada_id", "");
        Store.Topic selected = null;
        for (Store.Topic t : host.store.topics) {
            if (t.id != null && t.id.equals(selectedId)) {
                selected = t;
                break;
            }
        }
        if (selected == null && !host.store.topics.isEmpty()) {
            selected = host.store.topics.get(0);
        }
        final Store.Topic current = selected;
        ElasticHorizontalScrollView strip =
                new ElasticHorizontalScrollView(host);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout stripRow = new LinearLayout(host);
        stripRow.setOrientation(0);
        stripRow.setPadding(host.dp(16), host.dp(4),
                host.dp(16), host.dp(8));
        for (Store.Topic t : host.store.topics) {
            boolean sel = current != null
                    && t.id != null && t.id.equals(current.id);
            TextView chip = host.text(
                    t.name == null ? "" : t.name.toUpperCase(
                            java.util.Locale.ROOT),
                    15.0f, sel ? Ui.TEXT : Ui.TEXT_DIM, sel);
            chip.setSingleLine(true);
            chip.setPadding(host.dp(6), host.dp(8),
                    host.dp(18), host.dp(8));
            if (sel) {
                chip.setBackground(host.roundedBg(
                        Ui.SURFACE_ALT, 16));
            }
            chip.setClickable(true);
            chip.setOnClickListener(v -> {
                prefs.edit().putString("pastas_detalhada_id",
                        t.id == null ? "" : t.id).apply();
                host.render();
            });
            chip.setOnLongClickListener(v -> {
                host.currentTopic = t;
                host.exitSelection();
                host.render();
                return true;
            });
            stripRow.addView(chip);
        }
        strip.addView(stripRow);
        strip.setOnScrollChangeListener((v, x, y, ox, oy) ->
                prefs.edit().putInt("pastas_detalhada_scroll", x)
                        .apply());
        int savedX = prefs.getInt("pastas_detalhada_scroll", 0);
        if (savedX > 0) {
            strip.post(() -> strip.scrollTo(savedX, 0));
        }
        screenLayout.addView(strip,
                new LinearLayout.LayoutParams(-1, -2));
        FrameLayout frame = new FrameLayout(host);
        MasonryFeedView feed = new MasonryFeedView(host,
                new MasonryFeedView.Listener() {
            @Override public void onTap(ImageRef ref, View cell) {
                host.openViewer(ref.topic, ref.item, cell);
            }
            @Override public void onLongPress(ImageRef ref,
                    View cell) {
                host.imageOptions(ref.topic, ref.item, false);
            }
        });
        host.masonryFeed = feed;
        host.currentScrollView = feed;
        frame.addView(feed, new FrameLayout.LayoutParams(-1, -1));
        TextView empty = host.emptyMessage(current == null
                ? "Nenhuma pasta ainda.\n\nToque no + e em \"Nova pasta\"."
                : "Esta pasta ainda nao tem imagens.");
        frame.addView(empty, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frame,
                new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        if (current != null) {
            feed.setRefs(host.folderImageRefs(current));
            empty.setVisibility(current.images.isEmpty()
                    ? View.VISIBLE : View.GONE);
        }
        host.retainScreen("pastas", sig, screenLayout, null,
                null, empty, feed, () -> {
                    if (current != null) {
                        feed.setRefs(host.folderImageRefs(current));
                        empty.setVisibility(current.images.isEmpty()
                                ? View.VISIBLE : View.GONE);
                    }
                },
                host::hideKeyboard);
    }

    static void showImagesTab(MainActivity host) {
        // Pinterest: busca em destaque sempre no topo + feed de
        // alvenaria 2 colunas com rolagem infinita em lotes
        String sig = host.retainedSignatureCore("imagens-alvenaria2|"
                + host.onlyWithNotes);
        if (host.revealRetained("imagens", sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        screenLayout.addView(host.searchRow("Buscar imagens ou notas", new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                host.pickFolderThenImages();
            }
        }, new Consumer() {
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m208lambda$showImagesTab$29$comvictorvictorcriaMainActivity(host, (String) obj);
            }
        }));
        FrameLayout frameLayout = new FrameLayout(host);
        MasonryFeedView feed = new MasonryFeedView(host,
                new MasonryFeedView.Listener() {
            @Override public void onTap(ImageRef ref, View cell) {
                host.captureGridAnchor(ref.item.id);
                host.openViewer(ref.topic, ref.item, cell);
            }
            @Override public void onLongPress(ImageRef ref, View cell) {
                host.imageOptions(ref.topic, ref.item, false);
            }
        });
        host.masonryFeed = feed;
        host.currentScrollView = feed;
        host.applyPendingScroll(feed);
        frameLayout.addView(feed, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = host.emptyMessage("Nenhuma imagem ainda.\n\nCrie uma pasta na aba Pastas e adicione imagens da sua galeria — sem limite de quantidade.");
        host.imageEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        host.refreshFilteredImages();
        feed.setRefs(host.filteredImages);
        host.retainScreen("imagens", sig, screenLayout, null,
                null, emptyMessage, feed,
                () -> {
                    host.refreshFilteredImages();
                    if (host.masonryFeed != null) {
                        host.masonryFeed.setRefs(host.filteredImages);
                    }
                },
                host::hideKeyboard);
    }

    static void m201lambda$showFoldersTab$12$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        host.currentTopic = host.store.addTopic(str);
        host.render();
    }

    static void m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity(MainActivity host) {
        host.promptName("Nova pasta", "", new Consumer() {
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m201lambda$showFoldersTab$12$comvictorvictorcriaMainActivity(host, (String) obj);
            }
        });
    }

    static void m203lambda$showFoldersTab$14$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        host.refreshFilteredTopics();
    }

    static void m204lambda$showFoldersTab$15$comvictorvictorcriaMainActivity(MainActivity host, Integer num) {
        host.sortMode = num.intValue();
        host.store.folderSortMode = num.intValue();
        host.store.save();
        host.render();
    }

    static int m205lambda$showFoldersTab$16$comvictorvictorcriaMainActivity(MainActivity host, int i, int i2) {
        if (host.filteredTopics.size() != host.store.topics.size()) {
            return -1;
        }
        int moveTopic = host.store.moveTopic(i, i2);
        if (moveTopic >= 0) {
            OrderUtil.move(host.filteredTopics, i, i2);
        }
        return moveTopic;
    }

    static void m206lambda$showFoldersTab$17$comvictorvictorcriaMainActivity(MainActivity host, AdapterView adapterView, View view, int i, long j) {
        if (host.reorderFoldersMode) {
            return;
        }
        if (i < 0 || i >= host.filteredTopics.size()) return;
        host.captureCurrentGridScroll(); // voltar retorna nesta posição
        host.captureGridAnchor(host.filteredTopics.get(i).id);
        host.currentTopic = host.filteredTopics.get(i);
        host.exitSelection();
        host.render();
    }

    static boolean m207lambda$showFoldersTab$18$comvictorvictorcriaMainActivity(MainActivity host, AdapterView adapterView, View view, int i, long j) {
        if (host.reorderFoldersMode) {
            host.startReorderDrag(view, i, host.folderAdapter);
            return true;
        }
        if (i < 0 || i >= host.filteredTopics.size()) return true;
        host.folderOptions(host.filteredTopics.get(i));
        return true;
    }

    static void m208lambda$showImagesTab$29$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        host.refreshFilteredImages();
    }

    static void m209lambda$showImagesTab$30$comvictorvictorcriaMainActivity(MainActivity host, Integer num) {
        host.onlyWithNotes = num.intValue() == 1;
        host.render();
    }

    static void m210lambda$showImagesTab$31$comvictorvictorcriaMainActivity(MainActivity host, AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= host.filteredImages.size()) return;
        host.captureCurrentGridScroll(); // voltar retorna nesta posição
        host.captureGridAnchor(host.filteredImages.get(i).item.id);
        ImageRef imageRef = host.filteredImages.get(i);
        host.openViewer(imageRef.topic, imageRef.item, view);
    }

    static boolean m211lambda$showImagesTab$32$comvictorvictorcriaMainActivity(MainActivity host, AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= host.filteredImages.size()) return true;
        ImageRef imageRef = host.filteredImages.get(i);
        host.imageOptions(imageRef.topic, imageRef.item, false);
        return true;
    }
}
