package com.victor.victorcria;

import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;

/** Interpoladores únicos e reutilizados de todas as animações de
 *  interface, espelhando Motion.controlPoints/ease: criar um novo
 *  a cada animação custava alocação no caminho quente e cada tela
 *  acabava com uma curva um pouco diferente (movimento dessincronizado). */
final class MotionCurves {
    private MotionCurves() { }

    static final Interpolator OUT = path(Motion.CURVE_OUT);
    static final Interpolator IN = path(Motion.CURVE_IN);
    static final Interpolator STANDARD = path(Motion.CURVE_STANDARD);
    static final Interpolator LINEAR = new LinearInterpolator();
    /** Assentamento elástico curto (overscroll, retorno de seção). */
    static final Interpolator ELASTIC = new OvershootInterpolator(0.25f);
    /** Entrada com presença (mascote, assentamento da loja). */
    static final Interpolator POP = new OvershootInterpolator(0.45f);
    static final Interpolator POP_STRONG = new OvershootInterpolator(0.65f);

    private static Interpolator path(int curve) {
        float[] c = Motion.controlPoints(curve);
        return new PathInterpolator(c[0], c[1], c[2], c[3]);
    }

    static Interpolator forKind(int curve) {
        switch (curve) {
            case Motion.CURVE_IN: return IN;
            case Motion.CURVE_STANDARD: return STANDARD;
            case Motion.CURVE_OVERSHOOT: return POP;
            case Motion.CURVE_LINEAR: return LINEAR;
            case Motion.CURVE_OUT:
            default: return OUT;
        }
    }
}
