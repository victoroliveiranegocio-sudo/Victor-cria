package com.victor.victorcria;

/* loaded from: classes.dex */
public final class TrashUtil {
    public static final long DAY_MS = 86400000;
    public static final long RETENTION_MS = 2592000000L;

    private TrashUtil() {
    }

    public static long daysRemaining(long j, long j2) {
        long j3 = (j + RETENTION_MS) - j2;
        if (j3 <= 0) {
            return 0L;
        }
        return ((j3 + DAY_MS) - 1) / DAY_MS;
    }

    public static boolean isExpired(long j, long j2) {
        return j > 0 && j2 - j >= RETENTION_MS;
    }
}
