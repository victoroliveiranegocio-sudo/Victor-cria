package com.victor.victorcria;

/** Complementacao quadrupla (tetradica retangular): dois
 *  pares complementares a partir do matiz do acento. */
public final class TetradicColorTest {
    private static int checks = 0;

    private static void ok(String name, boolean cond) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }

    private static float hueDiff(float a, float b) {
        float d = Math.abs(a - b) % 360f;
        return d > 180f ? 360f - d : d;
    }

    public static void main(String[] args) {
        int accent = 0xFFFF6B4A; // coral dos temas dark premium
        int[] tetrad = TetradicColor.tetrad(accent);
        ok("quatro cores", tetrad.length == 4);
        ok("base intacta", tetrad[0] == accent);
        float base = TetradicColor.hue(accent);
        ok("parceira +60",
                hueDiff(TetradicColor.hue(tetrad[1]),
                        base + 60f) < 3f);
        ok("complementar +180",
                hueDiff(TetradicColor.hue(tetrad[2]),
                        base + 180f) < 3f);
        ok("parceira da complementar +240",
                hueDiff(TetradicColor.hue(tetrad[3]),
                        base + 240f) < 3f);
        ok("dois pares complementares",
                hueDiff(TetradicColor.hue(tetrad[3]),
                        TetradicColor.hue(tetrad[1]) + 180f) < 3f);
        ok("alfa preservado",
                (TetradicColor.rotateHue(0x80FF6B4A, 180f) >>> 24)
                        == 0x80);
        ok("cinza sem matiz nao gira",
                TetradicColor.rotateHue(0xFF808080, 180f)
                        == 0xFF808080
                && TetradicColor.hue(0xFF808080) < 0f);
        ok("volta completa e identidade",
                hueDiff(TetradicColor.hue(
                        TetradicColor.rotateHue(accent, 360f)),
                        base) < 3f);

        // paleta da interface usa a tetrade em doses pequenas:
        // superficie tingida pela complementar, alternativa
        // pela parceira — sem virar outra cor nem perder o tema
        int[] pal = VisualTuning.palette(
                0xFF14100E, 0xFF251B16, accent, 160);
        ok("paleta estendida com a tetrade", pal.length == 7);
        ok("complementar na paleta", pal[4] == tetrad[2]
                || hueDiff(TetradicColor.hue(pal[4]),
                        base + 180f) < 6f);
        ok("superficie continua escura/legivel",
                ((pal[1] >> 16) & 0xFF) < 0x60
                && ((pal[0] >> 16) & 0xFF) < 0x60);

        System.out.println("TetradicColorTest: " + checks
                + " checagens ok");
    }
}
