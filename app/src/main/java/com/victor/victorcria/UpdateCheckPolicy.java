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
