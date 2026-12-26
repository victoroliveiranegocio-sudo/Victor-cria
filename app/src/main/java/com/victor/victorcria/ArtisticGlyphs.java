package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/**
 * Desenhista dos conjuntos artísticos predefinidos: cada conjunto
 * tem desenho PRÓPRIO por função (forma, preenchimento, cor e
 * caráter distintos), não o mesmo glifo padrão com filtro por
 * cima. As composições vivem em ArtisticGlyphsA/B/C/D; aqui ficam
 * a caneta, as paletas e as primitivas de cada linguagem:
 *
 *  - Samsung inspirado: silhueta cheia, cantos bem redondos,
 *    cor viva, detalhe branco recortado e acento complementar.
 *  - Xiaomi inspirado: vidro quente — gradiente luminoso,
 *    reflexo interno, detalhe translúcido e acento âmbar.
 *  - Apple inspirado: traço fino neutro, quase só contorno,
 *    geometria calma e muito ar (sem preenchimento pesado).
 *  - RedMagic inspirado: formas angulares cortadas, traço
 *    grosso neon vermelho/laranja e acento em cunha.
 *  - Cartão vibrante inspirado: motivo solto e grande na cor
 *    vibrante com brilhos, sem cartão atrás (ArtisticGlyphsD).
 *  - Neon macinho inspirado: motivo solto na cor neon com
 *    sombra macia, sem squircle atrás (ArtisticGlyphsD).
 *  - Vidro colorido inspirado: motivo em faixas translúcidas
 *    de cores análogas mescladas, vazados e brilho suave, sem
 *    caixa atrás (ArtisticGlyphsD).
 *  - Brilho vibrante inspirado: motivo rico e grande em
 *    gradiente de três cores análogas, brilho colorido embaixo
 *    e luz macia por cima, sem caixa atrás (ArtisticGlyphsD).
 *
 * Só inspiração de linguagem, sem copiar material proprietário.
 * Sem moldura/tile atrás do glifo, fundo transparente e tamanho
 * padrão (IconPack.STANDARD_ICON_PX) na gravação do pacote.
 */
final class ArtisticGlyphs {
    private ArtisticGlyphs() { }

    static void draw(Canvas canvas, int glyph, int set, int sizePx) {
        draw(canvas, glyph, set, sizePx, 255);
    }

    static void draw(Canvas canvas, int glyph, int set, int sizePx,
                     int alpha) {
        drawOnSurface(canvas, glyph, set, sizePx, alpha, 0);
    }

    /** Como draw, mas adaptando a paleta ao fundo REAL da
     *  superfície (ícone embutido na tela): cor principal/acento
     *  ganham contraste contra esse fundo, detalhe contra a cor
     *  principal adaptada. Sem moldura/halo. surfaceBg=0 mantém
     *  a paleta original (geração de PNG do pacote). */
    // cache do desenho pronto: saveLayer + dezenas de formas
    // por icone a cada quadro (rolagem/menu) era travamento.
    // Chave inclui cor base/saturacao e fundo real, entao tema
    // novo nao reaproveita desenho velho. Alfa vai no blit.
    private static final java.util.LinkedHashMap<Long, Bitmap>
            ICON_CACHE = new java.util.LinkedHashMap<Long, Bitmap>(
                    96, 0.75f, true);
    private static final Paint BLIT = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    // teto em BYTES alem da contagem: 160 glyphs de 320px
    // seriam 62 MB teoricos sem teto (CacheLimits.GLYPH_BYTES)
    private static long iconCacheBytes = 0;

    static void trimCache() {
        synchronized (ICON_CACHE) {
            ICON_CACHE.clear();
            iconCacheBytes = 0;
        }
    }

    private static void putIcon(long key, Bitmap bmp) {
        synchronized (ICON_CACHE) {
            Bitmap old = ICON_CACHE.put(key, bmp);
            iconCacheBytes += Math.max(0, bmp.getByteCount())
                    - (old == null ? 0
                            : Math.max(0, old.getByteCount()));
            java.util.Iterator<java.util.Map.Entry<Long, Bitmap>>
                    it = ICON_CACHE.entrySet().iterator();
            while ((iconCacheBytes > CacheLimits.GLYPH_BYTES
                    || ICON_CACHE.size() > 160)
                    && ICON_CACHE.size() > 1 && it.hasNext()) {
                java.util.Map.Entry<Long, Bitmap> e = it.next();
                if (e.getKey() == key) continue;
                iconCacheBytes -= Math.max(0,
                        e.getValue().getByteCount());
                it.remove(); // so solta a referencia
            }
        }
    }

    static void drawOnSurface(Canvas canvas, int glyph, int set,
                              int sizePx, int alpha, int surfaceBg) {
        if (sizePx <= 0 || alpha <= 0) return;
        int base = AppIcons.colorFor(glyph);
        if (base == 0xFFFFFFFF) base = 0xFFE53935; // calendário/parar
        Bitmap bmp = null;
        long key = 0;
        boolean cacheable = sizePx <= 320;
        if (cacheable) {
            key = glyph * 31L + set;
            key = key * 1000003L + sizePx;
            key = key * 1000003L + base;
            key = key * 1000003L + surfaceBg;
            key = key * 31L + (Ui.LIGHT ? 1 : 0); // mono branco/preto
            synchronized (ICON_CACHE) { bmp = ICON_CACHE.get(key); }
        }
        if (bmp == null || bmp.isRecycled()) {
            bmp = Bitmap.createBitmap(sizePx, sizePx,
                    Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            int save = c.saveLayer(
                    new RectF(0, 0, sizePx, sizePx), null);
            c.scale(sizePx / 100f, sizePx / 100f);
            Pen pen = new Pen(set, base, c, surfaceBg);
            boolean handled = ArtisticGlyphsD.draw(pen, glyph)
                    || ArtisticGlyphsA.draw(pen, glyph)
                    || ArtisticGlyphsB.draw(pen, glyph)
                    || ArtisticGlyphsC.draw(pen, glyph);
            if (!handled) {
                pen.fillMain();
                pen.circle(50, 50, 16);
                pen.fillDetail();
                pen.circle(50, 50, 6);
            }
            c.restoreToCount(save);
            if (set == ArtisticIconSets.CORE_NEON) {
                bmp = neonGlow(bmp, pen.main, sizePx);
            }
            if (cacheable) putIcon(key, bmp);
        }
        BLIT.setAlpha(Math.max(0, Math.min(255, alpha)));
        canvas.drawBitmap(bmp, 0, 0, BLIT);
    }

    /** Halo neon: alfa do contorno borrado na cor viva,
     *  desenhado sob o contorno (referência escura). */
    private static Bitmap neonGlow(Bitmap glyph, int color,
                                   int sizePx) {
        Bitmap out = Bitmap.createBitmap(sizePx, sizePx,
                Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(color);
        glowPaint.setAlpha(190);
        glowPaint.setMaskFilter(new android.graphics.BlurMaskFilter(
                Math.max(1.5f, sizePx * 0.045f),
                android.graphics.BlurMaskFilter.Blur.NORMAL));
        Bitmap alpha = glyph.extractAlpha();
        oc.drawBitmap(alpha, 0, 0, glowPaint);
        oc.drawBitmap(alpha, 0, 0, glowPaint);
        oc.drawBitmap(glyph, 0, 0, BLIT);
        // intermediarios nao vao para cache nenhum: recicla
        // ja em vez de esperar o GC com bitmap grande vivo
        if (alpha != null && alpha != glyph) alpha.recycle();
        glyph.recycle();
        return out;
    }

    /** Caneta de uma linguagem artística, em grade 0..100. */
    static final class Pen {
        final int set;
        final int base;
        final int main;
        final int accent;
        final int detail;
        final int ink;
        final int pale;
        final int analogMinus;
        final int analogPlus;
        final int monoColor;
        final Canvas canvas;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Pen(int set, int base, Canvas c) {
            this(set, base, c, 0);
        }

        Pen(int set, int base, Canvas c, int surfaceBg) {
            this.set = set;
            this.base = base;
            this.canvas = c;
            int main = ArtisticIconSets.primaryColor(set, base);
            int accent = ArtisticIconSets.accentColor(set, base);
            int ink = ArtisticIconSets.inkColor(set, base);
            int pale = ArtisticIconSets.paleColor(set, base);
            int analogMinus = ArtisticIconSets.analogousColor(
                    set, base, -38f);
            int analogPlus = ArtisticIconSets.analogousColor(
                    set, base, 38f);
            this.main = main;
            this.accent = accent;
            this.ink = ink;
            this.pale = pale;
            this.analogMinus = analogMinus;
            this.analogPlus = analogPlus;
            this.detail = ArtisticIconSets.detailColor(set);
            // monocromatico padrao: uma cor so (branco no
            // escuro/AMOLED, preto no claro), sem halo neon
            boolean lightSurface = surfaceBg != 0
                    ? ColorUtil.luminance(surfaceBg) > 0.5f
                    : Ui.LIGHT;
            this.monoColor = MonoIconPolicy
                    .colorForSurface(lightSurface);
        }

        boolean sam() { return set == ArtisticIconSets.SAMSUNG; }
        boolean xia() { return set == ArtisticIconSets.XIAOMI; }
        // CORE_NEON nao e Apple: ele tem composicao propria em
        // ArtisticGlyphsD (contorno neon vazado). Misturar os dois
        // aqui fazia o modo escuro sair com o desenho fino do
        // conjunto Apple so recolorido + halo (causa do "nunca
        // sai o estilo pedido", 2026-12-26).
        boolean app() { return set == ArtisticIconSets.APPLE; }
        boolean red() { return set == ArtisticIconSets.REDMAGIC; }
        boolean card() { return set == ArtisticIconSets.CARD; }
        boolean neon() { return set == ArtisticIconSets.NEON; }
        boolean glass() { return set == ArtisticIconSets.GLASS; }
        boolean glow() { return set == ArtisticIconSets.GLOW; }
        boolean soft() { return set == ArtisticIconSets.SOFT; }
        boolean coreNeon() {
            return set == ArtisticIconSets.CORE_NEON;
        }
        boolean mono() {
            return set == ArtisticIconSets.MONO;
        }

        /** Raio de canto da linguagem: redondo, vidro, calmo, cortado. */
        float corner() {
            return sam() ? 14f : xia() ? 11f : app() ? 7f
                    : card() ? 13f : neon() ? 25f : glass() ? 18f
                    : glow() ? 22f : soft() ? 28f
                    : coreNeon() || mono() ? 9f : 2f;
        }

        /** Espessura de traço da linguagem. */
        float line() {
            return sam() ? 7f : xia() ? 6f : app() ? 4.2f
                    : card() ? 6.6f : neon() ? 7.6f : glass() ? 5.8f
                    : glow() ? 7.2f : soft() ? 6.4f
                    : coreNeon() || mono() ? 5.2f : 8.5f;
        }

        private void prep(int color, Paint.Style style, float width) {
            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(color);
            paint.setStyle(style);
            paint.setStrokeWidth(width);
            paint.setStrokeCap(red() ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
            paint.setStrokeJoin(red() ? Paint.Join.MITER : Paint.Join.ROUND);
        }

        void fill(int color) { prep(color, Paint.Style.FILL, 0); }
        void fillAlpha(int color, int alpha) {
            prep(color, Paint.Style.FILL, 0);
            paint.setAlpha(Math.max(0, Math.min(255, alpha)));
        }
        void strokeAlpha(int color, int alpha, float width) {
            prep(color, Paint.Style.STROKE, width);
            paint.setAlpha(Math.max(0, Math.min(255, alpha)));
        }
        void fillMain() { fill(main); }
        void fillAccent() { fill(accent); }
        void fillDetail() { fill(detail); }
        void fillInk() { fill(ink); }
        void fillPale() { fill(pale); }

        void stroke(int color, float width) {
            prep(color, Paint.Style.STROKE, width);
        }
        /** Preenchimento em gradiente diagonal de tres cores
         *  analogas (Suave claro): o glifo inteiro muda de cor
         *  de verdade, sem faixas fatiadas com emenda visivel. */
        void fillGradient(int alpha) {
            prep(0xFFFFFFFF, Paint.Style.FILL, 0);
            paint.setAlpha(Math.max(0, Math.min(255, alpha)));
            paint.setShader(new LinearGradient(24, 20, 78, 82,
                    new int[]{analogMinus, main, analogPlus},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
        }
        void strokeGradient(int alpha, float width) {
            prep(0xFFFFFFFF, Paint.Style.STROKE, width);
            paint.setAlpha(Math.max(0, Math.min(255, alpha)));
            paint.setShader(new LinearGradient(24, 20, 78, 82,
                    new int[]{analogMinus, main, analogPlus},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
        }
        void strokeMain() { stroke(main, line()); }
        void strokeMain(float width) { stroke(main, width); }
        void strokeAccent(float width) { stroke(accent, width); }
        void strokeDetail(float width) { stroke(detail, width); }
        void strokeInk(float width) { stroke(ink, width); }

        /** Recorte de verdade (transparência) dentro da camada. */
        void cut() {
            prep(0xFF000000, Paint.Style.FILL, 0);
            paint.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.CLEAR));
        }
        void cutStroke(float width) {
            prep(0xFF000000, Paint.Style.STROKE, width);
            paint.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.CLEAR));
        }

        void circle(float cx, float cy, float r) {
            canvas.drawCircle(cx, cy, r, paint);
        }
        void oval(float l, float t, float r, float b) {
            canvas.drawOval(new RectF(l, t, r, b), paint);
        }
        void rect(float l, float t, float r, float b) {
            canvas.drawRect(l, t, r, b, paint);
        }
        void rrect(float l, float t, float r, float b, float radius) {
            canvas.drawRoundRect(new RectF(l, t, r, b),
                    radius, radius, paint);
        }
        void rrect(float l, float t, float r, float b) {
            rrect(l, t, r, b, corner());
        }
        void line(float x1, float y1, float x2, float y2) {
            canvas.drawLine(x1, y1, x2, y2, paint);
        }
        void arc(float l, float t, float r, float b,
                 float start, float sweep) {
            canvas.drawArc(new RectF(l, t, r, b), start, sweep,
                    false, paint);
        }
        void path(Path p) { canvas.drawPath(p, paint); }

        /** Polígono fechado a partir de pares x,y. */
        Path poly(float... xy) {
            Path p = new Path();
            if (xy.length >= 2) p.moveTo(xy[0], xy[1]);
            for (int i = 2; i + 1 < xy.length; i += 2) {
                p.lineTo(xy[i], xy[i + 1]);
            }
            p.close();
            return p;
        }
        void polyFill(float... xy) { path(poly(xy)); }

        Path star(float cx, float cy, float rOut, float rIn,
                  int points, float rotationDeg) {
            Path p = new Path();
            int n = points * 2;
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(
                        i * 180.0 / points + rotationDeg);
                float r = (i % 2 == 0) ? rOut : rIn;
                float x = cx + (float) Math.cos(a) * r;
                float y = cy + (float) Math.sin(a) * r;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
            return p;
        }

        /** Preenchimento em gradiente vertical (vidro/neon/vivo). */
        void gradient(Path p, int top, int bottom) {
            prep(0xFFFFFFFF, Paint.Style.FILL, 0);
            paint.setShader(new LinearGradient(0, 18, 0, 84,
                    top, bottom, Shader.TileMode.CLAMP));
            canvas.drawPath(p, paint);
            paint.setShader(null);
        }

        /** Reflexo de vidro recortado pela forma (Xiaomi/Samsung). */
        void highlight(Path clip) {
            int save = canvas.save();
            canvas.clipPath(clip);
            prep(sam() ? 0x40FFFFFF : 0x66FFFFFF,
                    Paint.Style.FILL, 0);
            canvas.save();
            canvas.rotate(-18f, 42f, 32f);
            canvas.drawOval(new RectF(20, 20, 66, 40), paint);
            canvas.restore();
            canvas.restoreToCount(save);
        }

        /** Acento-assinatura da linguagem num ponto da composição:
         *  bolha (Samsung), faísca (Xiaomi), ponto calmo (Apple),
         *  cunha (RedMagic), brilho "+" (cartão), ponto de luz
         *  macio (neon), gota análoga (vidro), estrela de
         *  brilho análoga (brilho vibrante). Usar onde faz
         *  sentido na função. */
        void accentMark(float x, float y, float scale) {
            if (soft() || coreNeon() || mono()) return; // sem partículas
            if (sam()) {
                fillAccent();
                circle(x, y, 6f * scale);
                fillDetail();
                circle(x - 1.8f * scale, y - 1.8f * scale, 2f * scale);
            } else if (xia()) {
                fillAccent();
                path(star(x, y, 8f * scale, 2.6f * scale, 4, -90));
            } else if (app()) {
                fillAccent();
                circle(x, y, 3.2f * scale);
            } else if (card()) {
                fillAlpha(0xFFFFFFFF, 235);
                path(star(x, y, 6.5f * scale, 2f * scale, 4, -90));
            } else if (neon()) {
                fillAlpha(0xFFFFFFFF, 210);
                circle(x, y, 3.4f * scale);
            } else if (glass()) {
                // sem partículas (pedido do Victor 2026-12-26):
                // nada de pontinhos fora do desenho principal
                return;
            } else if (glow()) {
                fillAlpha(analogPlus, 235);
                path(star(x, y, 7f * scale, 2.4f * scale, 4, -90));
                fillAlpha(0xFFFFFFFF, 200);
                circle(x, y, 1.8f * scale);
            } else {
                fillAccent();
                polyFill(x - 7f * scale, y + 5f * scale,
                        x + 8f * scale, y - 6f * scale,
                        x + 2f * scale, y + 6f * scale);
            }
        }

        void text(String s, float cx, float cy, float size, int color) {
            prep(color, Paint.Style.FILL, 0);
            paint.setTypeface(app() ? Typeface.DEFAULT
                    : Typeface.DEFAULT_BOLD);
            paint.setTextSize(size);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(s, cx, cy, paint);
        }
    }
}
