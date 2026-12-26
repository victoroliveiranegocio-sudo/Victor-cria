package com.victor.victorcria;

import android.view.View;

/** Aplica a transição escolhida na loja em qualquer superfície:
 *  aba, camada de menu/submenu/escolha, página do menu, seção da
 *  loja, diálogo/pop-up, seção recolhível e barra. Antes cada
 *  caminho inventava o próprio movimento fixo (menu deslizando
 *  64dp, seção da loja 16dp, pop-up subindo 18dp) e a transição
 *  escolhida só valia na troca de tela — era a sensação de que
 *  ela "não se aplicou em todas as abas, menus e submenus".
 *
 *  Uma tabela só (Motion.pose), um relógio só na velocidade
 *  da categoria do caminho (padrão janelas): entrar
 *  nasce na pose e assenta no repouso; sair faz o caminho
 *  inverso até a pose espelhada. Sem animação (escolha da loja)
 *  ou animações reduzidas: direto, sem piscada. */
final class TransitionAnim {
    private TransitionAnim() { }

    // geração por vista: cancelar uma saída e começar outra
    // animação na mesma vista não pode disparar o endAction
    // antigo (ViewPropertyAnimator chama o endAction ao
    // cancelar) — só a geração vigente conclui.
    private static final java.util.Map<View, Integer> generations =
            new java.util.WeakHashMap<>();

    static int nextGeneration(View view) {
        synchronized (generations) {
            int gen = generations.containsKey(view)
                    ? generations.get(view) + 1 : 1;
            generations.put(view, gen);
            return gen;
        }
    }

    static boolean isCurrent(View view, int generation) {
        synchronized (generations) {
            Integer gen = generations.get(view);
            return gen != null && gen == generation;
        }
    }

    /** Invalida qualquer endAction pendente da vista. */
    static void cancelPending(View view) {
        if (view == null) return;
        nextGeneration(view);
        view.animate().cancel();
    }

    static boolean enabled(MainActivity host) {
        return Appearance.transition != Appearance.TRANS_NONE
                && !host.animationsReduced();
    }

    static void reset(View view) {
        if (view == null) return;
        nextGeneration(view);
        view.setLayerType(View.LAYER_TYPE_NONE, null);
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setRotationY(0f);
    }

    /** Duração efetiva da transição (0 se desligada). */
    static long durationMs(boolean soft) {
        return durationMs(soft, Motion.CAT_JANELAS);
    }

    static long durationMs(boolean soft, int category) {
        float[] pose = Motion.pose(Appearance.transition, 1, soft, false);
        return Motion.duration(
                Math.round(pose[Motion.POSE_DURATION_BASE]),
                category);
    }

    /** Entrada: nasce na pose da transição escolhida e assenta. */
    static void applyEnter(MainActivity host, View view,
                           int direction, boolean soft) {
        applyEnter(host, view, direction, soft,
                Motion.CAT_JANELAS);
    }

    static void applyEnter(MainActivity host, View view,
                           int direction, boolean soft,
                           int category) {
        if (view == null) return;
        final int gen = nextGeneration(view);
        view.animate().cancel();
        if (!enabled(host)) {
            reset(view);
            return;
        }
        float[] pose = Motion.pose(Appearance.transition,
                direction, soft, false);
        view.setAlpha(pose[Motion.POSE_ALPHA]);
        view.setTranslationX(host.dp(Math.round(pose[Motion.POSE_TX_DP])));
        view.setTranslationY(host.dp(Math.round(pose[Motion.POSE_TY_DP])));
        view.setScaleX(pose[Motion.POSE_SCALE]);
        view.setScaleY(pose[Motion.POSE_SCALE]);
        view.setCameraDistance(host.dp(900));
        view.setRotationY(pose[Motion.POSE_ROT_Y]);
        // camada de hardware so durante a transicao: alfa/
        // transform compoem na GPU sem redesenhar a hierarquia
        // a cada quadro; reset() tira ao assentar
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        view.animate().alpha(1f).translationX(0f).translationY(0f)
                .scaleX(1f).scaleY(1f).rotationY(0f)
                .setDuration(Motion.duration(
                        Math.round(pose[Motion.POSE_DURATION_BASE]),
                        category))
                .setInterpolator(MotionCurves.forKind(
                        Math.round(pose[Motion.POSE_CURVE])))
                .withEndAction(() -> {
                    if (isCurrent(view, gen)) reset(view);
                })
                .start();
    }

    /** Saída: do repouso até a pose espelhada da entrada, no
     *  mesmo relógio; endAction roda uma vez (na hora, se a
     *  transição estiver desligada). */
    static void applyExit(MainActivity host, View view,
                          int direction, boolean soft,
                          Runnable endAction) {
        applyExit(host, view, direction, soft, endAction,
                Motion.CAT_JANELAS);
    }

    static void applyExit(MainActivity host, View view,
                          int direction, boolean soft,
                          Runnable endAction, int category) {
        if (view == null) {
            if (endAction != null) endAction.run();
            return;
        }
        final int gen = nextGeneration(view);
        view.animate().cancel();
        if (!enabled(host)) {
            reset(view);
            if (endAction != null) endAction.run();
            return;
        }
        float[] pose = Motion.pose(Appearance.transition,
                direction, soft, false);
        view.setCameraDistance(host.dp(900));
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        view.animate().alpha(0f)
                .translationX(host.dp(Math.round(pose[Motion.POSE_TX_DP])))
                .translationY(host.dp(Math.round(pose[Motion.POSE_TY_DP])))
                .scaleX(pose[Motion.POSE_SCALE])
                .scaleY(pose[Motion.POSE_SCALE])
                .rotationY(pose[Motion.POSE_ROT_Y])
                .setDuration(Motion.duration(
                        Math.round(pose[Motion.POSE_DURATION_BASE]),
                        category))
                // mesma curva da entrada: os dois lados da troca
                // (quem sai e quem entra) andam encaixados no
                // mesmo relogio 1x, sem um adiantar do outro
                .setInterpolator(MotionCurves.forKind(
                        Math.round(pose[Motion.POSE_CURVE])))
                .withEndAction(() -> {
                    if (isCurrent(view, gen)) {
                        view.setLayerType(View.LAYER_TYPE_NONE, null);
                        if (endAction != null) endAction.run();
                    }
                })
                .start();
    }
}
