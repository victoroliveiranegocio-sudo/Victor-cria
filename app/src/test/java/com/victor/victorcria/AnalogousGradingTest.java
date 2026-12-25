package com.victor.victorcria;

/** Color grading analogico de 4 pontos dos temas prontos. */
public final class AnalogousGradingTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    private static float hueDist(float a, float b) {
        float d = Math.abs(a - b) % 360f;
        return d > 180f ? 360f - d : d;
    }

    public static void main(String[] args) {
        int[] start = {0xFF7A4A21, 0xFFB06A2E, 0xFF8A5A33,
                0xFF5E3A1E, 0xFFC98A4A}; // tons quentes da tela inicial
        int[] points = AnalogousGrading.fourPoints(start);
        ok(points.length == 4, "quatro pontos de grading");
        float baseHue = TetradicColor.hue(start[1]);
        for (int i = 0; i < 4; i++) {
            ok(hueDist(TetradicColor.hue(points[i]), baseHue) <= 75f,
                    "ponto " + i + " analogico ao matiz inicial");
        }
        ok(points[0] != points[3], "pontos distintos");

        // tema frio mescla em direcao aos tons quentes iniciais
        int[] graded = AnalogousGrading.gradePalette(
                0xFF0A2E7A, 0xFF123E96, 0xFF7FC4FF, start);
        ok(graded.length == 7, "paleta + 4 pontos");
        ok(hueDist(TetradicColor.hue(graded[2]), baseHue)
                < hueDist(TetradicColor.hue(0xFF7FC4FF), baseHue),
                "acento anda em direcao a tela inicial");
        ok(graded[0] != 0xFF0A2E7A, "fundo mesclado, nao chapado");

        // luminosidade preservada: claro continua claro
        int[] light = AnalogousGrading.gradePalette(
                0xFFF5F1E8, 0xFFFFFFFF, 0xFF5D4037, start);
        ok(((light[0] >> 16) & 0xFF) > 200, "tema claro continua claro");
        int[] dark = AnalogousGrading.gradePalette(
                0xFF000000, 0xFF161616, 0xFFFFFFFF, start);
        ok(((dark[0] >> 16) & 0xFF) < 60, "tema escuro continua escuro");
        ok(dark[2] != 0xFFFFFFFF, "acento branco ganha tingimento");

        // papel de parede da galeria gera as cores: tema
        // mono cinza/branco + imagem azul/amarela nao sobra
        // cinza chapado em fundo, superficie nem acento
        int[] image = {0xFF1B3A8C, 0xFF2456C8, 0xFF3E7CB1,
                0xFF16265E, 0xFFF2C14E}; // noite estrelada
        int[] fromImage = AnalogousGrading.gradePaletteFromImage(
                0xFF6E6E6E, 0xFF8A8A8A, 0xFFFFFFFF, image);
        float imageHue = TetradicColor.hue(image[1]);
        for (int i = 0; i < 3; i++) {
            int c = fromImage[i];
            int spread = Math.max((c >> 16) & 0xFF,
                    Math.max((c >> 8) & 0xFF, c & 0xFF))
                    - Math.min((c >> 16) & 0xFF,
                            Math.min((c >> 8) & 0xFF, c & 0xFF));
            ok(spread > 45,
                    "cor " + i + " da imagem, sem cinza chapado");
            ok(hueDist(TetradicColor.hue(c), imageHue) < 80f,
                    "cor " + i + " no matiz da imagem");
        }
        // luminosidade do tema se mantem sob a imagem
        int[] darkImage = AnalogousGrading.gradePaletteFromImage(
                0xFF101010, 0xFF1C1C1C, 0xFFFFFFFF, image);
        ok(((darkImage[0] >> 16) & 0xFF) < 70,
                "fundo escuro continua escuro com a imagem");
        int[] lightImage = AnalogousGrading.gradePaletteFromImage(
                0xFFF2F2F2, 0xFFFFFFFF, 0xFF333333, image);
        ok(((lightImage[0] >> 16) & 0xFF) > 170,
                "fundo claro continua claro com a imagem");

        // sem cores de partida nao quebra
        ok(AnalogousGrading.fourPoints(null).length == 4,
                "sem partida, quatro pontos");
        ok(AnalogousGrading.gradeColor(0xFF336699, 0xFF808080, 0.4f)
                == 0xFF336699, "ponto sem matiz nao gira a cor");

        // corpo do rodape nasce do inferior/superficie/
        // acento da mescla: fundo escuro azul/verde nao
        // vira lilas claro de branco+acento
        int[] pal = AnalogousGrading.gradePaletteFromImage(
                0xFF1A1033, 0xFF241447, 0xFFB388FF, image);
        int body = AnalogousGrading.footerBody(pal[0], pal[1],
                pal[2]);
        int br = (body >> 16) & 0xFF, bgc = (body >> 8) & 0xFF,
                bb = body & 0xFF;
        ok(Math.max(br, Math.max(bgc, bb)) < 150,
                "rodape escuro harmoniza com o inferior");
        ok(bb >= br, "rodape no matiz azul da imagem, sem lilas");
        ok(hueDist(TetradicColor.hue(body), imageHue) < 80f,
                "rodape analogico a imagem");
        int lightBody = AnalogousGrading.footerBody(
                0xFFF5F1E8, 0xFFFFFFFF, 0xFF5D4037);
        ok(((lightBody >> 16) & 0xFF) > 190,
                "rodape de tema claro continua claro");

        System.out.println("AnalogousGradingTest: " + checks
                + " checagens");
    }
}
