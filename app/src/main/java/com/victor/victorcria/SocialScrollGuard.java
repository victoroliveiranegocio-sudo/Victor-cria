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
}
