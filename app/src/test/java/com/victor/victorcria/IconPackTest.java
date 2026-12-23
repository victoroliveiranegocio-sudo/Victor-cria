package com.victor.victorcria;

/** Validação do formato de pacote de ícones instalável ("+ ícones"). */
public final class IconPackTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) {
        String valid = "{\"formato\":\"victor-cria-icones\",\"versao\":1,"
                + "\"nome\":\"Meus Ícones\",\"descricao\":\"Teste\","
                + "\"icones\":{\"imagem\":\"imagem.png\",\"pasta\":\"pasta.png\","
                + "\"menu\":\"menu.png\",\"voltar\":\"seta.png\","
                + "\"anterior\":\"seta.png\"}}";
        IconPack.Parsed p = IconPack.parse(valid);
        check(p != null, "pacote válido parseia");
        check("Meus Ícones".equals(p.name) && p.icons.size() == 5,
                "campos do pacote");
        check("seta.png".equals(p.icons.get("voltar"))
                && "seta.png".equals(p.icons.get("anterior")),
                "mesmo arquivo pode servir a dois glifos");

        check(IconPack.parse(null) == null, "null recusado");
        check(IconPack.parse("{}") == null, "vazio recusado");
        check(IconPack.parse(valid.replace("victor-cria-icones", "outro"))
                == null, "formato estranho recusado");
        check(IconPack.parse(valid.replace("\"versao\":1", "\"versao\":2"))
                == null, "versão futura recusada");
        check(IconPack.parse(valid.replace("\"nome\":\"Meus Ícones\"",
                "\"nome\":\"\"")) == null, "nome vazio recusado");
        check(IconPack.parse(valid.replace("\"menu\":\"menu.png\"",
                "\"desconhecido\":\"menu.png\"")) == null,
                "glifo fora da whitelist recusado");
        check(IconPack.parse(valid.replace("\"menu\":\"menu.png\"",
                "\"menu\":\"menu.svg\"")) == null, "SVG recusado (sem código)");
        check(IconPack.parse(valid.replace("\"menu\":\"menu.png\"",
                "\"menu\":\"../menu.png\"")) == null, "travessia recusada");
        check(IconPack.parse(valid.replace("\"menu\":\"menu.png\"",
                "\"menu\":\"sub/menu.png\"")) == null, "subpasta recusada");
        check(IconPack.parse(valid.replace("\"pasta\":\"pasta.png\",",
                "\"pasta\":\"pasta.png\",\"pasta\":\"outra.png\","))
                == null, "chave duplicada recusada");
        check(IconPack.parse(valid.replace("\"icones\":{", "\"icones\":{},\"x\":{"))
                == null, "objeto icones vazio/duplicado recusado");
        check(IconPack.parse("{\"formato\":\"victor-cria-icones\","
                + "\"versao\":1,\"nome\":\"X\",\"icones\":{}}") == null,
                "sem nenhum ícone recusado");
        String huge = valid + " ".repeat(40_000);
        check(IconPack.parse(huge) == null, "JSON gigante recusado");

        // whitelist de glifos cobre o AppIcons (menos a bolinha de cor)
        check(IconPack.maxGlyphs() == 76, "76 glifos substituíveis");
        check("imagem".equals(IconPack.keyForGlyph(1)), "glifo 1 = imagem");
        check("chevron".equals(IconPack.keyForGlyph(74)), "glifo 74 = chevron");
        check("rodar_paisagem".equals(IconPack.keyForGlyph(76)),
                "glifo 76 = rodar/paisagem");
        check(IconPack.glyphForKey("rodar_paisagem") == 76,
                "chave rodar_paisagem");
        check("inicio".equals(IconPack.keyForGlyph(77)),
                "glifo 77 = casinha/tela inicial");
        check(IconPack.glyphForKey("inicio") == 77, "chave inicio");
        check(IconPack.keyForGlyph(67) == null, "bolinha de cor fora do pacote");
        check(IconPack.glyphForKey("engrenagem") == 48, "chave engrenagem");
        check(IconPack.glyphForKey("cor") == -1, "chave cor recusada");
        check(IconPack.glyphForKey(null) == -1, "chave null recusada");

        // entradas do ZIP: só manifesto + PNG chapado
        check(IconPack.isIconPackEntry("icones.json"), "zip icones.json");
        check(IconPack.isIconPackEntry("imagem.png"), "zip png chapado");
        check(!IconPack.isIconPackEntry("../imagem.png"), "zip-slip recusado");
        check(!IconPack.isIconPackEntry("pasta/imagem.png"), "subpasta recusada");
        check(!IconPack.isIconPackEntry("script.sh"), "executável recusado");
        check(!IconPack.isIconPackEntry("imagem.svg"), "svg recusado");
        check(!IconPack.isIconPackEntry("tema.json"), "tema.json não é manifesto");
        check(!IconPack.isIconPackEntry(".oculto.png"), "oculto recusado");

        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        check(IconPack.isPngMagic(png), "magic PNG");
        check(!IconPack.isPngMagic("PK\u0003\u0004xxxx".getBytes()),
                "ZIP não é PNG");
        check(!IconPack.isPngMagic(new byte[]{1, 2}), "curto não é PNG");
        check(!IconPack.isPngMagic(null), "null não é PNG");

        check(IconPack.dimensionsOk(192, 192), "192 quadrado ok");
        check(IconPack.dimensionsOk(48, 48), "mínimo ok");
        check(IconPack.dimensionsOk(512, 512), "máximo ok");
        check(!IconPack.dimensionsOk(47, 47), "pequeno demais recusado");
        check(!IconPack.dimensionsOk(513, 513), "grande demais recusado");
        check(!IconPack.dimensionsOk(192, 96), "retangular recusado");

        // glifo solto sem moldura: fundo transparente de verdade
        int w = 100, h = 100;
        int[] glyph = new int[w * h];
        for (int y = 30; y < 70; y++)
            for (int x = 30; x < 70; x++) glyph[y * w + x] = 0xFF112233;
        check(IconPack.glyphPixelsOk(glyph, w, h), "glifo solto ok");
        int[] tile = new int[w * h];
        java.util.Arrays.fill(tile, 0xFF112233);
        check(!IconPack.glyphPixelsOk(tile, w, h), "tile opaco recusado");
        int[] roundedTile = new int[w * h];
        for (int y = 4; y < 96; y++)
            for (int x = 4; x < 96; x++) roundedTile[y * w + x] = 0xFF112233;
        check(!IconPack.glyphPixelsOk(roundedTile, w, h),
                "caixinha arredondada opaca recusada");
        int[] invisible = new int[w * h];
        check(!IconPack.glyphPixelsOk(invisible, w, h), "invisível recusado");
        check(IconPack.averageColor(glyph) == 0xFF112233, "cor média do glifo");
        check(IconPack.averageColor(invisible) == 0, "sem cor média");

        // legibilidade adaptativa contra o fundo real
        check(IconPack.needsTint(0xFF000000, 0xFF000000),
                "preto sobre preto precisa tingir");
        check(IconPack.needsTint(0xFFFFFFFF, 0xFFFFFFFF),
                "branco sobre branco precisa tingir");
        check(!IconPack.needsTint(0xFFFFFFFF, 0xFF000000),
                "branco sobre preto legível sem tingir");
        check(!IconPack.needsTint(0, 0xFF000000), "sem cor média não tinge");
        int tintDark = IconPack.readableTint(0xFF202020, 0xFF101418);
        check(IconPack.contrastRatio(tintDark, 0xFF101418) >= 4.2f,
                "tingimento legível sobre fundo escuro");
        int tintLight = IconPack.readableTint(0xFFF0F0F0, 0xFFFFFFFF);
        check(IconPack.contrastRatio(tintLight, 0xFFFFFFFF) >= 4.2f,
                "tingimento legível sobre fundo claro");

        // regressão Loja de temas: tile roxo com pincel branco sobre
        // superfície escura — o resgate NÃO pode achatar numa cor
        // só (quadrado vazio); tem detalhe e a matriz preserva
        int[] themeTile = new int[w * h];
        for (int y = 10; y < 90; y++)
            for (int x = 10; x < 90; x++)
                themeTile[y * w + x] = 0xFF8E24AA;
        for (int y = 35; y < 65; y++)
            for (int x = 35; x < 65; x++)
                themeTile[y * w + x] = 0xFFFFFFFF;
        check(IconPack.hasColorDetail(themeTile),
                "tile com motivo tem detalhe de cor");
        check(!IconPack.hasColorDetail(glyph),
                "glifo de uma cor só sem detalhe");
        check(!IconPack.hasColorDetail(invisible),
                "invisível sem detalhe");
        int themeAvg = IconPack.averageColor(themeTile);
        check(IconPack.needsTint(themeAvg, 0xFF0E2A52),
                "roxo médio sobre azul-marinho precisa resgate");
        float[] rescue = IconPack.rescueMatrix(themeAvg, 0xFF0E2A52);
        // aplica a matriz: pincel branco continua claro, tile
        // clareia mas continua bem mais escuro que o pincel
        java.util.function.IntUnaryOperator applyR = px -> {
            int r = Math.round(rescue[0] * ((px >> 16) & 0xFF)
                    + rescue[4]);
            return Math.max(0, Math.min(255, r));
        };
        check(applyR.applyAsInt(0xFFFFFFFF) >= 240,
                "resgate mantém motivo branco claro");
        int tileR = applyR.applyAsInt(0xFF8E24AA);
        check(tileR > 0x8E && tileR < 220,
                "resgate clareia o tile sem apagar o motivo");
        float[] rescueLight = IconPack.rescueMatrix(
                0xFFF3E5F5, 0xFFFFFFFF);
        check(rescueLight[0] < 1f && rescueLight[4] < 20f,
                "resgate sobre fundo claro escurece");
        // monocromático preserva luminância: branco vira tinta
        // cheia, roxo vira tinta escura — desenho continua
        float[] mono = IconPack.monoMatrix(0xFFFFFFFF);
        float lumWhite = mono[0] + mono[1] + mono[2];
        float lumPurple = mono[0] * 0x8E + mono[1] * 0x24
                + mono[2] * 0xAA;
        check(lumWhite > 0.99f && lumPurple < 90f,
                "mono preserva motivo claro sobre tile escuro");
        // chave da Loja de temas existe e volta ao glifo 75
        check("tema".equals(IconPack.keyForGlyph(75)),
                "glifo 75 é a chave tema");
        check(IconPack.glyphForKey("tema") == 75,
                "chave tema volta ao glifo 75");

        // download: só .vcicones desvia para os ícones; imagem e ZIP
        // genérico continuam nos caminhos de sempre
        check(IconPack.looksLikeIconDownload(
                "https://exemplo.com/pacote.vcicones", null, null),
                "download .vcicones");
        check(IconPack.looksLikeIconDownload("https://exemplo.com/baixar",
                "attachment; filename=\"meus.vcicones\"", null),
                "disposition .vcicones");
        check(!IconPack.looksLikeIconDownload(
                "https://exemplo.com/foto.png", null, "image/png"),
                "imagem continua download de imagem");
        check(!IconPack.looksLikeIconDownload(
                "https://exemplo.com/pacote.zip", null, "application/zip"),
                "zip genérico fareja conteúdo no caminho das fontes");
        check(!IconPack.looksLikeIconDownload(
                "https://fonts.google.com/download?family=X", null,
                "application/zip"), "google fonts continua fonte");

        // reordenar pacotes na aba "mais ícones": preso às pontas
        check(IconPack.movedIndex(1, -1, 3) == 0, "subir pacote");
        check(IconPack.movedIndex(0, -1, 3) == 0, "primeiro não sobe mais");
        check(IconPack.movedIndex(1, 1, 3) == 2, "descer pacote");
        check(IconPack.movedIndex(2, 1, 3) == 2, "último não desce mais");
        check(IconPack.movedIndex(0, 1, 0) == -1, "lista vazia sem destino");

        System.out.println("IconPackTest: " + checks + " verificações ok");
    }
}
