package com.victor.victorcria;

import android.content.ContentUris;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pasta própria do app em Download/VICTOR CRIA (acessível pelo
 * gerenciador de arquivos e sobrevivente à desinstalação).
 * Android/obb não serve: é expansão de jogo, sem acesso do
 * usuário. Estrutura:
 *   entrada/fontes  — .ttf/.otf/.zip que o app lê e instala
 *   entrada/icones  — .zip/.vcicones/.svg/.png idem
 *   dados           — backup (paletas, configurações, links de
 *                     sites salvos, perfil) fica na raiz da pasta
 * Arquivo processado ganha o prefixo "instalado-" para não ser
 * lido de novo; o original continua na pasta, nada é apagado.
 */
final class AppFolder {
    private AppFolder() { }

    private static final String ROOT = "Download/VICTOR CRIA";
    private static final String[] SUBS = {
            "entrada/fontes", "entrada/icones", "dados"};

    private static String rel(String sub) {
        return ROOT + (sub.isEmpty() ? "" : "/" + sub);
    }

    /** Cria as subpastas (com LEIA-ME) e devolve o caminho. */
    static String ensure(MainActivity host) throws Exception {
        if (Build.VERSION.SDK_INT < 29) {
            File root = new File(Environment
                    .getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS),
                    "VICTOR CRIA");
            for (String sub : SUBS) new File(root, sub).mkdirs();
            return root.getAbsolutePath();
        }
        for (String sub : SUBS) {
            writeTextIfAbsent(host, sub, "LEIA-ME.txt",
                    "Pasta do VICTOR CRIA.\n"
                            + "entrada/fontes: jogue .ttf/.otf/.zip de "
                            + "fonte aqui (pode descompactar o ZIP "
                            + "aqui dentro) e toque em \"Ler pasta de "
                            + "entrada\" na aba Backup — o app instala "
                            + "sozinho.\n"
                            + "entrada/icones: idem para .zip/.vcicones/"
                            + ".svg/.png de ícones.\n"
                            + "dados: backup com paletas, configurações "
                            + "e links salvos (botão na aba Backup).\n"
                            + "Arquivo já lido ganha o prefixo "
                            + "\"instalado-\" e não é lido de novo.\n");
        }
        return ROOT;
    }

    private static void writeTextIfAbsent(MainActivity host, String sub,
                                          String name, String text) {
        try {
            if (find(host, sub, name) != null) return;
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, rel(sub));
            Uri uri = host.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return;
            try (OutputStream out = host.getContentResolver()
                    .openOutputStream(uri)) {
                if (out == null) {
                    // não deixa LEIA-ME vazio bloqueando a próxima tentativa
                    host.getContentResolver().delete(uri, null, null);
                    return;
                }
                out.write(text.getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        } catch (Exception ignored) { }
    }

    private static Uri find(MainActivity host, String sub, String name) {
        try (Cursor c = host.getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.MediaColumns._ID},
                MediaStore.MediaColumns.DISPLAY_NAME + "=? AND "
                        + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                new String[]{name, rel(sub) + "/"}, null)) {
            if (c != null && c.moveToFirst()) {
                return ContentUris.withAppendedId(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        c.getLong(0));
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static final class Entry {
        Uri uri;
        String name;
        String sub;
    }

    private static List<Entry> listEntrada(MainActivity host) {
        List<Entry> out = new ArrayList<>();
        if (Build.VERSION.SDK_INT < 29) return out;
        try (Cursor c = host.getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.MediaColumns._ID,
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.RELATIVE_PATH},
                MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?",
                new String[]{ROOT + "/entrada/%"}, null)) {
            if (c == null) return out;
            int rows = 0;
            while (c.moveToNext() && out.size() < 200) {
                if (++rows > 10000) break; // teto de varredura da pasta
                Entry e = new Entry();
                e.uri = ContentUris.withAppendedId(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        c.getLong(0));
                e.name = c.getString(1);
                String path = c.getString(2);
                e.sub = path == null ? "" : path.replace(ROOT + "/", "")
                        .replaceAll("/$", "");
                if (e.name == null || e.name.length() > 512
                        || e.name.toLowerCase(Locale.ROOT)
                                .startsWith("instalado-")
                        || e.name.equalsIgnoreCase("LEIA-ME.txt")) {
                    continue;
                }
                out.add(e);
            }
        } catch (Exception ignored) { }
        return out;
    }

    /**
     * Lê a pasta de entrada e instala o que for compatível:
     * fontes (.ttf/.otf/.zip) e ícones (.zip/.vcicones/.svg/.png),
     * inclusive arquivo solto de ZIP descompactado na pasta.
     */
    static String scanEntrada(MainActivity host) throws Exception {
        ensure(host);
        List<Entry> entries = listEntrada(host);
        if (entries.isEmpty()) {
            return "Nada novo em " + ROOT + "/entrada. Jogue a fonte "
                    + "ou os ícones lá (pode descompactar o ZIP na "
                    + "pasta) e toque de novo.";
        }
        int installed = 0;
        int skipped = 0;
        StringBuilder details = new StringBuilder();
        for (Entry e : entries) {
            String ext = FileUtil.extensionOf(e.name);
            boolean font = "ttf".equals(ext) || "otf".equals(ext);
            boolean icon = InstalledIconPacks.isIconExt(ext)
                    || "vcicones".equals(ext);
            boolean zip = "zip".equals(ext);
            if (!font && !icon && !zip) {
                skipped++;
                continue;
            }
            File tmp = new File(host.getCacheDir(),
                    "entrada-" + System.nanoTime() + "." + ext);
            try {
                try (InputStream in = host.getContentResolver()
                        .openInputStream(e.uri)) {
                    if (in == null) throw new java.io.IOException(
                            "não consegui abrir " + e.name);
                    FileUtil.copyLimitedToFile(in, tmp,
                            ThemePack.MAX_PACK_BYTES, null);
                }
                String message;
                if (icon && !zip) {
                    message = InstalledIconPacks.installDownloaded(
                            host, tmp, e.name);
                } else {
                    // zip pode ser fonte, tema ou ícones: o
                    // instalador fareja o conteúdo e delega
                    message = zip && e.sub.contains("icones")
                            ? InstalledIconPacks.installDownloaded(
                                    host, tmp, e.name)
                            : zip
                            ? InstalledThemes.installZipSmart(
                                    host, tmp, e.name)
                            : InstalledThemes.installDownloaded(
                                    host, tmp, e.name);
                }
                installed++;
                if (details.length() < 400) {
                    details.append("\n• ").append(e.name).append(": ")
                            .append(message);
                }
                if (!rename(host, e, "instalado-" + e.name)
                        && details.length() < 400) {
                    details.append(" (não consegui marcar como instalado; "
                            + "ele pode ser lido de novo)");
                }
            } catch (Exception ex) {
                skipped++;
                if (details.length() < 400) {
                    details.append("\n• ").append(e.name)
                            .append(": não instalei (")
                            .append(ex.getMessage() == null
                                    ? "inválido" : ex.getMessage())
                            .append(")");
                }
            } finally {
                tmp.delete();
            }
        }
        return installed + " arquivo(s) instalado(s) da pasta de "
                + "entrada" + (skipped > 0
                        ? ", " + skipped + " ignorado(s)/inválido(s)"
                        : "") + "." + details;
    }

    private static boolean rename(MainActivity host, Entry e, String name) {
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            return host.getContentResolver().update(e.uri, values, null, null) == 1;
        } catch (Exception ignored) {
            return false;
        }
    }
}
