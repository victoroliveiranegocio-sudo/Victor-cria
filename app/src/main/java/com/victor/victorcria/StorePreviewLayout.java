package com.victor.victorcria;

/**
 * Layout da Loja de temas com previa ao vivo: simulacao da
 * tela do app a esquerda e opcoes da aba/submenus a direita,
 * em todas as configuracoes. Regra pura: a previa nunca
 * espreme as opcoes abaixo do legivel nem passa do teto em
 * tela larga (paisagem), e as duas colunas somam a largura
 * da tela sem sobrepor.
 */
final class StorePreviewLayout {
    private StorePreviewLayout() { }

    /** Fracao da largura para a previa em retrato. */
    static final float PREVIEW_FRACTION = 0.44f;
    /** Previa nao vira tela gigante em paisagem/tablet. */
    static final int PREVIEW_MAX_DP = 300;
    /** Opcoes a direita sempre com largura legivel. */
    static final int OPTIONS_MIN_DP = 150;
    /** Previa minima identificavel mesmo em tela estreita. */
    static final int PREVIEW_MIN_DP = 110;

    static int previewWidthDp(int screenWidthDp) {
        int w = Math.max(0, screenWidthDp);
        int preview = Math.round(w * PREVIEW_FRACTION);
        preview = Math.max(PREVIEW_MIN_DP,
                Math.min(PREVIEW_MAX_DP, preview));
        // opcoes mandam: se a tela e estreita demais, a previa
        // cede ate sobrar o minimo legivel a direita
        if (w - preview < OPTIONS_MIN_DP) {
            preview = Math.max(0, w - OPTIONS_MIN_DP);
        }
        return Math.min(preview, w);
    }

    static int optionsWidthDp(int screenWidthDp) {
        return Math.max(0, screenWidthDp
                - previewWidthDp(screenWidthDp));
    }

    /**
     * Alfa da camada desfocada da previa ao arrastar a barra
     * de desfoque: 0 = foto nitida, 100 = desfoque cheio.
     * Curva suave no comeco (o olho percebe cedo) sem salto.
     */
    static int blurOverlayAlpha(int level) {
        int clamped = Math.max(0, Math.min(100, level));
        return Math.round(255f
                * (float) Math.sqrt(clamped / 100f));
    }
}
