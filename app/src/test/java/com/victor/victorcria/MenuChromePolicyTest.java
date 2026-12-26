package com.victor.victorcria;

public final class MenuChromePolicyTest {
    private static int checks;
    private static void ok(boolean c, String name) {
        checks++;
        if (!c) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        ok(MenuChromePolicy.dotsAction(false)
                == MenuChromePolicy.DOTS_TAB, "sem imagem: aba");
        ok(MenuChromePolicy.dotsAction(true)
                == MenuChromePolicy.DOTS_IMAGE, "com imagem: imagem");
        ok(MenuChromePolicy.popupFrameHeightDp(800, 12, 12) < 800,
                "popup menor que a tela");
        ok(MenuChromePolicy.popupFrameHeightDp(800, 12, 12) > 600,
                "popup aproveita a tela");
        ok(MenuChromePolicy.popupFrameHeightDp(0, 0, 0) == 640,
                "sem tela: padrao");
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
