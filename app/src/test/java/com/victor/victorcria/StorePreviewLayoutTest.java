package com.victor.victorcria;

/** Previa a esquerda + opcoes a direita contidas na tela. */
public final class StorePreviewLayoutTest {
    private static int checks = 0;

    private static void eq(String name, int expected, int actual) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(name + ": esperado "
                    + expected + ", veio " + actual);
        }
    }

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // retrato comum: previa identificavel, opcoes legiveis,
        // soma exata da largura (sem sobrepor nem vazar)
        eq("previa 360", 158,
                StorePreviewLayout.previewWidthDp(360));
        eq("opcoes 360", 202,
                StorePreviewLayout.optionsWidthDp(360));
        for (int w : new int[]{280, 320, 360, 393, 480, 800,
                1280}) {
            int preview = StorePreviewLayout.previewWidthDp(w);
            int options = StorePreviewLayout.optionsWidthDp(w);
            eq("soma fecha " + w, w, preview + options);
            ok("previa dentro da tela " + w,
                    preview > 0 && preview < w);
            ok("opcoes legiveis " + w,
                    options >= StorePreviewLayout.OPTIONS_MIN_DP);
            ok("previa sob o teto " + w,
                    preview <= StorePreviewLayout.PREVIEW_MAX_DP);
        }
        // paisagem larga: previa no teto, resto pras opcoes
        eq("previa teto paisagem",
                StorePreviewLayout.PREVIEW_MAX_DP,
                StorePreviewLayout.previewWidthDp(1280));
        // desfoque da previa: extremos e monotonicidade
        eq("blur 0 nitido", 0,
                StorePreviewLayout.blurOverlayAlpha(0));
        eq("blur 100 cheio", 255,
                StorePreviewLayout.blurOverlayAlpha(100));
        eq("blur clamp baixo", 0,
                StorePreviewLayout.blurOverlayAlpha(-20));
        eq("blur clamp alto", 255,
                StorePreviewLayout.blurOverlayAlpha(140));
        int last = -1;
        for (int level = 0; level <= 100; level += 5) {
            int alpha = StorePreviewLayout.blurOverlayAlpha(level);
            ok("blur monotono " + level, alpha >= last);
            last = alpha;
        }
        // previa viva segue a secao em edicao
        ok("menu foca rodape",
                StorePreviewLayout.focusForSection("estilo-menu")
                        == StorePreviewLayout.FOCUS_MENU);
        ok("transicao foca transicao",
                StorePreviewLayout.focusForSection("dim-4")
                        == StorePreviewLayout.FOCUS_TRANSITION);
        ok("icones focam icones",
                StorePreviewLayout.focusForSection("dim-1")
                        == StorePreviewLayout.FOCUS_ICONS);
        ok("tamanho foca icones",
                StorePreviewLayout.focusForSection(
                        "tamanho-saturacao")
                        == StorePreviewLayout.FOCUS_ICONS);
        ok("popup foca popup",
                StorePreviewLayout.focusForSection("estilo-popup")
                        == StorePreviewLayout.FOCUS_POPUP);
        ok("lista tela toda",
                StorePreviewLayout.focusForSection(null)
                        == StorePreviewLayout.FOCUS_WHOLE);
        ok("foco com zoom",
                StorePreviewLayout.focusZoom(
                        StorePreviewLayout.FOCUS_MENU) > 1f);
        ok("demo anda pela fileira",
                StorePreviewLayout.demoIndex(0.6f, 4) == 2);
        ok("trechos animados por foco",
                StorePreviewLayout.animatedSegments(
                        StorePreviewLayout.FOCUS_ICONS) == 20
                && StorePreviewLayout.animatedSegments(
                        StorePreviewLayout.FOCUS_MENU) == 5
                && StorePreviewLayout.animatedSegments(
                        StorePreviewLayout.FOCUS_POPUP) == 1
                && StorePreviewLayout.animatedSegments(
                        StorePreviewLayout.FOCUS_WHOLE) == 0
                && StorePreviewLayout.animatedSegments(
                        StorePreviewLayout.FOCUS_HERO) == 0);
        ok("demo segura no fim do trecho",
                StorePreviewLayout.demoT(0.24f, 4) == 1f);
        ok("demo ainda anima em 5/8 do trecho",
                StorePreviewLayout.demoT(0.15625f, 4) < 1f
                && StorePreviewLayout.demoT(0.15625f, 4) > 0.5f);
        System.out.println("StorePreviewLayoutTest: "
                + checks + " checagens ok");
    }
}
