package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Aba Cores: roda, paletas salvas/do usuário, tabela numerada,
 *  mesclas e material. Extraído da MainActivity sem mudar
 *  comportamento; estado da aba mora aqui. */
final class ColorsController {
    private final MainActivity host;
    ColorsController(MainActivity host) { this.host = host; }

    TextView colorInfo;
    LinearLayout colorSwatchRow;
    TextView harmonyMixTitle;
    LinearLayout harmonyMixRow;
    // paletas automaticas em slots fixos reutilizados: arrastar
    // na roda so troca cor/texto no lugar, sem recompor a tela
    final java.util.List<LinearLayout> paletteSwatchCells =
            new java.util.ArrayList<>();
    final java.util.List<View> paletteSwatchViews =
            new java.util.ArrayList<>();
    final java.util.List<TextView> paletteSwatchHex =
            new java.util.ArrayList<>();
    final java.util.List<HarmonyMixCardViews> harmonyMixCards =
            new java.util.ArrayList<>();
    TextView harmonyMixHint;

    static final class HarmonyMixCardViews {
        LinearLayout card;
        View swatch;
        TextView hex;
        TextView label;
        TextView originHex;
        final java.util.List<View> minis = new java.util.ArrayList<>();
        String mixed = "";
    }
    ColorWheelView colorWheel;
    int chartGridScrollX = 0;
    List<Integer> customColors;
    int colorsTopic = 0; // Cores abre na roda
    String chartPaletteId = null; // null/"__800" = tabela gerada de 800 cores
    java.util.List<Integer> chartColors = new java.util.ArrayList<>();
    final java.util.List<Integer> chartLayers = new java.util.ArrayList<>(); // índices, na ordem de sobreposição
    final java.util.List<Integer> chartWeights = new java.util.ArrayList<>(); // intensidade % por camada
    int chartContrast = 0;
    int chartBrightness = 0;
    int chartSaturation = 0;
    ColorChartView chartView;
    LinearLayout chartLayersBox;
    LinearLayout chartResultBox;
    java.util.List<Integer> chartGenerated800;
    final java.util.List<Button> harmonyChips = new java.util.ArrayList<>();
    TextView paletteLoadedLabel;
    int colorsChipsScrollX = 0;
    int harmonyChipsScrollX = 0;
    float baseHue = 40.0f;
    float baseSat = 0.85f;
    float baseVal = 0.95f;
    int harmonyIndex = 2;

    final java.util.List<Integer> mixSelection = new java.util.ArrayList<>();
    // Mesclar completo: camadas com intensidade, fonte escolhida
    // (roda completa por padrão) e ajustes de prévia próprios
    final java.util.List<Integer> mixWeights = new java.util.ArrayList<>();
    String mixSourceId = "__wheel";
    java.util.List<Integer> mixColors = new java.util.ArrayList<>();
    MixGridView mixGridView;
    LinearLayout mixLayersBox;
    LinearLayout mixResultBox;
    int mixGridScrollX = 0;
    int mixContrast = 0;
    int mixBrightness = 0;
    int mixSaturation = 0;
    int mixRebuildGen = 0; // zerar ajustes remonta os deslizadores

    int baseColor() {
        return Color.HSVToColor(new float[]{this.baseHue, this.baseSat, this.baseVal});
    }

    List<Integer> currentPaletteColors() {
        if (this.customColors != null) {
            return new ArrayList(this.customColors);
        }
        ArrayList arrayList = new ArrayList();
        int i = this.harmonyIndex;
        if (i != 5) {
            for (float f : i != 0 ? i != 1 ? i != 2 ? i != 3 ? new float[]{0.0f, 150.0f, 210.0f} : new float[]{0.0f, 90.0f, 180.0f, 270.0f} : new float[]{0.0f, 120.0f, 240.0f} : new float[]{-60.0f, -30.0f, 0.0f, 30.0f, 60.0f} : new float[]{0.0f, 180.0f}) {
                arrayList.add(Integer.valueOf(Color.HSVToColor(new float[]{(((this.baseHue + f) % 360.0f) + 360.0f) % 360.0f, this.baseSat, this.baseVal})));
            }
            return arrayList;
        }
        float f2 = this.baseSat;
        float f3 = this.baseVal;
        float[] fArr = {f2, f3};
        float[] fArr2 = {f2 * 0.55f, Math.min(1.0f, f3 * 1.05f)};
        float f4 = this.baseSat;
        float f5 = this.baseVal;
        float[][] fArr3 = {fArr, fArr2, new float[]{0.28f * f4, 0.96f}, new float[]{f4, 0.62f * f5}, new float[]{f4 * 0.75f, f5 * 0.38f}};
        for (int i2 = 0; i2 < 5; i2++) {
            float[] fArr4 = fArr3[i2];
            arrayList.add(Integer.valueOf(Color.HSVToColor(new float[]{this.baseHue, fArr4[0], fArr4[1]})));
        }
        return arrayList;
    }

    void extractColors(final Uri uri) {
        host.toast("Extraindo cores da imagem…");
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda119
            @Override // java.lang.Runnable
            public final void run() {
                host.m78lambda$extractColors$190$comvictorvictorcriaMainActivity(uri);
            }
        });
    }

    void pickImageForColors() {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        try {
            host.startActivityForResult(intent, MainActivity.REQ_PICK_COLOR_IMAGE);
        } catch (Exception unused) {
            host.toast("Nenhum seletor de imagens encontrado no celular.");
        }
    }

    LinearLayout savedPaletteRow(final Store.Palette palette) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(host.roundedBg(Ui.SURFACE, 18));
        linearLayout.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(12));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = host.dp(10);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView text = host.text(palette.name, 16.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button chip = host.chip("Excluir", false);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda288
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m128lambda$savedPaletteRow$186$comvictorvictorcriaMainActivity(palette, view);
            }
        });
        linearLayout2.addView(chip);
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, host.dp(8), 0, host.dp(MainActivity.TAB_LESSONS));
        int shownSwatches = 0;
        for (String str : palette.colors) {
            if (shownSwatches >= 48) break;
            shownSwatches++;
            View view = new View(host);
            try {
                view.setBackgroundColor(Color.parseColor(str));
            } catch (Exception unused) {
                view.setBackgroundColor(Ui.SURFACE_ALT);
            }
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, host.dp(44), 1.0f);
            layoutParams2.rightMargin = host.dp(2);
            view.setLayoutParams(layoutParams2);
            linearLayout3.addView(view);
        }
        linearLayout.addView(linearLayout3);
        StringBuilder sb = new StringBuilder();
        int shownHex = 0;
        for (String str2 : palette.colors) {
            if (shownHex >= 12) break;
            shownHex++;
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(str2);
        }
        if (palette.colors.size() > shownHex) {
            sb.append("  +").append(palette.colors.size() - shownHex).append(" cores (toque para abrir na roda; a grade numerada fica em Paletas do usuário)");
        }
        linearLayout.addView(host.text(sb.toString(), 12.0f, Ui.TEXT_DIM, false));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda289
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                host.m129lambda$savedPaletteRow$187$comvictorvictorcriaMainActivity(palette, view2);
            }
        });
        return linearLayout;
    }

    // sincronização programática do brilho não pode apagar a
    // paleta carregada (o listener trata como gesto do usuário)
    private boolean syncingBrightness = false;
    // busca online de paleta: só a mais recente entra na tela
    private volatile int brandSearchGeneration = 0;

    /** Vista viva de Cores retida: sub-abas trocam visibilidade no
     *  lugar; roda/paletas/tabela/mescla remendam por carimbo de
     *  dados, sem reconstruir a tela nem perder rolagem, seleção
     *  de camadas, rascunhos da marca ou resultados da busca. */
    private static final class ColorsView {
        LinearLayout root;
        ScrollView scroll;
        final java.util.List<Button> topicChips = new java.util.ArrayList<>();
        LinearLayout wheelColumn;
        final java.util.List<View> wheelStaticChildren = new java.util.ArrayList<>();
        LinearLayout wheelSection;
        LinearLayout savedBox;
        LinearLayout userBox;
        LinearLayout userPalettesBox;
        LinearLayout chartBox;
        LinearLayout brandBox;
        LinearLayout mixBox;
        SeekBar brightnessSeek;
        boolean hasVisibleSaved;
        boolean savedIncludeUser;
        String palettesStamp;
        String chartStamp;
        String mixStamp;
    }

    private String palettesStamp() {
        StringBuilder sb = new StringBuilder();
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                sb.append(pal.id).append(',').append(pal.name).append(',')
                        .append(pal.colors.size()).append(',')
                        .append(pal.colors.hashCode()).append(';');
            }
        }
        return sb.toString();
    }

    private String chartStamp(String palettes) {
        return RetainedScreen.stampOf(this.chartPaletteId, palettes);
    }

    private String mixStamp(String palettes) {
        // seleção/intensidade/ajustes remendam no lugar (caixas
        // próprias); remontar só quando fonte ou paletas mudam
        return RetainedScreen.stampOf(palettes, this.mixSourceId,
                String.valueOf(this.mixRebuildGen));
    }

    private void fillSavedBox(ColorsView cv) {
        cv.savedBox.removeAllViews();
        TextView text5 = host.text("Paletas salvas", 18.0f, Ui.TEXT, true);
        text5.setPadding(0, host.dp(16), 0, host.dp(8));
        cv.savedBox.addView(text5);
        // sub-aba Paletas salvas mostra todas; no modo "tudo" as
        // 👤 ficam só na seção do usuário (sem duplicar)
        boolean includeUser = this.colorsTopic == 1;
        cv.savedIncludeUser = includeUser;
        boolean hasVisibleSaved = false;
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                if (includeUser
                        || !(pal.name != null && pal.name.startsWith("👤"))) {
                    hasVisibleSaved = true;
                    break;
                }
            }
        }
        cv.hasVisibleSaved = hasVisibleSaved;
        if (!hasVisibleSaved) {
            // no modo "tudo" sem paleta comum a seção some (ver
            // applyColorsTopic); nas outras sub-abas mostra o vazio
            cv.savedBox.addView(host.emptyMessage("Nenhuma paleta salva ainda.\nMonte uma harmonia na roda e toque em \"Salvar paleta\"."));
        } else {
            synchronized (host.store) {
                for (Store.Palette pal : host.store.palettes) {
                    if (!includeUser && pal.name != null
                            && pal.name.startsWith("👤")) continue;
                    cv.savedBox.addView(savedPaletteRow(pal));
                }
            }
        }
    }

    private void fillUserPalettesBox(ColorsView cv) {
        cv.userPalettesBox.removeAllViews();
        boolean hasUserPal = false;
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                if (pal.name != null && pal.name.startsWith("👤")) {
                    hasUserPal = true;
                    cv.userPalettesBox.addView(savedPaletteRow(pal));
                }
            }
        }
        if (!hasUserPal) {
            cv.userPalettesBox.addView(host.emptyMessage("Nenhuma paleta sua ainda.\nEnvie a foto de uma tabela de cores, paleta de anúncio ou da sua caixa de lápis: o app lê até 800 cores e monta a grade numerada pra você nomear."));
        }
    }

    /** Sub-aba selecionada ganha enquadramento de tela cheia (só
     *  ela); -1 mostra tudo. Trocar de sub-aba só muda
     *  visibilidade na vista viva: rolagem e estado ficam. */
    private void applyColorsTopic(ColorsView cv) {
        int topic = this.colorsTopic;
        String[] topics = {"🎡 Roda", "🎨 Paletas salvas", "👤 Paletas do usuário", "✏️ Meu material", "🧪 Mesclar"};
        for (int i = 0; i < cv.topicChips.size() && i < topics.length; i++) {
            Button chip = cv.topicChips.get(i);
            boolean sel = topic == i;
            host.applyAppIcon(chip, topics[i], 24, 0);
            chip.setTextColor(UiChrome.looseInk(host, sel));
            chip.setTypeface(Appearance.typeface(sel));
            chip.setBackground(host.actionButtonBg(0, 20, sel));
        }
        boolean wheel = topic == -1 || topic == 0;
        cv.wheelSection.setVisibility(wheel ? View.VISIBLE : View.GONE);
        if (host.isWide()) {
            cv.wheelColumn.setVisibility(wheel ? View.VISIBLE : View.GONE);
        } else {
            cv.wheelColumn.setVisibility(View.VISIBLE);
            for (View v : cv.wheelStaticChildren) {
                v.setVisibility(wheel ? View.VISIBLE : View.GONE);
            }
        }
        boolean saved = topic == -1 || topic == 1;
        if (saved && topic == -1 && !cv.hasVisibleSaved
                && !host.store.palettes.isEmpty()) {
            saved = false; // só paletas 👤: seção comum some no "tudo"
        }
        if (saved && cv.savedIncludeUser != (topic == 1)) {
            fillSavedBox(cv);
        }
        cv.savedBox.setVisibility(saved ? View.VISIBLE : View.GONE);
        cv.userBox.setVisibility(topic == -1 || topic == 2
                ? View.VISIBLE : View.GONE);
        cv.brandBox.setVisibility(topic == -1 || topic == 3
                ? View.VISIBLE : View.GONE);
        cv.mixBox.setVisibility(topic == -1 || topic == 4
                ? View.VISIBLE : View.GONE);
        // tabela 800 e mescla só montam quando a sub-aba aparece
        // (não pesam na abertura da roda) e remontam se o carimbo
        // de dados mudou desde a última montagem
        String palettes = palettesStamp();
        if (topic == -1 || topic == 2) {
            String stamp = chartStamp(palettes);
            if (!stamp.equals(cv.chartStamp)) {
                cv.chartStamp = stamp;
                cv.chartBox.removeAllViews();
                addColorChartSection(cv.chartBox);
            }
        }
        if (topic == -1 || topic == 4) {
            String stamp = mixStamp(palettes);
            if (!stamp.equals(cv.mixStamp)) {
                cv.mixStamp = stamp;
                cv.mixBox.removeAllViews();
                addMixSection(cv.mixBox);
            }
        }
    }

    /** Refresh ao revelar (e em todo render com Cores aberta:
     *  salvar/excluir paleta, carregar na roda, extrair de foto,
     *  trocar sub-aba/fonte da tabela): remenda no lugar só o que
     *  o carimbo de dados acusa, sem reconstruir nem perder
     *  rolagem, camadas, seleção ou rascunhos. */
    private void refreshColors(ColorsView cv) {
        host.refreshRetainedHeaderAvatar(cv.root);
        String palettes = palettesStamp();
        if (!palettes.equals(cv.palettesStamp)) {
            cv.palettesStamp = palettes;
            fillSavedBox(cv);
            fillUserPalettesBox(cv);
        }
        applyColorsTopic(cv);
        // cor base pode ter mudado por fora (paleta carregada,
        // extração de foto): roda e brilho acompanham no lugar
        if (cv.brightnessSeek != null) {
            int progress = Math.round(this.baseVal * 100.0f);
            if (cv.brightnessSeek.getProgress() != progress) {
                this.syncingBrightness = true;
                try {
                    cv.brightnessSeek.setProgress(progress);
                } finally {
                    this.syncingBrightness = false;
                }
            }
        }
        updateColorUi();
    }

    void showColorsTab() {
        // tela viva retida: voltar a Cores só revela a mesma vista;
        // assinatura cobre tema/fonte/cores/acessibilidade/largura,
        // cor selecionada/paletas/sub-aba vão nos carimbos do refresh
        String sig = host.retainedSignatureCore("cores|wide=" + host.isWide());
        if (host.revealRetained("cores", sig)) return;
        LinearLayout linearLayout;
        host.clearContentFrame();
        final ColorsView cv = new ColorsView();
        LinearLayout screenLayout = host.screenLayout();
        cv.root = screenLayout;
        screenLayout.addView(host.tabsHeader());
        // tópicos recolhidos: seções moram no submenu ☰
        final ScrollView scrollView = new ElasticScrollView(host);
        cv.scroll = scrollView;
        host.currentScrollView = scrollView;
        host.applyPendingScroll(scrollView);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(1);
        int i = -2;
        if (host.isWide()) {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout = new LinearLayout(host);
            linearLayout.setOrientation(1);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = host.dp(28);
            linearLayout2.addView(linearLayout, layoutParams);
        } else {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            linearLayout = null;
        }
        cv.wheelColumn = linearLayout3;
        int max = host.isWide() ? Math.max(host.dp(220), Math.min(host.dp(360), Math.min((host.getResources().getDisplayMetrics().widthPixels / 2) - host.dp(32), host.getResources().getDisplayMetrics().heightPixels - host.dp(190)))) : Math.min(host.getResources().getDisplayMetrics().widthPixels - host.dp(32), host.dp(360));
        ColorWheelView colorWheelView = new ColorWheelView(host);
        this.colorWheel = colorWheelView;
        colorWheelView.setBase(this.baseHue, this.baseSat, this.baseVal);
        this.colorWheel.setListener(new ColorWheelView.Listener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda307
            @Override // com.victor.victorcria.ColorWheelView.Listener
            public final void onBaseChanged(float f, float f2) {
                m172lambda$showColorsTab$179$comvictorvictorcriaMainActivity(f, f2);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(max, max);
        layoutParams2.gravity = 1;
        this.colorWheel.setLayoutParams(layoutParams2);
        linearLayout3.addView(this.colorWheel);
        cv.wheelStaticChildren.add(this.colorWheel);
        TextView text = host.text("Toque/arraste na roda: matiz e saturação da cor base", 12.0f, Ui.TEXT_DIM, false);
        cv.wheelStaticChildren.add(text);
        text.setGravity(17);
        text.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, host.dp(2));
        linearLayout3.addView(text);
        LinearLayout linearLayout4 = new LinearLayout(host);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(16);
        linearLayout4.addView(host.text("Brilho", 14.0f, Ui.TEXT, true));
        SeekBar seekBar = new SeekBar(host);
        cv.brightnessSeek = seekBar;
        seekBar.setMax(100);
        seekBar.setProgress(Math.round(this.baseVal * 100.0f));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.victor.victorcria.MainActivity.11
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i2, boolean z) {
                if (syncingBrightness) return; // remendo do refresh
                baseVal = Math.max(0.05f, i2 / 100.0f);
                if (colorWheel != null) {
                    colorWheel.setValue(baseVal);
                }
                customColors = null;
                updateColorUi();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.leftMargin = host.dp(10);
        seekBar.setLayoutParams(layoutParams3);
        linearLayout4.addView(seekBar);
        linearLayout3.addView(linearLayout4);
        cv.wheelStaticChildren.add(linearLayout4);
        TextView text2 = host.text("", 14.0f, Ui.TEXT_DIM, false);
        cv.wheelStaticChildren.add(text2);
        this.colorInfo = text2;
        text2.setGravity(17);
        this.colorInfo.setPadding(0, host.dp(MainActivity.TAB_LESSONS), 0, host.dp(8));
        // altura fixa: o texto da base nao empurra a paleta
        this.colorInfo.setLines(2);
        this.colorInfo.setEllipsize(TextUtils.TruncateAt.END);
        this.colorInfo.setLayoutParams(new LinearLayout.LayoutParams(
                -1, host.dp(PaletteLayoutPolicy.COLOR_INFO_HEIGHT_DP)));
        this.colorInfo.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda308
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m173lambda$showColorsTab$180$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout3.addView(this.colorInfo);
        LinearLayout linearLayout5 = linearLayout3;
        if (linearLayout != null) {
            linearLayout5 = linearLayout;
        }
        // harmonias/swatches/mescla/salvar num container da roda: em tela
        // larga eles iam para a coluna direita e vazavam p/ outras sub-abas
        LinearLayout wheelSection = new LinearLayout(host);
        cv.wheelSection = wheelSection;
        wheelSection.setOrientation(1);
        linearLayout5.addView(wheelSection);
        LinearLayout wheelHost = linearLayout5;
        linearLayout5 = wheelSection;
        this.harmonyChips.clear();
        HorizontalScrollView horizontalScrollView = new ElasticHorizontalScrollView(host);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        LinearLayout linearLayout6 = new LinearLayout(host);
        linearLayout6.setOrientation(0);
        int i2 = 0;
        while (true) {
            String[] strArr = MainActivity.HARMONY_NAMES;
            if (i2 >= strArr.length) {
                break;
            }
            Button chip = host.chip(strArr[i2], this.customColors == null && this.harmonyIndex == i2);
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(i, host.dp(38));
            layoutParams4.rightMargin = host.dp(8);
            chip.setLayoutParams(layoutParams4);
            final int fi2 = i2;
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda309
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    m174lambda$showColorsTab$181$comvictorvictorcriaMainActivity(fi2, view);
                }
            });
            linearLayout6.addView(chip);
            this.harmonyChips.add(chip);
            i2++;
            i = -2;
        }
        horizontalScrollView.addView(linearLayout6);
        horizontalScrollView.post(() -> horizontalScrollView.scrollTo(this.harmonyChipsScrollX, 0));
        horizontalScrollView.setOnScrollChangeListener((v, x, y, ox, oy) -> this.harmonyChipsScrollX = x);
        linearLayout5.addView(horizontalScrollView);
        TextView text3 = host.text("Paleta atual (toque numa harmonia para voltar à roda)", 12.0f, Ui.SELECT, true);
        text3.setPadding(0, host.dp(8), 0, 0);
        text3.setSingleLine(true);
        text3.setEllipsize(TextUtils.TruncateAt.END);
        text3.setLayoutParams(new LinearLayout.LayoutParams(-1,
                host.dp(PaletteLayoutPolicy.PALETTE_LABEL_HEIGHT_DP)));
        // reservado mesmo oculto: nao salta ao carregar paleta
        text3.setVisibility(this.customColors != null ? 0 : 4);
        this.paletteLoadedLabel = text3;
        linearLayout5.addView(text3);
        LinearLayout linearLayout7 = new LinearLayout(host);
        this.colorSwatchRow = linearLayout7;
        linearLayout7.setOrientation(0);
        this.colorSwatchRow.setPadding(0, host.dp(12), 0, host.dp(MainActivity.TAB_LESSONS));
        this.colorSwatchRow.setLayoutParams(new LinearLayout.LayoutParams(
                -1, host.dp(PaletteLayoutPolicy.SWATCH_ROW_HEIGHT_DP)));
        linearLayout5.addView(this.colorSwatchRow);
        TextView text4 = host.text("Toque numa cor para copiar o HEX", 12.0f, Ui.TEXT_DIM, false);
        text4.setGravity(17);
        linearLayout5.addView(text4);
        // Mescla ao vivo: updateColorUi() recalcula a cada giro da roda, brilho e troca de combinação
        this.harmonyMixTitle = host.text("🧪 Mesclas desta combinação", 15.0f, Ui.TEXT, true);
        this.harmonyMixTitle.setPadding(0, host.dp(10), 0, host.dp(6));
        linearLayout5.addView(this.harmonyMixTitle);
        this.harmonyMixRow = new LinearLayout(host);
        this.harmonyMixRow.setOrientation(1);
        this.harmonyMixRow.setPadding(0, host.dp(4), 0, host.dp(10));
        // secao de mesclas com altura padrao reservada
        this.harmonyMixRow.setLayoutParams(new LinearLayout.LayoutParams(
                -1, host.dp(PaletteLayoutPolicy.MIX_SECTION_HEIGHT_DP)));
        linearLayout5.addView(this.harmonyMixRow);
        LinearLayout linearLayout8 = new LinearLayout(host);
        linearLayout8.setOrientation(0);
        linearLayout8.setPadding(0, host.dp(14), 0, host.dp(MainActivity.TAB_PROFILE));
        Button bigButton = host.bigButton("Salvar paleta", true);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda310
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m176lambda$showColorsTab$183$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton, new LinearLayout.LayoutParams(0, host.dp(54), 1.0f));
        Button bigButton2 = host.bigButton("Extrair de imagem", false);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, host.dp(54), 1.0f);
        layoutParams5.leftMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams5);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda311
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m177lambda$showColorsTab$184$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton2);
        linearLayout5.addView(linearLayout8);
        linearLayout5 = wheelHost;
        // seções em containers próprios: refresh remonta só a que
        // mudou (paletas), sub-aba só muda visibilidade
        cv.savedBox = new LinearLayout(host);
        cv.savedBox.setOrientation(1);
        linearLayout5.addView(cv.savedBox);
        fillSavedBox(cv);
        // Paletas do usuário: rodas criadas das fotos de paletas/caixas (sem limite)
        cv.userBox = new LinearLayout(host);
        cv.userBox.setOrientation(1);
        TextView userPalTitle = host.text("🎡 Paletas do usuário", 18.0f, Ui.TEXT, true);
        userPalTitle.setPadding(0, host.dp(20), 0, host.dp(4));
        cv.userBox.addView(userPalTitle);
        cv.userBox.addView(host.text("Até 800 cores da foto, offline e no backup.", 13.0f, Ui.TEXT_DIM, false));
        Button photoPaletteBtn = host.chip("📷 Ler tabela de uma foto", true);
        photoPaletteBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            host.startActivityForResult(Intent.createChooser(intent, "Foto da paleta ou caixa de lápis"), MainActivity.REQ_PHOTO_MATERIAL);
        });
        cv.userBox.addView(photoPaletteBtn);
        cv.userPalettesBox = new LinearLayout(host);
        cv.userPalettesBox.setOrientation(1);
        cv.userBox.addView(cv.userPalettesBox);
        fillUserPalettesBox(cv);
        cv.chartBox = new LinearLayout(host);
        cv.chartBox.setOrientation(1);
        cv.userBox.addView(cv.chartBox);
        linearLayout5.addView(cv.userBox);
        cv.brandBox = new LinearLayout(host);
        cv.brandBox.setOrientation(1);
        linearLayout5.addView(cv.brandBox);
        addBrandSection(cv.brandBox);
        cv.mixBox = new LinearLayout(host);
        cv.mixBox.setOrientation(1);
        linearLayout5.addView(cv.mixBox);
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
        cv.palettesStamp = palettesStamp();
        applyColorsTopic(cv);
        updateColorUi();
        host.retainScreen("cores", sig, screenLayout, null, null, null,
                scrollView, () -> refreshColors(cv),
                host.retainedFocusHider(screenLayout));
    }

    void createKitFromPhoto(android.net.Uri uri) {
        new Thread(() -> {
            try {
                android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (java.io.InputStream bin = host.getContentResolver().openInputStream(uri)) {
                    android.graphics.BitmapFactory.decodeStream(bin, null, bounds);
                }
                int sample = 1;
                while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2;
                android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
                opts.inSampleSize = sample;
                opts.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
                android.graphics.Bitmap bmp;
                try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
                    bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
                }
                if (bmp == null) { host.runOnUiThread(() -> host.toast("Não consegui ler essa foto.")); return; }
                // coleta até 800 tons da tabela/caixa e ordena pelo matiz
                java.util.List<Integer> colors = ColorUtil.dominantColorsFine(bmp, 800);
                colors.sort((a, b) -> {
                    float[] ha = new float[3], hb = new float[3];
                    android.graphics.Color.colorToHSV(a, ha);
                    android.graphics.Color.colorToHSV(b, hb);
                    int cmp = Float.compare(ha[0], hb[0]);
                    return cmp != 0 ? cmp : Float.compare(hb[2], ha[2]);
                });
                java.util.List<String> hex = new java.util.ArrayList<>();
                for (int c : colors) hex.add(String.format("#%06X", c & 0xFFFFFF));
                host.runOnUiThread(() -> {
                    if (host.isFinishing() || host.isDestroyed()) return;
                    final android.widget.EditText nameInput = new android.widget.EditText(host);
                    nameInput.setHint("Marca + modelo + quantidade (ex.: Kalour Soft 72 cores)");
                    host.themedDialog()
                        .setTitle("🔢 Tabela de cores da foto")
                        .setMessage("Li e coletei " + hex.size() + " cores da imagem (até 800). Dê um nome a essa tabela: ela fica salva em Cores → Paletas do usuário como grade numerada estilo caixa de lápis, funciona offline, entra no backup e dá para tocar nas cores e simular misturas e sobreposições.")
                        .setView(nameInput)
                        .setPositiveButton("Salvar tabela numerada", (d, w) -> {
                            String name = nameInput.getText().toString().trim();
                            if (name.isEmpty()) name = "Minha paleta (" + hex.size() + " cores)";
                            Store.Palette savedPal;
                            synchronized (host.store) { savedPal = host.store.addPalette("👤 " + name, hex); }
                            this.chartPaletteId = savedPal.id;
                            this.chartLayers.clear();
                            this.chartWeights.clear();
                            this.colorsTopic = 2;
                            host.toast("Tabela \"" + name + "\" salva! Toque nas cores numeradas para simular a mistura.");
                            host.render();
                        })
                        .setNeutralButton("Salvar + buscar online", (d, w) -> {
                            String name = nameInput.getText().toString().trim();
                            if (name.isEmpty()) name = "Minha paleta (" + hex.size() + " cores)";
                            Store.Palette savedPal2;
                            synchronized (host.store) { savedPal2 = host.store.addPalette("👤 " + name, hex); }
                            this.chartPaletteId = savedPal2.id;
                            this.chartLayers.clear();
                            this.chartWeights.clear();
                            this.colorsTopic = 2;
                            host.openUrl("https://www.google.com/search?q=" +
                                    android.net.Uri.encode(name + " cores lápis paleta numeração nome das cores"));
                            host.render();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
            } catch (Exception e) {
                host.runOnUiThread(() -> host.toast("Não consegui processar essa foto."));
            }
        }).start();
    }

    void searchPaletteOnline(String brand, String model, String qty, LinearLayout results) {
        if (brand.isEmpty()) { host.toast("Digite a marca primeiro."); return; }
        final int generation = ++this.brandSearchGeneration;
        results.removeAllViews();
        results.addView(host.text("Buscando online em sites do fabricante e de vendas...", 13.0f, Ui.TEXT_DIM, false));
        final String kitName = (brand + " " + model + " " + qty + " cores").trim();
        new Thread(() -> {
            java.util.LinkedHashSet<String> hexes = new java.util.LinkedHashSet<>();
            java.util.List<String> snippets = new java.util.ArrayList<>();
            String[] queries = {
                brand + " " + model + " " + qty + " cores tabela de cores numeração",
                brand + " " + model + " color chart " + qty + " colors names",
                brand + " " + model + " " + qty + " cores comprar paleta"
            };
            for (String q : queries) {
                try {
                    String url = "https://html.duckduckgo.com/html/?q=" + java.net.URLEncoder.encode(q, "UTF-8");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) VictorCria");
                    StringBuilder sb = new StringBuilder();
                    try (java.io.BufferedReader r = new java.io.BufferedReader(
                            new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        // teto de leitura: resposta gigante/lenta
                        // nao vira memoria nem bateria no aparelho
                        char[] buf = new char[8192];
                        int n;
                        while (sb.length() < 512 * 1024
                                && (n = r.read(buf)) > 0) {
                            sb.append(buf, 0, Math.min(n,
                                    512 * 1024 - sb.length()));
                        }
                    } finally {
                        conn.disconnect();
                    }
                    String html = sb.toString();
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[0-9A-Fa-f]{6}").matcher(html);
                    while (m.find() && hexes.size() < 120) {
                        String h = m.group().toUpperCase(java.util.Locale.ROOT);
                        if (!h.equals("#FFFFFF") && !h.equals("#000000")) hexes.add(h);
                    }
                    java.util.regex.Matcher sm = java.util.regex.Pattern
                        .compile("class=\"result__snippet\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL).matcher(html);
                    while (sm.find() && snippets.size() < 6) {
                        String t = sm.group(1).replaceAll("<[^>]+>", "").trim();
                        if (!t.isEmpty()) snippets.add(t);
                    }
                } catch (Exception ignored) { }
            }
            host.runOnUiThread(() -> {
                // busca velha ou tela já despejada/reconstruída:
                // resultado não entra em vista morta nem duplica
                if (generation != this.brandSearchGeneration) return;
                if (!results.isAttachedToWindow()) return;
                results.removeAllViews();
                if (!snippets.isEmpty()) {
                    results.addView(host.text("Informações encontradas online:", 13.0f, Ui.TEXT, true));
                    for (String t : snippets) results.addView(host.text("• " + t, 12.0f, Ui.TEXT_DIM, false));
                }
                if (hexes.isEmpty()) {
                    results.addView(host.text("Não encontrei os tons exatos nas páginas. Abrindo a busca para você conferir no fabricante/loja:", 13.0f, Ui.TEXT_DIM, false));
                    Button open = host.chip("🌐 Abrir busca online", false);
                    open.setOnClickListener(v -> host.openUrl(
                        "https://www.google.com/search?q=" +
                            android.net.Uri.encode(kitName + " tabela de cores numeração fabricante")));
                    results.addView(open);
                    return;
                }
                final String[] colors = hexes.toArray(new String[0]);
                results.addView(host.text(colors.length + " tons encontrados online para " + kitName + ":", 13.0f, Ui.TEXT, true));
                results.addView(colorSwatches(colors));
                Button save = host.chip("➕ Salvar " + kitName + " na roda de cores (offline)", true);
                save.setOnClickListener(v -> {
                    synchronized (host.store) {
                        host.store.addPalette(kitName, java.util.Arrays.asList(colors));
                    }
                    host.toast(kitName + " salvo! Agora funciona offline.");
                    host.render();
                });
                results.addView(save);
                Button open = host.chip("🌐 Conferir no fabricante/loja", false);
                open.setOnClickListener(v -> host.openUrl(
                    "https://www.google.com/search?q=" +
                        android.net.Uri.encode(kitName + " tabela de cores numeração fabricante")));
                results.addView(open);
            });
        }).start();
    }

    java.util.List<Integer> generatedChart800() {
        if (this.chartGenerated800 != null) return this.chartGenerated800;
        java.util.List<Integer> out = new java.util.ArrayList<>(800);
        for (int h = 0; h < 39; h++) {
            float hue = h * (360f / 39f);
            for (int j = 0; j < 20; j++) {
                float t = j / 19f;
                float val = 0.98f - 0.73f * t;   // claro -> escuro
                float sat = 0.15f + 0.85f * t;   // pastel -> saturado
                out.add(Color.HSVToColor(new float[]{hue, sat, val}));
            }
        }
        for (int j = 0; j < 20; j++) {
            float val = 1f - (j / 19f);
            out.add(Color.HSVToColor(new float[]{0f, 0f, val}));
        }
        this.chartGenerated800 = out;
        return out;
    }

    java.util.List<Integer> sortByToneFamily(java.util.List<Integer> colors) {
        java.util.List<Integer> out = new java.util.ArrayList<>(colors);
        out.sort((a, b) -> {
            float[] ha = new float[3], hb = new float[3];
            Color.colorToHSV(a, ha);
            Color.colorToHSV(b, hb);
            boolean na = ha[1] < 0.12f, nb = hb[1] < 0.12f;
            if (na != nb) return na ? 1 : -1;
            if (!na) {
                int famA = (int) (ha[0] / (360f / 39f)), famB = (int) (hb[0] / (360f / 39f));
                if (famA != famB) return Integer.compare(famA, famB);
            }
            return Float.compare(hb[2], ha[2]); // claro -> escuro
        });
        return out;
    }

    java.util.List<Integer> chartSourceColors() {
        if (this.chartPaletteId != null && !this.chartPaletteId.equals("__800")) {
            synchronized (host.store) {
                for (Store.Palette pal : host.store.palettes) {
                    if (pal.id != null && pal.id.equals(this.chartPaletteId)) {
                        java.util.List<Integer> out = new java.util.ArrayList<>();
                        for (String c : pal.colors) {
                            try { out.add(Color.parseColor(c)); } catch (Exception ignored) { }
                            if (out.size() >= 800) break;
                        }
                        if (!out.isEmpty()) return sortByToneFamily(out);
                        break;
                    }
                }
            }
            // paleta sumiu (excluída/restaurada sem ela): volta pra tabela
            // 800 SEM carregar as camadas, que apontariam p/ cores erradas
            this.chartPaletteId = null;
            this.chartLayers.clear();
            this.chartWeights.clear();
        }
        return new java.util.ArrayList<>(generatedChart800());
    }

    void addColorChartSection(LinearLayout parent) {
        this.chartColors = chartSourceColors();
        // poda camadas que não existem mais na fonte atual
        for (int i = this.chartLayers.size() - 1; i >= 0; i--) {
            if (this.chartLayers.get(i) < 0 || this.chartLayers.get(i) >= this.chartColors.size()) {
                this.chartLayers.remove(i);
                if (i < this.chartWeights.size()) this.chartWeights.remove(i);
            }
        }
        while (this.chartWeights.size() < this.chartLayers.size()) this.chartWeights.add(100);

        TextView title = host.text("🔢 Tabela numerada e simulador de mistura", 18.0f, Ui.TEXT, true);
        title.setPadding(0, host.dp(22), 0, host.dp(4));
        parent.addView(title);
        parent.addView(host.text("Toque nas cores para montar as camadas. Role para o lado.", 13.0f, Ui.TEXT_DIM, false));

        // fonte da tabela: gerada 800 ou uma paleta do usuário
        HorizontalScrollView srcScroll = new ElasticHorizontalScrollView(host);
        srcScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout srcRow = new LinearLayout(host);
        srcRow.setOrientation(0);
        srcRow.setPadding(0, host.dp(8), 0, host.dp(8));
        boolean generated = this.chartPaletteId == null || this.chartPaletteId.equals("__800");
        Button genBtn = host.chip("Tabela 800 cores", generated);
        genBtn.setOnClickListener(v -> {
            if (generated) return; // re-tocar a fonte atual não apaga a seleção
            this.chartPaletteId = "__800";
            this.chartLayers.clear();
            this.chartWeights.clear();
            host.renderPreservingScroll();
        });
        LinearLayout.LayoutParams genLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        genLp.rightMargin = host.dp(6);
        genBtn.setLayoutParams(genLp);
        srcRow.addView(genBtn);
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                if (pal.name == null || !pal.name.startsWith("👤")) continue;
                final String pid = pal.id;
                String label = pal.name.replace("👤 ", "") + " (" + Math.min(800, pal.colors.size()) + ")";
                Button b = host.chip(label, pid != null && pid.equals(this.chartPaletteId));
                b.setOnClickListener(v -> {
                    if (pid != null && pid.equals(this.chartPaletteId)) return;
                    this.chartPaletteId = pid;
                    this.chartLayers.clear();
                    this.chartWeights.clear();
                    host.renderPreservingScroll();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
                lp.rightMargin = host.dp(6);
                b.setLayoutParams(lp);
                srcRow.addView(b);
            }
        }
        srcScroll.addView(srcRow);
        parent.addView(srcScroll);

        if (generated) {
            boolean alreadySaved = false;
            synchronized (host.store) {
                for (Store.Palette pal : host.store.palettes) {
                    if ("👤 Tabela 800 cores".equals(pal.name)) { alreadySaved = true; break; }
                }
            }
            if (!alreadySaved) {
                Button saveTable = host.chip("💾 Salvar tabela 800", false);
                saveTable.setOnClickListener(v -> {
                    java.util.List<String> hex = new java.util.ArrayList<>();
                    for (int c : generatedChart800()) hex.add(ColorUtil.hexOf(c));
                    Store.Palette saved;
                    synchronized (host.store) { saved = host.store.addPalette("👤 Tabela 800 cores", hex); }
                    this.chartPaletteId = saved.id;
                    // fonte trocou (paleta salva é ordenada por
                    // família): índices antigos apontariam errado
                    this.chartLayers.clear();
                    this.chartWeights.clear();
                    host.toast("Tabela 800 salva em Paletas do usuário! Offline e no backup.");
                    host.renderPreservingScroll();
                });
                parent.addView(saveTable);
            }
        }

        // grade numerada por famílias: cada COLUNA é uma família de tom
        // (vermelhos, amarelos, azuis... neutros), tons descendo claro→escuro,
        // como na tabela impressa. Tabela 800 = 40 colunas x 20; rola na
        // horizontal dentro da janela (não empurra o simulador pra longe).
        int cols = Math.max(1, (int) Math.ceil(this.chartColors.size() / 20.0));
        int[] colorArr = new int[this.chartColors.size()];
        for (int i = 0; i < colorArr.length; i++) colorArr[i] = this.chartColors.get(i);
        this.chartView = new ColorChartView(host);
        this.chartView.setCellWidthPx(host.dp(58));
        this.chartView.setChart(colorArr, this.chartLayers, cols, host.dp(21), host.dp(11),
                Ui.TEXT, Ui.SELECT, Color.BLACK);
        this.chartView.setListener(index -> toggleChartLayer(index));
        final HorizontalScrollView gridScroll = new ElasticHorizontalScrollView(host);
        gridScroll.setBackground(host.roundedBg(Ui.SURFACE, 16));
        gridScroll.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));
        gridScroll.addView(this.chartView, new FrameLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(-1, host.dp(436));
        gridLp.topMargin = host.dp(6);
        gridScroll.setLayoutParams(gridLp);
        gridScroll.post(() -> gridScroll.scrollTo(this.chartGridScrollX, 0));
        gridScroll.setOnScrollChangeListener((v, x, y, ox, oy) -> this.chartGridScrollX = x);
        parent.addView(gridScroll);
        parent.addView(host.text(this.chartColors.size() + " cores · toque numa cor para adicionar/remover da mistura. O número identifica a cor na tabela.", 12.0f, Ui.TEXT_DIM, false));

        // camadas selecionadas (ordem + intensidade)
        TextView layersTitle = host.text("🎚️ Camadas da mistura (ordem de sobreposição)", 15.0f, Ui.TEXT, true);
        layersTitle.setPadding(0, host.dp(14), 0, host.dp(4));
        parent.addView(layersTitle);
        this.chartLayersBox = new LinearLayout(host);
        this.chartLayersBox.setOrientation(1);
        parent.addView(this.chartLayersBox);

        // controles gráficos aplicados à prévia/resultado
        TextView adjTitle = host.text("🎛️ Ajustes da prévia", 15.0f, Ui.TEXT, true);
        adjTitle.setPadding(0, host.dp(14), 0, host.dp(2));
        parent.addView(adjTitle);
        parent.addView(chartSliderRow("Contraste", -50, 50, this.chartContrast,
                v -> { this.chartContrast = v; updateChartResult(); }));
        parent.addView(chartSliderRow("Brilho", -50, 50, this.chartBrightness,
                v -> { this.chartBrightness = v; updateChartResult(); }));
        parent.addView(chartSliderRow("Saturação", -100, 100, this.chartSaturation,
                v -> { this.chartSaturation = v; updateChartResult(); }));
        Button resetAdj = host.chip("Zerar ajustes", false);
        resetAdj.setOnClickListener(v -> {
            this.chartContrast = 0;
            this.chartBrightness = 0;
            this.chartSaturation = 0;
            host.renderPreservingScroll();
        });
        parent.addView(resetAdj);

        TextView resultTitle = host.text("🧪 Resultado da simulação", 15.0f, Ui.TEXT, true);
        resultTitle.setPadding(0, host.dp(14), 0, host.dp(4));
        parent.addView(resultTitle);
        this.chartResultBox = new LinearLayout(host);
        this.chartResultBox.setOrientation(1);
        parent.addView(this.chartResultBox);

        updateChartLayers();
        updateChartResult();
    }

    void toggleChartLayer(int index) {
        int pos = this.chartLayers.indexOf(index);
        if (pos >= 0) {
            this.chartLayers.remove(pos);
            if (pos < this.chartWeights.size()) this.chartWeights.remove(pos);
        } else {
            this.chartLayers.add(index);
            this.chartWeights.add(100);
        }
        if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
        updateChartLayers();
        updateChartResult();
    }

    void updateChartLayers() {
        if (this.chartLayersBox == null) return;
        this.chartLayersBox.removeAllViews();
        if (this.chartLayers.isEmpty()) {
            this.chartLayersBox.addView(host.text("Toque nas cores: a 1ª é a camada de baixo.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        LinearLayout actions = new LinearLayout(host);
        actions.setOrientation(0);
        Button invert = host.chip("⇅ Inverter ordem", false);
        invert.setOnClickListener(v -> {
            java.util.Collections.reverse(this.chartLayers);
            java.util.Collections.reverse(this.chartWeights);
            if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
            updateChartLayers();
            updateChartResult();
        });
        actions.addView(invert);
        Button clear = host.chip("Limpar seleção", false);
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        clearLp.leftMargin = host.dp(6);
        clear.setLayoutParams(clearLp);
        clear.setOnClickListener(v -> {
            this.chartLayers.clear();
            this.chartWeights.clear();
            if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
            updateChartLayers();
            updateChartResult();
        });
        actions.addView(clear);
        this.chartLayersBox.addView(actions);

        for (int i = 0; i < this.chartLayers.size(); i++) {
            final int layerPos = i;
            int colorIndex = this.chartLayers.get(i);
            int color = this.chartColors.get(colorIndex);
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(1);
            card.setBackground(host.roundedBg(Ui.SURFACE, 14));
            card.setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(6);
            card.setLayoutParams(cardLp);
            LinearLayout head = new LinearLayout(host);
            head.setOrientation(0);
            head.setGravity(16);
            View sw = new View(host);
            sw.setBackground(host.roundedBg(color, 6));
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(host.dp(34), host.dp(24));
            swLp.rightMargin = host.dp(8);
            sw.setLayoutParams(swLp);
            head.addView(sw);
            String layerLabel = (i + 1) + "ª camada · nº "
                    + String.format(java.util.Locale.ROOT, "%03d", colorIndex + 1)
                    + " · " + ColorUtil.hexOf(color) + (i == 0 ? " (embaixo)" : i == this.chartLayers.size() - 1 ? " (por cima)" : "");
            head.addView(host.text(layerLabel, 13.0f, Ui.TEXT, true),
                    new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button up = host.chip("↑", false);
            up.setEnabled(i > 0);
            up.setAlpha(i > 0 ? 1f : 0.4f);
            up.setOnClickListener(v -> moveChartLayer(layerPos, -1));
            head.addView(up);
            Button down = host.chip("↓", false);
            down.setEnabled(i < this.chartLayers.size() - 1);
            down.setAlpha(i < this.chartLayers.size() - 1 ? 1f : 0.4f);
            LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            downLp.leftMargin = host.dp(4);
            down.setLayoutParams(downLp);
            down.setOnClickListener(v -> moveChartLayer(layerPos, 1));
            head.addView(down);
            Button remove = host.chip("✕", false);
            LinearLayout.LayoutParams remLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            remLp.leftMargin = host.dp(4);
            remove.setLayoutParams(remLp);
            remove.setOnClickListener(v -> toggleChartLayer(colorIndex));
            head.addView(remove);
            card.addView(head);
            int weight = layerPos < this.chartWeights.size() ? this.chartWeights.get(layerPos) : 100;
            card.addView(chartSliderRow("Intensidade", 10, 200, weight, v -> {
                if (layerPos < this.chartWeights.size()) this.chartWeights.set(layerPos, v);
                updateChartResult();
            }));
            this.chartLayersBox.addView(card);
        }
    }

    void moveChartLayer(int pos, int delta) {
        int target = pos + delta;
        if (target < 0 || target >= this.chartLayers.size()) return;
        java.util.Collections.swap(this.chartLayers, pos, target);
        if (pos < this.chartWeights.size() && target < this.chartWeights.size()) {
            java.util.Collections.swap(this.chartWeights, pos, target);
        }
        if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
        updateChartLayers();
        updateChartResult();
    }

    int applyChartAdjust(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(0f, Math.min(1f, hsv[1] * (1f + this.chartSaturation / 100f)));
        hsv[2] = Math.max(0f, Math.min(1f, hsv[2] * (1f + this.chartBrightness / 100f)));
        int adjusted = Color.HSVToColor(hsv);
        float factor = (100f + this.chartContrast) / 100f;
        int r = Math.max(0, Math.min(255, Math.round((Color.red(adjusted) - 128) * factor + 128)));
        int g = Math.max(0, Math.min(255, Math.round((Color.green(adjusted) - 128) * factor + 128)));
        int b = Math.max(0, Math.min(255, Math.round((Color.blue(adjusted) - 128) * factor + 128)));
        return Color.rgb(r, g, b);
    }

    int chartPigmentColor() {
        int n = this.chartLayers.size();
        int[] cols = new int[n];
        float[] weights = new float[n];
        for (int i = 0; i < n; i++) {
            cols[i] = this.chartColors.get(this.chartLayers.get(i));
            weights[i] = (i < this.chartWeights.size() ? this.chartWeights.get(i) : 100) / 100f;
        }
        return Color.parseColor(BrandColors.mix(cols, weights));
    }

    int chartOverlayColor() {
        int current = Color.WHITE;
        for (int i = 0; i < this.chartLayers.size(); i++) {
            int layer = this.chartColors.get(this.chartLayers.get(i));
            float intensity = (i < this.chartWeights.size() ? this.chartWeights.get(i) : 100) / 100f;
            float alpha = Math.max(0.08f, Math.min(0.92f, 0.18f + 0.62f * intensity));
            current = Color.parseColor(BrandColors.mix(
                    new int[]{current, layer}, new float[]{1f - alpha, alpha}));
        }
        return current;
    }

    LinearLayout chartResultCard(String label, int rawColor) {
        int adjusted = applyChartAdjust(rawColor);
        final String hex = ColorUtil.hexOf(adjusted);
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setBackground(host.roundedBg(Ui.SURFACE, 14));
        card.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        cardLp.setMargins(host.dp(4), host.dp(4), host.dp(4), host.dp(4));
        card.setLayoutParams(cardLp);
        View swatch = new View(host);
        swatch.setBackground(host.roundedBg(adjusted, 10));
        swatch.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(64)));
        card.addView(swatch);
        TextView hexView = host.text(hex, 15.0f, Ui.TEXT, true);
        hexView.setPadding(0, host.dp(6), 0, 0);
        card.addView(hexView);
        card.addView(host.text(label, 12.0f, Ui.TEXT, true));
        if (adjusted != rawColor) {
            card.addView(host.text("sem ajustes: " + ColorUtil.hexOf(rawColor), 11.0f, Ui.TEXT_DIM, false));
        }
        card.setOnClickListener(v -> host.copyToClipboard("Cor", hex));
        return card;
    }

    void updateChartResult() {
        if (this.chartResultBox == null) return;
        this.chartResultBox.removeAllViews();
        if (this.chartLayers.isEmpty()) {
            this.chartResultBox.addView(host.text("Selecione cores para simular a mistura.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        row.addView(chartResultCard("Soma de pigmento (mistura)", chartPigmentColor()));
        row.addView(chartResultCard("Sobreposição na ordem (camadas no papel)", chartOverlayColor()));
        this.chartResultBox.addView(row);
        StringBuilder recipe = new StringBuilder("Receita: ");
        for (int i = 0; i < this.chartLayers.size(); i++) {
            if (i > 0) recipe.append(" → ");
            recipe.append("nº ").append(String.format(java.util.Locale.ROOT, "%03d", this.chartLayers.get(i) + 1));
            int w = i < this.chartWeights.size() ? this.chartWeights.get(i) : 100;
            if (w != 100) recipe.append(" (").append(w).append("%)");
        }
        recipe.append(". Toque num quadro para copiar o HEX já com os ajustes aplicados.");
        this.chartResultBox.addView(host.text(recipe.toString(), 12.0f, Ui.TEXT_DIM, false));
        Button save = host.chip("💾 Salvar como paleta", true);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        saveLp.topMargin = host.dp(8);
        save.setLayoutParams(saveLp);
        save.setOnClickListener(v -> saveChartResult());
        this.chartResultBox.addView(save);
    }

    void saveChartResult() {
        if (this.chartLayers.isEmpty()) return;
        String overlayHex = ColorUtil.hexOf(applyChartAdjust(chartOverlayColor()));
        String pigmentHex = ColorUtil.hexOf(applyChartAdjust(chartPigmentColor()));
        java.util.List<String> colors = new java.util.ArrayList<>();
        colors.add(overlayHex);
        if (!pigmentHex.equals(overlayHex)) colors.add(pigmentHex);
        StringBuilder name = new StringBuilder("👤 Mistura ");
        for (int i = 0; i < this.chartLayers.size() && i < 4; i++) {
            if (i > 0) name.append("+");
            name.append("nº").append(String.format(java.util.Locale.ROOT, "%03d", this.chartLayers.get(i) + 1));
        }
        if (this.chartLayers.size() > 4) name.append("+…");
        synchronized (host.store) { host.store.addPalette(name.toString(), colors); }
        host.toast("Resultado salvo em Paletas do usuário! Offline e no backup.");
        host.renderPreservingScroll();
    }

    /** Meu material: campos e resultados da busca ficam na vista
     *  viva (rascunho não se perde ao trocar de sub-aba/aba). */
    void addBrandSection(LinearLayout content) {
        TextView title = host.text("✏️  Cores do meu material", 20.0f, Ui.TEXT, true);
        title.setPadding(0, host.dp(26), 0, host.dp(6));
        content.addView(title);
        content.addView(host.text("Busque a marca e adicione o kit à roda.", 13.0f, Ui.TEXT_DIM, false));
        final android.widget.EditText brandInput = new android.widget.EditText(host);
        brandInput.setHint("Marca do material (ex.: Kalour, Faber-Castell...)");
        brandInput.setTextColor(Ui.TEXT);
        brandInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(brandInput);
        final android.widget.EditText modelInput = new android.widget.EditText(host);
        modelInput.setHint("Modelo/linha (ex.: Soft Touch, EcoLápis, Aquarelável...)");
        modelInput.setTextColor(Ui.TEXT);
        modelInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(modelInput);
        final android.widget.EditText qtyInput = new android.widget.EditText(host);
        qtyInput.setHint("Quantidade de cores do kit (ex.: 72)");
        qtyInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        qtyInput.setTextColor(Ui.TEXT);
        qtyInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(qtyInput);
        final LinearLayout brandResults = new LinearLayout(host);
        brandResults.setOrientation(1);
        Button brandSearch = host.chip("🔍 Buscar paleta da marca", true);
        brandSearch.setOnClickListener(v -> {
            String q = brandInput.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            brandResults.removeAllViews();
            boolean found = false;
            for (java.util.Map.Entry<String, String[]> e : BrandColors.KITS.entrySet()) {
                if (!q.isEmpty() && !e.getKey().toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
                found = true;
                final String kitName = e.getKey();
                final String[] colors = e.getValue();
                Button add = host.chip("➕ Adicionar " + kitName + " à roda de cores", false);
                add.setOnClickListener(v2 -> {
                    synchronized (host.store) {
                        host.store.addPalette(kitName, java.util.Arrays.asList(colors));
                    }
                    host.toast(kitName + " salvo na sua roda de cores!");
                    host.render();
                });
                brandResults.addView(add);
                brandResults.addView(colorSwatches(colors));
            }
            if (!found) {
                brandResults.addView(host.text("Marca não encontrada na lista. Buscar online:", 13.0f, Ui.TEXT_DIM, false));
                Button online = host.chip("🌐 Buscar paleta online", false);
                online.setOnClickListener(v2 -> {
                    String query = (brandInput.getText().toString().trim() + " " +
                        modelInput.getText().toString().trim() + " " +
                        qtyInput.getText().toString().trim() + " cores lápis paleta numeração").trim();
                    host.openUrl("https://www.google.com/search?q=" + android.net.Uri.encode(query));
                });
                brandResults.addView(online);
            }
        });
        content.addView(brandSearch);
        Button onlinePalette = host.chip("🌐 Buscar paleta online", false);
        onlinePalette.setOnClickListener(v -> searchPaletteOnline(
            brandInput.getText().toString().trim(),
            modelInput.getText().toString().trim(),
            qtyInput.getText().toString().trim(), brandResults));
        content.addView(onlinePalette);
        Button photoBtn = host.chip("📷 Fotografar meu material", false);
        photoBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            host.startActivityForResult(Intent.createChooser(intent, "Fotografar ou escolher foto do material"), MainActivity.REQ_PHOTO_MATERIAL);
        });
        content.addView(photoBtn);
        content.addView(host.text("Foto vira roda de cores salva e offline.", 13.0f, Ui.TEXT_DIM, false));
        content.addView(brandResults);
    }

    /** Mesclar completo: todas as cores da roda (e das paletas,
     *  tabela e kits) em quadrados arredondados, com as mesmas
     *  possibilidades de mistura do simulador da paleta. */
    void addMixSection(LinearLayout content) {
        TextView mixTitle = host.text("🧪  Mesclar", 18.0f, Ui.TEXT, true);
        mixTitle.setPadding(0, host.dp(20), 0, host.dp(6));
        content.addView(mixTitle);
        content.addView(host.text("Toque para selecionar; toque de novo para tirar. A 1ª cor é a camada de baixo.", 13.0f, Ui.TEXT_DIM, false));
        while (this.mixWeights.size() < this.mixSelection.size()) this.mixWeights.add(100);
        while (this.mixWeights.size() > this.mixSelection.size()) {
            this.mixWeights.remove(this.mixWeights.size() - 1);
        }

        // fonte das cores: roda completa, tabela, kits e paletas
        HorizontalScrollView srcScroll = new ElasticHorizontalScrollView(host);
        srcScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout srcRow = new LinearLayout(host);
        srcRow.setOrientation(0);
        srcRow.setPadding(0, host.dp(8), 0, host.dp(8));
        addMixSourceChip(srcRow, "__wheel", "🎡 Roda completa");
        addMixSourceChip(srcRow, "__800", "🔢 Tabela 800 cores");
        addMixSourceChip(srcRow, "__kits", "✏️ Kits de material");
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                if (pal.id == null || pal.name == null) continue;
                addMixSourceChip(srcRow, pal.id,
                        pal.name + " (" + Math.min(800, pal.colors.size()) + ")");
            }
        }
        srcScroll.addView(srcRow);
        content.addView(srcScroll);

        this.mixColors = mixSourceColors();
        int count = this.mixColors.size();
        boolean columnMajor = "__wheel".equals(this.mixSourceId)
                || "__800".equals(this.mixSourceId);
        int rows = "__wheel".equals(this.mixSourceId) ? MixColors.WHEEL_ROWS
                : MixColors.rowsForCount(count);
        int cols = Math.max(1, (count + rows - 1) / rows);
        int cellDp = rows >= 20 ? 24 : rows >= 12 ? 36 : rows >= 8 ? 40 : 44;
        int[] colorArr = new int[count];
        for (int i = 0; i < count; i++) colorArr[i] = this.mixColors.get(i);
        this.mixGridView = new MixGridView(host);
        this.mixGridView.setGrid(colorArr, mixSelectedIndices(), cols, rows,
                columnMajor, host.dp(cellDp), Ui.SELECT, Color.BLACK);
        this.mixGridView.setListener(index -> toggleMixColor(this.mixColors.get(index)));
        if (host.accessibilityOn()) {
            this.mixGridView.setContentDescription("Grade de " + count
                    + " cores em quadrados arredondados para mesclar");
        }
        final HorizontalScrollView gridScroll = new ElasticHorizontalScrollView(host);
        gridScroll.setHorizontalScrollBarEnabled(false);
        gridScroll.setBackground(host.roundedBg(Ui.SURFACE, 16));
        gridScroll.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));
        gridScroll.addView(this.mixGridView, new FrameLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(-1, -2);
        gridLp.topMargin = host.dp(6);
        gridScroll.setLayoutParams(gridLp);
        gridScroll.post(() -> gridScroll.scrollTo(this.mixGridScrollX, 0));
        gridScroll.setOnScrollChangeListener((v, x, y, ox, oy) -> this.mixGridScrollX = x);
        content.addView(gridScroll);
        content.addView(host.text(count + " cores · role para o lado. O selo mostra a ordem da camada.", 12.0f, Ui.TEXT_DIM, false));

        TextView layersTitle = host.text("🎚️ Camadas da mistura (ordem de sobreposição)", 15.0f, Ui.TEXT, true);
        layersTitle.setPadding(0, host.dp(14), 0, host.dp(4));
        content.addView(layersTitle);
        this.mixLayersBox = new LinearLayout(host);
        this.mixLayersBox.setOrientation(1);
        content.addView(this.mixLayersBox);

        TextView adjTitle = host.text("🎛️ Ajustes da prévia", 15.0f, Ui.TEXT, true);
        adjTitle.setPadding(0, host.dp(14), 0, host.dp(2));
        content.addView(adjTitle);
        content.addView(chartSliderRow("Contraste", -50, 50, this.mixContrast,
                v -> { this.mixContrast = v; updateMixResult(); }));
        content.addView(chartSliderRow("Brilho", -50, 50, this.mixBrightness,
                v -> { this.mixBrightness = v; updateMixResult(); }));
        content.addView(chartSliderRow("Saturação", -100, 100, this.mixSaturation,
                v -> { this.mixSaturation = v; updateMixResult(); }));
        Button resetAdj = host.chip("Zerar ajustes", false);
        resetAdj.setOnClickListener(v -> {
            this.mixContrast = 0;
            this.mixBrightness = 0;
            this.mixSaturation = 0;
            this.mixRebuildGen++;
            host.renderPreservingScroll();
        });
        content.addView(resetAdj);

        TextView resultTitle = host.text("🧪 Resultado da mistura", 15.0f, Ui.TEXT, true);
        resultTitle.setPadding(0, host.dp(14), 0, host.dp(4));
        content.addView(resultTitle);
        this.mixResultBox = new LinearLayout(host);
        this.mixResultBox.setOrientation(1);
        content.addView(this.mixResultBox);

        updateMixLayers();
        updateMixResult();
    }

    void addMixSourceChip(LinearLayout row, String sourceId, String label) {
        boolean sel = sourceId.equals(this.mixSourceId);
        Button chip = host.chip(label, sel);
        chip.setOnClickListener(v -> {
            if (sourceId.equals(this.mixSourceId)) return;
            this.mixSourceId = sourceId;
            this.mixGridScrollX = 0;
            host.renderPreservingScroll();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        lp.rightMargin = host.dp(6);
        chip.setLayoutParams(lp);
        row.addView(chip);
    }

    java.util.List<Integer> mixSourceColors() {
        if ("__wheel".equals(this.mixSourceId)) {
            java.util.List<Integer> out = new java.util.ArrayList<>(MixColors.WHEEL_COUNT);
            for (int c : MixColors.wheelColors()) out.add(c);
            return out;
        }
        if ("__800".equals(this.mixSourceId)) {
            return new java.util.ArrayList<>(generatedChart800());
        }
        if ("__kits".equals(this.mixSourceId)) {
            java.util.LinkedHashSet<Integer> seen = new java.util.LinkedHashSet<>();
            for (String[] kit : BrandColors.KITS.values()) {
                for (String c : kit) {
                    try { seen.add(Color.parseColor(c)); } catch (Exception ignored) { }
                }
            }
            return new java.util.ArrayList<>(seen);
        }
        synchronized (host.store) {
            for (Store.Palette pal : host.store.palettes) {
                if (pal.id != null && pal.id.equals(this.mixSourceId)) {
                    java.util.List<Integer> out = new java.util.ArrayList<>();
                    for (String c : pal.colors) {
                        try { out.add(Color.parseColor(c)); } catch (Exception ignored) { }
                        if (out.size() >= 800) break;
                    }
                    if (!out.isEmpty()) {
                        // paleta do usuário lê por família, como na
                        // tabela; paleta comum mantém a ordem dela
                        return pal.name != null && pal.name.startsWith("👤")
                                ? sortByToneFamily(out) : out;
                    }
                    break;
                }
            }
        }
        // fonte sumiu (paleta excluída/restaurada sem ela): roda
        this.mixSourceId = "__wheel";
        return mixSourceColors();
    }

    java.util.List<Integer> mixSelectedIndices() {
        java.util.List<Integer> indices = new java.util.ArrayList<>();
        for (int color : this.mixSelection) {
            int index = this.mixColors.indexOf(color);
            if (index >= 0) indices.add(index);
        }
        return indices;
    }

    void toggleMixColor(int color) {
        int pos = this.mixSelection.indexOf(color);
        if (pos >= 0) {
            this.mixSelection.remove(pos);
            if (pos < this.mixWeights.size()) this.mixWeights.remove(pos);
        } else {
            this.mixSelection.add(color);
            this.mixWeights.add(100);
        }
        if (this.mixGridView != null) {
            this.mixGridView.refreshSelection(mixSelectedIndices());
        }
        updateMixLayers();
        updateMixResult();
    }

    int[] mixSelectionColors() {
        int[] cols = new int[this.mixSelection.size()];
        for (int i = 0; i < cols.length; i++) cols[i] = this.mixSelection.get(i);
        return cols;
    }

    float[] mixSelectionWeights() {
        float[] weights = new float[this.mixSelection.size()];
        for (int i = 0; i < weights.length; i++) {
            weights[i] = (i < this.mixWeights.size() ? this.mixWeights.get(i) : 100) / 100f;
        }
        return weights;
    }

    void updateMixLayers() {
        if (this.mixLayersBox == null) return;
        this.mixLayersBox.removeAllViews();
        if (this.mixSelection.isEmpty()) {
            this.mixLayersBox.addView(host.text("Toque nas cores: a 1ª é a camada de baixo.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        LinearLayout actions = new LinearLayout(host);
        actions.setOrientation(0);
        Button invert = host.chip("⇅ Inverter ordem", false);
        invert.setOnClickListener(v -> {
            java.util.Collections.reverse(this.mixSelection);
            java.util.Collections.reverse(this.mixWeights);
            if (this.mixGridView != null) {
                this.mixGridView.refreshSelection(mixSelectedIndices());
            }
            updateMixLayers();
            updateMixResult();
        });
        actions.addView(invert);
        Button clear = host.chip("Limpar seleção", false);
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        clearLp.leftMargin = host.dp(6);
        clear.setLayoutParams(clearLp);
        clear.setOnClickListener(v -> {
            this.mixSelection.clear();
            this.mixWeights.clear();
            if (this.mixGridView != null) {
                this.mixGridView.refreshSelection(mixSelectedIndices());
            }
            updateMixLayers();
            updateMixResult();
        });
        actions.addView(clear);
        this.mixLayersBox.addView(actions);

        for (int i = 0; i < this.mixSelection.size(); i++) {
            final int layerPos = i;
            int color = this.mixSelection.get(i);
            LinearLayout card = new LinearLayout(host);
            card.setOrientation(1);
            card.setBackground(host.roundedBg(Ui.SURFACE, 14));
            card.setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = host.dp(6);
            card.setLayoutParams(cardLp);
            LinearLayout head = new LinearLayout(host);
            head.setOrientation(0);
            head.setGravity(16);
            View sw = new View(host);
            sw.setBackground(host.roundedBg(color, 8));
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(host.dp(34), host.dp(34));
            swLp.rightMargin = host.dp(8);
            sw.setLayoutParams(swLp);
            head.addView(sw);
            String layerLabel = (i + 1) + "ª camada · " + ColorUtil.hexOf(color)
                    + (i == 0 ? " (embaixo)"
                    : i == this.mixSelection.size() - 1 ? " (por cima)" : "");
            head.addView(host.text(layerLabel, 13.0f, Ui.TEXT, true),
                    new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button up = host.chip("↑", false);
            up.setEnabled(i > 0);
            up.setAlpha(i > 0 ? 1f : 0.4f);
            up.setOnClickListener(v -> moveMixLayer(layerPos, -1));
            head.addView(up);
            Button down = host.chip("↓", false);
            down.setEnabled(i < this.mixSelection.size() - 1);
            down.setAlpha(i < this.mixSelection.size() - 1 ? 1f : 0.4f);
            LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            downLp.leftMargin = host.dp(4);
            down.setLayoutParams(downLp);
            down.setOnClickListener(v -> moveMixLayer(layerPos, 1));
            head.addView(down);
            Button remove = host.chip("✕", false);
            LinearLayout.LayoutParams remLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
            remLp.leftMargin = host.dp(4);
            remove.setLayoutParams(remLp);
            remove.setOnClickListener(v -> toggleMixColor(color));
            head.addView(remove);
            card.addView(head);
            int weight = layerPos < this.mixWeights.size() ? this.mixWeights.get(layerPos) : 100;
            card.addView(chartSliderRow("Intensidade", 10, 200, weight, v -> {
                if (layerPos < this.mixWeights.size()) this.mixWeights.set(layerPos, v);
                updateMixResult();
            }));
            this.mixLayersBox.addView(card);
        }
    }

    void moveMixLayer(int pos, int delta) {
        int target = pos + delta;
        if (target < 0 || target >= this.mixSelection.size()) return;
        java.util.Collections.swap(this.mixSelection, pos, target);
        if (pos < this.mixWeights.size() && target < this.mixWeights.size()) {
            java.util.Collections.swap(this.mixWeights, pos, target);
        }
        if (this.mixGridView != null) {
            this.mixGridView.refreshSelection(mixSelectedIndices());
        }
        updateMixLayers();
        updateMixResult();
    }

    int applyMixAdjust(int color) {
        return MixColors.adjust(color, this.mixContrast,
                this.mixBrightness, this.mixSaturation);
    }

    LinearLayout mixResultCard(String label, int rawColor) {
        int adjusted = applyMixAdjust(rawColor);
        final String hex = ColorUtil.hexOf(adjusted);
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(1);
        card.setBackground(host.roundedBg(Ui.SURFACE, 14));
        card.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        cardLp.setMargins(host.dp(4), host.dp(4), host.dp(4), host.dp(4));
        card.setLayoutParams(cardLp);
        View swatch = new View(host);
        swatch.setBackground(host.roundedBg(adjusted, 10));
        swatch.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(64)));
        card.addView(swatch);
        TextView hexView = host.text(hex, 15.0f, Ui.TEXT, true);
        hexView.setPadding(0, host.dp(6), 0, 0);
        card.addView(hexView);
        card.addView(host.text(label, 12.0f, Ui.TEXT, true));
        if (adjusted != rawColor) {
            card.addView(host.text("sem ajustes: " + ColorUtil.hexOf(rawColor), 11.0f, Ui.TEXT_DIM, false));
        }
        card.setOnClickListener(v -> host.copyToClipboard("Cor", hex));
        return card;
    }

    void updateMixResult() {
        if (this.mixResultBox == null) return;
        this.mixResultBox.removeAllViews();
        if (this.mixSelection.isEmpty()) {
            this.mixResultBox.addView(host.text("Selecione cores para simular a mistura.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        int[] cols = mixSelectionColors();
        float[] weights = mixSelectionWeights();
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        row.addView(mixResultCard("Soma de pigmento (mistura)",
                MixColors.pigmentColor(cols, weights)));
        row.addView(mixResultCard("Sobreposição na ordem (camadas no papel)",
                MixColors.overlayColor(cols, weights)));
        this.mixResultBox.addView(row);
        if (cols.length >= 2) {
            TextView mixCardsTitle = host.text("Quatro possibilidades desta mistura", 15.0f, Ui.TEXT, true);
            mixCardsTitle.setPadding(0, host.dp(10), 0, host.dp(6));
            this.mixResultBox.addView(mixCardsTitle);
            LinearLayout mixRow1 = new LinearLayout(host);
            mixRow1.setOrientation(0);
            mixRow1.addView(mixResultCard("Todas · partes iguais",
                    MixColors.pigmentColor(cols, MixColors.possibilityWeights(weights, 0))));
            mixRow1.addView(mixResultCard("Primeira dobrada",
                    MixColors.pigmentColor(cols, MixColors.possibilityWeights(weights, 1))));
            this.mixResultBox.addView(mixRow1);
            LinearLayout mixRow2 = new LinearLayout(host);
            mixRow2.setOrientation(0);
            mixRow2.addView(mixResultCard("Última dobrada",
                    MixColors.pigmentColor(cols, MixColors.possibilityWeights(weights, 2))));
            if (cols.length >= 3) {
                mixRow2.addView(mixResultCard("Primeira + última",
                        MixColors.pigmentColor(
                                new int[]{cols[0], cols[cols.length - 1]},
                                new float[]{weights[0], weights[weights.length - 1]})));
            } else {
                mixRow2.addView(mixResultCard("Primeira triplicada",
                        MixColors.pigmentColor(cols, MixColors.possibilityWeights(weights, 3))));
            }
            this.mixResultBox.addView(mixRow2);
        } else {
            this.mixResultBox.addView(host.text("Selecione pelo menos mais uma cor para ver as quatro possibilidades.", 13.0f, Ui.TEXT_DIM, false));
        }
        StringBuilder recipe = new StringBuilder("Receita: ");
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) recipe.append(" → ");
            recipe.append(ColorUtil.hexOf(cols[i]));
            int w = i < this.mixWeights.size() ? this.mixWeights.get(i) : 100;
            if (w != 100) recipe.append(" (").append(w).append("%)");
        }
        recipe.append(". Toque num quadro para copiar o HEX já com os ajustes aplicados.");
        this.mixResultBox.addView(host.text(recipe.toString(), 12.0f, Ui.TEXT_DIM, false));
        Button save = host.chip("💾 Salvar como paleta", true);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        saveLp.topMargin = host.dp(8);
        save.setLayoutParams(saveLp);
        save.setOnClickListener(v -> saveMixResult());
        this.mixResultBox.addView(save);
    }

    void saveMixResult() {
        if (this.mixSelection.isEmpty()) return;
        int[] cols = mixSelectionColors();
        float[] weights = mixSelectionWeights();
        String overlayHex = ColorUtil.hexOf(applyMixAdjust(MixColors.overlayColor(cols, weights)));
        String pigmentHex = ColorUtil.hexOf(applyMixAdjust(MixColors.pigmentColor(cols, weights)));
        java.util.List<String> colors = new java.util.ArrayList<>();
        colors.add(overlayHex);
        if (!pigmentHex.equals(overlayHex)) colors.add(pigmentHex);
        StringBuilder name = new StringBuilder("👤 Mistura ");
        for (int i = 0; i < cols.length && i < 4; i++) {
            if (i > 0) name.append("+");
            name.append(ColorUtil.hexOf(cols[i]));
        }
        if (cols.length > 4) name.append("+…");
        synchronized (host.store) { host.store.addPalette(name.toString(), colors); }
        host.toast("Resultado salvo em Paletas do usuário! Offline e no backup.");
        host.renderPreservingScroll();
    }

    LinearLayout colorSwatches(String[] colors) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        row.setPadding(0, host.dp(4), 0, host.dp(10));
        for (String c : colors) {
            View sw = new View(host);
            try { sw.setBackgroundColor(android.graphics.Color.parseColor(c)); } catch (Exception ignored) { }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(host.dp(22), host.dp(22));
            lp.rightMargin = host.dp(3);
            sw.setLayoutParams(lp);
            row.addView(sw);
        }
        return row;
    }

    /** Monta (uma vez) os 4 quadros fixos de mescla; depois
     *  so atualiza cor/texto no lugar. */
    void ensureHarmonyMixCards() {
        if (this.harmonyMixRow == null
                || this.harmonyMixCards.size()
                        == PaletteLayoutPolicy.MIX_CARDS
                && this.harmonyMixRow.getChildCount() > 0) {
            return;
        }
        this.harmonyMixCards.clear();
        this.harmonyMixRow.removeAllViews();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setLayoutParams(new LinearLayout.LayoutParams(-1,
                    host.dp(PaletteLayoutPolicy.MIX_CARD_HEIGHT_DP + 8)));
            for (int c = 0; c < 2; c++) {
                HarmonyMixCardViews h = new HarmonyMixCardViews();
                h.card = new LinearLayout(host);
                h.card.setOrientation(1);
                h.card.setBackground(host.roundedBg(Ui.SURFACE, 14));
                h.card.setPadding(host.dp(10), host.dp(10),
                        host.dp(10), host.dp(10));
                LinearLayout.LayoutParams cardLp =
                        new LinearLayout.LayoutParams(0,
                                host.dp(PaletteLayoutPolicy
                                        .MIX_CARD_HEIGHT_DP), 1.0f);
                cardLp.setMargins(host.dp(4), host.dp(4),
                        host.dp(4), host.dp(4));
                h.card.setLayoutParams(cardLp);
                h.swatch = new View(host);
                h.swatch.setLayoutParams(new LinearLayout.LayoutParams(
                        -1, host.dp(44)));
                h.card.addView(h.swatch);
                h.hex = host.text("", 14.0f, Ui.TEXT, true);
                h.hex.setPadding(0, host.dp(6), 0, 0);
                h.hex.setSingleLine(true);
                h.hex.setEllipsize(TextUtils.TruncateAt.END);
                h.hex.setLayoutParams(new LinearLayout.LayoutParams(-1,
                        host.dp(PaletteLayoutPolicy.MIX_HEX_HEIGHT_DP)));
                h.card.addView(h.hex);
                h.label = host.text("", 12.0f, Ui.TEXT, true);
                h.label.setSingleLine(true);
                h.label.setEllipsize(TextUtils.TruncateAt.END);
                h.label.setLayoutParams(new LinearLayout.LayoutParams(-1,
                        host.dp(PaletteLayoutPolicy
                                .MIX_LABEL_HEIGHT_DP)));
                h.card.addView(h.label);
                LinearLayout originRow = new LinearLayout(host);
                originRow.setOrientation(0);
                originRow.setPadding(0, host.dp(6), 0, host.dp(4));
                originRow.setLayoutParams(new LinearLayout.LayoutParams(
                        -1, host.dp(PaletteLayoutPolicy.MIX_ORIGIN_DP + 10)));
                for (int oi = 0;
                        oi < PaletteLayoutPolicy.MIX_ORIGIN_SLOTS; oi++) {
                    View mini = new View(host);
                    LinearLayout.LayoutParams miniLp =
                            new LinearLayout.LayoutParams(
                                    host.dp(PaletteLayoutPolicy
                                            .MIX_ORIGIN_DP),
                                    host.dp(PaletteLayoutPolicy
                                            .MIX_ORIGIN_DP));
                    miniLp.rightMargin = host.dp(4);
                    mini.setLayoutParams(miniLp);
                    originRow.addView(mini);
                    h.minis.add(mini);
                }
                h.card.addView(originRow);
                h.originHex = host.text("", 10.0f, Ui.TEXT_DIM, false);
                h.originHex.setLines(2);
                h.originHex.setEllipsize(TextUtils.TruncateAt.END);
                h.originHex.setLayoutParams(new LinearLayout.LayoutParams(
                        -1, host.dp(PaletteLayoutPolicy
                                .MIX_ORIGIN_HEX_HEIGHT_DP)));
                h.card.addView(h.originHex);
                final HarmonyMixCardViews holder = h;
                h.card.setOnClickListener(v -> {
                    if (!holder.mixed.isEmpty()) {
                        host.copyToClipboard("Cor", holder.mixed);
                    }
                });
                row.addView(h.card);
                this.harmonyMixCards.add(h);
            }
            this.harmonyMixRow.addView(row);
        }
        this.harmonyMixHint = host.text("", 12.0f, Ui.TEXT_DIM, false);
        this.harmonyMixHint.setPadding(0, host.dp(8), 0, 0);
        this.harmonyMixHint.setSingleLine(true);
        this.harmonyMixHint.setEllipsize(TextUtils.TruncateAt.END);
        this.harmonyMixHint.setLayoutParams(new LinearLayout.LayoutParams(
                -1, host.dp(28)));
        this.harmonyMixRow.addView(this.harmonyMixHint);
    }

    void updateHarmonyMixCard(int index, String label,
                              int[] cols, float[] weights) {
        HarmonyMixCardViews h = this.harmonyMixCards.get(index);
        h.card.setVisibility(0);
        h.mixed = BrandColors.mix(cols, weights);
        try {
            h.swatch.setBackground(
                    host.roundedBg(Color.parseColor(h.mixed), 10));
        } catch (Exception ignored) { }
        h.hex.setText(h.mixed);
        h.label.setText(label);
        StringBuilder originHex = new StringBuilder();
        int shownOrigins = Math.min(cols.length,
                PaletteLayoutPolicy.MIX_ORIGIN_SLOTS);
        for (int oi = 0; oi < h.minis.size(); oi++) {
            View mini = h.minis.get(oi);
            if (oi >= shownOrigins) {
                mini.setVisibility(4);
                continue;
            }
            int i = (cols.length > PaletteLayoutPolicy.MIX_ORIGIN_SLOTS
                    && oi == shownOrigins - 1) ? cols.length - 1 : oi;
            mini.setVisibility(0);
            mini.setBackground(host.roundedBg(cols[i], 5));
            float w = weights != null && i < weights.length
                    ? weights[i] : 1f;
            if (i > 0) originHex.append(" + ");
            if (w != 1f) originHex.append(Math.round(w)).append("×");
            originHex.append(ColorUtil.hexOf(cols[i]));
        }
        if (cols.length > shownOrigins) {
            int rest = cols.length - shownOrigins;
            originHex.append(" +").append(rest)
                    .append(rest == 1 ? " cor" : " cores");
        }
        h.originHex.setText(originHex.toString());
    }

    /** Slots fixos da fileira de cores da harmonia: monta so
     *  quando a quantidade de slots muda; no arrasto da roda
     *  atualiza cor/HEX no lugar, sem recompor. */
    void ensurePaletteSwatchSlots(int slots) {
        if (this.colorSwatchRow == null) return;
        if (this.paletteSwatchCells.size() == slots
                && this.colorSwatchRow.getChildCount() == slots) {
            return;
        }
        this.paletteSwatchCells.clear();
        this.paletteSwatchViews.clear();
        this.paletteSwatchHex.clear();
        this.colorSwatchRow.removeAllViews();
        for (int i = 0; i < slots; i++) {
            LinearLayout cell = new LinearLayout(host);
            cell.setOrientation(1);
            cell.setGravity(1);
            View view = new View(host);
            view.setLayoutParams(new LinearLayout.LayoutParams(-1,
                    host.dp(PaletteLayoutPolicy.SWATCH_HEIGHT_DP)));
            cell.addView(view);
            TextView text = host.text("", 12.0f, Ui.TEXT, true);
            text.setPadding(0, host.dp(5), 0, 0);
            text.setGravity(17);
            text.setSingleLine(true);
            text.setEllipsize(TextUtils.TruncateAt.END);
            text.setLayoutParams(new LinearLayout.LayoutParams(-1,
                    host.dp(PaletteLayoutPolicy.SWATCH_HEX_HEIGHT_DP)));
            cell.addView(text);
            cell.setOnClickListener(v -> {
                Object tag = v.getTag();
                if (tag instanceof Integer) {
                    host.copyToClipboard("Cor",
                            ColorUtil.hexOf((Integer) tag));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, host.dp(PaletteLayoutPolicy.SWATCH_HEIGHT_DP
                            + PaletteLayoutPolicy.SWATCH_HEX_HEIGHT_DP),
                    1.0f);
            lp.rightMargin = host.dp(MainActivity.TAB_LESSONS);
            cell.setLayoutParams(lp);
            this.colorSwatchRow.addView(cell);
            this.paletteSwatchCells.add(cell);
            this.paletteSwatchViews.add(view);
            this.paletteSwatchHex.add(text);
        }
    }

    void updateColorUi() {
        List<Integer> currentPaletteColors = currentPaletteColors();
        ColorWheelView colorWheelView = this.colorWheel;
        if (colorWheelView != null) {
            colorWheelView.setBase(this.baseHue, this.baseSat, this.baseVal);
            this.colorWheel.setMarkerColors(currentPaletteColors);
        }
        if (this.colorInfo != null) {
            int baseColor = baseColor();
            float[] rgbToHsl = ColorUtil.rgbToHsl(baseColor);
            this.colorInfo.setText("Base " + ColorUtil.hexOf(baseColor) + " · RGB " + Color.red(baseColor) + ", " + Color.green(baseColor) + ", " + Color.blue(baseColor) + " · HSL " + Math.round(rgbToHsl[0]) + "°, " + Math.round(rgbToHsl[1] * 100.0f) + "%, " + Math.round(rgbToHsl[2] * 100.0f) + "%  (toque para copiar)");
        }
        if (this.paletteLoadedLabel != null) {
            this.paletteLoadedLabel.setVisibility(this.customColors != null ? 0 : 4);
        }
        for (int ci = 0; ci < this.harmonyChips.size(); ci++) {
            boolean sel = this.customColors == null && this.harmonyIndex == ci;
            this.harmonyChips.get(ci).setBackground(host.actionButtonBg(0, 20, sel));
            this.harmonyChips.get(ci).setTextColor(UiChrome.looseInk(host, sel));
            this.harmonyChips.get(ci).setTypeface(Appearance.typeface(sel));
        }
        // Mesclas da combinação acompanham roda, brilho e harmonia em tempo real:
        // 4 quadros com possibilidades diferentes. Monocromática não mostra
        // (é só variação tonal da mesma cor).
        if (this.harmonyMixTitle != null && this.harmonyMixRow != null) {
            boolean monochromatic = this.harmonyIndex == 5 && this.customColors == null;
            if (!monochromatic && currentPaletteColors.size() >= 2) {
                // paleta carregada de um tom só (ex.: monocromática salva) e
                // centro da roda (saturação 0) também não têm o que mesclar
                // amplitude circular real: o maior vazio entre matizes
                // vizinhos define o arco ocupado (0/180/355 nao e monocromatica)
                java.util.List<Float> hues = new java.util.ArrayList<>();
                float maxSat = 0f;
                for (int c : currentPaletteColors) {
                    float[] hsv = new float[3];
                    Color.colorToHSV(c, hsv);
                    if (hsv[1] > 0.08f) hues.add(hsv[0]);
                    maxSat = Math.max(maxSat, hsv[1]);
                }
                float spread = 0f;
                if (hues.size() > 1) {
                    java.util.Collections.sort(hues);
                    float maxGap = 0f;
                    for (int hi = 0; hi < hues.size(); hi++) {
                        float gap = (hi + 1 < hues.size())
                                ? hues.get(hi + 1) - hues.get(hi)
                                : hues.get(0) + 360f - hues.get(hi);
                        maxGap = Math.max(maxGap, gap);
                    }
                    spread = 360f - maxGap;
                }
                monochromatic = maxSat <= 0.08f || spread <= 12f;
            }
            // Paleta carregada grande (foto de caixa pode ter até 800 cores):
            // quadros só até 6 cores, senão viram centenas de miniaturas/HEX.
            boolean bigLoadedPalette = this.customColors != null && currentPaletteColors.size() > 6;
            if (currentPaletteColors.size() >= 2 && !monochromatic && !bigLoadedPalette
                    && (this.colorsTopic == -1 || this.colorsTopic == 0)) {
                int n = currentPaletteColors.size();
                int[] mixCols = new int[n];
                for (int mi = 0; mi < n; mi++) mixCols[mi] = currentPaletteColors.get(mi);
                float[] firstDouble = new float[n];
                float[] lastDouble = new float[n];
                for (int mi = 0; mi < n; mi++) {
                    firstDouble[mi] = mi == 0 ? 2f : 1f;
                    lastDouble[mi] = mi == n - 1 ? 2f : 1f;
                }
                // quadros fixos reutilizados: so cor/texto muda
                ensureHarmonyMixCards();
                this.harmonyMixTitle.setVisibility(0);
                this.harmonyMixRow.setVisibility(0);
                this.harmonyMixTitle.setText("Mesclas desta combinação");
                updateHarmonyMixCard(0, "Todas · partes iguais", mixCols, null);
                updateHarmonyMixCard(1, "Primeira dobrada", mixCols, firstDouble);
                updateHarmonyMixCard(2, "Última dobrada", mixCols, lastDouble);
                if (n >= 3) {
                    updateHarmonyMixCard(3, "Primeira + última",
                            new int[]{mixCols[0], mixCols[n - 1]}, null);
                } else {
                    updateHarmonyMixCard(3, "Primeira triplicada",
                            mixCols, new float[]{3f, 1f});
                }
                if (this.harmonyMixHint != null) {
                    this.harmonyMixHint.setText(
                            "Toque num quadro para copiar o HEX.");
                }
            } else {
                // altura reservada mesmo sem mescla: sem salto
                ensureHarmonyMixCards();
                this.harmonyMixTitle.setVisibility(0);
                this.harmonyMixRow.setVisibility(0);
                this.harmonyMixTitle.setText("Mesclas desta combinação");
                for (HarmonyMixCardViews h : this.harmonyMixCards) {
                    h.card.setVisibility(4);
                    h.mixed = "";
                }
                if (this.harmonyMixHint != null) {
                    this.harmonyMixHint.setText(bigLoadedPalette
                            ? "Paleta grande: mesclas no Mesclar."
                            : "Sem mescla nesta combinação.");
                }
            }
        }
        if (this.colorSwatchRow == null) {
            return;
        }
        int shown = Math.min(24, currentPaletteColors.size());
        ensurePaletteSwatchSlots(
                PaletteLayoutPolicy.swatchSlots(shown));
        for (int i = 0; i < this.paletteSwatchCells.size(); i++) {
            LinearLayout cell = this.paletteSwatchCells.get(i);
            if (!PaletteLayoutPolicy.slotVisible(i, shown)) {
                cell.setVisibility(4);
                cell.setTag(null);
                continue;
            }
            int color = currentPaletteColors.get(i);
            cell.setVisibility(0);
            cell.setTag(color);
            this.paletteSwatchViews.get(i)
                    .setBackground(host.roundedBg(color, 12));
            this.paletteSwatchHex.get(i)
                    .setText(ColorUtil.hexOf(color));
        }
    }

    void m172lambda$showColorsTab$179$comvictorvictorcriaMainActivity(float f, float f2) {
        this.baseHue = f;
        this.baseSat = f2;
        this.customColors = null;
        updateColorUi();
    }

    void m173lambda$showColorsTab$180$comvictorvictorcriaMainActivity(View view) {
        host.copyToClipboard("Cor", ColorUtil.hexOf(baseColor()));
    }

    void m174lambda$showColorsTab$181$comvictorvictorcriaMainActivity(int i, View view) {
        this.harmonyIndex = i;
        this.customColors = null;
        host.renderPreservingScroll();
    }

    void m175lambda$showColorsTab$182$comvictorvictorcriaMainActivity(List list, String str) {
        host.store.addPalette(str, list);
        host.toast("Paleta \"" + str + "\" salva.");
        host.render();
    }

    void m176lambda$showColorsTab$183$comvictorvictorcriaMainActivity(View view) {
        ArrayList arrayList = new ArrayList();
        Iterator<Integer> it = currentPaletteColors().iterator();
        while (it.hasNext()) {
            arrayList.add(ColorUtil.hexOf(it.next().intValue()));
        }
        host.promptName("Nome da paleta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda89
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m175lambda$showColorsTab$182$comvictorvictorcriaMainActivity(arrayList, (String) obj);
            }
        });
    }

    void m177lambda$showColorsTab$184$comvictorvictorcriaMainActivity(View view) {
        pickImageForColors();
    }

    void m276lambda$updateColorUi$188$comvictorvictorcriaMainActivity(int i, View view) {
        host.copyToClipboard("Cor", ColorUtil.hexOf(i));
    }

    LinearLayout chartSliderRow(String label, int min, int max, int value,
                                        java.util.function.IntConsumer onChange) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        row.setGravity(16);
        TextView name = host.text(label, 13.0f, Ui.TEXT, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(host.dp(92), -2));
        row.addView(name);
        SeekBar bar = new SeekBar(host);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        final TextView val = host.text((value > 0 ? "+" : "") + value, 13.0f, Ui.TEXT_DIM, true);
        val.setLayoutParams(new LinearLayout.LayoutParams(host.dp(44), -2));
        val.setGravity(5);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int v = min + progress;
                val.setText((v > 0 ? "+" : "") + v);
                onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.addView(val);
        return row;
    }

}
