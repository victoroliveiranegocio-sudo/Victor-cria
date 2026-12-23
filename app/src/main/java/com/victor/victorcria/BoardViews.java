package com.victor.victorcria;

import android.content.DialogInterface;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.app.AlertDialog;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.Iterator;
import android.widget.TextView;
import java.util.Map;
import java.util.function.Consumer;

/** Peças visuais da prancheta fora da tela do quadro: linha do
 *  seletor de pranchetas, ajuda de gestos e estado da barra de
 *  ferramentas. Extraído da MainActivity sem mudar comportamento. */
final class BoardViews {
    private BoardViews() { }

    interface RowHost {
        void onOpen(Store.Board board);
        void onOptions(Store.Board board);
    }

    static LinearLayout chooserRow(MainActivity host, final Store.Board board, Map<String, Store.ImageItem> map, final Consumer<Store.Board> consumer, final RowHost rowHost) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(host.roundedBg(Ui.SURFACE, 18));
        int i = 8;
        linearLayout.setPadding(host.dp(10), host.dp(10), host.dp(8), host.dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = host.dp(10);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setBackground(host.roundedBg(Ui.SURFACE_ALT, 12));
        linearLayout2.setPadding(host.dp(4), host.dp(4), host.dp(4), host.dp(4));
        int i2 = 0;
        for (Store.BoardItem boardItem : board.items) {
            if (i2 >= 3) {
                break;
            }
            Store.ImageItem imageItem = map.get(boardItem.imageId);
            if (imageItem != null) {
                ImageView imageView = new ImageView(host);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageView.setBackground(host.roundedBg(Ui.SURFACE, i));
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(host.dp(34), host.dp(52));
                if (i2 > 0) {
                    layoutParams2.leftMargin = host.dp(4);
                }
                imageView.setLayoutParams(layoutParams2);
                linearLayout2.addView(imageView);
                host.loadThumbInto(imageView, imageItem);
                i2++;
                i = 8;
            }
        }
        if (i2 == 0) {
            TextView text = host.text("vazia", 12.0f, Ui.TEXT_DIM, false);
            text.setGravity(17);
            text.setLayoutParams(new LinearLayout.LayoutParams(host.dp(110), host.dp(52)));
            linearLayout2.addView(text);
        }
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(host.dp(12), 0, host.dp(4), 0);
        TextView text2 = host.text(board.name, 17.0f, Ui.TEXT, true);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout3.addView(text2);
        StringBuilder sb = new StringBuilder();
        sb.append(board.items.size());
        sb.append(board.items.size() == 1 ? " imagem" : " imagens");
        String sb2 = sb.toString();
        if (!board.connections.isEmpty()) {
            StringBuilder sb3 = new StringBuilder();
            sb3.append(sb2);
            sb3.append(" · ");
            sb3.append(board.connections.size());
            sb3.append(board.connections.size() == 1 ? " ligação" : " ligações");
            sb2 = sb3.toString();
        }
        TextView text3 = host.text(sb2 + " · criada " + FormatUtil.relativeTime(board.createdAt), 12.0f, Ui.TEXT_DIM, false);
        text3.setSingleLine(true);
        text3.setEllipsize(TextUtils.TruncateAt.END);
        text3.setPadding(0, host.dp(4), 0, 0);
        linearLayout3.addView(text3);
        linearLayout.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (consumer == null) {
            Button smallIconButton = host.smallIconButton("⋮", true);
            smallIconButton.setOnClickListener(v -> rowHost.onOptions(board));
            linearLayout.addView(smallIconButton);
            linearLayout.setOnClickListener(v -> rowHost.onOpen(board));
            linearLayout.setOnLongClickListener(v -> { rowHost.onOptions(board); return true; });
        } else {
            linearLayout.setOnClickListener(v -> consumer.accept(board));
        }
        return linearLayout;
    }
    static void help(MainActivity host) {
        NotesDialog.showSmooth(host.themedDialog().setTitle("Como usar a prancheta").setMessage("• Um dedo arrastando uma imagem: move só ela de lugar.\n• Pinça (aproximar/afastar os dedos): só zoom, suave.\n• Dois dedos arrastando juntos: passeia pela tela sem tirar as imagens do lugar.\n• Toque numa imagem para selecionar; arraste a alça ⤡ no canto para aumentar/diminuir só ela.\n• Botão +: adicionar imagens das pastas do app, do celular, do Pinterest ou dos sites salvos no Perfil.\n• Segurar numa imagem: opções dela — notas e camadas (trazer para frente / jogar para trás, ou uma camada por vez). Toque duplo também abre as notas.\n• Botão Conectar: toque numa imagem e depois em outra para criar a linha da árvore de ideias. Repetir o par remove a linha.\n• Botão Tirar: remove a imagem selecionada da prancheta (ela continua na pasta).\n• Botão ⌖: volta o zoom/posição ao normal.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).create(), null);
    }
    static void updateToolbar(MainActivity host, BoardView boardView, Button boardNotesButton, Button boardRemoveButton, Button boardConnectButton) {
        BoardView boardView2 = boardView;
        boolean z = (boardView2 == null || boardView2.selected == null) ? false : true;
        Button button = boardNotesButton;
        if (button != null) {
            button.setEnabled(z);
            boardNotesButton.setAlpha(z ? 1.0f : 0.45f);
        }
        Button button2 = boardRemoveButton;
        if (button2 != null) {
            button2.setEnabled(z);
            boardRemoveButton.setAlpha(z ? 1.0f : 0.45f);
        }
        if (boardConnectButton == null || boardView == null) {
            return;
        }
        boolean z2 = boardView.connectMode;
        host.applyAppIcon(boardConnectButton, z2 ? "🔗 Conectando…" : "🔗 Conectar", 20, 0);
        boardConnectButton.setBackground(host.actionButtonBg(0, 18, z2));
        boardConnectButton.setTextColor(UiChrome.looseInk(host, z2));
        boardConnectButton.setTypeface(Appearance.typeface(z2));
    }

    static void pickerDialog(MainActivity host, String str, final Consumer<Store.Board> consumer) {
        ScrollView scrollView = new ElasticScrollView(host);
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        scrollView.addView(linearLayout);
        final AlertDialog[] alertDialogArr = new AlertDialog[1];
        Button bigButton = host.bigButton("+  Nova prancheta", true);
        bigButton.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(54)));
        bigButton.setOnClickListener(v -> { if (alertDialogArr[0] != null) alertDialogArr[0].dismiss();
                        host.promptName("Nova prancheta", "", name -> consumer.accept(host.store.addBoard(name))); });
        linearLayout.addView(bigButton);
        if (host.store.boards.isEmpty()) {
            TextView text = host.text("Nenhuma prancheta ainda. Crie a primeira acima e a imagem já entra nela.", 13.0f, Ui.TEXT_DIM, false);
            text.setGravity(17);
            text.setPadding(0, host.dp(16), 0, host.dp(8));
            linearLayout.addView(text);
        } else {
            Map<String, Store.ImageItem> imageIndex = host.store.imageIndex();
            Iterator<Store.Board> it = host.store.boards.iterator();
            while (it.hasNext()) {
                linearLayout.addView(host.boardChooserRow(it.next(), imageIndex, board -> { if (alertDialogArr[0] != null) alertDialogArr[0].dismiss(); consumer.accept(board); }));
            }
        }
        alertDialogArr[0] = NotesDialog.showSmooth(host.themedDialog().setTitle(str).setView(scrollView).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).create(), scrollView);
    }
    /** Seção recolhível da Prancheta: botão abre as opções
     *  dentro, remontando o conteúdo ao abrir (sempre atual). */
    private static void addStudySection(MainActivity host, LinearLayout parent,
                                        String title,
                                        java.util.function.Consumer<LinearLayout> fill) {
        final LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setVisibility(View.GONE);
        Button toggle = host.bigButton(title + "  ›", false);
        toggle.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        toggle.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, host.dp(54));
        lp.topMargin = host.dp(10);
        toggle.setLayoutParams(lp);
        toggle.setOnClickListener(v -> {
            boolean open = box.getVisibility() != View.VISIBLE;
            if (open) {
                box.removeAllViews();
                fill.accept(box);
            }
            UiChrome.animateSectionToggle(host, box, open);
            UiChrome.applyAppIcon(host, toggle,
                    title + (open ? "  ▾" : "  ›"), 32, Ui.SURFACE_ALT);
            toggle.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
        });
        parent.addView(toggle);
        parent.addView(box);
    }

    static ScrollView chooser(MainActivity host, LinearLayout linearLayout, Runnable onNewBoard) {
        ScrollView scrollView = new ElasticScrollView(host);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(32));
        scrollView.addView(linearLayout2);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout2.addView(host.text("Qual prancheta você quer abrir?", 22.0f, Ui.TEXT, true));
        TextView text = host.text(host.store.boards.isEmpty() ? "Você pode criar várias pranchetas, uma para cada estudo, e montar sua árvore de ideias em cada uma." : "Toque numa prancheta para abrir. Você pode ter várias, uma para cada estudo.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, host.dp(6), 0, host.dp(4));
        linearLayout2.addView(text);
        Button bigButton = host.bigButton("+  Nova prancheta", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, host.dp(54));
        layoutParams.topMargin = host.dp(8);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(v -> onNewBoard.run());
        linearLayout2.addView(bigButton);
        // estudo mora aqui: mascote de pausas e tempo de estudo
        // como secoes reduzidas por botao, mesmas telas e dados
        // de antes (so mudaram de aba; backup continua cobrindo)
        addStudySection(host, linearLayout2, "🕐  Mascote de pausas",
                box -> ProfileTab.addBreakReminderSection(host, box));
        addStudySection(host, linearLayout2, "📊  Tempo de estudo",
                box -> ProfileTab.addStudyTimeSection(host, box));
        if (host.store.boards.isEmpty()) {
            linearLayout2.addView(host.emptyMessage("Nenhuma prancheta ainda.\n\nCrie a primeira, depois abra uma pasta, toque em \"Selecionar\", escolha as imagens e envie para ela."));
            return scrollView;
        }
        Map<String, Store.ImageItem> imageIndex = host.store.imageIndex();
        if (host.isWide()) {
            for (int i = 0; i < host.store.boards.size(); i += 2) {
                LinearLayout linearLayout3 = new LinearLayout(host);
                linearLayout3.setOrientation(0);
                linearLayout3.addView(host.boardChooserRow(host.store.boards.get(i), imageIndex, null), new LinearLayout.LayoutParams(0, -2, 1.0f));
                int i2 = i + 1;
                if (i2 < host.store.boards.size()) {
                    LinearLayout boardChooserRow = host.boardChooserRow(host.store.boards.get(i2), imageIndex, null);
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams2.leftMargin = host.dp(12);
                    linearLayout3.addView(boardChooserRow, layoutParams2);
                } else {
                    linearLayout3.addView(new View(host), new LinearLayout.LayoutParams(0, 1, 1.0f));
                }
                linearLayout2.addView(linearLayout3);
            }
        } else {
            Iterator<Store.Board> it = host.store.boards.iterator();
            while (it.hasNext()) {
                linearLayout2.addView(host.boardChooserRow(it.next(), imageIndex, null));
            }
        }
        TextView text2 = host.text("Segure numa prancheta (ou toque em ⋮) para renomear ou excluir.", 12.0f, Ui.TEXT_DIM, false);
        text2.setGravity(17);
        text2.setPadding(0, host.dp(14), 0, 0);
        linearLayout2.addView(text2);
        return scrollView;
    }
}
