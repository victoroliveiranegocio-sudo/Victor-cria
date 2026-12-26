package com.victor.victorcria;

/** Regra pura do chrome (correcao do Victor, 2026-12-26):
 *  rodape Pinterest presente e reconhecivel em todas as
 *  paginas de navegacao (inclusive tela inicial e com a
 *  lista de abas/caixa de funcoes abertas, sem ser coberto);
 *  menu so textos em lista, sem caixa/tile/pilula atras. */
final class MenuChromePolicy {
    private MenuChromePolicy() { }

    static final int DOTS_TAB = 0;
    static final int DOTS_IMAGE = 1;

    // rodape no tamanho/legibilidade do Pinterest (ref-13/15):
    // icone grande monocromatico + rotulo legivel embaixo
    static final int FOOTER_BAR_HEIGHT_DP = 76;
    static final int FOOTER_BAR_MARGIN_DP = 10;
    static final int FOOTER_ICON_DP = 34;
    static final int FOOTER_AVATAR_DP = 36;
    static final float FOOTER_LABEL_SP = 11.5f;
    // acima da splash (32) e do menu (24): nunca coberto
    static final int FOOTER_ELEVATION_DP = 40;

    /** Um so botao de opcoes: imagem aberta = opcoes da
     *  imagem; senao, opcoes da aba/pasta em uso. */
    static int dotsAction(boolean viewerOpen) {
        return viewerOpen ? DOTS_IMAGE : DOTS_TAB;
    }

    /** Rodape presente nas paginas de navegacao: tela
     *  inicial e menu aberto NAO escondem o rodape. Some so
     *  onde ha chrome proprio/imersao (site, visualizador,
     *  leitor, tela cheia, prancheta cheia, selecao). */
    static boolean telegramBarVisible(boolean splash,
            boolean menuOpen, boolean site, boolean viewer,
            boolean reader, boolean fullscreen,
            boolean boardFullscreen, boolean selecting) {
        return !site && !viewer && !reader && !fullscreen
                && !boardFullscreen && !selecting;
    }

    /** Lista de abas e caixa de funcoes: so texto em lista,
     *  nenhuma caixa/tile/pilula atras do botao. */
    static boolean menuRowHasBox() { return false; }
}
