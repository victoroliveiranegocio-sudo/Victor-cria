package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rasterizador SVG mínimo e seguro, só para os conjuntos livres do
 * catálogo de funções (IconCatalog): baixa o SVG relacionado da API
 * do Iconify, valida e vira PNG 192 do pacote — o usuário não monta
 * nada na mão. Whitelist de elementos (svg/g/path/circle/rect/line/
 * polyline/polygon/ellipse); script, imagem externa, use, href,
 * DOCTYPE/entidade ou qualquer elemento fora da lista = recusado
 * (a função cai para o desenho atual). Gradiente linear/radial
 * local (defs + fill=url(#id), conjuntos artísticos Fluent) é
 * pintado como shader; url externa continua recusada.
 * currentColor vira a cor da
 * função no app; a legibilidade adaptativa continua valendo depois.
 */
final class SvgIcon {
    private SvgIcon() { }

    static final int MAX_SVG_BYTES = 64 * 1024;
    private static final Pattern TAG = Pattern.compile(
            "<(/?)([a-zA-Z][a-zA-Z0-9:-]*)((?:\\s+[a-zA-Z_:][\\w:.-]*\\s*=\\s*"
                    + "(?:\"[^\"]*\"|'[^']*'))*)\\s*(/?)>");
    private static final Pattern ATTR = Pattern.compile(
            "([a-zA-Z_:][\\w:.-]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");

    private static final class Style {
        String fill = "currentColor";
        String stroke = "none";
        float strokeWidth = 1f;
        Paint.Cap cap = Paint.Cap.BUTT;
        Paint.Join join = Paint.Join.MITER;
        float opacity = 1f, fillOpacity = 1f, strokeOpacity = 1f;
        boolean evenOdd = false;
        Matrix transform = new Matrix();

        Style copy() {
            Style s = new Style();
            s.fill = fill; s.stroke = stroke; s.strokeWidth = strokeWidth;
            s.cap = cap; s.join = join; s.opacity = opacity;
            s.fillOpacity = fillOpacity; s.strokeOpacity = strokeOpacity;
            s.evenOdd = evenOdd; s.transform = new Matrix(transform);
            return s;
        }
    }

    /** SVG -> bitmap quadrado transparente, ou null se fora do
     *  subconjunto seguro. color = cor do currentColor. */
    static Bitmap rasterize(String svg, int sizePx, int color) {
        if (svg == null || svg.length() > MAX_SVG_BYTES || sizePx <= 0) {
            return null;
        }
        String lower = svg.toLowerCase(Locale.ROOT);
        if (lower.contains("<!doctype") || lower.contains("<!entity")
                || lower.contains("<script") || lower.contains("href")
                || Pattern.compile("url\\(\\s*(?!#)").matcher(lower).find()
                || lower.contains("javascript:")
                || Pattern.compile("\\bon\\w+\\s*=").matcher(lower).find()) {
            return null;
        }
        Map<String, Gradient> gradients = parseGradients(svg);
        if (gradients == null) return null;
        float[] viewBox = null;
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Deque<Style> stack = new ArrayDeque<>();
        Style current = new Style();
        Matcher tags = TAG.matcher(svg);
        int elements = 0;
        boolean sawSvg = false, drew = false;
        while (tags.find()) {
            boolean closing = "/".equals(tags.group(1));
            String name = tags.group(2).toLowerCase(Locale.ROOT);
            boolean selfClosing = "/".equals(tags.group(4));
            if (++elements > 512) { bitmap.recycle(); return null; }
            switch (name) {
                case "svg": case "g": {
                    if (closing) {
                        if (!stack.isEmpty()) current = stack.pop();
                        break;
                    }
                    Map<String, String> attrs = attrs(tags.group(3));
                    if (name.equals("svg")) {
                        sawSvg = true;
                        viewBox = parseViewBox(attrs.get("viewbox"));
                        if (viewBox == null) {
                            float w = num(attrs.get("width"), 24f);
                            float h = num(attrs.get("height"), 24f);
                            viewBox = new float[]{0, 0, w, h};
                        }
                        if (viewBox[2] <= 0 || viewBox[3] <= 0) {
                            bitmap.recycle(); return null;
                        }
                        float scale = Math.min(sizePx / viewBox[2],
                                sizePx / viewBox[3]);
                        canvas.translate(
                                (sizePx - viewBox[2] * scale) / 2f,
                                (sizePx - viewBox[3] * scale) / 2f);
                        canvas.scale(scale, scale);
                        canvas.translate(-viewBox[0], -viewBox[1]);
                    }
                    stack.push(current);
                    current = current.copy();
                    applyAttrs(current, attrs);
                    if (selfClosing && !stack.isEmpty()) {
                        current = stack.pop();
                    }
                    break;
                }
                case "path": case "circle": case "rect": case "line":
                case "polyline": case "polygon": case "ellipse": {
                    if (closing) break;
                    if (!sawSvg) { bitmap.recycle(); return null; }
                    Map<String, String> attrs = attrs(tags.group(3));
                    Style style = current.copy();
                    applyAttrs(style, attrs);
                    Path path = shapePath(name, attrs);
                    if (path == null) { bitmap.recycle(); return null; }
                    if (!style.transform.isIdentity()) {
                        path.transform(style.transform);
                    }
                    if (drawShape(canvas, path, style, color, gradients))
                        drew = true;
                    break;
                }
                case "title": case "desc": case "defs":
                case "lineargradient": case "radialgradient":
                case "stop":
                    break; // metadado/gradiente já lido no pré-parse
                default:
                    bitmap.recycle();
                    return null; // fora da whitelist: recusa o ícone
            }
        }
        if (!sawSvg || !drew) { bitmap.recycle(); return null; }
        return bitmap;
    }

    private static boolean drawShape(Canvas canvas, Path path, Style style,
                                     int color,
                                     Map<String, Gradient> gradients) {
        boolean drew = false;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStrokeCap(style.cap);
        paint.setStrokeJoin(style.join);
        Shader shader = gradientShader(style.fill, path, gradients);
        Integer fill = shader != null ? 0xFFFFFFFF
                : resolveColor(style.fill, color);
        if (fill != null) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            paint.setShader(shader);
            paint.setAlpha(clampAlpha(style.opacity * style.fillOpacity));
            path.setFillType(style.evenOdd
                    ? Path.FillType.EVEN_ODD : Path.FillType.WINDING);
            canvas.drawPath(path, paint);
            drew = true;
        }
        paint.setShader(null);
        Integer stroke = resolveColor(style.stroke, color);
        if (stroke != null && style.strokeWidth > 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(style.strokeWidth);
            paint.setColor(stroke);
            paint.setAlpha(clampAlpha(style.opacity * style.strokeOpacity));
            canvas.drawPath(path, paint);
            drew = true;
        }
        return drew;
    }

    /** Gradiente local do SVG (conjuntos artísticos Fluent):
     *  só stops de cor, sem referência externa. */
    private static final class Gradient {
        boolean radial, userSpace;
        float x1, y1, x2 = 1f, y2, cx = 0.5f, cy = 0.5f, r = 0.5f;
        int[] colors; float[] offsets;
    }

    private static Map<String, Gradient> parseGradients(String svg) {
        Map<String, Gradient> out = new HashMap<>();
        Matcher blocks = Pattern.compile(
                "<(linearGradient|radialGradient)\\b([^>]*)>(.*?)</\\1>",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(svg);
        while (blocks.find()) {
            if (out.size() >= 32) return null;
            Map<String, String> attrs = attrs(blocks.group(2));
            String id = attrs.get("id");
            if (id == null || id.isEmpty()) continue;
            Gradient g = new Gradient();
            g.radial = blocks.group(1).equalsIgnoreCase("radialGradient");
            g.userSpace = "userspaceonuse".equalsIgnoreCase(
                    attrs.getOrDefault("gradientunits", ""));
            g.x1 = coord(attrs.get("x1"), 0f); g.y1 = coord(attrs.get("y1"), 0f);
            g.x2 = coord(attrs.get("x2"), 1f); g.y2 = coord(attrs.get("y2"), 0f);
            g.cx = coord(attrs.get("cx"), 0.5f);
            g.cy = coord(attrs.get("cy"), 0.5f);
            g.r = coord(attrs.get("r"), 0.5f);
            java.util.List<Integer> colors = new java.util.ArrayList<>();
            java.util.List<Float> offsets = new java.util.ArrayList<>();
            Matcher stops = Pattern.compile("<stop\\b([^>]*)/?>",
                    Pattern.CASE_INSENSITIVE).matcher(blocks.group(3));
            while (stops.find()) {
                if (colors.size() >= 16) return null;
                Map<String, String> sa = attrs(stops.group(1));
                String inline = sa.get("style");
                if (inline != null) {
                    for (String decl : inline.split(";")) {
                        int colon = decl.indexOf(':');
                        if (colon > 0) sa.put(
                                decl.substring(0, colon).trim()
                                        .toLowerCase(Locale.ROOT),
                                decl.substring(colon + 1).trim());
                    }
                }
                Integer c = resolveColor(sa.get("stop-color"), 0xFF000000);
                if (c == null) c = 0xFF000000;
                float op = num(sa.get("stop-opacity"), 1f);
                colors.add((clampAlpha(op) << 24) | (c & 0xFFFFFF));
                offsets.add(Math.max(0f, Math.min(1f,
                        coord(sa.get("offset"), 0f))));
            }
            if (colors.isEmpty()) continue;
            if (colors.size() == 1) { colors.add(colors.get(0));
                offsets.add(1f); }
            g.colors = new int[colors.size()];
            g.offsets = new float[offsets.size()];
            for (int i = 0; i < colors.size(); i++) {
                g.colors[i] = colors.get(i); g.offsets[i] = offsets.get(i);
            }
            out.put(id, g);
        }
        return out;
    }

    private static float coord(String v, float fallback) {
        if (v == null) return fallback;
        v = v.trim();
        try {
            if (v.endsWith("%"))
                return Float.parseFloat(v.substring(0, v.length() - 1)) / 100f;
            return Float.parseFloat(v);
        } catch (NumberFormatException e) { return fallback; }
    }

    private static Shader gradientShader(String fill, Path path,
                                         Map<String, Gradient> gradients) {
        if (fill == null) return null;
        Matcher m = Pattern.compile("url\\(\\s*#([A-Za-z0-9_-]+)\\s*\\)")
                .matcher(fill.trim());
        if (!m.matches()) return null;
        Gradient g = gradients.get(m.group(1));
        if (g == null) return null;
        RectF b = new RectF();
        path.computeBounds(b, true);
        if (b.width() <= 0 || b.height() <= 0) return null;
        if (g.radial) {
            float cx = g.userSpace ? g.cx : b.left + g.cx * b.width();
            float cy = g.userSpace ? g.cy : b.top + g.cy * b.height();
            float r = g.userSpace ? g.r
                    : Math.max(1f, g.r * Math.max(b.width(), b.height()));
            return new RadialGradient(cx, cy, Math.max(0.01f, r),
                    g.colors, g.offsets, Shader.TileMode.CLAMP);
        }
        float x1 = g.userSpace ? g.x1 : b.left + g.x1 * b.width();
        float y1 = g.userSpace ? g.y1 : b.top + g.y1 * b.height();
        float x2 = g.userSpace ? g.x2 : b.left + g.x2 * b.width();
        float y2 = g.userSpace ? g.y2 : b.top + g.y2 * b.height();
        if (x1 == x2 && y1 == y2) x2 = x1 + 0.01f;
        return new LinearGradient(x1, y1, x2, y2,
                g.colors, g.offsets, Shader.TileMode.CLAMP);
    }

    private static int clampAlpha(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255f)));
    }

    private static Integer resolveColor(String value, int currentColor) {
        if (value == null) return null;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.equals("none") || v.equals("transparent")) return null;
        if (v.equals("currentcolor")) return currentColor;
        if (v.startsWith("#")) {
            try {
                if (v.length() == 4) {
                    int r = Integer.parseInt(v.substring(1, 2), 16);
                    int g = Integer.parseInt(v.substring(2, 3), 16);
                    int b = Integer.parseInt(v.substring(3, 4), 16);
                    return 0xFF000000 | (r * 17 << 16) | (g * 17 << 8) | b * 17;
                }
                if (v.length() == 7) {
                    return 0xFF000000 | Integer.parseInt(v.substring(1), 16);
                }
            } catch (NumberFormatException e) {
                return currentColor;
            }
            return currentColor;
        }
        switch (v) {
            case "black": return 0xFF000000;
            case "white": return 0xFFFFFFFF;
            case "red": return 0xFFFF0000;
            case "green": return 0xFF008000;
            case "blue": return 0xFF0000FF;
            default: return currentColor;
        }
    }

    private static Path shapePath(String name, Map<String, String> attrs) {
        Path path = new Path();
        switch (name) {
            case "path": {
                java.util.List<float[]> ops = SvgPath.parse(attrs.get("d"));
                if (ops == null) return null;
                for (float[] op : ops) {
                    switch ((int) op[0]) {
                        case 0: path.moveTo(op[1], op[2]); break;
                        case 1: path.lineTo(op[1], op[2]); break;
                        case 2: path.cubicTo(op[1], op[2], op[3], op[4],
                                op[5], op[6]); break;
                        case 3: path.quadTo(op[1], op[2], op[3], op[4]); break;
                        case 4: path.arcTo(new RectF(op[1], op[2], op[3], op[4]),
                                op[5], op[6], false); break;
                        case 5: path.close(); break;
                        default: return null;
                    }
                }
                return path;
            }
            case "circle": {
                float cx = num(attrs.get("cx"), 0), cy = num(attrs.get("cy"), 0);
                float r = num(attrs.get("r"), 0);
                if (r <= 0) return null;
                path.addCircle(cx, cy, r, Path.Direction.CW);
                return path;
            }
            case "ellipse": {
                float cx = num(attrs.get("cx"), 0), cy = num(attrs.get("cy"), 0);
                float rx = num(attrs.get("rx"), 0), ry = num(attrs.get("ry"), 0);
                if (rx <= 0 || ry <= 0) return null;
                path.addOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry),
                        Path.Direction.CW);
                return path;
            }
            case "rect": {
                float x = num(attrs.get("x"), 0), y = num(attrs.get("y"), 0);
                float w = num(attrs.get("width"), 0), h = num(attrs.get("height"), 0);
                float rx = num(attrs.get("rx"), num(attrs.get("ry"), 0));
                if (w <= 0 || h <= 0) return null;
                path.addRoundRect(new RectF(x, y, x + w, y + h),
                        Math.max(0, rx), Math.max(0, rx), Path.Direction.CW);
                return path;
            }
            case "line": {
                path.moveTo(num(attrs.get("x1"), 0), num(attrs.get("y1"), 0));
                path.lineTo(num(attrs.get("x2"), 0), num(attrs.get("y2"), 0));
                return path;
            }
            case "polyline": case "polygon": {
                String points = attrs.get("points");
                if (points == null) return null;
                String[] parts = points.trim().split("[\\s,]+");
                if (parts.length < 4 || parts.length % 2 != 0) return null;
                try {
                    for (int i = 0; i < parts.length; i += 2) {
                        float x = Float.parseFloat(parts[i]);
                        float y = Float.parseFloat(parts[i + 1]);
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                } catch (NumberFormatException e) {
                    return null;
                }
                if (name.equals("polygon")) path.close();
                return path;
            }
            default:
                return null;
        }
    }

    private static void applyAttrs(Style style, Map<String, String> attrs) {
        // atributo style="fill:...;stroke:..." também vale
        String inline = attrs.get("style");
        if (inline != null) {
            for (String decl : inline.split(";")) {
                int colon = decl.indexOf(':');
                if (colon > 0) {
                    attrs.put(decl.substring(0, colon).trim()
                            .toLowerCase(Locale.ROOT),
                            decl.substring(colon + 1).trim());
                }
            }
        }
        if (attrs.containsKey("fill")) style.fill = attrs.get("fill");
        if (attrs.containsKey("stroke")) style.stroke = attrs.get("stroke");
        if (attrs.containsKey("stroke-width")) {
            style.strokeWidth = num(attrs.get("stroke-width"), style.strokeWidth);
        }
        String cap = attrs.get("stroke-linecap");
        if ("round".equals(cap)) style.cap = Paint.Cap.ROUND;
        else if ("square".equals(cap)) style.cap = Paint.Cap.SQUARE;
        String join = attrs.get("stroke-linejoin");
        if ("round".equals(join)) style.join = Paint.Join.ROUND;
        else if ("bevel".equals(join)) style.join = Paint.Join.BEVEL;
        if (attrs.containsKey("opacity")) {
            style.opacity *= num(attrs.get("opacity"), 1f);
        }
        if (attrs.containsKey("fill-opacity")) {
            style.fillOpacity = num(attrs.get("fill-opacity"), 1f);
        }
        if (attrs.containsKey("stroke-opacity")) {
            style.strokeOpacity = num(attrs.get("stroke-opacity"), 1f);
        }
        if ("evenodd".equals(attrs.get("fill-rule"))) style.evenOdd = true;
        String transform = attrs.get("transform");
        if (transform != null) {
            Matrix m = parseTransform(transform);
            if (m != null) style.transform.preConcat(m);
        }
    }

    private static Matrix parseTransform(String transform) {
        Matcher m = Pattern.compile(
                "(translate|scale|rotate|matrix)\\s*\\(([^)]*)\\)")
                .matcher(transform);
        Matrix out = new Matrix();
        boolean any = false;
        while (m.find()) {
            any = true;
            String[] parts = m.group(2).trim().split("[\\s,]+");
            float[] v = new float[parts.length];
            try {
                for (int i = 0; i < parts.length; i++) {
                    v[i] = Float.parseFloat(parts[i]);
                }
            } catch (NumberFormatException e) {
                return null;
            }
            Matrix step = new Matrix();
            switch (m.group(1)) {
                case "translate":
                    step.setTranslate(v.length > 0 ? v[0] : 0,
                            v.length > 1 ? v[1] : 0);
                    break;
                case "scale":
                    step.setScale(v.length > 0 ? v[0] : 1,
                            v.length > 1 ? v[1] : (v.length > 0 ? v[0] : 1));
                    break;
                case "rotate":
                    if (v.length >= 3) step.setRotate(v[0], v[1], v[2]);
                    else if (v.length >= 1) step.setRotate(v[0]);
                    break;
                case "matrix":
                    if (v.length != 6) return null;
                    step.setValues(new float[]{v[0], v[2], v[4],
                            v[1], v[3], v[5], 0, 0, 1});
                    break;
                default:
                    return null;
            }
            out.preConcat(step);
        }
        return any ? out : null;
    }

    private static Map<String, String> attrs(String raw) {
        Map<String, String> out = new HashMap<>();
        if (raw == null) return out;
        Matcher m = ATTR.matcher(raw);
        while (m.find()) {
            String value = m.group(2) != null ? m.group(2) : m.group(3);
            out.put(m.group(1).toLowerCase(Locale.ROOT),
                    value == null ? "" : value);
        }
        return out;
    }

    private static float[] parseViewBox(String value) {
        if (value == null) return null;
        String[] parts = value.trim().split("[\\s,]+");
        if (parts.length != 4) return null;
        try {
            return new float[]{Float.parseFloat(parts[0]),
                    Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                    Float.parseFloat(parts[3])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static float num(String value, float fallback) {
        if (value == null) return fallback;
        try {
            return Float.parseFloat(value.trim()
                    .replace("px", "").replace("%", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
