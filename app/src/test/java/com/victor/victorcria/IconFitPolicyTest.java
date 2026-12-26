package com.victor.victorcria;

/** Icone contido na celula em qualquer escala do slider. */
public final class IconFitPolicyTest {
    private static int checks = 0;

    private static void eq(String name, int expected, int actual) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(name + ": esperado "
                    + expected + ", veio " + actual);
        }
    }

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // teto do slider (220%): icone do menu 158dp, contido
        // na casinha do popup sem vazar
        int sel220 = Design.navIconDp(true, 220);
        eq("menu selecionado 220", 158, sel220);
        ok("popup quadrado nao passa da tela",
                MenuNavigation.popupSquareSideDp(360, 800) <= 360 - 16);
        eq("popup quadrado padrao", 336,
                MenuNavigation.popupSquareSideDp(360, 800));
        ok("popup quadrado na tela estreita",
                MenuNavigation.popupSquareSideDp(280, 600) <= 280 - 16);
        // regra geral de encaixe
        eq("fit limita pela largura", 84,
                IconFitPolicy.fitDp(158, 100, 200, 8));
        eq("fit limita pela altura", 44,
                IconFitPolicy.fitDp(158, 200, 60, 8));
        eq("fit nao cresce icone menor", 40,
                IconFitPolicy.fitDp(40, 200, 200, 8));
        ok("fit sem piso estourando celula pequena",
                IconFitPolicy.fitDp(158, 30, 30, 8) <= 14);
        eq("celula cresce com icone", 174,
                IconFitPolicy.cellDp(158, 8, 56));
        eq("celula minima de toque", 56,
                IconFitPolicy.cellDp(30, 8, 56));
        // icone ao lado do rotulo sobra espaco p/ texto
        int beside = IconFitPolicy.fitBesideLabelDp(110, 160, 10, 56);
        ok("rotulo minimo preservado",
                beside + 20 + Design.ICON_TEXT_GAP_DP + 56 <= 160);
        // painel de abas no teto: icone contido, celula com rotulo
        int panelIcon = StartScreenPolicy.panelIconDp(220, 360);
        ok("painel icone cabe na meia tela", panelIcon + 16 <= 152);
        int cell = StartScreenPolicy.panelCellHeightDp(
                800, 6, false, 220, 360);
        ok("celula painel comporta icone+rotulo",
                cell >= panelIcon + 40);
        System.out.println("IconFitPolicyTest: " + checks
                + " checagens ok");
    }
}
