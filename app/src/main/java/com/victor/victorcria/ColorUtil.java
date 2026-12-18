package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Color;
import java.util.*;

/** Extração de cores dominantes de imagens (paletas e tema).
 *  Extraído da MainActivity na refatoração de arquitetura. */
public final class ColorUtil {
    private ColorUtil() { }

public static List<Integer> dominantColorsFine(Bitmap bitmap, int maxColors) {
    java.util.HashMap<Integer, long[]> buckets = new java.util.HashMap<>();
    int grid = maxColors > 400 ? 650 : 400;
    int stepX = Math.max(1, bitmap.getWidth() / grid);
    int stepY = Math.max(1, bitmap.getHeight() / grid);
    for (int y = 0; y < bitmap.getHeight(); y += stepY) {
        for (int x = 0; x < bitmap.getWidth(); x += stepX) {
            int pixel = bitmap.getPixel(x, y);
            int r = Color.red(pixel), g = Color.green(pixel), b = Color.blue(pixel);
            int key = ((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3);
            long[] arr = buckets.get(key);
            if (arr == null) { arr = new long[4]; buckets.put(key, arr); }
            arr[0]++; arr[1] += r; arr[2] += g; arr[3] += b;
        }
    }
    java.util.List<long[]> list = new java.util.ArrayList<>(buckets.values());
    list.sort((a, b) -> Long.compare(b[0], a[0]));
    java.util.List<Integer> out = new java.util.ArrayList<>();
    for (long[] arr : list) {
        int r = (int) (arr[1] / arr[0]), g = (int) (arr[2] / arr[0]), b = (int) (arr[3] / arr[0]);
        boolean tooClose = false;
        for (int c : out) {
            int dr = r - Color.red(c), dg = g - Color.green(c), db = b - Color.blue(c);
            if (dr * dr + dg * dg + db * db < (maxColors > 400 ? 36 : 64)) { tooClose = true; break; }
        }
        if (!tooClose) {
            out.add(Color.rgb(r, g, b));
            if (out.size() >= maxColors) break;
        }
    }
    return out;
}

public static List<Integer> dominantColors(Bitmap bitmap, int i) {
    boolean z;
    HashMap hashMap = new HashMap();
    int max = Math.max(1, bitmap.getWidth() / 160);
    int max2 = Math.max(1, bitmap.getHeight() / 160);
    int i2 = 0;
    int i3 = 0;
    while (i3 < bitmap.getHeight()) {
        int i4 = i2;
        while (i4 < bitmap.getWidth()) {
            int pixel = bitmap.getPixel(i4, i3);
            int red = Color.red(pixel);
            int green = Color.green(pixel);
            int blue = Color.blue(pixel);
            int i5 = ((red >> 5) << TAB_PROFILE) | ((green >> 5) << 3) | (blue >> 5);
            long[] jArr = (long[]) hashMap.get(Integer.valueOf(i5));
            if (jArr == null) {
                jArr = new long[TAB_LESSONS];
                hashMap.put(Integer.valueOf(i5), jArr);
            }
            jArr[i2] = jArr[i2] + 1;
            jArr[1] = jArr[1] + red;
            jArr[2] = jArr[2] + green;
            jArr[3] = jArr[3] + blue;
            i4 += max;
            i3 = i3;
            i2 = 0;
        }
        i3 += max2;
        i2 = 0;
    }
    ArrayList<long[]> arrayList = new ArrayList(hashMap.values());
    Collections.sort(arrayList, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda274
        @Override // java.util.Comparator
        public final int compare(Object obj, Object obj2) {
            int compare;
            compare = Long.compare(((long[]) obj2)[0], ((long[]) obj)[0]);
            return compare;
        }
    });
    ArrayList arrayList2 = new ArrayList();
    for (long[] jArr2 : arrayList) {
        long j = jArr2[1];
        long j2 = jArr2[0];
        int i6 = (int) (j / j2);
        int i7 = (int) (jArr2[2] / j2);
        int i8 = (int) (jArr2[3] / j2);
        Iterator it = arrayList2.iterator();
        while (true) {
            if (!it.hasNext()) {
                z = false;
                break;
            }
            int intValue = ((Integer) it.next()).intValue();
            int red2 = i6 - Color.red(intValue);
            int green2 = i7 - Color.green(intValue);
            int blue2 = i8 - Color.blue(intValue);
            if ((red2 * red2) + (green2 * green2) + (blue2 * blue2) < 3600) {
                z = true;
                break;
            }
        }
        if (!z) {
            arrayList2.add(Integer.valueOf(Color.rgb(i6, i7, i8)));
            if (arrayList2.size() >= i) {
                break;
            }
        }
    }
    return arrayList2;
}
}
