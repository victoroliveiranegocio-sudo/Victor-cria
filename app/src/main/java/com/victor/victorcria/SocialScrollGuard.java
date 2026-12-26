package com.victor.victorcria;

/** Regras puras do congelamento da rolagem da página principal
 *  enquanto uma janela do site (imagem/login) ou a grade de
 *  download está aberta por cima dela.
 *
 *  O erro: ao abrir a imagem, a página atrás rolava ao topo (JS do
 *  site, foco, resize) e, ao fechar, uma barragem de scrollTo
 *  agendados fazia a página voltar visivelmente até onde estava.
 *  A correção mantém a página congelada na posição durante todo o
 *  tempo em que está coberta — qualquer desvio é corrigido atrás
 *  da janela opaca, invisível — e só revela a página já assentada
 *  na posição. Nada de ir ao topo e voltar na frente do usuário. */
final class SocialScrollGuard {
    private SocialScrollGuard() { }

    /** Tolerância em px: abaixo disso nem corrige (evita brigar
     *  com arredondamento do próprio WebView). */
    static final int TOLERANCE_PX = 2;

    /** Posição a congelar ao abrir a janela: a atual, salvo se ela
     *  já tiver sido zerada pelo site entre o toque e a abertura —
     *  aí vale a última posição salva daquela página. */
    static int captureKeepY(int currentY, int savedY) {
        if (currentY <= 40 && savedY > currentY) return savedY;
        return Math.max(0, currentY);
    }

    static boolean shouldCorrect(int currentY, int targetY) {
        return targetY > 0 && Math.abs(currentY - targetY) > TOLERANCE_PX;
    }

    /** Assentada o bastante para revelar sem salto visível. */
    static boolean settled(int currentY, int targetY) {
        return targetY <= 0 || Math.abs(currentY - targetY) <= 40;
    }

    /** Perto do topo: reset programático do site (abrir post/modal
     *  no Instagram zera a rolagem antes de trocar a URL) cai aqui. */
    static final int TOP_PX = 40;

    /** Gravar esta rolagem como posição da página? Reset ao topo
     *  sem gesto de rolagem do usuário NÃO apaga a posição salva
     *  funda — era a raiz do "não retorna onde parou": abrir a
     *  imagem zerava a página e o listener gravava 0 por cima da
     *  posição do perfil/feed antes mesmo de baixar. Rolagem do
     *  usuário até o topo grava normalmente. */
    static boolean shouldRecordScroll(int savedY, int newY,
                                      boolean userDriven) {
        return userDriven || newY > TOP_PX || savedY <= TOP_PX;
    }

    /** Posição efetiva ao lembrar a aba (fechar/background/download):
     *  página zerada pelo site não sobrescreve a posição conhecida. */
    static int effectiveRememberY(int currentY, int knownY) {
        if (currentY <= TOP_PX && knownY > TOP_PX) return knownY;
        return Math.max(0, currentY);
    }

    /** Vale restaurar a posição salva nesta página? Só puxa para
     *  baixo, rumo a onde ele parou; nunca arranca para cima de
     *  uma posição que o próprio site já restaurou mais funda. */
    static boolean shouldRestore(int currentY, int savedY) {
        return savedY > TOP_PX && currentY < savedY - TOP_PX;
    }

    /** Troca de URL foi voltar/avançar no histórico (botão do
     *  próprio site, gesto do sistema, history.back do SPA) e não
     *  navegação nova? Voltar diminui o índice; avançar mantém o
     *  tamanho da pilha; push novo cresce ou trunca a pilha e
     *  replaceState mantém o índice — nenhum dos dois restaura. */
    static boolean isHistoryTraversal(int prevIndex, int prevSize,
                                      int newIndex, int newSize) {
        if (prevIndex < 0 || newIndex < 0) return false;
        if (newIndex < prevIndex) return true;
        return newIndex > prevIndex && newSize == prevSize;
    }
}
