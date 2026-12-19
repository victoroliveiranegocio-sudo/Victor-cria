package com.victor.victorcria;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Guarda dos estilos de ícone embutidos (JVM pura, rodar da raiz):
 * desenhos distintos de verdade (não só cor), sem moldura atrás do
 * glifo, faixa 0..13 coerente em loja/persistência/tema instalável
 * e dimensão independente — trocar só os ícones não mexe no tema
 * aplicado, e trocar outra peça não reseta os ícones.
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
        String main = read(new File(root, src + "MainActivity.java"));

        // faixa única 0..13 em todo lugar (valores antigos 0..8 intactos)
        check(appearance.contains("ICON_CURRENT = 0"), "ícone 0 antigo intacto");
        check(appearance.contains("ICON_FROSTED = 8"), "ícone 8 antigo intacto");
        check(appearance.contains("ICON_DOTS = 13"), "ícone novo até 13");
        check(appearance.contains("ICON_MAX = ICON_DOTS"), "ICON_MAX definido");
        check(appearance.contains("0, ICON_MAX)"), "clamp usa ICON_MAX");
        check(!appearance.contains("clamp(value, 0, 8)"), "sem clamp antigo 0..8");
        check(pack.contains("!in(icon, 0, 13)"), "tema instalável aceita 0..13");
        check(installed.contains("p.icon > 13"), "registro instalado aceita 0..13");

        // loja lista os 14 estilos com nome do desenho
        String[] names = {"Preenchido colorido", "Duplo tom", "Traço grosso",
                "Traço fino", "Mono suave", "Vidro com brilho interno",
                "Mono vazado preto/branco", "Pastel", "Natureza fosca",
                "Vazado colorido", "Petróleo", "Fosco translúcido",
                "Contorno tingido", "Pontilhado"};
        for (String n : names)
            check(store.contains("\"" + n + "\""), "loja lista: " + n);
        check(store.contains("AppIcons.forGlyph(AppIcons.PALETTE"),
                "chip de ícone mostra prévia real do estilo");

        // desenho distinto, não só cor
        check(icons.contains("outlineStyle()"), "modo vazado/contorno existe");
        check(icons.contains("Paint.Style.FILL_AND_STROKE"),
                "traço grosso enche e contorna");
        check(icons.contains("DashPathEffect"), "pontilhado desenhado");
        check(icons.contains("secondaryColor"), "duplo tom com segundo tom");
        check(icons.contains("PorterDuff.Mode.SRC_IN"),
                "brilho interno recortado no glifo");
        check(icons.contains("innerLight"), "vidro/pastel/petróleo/fosco com luz interna");
        check(icons.contains("natureColor()"), "natureza fosca com tons próprios");
        check(icons.contains("ICON_TINTED"), "contorno tingido em duas passadas");

        // regra do usuário: sem moldura/caixa/chip/halo atrás do glifo
        check(!icons.contains("setShadowLayer"), "sem sombra/halo no glifo");
        check(icons.contains("sem moldura"), "glifo solto documentado");
        check(icons.contains("ensureContrast"), "cor adaptativa ao fundo real");

        // independência da dimensão: setDimension só mexe na peça pedida
        int at = appearance.indexOf("static void setDimension");
        String body = appearance.substring(at,
                appearance.indexOf("setBackdropBlurLevel", at));
        check(body.contains("case 1: iconStyle = clamp(value, 0, ICON_MAX)"),
                "dim 1 troca só os ícones");
        check(body.indexOf("iconStyle") == body.lastIndexOf("iconStyle"),
                "outras dimensões não resetam os ícones");
        check(store.contains("independente do tema aplicado"),
                "loja diz que ícone é independente do tema");
        check(main.contains("Appearance.shape + \",\" + Appearance.iconStyle"),
                "trocar ícone invalida telas retidas (re-render)");

        // presets novos só no fim: índice salvo de tema antigo não muda
        check(appearance.indexOf("\"Vidro preto\"")
                < appearance.indexOf("\"Pontilhado\""),
                "presets novos anexados no fim");
        check(appearance.contains("ICON_PETROLEO, FONT_CONDENSED"),
                "preset petróleo usa ícone petróleo");

        System.out.println("IconStylesTest ok (" + checks + " checks)");
    }
}
