package com.victor.victorcria;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Atualização pelo GitHub (a "Play Store" do VICTOR CRIA):
 * consulta a última Release do repositório; se a versão for maior que a
 * instalada, avisa e oferece baixar o APK novo, que instala POR CIMA do
 * antigo (mesma assinatura) mantendo todos os dados.
 * Troque USUARIO/REPOSITORIO pelo seu repositório no GitHub.
 */
public class UpdateUtil {
    public static final String GITHUB_REPO = "victoroliveiranegocio-sudo/victor-cria";
    // Segundo canal de atualização (Muse): arquivo JSON com
    // {"version":"1.6.7","apk":"https://.../VictorCria.apk"}.
    // Se um canal mudar de diretrizes ou sair do ar, o outro continua.
    public static final String MUSE_UPDATE_URL = "";
    private static volatile boolean checking = false;

    public static void checkForUpdate(Activity activity, boolean manual) {
        if (checking) {
            if (manual) toast(activity, "Já estou verificando atualizações…");
            return;
        }
        checking = true;
        if (GITHUB_REPO.startsWith("SEU-USUARIO")) {
            checking = false;
            if (manual) toast(activity, "Canal GitHub ainda não ligado: falta criar seu repositório e me passar o nome de usuário.");
            return;
        }
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest").openConnection();
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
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
                String current = activity.getPackageManager()
                        .getPackageInfo(activity.getPackageName(), 0).versionName;
                if (apkUrl != null && isNewer(tag, current)) {
                    String url = apkUrl;
                    if (!manual) {
                        UpdateCheckService.notifyUpdate(activity, tag,
                                current, url);
                    }
                    activity.runOnUiThread(() -> { if (activity.isFinishing() || activity.isDestroyed()) return; new AlertDialog.Builder(activity)
                            .setTitle("Atualização disponível 🎨")
                            .setMessage("Nova versão " + tag + " do VICTOR CRIA (você está na " + current + ").\n\nBaixar e instalar por cima? Seus dados, pastas e pranchetas ficam intactos.")
                            .setPositiveButton("Baixar atualização", (d, w) -> {
                                try {
                                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                                } catch (Exception e) {
                                    toast(activity, "Nenhum navegador encontrado para baixar. Link: " + url);
                                }
                            })
                            .setNegativeButton("Depois", null)
                            .show(); });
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
    private static volatile boolean checkingMuse = false;

    public static void checkMuseUpdate(Activity activity, boolean manual) {
        if (checkingMuse) {
            if (manual) toast(activity, "Já estou verificando atualizações…");
            return;
        }
        if (MUSE_UPDATE_URL.isEmpty()) {
            if (manual) toast(activity, "Canal Muse ainda não ligado: por enquanto as atualizações chegam por aqui no WhatsApp, com link direto.");
            return;
        }
        checkingMuse = true;
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(MUSE_UPDATE_URL).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line; while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject info = new JSONObject(sb.toString());
                String version = info.optString("version", "");
                String apk = info.optString("apk", "");
                String current = activity.getPackageManager()
                        .getPackageInfo(activity.getPackageName(), 0).versionName;
                if (!apk.isEmpty() && isNewer(version, current)) {
                    activity.runOnUiThread(() -> { if (activity.isFinishing() || activity.isDestroyed()) return; new AlertDialog.Builder(activity)
                            .setTitle("Atualização disponível 🎨")
                            .setMessage("Nova versão " + version + " do VICTOR CRIA pelo canal Muse (você está na " + current + "). Baixar e instalar por cima, sem perder dados?")
                            .setPositiveButton("Baixar atualização", (d, w) -> {
                                try {
                                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apk)));
                                } catch (Exception e) {
                                    toast(activity, "Nenhum navegador encontrado para baixar. Link: " + apk);
                                }
                            })
                            .setNegativeButton("Depois", null)
                            .show(); });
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
