package com.victor.victorcria;

/** Auditoria navegação+mídia: lógica pura dos achados corrigidos
 *  (pilha um nível, voltar segurado, chaves com mtime, tela cheia
 *  um modo por voltar, pinça com 3º dedo, pop-up preso na tela).
 *  JVM pura: compilar com NavStack, BackGuard, MenuNavigation,
 *  Motion e este arquivo. */
public final class AuditNavMediaTest {
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FALHOU: " + name);
    }

    private static NavStack.Entry screen(int tab, String topic) {
        return new NavStack.Entry(tab, topic, null, false, false, 0);
    }

    public static void main(String[] args) {
        // NAV1: ‹ hierárquico não empilha a origem (sem ping-pong)
        NavStack stack = new NavStack();
        NavStack.Entry menu = new NavStack.Entry(-1, null, null,
                false, false, 0);
        NavStack.Entry folders = screen(1, null);
        NavStack.Entry folder = screen(1, "pasta1");
        stack.push(menu, folders);
        stack.push(folders, folder);
        check(stack.depth() == 2, "pilha menu+pastas");
        // ‹ da pasta para a lista: origem não entra, pai sai do topo
        check(stack.hierarchicalBackTo(folders) == 1,
                "hierarquico descarta o pai do topo");
        NavStack.Entry back = stack.pop();
        check(back != null && back.isMenu(),
                "voltar da lista vai ao menu, nao a pasta");
        check(stack.pop() == null, "raiz sem nivel extra");

        // NAV7: goTab reescreve a pilha para [menu-base]
        stack.push(folders, folder);
        stack.push(folder, screen(3, null));
        stack.resetToMenuBase();
        check(stack.depth() == 1, "goTab nao enterra pilha");
        check(stack.peek() != null && stack.peek().isMenu(),
                "voltar da aba = menu-base");
        stack.pop();
        check(stack.isEmpty(), "menu-base e a raiz");

        // NAV8: segurar voltar (repeat) nao desce 2 niveis
        BackGuard guard = new BackGuard();
        check(guard.onKeyDown(0), "primeiro DOWN aceito");
        check(!guard.onKeyDown(1), "repeat 1 ignorado");
        check(!guard.onKeyDown(5), "repeat 5 ignorado");
        check(BackGuard.isRepeat(2) && !BackGuard.isRepeat(0),
                "isRepeat");
        check(guard.onKeyUp(1000), "um voltar no UP");
        check(!guard.onSystemBack(1100),
                "duplicata do mesmo aperto ignorada");

        // NAV14: tela cheia, um modo por voltar; flag velha nao consome
        check(MenuNavigation.fullscreenBackTarget(
                true, true, true, true) == 2,
                "prancheta primeiro, um modo so");
        check(MenuNavigation.fullscreenBackTarget(
                true, false, true, true) == 1, "depois o app");
        check(MenuNavigation.fullscreenBackTarget(
                true, true, false, false) == 0,
                "pasta/lixeira: flag velha nao consome voltar");
        check(MenuNavigation.fullscreenBackTarget(
                false, false, true, true) == 0, "sem tela cheia");

        // MIDIA10: 3o dedo nao encerra a pinca
        check(!MenuNavigation.pinchShouldEnd(3, false),
                "dedo fora da pinca saindo nao encerra");
        check(!MenuNavigation.pinchShouldEnd(3, true),
                "rastreado saindo com 3: re-ancora, nao encerra");
        check(MenuNavigation.pinchShouldEnd(2, true),
                "rastreado saindo restando 1: encerra");
        check(!MenuNavigation.pinchShouldEnd(2, false),
                "nao rastreado nunca encerra");

        // MIDIA3: chave muda com mtime/tamanho (pos-Lightroom)
        String k1 = MenuNavigation.thumbKey("img1", 100L, 500L);
        check(!k1.equals(MenuNavigation.thumbKey("img1", 200L, 500L)),
                "mtime novo, chave nova");
        check(!k1.equals(MenuNavigation.thumbKey("img1", 100L, 900L)),
                "tamanho novo, chave nova");
        check(k1.startsWith("img1:"),
                "prefixo id: permite invalidar todas as versoes");
        String b1 = MenuNavigation.bookThumbKey("livro1", 10L, 5, 1L, 2L);
        check(b1.startsWith("book:livro1:"),
                "capa com prefixo invalidavel");
        check(!b1.equals(MenuNavigation.bookThumbKey(
                "livro1", 11L, 5, 1L, 2L)),
                "PDF trocado, capa nova");

        // NAV16: pop-up de notas preso na tela
        check(MenuNavigation.clampPopup(-50, 300) == 0, "clamp min");
        check(MenuNavigation.clampPopup(999, 300) == 300, "clamp max");
        check(MenuNavigation.clampPopup(120, 300) == 120, "clamp meio");
        check(MenuNavigation.clampPopup(120, -1) == 0,
                "sem espaco vai a origem");

        System.out.println("AuditNavMediaTest ok");
    }
}
