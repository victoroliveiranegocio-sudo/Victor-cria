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
    /** Teto de mascotes criados/instalados na fileira do Perfil;
     *  embutidos fora da conta (MascotCreator.MAX_USER_MASCOTS). */
    static final int MAX_PACKS = MascotCreator.MAX_USER_MASCOTS;
    /** Backup antigo (de antes do teto) restaura inteiro, sem
     *  perder mascote: acima de 4 só não entra novo até apagar. */
    static final int MAX_PACKS_RESTORE = 16;

    static final class Pack {
        String id, name, desc;
        /** Criado pelo usuário (criador ou GIFs dele): apagável pelo
         *  botão "apagar mascotes". Embutido nunca é pacote. */
        boolean created;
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

    /** Só os mascotes criados pelo usuário (apagáveis). */
    static synchronized List<Pack> createdPacks(Context ctx) {
        load(ctx);
        List<Pack> out = new ArrayList<>();
        for (Pack p : packs) {
            if (MascotCreator.canDelete(p.id, p.created)) out.add(p);
        }
        return out;
    }

    /** Carimbo p/ o refresh do Perfil retido: lista de mascotes
     *  salvos (id/nome/emoções). Sem ele, criar/selecionar mascote
     *  não remontava a seção e o chip/cabeçalho/animação ficavam
     *  no mascote antigo. */
    static synchronized String stamp(Context ctx) {
        load(ctx);
        StringBuilder sb = new StringBuilder();
        for (Pack p : packs) {
            sb.append(p.id).append(',').append(p.name).append(',')
                    .append(p.created).append(',')
                    .append(p.emotions).append(';');
        }
        return sb.toString();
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
        return emotionFileIn(new File(dir(ctx), p.id), emotion);
    }

    /** Arquivo da emoção numa pasta, GIF ou WebP, no teto. */
    static File emotionFileIn(File folder, String emotion) {
        for (String ext : new String[]{".gif", ".webp"}) {
            File f = new File(folder, emotion + ext);
            if (f.isFile() && f.length() > 0
                    && f.length() <= MascotPack.MAX_GIF_BYTES) {
                return f;
            }
        }
        return null;
    }

    private static synchronized void load(Context ctx) {
        if (packs != null) return;
        packs = new ArrayList<>();
        File registry = new File(dir(ctx), "registry.json");
        if (!registry.isFile() || registry.length() > 256 * 1024) return;
        try {
            org.json.JSONObject root = new org.json.JSONObject(
                    new String(readAll(registry), StandardCharsets.UTF_8));
            org.json.JSONArray arr = root.optJSONArray("packs");
            if (arr == null) return;
            java.util.Set<String> seenIds = new java.util.HashSet<>();
            for (int i = 0; i < arr.length() && packs.size() < MAX_PACKS_RESTORE; i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Pack p = new Pack();
                p.id = o.optString("id", "");
                p.name = clean(o.optString("name", ""), 40);
                p.desc = clean(o.optString("desc", ""), 120);
                p.created = o.optBoolean("created", false);
                // instalado nunca sombreia embutido nem duplica id
                if (!MascotPack.isSafeId(p.id) || p.name == null
                        || MascotCreator.isBuiltinId(p.id)
                        || !seenIds.add(p.id)) continue;
                org.json.JSONArray em = o.optJSONArray("emotions");
                if (em != null) for (int k = 0; k < em.length(); k++) {
                    String key = em.optString(k, "");
                    if (MascotEmotions.isEmotion(key)
                            && !p.emotions.contains(key)
                            && emotionFileIn(
                                    new File(dir(ctx), p.id),
                                    key) != null) {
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

    private static synchronized void saveRegistry(Context ctx) throws Exception {
        org.json.JSONArray arr = new org.json.JSONArray();
        for (Pack p : packs) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", p.id);
            o.put("name", p.name);
            o.put("desc", p.desc == null ? "" : p.desc);
            o.put("created", p.created);
            o.put("emotions", new org.json.JSONArray(p.emotions));
            arr.put(o);
        }
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("packs", arr);
        File d = dir(ctx);
        d.mkdirs();
        File tmp = new File(d, "registry.json.tmp-"
                + java.util.UUID.randomUUID());
        try {
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
                out.getFD().sync();
            }
            FileUtil.atomicReplace(tmp, new File(d, "registry.json"));
        } finally {
            tmp.delete();
        }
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
                    if (!MascotPack.animationOk(data)) {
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
        return register(host, installId(host, name), name,
                desc == null ? "Pacote de mascote instalado." : desc,
                gifs, false);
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
        if (!MascotPack.animationOk(data)) {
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
                "GIFs transparentes baixados por você.", gifs, true);
    }

    /** Id de instalação: slug do nome, mas nunca o de um embutido
     *  ("Xereka"/"Patôncio" viram xereka-2/patoncio-2, apagáveis). */
    private static synchronized String installId(MainActivity host, String name) {
        load(host);
        String id = slug(name);
        if (!MascotCreator.isBuiltinId(id)) return id;
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Pack p : packs) ids.add(p.id);
        return MascotCreator.uniqueId(name, ids);
    }

    private static String register(MainActivity host, String id, String name,
                                   String desc,
                                   java.util.Map<String, byte[]> gifs,
                                   boolean created)
            throws Exception {
        Pack p = registerPack(host, id, name, desc, gifs, created);
        return "Mascote \"" + name + "\" instalado com "
                + p.emotions.size() + " emoções. Toque nele para usar.";
    }

    private static synchronized Pack registerPack(MainActivity host, String id,
                                     String name, String desc,
                                     java.util.Map<String, byte[]> gifs,
                                     boolean created)
            throws Exception {
        load(host);
        // defesa central: nenhum caminho grava id de embutido
        if (MascotCreator.isBuiltinId(id) || !MascotPack.isSafeId(id)) {
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (Pack p0 : packs) ids.add(p0.id);
            id = MascotCreator.uniqueId(name, ids);
        }
        Pack existing = packById(host, id);
        if (!MascotCreator.canAddUserMascot(packs.size(),
                existing != null)) {
            throw new java.io.IOException(MascotCreator.limitMessage());
        }
        File packDir = new File(dir(host), id);
        File staging = new File(dir(host),
                id + ".tmp-install-" + java.util.UUID.randomUUID());
        deleteRecursively(staging);
        staging.mkdirs();
        File backupDir = new File(dir(host),
                id + ".old-" + java.util.UUID.randomUUID());
        boolean hadDest = false;
        try {
            for (java.util.Map.Entry<String, byte[]> e : gifs.entrySet()) {
                String ext = MascotPack.extensionOf(e.getValue());
                File out = new File(staging, e.getKey()
                        + (ext == null ? ".gif" : ext));
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(e.getValue());
                    fos.flush();
                    fos.getFD().sync();
                }
            }
            hadDest = packDir.exists();
            if (hadDest && !packDir.renameTo(backupDir)) {
                throw new java.io.IOException(
                        "não consegui substituir o pacote");
            }
            if (!staging.renameTo(packDir)) {
                if (hadDest) backupDir.renameTo(packDir);
                throw new java.io.IOException(
                        "não consegui gravar o pacote");
            }
        } finally {
            deleteRecursively(staging);
        }
        Pack p = existing == null ? new Pack() : existing;
        String oldName = p.name, oldDesc = p.desc;
        boolean oldCreated = p.created;
        List<String> oldEmotions = new ArrayList<>(p.emotions);
        p.id = id;
        p.name = name;
        p.desc = desc;
        p.created = created;
        p.emotions.clear();
        for (String key : MascotEmotions.KEYS) {
            if (gifs.containsKey(key)) p.emotions.add(key);
        }
        if (existing == null) packs.add(p);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            if (existing == null) {
                packs.remove(p);
            } else {
                p.name = oldName;
                p.desc = oldDesc;
                p.created = oldCreated;
                p.emotions.clear();
                p.emotions.addAll(oldEmotions);
            }
            deleteRecursively(packDir);
            if (hadDest) backupDir.renameTo(packDir);
            throw e;
        }
        deleteRecursively(backupDir);
        return p;
    }

    /**
     * Mascote criado emoção por emoção no criador: nome único, id
     * novo (nunca sobrescreve pacote nem embutido), cada GIF
     * revalidado antes de gravar. Devolve o pacote salvo p/ aplicar.
     */
    static synchronized Pack createCreated(MainActivity host, String rawName,
                                           java.util.Map<String, byte[]> gifs)
            throws Exception {
        load(host);
        String name = MascotCreator.cleanName(rawName);
        if (name == null) {
            throw new java.io.IOException("dê um nome ao mascote");
        }
        java.util.List<String> names = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Pack p : packs) {
            names.add(p.name);
            ids.add(p.id);
        }
        if (MascotCreator.nameTaken(name, names)) {
            throw new java.io.IOException(
                    "já existe um mascote com esse nome");
        }
        if (gifs == null || gifs.isEmpty()) {
            throw new java.io.IOException(
                    "escolha pelo menos um GIF de emoção");
        }
        long total = 0;
        for (java.util.Map.Entry<String, byte[]> e : gifs.entrySet()) {
            if (!MascotEmotions.isEmotion(e.getKey())
                    || !MascotPack.animationOk(e.getValue())) {
                throw new java.io.IOException("GIF da emoção "
                        + MascotEmotions.label(e.getKey())
                        + " inválido ou sem fundo transparente");
            }
            total += e.getValue().length;
            if (total > MascotPack.MAX_PACK_BYTES) {
                throw new java.io.IOException("mascote grande demais");
            }
        }
        String id = MascotCreator.uniqueId(name, ids);
        return registerPack(host, id, name,
                "Criado por você, emoção por emoção.", gifs, true);
    }

    static synchronized String remove(MainActivity host, String id)
            throws Exception {
        load(host);
        if (MascotCreator.isBuiltinId(id)) {
            return "XEREKA e PATÔNCIO são do app e não são apagados.";
        }
        Pack p = packById(host, id);
        if (p == null) return "Pacote não encontrado.";
        boolean wasActive = id.equals(host.store.mascotPackId);
        // migração segura: se estava em uso, volta o mascote atual
        // ANTES de apagar registro/arquivos — nunca aponta p/ o vazio
        if (wasActive) {
            host.store.mascotPackId = "";
            host.store.save();
        }
        int index = packs.indexOf(p);
        packs.remove(index);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            packs.add(index, p); // registro intacto: pacote continua
            throw e;
        }
        deleteRecursively(new File(dir(host), id));
        return "Mascote \"" + p.name + "\" apagado"
                + (wasActive ? "; voltou o mascote atual." : ".");
    }

    // ---- rascunho do criador --------------------------------------
    // Fora de installed-mascots/: rascunho não entra no backup nem
    // vira mascote antes de nomear e tocar em "criar novo mascote".
    // Sobrevive à ida à galeria (e à morte do processo nela).

    static final String DRAFT_DIR = "mascot-creator-draft";

    static File draftDir(Context ctx) {
        return new File(ctx.getFilesDir(), DRAFT_DIR);
    }

    static File draftFile(Context ctx, String emotion) {
        if (!MascotEmotions.isEmotion(emotion)) return null;
        return emotionFileIn(draftDir(ctx), emotion);
    }

    /** Emoções já escolhidas no rascunho, na ordem do catálogo. */
    static List<String> draftEmotions(Context ctx) {
        List<String> out = new ArrayList<>();
        for (String key : MascotEmotions.KEYS) {
            if (draftFile(ctx, key) != null) out.add(key);
        }
        return out;
    }

    /** GIF da galeria entra no rascunho só validado (transparente,
     *  animado, no teto); inválido não toca no que já foi escolhido. */
    static synchronized void saveDraftGif(Context ctx, String emotion,
                                          byte[] data) throws Exception {
        if (!MascotEmotions.isEmotion(emotion)) {
            throw new java.io.IOException("emoção desconhecida");
        }
        if (!MascotPack.animationOk(data)) {
            throw new java.io.IOException("esse GIF não é animado com "
                    + "fundo transparente");
        }
        File d = draftDir(ctx);
        d.mkdirs();
        String ext = MascotPack.extensionOf(data);
        if (ext == null) ext = ".gif";
        File tmp = new File(d, emotion + ext + ".tmp-draft-"
                + java.util.UUID.randomUUID());
        try {
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(data);
                out.flush();
                out.getFD().sync();
            }
            FileUtil.atomicReplace(tmp, new File(d, emotion + ext));
        } finally {
            tmp.delete();
        }
        // troca de formato não deixa o outro arquivo para trás
        new File(d, emotion
                + (ext.equals(".gif") ? ".webp" : ".gif")).delete();
    }

    static synchronized void removeDraftGif(Context ctx, String emotion) {
        if (!MascotEmotions.isEmotion(emotion)) return;
        new File(draftDir(ctx), emotion + ".gif").delete();
        new File(draftDir(ctx), emotion + ".webp").delete();
    }

    /** Bytes do rascunho p/ criar o mascote (revalidados na criação). */
    static synchronized java.util.Map<String, byte[]> draftGifs(Context ctx)
            throws Exception {
        java.util.Map<String, byte[]> gifs = new java.util.HashMap<>();
        for (String key : draftEmotions(ctx)) {
            gifs.put(key, readAll(draftFile(ctx, key)));
        }
        return gifs;
    }

    static synchronized void clearDraft(Context ctx) {
        deleteRecursively(draftDir(ctx));
    }

    /** Nome digitado e emoção aguardando a galeria, p/ a tela do
     *  criador voltar igual depois do seletor. */
    static synchronized void saveDraftState(Context ctx, String name,
                                            String pendingEmotion) {
        try {
            File d = draftDir(ctx);
            d.mkdirs();
            String clean = MascotCreator.cleanName(name);
            writeText(new File(d, "nome.txt"), clean == null ? "" : clean);
            writeText(new File(d, "pendente.txt"),
                    MascotEmotions.isEmotion(pendingEmotion)
                            ? pendingEmotion : "");
        } catch (Exception ignored) { }
    }

    static String draftName(Context ctx) {
        String name = readText(new File(draftDir(ctx), "nome.txt"));
        String clean = MascotCreator.cleanName(name);
        return clean == null ? "" : clean;
    }

    static String draftPendingEmotion(Context ctx) {
        String pending = readText(new File(draftDir(ctx), "pendente.txt"));
        return MascotEmotions.isEmotion(pending) ? pending : null;
    }

    private static void writeText(File f, String text) throws Exception {
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String readText(File f) {
        try {
            if (!f.isFile() || f.length() > 1024) return "";
            return new String(readAll(f), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            return "";
        }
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
                        "mascote-download-" + java.util.UUID.randomUUID()
                                + ".vcmascote");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    out.write(data);
                }
                try {
                    return installZip(host, tmp);
                } finally {
                    tmp.delete();
                }
            }
            if (!MascotPack.animationOk(data)) {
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
        return MascotCreator.slug(name);
    }

    private static File copyToTemp(MainActivity host, Uri uri, long max)
            throws Exception {
        File tmp = new File(host.getCacheDir(),
                "mascote-install-" + java.util.UUID.randomUUID() + ".tmp");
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
