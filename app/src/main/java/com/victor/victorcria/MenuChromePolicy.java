package com.victor.victorcria;

/** Regra pura do menu atual: sem cascata de abas no popup
 *  (so submenus da tela + casinha), retorno a tela inicial
 *  pela casinha nos submenus ou pelo gesto nativo e um
 *  so botao de tres pontos no canto inferior direito, cuja
 *  funcao muda com a tela (aba sem imagem aberta, imagem
 *  com o visualizador aberto). Estilo do popup e dimensao
 *  mesclavel da loja de temas. */
final class MenuChromePolicy {
    private MenuChromePolicy() { }

    static final int POPUP_CURRENT = 0; // mesclado reflexivo
    static final int POPUP_GLASS = 1;   // vidro fosco translucido
    static final int POPUP_MAX = POPUP_GLASS;

    // estilo do menu (dimensao mesclavel da loja): atual
    // (tela total + popup) ou rodape ondulado do video —
    // VICTOR 001 (nomeacao dele: tema/estilo que ele pede
    // para adicionar chama VICTOR + numero, em sequencia):
    // abas lado a lado, selecionada sobe em bolha e o
    // recorte ondulado desliza atras dela
    static final int MENU_CURRENT = 0;
    static final int MENU_WAVE_FOOTER = 1;
    static final int MENU_MAX = MENU_WAVE_FOOTER;

    static int clampMenuStyle(int style) {
        return Math.max(MENU_CURRENT,
                Math.min(MENU_MAX, style));
    }

    static boolean waveFooter(int style) {
        return clampMenuStyle(style) == MENU_WAVE_FOOTER;
    }

    static String menuStyleName(int style) {
        return waveFooter(style)
                ? "VICTOR 001" : "Atual";
    }

    /** Rodape ondulado so nas telas de aba: some na tela
     *  inicial, em superficie pesada (site/PDF/imagem),
     *  tela cheia e modos de selecao/reorganizacao. */
    static boolean waveBarVisible(int style, boolean splash,
            boolean heavy, boolean fullscreen, boolean mode) {
        return waveFooter(style) && !splash && !heavy
                && !fullscreen && !mode;
    }

    /** Alfa do gradiente do rodape em y (0 topo, 1 fim):
     *  transparencia real no topo, corpo no fim. */
    static int footerGradientAlpha(float y) {
        float u = Math.max(0f, Math.min(1f, y));
        float smooth = u * u * (3f - 2f * u);
        return Math.round(235f * smooth);
    }

    /** Centro do recorte/bolha deslizando de uma aba a
     *  outra, com a mesma curva suave nas duas pontas. */
    static float notchCenter(float from, float to, float t) {
        float u = Math.max(0f, Math.min(1f, t));
        float smooth = u * u * (3f - 2f * u);
        return from + (to - from) * smooth;
    }

    /** Quanto a aba selecionada sobe (fracao do salto). */
    static float bubbleLift(float t) {
        float u = Math.max(0f, Math.min(1f, t));
        return u * u * (3f - 2f * u);
    }

    /** Altura do popup enquadrada na tela: margens de cima
     *  e de baixo cabem DENTRO da altura, nunca cortando o
     *  cartao em cima nem embaixo (antes 92% + margens
     *  passava da tela e a casinha nascia cortada). */
    static int popupFrameHeightDp(int screenHeightDp,
            int topMarginDp, int bottomMarginDp) {
        if (screenHeightDp <= 0) return 640;
        int fit = screenHeightDp - Math.max(0, topMarginDp)
                - Math.max(0, bottomMarginDp);
        int wanted = Math.round(screenHeightDp * 0.92f);
        return Math.max(240, Math.min(860,
                Math.min(wanted, fit)));
    }

    static final int DOTS_TAB = 0;
    static final int DOTS_IMAGE = 1;

    static int clampPopupStyle(int style) {
        return Math.max(POPUP_CURRENT,
                Math.min(POPUP_MAX, style));
    }

    static boolean glassPopup(int style) {
        return clampPopupStyle(style) == POPUP_GLASS;
    }

    static String popupStyleName(int style) {
        return glassPopup(style)
                ? "Vidro fosco translúcido"
                : "Atual mesclado";
    }

    /** Um so ⋮: imagem aberta = opcoes da imagem; senao,
     *  opcoes da aba/pasta em uso. */
    static int dotsAction(boolean viewerOpen) {
        return viewerOpen ? DOTS_IMAGE : DOTS_TAB;
    }
}
