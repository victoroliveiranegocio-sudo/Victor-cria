package com.victor.victorcria;

/** Ajustes do editor de fotos, nos mesmos nomes/escalas do
 *  Lightroom: exposição em EV (-5..5), demais -100..100,
 *  temperatura em Kelvin (0 = como fotografado), curva de tons
 *  por pontos (0..255) e HSL de 8 canais. É também o formato
 *  que um preset .xmp preenche ao ser aplicado. */
final class PhotoAdjust {
    float exposure;      // EV -5..5
    float contrast;      // -100..100
    float highlights;
    float shadows;
    float whites;
    float blacks;
    float temperature;   // Kelvin; 0 = neutro (sem ajuste)
    float tint;          // -150..150 no XMP; aqui -100..100
    float vibrance;
    float saturation;
    float texture;
    float clarity;
    float dehaze;
    float vignette;      // -100..100 (negativo escurece as bordas)
    float grain;         // 0..100

    // Curvas: pares {x,y} 0..255; null = reta (sem curva)
    float[][] curveRgb;
    float[][] curveRed;
    float[][] curveGreen;
    float[][] curveBlue;

    // HSL 8 canais: vermelho, laranja, amarelo, verde, água,
    // azul, roxo, magenta — [canal][0=matiz,1=saturação,2=luminância]
    final float[][] hsl = new float[8][3];

    // Divisão de tons: matiz 0..360, saturação 0..100
    float splitShadowHue, splitShadowSat;
    float splitHighlightHue, splitHighlightSat;
    float splitBalance;  // -100..100

    PhotoAdjust copy() {
        PhotoAdjust a = new PhotoAdjust();
        a.setFrom(this);
        return a;
    }

    void setFrom(PhotoAdjust o) {
        exposure = o.exposure; contrast = o.contrast;
        highlights = o.highlights; shadows = o.shadows;
        whites = o.whites; blacks = o.blacks;
        temperature = o.temperature; tint = o.tint;
        vibrance = o.vibrance; saturation = o.saturation;
        texture = o.texture; clarity = o.clarity;
        dehaze = o.dehaze; vignette = o.vignette; grain = o.grain;
        curveRgb = copyCurve(o.curveRgb);
        curveRed = copyCurve(o.curveRed);
        curveGreen = copyCurve(o.curveGreen);
        curveBlue = copyCurve(o.curveBlue);
        for (int i = 0; i < 8; i++) {
            System.arraycopy(o.hsl[i], 0, hsl[i], 0, 3);
        }
        splitShadowHue = o.splitShadowHue;
        splitShadowSat = o.splitShadowSat;
        splitHighlightHue = o.splitHighlightHue;
        splitHighlightSat = o.splitHighlightSat;
        splitBalance = o.splitBalance;
    }

    void reset() { setFrom(new PhotoAdjust()); }

    private static float[][] copyCurve(float[][] c) {
        if (c == null) return null;
        float[][] out = new float[c.length][2];
        for (int i = 0; i < c.length; i++) {
            out[i][0] = c[i][0]; out[i][1] = c[i][1];
        }
        return out;
    }
}
