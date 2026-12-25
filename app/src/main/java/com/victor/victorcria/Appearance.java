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
    // valor 3 era a forma pílula, removida: quem a tinha salva migra
    // para a arredondada atual (ver load)

    // ícones embutidos: UM único estilo pré-instalado bem desenhado
    // (desenho próprio por função, ArtisticGlyphs), sem moldura.
    // Os 14 estilos padrão repetidos foram retirados a pedido do
    // usuário (2026-12-23); valores antigos 1..13 só existem como
    // legado persistido/tema instalado e migram para o único.
    // Pacotes de ícones baixados/instalados NÃO são tocados.
    static final int ICON_CURRENT = 0;    // preenchido colorido solto (atual)
    static final int ICON_CIRCLE = 1;     // duplo tom: forma + detalhe em 2º tom
    static final int ICON_SQUARE = 2;     // traço grosso: preenchido + contorno grosso
    static final int ICON_LINE = 3;       // traço fino colorido (só contorno fino)
    static final int ICON_MONO = 4;       // mono suave preenchido (contraste do fundo)
    static final int ICON_GLASS_DARK = 5; // vidro: gradiente + brilho interno no glifo
    static final int ICON_MONO_BLACK = 6; // mono vazado preto/branco (contorno grosso)
    static final int ICON_PASTEL = 7;     // pastel preenchido com luz suave interna
    static final int ICON_FROSTED = 8;    // natureza fosca: tons de mata/areia, fosco
    static final int ICON_OUTLINE = 9;    // vazado colorido (contorno médio, sem encher)
    static final int ICON_PETROLEO = 10;  // petróleo: verde-azulado profundo com brilho
    static final int ICON_MATTE = 11;     // fosco translúcido: mate, detalhe claro interno
    static final int ICON_TINTED = 12;    // contorno com preenchimento tingido suave
    static final int ICON_DOTS = 13;      // pontilhado: contorno em pontos redondos
    static final int ICON_MAX = ICON_CURRENT; // um só estilo embutido

    // fonte: 0..5 são as famílias do sistema Android (valores antigos,
    // intactos para não quebrar quem já tinha escolhido); 6..9 são
    // fontes livres embutidas no APK (assets/fonts, licença OFL 1.1 —
    // ver FONTES-LICENCAS.md), sem download nem rede
    static final int FONT_SYSTEM = 0;     // sans do sistema (atual)
    static final int FONT_SERIF = 1;
    static final int FONT_MONO = 2;
    static final int FONT_CASUAL = 3;
    static final int FONT_CURSIVE = 4;
    static final int FONT_CONDENSED = 5;
    static final int FONT_MANROPE = 6;    // embutida, moderna
    static final int FONT_LORA = 7;       // embutida, serifada editorial
    static final int FONT_JETBRAINS = 8;  // embutida, monoespaçada
    static final int FONT_CAVEAT = 9;     // embutida, manuscrita
    static final int FONT_MAX = FONT_CAVEAT;

    /** Arquivo em assets da fonte embutida, ou null se for do sistema. */
    static String embeddedFontAsset(int fontValue) {
        switch (fontValue) {
            case FONT_MANROPE: return "fonts/manrope.ttf";
            case FONT_LORA: return "fonts/lora.ttf";
            case FONT_JETBRAINS: return "fonts/jetbrains-mono.ttf";
            case FONT_CAVEAT: return "fonts/caveat.ttf";
            default: return null;
        }
    }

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
    static final int TRANS_RISE = 5;      // sobe suave + fade
    static final int TRANS_VERTICAL = 6;  // deslize vertical
    static final int TRANS_EXPAND = 7;    // expande do centro
    static final int TRANS_CROSS = 8;     // esmaece cruzado + deslize curto
    static final int TRANS_DIAGONAL = 9;  // deslize diagonal + fade
    static final int TRANS_PAGE = 10;     // virar página (rotação Y curta)
    static final int TRANS_SETTLE = 11;   // assentar suave (overshoot curto)
    static final int TRANS_IRIS = 12;     // íris: expande de um ponto calmo
    static final int TRANS_MAX = 12;

    static int shape = SHAPE_CURRENT;
    static int iconStyle = ICON_CURRENT;
    static int font = FONT_SYSTEM;
    static int folder = FOLDER_CURRENT;
    static int transition = TRANS_CURRENT;

    // fundo procedural da tela (desenhado, sem imagem externa)
    static final int BACKDROP_CURRENT = 0;
    static final int BACKDROP_SPHERES = 1;   // esferas suaves
    static final int BACKDROP_GRADIENT = 2;  // gradiente de paisagem
    static final int BACKDROP_GEOMETRIC = 3; // formas geométricas
    static final int BACKDROP_WAVES = 4;     // ondas translúcidas
    static final int BACKDROP_WARM_GLOW = 5; // brilho quente coral/âmbar
    static final int BACKDROP_EDITORIAL = 6; // faixa e fios editoriais
    static final int BACKDROP_GRID = 7;      // grade modular discreta
    static final int BACKDROP_MAX = BACKDROP_GRID;
    static int backdrop = BACKDROP_CURRENT;
    static int splashClock = 0; // 1 = relógio grande translúcido na tela de início
    static int backdropBlur = 0; // legado: 1 = desfoque ligado (sincronizado com o nível)
    static int backdropBlurLevel = 0; // nível contínuo 0..100 do desfoque do fundo (estampa ou imagem)
    // estilo do menu popup: dimensao mesclavel da loja
    // (0 atual mesclado, 1 vidro fosco translucido); trocar
    // nao desmonta tema, cor, fonte nem icones em uso
    static int popupStyle = MenuChromePolicy.POPUP_CURRENT;
    // estilo do menu: dimensao mesclavel da loja (0 atual,
    // 1 rodape ondulado); padrao atual preservado
    static int menuStyle = MenuChromePolicy.MENU_CURRENT;
    // ajustes finos da loja: menu separado das abas/menus;
    // saturação só da interface (mídia continua fiel)
    static int navIconPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    static int tabIconPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    static int recentIconPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    static int saturationPercent =
            VisualTuning.SATURATION_DEFAULT_PERCENT;
    static int preset = 0; // índice do último preset aplicado (-1 = mescla manual)
    // fonte/tema instalados pelo usuário ("+ fontes"): ID no registro
    // de InstalledThemes; vazio = nenhum. installedFontId manda sobre
    // o valor numérico de font enquanto a fonte existir no aparelho
    static String installedFontId = "";
    static String installedPresetId = "";
    // color grading analogico de 4 pontos: todo tema PRONTO
    // (embutido ou instalado) mescla as cores dele com as da
    // tela inicial; cor manual/foto desliga, trocar o fundo
    // mantem (a mescla acompanha a nova imagem)
    static boolean readyThemeGrading = true;
    // pacote de ícones instalado em uso ("+ ícones"): dimensão
    // INDEPENDENTE e mesclável — combina com qualquer tema aplicado;
    // trocar de tema não troca os ícones e trocar os ícones não
    // desmonta o tema (critério do usuário). Vazio = ícones
    // desenhados do app, no estilo iconStyle acima
    static String installedIconPackId = "";
    private static boolean loaded = false;

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("victorcria_aparencia", Context.MODE_PRIVATE);
    }

    // contexto do app (não da tela) só para ler as fontes de assets;
    // guardado em todo load, mesmo com as preferências já lidas
    private static Context appContext;

    static void load(Context ctx) {
        if (ctx != null) {
            try { appContext = ctx.getApplicationContext(); }
            catch (Exception ignored) { appContext = ctx; }
            // o desenho do glifo do pacote precisa da pasta do app
            InstalledIconPacks.rememberContext(appContext);
        }
        if (loaded) return;
        try {
            SharedPreferences p = prefs(ctx);
            int savedShape = p.getInt("shape", SHAPE_CURRENT);
            // migração: a forma pílula (3) foi removida da loja; quem a
            // tinha salva passa para a arredondada atual, a mais próxima
            shape = savedShape == 3 ? SHAPE_CURRENT : clamp(savedShape, 0, 2);
            if (savedShape == 3) p.edit().putInt("shape", shape).apply();
            iconStyle = ICON_CURRENT; // legado 1..13 migra p/ o único
            font = clamp(p.getInt("font", FONT_SYSTEM), 0, FONT_MAX);
            folder = clamp(p.getInt("folder", FOLDER_CURRENT), 0, 3);
            transition = clamp(p.getInt("transition", TRANS_CURRENT), 0, TRANS_MAX);
            preset = clamp(p.getInt("preset", 0), -1, 64);
            installedFontId = safeId(p.getString("font_installed_id", ""));
            installedPresetId = safeId(p.getString("preset_installed_id", ""));
            readyThemeGrading = p.getInt("ready_theme_grading",
                    (preset >= 0 || !installedPresetId.isEmpty())
                            ? 1 : 0) != 0;
            installedIconPackId = safeId(p.getString("icon_pack_installed_id", ""));
            backdrop = clamp(p.getInt("backdrop", BACKDROP_CURRENT), 0, BACKDROP_MAX);
            splashClock = clamp(p.getInt("splash_clock", 0), 0, 1);
            backdropBlur = clamp(p.getInt("backdrop_blur", 0), 0, 1);
            // migração: quem tinha o liga/desliga da estampa ganha o
            // nível equivalente na barra (60%); nível salvo manda
            backdropBlurLevel = clamp(p.getInt("backdrop_blur_level",
                    backdropBlur == 1 ? 60 : 0), 0, 100);
            backdropBlur = backdropBlurLevel > 0 ? 1 : 0;
            popupStyle = MenuChromePolicy.clampPopupStyle(
                    p.getInt("popup_style",
                            MenuChromePolicy.POPUP_CURRENT));
            menuStyle = MenuChromePolicy.clampMenuStyle(
                    p.getInt("menu_style",
                            MenuChromePolicy.MENU_CURRENT));
            navIconPercent = VisualTuning.clampIconPercent(
                    p.getInt("nav_icon_percent",
                            VisualTuning.ICON_DEFAULT_PERCENT));
            tabIconPercent = VisualTuning.clampIconPercent(
                    p.getInt("tab_icon_percent",
                            VisualTuning.ICON_DEFAULT_PERCENT));
            recentIconPercent = VisualTuning.clampIconPercent(
                    p.getInt("recent_icon_percent",
                            VisualTuning.ICON_DEFAULT_PERCENT));
            saturationPercent = VisualTuning.clampSaturationPercent(
                    p.getInt("interface_saturation_percent",
                            VisualTuning.SATURATION_DEFAULT_PERCENT));
            loaded = true;
        } catch (Exception ignored) {
            // preferência corrompida: mantém o visual atual, não trava
        }
    }

    /** Relê as preferências (ex.: após restaurar backup no mesmo processo). */
    static void reload(Context ctx) { loaded = false; load(ctx); }

    static void save(Context ctx) {
        try {
            prefs(ctx).edit()
                    .putInt("shape", shape)
                    .putInt("icon", iconStyle)
                    .putInt("font", font)
                    .putInt("folder", folder)
                    .putInt("transition", transition)
                    .putInt("preset", preset)
                    .putInt("backdrop", backdrop)
                    .putInt("splash_clock", splashClock)
                    .putInt("backdrop_blur", backdropBlur)
                    .putInt("backdrop_blur_level", backdropBlurLevel)
                    .putInt("popup_style", popupStyle)
                    .putInt("menu_style", menuStyle)
                    .putInt("nav_icon_percent", navIconPercent)
                    .putInt("tab_icon_percent", tabIconPercent)
                    .putInt("recent_icon_percent", recentIconPercent)
                    .putInt("interface_saturation_percent",
                            saturationPercent)
                    .putString("font_installed_id", installedFontId)
                    .putString("preset_installed_id", installedPresetId)
                    .putInt("ready_theme_grading",
                            readyThemeGrading ? 1 : 0)
                    .putString("icon_pack_installed_id", installedIconPackId)
                    .apply();
        } catch (Exception ignored) { }
    }

    private static String safeId(String id) {
        return ThemePack.isSafeId(id) ? id : "";
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Raio de canto (dp) para uma superfície que hoje usa baseDp:
     *  o pedido cai num degrau do sistema visual (Design), então
     *  superfícies de telas diferentes têm a mesma curva — nada de
     *  cada tela com um raio próprio nem canto-bolha agressivo. */
    static int radiusFor(int baseDp) {
        if (baseDp <= 0) return 0;
        switch (shape) {
            case SHAPE_SQUARE:
                return Math.min(6, baseDp);
            case SHAPE_SOFT:
                return Design.radiusTierDown(baseDp);
            default: // atual: curvas/ovais suaves em degraus
                return Design.radiusTier(baseDp);
        }
    }

    /** Raio de canto das capas de pasta, nos mesmos degraus. */
    static int folderRadiusDp() {
        switch (folder) {
            case FOLDER_SQUARE: return 6;
            case FOLDER_ROUND: return Design.RADIUS_XL;
            case FOLDER_PANORAMA: return Design.RADIUS_L;
            default: return Design.RADIUS_L;
        }
    }

    static boolean folderPanorama() {
        return folder == FOLDER_PANORAMA;
    }

    /** Fonte dos textos principais conforme a dimensão escolhida. */
    static Typeface typeface(boolean bold) {
        if (!installedFontId.isEmpty() && appContext != null) {
            Typeface installed = InstalledThemes.typeface(
                    appContext, installedFontId, bold);
            if (installed != null) return installed;
            // fonte instalada sumiu (backup antigo/remoção): cai para
            // a dimensão numérica, nunca texto invisível
        }
        String asset = embeddedFontAsset(font);
        if (asset != null) {
            Typeface embedded = embeddedTypeface(font, asset, bold);
            if (embedded != null) return embedded;
            // embutida indisponível: cai para a família do sistema
            // mais próxima, nunca para texto invisível/quebrado
            int style = bold ? Typeface.BOLD : Typeface.NORMAL;
            switch (font) {
                case FONT_LORA: return Typeface.create(Typeface.SERIF, style);
                case FONT_JETBRAINS: return Typeface.create(Typeface.MONOSPACE, style);
                case FONT_CAVEAT: return Typeface.create("cursive", style);
                default: return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
            }
        }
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

    // Padronização da fonte: qualquer fonte (sistema, embutida ou
    // instalada) é medida contra a fonte original do app e o
    // tamanho é corrigido para ocupar a mesma largura e altura —
    // trocar de fonte não muda o layout (pastas, botões, cartões).
    private static Typeface factorFace;
    private static boolean factorBold;
    private static float factorCache = 1.0f;

    static float fontScaleFactor(boolean bold) {
        Typeface face = typeface(bold);
        if (face == factorFace && bold == factorBold) {
            return factorCache;
        }
        float factor = 1.0f;
        try {
            String sample = "Victor Cria pastas 1234567890 áéíóú";
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setTextSize(100f);
            paint.setTypeface(bold ? Typeface.DEFAULT_BOLD
                    : Typeface.DEFAULT);
            float refWidth = paint.measureText(sample);
            android.graphics.Paint.FontMetrics refFm =
                    paint.getFontMetrics();
            float refHeight = refFm.descent - refFm.ascent;
            paint.setTypeface(face);
            float width = paint.measureText(sample);
            android.graphics.Paint.FontMetrics fm =
                    paint.getFontMetrics();
            float height = fm.descent - fm.ascent;
            if (width > 0 && height > 0 && refWidth > 0
                    && refHeight > 0) {
                float byWidth = refWidth / width;
                float byHeight = refHeight / height;
                // o menor dos dois: nunca estoura nem largura nem
                // altura do layout original; teto/piso evitam
                // fonte decorativa virar ilegível ou gigante
                factor = Math.min(byWidth, byHeight);
                factor = Math.max(0.78f, Math.min(1.12f, factor));
            }
        } catch (Exception ignored) {
            factor = 1.0f;
        }
        factorFace = face;
        factorBold = bold;
        factorCache = factor;
        return factor;
    }

    // cache das embutidas: [fonte][normal|negrito]; null = ainda não
    // tentou, FAILED = tentou e falhou (não repete a leitura do asset
    // a cada texto desenhado)
    private static final Typeface[][] embeddedCache =
            new Typeface[FONT_MAX + 1][2];
    private static final Typeface FAILED = Typeface.DEFAULT;

    private static Typeface embeddedTypeface(int fontValue, String asset,
                                             boolean bold) {
        int slot = bold ? 1 : 0;
        synchronized (embeddedCache) {
            Typeface cached = embeddedCache[fontValue][slot];
            if (cached != null) return cached == FAILED ? null : cached;
            Typeface loaded = loadEmbedded(asset, bold);
            embeddedCache[fontValue][slot] = loaded != null ? loaded : FAILED;
            return loaded;
        }
    }

    /** Carrega a fonte variável de assets já no peso certo ('wght'
     *  400/700 — o padrão de arquivo da Manrope é 200, fino demais).
     *  Qualquer falha devolve null e quem chama usa o sistema. */
    private static Typeface loadEmbedded(String asset, boolean bold) {
        Context ctx = appContext;
        if (ctx == null) return null;
        try {
            Typeface tf = new Typeface.Builder(ctx.getAssets(), asset)
                    .setFontVariationSettings(bold ? "'wght' 700" : "'wght' 400")
                    .build();
            if (tf != null) return tf;
        } catch (Exception ignored) {
            // aparelho sem suporte à variação: tenta o caminho simples
        }
        try {
            Typeface base = Typeface.createFromAsset(ctx.getAssets(), asset);
            if (base == null) return null;
            return bold ? Typeface.create(base, Typeface.BOLD) : base;
        } catch (Exception ignored) {
            return null;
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
        final int backdrop;
        final boolean clock;
        final String bg, surface, accent;

        Preset(String name, String desc, int shape, int icon, int font,
               int folder, int transition, String bg, String surface, String accent) {
            this(name, desc, shape, icon, font, folder, transition,
                    BACKDROP_CURRENT, false, bg, surface, accent);
        }

        Preset(String name, String desc, int shape, int icon, int font,
               int folder, int transition, int backdrop, boolean clock,
               String bg, String surface, String accent) {
            this.name = name; this.desc = desc;
            this.shape = shape; this.icon = icon; this.font = font;
            this.folder = folder; this.transition = transition;
            this.backdrop = backdrop; this.clock = clock;
            this.bg = bg; this.surface = surface; this.accent = accent;
        }
    }

    static final Preset[] PRESETS = {
        new Preset("Vidro atual", "O visual de hoje: cantos generosos, vidro fosco e ícones coloridos.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_CURRENT, TRANS_CURRENT,
                "#000000", "#161616", "#FFFFFF"),
        new Preset("Clássico brilhante", "Inspirado nos sistemas móveis antigos: pastas quadradas e fonte serifada nos títulos.",
                SHAPE_SOFT, ICON_CURRENT, FONT_SERIF, FOLDER_SQUARE, TRANS_SLIDE,
                "#101820", "#1E2A36", "#4FC3F7"),
        new Preset("Redondo suave", "Inspirado em interfaces topo de linha asiáticas: tudo redondo, pastas panorâmicas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_PANORAMA, TRANS_ZOOM,
                "#0B0F14", "#18222E", "#FF7A1A"),
        new Preset("Cartões grandes", "Inspirado em interfaces de cartões amplos: cantos bem redondos, pastas redondas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_CONDENSED, FOLDER_ROUND, TRANS_FADE,
                "#0E1116", "#1B212B", "#3D8BFD"),
        new Preset("Janela translúcida", "Inspirado em sistemas de janela recentes: cantos suaves, transição em zoom.",
                SHAPE_SOFT, ICON_CURRENT, FONT_SYSTEM, FOLDER_CURRENT, TRANS_ZOOM,
                "#0A1018", "#16202E", "#4CC2FF"),
        new Preset("Papel e tinta", "Claro e editorial: fonte serifada, pastas quadradas e fade calmo.",
                SHAPE_SQUARE, ICON_CURRENT, FONT_SERIF, FOLDER_SQUARE, TRANS_FADE,
                "#F5F1E8", "#FFFFFF", "#5D4037"),
        new Preset("Neon noturno", "Escuro com destaque vivo: cantos generosos, ícones coloridos e pastas panorâmicas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_CONDENSED, FOLDER_PANORAMA, TRANS_SLIDE,
                "#0D0218", "#1E0A36", "#E040FB"),
        new Preset("Mínimo mono", "Só o essencial: fonte monoespaçada, quadrado e sem animação.",
                SHAPE_SQUARE, ICON_CURRENT, FONT_MONO, FOLDER_SQUARE, TRANS_NONE,
                "#0A0A0A", "#1A1A1A", "#B0BEC5"),
        new Preset("Vidro preto", "Preto profundo com brilho de vidro, glifos do desenho próprio sem moldura e relógio grande na abertura.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_CONDENSED, FOLDER_CURRENT, TRANS_FADE,
                BACKDROP_SPHERES, true, "#000000", "#101418", "#7FD4E6"),
        new Preset("Natureza fosca", "Verde de mata sob neblina: pastas panorâmicas e relógio translúcido.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_PANORAMA, TRANS_FADE,
                BACKDROP_GRADIENT, true, "#101812", "#1C2A20", "#A8C3A0"),
        new Preset("Mono preto", "Glifos do desenho próprio soltos sobre fundo grafite, direto e elegante.",
                SHAPE_SOFT, ICON_CURRENT, FONT_MANROPE, FOLDER_CURRENT, TRANS_FADE,
                BACKDROP_CURRENT, false, "#0B0B0C", "#1A1A1C", "#FFFFFF"),
        new Preset("Pastel azul", "Azul e roxo pastel com esferas suaves e clima clarinho.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_ROUND, TRANS_ZOOM,
                BACKDROP_SPHERES, true, "#8FA3E8", "#C3CFF5", "#4A5FC1"),
        new Preset("Petróleo profundo", "Azul-petróleo escuro e fosco, ondas no fundo.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_CONDENSED, FOLDER_PANORAMA, TRANS_FADE,
                BACKDROP_WAVES, true, "#062A33", "#0D3D47", "#4FD1C5"),
        new Preset("Paisagem translúcida", "Céu de paisagem em gradiente, relógio grande translúcido.",
                SHAPE_SOFT, ICON_CURRENT, FONT_SYSTEM, FOLDER_PANORAMA, TRANS_FADE,
                BACKDROP_GRADIENT, true, "#16324A", "#23465F", "#BFE3F2"),
        new Preset("Mínimo escuro", "Quase nada: escuro, quadrado, sem distração.",
                SHAPE_SQUARE, ICON_CURRENT, FONT_CONDENSED, FOLDER_SQUARE, TRANS_NONE,
                BACKDROP_CURRENT, false, "#0A0D0B", "#151A17", "#D8D8D8"),
        new Preset("Azul geométrico", "Azul intenso com formas geométricas no fundo.",
                SHAPE_SOFT, ICON_CURRENT, FONT_CONDENSED, FOLDER_CURRENT, TRANS_SLIDE,
                BACKDROP_GEOMETRIC, true, "#0A2E7A", "#123E96", "#7FC4FF"),
        new Preset("Azul leve", "Azul leve sobre fundo escuro e pastas redondas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_SYSTEM, FOLDER_ROUND, TRANS_FADE,
                BACKDROP_CURRENT, false, "#0D1117", "#1A2230", "#4FC3F7"),
        new Preset("Pastel roxo", "Clima pastel azul/roxo com esferas suaves.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_ROUND, TRANS_ZOOM,
                BACKDROP_SPHERES, true, "#2A2A4A", "#3D3D66", "#B39DDB"),
        new Preset("Grafite direto", "Grafite direto e diferente, sem distração.",
                SHAPE_SOFT, ICON_CURRENT, FONT_CONDENSED, FOLDER_CURRENT, TRANS_FADE,
                BACKDROP_CURRENT, false, "#101014", "#1E1E26", "#FFD54F"),
        // Dark premium das referências de layout de 2026-12-23:
        // só a estética entra (fundo escuro quente, cartão fosco
        // sem linha de borda, coral/âmbar, hierarquia editorial,
        // respiro e curvas suaves); a separação/organização do
        // app continua a atual, sem misturar funções como nas
        // imagens. Mescláveis por peça como os demais.
        new Preset("Vidro coral", "Glassmorphic escuro e quente: cartões foscos, brilho coral e pastas panorâmicas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_PANORAMA, TRANS_CROSS,
                BACKDROP_WARM_GLOW, true, "#14100E", "#251B16", "#FF6B4A"),
        new Preset("Editorial grafite", "Minimalista editorial: grafite quente, âmbar contido, serifada e respiro.",
                SHAPE_SOFT, ICON_CURRENT, FONT_LORA, FOLDER_SQUARE, TRANS_FADE,
                BACKDROP_EDITORIAL, false, "#111110", "#1E1D1B", "#E8B04B"),
        new Preset("Dashboard modular", "Módulos escuros bem separados, grade discreta e acento coral direto.",
                SHAPE_SOFT, ICON_CURRENT, FONT_MANROPE, FOLDER_CURRENT, TRANS_SETTLE,
                BACKDROP_GRID, false, "#121110", "#1E1B18", "#FF7A45"),
        new Preset("Estúdio artístico", "Ateliê noturno: marrom quente, âmbar suave e capas panorâmicas.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_LORA, FOLDER_PANORAMA, TRANS_PAGE,
                BACKDROP_WARM_GLOW, true, "#17120F", "#28201A", "#F2A65A"),
        new Preset("Hub neomórfico", "Escuro macio de hub dividido: superfícies fundas, curvas amplas e coral vivo.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_ROUND, TRANS_EXPAND,
                BACKDROP_CURRENT, false, "#121417", "#20242B", "#FF5C39"),
        new Preset("Grade visual criativa", "Grade visual escura com violeta profundo e coral luminoso.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_PANORAMA, TRANS_DIAGONAL,
                BACKDROP_WARM_GLOW, true, "#100E14", "#201B2A", "#FF8A5B"),
        new Preset("Tinta e coral", "Preto de tinta, faixa editorial fosca e coral de destaque.",
                SHAPE_SOFT, ICON_CURRENT, FONT_LORA, FOLDER_CURRENT, TRANS_FADE,
                BACKDROP_EDITORIAL, false, "#0E0F11", "#1B1D20", "#FF7557"),
        new Preset("Noite âmbar", "Escuro quente de fim de tarde: âmbar, vidro fosco e relógio grande.",
                SHAPE_CURRENT, ICON_CURRENT, FONT_MANROPE, FOLDER_PANORAMA, TRANS_RISE,
                BACKDROP_WARM_GLOW, true, "#120D08", "#241910", "#FFB03A"),
    };

    /** Mudança manual de cor/foto/fundo: preset deixa de ser "o
     *  tema" e vira mescla do usuário (loja não marca ativo). */
    static void detachPreset(Context ctx) {
        detachPreset(ctx, false);
    }

    static void detachPreset(Context ctx, boolean keepGrading) {
        preset = -1;
        installedPresetId = "";
        if (!keepGrading) readyThemeGrading = false;
        save(ctx);
    }

    /** Aplica um preset inteiro (dimensões + paleta). A paleta passa
     *  pelo saveTheme normal do app. Preset com estampa desativa a
     *  imagem de fundo (arquivo/desfoque preservados), senão a foto
     *  esconde a estampa que a prévia mostrou; preset sem estampa
     *  mantém a imagem escolhida. */
    static void applyPreset(MainActivity host, int index) {
        if (index < 0 || index >= PRESETS.length) return;
        Preset p = PRESETS[index];
        shape = p.shape;
        iconStyle = ICON_CURRENT;
        font = p.font;
        folder = p.folder;
        transition = p.transition;
        backdrop = p.backdrop;
        splashClock = p.clock ? 1 : 0;
        preset = index;
        readyThemeGrading = true;
        // temas prontos acompanham a estetica VICTOR 001
        // (rodape ondulado/previa na capa/expansao) nas
        // cores e fonte do tema; mesclagem intacta: trocar
        // o estilo do menu depois nao desmonta o tema
        menuStyle = MenuChromePolicy.MENU_WAVE_FOOTER;
        installedFontId = "";
        installedPresetId = "";
        // installedIconPackId fica: ícones são dimensão independente,
        // o pacote em uso combina com o tema que acabou de aplicar
        if (backdrop != BACKDROP_CURRENT) {
            ThemePhotoController.deactivateBackgroundImage(host);
        }
        save(host);
        host.saveTheme(p.bg, p.surface, p.accent);
    }

    /** Mescla manual de uma dimensão: o preset deixa de ser "o tema"
     *  e vira combinação do usuário. Cada dimensão é independente:
     *  trocar só os ícones (dim 1) não mexe em forma/fonte/pastas/
     *  fundo/cores do tema aplicado, e trocar qualquer outra peça
     *  não reseta os ícones — o usuário troca de ícone à vontade,
     *  independente do tema. Só aplicar um tema pronto inteiro
     *  (applyPreset) traz o ícone dele, que pode ser trocado em
     *  seguida sem perder o resto do tema. */
    static void setDimension(MainActivity host, int which, int value) {
        switch (which) {
            case 0: shape = clamp(value, 0, 2); break;
            case 1: iconStyle = clamp(value, 0, ICON_MAX); break;
            case 2: font = clamp(value, 0, FONT_MAX);
                installedFontId = ""; break;
            case 3: folder = clamp(value, 0, 3); break;
            case 4: transition = clamp(value, 0, TRANS_MAX); break;
            case 5: backdrop = clamp(value, 0, BACKDROP_MAX); break;
            case 6: splashClock = clamp(value, 0, 1); break;
            case 7: setBackdropBlurLevel(clamp(value, 0, 1) == 1 ? 60 : 0); break;
            default: return;
        }
        // trocar o estilo de ícones (dimensão 1) não desmonta o tema
        // aplicado nem o pacote de ícones em uso: são dimensões
        // independentes e mescláveis; as demais viram mescla manual
        if (which != 1) {
            preset = -1;
            installedPresetId = "";
        }
        save(host);
    }

    /** Barra de desfoque do fundo: nível contínuo, vale para a
     *  estampa procedural e para a imagem de fundo, em qualquer tema. */
    static void setBackdropBlurLevel(int level) {
        backdropBlurLevel = clamp(level, 0, 100);
        backdropBlur = backdropBlurLevel > 0 ? 1 : 0;
    }

    /** Ajustes finos não desmontam o tema aplicado: são
     *  dimensões próprias, mescláveis com qualquer tema. */
    /** Estilo do popup nao desmonta o tema aplicado. */
    static void setPopupStyle(Context ctx, int style) {
        popupStyle = MenuChromePolicy.clampPopupStyle(style);
        save(ctx);
    }

    static void setMenuStyle(Context ctx, int style) {
        menuStyle = MenuChromePolicy.clampMenuStyle(style);
        save(ctx);
    }

    static void setNavIconPercent(Context ctx, int percent) {
        navIconPercent = VisualTuning.clampIconPercent(percent);
        save(ctx);
    }

    static void setTabIconPercent(Context ctx, int percent) {
        tabIconPercent = VisualTuning.clampIconPercent(percent);
        save(ctx);
    }

    static void setRecentIconPercent(Context ctx, int percent) {
        recentIconPercent = VisualTuning.clampIconPercent(percent);
        save(ctx);
    }

    static void setSaturationPercent(Context ctx, int percent) {
        saturationPercent =
                VisualTuning.clampSaturationPercent(percent);
        save(ctx);
    }

    static int dimensionValue(int which) {
        switch (which) {
            case 0: return shape;
            case 1: return iconStyle;
            case 2: return font;
            case 3: return folder;
            case 5: return backdrop;
            case 6: return splashClock;
            case 7: return backdropBlur;
            default: return transition;
        }
    }
}
