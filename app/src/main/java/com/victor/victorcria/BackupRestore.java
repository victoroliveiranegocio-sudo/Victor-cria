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
                    {
                        java.io.File dest = restored.imageFile(item);
                        if ((dest.exists() && dest.length() > 0) || item.sourceOrigin == null || item.sourceOrigin.isEmpty()) continue;
                        if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
                        try {
                            if (item.sourceOrigin.startsWith("local:")) {
                                try (java.io.InputStream src = host.getContentResolver().openInputStream(
                                        android.net.Uri.parse(item.sourceOrigin.substring(6)));
                                     java.io.OutputStream dst = new java.io.FileOutputStream(dest)) {
                                    byte[] buf = new byte[65536]; int r;
                                    while ((r = src.read(buf)) > 0) dst.write(buf, 0, r);
                                }
                            } else if (item.sourceOrigin.startsWith("web:")) {
                                NetUtil.downloadToFile(item.sourceOrigin.substring(4), dest, null);
                            }
                        } catch (Exception ignored) { }
                    }
                }
                host.runOnUiThread(() -> {
                    Appearance.reload(host);
                    host.toast("Backup restaurado: " + n + " arquivos. Reiniciando o app…");
                    android.content.Intent restart = new android.content.Intent(host, MainActivity.class);
                    restart.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    host.startActivity(restart);
                    host.finish();
                });
            } catch (Exception e) {
                host.restoringBackup = false;
                if (host.store != null) host.store.unfreezeAfterRestore();
                host.runOnUiThread(() -> {
                    restoring.dismiss();
                    host.toast("Não consegui restaurar esse backup.");
                });
            }
        }).start();
    }

    static void checkAutoBackup(MainActivity host) {
        // Checagem ao abrir: há backup salvo do usuário (pasta do celular
        // ou pasta externa do app)? Se o app está vazio (reinstalação ou
        // atualização), pergunta se quer reinstalar os dados do backup.
        boolean empty = host.store.topics.isEmpty() && host.store.boards.isEmpty()
                && host.store.palettes.isEmpty() && host.store.books.isEmpty()
                && host.store.socialLinks.isEmpty() && host.store.trashImages.isEmpty()
                && host.store.trashTopics.isEmpty() && host.store.trashBoards.isEmpty();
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
