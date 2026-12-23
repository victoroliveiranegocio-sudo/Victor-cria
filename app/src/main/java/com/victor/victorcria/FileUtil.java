package com.victor.victorcria;

import android.graphics.BitmapFactory;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.Locale;

/** Arquivos e imagens em disco: tamanhos, limpeza de cache e
 *  reconhecimento de imagem/PDF. Extraído da MainActivity.
 *
 *  Também concentra as regras puras (testáveis sem aparelho) de
 *  importação/backup/Drive: tetos de tamanho/contagem, nomes seguros
 *  (anti zip-slip/path traversal), cópia em streaming com teto e
 *  cancelamento, checksum e troca atômica com rollback. Quem importa
 *  arquivo de fora (ZIP de backup, pasta, site, Drive) passa por aqui
 *  para nenhum caminho confiar no tamanho/nome declarado pela origem. */
public final class FileUtil {
    private FileUtil() { }

    // ---- tetos de importação (generosos p/ uso real, finitos p/ abuso) ----
    /** Imagem baixada da web (mesmo teto histórico do NetUtil). */
    public static final long MAX_WEB_IMAGE_BYTES = 80L * 1024 * 1024;
    /** Imagem copiada do celular/backup: foto/scan grande cabe, infinito não. */
    public static final long MAX_IMAGE_BYTES = 256L * 1024 * 1024;
    /** Livro PDF dentro de backup. */
    public static final long MAX_BOOK_BYTES = 1024L * 1024 * 1024;
    /** JSON do backup (data/midias/sites/prefs/backup): lido em memória. */
    public static final long MAX_JSON_BYTES = 64L * 1024 * 1024;
    /** Entradas num ZIP de backup (pastas+imagens+livros de uma vida). */
    public static final int MAX_BACKUP_ENTRIES = 50_000;
    /** Itens de mídia referenciados num JSON de backup. */
    public static final int MAX_BACKUP_ITEMS = 100_000;
    /** Razão descompactado/comprimido acima disso (e >10 MB) = zip bomb. */
    public static final long MAX_ZIP_RATIO = 200;
    /** Itens por lote de importação (pasta/web/Pinterest). */
    public static final int MAX_IMPORT_ITEMS = 20_000;
    /** Pastas varridas numa importação de árvore do celular. */
    public static final int MAX_IMPORT_DIRS = 10_000;
    /** URLs candidatas tentadas por imagem da web. */
    public static final int MAX_CANDIDATE_URLS = 8;
    /** Tetos únicos por classe/registro do ZIP (extração e validação
     *  do ZIP gerado usam exatamente os mesmos números). */
    public static final long MAX_THEME_ENTRY_BYTES = 12L * 1024 * 1024;
    public static final long MAX_THEME_REGISTRY_BYTES = 64L * 1024;
    public static final long MAX_ICON_ENTRY_BYTES = 256L * 1024;
    public static final long MAX_ICON_REGISTRY_BYTES = 8L * 1024 * 1024;
    public static final long MAX_FAVICON_ENTRY_BYTES = 512L * 1024;
    public static final long MAX_MASCOT_REGISTRY_BYTES = 256L * 1024;
    public static final long MAX_AI_BG_ENTRY_BYTES = 16L * 1024 * 1024;
    public static final long MAX_AI_BG_REGISTRY_BYTES = 1024L * 1024;
    /** Varredura da pasta de livros: tetos que devolvem erro (nunca
     *  biblioteca parcial tratada como completa). */
    public static final int MAX_SCAN_DIRS = 10_000;
    public static final int MAX_SCAN_ENTRIES = 100_000;
    public static final int MAX_SCAN_BOOKS = 20_000;
    public static final int MAX_SCAN_DEPTH = 32;
    public static final int MAX_SCAN_PATH_CHARS = 1024;
    public static final int MAX_SCAN_NAME_CHARS = 512;

    /** Cancelamento cooperativo de cópia/download (checado por bloco). */
    public interface CancelCheck {
        boolean isCancelled();
    }

    /**
     * Copia em streaming com teto rígido: estourar o teto ou cancelar
     * lança IOException e quem chamou apaga o parcial — nunca devolve
     * "copiou" pela metade. Devolve os bytes copiados.
     */
    public static long copyLimited(InputStream in, OutputStream out,
                                   long maxBytes, CancelCheck cancel)
            throws IOException {
        if (in == null) throw new IOException("sem acesso à origem");
        byte[] buf = new byte[65536];
        long total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            if (n == 0) continue;
            if (cancel != null && cancel.isCancelled()) {
                throw new IOException("cancelado");
            }
            total += n;
            if (total > maxBytes) {
                throw new IOException("arquivo grande demais (teto de "
                        + (maxBytes / (1024 * 1024)) + " MB)");
            }
            out.write(buf, 0, n);
        }
        if (cancel != null && cancel.isCancelled()) {
            throw new IOException("cancelado");
        }
        out.flush();
        return total;
    }

    /** Como copyLimited, mas grava em arquivo e força fsync no fim:
     *  o que foi dado como salvo está no disco, não só no cache do SO. */
    public static long copyLimitedToFile(InputStream in, File dest,
                                         long maxBytes, CancelCheck cancel)
            throws IOException {
        File parent = dest.getParentFile();
        if (parent != null) parent.mkdirs();
        try (FileOutputStream out = new FileOutputStream(dest)) {
            long total = copyLimited(in, out, maxBytes, cancel);
            out.getFD().sync();
            return total;
        }
    }

    /** fsync de um arquivo já gravado (best effort: alguns FS recusam). */
    public static void syncFile(File f) {
        if (f == null || !f.isFile()) return;
        try (FileOutputStream out = new FileOutputStream(f, true)) {
            out.getFD().sync();
        } catch (Exception ignored) { }
    }

    public static void deleteQuietly(File f) {
        if (f != null) {
            try { f.delete(); } catch (Exception ignored) { }
        }
    }

    /**
     * Troca dest pelo temporário sem janela sem arquivo: o atual vira
     * .old (nome livre, nunca apaga .old de tentativa anterior), o novo
     * renomeia para o destino e só então o .old sai. Falha em qualquer
     * ponto devolve o antigo ao lugar e lança — nunca sucesso parcial.
     * tmp e dest devem estar na mesma pasta (rename atômico).
     */
    public static void atomicReplace(File tmp, File dest) throws IOException {
        if (tmp == null || !tmp.isFile()) {
            throw new IOException("temporário sumiu: "
                    + (tmp == null ? "?" : tmp.getName()));
        }
        File parent = dest.getParentFile();
        if (parent != null) parent.mkdirs();
        if (!dest.exists()) {
            if (!tmp.renameTo(dest)) {
                throw new IOException("não consegui instalar " + dest.getName());
            }
            syncFile(dest);
            syncDir(parent);
            return;
        }
        File old = unusedOldSibling(dest);
        if (!dest.renameTo(old)) {
            throw new IOException("não consegui guardar o atual: " + dest.getName());
        }
        if (!tmp.renameTo(dest)) {
            if (!old.renameTo(dest)) {
                throw new IOException("falha ao instalar " + dest.getName()
                        + " e ao voltar o anterior (guardado em "
                        + old.getName() + ")");
            }
            throw new IOException("não consegui instalar " + dest.getName());
        }
        deleteQuietly(old);
        syncFile(dest);
        syncDir(parent);
    }

    /** fsync da pasta (best effort): o rename também precisa sobreviver
     *  a queda de energia, não só o conteúdo do arquivo. */
    public static void syncDir(File dir) {
        if (dir == null || !dir.isDirectory()) return;
        try (java.io.RandomAccessFile raf =
                     new java.io.RandomAccessFile(dir, "r")) {
            raf.getFD().sync();
        } catch (Exception ignored) { }
    }

    /** Nome .old livre ao lado do destino. */
    public static File unusedOldSibling(File to) {
        File parent = to.getParentFile();
        File old = new File(parent, to.getName() + ".old");
        for (int i = 1; old.exists(); i++) {
            old = new File(parent, to.getName() + ".old-" + i);
        }
        return old;
    }

    // ---- nomes seguros / whitelist do ZIP de backup ----

    /** Nome de arquivo "chapado": sem pasta, sem .., sem controle.
     *  É o formato de toda mídia do app (UUID.ext) e do campo file do
     *  data.json — qualquer outra coisa num backup é travessia. */
    public static boolean isSafeFlatFileName(String name) {
        if (name == null || name.isEmpty() || name.length() > 255) return false;
        if (name.equals(".") || name.equals("..")) return false;
        if (name.startsWith(".")) return false; // oculto/.tmp/.old não é mídia
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '/' || c == '\\' || c == 0 || c < 0x20 || c == 0x7F) {
                return false;
            }
        }
        return true;
    }

    public static String extensionOf(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isAllowedImageExtension(String ext) {
        if (ext == null) return false;
        switch (ext.toLowerCase(Locale.ROOT)) {
            case "jpg": case "jpeg": case "png": case "webp": case "gif":
            case "bmp": case "heic": case "heif": case "avif":
            case "tif": case "tiff": case "ico": case "img":
                return true;
            default:
                return false;
        }
    }

    // classes de entrada do ZIP de backup
    public static final int ENTRY_INVALID = -1;
    public static final int ENTRY_JSON = 0;
    public static final int ENTRY_IMAGE = 1;
    public static final int ENTRY_BOOK = 2;
    public static final int ENTRY_PROFILE = 3;
    public static final int ENTRY_THEME = 4;
    public static final int ENTRY_ICON_PACK = 5;
    public static final int ENTRY_FAVICON = 6;
    public static final int ENTRY_MASCOT = 7;
    public static final int ENTRY_AI_BG = 8;

    /**
     * Whitelist exata do que o exportBackup grava — nada além disso é
     * extraído de um ZIP de backup: JSONs conhecidos na raiz, foto/capa/
     * tema .img na raiz, images/<arquivo de imagem chapado> e
     * books/<arquivo .pdf chapado>. Subpasta, absoluto, "..", barra
     * invertida, executável ou nome estranho = ENTRY_INVALID e o backup
     * inteiro é recusado (não extrai metade dizendo sucesso).
     */
    public static int classifyBackupEntry(String name) {
        if (name == null || name.isEmpty() || name.length() > 512) {
            return ENTRY_INVALID;
        }
        if (name.indexOf('\\') >= 0 || name.startsWith("/")
                || name.contains("//")) {
            return ENTRY_INVALID;
        }
        switch (name) {
            case "backup.json": case "data.json": case "midias.json":
            case "sites.json": case "prefs.json":
                return ENTRY_JSON;
            case "profile-photo.img": case "profile-cover.img":
            case "theme-photo.img":
                return ENTRY_PROFILE;
            default:
                break;
        }
        if (name.startsWith("images/")) {
            String flat = name.substring("images/".length());
            if (isSafeFlatFileName(flat)
                    && isAllowedImageExtension(extensionOf(flat))) {
                return ENTRY_IMAGE;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("themes/")) {
            String flat = name.substring("themes/".length());
            String ext = extensionOf(flat);
            if (isSafeFlatFileName(flat)
                    && ("json".equals(ext) || "ttf".equals(ext)
                            || "otf".equals(ext))) {
                return ENTRY_THEME;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("icons/")) {
            // pacotes de ícones instalados ("+ ícones"): só o registro
            // e icons/<id-do-pacote>/<chave-do-glifo>.png, nada além
            String rest = name.substring("icons/".length());
            if (rest.equals("registry.json")) return ENTRY_ICON_PACK;
            String[] parts = rest.split("/", -1);
            if (parts.length == 2
                    && parts[0].matches("[a-z0-9][a-z0-9-]{0,48}")
                    && parts[1].matches("[a-z_]+\\.png")) {
                return ENTRY_ICON_PACK;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("favicons/")) {
            // favicon real dos sites salvos: só favicons/<host>.png
            String flat = name.substring("favicons/".length());
            if (flat.matches("[a-z0-9][a-z0-9.-]*\\.png")
                    && !flat.contains("..")) {
                return ENTRY_FAVICON;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("mascotes/")) {
            // pacotes de mascote ("+ mascotes"): só o registro e
            // mascotes/<id>/<emoção>.gif, nada além
            String rest = name.substring("mascotes/".length());
            if (rest.equals("registry.json")) return ENTRY_MASCOT;
            String[] parts = rest.split("/", -1);
            if (parts.length == 2
                    && parts[0].matches("[a-z0-9][a-z0-9-]{0,48}")
                    && parts[1].matches("[a-z-]+\\.(gif|webp)")) {
                return ENTRY_MASCOT;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("geracao-ia/")) {
            // pasta GERAÇÃO POR IA: só o registro e
            // geracao-ia/<id>.jpg|png|webp chapado, nada além
            String flat = name.substring("geracao-ia/".length());
            if (flat.equals("registry.json")) return ENTRY_AI_BG;
            String ext = extensionOf(flat);
            if (isSafeFlatFileName(flat)
                    && flat.substring(0, Math.max(0, flat.length()
                            - ext.length() - 1))
                            .matches("[a-z0-9][a-z0-9-]{0,48}")
                    && ("jpg".equals(ext) || "png".equals(ext)
                            || "webp".equals(ext))) {
                return ENTRY_AI_BG;
            }
            return ENTRY_INVALID;
        }
        if (name.startsWith("books/")) {
            String flat = name.substring("books/".length());
            if (isSafeFlatFileName(flat) && "pdf".equals(extensionOf(flat))) {
                return ENTRY_BOOK;
            }
            return ENTRY_INVALID;
        }
        return ENTRY_INVALID;
    }

    /** Teto de bytes descompactados por classe de entrada. */
    public static long maxBytesForEntryClass(int entryClass) {
        switch (entryClass) {
            case ENTRY_JSON: return MAX_JSON_BYTES;
            case ENTRY_IMAGE: case ENTRY_PROFILE: return MAX_IMAGE_BYTES;
            case ENTRY_BOOK: return MAX_BOOK_BYTES;
            case ENTRY_THEME: return MAX_THEME_ENTRY_BYTES;
            case ENTRY_ICON_PACK: return MAX_ICON_ENTRY_BYTES;
            case ENTRY_FAVICON: return MAX_FAVICON_ENTRY_BYTES;
            case ENTRY_MASCOT: return MascotPack.MAX_GIF_BYTES; // teto do GIF de emoção
            case ENTRY_AI_BG: return MAX_AI_BG_ENTRY_BYTES;
            default: return 0;
        }
    }


    /** Teto exato da entrada: registry.json tem teto próprio (o registro
     *  de ícones pode passar do teto de um PNG; o de mascotes/fundos é
     *  bem menor que o da mídia). Extração e validação compartilham. */
    public static long maxBytesForEntry(String name, int entryClass) {
        if (name != null) {
            switch (name) {
                case "themes/registry.json": return MAX_THEME_REGISTRY_BYTES;
                case "icons/registry.json": return MAX_ICON_REGISTRY_BYTES;
                case "mascotes/registry.json": return MAX_MASCOT_REGISTRY_BYTES;
                case "geracao-ia/registry.json": return MAX_AI_BG_REGISTRY_BYTES;
                default: break;
            }
        }
        return maxBytesForEntryClass(entryClass);
    }

    /** Pastas que podem aparecer como entrada de diretório no ZIP. */
    public static boolean isAllowedBackupDirectory(String name) {
        if (name == null) return false;
        switch (name) {
            case "images/": case "books/": case "themes/":
            case "icons/": case "favicons/": case "mascotes/":
            case "geracao-ia/":
                return true;
            default:
                return name.matches("icons/[a-z0-9][a-z0-9-]{0,48}/")
                        || name.matches("mascotes/[a-z0-9][a-z0-9-]{0,48}/");
        }
    }

    /**
     * Problema de uma entrada do ZIP a partir dos metadados, ou null se
     * ok. Tamanho -1 (não declarado) NÃO é recusado aqui: quem lê conta
     * os bytes reais contra o teto da classe (copyLimited) e confere a
     * razão com o tamanho real — aceitar contando, nunca confiando.
     * Razão só com tamanho real/conhecido >10 MB e comprimido >0.
     */
    public static String zipEntryProblem(String name, long size,
                                         long compressed) {
        if (name != null && name.endsWith("/")) {
            return isAllowedBackupDirectory(name)
                    ? null : "pasta estranha: " + name;
        }
        int cls = classifyBackupEntry(name);
        if (cls == ENTRY_INVALID) return "arquivo não permitido: " + name;
        if (size < -1) return "tamanho inválido: " + name;
        if (size > maxBytesForEntry(name, cls)) {
            return "arquivo grande demais: " + name;
        }
        if (size > 10L * 1024 * 1024 && compressed == 0) {
            return "compressão absurda: " + name;
        }
        if (size > 10L * 1024 * 1024 && compressed > 0
                && size / compressed > MAX_ZIP_RATIO) {
            return "compressão absurda: " + name;
        }
        return null;
    }

    /** ID chapado seguro p/ virar nome de arquivo (thumb): sem pasta,
     *  sem .., sem controle, tamanho finito. UUID cabe; documentId de
     *  livro externo (com / e :) não cabe — esse nunca vira caminho. */
    public static boolean isSafeFlatId(String id) {
        if (id == null || id.isEmpty() || id.length() > 128) return false;
        if (id.contains("..") || id.endsWith(".")) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.';
            if (!ok) return false;
            if (i == 0 && !(Character.isLetterOrDigit(c))) return false;
        }
        return true;
    }

    /** Nome do thumb a partir do ID: ID seguro mantém o nome histórico;
     *  ID externo/hostil vira hash determinístico — nunca subcaminho. */
    public static String safeThumbFileName(String id) {
        if (isSafeFlatId(id)) return id + ".jpg";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    (id == null ? "" : id).getBytes(
                            java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("id-");
            for (byte b : digest) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.append(".jpg").toString();
        } catch (Exception e) {
            return "id-invalido.jpg";
        }
    }

    /** Float finito dentro da faixa: NaN/Infinity (memória, backup
     *  editado, pref corrompida) nunca trava serialização/save. */
    public static float finiteFloat(float v, float fallback,
                                    float min, float max) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return fallback;
        return Math.max(min, Math.min(max, v));
    }

    public static float finiteFloat(double v, float fallback,
                                    float min, float max) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return fallback;
        return Math.max(min, Math.min(max, (float) v));
    }

    /** Mídia referenciada precisa estar no ZIP? Completo/mídias: sim,
     *  sempre. Leve: só a sem origem p/ reimportar (a com origem volta
     *  do caminho/URL e a falha dela é contada na restauração). */
    public static boolean mediaFileRequired(boolean leve, boolean hasOrigin) {
        return !leve || !hasOrigin;
    }

    /** Referenciados que não entraram no ZIP (export não diz sucesso). */
    public static java.util.List<String> missingReferenced(
            java.util.Set<String> required, java.util.Set<String> added) {
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (required != null) {
            for (String r : required) {
                if (added == null || !added.contains(r)) missing.add(r);
            }
        }
        java.util.Collections.sort(missing);
        return missing;
    }

    /** Confirmação do Drive: tamanho E md5 presentes e iguais. Ausente
     *  não é "provavelmente ok" — é confirmação que não veio. */
    public static boolean remoteBackupMatches(long remoteSize, long total,
                                              String remoteMd5,
                                              String localMd5) {
        return total > 0 && remoteSize == total
                && remoteMd5 != null && !remoteMd5.trim().isEmpty()
                && checksumMatches(remoteMd5, localMd5);
    }

    /** Resposta 308 sem avançar (ou voltando) conta como falha: repetir
     *  o mesmo PUT em laço nunca termina nem progride. */
    public static boolean uploadMadeNoProgress(long sentBefore,
                                               long nextOffset) {
        return nextOffset <= sentBefore;
    }

    // recuperação de restauração interrompida (journal)
    public static final int RECOVER_KEEP = 0;    // não mexer
    public static final int RECOVER_UNDO = 1;    // apagar novo, voltar .old
    public static final int RECOVER_DISCARD_OLD = 2; // concluir: apagar .old

    /**
     * Decisão por par (destino, .old planejado) do journal:
     * - committed: o novo já é o oficial, só descartar o .old;
     * - prepared com .old presente: a troca começou, desfazer;
     * - prepared com .old planejado mas ausente e destino presente: a
     *   troca nem começou (destino ainda é o original), não mexer;
     * - prepared sem .old planejado (destino não existia) e destino
     *   presente: o novo entrou, desfazer apagando.
     */
    public static int restoreRecoveryAction(boolean committed,
                                            boolean plannedOld,
                                            boolean oldExists,
                                            boolean destExists) {
        if (committed) return oldExists ? RECOVER_DISCARD_OLD : RECOVER_KEEP;
        if (oldExists) return RECOVER_UNDO;
        if (!plannedOld && destExists) return RECOVER_UNDO;
        return RECOVER_KEEP;
    }

    /** Thumb em disco ainda vale? Além de existir e ser mais novo que a
     *  fonte: tamanho plausível e dimensões de thumb (não o original
     *  copiado, não 0x0, não maior que o alvo com folga). */
    public static boolean thumbSizeLooksValid(long sourceBytes,
                                              long thumbBytes,
                                              int thumbWidth,
                                              int thumbHeight,
                                              int targetPx) {
        if (sourceBytes <= 0 || thumbBytes <= 0) return false;
        if (thumbWidth <= 0 || thumbHeight <= 0 || targetPx <= 0) return false;
        int maxDim = Math.max(thumbWidth, thumbHeight);
        // thumb gerado é amostrado p/ ~target; o dobro é folga p/ fonte
        // pequena/EXIF. Acima disso é original disfarçado: regenera.
        return maxDim <= Math.max(targetPx * 2, 512);
    }

    /** Chave de preferência restaurável: curta, sem controle/espaço. */
    public static boolean isSafePrefKey(String key) {
        if (key == null || key.isEmpty() || key.length() > 128) return false;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c <= 0x20 || c == 0x7F) return false;
        }
        return true;
    }

    /** Extensão segura p/ arquivo novo a partir de mime/URL de fora:
     *  só [a-z0-9]{1,5}, senão "jpg" — nunca vira subcaminho. */
    public static String safeExtension(String ext) {
        if (ext == null) return "jpg";
        String e = ext.trim().toLowerCase(Locale.ROOT);
        if (e.startsWith(".")) e = e.substring(1);
        if (e.isEmpty() || e.length() > 5) return "jpg";
        for (int i = 0; i < e.length(); i++) {
            char c = e.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))) return "jpg";
        }
        return e;
    }

    // ---- checksum (Drive devolve md5Checksum; SHA-256 p/ uso local) ----

    public static String md5Hex(File f) throws IOException {
        return digestHex(f, "MD5");
    }

    public static String sha256Hex(File f) throws IOException {
        return digestHex(f, "SHA-256");
    }

    private static String digestHex(File f, String algorithm) throws IOException {
        MessageDigest md;
        try {
            md = MessageDigest.getInstance(algorithm);
        } catch (Exception e) {
            throw new IOException("checksum indisponível", e);
        }
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) {
                if (n > 0) md.update(buf, 0, n);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
        return sb.toString();
    }

    /** Comparação de checksum vindo da rede: hex, sem caixa/espaço. */
    public static boolean checksumMatches(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) return false;
        String e = expectedHex.trim().toLowerCase(Locale.ROOT);
        String a = actualHex.trim().toLowerCase(Locale.ROOT);
        return !e.isEmpty() && e.equals(a);
    }

    // ---- Range / Content-Range (retomada Drive) ----

    /** "bytes inicio-fim/total" do upload resumível e do download. */
    public static String contentRange(long start, long endInclusive, long total) {
        return "bytes " + start + "-" + endInclusive + "/" + total;
    }

    /**
     * Próximo byte a enviar a partir do header Range da resposta 308 do
     * Drive ("bytes=0-12345" = já tem até 12345). Sem header = nada
     * confirmado ainda (0). Header malformado = -1 (não confiar).
     */
    public static long nextOffsetFromRangeHeader(String range, long total) {
        if (range == null || range.trim().isEmpty()) return 0;
        String r = range.trim().toLowerCase(Locale.ROOT);
        if (!r.startsWith("bytes=")) return -1;
        String spec = r.substring("bytes=".length()).trim();
        int dash = spec.indexOf('-');
        if (dash <= 0) return -1;
        try {
            long start = Long.parseLong(spec.substring(0, dash).trim());
            long end = Long.parseLong(spec.substring(dash + 1).trim());
            if (start != 0 || end < start || end >= total) return -1;
            return end + 1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Confere o Content-Range de uma resposta 206 de download
     * ("bytes inicio-fim/total"): só aceita se começa exatamente onde
     * o parcial parou e o total bate com o esperado (quando conhecido).
     */
    public static boolean contentRangeMatches(String header, long expectedStart,
                                              long expectedTotal) {
        if (header == null) return false;
        String h = header.trim().toLowerCase(Locale.ROOT);
        if (!h.startsWith("bytes ")) return false;
        String spec = h.substring("bytes ".length()).trim();
        int dash = spec.indexOf('-');
        int slash = spec.indexOf('/');
        if (dash <= 0 || slash <= dash) return false;
        try {
            long start = Long.parseLong(spec.substring(0, dash).trim());
            long end = Long.parseLong(spec.substring(dash + 1, slash).trim());
            String totalStr = spec.substring(slash + 1).trim();
            if (start != expectedStart || end < start) return false;
            if (expectedTotal > 0) {
                if ("*".equals(totalStr)) return false;
                long total = Long.parseLong(totalStr);
                if (total != expectedTotal || end >= total) return false;
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ---- comportamento original ----

    public static long dirBytes(java.io.File dir) {
        long total = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            total += f.isDirectory() ? dirBytes(f) : f.length();
        }
        return total;
    }

    public static long deleteDirContents(java.io.File dir) {
        long freed = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            if (f.isDirectory()) {
                freed += deleteDirContents(f);
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) freed += len;
            }
        }
        return freed;
    }

    public static int imageMaxDimension(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return 0;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return Math.max(options.outWidth, options.outHeight);
    }

    public static boolean isDecodableImage(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return false;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return options.outWidth > 0 && options.outHeight > 0;
    }

    public static boolean isImageDocument(String str, String str2) {
        if (str2 != null && str2.startsWith("image/")) {
            return true;
        }
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        return lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg") || lowerCase.endsWith(".png") || lowerCase.endsWith(".webp") || lowerCase.endsWith(".gif") || lowerCase.endsWith(".heic") || lowerCase.endsWith(".heif") || lowerCase.endsWith(".bmp") || lowerCase.endsWith(".avif");
    }

    public static String stripPdfExtension(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "Sem título";
        }
        String trim = str.trim();
        if (trim.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            trim = trim.substring(0, trim.length() - 4).trim();
        }
        return trim.isEmpty() ? "Sem título" : trim;
    }
}
