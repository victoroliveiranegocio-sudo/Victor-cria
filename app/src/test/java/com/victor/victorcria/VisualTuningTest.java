package com.victor.victorcria;

/** Tamanho dos icones (sem ajuste de saturacao nem
 *  paleta derivada do acento): contas puras da loja. */
public final class VisualTuningTest {
    private static int checks = 0;
    private static void eq(String name, Object expected, Object actual) {
        checks++;
        if (!expected.equals(actual)) throw new AssertionError(
                name + ": esperado " + expected + ", veio " + actual);
    }
    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        eq("icone minimo", 70, VisualTuning.ICON_MIN_PERCENT);
        eq("icone maximo", 220, VisualTuning.ICON_MAX_PERCENT);
        eq("icone padrao", 115, VisualTuning.ICON_DEFAULT_PERCENT);
        eq("clamp icone baixo", 70, VisualTuning.clampIconPercent(10));
        eq("clamp icone alto", 220, VisualTuning.clampIconPercent(999));
        eq("rodape padrao", Design.ICON_NAV_DP, Design.navIconDp(false, 100));
        ok("selecionado maior", Design.navIconDp(true, 70)
                > Design.navIconDp(false, 70));
        ok("glifo vivo fixo", VisualTuning.iconVividFactor() > 1.25f);
        System.out.println("VisualTuningTest: " + checks + " checagens ok");
    }
}
