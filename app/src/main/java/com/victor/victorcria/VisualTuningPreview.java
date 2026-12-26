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
 * Previa ao vivo da Loja de temas: simulacao da tela do app
 * a esquerda, opcoes a direita, em TODAS as configuracoes
 * (temas, cores, forma, icones, fonte, pastas, transicao,
 * fundo/desfoque, tamanho/saturacao e tela de inicio).
 * Reflete o estado aplicado na hora; nos arrastos (tamanho,
 * saturacao, desfoque) reflete o rascunho sem atraso, sem
 * reconstruir a secao nem redecodificar foto.
 *
 * Usa exatamente as mesmas contas da tela real
 * ({@link VisualTuning} + {@link Design} + {@link IconFitPolicy}):
 * mexer no menu nao muda as abas, mexer nas abas nao
 * muda o menu nem os ultimos acessos, e a saturacao tinge
 * so a interface — capa/foto/midia ficam fieis, sem filtro.
 * Sem caixas nem bordas em volta de botoes/icones.
 */
final class VisualTuningPreview extends View {
    private final MainActivity host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    int navPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int tabPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int recentPercent = VisualTuning.ICON_DEFAULT_PERCENT;
    int saturationPercent = VisualTuning.SATURATION_DEFAULT_PERCENT;
    /** Rascunho da barra de desfoque (-1 = nivel aplicado). */
    int blurDraft = -1;
    /** Rascunho da cor personalizada (-1 = cores aplicadas). */
    int draftBg = -1;
    int draftSurface = -1;
    int draftAccent = -1;
    // miniatura bem pequena da foto de fundo: ampliada com
    // filtro ela e o desfoque da previa, sem boxBlur por
    // quadro do arrasto (cache por carimbo da foto)
    // previa viva: secao em edicao manda no foco da camera
    // e no elemento animado, em laco enquanto visivel
    private String focusSection = null;
    private float phase = 0.3f;
    private float camCenter = 0.5f;
    private float camZoom = 1f;
    // fase e camera por TEMPO decorrido (nao pelo valor do
    // animator): pausar rolando nao faz a fase saltar ao
    // retomar, e a camera nao depende da taxa de quadros
    private long lastFrameMs = 0L;
    private float camFromC = 0.5f, camFromZ = 1f;
    private float camToC = 0.5f, camToZ = 1f;
    private long camStartMs = 0L;
    private android.animation.ValueAnimator loop;
    // cena parada assada: a tela simulada inteira (fundo,
    // capa, foto, icones, textos) desenha UMA vez num bitmap
    // e cada quadro do laco so cola esse bitmap com a camera
    // e redesenha o elemento animado da secao por cima --
    // antes a cena toda redesenhava a 60fps e a foto do
    // perfil ainda decodificava do disco a cada quadro
    private Bitmap sceneCache;
    private long sceneCacheKey = Long.MIN_VALUE;
    private int palBg, palSurface, palSurfaceAlt, palAccent;
    private int palText, palSub;
    private float palRadius;
    // 0 = cena completa, 1 = assando a parada (sem o
    // elemento animado), 2 = so o elemento animado
    private int drawMode = 0;
    private boolean inAnimated = false;
    private int lastDrawnIndex = -1;
    private long lastClockMinute = -1;
    // estado vivo preservado entre remontagens: aplicar uma
    // opcao chama render() e recria esta vista; sem isto a
    // fase/camera saltavam e a simulacao nao lia tempo real
    private static float savedPhase = 0.3f;
    private static float savedCamCenter = 0.5f;
    private static float savedCamZoom = 1f;
    private static String savedFocusSection = null;
    // crossfade da cena: mudanca aplicada nao troca a
    // simulacao de corte seco, ela esmaece p/ a nova
    private Bitmap fadeFromScene;
    private long fadeStartMs = 0L;
    private long lastBakeMs = 0L;
    private boolean scrollFrameSkip = false;

    /** Segue a secao em edicao: camera desliza para onde a
     *  mudanca se mostra (menu, transicao, icones...). */
    void setFocusSection(String section) {
        if (section == null ? focusSection == null
                : section.equals(focusSection)) return;
        focusSection = section;
        // sem resetar a fase (saltava o elemento animado):
        // a camera desliza do ponto atual ao novo foco
        camFromC = camCenter;
        camFromZ = camZoom;
        camToC = StorePreviewLayout.focusCenterFraction(focus());
        camToZ = StorePreviewLayout.focusZoom(focus());
        camStartMs = android.os.SystemClock.uptimeMillis();
        lastDrawnIndex = -1;
        invalidate();
    }

    private int focus() {
        return StorePreviewLayout.focusForSection(focusSection);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startLoop();
    }

    @Override protected void onDetachedFromWindow() {
        savedPhase = phase;
        savedCamCenter = camCenter;
        savedCamZoom = camZoom;
        savedFocusSection = focusSection;
        if (loop != null) { loop.cancel(); loop = null; }
        if (fadeFromScene != null
                && !fadeFromScene.isRecycled()) {
            fadeFromScene.recycle();
        }
        fadeFromScene = null;
        if (sceneCache != null && !sceneCache.isRecycled()) {
            sceneCache.recycle();
        }
        sceneCache = null;
        sceneCacheKey = Long.MIN_VALUE;
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(
            int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) startLoop();
        else if (loop != null) { loop.cancel(); loop = null; }
    }

    @Override protected void onVisibilityChanged(
            View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility == VISIBLE) startLoop();
        else if (loop != null) { loop.cancel(); loop = null; }
    }

    private void startLoop() {
        if (loop != null || !TransitionAnim.enabled(host)) {
            return;
        }
        loop = android.animation.ValueAnimator.ofFloat(0f, 1f);
        // laco calmo a 1x: demonstra, segura, repete
        loop.setDuration(Motion.duration(4400L));
        loop.setRepeatCount(
                android.animation.ValueAnimator.INFINITE);
        loop.setInterpolator(
                new android.view.animation.LinearInterpolator());
        loop.addUpdateListener(a -> {
            long now = android.os.SystemClock.uptimeMillis();
            long dt = lastFrameMs == 0L ? 16L
                    : Math.min(64L, now - lastFrameMs);
            lastFrameMs = now;
            // rolando as opcoes ao lado a simulacao continua
            // viva e avancando (cena assada, redesenho leve),
            // so redesenha em quadros alternados p/ nao
            // disputar com a rolagem: congelar lia como nao
            // tempo real e saltava ao retomar
            if (!isShown()) return;
            scrollFrameSkip = !scrollFrameSkip;
            if (scrollFrameSkip
                    && Elastic.scrollingRecently(90L)) {
                phase += dt / (float) Motion.duration(4400L);
                if (phase >= 1f) {
                    phase -= (float) Math.floor(phase);
                }
                return;
            }
            phase += dt / (float) Motion.duration(4400L);
            if (phase >= 1f) phase -= (float) Math.floor(phase);
            // camera por tempo, smoothstep de 620ms a 1x do
            // ponto atual ao foco (antes: lerp 0.08/quadro,
            // lento p/ assentar e dependente de fps)
            float ct = Math.min(1f,
                    (now - camStartMs) / (float) Motion.duration(620L));
            float cs = ct * ct * (3f - 2f * ct);
            camCenter = camFromC + (camToC - camFromC) * cs;
            camZoom = camFromZ + (camToZ - camFromZ) * cs;
            boolean camSettled = ct >= 1f;
            if (camSettled) {
                camCenter = camToC;
                camZoom = camToZ;
                int segments = StorePreviewLayout
                        .animatedSegments(focus());
                if (segments == 0) {
                    long minute = System.currentTimeMillis()
                            / 60000L;
                    if (Appearance.splashClock != 1
                            || minute == lastClockMinute) {
                        return;
                    }
                    lastClockMinute = minute;
                }
                int index = StorePreviewLayout
                        .demoIndex(phase, segments);
                if (StorePreviewLayout.demoT(phase, segments)
                        >= 1f && index == lastDrawnIndex) {
                    return;
                }
                lastDrawnIndex = index;
            }
            invalidate();
        });
        loop.start();
    }

    private Bitmap tinyBlur;
    private long tinyBlurStamp = Long.MIN_VALUE;

    VisualTuningPreview(MainActivity host) {
        super(host);
        this.host = host;
        phase = savedPhase;
        camCenter = savedCamCenter;
        camZoom = savedCamZoom;
        camFromC = camToC = camCenter;
        camFromZ = camToZ = camZoom;
        focusSection = savedFocusSection;
        setContentDescription("Prévia ao vivo da tela do app "
                + "com a modificação da Loja de temas");
    }

    /** Rascunho do desfoque do fundo, em tempo real. */
    void setBlurDraft(int level) {
        blurDraft = Math.max(0, Math.min(100, level));
        invalidate();
    }

    /** Rascunho da cor personalizada, em tempo real. */
    void setDraftColors(int bg, int surface, int accent) {
        draftBg = bg;
        draftSurface = surface;
        draftAccent = accent;
        invalidate();
    }

    /** Volta aos valores aplicados (troca de secao/tema). */
    void syncWithApplied() {
        draftBg = -1;
        draftSurface = -1;
        draftAccent = -1;
        navPercent = Appearance.navIconPercent;
        tabPercent = Appearance.tabIconPercent;
        recentPercent = Appearance.recentIconPercent;
        saturationPercent = Appearance.saturationPercent;
        blurDraft = -1;
        invalidate();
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
        // altura do painel da previa (coluna esquerda da loja);
        // a simulacao inteira escala para caber nela
        // (proporcoes fieis, nada sobreposto nem cortado em
        // qualquer posicao dos sliders ate 220%)
        int specH = MeasureSpec.getSize(heightSpec);
        int h = specH > 0 ? specH : host.dp(460);
        setMeasuredDimension(w, h);
    }

    /** Unidade da simulacao ja escalada p/ caber na altura. */
    private float unitPx = 1f;
    private float originX = 0f;

    /** dp do app -> unidades da simulação (tela de 360dp = 100). */
    private float u(float appDp) {
        return appDp / 3.6f;
    }

    private boolean skipDraw() {
        return drawMode == 2 && !inAnimated;
    }

    private void fill(float x, float y, float w, float h,
            float radius, int color) {
        if (skipDraw()) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        rect.set(x, y, x + w, y + h);
        canvasRef.drawRoundRect(rect, radius, radius, paint);
    }

    private Canvas canvasRef;

    private void text(String s, float x, float y, float size,
            int color, boolean bold) {
        if (skipDraw()) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setFakeBoldText(bold);
        paint.setTypeface(Appearance.typeface(bold));
        canvasRef.drawText(s, x, y, paint);
        paint.setFakeBoldText(false);
    }

    private void icon(int glyph, float cx, float cy, float appDp) {
        if (skipDraw()) return;
        int px = Math.max(8, Math.round(appDp * getWidth() / 360f));
        Drawable d = AppIcons.forGlyph(glyph, px);
        if (d == null) return;
        float size = u(appDp) * unitPx;
        int left = Math.round(cx - size / 2f);
        int top = Math.round(cy - size / 2f);
        d.setBounds(left, top, left + Math.round(size),
                top + Math.round(size));
        d.draw(canvasRef);
    }

    /** Chave da cena parada: qualquer mudanca que aparece
     *  na simulacao (tamanho, rascunhos, tema, foto, secao)
     *  muda a chave e a cena assa de novo; o laco em si
     *  (fase/camera) nao entra. */
    private long sceneKey(float w, float h) {
        long k = 1125899906842597L;
        k = mix(k, Math.round(w)); k = mix(k, Math.round(h));
        k = mix(k, navPercent); k = mix(k, tabPercent);
        k = mix(k, recentPercent);
        k = mix(k, saturationPercent);
        k = mix(k, blurDraft);
        k = mix(k, draftBg); k = mix(k, draftSurface);
        k = mix(k, draftAccent);
        k = mix(k, focus());
        k = mix(k, Appearance.shape);
        k = mix(k, Appearance.iconStyle);
        k = mix(k, Appearance.font);
        k = mix(k, Appearance.folder);
        k = mix(k, Appearance.transition);
        k = mix(k, Appearance.backdrop);
        k = mix(k, Appearance.splashClock);
        k = mix(k, Appearance.backdropBlurLevel);
        k = mix(k, Appearance.popupStyle);
        k = mix(k, Appearance.menuStyle);
        k = mix(k, Appearance.saturationPercent);
        k = mix(k, Appearance.preset);
        k = mix(k, Appearance.installedFontId.hashCode());
        k = mix(k, Appearance.installedPresetId.hashCode());
        k = mix(k, String.valueOf(
                Appearance.installedIconPackId).hashCode());
        k = mix(k, Ui.BG); k = mix(k, Ui.SURFACE);
        k = mix(k, Ui.SURFACE_ALT); k = mix(k, Ui.ACCENT);
        k = mix(k, Ui.ACCENT_COMP);
        k = mix(k, Ui.ACCENT_PARTNER_COMP);
        k = mix(k, (int) host.themePhotoStamp);
        k = mix(k, host.themePhotoActive ? 1 : 0);
        k = mix(k, host.store.profileName.hashCode());
        k = mix(k, host.store.profileFocus.hashCode());
        k = mix(k, fileStamp(host.store.profileCoverFile()));
        k = mix(k, fileStamp(host.store.profilePhotoFile()));
        if (Appearance.splashClock == 1) {
            k = mix(k, (int) (System.currentTimeMillis()
                    / 60000L));
        }
        return k;
    }

    private static long mix(long k, int v) {
        return k * 31L + v;
    }

    private static int fileStamp(java.io.File f) {
        return (int) (f.lastModified() ^ f.length() * 31L);
    }

    /** O foco tem elemento animado no laco? */
    private boolean hasAnimated() {
        int f = focus();
        return f == StorePreviewLayout.FOCUS_ICONS
                || f == StorePreviewLayout.FOCUS_POPUP
                || f == StorePreviewLayout.FOCUS_TRANSITION
                || (f == StorePreviewLayout.FOCUS_MENU
                        && MenuChromePolicy.waveFooter(
                                Appearance.menuStyle));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        long key = sceneKey(w, h);
        if (sceneCache == null || sceneCache.isRecycled()
                || key != sceneCacheKey) {
            // cena anterior vira o fundo do crossfade (copia:
            // o bitmap dela e reutilizado no reassamento)
            long nowMs = android.os.SystemClock.uptimeMillis();
            // arrasto continuo reassando sem parar: direto,
            // sem crossfade reiniciando a cada passo
            if (sceneCache != null && !sceneCache.isRecycled()
                    && sceneCacheKey != Long.MIN_VALUE
                    && nowMs - lastBakeMs > 250L) {
                if (fadeFromScene == null
                        || fadeFromScene.isRecycled()
                        || fadeFromScene.getWidth()
                                != sceneCache.getWidth()
                        || fadeFromScene.getHeight()
                                != sceneCache.getHeight()) {
                    if (fadeFromScene != null
                            && !fadeFromScene.isRecycled()) {
                        fadeFromScene.recycle();
                    }
                    fadeFromScene = Bitmap.createBitmap(
                            sceneCache.getWidth(),
                            sceneCache.getHeight(),
                            Bitmap.Config.ARGB_8888);
                }
                new Canvas(fadeFromScene)
                        .drawBitmap(sceneCache, 0f, 0f, null);
                fadeStartMs =
                        android.os.SystemClock.uptimeMillis();
            }
            bakeScene(w, h);
            sceneCacheKey = key;
            lastBakeMs = nowMs;
        }
        canvasRef = canvas;
        // camera viva: zoom/deslize ate o foco da secao,
        // contido nas bordas da previa (nada vaza); a cena
        // assada cola num desenho so e o elemento animado
        // redesenha por cima no mesmo transform
        canvas.save();
        canvas.clipRect(0, 0, w, h);
        float ty = h / 2f - camZoom * camCenter * h;
        ty = Math.max(h - camZoom * h, Math.min(0f, ty));
        canvas.translate(w / 2f - camZoom * w / 2f, ty);
        canvas.scale(camZoom, camZoom);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        paint.setFilterBitmap(true);
        rect.set(0, 0, w, h);
        float fadeT = fadeFromScene == null ? 1f
                : Math.min(1f, (android.os.SystemClock
                        .uptimeMillis() - fadeStartMs)
                        / (float) Motion.duration(380L));
        if (fadeT < 1f) {
            float e = fadeT * fadeT * (3f - 2f * fadeT);
            canvas.drawBitmap(fadeFromScene, null, rect, paint);
            paint.setAlpha(Math.round(255f * e));
            canvas.drawBitmap(sceneCache, null, rect, paint);
            paint.setAlpha(255);
            postInvalidateOnAnimation();
        } else {
            canvas.drawBitmap(sceneCache, null, rect, paint);
        }
        if (hasAnimated()) {
            int savedSaturation = Appearance.saturationPercent;
            Appearance.saturationPercent = saturationPercent;
            drawMode = 2;
            try {
                drawScreen(w, h, w / 100f, palBg, palSurface,
                        palSurfaceAlt, palAccent, palText,
                        palSub, palRadius);
            } finally {
                drawMode = 0;
                inAnimated = false;
                Appearance.saturationPercent = savedSaturation;
            }
        }
        canvas.restore();
    }

    /** Assa a cena parada (sem o elemento animado) uma vez
     *  por mudanca; resolucao um pouco acima da previa p/
     *  o zoom da camera nao borrar. */
    private void bakeScene(float w, float h) {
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
        int bg;
        int surface;
        int accent;
        int surfaceAlt;
        if (draftBg != -1) {
            // cor personalizada sendo arrastada no dialogo
            bg = draftBg;
            surface = draftSurface;
            accent = draftAccent;
            surfaceAlt = ColorUtil.blend(draftSurface,
                    draftAccent, 0.18f);
        } else if (saturationPercent
                == Appearance.saturationPercent) {
            // sem rascunho: cores reais aplicadas (grading
            // analogo, tetrade e saturacao ja na conta)
            bg = Ui.BG;
            surface = Ui.SURFACE;
            accent = Ui.ACCENT;
            surfaceAlt = Ui.SURFACE_ALT;
        } else {
            // arrastando a saturacao: paleta do rascunho a
            // partir das cores salvas, sem acumular efeito
            int[] pal = VisualTuning.palette(
                    rawBg, rawSurface, rawAccent, saturationPercent);
            bg = pal[0];
            surface = pal[1];
            accent = pal[2];
            surfaceAlt = pal[3];
        }
        // texto adaptativo ao fundo real (foto/estampa/tema),
        // igual ao app; no rascunho de saturacao, pela paleta
        boolean draftColors = draftBg != -1
                || saturationPercent
                        != Appearance.saturationPercent;
        int textColor = !draftColors
                ? UiChrome.adaptiveInk(host, false)
                : ColorUtil.luminance(bg) > 0.55
                        ? 0xFF141414 : 0xFFFFFFFF;
        int subColor = !draftColors
                ? UiChrome.adaptiveInk(host, true)
                : ColorUtil.withAlpha(textColor, 170);
        float radius = Math.max(6f,
                Appearance.radiusFor(Appearance.shape) * unit * 0.7f);

        palBg = bg; palSurface = surface;
        palSurfaceAlt = surfaceAlt; palAccent = accent;
        palText = textColor; palSub = subColor;
        palRadius = radius;
        float scale = focus() == StorePreviewLayout.FOCUS_WHOLE
                ? 1f : 1.25f;
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        // arrasto reassando a cena a cada passo: reutiliza
        // o bitmap do mesmo tamanho em vez de alocar/
        // reciclar por quadro (peso na simulacao)
        Bitmap bmp = sceneCache != null
                && !sceneCache.isRecycled()
                && sceneCache.getWidth() == bw
                && sceneCache.getHeight() == bh
                ? sceneCache
                : Bitmap.createBitmap(bw, bh,
                        Bitmap.Config.ARGB_8888);
        bmp.eraseColor(0);
        Canvas baked = new Canvas(bmp);
        baked.scale(scale, scale);
        canvasRef = baked;
        // Ícones desenhados seguem a saturação do rascunho;
        // pacotes em bitmap e mídia não são filtrados.
        int savedSaturation = Appearance.saturationPercent;
        Appearance.saturationPercent = saturationPercent;
        drawMode = 1;
        try {
            drawScreen(w, h, unit, bg, surface, surfaceAlt,
                    accent, textColor, subColor, radius);
        } finally {
            drawMode = 0;
            inAnimated = false;
            Appearance.saturationPercent = savedSaturation;
        }
        if (sceneCache != null && sceneCache != bmp
                && !sceneCache.isRecycled()) {
            sceneCache.recycle();
        }
        sceneCache = bmp;
    }

    /** Altura total da tela simulada em unidades (100 = largura
     *  de 360dp), somando as secoes com os tamanhos contidos:
     *  a unidade escala p/ tudo caber sem sobrepor. */
    private float totalUnits() {
        float cardWUnits = 43.5f;
        int recentDp = IconFitPolicy.fitDp(
                Design.recentIconDp(recentPercent),
                Math.round(cardWUnits * 3.6f), 10000, 8);
        float recentArea = Math.max(26f, u(recentDp) + 4f);
        int tabDp = IconFitPolicy.fitBesideLabelDp(
                Design.iconDp(true, false, false, tabPercent),
                Math.round(cardWUnits * 3.6f), 10, 64);
        float btnH = Math.max(13f, u(tabDp) + 7f);
        int looseSelDp = IconFitPolicy.fitDp(
                Design.iconDp(true, false, true, tabPercent),
                Math.round(22.5f * 3.6f), 10000, 4);
        float rowH = u(looseSelDp) + 4f;
        int popupRowDp = Math.max(56,
                Design.iconDp(true, false, true, tabPercent) + 24);
        float popupH = 5f * u(popupRowDp);
        // capa/nome 31 + titulo 2,5 + recentes + botoes +
        // soltos + pastas (titulo 7 + faixa 15) + titulo
        // popup 7 + popup + transicao 9 + respiro final
        return 31f + 2.5f + recentArea + 11f + 4f + btnH + 4f
                + rowH + 4f + 7f + 15f + 4f + 7f + popupH
                + 4f + 7f + 13f + 4f + 9f + 5f;
    }


    /** Nivel de desfoque mostrado: rascunho ou aplicado. */
    private int shownBlurLevel() {
        return blurDraft >= 0 ? blurDraft
                : Appearance.backdropBlurLevel;
    }

    private Bitmap tinyBlurBitmap(Bitmap base) {
        long stamp = host.themePhotoStamp;
        if (tinyBlur != null && !tinyBlur.isRecycled()
                && tinyBlurStamp == stamp) {
            return tinyBlur;
        }
        int tw = 28;
        int th = Math.max(28, Math.round(28f
                * base.getHeight()
                / Math.max(1, base.getWidth())));
        Bitmap tiny = Bitmap.createScaledBitmap(
                base, tw, th, true);
        if (tinyBlur != null && tinyBlur != tiny
                && !tinyBlur.isRecycled()) {
            tinyBlur.recycle();
        }
        tinyBlur = tiny;
        tinyBlurStamp = stamp;
        return tiny;
    }

    private void drawBitmapCover(Bitmap bmp, RectF dst,
            int alpha) {
        if (skipDraw()) return;
        if (bmp == null || bmp.isRecycled()) return;
        float scale = Math.max(dst.width() / bmp.getWidth(),
                dst.height() / bmp.getHeight());
        float dw = bmp.getWidth() * scale;
        float dh = bmp.getHeight() * scale;
        RectF out = new RectF(dst.centerX() - dw / 2f,
                dst.centerY() - dh / 2f,
                dst.centerX() + dw / 2f,
                dst.centerY() + dh / 2f);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(alpha);
        paint.setFilterBitmap(true);
        canvasRef.drawBitmap(bmp, null, out, paint);
        paint.setAlpha(255);
    }

    /**
     * Fundo da tela simulada igual ao app: imagem escolhida
     * (nitida -> desfocada pelo nivel, rascunho em tempo
     * real), estampa do tema ou cor do tema. Veu leve por
     * cima, como na tela real, p/ texto continuar legivel.
     */
    private void drawBackground(float x, float w, float h,
            float radius, int bg) {
        if (drawMode == 2) return;
        RectF screen = new RectF(x, 0, x + w, h);
        canvasRef.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(screen, radius, radius,
                android.graphics.Path.Direction.CW);
        canvasRef.clipPath(clip);
        fill(x, 0, w, h, radius, bg);
        Bitmap base = host.themePhotoActive
                ? host.themePhotoBase : null;
        if (base != null && !base.isRecycled()) {
            drawBitmapCover(base, screen, 255);
            int alpha = StorePreviewLayout.blurOverlayAlpha(
                    shownBlurLevel());
            if (alpha > 0) {
                // miniatura ampliada = desfoque sem custo por
                // quadro; alfa segue a barra na hora
                drawBitmapCover(tinyBlurBitmap(base), screen,
                        alpha);
            }
            fill(x, 0, w, h, radius,
                    ColorUtil.withAlpha(bg, 110));
        } else if (Appearance.backdrop
                != Appearance.BACKDROP_CURRENT) {
            // estampa real do tema, com o nivel de desfoque
            // do rascunho aplicado so neste desenho
            int savedLevel = Appearance.backdropBlurLevel;
            int savedBlur = Appearance.backdropBlur;
            try {
                Appearance.backdropBlurLevel = shownBlurLevel();
                Appearance.backdropBlur =
                        shownBlurLevel() > 0 ? 1 : 0;
                ThemeBackdrop backdrop = new ThemeBackdrop();
                backdrop.setBounds(Math.round(x), 0,
                        Math.round(x + w), Math.round(h));
                backdrop.draw(canvasRef);
            } finally {
                Appearance.backdropBlurLevel = savedLevel;
                Appearance.backdropBlur = savedBlur;
            }
        }
        canvasRef.restore();
    }

    private static String transitionName(int transition) {
        switch (transition) {
            case 1: return "Fade";
            case 2: return "Deslize";
            case 3: return "Zoom";
            case 4: return "Sem animação";
            case 5: return "Subir suave";
            case 6: return "Deslize vertical";
            case 7: return "Expandir do centro";
            case 8: return "Esmaecer cruzado";
            case 9: return "Deslize diagonal";
            case 10: return "Virar página";
            case 11: return "Assentar suave";
            case 12: return "Íris";
            default: return "Atual (deslize + fade)";
        }
    }

    private void drawScreen(float w, float h, float unit, int bg,
            int surface, int surfaceAlt, int accent, int textColor,
            int subColor, float radius) {
        // Fundo da tela simulada (interface: satura junto).
        // escala p/ caber: total de unidades da tela simulada
        // (capa+recentes+botoes+soltos+popup) manda na unidade;
        // largura simulada centrada, sem vazar das bordas
        float totalUnits = totalUnits();
        unit = Math.min(w / 100f, h / totalUnits);
        unitPx = unit;
        originX = (w - 100f * unit) / 2f;
        drawBackground(originX, 100f * unit, h, radius, bg);
        // nada vaza da tela simulada (nome/foco longos incl.)
        canvasRef.save();
        canvasRef.clipRect(originX, 0, originX + 100f * unit, h);
        float pad = originX + 5 * unit;
        boolean hasBg = (host.themePhotoActive
                && host.themePhotoBase != null)
                || Appearance.backdrop
                        != Appearance.BACKDROP_CURRENT;
        int cardColor = hasBg
                ? ColorUtil.withAlpha(surface, 218) : surface;
        // painel mais alto que a simulacao: respiro extra
        // distribuido entre as secoes (tela de celular
        // preenchida, sem esticar desenho nem sobrepor)
        float gap = Math.max(0f,
                (h - totalUnits * unit) / 6f);

        // Capa fiel (mídia não satura) ou faixa do tema.
        float coverH = 15 * unit;
        Bitmap cover = drawMode == 2 ? null
                : ThemeStore.previewCover(host);
        if (cover != null && !cover.isRecycled()) {
            canvasRef.save();
            rect.set(pad, 5 * unit, originX + 95 * unit, 5 * unit + coverH);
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
            fill(pad, 5 * unit, 90 * unit, coverH, radius, surfaceAlt);
        }
        // Foto/inicial sobre a capa, nome e foco.
        Bitmap photo = drawMode == 2 ? null
                : ThemeStore.previewPhoto(host);
        float avatar = 11 * unit;
        float avatarX = pad + 2 * unit;
        float avatarY = 5 * unit + coverH - avatar * 0.55f;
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
            if (drawMode != 2) canvasRef.drawCircle(
                    avatarX + avatar / 2f,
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
        if (Appearance.splashClock == 1) {
            String clock = new java.text.SimpleDateFormat(
                    "HH:mm", new java.util.Locale("pt", "BR"))
                    .format(new java.util.Date());
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtil.withAlpha(textColor, 150));
            paint.setTextSize(10f * unit);
            paint.setFakeBoldText(false);
            paint.setTypeface(Appearance.typeface(false));
            paint.setTextAlign(Paint.Align.RIGHT);
            canvasRef.drawText(clock, originX + 95 * unit,
                    5 * unit + 10 * unit, paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }
        float nameX = avatarX + avatar + 3 * unit;
        text(host.store.profileName.isEmpty()
                        ? "VICTOR CRIA" : host.store.profileName,
                nameX, 5 * unit + coverH + 2.5f * unit,
                4.6f * unit, textColor, true);
        if (!host.store.profileFocus.isEmpty()) {
            text(host.store.profileFocus, nameX,
                    5 * unit + coverH + 7 * unit, 3.4f * unit,
                    subColor, false);
        }

        float y = 5 * unit + coverH + 11 * unit + gap;
        text("Últimos acessos", pad, y, 4.2f * unit, textColor, true);
        y += 2.5f * unit;

        // Cartoes de ultimos acessos: icone contido no cartao
        // (mesma regra do app real), nome embaixo.
        float cardW = (90 * unit - 3 * unit) / 2f;
        int recentDp = IconFitPolicy.fitDp(
                Design.recentIconDp(recentPercent),
                Math.round(cardW / unit * 3.6f), 10000, 8);
        float recentArea = Math.max(26 * unit,
                (u(recentDp) + 4) * unit);
        float cardH = recentArea + 11 * unit;
        int[] recentGlyphs = {AppIcons.THEME, AppIcons.BOARD};
        String[] recentNames = {"Loja de temas", "Prancheta"};
        for (int i = 0; i < 2; i++) {
            float x = pad + i * (cardW + 3 * unit);
            fill(x, y, cardW, cardH, radius, cardColor);
            icon(recentGlyphs[i], x + cardW / 2f,
                    y + recentArea / 2f, recentDp);
            text(recentNames[i], x + 3 * unit,
                    y + recentArea + 5 * unit,
                    3.8f * unit, textColor, true);
            text("Aba", x + 3 * unit,
                    y + recentArea + 9.5f * unit,
                    3.2f * unit, subColor, false);
        }
        y += cardH + 4 * unit + gap;

        // Botoes de acao das abas/menus: icone limitado p/
        // sobrar o rotulo, altura pela celula (sem caixa nova:
        // so o tom da superficie, igual ao app).
        int tabDp = IconFitPolicy.fitBesideLabelDp(
                Design.iconDp(true, false, false, tabPercent),
                Math.round(cardW / unit * 3.6f), 10, 64);
        float btnH = Math.max(13 * unit, (u(tabDp) + 7) * unit);
        String[] btnNames = {"Pastas", "Livros"};
        int[] btnGlyphs = {AppIcons.FOLDER, AppIcons.BOOK};
        for (int i = 0; i < 2; i++) {
            float x = pad + i * (cardW + 3 * unit);
            fill(x, y, cardW, btnH, radius, cardColor);
            icon(btnGlyphs[i], x + 4 * unit + u(tabDp) * unit / 2f,
                    y + btnH / 2f, tabDp);
            text(btnNames[i],
                    x + 5 * unit + u(tabDp) * unit,
                    y + btnH / 2f + 1.4f * unit,
                    3.8f * unit, textColor, false);
        }
        y += btnH + 4 * unit + gap;

        // Icones soltos das abas/menus, selecionado maior:
        // cada um contido no seu passo da fileira.
        float step = 90 * unit / 4f;
        int stepDp = Math.round(step / unit * 3.6f);
        int looseDp = IconFitPolicy.fitDp(
                Design.iconDp(true, false, false, tabPercent),
                stepDp, 10000, 4);
        int looseSelDp = IconFitPolicy.fitDp(
                Design.iconDp(true, false, true, tabPercent),
                stepDp, 10000, 4);
        float rowH = (u(looseSelDp) + 4) * unit;
        int[] glyphs = {AppIcons.IMAGE, AppIcons.PALETTE,
                AppIcons.PLAY, AppIcons.SEARCH};
        int iconSel = focus() == StorePreviewLayout.FOCUS_ICONS
                ? StorePreviewLayout.demoIndex(phase,
                        glyphs.length)
                : 1;
        boolean rowAnimated = focus()
                == StorePreviewLayout.FOCUS_ICONS;
        if (!(drawMode == 1 && rowAnimated)) {
            inAnimated = rowAnimated;
            for (int i = 0; i < glyphs.length; i++) {
            int dp = i == iconSel ? looseSelDp : looseDp;
            icon(glyphs[i], pad + step * i + step / 2f,
                    y + rowH / 2f, dp);
            }
            inAnimated = false;
        }
        y += rowH + 4 * unit + gap;


        // Pastas no estilo escolhido: panoramica larga com
        // fotos em faixa, quadrada, redonda ou atual — capa
        // real fatiada, sem moldura em volta.
        text("Pastas", pad, y + 4 * unit,
                4.2f * unit, textColor, true);
        y += 7 * unit;
        float folderH = 15 * unit;
        float folderRadius = Math.max(2f,
                Appearance.folderRadiusDp() * unit * 0.7f);
        if (Appearance.folder == Appearance.FOLDER_PANORAMA) {
            RectF pano = new RectF(pad, y,
                    originX + 95 * unit, y + folderH);
            canvasRef.save();
            android.graphics.Path panoClip =
                    new android.graphics.Path();
            panoClip.addRoundRect(pano, folderRadius,
                    folderRadius, android.graphics.Path.Direction.CW);
            canvasRef.clipPath(panoClip);
            if (cover != null && !cover.isRecycled()) {
                for (int i = 0; i < 3; i++) {
                    float sliceW = pano.width() / 3f;
                    RectF slice = new RectF(
                            pano.left + i * sliceW, pano.top,
                            pano.left + (i + 1) * sliceW,
                            pano.bottom);
                    drawBitmapCover(cover, slice,
                            255 - i * 28);
                }
            } else {
                fill(pano.left, pano.top, pano.width(),
                        pano.height(), folderRadius, surfaceAlt);
            }
            canvasRef.restore();
        } else {
            for (int i = 0; i < 2; i++) {
                float fx = pad + i * (cardW + 3 * unit);
                float fw = Appearance.folder
                        == Appearance.FOLDER_ROUND
                        ? folderH : cardW;
                RectF tile = new RectF(fx, y, fx + fw,
                        y + folderH);
                canvasRef.save();
                android.graphics.Path tileClip =
                        new android.graphics.Path();
                tileClip.addRoundRect(tile, folderRadius,
                        folderRadius,
                        android.graphics.Path.Direction.CW);
                canvasRef.clipPath(tileClip);
                if (cover != null && !cover.isRecycled()) {
                    drawBitmapCover(cover, tile, 255);
                } else {
                    fill(tile.left, tile.top, tile.width(),
                            tile.height(), folderRadius,
                            surfaceAlt);
                }
                canvasRef.restore();
                icon(AppIcons.FOLDER, fx + fw / 2f,
                        y + folderH / 2f, 30);
            }
        }
        y += folderH + 4 * unit + gap;

        // Popup de submenus como no real, sem cascata de
        // abas: cartao a direita no estilo escolhido na loja
        // (atual mesclado ou vidro fosco translucido com fio
        // de luz), linhas de submenu e casinha no fim.
        text("Menu popup · " + MenuChromePolicy
                        .popupStyleName(Appearance.popupStyle),
                pad, y + 4 * unit, 4.2f * unit, textColor, true);
        y += 7 * unit;
        int popupDp = MenuNavigation.submenuWidthDp(360);
        float popupW = u(popupDp) * unit;
        float popupX = originX + 100 * unit - 5 * unit - popupW;
        int[] glyphs2 = {AppIcons.SEARCH, AppIcons.PLUS,
                AppIcons.IMAGE, AppIcons.NOTE, AppIcons.BOARD};
        String[] subNames = {"Buscar", "Adicionar", "Todas",
                "Notas", "Tela cheia"};
        int popupRowDp = Math.max(56,
                Design.iconDp(true, false, true, tabPercent) + 24);
        float rowPx = u(popupRowDp) * unit;
        float popupH = rowPx * subNames.length;
        boolean glass = MenuChromePolicy.glassPopup(
                Appearance.popupStyle);
        // popup abrindo como no app quando e o foco
        boolean popupAnimated = focus()
                == StorePreviewLayout.FOCUS_POPUP;
        float popT = popupAnimated
                ? StorePreviewLayout.demoT(phase, 1) : 1f;
        float cy = y + popupH;
        if (!(drawMode == 1 && popupAnimated)) {
        inAnimated = popupAnimated;
        canvasRef.save();
        float popScale = 0.82f + 0.18f * popT;
        canvasRef.scale(popScale, popScale,
                popupX + popupW, y);
        fill(popupX, y, popupW, popupH, radius,
                glass ? ColorUtil.withAlpha(surface, 150)
                        : cardColor);
        if (glass) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, unit * 0.35f));
            paint.setColor(ColorUtil.withAlpha(
                    ColorUtil.blend(0xFFFFFFFF, accent, 0.18f),
                    158));
            rect.set(popupX, y, popupX + popupW, y + popupH);
            canvasRef.drawRoundRect(rect, radius, radius, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        cy = y;
        for (int i = 0; i < subNames.length; i++) {
            int subDp = IconFitPolicy.fitBesideLabelDp(
                    Design.iconDp(true, false, i == 0, tabPercent),
                    popupDp - MenuNavigation.POPUP_PAD_DP, 10, 64);
            float subX = popupX + 3 * unit;
            icon(glyphs2[i], subX + u(subDp) * unit / 2f,
                    cy + rowPx / 2f, subDp);
            text(subNames[i], subX + u(subDp) * unit + 2 * unit,
                    cy + rowPx / 2f + 1.4f * unit,
                    3.8f * unit, i == 0 ? accent : textColor,
                    i == 0);
            cy += rowPx;
        }
        // casinha no canto inferior direito do popup, contida
        int navDp = Design.navIconDp(false, navPercent);
        icon(AppIcons.HOME,
                popupX + popupW - u(navDp) * unit / 2f - 2 * unit,
                cy - u(navDp) * unit / 2f, navDp);
        canvasRef.restore();
        inAnimated = false;
        }
        y = cy + 4 * unit + gap;

        // Estilo do menu: VICTOR 001 mostra o rodape
        // ondulado (gradiente real, bolha da
        // selecionada); atual mostra a tela total com ☰.
        text("Menu · " + MenuChromePolicy
                        .menuStyleName(Appearance.menuStyle),
                pad, y + 4 * unit, 4.2f * unit, textColor, true);
        y += 7 * unit;
        if (MenuChromePolicy.waveFooter(Appearance.menuStyle)) {
            float barY = y;
            float barH = 13 * unit;
            // mesmo corpo do rodape real: fundo/superficie/
            // acento da mescla analoga, sem branco+acento
            int body = AnalogousGrading.footerBody(bg, surface,
                    accent);
            // gradiente real continuo (antes 4 faixas duras
            // empilhadas), alfa zero na borda de cima igual
            // ao rodape de verdade
            if (drawMode != 2) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new android.graphics
                        .LinearGradient(0, barY, 0, barY + barH,
                        new int[]{
                            ColorUtil.withAlpha(body,
                                MenuChromePolicy
                                    .footerGradientAlpha(0f)),
                            ColorUtil.withAlpha(body,
                                MenuChromePolicy
                                    .footerGradientAlpha(0.5f)),
                            ColorUtil.withAlpha(body,
                                MenuChromePolicy
                                    .footerGradientAlpha(1f))},
                        new float[]{0f, 0.5f, 1f},
                        android.graphics.Shader.TileMode.CLAMP));
                rect.set(pad, barY, pad + 90 * unit,
                        barY + barH);
                canvasRef.drawRect(rect, paint);
                paint.setShader(null);
            }
            // sem linhas acima dos icones, igual ao rodape real
            paint.setStyle(Paint.Style.FILL);
            // casinha no inicio do rodape, como no real
            int[] waveGlyphs = {AppIcons.IMAGE, AppIcons.FOLDER,
                    AppIcons.BOOK, AppIcons.BOARD,
                    AppIcons.PALETTE};
            float stepW = 90 * unit / waveGlyphs.length;
            // previa contida igual ao rodape real: bolha
            // cresce com o ajuste ate o teto e o icone e
            // proporcional dentro dela, sem vazar da faixa
            int selReq = Design.navIconDp(true, navPercent);
            int bubble = MenuChromePolicy.waveBubbleDp(selReq);
            float bubbleMini = (6.5f + (bubble - 56) / 32f
                    * 3.1f) * unit;
            // bolha desliza trocando de aba como no rodape
            // real quando o menu e o foco da previa
            boolean menuFocus = focus()
                    == StorePreviewLayout.FOCUS_MENU
                    || focus() == StorePreviewLayout.FOCUS_ICONS;
            int waveSel = menuFocus
                    ? StorePreviewLayout.demoIndex(phase,
                            waveGlyphs.length)
                    : 1;
            int wavePrev = (waveSel + waveGlyphs.length - 1)
                    % waveGlyphs.length;
            float waveT = menuFocus
                    ? StorePreviewLayout.demoT(phase,
                            waveGlyphs.length)
                    : 1f;
            float bubbleCx = pad + stepW * (wavePrev
                    + (waveSel - wavePrev == 1
                            || wavePrev == waveGlyphs.length - 1
                                    && waveSel == 0
                            ? waveT : 0f)) + stepW / 2f;
            if (wavePrev == waveGlyphs.length - 1
                    && waveSel == 0) {
                bubbleCx = pad + stepW * (wavePrev
                        - wavePrev * waveT) + stepW / 2f;
            }
            // sem borda/circulo atras da selecionada: o
            // proprio icone cresce ate o tamanho de
            // selecao, como no rodape real
            if (!(drawMode == 1 && menuFocus)) {
            inAnimated = menuFocus;
            for (int i = 0; i < waveGlyphs.length; i++) {
                float cx = pad + stepW * i + stepW / 2f;
                float lift = i == waveSel ? waveT
                        : i == wavePrev ? 1f - waveT : 0f;
                float waveCy = barY + barH - 4.6f * unit
                        - 2.6f * unit * lift;
                int normalShown = MenuChromePolicy.waveIconDp(
                        false, Design.navIconDp(false,
                                navPercent), selReq);
                int selShown = MenuChromePolicy.waveIconDp(
                        true, selReq, selReq);
                float shown = normalShown
                        + (selShown - normalShown)
                        * MenuChromePolicy.bubbleLift(lift);
                icon(waveGlyphs[i], cx, waveCy,
                        bubbleMini / unit * 3.6f
                                * shown / bubble);
            }
            inAnimated = false;
            }
            y += barH + 4 * unit + gap;
        } else {
            icon(AppIcons.MENU, originX + 92 * unit,
                    y + 5 * unit, 30);
            text("Tela total, popup de submenus", pad,
                    y + 6 * unit, 3.8f * unit, subColor, false);
            y += 13 * unit + 4 * unit + gap;
        }

        // Transicao escolhida: nome + pose de entrada da
        // regra real (deslocamento/escala/alfa) num mini
        // cartao — trocar na loja reflete aqui na hora.
        text("Transição · "
                        + transitionName(Appearance.transition),
                pad, y + 4 * unit, 3.8f * unit, textColor, true);
        float[] pose = Motion.pose(Appearance.transition, 1,
                false, false);
        // transicao acontecendo em laco: da pose de entrada
        // ate assentada, na curva escolhida, como no app
        float transT = focus()
                == StorePreviewLayout.FOCUS_TRANSITION
                ? StorePreviewLayout.demoT(phase, 1) : 1f;
        float remain = 1f - transT;
        float miniW = 26 * unit;
        float miniH = 7 * unit;
        float miniX = originX + 95 * unit - miniW
                + pose[Motion.POSE_TX_DP] * unit * 0.35f
                        * remain;
        float miniY = y + 5 * unit
                + pose[Motion.POSE_TY_DP] * unit * 0.2f
                        * remain;
        pose[Motion.POSE_SCALE] = 1f
                - (1f - pose[Motion.POSE_SCALE]) * remain;
        pose[Motion.POSE_ALPHA] = 1f
                - (1f - pose[Motion.POSE_ALPHA]) * remain;
        boolean transAnimated = focus()
                == StorePreviewLayout.FOCUS_TRANSITION;
        if (!(drawMode == 1 && transAnimated)) {
        inAnimated = transAnimated;
        canvasRef.save();
        canvasRef.scale(pose[Motion.POSE_SCALE],
                pose[Motion.POSE_SCALE],
                miniX + miniW / 2f, miniY + miniH / 2f);
        fill(miniX, miniY, miniW, miniH, radius,
                ColorUtil.withAlpha(accent,
                        Math.round(255f
                                * pose[Motion.POSE_ALPHA])));
        canvasRef.restore();
        inAnimated = false;
        }
        canvasRef.restore();
    }
}
