package com.victor.victorcria;

/** Pinça do PDF: contínua nos dois sentidos, sem travar no limite
 *  nem corte seco do recorte ao voltar ao tamanho original. */
public class PinchZoomTest {
    private static void eq(float want, float got, String msg) {
        if (Math.abs(want - got) > 0.0001f) {
            throw new AssertionError(msg + ": esperado " + want + ", veio " + got);
        }
    }

    public static void main(String[] args) {
        // abrir dedos amplia, fechar reduz, na mesma proporção
        eq(1.5f, PinchZoom.factor(200f, 300f, 1f, 0.5f, 4f), "ampliar");
        eq(0.5f, PinchZoom.factor(300f, 150f, 2f, 0.5f, 4f), "reduzir");
        // limite inferior: para exatamente na escala base
        eq(0.5f, PinchZoom.factor(300f, 100f, 1f, 0.5f, 4f), "piso");
        // já no piso e fechando mais: nada se move...
        eq(1f, PinchZoom.factor(200f, 100f, 0.5f, 0.5f, 4f), "piso parado");
        // ...mas inverter o sentido responde na hora (sem gastar gesto)
        eq(1.2f, PinchZoom.factor(100f, 120f, 0.5f, 0.5f, 4f), "inverter do piso");
        // limite superior idem
        eq(2f, PinchZoom.factor(100f, 400f, 2f, 0.5f, 4f), "teto");
        eq(1f, PinchZoom.factor(200f, 300f, 4f, 0.5f, 4f), "teto parado");
        eq(0.8f, PinchZoom.factor(200f, 160f, 4f, 0.5f, 4f), "inverter do teto");
        // eventos degenerados não movem nada
        eq(1f, PinchZoom.factor(0f, 100f, 1f, 0.5f, 4f), "sem referência");
        eq(1f, PinchZoom.factor(100f, 0f, 1f, 0.5f, 4f), "span zero");
        eq(1f, PinchZoom.factor(100f, 100f, 0f, 0.5f, 4f), "escala zero");
        // fade do recorte: some suave, sem corte seco
        if (PinchZoom.detailAlpha(1f) != 0) throw new AssertionError("alpha 1x");
        if (PinchZoom.detailAlpha(1.35f) != 255) throw new AssertionError("alpha 1.35x");
        int mid = PinchZoom.detailAlpha(1.2f);
        if (mid <= 0 || mid >= 255) throw new AssertionError("alpha meio: " + mid);
        if (PinchZoom.detailAlpha(3f) != 255) throw new AssertionError("alpha 3x");
        System.out.println("PinchZoomTest ok");
    }
}
