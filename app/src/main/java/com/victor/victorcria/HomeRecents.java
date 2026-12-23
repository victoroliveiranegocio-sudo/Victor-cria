package com.victor.victorcria;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Últimos caminhos acessados SO na tela inicial/hero (nao na
 *  aba Perfil), ocupando o espaco vazio da parte de baixo:
 *  outras abas, pasta, imagem, PDF, prancheta, cores e site —
 *  limite de 4, o mais recente primeiro, so icone e nome
 *  resumido. Tocar reabre exatamente aquele caminho, com o
 *  voltar retornando um nível à tela inicial. */
final class HomeRecents {
    private HomeRecents() { }

    private static final String PREF = "recent_access";

    static java.util.List<RecentAccess.Entry> load(MainActivity host) {
        try {
            String raw = host.getSharedPreferences("victorcria",
                    android.content.Context.MODE_PRIVATE)
                    .getString(PREF, "");
            return RecentAccess.decode(raw);
        } catch (Exception e) {
            return new java.util.ArrayList<>();
        }
    }

    private static void save(MainActivity host,
                             java.util.List<RecentAccess.Entry> list) {
        try {
            host.getSharedPreferences("victorcria",
                    android.content.Context.MODE_PRIVATE).edit()
                    .putString(PREF, RecentAccess.encode(list))
                    .apply();
        } catch (Exception ignored) { }
    }

    /** Registra o caminho atual a cada troca de tela/contexto
     *  (chamado do render): o mais específico manda — imagem
     *  aberta vence a pasta, PDF vence Livros, site vence a aba.
     *  A tela inicial não entra; splash não registra. */
    static void recordCurrent(MainActivity host) {
        if (host.splashShowing || host.store == null) return;
        RecentAccess.Entry entry = currentEntry(host);
        if (entry == null) return;
        java.util.List<RecentAccess.Entry> before = load(host);
        if (!before.isEmpty()
                && before.get(0).key().equals(entry.key())) {
            return; // já é o mais recente: nada a gravar
        }
        save(host, RecentAccess.record(before, entry,
                MainActivity.TAB_PROFILE));
    }

    private static RecentAccess.Entry currentEntry(MainActivity host) {
        if (host.viewerController.open
                && host.viewerController.image != null) {
            String topicId = host.currentTopic != null
                    ? host.currentTopic.id : "";
            if (topicId.isEmpty()) {
                // imagem aberta pela aba Imagens: acha a pasta dela
                for (Store.Topic topic : host.store.topics) {
                    for (Store.ImageItem item : topic.images) {
                        if (item.id.equals(
                                host.viewerController.image.id)) {
                            topicId = topic.id;
                        }
                    }
                }
            }
            return new RecentAccess.Entry(RecentAccess.IMAGE,
                    topicId, host.viewerController.image.id);
        }
        if (host.readerController.readerOpen
                && host.readerController.readerBook != null) {
            return new RecentAccess.Entry(RecentAccess.BOOK,
                    host.readerController.readerBook.id, "");
        }
        if (host.socialWebOpen) {
            String name = host.socialWebName == null
                    ? "" : host.socialWebName.trim();
            if (!name.isEmpty()) {
                for (Store.SocialLink link : host.store.socialLinks) {
                    if (name.equals(link.name)) {
                        return new RecentAccess.Entry(
                                RecentAccess.SITE, link.id, "");
                    }
                }
            }
            return null;
        }
        if (host.currentTopic != null) {
            return new RecentAccess.Entry(RecentAccess.FOLDER,
                    host.currentTopic.id, "");
        }
        if (host.tab == MainActivity.TAB_BOARD && host.boardOpen
                && host.currentBoard != null) {
            return new RecentAccess.Entry(RecentAccess.BOARD,
                    host.currentBoard.id, "");
        }
        if (host.tab == MainActivity.TAB_COLORS
                && host.colorsController.colorsTopic > 0) {
            return new RecentAccess.Entry(RecentAccess.COLORS,
                    String.valueOf(
                            host.colorsController.colorsTopic), "");
        }
        if (host.trashOpen) return null;
        if (host.tab >= 0 && host.tab < 12) {
            return new RecentAccess.Entry(RecentAccess.TAB,
                    String.valueOf(host.tab), "");
        }
        return null;
    }

    static String stamp(MainActivity host) {
        return RecentAccess.encode(load(host));
    }

    // ---------- seção na tela inicial ----------

    private static final String[] COLORS_TOPICS = {
            "Roda", "Paletas salvas", "Paletas do usuário",
            "Meu material", "Mesclar"};

    /** Preenche o container "Últimos acessos" (remontado no
     *  lugar pelo refresh do Perfil quando a lista muda).
     *  Entrada cujo dado sumiu é podada em silêncio. */
    static void fillSection(MainActivity host, LinearLayout box) {
        box.removeAllViews();
        java.util.List<RecentAccess.Entry> list = load(host);
        java.util.List<RecentAccess.Entry> valid =
                new java.util.ArrayList<>();
        for (RecentAccess.Entry e : list) {
            if (resolve(host, e) != null) valid.add(e);
        }
        if (valid.size() != list.size()) save(host, valid);
        TextView title = host.text("Últimos acessos", 20.0f,
                Ui.TEXT, true);
        title.setPadding(0, host.dp(22), 0, host.dp(10));
        box.addView(title);
        if (valid.isEmpty()) {
            box.addView(host.emptyMessage(
                    "Nada por aqui ainda.\n\n"
                    + "Abra uma aba, pasta, imagem, PDF ou "
                    + "prancheta e o caminho fica guardado aqui "
                    + "para voltar num toque."));
            return;
        }
        for (int i = 0; i < valid.size(); i += 2) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp =
                    new LinearLayout.LayoutParams(-1, -2);
            rowLp.bottomMargin = host.dp(
                    ButtonLayoutStandard.STACK_GAP_DP);
            row.setLayoutParams(rowLp);
            for (int j = i; j < Math.min(i + 2, valid.size()); j++) {
                View card = card(host, valid.get(j));
                LinearLayout.LayoutParams cell =
                        new LinearLayout.LayoutParams(0, -2, 1.0f);
                if (j == i) {
                    cell.rightMargin = host.dp(
                            ButtonLayoutStandard.ROW_GAP_DP);
                }
                card.setLayoutParams(cell);
                row.addView(card);
            }
            if (valid.size() - i == 1) {
                View spacer = new View(host);
                LinearLayout.LayoutParams cell =
                        new LinearLayout.LayoutParams(0, 1, 1.0f);
                cell.leftMargin = host.dp(
                        ButtonLayoutStandard.ROW_GAP_DP);
                spacer.setLayoutParams(cell);
                row.addView(spacer);
            }
            box.addView(row);
        }
    }

    /** Título + subtítulo + miniatura/ícone resolvidos dos
     *  dados atuais; null quando o caminho não existe mais. */
    private static final class Resolved {
        String title;
        String subtitle;
        String emojiLabel;
        Store.ImageItem thumbImage;
        Store.Book thumbBook;
    }

    private static Resolved resolve(MainActivity host,
                                    RecentAccess.Entry e) {
        Resolved r = new Resolved();
        switch (e.kind) {
            case RecentAccess.TAB: {
                int tab = parseInt(e.id, -1);
                if (tab < 0 || tab >= 12
                        || tab == MainActivity.TAB_PROFILE) {
                    return null;
                }
                r.title = BottomNav.tabName(tab);
                r.subtitle = "Aba do app";
                r.emojiLabel = BottomNav.TAB_LABELS[tab];
                return r;
            }
            case RecentAccess.FOLDER: {
                Store.Topic topic = findTopic(host, e.id);
                if (topic == null) return null;
                r.title = topic.name;
                r.subtitle = "Pasta · " + topic.images.size()
                        + (topic.images.size() == 1
                                ? " imagem" : " imagens");
                r.emojiLabel = "🗂️  Pastas";
                if (!topic.images.isEmpty()) {
                    r.thumbImage = topic.images.get(0);
                }
                return r;
            }
            case RecentAccess.IMAGE: {
                Store.Topic topic = findTopic(host, e.id);
                Store.ImageItem image = null;
                if (topic != null) {
                    for (Store.ImageItem item : topic.images) {
                        if (e.extra.equals(item.id)) image = item;
                    }
                }
                if (image == null) return null;
                r.title = image.title != null
                        && !image.title.trim().isEmpty()
                        ? image.title.trim() : "Imagem";
                r.subtitle = "Imagem · " + topic.name;
                r.emojiLabel = "🖼️  Imagens";
                r.thumbImage = image;
                return r;
            }
            case RecentAccess.BOOK: {
                for (Store.Book book : host.store.books) {
                    if (e.id.equals(book.id)) {
                        r.title = book.title;
                        r.subtitle = "PDF"
                                + (book.pageCount > 0
                                        ? " · " + book.pageCount
                                                + " páginas" : "");
                        r.emojiLabel = "📚  Livros";
                        r.thumbBook = book;
                        return r;
                    }
                }
                return null;
            }
            case RecentAccess.BOARD: {
                for (Store.Board board : host.store.boards) {
                    if (e.id.equals(board.id)) {
                        r.title = board.name;
                        r.subtitle = "Prancheta";
                        r.emojiLabel = "🎨  Prancheta";
                        return r;
                    }
                }
                return null;
            }
            case RecentAccess.COLORS: {
                int topic = parseInt(e.id, -1);
                if (topic < 0 || topic >= COLORS_TOPICS.length) {
                    return null;
                }
                r.title = COLORS_TOPICS[topic];
                r.subtitle = "Cores";
                r.emojiLabel = "🌈  Cores";
                return r;
            }
            case RecentAccess.SITE: {
                for (Store.SocialLink link : host.store.socialLinks) {
                    if (e.id.equals(link.id)) {
                        r.title = link.name;
                        r.subtitle = "Site salvo";
                        r.emojiLabel = "🔗  Histórico de links";
                        return r;
                    }
                }
                return null;
            }
            default:
                return null;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static Store.Topic findTopic(MainActivity host,
                                         String id) {
        if (id == null || id.isEmpty()) return null;
        for (Store.Topic topic : host.store.topics) {
            if (id.equals(topic.id)) return topic;
        }
        return null;
    }


    /** Recentes do hero: fileira unica de ate 4, so icone (ou
     *  miniatura) e nome resumido, sem caixa nem subtitulo,
     *  ocupando o espaco vazio abaixo de nome/foco/data.
     *  Vazio = secao escondida, sem mensagem ocupando a tela.
     *  onOpen decide a saida da tela inicial antes de reabrir. */
    static void fillHeroSection(MainActivity host, LinearLayout box,
            java.util.function.Consumer<RecentAccess.Entry> onOpen) {
        box.removeAllViews();
        java.util.List<RecentAccess.Entry> list = load(host);
        java.util.List<RecentAccess.Entry> valid =
                new java.util.ArrayList<>();
        for (RecentAccess.Entry e : list) {
            if (resolve(host, e) != null) valid.add(e);
        }
        if (valid.size() != list.size()) save(host, valid);
        if (valid.isEmpty()) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        TextView title = host.text("Últimos acessos", 13.0f,
                Ui.TEXT_DIM, true);
        title.setTag("vc-hero-recents-title");
        title.setPadding(0, 0, 0, host.dp(10));
        box.addView(title);
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        for (int i = 0; i < valid.size(); i++) {
            View cell = heroCell(host, valid.get(i), onOpen);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i > 0) lp.leftMargin = host.dp(8);
            cell.setLayoutParams(lp);
            row.addView(cell);
        }
        box.addView(row);
    }

    private static View heroCell(MainActivity host,
            RecentAccess.Entry entry,
            java.util.function.Consumer<RecentAccess.Entry> onOpen) {
        Resolved r = resolve(host, entry);
        LinearLayout cell = new LinearLayout(host);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        // so icone e nome resumido: sem caixa, sem moldura
        cell.setBackground(UiChrome.looseButtonBg(host.dp(20)));
        cell.setClickable(true);
        cell.setFocusable(true);
        if (r == null) return cell;
        int screenDp = (int) (host.getResources()
                .getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        // teto pela largura real da celula (4 lado a lado):
        // icone maior sem encostar no vizinho nem cortar
        int iconDp = Math.min(Math.max(60, screenDp / 4 - 12),
                Math.max(56, Design.recentIconDp(
                        Appearance.recentIconPercent)));
        FrameLayout thumb = new FrameLayout(host);
        boolean media = r.thumbImage != null || r.thumbBook != null;
        if (media) {
            thumb.setClipToOutline(true);
            thumb.setOutlineProvider(
                    new android.view.ViewOutlineProvider() {
                        @Override public void getOutline(View view,
                                android.graphics.Outline outline) {
                            outline.setRoundRect(0, 0,
                                    view.getWidth(), view.getHeight(),
                                    host.dp(18));
                        }
                    });
        }
        LinearLayout.LayoutParams thumbLp =
                new LinearLayout.LayoutParams(host.dp(iconDp),
                        host.dp(iconDp));
        thumbLp.gravity = Gravity.CENTER_HORIZONTAL;
        thumb.setLayoutParams(thumbLp);
        if (r.thumbImage != null) {
            ImageView img = new ImageView(host);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.addView(img, new FrameLayout.LayoutParams(-1, -1));
            host.loadThumbInto(img, r.thumbImage);
        } else if (r.thumbBook != null) {
            ImageView img = new ImageView(host);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            TextView fallback = host.text("📚", 28.0f,
                    Ui.TEXT_DIM, false);
            fallback.setGravity(Gravity.CENTER);
            thumb.addView(fallback,
                    new FrameLayout.LayoutParams(-1, -1));
            thumb.addView(img, new FrameLayout.LayoutParams(-1, -1));
            host.loadBookThumbInto(img, fallback, r.thumbBook);
        } else {
            ImageView icon = new ImageView(host);
            icon.setBackground(null);
            icon.setImageDrawable(AppIcons.forLabel(
                    r.emojiLabel.substring(
                            0, r.emojiLabel.indexOf(' ')),
                    host.dp(iconDp), 0));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setClickable(false);
            icon.setFocusable(false);
            thumb.addView(icon, new FrameLayout.LayoutParams(-1, -1));
        }
        cell.addView(thumb);
        TextView name = host.text(r.title, 12.0f, Ui.TEXT, true);
        name.setTag("vc-hero-recents-name");
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, host.dp(7), 0, 0);
        cell.addView(name);
        cell.setContentDescription("Abrir " + r.title);
        cell.setOnClickListener(v -> {
            if (onOpen != null) onOpen.accept(entry);
            else open(host, entry);
        });
        return cell;
    }

    private static View card(MainActivity host,
                             RecentAccess.Entry entry) {
        Resolved r = resolve(host, entry);
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        // sem caixa/cartao: icone ou miniatura e nome soltos
        // sobre o fundo, como os botoes de acao
        card.setBackground(UiChrome.looseButtonBg(host.dp(20)));
        card.setPadding(host.dp(14), host.dp(14),
                host.dp(14), host.dp(14));
        card.setClickable(true);
        card.setFocusable(true);
        if (r == null) return card;
        FrameLayout thumbFrame = new FrameLayout(host);
        // miniatura de midia tem superficie e recorte; icone de
        // aba/caminho fica SOLTO no cartao: sem caixinha, sem
        // moldura, sem recorte e sem botao atras dele
        if (r.thumbImage != null || r.thumbBook != null) {
            thumbFrame.setBackground(null); // midia solta, sem caixa
            thumbFrame.setClipToOutline(true);
            thumbFrame.setOutlineProvider(
                    new android.view.ViewOutlineProvider() {
                        @Override
                        public void getOutline(View view,
                                android.graphics.Outline outline) {
                            outline.setRoundRect(0, 0, view.getWidth(),
                                    view.getHeight(), host.dp(16));
                        }
                    });
        }
        int recentDp = Design.recentIconDp(
                Appearance.recentIconPercent);
        // teto pela largura real do cartão (metade da tela):
        // em escala máxima o glifo preenche sem vazar/cortar
        int screenDp = (int) (host.getResources()
                .getDisplayMetrics().widthPixels
                / host.getResources().getDisplayMetrics().density);
        int recentShownDp = Math.min(recentDp,
                Math.max(72, screenDp / 2 - 56));
        boolean mediaThumb = r.thumbImage != null
                || r.thumbBook != null;
        LinearLayout.LayoutParams thumbLp =
                new LinearLayout.LayoutParams(-1,
                        host.dp(mediaThumb ? 112
                                : Math.max(112,
                                        recentShownDp + 16)));
        thumbLp.bottomMargin = host.dp(10);
        thumbFrame.setLayoutParams(thumbLp);
        if (r.thumbImage != null) {
            ImageView img = new ImageView(host);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumbFrame.addView(img,
                    new FrameLayout.LayoutParams(-1, -1));
            host.loadThumbInto(img, r.thumbImage);
        } else if (r.thumbBook != null) {
            ImageView img = new ImageView(host);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            TextView fallback = host.text("📚", 28.0f,
                    Ui.TEXT_DIM, false);
            fallback.setGravity(Gravity.CENTER);
            thumbFrame.addView(fallback,
                    new FrameLayout.LayoutParams(-1, -1));
            thumbFrame.addView(img,
                    new FrameLayout.LayoutParams(-1, -1));
            host.loadBookThumbInto(img, fallback, r.thumbBook);
        } else {
            // so o desenho do icone, solto: ImageView sem fundo,
            // sem moldura/caixa/botao atras do glifo; titulo e
            // subtitulo seguem embaixo, no mesmo canto
            ImageView icon = new ImageView(host);
            icon.setBackground(null);
            icon.setImageDrawable(AppIcons.forLabel(
                    r.emojiLabel.substring(
                            0, r.emojiLabel.indexOf(' ')),
                    host.dp(recentShownDp), 0));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setClickable(false);
            icon.setFocusable(false);
            FrameLayout.LayoutParams iconLp =
                    new FrameLayout.LayoutParams(
                            host.dp(recentShownDp + 8),
                            host.dp(recentShownDp + 8),
                            Gravity.CENTER);
            thumbFrame.addView(icon, iconLp);
        }
        card.addView(thumbFrame);
        TextView title = host.text(r.title, 16.0f, Ui.TEXT, true);
        title.setMaxLines(2);
        title.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        card.addView(title);
        TextView subtitle = host.text(r.subtitle, 12.0f,
                Ui.TEXT_DIM, false);
        subtitle.setPadding(0, host.dp(3), 0, 0);
        subtitle.setMaxLines(1);
        subtitle.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        card.addView(subtitle);
        card.setContentDescription(
                "Abrir " + r.title + " · " + r.subtitle);
        card.setOnClickListener(v -> open(host, entry));
        return card;
    }

    /** Reabre o caminho guardado; voltar retorna um nível à
     *  tela inicial pela pilha de navegação. */
    static void open(MainActivity host, RecentAccess.Entry e) {
        switch (e.kind) {
            case RecentAccess.TAB: {
                int tab = parseInt(e.id, -1);
                if (tab >= 0 && tab < 12) {
                    MainMenuViews.goTabFromBar(host, tab);
                }
                break;
            }
            case RecentAccess.FOLDER: {
                Store.Topic topic = findTopic(host, e.id);
                if (topic == null) return;
                host.clearSearchState();
                host.tab = MainActivity.TAB_FOLDERS;
                host.currentTopic = topic;
                host.trashOpen = false;
                host.render();
                break;
            }
            case RecentAccess.IMAGE: {
                Store.Topic topic = findTopic(host, e.id);
                if (topic == null) return;
                for (Store.ImageItem item : topic.images) {
                    if (e.extra.equals(item.id)) {
                        host.clearSearchState();
                        host.tab = MainActivity.TAB_FOLDERS;
                        host.currentTopic = topic;
                        host.trashOpen = false;
                        host.render();
                        host.openViewer(topic, item);
                        return;
                    }
                }
                break;
            }
            case RecentAccess.BOOK: {
                for (Store.Book book : host.store.books) {
                    if (e.id.equals(book.id)) {
                        host.clearSearchState();
                        host.tab = MainActivity.TAB_BOOKS;
                        host.currentTopic = null;
                        host.trashOpen = false;
                        host.render();
                        host.readerController.openReader(book);
                        return;
                    }
                }
                break;
            }
            case RecentAccess.BOARD: {
                for (Store.Board board : host.store.boards) {
                    if (e.id.equals(board.id)) {
                        host.openBoard(board);
                        return;
                    }
                }
                break;
            }
            case RecentAccess.COLORS: {
                int topic = parseInt(e.id, -1);
                if (topic < 0 || topic >= COLORS_TOPICS.length) {
                    return;
                }
                host.clearSearchState();
                host.tab = MainActivity.TAB_COLORS;
                host.currentTopic = null;
                host.trashOpen = false;
                host.colorsController.colorsTopic = topic;
                host.render();
                break;
            }
            case RecentAccess.SITE: {
                for (Store.SocialLink link : host.store.socialLinks) {
                    if (e.id.equals(link.id)) {
                        host.openSocialLink(link);
                        return;
                    }
                }
                break;
            }
            default:
                break;
        }
    }
}
