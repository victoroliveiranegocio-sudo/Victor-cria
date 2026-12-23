package com.victor.victorcria;

/**
 * Mascotes de perfil: personagens pré-instalados, desenhados por
 * código (sem GIF nem arquivo), que moram na Loja de temas e,
 * escolhidos, viram o avatar do Perfil sobre fundo branco.
 *
 * Estética carneirinho: pelúcia macia, redondinha, tons
 * pastel, bochechas rosadas e olhinhos brilhantes nos oito.
 *
 * Diferente do mascote de pausas (emoções de estudo, GIFs
 * instaláveis), o de perfil só acolhe: num ciclo calmo ele olha
 * para um lado, olha para o outro, sorri, dá tchau e pisca um
 * olho de forma sacana — como o avatar que age de tempos em
 * tempos, sem virar distração. Lógica pura e testável; quem
 * desenha é ProfileMascotView, e só em primeiro plano.
 *
 * A escolha persiste no data.json (profileMascotId), logo entra
 * no backup completo junto do perfil. "" = minha foto (padrão).
 *
 * O mascote em uso é também o de entrada e saída do app: na
 * abertura ele dá um oi acenando (MODE_GREET, depois volta ao
 * ciclo calmo) e na confirmação de saída chora dando tchau
 * (MODE_GOODBYE). Sem mascote de perfil, entrada/saída seguem
 * como sempre foram (foto / mascote de pausas cansado).
 */
final class ProfileMascots {
    private ProfileMascots() { }

    static final String[] IDS = {
        "fantasma", "cachorrinho", "panda", "capivara",
        "gatinho", "sapinho", "corujinha", "raposinha",
    };
    static final String[] NAMES = {
        "Fantasma", "Cachorrinho", "Panda", "Capivara",
        "Gatinho", "Sapinho", "Corujinha", "Raposinha",
    };
    static final String[] DESCS = {
        "pelúcia lavanda, pisca sacana",
        "pelúcia caramelo, dá tchau",
        "pelúcia calma, sorri de leve",
        "pelúcia tranquila, olhar sereno",
        "pelúcia curiosa, olha pros lados",
        "pelúcia menta, sorriso largo",
        "pelúcia olhuda e acolhedora",
        "pelúcia esperta, piscadinha sacana",
    };

    // linguagem visual única dos oito (quem desenha é a View)
    static final String STYLE = "carneirinho-pelucia-pastel";
    static final boolean PLUSH_ROUND = true;
    static final boolean PLUSH_PASTEL = true;
    static final boolean PLUSH_CHEEKS = true;
    static final boolean PLUSH_SHINY_EYES = true;

    static int count() { return IDS.length; }

    static boolean isValid(String id) {
        if (id == null) return false;
        for (String known : IDS) if (known.equals(id)) return true;
        return false;
    }

    /** Id salvo/backup antigo ou editado: desconhecido volta
     *  para "" (minha foto), nunca quebra o avatar. */
    static String normalize(String id) {
        return isValid(id) ? id : "";
    }

    static int indexOf(String id) {
        if (id == null) return -1;
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return i;
        }
        return -1;
    }

    static String nameFor(String id) {
        int i = indexOf(id);
        return i >= 0 ? NAMES[i] : "Minha foto";
    }

    // ciclo acolhedor completo; depois recomeça sem corte
    static final long CYCLE_MS = 12000L;

    // pose: índices do vetor devolvido por poseAt()
    static final int POSE_GAZE_X = 0;    // -1 esquerda .. 1 direita
    static final int POSE_GAZE_Y = 1;    // -1 cima .. 1 baixo
    static final int POSE_SMILE = 2;     // 0 neutro .. 1 sorrisão
    static final int POSE_WINK = 3;      // 0 aberto .. 1 olho piscado
    static final int POSE_BLINK = 4;     // 0 aberto .. 1 pálpebra fechada
    static final int POSE_WAVE = 5;      // 0 braço abaixado .. 1 tchau
    static final int POSE_WAVE_SWING = 6;// -1 .. 1 balanço da patinha
    static final int POSE_TILT = 7;      // inclinação da cabeça, graus
    static final int POSE_BOB = 8;       // sobe/desce, fração do tamanho
    static final int POSE_TEARS = 9;     // 0 seco .. 1 chorando
    static final int POSE_TEAR_PHASE = 10; // 0..1 queda das lágrimas
    static final int POSE_SAD = 11;      // 0 .. 1 boquinha triste
    static final int POSE_BUBBLE = 12;   // 0 .. 1 balãozinho de fala
    static final int POSE_SIZE = 13;

    // cenas do mascote em uso
    static final int MODE_CYCLE = 0;   // ciclo acolhedor do avatar
    static final int MODE_GREET = 1;   // entrada: dando um oi
    static final int MODE_GOODBYE = 2; // saída: chorando, tchau
    static final long GREET_MS = 4200L; // oi, depois ciclo calmo

    /** Pose no instante do ciclo. Linha do tempo (12s):
     *  repouso sorrindo -> olha pra esquerda -> olha pra direita
     *  -> sorrisão com pulinho -> tchau com a patinha -> piscada
     *  sacana com a cabeça inclinada -> repouso. Tudo entra e sai
     *  com curva suave, sem corte entre ações. */
    static float[] poseAt(long elapsedMs) {
        long t = ((elapsedMs % CYCLE_MS) + CYCLE_MS) % CYCLE_MS;
        float[] pose = new float[POSE_SIZE];

        // olhar para os lados: esquerda, depois direita
        pose[POSE_GAZE_X] = -envelope(t, 1600, 2000, 2800, 3200)
                + envelope(t, 3200, 3600, 4400, 4800);
        pose[POSE_GAZE_Y] = 0.15f * Math.abs(pose[POSE_GAZE_X]);

        // sorriso: base acolhedora, cresce no sorrisão e na
        // piscada sacana (boca de lado, quem desenha decide)
        float grin = envelope(t, 4800, 5300, 6300, 6800);
        float wink = envelope(t, 9200, 9500, 10600, 11000);
        pose[POSE_SMILE] = clamp01(0.35f + 0.65f * grin
                + 0.45f * wink);
        pose[POSE_WINK] = wink;

        // tchau: patinha sobe e balança três vezes
        float wave = envelope(t, 6800, 7200, 8800, 9200);
        pose[POSE_WAVE] = wave;
        if (wave > 0f && t >= 7200 && t <= 8800) {
            double phase = (t - 7200) / 1600.0 * Math.PI * 2.0 * 3.0;
            pose[POSE_WAVE_SWING] = (float) Math.sin(phase) * wave;
        }

        // cabeça: acompanha o olhar de leve, inclina na piscada;
        // corpo flutua/pula de leve o ciclo inteiro (respiro)
        pose[POSE_TILT] = 2.2f * pose[POSE_GAZE_X] + 5f * wink
                - 2f * wave;
        double breathe = Math.sin(t / (double) CYCLE_MS
                * Math.PI * 2.0 * 3.0);
        pose[POSE_BOB] = (float) (0.008 * breathe)
                - 0.02f * grin * (float) Math.abs(
                        Math.sin((t - 4800) / 2000.0 * Math.PI * 2.0));

        // piscar natural dos dois olhos, fora da piscada sacana
        pose[POSE_BLINK] = wink > 0.05f ? 0f : blinkAt(t);
        return pose;
    }

    /** Pose da cena: entrada dá oi e depois cai no ciclo;
     *  saída chora dando tchau em loop; avatar é o ciclo. */
    static float[] poseAt(long elapsedMs, int mode) {
        if (mode == MODE_GREET) {
            if (elapsedMs < GREET_MS) return greetPoseAt(elapsedMs);
            return poseAt(elapsedMs - GREET_MS);
        }
        if (mode == MODE_GOODBYE) return goodbyePoseAt(elapsedMs);
        return poseAt(elapsedMs);
    }

    /** Oi da abertura: patinha sobe acenando, sorrisão, pulinho
     *  feliz e balãozinho "Oi!" — depois assenta pro ciclo. */
    private static float[] greetPoseAt(long t) {
        float[] pose = new float[POSE_SIZE];
        float wave = envelope(t, 250, 650, 3000, 3600);
        pose[POSE_WAVE] = wave;
        if (wave > 0f && t >= 650 && t <= 3000) {
            double phase = (t - 650) / 2350.0 * Math.PI * 2.0 * 4.0;
            pose[POSE_WAVE_SWING] = (float) Math.sin(phase) * wave;
        }
        pose[POSE_SMILE] = clamp01(0.45f + 0.55f
                * envelope(t, 300, 800, 3200, 4000));
        pose[POSE_BUBBLE] = envelope(t, 500, 900, 3000, 3600);
        pose[POSE_TILT] = -3f * wave;
        // pulinhos de alegria enquanto acena
        pose[POSE_BOB] = -0.022f * wave * (float) Math.abs(
                Math.sin(t / 2350.0 * Math.PI * 2.0 * 2.0));
        pose[POSE_BLINK] = blinkAt(t % CYCLE_MS);
        return pose;
    }

    /** Tchau da saída: chora com lágrimas caindo, boquinha
     *  triste tremendo, olhar pra baixo e aceno lento — em loop
     *  enquanto a confirmação estiver na tela. */
    private static float[] goodbyePoseAt(long t) {
        long cycle = 4800L;
        long lt = ((t % cycle) + cycle) % cycle;
        float[] pose = new float[POSE_SIZE];
        float wave = envelope(lt, 200, 700, 4200, 4700);
        pose[POSE_WAVE] = wave;
        if (wave > 0f && lt >= 700 && lt <= 4200) {
            double phase = (lt - 700) / 3500.0 * Math.PI * 2.0 * 3.0;
            pose[POSE_WAVE_SWING] = (float) Math.sin(phase) * wave;
        }
        pose[POSE_SAD] = envelope(lt, 0, 600, 4300, 4800);
        pose[POSE_TEARS] = envelope(lt, 400, 1000, 4200, 4750);
        pose[POSE_TEAR_PHASE] = (lt % 1200L) / 1200f;
        pose[POSE_BUBBLE] = envelope(lt, 800, 1300, 4000, 4600);
        pose[POSE_GAZE_Y] = 0.55f * pose[POSE_SAD];
        pose[POSE_TILT] = 3.5f * pose[POSE_SAD];
        // soluço: sobe e desce curtinho, sem alegria
        pose[POSE_BOB] = 0.012f * pose[POSE_SAD]
                + 0.006f * (float) Math.sin(
                        lt / (double) cycle * Math.PI * 2.0 * 6.0);
        // piscar lento e molhado
        pose[POSE_BLINK] = envelope(lt, 2100, 2250, 2450, 2650);
        return pose;
    }

    /** Pose parada (acessibilidade/animações reduzidas): o
     *  personagem sorrindo, olhando pra frente, sem movimento. */
    static float[] stillPose() {
        return stillPose(MODE_CYCLE);
    }

    /** Parado por cena: oi acenando com balão, ou tchau triste
     *  com uma lágrima — a cena se lê mesmo sem movimento. */
    static float[] stillPose(int mode) {
        float[] pose = new float[POSE_SIZE];
        if (mode == MODE_GREET) {
            pose[POSE_SMILE] = 0.9f;
            pose[POSE_WAVE] = 1f;
            pose[POSE_BUBBLE] = 1f;
            pose[POSE_TILT] = -3f;
        } else if (mode == MODE_GOODBYE) {
            pose[POSE_SAD] = 1f;
            pose[POSE_TEARS] = 0.8f;
            pose[POSE_TEAR_PHASE] = 0.35f;
            pose[POSE_WAVE] = 1f;
            pose[POSE_BUBBLE] = 1f;
            pose[POSE_GAZE_Y] = 0.55f;
            pose[POSE_TILT] = 3.5f;
        } else {
            pose[POSE_SMILE] = 0.6f;
        }
        return pose;
    }

    private static float blinkAt(long t) {
        // piscadas curtas em instantes irregulares do ciclo
        long[] starts = {1100L, 5050L, 7600L, 11400L};
        for (long start : starts) {
            float b = envelope(t, start, start + 70,
                    start + 110, start + 200);
            if (b > 0f) return b;
        }
        return 0f;
    }

    /** Sobe suave, segura, desce suave — 0 fora, 1 no platô. */
    private static float envelope(long t, long in0, long in1,
                                  long out0, long out1) {
        if (t <= in0 || t >= out1) return 0f;
        if (t < in1) return smooth((t - in0) / (float) (in1 - in0));
        if (t <= out0) return 1f;
        return 1f - smooth((t - out0) / (float) (out1 - out0));
    }

    private static float smooth(float x) {
        x = clamp01(x);
        return x * x * (3f - 2f * x);
    }

    private static float clamp01(float x) {
        return x < 0f ? 0f : x > 1f ? 1f : x;
    }

    /** Teto de amplitude: nenhuma pose, nem futura, exagera. */
    static boolean poseIsGentle(float[] pose) {
        return pose != null && pose.length >= POSE_SIZE
                && Math.abs(pose[POSE_GAZE_X]) <= 1f
                && Math.abs(pose[POSE_GAZE_Y]) <= 1f
                && pose[POSE_SMILE] >= 0f && pose[POSE_SMILE] <= 1f
                && pose[POSE_WINK] >= 0f && pose[POSE_WINK] <= 1f
                && pose[POSE_BLINK] >= 0f && pose[POSE_BLINK] <= 1f
                && pose[POSE_WAVE] >= 0f && pose[POSE_WAVE] <= 1f
                && Math.abs(pose[POSE_WAVE_SWING]) <= 1f
                && Math.abs(pose[POSE_TILT]) <= 8f
                && Math.abs(pose[POSE_BOB]) <= 0.04f
                && pose[POSE_TEARS] >= 0f && pose[POSE_TEARS] <= 1f
                && pose[POSE_TEAR_PHASE] >= 0f
                && pose[POSE_TEAR_PHASE] <= 1f
                && pose[POSE_SAD] >= 0f && pose[POSE_SAD] <= 1f
                && pose[POSE_BUBBLE] >= 0f
                && pose[POSE_BUBBLE] <= 1f;
    }
}
