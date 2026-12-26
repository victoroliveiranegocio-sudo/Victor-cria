package com.victor.victorcria;

/** Conjuntos artísticos predefinidos: desenho próprio por função
 *  em cada conjunto (forma, preenchimento, cor e caráter
 *  distintos — não o glifo padrão com filtro), inspiração sem
 *  material proprietário, PNG transparente no tamanho padrão,
 *  casados com as funções. JVM pura. */
public final class ArtisticIconSetsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        check(ArtisticIconSets.COUNT == 10, "dez conjuntos");
        check(ArtisticIconSets.VERSION >= 6,
                "desenho novo substitui o pacote antigo");
        String[] inspirations = {"Samsung", "Xiaomi", "Apple", "RedMagic",
                "cartões gradiente", "squircle neon", "vidro colorido análogo",
                "gradiente vibrante com brilho",
                "squircle suave claro", "neon contorno escuro"};
        java.util.Set<String> ids = new java.util.HashSet<>();
        java.util.Set<Integer> forms = new java.util.HashSet<>();
        java.util.Set<Integer> fills = new java.util.HashSet<>();
        java.util.Set<Integer> lines = new java.util.HashSet<>();
        java.util.Set<Integer> corners = new java.util.HashSet<>();
        for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
            ArtisticIconSets.Set set = ArtisticIconSets.SETS[i];
            check(inspirations[i].equals(set.inspiration),
                    "inspiração declarada: " + set.label);
            check(set.label.contains("inspirado"),
                    "nome diz que é inspiração: " + set.label);
            check(set.description.contains("desenho"),
                    "desenho próprio declarado: " + set.label);
            check(set.description.contains("distinto por função"),
                    "distinto por função: " + set.label);
            check(ids.add(set.id), "id único: " + set.id);
            check(forms.add(ArtisticIconSets.formFamily(i)),
                    "família de forma distinta: " + set.label);
            check(fills.add(ArtisticIconSets.fillMode(i)),
                    "preenchimento distinto: " + set.label);
            check(lines.add(ArtisticIconSets.lineWidthTenths(i)),
                    "traço distinto: " + set.label);
            check(corners.add(ArtisticIconSets.cornerRadius(i)),
                    "canto distinto: " + set.label);
        }
        check(ArtisticIconSets.set(-1) == null
                && ArtisticIconSets.set(10) == null,
                "índice fora recusa");
        int[] bases = {0xFF1E88E5, 0xFFE53935, 0xFFFFB300, 0xFF43A047};
        for (int base : bases) {
            java.util.Set<Integer> primaries = new java.util.HashSet<>();
            java.util.Set<Integer> accents = new java.util.HashSet<>();
            for (int i = 0; i < ArtisticIconSets.COUNT; i++) {
                int primary = ArtisticIconSets.primaryColor(i, base);
                check(((primary >>> 24) & 0xFF) == 0xFF,
                        "cor principal opaca");
                primaries.add(primary);
                accents.add(ArtisticIconSets.accentColor(i, base));
                check(ArtisticIconSets.inkColor(i, base) != primary,
                        "tom de apoio distinto do principal");
                check(ArtisticIconSets.paleColor(i, base) != primary,
                        "tom claro distinto do principal");
            }
            check(primaries.size() == 10,
                    "dez cores principais distintas");
            check(accents.size() == 10, "dez acentos distintos");
        }
        int apple = ArtisticIconSets.primaryColor(
                ArtisticIconSets.APPLE, 0xFF1E88E5);
        int ar = (apple >> 16) & 0xFF, ag = (apple >> 8) & 0xFF;
        int ab = apple & 0xFF;
        check(Math.max(ar, Math.max(ag, ab))
                - Math.min(ar, Math.min(ag, ab)) < 60,
                "Apple neutro/ardósia");
        int red = ArtisticIconSets.primaryColor(
                ArtisticIconSets.REDMAGIC, 0xFF1E88E5);
        check(((red >> 16) & 0xFF) > ((red >> 8) & 0xFF) + 60,
                "RedMagic vermelho neon");
        check(ArtisticIconSets.lineWidthTenths(ArtisticIconSets.APPLE)
                < ArtisticIconSets.lineWidthTenths(ArtisticIconSets.SAMSUNG),
                "Apple traço mais fino que Samsung");
        check(ArtisticIconSets.lineWidthTenths(ArtisticIconSets.REDMAGIC)
                > ArtisticIconSets.lineWidthTenths(ArtisticIconSets.XIAOMI),
                "RedMagic traço mais grosso que Xiaomi");
        check(ArtisticIconSets.cornerRadius(ArtisticIconSets.SAMSUNG)
                > ArtisticIconSets.cornerRadius(ArtisticIconSets.REDMAGIC),
                "Samsung redondo, RedMagic cortado");
        check(ArtisticIconSets.cornerRadius(ArtisticIconSets.NEON)
                > ArtisticIconSets.cornerRadius(ArtisticIconSets.CARD),
                "neon mais redondo que vibrante");
        check("cartao-vibrante-inspirado".equals(
                ArtisticIconSets.SETS[ArtisticIconSets.CARD].id)
                && "neon-macinho-inspirado".equals(
                ArtisticIconSets.SETS[ArtisticIconSets.NEON].id),
                "ids estáveis dos conjuntos novos");
        for (int i = ArtisticIconSets.CARD; i < ArtisticIconSets.COUNT; i++) {
            check(ArtisticIconSets.SETS[i].description
                    .contains("sem partículas"),
                    "sem partículas declarado: "
                            + ArtisticIconSets.SETS[i].label);
        }
        check(ArtisticIconSets.SETS[ArtisticIconSets.CORE_NEON]
                .description.contains("vazado"),
                "neon escuro e contorno vazado");
        check(ArtisticIconSets.SETS[ArtisticIconSets.SOFT]
                .description.contains("gradiente diagonal continuo"),
                "suave claro e gradiente continuo");
        check(ArtisticIconSets.SETS[ArtisticIconSets.CARD].description
                .contains("sem cartão nem borda"),
                "vibrante sem cartão/borda declarado");
        check(ArtisticIconSets.SETS[ArtisticIconSets.NEON].description
                .contains("sem squircle nem borda"),
                "neon sem squircle/borda declarado");
        check("vidro-colorido-inspirado".equals(
                ArtisticIconSets.SETS[ArtisticIconSets.GLASS].id),
                "id estável do vidro colorido");
        check(ArtisticIconSets.SETS[ArtisticIconSets.GLASS].description
                .contains("cores análogas")
                && ArtisticIconSets.SETS[ArtisticIconSets.GLASS]
                        .description.contains("sem caixa nem borda"),
                "vidro análogo sem caixa/borda declarado");
        int glassBase = 0xFF1E88E5;
        int glassMain = ArtisticIconSets.primaryColor(
                ArtisticIconSets.GLASS, glassBase);
        int analogMinus = ArtisticIconSets.analogousColor(
                ArtisticIconSets.GLASS, glassBase, -38f);
        int analogPlus = ArtisticIconSets.analogousColor(
                ArtisticIconSets.GLASS, glassBase, 38f);
        check(analogMinus != glassMain && analogPlus != glassMain
                && analogMinus != analogPlus,
                "vizinhas análogas distintas da principal");
        check(ArtisticIconSets.accentColor(
                ArtisticIconSets.GLASS, glassBase) != glassMain,
                "acento análogo distinto");
        check("brilho-vibrante-inspirado".equals(
                ArtisticIconSets.SETS[ArtisticIconSets.GLOW].id),
                "id estável do brilho vibrante");
        check(ArtisticIconSets.SETS[ArtisticIconSets.GLOW].description
                .contains("três cores análogas")
                && ArtisticIconSets.SETS[ArtisticIconSets.GLOW]
                        .description.contains("brilho colorido")
                && ArtisticIconSets.SETS[ArtisticIconSets.GLOW]
                        .description.contains("sem caixa"),
                "brilho vibrante análogo sem caixa declarado");
        int glowMain = ArtisticIconSets.primaryColor(
                ArtisticIconSets.GLOW, glassBase);
        int glowMinus = ArtisticIconSets.analogousColor(
                ArtisticIconSets.GLOW, glassBase, -38f);
        int glowPlus = ArtisticIconSets.analogousColor(
                ArtisticIconSets.GLOW, glassBase, 38f);
        check(glowMinus != glowMain && glowPlus != glowMain
                && glowMinus != glowPlus,
                "três cores análogas do brilho distintas");
        check(ArtisticIconSets.accentColor(
                ArtisticIconSets.GLOW, glassBase) != glowMain,
                "acento do brilho distinto");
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
