package com.victor.victorcria;

/** Regras puras da restauração de posição das grades.
 *
 *  Causa do "volta sempre ao início" (3.4.7): showFoldersTab /
 *  showImagesTab / showBooksTab chamavam registerGrid (que agenda
 *  a posição salva com setSelectionFromTop) e logo depois o
 *  refresh da lista fazia notifyDataSetChanged ANTES do primeiro
 *  layout. Com a grade ainda sem altura, o notify faz o Android
 *  descartar a posição de sincronização agendada e a grade nasce
 *  no topo; o setSelectionFromTop repetido no pre-draw não move
 *  mais nada, porque com filhos já criados e sem mudança de
 *  dados o layout ignora a posição de sincronização.
 *
 *  Correção: antes do primeiro layout os dados já estão na lista
 *  que o adapter lê, então notificar é desnecessário e nocivo —
 *  só notifica com a grade já desenhada (busca, ordenação etc.).
 *  Se mesmo assim a grade nascer no topo com posição salva, o
 *  pre-draw força a ida com smoothScrollToPositionFromTop, que
 *  funciona depois do layout. */
final class GridScrollRestore {
    private GridScrollRestore() { }

    /** Notificar o adapter só com a grade já com altura (desenhada).
     *  Antes do primeiro layout o adapter lê a lista direto e o
     *  notify apaga a posição de restauração agendada. */
    static boolean shouldNotifyAdapter(int gridHeightPx) {
        return gridHeightPx > 0;
    }

    /** Grade nasceu no topo mas havia posição salva: forçar a ida
     *  depois do layout (setSelectionFromTop sozinho não move). */
    static boolean needsForcedScroll(int firstVisible, int restorePos) {
        return restorePos > 0 && firstVisible == 0;
    }
}
