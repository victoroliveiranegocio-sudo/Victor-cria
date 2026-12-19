package com.victor.victorcria;

/**
 * Catálogo de emoções do mascote de pausas e a escalada de
 * paciência: cada lembrete ignorado/adiado sobe um estágio com
 * animação diferente (nunca a mesma sempre), e o tempo de pausa
 * interrompida também conta. Lógica pura e testável.
 */
final class MascotEmotions {
    private MascotEmotions() { }

    static final String FELIZ = "feliz";
    static final String CANSADO = "cansado";
    static final String CHAMANDO = "chamando-atencao";
    static final String COMEMORANDO = "comemorando";
    static final String DORMINDO = "dormindo";
    static final String PAUSA_INTERROMPIDA = "pausa-interrompida";
    static final String IMPACIENTE = "impaciente";
    static final String BRAVO = "bravo";

    static final String[] KEYS = {
            FELIZ, CANSADO, CHAMANDO, COMEMORANDO,
            DORMINDO, PAUSA_INTERROMPIDA, IMPACIENTE, BRAVO
    };

    static final String[] LABELS = {
            "Feliz", "Cansado", "Chamando atenção", "Comemorando",
            "Dormindo", "Pausa interrompida", "Impaciente", "Bravo"
    };

    static boolean isEmotion(String key) {
        if (key == null) return false;
        for (String k : KEYS) if (k.equals(key)) return true;
        return false;
    }

    static String label(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) return LABELS[i];
        }
        return key == null ? "" : key;
    }

    /**
     * Estágio de perda de paciência: adiamentos + tempo com a pausa
     * interrompida (lembrete vencido sem pausar). 0 = primeiro aviso.
     */
    static int patienceStage(int snoozes, long overdueMinutes) {
        int stage = Math.max(0, snoozes);
        if (overdueMinutes >= 10) stage += 1;
        if (overdueMinutes >= 30) stage += 1;
        if (overdueMinutes >= 60) stage += 1;
        return stage;
    }

    /** Emoção do lembrete conforme o estágio: cada ignorado muda. */
    static String reminderEmotion(int snoozes, long overdueMinutes) {
        int stage = patienceStage(snoozes, overdueMinutes);
        switch (stage) {
            case 0: return CHAMANDO;
            case 1: return PAUSA_INTERROMPIDA;
            case 2: return IMPACIENTE;
            default: return BRAVO;
        }
    }

    /** Velocidade da animação sobe com o estágio (tremida mais
     *  rápida a cada ignorado, mesmo já no bravo). */
    static float speedForStage(int stage) {
        return 1.0f + Math.min(6, Math.max(0, stage)) * 0.18f;
    }

    /** Emoção de contexto fora do cartão de lembrete. */
    static String contextEmotion(boolean onBreak, long sessionMinutes,
                                 boolean remindersOn) {
        if (onBreak) return DORMINDO;
        if (remindersOn && sessionMinutes >= 90) return CANSADO;
        return FELIZ;
    }
}
