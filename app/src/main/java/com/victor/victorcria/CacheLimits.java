package com.victor.victorcria;

/**
 * Teto travado de cache em memória: ~100 MB no total, somando todos os
 * caches de bitmap do app. Cada cache despeja o item menos usado (LRU)
 * ao encher — cache é cópia temporária para abrir rápido, nunca é onde
 * moram os dados do usuário, então despejar não perde nada: o app só
 * recria a cópia quando precisar de novo.
 *
 * Distribuição (soma = 97 MB, com ~3 MB de folga até os 100 MB):
 *   miniaturas 27 MB + páginas de PDF 32 MB + prancheta 28 MB
 *   + capa do perfil até 4 MB + roda de cores até 1 MB
 *   + foto do tema até 5 MB (decode amostrado; borrada é bem menor).
 */
final class CacheLimits {
    static final int MB = 1024 * 1024;
    static final int TOTAL_BYTES = 100 * MB;
    static final int THUMB_BYTES = 27 * MB;
    static final int PDF_BYTES = 32 * MB;
    static final int BOARD_BYTES = 28 * MB;
    static final int COVER_BYTES = 4 * MB;
    static final int WHEEL_BYTES = 1 * MB;
    static final int THEME_PHOTO_BYTES = 5 * MB;

    private CacheLimits() {
    }
}
