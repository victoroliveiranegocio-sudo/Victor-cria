package com.victor.victorcria;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Simulação em tempo real da tela do app para os ajustes de
 * tamanho/saturação da Loja de temas.
 *
 * Usa exatamente as mesmas contas da tela real
 * ({@link VisualTuning} + {@link Design}): mexer no rodapé não
 * muda as abas, mexer nas abas não muda o rodapé nem os últimos
 * acessos, e a saturação tinge só a interface — capa/foto/mídia
 * desenhadas aqui ficam fiéis, sem filtro.
 *
 * Sem bordas: cartões, menus e ícones não têm linha em volta;
 * só o botão de ação da simulação leva o fio fino da loja,
 * igual ao app.
 */
final class VisualTuningPreview extends View {
    private final MainActivity host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    int navPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int tabPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int recentPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int saturationPercent = VisualTuning.SATURATION_DEFAULT_PERCENT;

    VisualTuningPreview(MainActivity host) {
        super(host);
        this.host = host;
        setContentDescription("Simulação da tela do app com os "
                + "ajustes de tamanho e saturação");
    }

    void setValues(int nav, int tab, int recent, int saturation) {
        navPercent = VisualTuning.clampIconPercent(nav);
        tabPercent = VisualTuning.clampIconPercent(tab);
        recentPercent = VisualTuning.clampIconPercent(recent);
        saturationPercent =
                VisualTuning.clampSaturationPercent(saturation);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = host.dp(340);
        setMeasuredDimension(w, h);
    }

    /** dp do app -> unidades da simulação (tela de 360dp = 100). */
    private float u(float appDp) {
        return appDp / 3.6f;
    }

    private void fill(float x, float y, float w, float h,
            float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        rect.set(x, y, x + w, y + h);
        canvasRef.drawRoundRect(rect, radius, radius, paint);
    }

    private Canvas canvasRef;

    private void text(String s, float x, float y, float size,
            int color, boolean bold) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setFakeBoldText(bold);
        paint.setTypeface(Appearance.typeface(bold));
        canvasRef.drawText(s, x, y, paint);
        paint.setFakeBoldText(false);
    }

    private void icon(int glyph, float cx, float cy, float appDp) {
        int px = Math.max(8, Math.round(appDp * getWidth() / 360f));
        Drawable d = AppIcons.forGlyph(glyph, px);
        if (d == null) return;
        float size = u(appDp) * getWidth() / 100f;
        int left = Math.round(cx - size / 2f);
        int top = Math.round(cy - size / 2f);
        d.setBounds(left, top, left + Math.round(size),
                top + Math.round(size));
        d.draw(canvasRef);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvasRef = canvas;
        float w = getWidth();
        float h = getHeight();
        float unit = w / 100f;
        // Cores originais salvas do tema; a paleta aplica a
        // saturação sendo arrastada, sem acumular efeito.
        SharedPreferences p = host.getSharedPreferences(
                "victorcria", Context.MODE_PRIVATE);
        int rawBg = Color.parseColor(
                p.getString("theme_bg", "#000000"));
        int rawSurface = Color.parseColor(
                p.getString("theme_surface", "#161616"));
        int rawAccent = Color.parseColor(
                p.getString("theme_accent", "#FFFFFF"));
        int[] pal = VisualTuning.palette(
                rawBg, rawSurface, rawAccent, saturationPercent);
        int bg = pal[0];
        int surface = pal[1];
        int accent = pal[2];
        int surfaceAlt = pal[3];
        int textColor = ColorUtil.luminance(bg) > 0.55
                ? 0xFF141414 : 0xFFFFFFFF;
        int subColor = ColorUtil.withAlpha(textColor, 170);
        float radius = Math.max(6f,
                Appearance.radiusFor(Appearance.shape) * unit * 0.7f);

        // Ícones desenhados seguem a saturação do rascunho;
        // pacotes em bitmap e mídia não são filtrados.
        int savedSaturation = Appearance.saturationPercent;
        Appearance.saturationPercent = saturationPercent;
        try {
            drawScreen(w, h, unit, bg, surface, surfaceAlt, accent,
                    textColor, subColor, radius);
        } finally {
            Appearance.saturationPercent = savedSaturation;
        }
    }

    private void drawScreen(float w, float h, float unit, int bg,
            int surface, int surfaceAlt, int accent, int textColor,
            int subColor, float radius) {
        // Fundo da tela simulada (interface: satura junto).
        fill(0, 0, w, h, radius, bg);
        float pad = 5 * unit;

        // Capa fiel (mídia não satura) ou faixa do tema.
        float coverH = 15 * unit;
        Bitmap cover = ThemeStore.previewCover(host);
        if (cover != null && !cover.isRecycled()) {
            canvasRef.save();
            rect.set(pad, pad, w - pad, pad + coverH);
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(rect, radius, radius,
                    android.graphics.Path.Direction.CW);
            canvasRef.clipPath(clip);
            float scale = Math.max(rect.width() / cover.getWidth(),
                    rect.height() / cover.getHeight());
            float dw = cover.getWidth() * scale;
            float dh = cover.getHeight() * scale;
            RectF dst = new RectF(rect.centerX() - dw / 2f,
                    rect.centerY() - dh / 2f,
                    rect.centerX() + dw / 2f,
                    rect.centerY() + dh / 2f);
            paint.setStyle(Paint.Style.FILL);
            canvasRef.drawBitmap(cover, null, dst, paint);
            canvasRef.restore();
        } else {
            fill(pad, pad, w - 2 * pad, coverH, radius, surfaceAlt);
        }
        // Foto/inicial sobre a capa, nome e foco.
        Bitmap photo = ThemeStore.previewPhoto(host);
        float avatar = 11 * unit;
        float avatarX = pad + 2 * unit;
        float avatarY = pad + coverH - avatar * 0.55f;
        if (photo != null && !photo.isRecycled()) {
            canvasRef.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addCircle(avatarX + avatar / 2f,
                    avatarY + avatar / 2f, avatar / 2f,
                    android.graphics.Path.Direction.CW);
            canvasRef.clipPath(clip);
            Rect src = new Rect(0, 0, photo.getWidth(),
                    photo.getHeight());
            RectF dst = new RectF(avatarX, avatarY,
                    avatarX + avatar, avatarY + avatar);
            canvasRef.drawBitmap(photo, src, dst, paint);
            canvasRef.restore();
        } else {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            canvasRef.drawCircle(avatarX + avatar / 2f,
                    avatarY + avatar / 2f, avatar / 2f, paint);
            String initial = host.store.profileName.isEmpty()
                    ? "V" : host.store.profileName.substring(0, 1)
                            .toUpperCase(java.util.Locale.ROOT);
            paint.setColor(ColorUtil.luminance(accent) > 0.55
                    ? 0xFF141414 : 0xFFFFFFFF);
            paint.setTextSize(5.5f * unit);
            paint.setFakeBoldText(true);
            paint.setTextAlign(Paint.Align.CENTER);
            canvasRef.drawText(initial, avatarX + avatar / 2f,
                    avatarY + avatar / 2f + 1.9f * unit, paint);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setFakeBoldText(false);
        }
        float nameX = avatarX + avatar + 3 * unit;
        text(host.store.profileName.isEmpty()
                        ? "VICTOR CRIA" : host.store.profileName,
                nameX, pad + coverH + 2.5f * unit,
                4.6f * unit, textColor, true);
        if (!host.store.profileFocus.isEmpty()) {
            text(host.store.profileFocus, nameX,
                    pad + coverH + 7 * unit, 3.4f * unit,
                    subColor, false);
        }

        float y = pad + coverH + 11 * unit;
        text("Últimos acessos", pad, y, 4.2f * unit, textColor, true);
        y += 2.5f * unit;

        // Cartões de últimos acessos: ícone grande preenchendo a
        // área vazia; nome/subtítulo embaixo, no mesmo canto.
        int recentDp = Math.min(
                Design.recentIconDp(recentPercent), 124);
        float recentArea = Math.max(26 * unit,
                (u(recentDp) + 4) * unit);
        float cardW = (w - 2 * pad - 3 * unit) / 2f;
        float cardH = recentArea + 11 * unit;
        int[] recentGlyphs = {AppIcons.THEME, AppIcons.BOARD};
        String[] recentNames = {"Loja de temas", "Prancheta"};
        for (int i = 0; i < 2; i++) {
            float x = pad + i * (cardW + 3 * unit);
            fill(x, y, cardW, cardH, radius, surface);
            icon(recentGlyphs[i], x + cardW / 2f,
                    y + recentArea / 2f, recentDp);
            text(recentNames[i], x + 3 * unit,
                    y + recentArea + 5 * unit,
                    3.8f * unit, textColor, true);
            text("Aba", x + 3 * unit,
                    y + recentArea + 9.5f * unit,
                    3.2f * unit, subColor, false);
        }
        y += cardH + 4 * unit;

        // Botões de ação das abas/menus (fio fino só aqui,
        // igual ao app; ícone sem borda).
        int tabDp = Design.iconDp(true, false, false, tabPercent);
        float btnH = Math.max(13 * unit, (u(tabDp) + 7) * unit);
        String[] btnNames = {"Pastas", "Livros"};
        int[] btnGlyphs = {AppIcons.FOLDER, AppIcons.BOOK};
        for (int i = 0; i < 2; i++) {
            float x = pad + i * (cardW + 3 * unit);
            fill(x, y, cardW, btnH, radius, surface);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, unit * 0.35f));
            paint.setColor(ColorUtil.withAlpha(accent, 120));
            rect.set(x, y, x + cardW, y + btnH);
            canvasRef.drawRoundRect(rect, radius, radius, paint);
            icon(btnGlyphs[i], x + 4 * unit + u(tabDp) * unit / 2f,
                    y + btnH / 2f, tabDp);
            text(btnNames[i],
                    x + 5 * unit + u(tabDp) * unit,
                    y + btnH / 2f + 1.4f * unit,
                    3.8f * unit, textColor, false);
        }
        y += btnH + 4 * unit;

        // Ícones soltos das abas/menus, um selecionado maior.
        int tabSelDp = Design.iconDp(true, false, true, tabPercent);
        float rowH = (u(tabSelDp) + 4) * unit;
        if (y + rowH < h - 20 * unit) {
            int[] glyphs = {AppIcons.IMAGE, AppIcons.PALETTE,
                    AppIcons.PLAY, AppIcons.SEARCH};
            float step = (w - 2 * pad) / glyphs.length;
            for (int i = 0; i < glyphs.length; i++) {
                int dp = i == 1 ? tabSelDp : tabDp;
                icon(glyphs[i], pad + step * i + step / 2f,
                        y + rowH / 2f, dp);
            }
        }

        // Rodapé só de ícones: selecionada maior, sem pílula
        // nem borda atrás.
        int navDp = Design.navIconDp(false, navPercent);
        int navSelDp = Design.navIconDp(true, navPercent);
        float barH = u(Design.NAV_BAR_HEIGHT_DP) * unit; // barra fixa e fina
        float barY = h - barH;
        // vidro fosco igual ao app: esmaece em gradiente ate
        // transparencia total na borda de cima, sem bloco chapado
        float fadeH = u(BottomNav.NAV_FADE_DP) * unit;
        int strips = 12;
        for (int i = 0; i < strips; i++) {
            float t = i / (float) strips;
            int alpha = FrostedGlass.navAlpha(t,
                    fadeH / (fadeH + barH), 235);
            fill(0, barY - fadeH + (fadeH + barH) * t, w,
                    (fadeH + barH) / strips + 1f, 0,
                    ColorUtil.withAlpha(surface, alpha));
        }
        int[] navGlyphs = {AppIcons.PROFILE, AppIcons.FOLDER,
                AppIcons.BOARD, AppIcons.BOOK, AppIcons.PALETTE};
        float step = w / navGlyphs.length;
        for (int i = 0; i < navGlyphs.length; i++) {
            int dp = i == 0 ? navSelDp : navDp;
            icon(navGlyphs[i], step * i + step / 2f,
                    barY + barH / 2f, dp);
        }
    }
}
