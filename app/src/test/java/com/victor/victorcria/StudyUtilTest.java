package com.victor.victorcria;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public final class StudyUtilTest {
    public static void main(String[] args) {
        long now = 1766000000000L;
        check(StudyUtil.pauseEndsAt(now) == now + 5 * 60000L, "pausa de 5 min");
        check(StudyUtil.nextReminderAt(now, 25) == now + 25 * 60000L, "lembrete em 25 min");
        check(StudyUtil.nextReminderAt(now, 0) == now + 60000L, "intervalo mínimo 1 min");
        check(StudyUtil.isDue(now, now) && !StudyUtil.isDue(now + 1, now)
                && !StudyUtil.isDue(0, now), "vencimento do lembrete");
        check(StudyUtil.minutesUntil(now + 90000L, now) == 2, "minutos restantes arredonda");
        check(StudyUtil.moodForSnoozes(0) == 0 && StudyUtil.moodForSnoozes(1) == 1
                && StudyUtil.moodForSnoozes(5) == 2, "humor por adiamentos");
        check(StudyUtil.formatDuration(45).equals("45s")
                && StudyUtil.formatDuration(600).equals("10min")
                && StudyUtil.formatDuration(3600).equals("1h")
                && StudyUtil.formatDuration(3900).equals("1h 5min"), "duração formatada");
        check(StudyUtil.suggestion(-1).equals(
                StudyUtil.SUGGESTIONS[StudyUtil.SUGGESTIONS.length - 1]), "sugestão circular");
        List<StudyUtil.Entry> entries = new ArrayList<>();
        StudyUtil.addSeconds(entries, "b1", "Anatomia", 600, now);
        StudyUtil.addSeconds(entries, "b1", "Anatomia", 300, now);
        StudyUtil.addSeconds(entries, "b2", "Gestual", 120, now - 86400000L);
        check(entries.size() == 2 && entries.get(0).seconds == 900, "soma no mesmo dia/prancheta");
        List<StudyUtil.Total> today = StudyUtil.aggregate(entries, StudyUtil.PERIOD_TODAY, now);
        check(today.size() == 1 && StudyUtil.totalSeconds(today) == 900, "total de hoje");
        List<StudyUtil.Total> week = StudyUtil.aggregate(entries, StudyUtil.PERIOD_LAST_7_DAYS, now);
        check(week.size() == 2 && week.get(0).seconds == 900, "total 7 dias ordenado");
        check(!StudyUtil.shouldPrompt(false, "b1", null, 0, null, now), "sem prompt desligado");
        check(!StudyUtil.shouldPrompt(true, "b1", new HashSet<>(Arrays.asList("b1")), 0, null, now),
                "sem prompt já perguntado");
        check(StudyUtil.shouldPrompt(true, "b1", null, 0, null, now), "prompt quando devido");
        System.out.println("StudyUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
