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
        String sig = host.retainedSignature("pastas|" + host.query + "|"
                + host.sortMode + "|" + host.reorderFoldersMode + "|"
                + host.openMenus.contains("pastas"));
        if (host.revealRetained("pastas", sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        if (host.reorderFoldersMode) {
            screenLayout.addView(host.reorderBanner("Reorganizando pastas\nSegure e arraste para mover"));
        } else {
            if (host.openMenus.contains("pastas")) screenLayout.addView(host.searchRow("Buscar nas suas pastas", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity(host);
                }
            }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda25
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m203lambda$showFoldersTab$14$comvictorvictorcriaMainActivity(host, (String) obj);
                }
            }));
            if (host.openMenus.contains("pastas")) screenLayout.addView(host.chipsRow(new String[]{"Recentes", "A–Z", "Mais imagens", "Minha ordem"}, host.sortMode, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda26
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m204lambda$showFoldersTab$15$comvictorvictorcriaMainActivity(host, (Integer) obj);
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
        gridView.setOnDragListener(host.reorderDragListener(gridView, host.folderAdapter, new IntBinaryOperator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda27
            @Override // java.util.function.IntBinaryOperator
            public final int applyAsInt(int i, int i2) {
                return m205lambda$showFoldersTab$16$comvictorvictorcriaMainActivity(host, i, i2);
            }
        }));
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda28
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                m206lambda$showFoldersTab$17$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda29
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return m207lambda$showFoldersTab$18$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        frameLayout.addView(gridView, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = host.emptyMessage(host.store.topics.isEmpty() ? "Nenhuma pasta ainda.\n\nToque no + para criar sua primeira pasta e encher de referências da galeria." : "Nenhuma pasta encontrada para essa busca.");
        host.folderEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.addFloatingToggle(frameLayout, "pastas");
        host.contentFrame.addView(screenLayout);
        host.refreshFilteredTopics();
        host.retainScreen("pastas", sig, screenLayout, gridView,
                folderAdapter, emptyMessage, null,
                () -> host.refreshFilteredTopics());
    }

    static void showImagesTab(MainActivity host) {
        String sig = host.retainedSignature("imagens|" + host.query + "|"
                + host.onlyWithNotes + "|" + host.openMenus.contains("imagens"));
        if (host.revealRetained("imagens", sig)) return;
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        if (host.openMenus.contains("imagens")) screenLayout.addView(host.searchRow("Buscar imagens ou notas", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                host.pickFolderThenImages();
            }
        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda10
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m208lambda$showImagesTab$29$comvictorvictorcriaMainActivity(host, (String) obj);
            }
        }));
        boolean z = host.onlyWithNotes;
        if (host.openMenus.contains("imagens")) screenLayout.addView(host.chipsRow(new String[]{"Todas", "Com notas"}, z ? 1 : 0, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda11
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m209lambda$showImagesTab$30$comvictorvictorcriaMainActivity(host, (Integer) obj);
            }
        }));
        FrameLayout frameLayout = new FrameLayout(host);
        GridView imageGrid = host.imageGrid();
        ImageGridAdapter imageGridAdapter = new ImageGridAdapter(host, host.filteredImages, false);
        host.imageAdapter = imageGridAdapter;
        imageGrid.setAdapter((ListAdapter) imageGridAdapter);
        host.registerGrid(imageGrid);
        imageGrid.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda12
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                m210lambda$showImagesTab$31$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        imageGrid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda13
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return m211lambda$showImagesTab$32$comvictorvictorcriaMainActivity(host, adapterView, view, i, j);
            }
        });
        frameLayout.addView(imageGrid, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = host.emptyMessage("Nenhuma imagem ainda.\n\nCrie uma pasta na aba Pastas e adicione imagens da sua galeria — sem limite de quantidade.");
        host.imageEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.addFloatingToggle(frameLayout, "imagens");
        host.contentFrame.addView(screenLayout);
        host.refreshFilteredImages();
        host.retainScreen("imagens", sig, screenLayout, imageGrid,
                imageGridAdapter, emptyMessage, null,
                () -> host.refreshFilteredImages());
    }

    static void m201lambda$showFoldersTab$12$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        host.currentTopic = host.store.addTopic(str);
        host.render();
    }

    static void m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity(MainActivity host) {
        host.promptName("Nova pasta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda3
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
