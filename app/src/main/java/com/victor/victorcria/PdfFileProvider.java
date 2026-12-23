package com.victor.victorcria;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.OpenableColumns;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/** Entrega PDF/foto guardados no app para o leitor/editor do
 *  aparelho (sem androidx/FileProvider: provedor mínimo; o modo
 *  de abertura pedido é honrado, ex.: editor gravando de volta). */
public final class PdfFileProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException();
        }
        boolean image = uri.getPathSegments().size() > 1
                && "img".equals(uri.getPathSegments().get(0));
        File base = new File(getContext().getFilesDir(),
                image ? "images" : "books");
        File file = new File(base, name);
        try {
            // contencao canonica: symlink/nome esperto nao sai
            // da pasta servida
            if (!file.getCanonicalPath().startsWith(
                    base.getCanonicalPath() + File.separator)) {
                throw new FileNotFoundException();
            }
        } catch (java.io.IOException e) {
            throw new FileNotFoundException();
        }
        if (!file.isFile()) throw new FileNotFoundException();
        int parsed;
        try {
            parsed = ParcelFileDescriptor.parseMode(
                    mode == null ? "r" : mode);
        } catch (IllegalArgumentException e) {
            parsed = ParcelFileDescriptor.MODE_READ_ONLY;
        }
        // livro e somente leitura sempre: quem recebeu a URI
        // para ler nao pode truncar/gravar o arquivo do app.
        // Foto mantem escrita (editor externo grava de volta).
        if (!image) parsed = ParcelFileDescriptor.MODE_READ_ONLY;
        return ParcelFileDescriptor.open(file, parsed);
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
    /** Nome e tamanho na hora, sem ler o arquivo: sem isso o
     *  leitor do aparelho nao sabe o tamanho do PDF pesado e
     *  copia o conteudo inteiro antes de abrir. Com SIZE ele
     *  abre direto pelo descritor, como fora do app. */
    @Override public Cursor query(Uri uri, String[] p, String s,
            String[] a, String o) {
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) {
            return null;
        }
        String dir = uri.getPathSegments().size() > 1
                && "img".equals(uri.getPathSegments().get(0))
                ? "images" : "books";
        File file = new File(new File(getContext().getFilesDir(), dir), name);
        if (!file.isFile()) return null;
        MatrixCursor cursor = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        cursor.addRow(new Object[]{name, file.length()});
        return cursor;
    }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s,
            String[] a) { return 0; }
}
