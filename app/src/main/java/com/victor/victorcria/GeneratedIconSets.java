package com.victor.victorcria;

/**
 * Conjuntos gerados por IA em folha (tools/ICONES-GERADOS.md),
 * recortados e juntados num pacote unico por estilo, cobrindo
 * as 76 funcoes do catalogo em PNG transparente 192x192:
 * Suave claro (squircle branco frio, glifo cheio em gradiente
 * vivo) e Neon escuro (contorno neon vazado brilhante, uma
 * cor viva por funcao, sem preenchimento nem caixa).
 *
 * Sao o pre-instalado do app por modo: claro usa o Suave,
 * escuro e preto AMOLED usam o Neon, trocando sozinho com o
 * modo. Pacote instalado e aplicado pelo usuario continua
 * mandando sobre o pre-instalado em qualquer modo; sem pacote
 * aplicado, o gerado do modo e o icone. Os .vcicones viajam
 * embutidos em assets/icones-gerados/ como base64 (texto),
 * igual aos cartoon; a leitura e o desenho vivem em
 * InstalledIconPacks, sem entrar no registro de pacotes do
 * usuario nem no backup (ja viajam no APK).
 * Puro/testavel.
 */
final class GeneratedIconSets {
    private GeneratedIconSets() { }

    static final int SUAVE = 0; // modo claro
    static final int NEON = 1;  // modo escuro / preto AMOLED
    static final int COUNT = 2;
    /** Versao da arte: sobe quando as folhas mudam. */
    static final int VERSION = 1;
    /** Funcoes cobertas por conjunto (catalogo inteiro). */
    static final int ICON_COUNT = 76;

    static final class Set {
        final String id, label, asset, description;
        Set(String id, String label, String asset,
            String description) {
            this.id = id; this.label = label;
            this.asset = asset;
            this.description = description;
        }
    }

    static final Set[] SETS = {
        new Set("suave-claro-gerado",
                "Suave claro gerado",
                "icones-gerados/suave-claro-gerado.b64",
                "Pre-instalado do modo claro: squircle branco "
                        + "frio suave com sombra macia e glifo "
                        + "cheio em gradiente vivo, cobrindo "
                        + "todas as funcoes do app."),
        new Set("neon-escuro-gerado",
                "Neon escuro gerado",
                "icones-gerados/neon-escuro-gerado.b64",
                "Pre-instalado do modo escuro e preto AMOLED: "
                        + "contorno neon vazado brilhante de uma "
                        + "cor viva por funcao, sem preenchimento "
                        + "nem caixa, cobrindo todas as funcoes "
                        + "do app."),
    };

    static Set set(int index) {
        return index >= 0 && index < COUNT ? SETS[index] : null;
    }

    /**
     * Conjunto pre-instalado do modo ativo. Base de interface:
     * branco frio e o claro (Suave); Estilo A (escuro) e preto
     * AMOLED sao o escuro (Neon). Tema do Victor e tema de
     * imagem nao tem modo fixo: manda o fundo real da paleta
     * ativa (claro -> Suave, escuro -> Neon), para o icone
     * nunca ficar no estilo do fundo oposto.
     */
    static int setForMode(int themeSource, int uiMode,
                          boolean paletteLight) {
        if (themeSource == UiPalette.SOURCE_BASE) {
            return uiMode == UiPalette.UI_BRANCO_FRIO
                    ? SUAVE : NEON;
        }
        return paletteLight ? SUAVE : NEON;
    }
}
