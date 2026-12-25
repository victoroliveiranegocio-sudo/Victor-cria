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
