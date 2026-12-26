package com.victor.victorcria;

/** Fundos extras instalados do tema claro (pedido do Victor
 *  2026-12-26): duas imagens pastel embutidas no APK (base64
 *  em assets/tema-claro, mesmo caminho dos pacotes de
 *  ícones) para escolher como imagem de fundo do tema claro,
 *  com intensidade de blur ajustável nas configurações do
 *  tema (barra de desfoque da loja). Aplicar mantém o tema
 *  claro mandando nas cores; a imagem é o fundo sob o vidro. */
final class LightBackgrounds {
    private LightBackgrounds() { }

    static final String[] NAMES = {
            "Barras pastel suaves", "Faixas pastel"};
    static final String[] ASSETS = {
            "tema-claro/fundo-claro-01.b64",
            "tema-claro/fundo-claro-02.b64"};

    static int count() { return NAMES.length; }

    static int clampIndex(int index) {
        return Math.max(0, Math.min(NAMES.length - 1, index));
    }

    /** Decodifica o fundo embutido (JPEG em base64). */
    static byte[] decode(MainActivity host, int index) {
        try (java.io.InputStream in = host.getAssets().open(
                ASSETS[clampIndex(index)])) {
            java.io.ByteArrayOutputStream text =
                    new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) text.write(buf, 0, r);
            return android.util.Base64.decode(
                    text.toString("UTF-8"),
                    android.util.Base64.DEFAULT);
        } catch (Exception e) {
            return null;
        }
    }

    /** Prévia pequena do fundo p/ o cartão da loja. */
    static android.graphics.Bitmap preview(
            MainActivity host, int index) {
        byte[] bytes = decode(host, index);
        if (bytes == null) return null;
        android.graphics.BitmapFactory.Options opts =
                new android.graphics.BitmapFactory.Options();
        opts.inSampleSize = 4;
        return android.graphics.BitmapFactory.decodeByteArray(
                bytes, 0, bytes.length, opts);
    }

    /** Aplica o fundo extra no tema claro: grava pelo mesmo
     *  caminho da foto de tema (pendente validada -> arquivo),
     *  tema claro vira a fonte ativa e o blur salvo vale. */
    static void apply(MainActivity host, int index,
                      Runnable after) {
        final int chosen = clampIndex(index);
        host.ioPool.execute(() -> {
            boolean ok = false;
            try {
                byte[] bytes = decode(host, chosen);
                if (bytes != null) {
                    java.io.File tmp = new java.io.File(
                            host.getFilesDir(), "tema-claro-"
                                    + System.nanoTime() + ".tmp");
                    try (java.io.FileOutputStream out =
                                 new java.io.FileOutputStream(tmp)) {
                        out.write(bytes);
                    }
                    ok = ThemePhotoFiles.install(host, tmp)
                            && host.installPendingThemePhoto();
                    tmp.delete();
                }
            } catch (Exception ignored) { }
            final boolean done = ok;
            host.runOnUiThread(() -> {
                if (!done) {
                    host.toast("Não consegui aplicar esse fundo.");
                    return;
                }
                InstalledAiBackgrounds.setAppliedId(host, "");
                host.getSharedPreferences("victorcria",
                        android.content.Context.MODE_PRIVATE).edit()
                        .putBoolean("theme_photo", true)
                        .putInt("theme_photo_blur",
                                Appearance.backdropBlurLevel)
                        .apply();
                Appearance.setBaseUi(host,
                        UiPalette.UI_BRANCO_FRIO);
                host.themePhotoStamp = -1L;
                host.themePhotoLoadFailed = false;
                host.applySavedTheme();
                ThemePhotoController
                        .applyThemePhotoBackground(host);
                host.refreshFloatingThemeSurfaces();
                host.toast("Fundo do tema claro aplicado: "
                        + NAMES[chosen]);
                host.render();
                if (after != null) after.run();
            });
        });
    }
}
