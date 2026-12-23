package com.victor.victorcria;

public final class PdfOpenPolicyTest {
    private static int checks = 0;

    private static void eq(Object want, Object got, String what) {
        checks++;
        if (want == null ? got != null : !want.equals(got)) {
            throw new AssertionError(what + ": esperado=" + want
                    + " obtido=" + got);
        }
    }

    private static void ok(boolean cond, String what) {
        checks++;
        if (!cond) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        eq("/storage/emulated/0/Download/Livros/a.pdf",
                PdfOpenPolicy.realPathFromDocumentId(
                        "primary:Download/Livros/a.pdf"),
                "volume primary vira caminho real");
        eq("/storage/1234-ABCD/Livros/a.pdf",
                PdfOpenPolicy.realPathFromDocumentId(
                        "1234-ABCD:Livros/a.pdf"),
                "cartao SD vira caminho real");
        eq(null, PdfOpenPolicy.realPathFromDocumentId(null), "nulo");
        eq(null, PdfOpenPolicy.realPathFromDocumentId(""), "vazio");
        eq(null, PdfOpenPolicy.realPathFromDocumentId("sem-dois-pontos"),
                "formato desconhecido cai na URI SAF");
        eq(null, PdfOpenPolicy.realPathFromDocumentId("primary:"),
                "sem caminho relativo");
        eq(null, PdfOpenPolicy.realPathFromDocumentId(
                "primary:../segredo.pdf"), "sem escapar da pasta");
        eq(null, PdfOpenPolicy.realPathFromDocumentId(
                "primary:/etc/passwd"), "relativo nao comeca com barra");

        ok(!PdfOpenPolicy.isHeavy(0), "desconhecido nao e pesado");
        ok(!PdfOpenPolicy.isHeavy(PdfOpenPolicy.HEAVY_BYTES - 1),
                "abaixo do limiar");
        ok(PdfOpenPolicy.isHeavy(PdfOpenPolicy.HEAVY_BYTES),
                "no limiar ja avisa");
        ok(PdfOpenPolicy.isHeavy(200L * 1024 * 1024), "200 MB avisa");

        String[] padrao = PdfOpenPolicy.readerOrder(null);
        eq("cn.wps.xiaomi.abroad.lite", padrao[0], "Mi Doc primeiro");
        eq(3, padrao.length, "tres leitores conhecidos");
        String[] cache = PdfOpenPolicy.readerOrder(
                "com.android.fileexplorer");
        eq("com.android.fileexplorer", cache[0],
                "ultimo que funcionou vai na frente");
        eq(3, cache.length, "cache nao duplica leitor");
        String[] outro = PdfOpenPolicy.readerOrder("com.exemplo.leitor");
        eq("com.exemplo.leitor", outro[0], "cache desconhecido na frente");
        eq(4, outro.length, "conhecidos continuam de reserva");

        System.out.println("PdfOpenPolicyTest OK (" + checks
                + " checagens)");
    }
}
