package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.function.Consumer;

/**
 * Identidades visuais unicas do app (transplante do sistema
 * estetico do DRAWING V 1.83, aprovado pelo Victor em
 * 2026-12-27): caminho unico de cor — a imagem de fundo manda
 * e o color grading geral nasce dela.
 *
 * - CLARO: imagem rosa/azul pastel dele
 *   (assets/fundo-claro.jpg.b64) como fundo predominante
 *   embutido; textos PRETOS, icones pretos.
 * - ESCURO: imagem roxo profundo dele
 *   (assets/fundo-escuro.jpg.b64) como fundo predominante;
 *   textos BRANCOS, icones brancos.
 *
 * Com foto de fundo propria, ela predomina e o grading nasce
 * dela (UiPalette.photoPalette); remover a foto volta ao
 * fundo da identidade do modo, e trocar claro/escuro nao
 * perde a foto. Nenhuma outra fonte de cor de tema existe:
 * bases antigas, gradientes, neon e tile sairam do caminho.
 * As paletas abaixo sao amostradas das imagens dele e
 * aprofundadas so o bastante p/ contraste de botao/acento
 * (preto sobre a mancha azul mais forte e branco sobre o
 * brilho roxo central passam de 8:1 — UiPaletteTest trava).
 */
final class ThemeIdentity {
    private ThemeIdentity() { }

    static final String ASSET_LIGHT = "fundo-claro.jpg.b64";
    static final String ASSET_DARK = "fundo-escuro.jpg.b64";

    // bases amostradas das imagens dele
    static final int BG_LIGHT = UiPalette.BG_LIGHT;
    static final int BG_DARK = UiPalette.BG_DARK;
    static final int TEXT_LIGHT = UiPalette.TEXT_LIGHT;
    static final int TEXT_DARK = UiPalette.TEXT_DARK;
    static final int SUB_LIGHT = UiPalette.SUB_LIGHT;
    static final int SUB_DARK = UiPalette.SUB_DARK;
    static final int CARD_LIGHT = 0xCCFFFBFF;
    static final int CARD_DARK = 0xCC1D0A38;
    static final int GLASS_LIGHT = 0xB3FDF4FF;
    static final int GLASS_DARK = 0xB31D0A38;
    // superficies opacas da mesma familia (cartao sobre o fundo)
    static final int SURFACE_LIGHT = UiPalette.SURFACE_LIGHT;
    static final int SURFACE_ALT_LIGHT = UiPalette.SURFACE_ALT_LIGHT;
    static final int SURFACE_DARK = UiPalette.SURFACE_DARK;
    static final int SURFACE_ALT_DARK = UiPalette.SURFACE_ALT_DARK;
    // (claro); violeta, magenta-violeta e azul-violeta do
    // brilho central (escuro)
    static final int[] PALETTE_LIGHT = UiPalette.PALETTE_LIGHT;
    static final int[] PALETTE_DARK = UiPalette.PALETTE_DARK;

    static int bg(boolean dark) {
        return dark ? BG_DARK : BG_LIGHT;
    }

    static int text(boolean dark) {
        return dark ? TEXT_DARK : TEXT_LIGHT;
    }

    static int sub(boolean dark) {
        return dark ? SUB_DARK : SUB_LIGHT;
    }

    static int[] palette(boolean dark) {
        return (dark ? PALETTE_DARK : PALETTE_LIGHT).clone();
    }

    static String asset(boolean dark) {
        return dark ? ASSET_DARK : ASSET_LIGHT;
    }

    private static Bitmap cachedLight;
    private static Bitmap cachedDark;

    /** Pressao de memoria: solta os fundos embutidos. */
    static void trimCache() {
        cachedLight = null;
        cachedDark = null;
    }

    static Bitmap cachedBackground(boolean dark) {
        Bitmap b = dark ? cachedDark : cachedLight;
        return b != null && !b.isRecycled() ? b : null;
    }

    /** Fundo da identidade decodificado fora da UI (cache por
     *  modo); devolve ja se estiver em memoria, senao chama de
     *  volta na thread de quem chamou o decode via ioPool do
     *  host — aqui so o decode sincrono p/ rodar fora da UI. */
    static Bitmap decodeBackground(Context c, boolean dark) {
        Bitmap hit = cachedBackground(dark);
        if (hit != null) return hit;
        Bitmap b = null;
        // imagens viajam em base64 (push so aceita texto, mesmo
        // caminho dos icones cartoon); decode fora da UI
        try (InputStream in = c.getApplicationContext()
                .getAssets().open(asset(dark))) {
            ByteArrayOutputStream txt = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) txt.write(buf, 0, n);
            byte[] jpg = android.util.Base64.decode(
                    txt.toByteArray(), android.util.Base64.DEFAULT);
            b = BitmapFactory.decodeByteArray(jpg, 0, jpg.length);
        } catch (Exception ignored) { }
        if (b != null) {
            if (dark) cachedDark = b; else cachedLight = b;
        }
        return b;
    }

    /** Carrega o fundo do modo sem travar a UI: cache responde
     *  na hora; senao decodifica no executor dado e chama de
     *  volta (quem chama volta p/ UI). */
    static void loadBackground(Context c, boolean dark,
            java.util.concurrent.Executor io,
            Consumer<Bitmap> cb) {
        Bitmap hit = cachedBackground(dark);
        if (hit != null) {
            cb.accept(hit);
            return;
        }
        final Context app = c.getApplicationContext();
        io.execute(() -> cb.accept(decodeBackground(app, dark)));
    }
}
