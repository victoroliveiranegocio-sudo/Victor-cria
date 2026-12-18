package com.victor.victorcria;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

/** Notas da imagem: janela popup móvel embaixo, com ✕ para fechar —
 *  a imagem/prancheta continua visível atrás enquanto anota.
 *  Extraído da MainActivity sem mudar comportamento. */
final class NotesDialog {
    private NotesDialog() { }

    static void open(MainActivity host, final Store.ImageItem imageItem, final Runnable runnable) {
        final EditText editText = new EditText(host);
        editText.setHint("Escreva suas observações e ideias sobre esta imagem…");
        editText.setText(imageItem.note == null ? "" : imageItem.note);
        editText.setSelection(editText.getText().length());
        editText.setMinLines(5);
        editText.setGravity(48);
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.TEXT_DIM);
        android.graphics.drawable.GradientDrawable fieldBg = host.monoGradient(Ui.SURFACE_ALT, 16);
        editText.setBackground(fieldBg);
        editText.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(10));
        // Janela popup móvel embaixo, com ✕ para fechar (mesmo padrão do menu da articulação):
        // a imagem/prancheta continua visível atrás enquanto ele anota.
        if (host.notesPopup != null && host.notesPopup.isShowing()) host.notesPopup.dismiss();
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(host.dp(16), host.dp(10), host.dp(16), host.dp(14));
        android.graphics.drawable.GradientDrawable bg = host.monoGradient(Ui.SURFACE, 26);
        box.setBackground(bg);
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
        int width = (int) (host.getResources().getDisplayMetrics().widthPixels * 0.92f);
        android.widget.PopupWindow popup = new android.widget.PopupWindow(
                box, width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setOutsideTouchable(false);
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
                    int dx = (int) (e.getRawX() - drag[0]);
                    int dy = (int) (e.getRawY() - drag[1]);
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    popup.update((int) drag[2] + dx, (int) drag[3] + dy, -1, -1);
                    drag[2] += dx; drag[3] += dy;
                    break;
            }
            return true;
        });
        int xOff = (host.getResources().getDisplayMetrics().widthPixels - width) / 2;
        int yOff = (int) (host.getResources().getDisplayMetrics().heightPixels * 0.55f);
        drag[2] = xOff;
        drag[3] = yOff;
        popup.showAtLocation(host.contentFrame, android.view.Gravity.TOP | android.view.Gravity.START, xOff, yOff);
        host.notesPopup = popup;
        UiChrome.animatePopupIn(host, box);
        editText.requestFocus();
    }
}
