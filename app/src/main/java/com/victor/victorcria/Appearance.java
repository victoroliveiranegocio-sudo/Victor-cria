package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

/** Aparência do app: temas separados, uma escolha ativa
 *  (bases / temas do Victor / tema do usuário, ver UiPalette)
 *  + fonte, pacote de ícones, desfoque da imagem de
 *  fundo, tamanho dos ícones, estilo das pastas e transição
 *  de telas (estas duas restauradas na 3.48.4 a pedido dele:
 *  as chaves antigas "folder"/"transition" voltam a valer).
 *  Forma/estampa/relógio/preset/cores rápidas continuam fora:
 *  chaves antigas salvas/backup são ignoradas na leitura.
 *
 *  Persistido em SharedPreferences própria ("victorcria_aparencia").
 *  Sem "ui_modo" salvo, cai no Estilo A (padrão atual), qualquer
 *  que fosse o glass_mode antigo. */
final class Appearance {
    private Appearance() { }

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

    // estilo das pastas (restaurado na 3.48.4; valores antigos)
    static final int FOLDER_CURRENT = 0;  // atual arredondada
    static final int FOLDER_SQUARE = 1;   // quadradas
    static final int FOLDER_ROUND = 2;    // redondas
    static final int FOLDER_PANORAMA = 3; // panorâmicas: 4 fotos em faixa
    static final int FOLDER_MAX = FOLDER_PANORAMA;

    // transição de telas (restaurada na 3.48.4; valores antigos)
    static final int TRANS_CURRENT = 0;   // deslize + fade (atual)
    static final int TRANS_FADE = 1;
    static final int TRANS_SLIDE = 2;
    static final int TRANS_ZOOM = 3;
    static final int TRANS_NONE = 4;
    static final int TRANS_RISE = 5;      // subir suave
    static final int TRANS_VERTICAL = 6;  // deslize vertical
    static final int TRANS_EXPAND = 7;    // expandir do centro
    static final int TRANS_CROSS = 8;     // esmaecer cruzado
    static final int TRANS_DIAGONAL = 9;  // deslize diagonal
    static final int TRANS_PAGE = 10;     // virar página
    static final int TRANS_SETTLE = 11;   // assentar suave
    static final int TRANS_IRIS = 12;     // íris
    static final int TRANS_MAX = TRANS_IRIS;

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

    static int iconStyle = ICON_CURRENT;
    static int font = FONT_SYSTEM;
    static int folder = FOLDER_CURRENT;
    static int transition = TRANS_CURRENT;
    // velocidades das animações por categoria (Motion.CAT_*),
    // percentual 50..200, padrão 100 (1x) em tudo; a geral
    // multiplica as outras. Persistidas e no backup.
    static final String[] MOTION_SPEED_KEYS = {
            "mov_geral", "mov_janelas", "mov_telas",
            "mov_imagem", "mov_prancheta"};
    // caminho unico (3.52.0): modo claro/escuro da
    // identidade dele; foto propria predomina quando ativa.
    // themeSource/uiMode/victorGradient ficam so como legado
    // salvo/backup p/ migracao, nao mandam mais na cor.
    static boolean darkMode = true;
    // desfoque real das janelas flutuantes (padrao DRAWING V):
    // 0-100%, padrao 70%, sombra desfocada 50% atras
    static int popupBlur = 70;
    static int clampPopupBlur(int v) {
        return Math.max(0, Math.min(100, v));
    }
    static int themeSource = UiPalette.SOURCE_BASE;
    // base de interface escolhida (UiPalette.UI_* 0..2;
    // 3 = imagem, legado que migra p/ SOURCE_IMAGE)
    static int uiMode = UiPalette.UI_ESTILO_A;
    // tema do Victor escolhido (VictorGradients); só veste
    // o app quando a fonte ativa é SOURCE_VICTOR
    static int victorGradient = 0;

    static int backdropBlur = 0; // legado: 1 = desfoque ligado (sincronizado com o nível)
    static int backdropBlurLevel = 0; // nível contínuo 0..100 do desfoque da imagem de fundo
    // ajustes finos da loja: tamanho dos icones
    static int navIconPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    static int tabIconPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    // estilos de botões da loja (ButtonStyle): estilo, forma,
    // tamanho e largura — dimensão própria, veste qualquer
    // fonte de tema ativa sem mesclar com ela; ícone direto
    // no botão, sem tile atrás (2026-12-26)
    static int buttonStyle = ButtonStyle.ATUAL;
    static int buttonShape = ButtonStyle.SHAPE_SQUARE;
    static int buttonSizePercent = ButtonStyle.SIZE_DEFAULT;
    static int buttonWidthPercent = ButtonStyle.WIDTH_DEFAULT;
    static int buttonHeightPercent = ButtonStyle.HEIGHT_DEFAULT;
    static int buttonTransparencyPercent =
            ButtonStyle.TRANSPARENCY_DEFAULT;
    static int buttonIconPercent = ButtonStyle.ICON_DEFAULT;
    // fonte instalada pelo usuário ("+ fontes"): ID no registro
    // de InstalledThemes; vazio = nenhuma. installedFontId manda
    // sobre o valor numérico de font enquanto existir no aparelho
    // refinamento 3.51.0: pastas grade/detalhada, borda do
    // perfil (0 = acento do tema) e opacidade da foto do
    // tema do usuario (0..100)
    static final int FOLDER_VIEW_GRADE = 0;
    static final int FOLDER_VIEW_DETALHADA = 1;
    static int folderViewMode = FOLDER_VIEW_GRADE;
    static int profileBorderColor = 0;
    static int themePhotoOpacity = 100;
    static String installedFontId = "";
    // sem color grading/mescla analoga: superficies
    // neutras do modo claro/noturno
    // pacote de ícones instalado em uso ("+ ícones"): dimensão
    // INDEPENDENTE e mesclável — combina com qualquer tema aplicado;
    // trocar de tema não troca os ícones e trocar os ícones não
    // desmonta o tema (critério do usuário). Vazio = padrao
    // monocromatico branco/preto (sem neon); pacote aplicado
    // continua mandando e o gerado so vale se ele escolher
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
        if (loaded) {
            // troca de modo: pre-carrega o conjunto gerado do
            // novo modo fora da UI (dedupe por conjunto)
            InstalledIconPacks.prewarmGeneratedAsync();
            return;
        }
        try {
            SharedPreferences p = prefs(ctx);
            // migração 3.48.0: sem ui_modo salvo cai no Estilo A,
            // independente de glass_mode/shape/backdrop/
            // splash_clock/preset antigos (ignorados);
            // folder/transition antigos voltam a valer (3.48.4)
            uiMode = UiPalette.clampMode(
                    p.getInt("ui_modo", UiPalette.UI_ESTILO_A));
            victorGradient = VictorGradients.clampIndex(
                    p.getInt("tema_victor_gradiente", 0));
            // migração 3.48.3: sem tema_fonte salvo, a
            // escolha única equivalente ao estado antigo
            themeSource = UiPalette.resolveSource(
                    p.getInt("tema_fonte", -1), uiMode);
            // migracao 3.52.0: sem modo salvo, branco frio
            // vira claro e todo o resto vira escuro lembrado;
            // foto propria ativa continua predominando e
            // trocar o modo nao perde a foto
            darkMode = p.contains("modo_escuro")
                    ? p.getBoolean("modo_escuro", true)
                    : UiPalette.migrateDark(themeSource, uiMode);
            popupBlur = clampPopupBlur(
                    p.getInt("janela_desfoque", 70));
            if (uiMode == UiPalette.UI_IMAGEM_FUNDO) {
                uiMode = UiPalette.UI_ESTILO_A; // base lembrada
            }
            iconStyle = ICON_CURRENT; // legado 1..13 migra p/ o único
            font = clamp(p.getInt("font", FONT_SYSTEM), 0, FONT_MAX);
            folder = clamp(p.getInt("folder", FOLDER_CURRENT),
                    0, FOLDER_MAX);
            transition = clamp(p.getInt("transition", TRANS_CURRENT),
                    0, TRANS_MAX);
            for (int c = 0; c < Motion.CAT_COUNT; c++) {
                Motion.setSpeedPercent(c,
                        p.getInt(MOTION_SPEED_KEYS[c], 100));
            }
            installedFontId = safeId(p.getString("font_installed_id", ""));
            installedIconPackId = safeId(p.getString("icon_pack_installed_id", ""));
            // correcao 3.51.2 (print do Victor): o pacote
            // vermelho salvo continuava mandando por cima do
            // monocromatico branco/preto pedido, com tile
            // quadrado no rodape e na tela inicial. O pedido
            // vence agora: desativa a escolha salva uma vez
            // (o pacote continua instalado na loja para ele
            // escolher depois; se escolher de novo, fica) e
            // volta o estilo de botao ao vidro fosco atual,
            // sem quadradinho colorido atras do icone.
            // pacote gerado Suave/Neon saiu do caminho (neon/
            // tile): escolha salva dele volta ao mono padrao;
            // cartoon e instalaveis continuam respeitados
            if (MonoIconPolicy.useGeneratedPack(
                    installedIconPackId)) {
                installedIconPackId = "";
                p.edit().putString("icon_pack_installed_id", "")
                        .apply();
            }
            boolean monoV3512 = !p.getBoolean(
                    "icones_mono_v3512", false);
            if (monoV3512) {
                installedIconPackId = "";
                p.edit().putBoolean("icones_mono_v3512", true)
                        .putString("icon_pack_installed_id", "")
                        .apply();
            }
            backdropBlur = clamp(p.getInt("backdrop_blur", 0), 0, 1);
            // migração: quem tinha o liga/desliga ganha o
            // nível equivalente na barra (60%); nível salvo manda
            backdropBlurLevel = clamp(p.getInt("backdrop_blur_level",
                    backdropBlur == 1 ? 60 : 0), 0, 100);
            backdropBlur = backdropBlurLevel > 0 ? 1 : 0;
            navIconPercent = VisualTuning.clampIconPercent(
                    p.getInt("nav_icon_percent",
                            VisualTuning.ICON_DEFAULT_PERCENT));
            tabIconPercent = VisualTuning.clampIconPercent(
                    p.getInt("tab_icon_percent",
                            VisualTuning.ICON_DEFAULT_PERCENT));
            // estilos de botao que brigavam com a identidade
            // (vidro claro/pastel/neon) sairam: so o vidro do
            // caminho unico; tamanho/forma continuam
            buttonStyle = ButtonStyle.ATUAL;
            if (monoV3512) {
                // junto da desativacao do pacote acima: sem
                // estilo de quadradinho colorido salvo
                buttonStyle = ButtonStyle.ATUAL;
                buttonShape = ButtonStyle.SHAPE_SQUARE;
                p.edit().putInt("botao_estilo", buttonStyle)
                        .putInt("botao_forma", buttonShape)
                        .apply();
            }
            buttonShape = ButtonStyle.clampShape(
                    p.getInt("botao_forma", ButtonStyle.SHAPE_SQUARE));
            buttonSizePercent = ButtonStyle.clampSize(
                    p.getInt("botao_tamanho", ButtonStyle.SIZE_DEFAULT));
            buttonWidthPercent = ButtonStyle.clampWidth(
                    p.getInt("botao_largura", ButtonStyle.WIDTH_DEFAULT));
            buttonHeightPercent = ButtonStyle.clampHeight(
                    p.getInt("botao_altura", ButtonStyle.HEIGHT_DEFAULT));
            buttonTransparencyPercent =
                    ButtonStyle.clampTransparency(p.getInt(
                            "botao_transparencia",
                            ButtonStyle.TRANSPARENCY_DEFAULT));
            folderViewMode = clamp(p.getInt("pastas_visao", FOLDER_VIEW_GRADE), 0, 1);
            profileBorderColor = p.getInt("perfil_borda_cor", 0);
            themePhotoOpacity = clamp(p.getInt("tema_foto_opacidade", 100), 0, 100);
            buttonIconPercent = ButtonStyle.clampIcon(
                    p.getInt("botao_icone", ButtonStyle.ICON_DEFAULT));
            buttonStyle = ButtonStyle.ATUAL;
            loaded = true;
            InstalledIconPacks.prewarmGeneratedAsync();
        } catch (Exception ignored) {
            // preferência corrompida: mantém o visual atual, não trava
        }
    }

    /** Relê as preferências (ex.: após restaurar backup no mesmo processo). */
    static void reload(Context ctx) { loaded = false; load(ctx); }

    static void save(Context ctx) {
        try {
            prefs(ctx).edit()
                    .putBoolean("modo_escuro", darkMode)
                    .putInt("janela_desfoque", popupBlur)
                    .putInt("ui_modo", uiMode)
                    .putInt("tema_fonte", themeSource)
                    .putInt("tema_victor_gradiente", victorGradient)
                    .putInt("icon", iconStyle)
                    .putInt("font", font)
                    .putInt("folder", folder)
                    .putInt("transition", transition)
                    .putInt(MOTION_SPEED_KEYS[Motion.CAT_GERAL],
                            Motion.speedPercent(Motion.CAT_GERAL))
                    .putInt(MOTION_SPEED_KEYS[Motion.CAT_JANELAS],
                            Motion.speedPercent(Motion.CAT_JANELAS))
                    .putInt(MOTION_SPEED_KEYS[Motion.CAT_TELAS],
                            Motion.speedPercent(Motion.CAT_TELAS))
                    .putInt(MOTION_SPEED_KEYS[Motion.CAT_IMAGEM],
                            Motion.speedPercent(Motion.CAT_IMAGEM))
                    .putInt(MOTION_SPEED_KEYS[Motion.CAT_PRANCHETA],
                            Motion.speedPercent(
                                    Motion.CAT_PRANCHETA))
                    .putInt("backdrop_blur", backdropBlur)
                    .putInt("backdrop_blur_level", backdropBlurLevel)
                    .putInt("nav_icon_percent", navIconPercent)
                    .putInt("tab_icon_percent", tabIconPercent)
                    .putInt("botao_estilo", buttonStyle)
                    .putInt("botao_forma", buttonShape)
                    .putInt("botao_tamanho", buttonSizePercent)
                    .putInt("botao_largura", buttonWidthPercent)
                    .putInt("botao_altura", buttonHeightPercent)
                    .putInt("botao_transparencia",
                            buttonTransparencyPercent)
                    .putInt("botao_icone", buttonIconPercent)
                    .putInt("pastas_visao", folderViewMode)
                    .putInt("perfil_borda_cor", profileBorderColor)
                    .putInt("tema_foto_opacidade", themePhotoOpacity)
                    .putString("font_installed_id", installedFontId)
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

    /** Raio de canto (dp): degrau único do sistema visual
     *  (Design) — cartão 28, folha/popup 26–32, sem dimensão
     *  de forma na loja. */
    static int radiusFor(int baseDp) {
        if (baseDp <= 0) return 0;
        return Design.radiusTier(baseDp);
    }

    /** Raio de canto das capas de pasta por estilo: atual é o
     *  cartão grande de hoje, quadrada quase reta, redonda bem
     *  curva e panorâmica no degrau grande. */
    static int folderRadiusDp() {
        switch (folder) {
            case FOLDER_SQUARE: return 6;
            case FOLDER_ROUND: return 44;
            case FOLDER_PANORAMA: return Design.RADIUS_L;
            default: return Design.CARD_LARGE_DP;
        }
    }

    static boolean folderPanorama() {
        return folder == FOLDER_PANORAMA;
    }

    /** Estilo das pastas: dimensão própria, veste qualquer
     *  fonte de tema ativa sem mesclar com ela. */
    static void setFolder(Context ctx, int value) {
        folder = clamp(value, 0, FOLDER_MAX);
        save(ctx);
    }

    /** Estilo/forma/tamanho/largura dos botões: dimensão
     *  própria da loja, vale no app inteiro pela fábrica
     *  comum, sem mesclar fontes de tema. */
    static void setButtonStyle(Context ctx, int value) {
        // estilo unico do caminho de cor; valor antigo salvo
        // ou de backup nao revive estilo sobrevivente
        buttonStyle = ButtonStyle.ATUAL;
        save(ctx);
    }

    /** Modo claro/escuro da identidade. Nao perde foto
     *  propria: com foto ativa ela continua predominando. */
    static void setDarkMode(Context ctx, boolean dark) {
        darkMode = dark;
        uiMode = dark ? UiPalette.UI_ESTILO_A
                : UiPalette.UI_BRANCO_FRIO;
        if (themeSource != UiPalette.SOURCE_IMAGE) {
            themeSource = UiPalette.SOURCE_BASE;
        }
        save(ctx);
    }

    static void setPopupBlur(Context ctx, int value) {
        popupBlur = clampPopupBlur(value);
        save(ctx);
    }

    static void setButtonShape(Context ctx, int value) {
        buttonShape = ButtonStyle.clampShape(value);
        save(ctx);
    }

    static void setButtonSizePercent(Context ctx, int value) {
        buttonSizePercent = ButtonStyle.clampSize(value);
        save(ctx);
    }

    static void setButtonWidthPercent(Context ctx, int value) {
        buttonWidthPercent = ButtonStyle.clampWidth(value);
        save(ctx);
    }

    static void setButtonHeightPercent(Context ctx, int value) {
        buttonHeightPercent = ButtonStyle.clampHeight(value);
        save(ctx);
    }

    static void setButtonTransparencyPercent(
            Context ctx, int value) {
        buttonTransparencyPercent =
                ButtonStyle.clampTransparency(value);
        save(ctx);
    }

    static void setButtonIconPercent(Context ctx, int value) {
        buttonIconPercent = ButtonStyle.clampIcon(value);
        save(ctx);
    }

    /** Transição de telas: dimensão própria, idem. */
    static void setTransition(Context ctx, int value) {
        transition = clamp(value, 0, TRANS_MAX);
        save(ctx);
    }

    /** Velocidade de uma categoria de animação (Motion.CAT_*):
     *  vale na hora no app inteiro e persiste. */
    static void setMotionSpeed(Context ctx, int category,
                               int percent) {
        Motion.setSpeedPercent(category, percent);
        save(ctx);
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

    /** Legado: base antiga vira claro (branco frio) ou
     *  escuro (resto) da identidade unica. */
    static void setBaseUi(Context ctx, int mode) {
        int m = UiPalette.clampMode(mode);
        if (m == UiPalette.UI_IMAGEM_FUNDO) {
            setImageTheme(ctx);
            return;
        }
        setDarkMode(ctx, m != UiPalette.UI_BRANCO_FRIO);
    }

    /** Legado: ui_modo 3 = tema de imagem, resto = base. */
    static void setUiMode(Context ctx, int mode) {
        setBaseUi(ctx, mode);
    }

    /** Legado: temas do Victor (gradientes) sairam do
     *  caminho unico; atalho antigo cai no escuro, sem
     *  quebrar backup nem atalho salvo. */
    static void setVictorTheme(Context ctx, int index) {
        victorGradient = VictorGradients.clampIndex(index);
        setDarkMode(ctx, true);
    }

    /** Tema do usuário: o wallpaper selecionado ambienta tudo. */
    static void setImageTheme(Context ctx) {
        themeSource = UiPalette.SOURCE_IMAGE;
        save(ctx);
    }

    /** Sai do tema do usuário (imagem removida): volta à
     *  base de interface lembrada. */
    static void leaveImageTheme(Context ctx) {
        if (themeSource == UiPalette.SOURCE_IMAGE) {
            themeSource = UiPalette.SOURCE_BASE;
            save(ctx);
        }
    }

    /** Barra de desfoque do fundo: nível contínuo, vale para a
     *  estampa procedural e para a imagem de fundo, em qualquer tema. */
    static void setBackdropBlurLevel(int level) {
        backdropBlurLevel = clamp(level, 0, 100);
        backdropBlur = backdropBlurLevel > 0 ? 1 : 0;
    }

    /** Ajustes finos não desmontam o tema aplicado: são
     *  dimensões próprias, mescláveis com qualquer tema. */
    static void setNavIconPercent(Context ctx, int percent) {
        navIconPercent = VisualTuning.clampIconPercent(percent);
        save(ctx);
    }

    static void setTabIconPercent(Context ctx, int percent) {
        tabIconPercent = VisualTuning.clampIconPercent(percent);
        save(ctx);
    }

}
