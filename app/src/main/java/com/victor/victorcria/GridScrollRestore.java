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

    /** Tentativas pós-layout até o item âncora ficar visível:
     *  um único agendamento antes do refresh/layout era
     *  descartado no aparelho (3.4.7/3.4.8 voltavam ao início). */
    static final int MAX_ATTEMPTS = 12;

    static long attemptDelayMs(int attempt) {
        if (attempt <= 1) return 16L;
        if (attempt <= 3) return 50L;
        if (attempt <= 6) return 120L;
        return 250L;
    }

    /** Item âncora dentro da janela visível = assentou. */
    static boolean anchorSettled(int target, int first, int last) {
        return target >= 0 && target >= first && target <= last;
    }

    /** Posição exata de retorno: o deslocamento salvo manda; a
     *  âncora só corrige o índice se a lista mudou desde o clique
     *  (item inserido/removido antes dela). Sem âncora resolvida,
     *  vale o índice salvo. */
    static int exactRestorePos(int restorePos, int anchorNow, int anchorAtCapture) {
        if (restorePos < 0) return anchorNow;
        if (anchorNow < 0 || anchorAtCapture < 0) return restorePos;
        return Math.max(0, restorePos + (anchorNow - anchorAtCapture));
    }

    /** Assentou EXATAMENTE onde parou: mesmo primeiro item e mesmo
     *  deslocamento em pixels (tolerância de arredondamento). Só
     *  então a grade invisível pode ser revelada — nenhum quadro
     *  no topo, nenhum deslize visível até a posição. */
    static boolean exactSettled(int first, int childTop, int targetPos,
                                int desiredChildTop, int tolerancePx) {
        return targetPos >= 0 && first == targetPos
                && Math.abs(childTop - desiredChildTop) <= Math.max(0, tolerancePx);
    }
}
