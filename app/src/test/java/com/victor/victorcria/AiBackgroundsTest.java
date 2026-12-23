package com.victor.victorcria;

/** Testes da lojinha Geração por IA (lógica pura). */
public final class AiBackgroundsTest {
    private static int checks;

    private static void ok(boolean cond, String what) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + what);
    }

    public static void main(String[] args) {
        ok(AiBackgrounds.BUILTINS.length == 4, "4 pré-instalados");
        ok(AiBackgrounds.isBuiltinId("petroleo-noturno"), "petróleo é pré-instalado");
        ok(AiBackgrounds.isBuiltinId("pastel-azul-roxo"), "pastel é pré-instalado");
        ok(AiBackgrounds.isBuiltinId("mono-preto"), "mono é pré-instalado");
        ok(AiBackgrounds.isBuiltinId("vidro-escuro"), "vidro é pré-instalado");
        ok(!AiBackgrounds.isBuiltinId("ia-1234"), "instalado não é pré-instalado");
        ok("geracao-ia/mono-preto.webp".equals(
                AiBackgrounds.builtinAsset("mono-preto")), "asset do mono");
        ok(AiBackgrounds.builtinAsset("nada") == null, "asset desconhecido null");

        String req = AiBackgrounds.requestText("  floresta   petróleo  ", false);
        ok(req.contains("floresta petróleo"), "prompt normalizado no pedido");
        ok(req.contains("GERAÇÃO POR IA"), "pedido cita a pasta");
        ok(req.contains("9:16"), "pedido cita formato vertical");
        ok(!req.contains("referência"), "sem referência quando não há");
        String reqRef = AiBackgrounds.requestText("igual a foto", true);
        ok(reqRef.contains("referência"), "com referência quando há");
        ok(AiBackgrounds.normalizePrompt(null).isEmpty(), "prompt null vazio");
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 900; i++) big.append('a');
        ok(AiBackgrounds.normalizePrompt(big.toString()).length()
                <= AiBackgrounds.MAX_PROMPT_CHARS, "prompt tem teto");

        ok("jpg".equals(AiBackgrounds.acceptedExtension("fundo.JPG", null)), "jpg aceito");
        ok("jpg".equals(AiBackgrounds.acceptedExtension("fundo.jpeg", null)), "jpeg vira jpg");
        ok("png".equals(AiBackgrounds.acceptedExtension("fundo.png", null)), "png aceito");
        ok("webp".equals(AiBackgrounds.acceptedExtension(null, "image/webp")), "webp por mime");
        ok(AiBackgrounds.acceptedExtension("fundo.gif", "image/gif") == null, "gif recusado");
        ok(AiBackgrounds.acceptedExtension("fundo.exe", null) == null, "exe recusado");
        ok(AiBackgrounds.acceptedExtension(null, null) == null, "sem tipo recusado");

        ok(AiBackgrounds.isSafeId("ia-abc123"), "id seguro");
        ok(!AiBackgrounds.isSafeId("../etc"), "id travessia recusado");
        ok(!AiBackgrounds.isSafeId("IA-ABC"), "id maiúsculo recusado");

        ok("floresta".equals(AiBackgrounds.displayName("floresta", "x.jpg")),
                "nome vem do prompt");
        ok("meu fundo".equals(AiBackgrounds.displayName("", "meu_fundo.jpg")),
                "nome vem do arquivo");
        ok(AiBackgrounds.displayName("", null).contains("IA"), "nome padrão");

        ok(AiBackgrounds.looksLikeAiBackgroundDownload(
                "https://x.com/fundo.vcfundo", null), "vcfundo desvia");
        ok(AiBackgrounds.looksLikeAiBackgroundDownload(
                "https://x.com/geracao-ia/fundo.jpg", null), "geracao-ia desvia");
        ok(!AiBackgrounds.looksLikeAiBackgroundDownload(
                "https://x.com/foto.jpg", "image/jpeg"), "foto comum não desvia");
        ok(!AiBackgrounds.looksLikeAiBackgroundDownload(null, null), "null não desvia");

        System.out.println("AiBackgroundsTest: " + checks + " checagens ok");
    }
}
