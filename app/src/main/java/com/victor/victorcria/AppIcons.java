package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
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
        if (l.contains("imagem") || l.contains("foto")) return IMAGE;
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
                VisualTuning.iconSaturationFactor(
                        Appearance.saturationPercent),
                VisualTuning.iconSaturationFloor(
                        Appearance.saturationPercent));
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
        // pacote de ícones instalado ("+ ícones") manda no glifo que
        // ele traz, em abas/menus/submenus/diálogos (tudo passa por
        // aqui), combinando com qualquer tema; sem o glifo no pacote,
        // cai para o desenhado abaixo — nunca ícone invisível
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
        Drawable pack = InstalledIconPacks.drawableForGlyph(glyph, sizePx, bg);
        if (pack != null) return pack;
        IconDrawable d = new IconDrawable(glyph, colorFor(glyph), bg);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    /** Único estilo embutido pré-instalado: desenho próprio por
     *  função (composições artísticas), sem os 14 estilos padrão
     *  repetidos. Pacote instalado continua mandando quando ativo. */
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
        ArtisticGlyphs.drawOnSurface(canvas, glyph,
                ArtisticIconSets.GLASS, sizePx, alpha, surfaceBg);
    }

    /** Fundo efetivo da tela quando a superfície não é conhecida:
     *  tema + estampa procedural (mesma conta do texto adaptativo). */
    static int effectiveBg() {
        return Appearance.backdrop != Appearance.BACKDROP_CURRENT
                ? ColorUtil.blend(Ui.BG, Ui.ACCENT, 0.30f) : Ui.BG;
    }

    /** Garante contraste do glifo com o fundo real: aproxima a cor
     *  do preto ou do branco (o lado oposto ao fundo) até a
     *  luminância separar de verdade, mantendo o matiz o quanto der. */
    static int ensureContrast(int color, int bg) {
        // razão de contraste de verdade contra o fundo real atrás do
        // glifo: diferença de luminância simples deixava roxo sobre
        // verde e rosa sobre laranja ilegíveis no menu desfocado
        return ColorUtil.readableColor(color, bg, 4.2f);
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

    /** Glifo solto, sem moldura: o estilo da loja muda o DESENHO
     *  do próprio glifo (preenchido, vazado, traço fino/grosso,
     *  duplo tom, brilho interno, pontilhado), nunca uma caixinha
     *  atrás. O mesmo desenho vale em abas, menus, submenus e
     *  diálogos, com a cor adaptada ao fundo real da superfície. */
    static final class IconDrawable extends Drawable {
        private final int glyph;
        private final int color;
        private final int bg; // fundo real da superfície (0 = tela)
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int alpha = 255;
        private int style = Appearance.ICON_CURRENT;
        private int pass = 0; // contorno tingido: 0 = tinge, 1 = contorna

        IconDrawable(int glyph, int color, int bg) {
            this.glyph = glyph;
            this.color = color;
            this.bg = bg;
        }

        private int surface() { return bg != 0 ? bg : effectiveBg(); }
        private boolean darkBg() {
            return ColorUtil.luminance(surface()) <= 0.45f;
        }
        private boolean outlineStyle() {
            return style == Appearance.ICON_LINE
                    || style == Appearance.ICON_MONO_BLACK
                    || style == Appearance.ICON_OUTLINE
                    || style == Appearance.ICON_DOTS
                    || (style == Appearance.ICON_TINTED && pass == 1);
        }
        private boolean duotoneStyle() {
            return style == Appearance.ICON_CIRCLE
                    || style == Appearance.ICON_FROSTED
                    || style == Appearance.ICON_MATTE;
        }
        private boolean textGlyph() {
            return glyph == HELP || glyph == ADULT || glyph == CALENDAR;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            if (s <= 0) return;
            float x = b.left + (b.width() - s) / 2f;
            float y = b.top + (b.height() - s) / 2f;
            style = Appearance.ICON_CURRENT;
            if (glyph == COLOR_DOT) { drawDot(canvas, x, y, s); return; }
            // um só estilo embutido bem desenhado por função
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
                    ThemeBackdrop.multiplyAlpha(0x66, alpha)));
            canvas.drawCircle(cx - s * 0.10f, cy - s * 0.10f,
                    s * 0.09f, paint);
        }

        /** Brilho/luz DENTRO do glifo (vidro, pastel, petróleo,
         *  fosco): gradiente + reflexo recortados pelo alfa do
         *  desenho (SRC_IN) — nada vaza para fora do glifo, então
         *  não vira moldura, halo nem mancha atrás. */
        private void innerLight(Canvas c) {
            if (style == Appearance.ICON_CIRCLE) {
                // duplo tom até em glifo simples (play, estrela): o
                // segundo tom sombreia a metade de baixo, por dentro
                paint.setStyle(Paint.Style.FILL);
                paint.setPathEffect(null);
                paint.clearShadowLayer();
                paint.setXfermode(new PorterDuffXfermode(
                        PorterDuff.Mode.SRC_IN));
                paint.setShader(new LinearGradient(0, 30, 0, 84,
                        new int[]{0x00000000,
                                ColorUtil.withAlpha(
                                        secondaryColor(glyphColor()), 115)},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP));
                paint.setColor(Color.WHITE);
                paint.setAlpha(alpha);
                c.drawRect(0, 0, 100, 100, paint);
                paint.setShader(null);
                paint.setXfermode(null);
                return;
            }
            int top, mid, bottom, reflex;
            switch (style) {
                case Appearance.ICON_GLASS_DARK:
                    top = 0x96FFFFFF; mid = 0x1EFFFFFF;
                    bottom = 0x40000000; reflex = 0x66FFFFFF; break;
                case Appearance.ICON_PASTEL:
                    top = 0x59FFFFFF; mid = 0x14FFFFFF;
                    bottom = 0x1A000000; reflex = 0; break;
                case Appearance.ICON_PETROLEO:
                    top = 0x47FFFFFF; mid = 0x0FFFFFFF;
                    bottom = 0x4D00262E; reflex = 0x38FFFFFF; break;
                case Appearance.ICON_MATTE:
                    top = 0x4DFFFFFF; mid = 0x26FFFFFF;
                    bottom = 0x0DFFFFFF; reflex = 0; break;
                default:
                    return;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setPathEffect(null);
            paint.clearShadowLayer();
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            paint.setShader(new LinearGradient(0, 16, 0, 84,
                    new int[]{top, mid, bottom},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            paint.setColor(Color.WHITE);
            paint.setAlpha(alpha);
            c.drawRect(0, 0, 100, 100, paint);
            if (reflex != 0) { // reflexo de vidro no canto superior
                paint.setShader(null);
                paint.setColor(reflex);
                paint.setAlpha(alpha);
                int save = c.save();
                c.rotate(-18f, 40f, 34f);
                c.drawOval(new RectF(24, 24, 58, 43), paint);
                c.restoreToCount(save);
            }
            paint.setShader(null);
            paint.setXfermode(null);
        }

        /** Cor principal do glifo conforme o estilo, adaptativa ao
         *  fundo REAL da superfície onde o ícone está (não só ao
         *  fundo do tema): mono/vidro/fosco viram tom de contraste
         *  desse fundo, e os coloridos são clareados/escurecidos
         *  até contrastar com ele. */
        private int glyphColor() {
            int surface = surface();
            boolean dark = darkBg();
            int contrast = ColorUtil.contrastText(surface);
            switch (style) {
                case Appearance.ICON_MONO:
                    return ensureContrast(
                            ColorUtil.blend(contrast, color, 0.28f), surface);
                case Appearance.ICON_MONO_BLACK:
                    return contrast;
                case Appearance.ICON_GLASS_DARK:
                    return ensureContrast(
                            ColorUtil.blend(color, contrast, 0.38f), surface);
                case Appearance.ICON_MATTE:
                    return ensureContrast(
                            ColorUtil.blend(color, contrast, 0.45f), surface);
                case Appearance.ICON_PASTEL:
                    return ensureContrast(dark ? lighten(color, 0.38f)
                            : ColorUtil.blend(color, 0xFF000000, 0.18f),
                            surface);
                case Appearance.ICON_FROSTED: // natureza fosca
                    return ensureContrast(natureColor(), surface);
                case Appearance.ICON_PETROLEO:
                    return ensureContrast(ColorUtil.blend(
                            dark ? 0xFF35C4B5 : 0xFF0B5563, color, 0.18f),
                            surface);
                default:
                    break;
            }
            if (glyph == STOP || glyph == CALENDAR)
                return ensureContrast(0xFFE53935, surface);
            if (glyph == DUCK) return ensureContrast(0xFF8D6E00, surface);
            if (glyph == FACE || glyph == IDEA || glyph == STAR)
                return ensureContrast(dark ? 0xFFFFC400 : 0xFFF9A825,
                        surface);
            return ensureContrast(color, surface);
        }

        /** Tons de natureza fosca (mata, musgo, areia, argila, céu),
         *  variando por glifo sem sair da família. */
        private int natureColor() {
            int[] tones = {0xFF5B8C5A, 0xFF7A9B76, 0xFF4E7A6B,
                    0xFFA3B18A, 0xFF8A9A5B, 0xFF6B9080, 0xFFB08968,
                    0xFF588157};
            return tones[Math.abs(glyph) % tones.length];
        }

        /** Segundo tom (duplo tom/natureza/fosco): detalhe legível
         *  SOBRE a cor principal, puxado para o matiz do glifo. */
        private int secondaryColor(int primary) {
            int ink = ColorUtil.contrastText(primary);
            int tint = style == Appearance.ICON_FROSTED
                    ? 0xFFE9EDC9 : color;
            return ColorUtil.blend(ink, tint, 0.30f);
        }

        /** Recorte do glifo. Preenchido: transparência real (ver
         *  saveLayer). Duplo tom/natureza/fosco: o detalhe ganha o
         *  segundo tom. Vazado/traço/pontos: o detalhe vira desenho
         *  sólido na cor do contorno (senão relógio/paleta perderiam
         *  ponteiros e furinhos no vazado). */
        private void hole() {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setPathEffect(null);
            paint.clearShadowLayer();
            if (style == Appearance.ICON_TINTED && pass == 0) {
                paint.setXfermode(new PorterDuffXfermode(
                        PorterDuff.Mode.CLEAR));
                paint.setColor(Color.BLACK);
                paint.setAlpha(255);
            } else if (duotoneStyle()) {
                paint.setXfermode(null);
                paint.setColor(secondaryColor(glyphColor()));
                paint.setAlpha(alpha);
            } else if (outlineStyle()) {
                paint.setXfermode(null);
                paint.setColor(glyphColor());
                paint.setAlpha(alpha);
            } else {
                paint.setXfermode(new PorterDuffXfermode(
                        PorterDuff.Mode.CLEAR));
                paint.setColor(Color.BLACK);
                paint.setAlpha(255);
            }
        }

        private float outlineWidth() {
            switch (style) {
                case Appearance.ICON_LINE: return 3.4f;       // traço fino
                case Appearance.ICON_MONO_BLACK: return 6.0f; // mono vazado
                case Appearance.ICON_DOTS: return 5.6f;       // pontilhado
                case Appearance.ICON_TINTED: return 4.4f;     // contorno
                default: return 5.0f;                         // vazado
            }
        }

        /** Preencher, conforme o desenho do estilo: vazado/traço/
         *  pontos viram só contorno; traço grosso enche e contorna
         *  grosso; contorno tingido tinge na 1ª passada. */
        private void fill() {
            paint.setXfermode(null);
            paint.setShader(null);
            paint.setPathEffect(null);
            paint.clearShadowLayer();
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(glyphColor());
            if (style == Appearance.ICON_TINTED && pass == 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(alpha * 38 / 100);
            } else if (outlineStyle()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(textGlyph()
                        ? outlineWidth() * 0.42f : outlineWidth());
                if (style == Appearance.ICON_DOTS && !textGlyph())
                    paint.setPathEffect(new DashPathEffect(
                            new float[]{0.1f, 10.5f}, 0));
                paint.setAlpha(alpha);
            } else if (style == Appearance.ICON_SQUARE) { // traço grosso
                paint.setStyle(Paint.Style.FILL_AND_STROKE);
                paint.setStrokeWidth(textGlyph() ? 2.2f : 4.0f);
                paint.setAlpha(alpha);
            } else {
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(alpha);
            }
        }

        /** Traço do glifo, na espessura do estilo: fino afina,
         *  grosso engrossa, vazado mantém médio, duplo tom desenha
         *  o traço no segundo tom sobre/ao lado da forma. */
        private void stroke(float w) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setXfermode(null);
            paint.setShader(null);
            paint.setPathEffect(null);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.clearShadowLayer();
            float width;
            switch (style) {
                case Appearance.ICON_LINE:
                    width = Math.max(2.8f, w * 0.5f); break;
                case Appearance.ICON_SQUARE:
                    width = w * 1.55f; break;
                case Appearance.ICON_MONO_BLACK:
                    width = Math.max(5.5f, w * 0.95f); break;
                case Appearance.ICON_OUTLINE:
                    width = Math.max(4.6f, w * 0.78f); break;
                case Appearance.ICON_DOTS:
                    width = 6.2f;
                    paint.setPathEffect(new DashPathEffect(
                            new float[]{0.1f, 10.5f}, 0));
                    break;
                case Appearance.ICON_TINTED:
                    width = pass == 0 ? w : Math.max(4.2f, w * 0.8f);
                    break;
                default:
                    width = w; break;
            }
            paint.setStrokeWidth(width);
            // traço do duplo tom/natureza/fosco fica ao lado da forma,
            // sobre o fundo real: segundo tom legível na superfície
            paint.setColor(duotoneStyle()
                    ? ensureContrast(secondaryColor(glyphColor()), surface())
                    : glyphColor());
            paint.setAlpha(style == Appearance.ICON_TINTED && pass == 0
                    ? alpha * 38 / 100 : alpha);
        }

        private void drawGlyph(Canvas c) {
            Path p = new Path();
            switch (glyph) {
                case IMAGE:
                    stroke(6f);
                    c.drawRoundRect(new RectF(24, 28, 76, 72), 6, 6, paint);
                    fill();
                    c.drawCircle(38, 42, 5, paint);
                    p.moveTo(28, 68); p.lineTo(44, 50); p.lineTo(56, 62);
                    p.lineTo(64, 54); p.lineTo(72, 68); p.close();
                    c.drawPath(p, paint);
                    break;
                case FOLDER:
                    fill();
                    p.moveTo(20, 34); p.lineTo(42, 34); p.lineTo(48, 42);
                    p.lineTo(80, 42); p.lineTo(80, 72); p.lineTo(20, 72); p.close();
                    c.drawPath(p, paint);
                    break;
                case BOARD:
                    stroke(6f);
                    c.drawRoundRect(new RectF(24, 24, 76, 66), 5, 5, paint);
                    fill();
                    c.drawCircle(50, 32, 4, paint);
                    stroke(6f);
                    c.drawLine(38, 66, 32, 80, paint);
                    c.drawLine(62, 66, 68, 80, paint);
                    c.drawLine(34, 52, 52, 38, paint);
                    c.drawLine(52, 38, 66, 52, paint);
                    break;
                case BOOK:
                    fill();
                    p.moveTo(50, 32);
                    p.cubicTo(40, 26, 30, 26, 24, 28);
                    p.lineTo(24, 72);
                    p.cubicTo(32, 69, 42, 70, 50, 75);
                    p.cubicTo(58, 70, 68, 69, 76, 72);
                    p.lineTo(76, 28);
                    p.cubicTo(70, 26, 60, 26, 50, 32);
                    p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawRect(48.5f, 32, 51.5f, 74, paint);
                    break;
                case PLAY:
                    fill();
                    p.moveTo(38, 30); p.lineTo(74, 50); p.lineTo(38, 70); p.close();
                    c.drawPath(p, paint);
                    break;
                case PAUSE:
                    fill();
                    c.drawRoundRect(new RectF(34, 30, 45, 70), 4, 4, paint);
                    c.drawRoundRect(new RectF(55, 30, 66, 70), 4, 4, paint);
                    break;
                case PALETTE:
                    fill();
                    c.drawCircle(50, 50, 27, paint);
                    hole();
                    c.drawCircle(38, 40, 5.5f, paint);
                    c.drawCircle(56, 34, 5.5f, paint);
                    c.drawCircle(66, 48, 5.5f, paint);
                    c.drawCircle(60, 64, 7, paint);
                    break;
                case THEME:
                    // pincel de aparência: cabo diagonal + cerda com
                    // gota — loja de temas, distinto da paleta
                    fill();
                    p.moveTo(62, 20); p.lineTo(80, 38); p.lineTo(52, 66);
                    p.lineTo(38, 52); p.close();
                    c.drawPath(p, paint);
                    p.reset();
                    p.moveTo(38, 52); p.lineTo(52, 66);
                    p.cubicTo(44, 78, 30, 82, 22, 78);
                    p.cubicTo(24, 68, 30, 58, 38, 52);
                    p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawCircle(72, 28, 4, paint);
                    break;
                case PROFILE: case WOMAN: case MAN:
                    fill();
                    c.drawCircle(50, 38, 13, paint);
                    p.moveTo(24, 78);
                    p.cubicTo(28, 60, 72, 60, 76, 78);
                    p.close();
                    c.drawPath(p, paint);
                    break;
                case IDEA:
                    fill();
                    c.drawCircle(50, 42, 18, paint);
                    c.drawRoundRect(new RectF(42, 62, 58, 70), 3, 3, paint);
                    c.drawRoundRect(new RectF(44, 73, 56, 79), 3, 3, paint);
                    break;
                case HELP:
                    fill();
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setTextSize(52f);
                    paint.setTextAlign(Paint.Align.CENTER);
                    c.drawText("?", 50, 70, paint);
                    break;
                case LINK:
                    stroke(7f);
                    c.drawCircle(40, 60, 15, paint);
                    c.drawCircle(60, 40, 15, paint);
                    break;
                case SAVE:
                    fill();
                    p.moveTo(26, 24); p.lineTo(62, 24); p.lineTo(76, 38);
                    p.lineTo(76, 76); p.lineTo(26, 76); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawRect(36, 24, 62, 42, paint);
                    c.drawRect(36, 56, 66, 76, paint);
                    break;
                case CLOUD:
                    fill();
                    c.drawCircle(38, 58, 14, paint);
                    c.drawCircle(56, 46, 18, paint);
                    c.drawRoundRect(new RectF(26, 54, 78, 72), 9, 9, paint);
                    break;
                case DOWNLOAD:
                    stroke(8f);
                    c.drawLine(50, 24, 50, 58, paint);
                    fill();
                    p.moveTo(34, 48); p.lineTo(66, 48); p.lineTo(50, 68); p.close();
                    c.drawPath(p, paint);
                    stroke(7f);
                    c.drawLine(28, 78, 72, 78, paint);
                    break;
                case UPLOAD:
                    stroke(8f);
                    c.drawLine(50, 44, 50, 76, paint);
                    fill();
                    p.moveTo(34, 44); p.lineTo(66, 44); p.lineTo(50, 24); p.close();
                    c.drawPath(p, paint);
                    stroke(7f);
                    c.drawLine(28, 80, 72, 80, paint);
                    break;
                case TRASH:
                    fill();
                    c.drawRoundRect(new RectF(24, 32, 76, 40), 3, 3, paint);
                    c.drawRoundRect(new RectF(42, 24, 58, 32), 3, 3, paint);
                    p.moveTo(30, 44); p.lineTo(70, 44); p.lineTo(66, 78);
                    p.lineTo(34, 78); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawRect(42, 52, 46, 70, paint);
                    c.drawRect(54, 52, 58, 70, paint);
                    break;
                case SEARCH:
                    stroke(8f);
                    c.drawCircle(44, 44, 18, paint);
                    c.drawLine(58, 58, 76, 76, paint);
                    break;
                case CAMERA:
                    fill();
                    c.drawRoundRect(new RectF(22, 34, 78, 72), 8, 8, paint);
                    c.drawRoundRect(new RectF(38, 26, 62, 36), 4, 4, paint);
                    hole();
                    c.drawCircle(50, 53, 11, paint);
                    fill();
                    c.drawCircle(50, 53, 5, paint);
                    break;
                case MUSIC:
                    fill();
                    c.drawCircle(38, 68, 10, paint);
                    c.drawCircle(68, 62, 10, paint);
                    c.drawRect(46, 28, 52, 68, paint);
                    c.drawRect(76 - 6, 22, 76, 62, paint);
                    p.moveTo(46, 28); p.lineTo(76, 22); p.lineTo(76, 36);
                    p.lineTo(46, 42); p.close();
                    c.drawPath(p, paint);
                    break;
                case CLOCK:
                    fill();
                    c.drawCircle(50, 50, 28, paint);
                    hole();
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(6f);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(50, 50, 50, 34, paint);
                    c.drawLine(50, 50, 62, 56, paint);
                    break;
                case SHIELD:
                    fill();
                    p.moveTo(50, 22);
                    p.lineTo(74, 30); p.lineTo(74, 50);
                    p.cubicTo(74, 66, 62, 74, 50, 80);
                    p.cubicTo(38, 74, 26, 66, 26, 50);
                    p.lineTo(26, 30); p.close();
                    c.drawPath(p, paint);
                    hole();
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(7f);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    p.reset();
                    p.moveTo(39, 50); p.lineTo(47, 58); p.lineTo(62, 41);
                    c.drawPath(p, paint);
                    break;
                case EYE:
                    stroke(6f);
                    p.moveTo(20, 50);
                    p.cubicTo(32, 32, 68, 32, 80, 50);
                    p.cubicTo(68, 68, 32, 68, 20, 50);
                    c.drawPath(p, paint);
                    fill();
                    c.drawCircle(50, 50, 9, paint);
                    break;
                case MENU:
                    stroke(8f);
                    c.drawLine(28, 36, 72, 36, paint);
                    c.drawLine(28, 50, 72, 50, paint);
                    c.drawLine(28, 64, 72, 64, paint);
                    break;
                case CLOSE:
                    stroke(9f);
                    c.drawLine(34, 34, 66, 66, paint);
                    c.drawLine(66, 34, 34, 66, paint);
                    break;
                case PLUS:
                    stroke(10f);
                    c.drawLine(50, 30, 50, 70, paint);
                    c.drawLine(30, 50, 70, 50, paint);
                    break;
                case CHECK:
                    stroke(10f);
                    p.moveTo(28, 52); p.lineTo(44, 68); p.lineTo(74, 32);
                    c.drawPath(p, paint);
                    break;
                case STAR: case ANIME:
                    fill();
                    starPath(p, 50, 50, 28, 12);
                    c.drawPath(p, paint);
                    break;
                case GLOBE:
                    stroke(6f);
                    c.drawCircle(50, 50, 27, paint);
                    c.drawOval(new RectF(38, 23, 62, 77), paint);
                    c.drawLine(24, 42, 76, 42, paint);
                    c.drawLine(24, 58, 76, 58, paint);
                    break;
                case PIN:
                    fill();
                    c.drawCircle(50, 42, 18, paint);
                    p.moveTo(50, 80); p.lineTo(38, 56); p.lineTo(62, 56); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawCircle(50, 42, 8, paint);
                    break;
                case FLASK:
                    fill();
                    c.drawRect(43, 22, 57, 34, paint);
                    p.moveTo(43, 34); p.lineTo(28, 72);
                    p.quadTo(27, 78, 34, 78); p.lineTo(66, 78);
                    p.quadTo(73, 78, 72, 72); p.lineTo(57, 34); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawCircle(44, 64, 4, paint);
                    c.drawCircle(57, 58, 3, paint);
                    break;
                case WHEEL:
                    fill();
                    c.drawCircle(50, 50, 27, paint);
                    int[] dots = {0xFFE53935, 0xFFFFB300, 0xFF43A047,
                            0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A};
                    boolean monoWheel = style == Appearance.ICON_MONO
                            || style == Appearance.ICON_MONO_BLACK
                            || style == Appearance.ICON_FROSTED
                            || style == Appearance.ICON_PETROLEO;
                    for (int i = 0; i < dots.length; i++) {
                        double a = Math.toRadians(i * 60 - 90);
                        paint.setXfermode(null);
                        paint.setShader(null);
                        paint.setPathEffect(null);
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(monoWheel ? secondaryColor(glyphColor())
                                : ensureContrast(dots[i], surface()));
                        paint.setAlpha(alpha);
                        c.drawCircle(50 + (float) Math.cos(a) * 16,
                                50 + (float) Math.sin(a) * 16, 6.5f, paint);
                    }
                    hole();
                    c.drawCircle(50, 50, 6, paint);
                    break;
                case PENCIL:
                    fill();
                    p.moveTo(64, 22); p.lineTo(78, 36); p.lineTo(44, 70);
                    p.lineTo(28, 74); p.lineTo(32, 58); p.close();
                    c.drawPath(p, paint);
                    break;
                case GRID:
                    fill();
                    c.drawRoundRect(new RectF(26, 26, 46, 46), 5, 5, paint);
                    c.drawRoundRect(new RectF(54, 26, 74, 46), 5, 5, paint);
                    c.drawRoundRect(new RectF(26, 54, 46, 74), 5, 5, paint);
                    c.drawRoundRect(new RectF(54, 54, 74, 74), 5, 5, paint);
                    break;
                case EXIT:
                    stroke(7f);
                    c.drawRoundRect(new RectF(28, 24, 58, 76), 5, 5, paint);
                    fill();
                    c.drawCircle(50, 50, 4, paint);
                    stroke(7f);
                    c.drawLine(56, 50, 76, 50, paint);
                    p.moveTo(68, 40); p.lineTo(78, 50); p.lineTo(68, 60);
                    c.drawPath(p, paint);
                    break;
                case REFRESH:
                    stroke(8f);
                    c.drawArc(new RectF(28, 28, 72, 72), -60, 280, false, paint);
                    fill();
                    p.moveTo(72, 22); p.lineTo(78, 42); p.lineTo(58, 38); p.close();
                    c.drawPath(p, paint);
                    break;
                case WARNING:
                    fill();
                    p.moveTo(50, 24); p.lineTo(80, 74); p.lineTo(20, 74); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawRect(47, 44, 53, 60, paint);
                    c.drawCircle(50, 67, 3.5f, paint);
                    break;
                case SPARKLE:
                    fill();
                    p.moveTo(50, 20); p.lineTo(58, 42); p.lineTo(80, 50);
                    p.lineTo(58, 58); p.lineTo(50, 80); p.lineTo(42, 58);
                    p.lineTo(20, 50); p.lineTo(42, 42); p.close();
                    c.drawPath(p, paint);
                    break;
                case TARGET:
                    stroke(7f);
                    c.drawCircle(50, 50, 26, paint);
                    c.drawCircle(50, 50, 15, paint);
                    fill();
                    c.drawCircle(50, 50, 6, paint);
                    break;
                case SHIRT:
                    fill();
                    p.moveTo(38, 28); p.lineTo(24, 40); p.lineTo(34, 52);
                    p.lineTo(38, 48); p.lineTo(38, 76); p.lineTo(62, 76);
                    p.lineTo(62, 48); p.lineTo(66, 52); p.lineTo(76, 40);
                    p.lineTo(62, 28);
                    p.cubicTo(56, 36, 44, 36, 38, 28);
                    p.close();
                    c.drawPath(p, paint);
                    break;
                case PAW:
                    fill();
                    c.drawOval(new RectF(34, 52, 66, 78), paint);
                    c.drawCircle(28, 44, 8, paint);
                    c.drawCircle(43, 32, 8, paint);
                    c.drawCircle(58, 32, 8, paint);
                    c.drawCircle(72, 44, 8, paint);
                    break;
                case BUILDING:
                    fill();
                    c.drawRect(32, 24, 68, 78, paint);
                    hole();
                    for (int r = 0; r < 3; r++)
                        for (int col = 0; col < 2; col++)
                            c.drawRect(40 + col * 14, 34 + r * 14,
                                    47 + col * 14, 41 + r * 14, paint);
                    break;
                case BOX:
                    fill();
                    p.moveTo(50, 22); p.lineTo(78, 36); p.lineTo(78, 66);
                    p.lineTo(50, 80); p.lineTo(22, 66); p.lineTo(22, 36); p.close();
                    c.drawPath(p, paint);
                    hole();
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(5f);
                    c.drawLine(22, 36, 50, 50, paint);
                    c.drawLine(78, 36, 50, 50, paint);
                    c.drawLine(50, 50, 50, 80, paint);
                    break;
                case PHONE:
                    stroke(6f);
                    c.drawRoundRect(new RectF(34, 20, 66, 80), 7, 7, paint);
                    fill();
                    c.drawCircle(50, 72, 3.5f, paint);
                    break;
                case SLIDERS:
                    stroke(6f);
                    c.drawLine(26, 36, 74, 36, paint);
                    c.drawLine(26, 50, 74, 50, paint);
                    c.drawLine(26, 64, 74, 64, paint);
                    fill();
                    c.drawCircle(42, 36, 7, paint);
                    c.drawCircle(60, 50, 7, paint);
                    c.drawCircle(36, 64, 7, paint);
                    break;
                case CHART:
                    fill();
                    c.drawRoundRect(new RectF(26, 52, 38, 76), 3, 3, paint);
                    c.drawRoundRect(new RectF(44, 38, 56, 76), 3, 3, paint);
                    c.drawRoundRect(new RectF(62, 26, 74, 76), 3, 3, paint);
                    break;
                case LAYERS:
                    fill();
                    p.moveTo(50, 24); p.lineTo(80, 40); p.lineTo(50, 56);
                    p.lineTo(20, 40); p.close();
                    c.drawPath(p, paint);
                    stroke(6f);
                    p.reset();
                    p.moveTo(24, 56); p.lineTo(50, 70); p.lineTo(76, 56);
                    c.drawPath(p, paint);
                    break;
                case HEART:
                    fill();
                    p.moveTo(50, 78);
                    p.cubicTo(20, 56, 24, 28, 40, 28);
                    p.cubicTo(47, 28, 50, 34, 50, 38);
                    p.cubicTo(50, 34, 53, 28, 60, 28);
                    p.cubicTo(76, 28, 80, 56, 50, 78);
                    c.drawPath(p, paint);
                    break;
                case LOCK:
                    fill();
                    c.drawRoundRect(new RectF(28, 46, 72, 78), 7, 7, paint);
                    stroke(8f);
                    c.drawArc(new RectF(36, 24, 64, 54), 180, 180, false, paint);
                    hole();
                    c.drawCircle(50, 62, 6, paint);
                    break;
                case GEAR:
                    stroke(9f);
                    for (int i = 0; i < 6; i++) {
                        double a = Math.toRadians(i * 60);
                        c.drawLine(50 + (float) Math.cos(a) * 16, 50 + (float) Math.sin(a) * 16,
                                50 + (float) Math.cos(a) * 27, 50 + (float) Math.sin(a) * 27, paint);
                    }
                    fill();
                    c.drawCircle(50, 50, 17, paint);
                    hole();
                    c.drawCircle(50, 50, 7, paint);
                    break;
                case BACK:
                    // seta girando para a esquerda: arco aberto
                    // voltando, ponta apontando p/ esquerda —
                    // retroceder uma etapa por vez
                    stroke(8f);
                    c.drawArc(new RectF(30, 26, 78, 74), -58, 238,
                            false, paint);
                    fill();
                    p.moveTo(18, 50); p.lineTo(40, 34); p.lineTo(40, 66);
                    p.close();
                    c.drawPath(p, paint);
                    break;
                case OPEN:
                    stroke(8f);
                    c.drawLine(34, 66, 66, 34, paint);
                    p.moveTo(44, 30); p.lineTo(70, 30); p.lineTo(70, 56);
                    c.drawPath(p, paint);
                    break;
                case UP:
                    stroke(9f);
                    c.drawLine(50, 72, 50, 32, paint);
                    p.moveTo(34, 46); p.lineTo(50, 28); p.lineTo(66, 46);
                    c.drawPath(p, paint);
                    break;
                case DOWN:
                    stroke(9f);
                    c.drawLine(50, 28, 50, 68, paint);
                    p.moveTo(34, 54); p.lineTo(50, 72); p.lineTo(66, 54);
                    c.drawPath(p, paint);
                    break;
                case SORT:
                    stroke(8f);
                    c.drawLine(38, 66, 38, 36, paint);
                    p.moveTo(26, 46); p.lineTo(38, 30); p.lineTo(50, 46);
                    c.drawPath(p, paint);
                    c.drawLine(62, 34, 62, 64, paint);
                    p.reset();
                    p.moveTo(50, 54); p.lineTo(62, 70); p.lineTo(74, 54);
                    c.drawPath(p, paint);
                    break;
                case SHARE:
                    stroke(6f);
                    c.drawLine(42, 44, 62, 32, paint);
                    c.drawLine(42, 56, 62, 68, paint);
                    fill();
                    c.drawCircle(34, 50, 10, paint);
                    c.drawCircle(68, 28, 10, paint);
                    c.drawCircle(68, 72, 10, paint);
                    break;
                case FROG:
                    fill();
                    c.drawCircle(50, 56, 24, paint);
                    c.drawCircle(34, 34, 11, paint);
                    c.drawCircle(66, 34, 11, paint);
                    hole();
                    c.drawCircle(34, 34, 5, paint);
                    c.drawCircle(66, 34, 5, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(5f);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawArc(new RectF(36, 48, 64, 72), 20, 140, false, paint);
                    break;
                case DUCK:
                    fill();
                    c.drawCircle(44, 44, 17, paint);
                    p.moveTo(30, 66);
                    p.cubicTo(36, 54, 68, 54, 76, 64);
                    p.cubicTo(68, 78, 38, 78, 30, 66);
                    c.drawPath(p, paint);
                    paint.setXfermode(null);
                    paint.setShader(null);
                    paint.setPathEffect(null);
                    paint.setStyle(Paint.Style.FILL);
                    boolean monoDuck = style == Appearance.ICON_MONO
                            || style == Appearance.ICON_MONO_BLACK
                            || style == Appearance.ICON_FROSTED
                            || style == Appearance.ICON_PETROLEO;
                    paint.setColor(monoDuck
                            ? ensureContrast(secondaryColor(glyphColor()), surface())
                            : ensureContrast(0xFFFB8C00, surface()));
                    paint.setAlpha(alpha);
                    p.reset();
                    p.moveTo(58, 42); p.lineTo(78, 48); p.lineTo(58, 54); p.close();
                    c.drawPath(p, paint);
                    paint.setColor(ColorUtil.contrastText(glyphColor()));
                    paint.setAlpha(alpha);
                    c.drawCircle(48, 40, 3.5f, paint);
                    break;
                case ADULT:
                    fill();
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setTextSize(34f);
                    paint.setTextAlign(Paint.Align.CENTER);
                    c.drawText("18", 50, 63, paint);
                    break;
                case FACE:
                    fill();
                    c.drawCircle(50, 50, 27, paint);
                    hole();
                    c.drawCircle(40, 44, 4, paint);
                    c.drawCircle(60, 44, 4, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(5f);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawArc(new RectF(36, 48, 64, 70), 25, 130, false, paint);
                    break;
                case BODY:
                    fill();
                    c.drawCircle(50, 30, 10, paint);
                    stroke(9f);
                    c.drawLine(50, 42, 50, 62, paint);
                    c.drawLine(32, 50, 68, 50, paint);
                    c.drawLine(50, 62, 38, 80, paint);
                    c.drawLine(50, 62, 62, 80, paint);
                    break;
                case HAND:
                    fill();
                    c.drawRoundRect(new RectF(34, 42, 66, 78), 12, 12, paint);
                    c.drawRoundRect(new RectF(34, 24, 42, 48), 4, 4, paint);
                    c.drawRoundRect(new RectF(44, 20, 52, 48), 4, 4, paint);
                    c.drawRoundRect(new RectF(54, 24, 62, 48), 4, 4, paint);
                    break;
                case BONE:
                    stroke(13f);
                    c.drawLine(36, 64, 64, 36, paint);
                    fill();
                    c.drawCircle(30, 58, 10, paint);
                    c.drawCircle(40, 70, 10, paint);
                    c.drawCircle(60, 30, 10, paint);
                    c.drawCircle(70, 42, 10, paint);
                    break;
                case CALENDAR:
                    fill();
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setTextSize(38f);
                    paint.setTextAlign(Paint.Align.CENTER);
                    c.drawText("18", 50, 70, paint);
                    fill();
                    c.drawRect(28, 24, 72, 32, paint);
                    break;
                case STOP:
                    stroke(9f);
                    c.drawCircle(50, 50, 26, paint);
                    c.drawLine(32, 68, 68, 32, paint);
                    break;
                case DOTS:
                    fill();
                    c.drawCircle(50, 30, 6, paint);
                    c.drawCircle(50, 50, 6, paint);
                    c.drawCircle(50, 70, 6, paint);
                    break;
                case EXPAND:
                    stroke(8f);
                    p.moveTo(28, 44); p.lineTo(28, 28); p.lineTo(44, 28);
                    c.drawPath(p, paint);
                    p.reset();
                    p.moveTo(56, 28); p.lineTo(72, 28); p.lineTo(72, 44);
                    c.drawPath(p, paint);
                    p.reset();
                    p.moveTo(72, 56); p.lineTo(72, 72); p.lineTo(56, 72);
                    c.drawPath(p, paint);
                    p.reset();
                    p.moveTo(44, 72); p.lineTo(28, 72); p.lineTo(28, 56);
                    c.drawPath(p, paint);
                    break;
                case NOTE:
                    fill();
                    p.moveTo(30, 24); p.lineTo(58, 24); p.lineTo(72, 38);
                    p.lineTo(72, 76); p.lineTo(30, 76); p.close();
                    c.drawPath(p, paint);
                    hole();
                    c.drawRect(38, 44, 64, 49, paint);
                    c.drawRect(38, 56, 64, 61, paint);
                    break;
                case PREV:
                    fill();
                    c.drawRect(26, 30, 34, 70, paint);
                    p.moveTo(72, 30); p.lineTo(40, 50); p.lineTo(72, 70); p.close();
                    c.drawPath(p, paint);
                    break;
                case NEXT:
                    fill();
                    c.drawRect(66, 30, 74, 70, paint);
                    p.moveTo(28, 30); p.lineTo(60, 50); p.lineTo(28, 70); p.close();
                    c.drawPath(p, paint);
                    break;
                case CHEVRON:
                    stroke(9f);
                    p.moveTo(32, 40); p.lineTo(50, 60); p.lineTo(68, 40);
                    c.drawPath(p, paint);
                    break;
                case ROTATE_PHONE:
                    // celular no centro e setas curvas ao redor:
                    // direita descendo (horário) e esquerda descendo
                    // (anti-horário), sem moldura atrás do glifo
                    stroke(6f);
                    c.drawRoundRect(new RectF(39, 27, 61, 73), 6, 6, paint);
                    fill();
                    c.drawCircle(50, 66, 3.5f, paint);
                    stroke(6f);
                    // direita: do topo descendo pelo lado direito
                    c.drawArc(new RectF(18, 18, 82, 82), 290, 120,
                            false, paint);
                    // esquerda: do topo descendo pelo lado esquerdo
                    c.drawArc(new RectF(18, 18, 82, 82), 250, -120,
                            false, paint);
                    fill();
                    // ponta da seta horária (baixo, à direita)
                    p.moveTo(62, 82); p.lineTo(76, 80); p.lineTo(67, 69);
                    p.close();
                    c.drawPath(p, paint);
                    p.reset();
                    // ponta da seta anti-horária (baixo, à esquerda)
                    p.moveTo(38, 82); p.lineTo(24, 80); p.lineTo(33, 69);
                    p.close();
                    c.drawPath(p, paint);
                    break;
                case HOME:
                    // casinha caricata e macia: telhado curvo
                    // caindo nas pontas, chamine, porta em arco
                    // vazada e janelinha redonda — sem moldura
                    fill();
                    p.moveTo(50, 14);
                    p.cubicTo(62, 22, 78, 34, 86, 47);
                    p.cubicTo(80, 50, 75, 50, 71, 47);
                    p.lineTo(71, 78);
                    p.cubicTo(71, 84, 66, 86, 60, 86);
                    p.lineTo(40, 86);
                    p.cubicTo(34, 86, 29, 84, 29, 78);
                    p.lineTo(29, 47);
                    p.cubicTo(25, 50, 20, 50, 14, 47);
                    p.cubicTo(22, 34, 38, 22, 50, 14);
                    p.close();
                    c.drawPath(p, paint);
                    hole();
                    p.reset();
                    p.moveTo(43, 86); p.lineTo(43, 66);
                    p.cubicTo(43, 58, 57, 58, 57, 66);
                    p.lineTo(57, 86); p.close();
                    c.drawPath(p, paint);
                    c.drawCircle(50, 44, 5, paint);
                    break;
                default:
                    fill();
                    c.drawCircle(50, 50, 14, paint);
                    break;
            }
        }

        private void starPath(Path p, float cx, float cy, float rOut, float rIn) {
            for (int i = 0; i < 10; i++) {
                double a = Math.toRadians(i * 36 - 90);
                float r = (i % 2 == 0) ? rOut : rIn;
                float px = cx + (float) Math.cos(a) * r;
                float py = cy + (float) Math.sin(a) * r;
                if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            p.close();
        }

        private static int lighten(int c, float t) {
            return Color.rgb(
                    (int) (Color.red(c) + (255 - Color.red(c)) * t),
                    (int) (Color.green(c) + (255 - Color.green(c)) * t),
                    (int) (Color.blue(c) + (255 - Color.blue(c)) * t));
        }

        private static int darken(int c, float t) {
            return Color.rgb(
                    (int) (Color.red(c) * (1 - t)),
                    (int) (Color.green(c) * (1 - t)),
                    (int) (Color.blue(c) * (1 - t)));
        }

        @Override public void setAlpha(int a) { this.alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicWidth() { return getBounds().width(); }
        @Override public int getIntrinsicHeight() { return getBounds().height(); }
    }
}
