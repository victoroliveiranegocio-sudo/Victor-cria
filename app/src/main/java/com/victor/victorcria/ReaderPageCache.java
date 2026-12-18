package com.victor.victorcria;

import android.graphics.Bitmap;

/** Cache LRU de páginas renderizadas do leitor, com teto por bytes. */
public final class ReaderPageCache {
    private ReaderPageCache() { }

    public static Bitmap cachedPage(java.util.Map<String, Bitmap> cache, PdfUtil.Session session, int page, int width) {
        String key = System.identityHashCode(session) + ":" + page + "x" + width;
        synchronized (cache) {
            Bitmap hit = cache.get(key);
            if (hit != null) return hit;
        }
        Bitmap bmp = session.renderPage(page, width, 3072, 3000000L);
        if (bmp != null) {
            synchronized (cache) {
                cache.put(key, bmp);
                // teto por bytes (CacheLimits.PDF_BYTES), não só por contagem de páginas
                long cacheBytes = 0;
                for (Bitmap b : cache.values()) cacheBytes += b.getByteCount();
                while (cache.size() > 6 || cacheBytes > CacheLimits.PDF_BYTES) {
                    java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it = cache.entrySet().iterator();
                    if (!it.hasNext()) break;
                    cacheBytes -= it.next().getValue().getByteCount();
                    it.remove();
                }
            }
        }
        return bmp;
    }
}
