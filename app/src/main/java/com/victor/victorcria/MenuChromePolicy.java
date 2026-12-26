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

    /** Barra inferior estilo Telegram (reformulacao
     *  Pinterest+Telegram): visivel nas abas e detalhes
     *  comuns; some onde ha chrome proprio ou imersao
     *  (inicio, menu aberto, site, visualizador, leitor,
     *  tela cheia, prancheta cheia, selecao/reorganizar). */
    static boolean telegramBarVisible(boolean splash,
            boolean menuOpen, boolean site, boolean viewer,
            boolean reader, boolean fullscreen,
            boolean boardFullscreen, boolean selecting) {
        return !splash && !menuOpen && !site && !viewer
                && !reader && !fullscreen && !boardFullscreen
                && !selecting;
    }

    // tamanho da janela 2x2 mora so no Design
    // (windowWidthDp/windowHeightDp/functionCellDp,
    // retrato e paisagem): sem segunda regra aqui.
}
