package com.victor.victorcria;

/** Padrão único de espaçamento/alinhamento de botões do app.
 *  Lógica pura (sem Android) para ser testável na JVM: o UiChrome
 *  aplica estes valores em todo botão criado pela fábrica comum,
 *  em qualquer aba, menu, diálogo ou lista.
 *
 *  Padrão:
 *  - pilha vertical: respiro de 12dp entre um botão e o anterior;
 *  - fileira horizontal: respiro de 8dp entre vizinhos, todos na
 *    mesma linha (sem margem de topo/fundo deslocando um deles);
 *  - altura mínima: 60dp (botão grande) / 48dp (chip), para o
 *    ícone maior (e o selecionado, maior ainda) nunca cortar;
 *  - texto nunca cortado: quebra em até 3 linhas com padding
 *    vertical, sem reticências nem linha única forçada. */
final class ButtonLayoutStandard {
    private ButtonLayoutStandard() { }

    static final int STACK_GAP_DP = Design.ITEM_GAP_DP;
    static final int ROW_GAP_DP = Design.ROW_GAP_DP;
    static final int BIG_MIN_HEIGHT_DP = 60;
    static final int CHIP_MIN_HEIGHT_DP = 48;
    static final int BIG_PAD_H_DP = Design.CARD_PAD_H_DP;
    static final int BIG_PAD_V_DP = Design.SPACE_M;
    static final int CHIP_PAD_H_DP = Design.SPACE_L;
    static final int CHIP_PAD_V_DP = Design.SPACE_S;
    static final int MAX_LINES = 3;

    /** Margem de topo necessária para o respiro da pilha, já
     *  descontando a margem de baixo do irmão anterior. Nunca
     *  reduz uma margem maior já definida de propósito. */
    static int stackTopMargin(int currentTop, int prevBottom, int gapPx) {
        int needed = Math.max(0, gapPx - Math.max(0, prevBottom));
        return Math.max(currentTop, needed);
    }

    /** Margem esquerda necessária para o respiro da fileira, já
     *  descontando a margem direita do vizinho anterior. */
    static int rowLeftMargin(int currentLeft, int prevRight, int gapPx) {
        int needed = Math.max(0, gapPx - Math.max(0, prevRight));
        return Math.max(currentLeft, needed);
    }

    /** Na mesma fileira ninguém fica mais abaixo que o vizinho:
     *  margem de topo/fundo de botão em linha horizontal é zerada
     *  e o alinhamento é pelo centro vertical da fileira. */
    static int rowVerticalMargin() {
        return 0;
    }

    /** Altura fixa menor que o mínimo do padrão (texto cortado
     *  dentro do botão) sobe para o mínimo; altura livre
     *  (wrap/match = valores negativos) fica como está. */
    static int standardHeight(int heightPx, int minHeightPx) {
        if (heightPx < 0) return heightPx;
        return Math.max(heightPx, minHeightPx);
    }

    static int minHeightDp(boolean big) {
        return big ? BIG_MIN_HEIGHT_DP : CHIP_MIN_HEIGHT_DP;
    }
}
