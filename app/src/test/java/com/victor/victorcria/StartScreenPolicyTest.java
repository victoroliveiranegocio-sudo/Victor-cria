package com.victor.victorcria;

/** Nova tela inicial: capa solida -> transparente real, painel
 *  quase em tela cheia com fim transparente e selecao de aba. */
public final class StartScreenPolicyTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        ok(StartScreenPolicy.coverAlpha(0f) == 255, "capa solida a esquerda");
        ok(StartScreenPolicy.coverAlpha(0.30f) == 255, "capa solida ate 30%");
        ok(StartScreenPolicy.coverAlpha(1f) == 0,
                "capa transparente real a direita");
        int prev = 256;
        for (int i = 0; i <= 20; i++) {
            int a = StartScreenPolicy.coverAlpha(i / 20f);
            ok(a <= prev, "capa esmaece sem voltar");
            prev = a;
        }
        ok(StartScreenPolicy.panelAlpha(0f)
                == StartScreenPolicy.PANEL_TOP_ALPHA, "painel cheio no topo");
        ok(StartScreenPolicy.panelAlpha(1f) == 0,
                "painel transparente no fim, rodape a mostra");
        prev = 256;
        for (int i = 0; i <= 20; i++) {
            int a = StartScreenPolicy.panelAlpha(i / 20f);
            ok(a <= prev, "painel esmaece sem voltar");
            prev = a;
        }
        ok(StartScreenPolicy.panelHeightPx(1000) == 930,
                "painel ocupa quase toda a tela");
        ok(StartScreenPolicy.panelHeightPx(0) == 0, "altura zero segura");
        ok(StartScreenPolicy.splitYPx(1000) == 520, "forma divide a tela");
        ok(StartScreenPolicy.footerMode(false)
                == StartScreenPolicy.FOOTER_HERO, "rodape do hero");
        ok(StartScreenPolicy.footerMode(true)
                == StartScreenPolicy.FOOTER_PANEL, "rodape transformado");
        ok(!StartScreenPolicy.tapEntersTab(6, 11),
                "primeiro toque seleciona a aba");
        ok(StartScreenPolicy.tapEntersTab(11, 11),
                "segundo toque entra na aba selecionada");
        ok(StartScreenPolicy.clampTab(11, 12, 6) == 11, "aba valida");
        ok(StartScreenPolicy.clampTab(99, 12, 6) == 6, "aba invalida cai no perfil");
        System.out.println("StartScreenPolicyTest: " + checks + " checagens");
    }
}
