package com.victor.victorcria;

public final class FormatUtilTest {
    public static void main(String[] args) {
        check(FormatUtil.formatSize(2048).length() > 0, "tamanho formata");
        check(FormatUtil.formatMb(1024L * 1024L).contains("1"), "1 MB formata");
        check(FormatUtil.clockTime(0L).matches("\\d{2}:\\d{2}"), "hora HH:mm");
        check(FormatUtil.relativeTime(System.currentTimeMillis()).length() > 0,
                "tempo relativo formata");
        System.out.println("FormatUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
