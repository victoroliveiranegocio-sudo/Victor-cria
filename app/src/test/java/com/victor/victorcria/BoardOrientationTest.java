package com.victor.victorcria;

/** Prancheta em paisagem: alternância, trava só na prancheta aberta
 *  e centro/zoom preservados ao girar e ao voltar. */
public final class BoardOrientationTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    private static void close(float got, float want, String label) {
        check(Math.abs(got - want) < 0.001f,
                label + " (" + got + " != " + want + ")");
    }

    public static void main(String[] args) {
        // botão alterna paisagem <-> retrato
        check(BoardOrientation.toggledLandscape(false),
                "retrato -> paisagem");
        check(!BoardOrientation.toggledLandscape(true),
                "paisagem -> retrato");

        // trava só com prancheta aberta e após usar o botão
        check(BoardOrientation.modeFor(true, true, true)
                == BoardOrientation.MODE_LANDSCAPE, "aberta + paisagem");
        check(BoardOrientation.modeFor(true, true, false)
                == BoardOrientation.MODE_PORTRAIT, "aberta + retrato");
        check(BoardOrientation.modeFor(true, false, true)
                == BoardOrientation.MODE_AUTO,
                "sem usar o botão, orientação livre");
        check(BoardOrientation.modeFor(false, true, true)
                == BoardOrientation.MODE_AUTO,
                "outra aba/lista libera a orientação");
        check(BoardOrientation.modeFor(false, true, false)
                == BoardOrientation.MODE_AUTO,
                "sair em retrato também libera");

        // centro só é capturado quando a tela vai girar de verdade
        check(BoardOrientation.shouldCaptureCenter(false, true),
                "retrato -> paisagem captura");
        check(BoardOrientation.shouldCaptureCenter(true, false),
                "paisagem -> retrato captura");
        check(!BoardOrientation.shouldCaptureCenter(true, true),
                "já em paisagem não captura centro velho");
        check(!BoardOrientation.shouldCaptureCenter(false, false),
                "já em retrato não captura centro velho");

        // ida: centro do quadro continua no centro, mesmo zoom
        float scale = 1.75f, tx = -320f, ty = 140f;
        float[] center = BoardOrientation.centerCanvas(
                1080f, 2200f, tx, ty, scale);
        float[] land = BoardOrientation.translationForCenter(
                2200f, 1080f, center[0], center[1], scale);
        float[] centerLand = BoardOrientation.centerCanvas(
                2200f, 1080f, land[0], land[1], scale);
        close(centerLand[0], center[0], "centro X preservado na ida");
        close(centerLand[1], center[1], "centro Y preservado na ida");

        // volta: translação original restaurada exatamente
        float[] back = BoardOrientation.translationForCenter(
                1080f, 2200f, centerLand[0], centerLand[1], scale);
        close(back[0], tx, "tx restaurado na volta");
        close(back[1], ty, "ty restaurado na volta");

        // área visível menor que a tela (cabeçalho/barras) idem
        float[] c2 = BoardOrientation.centerCanvas(
                1000f, 1800f, 55f, -90f, 0.5f);
        float[] t2 = BoardOrientation.translationForCenter(
                1900f, 850f, c2[0], c2[1], 0.5f);
        float[] c2b = BoardOrientation.centerCanvas(
                1900f, 850f, t2[0], t2[1], 0.5f);
        close(c2b[0], c2[0], "centro X com barras");
        close(c2b[1], c2[1], "centro Y com barras");

        // zoom inválido não quebra nem gera NaN
        float[] safe = BoardOrientation.centerCanvas(
                800f, 600f, 10f, 20f, Float.NaN);
        check(!Float.isNaN(safe[0]) && !Float.isNaN(safe[1]),
                "zoom NaN tratado");
        float[] safeT = BoardOrientation.translationForCenter(
                800f, 600f, safe[0], safe[1], 0f);
        close(safeT[0], 10f, "zoom zero tratado tx");
        close(safeT[1], 20f, "zoom zero tratado ty");

        System.out.println("BoardOrientationTest OK (" + checks
                + " checagens)");
    }
}
