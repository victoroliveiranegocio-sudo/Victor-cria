package com.victor.victorcria;

/**
 * Formato do pacote de mascote instalável (.vcmascote): ZIP com
 * mascote.json + um GIF transparente por emoção do catálogo
 * (feliz.gif, dormindo.gif, ...). Validação pura: só entradas da
 * whitelist, GIF de verdade (magic + dimensões + quadros), fundo
 * transparente exigido — GIF opaco de filme/cena não entra como
 * mascote. Emoção que o pacote não traz cai para o mascote atual.
 */
final class MascotPack {
    private MascotPack() { }

    static final long MAX_GIF_BYTES = 10L * 1024 * 1024;
    static final long MAX_PACK_BYTES = 96L * 1024 * 1024;
    static final int MAX_DIMENSION = 1024;
    static final int MIN_DIMENSION = 32;
    static final int MAX_FRAMES = 240;

    static boolean isSafeId(String id) {
        return id != null && id.matches("[a-z0-9][a-z0-9-]{0,48}");
    }

    /** Entrada permitida no ZIP do pacote. */
    static boolean isMascotPackEntry(String name) {
        if (name == null) return false;
        if (name.equals("mascote.json")) return true;
        return emotionOfEntry(name) != null;
    }

    static String emotionOfEntry(String name) {
        if (name == null) return null;
        String key;
        if (name.endsWith(".gif")) {
            key = name.substring(0, name.length() - 4);
        } else if (name.endsWith(".webp")) {
            key = name.substring(0, name.length() - 5);
        } else {
            return null;
        }
        return MascotEmotions.isEmotion(key) ? key : null;
    }

    /** Extensão pelo conteúdo (nunca pelo nome): ".gif", ".webp"
     *  ou null. É ela que decide o nome do arquivo gravado. */
    static String extensionOf(byte[] d) {
        if (isGifMagic(d)) return ".gif";
        if (isWebpMagic(d)) return ".webp";
        return null;
    }

    static boolean isWebpMagic(byte[] d) {
        return d != null && d.length >= 12
                && d[0] == 'R' && d[1] == 'I' && d[2] == 'F'
                && d[3] == 'F' && d[8] == 'W' && d[9] == 'E'
                && d[10] == 'B' && d[11] == 'P';
    }

    private static long le32(byte[] d, int i) {
        return (d[i] & 0xFFL) | ((d[i + 1] & 0xFFL) << 8)
                | ((d[i + 2] & 0xFFL) << 16)
                | ((d[i + 3] & 0xFFL) << 24);
    }

    private static int le24(byte[] d, int i) {
        return (d[i] & 0xFF) | ((d[i + 1] & 0xFF) << 8)
                | ((d[i + 2] & 0xFF) << 16);
    }

    /**
     * {largura, altura, quadros, transparente?1:0} ou null se não
     * é WebP animado válido. Lê os chunks RIFF: VP8X traz flags
     * (animação 0x02, alfa 0x10) e o tamanho da tela; cada ANMF é
     * um quadro; ALPH dentro de quadro também marca alfa. Mesmo
     * teto de dimensão/quadros do GIF.
     */
    static int[] webpInfo(byte[] d) {
        if (!isWebpMagic(d) || d.length < 21) return null;
        long riffSize = le32(d, 4) + 8;
        if (riffSize > d.length) return null;
        int w = 0, h = 0, frames = 0;
        boolean animated = false, alpha = false;
        int i = 12;
        while (i + 8 <= riffSize) {
            String type = new String(d, i, 4,
                    java.nio.charset.StandardCharsets.US_ASCII);
            long size = le32(d, i + 4);
            int body = i + 8;
            if (size < 0 || body + size > riffSize) return null;
            if (type.equals("VP8X")) {
                if (size < 10) return null;
                int flags = d[body] & 0xFF;
                animated = (flags & 0x02) != 0;
                alpha = (flags & 0x10) != 0;
                w = le24(d, body + 4) + 1;
                h = le24(d, body + 7) + 1;
            } else if (type.equals("ANIM")) {
                animated = true;
            } else if (type.equals("ANMF")) {
                frames++;
                if (frames > MAX_FRAMES) return null;
                // sub-chunks do quadro: ALPH marca transparência
                int j = body + 16;
                long end = body + size;
                while (j + 8 <= end) {
                    String sub = new String(d, j, 4,
                            java.nio.charset.StandardCharsets
                                    .US_ASCII);
                    long subSize = le32(d, j + 4);
                    if (subSize < 0 || j + 8 + subSize > end) break;
                    if (sub.equals("ALPH")) alpha = true;
                    j += 8 + subSize + (subSize & 1);
                }
            }
            i = (int) (body + size + (size & 1));
        }
        if (!animated || frames < 2) return null;
        if (w < MIN_DIMENSION || h < MIN_DIMENSION
                || w > MAX_DIMENSION || h > MAX_DIMENSION) {
            return null;
        }
        return new int[]{w, h, frames, alpha ? 1 : 0};
    }

    /** WebP aceitável como emoção: animado, transparente, no teto. */
    static boolean webpOk(byte[] d) {
        if (d == null || d.length == 0 || d.length > MAX_GIF_BYTES) {
            return false;
        }
        int[] info = webpInfo(d);
        return info != null && info[3] == 1;
    }

    /** Animação de mascote nos dois formatos, mesmas regras. */
    static boolean animationOk(byte[] d) {
        return gifOk(d) || webpOk(d);
    }

    static boolean isGifMagic(byte[] d) {
        return d != null && d.length >= 6
                && d[0] == 'G' && d[1] == 'I' && d[2] == 'F'
                && d[3] == '8' && (d[4] == '7' || d[4] == '9')
                && d[5] == 'a';
    }

    /**
     * {largura, altura, quadros, transparente?1:0} ou null se não é
     * GIF animado válido. Conta separadores de imagem (0x2C) fora de
     * sub-blocos de forma conservadora e procura o flag de
     * transparência no Graphic Control Extension (0x21 0xF9).
     */
    static int[] gifInfo(byte[] d) {
        if (!isGifMagic(d) || d.length < 14) return null;
        int w = (d[6] & 0xFF) | ((d[7] & 0xFF) << 8);
        int h = (d[8] & 0xFF) | ((d[9] & 0xFF) << 8);
        if (w < MIN_DIMENSION || h < MIN_DIMENSION
                || w > MAX_DIMENSION || h > MAX_DIMENSION) {
            return null;
        }
        int frames = 0;
        boolean transparent = false;
        int i = 13;
        int packed = d[10] & 0xFF;
        if ((packed & 0x80) != 0) {
            i += 3 * (1 << ((packed & 0x07) + 1)); // tabela global
        }
        while (i < d.length) {
            int marker = d[i] & 0xFF;
            if (marker == 0x3B) break; // trailer
            if (marker == 0x21) { // extensão
                if (i + 3 >= d.length) return null;
                int label = d[i + 1] & 0xFF;
                if (label == 0xF9 && frames == 0) {
                    // só o 1º quadro conta: quadros seguintes usam
                    // transparência de delta mesmo em GIF opaco
                    int blockSize = d[i + 2] & 0xFF;
                    if (blockSize >= 1 && i + 3 < d.length
                            && (d[i + 3] & 1) == 1) {
                        transparent = true;
                    }
                }
                i += 2;
                i = skipSubBlocks(d, i);
                if (i < 0) return null;
            } else if (marker == 0x2C) { // imagem
                frames++;
                if (frames > MAX_FRAMES) return null;
                if (i + 10 > d.length) return null;
                int imgPacked = d[i + 9] & 0xFF;
                i += 10;
                if ((imgPacked & 0x80) != 0) {
                    i += 3 * (1 << ((imgPacked & 0x07) + 1));
                }
                if (i >= d.length) return null;
                i += 1; // tamanho mínimo do código LZW
                i = skipSubBlocks(d, i);
                if (i < 0) return null;
            } else {
                return null; // bloco desconhecido: não confia
            }
        }
        if (frames < 2) return null; // mascote é animado
        return new int[]{w, h, frames, transparent ? 1 : 0};
    }

    private static int skipSubBlocks(byte[] d, int i) {
        while (i < d.length) {
            int size = d[i] & 0xFF;
            i++;
            if (size == 0) return i;
            i += size;
            if (i > d.length) return -1;
        }
        return -1;
    }

    /** GIF aceitável como emoção: animado, transparente, no teto. */
    static boolean gifOk(byte[] d) {
        if (d == null || d.length == 0 || d.length > MAX_GIF_BYTES) {
            return false;
        }
        int[] info = gifInfo(d);
        return info != null && info[3] == 1;
    }

    /** Sites de GIF/sticker sem fundo conhecidos (uso pessoal). */
    static boolean isTransparentGifSite(String url) {
        String host = SiteFavicon.hostKey(url);
        return host.equals("giphy.com") || host.endsWith(".giphy.com")
                || host.equals("tenor.com") || host.endsWith(".tenor.com")
                || host.equals("pixabay.com") || host.endsWith(".pixabay.com");
    }

    /** Download que desvia p/ o caminho isolado do mascote. */
    static boolean looksLikeMascotDownload(String url, String mime) {
        if (url == null) return false;
        String u = url.toLowerCase(java.util.Locale.ROOT);
        String path = u.split("[?#]")[0];
        if (path.endsWith(".vcmascote")) return true;
        String m = mime == null ? ""
                : mime.toLowerCase(java.util.Locale.ROOT);
        boolean anim = path.endsWith(".gif") || path.endsWith(".webp")
                || m.contains("image/gif") || m.contains("image/webp");
        return anim && isTransparentGifSite(url);
    }
}
