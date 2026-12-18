package com.victor.victorcria;

import android.widget.Button;
import android.widget.TextView;

/** Barra do leitor: rótulo "página x de y" e estado dos botões. */
public final class ReaderChrome {
    private ReaderChrome() { }

    public static void update(TextView pageLabel, Button prevButton,
                              Button nextButton, int page, int pageCount) {
        if (pageLabel != null) {
            pageLabel.setText(pageCount > 0
                    ? "página " + (page + 1) + " de " + pageCount : "…");
        }
        if (prevButton != null) {
            boolean enabled = page > 0;
            prevButton.setEnabled(enabled);
            prevButton.setAlpha(enabled ? 1.0f : 0.45f);
        }
        if (nextButton != null) {
            boolean enabled = pageCount == 0 || page < pageCount - 1;
            nextButton.setEnabled(enabled);
            nextButton.setAlpha(enabled ? 1.0f : 0.45f);
        }
    }
}
