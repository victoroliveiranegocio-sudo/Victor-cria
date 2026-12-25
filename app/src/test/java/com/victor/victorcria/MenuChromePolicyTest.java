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
        ok(MenuChromePolicy.bottomMenuVisible(false, false,
                false, false, false, false, false), "aba: visivel");
        ok(!MenuChromePolicy.bottomMenuVisible(true, false,
                false, false, false, false, false), "hero: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, true,
                false, false, false, false, false), "viewer: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, false,
                true, false, false, false, false), "site: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, false,
                false, true, false, false, false), "leitor: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, false,
                false, false, true, false, false), "cheia: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, false,
                false, false, false, true, false), "selecao: fora");
        ok(!MenuChromePolicy.bottomMenuVisible(false, false,
                false, false, false, false, true), "popup: fora");
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
