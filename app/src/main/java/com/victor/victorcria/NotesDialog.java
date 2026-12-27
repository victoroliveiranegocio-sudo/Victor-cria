package com.victor.victorcria;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

/** Notas da imagem: janela popup móvel embaixo, com ✕ para fechar —
 *  a imagem/prancheta continua visível atrás enquanto anota.
 *  Extraído da MainActivity sem mudar comportamento. */
final class NotesDialog {
    private NotesDialog() { }

    /** Prende a posicao do pop-up de notas dentro da tela. */
    static int clampPopup(int value, int max) {
        return MenuNavigation.clampPopup(value, max);
    }

    /** Mostra diálogo sem tremular: tamanho da janela definido
     *  ANTES de mostrar (setLayout depois do show fazia a janela
     *  pular de largura no meio da animação de entrada) e conteúdo
     *  em camada de hardware só durante a animação (rasteriza uma
     *  vez; escala/translação da janela viram composição barata,
     *  sem redesenhar vidro/texto a cada quadro). */
    static android.app.AlertDialog showSmooth(
            android.app.AlertDialog dialog, int width, int height,
            android.view.View content) {
        if (dialog == null) return null;
        android.view.View layer = content;
        try {
            if (dialog.getWindow() != null) {
                if (width != -2 || height != -2) {
                    dialog.getWindow().setLayout(width, height);
                }
                if (layer == null) {
                    layer = dialog.getWindow().getDecorView();
                }
            }
        } catch (Exception ignored) {
        }
        if (layer != null) {
            layer.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        }
        dialog.show();
        if (layer != null) {
            final android.view.View clear = layer;
            clear.postDelayed(() -> clear.setLayerType(
                    android.view.View.LAYER_TYPE_NONE, null),
                    Motion.delay(Motion.NOTES_LAYER_CLEAR_MS, Motion.CAT_JANELAS));
        }
        return dialog;
    }

    static android.app.AlertDialog showSmooth(
            android.app.AlertDialog dialog, android.view.View content) {
        return showSmooth(dialog, -2, -2, content);
    }

    static void open(MainActivity host, final Store.ImageItem imageItem, final Runnable runnable) {
        final EditText editText = new EditText(host);
        editText.setHint("Escreva suas observações e ideias sobre esta imagem…");
        editText.setText(imageItem.note == null ? "" : imageItem.note);
        editText.setSelection(editText.getText().length());
        editText.setMinLines(5);
        editText.setGravity(48);
        editText.setTextColor(UiChrome.popupInk());
        editText.setHintTextColor(UiChrome.popupInkDim());
        android.graphics.drawable.Drawable fieldBg =
                host.monoGradient(ColorUtil.blend(UiChrome.popupCardColor(), UiChrome.popupInk(), 0.07f), 16);
        editText.setBackground(fieldBg);
        editText.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
        // Janela popup móvel embaixo, com ✕ para fechar (mesmo padrão do menu da articulação):
        // a imagem/prancheta continua visível atrás enquanto ele anota.
        if (host.notesPopup != null && host.notesPopup.isShowing()) host.notesPopup.dismiss();
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(host.dp(16), host.dp(10), host.dp(16), host.dp(14));
        // janela unica GlassPopup (fundo aplicado na posicao
        // de abertura, abaixo); tinta do caminho unico
        LinearLayout header = new LinearLayout(host);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.addView(UiChrome.text(host, "⠿  ✎ Notas da imagem", 16.0f, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button close = UiChrome.chip(host, "✕", false);
        header.addView(close);
        box.addView(header);
        box.addView(editText);
        LinearLayout actions = new LinearLayout(host);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        if (imageItem.hasNote()) {
            Button delete = UiChrome.chip(host, "Apagar nota", false);
            actions.addView(delete);
            delete.setOnClickListener(v -> {
                imageItem.note = "";
                host.store.save();
                host.toast("Nota apagada.");
                UiChrome.dismissPopupAnimated(host, host.notesPopup, box, runnable);
            });
        }
        Button cancel = UiChrome.chip(host, "Cancelar", false);
        actions.addView(cancel);
        Button save = UiChrome.chip(host, "Salvar", true);
        actions.addView(save);
        box.addView(actions);
        box.addView(UiChrome.text(host, "Arraste pelo título para deixar a janela onde quiser. Toque no ✕ para fechar sem salvar.", 11.0f, Ui.TEXT_DIM, false));
        UiChrome.recolorForPopupCard(box); // filhos ja montados
        int width = GlassPopup.widthPx(host); // 88% padrao unico
        android.widget.PopupWindow popup = new android.widget.PopupWindow(
                box, width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setOutsideTouchable(false);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        popup.setElevation(host.dp(24)); // sombra 50% no cartao
        popup.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        close.setOnClickListener(v -> UiChrome.dismissPopupAnimated(host, popup, box, null));
        cancel.setOnClickListener(v -> UiChrome.dismissPopupAnimated(host, popup, box, null));
        save.setOnClickListener(v -> {
            imageItem.note = editText.getText().toString().trim();
            host.store.save();
            host.toast(imageItem.hasNote() ? "Nota salva." : "Nota apagada.");
            UiChrome.dismissPopupAnimated(host, popup, box, runnable);
        });
        final float[] drag = new float[4];
        header.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    // posição em float e arredonda só na janela:
                    // truncar cada delta perdia frações e a janela
                    // andava aos trancos atrás do dedo
                    drag[2] += e.getRawX() - drag[0];
                    drag[3] += e.getRawY() - drag[1];
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    int screenW = host.getResources()
                            .getDisplayMetrics().widthPixels;
                    int screenH = host.getResources()
                            .getDisplayMetrics().heightPixels;
                    int boxH = box.getHeight() > 0
                            ? box.getHeight() : host.dp(320);
                    drag[2] = clampPopup(Math.round(drag[2]),
                            screenW - width);
                    drag[3] = clampPopup(Math.round(drag[3]),
                            screenH - boxH);
                    popup.update(Math.round(drag[2]),
                            Math.round(drag[3]), -1, -1);
                    break;
            }
            return true;
        });
        int xOff = (host.getResources().getDisplayMetrics().widthPixels - width) / 2;
        int yOff = (int) (host.getResources().getDisplayMetrics().heightPixels * 0.55f);
        drag[2] = xOff;
        drag[3] = yOff;
        // um popup de notas por vez; fechar avisa e limpa a ref
        if (host.notesPopup != null && host.notesPopup.isShowing()) {
            host.notesPopup.dismiss();
        }
        popup.setOnDismissListener(() -> {
            if (host.notesPopup == popup) host.notesPopup = null;
        });
        GlassPopup.applyCard(host, box, xOff, yOff, width,
                host.dp(320));
        UiChrome.recolorForPopupCard(box);
        popup.showAtLocation(host.contentFrame, android.view.Gravity.TOP | android.view.Gravity.START, xOff, yOff);
        host.notesPopup = popup;
        box.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        UiChrome.animatePopupIn(host, box);
        // teclado subindo no meio da animação redimensionava a
        // janela e tremulava a entrada: foco só depois que assenta
        box.postDelayed(() -> {
            box.setLayerType(android.view.View.LAYER_TYPE_NONE, null);
            if (popup.isShowing()) editText.requestFocus();
        }, Motion.delay(Motion.NOTES_FOCUS_DELAY_MS, Motion.CAT_JANELAS));
    }
}
