package com.victor.victorcria;

/** Linguagem única de movimento do app inteiro.
 *
 *  Velocidades configuráveis na Loja (seção Velocidade das
 *  animações), padrão 1x em tudo: geral + janelas/popups,
 *  abas/tela inicial, imagens e prancheta. Bases longas e
 *  poses curtas (pedido dele em 2026-12-25: animacoes estavam
 *  rapidas demais e pouco sutis): toda duracao-base de
 *  animação de interface passa por duration()/delay() aqui,
 *  na categoria do caminho, então abertura, menu, troca de
 *  aba, diálogos, popups, visualizador, prancheta e mídia
 *  andam no ritmo escolhido e nenhum chamador inventa o seu.
 *  As curvas são as mesmas em todo caminho
 *  (MotionCurves espelha estes pontos de controle no Android) e a
 *  pose inicial de cada transição da loja é calculada aqui, num
 *  lugar só — ida e retorno usam a mesma tabela, sem tremulação,
 *  piscada nem corte seco.
 *
 *  Fora daqui, de propósito: física de gesto (inércia do PDF e da
 *  prancheta, pinça 1:1, rolagem nativa) e tempo de conteúdo
 *  (quadros do GIF do mascote) — isso acompanha o dedo/conteúdo,
 *  não é animação de interface. */
final class Motion {
    private Motion() { }

    // categorias de velocidade (Loja > Velocidade das
    // animações): cada caminho declara a sua; a geral
    // multiplica todas. Percentual da velocidade: 50 =
    // metade (dura o dobro), 200 = dobro (dura metade).
    static final int CAT_GERAL = 0;
    static final int CAT_JANELAS = 1;   // menus, popups, diálogos, folhas
    static final int CAT_TELAS = 2;     // abas, tela inicial, seções
    static final int CAT_IMAGEM = 3;    // visualizador e deslize
    static final int CAT_PRANCHETA = 4; // abrir/fechar, girar, recentrar
    static final int CAT_COUNT = 5;
    static final int[] SPEED_OPTIONS = {50, 75, 100, 150, 200};
    static final String[] SPEED_LABELS = {
            "0,5×", "0,75×", "1×", "1,5×", "2×"};
    static final String[] SPEED_NAMES = {
            "Muito lenta", "Lenta", "Normal", "Rápida",
            "Muito rápida"};
    static final String[] CAT_NAMES = {
            "Geral (tudo)", "Janelas e popups",
            "Abas e tela inicial", "Imagens", "Prancheta"};
    static final String[] CAT_DESCS = {
            "Multiplica todas as outras",
            "Menus, submenus, diálogos e folhas",
            "Ir e voltar das abas e da tela inicial",
            "Abrir, fechar e deslizar entre imagens",
            "Abrir, fechar, girar e recentrar"};
    private static final int[] speedPercent = {
            100, 100, 100, 100, 100};

    /** Encaixa um percentual salvo na opção mais próxima
     *  (backup antigo/valor fora da tabela nunca quebra). */
    static int snapSpeedPercent(int percent) {
        int best = SPEED_OPTIONS[0];
        for (int option : SPEED_OPTIONS) {
            if (Math.abs(option - percent)
                    < Math.abs(best - percent)) {
                best = option;
            }
        }
        return best;
    }

    static int speedPercent(int category) {
        if (category < 0 || category >= CAT_COUNT) return 100;
        return speedPercent[category];
    }

    static void setSpeedPercent(int category, int percent) {
        if (category < 0 || category >= CAT_COUNT) return;
        speedPercent[category] = snapSpeedPercent(percent);
    }

    /** Velocidade efetiva da categoria já com a geral
     *  multiplicada, em percentual (100 = 1x). */
    static int effectivePercent(int category) {
        int own = category == CAT_GERAL
                ? 100 : speedPercent(category);
        return Math.round(speedPercent[CAT_GERAL] * own / 100f);
    }

    /** Balde de velocidade da animação de janela do diálogo
     *  (XML não escala em tempo de execução): opção mais
     *  próxima da efetiva, presa entre 0,5x e 2x. */
    static int dialogSpeedBucket(int category) {
        return snapSpeedPercent(effectivePercent(category));
    }

    /** Duração-base única da troca de tela (menu→aba, aba→menu e
     *  aba→aba): o mesmo relógio nos dois lados da transição,
     *  para nada trocar no meio do movimento nem piscar. */
    static final long TAB_BASE_MS = 660L;
    static final long TAB_SOFT_BASE_MS = 540L;
    /** Troca de imagem um pouco mais lenta que a de tela
     *  (pedido dele: mais suave e um pouco mais lenta, sem
     *  arrastar): 780ms a 1x, contra 660ms da troca de aba —
     *  bases longas e curvas suaves nas duas pontas, sem
     *  supetao, arrancada nem parada seca. Deslize curto que volta usa a
     *  base macia de imagem, ainda acima do retorno comum. */
    static final long IMAGE_BASE_MS = 780L;
    static final long IMAGE_SOFT_BASE_MS = 640L;

    // bases nomeadas de todo o resto do app: nenhum
    // chamador inventa numero (trava barra literal em
    // Motion.duration/delay fora daqui). Valores sao os
    // de sempre a 1x; mudar ritmo e mudar aqui, uma vez.
    static final long PRESS_BASE_MS = 180L; // toque afunda
    static final long TOGGLE_CANCEL_BASE_MS = 260L;
    static final long TOGGLE_RELEASE_BASE_MS = 300L;
    static final long WINDOW_SMALL_BASE_MS = 320L; // mini player, previa reordenar
    static final long WINDOW_FADE_BASE_MS = 440L; // indicador some
    static final long ELASTIC_BASE_MS = 560L; // retorno elastico
    static final long MENU_STAY_DELAY_MS = 180L;
    static final long AFTER_SPLASH_DELAY_MS = 450L;
    static final long SPLASH_RECAPTURE_DELAY_MS = 550L;
    static final long SPLASH_LAYOUT_WAIT_MS = 140L;
    static final long SPLASH_RETRY_MS = 60L;
    static final long NOTES_LAYER_CLEAR_MS = 340L;
    static final long NOTES_FOCUS_DELAY_MS = 260L;
    static final long IMAGE_ZOOM_BASE_MS = 420L; // toque duplo
    static final long BOARD_ROTATE_BASE_MS = 440L;
    static final long BOARD_RECENTER_BASE_MS = 460L;
    static final long MASCOT_STAGGER_DELAY_MS = 100L;
    static final long MASCOT_ENTER_BASE_MS = 340L;
    static final long MASCOT_ENTER_STEP_MS = 90L;
    static final long MASCOT_IDLE_Y_MS = 2125L;
    static final long MASCOT_IDLE_ROT_MS = 2875L;
    static final long MASCOT_IDLE_DELAY_MS = 600L;
    /** Janela de dialogo (XML vc_trans_*): bases a 1x;
     *  variantes _s50.._s200 sao round(base*100/velocidade),
     *  conferidas na trava contra estes valores. */
    static final long DIALOG_ENTER_BASE_MS = 560L;
    static final long DIALOG_EXIT_BASE_MS = 430L;

    /** Duração efetiva na velocidade geral (caminhos sem
     *  categoria própria: mascote, retorno elástico, toque). */
    static long duration(long baseMs) {
        return duration(baseMs, CAT_GERAL);
    }

    /** Duração efetiva de uma animação cuja base é baseMs,
     *  na velocidade da categoria multiplicada pela geral:
     *  2x dura metade, 0,5x dura o dobro. Padrão 1x mantém
     *  exatamente as bases de sempre. */
    static long duration(long baseMs, int category) {
        if (baseMs <= 0L) return 0L;
        int effective = Math.max(1, effectivePercent(category));
        return Math.max(1L,
                Math.round(baseMs * 100.0 / effective));
    }

    /** Atraso efetivo (stagger/espera sincronizada com a animação). */
    static long delay(long baseMs) {
        return duration(baseMs, CAT_GERAL);
    }

    static long delay(long baseMs, int category) {
        return duration(baseMs, category);
    }

    // curvas: entrada desacelera macio (sem arrancada), saída
    // acelera, troca é padrão
    // suave, assentamento passa um pouquinho e volta
    static final int CURVE_OUT = 0;
    static final int CURVE_IN = 1;
    static final int CURVE_STANDARD = 2;
    static final int CURVE_OVERSHOOT = 3;
    static final int CURVE_LINEAR = 4;

    /** Pontos de controle cubic-bezier de cada curva (x1,y1,x2,y2);
     *  MotionCurves usa exatamente estes valores. */
    static float[] controlPoints(int curve) {
        switch (curve) {
            case CURVE_IN: return new float[]{0.40f, 0.0f, 0.80f, 0.60f};
            case CURVE_STANDARD: return new float[]{0.40f, 0.0f, 0.20f, 1.0f};
            case CURVE_LINEAR: return new float[]{0.0f, 0.0f, 1.0f, 1.0f};
            case CURVE_OVERSHOOT:
            case CURVE_OUT:
            default: return new float[]{0.33f, 0.0f, 0.20f, 1.0f};
        }
    }

    /** Progresso suavizado em t (0..1): monotônico nas curvas
     *  comuns, sem salto nas pontas; overshoot passa de 1 no meio
     *  e assenta exatamente em 1. */
    static float ease(int curve, float t) {
        float x = Math.max(0f, Math.min(1f, t));
        if (x == 0f || x == 1f) return x;
        if (curve == CURVE_OVERSHOOT) {
            float u = x - 1f;
            float tension = 0.45f;
            return 1f + u * u * ((tension + 1f) * u + tension);
        }
        float[] c = controlPoints(curve);
        return cubicBezierY(c[0], c[1], c[2], c[3], x);
    }

    private static float cubicBezierY(float x1, float y1,
                                      float x2, float y2, float x) {
        float u = x;
        for (int i = 0; i < 8; i++) {
            float err = bezier(u, x1, x2) - x;
            if (Math.abs(err) < 0.0001f) break;
            float slope = bezierSlope(u, x1, x2);
            if (Math.abs(slope) < 0.0001f) break;
            u -= err / slope;
            u = Math.max(0f, Math.min(1f, u));
        }
        return bezier(u, y1, y2);
    }

    private static float bezier(float u, float a, float b) {
        float v = 1f - u;
        return 3f * v * v * u * a + 3f * v * u * u * b + u * u * u;
    }

    private static float bezierSlope(float u, float a, float b) {
        float v = 1f - u;
        return 3f * v * v * a + 6f * v * u * (b - a)
                + 3f * u * u * (1f - b);
    }

    // pose inicial da transição de telas: índices do vetor
    static final int POSE_ALPHA = 0;
    static final int POSE_TX_DP = 1;
    static final int POSE_TY_DP = 2;
    static final int POSE_SCALE = 3;
    static final int POSE_ROT_Y = 4;
    static final int POSE_DURATION_BASE = 5;
    static final int POSE_CURVE = 6;

    /** Pose de onde a tela nova nasce e assenta até o repouso.
     *  transition usa os valores de Appearance.TRANS_* (0..12);
     *  direction -1/0/1 (retorno/neutro/ida); soft = retorno suave
     *  (mesma tela voltando, gesto menor); heavy = site/PDF, que
     *  nunca recebe alpha/escala/rotação (tremulava e mexia na
     *  página congelada) — pose identidade, sem animação. */
    static float[] pose(int transition, int direction,
                        boolean soft, boolean heavy) {
        float[] p = {1f, 0f, 0f, 1f, 0f, 0f, CURVE_OUT};
        if (heavy || transition == 4) return p; // TRANS_NONE
        int dir = direction < 0 ? -1 : direction > 0 ? 1 : 0;
        p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
        switch (transition) {
            case 1: // fade
                p[POSE_ALPHA] = soft ? 0.88f : 0.76f;
                break;
            case 2: // deslize
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 12f : 18f);
                p[POSE_ALPHA] = soft ? 0.99f : 0.98f;
                break;
            case 3: // zoom
                p[POSE_ALPHA] = soft ? 0.94f : 0.88f;
                p[POSE_SCALE] = soft ? 0.997f : 0.994f;
                break;
            case 5: // subir suave
                p[POSE_ALPHA] = soft ? 0.90f : 0.82f;
                p[POSE_TY_DP] = soft ? 7f : 14f;
                break;
            case 6: // deslize vertical
                p[POSE_TY_DP] = dir == 0 ? (soft ? 12f : 20f)
                        : dir * (soft ? 12f : 20f);
                p[POSE_ALPHA] = soft ? 0.94f : 0.88f;
                break;
            case 7: // expandir do centro
                p[POSE_ALPHA] = soft ? 0.93f : 0.86f;
                p[POSE_SCALE] = soft ? 0.99f : 0.975f;
                break;
            case 8: // esmaecer cruzado
                p[POSE_ALPHA] = soft ? 0.85f : 0.68f;
                p[POSE_TX_DP] = dir * 5f;
                break;
            case 9: // deslize diagonal
                p[POSE_ALPHA] = soft ? 0.93f : 0.86f;
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir) * (soft ? 8f : 13f);
                p[POSE_TY_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 5f : 10f);
                p[POSE_SCALE] = 0.995f;
                break;
            case 10: // virar página (rotação Y curta, sem espelhar)
                p[POSE_ALPHA] = soft ? 0.94f : 0.88f;
                p[POSE_TX_DP] = dir * 6f;
                p[POSE_ROT_Y] = (dir == 0 ? -1 : -dir) * (soft ? 2.5f : 4.5f);
                p[POSE_SCALE] = 0.99f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                p[POSE_CURVE] = CURVE_STANDARD;
                break;
            case 11: // assentar suave (overshoot curto)
                p[POSE_ALPHA] = soft ? 0.95f : 0.90f;
                p[POSE_TY_DP] = soft ? 7f : 12f;
                p[POSE_SCALE] = soft ? 0.995f : 0.99f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                p[POSE_CURVE] = CURVE_OVERSHOOT;
                break;
            case 12: // íris (expande de um ponto calmo)
                p[POSE_ALPHA] = soft ? 0.85f : 0.70f;
                p[POSE_SCALE] = soft ? 0.975f : 0.95f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                break;
            default: // 0 atual (deslize+fade): valores da
                // 3.48.3, mantidos ao restaurar as outras
                p[POSE_ALPHA] = soft ? 0.92f : 0.85f;
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 14f : 18f);
                break;
        }
        if (p[POSE_ALPHA] == 1f && p[POSE_TX_DP] == 0f
                && p[POSE_TY_DP] == 0f && p[POSE_SCALE] == 1f
                && p[POSE_ROT_Y] == 0f) {
            p[POSE_DURATION_BASE] = 0f;
        }
        return p;
    }

    /** Estilo da imagem que SAI no deslize: identidade sempre
     *  {alpha, escala, tyDp} = {1, 1, 0}. Encolher/esmaecer a
     *  atual (zoom 0,90, iris 0,84, fade ate 0,15) fazia a
     *  faixa da proxima vazar atraves dela e pelos cantos
     *  sobre o fundo, de forma baguncada (video dele): a
     *  troca imagem-imagem e paginacao limpa, opaca e colada
     *  na vizinha. A transicao escolhida continua valendo em
     *  telas/menus/dialogos e na entrada sozinha sem previa
     *  pronta (incomingSwipeStyle). */
    static float[] swipeStyle(int transition, float p) {
        return swipeStyleInto(transition, p, new float[3]);
    }

    /** Mesmo estilo sem alocar: o deslize chama isto a cada
     *  evento do dedo/quadro e array novo por quadro virava
     *  coleta de lixo no meio do gesto. */
    static float[] swipeStyleInto(int transition, float p, float[] out) {
        out[0] = 1f; out[1] = 1f; out[2] = 0f;
        return out;
    }

    /** Estilo da imagem que ENTRA no deslize: identidade
     *  sempre {alpha, escala, tyDp, fração, rotação} =
     *  {1, 1, 0, 1, 0}, em toda transição e progresso.
     *  Antes a entrada herdava fade/zoom/íris da transição
     *  escolhida (alpha até 0,25, escala até 0,88): a imagem
     *  entrando encolhia/esmaecia sobre a vizinha colada e a
     *  faixa dela vazava pela borda como fantasma (vídeo
     *  dele) — inclusive sem prévia pronta, quando a anterior
     *  aparecia atrás da entrando translúcida. Imagem-imagem
     *  é paginação colada e opaca; a transição escolhida
     *  continua valendo em telas, menus, diálogos e na
     *  abertura a partir da miniatura. */
    static float[] incomingSwipeStyle(int transition, float p,
                                      int direction) {
        return incomingSwipeStyleInto(transition, p, direction,
                new float[5]);
    }

    /** Mesmo estilo de entrada sem alocar por quadro. */
    static float[] incomingSwipeStyleInto(int transition, float p,
                                          int direction, float[] out) {
        out[0] = 1f; out[1] = 1f; out[2] = 0f;
        out[3] = 1f; out[4] = 0f;
        return out;
    }
}
