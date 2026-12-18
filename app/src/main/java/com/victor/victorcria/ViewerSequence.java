package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Sequência de imagens do visualizador: ordem da grade de onde
 *  abriu, posição atual e textos da barra/dica. Extraído da
 *  MainActivity na refatoração da área do visualizador; sem
 *  mudança de comportamento. */
final class ViewerSequence {
    private ViewerSequence() { }

    /** Imagens da pasta na ordem exibida na grade (modo de ordenação). */
    static ArrayList<ImageRef> folderRefs(Store.Topic topic, int sortMode) {
        ArrayList<ImageRef> refs = new ArrayList<>();
        for (Store.ImageItem item : topic.images) {
            refs.add(new ImageRef(topic, item));
        }
        if (sortMode != 0) {
            java.util.Collections.sort(refs, (a, b) -> {
                Store.ImageItem ia = a.item, ib = b.item;
                String na = ia.title == null || ia.title.isEmpty()
                        ? ia.fileName : ia.title;
                String nb = ib.title == null || ib.title.isEmpty()
                        ? ib.fileName : ib.title;
                switch (sortMode) {
                    case 1: return na.compareToIgnoreCase(nb);
                    case 2: return nb.compareToIgnoreCase(na);
                    case 3: case 5: return Long.compare(ia.addedAt, ib.addedAt);
                    default: return Long.compare(ib.addedAt, ia.addedAt);
                }
            });
        }
        return refs;
    }

    static int indexOf(List<ImageRef> list, Store.ImageItem item) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).item == item) return i;
        }
        return -1;
    }

    static boolean canSwipe(List<ImageRef> list, int index, int direction) {
        int target = index + direction;
        return target >= 0 && target < list.size();
    }

    static String title(Store.ImageItem image, Store.Topic topic) {
        if (image.hasTitle()) return image.title.trim();
        return topic != null ? topic.name : "";
    }

    static String hint(int index, int size) {
        return size > 1
                ? "Deslize para próxima/anterior · pinça para zoom · toque duplo alterna · "
                        + (index + 1) + " de " + size
                : "Pinça para zoom · arraste para mover · toque duplo alterna";
    }
}
