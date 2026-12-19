package com.victor.victorcria;

/** Restauração de posição das grades: notify antes do layout
 *  apagava a posição agendada e a lista voltava ao início. */
public final class GridScrollRestoreTest {
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FALHOU: " + name);
    }

    public static void main(String[] args) {
        // grade recém-criada, sem altura: não notificar (apagaria
        // a posição de restauração agendada pelo registerGrid)
        check(!GridScrollRestore.shouldNotifyAdapter(0),
                "sem altura não notifica");
        check(!GridScrollRestore.shouldNotifyAdapter(-1),
                "altura inválida não notifica");
        // grade já desenhada (busca/ordenação ao vivo): notifica
        check(GridScrollRestore.shouldNotifyAdapter(1),
                "com altura notifica");
        check(GridScrollRestore.shouldNotifyAdapter(1800),
                "grade cheia notifica");

        // nasceu no topo com posição salva: forçar a ida
        check(GridScrollRestore.needsForcedScroll(0, 6),
                "topo com posição salva força");
        // restaurou certo: não força
        check(!GridScrollRestore.needsForcedScroll(6, 6),
                "na posição não força");
        // sem posição salva: não força
        check(!GridScrollRestore.needsForcedScroll(0, 0),
                "sem posição não força");
        check(!GridScrollRestore.needsForcedScroll(0, -1),
                "posição inválida não força");
        // perto do fim, primeiro visível menor que o salvo por
        // clamp do conteúdo: não é a falha, não força
        check(!GridScrollRestore.needsForcedScroll(3, 6),
                "clamp de fim de lista não força");

        check(GridScrollRestore.MAX_ATTEMPTS >= 8, "tentativas suficientes");
        check(GridScrollRestore.attemptDelayMs(1) < GridScrollRestore.attemptDelayMs(9),
                "espera cresce entre tentativas");
        check(GridScrollRestore.anchorSettled(6, 5, 8), "âncora visível assenta");
        check(!GridScrollRestore.anchorSettled(6, 0, 3), "âncora fora não assenta");
        check(!GridScrollRestore.anchorSettled(-1, 0, 3), "sem âncora não assenta");
        // posição exata: deslocamento salvo manda, âncora corrige
        // só o deslocamento da lista desde o clique
        check(GridScrollRestore.exactRestorePos(6, 6, 6) == 6,
                "lista igual restaura o índice exato");
        check(GridScrollRestore.exactRestorePos(6, 8, 6) == 8,
                "itens inseridos antes deslocam o retorno");
        check(GridScrollRestore.exactRestorePos(6, -1, 6) == 6,
                "sem âncora vale o índice salvo");
        check(GridScrollRestore.exactRestorePos(-1, 4, -1) == 4,
                "sem posição salva vale a âncora");
        check(GridScrollRestore.exactSettled(6, -40, 6, -40, 2),
                "mesmo item e mesmo pixel assenta");
        check(GridScrollRestore.exactSettled(6, -39, 6, -40, 2),
                "tolerância de arredondamento assenta");
        check(!GridScrollRestore.exactSettled(0, 8, 6, -40, 2),
                "quadro no topo nunca assenta");
        check(!GridScrollRestore.exactSettled(6, 8, 6, -40, 2),
                "item certo com deslocamento errado não assenta");
        System.out.println("GridScrollRestoreTest ok");
    }
}
