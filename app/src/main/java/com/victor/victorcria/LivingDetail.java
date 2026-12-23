package com.victor.victorcria;

/**
 * Detalhe vivo acolhedor: a foto/avatar "respira" de tempos em
 * tempos e reage ao iniciar uma ação — inspirado no avatar que
 * executa uma ação de vez em quando, para a tela nunca ficar
 * estática sem graça. Mas aqui é detalhe, não distração: gesto
 * pequeno, raro, sempre voltando ao repouso, e desligado por
 * completo com acessibilidade ligada ou animações reduzidas do
 * sistema. Lógica pura e testável; quem anima é LivingDetailView,
 * e só em primeiro plano (segundo plano não agenda nada).
 */
final class LivingDetail {
    private LivingDetail() { }

    // onde o detalhe mora (só telas de espera/abertura/menu e
    // diálogos de espera; nunca sobre conteúdo de estudo/site/PDF)
    static final int CONTEXT_SPLASH = 0;  // abertura, esperando o Iniciar
    static final int CONTEXT_MENU = 1;    // menu em tela cheia
    static final int CONTEXT_PROFILE = 2; // cabeçalho do Perfil
    static final int CONTEXT_WAITING = 3; // download/importação em curso

    // gestos: todos curtos, suaves e com retorno exato ao repouso
    static final int GESTURE_GREET = 0;   // saudação ao aparecer
    static final int GESTURE_BREATHE = 1; // respiro ocioso
    static final int GESTURE_TILT = 2;    // inclina de leve e volta
    static final int GESTURE_NOD = 3;     // aceno curtinho
    static final int GESTURE_ACTION = 4;  // reação ao iniciar uma ação
    static final int GESTURE_WAITING = 5; // balanço calmo da espera

    // pose: índices do vetor devolvido por pose()
    static final int POSE_SCALE = 0;
    static final int POSE_ROTATION = 1;
    static final int POSE_TY_DP = 2;
    static final int POSE_DURATION_BASE = 3;

    /** Pode animar agora? Só em primeiro plano, com a vista
     *  anexada e visível, sem acessibilidade e sem animações
     *  reduzidas — nesses casos a tela fica parada de propósito. */
    static boolean shouldAnimate(boolean foreground, boolean attached,
                                 boolean shown, boolean accessibilityOn,
                                 boolean animationsReduced) {
        return foreground && attached && shown
                && !accessibilityOn && !animationsReduced;
    }

    /** Espera até o próximo gesto ocioso. A saudação vem logo
     *  depois de aparecer; depois o detalhe fica raro de verdade
     *  (dezenas de segundos, variando para não virar relógio).
     *  Na espera ativa o balanço é mais presente, mas espaçado. */
    static long idleDelayMs(int context, int sequence) {
        if (context == CONTEXT_WAITING) {
            // balanço calmo enquanto baixa/importa: presente sem
            // competir com a barra de progresso
            return sequence <= 0 ? 900L : 4200L;
        }
        if (sequence <= 0) {
            // saudação: abertura um pouco depois do fundo assentar,
            // menu/perfil logo que a tela se apresenta
            return context == CONTEXT_SPLASH ? 1100L : 800L;
        }
        // ocioso raro e irregular: 24s, 36s, 28s, 44s, 32s...
        long[] gaps = {24000L, 36000L, 28000L, 44000L, 32000L, 40000L};
        return gaps[(sequence - 1) % gaps.length];
    }

    /** Gesto da vez: saudação primeiro, depois alterna respiro,
     *  inclinação e aceno — nunca o mesmo em sequência. */
    static int gestureFor(int context, int sequence) {
        if (context == CONTEXT_WAITING) return GESTURE_WAITING;
        if (sequence <= 0) return GESTURE_GREET;
        int[] cycle = {GESTURE_BREATHE, GESTURE_TILT,
                GESTURE_BREATHE, GESTURE_NOD};
        return cycle[(sequence - 1) % cycle.length];
    }

    /** Pose máxima do gesto {escala, rotação°, tyDp, duração-base}:
     *  amplitude pequena de propósito (detalhe acolhedor, não
     *  distração) e duração-base no ritmo único Motion 0,80x. */
    static float[] pose(int gesture) {
        switch (gesture) {
            case GESTURE_GREET:
                return new float[]{1.025f, -1.4f, -3f, 760f};
            case GESTURE_TILT:
                return new float[]{1.008f, 1.6f, 0f, 980f};
            case GESTURE_NOD:
                return new float[]{1.012f, 0f, 2.5f, 620f};
            case GESTURE_ACTION:
                // reação ao agir: a mais presente, ainda discreta
                return new float[]{1.04f, 1.8f, -3.5f, 560f};
            case GESTURE_WAITING:
                return new float[]{1.018f, -1.1f, -2f, 1500f};
            case GESTURE_BREATHE:
            default:
                return new float[]{1.016f, 0f, -2f, 1400f};
        }
    }

    /** Teto de amplitude: nenhum gesto passa disto, nem futuro. */
    static boolean poseIsDiscreet(float[] pose) {
        return pose != null && pose.length >= 4
                && pose[POSE_SCALE] >= 1f && pose[POSE_SCALE] <= 1.05f
                && Math.abs(pose[POSE_ROTATION]) <= 2f
                && Math.abs(pose[POSE_TY_DP]) <= 4f
                && pose[POSE_DURATION_BASE] > 0f
                && pose[POSE_DURATION_BASE] <= 1600f;
    }
}
