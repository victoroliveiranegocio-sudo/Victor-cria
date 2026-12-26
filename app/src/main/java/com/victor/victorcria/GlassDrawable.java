package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Vidro de verdade (glassmorphism das referências do Victor):
 *  superfície fosca translúcida na escala monocromática da
 *  escolha ativa, brilho superior sutil, glow na medida por
 *  baixo e sombra difusa. O TILE não tem listra de borda
 *  (pedido dele, 3.48.4): no branco frio, sombra difusa
 *  suave embaixo + brilho branco quente por baixo do tile;
 *  nas outras escolhas, sombra/glow na colorimetria ativa,
 *  também sem contorno riscado. Cartão/folha mantêm a
 *  borda fina da escala. Um desenho só p/ tile de ícone, cartão,
 *  janela suspensa e fundo de tela (escala da escolha ativa
 *  com glow medido topo/base, sem mesclar fontes).
 *  Assado em bitmap com cache: rolar não redesenha gradiente. */
final class GlassDrawable extends Drawable {
    static final int TILE = 0;   // tile elegante do ícone
    static final int CARD = 1;   // cartão/popup de vidro
    static final int SHEET = 2;  // folha: cantos de cima generosos
    static final int SCREEN = 3; // fundo: glow topo/base, centro calmo
    static final int PURE_SHEET = 4; // caixa de menus: pura, sem sombreado por baixo
    static final int PURE_TILE = 5;  // tile da caixa: puro, sem sombra/glow por baixo
    static final int BUTTON_GLASS_LIGHT = 6; // botão vidro claro (bolha, ref-06)
    static final int BUTTON_NEON = 7;        // botão neon escuro (ref-07)
    static final int BUTTON_PASTEL = 8;      // gelatina pastel tema claro (ref-09)

    private final int mode;
    private final float radiusPx;
    private final int base;
    private final int alphaScale;
    private final boolean selected;
    /** Cor do ícone p/ glow do botão (0 = acento da fonte). */
    private final int glowColor;
    private int alpha = 255;
    private final Paint blit = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private static final java.util.LinkedHashMap<Long,
            android.graphics.Bitmap> CACHE =
            new java.util.LinkedHashMap<Long,
                    android.graphics.Bitmap>(32, 0.75f, true);
    // teto em BYTES alem da contagem: 64 placas de 512x512
    // seriam 64 MB teoricos (CacheLimits.GLASS_BYTES)
    private static long cacheBytes = 0;

    /** Pressao de memoria: solta as placas de vidro assadas. */
    static void trimCache() {
        synchronized (CACHE) {
            CACHE.clear();
            cacheBytes = 0;
        }
    }

    private static void putCache(long key,
                                 android.graphics.Bitmap bmp) {
        synchronized (CACHE) {
            android.graphics.Bitmap old = CACHE.put(key, bmp);
            cacheBytes += Math.max(0, bmp.getByteCount())
                    - (old == null ? 0
                            : Math.max(0, old.getByteCount()));
            java.util.Iterator<java.util.Map.Entry<Long,
                    android.graphics.Bitmap>> it =
                    CACHE.entrySet().iterator();
            while ((cacheBytes > CacheLimits.GLASS_BYTES
                    || CACHE.size() > 64)
                    && CACHE.size() > 1 && it.hasNext()) {
                java.util.Map.Entry<Long,
                        android.graphics.Bitmap> e = it.next();
                if (e.getKey() == key) continue;
                cacheBytes -= Math.max(0,
                        e.getValue().getByteCount());
                it.remove(); // so solta a referencia
            }
        }
    }

    GlassDrawable(int mode, float radiusPx, int base, int alphaScale,
                  boolean selected) {
        this(mode, radiusPx, base, alphaScale, selected, 0);
    }

    GlassDrawable(int mode, float radiusPx, int base, int alphaScale,
                  boolean selected, int glowColor) {
        this.mode = mode;
        this.radiusPx = radiusPx;
        this.base = base;
        this.alphaScale = Math.max(0, Math.min(255, alphaScale));
        this.selected = selected;
        this.glowColor = glowColor;
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;
        int bakeW = bakeDim(b.width());
        int bakeH = bakeDim(b.height());
        long key = bakeW * 1000003L + bakeH;
        key = key * 31L + mode;
        key = key * 1000003L + base;
        key = key * 31L + alphaScale;
        key = key * 31L + (selected ? 1 : 0);
        key = key * 1000003L + glowColor;
        key = key * 31L + Ui.GLOW_A;
        key = key * 31L + Ui.GLOW_B;
        key = key * 31L + Ui.BG;
        key = key * 31L + Ui.BORDER;
        key = key * 31L + Ui.ACCENT;
        key = key * 31L + Ui.GRADIENT_B;
        key = key * 31L + (Ui.LIGHT ? 1 : 0);
        key = key * 31L + Math.round(radiusPx * bakeW
                / Math.max(1, b.width()));
        android.graphics.Bitmap bmp;
        synchronized (CACHE) { bmp = CACHE.get(key); }
        if (bmp == null || bmp.isRecycled()) {
            bmp = android.graphics.Bitmap.createBitmap(bakeW, bakeH,
                    android.graphics.Bitmap.Config.ARGB_8888);
            drawContent(new Canvas(bmp), bakeW, bakeH,
                    radiusPx * bakeW / Math.max(1, b.width()));
            putCache(key, bmp);
        }
        blit.setAlpha(alpha);
        canvas.drawBitmap(bmp, null, b, blit);
    }

    static int bakeDim(int dim) {
        int capped = Math.min(dim, 512);
        return Math.max(32, ((capped + 31) / 32) * 32);
    }

    /** Respiro em volta da forma (sombra/glow internos). */
    private float insetFor(float w, float h) {
        switch (mode) {
            case PURE_SHEET:
            case PURE_TILE:
            case SCREEN:
                return 0f;
            case TILE:
            case BUTTON_GLASS_LIGHT:
            case BUTTON_NEON:
            case BUTTON_PASTEL:
                return Math.max(2f, Math.min(w, h) * 0.045f);
            case SHEET:
                return Math.max(3f, Math.min(w, h) * 0.035f);
            default:
                return Math.max(1f, w * 0.012f);
        }
    }

    /** Contorno = forma arredondada do botão/cartão, nunca o
     *  retângulo da célula: sem isto, qualquer elevação
     *  projetava sombra quadrada fora do botão (a forma
     *  quadrada que o Victor mandou remover, 2026-12-26). */
    @Override public void getOutline(android.graphics.Outline outline) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) {
            outline.setEmpty();
            return;
        }
        float inset = insetFor(b.width(), b.height());
        float r = Math.min(radiusPx,
                Math.min(b.width(), b.height()) / 2f);
        outline.setRoundRect(
                b.left + Math.round(inset),
                b.top + Math.round(inset),
                b.right - Math.round(inset),
                b.bottom - Math.round(inset), r);
        outline.setAlpha(1f);
    }

    private Path shapePath(float w, float h, float r, float inset) {
        RectF rect = new RectF(inset, inset, w - inset, h - inset);
        Path path = new Path();
        if (mode == SHEET) {
            // painel suspenso: cantos generosos em volta
            // inteira, flutuando sobre a tela viva
            float rr = Math.min(r, Math.min(w, h) / 2f);
            path.addRoundRect(rect, rr, rr, Path.Direction.CW);
        } else if (mode == SCREEN) {
            path.addRect(rect, Path.Direction.CW);
        } else {
            float rr = Math.min(r, Math.min(w, h) / 2f);
            path.addRoundRect(rect, rr, rr, Path.Direction.CW);
        }
        return path;
    }

    /** Mesclagem homogênea dos tons (pedido do Victor
     *  2026-12-26, print do Perfil): rampa vertical em
     *  muitos degraus com curva suave (smoothstep) entre
     *  duas cores/alfa — sem faixa horizontal de corte no
     *  meio do botão, sem variação lateral. Vale p/ corpo,
     *  glow da base e brilho do topo, em todo o app. */
    private static LinearGradient smoothVertical(float h,
            int topColor, int bottomColor) {
        int steps = 9;
        int[] colors = new int[steps];
        float[] pos = new float[steps];
        for (int i = 0; i < steps; i++) {
            float t = i / (float) (steps - 1);
            float eased = t * t * (3f - 2f * t);
            pos[i] = t;
            // alfa também interpola (blend comum o descarta)
            int a = Math.round(android.graphics.Color
                    .alpha(topColor) * (1f - eased)
                    + android.graphics.Color.alpha(bottomColor)
                    * eased);
            colors[i] = ColorUtil.withAlpha(
                    ColorUtil.blend(topColor, bottomColor, eased),
                    a);
        }
        return new LinearGradient(0, 0, 0, h, colors, pos,
                Shader.TileMode.CLAMP);
    }

    private void drawContent(Canvas canvas, int w, int h, float r) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (mode == SCREEN) {
            // base da escolha ativa + glow na medida: no
            // claro, sopro pastel diluído (essência dos
            // exemplos); no escuro, brilho contido
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtil.withAlpha(Ui.BG, alphaScale));
            canvas.drawRect(0, 0, w, h, paint);
            float glowAlpha = Ui.LIGHT ? 0.55f : 0.30f;
            paint.setShader(new RadialGradient(w * 0.18f, -h * 0.08f,
                    Math.max(w, h) * 0.75f,
                    new int[]{ColorUtil.withAlpha(Ui.GLOW_A,
                                    Math.round(120 * glowAlpha)),
                            ColorUtil.withAlpha(Ui.GLOW_A, 0)},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(new RadialGradient(w * 0.85f, h * 1.05f,
                    Math.max(w, h) * 0.80f,
                    new int[]{ColorUtil.withAlpha(Ui.GLOW_B,
                                    Math.round(120 * glowAlpha)),
                            ColorUtil.withAlpha(Ui.GLOW_B, 0)},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            return;
        }
        if (mode == BUTTON_GLASS_LIGHT || mode == BUTTON_NEON
                || mode == BUTTON_PASTEL) {
            drawButtonStyle(canvas, w, h, r);
            return;
        }
        // tile reserva respiro em volta p/ sombra difusa e
        // glow vazarem por baixo sem corte na borda do bake
        boolean pure = mode == PURE_SHEET || mode == PURE_TILE;
        float inset = insetFor(w, h);
        Path shape = shapePath(w, h, r, inset);
        paint.setStyle(Paint.Style.FILL);
        if (pure) {
            // caixa pura (pedido do Victor 2026-12-26):
            // nenhum sombreado, sombra ou glow por baixo
        } else if (mode == TILE) {
            // NENHUMA forma quadrada fora do botão (pedido do
            // Victor 2026-12-26): o glow antigo era um retângulo
            // tingido pintado sem recorte, sobrando nos cantos
            // fora da forma arredondada. Glow só DENTRO da forma
            // (recortado abaixo); fora, só a sombra difusa que
            // acompanha o contorno arredondado.
            // sombra difusa embaixo: camadas que expandem e
            // esmaecem (sem borda dura); no claro, cinza-azulado
            // suave da escala fria, nunca preto chapado
            int shadowColor = Ui.LIGHT ? 0xFF54657A : 0xFF000000;
            int layers = 5;
            for (int i = layers; i >= 1; i--) {
                float grow = inset * i / layers;
                // dy nunca passa do respiro: sombra cortada na
                // borda do bake viraria linha reta embaixo
                float dy = Math.min(inset * 0.85f,
                        Math.max(1.5f, h * 0.018f) * i / layers
                                + h * 0.012f);
                int a = Ui.LIGHT
                        ? Math.round(30f * (layers - i + 1) / layers)
                        : Math.round(88f * (layers - i + 1) / layers);
                paint.setColor(ColorUtil.withAlpha(shadowColor, a));
                canvas.save();
                canvas.translate(0, dy);
                canvas.drawPath(shapePath(w, h, r + grow,
                        Math.max(0f, inset - grow)), paint);
                canvas.restore();
            }
        } else {
            // sombra macia por baixo (cartão flutuante),
            // acompanhando a forma e sem passar do respiro
            // (cortada na borda viraria linha reta)
            paint.setColor(ColorUtil.withAlpha(0xFF000000,
                    Ui.LIGHT ? 36 : 90));
            canvas.save();
            canvas.translate(0, Math.min(inset * 0.85f,
                    Math.max(2f, h * 0.025f)));
            canvas.drawPath(shape, paint);
            canvas.restore();
        }
        // corpo de vidro fosco: variações monocromáticas da
        // própria base (mais aberto em cima, menos embaixo),
        // sem tinta do gradiente no corpo do cartão/botão
        int top = ColorUtil.blend(base, 0xFFFFFFFF,
                Ui.LIGHT ? 0.35f : 0.10f);
        int bottom = ColorUtil.blend(base, 0xFF000000,
                Ui.LIGHT ? 0.06f : 0.22f);
        if (selected) {
            top = ColorUtil.blend(top, Ui.ACCENT, 0.28f);
            bottom = ColorUtil.blend(bottom, Ui.ACCENT, 0.18f);
        }
        int bodyAlpha = mode == TILE || mode == PURE_TILE
                ? Math.min(alphaScale, Ui.LIGHT ? 205 : 190)
                : alphaScale;
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(top, bodyAlpha),
                ColorUtil.withAlpha(bottom, bodyAlpha)));
        canvas.drawPath(shape, paint);
        paint.setShader(null);
        if (pure) {
            // sem glow nem brilho vazando: superfície pura
            if (mode == PURE_TILE) return;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, w / 360f));
            paint.setColor(ColorUtil.withAlpha(Ui.BORDER,
                    Design.glassBorderAlpha(Ui.LIGHT)));
            canvas.drawPath(shape, paint);
            return;
        }
        // glow dentro da forma, recortado nela (tile/ícone):
        // branco quente no claro, tons do gradiente nas
        // outras escolhas — nunca retângulo fora do botão
        int glowInside = Ui.LIGHT ? 0xFFFFEFD8 : Ui.GRADIENT_B;
        canvas.save();
        canvas.clipPath(shape);
        // glow da base em rampa vertical homogênea pela
        // altura toda (o radial dimensionado pela largura
        // inundava botão largo e encontrava o brilho do
        // topo numa faixa reta no meio)
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(glowInside, 0),
                ColorUtil.withAlpha(glowInside,
                        selected ? 64 : 36)));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        // brilho superior sutil descendo suave pela altura
        // toda, sem terminar em faixa no meio do botão
        int shineA = mode == SHEET
                ? (Ui.LIGHT ? 55 : 34)
                : (Ui.LIGHT ? 72 : 42);
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(0xFFFFFFFF, shineA),
                ColorUtil.withAlpha(0xFFFFFFFF, 0)));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        canvas.restore();
        if (mode == TILE || mode == PURE_TILE) return; // tile sem listra
        // borda fina de vidro da escala da base (1dp no bake);
        // selecionado usa o acento do gradiente, contido
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, w / 360f));
        int border = selected ? Ui.ACCENT : Ui.BORDER;
        paint.setColor(ColorUtil.withAlpha(border,
                Design.glassBorderAlpha(Ui.LIGHT)
                        + (selected ? 60 : 0)));
        canvas.drawPath(shape, paint);
    }

    /** Botão das referências do Victor (ref-06/ref-07): ícone
     *  direto no botão, sem tile. Vidro claro = bolha
     *  transparente com brilho no topo e glow suave da cor do
     *  ícone por baixo; neon escuro = vidro escuro com o
     *  brilho da cor vazando pela base. O glow mora DENTRO do
     *  botão (não é sombreado sob a caixa de menus, que segue
     *  pura). A tinta do corpo conversa com a fonte ativa por
     *  uma pitada da superfície dela, sem mesclar fontes. */
    private void drawButtonStyle(Canvas canvas, int w, int h, float r) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean pastel = mode == BUTTON_PASTEL;
        boolean light = mode == BUTTON_GLASS_LIGHT || pastel;
        // transparência do botão (gráfico da loja): escala
        // todos os alfas do corpo/glow/brilho/borda
        float alphaF = alphaScale / 255f;
        int glow = glowColor != 0 ? glowColor : Ui.ACCENT;
        float inset = insetFor(w, h);
        Path shape = shapePath(w, h, r, inset);
        paint.setStyle(Paint.Style.FILL);
        // NENHUMA forma quadrada fora do botão (pedido do
        // Victor 2026-12-26, print do menu de abas): o glow
        // antigo era um retângulo tingido sem recorte sobrando
        // nos cantos fora da forma arredondada. Fora do botão
        // é transparente, fundo limpo; a iluminação da cor do
        // ícone mora DENTRO da forma, recortada nela abaixo.
        // corpo: vidro claro quase branco / vidro escuro quase
        // preto, com pitada da superfície da fonte ativa
        int top;
        int bottom;
        if (pastel) {
            // gelatina pastel (ref-09): degradê suave na cor
            // do ícone diluída em branco — lilás, rosa,
            // pêssego, turquesa, azul-gelo conforme o ícone
            top = ColorUtil.blend(glow, 0xFFFFFFFF, 0.58f);
            bottom = ColorUtil.blend(glow, 0xFFFFFFFF, 0.18f);
        } else if (light) {
            top = ColorUtil.blend(0xFFFFFFFF, Ui.SURFACE_ALT, 0.10f);
            bottom = ColorUtil.blend(0xFFE9EEF4, Ui.SURFACE_ALT, 0.16f);
        } else {
            top = ColorUtil.blend(0xFF171B26, Ui.SURFACE_ALT, 0.22f);
            bottom = ColorUtil.blend(0xFF05070D, glow, 0.14f);
        }
        if (selected) {
            top = ColorUtil.blend(top, glow, light ? 0.12f : 0.20f);
            bottom = ColorUtil.blend(bottom, glow, light ? 0.16f : 0.28f);
        }
        int bodyAlpha = Math.round(
                (light ? 238 : 246) * alphaF);
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(top, bodyAlpha),
                ColorUtil.withAlpha(bottom, bodyAlpha)));
        canvas.drawPath(shape, paint);
        paint.setShader(null);
        canvas.save();
        canvas.clipPath(shape);
        // brilho da cor do ícone subindo pela base (neon aceso
        // na base; vidro claro só um sopro)
        // brilho da cor subindo pela base em rampa vertical
        // homogênea (sem radial pela largura: era ele que
        // pintava a metade de baixo de outro tom, com faixa
        // reta no meio dos botões largos do Perfil)
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(glow, 0),
                ColorUtil.withAlpha(glow,
                        Math.round((pastel
                                ? (selected ? 56 : 34)
                                : light ? (selected ? 72 : 46)
                                : (selected ? 128 : 96))
                                * alphaF))));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        // brilho de bolha no topo dissolvendo pela altura
        // toda, na mesma rampa suave — sem encontro de
        // camadas no meio do botão
        paint.setShader(smoothVertical(h,
                ColorUtil.withAlpha(0xFFFFFFFF,
                        Math.round((light ? 120 : 44) * alphaF)),
                ColorUtil.withAlpha(0xFFFFFFFF, 0)));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        canvas.restore();
        // borda fina de vidro: clara no vidro claro, da cor do
        // ícone no neon (o contorno aceso das referências)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, w / 300f));
        int border = light
                ? ColorUtil.withAlpha(0xFFFFFFFF,
                        Math.round((selected ? 235 : 200) * alphaF))
                : ColorUtil.withAlpha(glow,
                        Math.round((selected ? 220 : 150)
                                * alphaF));
        paint.setColor(border);
        canvas.drawPath(shape, paint);
    }

    @Override public void setAlpha(int alpha) {
        this.alpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void setColorFilter(
            android.graphics.ColorFilter colorFilter) {
        blit.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
