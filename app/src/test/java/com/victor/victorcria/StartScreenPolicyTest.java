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
        ok(StartScreenPolicy.coverAlphaX(0.24f) == 255,
                "capa solida no miolo horizontal");
        ok(StartScreenPolicy.coverAlphaX(1f) == 0,
                "capa transparente real a direita");
        ok(StartScreenPolicy.coverAlphaY(0f) == 0,
                "capa transparente no topo");
        ok(StartScreenPolicy.coverAlphaY(0.40f) == 255,
                "capa solida no miolo vertical");
        ok(StartScreenPolicy.coverAlphaY(1f) == 0,
                "capa transparente no fim, mescla com a forma");
        ok(StartScreenPolicy.coverAlpha(0.24f, 0.40f) == 255,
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
        ok(StartScreenPolicy.tapEntersTab(6, 11),
                "um toque entra direto na aba");
        ok(StartScreenPolicy.tapEntersTab(11, 11),
                "toque na aba atual tambem entra direto");
        ok(StartScreenPolicy.menuTapAction(false)
                == StartScreenPolicy.MENU_TAP_OPEN_PANEL,
                "menu 1o toque abre as abas");
        ok(StartScreenPolicy.menuTapAction(true)
                == StartScreenPolicy.MENU_TAP_CLOSE_TO_HERO,
                "menu 2o toque volta a tela inicial, nao entra em aba");
        // roteamento do rodape simulado: Backup no hero entra
        // direto nas opcoes de backup (nunca abre o painel);
        // com painel aberto o botao e Submenus; Menu abre/fecha
        ok(StartScreenPolicy.backupTapAction(false)
                == StartScreenPolicy.BACKUP_TAP_ENTER_BACKUP,
                "backup no hero entra direto no backup, sem menu");
        ok(StartScreenPolicy.backupTapAction(true)
                == StartScreenPolicy.BACKUP_TAP_SUBMENUS,
                "backup com painel aberto vira submenus");
        ok(StartScreenPolicy.clampTab(11, 12, 6) == 11, "aba valida");
        ok(StartScreenPolicy.clampTab(99, 12, 6) == 6, "aba invalida cai no perfil");
        // celula do painel cabe inteira: 6 fileiras + respiros
        // dentro do painel, sem cortar Historico de links
        for (int screen : new int[]{720, 800, 820, 900}) {
            for (boolean chip : new boolean[]{false, true}) {
                int cell = StartScreenPolicy.panelCellHeightDp(
                        screen, 6, chip, 70);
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
        // ondas subidas e grossas: centros acima da divisao,
        // faixa passando por tras da foto (topo acima do meio
        // dela) e cobrindo o recorte da capa (~metade da tela),
        // sem descer sobre nome/foco/data
        for (int band = 0; band < 2; band++) {
            ok(StartScreenPolicy.WAVE_CENTER_FRACTIONS[band] < 0f,
                    "onda " + band + " subida acima da divisao");
            ok(StartScreenPolicy.WAVE_THICKNESS_FRACTIONS[band]
                    >= 0.046f, "onda " + band + " grossa");
            ok(StartScreenPolicy.waveBandTopFraction(band) < 0.50f
                    && StartScreenPolicy.waveBandBottomFraction(band)
                            > 0.49f,
                    "onda " + band + " cobre o recorte da capa");
            ok(StartScreenPolicy.waveEdgeAlpha(band) > 0,
                    "onda " + band + " presente ate as pontas");
        }
        ok(StartScreenPolicy.waveBandTopFraction(0) < 0.46f,
                "onda de cima passa por tras da foto");
        ok(StartScreenPolicy.waveBandBottomFraction(1) <= 0.535f,
                "ondas nao descem sobre nome/foco/data");
        // previa aberta: ondas descem para a borda inferior
        // da previa (0.60 no retrato), emoldurando essa borda
        // em vez de atravessarem o meio da previa; sem previa
        // o deslocamento e zero (posicao da capa)
        ok(StartScreenPolicy.wavePreviewOffsetFraction(0.60f)
                > 0.08f,
                "ondas descem com a previa aberta");
        ok(StartScreenPolicy.wavePreviewBandTopFraction(0, 0.60f)
                > 0.52f,
                "onda de cima sai do meio da previa");
        ok(StartScreenPolicy.wavePreviewBandBottomFraction(0, 0.60f)
                < 0.60f
                && StartScreenPolicy
                        .wavePreviewBandTopFraction(1, 0.60f) < 0.60f
                && StartScreenPolicy
                        .wavePreviewBandBottomFraction(1, 0.60f)
                        > 0.60f,
                "ondas emolduram a borda inferior da previa");
        // mesmo comportamento em TODAS as abas e caminhos:
        // retrato (0.60), paisagem (0.80) e expansao/reverso
        // (borda descendo/subindo ate 1.00) — as faixas sempre
        // emolduram a borda inferior, nunca o meio da previa
        for (float bottom : new float[]{0.60f, 0.70f, 0.80f,
                0.90f, 1.00f}) {
            ok(StartScreenPolicy
                    .wavePreviewBandBottomFraction(0, bottom)
                    < bottom
                    && StartScreenPolicy
                            .wavePreviewBandTopFraction(1, bottom)
                            < bottom
                    && StartScreenPolicy
                            .wavePreviewBandBottomFraction(1,
                                    bottom) > bottom - 0.03f,
                    "ondas emolduram borda em " + bottom);
        }
        ok(StartScreenPolicy.PREVIEW_FADE_BOTTOM_START < 0.85f
                && StartScreenPolicy.PREVIEW_EDGE_BLUR_EXTRA_DP > 0,
                "borda da previa esmaece com desfoque atras");
        // painel no teto do slider: celula cresce com o icone,
        // sem cortar; no padrao cabe inteiro sem rolar
        int cellMax = StartScreenPolicy.panelCellHeightDp(
                800, 6, true, VisualTuning.ICON_MAX_PERCENT);
        ok(cellMax >= Design.iconDp(true, false, true,
                VisualTuning.ICON_MAX_PERCENT) + 16,
                "celula do painel acompanha icone no teto");
        ok(StartScreenPolicy.panelCellHeightDp(800, 6, true)
                <= 92, "celula padrao cabe no painel");
        ok(StartScreenPolicy.panelCellHeightDp(720, 6, true)
                >= Design.iconDp(true, false, true,
                        VisualTuning.ICON_DEFAULT_PERCENT) + 16,
                "tela baixa rola em vez de cortar o icone");
        System.out.println("StartScreenPolicyTest: " + checks + " checagens");
    }
}
