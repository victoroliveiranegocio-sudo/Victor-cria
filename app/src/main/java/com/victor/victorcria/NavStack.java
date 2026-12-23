package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Pilha de navegação do app inteiro: todo retrocesso retorna
 *  para o acesso anterior, um nível por vez — nunca pula direto
 *  ao conteúdo nem fecha. Cada entrada é uma tela (aba, pasta
 *  aberta, prancheta aberta, lixeira, tópico de cores) guardada
 *  por identidade (ids), para restaurar exatamente onde estava
 *  mesmo se os objetos forem recriados. Camadas internas
 *  (submenu/menu/escolha, diálogo, visualizador, leitor, site,
 *  seleção/reorganizar) são tratadas antes desta pilha no
 *  handleBack; aqui só mora o caminho entre telas.
 *  Lógica pura, testável sem Android. */
final class NavStack {
    static final int MAX_DEPTH = 40;

    static final class Entry {
        final int tab;
        final String topicId;
        final String boardId;
        final boolean boardOpen;
        final boolean trashOpen;
        final int colorsTopic;

        Entry(int tab, String topicId, String boardId,
              boolean boardOpen, boolean trashOpen, int colorsTopic) {
            this.tab = tab;
            this.topicId = topicId;
            this.boardId = boardId;
            this.boardOpen = boardOpen;
            this.trashOpen = trashOpen;
            this.colorsTopic = colorsTopic;
        }

        /** Identidade da tela: overlays (visualizador/leitor/site)
         *  e modos (seleção/reorganizar/tela cheia) não entram —
         *  abrir/fechar camada interna não empilha tela nova. */
        String key() {
            return tab + "|" + topicId + "|" + boardId + "|"
                    + boardOpen + "|" + trashOpen + "|" + colorsTopic;
        }

        /** Acesso anterior foi o menu de navegação em tela cheia:
         *  voltar da aba escolhida retorna ao menu, um nível. */
        boolean isMenu() { return tab < 0; }

        boolean sameScreen(Entry other) {
            return other != null && key().equals(other.key());
        }
    }

    private final List<Entry> stack = new ArrayList<>();

    int depth() { return stack.size(); }
    boolean isEmpty() { return stack.isEmpty(); }

    Entry peek() {
        return stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }

    /** Empilha o acesso anterior ao avançar para outra tela.
     *  Não empilha a mesma tela duas vezes seguidas nem a tela
     *  para a qual se está indo; teto descarta o mais antigo. */
    boolean push(Entry previous, Entry next) {
        if (previous == null || previous.sameScreen(next)) return false;
        Entry top = peek();
        if (top != null && top.sameScreen(previous)) return false;
        stack.add(previous);
        while (stack.size() > MAX_DEPTH) stack.remove(0);
        return true;
    }

    /** Um nível de retrocesso: devolve o acesso anterior ou
     *  null quando já está na raiz (aí sim confirma sair). */
    Entry pop() {
        if (stack.isEmpty()) return null;
        return stack.remove(stack.size() - 1);
    }

    /** Descarta entradas iguais à tela atual (ex.: voltar por
     *  caminho hierárquico já caiu nela) para o próximo voltar
     *  não consumir um aperto à toa na mesma tela. */
    void dropSameAs(Entry current) {
        while (!stack.isEmpty() && peek().sameScreen(current)) {
            stack.remove(stack.size() - 1);
        }
    }

    void clear() { stack.clear(); }

    /** Cair no menu-base (escolher aba nele): a pilha inteira é
     *  reescrita para [menu] — nada inalcançável enterrado embaixo
     *  (voltar da aba = menu-base, um nível, sempre). */
    void resetToMenuBase() {
        stack.clear();
        stack.add(new Entry(-1, null, null, false, false, 0));
    }

    /** Tela inicial como raiz (capa/perfil + últimos acessos +
     *  ícones no rodapé): escolher aba na barra reescreve a
     *  pilha para [início] — voltar da aba retorna à tela
     *  inicial, um nível, e só dela o voltar pede sair. */
    void resetToHome(int homeTab) {
        stack.clear();
        stack.add(new Entry(homeTab, null, null, false, false, 0));
    }

    /** Retrocesso hierárquico (botão ‹ interno): a tela de origem
     *  NÃO entra na pilha (era o ping-pong pasta↔lista); entradas
     *  iguais ao pai são descartadas e o próximo voltar segue
     *  para o acesso anterior ao pai. Devolve a profundidade. */
    int hierarchicalBackTo(Entry parent) {
        dropSameAs(parent);
        return stack.size();
    }
}
