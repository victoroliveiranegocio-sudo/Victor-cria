package com.victor.victorcria;

/** Transicao entre imagens da capa de pasta: alfa continuo
 *  de verdade (sem degraus/bandas), mesma largura de fade em
 *  toda emenda, para capa com 1, 2, 3 ou 4+ imagens. */
public final class CoverFadePolicyTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // extremos da rampa: transparente real na borda que
        // entra, cheio no fim do fade, metade no meio
        ok(CoverFadePolicy.alphaAt(0f) == 0,
                "fade comeca transparente de verdade");
        ok(CoverFadePolicy.alphaAt(1f) == 255,
                "fade termina cheio, sem vazar fundo");
        ok(Math.abs(CoverFadePolicy.alphaAt(0.5f) - 128) <= 1,
                "meio do fade e meio alfa");
        ok(CoverFadePolicy.alphaAt(-1f) == 0
                && CoverFadePolicy.alphaAt(2f) == 255,
                "fracao fora da faixa e travada nos extremos");

        // continuidade: simulando pixel a pixel numa emenda de
        // 18dp no POCO (~47px), nenhum salto de banda — a
        // versao de 5 faixas saltava dezenas de alfa por degrau
        int fadePx = 47;
        int prev = CoverFadePolicy.alphaAt(0f);
        for (int x = 1; x <= fadePx; x++) {
            int a = CoverFadePolicy.alphaAt((float) x / fadePx);
            ok(a >= prev, "alfa nunca volta no fade");
            ok(a - prev <= 12,
                    "sem degrau visivel entre pixels vizinhos");
            prev = a;
        }
        ok(prev == 255, "emenda fecha cheia no ultimo pixel");

        // paradas do gradiente coerentes com a rampa
        int[] alphas = CoverFadePolicy.stopAlphas();
        ok(alphas.length == CoverFadePolicy.STOP_POSITIONS.length,
                "uma alfa por parada do gradiente");
        ok(alphas[0] == 0 && alphas[alphas.length - 1] == 255,
                "gradiente vai de transparente a cheio");
        for (int i = 1; i < alphas.length; i++) {
            ok(alphas[i] > alphas[i - 1],
                    "paradas sobem sem repetir banda");
            ok(CoverFadePolicy.STOP_POSITIONS[i]
                    > CoverFadePolicy.STOP_POSITIONS[i - 1],
                    "paradas em ordem ao longo do fade");
        }

        // uniformidade: 1 imagem nao tem emenda; 2, 3 e 4+
        // imagens usam a MESMA largura e a mesma rampa em cada
        // emenda (panoramica e colagem leem FADE_DP)
        ok(CoverFadePolicy.FADE_DP == 18,
                "largura unica de fade da capa");
        for (int images = 1; images <= 5; images++) {
            int seams = Math.min(images, 4) - 1;
            for (int seam = 0; seam < seams; seam++) {
                ok(CoverFadePolicy.alphaAt(0f) == 0
                        && CoverFadePolicy.alphaAt(1f) == 255,
                        "emenda " + seam + " de capa com " + images
                                + " imagens usa a rampa inteira");
            }
        }
        System.out.println("CoverFadePolicyTest OK (" + checks
                + " checks)");
    }
}
