package com.victor.victorcria;

/** Mascotes de perfil: catálogo pré-instalado, id salvo seguro
 *  (backup antigo/editado volta pra foto) e ciclo acolhedor com
 *  olhar pros lados, sorrisão, tchau e piscada sacana — sempre
 *  dentro do teto de amplitude. */
public final class ProfileMascotsTest {
    private static int checks = 0;

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // catálogo: os pedidos e mais alguns, ids únicos
        ok("pelo menos 8 mascotes", ProfileMascots.count() >= 8);
        for (String id : new String[]{"fantasma", "cachorrinho",
                "panda", "capivara"}) {
            ok("tem " + id, ProfileMascots.isValid(id));
        }
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < ProfileMascots.count(); i++) {
            ok("id único " + ProfileMascots.IDS[i],
                    seen.add(ProfileMascots.IDS[i]));
            ok("nome presente " + i,
                    ProfileMascots.NAMES[i] != null
                            && !ProfileMascots.NAMES[i].isEmpty());
            ok("descrição presente " + i,
                    ProfileMascots.DESCS[i] != null
                            && !ProfileMascots.DESCS[i].isEmpty());
            ok("normalize mantém " + ProfileMascots.IDS[i],
                    ProfileMascots.IDS[i].equals(ProfileMascots
                            .normalize(ProfileMascots.IDS[i])));
        }
        // estética carneirinho nos oito: pelúcia pastel
        ok("estilo carneirinho",
                "carneirinho-pelucia-pastel".equals(ProfileMascots.STYLE));
        ok("pelúcia redondinha e pastel",
                ProfileMascots.PLUSH_ROUND && ProfileMascots.PLUSH_PASTEL);
        ok("bochechas e olhinhos brilhantes",
                ProfileMascots.PLUSH_CHEEKS
                        && ProfileMascots.PLUSH_SHINY_EYES);
        for (int i = 0; i < ProfileMascots.count(); i++) {
            ok("descrição de pelúcia " + ProfileMascots.IDS[i],
                    ProfileMascots.DESCS[i].startsWith("pelúcia"));
        }
        // id desconhecido/nulo volta pra minha foto, sem quebrar
        ok("desconhecido volta pra foto",
                "".equals(ProfileMascots.normalize("dragao")));
        ok("nulo volta pra foto",
                "".equals(ProfileMascots.normalize(null)));
        ok("vazio é minha foto",
                "".equals(ProfileMascots.normalize("")));
        ok("nome do vazio é Minha foto",
                "Minha foto".equals(ProfileMascots.nameFor("")));

        // ciclo: cada ação aparece no seu trecho
        float[] left = ProfileMascots.poseAt(2400);
        ok("olha pra esquerda", left[ProfileMascots.POSE_GAZE_X] < -0.8f);
        float[] right = ProfileMascots.poseAt(4000);
        ok("olha pra direita", right[ProfileMascots.POSE_GAZE_X] > 0.8f);
        float[] grin = ProfileMascots.poseAt(5800);
        ok("sorrisão", grin[ProfileMascots.POSE_SMILE] > 0.9f);
        float[] wave = ProfileMascots.poseAt(8000);
        ok("dá tchau", wave[ProfileMascots.POSE_WAVE] > 0.9f);
        float[] wink = ProfileMascots.poseAt(10000);
        ok("pisca um olho sacana", wink[ProfileMascots.POSE_WINK] > 0.9f);
        ok("piscada com sorriso de lado",
                wink[ProfileMascots.POSE_SMILE] > 0.6f);
        ok("piscada inclina a cabeça",
                wink[ProfileMascots.POSE_TILT] > 3f);
        // repouso no começo/fim: sem ação, só sorriso acolhedor
        float[] rest = ProfileMascots.poseAt(300);
        ok("repouso sem tchau nem piscada",
                rest[ProfileMascots.POSE_WAVE] == 0f
                        && rest[ProfileMascots.POSE_WINK] == 0f
                        && Math.abs(rest[ProfileMascots.POSE_GAZE_X]) < 0.1f);
        ok("repouso já sorri de leve",
                rest[ProfileMascots.POSE_SMILE] > 0.2f);
        // patinha balança nos dois sentidos durante o tchau
        boolean swingPos = false;
        boolean swingNeg = false;
        for (long t = 7200; t <= 8800; t += 40) {
            float s = ProfileMascots.poseAt(t)[ProfileMascots.POSE_WAVE_SWING];
            if (s > 0.5f) swingPos = true;
            if (s < -0.5f) swingNeg = true;
        }
        ok("tchau balança pros dois lados", swingPos && swingNeg);
        // piscar natural existe fora da piscada sacana
        ok("pisca os dois olhos de vez em quando",
                ProfileMascots.poseAt(1150)[ProfileMascots.POSE_BLINK] > 0.5f);
        ok("na piscada sacana não pisca os dois",
                wink[ProfileMascots.POSE_BLINK] == 0f);

        // ciclo inteiro dentro do teto, contínuo e sem corte
        float[] prev = ProfileMascots.poseAt(0);
        for (long t = 0; t < ProfileMascots.CYCLE_MS; t += 25) {
            float[] pose = ProfileMascots.poseAt(t);
            ok("pose gentil em " + t, ProfileMascots.poseIsGentle(pose));
            for (int i = 0; i < ProfileMascots.POSE_SIZE; i++) {
                // piscar é rápido por natureza; o resto é suave
                float limite = i == ProfileMascots.POSE_BLINK ? 0.65f
                        : i == ProfileMascots.POSE_TILT ? 1.0f : 0.35f;
                ok("sem salto em " + t + "/" + i,
                        Math.abs(pose[i] - prev[i]) < limite);
            }
            prev = pose;
        }
        // volta ao início igual (loop sem emenda) e tempo negativo
        float[] start = ProfileMascots.poseAt(0);
        float[] looped = ProfileMascots.poseAt(ProfileMascots.CYCLE_MS);
        float[] negative = ProfileMascots.poseAt(-1000);
        float[] negativeRef = ProfileMascots.poseAt(
                ProfileMascots.CYCLE_MS - 1000);
        for (int i = 0; i < ProfileMascots.POSE_SIZE; i++) {
            ok("loop fecha em " + i,
                    Math.abs(start[i] - looped[i]) < 0.001f);
            ok("tempo negativo normaliza em " + i,
                    Math.abs(negative[i] - negativeRef[i]) < 0.001f);
        }
        // pose parada: sorrindo, sem movimento nenhum
        float[] still = ProfileMascots.stillPose();
        ok("parado sorri", still[ProfileMascots.POSE_SMILE] > 0.4f);
        ok("parado sem ação",
                still[ProfileMascots.POSE_WAVE] == 0f
                        && still[ProfileMascots.POSE_WINK] == 0f
                        && still[ProfileMascots.POSE_GAZE_X] == 0f
                        && still[ProfileMascots.POSE_TILT] == 0f
                        && still[ProfileMascots.POSE_BOB] == 0f);

        // entrada: dando um oi acenando, com balãozinho
        float[] greet = ProfileMascots.poseAt(1500,
                ProfileMascots.MODE_GREET);
        ok("oi acena", greet[ProfileMascots.POSE_WAVE] > 0.9f);
        ok("oi sorri", greet[ProfileMascots.POSE_SMILE] > 0.9f);
        ok("oi tem balãozinho", greet[ProfileMascots.POSE_BUBBLE] > 0.9f);
        ok("oi sem lágrimas", greet[ProfileMascots.POSE_TEARS] == 0f);
        boolean greetSwingPos = false;
        boolean greetSwingNeg = false;
        for (long t = 650; t <= 3000; t += 40) {
            float sw = ProfileMascots.poseAt(t,
                    ProfileMascots.MODE_GREET)
                    [ProfileMascots.POSE_WAVE_SWING];
            if (sw > 0.5f) greetSwingPos = true;
            if (sw < -0.5f) greetSwingNeg = true;
        }
        ok("oi balança a patinha", greetSwingPos && greetSwingNeg);
        // depois do oi, assenta no ciclo calmo (sem repetir o oi)
        float[] afterGreet = ProfileMascots.poseAt(
                ProfileMascots.GREET_MS + 300,
                ProfileMascots.MODE_GREET);
        ok("depois do oi volta ao ciclo",
                afterGreet[ProfileMascots.POSE_BUBBLE] == 0f
                        && afterGreet[ProfileMascots.POSE_WAVE] == 0f);

        // saída: chorando dando tchau, em loop
        float[] bye = ProfileMascots.poseAt(2000,
                ProfileMascots.MODE_GOODBYE);
        ok("tchau acena", bye[ProfileMascots.POSE_WAVE] > 0.9f);
        ok("tchau chora", bye[ProfileMascots.POSE_TEARS] > 0.9f);
        ok("tchau boquinha triste", bye[ProfileMascots.POSE_SAD] > 0.9f);
        ok("tchau sem sorriso", bye[ProfileMascots.POSE_SMILE] == 0f);
        ok("tchau tem balãozinho", bye[ProfileMascots.POSE_BUBBLE] > 0.9f);
        ok("tchau olha pra baixo", bye[ProfileMascots.POSE_GAZE_Y] > 0.3f);
        float[] byeLoop = ProfileMascots.poseAt(2000 + 4800,
                ProfileMascots.MODE_GOODBYE);
        ok("tchau repete em loop",
                Math.abs(bye[ProfileMascots.POSE_TEARS]
                        - byeLoop[ProfileMascots.POSE_TEARS]) < 0.001f);
        // cenas inteiras dentro do teto
        for (long t = 0; t < 10000; t += 25) {
            ok("oi gentil em " + t, ProfileMascots.poseIsGentle(
                    ProfileMascots.poseAt(t,
                            ProfileMascots.MODE_GREET)));
            ok("tchau gentil em " + t, ProfileMascots.poseIsGentle(
                    ProfileMascots.poseAt(t,
                            ProfileMascots.MODE_GOODBYE)));
        }
        // parado por cena ainda conta a história
        float[] stillGreet = ProfileMascots.stillPose(
                ProfileMascots.MODE_GREET);
        ok("oi parado acena com balão",
                stillGreet[ProfileMascots.POSE_WAVE] == 1f
                        && stillGreet[ProfileMascots.POSE_BUBBLE] == 1f);
        float[] stillBye = ProfileMascots.stillPose(
                ProfileMascots.MODE_GOODBYE);
        ok("tchau parado chora acenando",
                stillBye[ProfileMascots.POSE_TEARS] > 0.5f
                        && stillBye[ProfileMascots.POSE_WAVE] == 1f
                        && stillBye[ProfileMascots.POSE_SAD] == 1f);

        System.out.println("ProfileMascotsTest OK (" + checks
                + " checagens)");
    }
}
