package com.victor.victorcria;

/**
 * Física da inércia de rolagem do PDF: decaimento exponencial da
 * velocidade (desaceleração gradual, pouso suave) em vez do corte
 * seco do OverScroller ao bater no fim da faixa de páginas — era
 * isso que fazia a rolagem rápida "parar de vez".
 *
 * Pura (sem Android) para poder ser simulada nos testes.
 */
public final class FlingPhysics {
    /** Constante de tempo do decaimento: v(t) = v0 * exp(-t/TAU). */
    public static final float TAU_MS = 620f;
    /** Abaixo disso a inércia pousou (menos de 0,5 px por quadro). */
    public static final float STOP_PX_S = 28f;
    /** Teto de velocidade inicial: rolagem rápida sem disparar. */
    public static final float MAX_PX_S = 20000f;
    /** Aproximação da borda: a velocidade do passo vira dist/EDGE_TAU. */
    public static final float EDGE_TAU_MS = 170f;
    /** Freando na borda, a velocidade guardada decai mais rápido. */
    public static final float EDGE_DECAY_MS = 150f;

    private FlingPhysics() {}

    /** Velocidade após dtMs de decaimento exponencial. */
    public static float decay(float velocity, float dtMs) {
        if (Float.isNaN(velocity) || Float.isInfinite(velocity)) return 0f;
        return velocity * (float) Math.exp(-dtMs / TAU_MS);
    }

    /** Decaimento extra enquanto freia encostado na borda. */
    public static float decayAtEdge(float velocity, float dtMs) {
        return decay(velocity, dtMs)
                * (float) Math.exp(-dtMs / EDGE_DECAY_MS);
    }

    /**
     * Passo de um eixo neste quadro, sem nunca passar da borda.
     * Longe da borda é v*dt; perto dela a velocidade do passo é
     * limitada a distância/EDGE_TAU, então a posição se aproxima
     * da borda em curva exponencial e pousa sem bater.
     * A velocidade guardada NÃO é cortada aqui: se a faixa de
     * páginas avançar (borda se afasta), a inércia continua com a
     * velocidade que restou do decaimento.
     */
    public static float axisStep(float pos, float velocity, float dtMs,
                                 float min, float max) {
        if (velocity == 0f || dtMs <= 0f || max <= min
                || Float.isNaN(velocity) || Float.isNaN(pos)) return 0f;
        float dist = velocity > 0f ? max - pos : pos - min;
        if (dist <= 0f) return 0f;
        if (dist < 0.35f) return velocity > 0f ? dist : -dist;
        float stepVelocity = Math.min(Math.abs(velocity),
                dist / (EDGE_TAU_MS / 1000f));
        float step = stepVelocity * dtMs / 1000f;
        if (step > dist) step = dist;
        return velocity > 0f ? step : -step;
    }

    /** true quando o passo foi freado pela borda (não é v*dt). */
    public static boolean braking(float step, float velocity, float dtMs) {
        return Math.abs(step) < Math.abs(velocity) * dtMs / 1000f - 0.01f;
    }

    public static boolean settled(float vx, float vy) {
        if (Float.isNaN(vx) || Float.isNaN(vy)) return true;
        return Math.hypot(vx, vy) < STOP_PX_S;
    }

    /** Limita a magnitude preservando a direção. */
    public static float[] cap(float vx, float vy) {
        double speed = Math.hypot(vx, vy);
        if (Double.isNaN(speed)) return new float[]{0f, 0f};
        if (speed <= MAX_PX_S || speed == 0) return new float[]{vx, vy};
        float factor = (float) (MAX_PX_S / speed);
        return new float[]{vx * factor, vy * factor};
    }
}
