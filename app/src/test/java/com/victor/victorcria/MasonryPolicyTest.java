package com.victor.victorcria;

public final class MasonryPolicyTest {
    public static void main(String[] args) {
        // proporcao real preservada dentro dos limites
        eq(500, MasonryPolicy.cellHeight(500, 1000, 1000));
        eq(750, MasonryPolicy.cellHeight(500, 1000, 1500));
        // panorama nao vira tira, retrato extremo nao domina
        eq(310, MasonryPolicy.cellHeight(500, 3000, 500));
        eq(925, MasonryPolicy.cellHeight(500, 500, 3000));
        // sem dimensoes conhecidas: quadrado ate o backfill
        eq(500, MasonryPolicy.cellHeight(500, 0, 0));
        // coluna mais curta, empate a esquerda
        eq(0, MasonryPolicy.nextColumn(new int[]{100, 100}));
        eq(1, MasonryPolicy.nextColumn(new int[]{300, 100}));
        eq(0, MasonryPolicy.nextColumn(new int[]{100, 300}));
        // lotes da rolagem infinita
        eq(48, MasonryPolicy.batchEnd(0, 500));
        eq(500, MasonryPolicy.batchEnd(480, 500));
        if (!MasonryPolicy.nearBottom(900, 800, 2000, 400)) fail("perto do fim");
        if (MasonryPolicy.nearBottom(0, 800, 5000, 400)) fail("longe do fim");
        System.out.println("MasonryPolicyTest ok");
    }

    private static void eq(int want, int got) {
        if (want != got) fail(want + " != " + got);
    }

    private static void fail(String msg) {
        throw new AssertionError(msg);
    }
}
