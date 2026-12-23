package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/** Caminho dentro do menu ☰: páginas (início, funções da tela,
 *  abas do app) com voltar e avançar sem perder o caminho anterior.
 *  Abrir uma página nova depois de voltar descarta o avanço, como
 *  num navegador. Também guarda a pilha de camadas do menu
 *  (submenu da aba → menu em tela cheia → escolha): todo
 *  retrocesso — botão/gesto do celular, toque fora ou Voltar do
 *  cartão — desce exatamente um nível e revela a camada anterior
 *  já montada, nunca pula direto ao conteúdo. Lógica pura,
 *  testável sem Android. */
final class MenuNavigation {
    static final String HOME = "inicio";
    static final String ACTIONS = "funcoes";
    static final String TABS = "abas";

    // camadas empilhadas do menu (submenu é a base sobre o conteúdo)
    static final int LEVEL_SUBMENU = 0;
    static final int LEVEL_MAIN = 1;
    static final int LEVEL_CHOICE = 2;

    // durações-base das transições do menu (Motion aplica 1x):
    // abrir/fechar/trocar de camada no mesmo ritmo suave nos dois
    // sentidos, sem o corte rápido que parecia duro
    // abrir, fechar e assentar a aba: um relogio so
    static final long OPEN_BASE_MS = Motion.TAB_BASE_MS;
    // fechar o menu e a aba assentar são o MESMO relógio
    // (Motion.TAB_BASE_MS): a troca acontece embaixo do menu
    // ainda opaco e ele sai revelando a aba já assentada
    static final long CLOSE_BASE_MS = Motion.TAB_BASE_MS;
    static final long PAGE_BASE_MS = Motion.TAB_SOFT_BASE_MS;
    // atraso da ação que troca de tela ao fechar: zero. Antes
    // eram 210ms-base no meio da saída (304ms efetivos) e a aba
    // nova ainda animava a pose dela por cima — dois movimentos
    // desencontrados, quadro fantasma e piscada
    static final long REVEAL_AFTER_MS = 0L;

    // ordem Z das camadas da raiz: no Android a elevação vence a
    // ordem dos filhos — overlay do menu a 24dp desenhava (e
    // recebia toque) POR CIMA da splash sem elevação, mesmo
    // inserido abaixo dela; a abertura nunca era dispensada e
    // reaparecia ao fechar o menu (ex.: tocar em Perfil)
    static final int MENU_OVERLAY_ELEVATION_DP = 24;
    static final int SPLASH_ELEVATION_DP = 32;

    static boolean splashAboveMenu() {
        return SPLASH_ELEVATION_DP > MENU_OVERLAY_ELEVATION_DP;
    }

    /** Bloco de cabeçalho (foto + título da aba + VICTOR CRIA)
     *  só na aba Perfil. Nas demais fica só o necessário
     *  (☰, voltar, rodar) sobre o conteúdo, sem faixa vazia. */
    static boolean showProfileHeader(int tab, int profileTab) {
        return tab == profileTab;
    }

    /** Ordem das abas com aba nova: a ordem salva do usuário é
     *  preservada e a aba que ainda não existia entra depois da
     *  aba de referência (Loja de temas depois de Cores), sem
     *  duplicar nem perder nenhuma; depois ela reordena como as
     *  demais, segurando a alça. Lógica pura, testável. */
    static List<Integer> normalizeTabOrder(List<Integer> saved,
                                           int tabCount, int newTab,
                                           int afterTab) {
        List<Integer> order = new ArrayList<>();
        if (saved != null) {
            for (Integer v : saved) {
                if (v != null && v >= 0 && v < tabCount
                        && !order.contains(v)) order.add(v);
            }
        }
        if (order.isEmpty()) {
            for (int i = 0; i < tabCount; i++) {
                if (i != newTab) order.add(i);
            }
        }
        if (!order.contains(newTab) && newTab >= 0
                && newTab < tabCount) {
            int at = order.indexOf(afterTab);
            if (at >= 0) order.add(at + 1, newTab);
            else order.add(newTab);
        }
        for (int i = 0; i < tabCount; i++) {
            if (!order.contains(i)) order.add(i);
        }
        return order;
    }

    /** Prende posicao de pop-up dentro da tela. */
    static int clampPopup(int value, int max) {
        if (max < 0) return 0;
        return Math.max(0, Math.min(max, value));
    }

    /** Chave de thumb/capa com mtime/tamanho da fonte. */
    static String thumbKey(String id, long mtime, long length) {
        return id + ":" + mtime + ":" + length;
    }

    static String bookThumbKey(String id, long fileSize,
            int pageCount, long mtime, long length) {
        return "book:" + id + ":" + fileSize + ":" + pageCount
                + ":" + mtime + ":" + length;
    }

    /** Voltar em tela cheia desliga UM modo: 2=prancheta,
     *  1=app, 0=nenhum valendo nesta tela (flag velha limpa
     *  sem consumir o aperto). */
    static int fullscreenBackTarget(boolean appFullscreen,
            boolean boardFullscreen, boolean boardVisible,
            boolean appVisible) {
        if (boardFullscreen && boardVisible) return 2;
        if (appFullscreen && appVisible) return 1;
        return 0;
    }

    /** Pinca so encerra se dedo rastreado sair e restarem
     *  menos de 2 (pointerCount inclui o dedo que sai no
     *  ACTION_POINTER_UP). 3o dedo fora da pinca nao encerra. */
    static boolean pinchShouldEnd(int pointerCount,
            boolean trackedUp) {
        return trackedUp && pointerCount <= 2;
    }

    private final List<Integer> levels = new ArrayList<>();

    int levelDepth() { return levels.size(); }

    int topLevel() {
        return levels.isEmpty() ? -1 : levels.get(levels.size() - 1);
    }

    void pushLevel(int level) { levels.add(level); }

    /** Um nível de retrocesso na pilha do menu: devolve a camada
     *  que saiu, ou -1 se não havia camada (aí o voltar segue
     *  para a pilha de telas do app). */
    int popLevel() {
        if (levels.isEmpty()) return -1;
        return levels.remove(levels.size() - 1);
    }

    void clearLevels() { levels.clear(); }

    private final List<String> history = new ArrayList<>();
    private int index = 0;

    MenuNavigation() { history.add(HOME); }

    /** Nasce direto numa página como raiz do caminho: voltar
     *  dela desce para a camada anterior da pilha do menu, sem
     *  página intermediária que o usuário nunca viu. */
    MenuNavigation(String startPage) {
        history.add(startPage == null ? HOME : startPage);
    }

    /** Tempo de segurar antes de o arrastar virar reordenar
     *  (abas/funções): segurança contra arrasto acidental ao
     *  rolar/tocar — antes bastava mover 24dp, sem tempo nenhum. */
    static final long REORDER_HOLD_MS = 4000L;

    static boolean reorderReady(long downTimeMs, long nowMs,
                                float distanceDp) {
        return nowMs - downTimeMs >= REORDER_HOLD_MS
                && distanceDp > 24f;
    }

    String current() { return history.get(index); }
    boolean canBack() { return index > 0; }
    boolean canForward() { return index < history.size() - 1; }

    /** Abre uma página; devolve a direção do movimento (+1/-1/0). */
    int open(String page) {
        if (page == null || page.equals(current())) return 0;
        while (history.size() > index + 1) history.remove(history.size() - 1);
        history.add(page);
        index++;
        return 1;
    }

    int back() {
        if (!canBack()) return 0;
        index--;
        return -1;
    }

    int forward() {
        if (!canForward()) return 0;
        index++;
        return 1;
    }

    /** Largura TOTAL do pop-up cascata+submenus: mais estreito
     *  que antes (nao cobre quase a tela toda), com a cascata
     *  cabendo inteira dentro dele. */
    static int submenuWidthDp(int screenWidthDp) {
        if (screenWidthDp <= 0) return 296;
        int wanted = Math.round(screenWidthDp * 0.82f);
        return Math.max(216, Math.min(304,
                Math.min(wanted, screenWidthDp - 20)));
    }

    /** Altura do pop-up: mais longo, quase a tela toda, com a
     *  lista rolando por dentro e o fundo desfocado aparecendo
     *  nas bordas. */
    static int submenuMaxHeightDp(int screenHeightDp) {
        if (screenHeightDp <= 0) return 640;
        return Math.max(320, Math.min(860,
                Math.round(screenHeightDp * 0.92f)));
    }

    /** Largura minima da coluna de submenus ao lado da cascata:
     *  icone + nome resumido legiveis, sem espremer. */
    static final int SUBMENU_MIN_DP = 148;
    /** Respiro lateral do cartao do popup (10 + 12). */
    static final int POPUP_PAD_DP = 22;

    /** Largura do popup com o ajuste de tamanho da cascata: no
     *  padrao e o popup estreito de sempre; com icone grande
     *  (slider ate 220%) o popup CRESCE dentro da tela para a
     *  coluna da cascata caber inteira ao lado dos submenus —
     *  antes a coluna travava em 96dp, o icone redimensionava
     *  por cima dos vizinhos e dos submenus. */
    static int popupWidthDp(int screenWidthDp, int selectedIconDp) {
        int base = submenuWidthDp(screenWidthDp);
        if (screenWidthDp <= 0) return base;
        int needed = selectedIconDp + 16 + SUBMENU_MIN_DP
                + POPUP_PAD_DP;
        int cap = Math.max(base, screenWidthDp - 16);
        return Math.max(base, Math.min(needed, cap));
    }

    /** Coluna da cascata: cresce com o icone selecionado ate o
     *  que sobra do popup sem espremer os submenus. */
    static int cascadeWidthDp(int popupWidthDp, int selectedIconDp) {
        int wanted = Math.max(68, selectedIconDp + 16);
        int cap = Math.max(64,
                popupWidthDp - POPUP_PAD_DP - SUBMENU_MIN_DP);
        return Math.min(wanted, cap);
    }

    /** Icone da cascata preso a coluna com respiro dos dois
     *  lados: limita ao espaco real, sem piso que estoure. */
    static int cascadeIconDp(int cascadeWidthDp, int iconDp) {
        return IconFitPolicy.fitDp(iconDp, cascadeWidthDp,
                Integer.MAX_VALUE / 2, 8);
    }

    /** Altura da celula da cascata: icone mostrado + respiro
     *  vertical — vizinho nunca fica embaixo do desenho. */
    static int cascadeCellHeightDp(int shownIconDp) {
        return IconFitPolicy.cellDp(shownIconDp, 6, 56);
    }

    /** Posição de destino ao arrastar um botão da grade de abas
     *  (2 colunas): deslocamento em linhas/colunas, preso às pontas. */
    static int gridTarget(int position, int count, int columns,
                          float dxPx, float dyPx, float cellWPx, float cellHPx) {
        if (count <= 0 || columns <= 0) return 0;
        int colShift = cellWPx > 0f ? Math.round(dxPx / cellWPx) : 0;
        int rowShift = cellHPx > 0f ? Math.round(dyPx / cellHPx) : 0;
        int target = position + rowShift * columns + colShift;
        return Math.max(0, Math.min(count - 1, target));
    }
}
