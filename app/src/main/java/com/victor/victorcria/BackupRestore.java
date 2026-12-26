package com.victor.victorcria;

import android.app.AlertDialog;

/** Restauração de backup (arquivo local ou encontrado ao abrir) e
 *  reimportação das mídias pelos caminhos/URLs salvos. Extraído da
 *  MainActivity sem mudar comportamento. */
final class BackupRestore {
    private BackupRestore() { }

    /** Single-flight: dois toques/duas origens nunca restauram ao mesmo
     *  tempo sobre os mesmos dados. */
    private static final java.util.concurrent.atomic.AtomicBoolean RESTORING =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    static void restoreFrom(MainActivity host, android.net.Uri uri) {
        restoreFrom(host, uri, null);
    }

    /** password null = ainda não sabe se tem senha: backup cifrado
     *  lança PasswordRequiredException e a tela pede, repetindo com o
     *  mesmo arquivo; senha errada idem. Senha apagada após o uso. */
    static void restoreFrom(MainActivity host, android.net.Uri uri,
                            char[] password) {
        if (!RESTORING.compareAndSet(false, true)) {
            if (password != null) java.util.Arrays.fill(password, '\0');
            host.toast("Já tem uma restauração em andamento…");
            return;
        }
        host.restoringBackup = true;
        if (host.store != null) host.store.freezeForRestore();
        final AlertDialog restoring = host.themedDialog().setTitle("Restaurando backup 💾")
                .setMessage("Restaurando seus dados e reimportando as mídias… não feche o app.")
                .setCancelable(false).show();
        new Thread(() -> {
            // true depois que importBackup trocou os dados: a partir daí
            // a Store antiga NUNCA descongela (gravaria o estado velho
            // por cima do restaurado), mesmo se o restart falhar
            boolean[] dataReplaced = {false};
            try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException("sem acesso ao backup");
                int n;
                try {
                    n = BackupUtil.importBackup(host, in, password);
                } finally {
                    if (password != null) {
                        java.util.Arrays.fill(password, '\0');
                    }
                }
                dataReplaced[0] = true;
                int[] mediaFailed = {0};
                Store restored = new Store(host);
                java.util.List<Store.ImageItem> allItems = new java.util.ArrayList<>();
                for (Store.Topic topic : restored.topics) allItems.addAll(topic.images);
                for (Store.TrashTopic tt : restored.trashTopics) {
                    if (tt.topic != null) allItems.addAll(tt.topic.images);
                }
                for (Store.TrashImage ti : restored.trashImages) {
                    if (ti.item != null) allItems.add(ti.item);
                }
                for (Store.ImageItem item : allItems) {
                    if (!FileUtil.isSafeFlatFileName(item.fileName)) {
                        mediaFailed[0]++;
                        continue;
                    }
                    java.io.File dest = restored.imageFile(item);
                    if (looksComplete(dest)) continue;
                    // mídia ausente/incompleta SEM origem p/ reimportar
                    // conta falha: nunca "tudo restaurado" com buraco
                    if (item.sourceOrigin == null
                            || item.sourceOrigin.isEmpty()) {
                        mediaFailed[0]++;
                        continue;
                    }
                    if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
                    java.io.File tmp = new java.io.File(dest.getParentFile(),
                            dest.getName() + ".tmp-restore");
                    try {
                        tmp.delete();
                        if (item.sourceOrigin.startsWith("local:")) {
                            // só content:// (galeria/documentos): backup
                            // forjado não lê arquivo privado via file://
                            android.net.Uri srcUri = android.net.Uri.parse(
                                    item.sourceOrigin.substring(6));
                            if (!"content".equals(srcUri.getScheme())) {
                                throw new java.io.IOException("origem local inválida");
                            }
                            try (java.io.InputStream src = host.getContentResolver()
                                    .openInputStream(srcUri)) {
                                if (src == null) throw new java.io.IOException("sem acesso");
                                FileUtil.copyLimitedToFile(src, tmp,
                                        FileUtil.MAX_IMAGE_BYTES, null);
                            }
                        } else if (item.sourceOrigin.startsWith("web:")) {
                            String url = item.sourceOrigin.substring(4);
                            if (!NetUtil.isHttpUrl(url)) {
                                throw new java.io.IOException("origem web inválida");
                            }
                            NetUtil.downloadToFile(url, tmp, null);
                        } else {
                            mediaFailed[0]++;
                            continue;
                        }
                        if (FileUtil.isDecodableImage(tmp)) {
                            replaceFile(tmp, dest);
                        } else {
                            tmp.delete();
                            mediaFailed[0]++;
                        }
                    } catch (Exception ignored) {
                        // parcial apagado; a falha é CONTADA e relatada
                        // no fim, nunca vira "tudo restaurado"
                        tmp.delete();
                        mediaFailed[0]++;
                    }
                }
                // livros referenciados ausentes também contam: arquivo
                // local sem URI não tem de onde voltar
                java.util.List<Store.Book> allBooks = new java.util.ArrayList<>(restored.books);
                for (Store.TrashBook tb : restored.trashBooks) {
                    if (tb.book != null) allBooks.add(tb.book);
                }
                for (Store.Book book : allBooks) {
                    if (book.fileName == null || book.fileName.isEmpty()) {
                        if (book.uri == null || book.uri.isEmpty()) {
                            mediaFailed[0]++;
                        }
                        continue;
                    }
                    if (!FileUtil.isSafeFlatFileName(book.fileName)) {
                        mediaFailed[0]++;
                        continue;
                    }
                    java.io.File bookFile = restored.bookFile(book);
                    if (!bookFile.isFile() || bookFile.length() == 0) {
                        mediaFailed[0]++;
                    }
                }
                host.runOnUiThread(() -> {
                    try {
                        InstalledThemes.invalidate();
                        InstalledIconPacks.invalidate();
                        InstalledMascotPacks.invalidate();
                        Appearance.reload(host);
                        host.toast(mediaFailed[0] > 0
                                ? "Backup restaurado: " + n + " arquivos, mas "
                                        + mediaFailed[0] + " mídia(s) não voltaram "
                                        + "(origem indisponível). Reiniciando o app…"
                                : "Backup restaurado: " + n + " arquivos. Reiniciando o app…");
                        restoring.dismiss();
                        android.content.Intent restart = new android.content.Intent(host, MainActivity.class);
                        restart.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        host.startActivity(restart);
                        host.finish();
                    } catch (Throwable e) {
                        // sucesso sem restart: Store antiga continua
                        // congelada e restoringBackup ligado (proteção),
                        // mas o single-flight libera p/ próxima abertura
                        restoring.dismiss();
                        host.toast("Backup restaurado. Feche e abra o app para ver os dados.");
                    } finally {
                        RESTORING.set(false);
                    }
                });
            } catch (Throwable e) {
                // Throwable (não só Exception): OOM/erro fatal também
                // destrava diálogo e Store em vez de congelar a tela.
                // Descongela SÓ se os dados ainda não foram substituídos.
                RESTORING.set(false);
                if (!dataReplaced[0]) {
                    host.restoringBackup = false;
                    if (host.store != null) host.store.unfreezeAfterRestore();
                }
                // backup com senha / senha errada: nada foi tocado,
                // pede a senha e repete com o mesmo arquivo
                boolean needsPassword = !dataReplaced[0]
                        && e instanceof BackupUtil.PasswordRequiredException;
                boolean wrongPassword = !dataReplaced[0]
                        && e instanceof BackupCrypto.WrongPasswordException;
                host.runOnUiThread(() -> {
                    restoring.dismiss();
                    if (needsPassword || wrongPassword) {
                        if (host.isFinishing() || host.isDestroyed()) return;
                        BackupViews.askRestorePassword(host, wrongPassword,
                                pw -> restoreFrom(host, uri, pw));
                        return;
                    }
                    host.toast(dataReplaced[0]
                            ? "Backup restaurado. Feche e abra o app para ver os dados."
                            : "Não consegui restaurar esse backup.");
                });
            }
        }).start();
    }

    /** Troca dest pelo temporário com .old + rollback (FileUtil). */
    private static void replaceFile(java.io.File tmp, java.io.File dest)
            throws java.io.IOException {
        FileUtil.atomicReplace(tmp, dest);
    }

    /** Íntegro o bastante para não reimportar: decodifica (bounds) e o
     *  marcador de fim do formato está presente — cópia/download
     *  truncado perde o fim mesmo quando o cabeçalho decodifica. */
    private static boolean looksComplete(java.io.File f) {
        if (f == null || !f.exists() || f.length() == 0) return false;
        if (!FileUtil.isDecodableImage(f)) return false;
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r")) {
            long len = raf.length();
            byte[] head = new byte[(int) Math.min(16, len)];
            raf.readFully(head);
            byte[] tail = new byte[(int) Math.min(16, len)];
            raf.seek(len - tail.length);
            raf.readFully(tail);
            // JPEG: FF D8 ... FF D9
            if (head.length >= 2 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8) {
                return tail.length >= 2
                        && (tail[tail.length - 2] & 0xFF) == 0xFF
                        && (tail[tail.length - 1] & 0xFF) == 0xD9;
            }
            // PNG: assinatura ... IEND (últimos 12 bytes fixos)
            if (head.length >= 8 && (head[0] & 0xFF) == 0x89 && head[1] == 'P'
                    && head[2] == 'N' && head[3] == 'G') {
                byte[] iend = {0, 0, 0, 0, 'I', 'E', 'N', 'D',
                        (byte) 0xAE, 0x42, 0x60, (byte) 0x82};
                if (len < iend.length) return false;
                for (int i = 0; i < iend.length; i++) {
                    if (tail[tail.length - iend.length + i] != iend[i]) return false;
                }
                return true;
            }
            // GIF: GIF8 ... 0x3B
            if (head.length >= 4 && head[0] == 'G' && head[1] == 'I'
                    && head[2] == 'F' && head[3] == '8') {
                return tail[tail.length - 1] == 0x3B;
            }
            // WebP: RIFF + tamanho (LE) + WEBP; tamanho = arquivo - 8
            if (head.length >= 12 && head[0] == 'R' && head[1] == 'I'
                    && head[2] == 'F' && head[3] == 'F'
                    && head[8] == 'W' && head[9] == 'E'
                    && head[10] == 'B' && head[11] == 'P') {
                long riffSize = (head[4] & 0xFFL) | ((head[5] & 0xFFL) << 8)
                        | ((head[6] & 0xFFL) << 16) | ((head[7] & 0xFFL) << 24);
                return riffSize == len - 8;
            }
            // BMP: BM + tamanho (LE) no cabeçalho (0 = não informado)
            if (head.length >= 6 && head[0] == 'B' && head[1] == 'M') {
                long bmpSize = (head[2] & 0xFFL) | ((head[3] & 0xFFL) << 8)
                        | ((head[4] & 0xFFL) << 16) | ((head[5] & 0xFFL) << 24);
                return bmpSize == 0 || bmpSize == len;
            }
            // HEIC/AVIF/outros decodificáveis: sem marcador simples de
            // fim, o bounds acima é o que dá para conferir sem reler tudo
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** App realmente vazio? Inclui prefs com estado do usuário e
     *  pacotes instalados: quem só tem tema/fonte/ícone/fundo de IA
     *  instalado não é instalação nova p/ oferecer sobrescrever. */
    private static boolean isEmptyApp(MainActivity host) {
        if (host.store == null) return false;
        String name = host.store.profileName == null ? ""
                : host.store.profileName.trim();
        boolean empty = host.store.topics.isEmpty() && host.store.boards.isEmpty()
                && host.store.palettes.isEmpty() && host.store.books.isEmpty()
                && host.store.socialLinks.isEmpty() && host.store.trashImages.isEmpty()
                && host.store.trashTopics.isEmpty() && host.store.trashBoards.isEmpty()
                && host.store.trashBooks.isEmpty()
                && host.store.favoriteLessons.isEmpty()
                && host.store.studyItems.isEmpty() && host.store.studyTime.isEmpty()
                && host.store.excludedBookIds.isEmpty()
                && host.store.socialDenseGrid.isEmpty()
                && host.store.folderSortMode == 0
                && (host.store.mascotPackId == null
                        || host.store.mascotPackId.isEmpty())
                && (name.isEmpty() || "Victor".equals(name))
                && (host.store.profileFocus == null
                        || host.store.profileFocus.trim().isEmpty())
                && !host.store.hasProfilePhoto() && !host.store.hasProfileCover()
                && !host.store.hasThemePhoto()
                && (host.store.pinterestUrl == null
                        || host.store.pinterestUrl.trim().isEmpty())
                && (host.store.booksFolderUri == null
                        || host.store.booksFolderUri.trim().isEmpty())
                && (host.store.booksFolderName == null
                        || host.store.booksFolderName.trim().isEmpty());
        if (!empty) return false;
        // instalados: qualquer arquivo nos registros/pastas conta
        java.io.File base = host.getFilesDir();
        for (String dir : new String[]{InstalledThemes.DIR,
                InstalledIconPacks.DIR, InstalledMascotPacks.DIR,
                InstalledAiBackgrounds.DIR, SiteFavicons.DIR}) {
            if (dirHasFiles(new java.io.File(base, dir))) return false;
        }
        // prefs com estado do usuário (default de tema/aparência que o
        // próprio app grava ao abrir não conta sozinho)
        try {
            android.content.SharedPreferences vc = host.getSharedPreferences(
                    "victorcria", android.content.Context.MODE_PRIVATE);
            for (String key : new String[]{"ai_bg_id", "ai_bg_prompt",
                    "pdf_externo", "menu_order", "theme_bg"}) {
                String v = vc.getString(key, "");
                if (v != null && !v.trim().isEmpty()) return false;
            }
            if (vc.getBoolean("theme_photo", false)) return false;
            android.content.SharedPreferences ap = host.getSharedPreferences(
                    "victorcria_aparencia", android.content.Context.MODE_PRIVATE);
            for (String key : new String[]{"font_installed_id",
                    "icon_pack_installed_id"}) {
                String v = ap.getString(key, "");
                if (v != null && !v.trim().isEmpty()) return false;
            }
            android.content.SharedPreferences ui = host.getSharedPreferences(
                    "victorcria_ui", android.content.Context.MODE_PRIVATE);
            if (ui.getBoolean("accessibility", false)) return false;
            for (String key : ui.getAll().keySet()) {
                if (key.startsWith("lasturl_")) return false;
            }
        } catch (Exception ignored) {
            return false; // na dúvida, não oferece sobrescrever
        }
        return true;
    }

    private static boolean dirHasFiles(java.io.File dir) {
        java.io.File[] kids = dir == null ? null : dir.listFiles();
        if (kids == null) return false;
        for (java.io.File k : kids) {
            if (k.isFile() && k.length() > 0) return true;
            if (k.isDirectory() && dirHasFiles(k)) return true;
        }
        return false;
    }

    static void checkAutoBackup(MainActivity host) {
        // Checagem ao abrir: há backup salvo do usuário (pasta do celular
        // ou pasta externa do app)? Se o app está vazio (reinstalação ou
        // atualização), pergunta se quer reinstalar os dados do backup.
        // Busca+validação fora da UI (ZIP pode ser grande); reconfere o
        // vazio na UI antes de mostrar, p/ não oferecer sobre uso novo.
        if (!isEmptyApp(host)) return;
        new Thread(() -> {
            android.net.Uri phone = BackupUtil.findPhoneBackup(host);
            java.io.File auto = phone == null
                    ? BackupUtil.findAutoBackup(host) : null;
            android.net.Uri found = phone != null ? phone
                    : (auto != null ? android.net.Uri.fromFile(auto) : null);
            if (found == null) return;
            host.runOnUiThread(() -> {
                if (host.isFinishing() || host.isDestroyed()) return;
                if (!isEmptyApp(host)) return;
                host.themedDialog()
                    .setTitle("Backup encontrado 💾")
                    .setMessage("Fiz uma checagem e encontrei um backup salvo dos seus dados do VICTOR CRIA (perfil, configurações, pastas, pranchetas e mídias).\n\nQuer reinstalar esses dados agora? As mídias serão reimportadas dos caminhos salvos e baixadas de novo das URLs, automaticamente.")
                    .setPositiveButton("Reinstalar meus dados", (d, w) -> restoreFrom(host, found))
                    .setNegativeButton("Agora não", null)
                    .show();
            });
        }).start();
    }
}
