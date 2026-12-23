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
        // teto do slider (220%): selecionado da cascata 158dp
        int sel220 = Design.navIconDp(true, 220);
        eq("cascata selecionada 220", 158, sel220);
        // popup cresce dentro da tela para a coluna caber
        int popup = MenuNavigation.popupWidthDp(360, sel220);
        ok("popup nao passa da tela", popup <= 360 - 16);
        int cascade = MenuNavigation.cascadeWidthDp(popup, sel220);
        int shown = MenuNavigation.cascadeIconDp(cascade, sel220);
        ok("icone cabe na coluna com respiro",
                shown + 16 <= cascade);
        ok("coluna + submenus cabem no popup",
                cascade + MenuNavigation.SUBMENU_MIN_DP + 22 <= popup);
        eq("celula da cascata = icone + respiro",
                shown + 12,
                MenuNavigation.cascadeCellHeightDp(shown));
        // normal tambem contido, sem sobrepor o vizinho
        int normal220 = Design.navIconDp(false, 220);
        int shownNormal = MenuNavigation.cascadeIconDp(
                cascade, normal220);
        ok("normal contido", shownNormal + 16 <= cascade);
        ok("selecionado maior que normal", shown > shownNormal);
        // padrao: popup estreito de antes, icone inteiro
        int selDefault = Design.navIconDp(true,
                VisualTuning.ICON_DEFAULT_PERCENT);
        eq("popup padrao estreito", 295,
                MenuNavigation.popupWidthDp(360, selDefault));
        int cascadeDefault = MenuNavigation.cascadeWidthDp(
                295, selDefault);
        eq("icone padrao inteiro", selDefault,
                MenuNavigation.cascadeIconDp(
                        cascadeDefault, selDefault));
        // tela estreita: limita, nunca estoura
        int popupNarrow = MenuNavigation.popupWidthDp(280, sel220);
        ok("popup estreito na tela", popupNarrow <= 280 - 16);
        int cascadeNarrow = MenuNavigation.cascadeWidthDp(
                popupNarrow, sel220);
        ok("icone estreito contido",
                MenuNavigation.cascadeIconDp(cascadeNarrow, sel220)
                        + 16 <= cascadeNarrow);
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
