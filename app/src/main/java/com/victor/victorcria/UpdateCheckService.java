package com.victor.victorcria;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Aviso de atualização na barra de notificações, SEM segundo
 * plano: só quando o app abre e a checagem acha versão maior
 * que a instalada. Tocar abre o download do APK, que instala
 * por cima mantendo os dados.
 */
final class UpdateCheckService {
    private UpdateCheckService() { }

    static final String CHANNEL_ID = "atualizacoes";
    static final int NOTIFICATION_ID = 1701;

    static void checkAndNotify(Context ctx) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(
                    "https://api.github.com/repos/"
                            + UpdateUtil.GITHUB_REPO
                            + "/releases/latest").openConnection();
            conn.setRequestProperty("Accept",
                    "application/vnd.github+json");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            JSONObject rel = new JSONObject(sb.toString());
            String tagRaw = rel.optString("tag_name", "").trim();
            String tag = tagRaw.toLowerCase(java.util.Locale.ROOT)
                    .startsWith("v") ? tagRaw.substring(1) : tagRaw;
            String apkUrl = null;
            JSONArray assets = rel.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.optString("name").equalsIgnoreCase(
                            "app-release.apk")) {
                        apkUrl = a.optString("browser_download_url");
                        break;
                    }
                }
            }
            String current = ctx.getPackageManager()
                    .getPackageInfo(ctx.getPackageName(), 0).versionName;
            if (apkUrl == null || apkUrl.isEmpty()
                    || !UpdateUtil.isNewerVersion(tag, current)) {
                return;
            }
            SharedPreferences prefs = ctx.getSharedPreferences(
                    "victorcria_updates", Context.MODE_PRIVATE);
            if (tag.equals(prefs.getString("notified_version", ""))) {
                return; // já avisou desta versão
            }
            if (notifyUpdate(ctx, tag, current, apkUrl)) {
                prefs.edit().putString("notified_version", tag)
                        .apply();
            }
        } catch (Exception ignored) { }
    }

    static boolean notifyUpdate(Context ctx, String tag,
                                String current, String apkUrl) {
        try {
            NotificationManager manager = (NotificationManager) ctx
                    .getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return false;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID, "Atualizações do app",
                        NotificationManager.IMPORTANCE_DEFAULT);
                channel.setDescription(
                        "Avisa quando sai versão nova do VICTOR CRIA");
                manager.createNotificationChannel(channel);
            }
            if (Build.VERSION.SDK_INT >= 33
                    && ctx.checkSelfPermission(
                            "android.permission.POST_NOTIFICATIONS")
                            != android.content.pm.PackageManager
                                    .PERMISSION_GRANTED) {
                return false;
            }
            Intent open = new Intent(Intent.ACTION_VIEW,
                    Uri.parse(apkUrl));
            PendingIntent pending = PendingIntent.getActivity(ctx, 0,
                    open, PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, CHANNEL_ID)
                    : new Notification.Builder(ctx);
            Notification notification = builder
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Atualização do VICTOR CRIA 🎨")
                    .setContentText("Versão " + tag
                            + " disponível (você está na " + current
                            + "). Toque para baixar e instalar por cima.")
                    .setStyle(new Notification.BigTextStyle().bigText(
                            "Versão " + tag + " disponível (você está "
                                    + "na " + current + "). Toque para "
                                    + "baixar e instalar por cima — "
                                    + "seus dados ficam intactos."))
                    .setContentIntent(pending)
                    .setAutoCancel(true)
                    .build();
            manager.notify(NOTIFICATION_ID, notification);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
