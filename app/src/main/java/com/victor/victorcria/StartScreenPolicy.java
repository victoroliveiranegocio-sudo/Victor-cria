package com.victor.victorcria;

/** Regras puras da nova tela inicial: hero dividido, capa que
 *  esmaece da esquerda para a direita ate transparencia real,
 *  painel de abas descendo de cima ocupando quase toda a tela e
 *  rodapé que se transforma com o painel aberto. Sem Android,
 *  para a geometria/alfa serem testaveis na JVM. */
final class StartScreenPolicy {
    private StartScreenPolicy() { }

    static final float SPLIT_FRACTION = 0.52f;
    static final float PANEL_FRACTION = 0.93f;
    static final float PANEL_FADE_START = 0.80f;
    static final int PANEL_TOP_ALPHA = 248;

    static final int FOOTER_HERO = 0;
    static final int FOOTER_PANEL = 1;

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float smooth(float v) {
        float x = clamp01(v);
        return x * x * (3f - 2f * x);
    }

    /** Alfa da capa em x (0 esquerda, 1 direita): imagem solida
     *  no comeco e transparente de verdade na borda direita,
     *  revelando o fundo desfocado atras dela. */
    static int coverAlpha(float x) {
        float u = (clamp01(x) - 0.30f) / 0.70f;
        return Math.round(255f * (1f - smooth(u)));
    }

    /** Alfa do painel em y (0 topo, 1 fim): cheio ate perto do
     *  rodape e sumindo em gradiente ate 0, deixando os botoes
     *  do rodape a mostra atraves do fim transparente. */
    static int panelAlpha(float y) {
        float x = clamp01(y);
        if (x <= PANEL_FADE_START) return PANEL_TOP_ALPHA;
        float u = (x - PANEL_FADE_START) / (1f - PANEL_FADE_START);
        return Math.round(PANEL_TOP_ALPHA * (1f - smooth(u)));
    }

    static int panelHeightPx(int screenHeightPx) {
        if (screenHeightPx <= 0) return 0;
        return Math.round(screenHeightPx * PANEL_FRACTION);
    }

    static int splitYPx(int screenHeightPx) {
        if (screenHeightPx <= 0) return 0;
        return Math.round(screenHeightPx * SPLIT_FRACTION);
    }

    static int footerMode(boolean panelOpen) {
        return panelOpen ? FOOTER_PANEL : FOOTER_HERO;
    }

    /** Toque numa aba do painel: a primeira vez seleciona (para
     *  o botao de expandir mostrar os submenus dela); tocar de
     *  novo na ja selecionada entra nela. */
    static boolean tapEntersTab(int selectedTab, int tappedTab) {
        return selectedTab == tappedTab;
    }

    static int clampTab(int tab, int tabCount, int fallback) {
        return tab >= 0 && tab < tabCount ? tab : fallback;
    }
}
