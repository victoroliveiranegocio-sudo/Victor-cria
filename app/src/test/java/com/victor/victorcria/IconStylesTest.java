package com.victor.victorcria;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Guarda do ícone embutido (JVM pura, rodar da raiz): UM só estilo
 * pré-instalado bem desenhado por função — os 14 estilos padrão
 * repetidos foram retirados a pedido do usuário, valores antigos
 * migram para o único e pacotes baixados/instalados de sites de
 * ícones continuam intactos e independentes do tema.
 */
public final class IconStylesTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()),
                StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        String src = "app/src/main/java/com/victor/victorcria/";
        String appearance = read(new File(root, src + "Appearance.java"));
        String icons = read(new File(root, src + "AppIcons.java"));
        String store = read(new File(root, src + "ThemeStore.java"));
        String pack = read(new File(root, src + "ThemePack.java"));
        String installed = read(new File(root, src + "InstalledThemes.java"));
        String packs = read(new File(root, src + "InstalledIconPacks.java"));
        String main = read(new File(root, src + "MainActivity.java"));

        // um só estilo embutido; legado migra, tema antigo não quebra
        check(appearance.contains("ICON_CURRENT = 0"), "ícone único é o 0");
        check(appearance.contains("ICON_MAX = ICON_CURRENT"),
                "um só estilo pré-instalado");
        check(appearance.contains("iconStyle = ICON_CURRENT; // legado"),
                "valor antigo migra para o único");
        check(pack.contains("!in(icon, 0, 13)"),
                "tema instalável antigo continua aceito");
        check(pack.contains("p.icon = 0; // legado"),
                "tema instalável normaliza para o único");
        check(installed.contains("p.icon > 13"),
                "registro instalado antigo continua aceito");
        check(installed.contains(
                "Appearance.iconStyle = Appearance.ICON_CURRENT"),
                "aplicar tema instalado usa o único estilo");

        // loja: um chip embutido, nenhum estilo repetido listado
        check(store.contains("\"VICTOR CRIA (desenho próprio)\""),
                "loja mostra o único estilo embutido");
        String[] removed = {"Preenchido colorido", "Duplo tom",
                "Traço grosso", "Traço fino", "Mono suave",
                "Vidro com brilho interno", "Mono vazado preto/branco",
                "Natureza fosca\", \"Vazado", "Fosco translúcido",
                "Contorno tingido\", \"Pontilhado"};
        for (String n : removed)
            check(!store.contains(n), "estilo repetido fora da loja: " + n);
        check(store.contains("Pacotes instalados continuam abaixo"),
                "loja diz que pacotes instalados continuam");
        check(store.contains("AppIcons.forGlyph(AppIcons.PALETTE"),
                "chip mostra prévia real do desenho");

        // desenho próprio por função, sem filtro sobre glifo padrão
        check(icons.contains("drawBuiltIn"), "embutido usa desenho próprio");
        check(icons.contains("ArtisticGlyphs.draw"),
                "embutido desenha por função");
        check(packs.contains("ArtisticGlyphs.draw"),
                "conjunto artístico desenha por função");
        check(!packs.contains("transformColor"),
                "sem filtro de cor sobre o glifo padrão");
        check(packs.contains("replaceOlderArtisticPack"),
                "reinstalar substitui o conjunto antigo");
        check(!icons.contains("setShadowLayer"), "sem sombra/halo no glifo");
        check(icons.contains("sem moldura"), "glifo solto documentado");
        check(icons.contains("ensureContrast"),
                "cor adaptativa ao fundo real");

        // pacotes de sites intactos e independentes do tema
        check(packs.contains("downloadCatalogSet"),
                "conjuntos de sites continuam");
        check(packs.contains("drawableForGlyph"),
                "pacote instalado continua mandando no glifo");
        check(appearance.contains("installedIconPackId fica"),
                "trocar tema não troca o pacote em uso");
        int at = appearance.indexOf("static void setDimension");
        String body = appearance.substring(at,
                appearance.indexOf("setBackdropBlurLevel", at));
        check(body.contains("case 1: iconStyle = clamp(value, 0, ICON_MAX)"),
                "dim 1 só aceita o único estilo");
        check(main.contains("Appearance.shape + \",\" + Appearance.iconStyle"),
                "trocar ícone invalida telas retidas (re-render)");

        System.out.println("IconStylesTest ok (" + checks + " checks)");
    }
}
