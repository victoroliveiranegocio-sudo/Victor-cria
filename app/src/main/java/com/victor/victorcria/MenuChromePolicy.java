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
    // abas lado a lado, selecionada sobe crescendo e o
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

    // VICTOR 001: rodape substitui os 3 botoes do hero e
    // comeca pela casinha (inicio), como ele pediu de volta
    // no video de 25/12: sem previa a casinha e a
    // selecionada; tocar/deslizar ate uma aba mostra o
    // conteudo real dela no espaco da capa; tocar de novo
    // entra expandindo; casinha retorna a tela inicial com
    // a animacao reversa (encolhe ate a previa).
    static final int WAVE_HOME = -2;
    static final int WAVE_TAP_PREVIEW = 0;
    static final int WAVE_TAP_ENTER = 1;
    static final int WAVE_TAP_SWITCH = 2;
    static final int WAVE_TAP_HOME = 3;

    // Rodape ocultavel (pedido dele 25/12): rolando o
    // conteudo para baixo, o rodape se oculta para nao
    // esconder funcoes atras dele; retorna rolando para
    // cima (movimento) ou pelo botao de retorno no canto
    // inferior esquerdo. dy > 0 = conteudo subindo.
    static final int WAVE_FOOTER_KEEP = 0;
    static final int WAVE_FOOTER_HIDE = 1;
    static final int WAVE_FOOTER_SHOW = 2;

    static int waveFooterScrollAction(boolean hidden,
            int accumulatedDyPx, int thresholdPx) {
        int limit = Math.max(1, thresholdPx);
        if (!hidden && accumulatedDyPx >= limit) {
            return WAVE_FOOTER_HIDE;
        }
        if (hidden && accumulatedDyPx <= -limit) {
            return WAVE_FOOTER_SHOW;
        }
        return WAVE_FOOTER_KEEP;
    }

    static int waveSelected(boolean splash, int tab,
            int previewTab) {
        if (!splash) return tab;
        return previewTab >= 0 ? previewTab : WAVE_HOME;
    }

    /** Regresso a tela de selecao de onde parou (pedido
     *  dele 25/12): voltando de uma aba, a previa inicial
     *  ja e a aba em que estava, para o primeiro sync do
     *  hero nao selecionar a casinha e rolar o rodape
     *  para o inicio antes do reverso mostrar a previa.
     *  Abertura do app (sem aba de retorno) segue na
     *  casinha; estilo atual nao tem previa de rodape. */
    static int waveInitialPreviewTab(boolean waveFooter,
            int reverseTab) {
        return waveFooter && reverseTab >= 0
                ? reverseTab : -1;
    }

    /** Posicao da fileira preservada: selecao que nao
     *  mudou nao recentraliza a fileira (era o rodape
     *  rolando para o inicio/centro a cada retorno e a
     *  cada sync); so troca de selecao ou remontagem
     *  (centered=false) rola ate a aba. */
    static boolean waveKeepFooterScroll(int prevTab,
            int selectedTab, boolean centered) {
        return centered && prevTab == selectedTab;
    }

    /** Toque no icone do rodape: hero sem previa daquela
     *  aba = mostrar previa; hero com a previa dela = entrar
     *  (segundo toque); dentro de uma aba = trocar direto. */
    static int waveTapAction(boolean splash, int previewTab,
            int tab) {
        if (tab == WAVE_HOME) return WAVE_TAP_HOME;
        if (!splash) return WAVE_TAP_SWITCH;
        return tab == previewTab
                ? WAVE_TAP_ENTER : WAVE_TAP_PREVIEW;
    }

    /** Fracao da expansao/reverso da previa (suave nas
     *  duas pontas, um relogio so a 1x). */
    static float waveExpandFraction(float t) {
        float u = Math.max(0f, Math.min(1f, t));
        return u * u * (3f - 2f * u);
    }

    /** Escala vertical da expansao da previa da capa ate a
     *  tela inteira, suave nas duas pontas (1x). */
    static float wavePreviewExpandScale(float t,
            float fullScale) {
        float u = Math.max(0f, Math.min(1f, t));
        float smooth = u * u * (3f - 2f * u);
        float full = Math.max(1f, fullScale);
        return 1f + (full - 1f) * smooth;
    }

    /** Rodape ondulado nas abas E na tela inicial (no lugar
     *  dos 3 botoes do hero): na tela inicial ele e a
     *  navegacao e aparece SEMPRE, mesmo com site/PDF/
     *  imagem/tela cheia/selecao abertos atras do hub
     *  (voltar dos links pela casinha deixava o hero sem
     *  botoes do rodape). Fora do hero some so em
     *  superficie pesada, tela cheia e selecao. */
    static boolean waveBarVisible(int style, boolean splash,
            boolean heavy, boolean fullscreen, boolean mode) {
        return waveFooter(style) && (splash
                || (!heavy && !fullscreen && !mode));
    }

    /** Alfa do gradiente do rodape em y (0 topo, 1 fim):
     *  transparencia real no topo, corpo no fim. */
    static int footerGradientAlpha(float y) {
        float u = Math.max(0f, Math.min(1f, y));
        float smooth = u * u * (3f - 2f * u);
        // comeco lento (smoothstep puro): a borda de cima
        // nasce em transparencia real e o corpo so fecha
        // no fim da faixa -- sqrt subia rapido demais e a
        // borda lia como corte duro de barra solida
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

    /** Crescimento do icone selecionado do rodape: sem
     *  borda/circulo atras, o proprio icone cresce do
     *  tamanho normal ate o de selecao na mesma curva
     *  suave da subida/recorte (um relogio so). Escala
     *  da view (GPU), sem recriar bitmap por quadro. */
    static float waveIconGrowScale(int normalDp,
            int selectedDp, float t) {
        if (normalDp <= 0 || selectedDp <= normalDp) {
            return 1f;
        }
        float ratio = Math.min(1.45f,
                (float) selectedDp / normalDp);
        return 1f + (ratio - 1f) * bubbleLift(t);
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

    // Geometria contida do rodape VICTOR 001: a bolha
    // cresce com o ajuste de tamanho do menu ate um teto
    // que cabe na barra, o icone mostrado e proporcional
    // dentro dela (respiro dos dois lados) e a celula/
    // altura da barra acompanham. Sem isso, a 133% o icone
    // pedido (72/96dp) estourava a celula fixa de 58dp e
    // nascia cortado em fatias, bolha inclusa.
    static final int WAVE_BUBBLE_PAD_DP = 12;
    static final int WAVE_BUBBLE_MAX_DP = 88;

    static int waveBubbleDp(int selectedIconReqDp) {
        return Math.max(56, Math.min(WAVE_BUBBLE_MAX_DP,
                selectedIconReqDp + WAVE_BUBBLE_PAD_DP));
    }

    /** Icone inteiro dentro da bolha/celula, em qualquer
     *  tamanho do ajuste: selecionada limitada pela bolha,
     *  as outras na mesma proporcao (nunca cortadas). */
    static int waveIconDp(boolean selected, int iconReqDp,
            int selectedIconReqDp) {
        int bubble = waveBubbleDp(selectedIconReqDp);
        int selShown = bubble - WAVE_BUBBLE_PAD_DP;
        if (selected || selectedIconReqDp <= 0) return selShown;
        return Math.max(1, Math.round(iconReqDp
                * (float) selShown / selectedIconReqDp));
    }

    static int waveCellDp(int selectedIconReqDp) {
        return Math.max(76,
                waveBubbleDp(selectedIconReqDp) + 12);
    }

    /** Altura da barra: margem do salto + bolha + rotulo
     *  + respiro de baixo, sem cortar nada. */
    static int waveBarHeightDp(int selectedIconReqDp) {
        return waveBubbleDp(selectedIconReqDp) + 46;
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
