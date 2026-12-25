package com.victor.victorcria;

import java.util.Locale;

/** Opcoes diretas do compartilhamento recebido: regra pura
 *  (sem Android) para o dialogo nascer igual sobre qualquer
 *  tela, inclusive a tela inicial da abertura. */
public final class ShareOptions {
    private ShareOptions() { }

    public static final int DOWNLOAD_IMAGES = 0;
    public static final int SAVE_SITE = 1;
    public static final int OPEN = 2;

    public static final String[] LABELS = {
        "\u2b07 Baixar imagens",
        "\u2605 Salvar nos sites",
        "\u2197 Abrir o link"
    };

    public static boolean isShareAction(String action) {
        return "android.intent.action.SEND".equals(action)
                || "android.intent.action.SEND_MULTIPLE"
                        .equals(action);
    }

    /** Mesmo site ja salvo: ignora esquema, www e barra final. */
    public static boolean sameSiteUrl(String a, String b) {
        String x = canonical(a), y = canonical(b);
        return !x.isEmpty() && x.equals(y);
    }

    public static String canonical(String url) {
        if (url == null) return "";
        String s = url.trim().toLowerCase(Locale.ROOT);
        s = s.replaceFirst("^https?://", "");
        if (s.startsWith("www.")) s = s.substring(4);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static String hostOf(String url) {
        String s = canonical(url);
        int slash = s.indexOf('/');
        return slash >= 0 ? s.substring(0, slash) : s;
    }

    /** Coleta pendente do compartilhamento so dispara na pagina
     *  do mesmo dominio que foi compartilhado. */
    public static boolean pendingCollectMatches(String pending,
                                                String loaded) {
        String host = hostOf(pending);
        return !host.isEmpty() && host.equals(hostOf(loaded));
    }
}
