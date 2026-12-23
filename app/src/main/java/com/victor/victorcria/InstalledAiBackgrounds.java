package com.victor.victorcria;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pasta "GERAÇÃO POR IA": fundos gerados sob medida instalados no
 * app (do celular ou download validado), ao lado dos pré-instalados
 * dos assets. Caminho isolado igual fontes/ícones/mascotes:
 * validação antes de guardar, staging único por instalação,
 * apagar com confirmação na interface e entrada no backup
 * completo (geracao-ia/). Aplicar usa o mesmo arquivo/barra de
 * desfoque do fundo da galeria — galeria continua igual.
 */
final class InstalledAiBackgrounds {
    private InstalledAiBackgrounds() { }

    static final String DIR = "geracao-ia";

    static final class Item {
        final String id;
        final String name;
        final String prompt;
        final String file;
        final boolean builtin;

        Item(String id, String name, String prompt, String file, boolean builtin) {
            this.id = id;
            this.name = name;
            this.prompt = prompt;
            this.file = file;
            this.builtin = builtin;
        }
    }

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), DIR);
    }

    private static File registryFile(Context ctx) {
        return new File(dir(ctx), "registry.json");
    }

    /** Pré-instalados (assets) + instalados pelo usuário, sem limite. */
    static List<Item> items(Context ctx) {
        List<Item> out = new ArrayList<>();
        for (String[] b : AiBackgrounds.BUILTINS) {
            out.add(new Item(b[0], b[1], b[3], b[2], true));
        }
        out.addAll(installed(ctx));
        return out;
    }

    static List<Item> installed(Context ctx) {
        List<Item> out = new ArrayList<>();
        try {
            File reg = registryFile(ctx);
            if (!reg.isFile()) return out;
            JSONObject root = new JSONObject(new String(
                    java.nio.file.Files.readAllBytes(reg.toPath()),
                    StandardCharsets.UTF_8));
            JSONArray arr = root.optJSONArray("items");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String file = o.optString("file", "");
                if (!AiBackgrounds.isSafeId(id)
                        || AiBackgrounds.isBuiltinId(id)
                        || !FileUtil.isSafeFlatFileName(file)) continue;
                if (!new File(dir(ctx), file).isFile()) continue;
                out.add(new Item(id, o.optString("name", "Fundo gerado por IA"),
                        o.optString("prompt", ""), file, false));
            }
        } catch (Exception ignored) { }
        return out;
    }

    private static synchronized void saveRegistry(Context ctx, List<Item> items)
            throws Exception {
        File d = dir(ctx);
        d.mkdirs();
        JSONArray arr = new JSONArray();
        for (Item it : items) {
            if (it.builtin) continue;
            JSONObject o = new JSONObject();
            o.put("id", it.id);
            o.put("name", it.name);
            o.put("prompt", it.prompt);
            o.put("file", it.file);
            arr.put(o);
        }
        JSONObject root = new JSONObject();
        root.put("items", arr);
        File tmp = new File(d, "registry.json.tmp-" + UUID.randomUUID());
        try (OutputStream out = new FileOutputStream(tmp)) {
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        File reg = registryFile(ctx);
        if (reg.exists()) reg.delete();
        if (!tmp.renameTo(reg)) {
            tmp.delete();
            throw new java.io.IOException("Não consegui salvar a pasta GERAÇÃO POR IA.");
        }
    }

    /** Instala imagem gerada escolhida no celular. Devolve mensagem. */
    static String installFromUri(MainActivity host, Uri uri, String prompt)
            throws Exception {
        String name = host.displayName(uri);
        String mime = null;
        try { mime = host.getContentResolver().getType(uri); }
        catch (Exception ignored) { }
        String ext = AiBackgrounds.acceptedExtension(name, mime);
        if (ext == null) {
            throw new java.io.IOException("Não é uma imagem de fundo "
                    + "aceita (use JPG, PNG ou WEBP). Nada foi alterado.");
        }
        File tmp = stagingFile(host);
        try (InputStream in = host.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new java.io.IOException("Não consegui ler o arquivo.");
            copyLimited(in, tmp);
        } catch (Exception e) {
            tmp.delete();
            throw e;
        }
        return installStaged(host, tmp, ext,
                AiBackgrounds.displayName(prompt, name),
                AiBackgrounds.normalizePrompt(prompt));
    }

    /** Instala imagem ja guardada numa pasta do app (referencia
     *  escolhida das pastas, sem sair do app). Mesma validacao. */
    static String installFromFile(MainActivity host, File src, String prompt)
            throws Exception {
        String ext = AiBackgrounds.acceptedExtension(
                src == null ? null : src.getName(), null);
        if (ext == null || src == null || !src.isFile()) {
            throw new java.io.IOException("Não é uma imagem de fundo "
                    + "aceita (use JPG, PNG ou WEBP). Nada foi alterado.");
        }
        File tmp = stagingFile(host);
        try (InputStream in = new FileInputStream(src)) {
            copyLimited(in, tmp);
        } catch (Exception e) {
            tmp.delete();
            throw e;
        }
        return installStaged(host, tmp, ext,
                AiBackgrounds.displayName(prompt, src.getName()),
                AiBackgrounds.normalizePrompt(prompt));
    }

    /** Download validado (.vcfundo / geracao-ia): https, teto, imagem. */
    static String downloadAndInstall(MainActivity host, String url)
            throws Exception {
        if (url == null || !url.toLowerCase(java.util.Locale.ROOT)
                .startsWith("https://")) {
            throw new java.io.IOException("Download de fundo só por https.");
        }
        File tmp = stagingFile(host);
        java.net.HttpURLConnection conn = null;
        try {
            conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(false);
            int code = conn.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || !loc.toLowerCase(java.util.Locale.ROOT)
                        .startsWith("https://")) {
                    throw new java.io.IOException("Redirect de download não é https.");
                }
                return downloadAndInstall(host, loc);
            }
            if (code != 200) {
                throw new java.io.IOException("Download respondeu " + code + ".");
            }
            String ext = AiBackgrounds.acceptedExtension(url,
                    conn.getContentType());
            if (ext == null) ext = "jpg"; // .vcfundo: fareja no decode
            try (InputStream in = conn.getInputStream()) {
                copyLimited(in, tmp);
            }
            return installStaged(host, tmp, ext,
                    "Fundo gerado por IA", "");
        } catch (Exception e) {
            tmp.delete();
            throw e;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static File stagingFile(Context ctx) {
        File d = dir(ctx);
        d.mkdirs();
        // staging único por instalação: downloads em paralelo não
        // se apagam (lição dos pacotes de ícones)
        return new File(d, "staging-" + UUID.randomUUID() + ".tmp");
    }

    private static void copyLimited(InputStream in, File tmp) throws Exception {
        long total = 0;
        byte[] buf = new byte[65536];
        int r;
        try (OutputStream out = new FileOutputStream(tmp)) {
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > AiBackgrounds.MAX_IMAGE_BYTES) {
                    throw new java.io.IOException("Imagem grande demais "
                            + "(teto de 16 MB). Nada foi alterado.");
                }
                out.write(buf, 0, r);
            }
            out.flush();
        }
        if (total == 0) throw new java.io.IOException("Arquivo vazio.");
    }

    private static synchronized String installStaged(MainActivity host, File tmp,
                                                     String ext, String name,
                                                     String prompt) throws Exception {
        // valida que é imagem de verdade antes de guardar/aplicar
        android.graphics.Bitmap probe = ImageUtil.decodeSampled(tmp, 256);
        if (probe == null) {
            tmp.delete();
            throw new java.io.IOException("Esse arquivo não é uma imagem "
                    + "válida. Nada foi alterado.");
        }
        try { probe.recycle(); } catch (Exception ignored) { }
        String id = "ia-" + UUID.randomUUID().toString().substring(0, 8);
        String file = id + "." + ext;
        File dest = new File(dir(host), file);
        if (!tmp.renameTo(dest)) {
            try (InputStream in = new FileInputStream(tmp);
                 OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[65536];
                int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            }
            tmp.delete();
        }
        List<Item> items = installed(host);
        items.add(new Item(id, name, prompt, file, false));
        try {
            saveRegistry(host, items);
        } catch (Exception e) {
            dest.delete();
            throw e;
        }
        return "Fundo guardado na pasta " + AiBackgrounds.FOLDER_NAME
                + ": " + name;
    }

    /** Arquivo local do item; pré-instalado é copiado do asset 1 vez. */
    static File fileFor(MainActivity host, Item item) throws Exception {
        if (!item.builtin) return new File(dir(host), item.file);
        File d = dir(host);
        d.mkdirs();
        File dest = new File(d, "builtin-" + item.file);
        if (!dest.isFile() || dest.length() == 0) {
            File tmp = stagingFile(host);
            try (InputStream in = host.getAssets().open(
                    AiBackgrounds.builtinAsset(item.id));
                 OutputStream out = new FileOutputStream(tmp)) {
                byte[] buf = new byte[65536];
                int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            }
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                tmp.delete();
                throw new java.io.IOException("Não consegui preparar o fundo.");
            }
        }
        return dest;
    }

    /** Apaga um instalado (pré-instalado nunca). */
    static synchronized boolean remove(MainActivity host, Item item) {
        if (item.builtin) return false;
        List<Item> items = installed(host);
        boolean removed = items.removeIf(it -> it.id.equals(item.id));
        if (!removed) return false;
        try {
            saveRegistry(host, items);
        } catch (Exception e) {
            return false;
        }
        try { new File(dir(host), item.file).delete(); }
        catch (Exception ignored) { }
        if (item.id.equals(appliedId(host))) setAppliedId(host, "");
        return true;
    }

    static String appliedId(Context ctx) {
        return ctx.getSharedPreferences("victorcria", Context.MODE_PRIVATE)
                .getString("ai_bg_id", "");
    }

    static void setAppliedId(Context ctx, String id) {
        ctx.getSharedPreferences("victorcria", Context.MODE_PRIVATE).edit()
                .putString("ai_bg_id", id == null ? "" : id).apply();
    }
}
