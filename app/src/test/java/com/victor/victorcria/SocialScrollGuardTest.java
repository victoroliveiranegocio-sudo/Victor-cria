package com.victor.victorcria;

/** Testes JVM puros do congelamento de rolagem do site. */
public final class SocialScrollGuardTest {
    private static void eq(int expected, int actual, String name) {
        if (expected != actual) {
            throw new AssertionError(name + ": esperado " + expected
                    + ", veio " + actual);
        }
    }

    private static void is(boolean cond, String name) {
        if (!cond) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // captura: posição atual manda
        eq(3200, SocialScrollGuard.captureKeepY(3200, 1000), "atual manda");
        // site zerou entre o toque e a janela: vale a salva
        eq(3200, SocialScrollGuard.captureKeepY(0, 3200), "zerada usa salva");
        eq(3200, SocialScrollGuard.captureKeepY(12, 3200), "quase topo usa salva");
        // topo de verdade, sem salva maior: fica no topo
        eq(0, SocialScrollGuard.captureKeepY(0, 0), "topo sem salva");
        eq(30, SocialScrollGuard.captureKeepY(30, 10), "perto do topo sem salva maior");
        eq(0, SocialScrollGuard.captureKeepY(-5, 0), "negativo vira zero");

        // correção só com desvio real e alvo válido
        is(SocialScrollGuard.shouldCorrect(0, 3200), "topo corrige");
        is(SocialScrollGuard.shouldCorrect(3100, 3200), "desvio corrige");
        is(!SocialScrollGuard.shouldCorrect(3199, 3200), "tolerância não corrige");
        is(!SocialScrollGuard.shouldCorrect(0, 0), "sem alvo não corrige");

        // revelar só assentado
        is(SocialScrollGuard.settled(3200, 3200), "exato assenta");
        is(SocialScrollGuard.settled(3170, 3200), "perto assenta");
        is(!SocialScrollGuard.settled(0, 3200), "topo não assenta");
        is(SocialScrollGuard.settled(0, 0), "topo alvo assenta");

        System.out.println("SocialScrollGuardTest ok");
    }
}
