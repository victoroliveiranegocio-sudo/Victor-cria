package com.victor.victorcria;

import java.util.HashSet;
import java.util.Set;

/** Catálogo de funções: identificação, semântica, termos pt/en e
 *  ícone relacionado por conjunto livre — nunca desenho sem relação. */
public final class IconCatalogTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        check(IconCatalog.ENTRIES.length == IconPack.maxGlyphs(),
                "toda função do app catalogada");
        Set<String> keys = new HashSet<>();
        for (IconCatalog.Entry e : IconCatalog.ENTRIES) {
            check(IconPack.glyphForKey(e.key) > 0,
                    "chave é função real: " + e.key);
            check(keys.add(e.key), "sem função duplicada: " + e.key);
            check(e.label != null && !e.label.isEmpty(),
                    "função identificada: " + e.key);
            check(e.semantic != null && e.semantic.length() >= 8,
                    "semântica da função: " + e.key);
            check(e.termsPt != null && !e.termsPt.isEmpty()
                    && e.termsEn != null && !e.termsEn.isEmpty(),
                    "termos pt/en: " + e.key);
            for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
                String name = IconCatalog.iconName(set, e);
                if (name != null) {
                    check(name.matches("[a-z0-9][a-z0-9-]*"),
                            "nome de ícone seguro: " + e.key + "/" + name);
                    String url = IconCatalog.downloadUrl(set, e);
                    check(IconCatalog.isAllowedDownloadUrl(url),
                            "download só da API do Iconify: " + url);
                }
                check(IconCatalog.siteUrl(set, e).startsWith("https://"),
                        "site do conjunto https: " + e.key);
            }
        }
        // fechar é X em todos os conjuntos; exclamação é só do aviso
        IconCatalog.Entry fechar = IconCatalog.entryForKey("fechar");
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            String name = IconCatalog.iconName(set, fechar);
            check("x".equals(name) || name.startsWith("close"),
                    "fechar é X, nunca exclamação: " + name);
        }
        IconCatalog.Entry aviso = IconCatalog.entryForKey("aviso");
        check(IconCatalog.iconName(IconCatalog.SET_TABLER, aviso)
                .contains("alert"), "aviso é o alerta");
        // sem equivalente relacionado = sem nome (desenho atual fica)
        IconCatalog.Entry sapo = IconCatalog.entryForKey("sapo");
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            check(IconCatalog.iconName(set, sapo) == null,
                    "sapo sem equivalente não inventa desenho");
            check(IconCatalog.downloadUrl(set, sapo) == null,
                    "sapo não baixa nada sem relação");
        }
        check("rating-18-plus".equals(IconCatalog.iconName(
                IconCatalog.SET_TABLER, IconCatalog.entryForKey("adulto"))),
                "adulto 18+ relacionado no Tabler");
        check("duck".equals(IconCatalog.iconName(
                IconCatalog.SET_ICONIFY, IconCatalog.entryForKey("pato"))),
                "pato relacionado no Iconify");
        // cobertura real de cada conjunto livre pré-configurado
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            check(IconCatalog.coverage(set) >= 60,
                    IconCatalog.SETS[set].label + " cobre 60+ funções: "
                            + IconCatalog.coverage(set));
            check(IconCatalog.SETS[set].homeUrl.startsWith("https://"),
                    "site pré-configurado: " + IconCatalog.SETS[set].label);
            check(IconCatalog.SETS[set].license != null
                    && !IconCatalog.SETS[set].license.isEmpty(),
                    "licença livre declarada: " + IconCatalog.SETS[set].label);
        }
        // Solar (CC BY 4.0): conjunto pronto com atribuição registrada
        check(IconCatalog.SET_COUNT == 5, "cinco conjuntos prontos");
        check("solar".equals(IconCatalog.SETS[IconCatalog.SET_SOLAR].prefix),
                "prefixo Solar na API do Iconify");
        check(IconCatalog.SETS[IconCatalog.SET_SOLAR].attribution
                .contains("480 Design"), "atribuição Solar registrada");
        check(IconCatalog.coverage(IconCatalog.SET_SOLAR) >= 65,
                "Solar cobre 65+ funções: "
                        + IconCatalog.coverage(IconCatalog.SET_SOLAR));
        check("close-bold".equals(IconCatalog.iconName(
                IconCatalog.SET_SOLAR, fechar)), "Solar fechar é X");
        // contexto de site de ícones (não confundir com imagens)
        check(IconCatalog.isIconSiteUrl(
                "https://icon-sets.iconify.design/solar/"),
                "Iconify/Solar é site de ícones");
        check(IconCatalog.isIconSiteUrl("https://lucide.dev/icons/"),
                "Lucide é site de ícones");
        check(!IconCatalog.isIconSiteUrl("https://www.pinterest.com/"),
                "Pinterest não é site de ícones");
        check(!IconCatalog.isIconSiteUrl(null), "sem URL, sem contexto");
        check(!IconCatalog.isAllowedDownloadUrl(
                "https://exemplo.com/lucide/x.svg"), "host estranho recusado");
        // Solar (CC BY 4.0): conjunto pronto com atribuição registrada
        check(IconCatalog.SET_COUNT == 5, "cinco conjuntos prontos");
        check("solar".equals(IconCatalog.SETS[IconCatalog.SET_SOLAR].prefix),
                "prefixo Solar na API do Iconify");
        check(IconCatalog.SETS[IconCatalog.SET_SOLAR].attribution
                .contains("480 Design"), "atribuição Solar registrada");
        check(IconCatalog.coverage(IconCatalog.SET_SOLAR) >= 65,
                "Solar cobre 65+ funções: "
                        + IconCatalog.coverage(IconCatalog.SET_SOLAR));
        check("close-bold".equals(IconCatalog.iconName(
                IconCatalog.SET_SOLAR, fechar)), "Solar fechar é X");
        // contexto de site de ícones (não confundir com imagens)
        check(IconCatalog.isIconSiteUrl(
                "https://icon-sets.iconify.design/solar/"),
                "Iconify/Solar é site de ícones");
        check(IconCatalog.isIconSiteUrl("https://lucide.dev/icons/"),
                "Lucide é site de ícones");
        check(!IconCatalog.isIconSiteUrl("https://www.pinterest.com/"),
                "Pinterest não é site de ícones");
        check(!IconCatalog.isIconSiteUrl(null), "sem URL, sem contexto");
        check(!IconCatalog.isAllowedDownloadUrl(
                "http://api.iconify.design/lucide/x.svg"), "http recusado");
        System.out.println("IconCatalogTest: " + checks + " verificações ok");
    }
}
