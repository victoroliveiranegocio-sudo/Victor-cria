package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Backup em nuvem no Google Drive, com VÁRIAS contas Google.
 *
 * Fluxo: OAuth 2.0 (Authorization Code + PKCE) aberto no navegador do
 * celular; o Google devolve para com.victor.victorcria.novo:/oauth2redirect
 * (intent-filter no AndroidManifest). Escopo mínimo: drive.file — o app só
 * enxerga os arquivos que ele mesmo criou no Drive da conta.
 *
 * Client ID (tipo Android) já configurado abaixo, criado no Google
 * Cloud Console para o
 * pacote com.victor.victorcria.novo com a impressão digital SHA-1 da chave
 * definitiva (6A:68:34:2F:23:6B:3D:DB:D4:AA:DF:D2:2C:F0:F7:29:68:6C:55:C4),
 * com a Drive API ativada. No cliente Android, em Advanced Settings, é
 * preciso MARCAR "Enable Custom URI Scheme" (vem desligado p/ clientes
 * novos) e a tela de consentimento deve ser PUBLICADA (In production),
 * senão o refresh token expira em 7 dias no modo Testing.
 * Se CLIENT_ID voltar a ficar vazio, isConfigured() é false e a aba
 * Backup avisa honestamente que a nuvem não está configurada.
 *
 * Tokens ficam em SharedPreferences próprias ("victorcria_drive"), que NÃO
 * entram no ZIP de backup (BackupUtil só exporta victorcria/victorcria_ui).
 * Nada é automático: upload/download só por toque do usuário.
 */
public class DriveBackup {

    /** OAuth Client ID (Android) do Google Cloud Console (projeto victor-cria). */
    public static final String CLIENT_ID = "891206236956-3m65igrhhvv8r9jm077dccj8q9sf6nr3.apps.googleusercontent.com";

    private static final String REDIRECT_URI = "com.victor.victorcria.novo:/oauth2redirect";
    private static final String SCOPE = "openid email https://www.googleapis.com/auth/drive.file";
    private static final String PREFS = "victorcria_drive";
    private static final String FOLDER_NAME = "VICTOR CRIA Backup";

    public static boolean isConfigured() {
        return CLIENT_ID != null && CLIENT_ID.trim().length() > 10
                && CLIENT_ID.contains(".apps.googleusercontent.com");
    }

    public static class Account {
        public String email;
        public String refreshToken;
        public String accessToken;
        public long expiresAt; // epoch ms
    }

    public static class DriveFile {
        public String id;
        public String name;
        public long size;
        public String modifiedTime;
    }

    // ---------- contas salvas ----------

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Account> accounts(Context ctx) {
        List<Account> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(ctx).getString("accounts", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || o.optString("email").isEmpty()) continue;
                Account a = new Account();
                a.email = o.optString("email");
                a.refreshToken = o.optString("refresh", "");
                a.accessToken = o.optString("access", "");
                a.expiresAt = o.optLong("expires", 0);
                out.add(a);
            }
        } catch (Exception ignored) { }
        return out;
    }

    private static final Object ACCOUNTS_LOCK = new Object();

    private static void saveAccounts(Context ctx, List<Account> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Account a : list) {
                JSONObject o = new JSONObject();
                o.put("email", a.email);
                o.put("refresh", a.refreshToken == null ? "" : a.refreshToken);
                o.put("access", a.accessToken == null ? "" : a.accessToken);
                o.put("expires", a.expiresAt);
                arr.put(o);
            }
            // commit (não apply): se o Android matar o app logo depois do
            // login no navegador, as contas/tokens não podem se perder
            prefs(ctx).edit().putString("accounts", arr.toString()).commit();
        } catch (Exception ignored) { }
    }

    public static String selectedEmail(Context ctx) {
        return prefs(ctx).getString("selected", "");
    }

    public static void selectAccount(Context ctx, String email) {
        prefs(ctx).edit().putString("selected", email == null ? "" : email).apply();
    }

    public static Account selectedAccount(Context ctx) {
        String sel = selectedEmail(ctx);
        List<Account> list = accounts(ctx);
        for (Account a : list) if (a.email.equals(sel)) return a;
        return list.isEmpty() ? null : list.get(0);
    }

    /** Remove a conta deste aparelho e tenta revogar o acesso no Google. */
    public static void removeAccount(Context ctx, String email) {
        synchronized (ACCOUNTS_LOCK) { removeAccountLocked(ctx, email); }
    }

    private static void removeAccountLocked(Context ctx, String email) {
        List<Account> list = accounts(ctx);
        Account gone = null;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).email.equals(email)) gone = list.remove(i);
        }
        saveAccounts(ctx, list);
        if (email != null && email.equals(selectedEmail(ctx))) {
            selectAccount(ctx, list.isEmpty() ? "" : list.get(0).email);
        }
        if (gone != null) {
            String token = gone.refreshToken != null && !gone.refreshToken.isEmpty()
                    ? gone.refreshToken : gone.accessToken;
            if (token != null && !token.isEmpty()) {
                try {
                    HttpURLConnection c = open("https://oauth2.googleapis.com/revoke", "POST");
                    writeForm(c, "token=" + enc(token));
                    readAll(c);
                } catch (Exception ignored) { }
            }
        }
    }

    // ---------- OAuth (navegador + PKCE) ----------

    /** URL de autorização; guarde o verifier para a troca do código. */
    public static String authorizationUrl(Context ctx) throws Exception {
        byte[] raw = new byte[48];
        new SecureRandom().nextBytes(raw);
        String verifier = Base64.encodeToString(raw,
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        // commit (não apply): o login abre o navegador e o Android pode
        // matar o app em segundo plano; sem o verifier gravado em disco,
        // a troca do código na volta falharia
        prefs(ctx).edit().putString("pending_verifier", verifier).commit();
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.getBytes(StandardCharsets.US_ASCII));
        String challenge = Base64.encodeToString(digest,
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + enc(CLIENT_ID.trim())
                + "&redirect_uri=" + enc(REDIRECT_URI)
                + "&response_type=code"
                + "&scope=" + enc(SCOPE)
                + "&access_type=offline"
                + "&prompt=" + enc("consent select_account")
                + "&code_challenge=" + enc(challenge)
                + "&code_challenge_method=S256";
    }

    public static boolean isRedirect(Uri uri) {
        // redirect do Google p/ custom scheme usa UMA barra:
        // com.victor.victorcria.novo:/oauth2redirect -> host nulo, path /oauth2redirect
        return uri != null && "com.victor.victorcria.novo".equals(uri.getScheme())
                && "/oauth2redirect".equals(uri.getPath());
    }

    /** Troca o código do redirect por tokens e salva a conta. Retorna o e-mail. */
    public static String handleRedirect(Context ctx, Uri uri) throws Exception {
        String error = uri.getQueryParameter("error");
        if (error != null) throw new IOException("Login cancelado/recusado: " + error);
        String code = uri.getQueryParameter("code");
        if (code == null || code.isEmpty()) throw new IOException("Google não devolveu o código de login.");
        String verifier = prefs(ctx).getString("pending_verifier", "");
        HttpURLConnection c = open("https://oauth2.googleapis.com/token", "POST");
        writeForm(c, "client_id=" + enc(CLIENT_ID.trim())
                + "&code=" + enc(code)
                + "&code_verifier=" + enc(verifier)
                + "&grant_type=authorization_code"
                + "&redirect_uri=" + enc(REDIRECT_URI));
        JSONObject tok = new JSONObject(readAll(c));
        Account a = new Account();
        a.accessToken = tok.optString("access_token", "");
        a.refreshToken = tok.optString("refresh_token", "");
        a.expiresAt = System.currentTimeMillis() + tok.optLong("expires_in", 3600) * 1000L;
        if (a.accessToken.isEmpty()) throw new IOException("Google não devolveu o token de acesso.");
        // e-mail da conta autorizada
        HttpURLConnection u = open("https://openidconnect.googleapis.com/v1/userinfo", "GET");
        u.setRequestProperty("Authorization", "Bearer " + a.accessToken);
        JSONObject info = new JSONObject(readAll(u));
        a.email = info.optString("email", "");
        if (a.email.isEmpty()) throw new IOException("Não consegui ler o e-mail da conta Google.");
        List<Account> list = accounts(ctx);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).email.equals(a.email)) {
                if (a.refreshToken.isEmpty()) a.refreshToken = list.get(i).refreshToken;
                list.remove(i);
            }
        }
        list.add(a);
        saveAccounts(ctx, list);
        selectAccount(ctx, a.email);
        prefs(ctx).edit().remove("pending_verifier").apply();
        return a.email;
    }

    private static String accessToken(Context ctx, Account a) throws Exception {
        if (a.accessToken != null && !a.accessToken.isEmpty()
                && System.currentTimeMillis() < a.expiresAt - 60_000) {
            return a.accessToken;
        }
        if (a.refreshToken == null || a.refreshToken.isEmpty()) {
            throw new IOException("Sessão da conta " + a.email + " expirou. Adicione a conta de novo.");
        }
        HttpURLConnection c = open("https://oauth2.googleapis.com/token", "POST");
        writeForm(c, "client_id=" + enc(CLIENT_ID.trim())
                + "&refresh_token=" + enc(a.refreshToken)
                + "&grant_type=refresh_token");
        JSONObject tok = new JSONObject(readAll(c));
        a.accessToken = tok.optString("access_token", "");
        a.expiresAt = System.currentTimeMillis() + tok.optLong("expires_in", 3600) * 1000L;
        List<Account> list = accounts(ctx);
        for (Account x : list) {
            if (x.email.equals(a.email)) { x.accessToken = a.accessToken; x.expiresAt = a.expiresAt; }
        }
        saveAccounts(ctx, list);
        if (a.accessToken.isEmpty()) throw new IOException("Não consegui renovar o acesso ao Drive.");
        return a.accessToken;
    }

    // ---------- Drive API REST ----------

    private static String folderId(Context ctx, Account a) throws Exception {
        String q = "name='" + FOLDER_NAME + "' and mimeType='application/vnd.google-apps.folder'"
                + " and trashed=false";
        HttpURLConnection c = open("https://www.googleapis.com/drive/v3/files?q=" + enc(q)
                + "&fields=" + enc("files(id,name)"), "GET");
        c.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
        JSONArray files = new JSONObject(readAll(c)).optJSONArray("files");
        if (files != null && files.length() > 0) return files.optJSONObject(0).optString("id");
        HttpURLConnection p = open("https://www.googleapis.com/drive/v3/files?fields=id", "POST");
        p.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
        p.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        JSONObject meta = new JSONObject();
        meta.put("name", FOLDER_NAME);
        meta.put("mimeType", "application/vnd.google-apps.folder");
        writeBytes(p, meta.toString().getBytes(StandardCharsets.UTF_8));
        return new JSONObject(readAll(p)).optString("id");
    }

    /** Gera o ZIP no escopo escolhido e sobe para a pasta do app no Drive. Manual. */
    public static String uploadBackup(Context ctx, Account a, int scope, boolean leve)
            throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        String suffix = scope == BackupUtil.SCOPE_MEDIA ? "-midias"
                : scope == BackupUtil.SCOPE_SITES ? "-sites" : (leve ? "-leve" : "");
        String name = "victor-cria-backup" + suffix + "-" + stamp + ".zip";
        File tmp = new File(ctx.getCacheDir(), name);
        try {
            try (OutputStream out = new FileOutputStream(tmp)) {
                BackupUtil.exportBackup(ctx, out, scope, leve);
            }
            JSONObject meta = new JSONObject();
            meta.put("name", name);
            String folder = folderId(ctx, a);
            if (folder != null && !folder.isEmpty()) meta.put("parents", new JSONArray().put(folder));
            // upload resumivel (o multipart do Drive aceita so ~5 MB, e o
            // backup completo com midias passa disso): abre a sessao e
            // envia em blocos de 8 MB com Content-Range
            HttpURLConnection init = open(
                    "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name",
                    "POST");
            init.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
            init.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            init.setRequestProperty("X-Upload-Content-Type", "application/zip");
            init.setRequestProperty("X-Upload-Content-Length", String.valueOf(tmp.length()));
            writeBytes(init, meta.toString().getBytes(StandardCharsets.UTF_8));
            int initCode = init.getResponseCode();
            String session = init.getHeaderField("Location");
            if (initCode < 200 || initCode >= 300 || session == null || session.isEmpty()) {
                throw new IOException("Drive não abriu a sessão de envio (" + initCode + ").");
            }
            long total = tmp.length();
            if (total <= 0) throw new IOException("Backup temporario vazio.");
            long sent = 0;
            byte[] buf = new byte[8 * 1024 * 1024];
            try (InputStream in = new FileInputStream(tmp)) {
                while (sent < total) {
                    int chunk = (int) Math.min(buf.length, total - sent);
                    int read = 0;
                    while (read < chunk) {
                        int n = in.read(buf, read, chunk - read);
                        if (n < 0) break;
                        read += n;
                    }
                    if (read <= 0) throw new IOException("Falha ao ler o backup temporario.");
                    HttpURLConnection c = open(session, "PUT");
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/zip");
                    c.setRequestProperty("Content-Range",
                            "bytes " + sent + "-" + (sent + read - 1) + "/" + total);
                    c.setFixedLengthStreamingMode(read);
                    try (OutputStream out = c.getOutputStream()) { out.write(buf, 0, read); }
                    int code = c.getResponseCode();
                    sent += read;
                    if (sent >= total) {
                        JSONObject res = new JSONObject(readAll(c));
                        if (res.optString("id").isEmpty()) {
                            throw new IOException("Drive não confirmou o envio.");
                        }
                    } else if (code != 308) {
                        throw new IOException("Drive interrompeu o envio (" + code + ").");
                    }
                }
            }
            return name;
        } finally {
            tmp.delete();
        }
    }

    public static List<DriveFile> listBackups(Context ctx, Account a) throws Exception {
        String q = "name contains 'victor-cria-backup' and trashed=false";
        List<DriveFile> out = new ArrayList<>();
        String pageToken = null;
        do {
            String url = "https://www.googleapis.com/drive/v3/files?q=" + enc(q)
                    + "&fields=" + enc("nextPageToken,files(id,name,size,modifiedTime)")
                    + "&orderBy=" + enc("modifiedTime desc") + "&pageSize=50"
                    + (pageToken == null ? "" : "&pageToken=" + enc(pageToken));
            HttpURLConnection c = open(url, "GET");
            c.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
            JSONObject res = new JSONObject(readAll(c));
            JSONArray files = res.optJSONArray("files");
            if (files != null) for (int i = 0; i < files.length(); i++) {
                JSONObject o = files.optJSONObject(i);
                if (o == null) continue;
                DriveFile f = new DriveFile();
                f.id = o.optString("id");
                f.name = o.optString("name");
                f.size = o.optLong("size", 0);
                f.modifiedTime = o.optString("modifiedTime", "");
                out.add(f);
            }
            pageToken = res.optString("nextPageToken", "");
            if (pageToken.isEmpty()) pageToken = null;
        } while (pageToken != null && out.size() < 500);
        return out;
    }

    /** Baixa o backup escolhido para um arquivo temporário e o devolve. */
    public static File downloadBackup(Context ctx, Account a, DriveFile f) throws Exception {
        HttpURLConnection c = open("https://www.googleapis.com/drive/v3/files/"
                + enc(f.id) + "?alt=media", "GET");
        c.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
        int code = c.getResponseCode();
        if (code < 200 || code >= 300) throw new IOException("Drive respondeu " + code + " ao baixar.");
        File tmp = new File(ctx.getCacheDir(), "drive-restore.zip");
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[64 * 1024]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        return tmp;
    }

    // ---------- HTTP util ----------

    private static HttpURLConnection open(String url, String method) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        if ("POST".equals(method)) c.setDoOutput(true);
        return c;
    }

    private static String enc(String s) throws Exception {
        return URLEncoder.encode(s == null ? "" : s, "UTF-8");
    }

    private static void writeForm(HttpURLConnection c, String form) throws Exception {
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        writeBytes(c, form.getBytes(StandardCharsets.UTF_8));
    }

    private static void writeBytes(HttpURLConnection c, byte[] bytes) throws Exception {
        try (OutputStream out = c.getOutputStream()) { out.write(bytes); }
    }

    private static String readAll(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (in != null) {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
        }
        if (code < 200 || code >= 300) {
            String body = sb.toString();
            if (body.length() > 300) body = body.substring(0, 300);
            throw new IOException("Google respondeu " + code + ": " + body);
        }
        return sb.toString();
    }
}
