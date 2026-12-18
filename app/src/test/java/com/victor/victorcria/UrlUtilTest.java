package com.victor.victorcria;

public final class UrlUtilTest {
    public static void main(String[] args) {
        check(UrlUtil.domainOf("https://www.pinterest.com/pin/1")
                .equals("pinterest.com"), "domínio sem www");
        check(UrlUtil.denseDomainKey("https://br.pinterest.com/")
                .equals("pinterest.com"), "chave pinterest");
        check(UrlUtil.plausibleResumeUrl("https://pornpics.com/",
                "https://www.pornpics.com/galleries/x"), "mesmo site retoma");
        check(!UrlUtil.plausibleResumeUrl("https://pornpics.com/",
                "https://br.pinterest.com/pin/1"), "outro site não contamina");
        check(UrlUtil.plausibleResumeUrl("https://pin.it/abc",
                "https://br.pinterest.com/pin/1"), "pin.it redireciona");
        System.out.println("UrlUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
