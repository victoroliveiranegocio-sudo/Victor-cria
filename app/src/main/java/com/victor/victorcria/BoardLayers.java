package com.victor.victorcria;

import java.util.List;

/** Ordem de sobreposição (camadas) das imagens da prancheta.
 *  A ordem da lista de itens É a ordem de desenho: o primeiro
 *  fica atrás de todos, o último na frente de todos — e é essa
 *  mesma ordem que o JSON da prancheta grava (data.json e
 *  backup), então reordenar aqui persiste sem campo novo.
 *  Lógica pura, testável sem Android. */
final class BoardLayers {
    private BoardLayers() { }

    /** Traz para a frente de todas. Devolve false se já estava. */
    static <T> boolean bringToFront(List<T> items, T item) {
        int i = indexOf(items, item);
        if (i < 0 || i == items.size() - 1) return false;
        items.remove(i);
        items.add(item);
        return true;
    }

    /** Joga para trás de todas. Devolve false se já estava. */
    static <T> boolean sendToBack(List<T> items, T item) {
        int i = indexOf(items, item);
        if (i <= 0) return false;
        items.remove(i);
        items.add(0, item);
        return true;
    }

    /** Avança uma camada (troca com a imagem logo à frente). */
    static <T> boolean moveForward(List<T> items, T item) {
        int i = indexOf(items, item);
        if (i < 0 || i >= items.size() - 1) return false;
        items.set(i, items.get(i + 1));
        items.set(i + 1, item);
        return true;
    }

    /** Recua uma camada (troca com a imagem logo atrás). */
    static <T> boolean moveBackward(List<T> items, T item) {
        int i = indexOf(items, item);
        if (i <= 0) return false;
        items.set(i, items.get(i - 1));
        items.set(i - 1, item);
        return true;
    }

    static <T> int indexOf(List<T> items, T item) {
        if (items == null || item == null) return -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) == item) return i;
        }
        return -1;
    }
}
