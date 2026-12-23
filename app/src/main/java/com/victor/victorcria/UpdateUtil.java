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
                    if (manual) toast(activity, "Não consegui verificar atualizações agora.");
                    return;
                }
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line; while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject rel = new JSONObject(sb.toString());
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
                if (apkUrl != null && isNewer(tag, current)) {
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
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line; while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject info = new JSONObject(sb.toString());
                String version = info.optString("version", "");
                String apk = info.optString("apk", "");
                String current = currentVersion(activity);
                if (!apk.isEmpty() && isNewer(version, current)) {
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
            return v == null ? "0" : v;
        } catch (Exception e) { return "0"; }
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
        shownThisSession = version;
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (activity instanceof MainActivity
                    && ((MainActivity) activity).splashShowing) return;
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

    /** Baixa para Downloads em segundo plano e, ao terminar,
     *  dispara o instalador do Android. */
    static void downloadUpdate(Activity activity, String apkUrl, String version) {
        if (!trustedApkUrl(apkUrl)) {
            toast(activity, "Endereço de atualização não reconhecido; nada foi baixado.");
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
                    .setMessage("Para o VICTOR CRIA baixar e instalar a atualização sem "
                            + "navegador, o Android pede uma permissão única: permitir que "
                            + "este app instale apps. Toque em \"Abrir permissão\", ligue a "
                            + "chave e volte — o download continua sozinho.")
                    .setPositiveButton("Abrir permissão", (d, w) -> {
                        try {
                            activity.startActivity(new Intent(
                                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + activity.getPackageName())));
                        } catch (Exception e) {
                            toast(activity, "Não consegui abrir a permissão do Android.");
                        }
                    })
                    .setNegativeButton("Agora não", (d, w) -> prefs(activity).edit()
                            .remove("pending_apk_url").remove("pending_version").apply())
                    .show();
            return;
        }
        startDownload(activity, apkUrl, version);
    }

    /** Voltou da tela de permissão: continua o download pendente. */
    public static void resumePendingDownload(Activity activity) {
        SharedPreferences p = prefs(activity);
        String url = p.getString("pending_apk_url", "");
        String version = p.getString("pending_version", "");
        if (url == null || url.isEmpty()) return;
        if (Build.VERSION.SDK_INT >= 26
                && !activity.getPackageManager().canRequestPackageInstalls()) return;
        p.edit().remove("pending_apk_url").remove("pending_version").apply();
        startDownload(activity, url, version == null ? "" : version);
    }

    private static void startDownload(Activity activity, String apkUrl, String version) {
        try {
            DownloadManager dm = (DownloadManager)
                    activity.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                toast(activity, "Download indisponível neste aparelho.");
                return;
            }
            String fileName = "VictorCria-" + version + ".apk";
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(apkUrl));
            request.setTitle("VICTOR CRIA " + version);
            request.setDescription("Baixando atualização para a pasta Downloads");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, fileName);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            final long downloadId = dm.enqueue(request);
            prefs(activity).edit()
                    .putLong("download_id", downloadId)
                    .putString("download_version", version)
                    .apply();
            toast(activity, "Baixando a versão " + version + " para Downloads…");
            watchDownload(activity, dm, downloadId, version);
        } catch (Exception e) {
            toast(activity, "Não consegui iniciar o download da atualização.");
        }
    }

    /** Progresso dentro do app + instalador ao concluir. O download
     *  continua em segundo plano mesmo fechando o diálogo. */
    private static void watchDownload(Activity activity, DownloadManager dm,
                                      long downloadId, String version) {
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(
                activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        final AlertDialog[] holder = new AlertDialog[1];
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            holder[0] = dialog(activity)
                    .setTitle("Baixando VICTOR CRIA " + version)
                    .setMessage("Salvando em Downloads. Pode fechar este aviso: o download "
                            + "continua e, ao terminar, o Android pede sua confirmação "
                            + "para instalar por cima, sem perder dados.")
                    .setView(bar)
                    .setNegativeButton("Fechar aviso", null)
                    .setNeutralButton("Cancelar download", (d, w) -> {
                        try { dm.remove(downloadId); } catch (Exception ignored) { }
                    })
                    .show();
        });
        new Thread(() -> {
            while (true) {
                try { Thread.sleep(600L); } catch (InterruptedException e) { return; }
                int status = -1;
                int percent = -1;
                Uri localUri = null;
                try (Cursor c = dm.query(new DownloadManager.Query()
                        .setFilterById(downloadId))) {
                    if (c != null && c.moveToFirst()) {
                        status = c.getInt(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_STATUS));
                        long done = c.getLong(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        long total = c.getLong(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        if (total > 0) percent = (int) Math.min(100, done * 100 / total);
                        String local = c.getString(c.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_LOCAL_URI));
                        if (local != null) localUri = Uri.parse(local);
                    }
                } catch (Exception ignored) { }
                if (percent >= 0) {
                    final int p = percent;
                    activity.runOnUiThread(() -> bar.setProgress(p));
                }
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    Uri apkUri = null;
                    try { apkUri = dm.getUriForDownloadedFile(downloadId); }
                    catch (Exception ignored) { }
                    if (apkUri == null) apkUri = localUri;
                    final Uri installUri = apkUri;
                    activity.runOnUiThread(() -> {
                        if (holder[0] != null && holder[0].isShowing()) holder[0].dismiss();
                        installDownloaded(activity, installUri, version);
                    });
                    return;
                }
                if (status == DownloadManager.STATUS_FAILED || status == -1) {
                    activity.runOnUiThread(() -> {
                        if (holder[0] != null && holder[0].isShowing()) holder[0].dismiss();
                        toast(activity, "O download da atualização não concluiu. "
                                + "Confira a internet e tente de novo em Backup → "
                                + "Verificar atualização.");
                    });
                    return;
                }
            }
        }).start();
    }

    /** Dispara o instalador do Android sobre o APK em Downloads.
     *  A confirmação final é sempre do usuário, na tela do sistema. */
    private static void installDownloaded(Activity activity, Uri apkUri, String version) {
        if (apkUri == null) {
            toast(activity, "Atualização baixada em Downloads (VictorCria-" + version
                    + ".apk). Toque no arquivo para instalar.");
            return;
        }
        try {
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apkUri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(install);
        } catch (Exception e) {
            toast(activity, "Atualização baixada em Downloads (VictorCria-" + version
                    + ".apk). Toque no arquivo para instalar.");
        }
    }

    private static boolean isValidVersion(String v) {
        if (v == null || v.trim().isEmpty()) return false;
        try {
            for (String p : v.trim().split("[-+]")[0].split("\\.")) {
                Integer.parseInt(p.trim());
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean isNewerVersion(String latest, String current) {
        return isNewer(latest, current);
    }

    private static boolean isNewer(String latest, String current) {
        try {
            if (latest == null || latest.trim().isEmpty()) return false;
            if (current == null || current.trim().isEmpty()) current = "0";
            String[] a = latest.trim().split("[-+]")[0].split("\\.");
            String[] b = current.trim().split("[-+]")[0].split("\\.");
            for (int i = 0; i < Math.max(a.length, b.length); i++) {
                int x = i < a.length ? Integer.parseInt(a[i].trim()) : 0;
                int y = i < b.length ? Integer.parseInt(b[i].trim()) : 0;
                if (x != y) return x > y;
            }
        } catch (Exception ignored) { }
        return false;
    }

    private static void toast(Activity a, String msg) {
        a.runOnUiThread(() -> android.widget.Toast.makeText(a, msg, android.widget.Toast.LENGTH_LONG).show());
    }
}
