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
 *  Uma tabela só (Motion.pose), um relógio só a 0,80x: entrar
 *  nasce na pose e assenta no repouso; sair faz o caminho
 *  inverso até a pose espelhada. Sem animação (escolha da loja)
 *  ou animações reduzidas: direto, sem piscada. */
final class TransitionAnim {
    private TransitionAnim() { }

    static boolean enabled(MainActivity host) {
        return Appearance.transition != Appearance.TRANS_NONE
                && !host.animationsReduced();
    }

    static void reset(View view) {
        if (view == null) return;
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setRotationY(0f);
    }

    /** Duração efetiva da transição (0 se desligada). */
    static long durationMs(boolean soft) {
        float[] pose = Motion.pose(Appearance.transition, 1, soft, false);
        return Motion.duration(Math.round(pose[Motion.POSE_DURATION_BASE]));
    }

    /** Entrada: nasce na pose da transição escolhida e assenta. */
    static void applyEnter(MainActivity host, View view,
                           int direction, boolean soft) {
        if (view == null) return;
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
        view.animate().alpha(1f).translationX(0f).translationY(0f)
                .scaleX(1f).scaleY(1f).rotationY(0f)
                .setDuration(Motion.duration(
                        Math.round(pose[Motion.POSE_DURATION_BASE])))
                .setInterpolator(MotionCurves.forKind(
                        Math.round(pose[Motion.POSE_CURVE])))
                .withEndAction(() -> reset(view))
                .start();
    }

    /** Saída: do repouso até a pose espelhada da entrada, no
     *  mesmo relógio; endAction roda uma vez (na hora, se a
     *  transição estiver desligada). */
    static void applyExit(MainActivity host, View view,
                          int direction, boolean soft,
                          Runnable endAction) {
        if (view == null) {
            if (endAction != null) endAction.run();
            return;
        }
        view.animate().cancel();
        if (!enabled(host)) {
            reset(view);
            if (endAction != null) endAction.run();
            return;
        }
        float[] pose = Motion.pose(Appearance.transition,
                direction, soft, false);
        view.setCameraDistance(host.dp(900));
        view.animate().alpha(0f)
                .translationX(host.dp(Math.round(pose[Motion.POSE_TX_DP])))
                .translationY(host.dp(Math.round(pose[Motion.POSE_TY_DP])))
                .scaleX(pose[Motion.POSE_SCALE])
                .scaleY(pose[Motion.POSE_SCALE])
                .rotationY(pose[Motion.POSE_ROT_Y])
                .setDuration(Motion.duration(
                        Math.round(pose[Motion.POSE_DURATION_BASE])))
                .setInterpolator(MotionCurves.STANDARD)
                .withEndAction(() -> {
                    if (endAction != null) endAction.run();
                })
                .start();
    }
}
