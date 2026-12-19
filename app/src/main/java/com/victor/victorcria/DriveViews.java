package com.victor.victorcria;

import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Backup em nuvem (Google Drive): seção de contas, salvar, listar
 *  e restaurar, e retorno do login OAuth. Nada automático: só por
 *  toque. Extraído da MainActivity sem mudar comportamento. */
final class DriveViews {
    private DriveViews() { }

    /** ☁️ Google Drive com várias contas. Nada automático: só por toque. */
    static void addSection(MainActivity host, LinearLayout content) {
        TextView title = host.text("☁️  Backup em nuvem (Google Drive)", 22.0f, Ui.TEXT, true);
        title.setPadding(0, host.dp(30), 0, host.dp(10));
        content.addView(title);
        content.addView(host.text("Adicione quantas contas Google quiser, escolha em qual salvar e toque em Salvar backup no Drive quando quiser — nada é enviado sozinho. Os backups vão para a pasta \"VICTOR CRIA Backup\" do Drive da conta escolhida, e dá para listar e restaurar de lá.", 13.0f, Ui.TEXT_DIM, false));
        if (!DriveBackup.isConfigured()) {
            TextView warn = host.text("⚠️ A nuvem ainda não está configurada neste app: falta o Client ID do Google (criado no Google Cloud Console para este app). Sem ele o login do Google não abre — o backup local acima funciona normalmente. Assim que o Client ID for colocado no app, esta seção passa a funcionar sem mudar nada aqui.", 13.0f, Ui.TEXT, true);
            warn.setPadding(0, host.dp(10), 0, host.dp(6));
            content.addView(warn);
        }
        java.util.List<DriveBackup.Account> accounts = DriveBackup.accounts(host);
        DriveBackup.Account selected = DriveBackup.selectedAccount(host);
        if (accounts.isEmpty()) {
            content.addView(host.text("Nenhuma conta Google adicionada ainda.", 13.0f, Ui.TEXT_DIM, false));
        } else {
            content.addView(host.text("Contas adicionadas (toque para escolher onde salvar):", 14.0f, Ui.TEXT, true));
            for (DriveBackup.Account a : accounts) {
                LinearLayout row = new LinearLayout(host);
                row.setOrientation(0);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                boolean isSel = selected != null && a.email.equals(selected.email);
                Button pick = host.chip((isSel ? "✓ " : "") + a.email, isSel);
                pick.setOnClickListener(v -> {
                    DriveBackup.selectAccount(host, a.email);
                    host.toast("Conta escolhida para o backup: " + a.email);
                    host.renderPreservingScroll();
                });
                row.addView(pick, new LinearLayout.LayoutParams(0, -2, 1.0f));
                Button remove = host.chip("Remover", false);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
                rlp.leftMargin = host.dp(8);
                remove.setLayoutParams(rlp);
                remove.setOnClickListener(v -> host.themedDialog()
                        .setTitle("Remover conta?")
                        .setMessage("Remover " + a.email + " deste aparelho? Os backups já salvos no Drive dela continuam lá; só o acesso deste app é revogado.")
                        .setPositiveButton("Remover", (d, w) -> {
                            host.ioPool.execute(() -> {
                                DriveBackup.removeAccount(host, a.email);
                                host.runOnUiThread(() -> { host.toast("Conta removida: " + a.email); host.renderPreservingScroll(); });
                            });
                        })
                        .setNegativeButton("Cancelar", null)
                        .show());
                row.addView(remove);
                content.addView(row);
            }
        }
        Button addBtn = host.chip("➕ Adicionar conta Google", accounts.isEmpty());
        addBtn.setOnClickListener(v -> {
            if (!DriveBackup.isConfigured()) { notConfiguredDialog(host); return; }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse(DriveBackup.authorizationUrl(host)));
                host.startActivity(intent);
                host.toast("Escolha a conta Google no navegador e autorize — você volta para cá sozinho.");
            } catch (Exception e) {
                host.toast("Não consegui abrir o login do Google.");
            }
        });
        content.addView(addBtn);
        Button saveBtn = host.chip("☁️ Salvar backup no Drive", true);
        saveBtn.setOnClickListener(v -> {
            DriveBackup.Account a = DriveBackup.selectedAccount(host);
            if (!DriveBackup.isConfigured()) { notConfiguredDialog(host); return; }
            if (a == null) { host.toast("Adicione uma conta Google primeiro."); return; }
            BackupViews.showScopeDialog(host, "Salvar no Drive de " + a.email,
                    (scope, leve) -> saveToDrive(host, a, scope, leve));
        });
        content.addView(saveBtn);
        Button listBtn = host.chip("📋 Backups salvos no Drive (listar e restaurar)", false);
        listBtn.setOnClickListener(v -> {
            DriveBackup.Account a = DriveBackup.selectedAccount(host);
            if (!DriveBackup.isConfigured()) { notConfiguredDialog(host); return; }
            if (a == null) { host.toast("Adicione uma conta Google primeiro."); return; }
            listBackups(host, a);
        });
        content.addView(listBtn);
        Button cancelBtn = host.chip("✕ Cancelar operação do Drive", false);
        cancelBtn.setOnClickListener(v -> {
            if (DriveBackup.isOperationRunning()) {
                DriveBackup.cancelCurrentOperation();
                host.toast("Cancelando… o que já foi enviado/baixado fica guardado para continuar depois.");
            } else {
                host.toast("Nenhuma operação do Drive em andamento.");
            }
        });
        content.addView(cancelBtn);
        content.addView(host.text("O app só enxerga os arquivos que ele mesmo criou no Drive (permissão mínima do Google). Os dados de login ficam só neste aparelho e não entram no arquivo de backup.", 12.0f, Ui.TEXT_DIM, false));
    }

    static void notConfiguredDialog(MainActivity host) {
        host.themedDialog().setTitle("☁️ Nuvem ainda não configurada")
                .setMessage("Falta o Client ID do Google neste app. Ele é criado uma vez no Google Cloud Console (OAuth, tipo Android, pacote com.victor.victorcria.novo, com a Drive API ativada) e colado no código (DriveBackup.CLIENT_ID). Sem isso o Google não abre o login — por isso nada aqui finge funcionar. O backup local (completo, leve e pasta do celular) já funciona normalmente.")
                .setPositiveButton("Entendi", null)
                .show();
    }

    static void saveToDrive(MainActivity host, DriveBackup.Account account, int scope, boolean leve) {
        if (host.driveBusy) { host.toast("Já tem uma operação no Drive em andamento…"); return; }
        host.driveBusy = true;
        host.toast("Enviando backup (" + BackupUtil.scopeLabel(scope) + ") para o Drive de " + account.email + "…");
        host.ioPool.execute(() -> {
            try {
                host.flushAllPendingSaves();
                String name = DriveBackup.uploadBackup(host, account, scope, leve);
                host.runOnUiThread(() -> host.toast("Backup salvo no Drive ☁️ " + name));
            } catch (Exception e) {
                host.runOnUiThread(() -> host.toast("Não consegui salvar no Drive: " + e.getMessage()));
            } finally {
                host.driveBusy = false;
            }
            // nota: DriveBackup também tem trava própria (single-flight)
            // e cancelamento; driveBusy aqui é só o aviso rápido da tela
        });
    }

    static void listBackups(MainActivity host, DriveBackup.Account account) {
        if (host.driveBusy) { host.toast("Já tem uma operação no Drive em andamento…"); return; }
        host.driveBusy = true;
        host.toast("Buscando backups no Drive de " + account.email + "…");
        host.ioPool.execute(() -> {
            try {
                java.util.List<DriveBackup.DriveFile> files = DriveBackup.listBackups(host, account);
                host.runOnUiThread(() -> {
                    host.driveBusy = false;
                    if (host.isFinishing() || host.isDestroyed()) return;
                    if (files.isEmpty()) {
                        host.themedDialog().setTitle("☁️ Backups no Drive")
                                .setMessage("Nenhum backup do Victor Cria no Drive de " + account.email + " ainda. Toque em Salvar backup no Drive para criar o primeiro.")
                                .setPositiveButton("Entendi", null).show();
                        return;
                    }
                    String[] labels = new String[files.size()];
                    for (int i = 0; i < files.size(); i++) {
                        DriveBackup.DriveFile f = files.get(i);
                        String when = f.modifiedTime == null ? "" : f.modifiedTime.replace('T', ' ').replaceAll("\\..*$", "");
                        labels[i] = f.name + "\n" + when + " · " + Math.max(1, f.size / 1024) + " KB";
                    }
                    host.themedDialog().setTitle("☁️ Restaurar de " + account.email)
                            .setItems(labels, (d, w) -> {
                                DriveBackup.DriveFile f = files.get(w);
                                host.themedDialog().setTitle("Restaurar este backup?")
                                        .setMessage(f.name + "\n\nA restauração respeita o escopo do arquivo: backup de todos os dados substitui tudo; apenas mídias ou apenas sites mexem só naquela parte, sem apagar o resto. Se quiser, faça um backup local antes.")
                                        .setPositiveButton("Restaurar", (d2, w2) -> restoreFromDrive(host, account, f))
                                        .setNegativeButton("Cancelar", null)
                                        .show();
                            })
                            .setNegativeButton("✕ Fechar", null)
                            .show();
                });
            } catch (Exception e) {
                host.runOnUiThread(() ->
                        host.toast("Não consegui listar o Drive: " + e.getMessage()));
            } finally {
                // libera sempre: diálogo de restauração abre depois e
                // restoreFromDrive marca ocupado de novo ao tocar
                host.driveBusy = false;
            }
        });
    }

    static void restoreFromDrive(MainActivity host, DriveBackup.Account account, DriveBackup.DriveFile file) {
        if (host.driveBusy) { host.toast("Já tem uma operação no Drive em andamento…"); return; }
        host.driveBusy = true;
        host.toast("Baixando " + file.name + " do Drive…");
        host.ioPool.execute(() -> {
            try {
                java.io.File tmp = DriveBackup.downloadBackup(host, account, file);
                host.runOnUiThread(() ->
                        BackupRestore.restoreFrom(host, Uri.fromFile(tmp)));
            } catch (Exception e) {
                host.runOnUiThread(() ->
                        host.toast("Não consegui baixar do Drive: " + e.getMessage()));
            } finally {
                host.driveBusy = false;
            }
        });
    }

    /** Retorno do login Google (redirect OAuth). True se era ele. */
    static boolean handleRedirect(MainActivity host, Intent intent) {
        if (intent == null || !DriveBackup.isRedirect(intent.getData())) return false;
        Uri uri = intent.getData();
        host.tab = MainActivity.TAB_BACKUP;
        host.currentTopic = null;
        host.render();
        host.toast("Confirmando a conta Google…");
        host.ioPool.execute(() -> {
            try {
                String email = DriveBackup.handleRedirect(host, uri);
                host.runOnUiThread(() -> {
                    host.toast("Conta Google adicionada ☁️ " + email);
                    if (host.tab == MainActivity.TAB_BACKUP) host.renderPreservingScroll();
                });
            } catch (Exception e) {
                host.runOnUiThread(() -> host.toast("Login Google não concluído: " + e.getMessage()));
            }
        });
        return true;
    }
}
