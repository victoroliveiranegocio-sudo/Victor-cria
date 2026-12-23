package com.victor.victorcria;

/** Paletas automaticas em tamanho padrao fixo. */
public final class PaletteLayoutPolicyTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // toda harmonia automatica (2 a 5 cores) usa os
        // mesmos 5 slots: largura nao muda entre harmonias
        for (int n = 2; n <= 5; n++) {
            ok(PaletteLayoutPolicy.swatchSlots(n)
                    == PaletteLayoutPolicy.SWATCH_SLOTS,
                    "slots fixos para " + n + " cores");
        }
        ok(PaletteLayoutPolicy.swatchSlots(24) == 24,
                "paleta carregada grande mantem teto");
        ok(PaletteLayoutPolicy.swatchSlots(99) == 24,
                "teto de slots");
        ok(PaletteLayoutPolicy.slotVisible(0, 2)
                && PaletteLayoutPolicy.slotVisible(1, 2)
                && !PaletteLayoutPolicy.slotVisible(2, 2),
                "slot vazio reservado invisivel");
        ok(PaletteLayoutPolicy.MIX_CARDS == 4,
                "quatro quadros de mescla fixos");
        ok(PaletteLayoutPolicy.MIX_SECTION_HEIGHT_DP
                > 2 * PaletteLayoutPolicy.MIX_CARD_HEIGHT_DP,
                "secao de mescla com altura reservada");
        ok(PaletteLayoutPolicy.SWATCH_ROW_HEIGHT_DP
                >= PaletteLayoutPolicy.SWATCH_HEIGHT_DP
                        + PaletteLayoutPolicy.SWATCH_HEX_HEIGHT_DP,
                "fileira comporta swatch + HEX sem salto");
        System.out.println("PaletteLayoutPolicyTest: "
                + checks + " checagens ok");
    }
}
