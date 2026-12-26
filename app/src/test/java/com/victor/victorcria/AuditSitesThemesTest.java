package com.victor.victorcria;

import java.util.Arrays;
import java.util.HashSet;

/** Auditoria Área C: sites/rede/update/temas (lógica pura). */
public final class AuditSitesThemesTest {
    private static int checks;

    private static void ok(boolean cond, String what) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + what);
    }

    private static void eq(Object got, Object want, String what) {
        checks++;
        if (want == null ? got != null : !want.equals(got)) {
            throw new AssertionError("FALHOU: " + what
                    + " esperado=" + want + " veio=" + got);
        }
    }

    public static void main(String[] args) {
        // AdBlock: ponto final e query sem barra não escapam;
        // página principal e login social seguem liberados
        ok(AdBlock.shouldBlock("https://doubleclick.net./x.js", false),
                "host com ponto final bloqueado");
        ok(AdBlock.shouldBlock("https://doubleclick.net?x=1", false),
                "host com query sem barra bloqueado");
        ok(!AdBlock.shouldBlock("https://doubleclick.net./", true),
                "principal nunca bloqueada");
        ok(!AdBlock.shouldBlock(
                "https://connect.facebook.net/pt_BR/sdk.js", false),
                "login social liberado");

        // Update: falha fechado, nunca versão menor/igual
        ok(UpdateCheckPolicy.isValidVersion("3.30.1"), "versão válida");
        ok(!UpdateCheckPolicy.isValidVersion("0"), "0 não é versão");
        ok(!UpdateCheckPolicy.isValidVersion("0.0.0"), "0.0.0 não é versão");
        ok(!UpdateCheckPolicy.isValidVersion(""), "vazia não é versão");
        ok(UpdateCheckPolicy.isNewerVersion("3.31.0", "3.30.1"),
                "maior é atualização");
        ok(!UpdateCheckPolicy.isNewerVersion("3.30.1", "3.30.1"),
                "igual não é atualização");
        ok(!UpdateCheckPolicy.isNewerVersion("3.30.0", "3.30.1"),
                "menor não é atualização");
        ok(!UpdateCheckPolicy.isNewerVersion("9.9.9", "0"),
                "atual ilegível não autoriza");
        ok(UpdateCheckPolicy.apkAcceptable(
                "com.victor.victorcria.novo", 272,
                "com.victor.victorcria.novo", 271),
                "APK mesmo pacote e código maior");
        ok(!UpdateCheckPolicy.apkAcceptable(
                "com.outro.app", 999,
                "com.victor.victorcria.novo", 271),
                "APK de outro pacote recusado");
        ok(!UpdateCheckPolicy.apkAcceptable(
                "com.victor.victorcria.novo", 271,
                "com.victor.victorcria.novo", 271),
                "APK código igual recusado");
        ok(!UpdateCheckPolicy.apkAcceptable(
                "com.victor.victorcria.novo", 270,
                "com.victor.victorcria.novo", 271),
                "APK código menor recusado");
        ok(UpdateCheckPolicy.shouldAutoLaunchInstaller(false),
                "instalador abre na primeira vez");
        ok(!UpdateCheckPolicy.shouldAutoLaunchInstaller(true),
                "instalador não reabre em loop");
        ok(!UpdateCheckPolicy.queryFailureIsFatal(1),
                "falha transitória de query tolerada");
        ok(UpdateCheckPolicy.queryFailureIsFatal(
                UpdateCheckPolicy.MAX_QUERY_FAILURES),
                "falhas seguidas desistem");

        // Chave de rolagem normalizada
        eq(SocialUrlUtil.normalizeScrollUrl(
                "https://exemplo.com/pasta?utm_source=x&id=7#topo"),
                "https://exemplo.com/pasta?id=7",
                "fragmento e utm fora, id fica");
        eq(SocialUrlUtil.normalizeScrollUrl(
                "https://exemplo.com/p?b=2&fbclid=abc&a=1"),
                "https://exemplo.com/p?a=1&b=2",
                "query ordenada sem volátil");
        eq(SocialUrlUtil.normalizeScrollUrl("https://exemplo.com/p?"),
                "https://exemplo.com/p", "query vazia fora");

        // Login em português protegido
        ok(SocialBrowser.isAuthUrl("https://exemplo.com/entrar"),
                "entrar é login");
        ok(SocialBrowser.isAuthUrl("https://exemplo.com/minha-conta"),
                "minha-conta é login");
        ok(SocialBrowser.isAuthUrl("https://exemplo.com/acesso/login"),
                "acesso é login");
        ok(!SocialBrowser.isAuthUrl("https://exemplo.com/pasta/arte"),
                "pasta comum não é login");

        // Fundo IA: redirect relativo resolvido, http recusado
        eq(InstalledAiBackgrounds.resolveRedirect(
                "https://exemplo.com/a/b.png", "../c.png"),
                "https://exemplo.com/c.png", "redirect relativo");
        eq(InstalledAiBackgrounds.resolveRedirect(
                "https://exemplo.com/a.png", "http://exemplo.com/b.png"),
                null, "redirect http recusado");
        eq(InstalledAiBackgrounds.resolveRedirect(
                "https://exemplo.com/a.png", "  "), null,
                "redirect vazio recusado");

        // Rede: https promovido e sourceKey forte com legado
        eq(NetUtil.promoteHttps("http://exemplo.com/x"),
                "https://exemplo.com/x", "http vira https");
        eq(NetUtil.promoteHttps("https://exemplo.com/x"),
                "https://exemplo.com/x", "https fica");
        String key = NetUtil.webSourceKey("https://exemplo.com/a.jpg");
        ok(key.startsWith("web:") && key.length() == 28,
                "sourceKey SHA truncado");
        ok(!key.equals(NetUtil.webSourceKey(
                "https://exemplo.com/b.jpg")), "sourceKeys distintas");
        ok(NetUtil.legacyWebSourceKey("https://exemplo.com/a.jpg")
                .startsWith("web:"), "chave legada reproduzida");

        // Importação: teto de pixels, pequena aceita
        ok(ImportController.imageDimensionsOk(800, 600), "imagem normal");
        ok(ImportController.imageDimensionsOk(120, 90),
                "última candidata pequena aceita");
        ok(!ImportController.imageDimensionsOk(20000, 10),
                "lado gigante recusado");
        ok(!ImportController.imageDimensionsOk(16384, 16384),
                "pixels gigantes recusados");
        ok(!ImportController.imageDimensionsOk(0, 100),
                "dimensão zero recusada");

        // 4 UIs: valor desconhecido/antigo cai no Estilo A;
        // gradiente do Victor desconhecido cai no padrao
        eq(UiPalette.clampMode(99), UiPalette.UI_ESTILO_A,
                "ui desconhecida migra p/ Estilo A");
        eq(UiPalette.clampMode(-1), UiPalette.UI_ESTILO_A,
                "sem ui_modo cai no Estilo A");
        eq(VictorGradients.clampIndex(999), 0,
                "gradiente desconhecido cai no padrao");
        ok(VictorGradients.count() >= 9,
                "5 gradientes do Victor + 4 paletas aprovadas");

        // Nome único respeita teto com sufixo
        String longName = "Tema com nome bem longo demais para caber";
        String candidate = InstalledThemes.uniqueCandidate(longName,
                new HashSet<>(Arrays.asList(
                        longName.substring(0, 40).toLowerCase())), 40);
        ok(candidate.length() <= 40 && candidate.endsWith(" 2"),
                "uniqueName trunca base antes do sufixo");

        // icones.json em subpasta: mesmo critério genérico
        eq(InstalledIconPacks.manifestPrefix(Arrays.asList(
                "icones.json", "pasta.png")), "", "manifesto na raiz");
        eq(InstalledIconPacks.manifestPrefix(Arrays.asList(
                "meu-pacote/icones.json", "meu-pacote/pasta.png")),
                "meu-pacote/", "manifesto em subpasta");
        eq(InstalledIconPacks.manifestPrefix(Arrays.asList(
                "meu-pacote/icones.json", "fora.png")), null,
                "arquivo fora do prefixo recusado");
        eq(InstalledIconPacks.manifestPrefix(Arrays.asList(
                "pasta.png")), null, "sem manifesto recusado");
        eq(InstalledIconPacks.manifestPrefix(Arrays.asList(
                "a/icones.json", "b/icones.json")), null,
                "dois manifestos recusados");

        System.out.println("AuditSitesThemesTest: " + checks
                + " verificações passaram");
    }
}
