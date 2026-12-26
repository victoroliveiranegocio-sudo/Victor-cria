package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Seção de backup do perfil/backup: exportar (escopo), importar,
 *  backup na pasta do celular, atualizações e limpeza de cache.
 *  Extraído da MainActivity sem mudar comportamento: flushSave
 *  continua antes de exportar (no resultado da Activity). */
final class BackupViews {
    private BackupViews() { }

    /** Toque duplo não dispara dois auto-backups (BackupUtil também
     *  tem trava própria; isto é o aviso rápido na tela). */
    private static final java.util.concurrent.atomic.AtomicBoolean AUTO_BUSY =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    static void addSection(MainActivity host, LinearLayout linearLayout) {
        TextView title = host.text("💾  Backup do perfil", 22.0f, Ui.TEXT, true);
        title.setPadding(0, host.dp(30), 0, host.dp(10));
        linearLayout.addView(title);
        linearLayout.addView(host.text("Escolha o escopo e, se quiser, uma senha ao salvar.", 13.0f, Ui.TEXT_DIM, false));
        Button exportBtn = host.chip("⬆ Exportar backup…", true);
        exportBtn.setOnClickListener(v -> showScopeDialog(host, "Exportar backup", (scope, leve, password) -> {
            host.pendingExportScope = scope;
            host.pendingExportLeve = leve;
            host.pendingExportPassword = password;
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            intent.putExtra(Intent.EXTRA_TITLE,
                    BackupUtil.fileNameFor(scope, leve, password != null));
            host.startActivityForResult(intent, MainActivity.REQ_EXPORT_BACKUP);
        }));
        linearLayout.addView(exportBtn);
        Button importBtn = host.chip("⬇ Importar backup e restaurar", false);
        importBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            host.startActivityForResult(intent, MainActivity.REQ_IMPORT_BACKUP);
        });
        linearLayout.addView(importBtn);
        Button autoBtn = host.chip("📁 Backup na pasta do celular", false);
        autoBtn.setOnClickListener(v -> {
            if (!AUTO_BUSY.compareAndSet(false, true)) {
                host.toast("Já tem um backup em andamento…");
                return;
            }
            new Thread(() -> {
                try {
                    host.flushAllPendingSaves();
                    // flush falhou = aborta: backup atrasado não substitui o bom
                    String path = host.store != null && !host.store.saveNow()
                            ? null : BackupUtil.autoBackupToPhone(host);
                    host.runOnUiThread(() -> host.toast(path != null
                            ? "Backup salvo em " + path + " — essa pasta fica mesmo se desinstalar o app."
                            : "Não consegui salvar o backup na pasta do celular. O anterior continua lá."));
                } finally {
                    AUTO_BUSY.set(false);
                }
            }).start();
        });
        linearLayout.addView(autoBtn);
        linearLayout.addView(host.text("Versão leve sem senha em Download/VICTOR CRIA. Fica mesmo se desinstalar.", 13.0f, Ui.TEXT_DIM, false));
        Button folderBtn = host.chip("🗂️ Pasta do app", false);
        folderBtn.setOnClickListener(v -> new Thread(() -> {
            String message;
            try {
                message = "Pasta pronta em " + AppFolder.ensure(host)
                        + " — entrada/fontes, entrada/icones e dados. "
                        + "Jogue fonte/ícone lá (pode descompactar o "
                        + "ZIP na pasta) e toque em Ler pasta de "
                        + "entrada. O backup com paletas, "
                        + "configurações e links salvos fica nessa "
                        + "pasta pelo botão acima.";
            } catch (Exception e) {
                message = "Não consegui criar a pasta: "
                        + e.getMessage();
            }
            final String done = message;
            host.runOnUiThread(() -> {
                if (host.isFinishing() || host.isDestroyed()) return;
                host.themedDialog()
                    .setTitle("Pasta do app")
                    .setMessage(done)
                    .setPositiveButton("OK", null).show();
            });
        }).start());
        linearLayout.addView(folderBtn);
        Button scanBtn = host.chip("📥 Ler pasta de entrada (fontes e ícones)", false);
        scanBtn.setOnClickListener(v -> {
            host.toast("Lendo a pasta de entrada…");
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = AppFolder.scanEntrada(host);
                } catch (Exception e) {
                    message = "Não consegui ler a pasta: "
                            + e.getMessage();
                }
                final String done = message;
                host.runOnUiThread(() -> {
                    if (host.isFinishing() || host.isDestroyed()) return;
                    host.themedDialog()
                        .setTitle("Pasta de entrada")
                        .setMessage(done)
                        .setPositiveButton("OK", null).show();
                });
            });
        });
        linearLayout.addView(scanBtn);
        linearLayout.addView(host.text("Pasta: Download/VICTOR CRIA. Arquivo lido ganha “instalado-”.", 13.0f, Ui.TEXT_DIM, false));
        Button updateBtn = host.chip("🔄 Verificar atualização (GitHub)", false);
        updateBtn.setOnClickListener(v -> UpdateUtil.checkForUpdate(host, true));
        linearLayout.addView(updateBtn);
        Button museUpdateBtn = host.chip("🔄 Verificar atualização (Muse)", false);
        museUpdateBtn.setOnClickListener(v -> UpdateUtil.checkMuseUpdate(host, true));
        linearLayout.addView(museUpdateBtn);
        linearLayout.addView(host.text("GitHub ou Muse.", 13.0f, Ui.TEXT_DIM, false));
        Button clearCacheBtn = host.chip("🧹 Limpar cache", false);
        clearCacheBtn.setOnClickListener(v -> askClearCache(host));
        linearLayout.addView(clearCacheBtn);
        linearLayout.addView(host.text("Só cópias temporárias (~100 MB). Limpar não apaga seus dados.", 13.0f, Ui.TEXT_DIM, false));
    }

    /** Bytes dos caches em memória (miniaturas + PDF + prancheta + capa + roda). */
    static long memoryCacheBytes(MainActivity host) {
        long total = host.thumbCache.size() + ColorWheelView.cachedWheelBytes();
        synchronized (host.readerController.readerPageCache) {
            for (Bitmap b : host.readerController.readerPageCache.values()) total += b.getByteCount();
        }
        if (host.boardView != null) total += host.boardView.cacheBytes();
        if (host.coverCache != null) total += host.coverCache.getByteCount();
        if (host.themePhotoBase != null) total += host.themePhotoBase.getByteCount();
        if (host.themePhotoDisplay != null && host.themePhotoDisplay != host.themePhotoBase)
            total += host.themePhotoDisplay.getByteCount();
        return total;
    }

    /** Pastas de cache temporário em disco (miniaturas recriáveis). */
    static java.io.File[] diskCacheDirs(MainActivity host) {
        java.io.File base = host.getCacheDir();
        return new java.io.File[]{
                new java.io.File(base, "thumbs"),
                new java.io.File(base, "book-thumbs"),
                new java.io.File(base, "yt-thumbs"),
                new java.io.File(base, "web-thumbs")};
    }

    /** 🧹 Limpar cache: confirma, apaga só caches temporários (memória +
     *  miniaturas em disco) e avisa quanto liberou. Nunca toca em pastas,
     *  pranchetas, paletas, livros, dados nem backups do usuário. */
    static void askClearCache(MainActivity host) {
        long memory = memoryCacheBytes(host);
        host.themedDialog().setTitle("🧹 Limpar cache?")
                .setMessage("Apaga só as cópias temporárias (miniaturas, páginas de PDF, prancheta e capa — teto de ~100 MB; agora ocupando cerca de "
                        + FormatUtil.formatMb(memory) + " na memória, mais as miniaturas guardadas no celular).\n\nSuas pastas, pranchetas, paletas, livros e backups NÃO são apagados. A próxima abertura fica um pouquinho mais lenta enquanto o app recria as cópias.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Limpar", (dialog, which) -> {
                    long before = memoryCacheBytes(host);
                    host.thumbCache.evictAll();
                    synchronized (host.readerController.readerPageCache) { host.readerController.readerPageCache.clear(); }
                    if (host.boardView != null) host.boardView.clearCache();
                    host.coverCache = null;
                    host.coverCacheStamp = -1L;
                    ColorWheelView.clearCachedWheel();
                    for (SocialTab tab : new java.util.ArrayList<>(host.socialTabs.values())) {
                        if (tab.webView != null) {
                            try { tab.webView.clearCache(true); } catch (Exception ignored) { }
                        }
                    }
                    if (host.socialWebView != null && host.socialTabs.isEmpty()) {
                        try { host.socialWebView.clearCache(true); } catch (Exception ignored) { }
                    }
                    long freedMemory = Math.max(0, before - memoryCacheBytes(host));
                    new Thread(() -> {
                        long freedDisk = 0;
                        for (java.io.File dir : diskCacheDirs(host)) {
                            freedDisk += FileUtil.deleteDirContents(dir);
                            dir.mkdirs();
                        }
                        long total = freedMemory + freedDisk;
                        host.runOnUiThread(() -> host.toast(total > 0
                                ? "🧹 Cache limpo: " + FormatUtil.formatMb(total) + " liberados. Seus dados continuam intactos."
                                : "🧹 Cache já estava limpo."));
                    }).start();
                })
                .show();
    }

    /** Escolha ao salvar: escopo + senha opcional (null = sem senha,
     *  ZIP comum de sempre). Quem recebe apaga o char[] depois do uso;
     *  a senha nunca é guardada no app. */
    interface ScopePick {
        void accept(int scope, boolean leve, char[] password);
    }

    static void showScopeDialog(MainActivity host, String title,
            ScopePick onPick) {
        host.themedDialog().setTitle(title)
                .setItems(new String[]{
                        "🌐 Todos os dados e configurações (100%, com as mídias)",
                        "🪶 Todos os dados e configurações — leve (só caminhos/URLs)",
                        "🖼️ Apenas mídias (imagens, livros e pranchetas)",
                        "🔗 Apenas sites e redes sociais (links e histórico)"},
                        (d, w) -> {
                            int scope = w == 2 ? BackupUtil.SCOPE_MEDIA
                                    : w == 3 ? BackupUtil.SCOPE_SITES
                                    : BackupUtil.SCOPE_ALL;
                            showPasswordChoice(host, scope, w == 1, onPick);
                        })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static void showPasswordChoice(MainActivity host, int scope,
            boolean leve, ScopePick onPick) {
        host.themedDialog().setTitle("Proteger com senha?")
                .setItems(new String[]{
                        "🔓 Sem senha (ZIP comum, como sempre)",
                        "🔒 Com senha (arquivo cifrado, só abre com ela)"},
                        (d, w) -> {
                            if (w == 0) onPick.accept(scope, leve, null);
                            else askNewPassword(host,
                                    password -> onPick.accept(scope, leve, password));
                        })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static EditText passwordInput(MainActivity host, String hint) {
        EditText input = host.profileInput(hint, null);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return input;
    }

    /** Senha nova com confirmação; mínimo de 8 caracteres. */
    private static void askNewPassword(MainActivity host,
            java.util.function.Consumer<char[]> onPassword) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText first = passwordInput(host, "Senha do backup");
        EditText again = passwordInput(host, "Repita a senha");
        box.addView(first);
        box.addView(again);
        AlertDialog dialog = host.themedDialog()
                .setTitle("🔒 Senha do backup")
                .setMessage("O arquivo fica cifrado e só abre com essa senha, "
                        + "neste app. A senha não fica guardada: se esquecer, "
                        + "não há como recuperar o backup. Mínimo de 8 caracteres.")
                .setView(box)
                .setPositiveButton("Usar essa senha", null)
                .setNegativeButton("Cancelar", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String a = first.getText().toString();
                    String b = again.getText().toString();
                    if (a.length() < 8) {
                        host.toast("Senha curta: use pelo menos 8 caracteres.");
                        return;
                    }
                    if (!a.equals(b)) {
                        host.toast("As senhas não conferem. Confira e tente de novo.");
                        return;
                    }
                    dialog.dismiss();
                    onPassword.accept(a.toCharArray());
                });
    }

    /** Senha de um backup cifrado na restauração (retry = já errou). */
    static void askRestorePassword(MainActivity host, boolean retry,
            java.util.function.Consumer<char[]> onPassword) {
        EditText input = passwordInput(host, "Senha do backup");
        AlertDialog dialog = host.themedDialog()
                .setTitle("🔒 Backup com senha")
                .setMessage(retry
                        ? "Senha errada ou arquivo corrompido. Tente de novo "
                                + "ou cancele — seus dados atuais não foram tocados."
                        : "Esse backup foi protegido com senha. "
                                + "Digite a senha para restaurar.")
                .setView(input)
                .setPositiveButton("Restaurar", null)
                .setNegativeButton("Cancelar", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String password = input.getText().toString();
                    if (password.isEmpty()) {
                        host.toast("Digite a senha do backup.");
                        return;
                    }
                    dialog.dismiss();
                    onPassword.accept(password.toCharArray());
                });
    }
}
