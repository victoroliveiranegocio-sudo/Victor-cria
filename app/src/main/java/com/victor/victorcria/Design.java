package com.victor.victorcria;

/** Sistema visual único do app (linguagem moderna e minimalista):
 *  escala de espaçamento em grade de 4dp, raios de canto em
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
    static final int PAGE_PAD_DP = SPACE_XL;
    /** Respiro interno de cartão (horizontal/vertical). */
    static final int CARD_PAD_H_DP = SPACE_XL;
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
    static final int RADIUS_M = 18;   // botões, cartões
    static final int RADIUS_L = 22;   // cartões grandes, capas
    static final int RADIUS_XL = 28;  // diálogos, pop-ups, menu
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

    // ---- superfícies fosca/vidro ------------------------------------
    /** Profundidade do gradiente monocromático: descida curta e
     *  suave (antes 0,045 deixava o bloco pesado/agressivo). Sem
     *  linha de borda nas superfícies: quem separa botão/cartão/
     *  menu do fundo é o degrau de tom do gradiente, a sombra
     *  macia dos flutuantes e o desfoque atrás dos vidros. */
    static float surfaceDepth(boolean light) {
        return light ? 0.030f : 0.036f;
    }

    /** Elevação máxima de cartão flutuante: sombra curta e macia,
     *  nunca o bloco flutuando alto sobre a tela. */
    static final int FLOAT_ELEVATION_DP = 0;

    // ---- bordas: nenhuma, em nenhum botão -------------------------
    /** Sem contorno em botão de ação, ícone, submenu ou diálogo:
     *  quem separa a superfície do fundo é só o degrau de tom do
     *  gradiente, a sombra macia dos flutuantes e o desfoque
     *  atrás dos vidros — linha fina de borda não volta. */
    static final int ACTION_BORDER_DP = 0;
    /** Ícone não tem borda em nenhum tema/aba/menu/submenu. */
    static final int ICON_BORDER_DP = 0;
    static int actionBorderDp(boolean iconOnly) {
        return 0;
    }
    /** Sem borda, sem alfa de borda: sempre zero. */
    /** Botao de acao sem caixa/cartao: so icone solto e nome
     *  resumido sobre o fundo/desfoque, em menu, painel,
     *  submenu e dialogo. Selecao se le por icone maior,
     *  negrito e cor de destaque legivel, nunca por caixa. */
    static final boolean LOOSE_ACTION_BUTTON = true;
    static int actionBorderAlpha(boolean selected) {
        return 0;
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
     *  rodapé, nos menus e onde couber. */
    static final int ICON_BIG_DP = 38;
    static final int ICON_BIG_SELECTED_DP = 46;
    static final int ICON_CHIP_DP = 30;
    static final int ICON_CHIP_SELECTED_DP = 36;
    static final int ICON_ONLY_DP = 46;
    static final int ICON_ONLY_SELECTED_DP = 54;
    static final int ICON_CHIP_ONLY_DP = 42;
    static final int ICON_CHIP_ONLY_SELECTED_DP = 48;
    /** Rodapé só de ícones: normal e aba selecionada. */
    static final int ICON_NAV_DP = 50;
    static final int ICON_NAV_SELECTED_DP = 66;
    /** Barra do rodapé FIXA e fina: aumentar o ícone NÃO
     *  engorda a barra — o glifo cresce por cima dela. */
    static final int NAV_BAR_HEIGHT_DP = 60;
    static final int NAV_CELL_HEIGHT_DP = 52;
    /** Últimos acessos: ícone grande preenchendo a área vazia
     *  do cartão; nome/subtítulo continuam embaixo, no canto. */
    static final int ICON_RECENT_DP = 96;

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

    /** Abas/menus/submenus: escala própria, separada do rodapé. */
    static int iconDp(boolean big, boolean iconOnly,
                      boolean selected, int tabPercent) {
        return VisualTuning.scaleDp(
                iconBaseDp(big, iconOnly, selected), tabPercent);
    }

    static int tabIconDp(int baseDp, int tabPercent) {
        return VisualTuning.scaleDp(baseDp, tabPercent);
    }

    /** Rodapé: escala própria; selecionada maior que as outras. */
    static int navIconDp(boolean selected, int navPercent) {
        return VisualTuning.scaleDp(selected
                        ? ICON_NAV_SELECTED_DP : ICON_NAV_DP,
                navPercent);
    }

    /** Últimos acessos: ajuste próprio, sem misturar com
     *  rodapé nem abas/menus. */
    static int recentIconDp(int recentPercent) {
        return VisualTuning.scaleDp(ICON_RECENT_DP, recentPercent);
    }
}
