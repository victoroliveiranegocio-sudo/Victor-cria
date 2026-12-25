package com.victor.victorcria;

public final class ShareOptionsTest {
    private static int checks;
    private static void ok(boolean cond, String name) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        ok(ShareOptions.isShareAction(
                "android.intent.action.SEND"), "send");
        ok(ShareOptions.isShareAction(
                "android.intent.action.SEND_MULTIPLE"), "multi");
        ok(!ShareOptions.isShareAction(
                "android.intent.action.MAIN"), "main nao");
        ok(ShareOptions.LABELS.length == 3, "tres opcoes");
        ok(ShareOptions.sameSiteUrl(
                "https://www.pinterest.com/pin/1/",
                "http://pinterest.com/pin/1"), "mesmo site");
        ok(!ShareOptions.sameSiteUrl(
                "https://pinterest.com/pin/1",
                "https://pinterest.com/pin/2"), "pin diferente");
        ok(ShareOptions.pendingCollectMatches(
                "https://www.instagram.com/p/abc/",
                "https://instagram.com/p/abc/?hl=pt"),
                "coleta mesmo dominio");
        ok(!ShareOptions.pendingCollectMatches(
                "https://instagram.com/p/abc/",
                "https://example.com/"), "coleta outro dominio");
        ok(!ShareOptions.pendingCollectMatches("", 
                "https://instagram.com/"), "sem pendente");
        System.out.println("ShareOptionsTest: " + checks
                + " checagens ok");
    }
}
