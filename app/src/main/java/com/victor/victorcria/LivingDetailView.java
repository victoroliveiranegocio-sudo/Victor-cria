package com.victor.victorcria;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;

/**
 * Controlador do detalhe vivo (ver LivingDetail): agenda gestos
 * raros na foto/avatar da abertura, do menu, do Perfil e dos
 * diálogos de espera, e a reação ao iniciar uma ação.
 *
 * Sem consumo em segundo plano: tudo roda no handler principal,
 * onPause cancela agendamento e animação e devolve a vista ao
 * repouso; vista desanexada sai do registro sozinha. Com
 * acessibilidade ligada ou animações reduzidas, nada se mexe.
 */
final class LivingDetailView {
    private final MainActivity host;
    private final View view;
    private final int context;
    private int sequence = 0;
    private AnimatorSet running;
    private boolean stopped = true;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!view.isAttachedToWindow()) {
                detach();
                return;
            }
            if (!canAnimateNow()) {
                // escondida (tela retida/menu atrás da splash) ou
                // acessibilidade: não gasta o gesto, só reconfere
                // depois — em primeiro plano, sem acordar o aparelho
                schedule(host.splashShowing
                        && context != LivingDetail.CONTEXT_SPLASH
                        ? 1200L : 15000L);
                return;
            }
            int gesture = LivingDetail.gestureFor(context, sequence);
            sequence++;
            play(gesture);
            schedule(LivingDetail.idleDelayMs(context, sequence));
        }
    };

    private LivingDetailView(MainActivity host, View view, int context) {
        this.host = host;
        this.view = view;
        this.context = context;
    }

    /** Liga o detalhe vivo numa foto/avatar. Uma vista, um
     *  controlador: religar a mesma vista não duplica agendamento. */
    static LivingDetailView attach(MainActivity host, View view,
                                   int context) {
        if (host == null || view == null) return null;
        for (LivingDetailView c : host.livingDetails) {
            if (c.view == view) return c;
        }
        LivingDetailView controller =
                new LivingDetailView(host, view, context);
        host.livingDetails.add(controller);
        view.addOnAttachStateChangeListener(
                new View.OnAttachStateChangeListener() {
                    @Override public void onViewAttachedToWindow(View v) {
                        controller.start();
                    }
                    @Override public void onViewDetachedFromWindow(View v) {
                        controller.detach();
                    }
                });
        if (view.isAttachedToWindow()) controller.start();
        return controller;
    }

    /** Reação ao iniciar uma ação (Iniciar, trocar de aba, tocar
     *  na foto): pulso discreto no mesmo ritmo, sem atrasar a
     *  ação — quem chamou segue o caminho na hora. */
    static void react(MainActivity host, View view) {
        if (host == null || view == null) return;
        for (LivingDetailView c : host.livingDetails) {
            if (c.view == view) {
                c.reactNow();
                return;
            }
        }
    }

    /** Segundo plano: cancela tudo e volta ao repouso. Chamado
     *  do onPause — nenhum callback sobrevive fora da tela. */
    static void stopAll(MainActivity host) {
        for (LivingDetailView c :
                new java.util.ArrayList<>(host.livingDetails)) {
            c.stop();
        }
    }

    /** Voltou ao primeiro plano: retoma só o que continua na tela. */
    static void resumeAll(MainActivity host) {
        for (LivingDetailView c :
                new java.util.ArrayList<>(host.livingDetails)) {
            if (c.view.isAttachedToWindow()) c.start();
            else c.detach();
        }
    }

    private boolean canAnimateNow() {
        return LivingDetail.shouldAnimate(host.appForeground,
                view.isAttachedToWindow(), view.isShown(),
                host.accessibilityOn(), host.animationsReduced())
                && !(host.splashShowing
                        && context != LivingDetail.CONTEXT_SPLASH);
    }

    private void start() {
        if (!stopped) return;
        stopped = false;
        schedule(LivingDetail.idleDelayMs(context, sequence));
    }

    private void stop() {
        stopped = true;
        host.mainHandler.removeCallbacks(tick);
        cancelRunning();
        rest();
    }

    private void detach() {
        stop();
        host.livingDetails.remove(this);
    }

    private void schedule(long delayMs) {
        host.mainHandler.removeCallbacks(tick);
        if (!stopped) host.mainHandler.postDelayed(tick, delayMs);
    }

    private void reactNow() {
        if (!canAnimateNow()) return;
        play(LivingDetail.GESTURE_ACTION);
        // a reação conta como presença: o próximo gesto ocioso
        // espera o intervalo raro inteiro, sem empilhar movimento
        if (sequence == 0) sequence = 1;
        schedule(LivingDetail.idleDelayMs(context, sequence));
    }

    private void play(int gesture) {
        float[] pose = LivingDetail.pose(gesture);
        if (!LivingDetail.poseIsDiscreet(pose)) return;
        cancelRunning();
        rest();
        float rotation = pose[LivingDetail.POSE_ROTATION];
        // na espera o balanço alterna o lado, como quem aguarda
        if (gesture == LivingDetail.GESTURE_WAITING
                && sequence % 2 == 0) {
            rotation = -rotation;
        }
        long dur = Motion.duration(
                Math.round(pose[LivingDetail.POSE_DURATION_BASE]));
        float ty = host.dp(Math.round(pose[LivingDetail.POSE_TY_DP]));
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(view, "scaleX",
                        1f, pose[LivingDetail.POSE_SCALE], 1f),
                ObjectAnimator.ofFloat(view, "scaleY",
                        1f, pose[LivingDetail.POSE_SCALE], 1f),
                ObjectAnimator.ofFloat(view, "rotation",
                        0f, rotation, 0f),
                ObjectAnimator.ofFloat(view, "translationY",
                        0f, ty, 0f));
        set.setDuration(dur);
        set.setInterpolator(MotionCurves.STANDARD);
        running = set;
        set.start();
    }

    private void cancelRunning() {
        if (running != null) {
            running.cancel();
            running = null;
        }
    }

    private void rest() {
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setRotation(0f);
        view.setTranslationY(0f);
    }
}
