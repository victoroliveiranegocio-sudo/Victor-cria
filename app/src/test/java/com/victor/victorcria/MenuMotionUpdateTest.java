package com.victor.victorcria;

/** Menu compacto (voltar/avançar + grade), velocidade 1x das
 *  animações e política do pop-up de atualização. JVM pura. */
public final class MenuMotionUpdateTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // velocidades configuraveis, padrao 1x em tudo
        for (int c = 0; c < Motion.CAT_COUNT; c++) {
            ok(Motion.speedPercent(c) == 100,
                    "padrao 1x categoria " + c);
            ok(Motion.duration(660L, c) == 660L,
                    "base intacta a 1x categoria " + c);
        }
        ok(Motion.duration(200L) == 200L, "200ms a 1x = 200ms");
        ok(Motion.duration(0L) == 0L, "zero continua zero");
        ok(Motion.duration(1L) >= 1L, "nunca zera animacao curta");
        // 2x dura metade, 0,5x dura o dobro, geral multiplica
        Motion.setSpeedPercent(Motion.CAT_JANELAS, 200);
        ok(Motion.duration(660L, Motion.CAT_JANELAS) == 330L,
                "janelas 2x metade do tempo");
        ok(Motion.duration(660L, Motion.CAT_TELAS) == 660L,
                "outra categoria nao muda junto");
        Motion.setSpeedPercent(Motion.CAT_GERAL, 50);
        ok(Motion.duration(660L, Motion.CAT_JANELAS) == 660L,
                "geral 0,5x cancela janelas 2x");
        ok(Motion.duration(660L) == 1320L,
                "geral 0,5x dobra o sem categoria");
        ok(Motion.effectivePercent(Motion.CAT_JANELAS) == 100,
                "efetiva geral x categoria");
        ok(Motion.dialogSpeedBucket(Motion.CAT_JANELAS) == 100,
                "balde do dialogo na efetiva");
        Motion.setSpeedPercent(Motion.CAT_GERAL, 200);
        ok(Motion.dialogSpeedBucket(Motion.CAT_JANELAS) == 200,
                "balde do dialogo preso em 2x");
        // valor fora da tabela encaixa na opcao mais proxima
        ok(Motion.snapSpeedPercent(90) == 100, "encaixa 90 em 1x");
        ok(Motion.snapSpeedPercent(1000) == 200, "teto 2x");
        ok(Motion.snapSpeedPercent(1) == 50, "piso 0,5x");
        Motion.setSpeedPercent(Motion.CAT_GERAL, 100);
        Motion.setSpeedPercent(Motion.CAT_JANELAS, 100);
        ok(Motion.duration(660L, Motion.CAT_JANELAS) == 660L,
                "voltou ao padrao");

        // caminho do menu: abrir, voltar, avancar sem perder o caminho
        MenuNavigation nav = new MenuNavigation();
        ok(MenuNavigation.HOME.equals(nav.current()), "nasce no inicio");
        ok(!nav.canBack() && !nav.canForward(), "sem voltar/avancar no inicio");
        ok(nav.open(MenuNavigation.ACTIONS) == 1, "abrir funcoes avanca");
        ok(nav.canBack() && !nav.canForward(), "da para voltar");
        ok(nav.back() == -1 && MenuNavigation.HOME.equals(nav.current()), "voltou");
        ok(nav.canForward(), "caminho anterior preservado p/ avancar");
        ok(nav.forward() == 1 && MenuNavigation.ACTIONS.equals(nav.current()), "avancou de volta");
        ok(nav.back() == -1, "volta de novo");
        ok(nav.open(MenuNavigation.TABS) == 1, "abrir abas apos voltar");
        ok(!nav.canForward(), "pagina nova descarta o avanco antigo");
        ok(nav.open(MenuNavigation.TABS) == 0, "reabrir a mesma pagina nao empilha");
        ok(nav.back() == -1 && nav.back() == 0, "voltar nas pontas nao quebra");

        // grade de abas 3 colunas: destino do arrasto preso as pontas
        ok(MenuNavigation.gridTarget(0, 11, 3, 0f, 100f, 100f, 100f) == 3, "uma linha p/ baixo = +3");
        ok(MenuNavigation.gridTarget(0, 11, 3, 100f, 0f, 100f, 100f) == 1, "uma coluna p/ direita = +1");
        ok(MenuNavigation.gridTarget(5, 11, 3, -500f, -500f, 100f, 100f) == 0, "preso no inicio");
        // gaveta interna do menu: disposicao preservada
        ok(MenuNavigation.sheetHeightDp(800) == 448,
                "gaveta interna ocupa 56% da altura");
        ok(MenuNavigation.sheetHeightDp(0) == 448,
                "gaveta padrao sem medida");
        // caixa de menus na marcacao do Victor: 87% x 64%
        // da tela, centrada, pura, icones encaixados
        ok(MenuNavigation.windowWidthDp(393) == 346,
                "janela com 88% da largura da tela");
        ok(MenuNavigation.functionCellDp(393) == 151,
                "quadradinho proporcional a caixa maior");
        ok(MenuNavigation.windowWidthDp(320) == 282,
                "tela estreita mantem a fracao marcada");
        ok(MenuNavigation.functionCellDp(320) == 119,
                "quadrado encolhe junto, sem virar retangulo");
        ok(MenuNavigation.windowHeightDp(393, 873, 6, 76, 60)
                        == 559,
                "caixa com 64% da altura da tela");
        ok(MenuNavigation.windowHeightDp(393, 873, 2, 76, 60)
                        == 559,
                "mesmo tamanho em todas as abas, sem excecao");
        // paisagem: mesma caixa pela regra do Design
        ok(MenuNavigation.windowHeightDp(873, 393, 6, 76, 60)
                        == 362,
                "paisagem caixa 92% da altura");
        ok(MenuNavigation.functionCellDp(873, 393) == 91,
                "paisagem celula cabe nas 2 fileiras");
        ok(MenuNavigation.windowWidthDp(873, 393) == 226,
                "paisagem largura centrada pela celula");
        // bases nomeadas do Motion: valores de sempre a 1x
        ok(Motion.TAB_BASE_MS == 660L
                && Motion.TAB_SOFT_BASE_MS == 540L
                && Motion.IMAGE_BASE_MS == 780L
                && Motion.IMAGE_SOFT_BASE_MS == 640L,
                "bases principais pinadas");
        ok(Motion.DIALOG_ENTER_BASE_MS == 560L
                && Motion.DIALOG_EXIT_BASE_MS == 430L,
                "bases do dialogo XML pinadas");
        ok(Motion.PRESS_BASE_MS == 180L
                && Motion.WINDOW_SMALL_BASE_MS == 320L
                && Motion.WINDOW_FADE_BASE_MS == 440L
                && Motion.ELASTIC_BASE_MS == 560L
                && Motion.IMAGE_ZOOM_BASE_MS == 420L
                && Motion.BOARD_ROTATE_BASE_MS == 440L
                && Motion.BOARD_RECENTER_BASE_MS == 460L,
                "bases nomeadas pinadas");
        ok(Motion.duration(Motion.DIALOG_ENTER_BASE_MS,
                        Motion.CAT_JANELAS) == 560L,
                "dialogo a 1x mantem 560");
        ok(Design.FUNCTION_ICON_DP == 64
                && Design.FUNCTION_ICON_MAX_DP == 76
                && Design.FUNCTION_TEXT_SP == 16f,
                "icone e texto expandidos encaixados");
        ok(MenuNavigation.gridTarget(5, 11, 3, 500f, 500f, 100f, 100f) == 10, "preso no fim");
        ok(MenuNavigation.gridTarget(3, 11, 3, 10f, 10f, 100f, 100f) == 3, "arrasto curto fica");

        // pop-up de atualizacao: abrir, em uso, sem repetir nem insistir
        long now = 1_000_000_000L;
        ok(UpdateCheckPolicy.autoCheckDue(now, 0L, true), "primeira checagem ao abrir");
        ok(!UpdateCheckPolicy.autoCheckDue(now, now - 60_000L, false), "respiro entre checagens");
        ok(UpdateCheckPolicy.autoCheckDue(now,
                now - UpdateCheckPolicy.AUTO_MIN_GAP_MS, false), "checagem em uso apos respiro");
        ok(UpdateCheckPolicy.shouldShowPopup(false, "3.17.0", "", "", 0L, now),
                "versao nova mostra pop-up");
        ok(!UpdateCheckPolicy.shouldShowPopup(false, "3.17.0", "3.17.0", "", 0L, now),
                "nao repete na mesma sessao");
        ok(!UpdateCheckPolicy.shouldShowPopup(false, "3.17.0", "", "3.17.0",
                now + UpdateCheckPolicy.SNOOZE_MS, now), "Depois adia 24h");
        ok(UpdateCheckPolicy.shouldShowPopup(false, "3.17.0", "", "3.17.0", now, now),
                "adiamento vencido mostra de novo");
        ok(UpdateCheckPolicy.shouldShowPopup(true, "3.17.0", "3.17.0", "3.17.0",
                now + UpdateCheckPolicy.SNOOZE_MS, now), "manual sempre mostra");
        ok(!UpdateCheckPolicy.shouldShowPopup(false, "", "", "", 0L, now),
                "sem versao nao mostra");

        ok(UpdateCheckPolicy.cleanReleaseNotes("## Novidades\n- **Menu** novo")
                .equals("Novidades\n• Menu novo"), "informes limpos p/ o pop-up");
        ok(UpdateCheckPolicy.cleanReleaseNotes(null).isEmpty(), "sem informes nao quebra");

        // curvas: pontas exatas, monotonicas, sem salto
        for (int curve = 0; curve <= 4; curve++) {
            ok(Motion.ease(curve, 0f) == 0f, "curva nasce em 0");
            ok(Motion.ease(curve, 1f) == 1f, "curva assenta em 1");
            float prev = 0f;
            for (int i = 1; i <= 20; i++) {
                float v = Motion.ease(curve, i / 20f);
                if (curve != Motion.CURVE_OVERSHOOT) {
                    ok(v >= prev - 0.0001f, "curva monotona");
                    ok(v <= 1f, "curva sem passar do alvo");
                }
                prev = v;
            }
        }
        ok(Motion.ease(Motion.CURVE_OVERSHOOT, 0.8f) > 1f,
                "overshoot passa um pouquinho e volta");
        ok(Motion.ease(Motion.CURVE_OUT, 0.5f) > 0.5f,
                "entrada desacelera (adianta no comeco)");
        // curva macia: sem arrancada (antes ~0,62 em t=0,25)
        ok(Motion.ease(Motion.CURVE_OUT, 0.25f) < 0.55f,
                "entrada sem arrancada dura");
        ok(Motion.ease(Motion.CURVE_OUT, 0.25f) > 0.25f,
                "entrada nao fica arrastada no comeco");
        // imagem um pouco mais lenta que a tela, sem arrastar
        ok(Motion.duration(Motion.IMAGE_BASE_MS) == 780L,
                "troca de imagem 780ms a 1x");
        ok(Motion.IMAGE_BASE_MS > Motion.TAB_BASE_MS
                && Motion.IMAGE_BASE_MS <= Motion.TAB_BASE_MS + 120L,
                "imagem um pouco mais lenta que a aba");
        ok(Motion.duration(Motion.IMAGE_SOFT_BASE_MS) == 640L,
                "deslize curto volta macio 640ms a 1x");
        // animacoes calmas e sutis (2026-12-25): bases
        // longas e poses curtas, sem arrancada
        ok(Motion.TAB_BASE_MS >= 640L
                && Motion.TAB_SOFT_BASE_MS >= 520L,
                "bases calmas, nao rapidas");
        ok(Motion.ease(Motion.CURVE_OUT, 0.25f) < 0.45f,
                "entrada ainda mais sem arrancada");
        for (int dir = -1; dir <= 1; dir += 2) {
            float[] pose = Motion.pose(0, dir, false, false);
            ok(pose[Motion.POSE_ALPHA] >= 0.68f,
                    "pose sutil: alfa perto do repouso");
            ok(Math.abs(pose[Motion.POSE_TX_DP]) <= 18f
                    && Math.abs(pose[Motion.POSE_TY_DP]) <= 20f,
                    "pose sutil: deslocamento curto");
            ok(pose[Motion.POSE_SCALE] >= 0.95f,
                    "pose sutil: escala curta");
        }
        ok(Motion.ease(Motion.CURVE_IN, 0.5f) < 0.5f,
                "saida acelera (atrasa no comeco)");
        ok(Motion.delay(200L) == 200L, "atraso tambem a 1x");

        // transicao atual (0) deslize+fade: ida/retorno/soft/heavy
        for (int rep = 0; rep < 1; rep++) {
            float[] heavy = Motion.pose(0, 1, false, true);
            ok(heavy[Motion.POSE_ALPHA] == 1f
                    && heavy[Motion.POSE_TX_DP] == 0f
                    && heavy[Motion.POSE_TY_DP] == 0f
                    && heavy[Motion.POSE_SCALE] == 1f
                    && heavy[Motion.POSE_ROT_Y] == 0f
                    && heavy[Motion.POSE_DURATION_BASE] == 0f,
                    "site/PDF sem transform em toda transicao");
            float[] ida = Motion.pose(0, 1, false, false);
            float[] volta = Motion.pose(0, -1, false, false);
            ok(ida[Motion.POSE_ALPHA] > 0f && ida[Motion.POSE_ALPHA] <= 1f,
                    "alpha valido");
            ok(ida[Motion.POSE_SCALE] > 0.8f && ida[Motion.POSE_SCALE] <= 1f,
                    "escala curta, sem corte");
ok(ida[Motion.POSE_DURATION_BASE] > 0f, "deslize+fade anima");
            // direcao espelha o deslocamento horizontal
            ok(Math.signum(ida[Motion.POSE_TX_DP])
                    == -Math.signum(volta[Motion.POSE_TX_DP])
                    || ida[Motion.POSE_TX_DP] == 0f, "ida/volta espelhadas");
            float[] soft = Motion.pose(0, 1, true, false);
            ok(soft[Motion.POSE_DURATION_BASE]
                    <= ida[Motion.POSE_DURATION_BASE], "retorno suave nao demora mais");
            // deslize de imagens na mesma transicao
            float[] rest = Motion.swipeStyle(0, 0f);
            ok(rest[0] == 1f && rest[1] == 1f && rest[2] == 0f,
                    "deslize em repouso e identidade");
            float[] out = Motion.swipeStyle(0, 1f);
            ok(out[0] == 1f && out[1] == 1f && out[2] == 0f,
                    "saida opaca sem encolher sobre a vizinha");
        }
        ok(Motion.pose(0, 1, false, false)[Motion.POSE_ROT_Y] == 0f,
                "deslize+fade sem giro");
        ok(Motion.pose(0, 1, false, false)[Motion.POSE_TX_DP] != 0f,
                "deslize horizontal curto");

        // tela de carregamento do download: progresso, tamanho, erro
        ok(UpdateCheckPolicy.downloadPercent(0L, 100L) == 0, "0% no inicio");
        ok(UpdateCheckPolicy.downloadPercent(50L, 100L) == 50, "50% no meio");
        ok(UpdateCheckPolicy.downloadPercent(200L, 100L) == 100, "nunca passa de 100");
        ok(UpdateCheckPolicy.downloadPercent(10L, -1L) == -1, "sem total, indeterminado");
        ok(UpdateCheckPolicy.formatBytes(512L).equals("512 B"), "bytes legiveis");
        ok(UpdateCheckPolicy.formatBytes(5L * 1024 * 1024).equals("5.0 MB"), "MB legiveis");
        ok(UpdateCheckPolicy.formatBytes(-1L).equals("?"), "tamanho desconhecido");
        ok(UpdateCheckPolicy.downloadErrorMessage(1008).contains("nome"),
                "arquivo ja existente explicado");
        ok(UpdateCheckPolicy.downloadErrorMessage(1006).contains("espaço"),
                "sem espaco explicado");
        ok(UpdateCheckPolicy.downloadStatusText(2, 0).equals("Baixando…"),
                "estado baixando");
        ok(UpdateCheckPolicy.downloadStatusText(4, 2).contains("conexão"),
                "pausado por conexao explicado");
        ok(UpdateCheckPolicy.downloadStatusText(8, 0).contains("concluído"),
                "estado concluido");

        // pilha de camadas do menu: voltar desce um nivel so
        MenuNavigation layers = new MenuNavigation();
        layers.pushLevel(MenuNavigation.LEVEL_SUBMENU);
        layers.pushLevel(MenuNavigation.LEVEL_MAIN);
        layers.pushLevel(MenuNavigation.LEVEL_CHOICE);
        ok(layers.levelDepth() == 3, "tres camadas empilhadas");
        ok(layers.popLevel() == MenuNavigation.LEVEL_CHOICE, "volta da escolha");
        ok(layers.topLevel() == MenuNavigation.LEVEL_MAIN, "revela o menu");
        ok(layers.popLevel() == MenuNavigation.LEVEL_MAIN, "volta do menu");
        ok(layers.topLevel() == MenuNavigation.LEVEL_SUBMENU, "revela o submenu");
        ok(layers.popLevel() == MenuNavigation.LEVEL_SUBMENU, "volta do submenu");
        ok(layers.popLevel() == -1 && layers.levelDepth() == 0, "pilha vazia nao quebra");
        // menu nasce direto na grade de abas como raiz
        MenuNavigation root = new MenuNavigation(MenuNavigation.TABS);
        ok(MenuNavigation.TABS.equals(root.current()) && !root.canBack(),
                "grade de abas e a raiz, sem pagina invisivel");
        // duracoes-base do menu no ritmo unico 1x
        ok(Motion.duration(MenuNavigation.OPEN_BASE_MS) == 660L, "abrir camada no relogio da aba");
        ok(Motion.duration(MenuNavigation.CLOSE_BASE_MS) == 660L, "fechar camada 660ms a 1x");
        ok(Motion.duration(MenuNavigation.PAGE_BASE_MS) == 540L, "trocar pagina no retorno suave");
        // reordenar: segurar a alca por 4 segundos
        ok(MenuNavigation.REORDER_HOLD_MS == 4000L, "segurar 4s p/ reordenar");
        ok(!MenuNavigation.reorderReady(0L, 3999L, 40f), "antes dos 4s nao reordena");
        ok(MenuNavigation.reorderReady(0L, 4000L, 40f), "aos 4s arrastando reordena");
        ok(!MenuNavigation.reorderReady(0L, 5000L, 10f), "sem arrastar nao reordena");

        // pilha de telas do app inteiro: voltar um nivel por vez
        NavStack stack = new NavStack();
        NavStack.Entry menu = new NavStack.Entry(-1, null, null, false, false, -1);
        NavStack.Entry pastas = new NavStack.Entry(1, null, null, false, false, -1);
        NavStack.Entry roupas = new NavStack.Entry(1, "roupas", null, false, false, -1);
        NavStack.Entry livros = new NavStack.Entry(3, null, null, false, false, -1);
        ok(menu.isMenu() && !pastas.isMenu(), "entrada de menu reconhecida");
        stack.push(menu, pastas);
        stack.push(pastas, roupas);
        stack.push(roupas, roupas);
        ok(stack.depth() == 2, "mesma tela nao empilha de novo");
        ok(stack.pop() == pastas, "volta da pasta revela Pastas");
        ok(stack.pop() == menu, "volta de Pastas revela o menu");
        ok(stack.pop() == null, "pilha vazia nao quebra");
        stack.push(pastas, livros);
        stack.dropSameAs(pastas);
        ok(stack.depth() == 0, "voltar a tela do topo nao duplica");
        for (int i = 0; i < NavStack.MAX_DEPTH + 10; i++) {
            stack.push(new NavStack.Entry(i, null, null, false, false, -1),
                    new NavStack.Entry(i + 1, null, null, false, false, -1));
        }
        ok(stack.depth() == NavStack.MAX_DEPTH, "teto da pilha respeitado");

        // abertura acima do menu: elevação vence a ordem dos
        // filhos, senão o menu cobre a splash e ela reaparece
        // ao fechar o menu (tocar em Perfil), nunca dispensada
        ok(MenuNavigation.splashAboveMenu(), "splash acima do menu");
        ok(MenuNavigation.showProfileHeader(6, 6), "cabecalho no Perfil");
        ok(!MenuNavigation.showProfileHeader(2, 6), "sem cabecalho na Prancheta");
        ok(!MenuNavigation.showProfileHeader(0, 6), "sem cabecalho em Imagens");
        ok(!MenuNavigation.showProfileHeader(10, 6), "sem cabecalho no Backup");
        ok(!MenuNavigation.showProfileHeader(11, 6), "sem cabecalho na Loja de temas");
        // Loja de temas virou aba (11): entra depois de Cores (5)
        // preservando a ordem salva, sem duplicar nem perder aba
        java.util.List<Integer> antiga = java.util.Arrays.asList(
                6, 1, 0, 2, 3, 4, 5, 7, 8, 9, 10);
        java.util.List<Integer> comLoja =
                MenuNavigation.normalizeTabOrder(antiga, 12, 11, 5);
        ok(comLoja.size() == 12, "doze abas com a loja");
        ok(comLoja.indexOf(11) == comLoja.indexOf(5) + 1,
                "loja logo depois de Cores");
        ok(comLoja.indexOf(6) == 0 && comLoja.indexOf(10) == 11,
                "ordem salva preservada nas pontas");
        java.util.List<Integer> jaTem =
                MenuNavigation.normalizeTabOrder(comLoja, 12, 11, 5);
        ok(jaTem.equals(comLoja), "reordenada nao duplica a loja");
        java.util.List<Integer> padrao =
                MenuNavigation.normalizeTabOrder(null, 12, 11, 5);
        ok(padrao.size() == 12 && padrao.indexOf(11) == 6,
                "padrao nasce com a loja depois de Cores");
        java.util.List<Integer> suja = MenuNavigation.normalizeTabOrder(
                java.util.Arrays.asList(99, 5, 5, -1, 0), 12, 11, 5);
        ok(suja.size() == 12 && suja.indexOf(11) == 1,
                "ordem suja limpa sem perder aba");
        ok(MenuNavigation.SPLASH_ELEVATION_DP
                > MenuNavigation.MENU_OVERLAY_ELEVATION_DP,
                "elevacao da splash maior que a do menu");
        ok(MenuNavigation.MENU_OVERLAY_ELEVATION_DP == 24,
                "menu continua a 24dp sobre o conteudo");

        // transicao menu<->aba num relogio so, sem piscada:
        // fechar o menu e a aba assentar duram o mesmo; a troca
        // acontece embaixo do menu opaco (atraso zero), nunca no
        // meio da saida com pose por cima
        ok(MenuNavigation.CLOSE_BASE_MS == Motion.TAB_BASE_MS,
                "fechar menu e assentar aba no mesmo relogio");
        ok(MenuNavigation.REVEAL_AFTER_MS == 0L,
                "troca de tela embaixo do menu opaco, sem atraso");
        for (int rep = 0; rep < 1; rep++) {
            ok(Motion.pose(0, 1, false, false)[Motion.POSE_DURATION_BASE]
                    == Motion.TAB_BASE_MS,
                    "pose da aba na duracao unica da troca");
            ok(Motion.pose(0, -1, true, false)[Motion.POSE_DURATION_BASE]
                    <= Motion.TAB_BASE_MS,
                    "retorno suave nao passa do relogio unico");
        }
        ok(Motion.duration(Motion.TAB_BASE_MS) == 660L,
                "troca de aba 660ms a 1x");

        // download velho/preso: menor, igual, vazio ou ilegivel
        // nunca baixa, exibe nem instala (3.18.0 na 3.22.1)
        ok(UpdateCheckPolicy.shouldDiscardDownload("3.18.0", "3.22.1"),
                "download antigo descartado");
        ok(UpdateCheckPolicy.shouldDiscardDownload("3.22.1", "3.22.1"),
                "download da versao instalada descartado");
        ok(UpdateCheckPolicy.shouldDiscardDownload("", "3.22.1"),
                "download sem versao descartado");
        ok(UpdateCheckPolicy.shouldDiscardDownload("abc", "3.22.1"),
                "download ilegivel descartado");
        ok(!UpdateCheckPolicy.shouldDiscardDownload("3.23.0", "3.22.1"),
                "download maior que a instalada vale");
        ok(!UpdateCheckPolicy.shouldResumeDownload("3.18.0", "3.22.1", 1),
                "tela de carregamento nao reabre p/ versao velha");
        ok(UpdateCheckPolicy.shouldResumeDownload("3.23.0", "3.22.1", 1),
                "pendente maior retoma");
        ok(UpdateCheckPolicy.shouldResumeDownload("3.23.0", "3.22.1", 2),
                "rodando maior retoma");
        ok(UpdateCheckPolicy.shouldResumeDownload("3.23.0", "3.22.1", 4),
                "pausado maior retoma");
        ok(!UpdateCheckPolicy.shouldResumeDownload("3.23.0", "3.22.1", 8),
                "concluido nao reabre tela de carregamento");
        ok(!UpdateCheckPolicy.shouldResumeDownload("3.23.0", "3.22.1", 16),
                "falho nao reabre tela de carregamento");
        ok(UpdateCheckPolicy.compareVersions("3.22.1", "3.18.0") > 0,
                "comparacao de versoes ordena");
        ok(UpdateCheckPolicy.compareVersions("3.22", "3.22.0") == 0,
                "versao curta igual a longa zerada");

        // transicoes restauradas 0..12 (3.48.4): nenhuma pose
        // nasce identidade (exceto sem animacao/heavy), em ida,
        // volta, neutro e retorno suave; caso 0 mantem os
        // valores da 3.48.3 (alfa .92/.85, tx 14/18dp)
        for (int dir = -1; dir <= 1; dir++) {
            for (boolean soft : new boolean[]{false, true}) {
                float[] pose = Motion.pose(0, dir, soft, false);
                ok(pose[Motion.POSE_DURATION_BASE] > 0f,
                        "deslize+fade anima em todo caminho");
                ok(pose[Motion.POSE_ALPHA] < 1f
                        || pose[Motion.POSE_TX_DP] != 0f,
                        "pose nunca nasce identidade");
            }
        }
        float[] in0 = Motion.incomingSwipeStyle(0, 0f, 1);
        float[] in1 = Motion.incomingSwipeStyle(0, 1f, 1);
        ok(in1[0] == 1f && in1[1] == 1f && in1[2] == 0f
                && in1[4] == 0f, "entrada assenta em identidade");
        ok(in0[0] == 1f && in0[1] == 1f && in0[2] == 0f
                && in0[3] == 1f && in0[4] == 0f,
                "entrada opaca colada desde o inicio, sem fantasma");
        for (int i = 0; i <= 10; i++) {
            float[] in = Motion.incomingSwipeStyle(0, i / 10f, -1);
            ok(in[0] == 1f && in[1] == 1f && in[4] == 0f,
                    "entrada identidade em todo progresso");
        }
        float[] outEnd = Motion.swipeStyle(0, 1f);
        ok(outEnd[0] == 1f && outEnd[1] == 1f && outEnd[2] == 0f,
                "saida identidade");
        float[] outMid = Motion.swipeStyle(0, 0.5f);
        ok(outMid[0] == 1f && outMid[1] == 1f && outMid[2] == 0f,
                "meio do deslize sem encolher");
        ok(MenuNavigation.OPEN_BASE_MS == Motion.TAB_BASE_MS
                && MenuNavigation.CLOSE_BASE_MS == Motion.TAB_BASE_MS,
                "abrir/fechar menu e assentar aba um relogio so");
        ok(MenuNavigation.PAGE_BASE_MS == Motion.TAB_SOFT_BASE_MS,
                "pagina do menu no retorno suave");

        float[] atual = Motion.pose(0, 1, false, false);
        ok(atual[Motion.POSE_ALPHA] == 0.85f
                && atual[Motion.POSE_TX_DP] == 18f,
                "caso 0 mantem alfa/tx da 3.48.3");
        float[] atualSoft = Motion.pose(0, -1, true, false);
        ok(atualSoft[Motion.POSE_ALPHA] == 0.92f
                && atualSoft[Motion.POSE_TX_DP] == -14f,
                "caso 0 soft mantem alfa/tx da 3.48.3");
        for (int trans = 0; trans <= 12; trans++) {
            for (int dir = -1; dir <= 1; dir++) {
                for (boolean soft : new boolean[]{false, true}) {
                    float[] pose = Motion.pose(trans, dir, soft, false);
                    if (trans == 4) {
                        ok(pose[Motion.POSE_DURATION_BASE] == 0f
                                && pose[Motion.POSE_ALPHA] == 1f,
                                "sem animacao nasce identidade");
                    } else {
                        ok(pose[Motion.POSE_DURATION_BASE] > 0f,
                                "transicao " + trans + " anima");
                        ok(pose[Motion.POSE_ALPHA] < 1f
                                || pose[Motion.POSE_TX_DP] != 0f
                                || pose[Motion.POSE_TY_DP] != 0f
                                || pose[Motion.POSE_SCALE] != 1f
                                || pose[Motion.POSE_ROT_Y] != 0f,
                                "transicao " + trans
                                        + " nao nasce identidade");
                    }
                    float[] heavy = Motion.pose(trans, dir, soft, true);
                    ok(heavy[Motion.POSE_DURATION_BASE] == 0f
                            && heavy[Motion.POSE_ALPHA] == 1f,
                            "heavy identidade em toda transicao");
                }
            }
            for (float prog : new float[]{0f, 0.25f, 0.5f, 1f}) {
                float[] inEnd = Motion.incomingSwipeStyle(
                        trans, prog, 1);
                ok(inEnd[0] == 1f && inEnd[1] == 1f
                        && inEnd[2] == 0f && inEnd[3] == 1f
                        && inEnd[4] == 0f,
                        "entrada opaca sem encolher transicao "
                                + trans + " progresso " + prog);
            }
            float[] outStyle = Motion.swipeStyle(trans, 0.5f);
            ok(outStyle[0] == 1f && outStyle[1] == 1f
                    && outStyle[2] == 0f,
                    "saida opaca transicao " + trans);
        }
        ok(Motion.pose(10, 1, false, false)[Motion.POSE_ROT_Y] != 0f,
                "virar pagina gira em Y");
        ok(Motion.pose(11, 1, false, false)[Motion.POSE_CURVE]
                == Motion.CURVE_OVERSHOOT, "assentar usa overshoot");
        ok(Motion.pose(9, 1, false, false)[Motion.POSE_TY_DP] > 0f,
                "diagonal desloca em Y");

        System.out.println("MenuMotionUpdateTest: " + checks + " checagens ok");
    }
}
