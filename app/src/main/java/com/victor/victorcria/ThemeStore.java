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
 * (download de fontes externas fica como evolução futura, para não
 * depender de rede nem de licença de terceiros nesta versão).
 */
final class ThemeStore {
    private ThemeStore() { }

    private static final String[][] DIMENSIONS = {
        {"Forma dos botões e cartões", "Atual arredondada", "Quadrada", "Suave"},
        {"Estilo de ícones", "Colorido atual", "Círculo", "Quadrado", "Linha fina", "Monocromático",
                "Vidro escuro", "Mono preto", "Pastel", "Fosco translúcido"},
        {"Fonte", "Sistema", "Serifada", "Monoespaçada", "Casual", "Cursiva", "Condensada"},
        {"Pastas", "Atual arredondada", "Quadradas", "Redondas", "Panorâmicas (fotos dentro)"},
        {"Transição de telas", "Atual (deslize + fade)", "Fade", "Deslize", "Zoom", "Sem animação"},
        {"Fundo da tela", "Atual", "Esferas suaves", "Gradiente de paisagem", "Geométrico", "Ondas translúcidas"},
        {"Tela de início", "Atual", "Relógio grande translúcido"},
        {"Desfoque da estampa de fundo", "Nítida", "Desfocada"},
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
            boolean active = Appearance.preset == i;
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
                boolean selected = Appearance.dimensionValue(dim) == value;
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
                    if (Appearance.dimensionValue(dim) == value) return;
                    Appearance.setDimension(host, dim, value);
                    host.render();
                    refresh.run();
                });
                row.addView(chip);
            }
            box.addView(row);
        }
        box.addView(host.text("Fontes desta versão são as do sistema Android (livres e já "
                + "no aparelho). Baixar fontes de sites gratuitos pode vir depois, "
                + "com licença conferida.", 12.0f, Ui.TEXT_DIM, false));
        // continuidade: depois da linha, as abas do app (como no menu ☰)
        MainMenuViews.addTabsSection(host, box, dismissDialog);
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
            if (preset.clock) {
                paint.setColor(ColorUtil.withAlpha(ink, 140));
                paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
                paint.setTextSize(17 * u);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("11:17", 50 * u, 20 * u, paint);
            }
            paint.setColor(surface);
            canvas.drawRoundRect(new RectF(4 * u, 4 * u, 96 * u, 22 * u),
                    radius(18, u), radius(18, u), paint);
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
            switch (preset.icon) {
                case Appearance.ICON_CIRCLE:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(accent);
                    canvas.drawCircle(cx, cy, r, paint);
                    break;
                case Appearance.ICON_SQUARE:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(accent);
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.15f, r * 0.15f, paint);
                    break;
                case Appearance.ICON_LINE:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1f, r * 0.28f));
                    paint.setColor(accent);
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.5f, r * 0.5f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    break;
                case Appearance.ICON_MONO:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(ink);
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.55f, r * 0.55f, paint);
                    break;
                case Appearance.ICON_GLASS_DARK:
                case Appearance.ICON_MONO_BLACK:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(preset.icon == Appearance.ICON_GLASS_DARK
                            ? 0xFF141A21 : 0xFF0A0A0A);
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.55f, r * 0.55f, paint);
                    paint.setColor(0x44FFFFFF);
                    canvas.drawRoundRect(new RectF(cx - r * 0.85f, cy - r * 0.85f,
                                    cx + r * 0.85f, cy - r * 0.1f),
                            r * 0.4f, r * 0.4f, paint);
                    break;
                case Appearance.ICON_PASTEL:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(ColorUtil.blend(accent, 0xFFFFFFFF, 0.55f));
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.55f, r * 0.55f, paint);
                    break;
                case Appearance.ICON_FROSTED:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(ColorUtil.withAlpha(
                            ColorUtil.blend(Color.parseColor(preset.surface), 0xFFFFFFFF, 0.35f), 200));
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.55f, r * 0.55f, paint);
                    break;
                default:
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(accent);
                    canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                            r * 0.55f, r * 0.55f, paint);
                    break;
            }
        }
    }
}
