package com.victor.victorcria;

/** Temas do Victor: registro CENTRAL e extensível dos
 *  gradientes selecionados por ele (2026-12-26). Tema do
 *  Victor ativo compõe o layout inteiro na colorimetria do
 *  gradiente, sem mesclar com base nem imagem (UiPalette).
 *  Estrutura
 *  comum dos 5 principais: brilho vivo no topo e na base,
 *  centro calmo e escuro onde ícones/textos respiram.
 *
 *  Para acrescentar/renomear um gradiente, basta UMA linha em
 *  GRADIENTS (nome + topoA→topoB, centro, baseA→baseB) — loja,
 *  prévia, fundo, glow dos ícones e contraste acompanham.
 *  Nomes provisórios a partir das cores.
 *
 *  Depois dos 5 dele ficam as 4 paletas Sky Gradients já
 *  aprovadas nos pacotes cartoon, como temas adicionais
 *  (centro escuro derivado da paleta).
 *
 *  Seleção salva em "tema_victor_gradiente" (índice); valor
 *  antigo/desconhecido cai no padrão (índice 0, Magenta Azul,
 *  o gradiente padrão do Estilo A). */
final class VictorGradients {
    private VictorGradients() { }

    static final class Gradient {
        final String name;
        final int topA, topB;     // brilho do topo
        final int center;         // centro calmo (fundo nas UIs escuras)
        final int baseA, baseB;   // brilho da base
        Gradient(String name, int topA, int topB, int center,
                 int baseA, int baseB) {
            this.name = name;
            this.topA = topA; this.topB = topB;
            this.center = center;
            this.baseA = baseA; this.baseB = baseB;
        }
        /** Paradas p/ prévia/tile: topo → centro → base. */
        int[] stops() {
            return new int[]{topA, topB, center, baseA, baseB};
        }
        int glowTop() { return UiPalette.blend(topA, topB, 0.5f); }
        int glowBase() { return UiPalette.blend(baseA, baseB, 0.5f); }
        /** Destaque/acento do tema (compensado depois). */
        int accentSeed() { return baseA; }
    }

    // >>> ACRESCENTAR/RENOMEAR GRADIENTES DO VICTOR AQUI <<<
    static final Gradient[] GRADIENTS = {
        // os 5 enviados por ele (principais da seção)
        new Gradient("Magenta Azul",
                0xFFFE37FE, 0xFF7E20F7, 0xFF2D0A49,
                0xFF9B22F5, 0xFF2A21FF),
        new Gradient("Vermelho Rosa",
                0xFFED495B, 0xFFFFFFEE, 0xFF451519,
                0xFFFE0E6D, 0xFFEF5863),
        new Gradient("Ciano Azul",
                0xFF0A82C6, 0xFF0FFDFF, 0xFF022E34,
                0xFF141DFE, 0xFF09A7C1),
        new Gradient("Rosa Azul",
                0xFFA11AB6, 0xFFFF0791, 0xFF340731,
                0xFF5F2BFE, 0xFFC114A1),
        new Gradient("Magenta Roxo",
                0xFFE20A8D, 0xFF8E168E, 0xFF400327,
                0xFFFF01BF, 0xFFC30D86),
        // paletas aprovadas antes (pacotes cartoon), adicionais
        new Gradient("15 · Ultravioleta",
                0xFF7B2D8E, 0xFF4361EE, 0xFF160A2E,
                0xFF4361EE, 0xFF4CC9F0),
        new Gradient("04 · Rosa Incandescente",
                0xFFFF4D5E, 0xFFFF7A59, 0xFF2E0A10,
                0xFFE83E3E, 0xFFB3122F),
        new Gradient("03 · Coral Ameixa",
                0xFFFF5A4E, 0xFFE83E6B, 0xFF2A0A22,
                0xFF8E245D, 0xFF4A1042),
        new Gradient("10 · Sol Laranja",
                0xFFFFD23F, 0xFFFF9F1C, 0xFF2E1503,
                0xFFF15A29, 0xFFC1272D),
    };

    static int count() { return GRADIENTS.length; }

    /** Índice seguro: desconhecido/negativo = padrão (0). */
    static int clampIndex(int index) {
        return index < 0 || index >= GRADIENTS.length ? 0 : index;
    }

    static Gradient get(int index) {
        return GRADIENTS[clampIndex(index)];
    }
}
