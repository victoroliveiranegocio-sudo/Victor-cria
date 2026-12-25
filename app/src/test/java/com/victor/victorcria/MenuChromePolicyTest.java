package com.victor.victorcria;

public final class MenuChromePolicyTest {
    private static int checks;
    private static void ok(boolean c, String name) {
        checks++;
        if (!c) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        ok(MenuChromePolicy.clampPopupStyle(-3) == 0, "clamp baixo");
        ok(MenuChromePolicy.clampPopupStyle(9) == 1, "clamp alto");
        ok(!MenuChromePolicy.glassPopup(0), "atual nao e vidro");
        ok(MenuChromePolicy.glassPopup(1), "vidro fosco");
        ok(MenuChromePolicy.popupStyleName(1).contains("Vidro"),
                "nome do estilo");
        ok(MenuChromePolicy.dotsAction(false)
                == MenuChromePolicy.DOTS_TAB, "sem imagem: aba");
        ok(MenuChromePolicy.dotsAction(true)
                == MenuChromePolicy.DOTS_IMAGE, "com imagem: imagem");
        ok(MenuChromePolicy.clampMenuStyle(-2) == 0, "menu clamp baixo");
        ok(MenuChromePolicy.clampMenuStyle(9) == 1, "menu clamp alto");
        ok(!MenuChromePolicy.waveFooter(0), "atual sem rodape");
        ok(MenuChromePolicy.waveFooter(1), "VICTOR 001 rodape");
        ok(MenuChromePolicy.menuStyleName(1).equals("VICTOR 001"),
                "nomeacao VICTOR 001");
        ok(MenuChromePolicy.waveBarVisible(1, false, false,
                false, false), "rodape visivel na aba");
        ok(!MenuChromePolicy.waveBarVisible(1, true, false,
                false, false), "rodape some na tela inicial");
        ok(!MenuChromePolicy.waveBarVisible(1, false, true,
                false, false), "rodape some em site/PDF/imagem");
        ok(!MenuChromePolicy.waveBarVisible(0, false, false,
                false, false), "estilo atual sem rodape");
        ok(MenuChromePolicy.footerGradientAlpha(0f) == 0,
                "gradiente transparente no topo");
        ok(MenuChromePolicy.footerGradientAlpha(1f) == 235,
                "gradiente corpo no fim");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 0f) == 10f,
                "recorte inicio");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 1f) == 110f,
                "recorte fim");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 0.5f) == 60f,
                "recorte meio suave");
        ok(MenuChromePolicy.bubbleLift(0f) == 0f, "bolha embaixo");
        ok(MenuChromePolicy.bubbleLift(1f) == 1f, "bolha sobe");
        // popup enquadrado: altura + margens cabem na tela
        int[] heights = {420, 640, 800, 960, 1200};
        for (int h : heights) {
            int ph = MenuChromePolicy.popupFrameHeightDp(h, 10, 12);
            ok(ph + 10 + 12 <= h, "popup cabe em " + h);
            ok(ph >= 240, "popup legivel em " + h);
        }
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
