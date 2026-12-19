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

        System.out.println("GridScrollRestoreTest ok");
    }
}
