package com.victor.victorcria;

/** Regras puras da transicao entre imagens da capa de pasta:
 *  UMA largura de fade para todas as emendas (panoramica e
 *  colagem) e alfa continuo de verdade (0 na borda da imagem
 *  que entra, 255 no fim do fade), sem degraus. A versao
 *  anterior desenhava 5 faixas com alfa constante em cada uma
 *  e a transicao aparecia em bandas, nao uniforme, sem
 *  transparencia real entre uma imagem e a vizinha. Sem
 *  Android, para a rampa ser testavel na JVM. */
final class CoverFadePolicy {
    private CoverFadePolicy() { }

    /** Largura unica do fade em toda emenda da capa. */
    static final int FADE_DP = 18;

    /** Paradas do gradiente de alfa (fracao do fade). */
    static final float[] STOP_POSITIONS = {0f, 0.25f, 0.5f, 0.75f, 1f};

    /** Alfa (0..255) na fracao do fade: smoothstep continuo,
     *  0 no comeco, metade no meio, cheio no fim. */
    static int alphaAt(float fraction) {
        float t = Math.max(0f, Math.min(1f, fraction));
        float smooth = t * t * (3f - 2f * t);
        return Math.round(255f * smooth);
    }

    /** Alfa em cada parada do gradiente, na mesma ordem de
     *  STOP_POSITIONS: e o que a mascara DST_IN aplica. */
    static int[] stopAlphas() {
        int[] alphas = new int[STOP_POSITIONS.length];
        for (int i = 0; i < STOP_POSITIONS.length; i++) {
            alphas[i] = alphaAt(STOP_POSITIONS[i]);
        }
        return alphas;
    }
}
