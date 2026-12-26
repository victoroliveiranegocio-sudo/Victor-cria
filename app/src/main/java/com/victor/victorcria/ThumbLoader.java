package com.victor.victorcria;

import android.graphics.Bitmap;
import android.widget.ImageView;
import java.io.File;
import android.webkit.CookieManager;

/** Carregamento de miniaturas (cache, pool, dedupe). Extraído da
 *  MainActivity sem mudar comportamento.
 *
 *  Dedupe com entrega garantida: quem pede uma miniatura que já está
 *  carregando (ex.: a 1ª imagem da pasta, cuja carga começou na capa
 *  da lista de Pastas) entra num registro de espera e recebe o bitmap
 *  no instante em que a carga termina — sem depender de polling com
 *  prazo, de a vista estar anexada num instante específico nem de a
 *  célula dona da carga ainda existir. A versão anterior esperava
 *  checando o cache a cada 700 ms e desistia: se a fila do pool
 *  demorava ou a vista estava fora da janela numa checagem, a célula
 *  ficava negra para sempre (só rebind ao rolar e voltar resolvia).
 *  Se a carga falhar (bitmap nulo), quem esperava tenta uma vez como
 *  dono da carga, em vez de ficar em branco. */
final class ThumbLoader {
    private final MainActivity host;
    ThumbLoader(MainActivity host) { this.host = host; }

    private static final class Waiter {
        final java.lang.ref.WeakReference<ImageView> view;
        final Object tag;
        final Runnable retry;
        final Runnable onDelivered;
        Waiter(ImageView v, Object tag, Runnable retry, Runnable onDelivered) {
            this.view = new java.lang.ref.WeakReference<>(v);
            this.tag = tag;
            this.retry = retry;
            this.onDelivered = onDelivered;
        }
    }

    /** Espera por chave, sob a mesma trava do conjunto de cargas. */
    private final java.util.Map<String, java.util.List<Waiter>> waiters =
            new java.util.HashMap<>();

    /** id -> chave conhecida (com mtime): bind de grade rolando não
     *  faz stat no arquivo a cada célula se o bitmap já está em
     *  cache; o mtime só é relido quando o cache não tem a imagem
     *  (primeira vez ou despejo), que é quando ele importa. */
    private final java.util.Map<String, String> knownKeys =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static void setBitmapIfChanged(ImageView view, Bitmap bmp) {
        android.graphics.drawable.Drawable d = view.getDrawable();
        if (d instanceof android.graphics.drawable.BitmapDrawable
                && ((android.graphics.drawable.BitmapDrawable) d)
                        .getBitmap() == bmp) {
            return; // mesmo bitmap: sem invalidate à toa na rolagem
        }
        if (bmp == null && d == null) return;
        view.setImageBitmap(bmp);
    }

    boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag) {
        return beginThumbLoad(key, imageView, expectedTag, null, null);
    }

    boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag,
            Runnable retry, Runnable onDelivered) {
        synchronized (waiters) {
            Bitmap cached = host.thumbCache.get(key);
            if (cached != null) {
                // terminou entre a checagem do chamador e aqui:
                // entrega já, sem nova carga nem espera
                deliver(imageView, expectedTag, cached, onDelivered);
                return false;
            }
            if (host.thumbLoading.add(key)) return true;
            java.util.List<Waiter> list = waiters.get(key);
            if (list == null) {
                list = new java.util.ArrayList<>();
                waiters.put(key, list);
            }
            for (int i = list.size() - 1; i >= 0; i--) {
                Waiter old = list.get(i);
                if (old.view.get() == imageView
                        && (expectedTag == null ? old.tag == null
                                : expectedTag.equals(old.tag))) {
                    list.remove(i);
                }
            }
            list.add(new Waiter(imageView, expectedTag, retry, onDelivered));
            return false;
        }
    }

    /** Aquecimento sem vista: true = quem chamou e dono da
     *  carga e deve chamar finishThumbLoad; ja em cache ou
     *  ja carregando devolve false (a entrega as celulas
     *  esperando acontece no finish de quem carrega). */
    boolean beginWarmLoad(String key) {
        synchronized (waiters) {
            if (host.thumbCache.get(key) != null) return false;
            return host.thumbLoading.add(key);
        }
    }

    /** Fim de uma carga (sucesso ou falha): libera a chave e entrega
     *  o resultado a TODAS as células que esperavam por ela. */
    void finishThumbLoad(String key) {
        java.util.List<Waiter> list;
        synchronized (waiters) {
            host.thumbLoading.remove(key);
            list = waiters.remove(key);
        }
        if (list == null || list.isEmpty()) return;
        Bitmap cached = host.thumbCache.get(key);
        for (Waiter w : list) {
            ImageView v = w.view.get();
            if (v == null) continue;
            if (cached != null) {
                deliver(v, w.tag, cached, w.onDelivered);
            } else if (w.retry != null) {
                // carga falhou: quem esperava assume uma tentativa,
                // só se a célula ainda mostra o mesmo item
                host.mainHandler.post(() -> {
                    if (w.tag == null ? v.getTag() == null
                            : w.tag.equals(v.getTag())) {
                        w.retry.run();
                    }
                });
            }
        }
    }

    private void deliver(ImageView imageView, Object expectedTag,
            Bitmap bitmap, Runnable onDelivered) {
        host.mainHandler.post(() -> {
            if (expectedTag == null ? imageView.getTag() != null
                    : !expectedTag.equals(imageView.getTag())) return;
            setBitmapIfChanged(imageView, bitmap);
            if (onDelivered != null) onDelivered.run();
        });
    }

    /** Invalidaçao unica pos-edicao externa (Lightroom): sai a
     *  chave conhecida, todas as chaves id:* do cache e a thumb
     *  em disco — a proxima carga regenera da fonte atual. */
    void invalidateImage(Store.ImageItem imageItem) {
        if (imageItem == null || imageItem.id == null) return;
        knownKeys.remove(imageItem.id);
        host.thumbCache.remove(imageItem.id);
        for (String key : new java.util.ArrayList<>(
                host.thumbCache.snapshot().keySet())) {
            if (key.startsWith(imageItem.id + ":")) {
                host.thumbCache.remove(key);
            }
        }
        try {
            if (host.store != null) {
                host.store.thumbFile(imageItem).delete();
            }
        } catch (Exception ignored) { }
    }

    /** Capas de livro: remove todas as versoes book:id*. */
    void invalidateBook(String bookId) {
        if (bookId == null) return;
        host.thumbCache.remove("book:" + bookId);
        for (String key : new java.util.ArrayList<>(
                host.thumbCache.snapshot().keySet())) {
            if (key.startsWith("book:" + bookId + ":")) {
                host.thumbCache.remove(key);
            }
        }
    }

    /** Alguem ainda quer esta miniatura? Celula reciclada na
     *  rolagem rapida nao paga decode/download obsoleto. */
    private boolean stillWanted(String key, ImageView owner,
                                Object tag) {
        if (owner != null && (tag == null ? owner.getTag() == null
                : tag.equals(owner.getTag()))) return true;
        synchronized (waiters) {
            java.util.List<Waiter> list = waiters.get(key);
            if (list == null) return false;
            for (Waiter w : list) {
                ImageView v = w.view.get();
                if (v != null && (w.tag == null ? v.getTag() == null
                        : w.tag.equals(v.getTag()))) return true;
            }
        }
        return false;
    }

    /** Prefetch baixa prioridade das proximas miniaturas. */
    void prefetchImage(Store.ImageItem item) {
        if (item == null || item.id == null || host.store == null) return;
        String known = knownKeys.get(item.id);
        if (known != null && host.thumbCache.get(known) != null) return;
        java.io.File source = host.store.imageFile(item);
        final String key = BoardView.thumbKey(item.id,
                source.lastModified(), source.length());
        knownKeys.put(item.id, key);
        if (!beginWarmLoad(key)) return;
        try {
            host.thumbPool.executeLow(() -> {
                try {
                    Bitmap bmp = ImageUtil.loadOrCreateThumb(
                            host.store.imageFile(item),
                            host.store.thumbFile(item),
                            MainActivity.THUMB_SIZE);
                    if (bmp != null) host.thumbCache.put(key, bmp);
                } finally { finishThumbLoad(key); }
            });
        } catch (RuntimeException e) { finishThumbLoad(key); }
    }

    void loadThumbInto(final ImageView imageView, final Store.ImageItem imageItem) {
        loadThumbInto(imageView, imageItem, true);
    }

    private void loadThumbInto(final ImageView imageView,
            final Store.ImageItem imageItem, boolean mayRetry) {
        if (imageView == null) return;
        if (imageItem == null || imageItem.id == null || host.store == null) {
            imageView.setTag(null);
            imageView.setImageBitmap(null);
            return;
        }
        imageView.setTag(imageItem.id);
        String known = knownKeys.get(imageItem.id);
        Bitmap bitmap = known == null ? null : host.thumbCache.get(known);
        final String key;
        if (bitmap != null) {
            key = known;
        } else {
            java.io.File source = host.store.imageFile(imageItem);
            key = BoardView.thumbKey(imageItem.id,
                    source.lastModified(), source.length());
            if (knownKeys.size() > 4000) knownKeys.clear();
            knownKeys.put(imageItem.id, key);
            bitmap = host.thumbCache.get(key);
        }
        if (bitmap != null) {
            setBitmapIfChanged(imageView, bitmap);
        } else {
            setBitmapIfChanged(imageView, null);
            Runnable retry = mayRetry
                    ? () -> loadThumbInto(imageView, imageItem, false) : null;
            if (!beginThumbLoad(key, imageView, imageItem.id, retry, null)) return;
            try { host.thumbPool.execute(() -> {
                try {
                    if (stillWanted(key, imageView, imageItem.id)) {
                        m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(imageItem, imageView, key);
                    }
                }
                finally { finishThumbLoad(key); }
            }); } catch (RuntimeException e) { finishThumbLoad(key); }
        }
    }

    /** Feed de imagens grandes: decodifica a fonte em tamanho
     *  de feed (a miniatura de 512 da grade ficaria mole em
     *  largura total), com chave própria no mesmo cache LRU e
     *  a mesma espera/entrega da grade. Não grava thumb em
     *  disco nem toca na miniatura da grade. */
    void loadFeedInto(final ImageView imageView,
            final Store.ImageItem imageItem) {
        if (imageView == null) return;
        if (imageItem == null || imageItem.id == null
                || host.store == null) {
            imageView.setTag(null);
            imageView.setImageBitmap(null);
            return;
        }
        java.io.File source = host.store.imageFile(imageItem);
        final String key = imageItem.id + ":feed:"
                + source.lastModified() + ":" + source.length();
        imageView.setTag(key);
        Bitmap bitmap = host.thumbCache.get(key);
        if (bitmap != null) {
            setBitmapIfChanged(imageView, bitmap);
            return;
        }
        // enquanto o tamanho de feed não chega, a miniatura da
        // grade segura o lugar sem piscar vazio
        String known = knownKeys.get(imageItem.id);
        Bitmap small = known == null ? null
                : host.thumbCache.get(known);
        setBitmapIfChanged(imageView, small);
        if (!beginThumbLoad(key, imageView, key, null, null)) return;
        try { host.thumbPool.execute(() -> {
            try {
                if (stillWanted(key, imageView, key)) {
                    Bitmap big = ImageUtil.decodeSampled(
                            host.store.imageFile(imageItem), 1080);
                    if (big != null) {
                        host.thumbCache.put(key, big);
                        host.mainHandler.post(() -> {
                            if (key.equals(imageView.getTag())) {
                                setBitmapIfChanged(imageView, big);
                            }
                        });
                    }
                }
            } finally { finishThumbLoad(key); }
        }); } catch (RuntimeException e) { finishThumbLoad(key); }
    }

    void loadWebThumbInto(ImageView imageView, NetUtil.WebImage webImage, int i) {
        loadWebThumbIntoTarget(imageView, webImage, i >= 8 ? 192 : i >= MainActivity.TAB_PROFILE ? 256 : 384);
    }

    void loadWebThumbIntoTarget(final ImageView imageView, NetUtil.WebImage webImage, final int i) {
        loadWebThumbIntoTarget(imageView, webImage, i, true);
    }

    private void loadWebThumbIntoTarget(final ImageView imageView,
            NetUtil.WebImage webImage, final int i, boolean mayRetry) {
        String str = "web:" + webImage.sourceKey + ":" + i;
        imageView.setTag(str);
        Bitmap bitmap = host.thumbCache.get(str);
        if (bitmap != null) {
            setBitmapIfChanged(imageView, bitmap);
            return;
        }
        setBitmapIfChanged(imageView, null);
        final String bestUrl = webImage.thumbUrl.isEmpty() ? webImage.bestUrl() : webImage.thumbUrl;
        if (bestUrl.isEmpty()) {
            return;
        }
        final String currentSocialUrl = host.currentSocialUrl();
        Runnable retry = mayRetry
                ? () -> loadWebThumbIntoTarget(imageView, webImage, i, false) : null;
        if (!beginThumbLoad(str, imageView, str, retry, null)) return;
        try { host.thumbPool.execute(() -> {
            try {
                if (stillWanted(str, imageView, str)) {
                    m108xd4e4fd8d(str, i, bestUrl, currentSocialUrl, imageView);
                }
            }
            finally { finishThumbLoad(str); }
        }); } catch (RuntimeException e) { finishThumbLoad(str); }
    }

    void m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(final Store.ImageItem imageItem, final ImageView imageView, final String key) {
        final Bitmap loadOrCreateThumb = ImageUtil.loadOrCreateThumb(host.store.imageFile(imageItem), host.store.thumbFile(imageItem), MainActivity.THUMB_SIZE);
        if (loadOrCreateThumb == null) {
            return;
        }
        java.io.File source = host.store.imageFile(imageItem);
        if (!key.equals(BoardView.thumbKey(imageItem.id,
                source.lastModified(), source.length()))) {
            // fonte mudou durante a carga: nao cacheia o velho
            if (host.thumbCache.get(key) != loadOrCreateThumb) {
                loadOrCreateThumb.recycle();
            }
            knownKeys.remove(imageItem.id);
            return;
        }
        host.thumbCache.put(key, loadOrCreateThumb);
        knownKeys.put(imageItem.id, key);
        host.runOnUiThread(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadThumbInto$33(imageItem, imageView, loadOrCreateThumb);
            }
        });
    }

    void m108xd4e4fd8d(final String str, int i, String str2, String str3, final ImageView imageView) {
        String str4 = null;
        File file = new File(host.getCacheDir(), "web-thumbs");
        file.mkdirs();
        // nome com SHA-256 truncado (128 bits): hashCode de 32 bits
        // colidia thumbs de imagens diferentes; cache antigo com o nome
        // velho é só abandonado (é cache, regenera sozinho)
        File file2 = new File(file, webThumbName(str));
        Bitmap decodeSampled = (!file2.exists() || file2.length() <= 0) ? null : ImageUtil.decodeSampled(file2, i);
        if (decodeSampled == null && file2.exists()) file2.delete(); // cache truncado/corrompido
        if (decodeSampled == null && host.isOnline()) {
            try {
                str4 = CookieManager.getInstance().getCookie(str2);
            } catch (Exception unused) {
                str4 = null;
            }
            // baixa para temporário e só renomeia se decodificar: kill ou
            // rede cortada no meio não deixa thumb parcial definitivo
            File tmp = new File(file, file2.getName() + ".tmp-"
                    + Thread.currentThread().getId());
            try {
                NetUtil.downloadToFile(str2, tmp, null, str4, str3);
                decodeSampled = ImageUtil.decodeSampled(tmp, i);
                if (decodeSampled == null || !tmp.renameTo(file2)) {
                    tmp.delete();
                    if (decodeSampled == null) file2.delete();
                }
            } catch (Exception unused2) {
                tmp.delete();
            }
        }
        if (decodeSampled == null) {
            return;
        }
        host.thumbCache.put(str, decodeSampled);
        final Bitmap fDecode2 = decodeSampled;
        host.runOnUiThread(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadWebThumbIntoTarget$254(str, imageView, fDecode2);
            }
        });
    }

    private static String webThumbName(String key) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(36);
            for (int i = 0; i < 16; i++) {
                sb.append(Character.forDigit((digest[i] >> 4) & 0xF, 16));
                sb.append(Character.forDigit(digest[i] & 0xF, 16));
            }
            return sb.append(".jpg").toString();
        } catch (Exception e) {
            return Integer.toHexString(key.hashCode()) + ".jpg";
        }
    }
}
