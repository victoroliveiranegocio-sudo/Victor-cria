package com.victor.victorcria;

/** Linguagem única de movimento do app inteiro.
 *
 *  Velocidade 1x, padrao unico de todo o app (palavra final
 *  dele, substituindo o 1x): toda duracao-base
 *  de animação de interface passa por duration()/delay() aqui, então
 *  abertura, menu, troca de aba, diálogos, popups, visualizador,
 *  prancheta e mídia andam no mesmo ritmo e nenhum chamador
 *  inventa o seu. As curvas são as mesmas em todo caminho
 *  (MotionCurves espelha estes pontos de controle no Android) e a
 *  pose inicial de cada transição da loja é calculada aqui, num
 *  lugar só — ida e retorno usam a mesma tabela, sem tremulação,
 *  piscada nem corte seco.
 *
 *  Fora daqui, de propósito: física de gesto (inércia do PDF e da
 *  prancheta, pinça 1:1, rolagem nativa) e tempo de conteúdo
 *  (quadros do GIF do mascote) — isso acompanha o dedo/conteúdo,
 *  não é animação de interface. */
final class Motion {
    private Motion() { }

    static final float SPEED = 1.0f;

    /** Duração-base única da troca de tela (menu→aba, aba→menu e
     *  aba→aba): o mesmo relógio nos dois lados da transição,
     *  para nada trocar no meio do movimento nem piscar. */
    static final long TAB_BASE_MS = 560L;
    static final long TAB_SOFT_BASE_MS = 430L;
    /** Troca de imagem um pouco mais lenta que a de tela
     *  (pedido dele: mais suave e um pouco mais lenta, sem
     *  arrastar): 660ms a 1x, contra 560ms da troca de aba —
     *  bases longas e curvas suaves nas duas pontas, sem
     *  supetao, arrancada nem parada seca. Deslize curto que volta usa a
     *  base macia de imagem, ainda acima do retorno comum. */
    static final long IMAGE_BASE_MS = 660L;
    static final long IMAGE_SOFT_BASE_MS = 520L;

    /** Duração efetiva de uma animação cuja base é baseMs. */
    static long duration(long baseMs) {
        if (baseMs <= 0L) return 0L;
        return Math.max(1L, Math.round(baseMs * SPEED));
    }

    /** Atraso efetivo (stagger/espera sincronizada com a animação). */
    static long delay(long baseMs) {
        return duration(baseMs);
    }

    // curvas: entrada desacelera macio (sem arrancada), saída
    // acelera, troca é padrão
    // suave, assentamento passa um pouquinho e volta
    static final int CURVE_OUT = 0;
    static final int CURVE_IN = 1;
    static final int CURVE_STANDARD = 2;
    static final int CURVE_OVERSHOOT = 3;
    static final int CURVE_LINEAR = 4;

    /** Pontos de controle cubic-bezier de cada curva (x1,y1,x2,y2);
     *  MotionCurves usa exatamente estes valores. */
    static float[] controlPoints(int curve) {
        switch (curve) {
            case CURVE_IN: return new float[]{0.42f, 0.0f, 0.85f, 0.65f};
            case CURVE_STANDARD: return new float[]{0.42f, 0.0f, 0.18f, 1.0f};
            case CURVE_LINEAR: return new float[]{0.0f, 0.0f, 1.0f, 1.0f};
            case CURVE_OVERSHOOT:
            case CURVE_OUT:
            default: return new float[]{0.25f, 0.10f, 0.25f, 1.0f};
        }
    }

    /** Progresso suavizado em t (0..1): monotônico nas curvas
     *  comuns, sem salto nas pontas; overshoot passa de 1 no meio
     *  e assenta exatamente em 1. */
    static float ease(int curve, float t) {
        float x = Math.max(0f, Math.min(1f, t));
        if (x == 0f || x == 1f) return x;
        if (curve == CURVE_OVERSHOOT) {
            float u = x - 1f;
            float tension = 0.7f;
            return 1f + u * u * ((tension + 1f) * u + tension);
        }
        float[] c = controlPoints(curve);
        return cubicBezierY(c[0], c[1], c[2], c[3], x);
    }

    private static float cubicBezierY(float x1, float y1,
                                      float x2, float y2, float x) {
        float u = x;
        for (int i = 0; i < 8; i++) {
            float err = bezier(u, x1, x2) - x;
            if (Math.abs(err) < 0.0001f) break;
            float slope = bezierSlope(u, x1, x2);
            if (Math.abs(slope) < 0.0001f) break;
            u -= err / slope;
            u = Math.max(0f, Math.min(1f, u));
        }
        return bezier(u, y1, y2);
    }

    private static float bezier(float u, float a, float b) {
        float v = 1f - u;
        return 3f * v * v * u * a + 3f * v * u * u * b + u * u * u;
    }

    private static float bezierSlope(float u, float a, float b) {
        float v = 1f - u;
        return 3f * v * v * a + 6f * v * u * (b - a)
                + 3f * u * u * (1f - b);
    }

    // pose inicial da transição de telas: índices do vetor
    static final int POSE_ALPHA = 0;
    static final int POSE_TX_DP = 1;
    static final int POSE_TY_DP = 2;
    static final int POSE_SCALE = 3;
    static final int POSE_ROT_Y = 4;
    static final int POSE_DURATION_BASE = 5;
    static final int POSE_CURVE = 6;

    /** Pose de onde a tela nova nasce e assenta até o repouso.
     *  transition usa os valores de Appearance.TRANS_* (0..12);
     *  direction -1/0/1 (retorno/neutro/ida); soft = retorno suave
     *  (mesma tela voltando, gesto menor); heavy = site/PDF, que
     *  nunca recebe alpha/escala/rotação (tremulava e mexia na
     *  página congelada) — pose identidade, sem animação. */
    static float[] pose(int transition, int direction,
                        boolean soft, boolean heavy) {
        float[] p = {1f, 0f, 0f, 1f, 0f, 0f, CURVE_OUT};
        if (heavy || transition == 4) return p; // TRANS_NONE
        int dir = direction < 0 ? -1 : direction > 0 ? 1 : 0;
        p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
        switch (transition) {
            case 1: // fade
                p[POSE_ALPHA] = soft ? 0.82f : 0.62f;
                break;
            case 2: // deslize
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 18f : 28f);
                p[POSE_ALPHA] = soft ? 0.98f : 0.96f;
                break;
            case 3: // zoom
                p[POSE_ALPHA] = soft ? 0.9f : 0.8f;
                p[POSE_SCALE] = soft ? 0.995f : 0.99f;
                break;
            case 5: // subir suave
                p[POSE_ALPHA] = soft ? 0.85f : 0.7f;
                p[POSE_TY_DP] = soft ? 10f : 22f;
                break;
            case 6: // deslize vertical
                p[POSE_TY_DP] = dir == 0 ? (soft ? 18f : 30f)
                        : dir * (soft ? 18f : 30f);
                p[POSE_ALPHA] = soft ? 0.9f : 0.82f;
                break;
            case 7: // expandir do centro
                p[POSE_ALPHA] = soft ? 0.88f : 0.75f;
                p[POSE_SCALE] = soft ? 0.985f : 0.96f;
                break;
            case 8: // esmaecer cruzado
                p[POSE_ALPHA] = soft ? 0.75f : 0.5f;
                p[POSE_TX_DP] = dir * 8f;
                break;
            case 9: // deslize diagonal
                p[POSE_ALPHA] = soft ? 0.88f : 0.78f;
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir) * (soft ? 12f : 20f);
                p[POSE_TY_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 8f : 16f);
                p[POSE_SCALE] = 0.995f;
                break;
            case 10: // virar página (rotação Y curta, sem espelhar)
                p[POSE_ALPHA] = soft ? 0.9f : 0.82f;
                p[POSE_TX_DP] = dir * 10f;
                p[POSE_ROT_Y] = (dir == 0 ? -1 : -dir) * (soft ? 4f : 7f);
                p[POSE_SCALE] = 0.99f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                p[POSE_CURVE] = CURVE_STANDARD;
                break;
            case 11: // assentar suave (overshoot curto)
                p[POSE_ALPHA] = soft ? 0.92f : 0.85f;
                p[POSE_TY_DP] = soft ? 10f : 18f;
                p[POSE_SCALE] = soft ? 0.992f : 0.985f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                p[POSE_CURVE] = CURVE_OVERSHOOT;
                break;
            case 12: // íris (expande de um ponto calmo)
                p[POSE_ALPHA] = soft ? 0.75f : 0.55f;
                p[POSE_SCALE] = soft ? 0.96f : 0.92f;
                p[POSE_DURATION_BASE] = soft ? TAB_SOFT_BASE_MS : TAB_BASE_MS;
                break;
            default: // 0 atual: deslize curto + fade leve, tambem
                // no retorno suave (antes nascia identidade e o
                // caminho de volta nao animava nada)
                p[POSE_ALPHA] = soft ? 0.96f : 0.94f;
                p[POSE_TX_DP] = (dir == 0 ? 1 : dir)
                        * (soft ? 8f : 12f);
                break;
        }
        if (p[POSE_ALPHA] == 1f && p[POSE_TX_DP] == 0f
                && p[POSE_TY_DP] == 0f && p[POSE_SCALE] == 1f
                && p[POSE_ROT_Y] == 0f) {
            p[POSE_DURATION_BASE] = 0f;
        }
        return p;
    }

    /** Estilo do deslize entre imagens no visualizador, na mesma
     *  transição escolhida na loja: devolve {alpha, escala, tyDp}
     *  para o progresso p (0 repouso .. 1 fora) da imagem que SAI.
     *  Toda transição (exceto Sem animação) muda alguma coisa:
     *  antes Atual/Deslize saíam sem estilo nenhum. */
    static float[] swipeStyle(int transition, float p) {
        return swipeStyleInto(transition, p, new float[3]);
    }

    /** Mesmo estilo sem alocar: o deslize chama isto a cada
     *  evento do dedo/quadro e array novo por quadro virava
     *  coleta de lixo no meio do gesto. */
    static float[] swipeStyleInto(int transition, float p, float[] out) {
        float q = Math.max(0f, Math.min(1f, p));
        float alpha;
        float scale = 1f;
        float ty = 0f;
        switch (transition) {
            case 1: alpha = 1f - 0.85f * q; break;
            case 3:
            case 7: alpha = 1f - 0.45f * q; scale = 1f - 0.10f * q; break;
            case 5: alpha = 1f - 0.35f * q; ty = -14f * q; break;
            case 6: alpha = 1f - 0.35f * q; ty = -26f * q; break;
            case 8: alpha = 1f - 0.9f * q; break;
            case 9:
                alpha = 1f - 0.5f * q; scale = 1f - 0.03f * q;
                ty = 18f * q; break;
            case 10: alpha = 1f - 0.45f * q; scale = 1f - 0.06f * q; break;
            case 11:
                alpha = 1f - 0.3f * q; scale = 1f - 0.02f * q;
                ty = -8f * q; break;
            case 12: alpha = 1f - 0.9f * q; scale = 1f - 0.16f * q; break;
            case 4: alpha = 1f; break; // sem animação: direto
            case 2: alpha = 1f - 0.12f * q; break;
            default:
                alpha = 1f - 0.25f * q; scale = 1f - 0.01f * q; break;
        }
        out[0] = alpha; out[1] = scale; out[2] = ty;
        return out;
    }

    /** Estilo da imagem que ENTRA no deslize, na mesma transição
     *  escolhida: devolve {alpha, escala, tyDp, fração de largura
     *  do deslocamento horizontal restante, rotação Y} para o
     *  progresso p (0 fora .. 1 assentada). Antes a prévia sempre
     *  deslizava a largura inteira, fosse qual fosse a transição
     *  (Fade/Zoom/Íris não se aplicavam à passagem de imagem).
     *  Em p=1 é identidade exata: a prévia vira a imagem sem
     *  piscada nem salto. */
    static float[] incomingSwipeStyle(int transition, float p,
                                      int direction) {
        return incomingSwipeStyleInto(transition, p, direction,
                new float[5]);
    }

    /** Mesmo estilo de entrada sem alocar por quadro. */
    static float[] incomingSwipeStyleInto(int transition, float p,
                                          int direction, float[] out) {
        float q = Math.max(0f, Math.min(1f, p));
        float left = 1f - q;
        int dir = direction < 0 ? -1 : 1;
        float alpha;
        float scale = 1f;
        float ty = 0f;
        float fraction = 0f;
        float rotation = 0f;
        switch (transition) {
            case 1: alpha = q; fraction = 0.06f; break;
            case 2: alpha = 1f; fraction = 1f; break;
            case 3:
                alpha = 0.35f + 0.65f * q;
                scale = 0.94f + 0.06f * q; break;
            case 5:
                alpha = 0.4f + 0.6f * q; ty = 28f * left; break;
            case 6:
                alpha = 0.6f + 0.4f * q; ty = dir * 60f * left; break;
            case 7:
                alpha = 0.35f + 0.65f * q;
                scale = 0.92f + 0.08f * q; break;
            case 8:
                alpha = q; scale = 0.99f + 0.01f * q;
                fraction = 0.12f; break;
            case 9:
                alpha = 0.45f + 0.55f * q;
                scale = 0.985f + 0.015f * q;
                ty = dir * 18f * left; fraction = 0.55f; break;
            case 10:
                alpha = 0.45f + 0.55f * q;
                scale = 0.96f + 0.04f * q; fraction = 0.35f;
                rotation = -dir * 7f * left; break;
            case 11:
                alpha = 0.5f + 0.5f * q;
                scale = 0.97f + 0.03f * q; ty = 14f * left;
                fraction = 0.25f; break;
            case 12:
                alpha = 0.25f + 0.75f * q;
                scale = 0.88f + 0.12f * q; break;
            case 4: alpha = 1f; fraction = 1f; break;
            default:
                alpha = 0.75f + 0.25f * q;
                scale = 0.995f + 0.005f * q; fraction = 0.7f; break;
        }
        out[0] = alpha; out[1] = scale; out[2] = ty;
        out[3] = fraction; out[4] = rotation;
        return out;
    }
}
