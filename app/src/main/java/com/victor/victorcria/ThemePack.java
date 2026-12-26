package com.victor.victorcria;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Utilidades puras de pacotes instaláveis (fontes/ícones):
 *  nomes/IDs seguros, assinaturas e tetos. Temas instaláveis
 *  (preset) foram removidos na 3.48.0 — restam as 4 UIs e os
 *  Temas do Victor (VictorGradients). */
final class ThemePack {
    private ThemePack() { }

    static final long MAX_FONT_BYTES = 12L * 1024 * 1024;
    static final long MAX_PACK_BYTES = 16L * 1024 * 1024;
    static final long MAX_JSON_BYTES = 64L * 1024;
    static final int MAX_INSTALLED_FONTS = 32;

    /** Nome exibível seguro: sem controle, sem caminho, com teto. */
    static String cleanName(String raw, int maxLen) {
        if (raw == null) return null;
        String s = raw.replaceAll("[\\p{Cntrl}/\\\\]", " ")
                .replaceAll("\\s+", " ").trim();
        if (s.isEmpty()) return null;
        if (s.length() > maxLen) s = s.substring(0, maxLen).trim();
        return s.isEmpty() ? null : s;
    }

    /** Nome a partir do arquivo: "Minha-Fonte_700.ttf" -> "Minha Fonte". */
    static String nameFromFileName(String fileName) {
        if (fileName == null) return null;
        String s = fileName;
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) s = s.substring(slash + 1);
        int dot = s.lastIndexOf('.');
        if (dot > 0) s = s.substring(0, dot);
        s = s.replaceAll("(?i)[-_ ](regular|bold|italic|variable|vf|"
                + "400|500|600|700|800|900)$", "");
        s = s.replaceAll("[-_]+", " ");
        return cleanName(s, 40);
    }

    /** Assinatura de fonte TrueType/OpenType/collection. */
    static boolean isFontMagic(byte[] head) {
        if (head == null || head.length < 4) return false;
        int a = head[0] & 0xFF, b = head[1] & 0xFF;
        int c = head[2] & 0xFF, d = head[3] & 0xFF;
        if (a == 0 && b == 1 && c == 0 && d == 0) return true; // TTF
        String tag = "" + (char) a + (char) b + (char) c + (char) d;
        return tag.equals("OTTO") || tag.equals("true")
                || tag.equals("typ1") || tag.equals("ttcf");
    }

    static boolean isFontExtension(String ext) {
        return "ttf".equals(ext) || "otf".equals(ext);
    }

    /** ID estável e seguro a partir de nome + hash do conteúdo. */
    static String makeId(String name, String sha256Hex) {
        String slug = name == null ? "item" : name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) slug = "item";
        if (slug.length() > 32) slug = slug.substring(0, 32);
        String hash = sha256Hex == null ? "00000000"
                : sha256Hex.substring(0, Math.min(8, sha256Hex.length()));
        return slug + "-" + hash;
    }

    static boolean isSafeId(String id) {
        return id != null && id.matches("[a-z0-9][a-z0-9-]{0,48}");
    }

    /** Assinatura de ZIP (PK\x03\x04, ou arquivo vazio PK\x05\x06). */
    static boolean isZipMagic(byte[] head) {
        if (head == null || head.length < 4) return false;
        return head[0] == 'P' && head[1] == 'K'
                && (head[2] == 3 || head[2] == 5 || head[2] == 7)
                && (head[3] == 4 || head[3] == 6 || head[3] == 8);
    }

    /** Host exato de download do Google Fonts (sem contains: host
     *  parecido tipo fonts.google.com.evil.com não passa). */
    static boolean isGoogleFontsHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("fonts.google.com")
                || h.equals("fonts.googleapis.com")
                || h.equals("fonts.gstatic.com");
    }

    /**
     * Download do navegador interno é fonte/tema? O Google Fonts
     * entrega a família por https://fonts.google.com/download?family=…
     * — sem .zip no caminho e muitas vezes sem filename no
     * Content-Disposition — então extensão sozinha não basta: vale
     * host exato do Google Fonts + caminho /download, mime de
     * fonte/ZIP, ou extensão .ttf/.otf/.vctema/.zip. Quem aceita aqui
     * ainda passa pela validação de conteúdo antes de instalar
     * (https, teto de tamanho, magic e parse estrito); ZIP sem fonte
     * nem tema válido é recusado sem tocar em nada.
     */
    static boolean looksLikeThemeDownload(String url, String disposition,
                                          String mime) {
        String name = fileNameFromDisposition(disposition);
        if (name == null || name.isEmpty()) name = fileNameFromUrl(url);
        String ext = extensionOf(name == null ? "" : name);
        if (isFontExtension(ext) || "vctema".equals(ext)) return true;
        String m = mime == null ? "" : mime.toLowerCase(Locale.ROOT)
                .split(";", 2)[0].trim();
        if (m.startsWith("font/") || m.startsWith("application/font-")
                || m.startsWith("application/x-font-")) return true;
        // ZIP (extensão ou mime) cai no fluxo validado de instalar:
        // só instala se tiver fonte/tema válido dentro
        if ("zip".equals(ext) || m.equals("application/zip")
                || m.equals("application/x-zip-compressed")
                || m.equals("multipart/x-zip")) return true;
        // endpoint de família do Google Fonts, sem extensão no caminho
        String host = hostOf(url);
        if (isGoogleFontsHost(host)) {
            String path = pathOf(url).toLowerCase(Locale.ROOT);
            return path.contains("/download")
                    || m.equals("application/octet-stream")
                    || ext.isEmpty();
        }
        return false;
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) return "";
        String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return ext.matches("[a-z0-9]{1,8}") ? ext : "";
    }

    private static String hostOf(String url) {
        try {
            return new java.net.URL(url).getHost();
        } catch (Exception e) {
            return null;
        }
    }

    private static String pathOf(String url) {
        try {
            String p = new java.net.URL(url).getPath();
            return p == null ? "" : p;
        } catch (Exception e) {
            return "";
        }
    }

    private static String fileNameFromDisposition(String disposition) {
        if (disposition == null) return null;
        Matcher m = Pattern.compile(
                "filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?",
                Pattern.CASE_INSENSITIVE).matcher(disposition);
        if (!m.find()) return null;
        try {
            return java.net.URLDecoder.decode(m.group(1).trim(), "UTF-8");
        } catch (Exception e) {
            return m.group(1).trim();
        }
    }

    private static String fileNameFromUrl(String url) {
        try {
            String path = new java.net.URL(url).getPath();
            int slash = path.lastIndexOf('/');
            String name = slash >= 0 ? path.substring(slash + 1) : path;
            return java.net.URLDecoder.decode(name, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }
}
