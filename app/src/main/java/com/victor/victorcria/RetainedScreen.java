package com.victor.victorcria;

import android.view.View;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** Tela viva retida em memória: a vista NÃO é destruída ao abrir
 *  pasta/imagem/livro nem ao trocar de aba. Voltar só revela a
 *  mesma vista, com rolagem e estado intactos — sem reconstruir,
 *  sem grade invisível, sem restauração agendada, sem atraso.
 *  A assinatura cobre tema/fonte/cores/acessibilidade/largura e o
 *  estado estrutural: se mudou, a tela é reconstruída (e a nova
 *  versão passa a ser retida). Dados que mudam sem mudar a forma
 *  da tela (contagens, listas, seleção) NÃO entram na assinatura:
 *  o refresh ao revelar atualiza no lugar, sem reconstruir nem
 *  perder rolagem/estado — e só trabalha se o carimbo de dados
 *  da tela mudou desde a montagem/último refresh. */
final class RetainedScreen {
    final View root;
    final String signature;
    final GridView grid;
    final BaseAdapter adapter;
    final TextView empty;
    final ScrollView scroll;
    /** Atualiza dados no lugar ao revelar (contagens, lista). */
    final Runnable refresh;
    /** Ao esconder/despejar: solta foco/teclado e para timers da
     *  tela, para nada vazar nem duplicar com a tela oculta. */
    final Runnable onHide;

    RetainedScreen(View root, String signature, GridView grid,
            BaseAdapter adapter, TextView empty, ScrollView scroll,
            Runnable refresh) {
        this(root, signature, grid, adapter, empty, scroll, refresh, null);
    }

    RetainedScreen(View root, String signature, GridView grid,
            BaseAdapter adapter, TextView empty, ScrollView scroll,
            Runnable refresh, Runnable onHide) {
        this.root = root;
        this.signature = signature;
        this.grid = grid;
        this.adapter = adapter;
        this.empty = empty;
        this.scroll = scroll;
        this.refresh = refresh;
        this.onHide = onHide;
    }

    boolean reusableFor(String sig) {
        return sig != null && sig.equals(signature);
    }

    void runOnHide() {
        if (onHide != null) {
            try { onHide.run(); } catch (Exception ignored) { }
        }
    }

    // ---- lógica pura (testável sem Android) ----

    /** Abas fixas retidas: nunca despejadas pelo teto LRU (só por
     *  pressão de memória, via dropRetainedScreens). Pasta aberta
     *  ("pasta:<id>") é despejável: teto limita quantas ficam. */
    static boolean isProtectedKey(String key) {
        return "pastas".equals(key) || "imagens".equals(key)
                || "livros".equals(key) || "perfil".equals(key)
                || "aulas".equals(key) || "cores".equals(key);
    }

    /** Chave a despejar para caber no teto: a menos recente que
     *  não é a atual nem aba fixa; null se nada pode sair. */
    static String evictionCandidate(List<String> lruKeys,
            String currentKey, int max) {
        if (lruKeys == null || lruKeys.size() <= max) return null;
        for (String k : lruKeys) {
            if (k != null && !k.equals(currentKey) && !isProtectedKey(k)) {
                return k;
            }
        }
        return null;
    }

    /** Carimbo de dados sem colisão de fronteira: cada parte vai
     *  com o tamanho na frente ("ab"+"c" != "a"+"bc"). */
    static String stampOf(String... parts) {
        StringBuilder sb = new StringBuilder();
        if (parts != null) {
            for (String p : parts) {
                String s = p == null ? "" : p;
                sb.append(s.length()).append(':').append(s).append('|');
            }
        }
        return sb.toString();
    }
}
