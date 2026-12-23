package com.victor.victorcria;

/** Tamanho padrao das paletas de mistura automatica (roda +
 *  harmonias): slots e alturas FIXOS, para arrastar na roda
 *  so trocar cor/texto no lugar — nada se recompoe, salta
 *  ou muda de tamanho entre harmonias (2 a 5 cores). Sem
 *  Android, para ser testavel na JVM. */
final class PaletteLayoutPolicy {
    private PaletteLayoutPolicy() { }

    /** Slots da fileira de cores: o maximo das harmonias
     *  automaticas; harmonia com menos cores deixa slot
     *  vazio reservado (mesma largura sempre). */
    static final int SWATCH_SLOTS = 5;
    static final int SWATCH_ROW_HEIGHT_DP = 112;
    static final int SWATCH_HEIGHT_DP = 72;
    static final int SWATCH_HEX_HEIGHT_DP = 22;

    /** Quatro quadros de mescla, sempre os mesmos. */
    static final int MIX_CARDS = 4;
    static final int MIX_CARD_HEIGHT_DP = 168;
    static final int MIX_ORIGIN_SLOTS = 6;
    static final int MIX_ORIGIN_DP = 18;
    static final int MIX_LABEL_HEIGHT_DP = 20;
    static final int MIX_HEX_HEIGHT_DP = 22;
    static final int MIX_ORIGIN_HEX_HEIGHT_DP = 30;
    /** Titulo + 2 fileiras de quadros + dica, reservado
     *  mesmo sem mescla (monocromatica): sem salto. */
    static final int MIX_SECTION_HEIGHT_DP =
            2 * (MIX_CARD_HEIGHT_DP + 8) + 28;

    static final int COLOR_INFO_HEIGHT_DP = 44;
    static final int PALETTE_LABEL_HEIGHT_DP = 28;

    /** Slots a montar para n cores: automatica sempre 5;
     *  paleta carregada maior mantem as dela (teto 24). */
    static int swatchSlots(int colorCount) {
        return Math.max(SWATCH_SLOTS, Math.min(24, colorCount));
    }

    static boolean slotVisible(int slot, int colorCount) {
        return slot >= 0 && slot < colorCount;
    }
}
