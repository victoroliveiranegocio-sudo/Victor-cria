package com.victor.victorcria;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

/** Nova tela inicial (sem foto central + botao de entrada):
 *  fundo escolhido desfocado atras, capa maior quadrada de
 *  cantos arredondados esmaecendo da esquerda (solida) para a
 *  direita (transparente real), foto de perfil quadrada de
 *  cantos arredondados no canto sobre a capa, forma que divide
 *  a tela em dois com a parte de baixo na cor do tema e picos
 *  de luz em blur da imagem de fundo. No rodape: loja de temas
 *  a esquerda, menu (3 tracinhos) no centro e backup a direita.
 *  Ao tocar, o painel de abas surge de cima para baixo ocupando
 *  quase toda a tela, com o fim em gradiente transparente real
 *  deixando o rodape a mostra — e o rodape se transforma:
 *  voltar a esquerda, menu no centro, expandir os submenus da
 *  aba selecionada a direita. A home vigente nasce montada
 *  atras, opaca, sem piscar o app antes da escolha. */
final class SplashScreen {
    private SplashScreen() { }

    private static final String[] TAB_NAMES = {
            "🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta",
            "📚  Livros", "🎓  Aulas", "🌈  Cores", "👤  Perfil",
            "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
            "💾  Backup", "🛍️  Loja de temas"};

    /** Forma de baixo do hero: divide a tela em dois com picos
     *  suaves, cor do tema e reflexos da imagem de fundo como
     *  picos de luz desfocados mesclados nela. */
    static final class HeroView extends View {
        private final MainActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int tint = Ui.BG;
        private LinearGradient shapeShader;
        private long shapeKey = Long.MIN_VALUE;
        private final RadialGradient[] peakShaders =
                new RadialGradient[3];
        private long peakKey = Long.MIN_VALUE;

        HeroView(MainActivity host) {
            super(host);
            this.host = host;
        }

        void setTint(int tint) {
            this.tint = tint;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float split = StartScreenPolicy.splitYPx(h);
            Path shape = new Path();
            shape.moveTo(0, split + h * 0.035f);
            shape.cubicTo(w * 0.22f, split - h * 0.055f,
                    w * 0.38f, split + h * 0.045f,
                    w * 0.58f, split - h * 0.010f);
            shape.cubicTo(w * 0.76f, split - h * 0.065f,
                    w * 0.88f, split + h * 0.020f,
                    w, split - h * 0.030f);
            shape.lineTo(w, h);
            shape.lineTo(0, h);
            shape.close();
            long sKey = tint * 1000003L + h * 31L + Ui.BG;
            if (sKey != shapeKey || shapeShader == null) {
                shapeShader = new LinearGradient(0, split, 0, h,
                        FrostedGlass.withAlpha(
                                FrostedGlass.blend(Ui.BG, tint, 0.35f),
                                242),
                        Ui.BG, Shader.TileMode.CLAMP);
                shapeKey = sKey;
            }
            paint.setShader(shapeShader);
            canvas.drawPath(shape, paint);
            paint.setShader(null);
            // picos de luz em blur: reflexos da imagem de fundo
            // mesclados na cor do tema, recortados pela forma
            canvas.save();
            canvas.clipPath(shape);
            float[][] peaks = {
                    {0.16f, 0.66f, 0.42f}, {0.82f, 0.60f, 0.36f},
                    {0.55f, 0.88f, 0.48f}};
            // picos nas cores da tetrade do acento
            int[] colors = {Ui.ACCENT_COMP, Ui.ACCENT,
                    Ui.ACCENT_PARTNER_COMP};
            long pKey = w * 1000003L + h;
            for (int c : colors) pKey = pKey * 31L + c;
            boolean rebuildPeaks = pKey != peakKey;
            for (int i = 0; i < peaks.length; i++) {
                float cx = w * peaks[i][0];
                float cy = h * peaks[i][1];
                float r = Math.max(w, h) * peaks[i][2];
                if (rebuildPeaks || peakShaders[i] == null) {
                    peakShaders[i] = new RadialGradient(cx, cy, r,
                            FrostedGlass.withAlpha(colors[i], 72),
                            FrostedGlass.withAlpha(colors[i], 0),
                            Shader.TileMode.CLAMP);
                }
                paint.setShader(peakShaders[i]);
                canvas.drawCircle(cx, cy, r, paint);
            }
            peakKey = pKey;
            paint.setShader(null);
            canvas.restore();
        }
    }

    /** Ondas da divisao em camada propria, ACIMA da capa e
     *  ATRAS da foto de perfil e dos textos: subidas e
     *  engrossadas (geometria na regra pura), passando por
     *  tras da foto e cobrindo o recorte da foto de capa, que
     *  aparecia como linha horizontal. Antes nasciam dentro do
     *  HeroView, atras da capa, finas e abaixo da divisao —
     *  nao cobriam recorte nenhum. Duas ondas paralelas
     *  animadas em fase calma, nas variacoes complementares da
     *  tetrade do acento, com borda macia (camadas de traco) e
     *  alfa presente ate as pontas, sem linha dura nem borda.
     *  Com a previa da aba aberta, as ondas DESCEM para tras
     *  da borda inferior da previa, emoldurando/cobrindo essa
     *  borda (regra pura wavePreviewOffsetFraction), com o
     *  desfoque das bordas da previa atras delas ocultando o
     *  corte; sem previa, voltam a posicao da capa. */
    static final class WaveView extends View {
        private final MainActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path wavePath = new Path();
        private final long shownAt =
                android.os.SystemClock.uptimeMillis();
        private float previewOffsetFraction = 0f;
        private android.animation.ValueAnimator offsetAnim;
        private Shader[][] waveShaders;
        private int waveShaderW = -1;
        private int waveShaderC0;
        private int waveShaderC1;

        WaveView(MainActivity host) {
            super(host);
            this.host = host;
            setClickable(false);
            setFocusable(false);
        }

        /** Desce/sobe as ondas entre a posicao da capa e a
         *  borda inferior da previa, no mesmo relogio da
         *  entrada/saida da previa. */
        void setPreviewWaves(boolean previewOpen,
                float previewBottomFraction, boolean animate,
                long durationMs) {
            float target = previewOpen
                    ? StartScreenPolicy.wavePreviewOffsetFraction(
                            previewBottomFraction)
                    : 0f;
            if (offsetAnim != null) offsetAnim.cancel();
            if (!animate || durationMs <= 0
                    || Math.abs(target - previewOffsetFraction)
                            < 0.001f) {
                previewOffsetFraction = target;
                invalidate();
                return;
            }
            final float from = previewOffsetFraction;
            offsetAnim = android.animation.ValueAnimator
                    .ofFloat(0f, 1f);
            offsetAnim.setDuration(durationMs);
            offsetAnim.setInterpolator(MotionCurves.OUT);
            offsetAnim.addUpdateListener(a -> {
                float t = (Float) a.getAnimatedValue();
                previewOffsetFraction = from + (target - from) * t;
                invalidate();
            });
            offsetAnim.start();
        }

        /** Acompanha a borda inferior da previa quadro a
         *  quadro (expansao/reverso): mesmo comportamento em
         *  todas as abas, sem relogio proprio brigando. */
        void trackPreviewBottom(float previewBottomFraction) {
            if (offsetAnim != null) offsetAnim.cancel();
            previewOffsetFraction = StartScreenPolicy
                    .wavePreviewOffsetFraction(
                            previewBottomFraction);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            drawParallelWaves(canvas, w, h,
                    StartScreenPolicy.splitYPx(h)
                            + h * previewOffsetFraction);
            // animacao calma das ondas so com a tela inicial na
            // tela e sem animacoes reduzidas; fora dela, parada
            // onda nao anima para sempre: 45s sem sair da tela
            // inicial ela assenta (bateria com tela acesa)
            if (isAttachedToWindow() && host.splashShowing
                    && !host.animationsReduced()
                    && android.os.SystemClock.uptimeMillis() - shownAt
                            < 45000L
                    && getVisibility() == VISIBLE) {
                // onda calma nao precisa de 60fps em tela
                // cheia: ~30fps so na faixa da divisao
                int split = Math.round(
                        StartScreenPolicy.splitYPx(h)
                                + h * previewOffsetFraction);
                int band = Math.round(h * 0.16f);
                postInvalidateDelayed(33L, 0,
                        Math.max(0, split - band), w,
                        Math.min(h, split + band));
            }
        }

        private void drawParallelWaves(Canvas canvas, int w,
                                       int h, float split) {
            float phase = host.animationsReduced() ? 0f
                    : (android.os.SystemClock.uptimeMillis()
                            % 7200L) / 7200f * 6.2831855f;
            float[] phases = {0f, 1.7f};
            int[] colors = {Ui.ACCENT_COMP,
                    Ui.ACCENT_PARTNER_COMP};
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < phases.length; i++) {
                float off = h
                        * StartScreenPolicy.WAVE_CENTER_FRACTIONS[i]
                        + (float) Math.sin(phase + phases[i])
                                * host.dp(3);
                float sway = (float) Math.sin(
                        phase * 0.9f + phases[i]) * h * 0.012f;
                Path wave = wavePath;
                wave.reset();
                wave.moveTo(-w * 0.04f,
                        split + h * 0.035f + off + sway);
                wave.cubicTo(w * 0.22f,
                        split - h * 0.055f + off - sway,
                        w * 0.38f, split + h * 0.045f + off + sway,
                        w * 0.58f, split - h * 0.010f + off - sway);
                wave.cubicTo(w * 0.76f,
                        split - h * 0.065f + off + sway,
                        w * 0.88f, split + h * 0.020f + off - sway,
                        w * 1.04f, split - h * 0.030f + off + sway);
                float thick = h * StartScreenPolicy
                        .WAVE_THICKNESS_FRACTIONS[i];
                int alpha = StartScreenPolicy.WAVE_ALPHAS[i];
                int edge = StartScreenPolicy.waveEdgeAlpha(i);
                // borda macia: halo largo e fraco, faixa cheia e
                // nucleo um pouco mais presente — faixa grossa
                // sem virar listra dura sobre a capa
                float[][] layers = {
                        {1.55f, 0.28f}, {1f, 1f}, {0.55f, 0.85f}};
                if (waveShaders == null || waveShaderW != w
                        || waveShaderC0 != colors[0]
                        || waveShaderC1 != colors[1]) {
                    waveShaderW = w;
                    waveShaderC0 = colors[0];
                    waveShaderC1 = colors[1];
                    waveShaders = new Shader[2][3];
                    for (int wi = 0; wi < 2; wi++) {
                        int a = StartScreenPolicy.WAVE_ALPHAS[wi];
                        int e = StartScreenPolicy.waveEdgeAlpha(wi);
                        for (int li = 0; li < 3; li++) {
                            float f = layers[li][1];
                            waveShaders[wi][li] =
                                    new LinearGradient(0, 0, w, 0,
                                    new int[]{
                                        FrostedGlass.withAlpha(
                                                colors[wi],
                                                Math.round(e * f)),
                                        FrostedGlass.withAlpha(
                                                colors[wi],
                                                Math.round(a * f)),
                                        FrostedGlass.withAlpha(
                                                colors[wi],
                                                Math.round(a * f)),
                                        FrostedGlass.withAlpha(
                                                colors[wi],
                                                Math.round(e * f))},
                                    new float[]{0f, 0.10f, 0.92f, 1f},
                                    Shader.TileMode.CLAMP);
                        }
                    }
                }
                for (int li = 0; li < layers.length; li++) {
                    paint.setStrokeWidth(thick * layers[li][0]);
                    // esmaece nas pontas sem sumir: o recorte da
                    // capa nao volta a aparecer nas laterais
                    paint.setShader(waveShaders[i][li]);
                    canvas.drawPath(wave, paint);
                }
            }
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    /** Previa da aba no espaco da capa (VICTOR 001): mesma
     *  estetica da capa — esmaecido ate transparencia real
     *  nas bordas, sem caixa nem contorno. A mascara vale
     *  para a vista INTEIRA (fundo + conteudo): antes era so
     *  no dispatchDraw e o fundo opaco desenhava o corte
     *  arredondado embaixo. Com o fundo mascarado, a borda
     *  inferior some dentro das ondulacoes e do desfoque
     *  atras delas, sem corte visivel. */
    static final class TabPreviewView extends FrameLayout {
        private final Paint maskPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final PorterDuffXfermode dstIn =
                new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
        private Shader maskX;
        private Shader maskY;
        private int maskW = -1;
        private int maskH = -1;
        // altura visivel durante expansao/reverso (a vista
        // ja nasce em tela cheia e o recorte revela, sem
        // layout a cada quadro); 0 = altura inteira
        int clipHeightPx;

        TabPreviewView(MainActivity host) {
            super(host);
            // camada de hardware: transitar/esmaecer a
            // previa nao redesenha mascara+conteudo por quadro
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        @Override public void draw(Canvas canvas) {
            int w = getWidth();
            int h = clipHeightPx > 0
                    ? Math.min(clipHeightPx, getHeight())
                    : getHeight();
            if (w <= 0 || h <= 0) {
                super.draw(canvas);
                return;
            }
            if (maskX == null || maskW != w || maskH != h) {
                maskW = w;
                maskH = h;
                maskX = new LinearGradient(0, 0, w, 0,
                        new int[]{0x00000000, 0xFF000000,
                                0xFF000000, 0x00000000},
                        new float[]{0f, 0.06f, 0.94f, 1f},
                        Shader.TileMode.CLAMP);
                maskY = new LinearGradient(0, 0, 0, h,
                        new int[]{0x00000000, 0xFF000000,
                                0xFF000000, 0x00000000},
                        new float[]{0f, 0.05f,
                                StartScreenPolicy
                                        .PREVIEW_FADE_BOTTOM_START,
                                1f},
                        Shader.TileMode.CLAMP);
            }
            int layer = canvas.saveLayer(0, 0, w, h, null);
            super.draw(canvas);
            maskPaint.setXfermode(dstIn);
            maskPaint.setShader(maskX);
            canvas.drawRect(0, 0, w, h, maskPaint);
            maskPaint.setShader(maskY);
            canvas.drawRect(0, 0, w, h, maskPaint);
            maskPaint.setShader(null);
            maskPaint.setXfermode(null);
            canvas.restoreToCount(layer);
        }
    }

    /** Desfoque das bordas da previa, ATRAS das ondulacoes:
     *  copia desfocada da propria previa, maior que ela
     *  (passa para baixo e para os lados) e esmaecendo ate
     *  sumir, para o corte da borda inferior se dissolver
     *  dentro dele em vez de aparecer como linha. Sem copia
     *  ainda, um brilho suave nas cores do tema segura o
     *  lugar sem piscar. */
    static final class PreviewEdgeBlurView extends View {
        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint maskPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private Bitmap blurred;

        private final PorterDuffXfermode dstIn =
                new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
        private Shader maskX;
        private Shader maskY;
        private int maskW = -1;
        private int maskH = -1;

        PreviewEdgeBlurView(MainActivity host) {
            super(host);
            setClickable(false);
            setFocusable(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        void setSource(Bitmap src) {
            Bitmap next = CoverView.makeBlurred(src);
            if (next != null) {
                blurred = next;
                invalidate();
            }
        }

        /** Aba sem retrato nao herda o desfoque da anterior:
         *  volta ao brilho do tema, igual em todas as abas. */
        void clearSource() {
            blurred = null;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            int layer = canvas.saveLayer(0, 0, w, h, null);
            if (blurred != null && !blurred.isRecycled()) {
                // expandida: a copia passa das bordas da
                // previa e o esmaecido a dissolve no fundo
                RectF dst = new RectF(-w * 0.06f, -h * 0.03f,
                        w * 1.06f, h * 1.02f);
                paint.setAlpha(215);
                canvas.drawBitmap(blurred, null, dst, paint);
                paint.setAlpha(255);
            } else {
                paint.setShader(new LinearGradient(0, 0, 0, h,
                        FrostedGlass.withAlpha(Ui.SURFACE, 200),
                        FrostedGlass.withAlpha(Ui.BG, 200),
                        Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
            }
            if (maskX == null || maskW != w || maskH != h) {
                maskW = w;
                maskH = h;
                maskX = new LinearGradient(0, 0, w, 0,
                        new int[]{0x00000000, 0xFF000000,
                                0xFF000000, 0x00000000},
                        new float[]{0f, 0.14f, 0.86f, 1f},
                        Shader.TileMode.CLAMP);
                maskY = new LinearGradient(0, 0, 0, h,
                        new int[]{0x00000000, 0xFF000000,
                                0xFF000000, 0x00000000},
                        new float[]{0f, 0.10f, 0.72f, 1f},
                        Shader.TileMode.CLAMP);
            }
            maskPaint.setXfermode(dstIn);
            maskPaint.setShader(maskX);
            canvas.drawRect(0, 0, w, h, maskPaint);
            maskPaint.setShader(maskY);
            canvas.drawRect(0, 0, w, h, maskPaint);
            maskPaint.setShader(null);
            maskPaint.setXfermode(null);
            canvas.restoreToCount(layer);
        }
    }

    /** Capa maior de ponta a ponta, mescla melhorada: copia
     *  desfocada da propria capa por baixo (expandida, alfa
     *  menor) + capa nitida por cima, as duas com fades longos
     *  em curva suave (multi-paradas da regra pura, sem o
     *  gradiente linear de 4 paradas que marcava a borda) e
     *  SEM recorte arredondado desenhando contorno. A vista e
     *  mais alta que a imagem: o fim do fade desce sobre a
     *  forma/ondas de baixo, mesclando com ela. */
    static final class CoverView extends View {
        private final MainActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
                | Paint.FILTER_BITMAP_FLAG);
        private Bitmap bitmap;
        private Bitmap blurred;
        private float imageFraction = 0.78f;
        // capa mascarada pre-renderizada: onDraw vira um blit,
        // sem saveLayer+gradientes a cada quadro da animacao
        private Bitmap rendered;
        private long renderedKey = Long.MIN_VALUE;

        CoverView(MainActivity host, Bitmap bitmap) {
            super(host);
            this.host = host;
            this.bitmap = bitmap;
            this.blurred = makeBlurred(bitmap);
        }

        void setImageFraction(float fraction) {
            imageFraction = Math.max(0.4f, Math.min(1f, fraction));
            invalidate();
        }

        static Bitmap makeBlurred(Bitmap src) {
            if (src == null || src.isRecycled()) return null;
            try {
                int maxDim = 72;
                float scale = Math.min(1f, (float) maxDim
                        / Math.max(src.getWidth(), src.getHeight()));
                Bitmap small = Bitmap.createScaledBitmap(src,
                        Math.max(1, Math.round(src.getWidth() * scale)),
                        Math.max(1, Math.round(
                                src.getHeight() * scale)), true);
                if (small == src) {
                    small = src.copy(Bitmap.Config.ARGB_8888, true);
                }
                if (small == null) return null;
                BlurUtil.boxBlur(small, 4);
                BlurUtil.boxBlur(small, 4);
                return small;
            } catch (Exception e) {
                return null;
            }
        }

        private LinearGradient fadeX(int w) {
            int stops = 17;
            int[] colors = new int[stops];
            float[] pos = new float[stops];
            for (int i = 0; i < stops; i++) {
                pos[i] = i / (float) (stops - 1);
                colors[i] = StartScreenPolicy.coverAlphaX(pos[i])
                        << 24;
            }
            return new LinearGradient(0, 0, w, 0, colors, pos,
                    Shader.TileMode.CLAMP);
        }

        private LinearGradient fadeY(int h) {
            int stops = 17;
            int[] colors = new int[stops];
            float[] pos = new float[stops];
            for (int i = 0; i < stops; i++) {
                pos[i] = i / (float) (stops - 1);
                colors[i] = StartScreenPolicy.coverAlphaY(pos[i])
                        << 24;
            }
            return new LinearGradient(0, 0, 0, h, colors, pos,
                    Shader.TileMode.CLAMP);
        }

        private void drawMasked(Canvas canvas, Bitmap bmp,
                                RectF dst, int alpha, int w, int h) {
            RectF rect = new RectF(0, 0, w, h);
            int layer = canvas.saveLayer(rect, null);
            paint.setAlpha(alpha);
            if (bmp != null && !bmp.isRecycled()) {
                canvas.drawBitmap(bmp, null, dst, paint);
            } else {
                paint.setShader(new LinearGradient(0, 0, w, h,
                        Ui.SURFACE_ALT, Ui.ACCENT,
                        Shader.TileMode.CLAMP));
                canvas.drawRect(dst, paint);
                paint.setShader(null);
            }
            paint.setAlpha(255);
            paint.setXfermode(
                    new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            paint.setShader(fadeX(w));
            canvas.drawRect(rect, paint);
            paint.setShader(fadeY(h));
            canvas.drawRect(rect, paint);
            paint.setShader(null);
            paint.setXfermode(null);
            canvas.restoreToCount(layer);
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            long key = w * 1000003L + h * 31L
                    + Math.round(imageFraction * 1000f) * 7L
                    + System.identityHashCode(bitmap);
            if (key != renderedKey || rendered == null
                    || rendered.isRecycled()) {
                int bw = Math.max(1, w / 2);
                int bh = Math.max(1, h / 2);
                Bitmap out = Bitmap.createBitmap(bw, bh,
                        Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(out);
                c.scale((float) bw / w, (float) bh / h);
                drawCover(c, w, h);
                if (rendered != null && !rendered.isRecycled()) {
                    rendered.recycle();
                }
                rendered = out;
                renderedKey = key;
            }
            paint.setAlpha(255);
            canvas.drawBitmap(rendered, null,
                    new RectF(0, 0, w, h), paint);
        }

        private void drawCover(Canvas canvas, int w, int h) {
            float imgH = h * imageFraction;
            // 1) copia desfocada expandida: preenche as bordas
            //    com a cor da propria capa borrada, sem degrau
            //    de cor/contraste contra o fundo
            if (blurred != null) {
                float grow = 1.10f;
                RectF blurDst = new RectF(-w * 0.05f, -imgH * 0.04f,
                        w * 1.05f, h * grow);
                drawMasked(canvas, blurred, blurDst, 185, w, h);
            }
            // 2) capa nitida por cima, mesmo fade longo
            RectF dst;
            if (bitmap != null && !bitmap.isRecycled()) {
                float scale = Math.max((float) w / bitmap.getWidth(),
                        imgH / bitmap.getHeight());
                float dw = bitmap.getWidth() * scale;
                float dh = bitmap.getHeight() * scale;
                dst = new RectF((w - dw) / 2f, (imgH - dh) / 2f,
                        (w + dw) / 2f, (imgH + dh) / 2f);
            } else {
                dst = new RectF(0, 0, w, imgH);
            }
            drawMasked(canvas, bitmap, dst, 255, w, h);
        }
    }

    /** Painel de abas: desce de cima ocupando quase toda a tela;
     *  o fim some em gradiente transparente real (alfa da regra
     *  pura), deixando o rodape transformado a mostra. */
    static final class PanelView extends FrameLayout {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int tint = Ui.SURFACE;
        private Path shapeCache;
        private LinearGradient shaderCache;
        private long cacheKey = Long.MIN_VALUE;

        PanelView(MainActivity host) { super(host); }

        void setTint(int tint) {
            this.tint = tint;
            invalidate();
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w > 0 && h > 0) {
              long key = w * 1000003L + h * 31L + tint * 7L
                      + Ui.SURFACE;
              if (key != cacheKey || shapeCache == null) {
                Path shape = new Path();
                shape.moveTo(0, 0);
                shape.lineTo(w, 0);
                shape.lineTo(w, h * 0.965f);
                shape.cubicTo(w * 0.78f, h * 1.005f,
                        w * 0.62f, h * 0.945f, w * 0.44f, h * 0.985f);
                shape.cubicTo(w * 0.26f, h * 1.010f,
                        w * 0.12f, h * 0.950f, 0, h * 0.980f);
                shape.close();
                int top = FrostedGlass.blend(Ui.SURFACE, tint, 0.30f);
                shaderCache = new LinearGradient(0, 0, 0, h,
                        new int[]{
                                FrostedGlass.withAlpha(top,
                                        StartScreenPolicy.PANEL_TOP_ALPHA),
                                FrostedGlass.withAlpha(top,
                                        StartScreenPolicy.PANEL_TOP_ALPHA),
                                FrostedGlass.withAlpha(top, 0)},
                        new float[]{0f,
                                StartScreenPolicy.PANEL_FADE_START, 1f},
                        Shader.TileMode.CLAMP);
                shapeCache = shape;
                cacheKey = key;
              }
                paint.setShader(shaderCache);
                canvas.drawPath(shapeCache, paint);
                paint.setShader(null);
            }
            super.dispatchDraw(canvas);
        }
    }

    private static Bitmap decodeCover(MainActivity host, Store store) {
        try {
            if (host.coverCache != null
                    && !host.coverCache.isRecycled()) {
                return host.coverCache;
            }
            if (store.hasProfileCover()) {
                Bitmap bmp = ImageUtil.decodeSampled(
                        store.profileCoverFile(), 900);
                if (bmp != null) return bmp;
            }
            if (store.hasProfilePhoto()) {
                Bitmap bmp = ImageUtil.decodeSampled(
                        store.profilePhotoFile(), 720);
                if (bmp != null) return bmp;
            }
            if (host.themePhotoDisplay != null
                    && !host.themePhotoDisplay.isRecycled()) {
                return host.themePhotoDisplay;
            }
            if (store.hasThemePhoto()) {
                return ImageUtil.decodeSampled(store.themePhotoFile(), 720);
            }
        } catch (Exception ignored) { }
        return null;
    }

    static void show(MainActivity host, FrameLayout root, Store store) {
        showMode(host, root, store, StartScreenPolicy.MODE_OPEN, false);
    }

    /** Tela inicial como hub sustentado (nao so na abertura):
     *  camada sobre o submenu (Abas do app, painel ja aberto) ou
     *  base da navegacao (voltar da raiz, hero). O menu antigo em
     *  tela cheia fica so como camada interna de reordenar. */
    static void showHub(MainActivity host, FrameLayout root,
                        Store store, int mode, boolean startWithPanel) {
        if (host.splashShowing || root == null) return;
        showMode(host, root, store, mode, startWithPanel);
    }

    private static void showMode(MainActivity host, FrameLayout root,
                                 Store store, final int mode,
                                 boolean startWithPanel) {
        final boolean hub = mode != StartScreenPolicy.MODE_OPEN;
        host.startScreenMode = mode;
        host.splashShowing = true;
        host.startPanelOpen = false;
        host.startBackAction = null;
        try {
            FrameLayout splash = new FrameLayout(host);
            // ja nasce pronta e opaca no primeiro quadro (sem a
            // tela do app piscar antes da escolha)
            // fundo reflexivo mesclado, nao cor chapada
            splash.setBackground(UiChrome.reflectiveSurfaceBg(
                    host, Ui.BG, 0f, 255));
            splash.setClickable(true);
            splash.setFocusable(true);
            splash.setElevation(host.dp(
                    MenuNavigation.SPLASH_ELEVATION_DP));
            host.splashView = splash;
            host.splashBackdropView = null;
            host.splashVeil = null;

            Appearance.load(host);
            String nome = store.profileName == null ? ""
                    : store.profileName.trim();
            String foco = store.profileFocus == null ? ""
                    : store.profileFocus.trim();

            // forma dividida + picos de luz (fundo desfocado entra
            // atras dela quando a captura assenta)
            HeroView hero = new HeroView(host);
            hero.setTag("vc-start-hero");
            splash.addView(hero, new FrameLayout.LayoutParams(-1, -1));

            // capa maior no topo, gradiente solido -> transparente
            CoverView cover = new CoverView(host, decodeCover(host, store));
            cover.setTag("vc-start-cover");
            // capa de ponta a ponta, sem margem: e o fade das
            // bordas que a mescla com o fundo, nao um cartao
            FrameLayout.LayoutParams coverLp =
                    new FrameLayout.LayoutParams(-1, host.dp(340));
            coverLp.gravity = Gravity.TOP;
            coverLp.setMargins(0, 0, 0, 0);
            splash.addView(cover, coverLp);

            // desfoque das bordas da previa ATRAS das
            // ondulacoes, e as ondas ATRAS da previa: com a
            // previa aberta elas descem para a borda inferior
            // dela, visiveis pelo esmaecido dessa borda e
            // cobrindo o corte; sem previa, cobrem o recorte
            // da capa atras da foto/textos (ondas acima da capa e atras da foto/textos)
            PreviewEdgeBlurView previewEdgeBlur =
                    new PreviewEdgeBlurView(host);
            previewEdgeBlur.setTag("vc-wave-preview-edge-blur");
            previewEdgeBlur.setVisibility(View.GONE);
            previewEdgeBlur.setAlpha(0f);
            FrameLayout.LayoutParams edgeBlurLp =
                    new FrameLayout.LayoutParams(-1,
                            host.dp(340 + StartScreenPolicy
                                    .PREVIEW_EDGE_BLUR_EXTRA_DP));
            edgeBlurLp.gravity = Gravity.TOP;
            splash.addView(previewEdgeBlur, edgeBlurLp);
            WaveView waves = new WaveView(host);
            waves.setTag("vc-start-waves");
            splash.addView(waves,
                    new FrameLayout.LayoutParams(-1, -1));

            // previa da aba ocupando o espaco da capa
            // (VICTOR 001): nasce escondida; tocar/deslizar
            // no rodape mostra, tocar de novo expande
            TabPreviewView tabPreview = new TabPreviewView(host);
            tabPreview.setTag("vc-wave-tab-preview");
            tabPreview.setVisibility(View.GONE);
            tabPreview.setAlpha(0f);
            tabPreview.setBackground(UiChrome
                    .reflectiveSurfaceBg(host, Ui.SURFACE, 0f, 255));
            // sem recorte arredondado: e o esmaecido da
            // mascara que dissolve as bordas nas ondas e
            // no desfoque atras delas, sem corte desenhado
            // conteudo real da aba (retrato da tela viva)
            // preenchendo o espaco da capa, desfoque nas
            // bordas pela mascara da TabPreviewView
            ImageView previewShot = new ImageView(host);
            // matriz pelo topo: mesma escala da tela aberta,
            // a altura da previa recorta e a expansao revela
            // o resto da tela sem esticar nem saltar
            previewShot.setScaleType(
                    ImageView.ScaleType.MATRIX);
            previewShot.setVisibility(View.GONE);
            tabPreview.addView(previewShot,
                    new FrameLayout.LayoutParams(-1, -1));
            FrameLayout.LayoutParams previewLp =
                    new FrameLayout.LayoutParams(-1, host.dp(340));
            previewLp.gravity = Gravity.TOP;
            splash.addView(tabPreview, previewLp);
            // regresso de onde parou: previa inicial ja e a
            // aba de retorno, antes do primeiro sync do
            // rodape — senao ele selecionava a casinha,
            // rolava para o inicio e so depois voltava
            host.wavePreviewTab = MenuChromePolicy
                    .waveInitialPreviewTab(
                            MenuChromePolicy.waveFooter(
                                    Appearance.menuStyle),
                            host.waveReverseTab);
            host.wavePreviewAction = null;

            String versao = "";
            try {
                versao = "v" + host.getPackageManager()
                        .getPackageInfo(host.getPackageName(), 0).versionName;
            } catch (Exception ignored) { }
            TextView appName = host.text("VICTOR CRIA", 13.0f,
                    Ui.TEXT_DIM, true);
            // nome do app adaptativo ao fundo atras dele (capa/
            // imagem desfocada), recalculado quando a captura
            // do fundo assenta — nunca cinza fixo sumindo
            appName.setTag("vc-start-appname");
            appName.setTextColor(ColorUtil.dimText(
                    UiChrome.backgroundTint(host)));
            appName.setLetterSpacing(0.18f);
            FrameLayout.LayoutParams appLp =
                    new FrameLayout.LayoutParams(-2, -2);
            appLp.gravity = Gravity.TOP | Gravity.START;
            appLp.setMargins(host.dp(24), host.dp(14), 0, 0);
            splash.addView(appName, appLp);
            TextView versionText = host.text(versao, 12.0f,
                    Ui.TEXT_DIM, false);
            versionText.setTag("vc-start-version");
            versionText.setTextColor(ColorUtil.dimText(
                    UiChrome.backgroundTint(host)));
            FrameLayout.LayoutParams versionLp =
                    new FrameLayout.LayoutParams(-2, -2);
            versionLp.gravity = Gravity.TOP | Gravity.END;
            versionLp.setMargins(0, host.dp(14), host.dp(24), 0);
            splash.addView(versionText, versionLp);

            // foto de perfil quadrada de cantos arredondados, no
            // canto sobre a capa, sem moldura nenhuma
            FrameLayout photo = new FrameLayout(host);
            photo.setTag("vc-splash-photo");
            photo.setBackground(null);
            photo.setClipToOutline(true);
            photo.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View view,
                        Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(),
                            view.getHeight(), host.dp(28));
                }
            });
            TextView initial = host.text(nome.isEmpty() ? "?"
                    : nome.substring(0, 1).toUpperCase(Locale.ROOT),
                    48.0f, Ui.TEXT, true);
            initial.setGravity(17);
            photo.addView(initial, new FrameLayout.LayoutParams(-1, -1));
            ImageView photoImg = new ImageView(host);
            photoImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.addView(photoImg, new FrameLayout.LayoutParams(-1, -1));
            if (store.hasProfilePhoto()) {
                Bitmap bmp = ImageUtil.decodeSampled(
                        store.profilePhotoFile(), 384);
                if (bmp != null) {
                    photoImg.setImageBitmap(bmp);
                    initial.setVisibility(8);
                }
            }
            FrameLayout.LayoutParams photoLp =
                    new FrameLayout.LayoutParams(host.dp(112), host.dp(112));
            photoLp.gravity = Gravity.TOP | Gravity.START;
            photoLp.setMargins(host.dp(24), host.dp(300), 0, 0);
            splash.addView(photo, photoLp);

            // nome/foco na parte de baixo, na cor do tema
            LinearLayout who = new LinearLayout(host);
            who.setTag("vc-start-who");
            who.setOrientation(1);
            TextView userName = host.text(
                    nome.isEmpty() ? "Seu nome" : nome, 26.0f,
                    Ui.TEXT, true);
            who.addView(userName);
            if (!foco.isEmpty()) {
                TextView focusText = host.text(foco, 14.0f,
                        Ui.TEXT_DIM, false);
                focusText.setPadding(0, host.dp(4), host.dp(24), 0);
                who.addView(focusText);
            }
            java.text.SimpleDateFormat fmt =
                    new java.text.SimpleDateFormat(
                            "EEEE, d 'de' MMMM • HH:mm",
                            new Locale("pt", "BR"));
            TextView dateText = host.text(
                    fmt.format(new java.util.Date()), 12.0f,
                    Ui.TEXT_DIM, false);
            dateText.setPadding(0, host.dp(10), 0, 0);
            who.addView(dateText);
            if (Appearance.splashClock == 1) {
                java.text.SimpleDateFormat clockFmt =
                        new java.text.SimpleDateFormat("HH:mm",
                                new Locale("pt", "BR"));
                TextView clock = host.text(
                        clockFmt.format(new java.util.Date()), 44.0f,
                        Ui.TEXT, false);
                clock.setAlpha(0.55f);
                clock.setPadding(0, host.dp(8), 0, 0);
                who.addView(clock);
            }
            FrameLayout.LayoutParams whoLp =
                    new FrameLayout.LayoutParams(-1, -2);
            whoLp.gravity = Gravity.TOP | Gravity.START;
            whoLp.setMargins(host.dp(24), host.dp(428), host.dp(24), 0);
            splash.addView(who, whoLp);

            // ultimos acessos ocupando o espaco vazio da parte
            // de baixo (so icone e nome resumido, limite 4);
            // o painel, adicionado depois, cobre eles ao abrir
            LinearLayout heroRecents = new LinearLayout(host);
            heroRecents.setTag("vc-hero-recents");
            heroRecents.setOrientation(1);
            FrameLayout.LayoutParams recentsLp =
                    new FrameLayout.LayoutParams(-1, -2);
            recentsLp.gravity = Gravity.TOP | Gravity.START;
            recentsLp.setMargins(host.dp(24), host.dp(560),
                    host.dp(24), 0);
            splash.addView(heroRecents, recentsLp);

            // ---- painel de abas (desce de cima) ----
            PanelView panel = new PanelView(host);
            panel.setTag("vc-start-panel");
            panel.setVisibility(View.GONE);
            panel.setClickable(true);
            panel.setElevation(host.dp(6));
            LinearLayout panelBox = new LinearLayout(host);
            panelBox.setOrientation(1);
            panelBox.setPadding(host.dp(20), host.dp(24),
                    host.dp(20), host.dp(76));
            TextView panelTitle = host.text("Abas do app", 22.0f,
                    Ui.TEXT, true);
            panelTitle.setTag("vc-start-panel-title");
            panelBox.addView(panelTitle);
            TextView panelHint = host.text(
                    "Toque numa aba para entrar · ⤢ mostra os submenus",
                    12.0f, Ui.TEXT_DIM, false);
            panelHint.setTag("vc-start-panel-hint");
            panelHint.setPadding(0, host.dp(4), 0, host.dp(8));
            panelBox.addView(panelHint);
            ScrollView panelScroll = new ElasticScrollView(host);
            panelScroll.setVerticalScrollBarEnabled(false);
            LinearLayout grid = new LinearLayout(host);
            grid.setOrientation(1);
            panelScroll.addView(grid);
            panelBox.addView(panelScroll,
                    new LinearLayout.LayoutParams(-1, 0, 1f));
            // camada interna antiga so para reordenar as abas
            // (alca de 4s): o padrao de navegacao e este painel
            Button reorderChip = null;
            if (hub) {
                reorderChip = host.chip("≡  Reordenar abas", false);
                reorderChip.setContentDescription(
                        "Reordenar abas no menu interno");
                LinearLayout.LayoutParams reorderLp =
                        new LinearLayout.LayoutParams(-1, host.dp(48));
                reorderLp.topMargin = host.dp(8);
                panelBox.addView(reorderChip, reorderLp);
            }
            final Button reorderButton = reorderChip;
            panel.addView(panelBox, new FrameLayout.LayoutParams(-1, -1));
            FrameLayout.LayoutParams panelLp =
                    new FrameLayout.LayoutParams(-1, host.dp(640));
            panelLp.gravity = Gravity.TOP;
            splash.addView(panel, panelLp);

            // ---- rodape: loja | menu | backup ----
            LinearLayout footer = new LinearLayout(host);
            footer.setTag("vc-start-footer");
            footer.setOrientation(0);
            footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.setPadding(host.dp(18), host.dp(6),
                    host.dp(18), host.dp(14));
            footer.setElevation(host.dp(8));
            Button[] footerBtn = new Button[3];
            TextView[] footerLabel = new TextView[3];
            String[] heroIcons = {"🛍️", "☰", "💾"};
            String[] heroLabels = {"Loja de temas", "Menu", "Backup"};
            for (int i = 0; i < 3; i++) {
                LinearLayout cell = new LinearLayout(host);
                cell.setOrientation(1);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                Button btn = host.bigButton(heroIcons[i], i == 1);
                btn.setBackground(UiChrome.iconOnlyBg());
                btn.setElevation(0f);
                btn.setContentDescription(heroLabels[i]);
                footerBtn[i] = btn;
                // botoes grandes; o Menu, no centro, maior que
                // Loja/Backup (regra pura do rodape)
                cell.addView(btn, new LinearLayout.LayoutParams(
                        host.dp(StartScreenPolicy
                                .footerButtonWidthDp(i == 1)),
                        host.dp(StartScreenPolicy
                                .footerButtonHeightDp(i == 1))));
                TextView label = host.text(heroLabels[i],
                        i == 1 ? 13.0f : 12.0f,
                        Ui.TEXT_DIM, i == 1);
                label.setGravity(17);
                label.setTag("vc-start-footer-label");
                footerLabel[i] = label;
                cell.addView(label);
                footer.addView(cell,
                        new LinearLayout.LayoutParams(0, -2, 1f));
            }
            FrameLayout.LayoutParams footerLp =
                    new FrameLayout.LayoutParams(-1, -2);
            footerLp.gravity = Gravity.BOTTOM;
            splash.addView(footer, footerLp);

            root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
            splash.bringToFront();
            // VICTOR 001 substitui os 3 botoes do hero
            // (Loja/Menu/Backup) pelo rodape ondulado com
            // previa na capa; no estilo atual eles ficam
            if (MenuChromePolicy.waveFooter(
                    Appearance.menuStyle)) {
                footer.setVisibility(View.GONE);
            }
            WaveMenuBar.sync(host);

            final boolean[] dismissed = {false};
            final boolean[] previewHeightAnim = {false};
            final boolean[] panelOpen = {false};
            final int[] selected = {StartScreenPolicy.clampTab(
                    host.tab, TAB_NAMES.length,
                    MainActivity.TAB_PROFILE)};

            // posicoes pelo tamanho real (retrato/paisagem): capa
            // no topo, foto no canto sobre ela, nome na parte de
            // baixo e painel quase em tela cheia
            Runnable layoutStart = () -> {
                int h = splash.getHeight();
                if (h <= 0) return;
                boolean landscape = splash.getWidth() > h;
                int coverH = Math.round(h * (landscape ? 0.62f : 0.46f));
                // vista da capa mais alta que a imagem: o fade
                // do fim desce sobre a forma/ondas e mescla
                int coverViewH = Math.round(
                        h * (landscape ? 0.80f : 0.60f));
                coverLp.height = coverViewH;
                cover.setLayoutParams(coverLp);
                if (!previewHeightAnim[0]) {
                    previewLp.height = coverViewH;
                    tabPreview.setLayoutParams(previewLp);
                    edgeBlurLp.height = coverViewH + host.dp(
                            StartScreenPolicy
                                    .PREVIEW_EDGE_BLUR_EXTRA_DP);
                    previewEdgeBlur.setLayoutParams(edgeBlurLp);
                }
                // girar/redimensionar com a previa aberta: as
                // ondas acompanham a nova borda inferior dela
                if (!previewHeightAnim[0]
                        && tabPreview.getVisibility()
                                == View.VISIBLE
                        && host.wavePreviewTab >= 0) {
                    waves.setPreviewWaves(true,
                            (float) coverViewH / h, false, 0L);
                }
                cover.setImageFraction(
                        (float) coverH / coverViewH);
                int photoSize = host.dp(landscape ? 84 : 112);
                photoLp.width = photoSize;
                photoLp.height = photoSize;
                photoLp.topMargin = Math.max(host.dp(70),
                        coverH - photoSize / 2);
                photo.setLayoutParams(photoLp);
                whoLp.topMargin = landscape
                        ? photoLp.topMargin
                        : photoLp.topMargin + photoSize + host.dp(14);
                whoLp.leftMargin = landscape
                        ? host.dp(24) + photoSize + host.dp(18)
                        : host.dp(24);
                who.setLayoutParams(whoLp);
                // recentes logo abaixo de nome/foco/data, no
                // espaco vazio ate o rodape; sem espaco (paisagem
                // baixa) somem em vez de sobrepor rodape/nome
                int whoBottom = whoLp.topMargin
                        + Math.max(who.getHeight(), host.dp(96));
                int footerTop = h - host.dp(126);
                recentsLp.topMargin = whoBottom + host.dp(22);
                heroRecents.setVisibility(
                        heroRecents.getChildCount() > 0
                                && footerTop - recentsLp.topMargin
                                        >= host.dp(Math.min(88,
                                                Design.recentIconDp(
                                                        Appearance
                                                                .recentIconPercent))
                                                + 54)
                                ? View.VISIBLE : View.GONE);
                heroRecents.setLayoutParams(recentsLp);
                panelLp.height = StartScreenPolicy.panelHeightPx(h);
                panel.setLayoutParams(panelLp);
            };
            splash.addOnLayoutChangeListener(
                    (v, l, t, r, b, ol, ot, orr, ob) -> layoutStart.run());
            splash.post(layoutStart);

            Runnable refreshFooter = () -> {
                boolean open = panelOpen[0];
                // painel sem botao de voltar (gesto nativo
                // desce ao hero): celula esquerda vazia
                String[] icons = open
                        ? new String[]{"", "☰", "⤢"} : heroIcons;
                String[] labels = open
                        ? new String[]{"", "Menu", "Submenus"}
                        : heroLabels;
                for (int i = 0; i < 3; i++) {
                    UiChrome.applyAppIconRaw(host, footerBtn[i],
                            icons[i],
                            StartScreenPolicy.footerIconDp(i == 1),
                            Ui.BG);
                    footerBtn[i].setBackground(UiChrome.iconOnlyBg());
                    footerBtn[i].setContentDescription(labels[i]);
                    footerLabel[i].setText(labels[i]);
                    int vis = open && i == 0
                            ? View.INVISIBLE : View.VISIBLE;
                    footerBtn[i].setVisibility(vis);
                    footerLabel[i].setVisibility(vis);
                }
            };

            // grade de abas do painel, na ordem salva do menu
            Runnable[] refreshGrid = new Runnable[1];
            java.util.function.IntConsumer[] enterTab = {tab -> { }};
            refreshGrid[0] = () -> {
                grid.removeAllViews();
                java.util.List<Integer> order =
                        MainMenuViews.menuOrder(host);
                // altura de celula que cabe no painel inteiro:
                // a ultima fileira (Historico de links, rotulo
                // de duas linhas) nao nasce cortada nem na zona
                // de fade — regra pura, sem depender de rolar
                int screenHDp = Math.round(host.getResources()
                        .getDisplayMetrics().heightPixels
                        / host.getResources()
                                .getDisplayMetrics().density);
                int rows = (order.size() + 1) / 2;
                int screenWDp = Math.round(host.getResources()
                        .getDisplayMetrics().widthPixels
                        / host.getResources()
                                .getDisplayMetrics().density);
                int cellDp = StartScreenPolicy.panelCellHeightDp(
                        screenHDp, rows, hub,
                        Appearance.tabIconPercent, screenWDp);
                for (int i = 0; i < order.size(); i += 2) {
                    LinearLayout row = new LinearLayout(host);
                    row.setOrientation(0);
                    LinearLayout.LayoutParams rowLp =
                            new LinearLayout.LayoutParams(-1, -2);
                    rowLp.bottomMargin = host.dp(10);
                    row.setLayoutParams(rowLp);
                    for (int j = i; j < Math.min(i + 2, order.size()); j++) {
                        final int tab = order.get(j);
                        boolean sel = tab == selected[0];
                        Button item = host.bigButton(
                                (sel ? "✓ " : "") + TAB_NAMES[tab], sel);
                        UiChrome.capButtonIcon(host, item,
                                StartScreenPolicy.panelIconDp(
                                        Appearance.tabIconPercent,
                                        screenWDp));
                        item.setGravity(Gravity.CENTER);
                        item.setTextSize(14.0f);
                        item.setMaxLines(2);
                        item.setPadding(host.dp(10), host.dp(6),
                                host.dp(10), host.dp(6));
                        item.setMinHeight(host.dp(cellDp));
                        item.setContentDescription(
                                AppIcons.clean(TAB_NAMES[tab])
                                        + (sel ? ", selecionada" : ""));
                        item.setOnClickListener(v -> {
                            if (StartScreenPolicy.tapEntersTab(
                                    selected[0], tab)) {
                                enterTab[0].accept(tab);
                            } else {
                                selected[0] = tab;
                                refreshGrid[0].run();
                            }
                        });
                        LinearLayout.LayoutParams cell =
                                new LinearLayout.LayoutParams(
                                        0, host.dp(cellDp), 1f);
                        if (j == i) {
                            cell.rightMargin =
                                    host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                        }
                        item.setLayoutParams(cell);
                        row.addView(item);
                    }
                    if (order.size() - i == 1) {
                        View spacer = new View(host);
                        LinearLayout.LayoutParams cell =
                                new LinearLayout.LayoutParams(0, 1, 1f);
                        cell.leftMargin =
                                host.dp(ButtonLayoutStandard.ROW_GAP_DP);
                        spacer.setLayoutParams(cell);
                        row.addView(spacer);
                    }
                    grid.addView(row);
                }
            };

            Runnable closePanel = () -> {
                if (!panelOpen[0] || dismissed[0]) return;
                panelOpen[0] = false;
                host.startPanelOpen = false;
                refreshFooter.run();
                panel.animate().cancel();
                if (!TransitionAnim.enabled(host)) {
                    panel.setTranslationY(0f);
                    panel.setVisibility(View.GONE);
                    return;
                }
                float out = -Math.max(panel.getHeight(), host.dp(640));
                panel.animate().translationY(out)
                        .setDuration(Motion.duration(Motion.TAB_BASE_MS))
                        .setInterpolator(MotionCurves.IN)
                        .withEndAction(() -> {
                            if (!panelOpen[0]) {
                                panel.setVisibility(View.GONE);
                                panel.setTranslationY(0f);
                            }
                        }).start();
            };
            java.util.function.IntConsumer openPanel = tab -> {
                if (dismissed[0]) return;
                selected[0] = StartScreenPolicy.clampTab(tab,
                        TAB_NAMES.length, MainActivity.TAB_PROFILE);
                refreshGrid[0].run();
                if (panelOpen[0]) return;
                panelOpen[0] = true;
                host.startPanelOpen = true;
                refreshFooter.run();
                footer.bringToFront();
                panel.animate().cancel();
                // pose ANTES de ficar visivel: antes o post
                // deixava o painel um quadro assentado na tela
                // e so depois ele descia (piscada/fantasma)
                if (TransitionAnim.enabled(host)) {
                    panel.setTranslationY(-Math.max(
                            panel.getHeight(), panelLp.height));
                } else {
                    panel.setTranslationY(0f);
                }
                panel.setVisibility(View.VISIBLE);
                if (TransitionAnim.enabled(host)) {
                    // surge de cima para baixo, no relogio 1x,
                    // mesma curva de entrada das abas/submenus
                    panel.animate().translationY(0f)
                            .setDuration(Motion.duration(
                                    Motion.TAB_BASE_MS))
                            .setInterpolator(MotionCurves.OUT)
                            .start();
                }
            };

            // previa da aba no espaco da capa: conteudo real
            // resumido (contagens/miniaturas), mesma estetica
            // da capa; foto/nome do app esmaecem para nao
            // duplicar nem cobrir a previa
            final int[] previewToken = {0};
            final Runnable[] clearPreviewRef = {null};
            // UM relogio so (Motion.WAVE_SWITCH_MS, curva OUT):
            // previa, desfoque, ondas, capa/foto e o rodape
            // (WaveMenuBar.sync) comecam no mesmo quadro e
            // assentam juntos. A foto da aba NUNCA e tirada no
            // caminho da animacao: retrato em cache entra na
            // hora; sem cache, captura so depois de assentar
            // e as vizinhas sao pre-carregadas em repouso,
            // para a proxima deslizada ja nascer pronta.
            final android.animation.ValueAnimator[] previewAnim =
                    {null};
            java.util.function.IntConsumer showPreview = tab -> {
                if (dismissed[0] || !MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)) return;
                if (tab == MenuChromePolicy.WAVE_HOME) {
                    if (clearPreviewRef[0] != null) {
                        clearPreviewRef[0].run();
                    }
                    return;
                }
                boolean wasVisible = tabPreview.getVisibility()
                        == View.VISIBLE
                        && host.wavePreviewTab >= 0;
                int dir = tab >= host.wavePreviewTab ? 1 : -1;
                host.wavePreviewTab = tab;
                final int token = ++previewToken[0];
                java.util.function.Consumer<
                        android.graphics.Bitmap> setShot = bmp -> {
                    previewShot.setImageBitmap(bmp);
                    int vw = tabPreview.getWidth() > 0
                            ? tabPreview.getWidth()
                            : splash.getWidth();
                    if (vw > 0 && bmp.getWidth() > 0) {
                        android.graphics.Matrix m =
                                new android.graphics.Matrix();
                        float sc = (float) vw / bmp.getWidth();
                        m.setScale(sc, sc);
                        previewShot.setImageMatrix(m);
                    }
                    previewShot.setVisibility(View.VISIBLE);
                };
                // cadeia de recapturas ate assentar: capas de
                // pasta/PDF e miniaturas carregam async e uma
                // foto so aos 420ms pegava tudo vazio; o
                // retrato so vira assentado na ultima foto e
                // provisorio nunca encerra a captura
                Runnable recaptureChain = () -> {
                    long[] delays = tab == MainActivity.TAB_BOOKS
                            ? new long[]{300L, 900L, 1800L, 3000L}
                            : new long[]{300L, 800L, 1600L};
                    for (int i = 0; i < delays.length; i++) {
                        final boolean settled =
                                i == delays.length - 1;
                        tabPreview.postDelayed(() -> {
                            if (token != previewToken[0]
                                    || dismissed[0]
                                    || !host.splashShowing
                                    || host.wavePreviewTab
                                            != tab) return;
                            android.graphics.Bitmap again = host
                                    .recaptureLiveTabPreview(tab);
                            if (again == null
                                    || again.isRecycled()) return;
                            WaveMenuBar.cacheSnapshot(
                                    tab, again, settled);
                            setShot.accept(again);
                            previewEdgeBlur.setSource(again);
                        }, delays[i]);
                    }
                };
                // captura fora da animacao + cadeia ate as
                // miniaturas assentarem; tudo em cache
                Runnable capture = () -> {
                    if (token != previewToken[0]
                            || dismissed[0]) return;
                    android.graphics.Bitmap shot =
                            host.liveTabPreviewSnapshot(tab);
                    if (shot == null) {
                        shot = WaveMenuBar.snapshotFor(tab);
                    }
                    if (shot == null || shot.isRecycled()) {
                        previewShot.setVisibility(View.GONE);
                        previewShot.setImageBitmap(null);
                        previewEdgeBlur.clearSource();
                        return;
                    }
                    WaveMenuBar.cacheSnapshot(tab, shot);
                    setShot.accept(shot);
                    previewEdgeBlur.setSource(shot);
                    previewShot.setAlpha(0.60f);
                    previewShot.animate().alpha(1f)
                            .setDuration(Motion.duration(240L))
                            .setInterpolator(MotionCurves.OUT)
                            .start();
                    recaptureChain.run();
                };
                // vizinhas em repouso, uma por vez e so
                // assentadas no cache: fotografar a vizinha
                // na hora da montagem guardava capas vazias
                // para sempre (cache envenenado) e trocar a
                // aba viva atras invalidava as miniaturas da
                // previa em uso
                Runnable prefetchNeighbors = () -> {
                    java.util.List<Integer> order =
                            MainMenuViews.menuOrder(host);
                    int idx = order.indexOf(tab);
                    if (idx < 0) return;
                    java.util.List<Integer> queue =
                            new java.util.ArrayList<>();
                    // todas as abas por distancia: previa
                    // pronta na selecao, nao so vizinhas
                    java.util.List<Integer> near =
                            new java.util.ArrayList<>();
                    for (int d = 1; d < order.size(); d++) {
                        near.add(idx + d);
                        near.add(idx - d);
                    }
                    for (int ni : near) {
                        if (ni < 0 || ni >= order.size()) {
                            continue;
                        }
                        int nTab = order.get(ni);
                        if (!WaveMenuBar.snapshotSettled(nTab)) {
                            queue.add(nTab);
                        }
                    }
                    Runnable[] step = {null};
                    step[0] = () -> {
                        if (queue.isEmpty()
                                || token != previewToken[0]
                                || dismissed[0]
                                || !host.splashShowing
                                || host.wavePreviewTab != tab) {
                            return;
                        }
                        final int nTab = queue.remove(0);
                        android.graphics.Bitmap shot = host
                                .liveTabPreviewSnapshot(nTab);
                        if (shot != null) {
                            WaveMenuBar.cacheSnapshot(
                                    nTab, shot, false);
                        }
                        // espera as miniaturas da vizinha e
                        // fotografa assentada antes da proxima
                        tabPreview.postDelayed(() -> {
                            if (token != previewToken[0]
                                    || dismissed[0]
                                    || !host.splashShowing
                                    || host.wavePreviewTab
                                            != tab) return;
                            android.graphics.Bitmap again = host
                                    .recaptureLiveTabPreview(nTab);
                            if (again != null
                                    && !again.isRecycled()) {
                                WaveMenuBar.cacheSnapshot(
                                        nTab, again, true);
                            }
                            step[0].run();
                        }, nTab == MainActivity.TAB_BOOKS ? 1500L : 700L);
                    };
                    step[0].run();
                };
                android.graphics.Bitmap cached =
                        WaveMenuBar.snapshotFor(tab);
                boolean haveShot = cached != null
                        && !cached.isRecycled();
                long dur = Motion.duration(
                        Motion.WAVE_SWITCH_MS);
                float previewBottom = splash.getHeight() > 0
                        ? (float) previewLp.height
                                / splash.getHeight()
                        : 0.60f;
                tabPreview.setContentDescription(
                        "Prévia de " + TabLabels.tabName(tab)
                        + ". Toque de novo no ícone "
                        + "para entrar.");
                if (!TransitionAnim.enabled(host)) {
                    if (haveShot) {
                        setShot.accept(cached);
                        previewEdgeBlur.setSource(cached);
                        if (!WaveMenuBar.snapshotSettled(tab)) {
                            recaptureChain.run();
                        }
                    } else {
                        capture.run();
                    }
                    tabPreview.setVisibility(View.VISIBLE);
                    tabPreview.setAlpha(1f);
                    tabPreview.setTranslationX(0f);
                    tabPreview.setTranslationY(0f);
                    previewEdgeBlur.setVisibility(View.VISIBLE);
                    previewEdgeBlur.setAlpha(1f);
                    waves.setPreviewWaves(true, previewBottom,
                            false, 0L);
                    cover.setAlpha(0.12f);
                    photo.setAlpha(0f);
                    appName.setAlpha(0f);
                    versionText.setAlpha(0f);
                    WaveMenuBar.sync(host);
                    tabPreview.postDelayed(prefetchNeighbors,
                            350L);
                    return;
                }
                // rodape comeca junto, no mesmo quadro
                WaveMenuBar.sync(host);
                waves.setPreviewWaves(true, previewBottom,
                        true, dur);
                tabPreview.setVisibility(View.VISIBLE);
                previewEdgeBlur.setVisibility(View.VISIBLE);
                final float fromAlpha = wasVisible
                        ? tabPreview.getAlpha() : 0f;
                final float fromTx =
                        tabPreview.getTranslationX();
                final float fromTy = wasVisible
                        ? tabPreview.getTranslationY()
                        : host.dp(12);
                final float fromBlur =
                        previewEdgeBlur.getAlpha();
                final float fromCover = cover.getAlpha();
                final float fromPhoto = photo.getAlpha();
                final float fromName = appName.getAlpha();
                final float fromVer = versionText.getAlpha();
                final boolean[] swapped = {!haveShot};
                if (previewAnim[0] != null) {
                    previewAnim[0].cancel();
                }
                android.animation.ValueAnimator anim =
                        android.animation.ValueAnimator
                                .ofFloat(0f, 1f);
                previewAnim[0] = anim;
                anim.setDuration(dur);
                anim.setInterpolator(MotionCurves.OUT);
                anim.addUpdateListener(a -> {
                    float t = (Float) a.getAnimatedValue();
                    // troca do conteudo no fundo do mergulho
                    // de alfa: crossfade, sem corte seco
                    if (!swapped[0] && t >= 0.35f) {
                        swapped[0] = true;
                        setShot.accept(cached);
                        previewEdgeBlur.setSource(cached);
                    }
                    float alpha;
                    if (wasVisible) {
                        alpha = t < 0.35f
                                ? fromAlpha
                                        + (0.62f - fromAlpha)
                                                * (t / 0.35f)
                                : 0.62f + 0.38f
                                        * ((t - 0.35f) / 0.65f);
                    } else {
                        alpha = fromAlpha
                                + (1f - fromAlpha) * t;
                    }
                    tabPreview.setAlpha(alpha);
                    tabPreview.setTranslationX(fromTx * (1f - t)
                            + dir * host.dp(9)
                                    * (float) Math.sin(
                                            Math.PI * t));
                    tabPreview.setTranslationY(
                            fromTy * (1f - t));
                    previewEdgeBlur.setAlpha(fromBlur
                            + (1f - fromBlur) * t);
                    cover.setAlpha(fromCover
                            + (0.12f - fromCover) * t);
                    photo.setAlpha(fromPhoto * (1f - t));
                    appName.setAlpha(fromName * (1f - t));
                    versionText.setAlpha(fromVer * (1f - t));
                });
                anim.addListener(new android.animation
                        .AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(
                            android.animation.Animator a) {
                        if (token != previewToken[0]
                                || dismissed[0]) return;
                        tabPreview.setAlpha(1f);
                        tabPreview.setTranslationX(0f);
                        tabPreview.setTranslationY(0f);
                        if (!haveShot) {
                            capture.run();
                        } else if (!WaveMenuBar
                                .snapshotSettled(tab)) {
                            // retrato provisorio em cache nao
                            // encerra: recaptura ate assentar
                            recaptureChain.run();
                        }
                        // vizinhas so depois da cadeia da
                        // previa em uso progredir, para nao
                        // trocar a aba viva atras dela
                        tabPreview.postDelayed(
                                prefetchNeighbors, 350L);
                    }
                });
                anim.start();
            };

            Runnable clearPreview = () -> {
                if (host.wavePreviewTab < 0) return;
                host.wavePreviewTab = -1;
                final int clearToken = ++previewToken[0];
                long dur = Motion.duration(
                        Motion.WAVE_SWITCH_MS);
                if (!TransitionAnim.enabled(host)) {
                    host.restoreHomeBehindPreview();
                    tabPreview.setVisibility(View.GONE);
                    tabPreview.setAlpha(0f);
                    previewEdgeBlur.setVisibility(View.GONE);
                    previewEdgeBlur.setAlpha(0f);
                    waves.setPreviewWaves(false, 0f, false, 0L);
                    cover.setAlpha(1f);
                    photo.setAlpha(1f);
                    appName.setAlpha(1f);
                    versionText.setAlpha(1f);
                    WaveMenuBar.sync(host);
                    return;
                }
                WaveMenuBar.sync(host);
                waves.setPreviewWaves(false, 0f, true, dur);
                final float fromAlpha = tabPreview.getAlpha();
                final float fromTy =
                        tabPreview.getTranslationY();
                final float fromBlur =
                        previewEdgeBlur.getAlpha();
                final float fromCover = cover.getAlpha();
                final float fromPhoto = photo.getAlpha();
                final float fromName = appName.getAlpha();
                final float fromVer = versionText.getAlpha();
                if (previewAnim[0] != null) {
                    previewAnim[0].cancel();
                }
                android.animation.ValueAnimator anim =
                        android.animation.ValueAnimator
                                .ofFloat(0f, 1f);
                previewAnim[0] = anim;
                anim.setDuration(dur);
                anim.setInterpolator(MotionCurves.OUT);
                anim.addUpdateListener(a -> {
                    float t = (Float) a.getAnimatedValue();
                    tabPreview.setAlpha(fromAlpha * (1f - t));
                    tabPreview.setTranslationY(fromTy
                            + (host.dp(12) - fromTy) * t);
                    previewEdgeBlur.setAlpha(
                            fromBlur * (1f - t));
                    cover.setAlpha(fromCover
                            + (1f - fromCover) * t);
                    photo.setAlpha(fromPhoto
                            + (1f - fromPhoto) * t);
                    appName.setAlpha(fromName
                            + (1f - fromName) * t);
                    versionText.setAlpha(fromVer
                            + (1f - fromVer) * t);
                });
                anim.addListener(new android.animation
                        .AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(
                            android.animation.Animator a) {
                        if (clearToken != previewToken[0]) {
                            return;
                        }
                        tabPreview.setVisibility(View.GONE);
                        previewEdgeBlur.setVisibility(
                                View.GONE);
                        // remontar o Perfil atras do hero so
                        // depois de assentar: nao trava a saida
                        host.restoreHomeBehindPreview();
                    }
                });
                anim.start();
            };

            clearPreviewRef[0] = clearPreview;
            java.util.function.BiConsumer<Integer, Boolean> dismiss =
                    (tab, expand) -> {
                if (dismissed[0]) return;
                dismissed[0] = true;
                host.splashShowing = false;
                host.startPanelOpen = false;
                host.startBackAction = null;
                host.waveEnterTab = null;
                host.wavePreviewAction = null;
                host.wavePreviewTab = -1;
                splash.setClickable(false);
                splash.setFocusable(false);
                splash.setFocusableInTouchMode(false);
                for (Button b : footerBtn) b.setClickable(false);
                panel.setClickable(false);
                // hub sobre o submenu: a pilha do menu fecha
                // atras da tela inicial antes de entrar na aba
                if (hub) {
                    MainMenuViews.closeMainMenuImmediately(host);
                }
                // destino ja montado atras da abertura opaca; a
                // saida revela ele na transicao escolhida, sem
                // piscar e com a pilha tendo a home como raiz
                host.enterFromStartScreen(tab, expand);
                if (!hub && host.afterSplash != null) {
                    Runnable r = host.afterSplash;
                    host.afterSplash = null;
                    host.mainHandler.postDelayed(r, Motion.delay(450L));
                }
                Runnable removeSplash = () -> {
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent()).removeView(splash);
                    }
                    if (host.splashView == splash) {
                        host.splashView = null;
                        host.splashBackdropView = null;
                        host.splashVeil = null;
                    }
                };
                if (MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)
                        && TransitionAnim.enabled(host)
                        && tabPreview.getVisibility()
                                == View.VISIBLE
                        && tabPreview.getHeight() > 0) {
                    // VICTOR 001: a previa da capa EXPANDE
                    // para ocupar a tela inteira, revelando a
                    // aba ja montada atras; o resto do hero
                    // esmaece no mesmo relogio 1x
                    long dur = Motion.duration(
                            Motion.TAB_BASE_MS);
                    // expansao de verdade: a previa CRESCE em
                    // altura do espaco da capa ate preencher a
                    // tela inteira (antes era so scaleY, que
                    // esticava o desenho e nao ocupava a tela)
                    previewHeightAnim[0] = true;
                    final int fromH = tabPreview.getHeight();
                    final int toH = splash.getHeight();
                    final int prevW = tabPreview.getWidth();
                    tabPreview.animate().cancel();
                    tabPreview.setScaleY(1f);
                    // vista ja em tela cheia e o recorte
                    // revela: sem setLayoutParams (measure/
                    // layout da tela inteira) a cada quadro,
                    // que era o peso/dureza da expansao
                    previewLp.height = toH;
                    tabPreview.setLayoutParams(previewLp);
                    edgeBlurLp.height = toH + host.dp(
                            StartScreenPolicy
                                    .PREVIEW_EDGE_BLUR_EXTRA_DP);
                    previewEdgeBlur.setLayoutParams(edgeBlurLp);
                    android.animation.ValueAnimator expandAnim =
                            android.animation.ValueAnimator
                                    .ofFloat(0f, 1f);
                    expandAnim.setDuration(dur);
                    expandAnim.setInterpolator(MotionCurves.OUT);
                    expandAnim.addUpdateListener(a -> {
                        // easing unico (OUT): sem smoothstep
                        // por cima dessincronizando do resto
                        float t = (Float) a
                                .getAnimatedValue();
                        int curH = Math.round(fromH
                                + (toH - fromH) * t);
                        tabPreview.clipHeightPx = curH;
                        tabPreview.setClipBounds(
                                new android.graphics.Rect(
                                        0, 0, prevW, curH));
                        float fade = t < 0.85f ? 1f
                                : 1f - (t - 0.85f) / 0.15f;
                        tabPreview.setAlpha(fade);
                        // ondas atras da borda inferior e
                        // desfoque atras delas acompanham a
                        // expansao ate a tela inteira, em
                        // todas as abas, esmaecendo juntos
                        waves.trackPreviewBottom(toH > 0
                                ? (float) curH / toH : 1f);
                        waves.setAlpha(fade);
                        previewEdgeBlur.setClipBounds(
                                new android.graphics.Rect(0, 0,
                                        prevW, curH + host.dp(
                                                StartScreenPolicy
                                                .PREVIEW_EDGE_BLUR_EXTRA_DP)));
                        previewEdgeBlur.setAlpha(fade);
                    });
                    expandAnim.addListener(new android.animation
                            .AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(
                                android.animation.Animator a) {
                            previewHeightAnim[0] = false;
                            removeSplash.run();
                        }
                    });
                    expandAnim.start();
                    View[] rest = {cover, photo, who,
                            heroRecents, appName, versionText,
                            panel, hero, footer};
                    for (View v : rest) {
                        v.animate().cancel();
                        v.animate().alpha(0f).setDuration(dur)
                                .setInterpolator(
                                        MotionCurves.IN)
                                .start();
                    }
                } else if (MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)
                        && TransitionAnim.enabled(host)) {
                    // VICTOR 001: o que ha acima das ondulacoes
                    // desliza para baixo esmaecendo ate sumir,
                    // dando lugar a aba com o rodape ondulado
                    long dur = Motion.duration(Motion.TAB_BASE_MS);
                    View[] aboveWaves = {cover, photo, who,
                            heroRecents, appName, versionText,
                            panel, previewEdgeBlur};
                    for (View v : aboveWaves) {
                        v.animate().cancel();
                        v.animate().translationY(host.dp(140))
                                .alpha(0f).setDuration(dur)
                                .setInterpolator(MotionCurves.IN)
                                .start();
                    }
                    hero.animate().alpha(0f).setDuration(dur)
                            .setInterpolator(MotionCurves.IN).start();
                    waves.animate().translationY(host.dp(60))
                            .alpha(0f).setDuration(dur)
                            .setInterpolator(MotionCurves.IN).start();
                    footer.animate().translationY(host.dp(60))
                            .alpha(0f).setDuration(dur)
                            .setInterpolator(MotionCurves.IN).start();
                    splash.animate().alpha(0f).setDuration(dur)
                            .setInterpolator(MotionCurves.IN)
                            .withEndAction(removeSplash).start();
                } else {
                    TransitionAnim.applyExit(host, splash, -1,
                            false, removeSplash);
                }
            };
            enterTab[0] = tab -> dismiss.accept(tab, false);
            // rodape VICTOR 001 sobre o hero: 1o toque/
            // deslize previa na capa, 2o toque entra
            host.waveEnterTab = tab -> dismiss.accept(tab, false);
            host.wavePreviewAction = showPreview::accept;
            // pre-carga assentada de todas as abas ja na
            // abertura do hero, uma por vez em repouso:
            // previa pronta na selecao, sem carregar muito
            // depois nem envenenar o cache com capas vazias
            // capas de Livros aquecidas ja na abertura do
            // hero: previa pronta na selecao
            host.readerController.warmBookCovers();
            if (MenuChromePolicy.waveFooter(
                    Appearance.menuStyle)) {
                java.util.List<Integer> queue =
                        new java.util.ArrayList<>(
                                MainMenuViews.menuOrder(host));
                Runnable[] step = {null};
                step[0] = () -> {
                    if (dismissed[0] || !host.splashShowing
                            || host.wavePreviewTab >= 0) return;
                    while (!queue.isEmpty()
                            && WaveMenuBar.snapshotSettled(
                                    queue.get(0))) {
                        queue.remove(0);
                    }
                    if (queue.isEmpty()) return;
                    final int nTab = queue.remove(0);
                    android.graphics.Bitmap shot = host
                            .liveTabPreviewSnapshot(nTab);
                    if (shot != null) {
                        WaveMenuBar.cacheSnapshot(
                                nTab, shot, false);
                    }
                    splash.postDelayed(() -> {
                        if (dismissed[0]
                                || !host.splashShowing
                                || host.wavePreviewTab >= 0) {
                            return;
                        }
                        android.graphics.Bitmap again = host
                                .recaptureLiveTabPreview(nTab);
                        if (again != null
                                && !again.isRecycled()) {
                            WaveMenuBar.cacheSnapshot(
                                    nTab, again, true);
                        }
                        step[0].run();
                    }, nTab == MainActivity.TAB_BOOKS ? 1500L : 700L);
                };
                splash.postDelayed(step[0], 400L);
            }
            // reverso da expansao: voltando de uma aba, a
            // previa dela nasce ocupando a tela e ENCOLHE
            // ate o espaco da capa, pronta para selecionar
            // outra aba no rodape
            if (host.waveReverseTab >= 0
                    && MenuChromePolicy.waveFooter(
                            Appearance.menuStyle)) {
                final int reverseTab = host.waveReverseTab;
                host.waveReverseTab = -1;
                splash.post(() -> {
                    if (dismissed[0]) return;
                    showPreview.accept(reverseTab);
                    int fullH = splash.getHeight();
                    int coverH = Math.round(fullH
                            * (splash.getWidth() > fullH
                                    ? 0.80f : 0.60f));
                    if (!TransitionAnim.enabled(host)
                            || fullH <= 0) return;
                    previewLp.height = fullH;
                    tabPreview.setLayoutParams(previewLp);
                    tabPreview.animate().cancel();
                    tabPreview.setTranslationY(0f);
                    tabPreview.setAlpha(1f);
                    // reverso: ondas nascem atras da borda
                    // inferior ocupando a tela e SOBEM com
                    // ela ate a capa, desfoque atras delas —
                    // mesmo comportamento em todas as abas
                    waves.trackPreviewBottom(1f);
                    waves.setAlpha(1f);
                    previewEdgeBlur.animate().cancel();
                    previewEdgeBlur.setVisibility(View.VISIBLE);
                    previewEdgeBlur.setAlpha(1f);
                    edgeBlurLp.height = fullH + host.dp(
                            StartScreenPolicy
                                    .PREVIEW_EDGE_BLUR_EXTRA_DP);
                    previewEdgeBlur.setLayoutParams(edgeBlurLp);
                    android.animation.ValueAnimator shrink =
                            android.animation.ValueAnimator
                                    .ofFloat(0f, 1f);
                    previewHeightAnim[0] = true;
                    shrink.setDuration(Motion.duration(
                            Motion.TAB_BASE_MS));
                    shrink.setInterpolator(MotionCurves.OUT);
                    final int revW = tabPreview.getWidth();
                    shrink.addUpdateListener(an -> {
                        float t = (Float) an
                                .getAnimatedValue();
                        int curH = Math.round(fullH
                                + (coverH - fullH) * t);
                        tabPreview.clipHeightPx = curH;
                        tabPreview.setClipBounds(
                                new android.graphics.Rect(
                                        0, 0, revW, curH));
                        waves.trackPreviewBottom(
                                (float) curH / fullH);
                        previewEdgeBlur.setClipBounds(
                                new android.graphics.Rect(0, 0,
                                        revW, curH + host.dp(
                                                StartScreenPolicy
                                                .PREVIEW_EDGE_BLUR_EXTRA_DP)));
                    });
                    shrink.addListener(new android.animation
                            .AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(
                                android.animation.Animator a) {
                            previewHeightAnim[0] = false;
                            tabPreview.clipHeightPx = 0;
                            tabPreview.setClipBounds(null);
                            previewLp.height = coverH;
                            tabPreview.setLayoutParams(
                                    previewLp);
                            previewEdgeBlur.setClipBounds(null);
                            edgeBlurLp.height = coverH
                                    + host.dp(StartScreenPolicy
                                            .PREVIEW_EDGE_BLUR_EXTRA_DP);
                            previewEdgeBlur.setLayoutParams(
                                    edgeBlurLp);
                        }
                    });
                    shrink.start();
                });
            }

            // tocar num ultimo acesso: sai da tela inicial na
            // transicao escolhida e reabre o caminho, com a
            // home como raiz (voltar retorna um nivel a ela)
            java.util.function.Consumer<RecentAccess.Entry>
                    openRecent = entry -> {
                if (dismissed[0]) return;
                dismissed[0] = true;
                host.splashShowing = false;
                host.startPanelOpen = false;
                host.startBackAction = null;
                host.waveEnterTab = null;
                host.wavePreviewAction = null;
                host.wavePreviewTab = -1;
                splash.setClickable(false);
                splash.setFocusable(false);
                for (Button b : footerBtn) b.setClickable(false);
                panel.setClickable(false);
                if (hub) {
                    MainMenuViews.closeMainMenuImmediately(host);
                }
                host.homeMenuShownOnOpen = true;
                host.suppressNavPush = true;
                host.navStack.resetToHome(MainActivity.TAB_PROFILE);
                HomeRecents.open(host, entry);
                if (!hub && host.afterSplash != null) {
                    Runnable r = host.afterSplash;
                    host.afterSplash = null;
                    host.mainHandler.postDelayed(r,
                            Motion.delay(450L));
                }
                TransitionAnim.applyExit(host, splash, 1, false, () -> {
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent())
                                .removeView(splash);
                    }
                    if (host.splashView == splash) {
                        host.splashView = null;
                        host.splashBackdropView = null;
                        host.splashVeil = null;
                    }
                });
            };
            HomeRecents.fillHeroSection(host, heroRecents, openRecent);

            // voltar do hero no hub-camada: retorna ao acesso
            // anterior (submenu/tela) sem navegar nem mexer na
            // posicao onde parou
            Runnable returnToCurrent = () -> {
                if (dismissed[0]) return;
                dismissed[0] = true;
                host.splashShowing = false;
                host.startPanelOpen = false;
                host.startBackAction = null;
                host.waveEnterTab = null;
                host.wavePreviewAction = null;
                host.wavePreviewTab = -1;
                splash.setClickable(false);
                for (Button b : footerBtn) b.setClickable(false);
                panel.setClickable(false);
                TransitionAnim.applyExit(host, splash, -1, false, () -> {
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent())
                                .removeView(splash);
                    }
                    if (host.splashView == splash) {
                        host.splashView = null;
                        host.splashBackdropView = null;
                        host.splashVeil = null;
                    }
                });
            };
            // voltar do celular: painel aberto desce um nivel ao
            // hero; no hero vale o modo (abertura nao age atras
            // dela, camada retorna, base confirma a saida)
            host.startBackAction = () -> {
                if (host.wavePreviewTab >= 0) {
                    // voltar um nivel: previa sai, capa volta
                    clearPreview.run();
                    return;
                }
                if (panelOpen[0]) {
                    closePanel.run();
                    return;
                }
                int action = StartScreenPolicy.heroBackAction(mode);
                if (action == StartScreenPolicy.HERO_BACK_RETURN) {
                    returnToCurrent.run();
                } else if (action
                        == StartScreenPolicy.HERO_BACK_CONFIRM_EXIT) {
                    host.confirmExit();
                }
            };
            if (reorderButton != null) {
                reorderButton.setOnClickListener(v -> {
                    // menu antigo so como camada interna de
                    // reordenar: sai o hub sem navegar e ele abre
                    // por cima do acesso anterior
                    if (dismissed[0]) return;
                    dismissed[0] = true;
                    host.splashShowing = false;
                    host.startPanelOpen = false;
                    host.startBackAction = null;
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent())
                                .removeView(splash);
                    }
                    if (host.splashView == splash) {
                        host.splashView = null;
                        host.splashBackdropView = null;
                        host.splashVeil = null;
                    }
                    MainMenuViews.showMainMenu(host);
                });
            }

            footerBtn[0].setOnClickListener(v -> {
                if (MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)) {
                    // VICTOR 001: sem painel; entra direto
                    dismiss.accept(MainActivity.TAB_THEME_STORE,
                            false);
                } else if (!panelOpen[0]) {
                    openPanel.accept(MainActivity.TAB_THEME_STORE);
                }
            });
            footerBtn[1].setOnClickListener(v -> {
                // 1o toque abre as abas; 2o toque volta a tela
                // inicial (fecha o painel) — nunca entra na
                // aba selecionada (caia em Pastas sem pedir)
                if (MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)) {
                    // VICTOR 001: Menu desliza o hero para
                    // baixo e revela a aba com o rodape
                    dismiss.accept(selected[0], false);
                } else if (StartScreenPolicy.menuTapAction(
                        panelOpen[0])
                        == StartScreenPolicy.MENU_TAP_CLOSE_TO_HERO) {
                    closePanel.run();
                } else {
                    openPanel.accept(selected[0]);
                }
            });
            footerBtn[2].setOnClickListener(v -> {
                // Backup no hero entra direto nas opcoes de
                // backup; com o painel aberto vira Submenus
                if (StartScreenPolicy.backupTapAction(panelOpen[0])
                        == StartScreenPolicy.BACKUP_TAP_SUBMENUS) {
                    dismiss.accept(selected[0], true);
                } else {
                    dismiss.accept(MainActivity.TAB_BACKUP, false);
                }
            });

            refreshFooter.run();
            if (hub) {
                if (MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)
                        && TransitionAnim.enabled(host)) {
                    // VICTOR 001 reverso: o conteudo acima das
                    // ondulacoes sobe esmaecendo de volta
                    long dur = Motion.duration(Motion.TAB_BASE_MS);
                    View[] aboveWaves = {cover, photo, who,
                            heroRecents, appName, versionText};
                    splash.setAlpha(0f);
                    for (View v : aboveWaves) {
                        v.setTranslationY(host.dp(140));
                        v.setAlpha(0f);
                        v.animate().translationY(0f).alpha(1f)
                                .setDuration(dur)
                                .setInterpolator(MotionCurves.OUT)
                                .start();
                    }
                    waves.setTranslationY(host.dp(60));
                    waves.setAlpha(0f);
                    waves.animate().translationY(0f).alpha(1f)
                            .setDuration(dur)
                            .setInterpolator(MotionCurves.OUT).start();
                    footer.setTranslationY(host.dp(60));
                    footer.setAlpha(0f);
                    footer.animate().translationY(0f).alpha(1f)
                            .setDuration(dur)
                            .setInterpolator(MotionCurves.OUT).start();
                    splash.animate().alpha(1f).setDuration(dur)
                            .setInterpolator(MotionCurves.OUT).start();
                } else {
                    // hub entra na transicao escolhida sobre a
                    // tela atual, no mesmo relogio das abas
                    TransitionAnim.applyEnter(host, splash, 1, false);
                    if (startWithPanel
                            && !MenuChromePolicy.waveFooter(
                                    Appearance.menuStyle)) {
                        splash.post(() -> openPanel.accept(
                                selected[0]));
                    }
                }
            }

            // desfoque ja no primeiro quadro, como nos menus:
            // hub/painel captura a tela atual de forma sincrona
            // e barata; so a abertura do app (raiz ainda sem
            // layout) espera o primeiro layout atras da splash
            // opaca, e recaptura quando capa/foto assentam
            scheduleBackdrop(host, splash, dismissed, 0, false);
            if (!hub) {
                splash.postDelayed(() -> {
                    if (!dismissed[0]) {
                        scheduleBackdrop(host, splash, dismissed,
                                0, false);
                    }
                }, Motion.delay(550L));
            }
        } catch (Exception ignored) {
            // excecao no meio da montagem nao deixa a abertura
            // clicavel presa na tela nem a flag assentada vazando
            host.menuSettledOnce = false;
            if (host.splashView != null
                    && host.splashView.getParent() instanceof ViewGroup) {
                ((ViewGroup) host.splashView.getParent())
                        .removeView(host.splashView);
            }
            host.splashShowing = false;
            host.startPanelOpen = false;
            host.startBackAction = null;
            host.splashView = null;
            host.splashBackdropView = null;
            host.splashVeil = null;
            if (host.mainMenuOverlay != null) {
                host.mainMenuOverlay.setImportantForAccessibility(
                        View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            }
            if (!hub && host.afterSplash != null) {
                Runnable r = host.afterSplash;
                host.afterSplash = null;
                r.run();
            }
        }
    }


    /** Textos da tela inicial adaptativos ao fundo/ambiente:
     *  nome do app e versao sobre a capa/fundo desfocado,
     *  nome/foco/data, recentes e rodape sobre a forma da
     *  parte de baixo, titulo do painel sobre o painel —
     *  todos recalculados da cor real atras deles. */
    private static void recolorStartTexts(FrameLayout splash,
                                          int tint) {
        int topInk = ColorUtil.dimText(tint);
        View appName = splash.findViewWithTag("vc-start-appname");
        if (appName instanceof TextView) {
            ((TextView) appName).setTextColor(topInk);
        }
        View version = splash.findViewWithTag("vc-start-version");
        if (version instanceof TextView) {
            ((TextView) version).setTextColor(topInk);
        }
        int heroBg = FrostedGlass.blend(Ui.BG, tint, 0.35f);
        int ink = ColorUtil.contrastText(heroBg);
        int dim = ColorUtil.dimText(heroBg);
        View who = splash.findViewWithTag("vc-start-who");
        if (who instanceof LinearLayout) {
            LinearLayout box = (LinearLayout) who;
            for (int i = 0; i < box.getChildCount(); i++) {
                View child = box.getChildAt(i);
                if (child instanceof TextView) {
                    ((TextView) child).setTextColor(i == 0
                            ? ink : dim);
                }
            }
        }
        View recents = splash.findViewWithTag("vc-hero-recents");
        if (recents instanceof ViewGroup) {
            recolorRecents((ViewGroup) recents, ink, dim);
        }
        View footer = splash.findViewWithTag("vc-start-footer");
        if (footer instanceof ViewGroup) {
            recolorFooterLabels((ViewGroup) footer, dim);
        }
        int panelBg = FrostedGlass.blend(Ui.SURFACE, tint, 0.30f);
        View title = splash.findViewWithTag("vc-start-panel-title");
        if (title instanceof TextView) {
            ((TextView) title).setTextColor(
                    ColorUtil.contrastText(panelBg));
        }
        View hint = splash.findViewWithTag("vc-start-panel-hint");
        if (hint instanceof TextView) {
            ((TextView) hint).setTextColor(
                    ColorUtil.dimText(panelBg));
        }
    }

    private static void recolorRecents(ViewGroup group,
                                       int ink, int dim) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTextColor(
                        "vc-hero-recents-title".equals(child.getTag())
                                ? dim : ink);
            } else if (child instanceof ViewGroup) {
                recolorRecents((ViewGroup) child, ink, dim);
            }
        }
    }

    private static void recolorFooterLabels(ViewGroup group,
                                            int dim) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView
                    && "vc-start-footer-label".equals(
                            child.getTag())) {
                ((TextView) child).setTextColor(dim);
            } else if (child instanceof ViewGroup) {
                recolorFooterLabels((ViewGroup) child, dim);
            }
        }
    }

    /** Recaptura o fundo apos girar/redimensionar com a abertura
     *  na tela: home atual remontada atras dela, fundo novo. */
    static void refreshBackdrop(MainActivity host) {
        FrameLayout splash = host.splashView;
        if (!host.splashShowing || splash == null
                || splash.getParent() == null) {
            return;
        }
        scheduleBackdrop(host, splash, new boolean[]{false}, 0, false);
    }

    private static void scheduleBackdrop(MainActivity host,
                                         FrameLayout splash,
                                         boolean[] dismissed,
                                         int attempt,
                                         boolean animateIn) {
        if (dismissed[0] || !host.splashShowing
                || host.splashView != splash) {
            return;
        }
        // abertura monta a home atras; hub captura a tela atual
        // como esta, sem navegar por baixo dele
        if (host.startScreenMode == StartScreenPolicy.MODE_OPEN) {
            host.prepareHomeMenuBehindSplash();
        }
        // sincrono primeiro: raiz ja com layout (hub, painel,
        // girar) desfoca no mesmo quadro, sem atraso nenhum
        if (captureBackdrop(host, splash, dismissed, attempt,
                animateIn)) {
            return;
        }
        android.view.ViewTreeObserver observer =
                host.root == null ? null : host.root.getViewTreeObserver();
        if (observer != null && observer.isAlive()) {
            final boolean[] captured = {false};
            android.view.ViewTreeObserver.OnGlobalLayoutListener listener =
                    new android.view.ViewTreeObserver
                            .OnGlobalLayoutListener() {
                        @Override public void onGlobalLayout() {
                            if (captured[0]) return;
                            captured[0] = true;
                            android.view.ViewTreeObserver current =
                                    host.root == null ? null
                                            : host.root.getViewTreeObserver();
                            if (current != null && current.isAlive()) {
                                current.removeOnGlobalLayoutListener(this);
                            }
                            captureBackdrop(host, splash, dismissed,
                                    attempt, animateIn);
                        }
                    };
            observer.addOnGlobalLayoutListener(listener);
            splash.postDelayed(() -> {
                if (captured[0]) return;
                captured[0] = true;
                android.view.ViewTreeObserver current =
                        host.root == null ? null
                                : host.root.getViewTreeObserver();
                if (current != null && current.isAlive()) {
                    current.removeOnGlobalLayoutListener(listener);
                }
                captureBackdrop(host, splash, dismissed, attempt,
                        animateIn);
            }, Motion.delay(140L));
        } else {
            splash.post(() -> captureBackdrop(host, splash, dismissed,
                    attempt, animateIn));
        }
    }

    private static boolean captureBackdrop(MainActivity host,
                                        FrameLayout splash,
                                        boolean[] dismissed,
                                        int attempt,
                                        boolean animateIn) {
        if (dismissed[0] || !host.splashShowing
                || host.splashView != splash) {
            return true; // nada a capturar: nao agenda de novo
        }
        boolean hub = host.startScreenMode
                != StartScreenPolicy.MODE_OPEN;
        // sobre site nao captura a WebView (travava): veu tingido
        // pelo fundo do tema, como no menu
        Bitmap backdrop = hub && host.socialWebOpen ? null
                : hub ? host.captureBlurredBackdrop()
                : host.captureSplashBackdrop();
        if (backdrop == null) {
            if (hub && host.socialWebOpen) {
                int tint = FrostedGlass.tintFor(
                        UiChrome.backgroundTint(host), Ui.BG);
                View veil = host.splashVeil;
                if (veil == null || veil.getParent() != splash) {
                    veil = new View(host);
                    splash.addView(veil, 0,
                            new FrameLayout.LayoutParams(-1, -1));
                    host.splashVeil = veil;
                }
                veil.setBackgroundColor(FrostedGlass.withAlpha(tint,
                        FrostedGlass.SPLASH_VEIL_ALPHA));
                View hero = splash.findViewWithTag("vc-start-hero");
                if (hero instanceof HeroView) {
                    ((HeroView) hero).setTint(tint);
                }
                View panel = splash.findViewWithTag("vc-start-panel");
                if (panel instanceof PanelView) {
                    ((PanelView) panel).setTint(tint);
                }
                recolorStartTexts(splash, tint);
                return true;
            }
            if (attempt < 12) {
                splash.postDelayed(() -> scheduleBackdrop(host, splash,
                        dismissed, attempt + 1, animateIn),
                        Motion.delay(60L));
            }
            return false;
        }
        BlurUtil.boxBlur(backdrop, 3);
        ImageView backdropView = host.splashBackdropView;
        if (backdropView == null || backdropView.getParent() != splash) {
            backdropView = new ImageView(host);
            backdropView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            backdropView.setAlpha(1f);
            // atras do hero/capa/foto: e a imagem escolhida como
            // fundo do app, desfocada, que a capa revela ao
            // esmaecer para a direita
            splash.addView(backdropView, 0,
                    new FrameLayout.LayoutParams(-1, -1));
            host.splashBackdropView = backdropView;
        }
        android.graphics.drawable.Drawable old =
                backdropView.getDrawable();
        backdropView.setImageBitmap(backdrop);
        if (old instanceof android.graphics.drawable.BitmapDrawable) {
            Bitmap oldBmp =
                    ((android.graphics.drawable.BitmapDrawable) old)
                            .getBitmap();
            if (oldBmp != null && oldBmp != backdrop
                    && !oldBmp.isRecycled()) {
                oldBmp.recycle();
            }
        }
        int avg = BlurUtil.averageColor(backdrop, Ui.BG);
        int tint = FrostedGlass.tintFor(avg, Ui.BG);
        View veil = host.splashVeil;
        if (veil == null || veil.getParent() != splash) {
            veil = new View(host);
            veil.setAlpha(1f);
            splash.addView(veil, 1, new FrameLayout.LayoutParams(-1, -1));
            host.splashVeil = veil;
        }
        veil.setBackgroundColor(FrostedGlass.withAlpha(tint,
                FrostedGlass.SPLASH_VEIL_ALPHA));
        View hero = splash.findViewWithTag("vc-start-hero");
        if (hero instanceof HeroView) {
            ((HeroView) hero).setTint(tint);
        }
        View panel = splash.findViewWithTag("vc-start-panel");
        if (panel instanceof PanelView) {
            ((PanelView) panel).setTint(tint);
        }
        recolorStartTexts(splash, tint);
        View photoBox = splash.findViewWithTag("vc-splash-photo");
        if (photoBox instanceof FrameLayout
                && ((FrameLayout) photoBox).getChildCount() > 0) {
            View initialView = ((FrameLayout) photoBox).getChildAt(0);
            if (initialView instanceof TextView) {
                ((TextView) initialView).setTextColor(
                        ColorUtil.contrastText(tint));
            }
        }
        // desfoque e veu em alpha cheio desde o primeiro
        // quadro (esmaecer de 0 a 1 era o blur chegando
        // atrasado); quem anima e o hub/painel na transicao
        backdropView.animate().cancel();
        backdropView.setAlpha(1f);
        veil.animate().cancel();
        veil.setAlpha(1f);
        return true;
    }
}
