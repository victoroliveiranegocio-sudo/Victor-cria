package com.victor.victorcria;

/**
 * Layout da Loja de temas com previa ao vivo: simulacao da
 * tela do app a esquerda e opcoes da aba/submenus a direita,
 * em todas as configuracoes. Regra pura: a previa nunca
 * espreme as opcoes abaixo do legivel nem passa do teto em
 * tela larga (paisagem), e as duas colunas somam a largura
 * da tela sem sobrepor.
 */
final class StorePreviewLayout {
    private StorePreviewLayout() { }

    /** Fracao da largura para a previa em retrato. */
    static final float PREVIEW_FRACTION = 0.44f;
    /** Previa nao vira tela gigante em paisagem/tablet. */
    static final int PREVIEW_MAX_DP = 300;
    /** Opcoes a direita sempre com largura legivel. */
    static final int OPTIONS_MIN_DP = 150;
    /** Previa minima identificavel mesmo em tela estreita. */
    static final int PREVIEW_MIN_DP = 110;

    static int previewWidthDp(int screenWidthDp) {
        int w = Math.max(0, screenWidthDp);
        int preview = Math.round(w * PREVIEW_FRACTION);
        preview = Math.max(PREVIEW_MIN_DP,
                Math.min(PREVIEW_MAX_DP, preview));
        // opcoes mandam: se a tela e estreita demais, a previa
        // cede ate sobrar o minimo legivel a direita
        if (w - preview < OPTIONS_MIN_DP) {
            preview = Math.max(0, w - OPTIONS_MIN_DP);
        }
        return Math.min(preview, w);
    }

    static int optionsWidthDp(int screenWidthDp) {
        return Math.max(0, screenWidthDp
                - previewWidthDp(screenWidthDp));
    }

    /**
     * Alfa da camada desfocada da previa ao arrastar a barra
     * de desfoque: 0 = foto nitida, 100 = desfoque cheio.
     * Curva suave no comeco (o olho percebe cedo) sem salto.
     */
    // Previa VIVA: a camera desliza/da zoom para onde a
    // mudanca da secao em edicao se mostra e o elemento
    // anima como no app (bolha trocando de aba, transicao
    // acontecendo, popup abrindo), em laco a 1x.
    static final int FOCUS_WHOLE = 0;
    static final int FOCUS_HERO = 1;
    static final int FOCUS_ICONS = 2;
    static final int FOCUS_FOLDERS = 3;
    static final int FOCUS_POPUP = 4;
    static final int FOCUS_MENU = 5;
    static final int FOCUS_TRANSITION = 6;

    static int focusForSection(String section) {
        if (section == null) return FOCUS_WHOLE;
        switch (section) {
            case "estilo-menu": return FOCUS_MENU;
            case "estilo-popup": return FOCUS_POPUP;
            case "dim-4": return FOCUS_TRANSITION;
            case "dim-1": case "tamanho-saturacao":
                return FOCUS_ICONS;
            case "dim-3": return FOCUS_FOLDERS;
            case "dim-5": case "dim-6": case "dim-2":
            case "geracao-ia": return FOCUS_HERO;
            case "dim-0": return FOCUS_ICONS;
            default: return FOCUS_WHOLE; // temas/cores: tela toda
        }
    }

    /** Centro vertical do foco (fracao da altura simulada). */
    static float focusCenterFraction(int focus) {
        switch (focus) {
            case FOCUS_HERO: return 0.14f;
            case FOCUS_ICONS: return 0.50f;
            case FOCUS_FOLDERS: return 0.62f;
            case FOCUS_POPUP: return 0.76f;
            case FOCUS_MENU: return 0.90f;
            case FOCUS_TRANSITION: return 0.95f;
            default: return 0.5f;
        }
    }

    static float focusZoom(int focus) {
        return focus == FOCUS_WHOLE ? 1f : 1.5f;
    }

    /** Indice demonstrado no laco (aba/icone selecionado
     *  andando pela fileira, um passo por trecho). */
    static int demoIndex(float phase, int count) {
        if (count <= 0) return 0;
        float u = phase - (float) Math.floor(phase);
        return Math.min(count - 1, (int) (u * count));
    }

    /** Progresso suave dentro do trecho atual do laco:
     *  anima em 3/4 do trecho e segura so 1/4 -- metade
     *  parado lia como animacao dura/atrasada. */
    static float demoT(float phase, int count) {
        if (count <= 0) return 1f;
        float u = (phase - (float) Math.floor(phase)) * count;
        float local = Math.min(1f, (u - (float) Math.floor(u))
                * (4f / 3f));
        return local * local * (3f - 2f * local);
    }

    /** Trechos do laco com elemento animado no foco
     *  (0 = nada anima, so a camera): a previa pula o
     *  redesenho enquanto o elemento segura a pose. */
    static int animatedSegments(int focus) {
        switch (focus) {
            case FOCUS_ICONS: return 20; // fileira 4 x rodape 5
            case FOCUS_MENU: return 5;
            case FOCUS_POPUP:
            case FOCUS_TRANSITION: return 1;
            default: return 0;
        }
    }

    static int blurOverlayAlpha(int level) {
        int clamped = Math.max(0, Math.min(100, level));
        return Math.round(255f
                * (float) Math.sqrt(clamped / 100f));
    }
}
