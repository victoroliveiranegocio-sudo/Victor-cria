package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.ExifInterface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.MimeTypeMap;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.victor.victorcria.BoardView;
import com.victor.victorcria.ColorWheelView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.PdfUtil;
import com.victor.victorcria.Store;
import com.victor.victorcria.StudyUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

/** Aba Perfil enxuta: identidade, mini player, sites salvos
 *  e lixeira (mascote e tempo de estudo moram na Prancheta), avatar,
 *  confirmação de saída e prompt de nome.
 *  Extraído da MainActivity sem mudar comportamento;
 *  estado continua na Activity (host). */
final class ProfileTab {
    private ProfileTab() { }

    static void addBreakReminderSection(MainActivity host, LinearLayout linearLayout) {
        String str = null;
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        // emoção de contexto: dormindo na pausa, cansado em sessão
        // longa, feliz no resto — mesmo personagem, GIF transparente
        long nowMs = System.currentTimeMillis();
        long sessionMin = host.store.breakSessionStartedAt > 0
                ? Math.max(0L, (nowMs - host.store.breakSessionStartedAt)
                        / StudyUtil.MINUTE_MS)
                : 0L;
        String contextEmotion = MascotEmotions.contextEmotion(
                host.store.breakPauseEndsAt > nowMs, sessionMin,
                host.store.breakRemindersEnabled);
        GifView gv = MascotCard.emotionGif(host, contextEmotion);
        if (gv != null) {
            gv.setLayoutParams(new LinearLayout.LayoutParams(
                    host.dp(84), host.dp(84)));
            linearLayout2.addView(gv);
        } else {
            linearLayout2.addView(host.mascotImageView(84));
        }
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(host.dp(12), 0, 0, 0);
        linearLayout3.addView(host.text("🕐  Mascote de pausas — " + host.mascotName(), 22.0f, Ui.TEXT, true));
        InstalledMascotPacks.Pack activePack = InstalledMascotPacks
                .packById(host, host.store.mascotPackId);
        TextView text = host.text(activePack != null
                ? "Sou eu, " + activePack.name + "! Apareço de tempos em tempos pra te lembrar de pausar, beber água e relaxar."
                : host.isPatoncio() ? "Sou eu, o PATÔNCIO 🦆 Apareço de tempos em tempos pra te lembrar de pausar, beber água e relaxar." : "Sou eu, a XEREKA 😏 Apareço de tempos em tempos pra te lembrar de pausar, beber água e relaxar.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, host.dp(MainActivity.TAB_LESSONS), 0, 0);
        linearLayout3.addView(text);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        // embutidos + até 4 mascotes seus lado a lado; as ações
        // "+ mascotes"/"apagar mascotes" vão inteiras na linha de
        // baixo (antes o apagar ficava cortado na borda da rolagem)
        java.util.List<InstalledMascotPacks.Pack> userPacks =
                InstalledMascotPacks.packs(host);
        LinearLayout mascotRow = new LinearLayout(host);
        mascotRow.setOrientation(0);
        mascotRow.setPadding(0, host.dp(6), 0, host.dp(2));
        boolean packActive = host.store.mascotPackId != null
                && !host.store.mascotPackId.isEmpty()
                && InstalledMascotPacks.packById(host,
                        host.store.mascotPackId) != null;
        Button xerekaBtn = host.chip("🐸 XEREKA",
                !packActive && !host.isPatoncio());
        xerekaBtn.setOnClickListener(v -> {
            host.store.mascotId = "xereka";
            host.store.mascotPackId = "";
            host.store.save();
            host.renderPreservingScroll();
        });
        mascotRow.addView(xerekaBtn);
        Button patoncioBtn = host.chip("🦆 PATÔNCIO",
                !packActive && host.isPatoncio());
        patoncioBtn.setOnClickListener(v -> {
            host.store.mascotId = "patoncio";
            host.store.mascotPackId = "";
            host.store.save();
            host.renderPreservingScroll();
        });
        mascotRow.addView(patoncioBtn);
        Button activeMascotBtn = packActive ? null
                : (host.isPatoncio() ? patoncioBtn : xerekaBtn);
        for (InstalledMascotPacks.Pack pack : userPacks) {
            boolean active = pack.id.equals(host.store.mascotPackId);
            Button packBtn = host.chip("✨ " + pack.name, active);
            packBtn.setMaxWidth(host.dp(180));
            packBtn.setEllipsize(android.text.TextUtils
                    .TruncateAt.END);
            packBtn.setContentDescription("Usar mascote " + pack.name);
            packBtn.setOnClickListener(v -> {
                host.store.mascotPackId = pack.id;
                host.store.save();
                host.toast("Mascote \"" + pack.name + "\" em uso.");
                host.renderPreservingScroll();
            });
            mascotRow.addView(packBtn);
            if (active) activeMascotBtn = packBtn;
        }
        HorizontalScrollView mascotScroll = new HorizontalScrollView(host);
        mascotScroll.setHorizontalScrollBarEnabled(false);
        mascotScroll.setHorizontalFadingEdgeEnabled(true);
        mascotScroll.setFadingEdgeLength(host.dp(24));
        mascotScroll.addView(mascotRow);
        linearLayout.addView(mascotScroll);
        // o mascote em uso nunca fica escondido fora da rolagem:
        // a fileira já nasce posicionada nele
        final Button revealBtn = activeMascotBtn;
        if (revealBtn != null) {
            mascotScroll.post(() -> mascotScroll.scrollTo(
                    Math.max(0, revealBtn.getLeft() - host.dp(8)), 0));
        }
        LinearLayout mascotActions = new LinearLayout(host);
        mascotActions.setOrientation(0);
        mascotActions.setPadding(0, host.dp(4), 0, host.dp(6));
        Button plusMascotBtn = host.chip("+ mascotes · "
                + userPacks.size() + "/"
                + MascotCreator.MAX_USER_MASCOTS, false);
        plusMascotBtn.setGravity(android.view.Gravity.CENTER);
        plusMascotBtn.setOnClickListener(v -> showMascotPacks(host));
        mascotActions.addView(plusMascotBtn,
                new LinearLayout.LayoutParams(0, host.touchDp(38), 1.0f));
        Button deleteMascotBtn = host.chip("apagar mascotes", false);
        deleteMascotBtn.setGravity(android.view.Gravity.CENTER);
        deleteMascotBtn.setOnClickListener(v -> showDeleteMascots(host));
        LinearLayout.LayoutParams deleteLp =
                new LinearLayout.LayoutParams(0, host.touchDp(38), 1.0f);
        deleteLp.leftMargin = host.dp(8);
        mascotActions.addView(deleteMascotBtn, deleteLp);
        linearLayout.addView(mascotActions);
        Switch r0 = new Switch(host);
        r0.setText("Lembretes de pausa");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(host.store.breakRemindersEnabled);
        linearLayout.addView(r0);
        long currentTimeMillis = System.currentTimeMillis();
        if (!host.store.breakRemindersEnabled) {
            str = "Desativados: eu não apareço. Liga aqui ou escolhe um tempo ao abrir uma prancheta.";
        } else if (host.store.breakPauseEndsAt > currentTimeMillis) {
            str = "Você está de pausa até " + FormatUtil.clockTime(host.store.breakPauseEndsAt) + ". Depois eu te lembro de novo em " + host.store.breakIntervalMinutes + " min.";
        } else if (host.store.nextBreakReminderAt > currentTimeMillis) {
            StringBuilder sb = new StringBuilder("Próximo lembrete em ");
            sb.append(StudyUtil.minutesUntil(host.store.nextBreakReminderAt, currentTimeMillis));
            sb.append(" min (");
            sb.append(FormatUtil.clockTime(host.store.nextBreakReminderAt));
            sb.append(")");
            sb.append((host.store.breakBoardName == null || host.store.breakBoardName.isEmpty()) ? "." : ", estudando \"" + host.store.breakBoardName + "\".");
            str = sb.toString();
        } else {
            str = "Nenhum lembrete agendado agora: ao abrir uma prancheta eu pergunto em quanto tempo devo aparecer.";
        }
        TextView text2 = host.text(str, 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        TextView text3 = host.text("Intervalo padrão", 15.0f, Ui.TEXT, true);
        text3.setPadding(0, host.dp(14), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(text3);
        LinearLayout linearLayout4 = new LinearLayout(host);
        linearLayout4.setOrientation(0);
        int[] iArr = {15, 25, 45, 60};
        for (int i = 0; i < MainActivity.TAB_LESSONS; i++) {
            int i2 = iArr[i];
            Button chip = host.chip(i2 + " min", i2 == host.store.breakIntervalMinutes);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            layoutParams.rightMargin = host.dp(8);
            chip.setLayoutParams(layoutParams);
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda313
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m4x19ddd2b(host, i2, view);
                }
            });
            linearLayout4.addView(chip);
        }
        Button chip2 = host.chip("Outro…", false);
        chip2.setLayoutParams(new LinearLayout.LayoutParams(-2, host.touchDp(38)));
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda314
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m5x75dd158a(host, view);
            }
        });
        linearLayout4.addView(chip2);
        linearLayout.addView(linearLayout4);
        Button bigButton = host.bigButton("😏  Chamar mascote agora", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams2.topMargin = host.dp(14);
        bigButton.setLayoutParams(layoutParams2);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda315
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m6xea1c4de9(host, view);
            }
        });
        linearLayout.addView(bigButton);
        if (!host.hasNotificationPermission()) {
            Button bigButton2 = host.bigButton("🔔  Notificações de pausa", true);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, host.dp(54));
            layoutParams3.topMargin = host.dp(8);
            bigButton2.setLayoutParams(layoutParams3);
            bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda316
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m7xe78b2613(host, view);
                }
            });
            linearLayout.addView(bigButton2);
            TextView text4 = host.text("Sem a permissão, eu só apareço com o app aberto. Com ela, aviso também em segundo plano.", 12.0f, Ui.TEXT_DIM, false);
            text4.setPadding(0, host.dp(8), 0, 0);
            linearLayout.addView(text4);
        }
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda317
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                m8x5bca5e72(host, compoundButton, z);
            }
        });
    }

    static void m4x19ddd2b(MainActivity host, int i, View view) {
        host.store.breakIntervalMinutes = i;
        if (host.store.breakRemindersEnabled && host.store.nextBreakReminderAt > System.currentTimeMillis()) {
            long currentTimeMillis = System.currentTimeMillis();
            host.store.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, i);
            host.store.breakSessionStartedAt = currentTimeMillis;
        }
        host.store.save();
        host.toast("Intervalo padrão: " + i + " min.");
        host.renderPreservingScroll();
    }

    static void m5x75dd158a(MainActivity host, View view) {
        host.promptCustomBreakInterval(host.currentBoard);
    }

    static void m6xea1c4de9(MainActivity host, View view) {
        host.showBreakReminderCard(true);
    }

    static void m7xe78b2613(MainActivity host, View view) {
        host.ensureNotificationPermission();
    }

    static void m8x5bca5e72(MainActivity host, CompoundButton compoundButton, boolean z) {
        if (z) {
            host.store.breakRemindersEnabled = true;
            host.store.save();
            host.ensureNotificationPermission();
            host.toast("Lembretes ligados, safado 😏");
        } else {
            host.disableBreakReminders(false);
            host.toast("Lembretes de pausa desativados.");
        }
        host.renderPreservingScroll();
    }

    /** Acessibilidade: desligada por padrão; ligada, o leitor de tela
     *  anuncia as ações dos botões e os alvos de toque ficam maiores. */
    static void addAccessibilitySection(MainActivity host, LinearLayout linearLayout) {
        TextView title = host.text("♿  Acessibilidade", 22.0f, Ui.TEXT, true);
        title.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(title);
        Switch sw = new Switch(host);
        sw.setText("Acessibilidade");
        sw.setTextSize(16.0f);
        sw.setTextColor(Ui.TEXT);
        sw.setChecked(host.accessibilityOn());
        sw.setContentDescription("Ligar ou desligar a acessibilidade");
        sw.setOnCheckedChangeListener((v, checked) -> host.setAccessibilityOn(checked));
        linearLayout.addView(sw);
        TextView desc = host.text("Anuncia os botões e amplia os toques.", 13.0f, Ui.TEXT_DIM, false);
        desc.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout.addView(desc);
    }

    static void addMiniPlayerSection(MainActivity host, LinearLayout linearLayout) {
        TextView text = host.text("🎵  Mini player de música", 22.0f, Ui.TEXT, true);
        text.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(text);
        Switch r0 = new Switch(host);
        r0.setText("Mini player discreto");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(host.store.miniPlayerEnabled);
        linearLayout.addView(r0);
        final boolean hasNotificationListenerAccess = MiniPlayerViews.hasNotificationListenerAccess(host);
        final TextView text2 = host.text("", 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda57
            @Override // java.lang.Runnable
            public final void run() {
                m13x16901482(host, text2, hasNotificationListenerAccess);
            }
        };
        runnable.run();
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda58
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                m14x8acf4ce1(host, runnable, compoundButton, z);
            }
        });
        TextView text3 = host.text("Não lê suas notificações. Revogável no Android.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, host.dp(8), 0, 0);
        linearLayout.addView(text3);
        if (hasNotificationListenerAccess) {
            TextView text4 = host.text("✓ Acesso concedido.", 13.0f, Ui.SELECT, true);
            text4.setPadding(0, host.dp(10), 0, 0);
            linearLayout.addView(text4);
        } else {
            Button bigButton = host.bigButton("🎵  Acesso ao mini player", true);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(54));
            layoutParams.topMargin = host.dp(12);
            bigButton.setLayoutParams(layoutParams);
            bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda59
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m15xff0e8540(host, view);
                }
            });
            linearLayout.addView(bigButton);
        }
    }

    static void m13x16901482(MainActivity host, TextView textView, boolean z) {
        textView.setText(!host.store.miniPlayerEnabled ? "Desligado: nenhum player aparece dentro do app." : z ? "Ligado e com acesso concedido: quando uma música estiver tocando em outro app (Spotify, YouTube Music, player do aparelho…), um mini player discreto aparece aqui dentro com título, capa e botões de pausar/pular — sem sair do VICTOR CRIA e sem perder o foco. Arraste pela capa/título para mover (ele lembra o lugar), ▾ recolhe e ✕ fecha até a próxima faixa." : "Ligado, mas falta o acesso que o Android pede para o app enxergar a música tocando em outro app. Sem ele, o mini player mostra só controles rápidos (pausar/pular pelas teclas de mídia do sistema), sem título nem capa.");
    }

    static void m14x8acf4ce1(MainActivity host, Runnable runnable, CompoundButton compoundButton, boolean z) {
        host.store.miniPlayerEnabled = z;
        host.store.save();
        runnable.run();
        if (z) {
            host.miniPlayerDismissedKey = "";
            MiniPlayerController.startMonitoring(host);
        }
        host.refreshMiniPlayer();
        host.toast(z ? "Mini player ligado." : "Mini player desligado.");
    }

    static void m15xff0e8540(MainActivity host, View view) {
        try {
            host.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            host.toast("Ative o \"Mini player do VICTOR CRIA\" e volte.");
        } catch (Exception unused) {
            host.toast("Não consegui abrir as configurações. Procure por \"Acesso a notificações\" nas configurações do Android e ative o VICTOR CRIA.");
        }
    }

    static void addSocialLinksSection(MainActivity host, LinearLayout linearLayout) {
        TextView text = host.text("Redes sociais", 22.0f, Ui.TEXT, true);
        text.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(text);
        linearLayout.addView(host.text("Abra sites aqui e baixe as imagens da tela.", 13.0f, Ui.TEXT_DIM, false));
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, host.dp(12), 0, 0);
        Button chip = host.chip("Pinterest", false);
        SiteFavicons.applyToButton(host, chip, "https://www.pinterest.com/", true);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda133
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m16x93e2321f(host, view);
            }
        });
        linearLayout2.addView(chip);
        Button chip2 = host.chip("Instagram", false);
        SiteFavicons.applyToButton(host, chip2, "https://www.instagram.com/", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams.leftMargin = host.dp(8);
        chip2.setLayoutParams(layoutParams);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda134
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m17x8216a7e(host, view);
            }
        });
        linearLayout2.addView(chip2);
        Button chip3 = host.chip("+ Outra rede", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams2.leftMargin = host.dp(8);
        chip3.setLayoutParams(layoutParams2);
        chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda135
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m18x7c60a2dd(host, view);
            }
        });
        linearLayout2.addView(chip3);
        linearLayout.addView(linearLayout2);
        if (host.store.socialLinks.isEmpty()) {
            TextView text2 = host.text("Nenhuma rede salva ainda. Toque em Pinterest ou Instagram acima e cole o link do seu perfil.", 13.0f, Ui.TEXT_DIM, false);
            text2.setPadding(0, host.dp(12), 0, 0);
            linearLayout.addView(text2);
        } else {
            Iterator<Store.SocialLink> it = host.store.socialLinks.iterator();
            while (it.hasNext()) {
                linearLayout.addView(host.socialLinkRow(it.next()));
            }
        }
        // bancos de referência prontos para estudo
        TextView refTitle = host.text("🎯 Bancos de referência", 15.0f, Ui.TEXT, true);
        refTitle.setPadding(0, host.dp(16), 0, host.dp(6));
        linearLayout.addView(refTitle);
        String[][] refs = {
            {"🧍 Poses gestuais", "https://www.posemaniacs.com/"},
            {"✋ Mãos e anatomia", "https://www.pinterest.com/search/pins/?q=hand%20anatomy%20reference"},
            {"🙂 Rostos e expressões", "https://www.pinterest.com/search/pins/?q=face%20expressions%20reference%20drawing"},
            {"🦴 Anatomia humana", "https://www.pinterest.com/search/pins/?q=human%20anatomy%20reference%20art"},
            {"👗 Roupas e dobras", "https://www.pinterest.com/search/pins/?q=clothing%20folds%20reference%20drawing"},
            {"🏙️ Perspectiva e cenários", "https://www.pinterest.com/search/pins/?q=perspective%20background%20reference%20anime"}
        };
        for (String[] r : refs) {
            Button rb = host.chip(r[0], false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, host.dp(44));
            rlp.bottomMargin = host.dp(6);
            rb.setLayoutParams(rlp);
            rb.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            rb.setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(8));
            rb.setOnClickListener(v -> {
                Store.SocialLink link = new Store.SocialLink(
                        java.util.UUID.randomUUID().toString(), r[0], r[1]);
                host.openSocialLink(link);
            });
            linearLayout.addView(rb);
        }
        TextView text3 = host.text("Login salvo por cookies; o app não guarda sua senha.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, host.dp(10), 0, 0);
        linearLayout.addView(text3);
    }

    static void m16x93e2321f(MainActivity host, View view) {
        host.presetSocialLink("Pinterest", "https://www.pinterest.com/", "pinterest.");
    }

    static void m17x8216a7e(MainActivity host, View view) {
        host.presetSocialLink("Instagram", "https://www.instagram.com/", "instagram.");
    }

    static void m18x7c60a2dd(MainActivity host, View view) {
        host.editSocialLink(null, "", "");
    }

    static void addStudyTimeSection(MainActivity host, LinearLayout linearLayout) {
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(0, host.dp(30), 0, host.dp(8));
        linearLayout2.addView(host.mascotImageView(64));
        LinearLayout linearLayout3 = new LinearLayout(host);
        int r7 = 1;
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(host.dp(12), 0, 0, 0);
        linearLayout3.addView(host.text("📊  Tempo de estudo", 22.0f, Ui.TEXT, true));
        TextView text = host.text("Quanto você se dedicou a cada prancheta/tópico.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, host.dp(MainActivity.TAB_LESSONS), 0, 0);
        linearLayout3.addView(text);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        String[] strArr = {"Hoje", "7 dias", "Total"};
        LinearLayout linearLayout4 = new LinearLayout(host);
        linearLayout4.setOrientation(0);
        int i = 0;
        while (i < 3) {
            Button chip = host.chip(strArr[i], i == host.studyStatsPeriod);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            layoutParams.rightMargin = host.dp(8);
            chip.setLayoutParams(layoutParams);
            final int fi = i;
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda319
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m19xc69325b6(host, fi, view);
                }
            });
            linearLayout4.addView(chip);
            i++;
        }
        linearLayout.addView(linearLayout4);
        HashMap hashMap = new HashMap();
        for (Store.Board board : host.store.boards) {
            hashMap.put(board.id, board.name);
        }
        ArrayList arrayList = new ArrayList();
        for (StudyUtil.Entry entry : host.store.studyTime) {
            arrayList.add(new StudyUtil.Entry(entry.day, entry.boardId, hashMap.containsKey(entry.boardId) ? (String) hashMap.get(entry.boardId) : entry.boardName, entry.seconds));
        }
        List<StudyUtil.Total> aggregate = StudyUtil.aggregate(arrayList, host.studyStatsPeriod, System.currentTimeMillis());
        if (aggregate.isEmpty()) {
            linearLayout.addView(host.emptyMessage("Ainda não registrei tempo de estudo neste período, safado.\n\nAbra uma prancheta e estude um pouco: eu conto o tempo com ela aberta e o app em primeiro plano (a pausa não conta)."));
            return;
        }
        TextView text2 = host.text("Total do período: " + StudyUtil.formatDuration(StudyUtil.totalSeconds(aggregate)), 15.0f, Ui.TEXT, true);
        text2.setPadding(0, host.dp(12), 0, host.dp(MainActivity.TAB_LESSONS));
        linearLayout.addView(text2);
        int[] iArr = {-19712, -11549705, -8271996, -749647, -4560696, -30107, -11684180, -6190977};
        long max = Math.max(1L, aggregate.get(0).seconds);
        int i2 = 0;
        while (i2 < aggregate.size()) {
            StudyUtil.Total total = aggregate.get(i2);
            LinearLayout linearLayout5 = new LinearLayout(host);
            linearLayout5.setOrientation(r7);
            linearLayout5.setPadding(0, host.dp(10), 0, 0);
            LinearLayout linearLayout6 = new LinearLayout(host);
            linearLayout6.setOrientation(0);
            linearLayout6.setGravity(16);
            TextView text3 = host.text((total.boardName == null || total.boardName.isEmpty()) ? "Prancheta" : total.boardName, 14.0f, Ui.TEXT, true);
            text3.setSingleLine(true);
            text3.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout6.addView(text3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout6.addView(host.text(StudyUtil.formatDuration(total.seconds), 14.0f, Ui.TEXT_DIM, true));
            linearLayout5.addView(linearLayout6);
            LinearLayout linearLayout7 = new LinearLayout(host);
            linearLayout7.setOrientation(0);
            linearLayout7.setBackground(host.roundedBg(Ui.SURFACE_ALT, 8));
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, host.dp(16));
            layoutParams2.topMargin = host.dp(5);
            linearLayout7.setLayoutParams(layoutParams2);
            float max2 = Math.max(0.02f, total.seconds / max);
            View view = new View(host);
            view.setBackground(host.roundedBg(iArr[i2 % 8], 8));
            linearLayout7.addView(view, new LinearLayout.LayoutParams(0, -1, max2));
            linearLayout7.addView(new View(host), new LinearLayout.LayoutParams(0, -1, 1.0f - max2));
            linearLayout5.addView(linearLayout7);
            linearLayout.addView(linearLayout5);
            i2++;
            r7 = 1;
        }
        TextView text4 = host.text("Só com a prancheta aberta e o app em uso.", 12.0f, Ui.TEXT_DIM, false);
        text4.setPadding(0, host.dp(12), 0, 0);
        linearLayout.addView(text4);
        Button chip2 = host.chip("Zerar estatísticas", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams3.topMargin = host.dp(10);
        chip2.setLayoutParams(layoutParams3);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda320
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                m21xaf119674(host, view2);
            }
        });
        linearLayout.addView(chip2);
    }

    static void m19xc69325b6(MainActivity host, int i, View view) {
        host.studyStatsPeriod = i;
        host.renderPreservingScroll();
    }

    static void m21xaf119674(MainActivity host, View view) {
        host.themedDialog().setTitle("Zerar o tempo de estudo?").setMessage("Apaga todo o histórico do gráfico (hoje, 7 dias e total). Suas pranchetas e imagens não são tocadas.").setPositiveButton("Zerar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda140
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m20x3ad25e15(host, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void m20x3ad25e15(MainActivity host, DialogInterface dialogInterface, int i) {
        host.store.clearStudyTime();
        host.toast("Estatísticas zeradas.");
        host.renderPreservingScroll();
    }

    static void addTrashSection(MainActivity host, LinearLayout linearLayout) {
        TextView text = host.text("🗑  Lixeira (30 dias)", 22.0f, Ui.TEXT, true);
        text.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(text);
        Switch r0 = new Switch(host);
        r0.setText("Lixeira por 30 dias");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(host.store.trashEnabled);
        linearLayout.addView(r0);
        String str = "";
        final TextView text2 = host.text("", 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda81
            @Override // java.lang.Runnable
            public final void run() {
                m22lambda$addTrashSection$134$comvictorvictorcriaMainActivity(host, text2);
            }
        };
        runnable.run();
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda82
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                m23lambda$addTrashSection$135$comvictorvictorcriaMainActivity(host, runnable, compoundButton, z);
            }
        });
        int trashCount = host.store.trashCount();
        StringBuilder sb = new StringBuilder("🗑  Abrir lixeira");
        if (trashCount > 0) {
            StringBuilder sb2 = new StringBuilder(" (");
            sb2.append(trashCount);
            sb2.append(trashCount == 1 ? " item)" : " itens)");
            str = sb2.toString();
        }
        sb.append(str);
        Button bigButton = host.bigButton(sb.toString(), false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams.topMargin = host.dp(12);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda83
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m24lambda$addTrashSection$136$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout.addView(bigButton);
        TextView text3 = host.text("Imagens, pastas, pranchetas e livros.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, host.dp(8), 0, 0);
        linearLayout.addView(text3);
    }

    static void m22lambda$addTrashSection$134$comvictorvictorcriaMainActivity(MainActivity host, TextView textView) {
        textView.setText(host.store.trashEnabled ? "Ativada: ao excluir imagem, pasta, prancheta ou livro, ele vai para a lixeira e fica guardado por 30 dias para você restaurar se mudar de ideia. No diálogo de exclusão também dá para excluir definitivamente na hora. Passados os 30 dias, apaga de vez sozinho." : "Desativada: excluir apaga definitivamente na hora, sem passar pela lixeira. O que já estava na lixeira continua lá até você restaurar, excluir de vez ou vencer os 30 dias.");
    }

    static void m23lambda$addTrashSection$135$comvictorvictorcriaMainActivity(MainActivity host, Runnable runnable, CompoundButton compoundButton, boolean z) {
        host.store.trashEnabled = z;
        host.store.save();
        runnable.run();
        host.toast(z ? "Lixeira ativada (30 dias)." : "Lixeira desativada: excluir apaga na hora.");
    }

    static void m24lambda$addTrashSection$136$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.trashOpen = true;
        host.render();
    }

    static FrameLayout avatarView(MainActivity host, int i, float f) {
        FrameLayout frameLayout = new FrameLayout(host);
        frameLayout.setBackground(host.roundedBg(Ui.SURFACE_ALT, i / 2));
        frameLayout.setClipToOutline(true);
        frameLayout.setOutlineProvider(new ViewOutlineProvider() { // from class: com.victor.victorcria.MainActivity.7
            @Override // android.view.ViewOutlineProvider
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        fillAvatar(host, frameLayout, f);
        frameLayout.setLayoutParams(new LinearLayout.LayoutParams(host.dp(i), host.dp(i)));
        return frameLayout;
    }

    /** Conteúdo do avatar: mascote de perfil escolhido na Loja
     *  de temas (fundo branco, animado) ou, sem mascote, a foto
     *  do perfil sobre a inicial. A tag guarda o mascote em uso
     *  para o refresh remendar no lugar quando ele trocar. */
    static void fillAvatar(MainActivity host, FrameLayout frameLayout,
                           float f) {
        frameLayout.removeAllViews();
        String mascotId = ProfileMascots.normalize(
                host.store.profileMascotId);
        frameLayout.setTag(mascotId);
        if (!mascotId.isEmpty()) {
            frameLayout.addView(new ProfileMascotView(host, mascotId),
                    new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        String trim = host.store.profileName == null ? "" : host.store.profileName.trim();
        TextView text = host.text(trim.isEmpty() ? "?" : trim.substring(0, 1).toUpperCase(Locale.ROOT), f, Ui.TEXT, true);
        text.setGravity(17);
        frameLayout.addView(text, new FrameLayout.LayoutParams(-1, -1));
        ImageView imageView = new ImageView(host);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
        host.loadProfilePhotoInto(imageView, text);
    }

    /** Vista viva do Perfil retida: referências para remendar no
     *  lugar (refresh) sem reconstruir a tela nem perder rolagem,
     *  rascunhos dos campos ou a capa/avatar já decodificados. */
    static final class ProfileView {
        LinearLayout root;
        ScrollView scroll;
        FrameLayout avatar;
        ImageView coverImg;
        TextView headerName;
        TextView headerFocus;
        LinearLayout photoButtons;
        EditText nameInput;
        EditText focusInput;
        EditText pinterestInput;
        LinearLayout studyBox;
        LinearLayout miniBox;
        LinearLayout socialBox;
        LinearLayout trashBox;
        String identityStamp;
        String sectionsStamp;
        // últimos valores vistos dos campos: digitar atualiza aqui;
        // se o store mudar por fora (restaurar backup), o refresh
        // sincroniza o campo sem apagar rascunho em edição
        String seenName;
        String seenFocus;
        String seenPinterest;
    }

    private static long coverStamp(MainActivity host) {
        try {
            java.io.File f = host.store.profileCoverFile();
            return f.exists() ? f.lastModified() + f.length() : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String identityStamp(MainActivity host) {
        return RetainedScreen.stampOf(
                host.store.profileName, host.store.profileFocus,
                String.valueOf(host.profilePhotoStamp()),
                String.valueOf(coverStamp(host)),
                String.valueOf(host.store.hasProfilePhoto()),
                ProfileMascots.normalize(host.store.profileMascotId),
                String.valueOf(host.store.hasProfileCover()));
    }

    /** Carimbo dos dados das seções dinâmicas: mudou => refresh
     *  remonta só os containers das seções, no lugar. */
    private static String sectionsStamp(MainActivity host) {
        StringBuilder study = new StringBuilder();
        for (Store.StudyItem it : host.store.studyItems) {
            study.append(it.id).append(',').append(it.title)
                    .append(',').append(it.priority).append(';');
        }
        StringBuilder social = new StringBuilder();
        for (Store.SocialLink l : host.store.socialLinks) {
            social.append(l.id).append(',').append(l.name)
                    .append(',').append(l.url).append(',')
                    .append(SiteFavicons.stamp(host, l.url)).append(';');
        }
        long studySeconds = 0;
        StringBuilder studyBoards = new StringBuilder();
        for (StudyUtil.Entry e : host.store.studyTime) {
            studySeconds += e.seconds;
            studyBoards.append(e.boardId).append(',').append(e.day).append(';');
        }
        StringBuilder boards = new StringBuilder();
        for (Store.Board b : host.store.boards) {
            boards.append(b.id).append(',').append(b.name).append(';');
        }
        long now = System.currentTimeMillis();
        // texto do próximo lembrete é relativo ao relógio: o minuto
        // atual entra no carimbo só quando há lembrete futuro
        long minuteBucket = (host.store.breakRemindersEnabled
                && (host.store.nextBreakReminderAt > now
                        || host.store.breakPauseEndsAt > now))
                ? now / 60000L : 0L;
        return RetainedScreen.stampOf(
                host.store.mascotId,
                // mascote criado/selecionado/apagado remonta a seção:
                // sem isto o Perfil retido ficava no mascote antigo
                // (chip novo, nome e animação não apareciam)
                host.store.mascotPackId,
                InstalledMascotPacks.stamp(host),
                String.valueOf(host.store.breakRemindersEnabled),
                String.valueOf(host.store.breakIntervalMinutes),
                String.valueOf(host.store.breakPauseEndsAt),
                String.valueOf(host.store.nextBreakReminderAt),
                host.store.breakBoardName,
                String.valueOf(minuteBucket),
                String.valueOf(host.store.miniPlayerEnabled),
                String.valueOf(MiniPlayerViews.hasNotificationListenerAccess(host)),
                String.valueOf(host.hasNotificationPermission()),
                social.toString(), study.toString(),
                String.valueOf(host.studyStatsPeriod),
                String.valueOf(host.store.studyTime.size()),
                String.valueOf(studySeconds), studyBoards.toString(),
                boards.toString(),
                String.valueOf(now / 86400000L),
                String.valueOf(host.store.trashEnabled),
                String.valueOf(host.store.trashCount()));
    }

    private static void fillPhotoButtons(MainActivity host, LinearLayout row) {
        row.removeAllViews();
        Button chip = host.chip(host.store.hasProfilePhoto() ? "Trocar foto" : "Adicionar foto", false);
        chip.setOnClickListener(v -> host.pickProfilePhoto());
        row.addView(chip);
        if (host.store.hasProfilePhoto()) {
            Button chip2 = host.chip("Remover foto", false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            lp.leftMargin = host.dp(8);
            chip2.setLayoutParams(lp);
            chip2.setOnClickListener(v -> {
                host.store.profilePhotoFile().delete();
                host.render();
                host.toast("Foto removida.");
            });
            row.addView(chip2);
        }
    }

    static void loadCoverInto(MainActivity host, ImageView coverImg) {
        if (!host.store.hasProfileCover()) {
            host.coverCache = null;
            host.coverCacheStamp = -1L;
            coverImg.setImageBitmap(null);
            coverImg.setBackground(host.monoGradient(Ui.SURFACE, 0));
            return;
        }
        try {
            java.io.File coverFile = host.store.profileCoverFile();
            final long stamp = coverFile.lastModified() ^ coverFile.length();
            if (host.coverCache != null && host.coverCacheStamp == stamp) {
                coverImg.setImageBitmap(host.coverCache);
                return;
            }
            // decode fora da thread de UI (não trava a abertura do Perfil)
            coverImg.setBackground(host.monoGradient(Ui.SURFACE, 0));
            host.thumbPool.execute(() -> {
                android.graphics.Bitmap bmp = ImageUtil.decodeSampled(coverFile, 720);
                if (bmp == null) return;
                // teto da capa dentro do orçamento de cache (~100 MB)
                while (bmp.getByteCount() > CacheLimits.COVER_BYTES
                        && bmp.getWidth() > 64 && bmp.getHeight() > 64) {
                    android.graphics.Bitmap menor = android.graphics.Bitmap.createScaledBitmap(
                            bmp, Math.max(64, bmp.getWidth() * 3 / 4),
                            Math.max(64, bmp.getHeight() * 3 / 4), true);
                    if (menor == bmp) break;
                    bmp.recycle();
                    bmp = menor;
                }
                final android.graphics.Bitmap capaFinal = bmp;
                host.runOnUiThread(() -> {
                    // capa trocou/removida enquanto decodificava:
                    // resultado velho não entra nem no cache nem na tela
                    try {
                        java.io.File atual = host.store.profileCoverFile();
                        long stampAtual = atual.exists()
                                ? atual.lastModified() ^ atual.length() : -1L;
                        if (stampAtual != stamp) return;
                    } catch (Exception ignored) { return; }
                    host.coverCache = capaFinal;
                    host.coverCacheStamp = stamp;
                    coverImg.setImageBitmap(capaFinal);
                });
            });
        } catch (Exception ignored) { }
    }

    private static void syncInput(EditText input, String storeValue,
            String seenValue) {
        if (input == null) return;
        String store = storeValue == null ? "" : storeValue;
        if (store.equals(seenValue)) return; // rascunho do usuário manda
        if (input.isFocused()) return; // nunca atropelar digitação
        if (!store.equals(input.getText().toString())) {
            input.setText(store);
            input.setSelection(store.length());
        }
    }

    /** Refresh ao revelar: atualiza no lugar só o que mudou
     *  (identidade e/ou seções), sem reconstruir a tela, sem
     *  perder rolagem, foco de leitura ou rascunhos. */
    private static void refreshProfile(MainActivity host, ProfileView pv) {
        host.refreshRetainedHeaderAvatar(pv.root);
        String identity = identityStamp(host);
        if (!identity.equals(pv.identityStamp)) {
            pv.identityStamp = identity;
            String name = host.store.profileName == null ? ""
                    : host.store.profileName.trim();
            pv.headerName.setText(name.isEmpty() ? "Seu nome" : name);
            String focus = host.store.profileFocus == null ? ""
                    : host.store.profileFocus.trim();
            pv.headerFocus.setText(focus);
            pv.headerFocus.setVisibility(focus.isEmpty()
                    ? View.GONE : View.VISIBLE);
            // avatar grande: mascote de perfil trocou, remonta;
            // senão inicial + foto remendados no lugar
            if (!ProfileMascots.normalize(host.store.profileMascotId)
                    .equals(pv.avatar.getTag())) {
                fillAvatar(host, pv.avatar, 52.0f);
            }
            TextView initial = null;
            ImageView photo = null;
            for (int i = 0; i < pv.avatar.getChildCount(); i++) {
                View v = pv.avatar.getChildAt(i);
                if (v instanceof ImageView) photo = (ImageView) v;
                else if (v instanceof TextView) initial = (TextView) v;
            }
            if (initial != null) {
                initial.setText(name.isEmpty() ? "?"
                        : name.substring(0, 1).toUpperCase(Locale.ROOT));
            }
            if (photo != null && initial != null) {
                host.loadProfilePhotoInto(photo, initial);
            }
            loadCoverInto(host, pv.coverImg);
            fillPhotoButtons(host, pv.photoButtons);
        }
        syncInput(pv.nameInput, host.store.profileName, pv.seenName);
        pv.seenName = host.store.profileName;
        syncInput(pv.focusInput, host.store.profileFocus, pv.seenFocus);
        pv.seenFocus = host.store.profileFocus;
        syncInput(pv.pinterestInput, host.store.pinterestUrl, pv.seenPinterest);
        pv.seenPinterest = host.store.pinterestUrl;
        String sections = sectionsStamp(host);
        if (!sections.equals(pv.sectionsStamp)) {
            pv.sectionsStamp = sections;
            fillStudyBox(host, pv.studyBox);
            pv.miniBox.removeAllViews();
            addMiniPlayerSection(host, pv.miniBox);
            pv.socialBox.removeAllViews();
            addSocialLinksSection(host, pv.socialBox);
            pv.trashBox.removeAllViews();
            addTrashSection(host, pv.trashBox);
        }
    }

    /** "Estudando agora": vazio/selos/linhas dentro do container,
     *  remontado no lugar pelo refresh quando os itens mudam. */
    private static void fillStudyBox(MainActivity host, LinearLayout box) {
        box.removeAllViews();
        if (host.store.studyItems.isEmpty()) {
            box.addView(host.emptyMessage("Nada por aqui ainda.\n\nAdicione o que você está estudando — ex.: Gestual, Perspectiva, Rosto — e marque a prioridade de cada um com cor."));
        } else {
            int[] iArr = new int[3];
            Iterator<Store.StudyItem> it = host.store.studyItems.iterator();
            while (it.hasNext()) {
                int i = it.next().priority;
                iArr[i] = iArr[i] + 1;
            }
            LinearLayout linearLayout7 = new LinearLayout(host);
            linearLayout7.setOrientation(0);
            int i2 = 0;
            for (int i3 = 3; i2 < i3; i3 = 3) {
                if (iArr[i2] != 0) {
                    TextView priorityBadge = host.priorityBadge(i2, iArr[i2] + " " + MainActivity.PRIORITY_LABELS[i2].toLowerCase(Locale.ROOT));
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, host.dp(30));
                    layoutParams3.rightMargin = host.dp(8);
                    priorityBadge.setLayoutParams(layoutParams3);
                    linearLayout7.addView(priorityBadge);
                }
                i2++;
            }
            Button chip3 = host.chip("Ordenar por prioridade", false);
            chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda280
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m226lambda$showProfileTab$130$comvictorvictorcriaMainActivity(host, view);
                }
            });
            linearLayout7.addView(chip3);
            box.addView(linearLayout7);
            for (int i4 = 0; i4 < host.store.studyItems.size(); i4++) {
                box.addView(host.studyItemRow(host.store.studyItems.get(i4), i4));
            }
            TextView text6 = host.text("Use ↑ ↓ para reordenar · toque num item para editar", 12.0f, Ui.TEXT_DIM, false);
            text6.setGravity(17);
            text6.setPadding(0, host.dp(10), 0, 0);
            box.addView(text6);
        }
    }

    static void showProfileTab(MainActivity host) {
        // tela viva retida: voltar ao Perfil só revela a mesma
        // vista (rolagem/rascunhos intactos); refresh remenda o
        // que mudou. Assinatura cobre tema/fonte/cores/
        // acessibilidade/largura; dados vão no carimbo do refresh.
        String sig = host.retainedSignatureCore("perfil|wide=" + host.isWide());
        if (host.revealRetained("perfil", sig)) return;
        LinearLayout linearLayout;
        host.clearContentFrame();
        final ProfileView pv = new ProfileView();
        LinearLayout screenLayout = host.screenLayout();
        pv.root = screenLayout;
        screenLayout.addView(host.tabsHeader());
        ScrollView scrollView = new ElasticScrollView(host);
        pv.scroll = scrollView;
        host.currentScrollView = scrollView;
        host.applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(32));
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(1);
        if (host.isWide()) {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = host.dp(28);
            linearLayout2.addView(linearLayout, layoutParams);
        } else {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            linearLayout = null;
        }
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout4 = new LinearLayout(host);
        linearLayout4.setOrientation(1);
        linearLayout4.setGravity(1);
        FrameLayout avatarView = avatarView(host, 128, 52.0f);
        pv.avatar = avatarView;
        // detalhe vivo no cabeçalho do Perfil (raro e discreto)
        LivingDetailView.attach(host, avatarView,
                LivingDetail.CONTEXT_PROFILE);
        avatarView.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda276
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m222lambda$showProfileTab$125$comvictorvictorcriaMainActivity(host, view);
            }
        });
        // foto de capa personalizável
        FrameLayout coverFrame = new FrameLayout(host);
        coverFrame.setBackground(host.roundedBg(Ui.SURFACE, 18));
        coverFrame.setClipToOutline(true);
        coverFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), host.dp(18));
            }
        });
        LinearLayout.LayoutParams coverLp = new LinearLayout.LayoutParams(-1, host.dp(150));
        coverLp.bottomMargin = host.dp(-46);
        coverFrame.setLayoutParams(coverLp);
        ImageView coverImg = new ImageView(host);
        pv.coverImg = coverImg;
        coverImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadCoverInto(host, coverImg);
        coverFrame.addView(coverImg, new FrameLayout.LayoutParams(-1, -1));
        Button coverBtn = host.chip("🖼️ Capa", false);
        FrameLayout.LayoutParams coverBtnLp = new FrameLayout.LayoutParams(-2, -2);
        coverBtnLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        coverBtnLp.setMargins(0, 0, host.dp(10), host.dp(54));
        coverBtn.setLayoutParams(coverBtnLp);
        coverBtn.setOnClickListener(v -> host.askCoverSource());
        coverFrame.addView(coverBtn);
        linearLayout3.addView(coverFrame);
        linearLayout4.addView(avatarView);
        TextView text = host.text((host.store.profileName == null || host.store.profileName.trim().isEmpty()) ? "Seu nome" : host.store.profileName.trim(), 24.0f, Ui.TEXT, true);
        pv.headerName = text;
        text.setGravity(17);
        text.setPadding(0, host.dp(12), 0, 0);
        linearLayout4.addView(text);
        TextView text2 = host.text(host.store.profileFocus == null ? "" : host.store.profileFocus.trim(), 14.0f, Ui.TEXT_DIM, false);
        pv.headerFocus = text2;
        text2.setGravity(17);
        text2.setPadding(host.dp(12), host.dp(MainActivity.TAB_LESSONS), host.dp(12), 0);
        text2.setVisibility(text2.getText().length() == 0
                ? View.GONE : View.VISIBLE);
        linearLayout4.addView(text2);
        linearLayout3.addView(linearLayout4);
        LinearLayout linearLayout5 = new LinearLayout(host);
        pv.photoButtons = linearLayout5;
        linearLayout5.setOrientation(0);
        linearLayout5.setGravity(17);
        linearLayout5.setPadding(0, host.dp(12), 0, 0);
        fillPhotoButtons(host, linearLayout5);
        linearLayout3.addView(linearLayout5);
        TextView text3 = host.text("Nome", 15.0f, Ui.TEXT, true);
        text3.setPadding(0, host.dp(22), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout3.addView(text3);
        EditText profileInput = host.profileInput("Seu nome", host.store.profileName);
        pv.nameInput = profileInput;
        pv.seenName = host.store.profileName;
        profileInput.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.8
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                host.store.profileName = editable.toString();
                pv.seenName = host.store.profileName;
                host.saveStoreAsyncCoalesced();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout3.addView(profileInput);
        TextView text4 = host.text("Foco / objetivo atual", 15.0f, Ui.TEXT, true);
        text4.setPadding(0, host.dp(16), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout3.addView(text4);
        EditText profileInput2 = host.profileInput("Ex.: dominar gestual e perspectiva este mês", host.store.profileFocus);
        pv.focusInput = profileInput2;
        pv.seenFocus = host.store.profileFocus;
        profileInput2.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.9
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                host.store.profileFocus = editable.toString();
                pv.seenFocus = host.store.profileFocus;
                host.saveStoreAsyncCoalesced();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout3.addView(profileInput2);
        TextView text5 = host.text("Nome e foco são salvos automaticamente.", 12.0f, Ui.TEXT_DIM, false);
        text5.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout3.addView(text5);
        LinearLayout linearLayout6 = new LinearLayout(host);
        linearLayout6.setOrientation(0);
        linearLayout6.setGravity(16);
        linearLayout6.setPadding(0, host.dp(26), 0, host.dp(8));
        linearLayout6.addView(host.text("Estudando agora", 22.0f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = host.bigButton("+  Adicionar", true);
        bigButton.setLayoutParams(new LinearLayout.LayoutParams(-2, host.touchDp(38)));
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda279
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m225lambda$showProfileTab$128$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout6.addView(bigButton);
        linearLayout3.addView(linearLayout6);
        pv.studyBox = new LinearLayout(host);
        pv.studyBox.setOrientation(1);
        linearLayout3.addView(pv.studyBox);
        fillStudyBox(host, pv.studyBox);
        LinearLayout linearLayout8 = linearLayout3;
        if (linearLayout != null) {
            linearLayout8 = linearLayout;
        }
        // backup é estático: container próprio, fora do refresh
        LinearLayout backupBox = new LinearLayout(host);
        backupBox.setOrientation(1);
        linearLayout8.addView(backupBox);
        BackupViews.addSection(host, backupBox);
        pv.miniBox = new LinearLayout(host);
        pv.miniBox.setOrientation(1);
        linearLayout8.addView(pv.miniBox);
        addMiniPlayerSection(host, pv.miniBox);
        addAccessibilitySection(host, linearLayout8);
        pv.socialBox = new LinearLayout(host);
        pv.socialBox.setOrientation(1);
        linearLayout8.addView(pv.socialBox);
        addSocialLinksSection(host, pv.socialBox);
        TextView text7 = host.text("Trazer do Pinterest", 22.0f, Ui.TEXT, true);
        text7.setPadding(0, host.dp(30), 0, host.dp(MainActivity.TAB_PROFILE));
        linearLayout8.addView(text7);
        linearLayout8.addView(host.text("Baixa as imagens para a pasta escolhida, offline depois.", 13.0f, Ui.TEXT_DIM, false));
        final EditText profileInput3 = host.profileInput("Ex.: pinterest.com/seuusuario/minha-pasta/", host.store.pinterestUrl);
        pv.pinterestInput = profileInput3;
        pv.seenPinterest = host.store.pinterestUrl;
        profileInput3.setInputType(16);
        // rascunho não se perde ao trocar de aba (tela retida)
        profileInput3.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                host.store.pinterestUrl = s.toString().trim();
                pv.seenPinterest = host.store.pinterestUrl;
            }
            public void afterTextChanged(android.text.Editable s) { }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = host.dp(10);
        profileInput3.setLayoutParams(layoutParams4);
        linearLayout8.addView(profileInput3);
        Button bigButton2 = host.bigButton("📌  Baixar imagens do Pinterest", true);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams5.topMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams5);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda281
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m227lambda$showProfileTab$131$comvictorvictorcriaMainActivity(host, profileInput3, view);
            }
        });
        linearLayout8.addView(bigButton2);
        TextView text8 = host.text("Pastas públicas, sem login. Repetir não duplica.", 12.0f, Ui.TEXT_DIM, false);
        text8.setPadding(0, host.dp(8), 0, 0);
        linearLayout8.addView(text8);
        Button bigButton3 = host.bigButton("📁  Importar imagens de uma pasta do celular", false);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams6.topMargin = host.dp(14);
        bigButton3.setLayoutParams(layoutParams6);
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda282
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m228lambda$showProfileTab$132$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout8.addView(bigButton3);
        TextView text9 = host.text("Copia só as imagens da pasta escolhida.", 12.0f, Ui.TEXT_DIM, false);
        text9.setPadding(0, host.dp(8), 0, 0);
        linearLayout8.addView(text9);
        pv.trashBox = new LinearLayout(host);
        pv.trashBox.setOrientation(1);
        linearLayout8.addView(pv.trashBox);
        addTrashSection(host, pv.trashBox);
        Button bigButton4 = host.bigButton("Como usar · o que funciona offline", false);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams7.topMargin = host.dp(22);
        bigButton4.setLayoutParams(layoutParams7);
        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda283
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m229lambda$showProfileTab$133$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout8.addView(bigButton4);
        host.contentFrame.addView(screenLayout);
        pv.identityStamp = identityStamp(host);
        pv.sectionsStamp = sectionsStamp(host);
        host.retainScreen("perfil", sig, screenLayout, null, null, null,
                scrollView, () -> refreshProfile(host, pv),
                host.retainedFocusHider(screenLayout));
    }

    static void m222lambda$showProfileTab$125$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        LivingDetailView.react(host, view);
        // com mascote de perfil em uso, tocar no avatar leva à
        // seção da loja para trocar de personagem (ou voltar à
        // foto); sem mascote, segue o seletor de foto de sempre
        if (!ProfileMascots.normalize(host.store.profileMascotId)
                .isEmpty()) {
            ThemeStore.openSection(host, "mascotes-perfil");
            return;
        }
        host.pickProfilePhoto();
    }

    static void m223lambda$showProfileTab$126$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.pickProfilePhoto();
    }

    static void m224lambda$showProfileTab$127$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.store.profilePhotoFile().delete();
        host.render();
        host.toast("Foto removida.");
    }

    static void m225lambda$showProfileTab$128$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.editStudyItem(null);
    }

    static void m226lambda$showProfileTab$130$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        Collections.sort(host.store.studyItems, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda300
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Integer.compare(((Store.StudyItem) obj).priority, ((Store.StudyItem) obj2).priority);
                return compare;
            }
        });
        host.store.save();
        host.render();
    }

    static void m227lambda$showProfileTab$131$comvictorvictorcriaMainActivity(MainActivity host, EditText editText, View view) {
        host.startPinterestImport(editText.getText().toString());
    }

    static void m228lambda$showProfileTab$132$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.startFolderImagesImport();
    }

    static void m229lambda$showProfileTab$133$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.tab = MainActivity.TAB_HELP;
        host.currentTopic = null;
        host.render();
    }

    static void confirmExit(MainActivity host) {
        // instância única: disparo duplicado do voltar nunca empilha
        // diálogos de saída nem tenta abrir com a Activity saindo
        if (host.exitDialog != null && host.exitDialog.isShowing()) return;
        if (host.isFinishing() || host.isDestroyed()) return;
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        box.setPadding(host.dp(20), host.dp(14), host.dp(20), host.dp(6));
        // mascote de perfil em uso é o de saída: chora dando
        // tchau na confirmação. Sem ele, o mascote de pausas
        // cansado acompanha, como sempre
        String profileMascot = ProfileMascots.normalize(
                host.store.profileMascotId);
        GifView tired = profileMascot.isEmpty()
                ? MascotCard.emotionGif(host, MascotEmotions.CANSADO)
                : null;
        if (!profileMascot.isEmpty()) {
            ProfileMascotView goodbye =
                    new ProfileMascotView(host, profileMascot);
            goodbye.setMode(ProfileMascots.MODE_GOODBYE);
            goodbye.setBackground(host.roundedBg(
                    android.graphics.Color.WHITE, 24));
            goodbye.setClipToOutline(true);
            goodbye.setOutlineProvider(
                    new ViewOutlineProvider() {
                @Override public void getOutline(View v,
                        android.graphics.Outline o) {
                    float r = host.dp(24);
                    o.setRoundRect(0, 0, v.getWidth(),
                            v.getHeight(), r);
                }
            });
            goodbye.setLayoutParams(new LinearLayout.LayoutParams(
                    host.dp(170), host.dp(170)));
            box.addView(goodbye);
        } else if (tired != null) {
            tired.setLayoutParams(new LinearLayout.LayoutParams(
                    host.dp(170), host.dp(170)));
            box.addView(tired);
        } else if (host.isPatoncio()) {
            GifView gv = new GifView(host, "mascotes/patoncio-sair.gif");
            gv.setLayoutParams(new LinearLayout.LayoutParams(host.dp(170), host.dp(170)));
            box.addView(gv);
        } else {
            box.addView(host.mascotImageView(170));
        }
        TextView q = host.text(!profileMascot.isEmpty()
                ? "Tem certeza que quer sair? O "
                        + ProfileMascots.nameFor(profileMascot)
                        + " já tá chorando... 🥺"
                : host.isPatoncio()
                ? "Tem certeza que quer sair? 🦆"
                : "Tem certeza que quer sair, safado? 😏", 17.0f, Ui.TEXT, true);
        q.setGravity(android.view.Gravity.CENTER);
        q.setPadding(0, host.dp(10), 0, 0);
        box.addView(q);
        host.exitDialog = host.themedDialog().setView(box)
            .setPositiveButton("Sim", (d, w) -> host.finish())
            .setNegativeButton("Não", null)
            .show();
        host.exitDialog.setOnDismissListener(d -> host.exitDialog = null);
    }

    static void promptName(MainActivity host, String str, String str2, final boolean z, final Consumer<String> consumer) {
        final EditText editText = new EditText(host);
        editText.setHint("Nome");
        editText.setSingleLine(true);
        editText.setText(str2);
        editText.setSelection(str2.length());
        FrameLayout frameLayout = new FrameLayout(host);
        frameLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), 0);
        frameLayout.addView(editText);
        host.themedDialog().setTitle(str).setView(frameLayout).setPositiveButton("Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m121lambda$promptName$27$comvictorvictorcriaMainActivity(host, editText, z, consumer, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    static void m121lambda$promptName$27$comvictorvictorcriaMainActivity(MainActivity host, EditText editText, boolean z, Consumer consumer, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        if (!trim.isEmpty() || z) {
            consumer.accept(trim);
        } else {
            host.toast("Dê um nome.");
        }
    }


    /** "+ mascotes": emoções, instalar do celular, buscar GIFs
     *  transparentes online e pacotes instalados — caminho isolado
     *  igual ao das fontes/ícones, validado antes de aplicar. */
    private static void showMascotPacks(MainActivity host) {
        java.util.List<InstalledMascotPacks.Pack> packs =
                InstalledMascotPacks.packs(host);
        java.util.List<String> items = new java.util.ArrayList<>();
        items.add("Emoções e criar novo mascote");
        items.add("Instalar do celular (.vcmascote ou GIF transparente)");
        items.add("Buscar GIFs sem fundo online");
        items.add("Usar o mascote atual (sem pacote)");
        for (InstalledMascotPacks.Pack pack : packs) {
            boolean active = pack.id.equals(host.store.mascotPackId);
            items.add((active ? "✓ " : "") + pack.name + " — "
                    + pack.emotions.size() + " emoções");
        }
        host.themedDialog().setTitle("+ mascotes · " + packs.size()
                        + "/" + MascotCreator.MAX_USER_MASCOTS)
                .setItems(items.toArray(new String[0]), (d, which) -> {
                    if (which == 0) {
                        showMascotEmotions(host);
                    } else if (which == 1) {
                        android.content.Intent intent =
                                new android.content.Intent(
                                        android.content.Intent.ACTION_OPEN_DOCUMENT);
                        intent.setType("*/*");
                        intent.addCategory(
                                android.content.Intent.CATEGORY_OPENABLE);
                        try {
                            host.startActivityForResult(intent,
                                    MainActivity.REQ_INSTALL_MASCOT);
                        } catch (Exception e) {
                            host.toast("Nenhum seletor de arquivos "
                                    + "disponível.");
                        }
                    } else if (which == 2) {
                        showTransparentGifSites(host);
                    } else if (which == 3) {
                        host.store.mascotPackId = "";
                        host.store.save();
                        host.toast("Voltou o mascote atual.");
                        host.renderPreservingScroll();
                    } else {
                        InstalledMascotPacks.Pack pack =
                                packs.get(which - 4);
                        host.themedDialog().setTitle(pack.name)
                                .setMessage((pack.desc == null ? ""
                                        : pack.desc + "\n\n")
                                        + "Emoções: " + pack.emotions.size()
                                        + " de " + MascotEmotions.KEYS.length
                                        + ". A que faltar cai para o "
                                        + "mascote atual.")
                                .setPositiveButton("Usar este", (dd, w) -> {
                                    host.store.mascotPackId = pack.id;
                                    host.store.save();
                                    host.toast("Mascote \"" + pack.name
                                            + "\" em uso.");
                                    host.renderPreservingScroll();
                                })
                                .setNegativeButton("Apagar", (dd, w) ->
                                        confirmDeleteMascot(host, pack,
                                                null))
                                .setNeutralButton("Voltar", null).show();
                    }
                })
                .setNegativeButton("Fechar", null).show();
    }

    /**
     * Emoções do mascote + criador: tocar numa emoção abre a galeria
     * do celular para escolher um GIF transparente dela; embaixo,
     * nome + "criar novo mascote" salva o rascunho como mascote do
     * perfil, já em uso. Emoção não escolhida usa o mascote atual.
     */
    static void showMascotEmotions(MainActivity host) {
        android.widget.ScrollView scroll =
                new android.widget.ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        int userMascots = InstalledMascotPacks.packs(host).size();
        box.addView(host.text("Toque numa emoção para escolher na "
                + "galeria um GIF transparente dela. Monte quantas "
                + "quiser: a que faltar usa o mascote atual. "
                + "Mascotes seus: " + userMascots + " de "
                + MascotCreator.MAX_USER_MASCOTS
                + " (XEREKA e PATÔNCIO não contam).",
                13.0f, Ui.TEXT_DIM, false));
        final EditText nameInput = new EditText(host);
        final AlertDialog[] holder = new AlertDialog[1];
        java.util.List<String> chosen =
                InstalledMascotPacks.draftEmotions(host);
        for (int i = 0; i < MascotEmotions.KEYS.length; i++) {
            final String emotion = MascotEmotions.KEYS[i];
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(16);
            row.setPadding(0, host.dp(4), 0, host.dp(4));
            row.setContentDescription("Escolher GIF de "
                    + MascotEmotions.LABELS[i] + " na galeria");
            java.io.File draft = InstalledMascotPacks
                    .draftFile(host, emotion);
            GifView gv = null;
            if (draft != null) {
                GifView draftView = new GifView(host, draft);
                if (draftView.hasMovie()) gv = draftView;
            }
            if (gv == null) {
                gv = MascotCard.emotionGif(host, emotion);
            }
            if (gv != null) {
                gv.setLayoutParams(new LinearLayout.LayoutParams(
                        host.dp(72), host.dp(72)));
                row.addView(gv);
            }
            LinearLayout labels = new LinearLayout(host);
            labels.setOrientation(1);
            labels.setPadding(host.dp(10), 0, 0, 0);
            labels.addView(host.text(MascotEmotions.LABELS[i], 16.0f,
                    Ui.TEXT, true));
            labels.addView(host.text(draft != null
                    ? "✓ GIF escolhido — toque para trocar"
                    : "toque para escolher na galeria",
                    12.0f, Ui.TEXT_DIM, false));
            row.addView(labels, new LinearLayout.LayoutParams(
                    0, -2, 1.0f));
            if (draft != null) {
                Button clear = host.chip("✕", false);
                clear.setContentDescription("Tirar o GIF de "
                        + MascotEmotions.LABELS[i] + " do rascunho");
                clear.setOnClickListener(v -> {
                    InstalledMascotPacks.removeDraftGif(host, emotion);
                    InstalledMascotPacks.saveDraftState(host,
                            nameInput.getText().toString(), null);
                    if (holder[0] != null) holder[0].dismiss();
                    showMascotEmotions(host);
                });
                row.addView(clear);
            }
            row.setOnClickListener(v -> {
                InstalledMascotPacks.saveDraftState(host,
                        nameInput.getText().toString(), emotion);
                if (holder[0] != null) holder[0].dismiss();
                pickMascotGifFromGallery(host, emotion);
            });
            box.addView(row);
        }
        // fim da tela: nome + criar novo mascote
        TextView count = host.text(chosen.size() + " de "
                + MascotEmotions.KEYS.length + " emoções escolhidas",
                13.0f, Ui.TEXT_DIM, false);
        count.setPadding(0, host.dp(12), 0, host.dp(6));
        box.addView(count);
        nameInput.setHint("Nome do novo mascote");
        nameInput.setSingleLine(true);
        nameInput.setText(InstalledMascotPacks.draftName(host));
        nameInput.setSelection(nameInput.getText().length());
        box.addView(nameInput);
        Button create = host.bigButton("✨  Criar novo mascote", true);
        LinearLayout.LayoutParams createLp = new LinearLayout.LayoutParams(
                -1, host.dp(54));
        createLp.topMargin = host.dp(10);
        create.setLayoutParams(createLp);
        create.setOnClickListener(v -> {
            String name = MascotCreator.cleanName(
                    nameInput.getText().toString());
            if (name == null) {
                host.toast("Dê um nome ao novo mascote.");
                return;
            }
            if (MascotCreator.isBuiltinName(name)) {
                host.toast("Esse nome é do mascote do app; "
                        + "escolha outro.");
                return;
            }
            if (!MascotCreator.canAddUserMascot(
                    InstalledMascotPacks.packs(host).size(), false)) {
                host.toast("Não criei: "
                        + MascotCreator.limitMessage()
                        + ". O rascunho continua aqui.");
                return;
            }
            if (InstalledMascotPacks.draftEmotions(host).isEmpty()) {
                host.toast("Toque numa emoção e escolha pelo menos "
                        + "um GIF transparente na galeria.");
                return;
            }
            create.setEnabled(false);
            host.ioPool.execute(() -> {
                String message;
                boolean ok = false;
                try {
                    InstalledMascotPacks.Pack pack = InstalledMascotPacks
                            .createCreated(host, name,
                                    InstalledMascotPacks.draftGifs(host));
                    InstalledMascotPacks.clearDraft(host);
                    host.store.mascotPackId = pack.id;
                    host.store.save();
                    message = "Mascote \"" + pack.name + "\" criado com "
                            + pack.emotions.size()
                            + " emoções e já em uso.";
                    ok = true;
                } catch (Exception e) {
                    message = "Não criei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage())
                            + ". O rascunho continua aqui.";
                }
                final String done = message;
                final boolean created = ok;
                host.runOnUiThread(() -> {
                    host.toast(done);
                    if (created) {
                        if (holder[0] != null) holder[0].dismiss();
                        host.renderPreservingScroll();
                    } else {
                        create.setEnabled(true);
                    }
                });
            });
        });
        box.addView(create);
        if (!chosen.isEmpty()) {
            Button clearDraft = host.chip("limpar rascunho", false);
            LinearLayout.LayoutParams clearLp =
                    new LinearLayout.LayoutParams(-2, host.touchDp(38));
            clearLp.topMargin = host.dp(8);
            clearDraft.setLayoutParams(clearLp);
            clearDraft.setOnClickListener(v -> {
                InstalledMascotPacks.clearDraft(host);
                if (holder[0] != null) holder[0].dismiss();
                showMascotEmotions(host);
            });
            box.addView(clearDraft);
        }
        scroll.addView(box);
        holder[0] = host.themedDialog().setTitle("Emoções do mascote")
                .setView(scroll)
                .setPositiveButton("Fechar", null).show();
        if (holder[0].getWindow() != null) {
            holder[0].getWindow().setSoftInputMode(
                    android.view.WindowManager.LayoutParams
                            .SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    /** Galeria do celular filtrando GIF; sem galeria, seletor de
     *  arquivos. Cancelar volta ao criador com o rascunho intacto. */
    private static void pickMascotGifFromGallery(MainActivity host,
                                                 String emotion) {
        Intent gallery = new Intent(Intent.ACTION_PICK);
        gallery.setDataAndType(
                android.provider.MediaStore.Images.Media
                        .EXTERNAL_CONTENT_URI, "image/*");
        gallery.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"image/gif", "image/webp"});
        try {
            host.startActivityForResult(gallery,
                    MainActivity.REQ_PICK_MASCOT_GIF);
            return;
        } catch (Exception ignored) { }
        Intent files = new Intent(Intent.ACTION_GET_CONTENT);
        files.setType("image/*");
        files.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"image/gif", "image/webp"});
        files.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            host.startActivityForResult(files,
                    MainActivity.REQ_PICK_MASCOT_GIF);
        } catch (Exception e) {
            host.toast("Nenhuma galeria disponível para escolher o GIF.");
            showMascotEmotions(host);
        }
    }

    /** Volta da galeria: valida o GIF, guarda no rascunho da emoção
     *  tocada e reabre o criador com a prévia. Inválido não apaga o
     *  que já tinha sido escolhido. */
    static void onCreatorGifPicked(MainActivity host, Uri uri) {
        String emotion = InstalledMascotPacks.draftPendingEmotion(host);
        if (emotion == null) emotion = MascotEmotions.FELIZ;
        final String target = emotion;
        host.ioPool.execute(() -> {
            String message;
            try {
                byte[] data;
                try (InputStream in = host.getContentResolver()
                        .openInputStream(uri)) {
                    if (in == null) {
                        throw new java.io.IOException("arquivo vazio");
                    }
                    java.io.ByteArrayOutputStream out =
                            new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > MascotPack.MAX_GIF_BYTES) {
                            throw new java.io.IOException(
                                    "Arquivo grande demais (máx. 10 MB)");
                        }
                    }
                    data = out.toByteArray();
                }
                InstalledMascotPacks.saveDraftGif(host, target, data);
                InstalledMascotPacks.saveDraftState(host,
                        InstalledMascotPacks.draftName(host), null);
                message = "GIF de " + MascotEmotions.label(target)
                        + " escolhido ✓";
            } catch (Exception e) {
                message = "Não usei esse arquivo: "
                        + (e.getMessage() == null ? "GIF inválido"
                                : e.getMessage())
                        + ". Escolha um GIF ou WebP animado sem fundo.";
            }
            final String done = message;
            host.runOnUiThread(() -> {
                host.toast(done);
                showMascotEmotions(host);
            });
        });
    }

    /** "apagar mascotes": os mascotes do usuário (criados e
     *  instalados, os que contam no limite de 4), com confirmação;
     *  XEREKA e PATÔNCIO nunca entram na lista. */
    static void showDeleteMascots(MainActivity host) {
        java.util.List<InstalledMascotPacks.Pack> created =
                InstalledMascotPacks.packs(host);
        if (created.isEmpty()) {
            host.themedDialog().setTitle("apagar mascotes")
                    .setMessage("Você ainda não tem mascote criado "
                            + "nem instalado. Crie em \"+ mascotes\" → "
                            + "Emoções e criar novo mascote. XEREKA e "
                            + "PATÔNCIO são do app e não são apagados.")
                    .setPositiveButton("Entendi", null).show();
            return;
        }
        String[] items = new String[created.size()];
        for (int i = 0; i < created.size(); i++) {
            InstalledMascotPacks.Pack pack = created.get(i);
            items[i] = (pack.id.equals(host.store.mascotPackId)
                    ? "✓ " : "") + pack.name + " — "
                    + pack.emotions.size() + " emoções";
        }
        host.themedDialog().setTitle("apagar mascotes")
                .setItems(items, (d, which) -> confirmDeleteMascot(
                        host, created.get(which),
                        () -> showDeleteMascots(host)))
                .setNegativeButton("Cancelar", null).show();
    }

    private static void confirmDeleteMascot(MainActivity host,
                                            InstalledMascotPacks.Pack pack,
                                            Runnable after) {
        boolean active = pack.id.equals(host.store.mascotPackId);
        host.themedDialog().setTitle("Apagar \"" + pack.name + "\"?")
                .setMessage("As " + pack.emotions.size()
                        + " emoções dele serão apagadas de vez."
                        + (active ? " Ele está em uso: ao apagar, volta "
                                + (host.isPatoncio() ? "o PATÔNCIO."
                                        : "a XEREKA.")
                                : "")
                        + " XEREKA e PATÔNCIO são do app e não são "
                        + "apagados.")
                .setPositiveButton("Apagar", (d, w) ->
                        host.ioPool.execute(() -> {
                            String msg;
                            boolean ok = false;
                            try {
                                msg = InstalledMascotPacks
                                        .remove(host, pack.id);
                                ok = true;
                            } catch (Exception e) {
                                msg = "Não apaguei: " + e.getMessage();
                            }
                            final String done = msg;
                            final boolean deleted = ok;
                            host.runOnUiThread(() -> {
                                host.toast(done);
                                host.renderPreservingScroll();
                                if (deleted && after != null
                                        && !InstalledMascotPacks
                                                .packs(host)
                                                .isEmpty()) {
                                    after.run();
                                }
                            });
                        }))
                .setNegativeButton("Cancelar", null).show();
    }

    private static void showTransparentGifSites(MainActivity host) {
        String[] names = {"GIPHY Stickers (sem fundo)",
                "Tenor Stickers (sem fundo)", "Pixabay GIFs"};
        String[] urls = {"https://giphy.com/stickers",
                "https://tenor.com/search/transparent-stickers",
                "https://pixabay.com/gifs/"};
        // NÃO usar setMessage + setItems juntos: no AlertDialog um
        // esconde o outro e o diálogo fica só com Cancelar, sem
        // saída para os sites. Texto e botões vão numa view própria.
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(20), host.dp(8), host.dp(20), host.dp(4));
        box.addView(host.text("GIF transparente vira emoção do mascote.",
                14.0f, Ui.TEXT_DIM, false));
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < names.length; i++) {
            final int which = i;
            Button site = host.chip(names[i], false);
            site.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    -1, host.touchDp(52));
            lp.topMargin = host.dp(10);
            site.setLayoutParams(lp);
            site.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                host.openSocialUrl(names[which], urls[which]);
            });
            box.addView(site);
        }
        holder[0] = host.themedDialog().setTitle("GIFs sem fundo")
                .setView(box)
                .setNegativeButton("Cancelar", null).show();
    }
}
