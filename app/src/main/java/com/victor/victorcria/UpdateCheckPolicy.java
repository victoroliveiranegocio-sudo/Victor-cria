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
