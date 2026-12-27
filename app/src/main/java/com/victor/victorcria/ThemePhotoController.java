package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.Intent;
import android.provider.MediaStore;
import android.widget.ImageView;

/** Foto de tema: escolher (celular/pasta), aplicar cores derivadas,
 *  remover e mostrar o fundo com borrão. Extraído da MainActivity
 *  sem mudar comportamento; estado themePhoto* continua na Activity. */
final class ThemePhotoController {
    private ThemePhotoController() { }

    static void pickThemePhotoFromPhone(MainActivity host) {
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.addFlags(1);
        try {
            host.startActivityForResult(intent, host.REQ_PICK_THEME_PHOTO);
        } catch (Exception unused) {
            Intent intent2 = new Intent("android.intent.action.OPEN_DOCUMENT");
            intent2.addCategory("android.intent.category.OPENABLE");
            intent2.setType("image/*");
            try { host.startActivityForResult(intent2, host.REQ_PICK_THEME_PHOTO); }
            catch (Exception unused2) { host.toast("Nenhum seletor de imagens encontrado no celular."); }
        }
    }

    static void askFolderForThemePhoto(MainActivity host) {
        if (host.store.topics.isEmpty()) {
            host.toast("Nenhuma pasta ainda.");
            host.showPhotoTheme();
            return;
        }
        String[] names = new String[host.store.topics.size()];
        for (int i = 0; i < names.length; i++) {
            Store.Topic tp = host.store.topics.get(i);
            names[i] = tp.name + " (" + tp.images.size() + ")";
        }
        host.themedDialog().setTitle("🗂️ Qual pasta?")
            .setItems(names, (d, which) -> askImageForThemePhoto(host, host.store.topics.get(which)))
            .setNegativeButton("✕ Fechar", (d, w) -> host.showPhotoTheme()).show();
    }

    static void askImageForThemePhoto(MainActivity host, Store.Topic topic) {
        if (topic.images.isEmpty()) {
            host.toast("Essa pasta está vazia.");
            host.showPhotoTheme();
            return;
        }
        android.widget.GridView grid = new ElasticGridView(host);
        grid.setNumColumns(3);
        grid.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        grid.setHorizontalSpacing(host.dp(6));
        grid.setVerticalSpacing(host.dp(6));
        grid.setAdapter(new android.widget.BaseAdapter() {
            @Override public int getCount() { return topic.images.size(); }
            @Override public Object getItem(int i) {
                return i >= 0 && topic.images != null && i < topic.images.size()
                        ? topic.images.get(i) : null;
            }
            @Override public long getItemId(int i) { return i; }
            @Override public android.view.View getView(int i, android.view.View cv, android.view.ViewGroup parent) {
                ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(host);
                iv.setLayoutParams(new android.widget.GridView.LayoutParams(-1, host.dp(96)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                host.loadThumbInto(iv, i >= 0 && topic.images != null && i < topic.images.size()
                        ? topic.images.get(i) : null);
                return iv;
            }
        });
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < 0 || topic.images == null || pos >= topic.images.size()
                    || topic.images.get(pos) == null) return;
            if (holder[0] != null) holder[0].dismiss();
            final java.io.File src = host.store.imageFile(topic.images.get(pos));
            host.ioPool.execute(() -> {
                boolean ok = host.copyThemePhotoFromFile(src);
                host.runOnUiThread(() -> {
                    if (ok) host.showPhotoTheme();
                    else host.toast("Não consegui usar essa foto como tema.");
                });
            });
        });
        holder[0] = host.themedDialog().setTitle("🖼️ Escolha a foto do tema").setView(grid)
            .setNegativeButton("✕ Fechar", (d, w) -> host.showPhotoTheme()).show();
    }

    static void applyPhotoTheme(MainActivity host, final int blur) {
        if (!host.hasPendingThemePhoto() && !host.store.hasThemePhoto()) {
            host.toast("Escolha uma foto primeiro.");
            host.showPhotoTheme();
            return;
        }
        host.ioPool.execute(() -> {
            android.graphics.Bitmap small =
                    ImageUtil.decodeSampled(host.themePhotoSourceFile(), 320);
            final int[] colors = small != null ? ColorUtil.deriveThemeColors(small) : null;
            if (small != null) {
                try { small.recycle(); } catch (Exception ignored) { }
            }
            // cores lidas: a pendente vira a foto do tema de verdade
            boolean moved = colors != null && host.installPendingThemePhoto();
            final int[] finalColors = moved ? colors : null;
            host.runOnUiThread(() -> {
                if (finalColors == null) {
                    host.toast("Não consegui ler as cores dessa foto.");
                    return;
                }
                final int[] colors2 = finalColors;
                host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
                    .putString("theme_bg", String.format("#%06X", colors2[0] & 0xFFFFFF))
                    .putString("theme_surface", String.format("#%06X", colors2[1] & 0xFFFFFF))
                    .putString("theme_accent", String.format("#%06X", colors2[2] & 0xFFFFFF))
                    .putBoolean("theme_photo", true)
                    .putInt("theme_photo_blur", Math.max(0, Math.min(100, blur)))
                    .apply();
                host.themePhotoStamp = -1L;
                host.themePhotoLoadFailed = false;
                InstalledAiBackgrounds.setAppliedId(host, "");
                // mesma barra de desfoque do Fundo da loja: um nível só
                Appearance.setBackdropBlurLevel(blur);
                Appearance.setImageTheme(host);
                host.applySavedTheme();
                applyThemePhotoBackground(host);
                host.refreshFloatingThemeSurfaces();
                host.toast(blur <= 0 ? "Tema por foto aplicado, nítido 🖼️"
                        : "Tema por foto aplicado, borrão " + blur + "% 🖼️");
                host.render();
            });
        });
    }

    // ---- imagem de fundo da galeria (Fundo da loja) -----------------
    // Mesmo arquivo/preferências do tema por foto, sem duplicar.
    // Ativar qualquer fundo (galeria/IA/salvo/pastas) escolhe
    // o tema de imagem: as cores derivadas dela
    // (deriveThemeColors) ambientam o app inteiro.

    /** Garante cores derivadas salvas p/ a UI Imagem de fundo:
     *  sem elas (fundo antigo só-imagem), deriva da imagem
     *  salva e reaplica. Sem imagem, não faz nada (a UI cai
     *  no Estilo A e a loja orienta escolher). */
    static void ensureDerivedColors(MainActivity host, Runnable after) {
        android.content.SharedPreferences prefs =
                host.getSharedPreferences("victorcria",
                        android.content.Context.MODE_PRIVATE);
        if (!prefs.getBoolean("theme_photo", false)
                || !host.store.hasThemePhoto()) return;
        if (prefs.getString("theme_bg", null) != null
                && prefs.getString("theme_surface", null) != null
                && prefs.getString("theme_accent", null) != null) return;
        deriveAndSaveColors(host, after);
    }

    static void deriveAndSaveColors(MainActivity host,
                                            Runnable after) {
        host.ioPool.execute(() -> {
            android.graphics.Bitmap small = ImageUtil.decodeSampled(
                    host.store.themePhotoFile(), 320);
            final int[] colors = small != null
                    ? ColorUtil.deriveThemeColors(small) : null;
            if (small != null) {
                try { small.recycle(); } catch (Exception ignored) { }
            }
            if (colors == null) return;
            host.runOnUiThread(() -> {
                host.getSharedPreferences("victorcria",
                        android.content.Context.MODE_PRIVATE).edit()
                    .putString("theme_bg",
                            String.format("#%06X", colors[0] & 0xFFFFFF))
                    .putString("theme_surface",
                            String.format("#%06X", colors[1] & 0xFFFFFF))
                    .putString("theme_accent",
                            String.format("#%06X", colors[2] & 0xFFFFFF))
                    .apply();
                if (host.themePhotoActive) {
                    host.applySavedTheme();
                    host.refreshFloatingThemeSurfaces();
                    host.render();
                }
                if (after != null) after.run();
            });
        });
    }

    static void pickBackgroundImage(MainActivity host) {
        host.pickBackgroundOnly = true;
        pickThemePhotoFromPhone(host);
    }

    /** Foto recém-escolhida na galeria vira o fundo, mantendo o tema. */
    static void applyBackgroundImage(MainActivity host) {
        if (!host.installPendingThemePhoto()) {
            // appliedId só muda após sucesso: fundo antigo continua
            host.toast("Não consegui usar essa imagem como fundo.");
            ThemeStore.show(host);
            return;
        }
        activateBackgroundImage(host, "");
        host.toast("Imagem de fundo aplicada 🖼️");
        ThemeStore.show(host);
    }

    /** Fundo da pasta GERAÇÃO POR IA: mesmo arquivo e mesma barra
     *  de desfoque do fundo da galeria (galeria continua igual). */
    static void applyAiBackground(MainActivity host,
                                  InstalledAiBackgrounds.Item item) {
        host.ioPool.execute(() -> {
            boolean ok = false;
            try {
                java.io.File src = InstalledAiBackgrounds.fileFor(host, item);
                ok = host.copyThemePhotoFromFile(src)
                        && host.installPendingThemePhoto();
            } catch (Exception ignored) { }
            final boolean done = ok;
            host.runOnUiThread(() -> {
                if (!done) {
                    host.toast("Não consegui aplicar esse fundo.");
                    ThemeStore.show(host);
                    return;
                }
                activateBackgroundImage(host, item.id);
                host.toast("Fundo aplicado: " + item.name + " ✨");
                ThemeStore.show(host);
            });
        });
    }

    /** Reusa a imagem já salva (arquivo preservado ao trocar p/ estampa). */
    static void useSavedBackgroundImage(MainActivity host) {
        if (!host.store.hasThemePhoto()) {
            pickBackgroundImage(host);
            return;
        }
        activateBackgroundImage(host, "");
        host.toast("Imagem de fundo aplicada 🖼️");
    }

    /** Centraliza appliedId: só após sucesso, fundo IA guarda o id
     *  dele; galeria/salvo/foto limpam. Deriva as cores da nova
     *  imagem p/ a UI Imagem de fundo usar de verdade. */
    private static void activateBackgroundImage(MainActivity host,
                                                String appliedId) {
        // qualquer caminho de imagem (galeria, pasta GERAÇÃO
        // POR IA, pré-instalada, internet/pastas do app)
        // alimenta o tema de imagem: ele vira a escolha ativa
        Appearance.setImageTheme(host);
        InstalledAiBackgrounds.setAppliedId(host, appliedId);
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
            .putBoolean("theme_photo", true)
            .putInt("theme_photo_blur", Appearance.backdropBlurLevel)
            .apply();
        host.themePhotoStamp = -1L;
        host.themePhotoLoadFailed = false;
        host.applySavedTheme();
        applyThemePhotoBackground(host);
        host.refreshFloatingThemeSurfaces();
        host.render();
        deriveAndSaveColors(host, null);
    }

    /** Sem foto propria: volta o fundo da identidade do
     *  modo; arquivo e nivel de desfoque continuam salvos. */
    static void deactivateBackgroundImage(MainActivity host) {
        Appearance.leaveImageTheme(host);
        InstalledAiBackgrounds.setAppliedId(host, "");
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
            .putBoolean("theme_photo", false).apply();
        host.applySavedTheme();
        applyThemePhotoBackground(host);
        host.refreshFloatingThemeSurfaces();
    }

    /** Barra de desfoque do fundo: um nível só, em qualquer UI. */
    static void setBackgroundBlurLevel(MainActivity host, int level) {
        Appearance.setBackdropBlurLevel(level);
        Appearance.save(host);
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
            .putInt("theme_photo_blur", Appearance.backdropBlurLevel).apply();
        host.themePhotoBlur = Appearance.backdropBlurLevel;
        if (host.themePhotoActive) applyThemePhotoBackground(host);
        host.refreshFloatingThemeSurfaces();
        host.render();
    }

    static void removePhotoTheme(MainActivity host) {
        Appearance.leaveImageTheme(host);
        InstalledAiBackgrounds.setAppliedId(host, "");
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit()
            .putBoolean("theme_photo", false).apply();
        try { host.store.themePhotoFile().delete(); } catch (Exception ignored) { }
        try { host.pendingThemePhotoFile().delete(); } catch (Exception ignored) { }
        host.themePhotoStamp = -1L;
        host.themePhotoLoadFailed = false;
        host.applySavedTheme();
        applyThemePhotoBackground(host);
        host.refreshFloatingThemeSurfaces();
        host.toast("Imagem de fundo removida.");
        host.render();
    }

    /** Mostra/esconde a foto atrás do conteúdo, no nível de borrão
     *  salvo. Decode amostrado com teto de bytes (CacheLimits) e
     *  borrão sobre cópia reduzida: não estoura a memória. */
    static void applyThemePhotoBackground(MainActivity host) {
        if (host.themePhotoView == null || host.store == null) return;
        // qualquer pedido novo invalida decode anterior ainda em voo:
        // sem isso, aplicar duas vezes rápido podia terminar mostrando
        // a foto/borrão anterior com as preferências já na nova
        final int gen = ++host.themePhotoLoadGen;
        if (!host.themePhotoActive || !host.store.hasThemePhoto()) {
            // sem foto propria: fundo predominante e a imagem
            // da identidade do modo (claro pastel/escuro roxo),
            // embutida; remover a foto volta p/ ela e trocar
            // o modo nao perde a foto salva
            host.themePhotoLoadFailed = host.themePhotoActive;
            if (host.themePhotoDisplay != null && host.themePhotoDisplay != host.themePhotoBase
                    && host.themePhotoDisplay != ThemeIdentity.cachedBackground(true)
                    && host.themePhotoDisplay != ThemeIdentity.cachedBackground(false)) {
                try { host.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
            }
            if (host.themePhotoBase != null
                    && host.themePhotoBase != ThemeIdentity.cachedBackground(true)
                    && host.themePhotoBase != ThemeIdentity.cachedBackground(false)) {
                try { host.themePhotoBase.recycle(); } catch (Exception ignored) { }
            }
            host.themePhotoDisplay = null;
            host.themePhotoBase = null;
            host.themePhotoStamp = -1L;
            host.themePhotoBlurApplied = -1;
            final boolean dark = Appearance.darkMode;
            android.graphics.Bitmap cached =
                    ThemeIdentity.cachedBackground(dark);
            if (cached != null) {
                host.themePhotoView.setImageBitmap(cached);
                host.themePhotoView.setAlpha(1f);
                host.themePhotoView.setVisibility(
                        android.view.View.VISIBLE);
                return;
            }
            // decode fora da UI; ate chegar, raiz na cor da
            // identidade (sem veu cinza nem piscar de outra cor)
            host.themePhotoView.setVisibility(
                    android.view.View.GONE);
            ThemeIdentity.loadBackground(host, dark, host.ioPool,
                    bmp -> host.runOnUiThread(() -> {
                        if (gen != host.themePhotoLoadGen
                                || host.themePhotoView == null
                                || host.themePhotoActive
                                || Appearance.darkMode != dark) {
                            return;
                        }
                        if (bmp != null) {
                            host.themePhotoView.setImageBitmap(bmp);
                            host.themePhotoView.setAlpha(1f);
                            host.themePhotoView.setVisibility(
                                    android.view.View.VISIBLE);
                        }
                    }));
            return;
        }
        java.io.File file = host.store.themePhotoFile();
        final long stamp = file.lastModified() ^ file.length();
        final int blur = host.themePhotoBlur;
        if (host.themePhotoBase != null && host.themePhotoStamp == stamp
                && host.themePhotoBlurApplied == blur) {
            host.themePhotoLoadFailed = false;
            host.themePhotoView.setVisibility(android.view.View.VISIBLE);
            return;
        }
        host.ioPool.execute(() -> {
            // fundo predominante hi-res (2560, padrao DRAWING
            // V): sem teto de miniatura nem encolhimento por
            // bytes; um bitmap so, copia desfocada pequena
            android.graphics.Bitmap base = ImageUtil.decodeSampled(file, 2560);
            final android.graphics.Bitmap baseFinal = base;
            final android.graphics.Bitmap display =
                    baseFinal != null ? ThemeApplier.makeBlurredDisplay(baseFinal, blur) : null;
            host.runOnUiThread(() -> {
                if (gen != host.themePhotoLoadGen) {
                    // pedido mais novo já assumiu (outra foto/borrão ou
                    // tema normal): este decode velho não pinta nada
                    if (display != null && display != baseFinal) {
                        try { display.recycle(); } catch (Exception ignored) { }
                    }
                    if (baseFinal != null) {
                        try { baseFinal.recycle(); } catch (Exception ignored) { }
                    }
                    return;
                }
                if (!host.themePhotoActive || host.themePhotoView == null) {
                    if (host.themePhotoView != null) {
                        host.themePhotoView.setVisibility(android.view.View.GONE);
                    }
                    if (display != null && display != baseFinal) {
                        try { display.recycle(); } catch (Exception ignored) { }
                    }
                    if (baseFinal != null) {
                        try { baseFinal.recycle(); } catch (Exception ignored) { }
                    }
                    return;
                }
                long curStamp = file.lastModified() ^ file.length();
                if (curStamp != stamp || blur != host.themePhotoBlur) {
                    if (display != null && display != baseFinal) {
                        try { display.recycle(); } catch (Exception ignored) { }
                    }
                    if (baseFinal != null) {
                        try { baseFinal.recycle(); } catch (Exception ignored) { }
                    }
                    applyThemePhotoBackground(host);
                    return;
                }
                if (baseFinal == null) {
                    // foto corrompida/ilegível: some o fundo de foto e
                    // volta o tema opaco (cores derivadas ficam), em
                    // vez de véu translúcido sobre a janela
                    host.themePhotoLoadFailed = true;
                    host.themePhotoView.setImageBitmap(null);
                    host.themePhotoView.setVisibility(android.view.View.GONE);
                    if (host.themePhotoDisplay != null
                            && host.themePhotoDisplay != host.themePhotoBase) {
                        try { host.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
                    }
                    if (host.themePhotoBase != null) {
                        try { host.themePhotoBase.recycle(); } catch (Exception ignored) { }
                    }
                    host.themePhotoDisplay = null;
                    host.themePhotoBase = null;
                    host.themePhotoStamp = -1L;
                    host.themePhotoBlurApplied = -1;
                    host.refreshFloatingThemeSurfaces();
                    host.render();
                    return;
                }
                host.themePhotoLoadFailed = false;
                if (host.themePhotoDisplay != null
                        && host.themePhotoDisplay != host.themePhotoBase
                        && host.themePhotoDisplay != display) {
                    try { host.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
                }
                if (host.themePhotoBase != null && host.themePhotoBase != baseFinal
                        && host.themePhotoBase != display) {
                    try { host.themePhotoBase.recycle(); } catch (Exception ignored) { }
                }
                // desfocada, quem fica é só a cópia pequena borrada: a
                // base grande (até 5 MB) não precisa morar na memória,
                // trocar o borrão relê do arquivo. Nítida: base=display.
                if (display != null && display != baseFinal) {
                    try { baseFinal.recycle(); } catch (Exception ignored) { }
                    host.themePhotoBase = display;
                } else {
                    host.themePhotoBase = baseFinal;
                }
                host.themePhotoDisplay = display;
                host.themePhotoStamp = stamp;
                host.themePhotoBlurApplied = blur;
                host.themePhotoView.setImageBitmap(display);
                host.themePhotoView.setAlpha(Math.max(0,
                        Math.min(100, Appearance.themePhotoOpacity)) / 100f);
                host.themePhotoView.setVisibility(android.view.View.VISIBLE);
                // imagem de fundo chegou: as cores da interface
                // passam a ser geradas dela (ondas, inferior,
                // rodape, vidro, textos) em qualquer tema —
                // sem isto, na abertura e ao trocar o papel de
                // parede a paleta ficava a do tema anterior,
                // porque o bitmap ainda nao estava em memoria
                host.applySavedTheme();
                host.refreshFloatingThemeSurfaces();
                host.render();
            });
        });
    }
}
