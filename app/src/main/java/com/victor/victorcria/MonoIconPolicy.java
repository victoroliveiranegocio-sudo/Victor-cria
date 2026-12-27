package com.victor.victorcria;

/** Icone padrao monocromatico estilo rodape do Pinterest
 *  (correcao do Victor, 2026-12-26): sem neon nem cor viva;
 *  escuro/AMOLED = branco, claro = preto. Pacote de icones
 *  (instalado ou gerado Suave/Neon) so vale se ele escolher
 *  na loja; sem escolha, o padrao e este monocromatico.
 *  Puro/testavel. */
final class MonoIconPolicy {
    private MonoIconPolicy() { }

    static final int WHITE = 0xFFFFFFFF;
    static final int BLACK = 0xFF000000;
    /** Id do pacote gerado opcional (so com escolha dele). */
    static final String GENERATED_PACK_ID = "gerado-modo";

    /** Cor unica do glifo pela superficie onde ele esta:
     *  superficie clara pede preto, escura pede branco. */
    static int colorForSurface(boolean surfaceLight) {
        return surfaceLight ? BLACK : WHITE;
    }

    /** Sem pacote escolhido, o desenho e o monocromatico. */
    static boolean useMonoDefault(String installedPackId) {
        // gerado Suave/Neon saiu: escolha salva dele volta
        // ao mono; cartoon/instalado escolhido continua
        return installedPackId == null
                || installedPackId.isEmpty()
                || GENERATED_PACK_ID.equals(installedPackId);
    }

    /** Gerado Suave/Neon so entra com escolha expressa. */
    static boolean useGeneratedPack(String installedPackId) {
        return false; // removido do caminho unico (neon/tile)
    }
}
