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
            int i5 = ((red >> 5) << 6) | ((green >> 5) << 3) | (blue >> 5);
            long[] jArr = (long[]) hashMap.get(Integer.valueOf(i5));
            if (jArr == null) {
                jArr = new long[4];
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

    public static float[] rgbToHsl(int i) {

        float f;

        float f2 = 0.0f;

        float red = Color.red(i) / 255.0f;

        float green = Color.green(i) / 255.0f;

        float blue = Color.blue(i) / 255.0f;

        float max = Math.max(red, Math.max(green, blue));

        float min = Math.min(red, Math.min(green, blue));

        float f3 = max + min;

        float f4 = f3 / 2.0f;

        float r8 = 0.0f;

        if (max != min) {

            float f5 = max - min;

            if (f4 > 0.5f) {

                f3 = (2.0f - max) - min;

            }

            f = f5 / f3;

            if (max == red) {

                f2 = ((green - blue) / f5) + (green < blue ? 6.0f : 0.0f);

            } else if (max == green) {

                f2 = ((blue - red) / f5) + 2.0f;

            } else {

                f2 = ((red - green) / f5) + 4.0f;

            }

            r8 = f2 * 60.0f;

        } else {

            f = 0.0f;

        }

        return new float[]{r8, f, f4};

    }

    public static int hslColor(float hue, float sat, float lig) {

        float h = ((hue % 360.0f) + 360.0f) % 360.0f;

        float c = (1.0f - Math.abs(2.0f * lig - 1.0f)) * sat;

        float x = c * (1.0f - Math.abs((h / 60.0f) % 2.0f - 1.0f));

        float m = lig - c / 2.0f;

        float r, g, b;

        if (h < 60.0f)       { r = c; g = x; b = 0.0f; }

        else if (h < 120.0f) { r = x; g = c; b = 0.0f; }

        else if (h < 180.0f) { r = 0.0f; g = c; b = x; }

        else if (h < 240.0f) { r = 0.0f; g = x; b = c; }

        else if (h < 300.0f) { r = x; g = 0.0f; b = c; }

        else                 { r = c; g = 0.0f; b = x; }

        return android.graphics.Color.rgb(

                Math.round((r + m) * 255.0f),

                Math.round((g + m) * 255.0f),

                Math.round((b + m) * 255.0f));

    }

    public static int[] deriveThemeColors(android.graphics.Bitmap bmp) {

        int w = bmp.getWidth(), h = bmp.getHeight();

        int step = Math.max(1, Math.max(w, h) / 96);

        long sumR = 0, sumG = 0, sumB = 0, count = 0;

        double[] hueWeight = new double[12];

        double[] hueSat = new double[12];

        for (int y = 0; y < h; y += step) {

            for (int x = 0; x < w; x += step) {

                int c = bmp.getPixel(x, y);

                sumR += android.graphics.Color.red(c);

                sumG += android.graphics.Color.green(c);

                sumB += android.graphics.Color.blue(c);

                count++;

                float[] hsl = rgbToHsl(c);

                if (hsl[1] > 0.25f && hsl[2] > 0.15f && hsl[2] < 0.9f) {

                    int bucket = (int) (hsl[0] / 30.0f) % 12;

                    hueWeight[bucket] += hsl[1];

                    hueSat[bucket] += hsl[1] * hsl[1];

                }

            }

        }

        if (count == 0) return null;

        int avg = android.graphics.Color.rgb(

                (int) (sumR / count), (int) (sumG / count), (int) (sumB / count));

        float[] avgHsl = rgbToHsl(avg);

        boolean light = luminance(avg) > 0.55f;

        int best = -1;

        for (int i = 0; i < 12; i++) {

            if (hueWeight[i] > 0 && (best < 0 || hueWeight[i] > hueWeight[best])) best = i;

        }

        float accentHue = best >= 0 ? best * 30.0f + 15.0f : avgHsl[0];

        float accentSat = best >= 0

                ? (float) Math.max(0.45, Math.min(0.85, hueSat[best] / hueWeight[best]))

                : Math.min(0.35f, avgHsl[1]);

        float bgSat = Math.min(0.55f, avgHsl[1] * 0.8f);

        int bg = hslColor(avgHsl[0], bgSat, light ? 0.93f : 0.09f);

        int surface = hslColor(avgHsl[0], bgSat, light ? 0.98f : 0.17f);

        int accent = hslColor(accentHue, accentSat, light ? 0.42f : 0.62f);

        return new int[]{bg, surface, accent};

    }

    public static int blend(int a, int b, float t) {

        return android.graphics.Color.rgb(

            (int) (android.graphics.Color.red(a) * (1 - t) + android.graphics.Color.red(b) * t),

            (int) (android.graphics.Color.green(a) * (1 - t) + android.graphics.Color.green(b) * t),

            (int) (android.graphics.Color.blue(a) * (1 - t) + android.graphics.Color.blue(b) * t));

    }

    public static float luminance(int c) {

        return (0.299f * android.graphics.Color.red(c)

              + 0.587f * android.graphics.Color.green(c)

              + 0.114f * android.graphics.Color.blue(c)) / 255f;

    }

    /** Luminância relativa WCAG (não a média simples): é ela que
     *  decide se roxo sobre verde ou rosa sobre laranja se lê. */
    public static float relativeLuminance(int c) {
        float r = channel(Color.red(c) / 255f);
        float g = channel(Color.green(c) / 255f);
        float b = channel(Color.blue(c) / 255f);
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    private static float channel(float v) {
        return v <= 0.03928f ? v / 12.92f
                : (float) Math.pow((v + 0.055f) / 1.055f, 2.4);
    }

    public static float contrastRatio(int a, int b) {
        float la = relativeLuminance(a), lb = relativeLuminance(b);
        float hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05f) / (lo + 0.05f);
    }

    /** Ajusta a cor preferida até contraste legível com o fundo
     *  REAL atrás dela (desfoque colorido, item selecionado, barra
     *  colorida), clareando/escurecendo e mantendo o matiz o quanto
     *  der; se o matiz não alcança, cai para preto/branco. */
    public static int readableColor(int preferred, int bg, float minRatio) {
        if (contrastRatio(preferred, bg) >= minRatio) return preferred;
        int black = 0xFF14181D, white = 0xFFFFFFFF;
        int target = contrastRatio(black, bg) >= contrastRatio(white, bg)
                ? black : white;
        int out = preferred;
        for (int i = 0; i < 24 && contrastRatio(out, bg) < minRatio; i++) {
            out = blend(out, target, 0.14f);
        }
        return contrastRatio(out, bg) >= minRatio ? out : target;
    }

    /** Texto principal legível sobre qualquer fundo (preto ou branco,
     *  o que der maior razão de contraste com esse fundo). */
    public static int contrastText(int bg) {
        return contrastRatio(0xFF14181D, bg) >= contrastRatio(0xFFFFFFFF, bg)
                ? 0xFF14181D : 0xFFFFFFFF;
    }

    /** Texto secundário adaptativo: mistura o texto principal com o
     *  fundo só até onde continua legível (nunca some no fundo, como
     *  acontecia com o cinza fixo sobre estampa azul clara). */
    public static int dimText(int bg) {
        int ink = contrastText(bg);
        return readableColor(blend(bg, ink, 0.62f), bg, 4.5f);
    }

    public static String hexOf(int i) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", Integer.valueOf(Color.red(i)), Integer.valueOf(Color.green(i)), Integer.valueOf(Color.blue(i)));
    }

    public static int toneOf(int base, float lightnessDelta) {
        float[] hsl = ColorUtil.rgbToHsl(base);
        float h = ((hsl[0] % 360.0f) + 360.0f) % 360.0f;
        float sat = hsl[1];
        float lig = Math.max(0.0f, Math.min(1.0f, hsl[2] + lightnessDelta));
        float c = (1.0f - Math.abs(2.0f * lig - 1.0f)) * sat;
        float x = c * (1.0f - Math.abs((h / 60.0f) % 2.0f - 1.0f));
        float m = lig - c / 2.0f;
        float r, g, b;
        if (h < 60.0f)       { r = c; g = x; b = 0.0f; }
        else if (h < 120.0f) { r = x; g = c; b = 0.0f; }
        else if (h < 180.0f) { r = 0.0f; g = c; b = x; }
        else if (h < 240.0f) { r = 0.0f; g = x; b = c; }
        else if (h < 300.0f) { r = x; g = 0.0f; b = c; }
        else                 { r = c; g = 0.0f; b = x; }
        return Color.argb(Color.alpha(base),
                Math.round((r + m) * 255.0f),
                Math.round((g + m) * 255.0f),
                Math.round((b + m) * 255.0f));
    }

    /** Vivacidade da INTERFACE: delega ao VividColor puro.
     *  NUNCA aplicar em conteudo de midia (imagem/PDF). */
    public static int vivid(int color, float factor, float floor) {
        return VividColor.vivid(color, factor, floor);
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }
}
