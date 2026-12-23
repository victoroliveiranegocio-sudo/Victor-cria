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
        check(UrlUtil.stripSensitiveParams(
                "https://x.com/p?q=mao&access_token=abc&code=123")
                .equals("https://x.com/p?q=mao"),
                "backup sem token/code na query");
        check(UrlUtil.stripSensitiveParams("https://x.com/p?token=abc")
                .equals("https://x.com/p"), "query so sensivel some");
        check(UrlUtil.stripSensitiveParams("https://x.com/p?q=mao#topo")
                .equals("https://x.com/p?q=mao#topo"),
                "query comum e fragmento ficam");
        System.out.println("UrlUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
