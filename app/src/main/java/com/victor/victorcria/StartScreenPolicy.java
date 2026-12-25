package com.victor.victorcria;

/** Regras puras da nova tela inicial: hero dividido, capa que
 *  esmaece em TODAS as bordas ate transparencia real mesclando
 *  com o fundo desfocado, painel de abas descendo de cima
 *  ocupando quase toda a tela (celulas com altura que cabe, sem
 *  cortar a ultima fileira) e rodape grande que se transforma
 *  com o painel aberto. A tela inicial e o hub sustentado do
 *  app: abre o app, recebe o voltar da raiz e e o "Abas do
 *  app" do submenu — o menu antigo em tela cheia vira camada
 *  interna (reordenar/acoes), nao o padrao. Sem Android, para
 *  a geometria/alfa serem testaveis na JVM. */
final class StartScreenPolicy {
    private StartScreenPolicy() { }

    static final float SPLIT_FRACTION = 0.52f;
    static final float PANEL_FRACTION = 0.93f;
    static final float PANEL_FADE_START = 0.86f;
    static final int PANEL_TOP_ALPHA = 248;

    static final int FOOTER_HERO = 0;
    static final int FOOTER_PANEL = 1;

    // modos da tela inicial sustentada
    /** Abertura do app: hero sem voltar (nao age atras dela). */
    static final int MODE_OPEN = 0;
    /** Camada sobre o submenu: voltar do hero retorna ao acesso
     *  anterior, sem navegar. */
    static final int MODE_HUB_LAYER = 1;
    /** Base da navegacao (voltar da raiz): voltar do hero pede
     *  a confirmacao de saida, como o antigo menu-base. */
    static final int MODE_HUB_BASE = 2;

    static final int HERO_BACK_SWALLOW = 0;
    static final int HERO_BACK_RETURN = 1;
    static final int HERO_BACK_CONFIRM_EXIT = 2;

    static int heroBackAction(int mode) {
        if (mode == MODE_HUB_LAYER) return HERO_BACK_RETURN;
        if (mode == MODE_HUB_BASE) return HERO_BACK_CONFIRM_EXIT;
        return HERO_BACK_SWALLOW;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float smooth(float v) {
        float x = clamp01(v);
        return x * x * (3f - 2f * x);
    }

    /** Alfa horizontal da capa em x (0 esquerda, 1 direita):
     *  transparente real nas duas bordas laterais, solida no
     *  comeco e esmaecendo ate sumir na direita, revelando o
     *  fundo desfocado atras dela — sem borda a mostra. */
    static int coverAlphaX(float x) {
        float u = clamp01(x);
        // fades longos: fade curto + gradiente linear deixava
        // a borda da capa a mostra contra o fundo desfocado
        float in = smooth(u / 0.18f);
        float out = 1f - smooth((u - 0.38f) / 0.62f);
        return Math.round(255f * Math.min(in, out));
    }

    /** Alfa vertical da capa em y (0 topo, 1 fim): transparente
     *  real no topo e no fim, solida no meio — a capa mescla em
     *  blur com o fundo desfocado e com a forma de baixo, sem
     *  corte seco em nenhuma borda. */
    static int coverAlphaY(float y) {
        float u = clamp01(y);
        float in = smooth(u / 0.16f);
        float out = 1f - smooth((u - 0.52f) / 0.48f);
        return Math.round(255f * Math.min(in, out));
    }

    /** Alfa da capa no ponto (x, y): produto dos dois fades, 0
     *  em qualquer borda e cheio so no miolo solido. */
    static int coverAlpha(float x, float y) {
        return Math.round(coverAlphaX(x) * coverAlphaY(y) / 255f);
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

    /** Ondas da divisao, subidas e engrossadas a pedido dele:
     *  centros ACIMA da linha que divide a tela (antes ficavam
     *  abaixo dela, finas, e o recorte da capa aparecia), faixa
     *  grossa o bastante para passar por tras da foto de perfil
     *  e cobrir esse recorte, sem descer sobre nome/foco/data.
     *  Fracoes da altura da tela, para acompanhar retrato e
     *  paisagem sem numero magico em dp. */
    static final float[] WAVE_CENTER_FRACTIONS = {-0.052f, -0.020f};
    static final float[] WAVE_THICKNESS_FRACTIONS = {0.046f, 0.058f};
    static final int[] WAVE_ALPHAS = {150, 118};
    /** Alfa nas pontas: nao some de vez, senao o recorte da
     *  capa volta a aparecer nas bordas laterais. */
    static final float WAVE_EDGE_ALPHA_FRACTION = 0.45f;

    static float waveBandTopFraction(int band) {
        return SPLIT_FRACTION + WAVE_CENTER_FRACTIONS[band]
                - WAVE_THICKNESS_FRACTIONS[band] / 2f;
    }

    static float waveBandBottomFraction(int band) {
        return SPLIT_FRACTION + WAVE_CENTER_FRACTIONS[band]
                + WAVE_THICKNESS_FRACTIONS[band] / 2f;
    }

    static int waveEdgeAlpha(int band) {
        return Math.round(WAVE_ALPHAS[band]
                * WAVE_EDGE_ALPHA_FRACTION);
    }

    /** Com a previa da aba aberta (VICTOR 001), as ondulacoes
     *  descem para a borda inferior da previa: a faixa de cima
     *  termina logo acima dessa borda e a de baixo a atravessa
     *  e termina logo abaixo, emoldurando/cobrindo a borda em
     *  vez de atravessarem o meio da previa. Atras das ondas
     *  vai o desfoque das bordas da previa (copia desfocada
     *  maior que ela), ocultando o corte. Sem previa, desloca-
     *  mento zero: as ondas voltam a cobrir o recorte da capa
     *  atras da foto, como antes. */
    static float wavePreviewOffsetFraction(
            float previewBottomFraction) {
        return Math.max(0f, previewBottomFraction - 0.505f);
    }

    static float wavePreviewBandTopFraction(int band,
            float previewBottomFraction) {
        return waveBandTopFraction(band)
                + wavePreviewOffsetFraction(previewBottomFraction);
    }

    static float wavePreviewBandBottomFraction(int band,
            float previewBottomFraction) {
        return waveBandBottomFraction(band)
                + wavePreviewOffsetFraction(previewBottomFraction);
    }

    /** Esmaecido da borda inferior da previa: solido ate aqui
     *  e transparente real no fim, revelando ondas + desfoque
     *  atras dela em vez do corte arredondado opaco. */
    static final float PREVIEW_FADE_BOTTOM_START = 0.74f;
    /** Quanto o desfoque de borda passa da previa para baixo
     *  (dp), para o corte sumir dentro dele. */
    static final int PREVIEW_EDGE_BLUR_EXTRA_DP = 64;

    /** Altura de cada celula da grade do painel, em dp: todas as
     *  fileiras cabem no painel sem rolar nem cortar a ultima
     *  (o rotulo de duas linhas, ex. "Historico de links", tem
     *  altura de verdade). Teto para nao esticar em tela alta;
     *  piso para paisagem/tela baixa rolar com celula legivel. */
    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip) {
        return panelCellHeightDp(screenHeightDp, rows, reorderChip,
                VisualTuning.ICON_DEFAULT_PERCENT);
    }

    /** Celula do painel com o ajuste de tamanho das abas: no
     *  teto do slider o icone selecionado e grande e a celula
     *  cresce com ele (a grade rola) — nunca corta o glifo nem
     *  sobrepoe o rotulo. No padrao, cabe inteiro sem rolar. */
    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip, int tabPercent) {
        return panelCellHeightDp(screenHeightDp, rows, reorderChip,
                tabPercent, 360);
    }

    /** Icone mostrado na celula do painel (meia tela): limita
     *  a largura real da celula com respiro — no teto do
     *  slider ele nao vaza para a celula vizinha. */
    static int panelIconDp(int tabPercent, int screenWidthDp) {
        int cellW = Math.max(96, screenWidthDp / 2 - 28);
        return IconFitPolicy.fitDp(
                Design.iconDp(true, false, true, tabPercent),
                cellW, Integer.MAX_VALUE / 2, 8);
    }

    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip, int tabPercent,
                                 int screenWidthDp) {
        if (rows <= 0) return 84;
        int panelDp = Math.round(screenHeightDp * PANEL_FRACTION);
        // topo 24 + titulo/dica ~54 + respiro do rodape 76
        int reserved = 24 + 54 + 76 + (reorderChip ? 56 : 0);
        int gaps = (rows - 1) * 10;
        int cell = (panelDp - reserved - gaps) / rows;
        int fit = Math.max(68, Math.min(92, cell));
        int icon = panelIconDp(tabPercent, screenWidthDp);
        int cellW = Math.max(96, screenWidthDp / 2 - 28);
        // rotulo ao lado se couber; senao embaixo, e a celula
        // cresce com os dois (a grade rola) sem sobrepor
        boolean labelBelow = icon + Design.ICON_TEXT_GAP_DP + 64
                > cellW - 16;
        int needed = IconFitPolicy.cellHeightFor(icon, 8,
                labelBelow, 40);
        return Math.max(fit, needed);
    }

    /** Rodape da tela inicial: botoes grandes, o do centro
     *  (Menu) maior que os dos lados (Loja/Backup; no painel,
     *  Voltar/Submenus). */
    static int footerIconDp(boolean center) {
        return center ? 78 : 64;
    }

    static int footerButtonWidthDp(boolean center) {
        return center ? 122 : 104;
    }

    static int footerButtonHeightDp(boolean center) {
        return center ? 104 : 92;
    }

    static int footerMode(boolean panelOpen) {
        return panelOpen ? FOOTER_PANEL : FOOTER_HERO;
    }

    /** Toque numa aba do painel entra DIRETO nela, num toque
     *  so (pedido dele: nada de clicar duas vezes para acessar
     *  uma aba). Os submenus da aba em uso ficam no botao
     *  Submenus do rodape do painel e no ☰ da propria aba. */
    static boolean tapEntersTab(int selectedTab, int tappedTab) {
        return tappedTab >= 0;
    }

    static final int MENU_TAP_OPEN_PANEL = 0;
    static final int MENU_TAP_CLOSE_TO_HERO = 1;

    /** Botao Menu da tela inicial: primeiro toque abre o
     *  painel de abas; segundo toque FECHA o painel e volta
     *  a tela inicial (hero) — nunca entra na aba selecionada
     *  (era assim que caia em Pastas sem ele pedir). */
    static int menuTapAction(boolean panelOpen) {
        return panelOpen ? MENU_TAP_CLOSE_TO_HERO
                : MENU_TAP_OPEN_PANEL;
    }

    static final int BACKUP_TAP_ENTER_BACKUP = 0;
    static final int BACKUP_TAP_SUBMENUS = 1;

    /** Botao Backup da tela inicial: no hero entra DIRETO nas
     *  opcoes de backup (aba Backup), sem passar pelo painel
     *  de abas — era o painel que abria, com Backup so
     *  selecionado. Com o painel aberto o mesmo botao vira
     *  Submenus da aba selecionada, como ja era. */
    static int backupTapAction(boolean panelOpen) {
        return panelOpen ? BACKUP_TAP_SUBMENUS
                : BACKUP_TAP_ENTER_BACKUP;
    }

    static int clampTab(int tab, int tabCount, int fallback) {
        return tab >= 0 && tab < tabCount ? tab : fallback;
    }
}
