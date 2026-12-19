package com.victor.victorcria;

import android.app.AlertDialog;

/** Restauração de backup (arquivo local ou encontrado ao abrir) e
 *  reimportação das mídias pelos caminhos/URLs salvos. Extraído da
 *  MainActivity sem mudar comportamento. */
final class BackupRestore {
    private BackupRestore() { }

    static void restoreFrom(MainActivity host, android.net.Uri uri) {
        host.restoringBackup = true;
        if (host.store != null) host.store.freezeForRestore();
        final AlertDialog restoring = host.themedDialog().setTitle("Restaurando backup 💾")
                .setMessage("Restaurando seus dados e reimportando as mídias… não feche o app.")
                .setCancelable(false).show();
        new Thread(() -> {
            try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
                int n = BackupUtil.importBackup(host, in);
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
                    java.io.File dest = restored.imageFile(item);
                    // arquivo presente mas parcial (kill/rede cortada numa
                    // restauração anterior) não é pulado cegamente: só
                    // conta como pronto se decodifica E o fim do formato
                    // está inteiro; senão reimporta para temporário e
                    // renomeia por cima, sem apagar o que já havia se a
                    // nova cópia falhar
                    if (looksComplete(dest)) continue;
                    if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
                    java.io.File tmp = new java.io.File(dest.getParentFile(),
                            dest.getName() + ".tmp-restore");
                    try {
                        tmp.delete();
                        if (item.sourceOrigin.startsWith("local:")) {
                            try (java.io.InputStream src = host.getContentResolver().openInputStream(
                                    android.net.Uri.parse(item.sourceOrigin.substring(6)));
                                 java.io.OutputStream dst = new java.io.FileOutputStream(tmp)) {
                                if (src == null) throw new java.io.IOException("sem acesso");
                                byte[] buf = new byte[65536]; int r;
                                while ((r = src.read(buf)) > 0) dst.write(buf, 0, r);
                            }
                        } else if (item.sourceOrigin.startsWith("web:")) {
                            NetUtil.downloadToFile(item.sourceOrigin.substring(4), tmp, null);
                        } else {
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
                        }
                    } catch (Exception ignored) {
                        tmp.delete();
                    }
                }
                host.runOnUiThread(() -> {
                    try {
                        Appearance.reload(host);
                        host.toast("Backup restaurado: " + n + " arquivos. Reiniciando o app…");
                        android.content.Intent restart = new android.content.Intent(host, MainActivity.class);
                        restart.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        host.startActivity(restart);
                        host.finish();
                    } catch (Throwable e) {
                        host.restoringBackup = false;
                        if (host.store != null) host.store.unfreezeAfterRestore();
                        restoring.dismiss();
                        host.toast("Backup restaurado. Feche e abra o app para ver os dados.");
                    }
                });
            } catch (Throwable e) {
                // Throwable (não só Exception): OOM/erro fatal também
                // destrava diálogo e Store em vez de congelar a tela
                host.restoringBackup = false;
                if (host.store != null) host.store.unfreezeAfterRestore();
                host.runOnUiThread(() -> {
                    restoring.dismiss();
                    host.toast("Não consegui restaurar esse backup.");
                });
            }
        }).start();
    }

    /** Troca dest pelo temporário guardando o antigo em .old até o novo
     *  entrar; se o rename falhar, o antigo volta. */
    private static void replaceFile(java.io.File tmp, java.io.File dest)
            throws java.io.IOException {
        if (!dest.exists()) {
            if (!tmp.renameTo(dest)) throw new java.io.IOException("rename falhou");
            return;
        }
        java.io.File old = new java.io.File(dest.getParentFile(),
                dest.getName() + ".old");
        for (int i = 1; old.exists(); i++) {
            old = new java.io.File(dest.getParentFile(),
                    dest.getName() + ".old-" + i);
        }
        if (!dest.renameTo(old)) throw new java.io.IOException("rename falhou");
        if (!tmp.renameTo(dest)) {
            old.renameTo(dest);
            throw new java.io.IOException("rename falhou");
        }
        old.delete();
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
