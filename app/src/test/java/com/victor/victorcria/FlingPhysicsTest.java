package com.victor.victorcria;

public final class FlingPhysicsTest {
    public static void main(String[] args) {
        // decaimento gradual: nunca corta de uma vez, sempre diminui
        float v = 8000f;
        float prev = v;
        for (int i = 0; i < 500 && !FlingPhysics.settled(v, 0f); i++) { // TAU maior: rolagem rapida viaja mais
            v = FlingPhysics.decay(v, 16f);
            check(v < prev && v > 0f, "velocidade desacelera sem zerar de vez");
            prev = v;
        }
        check(FlingPhysics.settled(v, 0f), "inércia pousa abaixo do limiar");

        // distância total finita e proporcional à velocidade inicial
        float distFast = simulate(8000f, -100000f, 0f);
        float distSlow = simulate(2000f, -100000f, 0f);
        check(distFast > distSlow * 3f, "rolagem rápida viaja mais");
        check(distFast < 8000f * FlingPhysics.TAU_MS / 1000f * 1.05f,
                "distância limitada pelo decaimento");

        // borda do livro: aproxima em curva, nunca passa, pousa nela
        float pos = -300f, vel = -9000f;
        float lastStep = Float.MAX_VALUE;
        for (int i = 0; i < 600; i++) {
            float step = FlingPhysics.axisStep(pos, vel, 16f, -1200f, 0f);
            check(pos + step >= -1200f, "nunca passa da borda");
            if (pos < -1100f && step != 0f) {
                check(Math.abs(step) <= lastStep + 0.01f,
                        "passo encolhe ao pousar na borda");
                lastStep = Math.abs(step);
            }
            pos += step;
            vel = FlingPhysics.braking(step, vel, 16f)
                    ? FlingPhysics.decayAtEdge(vel, 16f)
                    : FlingPhysics.decay(vel, 16f);
            if (FlingPhysics.settled(vel, 0f) && pos <= -1199f) break;
        }
        check(pos >= -1200f && pos < -1198f, "pousa encostado na borda");
        check(FlingPhysics.settled(vel, 0f), "velocidade some no pouso");

        // encostado na borda da faixa, a velocidade guardada não é
        // zerada: se a faixa avançar, a inércia continua
        float parked = FlingPhysics.decayAtEdge(-6000f, 16f);
        check(parked < -4000f, "velocidade preservada ao encostar na faixa");
        float resumed = FlingPhysics.axisStep(-600f, parked, 16f, -5000f, 0f);
        check(resumed < -50f, "inércia retoma após o avanço da faixa");

        // teto de velocidade preserva a direção
        float[] capped = FlingPhysics.cap(30000f, 40000f);
        check(Math.abs(Math.hypot(capped[0], capped[1])
                - FlingPhysics.MAX_PX_S) < 1f, "teto de velocidade");
        check(Math.abs(capped[1] / capped[0] - 4f / 3f) < 0.01f,
                "direção preservada no teto");
        check(FlingPhysics.settled(Float.NaN, 0f), "NaN pousa");
        check(FlingPhysics.decay(Float.NaN, 16f) == 0f, "decay NaN zera");
        check(FlingPhysics.cap(Float.NaN, 0f)[0] == 0f, "cap NaN zera");
        System.out.println("FlingPhysicsTest: todos passaram");
    }

    private static float simulate(float v0, float min, float max) {
        float pos = max, vel = -v0, travelled = 0f;
        for (int i = 0; i < 1000 && !FlingPhysics.settled(vel, 0f); i++) {
            float step = FlingPhysics.axisStep(pos, vel, 16f, min, max);
            pos += step;
            travelled += Math.abs(step);
            vel = FlingPhysics.decay(vel, 16f);
        }
        return travelled;
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
    }
}
