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
        ok(MenuChromePolicy.waveBarVisible(1, true, false,
                false, false),
                "rodape substitui botoes do hero");
        ok(MenuChromePolicy.waveSelected(true, 3, -1)
                == MenuChromePolicy.WAVE_HOME,
                "hero sem previa: casinha selecionada");
        ok(MenuChromePolicy.waveTapAction(true, 5,
                MenuChromePolicy.WAVE_HOME)
                == MenuChromePolicy.WAVE_TAP_HOME,
                "casinha do rodape volta ao inicio");
        ok(MenuChromePolicy.waveExpandFraction(0f) == 0f
                && MenuChromePolicy.waveExpandFraction(1f) == 1f,
                "expansao/reverso pontas suaves");
        ok(MenuChromePolicy.waveSelected(true, 3, 5) == 5,
                "hero seleciona aba em previa");
        ok(MenuChromePolicy.waveSelected(false, 3, 5) == 3,
                "aba seleciona aba em uso");
        ok(MenuChromePolicy.waveInitialPreviewTab(true, 7)
                == 7,
                "regresso previa da aba onde parou");
        ok(MenuChromePolicy.waveInitialPreviewTab(true, -1)
                == -1, "abertura sem previa, casinha");
        ok(MenuChromePolicy.waveInitialPreviewTab(false, 7)
                == -1, "estilo atual sem previa rodape");
        ok(MenuChromePolicy.waveKeepFooterScroll(7, 7, true),
                "mesma selecao preserva fileira");
        ok(!MenuChromePolicy.waveKeepFooterScroll(7, 8, true),
                "troca de selecao rola ate a aba");
        ok(!MenuChromePolicy.waveKeepFooterScroll(7, 7,
                false), "remontagem recentraliza");
        ok(MenuChromePolicy.waveTapAction(true, -1, 5)
                == MenuChromePolicy.WAVE_TAP_PREVIEW,
                "1o toque no hero mostra previa");
        ok(MenuChromePolicy.waveTapAction(true, 2, 5)
                == MenuChromePolicy.WAVE_TAP_PREVIEW,
                "outra aba troca a previa");
        ok(MenuChromePolicy.waveTapAction(true, 5, 5)
                == MenuChromePolicy.WAVE_TAP_ENTER,
                "2o toque no mesmo icone entra");
        ok(MenuChromePolicy.waveTapAction(false, 5, 5)
                == MenuChromePolicy.WAVE_TAP_SWITCH,
                "dentro da aba troca direto");
        ok(MenuChromePolicy.wavePreviewExpandScale(0f, 2.2f)
                == 1f, "expansao comeca na capa");
        ok(MenuChromePolicy.wavePreviewExpandScale(1f, 2.2f)
                == 2.2f, "expansao ocupa tela inteira");
        float mid = MenuChromePolicy
                .wavePreviewExpandScale(0.5f, 2.2f);
        ok(mid > 1f && mid < 2.2f, "expansao suave no meio");
        ok(!MenuChromePolicy.waveBarVisible(1, false, true,
                false, false), "rodape some em site/PDF/imagem");
        ok(MenuChromePolicy.waveBarVisible(1, true, true,
                false, false),
                "hero com site atras mantem rodape");
        ok(MenuChromePolicy.waveBarVisible(1, true, true,
                true, true),
                "hero sempre com rodape ao voltar dos links");
        ok(!MenuChromePolicy.waveBarVisible(0, true, true,
                false, false), "estilo atual sem rodape no hero");
        ok(!MenuChromePolicy.waveBarVisible(0, false, false,
                false, false), "estilo atual sem rodape");
        ok(MenuChromePolicy.waveFooterScrollAction(
                false, 40, 28)
                == MenuChromePolicy.WAVE_FOOTER_HIDE,
                "rolar para baixo oculta rodape");
        ok(MenuChromePolicy.waveFooterScrollAction(
                false, 10, 28)
                == MenuChromePolicy.WAVE_FOOTER_KEEP,
                "rolagem curta mantem rodape");
        ok(MenuChromePolicy.waveFooterScrollAction(
                true, -40, 28)
                == MenuChromePolicy.WAVE_FOOTER_SHOW,
                "rolar para cima retorna rodape");
        ok(MenuChromePolicy.waveFooterScrollAction(
                true, 40, 28)
                == MenuChromePolicy.WAVE_FOOTER_KEEP,
                "oculto segue oculto descendo");
        ok(MenuChromePolicy.footerGradientAlpha(0f) == 0,
                "gradiente transparente no topo");
        ok(MenuChromePolicy.footerGradientAlpha(1f) == 235,
                "gradiente corpo no fim");
        ok(MenuChromePolicy.footerGradientAlpha(0.25f) < 60,
                "gradiente comeco lento sem corte duro");
        ok(MenuChromePolicy.footerGradientAlpha(0.5f) > 100
                && MenuChromePolicy.footerGradientAlpha(0.5f) < 140,
                "gradiente meio suave");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 0f) == 10f,
                "recorte inicio");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 1f) == 110f,
                "recorte fim");
        ok(MenuChromePolicy.notchCenter(10f, 110f, 0.5f) == 60f,
                "recorte meio suave");
        ok(MenuChromePolicy.bubbleLift(0f) == 0f, "bolha embaixo");
        ok(MenuChromePolicy.bubbleLift(1f) == 1f, "bolha sobe");
        ok(Motion.WAVE_SWITCH_MS == 450L
                && Motion.duration(Motion.WAVE_SWITCH_MS)
                        == 450L,
                "relogio unico previa+rodape calmo 1x");
        // popup enquadrado: altura + margens cabem na tela
        int[] heights = {420, 640, 800, 960, 1200};
        for (int h : heights) {
            int ph = MenuChromePolicy.popupFrameHeightDp(h, 10, 12);
            ok(ph + 10 + 12 <= h, "popup cabe em " + h);
            ok(ph >= 240, "popup legivel em " + h);
        }
        // rodape contido em qualquer tamanho do ajuste
        // (133% do print incl.): icone + respiro cabe na
        // bolha, celula e barra acompanham, nada cortado
        int[] percents = {70, 100, 115, 133, 220};
        for (int pct : percents) {
            int selReq = Design.navIconDp(true, pct);
            int unselReq = Design.navIconDp(false, pct);
            int bubble = MenuChromePolicy.waveBubbleDp(selReq);
            int sel = MenuChromePolicy.waveIconDp(true,
                    selReq, selReq);
            int unsel = MenuChromePolicy.waveIconDp(false,
                    unselReq, selReq);
            ok(sel + MenuChromePolicy.WAVE_BUBBLE_PAD_DP
                    <= bubble, "icone cabe na bolha " + pct);
            ok(unsel < sel, "selecionada maior " + pct);
            ok(unsel + MenuChromePolicy.WAVE_BUBBLE_PAD_DP
                    <= bubble, "outras cabem " + pct);
            ok(MenuChromePolicy.waveCellDp(selReq)
                    >= bubble + 12, "celula contem " + pct);
            ok(MenuChromePolicy.waveBarHeightDp(selReq)
                    >= bubble + 46, "barra contem " + pct);
            ok(bubble <= MenuChromePolicy.WAVE_BUBBLE_MAX_DP,
                    "bolha com teto " + pct);
        }
        ok(MenuChromePolicy.waveBubbleDp(
                Design.navIconDp(true, 133))
                > MenuChromePolicy.waveBubbleDp(
                        Design.navIconDp(true, 70)),
                "bolha acompanha o ajuste");
        // icone selecionado cresce sem borda/circulo:
        // comeca no tamanho normal, termina maior, meio
        // do caminho entre os dois, sem salto
        ok(MenuChromePolicy.waveIconGrowScale(40, 56, 0f)
                == 1f, "crescimento comeca normal");
        ok(MenuChromePolicy.waveIconGrowScale(40, 56, 1f)
                > 1.3f, "crescimento termina maior");
        float growMid = MenuChromePolicy
                .waveIconGrowScale(40, 56, 0.5f);
        ok(growMid > 1f && growMid
                < MenuChromePolicy.waveIconGrowScale(
                        40, 56, 1f), "crescimento suave meio");
        ok(MenuChromePolicy.waveIconGrowScale(56, 40, 1f)
                == 1f, "sem crescimento invertido");
        ok(MenuChromePolicy.waveIconGrowScale(10, 100, 1f)
                <= 1.45f, "crescimento com teto contido");
        System.out.println("MenuChromePolicyTest: " + checks
                + " checagens ok");
    }
}
