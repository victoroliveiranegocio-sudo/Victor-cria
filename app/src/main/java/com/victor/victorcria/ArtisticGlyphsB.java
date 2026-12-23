package com.victor.victorcria;

import android.graphics.Path;
import android.graphics.RectF;

/**
 * Composições artísticas dos glifos 27..52 (GLOBE..SHARE).
 * Cada função tem desenho próprio em cada linguagem — motivo,
 * ângulo, estrutura, preenchimento e acento mudam de verdade:
 * Samsung = silhueta cheia redonda, detalhe branco e bolha
 * complementar; Xiaomi = vidro quente em gradiente, reflexo e
 * faísca âmbar; Apple = traço fino neutro, quase só contorno e
 * muito ar; RedMagic = forma angular cortada, traço grosso
 * neon e cunha. Só inspiração de linguagem, sem copiar
 * material proprietário. Grade 0..100, desenho entre ~16 e
 * ~84, sem moldura atrás, fundo transparente.
 */
final class ArtisticGlyphsB {
    private ArtisticGlyphsB() { }

    static boolean draw(ArtisticGlyphs.Pen p, int glyph) {
        switch (glyph) {
            case AppIcons.GLOBE: globe(p); return true;
            case AppIcons.PIN: pin(p); return true;
            case AppIcons.FLASK: flask(p); return true;
            case AppIcons.WHEEL: wheel(p); return true;
            case AppIcons.PENCIL: pencil(p); return true;
            case AppIcons.GRID: grid(p); return true;
            case AppIcons.EXIT: exit(p); return true;
            case AppIcons.REFRESH: refresh(p); return true;
            case AppIcons.WARNING: warning(p); return true;
            case AppIcons.SPARKLE: sparkle(p); return true;
            case AppIcons.TARGET: target(p); return true;
            case AppIcons.SHIRT: shirt(p); return true;
            case AppIcons.PAW: paw(p); return true;
            case AppIcons.BUILDING: building(p); return true;
            case AppIcons.BOX: box(p); return true;
            case AppIcons.PHONE: phone(p); return true;
            case AppIcons.SLIDERS: sliders(p); return true;
            case AppIcons.CHART: chart(p); return true;
            case AppIcons.LAYERS: layers(p); return true;
            case AppIcons.HEART: heart(p); return true;
            case AppIcons.LOCK: lock(p); return true;
            case AppIcons.GEAR: gear(p); return true;
            case AppIcons.BACK: back(p); return true;
            case AppIcons.UP: up(p); return true;
            case AppIcons.DOWN: down(p); return true;
            case AppIcons.SHARE: share(p); return true;
            default: return false;
        }
    }

    // ---- formas auxiliares -------------------------------------

    private static Path circ(float cx, float cy, float r) {
        Path p = new Path();
        p.addOval(new RectF(cx - r, cy - r, cx + r, cy + r),
                Path.Direction.CW);
        return p;
    }

    private static Path rr(float l, float t, float r, float b,
                           float rad) {
        Path p = new Path();
        p.addRoundRect(new RectF(l, t, r, b), rad, rad,
                Path.Direction.CW);
        return p;
    }

    /** Estrela de 4 pontas côncava (faísca), raios rx/ry. */
    private static Path spark4(float cx, float cy,
                               float rx, float ry) {
        Path p = new Path();
        p.moveTo(cx, cy - ry);
        p.quadTo(cx, cy, cx + rx, cy);
        p.quadTo(cx, cy, cx, cy + ry);
        p.quadTo(cx, cy, cx - rx, cy);
        p.quadTo(cx, cy, cx, cy - ry);
        p.close();
        return p;
    }

    /** Coração redondo centrado em (cx,cy), meia-largura s. */
    private static Path heartPath(float cx, float cy, float s) {
        Path p = new Path();
        p.moveTo(cx, cy + s * 0.95f);
        p.cubicTo(cx - s * 1.25f, cy + s * 0.25f,
                cx - s * 1.05f, cy - s * 0.95f,
                cx - s * 0.48f, cy - s * 0.95f);
        p.cubicTo(cx - s * 0.15f, cy - s * 0.95f,
                cx, cy - s * 0.62f, cx, cy - s * 0.42f);
        p.cubicTo(cx, cy - s * 0.62f,
                cx + s * 0.15f, cy - s * 0.95f,
                cx + s * 0.48f, cy - s * 0.95f);
        p.cubicTo(cx + s * 1.05f, cy - s * 0.95f,
                cx + s * 1.25f, cy + s * 0.25f,
                cx, cy + s * 0.95f);
        p.close();
        return p;
    }

    /** Alfinete de mapa redondo: cabeça circular, ponta embaixo. */
    private static Path pinPath(float cx, float top, float r,
                                float tipY) {
        Path p = new Path();
        p.moveTo(cx, tipY);
        p.cubicTo(cx - r * 0.95f, tipY - r * 1.15f,
                cx - r, top + r * 1.15f, cx - r, top + r);
        p.arcTo(new RectF(cx - r, top, cx + r, top + 2 * r),
                180, 180, false);
        p.cubicTo(cx + r, top + r * 1.15f,
                cx + r * 0.95f, tipY - r * 1.15f, cx, tipY);
        p.close();
        return p;
    }

    // ---- 27 GLOBE ------------------------------------------------
    // Sam: globo cheio, meridianos recortados. Xia: esfera de
    // vidro com órbita inclinada e faísca. App: círculo fino com
    // elipse. Red: octógono angular, meridiano em zigue-zague.
    private static void globe(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.circle(48, 52, 31);
            p.cutStroke(5.5f);
            p.oval(33, 21, 63, 83);
            p.line(17, 52, 79, 52);
            p.arc(24, 33, 72, 71, 15, 150);
            p.accentMark(74, 26, 1f);
        } else if (p.xia()) {
            Path orb = circ(45, 53, 27);
            p.gradient(orb, p.pale, p.main);
            p.highlight(orb);
            p.canvas.save();
            p.canvas.rotate(-18f, 50f, 50f);
            p.strokeAccent(5f);
            p.arc(14, 34, 86, 66, 200, 215);
            p.canvas.restore();
            p.strokeDetail(4f);
            p.oval(33, 26, 57, 80);
            p.accentMark(76, 24, 0.95f);
        } else if (p.app()) {
            p.strokeMain(4.2f); p.circle(50, 50, 30);
            p.oval(37, 20, 63, 80);
            p.line(20, 50, 80, 50);
            p.accentMark(50, 50, 0.8f);
        } else {
            p.fillInk();
            p.polyFill(36, 18, 64, 18, 82, 36, 82, 64,
                    64, 82, 36, 82, 18, 64, 18, 36);
            p.strokeMain(8f);
            p.path(p.poly(36, 18, 64, 18, 82, 36, 82, 64,
                    64, 82, 36, 82, 18, 64, 18, 36));
            p.strokeAccent(6f);
            p.line(50, 20, 38, 50); p.line(38, 50, 50, 80);
            p.line(20, 50, 80, 50);
            p.accentMark(74, 26, 1f);
        }
    }

    // ---- 28 PIN --------------------------------------------------
    // Sam: alfinete cheio, miolo branco. Xia: vidro com sombra
    // no chão e faísca na ponta. App: contorno fino, ponto azul.
    // Red: losango angular com triângulo interno.
    private static void pin(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.path(pinPath(48, 17, 27, 84));
            p.fillDetail(); p.circle(48, 44, 12);
            p.fillAccent(); p.circle(48, 44, 6);
            p.accentMark(76, 24, 0.85f);
        } else if (p.xia()) {
            p.strokeAccent(5f); p.oval(30, 76, 70, 86);
            Path body = pinPath(50, 15, 26, 78);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillDetail(); p.circle(50, 41, 11);
            p.fillAccent();
            p.path(p.star(50, 41, 7.5f, 2.6f, 4, -90));
            p.accentMark(75, 22, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(pinPath(50, 18, 25, 82));
            p.accentMark(50, 43, 1.15f);
        } else {
            p.fillInk();
            p.polyFill(50, 16, 76, 38, 62, 62, 50, 84,
                    38, 62, 24, 38);
            p.strokeMain(8f);
            p.path(p.poly(50, 16, 76, 38, 62, 62, 50, 84,
                    38, 62, 24, 38));
            p.fillAccent();
            p.polyFill(50, 30, 62, 48, 38, 48);
            p.fillDetail(); p.circle(50, 43, 3.5f);
        }
    }

    // ---- 29 FLASK ------------------------------------------------
    // Sam: balão de fundo redondo cheio, líquido complementar.
    // Xia: erlenmeyer cônico de vidro com bolhas. App: frasco
    // fino de gargalo estreito. Red: triângulo cortado, líquido
    // em zigue-zague neon.
    private static void flask(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.rrect(41, 16, 59, 34, 6);
            p.circle(50, 57, 27);
            p.fillAccent(); p.oval(27, 52, 73, 82);
            p.fillDetail();
            p.circle(42, 64, 4); p.circle(56, 71, 3);
            p.circle(58, 58, 2.4f);
            p.fillDetail(); p.rrect(38, 14, 62, 21, 4);
        } else if (p.xia()) {
            Path cone = p.poly(42, 18, 58, 18, 58, 36,
                    78, 78, 70, 84, 30, 84, 22, 78, 42, 36);
            p.gradient(cone, p.pale, p.main);
            p.highlight(cone);
            p.fillAccent();
            p.polyFill(33, 62, 67, 62, 74, 78, 68, 82,
                    32, 82, 26, 78);
            p.fillDetail();
            p.circle(44, 71, 3.4f); p.circle(57, 75, 2.6f);
            p.circle(50, 50, 2.6f);
            p.accentMark(74, 24, 0.9f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.line(43, 18, 57, 18);
            p.line(45, 18, 45, 40); p.line(55, 18, 55, 40);
            p.arc(24, 38, 76, 84, -55, 290);
            p.strokeAccent(4.2f); p.line(32, 66, 68, 66);
            p.accentMark(50, 75, 0.75f);
        } else {
            p.fillInk();
            p.polyFill(40, 16, 62, 16, 62, 34, 82, 76,
                    74, 84, 26, 84, 18, 76, 40, 34);
            p.strokeMain(8f);
            p.path(p.poly(40, 16, 62, 16, 62, 34, 82, 76,
                    74, 84, 26, 84, 18, 76, 40, 34));
            p.strokeAccent(6.5f);
            p.line(30, 64, 42, 56); p.line(42, 56, 54, 64);
            p.line(54, 64, 70, 56);
            p.accentMark(72, 24, 0.9f);
        }
    }

    // ---- 30 WHEEL ------------------------------------------------
    // Sam: roda-gigante cheia com cabines-bolha. Xia: aro de
    // vidro, cabines em gota e faísca no topo. App: aro fino
    // com raios. Red: roda octogonal angular, cabines-cunha.
    private static void wheel(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.strokeMain(8f); p.circle(50, 44, 25);
            p.strokeMain(6f);
            p.line(50, 44, 34, 82); p.line(50, 44, 66, 82);
            p.fillAccent();
            p.circle(50, 19, 7); p.circle(75, 44, 7);
            p.circle(25, 44, 7); p.circle(50, 69, 7);
            p.fillDetail(); p.circle(50, 44, 8);
            p.fillMain(); p.circle(50, 44, 4);
        } else if (p.xia()) {
            Path ring = circ(50, 45, 27);
            p.stroke(p.pale, 9f); p.path(ring);
            p.strokeMain(5f); p.circle(50, 45, 27);
            p.strokeDetail(4f);
            p.line(50, 45, 50, 18); p.line(50, 45, 74, 58);
            p.line(50, 45, 26, 58);
            p.line(50, 45, 36, 82); p.line(50, 45, 64, 82);
            p.fillAccent();
            p.path(pinPath(50, 12, 7, 30));
            p.path(pinPath(76, 50, 7, 68));
            p.path(pinPath(24, 50, 7, 68));
            p.fillDetail(); p.circle(50, 45, 6);
            p.accentMark(78, 20, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f); p.circle(50, 43, 26);
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(i * 60 - 90);
                p.line(50, 43,
                        50 + (float) Math.cos(a) * 26,
                        43 + (float) Math.sin(a) * 26);
            }
            p.line(50, 43, 37, 82); p.line(50, 43, 63, 82);
            p.accentMark(50, 43, 1f);
        } else {
            p.strokeMain(8.5f);
            p.path(p.poly(36, 18, 64, 18, 80, 34, 80, 58,
                    64, 72, 36, 72, 20, 58, 20, 34));
            p.strokeAccent(6f);
            p.line(50, 45, 50, 20); p.line(50, 45, 78, 45);
            p.line(50, 45, 22, 45); p.line(50, 45, 50, 70);
            p.line(42, 68, 32, 84); p.line(58, 68, 68, 84);
            p.fillAccent();
            p.polyFill(43, 12, 57, 12, 50, 24);
            p.polyFill(76, 62, 86, 74, 66, 74);
            p.fillDetail(); p.circle(50, 45, 5);
        }
    }

    // ---- 31 PENCIL -----------------------------------------------
    // Sam: lápis gordo diagonal, borracha complementar. Xia:
    // lápis vertical de vidro, ponta com faísca. App: contorno
    // fino no ângulo oposto. Red: lápis angular bem inclinado,
    // ponta-cunha.
    private static void pencil(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.canvas.save(); p.canvas.rotate(45f, 50f, 50f);
            p.fillAccent(); p.rrect(38, 14, 62, 28, 7);
            p.fillMain(); p.rrect(38, 26, 62, 66, 4);
            p.fillDetail(); p.rrect(43, 30, 49, 62, 3);
            p.fillPale();
            p.polyFill(38, 66, 62, 66, 50, 86);
            p.fillInk(); p.polyFill(45, 77, 55, 77, 50, 86);
            p.canvas.restore();
        } else if (p.xia()) {
            Path body = rr(39, 24, 61, 64, 5);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillAccent(); p.rrect(39, 14, 61, 26, 6);
            p.fillDetail(); p.rrect(39, 60, 61, 66, 3);
            p.fillPale(); p.polyFill(39, 66, 61, 66, 50, 85);
            p.fillInk(); p.polyFill(45, 77, 55, 77, 50, 85);
            p.accentMark(72, 30, 0.9f);
        } else if (p.app()) {
            p.canvas.save(); p.canvas.rotate(-45f, 50f, 50f);
            p.strokeMain(4.2f);
            p.rrect(40, 16, 60, 66, 3);
            p.line(40, 28, 60, 28);
            p.path(p.poly(40, 66, 60, 66, 50, 84));
            p.strokeAccent(4.2f); p.line(50, 34, 50, 60);
            p.canvas.restore();
        } else {
            p.canvas.save(); p.canvas.rotate(28f, 50f, 50f);
            p.fillInk(); p.rect(37, 22, 63, 64);
            p.strokeMain(8f); p.rect(37, 22, 63, 64);
            p.fillAccent(); p.rect(37, 12, 63, 22);
            p.fillAccent(); p.polyFill(37, 64, 63, 64, 50, 86);
            p.fillDetail(); p.polyFill(45, 76, 55, 76, 50, 86);
            p.canvas.restore();
            p.accentMark(76, 20, 0.85f);
        }
    }

    // ---- 32 GRID -------------------------------------------------
    // Sam: 2x2 blocos cheios, um complementar. Xia: 3x3 de
    // vidro com faísca. App: 2x2 contornos finos, um ponto.
    // Red: 2x2 quadrados de canto cortado, um em cunha.
    private static void grid(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.rrect(18, 18, 46, 46, 11);
            p.rrect(54, 54, 82, 82, 11);
            p.rrect(18, 54, 46, 82, 11);
            p.fillAccent(); p.rrect(54, 18, 82, 46, 11);
            p.fillDetail(); p.circle(32, 32, 5);
        } else if (p.xia()) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    float x = 18 + col * 23, y = 18 + row * 23;
                    Path cell = rr(x, y, x + 18, y + 18, 6);
                    if (row == 0 && col == 2) {
                        p.fillAccent(); p.path(cell);
                    } else {
                        p.gradient(cell, p.pale, p.main);
                    }
                }
            }
            p.accentMark(80, 80, 0.75f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.rrect(20, 20, 46, 46, 6);
            p.rrect(54, 20, 80, 46, 6);
            p.rrect(20, 54, 46, 80, 6);
            p.rrect(54, 54, 80, 80, 6);
            p.accentMark(67, 67, 1f);
        } else {
            p.fillInk();
            p.polyFill(18, 26, 26, 18, 46, 18, 46, 46, 18, 46);
            p.polyFill(54, 18, 82, 18, 82, 38, 74, 46, 54, 46);
            p.polyFill(18, 54, 46, 54, 46, 82, 26, 82, 18, 74);
            p.strokeMain(7f);
            p.path(p.poly(18, 26, 26, 18, 46, 18, 46, 46, 18, 46));
            p.path(p.poly(54, 18, 82, 18, 82, 38, 74, 46, 54, 46));
            p.path(p.poly(18, 54, 46, 54, 46, 82, 26, 82, 18, 74));
            p.fillAccent();
            p.polyFill(54, 54, 82, 54, 82, 82, 54, 82);
            p.fillDetail();
            p.polyFill(60, 76, 76, 60, 76, 76);
        }
    }

    // ---- 33 EXIT -------------------------------------------------
    // Sam: porta cheia arredondada, seta branca saindo. Xia:
    // porta entreaberta em trapézio de vidro, seta âmbar. App:
    // batente fino e seta em linha. Red: colchete angular e
    // seta-cunha grossa.
    private static void exit(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.rrect(20, 16, 58, 84, 12);
            p.fillDetail(); p.circle(50, 50, 4);
            p.strokeAccent(9f);
            p.line(46, 50, 74, 50);
            p.line(63, 38, 76, 50); p.line(63, 62, 76, 50);
        } else if (p.xia()) {
            Path door = p.poly(26, 20, 56, 14, 56, 86, 26, 80);
            p.gradient(door, p.pale, p.main);
            p.highlight(door);
            p.fillDetail(); p.circle(48, 50, 3.6f);
            p.strokeAccent(7f);
            p.line(48, 50, 76, 50);
            p.line(65, 39, 77, 50); p.line(65, 61, 77, 50);
            p.accentMark(72, 22, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.line(58, 18, 28, 18); p.line(28, 18, 28, 82);
            p.line(28, 82, 58, 82);
            p.strokeAccent(4.2f);
            p.line(42, 50, 78, 50);
            p.line(67, 39, 78, 50); p.line(67, 61, 78, 50);
        } else {
            p.strokeMain(9f);
            p.line(56, 16, 22, 16); p.line(22, 16, 22, 84);
            p.line(22, 84, 56, 84);
            p.fillAccent();
            p.polyFill(38, 42, 62, 42, 62, 32, 84, 50,
                    62, 68, 62, 58, 38, 58);
        }
    }

    // ---- 34 REFRESH ----------------------------------------------
    // Sam: dois arcos gordos com cabeças-bolha. Xia: arco único
    // de vidro com faísca. App: círculo fino quase fechado, uma
    // setinha. Red: arco octogonal segmentado, seta-cunha.
    private static void refresh(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.strokeMain(10f);
            p.arc(22, 22, 78, 78, -60, 150);
            p.arc(22, 22, 78, 78, 120, 150);
            p.fillAccent(); p.circle(72, 30, 9);
            p.fillMain(); p.circle(28, 70, 9);
            p.fillDetail();
            p.circle(72, 30, 3.6f); p.circle(28, 70, 3.6f);
        } else if (p.xia()) {
            p.stroke(p.pale, 10f);
            p.arc(22, 22, 78, 78, -40, 290);
            p.strokeMain(6f);
            p.arc(22, 22, 78, 78, -40, 290);
            p.fillAccent();
            p.polyFill(64, 14, 84, 30, 60, 36);
            p.accentMark(50, 50, 1f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.arc(22, 22, 78, 78, -30, 320);
            p.strokeAccent(4.2f);
            p.line(70, 18, 76, 32); p.line(62, 24, 76, 32);
        } else {
            p.strokeMain(9f);
            p.line(64, 18, 82, 36); p.line(82, 36, 82, 58);
            p.line(36, 82, 18, 64); p.line(18, 64, 18, 42);
            p.fillAccent();
            p.polyFill(44, 12, 68, 12, 56, 30);
            p.polyFill(56, 84, 32, 84, 44, 68);
            p.fillDetail(); p.circle(50, 50, 4.5f);
        }
    }

    // ---- 35 WARNING ----------------------------------------------
    // Sempre triângulo com exclamação; muda o corpo: Sam cheio
    // redondo, Xia vidro, App contorno fino, Red cortado neon.
    private static void warning(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            Path tri = new Path();
            tri.moveTo(50, 16);
            tri.quadTo(54, 16, 58, 24);
            tri.lineTo(82, 70);
            tri.quadTo(86, 80, 76, 80);
            tri.lineTo(24, 80);
            tri.quadTo(14, 80, 18, 70);
            tri.lineTo(42, 24);
            tri.quadTo(46, 16, 50, 16);
            tri.close();
            p.fillMain(); p.path(tri);
            p.fillDetail();
            p.rrect(45.5f, 40, 54.5f, 62, 4.5f);
            p.circle(50, 71, 4.5f);
            p.accentMark(78, 22, 0.8f);
        } else if (p.xia()) {
            Path tri = p.poly(50, 15, 84, 80, 16, 80);
            p.gradient(tri, p.pale, p.main);
            p.highlight(tri);
            p.fillAccent();
            p.rrect(45.5f, 38, 54.5f, 60, 4.5f);
            p.circle(50, 70, 4.8f);
            p.accentMark(76, 20, 0.75f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(p.poly(50, 18, 82, 80, 18, 80));
            p.strokeAccent(5f); p.line(50, 42, 50, 60);
            p.accentMark(50, 70, 0.95f);
        } else {
            p.fillInk();
            p.polyFill(50, 14, 86, 78, 74, 84, 26, 84, 14, 78);
            p.strokeMain(8f);
            p.path(p.poly(50, 14, 86, 78, 74, 84, 26, 84, 14, 78));
            p.fillAccent();
            p.polyFill(45, 38, 55, 38, 52, 60, 48, 60);
            p.polyFill(45, 66, 55, 66, 50, 76);
        }
    }

    // ---- 36 SPARKLE ----------------------------------------------
    // Sam: faísca grande cheia + bolha. Xia: faísca de vidro +
    // estrelinhas âmbar. App: contorno fino + ponto. Red:
    // explosão angular de 8 pontas.
    private static void sparkle(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.path(spark4(44, 52, 28, 34));
            p.fillDetail(); p.circle(38, 40, 5);
            p.fillAccent(); p.path(spark4(72, 28, 11, 13));
            p.accentMark(74, 70, 0.8f);
        } else if (p.xia()) {
            Path big = spark4(46, 52, 27, 33);
            p.gradient(big, p.pale, p.main);
            p.highlight(big);
            p.fillAccent();
            p.path(p.star(74, 26, 11, 3.6f, 4, -90));
            p.path(p.star(72, 72, 8, 2.6f, 4, -90));
            p.fillDetail(); p.circle(46, 52, 4);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(spark4(48, 50, 24, 31));
            p.accentMark(74, 26, 1f);
            p.strokeAccent(4.2f);
            p.path(spark4(72, 72, 8, 10));
        } else {
            p.fillMain();
            p.path(p.star(48, 50, 34, 13, 8, -90));
            p.fillInk();
            p.path(p.star(48, 50, 20, 8, 8, -67.5f));
            p.fillAccent();
            p.polyFill(48, 34, 58, 50, 48, 66, 38, 50);
            p.accentMark(76, 22, 0.9f);
        }
    }

    // ---- 37 TARGET -----------------------------------------------
    // Sam: discos concêntricos cheios. Xia: alvo de vidro com
    // flecha diagonal. App: anéis finos. Red: octógonos com
    // flecha-cunha.
    private static void target(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.circle(48, 52, 32);
            p.fillDetail(); p.circle(48, 52, 21);
            p.fillAccent(); p.circle(48, 52, 11);
            p.fillDetail(); p.circle(48, 52, 4.5f);
            p.accentMark(76, 24, 0.8f);
        } else if (p.xia()) {
            Path outer = circ(44, 56, 29);
            p.gradient(outer, p.pale, p.main);
            p.highlight(outer);
            p.fillDetail(); p.circle(44, 56, 18);
            p.fillAccent(); p.circle(44, 56, 8.5f);
            p.strokeInk(5f); p.line(44, 56, 76, 24);
            p.fillAccent();
            p.polyFill(76, 16, 84, 16, 84, 24, 76, 32);
            p.polyFill(68, 24, 76, 32, 68, 32);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.circle(50, 50, 31);
            p.circle(50, 50, 19);
            p.accentMark(50, 50, 1.4f);
        } else {
            p.strokeMain(8f);
            p.path(p.poly(34, 18, 66, 18, 82, 34, 82, 66,
                    66, 82, 34, 82, 18, 66, 18, 34));
            p.strokeAccent(6f);
            p.path(p.poly(40, 32, 60, 32, 68, 40, 68, 60,
                    60, 68, 40, 68, 32, 60, 32, 40));
            p.fillAccent();
            p.polyFill(50, 40, 60, 50, 50, 60, 40, 50);
            p.strokeDetail(5f); p.line(56, 44, 80, 20);
            p.accentMark(78, 20, 0.8f);
        }
    }

    // ---- 38 SHIRT ------------------------------------------------
    // Sam: camiseta cheia, gola complementar. Xia: camiseta de
    // vidro com bolso e faísca. App: contorno fino. Red: regata
    // angular cortada com faixa neon.
    private static void shirt(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            Path tee = new Path();
            tee.moveTo(36, 20); tee.lineTo(22, 28);
            tee.lineTo(15, 48); tee.lineTo(30, 54);
            tee.lineTo(30, 82); tee.quadTo(30, 85, 34, 85);
            tee.lineTo(66, 85); tee.quadTo(70, 85, 70, 82);
            tee.lineTo(70, 54); tee.lineTo(85, 48);
            tee.lineTo(78, 28); tee.lineTo(64, 20);
            tee.quadTo(50, 34, 36, 20);
            tee.close();
            p.fillMain(); p.path(tee);
            p.strokeAccent(6f);
            p.arc(38, 14, 62, 38, 15, 150);
            p.fillDetail(); p.rrect(40, 56, 60, 64, 4);
        } else if (p.xia()) {
            Path tee = p.poly(37, 18, 20, 27, 14, 47, 29, 53,
                    29, 84, 71, 84, 71, 53, 86, 47, 80, 27, 63, 18,
                    56, 29, 44, 29);
            p.gradient(tee, p.pale, p.main);
            p.highlight(tee);
            p.fillAccent(); p.rrect(42, 56, 58, 70, 4);
            p.fillDetail(); p.circle(50, 63, 3);
            p.accentMark(74, 22, 0.75f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(p.poly(37, 20, 22, 28, 16, 47, 30, 53,
                    30, 82, 70, 82, 70, 53, 84, 47, 78, 28, 63, 20,
                    55, 31, 45, 31));
            p.strokeAccent(4.2f);
            p.arc(39, 15, 61, 37, 20, 140);
        } else {
            p.fillInk();
            p.polyFill(34, 16, 18, 30, 26, 46, 32, 42,
                    32, 84, 68, 84, 68, 42, 74, 46, 82, 30, 66, 16,
                    58, 28, 42, 28);
            p.strokeMain(7.5f);
            p.path(p.poly(34, 16, 18, 30, 26, 46, 32, 42,
                    32, 84, 68, 84, 68, 42, 74, 46, 82, 30, 66, 16,
                    58, 28, 42, 28));
            p.fillAccent();
            p.polyFill(32, 62, 68, 50, 68, 62, 32, 74);
            p.fillDetail(); p.circle(50, 40, 4);
        }
    }

    // ---- 39 PAW --------------------------------------------------
    // Sam: patinha cheia, um dedo complementar. Xia: almofada
    // de vidro com faísca. App: contornos finos. Red: almofada
    // poligonal com marcas de garra.
    private static void paw(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.oval(28, 50, 72, 84);
            p.oval(16, 34, 32, 56);
            p.oval(34, 22, 48, 44);
            p.oval(68, 34, 84, 56);
            p.fillAccent(); p.oval(52, 22, 66, 44);
            p.fillDetail(); p.oval(40, 60, 56, 72);
        } else if (p.xia()) {
            Path pad = new Path();
            pad.addOval(new RectF(29, 50, 71, 84),
                    Path.Direction.CW);
            p.gradient(pad, p.pale, p.main);
            p.highlight(pad);
            p.fillMain();
            p.oval(17, 36, 31, 56);
            p.oval(35, 24, 47, 44);
            p.oval(53, 24, 65, 44);
            p.oval(69, 36, 83, 56);
            p.fillAccent();
            p.path(p.star(50, 67, 8, 2.8f, 4, -90));
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.oval(30, 52, 70, 82);
            p.oval(18, 36, 31, 55);
            p.oval(35, 25, 47, 44);
            p.oval(53, 25, 65, 44);
            p.oval(69, 36, 82, 55);
            p.accentMark(50, 67, 0.9f);
        } else {
            p.strokeAccent(6f);
            p.line(28, 18, 22, 36); p.line(44, 14, 40, 34);
            p.line(60, 14, 64, 34); p.line(76, 18, 82, 36);
            p.fillInk();
            p.polyFill(50, 44, 74, 56, 70, 80, 58, 86,
                    42, 86, 30, 80, 26, 56);
            p.strokeMain(8f);
            p.path(p.poly(50, 44, 74, 56, 70, 80, 58, 86,
                    42, 86, 30, 80, 26, 56));
            p.fillAccent();
            p.polyFill(50, 58, 62, 70, 50, 80, 38, 70);
        }
    }

    // ---- 40 BUILDING ---------------------------------------------
    // Sam: torre cheia arredondada, janelas brancas. Xia: duas
    // torres de vidro. App: prédio fino, poucas janelas. Red:
    // arranha-céu angular de topo cortado.
    private static void building(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.rrect(28, 14, 72, 86, 12);
            p.fillDetail();
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 2; c++) {
                    p.rrect(37 + c * 16, 26 + r * 15,
                            47 + c * 16, 34 + r * 15, 3);
                }
            }
            p.fillAccent(); p.rrect(43, 70, 57, 86, 6);
        } else if (p.xia()) {
            Path back = rr(54, 30, 82, 86, 8);
            p.fillPale(); p.path(back);
            Path front = rr(20, 16, 58, 86, 9);
            p.gradient(front, p.pale, p.main);
            p.highlight(front);
            p.fillDetail();
            for (int r = 0; r < 4; r++) {
                p.rrect(28, 27 + r * 14, 36, 34 + r * 14, 2.5f);
                p.rrect(42, 27 + r * 14, 50, 34 + r * 14, 2.5f);
            }
            p.fillAccent();
            p.rrect(63, 42, 73, 50, 2.5f);
            p.rrect(63, 58, 73, 66, 2.5f);
            p.accentMark(72, 20, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.rrect(30, 16, 70, 84, 4);
            p.line(22, 84, 78, 84);
            p.strokeAccent(4.2f);
            p.line(41, 32, 47, 32); p.line(55, 32, 61, 32);
            p.line(41, 47, 47, 47); p.line(55, 47, 61, 47);
            p.line(50, 84, 50, 66);
        } else {
            p.fillInk();
            p.polyFill(30, 84, 30, 30, 58, 14, 72, 14, 72, 84);
            p.strokeMain(8f);
            p.path(p.poly(30, 84, 30, 30, 58, 14, 72, 14, 72, 84));
            p.strokeAccent(6f);
            p.line(38, 38, 64, 38); p.line(38, 54, 64, 54);
            p.line(38, 70, 52, 70);
            p.fillAccent();
            p.polyFill(58, 84, 72, 84, 72, 64);
        }
    }

    // ---- 41 BOX --------------------------------------------------
    // Sam: cubo cheio arredondado com fita. Xia: caixa aberta
    // de vidro, abas e faísca saindo. App: cubo isométrico em
    // linha fina. Red: engradado angular com diagonais.
    private static void box(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.polyFill(50, 16, 82, 32, 82, 68, 50, 84,
                    18, 68, 18, 32);
            p.fillAccent();
            p.polyFill(50, 16, 82, 32, 50, 48, 18, 32);
            p.strokeDetail(5.5f);
            p.line(50, 48, 50, 84);
            p.line(18, 32, 50, 48); p.line(82, 32, 50, 48);
        } else if (p.xia()) {
            Path body = p.poly(24, 44, 76, 44, 70, 84, 30, 84);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillPale();
            p.polyFill(24, 44, 14, 30, 34, 24, 44, 44);
            p.polyFill(76, 44, 86, 30, 66, 24, 56, 44);
            p.fillAccent(); p.rrect(44, 44, 56, 84, 3);
            p.accentMark(50, 20, 1f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(p.poly(50, 18, 80, 34, 80, 66, 50, 82,
                    20, 66, 20, 34));
            p.line(20, 34, 50, 50); p.line(80, 34, 50, 50);
            p.strokeAccent(4.2f); p.line(50, 50, 50, 82);
        } else {
            p.fillInk();
            p.polyFill(20, 28, 72, 16, 84, 28, 84, 76,
                    72, 84, 20, 84);
            p.strokeMain(8f);
            p.path(p.poly(20, 28, 72, 16, 84, 28, 84, 76,
                    72, 84, 20, 84));
            p.strokeAccent(6.5f);
            p.line(20, 28, 84, 76); p.line(84, 28, 20, 84);
            p.accentMark(76, 20, 0.8f);
        }
    }

    // ---- 42 PHONE ------------------------------------------------
    // Sam: celular cheio, tela branca. Xia: celular de vidro
    // levemente inclinado com faísca. App: contorno fino.
    // Red: celular angular de canto cortado, tela neon.
    private static void phone(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.rrect(30, 14, 70, 86, 13);
            p.fillDetail(); p.rrect(37, 25, 63, 70, 7);
            p.fillAccent(); p.circle(50, 78, 4);
            p.fillMain(); p.circle(56, 38, 6);
            p.fillAccent(); p.circle(45, 54, 7);
        } else if (p.xia()) {
            p.canvas.save(); p.canvas.rotate(-7f, 50f, 50f);
            Path body = rr(31, 14, 69, 86, 11);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillDetail(); p.rrect(38, 26, 62, 68, 6);
            p.fillAccent();
            p.path(p.star(50, 47, 10, 3.4f, 4, -90));
            p.fillDetail(); p.rrect(44, 76, 56, 80, 2);
            p.canvas.restore();
            p.accentMark(76, 22, 0.85f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.rrect(33, 16, 67, 84, 9);
            p.line(44, 76, 56, 76);
            p.accentMark(50, 30, 0.8f);
        } else {
            p.fillInk();
            p.polyFill(32, 26, 44, 14, 68, 14, 68, 86, 32, 86);
            p.strokeMain(8f);
            p.path(p.poly(32, 26, 44, 14, 68, 14, 68, 86, 32, 86));
            p.fillAccent();
            p.polyFill(40, 30, 60, 30, 60, 62, 40, 70);
            p.fillDetail(); p.rect(44, 76, 56, 80);
        }
    }

    // ---- 43 SLIDERS ----------------------------------------------
    // Sam: trilhas-pílula cheias horizontais. Xia: controles
    // verticais de vidro. App: linhas finas, botões pequenos.
    // Red: barras verticais angulares, botões-cunha.
    private static void sliders(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            float[] y = {30, 50, 70};
            float[] x = {62, 38, 56};
            for (int i = 0; i < 3; i++) {
                p.fillPale(); p.rrect(16, y[i] - 6, 84, y[i] + 6, 6);
                p.fillMain(); p.rrect(16, y[i] - 6, x[i], y[i] + 6, 6);
                p.fillAccent(); p.circle(x[i], y[i], 9);
                p.fillDetail(); p.circle(x[i] - 2.5f, y[i] - 2.5f, 2.8f);
            }
        } else if (p.xia()) {
            float[] x = {30, 50, 70};
            float[] top = {38, 24, 48};
            for (int i = 0; i < 3; i++) {
                Path track = rr(x[i] - 6, 16, x[i] + 6, 84, 6);
                p.fillPale(); p.path(track);
                Path fill = rr(x[i] - 6, top[i], x[i] + 6, 84, 6);
                p.gradient(fill, p.pale, p.main);
                p.fillAccent(); p.circle(x[i], top[i], 8);
                p.fillDetail(); p.circle(x[i], top[i], 3);
            }
            p.accentMark(82, 18, 0.7f);
        } else if (p.app()) {
            float[] y = {30, 50, 70};
            float[] x = {60, 40, 55};
            p.strokeMain(4.2f);
            for (int i = 0; i < 3; i++) {
                p.line(18, y[i], 82, y[i]);
                p.fillDetail(); p.circle(x[i], y[i], 7);
                p.strokeMain(4.2f); p.circle(x[i], y[i], 7);
            }
            p.accentMark(60, 30, 0.8f);
        } else {
            float[] x = {28, 50, 72};
            float[] y = {36, 62, 28};
            p.strokeMain(9f);
            for (int i = 0; i < 3; i++) {
                p.line(x[i], 16, x[i], 84);
            }
            p.fillAccent();
            for (int i = 0; i < 3; i++) {
                p.polyFill(x[i] - 11, y[i], x[i], y[i] - 10,
                        x[i] + 11, y[i], x[i], y[i] + 10);
            }
            p.fillDetail();
            for (int i = 0; i < 3; i++) p.circle(x[i], y[i], 3);
        }
    }

    // ---- 44 CHART ------------------------------------------------
    // Sam: barras cheias arredondadas subindo. Xia: área de
    // vidro em montanha com faísca no pico. App: eixos finos e
    // linha com pontos. Red: barras cortadas + seta zigue-zague.
    private static void chart(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.rrect(18, 56, 32, 84, 7);
            p.rrect(38, 42, 52, 84, 7);
            p.rrect(58, 28, 72, 84, 7);
            p.fillAccent(); p.rrect(75, 16, 85, 84, 5);
            p.fillDetail(); p.circle(25, 64, 3);
        } else if (p.xia()) {
            Path area = new Path();
            area.moveTo(16, 82);
            area.lineTo(16, 62);
            area.quadTo(32, 44, 46, 56);
            area.quadTo(60, 66, 72, 34);
            area.quadTo(78, 22, 84, 26);
            area.lineTo(84, 82);
            area.close();
            p.gradient(area, p.pale, p.main);
            p.highlight(area);
            p.strokeAccent(5.5f);
            p.line(16, 62, 38, 50); p.line(38, 50, 56, 60);
            p.line(56, 60, 76, 30);
            p.accentMark(78, 20, 0.95f);
            p.fillDetail(); p.circle(38, 50, 3.6f);
            p.circle(56, 60, 3.6f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.line(20, 16, 20, 82); p.line(20, 82, 84, 82);
            p.strokeAccent(4.2f);
            p.line(28, 68, 46, 50); p.line(46, 50, 60, 60);
            p.line(60, 60, 78, 30);
            p.fillAccent();
            p.circle(28, 68, 3.6f); p.circle(46, 50, 3.6f);
            p.circle(78, 30, 3.6f);
        } else {
            p.fillInk();
            p.polyFill(16, 60, 30, 52, 30, 84, 16, 84);
            p.polyFill(38, 46, 52, 38, 52, 84, 38, 84);
            p.polyFill(60, 32, 74, 24, 74, 84, 60, 84);
            p.strokeMain(6.5f);
            p.path(p.poly(16, 60, 30, 52, 30, 84, 16, 84));
            p.path(p.poly(38, 46, 52, 38, 52, 84, 38, 84));
            p.path(p.poly(60, 32, 74, 24, 74, 84, 60, 84));
            p.strokeAccent(6.5f);
            p.line(18, 48, 44, 34); p.line(44, 34, 58, 42);
            p.line(58, 42, 80, 18);
            p.fillAccent();
            p.polyFill(66, 14, 84, 14, 80, 32);
        }
    }

    // ---- 45 LAYERS -----------------------------------------------
    // Sam: losangos cheios empilhados, topo complementar. Xia:
    // folhas de vidro translúcidas deslocadas. App: losangos em
    // contorno fino. Red: placas angulares em chevron.
    private static void layers(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillInk();
            p.polyFill(50, 48, 84, 64, 50, 80, 16, 64);
            p.fillMain();
            p.polyFill(50, 34, 84, 50, 50, 66, 16, 50);
            p.fillAccent();
            p.polyFill(50, 18, 84, 34, 50, 50, 16, 34);
            p.fillDetail(); p.circle(50, 34, 4.5f);
        } else if (p.xia()) {
            Path bottom = p.poly(50, 52, 82, 66, 50, 82, 18, 66);
            p.fillPale(); p.path(bottom);
            Path mid = p.poly(50, 38, 82, 52, 50, 68, 18, 52);
            p.gradient(mid, p.pale, p.main);
            Path top = p.poly(50, 20, 80, 34, 50, 48, 20, 34);
            p.gradient(top, p.detail, p.pale);
            p.highlight(top);
            p.accentMark(50, 34, 0.9f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(p.poly(50, 18, 82, 34, 50, 50, 18, 34));
            p.line(18, 50, 50, 66); p.line(82, 50, 50, 66);
            p.line(18, 66, 50, 82); p.line(82, 66, 50, 82);
            p.accentMark(50, 34, 0.85f);
        } else {
            p.strokeMain(8.5f);
            p.line(16, 34, 50, 18); p.line(50, 18, 84, 34);
            p.line(84, 34, 50, 50); p.line(50, 50, 16, 34);
            p.strokeAccent(8f);
            p.line(16, 54, 50, 70); p.line(50, 70, 84, 54);
            p.line(16, 72, 50, 86); p.line(50, 86, 84, 72);
            p.fillAccent();
            p.polyFill(50, 26, 62, 34, 50, 42, 38, 34);
        }
    }

    // ---- 46 HEART ------------------------------------------------
    // Sam: coração cheio com brilho branco. Xia: coração de
    // vidro com faísca. App: contorno fino, ponto azul. Red:
    // coração facetado angular.
    private static void heart(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain(); p.path(heartPath(48, 50, 30));
            p.fillDetail(); p.oval(28, 28, 44, 44);
            p.accentMark(76, 26, 0.9f);
        } else if (p.xia()) {
            Path h = heartPath(48, 52, 29);
            p.gradient(h, p.pale, p.main);
            p.highlight(h);
            p.fillAccent();
            p.path(p.star(64, 44, 9, 3f, 4, -90));
            p.accentMark(76, 22, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(heartPath(50, 50, 28));
            p.accentMark(50, 48, 1f);
        } else {
            p.fillInk();
            p.polyFill(50, 84, 20, 52, 24, 26, 42, 18,
                    50, 34, 58, 18, 76, 26, 80, 52);
            p.strokeMain(8f);
            p.path(p.poly(50, 84, 20, 52, 24, 26, 42, 18,
                    50, 34, 58, 18, 76, 26, 80, 52));
            p.strokeAccent(6f);
            p.line(50, 34, 50, 84);
            p.line(24, 26, 50, 52); p.line(76, 26, 50, 52);
            p.accentMark(78, 18, 0.8f);
        }
    }

    // ---- 47 LOCK -------------------------------------------------
    // Sam: corpo cheio arredondado, buraco branco. Xia: corpo
    // de vidro, arco claro e faísca. App: contorno fino. Red:
    // corpo cortado, buraco em triângulo neon.
    private static void lock(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.strokeMain(11f);
            p.arc(32, 14, 68, 52, 180, 180);
            p.fillMain(); p.rrect(22, 42, 78, 84, 14);
            p.fillDetail(); p.circle(50, 58, 8);
            p.rrect(45.5f, 58, 54.5f, 74, 4.5f);
            p.accentMark(78, 24, 0.8f);
        } else if (p.xia()) {
            p.stroke(p.pale, 10f);
            p.arc(33, 15, 67, 51, 180, 180);
            p.strokeMain(6f);
            p.arc(33, 15, 67, 51, 180, 180);
            Path body = rr(24, 42, 76, 84, 12);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillAccent(); p.circle(50, 59, 7.5f);
            p.rrect(46, 59, 54, 73, 4);
            p.accentMark(76, 22, 0.8f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.arc(34, 16, 66, 50, 180, 180);
            p.rrect(26, 42, 74, 82, 8);
            p.accentMark(50, 60, 1.2f);
        } else {
            p.strokeMain(9.5f);
            p.line(34, 44, 34, 26); p.line(34, 26, 48, 14);
            p.line(48, 14, 66, 14); p.line(66, 14, 66, 44);
            p.fillInk();
            p.polyFill(22, 54, 34, 42, 78, 42, 78, 84, 22, 84);
            p.strokeMain(8f);
            p.path(p.poly(22, 54, 34, 42, 78, 42, 78, 84, 22, 84));
            p.fillAccent();
            p.polyFill(50, 52, 60, 68, 54, 68, 54, 78,
                    46, 78, 46, 68, 40, 68);
        }
    }

    // ---- 48 GEAR -------------------------------------------------
    // Sam: engrenagem cheia de dentes redondos. Xia: engrenagem
    // de vidro com faísca no centro. App: engrenagem em traço
    // fino. Red: engrenagem afiada angular, centro-cunha.
    private static void gear(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.fillMain();
            p.path(p.star(50, 50, 34, 26, 8, -90));
            p.circle(50, 50, 25);
            p.fillDetail(); p.circle(50, 50, 12);
            p.fillAccent(); p.circle(50, 50, 6.5f);
        } else if (p.xia()) {
            Path g = p.star(50, 50, 34, 25, 8, -90);
            p.gradient(g, p.pale, p.main);
            p.highlight(g);
            p.fillDetail(); p.circle(50, 50, 13);
            p.fillAccent();
            p.path(p.star(50, 50, 9, 3.2f, 4, -90));
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.path(p.star(50, 50, 32, 24, 8, -90));
            p.circle(50, 50, 11);
            p.accentMark(50, 50, 0.85f);
        } else {
            p.fillInk();
            p.path(p.star(50, 50, 36, 24, 8, -90));
            p.strokeMain(7.5f);
            p.path(p.star(50, 50, 36, 24, 8, -90));
            p.fillAccent();
            p.polyFill(50, 36, 64, 58, 36, 58);
            p.fillDetail(); p.circle(50, 51, 4);
        }
    }

    // ---- 49 BACK -------------------------------------------------
    // Sempre seta/chevron para a esquerda: Sam seta gorda em
    // bolha cheia, Xia seta curva de vidro, App chevron fino,
    // Red chevron duplo angular.
    private static void back(ArtisticGlyphs.Pen p) {
        // seta girando para a esquerda em todas: retroceder
        // uma etapa por vez ate o ponto inicial da aba
        if (p.sam()) {
            p.strokeMain(10f);
            p.arc(31, 26, 79, 74, -58, 238);
            p.fillAccent();
            p.polyFill(17, 50, 41, 32, 41, 68);
            p.accentMark(78, 22, 0.8f);
        } else if (p.xia()) {
            p.stroke(p.pale, 13f);
            p.arc(31, 26, 79, 74, -58, 238);
            p.strokeMain(8f);
            p.arc(31, 26, 79, 74, -58, 238);
            p.fillAccent();
            p.polyFill(18, 50, 42, 33, 42, 67);
            p.accentMark(76, 22, 0.85f);
        } else if (p.app()) {
            p.strokeMain(4.6f);
            p.line(64, 24, 36, 50); p.line(36, 50, 64, 76);
            p.accentMark(72, 50, 0.85f);
        } else {
            p.strokeMain(10f);
            p.line(58, 20, 28, 50); p.line(28, 50, 58, 80);
            p.strokeAccent(8f);
            p.line(80, 28, 56, 50); p.line(56, 50, 80, 72);
        }
    }

    // ---- 50 UP ---------------------------------------------------
    // Sam: seta cheia arredondada. Xia: seta de vidro subindo
    // de uma base, com faísca. App: chevron fino. Red: cunha
    // dupla angular.
    private static void up(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            Path arrow = new Path();
            arrow.moveTo(50, 14);
            arrow.quadTo(54, 14, 58, 20);
            arrow.lineTo(78, 46);
            arrow.quadTo(82, 54, 74, 54);
            arrow.lineTo(62, 54); arrow.lineTo(62, 80);
            arrow.quadTo(62, 86, 56, 86);
            arrow.lineTo(44, 86);
            arrow.quadTo(38, 86, 38, 80);
            arrow.lineTo(38, 54); arrow.lineTo(26, 54);
            arrow.quadTo(18, 54, 22, 46);
            arrow.lineTo(42, 20);
            arrow.quadTo(46, 14, 50, 14);
            arrow.close();
            p.fillMain(); p.path(arrow);
            p.fillDetail(); p.rrect(45.5f, 40, 54.5f, 76, 4.5f);
            p.accentMark(76, 24, 0.8f);
        } else if (p.xia()) {
            Path arrow = p.poly(50, 14, 78, 44, 62, 44,
                    62, 72, 38, 72, 38, 44, 22, 44);
            p.gradient(arrow, p.pale, p.main);
            p.highlight(arrow);
            p.strokeAccent(6f); p.line(24, 84, 76, 84);
            p.accentMark(76, 22, 0.9f);
        } else if (p.app()) {
            p.strokeMain(4.6f);
            p.line(24, 64, 50, 36); p.line(50, 36, 76, 64);
            p.accentMark(50, 78, 0.85f);
        } else {
            p.fillAccent();
            p.polyFill(50, 14, 82, 48, 64, 48, 50, 34, 36, 48,
                    18, 48);
            p.fillMain();
            p.polyFill(50, 44, 82, 78, 64, 78, 50, 64, 36, 78,
                    18, 78);
        }
    }

    // ---- 51 DOWN -------------------------------------------------
    // Mesmas linguagens do UP, invertidas: Sam seta cheia, Xia
    // vidro com base, App chevron fino, Red cunha dupla.
    private static void down(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            Path arrow = new Path();
            arrow.moveTo(50, 86);
            arrow.quadTo(54, 86, 58, 80);
            arrow.lineTo(78, 54);
            arrow.quadTo(82, 46, 74, 46);
            arrow.lineTo(62, 46); arrow.lineTo(62, 20);
            arrow.quadTo(62, 14, 56, 14);
            arrow.lineTo(44, 14);
            arrow.quadTo(38, 14, 38, 20);
            arrow.lineTo(38, 46); arrow.lineTo(26, 46);
            arrow.quadTo(18, 46, 22, 54);
            arrow.lineTo(42, 80);
            arrow.quadTo(46, 86, 50, 86);
            arrow.close();
            p.fillMain(); p.path(arrow);
            p.fillDetail(); p.rrect(45.5f, 24, 54.5f, 60, 4.5f);
            p.accentMark(76, 76, 0.8f);
        } else if (p.xia()) {
            p.strokeAccent(6f); p.line(24, 16, 76, 16);
            Path arrow = p.poly(50, 86, 78, 56, 62, 56,
                    62, 28, 38, 28, 38, 56, 22, 56);
            p.gradient(arrow, p.main, p.pale);
            p.highlight(arrow);
            p.accentMark(76, 78, 0.9f);
        } else if (p.app()) {
            p.strokeMain(4.6f);
            p.line(24, 36, 50, 64); p.line(50, 64, 76, 36);
            p.accentMark(50, 22, 0.85f);
        } else {
            p.fillMain();
            p.polyFill(50, 56, 82, 22, 64, 22, 50, 36, 36, 22,
                    18, 22);
            p.fillAccent();
            p.polyFill(50, 86, 82, 52, 64, 52, 50, 66, 36, 52,
                    18, 52);
        }
    }

    // ---- 52 SHARE ------------------------------------------------
    // Sam: três nós cheios ligados, um complementar. Xia: seta
    // de vidro saindo da bandeja. App: nós em contorno fino.
    // Red: nós-losango angulares em zigue-zague neon.
    private static void share(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            p.strokeMain(9f);
            p.line(34, 50, 68, 28); p.line(34, 50, 68, 72);
            p.fillMain(); p.circle(30, 50, 14);
            p.fillAccent(); p.circle(72, 26, 13);
            p.fillMain(); p.circle(72, 74, 13);
            p.fillDetail();
            p.circle(30, 50, 5); p.circle(72, 26, 4.5f);
            p.circle(72, 74, 4.5f);
        } else if (p.xia()) {
            Path tray = p.poly(22, 58, 78, 58, 72, 84, 28, 84);
            p.gradient(tray, p.pale, p.main);
            p.highlight(tray);
            p.fillAccent();
            p.polyFill(50, 14, 72, 38, 58, 38, 58, 62,
                    42, 62, 42, 38, 28, 38);
            p.accentMark(76, 22, 0.85f);
        } else if (p.app()) {
            p.strokeMain(4.2f);
            p.line(36, 48, 64, 30); p.line(36, 52, 64, 70);
            p.fillDetail(); p.circle(28, 50, 10);
            p.circle(72, 26, 10); p.circle(72, 74, 10);
            p.strokeMain(4.2f);
            p.circle(28, 50, 10); p.circle(72, 26, 10);
            p.circle(72, 74, 10);
            p.accentMark(72, 26, 0.9f);
        } else {
            p.strokeMain(8.5f);
            p.line(34, 50, 66, 28); p.line(34, 50, 66, 72);
            p.fillInk();
            p.polyFill(28, 34, 44, 50, 28, 66, 12, 50);
            p.polyFill(72, 12, 86, 26, 72, 40, 58, 26);
            p.polyFill(72, 58, 85, 71, 72, 84, 59, 71);
            p.strokeAccent(6f);
            p.path(p.poly(28, 34, 44, 50, 28, 66, 12, 50));
            p.path(p.poly(72, 12, 86, 26, 72, 40, 58, 26));
            p.path(p.poly(72, 58, 85, 71, 72, 84, 59, 71));
            p.fillAccent(); p.circle(28, 50, 4);
        }
    }
}
