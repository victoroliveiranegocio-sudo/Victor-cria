package com.victor.victorcria;

/** Testes da frente 3 (PDF zoom, pinça da prancheta, popup/login).
 *  Rodar contra as classes compiladas do app + android.jar:
 *  javac -cp <classes>:<android.jar> Frente3Test.java &&
 *  java -cp .:<classes>:<android.jar> com.victor.victorcria.Frente3Test */
public final class Frente3Test {
    public static void main(String[] args) {
        // --- pinça 1:1: ponto sob o meio dos dedos não foge ---
        float scale = 1.0f, tx = -100f, ty = -50f;
        float prevMidX = 400f, prevMidY = 600f, prevSpan = 200f;
        // dedos afastam 1,5x e o meio anda (+30, -20)
        float[] t = BoardView.pinchTransform(scale, tx, ty,
                prevMidX, prevMidY, prevSpan, 430f, 580f, 300f);
        check(Math.abs(t[0] - 1.5f) < 0.001f,
                "escala acompanha a distância exata dos dedos");
        float contentX = (prevMidX - tx) / scale;
        float contentY = (prevMidY - ty) / scale;
        check(Math.abs(contentX * t[0] + t[1] - 430f) < 0.01f,
                "ponto sob os dedos fica sob os dedos (x)");
        check(Math.abs(contentY * t[0] + t[2] - 580f) < 0.01f,
                "ponto sob os dedos fica sob os dedos (y)");
        // só passeio (mesma distância): visão anda exatamente o meio
        float[] pan = BoardView.pinchTransform(2f, 10f, 20f,
                300f, 300f, 180f, 340f, 260f, 180f);
        check(pan[0] == 2f && pan[1] == 50f && pan[2] == -20f,
                "dois dedos juntos passeiam 1:1 sem zoom");
        // tetos de escala preservados
        float[] max = BoardView.pinchTransform(4.9f, 0f, 0f,
                100f, 100f, 100f, 100f, 100f, 400f);
        check(max[0] == 5.0f, "teto de zoom da prancheta");
        float[] min = BoardView.pinchTransform(0.2f, 0f, 0f,
                100f, 100f, 400f, 100f, 100f, 100f);
        check(min[0] == 0.15f, "piso de zoom da prancheta");
        float[] degenerate = BoardView.pinchTransform(1f, 5f, 6f,
                0f, 0f, 0f, 10f, 10f, 0f);
        check(degenerate[0] == 1f && degenerate[1] == 5f
                && degenerate[2] == 6f, "span zero não salta");

        // --- detalhe do PDF: escala em degraus, região quantizada ---
        float s1 = ReaderPageCache.detailScale(0.9f, 2.0f);
        check(s1 >= 0.9f && s1 <= 0.9f * 1.15f * 1.42f,
                "recorte tem pixel para a tela sem exagero");
        float s2 = ReaderPageCache.detailScale(0.95f, 2.1f);
        check(s2 == s1, "pinçar um pouco não troca de degrau");
        check(ReaderPageCache.detailScale(0f, 2f) == 0f,
                "escala inválida não renderiza");
        float[] region = ReaderPageCache.quantizeRegion(
                300f, 500f, 400f, 700f, 1152f, 1630f);
        check(region[0] <= 300f && region[1] <= 500f
                && region[0] + region[2] >= 700f
                && region[1] + region[3] >= 1200f,
                "recorte cobre o visível com margem");
        check(region[0] >= 0f && region[1] >= 0f
                && region[0] + region[2] <= 1152f
                && region[1] + region[3] <= 1630f,
                "recorte preso aos limites da página");
        check(ReaderPageCache.detailCovers(region, s1,
                        320f, 520f, 400f, 700f, 0.9f),
                "passeio dentro da margem reusa o recorte");
        check(!ReaderPageCache.detailCovers(region, s1,
                        0f, 0f, 400f, 700f, 0.9f),
                "sair da margem pede recorte novo");
        check(!ReaderPageCache.detailCovers(region, s1,
                        320f, 520f, 400f, 700f, 2.5f),
                "zoom maior pede recorte mais nítido");
        check(ReaderPageCache.DETAIL_MAX_PIXELS <= 3000000L,
                "recorte tem teto de pixels (memória)");

        // --- popup/login: adblock fora, popunder sem gesto fecha ---
        check(SocialBrowser.isAuthUrl(
                        "https://accounts.google.com/o/oauth2/auth"),
                "OAuth é login");
        check(SocialBrowser.isAuthUrl(
                        "https://www.facebook.com/login.php"),
                "login.php é login");
        check(SocialBrowser.isAuthUrl(
                        "https://idmsa.apple.com/appleauth/auth/signin"),
                "Apple ID é login");
        check(!SocialBrowser.isAuthUrl(
                        "https://www.pinterest.com/pin/123/"),
                "página comum não é login");
        check(!SocialBrowser.isAuthUrl(null), "nulo não é login");
        check(SocialBrowser.shouldAutoClosePopup(false,
                        "https://popads.net/banner"),
                "popunder de anúncio sem gesto fecha sozinho");
        check(!SocialBrowser.shouldAutoClosePopup(true,
                        "https://popads.net/banner"),
                "janela com gesto nunca fecha sozinha");
        check(!SocialBrowser.shouldAutoClosePopup(false,
                        "https://accounts.google.com/o/oauth2/auth"),
                "login sem gesto (assíncrono) abre e fica");
        check(!SocialBrowser.shouldAutoClosePopup(false,
                        "https://example.com/pagina"),
                "janela comum sem gesto fica aberta");

        System.out.println("Frente3Test: todos passaram");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("FALHOU: " + label);
    }
}
