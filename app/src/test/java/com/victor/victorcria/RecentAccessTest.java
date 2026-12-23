package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Últimos acessos da tela inicial: limite de 4, sem duplicar,
 *  reacessar move para a frente, Perfil (casa) não entra e a
 *  serialização sobrevive a lixo. */
public final class RecentAccessTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    private static RecentAccess.Entry e(String kind, String id) {
        return new RecentAccess.Entry(kind, id, "");
    }

    public static void main(String[] args) {
        List<RecentAccess.Entry> list = new ArrayList<>();
        list = RecentAccess.record(list, e(RecentAccess.TAB, "1"), 6);
        list = RecentAccess.record(list, e(RecentAccess.FOLDER, "f1"), 6);
        list = RecentAccess.record(list,
                new RecentAccess.Entry(RecentAccess.IMAGE, "f1", "i1"), 6);
        list = RecentAccess.record(list, e(RecentAccess.BOOK, "b1"), 6);
        ok(list.size() == 4, "quatro acessos guardados");
        ok(list.get(0).kind.equals(RecentAccess.BOOK),
                "mais recente na frente");
        // quinto acesso descarta o mais antigo (limite de 4)
        list = RecentAccess.record(list, e(RecentAccess.BOARD, "p1"), 6);
        ok(list.size() == 4, "limite de 4 mantido");
        ok(!list.get(3).id.equals("1"), "mais antigo descartado");
        // reacessar move para a frente sem duplicar
        list = RecentAccess.record(list, e(RecentAccess.FOLDER, "f1"), 6);
        ok(list.size() == 4, "sem duplicar ao reacessar");
        ok(list.get(0).kind.equals(RecentAccess.FOLDER),
                "reacesso vai para a frente");
        int folders = 0;
        for (RecentAccess.Entry entry : list) {
            if (entry.kind.equals(RecentAccess.FOLDER)) folders++;
        }
        ok(folders == 1, "pasta aparece uma vez só");
        // Perfil é a casa dos recentes: não entra na lista
        List<RecentAccess.Entry> same = RecentAccess.record(
                list, e(RecentAccess.TAB, "6"), 6);
        ok(same.size() == 4
                && same.get(0).kind.equals(RecentAccess.FOLDER),
                "aba inicial não vira recente");
        // entrada inválida não mexe na lista
        ok(RecentAccess.record(list, null, 6).size() == 4,
                "nulo ignorado");
        ok(RecentAccess.record(list, e("", ""), 6).size() == 4,
                "vazio ignorado");
        // ida e volta da serialização, com extra preservado
        String raw = RecentAccess.encode(list);
        List<RecentAccess.Entry> back = RecentAccess.decode(raw);
        ok(back.size() == list.size(), "decode mantém o tamanho");
        ok(back.get(0).key().equals(list.get(0).key()),
                "decode mantém a ordem");
        List<RecentAccess.Entry> img = RecentAccess.decode(
                "imagem\tf9\ti9\nlixo\naba\t3\t\n\npdf\tb2\t");
        ok(img.size() == 3, "linhas de lixo ignoradas");
        ok(img.get(0).extra.equals("i9"), "extra preservado");
        ok(RecentAccess.decode(null).isEmpty(), "nulo vira vazio");
        ok(RecentAccess.decode("").isEmpty(), "vazio vira vazio");
        // decode também respeita o teto e remove duplicados
        List<RecentAccess.Entry> many = RecentAccess.decode(
                "aba\t0\t\naba\t1\t\naba\t2\t\naba\t3\t\naba\t4\t\naba\t0\t");
        ok(many.size() == 4, "decode corta em 4");
        System.out.println("RecentAccessTest: " + checks + " checagens ok");
    }
}
