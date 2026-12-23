package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Últimos caminhos acessados, mostrados na tela inicial
 *  (capa + foto de perfil) logo abaixo do perfil: outras abas,
 *  pasta, imagem, PDF, prancheta, cores e site. Limite de 4,
 *  sem duplicar — acessar de novo move para a frente. Só a
 *  identidade do caminho é guardada (tipo + ids); título e
 *  miniatura são resolvidos na hora a partir dos dados atuais,
 *  então renomear/apagar nunca mostra fantasma. Lógica pura,
 *  testável sem Android. */
final class RecentAccess {
    private RecentAccess() { }

    static final int MAX = 4;

    static final String TAB = "aba";
    static final String FOLDER = "pasta";
    static final String IMAGE = "imagem";
    static final String BOOK = "pdf";
    static final String BOARD = "prancheta";
    static final String COLORS = "cores";
    static final String SITE = "site";

    /** Uma entrada: tipo + id principal + id extra (ex.: imagem
     *  guarda pasta e imagem; aba/cores guardam o índice). */
    static final class Entry {
        final String kind;
        final String id;
        final String extra;

        Entry(String kind, String id, String extra) {
            this.kind = kind == null ? "" : kind;
            this.id = id == null ? "" : id;
            this.extra = extra == null ? "" : extra;
        }

        String key() { return kind + "|" + id + "|" + extra; }

        boolean valid() {
            return !kind.isEmpty() && !id.isEmpty();
        }
    }

    /** Registra um acesso na frente da lista: duplicado sai da
     *  posição antiga, teto de 4 descarta o mais antigo. A tela
     *  inicial (Perfil) não entra — ela é a casa dos recentes. */
    static List<Entry> record(List<Entry> current, Entry next,
                              int homeTab) {
        List<Entry> out = new ArrayList<>();
        if (next == null || !next.valid()) {
            if (current != null) out.addAll(current);
            return trim(out);
        }
        if (TAB.equals(next.kind)
                && String.valueOf(homeTab).equals(next.id)) {
            if (current != null) out.addAll(current);
            return trim(out);
        }
        out.add(next);
        if (current != null) {
            for (Entry e : current) {
                if (e != null && e.valid()
                        && !e.key().equals(next.key())) {
                    out.add(e);
                }
            }
        }
        return trim(out);
    }

    private static List<Entry> trim(List<Entry> list) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : list) {
            if (e == null || !e.valid()) continue;
            boolean dup = false;
            for (Entry kept : out) {
                if (kept.key().equals(e.key())) { dup = true; break; }
            }
            if (!dup) out.add(e);
            if (out.size() >= MAX) break;
        }
        return out;
    }

    /** Serialização simples para SharedPreferences: uma entrada
     *  por linha, campos separados por tabulação (ids do app
     *  nunca contêm tabulação nem quebra de linha). */
    static String encode(List<Entry> list) {
        StringBuilder sb = new StringBuilder();
        if (list != null) {
            for (Entry e : trim(list)) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(e.kind).append('\t')
                        .append(e.id).append('\t').append(e.extra);
            }
        }
        return sb.toString();
    }

    static List<Entry> decode(String raw) {
        List<Entry> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t", -1);
            if (parts.length >= 2) {
                out.add(new Entry(parts[0], parts[1],
                        parts.length > 2 ? parts[2] : ""));
            }
        }
        return trim(out);
    }
}
