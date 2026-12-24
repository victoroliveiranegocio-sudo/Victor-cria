package com.victor.victorcria;

/** Conjuntos cartoon padrao do app: as quatro paletas Sky
 *  Gradients escolhidas (15, 04, 03, 10), desenho proprio por
 *  funcao, asset embutido por conjunto. JVM pura. */
public final class CartoonIconSetsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        check(CartoonIconSets.COUNT == 4, "quatro conjuntos cartoon");
        check(CartoonIconSets.VERSION >= 1,
                "desenho novo substitui o pacote antigo");
        String[] ids = {"cartoon-ultravioleta",
                "cartoon-rosa-incandescente", "cartoon-coral-ameixa",
                "cartoon-sol-laranja"};
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < CartoonIconSets.COUNT; i++) {
            CartoonIconSets.Set set = CartoonIconSets.SETS[i];
            check(ids[i].equals(set.id), "paleta escolhida: " + set.id);
            check(seen.add(set.id), "id unico: " + set.id);
            check(set.label.contains("Cartoon")
                            && set.label.contains("padrao do app"),
                    "nome diz que e padrao do app: " + set.label);
            check(set.asset.equals("icones-cartoon/" + set.id + ".b64"),
                    "asset embutido do conjunto: " + set.asset);
            check(set.description.contains("todas as funcoes"),
                    "cobertura total declarada: " + set.label);
            check(CartoonIconSets.set(i) == set, "set(i) devolve o conjunto");
        }
        check(CartoonIconSets.set(-1) == null, "indice negativo nao existe");
        check(CartoonIconSets.set(CartoonIconSets.COUNT) == null,
                "indice alem do fim nao existe");
        // validacao do embutido: squircle com glow e cantos livres
        int n = 192;
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                boolean inside = x >= 10 && x < n - 10
                        && y >= 10 && y < n - 10;
                px[y * n + x] = inside ? 0xFF3366FF : 0x00000000;
            }
        }
        check(IconPack.builtinCartoonPixelsOk(px, n, n),
                "squircle embutido com cantos transparentes aceito");
        check(!IconPack.glyphPixelsOk(px, n, n),
                "pacote externo com tile continua recusado");
        int[] opaque = new int[n * n];
        java.util.Arrays.fill(opaque, 0xFF3366FF);
        check(!IconPack.builtinCartoonPixelsOk(opaque, n, n),
                "imagem toda opaca recusada tambem no embutido");
        int[] empty = new int[n * n];
        check(!IconPack.builtinCartoonPixelsOk(empty, n, n),
                "icone invisivel recusado");
        System.out.println("CartoonIconSetsTest ok (" + checks + " checks)");
    }
}
