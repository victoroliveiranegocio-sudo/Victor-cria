package com.victor.victorcria;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * Aba Perspectiva (estilo Easy Pose): ambiente 3D com câmera orbital,
 * formas básicas e manequins de desenho (masculino/feminino, adulto/
 * adolescente) com preenchimento cinza médio fosco. Articulações movem
 * nos eixos X/Y/Z sem esticar os membros (comprimento fixo, como ossos);
 * tocar numa articulação seleciona e abre o menu de barras de movimento.
 */
public class PerspectiveView extends View {
    public interface JointListener { void onJointSelected(Shape3D shape, int joint); }

    public static final String[] JOINT_NAMES = {
        "Cabeça", "Ombro esquerdo", "Cotovelo esquerdo", "Mão esquerda",
        "Ombro direito", "Cotovelo direito", "Mão direita",
        "Quadril esquerdo", "Joelho esquerdo", "Pé esquerdo",
        "Quadril direito", "Joelho direito", "Pé direito", "Tronco", "Base do pescoço"
    };
    // pai de cada articulação (cadeia óssea) e filhos que acompanham
    private static final int[] PARENT = {14, 14, 1, 2, 14, 4, 5, 13, 7, 8, 13, 10, 11, -1, 13};

    public static class Shape3D {
        public String type;
        public float x, y, z, w = 1f, h = 1f, d = 1f;
        public boolean locked;
        /** Posições 3D absolutas das articulações (x,y,z). */
        public final float[][] joints = new float[15][3];
        public boolean jointsReady;
        public Shape3D(String type, float x, float y) { this.type = type; this.x = x; this.y = y; }
        public boolean isMannequin() { return type.startsWith("manequim"); }
        public boolean isFemale() { return type.equals("manequim-mulher") || type.equals("manequim-garota"); }
        public boolean isTeen() { return type.contains("garot"); }
    }

    public final List<Shape3D> shapes = new ArrayList<>();
    public boolean showGuides = false;
    public int vanishingPoints = 2;
    public JointListener jointListener;
    // Sistema de pontos de luz: posição editável + intensidade
    public float lightX = -1.5f, lightY = 2.2f, lightZ = 1.5f;
    public float lightIntensity = 1f; // 0..2
    public boolean showLight = true;
    public Shape3D selectedShape;
    public int selectedJoint = -1;

    private float camYaw = 0.25f, camPitch = 0.12f, camZoom = 1.9f;
    private float lastX, lastY, lastDist, downX, downY;
    private Shape3D dragging;
    private boolean draggingLight;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int GRAY_FILL = Color.parseColor("#8A8A8A");   // cinza médio fosco
    private static final int GRAY_DARK = Color.parseColor("#6E6E6E");
    private static final int GRAY_LIGHT = Color.parseColor("#A6A6A6");

    public PerspectiveView(Context ctx) {
        super(ctx);
        setBackgroundColor(Color.parseColor("#111111"));
        shapes.add(new Shape3D("cubo", 0, 0));
    }

    public void addShape(String type) {
        Shape3D s = new Shape3D(type, (float) (Math.random() * 2 - 1), 0);
        if (s.isMannequin()) resetJoints(s);
        shapes.add(s);
        invalidate();
    }

    /** Proporções anatômicas das referências: adulto ~7,5 cabeças, adolescente ~6,5. */
    public void resetJoints(Shape3D s) {
        float scale = s.isTeen() ? 0.82f : 1f;
        float shoulderW = (s.isFemale() ? 0.24f : 0.30f) * s.w;
        float hipW = (s.isFemale() ? 0.20f : 0.16f) * s.w;
        float hipY = s.y, shoulderY = s.y + 0.85f * scale * s.h;
        float[][] base = {
            {s.x, shoulderY + 0.40f * scale * s.h, s.z},
            {s.x - shoulderW, shoulderY, s.z},
            {s.x - shoulderW - 0.10f, shoulderY - 0.42f * scale, s.z},
            {s.x - shoulderW - 0.13f, shoulderY - 0.82f * scale, s.z},
            {s.x + shoulderW, shoulderY, s.z},
            {s.x + shoulderW + 0.10f, shoulderY - 0.42f * scale, s.z},
            {s.x + shoulderW + 0.13f, shoulderY - 0.82f * scale, s.z},
            {s.x - hipW, hipY, s.z},
            {s.x - hipW - 0.02f, hipY - 0.52f * scale * s.h, s.z},
            {s.x - hipW - 0.03f, hipY - 1.02f * scale * s.h, s.z},
            {s.x + hipW, hipY, s.z},
            {s.x + hipW + 0.02f, hipY - 0.52f * scale * s.h, s.z},
            {s.x + hipW + 0.03f, hipY - 1.02f * scale * s.h, s.z},
            {s.x, (shoulderY + hipY) / 2f, s.z},
            {s.x, shoulderY + 0.08f * scale, s.z}
        };
        for (int i = 0; i < 15; i++) System.arraycopy(base[i], 0, s.joints[i], 0, 3);
        s.jointsReady = true;
    }

    private float boneLength(Shape3D s, int joint) {
        int p = PARENT[joint];
        if (p < 0) return 0;
        // comprimento de repouso recalculado das proporções
        Shape3D tmp = new Shape3D(s.type, s.x, s.y);
        tmp.w = s.w; tmp.h = s.h; tmp.z = s.z;
        resetJoints(tmp);
        return dist(tmp.joints[joint], tmp.joints[p]);
    }

    private static float dist(float[] a, float[] b) {
        return (float) Math.sqrt(Math.pow(a[0]-b[0],2) + Math.pow(a[1]-b[1],2) + Math.pow(a[2]-b[2],2));
    }

    /**
     * Move a articulação no eixo indicado SEM esticar: o osso mantém o
     * comprimento (a articulação gira ao redor do pai) e os filhos
     * acompanham o movimento, como no Easy Pose.
     * axis: 0=X direita/esquerda, 1=Y cima/baixo, 2=Z frente/trás.
     */
    public void moveJoint(Shape3D s, int joint, int axis, float delta) {
        if (s == null || joint < 0) return;
        if (!s.jointsReady) resetJoints(s);
        float[] old = s.joints[joint].clone();
        s.joints[joint][axis] += delta;
        int p = PARENT[joint];
        if (p >= 0) {
            float len = boneLength(s, joint);
            float[] parent = s.joints[p];
            float d = dist(s.joints[joint], parent);
            if (d > 0.0001f) {
                for (int i = 0; i < 3; i++)
                    s.joints[joint][i] = parent[i] + (s.joints[joint][i] - parent[i]) / d * len;
            }
        }
        float[] moved = {s.joints[joint][0]-old[0], s.joints[joint][1]-old[1], s.joints[joint][2]-old[2]};
        for (int i = 0; i < 15; i++) {
            int q = i;
            while (PARENT[q] >= 0) { q = PARENT[q]; if (q == joint) {
                for (int k = 0; k < 3; k++) s.joints[i][k] += moved[k];
                break;
            } }
        }
        if (joint == 13) { s.x += moved[0]; s.y += moved[1]; s.z += moved[2]; }
        invalidate();
    }

    public void applyPose(String pose) {
        for (Shape3D s : shapes) {
            if (!s.isMannequin()) continue;
            resetJoints(s);
            switch (pose) {
                case "correndo":
                    moveJoint(s, 13, 0, 0.2f); moveJoint(s, 0, 0, 0.15f);
                    moveJoint(s, 3, 0, 0.5f); moveJoint(s, 3, 1, 0.3f);
                    moveJoint(s, 6, 0, -0.5f); moveJoint(s, 6, 1, 0.15f);
                    moveJoint(s, 8, 0, 0.45f); moveJoint(s, 8, 1, 0.3f);
                    moveJoint(s, 11, 0, -0.4f); moveJoint(s, 12, 1, 0.25f);
                    break;
                case "lutando":
                    moveJoint(s, 3, 0, 0.7f); moveJoint(s, 3, 1, 0.35f);
                    moveJoint(s, 6, 1, 0.4f);
                    moveJoint(s, 9, 0, 0.35f); moveJoint(s, 12, 0, -0.4f);
                    break;
                case "pulando":
                    moveJoint(s, 3, 1, 0.9f); moveJoint(s, 6, 1, 0.9f);
                    moveJoint(s, 8, 0, 0.3f); moveJoint(s, 8, 1, 0.3f);
                    moveJoint(s, 11, 0, -0.25f); moveJoint(s, 11, 1, 0.2f);
                    break;
                case "sentado":
                    moveJoint(s, 8, 2, 0.45f); moveJoint(s, 11, 2, 0.45f);
                    moveJoint(s, 13, 1, -0.35f);
                    break;
            }
        }
        invalidate();
    }

    private static int shade(int base, float factor) {
        int v = Math.max(30, Math.min(255, (int) (base * factor)));
        return Color.rgb(v, v, v);
    }

    private float[] project(float x, float y, float z) {
        float cy = (float) Math.cos(camYaw), sy = (float) Math.sin(camYaw);
        float cp = (float) Math.cos(camPitch), sp = (float) Math.sin(camPitch);
        float rx = x * cy - z * sy;
        float rz = x * sy + z * cy;
        float ry = y * cp - rz * sp;
        float scale = Math.min(getWidth(), getHeight()) * 0.30f * camZoom;
        float persp = 1f / (1f + (rz + 6f) * 0.06f);
        return new float[]{getWidth() / 2f + rx * scale * persp, getHeight() / 2f - ry * scale * persp, persp, rz};
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (showGuides) drawGuides(canvas);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(Color.parseColor("#333333"));
        for (int i = -4; i <= 4; i++) {
            float[] a = project(i, -1.2f, -4), b = project(i, -1.2f, 4);
            canvas.drawLine(a[0], a[1], b[0], b[1], paint);
            float[] c = project(-4, -1.2f, i), d = project(4, -1.2f, i);
            canvas.drawLine(c[0], c[1], d[0], d[1], paint);
        }
        for (Shape3D s : shapes) drawShape(canvas, s);
        if (showLight) {
            float[] lp = project(lightX, lightY, lightZ);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#FFD54F"));
            canvas.drawCircle(lp[0], lp[1], 16f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            for (int i = 0; i < 8; i++) {
                double ang = i * Math.PI / 4;
                canvas.drawLine(lp[0] + (float) Math.cos(ang) * 22f, lp[1] + (float) Math.sin(ang) * 22f,
                        lp[0] + (float) Math.cos(ang) * 34f, lp[1] + (float) Math.sin(ang) * 34f, paint);
            }
            paint.setColor(Color.argb(70, 255, 213, 79));
            paint.setStrokeWidth(2f);
            for (Shape3D s : shapes) {
                float[] c = project(s.x, s.y, s.z);
                canvas.drawLine(lp[0], lp[1], c[0], c[1], paint);
            }
        }
    }

    private void drawGuides(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(Color.parseColor("#42A5F5"));
        float horizon = getHeight() / 2f;
        canvas.drawLine(0, horizon, getWidth(), horizon, paint);
        float[][] vps = vanishingPoints == 1
                ? new float[][]{{getWidth() / 2f, horizon}}
                : new float[][]{{getWidth() * 0.08f, horizon}, {getWidth() * 0.92f, horizon}};
        for (float[] vp : vps) {
            canvas.drawCircle(vp[0], vp[1], 6f, paint);
            for (int i = 0; i < 7; i++) {
                float y = getHeight() * i / 6f;
                canvas.drawLine(vp[0], vp[1], vp[0] < getWidth() / 2f ? getWidth() : 0, y, paint);
            }
        }
        if (vanishingPoints >= 3) {
            float vx = getWidth() / 2f, vy = getHeight() * 1.4f;
            for (int i = 0; i < 7; i++) canvas.drawLine(vx, vy, getWidth() * i / 6f, 0, paint);
        }
    }

    private void fillPolygon(Canvas canvas, float[][] pts, int color) {
        Path path = new Path();
        path.moveTo(pts[0][0], pts[0][1]);
        for (int i = 1; i < pts.length; i++) path.lineTo(pts[i][0], pts[i][1]);
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#2B2B2B"));
        canvas.drawPath(path, paint);
    }

    private void drawShape(Canvas canvas, Shape3D s) {
        if (s.isMannequin()) { drawMannequin(canvas, s); return; }
        if (s.type.equals("esfera")) {
            float[] c = project(s.x, s.y, s.z);
            float r = Math.min(getWidth(), getHeight()) * 0.16f * camZoom * s.w * c[2];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(GRAY_FILL);
            canvas.drawCircle(c[0], c[1], r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.parseColor("#2B2B2B"));
            canvas.drawCircle(c[0], c[1], r, paint);
            paint.setColor(GRAY_DARK);
            canvas.drawOval(c[0] - r, c[1] - r * 0.35f, c[0] + r, c[1] + r * 0.35f, paint);
            canvas.drawOval(c[0] - r * 0.35f, c[1] - r, c[0] + r * 0.35f, c[1] + r, paint);
            return;
        }
        float hw = s.w / 2, hh = s.h / 2, hd = s.d / 2;
        if (s.type.equals("cilindro")) {
            float[] top = project(s.x, s.y + hh, s.z), bot = project(s.x, s.y - hh, s.z);
            float r = Math.min(getWidth(), getHeight()) * 0.14f * camZoom * s.w * top[2];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(GRAY_FILL);
            canvas.drawRect(bot[0] - r, top[1], bot[0] + r, bot[1], paint);
            canvas.drawOval(bot[0] - r, bot[1] - r * 0.35f, bot[0] + r, bot[1] + r * 0.35f, paint);
            paint.setColor(GRAY_LIGHT);
            canvas.drawOval(top[0] - r, top[1] - r * 0.35f, top[0] + r, top[1] + r * 0.35f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.parseColor("#2B2B2B"));
            canvas.drawOval(top[0] - r, top[1] - r * 0.35f, top[0] + r, top[1] + r * 0.35f, paint);
            canvas.drawLine(bot[0] - r, top[1], bot[0] - r, bot[1], paint);
            canvas.drawLine(bot[0] + r, top[1], bot[0] + r, bot[1], paint);
            return;
        }
        // cubo com faces preenchidas em tons de cinza fosco
        float[][] v = new float[8][];
        int idx = 0;
        for (int zi = -1; zi <= 1; zi += 2)
            for (int yi = -1; yi <= 1; yi += 2)
                for (int xi = -1; xi <= 1; xi += 2)
                    v[idx++] = project(s.x + xi * hw, s.y + yi * hh, s.z + zi * hd);
        int[][] faces = {{4,5,7,6},{0,1,5,4},{1,3,7,5},{3,2,6,7},{2,0,4,6},{0,2,3,1}};
        int[] tones = {GRAY_FILL, GRAY_DARK, GRAY_LIGHT, GRAY_DARK, GRAY_FILL, GRAY_LIGHT};
        // sólido de verdade: faces ordenadas por profundidade (trás -> frente),
        // nenhuma face de trás aparece através das da frente
        Integer[] order = {0,1,2,3,4,5};
        java.util.Arrays.sort(order, (a, b) -> {
            float da = 0, db = 0;
            for (int i = 0; i < 4; i++) { da += v[faces[a][i]][3]; db += v[faces[b][i]][3]; }
            return Float.compare(db, da);
        });
        for (int f : order) {
            float[][] pts = new float[4][];
            for (int i = 0; i < 4; i++) pts[i] = v[faces[f][i]];
            fillPolygon(canvas, pts, tones[f]);
        }
    }

    /** Membro humanoide afunilado (músculo -> articulação), preenchido cinza fosco. */
    private void drawLimb(Canvas canvas, float[] a0, float[] b0, float wA, float wB) {
        // peça separada: encurta as pontas deixando a divisão da articulação visível
        float[] a = {a0[0] + (b0[0] - a0[0]) * 0.10f, a0[1] + (b0[1] - a0[1]) * 0.10f, a0[2]};
        float[] b = {b0[0] - (b0[0] - a0[0]) * 0.10f, b0[1] - (b0[1] - a0[1]) * 0.10f, b0[2]};
        float dx = b[0] - a[0], dy = b[1] - a[1];
        float len = (float) Math.hypot(dx, dy);
        if (len < 1) return;
        float nx = -dy / len, ny = dx / len;
        // barriga do músculo no meio do segmento
        float mx = (a[0] + b[0]) / 2f, my = (a[1] + b[1]) / 2f;
        float wM = Math.max(wA, wB) * 1.18f;
        Path path = new Path();
        path.moveTo(a[0] + nx * wA, a[1] + ny * wA);
        path.quadTo(mx + nx * wM, my + ny * wM, b[0] + nx * wB, b[1] + ny * wB);
        path.quadTo(b[0] + dx / len * wB, b[1] + dy / len * wB, b[0] - nx * wB, b[1] - ny * wB);
        path.quadTo(mx - nx * wM, my - ny * wM, a[0] - nx * wA, a[1] - ny * wA);
        path.quadTo(a[0] - dx / len * wA, a[1] - dy / len * wA, a[0] + nx * wA, a[1] + ny * wA);
        path.close();
        // volume corporal: gradiente cilíndrico (luz -> cinza médio -> sombra)
        float[] lp = project(lightX, lightY, lightZ);
        float lx = lp[0] - a[0], ly = lp[1] - a[1];
        float ll = Math.max(1f, (float) Math.hypot(lx, ly));
        lx /= ll; ly /= ll;
        int hi = shade(0xC9, lightIntensity), mid = shade(0x8A, 0.7f + lightIntensity * 0.3f), lo = shade(0x56, 1.3f - lightIntensity * 0.3f);
        android.graphics.LinearGradient grad = new android.graphics.LinearGradient(
            a[0] + lx * wM, a[1] + ly * wM, a[0] - lx * wM, a[1] - ly * wM,
            new int[]{hi, mid, lo},
            new float[]{0f, 0.45f, 1f}, android.graphics.Shader.TileMode.CLAMP);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(grad);
        canvas.drawPath(path, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#2B2B2B"));
        canvas.drawPath(path, paint);
    }

    /** Profundidade no eixo da câmera (maior = mais perto, desenha por cima). */
    private float depthOf(float[] j) {
        return (float) (-Math.sin(camYaw) * j[0] + Math.cos(camYaw) * j[2]);
    }

    private void drawMannequin(Canvas canvas, Shape3D s) {
        if (!s.jointsReady) resetJoints(s);
        float[][] p = new float[15][];
        for (int i = 0; i < 15; i++) p[i] = project(s.joints[i][0], s.joints[i][1], s.joints[i][2]);
        float unit = Math.min(getWidth(), getHeight()) * 0.30f * camZoom;
        float scale = s.isTeen() ? 0.82f : 1f;
        boolean female = s.isFemale();
        // SÓLIDO OPACO (sem vista fantasma): peças ordenadas por profundidade,
        // quem está atrás é coberto por quem está na frente.
        float thigh = 0.105f * unit * scale, shin = 0.07f * unit * scale;
        float upperArm = 0.065f * unit * scale, forearm = 0.05f * unit * scale;
        boolean leftLegFront = depthOf(s.joints[8]) >= depthOf(s.joints[11]);
        if (leftLegFront) {
            drawLimb(canvas, p[10], p[11], thigh, shin * 0.9f);
            drawLimb(canvas, p[11], p[12], shin, shin * 0.55f);
            drawLimb(canvas, p[7], p[8], thigh, shin * 0.9f);
            drawLimb(canvas, p[8], p[9], shin, shin * 0.55f);
        } else {
            drawLimb(canvas, p[7], p[8], thigh, shin * 0.9f);
            drawLimb(canvas, p[8], p[9], shin, shin * 0.55f);
            drawLimb(canvas, p[10], p[11], thigh, shin * 0.9f);
            drawLimb(canvas, p[11], p[12], shin, shin * 0.55f);
        }
        // tronco humanoide: ombros -> cintura fina -> quadril, curvas como nas referências
        float waistY = (p[13][1] + p[7][1]) / 2f;
        float waistX = p[13][0];
        float waistW = (female ? 0.085f : 0.11f) * unit * scale;
        Path torso = new Path();
        torso.moveTo(p[1][0], p[1][1] - 0.03f * unit);
        torso.quadTo(p[14][0], p[14][1] - 0.06f * unit, p[4][0], p[4][1] - 0.03f * unit);
        torso.quadTo(p[4][0] + 0.02f * unit, (p[4][1] + waistY) / 2f, waistX + waistW, waistY);
        torso.quadTo(waistX + waistW * 1.15f, waistY + 0.05f * unit, waistX + waistW * 0.8f, waistY + 0.07f * unit);
        torso.quadTo(waistX, waistY + 0.11f * unit, waistX - waistW * 0.8f, waistY + 0.07f * unit);
        torso.quadTo(waistX - waistW * 1.15f, waistY + 0.05f * unit, waistX - waistW, waistY);
        torso.quadTo(p[1][0] - 0.02f * unit, (p[1][1] + waistY) / 2f, p[1][0], p[1][1] - 0.03f * unit);
        torso.close();
        // volume do tronco: gradiente lateral + profundidade muda com o giro da câmera
        float depth = (float) Math.abs(Math.sin(camYaw));
        // iluminação real: gradiente segue a direção do ponto de luz
        float[] sun = project(lightX, lightY, lightZ);
        float sdx = sun[0] - p[13][0], sdy = sun[1] - p[13][1];
        float sl = Math.max(1f, (float) Math.hypot(sdx, sdy));
        sdx /= sl; sdy /= sl;
        float tr = 0.35f * unit;
        int tHi = shade(0xD6, lightIntensity), tMid = shade(0x8A, 0.7f + lightIntensity * 0.3f), tLo = shade(0x3D, 1.35f - lightIntensity * 0.35f);
        android.graphics.LinearGradient torsoGrad = new android.graphics.LinearGradient(
            p[13][0] + sdx * tr, p[13][1] + sdy * tr, p[13][0] - sdx * tr, p[13][1] - sdy * tr,
            new int[]{tHi, tMid, tLo},
            new float[]{0f, 0.5f, 1f}, android.graphics.Shader.TileMode.CLAMP);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(torsoGrad);
        canvas.drawPath(torso, paint);
        paint.setShader(null);
        if (depth > 0.25f) {
            // lateral do tórax/quadril aparecendo no giro (peito e glúteo em perfil)
            paint.setColor(Color.parseColor("#7A7A7A"));
            float side = Math.sin(camYaw) > 0 ? 1f : -1f;
            canvas.drawOval(p[13][0] + side * 0.02f * unit - 0.10f * unit * depth, p[13][1] - 0.16f * unit,
                    p[13][0] + side * 0.02f * unit + 0.10f * unit * depth, p[13][1] + 0.10f * unit, paint);
            canvas.drawOval(p[7][0] + side * 0.02f * unit - 0.09f * unit * depth, p[7][1] - 0.05f * unit,
                    p[7][0] + side * 0.02f * unit + 0.09f * unit * depth, p[7][1] + 0.20f * unit, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#2B2B2B"));
        canvas.drawPath(torso, paint);
        // pelve: peça separada do tórax, com divisão na cintura (Body-kun)
        Path pelvis = new Path();
        pelvis.moveTo(waistX - waistW * 0.9f, waistY + 0.10f * unit);
        pelvis.quadTo(p[7][0] - 0.06f * unit, p[7][1], p[7][0], p[7][1] + 0.15f * unit * scale);
        pelvis.quadTo((p[7][0] + p[10][0]) / 2f, p[7][1] + 0.22f * unit * scale,
                      p[10][0], p[10][1] + 0.15f * unit * scale);
        pelvis.quadTo(p[10][0] + 0.06f * unit, p[10][1], waistX + waistW * 0.9f, waistY + 0.10f * unit);
        pelvis.quadTo(waistX, waistY + 0.05f * unit, waistX - waistW * 0.9f, waistY + 0.10f * unit);
        pelvis.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new android.graphics.LinearGradient(p[7][0], 0, p[10][0], 0,
            new int[]{Color.parseColor("#B5B5B5"), GRAY_FILL, Color.parseColor("#545454")},
            new float[]{0f, 0.5f, 1f}, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawPath(pelvis, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#2B2B2B"));
        canvas.drawPath(pelvis, paint);
        // linha central e peitoral/abdômen (construção anatômica leve)
        paint.setColor(GRAY_DARK);
        paint.setStrokeWidth(1.5f);
        canvas.drawLine(p[14][0], p[14][1], waistX, waistY, paint);
        canvas.drawLine(waistX - waistW, waistY, waistX + waistW, waistY, paint);
        if (female) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(GRAY_LIGHT);
            float br = 0.075f * unit * scale;
            canvas.drawCircle((p[1][0] + p[13][0]) / 2f, (p[1][1] + p[13][1]) / 2f, br, paint);
            canvas.drawCircle((p[4][0] + p[13][0]) / 2f, (p[4][1] + p[13][1]) / 2f, br, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.parseColor("#2B2B2B"));
            canvas.drawCircle((p[1][0] + p[13][0]) / 2f, (p[1][1] + p[13][1]) / 2f, br, paint);
            canvas.drawCircle((p[4][0] + p[13][0]) / 2f, (p[4][1] + p[13][1]) / 2f, br, paint);
        } else {
            // peitoral masculino
            paint.setColor(GRAY_DARK);
            canvas.drawArc((p[1][0] + p[13][0]) / 2f - 0.09f * unit, p[1][1],
                    (p[1][0] + p[13][0]) / 2f + 0.09f * unit, p[13][1], 0, 180, false, paint);
            canvas.drawArc((p[4][0] + p[13][0]) / 2f - 0.09f * unit, p[4][1],
                    (p[4][0] + p[13][0]) / 2f + 0.09f * unit, p[13][1], 0, 180, false, paint);
        }
        // braços sólidos por profundidade, mãos e pés
        boolean leftArmFront = depthOf(s.joints[2]) >= depthOf(s.joints[5]);
        if (leftArmFront) {
            drawLimb(canvas, p[4], p[5], upperArm, forearm * 0.9f);
            drawLimb(canvas, p[5], p[6], forearm, forearm * 0.6f);
            drawLimb(canvas, p[1], p[2], upperArm, forearm * 0.9f);
            drawLimb(canvas, p[2], p[3], forearm, forearm * 0.6f);
        } else {
            drawLimb(canvas, p[1], p[2], upperArm, forearm * 0.9f);
            drawLimb(canvas, p[2], p[3], forearm, forearm * 0.6f);
            drawLimb(canvas, p[4], p[5], upperArm, forearm * 0.9f);
            drawLimb(canvas, p[5], p[6], forearm, forearm * 0.6f);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(GRAY_FILL);
        float handR = 0.045f * unit * scale;
        canvas.drawOval(p[3][0] - handR, p[3][1] - handR * 1.4f, p[3][0] + handR, p[3][1] + handR * 1.4f, paint);
        canvas.drawOval(p[6][0] - handR, p[6][1] - handR * 1.4f, p[6][0] + handR, p[6][1] + handR * 1.4f, paint);
        float footW = 0.09f * unit * scale;
        canvas.drawOval(p[9][0] - footW * 0.5f, p[9][1] - handR * 0.6f, p[9][0] + footW, p[9][1] + handR * 0.8f, paint);
        canvas.drawOval(p[12][0] - footW * 0.5f, p[12][1] - handR * 0.6f, p[12][0] + footW, p[12][1] + handR * 0.8f, paint);
        // pescoço e cabeça oval humanoide com linhas de construção
        drawLimb(canvas, p[14], p[0], 0.05f * unit * scale, 0.045f * unit * scale);
        float headW = 0.105f * unit * scale * p[0][2];
        float headH = 0.14f * unit * scale * p[0][2];
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new android.graphics.RadialGradient(
            p[0][0] - headW * 0.35f, p[0][1] - headH * 0.35f, headH * 1.6f,
            new int[]{Color.parseColor("#CECECE"), GRAY_FILL, Color.parseColor("#5E5E5E")},
            new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawOval(p[0][0] - headW, p[0][1] - headH, p[0][0] + headW, p[0][1] + headH, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#2B2B2B"));
        canvas.drawOval(p[0][0] - headW, p[0][1] - headH, p[0][0] + headW, p[0][1] + headH, paint);
        paint.setColor(GRAY_DARK);
        paint.setStrokeWidth(1.5f);
        canvas.drawLine(p[0][0] - headW, p[0][1], p[0][0] + headW, p[0][1], paint);
        canvas.drawLine(p[0][0], p[0][1] - headH, p[0][0], p[0][1] + headH, paint);
        // linha de ação gestual
        paint.setColor(Color.parseColor("#FF7043"));
        paint.setStrokeWidth(2.5f);
        Path gesture = new Path();
        gesture.moveTo(p[0][0], p[0][1]);
        gesture.quadTo(p[13][0], p[13][1], (p[7][0] + p[10][0]) / 2f, (p[7][1] + p[10][1]) / 2f);
        canvas.drawPath(gesture, paint);
        // esferas das articulações (ball joints estilo Body-kun/Body-chan)
        for (int i = 0; i < 15; i++) {
            float jr = (i == 0 || i == 13 || i == 14) ? 0.055f * unit * scale : 0.065f * unit * scale;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new android.graphics.RadialGradient(
                p[i][0] - jr * 0.35f, p[i][1] - jr * 0.35f, jr * 1.7f,
                new int[]{Color.parseColor("#D2D2D2"), GRAY_FILL, Color.parseColor("#4E4E4E")},
                new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawCircle(p[i][0], p[i][1], jr, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.parseColor("#2B2B2B"));
            canvas.drawCircle(p[i][0], p[i][1], jr, paint);
        }
        // articulações (pontos de toque)
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 15; i++) {
            boolean sel = (s == selectedShape && i == selectedJoint);
            paint.setColor(sel ? Color.parseColor("#FFCA28") : Color.parseColor("#42A5F5"));
            canvas.drawCircle(p[i][0], p[i][1], sel ? 10f : 6f, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getPointerCount() == 2) {
            float dist = (float) Math.hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1));
            if (lastDist > 0) camZoom = Math.max(0.4f, Math.min(3f, camZoom * dist / lastDist));
            lastDist = dist;
            invalidate();
            return true;
        }
        lastDist = 0;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = downX = e.getX(); lastY = downY = e.getY();
                dragging = null;
                draggingLight = false;
                if (showLight) {
                    float[] lp = project(lightX, lightY, lightZ);
                    if (Math.hypot(e.getX() - lp[0], e.getY() - lp[1]) < 70) draggingLight = true;
                }
                for (Shape3D s : shapes) {
                    if (s.locked) continue;
                    float[] c = project(s.x, s.y, s.z);
                    if (Math.hypot(e.getX() - c[0], e.getY() - c[1]) < 90 && !s.isMannequin()) dragging = s;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - lastX, dy = e.getY() - lastY;
                if (draggingLight) {
                    float unit = Math.min(getWidth(), getHeight()) * 0.30f * camZoom;
                    lightX += dx / unit;
                    lightY -= dy / unit;
                } else if (dragging != null) {
                    float unit = Math.min(getWidth(), getHeight()) * 0.30f * camZoom;
                    dragging.x += dx / unit;
                    dragging.y -= dy / unit;
                } else if (Math.hypot(e.getX() - downX, e.getY() - downY) > 12) {
                    camYaw += dx * 0.008f;
                    camPitch = Math.max(-1.2f, Math.min(1.2f, camPitch + dy * 0.008f));
                }
                lastX = e.getX(); lastY = e.getY();
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
                // toque curto numa articulação = selecionar e abrir menu de barras
                if (Math.hypot(e.getX() - downX, e.getY() - downY) < 24) {
                    for (Shape3D s : shapes) {
                        if (!s.isMannequin() || s.locked) continue;
                        if (!s.jointsReady) resetJoints(s);
                        for (int i = 0; i < 15; i++) {
                            float[] c = project(s.joints[i][0], s.joints[i][1], s.joints[i][2]);
                            if (Math.hypot(e.getX() - c[0], e.getY() - c[1]) < 60) {
                                selectedShape = s;
                                selectedJoint = i;
                                invalidate();
                                if (jointListener != null) jointListener.onJointSelected(s, i);
                                dragging = null;
                                return true;
                            }
                        }
                    }
                }
                dragging = null;
                draggingLight = false;
                break;
        }
        return true;
    }
}
