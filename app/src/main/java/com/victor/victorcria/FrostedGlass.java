package com.victor.victorcria;

/** Vidro fosco neutro do modo: transparencia real sobre
 *  o conteudo desfocado, sem tinta derivada da imagem.
 *  Logica pura (sem Android): o alfa some em curva suave
 *  ate transparente total na borda. */
public final class FrostedGlass {
    private FrostedGlass() { }

    /** Alfa do veu tingido no topo do cabecalho (sobre o desfoque). */
    static final int HEADER_VEIL_ALPHA = 84;

    /** Alfa da faixa desfocada no topo do cabecalho: NUNCA opaco.
     *  Opaco (255) ate a zona do titulo virava faixa solida
     *  cortando a capa/conteudo por cima (print do Perfil na
     *  3.48.0); com alfa real o conteudo aparece por baixo,
     *  desfocado e tingido, dissolvendo ate transparente. */
    static final int HEADER_FROST_ALPHA = 148;

    /** Onde a dissolucao comeca (fracao da altura do cabecalho):
     *  perto do topo, para o gradiente ser continuo em toda a
     *  faixa — nao so um rabo curto de fade sob uma faixa solida. */
    static final float HEADER_FADE_START = 0.12f;

    /** Alfa em cada ponto do cabecalho: cheio na zona do titulo,
     *  sumindo em smoothstep ate 0 na borda inferior. */
    public static int headerAlpha(float t, float fadeStart, int topAlpha) {
        float x = Math.max(0f, Math.min(1f, t));
        if (x <= fadeStart) return topAlpha;
        float u = (x - fadeStart) / Math.max(0.0001f, 1f - fadeStart);
        float smooth = u * u * (3f - 2f * u);
        return Math.round(topAlpha * (1f - smooth));
    }

    /** Alfa de apagamento do conteudo sob barra fixa: cheio na
     *  borda sob o cabecalho e sumindo em smoothstep ate 0, para
     *  o conteudo esmaecer em transparencia real revelando o
     *  fundo da tela atras — sem veu de cor unica, que nao casa
     *  com o gradiente/foto do fundo e vira faixa com emenda
     *  dura logo abaixo do cabecalho. */
    public static int contentFadeAlpha(float t) {
        return headerAlpha(t, 0f, 255);
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
