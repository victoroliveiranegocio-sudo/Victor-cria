package com.victor.victorcria;

import java.util.List;

/* loaded from: classes.dex */
public final class OrderUtil {
    public static final int SORT_AZ = 1;
    public static final int SORT_MANUAL = 3;
    public static final int SORT_MOST_IMAGES = 2;
    public static final int SORT_RECENT = 0;

    private OrderUtil() {
    }

    public static <T> int move(List<T> list, int i, int i2) {
        int max;
        if (list == null || list.isEmpty() || i < 0 || i >= list.size() || (max = Math.max(0, Math.min(list.size() - 1, i2))) == i) {
            return -1;
        }
        list.add(max, list.remove(i));
        return max;
    }

    public static int normalizeFolderSortMode(int i) {
        if (i < 0 || i > 3) {
            return 0;
        }
        return i;
    }
}
