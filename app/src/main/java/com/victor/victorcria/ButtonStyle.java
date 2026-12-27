package com.victor.victorcria;

/** Controles de tamanho/forma dos botoes. O ESTILO e unico
 *  (vidro fosco do caminho unico de cor): vidro claro,
 *  pastel e neon sairam e valor salvo antigo migra p/ ele.
 *  Logica pura, testavel na JVM. */
final class ButtonStyle {
    private ButtonStyle() { }

    static final int ATUAL = 0; // unico: vidro do caminho unico
    static final int STYLE_MAX = ATUAL;

    static final String[] STYLE_NAMES = {
            "Vidro do tema (caminho único)"};

    // formas do botão: canto do quadradinho/pílula
    static final int SHAPE_SQUARE = 0;  // quadrado arredondado
    static final int SHAPE_SOFT = 1;    // cantos suaves
    static final int SHAPE_ROUND = 2;   // bem redondo
    static final int SHAPE_PILL = 3;    // pílula
    static final int SHAPE_MAX = SHAPE_PILL;

    static final String[] SHAPE_NAMES = {
            "Quadrado arredondado",
            "Cantos suaves",
            "Bem redondo",
            "Pílula"};

    static final int SIZE_MIN = 80;
    static final int SIZE_MAX = 130;
    static final int SIZE_DEFAULT = 100;
    static final int WIDTH_MIN = 80;
    static final int WIDTH_MAX = 140;
    static final int WIDTH_DEFAULT = 100;
    // gráficos da configuração (2026-12-26): altura,
    // transparência e tamanho do ícone dentro do botão
    static final int HEIGHT_MIN = 80;
    static final int HEIGHT_MAX = 140;
    static final int HEIGHT_DEFAULT = 100;
    static final int TRANSPARENCY_MIN = 0;
    static final int TRANSPARENCY_MAX = 80;
    static final int TRANSPARENCY_DEFAULT = 0;
    static final int ICON_MIN = 60;
    static final int ICON_MAX = 140;
    static final int ICON_DEFAULT = 100;

    static int clampStyle(int style) {
        return Math.max(ATUAL, Math.min(STYLE_MAX, style));
    }

    static int clampShape(int shape) {
        return Math.max(SHAPE_SQUARE, Math.min(SHAPE_MAX, shape));
    }

    static int clampSize(int percent) {
        return Math.max(SIZE_MIN, Math.min(SIZE_MAX, percent));
    }

    static int clampWidth(int percent) {
        return Math.max(WIDTH_MIN, Math.min(WIDTH_MAX, percent));
    }

    static int clampHeight(int percent) {
        return Math.max(HEIGHT_MIN,
                Math.min(HEIGHT_MAX, percent));
    }

    static int clampTransparency(int percent) {
        return Math.max(TRANSPARENCY_MIN,
                Math.min(TRANSPARENCY_MAX, percent));
    }

    static int clampIcon(int percent) {
        return Math.max(ICON_MIN, Math.min(ICON_MAX, percent));
    }

    /** Alfa do corpo do botão pela transparência escolhida:
     *  0% = cheio, 80% = vidro bem leve (nunca some). */
    static int alphaForTransparency(int percent) {
        return Math.round(255f
                * (100 - clampTransparency(percent)) / 100f);
    }

    /** Ícone dentro do botão escalado pelo controle próprio. */
    static int iconDp(int baseDp, int iconPercent) {
        return Math.max(8, Math.round(baseDp
                * clampIcon(iconPercent) / 100f));
    }

    static int styleForBase(int uiMode) {
        return ATUAL;
    }

    /** Qualquer estilo salvo antigo migra p/ o unico. */
    static int migrateStyle(int style) {
        return ATUAL;
    }

    static boolean directIcon(int style) {
        return false;
    }

    /** Raio de canto (dp) do botão pela forma escolhida,
     *  proporcional ao lado menor da célula: quadrado
     *  arredondado das referências ~28% do lado. */
    static int radiusDp(int shape, int sideDp) {
        int side = Math.max(24, sideDp);
        switch (clampShape(shape)) {
            case SHAPE_SOFT: return Math.round(side * 0.16f);
            case SHAPE_ROUND: return Math.round(side * 0.42f);
            case SHAPE_PILL: return side / 2;
            default: return Math.round(side * 0.28f);
        }
    }

    /** Raio para botão largo (chip/ação): a forma manda na
     *  curva, sem passar da metade da altura típica. */
    static int radiusForButtonDp(int shape, int requestedDp) {
        switch (clampShape(shape)) {
            case SHAPE_SOFT: return Design.RADIUS_S;
            case SHAPE_ROUND: return Design.RADIUS_XL + 8;
            case SHAPE_PILL: return Design.RADIUS_OVAL;
            default: return Math.min(36, Math.max(
                    Design.TILE_RADIUS_DP, requestedDp));
        }
    }

    /** Escala um tamanho (dp) pelo controle de tamanho. */
    static int scaledDp(int baseDp, int sizePercent) {
        return Math.max(1, Math.round(
                baseDp * clampSize(sizePercent) / 100f));
    }

    /** Largura da célula da grade 2x2: tamanho × largura,
     *  nunca estourando a caixa de menus (87% da tela):
     *  duas células + respiro cabem na largura interna. */
    static int cellWidthDp(int baseCellDp, int sizePercent,
                           int widthPercent, int innerWidthDp) {
        int wanted = Math.round(baseCellDp
                * clampSize(sizePercent) / 100f
                * clampWidth(widthPercent) / 100f);
        int cap = Math.max(72, (innerWidthDp
                - Design.WINDOW_GAP_DP) / 2);
        return Math.max(64, Math.min(wanted, cap));
    }

    /** Altura da célula da grade 2x2: tamanho manda, largura
     *  muda a proporção (mais larga = mais baixa, mais
     *  estreita = mais alta) sem estourar a caixa pura. */
    static int cellHeightDp(int baseCellDp, int sizePercent,
                            int widthPercent) {
        return cellHeightDp(baseCellDp, sizePercent,
                widthPercent, HEIGHT_DEFAULT);
    }

    /** Altura da célula com o controle de altura do gráfico:
     *  tamanho × altura, largura muda a proporção. */
    static int cellHeightDp(int baseCellDp, int sizePercent,
                            int widthPercent, int heightPercent) {
        int h = Math.round(scaledDp(baseCellDp, sizePercent)
                * clampHeight(heightPercent) / 100f
                * 100f / clampWidth(widthPercent));
        return Math.max(56, h);
    }

    /** Tinta do botao unico segue o modo: claro preto,
     *  escuro branco. */
    static boolean darkInk(int style, boolean themeLight) {
        return themeLight;
    }

    static int surfaceColor(int style, int themeSurfaceAlt) {
        return themeSurfaceAlt;
    }
}
