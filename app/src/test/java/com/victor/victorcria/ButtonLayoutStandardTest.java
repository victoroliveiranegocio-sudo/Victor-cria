package com.victor.victorcria;

/** Padrão de espaçamento/alinhamento de botões: respiro na pilha
 *  e na fileira, ninguém deslocado para baixo na mesma linha,
 *  altura mínima que não corta o texto. */
public final class ButtonLayoutStandardTest {
    private static int checks;

    private static void eq(int expected, int actual, String what) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(what + ": esperado " + expected
                    + ", veio " + actual);
        }
    }

    public static void main(String[] args) {
        int stackGap = ButtonLayoutStandard.STACK_GAP_DP;
        int rowGap = ButtonLayoutStandard.ROW_GAP_DP;
        // pilha: botão colado no anterior ganha o respiro inteiro
        eq(stackGap, ButtonLayoutStandard.stackTopMargin(0, 0, stackGap),
                "pilha colada ganha respiro");
        // anterior já tem margem de baixo: só completa o respiro
        eq(stackGap - 5, ButtonLayoutStandard.stackTopMargin(0, 5, stackGap),
                "pilha completa o respiro");
        eq(0, ButtonLayoutStandard.stackTopMargin(0, stackGap, stackGap),
                "pilha já espaçada não dobra");
        // margem maior de propósito nunca é reduzida
        eq(22, ButtonLayoutStandard.stackTopMargin(22, 0, stackGap),
                "margem maior preservada");
        // fileira: vizinho colado ganha respiro; margem direita do
        // anterior conta, sem dobrar
        eq(rowGap, ButtonLayoutStandard.rowLeftMargin(0, 0, rowGap),
                "fileira colada ganha respiro");
        eq(0, ButtonLayoutStandard.rowLeftMargin(0, rowGap, rowGap),
                "fileira já espaçada não dobra");
        eq(12, ButtonLayoutStandard.rowLeftMargin(12, 0, rowGap),
                "margem esquerda maior preservada");
        // mesma fileira: ninguém deslocado para baixo
        eq(0, ButtonLayoutStandard.rowVerticalMargin(),
                "fileira sem deslocamento vertical");
        // altura fixa curta sobe ao mínimo (texto não corta);
        // altura livre e altura maior ficam como estão
        eq(56, ButtonLayoutStandard.standardHeight(50, 56),
                "altura curta sobe ao mínimo");
        eq(64, ButtonLayoutStandard.standardHeight(64, 56),
                "altura maior preservada");
        eq(-2, ButtonLayoutStandard.standardHeight(-2, 56),
                "wrap preservado");
        eq(-1, ButtonLayoutStandard.standardHeight(-1, 44),
                "match preservado");
        eq(54, ButtonLayoutStandard.minHeightDp(true), "mínimo botão grande");
        eq(44, ButtonLayoutStandard.minHeightDp(false), "mínimo chip");
        System.out.println("ButtonLayoutStandardTest ok (" + checks + " checagens)");
    }
}
