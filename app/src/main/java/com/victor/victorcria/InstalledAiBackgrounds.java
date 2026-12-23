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
        /** SHA-256 do conteúdo (dedupe); "" em registro antigo. */
        final String sha256;

        Item(String id, String name, String prompt, String file, boolean builtin) {
            this(id, name, prompt, file, builtin, "");
        }

        Item(String id, String name, String prompt, String file,
             boolean builtin, String sha256) {
            this.id = id;
            this.name = name;
            this.prompt = prompt;
            this.file = file;
            this.builtin = builtin;
            this.sha256 = sha256 == null ? "" : sha256;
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
                        o.optString("prompt", ""), file, false,
                        o.optString("sha256", "")));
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
            if (!it.sha256.isEmpty()) o.put("sha256", it.sha256);
            arr.put(o);
        }
        JSONObject root = new JSONObject();
        root.put("items", arr);
        File tmp = new File(d, "registry.json.tmp-" + UUID.randomUUID());
        try {
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
                out.getFD().sync();
            }
            // troca atômica com fsync: nunca janela sem registry
            FileUtil.atomicReplace(tmp, registryFile(ctx));
        } finally {
            tmp.delete();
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
        try {
            return installStaged(host, tmp, ext,
                    AiBackgrounds.displayName(prompt, name),
                    AiBackgrounds.normalizePrompt(prompt));
        } finally {
            tmp.delete();
        }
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
        try {
            return installStaged(host, tmp, ext,
                    AiBackgrounds.displayName(prompt, src.getName()),
                    AiBackgrounds.normalizePrompt(prompt));
        } finally {
            tmp.delete();
        }
    }

    /** Teto de redirects do download de fundo. */
    static final int MAX_REDIRECT_HOPS = 5;

    /** Resolve Location (absoluto ou relativo) exigindo https.
     *  Devolve null se inválido ou não-https. Puro/testável. */
    static String resolveRedirect(String baseUrl, String location) {
        if (location == null || location.trim().isEmpty()) return null;
        try {
            java.net.URL resolved = new java.net.URL(
                    new java.net.URL(baseUrl), location.trim());
            if (!"https".equalsIgnoreCase(resolved.getProtocol())) return null;
            return resolved.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Download validado (.vcfundo / geracao-ia): https, teto, imagem. */
    static String downloadAndInstall(MainActivity host, String url)
            throws Exception {
        if (url == null || !url.toLowerCase(java.util.Locale.ROOT)
                .startsWith("https://")) {
            throw new java.io.IOException("Download de fundo só por https.");
        }
        // um staging só para todos os hops, limpo no finally se
        // não for consumido pela instalação
        File tmp = stagingFile(host);
        try {
            String current = url;
            for (int hop = 0; ; hop++) {
                java.net.HttpURLConnection conn = null;
                try {
                    conn = (java.net.HttpURLConnection)
                            new java.net.URL(current).openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    conn.setInstanceFollowRedirects(false);
                    int code = conn.getResponseCode();
                    if (code >= 300 && code < 400) {
                        if (hop >= MAX_REDIRECT_HOPS) {
                            throw new java.io.IOException(
                                    "Download redirecionou demais; nada foi guardado.");
                        }
                        String next = resolveRedirect(current,
                                conn.getHeaderField("Location"));
                        if (next == null) {
                            throw new java.io.IOException(
                                    "Redirect de download não é https.");
                        }
                        current = next;
                        continue;
                    }
                    if (code != 200) {
                        throw new java.io.IOException(
                                "Download respondeu " + code + ".");
                    }
                    String ext = AiBackgrounds.acceptedExtension(current,
                            conn.getContentType());
                    if (ext == null) ext = "jpg"; // .vcfundo: fareja no decode
                    try (InputStream in = conn.getInputStream()) {
                        copyLimited(in, tmp);
                    }
                    return installStaged(host, tmp, ext,
                            "Fundo gerado por IA", "");
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        } finally {
            tmp.delete();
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
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > AiBackgrounds.MAX_IMAGE_BYTES) {
                    throw new java.io.IOException("Imagem grande demais "
                            + "(teto de 16 MB). Nada foi alterado.");
                }
                out.write(buf, 0, r);
            }
            out.flush();
            out.getFD().sync();
        }
        if (total == 0) throw new java.io.IOException("Arquivo vazio.");
    }

    private static String sha256Hex(InputStream in) throws Exception {
        java.security.MessageDigest md =
                java.security.MessageDigest.getInstance("SHA-256");
        byte[] buf = new byte[65536];
        int r;
        while ((r = in.read(buf)) > 0) md.update(buf, 0, r);
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) {
            sb.append(String.format(java.util.Locale.ROOT, "%02x", b));
        }
        return sb.toString();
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
        // dedupe por conteúdo: mesmo fundo não entra duas vezes
        String sha = FileUtil.sha256Hex(tmp);
        List<Item> existing = installed(host);
        boolean migrated = false;
        for (int i = 0; i < existing.size(); i++) {
            Item it = existing.get(i);
            String itSha = it.sha256;
            if (itSha.isEmpty()) {
                try {
                    itSha = FileUtil.sha256Hex(new File(dir(host), it.file));
                    existing.set(i, new Item(it.id, it.name, it.prompt,
                            it.file, false, itSha));
                    migrated = true;
                } catch (Exception ignored) { }
            }
            if (sha.equals(itSha)) {
                tmp.delete();
                if (migrated) {
                    try { saveRegistry(host, existing); }
                    catch (Exception ignored) { }
                }
                return "Esse fundo já está guardado na pasta "
                        + AiBackgrounds.FOLDER_NAME + ": " + it.name;
            }
        }
        for (String[] b : AiBackgrounds.BUILTINS) {
            try (InputStream in = host.getAssets().open(
                    AiBackgrounds.builtinAsset(b[0]))) {
                if (sha.equals(sha256Hex(in))) {
                    tmp.delete();
                    return "Esse fundo já vem no app: " + b[1];
                }
            } catch (Exception ignored) { }
        }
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
        List<Item> items = existing;
        items.add(new Item(id, name, prompt, file, false, sha));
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
    static synchronized File fileFor(MainActivity host, Item item) throws Exception {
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
            try {
                FileUtil.atomicReplace(tmp, dest);
            } finally {
                tmp.delete();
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
