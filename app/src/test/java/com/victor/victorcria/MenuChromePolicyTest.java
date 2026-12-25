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
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
