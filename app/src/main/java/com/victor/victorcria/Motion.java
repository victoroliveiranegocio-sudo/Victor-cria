package com.victor.victorcria;

/** Velocidade única das animações da interface: 0,75 (pedido do
 *  usuário; não 0,50). As durações-base do código são multiplicadas
 *  por este fator num lugar só, então menu, popups e transição de
 *  telas andam no mesmo ritmo e nenhum chamador inventa o seu. */
final class Motion {
    private Motion() { }

    static final float SPEED = 0.75f;

    /** Duração efetiva de uma animação cuja base é baseMs. */
    static long duration(long baseMs) {
        if (baseMs <= 0L) return 0L;
        return Math.max(1L, Math.round(baseMs * SPEED));
    }
}
