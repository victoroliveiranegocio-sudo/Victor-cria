package com.victor.victorcria;

/** Conjuntos artísticos predefinidos: inspiração de estilo sem
 *  material proprietário, PNG transparente no tamanho padrão,
 *  casados com as funções. JVM pura. */
public final class ArtisticIconSetsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        check(ArtisticIconSets.COUNT == 4, "quatro conjuntos");
        String[] inspirations = {"Samsung", "Xiaomi", "Apple", "RedMagic"};
        java.util.Set<Integer> styles = new java.util.HashSet<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
            ArtisticIconSets.Set set = ArtisticIconSets.SETS[i];
            check(inspirations[i].equals(set.inspiration),
                    "inspiração declarada: " + set.label);
            check(set.label.contains("inspirado"),
                    "nome diz que é inspiração: " + set.label);
            check(set.description.contains("desenho próprio"),
                    "sem material proprietário: " + set.label);
            check(ids.add(set.id), "id único: " + set.id);
            check(styles.add(set.baseStyle),
                    "desenho base distinto: " + set.label);
            // alfa preservado: fundo transparente continua transparente
            check(ArtisticIconSets.transformColor(i, 0) == 0,
                    "transparente continua transparente");
            int out = ArtisticIconSets.transformColor(i, 0x801E88E5);
            check(((out >>> 24) & 0xFF) == 0x80,
                    "alfa parcial preservado: " + set.label);
        }
        check(ArtisticIconSets.set(-1) == null
                && ArtisticIconSets.set(4) == null,
                "índice fora recusa");
        // linguagens realmente distintas na mesma cor de entrada
        int input = 0xFF1E88E5;
        java.util.Set<Integer> outputs = new java.util.HashSet<>();
        for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
            outputs.add(ArtisticIconSets.transformColor(i, input));
        }
        check(outputs.size() == 4, "quatro linguagens de cor distintas");
        // Apple quase neutro; RedMagic puxa para o vermelho neon
        int apple = ArtisticIconSets.transformColor(
                ArtisticIconSets.APPLE, input);
        int ar = (apple >> 16) & 0xFF, ag = (apple >> 8) & 0xFF;
        int ab = apple & 0xFF;
        check(Math.max(ar, Math.max(ag, ab))
                - Math.min(ar, Math.min(ag, ab)) < 60,
                "Apple quase monocromático");
        int red = ArtisticIconSets.transformColor(
                ArtisticIconSets.REDMAGIC, input);
        check(((red >> 16) & 0xFF) > ((red >> 8) & 0xFF) + 40,
                "RedMagic vermelho neon");
        // casado com as funções: toda função do catálogo tem glifo
        for (IconCatalog.Entry e : IconCatalog.ENTRIES) {
            check(IconPack.glyphForKey(e.key) > 0,
                    "função casada: " + e.key);
        }
        check(IconPack.STANDARD_ICON_PX == 192,
                "PNG no tamanho padrão");
        System.out.println("ArtisticIconSetsTest: " + checks
                + " verificações ok");
    }
}
