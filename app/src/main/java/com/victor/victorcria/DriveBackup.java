package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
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
        public String md5Checksum;
    }

    // ---------- operação única + cancelamento ----------

    /** Single-flight do Drive: upload/download/lista nunca concorrem
     *  (nem entre contas) — dois toques não criam duas pastas, dois
     *  uploads nem corrida de token. */
    private static final java.util.concurrent.locks.ReentrantLock OPERATION_LOCK =
            new java.util.concurrent.locks.ReentrantLock();
    private static volatile boolean cancelRequested = false;
    private static volatile HttpURLConnection activeConnection = null;

    private static void lockOperation() throws IOException {
        if (!OPERATION_LOCK.tryLock()) {
            throw new IOException("Já tem uma operação no Drive em andamento.");
        }
        cancelRequested = false;
    }

    /** Cancela a operação em curso: marca a flag (checada entre blocos
     *  e leituras) e derruba a conexão ativa para não esperar timeout.
     *  Upload cancelado guarda a sessão p/ retomar depois; download
     *  guarda o parcial p/ continuar por Range. */
    public static void cancelCurrentOperation() {
        cancelRequested = true;
        HttpURLConnection c = activeConnection;
        if (c != null) {
            try { c.disconnect(); } catch (Exception ignored) { }
        }
    }

    public static boolean isOperationRunning() {
        return OPERATION_LOCK.isLocked();
    }

    private static void checkCancelled() throws IOException {
        if (cancelRequested) throw new IOException("Operação cancelada.");
    }

    private static void sleepCancellable(long ms) throws IOException {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            checkCancelled();
            try {
                Thread.sleep(Math.min(200, end - System.currentTimeMillis()));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Operação interrompida.");
            }
        }
        checkCancelled();
    }

    // ---------- contas salvas ----------

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Account> accounts(Context ctx) {
        List<Account> out = new ArrayList<>();
        try {
            String stored = prefs(ctx).getString("accounts", "[]");
            boolean legacyPlain = stored != null
                    && !SecretBox.isSealed(stored)
                    && stored.trim().length() > 2;
            String json = SecretBox.open(stored);
            if (json == null) return out;
            JSONArray arr = new JSONArray(json);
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
            // migracao: tokens antigos em claro regravam cifrados
            if (legacyPlain && !out.isEmpty()) {
                try { saveAccounts(ctx, out); }
                catch (Exception ignored) { }
            }
        } catch (Exception ignored) { }
        return out;
    }

    private static final Object ACCOUNTS_LOCK = new Object();

    /** Grava contas/tokens com commit conferido: falha propaga, nunca
     *  "conta salva" que some ao fechar o app. */
    private static void saveAccounts(Context ctx, List<Account> list)
            throws IOException {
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
            String sealed = SecretBox.seal(arr.toString());
            if (!prefs(ctx).edit().putString("accounts",
                    sealed != null ? sealed : arr.toString())
                    .commit()) {
                throw new IOException("Não consegui gravar a conta do Drive.");
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Não consegui gravar a conta do Drive.", e);
        }
    }

    public static String selectedEmail(Context ctx) {
        return prefs(ctx).getString("selected", "");
    }

    /** True se gravou (commit conferido); chamador antigo pode ignorar. */
    public static boolean selectAccount(Context ctx, String email) {
        return prefs(ctx).edit()
                .putString("selected", email == null ? "" : email).commit();
    }

    public static Account selectedAccount(Context ctx) {
        String sel = selectedEmail(ctx);
        List<Account> list = accounts(ctx);
        for (Account a : list) if (a.email.equals(sel)) return a;
        return list.isEmpty() ? null : list.get(0);
    }

    /** Remove a conta deste aparelho e tenta revogar o acesso no Google.
     *  A revogação (rede) roda FORA do lock das contas para não travar
     *  renovação de token de outra conta esperando timeout. */
    /** False se há operação em curso (remover a conta no meio de
     *  upload/download revogaria o token em uso) ou se gravar falhou.
     *  Segura a trava de operação durante a remoção p/ nenhuma começar
     *  no meio. */
    public static boolean removeAccount(Context ctx, String email) {
        if (!OPERATION_LOCK.tryLock()) return false;
        try {
            return removeAccountLocked(ctx, email);
        } finally {
            OPERATION_LOCK.unlock();
        }
    }

    private static boolean removeAccountLocked(Context ctx, String email) {
        Account gone;
        synchronized (ACCOUNTS_LOCK) {
            List<Account> list = accounts(ctx);
            gone = null;
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i).email.equals(email)) gone = list.remove(i);
            }
            try {
                saveAccounts(ctx, list);
            } catch (IOException e) {
                return false;
            }
            if (email != null && email.equals(selectedEmail(ctx))) {
                if (!selectAccount(ctx, list.isEmpty() ? "" : list.get(0).email)) {
                    return false;
                }
            }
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
        return true;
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
        byte[] stateRaw = new byte[24];
        new SecureRandom().nextBytes(stateRaw);
        String state = Base64.encodeToString(stateRaw,
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        if (!prefs(ctx).edit().putString("pending_verifier", verifier)
                .putString("pending_state", state).commit()) {
            throw new IOException(
                    "Não consegui preparar o login do Google. Tente de novo.");
        }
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
                + "&code_challenge_method=S256"
                + "&state=" + enc(state);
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
        // state anti-CSRF: redirect que não nasceu do nosso pedido é recusado
        String expectedState = prefs(ctx).getString("pending_state", "");
        String gotState = uri.getQueryParameter("state");
        if (expectedState.isEmpty() || gotState == null
                || !expectedState.equals(gotState)) {
            throw new IOException("Retorno de login não reconhecido. Tente adicionar a conta de novo.");
        }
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
        synchronized (ACCOUNTS_LOCK) {
            List<Account> list = accounts(ctx);
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i).email.equals(a.email)) {
                    if (a.refreshToken.isEmpty()) a.refreshToken = list.get(i).refreshToken;
                    list.remove(i);
                }
            }
            list.add(a);
            saveAccounts(ctx, list);
            if (!selectAccount(ctx, a.email)) {
                throw new IOException(
                        "Conta ligada, mas não consegui marcá-la como escolhida.");
            }
        }
        if (!prefs(ctx).edit().remove("pending_verifier")
                .remove("pending_state").commit()) {
            throw new IOException(
                    "Conta ligada, mas não consegui limpar o login pendente.");
        }
        return a.email;
    }

    private static String accessToken(Context ctx, Account a) throws Exception {
        return accessToken(ctx, a, false);
    }

    /** Token válido, renovando se preciso. Tudo sob o lock das contas:
     *  duas operações nunca renovam ao mesmo tempo nem uma sobrescreve
     *  o token novo da outra com a lista velha. force=true após um 401
     *  (token revogado/expirado antes da hora). */
    private static String accessToken(Context ctx, Account a, boolean force)
            throws Exception {
        synchronized (ACCOUNTS_LOCK) {
            // relê a conta salva: outro fluxo pode já ter renovado
            for (Account x : accounts(ctx)) {
                if (x.email.equals(a.email)) {
                    a.accessToken = x.accessToken;
                    a.expiresAt = x.expiresAt;
                    if (x.refreshToken != null && !x.refreshToken.isEmpty()) {
                        a.refreshToken = x.refreshToken;
                    }
                }
            }
            if (!force && a.accessToken != null && !a.accessToken.isEmpty()
                    && System.currentTimeMillis() < a.expiresAt - 60_000) {
                return a.accessToken;
            }
            return refreshAccessTokenLocked(ctx, a);
        }
    }

    private static String refreshAccessTokenLocked(Context ctx, Account a)
            throws Exception {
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
        if (a.accessToken.isEmpty()) throw new IOException("Não consegui renovar o acesso ao Drive.");
        List<Account> list = accounts(ctx);
        for (Account x : list) {
            if (x.email.equals(a.email)) { x.accessToken = a.accessToken; x.expiresAt = a.expiresAt; }
        }
        saveAccounts(ctx, list);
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

    /** Gera o ZIP no escopo escolhido e sobe para a pasta do app no Drive.
     *  Manual. Com senha (opcional), sobe cifrado: o ZIP em claro é
     *  validado antes de cifrar e o temporário em claro é apagado;
     *  a senha nunca é guardada (apagada aqui após o uso). */
    public static String uploadBackup(Context ctx, Account a, int scope,
                                      boolean leve, char[] password)
            throws Exception {
        lockOperation();
        try {
            return uploadBackupLocked(ctx, a, scope, leve, password);
        } finally {
            if (password != null) java.util.Arrays.fill(password, '\0');
            activeConnection = null;
            OPERATION_LOCK.unlock();
        }
    }

    /**
     * Upload resumível de verdade:
     * - ZIP gerado em temporário único, validado (validateBackupZip) e
     *   com MD5 calculado antes de qualquer envio;
     * - a sessão resumível fica guardada (prefs privadas, nunca em log)
     *   amarrada a conta+escopo+MD5+tamanho: se a rede cair, o app for
     *   fechado ou o usuário cancelar, o próximo "Salvar no Drive" do
     *   mesmo conteúdo pergunta ao Drive quanto já chegou (PUT
     *   Content-Range: bytes *​/total -> 308 + Range) e continua dali;
     * - erro transitório (rede, 429, 5xx) re-consulta o offset e tenta
     *   de novo com espera crescente, sem reenviar o que já chegou;
     * - só diz sucesso com a confirmação final do Drive conferindo
     *   tamanho e md5Checksum contra o arquivo local; divergiu, apaga
     *   o arquivo remoto divergente e avisa o erro.
     * Escopo drive.file basta (sessão resumível não pede escopo novo).
     */
    private static String uploadBackupLocked(Context ctx, Account a, int scope,
                                             boolean leve, char[] password)
            throws Exception {
        checkCancelled();
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        String suffix = scope == BackupUtil.SCOPE_MEDIA ? "-midias"
                : scope == BackupUtil.SCOPE_SITES ? "-sites" : (leve ? "-leve" : "");
        if (password != null && password.length > 0) suffix += "-protegido";
        String name = "victor-cria-backup" + suffix + "-" + stamp + ".zip";
        File tmp = new File(ctx.getCacheDir(),
                "drive-upload-" + System.currentTimeMillis() + ".zip");
        try {
            // exportBackup com senha já gera+valida em claro e cifra;
            // sem senha, valida aqui como sempre
            try (OutputStream out = new FileOutputStream(tmp)) {
                BackupUtil.exportBackup(ctx, out, scope, leve, password);
            }
            BackupUtil.validateBackupZip(tmp);
            long total = tmp.length();
            if (total <= 0) throw new IOException("Backup temporário vazio.");
            String localMd5 = FileUtil.md5Hex(tmp);
            checkCancelled();

            String session = reusableSession(ctx, a, scope, leve, total, localMd5);
            if (session != null) {
                // o nome no Drive é o da sessão original, não o de agora
                String savedName = prefs(ctx).getString("upload_name", "");
                if (savedName != null && !savedName.isEmpty()) name = savedName;
            }
            long sent = 0;
            if (session != null) {
                // sessão de tentativa anterior: quanto o Drive já tem?
                SessionStatus st = querySession(session, total);
                if (st.complete) {
                    verifyRemote(ctx, a, st.result, total, localMd5);
                    clearSession(ctx);
                    return name;
                }
                if (st.offset < 0) {
                    session = null; // expirada/inválida: abre outra
                    clearSession(ctx);
                } else {
                    sent = st.offset;
                }
            }
            if (session == null) {
                session = openUploadSession(ctx, a, name, total);
                if (!saveSession(ctx, a, scope, leve, total, localMd5, session, name)) {
                    throw new IOException("Não consegui guardar a sessão de envio do Drive.");
                }
                sent = 0;
            }

            int failures = 0;
            while (sent < total) {
                checkCancelled();
                int chunk = (int) Math.min(4L * 1024 * 1024, total - sent);
                // blocos intermediários: múltiplo de 256 KB (regra do Drive)
                if (sent + chunk < total) chunk -= chunk % (256 * 1024);
                byte[] buf = new byte[chunk];
                try (java.io.RandomAccessFile raf =
                             new java.io.RandomAccessFile(tmp, "r")) {
                    raf.seek(sent);
                    raf.readFully(buf);
                }
                try {
                    HttpURLConnection c = open(session, "PUT");
                    activeConnection = c;
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/zip");
                    c.setRequestProperty("Content-Range",
                            FileUtil.contentRange(sent, sent + chunk - 1, total));
                    c.setFixedLengthStreamingMode(chunk);
                    try (OutputStream out = c.getOutputStream()) {
                        out.write(buf);
                    }
                    int code = c.getResponseCode();
                    if (sent + chunk >= total && code >= 200 && code < 300) {
                        JSONObject res = new JSONObject(readAll(c));
                        verifyRemote(ctx, a, res, total, localMd5);
                        clearSession(ctx);
                        return name;
                    }
                    if (code == 308) {
                        long next = FileUtil.nextOffsetFromRangeHeader(
                                c.getHeaderField("Range"), total);
                        drainQuietly(c);
                        if (next < 0 || FileUtil.uploadMadeNoProgress(sent, next)) {
                            // 308 sem progresso (ou Range inválido) conta
                            // falha: repetir o mesmo PUT em laço nunca
                            // termina. Consulta o offset real e desiste
                            // depois do teto, guardando a sessão p/ retomar.
                            if (++failures > 5) {
                                throw new IOException("Drive parou de "
                                        + "confirmar o envio. Toque em Salvar "
                                        + "de novo para continuar de onde parou.");
                            }
                            sleepCancellable(Math.min(16_000, 1000L << failures));
                            SessionStatus st = querySession(session, total);
                            if (st.complete) {
                                verifyRemote(ctx, a, st.result, total, localMd5);
                                clearSession(ctx);
                                return name;
                            }
                            if (st.offset > sent) {
                                sent = st.offset;
                                failures = 0;
                            } else if (next > 0 && next < sent) {
                                sent = next; // Drive tem menos: volta, mas contou falha
                            }
                            continue;
                        }
                        sent = next;
                        failures = 0;
                        continue;
                    }
                    drainQuietly(c);
                    if (code == 404 || code == 410) {
                        // sessão morreu no meio: reabre e recomeça do zero
                        // (o conteúdo é o mesmo; nada foi confirmado)
                        clearSession(ctx);
                        session = openUploadSession(ctx, a, name, total);
                        if (!saveSession(ctx, a, scope, leve, total, localMd5, session, name)) {
                            throw new IOException("Não consegui guardar a sessão de envio do Drive.");
                        }
                        sent = 0;
                        if (++failures > 5) {
                            throw new IOException(
                                    "Drive encerrou a sessão de envio várias vezes.");
                        }
                        continue;
                    }
                    if (code == 429 || code >= 500) {
                        throw new IOException("transitório " + code);
                    }
                    throw new IOException("Drive interrompeu o envio (" + code + ").");
                } catch (IOException e) {
                    if (cancelRequested) throw new IOException("Operação cancelada.");
                    if (++failures > 5) throw e;
                    // não confia no que acha que enviou: pergunta ao Drive
                    sleepCancellable(Math.min(16_000, 1000L << failures));
                    SessionStatus st = querySession(session, total);
                    if (st.complete) {
                        verifyRemote(ctx, a, st.result, total, localMd5);
                        clearSession(ctx);
                        return name;
                    }
                    if (st.offset >= 0) {
                        sent = st.offset;
                    }
                    // offset desconhecido: mantém sent e o próximo PUT
                    // com Content-Range errado volta 308 com o Range real
                } finally {
                    activeConnection = null;
                }
            }
            // saiu do laço sem confirmação final: pergunta uma última vez
            SessionStatus st = querySession(session, total);
            if (st.complete) {
                verifyRemote(ctx, a, st.result, total, localMd5);
                clearSession(ctx);
                return name;
            }
            throw new IOException("Drive não confirmou o envio. "
                    + "Toque em Salvar de novo para continuar de onde parou.");
        } finally {
            tmp.delete();
        }
    }

    private static String openUploadSession(Context ctx, Account a, String name,
                                            long total) throws Exception {
        JSONObject meta = new JSONObject();
        meta.put("name", name);
        String folder = folderId(ctx, a);
        if (folder != null && !folder.isEmpty()) {
            meta.put("parents", new JSONArray().put(folder));
        }
        HttpURLConnection init = open(
                "https://www.googleapis.com/upload/drive/v3/files"
                        + "?uploadType=resumable&fields=id,name,size,md5Checksum",
                "POST");
        activeConnection = init;
        try {
            init.setRequestProperty("Authorization", "Bearer " + accessToken(ctx, a));
            init.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            init.setRequestProperty("X-Upload-Content-Type", "application/zip");
            init.setRequestProperty("X-Upload-Content-Length", String.valueOf(total));
            writeBytes(init, meta.toString().getBytes(StandardCharsets.UTF_8));
            int code = init.getResponseCode();
            String session = init.getHeaderField("Location");
            if (code == 401) {
                // token revogado antes da hora: renova uma vez e repete
                drainQuietly(init);
                return openUploadSessionRetry(ctx, a, meta, total);
            }
            if (code < 200 || code >= 300 || session == null || session.isEmpty()) {
                drainQuietly(init);
                throw new IOException("Drive não abriu a sessão de envio (" + code + ").");
            }
            drainQuietly(init);
            return session;
        } finally {
            activeConnection = null;
        }
    }

    private static String openUploadSessionRetry(Context ctx, Account a,
                                                 JSONObject meta, long total)
            throws Exception {
        HttpURLConnection init = open(
                "https://www.googleapis.com/upload/drive/v3/files"
                        + "?uploadType=resumable&fields=id,name,size,md5Checksum",
                "POST");
        activeConnection = init;
        try {
            init.setRequestProperty("Authorization",
                    "Bearer " + accessToken(ctx, a, true));
            init.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            init.setRequestProperty("X-Upload-Content-Type", "application/zip");
            init.setRequestProperty("X-Upload-Content-Length", String.valueOf(total));
            writeBytes(init, meta.toString().getBytes(StandardCharsets.UTF_8));
            int code = init.getResponseCode();
            String session = init.getHeaderField("Location");
            drainQuietly(init);
            if (code < 200 || code >= 300 || session == null || session.isEmpty()) {
                throw new IOException("Drive não abriu a sessão de envio (" + code + ").");
            }
            return session;
        } finally {
            activeConnection = null;
        }
    }

    private static class SessionStatus {
        boolean complete;
        long offset = -1; // -1 = sessão inválida/desconhecida
        JSONObject result;
    }

    /** Pergunta ao Drive quanto da sessão já chegou (protocolo oficial:
     *  PUT vazio com Content-Range: bytes *​/total). */
    private static SessionStatus querySession(String session, long total)
            throws Exception {
        SessionStatus st = new SessionStatus();
        HttpURLConnection c = open(session, "PUT");
        activeConnection = c;
        try {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Range", "bytes */" + total);
            c.setFixedLengthStreamingMode(0);
            try (OutputStream out = c.getOutputStream()) { /* vazio */ }
            int code = c.getResponseCode();
            if (code >= 200 && code < 300) {
                st.complete = true;
                st.offset = total;
                st.result = new JSONObject(readAll(c));
            } else if (code == 308) {
                st.offset = FileUtil.nextOffsetFromRangeHeader(
                        c.getHeaderField("Range"), total);
                drainQuietly(c);
            } else {
                drainQuietly(c);
                st.offset = -1;
            }
            return st;
        } finally {
            activeConnection = null;
        }
    }

    /** Confirmação final: id presente, tamanho e MD5 iguais ao local.
     *  Divergiu = apaga o remoto divergente e erro (nunca sucesso). */
    private static void verifyRemote(Context ctx, Account a, JSONObject res,
                                     long total, String localMd5) throws Exception {
        String id = res == null ? "" : res.optString("id", "");
        if (id.isEmpty()) throw new IOException("Drive não confirmou o envio.");
        long remoteSize = res.has("size") ? res.optLong("size", -1) : -1;
        String remoteMd5 = res.optString("md5Checksum", "");
        // tamanho E md5 presentes e iguais: confirmação sem eles não
        // prova que o arquivo no Drive é o backup local
        if (!FileUtil.remoteBackupMatches(remoteSize, total, remoteMd5, localMd5)) {
            try {
                HttpURLConnection del = open(
                        "https://www.googleapis.com/drive/v3/files/" + enc(id),
                        "DELETE");
                del.setRequestProperty("Authorization",
                        "Bearer " + accessToken(ctx, a));
                del.getResponseCode();
                drainQuietly(del);
            } catch (Exception ignored) { }
            throw new IOException("O arquivo no Drive não conferiu com o "
                    + "backup local (tamanho/checksum) e foi descartado. "
                    + "Tente salvar de novo.");
        }
    }

    // sessão guardada p/ retomar após queda/fechamento (URL da sessão é
    // credencial de envio: fica só nas prefs privadas, nunca em log)
    private static boolean saveSession(Context ctx, Account a, int scope,
                                    boolean leve, long total, String md5,
                                    String session, String name) {
        String sealedSession = SecretBox.seal(session);
        return prefs(ctx).edit()
                .putString("upload_session",
                        sealedSession != null ? sealedSession : session)
                .putString("upload_name", name)
                .putString("upload_account", a.email)
                .putInt("upload_scope", scope)
                .putBoolean("upload_leve", leve)
                .putLong("upload_total", total)
                .putString("upload_md5", md5)
                .putLong("upload_at", System.currentTimeMillis())
                .commit();
    }

    private static String reusableSession(Context ctx, Account a, int scope,
                                          boolean leve, long total, String md5) {
        SharedPreferences p = prefs(ctx);
        String session = SecretBox.open(
                p.getString("upload_session", ""));
        if (session == null || session.isEmpty()) return null;
        long age = System.currentTimeMillis() - p.getLong("upload_at", 0);
        boolean same = a.email.equals(p.getString("upload_account", ""))
                && p.getInt("upload_scope", -1) == scope
                && p.getBoolean("upload_leve", false) == leve
                && p.getLong("upload_total", -1) == total
                && md5.equals(p.getString("upload_md5", ""))
                && age >= 0 && age < 6L * 24 * 3600 * 1000; // sessão vive ~1 semana
        if (!same) {
            clearSession(ctx);
            return null;
        }
        return session;
    }

    private static boolean clearSession(Context ctx) {
        return prefs(ctx).edit()
                .remove("upload_session").remove("upload_name")
                .remove("upload_account")
                .remove("upload_scope").remove("upload_leve")
                .remove("upload_total").remove("upload_md5")
                .remove("upload_at")
                .commit();
    }

    public static List<DriveFile> listBackups(Context ctx, Account a) throws Exception {
        lockOperation();
        try {
            return listBackupsLocked(ctx, a);
        } finally {
            activeConnection = null;
            OPERATION_LOCK.unlock();
        }
    }

    private static List<DriveFile> listBackupsLocked(Context ctx, Account a)
            throws Exception {
        String q = "name contains 'victor-cria-backup' and trashed=false";
        List<DriveFile> out = new ArrayList<>();
        String pageToken = null;
        boolean refreshed = false;
        do {
            checkCancelled();
            String url = "https://www.googleapis.com/drive/v3/files?q=" + enc(q)
                    + "&fields=" + enc("nextPageToken,files(id,name,size,modifiedTime,md5Checksum)")
                    + "&orderBy=" + enc("modifiedTime desc") + "&pageSize=50"
                    + (pageToken == null ? "" : "&pageToken=" + enc(pageToken));
            HttpURLConnection c = open(url, "GET");
            activeConnection = c;
            JSONObject res;
            try {
                c.setRequestProperty("Authorization",
                        "Bearer " + accessToken(ctx, a, refreshed));
                if (c.getResponseCode() == 401 && !refreshed) {
                    drainQuietly(c);
                    refreshed = true;
                    continue;
                }
                res = new JSONObject(readAll(c));
            } finally {
                activeConnection = null;
            }
            JSONArray files = res.optJSONArray("files");
            if (files != null) for (int i = 0; i < files.length(); i++) {
                JSONObject o = files.optJSONObject(i);
                if (o == null) continue;
                DriveFile f = new DriveFile();
                f.id = o.optString("id");
                f.name = o.optString("name");
                f.size = o.optLong("size", 0);
                f.modifiedTime = o.optString("modifiedTime", "");
                f.md5Checksum = o.optString("md5Checksum", "");
                if (!f.id.isEmpty()) out.add(f);
            }
            pageToken = res.optString("nextPageToken", "");
            if (pageToken.isEmpty()) pageToken = null;
        } while (pageToken != null && out.size() < 500);
        return out;
    }

    /** Baixa o backup escolhido para um arquivo temporário e o devolve. */
    public static File downloadBackup(Context ctx, Account a, DriveFile f) throws Exception {
        lockOperation();
        try {
            return downloadBackupLocked(ctx, a, f);
        } finally {
            activeConnection = null;
            OPERATION_LOCK.unlock();
        }
    }

    /**
     * Download com retomada por Range: o parcial fica em
     * cache/drive-restore-<impressão>.part amarrado a id+tamanho+MD5+
     * modifiedTime; queda/cancelamento mantém o parcial e a próxima
     * tentativa pede só o que falta (Range: bytes=N-), conferindo o
     * Content-Range da resposta 206. Servidor que ignora Range (200)
     * recomeça do zero sem misturar. Só vira drive-restore.zip depois
     * de tamanho exato + MD5 conferidos; checksum errado apaga o
     * parcial e avisa — nunca entrega arquivo truncado p/ restaurar.
     */
    private static File downloadBackupLocked(Context ctx, Account a, DriveFile f)
            throws Exception {
        checkCancelled();
        if (f == null || f.id == null || f.id.isEmpty()) {
            throw new IOException("Backup do Drive sem identificação.");
        }
        if (f.size <= 0 || f.md5Checksum == null || f.md5Checksum.isEmpty()) {
            throw new IOException("Drive não informou tamanho/checksum "
                    + "desse backup; não vou baixar sem conferir.");
        }
        File cache = ctx.getCacheDir();
        long usable = cache.getUsableSpace();
        if (f.size > 0 && f.size > usable) {
            throw new IOException("Sem espaço livre para baixar esse backup.");
        }
        String fingerprint = fingerprint(f);
        File part = new File(cache, "drive-restore-" + fingerprint + ".part");
        File dest = new File(cache, "drive-restore.zip");
        if (part.exists() && f.size > 0 && part.length() > f.size) {
            part.delete(); // parcial maior que o arquivo: não é dele
        }
        int failures = 0;
        boolean refreshed = false;
        while (true) {
            checkCancelled();
            long have = part.exists() ? part.length() : 0;
            if (f.size > 0 && have == f.size) break; // já baixado inteiro
            HttpURLConnection c = open("https://www.googleapis.com/drive/v3/files/"
                    + enc(f.id) + "?alt=media", "GET");
            activeConnection = c;
            try {
                c.setRequestProperty("Authorization",
                        "Bearer " + accessToken(ctx, a, refreshed));
                if (have > 0) {
                    c.setRequestProperty("Range", "bytes=" + have + "-");
                }
                int code = c.getResponseCode();
                if (code == 401 && !refreshed) {
                    drainQuietly(c);
                    refreshed = true;
                    continue;
                }
                if (code == 416 && f.size > 0 && have == f.size) {
                    drainQuietly(c);
                    break;
                }
                boolean append;
                if (code == 206) {
                    if (!FileUtil.contentRangeMatches(
                            c.getHeaderField("Content-Range"), have, f.size)) {
                        drainQuietly(c);
                        part.delete();
                        throw new IOException("Drive respondeu um trecho "
                                + "inesperado; parcial descartado, tente de novo.");
                    }
                    append = have > 0;
                } else if (code >= 200 && code < 300) {
                    append = false; // ignorou o Range: recomeça limpo
                } else {
                    drainQuietly(c);
                    if (code == 429 || code >= 500) {
                        throw new IOException("transitório " + code);
                    }
                    throw new IOException("Drive respondeu " + code + " ao baixar.");
                }
                long cap = f.size > 0 ? f.size
                        : Math.max(1, cache.getUsableSpace()
                                - 32L * 1024 * 1024);
                try (InputStream in = c.getInputStream();
                     FileOutputStream out = new FileOutputStream(part, append)) {
                    long already = append ? have : 0;
                    long written = FileUtil.copyLimited(in, out,
                            Math.max(0, cap - already),
                            () -> cancelRequested);
                    out.flush();
                    out.getFD().sync();
                    if (f.size > 0 && already + written != f.size) {
                        throw new IOException("Download truncado ("
                                + (already + written) + " de " + f.size
                                + " bytes); toque de novo para continuar.");
                    }
                }
                break;
            } catch (IOException e) {
                if (cancelRequested) {
                    throw new IOException("Operação cancelada. "
                            + "O parcial ficou guardado para continuar depois.");
                }
                boolean transientErr = e.getMessage() != null
                        && (e.getMessage().startsWith("transitório")
                                || e.getMessage().startsWith("Download truncado"));
                if (!transientErr || ++failures > 5) throw e;
                sleepCancellable(Math.min(16_000, 1000L << failures));
                // volta ao laço: Range a partir do parcial atual
            } finally {
                activeConnection = null;
            }
        }
        // completo: confere tamanho e checksum antes de entregar
        if (!part.exists() || part.length() == 0) {
            part.delete();
            throw new IOException("Download vazio do Drive.");
        }
        if (f.size > 0 && part.length() != f.size) {
            throw new IOException("Download incompleto; toque de novo para continuar.");
        }
        if (f.md5Checksum != null && !f.md5Checksum.isEmpty()
                && !FileUtil.checksumMatches(f.md5Checksum, FileUtil.md5Hex(part))) {
            part.delete();
            throw new IOException("O backup baixado não conferiu o checksum "
                    + "do Drive e foi descartado. Tente baixar de novo.");
        }
        try {
            BackupUtil.validateBackupZip(part);
        } catch (Exception e) {
            part.delete(); // inválido não fica preso p/ próxima tentativa
            throw e;
        }
        FileUtil.atomicReplace(part, dest);
        return dest;
    }

    /** Impressão curta e segura p/ nome do parcial (sem id cru no nome). */
    private static String fingerprint(DriveFile f) throws Exception {
        String raw = f.id + "|" + f.size + "|" + f.modifiedTime + "|"
                + (f.md5Checksum == null ? "" : f.md5Checksum);
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(raw.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append(String.format(Locale.US, "%02x", digest[i]));
        }
        return sb.toString();
    }

    private static void drainQuietly(HttpURLConnection c) {
        try {
            InputStream in = c.getResponseCode() >= 400
                    ? c.getErrorStream() : c.getInputStream();
            if (in != null) {
                byte[] buf = new byte[8192];
                long total = 0;
                int n;
                while ((n = in.read(buf)) != -1 && total < 1024 * 1024) {
                    total += n;
                }
                in.close();
            }
        } catch (Exception ignored) { }
    }

    // ---------- HTTP util ----------

    private static HttpURLConnection open(String url, String method) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        if ("POST".equals(method) || "PUT".equals(method)) c.setDoOutput(true);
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
                char[] buf = new char[8192];
                int n;
                while ((n = r.read(buf)) != -1) {
                    sb.append(buf, 0, n);
                    if (sb.length() > 2 * 1024 * 1024) {
                        throw new IOException("Resposta do Google grande demais.");
                    }
                }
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
