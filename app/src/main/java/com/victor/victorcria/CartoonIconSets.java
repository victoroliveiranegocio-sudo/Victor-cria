package com.victor.victorcria;

/**
 * Conjuntos cartoon padrao do app (desenho proprio do Victor
 * Cria, aprovado pelo usuario em 2026-12-23): squircle em
 * gradiente vivo das paletas Sky Gradients escolhidas por ele
 * (15 ultravioleta, 04 rosa incandescente, 03 coral ameixa e
 * 10 sol laranja), simbolo cartoon redesenhado por funcao em
 * vidro fosco branco, sem simbolos por fora do desenho
 * principal, desenho expandido e vazamento de luz nos tons do
 * gradiente no fundo transparente. Os PNGs 192x192 (tamanho
 * padrao do app, controle de aumento de tamanho valendo sobre
 * eles) viajam embutidos em assets/icones-cartoon/ como
 * .vcicones em base64 (texto), um por conjunto, cobrindo todas
 * as funcoes do catalogo. Instalar nao aplica: quem aplica e o
 * toque no pacote na loja, combinando com qualquer tema.
 * Puro/testavel: leitura do asset e registro do pacote vivem em
 * InstalledIconPacks.
 */
final class CartoonIconSets {
    private CartoonIconSets() { }

    static final int COUNT = 4;
    /** Versao do desenho: sobe quando a arte muda, para o pacote
     *  instalado antigo ser substituido pelo novo. */
    static final int VERSION = 1;

    static final class Set {
        final String id, label, asset, description;
        Set(String id, String label, String asset,
            String description) {
            this.id = id; this.label = label;
            this.asset = asset;
            this.description = description;
        }
    }

    private static String desc(String cores) {
        return "Icones cartoon padrao do app: squircle em "
                + "gradiente vivo " + cores + ", simbolo "
                + "redesenhado por funcao em vidro fosco branco, "
                + "desenho expandido e luz do gradiente vazando "
                + "no fundo transparente, cobrindo todas as "
                + "funcoes do app.";
    }

    static final Set[] SETS = {
        new Set("cartoon-ultravioleta",
                "Cartoon Ultravioleta (padrao do app)",
                "icones-cartoon/cartoon-ultravioleta.b64",
                desc("ultravioleta (roxo eletrico, azul e ciano)")),
        new Set("cartoon-rosa-incandescente",
                "Cartoon Rosa Incandescente (padrao do app)",
                "icones-cartoon/cartoon-rosa-incandescente.b64",
                desc("rosa incandescente (rosa, coral e vermelho)")),
        new Set("cartoon-coral-ameixa",
                "Cartoon Coral Ameixa (padrao do app)",
                "icones-cartoon/cartoon-coral-ameixa.b64",
                desc("coral ameixa (coral, magenta e ameixa)")),
        new Set("cartoon-sol-laranja",
                "Cartoon Sol Laranja (padrao do app)",
                "icones-cartoon/cartoon-sol-laranja.b64",
                desc("sol laranja (amarelo, laranja e vermelho)")),
    };

    static Set set(int index) {
        return index >= 0 && index < COUNT ? SETS[index] : null;
    }
}
