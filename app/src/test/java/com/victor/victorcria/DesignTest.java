package com.victor.victorcria;

/** Sistema visual: degraus de raio harmônicos, espaçamento em
 *  grade, tipografia calma e ícones com respiro óptico. */
public final class DesignTest {
    private static int checks = 0;

    private static void eq(String name, Object expected, Object actual) {
        checks++;
        if (!expected.equals(actual)) {
            throw new AssertionError(name + ": esperado " + expected
                    + ", veio " + actual);
        }
    }

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // raios: pedidos vizinhos caem no mesmo degrau (mesma curva)
        eq("raio 16 e 17 iguais", Design.radiusTier(16), Design.radiusTier(17));
        eq("raio 18 e 20 iguais", Design.radiusTier(18), Design.radiusTier(20));
        eq("raio zero", 0, Design.radiusTier(0));
        ok("raios crescem com o pedido",
                Design.radiusTier(6) < Design.radiusTier(10)
                        && Design.radiusTier(10) < Design.radiusTier(14)
                        && Design.radiusTier(14) < Design.radiusTier(18)
                        && Design.radiusTier(18) < Design.radiusTier(24));
        ok("sem canto-bolha", Design.radiusTier(26) <= 28);
        // pacote Galeria Imersiva (2026-12-25): tokens centrais
        eq("margem lateral do pacote", 16, Design.PAGE_PAD_DP);
        eq("cartao medio do pacote", 22, Design.CARD_MEDIUM_DP);
        eq("cartao grande do pacote", 28, Design.CARD_LARGE_DP);
        eq("popup/folha vidro generoso", 30, Design.POPUP_RADIUS_DP);
        eq("folha 2x2 raio", 32, Design.SHEET_RADIUS_DP);
        eq("grade funcoes 2 colunas", 2, Design.FUNCTION_GRID_COLUMNS);
        eq("grade funcoes 2 fileiras", 2, Design.FUNCTION_GRID_ROWS);
        // janela padrao centrada (2026-12-26): quadradinho
        // menor, icone/texto expandidos, folga em volta
        eq("celula quadrada menor", 112, Design.FUNCTION_CELL_DP);
        eq("icone expandido", 48, Design.FUNCTION_ICON_DP);
        eq("janela largura dois quadrados", 268,
                Design.windowWidthDp(393));
        eq("celula quadrada na janela", 112,
                Design.functionCellDp(393));
        ok("janela com folga dos dois lados",
                393 - Design.windowWidthDp(393)
                        >= Design.WINDOW_SLACK_DP * 2);
        eq("tile elegante raio", 24, Design.TILE_RADIUS_DP);
        ok("suave um degrau abaixo",
                Design.radiusTierDown(18) < Design.radiusTier(18)
                        && Design.radiusTierDown(18) >= Design.RADIUS_S);

        // espaçamento em grade de 4, hierarquia pelo respiro
        int[] spaces = {Design.SPACE_XS, Design.SPACE_S, Design.SPACE_M,
                Design.SPACE_L, Design.SPACE_XL, Design.SPACE_XXL,
                Design.SPACE_XXXL};
        for (int sp : spaces) ok("grade de 4: " + sp, sp % 4 == 0);
        ok("seção respira mais que vizinho",
                Design.SECTION_GAP_DP > Design.ITEM_GAP_DP);
        ok("vizinho nem colado nem espalhado",
                Design.ITEM_GAP_DP >= 8 && Design.ITEM_GAP_DP <= 16);
        eq("pilha de botões no respiro de item",
                Design.ITEM_GAP_DP, ButtonLayoutStandard.STACK_GAP_DP);
        eq("fileira no respiro de linha",
                Design.ROW_GAP_DP, ButtonLayoutStandard.ROW_GAP_DP);

        // tipografia: poucos degraus, intermediários encaixam
        eq("12,5 vira degrau", 12f, Design.typeSize(12.5f));
        eq("18 vira título/destaque", 17f, Design.typeSize(18f));
        eq("22 vira destaque", 20f, Design.typeSize(22f));
        eq("corpo fica", Design.TYPE_BODY, Design.typeSize(15f));
        ok("título aperta de leve", Design.letterSpacing(20f) < 0f);
        ok("legenda abre de leve", Design.letterSpacing(12f) > 0f);
        ok("linha respirável", Design.LINE_SPACING >= 1.12f
                && Design.LINE_SPACING <= 1.25f);

        // superfícies e ícones calmos
        ok("gradiente suave", Design.surfaceDepth(false) < 0.04f
                && Design.surfaceDepth(true) < 0.04f);
        ok("vidro com profundidade",
                Design.surfaceDepth(false) > 0.03f
                && Design.surfaceDepth(true) > 0.025f);
        ok("sombra suave de vidro", Design.FLOAT_ELEVATION_DP == 6);
        ok("tile elegante, sem botao solto", !Design.LOOSE_ACTION_BUTTON);
        ok("ícone com respiro óptico", Design.ICON_OPTICAL_SCALE < 1.30f
                && Design.ICON_OPTICAL_SCALE > 1.0f);
        // ícones grandes: mandam na célula, sem sobrar mais
        // borda que ícone; selecionado maior que o normal
        ok("ícone grande de verdade", Design.ICON_BIG_DP >= 38);
        ok("selecionado maior no botão grande",
                Design.ICON_BIG_SELECTED_DP > Design.ICON_BIG_DP);
        ok("selecionado maior no chip",
                Design.ICON_CHIP_SELECTED_DP > Design.ICON_CHIP_DP);
        ok("selecionado maior só-ícone",
                Design.ICON_ONLY_SELECTED_DP > Design.ICON_ONLY_DP
                && Design.ICON_CHIP_ONLY_SELECTED_DP
                        > Design.ICON_CHIP_ONLY_DP);
        ok("cascata: selecionada maior que as outras",
                Design.navIconDp(true, 100) > Design.navIconDp(false, 100));
        ok("cascata: ícone grande",
                Design.ICON_NAV_DP >= 50
                && Design.ICON_NAV_SELECTED_DP >= 66);
        eq("fábrica grande selecionado",
                Design.ICON_BIG_SELECTED_DP,
                Design.iconDp(true, false, true, 100));
        eq("fábrica grande normal", Design.ICON_BIG_DP,
                Design.iconDp(true, false, false, 100));
        eq("fábrica chip selecionado",
                Design.ICON_CHIP_SELECTED_DP,
                Design.iconDp(false, false, true, 100));
        eq("fábrica só-ícone chip", Design.ICON_CHIP_ONLY_DP,
                Design.iconDp(false, true, false, 100));
        eq("fábrica só-ícone grande selecionado",
                Design.ICON_ONLY_SELECTED_DP,
                Design.iconDp(true, true, true, 100));
        // altura mínima comporta ícone + respiro, sem cortar
        ok("botão grande comporta o ícone",
                ButtonLayoutStandard.BIG_MIN_HEIGHT_DP
                        >= Design.ICON_BIG_DP
                        + 2 * ButtonLayoutStandard.BIG_PAD_V_DP);
        ok("chip comporta o ícone selecionado",
                ButtonLayoutStandard.CHIP_MIN_HEIGHT_DP
                        >= Design.ICON_CHIP_SELECTED_DP
                        + 2 * ButtonLayoutStandard.CHIP_PAD_V_DP);

        // borda clara fina de vidro (1dp) em acao/icone/folha
        eq("botao de acao borda de vidro", 1,
                Design.actionBorderDp(false));
        eq("icone borda de vidro", 1, Design.actionBorderDp(true));
        eq("constante icone borda", 1, Design.ICON_BORDER_DP);
        eq("constante acao borda", 1, Design.ACTION_BORDER_DP);
        ok("alfa de borda adaptativo visivel",
                Design.actionBorderAlpha(true) > 0
                && Design.actionBorderAlpha(false) > 0);

        System.out.println("DesignTest: " + checks + " checagens ok");
    }
}
