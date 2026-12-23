package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Núcleo da prancheta: escolher/adicionar imagens, opções
 *  (renomear/excluir), importações e a tela do quadro.
 *  Extraído da MainActivity sem mudar comportamento. */
final class BoardController {
    private BoardController() { }

    static void addFolderSelectionToBoard(MainActivity host, Store.Topic topic, final List<Store.ImageItem> list) {
        if (list.isEmpty()) {
            return;
        }
        if (host.store.boards.size() == 1) {
            host.addImagesToBoardAndOpen(list, host.store.boards.get(0), true);
        } else if (host.store.boards.size() > 1) {
            host.boardPickerDialog("Adicionar a qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda128
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m9xec34a6df(host, list, (Store.Board) obj);
                }
            });
        } else {
            host.promptName("Nova prancheta", topic.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda129
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m10x6073df3e(host, list, (String) obj);
                }
            });
        }
    }

    static void m44lambda$chooseBoardForImage$59$comvictorvictorcriaMainActivity(MainActivity host, Store.ImageItem imageItem, final Store.Board board) {
        Iterator<Store.BoardItem> it = board.items.iterator();
        while (it.hasNext()) {
            if (it.next().imageId.equals(imageItem.id)) {
                NotesDialog.showSmooth(host.themedDialog().setTitle("Já está lá").setMessage("Esta imagem já está na prancheta \"" + board.name + "\", então não dupliquei.").setPositiveButton("Abrir prancheta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda181
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i) {
                        m11lambda$addImageToBoard$60$comvictorvictorcriaMainActivity(host, board, dialogInterface, i);
                    }
                }).setNegativeButton("Continuar aqui", (DialogInterface.OnClickListener) null).create(), null);
                return;
            }
        }
        float aspectHeight = host.aspectHeight(host.store.imageFile(imageItem), 240.0f);
        float[] freeBoardPosition = host.freeBoardPosition(board, 240.0f, aspectHeight);
        board.items.add(new Store.BoardItem(UUID.randomUUID().toString(), imageItem.id, freeBoardPosition[0], freeBoardPosition[1], 240.0f, aspectHeight));
        host.store.save();
        NotesDialog.showSmooth(host.themedDialog().setTitle("Adicionada à prancheta").setMessage("Imagem adicionada à prancheta \"" + board.name + "\".").setPositiveButton("Abrir prancheta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda182
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                m12lambda$addImageToBoard$61$comvictorvictorcriaMainActivity(host, board, dialogInterface, i);
            }
        }).setNegativeButton("Continuar aqui", (DialogInterface.OnClickListener) null).create(), null);
    }

    static void addImagesToBoardAndOpen(MainActivity host, List<Store.ImageItem> list, Store.Board board, boolean z) {
        BoardLayout.Placement placement = BoardLayout.placeImages(board, list,
                imageItem -> host.aspectHeight(host.store.imageFile(imageItem), 240.0f));
        if (z && placement.added > 0) {
            BoardLayout.frameNewImages(board, placement.startY,
                    host.getResources().getDisplayMetrics().widthPixels, host.dp(16), host.dp(32));
        }
        host.store.save();
        host.exitSelection();
        host.viewerController.dismissOverlay();
        host.currentTopic = null;
        host.openBoard(board);
        StringBuilder sb = new StringBuilder();
        sb.append(placement.added);
        sb.append(placement.added == 1 ? " imagem adicionada" : " imagens adicionadas");
        sb.append(" à prancheta \"");
        sb.append(board.name);
        sb.append("\".");
        if (placement.duplicates > 0) {
            sb.append(" ");
            sb.append(placement.duplicates);
            sb.append(placement.duplicates == 1 ? " já estava lá." : " já estavam lá.");
        }
        host.toast(sb.toString());
    }

    static void boardOptions(MainActivity host, final Store.Board board) {
        NotesDialog.showSmooth(host.themedDialog().setTitle(board.name).setItems(new String[]{"Renomear prancheta", "Como usar (gestos)", "Excluir prancheta"}, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                m32lambda$boardOptions$178$comvictorvictorcriaMainActivity(host, board, dialogInterface, i);
            }
        }).create(), null);
    }

    static void chooseBoardForImage(MainActivity host, final Store.ImageItem imageItem) {
        host.boardPickerDialog("Adicionar a qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda111
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m44lambda$chooseBoardForImage$59$comvictorvictorcriaMainActivity(host, imageItem, (Store.Board) obj);
            }
        });
    }

    static void chooseBoardForSelection(MainActivity host, final Store.Topic topic) {
        if (host.selectedIds.isEmpty()) {
            return;
        }
        host.boardPickerDialog("Enviar para qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda180
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m45x9c82491f(host, topic, (Store.Board) obj);
            }
        });
    }

    static void chooseFolderImagesForBoard(MainActivity host, final Store.Topic topic) {
        if (topic.images.isEmpty()) {
            host.toast("Esta pasta ainda não tem imagens.");
            return;
        }
        ArrayList arrayList = new ArrayList(topic.images);
        final HashSet hashSet = new HashSet();
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(host.screenBg());
        linearLayout.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(8));
        linearLayout.addView(host.text("Adicionar à prancheta", 20.0f, Ui.TEXT, true));
        StringBuilder sb = new StringBuilder();
        sb.append(topic.name);
        sb.append(" · ");
        sb.append(arrayList.size());
        sb.append(arrayList.size() == 1 ? " imagem" : " imagens");
        sb.append("\nToque curto seleciona · arraste para rolar.");
        TextView text = host.text(sb.toString(), 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, host.dp(host.TAB_LESSONS), 0, host.dp(10));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        Button chip = host.chip("Selecionar todas", false);
        Button chip2 = host.chip("Nenhuma", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams.leftMargin = host.dp(8);
        chip2.setLayoutParams(layoutParams);
        TextView text2 = host.text("↕ rolar", 12.0f, Ui.TEXT_DIM, true);
        text2.setGravity(8388613);
        linearLayout2.addView(chip);
        linearLayout2.addView(chip2);
        linearLayout2.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        final int min = Math.min(Math.max(host.dp(56), ((host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) - host.dp(12)) / host.TAB_LESSONS), Math.max(host.dp(36), (Math.max(host.dp(156), ((int) (host.getResources().getDisplayMetrics().heightPixels * 0.96f)) - host.dp(208)) - host.dp(12)) / host.TAB_LESSONS));
        int min2 = Math.min(host.TAB_LESSONS, (arrayList.size() + 3) / host.TAB_LESSONS);
        GridView gridView = new ElasticGridView(host);
        gridView.setNumColumns(host.TAB_LESSONS);
        gridView.setHorizontalSpacing(host.dp(host.TAB_LESSONS));
        gridView.setVerticalSpacing(host.dp(host.TAB_LESSONS));
        gridView.setStretchMode(2);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setSmoothScrollbarEnabled(true);
        gridView.setFastScrollEnabled(true);
        gridView.setOverScrollMode(0);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, (min2 * min) + (Math.max(0, min2 - 1) * host.dp(host.TAB_LESSONS)));
        layoutParams2.topMargin = host.dp(8);
        gridView.setLayoutParams(layoutParams2);
        linearLayout.addView(gridView);
        final TextView text3 = host.text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
        text3.setGravity(16);
        final Button bigButton = host.bigButton("OK", true);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda252
            @Override // java.lang.Runnable
            public final void run() {
                lambda$chooseFolderImagesForBoard$48(host, text3, hashSet, bigButton);
            }
        };
        final BaseAdapter baseAdapter = new BaseAdapter() { // from class: com.victor.victorcria.MainActivity.6
            @Override // android.widget.Adapter
            public int getCount() {
                return arrayList.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return arrayList.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                FrameLayout frameLayout;
                ImageView imageView;
                View view2;
                TextView text4;
                String str = null;
                if ((view instanceof FrameLayout) && (view.getTag() instanceof Object[])) {
                    frameLayout = (FrameLayout) view;
                    Object[] objArr = (Object[]) frameLayout.getTag();
                    imageView = (ImageView) objArr[0];
                    text4 = (TextView) objArr[1];
                    view2 = (View) objArr[2];
                } else {
                    frameLayout = new FrameLayout(host);
                    imageView = new ImageView(host);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, 8));
                    frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                    view2 = new View(host);
                    view2.setBackgroundColor(1426063360);
                    frameLayout.addView(view2, new FrameLayout.LayoutParams(-1, -1));
                    text4 = host.text("✓", 16.0f, Ui.ACCENT_TEXT, true);
                    text4.setGravity(17);
                    text4.setBackground(host.roundedBg(Ui.SELECT, 14));
                    FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(host.dp(28), host.dp(28));
                    layoutParams3.gravity = 8388661;
                    layoutParams3.setMargins(0, host.dp(host.TAB_LESSONS), host.dp(host.TAB_LESSONS), 0);
                    frameLayout.addView(text4, layoutParams3);
                    frameLayout.setTag(new Object[]{imageView, text4, view2});
                }
                if (!(frameLayout.getLayoutParams() instanceof AbsListView.LayoutParams)
                        || frameLayout.getLayoutParams().height != min) {
                    frameLayout.setLayoutParams(new AbsListView.LayoutParams(-1, min));
                }
                Store.ImageItem imageItem = (Store.ImageItem) arrayList.get(i);
                boolean contains = hashSet.contains(imageItem.id);
                host.loadThumbInto(imageView, imageItem);
                imageView.setAlpha(contains ? 1.0f : 0.72f);
                view2.setVisibility(contains ? 8 : 0);
                text4.setVisibility(contains ? 0 : 8);
                int pad = contains ? host.dp(3) : 0;
                if (frameLayout.getPaddingLeft() != pad) {
                    frameLayout.setPadding(pad, pad, pad, pad);
                    frameLayout.setBackground(contains ? host.roundedBg(Ui.SELECT, 10) : null);
                }
                StringBuilder sb2 = new StringBuilder();
                sb2.append(contains ? "Imagem selecionada" : "Imagem não selecionada");
                if (imageItem.hasTitle()) {
                    str = ": " + imageItem.title.trim();
                } else {
                    str = "";
                }
                sb2.append(str);
                frameLayout.setContentDescription(sb2.toString());
                return frameLayout;
            }
        };
        gridView.setAdapter((ListAdapter) baseAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda253
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                lambda$chooseFolderImagesForBoard$49(host, arrayList, hashSet, baseAdapter, runnable, adapterView, view, i, j);
            }
        });
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda254
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$chooseFolderImagesForBoard$50(host, arrayList, hashSet, baseAdapter, runnable, view);
            }
        });
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda255
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$chooseFolderImagesForBoard$51(host, hashSet, baseAdapter, runnable, view);
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        linearLayout3.setPadding(0, host.dp(8), 0, 0);
        linearLayout3.addView(text3, new LinearLayout.LayoutParams(-2, host.dp(52)));
        Button bigButton2 = host.bigButton("Cancelar", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, host.dp(52), 1.0f);
        layoutParams3.leftMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams3);
        linearLayout3.addView(bigButton2);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, host.dp(52), 1.0f);
        layoutParams4.leftMargin = host.dp(8);
        bigButton.setLayoutParams(layoutParams4);
        linearLayout3.addView(bigButton);
        linearLayout.addView(linearLayout3);
        runnable.run();
        final AlertDialog create = host.themedDialog().setView(linearLayout).create();
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda256
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda257
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m48xf2727206(host, hashSet, arrayList, create, topic, view);
            }
        });
        NotesDialog.showSmooth(create, -1, -2, linearLayout);
    }

    static void m45x9c82491f(MainActivity host, Store.Topic topic, Store.Board board) {
        ArrayList arrayList = new ArrayList();
        for (Store.ImageItem imageItem : topic.images) {
            if (host.selectedIds.contains(imageItem.id)) {
                arrayList.add(imageItem);
            }
        }
        host.addImagesToBoardAndOpen(arrayList, board, false);
    }

    static void m9xec34a6df(MainActivity host, List list, Store.Board board) {
        host.addImagesToBoardAndOpen(list, board, true);
    }

    static void m10x6073df3e(MainActivity host, List list, String str) {
        host.addImagesToBoardAndOpen(list, host.store.addBoard(str), true);
    }

    static void m11lambda$addImageToBoard$60$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, DialogInterface dialogInterface, int i) {
        host.viewerController.dismissOverlay();
        host.currentTopic = null;
        host.openBoard(board);
    }

    static void m12lambda$addImageToBoard$61$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, DialogInterface dialogInterface, int i) {
        host.viewerController.dismissOverlay();
        host.currentTopic = null;
        host.openBoard(board);
    }

    static void m26lambda$boardChooserRow$161$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, View view) {
        host.boardOptions(board);
    }

    static void m27lambda$boardChooserRow$162$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, View view) {
        host.openBoard(board);
    }

    static boolean m28lambda$boardChooserRow$163$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, View view) {
        host.boardOptions(board);
        return true;
    }

    static void m29lambda$boardOptions$175$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, String str) {
        board.name = str;
        host.store.save();
        host.render();
    }

    static void m30lambda$boardOptions$176$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board) {
        host.store.trashBoard(board);
        if (host.currentBoard == board) {
            host.currentBoard = null;
        }
        host.boardOpen = false;
        host.render();
        host.toast("Prancheta movida para a lixeira (30 dias).");
    }

    static void m31lambda$boardOptions$177$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board) {
        host.store.boards.remove(board);
        host.store.save();
        if (host.currentBoard == board) {
            host.currentBoard = null;
        }
        host.boardOpen = false;
        host.render();
        host.toast("Prancheta excluída.");
    }

    static void m32lambda$boardOptions$178$comvictorvictorcriaMainActivity(MainActivity host, final Store.Board board, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            host.promptName("Renomear prancheta", board.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda96
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    m29lambda$boardOptions$175$comvictorvictorcriaMainActivity(host, board, (String) obj);
                }
            });
            return;
        }
        if (i == 1) {
            host.showBoardHelp();
            return;
        }
        host.confirmDelete("Excluir prancheta?", "\"" + board.name + "\" sai do app. As imagens continuam nas pastas." + host.trashNote(), "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                m30lambda$boardOptions$176$comvictorvictorcriaMainActivity(host, board);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda98
            @Override // java.lang.Runnable
            public final void run() {
                m31lambda$boardOptions$177$comvictorvictorcriaMainActivity(host, board);
            }
        });
    }

    static void lambda$chooseFolderImagesForBoard$48(MainActivity host, TextView textView, Set set, Button button) {
        StringBuilder sb = new StringBuilder();
        sb.append(set.size());
        sb.append(set.size() == 1 ? " selecionada" : " selecionadas");
        textView.setText(sb.toString());
        button.setEnabled(!set.isEmpty());
        button.setAlpha(set.isEmpty() ? 0.45f : 1.0f);
    }

    static void lambda$chooseFolderImagesForBoard$49(MainActivity host, List list, Set set, BaseAdapter baseAdapter, Runnable runnable, AdapterView adapterView, View view, int i, long j) {
        String str = ((Store.ImageItem) list.get(i)).id;
        if (!set.remove(str)) {
            set.add(str);
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void lambda$chooseFolderImagesForBoard$50(MainActivity host, List list, Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        Iterator it = list.iterator();
        while (it.hasNext()) {
            set.add(((Store.ImageItem) it.next()).id);
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void lambda$chooseFolderImagesForBoard$51(MainActivity host, Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        set.clear();
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void m48xf2727206(MainActivity host, Set set, List list, AlertDialog alertDialog, Store.Topic topic, View view) {
        if (set.isEmpty()) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Store.ImageItem imageItem = (Store.ImageItem) it.next();
            if (set.contains(imageItem.id)) {
                arrayList.add(imageItem);
            }
        }
        alertDialog.dismiss();
        host.addFolderSelectionToBoard(topic, arrayList);
    }

    static void openBoard(MainActivity host, Store.Board board) {
        if (board == null) {
            return;
        }
        host.clearSearchState();
        host.currentBoard = board;
        host.boardOpen = true;
        host.tab = 2;
        host.render();
        host.maybePromptBreakReminder(board);
    }


    static void askFolderToImportToBoard(MainActivity host, Store.Board board) {
        if (host.store.topics.isEmpty()) { host.toast("Você ainda não tem pastas de imagens."); return; }
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.setBackground(host.popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(host.text("De qual pasta você quer importar?", 15.0f, Ui.TEXT, true));
        for (Store.Topic topic : host.store.topics) {
            Button b = host.bigButton("🗂️ " + topic.name + " (" + topic.images.size() + " imagens)", false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(52));
            lp.topMargin = host.dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                host.askImagesToImportToBoard(board, topic);
            });
            box.addView(b);
        }
        holder[0] = NotesDialog.showSmooth(host.themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).create(), box);
    }

    static void askImagesToImportToBoard(MainActivity host, Store.Board board, Store.Topic topic) {
        host.askImagesListToImportToBoard(board, topic, topic.images,
            "Toque nas imagens de \"" + topic.name + "\" para selecionar:");
    }

    static void askImagesListToImportToBoard(MainActivity host, Store.Board board, Store.Topic topic,
            java.util.List<Store.ImageItem> images, String title) {
        if (images.isEmpty()) { host.toast("Nenhuma imagem nova para escolher."); return; }
        java.util.Set<String> selected = new java.util.HashSet<>();
        ScrollView scroll = new ElasticScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.setBackground(host.popupBg());
        box.addView(host.text(title, 15.0f, Ui.TEXT, true));
        LinearLayout row = null;
        for (int i = 0; i < images.size(); i++) {
            if (i % 3 == 0) { row = new LinearLayout(host); row.setOrientation(0); box.addView(row); }
            Store.ImageItem img = images.get(i);
            // thumb assíncrona com cache (antes: decode da pasta inteira na
            // thread de UI, retendo todos os bitmaps no diálogo)
            FrameLayout cell = new FrameLayout(host);
            ImageView cellImg = new ImageView(host);
            cellImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cellImg.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
            cell.addView(cellImg, new FrameLayout.LayoutParams(-1, -1));
            host.loadThumbInto(cellImg, img);
            TextView cellCheck = host.text("", 28.0f, Ui.ACCENT, true);
            cellCheck.setGravity(17);
            cell.addView(cellCheck, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(110), 1.0f);
            lp.setMargins(host.dp(3), host.dp(3), host.dp(3), host.dp(3));
            cell.setLayoutParams(lp);
            cell.setOnClickListener(v -> {
                if (selected.contains(img.id)) { selected.remove(img.id); cellCheck.setText(""); }
                else { selected.add(img.id); cellCheck.setText("✓"); }
            });
            row.addView(cell);
        }
        scroll.addView(box);
        AlertDialog dialog = NotesDialog.showSmooth(host.themedDialog().setView(scroll)
            .setPositiveButton("Importar selecionadas", (d, w) -> {
                java.util.List<Store.ImageItem> chosen =
                        new java.util.ArrayList<>();
                for (Store.ImageItem img : images) {
                    if (selected.contains(img.id)) chosen.add(img);
                }
                if (chosen.isEmpty()) {
                    host.toast("Nenhuma imagem selecionada.");
                    return;
                }
                // dedupe + proporcao real (antes duplicava e
                // achatava tudo em 240x240)
                BoardLayout.Placement placement =
                        BoardLayout.placeImages(board, chosen,
                                img -> host.aspectHeight(
                                        host.store.imageFile(img),
                                        240.0f));
                host.store.save();
                host.toast(placement.added
                        + " imagem(ns) importada(s) para a prancheta!"
                        + (placement.duplicates > 0
                                ? " " + placement.duplicates
                                        + " ja estava(m) la."
                                : ""));
                host.render();
            })
            .setNegativeButton("✕ Cancelar", null).create(), scroll);
    }

    static void askAddImageSource(MainActivity host, Store.Board board) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.setBackground(host.popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(host.text("Adicionar imagens de onde?", 16.0f, Ui.TEXT, true));
        String[][] options = {
            {"🗂️ Das pastas do app", "folders"},
            {"📱 Do celular (galeria/arquivos)", "phone"},
            {"📌 Do Pinterest", "pinterest"},
            {"🌐 Dos sites salvos no meu perfil", "sites"},
            {"➕ Nova prancheta", "newboard"}
        };
        for (String[] opt : options) {
            Button b = host.bigButton(opt[0], false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(54));
            lp.topMargin = host.dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                switch (opt[1]) {
                    case "folders": host.askFolderToImportToBoard(board); break;
                    case "phone": host.pickImagesForBoard(board); break;
                    case "pinterest": host.askPinterestForBoard(board); break;
                    case "sites": host.askSavedSiteForBoard(board); break;
                    default: host.promptName("Nova prancheta", "", name -> openBoard(host, host.store.addBoard(name))); break;
                }
            });
            box.addView(b);
        }
        holder[0] = NotesDialog.showSmooth(host.themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).create(), box);
    }

    static void pickImagesForBoard(MainActivity host, Store.Board board) {
        host.pendingBoardImport = board;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        host.startActivityForResult(Intent.createChooser(intent, "Imagens do celular"), host.REQ_BOARD_PHONE);
    }

    static void askPinterestForBoard(MainActivity host, Store.Board board) {
        EditText input = host.profileInput("Cole o link do perfil/álbum do Pinterest", host.store.pinterestUrl);
        AlertDialog dialog = NotesDialog.showSmooth(host.themedDialog()
            .setTitle("📌 Pinterest")
            .setMessage("Cole o link e as imagens serão baixadas para uma pasta e adicionadas a esta prancheta.")
            .setView(input)
            .setPositiveButton("Baixar", (d, w) -> {
                String url = input.getText().toString().trim();
                if (url.isEmpty()) { host.toast("Cole o link do Pinterest."); return; }
                host.toast("Baixando do Pinterest... ao terminar, você escolhe quais vão pra prancheta.");
                host.downloadPinterestToBoard(board, url);
            })
            .setNegativeButton("✕ Cancelar", null).create(), input);
    }

    static void downloadPinterestToBoard(MainActivity host, Store.Board board, String url) {
        // reaproveita o fluxo existente: baixa para pasta "Pinterest"
        Store.Topic topic = null;
        for (Store.Topic t : host.store.topics) {
            if ("Pinterest".equalsIgnoreCase(t.name)) { topic = t; break; }
        }
        if (topic == null) {
            topic = new Store.Topic(java.util.UUID.randomUUID().toString(), "Pinterest");
            host.store.topics.add(topic);
            host.store.save();
        }
        final Store.Topic target = topic;
        host.pendingPinterestBoard = board;
        host.pendingPinterestBeforeIds = new java.util.HashSet<>();
        for (Store.ImageItem img : target.images) host.pendingPinterestBeforeIds.add(img.id);
        host.toast("Baixando para a pasta Pinterest...");
        host.ioPool.execute(() -> {
            try {
                NetUtil.PinterestPage page = NetUtil.fetchPinterest(url);
                host.runOnUiThread(() -> host.m255xbdaf8d25(target, page));
            } catch (Exception e) {
                host.runOnUiThread(() -> {
                    host.pendingPinterestBoard = null;
                    host.pendingPinterestBeforeIds = null;
                    host.toast("Não consegui baixar do Pinterest: " + e.getMessage());
                });
            }
        });
    }

    static void askSavedSiteForBoard(MainActivity host, Store.Board board) {
        if (host.store.socialLinks.isEmpty()) {
            host.toast("Nenhum site salvo no perfil ainda. Salve em Perfil → redes sociais.");
            return;
        }
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        box.setBackground(host.popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(host.text("Qual site salvo você quer abrir?", 15.0f, Ui.TEXT, true));
        box.addView(host.text("Ao abrir, baixe as imagens da tela para uma pasta e depois importe com 📥 Pastas.", 13.0f, Ui.TEXT_DIM, false));
        for (Store.SocialLink link : host.store.socialLinks) {
            Button b = host.bigButton(link.name, false);
            SiteFavicons.applyToButton(host, b, link.url, true);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(52));
            lp.topMargin = host.dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                host.openSocialLink(link);
            });
            box.addView(b);
        }
        holder[0] = NotesDialog.showSmooth(host.themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).create(), box);
    }

    static void importPhoneImagesToBoard(MainActivity host, Store.Board board, java.util.List<android.net.Uri> uris) {
        if (uris.isEmpty()) return;
        // garante pasta "Do celular" para as imagens importadas
        Store.Topic topic = null;
        for (Store.Topic t : host.store.topics) {
            if ("Do celular".equalsIgnoreCase(t.name)) { topic = t; break; }
        }
        if (topic == null) {
            topic = new Store.Topic(java.util.UUID.randomUUID().toString(), "Do celular");
            host.store.topics.add(topic);
        }
        final Store.Topic target = topic;
        // dedupe por origem: mesma foto nao entra de novo na
        // pasta nem na prancheta (nem dentro do mesmo lote)
        java.util.Map<String, Store.ImageItem> byOrigin =
                new java.util.HashMap<>();
        for (Store.ImageItem existing : target.images) {
            if (existing.sourceOrigin != null) {
                byOrigin.put(existing.sourceOrigin, existing);
            }
        }
        host.ioPool.execute(() -> {
            // fora da UI: so copia arquivos. Mutar as listas aqui
            // (mesmo sincronizado) disputava com a iteracao da UI
            // e dava ConcurrentModificationException.
            java.util.List<Store.ImageItem> ready =
                    new java.util.ArrayList<>();
            java.util.Set<String> seenInBatch =
                    new java.util.HashSet<>();
            for (android.net.Uri uri : uris) {
                String origin = "local:" + uri.toString();
                if (!seenInBatch.add(origin)) continue;
                Store.ImageItem existing = byOrigin.get(origin);
                if (existing != null) {
                    ready.add(existing);
                    continue;
                }
                try {
                    String id = java.util.UUID.randomUUID().toString();
                    Store.ImageItem item = new Store.ImageItem(id, id + ".img", System.currentTimeMillis());
                    item.sourceOrigin = origin;
                    java.io.File dest = host.store.imageFile(item);
                    dest.getParentFile().mkdirs();
                    try (java.io.InputStream in = host.getContentResolver().openInputStream(uri);
                         java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    ready.add(item);
                } catch (Exception ignored) { }
            }
            host.runOnUiThread(() -> {
                int addedToTopic = 0;
                for (Store.ImageItem item : ready) {
                    if (!target.images.contains(item)) {
                        target.images.add(item);
                        addedToTopic++;
                    }
                }
                BoardLayout.Placement placement =
                        BoardLayout.placeImages(board, ready,
                                img -> host.aspectHeight(
                                        host.store.imageFile(img),
                                        240.0f));
                host.store.save();
                host.toast(placement.added
                        + " imagem(ns) do celular adicionada(s) à prancheta!"
                        + (placement.duplicates > 0
                                ? " " + placement.duplicates
                                        + " ja estava(m) la."
                                : ""));
                host.render();
            });
        });
    }



    static BoardView.Listener listener(final MainActivity host) {
        return new BoardView.Listener() {
            @Override
            public void onChanged() {
                // assíncrono e coalescido: gesto na prancheta não serializa o
                // data.json inteiro na thread de UI
                host.saveStoreAsyncCoalesced();
            }

            @Override
            public void onOpenNotes(Store.ImageItem imageItem) {
                host.openNotes(imageItem, () -> {
                    if (host.boardView != null) {
                        host.boardView.refreshIndex();
                    }
                });
            }

            @Override
            public void onItemOptions(final Store.BoardItem boardItem,
                                      final Store.ImageItem imageItem) {
                showItemOptions(host, boardItem, imageItem);
            }

            @Override
            public void onSelectionChanged(Store.BoardItem boardItem) {
                host.updateBoardToolbar();
            }
        };
    }

    /** Segurar numa imagem da prancheta: notas e ordem de
     *  sobreposição (camadas). A ordem da lista de itens é a
     *  ordem de desenho e a que o JSON/backup grava — mudar
     *  aqui persiste sem tocar em posição nem zoom. */
    static void showItemOptions(final MainActivity host,
                                final Store.BoardItem boardItem,
                                final Store.ImageItem imageItem) {
        final Store.Board board = host.currentBoard;
        if (board == null || boardItem == null
                || !board.items.contains(boardItem)) return;
        int index = BoardLayers.indexOf(board.items, boardItem);
        int count = board.items.size();
        final ArrayList<String> labels = new ArrayList<>();
        final ArrayList<Integer> actions = new ArrayList<>();
        // 0 notas, 1 frente de todas, 2 avançar uma, 3 recuar uma, 4 trás de todas
        labels.add(imageItem != null && imageItem.hasNote()
                ? "✎ Notas" : "+ Notas");
        actions.add(0);
        if (index < count - 1) {
            labels.add("⬆ Trazer para frente");
            actions.add(1);
            if (count > 2) {
                labels.add("↑ Avançar uma camada");
                actions.add(2);
            }
        }
        if (index > 0) {
            if (count > 2) {
                labels.add("↓ Recuar uma camada");
                actions.add(3);
            }
            labels.add("⬇ Jogar para trás");
            actions.add(4);
        }
        String layer = count <= 1 ? "Imagem"
                : "Imagem · camada " + (index + 1) + " de " + count
                        + (index == count - 1 ? " (na frente)"
                                : index == 0 ? " (atrás)" : "");
        NotesDialog.showSmooth(host.themedDialog().setTitle(layer)
                .setItems(labels.toArray(new String[0]),
                        (dialog, which) -> {
                            int action = actions.get(which);
                            if (action == 0) {
                                if (imageItem != null) {
                                    host.openNotes(imageItem, () -> {
                                        if (host.boardView != null) {
                                            host.boardView.refreshIndex();
                                        }
                                    });
                                }
                                return;
                            }
                            boolean changed;
                            switch (action) {
                                case 1:
                                    changed = BoardLayers.bringToFront(
                                            board.items, boardItem);
                                    break;
                                case 2:
                                    changed = BoardLayers.moveForward(
                                            board.items, boardItem);
                                    break;
                                case 3:
                                    changed = BoardLayers.moveBackward(
                                            board.items, boardItem);
                                    break;
                                default:
                                    changed = BoardLayers.sendToBack(
                                            board.items, boardItem);
                                    break;
                            }
                            if (changed) {
                                // mesma posição/zoom: só a ordem muda;
                                // salva já (ordem entra no backup)
                                host.saveStoreAsyncCoalesced();
                                if (host.boardView != null) {
                                    host.boardView.invalidate();
                                }
                                host.toast(action == 1
                                        ? "Imagem na frente"
                                        : action == 4
                                                ? "Imagem atrás"
                                                : "Camada ajustada");
                            }
                        }).create(), null);
    }


    static void showBoardTab(MainActivity host) {
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        if (!host.boardFullscreen) screenLayout.addView(host.tabsHeader());
        if (!host.boardOpen || host.currentBoard == null || !host.store.boards.contains(host.currentBoard)) {
            host.boardOpen = false;
            host.showBoardChooser(screenLayout);
            host.contentFrame.addView(screenLayout);
            return;
        }
        final Store.Board board = host.currentBoard;
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(16), host.dp(12), host.dp(16), host.dp(8));
        Button bigButton = host.bigButton("‹ Pranchetas", false);
        bigButton.setTextSize(14.0f);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda199
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m141lambda$showBoardTab$165$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout.addView(bigButton, new LinearLayout.LayoutParams(-2, host.dp(52)));
        Button bigButton2 = host.bigButton(board.name + "  ▾", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, host.dp(52), 1.0f);
        layoutParams.leftMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda200
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m142lambda$showBoardTab$166$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout.addView(bigButton2);
        Button bigButton3 = host.bigButton("+", true);
        bigButton3.setTextSize(24.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(host.dp(52), host.dp(52));
        layoutParams2.leftMargin = host.dp(8);
        bigButton3.setLayoutParams(layoutParams2);
        bigButton3.setOnClickListener(v -> host.askAddImageSource(board));
        linearLayout.addView(bigButton3);
        Button bigButton4 = host.bigButton("⋮", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(host.dp(52), host.dp(52));
        layoutParams3.leftMargin = host.dp(8);
        bigButton4.setLayoutParams(layoutParams3);
        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda202
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m145lambda$showBoardTab$169$comvictorvictorcriaMainActivity(host, board, view);
            }
        });
        linearLayout.addView(bigButton4);
        Button fsButton = host.bigButton(host.boardFullscreen ? "⛶ Sair da tela cheia" : "⛶ Tela cheia", false);
        fsButton.setTextSize(14.0f);
        LinearLayout.LayoutParams fsParams = new LinearLayout.LayoutParams(-2, host.dp(52));
        fsParams.leftMargin = host.dp(8);
        fsButton.setLayoutParams(fsParams);
        fsButton.setOnClickListener(v -> { host.boardFullscreen = !host.boardFullscreen; host.render(); });
        linearLayout.addView(fsButton);
        // barra superior recolhida: funções moram no submenu ☰
        FrameLayout frameLayout = new FrameLayout(host);
        // reutiliza a mesma BoardView entre renders: sem vazar pool de
        // threads a cada render e sem perder o cache de thumbs
        if (host.boardView == null) host.boardView = new BoardView(host);
        if (host.boardView.getParent() instanceof ViewGroup) {
            ((ViewGroup) host.boardView.getParent()).removeView(host.boardView);
        }
        BoardView boardView = host.boardView;
        host.boardView.setBoard(host.store, board, listener(host));
        frameLayout.addView(host.boardView, new FrameLayout.LayoutParams(-1, -1));
        String str = host.boardSelectedItemId;
        if (str != null || host.boardConnectModeSaved) {
            host.boardView.restoreSelection(str, host.boardConnectModeSaved);
            host.boardSelectedItemId = null;
            host.boardConnectModeSaved = false;
        }
        if (board.items.isEmpty()) {
            TextView emptyMessage = host.emptyMessage("Prancheta vazia.\n\nAbra uma pasta, toque no ☰ e em \"Selecionar\", escolha as imagens e envie para esta prancheta.");
            emptyMessage.setClickable(false);
            FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -2);
            layoutParams4.gravity = 17;
            frameLayout.addView(emptyMessage, layoutParams4);
        }
        if (host.boardFullscreen) {
            Button exitFs = host.bigButton("⛶", true);
            exitFs.setTextSize(18.0f);
            FrameLayout.LayoutParams exitParams = new FrameLayout.LayoutParams(host.dp(52), host.dp(52));
            exitParams.gravity = 53;
            exitParams.setMargins(0, host.dp(12), host.dp(12), 0);
            exitFs.setLayoutParams(exitParams);
            exitFs.setOnClickListener(v -> { host.boardFullscreen = false; host.render(); });
            frameLayout.addView(exitFs);
            // ☰ sempre presente, mesmo na prancheta em tela cheia
            Button boardMenu = host.bigButton("☰", false);
            boardMenu.setTextSize(20.0f);
            FrameLayout.LayoutParams boardMenuLp =
                    new FrameLayout.LayoutParams(host.dp(52), host.dp(52));
            boardMenuLp.gravity = 53;
            boardMenuLp.setMargins(0, host.dp(12), host.dp(72), 0);
            boardMenu.setLayoutParams(boardMenuLp);
            boardMenu.setOnClickListener(v -> host.showTabSubmenu());
            frameLayout.addView(boardMenu);
        }
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView text = host.text("Um dedo move a imagem · dois dedos passeiam pela tela · pinça = zoom · alça ⤡ redimensiona · toque duplo = notas", 12.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        text.setPadding(host.dp(16), host.dp(host.TAB_PROFILE), host.dp(16), 0);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        // respiro inferior maior: ícone+rótulo inteiros, sem encostar
        // na borda/barra de navegação (rótulos cortados embaixo)
        linearLayout2.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(24));
        Button bigButton5 = host.bigButton("✎ Notas", false);
        host.boardNotesButton = bigButton5;
        bigButton5.setTextSize(14.0f);
        host.boardNotesButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda203
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m147lambda$showBoardTab$171$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout2.addView(host.boardNotesButton, new LinearLayout.LayoutParams(0, host.dp(64), 1.0f));
        Button bigButton6 = host.bigButton("🔗 Conectar", false);
        host.boardConnectButton = bigButton6;
        bigButton6.setTextSize(14.0f);
        host.boardConnectButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda204
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m148lambda$showBoardTab$172$comvictorvictorcriaMainActivity(host, view);
            }
        });
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, host.dp(64), 1.2f);
        layoutParams5.leftMargin = host.dp(8);
        host.boardConnectButton.setLayoutParams(layoutParams5);
        linearLayout2.addView(host.boardConnectButton);
        Button importFromFolders = host.bigButton("📥 Pastas", false);
        importFromFolders.setTextSize(14.0f);
        importFromFolders.setOnClickListener(v -> host.askFolderToImportToBoard(board));
        LinearLayout.LayoutParams importLp = new LinearLayout.LayoutParams(0, host.dp(64), 1.0f);
        importLp.leftMargin = host.dp(8);
        importFromFolders.setLayoutParams(importLp);
        linearLayout2.addView(importFromFolders);
        Button bigButton7 = host.bigButton("Tirar", false);
        host.boardRemoveButton = bigButton7;
        bigButton7.setTextSize(14.0f);
        host.boardRemoveButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda205
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m149lambda$showBoardTab$173$comvictorvictorcriaMainActivity(host, board, view);
            }
        });
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, host.dp(64), 0.8f);
        layoutParams6.leftMargin = host.dp(8);
        host.boardRemoveButton.setLayoutParams(layoutParams6);
        linearLayout2.addView(host.boardRemoveButton);
        Button bigButton8 = host.bigButton("⌖", false);
        bigButton8.setTextSize(20.0f);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(host.dp(64), host.dp(64));
        layoutParams7.leftMargin = host.dp(8);
        bigButton8.setLayoutParams(layoutParams7);
        bigButton8.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda206
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m150lambda$showBoardTab$174$comvictorvictorcriaMainActivity(host, view);
            }
        });
        linearLayout2.addView(bigButton8);
        for (int i = 0; i < linearLayout2.getChildCount(); i++) {
            View child = linearLayout2.getChildAt(i);
            child.setPadding(child.getPaddingLeft(), host.dp(6),
                    child.getPaddingRight(), host.dp(6));
            if (child instanceof Button) {
                ((Button) child).setSingleLine(false);
                ((Button) child).setMinHeight(host.dp(64));
            }
        }
        // rodar p/ paisagem: celular com setas horária/anti-horária
        // no canto superior esquerdo da prancheta (tela livre, os
        // submenus moram no ☰ da direita); em paisagem o desenho
        // deita junto, mostrando o estado sem caixa em volta
        Button rotateBoard = host.bigButton("🔃", host.boardLandscape);
        rotateBoard.setRotation(host.boardLandscape ? 90.0f : 0.0f);
        UiChrome.refreshIconBg(host, rotateBoard, 0xFF0A0A0A);
        if (host.accessibilityOn()) {
            rotateBoard.setContentDescription(host.boardLandscape
                    ? "Voltar prancheta para retrato"
                    : "Rodar prancheta para paisagem");
        }
        FrameLayout.LayoutParams rotateLp =
                new FrameLayout.LayoutParams(host.dp(52), host.dp(52));
        rotateLp.gravity = android.view.Gravity.TOP
                | android.view.Gravity.START;
        rotateLp.setMargins(host.dp(12), host.dp(12), 0, 0);
        rotateBoard.setLayoutParams(rotateLp);
        rotateBoard.setOnClickListener(v -> {
            if (!host.animationsReduced()) {
                v.animate().cancel();
                v.animate()
                        .rotation(host.boardLandscape ? 0.0f : 90.0f)
                        .scaleX(0.92f).scaleY(0.92f)
                        .setDuration(Motion.duration(320L))
                        .setInterpolator(MotionCurves.OUT)
                        .withEndAction(() -> {
                            v.setScaleX(1.0f);
                            v.setScaleY(1.0f);
                        }).start();
            }
            host.toggleBoardLandscape();
        });
        frameLayout.addView(rotateBoard);
        host.contentFrame.addView(screenLayout);
        host.updateBoardToolbar();
    }

    static void m141lambda$showBoardTab$165$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.hierarchicalBack(() -> {
            host.boardOpen = false;
            host.render();
        });
    }

    static void m142lambda$showBoardTab$166$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.hierarchicalBack(() -> {
            host.boardOpen = false;
            host.render();
        });
    }

    static void m143lambda$showBoardTab$167$comvictorvictorcriaMainActivity(MainActivity host, String str) {
        host.openBoard(host.store.addBoard(str));
    }

    static void m144lambda$showBoardTab$168$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        host.promptName("Nova prancheta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda148
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                m143lambda$showBoardTab$167$comvictorvictorcriaMainActivity(host, (String) obj);
            }
        });
    }

    static void m145lambda$showBoardTab$169$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, View view) {
        host.boardOptions(board);
    }

    static void m146lambda$showBoardTab$170$comvictorvictorcriaMainActivity(MainActivity host) {
        BoardView boardView = host.boardView;
        if (host.boardView != null) {
            host.boardView.refreshIndex();
        }
    }

    static void m147lambda$showBoardTab$171$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        BoardView boardView = host.boardView;
        if (host.boardView == null || host.boardView.selected == null) {
            host.toast("Toque numa imagem para selecionar primeiro.");
            return;
        }
        Store.ImageItem imageItem = host.store.imageIndex().get(host.boardView.selected.imageId);
        if (imageItem != null) {
            host.openNotes(imageItem, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda179
                @Override // java.lang.Runnable
                public final void run() {
                    m146lambda$showBoardTab$170$comvictorvictorcriaMainActivity(host);
                }
            });
        }
    }

    static void m148lambda$showBoardTab$172$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        BoardView boardView = host.boardView;
        boolean z = (host.boardView == null || host.boardView.connectMode) ? false : true;
        BoardView boardView2 = host.boardView;
        if (boardView2 != null) {
            boardView2.setConnectMode(z);
        }
        host.updateBoardToolbar();
        host.toast(z ? "Modo conectar: toque numa imagem e depois em outra." : "Modo conectar desligado.");
    }

    static void m149lambda$showBoardTab$173$comvictorvictorcriaMainActivity(MainActivity host, Store.Board board, View view) {
        BoardView boardView = host.boardView;
        if (host.boardView == null || host.boardView.selected == null) {
            host.toast("Toque numa imagem para selecionar primeiro.");
            return;
        }
        board.removeItem(host.boardView.selected);
        host.store.save();
        host.boardView.clearSelection();
        host.boardView.invalidate();
        host.updateBoardToolbar();
        host.toast("Imagem tirada da prancheta (continua na pasta).");
    }

    static void m150lambda$showBoardTab$174$comvictorvictorcriaMainActivity(MainActivity host, View view) {
        BoardView boardView = host.boardView;
        if (host.boardView != null) {
            host.boardView.resetView();
        }
    }

}
