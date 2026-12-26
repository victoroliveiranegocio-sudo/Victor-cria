package com.victor.victorcria;

/**
 * Conjuntos artísticos predefinidos, inspirados no estilo visual
 * associado a Samsung, Xiaomi, Apple e RedMagic e nas referências
 * de cartão vibrante, squircle neon, vidro colorido e brilho vibrante com mescla
 * de cores análogas que o usuário mandou — só
 * inspiração
 * de linguagem (cor, traço, brilho, clima gamer), sem copiar
 * material proprietário, ícone, logo ou marca de nenhuma delas.
 * Os desenhos são próprios de cada conjunto (ArtisticGlyphsA/B/C/D:
 * forma, preenchimento, cor e caráter distintos por função, não
 * o glifo padrão com filtro), casados com todas as funções do
 * catálogo e gravados como PNG de fundo
 * transparente no tamanho padrão (IconPack.STANDARD_ICON_PX),
 * sem moldura atrás do glifo. Puro/testável: a renderização e o
 * registro do pacote vivem em InstalledIconPacks.
 */
final class ArtisticIconSets {
    private ArtisticIconSets() { }

    static final int SAMSUNG = 0;
    static final int XIAOMI = 1;
    static final int APPLE = 2;
    static final int REDMAGIC = 3;
    static final int CARD = 4;
    static final int NEON = 5;
    static final int GLASS = 6;
    static final int GLOW = 7;
    static final int SOFT = 8;      // claro: squircle suave + glifo gradiente
    static final int CORE_NEON = 9; // pacote opcional: contorno neon
    static final int MONO = 10; // padrao: monocromatico branco/preto
    static final int COUNT = 10; // conjuntos instalaveis (MONO nao e pacote)
    /** Versão do desenho: sobe quando as composições mudam, para
     *  o pacote instalado antigo ser substituído pelo novo. */
    static final int VERSION = 6;

    static final class Set {
        final String id, label, inspiration, description;
        Set(String id, String label, String inspiration,
            String description) {
            this.id = id; this.label = label;
            this.inspiration = inspiration;
            this.description = description;
        }
    }

    static final Set[] SETS = {
        new Set("samsung-inspirado", "Samsung inspirado (artístico)",
                "Samsung",
                "Silhueta cheia e bem redonda, cor viva, detalhe branco "
                        + "recortado e acento complementar, no clima "
                        + "colorido associado à Samsung — desenho "
                        + "próprio do app, distinto por função."),
        new Set("xiaomi-inspirado", "Xiaomi inspirado (artístico)",
                "Xiaomi",
                "Vidro quente em gradiente, reflexo interno e faísca âmbar, "
                        + "no clima dos temas de vidro associados à "
                        + "Xiaomi — desenho próprio do app, distinto "
                        + "por função."),
        new Set("apple-inspirado", "Apple inspirado (artístico)",
                "Apple",
                "Traço fino neutro, quase só contorno e muito ar, no clima "
                        + "limpo associado à Apple — desenho próprio "
                        + "do app, distinto por função."),
        new Set("redmagic-inspirado", "RedMagic inspirado (artístico)",
                "RedMagic",
                "Formas angulares cortadas, traço grosso neon vermelho e "
                        + "laranja e cunha de acento, no espírito "
                        + "esportivo associado à RedMagic — desenho "
                        + "próprio do app, distinto por função."),
        new Set("cartao-vibrante-inspirado",
                "Cartão vibrante inspirado (artístico)",
                "cartões gradiente",
                "Motivo solto e grande na cor vibrante, com "
                        + "silhueta gemea em acento atras (duotone, "
                        + "sem partículas), no clima das "
                        + "referências de cartões coloridos — sem "
                        + "cartão nem borda em volta do ícone, desenho "
                        + "próprio do app, distinto por função."),
        new Set("neon-macinho-inspirado",
                "Neon macinho inspirado (artístico)",
                "squircle neon",
                "Motivo solto na cor neon com sombra macia e "
                        + "luz branca dentro do motivo (sem "
                        + "partículas), no clima das referências "
                        + "de ícones neon — sem squircle nem borda em "
                        + "volta do ícone, desenho próprio do app, "
                        + "distinto por função."),
        new Set("vidro-colorido-inspirado",
                "Vidro colorido inspirado (artístico)",
                "vidro colorido análogo",
                "Motivo da função em faixas translúcidas de cores "
                        + "análogas que se mesclam onde se cruzam, "
                        + "com vazados de cor e brilho suave (sem "
                        + "partículas), no "
                        + "clima das referências de vidro colorido — "
                        + "sem caixa nem borda em volta do ícone, "
                        + "desenho próprio do app, distinto por "
                        + "função."),
        new Set("brilho-vibrante-inspirado",
                "Brilho vibrante inspirado (artístico)",
                "gradiente vibrante com brilho",
                "Motivo rico e grande em gradiente vibrante de "
                        + "três cores análogas, com brilho colorido "
                        + "embaixo e luz macia por cima (sem "
                        + "partículas) — sem caixa, cartão nem borda em "
                        + "volta do ícone, desenho próprio do app, "
                        + "distinto por função."),
        new Set("suave-claro-inspirado",
                "Suave claro inspirado (artístico)",
                "squircle suave claro",
                "Squircle branco frio suave com sombra macia e glifo "
                        + "cheio em gradiente diagonal continuo de "
                        + "três cores análogas (sem partículas), "
                        + "no clima da referência clara do Victor — "
                        + "desenho próprio do app, distinto por função."),
        new Set("neon-escuro-inspirado",
                "Neon escuro inspirado (artístico)",
                "neon contorno escuro",
                "Contorno neon vazado brilhante de uma cor viva "
                        + "por função, sem preenchimento nem caixa "
                        + "(sem partículas), no clima "
                        + "da referência escura do Victor — desenho "
                        + "próprio do app, distinto por função."),
    };

    static Set set(int index) {
        return index >= 0 && index < COUNT ? SETS[index] : null;
    }


    // ---- linguagem de cada conjunto (pura/testável) -------------

    /** Família de forma: 0 bolha redonda, 1 vidro, 2 traço calmo,
     *  3 angular cortada, 4 vibrante solto, 5 neon solto,
     *  6 vidro análogo, 7 brilho vibrante — nenhuma igual. */
    static int formFamily(int set) { return set; }
    /** Modo de preenchimento: 0 cheio, 1 gradiente, 2 contorno,
     *  3 neon grosso, 4 gradiente vibrante com ilustração branca
     *  translúcida, 5 gradiente neon com glifo branco macio,
     *  6 faixas translúcidas análogas sobrepostas,
     *  7 gradiente vibrante de três análogas com brilho embaixo. */
    static int fillMode(int set) { return set; }
    /** Espessura de traço ×10 da linguagem. */
    static int lineWidthTenths(int set) {
        switch (set) {
            case SAMSUNG: return 70;
            case XIAOMI: return 60;
            case APPLE: return 42;
            case REDMAGIC: return 85;
            case CARD: return 66;
            case NEON: return 76;
            case GLASS: return 58;
            case GLOW: return 72;
            case SOFT: return 64;
            case CORE_NEON: return 48;
            default: return 60;
        }
    }
    /** Raio de canto da linguagem, em grade 0..100. */
    static int cornerRadius(int set) {
        switch (set) {
            case SAMSUNG: return 14;
            case XIAOMI: return 11;
            case APPLE: return 7;
            case REDMAGIC: return 2;
            case CARD: return 13;
            case NEON: return 25;
            case GLASS: return 18;
            case GLOW: return 22;
            case SOFT: return 28;
            case CORE_NEON: return 9;
            default: return 8;
        }
    }

    /** Cor principal do desenho na linguagem do conjunto, a partir
     *  da cor da função: viva, vidro quente, neutra ou neon. */
    static int primaryColor(int set, int base) {
        int r = (base >> 16) & 0xFF, g = (base >> 8) & 0xFF;
        int b = base & 0xFF;
        switch (set) {
            case SAMSUNG: {
                int[] c = saturate(r, g, b, 1.35f);
                return argb(scale(c[0], 1.04f), scale(c[1], 1.04f),
                        scale(c[2], 1.04f));
            }
            case XIAOMI: {
                int[] c = saturate(r, g, b, 1.18f);
                return argb(scale(c[0], 1.10f), scale(c[1], 1.03f),
                        scale(c[2], 0.90f));
            }
            case APPLE: {
                int gray = Math.round(0.299f * r + 0.587f * g
                        + 0.114f * b);
                // ardósia azulada calma, legível nos dois temas
                return argb(blend(blend(r, gray, 0.85f), 0x5B, 0.35f),
                        blend(blend(g, gray, 0.85f), 0x74, 0.35f),
                        blend(blend(b, gray, 0.80f), 0x8C, 0.35f));
            }
            case REDMAGIC: {
                int lum = Math.round(0.299f * r + 0.587f * g
                        + 0.114f * b);
                return argb(Math.min(255, 150 + lum / 2),
                        Math.round(28 + lum * 0.22f),
                        Math.round(36 + lum * 0.16f));
            }
            case CARD: {
                int[] c = saturate(r, g, b, 1.55f);
                return argb(scale(c[0], 1.08f), scale(c[1], 1.02f),
                        scale(c[2], 1.10f));
            }
            case NEON: {
                int[] c = saturate(r, g, b, 1.45f);
                int vivid = argb(scale(c[0], 1.02f), scale(c[1], 0.98f),
                        scale(c[2], 1.14f));
                return hueRotate(vivid, -28f);
            }
            case GLASS: {
                // vidro colorido: saturação alta e luz de vidro,
                // sem girar o matiz — as vizinhas análogas giram
                int[] c = saturate(r, g, b, 1.42f);
                return argb(scale(c[0], 1.05f), scale(c[1], 1.07f),
                        scale(c[2], 1.03f));
            }
            case GLOW: {
                // brilho vibrante: saturação máxima e luz quente,
                // centro do gradiente de três cores análogas
                int[] c = saturate(r, g, b, 1.58f);
                return argb(scale(c[0], 1.14f), scale(c[1], 1.00f),
                        scale(c[2], 1.16f));
            }
            case SOFT: {
                int[] c = saturate(r, g, b, 1.62f);
                return hueRotate(argb(scale(c[0], 1.06f),
                        scale(c[1], 1.00f), scale(c[2], 1.12f)), -18f);
            }
            case CORE_NEON: {
                int[] c = saturate(r, g, b, 1.75f);
                return hueRotate(argb(scale(c[0], 1.16f),
                        scale(c[1], 1.12f), scale(c[2], 1.20f)), 24f);
            }
            default:
                return base | 0xFF000000;
        }
    }

    /** Acento da linguagem: complementar, âmbar, azul calmo,
     *  laranja, vizinho quente do cartão, vizinho frio do neon,
     *  vizinha análoga do vidro e do brilho vibrante. */
    static int accentColor(int set, int base) {
        switch (set) {
            case SAMSUNG: return hueRotate(primaryColor(set, base), 150f);
            case XIAOMI: return 0xFFFFB03A;
            case APPLE: return 0xFF4A90D9;
            case REDMAGIC: return 0xFFFF7A1A;
            case CARD: return hueRotate(primaryColor(set, base), 42f);
            case NEON: return hueRotate(primaryColor(set, base), -64f);
            case GLASS: return hueRotate(primaryColor(set, base), 36f);
            case GLOW: return hueRotate(primaryColor(set, base), 52f);
            case SOFT: return hueRotate(primaryColor(set, base), 58f);
            case CORE_NEON: return hueRotate(primaryColor(set, base), -96f);
            default: return base | 0xFF000000;
        }
    }

    /** Vizinha análoga da cor principal: gira só o matiz em
     *  graus vizinhos (teoria das cores análogas), mantendo
     *  saturação e luminosidade — mescla do vidro e do brilho vibrante. */
    static int analogousColor(int set, int base, float degrees) {
        return hueRotate(primaryColor(set, base), degrees);
    }

    /** Detalhe sobre a forma principal. */
    static int detailColor(int set) {
        switch (set) {
            case XIAOMI: return 0xFFFFF3E0;
            case APPLE: return 0xFF8FA6BC;
            case REDMAGIC: return 0xFFFFE9E4;
            case CARD: return 0xFFFFFFFF;
            case NEON: return 0xFFFFFFFF;
            case GLASS: return 0xFFFFFFFF;
            case GLOW: return 0xFFFFFFFF;
            case SOFT: return 0xFFFFFFFF;
            case CORE_NEON: return 0xFFFFFFFF;
            default: return 0xFFFFFFFF;
        }
    }

    /** Tom escuro de apoio (sombra interna, segundo plano da forma). */
    static int inkColor(int set, int base) {
        int main = primaryColor(set, base);
        int r = (main >> 16) & 0xFF, g = (main >> 8) & 0xFF;
        int b = main & 0xFF;
        float f = set == REDMAGIC ? 0.42f
                : set == CARD || set == NEON || set == GLASS
                        || set == GLOW || set == SOFT
                        || set == CORE_NEON ? 0.66f : 0.58f;
        return argb(scale(r, f), scale(g, f), scale(b, f));
    }

    /** Tom claro da forma (topo do gradiente, parte translúcida). */
    static int paleColor(int set, int base) {
        int main = primaryColor(set, base);
        int r = (main >> 16) & 0xFF, g = (main >> 8) & 0xFF;
        int b = main & 0xFF;
        float t = set == APPLE ? 0.45f
                : set == CARD || set == NEON || set == GLASS
                        || set == GLOW || set == SOFT
                        || set == CORE_NEON ? 0.30f : 0.38f;
        return argb(blend(r, 255, t), blend(g, 255, t),
                blend(b, 255, t));
    }

    private static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8)
                | clamp(b);
    }

    /** Gira o matiz mantendo saturação/luminosidade (acento
     *  complementar do Samsung inspirado). */
    private static int hueRotate(int argb, float degrees) {
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2f;
        if (max == min) return argb;
        float d = max - min;
        float s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
        float h;
        if (max == r) h = ((g - b) / d + (g < b ? 6f : 0f)) / 6f;
        else if (max == g) h = ((b - r) / d + 2f) / 6f;
        else h = ((r - g) / d + 4f) / 6f;
        h = (h + degrees / 360f) % 1f;
        float q = l < 0.5f ? l * (1f + s) : l + s - l * s;
        float p = 2f * l - q;
        return argb(Math.round(hueChannel(p, q, h + 1f / 3f) * 255),
                Math.round(hueChannel(p, q, h) * 255),
                Math.round(hueChannel(p, q, h - 1f / 3f) * 255));
    }

    private static float hueChannel(float p, float q, float t) {
        if (t < 0f) t += 1f;
        if (t > 1f) t -= 1f;
        if (t < 1f / 6f) return p + (q - p) * 6f * t;
        if (t < 1f / 2f) return q;
        if (t < 2f / 3f) return p + (q - p) * (2f / 3f - t) * 6f;
        return p;
    }

    private static int[] saturate(int r, int g, int b, float factor) {
        int gray = Math.round(0.299f * r + 0.587f * g + 0.114f * b);
        return new int[]{
                clamp(Math.round(gray + (r - gray) * factor)),
                clamp(Math.round(gray + (g - gray) * factor)),
                clamp(Math.round(gray + (b - gray) * factor))};
    }

    private static int blend(int a, int b, float t) {
        return clamp(Math.round(a * (1f - t) + b * t));
    }

    private static int scale(int v, float factor) {
        return clamp(Math.round(v * factor));
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(255, v);
    }
}
