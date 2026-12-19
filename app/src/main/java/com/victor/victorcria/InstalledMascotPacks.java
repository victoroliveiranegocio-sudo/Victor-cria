package com.victor.victorcria;

import android.content.Context;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Pacotes de mascote instalados ("+ mascotes" no Perfil), caminho
 * isolado igual ao das fontes/ícones. Vivem em
 * filesDir/installed-mascots/ (registry.json + <id>/<emoção>.gif),
 * entram no backup completo (pasta mascotes/ do ZIP). Instalação
 * transacional: valida tudo antes de mexer no registro — pacote
 * inválido, GIF opaco ou grande demais é recusado sem tocar em
 * nada, e emoção que o pacote não traz cai para o mascote atual.
 */
final class InstalledMascotPacks {
    private InstalledMascotPacks() { }

    static final String DIR = "installed-mascots";
    static final int MAX_PACKS = 16;

    static final class Pack {
        String id, name, desc;
        final List<String> emotions = new ArrayList<>();
    }

    private static List<Pack> packs;

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), DIR);
    }

    static synchronized List<Pack> packs(Context ctx) {
        load(ctx);
        return new ArrayList<>(packs);
    }

    static synchronized Pack packById(Context ctx, String id) {
        if (id == null || id.isEmpty()) return null;
        load(ctx);
        for (Pack p : packs) if (id.equals(p.id)) return p;
        return null;
    }

    static synchronized void invalidate() {
        packs = null;
    }

    /** GIF da emoção no pacote ativo, ou null (cai p/ o atual). */
    static synchronized File emotionFile(Context ctx, String packId,
                                         String emotion) {
        Pack p = packById(ctx, packId);
        if (p == null || !p.emotions.contains(emotion)) return null;
        File f = new File(new File(dir(ctx), p.id), emotion + ".gif");
        return f.isFile() && f.length() > 0
                && f.length() <= MascotPack.MAX_GIF_BYTES ? f : null;
    }

    private static void load(Context ctx) {
        if (packs != null) return;
        packs = new ArrayList<>();
        File registry = new File(dir(ctx), "registry.json");
        if (!registry.isFile() || registry.length() > 256 * 1024) return;
        try {
            org.json.JSONObject root = new org.json.JSONObject(
                    new String(readAll(registry), StandardCharsets.UTF_8));
            org.json.JSONArray arr = root.optJSONArray("packs");
            if (arr == null) return;
            for (int i = 0; i < arr.length() && packs.size() < MAX_PACKS; i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Pack p = new Pack();
                p.id = o.optString("id", "");
                p.name = clean(o.optString("name", ""), 40);
                p.desc = clean(o.optString("desc", ""), 120);
                if (!MascotPack.isSafeId(p.id) || p.name == null) continue;
                org.json.JSONArray em = o.optJSONArray("emotions");
                if (em != null) for (int k = 0; k < em.length(); k++) {
                    String key = em.optString(k, "");
                    if (MascotEmotions.isEmotion(key)
                            && new File(new File(dir(ctx), p.id),
                                    key + ".gif").isFile()) {
                        p.emotions.add(key);
                    }
                }
                if (!p.emotions.isEmpty()) packs.add(p);
            }
        } catch (Exception ignored) {
            packs = new ArrayList<>();
        }
    }

    private static String clean(String s, int max) {
        if (s == null) return null;
        String t = s.replaceAll("[\\p{Cntrl}]", " ").trim();
        if (t.isEmpty()) return null;
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static void saveRegistry(Context ctx) throws Exception {
        org.json.JSONArray arr = new org.json.JSONArray();
        for (Pack p : packs) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", p.id);
            o.put("name", p.name);
            o.put("desc", p.desc == null ? "" : p.desc);
            o.put("emotions", new org.json.JSONArray(p.emotions));
            arr.put(o);
        }
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("packs", arr);
        File d = dir(ctx);
        d.mkdirs();
        File tmp = new File(d, "registry.json.tmp-install");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.getFD().sync();
        }
        FileUtil.atomicReplace(tmp, new File(d, "registry.json"));
    }

    // ---- instalação --------------------------------------------------

    /** Instala pacote .vcmascote (ZIP) do celular. GIF solto pede a
     *  emoção antes (installSingleGif). Lança com motivo legível. */
    static synchronized String install(MainActivity host, Uri uri)
            throws Exception {
        File tmp = copyToTemp(host, uri, MascotPack.MAX_PACK_BYTES);
        try {
            return installZip(host, tmp);
        } finally {
            tmp.delete();
        }
    }

    static synchronized String installZip(MainActivity host, File tmp)
            throws Exception {
        load(host);
        String name = null, desc = null;
        java.util.Map<String, byte[]> gifs = new java.util.HashMap<>();
        long total = 0;
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            int count = 0;
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (++count > MascotEmotions.KEYS.length + 1) {
                    throw new java.io.IOException(
                            "pacote com arquivos demais");
                }
                String entry = e.getName();
                if (!MascotPack.isMascotPackEntry(entry)) {
                    throw new java.io.IOException(
                            "arquivo não permitido no pacote: " + entry);
                }
                if (e.getSize() < 0
                        || e.getSize() > MascotPack.MAX_GIF_BYTES) {
                    throw new java.io.IOException(
                            "arquivo grande demais: " + entry);
                }
                total += e.getSize();
                if (total > MascotPack.MAX_PACK_BYTES) {
                    throw new java.io.IOException("pacote grande demais");
                }
                byte[] data;
                try (InputStream in = zip.getInputStream(e)) {
                    data = readLimited(in, MascotPack.MAX_GIF_BYTES);
                }
                if (entry.equals("mascote.json")) {
                    org.json.JSONObject o = new org.json.JSONObject(
                            new String(data, StandardCharsets.UTF_8));
                    if (!"victor-cria-mascote".equals(
                            o.optString("formato", ""))) {
                        throw new java.io.IOException(
                                "mascote.json sem o formato do app");
                    }
                    name = clean(o.optString("nome", ""), 40);
                    desc = clean(o.optString("descricao", ""), 120);
                } else {
                    String emotion = MascotPack.emotionOfEntry(entry);
                    if (!MascotPack.gifOk(data)) {
                        throw new java.io.IOException("GIF da emoção "
                                + MascotEmotions.label(emotion)
                                + " inválido ou sem fundo transparente");
                    }
                    gifs.put(emotion, data);
                }
            }
        }
        if (gifs.isEmpty()) {
            throw new java.io.IOException(
                    "pacote sem nenhum GIF de emoção válido");
        }
        if (name == null) name = "Mascote instalado";
        return register(host, slug(name), name,
                desc == null ? "Pacote de mascote instalado." : desc, gifs);
    }

    /** GIF transparente solto (site de stickers): entra no pacote
     *  "Meus GIFs" na emoção escolhida, validado igual. */
    static synchronized String installSingleGif(MainActivity host,
                                                byte[] data, String emotion)
            throws Exception {
        load(host);
        if (!MascotEmotions.isEmotion(emotion)) {
            throw new java.io.IOException("emoção desconhecida");
        }
        if (!MascotPack.gifOk(data)) {
            throw new java.io.IOException(
                    "GIF inválido ou sem fundo transparente");
        }
        java.util.Map<String, byte[]> gifs = new java.util.HashMap<>();
        Pack existing = packById(host, "meus-gifs");
        if (existing != null) {
            for (String key : existing.emotions) {
                File f = emotionFile(host, "meus-gifs", key);
                if (f != null) gifs.put(key, readAll(f));
            }
        }
        gifs.put(emotion, data);
        return register(host, "meus-gifs", "Meus GIFs",
                "GIFs transparentes baixados por você.", gifs);
    }

    private static String register(MainActivity host, String id, String name,
                                   String desc,
                                   java.util.Map<String, byte[]> gifs)
            throws Exception {
        load(host);
        Pack existing = packById(host, id);
        if (existing == null && packs.size() >= MAX_PACKS) {
            throw new java.io.IOException("limite de " + MAX_PACKS
                    + " pacotes de mascote; remova um antes");
        }
        File packDir = new File(dir(host), id);
        File staging = new File(dir(host), id + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        try {
            for (java.util.Map.Entry<String, byte[]> e : gifs.entrySet()) {
                File out = new File(staging, e.getKey() + ".gif");
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(e.getValue());
                    fos.flush();
                    fos.getFD().sync();
                }
            }
            deleteRecursively(packDir);
            if (!staging.renameTo(packDir)) {
                throw new java.io.IOException(
                        "não consegui gravar o pacote");
            }
        } finally {
            deleteRecursively(staging);
        }
        Pack p = existing == null ? new Pack() : existing;
        p.id = id;
        p.name = name;
        p.desc = desc;
        p.emotions.clear();
        for (String key : MascotEmotions.KEYS) {
            if (gifs.containsKey(key)) p.emotions.add(key);
        }
        if (existing == null) packs.add(p);
        saveRegistry(host);
        return "Mascote \"" + name + "\" instalado com "
                + p.emotions.size() + " emoções. Toque nele para usar.";
    }

    static synchronized String remove(MainActivity host, String id)
            throws Exception {
        load(host);
        Pack p = packById(host, id);
        if (p == null) return "Pacote não encontrado.";
        packs.remove(p);
        saveRegistry(host);
        deleteRecursively(new File(dir(host), id));
        if (id.equals(host.store.mascotPackId)) {
            host.store.mascotPackId = "";
            host.store.save();
        }
        return "Mascote \"" + p.name + "\" removido; voltou o atual.";
    }

    /** Download isolado do mascote: .vcmascote instala direto; GIF
     *  transparente de site de stickers pergunta a emoção. */
    static String downloadAndInstall(MainActivity host, String url,
                                     String mime) {
        try {
            if (!SiteFavicon.isHttpsUrl(url)
                    || AdBlock.shouldBlock(url, false)) {
                return "Download do mascote ignorado: endereço não seguro.";
            }
            byte[] data = download(url, MascotPack.MAX_PACK_BYTES);
            if (data == null) {
                return "Não consegui baixar o mascote. Nada foi alterado.";
            }
            String path = url.toLowerCase(Locale.ROOT).split("[?#]")[0];
            if (path.endsWith(".vcmascote")) {
                File tmp = new File(host.getCacheDir(),
                        "mascote-download.vcmascote");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    out.write(data);
                }
                try {
                    return installZip(host, tmp);
                } finally {
                    tmp.delete();
                }
            }
            if (!MascotPack.gifOk(data)) {
                return "Esse GIF não tem fundo transparente ou não é "
                        + "animado; não instalei como mascote.";
            }
            host.runOnUiThread(() -> askEmotionForGif(host, data));
            return "GIF transparente baixado: escolha a emoção dele.";
        } catch (Exception e) {
            return "Não instalei o mascote: "
                    + (e.getMessage() == null ? "arquivo inválido"
                            : e.getMessage()) + ". Nada foi alterado.";
        }
    }

    private static void askEmotionForGif(MainActivity host, byte[] data) {
        host.themedDialog().setTitle("Esse GIF é qual emoção?")
                .setItems(MascotEmotions.LABELS, (d, which) -> {
                    String emotion = MascotEmotions.KEYS[which];
                    host.ioPool.execute(() -> {
                        String message;
                        try {
                            message = installSingleGif(host, data, emotion);
                            host.store.mascotPackId = "meus-gifs";
                            host.store.save();
                        } catch (Exception e) {
                            message = "Não instalei: " + e.getMessage();
                        }
                        final String done = message;
                        host.runOnUiThread(() -> {
                            host.toast(done);
                            host.renderPreservingScroll();
                        });
                    });
                })
                .setNegativeButton("Cancelar", null).show();
    }

    private static byte[] download(String url, long maxBytes) {
        String current = url;
        for (int hop = 0; hop < 4; hop++) {
            if (!SiteFavicon.isHttpsUrl(current)
                    || AdBlock.shouldBlock(current, false)) return null;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(15000);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36"
                                + " Chrome/120.0 Mobile Safari/537.36");
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = conn.getHeaderField("Location");
                    if (loc == null) return null;
                    current = new URL(new URL(current), loc).toString();
                    continue;
                }
                if (code != 200) return null;
                try (InputStream in = conn.getInputStream()) {
                    return readLimited(in, maxBytes);
                }
            } catch (Exception e) {
                return null;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    private static String slug(String name) {
        String s = java.text.Normalizer.normalize(name,
                        java.text.Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (s.isEmpty()) s = "mascote";
        if (s.length() > 49) s = s.substring(0, 49);
        return s;
    }

    private static File copyToTemp(MainActivity host, Uri uri, long max)
            throws Exception {
        File tmp = new File(host.getCacheDir(), "mascote-install.tmp");
        try (InputStream in = host.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(tmp)) {
            if (in == null) throw new java.io.IOException("arquivo vazio");
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > max) {
                    throw new java.io.IOException("pacote grande demais");
                }
                out.write(buf, 0, n);
            }
        }
        return tmp;
    }

    private static byte[] readAll(File f) throws Exception {
        try (InputStream in = new FileInputStream(f)) {
            return readLimited(in, MascotPack.MAX_PACK_BYTES);
        }
    }

    private static byte[] readLimited(InputStream in, long max)
            throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > max) {
                throw new java.io.IOException("arquivo grande demais");
            }
        }
        return out.toByteArray();
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursively(k);
        f.delete();
    }
}
