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
    /** Single-flight de backup: exportar/importar/auto-backup nunca rodam
     *  ao mesmo tempo (dois toques, Drive + local, restauração durante
     *  exportação misturariam estados). Reentrante: auto-backup e Drive
     *  chamam exportBackup por dentro. Quem chega com outro em curso
     *  recebe erro honesto em vez de enfileirar calado. */
    private static final java.util.concurrent.locks.ReentrantLock BACKUP_LOCK =
            new java.util.concurrent.locks.ReentrantLock();

    private static void lockBackup() throws java.io.IOException {
        if (!BACKUP_LOCK.tryLock()) {
            throw new java.io.IOException(
                    "Já tem um backup/restauração em andamento. Espera terminar.");
        }
    }

    public static void exportBackup(Context ctx, OutputStream out, int scope, boolean leve)
            throws Exception {
        lockBackup();
        try {
            exportBackupLocked(ctx, out, scope, leve);
        } finally {
            BACKUP_LOCK.unlock();
        }
    }

    private static void exportBackupLocked(Context ctx, OutputStream out, int scope, boolean leve)
            throws Exception {
        File base = ctx.getFilesDir();
        File dataJson = new File(base, "data.json");
        if (!dataJson.exists()) throw new java.io.IOException("data.json não encontrado");
        org.json.JSONObject root = readJson(dataJson);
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
                addSiteFavicons(zip, base);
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
            addInstalledThemes(zip, base);
            addInstalledIcons(zip, base);
            addInstalledMascots(zip, base);
            addAiBackgrounds(zip, base);
            addSiteFavicons(zip, base);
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
                            if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                                throw new java.io.IOException(
                                        "Nome de mídia inválido nos dados: " + file);
                            }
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
                        if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                            throw new java.io.IOException(
                                    "Nome de mídia inválido nos dados: " + file);
                        }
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
                            if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                                throw new java.io.IOException(
                                        "Nome de mídia inválido nos dados: " + file);
                            }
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
                        if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                            throw new java.io.IOException(
                                    "Nome de livro inválido nos dados: " + file);
                        }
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
                        if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                            throw new java.io.IOException(
                                    "Nome de livro inválido nos dados: " + file);
                        }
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

    /** Temas/fontes instalados ("+ fontes"): registry + arquivos de
     *  fonte. Registro apontando para arquivo ausente falha o backup
     *  em vez de sair incompleto dizendo sucesso. */
    private static void addInstalledThemes(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledThemes.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        org.json.JSONObject root = readJson(registry);
        org.json.JSONArray fonts = root.optJSONArray("fonts");
        if (fonts != null) for (int i = 0; i < fonts.length(); i++) {
            org.json.JSONObject o = fonts.optJSONObject(i);
            String file = o == null ? "" : o.optString("file", "");
            if (!FileUtil.isSafeFlatFileName(file)) {
                throw new java.io.IOException(
                        "Registro de temas com arquivo inválido: " + file);
            }
            addRequiredFile(zip, new File(dir, file), "themes/" + file);
        }
        addFile(zip, registry, "themes/registry.json");
    }

    /** Pacotes de ícones instalados ("+ ícones"): registry + PNG de
     *  cada glifo. Registro apontando para arquivo ausente falha o
     *  backup em vez de sair incompleto dizendo sucesso. */
    private static void addInstalledIcons(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledIconPacks.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        org.json.JSONArray packs = readJson(registry).optJSONArray("packs");
        if (packs != null) for (int i = 0; i < packs.length(); i++) {
            org.json.JSONObject o = packs.optJSONObject(i);
            String id = o == null ? "" : o.optString("id", "");
            if (!ThemePack.isSafeId(id)) {
                throw new java.io.IOException(
                        "Registro de ícones com pacote inválido: " + id);
            }
            org.json.JSONArray keys = o.optJSONArray("icons");
            if (keys != null) for (int k = 0; k < keys.length(); k++) {
                String key = keys.optString(k, "");
                if (IconPack.glyphForKey(key) < 0) {
                    throw new java.io.IOException(
                            "Registro de ícones com glifo inválido: " + key);
                }
                addRequiredFile(zip,
                        new File(new File(dir, id), key + ".png"),
                        "icons/" + id + "/" + key + ".png");
            }
        }
        addFile(zip, registry, "icons/registry.json");
    }

    /** Pacotes de mascote instalados ("+ mascotes"): registry +
     *  GIF de cada emoção. Registro apontando para arquivo ausente
     *  falha o backup em vez de sair incompleto dizendo sucesso. */
    private static void addInstalledMascots(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledMascotPacks.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        org.json.JSONArray packs = readJson(registry).optJSONArray("packs");
        if (packs != null) for (int i = 0; i < packs.length(); i++) {
            org.json.JSONObject o = packs.optJSONObject(i);
            String id = o == null ? "" : o.optString("id", "");
            if (!MascotPack.isSafeId(id)) {
                throw new java.io.IOException(
                        "Registro de mascotes com pacote inválido: " + id);
            }
            org.json.JSONArray emotions = o.optJSONArray("emotions");
            if (emotions != null) for (int k = 0; k < emotions.length(); k++) {
                String key = emotions.optString(k, "");
                if (!MascotEmotions.isEmotion(key)) {
                    throw new java.io.IOException(
                            "Registro de mascotes com emoção inválida: " + key);
                }
                File anim = InstalledMascotPacks.emotionFileIn(
                        new File(dir, id), key);
                if (anim == null) {
                    throw new java.io.IOException(
                            "Mascote sem arquivo da emoção: "
                                    + id + "/" + key);
                }
                addRequiredFile(zip, anim,
                        "mascotes/" + id + "/" + anim.getName());
            }
        }
        addFile(zip, registry, "mascotes/registry.json");
    }

    /** Fundos da pasta GERAÇÃO POR IA: registry + imagem de cada
     *  fundo instalado (pré-instalados são assets, não vão). Registro
     *  apontando para arquivo ausente falha o backup em vez de sair
     *  incompleto dizendo sucesso. */
    private static void addAiBackgrounds(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledAiBackgrounds.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        org.json.JSONArray items = readJson(registry).optJSONArray("items");
        if (items != null) for (int i = 0; i < items.length(); i++) {
            org.json.JSONObject o = items.optJSONObject(i);
            String id = o == null ? "" : o.optString("id", "");
            String file = o == null ? "" : o.optString("file", "");
            if (!AiBackgrounds.isSafeId(id)
                    || FileUtil.classifyBackupEntry("geracao-ia/" + file)
                            != FileUtil.ENTRY_AI_BG) {
                throw new java.io.IOException(
                        "Registro de fundos por IA inválido: " + id);
            }
            addRequiredFile(zip, new File(dir, file), "geracao-ia/" + file);
        }
        addFile(zip, registry, "geracao-ia/registry.json");
    }

    /** Favicons dos sites salvos: cache PNG por host. É cache
     *  recriável, então arquivo estranho é pulado — nunca derruba o
     *  backup nem entra nome fora da whitelist. */
    private static void addSiteFavicons(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, SiteFavicons.DIR);
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (!f.isFile()) continue;
            String name = f.getName();
            if (FileUtil.classifyBackupEntry("favicons/" + name)
                    != FileUtil.ENTRY_FAVICON) continue;
            if (f.length() == 0 || f.length() > SiteFavicon.MAX_ICON_BYTES) {
                continue;
            }
            addFile(zip, f, "favicons/" + name);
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
            if (key.equals("font_installed_id")
                    || key.equals("preset_installed_id")
                    || key.equals("icon_pack_installed_id")) return "s";
        }
        return null;
    }

    private static void applyPrefs(Context ctx, File prefsFile) throws Exception {
        org.json.JSONObject root = readJson(prefsFile);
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
        String dirCanon = dir.getCanonicalPath();
        for (File f : files) {
            // temporário/.old de restauração interrompida não vira mídia
            // do backup (nomes reais são UUID.ext, nunca terminam assim)
            if (!f.isFile() || f.getName().endsWith(".tmp-restore")
                    || f.getName().matches(".*\\.old(-[0-9]+)?")) {
                continue;
            }
            // só sai do app o que a restauração aceita de volta
            // (whitelist) e sem symlink apontando para fora da pasta.
            // Arquivo estranho NÃO é pulado calado (backup incompleto
            // dizendo sucesso): falha o backup e avisa. Oculto (.nomedia
            // e afins) não é mídia do app e fica de fora sem drama.
            if (f.getName().startsWith(".")) continue;
            if (FileUtil.classifyBackupEntry(prefix + "/" + f.getName())
                    == FileUtil.ENTRY_INVALID) {
                throw new java.io.IOException("Arquivo não reconhecido em "
                        + prefix + "/: " + f.getName()
                        + " — backup interrompido para não sair incompleto.");
            }
            File canonParent = f.getCanonicalFile().getParentFile();
            if (canonParent == null || !dirCanon.equals(canonParent.getPath())) {
                throw new java.io.IOException("Arquivo ligado para fora de "
                        + prefix + "/: " + f.getName());
            }
            addFile(zip, f, prefix + "/" + f.getName());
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
        lockBackup();
        try {
            return importBackupLocked(ctx, in);
        } finally {
            BACKUP_LOCK.unlock();
        }
    }

    private static int importBackupLocked(Context ctx, InputStream in) throws Exception {
        if (in == null) throw new java.io.IOException("sem acesso ao arquivo de backup");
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
            // teto na cópia do ZIP: nunca encher o disco até o fim nem
            // aceitar arquivo maior do que cabe extraído ao lado do atual
            long usable = base.getUsableSpace();
            long reserve = 32L * 1024 * 1024;
            long zipCap = Math.max(0, usable - reserve);
            if (zipCap <= 0) {
                throw new java.io.IOException("Sem espaço livre para restaurar esse backup");
            }
            long zipBytes = FileUtil.copyLimitedToFile(in, tmpZip, zipCap, null);
            if (zipBytes == 0) {
                throw new java.io.IOException("Arquivo de backup vazio");
            }
            int count = extractValidated(tmpZip, tmpDir, base);
            int scope = detectScope(tmpDir);
            if (count == 0 || scope < 0) {
                throw new java.io.IOException("ZIP sem dados do Victor Cria: não é um backup");
            }
            // estrutura e nomes conferidos ANTES de mexer em qualquer
            // dado atual: campo file com travessia ou contagem absurda
            // recusa o backup inteiro, sem tocar no que já está no app
            validateBackupJson(tmpDir, scope);
            if (scope == SCOPE_MEDIA) restoreMedia(ctx, base, tmpDir);
            else if (scope == SCOPE_SITES) restoreSites(ctx, base, tmpDir);
            else restoreAll(ctx, base, tmpDir);
            return count;
        } finally {
            // parcial nunca fica para trás (nem em erro/cancelamento)
            deleteRecursively(tmpDir);
            tmpZip.delete();
        }
    }

    /**
     * Valida o ZIP inteiro antes de extrair um byte sequer — contagem,
     * whitelist de nomes/tipos, duplicadas, tamanho declarado por
     * entrada, total x espaço livre e razão de compressão (zip bomb) —
     * e só então extrai contando os bytes reais (declarado mentiroso ou
     * CRC errado recusa tudo). Devolve quantos arquivos havia.
     */
    private static int extractValidated(File tmpZip, File tmpDir, File base)
            throws Exception {
        String tmpCanon = tmpDir.getCanonicalPath() + File.separator;
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(tmpZip)) {
            java.util.List<ZipEntry> entries = new java.util.ArrayList<>();
            java.util.Set<String> seen = new java.util.HashSet<>();
            long totalSize = 0;
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (e.isDirectory()) {
                    // pasta só as duas conhecidas; qualquer outra é estranha
                    if (!"images/".equals(name) && !"books/".equals(name)
                            && !"themes/".equals(name)
                            && !"icons/".equals(name)
                            && !"favicons/".equals(name)
                            && !"mascotes/".equals(name)
                            && !"geracao-ia/".equals(name)
                            && !name.matches("icons/[a-z0-9][a-z0-9-]{0,48}/")
                            && !name.matches("mascotes/[a-z0-9][a-z0-9-]{0,48}/")) {
                        throw new java.io.IOException(
                                "Backup com pasta estranha: " + name);
                    }
                    continue;
                }
                if (entries.size() >= FileUtil.MAX_BACKUP_ENTRIES) {
                    throw new java.io.IOException("Backup com arquivos demais (teto de "
                            + FileUtil.MAX_BACKUP_ENTRIES + ")");
                }
                int cls = FileUtil.classifyBackupEntry(name);
                if (cls == FileUtil.ENTRY_INVALID) {
                    // zip-slip, executável, subpasta, nome estranho:
                    // recusa o backup inteiro, nunca pula calado
                    throw new java.io.IOException(
                            "Backup com arquivo não permitido: " + name);
                }
                if (!seen.add(name)) {
                    throw new java.io.IOException(
                            "Backup com arquivo duplicado: " + name);
                }
                long size = e.getSize();
                long compressed = e.getCompressedSize();
                if (size < 0 || size > FileUtil.maxBytesForEntryClass(cls)) {
                    throw new java.io.IOException(
                            "Arquivo grande demais no backup: " + name);
                }
                if (size > 10L * 1024 * 1024 && compressed > 0
                        && size / compressed > FileUtil.MAX_ZIP_RATIO) {
                    throw new java.io.IOException(
                            "Backup suspeito (compressão absurda): " + name);
                }
                totalSize += size;
                if (totalSize < 0) {
                    throw new java.io.IOException("Backup grande demais");
                }
                entries.add(e);
            }
            if (entries.isEmpty()) return 0;
            // extraído + atual (rollback guarda o antigo) precisam caber
            if (totalSize > Math.max(0, base.getUsableSpace()
                    - 32L * 1024 * 1024)) {
                throw new java.io.IOException(
                        "Sem espaço livre para restaurar esse backup");
            }
            int count = 0;
            for (ZipEntry e : entries) {
                String name = e.getName();
                int cls = FileUtil.classifyBackupEntry(name);
                File dest = new File(tmpDir, name);
                // segunda trava, canônica, além da whitelist de nome
                if (!dest.getCanonicalPath().startsWith(tmpCanon)) {
                    throw new java.io.IOException(
                            "Backup com caminho fora da pasta: " + name);
                }
                File parent = dest.getParentFile();
                if (parent != null) parent.mkdirs();
                long written;
                try (InputStream zin = zip.getInputStream(e)) {
                    if (zin == null) {
                        throw new java.io.IOException(
                                "Não consegui ler do backup: " + name);
                    }
                    // teto = tamanho declarado: byte a mais recusa tudo;
                    // JSON ainda ganha fsync (é o que manda na restauração)
                    written = cls == FileUtil.ENTRY_JSON
                            ? FileUtil.copyLimitedToFile(zin, dest, e.getSize(), null)
                            : copyEntry(zin, dest, e.getSize());
                }
                if (written != e.getSize()) {
                    throw new java.io.IOException(
                            "Arquivo truncado no backup: " + name);
                }
                count++;
            }
            return count;
        }
    }

    private static long copyEntry(InputStream zin, File dest, long maxBytes)
            throws Exception {
        try (FileOutputStream out = new FileOutputStream(dest)) {
            return FileUtil.copyLimited(zin, out, maxBytes, null);
        }
    }

    /** Confere um ZIP de backup já em disco sem extrair (auto-backup e
     *  Drive): abre, tem manifesto/dados e toda entrada é da whitelist.
     *  Só depois disso o arquivo pode substituir o anterior/ser enviado. */
    public static void validateBackupZip(File zipFile) throws Exception {
        if (zipFile == null || !zipFile.isFile() || zipFile.length() == 0) {
            throw new java.io.IOException("Backup temporário vazio");
        }
        boolean hasData = false;
        int count = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(zipFile)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (++count > FileUtil.MAX_BACKUP_ENTRIES) {
                    throw new java.io.IOException("Backup com arquivos demais");
                }
                if (FileUtil.classifyBackupEntry(e.getName())
                        == FileUtil.ENTRY_INVALID || !seen.add(e.getName())) {
                    throw new java.io.IOException(
                            "Backup gerado com arquivo inválido: " + e.getName());
                }
                if (e.getSize() < 0) {
                    throw new java.io.IOException(
                            "Backup gerado incompleto: " + e.getName());
                }
                String n = e.getName();
                if (n.equals("data.json") || n.equals("midias.json")
                        || n.equals("sites.json")) {
                    hasData = true;
                }
            }
        }
        if (!hasData || count == 0) {
            throw new java.io.IOException("Backup gerado sem dados");
        }
    }

    /** Estrutura mínima + nomes de mídia/livro chapados e contagem com
     *  teto, conferidos antes de qualquer restauração mexer nos dados. */
    private static void validateBackupJson(File tmpDir, int scope) throws Exception {
        File jsonFile = new File(tmpDir, scope == SCOPE_MEDIA ? "midias.json"
                : scope == SCOPE_SITES ? "sites.json" : "data.json");
        if (!jsonFile.exists()) {
            throw new java.io.IOException("Backup sem " + jsonFile.getName());
        }
        org.json.JSONObject root = readJson(jsonFile);
        if (scope != SCOPE_SITES) {
            if (root.optJSONArray("topics") == null
                    || root.optJSONArray("boards") == null) {
                throw new java.io.IOException(
                        jsonFile.getName() + " sem a estrutura do Victor Cria");
            }
            if (scope == SCOPE_ALL && root.optJSONObject("profile") == null) {
                throw new java.io.IOException(
                        "data.json sem a estrutura do Victor Cria");
            }
        }
        if (scope == SCOPE_ALL) validateInstalledThemes(tmpDir);
        if (scope == SCOPE_ALL) validateInstalledIcons(tmpDir);
        if (scope == SCOPE_ALL) validateInstalledMascots(tmpDir);
        if (scope == SCOPE_ALL) validateAiBackgrounds(tmpDir);
        int[] items = {0};
        validateTopics(root.optJSONArray("topics"), items);
        org.json.JSONArray trashTopics = root.optJSONArray("trashTopics");
        if (trashTopics != null) {
            if (trashTopics.length() > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com itens demais");
            }
            for (int i = 0; i < trashTopics.length(); i++) {
                org.json.JSONObject tt = trashTopics.optJSONObject(i);
                if (tt != null && tt.optJSONObject("topic") != null) {
                    org.json.JSONArray wrapped = new org.json.JSONArray();
                    wrapped.put(tt.optJSONObject("topic"));
                    validateTopics(wrapped, items);
                }
            }
        }
        org.json.JSONArray trashImages = root.optJSONArray("trashImages");
        if (trashImages != null) {
            for (int i = 0; i < trashImages.length(); i++) {
                org.json.JSONObject ti = trashImages.optJSONObject(i);
                if (ti != null) validateMediaFile(
                        ti.optJSONObject("image"), items);
            }
        }
        validateBooks(root.optJSONArray("books"), items);
        org.json.JSONArray trashBooks = root.optJSONArray("trashBooks");
        if (trashBooks != null) {
            for (int i = 0; i < trashBooks.length(); i++) {
                org.json.JSONObject tb = trashBooks.optJSONObject(i);
                if (tb != null && tb.optJSONObject("book") != null) {
                    org.json.JSONArray wrapped = new org.json.JSONArray();
                    wrapped.put(tb.optJSONObject("book"));
                    validateBooks(wrapped, items);
                }
            }
        }
        // pranchetas referenciam imagens pelo mesmo campo file, se houver
        org.json.JSONArray boards = root.optJSONArray("boards");
        if (boards != null) {
            if (boards.length() > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com itens demais");
            }
            for (int i = 0; i < boards.length(); i++) {
                org.json.JSONObject board = boards.optJSONObject(i);
                if (board == null) continue;
                org.json.JSONArray imgs = board.optJSONArray("images");
                if (imgs != null) for (int j = 0; j < imgs.length(); j++) {
                    validateMediaFile(imgs.optJSONObject(j), items);
                }
                org.json.JSONArray nodes = board.optJSONArray("nodes");
                if (nodes != null) for (int j = 0; j < nodes.length(); j++) {
                    validateMediaFile(nodes.optJSONObject(j), items);
                }
            }
        }
    }

    /** Registro de temas instalados do backup: estrutura, IDs/nomes
     *  seguros e toda fonte referenciada presente no ZIP. Inválido
     *  recusa o backup inteiro antes de tocar nos dados atuais. */
    private static void validateInstalledThemes(File tmpDir) throws Exception {
        File dir = new File(tmpDir, "themes");
        File registry = new File(dir, "registry.json");
        File[] files = dir.listFiles();
        if (!registry.isFile()) {
            if (files != null && files.length > 0) {
                throw new java.io.IOException(
                        "Backup com temas instalados sem registry.json");
            }
            return;
        }
        if (registry.length() > ThemePack.MAX_JSON_BYTES) {
            throw new java.io.IOException("registry.json grande demais");
        }
        org.json.JSONObject root = readJson(registry);
        org.json.JSONArray fonts = root.optJSONArray("fonts");
        if (fonts != null) {
            if (fonts.length() > ThemePack.MAX_INSTALLED_FONTS) {
                throw new java.io.IOException("Backup com fontes demais");
            }
            for (int i = 0; i < fonts.length(); i++) {
                org.json.JSONObject o = fonts.optJSONObject(i);
                String id = o == null ? "" : o.optString("id", "");
                String file = o == null ? "" : o.optString("file", "");
                if (!ThemePack.isSafeId(id)
                        || !FileUtil.isSafeFlatFileName(file)
                        || !ThemePack.isFontExtension(
                                FileUtil.extensionOf(file))
                        || !new File(dir, file).isFile()) {
                    throw new java.io.IOException(
                            "Backup com fonte instalada inválida: " + file);
                }
            }
        }
        org.json.JSONArray presets = root.optJSONArray("presets");
        if (presets != null
                && presets.length() > ThemePack.MAX_INSTALLED_PRESETS) {
            throw new java.io.IOException("Backup com temas demais");
        }
    }

    /** Registro de pacotes de ícones do backup: estrutura, IDs/chaves
     *  seguros, todo PNG referenciado presente e válido (assinatura,
     *  dimensão, fundo transparente sem moldura) e nenhum arquivo
     *  extra. Inválido recusa o backup inteiro antes de tocar nos
     *  dados atuais. */
    private static void validateInstalledIcons(File tmpDir) throws Exception {
        File dir = new File(tmpDir, "icons");
        File registry = new File(dir, "registry.json");
        java.util.Set<String> expected = new java.util.HashSet<>();
        expected.add("registry.json");
        if (!registry.isFile()) {
            if (dir.isDirectory() && countFilesRecursively(dir) > 0) {
                throw new java.io.IOException(
                        "Backup com ícones instalados sem registry.json");
            }
            return;
        }
        if (registry.length() > 8L * 1024 * 1024) {
            throw new java.io.IOException("registry.json de ícones grande demais");
        }
        org.json.JSONArray packs = readJson(registry).optJSONArray("packs");
        if (packs != null) {
            java.util.Set<String> seenIds = new java.util.HashSet<>();
            for (int i = 0; i < packs.length(); i++) {
                org.json.JSONObject o = packs.optJSONObject(i);
                String id = o == null ? "" : o.optString("id", "");
                org.json.JSONArray keys = o == null ? null : o.optJSONArray("icons");
                if (!ThemePack.isSafeId(id) || !seenIds.add(id)
                        || keys == null || keys.length() == 0
                        || keys.length() > IconPack.maxGlyphs()) {
                    throw new java.io.IOException(
                            "Backup com pacote de ícones inválido: " + id);
                }
                java.util.Set<String> seenKeys = new java.util.HashSet<>();
                for (int k = 0; k < keys.length(); k++) {
                    String key = keys.optString(k, "");
                    File icon = new File(new File(dir, id), key + ".png");
                    if (IconPack.glyphForKey(key) < 0 || !seenKeys.add(key)
                            || InstalledIconPacks.validateIconFile(icon) != null) {
                        throw new java.io.IOException(
                                "Backup com ícone instalado inválido: "
                                        + id + "/" + key);
                    }
                    expected.add(id + "/" + key + ".png");
                }
            }
        }
        java.util.Set<String> found = new java.util.HashSet<>();
        collectRelativeFiles(dir, dir, found);
        if (!found.equals(expected)) {
            throw new java.io.IOException(
                    "Backup com arquivo de ícones fora do registro");
        }
    }

    /** Registro de mascotes do backup: IDs/emoções seguros, todo
     *  GIF referenciado presente e válido (animado, transparente,
     *  no teto) e nenhum arquivo extra. Inválido recusa o backup
     *  inteiro antes de tocar nos dados atuais. */
    private static void validateInstalledMascots(File tmpDir)
            throws Exception {
        File dir = new File(tmpDir, "mascotes");
        File registry = new File(dir, "registry.json");
        java.util.Set<String> expected = new java.util.HashSet<>();
        expected.add("registry.json");
        if (!registry.isFile()) {
            if (dir.isDirectory() && countFilesRecursively(dir) > 0) {
                throw new java.io.IOException(
                        "Backup com mascotes instalados sem registry.json");
            }
            return;
        }
        if (registry.length() > 256L * 1024) {
            throw new java.io.IOException(
                    "registry.json de mascotes grande demais");
        }
        org.json.JSONArray packs = readJson(registry).optJSONArray("packs");
        if (packs != null) {
            if (packs.length() > InstalledMascotPacks.MAX_PACKS_RESTORE) {
                throw new java.io.IOException(
                        "Backup com pacotes de mascote demais");
            }
            java.util.Set<String> seenIds = new java.util.HashSet<>();
            for (int i = 0; i < packs.length(); i++) {
                org.json.JSONObject o = packs.optJSONObject(i);
                String id = o == null ? "" : o.optString("id", "");
                org.json.JSONArray emotions =
                        o == null ? null : o.optJSONArray("emotions");
                if (!MascotPack.isSafeId(id) || !seenIds.add(id)
                        || emotions == null || emotions.length() == 0
                        || emotions.length() > MascotEmotions.KEYS.length) {
                    throw new java.io.IOException(
                            "Backup com pacote de mascote inválido: " + id);
                }
                java.util.Set<String> seenKeys = new java.util.HashSet<>();
                for (int k = 0; k < emotions.length(); k++) {
                    String key = emotions.optString(k, "");
                    File gif = InstalledMascotPacks.emotionFileIn(
                            new File(dir, id), key);
                    if (!MascotEmotions.isEmotion(key) || !seenKeys.add(key)
                            || gif == null || !gif.isFile()
                            || gif.length() > MascotPack.MAX_GIF_BYTES
                            || !MascotPack.animationOk(
                                    java.nio.file.Files.readAllBytes(
                                            gif.toPath()))) {
                        throw new java.io.IOException(
                                "Backup com GIF de mascote inválido: "
                                        + id + "/" + key);
                    }
                    expected.add(id + "/" + gif.getName());
                }
            }
        }
        java.util.Set<String> found = new java.util.HashSet<>();
        collectRelativeFiles(dir, dir, found);
        if (!found.equals(expected)) {
            throw new java.io.IOException(
                    "Backup com arquivo de mascote fora do registro");
        }
    }

    /** Pasta GERAÇÃO POR IA no backup: registro e arquivos batem
     *  exatamente, id seguro e imagem dentro do teto. */
    private static void validateAiBackgrounds(File tmpDir) throws Exception {
        File dir = new File(tmpDir, "geracao-ia");
        File registry = new File(dir, "registry.json");
        java.util.Set<String> expected = new java.util.HashSet<>();
        expected.add("registry.json");
        if (!registry.isFile()) {
            if (dir.isDirectory() && countFilesRecursively(dir) > 0) {
                throw new java.io.IOException(
                        "Backup com fundos por IA sem registry.json");
            }
            return;
        }
        if (registry.length() > 1024L * 1024) {
            throw new java.io.IOException(
                    "registry.json de fundos por IA grande demais");
        }
        org.json.JSONArray items = readJson(registry).optJSONArray("items");
        if (items != null) {
            java.util.Set<String> seenIds = new java.util.HashSet<>();
            for (int i = 0; i < items.length(); i++) {
                org.json.JSONObject o = items.optJSONObject(i);
                String id = o == null ? "" : o.optString("id", "");
                String file = o == null ? "" : o.optString("file", "");
                File img = new File(dir, file);
                if (!AiBackgrounds.isSafeId(id) || !seenIds.add(id)
                        || AiBackgrounds.isBuiltinId(id)
                        || FileUtil.classifyBackupEntry("geracao-ia/" + file)
                                != FileUtil.ENTRY_AI_BG
                        || !img.isFile() || img.length() == 0
                        || img.length() > AiBackgrounds.MAX_IMAGE_BYTES) {
                    throw new java.io.IOException(
                            "Backup com fundo por IA inválido: " + id);
                }
                expected.add(file);
            }
        }
        java.util.Set<String> found = new java.util.HashSet<>();
        collectRelativeFiles(dir, dir, found);
        if (!found.equals(expected)) {
            throw new java.io.IOException(
                    "Backup com arquivo de fundo por IA fora do registro");
        }
    }

    private static int countFilesRecursively(File dir) {
        int n = 0;
        File[] children = dir.listFiles();
        if (children != null) for (File c : children) {
            n += c.isDirectory() ? countFilesRecursively(c) : 1;
        }
        return n;
    }

    private static void collectRelativeFiles(File root, File dir,
                                             java.util.Set<String> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File c : children) {
            if (c.isDirectory()) {
                collectRelativeFiles(root, c, out);
            } else {
                out.add(root.toURI().relativize(c.toURI()).getPath());
            }
        }
    }

    private static void validateTopics(org.json.JSONArray topics, int[] items)
            throws Exception {
        if (topics == null) return;
        if (topics.length() > FileUtil.MAX_BACKUP_ITEMS) {
            throw new java.io.IOException("Backup com pastas demais");
        }
        for (int i = 0; i < topics.length(); i++) {
            org.json.JSONObject topic = topics.optJSONObject(i);
            if (topic == null) continue;
            org.json.JSONArray imgs = topic.optJSONArray("images");
            if (imgs == null) continue;
            for (int j = 0; j < imgs.length(); j++) {
                validateMediaFile(imgs.optJSONObject(j), items);
            }
        }
    }

    private static void validateBooks(org.json.JSONArray books, int[] items)
            throws Exception {
        if (books == null) return;
        for (int i = 0; i < books.length(); i++) {
            validateMediaFile(books.optJSONObject(i), items);
        }
    }

    private static void validateMediaFile(org.json.JSONObject item, int[] items)
            throws Exception {
        if (item == null) return;
        if (++items[0] > FileUtil.MAX_BACKUP_ITEMS) {
            throw new java.io.IOException("Backup com itens demais (teto de "
                    + FileUtil.MAX_BACKUP_ITEMS + ")");
        }
        String file = item.optString("file", "");
        if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
            // file com "/" ou ".." escreveria/apagaria fora de images/books
            throw new java.io.IOException(
                    "Backup com nome de arquivo inválido: " + file);
        }
        String origin = item.optString("sourceOrigin", "");
        if (!origin.isEmpty() && !origin.startsWith("web:")
                && !origin.startsWith("local:")) {
            throw new java.io.IOException("Backup com origem de mídia inválida");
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

    /** JSON com teto antes de ir para a memória: arquivo gigante ou
     *  forjado não derruba o app com OOM no meio da restauração. */
    private static org.json.JSONObject readJson(File f) throws Exception {
        long len = f.length();
        if (len <= 0 || len > FileUtil.MAX_JSON_BYTES) {
            throw new java.io.IOException(
                    "Arquivo de dados inválido ou grande demais: " + f.getName());
        }
        byte[] bytes = new byte[(int) len];
        try (FileInputStream in = new FileInputStream(f)) {
            int off = 0;
            while (off < bytes.length) {
                int n = in.read(bytes, off, bytes.length - off);
                if (n < 0) break;
                off += n;
            }
            if (off != bytes.length) {
                throw new java.io.IOException("Leitura truncada: " + f.getName());
            }
        }
        return new org.json.JSONObject(
                new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
    }

    // ---- snapshot de preferências p/ rollback da restauração ----

    private static final String[] PREF_FILES = {
            "victorcria", "victorcria_ui", "victorcria_aparencia"};

    /** Cópia tipada das preferências que a restauração pode mexer. */
    private static java.util.Map<String, java.util.Map<String, Object>>
            snapshotPrefs(Context ctx) {
        java.util.Map<String, java.util.Map<String, Object>> snap =
                new java.util.LinkedHashMap<>();
        for (String name : PREF_FILES) {
            snap.put(name, new java.util.LinkedHashMap<>(
                    ctx.getSharedPreferences(name, Context.MODE_PRIVATE).getAll()));
        }
        return snap;
    }

    /** Volta as preferências ao snapshot (best effort, commit síncrono). */
    private static void restorePrefsSnapshot(Context ctx,
            java.util.Map<String, java.util.Map<String, Object>> snap) {
        for (java.util.Map.Entry<String, java.util.Map<String, Object>> file
                : snap.entrySet()) {
            try {
                android.content.SharedPreferences.Editor ed = ctx
                        .getSharedPreferences(file.getKey(), Context.MODE_PRIVATE)
                        .edit();
                ed.clear();
                for (java.util.Map.Entry<String, Object> e
                        : file.getValue().entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof String) ed.putString(e.getKey(), (String) v);
                    else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
                    else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                    else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
                    else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
                    else if (v instanceof java.util.Set) {
                        @SuppressWarnings("unchecked")
                        java.util.Set<String> set = (java.util.Set<String>) v;
                        ed.putStringSet(e.getKey(), set);
                    }
                }
                ed.commit();
            } catch (Exception ignored) { }
        }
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
            out.flush();
            out.getFD().sync(); // no disco antes do rename trocar o atual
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
        java.util.Map<String, java.util.Map<String, Object>> prefsSnap =
                snapshotPrefs(ctx);
        try {
            moveMediaDir(new File(tmpDir, "images"), new File(base, "images"),
                    hasManifest && !leve, rollback);
            moveMediaDir(new File(tmpDir, "books"), new File(base, "books"),
                    hasManifest && !leve, rollback);
            // temas/fontes instalados substituem os atuais (backup
            // antigo sem themes/ limpa os instalados, sem herdar)
            moveMediaDir(new File(tmpDir, "themes"),
                    new File(base, InstalledThemes.DIR), true, rollback);
            // pacotes de ícones idem (backup antigo sem icons/ limpa)
            moveMediaDir(new File(tmpDir, "icons"),
                    new File(base, InstalledIconPacks.DIR), true, rollback);
            // favicons dos sites idem (cache; antigo sem favicons/
            // limpa e recria ao abrir os sites)
            moveMediaDir(new File(tmpDir, "favicons"),
                    new File(base, SiteFavicons.DIR), true, rollback);
            // pacotes de mascote idem (antigo sem mascotes/ limpa)
            moveMediaDir(new File(tmpDir, "mascotes"),
                    new File(base, InstalledMascotPacks.DIR), true, rollback);
            // fundos da pasta GERAÇÃO POR IA idem (antigo sem
            // geracao-ia/ limpa os instalados; pré-instalados ficam)
            moveMediaDir(new File(tmpDir, "geracao-ia"),
                    new File(base, InstalledAiBackgrounds.DIR), true, rollback);
            SiteFavicons.clearMemory();
            // foto/capa ausentes no backup nao herdam as atuais sobre dados novos
            restoreOptionalFile(tmpDir, base, "profile-photo.img", rollback);
            restoreOptionalFile(tmpDir, base, "profile-cover.img", rollback);
            // foto do tema idem: ausente no backup nao herda a atual
            restoreOptionalFile(tmpDir, base, "theme-photo.img", rollback);
            moveFile(dataFile, new File(base, "data.json"), rollback);
            File prefsFile = new File(tmpDir, "prefs.json");
            if (prefsFile.exists()) applyPrefs(ctx, prefsFile);
        } catch (Exception | Error e) {
            // arquivos E preferências voltam: nada de metade restaurada
            rollbackAll(rollback);
            restorePrefsSnapshot(ctx, prefsSnap);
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
            // apagar o destino antes da cópia dar certo, e cada troca
            // entra no rollback: falha depois desfaz a mescla inteira
            to.mkdirs();
            if (from.isDirectory()) moveRecursively(from, to, rollback);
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
                    while ((n = fis.read(buf)) != -1) {
                        if (n > 0) fos.write(buf, 0, n);
                    }
                    fos.flush();
                    fos.getFD().sync();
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
        // páginas + dados como uma transação só: snapshot das
        // preferências antes, e se gravar os dados falhar depois,
        // as páginas voltam ao que eram (nunca metade restaurada)
        java.util.Map<String, java.util.Map<String, Object>> prefsSnap =
                snapshotPrefs(ctx);
        try {
            org.json.JSONObject lastPages = sites.optJSONObject("ultimasPaginas");
            if (lastPages != null) {
                android.content.SharedPreferences.Editor ed = ctx
                        .getSharedPreferences("victorcria_ui",
                                Context.MODE_PRIVATE).edit();
                java.util.Iterator<String> keys = lastPages.keys();
                int pageCount = 0;
                while (keys.hasNext()) {
                    String k = keys.next();
                    if (++pageCount > 1000) break; // teto: histórico real é pequeno
                    if (k.startsWith("lasturl_")
                            && lastPages.opt(k) instanceof String) {
                        String v = lastPages.optString(k, "");
                        if (v.length() <= 8192) ed.putString(k, v);
                    }
                }
                if (!ed.commit()) {
                    throw new java.io.IOException(
                            "Não consegui gravar as páginas restauradas");
                }
            }
            writeData(base, current);
            // favicons do backup de sites mesclam no cache (só os da
            // whitelist já validada na extração)
            File favFrom = new File(tmpDir, "favicons");
            File[] favs = favFrom.listFiles();
            if (favs != null) {
                File favTo = new File(base, SiteFavicons.DIR);
                favTo.mkdirs();
                for (File f : favs) {
                    if (f.isFile() && FileUtil.classifyBackupEntry(
                            "favicons/" + f.getName())
                            == FileUtil.ENTRY_FAVICON) {
                        moveFile(f, new File(favTo, f.getName()));
                    }
                }
                SiteFavicons.clearMemory();
            }
        } catch (Exception | Error e) {
            restorePrefsSnapshot(ctx, prefsSnap);
            throw e;
        }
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
        moveRecursively(from, to, null);
    }

    private static void moveRecursively(File from, File to,
                                        java.util.List<File[]> rollback)
            throws Exception {
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            File dest = new File(to, k.getName());
            if (k.isDirectory()) {
                dest.mkdirs();
                moveRecursively(k, dest, rollback);
            } else {
                // tmp+.old por arquivo: destino nunca é apagado antes
                // da cópia/rename do novo dar certo
                moveFile(k, dest, rollback);
            }
        }
    }

    /**
     * Backup automático na pasta pública Download/VICTOR CRIA do celular.
     * Essa pasta sobrevive à desinstalação do app: ao reinstalar, o backup
     * continua lá para restaurar. Retorna o caminho exibível ou null.
     */
    public static String autoBackupToPhone(Context ctx) {
        // transacional: gera em temporário, VALIDA o ZIP relendo, e só
        // então troca o anterior guardando-o em .old até o novo entrar
        // com nome confirmado; qualquer falha devolve null e o backup
        // anterior continua lá — nunca "salvo" pela metade
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                String rel = Environment.DIRECTORY_DOWNLOADS + "/VICTOR CRIA";
                String tmpName = "victor-cria-backup.tmp.zip";
                String oldName = "victor-cria-backup.old.zip";
                deletePhoneEntry(ctx, tmpName, rel);
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, tmpName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
                Uri uri = ctx.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                try {
                    try (OutputStream out = ctx.getContentResolver()
                            .openOutputStream(uri)) {
                        if (out == null) return null;
                        exportBackup(ctx, out, true);
                    }
                    // relê e valida antes de encostar no anterior
                    File check = new File(ctx.getCacheDir(),
                            "auto-backup-check.zip");
                    try {
                        try (InputStream in = ctx.getContentResolver()
                                .openInputStream(uri)) {
                            FileUtil.copyLimitedToFile(in, check,
                                    Math.max(1, check.getParentFile()
                                            .getUsableSpace()), null);
                        }
                        validateBackupZip(check);
                    } finally {
                        check.delete();
                    }
                } catch (Exception e) {
                    ctx.getContentResolver().delete(uri, null, null);
                    return null;
                }
                // anterior vira .old, temporário vira o nome oficial;
                // rename não confirmado desfaz e devolve o anterior
                deletePhoneEntry(ctx, oldName, rel);
                Uri previous = findPhoneEntry(ctx, BACKUP_NAME, rel);
                if (previous != null
                        && !renamePhoneEntry(ctx, previous, oldName)) {
                    ctx.getContentResolver().delete(uri, null, null);
                    return null;
                }
                if (!renamePhoneEntry(ctx, uri, BACKUP_NAME)) {
                    if (previous != null) {
                        renamePhoneEntry(ctx, previous, BACKUP_NAME);
                    }
                    ctx.getContentResolver().delete(uri, null, null);
                    return null;
                }
                if (previous != null) {
                    ctx.getContentResolver().delete(previous, null, null);
                }
                return "Download/VICTOR CRIA/" + BACKUP_NAME;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "VICTOR CRIA");
            dir.mkdirs();
            File f = new File(dir, BACKUP_NAME);
            File tmp = new File(dir, "victor-cria-backup.tmp.zip");
            tmp.delete();
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                exportBackup(ctx, out, true);
                out.flush();
                out.getFD().sync();
            }
            validateBackupZip(tmp);
            FileUtil.atomicReplace(tmp, f); // .old + rollback, sem janela
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static void deletePhoneEntry(Context ctx, String name, String rel) {
        try {
            ctx.getContentResolver().delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    MediaStore.MediaColumns.DISPLAY_NAME + "=? AND "
                            + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                    new String[]{name, rel + "/"});
        } catch (Exception ignored) { }
    }

    private static Uri findPhoneEntry(Context ctx, String name, String rel) {
        try (android.database.Cursor c = ctx.getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.MediaColumns._ID},
                MediaStore.MediaColumns.DISPLAY_NAME + "=? AND "
                        + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                new String[]{name, rel + "/"}, null)) {
            if (c != null && c.moveToFirst()) {
                return android.content.ContentUris.withAppendedId(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0));
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** Rename no MediaStore só conta se o provedor confirmar 1 linha. */
    private static boolean renamePhoneEntry(Context ctx, Uri uri, String name) {
        try {
            ContentValues rename = new ContentValues();
            rename.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            return ctx.getContentResolver().update(uri, rename, null, null) == 1;
        } catch (Exception e) {
            return false;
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
