package com.victor.victorcria;

/** Quando o aviso interno de atualização aparece: ao abrir o app e
 *  também com o app em uso (checagem periódica), sem repetir o
 *  mesmo pop-up na mesma sessão nem insistir depois de "Depois"
 *  (adiamento de 24 h por versão). Verificação manual sempre
 *  mostra o resultado. Lógica pura, testável sem Android. */
final class UpdateCheckPolicy {
    private UpdateCheckPolicy() { }

    static final long SNOOZE_MS = 24L * 60L * 60L * 1000L;
    static final long AUTO_INTERVAL_MS = 30L * 60L * 1000L;
    static final long AUTO_MIN_GAP_MS = 15L * 60L * 1000L;

    /** Checagem automática pode ir à rede agora? A primeira depois
     *  de abrir sempre pode; as seguintes respeitam o respiro. */
    static boolean autoCheckDue(long nowMs, long lastCheckMs, boolean firstAfterOpen) {
        if (firstAfterOpen || lastCheckMs <= 0L) return true;
        return nowMs - lastCheckMs >= AUTO_MIN_GAP_MS;
    }

    /** Informes da release limpos para o topo do pop-up. */
    static String cleanReleaseNotes(String body) {
        if (body == null) return "";
        String text = body.replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("(?m)^\\s*[-*]\\s+", "• ")
                .trim();
        if (text.length() > 1200) text = text.substring(0, 1200).trim() + "…";
        return text;
    }

    /** Percentual do download (0..100); -1 sem tamanho conhecido. */
    static int downloadPercent(long doneBytes, long totalBytes) {
        if (totalBytes <= 0L || doneBytes < 0L) return -1;
        return (int) Math.min(100L, doneBytes * 100L / totalBytes);
    }

    /** Tamanho legível para a tela de carregamento. */
    static String formatBytes(long bytes) {
        if (bytes < 0L) return "?";
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(java.util.Locale.ROOT, "%.0f KB", kb);
        return String.format(java.util.Locale.ROOT, "%.1f MB", kb / 1024.0);
    }

    /** Motivo do DownloadManager em linguagem clara (códigos
     *  ERROR_* e PAUSED_* do Android), para a tela de erro. */
    static String downloadErrorMessage(int reason) {
        switch (reason) {
            case 1001: return "Erro no arquivo baixado. Tente de novo.";
            case 1002: return "Sem conexão durante o download. Confira a internet e tente de novo.";
            case 1004: return "O servidor recusou o download (HTTP). Tente de novo em instantes.";
            case 1005: return "Download interrompido. Tente de novo.";
            case 1006: return "Sem espaço no celular para salvar em Downloads.";
            case 1007: return "O aparelho não conseguiu salvar em Downloads.";
            case 1008: return "Já havia um arquivo com esse nome em Downloads.";
            case 1009: return "Não foi possível retomar o download. Tente de novo.";
            case 1010: return "Não consegui salvar em Downloads (permissão do aparelho).";
            default: return "O download não concluiu (código " + reason + "). Confira a internet e tente de novo.";
        }
    }

    /** Estado do download em linguagem clara para a tela. */
    static String downloadStatusText(int status, int reason) {
        switch (status) {
            case 1: return "Aguardando para começar…";
            case 2: return "Baixando…";
            case 4: return reason == 2
                    ? "Pausado: esperando conexão."
                    : "Pausado pelo aparelho. Retoma sozinho.";
            case 8: return "Download concluído.";
            case 16: return downloadErrorMessage(reason);
            default: return "Preparando o download…";
        }
    }

    /** Compara versões "x.y.z": -1/0/1; inválida vale como 0,
     *  nunca como novidade. */
    static int compareVersions(String a, String b) {
        int[] x = parseVersion(a);
        int[] y = parseVersion(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xv = i < x.length ? x[i] : 0;
            int yv = i < y.length ? y[i] : 0;
            if (xv != yv) return xv > yv ? 1 : -1;
        }
        return 0;
    }

    private static int[] parseVersion(String v) {
        if (v == null || v.trim().isEmpty()) return new int[0];
        String[] parts = v.trim().split("[-+]")[0].split("\\.");
        int[] out = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                out[i] = Integer.parseInt(parts[i].trim());
                if (out[i] < 0) return new int[0];
            }
        } catch (Exception e) {
            return new int[0];
        }
        return out;
    }

    static boolean isValidVersion(String v) {
        int[] parsed = parseVersion(v);
        if (parsed.length == 0) return false;
        for (int part : parsed) if (part > 0) return true;
        return false; // "0"/"0.0.0" é falha de leitura, não versão
    }

    static boolean isNewerVersion(String latest, String current) {
        // falha fechado: sem saber a versão instalada de verdade,
        // nada é "mais novo" (currentVersion falhando valia "0" e
        // qualquer release virava atualização)
        return isValidVersion(latest) && isValidVersion(current)
                && compareVersions(latest, current) > 0;
    }

    /** APK baixado só vai ao instalador se for DESTE app e de
     *  versionCode estritamente maior que o instalado. Pacote
     *  ilegível/diferente ou código menor/igual = descartar. */
    static boolean apkAcceptable(String archivePackage,
                                 long archiveVersionCode,
                                 String ownPackage,
                                 long installedVersionCode) {
        return archivePackage != null && ownPackage != null
                && archivePackage.equals(ownPackage)
                && installedVersionCode > 0L
                && archiveVersionCode > installedVersionCode;
    }

    /** Download concluído reabre o instalador sozinho só na
     *  primeira vez: depois de lançado (usuário cancelou/voltou),
     *  voltar ao app não relança em loop. */
    static boolean shouldAutoLaunchInstaller(boolean installLaunched) {
        return !installLaunched;
    }

    /** Falha transitória de query do DownloadManager não é
     *  "download sumiu": só desiste após falhas seguidas. */
    static final int MAX_QUERY_FAILURES = 5;

    static boolean queryFailureIsFatal(int consecutiveFailures) {
        return consecutiveFailures >= MAX_QUERY_FAILURES;
    }

    /** Download pendente/em andamento só vale se for de versão
     *  MAIOR que a instalada: igual, menor, vazia ou ilegível é
     *  resíduo de tentativa antiga (ex.: 3.18.0 preso reaparecendo
     *  já na 3.22.1) e deve ser cancelado/descartado em silêncio,
     *  nunca baixado, exibido ou instalado. */
    static boolean shouldDiscardDownload(String version, String current) {
        return !isNewerVersion(version, current);
    }

    /** Tela de carregamento só para download atual válido:
     *  versão maior que a instalada e ainda pendente/rodando/
     *  pausado (STATUS_PENDING=1, RUNNING=2, PAUSED=4). */
    static boolean shouldResumeDownload(String version, String current,
                                        int status) {
        return isNewerVersion(version, current)
                && (status == 1 || status == 2 || status == 4);
    }

    /** Mostra o pop-up de versão nova? */
    static boolean shouldShowPopup(boolean manual, String latestVersion,
                                   String shownThisSession,
                                   String snoozedVersion, long snoozedUntilMs,
                                   long nowMs) {
        if (latestVersion == null || latestVersion.trim().isEmpty()) return false;
        if (manual) return true;
        if (latestVersion.equals(shownThisSession)) return false;
        if (latestVersion.equals(snoozedVersion) && nowMs < snoozedUntilMs) return false;
        return true;
    }
}
