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

        System.out.println("MenuMotionUpdateTest: " + checks + " checagens ok");
    }
}
