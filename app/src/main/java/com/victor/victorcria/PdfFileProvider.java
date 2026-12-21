package com.victor.victorcria;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/** Entrega o PDF guardado no app para o leitor nativo do aparelho
 *  (sem androidx/FileProvider: provedor mínimo, só leitura). */
public final class PdfFileProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException();
        }
        String dir = uri.getPathSegments().size() > 1
                && "img".equals(uri.getPathSegments().get(0))
                ? "images" : "books";
        File file = new File(new File(getContext().getFilesDir(), dir), name);
        if (!file.isFile()) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file,
                ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name != null && (name.endsWith(".jpg") || name.endsWith(".jpeg")))
            return "image/jpeg";
        if (name != null && name.endsWith(".png")) return "image/png";
        if (name != null && name.endsWith(".webp")) return "image/webp";
        if (name != null && name.endsWith(".gif")) return "image/gif";
        return "application/pdf";
    }
    @Override public Cursor query(Uri uri, String[] p, String s,
            String[] a, String o) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s,
            String[] a) { return 0; }
}
