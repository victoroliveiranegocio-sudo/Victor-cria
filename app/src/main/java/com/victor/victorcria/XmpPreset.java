package com.victor.victorcria;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Preset de edição: nome + ajustes. Importa .xmp do Lightroom
 *  (atributos crs:* e curvas em rdf:Seq), guarda o arquivo cru
 *  em filesDir/presets para sobreviver a reinícios e lista os
 *  embutidos junto dos importados. */
final class XmpPreset {
    final String name;
    final String group;
    final PhotoAdjust adjust;
    final boolean builtin;

    XmpPreset(String name, PhotoAdjust adjust, boolean builtin) {
        this(name, "", adjust, builtin);
    }

    XmpPreset(String name, String group, PhotoAdjust adjust,
            boolean builtin) {
        this.name = name;
        this.group = group == null ? "" : group;
        this.adjust = adjust;
        this.builtin = builtin;
    }

    private static final String[] HSL_NAMES = {
            "Red", "Orange", "Yellow", "Green",
            "Aqua", "Blue", "Purple", "Magenta"};

    /** Parseia o texto de um .xmp. Devolve null se não parecer
     *  um preset do Lightroom/Camera Raw. */
    static XmpPreset parse(String xml, String fallbackName) {
        if (xml == null || !xml.contains("crs:")) return null;
        PhotoAdjust a = new PhotoAdjust();
        a.exposure = num(xml, "Exposure2012", 0f);
        a.contrast = num(xml, "Contrast2012", 0f);
        a.highlights = num(xml, "Highlights2012", 0f);
        a.shadows = num(xml, "Shadows2012", 0f);
        a.whites = num(xml, "Whites2012", 0f);
        a.blacks = num(xml, "Blacks2012", 0f);
        a.temperature = num(xml, "Temperature", 0f);
        // Tint do XMP vai -150..150; nosso slider é -100..100
        a.tint = num(xml, "Tint", 0f) * 100f / 150f;
        // presets relativos (JPEG): deslocamento sobre o "como
        // fotografado" — mapeado para Kelvin/slider equivalentes
        float incTemp = num(xml, "IncrementalTemperature", 0f);
        if (a.temperature == 0 && incTemp != 0) {
            a.temperature = 6500f - incTemp * 20f;
        }
        float incTint = num(xml, "IncrementalTint", 0f);
        if (a.tint == 0 && incTint != 0) {
            a.tint = incTint * 100f / 150f;
        }
        a.vibrance = num(xml, "Vibrance", 0f);
        a.saturation = num(xml, "Saturation", 0f);
        a.texture = num(xml, "Texture", 0f);
        a.clarity = num(xml, "Clarity2012", 0f);
        a.dehaze = num(xml, "Dehaze", 0f);
        a.vignette = num(xml, "VignetteAmount", 0f);
        a.grain = num(xml, "GrainAmount", 0f);
        a.curveRgb = curve(xml, "ToneCurvePV2012");
        if (a.curveRgb == null) a.curveRgb = curve(xml, "ToneCurve");
        a.curveRed = curve(xml, "ToneCurvePV2012Red");
        a.curveGreen = curve(xml, "ToneCurvePV2012Green");
        a.curveBlue = curve(xml, "ToneCurvePV2012Blue");
        float[][] parametric = parametricCurve(xml);
        if (parametric != null
                && EditEngine.curveLut(a.curveRgb) == null) {
            a.curveRgb = parametric;
        }
        for (int i = 0; i < 8; i++) {
            a.hsl[i][0] = num(xml, "HueAdjustment" + HSL_NAMES[i], 0f);
            a.hsl[i][1] = num(xml,
                    "SaturationAdjustment" + HSL_NAMES[i], 0f);
            a.hsl[i][2] = num(xml,
                    "LuminanceAdjustment" + HSL_NAMES[i], 0f);
        }
        a.splitShadowHue = num(xml, "SplitToningShadowHue", 0f);
        a.splitShadowSat = num(xml, "SplitToningShadowSaturation", 0f);
        a.splitHighlightHue = num(xml, "SplitToningHighlightHue", 0f);
        a.splitHighlightSat = num(xml,
                "SplitToningHighlightSaturation", 0f);
        a.splitBalance = num(xml, "SplitToningBalance", 0f);
        String name = presetName(xml);
        if (name == null || name.trim().isEmpty()) name = fallbackName;
        if (name == null || name.trim().isEmpty()) name = "Preset";
        return new XmpPreset(name.trim(), altText(xml, "Group"), a, false);
    }

    private static float num(String xml, String key, float fallback) {
        Matcher m = Pattern.compile(
                "crs:" + key + "\\s*=\\s*\"([+-]?[0-9]*\\.?[0-9]+)\"")
                .matcher(xml);
        if (m.find()) {
            try { return Float.parseFloat(m.group(1)); }
            catch (NumberFormatException ignored) { }
        }
        m = Pattern.compile("<crs:" + key + ">([+-]?[0-9]*\\.?[0-9]+)"
                + "</crs:" + key + ">").matcher(xml);
        if (m.find()) {
            try { return Float.parseFloat(m.group(1)); }
            catch (NumberFormatException ignored) { }
        }
        return fallback;
    }

    private static float[][] curve(String xml, String key) {
        Matcher m = Pattern.compile(
                "<crs:" + key + ">(.*?)</crs:" + key + ">",
                Pattern.DOTALL).matcher(xml);
        if (!m.find()) return null;
        Matcher li = Pattern.compile(
                "<rdf:li>\\s*([0-9]+)\\s*,\\s*([0-9]+)\\s*</rdf:li>")
                .matcher(m.group(1));
        List<float[]> points = new ArrayList<>();
        while (li.find()) {
            points.add(new float[]{
                    Float.parseFloat(li.group(1)),
                    Float.parseFloat(li.group(2))});
        }
        if (points.size() < 2) return null;
        return points.toArray(new float[0][]);
    }

    /** Curva paramétrica do Lightroom (sombras/escuros/claros/
     *  realces com splits) convertida em pontos de curva. */
    private static float[][] parametricCurve(String xml) {
        float shadows = num(xml, "ParametricShadows", 0f);
        float darks = num(xml, "ParametricDarks", 0f);
        float lights = num(xml, "ParametricLights", 0f);
        float highlights = num(xml, "ParametricHighlights", 0f);
        if (shadows == 0 && darks == 0 && lights == 0
                && highlights == 0) return null;
        float sSplit = num(xml, "ParametricShadowSplit", 25f);
        float mSplit = num(xml, "ParametricMidtoneSplit", 50f);
        float hSplit = num(xml, "ParametricHighlightSplit", 75f);
        float scale = 32f / 100f; // ±100 move ~±32 níveis no centro da região
        float[][] pts = {
                {0f, 0f},
                {sSplit / 2f * 2.55f,
                        sSplit / 2f * 2.55f + shadows * scale},
                {(sSplit + mSplit) / 2f * 2.55f,
                        (sSplit + mSplit) / 2f * 2.55f + darks * scale},
                {(mSplit + hSplit) / 2f * 2.55f,
                        (mSplit + hSplit) / 2f * 2.55f + lights * scale},
                {(hSplit + 100f) / 2f * 2.55f,
                        (hSplit + 100f) / 2f * 2.55f + highlights * scale},
                {255f, 255f}};
        for (float[] pt : pts) {
            pt[1] = Math.max(0f, Math.min(255f, pt[1]));
        }
        return pts;
    }

    private static String altText(String xml, String key) {
        Matcher m = Pattern.compile(
                "<crs:" + key + ">.*?<rdf:li[^>]*>([^<]+)</rdf:li>",
                Pattern.DOTALL).matcher(xml);
        return m.find() ? unescape(m.group(1)).trim() : "";
    }

    private static String presetName(String xml) {
        Matcher m = Pattern.compile(
                "<crs:Name>.*?<rdf:li[^>]*>([^<]+)</rdf:li>",
                Pattern.DOTALL).matcher(xml);
        if (m.find()) return unescape(m.group(1));
        m = Pattern.compile("crs:Name\\s*=\\s*\"([^\"]+)\"").matcher(xml);
        if (m.find()) return unescape(m.group(1));
        return null;
    }

    private static String unescape(String s) {
        return s.replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&apos;", "'");
    }

    // ---------- armazenamento dos importados ----------

    static File presetsDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "presets");
        dir.mkdirs();
        return dir;
    }

    /** Salva o .xmp cru; devolve o preset parseado ou null. */
    static XmpPreset importXmp(Context ctx, InputStream in,
            String displayName) {
        try {
            byte[] data = readAll(in, 2 * 1024 * 1024);
            if (data == null) return null;
            String xml = new String(data, StandardCharsets.UTF_8);
            String base = displayName == null ? "Preset" : displayName;
            if (base.toLowerCase().endsWith(".xmp")) {
                base = base.substring(0, base.length() - 4);
            }
            XmpPreset preset = parse(xml, base);
            if (preset == null) return null;
            String safe = preset.name.replaceAll("[^A-Za-z0-9 _-]", "_");
            if (safe.trim().isEmpty()) safe = "Preset";
            File out = new File(presetsDir(ctx), safe + ".xmp");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(data);
            }
            return preset;
        } catch (Exception e) {
            return null;
        }
    }

    static List<XmpPreset> loadImported(Context ctx) {
        List<XmpPreset> out = new ArrayList<>();
        File[] files = presetsDir(ctx).listFiles(
                (d, name) -> name.toLowerCase().endsWith(".xmp"));
        if (files == null) return out;
        java.util.Arrays.sort(files,
                (f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
        for (File f : files) {
            try (InputStream in = new FileInputStream(f)) {
                byte[] data = readAll(in, 2 * 1024 * 1024);
                if (data == null) continue;
                String base = f.getName();
                base = base.substring(0, base.length() - 4);
                XmpPreset p = parse(
                        new String(data, StandardCharsets.UTF_8), base);
                if (p != null) out.add(p);
            } catch (Exception ignored) { }
        }
        return out;
    }

    private static byte[] readAll(InputStream in, int maxBytes) {
        try {
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > maxBytes) return null;
            }
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- presets embutidos de exemplo ----------

    static List<XmpPreset> builtins() {
        List<XmpPreset> out = new ArrayList<>();
        out.add(make("Natural+", a -> {
            a.contrast = 12; a.highlights = -25; a.shadows = 22;
            a.whites = 10; a.blacks = -8; a.vibrance = 18;
            a.texture = 10; a.clarity = 8;
        }));
        out.add(make("Cinema quente", a -> {
            a.contrast = 18; a.highlights = -35; a.shadows = 15;
            a.blacks = -20; a.temperature = 5800; a.vibrance = 8;
            a.saturation = -12; a.clarity = 12; a.vignette = -22;
            a.splitShadowHue = 220; a.splitShadowSat = 18;
            a.splitHighlightHue = 45; a.splitHighlightSat = 22;
            a.curveRgb = new float[][]{{0, 12}, {64, 58},
                    {192, 200}, {255, 245}};
        }));
        out.add(make("Preto e branco", a -> {
            a.contrast = 28; a.highlights = -20; a.shadows = 18;
            a.whites = 22; a.blacks = -28; a.saturation = -100;
            a.clarity = 22; a.texture = 18; a.grain = 18;
            a.vignette = -18;
        }));
        out.add(make("Retrato suave", a -> {
            a.exposure = 0.25f; a.contrast = -8;
            a.highlights = -30; a.shadows = 28; a.whites = -12;
            a.blacks = 14; a.vibrance = 14; a.saturation = -6;
            a.texture = -18; a.clarity = -12; a.vignette = -14;
            a.hsl[1][1] = -14; a.hsl[1][2] = 10; // laranja (pele)
        }));
        out.add(make("Paisagem viva", a -> {
            a.contrast = 16; a.highlights = -45; a.shadows = 30;
            a.whites = 14; a.blacks = -16; a.vibrance = 32;
            a.saturation = 8; a.texture = 22; a.clarity = 20;
            a.dehaze = 18;
            a.hsl[5][1] = 18; a.hsl[5][2] = -12; // azul do céu
            a.hsl[3][1] = 16;                     // verde
        }));
        out.add(make("Filme desbotado", a -> {
            a.contrast = -14; a.highlights = -18; a.shadows = 24;
            a.blacks = 32; a.vibrance = -10; a.saturation = -22;
            a.grain = 26; a.vignette = -12;
            a.curveRgb = new float[][]{{0, 28}, {80, 88},
                    {180, 188}, {255, 238}};
            a.splitShadowHue = 200; a.splitShadowSat = 14;
            a.splitHighlightHue = 50; a.splitHighlightSat = 16;
        }));
        return out;
    }

    private interface Fill { void fill(PhotoAdjust a); }

    private static XmpPreset make(String name, Fill fill) {
        PhotoAdjust a = new PhotoAdjust();
        fill.fill(a);
        return new XmpPreset(name, a, true);
    }
}
