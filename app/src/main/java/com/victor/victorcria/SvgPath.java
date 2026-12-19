package com.victor.victorcria;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser puro do atributo d de <path> SVG (subconjunto dos ícones
 * livres do catálogo: M L H V C S Q T A Z, absoluto e relativo).
 * Devolve operações normalizadas para o rasterizador desenhar:
 *   {0,x,y} mover · {1,x,y} linha · {2,x1,y1,x2,y2,x,y} cúbica ·
 *   {3,x1,y1,x,y} quadrática · {4,esq,topo,dir,baixo,início,varredura}
 *   arco (graus, p/ Path.arcTo) · {5} fechar.
 * Qualquer comando fora do subconjunto ou número quebrado = null
 * (ícone recusado, função cai para o desenho atual).
 */
final class SvgPath {
    private SvgPath() { }

    static List<float[]> parse(String d) {
        if (d == null || d.isEmpty() || d.length() > 32768) return null;
        List<float[]> ops = new ArrayList<>();
        Cursor c = new Cursor(d);
        float cx = 0, cy = 0, startX = 0, startY = 0;
        float lastCubicX = 0, lastCubicY = 0, lastQuadX = 0, lastQuadY = 0;
        char lastCmd = 0;
        try {
            while (true) {
                c.skipSep();
                if (c.atEnd()) break;
                char cmd;
                if (Character.isLetter(c.peek())) {
                    cmd = c.next();
                } else if (lastCmd == 'M') {
                    cmd = 'L';
                } else if (lastCmd == 'm') {
                    cmd = 'l';
                } else if (lastCmd != 0 && "LlHhVvCcSsQqTtAa".indexOf(lastCmd) >= 0) {
                    cmd = lastCmd;
                } else {
                    return null;
                }
                boolean rel = Character.isLowerCase(cmd);
                switch (Character.toUpperCase(cmd)) {
                    case 'M': {
                        float x = c.number(), y = c.number();
                        if (rel) { x += cx; y += cy; }
                        ops.add(new float[]{0, x, y});
                        cx = startX = x; cy = startY = y;
                        break;
                    }
                    case 'L': {
                        float x = c.number(), y = c.number();
                        if (rel) { x += cx; y += cy; }
                        ops.add(new float[]{1, x, y});
                        cx = x; cy = y;
                        break;
                    }
                    case 'H': {
                        float x = c.number();
                        if (rel) x += cx;
                        ops.add(new float[]{1, x, cy});
                        cx = x;
                        break;
                    }
                    case 'V': {
                        float y = c.number();
                        if (rel) y += cy;
                        ops.add(new float[]{1, cx, y});
                        cy = y;
                        break;
                    }
                    case 'C': {
                        float x1 = c.number(), y1 = c.number();
                        float x2 = c.number(), y2 = c.number();
                        float x = c.number(), y = c.number();
                        if (rel) {
                            x1 += cx; y1 += cy; x2 += cx; y2 += cy;
                            x += cx; y += cy;
                        }
                        ops.add(new float[]{2, x1, y1, x2, y2, x, y});
                        lastCubicX = x2; lastCubicY = y2;
                        cx = x; cy = y;
                        break;
                    }
                    case 'S': {
                        float x1 = (lastCmd == 'C' || lastCmd == 'c'
                                || lastCmd == 'S' || lastCmd == 's')
                                ? 2 * cx - lastCubicX : cx;
                        float y1 = (lastCmd == 'C' || lastCmd == 'c'
                                || lastCmd == 'S' || lastCmd == 's')
                                ? 2 * cy - lastCubicY : cy;
                        float x2 = c.number(), y2 = c.number();
                        float x = c.number(), y = c.number();
                        if (rel) { x2 += cx; y2 += cy; x += cx; y += cy; }
                        ops.add(new float[]{2, x1, y1, x2, y2, x, y});
                        lastCubicX = x2; lastCubicY = y2;
                        cx = x; cy = y;
                        break;
                    }
                    case 'Q': {
                        float x1 = c.number(), y1 = c.number();
                        float x = c.number(), y = c.number();
                        if (rel) { x1 += cx; y1 += cy; x += cx; y += cy; }
                        ops.add(new float[]{3, x1, y1, x, y});
                        lastQuadX = x1; lastQuadY = y1;
                        cx = x; cy = y;
                        break;
                    }
                    case 'T': {
                        float x1 = (lastCmd == 'Q' || lastCmd == 'q'
                                || lastCmd == 'T' || lastCmd == 't')
                                ? 2 * cx - lastQuadX : cx;
                        float y1 = (lastCmd == 'Q' || lastCmd == 'q'
                                || lastCmd == 'T' || lastCmd == 't')
                                ? 2 * cy - lastQuadY : cy;
                        float x = c.number(), y = c.number();
                        if (rel) { x += cx; y += cy; }
                        ops.add(new float[]{3, x1, y1, x, y});
                        lastQuadX = x1; lastQuadY = y1;
                        cx = x; cy = y;
                        break;
                    }
                    case 'A': {
                        float rx = Math.abs(c.number());
                        float ry = Math.abs(c.number());
                        float rot = c.number();
                        int large = c.flag();
                        int sweep = c.flag();
                        float x = c.number(), y = c.number();
                        if (rel) { x += cx; y += cy; }
                        if (rx == 0 || ry == 0 || (x == cx && y == cy)) {
                            ops.add(new float[]{1, x, y});
                        } else {
                            float[] arc = arcTo(cx, cy, rx, ry, rot,
                                    large, sweep, x, y);
                            if (arc == null) return null;
                            ops.add(arc);
                        }
                        cx = x; cy = y;
                        break;
                    }
                    case 'Z': {
                        ops.add(new float[]{5});
                        cx = startX; cy = startY;
                        break;
                    }
                    default:
                        return null;
                }
                lastCmd = cmd;
                if (ops.size() > 4096) return null;
            }
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            return null;
        }
        return ops.isEmpty() ? null : ops;
    }

    /** Arco elíptico (endpoint) -> oval + ângulos p/ Path.arcTo,
     *  pela conversão padrão da especificação SVG (F.6.5). */
    static float[] arcTo(float x1, float y1, float rx, float ry,
                         float rotDeg, int large, int sweep,
                         float x2, float y2) {
        double phi = Math.toRadians(rotDeg % 360);
        double cosPhi = Math.cos(phi), sinPhi = Math.sin(phi);
        double dx = (x1 - x2) / 2.0, dy = (y1 - y2) / 2.0;
        double x1p = cosPhi * dx + sinPhi * dy;
        double y1p = -sinPhi * dx + cosPhi * dy;
        double rxD = rx, ryD = ry;
        double lambda = (x1p * x1p) / (rxD * rxD) + (y1p * y1p) / (ryD * ryD);
        if (lambda > 1) {
            double s = Math.sqrt(lambda);
            rxD *= s; ryD *= s;
        }
        double num = rxD * rxD * ryD * ryD
                - rxD * rxD * y1p * y1p - ryD * ryD * x1p * x1p;
        double den = rxD * rxD * y1p * y1p + ryD * ryD * x1p * x1p;
        if (den == 0) return null;
        double co = Math.sqrt(Math.max(0, num / den));
        if ((large == 1) == (sweep == 1)) co = -co;
        double cxp = co * rxD * y1p / ryD;
        double cyp = -co * ryD * x1p / rxD;
        double centerX = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2.0;
        double centerY = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2.0;
        double ux = (x1p - cxp) / rxD, uy = (y1p - cyp) / ryD;
        double vx = (-x1p - cxp) / rxD, vy = (-y1p - cyp) / ryD;
        double start = Math.toDegrees(Math.atan2(uy, ux));
        double sweepAngle = Math.toDegrees(
                Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy));
        if (sweep == 0 && sweepAngle > 0) sweepAngle -= 360;
        if (sweep == 1 && sweepAngle < 0) sweepAngle += 360;
        // Path.arcTo não gira a oval: rotação fora de 0/90/180/270
        // (raro nos conjuntos do catálogo) aproxima pelos eixos
        boolean swapped = Math.abs(Math.abs(rotDeg % 180) - 90) < 1;
        double effRx = swapped ? ryD : rxD;
        double effRy = swapped ? rxD : ryD;
        return new float[]{4,
                (float) (centerX - effRx), (float) (centerY - effRy),
                (float) (centerX + effRx), (float) (centerY + effRy),
                (float) start, (float) sweepAngle};
    }

    private static final class Cursor {
        private final String s;
        private int i;

        Cursor(String s) { this.s = s; }

        boolean atEnd() { return i >= s.length(); }
        char peek() { return s.charAt(i); }
        char next() { return s.charAt(i++); }

        void skipSep() {
            while (i < s.length()) {
                char ch = s.charAt(i);
                if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r'
                        || ch == ',') i++;
                else break;
            }
        }

        float number() {
            skipSep();
            int start = i;
            if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
            boolean dot = false, digit = false;
            while (i < s.length()) {
                char ch = s.charAt(i);
                if (Character.isDigit(ch)) { digit = true; i++; }
                else if (ch == '.' && !dot) { dot = true; i++; }
                else break;
            }
            if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                int j = i + 1;
                if (j < s.length() && (s.charAt(j) == '+' || s.charAt(j) == '-')) j++;
                if (j < s.length() && Character.isDigit(s.charAt(j))) {
                    i = j;
                    while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
                }
            }
            if (!digit) throw new NumberFormatException("número esperado");
            return Float.parseFloat(s.substring(start, i));
        }

        int flag() {
            skipSep();
            if (i >= s.length()) throw new NumberFormatException("flag");
            char ch = s.charAt(i);
            if (ch != '0' && ch != '1') {
                throw new NumberFormatException("flag inválida");
            }
            i++;
            return ch - '0';
        }
    }
}
