package com.victor.victorcria;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Pacotes de ícones instalados pelo usuário (botão "+ ícones" da
 * loja), caminho isolado igual ao das fontes ("+ fontes",
 * InstalledThemes/ThemePack) para não misturar os fluxos. Vivem em
 * filesDir/installed-icons/ (registry.json + <id>/<chave>.png),
 * entram no backup completo (pasta icons/ do ZIP) e voltam na
 * restauração. Instalação é transacional: valida tudo num staging
 * antes de mexer no registro/aparência — pacote inválido, corrompido
 * ou grande demais é recusado sem tocar em nada, e instalar NÃO
 * aplica: quem aplica é o toque no pacote na loja.
 *
 * Dimensão independente e mesclável (critério do usuário): o pacote
 * em uso (Appearance.installedIconPackId) combina com qualquer tema
 * aplicado — trocar de tema não troca os ícones, e trocar os ícones
 * não desmonta o tema. Sem pacote aplicado (ou no glifo que o
 * pacote aplicado não traz), vale o pré-instalado gerado do modo
 * (GeneratedIconSets: claro Suave, escuro/AMOLED Neon, troca
 * automática com o modo), lido do asset embutido sem entrar no
 * registro nem no backup. Pacote aplicado continua mandando.
 */
final class InstalledIconPacks {
    private InstalledIconPacks() { }

    static final String DIR = "installed-icons";

    static final class InstalledPack {
        String id, name, desc;
        final List<String> keys = new ArrayList<>();
    }

    private static List<InstalledPack> packs;
    private static Context appContext;
    /** Cache de bitmaps com teto LRU em bytes: muitos pacotes não
     *  retêm ícones para sempre. Evictar só solta a referência,
     *  nunca recicla bitmap que um drawable ainda pode usar. */
    static final long BITMAP_CACHE_MAX_BYTES = CacheLimits.ICON_BYTES;
    private static final int SMALL_CACHE_MAX = 512;
    private static final Map<String, Bitmap> bitmapCache =
            new java.util.LinkedHashMap<>(64, 0.75f, true);
    private static long bitmapCacheBytes;
    private static final Map<String, Integer> avgCache =
            new java.util.LinkedHashMap<>(64, 0.75f, true);
    private static final Set<String> failedCache =
            new java.util.LinkedHashSet<>();
    /** Ícones com desenho interno (motivo sobre tile): o resgate
     *  de legibilidade deles é por matriz, nunca achatando. */
    private static final Set<String> detailCache =
            new java.util.LinkedHashSet<>();
    /** PNGs dos dois conjuntos gerados (id -> chave -> bytes):
     *  alternar claro/escuro nao relê nem revalida o asset
     *  inteiro a cada troca (era travamento na troca de modo).
     *  ~4,6 MB de PNG comprimido; trimCache solta tudo. */
    private static final Map<String, Map<String, byte[]>>
            generatedPngsBySet = new HashMap<>();
    private static final Set<String> generatedFailedSets =
            new java.util.LinkedHashSet<>();
    // Decode do conjunto gerado FORA da UI: antes o primeiro
    // icone pagava asset de 2,5-3,7 MB + base64 + unzip de
    // 76 PNGs + decode/validacao, tudo sincronizado na thread
    // principal (e cada icone novo decodificava na UI). Agora
    // um fio unico carrega o mapa e decodifica sob demanda; o
    // drawable nasce com o glifo em Canvas e troca pelo PNG
    // via invalidateSelf quando chega — sem re-render.
    private static final java.util.concurrent.ExecutorService
            generatedPool = java.util.concurrent.Executors
                    .newSingleThreadExecutor(r -> {
                        Thread t = new Thread(r, "icones-gerados");
                        t.setPriority(Thread.NORM_PRIORITY - 2);
                        t.setDaemon(true);
                        return t;
                    });
    // lazy: inicializar Handler no <clinit> quebrava a
    // auditoria JVM (stub do android.jar) e nao precisa
    // existir antes do primeiro decode
    private static volatile android.os.Handler mainHandler;

    private static android.os.Handler mainHandler() {
        android.os.Handler h = mainHandler;
        if (h == null) {
            h = new android.os.Handler(
                    android.os.Looper.getMainLooper());
            mainHandler = h;
        }
        return h;
    }
    private static final Map<String,
            java.util.List<java.lang.ref.WeakReference<
                    PackIconDrawable>>> generatedWaiting =
            new HashMap<>();
    private static final Set<String> generatedPrewarmed =
            new HashSet<>();
    private static volatile int cacheGeneration = 0;

    private static synchronized void putBitmap(String key, Bitmap bmp) {
        Bitmap old = bitmapCache.put(key, bmp);
        if (old != null && old != bmp) {
            bitmapCacheBytes -= Math.max(0, old.getByteCount());
        }
        if (old != bmp) bitmapCacheBytes += Math.max(0, bmp.getByteCount());
        java.util.Iterator<Map.Entry<String, Bitmap>> it =
                bitmapCache.entrySet().iterator();
        while (bitmapCacheBytes > BITMAP_CACHE_MAX_BYTES && it.hasNext()) {
            Map.Entry<String, Bitmap> eldest = it.next();
            if (eldest.getKey().equals(key)) continue;
            bitmapCacheBytes -= Math.max(0, eldest.getValue().getByteCount());
            it.remove();
        }
    }

    private static synchronized void putAvg(String key, int avg) {
        avgCache.put(key, avg);
        while (avgCache.size() > SMALL_CACHE_MAX) {
            java.util.Iterator<String> it = avgCache.keySet().iterator();
            it.next();
            it.remove();
        }
    }

    private static synchronized void addFailed(String key) {
        failedCache.add(key);
        while (failedCache.size() > SMALL_CACHE_MAX) {
            java.util.Iterator<String> it = failedCache.iterator();
            it.next();
            it.remove();
        }
    }

    private static synchronized void clearPackCache(String packId) {
        String prefix = packId + "/";
        java.util.Iterator<Map.Entry<String, Bitmap>> it =
                bitmapCache.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Bitmap> e = it.next();
            if (e.getKey().startsWith(prefix)) {
                bitmapCacheBytes -= Math.max(0, e.getValue().getByteCount());
                it.remove();
            }
        }
        avgCache.keySet().removeIf(k -> k.startsWith(prefix));
        failedCache.removeIf(k -> k.startsWith(prefix));
        detailCache.removeIf(k -> k.startsWith(prefix));
    }

    /** Pressao de memoria: solta bitmaps de icones (recria ao usar). */
    static synchronized void trimCache() {
        bitmapCache.clear();
        bitmapCacheBytes = 0;
        avgCache.clear();
        detailCache.clear();
        generatedPngsBySet.clear();
        generatedPrewarmed.clear();
        // decode em curso entrega ao drawable visivel mas
        // nao repovoa o cache que a pressao mandou soltar
        cacheGeneration++;
    }

    /** Pre-carrega o mapa de PNGs do conjunto do modo ativo
     *  em segundo plano (sem pacote do usuario aplicado):
     *  o primeiro icone da tela nao paga asset+base64+unzip. */
    static void prewarmGeneratedAsync() {
        // gerado e pacote opcional: so pre-carrega se ele
        // escolheu; padrao e o monocromatico branco/preto
        if (appContext == null
                || !MonoIconPolicy.useGeneratedPack(
                        Appearance.installedIconPackId)) {
            return;
        }
        int index = GeneratedIconSets.setForMode(
                Appearance.themeSource, Appearance.uiMode,
                Ui.LIGHT);
        GeneratedIconSets.Set set = GeneratedIconSets.set(index);
        if (set == null) return;
        synchronized (InstalledIconPacks.class) {
            if (!generatedPrewarmed.add(set.id)
                    || generatedFailedSets.contains(set.id)
                    || generatedPngsBySet.containsKey(set.id)) {
                return;
            }
        }
        try {
            generatedPool.execute(() -> loadGeneratedPngs(set));
        } catch (RuntimeException ignored) { }
    }

    static void rememberContext(Context ctx) {
        if (ctx == null) return;
        try { appContext = ctx.getApplicationContext(); }
        catch (Exception ignored) { appContext = ctx; }
    }

    /** Sufixo único por operação: baixar vários conjuntos em
     *  sequência roda em paralelo no ioPool e cada um usa seu
     *  staging — antes todos compartilhavam a mesma pasta temporária
     *  e um apagava os ícones do outro, então pacotes baixados
     *  sumiam da lista sem motivo visível. */
    private static String uniqueSuffix() {
        return java.util.UUID.randomUUID().toString();
    }

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), DIR);
    }

    static synchronized List<InstalledPack> packs(Context ctx) {
        rememberContext(ctx);
        load(ctx);
        return new ArrayList<>(packs);
    }

    static synchronized InstalledPack packById(Context ctx, String id) {
        if (id == null || id.isEmpty()) return null;
        rememberContext(ctx);
        load(ctx);
        for (InstalledPack p : packs) if (id.equals(p.id)) return p;
        return null;
    }

    /** Força reler o registro (após restaurar backup). */
    static synchronized void invalidate() {
        packs = null;
        bitmapCache.clear();
        bitmapCacheBytes = 0;
        avgCache.clear();
        failedCache.clear();
        detailCache.clear();
        generatedFailedSets.clear();
    }

    private static synchronized void load(Context ctx) {
        if (packs != null) return;
        packs = new ArrayList<>();
        File registry = new File(dir(ctx), "registry.json");
        if (!registry.isFile() || registry.length() > 8L * 1024 * 1024) return;
        try {
            String text = new String(readLimited(
                    new FileInputStream(registry), 8L * 1024 * 1024),
                    StandardCharsets.UTF_8);
            org.json.JSONArray pa = new org.json.JSONObject(text)
                    .optJSONArray("packs");
            if (pa == null) return;
            Set<String> seenIds = new HashSet<>();
            // sem limite de pacotes: lista mostra todos os baixados
            for (int i = 0; i < pa.length(); i++) {
                org.json.JSONObject o = pa.optJSONObject(i);
                if (o == null) continue;
                InstalledPack p = new InstalledPack();
                p.id = o.optString("id", "");
                p.name = ThemePack.cleanName(o.optString("name", ""), 40);
                p.desc = ThemePack.cleanName(o.optString("desc", ""), 120);
                // registro adulterado não aponta para fora da pasta
                if (!ThemePack.isSafeId(p.id) || p.name == null
                        || !seenIds.add(p.id)) continue;
                if (p.desc == null) p.desc = "Pacote de ícones instalado.";
                org.json.JSONArray keys = o.optJSONArray("icons");
                if (keys == null) continue;
                Set<String> seenKeys = new HashSet<>();
                for (int k = 0; k < keys.length()
                        && p.keys.size() < IconPack.maxGlyphs(); k++) {
                    String key = keys.optString(k, "");
                    if (IconPack.glyphForKey(key) < 0
                            || !seenKeys.add(key)) continue;
                    if (iconFile(ctx, p.id, key).isFile()) p.keys.add(key);
                }
                if (!p.keys.isEmpty()) packs.add(p);
            }
        } catch (Exception ignored) {
            // registro corrompido: loja abre sem pacotes, app não trava
            packs = new ArrayList<>();
        }
    }

    private static File iconFile(Context ctx, String packId, String key) {
        return new File(new File(dir(ctx), packId), key + ".png");
    }

    private static synchronized void saveRegistry(Context ctx) throws Exception {
        org.json.JSONArray pa = new org.json.JSONArray();
        for (InstalledPack p : packs) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", p.id); o.put("name", p.name); o.put("desc", p.desc);
            o.put("icons", new org.json.JSONArray(p.keys));
            pa.put(o);
        }
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("packs", pa);
        File d = dir(ctx);
        d.mkdirs();
        File tmp = new File(d, "registry-" + uniqueSuffix() + ".tmp-install");
        try {
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
                out.getFD().sync();
            }
            FileUtil.atomicReplace(tmp, new File(d, "registry.json"));
        } finally {
            tmp.delete();
        }
    }

    // ---- instalação --------------------------------------------------

    /** Instala pacote .vcicones/.zip do celular. Devolve mensagem de
     *  sucesso; lança com motivo legível sem ter tocado em nada. */
    static synchronized String install(MainActivity host, Uri uri)
            throws Exception {
        rememberContext(host);
        String display = host.displayName(uri);
        File d = dir(host);
        d.mkdirs();
        File tmp = new File(d, "install-" + uniqueSuffix() + ".tmp-install");
        tmp.delete();
        try {
            try (InputStream in = host.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException(
                        "sem acesso ao arquivo escolhido");
                FileUtil.copyLimitedToFile(in, tmp,
                        IconPack.MAX_PACK_BYTES, null);
            }
            return installFile(host, tmp, display);
        } finally {
            tmp.delete();
        }
    }

    /** Mesmo fluxo para arquivo já baixado dentro do app (online) ou
     *  delegado pelo caminho das fontes (ZIP com icones.json). */
    static synchronized String installDownloaded(MainActivity host, File file,
                                                 String displayName)
            throws Exception {
        rememberContext(host);
        return installFile(host, file, displayName);
    }

    private static String installFile(MainActivity host, File tmp,
                                      String display) throws Exception {
        load(host);
        if (tmp.length() == 0) throw new java.io.IOException("arquivo vazio");
        if (tmp.length() > IconPack.MAX_PACK_BYTES) {
            throw new java.io.IOException("pacote de ícones grande demais "
                    + "(teto de 8 MB)");
        }
        String ext = FileUtil.extensionOf(display == null ? "" : display);
        InstalledPack p;
        if (isIconExt(ext)) {
            // SVG/PNG solto: mapeado pelo nome para a função
            p = installLooseIcons(host,
                    java.util.Collections.singletonMap(display, tmp),
                    display);
        } else if ("vcicones".equals(ext) || "zip".equals(ext)) {
            if (!ThemePack.isZipMagic(readHead(tmp, 4))) {
                throw new java.io.IOException(
                        "esse arquivo não é um pacote de ícones válido");
            }
            p = hasManifest(tmp) ? installZip(host, tmp)
                    : installGenericZip(host, tmp, display);
        } else {
            throw new java.io.IOException("formato não aceito: escolha "
                    + ".vcicones, ZIP de ícones, SVG/PNG/WebP/ICO solto ou pasta "
                    + "de ícones");
        }
        return "Ícones instalados: " + p.name + " (" + p.keys.size()
                + (p.keys.size() == 1 ? " ícone" : " ícones")
                + "). Toque nele em Ícones da loja para usar "
                + "com qualquer tema.";
    }


    private static boolean hasManifest(File tmp) {
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                String name = en.nextElement().getName()
                        .replace('\\', '/').toLowerCase(Locale.ROOT);
                if (name.equals("icones.json")
                        || name.endsWith("/icones.json")) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /**
     * Prefixo do pacote no ZIP: "" (raiz) ou "pasta/" quando o
     * manifesto e os PNGs vivem numa subpasta única. Null se não
     * há manifesto, há mais de um, ou algum arquivo foge do
     * prefixo/critério. Mesmo critério p/ detectar e instalar.
     * Puro/testável.
     */
    static String manifestPrefix(List<String> entryNames) {
        String prefix = null;
        Set<String> basenames = new HashSet<>();
        List<String> files = new ArrayList<>();
        for (String raw : entryNames) {
            if (raw == null || raw.isEmpty()) return null;
            String name = raw.replace('\\', '/');
            if (name.startsWith("/") || name.contains("/../")
                    || name.startsWith("../") || name.endsWith("/..")) {
                return null;
            }
            if (name.endsWith("/")) continue; // pasta
            files.add(name);
            int slash = name.lastIndexOf('/');
            String base = slash >= 0 ? name.substring(slash + 1) : name;
            if (!basenames.add(base.toLowerCase(Locale.ROOT))) return null;
            if (base.equalsIgnoreCase("icones.json")) {
                if (prefix != null) return null;
                prefix = slash >= 0 ? name.substring(0, slash + 1) : "";
            }
        }
        if (prefix == null) return null;
        for (String name : files) {
            if (!name.startsWith(prefix)) return null;
            String base = name.substring(prefix.length());
            if (!IconPack.isIconPackEntry(base)) return null;
        }
        return prefix;
    }

    private static List<String> zipEntryNames(File tmp) {
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) names.add(en.nextElement().getName());
        } catch (Exception ignored) { }
        return names;
    }

    /** ZIP comum de ícones (site específico, sem icones.json):
     *  PNG/SVG em qualquer subpasta, mapeados pelo nome para as
     *  funções do app; o que não casa é ignorado e contado, e ZIP
     *  sem nenhum ícone relacionado é recusado com motivo. */
    private static InstalledPack installGenericZip(MainActivity host,
                                                   File tmp, String display)
            throws Exception {
        File staging = new File(dir(host), "generic-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        try {
            Map<String, File> mapped = new HashMap<>();
            Map<String, String> extByKey = new HashMap<>();
            int ignored = 0;
            try (ZipFile zip = new ZipFile(tmp)) {
                java.util.Enumeration<? extends ZipEntry> en = zip.entries();
                int count = 0;
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    if (e.isDirectory()) continue;
                    if (++count > 2000) throw new java.io.IOException(
                            "ZIP com arquivos demais");
                    String name = e.getName();
                    String ext = FileUtil.extensionOf(name);
                    String key = isIconExt(ext)
                            ? IconCatalog.keyForFileName(name) : null;
                    if (key == null || mapped.containsKey(key)) {
                        ignored++;
                        continue;
                    }
                    File dest = new File(staging, key + "." + ext);
                    try (InputStream in = zip.getInputStream(e)) {
                        FileUtil.copyLimitedToFile(in, dest,
                                IconPack.MAX_ICON_BYTES, null);
                    }
                    mapped.put(key, dest);
                    extByKey.put(key, ext);
                }
            }
            if (mapped.isEmpty()) throw new java.io.IOException(
                    "nenhum ícone desse ZIP casou com uma função do app "
                            + "(nomes como pasta.png, fechar.svg, "
                            + "folder.svg ajudam o app a reconhecer)");
            InstalledPack p = registerLoose(host, mapped, extByKey,
                    packNameFrom(display, "Ícones do ZIP"));
            if (ignored > 0) p.desc += " " + ignored
                    + " arquivo(s) sem função relacionada ficaram de fora.";
            return p;
        } finally {
            deleteRecursively(staging);
        }
    }

    /** SVG/PNG soltos ou pasta: nome do arquivo diz a função. */
    private static InstalledPack installLooseIcons(
            MainActivity host, Map<String, File> byName, String display)
            throws Exception {
        Map<String, File> mapped = new HashMap<>();
        Map<String, String> extByKey = new HashMap<>();
        for (Map.Entry<String, File> e : byName.entrySet()) {
            String key = IconCatalog.keyForFileName(e.getKey());
            if (key != null && !mapped.containsKey(key)) {
                mapped.put(key, e.getValue());
                // extensão ORIGINAL (display/pasta), nunca a do
                // staging temporário (.tmp-install quebrava SVG/ICO)
                extByKey.put(key, FileUtil.extensionOf(e.getKey()));
            }
        }
        if (mapped.isEmpty()) throw new java.io.IOException(
                "esse ícone não casou com nenhuma função do app pelo "
                        + "nome — renomeie para a função (ex.: pasta.png, "
                        + "fechar.svg, folder.svg) e tente de novo");
        return registerLoose(host, mapped, extByKey,
                packNameFrom(display, "Meus ícones"));
    }

    /** Valida/rasteriza os ícones mapeados e registra como pacote. */
    private static InstalledPack registerLoose(MainActivity host,
                                               Map<String, File> mapped,
                                               Map<String, String> extByKey,
                                               String name) throws Exception {
        File staging = new File(dir(host), "loose-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        try {
            List<String> keys = new ArrayList<>();
            for (Map.Entry<String, File> e : mapped.entrySet()) {
                File dest = new File(staging, e.getKey() + ".png");
                String ext = extByKey == null ? null : extByKey.get(e.getKey());
                if (!isIconExt(ext)) {
                    ext = FileUtil.extensionOf(e.getValue().getName());
                }
                if (!isIconExt(ext)) ext = sniffIconExt(e.getValue());
                if ("svg".equals(ext)) {
                    String svg = new String(readLimited(
                            new FileInputStream(e.getValue()),
                            SvgIcon.MAX_SVG_BYTES), StandardCharsets.UTF_8);
                    Bitmap bmp = SvgIcon.rasterize(svg, IconPack.STANDARD_ICON_PX,
                            AppIcons.colorFor(
                                    IconPack.glyphForKey(e.getKey())));
                    if (bmp == null) throw new java.io.IOException(
                            "SVG do ícone " + e.getKey()
                                    + " inválido ou com elemento não aceito");
                    try (FileOutputStream out = new FileOutputStream(dest)) {
                        if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            throw new java.io.IOException(
                                    "não consegui converter o SVG");
                        }
                        out.flush();
                        out.getFD().sync();
                    } finally {
                        bmp.recycle();
                    }
                } else {
                    // PNG/WebP/ICO (inclusive PNG transparente da
                    // busca online): valida o fundo transparente e
                    // normaliza para o tamanho padrão, sem esticar
                    String problem = writeNormalizedRasterIcon(
                            e.getValue(), ext, dest);
                    if (problem != null) throw new java.io.IOException(
                            "ícone " + e.getKey() + " inválido: " + problem);
                }
                String problem = validateIconFile(dest);
                if (problem != null) throw new java.io.IOException(
                        "ícone " + e.getKey() + " inválido: " + problem);
                keys.add(e.getKey());
            }
            StringBuilder seed = new StringBuilder(name);
            for (String k : keys) seed.append('|').append(k);
            String id = ThemePack.makeId(name, sha256Hex(seed.toString()));
            return registerStagedPack(host, id, name,
                    "Ícones instalados do celular, mapeados por função.",
                    keys, staging);
        } finally {
            deleteRecursively(staging);
        }
    }


    /** Extensão pelo conteúdo, reserva p/ staging sem extensão. */
    private static String sniffIconExt(File file) {
        byte[] head = readHead(file, 512);
        if (IconPack.isPngMagic(head)) return "png";
        if (head.length >= 12 && head[0] == 'R' && head[1] == 'I'
                && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E'
                && head[10] == 'B' && head[11] == 'P') return "webp";
        if (head.length >= 4 && head[0] == 0 && head[1] == 0
                && (head[2] == 1 || head[2] == 2) && head[3] == 0) {
            return "ico";
        }
        String text = new String(head, StandardCharsets.UTF_8)
                .trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("<") && text.contains("<svg")) return "svg";
        return "";
    }

    /** PNG/WebP/ICO -> PNG transparente no tamanho padrão do app
     *  (IconPack.STANDARD_ICON_PX), desenho encaixado sem esticar e
     *  centrado na tela quadrada. Devolve o motivo da recusa ou
     *  null. Fundo opaco/moldura continua recusado: só entra glifo
     *  solto de fundo transparente, compatível com a função. */
    static String writeNormalizedRasterIcon(File source, String ext,
                                            File dest) throws Exception {
        if ("png".equals(ext) && !IconPack.isPngMagic(readHead(source, 8))) {
            return "não é um PNG de verdade";
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        int srcW = bounds.outWidth, srcH = bounds.outHeight;
        Bitmap bmp = null;
        Bitmap canvasBmp = null;
        try {
            if ("ico".equals(ext)) {
                bmp = decodeRasterIcon(source, ext);
                if (bmp != null) { srcW = bmp.getWidth(); srcH = bmp.getHeight(); }
            }
            if (!IconPack.sourceDimensionsOk(srcW, srcH)) {
                return "precisa ser ícone de " + IconPack.MIN_ICON_PX
                        + " px ou mais, proporção de ícone (veio "
                        + srcW + "x" + srcH + ")";
            }
            if (bmp == null) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                int sample = 1;
                while (Math.max(srcW, srcH) / (sample * 2)
                        >= IconPack.STANDARD_ICON_PX * 2) sample *= 2;
                opts.inSampleSize = sample;
                bmp = BitmapFactory.decodeFile(source.getPath(), opts);
            }
            if (bmp == null) return "o Android não conseguiu abrir a imagem";
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] pixels = new int[w * h];
            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
            if (!IconPack.glyphPixelsOk(pixels, w, h)) {
                return "precisa de fundo transparente, glifo solto "
                        + "sem moldura/caixinha atrás";
            }
            int size = IconPack.STANDARD_ICON_PX;
            int[] fit = IconPack.fitStandardSize(w, h);
            canvasBmp = Bitmap.createBitmap(size, size,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(canvasBmp);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(bmp, null,
                    new Rect((size - fit[0]) / 2, (size - fit[1]) / 2,
                            (size - fit[0]) / 2 + fit[0],
                            (size - fit[1]) / 2 + fit[1]), paint);
            try (FileOutputStream out = new FileOutputStream(dest)) {
                if (!canvasBmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    return "não consegui guardar o PNG normalizado";
                }
                out.flush();
                out.getFD().sync();
            }
            return validateIconFile(dest);
        } catch (OutOfMemoryError e) {
            return "imagem grande demais para abrir";
        } finally {
            if (bmp != null) bmp.recycle();
            if (canvasBmp != null) canvasBmp.recycle();
        }
    }

    /** Formatos de ícone aceitos: SVG/PNG/WebP/ICO (todos com
     *  transparência). JPG/BMP não têm fundo transparente e
     *  EPS/AI/ICNS o Android não abre — ficam de fora. */
    static boolean isIconExt(String ext) {
        return "png".equals(ext) || "svg".equals(ext)
                || "webp".equals(ext) || "ico".equals(ext);
    }

    /** WebP decodifica direto; ICO guarda PNG/BMP dentro — pega
     *  a maior imagem do diretório e decodifica. */
    private static Bitmap decodeRasterIcon(File file, String ext)
            throws Exception {
        if ("webp".equals(ext)) {
            return BitmapFactory.decodeFile(file.getPath());
        }
        byte[] data = readLimited(new FileInputStream(file),
                IconPack.MAX_ICON_BYTES);
        if (data.length < 6) return null;
        int count = (data[4] & 0xFF) | ((data[5] & 0xFF) << 8);
        int bestOff = -1, bestLen = 0, bestSize = -1;
        for (int i = 0; i < count; i++) {
            int at = 6 + i * 16;
            if (at + 16 > data.length) break;
            int w = data[at] == 0 ? 256 : data[at] & 0xFF;
            int len = (data[at + 8] & 0xFF)
                    | ((data[at + 9] & 0xFF) << 8)
                    | ((data[at + 10] & 0xFF) << 16)
                    | ((data[at + 11] & 0xFF) << 24);
            int off = (data[at + 12] & 0xFF)
                    | ((data[at + 13] & 0xFF) << 8)
                    | ((data[at + 14] & 0xFF) << 16)
                    | ((data[at + 15] & 0xFF) << 24);
            if (off < 0 || len <= 0 || off + len > data.length) continue;
            if (w > bestSize) {
                bestSize = w;
                bestOff = off;
                bestLen = len;
            }
        }
        if (bestOff < 0) return null;
        return BitmapFactory.decodeByteArray(data, bestOff, bestLen);
    }

    private static String packNameFrom(String display, String fallback) {
        if (display == null) return fallback;
        String base = display.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String clean = ThemePack.cleanName(
                base.replaceAll("[-_]+", " ").trim(), 40);
        return clean == null || clean.isEmpty() ? fallback : clean;
    }

    /** Pasta de ícones do celular (árvore escolhida): percorre
     *  subpastas, mapeia PNG/SVG pelo nome e instala como pacote. */
    static synchronized String installFolder(MainActivity host, Uri treeUri)
            throws Exception {
        rememberContext(host);
        File staging = new File(dir(host), "folder-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        try {
            Map<String, File> byName = new HashMap<>();
            String rootId = android.provider.DocumentsContract
                    .getTreeDocumentId(treeUri);
            collectFolder(host, treeUri, rootId, staging, byName, 0);
            if (byName.isEmpty()) throw new java.io.IOException(
                    "nenhum PNG/SVG nessa pasta");
            InstalledPack p = installLooseIcons(host, byName,
                    "Ícones da pasta");
            return "Ícones instalados: " + p.name + " (" + p.keys.size()
                    + " funções). Toque nele em mais ícones para usar.";
        } finally {
            deleteRecursively(staging);
        }
    }

    private static void collectFolder(MainActivity host, Uri treeUri,
                                      String docId, File staging,
                                      Map<String, File> byName, int depth)
            throws Exception {
        if (depth > 6 || byName.size() > 2000) return;
        Uri children = android.provider.DocumentsContract
                .buildChildDocumentsUriUsingTree(treeUri, docId);
        String[] cols = {
                android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (android.database.Cursor c = host.getContentResolver()
                .query(children, cols, null, null, null)) {
            if (c == null) return;
            while (c.moveToNext()) {
                String id = c.getString(0);
                String name = c.getString(1);
                String mime = c.getString(2);
                if (android.provider.DocumentsContract.Document
                        .MIME_TYPE_DIR.equals(mime)) {
                    collectFolder(host, treeUri, id, staging, byName,
                            depth + 1);
                } else if (name != null) {
                    String ext = FileUtil.extensionOf(name);
                    if (!isIconExt(ext)) continue;
                    Uri doc = android.provider.DocumentsContract
                            .buildDocumentUriUsingTree(treeUri, id);
                    File dest = new File(staging,
                            byName.size() + "-" + name);
                    try (InputStream in = host.getContentResolver()
                            .openInputStream(doc)) {
                        if (in == null) continue;
                        FileUtil.copyLimitedToFile(in, dest,
                                IconPack.MAX_ICON_BYTES, null);
                    } catch (Exception ignored) {
                        continue;
                    }
                    byName.put(name, dest);
                }
            }
        }
    }

    private static InstalledPack installZip(MainActivity host, File tmp)
            throws Exception {
        File staging = new File(dir(host), "staging-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        try (ZipFile zip = new ZipFile(tmp)) {
            List<String> names = new ArrayList<>();
            java.util.Enumeration<? extends ZipEntry> en0 = zip.entries();
            while (en0.hasMoreElements()) names.add(en0.nextElement().getName());
            String prefix = manifestPrefix(names);
            if (prefix == null) {
                throw new java.io.IOException(
                        "pacote com arquivo não permitido ou manifesto "
                                + "fora do lugar (icones.json e PNGs juntos, "
                                + "na raiz ou numa subpasta única)");
            }
            Map<String, ZipEntry> entries = new HashMap<>();
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                String name = e.getName().replace('\\', '/');
                String base = name.substring(prefix.length());
                if (entries.put(base.toLowerCase(Locale.ROOT), e) != null) {
                    throw new java.io.IOException(
                            "pacote com arquivo duplicado: " + e.getName());
                }
                if (entries.size() > IconPack.maxGlyphs() + 1) {
                    throw new java.io.IOException("pacote com arquivos demais");
                }
            }
            ZipEntry jsonEntry = entries.get("icones.json");
            if (jsonEntry == null) {
                throw new java.io.IOException("pacote sem icones.json");
            }
            String json;
            try (InputStream in = zip.getInputStream(jsonEntry)) {
                json = new String(readLimited(in, IconPack.MAX_JSON_BYTES),
                        StandardCharsets.UTF_8);
            }
            IconPack.Parsed parsed = IconPack.parse(json);
            if (parsed == null) {
                throw new java.io.IOException(
                        "icones.json não é um pacote de ícones válido");
            }
            // o ZIP tem exatamente o manifesto + os PNGs referenciados:
            // extra não referenciado ou referência faltando recusa tudo
            Set<String> referenced = new HashSet<>();
            for (String file : parsed.icons.values()) {
                referenced.add(file.toLowerCase(Locale.ROOT));
            }
            for (String name : entries.keySet()) {
                if (!name.equals("icones.json")
                        && !referenced.contains(name)) {
                    throw new java.io.IOException(
                            "pacote com arquivo fora do manifesto: " + name);
                }
            }
            String id = ThemePack.makeId(parsed.name, FileUtil.sha256Hex(tmp));
            // extrai e valida cada ícone no staging, antes de registrar;
            // mesmo pacote reinstalado confere conteúdo no registro
            staging.mkdirs();
            long total = 0;
            List<String> keys = new ArrayList<>();
            for (Map.Entry<String, String> icon : parsed.icons.entrySet()) {
                ZipEntry e = entries.get(
                        icon.getValue().toLowerCase(Locale.ROOT));
                if (e == null) {
                    throw new java.io.IOException("pacote sem o arquivo "
                            + icon.getValue() + " do ícone " + icon.getKey());
                }
                File dest = new File(staging, icon.getKey() + ".png");
                long written;
                try (InputStream in = zip.getInputStream(e)) {
                    written = FileUtil.copyLimitedToFile(in, dest,
                            IconPack.MAX_ICON_BYTES, null);
                }
                total += written;
                if (total > IconPack.MAX_TOTAL_ICON_BYTES) {
                    throw new java.io.IOException(
                            "pacote de ícones grande demais no total");
                }
                String problem = validateIconFile(dest);
                if (problem != null) {
                    throw new java.io.IOException("ícone " + icon.getKey()
                            + " inválido: " + problem);
                }
                keys.add(icon.getKey());
            }
            return registerStagedPack(host, id, parsed.name, parsed.desc,
                    keys, staging);
        } finally {
            deleteRecursively(staging);
        }
    }

    /** Registra pacote já validado no staging (rename + registro,
     *  com rollback): único caminho de entrada, venha do celular,
     *  de download .vcicones ou de conjunto pronto do catálogo. */
    private static synchronized InstalledPack registerStagedPack(
            MainActivity host, String id, String name, String desc,
            List<String> keys, File staging) throws Exception {
        load(host);
        InstalledPack existing = null;
        for (InstalledPack p0 : packs) {
            if (id.equals(p0.id)) { existing = p0; break; }
        }
        File destDir = new File(dir(host), id);
        if (existing != null) {
            // reinstalar com arte nova substitui arquivos/registro;
            // conteúdo idêntico devolve o existente sem tocar em nada
            if (samePackContent(host, existing, keys, staging)) {
                return existing;
            }
            File backupDir = new File(dir(host),
                    id + ".old-" + uniqueSuffix());
            boolean hadDest = destDir.exists();
            if (hadDest && !destDir.renameTo(backupDir)) {
                throw new java.io.IOException(
                        "não consegui substituir o pacote de ícones");
            }
            if (!staging.renameTo(destDir)) {
                if (hadDest) backupDir.renameTo(destDir);
                throw new java.io.IOException(
                        "não consegui guardar o pacote de ícones");
            }
            String oldDesc = existing.desc;
            List<String> oldKeys = new ArrayList<>(existing.keys);
            existing.desc = desc;
            existing.keys.clear();
            existing.keys.addAll(keys);
            try {
                saveRegistry(host);
            } catch (Exception e) {
                existing.desc = oldDesc;
                existing.keys.clear();
                existing.keys.addAll(oldKeys);
                deleteRecursively(destDir);
                if (hadDest) backupDir.renameTo(destDir);
                throw e;
            }
            deleteRecursively(backupDir);
            clearPackCache(id);
            return existing;
        }
        InstalledPack p = new InstalledPack();
        p.id = id;
        p.name = uniqueName(name);
        p.desc = desc;
        p.keys.addAll(keys);
        deleteRecursively(destDir); // órfão de instalação interrompida
        if (!staging.renameTo(destDir)) {
            throw new java.io.IOException(
                    "não consegui guardar o pacote de ícones");
        }
        packs.add(p);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            packs.remove(p);
            deleteRecursively(destDir);
            throw e;
        }
        clearPackCache(id);
        return p;
    }

    private static boolean samePackContent(MainActivity host,
                                           InstalledPack existing,
                                           List<String> keys,
                                           File staging) {
        try {
            if (!new HashSet<>(existing.keys).equals(new HashSet<>(keys))) {
                return false;
            }
            for (String key : keys) {
                File staged = new File(staging, key + ".png");
                File current = iconFile(host, existing.id, key);
                if (!staged.isFile() || !current.isFile()) return false;
                if (!FileUtil.sha256Hex(staged)
                        .equals(FileUtil.sha256Hex(current))) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Conjunto artístico predefinido (Samsung/Xiaomi/Apple/
     * RedMagic/cartão vibrante/neon macinho/vidro colorido/
     * brilho vibrante análogos como inspiração de
     * estilo, sem material
     * proprietário): renderiza desenhos próprios de cada conjunto
     * por função (ArtisticGlyphs, não o glifo padrão com filtro),
     * casados
     * com todas as funções do catálogo, e grava como pacote de
     * PNGs de fundo transparente no tamanho padrão. Local, sem
     * download; instalar não aplica — quem aplica é o toque.
     */
    static String installArtisticSet(MainActivity host, int index)
            throws Exception {
        rememberContext(host);
        ArtisticIconSets.Set set = ArtisticIconSets.set(index);
        if (set == null) {
            throw new java.io.IOException("conjunto artístico desconhecido");
        }
        String name = set.label;
        String desc = set.description
                + " PNG de fundo transparente no tamanho padrão, "
                + "casado com as funções do app.";
        String id = ThemePack.makeId(name,
                sha256Hex(set.id + "|v" + ArtisticIconSets.VERSION));
        // reinstalar regenera e substitui se o desenho mudou
        File staging = new File(dir(host),
                "artistic-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        List<String> keys = new ArrayList<>();
        try {
            int size = IconPack.STANDARD_ICON_PX;
            for (IconCatalog.Entry entry : IconCatalog.ENTRIES) {
                int glyph = IconPack.glyphForKey(entry.key);
                Bitmap bmp = Bitmap.createBitmap(size, size,
                        Bitmap.Config.ARGB_8888);
                try {
                    Canvas canvas = new Canvas(bmp);
                    ArtisticGlyphs.draw(canvas, glyph, index, size);
                    int[] pixels = new int[size * size];
                    bmp.getPixels(pixels, 0, size, 0, 0, size, size);
                    if (!IconPack.glyphPixelsOk(pixels, size, size)) {
                        continue; // função cai p/ desenho atual
                    }
                    File dest = new File(staging, entry.key + ".png");
                    try (FileOutputStream out =
                                 new FileOutputStream(dest)) {
                        if (!bmp.compress(Bitmap.CompressFormat.PNG,
                                100, out)) continue;
                        out.flush();
                        out.getFD().sync();
                    }
                    if (validateIconFile(dest) != null) {
                        dest.delete();
                        continue;
                    }
                    keys.add(entry.key);
                } finally {
                    bmp.recycle();
                }
            }
            if (keys.size() < IconCatalog.ENTRIES.length / 2) {
                throw new java.io.IOException("não consegui gerar o "
                        + "conjunto " + set.label + ". Nada foi alterado.");
            }
            InstalledPack pack = registerStagedPack(host, id, name,
                    desc, keys, staging);
            replaceOlderArtisticPack(host, pack, set);
            return "Ícones instalados: " + pack.name + " ("
                    + pack.keys.size() + " de "
                    + IconCatalog.ENTRIES.length + " funções, PNG "
                    + "transparente no tamanho padrão). Toque nele em "
                    + "Ícones da loja para usar com qualquer "
                    + "tema.";
        } finally {
            deleteRecursively(staging);
        }
    }


    /**
     * Conjunto cartoon padrao do app (paletas Sky Gradients 15,
     * 04, 03 e 10, desenho proprio aprovado pelo usuario):
     * le o .vcicones embutido em assets (base64), valida cada
     * PNG 192x192 pela regra do embutido (squircle + vazamento
     * de luz com cantos transparentes; pacote externo continua
     * sem moldura) e grava como pacote cobrindo todas as
     * funcoes. Local, sem download; instalar nao aplica.
     */
    static String installCartoonSet(MainActivity host, int index)
            throws Exception {
        rememberContext(host);
        CartoonIconSets.Set set = CartoonIconSets.set(index);
        if (set == null) {
            throw new java.io.IOException("conjunto cartoon desconhecido");
        }
        String name = set.label;
        String desc = set.description
                + " PNG de fundo transparente no tamanho padrao, "
                + "casado com as funcoes do app.";
        String id = ThemePack.makeId(name,
                sha256Hex(set.id + "|v" + CartoonIconSets.VERSION));
        byte[] zipBytes;
        try (InputStream in = host.getAssets().open(set.asset)) {
            String b64 = new String(readAll(in, 4 * 1024 * 1024),
                    StandardCharsets.UTF_8);
            zipBytes = android.util.Base64.decode(b64,
                    android.util.Base64.DEFAULT);
        }
        if (zipBytes.length > IconPack.MAX_PACK_BYTES) {
            throw new java.io.IOException("conjunto cartoon grande demais");
        }
        File staging = new File(dir(host),
                "cartoon-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        List<String> keys = new ArrayList<>();
        try {
            try (java.util.zip.ZipInputStream zip =
                         new java.util.zip.ZipInputStream(
                                 new java.io.ByteArrayInputStream(zipBytes))) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String entryName = entry.getName();
                    if (entryName.equals("icones.json")) continue;
                    if (!IconPack.isIconPackEntry(entryName)) {
                        throw new java.io.IOException(
                                "arquivo inesperado no conjunto cartoon: "
                                        + entryName);
                    }
                    String key = entryName.substring(
                            0, entryName.length() - 4);
                    if (IconPack.glyphForKey(key) < 0
                            || keys.contains(key)) {
                        throw new java.io.IOException(
                                "funcao inesperada no conjunto cartoon: "
                                        + key);
                    }
                    byte[] png = readAll(zip, IconPack.MAX_ICON_BYTES);
                    File dest = new File(staging, entryName);
                    try (FileOutputStream out =
                                 new FileOutputStream(dest)) {
                        out.write(png);
                        out.flush();
                        out.getFD().sync();
                    }
                    String problem = validateBuiltinIconFile(dest);
                    if (problem != null) {
                        throw new java.io.IOException(problem
                                + " (" + key + ")");
                    }
                    keys.add(key);
                }
            }
            if (keys.size() != IconCatalog.ENTRIES.length) {
                throw new java.io.IOException("conjunto cartoon "
                        + set.label + " incompleto: " + keys.size()
                        + " de " + IconCatalog.ENTRIES.length
                        + " funcoes. Nada foi alterado.");
            }
            InstalledPack pack = registerStagedPack(host, id, name,
                    desc, keys, staging);
            replaceOlderCartoonPack(host, pack, set);
            return "Icones instalados: " + pack.name + " ("
                    + pack.keys.size() + " de "
                    + IconCatalog.ENTRIES.length + " funcoes, PNG "
                    + "transparente no tamanho padrao). Toque nele em "
                    + "Icones da loja para usar com qualquer tema.";
        } finally {
            deleteRecursively(staging);
        }
    }

    /** O desenho novo substitui o pacote antigo do mesmo conjunto
     *  cartoon (mesmo nome, versao anterior), igual ao artistico:
     *  quem estava em uso passa para o novo e pacotes baixados
     *  nao sao tocados. */
    private static synchronized void replaceOlderCartoonPack(
            MainActivity host, InstalledPack fresh,
            CartoonIconSets.Set set) {
        String idPrefix = ThemePack.makeId(set.label, "00000000");
        idPrefix = idPrefix.substring(0, idPrefix.length() - 8);
        boolean wasActive = false;
        boolean changed = false;
        java.util.Iterator<InstalledPack> it = packs.iterator();
        while (it.hasNext()) {
            InstalledPack old = it.next();
            if (old == fresh || old.id.equals(fresh.id)) continue;
            boolean sameSet = old.id.startsWith(idPrefix)
                    || old.name.equals(set.label)
                    || old.name.matches(java.util.regex.Pattern.quote(set.label)
                            + " \\d+");
            if (!sameSet) continue;
            if (old.id.equals(Appearance.installedIconPackId)) {
                wasActive = true;
            }
            it.remove();
            changed = true;
            deleteRecursively(new File(dir(host), old.id));
            clearPackCache(old.id);
        }
        if (wasActive) {
            Appearance.installedIconPackId = fresh.id;
            Appearance.save(host);
        }
        if (changed) {
            try { saveRegistry(host); } catch (Exception ignored) { }
        }
    }

    /** Le ate o teto; estourar o teto e erro, nao truncamento. */
    private static byte[] readAll(InputStream in, long maxBytes)
            throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            if (out.size() + n > maxBytes) {
                throw new java.io.IOException("arquivo grande demais");
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /** Valida um PNG do conjunto cartoon embutido: assinatura,
     *  192x192 exato, decodificacao real e pixels do embutido
     *  (squircle + glow, cantos transparentes). Null = valido. */
    static String validateBuiltinIconFile(File file) {
        if (file == null || !file.isFile() || file.length() == 0) {
            return "arquivo vazio";
        }
        if (file.length() > IconPack.MAX_ICON_BYTES) {
            return "grande demais (teto de 256 KB por icone)";
        }
        if (!IconPack.isPngMagic(readHead(file, 8))) {
            return "nao e um PNG de verdade";
        }
        Bitmap bmp = null;
        try {
            bmp = BitmapFactory.decodeFile(file.getPath());
            if (bmp == null) return "o Android nao conseguiu abrir a imagem";
            int w = bmp.getWidth(), h = bmp.getHeight();
            if (w != IconPack.STANDARD_ICON_PX
                    || h != IconPack.STANDARD_ICON_PX) {
                return "precisa ser " + IconPack.STANDARD_ICON_PX
                        + "x" + IconPack.STANDARD_ICON_PX + " px";
            }
            int[] pixels = new int[w * h];
            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
            if (!IconPack.builtinCartoonPixelsOk(pixels, w, h)) {
                return "precisa de fundo transparente com cantos livres";
            }
            return null;
        } catch (Exception | OutOfMemoryError e) {
            return "o Android nao conseguiu abrir a imagem";
        } finally {
            if (bmp != null) bmp.recycle();
        }
    }

    /** O desenho novo substitui o pacote antigo do mesmo conjunto
     *  artístico (mesmo nome, versão anterior): some o repetido,
     *  quem estava em uso passa para o novo e pacotes baixados de
     *  sites de ícones não são tocados. */
    private static synchronized void replaceOlderArtisticPack(
            MainActivity host, InstalledPack fresh,
            ArtisticIconSets.Set set) {
        // identidade estável é o set.id (slug no id do pacote),
        // não o nome exibido (uniqueName pode ter virado "Nome 2")
        String idPrefix = ThemePack.makeId(set.label, "00000000");
        idPrefix = idPrefix.substring(0, idPrefix.length() - 8);
        boolean wasActive = false;
        boolean changed = false;
        java.util.Iterator<InstalledPack> it = packs.iterator();
        while (it.hasNext()) {
            InstalledPack old = it.next();
            if (old == fresh || old.id.equals(fresh.id)) continue;
            boolean sameSet = old.id.startsWith(idPrefix)
                    || old.name.equals(set.label)
                    || old.name.matches(java.util.regex.Pattern.quote(set.label)
                            + " \\d+");
            if (!sameSet) continue;
            if (old.id.equals(Appearance.installedIconPackId)) {
                wasActive = true;
            }
            it.remove();
            changed = true;
            deleteRecursively(new File(dir(host), old.id));
            clearPackCache(old.id);
        }
        if (wasActive) {
            Appearance.installedIconPackId = fresh.id;
            Appearance.save(host);
        }
        if (changed) {
            try { saveRegistry(host); } catch (Exception ignored) { }
        }
    }

    /**
     * Baixa um conjunto pronto pré-configurado (Lucide, Tabler,
     * Phosphor, Iconify/Material ou Solar — licença livre): para cada
     * função do app, só o ícone relacionado do catálogo
     * (IconCatalog), da API do Iconify por https, validado e
     * rasterizado aqui dentro. Função sem equivalente ou que falhar
     * fica de fora e cai para o desenho atual — nunca entra desenho
     * sem relação com a função. Nada manual: instala como pacote e
     * o toque na loja aplica, com qualquer tema.
     */
    static String downloadCatalogSet(MainActivity host, int set)
            throws Exception {
        rememberContext(host);
        if (set < 0 || set >= IconCatalog.SET_COUNT) {
            throw new java.io.IOException("conjunto de ícones desconhecido");
        }
        IconCatalog.IconSet iconSet = IconCatalog.SETS[set];
        String name = iconSet.label + " (catálogo)";
        String desc = "Ícones relacionados às funções do app, conjunto "
                + "livre " + iconSet.label + " (licença "
                + iconSet.license + "), guardados como PNG de fundo "
                + "transparente no tamanho padrão."
                + (iconSet.attribution.isEmpty() ? ""
                        : " Atribuição: " + iconSet.attribution + ".");
        StringBuilder seed = new StringBuilder(iconSet.prefix);
        for (IconCatalog.Entry e : IconCatalog.ENTRIES) {
            seed.append('|').append(e.key).append('=')
                    .append(IconCatalog.iconName(set, e));
        }
        String id = ThemePack.makeId(name, sha256Hex(seed.toString()));
        // reinstalar baixa de novo e substitui se a arte mudou
        File staging = new File(dir(host), "catalog-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        List<String> keys = new ArrayList<>();
        int failed = 0;
        String firstFailure = null;
        try {
            for (IconCatalog.Entry entry : IconCatalog.ENTRIES) {
                String url = IconCatalog.downloadUrl(set, entry);
                if (url == null) continue; // sem equivalente: desenho atual
                try {
                    String svg = downloadSvg(url);
                    int glyph = IconPack.glyphForKey(entry.key);
                    Bitmap bmp = SvgIcon.rasterize(svg, IconPack.STANDARD_ICON_PX,
                            AppIcons.colorFor(glyph));
                    if (bmp == null) {
                        failed++;
                        if (firstFailure == null) firstFailure =
                                "SVG recusado na validação (" + entry.key + ")";
                        continue;
                    }
                    try {
                        int[] pixels = new int[IconPack.STANDARD_ICON_PX * IconPack.STANDARD_ICON_PX];
                        bmp.getPixels(pixels, 0, IconPack.STANDARD_ICON_PX, 0, 0, IconPack.STANDARD_ICON_PX, IconPack.STANDARD_ICON_PX);
                        if (!IconPack.glyphPixelsOk(pixels, IconPack.STANDARD_ICON_PX, IconPack.STANDARD_ICON_PX)) {
                            failed++;
                            if (firstFailure == null) firstFailure =
                                    "glifo sem fundo transparente ("
                                            + entry.key + ")";
                            continue;
                        }
                        File dest = new File(staging, entry.key + ".png");
                        try (FileOutputStream out = new FileOutputStream(dest)) {
                            if (!bmp.compress(Bitmap.CompressFormat.PNG,
                                    100, out)) continue;
                            out.flush();
                            out.getFD().sync();
                        }
                        String problem = validateIconFile(dest);
                        if (problem != null) {
                            failed++;
                            if (firstFailure == null) firstFailure =
                                    problem + " (" + entry.key + ")";
                            dest.delete();
                            continue;
                        }
                        keys.add(entry.key);
                    } finally {
                        bmp.recycle();
                    }
                } catch (Exception e) {
                    // ícone que falhou não derruba o conjunto: a
                    // função cai para o desenho atual — mas a falha
                    // é contada e mostrada, nunca calada
                    failed++;
                    if (firstFailure == null) firstFailure =
                            e.getMessage() == null ? "download falhou"
                                    : e.getMessage();
                }
            }
            if (keys.size() < 20) {
                throw new java.io.IOException("não consegui baixar o "
                        + "conjunto " + iconSet.label + ": só "
                        + keys.size() + " ícones vieram"
                        + (firstFailure == null ? ""
                                : " (ex.: " + firstFailure + ")")
                        + ". Confira a internet e tente de novo.");
            }
            InstalledPack p = registerStagedPack(host, id, name, desc,
                    keys, staging);
            int missing = IconCatalog.ENTRIES.length - p.keys.size();
            return "Ícones instalados: " + p.name + " (" + p.keys.size()
                    + " de " + IconCatalog.ENTRIES.length + " funções"
                    + (missing > 0 ? "; nas " + missing
                            + " faltantes fica o desenho atual" : "")
                    + (failed > 0 ? "; " + failed
                            + " falharam ao baixar/validar"
                            + (firstFailure == null ? ""
                                    : " (ex.: " + firstFailure + ")") : "")
                    + "). Toque nele em Ícones da loja para "
                    + "usar com qualquer tema.";
        } finally {
            deleteRecursively(staging);
        }
    }


    /**
     * Link colado de site de ícones: busca só ícones compatíveis
     * com as funções do app. Coleção do Iconify (ou site conhecido
     * dela) baixa, para cada função, o ícone relacionado daquela
     * coleção; página comum é lida e só entram SVG/PNG cujo nome
     * casa com uma função, validados como glifo transparente.
     */
    static String installFromLink(MainActivity host, String rawUrl)
            throws Exception {
        rememberContext(host);
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (!url.startsWith("https://")) {
            throw new java.io.IOException(
                    "cole um link https de site de ícones");
        }
        String prefix = iconifyPrefixOf(url);
        if (prefix != null) return downloadCollection(host, prefix);
        return downloadFromPage(host, url);
    }

    /** Prefixo da coleção Iconify a partir do link colado. */
    static String iconifyPrefixOf(String url) {
        String u = url.toLowerCase(Locale.ROOT);
        String[][] known = {
            {"lucide.dev", "lucide"}, {"tabler.io", "tabler"},
            {"phosphoricons.com", "ph"},
            {"materialdesignicons.com", "mdi"},
            {"pictogrammers.com", "mdi"},
        };
        for (String[] k : known) if (u.contains(k[0])) return k[1];
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "(?:icon-sets\\.iconify\\.design|api\\.iconify\\.design)"
                        + "/([a-z0-9][a-z0-9-]*)").matcher(u);
        if (m.find()) {
            String p = m.group(1);
            if (!p.equals("search") && !p.equals("collection")) {
                return p;
            }
        }
        m = java.util.regex.Pattern.compile(
                "iconify\\.design/icon-sets/([a-z0-9][a-z0-9-]*)")
                .matcher(u);
        return m.find() ? m.group(1) : null;
    }

    private static String downloadCollection(MainActivity host,
                                             String prefix)
            throws Exception {
        File staging = new File(dir(host),
                "link-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        List<String> keys = new ArrayList<>();
        int failed = 0;
        try {
            for (IconCatalog.Entry entry : IconCatalog.ENTRIES) {
                try {
                    String name = searchIconify(prefix, entry);
                    if (name == null) continue;
                    String svg = downloadSvg(
                            "https://api.iconify.design/" + prefix
                                    + "/" + name + ".svg");
                    Bitmap bmp = SvgIcon.rasterize(svg, IconPack.STANDARD_ICON_PX,
                            AppIcons.colorFor(
                                    IconPack.glyphForKey(entry.key)));
                    if (bmp == null) { failed++; continue; }
                    try {
                        int[] pixels = new int[IconPack.STANDARD_ICON_PX * IconPack.STANDARD_ICON_PX];
                        bmp.getPixels(pixels, 0, IconPack.STANDARD_ICON_PX, 0, 0, IconPack.STANDARD_ICON_PX, IconPack.STANDARD_ICON_PX);
                        if (!IconPack.glyphPixelsOk(pixels, IconPack.STANDARD_ICON_PX, IconPack.STANDARD_ICON_PX)) {
                            failed++;
                            continue;
                        }
                        File dest = new File(staging,
                                entry.key + ".png");
                        try (FileOutputStream out =
                                     new FileOutputStream(dest)) {
                            if (!bmp.compress(
                                    Bitmap.CompressFormat.PNG,
                                    100, out)) continue;
                            out.flush();
                            out.getFD().sync();
                        }
                        if (validateIconFile(dest) != null) {
                            failed++;
                            dest.delete();
                            continue;
                        }
                        keys.add(entry.key);
                    } finally {
                        bmp.recycle();
                    }
                } catch (Exception e) {
                    failed++;
                }
            }
            if (keys.size() < 8) {
                throw new java.io.IOException("achei só " + keys.size()
                        + " ícones compatíveis nessa coleção ("
                        + prefix + "). Confira o link e tente outro "
                        + "site/coleção.");
            }
            String name = prefix + " (link)";
            String id = ThemePack.makeId(name,
                    sha256Hex(prefix + keys.toString()));
            InstalledPack p = registerStagedPack(host, id, name,
                    "Ícones da coleção " + prefix
                            + " buscados pelo link colado, só os "
                            + "relacionados às funções do app.",
                    keys, staging);
            return "Ícones instalados: " + p.name + " (" + p.keys.size()
                    + " de " + IconCatalog.ENTRIES.length
                    + " funções; nas faltantes fica o desenho atual"
                    + (failed > 0 ? "; " + failed
                            + " falharam ao baixar/validar" : "")
                    + "). Toque nele em Ícones da loja.";
        } finally {
            deleteRecursively(staging);
        }
    }

    /** Busca na API do Iconify o ícone da função na coleção. */
    private static String searchIconify(String prefix,
                                        IconCatalog.Entry entry)
            throws Exception {
        // nome já conhecido do catálogo, se a coleção é uma das
        // pré-configuradas: resultado exato, sem busca
        for (int i = 0; i < IconCatalog.SET_COUNT; i++) {
            if (IconCatalog.SETS[i].prefix.equals(prefix)) {
                return IconCatalog.iconName(i, entry);
            }
        }
        String term = entry.termsEn.split(" ")[0];
        String url = "https://api.iconify.design/search?query="
                + java.net.URLEncoder.encode(term, "UTF-8")
                + "&prefix=" + prefix + "&limit=10";
        String json = downloadText(url, 256 * 1024);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "\"" + java.util.regex.Pattern.quote(prefix)
                        + ":([a-z0-9][a-z0-9-]*)\"").matcher(json);
        String first = null;
        while (m.find()) {
            String name = m.group(1);
            if (first == null) first = name;
            if (name.equals(term) || name.startsWith(term + "-")
                    || name.endsWith("-" + term)) {
                return name;
            }
        }
        return first;
    }

    private static String downloadFromPage(MainActivity host,
                                           String url) throws Exception {
        String html = downloadText(url, 2 * 1024 * 1024);
        // candidatos da página (href/src/data-src/srcset): PNG de
        // fundo transparente tem prioridade na mesma função, depois
        // SVG/WebP/ICO; nome precisa casar com função do app
        Map<String, List<String>> byKey = new HashMap<>();
        for (String candidate : IconCatalog.iconCandidatesFromHtml(html)) {
            String key = IconCatalog.keyForFileName(candidate);
            if (key == null) continue;
            List<String> list = byKey.get(key);
            if (list == null) {
                list = new ArrayList<>();
                byKey.put(key, list);
            }
            if (list.size() < 6) list.add(candidate);
        }
        for (List<String> list : byKey.values()) {
            list.sort(java.util.Comparator.comparingInt(
                    IconCatalog::candidatePriority));
        }
        File staging = new File(dir(host),
                "linkpage-" + uniqueSuffix() + ".tmp-install");
        deleteRecursively(staging);
        staging.mkdirs();
        List<String> keys = new ArrayList<>();
        int failed = 0;
        try {
            java.net.URL base = new java.net.URL(url);
            for (Map.Entry<String, List<String>> entry : byKey.entrySet()) {
                String key = entry.getKey();
                boolean installed = false;
                for (String href : entry.getValue()) {
                    try {
                        java.net.URL abs = new java.net.URL(base, href);
                        if (!"https".equals(abs.getProtocol())) continue;
                        String ext = FileUtil.extensionOf(abs.getPath());
                        if (!isIconExt(ext)) continue;
                        byte[] data = downloadBytes(abs.toString(),
                                IconPack.MAX_ICON_BYTES);
                        File raw = new File(staging,
                                key + ".raw." + ext);
                        try (FileOutputStream out =
                                     new FileOutputStream(raw)) {
                            out.write(data);
                            out.flush();
                            out.getFD().sync();
                        }
                        File dest = new File(staging, key + ".png");
                        String problem;
                        if ("svg".equals(ext)) {
                            String svg = new String(data,
                                    StandardCharsets.UTF_8);
                            Bitmap bmp = SvgIcon.rasterize(svg,
                                    IconPack.STANDARD_ICON_PX,
                                    AppIcons.colorFor(
                                            IconPack.glyphForKey(key)));
                            if (bmp == null) {
                                problem = "SVG recusado na validação";
                            } else {
                                try (FileOutputStream out =
                                             new FileOutputStream(dest)) {
                                    bmp.compress(
                                            Bitmap.CompressFormat.PNG,
                                            100, out);
                                    out.flush();
                                    out.getFD().sync();
                                } finally {
                                    bmp.recycle();
                                }
                                problem = validateIconFile(dest);
                            }
                        } else {
                            // PNG transparente (e WebP/ICO): valida o
                            // fundo e normaliza p/ o tamanho padrão
                            problem = writeNormalizedRasterIcon(
                                    raw, ext, dest);
                        }
                        raw.delete();
                        if (problem == null) {
                            keys.add(key);
                            installed = true;
                            break;
                        }
                        dest.delete();
                        failed++;
                    } catch (Exception e) {
                        failed++;
                    }
                }
                if (!installed && !entry.getValue().isEmpty()) {
                    // função sem candidato válido cai p/ desenho atual
                }
            }
            if (keys.isEmpty()) {
                throw new java.io.IOException("não achei ícone "
                        + "compatível nessa página (só entram PNG de "
                        + "fundo transparente, SVG, WebP ou ICO com nome "
                        + "de função do app, ex.: folder.png, "
                        + "fechar.png). Cole o link da coleção no "
                        + "Iconify para buscar o conjunto inteiro.");
            }
            String name = packNameFrom(base.getHost(), "Ícones do link");
            String id = ThemePack.makeId(name,
                    sha256Hex(url + keys.toString()));
            InstalledPack pack = registerStagedPack(host, id, name,
                    "Ícones buscados pelo link colado, só os "
                            + "relacionados às funções do app, guardados "
                            + "como PNG de fundo transparente no tamanho "
                            + "padrão.",
                    keys, staging);
            return "Ícones instalados: " + pack.name + " ("
                    + pack.keys.size() + " de "
                    + IconCatalog.ENTRIES.length
                    + " funções compatíveis achadas no link"
                    + (failed > 0 ? "; " + failed
                            + " candidato(s) recusado(s) na validação"
                            : "")
                    + "; nas faltantes fica o desenho atual). Toque "
                    + "nele em Ícones da loja.";
        } finally {
            deleteRecursively(staging);
        }
    }

    private static String downloadText(String url, long max)
            throws Exception {
        return new String(downloadBytes(url, max),
                StandardCharsets.UTF_8);
    }

    private static byte[] downloadBytes(String url, long max)
            throws Exception {
        java.net.HttpURLConnection conn =
                (java.net.HttpURLConnection) new java.net.URL(url)
                        .openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", "VictorCria");
        try {
            if (conn.getResponseCode() != 200) {
                throw new java.io.IOException("download falhou ("
                        + conn.getResponseCode() + ")");
            }
            String finalUrl = conn.getURL().toString();
            if (!finalUrl.startsWith("https://")) {
                throw new java.io.IOException(
                        "link redirecionou para fora do https");
            }
            try (InputStream in = conn.getInputStream()) {
                return readLimited(in, max);
            }
        } finally {
            conn.disconnect();
        }
    }

    /** SVG do catálogo: só https da API do Iconify, com teto. */
    private static String downloadSvg(String url) throws Exception {
        if (!IconCatalog.isAllowedDownloadUrl(url)) {
            throw new java.io.IOException("download fora do catálogo");
        }
        java.net.HttpURLConnection conn =
                (java.net.HttpURLConnection) new java.net.URL(url)
                        .openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        try {
            if (conn.getResponseCode() != 200) {
                throw new java.io.IOException("download falhou ("
                        + conn.getResponseCode() + ")");
            }
            try (InputStream in = conn.getInputStream()) {
                return new String(readLimited(in, SvgIcon.MAX_SVG_BYTES),
                        StandardCharsets.UTF_8);
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String sha256Hex(String text) throws Exception {
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder();
        for (byte b : digest) out.append(String.format("%02x", b));
        return out.toString();
    }

    /** Valida um PNG de glifo já em disco: assinatura, dimensão
     *  quadrada com teto, decodificação real pelo Android e fundo
     *  transparente sem moldura. Null = válido; senão o motivo. */
    static String validateIconFile(File file) {
        if (file == null || !file.isFile() || file.length() == 0) {
            return "arquivo vazio";
        }
        if (file.length() > IconPack.MAX_ICON_BYTES) {
            return "grande demais (teto de 256 KB por ícone)";
        }
        if (!IconPack.isPngMagic(readHead(file, 8))) {
            return "não é um PNG de verdade";
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), bounds);
        if (!IconPack.dimensionsOk(bounds.outWidth, bounds.outHeight)) {
            return "precisa ser quadrado, de " + IconPack.MIN_ICON_PX
                    + " a " + IconPack.MAX_ICON_PX + " px";
        }
        Bitmap bmp = null;
        try {
            bmp = BitmapFactory.decodeFile(file.getPath());
            if (bmp == null) return "o Android não conseguiu abrir a imagem";
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] pixels = new int[w * h];
            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
            if (!IconPack.glyphPixelsOk(pixels, w, h)) {
                return "precisa de fundo transparente, glifo solto "
                        + "sem moldura/caixinha atrás";
            }
            return null;
        } catch (Exception | OutOfMemoryError e) {
            return "o Android não conseguiu abrir a imagem";
        } finally {
            if (bmp != null) bmp.recycle();
        }
    }

    private static String uniqueName(String name) {
        Set<String> used = new HashSet<>();
        for (InstalledPack p : packs) used.add(p.name.toLowerCase(Locale.ROOT));
        return InstalledThemes.uniqueCandidate(name, used, 40);
    }

    // ---- aplicar / remover -------------------------------------------
    // Dimensão independente: aplicar/remover pacote mexe SÓ no pacote
    // em uso — tema, cores, fonte e estilo de ícones ficam intactos.

    static void applyPack(MainActivity host, InstalledPack p) {
        Appearance.installedIconPackId = p.id;
        Appearance.save(host);
    }

    static void clearPack(MainActivity host) {
        Appearance.installedIconPackId = "";
        Appearance.save(host);
    }

    /** Pacote gerado Suave/Neon: so com escolha dele. */
    static void applyGeneratedPack(MainActivity host) {
        Appearance.installedIconPackId =
                MonoIconPolicy.GENERATED_PACK_ID;
        Appearance.save(host);
        prewarmGeneratedAsync();
    }

    /** Reordena pacote na lista (↑/↓ na aba "mais ícones"): a
     *  ordem vive no registry.json, então persiste e entra no
     *  backup completo junto dos pacotes. Falha ao salvar desfaz. */
    static synchronized boolean movePack(MainActivity host,
                                         InstalledPack p, int delta)
            throws Exception {
        load(host);
        int from = -1;
        InstalledPack current = null;
        for (int i = 0; i < packs.size(); i++) {
            if (packs.get(i).id.equals(p.id)) {
                from = i;
                current = packs.get(i);
                break;
            }
        }
        int to = IconPack.movedIndex(from, delta, packs.size());
        if (current == null || from < 0 || to < 0 || to == from) return false;
        packs.remove(from);
        packs.add(to, current);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            packs.remove(to);
            packs.add(from, current);
            throw e;
        }
        return true;
    }

    /** Remove pacote; se estiver em uso, volta ao pré-instalado
     *  gerado do modo (tema atual continua como está). */
    static synchronized void removePack(MainActivity host, InstalledPack p)
            throws Exception {
        load(host);
        int index = -1;
        InstalledPack current = null;
        for (int i = 0; i < packs.size(); i++) {
            if (packs.get(i).id.equals(p.id)) {
                index = i;
                current = packs.get(i);
                break;
            }
        }
        if (current == null) return;
        packs.remove(index);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            packs.add(index, current);
            throw e;
        }
        deleteRecursively(new File(dir(host), current.id));
        clearPackCache(current.id);
        if (current.id.equals(Appearance.installedIconPackId)) clearPack(host);
    }

    // ---- desenho -------------------------------------------------------

    /**
     * Glifo deste icone do app, nesta ordem: 1) pacote instalado
     * e aplicado pelo usuario (manda em qualquer modo, como
     * sempre); 2) gerado Suave/Neon SOMENTE se ele escolheu esse
     * pacote na loja; 3) null, e o AppIcons desenha o padrao
     * monocromatico branco/preto em Canvas (sem neon).
     * bg = fundo real da superficie (0 = fundo da tela).
     */
    static Drawable drawableForGlyph(int glyph, int sizePx, int bg) {
        String packId = Appearance.installedIconPackId;
        if (appContext == null) return null;
        String key = IconPack.keyForGlyph(glyph);
        if (key == null) return null;
        Bitmap bmp;
        int avg = 0;
        boolean colorDetail = true;
        boolean preserveColors = false;
        synchronized (InstalledIconPacks.class) {
            load(appContext);
            InstalledPack pack = null;
            for (InstalledPack p : packs) {
                if (packId != null && packId.equals(p.id)) {
                    pack = p; break;
                }
            }
            if (pack != null && pack.keys.contains(key)) {
                String cacheKey = packId + "/" + key;
                if (failedCache.contains(cacheKey)) {
                    bmp = null;
                } else {
                    bmp = bitmapCache.get(cacheKey);
                    if (bmp == null || bmp.isRecycled()) {
                        bmp = decodeIcon(iconFile(appContext,
                                packId, key));
                        if (bmp == null) {
                            addFailed(cacheKey);
                        } else {
                            putBitmap(cacheKey, bmp);
                            int w = bmp.getWidth(), h = bmp.getHeight();
                            int[] pixels = new int[w * h];
                            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
                            putAvg(cacheKey,
                                    IconPack.averageColor(pixels));
                            if (IconPack.hasColorDetail(pixels)) {
                                detailCache.add(cacheKey);
                                while (detailCache.size()
                                        > SMALL_CACHE_MAX) {
                                    java.util.Iterator<String> it =
                                            detailCache.iterator();
                                    it.next();
                                    it.remove();
                                }
                            } else {
                                detailCache.remove(cacheKey);
                            }
                        }
                    }
                }
                if (bmp != null) {
                    Integer cachedAvg = avgCache.get(cacheKey);
                    avg = cachedAvg == null ? 0 : cachedAvg;
                    // sem registro (cache podado), assume detalhe:
                    // a matriz preserva o desenho em qualquer icone
                    colorDetail = detailCache.contains(cacheKey)
                            || cachedAvg == null;
                }
            } else {
                bmp = null;
            }
            if (bmp == null) {
                if (!MonoIconPolicy.useGeneratedPack(packId)) {
                    return null; // padrao monocromatico
                }
                // pacote gerado escolhido por ele na loja
                GeneratedIconSets.Set set = GeneratedIconSets.set(
                        GeneratedIconSets.setForMode(
                                Appearance.themeSource,
                                Appearance.uiMode, Ui.LIGHT));
                if (set == null
                        || generatedFailedSets.contains(set.id)) {
                    return null;
                }
                String cacheKey = "gerado:" + set.id + "/" + key;
                if (failedCache.contains(cacheKey)) return null;
                Bitmap cached = bitmapCache.get(cacheKey);
                if (cached != null && !cached.isRecycled()) {
                    bmp = cached;
                    preserveColors = true;
                } else {
                    // decode fora da UI: drawable com fallback
                    // em Canvas troca pelo PNG quando chegar
                    PackIconDrawable pending = new PackIconDrawable(
                            null, 0, bg, true, true, glyph);
                    pending.setBounds(0, 0, sizePx, sizePx);
                    requestGenerated(set, key, cacheKey, pending);
                    return pending;
                }
            }
        }
        PackIconDrawable d = new PackIconDrawable(bmp, avg, bg,
                colorDetail, preserveColors, glyph);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    /** Enfileira o decode de um icone gerado (dedupe por
     *  chave: quem pede depois entra na mesma espera). */
    private static void requestGenerated(
            GeneratedIconSets.Set set, String key,
            String cacheKey, PackIconDrawable drawable) {
        final int generation = cacheGeneration;
        synchronized (InstalledIconPacks.class) {
            java.util.List<java.lang.ref.WeakReference<
                    PackIconDrawable>> waiting =
                    generatedWaiting.get(cacheKey);
            if (waiting != null) {
                waiting.add(new java.lang.ref.WeakReference<>(
                        drawable));
                return;
            }
            waiting = new ArrayList<>();
            waiting.add(new java.lang.ref.WeakReference<>(drawable));
            generatedWaiting.put(cacheKey, waiting);
        }
        try {
            generatedPool.execute(() -> {
                Bitmap bmp = null;
                Map<String, byte[]> pngs = loadGeneratedPngs(set);
                byte[] png = pngs == null ? null : pngs.get(key);
                if (png != null) {
                    bmp = decodeIconBytes(png);
                    if (bmp != null && !generatedPixelsOk(bmp)) {
                        bmp.recycle();
                        bmp = null;
                    }
                }
                java.util.List<java.lang.ref.WeakReference<
                        PackIconDrawable>> waiting;
                synchronized (InstalledIconPacks.class) {
                    waiting = generatedWaiting.remove(cacheKey);
                    if (bmp != null
                            && generation == cacheGeneration) {
                        putBitmap(cacheKey, bmp);
                    } else if (bmp == null) {
                        addFailed(cacheKey);
                    }
                }
                if (bmp == null || waiting == null) return;
                final Bitmap ready = bmp;
                mainHandler().post(() -> {
                    for (java.lang.ref.WeakReference<
                            PackIconDrawable> ref : waiting) {
                        PackIconDrawable d = ref.get();
                        if (d != null) d.setBitmap(ready);
                    }
                });
            });
        } catch (RuntimeException e) {
            synchronized (InstalledIconPacks.class) {
                generatedWaiting.remove(cacheKey);
            }
        }
    }

    /** PNGs do asset gerado (base64 -> .vcicones validado pelo
     *  manifesto: nome, 76 funcoes do catalogo, so PNG chapado
     *  192x192 dentro dos tetos). Os dois conjuntos ficam
     *  em cache; conjunto ilegivel fica marcado e nao e relido
     *  a cada icone. */
    private static Map<String, byte[]> loadGeneratedPngs(
            GeneratedIconSets.Set set) {
        synchronized (InstalledIconPacks.class) {
            Map<String, byte[]> cached =
                    generatedPngsBySet.get(set.id);
            if (cached != null) return cached;
            if (generatedFailedSets.contains(set.id)) return null;
        }
        // leitura/base64/unzip/validacao SEM segurar a trava
        // da classe (a UI nao espera atras do unzip)
        try {
            byte[] zipBytes;
            try (InputStream in = appContext.getAssets()
                    .open(set.asset)) {
                String b64 = new String(
                        readAll(in, 8L * 1024 * 1024),
                        StandardCharsets.UTF_8);
                zipBytes = android.util.Base64.decode(b64,
                        android.util.Base64.DEFAULT);
            }
            if (zipBytes.length > IconPack.MAX_PACK_BYTES) {
                throw new java.io.IOException("gerado grande demais");
            }
            Map<String, byte[]> pngs = new HashMap<>();
            String manifest = null;
            long total = 0;
            try (java.util.zip.ZipInputStream zip =
                         new java.util.zip.ZipInputStream(
                                 new java.io.ByteArrayInputStream(
                                         zipBytes))) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (!IconPack.isIconPackEntry(name)) {
                        throw new java.io.IOException(
                                "arquivo inesperado no gerado: " + name);
                    }
                    if (name.equals("icones.json")) {
                        if (manifest != null) {
                            throw new java.io.IOException(
                                    "manifesto duplicado no gerado");
                        }
                        manifest = new String(readAll(zip,
                                IconPack.MAX_JSON_BYTES),
                                StandardCharsets.UTF_8);
                        continue;
                    }
                    String key = name.substring(0, name.length() - 4);
                    if (IconPack.glyphForKey(key) < 0
                            || pngs.containsKey(key)) {
                        throw new java.io.IOException(
                                "funcao inesperada no gerado: " + key);
                    }
                    byte[] png = readAll(zip,
                            IconPack.MAX_ICON_BYTES);
                    total += png.length;
                    if (total > IconPack.MAX_TOTAL_ICON_BYTES
                            || !IconPack.isPngMagic(
                                    java.util.Arrays.copyOf(png,
                                            Math.min(8, png.length)))) {
                        throw new java.io.IOException(
                                "icone gerado invalido: " + key);
                    }
                    pngs.put(key, png);
                }
            }
            IconPack.Parsed parsed = IconPack.parse(manifest);
            if (parsed == null || !set.label.equals(parsed.name)
                    || pngs.size() != GeneratedIconSets.ICON_COUNT
                    || parsed.icons.size()
                            != GeneratedIconSets.ICON_COUNT) {
                throw new java.io.IOException("gerado incompleto");
            }
            for (IconCatalog.Entry e : IconCatalog.ENTRIES) {
                if (!pngs.containsKey(e.key)
                        || !parsed.icons.containsKey(e.key)) {
                    throw new java.io.IOException(
                            "gerado sem a funcao " + e.key);
                }
            }
            synchronized (InstalledIconPacks.class) {
                generatedPngsBySet.put(set.id, pngs);
            }
            return pngs;
        } catch (Exception | OutOfMemoryError e) {
            synchronized (InstalledIconPacks.class) {
                generatedFailedSets.add(set.id);
                generatedPngsBySet.remove(set.id);
            }
            return null;
        }
    }

    /** Icone gerado: 192x192 exato e glifo solto com fundo
     *  transparente (mesma regra glyphPixelsOk das folhas). */
    private static boolean generatedPixelsOk(Bitmap bmp) {
        if (bmp.getWidth() != IconPack.STANDARD_ICON_PX
                || bmp.getHeight() != IconPack.STANDARD_ICON_PX) {
            return false;
        }
        int w = bmp.getWidth(), h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
        return IconPack.glyphPixelsOk(pixels, w, h);
    }

    private static Bitmap decodeIconBytes(byte[] png) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(png, 0, png.length, bounds);
            if (!IconPack.dimensionsOk(bounds.outWidth,
                    bounds.outHeight)) {
                return null;
            }
            return BitmapFactory.decodeByteArray(png, 0, png.length);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    private static Bitmap decodeIcon(File file) {
        try {
            if (!file.isFile() || file.length() > IconPack.MAX_ICON_BYTES) {
                return null;
            }
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), bounds);
            if (!IconPack.dimensionsOk(bounds.outWidth, bounds.outHeight)) {
                return null;
            }
            // decode ja no tamanho de uso (<=320px): 512x512 +
            // getPixels integral na UI a cada glyph novo travava
            BitmapFactory.Options opts = new BitmapFactory.Options();
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight)
                    / (sample * 2) >= 160) {
                sample *= 2;
            }
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(file.getPath(), opts);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    /** Glifo do pacote solto, sem moldura: cores próprias do pacote,
     *  com resgate de legibilidade contra o fundo real da superfície
     *  (tinge pela forma/alpha quando sumiria) e respeito aos estilos
     *  monocromáticos da loja. Nunca desenha caixinha atrás. */
    private static final class PackIconDrawable extends Drawable {
        private volatile Bitmap bitmap;
        private final int glyph;
        private final int avgColor;
        private final int bg;
        private final boolean colorDetail;
        /** Pre-instalado gerado: cores do desenho intactas, sem
         *  resgate/mono (foi desenhado para o modo ativo). */
        private final boolean preserveColors;
        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private int alpha = 255;
        private ColorFilter filter;

        PackIconDrawable(Bitmap bitmap, int avgColor, int bg,
                         boolean colorDetail, boolean preserveColors,
                         int glyph) {
            this.bitmap = bitmap;
            this.avgColor = avgColor;
            this.bg = bg;
            this.colorDetail = colorDetail;
            this.preserveColors = preserveColors;
            this.glyph = glyph;
        }

        /** PNG gerado chegou do decode fora da UI: troca o
         *  fallback em Canvas sem reconstruir a tela. */
        void setBitmap(Bitmap bmp) {
            bitmap = bmp;
            invalidateSelf();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            int s = Math.min(b.width(), b.height());
            if (s <= 0) return;
            int x = b.left + (b.width() - s) / 2;
            int y = b.top + (b.height() - s) / 2;
            Bitmap bmp = bitmap;
            if (bmp == null || bmp.isRecycled()) {
                // aguardando decode fora da UI: glifo desenhado
                // do modo no lugar, nunca icone invisivel
                int save = canvas.save();
                canvas.translate(x, y);
                AppIcons.drawBuiltIn(canvas, glyph, s, alpha,
                        bg != 0 ? bg : AppIcons.effectiveBg());
                canvas.restoreToCount(save);
                return;
            }
            paint.setAlpha(alpha);
            paint.setColorFilter(filter != null ? filter : tintFilter());
            canvas.drawBitmap(bmp, null,
                    new Rect(x, y, x + s, y + s), paint);
        }

        private ColorFilter tintFilter() {
            if (preserveColors) return null;
            int surface = bg != 0 ? bg : AppIcons.effectiveBg();
            int style = Appearance.iconStyle;
            if (style == Appearance.ICON_MONO
                    || style == Appearance.ICON_MONO_BLACK) {
                // monocromático: com desenho interno, a tinta
                // segue a luminância (motivo claro continua
                // claro); glifo de uma cor só tinge pela forma
                int tint = Ui.TEXT;
                return colorDetail
                        ? new ColorMatrixColorFilter(new ColorMatrix(
                                IconPack.monoMatrix(tint)))
                        : new PorterDuffColorFilter(tint,
                                PorterDuff.Mode.SRC_IN);
            }
            if (IconPack.needsTint(avgColor, surface)) {
                // cor média sumiria nesta superfície: ícone com
                // motivo clareia/escurece por matriz preservando
                // o desenho (achatar apagou o pincel da Loja de
                // temas e deixou só o quadrado roxo); glifo de
                // uma cor só tinge pela forma até contrastar
                if (colorDetail) {
                    return new ColorMatrixColorFilter(
                            new ColorMatrix(IconPack.rescueMatrix(
                                    avgColor, surface)));
                }
                return new PorterDuffColorFilter(
                        IconPack.readableTint(avgColor, surface),
                        PorterDuff.Mode.SRC_IN);
            }
            return null;
        }

        @Override public void setAlpha(int a) { alpha = a; }
        @Override public void setColorFilter(ColorFilter cf) { filter = cf; }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---- download online -----------------------------------------------

    /** Baixa pacote https com teto e instala pelo mesmo fluxo
     *  validado do seletor. A página do site não é tocada: quem chama
     *  (SocialBrowser) só desvia o download, sem recarregar nada. */
    static String downloadAndInstall(MainActivity host, String url,
                                     String suggestedName) throws Exception {
        rememberContext(host);
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("https://")) {
            throw new java.io.IOException("download só por https");
        }
        File d = dir(host);
        d.mkdirs();
        File tmp = new File(d, "download-" + uniqueSuffix() + ".tmp-install");
        tmp.delete();
        String name = suggestedName;
        if (name != null && name.toLowerCase(Locale.ROOT).contains("filename")) {
            name = fileNameFromDisposition(name);
        }
        try {
            String current = url;
            for (int hop = 0; hop <= 5; hop++) {
                java.net.HttpURLConnection conn =
                        (java.net.HttpURLConnection) new java.net.URL(current)
                                .openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String location = conn.getHeaderField("Location");
                    conn.disconnect();
                    if (location == null || hop == 5) {
                        throw new java.io.IOException("download sem destino");
                    }
                    current = new java.net.URL(
                            new java.net.URL(current), location).toString();
                    if (!current.toLowerCase(Locale.ROOT).startsWith("https://")) {
                        throw new java.io.IOException("download só por https");
                    }
                    continue;
                }
                if (code != 200) {
                    conn.disconnect();
                    throw new java.io.IOException("download falhou (" + code + ")");
                }
                if (name == null || name.isEmpty()) {
                    name = fileNameFromDisposition(
                            conn.getHeaderField("Content-Disposition"));
                }
                if (name == null || name.isEmpty()) {
                    name = fileNameFromUrl(current);
                }
                try (InputStream in = conn.getInputStream()) {
                    FileUtil.copyLimitedToFile(in, tmp,
                            IconPack.MAX_PACK_BYTES, null);
                } finally {
                    conn.disconnect();
                }
                break;
            }
            if (name == null || name.isEmpty()) name = "icones.vcicones";
            if (!ThemePack.isZipMagic(readHead(tmp, 4))) {
                throw new java.io.IOException(
                        "o arquivo baixado não é um pacote de ícones");
            }
            String ext = FileUtil.extensionOf(name);
            if (!"vcicones".equals(ext) && !"zip".equals(ext)) {
                name = name + ".vcicones";
            }
            return installDownloaded(host, tmp, name);
        } finally {
            tmp.delete();
        }
    }

    static boolean looksLikeIconDownload(String url, String disposition,
                                         String mime) {
        return IconPack.looksLikeIconDownload(url, disposition, mime);
    }

    /** ZIP baixado pelo caminho das fontes é pacote de ícones?
     *  (icones.json dentro — o conteúdo manda, não a extensão.) */
    static boolean isIconPackZip(File tmp) {
        return manifestPrefix(zipEntryNames(tmp)) != null;
    }

    private static String fileNameFromDisposition(String disposition) {
        if (disposition == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?",
                java.util.regex.Pattern.CASE_INSENSITIVE).matcher(disposition);
        if (!m.find()) return null;
        try {
            return java.net.URLDecoder.decode(m.group(1).trim(), "UTF-8");
        } catch (Exception e) {
            return m.group(1).trim();
        }
    }

    private static String fileNameFromUrl(String url) {
        try {
            String path = new java.net.URL(url).getPath();
            int slash = path.lastIndexOf('/');
            String name = slash >= 0 ? path.substring(slash + 1) : path;
            return java.net.URLDecoder.decode(name, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readHead(File f, int n) {
        byte[] head = new byte[n];
        try (FileInputStream in = new FileInputStream(f)) {
            int read = 0;
            while (read < n) {
                int r = in.read(head, read, n - read);
                if (r < 0) return new byte[0];
                read += r;
            }
        } catch (Exception e) {
            return new byte[0];
        }
        return head;
    }

    private static byte[] readLimited(InputStream in, long max)
            throws Exception {
        try (InputStream closeMe = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = closeMe.read(buf)) != -1) {
                total += n;
                if (total > max) {
                    throw new java.io.IOException("arquivo grande demais");
                }
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        f.delete();
    }
}
