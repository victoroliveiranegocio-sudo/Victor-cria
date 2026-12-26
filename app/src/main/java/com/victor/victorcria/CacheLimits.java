package com.victor.victorcria;

/**
 * Tetos REAIS de cache de bitmap em memória, todos aqui —
 * antes o comentário dizia "129 MB no total" mas só os cinco
 * tetos desta classe somavam 165 MB e os caches estáticos
 * (ícones, glyphs, vidro, favicons, prévias) nem entravam na
 * conta: o teto teórico simultâneo passava de 350 MB.
 *
 * Soma dos tetos abaixo (TOTAL_BYTES): 239 MB no pior caso
 * simultâneo teórico. Na prática vários são mutuamente
 * exclusivos por tela (PDF × prancheta × visualizador) e as
 * miniaturas escalam pelo heap do aparelho
 * (thumbBytesForHeap: heap/6 entre 16 e 64 MB), então o
 * teto efetivo num aparelho comum fica bem abaixo disso.
 * Cache é cópia temporária para abrir rápido, nunca é onde
 * moram os dados do usuário: despejar (LRU/trim) não perde
 * nada, o app recria a cópia quando precisar.
 *
 *   miniaturas até 64 + PDF 64 + prancheta 28 + ícones 24
 *   + prévias do visualizador até 16 (janela de 5 em
 *     RGB_565, limitada pela janela, sem teto separado)
 *   + prévias IA 8 + glyphs 8 + vidro 8 + foto do tema 5
 *   + PNGs dos ícones gerados até 5 (comprimidos, 2 conjuntos)
 *   + capa do perfil 4 + favicons 4 + roda de cores 1 = 239 MB
 */
final class CacheLimits {
    static final int MB = 1024 * 1024;
    static final int THUMB_BYTES = 64 * MB;
    static final int PDF_BYTES = 64 * MB;
    static final int BOARD_BYTES = 28 * MB;
    static final int ICON_BYTES = 24 * MB;
    static final int VIEWER_PREVIEW_BYTES = 16 * MB;
    static final int AI_PREVIEW_BYTES = 8 * MB;
    static final int GLYPH_BYTES = 8 * MB;
    static final int GLASS_BYTES = 8 * MB;
    static final int THEME_PHOTO_BYTES = 5 * MB;
    static final int GENERATED_PNG_BYTES = 5 * MB;
    static final int COVER_BYTES = 4 * MB;
    static final int FAVICON_BYTES = 4 * MB;
    static final int WHEEL_BYTES = 1 * MB;
    static final int TOTAL_BYTES = THUMB_BYTES + PDF_BYTES
            + BOARD_BYTES + ICON_BYTES + VIEWER_PREVIEW_BYTES
            + AI_PREVIEW_BYTES + GLYPH_BYTES + GLASS_BYTES
            + THEME_PHOTO_BYTES + GENERATED_PNG_BYTES
            + COVER_BYTES + FAVICON_BYTES + WHEEL_BYTES;

    private CacheLimits() {
    }

    /** Miniaturas pelo heap: heap/6 entre 16 e 64 MB (27 MB
     *  fixos despejavam a grade no meio da rolagem). */
    static int thumbBytesForHeap(int heapMb) {
        int mb = Math.max(16, Math.min(64, heapMb / 6));
        return mb * MB;
    }

    /** Nível de poda do onTrimMemory. Os valores de fundo
     *  (UI_HIDDEN=20, BACKGROUND=40) são MENORES em urgência
     *  que RUNNING_CRITICAL=15, mas numericamente maiores: a
     *  comparação antiga (>= CRITICAL) destruía as abas de
     *  site inativas e esvaziava as miniaturas toda vez que
     *  o app só ia para segundo plano. Agora:
     *  0 nada · 1 caches estáticos · 2 caches pesados (sem
     *  destruir abas) · 3 tudo, incluindo abas inativas. */
    static int trimTier(int level) {
        // RUNNING_CRITICAL=15, TRIM_MEMORY_MODERATE=60,
        // TRIM_MEMORY_COMPLETE=80
        if (level == 15 || level >= 60) return 3;
        // RUNNING_LOW=10, UI_HIDDEN=20, BACKGROUND=40
        if (level >= 10) return 2;
        // RUNNING_MODERATE=5
        if (level >= 5) return 1;
        return 0;
    }
}
