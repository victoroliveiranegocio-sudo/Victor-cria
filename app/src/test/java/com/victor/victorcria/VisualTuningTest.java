package com.victor.victorcria;

/** Ajustes de tamanho/saturação: contas puras compartilhadas
 *  pela simulação e pela tela real. */
public final class VisualTuningTest {
    private static int checks = 0;

    private static void eq(String name, Object expected,
            Object actual) {
        checks++;
        if (!expected.equals(actual)) {
            throw new AssertionError(name + ": esperado "
                    + expected + ", veio " + actual);
        }
    }

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    private static float saturation(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max == min) return 0f;
        float l = (max + min) / 510f;
        float d = (max - min) / 255f;
        return l > 0.5f ? d / (2f - 2f * l) : d / (2f * l);
    }

    public static void main(String[] args) {
        // limites e padrões: já maiores/mais vivos que a 3.33.5
        eq("ícone mínimo", 70, VisualTuning.ICON_MIN_PERCENT);
        eq("ícone máximo", 220, VisualTuning.ICON_MAX_PERCENT);
        eq("ícone padrão", 115, VisualTuning.ICON_DEFAULT_PERCENT);
        ok("saturação padrão mais viva que o fator antigo",
                VisualTuning.SATURATION_DEFAULT_PERCENT > 130);
        eq("clamp ícone baixo", 70,
                VisualTuning.clampIconPercent(10));
        eq("clamp ícone alto", 220,
                VisualTuning.clampIconPercent(999));
        eq("clamp saturação baixa", 80,
                VisualTuning.clampSaturationPercent(0));
        eq("clamp saturação alta", 220,
                VisualTuning.clampSaturationPercent(999));

        // escalas separadas: rodapé, abas e últimos acessos
        eq("rodapé padrão", Design.ICON_NAV_DP,
                Design.navIconDp(false, 100));
        eq("rodapé selecionada padrão",
                Design.ICON_NAV_SELECTED_DP,
                Design.navIconDp(true, 100));
        ok("rodapé cresce sem mexer nas abas",
                Design.navIconDp(false, 160)
                        > Design.navIconDp(false, 100)
                && Design.iconDp(true, false, false, 100)
                        == Design.ICON_BIG_DP);
        ok("abas crescem sem mexer no rodapé",
                Design.iconDp(true, false, false, 160)
                        > Design.iconDp(true, false, false, 100)
                && Design.navIconDp(false, 100)
                        == Design.ICON_NAV_DP);
        ok("últimos acessos têm ajuste próprio",
                Design.recentIconDp(160) > Design.recentIconDp(100)
                && Design.recentIconDp(100) == Design.ICON_RECENT_DP
                && Design.iconDp(true, false, false, 100)
                        == Design.ICON_BIG_DP
                && Design.navIconDp(false, 100)
                        == Design.ICON_NAV_DP);
        ok("último acesso padrão preenche o cartão",
                Design.ICON_RECENT_DP >= 104);
        ok("selecionado continua maior em qualquer escala",
                Design.navIconDp(true, 70)
                        > Design.navIconDp(false, 70)
                && Design.iconDp(true, false, true, 160)
                        > Design.iconDp(true, false, false, 160));

        // paleta: sempre das cores originais, sem acumular;
        // padrão mais saturado, barra monotônica
        int bg = 0xFF14100E;
        int surface = 0xFF251B16;
        int accent = 0xFFFF6B4A;
        int[] low = VisualTuning.palette(bg, surface, accent, 80);
        int[] def = VisualTuning.palette(bg, surface, accent,
                VisualTuning.SATURATION_DEFAULT_PERCENT);
        int[] high = VisualTuning.palette(bg, surface, accent, 220);
        ok("padrão mais saturado que o mínimo",
                saturation(def[2]) >= saturation(low[2])
                && saturation(def[1]) > saturation(surface));
        ok("barra monotônica na superfície",
                saturation(high[1]) >= saturation(def[1])
                && saturation(def[1]) >= saturation(low[1]));
        int[] again = VisualTuning.palette(bg, surface, accent,
                VisualTuning.SATURATION_DEFAULT_PERCENT);
        eq("sem acumular ao arrastar", def[1], again[1]);
        eq("alfa preservado", 0xFF, (def[2] >>> 24) & 0xFF);
        ok("glifo desenhado mais vivo no padrão",
                VisualTuning.iconSaturationFactor(
                        VisualTuning.SATURATION_DEFAULT_PERCENT)
                        > 1.25f);
        ok("fator do glifo cresce com a barra",
                VisualTuning.iconSaturationFactor(220)
                        > VisualTuning.iconSaturationFactor(80));

        System.out.println("VisualTuningTest: " + checks
                + " checagens ok");
    }
}
