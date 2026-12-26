package com.victor.victorcria;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Conteudo real de cada aba para a previa do VICTOR 001
 *  no espaco da capa: monta a tela resumida a partir dos
 *  dados vivos do app (imagens, pastas, pranchetas,
 *  livros, paletas, aulas, sites, perfil, temas),
 *  preenchendo todo o espaco — nunca icone solto com
 *  fundo vazio, tenha a aba sido visitada ou nao. */
final class TabPreviewContent {
    private TabPreviewContent() { }

    static View build(MainActivity host, int tab) {
        Store store = host.store;
        LinearLayout root = new LinearLayout(host);
        root.setOrientation(1);
        root.setPadding(host.dp(22), host.dp(34),
                host.dp(22), host.dp(18));
        root.setBackground(UiChrome.reflectiveSurfaceBg(
                host, Ui.BG, 0f, 255));
        TextView name = host.text(TabLabels.tabName(tab),
                25f, Ui.TEXT, true);
        name.setTypeface(Appearance.typeface(true));
        root.addView(name);
        TextView sub = host.text(subtitle(host, tab),
                13.5f, Ui.TEXT_DIM, false);
        sub.setTypeface(Appearance.typeface(false));
        sub.setPadding(0, host.dp(2), 0, host.dp(12));
        root.addView(sub);
        View body = body(host, tab, store);
        root.addView(body, new LinearLayout.LayoutParams(
                -1, 0, 1f));
        return root;
    }

    private static String subtitle(MainActivity host, int tab) {
        Store s = host.store;
        int images = 0;
        for (Store.Topic t : s.topics) images += t.images.size();
        switch (tab) {
            case MainActivity.TAB_IMAGES:
                return images + " imagens";
            case MainActivity.TAB_FOLDERS:
                return s.topics.size() + " pastas · "
                        + images + " imagens";
            case MainActivity.TAB_BOARD:
                return s.boards.size() + " pranchetas";
            case MainActivity.TAB_BOOKS:
                return s.books.size() + " livros";
            case MainActivity.TAB_LESSONS:
                return s.favoriteLessons.size()
                        + " aulas favoritas";
            case MainActivity.TAB_COLORS:
                return s.palettes.size() + " paletas salvas";
            case MainActivity.TAB_PROFILE:
                return s.profileFocus == null
                        || s.profileFocus.isEmpty()
                        ? "Seu perfil" : s.profileFocus;
            case MainActivity.TAB_HISTORY:
                return s.socialLinks.size() + " sites salvos";
            case MainActivity.TAB_THEME_STORE:
                return "Temas, ícones e fontes";
            case MainActivity.TAB_BACKUP:
                return "Backup completo e Drive";
            case MainActivity.TAB_HELP:
                return "Como usar cada parte do app";
            default:
                return "Toque de novo no ícone para entrar";
        }
    }

    private static java.util.List<Store.ImageItem> allImages(
            Store s) {
        java.util.List<Store.ImageItem> out =
                new java.util.ArrayList<>();
        for (Store.Topic t : s.topics) out.addAll(t.images);
        return out;
    }

    private static Store.ImageItem imageById(Store s,
            String id) {
        if (id == null) return null;
        for (Store.Topic t : s.topics) {
            for (Store.ImageItem i : t.images) {
                if (id.equals(i.id)) return i;
            }
        }
        return null;
    }

    private static ImageView thumb(MainActivity host,
            Store.ImageItem item) {
        ImageView iv = new ImageView(host);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(Ui.SURFACE_ALT);
        iv.setClipToOutline(true);
        iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v,
                    android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(),
                        v.getHeight(), host.dp(14));
            }
        });
        if (item != null) host.loadThumbInto(iv, item);
        return iv;
    }

    /** Grade de miniaturas preenchendo o corpo inteiro. */
    private static View imageGrid(MainActivity host,
            java.util.List<Store.ImageItem> items,
            int cols, int rows) {
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(1);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                Store.ImageItem item = items.isEmpty() ? null
                        : items.get(idx % items.size());
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0, -1, 1f);
                if (c > 0) lp.leftMargin = host.dp(8);
                row.addView(thumb(host, item), lp);
            }
            LinearLayout.LayoutParams rlp =
                    new LinearLayout.LayoutParams(-1, 0, 1f);
            if (r > 0) rlp.topMargin = host.dp(8);
            grid.addView(row, rlp);
        }
        return grid;
    }

    /** Celula de miniatura real (capa de PDF, aula,
     *  imagem) com cantos arredondados, preenchendo a
     *  grade — previa nunca e so pontinho colorido. */
    private static FrameLayout thumbCell(MainActivity host) {
        FrameLayout cell = new FrameLayout(host);
        cell.setBackgroundColor(Ui.SURFACE_ALT);
        cell.setClipToOutline(true);
        cell.setOutlineProvider(
                new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View v,
                            android.graphics.Outline o) {
                        o.setRoundRect(0, 0, v.getWidth(),
                                v.getHeight(), host.dp(14));
                    }
                });
        return cell;
    }

    private static View cellGrid(MainActivity host,
            java.util.List<View> cells, int cols, int rows) {
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(1);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                View cell = cells.isEmpty()
                        ? thumbCell(host)
                        : cells.get(idx % cells.size());
                // celula repetida nao pode ter dois pais:
                // nas repeticoes entra uma copia vazia com
                // a mesma superficie
                if (cell.getParent() != null) {
                    cell = thumbCell(host);
                }
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0, -1, 1f);
                if (c > 0) lp.leftMargin = host.dp(8);
                row.addView(cell, lp);
            }
            LinearLayout.LayoutParams rlp =
                    new LinearLayout.LayoutParams(-1, 0, 1f);
            if (r > 0) rlp.topMargin = host.dp(8);
            grid.addView(row, rlp);
        }
        return grid;
    }

    /** Capas reais dos PDFs (primeira pagina), pelo
     *  mesmo carregador da grade de Livros. */
    private static View bookGrid(MainActivity host,
            Store s) {
        java.util.List<View> cells =
                new java.util.ArrayList<>();
        for (int i = 0; i < 6 && !s.books.isEmpty(); i++) {
            Store.Book b = s.books.get(i % s.books.size());
            FrameLayout cell = thumbCell(host);
            ImageView iv = new ImageView(host);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cell.addView(iv, new FrameLayout.LayoutParams(
                    -1, -1));
            TextView ph = host.text(
                    b.title == null ? "PDF" : b.title,
                    13f, Ui.TEXT_DIM, true);
            ph.setGravity(Gravity.CENTER);
            ph.setPadding(host.dp(8), host.dp(8),
                    host.dp(8), host.dp(8));
            cell.addView(ph, new FrameLayout.LayoutParams(
                    -1, -1));
            host.loadBookThumbInto(iv, ph, b);
            cells.add(cell);
        }
        return cellGrid(host, cells, 3, 2);
    }

    /** Miniaturas reais das aulas favoritas (YouTube),
     *  pelo mesmo carregador da aba Aulas. */
    private static View lessonGrid(MainActivity host,
            Store s) {
        java.util.List<View> cells =
                new java.util.ArrayList<>();
        for (int i = 0; i < 6
                && !s.favoriteLessons.isEmpty(); i++) {
            Store.FavoriteLesson f = s.favoriteLessons
                    .get(i % s.favoriteLessons.size());
            FrameLayout cell = thumbCell(host);
            ImageView iv = new ImageView(host);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cell.addView(iv, new FrameLayout.LayoutParams(
                    -1, -1));
            host.lessonsController.loadLessonThumbInto(iv,
                    LessonConvert.videoFromFavorite(f));
            cells.add(cell);
        }
        return cellGrid(host, cells, 3, 2);
    }

    /** Linhas de sites com o favicon real de cada um. */
    private static View siteRows(MainActivity host,
            Store s) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        int n = Math.max(1,
                Math.min(5, s.socialLinks.size()));
        for (int i = 0; i < n; i++) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (s.socialLinks.isEmpty()) {
                row.addView(host.text(
                        "Ainda nada aqui", 16f,
                        Ui.TEXT, true));
            } else {
                Store.SocialLink l = s.socialLinks.get(i);
                row.addView(SiteFavicons.badgeView(
                        host, l.url, l.name, 44));
                LinearLayout texts = new LinearLayout(host);
                texts.setOrientation(1);
                texts.setPadding(host.dp(12), 0, 0, 0);
                TextView t = host.text(l.name, 16f,
                        Ui.TEXT, true);
                t.setMaxLines(1);
                t.setEllipsize(android.text.TextUtils
                        .TruncateAt.END);
                texts.addView(t);
                TextView u = host.text(l.url, 12.5f,
                        Ui.TEXT_DIM, false);
                u.setMaxLines(1);
                u.setEllipsize(android.text.TextUtils
                        .TruncateAt.END);
                texts.addView(u);
                row.addView(texts,
                        new LinearLayout.LayoutParams(
                                0, -2, 1f));
            }
            box.addView(row,
                    new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        return box;
    }

    private static View row(MainActivity host, String title,
            String sub, int dot) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(0);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View d = new View(host);
        android.graphics.drawable.GradientDrawable g =
                new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable
                .GradientDrawable.OVAL);
        g.setColor(dot);
        d.setBackground(g);
        row.addView(d, new LinearLayout.LayoutParams(
                host.dp(14), host.dp(14)));
        LinearLayout texts = new LinearLayout(host);
        texts.setOrientation(1);
        texts.setPadding(host.dp(12), 0, 0, 0);
        TextView t = host.text(title == null ? "" : title,
                16f, Ui.TEXT, true);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils
                .TruncateAt.END);
        texts.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = host.text(sub, 12.5f,
                    Ui.TEXT_DIM, false);
            s.setMaxLines(1);
            s.setEllipsize(android.text.TextUtils
                    .TruncateAt.END);
            texts.addView(s);
        }
        row.addView(texts, new LinearLayout.LayoutParams(
                0, -2, 1f));
        return row;
    }

    private static View rows(MainActivity host,
            java.util.List<String[]> items) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        // pontos nas cores vivas das paletas aprovadas
        int[] dots = {0xFF7B1FE0, 0xFFE20C75,
                0xFFFF7A59, 0xFFF26D0D};
        int n = Math.max(1, Math.min(5, items.size()));
        for (int i = 0; i < n; i++) {
            String[] it = items.isEmpty()
                    ? new String[]{"Ainda nada aqui",
                            "Toque de novo para entrar"}
                    : items.get(i);
            box.addView(row(host, it[0], it[1],
                    dots[i % dots.length]),
                    new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        return box;
    }

    private static View body(MainActivity host, int tab,
            Store s) {
        switch (tab) {
            case MainActivity.TAB_IMAGES:
                return imageGrid(host, allImages(s), 3, 3);
            case MainActivity.TAB_FOLDERS: {
                java.util.List<Store.ImageItem> covers =
                        new java.util.ArrayList<>();
                for (Store.Topic t : s.topics) {
                    if (!t.images.isEmpty()) {
                        covers.add(t.images.get(0));
                    }
                }
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                box.addView(imageGrid(host, covers, 3, 2),
                        new LinearLayout.LayoutParams(-1, 0, 2f));
                java.util.List<String[]> names =
                        new java.util.ArrayList<>();
                for (Store.Topic t : s.topics) {
                    names.add(new String[]{t.name,
                            t.images.size() + " imagens"});
                }
                box.addView(rows(host, names),
                        new LinearLayout.LayoutParams(-1, 0, 1.4f));
                return box;
            }
            case MainActivity.TAB_BOARD: {
                java.util.List<Store.ImageItem> imgs =
                        new java.util.ArrayList<>();
                java.util.List<String[]> names =
                        new java.util.ArrayList<>();
                for (Store.Board b : s.boards) {
                    names.add(new String[]{b.name,
                            b.items.size() + " imagens"});
                    for (Store.BoardItem bi : b.items) {
                        Store.ImageItem im =
                                imageById(s, bi.imageId);
                        if (im != null) imgs.add(im);
                    }
                }
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                box.addView(imageGrid(host,
                        imgs.isEmpty() ? allImages(s) : imgs,
                        3, 2),
                        new LinearLayout.LayoutParams(-1, 0, 2f));
                box.addView(rows(host, names),
                        new LinearLayout.LayoutParams(-1, 0, 1.4f));
                return box;
            }
            case MainActivity.TAB_BOOKS: {
                // capas reais dos PDFs preenchendo a
                // previa, titulos embaixo (antes era so
                // pontinho + titulo, sem conteudo)
                java.util.List<String[]> items =
                        new java.util.ArrayList<>();
                for (Store.Book b : s.books) {
                    items.add(new String[]{b.title,
                            b.pageCount > 0
                                    ? b.pageCount + " páginas"
                                    : "PDF"});
                }
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                box.addView(bookGrid(host, s),
                        new LinearLayout.LayoutParams(
                                -1, 0, 2.2f));
                box.addView(rows(host, items),
                        new LinearLayout.LayoutParams(
                                -1, 0, 1.3f));
                return box;
            }
            case MainActivity.TAB_LESSONS: {
                java.util.List<String[]> items =
                        new java.util.ArrayList<>();
                for (Store.FavoriteLesson f
                        : s.favoriteLessons) {
                    items.add(new String[]{f.title, f.channel});
                }
                for (Store.StudyItem it : s.studyItems) {
                    items.add(new String[]{it.title,
                            "Estudando"});
                }
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                if (!s.favoriteLessons.isEmpty()) {
                    box.addView(lessonGrid(host, s),
                            new LinearLayout.LayoutParams(
                                    -1, 0, 2.2f));
                }
                box.addView(rows(host, items),
                        new LinearLayout.LayoutParams(
                                -1, 0, 1.3f));
                return box;
            }
            case MainActivity.TAB_COLORS: {
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                int n = Math.max(1,
                        Math.min(4, s.palettes.size()));
                for (int i = 0; i < n; i++) {
                    LinearLayout strip = new LinearLayout(host);
                    strip.setOrientation(0);
                    java.util.List<String> colors =
                            s.palettes.isEmpty()
                                    ? java.util.Arrays.asList(
                                            "#FF6B4A", "#E8B04B",
                                            "#4AC8FF", "#8A5BFF")
                                    : s.palettes.get(i).colors;
                    for (String hex : colors) {
                        View sw = new View(host);
                        try {
                            sw.setBackgroundColor(
                                    Color.parseColor(hex));
                        } catch (Exception e) {
                            sw.setBackgroundColor(Ui.ACCENT);
                        }
                        strip.addView(sw,
                                new LinearLayout.LayoutParams(
                                        0, -1, 1f));
                    }
                    LinearLayout.LayoutParams lp =
                            new LinearLayout.LayoutParams(
                                    -1, 0, 1f);
                    if (i > 0) lp.topMargin = host.dp(10);
                    box.addView(strip, lp);
                }
                return box;
            }
            case MainActivity.TAB_PROFILE: {
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                java.util.List<String[]> items =
                        new java.util.ArrayList<>();
                items.add(new String[]{
                        s.profileName == null
                                || s.profileName.isEmpty()
                                ? "Seu nome" : s.profileName,
                        s.profileFocus});
                for (Store.SocialLink l : s.socialLinks) {
                    items.add(new String[]{l.name, l.url});
                }
                box.addView(imageGrid(host, allImages(s), 4, 1),
                        new LinearLayout.LayoutParams(-1, 0, 1f));
                box.addView(rows(host, items),
                        new LinearLayout.LayoutParams(-1, 0, 2f));
                return box;
            }
            case MainActivity.TAB_HISTORY:
                return siteRows(host, s);
            case MainActivity.TAB_THEME_STORE: {
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                // previa da loja: as 4 paletas aprovadas do pacote
                String[][] palettes = {
                        {"Ultravioleta", "#2A0A5E", "#7B1FE0", "#F92EDC"},
                        {"Rosa Incandescente", "#3D0A2E", "#E20C75", "#F74D97"},
                        {"Coral Ameixa", "#2E0A1E", "#B81F4D", "#FF7A59"},
                        {"Sol Laranja", "#331A00", "#F26D0D", "#FFC93C"}};
                for (int i = 0; i < palettes.length; i++) {
                    String[] p = palettes[i];
                    LinearLayout strip = new LinearLayout(host);
                    strip.setOrientation(0);
                    strip.setGravity(Gravity.CENTER_VERTICAL);
                    String[] cols = {p[1], p[2], p[3]};
                    for (String col : cols) {
                        View sw = new View(host);
                        try { sw.setBackgroundColor(Color.parseColor(col)); } catch (Exception e) { sw.setBackgroundColor(Ui.ACCENT); }
                        LinearLayout.LayoutParams slp =
                                new LinearLayout.LayoutParams(
                                        0, host.dp(44), 1f);
                        strip.addView(sw, slp);
                    }
                    TextView t = host.text(p[0], 15f,
                            Ui.TEXT, true);
                    t.setPadding(host.dp(12), 0, 0, 0);
                    strip.addView(t,
                            new LinearLayout.LayoutParams(0, -2, 2f));
                    box.addView(strip,
                            new LinearLayout.LayoutParams(-1, 0, 1f));
                }
                return box;
            }
            case MainActivity.TAB_BACKUP: {
                java.util.List<String[]> items =
                        new java.util.ArrayList<>();
                items.add(new String[]{"Backup completo",
                        s.topics.size() + " pastas · "
                                + s.books.size() + " livros"});
                items.add(new String[]{"Google Drive",
                        "Cópia na nuvem"});
                items.add(new String[]{"Restaurar",
                        "Importar backup salvo"});
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                box.addView(imageGrid(host, allImages(s),
                        4, 1),
                        new LinearLayout.LayoutParams(
                                -1, 0, 1f));
                box.addView(rows(host, items),
                        new LinearLayout.LayoutParams(
                                -1, 0, 2f));
                return box;
            }
            default: {
                java.util.List<String[]> items =
                        new java.util.ArrayList<>();
                items.add(new String[]{
                        TabLabels.tabName(tab),
                        "Toque de novo no ícone para entrar"});
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(1);
                box.addView(imageGrid(host, allImages(s),
                        3, 2),
                        new LinearLayout.LayoutParams(
                                -1, 0, 2.2f));
                box.addView(rows(host, items),
                        new LinearLayout.LayoutParams(
                                -1, 0, 1.3f));
                return box;
            }
        }
    }
}
