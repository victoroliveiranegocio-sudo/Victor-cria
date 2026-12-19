package com.victor.victorcria;

import android.content.Context;
import android.net.Uri;
import android.content.ContentValues;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Backup completo do VICTOR CRIA: exporta data.json (perfil, pastas,
 * pranchetas, paletas, configurações, tempo de estudo) + arquivos de
 * imagens, livros e foto de perfil num único .zip, e restaura tudo
 * automaticamente a partir dele.
 */
public class BackupUtil {
    public static final String BACKUP_NAME = "victor-cria-backup.zip";

    /** Escopos de backup escolhidos pelo usuário ao salvar. */
    public static final int SCOPE_ALL = 0;    // todos os dados e configurações (100%)
    public static final int SCOPE_MEDIA = 1;  // apenas mídias
    public static final int SCOPE_SITES = 2;  // apenas sites e redes sociais

    public static String scopeLabel(int scope) {
        if (scope == SCOPE_MEDIA) return "Apenas mídias";
        if (scope == SCOPE_SITES) return "Apenas sites e redes sociais";
        return "Todos os dados e configurações";
    }

    public static String fileNameFor(int scope, boolean leve) {
        if (scope == SCOPE_MEDIA) return "victor-cria-backup-midias.zip";
        if (scope == SCOPE_SITES) return "victor-cria-backup-sites.zip";
        return leve ? "victor-cria-backup-leve.zip" : BACKUP_NAME;
    }

    private static String scopeKey(int scope) {
        if (scope == SCOPE_MEDIA) return "midias";
        if (scope == SCOPE_SITES) return "sites";
        return "todos";
    }

    /** Backup completo: dados + todas as mídias dentro do ZIP. */
    public static void exportBackup(Context ctx, OutputStream out) throws Exception {
        exportBackup(ctx, out, false);
    }

    /**
     * leve=true: ZIP pequeno, só com data.json (perfil, pastas, pranchetas,
     * posições e a ORIGEM de cada mídia: caminho local no celular/SD ou URL
     * no site) + foto de perfil. Na restauração, o app reimporta dos caminhos
     * locais e baixa de novo das URLs o que estiver faltando.
     */
    public static void exportBackup(Context ctx, OutputStream out, boolean leve) throws Exception {
        exportBackup(ctx, out, SCOPE_ALL, leve);
    }

    /**
     * Exporta no escopo escolhido. SCOPE_ALL = 100% do app (foto/capa de
     * perfil, paletas, pranchetas com arquivos, pastas/imagens, livros,
     * aulas, sites/redes salvos, tema, ordem do menu, posições de botões,
     * mascote, estudo, lixeira); leve troca as mídias pelos caminhos/URLs.
     * SCOPE_MEDIA = pastas/imagens, pranchetas, livros e lixeira de mídia
     * com os arquivos. SCOPE_SITES = links/redes salvos, histórico de
     * fontes, bancos de referência, grade dos sites e aulas favoritas
     * (links; login/senha dos sites não são exportados).
     * Todo ZIP leva backup.json dizendo o escopo, para a restauração
     * respeitar o arquivo e não apagar o resto num backup parcial.
     */
    public static void exportBackup(Context ctx, OutputStream out, int scope, boolean leve)
            throws Exception {
        File base = ctx.getFilesDir();
        File dataJson = new File(base, "data.json");
        if (!dataJson.exists()) throw new java.io.IOException("data.json não encontrado");
        org.json.JSONObject root = new org.json.JSONObject(new String(
                java.nio.file.Files.readAllBytes(dataJson.toPath()),
                java.nio.charset.StandardCharsets.UTF_8));
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            // mídias já são comprimidas: recomprimir só gasta CPU/bateria
            zip.setLevel(0);
            org.json.JSONObject manifest = new org.json.JSONObject();
            manifest.put("app", "victor-cria");
            manifest.put("escopo", scopeKey(scope));
            manifest.put("leve", scope == SCOPE_ALL && leve);
            manifest.put("criadoEm", System.currentTimeMillis());
            addJson(zip, manifest, "backup.json");
            if (scope == SCOPE_SITES) {
                addJson(zip, sitesJson(ctx, root), "sites.json");
                return;
            }
            if (scope == SCOPE_MEDIA) {
                addJson(zip, subset(root, MEDIA_KEYS), "midias.json");
                addDir(zip, new File(base, "images"), "images");
                addDir(zip, new File(base, "books"), "books");
                return;
            }
            addFile(zip, dataJson, "data.json");
            addFile(zip, new File(base, "profile-photo.img"), "profile-photo.img");
            addFile(zip, new File(base, "profile-cover.img"), "profile-cover.img");
            addFile(zip, new File(base, "theme-photo.img"), "theme-photo.img");
            addPrefs(zip, ctx);
            if (!leve) {
                addDir(zip, new File(base, "images"), "images");
                addDir(zip, new File(base, "books"), "books");
            } else {
                // leve: mídia SEM origem não dá para reimportar/baixar de novo,
                // e livro copiado p/ dentro do app não tem URI — vão no ZIP.
                // Sem try/catch engolindo: se algo falhar aqui, o backup
                // inteiro falha em vez de sair incompleto dizendo sucesso
                {
                    java.util.Set<String> added = new java.util.HashSet<>();
                    org.json.JSONArray topics = root.optJSONArray("topics");
                    if (topics != null) for (int i = 0; i < topics.length(); i++) {
                        org.json.JSONArray imgs = topics.optJSONObject(i) == null ? null
                                : topics.optJSONObject(i).optJSONArray("images");
                        if (imgs == null) continue;
                        for (int j = 0; j < imgs.length(); j++) {
                            org.json.JSONObject img = imgs.optJSONObject(j);
                            if (img == null) continue;
                            String origin = img.optString("sourceOrigin", "");
                            String file = img.optString("file", "");
                            if (origin.isEmpty() && !file.isEmpty() && added.add(file)) {
                                addRequiredFile(zip, new File(new File(base, "images"), file), "images/" + file);
                            }
                        }
                    }
                    org.json.JSONArray trash = root.optJSONArray("trashImages");
                    if (trash != null) for (int i = 0; i < trash.length(); i++) {
                        org.json.JSONObject img = trash.optJSONObject(i) == null ? null
                                : trash.optJSONObject(i).optJSONObject("image");
                        if (img == null) continue;
                        String file = img.optString("file", "");
                        if (img.optString("sourceOrigin", "").isEmpty() && !file.isEmpty() && added.add(file)) {
                            addRequiredFile(zip, new File(new File(base, "images"), file), "images/" + file);
                        }
                    }
                    org.json.JSONArray trashTopics = root.optJSONArray("trashTopics");
                    if (trashTopics != null) for (int i = 0; i < trashTopics.length(); i++) {
                        org.json.JSONObject tt = trashTopics.optJSONObject(i);
                        org.json.JSONArray imgs = tt == null || tt.optJSONObject("topic") == null
                                ? null : tt.optJSONObject("topic").optJSONArray("images");
                        if (imgs == null) continue;
                        for (int j = 0; j < imgs.length(); j++) {
                            org.json.JSONObject img = imgs.optJSONObject(j);
                            if (img == null) continue;
                            String file = img.optString("file", "");
                            if (img.optString("sourceOrigin", "").isEmpty()
                                    && !file.isEmpty() && added.add(file)) {
                                addRequiredFile(zip, new File(new File(base, "images"), file), "images/" + file);
                            }
                        }
                    }
                    java.util.Set<String> addedBooks = new java.util.HashSet<>();
                    org.json.JSONArray books = root.optJSONArray("books");
                    if (books != null) for (int i = 0; i < books.length(); i++) {
                        org.json.JSONObject book = books.optJSONObject(i);
                        if (book == null) continue;
                        String file = book.optString("file", "");
                        if (book.optString("uri", "").isEmpty() && !file.isEmpty() && addedBooks.add(file)) {
                            addRequiredFile(zip, new File(new File(base, "books"), file), "books/" + file);
                        }
                    }
                    org.json.JSONArray trashBooks = root.optJSONArray("trashBooks");
                    if (trashBooks != null) for (int i = 0; i < trashBooks.length(); i++) {
                        org.json.JSONObject tb = trashBooks.optJSONObject(i);
                        org.json.JSONObject book = tb == null ? null : tb.optJSONObject("book");
                        if (book == null) continue;
                        String file = book.optString("file", "");
                        if (book.optString("uri", "").isEmpty() && !file.isEmpty() && addedBooks.add(file)) {
                            addRequiredFile(zip, new File(new File(base, "books"), file), "books/" + file);
                        }
                    }
                }
            }
        }
    }

    /** Chaves do data.json que são mídia (pastas, pranchetas, livros). */
    private static final String[] MEDIA_KEYS = {
            "topics", "boards", "books", "booksFolderUri", "booksFolderName",
            "trashImages", "trashTopics", "trashBoards", "trashBooks",
            "excludedBookIds"};

    private static org.json.JSONObject subset(org.json.JSONObject root, String[] keys)
            throws Exception {
        org.json.JSONObject out = new org.json.JSONObject();
        for (String k : keys) if (root.has(k)) out.put(k, root.get(k));
        return out;
    }

    private static void addJson(ZipOutputStream zip, org.json.JSONObject json, String name)
            throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** Sites/redes: links salvos, histórico de fontes e referências. */
    private static org.json.JSONObject sitesJson(Context ctx, org.json.JSONObject root) throws Exception {
        org.json.JSONObject out = subset(root, new String[]{
                "socialLinks", "pinterestUrl", "socialDenseGrid", "favoriteLessons"});
        // histórico de links: fonte (URL) de cada imagem baixada dos sites
        org.json.JSONArray history = new org.json.JSONArray();
        collectHistory(root.optJSONArray("topics"), history, false);
        org.json.JSONArray trashTopics = root.optJSONArray("trashTopics");
        if (trashTopics != null) {
            org.json.JSONArray wrapped = new org.json.JSONArray();
            for (int i = 0; i < trashTopics.length(); i++) {
                org.json.JSONObject tt = trashTopics.optJSONObject(i);
                if (tt != null && tt.optJSONObject("topic") != null) {
                    wrapped.put(tt.optJSONObject("topic"));
                }
            }
            collectHistory(wrapped, history, true);
        }
        // imagens na lixeira tambem guardam a fonte
        org.json.JSONArray trashImages = root.optJSONArray("trashImages");
        if (trashImages != null) {
            org.json.JSONArray wrappedImgs = new org.json.JSONArray();
            org.json.JSONObject holder = new org.json.JSONObject();
            org.json.JSONArray holderImgs = new org.json.JSONArray();
            for (int i = 0; i < trashImages.length(); i++) {
                org.json.JSONObject ti = trashImages.optJSONObject(i);
                if (ti != null && ti.optJSONObject("image") != null) {
                    holderImgs.put(ti.optJSONObject("image"));
                }
            }
            holder.put("name", "Lixeira");
            holder.put("images", holderImgs);
            wrappedImgs.put(holder);
            collectHistory(wrappedImgs, history, true);
        }
        out.put("historico", history);
        // onde parou nos bancos de referencia (lasturl_*), sem cookies/senhas
        org.json.JSONObject lastPages = new org.json.JSONObject();
        for (java.util.Map.Entry<String, ?> e : ctx.getSharedPreferences(
                "victorcria_ui", Context.MODE_PRIVATE).getAll().entrySet()) {
            if (e.getKey().startsWith("lasturl_") && e.getValue() instanceof String) {
                lastPages.put(e.getKey(), e.getValue());
            }
        }
        out.put("ultimasPaginas", lastPages);
        // bancos de referência prontos (os mesmos da aba Perfil)
        String[][] refs = {
            {"🧍 Poses gestuais", "https://www.posemaniacs.com/"},
            {"✋ Mãos e anatomia", "https://www.pinterest.com/search/pins/?q=hand%20anatomy%20reference"},
            {"🙂 Rostos e expressões", "https://www.pinterest.com/search/pins/?q=face%20expressions%20reference%20drawing"},
            {"🦴 Anatomia humana", "https://www.pinterest.com/search/pins/?q=human%20anatomy%20reference%20art"},
            {"👗 Roupas e dobras", "https://www.pinterest.com/search/pins/?q=clothing%20folds%20reference%20drawing"},
            {"🏙️ Perspectiva e cenários", "https://www.pinterest.com/search/pins/?q=perspective%20background%20reference%20anime"}};
        org.json.JSONArray banks = new org.json.JSONArray();
        for (String[] r : refs) {
            org.json.JSONObject b = new org.json.JSONObject();
            b.put("name", r[0]);
            b.put("url", r[1]);
            banks.put(b);
        }
        out.put("bancosReferencia", banks);
        return out;
    }

    private static void collectHistory(org.json.JSONArray topics,
                                       org.json.JSONArray history, boolean trash) {
        if (topics == null) return;
        for (int i = 0; i < topics.length(); i++) {
            org.json.JSONObject topic = topics.optJSONObject(i);
            org.json.JSONArray imgs = topic == null ? null : topic.optJSONArray("images");
            if (imgs == null) continue;
            for (int j = 0; j < imgs.length(); j++) {
                org.json.JSONObject img = imgs.optJSONObject(j);
                if (img == null) continue;
                String origin = img.optString("sourceOrigin", "");
                if (!origin.startsWith("web:")) continue;
                try {
                    org.json.JSONObject h = new org.json.JSONObject();
                    h.put("pasta", topic.optString("name", ""));
                    h.put("arquivo", img.optString("file", ""));
                    h.put("url", origin.substring(4));
                    h.put("lixeira", trash);
                    history.put(h);
                } catch (Exception ignored) { }
            }
        }
    }

    /** Tema, ordem do menu e posições dos botões vivem em SharedPreferences. */
    private static void addPrefs(ZipOutputStream zip, Context ctx) throws Exception {
        // sem engolir exceção: preferência que não entrou no ZIP não pode
        // virar backup "completo" silenciosamente incompleto
        {
            org.json.JSONObject root = new org.json.JSONObject();
            for (String name : new String[]{"victorcria", "victorcria_ui", "victorcria_aparencia"}) {
                org.json.JSONObject o = new org.json.JSONObject();
                for (java.util.Map.Entry<String, ?> e
                        : ctx.getSharedPreferences(name, Context.MODE_PRIVATE).getAll().entrySet()) {
                    Object v = e.getValue();
                    org.json.JSONObject entry = new org.json.JSONObject();
                    if (v instanceof String) { entry.put("t", "s"); entry.put("v", v); }
                    else if (v instanceof Boolean) { entry.put("t", "b"); entry.put("v", v); }
                    else if (v instanceof Integer) { entry.put("t", "i"); entry.put("v", v); }
                    else if (v instanceof Long) { entry.put("t", "l"); entry.put("v", v); }
                    else if (v instanceof Float) { entry.put("t", "f"); entry.put("v", ((Float) v).doubleValue()); }
                    else if (v instanceof java.util.Set) {
                        entry.put("t", "ss");
                        entry.put("v", new org.json.JSONArray((java.util.Set<?>) v));
                    } else continue;
                    o.put(e.getKey(), entry);
                }
                root.put(name, o);
            }
            byte[] bytes = root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            zip.putNextEntry(new ZipEntry("prefs.json"));
            zip.write(bytes);
            zip.closeEntry();
        }
    }

    /** Tipo esperado ("s"/"b"/"i"/"f") de cada chave conhecida, ou null
     *  para chave desconhecida — backup editado/corrompido não injeta
     *  preferência com tipo errado que depois derruba a leitura. */
    private static String knownPrefType(String file, String key) {
        if ("victorcria".equals(file)) {
            if (key.equals("theme_bg") || key.equals("theme_surface")
                    || key.equals("theme_accent") || key.equals("menu_order")) return "s";
            if (key.equals("theme_photo")) return "b";
            if (key.equals("theme_photo_blur")) return "i";
        } else if ("victorcria_ui".equals(file)) {
            if (key.equals("accessibility")) return "b";
            if (key.startsWith("lasturl_")) return "s"; // inclui lasturl_v2_
            if (key.startsWith("tabscroll_v2_")) return "i";
            if (key.startsWith("toggle_")
                    && (key.endsWith("_x") || key.endsWith("_y"))) return "f";
        } else if ("victorcria_aparencia".equals(file)) {
            if (key.equals("shape") || key.equals("icon") || key.equals("font")
                    || key.equals("folder") || key.equals("transition")
                    || key.equals("preset") || key.equals("backdrop")
                    || key.equals("splash_clock") || key.equals("backdrop_blur")
                    || key.equals("backdrop_blur_level")) return "i";
        }
        return null;
    }

    private static void applyPrefs(Context ctx, File prefsFile) throws Exception {
        String json = new String(java.nio.file.Files.readAllBytes(prefsFile.toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        org.json.JSONObject root = new org.json.JSONObject(json);
        // valida tudo antes de mexer: prefs.json malformado não limpa as
        // preferências atuais nem aplica metade
        java.util.Map<String, java.util.Map<String, Object>> validated =
                new java.util.LinkedHashMap<>();
        for (String name : new String[]{"victorcria", "victorcria_ui", "victorcria_aparencia"}) {
            org.json.JSONObject o = root.optJSONObject(name);
            if (o == null) continue;
            java.util.Map<String, Object> values = new java.util.LinkedHashMap<>();
            java.util.Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                String expected = knownPrefType(name, k);
                if (expected == null) continue; // chave desconhecida: ignora
                org.json.JSONObject entry = o.optJSONObject(k);
                if (entry == null || !expected.equals(entry.optString("t", ""))) {
                    continue; // tipo declarado difere do conhecido: ignora
                }
                Object v = entry.opt("v");
                // e o valor precisa ser mesmo daquele tipo no JSON
                if ("s".equals(expected) && v instanceof String) {
                    values.put(k, v);
                } else if ("b".equals(expected) && v instanceof Boolean) {
                    values.put(k, v);
                } else if ("i".equals(expected) && v instanceof Number
                        && ((Number) v).doubleValue() == Math.floor(((Number) v).doubleValue())
                        && ((Number) v).longValue() >= Integer.MIN_VALUE
                        && ((Number) v).longValue() <= Integer.MAX_VALUE) {
                    values.put(k, ((Number) v).intValue());
                } else if ("f".equals(expected) && v instanceof Number
                        && Double.isFinite(((Number) v).doubleValue())) {
                    values.put(k, ((Number) v).floatValue());
                }
            }
            validated.put(name, values);
        }
        for (java.util.Map.Entry<String, java.util.Map<String, Object>> file
                : validated.entrySet()) {
            android.content.SharedPreferences.Editor ed =
                    ctx.getSharedPreferences(file.getKey(), Context.MODE_PRIVATE).edit();
            ed.clear(); // backup de todos substitui as preferencias, nao mescla
            for (java.util.Map.Entry<String, Object> e : file.getValue().entrySet()) {
                Object v = e.getValue();
                if (v instanceof String) ed.putString(e.getKey(), (String) v);
                else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
                else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
            }
            // commit síncrono: restauração não pode "terminar" com a
            // gravação ainda pendente (kill perderia as preferências)
            if (!ed.commit()) {
                throw new java.io.IOException(
                        "Não consegui gravar as preferências restauradas");
            }
        }
    }

    private static void addDir(ZipOutputStream zip, File dir, String prefix) throws Exception {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            // temporário/.old de restauração interrompida não vira mídia
            // do backup (nomes reais são UUID.ext, nunca terminam assim)
            if (f.isFile() && !f.getName().endsWith(".tmp-restore")
                    && !f.getName().matches(".*\\.old(-[0-9]+)?")) {
                addFile(zip, f, prefix + "/" + f.getName());
            }
        }
    }

    /** Mídia referenciada e sem origem para reimportar: se o arquivo não
     *  está no aparelho, o backup falharia calado e incompleto — melhor
     *  falhar o backup inteiro e avisar. */
    private static void addRequiredFile(ZipOutputStream zip, File f, String name)
            throws Exception {
        if (!f.exists() || f.length() == 0) {
            throw new java.io.IOException(
                    "Mídia sem origem faltando no aparelho: " + name);
        }
        addFile(zip, f, name);
    }

    private static void addFile(ZipOutputStream zip, File f, String name) throws Exception {
        if (!f.exists()) return;
        zip.putNextEntry(new ZipEntry(name));
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) > 0) zip.write(buf, 0, n);
        }
        zip.closeEntry();
    }

    /**
     * Restaura respeitando o escopo do arquivo (backup.json): "todos"
     * substitui tudo (backups antigos, sem manifesto, são "todos");
     * "midias"/"sites" mexem só na sua parte e não apagam o resto.
     * Devolve quantos arquivos havia no ZIP.
     */
    public static int importBackup(Context ctx, InputStream in) throws Exception {
        File base = ctx.getFilesDir();
        // valida primeiro numa pasta temporaria: ZIP estranho/truncado nao
        // destroi os dados atuais. O stream e gravado em arquivo e aberto
        // com ZipFile (exige o diretorio central do fim do ZIP): download
        // cortado no meio e recusado em vez de restaurar pela metade.
        File tmpDir = new File(base, "restore-tmp");
        File tmpZip = new File(base, "restore-tmp.zip");
        deleteRecursively(tmpDir);
        tmpZip.delete();
        tmpDir.mkdirs();
        try {
            try (FileOutputStream out = new FileOutputStream(tmpZip)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            int count = 0;
            String tmpCanon = tmpDir.getCanonicalPath() + File.separator;
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(tmpZip)) {
                long totalSize = 0;
                java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    if (!e.isDirectory() && e.getSize() > 0) totalSize += e.getSize();
                }
                if (totalSize > base.getUsableSpace()) {
                    throw new java.io.IOException("Sem espaco livre para restaurar esse backup");
                }
                entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    String name = e.getName();
                    if (e.isDirectory()) continue;
                    File dest = new File(tmpDir, name);
                    // zip-slip: caminho absoluto ou com .. fora da pasta temporaria
                    if (!dest.getCanonicalPath().startsWith(tmpCanon)) continue;
                    File parent = dest.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (InputStream zin = zip.getInputStream(e);
                         FileOutputStream out = new FileOutputStream(dest)) {
                        byte[] buf = new byte[65536]; int n;
                        while ((n = zin.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    count++;
                }
            }
            int scope = detectScope(tmpDir);
            if (count == 0 || scope < 0) {
                throw new java.io.IOException("ZIP sem dados do Victor Cria: não é um backup");
            }
            if (scope == SCOPE_MEDIA) restoreMedia(ctx, base, tmpDir);
            else if (scope == SCOPE_SITES) restoreSites(ctx, base, tmpDir);
            else restoreAll(ctx, base, tmpDir);
            return count;
        } finally {
            deleteRecursively(tmpDir);
            tmpZip.delete();
        }
    }

    private static int detectScope(File tmpDir) {
        File manifest = new File(tmpDir, "backup.json");
        if (manifest.exists()) {
            try {
                String escopo = readJson(manifest).optString("escopo", "");
                if ("midias".equals(escopo)) return SCOPE_MEDIA;
                if ("sites".equals(escopo)) return SCOPE_SITES;
                if ("todos".equals(escopo)) return SCOPE_ALL;
            } catch (Exception ignored) { }
        }
        if (new File(tmpDir, "data.json").exists()) return SCOPE_ALL;
        if (new File(tmpDir, "midias.json").exists()) return SCOPE_MEDIA;
        if (new File(tmpDir, "sites.json").exists()) return SCOPE_SITES;
        return -1;
    }

    private static org.json.JSONObject readJson(File f) throws Exception {
        return new org.json.JSONObject(new String(
                java.nio.file.Files.readAllBytes(f.toPath()),
                java.nio.charset.StandardCharsets.UTF_8));
    }

    /** data.json atual; esqueleto válido se o app ainda está vazio. */
    private static org.json.JSONObject currentData(File base) throws Exception {
        File data = new File(base, "data.json");
        if (!data.exists()) {
            org.json.JSONObject skeleton = new org.json.JSONObject();
            skeleton.put("topics", new org.json.JSONArray());
            skeleton.put("boards", new org.json.JSONArray());
            skeleton.put("palettes", new org.json.JSONArray());
            skeleton.put("books", new org.json.JSONArray());
            org.json.JSONObject profile = new org.json.JSONObject();
            profile.put("name", "");
            profile.put("focus", "");
            profile.put("studyItems", new org.json.JSONArray());
            skeleton.put("profile", profile);
            skeleton.put("socialLinks", new org.json.JSONArray());
            return skeleton;
        }
        return readJson(data); // corrompido: lança e nada é sobrescrito
    }

    private static void writeData(File base, org.json.JSONObject data) throws Exception {
        File tmp = new File(base, "data.json.tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        // troca via tmp+.old: nunca trunca o data.json atual escrevendo
        // direto nele se o rename simples falhar
        moveFile(tmp, new File(base, "data.json"));
    }

    private static void restoreAll(Context ctx, File base, File tmpDir) throws Exception {
        File dataFile = new File(tmpDir, "data.json");
        if (!dataFile.exists()) {
            throw new java.io.IOException("Backup de todos os dados sem data.json");
        }
        org.json.JSONObject parsed = readJson(dataFile);
        if (parsed.optJSONArray("topics") == null || parsed.optJSONArray("boards") == null
                || parsed.optJSONObject("profile") == null) {
            throw new java.io.IOException("data.json sem a estrutura do Victor Cria");
        }
        boolean leve = false;
        boolean hasManifest = new File(tmpDir, "backup.json").exists();
        if (hasManifest) {
            try { leve = readJson(new File(tmpDir, "backup.json")).optBoolean("leve", false); }
            catch (Exception ignored) { }
        }
        // arquivos primeiro, data.json depois, preferencias por ultimo.
        // Cada destino substituído guarda o anterior em .old ATÉ O FIM da
        // restauração inteira: se qualquer passo falhar, tudo volta ao
        // estado anterior em vez de misturar backup novo com resto velho.
        // Backup completo substitui imagens/livros (sem deixar orfaos de
        // um estado anterior); o leve mescla, pois as midias ja presentes
        // no aparelho sao justamente o que ele reaproveita.
        java.util.List<File[]> rollback = new java.util.ArrayList<>();
        try {
            moveMediaDir(new File(tmpDir, "images"), new File(base, "images"),
                    hasManifest && !leve, rollback);
            moveMediaDir(new File(tmpDir, "books"), new File(base, "books"),
                    hasManifest && !leve, rollback);
            // foto/capa ausentes no backup nao herdam as atuais sobre dados novos
            restoreOptionalFile(tmpDir, base, "profile-photo.img", rollback);
            restoreOptionalFile(tmpDir, base, "profile-cover.img", rollback);
            // foto do tema idem: ausente no backup nao herda a atual
            restoreOptionalFile(tmpDir, base, "theme-photo.img", rollback);
            moveFile(dataFile, new File(base, "data.json"), rollback);
            File prefsFile = new File(tmpDir, "prefs.json");
            if (prefsFile.exists()) applyPrefs(ctx, prefsFile);
        } catch (Exception | Error e) {
            rollbackAll(rollback);
            throw e;
        }
        discardOld(rollback); // deu tudo certo: agora sim apaga os .old
    }

    /** Arquivo que pode não vir no backup: presente substitui, ausente
     *  remove o atual — nos dois casos o anterior fica em .old até o fim. */
    private static void restoreOptionalFile(File tmpDir, File base, String name,
                                            java.util.List<File[]> rollback)
            throws Exception {
        File from = new File(tmpDir, name);
        File to = new File(base, name);
        if (from.exists()) {
            moveFile(from, to, rollback);
        } else if (to.exists()) {
            File old = unusedOldSibling(to);
            if (!to.renameTo(old)) {
                throw new java.io.IOException("Não consegui remover " + name);
            }
            rollback.add(new File[]{to, old});
        }
    }

    /** Desfaz substituições na ordem inversa: apaga o novo, volta o .old. */
    private static void rollbackAll(java.util.List<File[]> rollback) {
        for (int i = rollback.size() - 1; i >= 0; i--) {
            File dest = rollback.get(i)[0];
            File old = rollback.get(i)[1];
            deleteRecursively(dest);
            if (old != null && old.exists()) old.renameTo(dest);
        }
    }

    private static void discardOld(java.util.List<File[]> rollback) {
        for (File[] pair : rollback) {
            if (pair[1] != null) deleteRecursively(pair[1]);
        }
    }

    /** Nome .old livre ao lado do destino (não apaga .old de uma
     *  restauração anterior interrompida, que pode ser a única cópia). */
    private static File unusedOldSibling(File to) {
        File parent = to.getParentFile();
        File old = new File(parent, to.getName() + ".old");
        for (int i = 1; old.exists(); i++) {
            old = new File(parent, to.getName() + ".old-" + i);
        }
        return old;
    }

    /** Move uma pasta de midia; replace=true troca a pasta inteira.
     *  Com rollback != null, a pasta antiga fica em .old até o chamador
     *  confirmar o sucesso de tudo (discardOld) ou desfazer. */
    private static void moveMediaDir(File from, File to, boolean replace,
                                     java.util.List<File[]> rollback) throws Exception {
        if (!replace) {
            // mescla (backup leve): cada arquivo entra via tmp+.old, sem
            // apagar o destino antes da cópia dar certo
            to.mkdirs();
            if (from.isDirectory()) moveRecursively(from, to);
            return;
        }
        File old = null;
        if (to.exists()) {
            old = unusedOldSibling(to);
            if (!to.renameTo(old)) {
                throw new java.io.IOException(
                        "Não consegui guardar a pasta atual: " + to.getName());
            }
        }
        try {
            to.mkdirs();
            if (from.isDirectory()) moveRecursively(from, to);
        } catch (Exception | Error e) {
            deleteRecursively(to);
            if (old != null) old.renameTo(to);
            throw e;
        }
        if (rollback != null) {
            rollback.add(new File[]{to, old});
        } else if (old != null) {
            deleteRecursively(old);
        }
    }

    private static void moveFile(File from, File to) throws Exception {
        moveFile(from, to, null);
    }

    /** Move sem nunca apagar o destino antes: o novo entra primeiro num
     *  temporário ao lado, o atual vira .old, o temporário renomeia para
     *  o destino e só então o .old é descartado (ou guardado no rollback
     *  até o fim da restauração). Falha em qualquer ponto restaura o .old. */
    private static void moveFile(File from, File to,
                                 java.util.List<File[]> rollback) throws Exception {
        if (!from.exists()) {
            throw new java.io.IOException("Arquivo de origem sumiu: " + from.getName());
        }
        File parent = to.getParentFile();
        if (parent != null) parent.mkdirs();
        File tmp = new File(parent, to.getName() + ".tmp-restore");
        tmp.delete(); // temporário nosso de uma tentativa interrompida
        File old = null;
        try {
            if (!from.renameTo(tmp)) {
                try (FileInputStream fis = new FileInputStream(from);
                     FileOutputStream fos = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = fis.read(buf)) > 0) fos.write(buf, 0, n);
                }
            }
            if (to.exists()) {
                old = unusedOldSibling(to);
                if (!to.renameTo(old)) {
                    throw new java.io.IOException(
                            "Não consegui guardar o arquivo atual: " + to.getName());
                }
            }
            if (!tmp.renameTo(to)) {
                throw new java.io.IOException(
                        "Não consegui instalar o arquivo restaurado: " + to.getName());
            }
        } catch (Exception | Error e) {
            tmp.delete();
            if (old != null && old.exists() && !to.exists()) old.renameTo(to);
            throw e;
        }
        from.delete(); // só sobra no caminho de cópia; no rename já foi
        if (rollback != null) {
            rollback.add(new File[]{to, old});
        } else if (old != null) {
            deleteRecursively(old);
        }
    }

    /** Só mídias: troca pastas/pranchetas/livros e arquivos; resto fica. */
    private static void restoreMedia(Context ctx, File base, File tmpDir) throws Exception {
        File mediaFile = new File(tmpDir, "midias.json");
        if (!mediaFile.exists()) {
            throw new java.io.IOException("Backup de mídias sem midias.json");
        }
        org.json.JSONObject media = readJson(mediaFile);
        if (media.optJSONArray("topics") == null || media.optJSONArray("boards") == null) {
            throw new java.io.IOException("midias.json sem a estrutura do Victor Cria");
        }
        org.json.JSONObject current = currentData(base);
        for (String k : MEDIA_KEYS) {
            if (media.has(k)) current.put(k, media.get(k));
        }
        // arquivos primeiro: se falhar no meio, o data.json antigo continua.
        // O escopo e dono das pastas de midia: substitui, sem orfaos do
        // estado anterior voltando nos proximos backups.
        // .old das pastas só sai depois que o data.json novo também
        // entrou; falha em qualquer passo volta tudo
        java.util.List<File[]> rollback = new java.util.ArrayList<>();
        try {
            moveMediaDir(new File(tmpDir, "images"), new File(base, "images"),
                    true, rollback);
            moveMediaDir(new File(tmpDir, "books"), new File(base, "books"),
                    true, rollback);
            writeData(base, current);
        } catch (Exception | Error e) {
            rollbackAll(rollback);
            throw e;
        }
        discardOld(rollback);
    }

    /** Só sites/redes: mescla links/histórico; nada do resto é apagado. */
    private static void restoreSites(Context ctx, File base, File tmpDir) throws Exception {
        File sitesFile = new File(tmpDir, "sites.json");
        if (!sitesFile.exists()) {
            throw new java.io.IOException("Backup de sites sem sites.json");
        }
        org.json.JSONObject sites = readJson(sitesFile);
        org.json.JSONObject current = currentData(base);

        org.json.JSONArray links = current.optJSONArray("socialLinks");
        if (links == null) links = new org.json.JSONArray();
        org.json.JSONArray incoming = sites.optJSONArray("socialLinks");
        if (incoming != null) for (int i = 0; i < incoming.length(); i++) {
            org.json.JSONObject link = incoming.optJSONObject(i);
            if (link == null || link.optString("url", "").isEmpty()) continue;
            org.json.JSONObject found = null;
            for (int j = 0; j < links.length(); j++) {
                org.json.JSONObject cur = links.optJSONObject(j);
                if (cur != null && ((!link.optString("id", "").isEmpty()
                                && link.optString("id", "").equals(cur.optString("id", "")))
                        || link.optString("url", "").equals(cur.optString("url", "")))) {
                    found = cur;
                    break;
                }
            }
            if (found == null) links.put(link);
            else {
                if (!link.optString("name", "").isEmpty()) found.put("name", link.optString("name"));
                if (!link.optString("lastUrl", "").isEmpty()) {
                    found.put("lastUrl", link.optString("lastUrl"));
                }
            }
        }
        current.put("socialLinks", links);

        if (!sites.optString("pinterestUrl", "").isEmpty()) {
            current.put("pinterestUrl", sites.optString("pinterestUrl"));
        }
        org.json.JSONObject grid = sites.optJSONObject("socialDenseGrid");
        if (grid != null) {
            org.json.JSONObject curGrid = current.optJSONObject("socialDenseGrid");
            if (curGrid == null) curGrid = new org.json.JSONObject();
            java.util.Iterator<String> keys = grid.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                curGrid.put(k, grid.optInt(k, 2));
            }
            current.put("socialDenseGrid", curGrid);
        }
        org.json.JSONArray lessons = current.optJSONArray("favoriteLessons");
        if (lessons == null) lessons = new org.json.JSONArray();
        org.json.JSONArray inLessons = sites.optJSONArray("favoriteLessons");
        if (inLessons != null) for (int i = 0; i < inLessons.length(); i++) {
            org.json.JSONObject lesson = inLessons.optJSONObject(i);
            if (lesson == null) continue;
            boolean exists = false;
            for (int j = 0; j < lessons.length(); j++) {
                org.json.JSONObject cur = lessons.optJSONObject(j);
                if (cur != null && !lesson.optString("videoId", "").isEmpty()
                        && lesson.optString("videoId", "")
                        .equals(cur.optString("videoId", ""))) { exists = true; break; }
            }
            if (!exists) lessons.put(lesson);
        }
        current.put("favoriteLessons", lessons);

        // histórico: devolve a fonte às imagens que ainda estão no app
        org.json.JSONArray history = sites.optJSONArray("historico");
        if (history != null) {
            java.util.Map<String, String> byFile = new java.util.HashMap<>();
            for (int i = 0; i < history.length(); i++) {
                org.json.JSONObject h = history.optJSONObject(i);
                if (h != null && !h.optString("arquivo", "").isEmpty()
                        && !h.optString("url", "").isEmpty()) {
                    byFile.put(h.optString("arquivo"), h.optString("url"));
                }
            }
            applyHistory(current.optJSONArray("topics"), byFile);
            org.json.JSONArray trashTopics = current.optJSONArray("trashTopics");
            if (trashTopics != null) {
                org.json.JSONArray wrapped = new org.json.JSONArray();
                for (int i = 0; i < trashTopics.length(); i++) {
                    org.json.JSONObject tt = trashTopics.optJSONObject(i);
                    if (tt != null && tt.optJSONObject("topic") != null) {
                        wrapped.put(tt.optJSONObject("topic"));
                    }
                }
                applyHistory(wrapped, byFile);
            }
            org.json.JSONArray trashImages = current.optJSONArray("trashImages");
            if (trashImages != null) {
                org.json.JSONArray wrappedImgs = new org.json.JSONArray();
                org.json.JSONObject holder = new org.json.JSONObject();
                org.json.JSONArray holderImgs = new org.json.JSONArray();
                for (int i = 0; i < trashImages.length(); i++) {
                    org.json.JSONObject ti = trashImages.optJSONObject(i);
                    if (ti != null && ti.optJSONObject("image") != null) {
                        holderImgs.put(ti.optJSONObject("image"));
                    }
                }
                try {
                    holder.put("images", holderImgs);
                } catch (Exception ignored) { }
                wrappedImgs.put(holder);
                applyHistory(wrappedImgs, byFile);
            }
        }
        org.json.JSONObject lastPages = sites.optJSONObject("ultimasPaginas");
        if (lastPages != null) {
            android.content.SharedPreferences.Editor ed = ctx.getSharedPreferences(
                    "victorcria_ui", Context.MODE_PRIVATE).edit();
            java.util.Iterator<String> keys = lastPages.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (k.startsWith("lasturl_") && lastPages.opt(k) instanceof String) {
                    ed.putString(k, lastPages.optString(k, ""));
                }
            }
            if (!ed.commit()) {
                throw new java.io.IOException(
                        "Não consegui gravar as páginas restauradas");
            }
        }
        writeData(base, current);
    }

    private static void applyHistory(org.json.JSONArray topics,
                                     java.util.Map<String, String> byFile) {
        if (topics == null) return;
        for (int i = 0; i < topics.length(); i++) {
            org.json.JSONObject topic = topics.optJSONObject(i);
            org.json.JSONArray imgs = topic == null ? null : topic.optJSONArray("images");
            if (imgs == null) continue;
            for (int j = 0; j < imgs.length(); j++) {
                org.json.JSONObject img = imgs.optJSONObject(j);
                if (img == null || !img.optString("sourceOrigin", "").isEmpty()) continue;
                String url = byFile.get(img.optString("file", ""));
                if (url != null) {
                    try { img.put("sourceOrigin", "web:" + url); } catch (Exception ignored) { }
                }
            }
        }
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursively(k);
        f.delete();
    }

    private static void moveRecursively(File from, File to) throws Exception {
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            File dest = new File(to, k.getName());
            if (k.isDirectory()) {
                dest.mkdirs();
                moveRecursively(k, dest);
            } else {
                // tmp+.old por arquivo: destino nunca é apagado antes
                // da cópia/rename do novo dar certo
                moveFile(k, dest);
            }
        }
    }

    /**
     * Backup automático na pasta pública Download/VICTOR CRIA do celular.
     * Essa pasta sobrevive à desinstalação do app: ao reinstalar, o backup
     * continua lá para restaurar. Retorna o caminho exibível ou null.
     */
    public static String autoBackupToPhone(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                String rel = Environment.DIRECTORY_DOWNLOADS + "/VICTOR CRIA";
                String tmpName = "victor-cria-backup.tmp.zip";
                // grava em temporário primeiro: se falhar, o backup anterior fica
                ctx.getContentResolver().delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                        new String[]{tmpName, rel + "/"});
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, tmpName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
                Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                try (OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                    exportBackup(ctx, out, true);
                } catch (Exception e) {
                    ctx.getContentResolver().delete(uri, null, null);
                    return null;
                }
                // sucesso: agora sim substitui o anterior
                ctx.getContentResolver().delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                        new String[]{BACKUP_NAME, rel + "/"});
                ContentValues rename = new ContentValues();
                rename.put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_NAME);
                ctx.getContentResolver().update(uri, rename, null, null);
                return "Download/VICTOR CRIA/" + BACKUP_NAME;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "VICTOR CRIA");
            dir.mkdirs();
            File f = new File(dir, BACKUP_NAME);
            File tmp = new File(dir, "victor-cria-backup.tmp.zip");
            try (OutputStream out = new FileOutputStream(tmp)) { exportBackup(ctx, out, true); }
            if (f.exists()) f.delete();
            if (!tmp.renameTo(f)) { tmp.delete(); return null; }
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    /** Procura o backup salvo na pasta Download/VICTOR CRIA do celular. */
    public static Uri findPhoneBackup(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                String rel = Environment.DIRECTORY_DOWNLOADS + "/VICTOR CRIA/";
                try (android.database.Cursor c = ctx.getContentResolver().query(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        new String[]{MediaStore.MediaColumns._ID},
                        MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                        new String[]{BACKUP_NAME, rel}, null)) {
                    if (c != null && c.moveToFirst()) {
                        return android.content.ContentUris.withAppendedId(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0));
                    }
                }
                return null;
            }
            File f = new File(new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "VICTOR CRIA"), BACKUP_NAME);
            return f.exists() ? Uri.fromFile(f) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Backup deixado na pasta externa do app (identificado ao abrir). */
    public static File findAutoBackup(Context ctx) {
        File ext = ctx.getExternalFilesDir(null);
        if (ext == null) return null;
        File f = new File(ext, BACKUP_NAME);
        return f.exists() ? f : null;
    }
}
