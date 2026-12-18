package com.victor.victorcria;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatação de tamanhos e tempos exibidos no app.
 *  Extraído da MainActivity na refatoração de arquitetura. */
public final class FormatUtil {
    private FormatUtil() { }

public static String formatMb(long bytes) {
    return String.format(java.util.Locale.forLanguageTag("pt-BR"),
            "%.1f MB", bytes / (1024.0 * 1024.0));
}

public static String formatSize(long j) {
    if (j <= 0) {
        return "";
    }
    if (j < 1024) {
        return j + " B";
    }
    double d = j / 1024.0d;
    if (d < 1024.0d) {
        return String.format(Locale.ROOT, "%.0f KB", Double.valueOf(d));
    }
    double d2 = d / 1024.0d;
    return d2 < 1024.0d ? String.format(Locale.ROOT, "%.1f MB", Double.valueOf(d2)) : String.format(Locale.ROOT, "%.2f GB", Double.valueOf(d2 / 1024.0d));
}

public static String formatTrackTime(long j) {
    long max = Math.max(0L, j / 1000);
    return String.format(Locale.ROOT, "%d:%02d", Long.valueOf(max / 60), Long.valueOf(max % 60));
}

    public static String clockTime(long j) {
        return new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(j));
    }

    public static String relativeTime(long j) {
        long currentTimeMillis = System.currentTimeMillis() - j;
        if (currentTimeMillis < StudyUtil.MINUTE_MS) {
            return "agora";
        }
        long j2 = currentTimeMillis / StudyUtil.MINUTE_MS;
        if (j2 < 60) {
            return j2 + "min";
        }
        long j3 = j2 / 60;
        if (j3 < 24) {
            return j3 + "h";
        }
        long j4 = j3 / 24;
        if (j4 < 7) {
            return j4 + "d";
        }
        long j5 = j4 / 7;
        if (j5 < 5) {
            return j5 + "sem";
        }
        long j6 = j4 / 30;
        if (j6 < 12) {
            StringBuilder sb = new StringBuilder();
            sb.append(j6);
            sb.append("mês");
            sb.append(j6 > 1 ? "es" : "");
            return sb.toString();
        }
        StringBuilder sb2 = new StringBuilder();
        long j7 = j4 / 365;
        sb2.append(j7);
        sb2.append("ano");
        sb2.append(j7 > 1 ? "s" : "");
        return sb2.toString();
    }
}
