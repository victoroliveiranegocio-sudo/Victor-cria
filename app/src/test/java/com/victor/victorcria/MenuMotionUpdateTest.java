package com.victor.victorcria;

/** Menu compacto (voltar/avançar + grade), velocidade 0,75 das
 *  animações e política do pop-up de atualização. JVM pura. */
public final class MenuMotionUpdateTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // velocidade 0,75, não 0,50
        ok(Motion.SPEED == 0.75f, "velocidade deve ser 0.75");
        ok(Motion.duration(200L) == 150L, "200ms a 0.75 = 150ms");
        ok(Motion.duration(300L) == 225L, "300ms a 0.75 = 225ms");
        ok(Motion.duration(0L) == 0L, "zero continua zero");
        ok(Motion.duration(1L) >= 1L, "nunca zera animacao curta");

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

        // grade de abas 2 colunas: destino do arrasto preso as pontas
        ok(MenuNavigation.gridTarget(0, 11, 2, 0f, 100f, 100f, 100f) == 2, "uma linha p/ baixo = +2");
        ok(MenuNavigation.gridTarget(0, 11, 2, 100f, 0f, 100f, 100f) == 1, "uma coluna p/ direita = +1");
        ok(MenuNavigation.gridTarget(5, 11, 2, -500f, -500f, 100f, 100f) == 0, "preso no inicio");
        ok(MenuNavigation.submenuWidthDp(360) == 336, "popup cabe no celular");
        ok(MenuNavigation.submenuWidthDp(1200) == 360, "popup nao cobre tela larga");
        ok(MenuNavigation.submenuWidthDp(240) == 260, "popup minimo legivel");
        ok(MenuNavigation.submenuMaxHeightDp(800) == 624, "popup sobra tela atras");
        ok(MenuNavigation.submenuMaxHeightDp(2000) == 640, "popup altura teto");
        ok(MenuNavigation.gridTarget(5, 11, 2, 500f, 500f, 100f, 100f) == 10, "preso no fim");
        ok(MenuNavigation.gridTarget(3, 11, 2, 10f, 10f, 100f, 100f) == 3, "arrasto curto fica");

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
        ok(Motion.ease(Motion.CURVE_IN, 0.5f) < 0.5f,
                "saida acelera (atrasa no comeco)");
        ok(Motion.delay(200L) == 150L, "atraso tambem a 0.75");

        // poses das 13 transicoes: ida/retorno/soft/heavy
        for (int trans = 0; trans <= 12; trans++) {
            float[] heavy = Motion.pose(trans, 1, false, true);
            ok(heavy[Motion.POSE_ALPHA] == 1f
                    && heavy[Motion.POSE_TX_DP] == 0f
                    && heavy[Motion.POSE_TY_DP] == 0f
                    && heavy[Motion.POSE_SCALE] == 1f
                    && heavy[Motion.POSE_ROT_Y] == 0f
                    && heavy[Motion.POSE_DURATION_BASE] == 0f,
                    "site/PDF sem transform em toda transicao");
            float[] ida = Motion.pose(trans, 1, false, false);
            float[] volta = Motion.pose(trans, -1, false, false);
            ok(ida[Motion.POSE_ALPHA] > 0f && ida[Motion.POSE_ALPHA] <= 1f,
                    "alpha valido");
            ok(ida[Motion.POSE_SCALE] > 0.8f && ida[Motion.POSE_SCALE] <= 1f,
                    "escala curta, sem corte");
            if (trans == 4) {
                ok(ida[Motion.POSE_DURATION_BASE] == 0f, "sem animacao e direto");
            } else {
                ok(ida[Motion.POSE_DURATION_BASE] > 0f, "transicao anima");
            }
            // direcao espelha o deslocamento horizontal
            ok(Math.signum(ida[Motion.POSE_TX_DP])
                    == -Math.signum(volta[Motion.POSE_TX_DP])
                    || ida[Motion.POSE_TX_DP] == 0f, "ida/volta espelhadas");
            float[] soft = Motion.pose(trans, 1, true, false);
            ok(soft[Motion.POSE_DURATION_BASE]
                    <= ida[Motion.POSE_DURATION_BASE], "retorno suave nao demora mais");
            // deslize de imagens na mesma transicao
            float[] rest = Motion.swipeStyle(trans, 0f);
            ok(rest[0] == 1f && rest[1] == 1f && rest[2] == 0f,
                    "deslize em repouso e identidade");
            float[] out = Motion.swipeStyle(trans, 1f);
            ok(out[0] >= 0f && out[0] <= 1f && out[1] > 0.7f,
                    "deslize fora sem sumir de repente");
        }
        ok(Motion.pose(10, 1, false, false)[Motion.POSE_ROT_Y] != 0f,
                "virar pagina gira");
        ok(Motion.pose(11, 1, false, false)[Motion.POSE_CURVE]
                == Motion.CURVE_OVERSHOOT, "assentar usa overshoot");
        ok(Motion.pose(9, 1, false, false)[Motion.POSE_TY_DP] > 0f,
                "diagonal desce junto");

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

        System.out.println("MenuMotionUpdateTest: " + checks + " checagens ok");
    }
}
