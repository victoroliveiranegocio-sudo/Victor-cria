package com.victor.victorcria;

public final class ViewerSwipePolicyTest {
    private static int checks;
    private static void ok(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        float density = 3f;
        float recognition = ViewerSwipePolicy.recognitionPx(24f, density);
        ok(recognition == 18f, "reconhecimento cedo, teto de 6dp");
        ok(ViewerSwipePolicy.recognitionPx(8f, density) == 8f,
                "slop menor da tela e respeitado");
        ok(ViewerSwipePolicy.isHorizontalIntent(-30f, 30f, recognition),
                "diagonal claro pega o deslize");
        ok(!ViewerSwipePolicy.isHorizontalIntent(-10f, 40f, recognition),
                "vertical nao vira deslize");
        ok(!ViewerSwipePolicy.isHorizontalIntent(-12f, 0f, recognition),
                "antes do limiar nao reconhece");

        // 1:1 depois do reconhecimento, sem suavizacao atrasando
        ok(ViewerSwipePolicy.dragOffset(-118f, -18f, 0f) == -100f,
                "dedo 1:1 descontando so o limiar");
        ok(ViewerSwipePolicy.dragOffset(-50f, 0f, -200f) == -250f,
                "pegar no meio do assentamento continua de onde estava");

        int width = 1080;
        ok(ViewerSwipePolicy.shouldCommit(-200f, 0f, width, density),
                "passou de 16% troca");
        ok(!ViewerSwipePolicy.shouldCommit(-100f, 0f, width, density),
                "curto e devagar volta");
        ok(ViewerSwipePolicy.shouldCommit(-90f, -1500f, width, density),
                "arremesso curto e rapido troca");
        ok(!ViewerSwipePolicy.shouldCommit(-90f, 1500f, width, density),
                "velocidade contra o deslize nao troca");
        ok(!ViewerSwipePolicy.shouldCommit(-50f, -3000f, width, density),
                "toque minimo nao vira troca por velocidade");

        long full = ViewerSwipePolicy.exitDurationMs(0f, 0f, width);
        long half = ViewerSwipePolicy.exitDurationMs(-540f, 0f, width);
        long almost = ViewerSwipePolicy.exitDurationMs(-972f, 0f, width);
        ok(full == Motion.IMAGE_BASE_MS, "saida inteira usa a base 1x");
        ok(half < full && half > almost,
                "assentamento proporcional ao que falta");
        ok(almost >= 160L && almost < 260L,
                "quase fora termina logo, sem esperar 660ms");
        ok(ViewerSwipePolicy.exitDurationMs(-108f, -3000f, width) < 400L,
                "arremesso rapido nao e freado pelo assentamento");
        ok(ViewerSwipePolicy.returnDurationMs(-54f, width) < 200L,
                "deslize curto volta rapido");
        ok(ViewerSwipePolicy.returnDurationMs(-1080f, width)
                == Motion.IMAGE_SOFT_BASE_MS,
                "volta inteira usa a base macia");

        int[] forward = ViewerSwipePolicy.preloadOffsets(1);
        ok(forward[0] == 1 && forward[1] == -1
                && forward[2] == 2 && forward[3] == -2,
                "pre-carga na direcao do deslize");
        int[] backward = ViewerSwipePolicy.preloadOffsets(-1);
        ok(backward[0] == -1 && backward[2] == -2,
                "pre-carga invertida voltando");
        ok(ViewerSwipePolicy.inPreloadWindow(12, 10)
                && ViewerSwipePolicy.inPreloadWindow(8, 10)
                && !ViewerSwipePolicy.inPreloadWindow(13, 10),
                "janela atual mais duas de cada lado");

        // previa colada borda com borda, mesma velocidade:
        // em repouso fora da tela, no meio encostada na atual,
        // no fim exatamente no lugar da nova atual
        ok(ViewerSwipePolicy.previewOffset(0f, 1, width) == width,
                "previa proxima nasce fora da tela");
        ok(ViewerSwipePolicy.previewOffset(-540f, 1, width) == 540f,
                "previa colada na atual no meio do deslize");
        ok(ViewerSwipePolicy.previewOffset(-1080f, 1, width) == 0f,
                "previa assenta onde a nova atual nasce");
        ok(ViewerSwipePolicy.previewOffset(540f, -1, width) == -540f,
                "previa anterior colada voltando");
        ok(ViewerSwipePolicy.previewOffset(1080f, -1, width) == 0f,
                "anterior assenta sem salto");
        // chrome some cedo e volta junto no retorno
        ok(ViewerSwipePolicy.chromeAlpha(0f, width) == 1f,
                "chrome visivel em repouso");
        ok(ViewerSwipePolicy.chromeAlpha(-1080f, width) == 0f,
                "chrome fora sobre a vizinha");
        float chromeMid = ViewerSwipePolicy.chromeAlpha(-119f, width);
        ok(chromeMid > 0.4f && chromeMid < 0.6f,
                "chrome esmaece com o deslize");
        ok(ViewerSwipePolicy.chromeAlpha(300f, width)
                == ViewerSwipePolicy.chromeAlpha(-300f, width),
                "chrome simetrico nos dois sentidos");
        // entrada pela posicao real, sem salto ao pegar/soltar
        ok(ViewerSwipePolicy.enteringProgress(1080f, width) == 0f,
                "entrada fora da tela e progresso zero");
        ok(ViewerSwipePolicy.enteringProgress(0f, width) == 1f,
                "entrada assentada e identidade");
        ok(ViewerSwipePolicy.enteringProgress(-270f, width) == 0.75f,
                "entrada proporcional a posicao");

        System.out.println("ViewerSwipePolicyTest: " + checks
                + " checagens ok");
    }
}
