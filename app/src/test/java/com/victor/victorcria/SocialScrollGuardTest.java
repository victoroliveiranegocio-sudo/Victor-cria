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

        // reset do site ao abrir imagem nao apaga posicao salva
        is(!SocialScrollGuard.shouldRecordScroll(8000, 0, false),
                "reset programatico nao grava topo");
        is(!SocialScrollGuard.shouldRecordScroll(8000, 40, false),
                "quase topo programatico nao grava");
        is(SocialScrollGuard.shouldRecordScroll(8000, 0, true),
                "usuario rolando ao topo grava");
        is(SocialScrollGuard.shouldRecordScroll(8000, 5000, false),
                "rolagem funda grava");
        is(SocialScrollGuard.shouldRecordScroll(0, 0, false),
                "topo sem salva grava");
        is(SocialScrollGuard.shouldRecordScroll(30, 0, false),
                "perto do topo sem salva funda grava");

        // lembrar aba: pagina zerada nao sobrescreve conhecida
        eq(8000, SocialScrollGuard.effectiveRememberY(0, 8000),
                "lembrar preserva funda");
        eq(0, SocialScrollGuard.effectiveRememberY(0, 0),
                "lembrar topo real");
        eq(5000, SocialScrollGuard.effectiveRememberY(5000, 8000),
                "lembrar atual funda manda");

        // restaurar so puxa rumo a onde parou
        is(SocialScrollGuard.shouldRestore(0, 8000), "topo restaura");
        is(SocialScrollGuard.shouldRestore(3000, 8000),
                "clampado restaura de novo");
        is(!SocialScrollGuard.shouldRestore(7990, 8000),
                "ja no lugar nao restaura");
        is(!SocialScrollGuard.shouldRestore(9000, 8000),
                "mais fundo nao arranca pra cima");
        is(!SocialScrollGuard.shouldRestore(0, 30),
                "salva rasa nao restaura");

        // voltar/avancar SPA vs navegacao nova
        is(SocialScrollGuard.isHistoryTraversal(3, 4, 2, 4),
                "voltar SPA restaura");
        is(SocialScrollGuard.isHistoryTraversal(2, 4, 3, 4),
                "avancar SPA restaura");
        is(!SocialScrollGuard.isHistoryTraversal(2, 3, 3, 4),
                "push novo nao restaura");
        is(!SocialScrollGuard.isHistoryTraversal(3, 4, 3, 4),
                "replaceState nao restaura");
        is(!SocialScrollGuard.isHistoryTraversal(-1, 0, 0, 1),
                "primeira pagina nao restaura");
        is(!SocialScrollGuard.isHistoryTraversal(3, 5, 3, 4),
                "push truncando nao restaura");

        System.out.println("SocialScrollGuardTest ok");
    }
}
