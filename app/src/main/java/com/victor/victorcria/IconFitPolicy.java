package com.victor.victorcria;

/** Encaixe do icone na celula/layout (logica pura): o tamanho
 *  escolhido no slider (ate 220%) nunca desenha por cima do
 *  vizinho nem passa da tela. Ou a celula cresce com o icone,
 *  ou o icone mostrado limita ao espaco real dela — nunca os
 *  dois desencontrados, que era o redimensionar sobrepondo. */
final class IconFitPolicy {
    private IconFitPolicy() { }

    /** Icone mostrado dentro de uma celula de cellWDp x cellHDp
     *  com respiro padDp de cada lado: preso a celula nas duas
     *  dimensoes, sem piso que estoure celula pequena. */
    static int fitDp(int requestedDp, int cellWDp, int cellHDp,
                     int padDp) {
        int maxW = Math.max(1, cellWDp - padDp * 2);
        int maxH = Math.max(1, cellHDp - padDp * 2);
        return Math.max(1, Math.min(requestedDp,
                Math.min(maxW, maxH)));
    }

    /** Celula que cresce com o icone: icone + respiro dos dois
     *  lados, nunca menor que o minimo de toque/legibilidade. */
    static int cellDp(int iconDp, int padDp, int minCellDp) {
        return Math.max(minCellDp, iconDp + padDp * 2);
    }

    /** Icone + rotulo ao lado numa celula de largura fixa: o
     *  icone limita para sobrar o minimo do rotulo; se nem
     *  assim couber lado a lado, quem chama empilha o rotulo
     *  embaixo (altura pela regra de cellHeightFor). */
    static int fitBesideLabelDp(int requestedDp, int cellWDp,
                                int padDp, int minLabelDp) {
        int max = Math.max(1, cellWDp - padDp * 2
                - Design.ICON_TEXT_GAP_DP - minLabelDp);
        return Math.max(1, Math.min(requestedDp, max));
    }

    /** Altura da celula icone+rotulo: lado a lado basta o icone
     *  + respiro; rotulo embaixo soma a altura dele. */
    static int cellHeightFor(int iconDp, int padDp,
                             boolean labelBelow, int labelDp) {
        return iconDp + padDp * 2 + (labelBelow ? labelDp : 0);
    }
}
