package com.victor.victorcria;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formato de tema instalável do VICTOR CRIA (puro, testável sem
 * aparelho). Um pacote é um JSON (.json/.vctema) ou um ZIP com
 * tema.json + fonte opcional (fonte.ttf/fonte.otf):
 *
 * {"formato":"victor-cria-tema","versao":1,"nome":"Meu tema",
 *  "descricao":"...","forma":0,"icones":0,"fonte":6,"pastas":0,
 *  "transicao":0,"fundo":0,"relogio":false,
 *  "cores":{"fundo":"#101418","superficie":"#1A2027",
 *           "destaque":"#7FD4E6"}}
 *
 * forma 0..2, icones 0..13, fonte 0..9 (sistema/embutidas; fonte do
 * pacote ZIP entra instalada e manda), pastas 0..3, transicao 0..4,
 * fundo 0..4. Cores só #RRGGBB. Qualquer desvio = pacote recusado
 * inteiro, sem tocar aparência nem dados. Só forma/cor/fonte: tema
 * nunca carrega código, imagem externa nem material proprietário.
 */
final class ThemePack {
    private ThemePack() { }

    static final long MAX_FONT_BYTES = 12L * 1024 * 1024;
    static final long MAX_PACK_BYTES = 16L * 1024 * 1024;
    static final long MAX_JSON_BYTES = 64L * 1024;
    static final int MAX_INSTALLED_FONTS = 32;
    static final int MAX_INSTALLED_PRESETS = 64;

    static final class Parsed {
        String name, desc, bg, surface, accent;
        int shape, icon, font, folder, transition, backdrop;
        boolean clock;
    }

    private static final Pattern STRING_FIELD =
            Pattern.compile("\"([A-Za-z]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern INT_FIELD =
            Pattern.compile("\"([A-Za-z]+)\"\\s*:\\s*(-?\\d+)");
    private static final Pattern COLOR =
            Pattern.compile("^#[0-9A-Fa-f]{6}$");

    /** Parse estrito: devolve null para qualquer pacote inválido. */
    static Parsed parse(String json) {
        if (json == null || json.length() > MAX_JSON_BYTES) return null;
        String s = json.trim();
        if (!s.startsWith("{") || !s.endsWith("}")) return null;
        if (!"victor-cria-tema".equals(stringField(s, "formato"))) return null;
        Integer version = intField(s, "versao");
        if (version == null || version != 1) return null;
        Parsed p = new Parsed();
        p.name = cleanName(stringField(s, "nome"), 40);
        if (p.name == null) return null;
        String desc = stringField(s, "descricao");
        p.desc = desc == null ? "Tema instalado do celular."
                : cleanName(desc, 120);
        if (p.desc == null) p.desc = "Tema instalado do celular.";
        Integer shape = intField(s, "forma");
        Integer icon = intField(s, "icones");
        Integer font = intField(s, "fonte");
        Integer folder = intField(s, "pastas");
        Integer transition = intField(s, "transicao");
        Integer backdrop = intField(s, "fundo");
        if (!in(shape, 0, 2) || !in(icon, 0, 13) || !in(font, 0, 9)
                || !in(folder, 0, 3) || !in(transition, 0, 12)
                || !in(backdrop, 0, 4)) return null;
        p.shape = shape; p.icon = 0; // legado 1..13: um só estilo embutido
        p.font = font;
        p.folder = folder; p.transition = transition; p.backdrop = backdrop;
        p.clock = s.contains("\"relogio\"") && Pattern.compile(
                "\"relogio\"\\s*:\\s*true").matcher(s).find();
        // cores dentro do objeto "cores": fundo/superficie/destaque
        int coresAt = s.indexOf("\"cores\"");
        if (coresAt < 0) return null;
        String cores = s.substring(coresAt);
        p.bg = stringField(cores, "fundo");
        p.surface = stringField(cores, "superficie");
        p.accent = stringField(cores, "destaque");
        if (!isColor(p.bg) || !isColor(p.surface) || !isColor(p.accent)) {
            return null;
        }
        p.bg = p.bg.toUpperCase(Locale.ROOT);
        p.surface = p.surface.toUpperCase(Locale.ROOT);
        p.accent = p.accent.toUpperCase(Locale.ROOT);
        return p;
    }

    private static boolean in(Integer v, int min, int max) {
        return v != null && v >= min && v <= max;
    }

    static boolean isColor(String c) {
        return c != null && COLOR.matcher(c).matches();
    }

    private static String stringField(String s, String key) {
        Matcher m = STRING_FIELD.matcher(s);
        while (m.find()) {
            if (key.equals(m.group(1))) return unescape(m.group(2));
        }
        return null;
    }

    private static Integer intField(String s, String key) {
        Matcher m = INT_FIELD.matcher(s);
        while (m.find()) {
            if (key.equals(m.group(1))) {
                try { return Integer.valueOf(m.group(2)); }
                catch (NumberFormatException e) { return null; }
            }
        }
        return null;
    }

    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n': out.append(' '); break;
                    case 't': out.append(' '); break;
                    case 'u':
                        if (i + 4 < s.length()) {
                            try {
                                out.append((char) Integer.parseInt(
                                        s.substring(i + 1, i + 5), 16));
                                i += 4;
                            } catch (NumberFormatException e) { return null; }
                        } else return null;
                        break;
                    default: out.append(n); break;
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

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

    /** Entrada aceita num ZIP de tema: só tema.json e fonte.ttf/.otf
     *  chapados — subpasta, .., executável ou extra = pacote recusado. */
    static boolean isThemeZipEntry(String name) {
        if (name == null || name.isEmpty() || name.length() > 128) return false;
        if (name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.equals("tema.json") || lower.equals("fonte.ttf")
                || lower.equals("fonte.otf");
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
