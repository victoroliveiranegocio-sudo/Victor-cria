package com.victor.victorcria;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.ScrollView;

/**
 * Janela flutuante unica do app (padrao DRAWING V transplantado):
 * TODA janela de TODA pagina passa por aqui — dialogos
 * (UiChrome.themedDialog), lista de abas, caixa de funcoes do
 * +, camada de escolha, notas e articulacao. Sem excecao; a
 * trava (tools/verificar.sh) reprova janela fora deste caminho.
 *
 * Formato: grande centralizada, ~88% da largura, cantos
 * generosos (36dp), desfoque REAL so dentro da janela
 * (captura da regiao atras dela + blur regulavel 0-100%,
 * padrao 70%, em Aparencia > Janelas flutuantes), atras/fora
 * a tela fica NITIDA sem veu na tela inteira (dimAmount 0,
 * sem overlay de desfoque), sombra desfocada com 50% atras.
 * Funcoes que nao cabem rolam dentro (teto ~64% da altura p/
 * opcoes, 72% p/ formulario); confirmacao pequena abraca o
 * conteudo. Cores so do caminho unico (identidade/foto).
 */
final class GlassPopup {
    private GlassPopup() { }

    static final int WIDTH_PCT = 88;
    static final int RADIUS_DP = 36;
    static final int OPTIONS_HEIGHT_PCT = 64;
    static final int MAX_HEIGHT_PCT = 72;
    static final int SHADOW_ALPHA = 0x80; // sombra 50%
    private static final float CAPTURE_SCALE = 0.25f;
    private static final int MAX_SIDE = 720;
    private static final int TAG_KEY = 0x64767732;

    static int widthPx(MainActivity host) {
        int screenW = host.getResources()
                .getDisplayMetrics().widthPixels;
        return Math.max(host.dp(280),
                screenW * WIDTH_PCT / 100);
    }

    /** Fundo desfocado real da regiao atras da janela, so
     *  dentro dela. Null quando nao da p/ capturar (site
     *  aberto, raiz sem tamanho): quem chama usa o vidro
     *  quase opaco do caminho unico, nunca transparente
     *  sobre fundo nitido. */
    static Drawable backdrop(MainActivity host, int left,
            int top, int width, int height) {
        try {
            View behind = host.root;
            if (behind == null || host.socialWebOpen
                    || behind.getWidth() < 2
                    || behind.getHeight() < 2
                    || width < 2 || height < 2) {
                return null;
            }
            int bw = behind.getWidth(), bh = behind.getHeight();
            int sw = Math.max(2, Math.round(bw * CAPTURE_SCALE));
            int sh = Math.max(2, Math.round(bh * CAPTURE_SCALE));
            Bitmap small = Bitmap.createBitmap(sw, sh,
                    Bitmap.Config.ARGB_8888);
            Canvas sc = new Canvas(small);
            sc.drawColor(Ui.BG);
            sc.scale(CAPTURE_SCALE, CAPTURE_SCALE);
            behind.draw(sc);
            int cx = clamp(Math.round(left * CAPTURE_SCALE), 0, sw - 1);
            int cy = clamp(Math.round(top * CAPTURE_SCALE), 0, sh - 1);
            int cw = clamp(Math.round(width * CAPTURE_SCALE),
                    1, sw - cx);
            int ch = clamp(Math.round(height * CAPTURE_SCALE),
                    1, sh - cy);
            Bitmap crop = Bitmap.createBitmap(small, cx, cy, cw, ch);
            small.recycle();
            // intensidade regulavel: 0 = fundo real nitido atras
            // do veu leve; 70 padrao = fosco forte; 100 = maximo
            float f = Appearance.clampPopupBlur(
                    Appearance.popupBlur) / 100f;
            int tw = Math.max(8, Math.min(320,
                    Math.round(cw / (1f + 3f * f))));
            int th = Math.max(8, Math.min(320,
                    Math.round(ch / (1f + 3f * f))));
            Bitmap tiny = Bitmap.createScaledBitmap(
                    crop, tw, th, true);
            crop.recycle();
            int passes = Math.round(f * 5f);
            int radius = 1 + Math.round(f * 4f);
            for (int i = 0; i < passes; i++) {
                BlurUtil.boxBlur(tiny, radius);
            }
            int fw = Math.min(MAX_SIDE, width);
            int fh = Math.max(2,
                    Math.round(height * (fw / (float) width)));
            Bitmap out = Bitmap.createBitmap(fw, fh,
                    Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            float r = RADIUS_DP * host.getResources()
                    .getDisplayMetrics().density * fw / width;
            Path clip = new Path();
            clip.addRoundRect(new RectF(0, 0, fw, fh), r, r,
                    Path.Direction.CW);
            oc.clipPath(clip);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            oc.drawBitmap(tiny, new Rect(0, 0, tw, th),
                    new RectF(0, 0, fw, fh), p);
            tiny.recycle();
            // veu leve da cor do caminho unico (claro 50%,
            // escuro 35%): desfoque visivel, texto legivel
            oc.drawColor(ColorUtil.withAlpha(Ui.BG,
                    Ui.LIGHT ? 128 : 89));
            Paint sheen = new Paint();
            sheen.setShader(new LinearGradient(0, 0, 0, fh,
                    Ui.LIGHT ? 0x40FFFFFF : 0x2EFFFFFF,
                    0x00FFFFFF, Shader.TileMode.CLAMP));
            oc.drawRect(0, 0, fw, fh, sheen);
            return new StretchDrawable(out);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Reserva sem captura: vidro quase opaco do caminho
     *  unico, cantos da janela, sem borda/moldura. */
    static Drawable glassFallback(MainActivity host) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        ColorUtil.withAlpha(
                                ColorUtil.blend(Ui.SURFACE,
                                        0xFFFFFFFF,
                                        Ui.LIGHT ? 0.35f : 0.10f),
                                242),
                        ColorUtil.withAlpha(Ui.BG, 237)});
        g.setCornerRadius(host.dp(RADIUS_DP));
        return g;
    }

    /** Veste um cartao flutuante (menu/choice/notas) no
     *  padrao unico, na posicao/tamanho que ele vai ocupar. */
    static void applyCard(MainActivity host, View card,
            int left, int top, int width, int height) {
        Drawable bg = backdrop(host, left, top, width, height);
        card.setBackground(bg != null ? bg : glassFallback(host));
        styleWindowSurface(host, card);
    }

    /** Cantos generosos, recorte na forma e sombra desfocada
     *  50% atras — igual em dialogo e cartao. */
    static void styleWindowSurface(MainActivity host, View v) {
        final float radiusPx = host.dp(RADIUS_DP);
        v.setClipToOutline(true);
        v.setElevation(host.dp(24));
        if (Build.VERSION.SDK_INT >= 28) {
            v.setOutlineAmbientShadowColor(SHADOW_ALPHA << 24);
            v.setOutlineSpotShadowColor(SHADOW_ALPHA << 24);
        }
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view,
                    Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(),
                        view.getHeight(), radiusPx);
            }
        });
    }

    /** Janela de dialogo no padrao unico. itemsGrid = janela
     *  de funcoes/opcoes (grande, rolagem interna); senao
     *  abraca o conteudo (confirmacao/campo/mensagem). */
    static void applyDialogWindow(MainActivity host,
            AlertDialog dialog, boolean itemsGrid,
            int itemCount, int reservedDp) {
        try {
            if (dialog == null || dialog.getWindow() == null) return;
            Window w = dialog.getWindow();
            int screenH = host.getResources()
                    .getDisplayMetrics().heightPixels;
            int width = widthPx(host);
            WindowManager.LayoutParams a = w.getAttributes();
            a.gravity = Gravity.CENTER;
            a.dimAmount = 0f; // atras nitido, sem veu
            a.flags &= ~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            a.softInputMode = WindowManager.LayoutParams
                    .SOFT_INPUT_ADJUST_RESIZE;
            w.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT));
            if (Build.VERSION.SDK_INT >= 31) {
                w.addFlags(WindowManager.LayoutParams
                        .FLAG_BLUR_BEHIND);
                try {
                    w.setBackgroundBlurRadius(Math.round(200f
                            * Appearance.clampPopupBlur(
                                    Appearance.popupBlur) / 100f));
                } catch (Throwable ignored) { }
            }
            View decor = w.getDecorView();
            decor.setBackgroundColor(Color.TRANSPARENT);
            styleWindowSurface(host, decor);
            int height = WindowManager.LayoutParams.WRAP_CONTENT;
            if (itemsGrid) {
                int contentDp = itemCount * 58 + reservedDp + 32;
                int capPx = screenH * OPTIONS_HEIGHT_PCT / 100;
                height = Math.min(host.dp(contentDp), capPx);
                height = Math.max(height, host.dp(240));
            }
            a.width = width;
            a.height = height;
            a.x = 0;
            a.y = 0;
            w.setAttributes(a);
            int bh = height > 0 ? height : width * 3 / 5;
            int left = (host.getResources()
                    .getDisplayMetrics().widthPixels - width) / 2;
            int top = (screenH - bh) / 2;
            Drawable bg = backdrop(host, left, top, width, bh);
            decor.setBackground(bg != null ? bg
                    : glassFallback(host));
            if (dialog.isShowing()) {
                decor.post(() -> refit(host, dialog, width));
            } else {
                decor.post(() -> {
                    if (dialog.isShowing()) {
                        refit(host, dialog, width);
                    }
                });
            }
        } catch (Throwable ignored) { }
    }

    /** Pos-layout: teto de altura com rolagem interna do
     *  conteudo longo e fundo desfocado no tamanho real. */
    static void refit(MainActivity host, AlertDialog dialog,
            int width) {
        try {
            if (dialog == null || !dialog.isShowing()
                    || dialog.getWindow() == null) return;
            View decor = dialog.getWindow().getDecorView();
            int screenH = host.getResources()
                    .getDisplayMetrics().heightPixels;
            int cap = screenH * MAX_HEIGHT_PCT / 100;
            wrapCustomIfNeeded(host, dialog, cap);
            WindowManager.LayoutParams a =
                    dialog.getWindow().getAttributes();
            if (decor.getHeight() > cap && a.height != cap) {
                a.height = cap;
                dialog.getWindow().setAttributes(a);
                decor.post(() -> refit(host, dialog, width));
                return;
            }
            if (decor.getHeight() > 1 && decor.getWidth() > 1) {
                int[] dl = new int[2], bl = new int[2];
                decor.getLocationOnScreen(dl);
                if (host.root != null) {
                    host.root.getLocationOnScreen(bl);
                }
                String key = decor.getWidth() + "x"
                        + decor.getHeight() + "b"
                        + Appearance.popupBlur + "l" + Ui.LIGHT;
                if (!key.equals(decor.getTag(TAG_KEY))) {
                    Drawable bg = backdrop(host, dl[0] - bl[0],
                            dl[1] - bl[1], decor.getWidth(),
                            decor.getHeight());
                    if (bg != null) {
                        decor.setBackground(bg);
                        decor.setTag(TAG_KEY, key);
                    }
                }
            }
        } catch (Throwable ignored) { }
    }

    /** Conteudo personalizado longo rola DENTRO da janela
     *  quando passa do teto, em vez de cortar. */
    private static void wrapCustomIfNeeded(MainActivity host,
            AlertDialog dialog, int cap) {
        try {
            View decor = dialog.getWindow().getDecorView();
            if (Boolean.TRUE.equals(decor.getTag(TAG_KEY + 1))) {
                return;
            }
            View custom = decor.findViewById(android.R.id.custom);
            if (!(custom instanceof ViewGroup)) return;
            ViewGroup frame = (ViewGroup) custom;
            if (frame.getChildCount() != 1) return;
            View child = frame.getChildAt(0);
            if (child instanceof ScrollView
                    || child instanceof AbsListView
                    || child instanceof EditText) return;
            int avail = cap - host.dp(170);
            if (avail < host.dp(240)) return;
            child.measure(View.MeasureSpec.makeMeasureSpec(
                    Math.max(1, frame.getWidth()),
                    View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(0,
                            View.MeasureSpec.UNSPECIFIED));
            if (child.getMeasuredHeight() <= avail) return;
            frame.removeView(child);
            ScrollView sv = new ScrollView(child.getContext());
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(true);
            sv.setScrollbarFadingEnabled(true);
            sv.setOverScrollMode(
                    View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            sv.addView(child, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            frame.addView(sv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, avail));
            decor.setTag(TAG_KEY + 1, Boolean.TRUE);
        } catch (Throwable ignored) { }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Fundo que estica p/ os limites da janela sem impor
     *  tamanho minimo (blur esticado nao marca). */
    static final class StretchDrawable extends Drawable {
        private final Bitmap bmp;
        private final Paint paint =
                new Paint(Paint.FILTER_BITMAP_FLAG);

        StretchDrawable(Bitmap b) { bmp = b; }

        @Override public void draw(Canvas canvas) {
            if (bmp != null && !bmp.isRecycled()) {
                canvas.drawBitmap(bmp, null, getBounds(), paint);
            }
        }

        @Override public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override public void setColorFilter(
                android.graphics.ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override public int getIntrinsicWidth() { return -1; }
        @Override public int getIntrinsicHeight() { return -1; }
    }
}
