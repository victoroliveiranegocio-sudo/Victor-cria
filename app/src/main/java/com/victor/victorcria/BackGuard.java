package com.victor.victorcria;

/** Um único voltar por aperto, venha ele de onde vier.
 *
 *  No aparelho do usuário (POCO/Android 16) o mesmo aperto do botão
 *  de retorno pode chegar por mais de um caminho: tecla
 *  (dispatchKeyEvent DOWN/UP), callback preditivo
 *  (OnBackInvokedDispatcher) e onBackPressed. Sem trava, o primeiro
 *  disparo voltava da pasta para a lista e o segundo, ~200-300 ms
 *  depois (tempo de soltar o botão), já caía na tela principal e
 *  abria a confirmação de saída por cima do render — fechamento/
 *  crash ao sair de pasta, mesmo com o caminho unificado.
 *
 *  Regras:
 *  - aperto de tecla em andamento só trata uma vez, mesmo segurado
 *    além da janela (callback no DOWN + tecla no UP, ou vice-versa);
 *  - qualquer disparo dentro da janela após um voltar tratado é
 *    duplicata do mesmo aperto e é ignorado;
 *  - voltar legítimo depois da janela funciona normalmente. */
final class BackGuard {
    static final long WINDOW_MS = 350L;

    private boolean keyDown;
    private boolean keyHandled;
    private long lastHandledAt = Long.MIN_VALUE / 2;

    /** Tecla voltar apertada (ACTION_DOWN). */
    void onKeyDown() { onKeyDown(0); }

    /** Segurar o voltar gera ACTION_DOWN repetidos
     *  (repeatCount > 0): são o MESMO aperto — ignorar, senão
     *  cada repetição descia um nível a mais. Devolve false se
     *  é repetição (não reinicia o estado do aperto). */
    boolean onKeyDown(int repeatCount) {
        if (repeatCount > 0) return false;
        keyDown = true;
        keyHandled = false;
        return true;
    }

    static boolean isRepeat(int repeatCount) {
        return repeatCount > 0;
    }

    /** Tecla voltar solta (ACTION_UP): true se deve tratar agora. */
    boolean onKeyUp(long nowMs) {
        boolean handledDuringPress = keyHandled;
        keyDown = false;
        keyHandled = false;
        if (handledDuringPress) {
            // já tratado neste aperto (callback no DOWN): renova a
            // janela para um disparo tardio do sistema também cair
            lastHandledAt = nowMs;
            return false;
        }
        return tryHandle(nowMs);
    }

    /** Voltar do sistema: callback preditivo ou onBackPressed. */
    boolean onSystemBack(long nowMs) {
        if (keyDown) {
            if (keyHandled) return false;
            keyHandled = true;
        }
        return tryHandle(nowMs);
    }

    private boolean tryHandle(long nowMs) {
        if (nowMs - lastHandledAt < WINDOW_MS) return false;
        lastHandledAt = nowMs;
        return true;
    }
}
