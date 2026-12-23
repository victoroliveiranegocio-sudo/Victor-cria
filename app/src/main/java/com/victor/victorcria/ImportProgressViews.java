package com.victor.victorcria;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Diálogo de progresso das importações/downloads (cancelar não
 *  dispensa: o lote termina os itens em voo). Extraído da
 *  MainActivity sem mudar comportamento. */
final class ImportProgressViews {
    private ImportProgressViews() { }

    static ViewHolders.ImportProgress show(MainActivity host, String str) {
        host.importCancelled = false; // só scan/fetch; lotes antigos têm cancelled próprio
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(24), host.dp(20), host.dp(24), host.dp(8));
        linearLayout.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        // detalhe vivo na espera: a foto balança de leve e raro
        // enquanto baixa/importa, sem competir com o progresso
        android.view.View waitingAvatar = host.avatarView(56, 24.0f);
        LinearLayout.LayoutParams avatarLp =
                new LinearLayout.LayoutParams(host.dp(56), host.dp(56));
        avatarLp.bottomMargin = host.dp(10);
        linearLayout.addView(waitingAvatar, avatarLp);
        LivingDetailView.attach(host, waitingAvatar,
                LivingDetail.CONTEXT_WAITING);
        TextView text = host.text("Preparando…", 15.0f, Ui.TEXT, false);
        linearLayout.addView(text);
        ProgressBar progressBar = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = host.dp(14);
        progressBar.setLayoutParams(layoutParams);
        linearLayout.addView(progressBar);
        final ViewHolders.ImportProgress importProgress = new ViewHolders.ImportProgress();
        importProgress.label = text;
        importProgress.bar = progressBar;
        importProgress.dialog = host.themedDialog().setTitle(str).setView(linearLayout).setCancelable(false).setNegativeButton("Cancelar", null).create();
        importProgress.dialog.show();
        // cancelar não dispensa o diálogo: o lote termina os itens em voo
        // e um segundo lote simultâneo baixaria duplicadas
        Button cancelBtn = importProgress.dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE);
        if (cancelBtn != null) {
            cancelBtn.setOnClickListener(v -> {
                importProgress.cancelled = true;
                host.importCancelled = true;
                cancelBtn.setEnabled(false);
                cancelBtn.setText("Cancelando…");
            });
        }
        return importProgress;
    }

    static void update(MainActivity host, final ViewHolders.ImportProgress importProgress, final String str, final int i, final int i2) {
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                importProgress.label.setText(str); if (i2 > 0) { importProgress.bar.setIndeterminate(false); importProgress.bar.setMax(i2); importProgress.bar.setProgress(Math.min(i, i2)); }
            }
        });
    }
}
