package com.victor.victorcria;

import android.graphics.BitmapFactory;
import java.io.File;
import java.util.Locale;

/** Arquivos e imagens em disco: tamanhos, limpeza de cache e
 *  reconhecimento de imagem/PDF. Extraído da MainActivity. */
public final class FileUtil {
    private FileUtil() { }

    public static long dirBytes(java.io.File dir) {
        long total = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            total += f.isDirectory() ? dirBytes(f) : f.length();
        }
        return total;
    }

    public static long deleteDirContents(java.io.File dir) {
        long freed = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            if (f.isDirectory()) {
                freed += deleteDirContents(f);
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) freed += len;
            }
        }
        return freed;
    }

    public static int imageMaxDimension(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return 0;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return Math.max(options.outWidth, options.outHeight);
    }

    public static boolean isDecodableImage(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return false;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return options.outWidth > 0 && options.outHeight > 0;
    }

    public static boolean isImageDocument(String str, String str2) {
        if (str2 != null && str2.startsWith("image/")) {
            return true;
        }
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        return lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg") || lowerCase.endsWith(".png") || lowerCase.endsWith(".webp") || lowerCase.endsWith(".gif") || lowerCase.endsWith(".heic") || lowerCase.endsWith(".heif") || lowerCase.endsWith(".bmp");
    }

    public static String stripPdfExtension(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "Sem título";
        }
        String trim = str.trim();
        if (trim.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            trim = trim.substring(0, trim.length() - 4).trim();
        }
        return trim.isEmpty() ? "Sem título" : trim;
    }
}
