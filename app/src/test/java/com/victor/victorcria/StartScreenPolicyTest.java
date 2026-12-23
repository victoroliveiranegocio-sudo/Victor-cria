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
        // capa mescla em blur com o fundo: transparente real em
        // TODAS as bordas, solida so no miolo
        ok(StartScreenPolicy.coverAlphaX(0f) == 0,
                "capa transparente na borda esquerda");
        ok(StartScreenPolicy.coverAlphaX(0.20f) == 255,
                "capa solida no miolo horizontal");
        ok(StartScreenPolicy.coverAlphaX(1f) == 0,
                "capa transparente real a direita");
        ok(StartScreenPolicy.coverAlphaY(0f) == 0,
                "capa transparente no topo");
        ok(StartScreenPolicy.coverAlphaY(0.40f) == 255,
                "capa solida no miolo vertical");
        ok(StartScreenPolicy.coverAlphaY(1f) == 0,
                "capa transparente no fim, mescla com a forma");
        ok(StartScreenPolicy.coverAlpha(0.20f, 0.40f) == 255,
                "capa cheia no miolo");
        ok(StartScreenPolicy.coverAlpha(0f, 0.40f) == 0
                && StartScreenPolicy.coverAlpha(0.20f, 0f) == 0
                && StartScreenPolicy.coverAlpha(1f, 1f) == 0,
                "nenhuma borda da capa a mostra");
        int prev = -1;
        for (int i = 0; i <= 4; i++) {
            int a = StartScreenPolicy.coverAlphaX(i / 40f);
            ok(a >= prev, "capa entra em fade na esquerda");
            prev = a;
        }
        prev = 256;
        for (int i = 8; i <= 20; i++) {
            int a = StartScreenPolicy.coverAlphaX(i / 20f);
            ok(a <= prev, "capa esmaece sem voltar a direita");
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
        // celula do painel cabe inteira: 6 fileiras + respiros
        // dentro do painel, sem cortar Historico de links
        for (int screen : new int[]{720, 800, 820, 900}) {
            for (boolean chip : new boolean[]{false, true}) {
                int cell = StartScreenPolicy.panelCellHeightDp(
                        screen, 6, chip);
                int total = 24 + 54 + 76 + (chip ? 56 : 0)
                        + 6 * cell + 5 * 10;
                ok(total <= Math.round(screen * 0.93f) + 6,
                        "grade cabe no painel em " + screen + "dp");
                ok(cell >= 68, "celula com altura de verdade");
            }
        }
        // rodape grande, Menu maior que Loja/Backup
        ok(StartScreenPolicy.footerIconDp(true)
                > StartScreenPolicy.footerIconDp(false),
                "icone do Menu maior que os lados");
        ok(StartScreenPolicy.footerButtonHeightDp(true)
                > StartScreenPolicy.footerButtonHeightDp(false)
                && StartScreenPolicy.footerButtonWidthDp(true)
                > StartScreenPolicy.footerButtonWidthDp(false),
                "botao Menu maior que Loja/Backup");
        ok(StartScreenPolicy.footerIconDp(false) >= 52,
                "botoes do rodape grandes");
        // hub sustentado: voltar do hero por modo
        ok(StartScreenPolicy.heroBackAction(
                StartScreenPolicy.MODE_OPEN)
                == StartScreenPolicy.HERO_BACK_SWALLOW,
                "abertura nao age atras dela");
        ok(StartScreenPolicy.heroBackAction(
                StartScreenPolicy.MODE_HUB_LAYER)
                == StartScreenPolicy.HERO_BACK_RETURN,
                "camada retorna ao acesso anterior");
        ok(StartScreenPolicy.heroBackAction(
                StartScreenPolicy.MODE_HUB_BASE)
                == StartScreenPolicy.HERO_BACK_CONFIRM_EXIT,
                "base confirma a saida");
        System.out.println("StartScreenPolicyTest: " + checks + " checagens");
    }
}
