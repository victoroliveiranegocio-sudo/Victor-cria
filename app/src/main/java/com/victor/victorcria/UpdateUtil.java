package com.victor.victorcria;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Atualização interna do VICTOR CRIA (sem abrir navegador):
 * consulta a última Release do GitHub ao abrir o app e também com
 * o app em uso; havendo versão maior, mostra pop-up dentro do app,
 * baixa o APK em segundo plano para a pasta Downloads do celular
 * (DownloadManager, com progresso) e dispara o instalador do
 * Android, que instala POR CIMA mantendo todos os dados.
 *
 * O que o Android exige (não dá para pular): a confirmação final
 * de instalação é sempre do usuário na tela do sistema, e na
 * primeira vez ele precisa permitir "instalar apps desconhecidos"
 * para o VICTOR CRIA. Instalação silenciosa não é permitida para
 * app comum — o fluxo deixa isso claro antes de baixar.
 */
public class UpdateUtil {
    public static final String GITHUB_REPO = "victoroliveiranegocio-sudo/Victor-cria";
    // Segundo canal de atualização (Muse): arquivo JSON com
    // {"version":"1.6.7","apk":"https://.../VictorCria.apk"}.
    // Se um canal mudar de diretrizes ou sair do ar, o outro continua.
    public static final String MUSE_UPDATE_URL = "";
    private static volatile boolean checking = false;
    private static volatile boolean checkingMuse = false;
    private static volatile String shownThisSession = "";
    private static volatile boolean firstCheckDone = false;

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("victorcria_update", Context.MODE_PRIVATE);
    }

    /** Le a resposta com teto: release/info gigante ou lenta
     *  nao vira memoria no aparelho. */
    private static String readLimited(HttpURLConnection conn)
            throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream()))) {
            char[] buf = new char[8192];
            int n;
            while (sb.length() < 1024 * 1024
                    && (n = r.read(buf)) > 0) {
                sb.append(buf, 0, Math.min(n,
                        1024 * 1024 - sb.length()));
            }
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }

    public static void checkForUpdate(Activity activity, boolean manual) {
        if (checking) {
            if (manual) toast(activity, "Já estou verificando atualizações…");
            return;
        }
        long now = System.currentTimeMillis();
        if (!manual && !UpdateCheckPolicy.autoCheckDue(now,
                prefs(activity).getLong("last_check", 0L), !firstCheckDone)) {
            return;
        }
        checking = true;
        firstCheckDone = true;
        prefs(activity).edit().putLong("last_check", now).apply();
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest").openConnection();
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "VICTOR-CRIA-Android");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
                if (conn.getResponseCode() != 200) {
                    conn.disconnect();
                    if (manual) toast(activity, "Não consegui verificar atualizações agora.");
                    return;
                }
                JSONObject rel = new JSONObject(readLimited(conn));
                String tagRaw = rel.optString("tag_name", "").trim();
                final String tag = tagRaw.toLowerCase(java.util.Locale.ROOT).startsWith("v")
                        ? tagRaw.substring(1) : tagRaw;
                String apkUrl = null;
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    String name = a.optString("name").toLowerCase(java.util.Locale.ROOT);
                    if (name.equals("app-release.apk")
                            && !a.optString("browser_download_url").isEmpty()) {
                        apkUrl = a.optString("browser_download_url");
                        break;
                    }
                    if ((apkUrl == null || apkUrl.isEmpty()) && name.endsWith(".apk")
                            && !a.optString("browser_download_url").isEmpty()) {
                        apkUrl = a.optString("browser_download_url");
                    }
                }
                String current = currentVersion(activity);
                if (manual && !isValidVersion(current)) {
                    toast(activity, "Não consegui confirmar a versão instalada; nada foi baixado.");
                } else if (apkUrl != null && isNewer(tag, current)) {
                    maybeShowUpdatePopup(activity, manual, tag, current, apkUrl, "",
                            rel.optString("body", ""));
                } else if (manual && isNewer(tag, current)) {
                    toast(activity, "Há uma versão nova (" + tag + ") no GitHub, mas ela ainda não tem APK anexado.");
                } else if (manual && !isValidVersion(tag)) {
                    toast(activity, "Não consegui ler a versão da última release no GitHub.");
                } else if (manual) {
                    toast(activity, "Você já está na versão mais recente (" + current + ").");
                }
            } catch (Exception e) {
                if (manual) toast(activity, "Não consegui verificar atualizações agora.");
            } finally {
                checking = false;
            }
        }).start();
    }

    /** Canal alternativo (Muse): mesma checagem, outra fonte. */
    public static void checkMuseUpdate(Activity activity, boolean manual) {
        if (checkingMuse) {
            if (manual) toast(activity, "Já estou verificando atualizações…");
            return;
        }
        if (MUSE_UPDATE_URL.isEmpty()) {
            if (manual) toast(activity, "Canal Muse ainda não ligado: por enquanto as atualizações chegam pelo GitHub, dentro do app.");
            return;
        }
        checkingMuse = true;
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(MUSE_UPDATE_URL).openConnection();
                conn.setRequestProperty("User-Agent", "VICTOR-CRIA-Android");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
                JSONObject info = new JSONObject(readLimited(conn));
                String version = info.optString("version", "");
                String apk = info.optString("apk", "");
                String current = currentVersion(activity);
                if (manual && !isValidVersion(current)) {
                    toast(activity, "Não consegui confirmar a versão instalada; nada foi baixado.");
                } else if (!apk.isEmpty() && isNewer(version, current)) {
                    maybeShowUpdatePopup(activity, manual, version, current, apk,
                            " pelo canal Muse", info.optString("notes", ""));
                } else if (manual) {
                    toast(activity, "Você já está na versão mais recente (" + current + ").");
                }
            } catch (Exception e) {
                if (manual) toast(activity, "Não consegui verificar pelo canal Muse agora. Tente o GitHub.");
            } finally {
                checkingMuse = false;
            }
        }).start();
    }

    private static String currentVersion(Activity activity) {
        try {
            String v = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0).versionName;
            // falha fechado: "" nunca autoriza popup/download/instalação
            return v == null ? "" : v;
        } catch (Exception e) { return ""; }
    }

    /** Pop-up interno (ao abrir ou em uso), sem repetir na sessão
     *  nem insistir depois de "Depois" — ver UpdateCheckPolicy. */
    private static void maybeShowUpdatePopup(Activity activity, boolean manual,
            String version, String current, String apkUrl, String channelNote,
            String releaseNotes) {
        SharedPreferences p = prefs(activity);
        if (!UpdateCheckPolicy.shouldShowPopup(manual, version, shownThisSession,
                p.getString("snooze_version", ""), p.getLong("snooze_until", 0L),
                System.currentTimeMillis())) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            // durante a tela de inicio nao mostra nem marca como
            // mostrado: a proxima checagem (apos o Iniciar) exibe
            if (activity instanceof MainActivity
                    && ((MainActivity) activity).splashShowing) return;
            shownThisSession = version;
            // em cima os informes da atualização; embaixo a
            // pergunta chamando o usuário pelo nome dele
            String userName = "";
            if (activity instanceof MainActivity) {
                String saved = ((MainActivity) activity).store.profileName;
                if (saved != null) userName = saved.trim();
            }
            String notes = UpdateCheckPolicy.cleanReleaseNotes(releaseNotes);
            StringBuilder informes = new StringBuilder();
            informes.append("Nova versão ").append(version).append(" do VICTOR CRIA")
                    .append(channelNote).append(" (você está na ").append(current).append(").");
            if (!notes.isEmpty()) informes.append("\n\nO que mudou:\n").append(notes);
            informes.append("\n\nBaixo aqui dentro do app, sem abrir navegador: o APK vai "
                    + "para a pasta Downloads do celular e em seguida o Android mostra a "
                    + "tela de instalação para você confirmar. Instala por cima, sem perder "
                    + "dados, pastas nem pranchetas.");
            android.widget.LinearLayout popupBox = new android.widget.LinearLayout(activity);
            popupBox.setOrientation(1);
            int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);
            popupBox.setPadding(pad, pad / 2, pad, 0);
            android.widget.TextView informesView = new android.widget.TextView(activity);
            informesView.setText(informes.toString());
            informesView.setTextSize(15.0f);
            popupBox.addView(informesView);
            android.widget.TextView questionView = new android.widget.TextView(activity);
            questionView.setText((userName.isEmpty() ? "" : userName + ", ")
                    + "deseja baixar e instalar a atualização?");
            questionView.setTextSize(16.0f);
            questionView.setTypeface(questionView.getTypeface(),
                    android.graphics.Typeface.BOLD);
            android.widget.LinearLayout.LayoutParams qLp =
                    new android.widget.LinearLayout.LayoutParams(-1, -2);
            qLp.topMargin = pad;
            questionView.setLayoutParams(qLp);
            popupBox.addView(questionView);
            android.widget.ScrollView popupScroll = new android.widget.ScrollView(activity);
            popupScroll.addView(popupBox);
            dialog(activity)
                    .setTitle("Atualização disponível 🎨")
                    .setView(popupScroll)
                    .setPositiveButton("Baixar e instalar",
                            (d, w) -> downloadUpdate(activity, apkUrl, version))
                    .setNegativeButton("Deixar pra depois", (d, w) -> prefs(activity).edit()
                            .putString("snooze_version", version)
                            .putLong("snooze_until", System.currentTimeMillis()
                                    + UpdateCheckPolicy.SNOOZE_MS)
                            .apply())
                    .show();
        });
    }

    private static AlertDialog.Builder dialog(Activity activity) {
        return (activity instanceof MainActivity)
                ? ((MainActivity) activity).themedDialog()
                : new AlertDialog.Builder(activity);
    }

    /** Só https de host conhecido do canal (GitHub): nada de baixar
     *  APK de endereço qualquer que apareça numa resposta. */
    static boolean trustedApkUrl(String url) {
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null) return false;
            host = host.toLowerCase(java.util.Locale.ROOT);
            return host.equals("github.com") || host.endsWith(".github.com")
                    || host.endsWith(".githubusercontent.com");
        } catch (Exception e) { return false; }
    }

    private static void clearPending(SharedPreferences p) {
        p.edit().remove("pending_apk_url").remove("pending_version").apply();
    }

    private static void clearDownloadPrefs(SharedPreferences p) {
        p.edit().remove("download_id").remove("download_version")
                .remove("download_url").remove("download_file")
                .remove("install_launched")
                .remove("install_launched_id").apply();
    }

    /** Instalador já lançado para ESTE download? Voltar ao app
     *  depois de cancelar não relança em loop. */
    private static boolean installAlreadyLaunched(SharedPreferences p, long id) {
        return p.getBoolean("install_launched", false)
                && p.getLong("install_launched_id", -1L) == id;
    }

    /** Cancela no DownloadManager e apaga o registro: download
     *  velho/preso nunca reaparece nem continua baixando. */
    private static void discardDownload(Activity activity, long id) {
        if (id >= 0L) {
            try {
                DownloadManager dm = (DownloadManager)
                        activity.getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) dm.remove(id);
            } catch (Exception ignored) { }
            if (watchingId == id) watchingId = -1L;
        }
        clearDownloadPrefs(prefs(activity));
    }

    /** Versão menor/igual à instalada (ou ilegível) não baixa,
     *  não exibe tela e não instala: é resíduo antigo. */
    private static boolean discardIfStale(Activity activity, String version) {
        String current = currentVersion(activity);
        if (!isValidVersion(current)) return true; // bloqueia sem apagar nada
        if (!UpdateCheckPolicy.shouldDiscardDownload(version, current)) return false;
        clearPending(prefs(activity));
        discardDownload(activity, prefs(activity).getLong("download_id", -1L));
        return true;
    }

    /** Baixa para Downloads com tela de carregamento visível e,
     *  ao terminar, dispara o instalador do Android. */
    static void downloadUpdate(Activity activity, String apkUrl, String version) {
        if (!isValidVersion(currentVersion(activity))) {
            toast(activity, "Não consegui confirmar a versão instalada; nada foi baixado.");
            return;
        }
        if (discardIfStale(activity, version)) {
            toast(activity, "Você já está na versão mais recente ("
                    + currentVersion(activity) + ").");
            return;
        }
        if (!trustedApkUrl(apkUrl)) {
            showDownloadError(activity, apkUrl, version,
                    "Endereço de atualização não reconhecido; nada foi baixado.");
            return;
        }
        // Android 8+: instalar APK baixado exige permitir
        // "instalar apps desconhecidos" para este app, uma vez.
        if (Build.VERSION.SDK_INT >= 26
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            prefs(activity).edit()
                    .putString("pending_apk_url", apkUrl)
                    .putString("pending_version", version)
                    .apply();
            dialog(activity)
                    .setTitle("Permitir instalação")
                    .setMessage("Para baixar e instalar sem navegador, o Android pede "
                            + "uma permissão única: permitir que este app instale apps. "
                            + "Toque em \"Abrir permissão\", ligue a chave e volte — "
                            + "a tela de download abre sozinha.")
                    .setPositiveButton("Abrir permissão", (d, w) -> {
                        try {
                            activity.startActivity(new Intent(
                                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + activity.getPackageName())));
                        } catch (Exception e) {
                            showDownloadError(activity, apkUrl, version,
                                    "Não consegui abrir a permissão do Android.");
                        }
                    })
                    .setNegativeButton("Agora não", (d, w) ->
                            clearPending(prefs(activity)))
                    .show();
            return;
        }
        startDownload(activity, apkUrl, version);
    }

    /** Voltou ao app: continua o download pendente de permissão e
     *  reabre a tela de carregamento de um download em andamento
     *  (fechar o aviso ou sair do app não perde o progresso). */
    public static void resumePendingDownload(Activity activity) {
        SharedPreferences p = prefs(activity);
        String current = currentVersion(activity);
        if (!isValidVersion(current)) return; // sem confirmar, não mexe em nada
        String url = p.getString("pending_apk_url", "");
        String version = p.getString("pending_version", "");
        if (url != null && !url.isEmpty()) {
            // pendente de versão velha: descarta, nunca baixa
            if (UpdateCheckPolicy.shouldDiscardDownload(version, current)) {
                clearPending(p);
                discardDownload(activity, p.getLong("download_id", -1L));
                return;
            }
            if (Build.VERSION.SDK_INT >= 26
                    && !activity.getPackageManager().canRequestPackageInstalls()) return;
            clearPending(p);
            startDownload(activity, url, version == null ? "" : version);
            return;
        }
        long id = p.getLong("download_id", -1L);
        if (id < 0L) return;
        String downloadVersion = p.getString("download_version", "");
        // download preso de versão menor/igual: cancela e apaga o
        // registro sem mostrar tela nenhuma (era o 3.18.0
        // reaparecendo já na 3.22.1)
        if (UpdateCheckPolicy.shouldDiscardDownload(downloadVersion, current)) {
            discardDownload(activity, id);
            return;
        }
        if (watchingId == id) return;
        try {
            DownloadManager dm = (DownloadManager)
                    activity.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            int status;
            try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
                if (c == null || !c.moveToFirst()) {
                    // registro sem download no aparelho: limpa p/ não
                    // tentar de novo a cada volta ao app
                    clearDownloadPrefs(p);
                    return;
                }
                status = c.getInt(c.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_STATUS));
            }
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                // já lançou o instalador uma vez: voltar ao app
                // (cancelou/voltou) NÃO relança em loop
                if (!UpdateCheckPolicy.shouldAutoLaunchInstaller(
                        installAlreadyLaunched(p, id))) return;
                // baixou versão maior e não instalou: instala agora
                Uri apkUri = null;
                try { apkUri = dm.getUriForDownloadedFile(id); }
                catch (Exception ignored) { }
                installDownloaded(activity, apkUri, downloadVersion);
                return;
            }
            if (!UpdateCheckPolicy.shouldResumeDownload(
                    downloadVersion, current, status)) {
                discardDownload(activity, id);
                return;
            }
            watchDownload(activity, dm, id, downloadVersion,
                    p.getString("download_url", ""));
        } catch (Exception ignored) { }
    }

    private static volatile long watchingId = -1L;

    private static void startDownload(Activity activity, String apkUrl, String version) {
        if (discardIfStale(activity, version)) return;
        try {
            DownloadManager dm = (DownloadManager)
                    activity.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                showDownloadError(activity, apkUrl, version,
                        "Download indisponível neste aparelho.");
                return;
            }
            // nome unico: arquivo igual ja em Downloads (de uma
            // tentativa anterior ou do APK manual) derrubava o
            // DownloadManager com ERROR_FILE_ALREADY_EXISTS
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",
                    java.util.Locale.ROOT).format(new java.util.Date());
            String fileName = "VictorCria-" + version + "-" + stamp + ".apk";
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(apkUrl));
            request.setTitle("VICTOR CRIA " + version);
            request.setDescription("Baixando atualização para a pasta Downloads");
            request.setMimeType("application/vnd.android.package-archive");
            request.addRequestHeader("User-Agent", "VICTOR-CRIA-Android");
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE);
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, fileName);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);
            // um download por vez: o anterior (preso/velho) sai
            long previousId = prefs(activity).getLong("download_id", -1L);
            if (previousId >= 0L) {
                try { dm.remove(previousId); } catch (Exception ignored) { }
                if (watchingId == previousId) watchingId = -1L;
            }
            final long downloadId = dm.enqueue(request);
            prefs(activity).edit()
                    .remove("install_launched")
                    .remove("install_launched_id")
                    .putLong("download_id", downloadId)
                    .putString("download_version", version)
                    .putString("download_url", apkUrl)
                    .putString("download_file", fileName)
                    .apply();
            watchDownload(activity, dm, downloadId, version, apkUrl);
        } catch (Exception e) {
            showDownloadError(activity, apkUrl, version,
                    "Não consegui iniciar o download da atualização. "
                            + "Confira a internet e tente de novo.");
        }
    }

    /** Tela/aba de carregamento do download: progresso, tamanho,
     *  estado e erro claro, com tentar de novo. Fechar o aviso não
     *  cancela; voltar ao app reabre a tela no mesmo download. */
    private static void watchDownload(Activity activity, DownloadManager dm,
                                      long downloadId, String version, String apkUrl) {
        // tela de carregamento só p/ download atual válido
        if (!isValidVersion(currentVersion(activity))) return;
        if (UpdateCheckPolicy.shouldDiscardDownload(
                version, currentVersion(activity))) {
            discardDownload(activity, downloadId);
            return;
        }
        watchingId = downloadId;
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(
                activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        bar.setIndeterminate(true);
        final android.widget.TextView statusView = new android.widget.TextView(activity);
        statusView.setText("Preparando o download…");
        statusView.setTextSize(15.0f);
        final android.widget.TextView sizeView = new android.widget.TextView(activity);
        sizeView.setText("Salvando em Downloads");
        sizeView.setTextSize(13.0f);
        final AlertDialog[] holder = new AlertDialog[1];
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            android.widget.LinearLayout box = new android.widget.LinearLayout(activity);
            box.setOrientation(1);
            int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad / 2, pad, 0);
            box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            // foto de perfil comum e parada na espera do download
            if (activity instanceof MainActivity) {
                MainActivity host = (MainActivity) activity;
                android.view.View waitingAvatar =
                        host.avatarView(56, 24.0f);
                android.widget.LinearLayout.LayoutParams avatarLp =
                        new android.widget.LinearLayout.LayoutParams(
                                host.dp(56), host.dp(56));
                avatarLp.bottomMargin = pad / 2;
                box.addView(waitingAvatar, avatarLp);
            }
            box.addView(statusView);
            android.widget.LinearLayout.LayoutParams barLp =
                    new android.widget.LinearLayout.LayoutParams(-1, -2);
            barLp.topMargin = pad / 2;
            barLp.bottomMargin = pad / 2;
            box.addView(bar, barLp);
            box.addView(sizeView);
            holder[0] = dialog(activity)
                    .setTitle("Baixando VICTOR CRIA " + version)
                    .setView(box)
                    .setNegativeButton("Fechar (continua baixando)", null)
                    .setNeutralButton("Cancelar download", (d, w) -> {
                        discardDownload(activity, downloadId);
                    })
                    .show();
        });
        new Thread(() -> {
            int queryFailures = 0;
            long watchStarted = System.currentTimeMillis();
            while (watchingId == downloadId) {
                // sem polling eterno: Activity destruida ou 30min
                // de download pausado encerram; resume reassume
                if (activity.isDestroyed()
                        || System.currentTimeMillis() - watchStarted
                                > 30L * 60 * 1000) {
                    if (watchingId == downloadId) watchingId = -1L;
                    return;
                }
                try { Thread.sleep(1200L); } catch (InterruptedException e) { return; }
                int status = -1;
                int reason = 0;
                long done = -1L;
                long total = -1L;
                Uri localUri = null;
                try (Cursor c = dm.query(new DownloadManager.Query()
                        .setFilterById(downloadId))) {
                    if (c != null && c.moveToFirst()) {
                        status = c.getInt(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_STATUS));
                        reason = c.getInt(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_REASON));
                        done = c.getLong(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        total = c.getLong(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        String local = c.getString(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_LOCAL_URI));
                        if (local != null) localUri = Uri.parse(local);
                    }
                } catch (Exception ignored) { }
                // falha transitória de query não é "download sumiu"
                if (status == -1) queryFailures++; else queryFailures = 0;
                final int fStatus = status;
                final int fReason = reason;
                final long fDone = done;
                final long fTotal = total;
                activity.runOnUiThread(() -> {
                    int percent = UpdateCheckPolicy.downloadPercent(fDone, fTotal);
                    if (percent >= 0) {
                        bar.setIndeterminate(false);
                        bar.setProgress(percent);
                    }
                    statusView.setText(UpdateCheckPolicy.downloadStatusText(
                            fStatus, fReason)
                            + (percent >= 0 ? "  " + percent + "%" : ""));
                    sizeView.setText("Downloads · "
                            + UpdateCheckPolicy.formatBytes(Math.max(0L, fDone))
                            + " de " + UpdateCheckPolicy.formatBytes(fTotal));
                });
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    watchingId = -1L;
                    if (UpdateCheckPolicy.shouldDiscardDownload(
                            version, currentVersion(activity))) {
                        discardDownload(activity, downloadId);
                        activity.runOnUiThread(() -> {
                            if (holder[0] != null && holder[0].isShowing()) {
                                holder[0].dismiss();
                            }
                        });
                        return;
                    }
                    Uri apkUri = null;
                    try { apkUri = dm.getUriForDownloadedFile(downloadId); }
                    catch (Exception ignored) { }
                    if (apkUri == null) apkUri = localUri;
                    final Uri installUri = apkUri;
                    activity.runOnUiThread(() -> {
                        statusView.setText("Download concluído. Abrindo o instalador…");
                        bar.setIndeterminate(false);
                        bar.setProgress(100);
                        if (holder[0] != null && holder[0].isShowing()) holder[0].dismiss();
                        installDownloaded(activity, installUri, version);
                    });
                    return;
                }
                if (status == DownloadManager.STATUS_FAILED
                        || (status == -1 && UpdateCheckPolicy
                                .queryFailureIsFatal(queryFailures))) {
                    watchingId = -1L;
                    clearDownloadPrefs(prefs(activity));
                    final String message = status == -1
                            ? "O download sumiu do aparelho. Tente de novo."
                            : UpdateCheckPolicy.downloadErrorMessage(reason);
                    activity.runOnUiThread(() -> {
                        if (holder[0] != null && holder[0].isShowing()) holder[0].dismiss();
                        showDownloadError(activity, apkUrl, version, message);
                    });
                    return;
                }
            }
        }).start();
    }

    /** Erro claro na tela, com tentar de novo (nunca só um toast). */
    private static void showDownloadError(Activity activity, String apkUrl,
                                          String version, String message) {
        if (!isValidVersion(currentVersion(activity))) {
            toast(activity, message);
            return;
        }
        if (discardIfStale(activity, version)) return;
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                toast(activity, message);
                return;
            }
            dialog(activity)
                    .setTitle("Download da atualização")
                    .setMessage(message)
                    .setPositiveButton("Tentar de novo",
                            (d, w) -> downloadUpdate(activity, apkUrl, version))
                    .setNegativeButton("Fechar", null)
                    .show();
        });
    }

    /** Confere o APK baixado ANTES do instalador: pacote igual ao
     *  deste app e versionCode maior que o instalado, lidos do
     *  próprio arquivo (getPackageArchiveInfo sobre cópia em
     *  cache, pois Downloads público pode não ser legível por
     *  caminho). Sem conferir, nada instala "no escuro". */
    private static java.util.Set<String> certDigests(
            android.content.pm.PackageInfo info) {
        java.util.Set<String> out = new java.util.HashSet<>();
        try {
            android.content.pm.Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28
                    && info.signingInfo != null) {
                sigs = info.signingInfo.getApkContentsSigners();
            } else {
                sigs = info.signatures;
            }
            if (sigs == null) return out;
            java.security.MessageDigest md =
                    java.security.MessageDigest.getInstance("SHA-256");
            for (android.content.pm.Signature sig : sigs) {
                byte[] digest = md.digest(sig.toByteArray());
                StringBuilder hex = new StringBuilder();
                for (byte b : digest) hex.append(String.format(
                        java.util.Locale.ROOT, "%02x", b));
                out.add(hex.toString());
            }
        } catch (Exception ignored) { }
        return out;
    }

    private static boolean sameSigningCert(
            android.content.pm.PackageInfo archive,
            android.content.pm.PackageInfo installed) {
        java.util.Set<String> a = certDigests(archive);
        java.util.Set<String> b = certDigests(installed);
        return !a.isEmpty() && a.equals(b);
    }

    private static boolean verifyDownloadedApk(Activity activity, Uri apkUri) {
        java.io.File copy = null;
        try {
            String path = null;
            if (apkUri != null && "file".equals(apkUri.getScheme())) {
                path = apkUri.getPath();
            }
            if (path == null || !new java.io.File(path).isFile()) {
                if (apkUri == null) return false;
                copy = new java.io.File(activity.getCacheDir(),
                        "update-verify-" + System.nanoTime() + ".apk");
                try (java.io.InputStream in = activity.getContentResolver()
                        .openInputStream(apkUri);
                     java.io.FileOutputStream out =
                             new java.io.FileOutputStream(copy)) {
                    if (in == null) return false;
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                    out.getFD().sync();
                }
                path = copy.getAbsolutePath();
            }
            android.content.pm.PackageManager pm = activity.getPackageManager();
            int certFlags = Build.VERSION.SDK_INT >= 28
                    ? android.content.pm.PackageManager
                            .GET_SIGNING_CERTIFICATES
                    : android.content.pm.PackageManager.GET_SIGNATURES;
            android.content.pm.PackageInfo archive =
                    pm.getPackageArchiveInfo(path, certFlags);
            if (archive == null) return false;
            android.content.pm.PackageInfo installed =
                    pm.getPackageInfo(activity.getPackageName(),
                            certFlags);
            // mesma assinatura do app instalado, conferida aqui
            // (nao so no instalador): arquivo trocado em
            // Downloads nao passa nem para o prompt
            if (!sameSigningCert(archive, installed)) return false;
            long archiveCode = Build.VERSION.SDK_INT >= 28
                    ? archive.getLongVersionCode() : archive.versionCode;
            long installedCode = Build.VERSION.SDK_INT >= 28
                    ? installed.getLongVersionCode() : installed.versionCode;
            return UpdateCheckPolicy.apkAcceptable(archive.packageName,
                    archiveCode, activity.getPackageName(), installedCode);
        } catch (Exception e) {
            return false;
        } finally {
            if (copy != null) {
                try { copy.delete(); } catch (Exception ignored) { }
            }
        }
    }

    /** Dispara o instalador do Android sobre o APK em Downloads.
     *  A confirmação final é sempre do usuário, na tela do sistema.
     *  Lança uma vez por download: voltar ao app não relança. */
    private static void installDownloaded(Activity activity, Uri apkUri, String version) {
        if (!isValidVersion(currentVersion(activity))) {
            toast(activity, "Não consegui confirmar a versão instalada; nada foi instalado.");
            return;
        }
        if (discardIfStale(activity, version)) return;
        SharedPreferences p = prefs(activity);
        long downloadId = p.getLong("download_id", -1L);
        String file = p.getString("download_file",
                "VictorCria-" + version + ".apk");
        if (apkUri == null) {
            // sem URI não dá para conferir o arquivo: descarta o
            // registro com erro claro, nunca instala no escuro
            String apkUrl = p.getString("download_url", "");
            discardDownload(activity, downloadId);
            showDownloadError(activity, apkUrl, version,
                    "Não consegui conferir o arquivo baixado em Downloads ("
                            + file + "). Ele foi descartado; tente baixar de novo.");
            return;
        }
        // conferir copia o APK: fora da UI; lançar volta para a UI
        new Thread(() -> {
            boolean ok = verifyDownloadedApk(activity, apkUri);
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (!ok) {
                    String apkUrl = prefs(activity).getString("download_url", "");
                    discardDownload(activity, downloadId);
                    showDownloadError(activity, apkUrl, version,
                            "O arquivo baixado não é uma atualização válida deste app "
                                    + "(pacote ou versão não conferem) e foi descartado. "
                                    + "Tente baixar de novo.");
                    return;
                }
                launchInstaller(activity, apkUri, version, downloadId, file);
            });
        }).start();
    }

    private static void launchInstaller(Activity activity, Uri apkUri,
            String version, long downloadId, String file) {
        SharedPreferences p = prefs(activity);
        // marca ANTES de lançar: se o usuário cancelar/voltar, o
        // resume não relança o instalador em loop
        p.edit().putBoolean("install_launched", true)
                .putLong("install_launched_id", downloadId).apply();
        try {
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apkUri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(install);
        } catch (Exception e) {
            // não lançou de verdade: desmarca para poder tentar de novo
            p.edit().remove("install_launched")
                    .remove("install_launched_id").apply();
            toast(activity, "Atualização baixada em Downloads (" + file
                    + "). Toque no arquivo para instalar.");
        }
    }

    private static boolean isValidVersion(String v) {
        return UpdateCheckPolicy.isValidVersion(v);
    }

    static boolean isNewerVersion(String latest, String current) {
        return isNewer(latest, current);
    }

    private static boolean isNewer(String latest, String current) {
        return UpdateCheckPolicy.isNewerVersion(latest, current);
    }

    private static void toast(Activity a, String msg) {
        a.runOnUiThread(() -> android.widget.Toast.makeText(a, msg, android.widget.Toast.LENGTH_LONG).show());
    }
}
