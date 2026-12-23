package com.victor.victorcria;

/** Regras puras da prancheta em paisagem (testáveis sem aparelho).
 *
 *  O botão do canto superior esquerdo alterna só a prancheta aberta:
 *  paisagem/retrato travados enquanto ela está em uso e orientação
 *  livre ao sair para outra aba ou para a lista de pranchetas — o
 *  resto do app não fica preso de lado. Ao girar, o ponto do quadro
 *  que estava no centro da tela continua no centro, com o mesmo
 *  zoom: posição, seleção e edição não se perdem na rotação. */
final class BoardOrientation {
    private BoardOrientation() { }

    static final int MODE_AUTO = 0;
    static final int MODE_LANDSCAPE = 1;
    static final int MODE_PORTRAIT = 2;

    /** Toque no botão: paisagem vira retrato e retrato vira paisagem. */
    static boolean toggledLandscape(boolean landscapeOn) {
        return !landscapeOn;
    }

    /** Orientação pedida ao sistema: travada só com uma prancheta
     *  aberta e depois que o usuário usou o botão; fora dela, livre
     *  (o aparelho volta a girar como o usuário deixou). */
    static int modeFor(boolean boardOpenContext, boolean locked,
                       boolean landscapeOn) {
        if (!boardOpenContext || !locked) return MODE_AUTO;
        return landscapeOn ? MODE_LANDSCAPE : MODE_PORTRAIT;
    }

    /** Só captura o centro quando a tela vai mesmo girar: capturar
     *  sem rotação deixaria um centro velho para um resize qualquer
     *  aplicar depois e a prancheta pularia sem motivo. */
    static boolean shouldCaptureCenter(boolean currentLandscape,
                                       boolean targetLandscape) {
        return currentLandscape != targetLandscape;
    }

    /** Ponto do quadro (coordenadas da prancheta) sob o centro da
     *  área visível: {centroX, centroY}. */
    static float[] centerCanvas(float viewWidth, float viewHeight,
                                float tx, float ty, float scale) {
        float safeScale = safeScale(scale);
        return new float[]{
                (viewWidth / 2f - tx) / safeScale,
                (viewHeight / 2f - ty) / safeScale};
    }

    /** Translação que põe o mesmo ponto do quadro no centro da nova
     *  área visível, sem mudar o zoom: {tx, ty}. */
    static float[] translationForCenter(float viewWidth, float viewHeight,
                                        float centerX, float centerY,
                                        float scale) {
        float safeScale = safeScale(scale);
        return new float[]{
                viewWidth / 2f - centerX * safeScale,
                viewHeight / 2f - centerY * safeScale};
    }

    private static float safeScale(float scale) {
        return scale > 0f && !Float.isNaN(scale)
                && !Float.isInfinite(scale) ? scale : 1f;
    }
}
