package com.victor.victorcria;

public final class FeedPolicyTest {
    private static int checks;
    private static void eq(Object a, Object b, String msg) {
        checks++;
        if (a == null ? b != null : !a.equals(b)) {
            throw new AssertionError(msg + ": " + a + " != " + b);
        }
    }
    public static void main(String[] args) {
        eq(FeedPolicy.imageHeightPx(1000, 0), 820, "altura 82%");
        eq(FeedPolicy.imageHeightPx(1000, 600), 600, "teto altura");
        eq(FeedPolicy.imageHeightPx(0, 600), 0, "largura zero");
        eq(FeedPolicy.folderThumbDp(true) > FeedPolicy.folderThumbDp(false),
                true, "atual maior");
        eq(FeedPolicy.noteVisible(" nota "), true, "nota visivel");
        eq(FeedPolicy.noteVisible("  "), false, "nota vazia fora");
        eq(FeedPolicy.noteVisible(null), false, "nota nula fora");
        eq(FeedPolicy.titleVisible("x"), true, "titulo visivel");
        eq(FeedPolicy.switchesFolder("a", "b"), true, "troca pasta");
        eq(FeedPolicy.switchesFolder("a", "a"), false, "atual nao troca");
        eq(FeedPolicy.switchesFolder("a", null), false, "nulo nao troca");
        System.out.println("FeedPolicyTest: " + checks + " checagens ok");
    }
}
