package com.victor.victorcria;

import android.net.Uri;

/** Arquivos da foto de tema: foto escolhida fica pendente
 *  (theme-photo-pending.img), separada da foto do tema, então
 *  fechar o diálogo sem aplicar não troca o tema nem entra no
 *  backup. Cópia valida que é imagem antes de guardar; quem
 *  substitui a foto do tema é o botão Aplicar. Extraído da
 *  MainActivity sem mudar comportamento. */
final class ThemePhotoFiles {
    private ThemePhotoFiles() { }

    static java.io.File pendingFile(MainActivity host) {
        return new java.io.File(host.getFilesDir(), "theme-photo-pending.img");
    }

    static boolean hasPending(MainActivity host) {
        java.io.File f = pendingFile(host);
        return f.exists() && f.length() > 0;
    }

    static java.io.File sourceFile(MainActivity host) {
        return hasPending(host) ? pendingFile(host)
                : host.store.themePhotoFile();
    }

    static boolean install(MainActivity host, java.io.File tmp) {
        try {
            android.graphics.Bitmap probe = ImageUtil.decodeSampled(tmp, 256);
            if (probe == null) {
                tmp.delete();
                return false;
            }
            try { probe.recycle(); } catch (Exception ignored) { }
            // troca atômica com .old+rollback e fsync: falha no meio
            // nunca apaga a foto pendente/atual antes da nova entrar
            FileUtil.syncFile(tmp);
            FileUtil.atomicReplace(tmp, pendingFile(host));
            return true;
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
    }

    static boolean copyFromUri(MainActivity host, Uri uri) {
        java.io.File tmp = new java.io.File(host.getFilesDir(),
                "theme-photo-" + System.nanoTime() + ".tmp");
        try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
            if (in == null) return false;
            // teto + fsync na cópia: origem infinita não enche o disco
            FileUtil.copyLimitedToFile(in, tmp, FileUtil.MAX_IMAGE_BYTES, null);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return install(host, tmp);
    }

    static boolean copyFromFile(MainActivity host, java.io.File src) {
        java.io.File tmp = new java.io.File(host.getFilesDir(),
                "theme-photo-" + System.nanoTime() + ".tmp");
        try (java.io.InputStream in = new java.io.FileInputStream(src)) {
            FileUtil.copyLimitedToFile(in, tmp, FileUtil.MAX_IMAGE_BYTES, null);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return install(host, tmp);
    }

    static boolean installPending(MainActivity host) {
        if (!hasPending(host)) return true;
        try {
            // atomicReplace consome a pendente só quando a nova entra;
            // em falha a foto do tema atual volta do .old e a pendente
            // continua lá p/ tentar de novo
            java.io.File src = pendingFile(host);
            FileUtil.syncFile(src);
            FileUtil.atomicReplace(src, host.store.themePhotoFile());
            return host.store.hasThemePhoto();
        } catch (Exception e) {
            return false;
        }
    }
}
