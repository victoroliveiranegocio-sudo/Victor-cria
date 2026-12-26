package com.victor.victorcria;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Pre-instalado gerado por modo (JVM pura, rodar da raiz):
 * claro Suave, escuro/AMOLED Neon, troca automatica; asset
 * embutido de cada conjunto e um .vcicones unico com as 76
 * funcoes do catalogo em PNG 192x192 dentro dos tetos.
 */
public final class GeneratedIconSetsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        check(GeneratedIconSets.COUNT == 2, "dois conjuntos gerados");
        check(GeneratedIconSets.VERSION >= 1, "versao da arte");
        check(GeneratedIconSets.ICON_COUNT == 76, "76 funcoes");
        check(IconCatalog.ENTRIES.length == 76,
                "catalogo tem 76 funcoes");

        // modo -> conjunto: base clara Suave, base escura e
        // preto AMOLED Neon; Victor/imagem pelo fundo real
        check(GeneratedIconSets.setForMode(UiPalette.SOURCE_BASE,
                UiPalette.UI_BRANCO_FRIO, true)
                == GeneratedIconSets.SUAVE, "claro -> Suave");
        check(GeneratedIconSets.setForMode(UiPalette.SOURCE_BASE,
                UiPalette.UI_ESTILO_A, false)
                == GeneratedIconSets.NEON, "escuro -> Neon");
        check(GeneratedIconSets.setForMode(UiPalette.SOURCE_BASE,
                UiPalette.UI_PRETO_AMOLED, false)
                == GeneratedIconSets.NEON, "AMOLED -> Neon");
        check(GeneratedIconSets.setForMode(UiPalette.SOURCE_VICTOR,
                UiPalette.UI_BRANCO_FRIO, false)
                == GeneratedIconSets.NEON,
                "Victor escuro -> Neon mesmo com base clara lembrada");
        check(GeneratedIconSets.setForMode(UiPalette.SOURCE_IMAGE,
                UiPalette.UI_PRETO_AMOLED, true)
                == GeneratedIconSets.SUAVE,
                "imagem clara -> Suave mesmo com AMOLED lembrado");
        check(UiPalette.palette(UiPalette.UI_BRANCO_FRIO, null).light,
                "branco frio e claro");
        check(!UiPalette.palette(UiPalette.UI_ESTILO_A, null).light,
                "Estilo A e escuro");
        check(!UiPalette.palette(UiPalette.UI_PRETO_AMOLED, null).light,
                "AMOLED e escuro");

        String[] ids = {"suave-claro-gerado", "neon-escuro-gerado"};
        String[] labels = {"Suave claro gerado", "Neon escuro gerado"};
        for (int i = 0; i < GeneratedIconSets.COUNT; i++) {
            GeneratedIconSets.Set set = GeneratedIconSets.SETS[i];
            check(ids[i].equals(set.id), "id do conjunto: " + set.id);
            check(labels[i].equals(set.label),
                    "nome do conjunto: " + set.label);
            check(set.asset.equals(
                    "icones-gerados/" + set.id + ".b64"),
                    "asset embutido: " + set.asset);
            check(set.description.contains("todas as funcoes"),
                    "cobertura total declarada: " + set.label);
            check(GeneratedIconSets.set(i) == set, "set(i) devolve");
            checkAsset(root, set);
        }
        check(GeneratedIconSets.set(-1) == null, "indice negativo");
        check(GeneratedIconSets.set(GeneratedIconSets.COUNT) == null,
                "indice alem do fim");

        // prioridade no desenho: pacote aplicado manda, gerado
        // do modo e o pre-instalado, cores preservadas
        String src = "app/src/main/java/com/victor/victorcria/";
        String packs = new String(Files.readAllBytes(new File(root,
                src + "InstalledIconPacks.java").toPath()),
                StandardCharsets.UTF_8);
        check(packs.contains("requestGenerated"),
                "gerado entra no desenho do glifo (decode fora da UI)");
        check(packs.contains("prewarmGeneratedAsync"),
                "gerado pre-carregado em segundo plano");
        check(packs.contains("preserveColors"),
                "gerado sem resgate que apaga o desenho");
        check(!packs.contains("startsWith(\"Cartoon\")"),
                "cartoon instalado nao e mais o padrao sem escolha");
        String icons = new String(Files.readAllBytes(new File(root,
                src + "AppIcons.java").toPath()),
                StandardCharsets.UTF_8);
        check(icons.contains("ArtisticIconSets.MONO"),
                "padrao em Canvas monocromatico branco/preto");
        check(packs.contains("useGeneratedPack"),
                "gerado so entra se ele escolher o pacote");
        String store = new String(Files.readAllBytes(new File(root,
                src + "ThemeStore.java").toPath()),
                StandardCharsets.UTF_8);
        check(store.contains(
                "\"VICTOR CRIA (monocromático branco/preto)\""),
                "loja mostra o padrao monocromatico");
        check(store.contains("Pacote só vale se você escolher"),
                "loja diz que pacote so com escolha dele");

        System.out.println("GeneratedIconSetsTest ok ("
                + checks + " checks)");
    }

    /** Asset .b64 -> .vcicones unico validado: manifesto com o
     *  nome do conjunto, 76 PNGs 192x192 das funcoes do
     *  catalogo, nada alem disso, dentro dos tetos do pacote. */
    private static void checkAsset(File root,
                                   GeneratedIconSets.Set set)
            throws Exception {
        File asset = new File(root,
                "app/src/main/assets/" + set.asset);
        check(asset.isFile(), "asset existe: " + set.asset);
        String b64 = new String(Files.readAllBytes(asset.toPath()),
                StandardCharsets.UTF_8);
        byte[] zipBytes = Base64.getMimeDecoder().decode(b64);
        check(zipBytes.length <= IconPack.MAX_PACK_BYTES,
                "pacote dentro do teto: " + set.id);
        Set<String> keys = new HashSet<>();
        String manifest = null;
        long total = 0;
        try (ZipInputStream zip = new ZipInputStream(
                new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                check(IconPack.isIconPackEntry(name),
                        "entrada valida no gerado: " + name);
                java.io.ByteArrayOutputStream out =
                        new java.io.ByteArrayOutputStream();
                int n;
                while ((n = zip.read(buf)) > 0) out.write(buf, 0, n);
                byte[] data = out.toByteArray();
                if (name.equals("icones.json")) {
                    check(manifest == null, "manifesto unico");
                    manifest = new String(data,
                            StandardCharsets.UTF_8);
                    continue;
                }
                String key = name.substring(0, name.length() - 4);
                check(IconPack.glyphForKey(key) >= 0,
                        "funcao da whitelist: " + key);
                check(keys.add(key), "funcao sem duplicar: " + key);
                check(data.length <= IconPack.MAX_ICON_BYTES,
                        "icone dentro do teto: " + key);
                total += data.length;
                check(IconPack.isPngMagic(
                        java.util.Arrays.copyOf(data, 8)),
                        "PNG de verdade: " + key);
                // IHDR: largura/altura big-endian apos a assinatura
                int w = ((data[16] & 0xFF) << 24)
                        | ((data[17] & 0xFF) << 16)
                        | ((data[18] & 0xFF) << 8) | (data[19] & 0xFF);
                int h = ((data[20] & 0xFF) << 24)
                        | ((data[21] & 0xFF) << 16)
                        | ((data[22] & 0xFF) << 8) | (data[23] & 0xFF);
                check(w == IconPack.STANDARD_ICON_PX
                        && h == IconPack.STANDARD_ICON_PX,
                        "192x192: " + key);
            }
        }
        check(total <= IconPack.MAX_TOTAL_ICON_BYTES,
                "total dentro do teto: " + set.id);
        check(keys.size() == GeneratedIconSets.ICON_COUNT,
                "76 icones: " + set.id + " (" + keys.size() + ")");
        for (IconCatalog.Entry e : IconCatalog.ENTRIES) {
            check(keys.contains(e.key),
                    "cobre a funcao " + e.key + " em " + set.id);
        }
        IconPack.Parsed parsed = IconPack.parse(manifest);
        check(parsed != null, "manifesto valido: " + set.id);
        check(set.label.equals(parsed.name),
                "manifesto com o nome do conjunto: " + set.id);
        check(parsed.icons.size() == GeneratedIconSets.ICON_COUNT,
                "manifesto com 76 funcoes: " + set.id);
    }
}
