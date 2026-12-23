package com.victor.victorcria;

import android.graphics.Path;
import android.graphics.RectF;

/**
 * Lote C dos conjuntos artísticos: glifos 53..76. Cada função tem
 * quatro composições próprias — muda o motivo, a pose ou a
 * estrutura, não só a cor ou a espessura:
 *
 *  - Samsung inspirado: silhueta cheia e redonda, cor viva,
 *    detalhe branco e acento complementar.
 *  - Xiaomi inspirado: vidro quente em gradiente, reflexo
 *    interno e faísca âmbar.
 *  - Apple inspirado: traço fino neutro, quase só contorno,
 *    geometria calma e muito ar.
 *  - RedMagic inspirado: forma angular cortada, traço grosso
 *    neon vermelho/laranja e cunha de acento.
 *
 * Só inspiração de linguagem, sem copiar material proprietário.
 * Grade 0..100, desenho entre ~16 e ~84, sem moldura atrás.
 */
final class ArtisticGlyphsC {
    private ArtisticGlyphsC() { }

    static boolean draw(ArtisticGlyphs.Pen p, int glyph) {
        switch (glyph) {
            case AppIcons.FROG: frog(p); return true;
            case AppIcons.DUCK: duck(p); return true;
            case AppIcons.ADULT: adult(p); return true;
            case AppIcons.FACE: face(p); return true;
            case AppIcons.BODY: body(p); return true;
            case AppIcons.HAND: hand(p); return true;
            case AppIcons.BONE: bone(p); return true;
            case AppIcons.WOMAN: woman(p); return true;
            case AppIcons.MAN: man(p); return true;
            case AppIcons.CALENDAR: calendar(p); return true;
            case AppIcons.STOP: stop(p); return true;
            case AppIcons.DOTS: dots(p); return true;
            case AppIcons.EXPAND: expand(p); return true;
            case AppIcons.NOTE: note(p); return true;
            case AppIcons.COLOR_DOT: colorDot(p); return true;
            case AppIcons.OPEN: open(p); return true;
            case AppIcons.SORT: sort(p); return true;
            case AppIcons.PAUSE: pause(p); return true;
            case AppIcons.ANIME: anime(p); return true;
            case AppIcons.PREV: prev(p); return true;
            case AppIcons.NEXT: next(p); return true;
            case AppIcons.CHEVRON: chevron(p); return true;
            case AppIcons.THEME: theme(p); return true;
            case AppIcons.ROTATE_PHONE: rotatePhone(p); return true;
            case AppIcons.HOME: home(p); return true;
            default: return false;
        }
    }

    // ---- formas auxiliares p/ gradiente e reflexo ---------------

    private static Path circ(float cx, float cy, float r) {
        Path q = new Path();
        q.addCircle(cx, cy, r, Path.Direction.CW);
        return q;
    }

    private static Path ovalPath(float l, float t, float r, float b) {
        Path q = new Path();
        q.addOval(new RectF(l, t, r, b), Path.Direction.CW);
        return q;
    }

    private static Path rrectPath(float l, float t, float r, float b,
                                  float radius) {
        Path q = new Path();
        q.addRoundRect(new RectF(l, t, r, b), radius, radius,
                Path.Direction.CW);
        return q;
    }

    // ---- 53 sapo -------------------------------------------------

    private static void frog(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // cabeça redonda de frente, olhos saltados, bochechas
            p.fillMain();
            p.circle(33, 30, 11);
            p.circle(67, 30, 11);
            p.oval(18, 30, 82, 82);
            p.fillDetail();
            p.circle(33, 29, 6.5f);
            p.circle(67, 29, 6.5f);
            p.oval(34, 58, 66, 80);           // barriga branca
            p.fillInk();
            p.circle(33, 30, 3.2f);
            p.circle(67, 30, 3.2f);
            p.strokeInk(4.5f);
            p.arc(36, 42, 64, 64, 25, 130);   // sorriso
            p.fillAccent();
            p.circle(25, 55, 5);
            p.circle(75, 55, 5);
        } else if (p.xia()) {
            // de perfil, sentado sobre a folha de vitória-régia
            Path body = ovalPath(24, 38, 76, 76);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillPale();
            p.circle(66, 34, 13);             // cabeça de perfil
            p.fillDetail();
            p.circle(68, 32, 6);
            p.fillInk();
            p.circle(69, 32, 3);
            p.strokeInk(4f);
            p.arc(58, 38, 80, 56, 20, 110);   // boca
            p.stroke(p.ink, 5f);
            p.arc(28, 52, 58, 80, 300, 200);  // perna dobrada
            p.strokeAccent(6f);
            p.arc(18, 62, 84, 92, 15, 150);   // folha
            p.accentMark(26, 26, 0.9f);
        } else if (p.app()) {
            // só contorno: dois olhos sobre o arco da cabeça
            p.strokeMain();
            p.circle(34, 32, 8);
            p.circle(66, 32, 8);
            p.arc(22, 34, 78, 84, 180, 180);
            p.line(22, 59, 22, 66);
            p.line(78, 59, 78, 66);
            p.arc(22, 40, 78, 86, 25, 130);
            p.fillMain();
            p.circle(34, 32, 2.6f);
            p.circle(66, 32, 2.6f);
            p.strokeAccent(4.2f);
            p.arc(38, 48, 62, 68, 30, 120);   // sorriso calmo
        } else {
            // máscara angular de sapo, olhos em fenda neon
            p.fillMain();
            p.polyFill(22, 44, 30, 24, 44, 34, 56, 34, 70, 24,
                    78, 44, 70, 78, 30, 78);
            p.fillAccent();
            p.polyFill(28, 40, 44, 36, 42, 44, 30, 47); // fenda esq.
            p.polyFill(72, 40, 56, 36, 58, 44, 70, 47); // fenda dir.
            p.strokeDetail(6f);
            p.line(34, 62, 46, 68);
            p.line(46, 68, 54, 68);
            p.line(54, 68, 66, 62);
            p.accentMark(76, 74, 0.8f);
        }
    }

    // ---- 54 pato -------------------------------------------------

    private static void duck(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // rostinho de frente, bico oval de acento
            p.fillMain();
            p.circle(50, 52, 30);
            p.fillAccent();
            p.oval(34, 54, 66, 72);           // bico
            p.strokeInk(3.5f);
            p.line(38, 63, 62, 63);
            p.fillInk();
            p.circle(37, 44, 4);
            p.circle(63, 44, 4);
            p.fillDetail();
            p.circle(38.5f, 42.5f, 1.6f);
            p.circle(64.5f, 42.5f, 1.6f);
            p.strokeMain(6f);
            p.arc(42, 14, 58, 30, 200, 140);  // topete
        } else if (p.xia()) {
            // nadando de perfil sobre a onda, vidro quente
            Path body = ovalPath(22, 46, 74, 76);
            p.gradient(body, p.pale, p.main);
            p.highlight(body);
            p.fillPale();
            p.circle(64, 36, 14);             // cabeça
            p.fillAccent();
            p.polyFill(74, 34, 86, 40, 74, 46); // bico âmbar
            p.fillInk();
            p.circle(66, 34, 3);
            p.stroke(p.ink, 4.5f);
            p.arc(34, 50, 62, 74, 300, 190);  // asa
            p.strokeAccent(5.5f);
            p.arc(16, 66, 48, 88, 10, 160);   // onda
            p.arc(50, 66, 84, 88, 10, 160);
            p.accentMark(26, 26, 0.9f);
        } else if (p.app()) {
            // silhueta de perfil em um traço só, muito ar
            p.strokeMain();
            Path q = new Path();
            q.moveTo(24, 68);
            q.quadTo(22, 52, 40, 50);         // peito
            q.quadTo(52, 48, 54, 38);         // pescoço
            q.quadTo(55, 26, 66, 26);         // cabeça
            q.quadTo(76, 26, 76, 34);
            q.lineTo(84, 38);                 // bico
            q.lineTo(74, 42);
            q.quadTo(72, 52, 78, 58);         // costas
            q.quadTo(84, 66, 74, 70);
            q.quadTo(48, 78, 24, 68);
            p.path(q);
            p.strokeAccent(4.2f);
            p.arc(36, 52, 62, 72, 300, 170);  // asa
            p.fillMain();
            p.circle(67, 33, 2.4f);
        } else {
            // pato origami: polígonos cortados, olho em cunha
            p.fillMain();
            p.polyFill(18, 66, 34, 46, 58, 46, 76, 60, 68, 76,
                    30, 76);
            p.fillAccent();
            p.polyFill(56, 46, 62, 24, 78, 30, 84, 42, 70, 46);
            p.fillDetail();
            p.polyFill(66, 34, 76, 36, 67, 41); // olho-cunha
            p.strokeInk(5f);
            p.line(34, 62, 56, 56);           // dobra da asa
            p.line(56, 56, 62, 68);
            p.accentMark(24, 28, 0.85f);
        }
    }

    // ---- 55 adulto (18) ------------------------------------------

    private static void adult(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // selo redondo cheio, 18 branco, bolha complementar
            p.fillMain();
            p.circle(50, 50, 32);
            p.strokeDetail(4f);
            p.circle(50, 50, 26);
            p.text("18", 50, 62, 32, p.detail);
            p.accentMark(76, 26, 0.95f);
        } else if (p.xia()) {
            // esfera de vidro quente com reflexo e faísca âmbar
            Path ball = circ(50, 50, 31);
            p.gradient(ball, p.pale, p.main);
            p.highlight(ball);
            p.strokeAccent(4.5f);
            p.circle(50, 50, 31);
            p.text("18", 50, 61, 30, p.detail);
            p.accentMark(74, 24, 0.9f);
        } else if (p.app()) {
            // anel fino neutro, 18 calmo, ponto azul discreto
            p.strokeMain();
            p.circle(50, 50, 30);
            p.text("18", 50, 60, 27, p.main);
            p.accentMark(50, 80, 0.8f);
        } else {
            // octógono cortado neon, 18 em detalhe, cunha no canto
            p.fillMain();
            p.polyFill(34, 18, 66, 18, 82, 34, 82, 66, 66, 82,
                    34, 82, 18, 66, 18, 34);
            p.strokeAccent(5f);
            p.polyFill(38, 26, 62, 26, 74, 38, 74, 62, 62, 74,
                    38, 74, 26, 62, 26, 38);
            p.text("18", 50, 62, 32, p.detail);
            p.fillAccent();
            p.polyFill(66, 18, 82, 34, 66, 34); // canto cortado
        }
    }

    // ---- 56 rosto ------------------------------------------------

    private static void face(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // rosto cheio sorrindo, bochechas de acento
            p.fillMain();
            p.circle(50, 50, 31);
            p.fillInk();
            p.circle(39, 44, 3.6f);
            p.circle(61, 44, 3.6f);
            p.strokeInk(5f);
            p.arc(36, 46, 64, 72, 25, 130);
            p.fillAccent();
            p.circle(29, 58, 5);
            p.circle(71, 58, 5);
            p.fillDetail();
            p.circle(40.5f, 42.5f, 1.4f);
            p.circle(62.5f, 42.5f, 1.4f);
        } else if (p.xia()) {
            // vidro quente piscando, língua de fora, faísca
            Path head = circ(50, 50, 30);
            p.gradient(head, p.pale, p.main);
            p.highlight(head);
            p.fillInk();
            p.circle(38, 44, 3.4f);           // olho aberto
            p.strokeInk(4.5f);
            p.arc(56, 38, 70, 50, 15, 150);   // piscadela
            p.arc(34, 48, 66, 76, 20, 140);   // boca aberta
            p.fillAccent();
            p.oval(43, 62, 57, 74);           // língua âmbar
            p.accentMark(76, 24, 0.9f);
        } else if (p.app()) {
            // contorno fino, olhos-ponto, sorriso mínimo
            p.strokeMain();
            p.circle(50, 50, 29);
            p.fillMain();
            p.circle(40, 45, 2.5f);
            p.circle(60, 45, 2.5f);
            p.strokeAccent(4.2f);
            p.arc(40, 50, 60, 68, 30, 120);
        } else {
            // máscara angular, olhos em fenda, boca em zigue-zague
            p.fillMain();
            p.polyFill(28, 22, 72, 22, 80, 44, 66, 80, 34, 80,
                    20, 44);
            p.fillAccent();
            p.polyFill(30, 42, 46, 38, 44, 46, 32, 48);
            p.polyFill(70, 42, 54, 38, 56, 46, 68, 48);
            p.strokeDetail(6f);
            p.line(34, 64, 42, 58);
            p.line(42, 58, 50, 64);
            p.line(50, 64, 58, 58);
            p.line(58, 58, 66, 64);
            p.accentMark(76, 76, 0.75f);
        }
    }

    // ---- 57 corpo ------------------------------------------------

    private static void body(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // figura cheia de frente, braços abertos e redondos
            p.fillMain();
            p.circle(50, 27, 11);             // cabeça
            p.rrect(39, 40, 61, 64, 10);      // tronco
            p.strokeMain(10f);
            p.line(41, 46, 26, 58);           // braços
            p.line(59, 46, 74, 58);
            p.line(45, 63, 40, 80);           // pernas
            p.line(55, 63, 60, 80);
            p.fillAccent();
            p.circle(50, 52, 5);              // coração/botão
        } else if (p.xia()) {
            // pose dinâmica de vidro: um braço erguido p/ a faísca
            Path torso = rrectPath(40, 40, 60, 66, 10);
            p.gradient(torso, p.pale, p.main);
            p.highlight(torso);
            p.fillPale();
            p.circle(50, 28, 11);
            p.stroke(p.main, 9f);
            p.line(58, 45, 72, 30);           // braço erguido
            p.line(42, 45, 29, 56);           // braço baixo
            p.stroke(p.ink, 9f);
            p.line(46, 65, 38, 81);           // passo largo
            p.line(54, 65, 64, 79);
            p.accentMark(76, 22, 1f);
        } else if (p.app()) {
            // boneco de palito fino, cabeça em anel
            p.strokeMain();
            p.circle(50, 27, 10);
            p.line(50, 37, 50, 62);           // tronco
            p.line(50, 45, 32, 56);           // braços
            p.line(50, 45, 68, 56);
            p.line(50, 62, 38, 81);           // pernas
            p.line(50, 62, 62, 81);
            p.fillAccent();
            p.circle(50, 52, 3);
        } else {
            // atleta blindado: tronco trapezoidal, membros em cunha
            p.fillMain();
            p.polyFill(40, 20, 60, 20, 64, 34, 36, 34); // cabeça cortada
            p.polyFill(34, 38, 66, 38, 60, 64, 40, 64); // tronco
            p.fillAccent();
            p.polyFill(34, 40, 20, 58, 28, 62, 38, 48); // braço esq.
            p.polyFill(66, 40, 80, 58, 72, 62, 62, 48); // braço dir.
            p.fillInk();
            p.polyFill(42, 64, 49, 64, 44, 82, 36, 82); // perna esq.
            p.polyFill(51, 64, 58, 64, 64, 82, 56, 82); // perna dir.
            p.fillDetail();
            p.polyFill(42, 27, 58, 27, 56, 31, 44, 31); // viseira
        }
    }

    // ---- 58 mão --------------------------------------------------

    private static void hand(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // palma cheia de frente, dedos redondos, polegar
            p.fillMain();
            p.rrect(31, 24, 41, 54, 5);       // dedos
            p.rrect(42, 19, 52, 54, 5);
            p.rrect(53, 22, 63, 54, 5);
            p.rrect(64, 30, 73, 54, 4.5f);
            p.oval(18, 46, 38, 70);           // polegar
            p.rrect(30, 44, 74, 82, 12);      // palma
            p.strokeDetail(4f);
            p.arc(40, 54, 64, 76, 300, 160);  // linha da palma
            p.fillAccent();
            p.circle(70, 74, 4.5f);
        } else if (p.xia()) {
            // sinal de paz de vidro: dois dedos erguidos
            Path palm = rrectPath(32, 48, 70, 82, 12);
            p.gradient(palm, p.pale, p.main);
            p.highlight(palm);
            p.fillPale();
            p.rrect(38, 20, 48, 54, 5);       // dedo em V esq.
            p.rrect(54, 20, 64, 54, 5);       // dedo em V dir.
            p.fillMain();
            p.circle(44, 60, 6);              // dedos dobrados
            p.circle(58, 60, 6);
            p.oval(62, 54, 80, 72);           // polegar segurando
            p.accentMark(76, 24, 0.9f);
        } else if (p.app()) {
            // contorno fino da palma aberta, dedos em cápsula
            p.strokeMain();
            p.rrect(33, 26, 42, 52, 4.5f);
            p.rrect(43, 21, 52, 52, 4.5f);
            p.rrect(53, 24, 62, 52, 4.5f);
            p.rrect(63, 32, 71, 52, 4f);
            p.rrect(32, 46, 72, 81, 9);
            p.oval(20, 50, 36, 70);           // polegar
            p.strokeAccent(4.2f);
            p.arc(42, 56, 62, 74, 300, 150);
        } else {
            // punho angular fechado, nós marcados em neon
            p.fillMain();
            p.polyFill(30, 36, 70, 36, 76, 52, 70, 82, 34, 82,
                    24, 58);
            p.fillAccent();
            p.polyFill(30, 36, 70, 36, 72, 46, 28, 46); // faixa dos nós
            p.strokeInk(5f);
            p.line(40, 37, 40, 46);
            p.line(50, 37, 50, 46);
            p.line(60, 37, 60, 46);
            p.strokeDetail(5.5f);
            p.line(34, 62, 58, 56);           // polegar sobre o punho
            p.line(58, 56, 66, 64);
            p.accentMark(76, 24, 0.8f);
        }
    }

    // ---- 59 osso -------------------------------------------------

    private static void bone(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // osso diagonal cheio, pontas redondas, brilho branco
            p.fillMain();
            p.circle(30, 28, 10);
            p.circle(42, 20, 10);
            p.circle(58, 80, 10);
            p.circle(70, 72, 10);
            p.polyFill(28, 36, 40, 24, 72, 64, 60, 76); // haste
            p.fillDetail();
            p.circle(33, 26, 3.5f);
            p.fillAccent();
            p.circle(64, 74, 4);
        } else if (p.xia()) {
            // osso horizontal de vidro sobre a faísca âmbar
            Path q = new Path();
            q.moveTo(34, 38);
            q.quadTo(20, 26, 24, 40);
            q.quadTo(16, 50, 24, 60);
            q.quadTo(20, 74, 34, 62);
            q.lineTo(66, 62);
            q.quadTo(80, 74, 76, 60);
            q.quadTo(84, 50, 76, 40);
            q.quadTo(80, 26, 66, 38);
            q.close();
            p.gradient(q, p.pale, p.main);
            p.highlight(q);
            p.strokeAccent(4.5f);
            p.line(40, 50, 60, 50);           // medula âmbar
            p.accentMark(50, 24, 0.85f);
        } else if (p.app()) {
            // contorno fino diagonal, pontas em anel, muito ar
            p.strokeMain();
            p.circle(31, 31, 8);
            p.circle(43, 23, 8);
            p.circle(57, 77, 8);
            p.circle(69, 69, 8);
            p.line(34, 38, 62, 66);
            p.line(46, 30, 74, 58);
            p.fillAccent();
            p.circle(50, 50, 3);
        } else {
            // osso horizontal cortado, rachadura neon no meio
            p.fillMain();
            p.polyFill(28, 30, 40, 38, 60, 38, 72, 30, 80, 42,
                    72, 50, 80, 58, 72, 70, 60, 62, 40, 62,
                    28, 70, 20, 58, 28, 50, 20, 42);
            p.strokeAccent(5.5f);
            p.line(46, 42, 52, 50);           // rachadura
            p.line(52, 50, 47, 58);
            p.fillDetail();
            p.polyFill(30, 36, 38, 40, 31, 44);
        }
    }

    // ---- 60 mulher -----------------------------------------------

    private static void woman(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // cabelo longo cheio, rosto claro, vestido de acento
            p.fillMain();
            p.rrect(28, 18, 72, 70, 20);      // cabelo
            p.fillDetail();
            p.oval(38, 26, 62, 56);           // rosto
            p.fillAccent();
            p.polyFill(38, 62, 62, 62, 72, 84, 28, 84); // vestido
            p.fillInk();
            p.circle(45, 40, 2.6f);
            p.circle(55, 40, 2.6f);
            p.strokeInk(3.5f);
            p.arc(44, 42, 56, 54, 30, 120);
            p.fillAccent();
            p.circle(50, 60, 3.5f);           // colar
        } else if (p.xia()) {
            // cabelo ondulado de vidro caindo de lado, brinco-faísca
            Path hair = new Path();
            hair.moveTo(50, 16);
            hair.quadTo(76, 18, 74, 46);
            hair.quadTo(82, 66, 66, 72);
            hair.quadTo(72, 52, 64, 40);
            hair.quadTo(50, 30, 36, 40);
            hair.quadTo(28, 54, 34, 70);
            hair.quadTo(20, 62, 26, 40);
            hair.quadTo(28, 18, 50, 16);
            hair.close();
            p.gradient(hair, p.pale, p.main);
            p.highlight(hair);
            p.fillDetail();
            p.oval(39, 28, 61, 56);           // rosto
            p.fillInk();
            p.circle(45, 41, 2.4f);
            p.circle(55, 41, 2.4f);
            p.strokeInk(3.5f);
            p.arc(45, 43, 55, 53, 30, 120);
            p.fillAccent();
            p.polyFill(40, 64, 60, 64, 68, 84, 32, 84); // blusa âmbar
            p.accentMark(68, 52, 0.8f);       // brinco
        } else if (p.app()) {
            // linha fina: arco do cabelo, rosto oval, ombros
            p.strokeMain();
            p.arc(30, 18, 70, 66, 180, 180);  // topo do cabelo
            p.line(30, 42, 30, 64);
            p.line(70, 42, 70, 64);
            p.oval(39, 28, 61, 56);           // rosto
            p.arc(28, 58, 72, 92, 200, 140);  // ombros
            p.fillMain();
            p.circle(45, 41, 2.2f);
            p.circle(55, 41, 2.2f);
            p.fillAccent();
            p.circle(66, 54, 3);              // brinco calmo
        } else {
            // bob angular cortado, rosto em cunha, vestido afiado
            p.fillMain();
            p.polyFill(30, 20, 70, 20, 76, 58, 62, 50, 38, 50,
                    24, 58);
            p.fillDetail();
            p.polyFill(39, 30, 61, 30, 58, 56, 50, 62, 42, 56);
            p.fillAccent();
            p.polyFill(38, 64, 62, 64, 74, 84, 26, 84);
            p.strokeInk(4.5f);
            p.line(42, 42, 48, 42);           // olhos em fenda
            p.line(52, 42, 58, 42);
            p.fillMain();
            p.polyFill(46, 52, 54, 52, 50, 57); // boca-cunha
        }
    }

    // ---- 61 homem ------------------------------------------------

    private static void man(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // cabelo curto em touca, rosto claro, camisa de acento
            p.fillDetail();
            p.oval(36, 24, 64, 58);           // rosto
            p.fillMain();
            p.arc(34, 16, 66, 52, 180, 180);  // touca do cabelo
            p.rect(34, 32, 66, 36);
            p.fillAccent();
            p.rrect(28, 62, 72, 84, 10);      // camisa
            p.fillDetail();
            p.polyFill(44, 62, 56, 62, 50, 72); // gola
            p.fillInk();
            p.circle(44, 43, 2.6f);
            p.circle(56, 43, 2.6f);
            p.strokeInk(3.5f);
            p.arc(44, 45, 56, 56, 30, 120);
        } else if (p.xia()) {
            // topete varrido de vidro, barba, camisa em gradiente
            Path shirt = rrectPath(28, 62, 72, 84, 10);
            p.gradient(shirt, p.pale, p.main);
            p.highlight(shirt);
            p.fillDetail();
            p.oval(37, 26, 63, 58);           // rosto
            p.fillMain();
            Path quiff = new Path();
            quiff.moveTo(36, 36);
            quiff.quadTo(34, 16, 56, 16);
            quiff.quadTo(72, 16, 66, 30);
            quiff.quadTo(54, 24, 44, 30);
            quiff.quadTo(38, 34, 36, 36);
            quiff.close();
            p.path(quiff);                    // topete
            p.arc(40, 40, 60, 62, 20, 140);   // barba
            p.fillInk();
            p.circle(45, 41, 2.4f);
            p.circle(55, 41, 2.4f);
            p.accentMark(74, 24, 0.85f);
        } else if (p.app()) {
            // contorno fino: cabeça, risca do cabelo, gravata
            p.strokeMain();
            p.oval(37, 20, 63, 54);           // cabeça
            p.arc(37, 18, 63, 44, 190, 130);  // cabelo
            p.arc(26, 56, 74, 94, 200, 140);  // ombros
            p.fillMain();
            p.circle(45, 38, 2.2f);
            p.circle(55, 38, 2.2f);
            p.strokeAccent(4.2f);
            p.line(50, 62, 50, 76);           // gravata
            p.fillAccent();
            p.circle(50, 60, 3);
        } else {
            // corte reto angular, mandíbula afiada, gola em cunha
            p.fillDetail();
            p.polyFill(38, 28, 62, 28, 60, 52, 50, 62, 40, 52);
            p.fillMain();
            p.polyFill(34, 28, 36, 16, 64, 16, 66, 28, 58, 24,
                    42, 24);                  // topo reto cortado
            p.fillAccent();
            p.polyFill(28, 84, 34, 64, 50, 74, 66, 64, 72, 84);
            p.strokeInk(4.5f);
            p.line(42, 40, 48, 40);           // olhos em fenda
            p.line(52, 40, 58, 40);
            p.line(45, 53, 55, 53);           // boca reta
        }
    }

    // ---- 62 calendário -------------------------------------------

    private static void calendar(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // página cheia redonda, faixa de acento, dias brancos
            p.fillMain();
            p.rrect(20, 24, 80, 82, 12);
            p.fillAccent();
            p.rrect(20, 24, 80, 42, 12);
            p.rect(20, 36, 80, 42);
            p.fillDetail();
            p.rrect(32, 16, 39, 32, 3.5f);    // argolas
            p.rrect(61, 16, 68, 32, 3.5f);
            p.circle(34, 54, 4);
            p.circle(50, 54, 4);
            p.circle(66, 54, 4);
            p.circle(34, 69, 4);
            p.circle(66, 69, 4);
            p.fillAccent();
            p.circle(50, 69, 6);              // dia marcado
        } else if (p.xia()) {
            // página de vidro com o dia em número grande
            Path page = rrectPath(22, 24, 78, 82, 12);
            p.gradient(page, p.pale, p.main);
            p.highlight(page);
            p.strokeAccent(6f);
            p.line(22, 42, 78, 42);           // faixa âmbar
            p.fillAccent();
            p.rrect(33, 16, 40, 32, 3.5f);
            p.rrect(60, 16, 67, 32, 3.5f);
            p.text("22", 50, 72, 30, p.detail);
            p.accentMark(74, 22, 0.8f);
        } else if (p.app()) {
            // contorno fino, linha do mês, três dias-ponto
            p.strokeMain();
            p.rrect(24, 26, 76, 80, 7);
            p.line(24, 42, 76, 42);
            p.line(36, 18, 36, 32);           // argolas
            p.line(64, 18, 64, 32);
            p.fillMain();
            p.circle(38, 56, 3);
            p.circle(62, 56, 3);
            p.circle(38, 69, 3);
            p.fillAccent();
            p.circle(50, 62, 4);              // dia marcado
        } else {
            // página de canto cortado, faixa neon, X no dia
            p.fillMain();
            p.polyFill(22, 24, 64, 24, 80, 40, 80, 82, 22, 82);
            p.fillAccent();
            p.polyFill(22, 24, 64, 24, 80, 40, 22, 40);
            p.fillDetail();
            p.polyFill(64, 24, 80, 40, 64, 40); // dobra cortada
            p.strokeDetail(6f);
            p.line(40, 54, 60, 74);           // X
            p.line(60, 54, 40, 74);
            p.fillInk();
            p.rect(31, 16, 38, 30);           // argolas quadradas
            p.rect(52, 16, 59, 30);
        }
    }

    // ---- 63 parar ------------------------------------------------

    private static void stop(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // placa redonda cheia com barra branca
            p.fillMain();
            p.circle(50, 50, 31);
            p.fillDetail();
            p.rrect(30, 43, 70, 57, 7);
            p.accentMark(74, 26, 0.9f);
        } else if (p.xia()) {
            // octógono de vidro com STOP escrito e faísca
            Path oct = p.poly(35, 20, 65, 20, 80, 35, 80, 65,
                    65, 80, 35, 80, 20, 65, 20, 35);
            p.gradient(oct, p.pale, p.main);
            p.highlight(oct);
            p.strokeAccent(4f);
            p.path(p.poly(38, 27, 62, 27, 73, 38, 73, 62,
                    62, 73, 38, 73, 27, 62, 27, 38));
            p.text("STOP", 50, 57, 17, p.detail);
            p.accentMark(76, 22, 0.8f);
        } else if (p.app()) {
            // proibição fina: anel e diagonal, só contorno
            p.strokeMain();
            p.circle(50, 50, 29);
            p.line(30, 30, 70, 70);
            p.fillAccent();
            p.circle(50, 50, 3);
        } else {
            // octógono neon de traço grosso, barra em cunha
            p.strokeMain(8.5f);
            p.path(p.poly(35, 19, 65, 19, 81, 35, 81, 65,
                    65, 81, 35, 81, 19, 65, 19, 35));
            p.fillAccent();
            p.polyFill(28, 57, 72, 43, 72, 57, 28, 71); // barra inclinada
            p.accentMark(74, 24, 0.8f);
        }
    }

    // ---- 64 pontos -----------------------------------------------

    private static void dots(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // três bolhas verticais grandes, a do meio de acento
            p.fillMain();
            p.circle(50, 26, 10);
            p.circle(50, 74, 10);
            p.fillAccent();
            p.circle(50, 50, 11);
            p.fillDetail();
            p.circle(46, 22, 3);
            p.circle(46, 46, 3.4f);
            p.circle(46, 70, 3);
        } else if (p.xia()) {
            // fileira horizontal de vidro dentro de cápsula
            p.stroke(p.main, 5f);
            p.rrect(16, 36, 84, 64, 14);
            Path a = circ(32, 50, 8);
            Path b = circ(50, 50, 8);
            Path c = circ(68, 50, 8);
            p.gradient(a, p.pale, p.main);
            p.gradient(b, p.accent, p.main);
            p.gradient(c, p.pale, p.main);
            p.highlight(b);
            p.accentMark(76, 26, 0.85f);
        } else if (p.app()) {
            // três anéis pequenos verticais, muito ar em volta
            p.strokeMain();
            p.circle(50, 28, 6);
            p.circle(50, 72, 6);
            p.strokeAccent(4.2f);
            p.circle(50, 50, 6);
        } else {
            // três losangos neon subindo em diagonal
            p.fillMain();
            p.polyFill(28, 62, 38, 72, 28, 82, 18, 72);
            p.polyFill(50, 40, 60, 50, 50, 60, 40, 50);
            p.fillAccent();
            p.polyFill(72, 18, 82, 28, 72, 38, 62, 28);
        }
    }

    // ---- 65 expandir ---------------------------------------------

    private static void expand(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // quatro cantos cheios em L, ponto de acento no centro
            p.fillMain();
            p.polyFill(20, 38, 20, 20, 38, 20, 38, 30, 30, 30,
                    30, 38);
            p.polyFill(62, 20, 80, 20, 80, 38, 70, 38, 70, 30,
                    62, 30);
            p.polyFill(20, 62, 30, 62, 30, 70, 38, 70, 38, 80,
                    20, 80);
            p.polyFill(70, 62, 80, 62, 80, 80, 62, 80, 62, 70,
                    70, 70);
            p.fillAccent();
            p.circle(50, 50, 7);
            p.fillDetail();
            p.circle(47, 47, 2.4f);
        } else if (p.xia()) {
            // seta dupla diagonal de vidro, faísca no destino
            Path arrow = p.poly(30, 70, 62, 38, 52, 38, 70, 20,
                    80, 20, 80, 48, 70, 38, 40, 68);
            // haste + cabeça rumo ao canto superior direito
            p.gradient(arrow, p.pale, p.main);
            p.highlight(arrow);
            p.fillAccent();
            p.polyFill(20, 62, 34, 62, 20, 76); // origem âmbar
            p.accentMark(26, 26, 0.9f);
        } else if (p.app()) {
            // só os quatro cantos em traço fino
            p.strokeMain();
            p.line(38, 24, 24, 24);
            p.line(24, 24, 24, 38);
            p.line(62, 24, 76, 24);
            p.line(76, 24, 76, 38);
            p.line(24, 62, 24, 76);
            p.line(24, 76, 38, 76);
            p.line(76, 62, 76, 76);
            p.line(62, 76, 76, 76);
            p.fillAccent();
            p.circle(50, 50, 3);
        } else {
            // quatro cunhas neon apontando p/ fora dos cantos
            p.fillMain();
            p.polyFill(18, 18, 42, 18, 18, 42);
            p.polyFill(82, 18, 58, 18, 82, 42);
            p.polyFill(18, 82, 42, 82, 18, 58);
            p.polyFill(82, 82, 58, 82, 82, 58);
            p.fillAccent();
            p.polyFill(50, 40, 60, 50, 50, 60, 40, 50); // losango
        }
    }

    // ---- 66 nota -------------------------------------------------

    private static void note(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // bilhete adesivo cheio, canto dobrado de acento
            p.fillMain();
            p.rrect(24, 20, 76, 82, 10);
            p.fillAccent();
            p.polyFill(76, 62, 76, 82, 56, 82); // dobra
            p.strokeDetail(5.5f);
            p.line(34, 36, 66, 36);
            p.line(34, 48, 66, 48);
            p.line(34, 60, 54, 60);
        } else if (p.xia()) {
            // caderno de vidro com espiral e faísca
            Path page = rrectPath(30, 20, 78, 82, 10);
            p.gradient(page, p.pale, p.main);
            p.highlight(page);
            p.strokeAccent(5f);
            p.circle(30, 34, 5);              // espiral
            p.circle(30, 50, 5);
            p.circle(30, 66, 5);
            p.strokeDetail(5f);
            p.line(44, 38, 68, 38);
            p.line(44, 52, 68, 52);
            p.line(44, 66, 58, 66);
            p.accentMark(74, 24, 0.8f);
        } else if (p.app()) {
            // folha em contorno fino, duas linhas e ponto
            p.strokeMain();
            p.rrect(28, 22, 72, 80, 7);
            p.line(38, 40, 62, 40);
            p.line(38, 54, 62, 54);
            p.fillAccent();
            p.circle(44, 68, 3.2f);
        } else {
            // nota rasgada angular, linhas neon, dobra em cunha
            p.fillMain();
            p.polyFill(26, 18, 66, 18, 78, 32, 74, 82, 34, 78,
                    22, 66);
            p.fillAccent();
            p.polyFill(66, 18, 78, 32, 64, 32); // canto cortado
            p.strokeDetail(6f);
            p.line(34, 42, 64, 38);
            p.line(34, 56, 62, 52);
            p.strokeAccent(6f);
            p.line(34, 69, 50, 67);
        }
    }

    // ---- 67 bolinha de cor ---------------------------------------

    private static void colorDot(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // bola cheia da cor do tema, satélite complementar
            p.fillMain();
            p.circle(46, 52, 26);
            p.fillAccent();
            p.circle(72, 30, 11);
            p.fillDetail();
            p.circle(37, 43, 7);              // brilho
            p.circle(68, 26, 3.4f);
        } else if (p.xia()) {
            // esfera de vidro quente com reflexo e faísca âmbar
            Path ball = circ(50, 52, 27);
            p.gradient(ball, p.pale, p.main);
            p.highlight(ball);
            p.strokeAccent(4f);
            p.circle(50, 52, 27);
            p.accentMark(74, 26, 1f);
        } else if (p.app()) {
            // anel fino com miolo pequeno: quase só ar
            p.strokeMain();
            p.circle(50, 50, 27);
            p.fillMain();
            p.circle(50, 50, 9);
            p.fillAccent();
            p.circle(69, 31, 3.4f);
        } else {
            // gema angular facetada neon
            p.fillMain();
            p.polyFill(50, 18, 78, 42, 64, 80, 36, 80, 22, 42);
            p.fillAccent();
            p.polyFill(50, 18, 78, 42, 50, 50, 22, 42); // faceta
            p.fillDetail();
            p.polyFill(38, 34, 50, 26, 46, 42);
            p.strokeInk(4f);
            p.line(50, 50, 50, 78);
        }
    }

    // ---- 68 abrir ------------------------------------------------

    private static void open(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // caixa cheia aberta, seta de acento escapando
            p.fillMain();
            p.polyFill(20, 48, 50, 36, 80, 48, 80, 80, 20, 80);
            p.fillInk();
            p.polyFill(20, 48, 50, 36, 80, 48, 50, 58); // boca
            p.strokeAccent(8f);
            p.line(50, 52, 68, 30);           // seta saindo
            p.fillAccent();
            p.polyFill(56, 22, 76, 22, 76, 42, 68, 34, 62, 40);
        } else if (p.xia()) {
            // porta entreaberta de vidro, luz âmbar na fresta
            Path door = p.poly(34, 18, 66, 26, 66, 82, 34, 82);
            p.gradient(door, p.pale, p.main);
            p.highlight(door);
            p.fillAccent();
            p.polyFill(66, 26, 78, 20, 78, 82, 66, 82); // fresta
            p.fillDetail();
            p.circle(58, 54, 4);              // maçaneta
            p.accentMark(26, 26, 0.85f);
        } else if (p.app()) {
            // caixa em contorno fino com seta p/ fora
            p.strokeMain();
            p.line(26, 44, 26, 76);
            p.line(26, 76, 74, 76);
            p.line(74, 76, 74, 44);
            p.strokeAccent(4.2f);
            p.line(50, 62, 70, 30);           // seta
            p.line(56, 30, 70, 30);
            p.line(70, 30, 70, 44);
        } else {
            // moldura quebrada angular, cunha-seta rompendo
            p.strokeMain(8.5f);
            p.line(24, 44, 24, 78);
            p.line(24, 78, 76, 78);
            p.line(76, 78, 76, 52);
            p.line(24, 44, 44, 44);
            p.fillAccent();
            p.polyFill(48, 58, 74, 24, 62, 24, 78, 18, 80, 40,
                    68, 34);                  // seta-cunha
        }
    }

    // ---- 69 ordenar ----------------------------------------------

    private static void sort(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // duas setas cheias opostas, uma de acento
            p.fillMain();
            p.polyFill(36, 18, 50, 38, 42, 38, 42, 82, 30, 82,
                    30, 38, 22, 38);          // sobe
            p.fillAccent();
            p.polyFill(64, 82, 78, 62, 70, 62, 70, 18, 58, 18,
                    58, 62, 50, 62);          // desce
        } else if (p.xia()) {
            // barras de vidro decrescentes com seta âmbar
            Path a = rrectPath(22, 26, 66, 36, 5);
            Path b = rrectPath(22, 45, 54, 55, 5);
            Path c = rrectPath(22, 64, 42, 74, 5);
            p.gradient(a, p.pale, p.main);
            p.gradient(b, p.pale, p.main);
            p.gradient(c, p.pale, p.main);
            p.highlight(a);
            p.fillAccent();
            p.polyFill(72, 30, 84, 50, 76, 50, 76, 74, 68, 74,
                    68, 50, 60, 50);          // seta p/ baixo
            p.accentMark(30, 18, 0.7f);
        } else if (p.app()) {
            // linhas finas sobe/desce com pontas mínimas
            p.strokeMain();
            p.line(38, 26, 38, 74);
            p.line(28, 38, 38, 26);
            p.line(48, 38, 38, 26);
            p.strokeAccent(4.2f);
            p.line(62, 26, 62, 74);
            p.line(52, 62, 62, 74);
            p.line(72, 62, 62, 74);
        } else {
            // pilhas de chevrons neon opostas
            p.strokeMain(8.5f);
            p.line(22, 42, 36, 28);
            p.line(36, 28, 50, 42);
            p.line(22, 62, 36, 48);
            p.line(36, 48, 50, 62);
            p.strokeAccent(8.5f);
            p.line(52, 38, 66, 52);
            p.line(66, 52, 80, 38);
            p.line(52, 58, 66, 72);
            p.line(66, 72, 80, 58);
        }
    }

    // ---- 70 pausar -----------------------------------------------

    private static void pause(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // duas barras gordas redondas, uma de acento
            p.fillMain();
            p.rrect(28, 22, 44, 78, 8);
            p.fillAccent();
            p.rrect(56, 22, 72, 78, 8);
            p.fillDetail();
            p.circle(34, 30, 3);
            p.circle(62, 30, 3);
        } else if (p.xia()) {
            // barras de vidro em gradiente com reflexo e faísca
            Path a = rrectPath(29, 23, 44, 77, 7);
            Path b = rrectPath(56, 23, 71, 77, 7);
            p.gradient(a, p.pale, p.main);
            p.gradient(b, p.accent, p.main);
            p.highlight(a);
            p.highlight(b);
            p.accentMark(76, 22, 0.85f);
        } else if (p.app()) {
            // duas linhas finas e muito ar
            p.strokeMain(5f);
            p.line(40, 26, 40, 74);
            p.strokeAccent(5f);
            p.line(60, 26, 60, 74);
        } else {
            // barras inclinadas em paralelogramo neon
            p.fillMain();
            p.polyFill(34, 20, 48, 20, 40, 80, 26, 80);
            p.fillAccent();
            p.polyFill(62, 20, 76, 20, 68, 80, 54, 80);
        }
    }

    // ---- 71 anime ------------------------------------------------

    private static void anime(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // rostinho chibi cheio com olhos de estrela
            p.fillMain();
            p.circle(50, 52, 29);
            p.strokeMain(7f);
            p.arc(34, 26, 66, 44, 200, 140);  // franja
            p.fillAccent();
            p.path(p.star(39, 50, 8, 3.4f, 5, -90)); // olhos
            p.path(p.star(61, 50, 8, 3.4f, 5, -90));
            p.fillDetail();
            p.oval(43, 62, 57, 72);           // boquinha aberta
            p.fillAccent();
            p.circle(28, 62, 4.5f);           // bochechas
            p.circle(72, 62, 4.5f);
        } else if (p.xia()) {
            // flor de cerejeira de vidro com faísca âmbar
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(i * 72 - 90);
                float cx = 50 + (float) Math.cos(a) * 17;
                float cy = 50 + (float) Math.sin(a) * 17;
                Path petal = circ(cx, cy, 13);
                p.gradient(petal, p.pale, p.main);
            }
            p.fillAccent();
            p.circle(50, 50, 8);              // miolo âmbar
            p.fillDetail();
            p.circle(50, 50, 3.4f);
            p.accentMark(76, 24, 0.9f);
        } else if (p.app()) {
            // brilho de quatro pontas em contorno fino
            p.strokeMain();
            p.path(p.star(46, 48, 26, 7, 4, -90));
            p.strokeAccent(4.2f);
            p.path(p.star(72, 70, 11, 3.2f, 4, -90));
            p.fillAccent();
            p.circle(46, 48, 3);
        } else {
            // explosão angular neon com olho em fenda no centro
            p.fillMain();
            p.path(p.star(50, 50, 33, 15, 8, -90));
            p.fillInk();
            p.circle(50, 50, 13);
            p.fillAccent();
            p.polyFill(40, 46, 60, 46, 54, 54, 46, 54); // olho-cunha
        }
    }

    // ---- 72 anterior ---------------------------------------------

    private static void prev(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // barra e triângulo cheios, ponta de acento
            p.fillAccent();
            p.rrect(20, 26, 30, 74, 5);
            p.fillMain();
            p.polyFill(78, 24, 78, 76, 40, 50);
            p.fillDetail();
            p.circle(68, 38, 4);
        } else if (p.xia()) {
            // dois triângulos de vidro sobrepostos, faísca
            Path a = p.poly(52, 26, 52, 74, 22, 50);
            Path b = p.poly(80, 26, 80, 74, 50, 50);
            p.gradient(b, p.pale, p.main);
            p.gradient(a, p.accent, p.main);
            p.highlight(b);
            p.accentMark(76, 20, 0.8f);
        } else if (p.app()) {
            // triângulo em contorno fino com linha de início
            p.strokeMain();
            p.line(28, 28, 28, 72);
            p.path(p.poly(72, 28, 72, 72, 40, 50));
            p.fillAccent();
            p.circle(60, 50, 3);
        } else {
            // chevrons duplos grossos neon p/ a esquerda
            p.strokeMain(9f);
            p.line(52, 24, 30, 50);
            p.line(30, 50, 52, 76);
            p.strokeAccent(9f);
            p.line(80, 24, 58, 50);
            p.line(58, 50, 80, 76);
        }
    }

    // ---- 73 próximo ----------------------------------------------

    private static void next(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // triângulo cheio e barra de acento no fim
            p.fillMain();
            p.polyFill(22, 24, 22, 76, 60, 50);
            p.fillAccent();
            p.rrect(70, 26, 80, 74, 5);
            p.fillDetail();
            p.circle(32, 38, 4);
        } else if (p.xia()) {
            // dois triângulos de vidro sobrepostos, faísca
            Path a = p.poly(48, 26, 48, 74, 78, 50);
            Path b = p.poly(20, 26, 20, 74, 50, 50);
            p.gradient(b, p.pale, p.main);
            p.gradient(a, p.accent, p.main);
            p.highlight(b);
            p.accentMark(24, 20, 0.8f);
        } else if (p.app()) {
            // triângulo em contorno fino com linha de fim
            p.strokeMain();
            p.path(p.poly(28, 28, 28, 72, 60, 50));
            p.line(72, 28, 72, 72);
            p.fillAccent();
            p.circle(40, 50, 3);
        } else {
            // chevrons duplos grossos neon p/ a direita
            p.strokeAccent(9f);
            p.line(20, 24, 42, 50);
            p.line(42, 50, 20, 76);
            p.strokeMain(9f);
            p.line(48, 24, 70, 50);
            p.line(70, 50, 48, 76);
        }
    }

    // ---- 74 chevron ----------------------------------------------

    private static void chevron(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // chevron gordo cheio p/ baixo, ponto de acento
            p.fillMain();
            p.polyFill(20, 32, 50, 62, 80, 32, 80, 48, 50, 78,
                    20, 48);
            p.fillAccent();
            p.circle(50, 26, 6);
            p.fillDetail();
            p.circle(48, 24, 2);
        } else if (p.xia()) {
            // chevron duplo de vidro em camadas
            Path a = p.poly(22, 28, 50, 56, 78, 28, 78, 42,
                    50, 70, 22, 42);
            Path b = p.poly(32, 56, 50, 74, 68, 56, 68, 66,
                    50, 84, 32, 66);
            p.gradient(a, p.pale, p.main);
            p.highlight(a);
            p.gradient(b, p.accent, p.main);
            p.accentMark(76, 20, 0.8f);
        } else if (p.app()) {
            // um traço fino em V, muito ar
            p.strokeMain(5f);
            p.line(28, 38, 50, 62);
            p.line(50, 62, 72, 38);
            p.fillAccent();
            p.circle(50, 74, 3.2f);
        } else {
            // três cunhas neon empilhadas p/ baixo
            p.fillMain();
            p.polyFill(24, 22, 76, 22, 50, 44);
            p.fillAccent();
            p.polyFill(30, 44, 70, 44, 50, 64);
            p.fillMain();
            p.polyFill(38, 64, 62, 64, 50, 82);
        }
    }

    // ---- 75 tema (pincel/aparência) ------------------------------

    private static void theme(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // pincel cheio diagonal mergulhado na poça de acento
            p.fillAccent();
            p.oval(20, 66, 56, 84);           // poça de tinta
            p.fillMain();
            p.polyFill(58, 18, 72, 32, 46, 58, 32, 44); // cabo
            p.fillInk();
            p.polyFill(32, 44, 46, 58, 34, 72, 24, 60); // virola/ponta
            p.fillDetail();
            p.circle(34, 74, 4);
            p.accentMark(78, 24, 0.85f);
        } else if (p.xia()) {
            // paleta de vidro com cores e faísca âmbar
            Path palette = new Path();
            palette.moveTo(50, 20);
            palette.quadTo(82, 22, 80, 52);
            palette.quadTo(78, 76, 56, 76);
            palette.quadTo(46, 76, 46, 66);
            palette.quadTo(46, 56, 34, 58);
            palette.quadTo(20, 58, 20, 42);
            palette.quadTo(22, 20, 50, 20);
            palette.close();
            p.gradient(palette, p.pale, p.main);
            p.highlight(palette);
            p.fillAccent();
            p.circle(38, 36, 6);
            p.fillDetail();
            p.circle(58, 32, 6);
            p.fillInk();
            p.circle(68, 48, 6);
            p.cut();
            p.circle(34, 48, 5);              // furo do polegar
            p.accentMark(76, 22, 0.85f);
        } else if (p.app()) {
            // pincel em contorno fino, gota azul na ponta
            p.strokeMain();
            p.line(64, 22, 44, 52);           // cabo
            p.line(72, 30, 52, 60);
            p.line(64, 22, 72, 30);
            p.path(p.poly(44, 52, 52, 60, 34, 76, 30, 64));
            p.fillAccent();
            p.circle(30, 78, 4.5f);           // gota
        } else {
            // pincel angular neon com pincelada-cunha
            p.fillMain();
            p.polyFill(62, 16, 78, 32, 50, 60, 34, 44); // cabo cortado
            p.fillAccent();
            p.polyFill(34, 44, 50, 60, 30, 78, 22, 58); // ponta
            p.strokeAccent(7f);
            p.line(24, 82, 62, 74);           // pincelada
            p.fillDetail();
            p.polyFill(66, 24, 72, 30, 62, 36);
        }
    }

    // ---- 76 rodar celular ----------------------------------------

    private static void home(ArtisticGlyphs.Pen p) {
        // casinha de voltar a tela inicial, desenho proprio em
        // cada linguagem (antes caia no circulo padrao)
        if (p.sam() || p.xia()) {
            // casinha caricata e macia: telhado curvo, chamine
            // com fumaca, porta em arco, janela redonda, arbustos
            Path house = new Path();
            house.moveTo(50, 15);
            house.cubicTo(63, 23, 79, 35, 87, 48);
            house.cubicTo(81, 51, 75, 51, 71, 47);
            house.lineTo(71, 78);
            house.cubicTo(71, 84, 66, 86, 59, 86);
            house.lineTo(41, 86);
            house.cubicTo(34, 86, 29, 84, 29, 78);
            house.lineTo(29, 47);
            house.cubicTo(25, 51, 19, 51, 13, 48);
            house.cubicTo(21, 35, 37, 23, 50, 15);
            house.close();
            if (p.xia()) {
                p.gradient(house, p.pale, p.main);
                p.highlight(house);
            } else {
                p.fillMain(); p.path(house);
            }
            p.fillAccent();
            p.rrect(61, 22, 70, 38, 3);       // chamine
            p.fillPale();
            p.circle(67, 16, 4.6f);           // fumacinha
            p.circle(74, 10, 3.4f);
            p.fillAccent();
            p.circle(26, 82, 6.5f);           // arbustos
            p.circle(75, 82, 7f);
            Path door = new Path();
            door.moveTo(42, 86); door.lineTo(42, 65);
            door.cubicTo(42, 56, 58, 56, 58, 65);
            door.lineTo(58, 86); door.close();
            p.fillDetail(); p.path(door);     // porta em arco
            p.fillAccent();
            p.circle(50, 43, 5.5f);           // janela redonda
            p.fillDetail();
            p.circle(48, 41, 1.8f);
            p.accentMark(84, 24, 0.8f);
        } else if (p.app()) {
            p.strokeMain();
            p.path(p.poly(50, 18, 82, 48, 72, 48, 72, 82, 28, 82,
                    28, 48, 18, 48));
            p.line(43, 82, 43, 60);
            p.line(57, 82, 57, 60);
            p.line(43, 60, 57, 60);
            p.fillAccent();
            p.circle(50, 42, 4);
        } else {
            p.fillMain();
            p.polyFill(50, 14, 88, 46, 76, 46, 76, 86, 24, 86,
                    24, 46, 12, 46);
            p.fillInk();
            p.polyFill(42, 86, 42, 58, 58, 58, 58, 86);
            p.fillAccent();
            p.polyFill(50, 34, 60, 44, 40, 44); // janela-cunha
            p.polyFill(78, 16, 88, 30, 70, 30);
        }
    }

    private static void rotatePhone(ArtisticGlyphs.Pen p) {
        if (p.sam()) {
            // celular em pé cheio, seta circular de acento em volta
            p.fillMain();
            p.rrect(34, 20, 66, 80, 9);
            p.fillDetail();
            p.rrect(39, 28, 61, 66, 5);       // tela
            p.fillAccent();
            p.circle(50, 73, 3.4f);
            p.strokeAccent(6.5f);
            p.arc(16, 16, 84, 84, 300, 110);  // giro
            p.fillAccent();
            p.polyFill(72, 14, 84, 26, 66, 28); // ponta da seta
        } else if (p.xia()) {
            // celular deitado de vidro, faísca marcando o giro
            Path phone = rrectPath(18, 34, 82, 66, 9);
            p.gradient(phone, p.pale, p.main);
            p.highlight(phone);
            p.fillDetail();
            p.rrect(26, 39, 68, 61, 5);       // tela
            p.fillAccent();
            p.circle(75, 50, 3.2f);
            p.strokeAccent(5.5f);
            p.arc(24, 12, 76, 60, 200, 120);  // arco do giro
            p.accentMark(76, 22, 0.9f);
        } else if (p.app()) {
            // celular em contorno fino, um arco calmo de giro
            p.strokeMain();
            p.rrect(36, 22, 64, 78, 7);
            p.line(44, 70, 56, 70);           // botão
            p.strokeAccent(4.2f);
            p.arc(20, 14, 80, 74, 300, 100);  // arco
            p.line(72, 18, 80, 26);           // ponta
            p.line(64, 24, 80, 26);
        } else {
            // celular diagonal cortado, cunhas de giro neon
            p.fillMain();
            p.polyFill(44, 16, 70, 30, 50, 84, 24, 70);
            p.fillInk();
            p.polyFill(46, 28, 62, 36, 50, 70, 34, 62); // tela
            p.fillAccent();
            p.polyFill(72, 18, 84, 34, 66, 34); // cunha de giro
            p.polyFill(28, 82, 16, 66, 34, 66);
            p.strokeAccent(6f);
            p.arc(14, 14, 86, 86, 320, 70);
            p.arc(14, 14, 86, 86, 140, 70);
        }
    }
}
