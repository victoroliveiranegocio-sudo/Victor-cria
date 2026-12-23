package com.victor.victorcria;

/** Detalhe vivo acolhedor: gesto raro, discreto, só em primeiro
 *  plano e nunca com acessibilidade/animações reduzidas. */
public final class LivingDetailTest {
    private static int checks = 0;

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    private static void eq(String name, long expected, long actual) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(name + ": esperado " + expected
                    + ", veio " + actual);
        }
    }

    public static void main(String[] args) {
        // só anima em primeiro plano, anexado e visível
        ok("primeiro plano visível anima",
                LivingDetail.shouldAnimate(true, true, true, false, false));
        ok("segundo plano nunca anima",
                !LivingDetail.shouldAnimate(false, true, true, false, false));
        ok("desanexado nunca anima",
                !LivingDetail.shouldAnimate(true, false, true, false, false));
        ok("escondido nunca anima",
                !LivingDetail.shouldAnimate(true, true, false, false, false));
        // acessibilidade e animações reduzidas desligam por completo
        ok("acessibilidade desliga",
                !LivingDetail.shouldAnimate(true, true, true, true, false));
        ok("animações reduzidas desligam",
                !LivingDetail.shouldAnimate(true, true, true, false, true));

        // saudação logo depois de aparecer, nos três contextos calmos
        ok("saudação da abertura é curta",
                LivingDetail.idleDelayMs(LivingDetail.CONTEXT_SPLASH, 0)
                        <= 2000L);
        ok("saudação do menu é curta",
                LivingDetail.idleDelayMs(LivingDetail.CONTEXT_MENU, 0)
                        <= 2000L);
        eq("primeiro gesto é saudação",
                LivingDetail.GESTURE_GREET,
                LivingDetail.gestureFor(LivingDetail.CONTEXT_MENU, 0));

        // depois, raro de verdade: dezenas de segundos, variando
        long prev = -1L;
        for (int seq = 1; seq <= 12; seq++) {
            long gap = LivingDetail.idleDelayMs(
                    LivingDetail.CONTEXT_MENU, seq);
            ok("ocioso raro seq " + seq, gap >= 20000L && gap <= 60000L);
            ok("ocioso irregular seq " + seq, gap != prev);
            prev = gap;
        }
        // nunca o mesmo gesto ocioso em sequência
        int prevGesture = -1;
        for (int seq = 1; seq <= 12; seq++) {
            int g = LivingDetail.gestureFor(
                    LivingDetail.CONTEXT_PROFILE, seq);
            ok("gesto alterna seq " + seq, g != prevGesture);
            prevGesture = g;
        }

        // espera ativa: balanço presente, mas espaçado
        ok("espera balança espaçado",
                LivingDetail.idleDelayMs(LivingDetail.CONTEXT_WAITING, 3)
                        >= 3000L);
        eq("espera usa balanço calmo",
                LivingDetail.GESTURE_WAITING,
                LivingDetail.gestureFor(LivingDetail.CONTEXT_WAITING, 5));

        // toda pose é discreta: detalhe acolhedor, não distração
        int[] gestures = {LivingDetail.GESTURE_GREET,
                LivingDetail.GESTURE_BREATHE, LivingDetail.GESTURE_TILT,
                LivingDetail.GESTURE_NOD, LivingDetail.GESTURE_ACTION,
                LivingDetail.GESTURE_WAITING};
        for (int g : gestures) {
            ok("pose discreta " + g,
                    LivingDetail.poseIsDiscreet(LivingDetail.pose(g)));
        }
        ok("pose exagerada é recusada",
                !LivingDetail.poseIsDiscreet(
                        new float[]{1.30f, 12f, 30f, 3000f}));
        // reação ao agir é a mais presente, ainda dentro do teto
        ok("reação presente sem exagero",
                LivingDetail.pose(LivingDetail.GESTURE_ACTION)
                        [LivingDetail.POSE_SCALE]
                        > LivingDetail.pose(LivingDetail.GESTURE_BREATHE)
                        [LivingDetail.POSE_SCALE]);

        System.out.println("LivingDetailTest: " + checks + " checagens ok");
    }
}
