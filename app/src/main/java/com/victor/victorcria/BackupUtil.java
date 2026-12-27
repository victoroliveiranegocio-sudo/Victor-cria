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
        return fileNameFor(scope, leve, false);
    }

    /** Com senha o conteúdo é cifrado (BackupCrypto), mas o nome mantém
     *  .zip p/ o seletor de arquivos do Android mostrar o arquivo na
     *  importação; quem decide é o magic dentro dele, não a extensão. */
    public static String fileNameFor(int scope, boolean leve, boolean protegido) {
        String name;
        if (scope == SCOPE_MEDIA) name = "victor-cria-backup-midias.zip";
        else if (scope == SCOPE_SITES) name = "victor-cria-backup-sites.zip";
        else name = leve ? "victor-cria-backup-leve.zip" : BACKUP_NAME;
        return protegido ? name.replace(".zip", "-protegido.zip") : name;
    }

    /** Backup cifrado importado sem senha: a tela pede a senha e tenta
     *  de novo com o mesmo arquivo (nada foi tocado ainda). */
    public static final class PasswordRequiredException
            extends java.io.IOException {
        PasswordRequiredException() {
            super("Esse backup tem senha.");
        }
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
        exportBackup(ctx, out, scope, leve, null);
    }

    /**
     * Com senha (opcional): o ZIP é gerado num temporário privado,
     * validado relendo (validateBackupZip) e só então cifrado p/ o
     * destino (BackupCrypto: AES-256-GCM + PBKDF2). Temporário em
     * claro é apagado no finally. Sem senha (null/vazia), o caminho é
     * exatamente o de sempre. A senha NÃO é guardada em lugar nenhum:
     * esquecer = backup irrecuperável, e a tela avisa isso.
     * Quem chama apaga o char[] depois do uso.
     */
    public static void exportBackup(Context ctx, OutputStream out, int scope,
                                    boolean leve, char[] password)
            throws Exception {
        lockBackup();
        try {
            if (password == null || password.length == 0) {
                exportBackupLocked(ctx, out, scope, leve, false);
                return;
            }
            File tmp = new File(ctx.getCacheDir(),
                    "backup-export-" + System.nanoTime() + ".zip");
            try {
                try (FileOutputStream tmpOut = new FileOutputStream(tmp)) {
                    exportBackupLocked(ctx, tmpOut, scope, leve, true);
                    tmpOut.flush();
                    tmpOut.getFD().sync();
                }
                validateBackupZip(tmp);
                try (FileInputStream tmpIn = new FileInputStream(tmp)) {
                    BackupCrypto.encrypt(tmpIn, out, password);
                }
            } finally {
                tmp.delete();
            }
        } finally {
            BACKUP_LOCK.unlock();
        }
    }

    /** ZIP que registra as entradas realmente gravadas: no fim o
     *  export confere que todo referenciado entrou, em vez de confiar
     *  que addFile/addDir não pularam nada em silêncio. */
    private static final class TrackingZip extends ZipOutputStream {
        final java.util.Set<String> added = new java.util.HashSet<>();
        TrackingZip(OutputStream out) { super(out); }
        @Override public void putNextEntry(ZipEntry e) throws java.io.IOException {
            if (!added.add(e.getName())) {
                throw new java.io.IOException(
                        "Entrada duplicada no backup: " + e.getName());
            }
            super.putNextEntry(e);
        }
    }

    private static void exportBackupLocked(Context ctx, OutputStream out, int scope, boolean leve,
                                           boolean protegido)
            throws Exception {
        File base = ctx.getFilesDir();
        File dataJson = new File(base, "data.json");
        if (!dataJson.exists()) throw new java.io.IOException("data.json não encontrado");
        // snapshot: data.json lido UMA vez (bytes + parse do mesmo
        // conteúdo). Save concorrente trocando o arquivo no meio não
        // mistura JSON novo com mídias do estado anterior.
        byte[] dataBytes = readFileBytesCapped(dataJson, FileUtil.MAX_JSON_BYTES);
        org.json.JSONObject root = new org.json.JSONObject(
                new String(dataBytes, java.nio.charset.StandardCharsets.UTF_8));
        boolean effectiveLeve = scope == SCOPE_ALL && leve;
        // referenciados conferidos ANTES de escrever um byte: duplicado
        // id/file, nome hostil ou mídia obrigatória ausente/vazia aborta
        // o export em vez de gerar backup incompleto/irrestaurável
        java.util.Set<String> required = scope == SCOPE_SITES
                ? new java.util.HashSet<>()
                : collectReferencedMedia(root, base, effectiveLeve, true);
        if (scope == SCOPE_ALL) {
            for (String opt : new String[]{"profile-photo.img",
                    "profile-cover.img", "theme-photo.img"}) {
                File f = new File(base, opt);
                if (f.isFile() && f.length() > 0) required.add(opt);
            }
        }
        try (TrackingZip zip = new TrackingZip(out)) {
            // mídias já são comprimidas: recomprimir só gasta CPU/bateria
            zip.setLevel(0);
            org.json.JSONObject manifest = new org.json.JSONObject();
            manifest.put("app", "victor-cria");
            manifest.put("escopo", scopeKey(scope));
            manifest.put("leve", effectiveLeve);
            manifest.put("protegido", protegido);
            manifest.put("criadoEm", System.currentTimeMillis());
            addJson(zip, manifest, "backup.json");
            if (scope == SCOPE_SITES) {
                addJson(zip, sitesJson(ctx, root), "sites.json");
                addSiteFavicons(zip, base);
            } else if (scope == SCOPE_MEDIA) {
                addJson(zip, subset(root, MEDIA_KEYS), "midias.json");
                addDir(zip, new File(base, "images"), "images");
                addDir(zip, new File(base, "books"), "books");
            } else {
                addBytes(zip, dataBytes, "data.json");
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
                    // leve: só o referenciado sem origem p/ reimportar
                    // vai no ZIP (obrigatório já conferido no snapshot)
                    java.util.List<String> sorted =
                            new java.util.ArrayList<>(required);
                    java.util.Collections.sort(sorted);
                    for (String entry : sorted) {
                        if (entry.startsWith("images/")
                                || entry.startsWith("books/")) {
                            addRequiredFile(zip, new File(base, entry), entry);
                        }
                    }
                }
            }
            java.util.List<String> missing =
                    FileUtil.missingReferenced(required, zip.added);
            if (!missing.isEmpty()) {
                throw new java.io.IOException(
                        "Backup incompleto, mídia referenciada não entrou: "
                                + missing.get(0));
            }
            zip.finish();
        }
    }

    private static byte[] readFileBytesCapped(File f, long maxBytes)
            throws Exception {
        long len = f.length();
        if (len <= 0 || len > maxBytes) {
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
        return bytes;
    }

    private static void addBytes(ZipOutputStream zip, byte[] bytes, String name)
            throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }

    /**
     * Coleta (e valida) toda mídia referenciada em topics/trashImages/
     * trashTopics/books/trashBooks: id de imagem chapado seguro, file
     * chapado da classe certa, sem duplicado id/file, origem conhecida,
     * teto de itens. Devolve as entradas obrigatórias do ZIP
     * (images/... e books/...): completo/mídias exige todas; leve só
     * as sem origem. Com checkExists, obrigatória ausente ou vazia em
     * base/ recusa tudo — export não gera e restauração não aceita
     * backup que apagaria mídia dizendo sucesso.
     */
    private static java.util.Set<String> collectReferencedMedia(
            org.json.JSONObject root, File base, boolean leve,
            boolean checkExists) throws Exception {
        java.util.Set<String> required = new java.util.HashSet<>();
        java.util.Set<String> imageIds = new java.util.HashSet<>();
        java.util.Set<String> imageFiles = new java.util.HashSet<>();
        java.util.Set<String> bookIds = new java.util.HashSet<>();
        java.util.Set<String> bookFiles = new java.util.HashSet<>();
        java.util.Set<String> topicIds = new java.util.HashSet<>();
        java.util.Set<String> boardIds = new java.util.HashSet<>();
        int[] items = {0};
        collectTopics(root.optJSONArray("topics"), base, leve, checkExists,
                required, imageIds, imageFiles, topicIds, items);
        org.json.JSONArray trashTopics = root.optJSONArray("trashTopics");
        if (trashTopics != null) {
            if (trashTopics.length() > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com itens demais");
            }
            for (int i = 0; i < trashTopics.length(); i++) {
                org.json.JSONObject tt = trashTopics.optJSONObject(i);
                if (tt == null || tt.optJSONObject("topic") == null) {
                    throw new java.io.IOException("Backup com lixeira inválida");
                }
                org.json.JSONArray wrapped = new org.json.JSONArray();
                wrapped.put(tt.optJSONObject("topic"));
                collectTopics(wrapped, base, leve, checkExists, required,
                        imageIds, imageFiles, topicIds, items);
            }
        }
        org.json.JSONArray trashImages = root.optJSONArray("trashImages");
        if (trashImages != null) {
            for (int i = 0; i < trashImages.length(); i++) {
                org.json.JSONObject ti = trashImages.optJSONObject(i);
                if (ti == null || ti.optJSONObject("image") == null) {
                    throw new java.io.IOException("Backup com lixeira inválida");
                }
                collectImage(ti.optJSONObject("image"), base, leve,
                        checkExists, required, imageIds, imageFiles, items);
            }
        }
        collectBooks(root.optJSONArray("books"), base, leve, checkExists,
                required, bookIds, bookFiles, items);
        org.json.JSONArray trashBooks = root.optJSONArray("trashBooks");
        if (trashBooks != null) {
            for (int i = 0; i < trashBooks.length(); i++) {
                org.json.JSONObject tb = trashBooks.optJSONObject(i);
                if (tb == null || tb.optJSONObject("book") == null) {
                    throw new java.io.IOException("Backup com lixeira inválida");
                }
                org.json.JSONArray wrapped = new org.json.JSONArray();
                wrapped.put(tb.optJSONObject("book"));
                collectBooks(wrapped, base, leve, checkExists, required,
                        bookIds, bookFiles, items);
            }
        }
        collectBoardIds(root.optJSONArray("boards"), boardIds, items);
        org.json.JSONArray trashBoards = root.optJSONArray("trashBoards");
        if (trashBoards != null) {
            for (int i = 0; i < trashBoards.length(); i++) {
                org.json.JSONObject tb = trashBoards.optJSONObject(i);
                if (tb == null || tb.optJSONObject("board") == null) {
                    throw new java.io.IOException("Backup com lixeira inválida");
                }
                org.json.JSONArray wrapped = new org.json.JSONArray();
                wrapped.put(tb.optJSONObject("board"));
                collectBoardIds(wrapped, boardIds, items);
            }
        }
        return required;
    }

    private static void collectTopics(org.json.JSONArray topics, File base,
            boolean leve, boolean checkExists,
            java.util.Set<String> required, java.util.Set<String> imageIds,
            java.util.Set<String> imageFiles, java.util.Set<String> topicIds,
            int[] items) throws Exception {
        if (topics == null) return;
        if (topics.length() > FileUtil.MAX_BACKUP_ITEMS) {
            throw new java.io.IOException("Backup com pastas demais");
        }
        for (int i = 0; i < topics.length(); i++) {
            org.json.JSONObject topic = topics.optJSONObject(i);
            if (topic == null) {
                throw new java.io.IOException("Backup com pasta inválida");
            }
            String topicId = topic.optString("id", "");
            if (!topicId.isEmpty() && !topicIds.add(topicId)) {
                throw new java.io.IOException(
                        "Backup com pasta duplicada: " + topicId);
            }
            org.json.JSONArray imgs = topic.optJSONArray("images");
            if (imgs == null) continue;
            for (int j = 0; j < imgs.length(); j++) {
                org.json.JSONObject img = imgs.optJSONObject(j);
                if (img == null) {
                    throw new java.io.IOException("Backup com imagem inválida");
                }
                collectImage(img, base, leve, checkExists, required,
                        imageIds, imageFiles, items);
            }
        }
    }

    private static void collectImage(org.json.JSONObject img, File base,
            boolean leve, boolean checkExists,
            java.util.Set<String> required, java.util.Set<String> imageIds,
            java.util.Set<String> imageFiles, int[] items) throws Exception {
        if (++items[0] > FileUtil.MAX_BACKUP_ITEMS) {
            throw new java.io.IOException("Backup com itens demais (teto de "
                    + FileUtil.MAX_BACKUP_ITEMS + ")");
        }
        String file = img.optString("file", "");
        String id = img.optString("id", "");
        if (id.isEmpty()) id = Store.idOf(new File(file));
        if (!FileUtil.isSafeFlatId(id)) {
            throw new java.io.IOException(
                    "Backup com id de imagem inválido: " + id);
        }
        if (!FileUtil.isSafeFlatFileName(file)) {
            throw new java.io.IOException(
                    "Backup com nome de arquivo inválido: " + file);
        }
        if (!imageIds.add(id)) {
            throw new java.io.IOException(
                    "Backup com imagem duplicada (id): " + id);
        }
        if (!imageFiles.add(file)) {
            throw new java.io.IOException(
                    "Backup com imagem duplicada (arquivo): " + file);
        }
        String origin = img.optString("sourceOrigin", "");
        if (!origin.isEmpty() && !origin.startsWith("web:")
                && !origin.startsWith("local:")) {
            throw new java.io.IOException("Backup com origem de mídia inválida");
        }
        if (FileUtil.mediaFileRequired(leve, !origin.isEmpty())) {
            // obrigatória entra no ZIP: precisa ser da whitelist.
            // Com origem no leve ela não entra; extensão legada
            // (ex.: .jfif) reimporta p/ o mesmo nome sem recusar tudo
            if (FileUtil.classifyBackupEntry("images/" + file)
                    != FileUtil.ENTRY_IMAGE) {
                throw new java.io.IOException(
                        "Backup com nome de arquivo inválido: " + file);
            }
            String entry = "images/" + file;
            required.add(entry);
            if (checkExists) requirePresent(base, entry);
        }
    }

    private static void collectBooks(org.json.JSONArray books, File base,
            boolean leve, boolean checkExists,
            java.util.Set<String> required, java.util.Set<String> bookIds,
            java.util.Set<String> bookFiles, int[] items) throws Exception {
        if (books == null) return;
        for (int i = 0; i < books.length(); i++) {
            org.json.JSONObject book = books.optJSONObject(i);
            if (book == null) {
                throw new java.io.IOException("Backup com livro inválido");
            }
            if (++items[0] > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com itens demais");
            }
            String file = book.optString("file", "");
            String uri = book.optString("uri", "");
            String id = book.optString("id", "");
            if (id.isEmpty()) {
                id = file.isEmpty() ? "" : Store.idOf(new File(file));
            }
            if (id.isEmpty() || id.length() > 4096) {
                throw new java.io.IOException("Backup com livro sem id válido");
            }
            if (!bookIds.add(id)) {
                throw new java.io.IOException(
                        "Backup com livro duplicado (id): " + id);
            }
            if (!file.isEmpty()) {
                if (!FileUtil.isSafeFlatFileName(file)) {
                    throw new java.io.IOException(
                            "Backup com nome de livro inválido: " + file);
                }
                if (!bookFiles.add(file)) {
                    throw new java.io.IOException(
                            "Backup com livro duplicado (arquivo): " + file);
                }
                // completo/mídias: arquivo local referenciado é
                // obrigatório mesmo com uri; leve: uri reimporta
                if (FileUtil.mediaFileRequired(leve, !uri.isEmpty())) {
                    if (FileUtil.classifyBackupEntry("books/" + file)
                            != FileUtil.ENTRY_BOOK) {
                        throw new java.io.IOException(
                                "Backup com nome de livro inválido: " + file);
                    }
                    String entry = "books/" + file;
                    required.add(entry);
                    if (checkExists) requirePresent(base, entry);
                }
            } else if (uri.isEmpty()) {
                throw new java.io.IOException(
                        "Backup com livro sem arquivo nem origem: " + id);
            }
        }
    }

    private static void collectBoardIds(org.json.JSONArray boards,
            java.util.Set<String> boardIds, int[] items) throws Exception {
        if (boards == null) return;
        if (boards.length() > FileUtil.MAX_BACKUP_ITEMS) {
            throw new java.io.IOException("Backup com pranchetas demais");
        }
        for (int i = 0; i < boards.length(); i++) {
            org.json.JSONObject board = boards.optJSONObject(i);
            if (board == null) continue;
            if (++items[0] > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com itens demais");
            }
            String id = board.optString("id", "");
            if (!id.isEmpty() && !boardIds.add(id)) {
                throw new java.io.IOException(
                        "Backup com prancheta duplicada: " + id);
            }
            // formato antigo podia trazer images/nodes com file
            for (String key : new String[]{"images", "nodes"}) {
                org.json.JSONArray imgs = board.optJSONArray(key);
                if (imgs != null) for (int j = 0; j < imgs.length(); j++) {
                    org.json.JSONObject img = imgs.optJSONObject(j);
                    String file = img == null ? "" : img.optString("file", "");
                    if (!file.isEmpty()
                            && !FileUtil.isSafeFlatFileName(file)) {
                        throw new java.io.IOException(
                                "Backup com nome de arquivo inválido: " + file);
                    }
                }
            }
        }
    }

    private static void requirePresent(File base, String entry)
            throws Exception {
        File f = new File(base, entry);
        if (!f.isFile() || f.length() == 0) {
            throw new java.io.IOException(
                    "Mídia referenciada ausente ou vazia: " + entry
                            + " — backup recusado p/ não apagar mídia "
                            + "dizendo sucesso.");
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
                // sem credencial embutida na query do backup
                lastPages.put(e.getKey(), UrlUtil.stripSensitiveParams(
                        (String) e.getValue()));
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
        byte[] registryBytes = readFileBytesCapped(registry,
                FileUtil.MAX_THEME_REGISTRY_BYTES);
        org.json.JSONObject root = new org.json.JSONObject(new String(
                registryBytes, java.nio.charset.StandardCharsets.UTF_8));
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
        addBytes(zip, registryBytes, "themes/registry.json");
    }

    /** Pacotes de ícones instalados ("+ ícones"): registry + PNG de
     *  cada glifo. Registro apontando para arquivo ausente falha o
     *  backup em vez de sair incompleto dizendo sucesso. */
    private static void addInstalledIcons(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledIconPacks.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        byte[] registryBytes = readFileBytesCapped(registry,
                FileUtil.MAX_ICON_REGISTRY_BYTES);
        org.json.JSONArray packs = new org.json.JSONObject(new String(
                registryBytes, java.nio.charset.StandardCharsets.UTF_8))
                .optJSONArray("packs");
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
        addBytes(zip, registryBytes, "icons/registry.json");
    }

    /** Pacotes de mascote instalados ("+ mascotes"): registry +
     *  GIF de cada emoção. Registro apontando para arquivo ausente
     *  falha o backup em vez de sair incompleto dizendo sucesso. */
    private static void addInstalledMascots(ZipOutputStream zip, File base)
            throws Exception {
        File dir = new File(base, InstalledMascotPacks.DIR);
        File registry = new File(dir, "registry.json");
        if (!registry.isFile()) return;
        byte[] registryBytes = readFileBytesCapped(registry,
                FileUtil.MAX_MASCOT_REGISTRY_BYTES);
        org.json.JSONArray packs = new org.json.JSONObject(new String(
                registryBytes, java.nio.charset.StandardCharsets.UTF_8))
                .optJSONArray("packs");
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
        addBytes(zip, registryBytes, "mascotes/registry.json");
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
                    else if (v instanceof Float) { entry.put("t", "f"); entry.put("v", (double) FileUtil.finiteFloat((Float) v, 0f, -Float.MAX_VALUE, Float.MAX_VALUE)); }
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

    /** Tipo esperado ("s"/"b"/"i"/"l"/"f"/"ss") de cada chave
     *  conhecida, ou null p/ desconhecida — backup editado não injeta
     *  conhecida com tipo errado que depois derruba a leitura. */
    private static String knownPrefType(String file, String key) {
        if ("victorcria".equals(file)) {
            if (key.equals("theme_bg") || key.equals("theme_surface")
                    || key.equals("theme_accent") || key.equals("menu_order")
                    || key.equals("ai_bg_id") || key.equals("ai_bg_prompt")
                    || key.equals("pdf_externo")) return "s";
            if (key.equals("theme_photo")) return "b";
            if (key.equals("theme_photo_blur")) return "i";
        } else if ("victorcria_ui".equals(file)) {
            if (key.equals("accessibility")) return "b";
            if (key.startsWith("lasturl_")) return "s"; // inclui lasturl_v2_
            if (key.startsWith("tabscroll_v2_")) return "i";
            if (key.startsWith("toggle_")
                    && (key.endsWith("_x") || key.endsWith("_y"))) return "f";
        } else if ("victorcria_aparencia".equals(file)) {
            // ui_modo/tema_victor_gradiente: dimensão atual;
            // folder/transition restauradas na 3.48.4 fazem
            // round-trip no backup; chaves antigas restantes
            // (glass_mode/shape/backdrop/splash_clock/preset*)
            // são aceitas e ignoradas na leitura
            if (key.equals("ui_modo") || key.equals("tema_fonte")
                    || key.equals("tema_victor_gradiente")
                    || key.equals("icon") || key.equals("font")
                    || key.equals("backdrop_blur")
                    || key.equals("backdrop_blur_level")
                    || key.equals("nav_icon_percent")
                    || key.equals("tab_icon_percent")
                    || key.equals("botao_estilo")
                    || key.equals("botao_forma")
                    || key.equals("botao_tamanho")
                    || key.equals("botao_largura")
                    || key.equals("botao_altura")
                    || key.equals("botao_transparencia")
                    || key.equals("botao_icone")
                    || key.equals("pastas_visao")
                    || key.equals("perfil_borda_cor")
                    || key.equals("tema_foto_opacidade")
                    || key.equals("glass_mode") || key.equals("shape")
                    || key.equals("folder") || key.equals("transition")
                    || key.equals("mov_geral")
                    || key.equals("mov_janelas")
                    || key.equals("mov_telas")
                    || key.equals("mov_imagem")
                    || key.equals("mov_prancheta")
                    || key.equals("preset") || key.equals("backdrop")
                    || key.equals("splash_clock")
                    || key.equals("ready_theme_grading")) return "i";
            if (key.equals("icones_mono_v3512")) return "b";
            if (key.equals("modo_escuro")) return "b";
            if (key.equals("janela_desfoque")) return "i";
            if (key.equals("font_installed_id")
                    || key.equals("preset_installed_id")
                    || key.equals("icon_pack_installed_id")) return "s";
        }
        return null;
    }

    /** Chaves que backup antigo (sem elas) não pode apagar do aparelho:
     *  fundo de IA escolhido/prompt e PDF externo são estado do usuário,
     *  não preferência descartável de tema. */
    private static boolean preservePrefIfAbsent(String file, String key) {
        return "victorcria".equals(file)
                && (key.equals("ai_bg_id") || key.equals("ai_bg_prompt")
                        || key.equals("pdf_externo"));
    }

    /** Valor primitivo de pref dentro dos tetos, ou null se inválido.
     *  Vale p/ conhecida (tipo esperado) e desconhecida (tipo declarado
     *  primitivo): desconhecida de versão futura sobrevive ao ciclo
     *  backup/restauração em vez de ser apagada no clear. */
    private static Object validatedPrefValue(String type, Object v) {
        if (type == null || v == null) return null;
        switch (type) {
            case "s":
                return v instanceof String
                        && ((String) v).length() <= 65536 ? v : null;
            case "b":
                return v instanceof Boolean ? v : null;
            case "i":
                return v instanceof Number
                        && Double.isFinite(((Number) v).doubleValue())
                        && ((Number) v).doubleValue()
                                == Math.floor(((Number) v).doubleValue())
                        && ((Number) v).longValue() >= Integer.MIN_VALUE
                        && ((Number) v).longValue() <= Integer.MAX_VALUE
                        ? Integer.valueOf(((Number) v).intValue()) : null;
            case "l":
                return v instanceof Number
                        && Double.isFinite(((Number) v).doubleValue())
                        && ((Number) v).doubleValue()
                                == Math.floor(((Number) v).doubleValue())
                        ? Long.valueOf(((Number) v).longValue()) : null;
            case "f":
                return v instanceof Number
                        && Double.isFinite(((Number) v).doubleValue())
                        ? Float.valueOf(FileUtil.finiteFloat(
                                ((Number) v).floatValue(), 0f,
                                -Float.MAX_VALUE, Float.MAX_VALUE)) : null;
            case "ss": {
                if (!(v instanceof org.json.JSONArray)) return null;
                org.json.JSONArray arr = (org.json.JSONArray) v;
                if (arr.length() > 1000) return null;
                java.util.Set<String> set = new java.util.HashSet<>();
                for (int i = 0; i < arr.length(); i++) {
                    Object item = arr.opt(i);
                    if (!(item instanceof String)
                            || ((String) item).length() > 4096) return null;
                    set.add((String) item);
                }
                return set;
            }
            default:
                return null;
        }
    }

    private static void applyPrefs(Context ctx, File prefsFile) throws Exception {
        org.json.JSONObject root = readJson(prefsFile);
        // valida tudo antes de mexer: prefs.json malformado não limpa as
        // preferências atuais nem aplica metade
        java.util.Map<String, java.util.Map<String, Object>> validated =
                new java.util.LinkedHashMap<>();
        for (String name : PREF_FILES) {
            org.json.JSONObject o = root.optJSONObject(name);
            if (o == null) continue;
            if (o.length() > 10000) {
                throw new java.io.IOException("prefs.json com chaves demais");
            }
            java.util.Map<String, Object> values = new java.util.LinkedHashMap<>();
            java.util.Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (!FileUtil.isSafePrefKey(k)) continue;
                org.json.JSONObject entry = o.optJSONObject(k);
                if (entry == null) continue;
                String declared = entry.optString("t", "");
                String expected = knownPrefType(name, k);
                // conhecida: tipo tem que ser o esperado; desconhecida:
                // primitivo declarado dentro dos tetos é preservado
                if (expected != null && !expected.equals(declared)) continue;
                Object value = validatedPrefValue(declared, entry.opt("v"));
                if (value != null) values.put(k, value);
            }
            validated.put(name, values);
        }
        for (java.util.Map.Entry<String, java.util.Map<String, Object>> file
                : validated.entrySet()) {
            android.content.SharedPreferences prefs = ctx
                    .getSharedPreferences(file.getKey(), Context.MODE_PRIVATE);
            android.content.SharedPreferences.Editor ed = prefs.edit();
            // sem clear cego: conhecida ausente no backup sai (substitui),
            // desconhecida atual fica, e ai_bg/pdf_externo ausentes em
            // backup antigo ficam também
            for (String currentKey : prefs.getAll().keySet()) {
                if (!file.getValue().containsKey(currentKey)
                        && knownPrefType(file.getKey(), currentKey) != null
                        && !preservePrefIfAbsent(file.getKey(), currentKey)) {
                    ed.remove(currentKey);
                }
            }
            for (java.util.Map.Entry<String, Object> e : file.getValue().entrySet()) {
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
        return importBackup(ctx, in, null);
    }

    /**
     * Importa com ou sem senha: arquivo cifrado (magic do BackupCrypto)
     * sem senha lança PasswordRequiredException p/ a tela pedir e
     * repetir; com senha, decifra p/ temporário conferindo a
     * autenticação de cada quadro e segue EXATAMENTE o caminho do ZIP
     * antigo (validação completa antes de tocar em qualquer dado).
     * Backup antigo sem senha restaura como sempre, mesmo se uma senha
     * for passada. Senha errada = WrongPasswordException, nada tocado.
     */
    public static int importBackup(Context ctx, InputStream in, char[] password)
            throws Exception {
        lockBackup();
        try {
            return importBackupLocked(ctx, in, password);
        } finally {
            BACKUP_LOCK.unlock();
        }
    }

    private static int importBackupLocked(Context ctx, InputStream in,
                                          char[] password) throws Exception {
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
            if (isEncryptedBackupFile(tmpZip)) {
                if (password == null || password.length == 0) {
                    throw new PasswordRequiredException();
                }
                // decifra p/ temporário com teto de espaço e só então
                // o ZIP em claro entra na validação de sempre; senha
                // errada/adulteração morre aqui, antes de qualquer dado
                File plainZip = new File(base, "restore-tmp-plain.zip");
                plainZip.delete();
                try {
                    long plainCap = Math.max(0, base.getUsableSpace() - reserve);
                    try (FileInputStream encIn = new FileInputStream(tmpZip);
                         FileOutputStream plainOut =
                                 new FileOutputStream(plainZip)) {
                        BackupCrypto.decrypt(encIn, plainOut, password, plainCap);
                        plainOut.flush();
                        plainOut.getFD().sync();
                    }
                    tmpZip.delete();
                    if (!plainZip.renameTo(tmpZip)) {
                        throw new java.io.IOException(
                                "Não consegui preparar o backup decifrado");
                    }
                } finally {
                    plainZip.delete();
                }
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

    /** Entradas do ZIP já validadas pelos metadados (mesma regra p/
     *  extrair e p/ validar ZIP gerado: backup irrestaurável nunca
     *  substitui o bom nem é enviado ao Drive). */
    private static java.util.List<ZipEntry> validatedEntries(
            java.util.zip.ZipFile zip) throws Exception {
        java.util.List<ZipEntry> entries = new java.util.ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        java.util.Enumeration<? extends ZipEntry> en = zip.entries();
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            String name = e.getName();
            if (e.isDirectory()) {
                String problem = FileUtil.zipEntryProblem(name, 0, 0);
                if (problem != null) {
                    throw new java.io.IOException("Backup com " + problem);
                }
                continue;
            }
            if (entries.size() >= FileUtil.MAX_BACKUP_ENTRIES) {
                throw new java.io.IOException("Backup com arquivos demais (teto de "
                        + FileUtil.MAX_BACKUP_ENTRIES + ")");
            }
            String problem = FileUtil.zipEntryProblem(
                    name, e.getSize(), e.getCompressedSize());
            if (problem != null) {
                // zip-slip, executável, subpasta, teto, zip bomb:
                // recusa o backup inteiro, nunca pula calado
                throw new java.io.IOException("Backup com " + problem);
            }
            if (!seen.add(name)) {
                throw new java.io.IOException(
                        "Backup com arquivo duplicado: " + name);
            }
            entries.add(e);
        }
        return entries;
    }

    /** Razão com tamanho real (declarado -1 só se conhece lendo). */
    private static void checkRealRatio(String name, long realSize,
                                       long compressed) throws Exception {
        if (realSize > 10L * 1024 * 1024 && compressed == 0) {
            throw new java.io.IOException(
                    "Backup suspeito (compressão absurda): " + name);
        }
        if (realSize > 10L * 1024 * 1024 && compressed > 0
                && realSize / compressed > FileUtil.MAX_ZIP_RATIO) {
            throw new java.io.IOException(
                    "Backup suspeito (compressão absurda): " + name);
        }
    }

    /**
     * Valida o ZIP inteiro antes de extrair um byte sequer — contagem,
     * whitelist de nomes/tipos, duplicadas, teto por classe/registro,
     * total x espaço livre e razão de compressão (zip bomb) — e só
     * então extrai contando os bytes reais (tamanho -1 aceito contando
     * contra o teto; declarado mentiroso ou CRC errado recusa tudo).
     * Devolve quantos arquivos havia.
     */
    private static int extractValidated(File tmpZip, File tmpDir, File base)
            throws Exception {
        String tmpCanon = tmpDir.getCanonicalPath() + File.separator;
        long usableCap = Math.max(0, base.getUsableSpace()
                - 32L * 1024 * 1024);
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(tmpZip)) {
            java.util.List<ZipEntry> entries = validatedEntries(zip);
            if (entries.isEmpty()) return 0;
            long declaredTotal = 0;
            for (ZipEntry e : entries) {
                if (e.getSize() > 0) {
                    declaredTotal += e.getSize();
                    if (declaredTotal < 0 || declaredTotal > usableCap) {
                        throw new java.io.IOException(
                                "Sem espaço livre para restaurar esse backup");
                    }
                }
            }
            long realTotal = 0;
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
                // teto: declarado quando existe; -1 conta bytes reais
                // contra o teto da classe/registro, nunca infinito
                long cap = e.getSize() >= 0 ? e.getSize()
                        : FileUtil.maxBytesForEntry(name, cls);
                long written;
                try (InputStream zin = zip.getInputStream(e)) {
                    if (zin == null) {
                        throw new java.io.IOException(
                                "Não consegui ler do backup: " + name);
                    }
                    written = cls == FileUtil.ENTRY_JSON
                            ? FileUtil.copyLimitedToFile(zin, dest, cap, null)
                            : copyEntry(zin, dest, cap);
                }
                if (e.getSize() >= 0 && written != e.getSize()) {
                    throw new java.io.IOException(
                            "Arquivo truncado no backup: " + name);
                }
                checkRealRatio(name, written, e.getCompressedSize());
                realTotal += written;
                if (realTotal < 0 || realTotal > usableCap) {
                    throw new java.io.IOException(
                            "Sem espaço livre para restaurar esse backup");
                }
                count++;
            }
            return count;
        }
    }

    private static long copyEntry(InputStream zin, File dest, long maxBytes)
            throws Exception {
        try (FileOutputStream out = new FileOutputStream(dest)) {
            long written = FileUtil.copyLimited(zin, out, maxBytes, null);
            out.flush();
            out.getFD().sync();
            return written;
        }
    }

    /** Confere um ZIP de backup já em disco (auto-backup e Drive) com
     *  EXATAMENTE as regras da extração — classe, teto, duplicada,
     *  razão, pasta estranha — lendo cada entrada p/ contar bytes reais
     *  (tamanho -1), conferir CRC e total x espaço. Só depois disso o
     *  arquivo pode substituir o anterior/ser enviado: backup
     *  irrestaurável nunca toma o lugar do bom. */
    /** Arquivo é backup com senha? (magic nos 8 primeiros bytes) */
    public static boolean isEncryptedBackupFile(File f) {
        if (f == null || !f.isFile() || f.length() < BackupCrypto.MAGIC.length) {
            return false;
        }
        byte[] head = new byte[BackupCrypto.MAGIC.length];
        try (FileInputStream in = new FileInputStream(f)) {
            int off = 0;
            while (off < head.length) {
                int n = in.read(head, off, head.length - off);
                if (n < 0) return false;
                off += n;
            }
        } catch (Exception e) {
            return false;
        }
        return BackupCrypto.looksEncrypted(head);
    }

    public static void validateBackupZip(File zipFile) throws Exception {
        if (zipFile == null || !zipFile.isFile() || zipFile.length() == 0) {
            throw new java.io.IOException("Backup temporário vazio");
        }
        if (isEncryptedBackupFile(zipFile)) {
            // cifrado não dá p/ validar por dentro sem a senha: aqui só
            // o tamanho mínimo do formato. A validação completa roda
            // na restauração, depois de decifrar e antes de tocar em
            // qualquer dado (importBackup). Quem gera cifrado valida o
            // ZIP em claro ANTES de cifrar (exportBackup/Drive).
            if (zipFile.length() <= BackupCrypto.HEADER_BYTES) {
                throw new java.io.IOException("Backup com senha truncado");
            }
            return;
        }
        boolean hasData = false;
        long realTotal = 0;
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(zipFile)) {
            java.util.List<ZipEntry> entries = validatedEntries(zip);
            byte[] buf = new byte[65536];
            for (ZipEntry e : entries) {
                String name = e.getName();
                int cls = FileUtil.classifyBackupEntry(name);
                long cap = e.getSize() >= 0 ? e.getSize()
                        : FileUtil.maxBytesForEntry(name, cls);
                long written = 0;
                try (InputStream zin = zip.getInputStream(e)) {
                    if (zin == null) {
                        throw new java.io.IOException(
                                "Não consegui ler do backup: " + name);
                    }
                    int n;
                    while ((n = zin.read(buf)) != -1) {
                        if (n == 0) continue;
                        written += n;
                        if (written > cap) {
                            throw new java.io.IOException(
                                    "Arquivo grande demais no backup: " + name);
                        }
                    }
                }
                if (e.getSize() >= 0 && written != e.getSize()) {
                    throw new java.io.IOException(
                            "Arquivo truncado no backup: " + name);
                }
                checkRealRatio(name, written, e.getCompressedSize());
                realTotal += written;
                if (realTotal < 0) {
                    throw new java.io.IOException("Backup grande demais");
                }
                // espaço livre é checagem da restauração (extractValidated),
                // não da validade do ZIP: backup na nuvem/pasta do celular
                // continua válido p/ depois de liberar espaço/desinstalar
                if (name.equals("data.json") || name.equals("midias.json")
                        || name.equals("sites.json")) {
                    hasData = true;
                }
            }
            if (!hasData || entries.isEmpty()) {
                throw new java.io.IOException("Backup gerado sem dados");
            }
        }
    }

    /** Estrutura + mídia referenciada presente, conferidos antes de
     *  qualquer restauração mexer nos dados: completo/mídias sem o
     *  arquivo referenciado (topics/trash/books/trashBooks) é recusado
     *  inteiro; leve só exige a mídia sem origem p/ reimportar. */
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
        if (scope == SCOPE_SITES) {
            validateSitesJson(root);
            return;
        }
        boolean leve = false;
        File manifest = new File(tmpDir, "backup.json");
        if (scope == SCOPE_ALL && manifest.exists()) {
            // manifesto ilegível não vira "leve" por acidente: sem ler o
            // leve, trata como completo e exige as mídias
            try {
                leve = readJson(manifest).optBoolean("leve", false);
            } catch (Exception ignored) { leve = false; }
        }
        collectReferencedMedia(root, tmpDir, leve, true);
    }

    private static void validateSitesJson(org.json.JSONObject root)
            throws Exception {
        org.json.JSONArray links = root.optJSONArray("socialLinks");
        java.util.Set<String> ids = new java.util.HashSet<>();
        if (links != null) {
            if (links.length() > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com sites demais");
            }
            for (int i = 0; i < links.length(); i++) {
                org.json.JSONObject link = links.optJSONObject(i);
                if (link == null) continue;
                String id = link.optString("id", "");
                if (!id.isEmpty() && !ids.add(id)) {
                    throw new java.io.IOException(
                            "Backup com site duplicado: " + id);
                }
            }
        }
        org.json.JSONArray history = root.optJSONArray("historico");
        if (history != null) {
            if (history.length() > FileUtil.MAX_BACKUP_ITEMS) {
                throw new java.io.IOException("Backup com histórico demais");
            }
            for (int i = 0; i < history.length(); i++) {
                org.json.JSONObject h = history.optJSONObject(i);
                String file = h == null ? "" : h.optString("arquivo", "");
                if (!file.isEmpty() && !FileUtil.isSafeFlatFileName(file)) {
                    throw new java.io.IOException(
                            "Backup com nome de arquivo inválido: " + file);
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
        if (registry.length() > FileUtil.MAX_THEME_REGISTRY_BYTES) {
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
        // presets de backup antigo: ignorados (removidos na 3.48.0)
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
        if (registry.length() > FileUtil.MAX_ICON_REGISTRY_BYTES) {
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
        if (registry.length() > FileUtil.MAX_MASCOT_REGISTRY_BYTES) {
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
        writeData(base, data, null);
    }

    private static void writeData(File base, org.json.JSONObject data,
                                  java.util.List<File[]> rollback) throws Exception {
        File tmp = new File(base, "data.json.tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.flush();
            out.getFD().sync(); // no disco antes do rename trocar o atual
        }
        // troca via tmp+.old: nunca trunca o data.json atual escrevendo
        // direto nele se o rename simples falhar
        moveFile(tmp, new File(base, "data.json"), rollback);
    }


    // ---- journal de restauração (crash no meio da troca de pastas) ----

    private static final String JOURNAL_NAME = "restore-journal.json";
    private static RestoreJournal activeJournal;

    /**
     * Marcador gravado ANTES de trocar qualquer pasta/arquivo da
     * restauração e atualizado (tmp+rename+fsync) antes de cada troca,
     * com o par (destino, .old planejado) e o snapshot das prefs.
     * Crash com journal "prepared": a abertura da Store desfaz tudo.
     * Crash com "committed" (tudo entrou, faltava limpar .old): a
     * abertura conclui a limpeza. Sem journal, nada a recuperar.
     */
    private static final class RestoreJournal {
        final File base;
        final java.util.List<File[]> pairs = new java.util.ArrayList<>();
        final java.util.Map<String, java.util.Map<String, Object>> prefsSnap;
        boolean committed = false;

        RestoreJournal(File base,
                java.util.Map<String, java.util.Map<String, Object>> prefsSnap) {
            this.base = base;
            this.prefsSnap = prefsSnap;
        }

        File journalFile() { return new File(base, JOURNAL_NAME); }

        void write() throws Exception {
            org.json.JSONObject root = new org.json.JSONObject();
            root.put("state", committed ? "committed" : "prepared");
            org.json.JSONArray arr = new org.json.JSONArray();
            for (File[] pair : pairs) {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("dest", relative(pair[0]));
                o.put("old", pair[1] == null ? "" : relative(pair[1]));
                arr.put(o);
            }
            root.put("pairs", arr);
            root.put("prefs", encodePrefsSnapshot(prefsSnap));
            File tmp = new File(base, JOURNAL_NAME + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(root.toString().getBytes(
                        java.nio.charset.StandardCharsets.UTF_8));
                out.flush();
                out.getFD().sync();
            }
            if (!tmp.renameTo(journalFile())) {
                FileUtil.atomicReplace(tmp, journalFile());
            }
            FileUtil.syncDir(base);
        }

        private String relative(File f) throws Exception {
            String basePath = base.getCanonicalPath() + File.separator;
            String path = f.getCanonicalPath();
            if (!path.startsWith(basePath)) {
                throw new java.io.IOException(
                        "Destino fora da pasta do app: " + f.getName());
            }
            return path.substring(basePath.length())
                    .replace(File.separatorChar, '/');
        }

        void register(File dest, File old) throws Exception {
            pairs.add(new File[]{dest, old});
            try {
                write();
            } catch (Exception e) {
                pairs.remove(pairs.size() - 1);
                throw e;
            }
        }

        void registerAll(java.util.List<File[]> newPairs) throws Exception {
            pairs.addAll(newPairs);
            try {
                write();
            } catch (Exception e) {
                pairs.removeAll(newPairs);
                throw e;
            }
        }

        void unregister(File dest, File old) {
            for (int i = pairs.size() - 1; i >= 0; i--) {
                if (pairs.get(i)[0].equals(dest)
                        && java.util.Objects.equals(pairs.get(i)[1], old)) {
                    pairs.remove(i);
                    break;
                }
            }
            try { write(); } catch (Exception ignored) { }
        }

        void commit() throws Exception {
            committed = true;
            write();
        }

        void finish() {
            journalFile().delete();
            new File(base, JOURNAL_NAME + ".tmp").delete();
            FileUtil.syncDir(base);
            if (activeJournal == this) activeJournal = null;
        }
    }

    private static org.json.JSONObject encodePrefsSnapshot(
            java.util.Map<String, java.util.Map<String, Object>> snap)
            throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        if (snap == null) return root;
        for (java.util.Map.Entry<String, java.util.Map<String, Object>> file
                : snap.entrySet()) {
            org.json.JSONObject o = new org.json.JSONObject();
            for (java.util.Map.Entry<String, Object> e
                    : file.getValue().entrySet()) {
                Object v = e.getValue();
                org.json.JSONObject entry = new org.json.JSONObject();
                if (v instanceof String) { entry.put("t", "s"); entry.put("v", v); }
                else if (v instanceof Boolean) { entry.put("t", "b"); entry.put("v", v); }
                else if (v instanceof Integer) { entry.put("t", "i"); entry.put("v", v); }
                else if (v instanceof Long) { entry.put("t", "l"); entry.put("v", v); }
                else if (v instanceof Float) {
                    entry.put("t", "f");
                    entry.put("v", (double) FileUtil.finiteFloat((Float) v,
                            0f, -Float.MAX_VALUE, Float.MAX_VALUE));
                } else if (v instanceof java.util.Set) {
                    entry.put("t", "ss");
                    entry.put("v", new org.json.JSONArray((java.util.Set<?>) v));
                } else continue;
                o.put(e.getKey(), entry);
            }
            root.put(file.getKey(), o);
        }
        return root;
    }

    private static java.util.Map<String, java.util.Map<String, Object>>
            decodePrefsSnapshot(org.json.JSONObject root) {
        java.util.Map<String, java.util.Map<String, Object>> snap =
                new java.util.LinkedHashMap<>();
        if (root == null) return snap;
        for (String name : PREF_FILES) {
            org.json.JSONObject o = root.optJSONObject(name);
            if (o == null) continue;
            java.util.Map<String, Object> values = new java.util.LinkedHashMap<>();
            java.util.Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                org.json.JSONObject entry = o.optJSONObject(k);
                if (entry == null) continue;
                Object value = validatedPrefValue(
                        entry.optString("t", ""), entry.opt("v"));
                if (value != null) values.put(k, value);
            }
            snap.put(name, values);
        }
        return snap;
    }

    private static RestoreJournal beginJournal(Context ctx, File base,
            java.util.Map<String, java.util.Map<String, Object>> prefsSnap)
            throws Exception {
        RestoreJournal journal = new RestoreJournal(base, prefsSnap);
        journal.write(); // marcador no disco ANTES de trocar qualquer dir
        activeJournal = journal;
        return journal;
    }

    /** Registra o par no rollback e no journal ANTES da troca física. */
    private static void registerPair(java.util.List<File[]> rollback,
                                     File dest, File old) throws Exception {
        if (suppressPairRegistration) return; // já registrado em lote
        if (rollback != null) rollback.add(new File[]{dest, old});
        if (activeJournal != null) {
            try {
                activeJournal.register(dest, old);
            } catch (Exception e) {
                if (rollback != null) rollback.remove(rollback.size() - 1);
                throw e;
            }
        }
    }

    private static boolean suppressPairRegistration = false;

    /** Registra vários pares com uma escrita só do journal (mescla de
     *  muitas mídias/favicons não vira O(n²) de fsync). */
    private static void registerPairs(java.util.List<File[]> rollback,
                                      java.util.List<File[]> pairs)
            throws Exception {
        if (pairs.isEmpty()) return;
        if (rollback != null) rollback.addAll(pairs);
        if (activeJournal != null) {
            try {
                activeJournal.registerAll(pairs);
            } catch (Exception e) {
                if (rollback != null) rollback.removeAll(pairs);
                throw e;
            }
        }
    }

    /** Troca desfeita no próprio passo: par sai do rollback/journal. */
    private static void unregisterPair(java.util.List<File[]> rollback,
                                       File dest, File old) {
        if (suppressPairRegistration) return; // par em lote fica; rollback decide
        if (rollback != null) {
            for (int i = rollback.size() - 1; i >= 0; i--) {
                if (rollback.get(i)[0].equals(dest)
                        && java.util.Objects.equals(rollback.get(i)[1], old)) {
                    rollback.remove(i);
                    break;
                }
            }
        }
        if (activeJournal != null) activeJournal.unregister(dest, old);
    }

    /**
     * Recuperação na abertura da Store: journal prepared desfaz pares
     * (arquivos e prefs), committed só descarta os .old. Devolve false
     * se algo não pôde ser desfeito/concluído (journal fica p/ próxima
     * abertura e a UI pode avisar). Sem journal, true.
     */
    public static boolean recoverInterruptedRestore(Context ctx, File base) {
        File journalFile = new File(base, JOURNAL_NAME);
        new File(base, JOURNAL_NAME + ".tmp").delete();
        if (!journalFile.isFile()) return true;
        try {
            org.json.JSONObject root = readJson(journalFile);
            boolean committed = "committed".equals(root.optString("state", ""));
            org.json.JSONArray pairs = root.optJSONArray("pairs");
            boolean ok = true;
            if (pairs != null) {
                for (int i = pairs.length() - 1; i >= 0; i--) {
                    org.json.JSONObject o = pairs.optJSONObject(i);
                    if (o == null) { ok = false; continue; }
                    String destRel = o.optString("dest", "");
                    String oldRel = o.optString("old", "");
                    if (!isSafeJournalPath(destRel)
                            || (!oldRel.isEmpty()
                                    && !isSafeJournalPath(oldRel))) {
                        ok = false;
                        continue;
                    }
                    File dest = new File(base, destRel);
                    File old = oldRel.isEmpty() ? null : new File(base, oldRel);
                    int action = FileUtil.restoreRecoveryAction(committed,
                            old != null, old != null && old.exists(),
                            dest.exists());
                    if (action == FileUtil.RECOVER_DISCARD_OLD) {
                        deleteRecursively(old);
                        if (old.exists()) ok = false;
                    } else if (action == FileUtil.RECOVER_UNDO) {
                        deleteRecursively(dest);
                        if (old != null && old.exists()) {
                            File parent = dest.getParentFile();
                            if (parent != null) parent.mkdirs();
                            if (!old.renameTo(dest)) ok = false;
                        }
                    }
                }
            }
            if (!committed && ok) {
                restorePrefsSnapshot(ctx,
                        decodePrefsSnapshot(root.optJSONObject("prefs")));
            }
            if (ok) {
                journalFile.delete();
                deleteRecursively(new File(base, "restore-tmp"));
                new File(base, "restore-tmp.zip").delete();
                cleanTmpRestoreFiles(base);
                FileUtil.syncDir(base);
            }
            return ok;
        } catch (Exception e) {
            return false; // journal fica; próxima abertura tenta de novo
        }
    }

    private static boolean isSafeJournalPath(String rel) {
        return rel != null && !rel.isEmpty() && rel.length() <= 512
                && !rel.startsWith("/") && !rel.contains("\\")
                && !rel.contains("//") && !rel.equals("..")
                && !rel.startsWith("../") && !rel.contains("/../")
                && !rel.endsWith("/..");
    }

    private static void cleanTmpRestoreFiles(File base) {
        File[] kids = base.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isFile() && k.getName().endsWith(".tmp-restore")) {
                k.delete();
            } else if (k.isDirectory()) {
                File[] inner = k.listFiles();
                if (inner != null) for (File f : inner) {
                    if (f.isFile() && f.getName().endsWith(".tmp-restore")) {
                        f.delete();
                    }
                }
            }
        }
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
        RestoreJournal journal = beginJournal(ctx, base, prefsSnap);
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
            journal.commit(); // ponto de não-retorno, gravado no disco
        } catch (Exception | Error e) {
            // arquivos E preferências voltam: nada de metade restaurada.
            // Rollback incompleto mantém o journal p/ a próxima abertura
            boolean undone = rollbackAll(rollback);
            restorePrefsSnapshot(ctx, prefsSnap);
            if (undone) journal.finish();
            else if (activeJournal == journal) activeJournal = null;
            throw e;
        }
        if (discardOld(rollback)) journal.finish();
        else if (activeJournal == journal) activeJournal = null;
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
            registerPair(rollback, to, old);
            if (!to.renameTo(old)) {
                unregisterPair(rollback, to, old);
                throw new java.io.IOException("Não consegui remover " + name);
            }
        }
    }

    /** Desfaz substituições na ordem inversa: apaga o novo, volta o
     *  .old. True só se tudo voltou (senão o journal fica p/ recuperar
     *  na próxima abertura). Par cujo .old planejado não existe e o
     *  destino continua lá = troca nem começou: destino é o original. */
    private static boolean rollbackAll(java.util.List<File[]> rollback) {
        boolean ok = true;
        for (int i = rollback.size() - 1; i >= 0; i--) {
            File dest = rollback.get(i)[0];
            File old = rollback.get(i)[1];
            int action = FileUtil.restoreRecoveryAction(false, old != null,
                    old != null && old.exists(), dest.exists());
            if (action != FileUtil.RECOVER_UNDO) continue;
            deleteRecursively(dest);
            if (old != null && old.exists()) {
                File parent = dest.getParentFile();
                if (parent != null) parent.mkdirs();
                if (!old.renameTo(dest)) ok = false;
            }
        }
        return ok;
    }

    private static boolean discardOld(java.util.List<File[]> rollback) {
        boolean ok = true;
        for (File[] pair : rollback) {
            if (pair[1] != null) {
                deleteRecursively(pair[1]);
                if (pair[1].exists()) ok = false;
            }
        }
        return ok;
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
        File old = to.exists() ? unusedOldSibling(to) : null;
        registerPair(rollback, to, old);
        try {
            if (old != null && !to.renameTo(old)) {
                throw new java.io.IOException(
                        "Não consegui guardar a pasta atual: " + to.getName());
            }
            to.mkdirs();
            if (from.isDirectory()) moveRecursively(from, to);
        } catch (Exception | Error e) {
            // desfaz aqui mesmo e tira o par: rollback externo não pode
            // apagar de novo a pasta original já restaurada
            if (old != null && old.exists()) {
                deleteRecursively(to);
                old.renameTo(to);
            } else if (old == null) {
                deleteRecursively(to);
            }
            unregisterPair(rollback, to, old);
            throw e;
        }
        if (rollback == null && old != null) {
            deleteRecursively(old);
            unregisterPair(null, to, old);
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
            old = to.exists() ? unusedOldSibling(to) : null;
            registerPair(rollback, to, old);
            if (old != null && !to.renameTo(old)) {
                throw new java.io.IOException(
                        "Não consegui guardar o arquivo atual: " + to.getName());
            }
            if (!tmp.renameTo(to)) {
                throw new java.io.IOException(
                        "Não consegui instalar o arquivo restaurado: " + to.getName());
            }
            FileUtil.syncFile(to);
            FileUtil.syncDir(parent);
        } catch (Exception | Error e) {
            tmp.delete();
            if (old != null && old.exists() && !to.exists()) {
                old.renameTo(to);
            }
            // par só sai se o destino voltou a ser o original (ou nunca
            // saiu); se o novo entrou e algo depois falhou, fica no
            // rollback/journal p/ desfazer
            boolean restoredOriginal = old == null
                    ? !to.exists()
                    : !old.exists() && to.exists();
            if (restoredOriginal) unregisterPair(rollback, to, old);
            throw e;
        }
        from.delete(); // só sobra no caminho de cópia; no rename já foi
        if (rollback == null && old != null) {
            deleteRecursively(old);
            unregisterPair(null, to, old);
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
        RestoreJournal journal = beginJournal(ctx, base, snapshotPrefs(ctx));
        try {
            moveMediaDir(new File(tmpDir, "images"), new File(base, "images"),
                    true, rollback);
            moveMediaDir(new File(tmpDir, "books"), new File(base, "books"),
                    true, rollback);
            writeData(base, current, rollback);
            journal.commit();
        } catch (Exception | Error e) {
            boolean undone = rollbackAll(rollback);
            if (undone) journal.finish();
            else if (activeJournal == journal) activeJournal = null;
            throw e;
        }
        if (discardOld(rollback)) journal.finish();
        else if (activeJournal == journal) activeJournal = null;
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
        java.util.List<File[]> rollback = new java.util.ArrayList<>();
        RestoreJournal journal = beginJournal(ctx, base, prefsSnap);
        try {
            // favicons ANTES do writeData, com rollback/journal: falha
            // depois desfaz favicon, páginas e dados juntos — nunca
            // dados restaurados com erro (ou favicon novo sobre dado velho)
            File favFrom = new File(tmpDir, "favicons");
            if (favFrom.isDirectory()) {
                // extração já validou a whitelist favicons/<host>.png
                File favTo = new File(base, SiteFavicons.DIR);
                favTo.mkdirs();
                moveRecursively(favFrom, favTo, rollback);
                SiteFavicons.clearMemory();
            }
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
            writeData(base, current, rollback);
            journal.commit();
        } catch (Exception | Error e) {
            boolean undone = rollbackAll(rollback);
            restorePrefsSnapshot(ctx, prefsSnap);
            SiteFavicons.clearMemory();
            if (undone) journal.finish();
            else if (activeJournal == journal) activeJournal = null;
            throw e;
        }
        if (discardOld(rollback)) journal.finish();
        else if (activeJournal == journal) activeJournal = null;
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
        if (rollback != null && !suppressPairRegistration) {
            // mescla: planeja todos os pares e grava o journal uma vez
            // antes de mover o primeiro arquivo
            java.util.List<File[]> planned = new java.util.ArrayList<>();
            java.util.List<File[]> moves = new java.util.ArrayList<>();
            collectMoves(from, to, planned, moves);
            registerPairs(rollback, planned);
            suppressPairRegistration = true;
            try {
                for (File[] move : moves) {
                    File parent = move[1].getParentFile();
                    if (parent != null) parent.mkdirs();
                    moveFile(move[0], move[1], rollback);
                }
            } finally {
                suppressPairRegistration = false;
            }
            return;
        }
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            File dest = new File(to, k.getName());
            if (k.isDirectory()) {
                dest.mkdirs();
                moveRecursively(k, dest, rollback);
            } else {
                moveFile(k, dest, rollback);
            }
        }
    }

    private static void collectMoves(File from, File to,
            java.util.List<File[]> planned, java.util.List<File[]> moves) {
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            File dest = new File(to, k.getName());
            if (k.isDirectory()) {
                collectMoves(k, dest, planned, moves);
            } else {
                File old = dest.exists() ? unusedOldSibling(dest) : null;
                planned.add(new File[]{dest, old});
                moves.add(new File[]{k, dest});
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

    /** Candidato a backup só conta validado (mesmas regras da
     *  extração): .old/.tmp de auto-backup interrompido podem ser a
     *  única cópia boa, mas truncado nunca é oferecido p/ restaurar. */
    private static boolean isValidBackupFile(File f) {
        try {
            validateBackupZip(f);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isValidBackupUri(Context ctx, Uri uri) {
        File check = new File(ctx.getCacheDir(),
                "phone-backup-check-" + System.nanoTime() + ".zip");
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return false;
            long cap = Math.max(1, check.getParentFile().getUsableSpace()
                    - 32L * 1024 * 1024);
            FileUtil.copyLimitedToFile(in, check, cap, null);
            return isValidBackupFile(check);
        } catch (Exception e) {
            return false;
        } finally {
            check.delete();
        }
    }

    /** Procura o backup salvo na pasta Download/VICTOR CRIA do celular:
     *  oficial, depois .old, depois .tmp — todos validados. Crash no
     *  meio do auto-backup (antes do rename final) não esconde a cópia
     *  boa que ficou com nome temporário. */
    public static Uri findPhoneBackup(Context ctx) {
        String[] names = {BACKUP_NAME,
                "victor-cria-backup.old.zip",
                "victor-cria-backup.tmp.zip"};
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                String rel = Environment.DIRECTORY_DOWNLOADS + "/VICTOR CRIA";
                for (String name : names) {
                    Uri uri = findPhoneEntry(ctx, name, rel);
                    if (uri != null && isValidBackupUri(ctx, uri)) return uri;
                }
                return null;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "VICTOR CRIA");
            for (String name : names) {
                File f = new File(dir, name);
                if (f.isFile() && isValidBackupFile(f)) return Uri.fromFile(f);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Backup deixado na pasta externa do app (identificado ao abrir),
     *  também validado antes de ser oferecido. */
    public static File findAutoBackup(Context ctx) {
        File ext = ctx.getExternalFilesDir(null);
        if (ext == null) return null;
        for (String name : new String[]{BACKUP_NAME,
                "victor-cria-backup.old.zip",
                "victor-cria-backup.tmp.zip"}) {
            File f = new File(ext, name);
            if (f.isFile() && isValidBackupFile(f)) return f;
        }
        return null;
    }
}
