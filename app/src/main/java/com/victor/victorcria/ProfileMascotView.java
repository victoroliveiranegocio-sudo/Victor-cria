package com.victor.victorcria;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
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
 * Estética carneirinho: pelúcia macia e redondinha, silhueta
 * de nuvenzinha de lã, tons pastel, bochechas rosadas, costura
 * aparente e olhinhos grandes e brilhantes — cada personagem
 * continua reconhecível pela orelha/focinho/marca própria.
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
        // halo pastel de pelúcia sobre o fundo branco
        fill(haloColor());
        circle(canvas, 50, 52, 43);
        fill(0x66FFFFFF);
        circle(canvas, 38, 34, 20);
        // sombra macia no chão, sem pesar
        fill(0x1AE8A0B4);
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

    // ---- linguagem carneirinho (pelúcia pastel) ----

    private int haloColor() {
        switch (mascotId) {
            case "cachorrinho": return 0xFFFFF1DE;
            case "panda": return 0xFFF1F0FA;
            case "capivara": return 0xFFFFF3E2;
            case "gatinho": return 0xFFFFEFF3;
            case "sapinho": return 0xFFEFF9E9;
            case "corujinha": return 0xFFEAF6F4;
            case "raposinha": return 0xFFFFF0E4;
            case "fantasma":
            default: return 0xFFF0F2FF;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** Corpo de pelúcia: borda de nuvenzinha de lã (bolinhas ao
     *  redor), volume com luz macia em cima, sombra pastel em
     * baixo e costura aparente tracejada por dentro. */
    private void plushBody(Canvas c, float cx, float cy,
                           float rx, float ry, int base, int shade) {
        float puff = Math.min(rx, ry) * 0.24f;
        fill(base);
        for (int i = 0; i < 20; i++) {
            double a = i / 20.0 * Math.PI * 2.0;
            circle(c, cx + (float) Math.cos(a) * (rx - puff * 0.35f),
                    cy + (float) Math.sin(a) * (ry - puff * 0.35f),
                    puff);
        }
        oval(c, cx, cy, rx, ry);
        // sombra pastel na base do corpinho
        fill(withAlpha(shade, 70));
        oval(c, cx, cy + ry * 0.52f, rx * 0.78f, ry * 0.42f);
        // luz macia no topo, como pelúcia fofinha
        fill(0x59FFFFFF);
        oval(c, cx - rx * 0.34f, cy - ry * 0.48f,
                rx * 0.42f, ry * 0.30f);
        // costura aparente, tracejadinha
        stroke(withAlpha(shade, 150), 1.5f);
        paint.setPathEffect(new DashPathEffect(
                new float[]{3.2f, 2.6f}, 0f));
        ovalStroke(c, cx, cy, rx - 3.4f, ry - 3.4f);
        paint.setPathEffect(null);
    }

    /** Topete de lã do carneirinho: cachinhos redondinhos. */
    private void woolTuft(Canvas c, float cx, float cy,
                          float scale, int color) {
        fill(color);
        circle(c, cx - 7f * scale, cy + 1.5f * scale, 5.2f * scale);
        circle(c, cx, cy - 2.5f * scale, 6.4f * scale);
        circle(c, cx + 7f * scale, cy + 1.5f * scale, 5.2f * scale);
        circle(c, cx - 3.5f * scale, cy + 3f * scale, 4.6f * scale);
        circle(c, cx + 3.5f * scale, cy + 3f * scale, 4.6f * scale);
        fill(0x4DFFFFFF);
        circle(c, cx - 1.8f * scale, cy - 4.4f * scale, 2.2f * scale);
    }

    /** Olhinhos brilhantes: dois brilhos, como olho de pelúcia. */
    private void shinyHighlights(Canvas c, float cx, float cy,
                                 float r) {
        fill(Color.WHITE);
        circle(c, cx - r * 0.30f, cy - r * 0.38f, r * 0.34f);
        circle(c, cx + r * 0.34f, cy + r * 0.30f, r * 0.17f);
    }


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
        waveArm(c, pose, 0xFFE3E9FF, 0xFFC3CFF5);
        // corpinho nuvem lavanda, barra de bolinhas de lã
        plushBody(c, 50, 54, 28, 31, 0xFFF4F6FF, 0xFFB9C8F2);
        fill(0xFFF4F6FF);
        for (int i = 0; i < 5; i++) {
            circle(c, 31 + i * 9.5f, 84, 5.6f);
        }
        woolTuft(c, 50, 22, 0.9f, 0xFFE3E9FF);
        // bracinho esquerdo fofinho
        stroke(0xFFE3E9FF, 8f);
        line(c, 25, 62, 15, 70);
        fill(0xFFC3CFF5);
        circle(c, 15, 70, 4.6f);
        face(c, pose, 50, 48, 11, 4.2f, 62, 12, 0xFF4A5578);
        cheeks(c, 33, 59, 67, 59);
    }

    private void drawDog(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFF6C98B, 0xFFE8A964);
        // orelhas caídas de pelúcia, caramelo pastel
        plushBody(c, 23, 50, 9, 19, 0xFFC98A5A, 0xFFA96F42);
        plushBody(c, 77, 50, 9, 19, 0xFFC98A5A, 0xFFA96F42);
        plushBody(c, 50, 54, 30, 29, 0xFFFFE3B8, 0xFFE8B06E);
        woolTuft(c, 50, 25, 0.95f, 0xFFFFF3DC);
        // manchinha pastel sobre um olho
        fill(0x59E8A964);
        oval(c, 64, 42, 9, 8);
        // focinho creme
        fill(0xFFFFFBF2);
        oval(c, 50, 67, 16, 12);
        face(c, pose, 50, 47, 12, 4.4f, 72, 11, 0xFF5A4030);
        fill(0xFF7A5548);
        oval(c, 50, 62, 5.5f, 4f);
        fill(0x66FFFFFF);
        circle(c, 48.2f, 60.6f, 1.5f);
        if (pose[ProfileMascots.POSE_SMILE] > 0.75f) {
            fill(0xFFFFB3C2);
            roundRect(c, 45.5f, 72, 54.5f, 81, 4.5f);
        }
        cheeks(c, 30, 61, 70, 61);
    }

    private void drawPanda(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFF6B6B78, 0xFF4E4E5A);
        // orelhinhas redondas cinza-lavanda
        plushBody(c, 27, 28, 11, 11, 0xFF5C5C68, 0xFF43434E);
        plushBody(c, 73, 28, 11, 11, 0xFF5C5C68, 0xFF43434E);
        fill(0xFF9A9AA8);
        circle(c, 27, 28, 5f);
        circle(c, 73, 28, 5f);
        plushBody(c, 50, 55, 31, 30, 0xFFFFFFFF, 0xFFD9D9E6);
        woolTuft(c, 50, 25, 0.8f, 0xFFF4F4FA);
        // manchas dos olhos macias e inclinadas
        fill(0xFF5C5C68);
        rotatedOval(c, 38, 49, 8, 10.5f, -18);
        rotatedOval(c, 62, 49, 8, 10.5f, 18);
        pandaEyes(c, pose);
        fill(0xFF5C5C68);
        oval(c, 50, 62, 4.5f, 3.2f);
        mouth(c, pose, 50, 68, 10, 0xFF5C5C68);
        cheeks(c, 29, 62, 71, 62);
    }

    private void drawCapybara(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFD9A878, 0xFFBE8A58);
        plushBody(c, 30, 27, 7.5f, 7.5f, 0xFFBE8A58, 0xFF9C6F42);
        plushBody(c, 70, 27, 7.5f, 7.5f, 0xFFBE8A58, 0xFF9C6F42);
        fill(0xFFFFD9B8);
        circle(c, 30, 27, 3.4f);
        circle(c, 70, 27, 3.4f);
        // cabeça larga, tranquila e muito redondinha
        plushBody(c, 50, 55, 32, 30, 0xFFE3B183, 0xFFC08A55);
        woolTuft(c, 50, 26, 0.85f, 0xFFF0CDA3);
        // focinho rombudo creme
        fill(0xFFFFE8CC);
        oval(c, 50, 69, 17, 13);
        face(c, pose, 50, 45, 13, 4f, 75, 9, 0xFF5A4030);
        fill(0xFF9C6F42);
        oval(c, 43, 65, 2.6f, 3.4f);
        oval(c, 57, 65, 2.6f, 3.4f);
        if (pose[ProfileMascots.POSE_SMILE] > 0.6f) {
            fill(0xFFFFFFFF);
            roundRect(c, 47, 75, 53, 80, 1.5f);
        }
        cheeks(c, 26, 59, 74, 59);
    }

    private void drawCat(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFFFC48F, 0xFFF2A65A);
        // orelhas redondinhas com pontinha macia
        fill(0xFFFFC48F);
        triangle(c, 25, 36, 29, 13, 47, 27);
        triangle(c, 75, 36, 71, 13, 53, 27);
        circle(c, 29, 14, 4.5f);
        circle(c, 71, 14, 4.5f);
        fill(0xFFFFD1DC);
        triangle(c, 31, 30, 33, 19, 42, 26);
        triangle(c, 69, 30, 67, 19, 58, 26);
        plushBody(c, 50, 56, 30, 28, 0xFFFFDDB3, 0xFFF2B879);
        woolTuft(c, 50, 28, 0.8f, 0xFFFFEED6);
        // listrinhas pastel da testa
        stroke(0xFFF2A65A, 2.8f);
        line(c, 42, 33, 42, 39);
        line(c, 50, 31, 50, 38);
        line(c, 58, 33, 58, 39);
        face(c, pose, 50, 51, 12, 4.4f, 69, 10, 0xFF5A4030);
        fill(0xFFFF9DB0);
        triangle(c, 46.5f, 61, 53.5f, 61, 50, 65);
        // bigodes fininhos
        stroke(0xFFD8BFA8, 1.7f);
        line(c, 17, 63, 31, 65);
        line(c, 18, 70, 31, 69);
        line(c, 83, 63, 69, 65);
        line(c, 82, 70, 69, 69);
        cheeks(c, 29, 64, 71, 64);
    }

    private void drawFrog(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFA8E29A, 0xFF82C46E);
        plushBody(c, 50, 59, 32, 27, 0xFFC4EFB4, 0xFF93D17E);
        // barriga creme
        fill(0xFFFFF8E1);
        oval(c, 50, 73, 18, 13);
        // olhinhos em bolinhas de pelúcia no topo
        plushBody(c, 35, 35, 11, 11, 0xFFC4EFB4, 0xFF93D17E);
        plushBody(c, 65, 35, 11, 11, 0xFFC4EFB4, 0xFF93D17E);
        frogEye(c, pose, 35, false);
        frogEye(c, pose, 65, true);
        fill(0xFF82C46E);
        circle(c, 45, 53, 1.6f);
        circle(c, 55, 53, 1.6f);
        mouth(c, pose, 50, 59, 21, 0xFF4A7040);
        cheeks(c, 26, 61, 74, 61);
    }

    private void drawOwl(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFF8FD0C8, 0xFF63B3AA);
        // tufinhos macios
        fill(0xFF63B3AA);
        triangle(c, 28, 32, 24, 13, 43, 23);
        triangle(c, 72, 32, 76, 13, 57, 23);
        circle(c, 24, 14, 4.2f);
        circle(c, 76, 14, 4.2f);
        plushBody(c, 50, 56, 30, 33, 0xFFA9DCD4, 0xFF7ABDB3);
        woolTuft(c, 50, 24, 0.75f, 0xFFD2EFE9);
        // barriga creme com peninhas costuradas
        fill(0xFFFFF6E0);
        oval(c, 50, 72, 17, 15);
        stroke(0xFFE8D3AC, 2f);
        arc(c, 42, 66, 50, 74, 20, 140);
        arc(c, 50, 66, 58, 74, 20, 140);
        // discos dos olhos bem redondos
        fill(0xFFFFFFFF);
        circle(c, 38, 45, 11.5f);
        circle(c, 62, 45, 11.5f);
        owlEye(c, pose, 38, false);
        owlEye(c, pose, 62, true);
        fill(0xFFFFB26B);
        triangle(c, 45, 55, 55, 55, 50, 62);
        mouth(c, pose, 50, 65, 7, 0xFF9C6F42);
        cheeks(c, 26, 57, 74, 57);
    }

    private void drawFox(Canvas c, float[] pose) {
        waveArm(c, pose, 0xFFFFB26B, 0xFFF08A3C);
        fill(0xFFFFB26B);
        triangle(c, 23, 37, 25, 11, 47, 25);
        triangle(c, 77, 37, 75, 11, 53, 25);
        circle(c, 25, 12, 4.5f);
        circle(c, 75, 12, 4.5f);
        fill(0xFF8A6552);
        triangle(c, 25.5f, 24, 25, 11, 36, 17);
        triangle(c, 74.5f, 24, 75, 11, 64, 17);
        fill(0xFFFFD1DC);
        triangle(c, 30, 30, 31, 19, 41, 25);
        triangle(c, 70, 30, 69, 19, 59, 25);
        plushBody(c, 50, 56, 30, 28, 0xFFFFC48F, 0xFFF59A4B);
        woolTuft(c, 50, 28, 0.8f, 0xFFFFE3C2);
        // bochechas/focinho creme de pelúcia
        fill(0xFFFFFBF2);
        oval(c, 36, 69, 13, 11);
        oval(c, 64, 69, 13, 11);
        oval(c, 50, 71, 12, 10);
        face(c, pose, 50, 49, 12, 4.4f, 73, 10, 0xFF5A4030);
        fill(0xFF6B4A3A);
        oval(c, 50, 65, 5, 3.8f);
        fill(0x66FFFFFF);
        circle(c, 48.3f, 63.7f, 1.4f);
        cheeks(c, 27, 61, 73, 61);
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
        float gx = pose[ProfileMascots.POSE_GAZE_X] * r * 0.5f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * r * 0.38f;
        float squash = 1f - 0.75f * closed;
        // cílios curtinhos do lado de fora, olho de pelúcia
        stroke(dark, 1.9f);
        float outer = right ? 1f : -1f;
        line(c, cx + gx + outer * r * 0.72f, cy + gy - r * 0.72f,
                cx + gx + outer * r * 1.08f, cy + gy - r * 1.02f);
        fill(dark);
        oval(c, cx + gx, cy + gy, r * 0.86f, r * 1.12f * squash);
        shinyHighlights(c, cx + gx, cy + gy, r * squash);
    }

    private void pandaEyes(Canvas c, float[] pose) {
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 1.8f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.2f;
        float blink = pose[ProfileMascots.POSE_BLINK];
        float wink = pose[ProfileMascots.POSE_WINK];
        fill(Color.WHITE);
        if (blink <= 0.55f) circle(c, 38 + gx, 49 + gy, 3f);
        if (blink <= 0.55f && wink <= 0.55f) {
            circle(c, 62 + gx, 49 + gy, 3f);
        }
        if (blink <= 0.55f) {
            fill(0xFF5C5C68);
            circle(c, 38 + gx, 49 + gy, 1.7f);
            shinyHighlights(c, 38 + gx, 49 + gy, 1.9f);
        }
        if (blink <= 0.55f && wink <= 0.55f) {
            fill(0xFF5C5C68);
            circle(c, 62 + gx, 49 + gy, 1.7f);
            shinyHighlights(c, 62 + gx, 49 + gy, 1.9f);
        }
        if (wink > 0.55f) {
            stroke(Color.WHITE, 2.2f);
            arc(c, 58.5f, 47, 65.5f, 51.5f, 15, 150);
        }
    }

    private void frogEye(Canvas c, float[] pose, float cx,
                         boolean right) {
        float closed = Math.max(pose[ProfileMascots.POSE_BLINK],
                right ? pose[ProfileMascots.POSE_WINK] : 0f);
        fill(Color.WHITE);
        circle(c, cx, 35, 8.4f);
        if (closed > 0.55f) {
            stroke(0xFF2F5D28, 2.6f);
            arc(c, cx - 5, 32, cx + 5, 38, 15, 150);
            return;
        }
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 2.4f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.6f;
        fill(0xFF3A4A38);
        oval(c, cx + gx, 35 + gy, 4.2f, 4.8f);
        shinyHighlights(c, cx + gx, 35 + gy, 4.2f);
    }

    private void owlEye(Canvas c, float[] pose, float cx,
                        boolean right) {
        float closed = Math.max(pose[ProfileMascots.POSE_BLINK],
                right ? pose[ProfileMascots.POSE_WINK] : 0f);
        if (closed > 0.55f) {
            stroke(0xFF3A4A52, 2.8f);
            arc(c, cx - 5.5f, 42, cx + 5.5f, 48.5f, 15, 150);
            return;
        }
        float gx = pose[ProfileMascots.POSE_GAZE_X] * 2.6f;
        float gy = pose[ProfileMascots.POSE_GAZE_Y] * 1.8f;
        fill(0xFF3A4A52);
        oval(c, cx + gx, 45 + gy, 5f, 5.8f);
        shinyHighlights(c, cx + gx, 45 + gy, 5f);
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
        stroke(dark, 3f);
        arc(c, cx - w / 2f + shift, cy - depth * 0.55f,
                cx + w / 2f + shift, cy + depth,
                25, 130);
    }

    private void cheeks(Canvas c, float x1, float y1,
                        float x2, float y2) {
        // bochechas de pelúcia: rosadas, grandes e macias
        fill(0x59FF9DB0);
        oval(c, x1, y1, 7f, 4.4f);
        oval(c, x2, y2, 7f, 4.4f);
        fill(0x73FF8FA3);
        oval(c, x1, y1, 4.6f, 2.9f);
        oval(c, x2, y2, 4.6f, 2.9f);
        stroke(0x8CFFFFFF, 1.4f);
        line(c, x1 - 2.4f, y1 - 0.8f, x1 - 0.6f, y1 - 0.8f);
        line(c, x2 + 0.6f, y2 - 0.8f, x2 + 2.4f, y2 - 0.8f);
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
        stroke(color, 10f);
        line(c, shoulderX, shoulderY, pawX, pawY);
        fill(pawColor);
        circle(c, pawX, pawY, 7.4f);
        fill(0x40FFFFFF);
        circle(c, pawX - 2.2f, pawY - 2.6f, 2.6f);
        if (wave > 0.4f) {
            // dedinhos e almofadinha rosa da patinha de pelúcia
            fill(pawColor);
            circle(c, pawX - 5f, pawY - 5.4f, 2.9f);
            circle(c, pawX, pawY - 7f, 2.9f);
            circle(c, pawX + 5f, pawY - 5.4f, 2.9f);
            fill(0xFFFFB3C2);
            oval(c, pawX, pawY + 1.2f, 3.4f, 2.7f);
            circle(c, pawX - 4.4f, pawY - 2.8f, 1.5f);
            circle(c, pawX, pawY - 3.8f, 1.5f);
            circle(c, pawX + 4.4f, pawY - 2.8f, 1.5f);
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
        stroke((alpha << 24) | 0xF2C9D4, 1.8f);
        rect.set(58, 4, 96, 26);
        c.drawRoundRect(rect, 9, 9, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((alpha << 24) | 0x7A5568);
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
