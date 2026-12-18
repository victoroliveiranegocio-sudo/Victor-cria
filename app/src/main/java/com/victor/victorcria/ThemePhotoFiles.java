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
            java.io.File dest = pendingFile(host);
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                try (java.io.InputStream in = new java.io.FileInputStream(tmp);
                     java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                    byte[] buf = new byte[65536]; int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                }
                tmp.delete();
            }
            return true;
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
    }

    static boolean copyFromUri(MainActivity host, Uri uri) {
        java.io.File tmp = new java.io.File(host.getFilesDir(), "theme-photo.tmp");
        try (java.io.InputStream in = host.getContentResolver().openInputStream(uri);
             java.io.OutputStream out = new java.io.FileOutputStream(tmp)) {
            if (in == null) return false;
            byte[] buf = new byte[65536]; int r;
            while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return install(host, tmp);
    }

    static boolean copyFromFile(MainActivity host, java.io.File src) {
        java.io.File tmp = new java.io.File(host.getFilesDir(), "theme-photo.tmp");
        try (java.io.InputStream in = new java.io.FileInputStream(src);
             java.io.OutputStream out = new java.io.FileOutputStream(tmp)) {
            byte[] buf = new byte[65536]; int r;
            while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return install(host, tmp);
    }

    static boolean installPending(MainActivity host) {
        if (!hasPending(host)) return true;
        try {
            java.io.File src = pendingFile(host);
            java.io.File dest = host.store.themePhotoFile();
            if (dest.exists()) dest.delete();
            if (src.renameTo(dest)) return true;
            try (java.io.InputStream in = new java.io.FileInputStream(src);
                 java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                byte[] buf = new byte[65536]; int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            }
            src.delete();
            return dest.exists() && dest.length() > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
