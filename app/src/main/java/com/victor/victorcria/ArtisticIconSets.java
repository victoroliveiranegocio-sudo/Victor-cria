package com.victor.victorcria;

/**
 * Conjuntos artísticos predefinidos, inspirados no estilo visual
 * associado a Samsung, Xiaomi, Apple e RedMagic — só inspiração
 * de linguagem (cor, traço, brilho, clima gamer), sem copiar
 * material proprietário, ícone, logo ou marca de nenhuma delas.
 * Os desenhos são os glifos do próprio VICTOR CRIA, casados com
 * todas as funções do catálogo e gravados como PNG de fundo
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
    static final int COUNT = 4;

    static final class Set {
        final String id, label, inspiration, description;
        /** Estilo de desenho base do app (Appearance.ICON_*). */
        final int baseStyle;
        /** Fundo de referência p/ a cor adaptativa nascer legível. */
        final int referenceBg;
        Set(String id, String label, String inspiration,
            String description, int baseStyle, int referenceBg) {
            this.id = id; this.label = label;
            this.inspiration = inspiration;
            this.description = description;
            this.baseStyle = baseStyle;
            this.referenceBg = referenceBg;
        }
    }

    static final Set[] SETS = {
        new Set("samsung-inspirado", "Samsung inspirado (artístico)",
                "Samsung",
                "Cores vivas e limpas, preenchimento cheio e leitura "
                        + "imediata, no clima dos temas coloridos "
                        + "associados à Samsung — desenho próprio do app.",
                0 /* ICON_CURRENT */, 0xFF20242A),
        new Set("xiaomi-inspirado", "Xiaomi inspirado (artístico)",
                "Xiaomi",
                "Vidro escuro com brilho interno e cores quentes "
                        + "saturadas, no clima dos temas de vidro "
                        + "associados à Xiaomi — desenho próprio do app.",
                5 /* ICON_GLASS_DARK */, 0xFF101418),
        new Set("apple-inspirado", "Apple inspirado (artístico)",
                "Apple",
                "Traço fino, neutro e minimalista, quase monocromático "
                        + "com leve azul, no clima limpo associado à "
                        + "Apple — desenho próprio do app.",
                3 /* ICON_LINE */, 0xFFF2F2F7),
        new Set("redmagic-inspirado", "RedMagic inspirado (artístico)",
                "RedMagic",
                "Traço grosso gamer em vermelho neon sobre clima "
                        + "escuro, no espírito esportivo associado à "
                        + "RedMagic — desenho próprio do app.",
                2 /* ICON_SQUARE */, 0xFF0B0B10),
    };

    static Set set(int index) {
        return index >= 0 && index < COUNT ? SETS[index] : null;
    }

    /** Transforma a cor de um pixel do glifo para a linguagem do
     *  conjunto, preservando o alfa (fundo transparente continua
     *  transparente; nada vira moldura atrás do desenho). */
    static int transformColor(int set, int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) return 0;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        switch (set) {
            case SAMSUNG: {
                int[] c = saturate(r, g, b, 1.28f);
                r = scale(c[0], 1.05f); g = scale(c[1], 1.05f);
                b = scale(c[2], 1.05f);
                break;
            }
            case XIAOMI: {
                int[] c = saturate(r, g, b, 1.16f);
                r = scale(c[0], 1.07f); g = scale(c[1], 1.02f);
                b = scale(c[2], 0.92f);
                break;
            }
            case APPLE: {
                int gray = Math.round(0.299f * r + 0.587f * g
                        + 0.114f * b);
                r = blend(r, gray, 0.82f);
                g = blend(g, gray, 0.82f);
                b = scale(blend(b, gray, 0.78f), 1.06f);
                break;
            }
            case REDMAGIC: {
                int[] c = saturate(r, g, b, 1.45f);
                int lum = Math.round(0.299f * c[0] + 0.587f * c[1]
                        + 0.114f * c[2]);
                // neon vermelho gamer: sombra vinho, meio vermelho,
                // luz laranja — mantendo um resto da cor original
                int nr = Math.min(255, 90 + lum);
                int ng = Math.round(lum * lum / 255f * 0.45f);
                int nb = Math.round(40 + lum * 0.25f);
                r = blend(c[0], nr, 0.62f);
                g = blend(c[1], ng, 0.62f);
                b = blend(c[2], nb, 0.62f);
                break;
            }
            default:
                break;
        }
        return (alpha << 24) | (clamp(r) << 16)
                | (clamp(g) << 8) | clamp(b);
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
