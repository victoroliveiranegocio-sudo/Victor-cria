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

    /** Grade de abas DISTRIBUÍDA pelo painel (3.48.4, print
     *  dele: 12 abas espremidas na metade de cima, vazio em
     * baixo e Menu perdido): a célula não tem mais o teto de
     *  92dp que encolhia a grade — célula e respiro uniforme
     *  entre fileiras dividem a altura real do painel até
     *  perto do rodapé, em qualquer tela. Tela baixa/paisagem
     *  mantém o piso legível e a grade rola. */
    static final int PANEL_CELL_MAX_DP = 136;
    static final int PANEL_ROW_GAP_MAX_DP = 34;
    static final int PANEL_ROW_GAP_MIN_DP = 12;

    private static int panelAvailableDp(int screenHeightDp, int rows,
                                        boolean reorderChip) {
        int panelDp = Math.round(screenHeightDp * PANEL_FRACTION);
        // topo 24 + titulo/dica ~54 + respiro do rodape 76
        int reserved = 24 + 54 + 76 + (reorderChip ? 56 : 0);
        return Math.max(0, panelDp - reserved);
    }

    /** Altura de cada celula da grade do painel, em dp: todas
     *  as fileiras + respiros uniformes ocupam o painel sem
     *  vazio embaixo nem cortar a ultima fileira (o rotulo de
     *  duas linhas, ex. "Historico de links", tem altura de
     *  verdade). Piso para paisagem/tela baixa rolar. */
    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip) {
        return panelCellHeightDp(screenHeightDp, rows, reorderChip,
                VisualTuning.ICON_DEFAULT_PERCENT);
    }

    /** Celula do painel com o ajuste de tamanho das abas: no
     *  teto do slider o icone selecionado e grande e a celula
     *  cresce com ele (a grade rola) — nunca corta o glifo nem
     *  sobrepoe o rotulo. No padrao, distribui e cabe inteiro. */
    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip, int tabPercent) {
        return panelCellHeightDp(screenHeightDp, rows, reorderChip,
                tabPercent, 360);
    }

    /** Icone mostrado na celula do painel: limita a largura
     *  real da celula com respiro — no teto do slider ele nao
     *  vaza para a celula vizinha. */
    static int panelIconDp(int tabPercent, int screenWidthDp) {
        int cellW = Math.max(72, screenWidthDp / 3 - 24);
        return IconFitPolicy.fitDp(
                Design.iconDp(true, false, true, tabPercent),
                cellW, Integer.MAX_VALUE / 2, 8);
    }

    /** Tile pequeno elegante do ícone dentro do card da aba. */
    static int panelTileDp(int tabPercent, int screenWidthDp) {
        int cellW = Math.max(72, screenWidthDp / 3 - 24);
        int scaled = Math.round(62f * VisualTuning
                .clampIconPercent(tabPercent)
                / VisualTuning.ICON_DEFAULT_PERCENT);
        return Math.max(52, Math.min(cellW - 20, scaled));
    }

    static int panelCellHeightDp(int screenHeightDp, int rows,
                                 boolean reorderChip, int tabPercent,
                                 int screenWidthDp) {
        if (rows <= 0) return 96;
        int available = panelAvailableDp(screenHeightDp, rows,
                reorderChip);
        int gaps = Math.max(0, rows - 1);
        int cell = (available - gaps * 18) / rows;
        cell = Math.max(76, Math.min(PANEL_CELL_MAX_DP, cell));
        // sobra depois do respiro máximo volta p/ a célula:
        // a grade encosta no rodapé, sem vazio embaixo
        int leftover = available - rows * cell
                - gaps * PANEL_ROW_GAP_MAX_DP;
        if (leftover > 0) cell += leftover / rows;
        // conteúdo real no teto do slider: tile + nome; no
        // padrão quem manda é a distribuição (tela baixa
        // encolhe o tile dentro da célula, sem estourar)
        int needed = tabPercent > VisualTuning.ICON_DEFAULT_PERCENT
                ? panelTileDp(tabPercent, screenWidthDp) + 54 : 0;
        return Math.max(cell, needed);
    }

    /** Respiro uniforme entre fileiras da grade de abas: o
     *  que sobra do painel depois das células, igual entre
     *  todas as fileiras (nunca um vazio só embaixo). */
    static int panelRowGapDp(int screenHeightDp, int rows,
                             boolean reorderChip, int tabPercent,
                             int screenWidthDp) {
        if (rows <= 1) return 0;
        int available = panelAvailableDp(screenHeightDp, rows,
                reorderChip);
        int cell = panelCellHeightDp(screenHeightDp, rows,
                reorderChip, tabPercent, screenWidthDp);
        int gap = (available - rows * cell) / (rows - 1);
        return Math.max(PANEL_ROW_GAP_MIN_DP,
                Math.min(PANEL_ROW_GAP_MAX_DP, gap));
    }

    /** Rodape da tela inicial: botoes grandes, o do centro
     *  (Menu) maior que os dos lados (Loja/Backup; no painel,
     *  Voltar/Submenus). */
    static int footerIconDp(boolean center) {
        // icone solto monocromatico, sem tile (3.51.2)
        return center ? 42 : 36;
    }

    static int footerButtonWidthDp(boolean center) {
        return center ? 84 : 76;
    }

    static int footerButtonHeightDp(boolean center) {
        return center ? 64 : 56;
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
