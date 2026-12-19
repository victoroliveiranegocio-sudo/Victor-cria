package com.victor.victorcria;

/** Matemática pura da pinça de zoom (leitor de PDF e visualizador).
 *  Separada da vista para ser testável na JVM: o fator de cada
 *  movimento é a razão das distâncias entre os dedos, preso aos
 *  limites de escala SEM perder a responsividade — ao bater no
 *  limite e inverter o sentido, o próximo movimento já responde
 *  (a referência é sempre a distância do movimento anterior, nunca
 *  uma distância inicial acumulada que "gasta" o gesto). */
public final class PinchZoom {
    private PinchZoom() { }

    /** Fator a aplicar neste movimento. span/prevSpan <= 0 (dedo
     *  trocou, evento degenerado) devolve 1: nada se move, e o
     *  chamador re-baselineia a referência. */
    static float factor(float prevSpan, float span, float currentScale,
                        float minScale, float maxScale) {
        if (!(prevSpan > 0f) || !(span > 0f) || !(currentScale > 0f)
                || !(minScale > 0f) || !(maxScale >= minScale)) return 1f;
        float raw = span / prevSpan;
        float target = currentScale * raw;
        if (target < minScale) return minScale / currentScale;
        if (target > maxScale) return maxScale / currentScale;
        return raw;
    }

    /** Opacidade do recorte de detalhe conforme o zoom: entra e sai
     *  em fade entre 1,05x e 1,35x em vez de sumir de corte seco
     *  ao voltar perto do tamanho original. */
    static int detailAlpha(float zoomFactor) {
        if (!(zoomFactor > 1.05f)) return 0;
        if (zoomFactor >= 1.35f) return 255;
        return Math.round(255f * (zoomFactor - 1.05f) / 0.30f);
    }
}
