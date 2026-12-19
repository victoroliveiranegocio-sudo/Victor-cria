package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

/**
 * Aparência personalizável (loja interna de temas): dimensões
 * independentes e mescláveis — forma dos botões/cartões, estilo de
 * ícones, fonte, forma das pastas e transição de telas — além de
 * temas prontos (presets) que combinam tudo de uma vez.
 *
 * Persistido em SharedPreferences própria ("victorcria_aparencia").
 * Padrão de todas as dimensões = visual atual do app: ao atualizar,
 * nada muda até o usuário escolher outra coisa na loja.
 *
 * Só forma/estilo muda: tamanhos e posições dos componentes são os
 * mesmos em qualquer combinação (sem deslocamento/corte/sobreposição).
 */
final class Appearance {
    private Appearance() { }

    // forma dos botões/cartões
    static final int SHAPE_CURRENT = 0;   // arredondado generoso (atual)
    static final int SHAPE_SQUARE = 1;    // quadrado, canto mínimo
    static final int SHAPE_SOFT = 2;      // arredondado suave/pequeno
    static final int SHAPE_PILL = 3;      // redondo / pílula

    // estilo de ícones
    static final int ICON_CURRENT = 0;    // quadrado arredondado colorido (atual)
    static final int ICON_CIRCLE = 1;     // círculo colorido
    static final int ICON_SQUARE = 2;     // quadrado colorido
    static final int ICON_LINE = 3;       // linha fina, sem fundo
    static final int ICON_MONO = 4;       // monocromático (cor do tema)

    // fonte (famílias do sistema Android; sem download externo)
    static final int FONT_SYSTEM = 0;     // sans do sistema (atual)
    static final int FONT_SERIF = 1;
    static final int FONT_MONO = 2;
    static final int FONT_CASUAL = 3;
    static final int FONT_CURSIVE = 4;
    static final int FONT_CONDENSED = 5;

    // forma das pastas
    static final int FOLDER_CURRENT = 0;  // quadrada de cantos arredondados (atual)
    static final int FOLDER_SQUARE = 1;
    static final int FOLDER_ROUND = 2;
    static final int FOLDER_PANORAMA = 3; // larga, fotos internas em faixa

    // transição de telas
    static final int TRANS_CURRENT = 0;   // deslize + fade (atual)
    static final int TRANS_FADE = 1;
    static final int TRANS_SLIDE = 2;
    static final int TRANS_ZOOM = 3;
    static final int TRANS_NONE = 4;

    static int shape = SHAPE_CURRENT;
    static int iconStyle = ICON_CURRENT;
    static int font = FONT_SYSTEM;
    static int folder = FOLDER_CURRENT;
    static int transition = TRANS_CURRENT;
    static int preset = 0; // índice do último preset aplicado (-1 = mescla manual)
    private static boolean loaded = false;

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("victorcria_aparencia", Context.MODE_PRIVATE);
    }

    static void load(Context ctx) {
        if (loaded) return;
        loaded = true;
        try {
            SharedPreferences p = prefs(ctx);
            shape = clamp(p.getInt("shape", SHAPE_CURRENT), 0, 3);
            iconStyle = clamp(p.getInt("icon", ICON_CURRENT), 0, 4);
            font = clamp(p.getInt("font", FONT_SYSTEM), 0, 5);
            folder = clamp(p.getInt("folder", FOLDER_CURRENT), 0, 3);
            transition = clamp(p.getInt("transition", TRANS_CURRENT), 0, 4);
            preset = p.getInt("preset", 0);
        } catch (Exception ignored) {
            // preferência corrompida: mantém o visual atual, não trava
        }
    }

    static void save(Context ctx) {
        try {
            prefs(ctx).edit()
                    .putInt("shape", shape)
                    .putInt("icon", iconStyle)
                    .putInt("font", font)
                    .putInt("folder", folder)
                    .putInt("transition", transition)
                    .putInt("preset", preset)
                    .apply();
        } catch (Exception ignored) { }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Raio de canto (dp) para uma superfície que hoje usa baseDp. */
    static int radiusFor(int baseDp) {
        if (baseDp <= 0) return 0;
        switch (shape) {
            case SHAPE_SQUARE:
                return Math.min(4, baseDp);
            case SHAPE_SOFT:
                return Math.max(4, Math.min(14, baseDp * 2 / 3));
            case SHAPE_PILL:
                return 999; // GradientDrawable limita ao menor lado: pílula/círculo
            default: // atual: cantos contínuos generosos
                return Math.min(30, baseDp + (baseDp >= 14 ? 6 : 3));
        }
    }

    /** Raio de canto das capas de pasta. */
    static int folderRadiusDp() {
        switch (folder) {
            case FOLDER_SQUARE: return 4;
            case FOLDER_ROUND: return 36;
            case FOLDER_PANORAMA: return 20;
            default: return 18;
        }
    }

    static boolean folderPanorama() {
        return folder == FOLDER_PANORAMA;
    }

    /** Fonte dos textos principais conforme a dimensão escolhida. */
    static Typeface typeface(boolean bold) {
        int style = bold ? Typeface.BOLD : Typeface.NORMAL;
        switch (font) {
            case FONT_SERIF:
                return Typeface.create(Typeface.SERIF, style);
            case FONT_MONO:
                return Typeface.create(Typeface.MONOSPACE, style);
            case FONT_CASUAL:
                return Typeface.create("casual", style);
            case FONT_CURSIVE:
                return Typeface.create("cursive", style);
            case FONT_CONDENSED:
                return Typeface.create("sans-serif-condensed", style);
            default:
                return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        }
    }

    // ---- temas prontos (presets) ------------------------------------
    // Inspirados em linguagens visuais conhecidas, sem copiar marca,
    // logo ou ícones proprietários: só combinações de forma, ícone,
    // fonte, pasta, transição e paleta sutil próprias do app.
    static final class Preset {
        final String name;
        final String desc;
        final int shape, icon, font, folder, transition;
        final String bg, surface, accent;

        Preset(String name, String desc, int shape, int icon, int font,
               int folder, int transition, String bg, String surface, String accent) {
            this.name = name; this.desc = desc;
            this.shape = shape; this.icon = icon; this.font = font;
            this.folder = folder; this.transition = transition;
            this.bg = bg; this.surface = surface; this.accent = accent;
        }
    }

    static final Preset[] PRESETS = {
        new Preset("Vidro atual", "O visual de hoje: cantos generosos, vidro fosco e ícones coloridos.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_SYSTEM, FOLDER_CURRENT, TRANS_CURRENT,
                "#000000", "#161616", "#FFFFFF"),
        new Preset("Clássico brilhante", "Inspirado nos sistemas móveis antigos: ícones com brilho, pastas quadradas e fonte serifada nos títulos.",
                SHAPE_SOFT, ICON_SQUARE, FONT_SERIF, FOLDER_SQUARE, TRANS_SLIDE,
                "#101820", "#1E2A36", "#4FC3F7"),
        new Preset("Redondo suave", "Inspirado em interfaces topo de linha asiáticas: tudo redondo, ícones em círculo e pastas panorâmicas.",
                SHAPE_PILL, ICON_CIRCLE, FONT_SYSTEM, FOLDER_PANORAMA, TRANS_ZOOM,
                "#0B0F14", "#18222E", "#FF7A1A"),
        new Preset("Cartões grandes", "Inspirado em interfaces de cartões amplos: cantos bem redondos, ícones de linha e pastas redondas.",
                SHAPE_CURRENT, ICON_LINE, FONT_CONDENSED, FOLDER_ROUND, TRANS_FADE,
                "#0E1116", "#1B212B", "#3D8BFD"),
        new Preset("Janela translúcida", "Inspirado em sistemas de janela recentes: cantos suaves, ícones monocromáticos e transição em zoom.",
                SHAPE_SOFT, ICON_MONO, FONT_SYSTEM, FOLDER_CURRENT, TRANS_ZOOM,
                "#0A1018", "#16202E", "#4CC2FF"),
        new Preset("Papel e tinta", "Claro e editorial: fonte serifada, ícones de linha, pastas quadradas e fade calmo.",
                SHAPE_SQUARE, ICON_LINE, FONT_SERIF, FOLDER_SQUARE, TRANS_FADE,
                "#F5F1E8", "#FFFFFF", "#5D4037"),
        new Preset("Neon noturno", "Escuro com destaque vivo: pílulas, ícones coloridos e pastas panorâmicas.",
                SHAPE_PILL, ICON_CURRENT, FONT_CONDENSED, FOLDER_PANORAMA, TRANS_SLIDE,
                "#0D0218", "#1E0A36", "#E040FB"),
        new Preset("Mínimo mono", "Só o essencial: fonte monoespaçada, ícones monocromáticos, quadrado e sem animação.",
                SHAPE_SQUARE, ICON_MONO, FONT_MONO, FOLDER_SQUARE, TRANS_NONE,
                "#0A0A0A", "#1A1A1A", "#B0BEC5"),
    };

    /** Aplica um preset inteiro (dimensões + paleta). A paleta passa
     *  pelo saveTheme normal do app (desliga foto de tema, como já
     *  acontece ao escolher uma cor pronta). */
    static void applyPreset(MainActivity host, int index) {
        if (index < 0 || index >= PRESETS.length) return;
        Preset p = PRESETS[index];
        shape = p.shape;
        iconStyle = p.icon;
        font = p.font;
        folder = p.folder;
        transition = p.transition;
        preset = index;
        save(host);
        host.saveTheme(p.bg, p.surface, p.accent);
    }

    /** Mescla manual de uma dimensão: o preset deixa de ser "o tema"
     *  e vira combinação do usuário. */
    static void setDimension(MainActivity host, int which, int value) {
        switch (which) {
            case 0: shape = clamp(value, 0, 3); break;
            case 1: iconStyle = clamp(value, 0, 4); break;
            case 2: font = clamp(value, 0, 5); break;
            case 3: folder = clamp(value, 0, 3); break;
            case 4: transition = clamp(value, 0, 4); break;
            default: return;
        }
        preset = -1;
        save(host);
    }

    static int dimensionValue(int which) {
        switch (which) {
            case 0: return shape;
            case 1: return iconStyle;
            case 2: return font;
            case 3: return folder;
            default: return transition;
        }
    }
}
