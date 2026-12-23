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
            check("x".equals(name) || name.startsWith("close")
                    || name.startsWith("dismiss")
                    || name.startsWith("cross"),
                    "fechar é X, nunca exclamação: " + name);
        }
        IconCatalog.Entry aviso = IconCatalog.entryForKey("aviso");
        check(IconCatalog.iconName(IconCatalog.SET_TABLER, aviso)
                .contains("alert"), "aviso é o alerta");
        // sem equivalente relacionado = sem nome (desenho atual fica)
        IconCatalog.Entry sapo = IconCatalog.entryForKey("sapo");
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            if (set == IconCatalog.SET_FLUENT_EMOJI) continue;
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
            check(IconCatalog.coverage(set) >= 40,
                    IconCatalog.SETS[set].label + " cobre 40+ funções: "
                            + IconCatalog.coverage(set));
            check(IconCatalog.SETS[set].homeUrl.startsWith("https://"),
                    "site pré-configurado: " + IconCatalog.SETS[set].label);
            check(IconCatalog.SETS[set].license != null
                    && !IconCatalog.SETS[set].license.isEmpty(),
                    "licença livre declarada: " + IconCatalog.SETS[set].label);
        }
        // Solar (CC BY 4.0): conjunto pronto com atribuição registrada
        check(IconCatalog.SET_COUNT == 7, "sete conjuntos prontos");
        check("solar".equals(IconCatalog.SETS[IconCatalog.SET_SOLAR].prefix),
                "prefixo Solar na API do Iconify");
        check(IconCatalog.SETS[IconCatalog.SET_SOLAR].attribution
                .contains("480 Design"), "atribuição Solar registrada");
        check(IconCatalog.coverage(IconCatalog.SET_SOLAR) >= 65,
                "Solar cobre 65+ funções: "
                        + IconCatalog.coverage(IconCatalog.SET_SOLAR));
        check("close-bold".equals(IconCatalog.iconName(
                IconCatalog.SET_SOLAR, fechar)), "Solar fechar é X");
        // artísticos/coloridos Fluent (MIT): ilustrados tipo Xiaomi,
        // sem copiar proprietário; fechar continua X
        check("fluent-color".equals(IconCatalog.SETS[
                IconCatalog.SET_FLUENT_COLOR].prefix), "prefixo Fluent Color");
        check("fluent-emoji-flat".equals(IconCatalog.SETS[
                IconCatalog.SET_FLUENT_EMOJI].prefix), "prefixo Fluent Emoji");
        check(IconCatalog.coverage(IconCatalog.SET_FLUENT_COLOR) >= 40,
                "Fluent Color cobre 40+: "
                        + IconCatalog.coverage(IconCatalog.SET_FLUENT_COLOR));
        check(IconCatalog.coverage(IconCatalog.SET_FLUENT_EMOJI) >= 65,
                "Fluent Emoji cobre 65+: "
                        + IconCatalog.coverage(IconCatalog.SET_FLUENT_EMOJI));
        check("dismiss-circle-24".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_COLOR, fechar)),
                "Fluent Color fechar é X");
        check("cross-mark".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_EMOJI, fechar)),
                "Fluent Emoji fechar é X");
        check("frog".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_EMOJI, sapo)),
                "sapo tem equivalente no Fluent Emoji");
        // loja de temas tem função/ícone próprio em todos os conjuntos
        IconCatalog.Entry tema = IconCatalog.entryForKey("tema");
        check(tema != null, "loja de temas catalogada");
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            check(IconCatalog.iconName(set, tema) != null,
                    "tema com ícone relacionado: "
                            + IconCatalog.SETS[set].label);
        }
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
        check(IconCatalog.SET_COUNT == 7, "sete conjuntos prontos");
        check("solar".equals(IconCatalog.SETS[IconCatalog.SET_SOLAR].prefix),
                "prefixo Solar na API do Iconify");
        check(IconCatalog.SETS[IconCatalog.SET_SOLAR].attribution
                .contains("480 Design"), "atribuição Solar registrada");
        check(IconCatalog.coverage(IconCatalog.SET_SOLAR) >= 65,
                "Solar cobre 65+ funções: "
                        + IconCatalog.coverage(IconCatalog.SET_SOLAR));
        check("close-bold".equals(IconCatalog.iconName(
                IconCatalog.SET_SOLAR, fechar)), "Solar fechar é X");
        // artísticos/coloridos Fluent (MIT): ilustrados tipo Xiaomi,
        // sem copiar proprietário; fechar continua X
        check("fluent-color".equals(IconCatalog.SETS[
                IconCatalog.SET_FLUENT_COLOR].prefix), "prefixo Fluent Color");
        check("fluent-emoji-flat".equals(IconCatalog.SETS[
                IconCatalog.SET_FLUENT_EMOJI].prefix), "prefixo Fluent Emoji");
        check(IconCatalog.coverage(IconCatalog.SET_FLUENT_COLOR) >= 40,
                "Fluent Color cobre 40+: "
                        + IconCatalog.coverage(IconCatalog.SET_FLUENT_COLOR));
        check(IconCatalog.coverage(IconCatalog.SET_FLUENT_EMOJI) >= 65,
                "Fluent Emoji cobre 65+: "
                        + IconCatalog.coverage(IconCatalog.SET_FLUENT_EMOJI));
        check("dismiss-circle-24".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_COLOR, fechar)),
                "Fluent Color fechar é X");
        check("cross-mark".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_EMOJI, fechar)),
                "Fluent Emoji fechar é X");
        check("frog".equals(IconCatalog.iconName(
                IconCatalog.SET_FLUENT_EMOJI, sapo)),
                "sapo tem equivalente no Fluent Emoji");
        // loja de temas tem função/ícone próprio em todos os conjuntos
        IconCatalog.Entry tema2 = IconCatalog.entryForKey("tema");
        check(tema2 != null, "loja de temas catalogada");
        for (int set = 0; set < IconCatalog.SET_COUNT; set++) {
            check(IconCatalog.iconName(set, tema2) != null,
                    "tema com ícone relacionado: "
                            + IconCatalog.SETS[set].label);
        }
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
        // formatos genéricos: nome do arquivo mapeia para a função
        check("pasta".equals(IconCatalog.keyForFileName("pasta.png")), "pasta.png");
        check("pasta".equals(IconCatalog.keyForFileName("icons/folder.svg")), "folder.svg");
        check("fechar".equals(IconCatalog.keyForFileName("close-bold.svg")), "close vira fechar X");
        check("fechar".equals(IconCatalog.keyForFileName("ic-x-24.png")), "x vira fechar");
        check(IconCatalog.keyForFileName("exclamation.svg") == null
                || !"fechar".equals(IconCatalog.keyForFileName("exclamation.svg")),
                "exclamação nunca vira fechar");
        check(IconCatalog.keyForFileName("qualquer-coisa.png") == null,
                "sem relação não mapeia");
        check("tema".equals(IconCatalog.keyForFileName("paintbrush.svg")),
                "pincel vira loja de temas");
        // busca online tambem PNG transparente: candidatos da pagina
        // (href/src/data-src/srcset, aspas simples/duplas), prioridade
        // PNG > SVG > WebP > ICO, nome mapeado p/ funcao
        java.util.List<String> cand = IconCatalog.iconCandidatesFromHtml(
                "<a href=\"/icons/folder.png\">x</a>"
                + "<img src='/icons/close.svg'>"
                + "<img data-src=\"/icons/folder-transparent.png?v=2\">"
                + "<img srcset=\"/icons/search.png 1x, /icons/search@2x.png 2x\">"
                + "<img src=\"/foto.jpg\"><a href=\"/icons/folder.png\">dup</a>");
        check(cand.size() == 5, "candidatos sem duplicar/jpg: " + cand);
        check(cand.contains("/icons/folder.png"), "PNG da pagina entra");
        check(IconCatalog.candidatePriority("/i/folder.png")
                < IconCatalog.candidatePriority("/i/folder.svg"),
                "PNG transparente tem prioridade sobre SVG");
        check(IconCatalog.candidatePriority("/i/folder.svg")
                < IconCatalog.candidatePriority("/i/folder.webp"),
                "SVG antes de WebP");
        check("pasta".equals(IconCatalog.keyForFileName(
                "/icons/folder-transparent.png?v=2")),
                "folder-transparent.png vira pasta");
        check("buscar".equals(IconCatalog.keyForFileName(
                "/icons/search@2x.png")), "search@2x.png vira buscar");
        check("fechar".equals(IconCatalog.keyForFileName(
                "close-icon.png")), "close-icon.png vira fechar X");
        // tamanho padrao: encaixe sem esticar, fonte raster aceita
        check(IconPack.STANDARD_ICON_PX == 192, "tamanho padrao 192");
        int[] fit = IconPack.fitStandardSize(512, 256);
        check(fit[0] == 192 && fit[1] == 96, "512x256 encaixa 192x96");
        fit = IconPack.fitStandardSize(100, 100);
        check(fit[0] == 192 && fit[1] == 192, "quadrado vira padrao");
        check(IconPack.sourceDimensionsOk(512, 256), "PNG nao quadrado entra");
        check(!IconPack.sourceDimensionsOk(32, 32), "pequeno demais recusa");
        check(!IconPack.sourceDimensionsOk(1024, 64), "proporcao nao-icone recusa");
        System.out.println("IconCatalogTest: " + checks + " verificações ok");
    }
}
