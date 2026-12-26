package com.victor.victorcria;

/** Tetos reais de cache: a soma declarada e a soma dos
 *  tetos (antes "129 MB" com 165 MB so nos cinco primeiros
 *  e caches estaticos fora da conta). */
public final class CacheLimitsTest {
    private static int checks = 0;

    private static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        int sum = CacheLimits.THUMB_BYTES + CacheLimits.PDF_BYTES
                + CacheLimits.BOARD_BYTES + CacheLimits.ICON_BYTES
                + CacheLimits.VIEWER_PREVIEW_BYTES
                + CacheLimits.AI_PREVIEW_BYTES
                + CacheLimits.GLYPH_BYTES + CacheLimits.GLASS_BYTES
                + CacheLimits.THEME_PHOTO_BYTES
                + CacheLimits.GENERATED_PNG_BYTES
                + CacheLimits.COVER_BYTES
                + CacheLimits.FAVICON_BYTES
                + CacheLimits.WHEEL_BYTES;
        ok(CacheLimits.TOTAL_BYTES == sum,
                "total e a soma real dos tetos");
        ok(CacheLimits.TOTAL_BYTES == 239 * CacheLimits.MB,
                "teto teorico simultaneo 239 MB");
        // caches antes so por contagem, agora com teto em bytes
        ok(CacheLimits.GLYPH_BYTES == 8 * CacheLimits.MB,
                "glyphs com teto em bytes");
        ok(CacheLimits.GLASS_BYTES == 8 * CacheLimits.MB,
                "vidro com teto em bytes");
        ok(CacheLimits.FAVICON_BYTES == 4 * CacheLimits.MB,
                "favicons com teto em bytes");
        // miniaturas pelo heap
        ok(CacheLimits.thumbBytesForHeap(96) == 16 * CacheLimits.MB,
                "heap pequeno: piso 16 MB");
        ok(CacheLimits.thumbBytesForHeap(256)
                == 42 * CacheLimits.MB,
                "heap 256: heap/6");
        ok(CacheLimits.thumbBytesForHeap(1024)
                == 64 * CacheLimits.MB,
                "heap grande: teto 64 MB");
        // poda por nivel: fundo nao e pressao critica
        ok(CacheLimits.trimTier(0) == 0, "sem pressao, sem poda");
        ok(CacheLimits.trimTier(5) == 1,
                "RUNNING_MODERATE poda caches estaticos");
        ok(CacheLimits.trimTier(10) == 2,
                "RUNNING_LOW poda caches pesados");
        ok(CacheLimits.trimTier(15) == 3,
                "RUNNING_CRITICAL poda tudo");
        ok(CacheLimits.trimTier(20) == 2,
                "UI_HIDDEN nao destroi abas");
        ok(CacheLimits.trimTier(40) == 2,
                "BACKGROUND nao destroi abas");
        ok(CacheLimits.trimTier(60) == 3,
                "MODERATE em fundo poda tudo");
        ok(CacheLimits.trimTier(80) == 3,
                "COMPLETE poda tudo");
        System.out.println("CacheLimitsTest: " + checks
                + " checagens ok");
    }
}
