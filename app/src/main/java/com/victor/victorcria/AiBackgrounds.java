package com.victor.victorcria;

import java.util.Locale;

/**
 * Geração por IA (fundos sob medida): lógica pura, testável.
 *
 * Arquitetura honesta: o app NÃO tem conexão direta com o Muse
 * nem chave de API — nada de chave embutida nem promessa de
 * geração instantânea dentro do app. O fluxo é: ele escreve o
 * prompt (e, se quiser, escolhe uma imagem de referência) na
 * lojinha, o app monta o pedido e compartilha para a conversa
 * com o Muse (app/WhatsApp); a imagem gerada volta como arquivo
 * e é instalada na pasta "GERAÇÃO POR IA" com validação, para
 * aplicar como fundo com a mesma barra de desfoque da galeria.
 * Os pré-instalados já vêm gerados dentro do APK (assets).
 */
final class AiBackgrounds {
    private AiBackgrounds() { }

    static final String FOLDER_NAME = "GERAÇÃO POR IA";
    static final String ASSET_DIR = "geracao-ia";
    static final long MAX_IMAGE_BYTES = 16L * 1024 * 1024;
    static final int MAX_PROMPT_CHARS = 600;

    /** Pré-instalados gerados para o app: id, nome, arquivo, clima. */
    static final String[][] BUILTINS = {
        {"petroleo-noturno", "Petróleo noturno", "petroleo-noturno.webp",
                "Petróleo profundo, natureza fosca à noite"},
        {"pastel-azul-roxo", "Pastel azul/roxo", "pastel-azul-roxo.webp",
                "Amanhecer pastel azul e violeta"},
        {"mono-preto", "Mono preto", "mono-preto.webp",
                "Preto mínimo, uma curva de luz"},
        {"vidro-escuro", "Vidro escuro", "vidro-escuro.webp",
                "Vidro fumê com reflexos petróleo e âmbar"},
    };

    static boolean isBuiltinId(String id) {
        if (id == null) return false;
        for (String[] b : BUILTINS) if (b[0].equals(id)) return true;
        return false;
    }

    static String builtinAsset(String id) {
        for (String[] b : BUILTINS) {
            if (b[0].equals(id)) return ASSET_DIR + "/" + b[2];
        }
        return null;
    }

    static String normalizePrompt(String prompt) {
        if (prompt == null) return "";
        String p = prompt.trim().replaceAll("\\s+", " ");
        if (p.length() > MAX_PROMPT_CHARS) {
            p = p.substring(0, MAX_PROMPT_CHARS).trim();
        }
        return p;
    }

    /** Pedido pronto para colar/enviar na conversa com o Muse. */
    static String requestText(String prompt, boolean hasReference) {
        String p = normalizePrompt(prompt);
        StringBuilder sb = new StringBuilder();
        sb.append("Muse, gera um fundo sob medida para o VICTOR CRIA");
        if (hasReference) sb.append(" usando a imagem de referência que vou mandar junto");
        sb.append(":\n\n");
        sb.append(p.isEmpty()
                ? "(descreva aqui o fundo que você quer)"
                : p);
        sb.append("\n\nFormato: vertical de celular (9:16), centro calmo "
                + "e escuro/claro o bastante para ícones e textos "
                + "continuarem legíveis por cima, sem texto, sem logo, "
                + "sem marca d'água. Quando ficar pronto, me manda a "
                + "imagem que eu instalo na pasta GERAÇÃO POR IA da "
                + "loja de temas do app.");
        return sb.toString();
    }

    /** Extensão aceita p/ imagem gerada instalada; null = recusar. */
    static String acceptedExtension(String fileName, String mime) {
        String ext = "";
        if (fileName != null) {
            int dot = fileName.lastIndexOf('.');
            if (dot >= 0 && dot < fileName.length() - 1) {
                ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
            }
        }
        if (ext.equals("jpeg")) ext = "jpg";
        if (ext.equals("jpg") || ext.equals("png") || ext.equals("webp")) {
            return ext;
        }
        if (mime != null) {
            String m = mime.toLowerCase(Locale.ROOT).trim();
            if (m.equals("image/jpeg")) return "jpg";
            if (m.equals("image/png")) return "png";
            if (m.equals("image/webp")) return "webp";
        }
        return null;
    }

    static boolean isSafeId(String id) {
        return id != null && id.matches("[a-z0-9][a-z0-9-]{0,48}");
    }

    /** Nome exibível a partir do prompt/arquivo, sem estourar a lista. */
    static String displayName(String prompt, String fileName) {
        String p = normalizePrompt(prompt);
        if (!p.isEmpty()) {
            return p.length() > 48 ? p.substring(0, 48).trim() + "…" : p;
        }
        if (fileName != null && !fileName.trim().isEmpty()) {
            String n = fileName.trim();
            int dot = n.lastIndexOf('.');
            if (dot > 0) n = n.substring(0, dot);
            n = n.replace('_', ' ').replace('-', ' ').trim();
            if (!n.isEmpty()) {
                return n.length() > 48 ? n.substring(0, 48).trim() + "…" : n;
            }
        }
        return "Fundo gerado por IA";
    }

    /** Download que cai na pasta GERAÇÃO POR IA: arquivo .vcfundo
     *  (imagem gerada nomeada p/ o app) ou caminho com geracao-ia.
     *  Imagem comum de site continua no fluxo de imagens de sempre. */
    static boolean looksLikeAiBackgroundDownload(String url, String mime) {
        if (url == null) return false;
        String u = url.toLowerCase(Locale.ROOT);
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        return u.endsWith(".vcfundo") || u.contains("/geracao-ia/")
                || u.contains("geracao-ia-");
    }
}
