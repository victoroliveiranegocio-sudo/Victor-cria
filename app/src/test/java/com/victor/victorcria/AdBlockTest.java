package com.victor.victorcria;

/** Testes simples do AdBlock, executáveis com javac/java puro. */
public final class AdBlockTest {
    public static void main(String[] args) {
        check(AdBlock.shouldBlock(
                "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", false),
                "adsbygoogle bloqueado");
        check(AdBlock.shouldBlock(
                "https://www.doubleclick.net/activity", false),
                "doubleclick bloqueado");
        check(AdBlock.shouldBlock(
                "https://cdn.exemplo.com/prebid.js", false),
                "prebid bloqueado por caminho");
        check(!AdBlock.shouldBlock(
                "https://br.pinterest.com/pin/123/", false),
                "pinterest liberado");
        check(!AdBlock.shouldBlock(
                "https://i.pinimg.com/originals/ab/cd.jpg", false),
                "imagem liberada");
        check(!AdBlock.shouldBlock(
                "https://www.doubleclick.net/", true),
                "página principal nunca bloqueada");
        System.out.println("AdBlockTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
