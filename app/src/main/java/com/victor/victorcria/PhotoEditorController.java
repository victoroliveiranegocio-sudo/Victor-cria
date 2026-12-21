package com.victor.victorcria;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Editor de fotos interno estilo Lightroom Mobile: camada sobre
 *  o visualizador (fechar volta para ele), prévia reduzida com
 *  reaplicação em segundo plano, abas Presets|Luz|Cor|Efeitos,
 *  antes/depois ao segurar, presets .xmp importáveis e salvar
 *  como cópia nova na mesma pasta (original intacto). */
final class PhotoEditorController {
    static final int REQ_PICK_XMP = 1022;
    private static final int PREVIEW_SIZE = 720;
    // bitmap temporário bem leve só para ver a edição em tempo
    // real enquanto arrasta; a imagem de verdade (resolução
    // cheia) só é processada ao salvar a cópia
    private static final int DRAG_SIZE = 256;
    private static final int EXPORT_SIZE = 6000;

    private final MainActivity host;
    boolean open = false;
    private Store.Topic topic;
    private Store.ImageItem image;
    private FrameLayout overlay;
    private ImageView previewView;
    private ProgressBar progress;
    private LinearLayout panel;
    private final PhotoAdjust adjust = new PhotoAdjust();
    private Bitmap previewBase;
    private Bitmap dragBase;
    private volatile boolean dragging = false;
    private Bitmap previewShown;
    private boolean shownIsLight = false;
    private volatile boolean lightOnce = false;
    private boolean fullAfterLight = false;
    private int generation = 0;
    private int loadGeneration = 0;
    private int curveChannel = 0; // 0 RGB, 1 R, 2 G, 3 B
    private WhiteBalancePadView wbPad;
    private SeekBar tempBar;
    private TextView tempValue;
    private SeekBar tintBar;
    private TextView tintValue;
    private String section = "Presets";
    private List<XmpPreset> presets = new ArrayList<>();
    private String activePreset = "";

    PhotoEditorController(MainActivity host) {
        this.host = host;
    }

    void open(Store.Topic topic, Store.ImageItem image) {
        if (image == null) return;
        this.topic = topic;
        this.image = image;
        adjust.reset();
        activePreset = "";
        section = "Presets";
        open = true;
        build();
        loadPreview();
    }

    void close() {
        open = false;
        generation++;
        loadGeneration++;
        if (overlay != null && overlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlay.getParent()).removeView(overlay);
        }
        overlay = null;
        // recicla cada bitmap uma vez só (leve pode ser alias)
        Bitmap[] bitmaps = {previewShown, previewBase, dragBase};
        for (int i = 0; i < bitmaps.length; i++) {
            if (bitmaps[i] == null) continue;
            boolean dup = false;
            for (int j = 0; j < i; j++) {
                if (bitmaps[j] == bitmaps[i]) dup = true;
            }
            if (!dup) bitmaps[i].recycle();
        }
        previewShown = null;
        previewBase = null;
        dragBase = null;
        shownIsLight = false;
    }

    private void build() {
        if (overlay != null && overlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlay.getParent()).removeView(overlay);
        }
        FrameLayout root = new FrameLayout(host);
        root.setClickable(true);
        root.setFocusable(true);
        root.setBackgroundColor(0xFF0A0A0A);
        overlay = root;

        LinearLayout col = new LinearLayout(host);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        // barra superior: fechar | título | reset | salvar
        LinearLayout top = new LinearLayout(host);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(16);
        top.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(4));
        Button closeBtn = host.bigButton("✕", false);
        closeBtn.setOnClickListener(v -> close());
        top.addView(closeBtn, new LinearLayout.LayoutParams(
                host.dp(52), host.dp(52)));
        TextView title = host.text("Editar foto", 16f, Ui.TEXT, true);
        title.setGravity(17);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        Button resetBtn = host.bigButton("Resetar", false);
        resetBtn.setOnClickListener(v -> {
            adjust.reset();
            activePreset = "";
            buildPanel();
            refreshPreviewLightThenFull();
        });
        top.addView(resetBtn, new LinearLayout.LayoutParams(
                -2, host.dp(52)));
        Button saveBtn = host.bigButton("Salvar cópia", true);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                -2, host.dp(52));
        saveLp.leftMargin = host.dp(8);
        saveBtn.setLayoutParams(saveLp);
        saveBtn.setOnClickListener(v -> saveCopy());
        top.addView(saveBtn);
        col.addView(top);

        // imagem (segurar = antes)
        FrameLayout stage = new FrameLayout(host);
        previewView = new ImageView(host);
        previewView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        stage.addView(previewView, new FrameLayout.LayoutParams(-1, -1));
        progress = new ProgressBar(host);
        FrameLayout.LayoutParams plp =
                new FrameLayout.LayoutParams(-2, -2);
        plp.gravity = 17;
        stage.addView(progress, plp);
        TextView hint = host.text("segure na foto para ver o antes",
                12f, Ui.TEXT_DIM, false);
        FrameLayout.LayoutParams hlp =
                new FrameLayout.LayoutParams(-2, -2);
        hlp.gravity = 81;
        hlp.bottomMargin = host.dp(6);
        stage.addView(hint, hlp);
        previewView.setOnTouchListener((v, e) -> {
            if (previewBase == null) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                previewView.setImageBitmap(previewBase);
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                    || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                if (previewShown != null) {
                    previewView.setImageBitmap(previewShown);
                }
            }
            return true;
        });
        col.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // abas
        LinearLayout tabs = new LinearLayout(host);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(host.dp(10), host.dp(4), host.dp(10), 0);
        for (String name : new String[]{
                "Presets", "Luz", "Curva", "Cor", "Efeitos"}) {
            Button tab = host.bigButton(name, name.equals(section));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, host.dp(48), 1f);
            lp.rightMargin = host.dp(6);
            tab.setLayoutParams(lp);
            tab.setOnClickListener(v -> {
                section = name;
                build();
                if (previewShown != null) {
                    previewView.setImageBitmap(previewShown);
                    progress.setVisibility(8);
                } else if (previewBase != null) {
                    previewView.setImageBitmap(previewBase);
                    progress.setVisibility(8);
                }
                // se o que estava na tela era a prévia leve,
                // refina para a cheia ao trocar de seção
                if (shownIsLight && !dragging) refreshPreview();
            });
            tabs.addView(tab);
        }
        col.addView(tabs);

        ScrollView scroll = new ScrollView(host);
        panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(host.dp(14), host.dp(8), host.dp(14),
                host.dp(18));
        scroll.addView(panel);
        col.addView(scroll, new LinearLayout.LayoutParams(
                -1, host.dp(300)));

        host.contentFrame.addView(root,
                new FrameLayout.LayoutParams(-1, -1));
        buildPanel();
    }

    private void loadPreview() {
        progress.setVisibility(0);
        final Store.ImageItem item = image;
        final int gen = ++loadGeneration;
        host.thumbPool.execute(() -> {
            // 1) bitmap temporário leve: editor abre e já responde
            Bitmap light = ImageUtil.decodeSampled(
                    host.store.imageFile(item), DRAG_SIZE);
            host.runOnUiThread(() -> {
                if (!open || gen != loadGeneration) {
                    if (light != null) light.recycle();
                    return;
                }
                if (light == null) {
                    host.toast("Não consegui abrir esta foto para editar.");
                    close();
                    return;
                }
                dragBase = light;
                if (previewBase == null) {
                    previewBase = light;
                    previewShown = light;
                    shownIsLight = true;
                    previewView.setImageBitmap(light);
                    progress.setVisibility(8);
                }
            });
            // 2) prévia cheia (720px) para conferir ao soltar
            Bitmap bmp = ImageUtil.decodeSampled(
                    host.store.imageFile(item), PREVIEW_SIZE);
            host.runOnUiThread(() -> {
                if (!open || gen != loadGeneration) {
                    if (bmp != null) bmp.recycle();
                    return;
                }
                if (bmp == null) return; // fica com a leve
                previewBase = bmp;
                if (!dragging) {
                    // refina a tela na cheia (com ajustes, se houver)
                    refreshPreview();
                }
                progress.setVisibility(8);
            });
        });
    }

    /** Reaplica os ajustes na prévia fora da UI; só o resultado
     *  mais recente entra (arrastar slider não enfileira lixo). */
    private final java.util.concurrent.ExecutorService editPool =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.concurrent.atomic.AtomicBoolean previewQueued =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private volatile PhotoAdjust pendingAdjust = null;

    private void refreshPreview() {
        if (previewBase == null) return;
        // coalesce: arrastar slider gera dezenas de pedidos; só o
        // mais recente processa (antes cada tick enfileirava um
        // processamento completo e a prévia nunca alcançava)
        pendingAdjust = adjust.copy();
        if (!previewQueued.compareAndSet(false, true)) return;
        final boolean useLight = (dragging || lightOnce)
                && dragBase != null;
        lightOnce = false;
        final Bitmap base = useLight ? dragBase : previewBase;
        editPool.execute(() -> {
            PhotoAdjust snapshot = pendingAdjust;
            pendingAdjust = null;
            previewQueued.set(false);
            if (snapshot == null || !open) return;
            final int gen = ++generation;
            Bitmap out;
            try {
                if (base.isRecycled()) return;
                out = EditEngine.apply(base, snapshot);
            } catch (Exception e) {
                return; // previa falha nao derruba o app
            }
            host.runOnUiThread(() -> {
                if (!open || gen != generation) {
                    out.recycle();
                    return;
                }
                if (previewShown != null && previewShown != previewBase
                        && previewShown != dragBase) {
                    previewShown.recycle();
                }
                previewShown = out;
                shownIsLight = useLight || base == dragBase;
                previewView.setImageBitmap(out);
                if (pendingAdjust != null) {
                    refreshPreview();
                } else if (fullAfterLight && useLight && !dragging) {
                    fullAfterLight = false;
                    refreshPreview();
                }
            });
        });
    }

    /** Mostra primeiro a prévia leve (resposta imediata) e
     *  refina para a cheia logo em seguida. */
    private void refreshPreviewLightThenFull() {
        lightOnce = true;
        fullAfterLight = true;
        refreshPreview();
    }

    // ---------- painel por seção ----------

    private void buildPanel() {
        if (panel == null) return;
        panel.removeAllViews();
        wbPad = null;
        tempBar = null;
        tintBar = null;
        switch (section) {
            case "Luz":
                slider("Exposição", -500, 500,
                        Math.round(adjust.exposure * 100),
                        v -> adjust.exposure = v / 100f,
                        v -> String.format(Locale.US, "%+.2f", v / 100f));
                slider("Contraste", -100, 100, (int) adjust.contrast,
                        v -> adjust.contrast = v);
                slider("Realces", -100, 100, (int) adjust.highlights,
                        v -> adjust.highlights = v);
                slider("Sombras", -100, 100, (int) adjust.shadows,
                        v -> adjust.shadows = v);
                slider("Brancos", -100, 100, (int) adjust.whites,
                        v -> adjust.whites = v);
                slider("Pretos", -100, 100, (int) adjust.blacks,
                        v -> adjust.blacks = v);
                break;
            case "Curva":
                buildCurve();
                break;
            case "Cor":
                buildWhiteBalance();
                tempBar = slider("Temperatura (K)", 2000, 10000,
                        adjust.temperature > 0
                                ? (int) adjust.temperature : 6500,
                        v -> adjust.temperature = v == 6500 ? 0 : v,
                        v -> v + "K",
                        () -> { if (wbPad != null) wbPad.setValues(
                                adjust.temperature, adjust.tint); });
                tempValue = (TextView) tempBar.getTag();
                tintBar = slider("Matiz", -100, 100, (int) adjust.tint,
                        v -> adjust.tint = v,
                        v -> (v > 0 ? "+" : "") + v,
                        () -> { if (wbPad != null) wbPad.setValues(
                                adjust.temperature, adjust.tint); });
                tintValue = (TextView) tintBar.getTag();
                slider("Vibração", -100, 100, (int) adjust.vibrance,
                        v -> adjust.vibrance = v);
                slider("Saturação", -100, 100, (int) adjust.saturation,
                        v -> adjust.saturation = v);
                buildHsl();
                break;
            case "Efeitos":
                slider("Textura", -100, 100, (int) adjust.texture,
                        v -> adjust.texture = v);
                slider("Clareza", -100, 100, (int) adjust.clarity,
                        v -> adjust.clarity = v);
                slider("Névoa", -100, 100, (int) adjust.dehaze,
                        v -> adjust.dehaze = v);
                slider("Vinheta", -100, 100, (int) adjust.vignette,
                        v -> adjust.vignette = v);
                slider("Grão", 0, 100, (int) adjust.grain,
                        v -> adjust.grain = v);
                break;
            default:
                buildPresets();
        }
    }

    private interface IntSetter { void set(int v); }
    private interface IntLabel { String label(int v); }

    private void slider(String name, int min, int max, int value,
            IntSetter setter) {
        slider(name, min, max, value, setter,
                v -> (v > 0 ? "+" : "") + v);
    }

    private SeekBar slider(String name, int min, int max, int value,
            IntSetter setter, IntLabel label) {
        return slider(name, min, max, value, setter, label, null);
    }

    private SeekBar slider(String name, int min, int max, int value,
            IntSetter setter, IntLabel label, Runnable afterSet) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(16);
        TextView nameView = host.text(name, 14f, Ui.TEXT, false);
        row.addView(nameView, new LinearLayout.LayoutParams(
                host.dp(128), -2));
        SeekBar bar = new SeekBar(host);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, value - min)));
        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView valueView = host.text(
                label.label(value), 13f, Ui.TEXT_DIM, true);
        bar.setTag(valueView);
        valueView.setGravity(5);
        row.addView(valueView, new LinearLayout.LayoutParams(
                host.dp(58), -2));
        bar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(
                            SeekBar seekBar, int progress,
                            boolean fromUser) {
                        if (!fromUser) return;
                        int v = progress + min;
                        setter.set(v);
                        valueView.setText(label.label(v));
                        if (afterSet != null) afterSet.run();
                        refreshPreview();
                    }
                    @Override public void onStartTrackingTouch(
                            SeekBar seekBar) { dragging = true; }
                    @Override public void onStopTrackingTouch(
                            SeekBar seekBar) {
                        dragging = false;
                        refreshPreview();
                    }
                });
        panel.addView(row, new LinearLayout.LayoutParams(-1, host.dp(48)));
        return bar;
    }


    // ---------- curva de tons (RGB/R/G/B) ----------

    private float[][] curveOf(int channel) {
        switch (channel) {
            case 1: return adjust.curveRed;
            case 2: return adjust.curveGreen;
            case 3: return adjust.curveBlue;
            default: return adjust.curveRgb;
        }
    }

    private void setCurveOf(int channel, float[][] points) {
        // reta = sem curva (null), como o motor espera
        boolean identity = points == null;
        if (!identity) {
            identity = true;
            for (float[] pt : points) {
                if (Math.abs(pt[0] - pt[1]) > 0.5f) {
                    identity = false;
                    break;
                }
            }
        }
        float[][] value = identity ? null : points;
        switch (channel) {
            case 1: adjust.curveRed = value; break;
            case 2: adjust.curveGreen = value; break;
            case 3: adjust.curveBlue = value; break;
            default: adjust.curveRgb = value;
        }
    }

    private int[] histogram() {
        Bitmap base = dragBase != null ? dragBase : previewBase;
        if (base == null || base.isRecycled()) return null;
        try { return histogramOf(base); }
        catch (Exception e) { return null; }
    }

    private int[] histogramOf(Bitmap base) {
        int w = base.getWidth(), h = base.getHeight();
        int[] px = new int[w * h];
        base.getPixels(px, 0, w, 0, 0, w, h);
        int[] bins = new int[256];
        int max = 1;
        for (int c : px) {
            int lum = (int) (0.2126f * ((c >> 16) & 0xFF)
                    + 0.7152f * ((c >> 8) & 0xFF)
                    + 0.0722f * (c & 0xFF));
            if (++bins[lum] > max) max = bins[lum];
        }
        for (int i = 0; i < 256; i++) {
            bins[i] = (int) (Math.sqrt(bins[i] / (double) max) * 1000);
        }
        return bins;
    }

    private void buildCurve() {
        TextView header = host.text("Curva de tons", 14f, Ui.TEXT, true);
        header.setPadding(0, host.dp(4), 0, host.dp(6));
        panel.addView(header);

        String[] names = {"RGB", "Vermelho", "Verde", "Azul"};
        int[] colors = {0xFFFFFFFF, 0xFFFF5252, 0xFF69F06E, 0xFF4DA3FF};
        LinearLayout channels = new LinearLayout(host);
        channels.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            final int ch = i;
            Button btn = host.bigButton(names[i], ch == curveChannel);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, host.dp(44), 1f);
            lp.rightMargin = host.dp(6);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> {
                curveChannel = ch;
                buildPanel();
            });
            channels.addView(btn);
        }
        panel.addView(channels);

        ToneCurveView curve = new ToneCurveView(host);
        curve.setChannelColor(colors[curveChannel]);
        curve.setHistogram(histogram());
        curve.setPoints(curveOf(curveChannel));
        curve.setListener((points, isDragging) -> {
            setCurveOf(curveChannel, points);
            dragging = isDragging;
            refreshPreview();
        });
        LinearLayout.LayoutParams curveLp = new LinearLayout.LayoutParams(
                -1, -2);
        curveLp.gravity = 1; // centro horizontal
        curveLp.topMargin = host.dp(8);
        panel.addView(curve, curveLp);

        TextView tip = host.text(
                "Toque para criar um ponto e arraste. Segure um ponto "
                        + "ou arraste para fora para remover.",
                12f, Ui.TEXT_DIM, false);
        tip.setPadding(0, host.dp(6), 0, host.dp(6));
        panel.addView(tip);

        Button resetCurve = host.bigButton(
                "Resetar curva " + names[curveChannel], false);
        resetCurve.setOnClickListener(v -> {
            setCurveOf(curveChannel, null);
            buildPanel();
            refreshPreviewLightThenFull();
        });
        panel.addView(resetCurve, new LinearLayout.LayoutParams(
                -1, host.dp(48)));
    }

    // ---------- balanço de branco (pad 2D) ----------

    private void buildWhiteBalance() {
        TextView header = host.text("Balanço de branco", 14f, Ui.TEXT, true);
        header.setPadding(0, host.dp(4), 0, host.dp(2));
        panel.addView(header);
        TextView tip = host.text(
                "Arraste no gráfico: ← azul · amarelo → · "
                        + "magenta ↑ · verde ↓",
                12f, Ui.TEXT_DIM, false);
        tip.setPadding(0, 0, 0, host.dp(4));
        panel.addView(tip);

        wbPad = new WhiteBalancePadView(host);
        wbPad.setValues(adjust.temperature, adjust.tint);
        wbPad.setListener((temperatureK, tint, isDragging) -> {
            adjust.temperature = Math.round(temperatureK) == 6500
                    ? 0 : temperatureK;
            adjust.tint = tint;
            dragging = isDragging;
            // sincroniza os sliders sem disparar o listener deles
            if (tempBar != null) {
                int t = Math.round(temperatureK);
                tempBar.setProgress(t - 2000);
                if (tempValue != null) tempValue.setText(t + "K");
            }
            if (tintBar != null) {
                int t = Math.round(tint);
                tintBar.setProgress(t + 100);
                if (tintValue != null) {
                    tintValue.setText((t > 0 ? "+" : "") + t);
                }
            }
            refreshPreview();
        });
        panel.addView(wbPad, new LinearLayout.LayoutParams(-1, -2));
    }

    private static final String[] HSL_LABELS = {
            "Vermelho", "Laranja", "Amarelo", "Verde",
            "Água", "Azul", "Roxo", "Magenta"};

    private void buildHsl() {
        TextView header = host.text("Mistura de cores (HSL)",
                14f, Ui.TEXT, true);
        header.setPadding(0, host.dp(10), 0, host.dp(2));
        panel.addView(header);
        for (int i = 0; i < 8; i++) {
            final int channel = i;
            TextView label = host.text(HSL_LABELS[i], 13f,
                    Ui.TEXT_DIM, true);
            label.setPadding(0, host.dp(6), 0, 0);
            panel.addView(label);
            slider("  Matiz", -100, 100, (int) adjust.hsl[i][0],
                    v -> adjust.hsl[channel][0] = v);
            slider("  Saturação", -100, 100, (int) adjust.hsl[i][1],
                    v -> adjust.hsl[channel][1] = v);
            slider("  Luminância", -100, 100, (int) adjust.hsl[i][2],
                    v -> adjust.hsl[channel][2] = v);
        }
    }

    private void buildPresets() {
        Button importBtn = host.bigButton(
                "⬇ Importar presets .xmp", false);
        importBtn.setOnClickListener(v -> pickXmp());
        panel.addView(importBtn, new LinearLayout.LayoutParams(
                -1, host.dp(52)));
        TextView info = host.text(
                "Presets do Lightroom (.xmp): toque para aplicar. "
                        + "Os importados ficam salvos no app.",
                12f, Ui.TEXT_DIM, false);
        info.setPadding(0, host.dp(6), 0, host.dp(8));
        panel.addView(info);

        presets = new ArrayList<>();
        presets.addAll(XmpPreset.builtins());
        presets.addAll(XmpPreset.loadImported(host));
        String lastGroup = null;
        LinearLayout chipsRow = null;
        for (XmpPreset preset : presets) {
            String group = preset.builtin ? "Do Victor Cria"
                    : (preset.group.isEmpty()
                            ? "Importados" : preset.group);
            if (!group.equals(lastGroup)) {
                lastGroup = group;
                TextView g = host.text(group, 13f, Ui.TEXT_DIM, true);
                g.setPadding(0, host.dp(8), 0, host.dp(4));
                panel.addView(g);
                HorizontalScrollView hscroll =
                        new HorizontalScrollView(host);
                hscroll.setHorizontalScrollBarEnabled(false);
                chipsRow = new LinearLayout(host);
                chipsRow.setOrientation(LinearLayout.HORIZONTAL);
                hscroll.addView(chipsRow);
                panel.addView(hscroll);
            }
            Button chip = host.bigButton(preset.name,
                    preset.name.equals(activePreset));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    -2, host.dp(48));
            lp.rightMargin = host.dp(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                adjust.setFrom(preset.adjust);
                activePreset = preset.name;
                buildPanel();
                refreshPreviewLightThenFull();
                host.toast("Preset aplicado: " + preset.name);
            });
            chipsRow.addView(chip);
        }
    }

    private void pickXmp() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            host.startActivityForResult(intent, REQ_PICK_XMP);
        } catch (Exception e) {
            host.toast("Nenhum seletor de arquivos encontrado.");
        }
    }

    /** Retorno do seletor (MainActivity delega para cá). */
    void onXmpPicked(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;
        host.ioPool.execute(() -> {
            int ok = 0;
            for (Uri uri : uris) {
                try (InputStream in = host.getContentResolver()
                        .openInputStream(uri)) {
                    if (in == null) continue;
                    XmpPreset p = XmpPreset.importXmp(
                            host, in, host.displayName(uri));
                    if (p != null) ok++;
                } catch (Exception ignored) { }
            }
            final int imported = ok;
            host.runOnUiThread(() -> {
                host.toast(imported > 0
                        ? imported + " preset(s) importado(s)"
                        : "Nenhum preset .xmp válido nesses arquivos.");
                if (open && "Presets".equals(section)) buildPanel();
            });
        });
    }

    private void saveCopy() {
        if (image == null) return;
        progress.setVisibility(0);
        final Store.ImageItem item = image;
        final Store.Topic targetTopic = topic;
        final PhotoAdjust snapshot = adjust.copy();
        host.ioPool.execute(() -> {
            String message;
            Bitmap full = null;
            Bitmap edited = null;
            try {
                full = ImageUtil.decodeSampled(
                        host.store.imageFile(item), EXPORT_SIZE);
                if (full == null) throw new Exception("decode");
                edited = EditEngine.apply(full, snapshot);
                File out = host.store.newImageFile("jpg");
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    if (!edited.compress(
                            Bitmap.CompressFormat.JPEG, 95, fos)) {
                        throw new Exception("compress");
                    }
                }
                Store.ImageItem copy = new Store.ImageItem(
                        Store.idOf(out), out.getName(),
                        System.currentTimeMillis());
                copy.title = (item.hasTitle() ? item.title : "Foto")
                        + " (editada)";
                copy.sourceOrigin = item.sourceOrigin;
                Store.Topic dest = targetTopic;
                if (dest == null) {
                    for (Store.Topic t : host.store.topics) {
                        if (t.images.contains(item)) { dest = t; break; }
                    }
                }
                if (dest == null && !host.store.topics.isEmpty()) {
                    dest = host.store.topics.get(0);
                }
                if (dest == null) throw new Exception("sem pasta");
                synchronized (host.store) {
                    dest.images.add(copy);
                    dest.touch();
                }
                host.saveStoreAsyncCoalesced();
                message = "Cópia editada salva em " + dest.name + ".";
            } catch (Exception e) {
                message = "Não consegui salvar a cópia editada.";
            } finally {
                if (edited != null && edited != full) edited.recycle();
                if (full != null) full.recycle();
            }
            final String done = message;
            host.runOnUiThread(() -> {
                progress.setVisibility(8);
                host.toast(done);
            });
        });
    }
}
