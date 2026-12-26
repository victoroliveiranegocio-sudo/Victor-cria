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

    // valores pinados do deslize (teste trava cada um):
    static final float RECOGNITION_CAP_DP = 6f;
    static final float HORIZONTAL_RATIO = 0.85f;
    static final float COMMIT_FRACTION = 0.16f;
    static final float COMMIT_MIN_DP = 24f;
    static final float COMMIT_VELOCITY_DP_S = 360f;
    static final float CHROME_FADE_FRACTION = 0.22f;
    static final long SETTLE_MIN_MS = 160L;
    /** Segurar parado: tremida sub-pixel do dedo nao reaplica
     *  deslocamento nem redesenha a pagina (era a imagem
     *  "pirando" com o dedo parado, cada MOVE de ruido
     *  invalidando as camadas de tela cheia). O deslocamento
     *  continua calculado do total, entao passar do limiar
     *  aplica o acumulado sem deriva nem atraso. */
    static final float HOLD_DEADBAND_PX = 0.5f;

    static boolean shouldApplyOffset(float shownPx, float offsetPx) {
        return offsetPx == 0f
                || Math.abs(offsetPx - shownPx) >= HOLD_DEADBAND_PX;
    }

    /** Recorte LOCAL da previa: so a faixa ja exposta pelo
     *  deslize aparece; o resto fica recortado e o letterbox
     *  das duas paginas mostra o backdrop ESTACIONARIO de
     *  tras (fundo parado, sem faixa escura de veu dobrado
     *  nem placa redesenhada a cada quadro). dx<0 (proxima,
     *  a direita): faixa local [0, |dx|). dx>0 (anterior, a
     *  esquerda): [largura-dx, largura). */
    static int previewClipLeft(float dx, int direction, int widthPx) {
        int w = Math.max(0, widthPx);
        int exposed = Math.min(w, Math.round(Math.abs(dx)));
        return direction < 0 ? w - exposed : 0;
    }

    static int previewClipRight(float dx, int direction, int widthPx) {
        int w = Math.max(0, widthPx);
        int exposed = Math.min(w, Math.round(Math.abs(dx)));
        return direction < 0 ? w : exposed;
    }

    /** Distância para reconhecer o deslize: cedo o bastante para
     *  pegar de primeira, sem roubar toque/pinça. */
    static float recognitionPx(float touchSlopPx, float density) {
        float cap = RECOGNITION_CAP_DP * Math.max(0.5f, density);
        return Math.max(4f, Math.min(Math.max(4f, touchSlopPx), cap));
    }

    /** Intenção horizontal: no visualizador sem zoom não há
     *  arraste vertical concorrendo, então um diagonal claro já
     *  é deslize (antes exigia 1,2x o vertical e gestos reais,
     *  meio diagonais, não pegavam). */
    static boolean isHorizontalIntent(float totalDx, float totalDy,
                                      float recognitionPx) {
        return Math.abs(totalDx) > recognitionPx
                && Math.abs(totalDx) >= Math.abs(totalDy) * HORIZONTAL_RATIO;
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
        if (Math.abs(offsetPx) > widthPx * COMMIT_FRACTION) return true;
        return Math.abs(offsetPx) > COMMIT_MIN_DP * d
                && Math.abs(velocityPxPerSec)
                        > COMMIT_VELOCITY_DP_S * d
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
            duration = Math.min(duration,
                    Math.max(SETTLE_MIN_MS, byVelocity));
        }
        return Math.max(SETTLE_MIN_MS,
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
        return Math.max(SETTLE_MIN_MS,
                Math.min(Motion.IMAGE_SOFT_BASE_MS, duration));
    }

    /** Posicao da previa vizinha: COLADA na imagem atual,
     *  borda com borda, andando na mesma velocidade 1:1.
     *  Antes ela entrava por uma fracao da largura (0,7 no
     *  padrao) atras da atual, que encolhia/esmaecia: a faixa
     *  da proxima aparecia atraves dela e nos cantos, de
     *  forma baguncada. Colada, as duas paginas tilejam a
     *  tela e entre elas so aparece o fundo desfocado
     *  continuo do letterbox, sem faixa fantasma. */
    static float previewOffset(float dx, int direction, int widthPx) {
        int dir = direction < 0 ? -1 : 1;
        return dx + dir * Math.max(0, widthPx);
    }

    /** Titulo/dica/botoes acompanham o deslize: somem cedo
     *  (antes ficavam vazando sobre a imagem vizinha e o
     *  titulo trocava de corte seco no fim) e voltam junto
     *  com a imagem no deslize curto que retorna. */
    static float chromeAlpha(float dx, int widthPx) {
        if (widthPx <= 0) return 1f;
        float p = Math.abs(dx) / (widthPx * CHROME_FADE_FRACTION);
        return Math.max(0f, Math.min(1f, 1f - p));
    }

    /** Progresso da entrada pela POSICAO real (0 fora da
     *  tela, 1 assentada): pegar a imagem entrando e soltar
     *  nao salta o estilo de volta a pose inicial, como
     *  acontecia usando a fracao do animador. */
    static float enteringProgress(float offsetPx, int widthPx) {
        if (widthPx <= 0) return 1f;
        float p = 1f - Math.abs(offsetPx) / (float) widthPx;
        return Math.max(0f, Math.min(1f, p));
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
