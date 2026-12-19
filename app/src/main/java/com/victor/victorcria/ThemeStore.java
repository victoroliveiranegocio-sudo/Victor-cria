package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Loja interna de temas: temas prontos com prévia desenhada (aplicar
 * com um toque) e controles separados para mesclar cada dimensão da
 * aparência — forma dos botões, ícones, fonte, pastas e transição.
 * Tudo grátis e dentro do app; fontes são as do sistema Android
 * mais fontes livres embutidas no APK (OFL 1.1, sem rede — ver
 * FONTES-LICENCAS.md).
 */
final class ThemeStore {
    private ThemeStore() { }

    private static final String[][] DIMENSIONS = {
        {"Forma dos botões e cartões", "Atual arredondada", "Quadrada", "Suave"},
        {"Estilo de ícones (sem moldura)", "Colorido", "Colorido suave", "Colorido forte", "Linha fina", "Monocromático",
                "Vidro adaptativo", "Preto / branco", "Pastel", "Fosco translúcido"},
        {"Fonte", "Sistema", "Serifada", "Monoespaçada", "Casual", "Cursiva", "Condensada",
                "Manrope (embutida)", "Lora serifada (embutida)",
                "JetBrains Mono (embutida)", "Caveat manuscrita (embutida)"},
        {"Pastas", "Atual arredondada", "Quadradas", "Redondas", "Panorâmicas (fotos dentro)"},
        {"Transição de telas", "Atual (deslize + fade)", "Fade", "Deslize", "Zoom", "Sem animação"},
        {"Fundo da tela", "Do tema (sem estampa)", "Esferas suaves", "Gradiente de paisagem", "Geométrico", "Ondas translúcidas"},
        {"Tela de início", "Atual", "Relógio grande translúcido"},
    };

    static void show(MainActivity host) {
        Appearance.load(host);
        ScrollView scroll = new ElasticScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        scroll.addView(box);
        final AlertDialog[] dialogHolder = new AlertDialog[1];
        AlertDialog dialog = host.themedDialog()
                .setTitle("Loja de temas")
                .setView(scroll)
                .setNegativeButton("✕ Fechar", null)
                .show();
        dialogHolder[0] = dialog;
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            int y = scroll.getScrollY();
            build(host, box, refresh[0], () -> {
                if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            });
            // mesma ScrollView viva: só reposiciona visível e
            // instantâneo, sem nascer invisível (tela vazia)
            scroll.setAlpha(1.0f);
            scroll.scrollTo(0, y);
            scroll.post(() -> scroll.scrollTo(0, y));
        };
        refresh[0].run();
    }

    private static void build(MainActivity host, LinearLayout box, Runnable refresh, Runnable dismissDialog) {
        box.removeAllViews();
        box.addView(host.text("Temas prontos", 17.0f, Ui.TEXT, true));
        box.addView(host.text("Um toque aplica o visual inteiro. Depois você pode mesclar "
                + "ícones, fonte, forma e pastas do seu jeito, logo abaixo.",
                12.5f, Ui.TEXT_DIM, false));
        for (int i = 0; i < Appearance.PRESETS.length; i++) {
            final int idx = i;
            Appearance.Preset p = Appearance.PRESETS[i];
            boolean active = Appearance.preset == i && Appearance.installedPresetId.isEmpty();
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(0);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
            card.setBackground(host.roundedBg(active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
            PresetPreview preview = new PresetPreview(host, p);
            LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(host.dp(86), host.dp(86));
            pvLp.rightMargin = host.dp(12);
            card.addView(preview, pvLp);
            LinearLayout texts = new LinearLayout(host);
            texts.setOrientation(1);
            TextView name = host.text(p.name + (active ? "  ✓" : ""), 15.5f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT, true);
            texts.addView(name);
            texts.addView(host.text(p.desc, 12.0f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(8);
            card.setLayoutParams(cardLp);
            card.setOnClickListener(v -> {
                if (Appearance.preset == idx) return; // já ativo: sem render à toa
                Appearance.applyPreset(host, idx);
                host.render();
                host.toast("Tema aplicado: " + p.name);
                refresh.run();
            });
            box.addView(card);
        }

        addInstalledPresets(host, box, refresh);
        addMoreThemesButton(host, box, refresh, dismissDialog);

        box.addView(sectionTitle(host, "Mesclar do seu jeito"));
        box.addView(host.text("Cada escolha vale na hora e combina com qualquer tema. "
                + "Botões e cartões ficam nos mesmos lugares — só a forma muda.",
                12.5f, Ui.TEXT_DIM, false));
        for (int d = 0; d < DIMENSIONS.length; d++) {
            final int dim = d;
            box.addView(sectionTitle(host, DIMENSIONS[d][0]));
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(1);
            for (int o = 1; o < DIMENSIONS[d].length; o++) {
                final int value = o - 1;
                boolean selected = Appearance.dimensionValue(dim) == value
                        && !(dim == 5 && host.themePhotoActive)
                        && !(dim == 2 && !Appearance.installedFontId.isEmpty());
                Button chip = host.chip(DIMENSIONS[d][o], selected);
                chip.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                chip.setPadding(host.dp(16), 0, host.dp(16), 0);
                if (dim == 2) { // fonte: o próprio botão mostra a fonte
                    int saved = Appearance.font;
                    Appearance.font = value;
                    chip.setTypeface(Appearance.typeface(false));
                    Appearance.font = saved;
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.touchDp(44));
                lp.topMargin = host.dp(6);
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    if (dim == 5) {
                        // fundo: estampa/"do tema" troca a imagem de
                        // fundo (arquivo e desfoque ficam salvos)
                        if (!host.themePhotoActive
                                && Appearance.dimensionValue(dim) == value) return;
                        ThemePhotoController.deactivateBackgroundImage(host);
                        Appearance.setDimension(host, dim, value);
                        host.render();
                        refresh.run();
                        return;
                    }
                    if (Appearance.dimensionValue(dim) == value) return;
                    Appearance.setDimension(host, dim, value);
                    host.render();
                    refresh.run();
                });
                row.addView(chip);
            }
            box.addView(row);
            if (dim == 2) addInstalledFonts(host, box, refresh);
            if (dim == 5) addBackgroundImageControls(host, box, refresh, dismissDialog);
        }
        box.addView(host.text("Fontes embutidas (Manrope, Lora, JetBrains Mono e Caveat) "
                + "são livres, licença SIL Open Font License 1.1, e já vêm dentro do app "
                + "— sem baixar nada. As demais são as do sistema Android.",
                12.0f, Ui.TEXT_DIM, false));
        // continuidade: depois da linha, as abas do app (como no menu ☰)
        MainMenuViews.addTabsSection(host, box, dismissDialog);
    }


    /** Botão de ação "+ fontes": instalar do celular ou buscar online. */
    private static void addMoreThemesButton(MainActivity host, LinearLayout box,
                                            Runnable refresh, Runnable dismissDialog) {
        Button more = host.chip("+ fontes", false);
        more.setGravity(android.view.Gravity.CENTER);
        more.setPadding(host.dp(16), 0, host.dp(16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.touchDp(48));
        lp.topMargin = host.dp(14);
        more.setLayoutParams(lp);
        more.setContentDescription(host.accessibilityOn()
                ? "Adicionar temas e fontes: instalar do celular ou buscar online" : null);
        more.setOnClickListener(v -> host.themedDialog()
                .setTitle("+ fontes")
                .setMessage("Instale uma fonte (.ttf/.otf) ou um tema "
                        + "(.vctema/.json/.zip) baixado no celular, ou busque "
                        + "fontes livres online. O que você baixar online "
                        + "é instalado aqui dentro, com validação.")
                .setPositiveButton("Instalar do celular", (d, w) -> {
                    dismissDialog.run();
                    pickThemeFile(host);
                })
                .setNeutralButton("Buscar online", (d, w) -> {
                    dismissDialog.run();
                    SocialBrowser.openSocialUrl(host, "Google Fonts",
                            InstalledThemes.GOOGLE_FONTS_URL);
                })
                .setNegativeButton("Cancelar", null)
                .show());
        box.addView(more);
        box.addView(host.text("Fontes e temas instalados entram no backup "
                + "completo e voltam na restauração. Use só material de "
                + "licença livre.", 12.0f, Ui.TEXT_DIM, false));
    }

    private static void pickThemeFile(MainActivity host) {
        android.content.Intent intent =
                new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES, new String[]{
                "font/ttf", "font/otf", "application/x-font-ttf",
                "application/x-font-otf", "application/json",
                "application/zip", "application/octet-stream"});
        try {
            host.startActivityForResult(intent, MainActivity.REQ_INSTALL_THEME);
        } catch (Exception e) {
            host.toast("Nenhum seletor de arquivos encontrado no celular.");
            show(host);
        }
    }

    /** Temas instalados: mesmo cartão dos prontos, com remover. */
    private static void addInstalledPresets(MainActivity host, LinearLayout box,
                                            Runnable refresh) {
        java.util.List<InstalledThemes.InstalledPreset> installed =
                InstalledThemes.presets(host);
        if (installed.isEmpty()) return;
        box.addView(sectionTitle(host, "Temas instalados"));
        for (InstalledThemes.InstalledPreset p : installed) {
            boolean active = p.id.equals(Appearance.installedPresetId);
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(0);
            card.setGravity(android.view.Gravity.CENTER_VERTICAL);
            card.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
            card.setBackground(host.roundedBg(active ? Ui.SELECT : Ui.SURFACE_ALT, 18));
            Appearance.Preset previewPreset = new Appearance.Preset(p.name, p.desc,
                    p.shape, p.icon, p.font, p.folder, p.transition,
                    p.backdrop, p.clock, p.bg, p.surface, p.accent);
            PresetPreview preview = new PresetPreview(host, previewPreset);
            LinearLayout.LayoutParams pvLp =
                    new LinearLayout.LayoutParams(host.dp(86), host.dp(86));
            pvLp.rightMargin = host.dp(12);
            card.addView(preview, pvLp);
            LinearLayout texts = new LinearLayout(host);
            texts.setOrientation(1);
            texts.addView(host.text(p.name + (active ? "  ✓" : ""), 15.5f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT, true));
            texts.addView(host.text(p.desc, 12.0f,
                    active ? Ui.ACCENT_TEXT : Ui.TEXT_DIM, false));
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button remove = host.chip("Remover", false);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Remover tema instalado " + p.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Remover tema " + p.name + "?",
                    active ? "Ele está aplicado: o visual atual continua "
                            + "como mescla sua, só o tema sai da loja."
                            : "O tema sai da loja. Nada mais muda.",
                    () -> {
                        try {
                            InstalledThemes.removePreset(host, p);
                            host.toast("Tema removido: " + p.name);
                        } catch (Exception e) {
                            host.toast("Não consegui remover esse tema.");
                        }
                        host.render();
                        refresh.run();
                    }));
            card.addView(remove);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(8);
            card.setLayoutParams(cardLp);
            card.setOnClickListener(v -> {
                if (active) return;
                InstalledThemes.applyPreset(host, p);
                host.render();
                host.toast("Tema aplicado: " + p.name);
                refresh.run();
            });
            box.addView(card);
        }
    }

    /** Fontes instaladas na dimensão Fonte, com prévia e remover. */
    private static void addInstalledFonts(MainActivity host, LinearLayout box,
                                          Runnable refresh) {
        java.util.List<InstalledThemes.InstalledFont> installed =
                InstalledThemes.fonts(host);
        if (installed.isEmpty()) return;
        for (InstalledThemes.InstalledFont f : installed) {
            boolean selected = f.id.equals(Appearance.installedFontId);
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            Button chip = host.chip(f.name + " (instalada)", selected);
            chip.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(host.dp(16), 0, host.dp(16), 0);
            android.graphics.Typeface tf = InstalledThemes.typeface(host, f.id, false);
            if (tf != null) chip.setTypeface(tf);
            chip.setContentDescription(host.accessibilityOn()
                    ? "Usar fonte instalada " + f.name : null);
            chip.setOnClickListener(v -> {
                if (selected) return;
                Appearance.installedFontId = f.id;
                Appearance.preset = -1;
                Appearance.installedPresetId = "";
                Appearance.save(host);
                host.render();
                refresh.run();
            });
            row.addView(chip, new LinearLayout.LayoutParams(0, host.touchDp(44), 1.0f));
            Button remove = host.chip("Remover", false);
            LinearLayout.LayoutParams removeLp =
                    new LinearLayout.LayoutParams(-2, host.touchDp(44));
            removeLp.leftMargin = host.dp(6);
            remove.setLayoutParams(removeLp);
            remove.setContentDescription(host.accessibilityOn()
                    ? "Remover fonte instalada " + f.name : null);
            remove.setOnClickListener(v -> confirmRemove(host,
                    "Remover fonte " + f.name + "?",
                    selected ? "Ela está em uso: o app volta para a fonte "
                            + "do sistema."
                            : "A fonte sai da loja. Nada mais muda.",
                    () -> {
                        try {
                            InstalledThemes.removeFont(host, f);
                            host.toast("Fonte removida: " + f.name);
                        } catch (Exception e) {
                            host.toast("Não consegui remover essa fonte.");
                        }
                        host.render();
                        refresh.run();
                    }));
            row.addView(remove);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = host.dp(6);
            row.setLayoutParams(rowLp);
            box.addView(row);
        }
    }

    private static void confirmRemove(MainActivity host, String title,
                                      String message, Runnable action) {
        host.themedDialog().setTitle(title).setMessage(message)
                .setPositiveButton("Remover", (d, w) -> action.run())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Fundo com imagem da galeria + barra de desfoque logo abaixo,
     *  valendo para qualquer tema (e para a estampa também). */
    private static void addBackgroundImageControls(MainActivity host, LinearLayout box,
                                                   Runnable refresh, Runnable dismissDialog) {
        boolean imageActive = host.themePhotoActive;
        boolean hasSaved = host.store.hasThemePhoto();
        Button gallery = host.chip(imageActive
                ? "🖼️ Imagem da galeria (em uso) — trocar"
                : "🖼️ Imagem da galeria como fundo", imageActive);
        gallery.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        gallery.setPadding(host.dp(16), 0, host.dp(16), 0);
        LinearLayout.LayoutParams galleryLp =
                new LinearLayout.LayoutParams(-1, host.touchDp(44));
        galleryLp.topMargin = host.dp(6);
        gallery.setLayoutParams(galleryLp);
        gallery.setContentDescription(host.accessibilityOn()
                ? "Escolher imagem da galeria como fundo" : null);
        gallery.setOnClickListener(v -> {
            dismissDialog.run();
            ThemePhotoController.pickBackgroundImage(host);
        });
        box.addView(gallery);
        if (hasSaved && !imageActive) {
            Button saved = host.chip("Usar a imagem de fundo salva", false);
            saved.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            saved.setPadding(host.dp(16), 0, host.dp(16), 0);
            LinearLayout.LayoutParams savedLp =
                    new LinearLayout.LayoutParams(-1, host.touchDp(44));
            savedLp.topMargin = host.dp(6);
            saved.setLayoutParams(savedLp);
            saved.setOnClickListener(v -> {
                ThemePhotoController.useSavedBackgroundImage(host);
                refresh.run();
            });
            box.addView(saved);
        }
        box.addView(host.text(imageActive
                ? "A imagem fica atrás de tudo, em qualquer tema. Trocar de tema não a perde; escolher uma estampa acima troca o fundo (a imagem continua salva)."
                : "Ou escolha uma imagem da galeria: ela vira o fundo em qualquer tema, sem mudar as cores do tema.",
                12.0f, Ui.TEXT_DIM, false));
        // barra de nível de desfoque do fundo (imagem ou estampa)
        final android.widget.TextView blurLabel = host.text(
                blurLabelText(Appearance.backdropBlurLevel), 14.0f, Ui.TEXT, true);
        blurLabel.setPadding(0, host.dp(14), 0, host.dp(2));
        box.addView(blurLabel);
        android.widget.SeekBar bar = new android.widget.SeekBar(host);
        bar.setMax(100);
        bar.setProgress(Appearance.backdropBlurLevel);
        bar.setContentDescription(host.accessibilityOn()
                ? "Nível de desfoque do fundo" : null);
        final boolean[] tracking = {false};
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                blurLabel.setText(blurLabelText(prog));
                // ajuste por acessibilidade/teclado (sem arrastar) também aplica
                if (user && !tracking[0]) {
                    sb.removeCallbacks(null);
                    sb.postDelayed(() -> ThemePhotoController.setBackgroundBlurLevel(host, sb.getProgress()), 350L);
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { tracking[0] = true; }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                tracking[0] = false;
                // aplica ao soltar: arrastar não redecodifica a foto
                // nem redesenha a estampa a cada pixel do dedo
                ThemePhotoController.setBackgroundBlurLevel(host, sb.getProgress());
            }
        });
        box.addView(bar);
    }

    private static String blurLabelText(int level) {
        return level <= 0 ? "Desfoque do fundo: nítido"
                : "Desfoque do fundo: " + level + "%";
    }

    private static TextView sectionTitle(MainActivity host, String title) {
        TextView t = host.text(title, 15.0f, Ui.TEXT, true);
        t.setPadding(0, host.dp(18), 0, host.dp(2));
        return t;
    }

    /** Miniatura desenhada do preset: fundo, barra, botão, pasta e
     *  ícones nas formas/cores daquele tema. */
    static final class PresetPreview extends View {
        private final Appearance.Preset preset;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PresetPreview(Context ctx, Appearance.Preset preset) {
            super(ctx);
            this.preset = preset;
        }

        private float radius(int base, float scale) {
            int saved = Appearance.shape;
            Appearance.shape = preset.shape;
            int r = Appearance.radiusFor(base);
            Appearance.shape = saved;
            return Math.min(r, 40) * scale;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float u = w / 100f;
            int bg = Color.parseColor(preset.bg);
            int surface = Color.parseColor(preset.surface);
            int accent = Color.parseColor(preset.accent);
            boolean light = ColorUtil.luminance(bg) > 0.55f;
            int ink = light ? 0xFF1A1A1A : Color.WHITE;
            // fundo + barra do topo
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(bg);
            canvas.drawRoundRect(new RectF(0, 0, w, h), 12 * u, 12 * u, paint);
            // fundo procedural do preset na miniatura
            if (preset.backdrop == Appearance.BACKDROP_SPHERES) {
                paint.setColor(ColorUtil.withAlpha(accent, 90));
                canvas.drawCircle(78 * u, 26 * u, 30 * u, paint);
                paint.setColor(ColorUtil.withAlpha(accent, 60));
                canvas.drawCircle(16 * u, 62 * u, 24 * u, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GRADIENT
                    || preset.backdrop == Appearance.BACKDROP_WAVES) {
                paint.setColor(ColorUtil.withAlpha(accent, 70));
                android.graphics.Path hill = new android.graphics.Path();
                hill.moveTo(0, 72 * u);
                hill.cubicTo(30 * u, 58 * u, 60 * u, 82 * u, 100 * u, 66 * u);
                hill.lineTo(100 * u, 100 * u);
                hill.lineTo(0, 100 * u);
                hill.close();
                canvas.drawPath(hill, paint);
            } else if (preset.backdrop == Appearance.BACKDROP_GEOMETRIC) {
                paint.setColor(ColorUtil.withAlpha(accent, 80));
                android.graphics.Path tri = new android.graphics.Path();
                tri.moveTo(8 * u, 100 * u);
                tri.lineTo(52 * u, 46 * u);
                tri.lineTo(94 * u, 100 * u);
                tri.close();
                canvas.drawPath(tri, paint);
            }
            paint.setColor(surface);
            canvas.drawRoundRect(new RectF(4 * u, 4 * u, 96 * u, 22 * u),
                    radius(18, u), radius(18, u), paint);
            if (preset.clock) {
                paint.setColor(ColorUtil.withAlpha(ink, 140));
                paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
                paint.setTextSize(17 * u);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("11:17", 50 * u, 20 * u, paint);
            }
            // ícones da barra conforme o estilo
            drawIcon(canvas, 13 * u, 13 * u, 6 * u, accent, ink);
            drawIcon(canvas, 87 * u, 13 * u, 6 * u, accent, ink);
            // pasta conforme a forma
            float folderR = preset.folder == Appearance.FOLDER_SQUARE ? 3 * u
                    : preset.folder == Appearance.FOLDER_ROUND ? 18 * u : 10 * u;
            paint.setColor(accent);
            if (preset.folder == Appearance.FOLDER_PANORAMA) {
                canvas.drawRoundRect(new RectF(8 * u, 30 * u, 92 * u, 58 * u),
                        folderR, folderR, paint);
                paint.setColor(surface);
                for (int k = 0; k < 3; k++) {
                    float x = (12 + k * 27) * u;
                    canvas.drawRoundRect(new RectF(x, 34 * u, x + 23 * u, 54 * u),
                            4 * u, 4 * u, paint);
                }
            } else {
                canvas.drawRoundRect(new RectF(8 * u, 30 * u, 52 * u, 66 * u),
                        folderR, folderR, paint);
                paint.setColor(surface);
                canvas.drawRoundRect(new RectF(58 * u, 30 * u, 92 * u, 46 * u),
                        folderR, folderR, paint);
                canvas.drawRoundRect(new RectF(58 * u, 50 * u, 92 * u, 66 * u),
                        folderR, folderR, paint);
            }
            // botão principal na forma do tema + texto na fonte do tema
            paint.setColor(accent);
            canvas.drawRoundRect(new RectF(8 * u, 74 * u, 92 * u, 92 * u),
                    radius(18, u), radius(18, u), paint);
            int savedFont = Appearance.font;
            Appearance.font = preset.font;
            paint.setTypeface(Appearance.typeface(true));
            Appearance.font = savedFont;
            paint.setColor(ColorUtil.luminance(accent) > 0.55f ? Color.BLACK : Color.WHITE);
            paint.setTextSize(11 * u);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Aa", 50 * u, 87 * u, paint);
        }

        private void drawIcon(Canvas canvas, float cx, float cy, float r, int accent, int ink) {
            // prévia com o glifo de verdade, sem moldura, no estilo
            // do preset (o mesmo desenho que o app inteiro usa)
            int savedStyle = Appearance.iconStyle;
            int savedBg = Ui.BG;
            Appearance.iconStyle = preset.icon;
            Ui.BG = Color.parseColor(preset.bg);
            android.graphics.drawable.Drawable d =
                    AppIcons.forGlyph(AppIcons.PALETTE, Math.round(r * 2.6f), Ui.BG);
            int half = Math.round(r * 1.3f);
            d.setBounds(Math.round(cx) - half, Math.round(cy) - half,
                    Math.round(cx) + half, Math.round(cy) + half);
            d.draw(canvas);
            Appearance.iconStyle = savedStyle;
            Ui.BG = savedBg;
        }
    }
}
