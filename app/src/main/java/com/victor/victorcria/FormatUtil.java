package com.victor.victorcria;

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
}
