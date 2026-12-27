package com.victor.victorcria;

/** Sistema visual único do app (linguagem moderna e minimalista):
 *  pacote Galeria Imersiva aprovado em 2026-12-25: espaçamento em grade de 8dp, raios de canto em
 *  degraus harmônicos (curvas/ovais consistentes, sem bolha),
 *  hierarquia tipográfica calma e métricas de ícone com respiro
 *  óptico. Lógica pura, testável na JVM.
 *
 *  Regra de ouro: nenhum componente inventa número próprio —
 *  raio, respiro e tamanho saem daqui (via Appearance.radiusFor,
 *  ButtonLayoutStandard e UiChrome), para o conjunto nunca ficar
 *  "muito unido ou muito separado": vizinhos respiram igual em
 *  menu, abas, submenus, loja, diálogos, botões e cartões. */
final class Design {
    private Design() { }

    // ---- espaçamento (grade de 4dp) -------------------------------
    static final int SPACE_XS = 4;
    static final int SPACE_S = 8;
    static final int SPACE_M = 12;
    static final int SPACE_L = 16;
    static final int SPACE_XL = 20;
    static final int SPACE_XXL = 24;
    static final int SPACE_XXXL = 32;

    /** Margem lateral padrão de página/cartão. */
    static final int PAGE_PAD_DP = SPACE_L; // margem lateral 16
    /** Respiro interno de cartão (horizontal/vertical). */
    static final int CARD_PAD_H_DP = SPACE_L;
    static final int CARD_PAD_V_DP = SPACE_L;
    /** Distância entre seções (maior que entre vizinhos: hierarquia
     *  se lê pelo respiro, não por linha nem bloco). */
    static final int SECTION_GAP_DP = SPACE_XXL;
    /** Respiro entre itens vizinhos de uma pilha/fileira. */
    static final int ITEM_GAP_DP = SPACE_M;
    static final int ROW_GAP_DP = SPACE_S;

    // ---- raios de canto (degraus, não valores soltos) -------------
    static final int RADIUS_XS = 10;  // amostras, selos pequenos
    static final int RADIUS_S = 14;   // chips, campos, itens
    static final int RADIUS_M = 22;   // cartão médio (pacote)
    static final int RADIUS_L = 26;   // degrau grande; cartão grande/capa usa CARD_LARGE_DP
    static final int RADIUS_XL = 28;  // diálogos e menu
    static final int POPUP_RADIUS_DP = 36; // janela unica GlassPopup
    static final int SHEET_RADIUS_DP = 36; // janela unica GlassPopup
    static final int TILE_RADIUS_DP = 24;  // tile elegante do ícone
    static final int CARD_LARGE_DP = 28; // cartão grande/capa (pacote)
    static final int CARD_MEDIUM_DP = RADIUS_M;
    static final int RADIUS_OVAL = 999; // cápsula/oval de verdade

    /** Degrau de raio para uma superfície que pedia baseDp: pedidos
     *  vizinhos (16/18/20) caem no mesmo degrau, então botões,
     *  cartões e itens de telas diferentes têm a mesma curva. */
    static int radiusTier(int baseDp) {
        if (baseDp <= 0) return 0;
        if (baseDp <= 7) return RADIUS_XS;
        if (baseDp <= 12) return RADIUS_S;
        if (baseDp <= 17) return RADIUS_M;
        if (baseDp <= 21) return RADIUS_L;
        if (baseDp <= 26) return RADIUS_XL;
        return RADIUS_XL + 4;
    }

    /** Um degrau abaixo (forma suave da loja): mesma família de
     *  curvas, só mais contida — nunca canto vivo no meio do resto. */
    static int radiusTierDown(int baseDp) {
        int tier = radiusTier(baseDp);
        if (tier <= RADIUS_XS) return Math.max(6, tier - 4);
        if (tier == RADIUS_S) return RADIUS_XS;
        if (tier == RADIUS_M) return RADIUS_S;
        if (tier == RADIUS_L) return RADIUS_M;
        return RADIUS_L;
    }

    // ---- tipografia calma ------------------------------------------
    // escala curta: legenda, secundário, corpo, título, destaque
    static final float TYPE_CAPTION = 12f;
    static final float TYPE_SECONDARY = 13f;
    static final float TYPE_BODY = 15f;
    static final float TYPE_TITLE = 17f;
    static final float TYPE_HEADLINE = 20f;
    static final float TYPE_DISPLAY = 24f;

    /** Encaixa um tamanho pedido na escala: tamanhos intermediários
     *  soltos (12,5 / 15,5 / 18 / 22) viram o degrau mais próximo,
     *  para a hierarquia ter poucos níveis legíveis. */
    static float typeSize(float requested) {
        float[] scale = {11f, TYPE_CAPTION, TYPE_SECONDARY, 14f,
                TYPE_BODY, TYPE_TITLE, TYPE_HEADLINE, TYPE_DISPLAY, 28f};
        float best = scale[0];
        for (float s : scale) {
            if (Math.abs(s - requested) < Math.abs(best - requested)) best = s;
        }
        return best;
    }

    /** Espaçamento entre letras por degrau: título aperta de leve,
     *  legenda abre de leve — o resto fica neutro. */
    static float letterSpacing(float sizeSp) {
        if (sizeSp >= TYPE_HEADLINE) return -0.02f;
        if (sizeSp >= TYPE_TITLE) return -0.012f;
        if (sizeSp <= TYPE_CAPTION) return 0.012f;
        return 0f;
    }

    /** Altura de linha respirável, igual em todo texto. */
    static final float LINE_SPACING = 1.18f;

    // ---- superfícies fosca/vidro (glassmorphism) ----------------
    /** Vidro fosco translúcido com borda clara fina de vidro
     *  (1dp, alfa adaptativo), brilho superior sutil e sombra
     *  suave — linguagem das referências do Victor. */
    static float surfaceDepth(boolean light) {
        return light ? 0.030f : 0.036f;
    }
    static final int FLOAT_ELEVATION_DP = 6;
    static final int GLASS_BORDER_DP = 1;
    static int glassBorderAlpha(boolean light) {
        return light ? 150 : 110;
    }
    /** Grade de funções: 2 colunas, 2 fileiras visíveis
     *  (2x2, pedido do Victor 2026-12-26), resto rolando. */
    static final int FUNCTION_GRID_COLUMNS = 2;
    static final int FUNCTION_GRID_ROWS = 2;
    /** Caixa de menus das abas (marcação do Victor,
     *  2026-12-26 02:08, caixa amarela no print dele):
     *  ~87% da largura e ~64% da altura da tela,
     *  CENTRADA, forma quadrada de cantos arredondados,
     *  PURA sem sombreados por baixo, ícones das opções
     *  se encaixando perfeitamente nela. Vale para
     *  TODAS as abas sem exceção: janela do ☰, camada
     *  de escolha e diálogos de opções saem daqui. */
    static final float WINDOW_WIDTH_FRACTION = 0.88f;
    static final float WINDOW_HEIGHT_FRACTION = 0.64f;
    /** Paisagem: a caixa usa quase a altura toda e a
     *  largura nasce da celula que cabe nas 2 fileiras
     *  (antes largura/altura saiam so das fracoes do
     *  retrato: em 873x393 a janela era 760x253 com
     *  celula de 358dp, uma fileira nao cabia nela). */
    static final float WINDOW_LANDSCAPE_HEIGHT_FRACTION = 0.92f;
    /** Reserva do cabecalho+rodape da janela (titulo,
     *  subtitulo e Inico do submenu, o mais alto dos
     *  tres usos): mesma caixa em submenu, escolha e
     *  dialogo, sem cada um inventar o tamanho. */
    static final int WINDOW_RESERVED_DP = 136;
    static final int WINDOW_PAD_DP = SPACE_L; // respiro interno
    static final int WINDOW_GAP_DP = ITEM_GAP_DP; // entre quadradinhos
    static final int FUNCTION_ICON_DP = 64; // ícone expandido
    static final int FUNCTION_ICON_MAX_DP = 76; // teto no quadrado
    static final float FUNCTION_TEXT_SP = 16f; // texto expandido
    /** Folha interna do menu (gaveta de abas): disposição
     *  aprovada preservada, ancorada embaixo. */
    static final int SHEET_MARGIN_DP = 14;
    static final int SHEET_BOTTOM_DP = 18;
    static final float SHEET_HEIGHT_FRACTION = 0.56f;

    /** Largura da caixa: fração da tela marcada por ele. */
    static int windowWidthDp(int screenWidthDp) {
        if (screenWidthDp <= 0) return 342;
        return Math.round(screenWidthDp * WINDOW_WIDTH_FRACTION);
    }

    /** Lado do quadradinho dentro da janela: quadrado de
     *  verdade (largura = altura), encolhendo junto em
     *  tela estreita sem virar retângulo. */
    static int functionCellDp(int screenWidthDp) {
        int inner = windowWidthDp(screenWidthDp)
                - WINDOW_PAD_DP * 2
                - WINDOW_GAP_DP * (FUNCTION_GRID_COLUMNS - 1);
        return Math.max(72, inner / FUNCTION_GRID_COLUMNS);
    }

    /** Altura da caixa: fração da tela marcada por ele,
     *  fixa em todas as abas (a grade rola por dentro
     *  quando há mais funções que as 2 fileiras). */
    static int windowHeightDp(int screenHeightDp, int itemCount,
                              int headerDp, int footerDp,
                              int cellDp) {
        if (screenHeightDp <= 0) return 562;
        return Math.round(screenHeightDp
                * WINDOW_HEIGHT_FRACTION);
    }

    static boolean windowLandscape(int screenWidthDp,
                                   int screenHeightDp) {
        return screenWidthDp > screenHeightDp
                && screenHeightDp > 0;
    }

    /** Altura da caixa ciente da orientacao: retrato e a
     *  fracao marcada (562 em 873); paisagem usa a
     *  fracao de paisagem para as 2 fileiras caberem. */
    static int windowHeightDp(int screenWidthDp,
                              int screenHeightDp) {
        if (screenHeightDp <= 0) return 562;
        return Math.round(screenHeightDp
                * (windowLandscape(screenWidthDp, screenHeightDp)
                        ? WINDOW_LANDSCAPE_HEIGHT_FRACTION
                        : WINDOW_HEIGHT_FRACTION));
    }

    /** Lado do quadradinho ciente da orientacao: retrato
     *  sai da largura marcada (149 em 393); paisagem sai
     *  da altura disponivel p/ 2 fileiras, nunca maior
     *  que o quadrado da largura. */
    static int functionCellDp(int screenWidthDp,
                              int screenHeightDp) {
        int byWidth = functionCellDp(screenWidthDp);
        if (!windowLandscape(screenWidthDp, screenHeightDp)) {
            return byWidth;
        }
        int gridH = windowHeightDp(screenWidthDp, screenHeightDp)
                - WINDOW_RESERVED_DP - WINDOW_PAD_DP * 2
                - WINDOW_GAP_DP * (FUNCTION_GRID_ROWS - 1);
        int byHeight = Math.max(72, gridH / FUNCTION_GRID_ROWS);
        return Math.min(byWidth, byHeight);
    }

    /** Largura da caixa ciente da orientacao: retrato e
     *  a fracao marcada (342 em 393); paisagem encolhe
     *  junto com a celula, centrada, sem virar faixa
     *  larga com quadradinho gigante dentro. */
    static int windowWidthDp(int screenWidthDp,
                             int screenHeightDp) {
        int byFraction = windowWidthDp(screenWidthDp);
        if (!windowLandscape(screenWidthDp, screenHeightDp)) {
            return byFraction;
        }
        int byCell = functionCellDp(screenWidthDp, screenHeightDp)
                * FUNCTION_GRID_COLUMNS
                + WINDOW_GAP_DP * (FUNCTION_GRID_COLUMNS - 1)
                + WINDOW_PAD_DP * 2;
        return Math.min(byFraction, byCell);
    }

    /** Icone da celula: expandido (64) na celula do
     *  retrato; na celula menor da paisagem encolhe
     *  junto p/ icone+nome caberem no quadrado. */
    static int functionIconDp(int cellDp) {
        return Math.max(40,
                Math.min(FUNCTION_ICON_DP, cellDp - 42));
    }

    /** Teto do icone ja escalado pelos controles da
     *  loja: retrato mantem o teto de sempre; celula
     *  menor teto menor, sem vazar do quadrado. */
    static int functionIconCapDp(int cellDp, int scaledMaxDp) {
        return Math.min(scaledMaxDp,
                Math.max(40, cellDp - 42));
    }

    // ---- bordas: borda de vidro fina, nunca moldura dura ------
    static final int ACTION_BORDER_DP = GLASS_BORDER_DP;
    static final int ICON_BORDER_DP = GLASS_BORDER_DP;
    static int actionBorderDp(boolean iconOnly) {
        return GLASS_BORDER_DP;
    }
    /** Botão de ação mora sobre tile/cartão de vidro elegante. */
    static final boolean LOOSE_ACTION_BUTTON = false;
    static int actionBorderAlpha(boolean selected) {
        return selected ? 170 : 110;
    }

    // ---- ícones ------------------------------------------------------
    /** Escala óptica do glifo dentro da caixa: respiro em volta do
     *  desenho (antes 1,30 enchia a caixa e o ícone gritava). */
    static final float ICON_OPTICAL_SCALE = 1.16f;
    /** Distância ícone→texto dentro do botão. */
    static final int ICON_TEXT_GAP_DP = SPACE_S;
    /** Tamanhos de glifo por contexto: ícone grande o bastante
     *  para mandar na célula (antes sobrava mais borda que
     *  ícone) e o selecionado sempre maior que o normal, no
     *  menu, nos menus e onde couber. */
    static final int ICON_BIG_DP = 42;
    static final int ICON_BIG_SELECTED_DP = 50;
    static final int ICON_CHIP_DP = 34;
    static final int ICON_CHIP_SELECTED_DP = 40;
    static final int ICON_ONLY_DP = 50;
    static final int ICON_ONLY_SELECTED_DP = 58;
    static final int ICON_CHIP_ONLY_DP = 46;
    static final int ICON_CHIP_ONLY_SELECTED_DP = 52;
    /** Botao de 3 listras: tamanho, margem do canto,
     *  elevacao e respiro de fim de conteudo p/ o ultimo
     *  item nao nascer atras dele (64+12+20=96). Uma
     *  fonte so: GlassNavBar, Loja, Perfil e grade. */
    static final int STRIPES_SIZE_DP = 64;
    static final int STRIPES_MARGIN_DP = 12;
    static final int STRIPES_ELEVATION_DP = 20;
    static final int STRIPES_CLEARANCE_DP = 96;
    /** Icone dentro do tile das 3 listras: respiro de
     *  4dp de cada lado, sem o glifo vazar do tile nos
     *  tamanhos grandes da loja. */
    static int stripesIconCapDp(int tileDp) {
        return Math.max(32, tileDp - 8);
    }

    /** Menu (botão inferior/casinha): normal e selecionado. */
    static final int ICON_NAV_DP = 54;
    static final int ICON_NAV_SELECTED_DP = 72;
    /** Últimos acessos: ícone grande preenchendo a área vazia
     *  do cartão; nome/subtítulo continuam embaixo, no canto. */

    /** Tamanho base do glifo do botão pela fábrica comum. */
    static int iconBaseDp(boolean big, boolean iconOnly,
                          boolean selected) {
        if (iconOnly) {
            if (big) return selected ? ICON_ONLY_SELECTED_DP
                    : ICON_ONLY_DP;
            return selected ? ICON_CHIP_ONLY_SELECTED_DP
                    : ICON_CHIP_ONLY_DP;
        }
        if (big) return selected ? ICON_BIG_SELECTED_DP
                : ICON_BIG_DP;
        return selected ? ICON_CHIP_SELECTED_DP : ICON_CHIP_DP;
    }

    /** Abas/menus/submenus: escala própria, separada do menu. */
    static int iconDp(boolean big, boolean iconOnly,
                      boolean selected, int tabPercent) {
        return VisualTuning.scaleDp(
                iconBaseDp(big, iconOnly, selected), tabPercent);
    }

    static int tabIconDp(int baseDp, int tabPercent) {
        return VisualTuning.scaleDp(baseDp, tabPercent);
    }

    /** Menu: escala própria; selecionada maior que as outras. */
    static int navIconDp(boolean selected, int navPercent) {
        return VisualTuning.scaleDp(selected
                        ? ICON_NAV_SELECTED_DP : ICON_NAV_DP,
                navPercent);
    }

    /** Últimos acessos: ajuste próprio, sem misturar com
     *  menu nem abas/menus. */
}
