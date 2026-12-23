package com.victor.victorcria;

import android.graphics.Bitmap;

/** Cache LRU de páginas renderizadas do leitor, com teto por bytes.
 *  Guarda dois tipos no MESMO teto (CacheLimits.PDF_BYTES): as
 *  páginas base da faixa (chave "p:") e os recortes de detalhe do
 *  zoom (chave "d:"). Detalhe nunca despeja a página base vizinha
 *  por contagem — só o teto de bytes manda, e o despejo prefere
 *  recorte velho a página base. */
public final class ReaderPageCache {
    private ReaderPageCache() { }

    /** Teto de pixels de um recorte de detalhe (~2,6 MP: em RGB_565
     *  são ~5 MB, dois recortes cabem no teto junto da faixa). */
    static final long DETAIL_MAX_PIXELS = 2600000L;

    /** Zoom a partir do qual o recorte nítido entra (abaixo disso a
     *  página base já tem pixel de sobra para a tela). */
    static final float DETAIL_MIN_ZOOM = 1.35f;

    public static Bitmap cachedPage(java.util.Map<String, Bitmap> cache, PdfUtil.Session session, int page, int width) {
        String key = "p:" + System.identityHashCode(session) + ":" + page + "x" + width;
        synchronized (cache) {
            Bitmap hit = cache.get(key);
            if (hit != null) return hit;
        }
        // render sob a trava da sessão com re-checagem: pré-render e
        // avanço pedindo a mesma página ao mesmo tempo não renderizam
        // duas vezes (a segunda espera e pega do cache)
        synchronized (session) {
            synchronized (cache) {
                Bitmap hit = cache.get(key);
                if (hit != null) return hit;
            }
            Bitmap rendered = session.renderPage(page, width, 3072, 3000000L);
            if (rendered == null) {
                rendered = session.renderPage(page, Math.max(320, width / 2),
                        2048, 1200000L);
            }
            Bitmap bmp = to565(rendered);
            if (session.isClosed()) {
                // fechou durante o render: nao repovoa o cache
                // limpo nem entrega pagina de sessao morta
                if (bmp != null) bmp.recycle();
                return null;
            }
            if (bmp != null) put(cache, key, bmp);
            return bmp;
        }
    }

    /** Recorte nítido da região visível de uma página com zoom.
     *  {@code region} vem quantizada (ver quantizeRegion) para
     *  passeios pequenos reusarem o mesmo recorte. */
    static Bitmap cachedDetail(java.util.Map<String, Bitmap> cache,
            PdfUtil.Session session, int page, int baseWidth,
            float regionX, float regionY, float regionW, float regionH,
            float bitmapPerBasePx) {
        String key = "d:" + System.identityHashCode(session) + ":" + page
                + "x" + baseWidth + "@" + Math.round(regionX) + ","
                + Math.round(regionY) + "," + Math.round(regionW) + "x"
                + Math.round(regionH) + "s"
                + Math.round(bitmapPerBasePx * 100f);
        synchronized (cache) {
            Bitmap hit = cache.get(key);
            if (hit != null) return hit;
        }
        synchronized (session) {
            synchronized (cache) {
                Bitmap hit = cache.get(key);
                if (hit != null) return hit;
            }
            Bitmap rendered = session.renderRegion(page, baseWidth,
                    regionX, regionY, regionW, regionH,
                    bitmapPerBasePx, DETAIL_MAX_PIXELS);
            Bitmap bmp = to565(rendered);
            if (session.isClosed()) {
                if (bmp != null) bmp.recycle();
                return null;
            }
            if (bmp != null) put(cache, key, bmp);
            return bmp;
        }
    }

    // PdfRenderer exige ARGB_8888 para renderizar, mas guardar em
    // RGB_565 corta a memória/textura pela metade
    private static Bitmap to565(Bitmap rendered) {
        if (rendered != null && rendered.getConfig() != Bitmap.Config.RGB_565) {
            Bitmap half = rendered.copy(Bitmap.Config.RGB_565, false);
            if (half != null) {
                rendered.recycle();
                return half;
            }
        }
        return rendered;
    }

    private static void put(java.util.Map<String, Bitmap> cache,
            String key, Bitmap bmp) {
        synchronized (cache) {
            cache.put(key, bmp);
            long cacheBytes = 0;
            int baseCount = 0;
            int detailCount = 0;
            for (java.util.Map.Entry<String, Bitmap> e : cache.entrySet()) {
                cacheBytes += e.getValue().getByteCount();
                if (e.getKey().startsWith("d:")) detailCount++;
                else baseCount++;
            }
            // teto por bytes (CacheLimits.PDF_BYTES) + contagens
            // separadas: 9 páginas base (faixa de 5 + pré-render) e
            // 3 recortes; despeja recorte velho antes de página base
            while (baseCount > 15 || detailCount > 3
                    || cacheBytes > CacheLimits.PDF_BYTES) {
                String victim = null;
                for (String k : cache.keySet()) {
                    if (k.equals(key)) continue;
                    if (k.startsWith("d:")) { victim = k; break; }
                    if (victim == null) victim = k;
                }
                if (victim == null) break;
                Bitmap removed = cache.remove(victim);
                if (removed == null) break;
                cacheBytes -= removed.getByteCount();
                if (victim.startsWith("d:")) detailCount--;
                else baseCount--;
            }
        }
    }

    /** Escala do recorte em degraus de ~1,41x: pinçar um pouco mais
     *  não re-renderiza; só troca de degrau quando o zoom passa do
     *  próximo. Devolve bitmap px por px da página base. */
    static float detailScale(float currentScale, float zoomFactor) {
        if (!(currentScale > 0f) || !(zoomFactor > 0f)) return 0f;
        // nitidez alvo: 1 px de bitmap por px de tela, com folga de
        // 15% para o recorte continuar nítido ao pinçar um pouco
        float wanted = currentScale * 1.15f;
        float step = 0.25f;
        while (step < wanted && step < 8f) step *= 1.41421356f;
        return Math.min(step, 8f);
    }

    /** Quantiza o recorte numa grade de 96 px da página base e
     *  expande 30% de margem: passear dentro da margem reusa o
     *  recorte; sair dela pede outro. Devolve {x, y, w, h} preso
     *  aos limites da página. */
    static float[] quantizeRegion(float x, float y, float w, float h,
            float pageW, float pageH) {
        float marginX = w * 0.30f;
        float marginY = h * 0.30f;
        float grid = 96f;
        float x0 = (float) Math.floor((x - marginX) / grid) * grid;
        float y0 = (float) Math.floor((y - marginY) / grid) * grid;
        float x1 = (float) Math.ceil((x + w + marginX) / grid) * grid;
        float y1 = (float) Math.ceil((y + h + marginY) / grid) * grid;
        x0 = Math.max(0f, x0);
        y0 = Math.max(0f, y0);
        x1 = Math.min(pageW, x1);
        y1 = Math.min(pageH, y1);
        if (x1 - x0 < 1f) x1 = Math.min(pageW, x0 + 1f);
        if (y1 - y0 < 1f) y1 = Math.min(pageH, y0 + 1f);
        return new float[]{x0, y0, x1 - x0, y1 - y0};
    }

    /** true se o recorte guardado cobre a região visível com
     *  nitidez suficiente para a escala atual (não precisa outro). */
    static boolean detailCovers(float[] region, float regionScale,
            float x, float y, float w, float h, float currentScale) {
        if (region == null || region.length < 4) return false;
        if (regionScale < currentScale * 0.92f) return false;
        return x >= region[0] - 1f && y >= region[1] - 1f
                && x + w <= region[0] + region[2] + 1f
                && y + h <= region[1] + region[3] + 1f;
    }
}
