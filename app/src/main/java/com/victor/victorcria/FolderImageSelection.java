package com.victor.victorcria;

import android.content.ClipData;
import android.view.DragEvent;
import android.view.View;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Locale;
import java.util.function.IntBinaryOperator;

/** Seleção, reorganização por arrastar e filtros das grades de
 *  pastas/imagens. Extraído da MainActivity sem mudar
 *  comportamento; estado continua na Activity (host). */
final class FolderImageSelection {
    private FolderImageSelection() { }

    private static int imageCount(Store.Topic topic) {
        return topic == null || topic.images == null ? 0 : topic.images.size();
    }

    private static String topicName(Store.Topic topic) {
        return topic == null || topic.name == null ? "" : topic.name;
    }

    static void enterFolderReorder(MainActivity host) {
        host.query = "";
        host.sortMode = 3;
        host.store.folderSortMode = 3;
        host.store.save();
        exitSelection(host);
        host.reorderImagesMode = false;
        host.reorderFoldersMode = true;
        host.currentTopic = null;
        host.tab = 1;
        host.render();
        host.toast("Segure e arraste as pastas para reorganizar.");
    }

    static void enterImageReorder(MainActivity host, Store.Topic topic) {
        host.imageSortMode = 0;
        exitSelection(host);
        host.reorderFoldersMode = false;
        host.reorderImagesMode = true;
        host.currentTopic = topic;
        host.tab = 1;
        host.render();
        host.toast("Segure e arraste as imagens para reorganizar.");
    }

    static void exitSelection(MainActivity host) {
        host.selectionMode = false;
        host.selectedIds.clear();
    }

    static void finishReorder(MainActivity host) {
        boolean z = host.reorderFoldersMode || host.reorderImagesMode;
        host.reorderFoldersMode = false;
        host.reorderImagesMode = false;
        host.dragFromPosition = -1;
        host.dragChanged = false;
        host.store.save();
        host.render();
        if (z) {
            host.toast("Ordem salva.");
        }
    }

    /** Hash incremental (FNV) dos mesmos campos: string gigante
     *  com todas as imagens a cada refresh era alocacao/GC na UI. */
    private static long fnv(long h, String v) {
        if (v == null) v = "";
        for (int i = 0; i < v.length(); i++) {
            h ^= v.charAt(i);
            h *= 0x100000001b3L;
        }
        h ^= 0xff;
        return h * 0x100000001b3L;
    }

    private static long fnv(long h, long v) {
        h ^= v;
        return h * 0x100000001b3L;
    }

    /** Assinatura com metadados: nota/titulo/pasta mudando tem
     *  que notificar a grade (selo de nota e titulo velhos). */
    static String imageListSignature(java.util.List<ImageRef> list) {
        long h = 0xcbf29ce484222325L;
        for (ImageRef r : list) {
            h = fnv(h, r.item.id);
            h = fnv(h, r.topic == null ? "" : r.topic.name);
            h = fnv(h, r.item.title);
            h = fnv(h, r.item.note == null ? 0 : r.item.note.hashCode());
        }
        return list.size() + ":" + h;
    }

    /** Capa = primeiras imagens + notas: trocar a capa ou
     *  anotar tem que redesenhar o cartao da pasta. */
    static String topicListSignature(java.util.List<Store.Topic> list) {
        long h = 0xcbf29ce484222325L;
        for (Store.Topic t : list) {
            h = fnv(h, t.id);
            h = fnv(h, t.name);
            h = fnv(h, t.images == null ? 0 : t.images.size());
            h = fnv(h, t.updatedAt);
            if (t.images != null) {
                int notes = 0;
                for (int i = 0; i < t.images.size(); i++) {
                    Store.ImageItem img = t.images.get(i);
                    if (i < 4) h = fnv(h, img.id);
                    if (img.hasNote()) notes++;
                }
                h = fnv(h, notes);
            }
        }
        return list.size() + ":" + h;
    }

    static void refreshFilteredImages(MainActivity host) {
        if (host.currentGridView != null && host.currentTopic == null
                && host.tab == MainActivity.TAB_IMAGES && !host.viewerController.open) {
            host.currentGridKey = host.gridScrollKey();
        }
        String beforeImages = imageListSignature(host.filteredImages);
        host.filteredImages.clear();
        String lowerCase = host.query.trim().toLowerCase(Locale.ROOT);
        ArrayList<ImageRef> arrayList = new ArrayList();
        for (Store.Topic topic : host.store.topics) {
            Iterator<Store.ImageItem> it = topic.images.iterator();
            while (it.hasNext()) {
                arrayList.add(new ImageRef(topic, it.next()));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda318
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Long.compare(((ImageRef) obj2).item.addedAt, ((ImageRef) obj).item.addedAt);
                return compare;
            }
        });
        for (ImageRef imageRef : arrayList) {
            if (!host.onlyWithNotes || imageRef.item.hasNote()) {
                if (lowerCase.isEmpty() || imageRef.topic.name.toLowerCase(Locale.ROOT).contains(lowerCase) || ((imageRef.item.title != null && imageRef.item.title.toLowerCase(Locale.ROOT).contains(lowerCase)) || (imageRef.item.note != null && imageRef.item.note.toLowerCase(Locale.ROOT).contains(lowerCase)))) {
                    host.filteredImages.add(imageRef);
                }
            }
        }
        BaseAdapter baseAdapter = host.imageAdapter;
        // só notifica se a lista mudou de fato: revelar a tela viva
        // não reordena nem rebind tudo sob o dedo
        if (!beforeImages.equals(imageListSignature(host.filteredImages))
                && baseAdapter != null && host.currentGridView != null
                && host.currentGridView.getAdapter() == baseAdapter
                && GridScrollRestore.shouldNotifyAdapter(
                        host.currentGridView.getHeight())) {
            baseAdapter.notifyDataSetChanged();
        }
        TextView textView = host.imageEmpty;
        if (textView != null) {
            textView.setVisibility(host.filteredImages.isEmpty() ? 0 : 8);
        }
    }

    static void refreshFilteredTopics(MainActivity host) {
        if (host.currentGridView != null && host.currentTopic == null
                && host.tab == MainActivity.TAB_FOLDERS) {
            host.currentGridKey = host.gridScrollKey();
        }
        String beforeTopics = topicListSignature(host.filteredTopics);
        host.filteredTopics.clear();
        String lowerCase = host.query == null ? ""
                : host.query.trim().toLowerCase(Locale.ROOT);
        for (Store.Topic topic : host.store.topics) {
            if (topic == null) continue;
            if (lowerCase.isEmpty() || (topic.name != null
                    && topic.name.toLowerCase(Locale.ROOT).contains(lowerCase))) {
                host.filteredTopics.add(topic);
            }
        }
        int i = host.sortMode;
        if (i == 0) {
            Collections.sort(host.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda159
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    compare = Long.compare(((Store.Topic) obj2).updatedAt, ((Store.Topic) obj).updatedAt);
                    return compare;
                }
            });
        } else if (i == 1) {
            Collections.sort(host.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda160
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compareToIgnoreCase;
                    compareToIgnoreCase = topicName((Store.Topic) obj).compareToIgnoreCase(topicName((Store.Topic) obj2));
                    return compareToIgnoreCase;
                }
            });
        } else if (i == 2) {
            Collections.sort(host.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda161
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    compare = Integer.compare(imageCount((Store.Topic) obj2), imageCount((Store.Topic) obj));
                    return compare;
                }
            });
        }
        BaseAdapter baseAdapter = host.folderAdapter;
        if (!beforeTopics.equals(topicListSignature(host.filteredTopics))
                && baseAdapter != null && host.currentGridView != null
                && host.currentGridView.getAdapter() == baseAdapter
                && GridScrollRestore.shouldNotifyAdapter(
                        host.currentGridView.getHeight())) {
            baseAdapter.notifyDataSetChanged();
        }
        TextView textView = host.folderEmpty;
        if (textView != null) {
            textView.setText(host.store.topics.isEmpty()
                    ? "Nenhuma pasta ainda.\n\nToque no + para criar sua primeira pasta e encher de referências da galeria."
                    : "Nenhuma pasta encontrada para essa busca.");
            textView.setVisibility(host.filteredTopics.isEmpty() ? 0 : 8);
        }
    }

    static LinearLayout reorderBanner(MainActivity host, String str) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(16), host.dp(10), host.dp(16), host.dp(8));
        linearLayout.addView(host.text(str, 14.0f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = host.bigButton("Concluir", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.dp(48));
        layoutParams.leftMargin = host.dp(8);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda149
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m124lambda$reorderBanner$6$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout.addView(bigButton);
        return linearLayout;
    }

    static void m124lambda$reorderBanner$6$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        finishReorder(host);
    }

    static View.OnDragListener reorderDragListener(MainActivity host, final GridView gridView, final BaseAdapter baseAdapter, final IntBinaryOperator intBinaryOperator) {
        return new View.OnDragListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda237
            @Override // android.view.View.OnDragListener
            public final boolean onDrag(View view, DragEvent dragEvent) {
                return m125lambda$reorderDragListener$8$comvictorvictorcriaMainActivity(host, gridView, intBinaryOperator, baseAdapter, view, dragEvent);
            }
        };
    }

    static boolean m125lambda$reorderDragListener$8$comvictorvictorcriaMainActivity(MainActivity host, GridView gridView, IntBinaryOperator intBinaryOperator, BaseAdapter baseAdapter, View view, DragEvent dragEvent) {
        int i;
        int applyAsInt;
        int action = dragEvent.getAction();
        if (action != 2) {
            if (action == 3) {
                if (host.dragChanged) {
                    host.store.save();
                }
                return true;
            }
            if (action != MainActivity.TAB_LESSONS) {
                return true;
            }
            if (host.dragChanged) {
                host.store.save();
            }
            host.dragFromPosition = -1;
            host.dragChanged = false;
            baseAdapter.notifyDataSetChanged();
            return true;
        }
        float y = dragEvent.getY();
        if (y < host.dp(72)) {
            gridView.scrollListBy(-host.dp(26));
        } else if (y > gridView.getHeight() - host.dp(72)) {
            gridView.scrollListBy(host.dp(26));
        }
        int pointToPosition = gridView.pointToPosition((int) dragEvent.getX(), (int) dragEvent.getY());
        if (pointToPosition != -1 && (i = host.dragFromPosition) >= 0 && pointToPosition != i && (applyAsInt = intBinaryOperator.applyAsInt(i, pointToPosition)) >= 0) {
            host.dragFromPosition = applyAsInt;
            host.dragChanged = true;
            gridView.performHapticFeedback(MainActivity.TAB_LESSONS);
            baseAdapter.notifyDataSetChanged();
        }
        return true;
    }

    static void startReorderDrag(MainActivity host, View view, int i, BaseAdapter baseAdapter) {
        host.dragFromPosition = i;
        host.dragChanged = false;
        view.performHapticFeedback(0);
        if (view.startDragAndDrop(ClipData.newPlainText("reorganizar", ""), new ReorderShadowBuilder(view, Math.round(host.lastGridTouchX - view.getLeft()), Math.round(host.lastGridTouchY - view.getTop())), Integer.valueOf(i), 0)) {
            baseAdapter.notifyDataSetChanged();
        } else {
            host.dragFromPosition = -1;
        }
    }
}
