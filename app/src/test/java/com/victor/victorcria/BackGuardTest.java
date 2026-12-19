package com.victor.victorcria;

/** Um aperto do botão de retorno = um voltar, mesmo chegando por
 *  tecla + callback preditivo + onBackPressed (POCO/Android 16). */
public final class BackGuardTest {
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FALHOU: " + name);
    }

    public static void main(String[] args) {
        // tecla sozinha: DOWN + UP trata uma vez, no UP
        BackGuard g = new BackGuard();
        g.onKeyDown();
        check(g.onKeyUp(1000), "tecla trata no UP");
        check(!g.onSystemBack(1050), "callback tardio do mesmo aperto ignorado");
        check(!g.onSystemBack(1200), "onBackPressed tardio ignorado");
        check(g.onSystemBack(2000), "voltar legítimo depois da janela");

        // callback no DOWN + tecla no UP (aperto segurado além da janela)
        g = new BackGuard();
        g.onKeyDown();
        check(g.onSystemBack(1000), "callback trata no DOWN");
        check(!g.onKeyUp(2200), "UP do mesmo aperto segurado ignorado");
        check(!g.onSystemBack(2300), "disparo após UP ignorado");
        check(g.onSystemBack(3200), "próximo voltar legítimo");

        // gesto: callback + onBackPressed duplicados
        g = new BackGuard();
        check(g.onSystemBack(5000), "gesto trata");
        check(!g.onSystemBack(5010), "duplicata do gesto ignorada");
        check(g.onSystemBack(6000), "gesto seguinte legítimo");

        // dois apertos rápidos de tecla dentro da janela: um só
        g = new BackGuard();
        g.onKeyDown();
        check(g.onKeyUp(1000), "primeiro aperto");
        g.onKeyDown();
        check(!g.onKeyUp(1300), "segundo aperto dentro da janela ignorado");
        g.onKeyDown();
        check(g.onKeyUp(2500), "aperto depois da janela");

        System.out.println("BackGuardTest ok");
    }
}
