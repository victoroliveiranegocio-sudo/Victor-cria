package com.victor.victorcria;

/** Regras puras do deslize entre imagens: reconhecimento cedo,
 *  dedo 1:1, decisão de trocar e assentamento proporcional ao
 *  que falta (não à largura inteira). Antes uma suavização
 *  exponencial de ~45 ms atrasava a imagem atrás do dedo e o
 *  assentamento gastava sempre os 660 ms completos, mesmo com
 *  a imagem já quase fora da tela — era o gesto "tardio" e a
 *  troca travando no fim. */
final class ViewerSwipePolicy {
    private ViewerSwipePolicy() { }

    /** Distância para reconhecer o deslize: cedo o bastante para
     *  pegar de primeira, sem roubar toque/pinça. */
    static float recognitionPx(float touchSlopPx, float density) {
        float cap = 6f * Math.max(0.5f, density);
        return Math.max(4f, Math.min(Math.max(4f, touchSlopPx), cap));
    }

    /** Intenção horizontal: no visualizador sem zoom não há
     *  arraste vertical concorrendo, então um diagonal claro já
     *  é deslize (antes exigia 1,2x o vertical e gestos reais,
     *  meio diagonais, não pegavam). */
    static boolean isHorizontalIntent(float totalDx, float totalDy,
                                      float recognitionPx) {
        return Math.abs(totalDx) > recognitionPx
                && Math.abs(totalDx) >= Math.abs(totalDy) * 0.85f;
    }

    /** Deslocamento exibido: 1:1 com o dedo depois do
     *  reconhecimento, descontando só o limiar (sem salto e sem
     *  o atraso constante do slop inteiro). */
    static float dragOffset(float totalDx, float originDx,
                            float baseOffsetPx) {
        return baseOffsetPx + totalDx - originDx;
    }

    /** Troca de imagem: passou de 16% da largura ou arremessou
     *  de verdade (velocidade em dp/s, igual em qualquer tela;
     *  antes 650 px/s crus + 48 dp mínimos ignoravam arremesso
     *  curto e rápido). */
    static boolean shouldCommit(float offsetPx, float velocityPxPerSec,
                                int widthPx, float density) {
        if (widthPx <= 0 || offsetPx == 0f) return false;
        float d = Math.max(0.5f, density);
        if (Math.abs(offsetPx) > widthPx * 0.16f) return true;
        return Math.abs(offsetPx) > 24f * d
                && Math.abs(velocityPxPerSec) > 360f * d
                && Math.signum(velocityPxPerSec)
                        == Math.signum(offsetPx);
    }

    /** Assentamento de saída proporcional ao caminho que falta
     *  e à velocidade do arremesso, dentro da base de imagem a
     *  1x: faltando pouco, termina logo; faltando tudo, usa a
     *  base cheia suave. */
    static long exitDurationMs(float offsetPx, float velocityPxPerSec,
                               int widthPx) {
        if (widthPx <= 0) return Motion.IMAGE_BASE_MS;
        float remaining = Math.max(0f,
                widthPx - Math.abs(offsetPx));
        float fraction = Math.min(1f, remaining / widthPx);
        long byDistance = Math.round(Motion.IMAGE_BASE_MS
                * Math.sqrt(Math.max(0.04f, fraction)));
        long duration = byDistance;
        float speed = Math.abs(velocityPxPerSec);
        if (speed > 1f && remaining > 0f) {
            long byVelocity = Math.round(remaining / speed * 1000f);
            duration = Math.min(duration, Math.max(160L, byVelocity));
        }
        return Math.max(160L,
                Math.min(Motion.IMAGE_BASE_MS, duration));
    }

    /** Volta ao lugar proporcional ao quanto saiu: deslize curto
     *  não gasta a base macia inteira esperando. */
    static long returnDurationMs(float offsetPx, int widthPx) {
        if (widthPx <= 0) return Motion.IMAGE_SOFT_BASE_MS;
        float fraction = Math.min(1f,
                Math.abs(offsetPx) / (float) widthPx);
        long duration = Math.round(Motion.IMAGE_SOFT_BASE_MS
                * Math.sqrt(Math.max(0.04f, fraction)));
        return Math.max(160L,
                Math.min(Motion.IMAGE_SOFT_BASE_MS, duration));
    }

    /** Ordem de pré-carga das vizinhas: imediatas primeiro (na
     *  direção do último deslize), depois as segundas, para a
     *  troca seguinte já nascer pronta mesmo em sequência. */
    static int[] preloadOffsets(int lastDirection) {
        return lastDirection < 0
                ? new int[]{-1, 1, -2, 2}
                : new int[]{1, -1, 2, -2};
    }

    /** Janela guardada em cache: atual + duas de cada lado. */
    static boolean inPreloadWindow(int index, int currentIndex) {
        return Math.abs(index - currentIndex) <= 2;
    }
}
