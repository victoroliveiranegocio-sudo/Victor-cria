package com.victor.victorcria;

/** Quatro UIs: paletas, migração de modo e contraste WCAG
 *  (texto e acento >= 4.5) incl. foto clara/escura simulada. */
public final class UiPaletteTest {
    private static int checks = 0;

    private static void check(boolean ok, String name) {
        checks++;
        if (!ok) throw new AssertionError("FALHOU: " + name);
    }

    public static void main(String[] args) {
        // migração: modo ausente/inválido cai no Estilo A
        check(UiPalette.clampMode(-1) == UiPalette.UI_ESTILO_A,
                "negativo -> Estilo A");
        check(UiPalette.clampMode(99) == UiPalette.UI_ESTILO_A,
                "desconhecido -> Estilo A");
        check(UiPalette.clampMode(1) == UiPalette.UI_BRANCO_FRIO,
                "1 = branco frio");
        check(UiPalette.clampMode(2) == UiPalette.UI_PRETO_AMOLED,
                "2 = preto AMOLED");
        check(UiPalette.clampMode(3) == UiPalette.UI_IMAGEM_FUNDO,
                "3 = imagem de fundo");

        int[][] derivedCases = {
            null,
            // foto clara (praia): fundo claro, acento azul
            {0xFFEAF2F8, 0xFFF7FBFD, 0xFF2AABEE},
            // foto escura (noite roxa)
            {0xFF12081F, 0xFF241040, 0xFF7C3AED},
            // foto média saturada (verde) — pior caso p/ tinta
            {0xFF3E7C4F, 0xFF4C8F5F, 0xFFFFD54F},
            // foto quase branca / quase preta
            {0xFFFDFDFD, 0xFFFFFFFF, 0xFFFFEB3B},
            {0xFF050505, 0xFF101010, 0xFF1A237E},
        };
        for (int mode = 0; mode <= 3; mode++) {
          for (int grad = -1; grad < VictorGradients.count() + 1; grad++) {
            for (int[] derived : derivedCases) {
                UiPalette.Palette p = UiPalette.palette(mode, derived, grad);
                String where = "UI " + mode + " derived="
                        + (derived == null ? "null"
                                : Integer.toHexString(derived[0]));
                check(UiPalette.contrastRatio(p.text, p.bg) >= 4.5f,
                        where + " texto/fundo");
                check(UiPalette.contrastRatio(p.text, p.surface) >= 4.5f,
                        where + " texto/superfície");
                check(UiPalette.contrastRatio(p.textDim, p.bg) >= 4.5f,
                        where + " textoDim/fundo");
                check(UiPalette.contrastRatio(p.accent, p.bg) >= 4.5f,
                        where + " acento/fundo");
                check(UiPalette.contrastRatio(p.accent, p.surface) >= 4.5f,
                        where + " acento/superfície");
                check(UiPalette.contrastRatio(p.accentText, p.accent) >= 4.5f,
                        where + " tinta sobre acento");
            }
          }
        }
        // registro de gradientes do Victor
        check(VictorGradients.count() >= 9, "5 do Victor + 4 paletas");
        check(VictorGradients.clampIndex(999) == 0,
                "gradiente desconhecido -> padrão");
        check(VictorGradients.clampIndex(-3) == 0,
                "gradiente negativo -> padrão");
        for (int i = 0; i < VictorGradients.count(); i++) {
            VictorGradients.Gradient g = VictorGradients.get(i);
            check(g.name != null && !g.name.isEmpty()
                    && g.stops().length == 5,
                    "gradiente " + i + " nome+topo/centro/base");
            check(UiPalette.relativeLuminance(g.center) < 0.08f,
                    "gradiente " + i + " centro calmo escuro");
        }

        // identidade de cada UI: escala monocromática própria
        UiPalette.Palette a = UiPalette.palette(
                UiPalette.UI_ESTILO_A, null, 0);
        check(!a.light && UiPalette.relativeLuminance(a.bg) < 0.08f, "Estilo A escala escura calma");
        check(UiPalette.relativeLuminance(a.bg)
                < UiPalette.relativeLuminance(a.surface)
                && UiPalette.relativeLuminance(a.surface)
                < UiPalette.relativeLuminance(a.surfaceAlt),
                "Estilo A degraus da mesma escala");
        UiPalette.Palette frio = UiPalette.palette(
                UiPalette.UI_BRANCO_FRIO, null);
        check(frio.light, "branco frio é claro");
        int r = (frio.bg >> 16) & 0xFF, b = frio.bg & 0xFF;
        check(b >= r, "branco frio não é quente (azul >= vermelho)");
        check(UiPalette.relativeLuminance(frio.bg)
                > UiPalette.relativeLuminance(frio.surface)
                && UiPalette.relativeLuminance(frio.surface)
                > UiPalette.relativeLuminance(frio.surfaceAlt),
                "branco frio: botoes menos abertos que o fundo");
        for (int c : new int[]{frio.bg, frio.surface,
                frio.surfaceAlt, frio.border}) {
            check((c & 0xFF) >= ((c >> 16) & 0xFF),
                    "branco frio frio em toda a escala");
        }
        UiPalette.Palette amoled = UiPalette.palette(
                UiPalette.UI_PRETO_AMOLED, null);
        check(amoled.bg == 0xFF000000, "preto AMOLED puro");
        for (int c : new int[]{amoled.surface, amoled.surfaceAlt,
                amoled.border}) {
            int cr = (c >> 16) & 0xFF, cg = (c >> 8) & 0xFF,
                    cb = c & 0xFF;
            check(Math.max(cr, Math.max(cg, cb))
                    - Math.min(cr, Math.min(cg, cb)) <= 8,
                    "AMOLED escala neutra sem matiz");
        }
        // gradiente nunca recolore a base: fundo, superficies,
        // borda e textos iguais p/ qualquer gradiente; so o
        // acento e o glow contido mudam
        for (int mode = 0; mode <= 3; mode++) {
            int[] der = mode == UiPalette.UI_IMAGEM_FUNDO
                    ? new int[]{0xFF3E7C4F, 0xFF4C8F5F, 0xFFFFD54F}
                    : null;
            UiPalette.Palette first = UiPalette.palette(mode, der, 0);
            for (int grad = 1; grad < VictorGradients.count(); grad++) {
                UiPalette.Palette p = UiPalette.palette(mode, der, grad);
                check(p.bg == first.bg && p.surface == first.surface
                        && p.surfaceAlt == first.surfaceAlt
                        && p.border == first.border
                        && p.text == first.text
                        && p.textDim == first.textDim,
                        "UI " + mode + " base nao muda c/ gradiente "
                                + grad);
            }
        }
        // imagem sem foto escolhida = Estilo A
        UiPalette.Palette semFoto = UiPalette.palette(
                UiPalette.UI_IMAGEM_FUNDO, null, 0);
        check(semFoto.bg == a.bg && semFoto.surface == a.surface,
                "imagem sem foto cai no Estilo A");
        // imagem com foto: app inteiro ambientado nela —
        // escala monocromatica derivada, botoes menos abertos
        UiPalette.Palette fotoVerde = UiPalette.palette(
                UiPalette.UI_IMAGEM_FUNDO,
                new int[]{0xFF3E7C4F, 0xFF4C8F5F, 0xFFFFD54F});
        UiPalette.Palette fotoRoxa = UiPalette.palette(
                UiPalette.UI_IMAGEM_FUNDO,
                new int[]{0xFF7C3AED, 0xFF9B22F5, 0xFFFE37FE});
        check(fotoVerde.bg == 0xFF3E7C4F
                && fotoRoxa.bg == 0xFF7C3AED,
                "imagem manda no fundo derivado");
        check(fotoVerde.surface != fotoRoxa.surface
                && fotoVerde.border != fotoRoxa.border,
                "superficie/borda ambientadas na imagem");
        for (UiPalette.Palette foto : new UiPalette.Palette[]{
                fotoVerde, fotoRoxa,
                UiPalette.palette(UiPalette.UI_IMAGEM_FUNDO,
                        new int[]{0xFFEAF2F8, 0xFFF7FBFD,
                                0xFF2AABEE}),
                UiPalette.palette(UiPalette.UI_IMAGEM_FUNDO,
                        new int[]{0xFF12081F, 0xFF241040,
                                0xFFB388FF})}) {
            check(UiPalette.relativeLuminance(foto.bg)
                    > UiPalette.relativeLuminance(foto.surface)
                    && UiPalette.relativeLuminance(foto.surface)
                    > UiPalette.relativeLuminance(foto.surfaceAlt),
                    "imagem: botoes menos abertos que o fundo");
        }
        int gv = (fotoVerde.surface >> 8) & 0xFF;
        check(gv > ((fotoVerde.surface >> 16) & 0xFF)
                && gv > (fotoVerde.surface & 0xFF),
                "imagem verde tinge o vidro de verde");
        check((fotoRoxa.surface & 0xFF)
                > ((fotoRoxa.surface >> 8) & 0xFF),
                "imagem roxa tinge o vidro de roxo");

        System.out.println("UiPaletteTest: " + checks + " checks ok");
    }
}
