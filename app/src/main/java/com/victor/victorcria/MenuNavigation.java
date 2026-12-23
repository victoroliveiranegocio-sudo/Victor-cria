package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Caminho dentro do menu ☰: páginas (início, funções da tela,
 *  abas do app) com voltar e avançar sem perder o caminho anterior.
 *  Abrir uma página nova depois de voltar descarta o avanço, como
 *  num navegador. Lógica pura, testável sem Android. */
final class MenuNavigation {
    static final String HOME = "inicio";
    static final String ACTIONS = "funcoes";
    static final String TABS = "abas";

    private final List<String> history = new ArrayList<>();
    private int index = 0;

    MenuNavigation() { history.add(HOME); }

    String current() { return history.get(index); }
    boolean canBack() { return index > 0; }
    boolean canForward() { return index < history.size() - 1; }

    /** Abre uma página; devolve a direção do movimento (+1/-1/0). */
    int open(String page) {
        if (page == null || page.equals(current())) return 0;
        while (history.size() > index + 1) history.remove(history.size() - 1);
        history.add(page);
        index++;
        return 1;
    }

    int back() {
        if (!canBack()) return 0;
        index--;
        return -1;
    }

    int forward() {
        if (!canForward()) return 0;
        index++;
        return 1;
    }

    /** Posição de destino ao arrastar um botão da grade de abas
     *  (2 colunas): deslocamento em linhas/colunas, preso às pontas. */
    static int gridTarget(int position, int count, int columns,
                          float dxPx, float dyPx, float cellWPx, float cellHPx) {
        if (count <= 0 || columns <= 0) return 0;
        int colShift = cellWPx > 0f ? Math.round(dxPx / cellWPx) : 0;
        int rowShift = cellHPx > 0f ? Math.round(dyPx / cellHPx) : 0;
        int target = position + rowShift * columns + colShift;
        return Math.max(0, Math.min(count - 1, target));
    }
}
