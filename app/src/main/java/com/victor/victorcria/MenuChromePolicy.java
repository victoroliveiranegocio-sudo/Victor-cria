package com.victor.victorcria;

/** Regra pura do menu atual: popup menor que a tela so com
 *  submenus da tela em uso (sem cascata, sem desenhos, so
 *  texto), casinha/Início no fim do popup e um so botao de
 *  3 listras no canto inferior direito dentro das abas. */
final class MenuChromePolicy {
    private MenuChromePolicy() { }

    static final int DOTS_TAB = 0;
    static final int DOTS_IMAGE = 1;

    /** Um so botao de opcoes: imagem aberta = opcoes da
     *  imagem; senao, opcoes da aba/pasta em uso. */
    static int dotsAction(boolean viewerOpen) {
        return viewerOpen ? DOTS_IMAGE : DOTS_TAB;
    }

    /** Altura do popup enquadrada na tela, menor que ela:
     *  margens cabem dentro da altura, sem cortar o cartao. */
    static int popupFrameHeightDp(int screenHeightDp,
            int topMarginDp, int bottomMarginDp) {
        if (screenHeightDp <= 0) return 640;
        int fit = screenHeightDp - Math.max(0, topMarginDp)
                - Math.max(0, bottomMarginDp);
        int wanted = Math.round(screenHeightDp * 0.88f);
        return Math.max(240, Math.min(860,
                Math.min(wanted, fit)));
    }
}
