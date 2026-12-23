package com.victor.victorcria;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

/** Estudo e pausas: tempo na prancheta, lembrete do mascote,
 *  agendamento de alarmes e itens de estudo. Extraído da
 *  MainActivity sem mudar comportamento. */
final class StudyController {
    private StudyController() { }

    /* JADX INFO: Access modifiers changed from: private */
    static void acceptBreakPause(MainActivity host) {
        accumulateStudyTime(host);
        long currentTimeMillis = System.currentTimeMillis();
        host.store.breakPauseEndsAt = StudyUtil.pauseEndsAt(currentTimeMillis);
        Store store = host.store;
        store.nextBreakReminderAt = StudyUtil.nextAfterPause(store.breakPauseEndsAt, host.store.breakIntervalMinutes);
        Store store2 = host.store;
        store2.breakSessionStartedAt = store2.breakPauseEndsAt;
        host.store.breakSnoozeCount = 0;
        host.store.save();
        host.activeStudyBoard = null;
        host.hideMascotCard();
        scheduleBreakAlarms(host);
        host.toast("Pausa de 5 min, safado 💧 Eu te chamo quando acabar.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void accumulateStudyTime(MainActivity host) {
        if (host.store == null) {
            return;
        }
        long elapsedRealtime = SystemClock.elapsedRealtime();
        long j = host.lastStudyTickElapsed;
        if (j == 0) {
            host.lastStudyTickElapsed = elapsedRealtime;
            host.activeStudyBoard = isStudyingNow(host) ? host.currentBoard : null;
            return;
        }
        long j2 = elapsedRealtime - j;
        host.lastStudyTickElapsed = elapsedRealtime;
        if (host.activeStudyBoard == null || !host.appForeground || j2 <= 0 || host.store.breakPauseEndsAt > System.currentTimeMillis()) {
            host.studyRemainderMs = 0L;
        } else {
            long j3 = j2 + host.studyRemainderMs;
            long j4 = j3 / 1000;
            host.studyRemainderMs = j3 % 1000;
            if (j4 > 0) {
                host.store.addStudySeconds(host.activeStudyBoard, j4, System.currentTimeMillis());
                // não reescreve o data.json inteiro a cada 15s: persiste a
                // cada 90s e no onPause (que força zerando lastStudySaveElapsed)
                host.studyUnsaved = true;
                if (elapsedRealtime - host.lastStudySaveElapsed >= 90000L) {
                    host.lastStudySaveElapsed = elapsedRealtime;
                    host.studyUnsaved = false;
                    host.saveStoreAsyncCoalesced();
                }
            }
        }
        host.activeStudyBoard = isStudyingNow(host) ? host.currentBoard : null;
    }

    static void buildMascotCard(MainActivity host) {
        FrameLayout frameLayout = new FrameLayout(host);
        host.mascotView = frameLayout;
        frameLayout.setVisibility(8);
        host.mascotView.setElevation(host.dp(12));
        LinearLayout linearLayout = new LinearLayout(host);
        host.mascotContent = linearLayout;
        linearLayout.setOrientation(1);
        host.mascotContent.setBackground(host.glassGradient(Ui.SURFACE, 26, 242));
        host.mascotContent.setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12));
        host.mascotView.addView(host.mascotContent, new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 81);
        layoutParams.bottomMargin = host.dp(84);
        host.root.addView(host.mascotView, layoutParams);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void checkBreakDue(MainActivity host) {
        if (host.store == null || !host.appForeground || host.mascotShowing) {
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (host.store.breakPauseEndsAt > 0 && currentTimeMillis >= host.store.breakPauseEndsAt) {
            showPauseDoneCard(host);
        } else if (host.store.breakRemindersEnabled && StudyUtil.isDue(host.store.nextBreakReminderAt, currentTimeMillis)) {
            showBreakReminderCard(host, false);
        }
    }

    static void chooseBreakInterval(MainActivity host, Store.Board board, int i) {
        long currentTimeMillis = System.currentTimeMillis();
        host.store.breakRemindersEnabled = true;
        host.store.breakIntervalMinutes = i;
        host.store.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, i);
        host.store.breakBoardId = board == null ? "" : board.id;
        host.store.breakBoardName = board != null ? board.name : "";
        host.store.breakSessionStartedAt = currentTimeMillis;
        host.store.breakPauseEndsAt = 0L;
        host.store.breakSnoozeCount = 0;
        host.store.save();
        scheduleBreakAlarms(host);
        host.ensureNotificationPermission();
        host.toast("Combinado, safado 😏 Apareço em " + i + " min pra te lembrar da pausa.");
    }

    static void chooseNoBreakReminder(MainActivity host, Store.Board board) {
        host.store.nextBreakReminderAt = 0L;
        host.store.breakBoardId = board == null ? "" : board.id;
        host.store.breakBoardName = board != null ? board.name : "";
        host.store.breakPauseEndsAt = 0L;
        host.store.breakSnoozeCount = 0;
        host.store.save();
        BreakReminderReceiver.cancel(host);
        host.toast("Sem lembrete agora. Bons estudos, safado 🎨");
    }

    static void disableBreakReminders(MainActivity host, boolean z) {
        host.store.breakRemindersEnabled = false;
        host.store.nextBreakReminderAt = 0L;
        host.store.breakPauseEndsAt = 0L;
        host.store.breakSnoozeCount = 0;
        host.store.save();
        BreakReminderReceiver.cancel(host);
        host.hideMascotCard();
        if (z) {
            host.toast("Lembretes de pausa desativados. Dá para religar em Prancheta → Mascote de pausas.");
        }
    }

    static void editStudyItem(MainActivity host, final Store.StudyItem studyItem) {
        boolean z = studyItem == null;
        final int[] iArr = new int[1];
        iArr[0] = z ? 1 : studyItem.priority;
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), 0);
        final EditText profileInput = host.profileInput("Ex.: Gestual, Perspectiva, Rosto…", z ? "" : studyItem.title);
        linearLayout.addView(profileInput);
        float f = 14.0f;
        TextView text = host.text("Prioridade de estudo", 14.0f, Ui.TEXT_DIM, true);
        text.setPadding(0, host.dp(16), 0, host.dp(8));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        int i = 3;
        final Button[] buttonArr = new Button[3];
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                host.m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(iArr, buttonArr);
            }
        };
        int i2 = 0;
        while (i2 < i) {
            Button button = host.chip("", false);
            button.setTextSize(f);
            button.setMinHeight(host.touchDp(46));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, host.touchDp(46), 1.0f);
            if (i2 > 0) {
                layoutParams.leftMargin = host.dp(8);
            }
            button.setLayoutParams(layoutParams);
            final int fi2 = i2;
            button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda92
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.lambda$editStudyItem$156(iArr, fi2, runnable, view);
                }
            });
            buttonArr[i2] = button;
            linearLayout2.addView(button);
            i2++;
            i = 3;
            f = 14.0f;
        }
        runnable.run();
        linearLayout.addView(linearLayout2);
        final boolean z2 = z;
        AlertDialog.Builder negativeButton = host.themedDialog().setTitle(z ? "Novo estudo" : "Editar estudo").setView(linearLayout).setPositiveButton(z ? "Adicionar" : "Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda93
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                host.m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(profileInput, z2, iArr, studyItem, dialogInterface, i3);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (!z) {
            negativeButton.setNeutralButton("Excluir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda94
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i3) {
                    host.m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(studyItem, dialogInterface, i3);
                }
            });
        }
        negativeButton.show();
    }

    static void finishBreakPause(MainActivity host, boolean z) {
        long currentTimeMillis = System.currentTimeMillis();
        if (z) {
            host.store.breakPauseEndsAt = StudyUtil.pauseEndsAt(currentTimeMillis);
            Store store = host.store;
            store.nextBreakReminderAt = StudyUtil.nextAfterPause(store.breakPauseEndsAt, host.store.breakIntervalMinutes);
            Store store2 = host.store;
            store2.breakSessionStartedAt = store2.breakPauseEndsAt;
            host.toast("Mais 5 min de pausa, safado.");
        } else {
            host.store.breakPauseEndsAt = 0L;
            host.store.breakSessionStartedAt = currentTimeMillis;
            Store store3 = host.store;
            store3.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, store3.breakIntervalMinutes);
            host.toast("Bora criar, safado 🎨");
        }
        host.store.save();
        host.hideMascotCard();
        host.lastStudyTickElapsed = SystemClock.elapsedRealtime();
        host.activeStudyBoard = isStudyingNow(host) ? host.currentBoard : null;
        scheduleBreakAlarms(host);
    }

    static void handleBreakIntent(MainActivity host, Intent intent) {
        String stringExtra = null;
        if (intent == null || (stringExtra = intent.getStringExtra(BreakReminderReceiver.EXTRA_KIND)) == null) {
            return;
        }
        intent.removeExtra(BreakReminderReceiver.EXTRA_KIND);
        try {
            NotificationManager notificationManager = (NotificationManager) host.getSystemService("notification");
            if (notificationManager != null) {
                notificationManager.cancel(BreakReminderReceiver.NOTIFICATION_REMINDER);
                notificationManager.cancel(BreakReminderReceiver.NOTIFICATION_PAUSE_DONE);
            }
        } catch (Exception unused) {
        }
        final String fStringExtra = stringExtra;
        host.mainHandler.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                host.m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(fStringExtra);
            }
        }, 350L);
    }

    static boolean isStudyingNow(MainActivity host) {
        return host.appForeground && host.tab == 2 && host.boardOpen && host.currentBoard != null && host.currentTopic == null && !host.socialWebOpen && !host.readerController.readerOpen && !host.viewerController.open && !host.trashOpen && host.store.breakPauseEndsAt <= System.currentTimeMillis();
    }

    static void maybePromptBreakReminder(MainActivity host, final Store.Board board) {
        if (StudyUtil.shouldPrompt(host.store.breakRemindersEnabled, board.id, host.breakPromptedBoardIds, host.store.nextBreakReminderAt, host.store.breakBoardId, System.currentTimeMillis())) {
            host.breakPromptedBoardIds.add(board.id);
            host.mainHandler.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda30
                @Override // java.lang.Runnable
                public final void run() {
                    host.m109x124a1b66(board);
                }
            }, 400L);
        }
    }

    static void moveStudyItem(MainActivity host, int i, int i2) {
        int i3 = i2 + i;
        if (i < 0 || i >= host.store.studyItems.size() || i3 < 0 || i3 >= host.store.studyItems.size()) {
            return;
        }
        Collections.swap(host.store.studyItems, i, i3);
        host.store.save();
        host.render();
    }

    static void promptCustomBreakInterval(MainActivity host, final Store.Board board) {
        final EditText profileInput = host.profileInput("Minutos (1 a 480)", String.valueOf(host.store.breakIntervalMinutes));
        profileInput.setInputType(2);
        profileInput.setSelection(profileInput.getText().length());
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(20), host.dp(8), host.dp(20), 0);
        linearLayout.addView(profileInput);
        host.themedDialog().setTitle("Em quantos minutos eu apareço, safado?").setView(linearLayout).setPositiveButton("Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda298
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                host.m119x20cb6f31(profileInput, board, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void scheduleBreakAlarms(MainActivity host) {
        if (host.store == null || host.appForeground) {
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (host.store.breakPauseEndsAt > currentTimeMillis) {
            BreakReminderReceiver.schedule(host, host.store.breakPauseEndsAt, BreakReminderReceiver.KIND_PAUSE_DONE, host.store.breakBoardName, "");
        }
        if (!host.store.breakRemindersEnabled || host.store.nextBreakReminderAt <= currentTimeMillis) {
            return;
        }
        BreakReminderReceiver.schedule(host, host.store.nextBreakReminderAt, BreakReminderReceiver.KIND_REMINDER, host.store.breakBoardName, StudyUtil.suggestion(host.store.breakSuggestionIndex));
    }

    static void showBreakPrompt(MainActivity host, final Store.Board board) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(20), host.dp(16), host.dp(20), host.dp(8));
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(host.mascotImageView(host.isLandscape() ? 110 : 150));
        TextView text = host.text("E aí, safado 😏\n\nDaqui a quanto tempo você quer que eu apareça pra te lembrar de pausar, beber água e relaxar um pouco?\n\nPrancheta: \"" + board.name + "\"", 15.0f, Ui.TEXT, false);
        text.setBackground(host.roundedBg(Ui.SURFACE_ALT, 16));
        text.setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12));
        linearLayout2.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        ScrollView scrollView = new ElasticScrollView(host);
        scrollView.addView(linearLayout);
        final AlertDialog create = host.themedDialog().setView(scrollView).setNegativeButton("Agora não", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda294
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                host.m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(board, dialogInterface, i);
            }
        }).create();
        int[] iArr = {15, 25, 45, 60};
        for (int i = 0; i < host.TAB_LESSONS; i++) {
            int i2 = iArr[i];
            StringBuilder sb = new StringBuilder("🕐  Em ");
            sb.append(i2);
            sb.append(" min");
            sb.append(i2 == host.store.breakIntervalMinutes ? "  ·  seu padrão" : "");
            Button bigButton = host.bigButton(sb.toString(), i2 == host.store.breakIntervalMinutes);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(52));
            layoutParams.topMargin = host.dp(8);
            bigButton.setLayoutParams(layoutParams);
            bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda295
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    host.m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(create, board, i2, view);
                }
            });
            linearLayout.addView(bigButton);
        }
        Button bigButton2 = host.bigButton("Outro tempo…", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, host.dp(52));
        layoutParams2.topMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams2);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda296
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(create, board, view);
            }
        });
        linearLayout.addView(bigButton2);
        Button bigButton3 = host.bigButton("Sem lembrete agora", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, host.dp(52));
        layoutParams3.topMargin = host.dp(8);
        bigButton3.setLayoutParams(layoutParams3);
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda297
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(create, board, view);
            }
        });
        linearLayout.addView(bigButton3);
        TextView text2 = host.text("Mude ou desligue em Prancheta → Mascote de pausas.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(10), 0, 0);
        linearLayout.addView(text2);
        create.show();
    }

    static void showBreakReminderCard(MainActivity host, boolean z) {
        String str = null;
        if (host.mascotView == null) {
            return;
        }
        host.mascotShowing = true;
        host.mascotPauseDoneMode = false;
        String suggestion = StudyUtil.suggestion(host.store.breakSuggestionIndex);
        if (!z) {
            host.store.breakSuggestionIndex++;
            host.store.save();
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (host.store.breakSessionStartedAt > 0) {
            long max = Math.max(1L, (currentTimeMillis - host.store.breakSessionStartedAt) / StudyUtil.MINUTE_MS);
            StringBuilder sb = new StringBuilder("\n\n🕐 Você está há ");
            sb.append(max);
            sb.append(" min nesse trecho de estudo");
            sb.append((host.store.breakBoardName == null || host.store.breakBoardName.isEmpty()) ? "." : " em \"" + host.store.breakBoardName + "\".");
            str = sb.toString();
        } else {
            str = "";
        }
        // Escalada de paciência: cada adiado/ignorado muda a
        // animação (chamando -> pausa interrompida -> impaciente
        // -> bravo, cada vez mais rápido), nunca a mesma sempre.
        long overdueMinutes = host.store.nextBreakReminderAt > 0
                ? Math.max(0L, (currentTimeMillis
                        - host.store.nextBreakReminderAt)
                        / StudyUtil.MINUTE_MS)
                : 0L;
        int stage = MascotEmotions.patienceStage(
                host.store.breakSnoozeCount, overdueMinutes);
        String emotion = MascotEmotions.reminderEmotion(
                host.store.breakSnoozeCount, overdueMinutes);
        host.mascotContent.removeAllViews();
        LinearLayout mascotCardHeader = host.mascotCardHeaderEmotion(StudyUtil.reminderTitle(host.store.breakSnoozeCount), StudyUtil.reminderOpening(host.store.breakSnoozeCount) + suggestion + str, emotion, stage);
        host.mascotContent.addView(mascotCardHeader);
        Button mascotButton = host.mascotButton("Ok, pausar (5 min)", true, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda61
            @Override // java.lang.Runnable
            public final void run() {
                host.acceptBreakPause();
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(52));
        layoutParams.topMargin = host.dp(10);
        mascotButton.setLayoutParams(layoutParams);
        host.mascotContent.addView(mascotButton);
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(0, host.dp(8), 0, 0);
        int[] iArr = {5, 10, 20};
        for (int i2 = 0; i2 < 3; i2++) {
            int i3 = iArr[i2];
            Button mascotButton2 = host.mascotButton("Adiar " + i3 + " min", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda62
                @Override // java.lang.Runnable
                public final void run() {
                    host.m169x123547fa(i3);
                }
            });
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, host.dp(48), 1.0f);
            if (i2 > 0) {
                layoutParams2.leftMargin = host.dp(8);
            }
            mascotButton2.setLayoutParams(layoutParams2);
            linearLayout.addView(mascotButton2);
        }
        host.mascotContent.addView(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, host.dp(8), 0, 0);
        linearLayout2.addView(host.mascotButton("Desativar lembretes", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda63
            @Override // java.lang.Runnable
            public final void run() {
                host.m170x86748059();
            }
        }), new LinearLayout.LayoutParams(0, host.dp(48), 1.4f));
        Button mascotButton3 = host.mascotButton("✕ Fechar", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda64
            @Override // java.lang.Runnable
            public final void run() {
                host.m171x83e35883();
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, host.dp(48), 1.0f);
        layoutParams3.leftMargin = host.dp(8);
        mascotButton3.setLayoutParams(layoutParams3);
        linearLayout2.addView(mascotButton3);
        host.mascotContent.addView(linearLayout2);
        host.mascotView.setVisibility(0);
        host.positionMascotCard();
        host.mascotView.bringToFront();
        host.animateMascotEntrance(mascotCardHeader);
    }

    static void showPauseDoneCard(MainActivity host) {
        if (host.mascotView == null) {
            return;
        }
        host.mascotShowing = true;
        host.mascotPauseDoneMode = true;
        host.mascotContent.removeAllViews();
        LinearLayout mascotCardHeader = host.mascotCardHeaderEmotion("Pausa feita, safado 🎨", "Seus 5 min acabaram. Bora voltar pra prancheta? Eu te lembro de novo em " + host.store.breakIntervalMinutes + " min.", MascotEmotions.COMEMORANDO, 0);
        host.mascotContent.addView(mascotCardHeader);
        Button mascotButton = host.mascotButton("Voltar ao estudo", true, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda249
            @Override // java.lang.Runnable
            public final void run() {
                host.m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity();
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(52));
        layoutParams.topMargin = host.dp(10);
        mascotButton.setLayoutParams(layoutParams);
        host.mascotContent.addView(mascotButton);
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(0, host.dp(8), 0, 0);
        linearLayout.addView(host.mascotButton("+5 min de pausa", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda250
            @Override // java.lang.Runnable
            public final void run() {
                host.m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity();
            }
        }), new LinearLayout.LayoutParams(0, host.dp(48), 1.0f));
        Button mascotButton2 = host.mascotButton("Desativar lembretes", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda251
            @Override // java.lang.Runnable
            public final void run() {
                host.m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity();
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, host.dp(48), 1.2f);
        layoutParams2.leftMargin = host.dp(8);
        mascotButton2.setLayoutParams(layoutParams2);
        linearLayout.addView(mascotButton2);
        host.mascotContent.addView(linearLayout);
        host.mascotView.setVisibility(0);
        host.positionMascotCard();
        host.mascotView.bringToFront();
        host.animateMascotEntrance(mascotCardHeader);
    }

    static LinearLayout studyItemRow(MainActivity host, final Store.StudyItem studyItem, final int i) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(host.roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(host.dp(12), host.dp(10), host.dp(8), host.dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = host.dp(8);
        linearLayout.setLayoutParams(layoutParams);
        View view = new View(host);
        view.setBackground(host.roundedBg(host.PRIORITY_COLORS[studyItem.priority], host.TAB_LESSONS));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(host.dp(host.TAB_PROFILE), host.dp(44));
        layoutParams2.rightMargin = host.dp(12);
        view.setLayoutParams(layoutParams2);
        linearLayout.addView(view);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        TextView text = host.text(studyItem.title, 17.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text);
        StringBuilder sb = new StringBuilder("Prioridade ");
        String[] strArr = host.PRIORITY_LABELS;
        sb.append(strArr[studyItem.priority].toLowerCase(Locale.ROOT));
        linearLayout2.addView(host.text(sb.toString(), 12.0f, Ui.TEXT_DIM, false));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(host.priorityBadge(studyItem.priority, strArr[studyItem.priority]));
        Button smallIconButton = host.smallIconButton("↑", i > 0);
        smallIconButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda261
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                host.m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(i, view2);
            }
        });
        linearLayout.addView(smallIconButton);
        Button smallIconButton2 = host.smallIconButton("↓", i < host.store.studyItems.size() - 1);
        smallIconButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda262
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                host.m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(i, view2);
            }
        });
        linearLayout.addView(smallIconButton2);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda263
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                host.m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(studyItem, view2);
            }
        });
        return linearLayout;
    }

    /* renamed from: snoozeBreakReminder, reason: merged with bridge method [inline-methods] */
    static void m169x123547fa(MainActivity host, int i) {
        String str = null;
        long currentTimeMillis = System.currentTimeMillis();
        host.store.breakRemindersEnabled = true;
        host.store.nextBreakReminderAt = StudyUtil.snoozeAt(currentTimeMillis, i);
        host.store.breakPauseEndsAt = 0L;
        host.store.breakSnoozeCount++;
        host.store.save();
        int moodForSnoozes = StudyUtil.moodForSnoozes(host.store.breakSnoozeCount);
        host.mascotShowing = false;
        scheduleBreakAlarms(host);
        if (moodForSnoozes == 2) {
            str = "Tá bom, safado… mas volto em " + i + " min e volto brava 😡";
        } else if (moodForSnoozes == 1) {
            str = "Hmm… volto em " + i + " min, safado 😤";
        } else {
            str = "Beleza, volto em " + i + " min 😏";
        }
        final String fStr = str;
        host.shakeMascotCard(moodForSnoozes, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda183
            @Override // java.lang.Runnable
            public final void run() {
                host.m248x16d140d8(fStr);
            }
        });
    }

    /* renamed from: lambda$editStudyItem$155$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(MainActivity host, int[] iArr, Button[] buttonArr) {
        int i = 0;
        while (i < 3) {
            boolean z = iArr[0] == i;
            buttonArr[i].setBackground(host.actionButtonBg(0, 18, z));
            buttonArr[i].setTextColor(z
                    ? UiChrome.readableOn(AppIcons.effectiveBg(),
                            host.PRIORITY_COLORS[i])
                    : UiChrome.looseInk(host, false));
            buttonArr[i].setTypeface(Appearance.typeface(z));
            Button button = buttonArr[i];
            StringBuilder sb = new StringBuilder();
            sb.append(z ? "● " : "○ ");
            sb.append(host.PRIORITY_LABELS[i]);
            button.setText(sb.toString());
            i++;
        }
    }

    /* renamed from: lambda$editStudyItem$157$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(MainActivity host, EditText editText, boolean z, int[] iArr, Store.StudyItem studyItem, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        if (trim.isEmpty()) {
            host.toast("Dê um nome ao estudo.");
            return;
        }
        if (z) {
            host.store.studyItems.add(new Store.StudyItem(UUID.randomUUID().toString(), trim, iArr[0]));
        } else {
            studyItem.title = trim;
            studyItem.priority = iArr[0];
        }
        host.store.save();
        host.render();
    }

    /* renamed from: lambda$editStudyItem$158$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(MainActivity host, Store.StudyItem studyItem, DialogInterface dialogInterface, int i) {
        host.store.studyItems.remove(studyItem);
        host.store.save();
        host.render();
        host.toast("Estudo removido.");
    }

    /* renamed from: lambda$handleBreakIntent$275$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        if (host.appForeground) {
            if (BreakReminderReceiver.KIND_PAUSE_DONE.equals(str)) {
                showPauseDoneCard(host);
            } else {
                showBreakReminderCard(host, false);
            }
        }
    }

    /* renamed from: lambda$maybePromptBreakReminder$261$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m109x124a1b66(MainActivity host, Store.Board board) {
        if (host.appForeground && host.boardOpen && host.currentBoard == board && host.tab == 2 && !host.mascotShowing) {
            showBreakPrompt(host, board);
        }
    }

    /* renamed from: lambda$promptCustomBreakInterval$266$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m119x20cb6f31(MainActivity host, EditText editText, Store.Board board, DialogInterface dialogInterface, int i) {
        int i2;
        try {
            i2 = Integer.parseInt(editText.getText().toString().trim());
        } catch (Exception unused) {
            i2 = 0;
        }
        if (i2 < 1 || i2 > 480) {
            host.toast("Escolha de 1 a 480 minutos.");
            return;
        }
        if (board != null && host.tab == 2 && host.boardOpen) {
            chooseBreakInterval(host, board, i2);
            return;
        }
        host.store.breakIntervalMinutes = i2;
        host.store.save();
        host.toast("Intervalo padrão: " + i2 + " min.");
        host.renderPreservingScroll();
    }

    /* renamed from: lambda$showBreakPrompt$262$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, DialogInterface dialogInterface, int i) {
        chooseNoBreakReminder(host, board);
    }

    /* renamed from: lambda$showBreakPrompt$263$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(MainActivity host, AlertDialog alertDialog, Store.Board board, int i, View view) {
        alertDialog.dismiss();
        chooseBreakInterval(host, board, i);
    }

    /* renamed from: lambda$showBreakPrompt$264$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(MainActivity host, AlertDialog alertDialog, Store.Board board, View view) {
        alertDialog.dismiss();
        promptCustomBreakInterval(host, board);
    }

    /* renamed from: lambda$showBreakPrompt$265$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(MainActivity host, AlertDialog alertDialog, Store.Board board, View view) {
        alertDialog.dismiss();
        chooseNoBreakReminder(host, board);
    }

    /* renamed from: lambda$showBreakReminderCard$269$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m170x86748059(MainActivity host) {
        disableBreakReminders(host, true);
    }

    /* renamed from: lambda$showBreakReminderCard$270$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m171x83e35883(MainActivity host) {
        m169x123547fa(host, 5);
    }

    /* renamed from: lambda$showPauseDoneCard$271$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity(MainActivity host) {
        finishBreakPause(host, false);
    }

    /* renamed from: lambda$showPauseDoneCard$272$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity(MainActivity host) {
        finishBreakPause(host, true);
    }

    /* renamed from: lambda$showPauseDoneCard$273$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity(MainActivity host) {
        disableBreakReminders(host, true);
    }

    /* renamed from: lambda$studyItemRow$152$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(MainActivity host, int i, View view) {
        moveStudyItem(host, i, -1);
    }

    /* renamed from: lambda$studyItemRow$153$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(MainActivity host, int i, View view) {
        moveStudyItem(host, i, 1);
    }

    /* renamed from: lambda$studyItemRow$154$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(MainActivity host, Store.StudyItem studyItem, View view) {
        editStudyItem(host, studyItem);
    }
}
