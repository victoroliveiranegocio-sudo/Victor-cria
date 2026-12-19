package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

    private static final Map<String, Bitmap> MEMORY = new HashMap<>();
    private static final Set<String> IN_FLIGHT = new HashSet<>();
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
        try {
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null
                    && SiteFavicon.dimensionOk(bmp.getWidth(), bmp.getHeight())) {
                MEMORY.put(host, bmp);
                return bmp;
            }
        } catch (Exception ignored) { }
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
            if (IN_FLIGHT.contains(hostKey)) return;
            // falha recente não vira martelada a cada render
            File fail = new File(dir(host), hostKey + ".fail");
            if (fail.isFile()
                    && System.currentTimeMillis() - fail.lastModified()
                            < RETRY_AFTER_MS) {
                return;
            }
            IN_FLIGHT.add(hostKey);
        }
        host.ioPool.execute(() -> {
            Bitmap bmp = null;
            try {
                bmp = fetchIcon(url);
            } catch (Exception ignored) { }
            synchronized (SiteFavicons.class) {
                IN_FLIGHT.remove(hostKey);
            }
            if (bmp == null) {
                markFailed(host, hostKey);
                return;
            }
            if (save(host, hostKey, bmp)) {
                synchronized (SiteFavicons.class) {
                    MEMORY.put(hostKey, bmp);
                }
                if (onReady != null) MAIN.post(onReady);
            }
        });
    }

    private static void markFailed(Context ctx, String hostKey) {
        try {
            File d = dir(ctx);
            d.mkdirs();
            File fail = new File(d, hostKey + ".fail");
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
            File tmp = new File(d, hostKey + ".png.tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    tmp.delete();
                    return false;
                }
                out.flush();
                out.getFD().sync();
            }
            File dest = cacheFile(ctx, hostKey);
            if (dest.exists() && !dest.delete()) {
                tmp.delete();
                return false;
            }
            if (!tmp.renameTo(dest)) {
                tmp.delete();
                return false;
            }
            new File(d, hostKey + ".fail").delete();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Busca candidatos na página e nos caminhos padrão, nessa ordem. */
    private static Bitmap fetchIcon(String siteUrl) {
        List<String> candidates = new ArrayList<>();
        String home = SiteFavicon.homeUrl(siteUrl);
        if (!home.isEmpty() && !AdBlock.shouldBlock(home, false)) {
            byte[] html = download(home, SiteFavicon.MAX_HTML_BYTES,
                    "text/html,*/*");
            if (html != null) {
                candidates.addAll(SiteFavicon.parseIconLinks(
                        new String(html, StandardCharsets.UTF_8), home));
            }
        }
        for (String c : SiteFavicon.defaultCandidates(siteUrl)) {
            if (!candidates.contains(c)) candidates.add(c);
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

    /** Quadrado ICON_PX no máximo, proporção mantida. */
    private static Bitmap normalize(Bitmap bmp) {
        if (bmp == null
                || !SiteFavicon.dimensionOk(bmp.getWidth(), bmp.getHeight())) {
            return null;
        }
        int w = bmp.getWidth(), h = bmp.getHeight();
        if (w <= ICON_PX && h <= ICON_PX) return bmp;
        float scale = Math.min((float) ICON_PX / w, (float) ICON_PX / h);
        int nw = Math.max(1, Math.round(w * scale));
        int nh = Math.max(1, Math.round(h * scale));
        return Bitmap.createScaledBitmap(bmp, nw, nh, true);
    }

    /** Favicon entregue pela própria WebView (onReceivedIcon):
     *  mesmo cache/validação do download ativo. */
    static boolean saveReceived(Context ctx, String url, Bitmap bmp) {
        String hostKey = SiteFavicon.hostKey(url);
        if (hostKey.isEmpty() || bmp == null) return false;
        Bitmap norm = normalize(bmp);
        if (norm == null) return false;
        if (!save(ctx, hostKey, norm)) return false;
        synchronized (SiteFavicons.class) {
            MEMORY.put(hostKey, norm);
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
        int pad = host.dp(Math.max(3, sizeDp / 8));
        img.setPadding(pad, pad, pad, pad);
        img.setBackground(host.roundedBg(Ui.SELECT, sizeDp / 2));
        img.setVisibility(android.view.View.GONE);
        frame.addView(img, new FrameLayout.LayoutParams(-1, -1));
        Bitmap bmp = cached(host, url);
        if (bmp != null) {
            img.setImageBitmap(bmp);
            img.setVisibility(android.view.View.VISIBLE);
            text.setVisibility(android.view.View.GONE);
        } else {
            ensure(host, url, () -> {
                Bitmap got = cached(host, url);
                if (got != null && frame.isAttachedToWindow()) {
                    img.setImageBitmap(got);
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
        BitmapDrawable d = new BitmapDrawable(host.getResources(), bmp);
        int px = host.dp(24);
        d.setBounds(0, 0, px, px);
        button.setCompoundDrawables(d, null, null, null);
        button.setCompoundDrawablePadding(host.dp(10));
    }

    /** Esquece memória (restauração de backup troca os arquivos). */
    static synchronized void clearMemory() {
        MEMORY.clear();
    }
}
