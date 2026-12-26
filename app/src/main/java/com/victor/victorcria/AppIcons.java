package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.util.Locale;

/**
 * Ícones desenhados do app: nada de emoji padrão nos botões e, a pedido
 * do usuário (2026-12-19), SEM moldura/tile atrás do glifo em nenhum
 * lugar — o glifo é maior, limpo, e o estilo escolhido na loja vira
 * tratamento do próprio glifo (desenho distinto por estilo:
 * preenchido, vazado, traço fino/grosso, duplo tom, brilho
 * interno, pontilhado — sem halo nem sombra
 * escura em volta: limite visual em volta do desenho deixa o visual
 * amador). A cor se adapta à superfície real onde o ícone está
 * (botão selecionado claro, menu sobre desfoque, página branca),
 * não só ao fundo do tema, para nunca sumir. Tudo em Canvas.
 */
public final class AppIcons {
    public static final int IMAGE = 1, FOLDER = 2, BOARD = 3, BOOK = 4, PLAY = 5,
            PALETTE = 6, PROFILE = 7, IDEA = 8, HELP = 9, LINK = 10, SAVE = 11,
            CLOUD = 12, DOWNLOAD = 13, UPLOAD = 14, TRASH = 15, SEARCH = 16,
            CAMERA = 17, MUSIC = 18, CLOCK = 19, SHIELD = 20, EYE = 21, MENU = 22,
            CLOSE = 23, PLUS = 24, CHECK = 25, STAR = 26, GLOBE = 27, PIN = 28,
            FLASK = 29, WHEEL = 30, PENCIL = 31, GRID = 32, EXIT = 33, REFRESH = 34,
            WARNING = 35, SPARKLE = 36, TARGET = 37, SHIRT = 38, PAW = 39,
            BUILDING = 40, BOX = 41, PHONE = 42, SLIDERS = 43, CHART = 44,
            LAYERS = 45, HEART = 46, LOCK = 47, GEAR = 48, BACK = 49, UP = 50,
            DOWN = 51, SHARE = 52, FROG = 53, DUCK = 54, ADULT = 55, FACE = 56,
            BODY = 57, HAND = 58, BONE = 59, WOMAN = 60, MAN = 61, CALENDAR = 62,
            STOP = 63, DOTS = 64, EXPAND = 65, NOTE = 66, COLOR_DOT = 67,
            OPEN = 68, SORT = 69, PAUSE = 70, ANIME = 71, PREV = 72, NEXT = 73, CHEVRON = 74,
            THEME = 75, // loja de temas: pincel de aparência
            ROTATE_PHONE = 76, // rodar a prancheta p/ paisagem
            HOME = 77; // casinha: voltar a tela inicial

    private AppIcons() { }

    /** Remove emojis/símbolos de ícone do rótulo, deixando só o texto limpo. */
    public static String clean(String label) {
        if (label == null) return "";
        // '+' inicial vira ícone desenhado: não repetir no texto ("+ Nova..." / botão só "+")
        label = label.replaceFirst("^\\s*\\+\\s*", "");
        // só remove o token de ícone INICIAL (emoji do botão); símbolos no
        // meio do nome do usuário (★, ×, ✓) são preservados
        String t = label.trim();
        while (!t.isEmpty()) {
            int cp = t.codePointAt(0);
            if (!isIconToken(cp)) break;
            t = t.substring(Character.charCount(cp)).trim();
        }
        return t.replaceAll("\\s+", " ").trim();
    }

    /** True se o rótulo começa com emoji/símbolo que vira ícone desenhado. */
    public static boolean hasLeadingIcon(String label) {
        if (label == null) return false;
        String t = label.trim();
        if (t.isEmpty()) return false;
        int cp = t.codePointAt(0);
        return isIconToken(cp) || glyphFor(label) >= 0 && cp == '+';
    }

    private static boolean isIconToken(int cp) {
        if (cp >= 0x1F000) return true;               // emojis pictográficos
        if (cp == 0xFE0F || cp == 0x200D) return true; // seletor de variação / ZWJ
        switch (cp) {
            case 0x2630: case 0x2753: case 0x2754: case 0x2B07: case 0x2B06: case 0x2795: case 0x2715:
            case 0xFF0B: case 0x2713: case 0x2605: case 0x2606: case 0x26A0:
            case 0x2699: case 0x27F3: case 0x21BB: case 0x25A6: case 0x26F6:
            case 0x2316: case 0x2921: case 0x270E: case 0x22EE: case 0x25BE:
            case 0x23F8: case 0x25B6: case 0x266A: case 0x283F: case 0x2195:
            case 0x2194: case 0x2190: case 0x2192: case 0x2191: case 0x2193:
            case 0x2197: case 0x2039: case 0x203A: case 0x2601: case 0x270F:
            case 0x2764: case 0x2B1B: case 0x2B1C: case 0x26AA: case 0x26AB:
            case 0x25CF: case 0x25CB: case 0x2714: case 0x2718: case 0x00D7:
            case 0x23EE: case 0x23ED:
                return true;
            default:
                return false;
        }
    }

    /**
     * Qual ícone desenhado representa este rótulo (pelo emoji que ele tinha
     * ou pela ação escrita), ou -1 se não houver um claro.
     */
    public static int glyphFor(String label) {
        if (label == null) return -1;
        String l = label.toLowerCase(Locale.ROOT);
        // ações específicas antes do emoji genérico
        if (l.equals("início") || l.equals("inicio")
                || l.contains("tela inicial")) return HOME;
        if (l.contains("limpar cache")) return SPARKLE;
        if (l.contains("drive") || l.contains("nuvem")) return CLOUD;
        if (l.contains("exportar")) return UPLOAD;
        if (l.contains("importar") || l.contains("restaurar")) return DOWNLOAD;
        if (l.contains("atualiza")) return REFRESH;
        if (l.contains("loja de temas") || l.contains("aparência")
                || l.contains("aparencia")) return THEME;
        if (l.contains("paisagem") || l.contains("rodar prancheta")
                || l.contains("girar tela")) return ROTATE_PHONE;
        if (l.contains("prancheta")) return BOARD;
        if (l.contains("inspira")) return IDEA;
        if (l.contains("histórico de links") || l.contains("historico de links")) return LINK;
        if (l.contains("backup")) return SAVE;
        if (l.contains("xereka")) return FROG;
        if (l.contains("patôncio") || l.contains("patoncio")) return DUCK;
        int g = glyphForEmoji(label);
        if (g >= 0) return g;
        // pela ação escrita (botões sem emoji)
        if (l.contains("excluir") || l.contains("apagar") || l.contains("lixeira")
                || l.contains("remover") || l.contains("esvaziar")) return TRASH;
        if (l.contains("editar") || l.contains("renomear") || l.contains("notas")) return PENCIL;
        if (l.contains("buscar") || l.contains("pesquisar") || l.contains("procurar")) return SEARCH;
        if (l.contains("baixar") || l.contains("download")) return DOWNLOAD;
        if (l.contains("compartilhar")) return SHARE;
        if (l.contains("favorit")) return STAR;
        if (l.contains("configura")) return GEAR;
        if (l.contains("fotografar") || l.contains("câmera") || l.contains("camera")) return CAMERA;
        if (l.contains("pasta")) return FOLDER;
        if (l.contains("livro") || l.contains("pdf")) return BOOK;
        if (l.contains("aula") || l.contains("vídeo") || l.contains("video")
                || l.contains("youtube")) return PLAY;
        if (l.contains("paleta")) return PALETTE;
        if (l.contains("mesclar") || l.contains("mistura")) return FLASK;
        if (l.contains("perfil") || l.contains("conta")) return PROFILE;
        if (l.contains("ajuda") || l.contains("como usar")) return HELP;
        if (l.contains("ícones") || l.contains("icones")) return GRID;
        if (l.contains("fonte")) return NOTE;
        if (l.contains("transição") || l.contains("transicao")) return REFRESH;
        if (l.contains("próxima página") || l.contains("proxima pagina")) return NEXT;
        if (l.contains("português") || l.contains("portugues")) return GLOBE;
        if (l.contains("imagem") || l.contains("imagens")
                || l.contains("foto")) return IMAGE;
        if (l.contains("salvar") || l.contains("guardar")) return CHECK;
        if (l.contains("fechar") || l.contains("cancelar")) return CLOSE;
        if (l.contains("voltar")) return BACK;
        if (l.startsWith("nova") || l.startsWith("novo") || l.contains("adicionar")
                || l.contains("criar") || l.startsWith("+")) return PLUS;
        if (l.contains("sair")) return EXIT;
        if (l.contains("abrir")) return OPEN;
        return -1;
    }

    private static int glyphForEmoji(String label) {
        for (int i = 0; i < label.length(); ) {
            int cp = label.codePointAt(i);
            i += Character.charCount(cp);
            int g = glyphForCodePoint(cp);
            if (g >= 0) return g;
        }
        return -1;
    }

    private static int glyphForCodePoint(int cp) {
        switch (cp) {
            case 0x1F5BC: case 0x1F5BC & 0xFFFF: return IMAGE;      // 🖼
            case 0x1F4C1: case 0x1F5C2: return FOLDER;              // 📁 🗂
            case 0x1F4DA: case 0x1F4D6: case 0x1F4D5: return BOOK; // 📚 📖
            case 0x1F393: case 0x1F3AC: return PLAY;                // 🎓 🎬
            case 0x1F3A8: return PALETTE;                           // 🎨
            case 0x1F6CD: return THEME;                             // 🛍 loja de temas
            case 0x1F464: case 0x1F465: return PROFILE;             // 👤
            case 0x1F4A1: return IDEA;                              // 💡
            case 0x2753: case 0x2754: return HELP;                  // ❓
            case 0x1F517: return LINK;                              // 🔗
            case 0x1F4BE: return SAVE;                              // 💾
            case 0x2601: case 0x1F5A5: return CLOUD;                // ☁
            case 0x2B07: case 0x1F4E5: return DOWNLOAD;             // ⬇ 📥
            case 0x2B06: case 0x1F4E4: return UPLOAD;               // ⬆
            case 0x1F5D1: return TRASH;                             // 🗑
            case 0x1F50D: case 0x1F50E: return SEARCH;              // 🔍
            case 0x1F4F7: case 0x1F4F8: return CAMERA;              // 📷
            case 0x1F3B5: case 0x1F3B6: case 0x266A: return MUSIC;  // 🎵 ♪
            case 0x1F550: case 0x1F551: case 0x23F0: return CLOCK;  // 🕐
            case 0x1F6E1: return SHIELD;                            // 🛡
            case 0x1F441: return EYE;                               // 👁
            case 0x2630: return MENU;                               // ☰
            case 0x2715: case 0x2718: return CLOSE;                 // ✕
            case 0x2795: case 0xFF0B: return PLUS;                  // ➕ ＋
            case 0x2713: case 0x2714: case 0x2705: return CHECK;    // ✓
            case 0x2605: case 0x2606: case 0x2B50: return STAR;     // ★
            case 0x1F310: case 0x1F30D: return GLOBE;               // 🌐
            case 0x1F4CC: return PIN;                               // 📌
            case 0x1F9EA: return FLASK;                             // 🧪
            case 0x1F3A1: case 0x1F308: return WHEEL;               // 🎡 🌈
            case 0x270F: case 0x270E: return PENCIL;                // ✏ ✎
            case 0x25A6: case 0x1F532: return GRID;                 // ▦
            case 0x1F6AA: return EXIT;                              // 🚪
            case 0x1F503: return ROTATE_PHONE;                     // 🔃 rodar tela
            case 0x1F3E0: case 0x2302: return HOME;                // 🏠 ⌂ casinha
            case 0x1F504: case 0x27F3: case 0x21BB: return REFRESH; // 🔄 ⟳
            case 0x26A0: return WARNING;                            // ⚠
            case 0x1F9F9: case 0x2728: return SPARKLE;              // 🧹 ✨
            case 0x1F3AF: return TARGET;                            // 🎯
            case 0x1F457: case 0x1F455: return SHIRT;               // 👗 👕
            case 0x1F43E: return PAW;                               // 🐾
            case 0x1F3DB: case 0x1F3D9: return BUILDING;            // 🏛 🏙
            case 0x1F4E6: return BOX;                               // 📦
            case 0x1F4F1: return PHONE;                             // 📱
            case 0x1F39B: return SLIDERS;                           // 🎛
            case 0x1F4CA: case 0x1F522: return CHART;               // 📊 🔢
            case 0x1F4DA & 0xFFFF: return BOOK;
            case 0x2764: return HEART;                              // ❤
            case 0x1F512: return LOCK;                              // 🔒
            case 0x2699: return GEAR;                               // ⚙
            case 0x2039: case 0x2190: return BACK;                  // ‹ ←
            case 0x2191: return UP;                                 // ↑
            case 0x2193: return DOWN;                               // ↓
            case 0x2197: return OPEN;                               // ↗
            case 0x2195: case 0x2194: return SORT;                  // ↕ ↔
            case 0x1F438: return FROG;                              // 🐸
            case 0x1F986: return DUCK;                              // 🦆
            case 0x1F51E: return ADULT;                             // 🔞
            case 0x1F642: case 0x1F600: return FACE;                // 🙂
            case 0x1F9CD: return BODY;                              // 🧍
            case 0x270B: return HAND;                               // ✋
            case 0x1F9B4: return BONE;                              // 🦴
            case 0x1F469: return WOMAN;                             // 👩
            case 0x1F468: return MAN;                               // 👨
            case 0x1F4C5: return CALENDAR;                          // 📅
            case 0x1F6AB: return STOP;                              // 🚫
            case 0x22EE: case 0x283F: return DOTS;                  // ⋮ ⠿
            case 0x26F6: case 0x2921: case 0x2316: return EXPAND;   // ⛶ ⤡ ⌖
            case 0x23F8: return PAUSE;                              // ⏸
            case 0x23EE: return PREV;                               // ⏮
            case 0x23ED: return NEXT;                               // ⏭
            case 0x25BE: return CHEVRON;                            // ▾
            case 0x25B6: return PLAY;                               // ▶
            case 0x1F38C: return ANIME;                             // 🎌
            case 0x1F338: case 0x1F30A: case 0x1F33F: case 0x1F351:
            case 0x1F4A0: case 0x1FAB1: case 0x2744: case 0x1F7E3:
            case 0x1F535: case 0x1F7E2: case 0x1F7E0: case 0x1F534:
            case 0x26AA: case 0x26AB: case 0x1F7E1: case 0x1F7E4:
            case 0x1FA75: case 0x1FA76: case 0x2B1B: case 0x2B1C:
                return COLOR_DOT;                                   // temas: bolinha de cor
            default: return -1;
        }
    }

    /** Cor do quadrado de cada ícone (saturada, estilo ícone de app). */
    public static int colorFor(int glyph) {
        return ColorUtil.vivid(baseColorFor(glyph),
                VisualTuning.iconVividFactor(),
                VisualTuning.iconVividFloor());
    }

    private static int baseColorFor(int glyph) {
        switch (glyph) {
            case IMAGE: return 0xFF00A8A8;
            case FOLDER: return 0xFFFFB300;
            case BOARD: return 0xFF7C4DFF;
            case BOOK: return 0xFFFF7043;
            case PLAY: return 0xFFE53935;
            case PALETTE: return 0xFFEC407A;
            case THEME: return 0xFF8E24AA;
            case ROTATE_PHONE: return 0xFF00897B;
            case HOME: return 0xFFEF6C00;
            case PROFILE: return 0xFF1E88E5;
            case IDEA: return 0xFFFFB300;
            case HELP: return 0xFF26A69A;
            case LINK: return 0xFF5E35B1;
            case SAVE: return 0xFF3949AB;
            case CLOUD: return 0xFF29B6F6;
            case DOWNLOAD: return 0xFF00ACC1;
            case UPLOAD: return 0xFF00897B;
            case TRASH: return 0xFFE53935;
            case SEARCH: return 0xFF546E7A;
            case CAMERA: return 0xFF37474F;
            case MUSIC: return 0xFFE53935;
            case CLOCK: return 0xFF263238;
            case SHIELD: return 0xFF00A651;
            case EYE: return 0xFF5E35B1;
            case MENU: return 0xFF37474F;
            case CLOSE: return 0xFF546E7A;
            case PLUS: case CHECK: return 0xFF00A651;
            case STAR: return 0xFFFFB300;
            case GLOBE: return 0xFF1E88E5;
            case PIN: return 0xFFE60023;
            case FLASK: return 0xFF8E24AA;
            case WHEEL: return 0xFFEC407A;
            case PENCIL: return 0xFFFB8C00;
            case GRID: return 0xFF5E35B1;
            case EXIT: return 0xFFE53935;
            case REFRESH: return 0xFF00897B;
            case WARNING: return 0xFFFFB300;
            case SPARKLE: return 0xFF00ACC1;
            case TARGET: return 0xFFE53935;
            case SHIRT: return 0xFFEC407A;
            case PAW: return 0xFF8D6E63;
            case BUILDING: return 0xFF546E7A;
            case BOX: return 0xFFA1887F;
            case PHONE: return 0xFF37474F;
            case SLIDERS: return 0xFF5E35B1;
            case CHART: return 0xFF26A69A;
            case LAYERS: return 0xFF7C4DFF;
            case HEART: return 0xFFE53935;
            case LOCK: case GEAR: return 0xFF546E7A;
            case BACK: case UP: case DOWN: case SORT: case DOTS: return 0xFF546E7A;
            case SHARE: return 0xFF1E88E5;
            case FROG: return 0xFF43A047;
            case DUCK: return 0xFFFDD835;
            case ADULT: return 0xFF212121;
            case FACE: return 0xFFFFB300;
            case BODY: return 0xFF26A69A;
            case HAND: return 0xFFFFA726;
            case BONE: return 0xFF90A4AE;
            case WOMAN: return 0xFFEC407A;
            case MAN: return 0xFF1E88E5;
            case CALENDAR: return 0xFFFFFFFF;
            case STOP: return 0xFFFFFFFF;
            case EXPAND: return 0xFF5E35B1;
            case PAUSE: case PREV: case NEXT: case CHEVRON: return 0xFF37474F;
            case ANIME: return 0xFFE53935;
            default: return 0xFF546E7A;
        }
    }

    /** Cor viva do ícone do rótulo (glow do botão nos estilos
     *  novos), ou 0 sem glifo conhecido. */
    public static int colorForLabel(String label) {
        int g = glyphFor(label);
        return g < 0 ? 0 : colorFor(g);
    }

    /** Ícone pronto para o rótulo, no tamanho pedido (px), ou null. */
    public static Drawable forLabel(String label, int sizePx) {
        return forLabel(label, sizePx, 0);
    }

    /** Idem, adaptando a cor do glifo ao fundo real da superfície
     *  onde ele vai ficar (0 = fundo efetivo da tela). Sem isso o
     *  glifo monocromático branco sumia em botão selecionado claro
     *  e sobre página branca/estampa clara. */
    public static Drawable forLabel(String label, int sizePx, int bg) {
        int g = glyphFor(label);
        if (g < 0) return null;
        // pacote de ícones aplicado ("+ ícones") manda no glifo que
        // ele traz, em abas/menus/submenus/diálogos (tudo passa por
        // aqui), combinando com qualquer tema; sem pacote aplicado
        // (ou sem o glifo nele), vale o pré-instalado gerado do
        // modo (claro Suave, escuro/AMOLED Neon); só sem ele cai
        // para o desenhado abaixo — nunca ícone invisível
        // pacote manda em TODOS os estilos de botão: adicionar
        // um estilo de botão nunca homogeneiza nem apaga os
        // estilos de ícone (regressão 3.48.9 corrigida a pedido
        // do Victor 2026-12-26 — os ícones ficaram todos iguais,
        // mínimos, com partículas). O desenho do pacote vai
        // direto sobre o botão, sem segunda forma atrás.
        Drawable pack = InstalledIconPacks.drawableForGlyph(g, sizePx, bg);
        if (pack != null) return pack;
        int color = colorFor(g);
        if (g == COLOR_DOT) color = dotColor(label);
        IconDrawable d = new IconDrawable(g, color, bg);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    public static Drawable forGlyph(int glyph, int sizePx) {
        return forGlyph(glyph, sizePx, 0);
    }

    public static Drawable forGlyph(int glyph, int sizePx, int bg) {
        // idem forLabel: pacote em todos os estilos de botão
        Drawable pack = InstalledIconPacks.drawableForGlyph(glyph, sizePx, bg);
        if (pack != null) return pack;
        IconDrawable d = new IconDrawable(glyph, colorFor(glyph), bg);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    /** Desenho em Canvas de reserva: composições artísticas
     *  Suave/Neon por modo, só quando o pré-instalado gerado
     *  (GeneratedIconSets) não entrega o glifo. Pacote aplicado
     *  continua mandando quando ativo. */
    static void drawBuiltIn(Canvas canvas, int glyph, int sizePx) {
        drawBuiltIn(canvas, glyph, sizePx, 255);
    }

    static void drawBuiltIn(Canvas canvas, int glyph, int sizePx,
                            int alpha) {
        drawBuiltIn(canvas, glyph, sizePx, alpha, effectiveBg());
    }

    /** Embutido adaptado ao fundo real da superfície (sem
     *  moldura/halo): o glifo não some em superfície clara,
     *  escura ou de acento. Linguagem de vidro colorido:
     *  faixas translucidas de cores analogas mesclando, vazados
     *  e brilho suave (textura reflexiva, como a referencia
     *  que ele mandou) — nunca silhueta dura de cor chapada. */
    static void drawBuiltIn(Canvas canvas, int glyph, int sizePx,
                            int alpha, int surfaceBg) {
        int set = GeneratedIconSets.setForMode(
                Appearance.themeSource, Appearance.uiMode, Ui.LIGHT)
                == GeneratedIconSets.SUAVE
                ? ArtisticIconSets.SOFT
                : ArtisticIconSets.CORE_NEON;
        ArtisticGlyphs.drawOnSurface(canvas, glyph, set,
                sizePx, alpha, surfaceBg);
    }

    /** Fundo efetivo da tela quando a superfície não é
     *  conhecida: base neutra do modo, sem tinta do acento. */
    static int effectiveBg() {
        return Ui.BG;
    }

    /** Ícone adaptativo: ajusta a cor do desenho até contraste
     *  legível sobre o fundo real da UI ativa (função central
     *  UiPalette, a mesma do texto). */
    static int ensureContrast(int color, int bg) {
        return UiPalette.adjustToContrast(color,
                bg == 0 ? Ui.SURFACE_ALT : bg, 3.0f);
    }

    private static int dotColor(String label) {
        for (int i = 0; i < label.length(); ) {
            int cp = label.codePointAt(i);
            i += Character.charCount(cp);
            switch (cp) {
                case 0x26AB: case 0x2B1B: return 0xFF212121;
                case 0x1F7E3: case 0x1F4A0: case 0x1FAB1: return 0xFF8E24AA;
                case 0x1F535: case 0x1FA75: return 0xFF1E88E5;
                case 0x1F7E2: case 0x1F33F: return 0xFF43A047;
                case 0x1F7E0: case 0x1F351: return 0xFFFB8C00;
                case 0x1F534: return 0xFFE53935;
                case 0x26AA: case 0x2B1C: case 0x2744: return 0xFFECEFF1;
                case 0x1F338: return 0xFFF48FB1;
                case 0x1F7E1: return 0xFFFFCA28;
                case 0x1F7E4: return 0xFF8D6E63;
                case 0x1FA76: return 0xFF90A4AE;
                case 0x1F30A: return 0xFF29B6F6;
                default: break;
            }
        }
        return 0xFF546E7A;
    }

    /** Glifo solto, sem moldura: desenho unico embutido em
     *  vidro colorido (drawBuiltIn), cor adaptada ao fundo real
     *  da superficie. Vale em abas, menus, submenus e dialogos. */
    static final class IconDrawable extends Drawable {
        private final int glyph;
        private final int color;
        private final int bg; // fundo real da superfície (0 = tela)
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int alpha = 255;

        IconDrawable(int glyph, int color, int bg) {
            this.glyph = glyph;
            this.color = color;
            this.bg = bg;
        }

        private int surface() { return bg != 0 ? bg : effectiveBg(); }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            if (s <= 0) return;
            float x = b.left + (b.width() - s) / 2f;
            float y = b.top + (b.height() - s) / 2f;
            if (glyph == COLOR_DOT) { drawDot(canvas, x, y, s); return; }
            // reserva em Canvas (gerado do modo vem antes)
            int saveBuiltIn = canvas.save();
            canvas.translate(x, y);
            drawBuiltIn(canvas, glyph, Math.round(s), alpha, surface());
            canvas.restoreToCount(saveBuiltIn);
        }

        /** Bolinha de cor solta no único desenho embutido: cheia,
         *  com brilho pequeno, sem tile atrás. */
        private void drawDot(Canvas canvas, float x, float y, float s) {
            float cx = x + s * 0.5f, cy = y + s * 0.5f;
            paint.setXfermode(null);
            paint.setShader(null);
            paint.setPathEffect(null);
            paint.clearShadowLayer();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ensureContrast(color, surface()));
            paint.setAlpha(alpha);
            canvas.drawCircle(cx, cy, s * 0.30f, paint);
            paint.setColor(ColorUtil.withAlpha(0xFFFFFFFF,
                    (0x66 * Math.max(0, Math.min(255, alpha)) + 127) / 255));
            canvas.drawCircle(cx - s * 0.10f, cy - s * 0.10f,
                    s * 0.09f, paint);
        }

        @Override public void setAlpha(int a) { this.alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicWidth() { return getBounds().width(); }
        @Override public int getIntrinsicHeight() { return getBounds().height(); }
    }
}
