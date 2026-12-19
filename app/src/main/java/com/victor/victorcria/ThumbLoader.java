package com.victor.victorcria;

import android.graphics.Bitmap;
import android.widget.ImageView;
import java.io.File;
import java.util.Locale;
import android.webkit.CookieManager;

/** Carregamento de miniaturas (cache, pool, dedupe). Extraído da
 *  MainActivity sem mudar comportamento. */
final class ThumbLoader {
    private final MainActivity host;
    ThumbLoader(MainActivity host) { this.host = host; }



    boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag) {
        if (host.thumbLoading.add(key)) return true;
        // outra célula já está carregando: espera o cache repetindo a
        // checagem (decode lento/fila não deixa a célula em branco)
        waitForThumb(key, imageView, expectedTag, 0);
        return false;
    }

    private void waitForThumb(String key, ImageView imageView, Object expectedTag, int attempt) {
        host.mainHandler.postDelayed(() -> {
            // saiu da tela (voltar/troca de aba): não segura a vista
            // nem continua a cadeia de espera por até 7 s
            if (!imageView.isAttachedToWindow()) return;
            if (expectedTag == null ? imageView.getTag() != null
                    : !expectedTag.equals(imageView.getTag())) return;
            Bitmap b = host.thumbCache.get(key);
            if (b != null) { imageView.setImageBitmap(b); return; }
            if (attempt < 10) waitForThumb(key, imageView, expectedTag, attempt + 1);
        }, 700L);
    }

    void loadThumbInto(final ImageView imageView, final Store.ImageItem imageItem) {
        if (imageView == null) return;
        if (imageItem == null || imageItem.id == null || host.store == null) {
            imageView.setTag(null);
            imageView.setImageBitmap(null);
            return;
        }
        imageView.setTag(imageItem.id);
        final String key = imageItem.id + ":" + host.store.imageFile(imageItem).lastModified();
        Bitmap bitmap = host.thumbCache.get(key);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageBitmap(null);
            if (!host.beginThumbLoad(key, imageView, imageItem.id)) return;
            try { host.thumbPool.execute(() -> {
                try { m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(imageItem, imageView); }
                finally { host.thumbLoading.remove(key); }
            }); } catch (RuntimeException e) { host.thumbLoading.remove(key); }
        }
    }

    void loadWebThumbInto(ImageView imageView, NetUtil.WebImage webImage, int i) {
        loadWebThumbIntoTarget(imageView, webImage, i >= 8 ? 192 : i >= MainActivity.TAB_PROFILE ? 256 : 384);
    }

    void loadWebThumbIntoTarget(final ImageView imageView, NetUtil.WebImage webImage, final int i) {
        String str = "web:" + webImage.sourceKey + ":" + i;
        imageView.setTag(str);
        Bitmap bitmap = host.thumbCache.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            return;
        }
        imageView.setImageBitmap(null);
        final String bestUrl = webImage.thumbUrl.isEmpty() ? webImage.bestUrl() : webImage.thumbUrl;
        if (bestUrl.isEmpty()) {
            return;
        }
        final String currentSocialUrl = host.currentSocialUrl();
        if (!host.beginThumbLoad(str, imageView, str)) return;
        try { host.thumbPool.execute(() -> {
            try { m108xd4e4fd8d(str, i, bestUrl, currentSocialUrl, imageView); }
            finally { host.thumbLoading.remove(str); }
        }); } catch (RuntimeException e) { host.thumbLoading.remove(str); }
    }

    void m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(final Store.ImageItem imageItem, final ImageView imageView) {
        final Bitmap loadOrCreateThumb = ImageUtil.loadOrCreateThumb(host.store.imageFile(imageItem), host.store.thumbFile(imageItem), MainActivity.THUMB_SIZE);
        if (loadOrCreateThumb == null) {
            return;
        }
        host.thumbCache.put(imageItem.id + ":" + host.store.imageFile(imageItem).lastModified(), loadOrCreateThumb);
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda153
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
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda32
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
