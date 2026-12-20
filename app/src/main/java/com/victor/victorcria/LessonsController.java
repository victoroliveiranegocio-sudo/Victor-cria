package com.victor.victorcria;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.Store;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Núcleo da aba Aulas: busca (paralela, com cache no NetUtil),
 *  cartões, favoritas e miniaturas. Extraído da MainActivity sem
 *  mudar comportamento; a Activity mantém só a delegação
 *  showLessonsTab() e o estado lesson* mora aqui. */
final class LessonsController {
    private final MainActivity host;

    LessonsController(MainActivity host) { this.host = host; }

    String lessonQuery = "";

    final List<NetUtil.Video> lessonResults = new ArrayList();

    String lessonStatus = "";

    boolean lessonSearching = false;

    boolean prioritizePt = true;

    boolean showFavoriteLessons = false;

    volatile int lessonSearchGeneration = 0;

    void addLessonCards(LinearLayout linearLayout, List<NetUtil.Video> list) {

        if (!host.isWide()) {

            Iterator<NetUtil.Video> it = list.iterator();

            while (it.hasNext()) {

                linearLayout.addView(lessonCard(it.next()));

            }

            return;

        }

        for (int i = 0; i < list.size(); i += 2) {

            LinearLayout linearLayout2 = new LinearLayout(host);

            linearLayout2.setOrientation(0);

            linearLayout2.addView(lessonCard(list.get(i)), new LinearLayout.LayoutParams(0, -2, 1.0f));

            int i2 = i + 1;

            if (i2 < list.size()) {

                LinearLayout lessonCard = lessonCard(list.get(i2));

                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);

                layoutParams.leftMargin = host.dp(12);

                linearLayout2.addView(lessonCard, layoutParams);

            } else {

                linearLayout2.addView(new View(host), new LinearLayout.LayoutParams(0, 1, 1.0f));

            }

            linearLayout.addView(linearLayout2);

        }

    }

    LinearLayout lessonCard(final NetUtil.Video video) {

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(0);

        linearLayout.setBackground(host.roundedBg(Ui.SURFACE, 18));

        linearLayout.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));

        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);

        layoutParams.topMargin = host.dp(10);

        linearLayout.setLayoutParams(layoutParams);

        ImageView imageView = new ImageView(host);

        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));

        imageView.setLayoutParams(new LinearLayout.LayoutParams(host.dp(144), host.dp(81)));

        linearLayout.addView(imageView);

        loadLessonThumbInto(imageView, video);

        LinearLayout linearLayout2 = new LinearLayout(host);

        linearLayout2.setOrientation(1);

        linearLayout2.setPadding(host.dp(12), 0, host.dp(host.TAB_LESSONS), 0);

        TextView text = host.text(video.title, 15.0f, Ui.TEXT, true);

        text.setMaxLines(3);

        text.setEllipsize(TextUtils.TruncateAt.END);

        linearLayout2.addView(text);

        if (!video.channel.isEmpty()) {

            TextView text2 = host.text(video.channel, 13.0f, Ui.TEXT_DIM, false);

            text2.setSingleLine(true);

            text2.setEllipsize(TextUtils.TruncateAt.END);

            text2.setPadding(0, host.dp(host.TAB_LESSONS), 0, 0);

            linearLayout2.addView(text2);

        }

        StringBuilder sb = new StringBuilder();

        if (!video.durationText.isEmpty()) {

            sb.append("⏱ ");

            sb.append(video.durationText);

        }

        if (!video.viewsText.isEmpty()) {

            if (sb.length() > 0) {

                sb.append("  ·  ");

            }

            sb.append(video.viewsText);

        }

        if (sb.length() > 0) {

            TextView text3 = host.text(sb.toString(), 12.0f, Ui.TEXT_DIM, false);

            text3.setSingleLine(true);

            text3.setEllipsize(TextUtils.TruncateAt.END);

            text3.setPadding(0, host.dp(host.TAB_LESSONS), 0, 0);

            linearLayout2.addView(text3);

        }

        if ("pt".equals(video.lang) || "en".equals(video.lang)) {

            TextView text4 = host.text("pt".equals(video.lang) ? "🇧🇷 em português" : "🌎 gringo · veja dublagem/legenda", 12.0f, "pt".equals(video.lang) ? Ui.TEXT : Ui.SELECT, true);

            text4.setPadding(0, host.dp(host.TAB_PROFILE), 0, 0);

            linearLayout2.addView(text4);

        }

        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));

        boolean isFavoriteLesson = host.store.isFavoriteLesson(video.id);

        Button button = host.chip("★", false);

        host.applyAppIcon(button, "★", 30, Ui.SURFACE);

        button.setAlpha(isFavoriteLesson ? 1.0f : 0.45f);

        button.setTextSize(24.0f);

        button.setTextColor(isFavoriteLesson ? Ui.SELECT : Ui.TEXT_DIM);

        button.setBackground(UiChrome.iconOnlyBg());

        button.setElevation(0);

        button.setPadding(0, 0, 0, 0);

        button.setLayoutParams(new LinearLayout.LayoutParams(host.dp(48), host.dp(52)));

        button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda137

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m99lambda$lessonCard$198$comvictorvictorcriaMainActivity(video, view);

            }

        });

        linearLayout.addView(button);

        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda138

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m100lambda$lessonCard$199$comvictorvictorcriaMainActivity(video, view);

            }

        });

        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda139

            @Override // android.view.View.OnLongClickListener

            public final boolean onLongClick(View view) {

                return m102lambda$lessonCard$201$comvictorvictorcriaMainActivity(video, view);

            }

        });

        return linearLayout;

    }

    void loadLessonThumbInto(final ImageView imageView, final NetUtil.Video video) {
        loadLessonThumbInto(imageView, video, true);
    }

    private void loadLessonThumbInto(final ImageView imageView,
            final NetUtil.Video video, boolean mayRetry) {

        String str = "yt:" + video.id;

        imageView.setTag(str);

        Bitmap bitmap = host.thumbCache.get(str);

        if (bitmap != null) {

            imageView.setImageBitmap(bitmap);

            return;

        }

        imageView.setImageBitmap(null);

        if (video.thumbUrl == null || video.thumbUrl.isEmpty()) {

            return;

        }

        if (!host.beginThumbLoad(str, imageView, str,
                mayRetry ? () -> loadLessonThumbInto(imageView, video, false) : null,
                null)) return;

        try { host.thumbPool.execute(() -> {

            try { m104xd9fd2865(video, str, imageView); }

            finally { host.finishThumbLoad(str); }

        }); } catch (RuntimeException e) { host.finishThumbLoad(str); }

    }

    void searchLessons(String str) {

        final String trim = str == null ? "" : str.trim();

        if (trim.isEmpty()) {

            this.lessonSearchGeneration++;

            host.toast("Digite o assunto da aula. Ex.: fundamentos do desenho");

            return;

        }

        // mesma busca já em andamento: não duplica rede nem
        // geração (toque repetido/Enter com o botão desabilitado)
        if (this.lessonSearching && trim.equals(this.lessonQuery)) return;

        this.lessonQuery = trim;

        this.showFavoriteLessons = false;

        if (!host.isOnline()) {

            this.lessonSearchGeneration++;

            this.lessonSearching = false;

            this.lessonStatus = "⚠ Sem internet agora. A busca de aulas precisa de internet — o resto do app (pastas, prancheta, livros, cores) continua funcionando offline, e suas aulas favoritas ficam listadas no botão ★ Favoritas.";

            host.tab = host.TAB_LESSONS;

            host.currentTopic = null;

            host.render();

            return;

        }

        this.lessonSearching = true;

        this.lessonStatus = "Pesquisando aulas de \"" + trim + "\" no YouTube…";

        host.tab = host.TAB_LESSONS;

        host.currentTopic = null;

        host.render();

        int i = this.lessonSearchGeneration + 1;

        this.lessonSearchGeneration = i;

        boolean z = this.prioritizePt;

        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda246

            @Override // java.lang.Runnable

            public final void run() {

                m138lambda$searchLessons$206$comvictorvictorcriaMainActivity(trim, z, i);

            }

        });

    }

    /** Vista viva de Aulas retida: refresh remenda busca, status,
     *  chips e cartões no lugar, sem reconstruir nem perder
     *  rolagem/rascunho; miniaturas já carregadas ficam. */
    private static final class LessonsView {
        LinearLayout root;
        ScrollView scroll;
        EditText queryInput;
        Button searchButton;
        Button prioritizeChip;
        Button favoritesChip;
        TextView statusText;
        LinearLayout cardsBox;
        Button youtubeButton;
        String stamp;
        String seenQuery;
    }

    private String lessonsStamp() {
        StringBuilder results = new StringBuilder();
        for (NetUtil.Video v : this.lessonResults) {
            results.append(v.id).append(';');
        }
        StringBuilder favorites = new StringBuilder();
        for (Store.FavoriteLesson f : host.store.favoriteLessons) {
            favorites.append(f.videoId).append(';');
        }
        return RetainedScreen.stampOf(
                this.lessonQuery, this.lessonStatus,
                String.valueOf(this.lessonSearching),
                String.valueOf(this.prioritizePt),
                String.valueOf(this.showFavoriteLessons),
                results.toString(), favorites.toString());
    }

    private void styleLessonChip(Button chip, String label, boolean selected) {
        host.applyAppIcon(chip, label, 24,
                selected ? Ui.ACCENT : Ui.SURFACE_ALT);
        chip.setTextColor(ColorUtil.contrastText(
                selected ? Ui.ACCENT : Ui.SURFACE_ALT));
        chip.setBackground(host.roundedBg(
                selected ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
    }

    private void fillLessonCards(LinearLayout box) {
        box.removeAllViews();
        if (this.showFavoriteLessons) {
            if (host.store.favoriteLessons.isEmpty()) {
                box.addView(host.emptyMessage("Nenhuma aula favoritada ainda.\n\nPesquise um assunto e toque na ★ de uma aula para ela ficar listada aqui, mesmo offline."));
            } else {
                List<NetUtil.Video> arrayList = new ArrayList<>();
                Iterator<Store.FavoriteLesson> it = host.store.favoriteLessons.iterator();
                while (it.hasNext()) {
                    arrayList.add(LessonConvert.videoFromFavorite(it.next()));
                }
                addLessonCards(box, arrayList);
            }
        } else if (!this.lessonResults.isEmpty()) {
            addLessonCards(box, this.lessonResults);
        } else if (!this.lessonSearching) {
            TextView text4 = host.text("Ideias para pesquisar", 15.0f, Ui.TEXT, true);
            text4.setPadding(0, host.dp(10), 0, host.dp(8));
            box.addView(text4);
            String[] strArr = {"fundamentos do desenho", "anatomia para desenho", "perspectiva no desenho", "desenho gestual", "teoria das cores", "pintura digital para iniciantes"};
            for (int i = 0; i < host.TAB_PROFILE; i++) {
                String str = strArr[i];
                Button chip3 = host.chip(str, false);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
                layoutParams3.bottomMargin = host.dp(8);
                chip3.setLayoutParams(layoutParams3);
                chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda126
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        m217lambda$showLessonsTab$196$comvictorvictorcriaMainActivity(str, view);
                    }
                });
                box.addView(chip3);
            }
        }
    }

    /** Refresh ao revelar (e ao concluir busca/favoritar com a aba
     *  aberta): só trabalha se o carimbo mudou; rolagem e rascunho
     *  do campo de busca ficam onde estavam. */
    private void refreshLessons(LessonsView lv) {
        host.refreshRetainedHeaderAvatar(lv.root);
        // busca disparada por ideia/Enter sincroniza o campo;
        // rascunho digitado e não buscado nunca é atropelado
        if (!this.lessonQuery.equals(lv.seenQuery)) {
            lv.seenQuery = this.lessonQuery;
            if (!lv.queryInput.isFocused()
                    && !this.lessonQuery.equals(
                            lv.queryInput.getText().toString())) {
                lv.queryInput.setText(this.lessonQuery);
                lv.queryInput.setSelection(this.lessonQuery.length());
            }
        }
        String stamp = lessonsStamp();
        if (stamp.equals(lv.stamp)) return;
        lv.stamp = stamp;
        lv.searchButton.setText(this.lessonSearching
                ? "Pesquisando…" : "🔎  Pesquisar por aulas");
        host.applyAppIcon(lv.searchButton, lv.searchButton.getText().toString(),
                32, Ui.ACCENT);
        lv.searchButton.setEnabled(!this.lessonSearching);
        lv.searchButton.setAlpha(this.lessonSearching ? 0.6f : 1.0f);
        styleLessonChip(lv.prioritizeChip,
                (this.prioritizePt ? "✓ " : "") + "Priorizar português",
                this.prioritizePt);
        styleLessonChip(lv.favoritesChip,
                (this.showFavoriteLessons ? "✓ " : "")
                        + "★ Favoritas (" + host.store.favoriteLessons.size() + ")",
                this.showFavoriteLessons);
        lv.statusText.setText(this.lessonStatus);
        lv.statusText.setVisibility(this.lessonStatus.isEmpty()
                ? View.GONE : View.VISIBLE);
        fillLessonCards(lv.cardsBox);
        lv.youtubeButton.setVisibility(
                this.lessonQuery.trim().isEmpty() ? View.GONE : View.VISIBLE);
    }

    void showLessonsTab() {

        // tela viva retida: voltar a Aulas só revela a mesma vista;
        // assinatura cobre tema/fonte/cores/acessibilidade/largura,
        // busca/resultados/favoritas vão no carimbo do refresh
        String sig = host.retainedSignatureCore("aulas|wide=" + host.isWide());
        if (host.revealRetained("aulas", sig)) return;

        host.clearContentFrame();

        final LessonsView lv = new LessonsView();

        LinearLayout screenLayout = host.screenLayout();

        lv.root = screenLayout;

        screenLayout.addView(host.tabsHeader());

        ScrollView scrollView = new ElasticScrollView(host);

        lv.scroll = scrollView;

        host.currentScrollView = scrollView;

        host.applyPendingScroll(scrollView);

        scrollView.setVerticalScrollBarEnabled(true);

        scrollView.setScrollbarFadingEnabled(false);

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(1);

        linearLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(32));

        scrollView.addView(linearLayout);

        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        linearLayout.addView(host.text("Aulas em vídeo", 22.0f, Ui.TEXT, true));

        TextView text = host.text("Digite um assunto e o app recomenda aulas do YouTube sobre ele — em português primeiro (se você quiser) e também vídeos gringos bons do mesmo tema. Esta aba precisa de internet; o resto do app continua offline.", 13.0f, Ui.TEXT_DIM, false);

        text.setPadding(0, host.dp(host.TAB_PROFILE), 0, host.dp(12));

        linearLayout.addView(text);

        final EditText profileInput = host.profileInput("Ex.: fundamentos do desenho", this.lessonQuery);

        lv.queryInput = profileInput;

        lv.seenQuery = this.lessonQuery;

        linearLayout.addView(profileInput);

        Button bigButton = host.bigButton(this.lessonSearching ? "Pesquisando…" : "🔎  Pesquisar por aulas", true);

        lv.searchButton = bigButton;

        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(54));

        layoutParams.topMargin = host.dp(8);

        bigButton.setLayoutParams(layoutParams);

        bigButton.setEnabled(!this.lessonSearching);

        bigButton.setAlpha(this.lessonSearching ? 0.6f : 1.0f);

        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda122

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m213lambda$showLessonsTab$192$comvictorvictorcriaMainActivity(profileInput, view);

            }

        });

        linearLayout.addView(bigButton);

        profileInput.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda123

            @Override // android.widget.TextView.OnEditorActionListener

            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {

                return m214lambda$showLessonsTab$193$comvictorvictorcriaMainActivity(profileInput, textView, i, keyEvent);

            }

        });

        LinearLayout linearLayout2 = new LinearLayout(host);

        linearLayout2.setOrientation(0);

        linearLayout2.setPadding(0, host.dp(10), 0, host.dp(host.TAB_LESSONS));

        Button chip = host.chip((this.prioritizePt ? "✓ " : "").concat("Priorizar português"), this.prioritizePt);

        lv.prioritizeChip = chip;

        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda124

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m215lambda$showLessonsTab$194$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout2.addView(chip);

        StringBuilder sb = new StringBuilder();

        sb.append(this.showFavoriteLessons ? "✓ " : "");

        sb.append("★ Favoritas (");

        sb.append(host.store.favoriteLessons.size());

        sb.append(")");

        Button chip2 = host.chip(sb.toString(), this.showFavoriteLessons);

        lv.favoritesChip = chip2;

        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, host.touchDp(38));

        layoutParams2.leftMargin = host.dp(8);

        chip2.setLayoutParams(layoutParams2);

        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda125

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m216lambda$showLessonsTab$195$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout2.addView(chip2);

        linearLayout.addView(linearLayout2);

        TextView text2 = host.text(this.lessonStatus, 13.0f, Ui.SELECT, false);

        lv.statusText = text2;

        text2.setPadding(0, host.dp(8), 0, host.dp(host.TAB_LESSONS));

        text2.setVisibility(this.lessonStatus.isEmpty()
                ? View.GONE : View.VISIBLE);

        linearLayout.addView(text2);

        TextView text3 = host.text("🎧 Vídeo gringo em português: abra o vídeo e toque na engrenagem ⚙ do YouTube → Faixa de áudio → Português, quando o vídeo tem a dublagem automática (IA) do próprio YouTube. Nem todo vídeo tem essa faixa — aí, ative as legendas em português (o app já abre pedindo legenda em pt).", 12.0f, Ui.TEXT_DIM, false);

        text3.setPadding(0, host.dp(8), 0, host.dp(8));

        linearLayout.addView(text3);

        lv.cardsBox = new LinearLayout(host);

        lv.cardsBox.setOrientation(1);

        linearLayout.addView(lv.cardsBox);

        fillLessonCards(lv.cardsBox);

        Button bigButton2 = host.bigButton("Abrir esta busca direto no YouTube", false);

        lv.youtubeButton = bigButton2;

        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, host.dp(54));

        layoutParams4.topMargin = host.dp(14);

        bigButton2.setLayoutParams(layoutParams4);

        bigButton2.setVisibility(this.lessonQuery.trim().isEmpty()
                ? View.GONE : View.VISIBLE);

        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda127

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m218lambda$showLessonsTab$197$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout.addView(bigButton2);

        host.contentFrame.addView(screenLayout);

        lv.stamp = lessonsStamp();

        host.retainScreen("aulas", sig, screenLayout, null, null, null,
                scrollView, () -> refreshLessons(lv),
                host.retainedFocusHider(screenLayout));

    }

    static /* synthetic */ void lambda$loadLessonThumbInto$202(String str, ImageView imageView, Bitmap bitmap) {

        if (str.equals(imageView.getTag())) {

            imageView.setImageBitmap(bitmap);

        }

    }

    /* renamed from: lambda$lessonCard$198$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m99lambda$lessonCard$198$comvictorvictorcriaMainActivity(NetUtil.Video video, View view) {

        host.toast(host.store.toggleFavoriteLesson(LessonConvert.favoriteFromVideo(video)) ? "Aula favoritada. Ela fica listada aqui mesmo offline." : "Aula removida das favoritas.");

        host.render();

    }

    /* renamed from: lambda$lessonCard$199$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m100lambda$lessonCard$199$comvictorvictorcriaMainActivity(NetUtil.Video video, View view) {

        host.openUrl(video.watchUrl());

    }

    /* renamed from: lambda$lessonCard$200$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m101lambda$lessonCard$200$comvictorvictorcriaMainActivity(NetUtil.Video video, DialogInterface dialogInterface, int i) {

        if (i == 0) {

            host.openUrl(video.watchUrl());

            return;

        }

        if (i == 1) {

            host.store.toggleFavoriteLesson(LessonConvert.favoriteFromVideo(video));

            host.render();

        } else {

            host.copyToClipboard("Vídeo", "https://www.youtube.com/watch?v=" + video.id);

        }

    }

    /* renamed from: lambda$lessonCard$201$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ boolean m102lambda$lessonCard$201$comvictorvictorcriaMainActivity(final NetUtil.Video video, View view) {

        AlertDialog.Builder title = host.themedDialog().setTitle(video.title);

        String[] strArr = new String[3];

        strArr[0] = "▶  Assistir no YouTube";

        strArr[1] = host.store.isFavoriteLesson(video.id) ? "★  Tirar das favoritas" : "☆  Favoritar aula";

        strArr[2] = "Copiar link do vídeo";

        title.setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda130

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i) {

                m101lambda$lessonCard$200$comvictorvictorcriaMainActivity(video, dialogInterface, i);

            }

        }).show();

        return true;

    }

    /* renamed from: lambda$loadLessonThumbInto$203$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m104xd9fd2865(NetUtil.Video video, final String str, final ImageView imageView) {

        File file = new File(host.getCacheDir(), "yt-thumbs");

        file.mkdirs();

        String safeId = video.id == null ? "video"
                : video.id.replaceAll("[^A-Za-z0-9_-]", "_");
        File file2 = new File(file, safeId + ".jpg");

        Bitmap decodeSampled = (!file2.exists() || file2.length() <= 0) ? null : ImageUtil.decodeSampled(file2, 480);

        if (decodeSampled == null && host.isOnline()) {

            try {

                NetUtil.downloadToFile(video.thumbUrl, file2, null);

                decodeSampled = ImageUtil.decodeSampled(file2, 480);

            } catch (Exception unused) {

            }

        }

        if (decodeSampled == null) {

            return;

        }

        host.thumbCache.put(str, decodeSampled);

        final Bitmap fDecode = decodeSampled;

        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda321

            @Override // java.lang.Runnable

            public final void run() {

                lambda$loadLessonThumbInto$202(str, imageView, fDecode);

            }

        });

    }

    /* renamed from: lambda$searchLessons$204$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m136lambda$searchLessons$204$comvictorvictorcriaMainActivity(int i, List list, String str) {

        String str2 = null;

        if (i != lessonSearchGeneration) {

            return;

        }

        lessonSearching = false;

        lessonResults.clear();

        lessonResults.addAll(list);

        if (list.isEmpty()) {

            str2 = "Não achei aulas para \"" + str + "\" agora. Tente outras palavras ou abra a busca direto no YouTube no botão abaixo.";

        } else {

            str2 = list.size() + " aulas recomendadas para \"" + str + "\" — toque numa para assistir.";

        }

        lessonStatus = str2;

        if (host.tab == MainActivity.TAB_LESSONS && !host.socialWebOpen) host.render();

    }

    /* renamed from: lambda$searchLessons$205$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m137lambda$searchLessons$205$comvictorvictorcriaMainActivity(int i) {

        if (i != lessonSearchGeneration) {

            return;

        }

        lessonSearching = false;

        lessonResults.clear();

        lessonStatus = "⚠ Não consegui buscar no YouTube agora (sem conexão ou o YouTube bloqueou a busca). Use o botão abaixo para abrir a mesma busca direto no YouTube — o resto do app segue offline.";

        if (host.tab == MainActivity.TAB_LESSONS && !host.socialWebOpen) host.render();

    }

    /* renamed from: lambda$searchLessons$206$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m138lambda$searchLessons$206$comvictorvictorcriaMainActivity(final String str, boolean z, final int i) {

        try {

            final List<NetUtil.Video> searchLessons = NetUtil.searchLessons(str, z);

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda258

                @Override // java.lang.Runnable

                public final void run() {

                    m136lambda$searchLessons$204$comvictorvictorcriaMainActivity(i, searchLessons, str);

                }

            });

        } catch (Exception unused) {

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda259

                @Override // java.lang.Runnable

                public final void run() {

                    m137lambda$searchLessons$205$comvictorvictorcriaMainActivity(i);

                }

            });

        }

    }

    /* renamed from: lambda$showLessonsTab$192$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m213lambda$showLessonsTab$192$comvictorvictorcriaMainActivity(EditText editText, View view) {

        searchLessons(editText.getText().toString());

    }

    /* renamed from: lambda$showLessonsTab$193$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ boolean m214lambda$showLessonsTab$193$comvictorvictorcriaMainActivity(EditText editText, TextView textView, int i, KeyEvent keyEvent) {

        searchLessons(editText.getText().toString());

        return true;

    }

    /* renamed from: lambda$showLessonsTab$194$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m215lambda$showLessonsTab$194$comvictorvictorcriaMainActivity(View view) {

        prioritizePt = !prioritizePt;

        if (!lessonResults.isEmpty()) {

            List<NetUtil.Video> filterAndRank = NetUtil.filterAndRank(new ArrayList(lessonResults), lessonQuery, prioritizePt);

            lessonResults.clear();

            lessonResults.addAll(filterAndRank);

        }

        host.render();

    }

    /* renamed from: lambda$showLessonsTab$195$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m216lambda$showLessonsTab$195$comvictorvictorcriaMainActivity(View view) {

        showFavoriteLessons = !showFavoriteLessons;

        host.render();

    }

    /* renamed from: lambda$showLessonsTab$196$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m217lambda$showLessonsTab$196$comvictorvictorcriaMainActivity(String str, View view) {

        searchLessons(str);

    }

    /* renamed from: lambda$showLessonsTab$197$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m218lambda$showLessonsTab$197$comvictorvictorcriaMainActivity(View view) {

        host.openUrl(NetUtil.youtubeSearchFallbackUrl(lessonQuery));

    }
}
