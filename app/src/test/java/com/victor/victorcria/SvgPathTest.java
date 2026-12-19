package com.victor.victorcria;

import java.util.List;

/** Parser SVG dos conjuntos do catálogo: subconjunto seguro. */
public final class SvgPathTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        List<float[]> ops = SvgPath.parse("M15 8h.01M3 6a3 3 0 0 1 3-3h12");
        check(ops != null && ops.size() == 5, "path do Tabler parseia");
        check(ops.get(0)[0] == 0 && ops.get(0)[1] == 15, "move absoluto");
        check(ops.get(1)[0] == 1 && Math.abs(ops.get(1)[1] - 15.01f) < 0.001,
                "horizontal relativo com decimal colado");
        check(ops.get(3)[0] == 4, "arco vira operação de arco");

        ops = SvgPath.parse("m21 21-4.3-4.3");
        check(ops != null && ops.size() == 2
                && Math.abs(ops.get(1)[1] - 16.7f) < 0.001,
                "linha implícita relativa (lupa do Lucide)");

        ops = SvgPath.parse("M216 40H40a16 16 0 0 0-16 16v144z");
        check(ops != null && ops.get(ops.size() - 1)[0] == 5,
                "path do Phosphor com fechar");

        ops = SvgPath.parse("M0 0C10 0 10 10 20 10S30 20 40 20Q50 30 60 20T80 20");
        check(ops != null && ops.size() == 5, "cúbica/quadrática suaves");

        float[] arc = SvgPath.arcTo(0, 0, 10, 10, 0, 0, 1, 20, 0);
        check(arc != null && arc[0] == 4
                && Math.abs(arc[1] - 0) < 0.01 && Math.abs(arc[3] - 20) < 0.01,
                "arco semicírculo: oval certa");
        check(Math.abs(Math.abs(arc[6]) - 180) < 0.01,
                "arco semicírculo: varredura 180");

        check(SvgPath.parse(null) == null, "null recusado");
        check(SvgPath.parse("") == null, "vazio recusado");
        check(SvgPath.parse("M0 0X10 10") == null, "comando estranho recusado");
        check(SvgPath.parse("M0") == null, "número faltando recusado");
        check(SvgPath.parse("L10 10") != null, "linha inicial ok");
        check(SvgPath.parse("M0 0A1 1 0 2 1 10 10") == null,
                "flag de arco inválida recusada");
        System.out.println("SvgPathTest: " + checks + " verificações ok");
    }
}
