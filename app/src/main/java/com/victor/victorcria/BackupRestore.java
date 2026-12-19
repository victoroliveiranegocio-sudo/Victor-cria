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
        if (!RESTORING.compareAndSet(false, true)) {
            host.toast("Já tem uma restauração em andamento…");
            return;
        }
        host.restoringBackup = true;
        if (host.store != null) host.store.freezeForRestore();
        final AlertDialog restoring = host.themedDialog().setTitle("Restaurando backup 💾")
                .setMessage("Restaurando seus dados e reimportando as mídias… não feche o app.")
                .setCancelable(false).show();
        new Thread(() -> {
            try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException("sem acesso ao backup");
                int n = BackupUtil.importBackup(host, in);
                int[] mediaFailed = {0};
                int[] mediaTried = {0};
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
                    if (item.sourceOrigin == null || item.sourceOrigin.isEmpty()) continue;
                    // nome do backup nunca escreve fora de images/
                    if (!FileUtil.isSafeFlatFileName(item.fileName)) {
                        mediaFailed[0]++;
                        continue;
                    }
                    java.io.File dest = restored.imageFile(item);
                    // arquivo presente mas parcial (kill/rede cortada numa
                    // restauração anterior) não é pulado cegamente: só
                    // conta como pronto se decodifica E o fim do formato
                    // está inteiro; senão reimporta para temporário e
                    // renomeia por cima, sem apagar o que já havia se a
                    // nova cópia falhar
                    if (looksComplete(dest)) continue;
                    mediaTried[0]++;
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
                        // cópia/download terminou sem erro: basta decodificar
                        // (JPEG legítimo com bytes após o fim não é recusado);
                        // se mesmo assim vier truncado, o looksComplete da
                        // próxima restauração tenta reimportar de novo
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
                        android.content.Intent restart = new android.content.Intent(host, MainActivity.class);
                        restart.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        host.startActivity(restart);
                        host.finish();
                    } catch (Throwable e) {
                        RESTORING.set(false);
                        host.restoringBackup = false;
                        if (host.store != null) host.store.unfreezeAfterRestore();
                        restoring.dismiss();
                        host.toast("Backup restaurado. Feche e abra o app para ver os dados.");
                    }
                });
            } catch (Throwable e) {
                // Throwable (não só Exception): OOM/erro fatal também
                // destrava diálogo e Store em vez de congelar a tela
                RESTORING.set(false);
                host.restoringBackup = false;
                if (host.store != null) host.store.unfreezeAfterRestore();
                host.runOnUiThread(() -> {
                    restoring.dismiss();
                    host.toast("Não consegui restaurar esse backup.");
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

    static void checkAutoBackup(MainActivity host) {
        // Checagem ao abrir: há backup salvo do usuário (pasta do celular
        // ou pasta externa do app)? Se o app está vazio (reinstalação ou
        // atualização), pergunta se quer reinstalar os dados do backup.
        // "Vazio" inclui favoritos, estudo, lixeira de livros e perfil:
        // quem só tem isso não é tratado como instalação nova.
        if (host.store == null) return;
        String name = host.store.profileName == null ? ""
                : host.store.profileName.trim();
        boolean empty = host.store.topics.isEmpty() && host.store.boards.isEmpty()
                && host.store.palettes.isEmpty() && host.store.books.isEmpty()
                && host.store.socialLinks.isEmpty() && host.store.trashImages.isEmpty()
                && host.store.trashTopics.isEmpty() && host.store.trashBoards.isEmpty()
                && host.store.trashBooks.isEmpty()
                && host.store.favoriteLessons.isEmpty()
                && host.store.studyItems.isEmpty() && host.store.studyTime.isEmpty()
                && (name.isEmpty() || "Victor".equals(name))
                && (host.store.profileFocus == null
                        || host.store.profileFocus.trim().isEmpty())
                && !host.store.hasProfilePhoto() && !host.store.hasProfileCover()
                && (host.store.pinterestUrl == null
                        || host.store.pinterestUrl.trim().isEmpty())
                && (host.store.booksFolderUri == null
                        || host.store.booksFolderUri.trim().isEmpty());
        if (!empty) return;
        android.net.Uri phone = BackupUtil.findPhoneBackup(host);
        java.io.File auto = BackupUtil.findAutoBackup(host);
        android.net.Uri found = phone != null ? phone
                : (auto != null ? android.net.Uri.fromFile(auto) : null);
        if (found == null) return;
        host.themedDialog()
            .setTitle("Backup encontrado 💾")
            .setMessage("Fiz uma checagem e encontrei um backup salvo dos seus dados do VICTOR CRIA (perfil, configurações, pastas, pranchetas e mídias).\n\nQuer reinstalar esses dados agora? As mídias serão reimportadas dos caminhos salvos e baixadas de novo das URLs, automaticamente.")
            .setPositiveButton("Reinstalar meus dados", (d, w) -> restoreFrom(host, found))
            .setNegativeButton("Agora não", null)
            .show();
    }
}
