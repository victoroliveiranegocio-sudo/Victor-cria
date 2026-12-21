package com.victor.victorcria;

import android.graphics.Bitmap;

/** Motor de ajustes do editor: aplica um PhotoAdjust num Bitmap
 *  e devolve um novo (o original nunca é tocado). Pipeline por
 *  pixel com LUTs de 256 entradas para curva/contraste/tons —
 *  prévia de ~1080px roda em dezenas de ms; a exportação em
 *  resolução cheia roda na ioPool.
 *
 *  Aproximações honestas vs Lightroom: temperatura é ganho
 *  R/B a partir do Kelvin alvo assumindo foto ~6500K; textura/
 *  clareza são contraste local (unsharp sobre luminância, raios
 *  diferentes); névoa é contraste+saturação ponderados nas
 *  sombras/meios-tons. O resultado fica próximo, não idêntico
 *  pixel a pixel (motor de cor da Adobe é proprietário). */
final class EditEngine {
    private EditEngine() { }

    // Pool fixo compartilhado: criar 4 threads por quadro da prévia
    // (e mais 4 por etapa do contraste local) custava alocação e
    // escalonamento a cada movimento do slider.
    private static final java.util.concurrent.ExecutorService POOL =
            java.util.concurrent.Executors.newFixedThreadPool(4, r -> {
                Thread t = new Thread(r, "edit-engine");
                t.setDaemon(true);
                return t;
            });

    private interface BandTask { void run(int from, int to); }

    /** Roda task em bandas paralelas sobre [0, items) e espera. */
    private static void parallelFor(int items, BandTask task) {
        int bands = Math.min(4, Math.max(1, items / 64));
        if (bands == 1) { task.run(0, items); return; }
        java.util.concurrent.CountDownLatch latch =
                new java.util.concurrent.CountDownLatch(bands);
        for (int band = 0; band < bands; band++) {
            final int from = items * band / bands;
            final int to = items * (band + 1) / bands;
            POOL.execute(() -> {
                try { task.run(from, to); }
                finally { latch.countDown(); }
            });
        }
        try { latch.await(); } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static Bitmap apply(Bitmap src, PhotoAdjust a) {
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);

        // ganhos de balanço de branco
        float gainR = 1f, gainG = 1f, gainB = 1f;
        if (a.temperature > 0) {
            // alvo menor que 6500 = foto mais quente (sobe R, desce B)
            float t = (6500f - a.temperature) / 6500f; // -1..1 aprox
            gainR = 1f + t * 0.55f;
            gainB = 1f - t * 0.55f;
        }
        gainG = 1f - a.tint / 100f * 0.18f; // matiz + = magenta
        gainR *= 1f + a.tint / 100f * 0.06f;
        gainB *= 1f + a.tint / 100f * 0.06f;

        float expGain = (float) Math.pow(2.0, a.exposure);

        // LUT de tons: contraste + realces/sombras/brancos/pretos
        // como deslocamento dependente da luminância (0..1)
        float[] toneDelta = new float[256];
        for (int i = 0; i < 256; i++) {
            float l = i / 255f;
            float d = 0f;
            d += a.highlights / 100f * 0.28f * smooth(l, 0.45f, 1f);
            d += a.shadows / 100f * 0.28f * smooth(1f - l, 0.45f, 1f);
            d += a.whites / 100f * 0.22f * smooth(l, 0.75f, 1f);
            d += a.blacks / 100f * 0.22f * smooth(1f - l, 0.75f, 1f);
            d += a.dehaze / 100f * 0.16f * (l - 0.45f);
            toneDelta[i] = d;
        }
        float contrastK = a.contrast / 100f;
        // LUT do contraste: antes eram 3 Math.sin por pixel por
        // quadro. Faixa cobre valores pós-exposição/ganhos fora
        // de 0..255; índice = v + 512, com interpolação.
        final float[] contrastLut;
        if (contrastK != 0f) {
            contrastLut = new float[2048];
            for (int i = 0; i < contrastLut.length; i++) {
                contrastLut[i] = contrast(i - 512f, contrastK);
            }
        } else {
            contrastLut = null;
        }
        int[] lutRgb = curveLut(a.curveRgb);
        int[] lutR = curveLut(a.curveRed);
        int[] lutG = curveLut(a.curveGreen);
        int[] lutB = curveLut(a.curveBlue);

        boolean hasHsl = false;
        for (int i = 0; i < 8 && !hasHsl; i++) {
            hasHsl = a.hsl[i][0] != 0 || a.hsl[i][1] != 0
                    || a.hsl[i][2] != 0;
        }
        boolean hasSplit = a.splitShadowSat > 0
                || a.splitHighlightSat > 0;
        float[] splitShadow = hueRgb(a.splitShadowHue);
        float[] splitHigh = hueRgb(a.splitHighlightHue);
        float satK = a.saturation / 100f;
        float vibK = a.vibrance / 100f;
        float dehazeSat = a.dehaze / 100f * 0.25f;

        float cx = w / 2f, cy = h / 2f;
        float maxDist = (float) Math.hypot(cx, cy);
        float vigK = a.vignette / 100f;
        float grainK = a.grain / 100f * 28f;

        final float fGainR = gainR, fGainG = gainG, fGainB = gainB;
        final float fExpGain = expGain;
        final float fSatK = satK, fVibK = vibK, fDehazeSat = dehazeSat;
        final float fCx = cx, fCy = cy, fMaxDist = maxDist;
        final float fVigK = vigK, fGrainK = grainK;
        final boolean fHasHsl = hasHsl, fHasSplit = hasSplit;
        // Etapas zeradas não custam por pixel: arrastar um slider
        // só (ex.: exposição) não deve pagar luminância, tons e
        // saturação que resultam em zero. Mesma matemática.
        final boolean fHasTone = a.highlights != 0f || a.shadows != 0f
                || a.whites != 0f || a.blacks != 0f || a.dehaze != 0f;
        final boolean fHasSat = satK != 0f || vibK != 0f
                || dehazeSat != 0f;
        // Caminho rápido exato: sem tons/saturação/HSL/split/
        // vinheta/grão/contraste local, cada canal depende só do
        // próprio valor (0..255) — vira 3 LUTs de 256 entradas,
        // com a mesma ordem de operações do caminho geral.
        if (!fHasTone && !fHasSat && !hasHsl && !hasSplit
                && vigK == 0f && grainK == 0f
                && a.clarity == 0f && a.texture == 0f) {
            int[][] chLut = new int[3][256];
            float[] gains = {gainR, gainG, gainB};
            int[][] chCurve = {lutR, lutG, lutB};
            for (int ch = 0; ch < 3; ch++) {
                for (int v = 0; v < 256; v++) {
                    float f = v * gains[ch] * expGain;
                    if (contrastLut != null) f = lutInterp(contrastLut, f);
                    int iv = clamp255(Math.round(f));
                    if (lutRgb != null) iv = lutRgb[iv];
                    if (chCurve[ch] != null) iv = chCurve[ch][iv];
                    chLut[ch][v] = iv;
                }
            }
            final int[] lutChR = chLut[0], lutChG = chLut[1],
                    lutChB = chLut[2];
            parallelFor(h, (y0, y1) -> {
                for (int y = y0; y < y1; y++) {
                    int row = y * w;
                    for (int x = 0; x < w; x++) {
                        int c = px[row + x];
                        px[row + x] = (c & 0xFF000000)
                                | (lutChR[(c >> 16) & 0xFF] << 16)
                                | (lutChG[(c >> 8) & 0xFF] << 8)
                                | lutChB[c & 0xFF];
                    }
                }
            });
            Bitmap fastOut = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            fastOut.setPixels(px, 0, w, 0, 0, w, h);
            return fastOut;
        }
        // bandas de linhas em paralelo: prévia acompanha o dedo
        parallelFor(h, (y0, y1) -> {
        for (int y = y0; y < y1; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int c = px[row + x];
                int alpha = c & 0xFF000000;
                float r = ((c >> 16) & 0xFF) * fGainR * fExpGain;
                float g = ((c >> 8) & 0xFF) * fGainG * fExpGain;
                float b = (c & 0xFF) * fGainB * fExpGain;
                if (fHasTone) {
                    float lum = 0.2126f * r + 0.7152f * g + 0.0722f * b;
                    int li = clamp255(Math.round(lum));
                    float d = toneDelta[li] * 255f;
                    r += d; g += d; b += d;
                }
                if (contrastLut != null) {
                    r = lutInterp(contrastLut, r);
                    g = lutInterp(contrastLut, g);
                    b = lutInterp(contrastLut, b);
                }
                // saturação + vibração (vibração protege já saturados)
                if (fHasSat) {
                float mx = Math.max(r, Math.max(g, b));
                float mn = Math.min(r, Math.min(g, b));
                float curSat = mx <= 0 ? 0f : (mx - mn) / mx;
                float s = 1f + fSatK + fVibK * (1f - curSat) + fDehazeSat;
                if (s != 1f) {
                    float l2 = 0.2126f * r + 0.7152f * g + 0.0722f * b;
                    r = l2 + (r - l2) * s;
                    g = l2 + (g - l2) * s;
                    b = l2 + (b - l2) * s;
                }
                }
                int ri = clamp255(Math.round(r));
                int gi = clamp255(Math.round(g));
                int bi = clamp255(Math.round(b));
                if (fHasHsl) {
                    int packed = applyHslPacked(ri, gi, bi, a.hsl);
                    ri = (packed >> 16) & 0xFF;
                    gi = (packed >> 8) & 0xFF;
                    bi = packed & 0xFF;
                }
                if (fHasSplit) {
                    float l3 = (0.2126f * ri + 0.7152f * gi
                            + 0.0722f * bi) / 255f;
                    float bal = a.splitBalance / 100f * 0.25f;
                    float wShadow = clamp01(1f - l3 * 2f + bal)
                            * a.splitShadowSat / 100f * 0.55f;
                    float wHigh = clamp01(l3 * 2f - 1f + bal)
                            * a.splitHighlightSat / 100f * 0.55f;
                    ri = clamp255(Math.round(ri
                            + (splitShadow[0] * 255f - ri) * wShadow
                            + (splitHigh[0] * 255f - ri) * wHigh));
                    gi = clamp255(Math.round(gi
                            + (splitShadow[1] * 255f - gi) * wShadow
                            + (splitHigh[1] * 255f - gi) * wHigh));
                    bi = clamp255(Math.round(bi
                            + (splitShadow[2] * 255f - bi) * wShadow
                            + (splitHigh[2] * 255f - bi) * wHigh));
                }
                if (lutRgb != null) {
                    ri = lutRgb[ri]; gi = lutRgb[gi]; bi = lutRgb[bi];
                }
                if (lutR != null) ri = lutR[ri];
                if (lutG != null) gi = lutG[gi];
                if (lutB != null) bi = lutB[bi];
                if (fVigK != 0f) {
                    float dxn = (x - fCx) / fMaxDist;
                    float dyn = (y - fCy) / fMaxDist;
                    float dist = (float) Math.sqrt(dxn * dxn + dyn * dyn);
                    float f = 1f + fVigK * smooth(dist, 0.45f, 1f) * 0.85f;
                    ri = clamp255(Math.round(ri * f));
                    gi = clamp255(Math.round(gi * f));
                    bi = clamp255(Math.round(bi * f));
                }
                if (fGrainK > 0f) {
                    int seed = (row + x) * 1103515245 + 12345;
                    int n = Math.round((((seed >> 16) & 0x7FFF)
                            / 32767f - 0.5f) * 2f * fGrainK);
                    ri = clamp255(ri + n);
                    gi = clamp255(gi + n);
                    bi = clamp255(bi + n);
                }
                px[row + x] = alpha | (ri << 16) | (gi << 8) | bi;
            }
        }
        });

        if (a.clarity != 0f || a.texture != 0f) {
            localContrast(px, w, h,
                    a.texture / 100f * 0.55f, 1,
                    a.clarity / 100f * 0.75f, 4);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    /** Contraste local: soma (original - borrado) * força, em dois
     *  raios (textura = fino, clareza = largo), só na luminância
     *  para não criar franja de cor. */
    private static void localContrast(int[] px, int w, int h,
            float texK, int texR, float claK, int claR) {
        float[] lum = new float[w * h];
        // antes: tudo numa thread só, depois do loop principal já
        // paralelo — com clareza/textura do preset, esta etapa
        // dominava o tempo do quadro da prévia
        parallelFor(h, (y0, y1) -> {
            for (int y = y0; y < y1; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int c = px[row + x];
                    lum[row + x] = 0.2126f * ((c >> 16) & 0xFF)
                            + 0.7152f * ((c >> 8) & 0xFF)
                            + 0.0722f * (c & 0xFF);
                }
            }
        });
        float[] blurTex = texK != 0f ? boxBlur(lum, w, h, texR) : null;
        float[] blurCla = claK != 0f ? boxBlur(lum, w, h, claR) : null;
        parallelFor(h, (y0, y1) -> {
        for (int y = y0; y < y1; y++) {
        for (int x = 0; x < w; x++) {
            int i = y * w + x;
            float d = 0f;
            if (blurTex != null) d += (lum[i] - blurTex[i]) * texK;
            if (blurCla != null) d += (lum[i] - blurCla[i]) * claK;
            if (d == 0f) continue;
            int c = px[i];
            int r = clamp255(Math.round(((c >> 16) & 0xFF) + d));
            int g = clamp255(Math.round(((c >> 8) & 0xFF) + d));
            int b = clamp255(Math.round((c & 0xFF) + d));
            px[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
        }
        });
    }

    private static float[] boxBlur(float[] in, int w, int h, int radius) {
        float[] tmp = new float[in.length];
        float[] out = new float[in.length];
        int win = radius * 2 + 1;
        parallelFor(h, (y0, y1) -> {
        for (int y = y0; y < y1; y++) {
            float acc = 0f;
            for (int x = -radius; x <= radius; x++) {
                acc += in[y * w + clampInt(x, 0, w - 1)];
            }
            for (int x = 0; x < w; x++) {
                tmp[y * w + x] = acc / win;
                acc -= in[y * w + clampInt(x - radius, 0, w - 1)];
                acc += in[y * w + clampInt(x + radius + 1, 0, w - 1)];
            }
        }
        });
        parallelFor(w, (x0, x1) -> {
        for (int x = x0; x < x1; x++) {
            float acc = 0f;
            for (int y = -radius; y <= radius; y++) {
                acc += tmp[clampInt(y, 0, h - 1) * w + x];
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = acc / win;
                acc -= tmp[clampInt(y - radius, 0, h - 1) * w + x];
                acc += tmp[clampInt(y + radius + 1, 0, h - 1) * w + x];
            }
        }
        });
        return out;
    }

    // Centros de matiz dos 8 canais do Lightroom (graus)
    private static final float[] HSL_CENTERS =
            {0f, 30f, 60f, 120f, 180f, 240f, 270f, 320f};

    /** HSL dos 8 canais sem alocar arrays por pixel (antes:
     *  float[3] + int[3] + int[3] a cada pixel com HSL ativo).
     *  Devolve RGB empacotado. Mesma matemática de antes. */
    private static int applyHslPacked(int r, int g, int b,
            float[][] hsl) {
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float mx = Math.max(rf, Math.max(gf, bf));
        float mn = Math.min(rf, Math.min(gf, bf));
        float d = mx - mn;
        float hue = 0f;
        if (d > 0f) {
            if (mx == rf) hue = 60f * (((gf - bf) / d) % 6f);
            else if (mx == gf) hue = 60f * ((bf - rf) / d + 2f);
            else hue = 60f * ((rf - gf) / d + 4f);
        }
        if (hue < 0f) hue += 360f;
        float sat = mx <= 0f ? 0f : d / mx;
        float val = mx;
        if (sat < 0.02f) return (r << 16) | (g << 8) | b;
        float dHue = 0f, dSat = 0f, dLum = 0f, wSum = 0f;
        for (int i = 0; i < 8; i++) {
            float dist = hueDist(hue, HSL_CENTERS[i]);
            float weight = Math.max(0f, 1f - dist / 45f);
            if (weight <= 0f) continue;
            dHue += hsl[i][0] * weight;
            dSat += hsl[i][1] * weight;
            dLum += hsl[i][2] * weight;
            wSum += weight;
        }
        if (wSum <= 0f) return (r << 16) | (g << 8) | b;
        hue = (hue + dHue / wSum * 0.35f + 360f) % 360f;
        sat = clamp01(sat * (1f + dSat / wSum / 100f));
        val = clamp01(val * (1f + dLum / wSum / 100f * 0.6f));
        float c = val * sat;
        float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
        float m = val - c;
        float rr, gg, bb;
        if (hue < 60f) { rr = c; gg = x; bb = 0f; }
        else if (hue < 120f) { rr = x; gg = c; bb = 0f; }
        else if (hue < 180f) { rr = 0f; gg = c; bb = x; }
        else if (hue < 240f) { rr = 0f; gg = x; bb = c; }
        else if (hue < 300f) { rr = x; gg = 0f; bb = c; }
        else { rr = c; gg = 0f; bb = x; }
        return (clamp255(Math.round((rr + m) * 255f)) << 16)
                | (clamp255(Math.round((gg + m) * 255f)) << 8)
                | clamp255(Math.round((bb + m) * 255f));
    }

    static float[] rgbToHsv(int r, int g, int b) {
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float mx = Math.max(rf, Math.max(gf, bf));
        float mn = Math.min(rf, Math.min(gf, bf));
        float d = mx - mn;
        float hue = 0f;
        if (d > 0f) {
            if (mx == rf) hue = 60f * (((gf - bf) / d) % 6f);
            else if (mx == gf) hue = 60f * ((bf - rf) / d + 2f);
            else hue = 60f * ((rf - gf) / d + 4f);
        }
        if (hue < 0f) hue += 360f;
        float sat = mx <= 0f ? 0f : d / mx;
        return new float[]{hue, sat, mx};
    }

    static int[] hsvToRgb(float hue, float sat, float val) {
        float c = val * sat;
        float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
        float m = val - c;
        float r, g, b;
        if (hue < 60f) { r = c; g = x; b = 0f; }
        else if (hue < 120f) { r = x; g = c; b = 0f; }
        else if (hue < 180f) { r = 0f; g = c; b = x; }
        else if (hue < 240f) { r = 0f; g = x; b = c; }
        else if (hue < 300f) { r = x; g = 0f; b = c; }
        else { r = c; g = 0f; b = x; }
        return new int[]{
                clamp255(Math.round((r + m) * 255f)),
                clamp255(Math.round((g + m) * 255f)),
                clamp255(Math.round((b + m) * 255f))};
    }

    private static float[] hueRgb(float hue) {
        int[] rgb = hsvToRgb(hue % 360f, 1f, 1f);
        return new float[]{rgb[0] / 255f, rgb[1] / 255f, rgb[2] / 255f};
    }

    private static float hueDist(float a, float b) {
        // a e b estão em 0..360: módulo é desnecessário (e caro
        // quando chamado 8x por pixel no HSL)
        float d = Math.abs(a - b);
        return d > 180f ? 360f - d : d;
    }

    /** LUT 256 da curva por pontos (interpolação linear entre
     *  pontos, extremos estendidos). null se curva é a reta. */
    static int[] curveLut(float[][] points) {
        if (points == null || points.length < 2) return null;
        boolean identity = true;
        for (float[] p : points) {
            if (Math.abs(p[0] - p[1]) > 0.5f) { identity = false; break; }
        }
        if (identity) return null;
        java.util.Arrays.sort(points,
                (p1, p2) -> Float.compare(p1[0], p2[0]));
        // monotone cubic (Fritsch-Carlson): curva suave estilo
        // Lightroom passando pelos pontos, sem overshoot/anel
        int n = points.length;
        float[] dx = new float[n - 1];
        float[] slope = new float[n - 1];
        for (int i = 0; i < n - 1; i++) {
            dx[i] = Math.max(1f, points[i + 1][0] - points[i][0]);
            slope[i] = (points[i + 1][1] - points[i][1]) / dx[i];
        }
        float[] m = new float[n];
        m[0] = slope[0];
        m[n - 1] = slope[n - 2];
        for (int i = 1; i < n - 1; i++) {
            m[i] = slope[i - 1] * slope[i] <= 0f ? 0f
                    : (slope[i - 1] + slope[i]) / 2f;
        }
        for (int i = 0; i < n - 1; i++) {
            if (slope[i] == 0f) {
                m[i] = 0f;
                m[i + 1] = 0f;
            } else {
                float a = m[i] / slope[i];
                float b = m[i + 1] / slope[i];
                float s = a * a + b * b;
                if (s > 9f) {
                    float t = 3f / (float) Math.sqrt(s);
                    m[i] = t * a * slope[i];
                    m[i + 1] = t * b * slope[i];
                }
            }
        }
        int[] lut = new int[256];
        int seg = 0;
        for (int i = 0; i < 256; i++) {
            while (seg < n - 2 && i > points[seg + 1][0]) seg++;
            float[] p0 = points[seg];
            float[] p1 = points[seg + 1];
            float t = clamp01((i - p0[0]) / dx[seg]);
            float t2 = t * t;
            float t3 = t2 * t;
            float y = (2f * t3 - 3f * t2 + 1f) * p0[1]
                    + (t3 - 2f * t2 + t) * dx[seg] * m[seg]
                    + (-2f * t3 + 3f * t2) * p1[1]
                    + (t3 - t2) * dx[seg] * m[seg + 1];
            lut[i] = clamp255(Math.round(y));
        }
        return lut;
    }

    /** LUT com interpolação linear: sem isso, arredondar a
     *  entrada mudava o resultado em até ~1 nível, e etapas
     *  seguintes (HSL/curva) amplificavam em alguns pixels. */
    private static float lutInterp(float[] lut, float v) {
        float f = v + 512f;
        int i = (int) Math.floor(f);
        if (i < 0) return lut[0];
        if (i >= lut.length - 1) return lut[lut.length - 1];
        float t = f - i;
        return lut[i] + (lut[i + 1] - lut[i]) * t;
    }

    private static float contrast(float v, float k) {
        float x = v / 255f;
        // curva S suave em torno do meio-tom
        float y = x + k * 0.35f * (float) Math.sin((x - 0.5f) * Math.PI)
                * 0.5f;
        return y * 255f;
    }

    private static float smooth(float x, float lo, float hi) {
        float t = clamp01((x - lo) / (hi - lo));
        return t * t * (3f - 2f * t);
    }

    static int clamp255(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    private static int clampInt(int v, int lo, int hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }
}
