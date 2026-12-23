package com.victor.victorcria;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarda dos temas dark premium das referências de layout de
 * 2026-12-23 (JVM pura, rodar da raiz): os oito presets novos
 * existem, são escuros quentes com acento coral/âmbar legível,
 * usam as estampas novas e continuam mescláveis por peça — a
 * estética entra, a organização do app não muda.
 */
public final class ThemePresetsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()),
                StandardCharsets.UTF_8);
    }

    private static double luminance(String hex) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = Integer.parseInt(hex.substring(1 + i * 2, 3 + i * 2), 16) / 255.0;
            c[i] = v <= 0.04045 ? v / 12.92
                    : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private static double contrast(String a, String b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        String src = "app/src/main/java/com/victor/victorcria/";
        String appearance = read(new File(root, src + "Appearance.java"));
        String backdrop = read(new File(root, src + "ThemeBackdrop.java"));
        String store = read(new File(root, src + "ThemeStore.java"));
        String pack = read(new File(root, src + "ThemePack.java"));
        String installed = read(new File(root, src + "InstalledThemes.java"));

        String[] names = {"Vidro coral", "Editorial grafite",
                "Dashboard modular", "Estúdio artístico",
                "Hub neomórfico", "Grade visual criativa",
                "Tinta e coral", "Noite âmbar"};
        Pattern hex = Pattern.compile("#[0-9A-Fa-f]{6}");
        for (String name : names) {
            int at = appearance.indexOf("new Preset(\"" + name + "\"");
            check(at >= 0, "preset dark premium existe: " + name);
            Matcher m = hex.matcher(appearance.substring(at));
            String[] colors = new String[3];
            for (int i = 0; i < 3; i++) {
                check(m.find(), name + " tem cor " + i);
                colors[i] = m.group();
            }
            String bg = colors[0], surface = colors[1], accent = colors[2];
            // escuro com acento quente coral/âmbar (R bem acima
            // do azul no destaque), nunca fundo claro
            int ar = Integer.parseInt(accent.substring(1, 3), 16);
            int ab = Integer.parseInt(accent.substring(5, 7), 16);
            check(ar >= 200 && ar > ab + 60,
                    name + " acento quente coral/âmbar: " + accent);
            check(luminance(bg) < 0.02, name + " fundo escuro: " + bg);
            check(contrast("#FFFFFF", bg) >= 10,
                    name + " texto branco legível no fundo");
            check(contrast("#FFFFFF", surface) >= 10,
                    name + " texto branco legível no cartão fosco");
            check(contrast(accent, bg) >= 4.5,
                    name + " acento coral/âmbar legível no fundo");
            check(contrast("#14181D", accent) >= 4.5,
                    name + " texto escuro legível sobre o acento");
        }

        // estampas novas: dimensão própria, mesclável na loja
        check(appearance.contains("BACKDROP_WARM_GLOW = 5"),
                "estampa brilho quente é a 5");
        check(appearance.contains("BACKDROP_EDITORIAL = 6"),
                "estampa editorial é a 6");
        check(appearance.contains("BACKDROP_GRID = 7"),
                "estampa grade modular é a 7");
        check(appearance.contains("BACKDROP_MAX = BACKDROP_GRID"),
                "teto da dimensão fundo acompanha as estampas novas");
        check(backdrop.contains("BACKDROP_WARM_GLOW"),
                "fundo desenha o brilho quente");
        check(backdrop.contains("BACKDROP_EDITORIAL"),
                "fundo desenha o editorial fosco");
        check(backdrop.contains("BACKDROP_GRID"),
                "fundo desenha a grade modular");
        check(store.contains("\"Brilho quente\"")
                && store.contains("\"Editorial fosco\"")
                && store.contains("\"Grade modular\""),
                "loja oferece as estampas novas na dimensão Fundo");
        check(store.contains("BACKDROP_WARM_GLOW")
                && store.contains("BACKDROP_EDITORIAL")
                && store.contains("BACKDROP_GRID"),
                "miniatura do preset mostra a estampa nova");
        // tema instalável/registro aceitam as estampas novas
        check(pack.contains("!in(backdrop, 0, 7)"),
                "tema instalável aceita fundo até 7");
        check(installed.contains("p.backdrop > 7"),
                "registro instalado aceita fundo até 7");

        // prévias ricas estilo mockup de celular (2026-12-23):
        // identificar o estilo só de olhar, antes de aplicar —
        // nunca o quadradinho abstrato antigo de 86dp
        check(store.contains("PRESET_GRID_COLUMNS = 2"),
                "temas prontos em grade de 2 colunas");
        check(store.contains("PRESET_PREVIEW_ASPECT = 1.52f"),
                "mockup de celular grande na prévia do tema");
        check(!store.contains("host.dp(86), host.dp(86)"),
                "sem miniatura abstrata antiga de 86dp");
        check(store.contains("Mockup de celular do tema pronto"),
                "prévia é mockup de celular");
        check(store.contains("drawEyeCover"),
                "capa com olho/desenho na prévia");
        check(store.contains("profileCoverFile()")
                && store.contains("profilePhotoFile()"),
                "capa e foto reais do perfil no mockup");
        check(store.contains("profileName") && store.contains("profileFocus"),
                "nome e foco no mockup");
        check(store.contains("Estudando agora"),
                "cartão de estudo no mockup");
        check(store.contains("navegação inferior"),
                "navegação inferior no mockup");
        check(store.contains("drawFrostedCard"),
                "cartões foscos do tema no mockup");
        check(store.contains("addInstalledPresets(host, box, refresh, images)"),
                "temas instalados com o mesmo mockup");
        check(store.contains("for (int i = 0; i < Appearance.PRESETS.length; i += PRESET_GRID_COLUMNS)"),
                "todos os temas prontos na grade com mockup");

        System.out.println("ThemePresetsTest: " + checks + " checagens ok");
    }
}
