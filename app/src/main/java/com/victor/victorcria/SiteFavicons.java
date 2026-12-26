package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cache local do favicon real de cada site salvo: baixa uma vez
 * (apple-touch-icon / icon / favicon.ico declarados na página, com
 * validação de formato e tamanho), normaliza para PNG em
 * filesDir/site-favicons/<host>.png e depois funciona offline.
 * Sem filtro de conteúdo: qualquer site salvo mostra o ícone dele;
 * só quando não há ícone válido fica a letra atual. Falha de rede
 * não quebra navegação nem download — é só um ícone.
 */
final class SiteFavicons {
    private SiteFavicons() { }

    static final String DIR = "site-favicons";
    private static final int ICON_PX = 144;
    private static final long RETRY_AFTER_MS = 24L * 60 * 60 * 1000;

    // LRU de verdade (acesso renova) com teto em bytes:
    // 192 favicons de 144px seriam 15 MB teoricos e a
    // eviccao antiga tirava um qualquer do HashMap
    private static final Map<String, Bitmap> MEMORY =
            new java.util.LinkedHashMap<>(64, 0.75f, true);
    private static long memoryBytes = 0;
    private static final Set<String> IN_FLIGHT = new HashSet<>();
    /** Callbacks esperando o mesmo host: dedupe de download não
     *  pode perder quem pediu depois (selo ficava na letra). */
    private static final Map<String, List<Runnable>> WAITING = new HashMap<>();

    static void trimCache() {
        synchronized (SiteFavicons.class) {
            MEMORY.clear();
            memoryBytes = 0;
        }
    }

    /** Decode do cache com dimensao conferida ANTES de alocar:
     *  PNG pequeno em bytes e gigante em dimensao (backup
     *  envenenado) nao estoura OOM ao listar sites. */
    private static Bitmap decodeCacheFile(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (!SiteFavicon.dimensionOk(bounds.outWidth,
                    bounds.outHeight)) {
                return null;
            }
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null && !SiteFavicon.dimensionOk(
                    bmp.getWidth(), bmp.getHeight())) {
                bmp.recycle();
                return null;
            }
            return bmp;
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    private static void putMemory(String hostKey, Bitmap bmp) {
        synchronized (SiteFavicons.class) {
            Bitmap old = MEMORY.put(hostKey, bmp);
            memoryBytes += Math.max(0, bmp.getByteCount())
                    - (old == null ? 0
                            : Math.max(0, old.getByteCount()));
            java.util.Iterator<Map.Entry<String, Bitmap>> it =
                    MEMORY.entrySet().iterator();
            while ((memoryBytes > CacheLimits.FAVICON_BYTES
                    || MEMORY.size() > 192)
                    && MEMORY.size() > 1 && it.hasNext()) {
                Map.Entry<String, Bitmap> e = it.next();
                if (e.getKey().equals(hostKey)) continue;
                memoryBytes -= Math.max(0,
                        e.getValue().getByteCount());
                it.remove(); // so solta a referencia
            }
        }
    }

    private static List<Runnable> drainWaiting(String hostKey) {
        synchronized (SiteFavicons.class) {
            List<Runnable> waiting = WAITING.remove(hostKey);
            return waiting == null ? new ArrayList<>() : waiting;
        }
    }
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), DIR);
    }

    private static File cacheFile(Context ctx, String hostKey) {
        return new File(dir(ctx), SiteFavicon.cacheFileName(hostKey));
    }

    /** Bitmap já em cache (memória ou disco), ou null. Não baixa. */
    static synchronized Bitmap cached(Context ctx, String url) {
        String host = SiteFavicon.hostKey(url);
        if (host.isEmpty()) return null;
        Bitmap mem = MEMORY.get(host);
        if (mem != null && !mem.isRecycled()) return mem;
        File f = cacheFile(ctx, host);
        if (!f.isFile() || f.length() == 0
                || f.length() > SiteFavicon.MAX_ICON_BYTES) return null;
        Bitmap bmp = decodeCacheFile(f);
        if (bmp != null) {
            putMemory(host, bmp);
            return bmp;
        }
        return null;
    }

    private static Bitmap cachedForHost(Context ctx, String hostKey) {
        if (hostKey == null || hostKey.isEmpty()) return null;
        synchronized (SiteFavicons.class) {
            Bitmap mem = MEMORY.get(hostKey);
            if (mem != null && !mem.isRecycled()) return mem;
        }
        File f = cacheFile(ctx, hostKey);
        if (!f.isFile() || f.length() == 0
                || f.length() > SiteFavicon.MAX_ICON_BYTES) return null;
        Bitmap bmp = decodeCacheFile(f);
        if (bmp != null) {
            putMemory(hostKey, bmp);
            return bmp;
        }
        return null;
    }

    /** Carimbo p/ a tela retida saber que o ícone chegou/mudou. */
    static String stamp(Context ctx, String url) {
        String host = SiteFavicon.hostKey(url);
        if (host.isEmpty()) return "-";
        File f = cacheFile(ctx, host);
        return f.isFile() ? host + "@" + f.lastModified() : host + "@-";
    }

    /**
     * Garante o favicon do site: se já tem cache, entrega na hora;
     * senão baixa em segundo plano e chama onReady na thread da UI
     * quando (e se) o ícone válido chegar. Dedupe por host: vários
     * lugares pedindo o mesmo site geram um download só.
     */
    static void ensure(MainActivity host, String url, Runnable onReady) {
        String hostKey = SiteFavicon.hostKey(url);
        if (hostKey.isEmpty()) return;
        if (cached(host, url) != null) return;
        synchronized (SiteFavicons.class) {
            if (IN_FLIGHT.contains(hostKey)) {
                if (onReady != null) {
                    WAITING.computeIfAbsent(hostKey,
                            k -> new ArrayList<>()).add(onReady);
                }
                return;
            }
            // falha recente não vira martelada a cada render
            File fail = new File(dir(host), hostKey + ".fail-v2");
            if (fail.isFile()
                    && System.currentTimeMillis() - fail.lastModified()
                            < RETRY_AFTER_MS) {
                return;
            }
            IN_FLIGHT.add(hostKey);
            if (onReady != null) {
                WAITING.computeIfAbsent(hostKey,
                        k -> new ArrayList<>()).add(onReady);
            }
        }
        try {
            host.ioPool.execute(() -> {
                Bitmap bmp = null;
                try {
                    bmp = fetchIcon(host, url);
                } catch (Exception ignored) { }
                synchronized (SiteFavicons.class) {
                    IN_FLIGHT.remove(hostKey);
                }
                if (bmp == null) {
                    markFailed(host, hostKey);
                    drainWaiting(hostKey);
                    return;
                }
                if (save(host, hostKey, bmp)) {
                    putMemory(hostKey, bmp);
                    for (Runnable waiting : drainWaiting(hostKey)) {
                        MAIN.post(waiting);
                    }
                } else {
                    drainWaiting(hostKey);
                }
            });
        } catch (Exception e) {
            synchronized (SiteFavicons.class) {
                IN_FLIGHT.remove(hostKey);
            }
            drainWaiting(hostKey);
        }
    }

    private static void markFailed(Context ctx, String hostKey) {
        try {
            File d = dir(ctx);
            d.mkdirs();
            File fail = new File(d, hostKey + ".fail-v2");
            try (FileOutputStream out = new FileOutputStream(fail)) {
                out.write(1);
            }
            fail.setLastModified(System.currentTimeMillis());
        } catch (Exception ignored) { }
    }

    private static boolean save(Context ctx, String hostKey, Bitmap bmp) {
        try {
            File d = dir(ctx);
            d.mkdirs();
            File tmp = new File(d, hostKey + ".png.tmp-"
                    + java.util.UUID.randomUUID());
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    tmp.delete();
                    return false;
                }
                out.flush();
                out.getFD().sync();
            }
            try {
                FileUtil.atomicReplace(tmp, cacheFile(ctx, hostKey));
            } finally {
                tmp.delete();
            }
            new File(d, hostKey + ".fail-v2").delete();
            new File(d, hostKey + ".fail").delete();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Busca o favicon do site real: segue o redirect da URL salva
     * (encurtador pin.it -> pinterest.com) e procura os ícones no
     * domínio final; quem chama guarda no cache pela identidade do
     * site salvo (host da URL salva), então o cartão pin.it mostra o
     * logo do Pinterest. Sem redirect, comportamento de sempre.
     */
    private static Bitmap fetchIcon(Context ctx, String siteUrl) {
        String savedHost = SiteFavicon.hostKey(siteUrl);
        String resolved = resolveFinalUrl(siteUrl);
        String effective = SiteFavicon.acceptResolvedSite(siteUrl, resolved)
                ? resolved : siteUrl;
        String effectiveHost = SiteFavicon.hostKey(effective);
        if (!effectiveHost.isEmpty() && !effectiveHost.equals(savedHost)) {
            Bitmap reuse = cachedForHost(ctx, effectiveHost);
            if (reuse != null) return normalize(reuse);
        }
        List<String> candidates = new ArrayList<>();
        String canonical = addHomeCandidates(effective, candidates);
        if (candidates.isEmpty() && !canonical.isEmpty()
                && SiteFavicon.acceptResolvedSite(siteUrl, canonical)
                && !SiteFavicon.hostKey(canonical).equals(effectiveHost)) {
            Bitmap reuse = cachedForHost(ctx, SiteFavicon.hostKey(canonical));
            if (reuse != null) return normalize(reuse);
            addHomeCandidates(canonical, candidates);
            addDefaults(canonical, candidates);
        }
        addDefaults(effective, candidates);
        if (!effectiveHost.equals(savedHost)) {
            // último recurso: o próprio host salvo (nunca antes do
            // site real, p/ não pegar o logo do encurtador)
            addHomeCandidates(siteUrl, candidates);
            addDefaults(siteUrl, candidates);
        }
        for (String candidate : candidates) {
            if (!SiteFavicon.isHttpsUrl(candidate)
                    || AdBlock.shouldBlock(candidate, false)) {
                continue;
            }
            byte[] data = download(candidate, SiteFavicon.MAX_ICON_BYTES,
                    "image/*,*/*;q=0.5");
            if (data == null) continue;
            Bitmap bmp = decodeIcon(data);
            if (bmp != null) return normalize(bmp);
        }
        return null;
    }

    private static void addDefaults(String url, List<String> candidates) {
        for (String c : SiteFavicon.defaultCandidates(url)) {
            if (!candidates.contains(c)) candidates.add(c);
        }
    }

    /** Ícones declarados na home do host; devolve o canonical. */
    private static String addHomeCandidates(String url,
                                            List<String> candidates) {
        String home = SiteFavicon.homeUrl(url);
        if (home.isEmpty() || AdBlock.shouldBlock(home, false)) return "";
        byte[] html = download(home, SiteFavicon.MAX_HTML_BYTES,
                "text/html,*/*");
        if (html == null) return "";
        String text = new String(html, StandardCharsets.UTF_8);
        for (String c : SiteFavicon.parseIconLinks(text, home)) {
            if (!candidates.contains(c)) candidates.add(c);
        }
        return SiteFavicon.parseCanonical(text, home);
    }

    /**
     * Segue os redirects da URL exata salva (HEAD, com GET só de
     * cabeçalho como reserva) até o domínio final. Só https e
     * respeitando o adblock; status final qualquer (403 do site real
     * ainda revela o domínio). Devolve a última URL alcançada, ou a
     * URL https exata se não houver redirect/falhar a rede.
     */
    private static String resolveFinalUrl(String siteUrl) {
        String exact = SiteFavicon.httpsExactUrl(siteUrl);
        if (exact.isEmpty()) return siteUrl;
        String resolved = followRedirects(exact, "HEAD");
        if (resolved.equals(exact)
                && SiteFavicon.isShortenerHost(SiteFavicon.hostKey(exact))) {
            // alguns encurtadores só redirecionam no GET
            resolved = followRedirects(exact, "GET");
        }
        return resolved;
    }

    private static String followRedirects(String start, String method) {
        String current = start;
        for (int hop = 0; hop < 8; hop++) {
            if (!SiteFavicon.isHttpsUrl(current)
                    || AdBlock.shouldBlock(current, false)) {
                return start;
            }
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(8000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36"
                                + " Chrome/120.0 Mobile Safari/537.36");
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = conn.getHeaderField("Location");
                    if (loc == null || loc.isEmpty()) return current;
                    String next = SiteFavicon.httpsExactUrl(
                            new URL(new URL(current), loc).toString());
                    if (next.isEmpty()) return current;
                    current = next;
                    continue;
                }
                return current;
            } catch (Exception e) {
                return hop == 0 ? start : current;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return current;
    }

    /** Download https com redirect só https, teto de bytes e timeout. */
    private static byte[] download(String url, int maxBytes, String accept) {
        String current = url;
        for (int hop = 0; hop < 4; hop++) {
            if (!SiteFavicon.isHttpsUrl(current)
                    || AdBlock.shouldBlock(current, false)) {
                return null;
            }
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36"
                                + " Chrome/120.0 Mobile Safari/537.36");
                conn.setRequestProperty("Accept", accept);
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = conn.getHeaderField("Location");
                    if (loc == null || loc.isEmpty()) return null;
                    current = new URL(new URL(current), loc).toString();
                    continue;
                }
                if (code != 200) return null;
                long declared = conn.getContentLengthLong();
                if (declared > maxBytes) return null;
                try (InputStream in = conn.getInputStream();
                     ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > maxBytes) return null;
                    }
                    return out.toByteArray();
                }
            } catch (Exception e) {
                return null;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    /** Decodifica pelo formato real (magic), não pela extensão. */
    static Bitmap decodeIcon(byte[] data) {
        String format = SiteFavicon.sniffFormat(data);
        try {
            switch (format) {
                case "png": case "jpeg": case "webp": case "gif": {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, opts);
                    if (!SiteFavicon.dimensionOk(opts.outWidth, opts.outHeight)) {
                        return null;
                    }
                    return BitmapFactory.decodeByteArray(
                            data, 0, data.length);
                }
                case "ico": {
                    int[] entry = SiteFavicon.bestIcoEntry(data);
                    if (entry == null) return null;
                    byte[] inner = new byte[entry[1]];
                    System.arraycopy(data, entry[0], inner, 0, entry[1]);
                    if ("png".equals(SiteFavicon.sniffFormat(inner))) {
                        return decodeIcon(inner);
                    }
                    return decodeIcoBmp(inner, entry[2]);
                }
                case "svg": {
                    String svg = new String(data, StandardCharsets.UTF_8);
                    // fundo escuro e claro: cor neutra p/ currentColor
                    return SvgIcon.rasterize(svg, ICON_PX, 0xFF888888);
                }
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** BMP/DIB dentro do .ico: header + pixels BGRA de baixo p/ cima
     *  (altura dobrada: XOR + máscara AND). Só 32bpp, o comum. */
    private static Bitmap decodeIcoBmp(byte[] dib, int widthHint) {
        if (dib == null || dib.length < 40) return null;
        int headerSize = (int) SiteFavicon.u32(dib, 0);
        if (headerSize < 40 || headerSize > dib.length) return null;
        int width = (int) SiteFavicon.u32(dib, 4);
        int height2 = (int) SiteFavicon.u32(dib, 8);
        int bpp = SiteFavicon.u16(dib, 14);
        if (width <= 0 || height2 <= 0 || bpp != 32) return null;
        int height = height2 / 2;
        if (!SiteFavicon.dimensionOk(width, height)) return null;
        int pixelsAt = headerSize;
        long need = (long) width * height * 4L;
        if (pixelsAt + need > dib.length) return null;
        int[] pixels = new int[width * height];
        boolean anyAlpha = false;
        for (int y = 0; y < height; y++) {
            int srcRow = height - 1 - y; // DIB é de baixo para cima
            for (int x = 0; x < width; x++) {
                int at = pixelsAt + (srcRow * width + x) * 4;
                int b = dib[at] & 0xFF;
                int g = dib[at + 1] & 0xFF;
                int r = dib[at + 2] & 0xFF;
                int a = dib[at + 3] & 0xFF;
                if (a != 0) anyAlpha = true;
                pixels[y * width + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        if (!anyAlpha) {
            // sem alpha no XOR: usa a máscara AND (1bpp) depois dos pixels
            int maskAt = (int) (pixelsAt + need);
            int maskRowBytes = ((width + 31) / 32) * 4;
            for (int y = 0; y < height; y++) {
                int srcRow = height - 1 - y;
                for (int x = 0; x < width; x++) {
                    int byteAt = maskAt + srcRow * maskRowBytes + x / 8;
                    boolean transparent = byteAt < dib.length
                            && ((dib[byteAt] >> (7 - x % 8)) & 1) == 1;
                    int i = y * width + x;
                    pixels[i] = (transparent ? 0 : 0xFF000000)
                            | (pixels[i] & 0x00FFFFFF);
                }
            }
        }
        return Bitmap.createBitmap(pixels, width, height,
                Bitmap.Config.ARGB_8888);
    }

    /** Quadrado ICON_PX no máximo, proporção mantida e margem
     *  transparente aparada (glifo não nasce pequeno no círculo). */
    private static Bitmap normalize(Bitmap bmp) {
        if (bmp == null
                || !SiteFavicon.dimensionOk(bmp.getWidth(), bmp.getHeight())) {
            return null;
        }
        Bitmap trimmed = trimTransparent(bmp);
        if (trimmed == null) return null;
        int w = trimmed.getWidth(), h = trimmed.getHeight();
        if (w <= ICON_PX && h <= ICON_PX) return trimmed;
        float scale = Math.min((float) ICON_PX / w, (float) ICON_PX / h);
        int nw = Math.max(1, Math.round(w * scale));
        int nh = Math.max(1, Math.round(h * scale));
        return Bitmap.createScaledBitmap(trimmed, nw, nh, true);
    }

    /** Caixa do desenho (alpha > 8); null se tudo transparente. */
    private static Rect contentBounds(Bitmap bmp) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((bmp.getPixel(x, y) >>> 24) & 0xFF) > 8) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) return null;
        return new Rect(minX, minY, maxX + 1, maxY + 1);
    }

    private static Bitmap trimTransparent(Bitmap bmp) {
        Rect box = contentBounds(bmp);
        if (box == null) return null;
        if (box.left == 0 && box.top == 0
                && box.width() == bmp.getWidth()
                && box.height() == bmp.getHeight()) {
            return bmp;
        }
        return Bitmap.createBitmap(bmp, box.left, box.top,
                box.width(), box.height());
    }

    /**
     * Favicon recortado em círculo preenchendo o selo inteiro:
     * fundo opaco cobre o círculo (sem quadrado pequeno dentro),
     * glifo transparente escala pelo raio do desenho (toca o
     * círculo sem cortar). Vale também p/ cache antigo.
     */
    static Bitmap circularBitmap(Bitmap bmp, int px) {
        if (bmp == null || px <= 0) return bmp;
        Rect box = contentBounds(bmp);
        if (box == null) return bmp;
        int w = box.width(), h = box.height();
        double cx = box.left + w / 2.0, cy = box.top + h / 2.0;
        long opaque = 0;
        double maxRadius = 0;
        for (int y = box.top; y < box.bottom; y++) {
            for (int x = box.left; x < box.right; x++) {
                int alpha = (bmp.getPixel(x, y) >>> 24) & 0xFF;
                if (alpha > 200) opaque++;
                if (alpha > 8) {
                    double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                    maxRadius = Math.max(maxRadius,
                            Math.sqrt(dx * dx + dy * dy));
                }
            }
        }
        double opaqueRatio = (double) opaque / ((double) w * h);
        double scale = SiteFavicon.circleScale(px, w, h, opaqueRatio,
                maxRadius);
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
                | Paint.FILTER_BITMAP_FLAG);
        float dw = (float) (w * scale), dh = (float) (h * scale);
        RectF dest = new RectF((px - dw) / 2f, (px - dh) / 2f,
                (px + dw) / 2f, (px + dh) / 2f);
        canvas.drawBitmap(bmp, box, dest, paint);
        Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawCircle(px / 2f, px / 2f, px / 2f, mask);
        return out;
    }

    /** Favicon entregue pela própria WebView (onReceivedIcon):
     *  mesmo cache/validação do download ativo. Copia o bitmap na
     *  hora (a WebView pode reciclar o dela) e normaliza/grava
     *  fora da UI — onReceivedIcon roda na thread principal. */
    static boolean saveReceived(Context ctx, String url, Bitmap bmp) {
        String hostKey = SiteFavicon.hostKey(url);
        if (hostKey.isEmpty() || bmp == null || bmp.isRecycled()
                || !SiteFavicon.dimensionOk(bmp.getWidth(), bmp.getHeight())) {
            return false;
        }
        Bitmap copy;
        try {
            copy = bmp.copy(Bitmap.Config.ARGB_8888, false);
        } catch (Exception e) {
            return false;
        }
        if (copy == null) return false;
        Runnable work = () -> {
            Bitmap norm = normalize(copy);
            if (norm == null) return;
            if (!save(ctx, hostKey, norm)) return;
            putMemory(hostKey, norm);
            for (Runnable waiting : drainWaiting(hostKey)) {
                MAIN.post(waiting);
            }
        };
        try {
            if (ctx instanceof MainActivity) {
                ((MainActivity) ctx).ioPool.execute(work);
            } else {
                new Thread(work).start();
            }
        } catch (Exception e) {
            return false;
        }
        return true;
    }

    /**
     * Selo do site: favicon real em círculo arredondado; enquanto não
     * chega (ou se o site não tem ícone válido), a letra atual fica.
     * Ao baixar, troca no lugar sem remontar a tela.
     */
    static FrameLayout badgeView(MainActivity host, String url,
                                 String name, int sizeDp) {
        FrameLayout frame = new FrameLayout(host);
        frame.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                host.dp(sizeDp), host.dp(sizeDp)));
        String letter = name == null || name.trim().isEmpty() ? "?"
                : name.trim().substring(0, 1)
                        .toUpperCase(java.util.Locale.ROOT);
        TextView text = host.text(letter, sizeDp * 0.42f, Ui.ACCENT_TEXT, true);
        text.setGravity(Gravity.CENTER);
        text.setBackground(host.roundedBg(Ui.SELECT, sizeDp / 2));
        frame.addView(text, new FrameLayout.LayoutParams(-1, -1));
        ImageView img = new ImageView(host);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // sem padding: o favicon recortado em círculo ocupa o selo
        // inteiro; o fundo do selo só aparece na transparência
        frame.setBackground(host.roundedBg(Ui.SELECT, sizeDp / 2));
        img.setVisibility(android.view.View.GONE);
        frame.addView(img, new FrameLayout.LayoutParams(-1, -1));
        Bitmap bmp = cached(host, url);
        if (bmp != null) {
            img.setImageBitmap(circularBitmap(bmp, host.dp(sizeDp)));
            img.setVisibility(android.view.View.VISIBLE);
            text.setVisibility(android.view.View.GONE);
        } else {
            ensure(host, url, () -> {
                Bitmap got = cached(host, url);
                if (got != null && frame.isAttachedToWindow()) {
                    img.setImageBitmap(
                            circularBitmap(got, host.dp(sizeDp)));
                    img.setVisibility(android.view.View.VISIBLE);
                    text.setVisibility(android.view.View.GONE);
                }
            });
        }
        frame.setContentDescription(name);
        return frame;
    }

    /** Favicon como ícone à esquerda de um botão (seletores de site).
     *  fetch=false usa só o cache (listas longas não disparam rede). */
    static void applyToButton(MainActivity host, Button button,
                              String url, boolean fetch) {
        Bitmap bmp = cached(host, url);
        if (bmp != null) {
            setButtonIcon(host, button, bmp);
        } else if (fetch) {
            ensure(host, url, () -> {
                Bitmap got = cached(host, url);
                if (got != null && button.isAttachedToWindow()) {
                    setButtonIcon(host, button, got);
                }
            });
        }
    }

    private static void setButtonIcon(MainActivity host, Button button,
                                      Bitmap bmp) {
        int px = host.dp(24);
        BitmapDrawable d = new BitmapDrawable(host.getResources(),
                circularBitmap(bmp, px));
        d.setBounds(0, 0, px, px);
        button.setCompoundDrawables(d, null, null, null);
        button.setCompoundDrawablePadding(host.dp(10));
    }

    /** Esquece memória (restauração de backup troca os arquivos). */
    static synchronized void clearMemory() {
        MEMORY.clear();
        memoryBytes = 0;
    }
}
