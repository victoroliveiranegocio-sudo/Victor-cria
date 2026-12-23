package com.victor.victorcria;

public final class VividColorTest {
    private static int checks = 0;
    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }
    public static void main(String[] args) {
        int muted = 0xFF8A6A5A;
        int vivid = VividColor.vivid(muted, 1.30f, 0.10f);
        ok(VividColor.saturation(vivid) > VividColor.saturation(muted) + 0.08f,
                "saturacao sobe de verdade");
        ok(VividColor.vivid(0xFFFFFFFF, 1.3f, 0.1f) == 0xFFFFFFFF, "branco fica");
        ok(VividColor.vivid(0xFF161616, 1.3f, 0.1f) == 0xFF161616, "cinza fica");
        ok(((VividColor.vivid(0x801E88E5, 1.25f, 0.06f) >>> 24) & 0xFF) == 0x80,
                "alfa preservado");
        int blue = VividColor.vivid(0xFF1E88E5, 1.25f, 0.06f);
        ok((blue & 0xFF) > ((blue >> 16) & 0xFF), "matiz azul mantido");
        ok(VividColor.saturation(VividColor.vivid(0xFFFF0000, 1.3f, 0.1f)) <= 1f,
                "saturacao nao passa do teto");
        System.out.println("VividColorTest: " + checks + " checagens ok");
    }
}
