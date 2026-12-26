package com.victor.victorcria;

/** Vidro fosco neutro do modo: transparencia real sobre
 *  o conteudo desfocado, sem tinta derivada da imagem.
 *  Logica pura (sem Android): o alfa some em curva suave
 *  ate transparente total na borda. */
public final class FrostedGlass {
    private FrostedGlass() { }

    /** Alfa do veu tingido no topo do cabecalho (sobre o desfoque).
     *  Baixo de proposito: ele EMPILHA com o alfa do vidro, e a
     *  soma das duas camadas e que lia como faixa solida no
     *  Perfil rolado (148 + 84 = ~72% de tinta sobre o conteudo,
     *  print de 2026-12-26). O teto combinado fica em
     *  HEADER_COMBINED_MAX, travado em teste. */
    static final int HEADER_VEIL_ALPHA = 16;

    /** Alfa da faixa desfocada no topo do cabecalho: NUNCA opaco.
     *  Opaco (255) ate a zona do titulo virava faixa solida
     *  cortando a capa/conteudo por cima (print do Perfil na
     *  3.48.0); com alfa real o conteudo aparece por baixo,
     *  desfocado e tingido, dissolvendo ate transparente. */
    static final int HEADER_FROST_ALPHA = 96;

    /** Onde a dissolucao comeca (fracao da altura do cabecalho):
     *  no topo mesmo (0), para o gradiente ser continuo em toda
     *  a faixa — comeco tardio + curva lenta mantinha a zona do
     *  titulo quase opaca e o conteudo so aparecia de repente
     *  perto da borda, lendo como corte seco. */
    static final float HEADER_FADE_START = 0f;

    /** Teto do alfa COMBINADO (vidro + veu empilhados) no topo:
     *  transparencia real visivel em qualquer tema — o conteudo
     *  rolando aparece por baixo desde o topo, desfocado e
     *  tingido, nunca escondido atras de faixa solida. */
    static final int HEADER_COMBINED_MAX = 112;

    /** Alfa resultante de duas camadas empilhadas. */
    public static int combinedAlpha(int a, int b) {
        float fa = Math.max(0, Math.min(255, a)) / 255f;
        float fb = Math.max(0, Math.min(255, b)) / 255f;
        return Math.round(255f * (1f - (1f - fa) * (1f - fb)));
    }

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

    /** Recaptura do frost durante a rolagem: a captura desenha
     *  a raiz inteira na UI (1/12 + blur + alfa assado). A 90ms
     *  eram ~11 capturas/s disputando com a rolagem; rolando,
     *  240ms (~4/s) basta — o desfoque e pesado e a faixa nao
     *  denuncia o atraso — e ao parar a captura assenta no
     *  intervalo curto. Parado/mudanca de tema: 90ms. */
    static final long FROST_SCROLL_INTERVAL_MS = 240L;
    static final long FROST_IDLE_INTERVAL_MS = 90L;

    static long frostMinIntervalMs(boolean scrolling) {
        return scrolling ? FROST_SCROLL_INTERVAL_MS
                : FROST_IDLE_INTERVAL_MS;
    }

    /** Bucket da posicao de rolagem na assinatura do frost:
     *  a captura e 1/12 borrada, deslocamento menor que o
     *  bucket nao muda a faixa de forma visivel — rolagem
     *  lenta nao recaptura a cada pixel. */
    static final int FROST_SCROLL_BUCKET_PX = 48;

    static int scrollBucket(int px) {
        return Math.floorDiv(px, FROST_SCROLL_BUCKET_PX);
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
