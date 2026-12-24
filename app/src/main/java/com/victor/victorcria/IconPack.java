package com.victor.victorcria;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formato de pacote de ícones instalável do VICTOR CRIA (puro,
 * testável sem aparelho), caminho isolado igual ao das fontes
 * ("+ fontes", ThemePack/InstalledThemes): um arquivo .vcicones
 * (ZIP) — ou .zip baixado online — com icones.json + PNGs de fundo
 * transparente, um por glifo do app:
 *
 * {"formato":"victor-cria-icones","versao":1,"nome":"Meus ícones",
 *  "descricao":"...","icones":{"imagem":"imagem.png",
 *  "pasta":"pasta.png","menu":"menu.png"}}
 *
 * Só chaves da whitelist abaixo, só PNG chapado (sem subpasta, sem
 * código, sem SVG/script, sem imagem externa), com tetos de pacote,
 * de arquivo, de dimensão e de quantidade. Glifo que o pacote não
 * traz continua o desenhado do app. Qualquer desvio = pacote
 * recusado inteiro, sem tocar aparência nem dados. Ver
 * ICONES-INSTALAVEIS.md.
 */
final class IconPack {
    private IconPack() { }

    static final long MAX_PACK_BYTES = 8L * 1024 * 1024;
    static final long MAX_ICON_BYTES = 256L * 1024;
    static final long MAX_TOTAL_ICON_BYTES = 6L * 1024 * 1024;
    static final long MAX_JSON_BYTES = 32L * 1024;
    // sem limite de quantidade de pacotes instalados/exibidos:
    // só tetos de segurança por arquivo/pacote acima
    /** Índice destino ao reordenar pacote (↑/↓), preso às pontas:
     *  a ordem da lista é a ordem salva no registro e no backup. */
    static int movedIndex(int index, int delta, int size) {
        if (size <= 0) return -1;
        int target = index + delta;
        if (target < 0) target = 0;
        if (target >= size) target = size - 1;
        return target;
    }
    static final int MIN_ICON_PX = 48;
    static final int MAX_ICON_PX = 512;
    /** Tamanho padrão de todo ícone instalado (PNG transparente):
     *  busca online, conjunto pronto e arquivo do celular são
     *  normalizados para esta tela quadrada, sem esticar o desenho
     *  e sem mudar o tamanho padrão exibido no app. */
    static final int STANDARD_ICON_PX = 192;
    /** Fonte raster (PNG/WebP/ICO) pode vir maior/menor e não
     *  quadrada: entra se tiver resolução bastante e proporção de
     *  ícone, e é encaixada no tamanho padrão com transparência. */
    static final int MAX_SOURCE_ICON_PX = 2048;

    static boolean sourceDimensionsOk(int w, int h) {
        if (w < 24 || h < 24) return false;
        if (w > MAX_SOURCE_ICON_PX || h > MAX_SOURCE_ICON_PX) return false;
        if (Math.max(w, h) < MIN_ICON_PX) return false;
        return Math.max(w, h) <= 4 * Math.min(w, h);
    }

    /** Encaixe no tamanho padrão preservando a proporção (nunca
     *  estica): devolve {largura, altura} dentro da tela quadrada. */
    static int[] fitStandardSize(int w, int h) {
        if (w <= 0 || h <= 0) return new int[]{0, 0};
        double scale = Math.min((double) STANDARD_ICON_PX / w,
                (double) STANDARD_ICON_PX / h);
        return new int[]{
                Math.max(1, (int) Math.round(w * scale)),
                Math.max(1, (int) Math.round(h * scale))};
    }

    /** Chave do manifesto por glifo do AppIcons (índice = constante
     *  do glifo). COLOR_DOT (67) fica de fora: a bolinha carrega a
     *  cor do tema que ela representa, não é glifo substituível. */
    private static final String[] GLYPH_KEYS = {
        null,                                   // 0 (sem glifo)
        "imagem", "pasta", "prancheta", "livro", "play",        // 1..5
        "paleta", "perfil", "ideia", "ajuda", "link",           // 6..10
        "salvar", "nuvem", "baixar", "enviar", "lixeira",       // 11..15
        "buscar", "camera", "musica", "relogio", "escudo",      // 16..20
        "olho", "menu", "fechar", "mais", "confirmar",          // 21..25
        "estrela", "globo", "pin", "frasco", "roda_cores",      // 26..30
        "lapis", "grade", "sair", "atualizar", "aviso",         // 31..35
        "brilho", "alvo", "roupa", "pata", "predio",            // 36..40
        "caixa", "celular", "ajustes", "grafico", "camadas",    // 41..45
        "coracao", "cadeado", "engrenagem", "voltar", "cima",   // 46..50
        "baixo", "compartilhar", "sapo", "pato", "adulto",      // 51..55
        "rosto", "corpo", "mao", "osso", "mulher",              // 56..60
        "homem", "calendario", "parar", "pontos", "expandir",   // 61..65
        "nota", null, "abrir", "ordenar", "pausar",             // 66..70
        "anime", "anterior", "proximo", "chevron", "tema",      // 71..75
        "rodar_paisagem",                                       // 76
        "inicio",                                               // 77
    };

    static String keyForGlyph(int glyph) {
        return glyph >= 0 && glyph < GLYPH_KEYS.length
                ? GLYPH_KEYS[glyph] : null;
    }

    static int glyphForKey(String key) {
        if (key == null) return -1;
        for (int g = 1; g < GLYPH_KEYS.length; g++) {
            if (key.equals(GLYPH_KEYS[g])) return g;
        }
        return -1;
    }

    static int maxGlyphs() {
        int n = 0;
        for (String k : GLYPH_KEYS) if (k != null) n++;
        return n;
    }

    static final class Parsed {
        String name, desc;
        /** chave do glifo -> arquivo PNG chapado dentro do ZIP. */
        final Map<String, String> icons = new LinkedHashMap<>();
    }

    private static final Pattern STRING_FIELD =
            Pattern.compile("\"([A-Za-z]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern INT_FIELD =
            Pattern.compile("\"([A-Za-z]+)\"\\s*:\\s*(-?\\d+)");
    private static final Pattern ICON_ENTRY = Pattern.compile(
            "\"([a-z_]+)\"\\s*:\\s*\"([A-Za-z0-9][A-Za-z0-9._-]{0,63})\"");

    /** Parse estrito do icones.json: null para qualquer desvio. */
    static Parsed parse(String json) {
        if (json == null || json.length() > MAX_JSON_BYTES) return null;
        String s = json.trim();
        if (!s.startsWith("{") || !s.endsWith("}")) return null;
        if (!"victor-cria-icones".equals(stringField(s, "formato"))) return null;
        Integer version = intField(s, "versao");
        if (version == null || version != 1) return null;
        Parsed p = new Parsed();
        p.name = ThemePack.cleanName(stringField(s, "nome"), 40);
        if (p.name == null) return null;
        String desc = stringField(s, "descricao");
        p.desc = desc == null ? "Pacote de ícones instalado."
                : ThemePack.cleanName(desc, 120);
        if (p.desc == null) p.desc = "Pacote de ícones instalado.";
        // objeto "icones": um só, sem aninhamento
        int at = s.indexOf("\"icones\"");
        if (at < 0 || s.indexOf("\"icones\"", at + 1) >= 0) return null;
        int open = s.indexOf('{', at);
        int close = open < 0 ? -1 : s.indexOf('}', open);
        if (open < 0 || close < 0) return null;
        String body = s.substring(open + 1, close);
        if (body.indexOf('{') >= 0) return null;
        Matcher m = ICON_ENTRY.matcher(body);
        int consumed = 0;
        while (m.find()) {
            String key = m.group(1);
            String file = m.group(2);
            if (glyphForKey(key) < 0) return null;        // fora da whitelist
            if (!isIconFileName(file)) return null;
            if (p.icons.put(key, file) != null) return null; // chave duplicada
            consumed++;
        }
        if (p.icons.isEmpty() || p.icons.size() > maxGlyphs()) return null;
        // nada além de entradas "chave":"arquivo.png" separadas por
        // vírgula dentro do objeto (sem campo escondido)
        String rest = ICON_ENTRY.matcher(body).replaceAll("")
                .replace(",", "").trim();
        if (!rest.isEmpty() || consumed != p.icons.size()) return null;
        return p;
    }

    private static String stringField(String s, String key) {
        Matcher m = STRING_FIELD.matcher(s);
        while (m.find()) {
            if (key.equals(m.group(1))) return m.group(2);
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

    /** Arquivo de ícone dentro do pacote: PNG chapado, nome simples. */
    static boolean isIconFileName(String name) {
        if (name == null || name.length() > 64) return false;
        if (name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) return false;
        if (name.startsWith(".") || name.contains("..")) return false;
        return name.toLowerCase(Locale.ROOT).endsWith(".png")
                && name.matches("[A-Za-z0-9][A-Za-z0-9._-]*");
    }

    /** Entrada aceita no ZIP do pacote: só icones.json e os PNGs
     *  chapados — subpasta, .., executável, SVG ou extra = recusado. */
    static boolean isIconPackEntry(String name) {
        if (name == null || name.isEmpty() || name.length() > 128) return false;
        if (name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) return false;
        return name.equals("icones.json") || isIconFileName(name);
    }

    /** Assinatura PNG (8 bytes): extensão sozinha não prova nada. */
    static boolean isPngMagic(byte[] head) {
        if (head == null || head.length < 8) return false;
        int[] sig = {0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        for (int i = 0; i < sig.length; i++) {
            if ((head[i] & 0xFF) != sig[i]) return false;
        }
        return true;
    }

    static boolean dimensionsOk(int w, int h) {
        return w == h && w >= MIN_ICON_PX && w <= MAX_ICON_PX;
    }

    /**
     * Glifo solto, sem moldura/tile: fundo transparente de verdade.
     * Recusa imagem (quase) toda opaca e retângulo/canto arredondado
     * opaco atrás do desenho (borda quase toda opaca) — é a moldura
     * que o usuário mandou extinguir de todo o app. Também recusa
     * ícone invisível (transparente demais para identificar).
     */
    static boolean glyphPixelsOk(int[] argb, int w, int h) {
        if (argb == null || w <= 0 || h <= 0 || argb.length < w * h) {
            return false;
        }
        long visible = 0, opaque = 0, ring = 0, ringOpaque = 0;
        int ringX = Math.max(1, w / 8), ringY = Math.max(1, h / 8);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (argb[y * w + x] >>> 24) & 0xFF;
                if (alpha > 16) visible++;
                if (alpha > 200) opaque++;
                // faixa externa: caixinha/tile (mesmo arredondada e
                // recuada da borda) deixa essa faixa quase toda opaca;
                // glifo solto, mesmo grande, deixa os cantos livres
                if (x < ringX || y < ringY || x >= w - ringX || y >= h - ringY) {
                    ring++;
                    if (alpha > 200) ringOpaque++;
                }
            }
        }
        double total = (double) w * h;
        if (visible / total < 0.005) return false;   // invisível
        if (visible / total > 0.98) return false;    // sem fundo transparente
        if (opaque / total > 0.90) return false;     // tile opaco
        return ring == 0 || (double) ringOpaque / ring <= 0.55;
    }

    /**
     * Icone do conjunto cartoon padrao do app (embutido, desenho
     * proprio aprovado pelo usuario): o conjunto inteiro e o
     * icone — squircle em gradiente com vazamento de luz no
     * fundo transparente. Aceita a area opaca do squircle, mas
     * exige cantos transparentes (o glow some nas bordas) e
     * recusa imagem toda opaca ou invisivel. Pacote externo
     * continua na regra do glifo solto (glyphPixelsOk), sem
     * moldura/caixinha.
     */
    static boolean builtinCartoonPixelsOk(int[] argb, int w, int h) {
        if (argb == null || w <= 0 || h <= 0 || argb.length < w * h) {
            return false;
        }
        long visible = 0, opaque = 0;
        for (int i = 0; i < w * h; i++) {
            int alpha = (argb[i] >>> 24) & 0xFF;
            if (alpha > 16) visible++;
            if (alpha > 200) opaque++;
        }
        double total = (double) w * h;
        if (visible / total < 0.005) return false;   // invisível
        if (visible / total > 0.98) return false;    // sem fundo transparente
        if (opaque / total > 0.92) return false;     // imagem toda opaca
        int[] corners = {0, w - 1, (h - 1) * w, h * w - 1};
        for (int c : corners) {
            if (((argb[c] >>> 24) & 0xFF) > 16) return false;
        }
        return true;
    }

    /** Cor média dos pixels bem visíveis (0 se não houver): base da
     *  legibilidade adaptativa na hora de desenhar. */
    static int averageColor(int[] argb) {
        if (argb == null) return 0;
        long r = 0, g = 0, b = 0, n = 0;
        for (int px : argb) {
            if (((px >>> 24) & 0xFF) <= 128) continue;
            r += (px >> 16) & 0xFF;
            g += (px >> 8) & 0xFF;
            b += px & 0xFF;
            n++;
        }
        if (n == 0) return 0;
        return 0xFF000000 | ((int) (r / n) << 16)
                | ((int) (g / n) << 8) | (int) (b / n);
    }

    // ---- legibilidade adaptativa (puro, mesma conta do ColorUtil) --

    static float contrastRatio(int a, int b) {
        float la = relativeLuminance(a), lb = relativeLuminance(b);
        float hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05f) / (lo + 0.05f);
    }

    private static float relativeLuminance(int c) {
        return 0.2126f * channel((c >> 16) & 0xFF)
                + 0.7152f * channel((c >> 8) & 0xFF)
                + 0.0722f * channel(c & 0xFF);
    }

    private static float channel(int v) {
        float s = v / 255f;
        return s <= 0.03928f ? s / 12.92f
                : (float) Math.pow((s + 0.055f) / 1.055f, 2.4f);
    }

    /** O glifo do pacote sumiria sobre esta superfície? Abaixo de
     *  3:1 de contraste médio, desenha resgatado (matriz que
     *  preserva o motivo; forma sólida só sem detalhe) em vez de deixar o ícone invisível. */
    static boolean needsTint(int avgColor, int bg) {
        return avgColor != 0 && contrastRatio(avgColor, bg) < 3.0f;
    }

    /** Cor de tingimento legível sobre o fundo real: aproxima a cor
     *  média do preto ou do branco (lado oposto ao fundo) até 4.2:1,
     *  mantendo o matiz o quanto der — igual ao glifo desenhado. */
    static int readableTint(int avgColor, int bg) {
        if (avgColor == 0) {
            return contrastRatio(0xFF14181D, bg)
                    >= contrastRatio(0xFFFFFFFF, bg)
                    ? 0xFF14181D : 0xFFFFFFFF;
        }
        int target = contrastRatio(0xFF14181D, bg)
                >= contrastRatio(0xFFFFFFFF, bg)
                ? 0xFF14181D : 0xFFFFFFFF;
        int out = avgColor | 0xFF000000;
        for (int i = 0; i < 24 && contrastRatio(out, bg) < 4.2f; i++) {
            out = blend(out, target, 0.12f);
        }
        return out;
    }

    /** O ícone tem desenho interno de verdade (motivo claro sobre
     *  tile colorido, vários tons), e não um glifo de uma cor só?
     *  Tingir um ícone assim pela forma (SRC_IN sólido) apaga o
     *  motivo e deixa só o quadrado — foi o que sumiu com o glifo
     *  da Loja de temas (tile roxo, pincel branco) sobre a
     *  superfície escura: a cor média roxa não contrastava, o
     *  resgate achatou tudo numa cor só. Ícone com detalhe usa
     *  matriz que preserva o desenho (abaixo); só glifo de uma
     *  cor só pode ser tingido pela forma. */
    static boolean hasColorDetail(int[] argb) {
        if (argb == null) return false;
        int avg = averageColor(argb);
        if (avg == 0) return false;
        int ar = (avg >> 16) & 0xFF, ag = (avg >> 8) & 0xFF;
        int ab = avg & 0xFF;
        long visible = 0, detail = 0;
        for (int px : argb) {
            if (((px >>> 24) & 0xFF) <= 128) continue;
            visible++;
            int d = Math.abs(((px >> 16) & 0xFF) - ar)
                    + Math.abs(((px >> 8) & 0xFF) - ag)
                    + Math.abs((px & 0xFF) - ab);
            if (d > 110) detail++;
        }
        return visible > 0 && detail * 100 >= visible * 6;
    }

    /** Matriz de resgate que clareia (fundo escuro) ou escurece
     *  (fundo claro) o ícone inteiro rumo ao branco/preto até a
     *  cor média contrastar — preservando motivo, tons e matizes,
     *  nunca achatando numa cor só. */
    static float[] rescueMatrix(int avgColor, int bg) {
        boolean lighten = contrastRatio(0xFFFFFFFF, bg)
                >= contrastRatio(0xFF14181D, bg);
        int target = lighten ? 0xFFFFFFFF : 0xFF14181D;
        float k = 0f;
        if (avgColor != 0) {
            while (k < 0.85f
                    && contrastRatio(blend(avgColor, target, k), bg)
                            < 3.2f) {
                k += 0.05f;
            }
        }
        float scale = 1f - k;
        float offset = lighten ? 255f * k : 0x14 * k;
        return new float[]{
                scale, 0, 0, 0, offset,
                0, scale, 0, 0, offset,
                0, 0, scale, 0, offset,
                0, 0, 0, 1, 0};
    }

    /** Matriz monocromática que preserva a luminância: motivo
     *  claro vira a tinta cheia, tile escuro vira a tinta escura —
     *  o desenho continua legível em vez de virar bloco sólido. */
    static float[] monoMatrix(int tint) {
        float r = ((tint >> 16) & 0xFF) / 255f;
        float g = ((tint >> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;
        return new float[]{
                r * 0.2126f, r * 0.7152f, r * 0.0722f, 0, 0,
                g * 0.2126f, g * 0.7152f, g * 0.0722f, 0, 0,
                b * 0.2126f, b * 0.7152f, b * 0.0722f, 0, 0,
                0, 0, 0, 1, 0};
    }

    private static int blend(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /**
     * Download do navegador interno é pacote de ícones? Só pela
     * extensão .vcicones (nome do arquivo ou mime próprio) — NUNCA
     * por .zip/.png genéricos: ZIP continua caindo no caminho das
     * fontes/temas, que fareja o conteúdo e delega para cá se tiver
     * icones.json dentro; PNG/imagem continua sendo download de
     * imagem para pasta, intocado.
     */
    static boolean looksLikeIconDownload(String url, String disposition,
                                         String mime) {
        String name = fileNameFromDisposition(disposition);
        if (name == null || name.isEmpty()) name = fileNameFromUrl(url);
        if (name != null && name.toLowerCase(Locale.ROOT)
                .endsWith(".vcicones")) return true;
        String m = mime == null ? "" : mime.toLowerCase(Locale.ROOT)
                .split(";", 2)[0].trim();
        return m.contains("vcicones");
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
