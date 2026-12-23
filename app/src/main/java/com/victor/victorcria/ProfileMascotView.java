package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/**
 * Desenha um mascote de perfil (ver ProfileMascots) por código,
 * sobre fundo branco, animando o ciclo acolhedor: olha para os
 * lados, sorri, dá tchau e pisca um olho de forma sacana.
 *
 * Cenas: no avatar, o ciclo acolhedor; na abertura, dando um
 * oi acenando com balãozinho; na saída, chorando dando tchau.
 *
 * Sem consumo em segundo plano: o relógio só anda com a vista
 * anexada, visível e o app em primeiro plano — onPause para
 * todas (stopAll) e onResume retoma as que continuam na tela.
 * Com acessibilidade ligada ou animações reduzidas do sistema,
 * o personagem fica parado sorrindo, de propósito.
 */
final class ProfileMascotView extends View {
    private final MainActivity host;
    private String mascotId;
    private long startedAt = 0L;
    private boolean inSplash = false;
    private int mode = ProfileMascots.MODE_CYCLE;
    private boolean running = false;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            if (!canAnimateNow()) {
                // escondida (tela retida/menu atrás da splash):
                // não desenha nem gasta o ciclo, só reconfere
                // em primeiro plano, sem acordar o aparelho
                if (host.appForeground) postDelayed(this, 900L);
                else running = false;
                return;
            }
            invalidate();
            postDelayed(this, 40L);
        }
    };

    ProfileMascotView(MainActivity host, String mascotId) {
        super(host);
        this.host = host;
        this.mascotId = ProfileMascots.normalize(mascotId);
        setContentDescription(host.accessibilityOn()
                ? "Mascote de perfil " + ProfileMascots.nameFor(this.mascotId)
                : null);
    }

    void setMascotId(String id) {
        this.mascotId = ProfileMascots.normalize(id);
        invalidate();
    }

    String mascotId() { return mascotId; }

    /** Na tela de abertura o mascote é a própria espera: anima
     *  mesmo com a splash na frente (o menu atrás, não). */
    void setInSplash(boolean inSplash) { this.inSplash = inSplash; }

    /** Cena: ciclo do avatar, oi da entrada ou tchau da saída. */
    void setMode(int mode) {
        this.mode = mode;
        startedAt = SystemClock.uptimeMillis();
        invalidate();
    }

    /** Desloca a fase do ciclo (grade da loja não sincroniza). */
    void setPhaseOffsetMs(long offsetMs) {
        startedAt = SystemClock.uptimeMillis() - offsetMs;
    }

    /** Segundo plano: para todas, nenhum callback sobrevive. */
    static void stopAll(MainActivity host) {
        for (ProfileMascotView v
                : new java.util.ArrayList<>(host.profileMascotViews)) {
            v.stop();
        }
    }

    /** Voltou ao primeiro plano: retoma as que estão na tela. */
    static void resumeAll(MainActivity host) {
        for (ProfileMascotView v
                : new java.util.ArrayList<>(host.profileMascotViews)) {
            if (v.isAttachedToWindow()) v.start();
            else host.profileMascotViews.remove(v);
        }
    }

    private boolean canAnimateNow() {
        return host.appForeground && isAttachedToWindow() && isShown()
                && !host.accessibilityOn() && !host.animationsReduced()
                && (inSplash || !host.splashShowing);
    }

    private void start() {
        if (running) return;
        running = true;
        if (startedAt == 0L) startedAt = SystemClock.uptimeMillis();
        removeCallbacks(tick);
        post(tick);
    }

    private void stop() {
        running = false;
        removeCallbacks(tick);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!host.profileMascotViews.contains(this)) {
            host.profileMascotViews.add(this);
        }
        start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        host.profileMascotViews.remove(this);
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(View changedView,
                                                 int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && isAttachedToWindow()) start();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        // fundo branco do mascote de perfil (o pai recorta em
        // círculo/cartão arredondado)
        canvas.drawColor(Color.WHITE);
        float[] pose = canAnimateNow()
                ? ProfileMascots.poseAt(
                        SystemClock.uptimeMillis() - startedAt, mode)
                : ProfileMascots.stillPose(mode);
        float s = Math.min(w, h);
        canvas.save();
        canvas.translate((w - s) / 2f, (h - s) / 2f);
        canvas.scale(s / 100f, s / 100f);
        // sombra macia no chão, sem pesar
        fill(0x14000000);
        oval(canvas, 50, 90, 26, 4.5f);
        canvas.translate(0, pose[ProfileMascots.POSE_BOB] * 100f);
        canvas.rotate(pose[ProfileMascots.POSE_TILT], 50, 62);
        drawCharacter(canvas, pose);
        drawTears(canvas, pose);
        canvas.restore();
        // balãozinho fora da inclinação, sempre legível
        canvas.save();
        canvas.translate((w - s) / 2f, (h - s) / 2f);
        canvas.scale(s / 100f, s / 100f);
        drawBubble(canvas, pose);
        canvas.restore();
    }

    // ---- desenho dos personagens (grade 0..100) ----

    private void drawCharacter(Canvas c, float[] pose) {
        switch (mascotId) {
            case "cachorrinho": drawDog(c, pose); break;
            case "panda": drawPanda(c, pose); break;
            case "capivara": drawCapybara(c, pose); break;
            case "gatinho": drawCat(c, pose); break;
            case "sapinho": drawFrog(c, pose); break;
            case "corujinha": drawOwl(c, pose); break;
            case "raposinha": drawFox(c, pose); break;
            case "fantasma":
            default: drawGhost(c, pose); break;
        }
    }

    private void drawGhost(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFDDE6FF, 0xFFB9C8F2);
        path.reset();
        path.moveTo(22, 86);
        path.lineTo(22, 50);
        path.cubicTo(22, 30, 34, 16, 50, 16);
        path.cubicTo(66, 16, 78, 30, 78, 50);
        path.lineTo(78, 86);
        // barra ondulada do fantasminha
        path.cubicTo(72, 79, 66, 79, 61, 86);
        path.cubicTo(56, 79, 50, 79, 45, 86);
        path.cubicTo(40, 79, 34, 79, 28, 86);
        path.cubicTo(25, 82, 23, 84, 22, 86);
        path.close();
        fill(0xFFF2F6FF);
        c.drawPath(path, paint);
        stroke(0xFFB9C8F2, 2.2f);
        c.drawPath(path, paint);
        // bracinho esquerdo
        stroke(0xFFDDE6FF, 7f);
        line(c, 24, 62, 15, 70);
        face(c, pose, 50, 46, 11, 3.4f, 60, 13, 0xFF33415E);
        cheeks(c, 33, 57, 67, 57);
    }

    private void drawDog(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFE8B06E, 0xFFC9853E);
        // orelhas caídas
        fill(0xFF9A5B2E);
        rotatedOval(c, 24, 46, 9, 20, 14);
        rotatedOval(c, 76, 46, 9, 20, -14);
        fill(0xFFF0BE7E);
        oval(c, 50, 52, 30, 29);
        // focinho claro
        fill(0xFFFFF3DC);
        oval(c, 50, 66, 16, 12);
        face(c, pose, 50, 46, 12, 3.6f, 70, 12, 0xFF3A2A1A);
        // nariz + linguinha no sorrisão
        fill(0xFF4A2E20);
        oval(c, 50, 61, 5.5f, 4f);
        if (pose[ProfileMascots.POSE_SMILE] > 0.75f) {
            fill(0xFFFF9DB0);
            roundRect(c, 45.5f, 71, 54.5f, 80, 4.5f);
        }
        cheeks(c, 31, 60, 69, 60);
        // manchinha na testa
        fill(0x33FFFFFF);
        oval(c, 50, 30, 8, 5);
    }

    private void drawPanda(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFF3A3A42, 0xFF23232A);
        fill(0xFF2B2B33);
        circle(c, 27, 27, 11);
        circle(c, 73, 27, 11);
        fill(0xFF55555F);
        circle(c, 27, 27, 5.5f);
        circle(c, 73, 27, 5.5f);
        fill(0xFFFFFFFF);
        oval(c, 50, 53, 31, 30);
        stroke(0xFFE4E4EA, 2f);
        ovalStroke(c, 50, 53, 31, 30);
        // manchas dos olhos, inclinadas de leve
        fill(0xFF2B2B33);
        rotatedOval(c, 38, 47, 7.5f, 10, -18);
        rotatedOval(c, 62, 47, 7.5f, 10, 18);
        pandaEyes(c, pose);
        fill(0xFF2B2B33);
        oval(c, 50, 61, 4.5f, 3.2f);
        mouth(c, pose, 50, 67, 11, 0xFF2B2B33);
        cheeks(c, 30, 61, 70, 61);
    }

    private void drawCapybara(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFB07B4F, 0xFF8A5A34);
        fill(0xFF8A5A34);
        circle(c, 30, 26, 7);
        circle(c, 70, 26, 7);
        fill(0xFFD9A878);
        circle(c, 30, 26, 3.5f);
        circle(c, 70, 26, 3.5f);
        // cabeça larga e tranquila
        fill(0xFFC08A55);
        roundRect(c, 18, 24, 82, 84, 24);
        // focinho rombudo mais claro
        fill(0xFFD9A878);
        roundRect(c, 33, 56, 67, 82, 14);
        face(c, pose, 50, 44, 13, 3.2f, 74, 10, 0xFF3A2818);
        fill(0xFF6E4525);
        oval(c, 43, 64, 2.6f, 3.4f);
        oval(c, 57, 64, 2.6f, 3.4f);
        // dentinhos discretos no sorriso
        if (pose[ProfileMascots.POSE_SMILE] > 0.6f) {
            fill(0xFFFFFFFF);
            roundRect(c, 47, 74, 53, 79, 1.5f);
        }
        cheeks(c, 27, 58, 73, 58);
    }

    private void drawCat(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFF2A65A, 0xFFD97F35);
        // orelhas triangulares
        fill(0xFFF2A65A);
        triangle(c, 26, 34, 30, 12, 46, 26);
        triangle(c, 74, 34, 70, 12, 54, 26);
        fill(0xFFFFC7D1);
        triangle(c, 31, 29, 33, 18, 42, 25);
        triangle(c, 69, 29, 67, 18, 58, 25);
        fill(0xFFF7B267);
        oval(c, 50, 54, 30, 28);
        // listrinhas da testa
        stroke(0xFFD97F35, 2.6f);
        line(c, 42, 30, 42, 36);
        line(c, 50, 28, 50, 35);
        line(c, 58, 30, 58, 36);
        face(c, pose, 50, 50, 12, 3.6f, 68, 11, 0xFF3A2A1A);
        fill(0xFFFF8FA3);
        triangle(c, 46.5f, 60, 53.5f, 60, 50, 64);
        // bigodes
        stroke(0xFFB9A08C, 1.6f);
        line(c, 18, 62, 32, 64);
        line(c, 19, 69, 32, 68);
        line(c, 82, 62, 68, 64);
        line(c, 81, 69, 68, 68);
        cheeks(c, 30, 63, 70, 63);
    }

    private void drawFrog(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFF7FC96B, 0xFF57A047);
        fill(0xFF8FD67E);
        oval(c, 50, 58, 32, 27);
        // barriga clara
        fill(0xFFEAF7D8);
        oval(c, 50, 72, 18, 13);
        // olhos em montinhos no topo
        fill(0xFF8FD67E);
        circle(c, 35, 34, 11);
        circle(c, 65, 34, 11);
        frogEye(c, pose, 35, false);
        frogEye(c, pose, 65, true);
        fill(0xFF57A047);
        circle(c, 45, 52, 1.6f);
        circle(c, 55, 52, 1.6f);
        mouth(c, pose, 50, 58, 22, 0xFF2F5D28);
        cheeks(c, 27, 60, 73, 60);
    }

    private void drawOwl(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFF4FA8A0, 0xFF357A74);
        // tufos
        fill(0xFF357A74);
        triangle(c, 28, 30, 24, 12, 42, 22);
        triangle(c, 72, 30, 76, 12, 58, 22);
        fill(0xFF5FB8AF);
        oval(c, 50, 54, 30, 34);
        // barriga
        fill(0xFFFFF3DC);
        oval(c, 50, 70, 17, 16);
        stroke(0xFFE8D3AC, 2f);
        arc(c, 42, 64, 50, 72, 20, 140);
        arc(c, 50, 64, 58, 72, 20, 140);
        // discos dos olhos
        fill(0xFFFFFFFF);
        circle(c, 38, 44, 11);
        circle(c, 62, 44, 11);
        owlEye(c, pose, 38, false);
        owlEye(c, pose, 62, true);
        // biquinho
        fill(0xFFF2A65A);
        triangle(c, 45, 54, 55, 54, 50, 61);
        mouth(c, pose, 50, 64, 8, 0xFF8A5A34);
        cheeks(c, 27, 56, 73, 56);
    }

    private void drawFox(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFF08A3C, 0xFFC96A24);
        fill(0xFFF08A3C);
        triangle(c, 24, 36, 26, 10, 46, 24);
        triangle(c, 76, 36, 74, 10, 54, 24);
        fill(0xFF5A3A28);
        triangle(c, 26.5f, 24, 26, 10, 36, 17);
        triangle(c, 73.5f, 24, 74, 10, 64, 17);
        fill(0xFFFFC7D1);
        triangle(c, 30, 29, 31, 18, 41, 24);
        triangle(c, 70, 29, 69, 18, 59, 24);
        fill(0xFFF59A4B);
        oval(c, 50, 54, 30, 28);
        // bochechas/focinho brancos
        fill(0xFFFFFFFF);
        oval(c, 36, 68, 13, 11);
        oval(c, 64, 68, 13, 11);
        oval(c, 50, 70, 12, 10);
        face(c, pose, 50, 48, 12, 3.6f, 72, 11, 0xFF3A2415);
        fill(0xFF3A2415);
        oval(c, 50, 64, 5, 3.8f);
        cheeks(c, 28, 60, 72, 60);
    }

    // ---- rosto compartilhado ----

    private void face(Canvas c, float[] pose, float cx, float eyeY,
                      float eyeDx, float eyeR, float mouthY,
                      float mouthW, int dark) {
        eye(c, pose, cx - eyeDx, eyeY, eyeR, dark, false);
        eye(c, pose, cx + eyeDx, eyeY, eyeR, dark, true);
        if (pose[ProfileMascots.POSE_SAD] > 0.3f) {
            // sobrancelhas de choro: sobem pro meio
            stroke(dark, 2.2f);
            float lift = 2.5f * pose[ProfileMascots.POSE_SAD];
            line(c, cx - eyeDx - eyeR, eyeY - eyeR - 2f,
                    cx - eyeDx + eyeR, eyeY - eyeR - 2f - lift);
            line(c, cx + eyeDx + eyeR, eyeY - eyeR - 2f,
                    cx + eyeDx - eyeR, eyeY - eyeR - 2f - lift);
        }
        mouth(c, pose, cx, mouthY, mouthW, dark);
    }

    private void eye(Canvas c, float[] pose, float cx, float cy,
                     float r, int dark, boolean right) {
        float closed = Math.max(pose[ProfileMascots.POSE_BLINK],
                right ? pose[ProfileMascots.POSE_WINK] : 0f);
        if (closed > 0.55f) {
            // pálpebra fechada: arco feliz (piscada sacana)
            stroke(dark, 2.6f);
            arc(c, cx - r, cy - r * 0.7f, cx + r, cy + r * 0.9f,
                    15, 150);
            return;
        }
        float gx = pose[ProfileMascots.POSE_GAZE_X] * r * 0.55f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * r * 0.4f;
        float squash = 1f - 0.75f * closed;
        fill(dark);
        oval(c, cx + gx, cy + gy, r * 0.78f, r * squash);
        fill(Color.WHITE);
        circle(c, cx + gx - r * 0.25f, cy + gy - r * 0.35f * squash,
                r * 0.28f);
    }

    private void pandaEyes(Canvas c, float[] pose) {
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 1.8f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.2f;
        float blink = pose[ProfileMascots.POSE_BLINK];
        float wink = pose[ProfileMascots.POSE_WINK];
        fill(Color.WHITE);
        if (blink <= 0.55f) circle(c, 38 + gx, 47 + gy, 2.6f);
        if (blink <= 0.55f && wink <= 0.55f) {
            circle(c, 62 + gx, 47 + gy, 2.6f);
        }
        if (wink > 0.55f) {
            stroke(Color.WHITE, 2.2f);
            arc(c, 58.5f, 45, 65.5f, 49.5f, 15, 150);
        }
    }

    private void frogEye(Canvas c, float[] pose, float cx,
                         boolean right) {
        float closed = Math.max(pose[ProfileMascots.POSE_BLINK],
                right ? pose[ProfileMascots.POSE_WINK] : 0f);
        fill(Color.WHITE);
        circle(c, cx, 34, 8);
        if (closed > 0.55f) {
            stroke(0xFF2F5D28, 2.6f);
            arc(c, cx - 5, 31, cx + 5, 37, 15, 150);
            return;
        }
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 2.4f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.6f;
        fill(0xFF22331E);
        circle(c, cx + gx, 34 + gy, 4.2f);
        fill(Color.WHITE);
        circle(c, cx + gx - 1.4f, 32.4f + gy, 1.5f);
    }

    private void owlEye(Canvas c, float[] pose, float cx,
                        boolean right) {
        float closed = Math.max(pose[ProfileMascots.POSE_BLINK],
                right ? pose[ProfileMascots.POSE_WINK] : 0f);
        if (closed > 0.55f) {
            stroke(0xFF22333A, 2.8f);
            arc(c, cx - 5.5f, 41, cx + 5.5f, 47.5f, 15, 150);
            return;
        }
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 2.6f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.8f;
        fill(0xFF22333A);
        circle(c, cx + gx, 44 + gy, 5f);
        fill(Color.WHITE);
        circle(c, cx + gx - 1.7f, 42.2f + gy, 1.8f);
    }

    private void mouth(Canvas c, float[] pose, float cx, float cy,
                       float width, int dark) {
        if (pose[ProfileMascots.POSE_SAD] > 0.3f) {
            // boquinha triste, tremendo de leve (soluço)
            float sad = pose[ProfileMascots.POSE_SAD];
            float w = width * 0.7f;
            float quiver = (float) Math.sin(
                    pose[ProfileMascots.POSE_TEAR_PHASE]
                            * Math.PI * 2.0 * 3.0) * 0.7f * sad;
            stroke(dark, 2.6f);
            arc(c, cx - w / 2f, cy + 1f + quiver,
                    cx + w / 2f, cy + 1f + 7f * sad + quiver,
                    205, 130);
            return;
        }
        float smile = pose[ProfileMascots.POSE_SMILE];
        float w = width * (0.55f + 0.45f * smile);
        float depth = 2f + 5.5f * smile;
        // piscada sacana: boca puxa pro lado do olho piscado
        float shift = pose[ProfileMascots.POSE_WINK] * width * 0.22f;
        stroke(dark, 2.6f);
        arc(c, cx - w / 2f + shift, cy - depth * 0.55f,
                cx + w / 2f + shift, cy + depth,
                25, 130);
    }

    private void cheeks(Canvas c, float x1, float y1,
                        float x2, float y2) {
        fill(0x55FF9DB0);
        oval(c, x1, y1, 5.5f, 3.4f);
        oval(c, x2, y2, 5.5f, 3.4f);
    }

    /** Patinha do tchau: sobe do lado direito e balança. */
    private void waveArm(Canvas c, float[] pose, int color,
                         int pawColor) {
        float wave = pose[ProfileMascots.POSE_WAVE];
        float swing = pose[ProfileMascots.POSE_WAVE_SWING];
        float shoulderX = 74f;
        float shoulderY = 66f;
        float pawX = 82f + 7f * wave + swing * 7f;
        float pawY = 80f - 46f * wave;
        stroke(color, 8.5f);
        line(c, shoulderX, shoulderY, pawX, pawY);
        fill(pawColor);
        circle(c, pawX, pawY, 6.5f);
        if (wave > 0.4f) {
            // dedinhos da patinha acenando
            fill(pawColor);
            circle(c, pawX - 4.5f, pawY - 5f, 2.6f);
            circle(c, pawX, pawY - 6.5f, 2.6f);
            circle(c, pawX + 4.5f, pawY - 5f, 2.6f);
        }
    }

    /** Lágrimas da despedida: gotinhas caindo dos dois olhos,
     *  em fases alternadas, sem virar fonte exagerada. */
    private void drawTears(Canvas c, float[] pose) {
        float tears = pose[ProfileMascots.POSE_TEARS];
        if (tears <= 0.05f) return;
        float phase = pose[ProfileMascots.POSE_TEAR_PHASE];
        for (int side = 0; side < 2; side++) {
            float eyeX = side == 0 ? 37f : 63f;
            for (int drop = 0; drop < 2; drop++) {
                float p = (phase + drop * 0.5f + side * 0.25f) % 1f;
                float x = eyeX + (side == 0 ? -2.5f : 2.5f) * p;
                float y = 52f + p * 26f;
                float r = (2.6f - 1.1f * p) * tears;
                int alpha = (int) (210 * tears * (1f - p * 0.55f));
                fill((alpha << 24) | 0x5FA8E8);
                // gotinha: círculo com pontinha pra cima
                circle(c, x, y, r);
                triangle(c, x - r * 0.75f, y - r * 0.4f,
                        x + r * 0.75f, y - r * 0.4f,
                        x, y - r * 2.1f);
            }
        }
    }

    /** Balãozinho de fala do oi ("Oi!") e do tchau ("Tchau..."). */
    private void drawBubble(Canvas c, float[] pose) {
        float bubble = pose[ProfileMascots.POSE_BUBBLE];
        if (bubble <= 0.05f || mode == ProfileMascots.MODE_CYCLE) {
            return;
        }
        String text = mode == ProfileMascots.MODE_GREET
                ? "Oi!" : "Tchau...";
        int alpha = (int) (255 * bubble);
        float scale = 0.8f + 0.2f * bubble;
        c.save();
        c.translate(76, 18);
        c.scale(scale, scale);
        c.translate(-76, -18);
        // rabinho apontando pra cabecinha
        fill((alpha << 24) | 0xFFFFFF);
        triangle(c, 66, 24, 74, 25, 63, 33);
        roundRect(c, 58, 4, 96, 26, 9);
        stroke((alpha << 24) | 0xD8DEE8, 1.6f);
        rect.set(58, 4, 96, 26);
        c.drawRoundRect(rect, 9, 9, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((alpha << 24) | 0x33415E);
        paint.setTextSize(11.5f);
        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(text, 77, 19.5f, paint);
        paint.setFakeBoldText(false);
        c.restore();
    }

    // ---- primitivas ----

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private void circle(Canvas c, float cx, float cy, float r) {
        c.drawCircle(cx, cy, r, paint);
    }

    private void oval(Canvas c, float cx, float cy,
                      float rx, float ry) {
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rect, paint);
    }

    private void ovalStroke(Canvas c, float cx, float cy,
                            float rx, float ry) {
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rect, paint);
    }

    private void rotatedOval(Canvas c, float cx, float cy,
                             float rx, float ry, float degrees) {
        c.save();
        c.rotate(degrees, cx, cy);
        oval(c, cx, cy, rx, ry);
        c.restore();
    }

    private void roundRect(Canvas c, float l, float t, float r,
                           float b, float radius) {
        rect.set(l, t, r, b);
        c.drawRoundRect(rect, radius, radius, paint);
    }

    private void triangle(Canvas c, float x1, float y1,
                          float x2, float y2, float x3, float y3) {
        path.reset();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        c.drawPath(path, paint);
    }

    private void line(Canvas c, float x1, float y1,
                      float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, paint);
    }

    private void arc(Canvas c, float l, float t, float r, float b,
                     float start, float sweep) {
        rect.set(l, t, r, b);
        c.drawArc(rect, start, sweep, false, paint);
    }
}
