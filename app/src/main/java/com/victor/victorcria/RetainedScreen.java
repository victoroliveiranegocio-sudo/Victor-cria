package com.victor.victorcria;

import android.view.View;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ScrollView;
import android.widget.TextView;

/** Tela viva retida em memória: a vista NÃO é destruída ao abrir
 *  pasta/imagem/livro nem ao trocar de aba. Voltar só revela a
 *  mesma vista, com rolagem e estado intactos — sem reconstruir,
 *  sem grade invisível, sem restauração agendada, sem atraso.
 *  A assinatura cobre tema/aparência/estado estrutural: se mudou,
 *  a tela é reconstruída (e a nova versão passa a ser retida). */
final class RetainedScreen {
    final View root;
    final String signature;
    final GridView grid;
    final BaseAdapter adapter;
    final TextView empty;
    final ScrollView scroll;
    /** Atualiza dados no lugar ao revelar (contagens, lista). */
    final Runnable refresh;

    RetainedScreen(View root, String signature, GridView grid,
            BaseAdapter adapter, TextView empty, ScrollView scroll,
            Runnable refresh) {
        this.root = root;
        this.signature = signature;
        this.grid = grid;
        this.adapter = adapter;
        this.empty = empty;
        this.scroll = scroll;
        this.refresh = refresh;
    }

    boolean reusableFor(String sig) {
        return sig != null && sig.equals(signature);
    }
}
