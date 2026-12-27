package com.victor.victorcria;

/** Caminho unico de cor: identidades claro/escuro dele,
 *  foto propria predominando, migracao antiga e contraste. */
public final class UiPaletteTest {
    private static int checks = 0;
    private static void check(boolean ok, String name) {
        checks++;
        if (!ok) throw new AssertionError("FALHOU: " + name);
    }
    private static void contrast(UiPalette.Palette p,
            String where) {
        check(UiPalette.contrastRatio(p.text, p.bg) >= 4.5f,
                where + " texto/fundo");
        check(UiPalette.contrastRatio(p.text, p.surface)
                >= 4.5f, where + " texto/superficie");
        check(UiPalette.contrastRatio(p.textDim, p.bg)
                >= 4.5f, where + " subtexto/fundo");
        check(UiPalette.contrastRatio(p.accent, p.bg) >= 4.5f,
                where + " acento/fundo");
        check(UiPalette.contrastRatio(p.accentText, p.accent)
                >= 4.5f, where + " tinta sobre acento");
    }
    public static void main(String[] args) {
        // CLARO pastel dele: fundo exato, texto preto puro
        UiPalette.Palette claro = UiPalette.identityPalette(false);
        check(claro.bg == 0xFFFBF7FF, "claro fundo lavanda");
        check(claro.text == 0xFF000000, "claro texto preto");
        check(claro.light, "claro e claro");
        contrast(claro, "claro");
        // ESCURO roxo profundo dele: texto branco puro
        UiPalette.Palette escuro = UiPalette.identityPalette(true);
        check(escuro.bg == 0xFF0D0218, "escuro fundo roxo");
        check(escuro.text == 0xFFFFFFFF, "escuro texto branco");
        check(!escuro.light, "escuro e escuro");
        contrast(escuro, "escuro");
        // caminho unico sem foto = identidade do modo
        check(UiPalette.paletteFor(false, null).bg == claro.bg,
                "sem foto claro = identidade");
        check(UiPalette.paletteFor(true, null).bg == escuro.bg,
                "sem foto escuro = identidade");
        // foto propria predomina e grading nasce dela
        int[][] fotos = {
            {0xFFEAF2F8, 0xFFF7FBFD, 0xFF2AABEE},
            {0xFF12081F, 0xFF241040, 0xFF7C3AED},
            {0xFF3E7C4F, 0xFF4C8F5F, 0xFFFFD54F},
            {0xFFFDFDFD, 0xFFFFFFFF, 0xFFFFEB3B},
            {0xFF050505, 0xFF101010, 0xFF1A237E},
        };
        for (int[] f : fotos) {
            UiPalette.Palette p = UiPalette.paletteFor(true, f);
            contrast(p, "foto "
                    + Integer.toHexString(f[0]));
            check(p.text == 0xFF000000
                    || p.text == 0xFFFFFFFF,
                    "foto tinta pura preto/branco");
            // modo lembrado nao briga com a foto
            UiPalette.Palette q = UiPalette.paletteFor(false, f);
            check(q.bg == p.bg && q.text == p.text
                    && q.accent == p.accent,
                    "foto manda nos dois modos");
        }
        UiPalette.Palette verde = UiPalette.photoPalette(
                new int[]{0xFF3E7C4F, 0xFF4C8F5F, 0xFFFFD54F});
        int gv = (verde.surface >> 8) & 0xFF;
        check(gv > ((verde.surface >> 16) & 0xFF)
                && gv > (verde.surface & 0xFF),
                "foto verde tinge superficie de verde");
        // migracao antiga: branco frio->claro, resto->escuro
        check(!UiPalette.migrateDark(0, UiPalette.UI_BRANCO_FRIO),
                "branco frio migra p/ claro");
        check(UiPalette.migrateDark(0, UiPalette.UI_ESTILO_A),
                "estilo A migra p/ escuro");
        check(UiPalette.migrateDark(0, UiPalette.UI_PRETO_AMOLED),
                "amoled migra p/ escuro");
        check(UiPalette.migrateDark(1, UiPalette.UI_BRANCO_FRIO)
                == false, "gradiente lembrado nao revive");
        check(UiPalette.gradientPalette(3).bg == escuro.bg,
                "gradiente legado cai no escuro");
        check(UiPalette.palette(UiPalette.UI_BRANCO_FRIO, null)
                .bg == claro.bg, "legado claro = identidade clara");
        check(UiPalette.palette(UiPalette.UI_PRETO_AMOLED, null)
                .bg == escuro.bg, "legado amoled = identidade escura");
        System.out.println("UiPaletteTest: " + checks + " checks ok");
    }
}
