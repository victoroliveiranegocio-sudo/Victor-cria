package com.victor.victorcria;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Guarda das fontes livres embutidas na loja de temas (JVM pura,
 * rodar da raiz do repositório): arquivos e licenças presentes,
 * tamanho total razoável, valores antigos da dimensão Fonte
 * intactos e os novos (6..9) ligados em Appearance + ThemeStore.
 */
public final class EmbeddedFontsTest {
    private static final String[][] FONTS = {
        {"manrope.ttf", "OFL-manrope.txt", "FONT_MANROPE = 6", "Manrope (embutida)"},
        {"lora.ttf", "OFL-lora.txt", "FONT_LORA = 7", "Lora serifada (embutida)"},
        {"jetbrains-mono.ttf", "OFL-jetbrains-mono.txt", "FONT_JETBRAINS = 8",
                "JetBrains Mono (embutida)"},
        {"caveat.ttf", "OFL-caveat.txt", "FONT_CAVEAT = 9", "Caveat manuscrita (embutida)"},
    };

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        File fontsDir = new File(root, "app/src/main/assets/fonts");
        String appearance = read(new File(root,
                "app/src/main/java/com/victor/victorcria/Appearance.java"));
        String store = read(new File(root,
                "app/src/main/java/com/victor/victorcria/ThemeStore.java"));
        String creditos = read(new File(root, "FONTES-LICENCAS.md"));

        long total = 0;
        for (String[] f : FONTS) {
            File ttf = new File(fontsDir, f[0]);
            check(ttf.isFile() && ttf.length() > 10_000, "fonte presente: " + f[0]);
            byte[] head = Files.readAllBytes(ttf.toPath());
            check(head.length > 4 && head[0] == 0 && head[1] == 1
                    && head[2] == 0 && head[3] == 0, "TTF válido: " + f[0]);
            check(new String(head, StandardCharsets.ISO_8859_1).contains("fvar"),
                    "fonte variável (wght): " + f[0]);
            total += ttf.length();
            String ofl = read(new File(fontsDir, f[1]));
            check(ofl.contains("SIL Open Font License, Version 1.1"),
                    "licença OFL junto: " + f[1]);
            check(appearance.contains(f[2]), "constante nova: " + f[2]);
            check(appearance.contains("\"fonts/" + f[0] + "\""),
                    "asset ligado: " + f[0]);
            check(store.contains(f[3]), "opção na loja: " + f[3]);
            check(creditos.contains(f[0]), "crédito em FONTES-LICENCAS.md: " + f[0]);
        }
        check(total < 2_000_000L, "total das fontes < 2 MB (" + total + " bytes)");

        // valores antigos intactos: quem tinha 0..5 não muda de fonte
        String[] antigos = {"FONT_SYSTEM = 0", "FONT_SERIF = 1", "FONT_MONO = 2",
                "FONT_CASUAL = 3", "FONT_CURSIVE = 4", "FONT_CONDENSED = 5"};
        for (String a : antigos) check(appearance.contains(a), "valor antigo: " + a);
        check(store.contains("\"Fonte\", \"Sistema\", \"Serifada\", \"Monoespaçada\", "
                + "\"Casual\", \"Cursiva\", \"Condensada\""),
                "ordem antiga da dimensão Fonte intacta");
        check(appearance.contains("0, FONT_MAX)"), "clamp da fonte cobre os novos valores");
        check(!appearance.contains("clamp(value, 0, 5)") && !appearance.contains(", 0, 5);"),
                "nenhum clamp antigo limitando a fonte a 5");
        check(appearance.contains("createFromAsset") && appearance.contains("embeddedCache"),
                "carregamento de assets com cache");
        check(appearance.contains("'wght' 700") && appearance.contains("'wght' 400"),
                "pesos normal/negrito da fonte variável");
        System.out.println("EmbeddedFontsTest: todos passaram");
    }

    private static String read(File f) throws Exception {
        check(f.isFile(), "arquivo existe: " + f.getPath());
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
