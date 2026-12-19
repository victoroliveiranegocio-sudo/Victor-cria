package com.victor.victorcria;

import java.util.Arrays;
import java.util.Collections;

/** Telas vivas retidas (Perfil/Aulas/Cores incluídas): carimbo de
 *  dados sem colisão e despejo LRU que nunca tira aba fixa nem a
 *  tela atual — memória limitada sem perder o retorno. */
public final class RetainedScreenTest {
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FALHOU: " + name);
    }

    public static void main(String[] args) {
        // carimbo: fronteiras não colidem, null vira vazio
        check(!RetainedScreen.stampOf("ab", "c")
                .equals(RetainedScreen.stampOf("a", "bc")),
                "carimbo sem colisão de fronteira");
        check(RetainedScreen.stampOf("a", null)
                .equals(RetainedScreen.stampOf("a", "")),
                "null e vazio no carimbo");
        check(!RetainedScreen.stampOf("perfil", "1")
                .equals(RetainedScreen.stampOf("perfil", "2")),
                "dado mudou, carimbo muda");
        check(RetainedScreen.stampOf("x", "y")
                .equals(RetainedScreen.stampOf("x", "y")),
                "mesmo dado, mesmo carimbo");

        // abas fixas protegidas, pasta aberta despejável
        for (String k : new String[]{"pastas", "imagens", "livros",
                "perfil", "aulas", "cores"}) {
            check(RetainedScreen.isProtectedKey(k), "protegida: " + k);
        }
        check(!RetainedScreen.isProtectedKey("pasta:abc"),
                "pasta aberta despejável");
        check(!RetainedScreen.isProtectedKey(null), "null não protegido");

        // despejo: abaixo do teto nada sai
        check(RetainedScreen.evictionCandidate(
                Arrays.asList("perfil", "aulas", "cores"), "cores", 10) == null,
                "abaixo do teto não despeja");
        check(RetainedScreen.evictionCandidate(
                Collections.emptyList(), null, 10) == null,
                "vazio não despeja");
        // acima do teto: sai a pasta menos recente, nunca aba fixa
        check("pasta:1".equals(RetainedScreen.evictionCandidate(
                Arrays.asList("perfil", "pasta:1", "aulas", "pasta:2",
                        "cores", "pastas", "imagens", "livros",
                        "pasta:3", "pasta:4", "pasta:5"),
                "pasta:5", 10)),
                "despeja pasta menos recente");
        // atual nunca sai, mesmo sendo a menos recente
        check("pasta:2".equals(RetainedScreen.evictionCandidate(
                Arrays.asList("pasta:1", "pasta:2", "perfil"),
                "pasta:1", 2)),
                "tela atual nunca despeja");
        // só protegidas acima do teto: nada sai (pressão de memória
        // é quem solta, via dropRetainedScreens)
        check(RetainedScreen.evictionCandidate(
                Arrays.asList("perfil", "aulas", "cores"), "cores", 2) == null,
                "só protegidas não despeja");
        System.out.println("RetainedScreenTest ok");
    }
}
