package com.victor.victorcria;

/** Mesclar completo: roda inteira selecionável e possibilidades
 *  de mistura do simulador da paleta. */
public class MixColorsTest {
    static int checks = 0;

    static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int red(int c) { return (c >> 16) & 0xFF; }
    static int green(int c) { return (c >> 8) & 0xFF; }
    static int blue(int c) { return c & 0xFF; }

    public static void main(String[] args) {
        // roda completa: 72 matizes + neutros, 12 tons por coluna
        int[] wheel = MixColors.wheelColors();
        ok(wheel.length == MixColors.WHEEL_COUNT, "roda tem todas as cores");
        ok(MixColors.WHEEL_COUNT == 73 * 12, "73 colunas x 12 tons");
        java.util.Set<Integer> distinct = new java.util.HashSet<>();
        for (int c : wheel) distinct.add(c);
        ok(distinct.size() > 800, "roda sem repeticao em massa: " + distinct.size());

        // coluna de um matiz desce do pastel claro ao saturado escuro
        int firstRed = wheel[0];
        int lastRed = wheel[MixColors.WHEEL_ROWS - 1];
        ok(red(firstRed) > 240 && green(firstRed) > 200, "topo da coluna e pastel claro");
        ok(red(lastRed) > green(lastRed) && red(lastRed) > blue(lastRed),
                "base da coluna continua vermelha");
        float[] topHsv = MixColors.rgbToHsv(firstRed);
        float[] baseHsv = MixColors.rgbToHsv(lastRed);
        ok(baseHsv[1] > topHsv[1], "saturacao cresce descendo");
        ok(baseHsv[2] < topHsv[2], "brilho cai descendo");

        // matizes vizinhos andam pela roda (vermelho -> laranja -> amarelo)
        int orange = wheel[6 * MixColors.WHEEL_ROWS + MixColors.WHEEL_ROWS - 1];
        int yellow = wheel[12 * MixColors.WHEEL_ROWS + 4];
        ok(red(orange) > green(orange) && green(orange) > blue(orange), "laranja no lugar");
        ok(red(yellow) > 150 && green(yellow) > 150 && blue(yellow) < red(yellow) - 50,
                "amarelo no lugar");

        // ultima coluna e a escala de neutros branco -> preto
        int white = wheel[MixColors.WHEEL_HUES * MixColors.WHEEL_ROWS];
        int black = wheel[wheel.length - 1];
        ok(white == 0xFFFFFFFF, "neutros comecam no branco");
        ok(black == 0xFF000000, "neutros terminam no preto");
        int midGray = wheel[MixColors.WHEEL_HUES * MixColors.WHEEL_ROWS + 6];
        ok(red(midGray) == green(midGray) && green(midGray) == blue(midGray),
                "neutro do meio e cinza");

        // grade: fonte grande desce 20, fonte pequena nao vira tirinha
        ok(MixColors.rowsForCount(800) == 20, "tabela 800 em 20 linhas");
        ok(MixColors.columnsForCount(800) == 40, "tabela 800 em 40 colunas");
        ok(MixColors.rowsForCount(4) == 4, "paleta de 4 em quadrado");
        ok(MixColors.columnsForCount(4) == 1, "paleta de 4 em 1 coluna");
        ok(MixColors.rowsForCount(0) == 1 && MixColors.columnsForCount(0) == 1,
                "fonte vazia nao quebra a grade");
        for (int n : new int[]{1, 4, 24, 25, 72, 73, 240, 241, 876}) {
            ok(MixColors.rowsForCount(n) * MixColors.columnsForCount(n) >= n,
                    "grade comporta " + n + " cores");
        }

        // pigmento: identidade e mistura conhecida
        int vermelho = 0xFFFF0000;
        int azul = 0xFF0000FF;
        ok(MixColors.pigmentColor(new int[]{vermelho}, new float[]{1f}) == vermelho,
                "pigmento de uma cor e ela mesma");
        int roxo = MixColors.pigmentColor(new int[]{vermelho, azul}, new float[]{1f, 1f});
        ok(red(roxo) > 40 && blue(roxo) > 40 && green(roxo) < red(roxo),
                "vermelho + azul vira roxo");
        ok(MixColors.pigmentColor(new int[0], new float[0]) == 0xFF000000,
                "pigmento vazio nao quebra");

        // sobreposicao: ordem muda o resultado, intensidade pesa
        int amarelo = 0xFFFFFF00;
        int azulPorCima = MixColors.overlayColor(
                new int[]{amarelo, azul}, new float[]{1f, 1f});
        int amareloPorCima = MixColors.overlayColor(
                new int[]{azul, amarelo}, new float[]{1f, 1f});
        ok(azulPorCima != amareloPorCima, "ordem das camadas muda a sobreposicao");
        ok(blue(azulPorCima) > blue(amareloPorCima), "quem esta por cima manda mais");
        int fraco = MixColors.overlayColor(new int[]{azul}, new float[]{0.1f});
        int forte = MixColors.overlayColor(new int[]{azul}, new float[]{2f});
        ok(red(fraco) > red(forte) && green(fraco) > green(forte),
                "intensidade regula a camada");
        ok(MixColors.overlayColor(new int[0], new float[0]) == 0xFFFFFFFF,
                "sem camada sobra o papel branco");

        // quatro possibilidades pesam sobre as intensidades
        float[] base = {1f, 0.5f, 2f};
        float[] iguais = MixColors.possibilityWeights(base, 0);
        ok(iguais[0] == 1f && iguais[1] == 0.5f && iguais[2] == 2f,
                "partes iguais mantem intensidades");
        ok(MixColors.possibilityWeights(base, 1)[0] == 2f, "primeira dobrada");
        ok(MixColors.possibilityWeights(base, 2)[2] == 4f, "ultima dobrada");
        ok(MixColors.possibilityWeights(base, 3)[0] == 3f, "primeira triplicada");
        ok(MixColors.possibilityWeights(new float[]{0f, -1f}, 0)[0] == 1f,
                "peso invalido volta para 1");

        // ajustes de previa: zero e identidade, extremos saturam sem quebrar
        int cor = 0xFF3A86FF;
        ok(MixColors.adjust(cor, 0, 0, 0) == cor, "ajuste zero e identidade");
        int dessaturada = MixColors.adjust(cor, 0, 0, -100);
        ok(red(dessaturada) == green(dessaturada)
                && green(dessaturada) == blue(dessaturada),
                "saturacao -100 vira cinza");
        int escura = MixColors.adjust(cor, 0, -100, 0);
        ok(escura == 0xFF000000, "brilho -100 vira preto");
        int contraste = MixColors.adjust(0xFF808080, 50, 0, 0);
        ok(red(contraste) >= 120 && red(contraste) <= 136,
                "contraste nao move o cinza medio");

        // HSV ida e volta
        for (int c : new int[]{0xFFFF0000, 0xFF00FF00, 0xFF0000FF,
                0xFF3A86FF, 0xFFF4A259, 0xFF808080}) {
            float[] hsv = MixColors.rgbToHsv(c);
            int back = MixColors.hsvToRgb(hsv[0], hsv[1], hsv[2]);
            ok(Math.abs(red(back) - red(c)) <= 1
                    && Math.abs(green(back) - green(c)) <= 1
                    && Math.abs(blue(back) - blue(c)) <= 1,
                    "HSV ida e volta preserva a cor");
        }

        System.out.println("MixColorsTest: " + checks + " checagens ok");
    }
}
