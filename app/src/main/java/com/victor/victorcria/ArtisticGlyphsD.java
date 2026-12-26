package com.victor.victorcria;

import android.graphics.Path;

/**
 * Lote D: os conjuntos das referências que o usuário mandou
 * (2026-12-23), desenho próprio por função nos dois, SEM borda,
 * cartão ou squircle em volta do ícone (pedido dele: acabar com
 * as bordas nos ícones; sem contorno em nenhum botão):
 *
 *  - Suave claro: squircle branco frio, sombra macia e glifo
 *    cheio em gradiente diagonal continuo de cores analogas.
 *  - Neon escuro: contorno neon vazado de uma cor viva por
 *    funcao, sem preenchimento nem caixa (halo em neonGlow).
 *  - Cartão vibrante inspirado: motivo solto e grande na cor
 *    vibrante com silhueta gemea em acento atras (duotone) —
 *    o clima dos cartões, sem o cartão atrás.
 *  - Neon macinho inspirado: motivo solto na cor neon com
 *    sombra macia e luz branca dentro do motivo — o clima do
 *    squircle, sem o squircle atrás.
 *  - Vidro colorido inspirado: motivo rico, grande, preenchendo
 *    a célula, em faixas translúcidas de cores análogas que se
 *    mesclam onde se cruzam, com vazados de cor e brilho suave
 *    — sem caixa/moldura atrás.
 *  - Brilho vibrante inspirado: motivo rico e grande em
 *    gradiente vibrante de três cores análogas, com brilho
 *    colorido embaixo e luz macia por cima — sem caixa, cartão ou squircle atrás.
 *  Nenhum conjunto usa brilhos/pontinhos soltos ao redor do
 *  motivo (sem partículas, pedido do Victor 2026-12-26).
 *
 * Fundo transparente de verdade, tamanho padrão e nenhum
 * contorno/moldura em volta do glifo em nenhum dos dois.
 * Só inspiração de linguagem, sem copiar as imagens.
 */
final class ArtisticGlyphsD {
    private ArtisticGlyphsD() { }

    static boolean draw(ArtisticGlyphs.Pen p, int glyph) {
        if (p.mono()) mono(p, glyph);
        else if (p.coreNeon()) coreNeon(p, glyph);
        else if (p.soft()) soft(p, glyph);
        else if (p.card()) card(p, glyph);
        else if (p.neon()) neon(p, glyph);
        else if (p.glass()) glass(p, glyph);
        else if (p.glow()) glow(p, glyph);
        else return false;
        return true;
    }

    // ---- composição: suave claro (referência 1) ------------------
    // Squircle branco frio com sombra macia e glifo cheio em
    // gradiente vivo de cores análogas, sem partículas.

    private static void soft(ArtisticGlyphs.Pen p, int glyph) {
        Path tile = new Path();
        tile.addRoundRect(new android.graphics.RectF(8, 8, 92, 92),
                27, 27, Path.Direction.CW);
        // sombra macia curta, so embaixo (referencia clara)
        p.canvas.save();
        p.canvas.translate(0, 2.6f);
        p.fillAlpha(0xFF93A3C2, 78);
        p.path(tile);
        p.canvas.restore();
        p.gradient(tile, 0xFFF9FBFE, 0xFFDFE7F2);
        p.canvas.save();
        p.canvas.clipPath(tile);
        p.fillAlpha(0xFFFFFFFF, 130);
        p.oval(10, 0, 90, 32);
        p.canvas.restore();
        // glifo cheio em gradiente diagonal continuo de tres
        // cores analogas (nao tres faixas fatiadas com emenda),
        // maior dentro do squircle, como a referencia; os furos
        // do motivo mostram o branco frio do tile
        int layer = p.canvas.saveLayer(
                new android.graphics.RectF(0, 0, 100, 100), null);
        p.canvas.save();
        p.canvas.scale(1.12f, 1.12f, 50, 50);
        motifGradient(p, glyph);
        p.canvas.restore();
        p.canvas.restoreToCount(layer);
    }

    // ---- composição: neon escuro (referência 2) -----------------
    // Contorno neon vazado de UMA cor viva por função, sem
    // preenchimento, sem caixa e sem partículas; o halo da
    // mesma cor entra depois, em ArtisticGlyphs.neonGlow.
    // Desenho próprio: o motivo vira só contorno (forma vazada,
    // detalhe interno em linha), diferente do traço fino neutro
    // do conjunto Apple e do motivo cheio dos outros conjuntos.

    private static void coreNeon(ArtisticGlyphs.Pen p, int glyph) {
        int layer = p.canvas.saveLayer(
                new android.graphics.RectF(0, 0, 100, 100), null);
        p.canvas.save();
        p.canvas.scale(1.16f, 1.16f, 50, 50);
        motifOutline(p, glyph, p.main);
        p.canvas.restore();
        p.canvas.restoreToCount(layer);
    }

    // ---- padrao monocromatico (rodape Pinterest) ---------------
    // Contorno vazado de UMA cor so: branco no escuro/AMOLED,
    // preto no claro. Sem halo, sem gradiente, sem caixa.

    private static void mono(ArtisticGlyphs.Pen p, int glyph) {
        int layer = p.canvas.saveLayer(
                new android.graphics.RectF(0, 0, 100, 100), null);
        p.canvas.save();
        p.canvas.scale(1.16f, 1.16f, 50, 50);
        motifOutline(p, glyph, p.monoColor);
        p.canvas.restore();
        p.canvas.restoreToCount(layer);
    }

    // ---- composição: vibrante solto (sem cartão) ------------------

    private static void card(ArtisticGlyphs.Pen p, int glyph) {
        // motivo grande e solto na cor vibrante da função,
        // sem cartão/moldura atrás dele; assinatura propria:
        // silhueta gemea em acento deslocada atras (duotone),
        // sem brilhos/pontinhos soltos (sem partículas)
        p.canvas.save();
        p.canvas.translate(3.4f, 3.4f);
        p.canvas.scale(1.18f, 1.18f, 50, 50);
        motif(p, glyph, p.accent, 255);
        p.canvas.restore();
        p.canvas.save();
        p.canvas.scale(1.18f, 1.18f, 50, 50);
        motif(p, glyph, p.main, 255);
        p.canvas.restore();
    }

    // ---- composição: neon solto (sem squircle) --------------------

    private static void neon(ArtisticGlyphs.Pen p, int glyph) {
        // sombra macia deslocada atrás do motivo solto
        p.canvas.save();
        p.canvas.translate(0, 3.2f);
        p.canvas.scale(1.08f, 1.08f, 50, 50);
        motif(p, glyph, p.ink, 110);
        p.canvas.restore();
        // motivo neon solto, sem squircle/moldura em volta
        p.canvas.save();
        p.canvas.scale(1.08f, 1.08f, 50, 50);
        motif(p, glyph, p.main, 255);
        p.canvas.restore();
        // assinatura propria: luz branca macia DENTRO do motivo,
        // recortada na metade de cima — sem pontinho solto
        // (sem partículas)
        int save = p.canvas.save();
        p.canvas.clipPath(p.poly(-6, -6, 106, -6, 106, 30, -6, 54));
        p.canvas.translate(-1.6f, -2.4f);
        p.canvas.scale(1.08f, 1.08f, 50, 50);
        motif(p, glyph, 0xFFFFFFFF, 66);
        p.canvas.restoreToCount(save);
    }

    // ---- composição: vidro colorido análogo (sem caixa) ---------

    private static void glass(ArtisticGlyphs.Pen p, int glyph) {
        // brilho suave atrás: o motivo grande em halo análogo
        // translúcido, deslocado para baixo — luz vazando do vidro
        p.canvas.save();
        p.canvas.translate(0, 3.6f);
        p.canvas.scale(1.30f, 1.30f, 50, 50);
        motif(p, glyph, p.analogPlus, 64);
        p.canvas.restore();
        p.canvas.save();
        p.canvas.translate(-2.4f, -2.4f);
        p.canvas.scale(1.24f, 1.24f, 50, 50);
        motif(p, glyph, p.analogMinus, 52);
        p.canvas.restore();
        // motivo rico e grande, preenchendo a célula, em três
        // faixas diagonais translúcidas de cores análogas
        // (vizinha -38°, principal, vizinha +38°) que se
        // sobrepõem: onde se cruzam, a cor mescla de verdade e
        // os furos do motivo viram vazados transparentes
        int[] bandColors = {p.analogMinus, p.main, p.analogPlus};
        float[][] bands = {
                {-6, -6, 50, -6, 36, 106, -6, 106},
                {40, -6, 70, -6, 56, 106, 26, 106},
                {60, -6, 106, -6, 106, 106, 46, 106}};
        for (int i = 0; i < bands.length; i++) {
            int save = p.canvas.save();
            p.canvas.clipPath(p.poly(bands[i]));
            p.canvas.scale(1.22f, 1.22f, 50, 50);
            motif(p, glyph, bandColors[i], 218);
            p.canvas.restoreToCount(save);
        }
        // fio de luz do vidro: o motivo em branco translúcido
        // deslocado para o topo-esquerda, só na metade de cima
        int save = p.canvas.save();
        p.canvas.clipPath(p.poly(-6, -6, 106, -6, 106, 34, -6, 58));
        p.canvas.translate(-1.6f, -2.2f);
        p.canvas.scale(1.22f, 1.22f, 50, 50);
        motif(p, glyph, 0xFFFFFFFF, 46);
        p.canvas.restoreToCount(save);
        // sem gotas/brilhos soltos ao redor (sem partículas)
    }

    // ---- composição: brilho vibrante análogo (sem caixa) -------

    private static void glow(ArtisticGlyphs.Pen p, int glyph) {
        // brilho colorido embaixo: poça de luz nas três cores
        // análogas e a silhueta do motivo vazando luz para baixo,
        // como o reflexo colorido da referência — sem caixa atrás
        p.fillAlpha(p.analogMinus, 72);
        p.oval(14, 72, 58, 98);
        p.fillAlpha(p.main, 82);
        p.oval(30, 76, 74, 100);
        p.fillAlpha(p.analogPlus, 72);
        p.oval(46, 72, 90, 98);
        p.canvas.save();
        p.canvas.translate(0, 6.5f);
        p.canvas.scale(1.34f, 1.34f, 50, 50);
        motif(p, glyph, p.analogPlus, 58);
        p.canvas.restore();
        p.canvas.save();
        p.canvas.translate(0, 4.2f);
        p.canvas.scale(1.30f, 1.30f, 50, 50);
        motif(p, glyph, p.main, 52);
        p.canvas.restore();
        // motivo rico e grande, preenchendo a célula, em
        // gradiente vibrante de três cores análogas (vizinha
        // -38°, principal, vizinha +38°) em faixas horizontais
        // que se sobrepõem e mesclam nas passagens
        int[] bandColors = {p.analogMinus, p.main, p.analogPlus};
        float[][] bands = {
                {-6, -6, 106, 44},
                {-6, 34, 106, 70},
                {-6, 60, 106, 106}};
        for (int i = 0; i < bands.length; i++) {
            int save = p.canvas.save();
            p.canvas.clipRect(bands[i][0], bands[i][1],
                    bands[i][2], bands[i][3]);
            p.canvas.scale(1.26f, 1.26f, 50, 50);
            motif(p, glyph, bandColors[i], 238);
            p.canvas.restoreToCount(save);
        }
        // luz macia por cima: o motivo em branco translúcido
        // deslocado para o topo, recortado na metade de cima
        int save = p.canvas.save();
        p.canvas.clipPath(p.poly(-6, -6, 106, -6, 106, 30, -6, 52));
        p.canvas.translate(-1.4f, -2.6f);
        p.canvas.scale(1.26f, 1.26f, 50, 50);
        motif(p, glyph, 0xFFFFFFFF, 62);
        p.canvas.restoreToCount(save);
        // sem estrela/pontinhos soltos no canto (sem partículas):
        // a assinatura e a poca de luz + gradiente de tres analogas
    }

    // ---- motivos próprios por função (solto, sem moldura) ---

    /** Canetinha do motivo, em tres linguagens de desenho:
     *  SOLID (uma cor cheia), GRADIENT (cheio em gradiente
     *  analogas, Suave claro) e OUTLINE (so contorno vazado,
     *  Neon escuro: forma cheia vira contorno, furo vira
     *  detalhe em linha/ponto). E a mesma geometria-base da
     *  funcao redesenhada em cada linguagem — nao e so troca
     *  de cor/caixa, mas tambem nao e ilustracao nova por
     *  conjunto (limite honesto do desenho programatico). */
    private static final class M {
        static final int SOLID = 0, GRADIENT = 1, OUTLINE = 2;
        final ArtisticGlyphs.Pen p;
        final int color;
        final int alpha;
        final int mode;
        private boolean fillMode;

        M(ArtisticGlyphs.Pen p, int color, int alpha) {
            this(p, color, alpha, SOLID);
        }
        M(ArtisticGlyphs.Pen p, int color, int alpha, int mode) {
            this.p = p; this.color = color; this.alpha = alpha;
            this.mode = mode;
        }

        void f() {
            fillMode = true;
            if (mode == GRADIENT) p.fillGradient(alpha);
            else if (mode == OUTLINE)
                p.strokeAlpha(color, alpha, 4.8f);
            else p.fillAlpha(color, alpha);
        }
        void s(float w) {
            fillMode = false;
            if (mode == GRADIENT) p.strokeGradient(alpha, w);
            else if (mode == OUTLINE)
                // traco neon quase uniforme, como a referencia
                p.strokeAlpha(color, alpha,
                        Math.max(4.2f, Math.min(6.2f, w * 0.82f)));
            else p.strokeAlpha(color, alpha, w);
        }
        void circ(float x, float y, float r) {
            // ponto pequeno no contorno neon continua ponto
            // cheio (olho, flash, centro), nao anel minusculo
            if (mode == OUTLINE && fillMode && r <= 3.6f) {
                p.fillAlpha(color, alpha);
                p.circle(x, y, r);
                p.strokeAlpha(color, alpha, 4.8f);
                return;
            }
            p.circle(x, y, r);
        }
        void oval(float l, float t, float r, float b) {
            p.oval(l, t, r, b);
        }
        void rr(float l, float t, float r, float b, float rad) {
            p.rrect(l, t, r, b, rad);
        }
        void poly(float... xy) { p.polyFill(xy); }
        void line(float x1, float y1, float x2, float y2) {
            p.line(x1, y1, x2, y2);
        }
        void arc(float l, float t, float r, float b,
                 float start, float sweep) {
            p.arc(l, t, r, b, start, sweep);
        }
        void path(Path path) { p.path(path); }
        /** Furo no motivo: recorte transparente de verdade —
         *  sem cartão/squircle atrás, o fundo aparece no furo.
         *  No contorno neon nao ha o que furar: o detalhe vira
         *  anel/ponto desenhado na mesma cor viva. */
        void hole(float x, float y, float r) {
            if (mode == OUTLINE) {
                if (r <= 3.2f) {
                    p.fillAlpha(color, alpha);
                    p.circle(x, y, r);
                } else {
                    p.strokeAlpha(color, alpha, 3.9f);
                    p.circle(x, y, r);
                }
                return;
            }
            p.cut(); p.circle(x, y, r);
        }
        void holeLine(float x1, float y1, float x2, float y2, float w) {
            if (mode == OUTLINE) {
                p.strokeAlpha(color, alpha, Math.min(w, 4.6f));
                p.line(x1, y1, x2, y2);
                return;
            }
            p.cutStroke(w); p.line(x1, y1, x2, y2);
        }
        void holeRr(float l, float t, float r, float b, float rad) {
            if (mode == OUTLINE) {
                p.strokeAlpha(color, alpha, 3.9f);
                p.rrect(l, t, r, b, rad);
                return;
            }
            p.cut(); p.rrect(l, t, r, b, rad);
        }
        void holeArc(float l, float t, float r, float b,
                     float start, float sweep, float w) {
            if (mode == OUTLINE) {
                p.strokeAlpha(color, alpha, Math.min(w, 4.6f));
                p.arc(l, t, r, b, start, sweep);
                return;
            }
            p.cutStroke(w); p.arc(l, t, r, b, start, sweep);
        }
    }

    private static void motif(ArtisticGlyphs.Pen p, int glyph,
                              int color, int alpha) {
        motif(p, glyph, new M(p, color, alpha));
    }

    /** Motivo cheio em gradiente analogas (Suave claro). */
    private static void motifGradient(ArtisticGlyphs.Pen p,
                                      int glyph) {
        motif(p, glyph, new M(p, p.main, 255, M.GRADIENT));
    }

    /** Motivo so em contorno neon vazado (Neon escuro). */
    private static void motifOutline(ArtisticGlyphs.Pen p,
                                     int glyph, int color) {
        motif(p, glyph, new M(p, color, 255, M.OUTLINE));
    }

    private static void motif(ArtisticGlyphs.Pen p, int glyph,
                              M m) {
        int color = m.color;
        int alpha = m.alpha;
        switch (glyph) {
            case AppIcons.IMAGE:
                m.s(5.5f); m.rr(28, 30, 72, 70, 8);
                m.f(); m.poly(32, 66, 44, 48, 54, 59, 61, 51, 68, 66);
                m.circ(61, 40, 4.6f);
                break;
            case AppIcons.FOLDER:
                m.f(); m.rr(28, 32, 48, 44, 6);
                m.rr(26, 40, 74, 70, 8);
                m.holeLine(36, 55, 58, 55, 4.5f);
                break;
            case AppIcons.BOARD:
                m.s(5.5f); m.rr(28, 28, 72, 62, 7);
                m.line(38, 62, 33, 74); m.line(62, 62, 67, 74);
                m.s(4.5f); m.path(p.poly(36, 54, 46, 40, 55, 48, 65, 36));
                break;
            case AppIcons.BOOK:
                m.f();
                m.poly(50, 36, 36, 30, 28, 32, 28, 68, 36, 66, 50, 70);
                m.poly(50, 36, 64, 30, 72, 32, 72, 68, 64, 66, 50, 70);
                m.holeLine(50, 38, 50, 68, 3.5f);
                break;
            case AppIcons.PLAY:
                m.s(5.5f); m.circ(50, 50, 21);
                m.f(); m.poly(44, 40, 62, 50, 44, 60);
                break;
            case AppIcons.PALETTE:
                m.f(); m.circ(50, 50, 22);
                m.hole(42, 42, 4.2f); m.hole(56, 39, 4.2f);
                m.hole(62, 51, 4.2f); m.hole(58, 62, 5.4f);
                break;
            case AppIcons.PROFILE:
                m.f(); m.circ(50, 40, 11);
                m.path(arcPath(28, 78, 72, 52));
                break;
            case AppIcons.IDEA:
                m.f(); m.circ(50, 44, 15);
                m.rr(44, 60, 56, 66, 3); m.rr(45, 68, 55, 72, 3);
                m.s(4.5f);
                m.line(28, 32, 33, 37); m.line(72, 32, 67, 37);
                m.line(50, 22, 50, 27);
                break;
            case AppIcons.HELP:
                m.s(5.5f); m.circ(50, 50, 21);
                p.text("?", 50, 60, 30, colorWithAlpha(color, alpha));
                break;
            case AppIcons.LINK:
                m.s(6f);
                rotRr(p, m, 41, 50, 26, 15, -38);
                rotRr(p, m, 59, 50, 26, 15, -38);
                break;
            case AppIcons.SAVE:
                m.f(); m.rr(29, 29, 71, 71, 7);
                m.holeLine(38, 29, 38, 47, 4f);
                m.holeRr(41, 31, 62, 46, 3);
                m.holeRr(37, 54, 63, 69, 3);
                break;
            case AppIcons.CLOUD:
                m.f(); m.path(cloudPath());
                break;
            case AppIcons.DOWNLOAD:
                m.s(7f); m.line(50, 28, 50, 56);
                m.f(); m.poly(38, 48, 62, 48, 50, 64);
                m.s(6f); m.path(p.poly(30, 62, 30, 72, 70, 72, 70, 62));
                break;
            case AppIcons.UPLOAD:
                m.s(7f); m.line(50, 58, 50, 36);
                m.f(); m.poly(38, 42, 62, 42, 50, 27);
                m.s(6f); m.path(p.poly(30, 62, 30, 72, 70, 72, 70, 62));
                break;
            case AppIcons.TRASH:
                m.f(); m.poly(34, 40, 66, 40, 63, 72, 37, 72);
                m.rr(29, 33, 71, 39, 3); m.rr(44, 27, 56, 33, 3);
                m.holeLine(44, 47, 45, 65, 4f);
                m.holeLine(56, 47, 55, 65, 4f);
                break;
            case AppIcons.SEARCH:
                m.s(6.5f); m.circ(45, 45, 16);
                m.s(7.5f); m.line(57, 57, 70, 70);
                break;
            case AppIcons.CAMERA:
                m.f(); m.rr(27, 37, 73, 69, 9); m.rr(41, 30, 59, 39, 4);
                m.hole(50, 53, 10); m.f(); m.circ(50, 53, 5);
                m.hole(66, 44, 2.6f);
                break;
            case AppIcons.MUSIC:
                m.s(5.5f); m.line(58, 30, 58, 58); m.line(38, 37, 38, 64);
                m.f(); m.poly(38, 30, 58, 25, 58, 34, 38, 39);
                m.oval(29, 58, 43, 69); m.oval(49, 52, 63, 63);
                break;
            case AppIcons.CLOCK:
                m.s(5.5f); m.circ(50, 50, 21);
                m.s(5f); m.line(50, 50, 50, 38); m.line(50, 50, 59, 55);
                m.f(); m.circ(50, 50, 3);
                break;
            case AppIcons.SHIELD:
                m.f(); m.path(shieldPath());
                m.holeLine(41, 50, 47, 57, 5.5f);
                m.holeLine(47, 57, 60, 42, 5.5f);
                break;
            case AppIcons.EYE:
                m.s(5.5f); m.path(eyePath());
                m.f(); m.circ(50, 50, 8.5f);
                m.hole(50, 50, 3.6f);
                break;
            case AppIcons.MENU:
                m.s(6.5f);
                m.line(32, 38, 68, 38); m.line(32, 50, 68, 50);
                m.line(32, 62, 68, 62);
                break;
            case AppIcons.CLOSE:
                m.s(8f);
                m.line(35, 35, 65, 65); m.line(65, 35, 35, 65);
                break;
            case AppIcons.PLUS:
                m.f();
                m.poly(44, 29, 56, 29, 56, 44, 71, 44, 71, 56, 56, 56,
                        56, 71, 44, 71, 44, 56, 29, 56, 29, 44, 44, 44);
                break;
            case AppIcons.CHECK:
                m.s(8.5f); m.path(p.poly(32, 52, 45, 65, 69, 36));
                break;
            case AppIcons.STAR:
                m.f(); m.path(p.star(50, 51, 23, 9.5f, 5, -90));
                break;
            case AppIcons.GLOBE:
                m.s(5f); m.circ(50, 50, 21);
                m.oval(40, 29, 60, 71);
                m.line(29, 50, 71, 50);
                m.arc(32, 36, 68, 58, 15, 150);
                m.arc(32, 42, 68, 64, 195, 150);
                break;
            case AppIcons.PIN:
                m.f(); m.path(pinPath());
                m.hole(50, 44, 7.5f);
                break;
            case AppIcons.FLASK:
                m.f();
                m.poly(44, 27, 56, 27, 56, 40, 68, 66, 64, 72, 36, 72,
                        32, 66, 44, 40);
                m.hole(45, 60, 3.4f); m.hole(55, 53, 2.6f);
                break;
            case AppIcons.WHEEL:
                m.s(6f); m.circ(50, 50, 20);
                m.s(4.5f);
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(i * 60 + 15);
                    m.line(50, 50,
                            50 + (float) Math.cos(a) * 19,
                            50 + (float) Math.sin(a) * 19);
                }
                m.f(); m.circ(50, 50, 5.5f);
                break;
            case AppIcons.PENCIL:
                m.f();
                m.poly(62, 26, 74, 38, 46, 66, 33, 69, 36, 56);
                m.holeLine(57, 33, 67, 43, 4f);
                m.s(5f); m.line(30, 74, 52, 74);
                break;
            case AppIcons.GRID:
                m.f();
                m.rr(29, 29, 47, 47, 6); m.rr(53, 29, 71, 47, 6);
                m.rr(29, 53, 47, 71, 6); m.rr(53, 53, 71, 71, 6);
                break;
            case AppIcons.EXIT:
                m.s(5.5f); m.path(p.poly(58, 28, 34, 28, 34, 72, 58, 72));
                m.s(6.5f); m.line(46, 50, 68, 50);
                m.f(); m.poly(60, 40, 74, 50, 60, 60);
                break;
            case AppIcons.REFRESH:
                m.s(6.5f);
                m.arc(30, 30, 70, 70, -55, 235);
                m.arc(30, 30, 70, 70, 125, 235);
                m.f();
                m.poly(66, 24, 76, 38, 60, 40);
                m.poly(34, 76, 24, 62, 40, 60);
                break;
            case AppIcons.WARNING:
                m.f(); m.path(p.poly(50, 27, 74, 70, 26, 70));
                m.holeLine(50, 44, 50, 58, 5.5f);
                m.hole(50, 64, 3f);
                break;
            case AppIcons.SPARKLE:
                m.f();
                m.path(p.star(46, 52, 22, 7f, 4, -90));
                m.path(p.star(68, 32, 9, 3f, 4, -90));
                break;
            case AppIcons.TARGET:
                m.s(5.5f); m.circ(50, 50, 21);
                m.circ(50, 50, 12.5f);
                m.f(); m.circ(50, 50, 5);
                break;
            case AppIcons.SHIRT:
                m.f();
                m.poly(40, 30, 28, 38, 34, 50, 38, 47, 38, 72, 62, 72,
                        62, 47, 66, 50, 72, 38, 60, 30, 55, 37, 45, 37);
                break;
            case AppIcons.PAW:
                m.f();
                m.oval(37, 52, 63, 72);
                m.circ(32, 45, 6); m.circ(44, 36, 6.5f);
                m.circ(57, 36, 6.5f); m.circ(68, 45, 6);
                break;
            case AppIcons.BUILDING:
                m.f(); m.rr(34, 26, 66, 74, 5);
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 2; c++) {
                        m.holeRr(41 + c * 11, 34 + r * 11,
                                47 + c * 11, 40 + r * 11, 2);
                    }
                }
                break;
            case AppIcons.BOX:
                m.f();
                m.poly(50, 27, 72, 39, 72, 63, 50, 74, 28, 63, 28, 39);
                m.holeLine(28, 39, 50, 50, 4f);
                m.holeLine(72, 39, 50, 50, 4f);
                m.holeLine(50, 50, 50, 74, 4f);
                break;
            case AppIcons.PHONE:
                m.s(5.5f); m.rr(37, 26, 63, 74, 9);
                m.s(4.5f); m.line(45, 33, 55, 33);
                m.f(); m.circ(50, 66, 3);
                break;
            case AppIcons.SLIDERS:
                m.s(5.5f);
                m.line(30, 38, 70, 38); m.line(30, 50, 70, 50);
                m.line(30, 62, 70, 62);
                m.f();
                m.circ(58, 38, 6); m.circ(40, 50, 6); m.circ(62, 62, 6);
                m.hole(58, 38, 2.4f); m.hole(40, 50, 2.4f);
                m.hole(62, 62, 2.4f);
                break;
            case AppIcons.CHART:
                m.f();
                m.rr(34, 52, 43, 70, 3); m.rr(46, 42, 55, 70, 3);
                m.rr(58, 32, 67, 70, 3);
                m.s(5f); m.path(p.poly(29, 29, 29, 71, 72, 71));
                break;
            case AppIcons.LAYERS:
                m.f();
                m.poly(50, 27, 72, 39, 50, 51, 28, 39);
                m.s(5.5f);
                m.path(p.poly(30, 51, 50, 62, 70, 51));
                m.path(p.poly(30, 61, 50, 72, 70, 61));
                break;
            case AppIcons.HEART:
                m.f(); m.path(heartPath());
                break;
            case AppIcons.LOCK:
                m.s(6.5f); m.arc(37, 26, 63, 54, 180, 180);
                m.f(); m.rr(31, 44, 69, 73, 8);
                m.hole(50, 56, 4.6f);
                m.holeLine(50, 58, 50, 66, 4.5f);
                break;
            case AppIcons.GEAR:
                m.f();
                for (int i = 0; i < 8; i++) {
                    int save = p.canvas.save();
                    p.canvas.rotate(i * 45f, 50, 50);
                    m.rr(45.5f, 25, 54.5f, 38, 3);
                    p.canvas.restoreToCount(save);
                }
                m.circ(50, 50, 16);
                m.hole(50, 50, 7);
                break;
            case AppIcons.BACK:
                // seta girando para a esquerda (retroceder uma
                // etapa por vez): arco macio + ponta p/ esquerda
                m.s(8f); m.arc(31, 27, 77, 73, -58, 238);
                m.f(); m.poly(19, 50, 41, 34, 41, 66);
                break;
            case AppIcons.UP:
                m.s(7.5f); m.line(50, 68, 50, 40);
                m.f(); m.poly(36, 44, 64, 44, 50, 28);
                break;
            case AppIcons.DOWN:
                m.s(7.5f); m.line(50, 32, 50, 60);
                m.f(); m.poly(36, 56, 64, 56, 50, 72);
                break;
            case AppIcons.SHARE:
                m.s(5f);
                m.line(42, 46, 60, 36); m.line(42, 55, 60, 64);
                m.f();
                m.circ(36, 50, 8); m.circ(65, 33, 8); m.circ(65, 67, 8);
                break;
            case AppIcons.FROG:
                m.f();
                m.circ(37, 38, 9); m.circ(63, 38, 9);
                m.oval(27, 40, 73, 72);
                m.hole(37, 38, 3.6f); m.hole(63, 38, 3.6f);
                m.holeArc(38, 48, 62, 68, 25, 130, 4.5f);
                break;
            case AppIcons.DUCK:
                m.f();
                m.oval(28, 48, 66, 72);
                m.circ(62, 40, 11);
                m.poly(70, 38, 82, 43, 70, 48);
                m.poly(30, 52, 20, 42, 36, 46);
                m.hole(65, 38, 2.8f);
                break;
            case AppIcons.ADULT:
                m.s(5.5f); m.circ(50, 50, 21);
                p.text("18", 50, 59, 24, colorWithAlpha(color, alpha));
                break;
            case AppIcons.FACE:
                m.s(5.5f); m.circ(50, 50, 21);
                m.f(); m.circ(42, 45, 3); m.circ(58, 45, 3);
                m.s(4.5f); m.arc(39, 48, 61, 66, 25, 130);
                break;
            case AppIcons.BODY:
                m.f(); m.circ(50, 34, 10);
                m.poly(36, 74, 40, 50, 60, 50, 64, 74);
                break;
            case AppIcons.HAND:
                m.f();
                m.rr(36, 44, 64, 74, 10);
                m.rr(35, 28, 42, 50, 3.5f); m.rr(44, 25, 51, 50, 3.5f);
                m.rr(53, 27, 60, 50, 3.5f); m.rr(61, 33, 67, 52, 3);
                m.poly(36, 56, 27, 48, 33, 42, 40, 50);
                break;
            case AppIcons.BONE:
                m.s(11f); m.line(40, 60, 60, 40);
                m.f();
                m.circ(34, 56, 8); m.circ(42, 66, 8);
                m.circ(58, 34, 8); m.circ(66, 44, 8);
                break;
            case AppIcons.WOMAN:
                m.f(); m.circ(50, 32, 9);
                m.poly(50, 43, 37, 68, 63, 68);
                m.s(6f); m.line(45, 68, 44, 76); m.line(55, 68, 56, 76);
                break;
            case AppIcons.MAN:
                m.f(); m.circ(50, 32, 9);
                m.rr(40, 43, 60, 60, 6);
                m.s(6.5f); m.line(45, 60, 44, 75); m.line(55, 60, 56, 75);
                break;
            case AppIcons.CALENDAR:
                m.f(); m.rr(28, 32, 72, 72, 8);
                m.s(6f); m.line(39, 26, 39, 38); m.line(61, 26, 61, 38);
                m.holeLine(28, 46, 72, 46, 4.5f);
                m.hole(40, 57, 3); m.hole(52, 57, 3); m.hole(40, 66, 3);
                break;
            case AppIcons.STOP:
                m.f(); m.path(octagon(50, 50, 23));
                m.holeLine(39, 50, 61, 50, 7f);
                break;
            case AppIcons.DOTS:
                m.f();
                m.circ(33, 50, 7); m.circ(50, 50, 7); m.circ(67, 50, 7);
                break;
            case AppIcons.EXPAND:
                m.s(6.5f);
                m.path(p.poly(42, 30, 30, 30, 30, 42));
                m.path(p.poly(58, 30, 70, 30, 70, 42));
                m.path(p.poly(42, 70, 30, 70, 30, 58));
                m.path(p.poly(58, 70, 70, 70, 70, 58));
                break;
            case AppIcons.NOTE:
                m.f();
                m.poly(35, 27, 58, 27, 67, 37, 67, 73, 35, 73);
                m.holeLine(42, 46, 60, 46, 4f);
                m.holeLine(42, 55, 60, 55, 4f);
                m.holeLine(42, 64, 54, 64, 4f);
                break;
            case AppIcons.COLOR_DOT:
                m.f(); m.circ(50, 50, 21);
                m.f(); m.poly(50, 29, 71, 50, 50, 71);
                m.f(); m.circ(50, 50, 6);
                break;
            case AppIcons.OPEN:
                m.f();
                m.poly(28, 46, 72, 46, 68, 72, 32, 72);
                m.poly(28, 46, 38, 32, 78, 32, 72, 46);
                m.holeLine(42, 58, 58, 58, 4.5f);
                break;
            case AppIcons.SORT:
                m.s(5.5f);
                m.line(30, 38, 56, 38); m.line(30, 50, 48, 50);
                m.line(30, 62, 40, 62);
                m.s(6f); m.line(64, 62, 64, 42);
                m.f(); m.poly(56, 46, 72, 46, 64, 33);
                break;
            case AppIcons.PAUSE:
                m.f();
                m.rr(36, 31, 46, 69, 4); m.rr(54, 31, 64, 69, 4);
                break;
            case AppIcons.ANIME:
                m.f();
                m.poly(30, 52, 34, 30, 44, 40, 50, 27, 57, 40, 67, 31,
                        70, 52, 64, 44, 50, 40, 36, 44);
                m.oval(35, 44, 65, 73);
                m.hole(43, 56, 3); m.hole(57, 56, 3);
                m.holeArc(44, 58, 56, 68, 25, 130, 3.6f);
                break;
            case AppIcons.PREV:
                m.f();
                m.rr(29, 33, 36, 67, 3);
                m.poly(68, 33, 42, 50, 68, 67);
                break;
            case AppIcons.NEXT:
                m.f();
                m.rr(64, 33, 71, 67, 3);
                m.poly(32, 33, 58, 50, 32, 67);
                break;
            case AppIcons.CHEVRON:
                m.s(8f); m.path(p.poly(40, 32, 60, 50, 40, 68));
                break;
            case AppIcons.THEME:
                m.f();
                m.poly(64, 25, 75, 36, 52, 59, 43, 50);
                m.poly(43, 50, 52, 59, 40, 72, 29, 74, 31, 62);
                m.path(p.star(33, 33, 8, 2.8f, 4, -90));
                break;
            case AppIcons.HOME: {
                // casinha caricata/macica: telhado curvo com as
                // pontas caindo, chamine com fumacinha, porta em
                // arco vazada, janela redonda e arbustinhos —
                // desenho artistico, nao geometria fria
                Path house = new Path();
                house.moveTo(50, 20);
                house.cubicTo(61, 27, 74, 37, 81, 48);
                house.cubicTo(76, 51, 71, 51, 67, 48);
                house.lineTo(67, 71);
                house.cubicTo(67, 76, 63, 78, 57, 78);
                house.lineTo(43, 78);
                house.cubicTo(37, 78, 33, 76, 33, 71);
                house.lineTo(33, 48);
                house.cubicTo(29, 51, 24, 51, 19, 48);
                house.cubicTo(26, 37, 39, 27, 50, 20);
                house.close();
                m.f(); m.path(house);
                m.rr(60, 24, 68, 38, 3);      // chamine
                m.circ(66, 19, 4.2f);          // fumaca
                m.circ(72, 13, 3.2f);
                m.circ(28, 76, 6);             // arbustos
                m.circ(73, 76, 6.5f);
                Path door = new Path();
                door.moveTo(44, 78); door.lineTo(44, 62);
                door.cubicTo(44, 55, 56, 55, 56, 62);
                door.lineTo(56, 78); door.close();
                if (m.mode == M.OUTLINE) {
                    p.strokeAlpha(color, alpha, 4.2f);
                    p.path(door);              // porta em contorno
                } else {
                    p.cut(); p.path(door);     // porta em arco
                }
                m.hole(50, 44, 4.2f);          // janela redonda
                break;
            }
            case AppIcons.ROTATE_PHONE:
                m.s(5.5f); m.rr(40, 33, 60, 67, 7);
                m.s(5f);
                m.arc(27, 24, 73, 76, -115, 105);
                m.arc(27, 24, 73, 76, 65, 105);
                m.f();
                m.poly(68, 22, 76, 34, 62, 35);
                m.poly(32, 78, 24, 66, 38, 65);
                break;
            default:
                m.f(); m.circ(50, 50, 16);
                m.hole(50, 50, 6);
                break;
        }
    }

    private static int colorWithAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static void rotRr(ArtisticGlyphs.Pen p, M m, float cx,
                              float cy, float w, float h, float angle) {
        int save = p.canvas.save();
        p.canvas.rotate(angle, cx, cy);
        m.rr(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, h / 2f);
        p.canvas.restoreToCount(save);
    }

    /** Ombros do perfil: arco fechado embaixo. */
    private static Path arcPath(float l, float b, float r, float top) {
        Path path = new Path();
        path.moveTo(l, b);
        path.cubicTo(l + 2, top + 6, 40, top, 50, top);
        path.cubicTo(60, top, r - 2, top + 6, r, b);
        path.close();
        return path;
    }

    private static Path cloudPath() {
        Path path = new Path();
        path.moveTo(33, 68);
        path.cubicTo(22, 68, 21, 54, 30, 50);
        path.cubicTo(32, 38, 45, 32, 53, 38);
        path.cubicTo(60, 31, 73, 37, 74, 48);
        path.cubicTo(82, 53, 79, 68, 68, 68);
        path.close();
        return path;
    }

    private static Path shieldPath() {
        Path path = new Path();
        path.moveTo(50, 27);
        path.cubicTo(58, 33, 66, 35, 72, 36);
        path.cubicTo(72, 54, 66, 67, 50, 75);
        path.cubicTo(34, 67, 28, 54, 28, 36);
        path.cubicTo(34, 35, 42, 33, 50, 27);
        path.close();
        return path;
    }

    private static Path eyePath() {
        Path path = new Path();
        path.moveTo(27, 50);
        path.cubicTo(38, 34, 62, 34, 73, 50);
        path.cubicTo(62, 66, 38, 66, 27, 50);
        path.close();
        return path;
    }

    private static Path pinPath() {
        Path path = new Path();
        path.moveTo(50, 75);
        path.cubicTo(38, 62, 31, 54, 31, 44);
        path.cubicTo(31, 33, 39, 26, 50, 26);
        path.cubicTo(61, 26, 69, 33, 69, 44);
        path.cubicTo(69, 54, 62, 62, 50, 75);
        path.close();
        return path;
    }

    private static Path heartPath() {
        Path path = new Path();
        path.moveTo(50, 72);
        path.cubicTo(32, 58, 27, 47, 27, 39);
        path.cubicTo(27, 30, 34, 26, 41, 28);
        path.cubicTo(46, 30, 49, 33, 50, 36);
        path.cubicTo(51, 33, 54, 30, 59, 28);
        path.cubicTo(66, 26, 73, 30, 73, 39);
        path.cubicTo(73, 47, 68, 58, 50, 72);
        path.close();
        return path;
    }

    private static Path octagon(float cx, float cy, float r) {
        Path path = new Path();
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5);
            float x = cx + (float) Math.cos(a) * r;
            float y = cy + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        return path;
    }
}
