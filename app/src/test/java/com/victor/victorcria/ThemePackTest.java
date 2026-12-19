package com.victor.victorcria;

/** Validação do formato de tema/fonte instalável ("+ fontes"). */
public final class ThemePackTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        String valid = "{\"formato\":\"victor-cria-tema\",\"versao\":1,"
                + "\"nome\":\"Meu Tema\",\"descricao\":\"Teste\","
                + "\"forma\":1,\"icones\":4,\"fonte\":6,\"pastas\":3,"
                + "\"transicao\":1,\"fundo\":2,\"relogio\":true,"
                + "\"cores\":{\"fundo\":\"#101418\",\"superficie\":\"#1a2027\","
                + "\"destaque\":\"#7FD4E6\"}}";
        ThemePack.Parsed p = ThemePack.parse(valid);
        check(p != null, "pacote válido parseia");
        check("Meu Tema".equals(p.name) && p.shape == 1 && p.icon == 4
                && p.font == 6 && p.folder == 3 && p.transition == 1
                && p.backdrop == 2 && p.clock, "campos do pacote");
        check("#1A2027".equals(p.surface), "cor normalizada maiúscula");

        check(ThemePack.parse(null) == null, "null recusado");
        check(ThemePack.parse("{}") == null, "vazio recusado");
        check(ThemePack.parse(valid.replace("victor-cria-tema", "outro"))
                == null, "formato estranho recusado");
        check(ThemePack.parse(valid.replace("\"versao\":1", "\"versao\":2"))
                == null, "versão futura recusada");
        check(ThemePack.parse(valid.replace("\"forma\":1", "\"forma\":9"))
                == null, "forma fora da faixa recusada");
        check(ThemePack.parse(valid.replace("\"fonte\":6", "\"fonte\":99"))
                == null, "fonte fora da faixa recusada");
        check(ThemePack.parse(valid.replace("#101418", "vermelho"))
                == null, "cor inválida recusada");
        check(ThemePack.parse(valid.replace("#101418", "#10141"))
                == null, "cor curta recusada");
        check(ThemePack.parse(valid.replace("\"nome\":\"Meu Tema\"",
                "\"nome\":\"\"")) == null, "nome vazio recusado");
        String huge = valid + " ".repeat(70_000);
        check(ThemePack.parse(huge) == null, "JSON gigante recusado");

        check(ThemePack.isFontMagic(new byte[]{0, 1, 0, 0}), "magic TTF");
        check(ThemePack.isFontMagic("OTTO".getBytes()), "magic OTF");
        check(ThemePack.isFontMagic("ttcf".getBytes()), "magic TTC");
        check(!ThemePack.isFontMagic("PK\u0003\u0004".getBytes()),
                "ZIP não é fonte");
        check(!ThemePack.isFontMagic(new byte[]{1, 2}), "curto não é fonte");
        check(!ThemePack.isFontMagic(null), "null não é fonte");

        check(ThemePack.isThemeZipEntry("tema.json"), "zip tema.json");
        check(ThemePack.isThemeZipEntry("fonte.ttf"), "zip fonte.ttf");
        check(ThemePack.isThemeZipEntry("fonte.otf"), "zip fonte.otf");
        check(!ThemePack.isThemeZipEntry("../tema.json"), "zip-slip recusado");
        check(!ThemePack.isThemeZipEntry("pasta/tema.json"), "subpasta recusada");
        check(!ThemePack.isThemeZipEntry("script.sh"), "executável recusado");
        check(!ThemePack.isThemeZipEntry("fonte.exe"), "exe recusado");

        check("Minha Fonte".equals(
                ThemePack.nameFromFileName("Minha-Fonte_700.ttf")),
                "nome do arquivo limpo");
        check("Inter".equals(ThemePack.nameFromFileName(
                "/Download/Inter-Regular.otf")), "nome sem caminho/peso");
        check(ThemePack.cleanName("a/b\\c", 40).equals("a b c"),
                "nome sem caminho");
        check(ThemePack.cleanName("   ", 40) == null, "nome branco recusado");

        String id = ThemePack.makeId("Minha Fonte!", "abcdef0123456789");
        check("minha-fonte-abcdef01".equals(id), "id estável");
        check(ThemePack.isSafeId(id), "id seguro");
        check(!ThemePack.isSafeId("../etc"), "id travessia recusado");
        check(!ThemePack.isSafeId(""), "id vazio recusado");
        check(!ThemePack.isSafeId(null), "id null recusado");

        System.out.println("ThemePackTest ok (" + checks + " checagens)");
    }
}
