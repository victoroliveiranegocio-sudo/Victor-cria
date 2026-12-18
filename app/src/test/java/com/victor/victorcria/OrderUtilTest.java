package com.victor.victorcria;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class OrderUtilTest {
    public static void main(String[] args) {
        List<String> list = new ArrayList<>(Arrays.asList("a", "b", "c"));
        check(OrderUtil.move(list, 0, 2) == 2
                && list.equals(Arrays.asList("b", "c", "a")), "mover para o fim");
        check(OrderUtil.move(list, 2, 0) == 0
                && list.equals(Arrays.asList("a", "b", "c")), "mover para o início");
        check(OrderUtil.move(list, 1, 1) == -1, "mesma posição não move");
        check(OrderUtil.move(list, -1, 0) == -1, "índice inválido");
        check(OrderUtil.move(null, 0, 0) == -1, "lista nula");
        check(OrderUtil.normalizeFolderSortMode(2) == 2, "modo válido");
        check(OrderUtil.normalizeFolderSortMode(99) == 0, "modo inválido vira recente");
        System.out.println("OrderUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
