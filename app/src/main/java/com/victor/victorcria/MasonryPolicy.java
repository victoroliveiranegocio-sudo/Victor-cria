package com.victor.victorcria;

/** Regras puras do feed de alvenaria (Pinterest): altura da
 *  celula pela proporcao real da imagem, com teto/piso para
 *  panorama ou tira nao quebrarem a coluna, e escolha da
 *  coluna mais curta. Testado em MasonryPolicyTest. */
final class MasonryPolicy {
    private MasonryPolicy() { }

    static final float MIN_RATIO = 0.62f; // altura/largura
    static final float MAX_RATIO = 1.85f;
    static final int BATCH = 48;

    static int cellHeight(int columnWidthPx, int imageW, int imageH) {
        if (columnWidthPx <= 0) return 0;
        float ratio = 1.0f;
        if (imageW > 0 && imageH > 0) {
            ratio = (float) imageH / (float) imageW;
        }
        if (ratio < MIN_RATIO) ratio = MIN_RATIO;
        if (ratio > MAX_RATIO) ratio = MAX_RATIO;
        return Math.max(1, Math.round(columnWidthPx * ratio));
    }

    /** Coluna mais curta recebe o proximo item (empate: esquerda). */
    static int nextColumn(int[] columnHeights) {
        int best = 0;
        for (int i = 1; i < columnHeights.length; i++) {
            if (columnHeights[i] < columnHeights[best]) best = i;
        }
        return best;
    }

    /** Fim do lote visivel: rolagem infinita em lotes, sem
     *  inflar a biblioteca inteira de uma vez. */
    static int batchEnd(int shown, int total) {
        return Math.min(total, shown + BATCH);
    }

    static boolean nearBottom(int scrollY, int viewportH,
            int contentH, int marginPx) {
        return contentH <= viewportH + marginPx
                || scrollY + viewportH >= contentH - marginPx;
    }
}
