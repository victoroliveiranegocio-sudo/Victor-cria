package com.victor.victorcria;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Camadas da prancheta: frente/trás e uma camada por vez,
 *  sem perder nem duplicar imagem e sem mexer no resto. */
public final class BoardLayersTest {
    private static int checks;

    private static void ok(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        List<String> items = new ArrayList<>(Arrays.asList("a", "b", "c", "d"));

        ok(BoardLayers.bringToFront(items, "b"), "trazer p/ frente muda");
        ok(items.equals(Arrays.asList("a", "c", "d", "b")), "b na frente de todas");
        ok(!BoardLayers.bringToFront(items, "b"), "ja na frente nao muda");
        ok(items.equals(Arrays.asList("a", "c", "d", "b")), "ordem intacta");

        ok(BoardLayers.sendToBack(items, "d"), "jogar p/ tras muda");
        ok(items.equals(Arrays.asList("d", "a", "c", "b")), "d atras de todas");
        ok(!BoardLayers.sendToBack(items, "d"), "ja atras nao muda");

        ok(BoardLayers.moveForward(items, "a"), "avancar uma camada");
        ok(items.equals(Arrays.asList("d", "c", "a", "b")), "a trocou com a da frente");
        ok(!BoardLayers.moveForward(items, "b"), "frente nao avanca mais");

        ok(BoardLayers.moveBackward(items, "a"), "recuar uma camada");
        ok(items.equals(Arrays.asList("d", "a", "c", "b")), "a trocou com a de tras");
        ok(!BoardLayers.moveBackward(items, "d"), "tras nao recua mais");

        ok(!BoardLayers.bringToFront(items, "x"), "item fora da lista nao entra");
        ok(!BoardLayers.sendToBack(null, "a"), "lista nula segura");
        ok(items.size() == 4, "nenhuma imagem perdida/duplicada");

        List<String> single = new ArrayList<>(Arrays.asList("a"));
        ok(!BoardLayers.bringToFront(single, "a"), "unica imagem ja e a frente");
        ok(!BoardLayers.sendToBack(single, "a"), "unica imagem ja e o tras");

        System.out.println("BoardLayersTest ok (" + checks + " checagens)");
    }
}
