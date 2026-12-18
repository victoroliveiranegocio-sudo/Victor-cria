package com.victor.victorcria;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/* loaded from: classes.dex */
public final class StudyUtil {
    public static final int DEFAULT_INTERVAL_MINUTES = 25;
    public static final long MINUTE_MS = 60000;
    public static final int MOOD_ANGRY = 2;
    public static final int MOOD_ANNOYED = 1;
    public static final int MOOD_WORRIED = 0;
    public static final int PAUSE_MINUTES = 5;
    public static final int PERIOD_LAST_7_DAYS = 1;
    public static final int PERIOD_TODAY = 0;
    public static final int PERIOD_TOTAL = 2;
    public static final String[] SUGGESTIONS = {"Bebe um copo de água 💧 — hidratação também faz parte do estudo.", "Relaxa os olhos: olha para longe por uns 20 segundos 👀", "Levanta e anda um pouquinho pela casa 🚶", "Alonga o pescoço, os ombros e as mãos 🙆", "Respira fundo algumas vezes, sem pressa 🌬️", "Solta o lápis, sacode as mãos e relaxa os ombros ✋"};

    public static final class Entry {
        public String boardId;
        public String boardName;
        public String day;
        public long seconds;

        public Entry() {
            this.day = "";
            this.boardId = "";
            this.boardName = "";
            this.seconds = 0L;
        }

        public Entry(String str, String str2, String str3, long j) {
            this.day = str;
            this.boardId = str2;
            this.boardName = str3;
            this.seconds = j;
        }
    }

    public static final class Total {
        public final String boardId;
        public String boardName;
        String lastDay = "";
        public long seconds;

        Total(String str, String str2, long j) {
            this.boardId = str;
            this.boardName = str2;
            this.seconds = j;
        }
    }

    private StudyUtil() {
    }

    public static void addSeconds(List<Entry> list, String str, String str2, long j, long j2) {
        if (list == null || j <= 0) {
            return;
        }
        String dayKey = dayKey(j2);
        for (Entry entry : list) {
            if (dayKey.equals(entry.day) && str != null && str.equals(entry.boardId)) {
                entry.seconds += j;
                if (str2 == null || str2.isEmpty()) {
                    return;
                }
                entry.boardName = str2;
                return;
            }
        }
        list.add(new Entry(dayKey, str == null ? "" : str, str2 == null ? "" : str2, j));
    }

    public static List<Total> aggregate(List<Entry> list, int i, long j) {
        String dayKey = dayKey(j);
        String dayKeyDaysAgo = dayKeyDaysAgo(j, 6);
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (list != null) {
            for (Entry entry : list) {
                if (entry != null && entry.seconds > 0) {
                    String str = entry.day == null ? "" : entry.day;
                    if (i != 0 || dayKey.equals(str)) {
                        if (i != 1 || (str.compareTo(dayKeyDaysAgo) >= 0 && str.compareTo(dayKey) <= 0)) {
                            String str2 = (entry.boardId == null || entry.boardId.isEmpty()) ? "nome:" + entry.boardName : entry.boardId;
                            Total total = (Total) linkedHashMap.get(str2);
                            if (total == null) {
                                total = new Total(entry.boardId, entry.boardName != null ? entry.boardName : "", 0L);
                                linkedHashMap.put(str2, total);
                            }
                            total.seconds += entry.seconds;
                            if (entry.boardName != null && !entry.boardName.isEmpty() && str.compareTo(total.lastDay) >= 0) {
                                total.boardName = entry.boardName;
                                total.lastDay = str;
                            }
                        }
                    }
                }
            }
        }
        ArrayList arrayList = new ArrayList(linkedHashMap.values());
        Collections.sort(arrayList, new Comparator<Total>() { // from class: com.victor.victorcria.StudyUtil.1
            @Override // java.util.Comparator
            public int compare(Total total2, Total total3) {
                int compare = Long.compare(total3.seconds, total2.seconds);
                return compare != 0 ? compare : total2.boardName.compareToIgnoreCase(total3.boardName);
            }
        });
        return arrayList;
    }

    public static String dayKey(long j) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        return String.format(Locale.ROOT, "%04d-%02d-%02d", Integer.valueOf(calendar.get(1)), Integer.valueOf(calendar.get(2) + 1), Integer.valueOf(calendar.get(5)));
    }

    public static String dayKeyDaysAgo(long j, int i) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        calendar.add(6, -Math.max(0, i));
        return dayKey(calendar.getTimeInMillis());
    }

    public static String formatDuration(long j) {
        long max = Math.max(0L, j);
        if (max < 60) {
            return max + "s";
        }
        long j2 = max / 60;
        if (j2 < 60) {
            return j2 + "min";
        }
        long j3 = j2 / 60;
        long j4 = j2 % 60;
        if (j4 == 0) {
            return j3 + "h";
        }
        return j3 + "h " + j4 + "min";
    }

    public static boolean isDue(long j, long j2) {
        return j > 0 && j2 >= j;
    }

    public static long minutesUntil(long j, long j2) {
        long j3 = j - j2;
        if (j3 <= 0) {
            return 0L;
        }
        return ((j3 + MINUTE_MS) - 1) / MINUTE_MS;
    }

    public static int moodForSnoozes(int i) {
        if (i <= 0) {
            return 0;
        }
        return i == 1 ? 1 : 2;
    }

    public static long nextAfterPause(long j, int i) {
        return nextReminderAt(j, i);
    }

    public static long nextReminderAt(long j, int i) {
        return j + (Math.max(1, i) * MINUTE_MS);
    }

    public static long pauseEndsAt(long j) {
        return j + 300000;
    }

    public static String reminderOpening(int i) {
        int moodForSnoozes = moodForSnoozes(i);
        if (moodForSnoozes == 1) {
            return "Você adiou uma vez, safado… agora pausa de verdade, vai? ";
        }
        if (moodForSnoozes != 2) {
            return "Bebe uma água pra mim? ";
        }
        return "Já adiou " + i + " vezes, safado! Sem fugir de mim: ";
    }

    public static String reminderTitle(int i) {
        int moodForSnoozes = moodForSnoozes(i);
        return moodForSnoozes != 1 ? moodForSnoozes != 2 ? "Hora da pausa, safado 🕐" : "CHEGA. Pausa agora, safado! 😡" : "De novo adiando, safado? 😤";
    }

    public static boolean shouldPrompt(boolean z, String str, Set<String> set, long j, String str2, long j2) {
        if (!z || str == null || str.isEmpty()) {
            return false;
        }
        if (set == null || !set.contains(str)) {
            return j <= j2 || !str.equals(str2);
        }
        return false;
    }

    public static long snoozeAt(long j, int i) {
        return nextReminderAt(j, i);
    }

    public static String suggestion(int i) {
        String[] strArr = SUGGESTIONS;
        return strArr[((i % strArr.length) + strArr.length) % strArr.length];
    }

    public static long totalSeconds(List<Total> list) {
        long j = 0;
        if (list != null) {
            Iterator<Total> it = list.iterator();
            while (it.hasNext()) {
                j += it.next().seconds;
            }
        }
        return j;
    }
}
