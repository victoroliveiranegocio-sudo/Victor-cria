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
        // tamanho da janela 2x2 e so do Design (retrato
        // marcado e paisagem que cabe nas 2 fileiras)
        ok(Design.windowHeightDp(393, 873) == 559
                && Design.windowHeightDp(873, 393) == 362,
                "janela retrato/paisagem fonte unica");
        ok(MenuChromePolicy.telegramBarVisible(false, false,
                false, false, false, false, false, false),
                "barra telegram nas abas");
        ok(MenuChromePolicy.telegramBarVisible(true, false,
                false, false, false, false, false, false),
                "rodape presente na tela inicial");
        ok(MenuChromePolicy.telegramBarVisible(false, true,
                false, false, false, false, false, false),
                "rodape presente com menu aberto");
        ok(!MenuChromePolicy.menuRowHasBox(),
                "menu so textos, sem caixa atras");
        ok(MenuChromePolicy.FOOTER_ICON_DP >= 32
                && MenuChromePolicy.FOOTER_BAR_HEIGHT_DP >= 72
                && MenuChromePolicy.FOOTER_ELEVATION_DP > 32,
                "rodape reconhecivel e nunca coberto");
        ok(!MenuChromePolicy.telegramBarVisible(false, false,
                false, true, false, false, false, false),
                "barra some no visualizador");
        ok(!MenuChromePolicy.telegramBarVisible(false, false,
                true, false, false, false, false, false),
                "barra some no site");
        ok(!MenuChromePolicy.telegramBarVisible(false, false,
                false, false, false, true, false, false),
                "barra some em tela cheia");
        ok(!MenuChromePolicy.telegramBarVisible(false, false,
                false, false, false, false, false, true),
                "barra some selecionando");
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
