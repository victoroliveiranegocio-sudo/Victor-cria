package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.ExifInterface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.MimeTypeMap;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.victor.victorcria.BoardView;
import com.victor.victorcria.ColorWheelView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.PdfUtil;
import com.victor.victorcria.Store;
import com.victor.victorcria.StudyUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

/** Diálogos de tema: seletor, cor personalizada e
 *  tema por foto.
 *  Extraído da MainActivity sem mudar comportamento;
 *  estado continua na Activity (host). */
final class ThemeDialogs {
    private ThemeDialogs() { }

    static void showThemePicker(MainActivity host) {
        String[][] themes = {
            {"⚫ Preto clássico", "#000000", "#161616", "#FFFFFF"},
            {"🟣 Roxo necromante", "#12081F", "#241040", "#B388FF"},
            {"🔵 Azul Telegram", "#0E1621", "#17212B", "#2AABEE"},
            {"🟢 Verde menta", "#071410", "#10231B", "#3DDC97"},
            {"🟠 Laranja quente", "#170D05", "#2A1A0C", "#FF9800"},
            {"🔴 Vermelho vinho", "#170608", "#2A1014", "#EF5350"},
            {"⚪ Claro papel", "#F5F1E8", "#FFFFFF", "#5D4037"},
            {"🌸 Rosa suave", "#1A0B14", "#2E1524", "#F48FB1"},
            {"🩵 Ciano gelo", "#04141A", "#0B2630", "#4DD0E1"},
            {"🟡 Amarelo mostarda", "#171204", "#2B2108", "#FFCA28"},
            {"🟤 Marrom café", "#140B06", "#28180E", "#BCAAA4"},
            {"🩶 Cinza grafite", "#101114", "#1E2026", "#B0BEC5"},
            {"🟪 Magenta neon", "#18041C", "#2E0A36", "#E040FB"},
            {"🌊 Oceano profundo", "#020D1A", "#07203A", "#40C4FF"},
            {"🌿 Floresta", "#061206", "#10240F", "#69F0AE"},
            {"🍑 Pêssego claro", "#FFF3E8", "#FFFFFF", "#E65100"},
            {"🪻 Lavanda clara", "#EDE7F6", "#FFFFFF", "#5E35B1"},
            {"❄️ Branco gelo", "#ECEFF1", "#FFFFFF", "#0277BD"}
        };
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        final AlertDialog[] holder = new AlertDialog[1];
        Button store = host.bigButton("Loja de temas (aparência completa)", true);
        store.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        store.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        LinearLayout.LayoutParams storeLp = new LinearLayout.LayoutParams(-1, host.dp(56));
        storeLp.bottomMargin = host.dp(10);
        store.setLayoutParams(storeLp);
        store.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            ThemeStore.show(host);
        });
        box.addView(store);
        // secao reduzida por botao: 18 cores so ao tocar
        final LinearLayout colorsBox = new LinearLayout(host);
        colorsBox.setOrientation(1);
        colorsBox.setVisibility(android.view.View.GONE);
        Button colorsToggle = host.bigButton("🎨 Cores rápidas  ›", false);
        colorsToggle.setGravity(android.view.Gravity.START
                | android.view.Gravity.CENTER_VERTICAL);
        colorsToggle.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
        LinearLayout.LayoutParams colorsLp =
                new LinearLayout.LayoutParams(-1, host.dp(52));
        colorsLp.bottomMargin = host.dp(6);
        colorsToggle.setLayoutParams(colorsLp);
        colorsToggle.setOnClickListener(v -> {
            boolean open = colorsBox.getVisibility()
                    != android.view.View.VISIBLE;
            colorsBox.setVisibility(open
                    ? android.view.View.VISIBLE : android.view.View.GONE);
            UiChrome.applyAppIcon(host, colorsToggle,
                    open ? "🎨 Cores rápidas  ▾" : "🎨 Cores rápidas  ›",
                    32, Ui.SURFACE_ALT);
            colorsToggle.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
        });
        box.addView(colorsToggle);
        box.addView(colorsBox);
        for (String[] t : themes) {
            Button b = host.bigButton(t[0], false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(52));
            lp.bottomMargin = host.dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                host.saveTheme(t[1], t[2], t[3]);
                if (holder[0] != null) holder[0].dismiss();
                host.toast("Tema aplicado: " + t[0]);
                host.render();
            });
            colorsBox.addView(b);
        }
        Button photoTheme = host.bigButton(host.themePhotoActive
                ? "🖼️ Tema por foto (ativo)" : "🖼️ Tema por foto", true);
        LinearLayout.LayoutParams photoLp = new LinearLayout.LayoutParams(-1, host.dp(52));
        photoLp.bottomMargin = host.dp(6);
        photoTheme.setLayoutParams(photoLp);
        photoTheme.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            showPhotoTheme(host);
        });
        box.addView(photoTheme);
        Button custom = host.bigButton("🎛️ Cor personalizada (saturação e exposição)", true);
        custom.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            showCustomTheme(host);
        });
        box.addView(custom);
        box.addView(host.text("O tema muda as cores do app inteiro e fica salvo. A imagem de fundo da galeria (na loja de temas, em Fundo da tela) fica em qualquer tema, com barra de desfoque. No tema por foto, além do fundo, as cores combinam com a foto.", 12.0f, Ui.TEXT_DIM, false));
        // continuidade: depois da linha, as abas do app (como no menu ☰)
        MainMenuViews.addTabsSection(host, box, () -> {
            if (holder[0] != null) holder[0].dismiss();
        });
        ScrollView themeScroll = new ElasticScrollView(host);
        themeScroll.addView(box);
        holder[0] = NotesDialog.showSmooth(host.themedDialog()
            .setTitle("🎨 Cores do app")
            .setView(themeScroll)
            .setNegativeButton("✕ Fechar", null)
            .create(), themeScroll);
    }

    static void showCustomTheme(MainActivity host) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(18), host.dp(10), host.dp(18), host.dp(10));
        final float[] hsv = {265f, 0.75f, 0.85f};
        View preview = new View(host);
        preview.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(64)));
        box.addView(preview);
        TextView info = host.text("", 13.0f, Ui.TEXT_DIM, false);
        info.setPadding(0, host.dp(8), 0, host.dp(4));
        box.addView(info);
        String[] labels = {"Matiz (cor)", "Saturação", "Exposição (brilho)"};
        int[] maxes = {360, 100, 100};
        Runnable[] refresh = new Runnable[1];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            box.addView(host.text(labels[i], 14.0f, Ui.TEXT, true));
            android.widget.SeekBar bar = new android.widget.SeekBar(host);
            bar.setMax(maxes[i]);
            bar.setProgress(idx == 0 ? 265 : idx == 1 ? 75 : 85);
            bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                    hsv[idx] = idx == 0 ? prog : prog / 100f;
                    refresh[0].run();
                }
                @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { }
                @Override public void onStopTrackingTouch(android.widget.SeekBar sb) { }
            });
            box.addView(bar);
        }
        refresh[0] = () -> {
            int accent = android.graphics.Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
            int bg = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.85f), hsv[2] * 0.14f});
            int surface = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.8f), hsv[2] * 0.26f});
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{bg, surface, accent});
            gd.setCornerRadius(host.dp(16));
            preview.setBackground(gd);
            info.setText(String.format(java.util.Locale.US,
                "Matiz %.0f° · Saturação %.0f%% · Exposição %.0f%%", hsv[0], hsv[1] * 100, hsv[2] * 100));
        };
        refresh[0].run();
        NotesDialog.showSmooth(host.themedDialog()
            .setTitle("🎛️ Cor personalizada")
            .setView(box)
            .setPositiveButton("Aplicar tema", (d, w) -> {
                int accent = android.graphics.Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
                int bg = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.85f), hsv[2] * 0.14f});
                int surface = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.8f), hsv[2] * 0.26f});
                host.saveTheme(String.format("#%06X", bg & 0xFFFFFF),
                          String.format("#%06X", surface & 0xFFFFFF),
                          String.format("#%06X", accent & 0xFFFFFF));
                host.toast("Tema personalizado aplicado 🎨");
                host.render();
            })
            .setNegativeButton("✕ Cancelar", null)
            .create(), box);
    }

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
            sharpBtn.setBackground(host.roundedBg(blur[0] <= 0 ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
            sharpBtn.setTextColor(blur[0] <= 0 ? Ui.ACCENT_TEXT : Ui.TEXT);
            blurBtn.setBackground(host.roundedBg(blur[0] > 0 ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
            blurBtn.setTextColor(blur[0] > 0 ? Ui.ACCENT_TEXT : Ui.TEXT);
            info.setText(!host.hasPendingThemePhoto() && !host.store.hasThemePhoto()
                    ? "Escolha uma foto: ela vira o fundo do app e as cores combinam com ela."
                    : blur[0] <= 0
                        ? "Foto nítida como fundo do tema."
                        : "Foto desfocada · borrão " + blur[0] + "%");
            if (previewBase[0] == null) return;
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
                // prévia com pequena espera: arrastar a barra não gera
                // um borrão novo a cada pixel do dedo
                if (pendingRefresh[0] != null) {
                    host.mainHandler.removeCallbacks(pendingRefresh[0]);
                }
                pendingRefresh[0] = () -> refreshPreview[0].run();
                host.mainHandler.postDelayed(pendingRefresh[0], 90L);
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                refreshPreview[0].run();
            }
        });
        Button galleryBtn = host.bigButton("📱 Escolher da galeria", false);
        galleryBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(52)));
        galleryBtn.setOnClickListener(v -> {
            outcome[0] = 1;
            if (holder[0] != null) holder[0].dismiss();
            host.pickThemePhotoFromPhone();
        });
        box.addView(galleryBtn);
        Button foldersBtn = host.bigButton("🗂️ Das pastas do app", false);
        LinearLayout.LayoutParams foldersLp = new LinearLayout.LayoutParams(-1, host.dp(52));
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
                        ImageUtil.decodeSampled(previewFile, 720);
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
