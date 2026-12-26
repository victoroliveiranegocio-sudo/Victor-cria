package com.victor.victorcria;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import com.victor.victorcria.MainActivity;
import java.io.File;
import java.util.Locale;

/** Diálogo da imagem de fundo (UI Imagem de fundo):
 *  escolher foto, desfoque e aplicar: o app inteiro
 *  se ambienta nas cores derivadas dela.
 *  Extraído da MainActivity sem mudar comportamento;
 *  estado continua na Activity (host). */
final class ThemeDialogs {
    private ThemeDialogs() { }

    static void showPhotoTheme(MainActivity host) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(18), host.dp(10), host.dp(18), host.dp(10));
        final int[] blur = {host.themePhotoActive ? host.themePhotoBlur : 35};
        final android.graphics.Bitmap[] previewBase = {null};
        final android.graphics.Bitmap[] previewShown = {null};
        final int[] previewBg = {Ui.BG};
        final boolean[] dismissed = {false};
        // 0 = fechou sem aplicar (descarta a foto pendente);
        // 1 = foi escolher foto (pendente fica); 2 = aplicou/removeu
        final int[] outcome = {0};
        FrameLayout previewFrame = new FrameLayout(host);
        previewFrame.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(190)));
        ImageView preview = new ImageView(host);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setBackground(host.roundedBg(Ui.SURFACE_ALT, 18));
        previewFrame.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        // véu igual ao da tela por cima da prévia: o que ele vê aqui é
        // o contraste que vai ter no app, não a foto crua
        View previewVeil = new View(host);
        previewVeil.setVisibility(android.view.View.GONE);
        previewFrame.addView(previewVeil, new FrameLayout.LayoutParams(-1, -1));
        box.addView(previewFrame);
        TextView info = host.text("", 13.0f, Ui.TEXT_DIM, false);
        info.setPadding(0, host.dp(8), 0, host.dp(4));
        info.setMinLines(2); // altura estável: prévia async não pula
        box.addView(info);
        LinearLayout modeRow = new LinearLayout(host);
        modeRow.setOrientation(0);
        final android.widget.SeekBar bar = new android.widget.SeekBar(host);
        bar.setMax(100);
        bar.setProgress(blur[0]);
        Button sharpBtn = host.chip("Nítida", blur[0] <= 0);
        Button blurBtn = host.chip("Desfocada", blur[0] > 0);
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(0, host.dp(48), 1.0f);
        modeLp.rightMargin = host.dp(6);
        sharpBtn.setLayoutParams(modeLp);
        blurBtn.setLayoutParams(new LinearLayout.LayoutParams(0, host.dp(48), 1.0f));
        modeRow.addView(sharpBtn);
        modeRow.addView(blurBtn);
        box.addView(modeRow);
        box.addView(host.text("Nível do borrão", 14.0f, Ui.TEXT, true));
        box.addView(bar);
        final AlertDialog[] holder = new AlertDialog[1];
        final Runnable[] refreshPreview = new Runnable[1];
        final Runnable[] pendingRefresh = new Runnable[1];
        refreshPreview[0] = () -> {
            sharpBtn.setBackground(host.actionButtonBg(0, 20, blur[0] <= 0));
            sharpBtn.setTextColor(UiChrome.looseInk(host, blur[0] <= 0));
            sharpBtn.setTypeface(Appearance.typeface(blur[0] <= 0));
            blurBtn.setBackground(host.actionButtonBg(0, 20, blur[0] > 0));
            blurBtn.setTextColor(UiChrome.looseInk(host, blur[0] > 0));
            blurBtn.setTypeface(Appearance.typeface(blur[0] > 0));
            info.setText(!host.hasPendingThemePhoto() && !host.store.hasThemePhoto()
                    ? "Escolha uma foto: ela vira o fundo e o app inteiro fica ambientado nela."
                    : blur[0] <= 0
                        ? "Foto nítida como fundo do tema."
                        : "Foto desfocada · borrão " + blur[0] + "%");
            if (previewBase[0] == null) return;
            // base da previa reduzida uma vez: borrao novo a
            // cada passo do dedo sem gargalo nem espera
            android.graphics.Bitmap shown = ThemeApplier.makeBlurredDisplay(previewBase[0], blur[0]);
            if (previewShown[0] != null && previewShown[0] != previewBase[0]
                    && previewShown[0] != shown) {
                try { previewShown[0].recycle(); } catch (Exception ignored) { }
            }
            previewShown[0] = shown;
            preview.setImageBitmap(shown);
            previewVeil.setBackground(host.glassGradient(previewBg[0], 24,
                    blur[0] <= 0 ? 180 : 150));
            previewVeil.setVisibility(android.view.View.VISIBLE);
        };
        sharpBtn.setOnClickListener(v -> bar.setProgress(0));
        blurBtn.setOnClickListener(v -> bar.setProgress(blur[0] > 0 ? blur[0] : 35));
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                blur[0] = prog;
                info.setText(prog <= 0 ? "Foto nítida como fundo do tema."
                        : "Foto desfocada · borrão " + prog + "%");
                // previa sem atraso: coalesce so dentro do
                // mesmo quadro (post), nunca espera 90ms com o
                // borrao velho na tela
                if (pendingRefresh[0] == null) {
                    pendingRefresh[0] = () -> {
                        pendingRefresh[0] = null;
                        refreshPreview[0].run();
                    };
                    host.mainHandler.post(pendingRefresh[0]);
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                refreshPreview[0].run();
            }
        });
        Button galleryBtn = host.bigButton("📱 Escolher da galeria", false);
        galleryBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        galleryBtn.setOnClickListener(v -> {
            outcome[0] = 1;
            if (holder[0] != null) holder[0].dismiss();
            host.pickThemePhotoFromPhone();
        });
        box.addView(galleryBtn);
        Button foldersBtn = host.bigButton("🗂️ Das pastas do app", false);
        LinearLayout.LayoutParams foldersLp = new LinearLayout.LayoutParams(-1, -2);
        foldersLp.topMargin = host.dp(6);
        foldersBtn.setLayoutParams(foldersLp);
        foldersBtn.setOnClickListener(v -> {
            outcome[0] = 1;
            if (holder[0] != null) holder[0].dismiss();
            host.askFolderForThemePhoto();
        });
        box.addView(foldersBtn);
        if (host.hasPendingThemePhoto() || host.store.hasThemePhoto()) {
            final java.io.File previewFile = host.themePhotoSourceFile();
            host.ioPool.execute(() -> {
                android.graphics.Bitmap bmp =
                        ImageUtil.decodeSampled(previewFile, 360);
                final int[] derived = bmp != null ? ColorUtil.deriveThemeColors(bmp) : null;
                host.runOnUiThread(() -> {
                    if (dismissed[0]) {
                        if (bmp != null) {
                            try { bmp.recycle(); } catch (Exception ignored) { }
                        }
                        return;
                    }
                    if (derived != null) previewBg[0] = derived[0];
                    previewBase[0] = bmp;
                    refreshPreview[0].run();
                });
            });
        }
        refreshPreview[0].run();
        AlertDialog.Builder builder = host.themedDialog()
            .setTitle("🖼️ Tema por foto")
            .setView(box)
            .setPositiveButton("Aplicar tema", (d, w) -> {
                outcome[0] = 2;
                host.applyPhotoTheme(blur[0]);
            })
            .setNegativeButton("✕ Fechar", null);
        if (host.themePhotoActive) {
            builder.setNeutralButton("Remover foto", (d, w) -> {
                outcome[0] = 2;
                host.removePhotoTheme();
            });
        }
        holder[0] = NotesDialog.showSmooth(builder.create(), box);
        holder[0].setOnDismissListener(d -> {
            dismissed[0] = true;
            if (pendingRefresh[0] != null) {
                host.mainHandler.removeCallbacks(pendingRefresh[0]);
            }
            // fechou sem aplicar: a foto escolhida era só pendente e
            // não troca a do tema (nem no próximo abrir, nem no backup)
            if (outcome[0] == 0) {
                try { host.pendingThemePhotoFile().delete(); } catch (Exception ignored) { }
            }
            preview.setImageBitmap(null);
            if (previewShown[0] != null && previewShown[0] != previewBase[0]) {
                try { previewShown[0].recycle(); } catch (Exception ignored) { }
            }
            if (previewBase[0] != null) {
                try { previewBase[0].recycle(); } catch (Exception ignored) { }
            }
            previewShown[0] = null;
            previewBase[0] = null;
        });
    }
}
