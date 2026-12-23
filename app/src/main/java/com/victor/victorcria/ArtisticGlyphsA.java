package com.victor.victorcria;

import android.graphics.Path;
import android.graphics.RectF;

/**
 * Lote A das composições artísticas (glifos 1..26). Cada função tem
 * desenho PRÓPRIO em cada linguagem — forma, preenchimento e caráter
 * distintos, não o mesmo glifo com outra cor:
 *
 *  - Samsung inspirado: silhueta cheia e bem redonda, cor viva,
 *    detalhe branco recortado e bolha de acento complementar.
 *  - Xiaomi inspirado: vidro quente em gradiente com reflexo
 *    interno, detalhe translúcido e faísca âmbar.
 *  - Apple inspirado: traço fino neutro, quase só contorno,
 *    geometria calma, muito ar e um ponto azul discreto.
 *  - RedMagic inspirado: formas angulares cortadas, traço grosso
 *    neon vermelho/laranja e cunha de acento.
 *
 * Só inspiração de linguagem, sem copiar material proprietário.
 * Grade 0..100, desenho entre ~16 e ~84, sem moldura/tile atrás,
 * fundo transparente; a função continua reconhecível de relance
 * (fechar é X, ajuda é ?, e assim por diante).
 */
final class ArtisticGlyphsA {
    private ArtisticGlyphsA() { }

    static boolean draw(ArtisticGlyphs.Pen p, int glyph) {
        switch (glyph) {
            case AppIcons.IMAGE: image(p); return true;
            case AppIcons.FOLDER: folder(p); return true;
            case AppIcons.BOARD: board(p); return true;
            case AppIcons.BOOK: book(p); return true;
            case AppIcons.PLAY: play(p); return true;
            case AppIcons.PALETTE: palette(p); return true;
            case AppIcons.PROFILE: profile(p); return true;
            case AppIcons.IDEA: idea(p); return true;
            case AppIcons.HELP: help(p); return true;
            case AppIcons.LINK: link(p); return true;
            case AppIcons.SAVE: save(p); return true;
            case AppIcons.CLOUD: cloud(p); return true;
            case AppIcons.DOWNLOAD: download(p); return true;
            case AppIcons.UPLOAD: upload(p); return true;
            case AppIcons.TRASH: trash(p); return true;
            case AppIcons.SEARCH: search(p); return true;
            case AppIcons.CAMERA: camera(p); return true;
            case AppIcons.MUSIC: music(p); return true;
            case AppIcons.CLOCK: clock(p); return true;
            case AppIcons.SHIELD: shield(p); return true;
            case AppIcons.EYE: eye(p); return true;
            case AppIcons.MENU: menu(p); return true;
            case AppIcons.CLOSE: close(p); return true;
            case AppIcons.PLUS: plus(p); return true;
            case AppIcons.CHECK: check(p); return true;
            case AppIcons.STAR: star(p); return true;
            default: return false;
        }
    }

    // ---- formas-base reutilizáveis --------------------------------

    private static Path rr(float l, float t, float r, float b, float rad) {
        Path path = new Path();
        path.addRoundRect(new RectF(l, t, r, b), rad, rad,
                Path.Direction.CW);
        return path;
    }

    private static Path circ(float cx, float cy, float r) {
        Path path = new Path();
        path.addCircle(cx, cy, r, Path.Direction.CW);
        return path;
    }

    private static Path ovalP(float l, float t, float r, float b) {
        Path path = new Path();
        path.addOval(new RectF(l, t, r, b), Path.Direction.CW);
        return path;
    }

    /** Nuvem lisa (Samsung/Xiaomi/Apple); o RedMagic usa facetas. */
    private static Path cloudPath() {
        Path path = new Path();
        path.moveTo(30, 74);
        path.cubicTo(18, 74, 16, 58, 26, 52);
        path.cubicTo(28, 38, 42, 30, 52, 36);
        path.cubicTo(60, 28, 76, 34, 78, 48);
        path.cubicTo(88, 54, 86, 74, 74, 74);
        path.close();
        return path;
    }

    /** Escudo liso de topo curvo (Samsung/Xiaomi/Apple). */
    private static Path shieldPath() {
        Path path = new Path();
        path.moveTo(50, 16);
        path.cubicTo(60, 24, 70, 27, 78, 28);
        path.cubicTo(78, 52, 72, 70, 50, 84);
        path.cubicTo(28, 70, 22, 52, 22, 28);
        path.cubicTo(30, 27, 40, 24, 50, 16);
        path.close();
        return path;
    }

    /** Olho amendoado liso (Samsung/Xiaomi/Apple). */
    private static Path eyePath() {
        Path path = new Path();
        path.moveTo(16, 50);
        path.cubicTo(30, 30, 70, 30, 84, 50);
        path.cubicTo(70, 70, 30, 70, 16, 50);
        path.close();
        return path;
    }

    /** Elo de corrente: retângulo arredondado girado, só contorno. */
    private static void chainLink(ArtisticGlyphs.Pen p, float cx, float cy,
                                  float w, float h, float angle, float rad) {
        int save = p.canvas.save();
        p.canvas.rotate(angle, cx, cy);
        p.rrect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, rad);
        p.canvas.restoreToCount(save);
    }

    // ---- 1 IMAGE ---------------------------------------------------

    private static void image(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // foto cheia redonda, montanhas brancas, sol de acento
            p.fillMain();
            p.rrect(17, 23, 83, 79, 16);
            p.fillDetail();
            p.polyFill(23, 73, 39, 49, 51, 63, 61, 53, 77, 73);
            p.fillAccent();
            p.circle(66, 37, 7.5f);
            p.fillDetail();
            p.circle(63.5f, 34.5f, 2.4f);
        } else if (p.xia()) {
            // foto de vidro em gradiente, reflexo e faísca âmbar
            Path frame = rr(19, 21, 81, 81, 13);
            p.gradient(frame, p.pale, p.main);
            p.highlight(frame);
            p.fillDetail();
            p.polyFill(25, 75, 42, 52, 54, 66, 63, 57, 75, 75);
            p.fillPale();
            p.circle(64, 38, 6.5f);
            p.accentMark(77, 24, 0.85f);
        } else if (p.app()) {
            // só contorno fino, montanha em linha, sol-ponto azul
            p.strokeMain(4.2f);
            p.rrect(22, 25, 78, 77, 8);
            p.strokeMain(4f);
            p.path(p.poly(28, 70, 43, 50, 54, 62, 62, 54, 72, 70));
            p.fillAccent();
            p.circle(64, 38, 3.6f);
        } else {
            // moldura angular cortada, serra neon, sol em cunha
            p.strokeMain(8f);
            p.path(p.poly(18, 30, 70, 19, 84, 33, 84, 76, 30, 84, 16, 70));
            p.strokeAccent(7f);
            p.path(p.poly(25, 72, 40, 50, 51, 63, 61, 52, 76, 72));
            p.fillAccent();
            p.polyFill(62, 30, 76, 26, 70, 40);
        }
    }

    // ---- 2 FOLDER --------------------------------------------------

    private static void folder(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // pasta cheia redonda, aba de acento, faixa branca
            p.fillAccent();
            p.rrect(17, 24, 50, 44, 10);
            p.fillMain();
            p.rrect(16, 33, 84, 79, 15);
            p.fillDetail();
            p.rrect(28, 49, 66, 57, 4);
            p.accentMark(75, 68, 0.8f);
        } else if (p.xia()) {
            // foto espiando atrás da pasta de vidro, com faísca
            Path photo = rr(31, 16, 71, 50, 7);
            p.gradient(photo, p.pale, p.accent);
            p.fillDetail();
            p.polyFill(35, 46, 46, 33, 54, 41, 60, 35, 67, 46);
            Path front = rr(16, 39, 84, 81, 12);
            p.gradient(front, p.pale, p.main);
            p.highlight(front);
            p.fillDetail();
            p.rrect(27, 55, 58, 62, 3.5f);
            p.accentMark(76, 30, 0.9f);
        } else if (p.app()) {
            // contorno fino com aba, linha interna calma
            p.strokeMain(4.2f);
            p.path(p.poly(20, 78, 20, 28, 42, 28, 50, 38, 80, 38, 80, 78));
            p.stroke(p.pale, 3.6f);
            p.line(28, 58, 64, 58);
            p.accentMark(72, 68, 0.8f);
        } else {
            // pasta angular cortada, aba em cunha neon
            p.fillInk();
            p.path(p.poly(17, 34, 44, 34, 54, 44, 84, 44, 84, 80, 28, 80,
                    17, 69));
            p.strokeMain(6f);
            p.path(p.poly(17, 34, 44, 34, 54, 44, 84, 44, 84, 80, 28, 80,
                    17, 69));
            p.fillAccent();
            p.polyFill(17, 34, 44, 34, 54, 44, 17, 44);
            p.strokeAccent(6f);
            p.line(30, 62, 66, 62);
        }
    }

    // ---- 3 BOARD ---------------------------------------------------

    private static void board(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // quadro cheio redondo, folha branca, pinos de acento
            p.fillMain();
            p.rrect(17, 20, 83, 72, 14);
            p.fillDetail();
            p.rrect(25, 28, 75, 64, 9);
            p.strokeInk(5f);
            p.path(p.poly(33, 56, 45, 40, 55, 50, 67, 36));
            p.fillAccent();
            p.circle(34, 20, 5.5f);
            p.circle(66, 20, 5.5f);
            p.fillMain();
            p.rrect(28, 74, 72, 81, 3.5f);
        } else if (p.xia()) {
            // quadro de vidro no cavalete, reflexo e faísca
            p.strokeAccent(6f);
            p.line(36, 66, 27, 84);
            p.line(64, 66, 73, 84);
            Path frame = rr(18, 18, 82, 70, 12);
            p.gradient(frame, p.pale, p.main);
            p.highlight(frame);
            p.fillDetail();
            p.rrect(26, 26, 74, 62, 8);
            p.stroke(p.main, 5f);
            p.path(p.poly(34, 54, 46, 38, 56, 48, 66, 34));
            p.accentMark(78, 22, 0.85f);
        } else if (p.app()) {
            // quadro em contorno fino sobre pernas finas
            p.strokeMain(4.2f);
            p.rrect(21, 22, 79, 66, 7);
            p.strokeMain(4f);
            p.line(36, 66, 30, 82);
            p.line(64, 66, 70, 82);
            p.line(30, 54, 70, 54);
            p.fillAccent();
            p.circle(62, 38, 3.4f);
            p.stroke(p.pale, 3.6f);
            p.path(p.poly(30, 48, 44, 36, 54, 44));
        } else {
            // quadro angular cortado, tripé em cunhas neon
            p.fillInk();
            p.path(p.poly(19, 24, 72, 17, 84, 29, 84, 66, 28, 72, 16, 60));
            p.strokeMain(6f);
            p.path(p.poly(19, 24, 72, 17, 84, 29, 84, 66, 28, 72, 16, 60));
            p.strokeAccent(7f);
            p.path(p.poly(30, 56, 44, 38, 55, 50, 70, 32));
            p.fillAccent();
            p.polyFill(34, 70, 44, 70, 30, 84);
            p.polyFill(58, 70, 68, 68, 74, 84);
        }
    }

    // ---- 4 BOOK ----------------------------------------------------

    private static void book(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // livro fechado cheio, lombada de acento, linhas brancas
            p.fillMain();
            p.rrect(26, 17, 78, 84, 13);
            p.fillAccent();
            p.rrect(26, 17, 40, 84, 7);
            p.fillDetail();
            p.rrect(47, 32, 70, 39, 3.5f);
            p.rrect(47, 47, 70, 54, 3.5f);
            p.rrect(47, 62, 62, 69, 3.5f);
        } else if (p.xia()) {
            // capa de vidro, páginas claras espiando, fita âmbar
            p.fillPale();
            p.rrect(34, 22, 82, 82, 10);
            Path cover = rr(22, 18, 76, 84, 12);
            p.gradient(cover, p.pale, p.main);
            p.highlight(cover);
            p.fillAccent();
            p.polyFill(60, 18, 70, 18, 70, 46, 65, 40, 60, 46);
            p.fillDetail();
            p.rrect(32, 34, 52, 40, 3);
            p.rrect(32, 48, 52, 54, 3);
            p.accentMark(80, 24, 0.8f);
        } else if (p.app()) {
            // livro aberto só em linhas finas, lombada central
            p.strokeMain(4.2f);
            p.path(p.poly(50, 30, 36, 23, 21, 25, 21, 76, 36, 73, 50, 80,
                    64, 73, 79, 76, 79, 25, 64, 23, 50, 30));
            p.strokeMain(3.8f);
            p.line(50, 30, 50, 80);
            p.stroke(p.pale, 3.4f);
            p.line(28, 38, 43, 36);
            p.line(28, 50, 43, 48);
            p.line(57, 36, 72, 38);
            p.line(57, 48, 72, 50);
            p.accentMark(50, 20, 0.75f);
        } else {
            // livro angular, lombada em faixa neon cortada
            p.fillInk();
            p.path(p.poly(28, 20, 74, 16, 82, 26, 82, 80, 38, 84, 26, 74));
            p.strokeMain(6f);
            p.path(p.poly(28, 20, 74, 16, 82, 26, 82, 80, 38, 84, 26, 74));
            p.fillAccent();
            p.polyFill(28, 20, 42, 19, 42, 82, 38, 84, 26, 74);
            p.strokeAccent(6f);
            p.line(52, 36, 72, 34);
            p.line(52, 52, 72, 50);
            p.line(52, 68, 64, 67);
        }
    }

    // ---- 5 PLAY ----------------------------------------------------

    private static void play(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disco cheio, triângulo branco, bolha de acento
            p.fillMain();
            p.circle(48, 50, 32);
            p.fillDetail();
            p.polyFill(41, 35, 41, 65, 67, 50);
            p.accentMark(76, 76, 0.95f);
        } else if (p.xia()) {
            // disco de vidro em gradiente, triângulo claro, faísca
            Path disc = circ(49, 51, 31);
            p.gradient(disc, p.pale, p.main);
            p.highlight(disc);
            p.fillDetail();
            p.polyFill(42, 37, 42, 65, 66, 51);
            p.accentMark(78, 24, 0.9f);
        } else if (p.app()) {
            // anel fino com muito ar, triângulo pequeno azul
            p.strokeMain(4.2f);
            p.circle(50, 50, 29);
            p.fillAccent();
            p.polyFill(44, 39, 44, 61, 63, 50);
        } else {
            // placa angular cortada, triângulo neon em cunha
            p.fillInk();
            p.path(p.poly(28, 20, 66, 16, 84, 36, 80, 72, 48, 84, 18, 68,
                    17, 34));
            p.strokeMain(6f);
            p.path(p.poly(28, 20, 66, 16, 84, 36, 80, 72, 48, 84, 18, 68,
                    17, 34));
            p.fillAccent();
            p.polyFill(40, 34, 40, 67, 69, 50);
        }
    }

    // ---- 6 PALETTE -------------------------------------------------

    private static void palette(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // paleta cheia redonda, furo do polegar recortado
            p.fillMain();
            p.oval(16, 23, 84, 79);
            p.cut();
            p.circle(68, 64, 11);
            p.fillAccent();
            p.circle(34, 40, 7);
            p.fillDetail();
            p.circle(52, 34, 7);
            p.fillInk();
            p.circle(68, 42, 7);
            p.fillPale();
            p.circle(32, 60, 7);
        } else if (p.xia()) {
            // paleta de vidro com pincel âmbar atravessando
            Path body = ovalP(16, 25, 82, 81);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.cut();
            p.circle(65, 66, 10);
            p.fillAccent();
            p.circle(33, 42, 6.5f);
            p.fillDetail();
            p.circle(50, 36, 6.5f);
            p.fillInk();
            p.circle(66, 44, 6.5f);
            p.strokeAccent(7f);
            p.line(56, 78, 80, 30);
            p.fillAccent();
            p.polyFill(79, 19, 84, 32, 72, 36);
            p.accentMark(24, 24, 0.8f);
        } else if (p.app()) {
            // paleta só em contorno, gotas em anel fino
            p.strokeMain(4.2f);
            p.oval(20, 25, 80, 77);
            p.strokeMain(3.8f);
            p.circle(64, 62, 8);
            p.strokeAccent(3.8f);
            p.circle(36, 42, 5.5f);
            p.strokeMain(3.8f);
            p.circle(53, 37, 5.5f);
            p.circle(67, 45, 5.5f);
            p.circle(34, 60, 5.5f);
        } else {
            // paleta facetada cortada, tintas em losango neon
            p.fillInk();
            p.path(p.poly(24, 26, 62, 19, 84, 38, 78, 70, 48, 83, 20, 70,
                    16, 42));
            p.strokeMain(6f);
            p.path(p.poly(24, 26, 62, 19, 84, 38, 78, 70, 48, 83, 20, 70,
                    16, 42));
            p.cut();
            p.circle(66, 64, 9);
            p.fillAccent();
            p.polyFill(34, 33, 42, 41, 34, 49, 26, 41);
            p.fillDetail();
            p.polyFill(53, 29, 61, 37, 53, 45, 45, 37);
            p.fillMain();
            p.polyFill(70, 38, 78, 46, 70, 54, 62, 46);
            p.fillAccent();
            p.polyFill(33, 56, 40, 63, 33, 70, 26, 63);
        }
    }

    // ---- 7 PROFILE -------------------------------------------------

    private static void profile(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // busto cheio: cabeça viva, ombros de acento, gola branca
            p.fillAccent();
            p.oval(20, 58, 80, 88);
            p.fillMain();
            p.circle(50, 38, 19);
            p.fillDetail();
            p.polyFill(42, 62, 58, 62, 50, 74);
            p.fillDetail();
            p.circle(43, 34, 3.2f);
        } else if (p.xia()) {
            // busto de vidro em gradiente, faísca ao lado da cabeça
            Path shoulders = ovalP(21, 57, 79, 87);
            p.gradient(shoulders, p.main, p.ink);
            Path head = circ(50, 37, 19);
            p.gradient(head, p.pale, p.main);
            p.highlight(head);
            p.fillDetail();
            p.polyFill(43, 61, 57, 61, 50, 72);
            p.accentMark(76, 26, 0.9f);
        } else if (p.app()) {
            // cabeça e ombros só em linha fina, ponto azul
            p.strokeMain(4.2f);
            p.circle(50, 36, 16);
            p.arc(24, 52, 76, 96, 180, 180);
            p.accentMark(50, 36, 0.7f);
        } else {
            // cabeça hexagonal, ombros angulares, viseira neon
            p.fillInk();
            p.path(p.poly(32, 62, 68, 62, 82, 84, 18, 84));
            p.strokeMain(5f);
            p.path(p.poly(32, 62, 68, 62, 82, 84, 18, 84));
            p.fillMain();
            p.path(p.poly(38, 24, 62, 24, 70, 40, 60, 58, 40, 58, 30, 40));
            p.fillAccent();
            p.polyFill(34, 38, 66, 34, 63, 44, 37, 47);
        }
    }

    // ---- 8 IDEA ----------------------------------------------------

    private static void idea(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // lâmpada cheia, filamento branco, raios de acento
            p.strokeAccent(6f);
            p.line(50, 14, 50, 20);
            p.line(24, 24, 29, 29);
            p.line(76, 24, 71, 29);
            p.fillMain();
            p.circle(50, 44, 23);
            p.strokeDetail(5f);
            p.path(p.poly(41, 52, 46, 38, 50, 48, 54, 38, 59, 52));
            p.fillAccent();
            p.rrect(40, 66, 60, 76, 5);
            p.fillInk();
            p.rrect(43, 78, 57, 84, 3);
        } else if (p.xia()) {
            // bulbo de vidro, filamento-faísca âmbar dentro
            Path bulb = circ(50, 43, 24);
            p.gradient(bulb, p.pale, p.main);
            p.highlight(bulb);
            p.accentMark(50, 44, 1.5f);
            p.fillPale();
            p.rrect(40, 66, 60, 75, 4);
            p.fillAccent();
            p.rrect(43, 77, 57, 83, 3);
            p.accentMark(78, 22, 0.85f);
        } else if (p.app()) {
            // bulbo em contorno fino, base em duas linhas calmas
            p.strokeMain(4.2f);
            p.circle(50, 42, 21);
            p.strokeMain(4f);
            p.line(42, 68, 58, 68);
            p.line(44, 76, 56, 76);
            p.strokeAccent(3.8f);
            p.path(p.poly(43, 52, 47, 40, 50, 48, 53, 40, 57, 52));
        } else {
            // bulbo facetado, filamento em zigue-zague neon
            p.fillInk();
            p.path(p.poly(36, 22, 64, 22, 76, 40, 64, 62, 36, 62, 24, 40));
            p.strokeMain(6f);
            p.path(p.poly(36, 22, 64, 22, 76, 40, 64, 62, 36, 62, 24, 40));
            p.strokeAccent(7f);
            p.path(p.poly(38, 54, 45, 36, 50, 50, 55, 36, 62, 54));
            p.fillAccent();
            p.polyFill(40, 66, 60, 66, 56, 76, 44, 76);
            p.fillMain();
            p.rect(44, 78, 56, 84);
        }
    }

    // ---- 9 HELP ----------------------------------------------------

    private static void help(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disco cheio, ? branco bem grande, bolha de acento
            p.fillMain();
            p.circle(48, 50, 32);
            p.text("?", 48, 67, 48, p.detail);
            p.accentMark(77, 75, 0.95f);
        } else if (p.xia()) {
            // disco de vidro, ? claro, faísca âmbar
            Path disc = circ(49, 51, 31);
            p.gradient(disc, p.pale, p.main);
            p.highlight(disc);
            p.text("?", 49, 67, 46, p.detail);
            p.accentMark(79, 23, 0.9f);
        } else if (p.app()) {
            // anel fino, ? neutro fino, muito ar
            p.strokeMain(4.2f);
            p.circle(50, 50, 29);
            p.text("?", 50, 65, 42, p.main);
            p.accentMark(50, 84, 0.6f);
        } else {
            // placa octogonal cortada, ? neon laranja
            p.fillInk();
            p.path(p.poly(32, 17, 66, 17, 84, 35, 84, 67, 66, 84, 32, 84,
                    16, 67, 16, 35));
            p.strokeMain(6f);
            p.path(p.poly(32, 17, 66, 17, 84, 35, 84, 67, 66, 84, 32, 84,
                    16, 67, 16, 35));
            p.text("?", 50, 68, 48, p.accent);
        }
    }

    // ---- 10 LINK ---------------------------------------------------

    private static void link(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // elos grossos redondos cheios de cor, um de acento
            p.strokeMain(11f);
            chainLink(p, 38, 62, 44, 27, -45, 13);
            p.strokeAccent(11f);
            chainLink(p, 62, 38, 44, 27, -45, 13);
            p.fillDetail();
            p.circle(50, 50, 4);
        } else if (p.xia()) {
            // elos de vidro: traço claro sobre traço quente, faísca
            p.stroke(p.main, 10f);
            chainLink(p, 38, 62, 44, 27, -45, 12);
            p.stroke(p.pale, 10f);
            chainLink(p, 62, 38, 44, 27, -45, 12);
            p.strokeAccent(4f);
            chainLink(p, 62, 38, 44, 27, -45, 12);
            p.accentMark(80, 72, 0.85f);
        } else if (p.app()) {
            // elos só em linha fina, ponto azul no encontro
            p.strokeMain(4.2f);
            chainLink(p, 38, 62, 42, 25, -45, 12);
            chainLink(p, 62, 38, 42, 25, -45, 12);
            p.accentMark(50, 50, 0.7f);
        } else {
            // elos retangulares cortados, traço grosso neon
            p.strokeMain(9f);
            chainLink(p, 37, 63, 42, 24, -45, 2);
            p.strokeAccent(9f);
            chainLink(p, 63, 37, 42, 24, -45, 2);
            p.fillAccent();
            p.polyFill(44, 62, 58, 44, 62, 52, 50, 66);
        }
    }

    // ---- 11 SAVE ---------------------------------------------------

    private static void save(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disquete cheio redondo, obturador de acento, rótulo branco
            p.fillMain();
            p.rrect(19, 19, 81, 81, 14);
            p.fillAccent();
            p.rrect(32, 19, 68, 42, 6);
            p.fillDetail();
            p.rrect(55, 25, 63, 36, 3);
            p.fillDetail();
            p.rrect(29, 52, 71, 77, 7);
            p.fillMain();
            p.rrect(36, 60, 64, 66, 3);
        } else if (p.xia()) {
            // disquete de vidro, rótulo claro, faísca âmbar
            Path body = rr(20, 20, 80, 80, 12);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillPale();
            p.rrect(33, 20, 67, 42, 5);
            p.fillAccent();
            p.rrect(55, 26, 62, 36, 2.5f);
            p.fillDetail();
            p.rrect(30, 52, 70, 76, 6);
            p.stroke(p.main, 4.5f);
            p.line(37, 63, 63, 63);
            p.accentMark(79, 24, 0.8f);
        } else if (p.app()) {
            // disquete só em contorno, canto cortado em linha fina
            p.strokeMain(4.2f);
            p.path(p.poly(24, 76, 24, 24, 64, 24, 76, 36, 76, 76));
            p.strokeMain(3.8f);
            p.rrect(36, 24, 64, 42, 3);
            p.rrect(33, 54, 67, 76, 3);
            p.accentMark(57, 33, 0.65f);
        } else {
            // disquete angular cortado, obturador neon em cunha
            p.fillInk();
            p.path(p.poly(20, 22, 62, 18, 82, 38, 82, 80, 32, 84, 18, 70));
            p.strokeMain(6f);
            p.path(p.poly(20, 22, 62, 18, 82, 38, 82, 80, 32, 84, 18, 70));
            p.fillAccent();
            p.polyFill(34, 21, 62, 19, 68, 40, 34, 40);
            p.strokeAccent(6f);
            p.line(32, 58, 68, 58);
            p.line(32, 70, 56, 70);
        }
    }

    // ---- 12 CLOUD --------------------------------------------------

    private static void cloud(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // nuvem cheia redonda, sorriso branco, bolha de acento
            p.fillMain();
            p.path(cloudPath());
            p.strokeDetail(5.5f);
            p.arc(36, 48, 64, 74, 25, 130);
            p.accentMark(76, 76, 0.9f);
        } else if (p.xia()) {
            // sol âmbar nascendo atrás da nuvem de vidro
            p.fillAccent();
            p.circle(72, 30, 11);
            Path body = cloudPath();
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.strokeDetail(5f);
            p.arc(37, 49, 63, 73, 25, 130);
            p.accentMark(24, 26, 0.85f);
        } else if (p.app()) {
            // nuvem só em contorno fino, ponto azul embaixo
            p.strokeMain(4.2f);
            p.path(cloudPath());
            p.accentMark(50, 84, 0.7f);
        } else {
            // nuvem facetada angular, base em faixa neon
            p.fillInk();
            p.path(p.poly(26, 74, 18, 58, 30, 46, 42, 30, 60, 32, 70, 20,
                    82, 38, 84, 60, 74, 74));
            p.strokeMain(6f);
            p.path(p.poly(26, 74, 18, 58, 30, 46, 42, 30, 60, 32, 70, 20,
                    82, 38, 84, 60, 74, 74));
            p.fillAccent();
            p.polyFill(30, 66, 72, 66, 66, 74, 36, 74);
        }
    }

    // ---- 13 DOWNLOAD -----------------------------------------------

    private static void download(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // seta cheia redonda caindo na bandeja de acento
            p.fillMain();
            p.rrect(43, 16, 57, 44, 7);
            p.polyFill(28, 40, 72, 40, 50, 66);
            p.fillAccent();
            p.rrect(22, 70, 78, 82, 6);
            p.fillDetail();
            p.circle(50, 76, 3);
        } else if (p.xia()) {
            // seta de vidro em gradiente sobre bandeja clara, faísca
            Path arrow = p.poly(43, 16, 57, 16, 57, 40, 72, 40, 50, 64,
                    28, 40, 43, 40);
            p.gradient(arrow, p.pale, p.main);
            p.highlight(arrow);
            p.stroke(p.pale, 7f);
            p.path(p.poly(24, 66, 24, 80, 76, 80, 76, 66));
            p.accentMark(78, 26, 0.9f);
        } else if (p.app()) {
            // seta fina e bandeja em linha, ponto azul na ponta
            p.strokeMain(4.2f);
            p.line(50, 22, 50, 58);
            p.path(p.poly(34, 44, 50, 60, 66, 44));
            p.path(p.poly(26, 68, 26, 80, 74, 80, 74, 68));
            p.accentMark(50, 60, 0.65f);
        } else {
            // seta-cunha neon despencando entre colchetes cortados
            p.fillAccent();
            p.polyFill(42, 16, 58, 16, 58, 38, 74, 38, 50, 66, 26, 38,
                    42, 38);
            p.strokeMain(8f);
            p.path(p.poly(22, 64, 22, 82, 40, 82));
            p.path(p.poly(78, 64, 78, 82, 60, 82));
        }
    }

    // ---- 14 UPLOAD -------------------------------------------------

    private static void upload(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // seta cheia subindo da bandeja, bolha de acento no topo
            p.fillAccent();
            p.rrect(22, 70, 78, 82, 6);
            p.fillMain();
            p.rrect(43, 40, 57, 68, 7);
            p.polyFill(28, 44, 72, 44, 50, 18);
            p.accentMark(76, 24, 0.9f);
        } else if (p.xia()) {
            // seta de vidro subindo rumo à faísca âmbar
            Path arrow = p.poly(43, 44, 57, 44, 57, 68, 43, 68, 43, 44,
                    28, 44, 50, 20, 72, 44, 57, 44);
            p.gradient(arrow, p.main, p.pale);
            p.stroke(p.pale, 7f);
            p.path(p.poly(24, 74, 24, 84, 76, 84, 76, 74));
            p.accentMark(50, 16, 0.95f);
        } else if (p.app()) {
            // seta fina subindo, base em linha calma
            p.strokeMain(4.2f);
            p.line(50, 30, 50, 66);
            p.path(p.poly(34, 44, 50, 28, 66, 44));
            p.line(28, 80, 72, 80);
            p.accentMark(50, 26, 0.65f);
        } else {
            // seta-cunha neon disparando dos colchetes cortados
            p.strokeMain(8f);
            p.path(p.poly(22, 62, 22, 82, 40, 82));
            p.path(p.poly(78, 62, 78, 82, 60, 82));
            p.fillAccent();
            p.polyFill(42, 46, 58, 46, 58, 68, 42, 68, 42, 46, 26, 46,
                    50, 18, 74, 46, 58, 46);
        }
    }

    // ---- 15 TRASH --------------------------------------------------

    private static void trash(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // lixeira cheia redonda, tampa de acento, frestas brancas
            p.fillAccent();
            p.rrect(40, 18, 60, 28, 5);
            p.rrect(22, 28, 78, 38, 5);
            p.fillMain();
            p.path(p.poly(27, 42, 73, 42, 69, 80, 31, 80));
            p.fillDetail();
            p.rrect(39, 52, 45, 72, 3);
            p.rrect(55, 52, 61, 72, 3);
        } else if (p.xia()) {
            // lixeira de vidro, tampa clara, faísca sobre a alça
            p.strokeAccent(6f);
            p.arc(40, 16, 60, 34, 180, 180);
            p.fillPale();
            p.rrect(22, 30, 78, 40, 5);
            Path body = p.poly(28, 44, 72, 44, 68, 82, 32, 82);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.strokeDetail(5f);
            p.line(42, 55, 43, 72);
            p.line(58, 55, 57, 72);
            p.accentMark(78, 22, 0.8f);
        } else if (p.app()) {
            // lixeira só em contorno fino, frestas em linha
            p.strokeMain(4.2f);
            p.line(24, 34, 76, 34);
            p.path(p.poly(30, 40, 70, 40, 66, 80, 34, 80));
            p.strokeMain(3.8f);
            p.arc(41, 20, 59, 36, 180, 180);
            p.line(43, 52, 44, 70);
            p.line(57, 52, 56, 70);
            p.accentMark(50, 34, 0.6f);
        } else {
            // lixeira angular cortada, tampa em faixa neon inclinada
            p.fillAccent();
            p.polyFill(20, 32, 80, 26, 80, 36, 20, 42);
            p.fillMain();
            p.rect(42, 18, 16, 8);
            p.fillInk();
            p.path(p.poly(28, 46, 72, 42, 68, 82, 36, 84, 28, 72));
            p.strokeMain(5f);
            p.path(p.poly(28, 46, 72, 42, 68, 82, 36, 84, 28, 72));
            p.strokeAccent(6f);
            p.line(42, 56, 44, 74);
            p.line(58, 54, 58, 74);
        }
    }

    // ---- 16 SEARCH -------------------------------------------------

    private static void search(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // lente cheia: aro vivo, miolo branco, cabo de acento
            p.strokeAccent(13f);
            p.line(62, 62, 80, 80);
            p.fillMain();
            p.circle(44, 44, 27);
            p.fillDetail();
            p.circle(44, 44, 17);
            p.fillAccent();
            p.circle(37, 37, 4.5f);
        } else if (p.xia()) {
            // lente de vidro: aro em gradiente recortado, cabo âmbar
            p.strokeAccent(11f);
            p.line(63, 63, 80, 80);
            Path ring = circ(44, 44, 27);
            p.gradient(ring, p.pale, p.main);
            p.highlight(ring);
            p.cut();
            p.circle(44, 44, 17);
            p.accentMark(44, 44, 0.9f);
        } else if (p.app()) {
            // lente só em linha fina, brilho-ponto azul
            p.strokeMain(4.2f);
            p.circle(43, 43, 24);
            p.line(61, 61, 79, 79);
            p.accentMark(35, 35, 0.7f);
        } else {
            // lente octogonal cortada, cabo-cunha neon
            p.fillAccent();
            p.polyFill(60, 56, 84, 78, 74, 86, 52, 66);
            p.fillInk();
            p.path(p.poly(30, 19, 56, 19, 70, 33, 70, 56, 56, 70, 30, 70,
                    17, 56, 17, 33));
            p.strokeMain(7f);
            p.path(p.poly(30, 19, 56, 19, 70, 33, 70, 56, 56, 70, 30, 70,
                    17, 56, 17, 33));
            p.cut();
            p.circle(43, 44, 15);
            p.strokeAccent(6f);
            p.line(32, 54, 46, 32);
        }
    }

    // ---- 17 CAMERA -------------------------------------------------

    private static void camera(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // câmera cheia redonda, lente em anéis brancos
            p.fillAccent();
            p.rrect(38, 22, 62, 34, 6);
            p.fillMain();
            p.rrect(16, 30, 84, 78, 15);
            p.fillDetail();
            p.circle(50, 55, 16);
            p.fillInk();
            p.circle(50, 55, 10);
            p.fillDetail();
            p.circle(46, 51, 3.4f);
            p.accentMark(75, 40, 0.7f);
        } else if (p.xia()) {
            // corpo de vidro, lente clara, flash-faísca âmbar
            Path body = rr(17, 31, 83, 79, 13);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillPale();
            p.rrect(39, 22, 61, 33, 5);
            p.fillDetail();
            p.circle(50, 56, 15);
            p.fillMain();
            p.circle(50, 56, 9);
            p.fillDetail();
            p.circle(46.5f, 52.5f, 3);
            p.accentMark(76, 24, 0.95f);
        } else if (p.app()) {
            // câmera só em contorno, lente em anel fino
            p.strokeMain(4.2f);
            p.rrect(19, 32, 81, 76, 8);
            p.path(p.poly(39, 32, 43, 24, 57, 24, 61, 32));
            p.circle(50, 55, 13);
            p.accentMark(50, 55, 0.7f);
            p.fillAccent();
            p.circle(71, 41, 2.8f);
        } else {
            // corpo angular cortado, lente neon em anel grosso
            p.fillInk();
            p.path(p.poly(24, 32, 68, 26, 84, 40, 84, 74, 36, 82, 16, 68,
                    16, 42));
            p.strokeMain(6f);
            p.path(p.poly(24, 32, 68, 26, 84, 40, 84, 74, 36, 82, 16, 68,
                    16, 42));
            p.fillAccent();
            p.polyFill(40, 28, 60, 26, 64, 34, 38, 36);
            p.strokeAccent(8f);
            p.circle(50, 56, 13);
            p.fillDetail();
            p.circle(50, 56, 4);
        }
    }

    // ---- 18 MUSIC --------------------------------------------------

    private static void music(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // nota cheia: viga de acento, cabeças redondas vivas
            p.fillAccent();
            p.polyFill(38, 20, 74, 14, 74, 28, 38, 34);
            p.fillMain();
            p.rrect(34, 20, 42, 68, 4);
            p.rrect(66, 14, 74, 60, 4);
            p.oval(20, 60, 44, 78);
            p.fillAccent();
            p.oval(52, 52, 76, 70);
            p.fillDetail();
            p.circle(29, 66, 3);
        } else if (p.xia()) {
            // nota de vidro: viga em gradiente, cabeça âmbar, faísca
            Path beam = p.poly(38, 22, 74, 16, 74, 30, 38, 36);
            p.gradient(beam, p.accent, p.main);
            p.fillMain();
            p.rrect(35, 22, 42, 68, 3.5f);
            p.rrect(67, 16, 74, 60, 3.5f);
            Path head = ovalP(20, 60, 45, 79);
            p.gradient(head, p.pale, p.main);
            p.highlight(head);
            p.fillAccent();
            p.oval(52, 52, 77, 71);
            p.accentMark(80, 34, 0.85f);
        } else if (p.app()) {
            // nota só em linhas finas, cabeças em anel
            p.strokeMain(4.2f);
            p.path(p.poly(40, 24, 72, 18, 72, 30, 40, 36));
            p.line(40, 24, 40, 66);
            p.line(72, 18, 72, 58);
            p.oval(24, 60, 44, 76);
            p.oval(56, 52, 76, 68);
            p.accentMark(66, 60, 0.6f);
        } else {
            // nota angular: viga inclinada neon, cabeças em losango
            p.fillAccent();
            p.polyFill(36, 26, 76, 14, 76, 30, 36, 42);
            p.fillMain();
            p.polyFill(36, 26, 44, 24, 44, 66, 36, 68);
            p.polyFill(68, 16, 76, 14, 76, 56, 68, 58);
            p.fillAccent();
            p.polyFill(32, 58, 46, 70, 30, 82, 16, 70);
            p.fillMain();
            p.polyFill(64, 50, 78, 62, 62, 74, 48, 62);
        }
    }

    // ---- 19 CLOCK --------------------------------------------------

    private static void clock(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // relógio cheio: aro vivo, mostrador branco, ponteiro acento
            p.fillMain();
            p.circle(50, 50, 33);
            p.fillDetail();
            p.circle(50, 50, 25);
            p.strokeInk(6f);
            p.line(50, 50, 50, 34);
            p.line(50, 50, 62, 56);
            p.strokeAccent(4f);
            p.line(50, 50, 40, 62);
            p.fillAccent();
            p.circle(50, 50, 4.5f);
        } else if (p.xia()) {
            // mostrador de vidro em gradiente, ponteiros âmbar
            Path face = circ(50, 50, 32);
            p.gradient(face, p.pale, p.main);
            p.highlight(face);
            p.fillDetail();
            p.circle(50, 50, 24);
            p.strokeAccent(6f);
            p.line(50, 50, 50, 35);
            p.line(50, 50, 61, 57);
            p.fillAccent();
            p.circle(50, 50, 4);
            p.accentMark(79, 23, 0.85f);
        } else if (p.app()) {
            // anel fino, ponteiros finos, quatro marcas calmas
            p.strokeMain(4.2f);
            p.circle(50, 50, 29);
            p.strokeMain(4f);
            p.line(50, 50, 50, 34);
            p.line(50, 50, 61, 55);
            p.line(50, 25, 50, 29);
            p.line(50, 71, 50, 75);
            p.line(25, 50, 29, 50);
            p.line(71, 50, 75, 50);
            p.accentMark(50, 50, 0.7f);
        } else {
            // relógio octogonal cortado, ponteiros neon grossos
            p.fillInk();
            p.path(p.poly(33, 17, 66, 17, 84, 35, 84, 66, 66, 84, 33, 84,
                    16, 66, 16, 35));
            p.strokeMain(6f);
            p.path(p.poly(33, 17, 66, 17, 84, 35, 84, 66, 66, 84, 33, 84,
                    16, 66, 16, 35));
            p.strokeAccent(8f);
            p.line(50, 50, 50, 31);
            p.line(50, 50, 65, 58);
            p.fillDetail();
            p.circle(50, 50, 4.5f);
            p.fillAccent();
            p.polyFill(46, 21, 54, 21, 50, 29);
        }
    }

    // ---- 20 SHIELD -------------------------------------------------

    private static void shield(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // escudo cheio redondo, visto branco grosso, bolha acento
            p.fillMain();
            p.path(shieldPath());
            p.strokeDetail(8f);
            p.path(p.poly(36, 50, 46, 61, 65, 38));
            p.accentMark(74, 26, 0.85f);
        } else if (p.xia()) {
            // escudo de vidro em gradiente, visto claro, faísca
            Path body = shieldPath();
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.strokeDetail(7f);
            p.path(p.poly(37, 50, 46, 60, 63, 39));
            p.accentMark(76, 24, 0.9f);
        } else if (p.app()) {
            // escudo só em contorno fino, visto fino azul
            p.strokeMain(4.2f);
            p.path(shieldPath());
            p.strokeAccent(4.2f);
            p.path(p.poly(38, 50, 46, 59, 62, 40));
        } else {
            // escudo facetado angular, visto-cunha neon
            p.fillInk();
            p.path(p.poly(50, 16, 79, 26, 76, 54, 50, 84, 24, 54, 21, 26));
            p.strokeMain(6f);
            p.path(p.poly(50, 16, 79, 26, 76, 54, 50, 84, 24, 54, 21, 26));
            p.strokeAccent(9f);
            p.path(p.poly(35, 50, 46, 62, 66, 36));
        }
    }

    // ---- 21 EYE ----------------------------------------------------

    private static void eye(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // olho cheio redondo, íris branca, pupila escura
            p.fillMain();
            p.path(eyePath());
            p.fillDetail();
            p.circle(50, 50, 15);
            p.fillInk();
            p.circle(50, 50, 8);
            p.fillAccent();
            p.circle(54, 45, 3.4f);
            p.strokeAccent(5.5f);
            p.line(32, 28, 28, 21);
            p.line(68, 28, 72, 21);
        } else if (p.xia()) {
            // olho de vidro, íris âmbar luminosa, faísca no canto
            Path body = eyePath();
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillAccent();
            p.circle(50, 50, 14);
            p.fillInk();
            p.circle(50, 50, 7);
            p.fillDetail();
            p.circle(54, 45, 3);
            p.accentMark(80, 28, 0.85f);
        } else if (p.app()) {
            // olho só em contorno fino, íris em anel, pupila azul
            p.strokeMain(4.2f);
            p.path(eyePath());
            p.circle(50, 50, 12);
            p.accentMark(50, 50, 0.85f);
        } else {
            // olho angular de cantos afiados, íris em losango neon
            p.fillInk();
            p.path(p.poly(14, 50, 38, 28, 64, 28, 86, 50, 64, 72, 38, 72));
            p.strokeMain(6f);
            p.path(p.poly(14, 50, 38, 28, 64, 28, 86, 50, 64, 72, 38, 72));
            p.fillAccent();
            p.polyFill(50, 34, 63, 50, 50, 66, 37, 50);
            p.fillInk();
            p.circle(50, 50, 5);
            p.strokeAccent(6f);
            p.line(34, 26, 28, 17);
            p.line(66, 26, 72, 17);
        }
    }

    // ---- 22 MENU ---------------------------------------------------

    private static void menu(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // três barras cheias redondas com pontos de acento
            p.fillAccent();
            p.circle(24, 30, 6);
            p.circle(24, 50, 6);
            p.circle(24, 70, 6);
            p.fillMain();
            p.rrect(36, 24, 80, 36, 6);
            p.rrect(36, 44, 80, 56, 6);
            p.rrect(36, 64, 80, 76, 6);
        } else if (p.xia()) {
            // barras de vidro em gradiente, faísca na última
            p.gradient(rr(20, 23, 80, 35, 6), p.pale, p.main);
            p.gradient(rr(20, 44, 80, 56, 6), p.pale, p.main);
            p.gradient(rr(20, 65, 66, 77, 6), p.pale, p.main);
            p.accentMark(76, 71, 0.9f);
        } else if (p.app()) {
            // três linhas finas iguais, ponto azul discreto
            p.strokeMain(4.2f);
            p.line(24, 32, 76, 32);
            p.line(24, 50, 76, 50);
            p.line(24, 68, 76, 68);
            p.accentMark(84, 50, 0.6f);
        } else {
            // barras inclinadas cortadas, neon com cunha
            p.fillMain();
            p.polyFill(18, 24, 82, 18, 82, 30, 18, 36);
            p.fillAccent();
            p.polyFill(18, 46, 82, 40, 82, 52, 18, 58);
            p.fillMain();
            p.polyFill(18, 68, 64, 63, 64, 75, 18, 80);
            p.accentMark(76, 72, 0.9f);
        }
    }

    // ---- 23 CLOSE --------------------------------------------------

    private static void close(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disco cheio, X branco grosso e redondo
            p.fillMain();
            p.circle(50, 50, 32);
            p.strokeDetail(10f);
            p.line(37, 37, 63, 63);
            p.line(63, 37, 37, 63);
            p.accentMark(78, 24, 0.8f);
        } else if (p.xia()) {
            // disco de vidro, X claro, faísca âmbar no canto
            Path disc = circ(49, 51, 31);
            p.gradient(disc, p.pale, p.main);
            p.highlight(disc);
            p.strokeDetail(9f);
            p.line(38, 40, 60, 62);
            p.line(60, 40, 38, 62);
            p.accentMark(79, 23, 0.9f);
        } else if (p.app()) {
            // só o X fino, sem disco, muito ar
            p.strokeMain(4.6f);
            p.line(32, 32, 68, 68);
            p.line(68, 32, 32, 68);
            p.accentMark(50, 50, 0.55f);
        } else {
            // X grosso neon de pontas quadradas, cunha de acento
            p.strokeMain(12f);
            p.line(28, 28, 72, 72);
            p.strokeAccent(12f);
            p.line(72, 28, 28, 72);
            p.fillDetail();
            p.polyFill(46, 46, 54, 46, 50, 54);
        }
    }

    // ---- 24 PLUS ---------------------------------------------------

    private static void plus(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disco cheio, + branco grosso, bolha de acento
            p.fillMain();
            p.circle(48, 50, 32);
            p.strokeDetail(11f);
            p.line(48, 34, 48, 66);
            p.line(32, 50, 64, 50);
            p.accentMark(77, 75, 0.9f);
        } else if (p.xia()) {
            // o próprio + em vidro gradiente, faísca na ponta
            Path cross = p.poly(42, 20, 58, 20, 58, 42, 80, 42, 80, 58,
                    58, 58, 58, 80, 42, 80, 42, 58, 20, 58, 20, 42, 42, 42);
            p.gradient(cross, p.pale, p.main);
            p.highlight(cross);
            p.accentMark(76, 24, 0.9f);
        } else if (p.app()) {
            // só o + fino, ponto azul no centro
            p.strokeMain(4.6f);
            p.line(50, 28, 50, 72);
            p.line(28, 50, 72, 50);
            p.accentMark(50, 50, 0.6f);
        } else {
            // + angular cortado neon, braço com entalhe de cunha
            p.fillMain();
            p.path(p.poly(42, 18, 60, 18, 60, 40, 82, 40, 82, 60, 60, 60,
                    60, 82, 42, 82, 42, 60, 18, 60, 18, 40, 42, 40));
            p.fillAccent();
            p.polyFill(60, 40, 82, 40, 82, 60, 60, 60);
            p.cut();
            p.polyFill(42, 18, 52, 18, 42, 30);
        }
    }

    // ---- 25 CHECK --------------------------------------------------

    private static void check(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // disco cheio, visto branco bem grosso, bolha de acento
            p.fillMain();
            p.circle(48, 50, 32);
            p.strokeDetail(10f);
            p.path(p.poly(33, 51, 44, 63, 65, 36));
            p.accentMark(77, 24, 0.85f);
        } else if (p.xia()) {
            // quadrado de vidro arredondado, visto claro, faísca
            Path body = rr(19, 19, 81, 81, 16);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.strokeDetail(9f);
            p.path(p.poly(33, 51, 45, 63, 67, 37));
            p.accentMark(79, 79, 0.85f);
        } else if (p.app()) {
            // só o visto fino azul, sem fundo, muito ar
            p.strokeAccent(5f);
            p.path(p.poly(26, 54, 43, 70, 74, 30));
        } else {
            // visto grosso neon angular sobre cunha de base
            p.strokeMain(13f);
            p.path(p.poly(24, 56, 42, 74, 78, 26));
            p.fillAccent();
            p.polyFill(24, 79, 62, 79, 52, 85, 30, 85);
        }
    }

    // ---- 26 STAR ---------------------------------------------------

    private static void star(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // estrela cheia redonda, brilho branco, bolha de acento
            p.fillMain();
            p.path(p.star(48, 51, 33, 15, 5, -90));
            p.fillDetail();
            p.circle(40, 40, 4.5f);
            p.accentMark(78, 76, 0.9f);
        } else if (p.xia()) {
            // estrela de vidro em gradiente quente, faísca ao lado
            Path body = p.star(48, 51, 33, 15, 5, -90);
            p.gradient(body, p.accent, p.main);
            p.highlight(body);
            p.fillDetail();
            p.circle(41, 41, 3.6f);
            p.accentMark(79, 24, 0.95f);
        } else if (p.app()) {
            // estrela só em contorno fino, ponto azul no centro
            p.strokeMain(4.2f);
            p.path(p.star(50, 51, 30, 13.5f, 5, -90));
            p.accentMark(50, 51, 0.75f);
        } else {
            // estrela afiada cortada, contorno neon e cunha interna
            p.fillInk();
            p.path(p.star(50, 51, 34, 11, 5, -90));
            p.strokeMain(5.5f);
            p.path(p.star(50, 51, 34, 11, 5, -90));
            p.fillAccent();
            p.path(p.star(50, 53, 16, 6, 5, -90));
        }
    }
}
