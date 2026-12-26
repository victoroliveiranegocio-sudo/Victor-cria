package com.victor.victorcria;

/** Vidro fosco neutro: alfa some ate transparente total
 *  na borda, sem tinta derivada da imagem. */
public final class FrostedGlassTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        float fadeStart = FrostedGlass.HEADER_FADE_START;
        // configuracao do cabecalho FIXA: mudar exige mudar este
        // teste junto (regressao recorrente a cada atualizacao)
        ok(FrostedGlass.HEADER_FROST_ALPHA == 96, "config frost 96");
        ok(FrostedGlass.HEADER_VEIL_ALPHA == 16, "config veu 16");
        ok(FrostedGlass.HEADER_COMBINED_MAX == 112, "config teto 112");
        ok(FrostedGlass.headerAlpha(0f, fadeStart, 132) == 132,
                "alfa cheio no topo");
        ok(FrostedGlass.headerAlpha(fadeStart, fadeStart, 132) == 132,
                "alfa cheio ate a zona do titulo");
        int mid = FrostedGlass.headerAlpha(0.86f, fadeStart, 132);
        ok(mid > 0 && mid < 132, "alfa parcial no esmaecimento");
        ok(FrostedGlass.headerAlpha(1f, fadeStart, 132) == 0,
                "transparente total na borda");
        ok(FrostedGlass.withAlpha(0xFF112233, 300) >>> 24 == 255,
                "alfa limitado a 255");
        ok(FrostedGlass.HEADER_VEIL_ALPHA < 255,
                "transparencia real no cabecalho neutro");
        // 3.48.1: faixa desfocada nunca opaca e dissolucao desde
        // perto do topo — faixa solida cortando a capa nao volta
        ok(FrostedGlass.HEADER_FROST_ALPHA < 200,
                "faixa do cabecalho translucida no topo");
        ok(FrostedGlass.HEADER_FADE_START < 0.3f,
                "gradiente dissolve desde perto do topo");
        // 3.48.8: a CAUSA da faixa solida era o EMPILHAMENTO
        // vidro+veu (~72% de tinta) com dissolucao tardia/curta.
        // Teto combinado baixo, dissolucao desde o topo e
        // conteudo ja visivel na zona do titulo, em todo tema
        // (o alfa nao depende da fonte: bases, Victor, imagem).
        int combinado = FrostedGlass.combinedAlpha(
                FrostedGlass.HEADER_FROST_ALPHA,
                FrostedGlass.HEADER_VEIL_ALPHA);
        ok(combinado <= FrostedGlass.HEADER_COMBINED_MAX,
                "alfa combinado vidro+veu sob o teto");
        ok(combinado < 128,
                "topo do cabecalho mais transparente que opaco");
        ok(FrostedGlass.HEADER_FADE_START == 0f,
                "dissolucao comeca no topo, sem zona opaca");
        int zonaTitulo = FrostedGlass.combinedAlpha(
                FrostedGlass.headerAlpha(0.45f, fadeStart,
                        FrostedGlass.HEADER_FROST_ALPHA),
                FrostedGlass.headerAlpha(0.45f, fadeStart,
                        FrostedGlass.HEADER_VEIL_ALPHA));
        ok(zonaTitulo < combinado * 2 / 3,
                "conteudo ja aparece sob o titulo");
        int prevH = 256;
        boolean monoH = true;
        for (int i = 0; i <= 20; i++) {
            int a = FrostedGlass.headerAlpha(i / 20f, fadeStart,
                    FrostedGlass.HEADER_FROST_ALPHA);
            if (a > prevH) monoH = false;
            prevH = a;
        }
        ok(monoH && prevH == 0,
                "gradiente monotono ate transparente total");
        int meio = FrostedGlass.headerAlpha(0.5f, fadeStart,
                FrostedGlass.HEADER_FROST_ALPHA);
        ok(meio > 0 && meio < FrostedGlass.HEADER_FROST_ALPHA * 2 / 3,
                "meio do cabecalho ja bem transparente");
        // conteudo sob barra fixa: apagamento cheio na borda,
        // zero no fim da faixa e monotono suave no meio, para
        // esmaecer em transparencia real sem emenda dura
        ok(FrostedGlass.contentFadeAlpha(0f) == 255,
                "conteudo some sob o cabecalho");
        ok(FrostedGlass.contentFadeAlpha(1f) == 0,
                "conteudo inteiro apos a faixa");
        int prev = 256;
        boolean monotonic = true;
        for (int i = 0; i <= 10; i++) {
            int a = FrostedGlass.contentFadeAlpha(i / 10f);
            if (a > prev) monotonic = false;
            prev = a;
        }
        ok(monotonic, "esmaecimento monotono sem degrau");
        ok(FrostedGlass.contentFadeAlpha(0.5f) > 90
                && FrostedGlass.contentFadeAlpha(0.5f) < 165,
                "meio da faixa meio transparente");
        // recaptura do frost: rolando espacada (raiz inteira
        // desenhada na UI nao disputa com a rolagem), parada
        // assenta no intervalo curto; bucket ignora pixel solto
        ok(FrostedGlass.frostMinIntervalMs(true) == 240L,
                "frost rolando no maximo ~4x/s");
        ok(FrostedGlass.frostMinIntervalMs(false) == 90L,
                "frost parado assenta rapido");
        ok(FrostedGlass.scrollBucket(0)
                == FrostedGlass.scrollBucket(47),
                "bucket: rolagem lenta nao recaptura por pixel");
        ok(FrostedGlass.scrollBucket(48)
                != FrostedGlass.scrollBucket(47),
                "bucket: passou do limiar recaptura");
        ok(FrostedGlass.scrollBucket(-1) == -1
                && FrostedGlass.scrollBucket(-48) == -1
                && FrostedGlass.scrollBucket(-49) == -2,
                "bucket negativo consistente (grade)");
        System.out.println("FrostedGlassTest: " + checks
                + " checagens ok");
    }
}
