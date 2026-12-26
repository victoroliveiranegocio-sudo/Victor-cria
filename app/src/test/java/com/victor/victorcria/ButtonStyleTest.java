package com.victor.victorcria;

/** Estilos de botões (2026-12-26): ícone direto sem tile,
 *  vidro claro/neon, controles de tamanho/largura/forma. */
public final class ButtonStyleTest {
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
        // três estilos, dois novos com ícone direto sem tile
        eq("quatro estilos", 4, ButtonStyle.STYLE_NAMES.length);
        ok("atual nao e direto",
                !ButtonStyle.directIcon(ButtonStyle.ATUAL));
        ok("vidro claro icone direto",
                ButtonStyle.directIcon(ButtonStyle.VIDRO_CLARO));
        ok("neon icone direto",
                ButtonStyle.directIcon(ButtonStyle.NEON_ESCURO));
        eq("estilo clamp alto", ButtonStyle.PASTEL_CLARO,
                ButtonStyle.clampStyle(99));
        eq("estilo clamp baixo", ButtonStyle.ATUAL,
                ButtonStyle.clampStyle(-3));
        // formas: raio cresce suave < quadrado < redondo = pilula
        int side = 149;
        ok("forma suave menor que quadrado",
                ButtonStyle.radiusDp(ButtonStyle.SHAPE_SOFT, side)
                        < ButtonStyle.radiusDp(
                                ButtonStyle.SHAPE_SQUARE, side));
        ok("quadrado menor que redondo",
                ButtonStyle.radiusDp(ButtonStyle.SHAPE_SQUARE, side)
                        < ButtonStyle.radiusDp(
                                ButtonStyle.SHAPE_ROUND, side));
        eq("pilula metade do lado", side / 2,
                ButtonStyle.radiusDp(ButtonStyle.SHAPE_PILL, side));
        eq("quadrado ~28% do lado", 42,
                ButtonStyle.radiusDp(ButtonStyle.SHAPE_SQUARE, side));
        // controles com teto/piso
        eq("tamanho clamp", ButtonStyle.SIZE_MAX,
                ButtonStyle.clampSize(500));
        eq("largura clamp", ButtonStyle.WIDTH_MIN,
                ButtonStyle.clampWidth(1));
        eq("tamanho padrao nao muda", 100,
                ButtonStyle.scaledDp(100, 100));
        eq("tamanho 130 escala", 130,
                ButtonStyle.scaledDp(100, 130));
        // célula da caixa: largura nunca estoura a caixa pura
        int inner = Design.windowWidthDp(393)
                - Design.WINDOW_PAD_DP * 2;
        int base = Design.functionCellDp(393);
        int wMax = ButtonStyle.cellWidthDp(base,
                ButtonStyle.SIZE_MAX, ButtonStyle.WIDTH_MAX, inner);
        ok("duas celulas cabem na caixa",
                wMax * 2 + Design.WINDOW_GAP_DP <= inner);
        eq("celula padrao igual base", base,
                ButtonStyle.cellWidthDp(base, 100, 100, inner));
        eq("altura padrao igual base", base,
                ButtonStyle.cellHeightDp(base, 100, 100));
        ok("largura menor estreita celula",
                ButtonStyle.cellWidthDp(base, 100, 80, inner)
                        < base);
        ok("largura maior achata celula",
                ButtonStyle.cellHeightDp(base, 100, 140) < base);
        ok("tamanho maior sobe altura",
                ButtonStyle.cellHeightDp(base, 130, 100) > base);
        // tinta por estilo
        ok("vidro claro tinta escura",
                ButtonStyle.darkInk(ButtonStyle.VIDRO_CLARO, false));
        ok("neon tinta clara",
                !ButtonStyle.darkInk(ButtonStyle.NEON_ESCURO, true));
        ok("atual segue tema claro",
                ButtonStyle.darkInk(ButtonStyle.ATUAL, true));
        ok("atual segue tema escuro",
                !ButtonStyle.darkInk(ButtonStyle.ATUAL, false));
        // gráficos: altura/transparência/ícone
        ok("pastel icone direto",
                ButtonStyle.directIcon(ButtonStyle.PASTEL_CLARO));
        ok("pastel tinta escura",
                ButtonStyle.darkInk(ButtonStyle.PASTEL_CLARO, false));
        eq("claro veste pastel", ButtonStyle.PASTEL_CLARO,
                ButtonStyle.styleForBase(UiPalette.UI_BRANCO_FRIO));
        eq("escuro veste vidro fosco sem neon", ButtonStyle.ATUAL,
                ButtonStyle.styleForBase(UiPalette.UI_ESTILO_A));
        eq("amoled veste vidro fosco sem neon", ButtonStyle.ATUAL,
                ButtonStyle.styleForBase(UiPalette.UI_PRETO_AMOLED));
        eq("neon salvo migra p/ vidro fosco", ButtonStyle.ATUAL,
                ButtonStyle.migrateStyle(ButtonStyle.NEON_ESCURO));
        eq("altura clamp", ButtonStyle.HEIGHT_MAX,
                ButtonStyle.clampHeight(999));
        ok("altura maior sobe celula",
                ButtonStyle.cellHeightDp(base, 100, 100, 140)
                        > base);
        ok("altura menor baixa celula",
                ButtonStyle.cellHeightDp(base, 100, 100, 80)
                        < base);
        eq("transparencia zero alfa cheio", 255,
                ButtonStyle.alphaForTransparency(0));
        ok("transparencia alta alfa leve sem sumir",
                ButtonStyle.alphaForTransparency(80) > 0
                        && ButtonStyle.alphaForTransparency(80)
                                < 80);
        eq("icone padrao igual", 64,
                ButtonStyle.iconDp(64, 100));
        ok("icone maior cresce",
                ButtonStyle.iconDp(64, 140) > 64);
        ok("icone menor encolhe",
                ButtonStyle.iconDp(64, 60) < 64);
        System.out.println("ButtonStyleTest ok (" + checks + ")");
    }
}
