package com.victor.victorcria;

import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Temas e fontes instalados pelo usuário (botão "+ fontes" da loja).
 * Vivem em filesDir/installed-themes/ (registry.json + <id>.ttf/.otf),
 * entram no backup completo (pasta themes/ do ZIP) e voltam na
 * restauração. Instalação é transacional: valida tudo num temporário
 * antes de mexer no registro/aparência — arquivo inválido, corrompido
 * ou grande demais é recusado sem tocar em nada.
 */
final class InstalledThemes {
    private InstalledThemes() { }

    static final String DIR = "installed-themes";
    static final String GOOGLE_FONTS_URL = "https://fonts.google.com/";

    static final class InstalledFont {
        String id, name, file;
    }

    static final class InstalledPreset {
        String id, name, desc, bg, surface, accent, fontId;
        int shape, icon, font, folder, transition, backdrop;
        boolean clock;
    }

    private static List<InstalledFont> fonts;
    private static List<InstalledPreset> presets;
    private static final java.util.Map<String, Typeface[]> typefaceCache =
            new java.util.HashMap<>();

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), DIR);
    }

    static synchronized List<InstalledFont> fonts(Context ctx) {
        load(ctx);
        return new ArrayList<>(fonts);
    }

    static synchronized List<InstalledPreset> presets(Context ctx) {
        load(ctx);
        return new ArrayList<>(presets);
    }

    static synchronized InstalledFont fontById(Context ctx, String id) {
        if (id == null || id.isEmpty()) return null;
        load(ctx);
        for (InstalledFont f : fonts) if (id.equals(f.id)) return f;
        return null;
    }

    static synchronized InstalledPreset presetById(Context ctx, String id) {
        if (id == null || id.isEmpty()) return null;
        load(ctx);
        for (InstalledPreset p : presets) if (id.equals(p.id)) return p;
        return null;
    }

    /** Força reler o registro (após restaurar backup). */
    static synchronized void invalidate() {
        fonts = null;
        presets = null;
        typefaceCache.clear();
    }

    /** Staging único por instalação: downloads/instalações em
     *  paralelo nunca apagam o temporário um do outro. */
    private static File stagingFile(Context ctx, String prefix) {
        File d = dir(ctx);
        d.mkdirs();
        return new File(d, prefix + "-" + java.util.UUID.randomUUID()
                + ".tmp-install");
    }

    private static synchronized void load(Context ctx) {
        if (fonts != null && presets != null) return;
        fonts = new ArrayList<>();
        presets = new ArrayList<>();
        File registry = new File(dir(ctx), "registry.json");
        if (!registry.isFile() || registry.length() > ThemePack.MAX_JSON_BYTES) {
            return;
        }
        try {
            String text = new String(readAll(registry),
                    StandardCharsets.UTF_8);
            org.json.JSONObject root = new org.json.JSONObject(text);
            org.json.JSONArray fa = root.optJSONArray("fonts");
            if (fa != null) for (int i = 0; i < fa.length()
                    && fonts.size() < ThemePack.MAX_INSTALLED_FONTS; i++) {
                org.json.JSONObject o = fa.optJSONObject(i);
                if (o == null) continue;
                InstalledFont f = new InstalledFont();
                f.id = o.optString("id", "");
                f.name = ThemePack.cleanName(o.optString("name", ""), 40);
                f.file = o.optString("file", "");
                // registro adulterado não aponta para fora da pasta
                if (!ThemePack.isSafeId(f.id) || f.name == null
                        || !FileUtil.isSafeFlatFileName(f.file)
                        || !ThemePack.isFontExtension(
                                FileUtil.extensionOf(f.file))) continue;
                if (new File(dir(ctx), f.file).isFile()) fonts.add(f);
            }
            org.json.JSONArray pa = root.optJSONArray("presets");
            if (pa != null) for (int i = 0; i < pa.length()
                    && presets.size() < ThemePack.MAX_INSTALLED_PRESETS; i++) {
                org.json.JSONObject o = pa.optJSONObject(i);
                if (o == null) continue;
                InstalledPreset p = new InstalledPreset();
                p.id = o.optString("id", "");
                p.name = ThemePack.cleanName(o.optString("name", ""), 40);
                p.desc = ThemePack.cleanName(o.optString("desc", ""), 120);
                p.shape = o.optInt("shape", -1);
                p.icon = o.optInt("icon", -1);
                p.font = o.optInt("font", -1);
                p.folder = o.optInt("folder", -1);
                p.transition = o.optInt("transition", -1);
                p.backdrop = o.optInt("backdrop", -1);
                p.clock = o.optBoolean("clock", false);
                p.bg = o.optString("bg", "");
                p.surface = o.optString("surface", "");
                p.accent = o.optString("accent", "");
                p.fontId = o.optString("fontId", "");
                if (!ThemePack.isSafeId(p.id) || p.name == null
                        || p.shape < 0 || p.shape > 2
                        || p.icon < 0 || p.icon > 13
                        || p.font < 0 || p.font > 9
                        || p.folder < 0 || p.folder > 3
                        || p.transition < 0 || p.transition > 12
                        || p.backdrop < 0 || p.backdrop > 7
                        || !ThemePack.isColor(p.bg)
                        || !ThemePack.isColor(p.surface)
                        || !ThemePack.isColor(p.accent)) continue;
                if (p.desc == null) p.desc = "Tema instalado do celular.";
                if (!p.fontId.isEmpty() && fontByIdLoaded(p.fontId) == null) {
                    p.fontId = ""; // fonte sumiu: preset cai p/ fonte numérica
                }
                presets.add(p);
            }
        } catch (Exception ignored) {
            // registro corrompido: loja abre sem instalados, app não trava
            fonts = new ArrayList<>();
            presets = new ArrayList<>();
        }
    }

    private static InstalledFont fontByIdLoaded(String id) {
        for (InstalledFont f : fonts) if (id.equals(f.id)) return f;
        return null;
    }

    private static synchronized void saveRegistry(Context ctx) throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        org.json.JSONArray fa = new org.json.JSONArray();
        for (InstalledFont f : fonts) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", f.id); o.put("name", f.name); o.put("file", f.file);
            fa.put(o);
        }
        root.put("fonts", fa);
        org.json.JSONArray pa = new org.json.JSONArray();
        for (InstalledPreset p : presets) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", p.id); o.put("name", p.name); o.put("desc", p.desc);
            o.put("shape", p.shape); o.put("icon", p.icon);
            o.put("font", p.font); o.put("folder", p.folder);
            o.put("transition", p.transition); o.put("backdrop", p.backdrop);
            o.put("clock", p.clock);
            o.put("bg", p.bg); o.put("surface", p.surface);
            o.put("accent", p.accent); o.put("fontId", p.fontId);
            pa.put(o);
        }
        root.put("presets", pa);
        File d = dir(ctx);
        d.mkdirs();
        File tmp = stagingFile(ctx, "registry.json");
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

    /** Instala fonte (.ttf/.otf), tema JSON (.json/.vctema) ou pacote
     *  ZIP (tema.json + fonte opcional). Devolve mensagem de sucesso;
     *  lança com motivo legível sem ter tocado em nada. */
    static synchronized String install(MainActivity host, Uri uri)
            throws Exception {
        String display = host.displayName(uri);
        String ext = FileUtil.extensionOf(display == null ? "" : display);
        File tmp = stagingFile(host, "install");
        try {
            try (InputStream in = host.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException(
                        "sem acesso ao arquivo escolhido");
                FileUtil.copyLimitedToFile(in, tmp,
                        ThemePack.MAX_PACK_BYTES, null);
            }
            return installFile(host, tmp, display, ext);
        } finally {
            tmp.delete();
        }
    }

    /** Mesmo fluxo para arquivo já baixado dentro do app (online). */
    static synchronized String installDownloaded(MainActivity host, File file,
                                                 String displayName)
            throws Exception {
        String ext = FileUtil.extensionOf(displayName == null ? "" : displayName);
        return installFile(host, file, displayName, ext);
    }

    /** ZIP qualquer (pasta de entrada): fareja o conteúdo e
     *  delega — tema, ícones ou fontes. */
    static String installZipSmart(MainActivity host, File tmp,
                                  String display) throws Exception {
        byte[] head = readHead(tmp);
        if (ThemePack.isZipMagic(head)) {
            if (InstalledIconPacks.isIconPackZip(tmp)) {
                return InstalledIconPacks.installDownloaded(
                        host, tmp, "icones.vcicones");
            }
            return isThemeZip(tmp)
                    ? installDownloaded(host, tmp, "tema.zip")
                    : installFontsFromZip(host, tmp);
        }
        return installDownloaded(host, tmp, display);
    }

    private static String installFile(MainActivity host, File tmp,
                                      String display, String ext)
            throws Exception {
        load(host);
        if (tmp.length() == 0) {
            throw new java.io.IOException("arquivo vazio");
        }
        if (ThemePack.isFontExtension(ext)) {
            InstalledFont f = installFont(host, tmp, display, ext);
            return "Fonte instalada: " + f.name
                    + ". Ela já aparece na dimensão Fonte da loja.";
        }
        if ("json".equals(ext) || "vctema".equals(ext)) {
            if (tmp.length() > ThemePack.MAX_JSON_BYTES) {
                throw new java.io.IOException("pacote de tema grande demais");
            }
            String json = new String(readAll(tmp), StandardCharsets.UTF_8);
            ThemePack.Parsed parsed = ThemePack.parse(json);
            if (parsed == null) {
                throw new java.io.IOException(
                        "esse arquivo não é um tema do VICTOR CRIA válido");
            }
            InstalledPreset p = addPreset(host, parsed, "",
                    FileUtil.sha256Hex(tmp));
            return "Tema instalado: " + p.name
                    + ". Ele já aparece nos temas prontos da loja.";
        }
        if ("zip".equals(ext)) {
            return installZip(host, tmp);
        }
        throw new java.io.IOException(
                "formato não aceito: escolha fonte .ttf/.otf ou tema "
                        + ".vctema/.json/.zip");
    }

    private static String installZip(MainActivity host, File tmp)
            throws Exception {
        File fontTmp = null;
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.List<ZipEntry> entries = new java.util.ArrayList<>();
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()
                        || !ThemePack.isThemeZipEntry(e.getName())) {
                    throw new java.io.IOException(
                            "pacote com arquivo não permitido: " + e.getName());
                }
                entries.add(e);
            }
            ZipEntry jsonEntry = null;
            ZipEntry fontEntry = null;
            for (ZipEntry e : entries) {
                String lower = e.getName().toLowerCase(Locale.ROOT);
                if (lower.equals("tema.json")) {
                    if (jsonEntry != null) throw new java.io.IOException(
                            "pacote com tema.json duplicado");
                    jsonEntry = e;
                } else {
                    if (fontEntry != null) throw new java.io.IOException(
                            "pacote com mais de uma fonte");
                    fontEntry = e;
                }
            }
            if (jsonEntry == null) {
                throw new java.io.IOException("pacote sem tema.json");
            }
            if (jsonEntry.getSize() < 0
                    || jsonEntry.getSize() > ThemePack.MAX_JSON_BYTES) {
                throw new java.io.IOException("tema.json grande demais");
            }
            String json;
            try (InputStream in = zip.getInputStream(jsonEntry)) {
                json = new String(readLimited(in, ThemePack.MAX_JSON_BYTES),
                        StandardCharsets.UTF_8);
            }
            ThemePack.Parsed parsed = ThemePack.parse(json);
            if (parsed == null) {
                throw new java.io.IOException(
                        "tema.json não é um tema do VICTOR CRIA válido");
            }
            String fontId = "";
            InstalledFont installedFont = null;
            boolean fontWasNew = false;
            if (fontEntry != null) {
                if (fontEntry.getSize() < 0
                        || fontEntry.getSize() > ThemePack.MAX_FONT_BYTES) {
                    throw new java.io.IOException("fonte do pacote grande demais");
                }
                fontTmp = stagingFile(host, "font");
                try (InputStream in = zip.getInputStream(fontEntry)) {
                    FileUtil.copyLimitedToFile(in, fontTmp,
                            ThemePack.MAX_FONT_BYTES, null);
                }
                String fontExt = FileUtil.extensionOf(fontEntry.getName());
                java.util.Set<String> fontIdsBefore = new java.util.HashSet<>();
                synchronized (InstalledThemes.class) {
                    load(host);
                    for (InstalledFont f0 : fonts) fontIdsBefore.add(f0.id);
                }
                installedFont = installFont(host, fontTmp,
                        parsed.name + "." + fontExt, fontExt);
                fontId = installedFont.id;
                fontWasNew = !fontIdsBefore.contains(fontId);
            }
            InstalledPreset p;
            try {
                p = addPreset(host, parsed, fontId, FileUtil.sha256Hex(tmp));
            } catch (Exception e) {
                // transacional: preset falhou, fonte nova do pacote sai
                if (fontWasNew && installedFont != null) {
                    rollbackFont(host, installedFont);
                }
                throw e;
            }
            if (fontWasNew && installedFont != null
                    && !fontId.equals(p.fontId)) {
                // preset já existia sem esta fonte: não deixa órfã
                rollbackFont(host, installedFont);
            }
            return "Tema instalado: " + p.name
                    + (fontId.isEmpty() ? "" : " (com a fonte do pacote)")
                    + ". Ele já aparece nos temas prontos da loja.";
        } finally {
            if (fontTmp != null) fontTmp.delete();
        }
    }

    /** Desfaz fonte recém-instalada (rollback de pacote). */
    private static synchronized void rollbackFont(MainActivity host,
                                                  InstalledFont f) {
        load(host);
        InstalledFont current = fontByIdLoaded(f.id);
        if (current == null) return;
        fonts.remove(current);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            fonts.add(current);
            return;
        }
        new File(dir(host), current.file).delete();
        typefaceCache.remove(current.id);
    }

    private static synchronized InstalledFont installFont(MainActivity host, File tmp,
                                             String display, String ext)
            throws Exception {
        if (tmp.length() > ThemePack.MAX_FONT_BYTES) {
            throw new java.io.IOException("fonte grande demais (teto de 12 MB)");
        }
        if (tmp.length() < 1024) {
            throw new java.io.IOException("arquivo pequeno demais para ser fonte");
        }
        byte[] head = new byte[4];
        try (FileInputStream in = new FileInputStream(tmp)) {
            if (in.read(head) != 4 || !ThemePack.isFontMagic(head)) {
                throw new java.io.IOException(
                        "esse arquivo não é uma fonte .ttf/.otf válida");
            }
        }
        // o Android precisa conseguir abrir a fonte de verdade
        if (loadTypefaceFile(tmp, false) == null) {
            throw new java.io.IOException(
                    "o Android não conseguiu abrir essa fonte");
        }
        String name = ThemePack.nameFromFileName(display);
        if (name == null) name = "Fonte instalada";
        String id = ThemePack.makeId(name, FileUtil.sha256Hex(tmp));
        InstalledFont existing = fontByIdLoaded(id);
        if (existing != null) return existing; // mesma fonte: já instalada
        if (fonts.size() >= ThemePack.MAX_INSTALLED_FONTS) {
            throw new java.io.IOException("limite de fontes instaladas ("
                    + ThemePack.MAX_INSTALLED_FONTS + "); remova uma antes");
        }
        InstalledFont f = new InstalledFont();
        f.id = id;
        f.name = uniqueName(name, true);
        f.file = id + "." + ext;
        File dest = new File(dir(host), f.file);
        File staged = stagingFile(host, f.file);
        try (InputStream in = new FileInputStream(tmp)) {
            FileUtil.copyLimitedToFile(in, staged,
                    ThemePack.MAX_FONT_BYTES, null);
        }
        try {
            FileUtil.atomicReplace(staged, dest);
            fonts.add(f);
            saveRegistry(host);
        } catch (Exception e) {
            fonts.remove(f);
            dest.delete();
            staged.delete();
            throw e;
        }
        return f;
    }

    private static synchronized InstalledPreset addPreset(MainActivity host,
                                             ThemePack.Parsed parsed,
                                             String fontId, String sha)
            throws Exception {
        String id = ThemePack.makeId(parsed.name, sha);
        for (InstalledPreset p : presets) {
            if (id.equals(p.id)) return p; // mesmo pacote: já instalado
        }
        if (presets.size() >= ThemePack.MAX_INSTALLED_PRESETS) {
            throw new java.io.IOException("limite de temas instalados ("
                    + ThemePack.MAX_INSTALLED_PRESETS + "); remova um antes");
        }
        InstalledPreset p = new InstalledPreset();
        p.id = id;
        p.name = uniqueName(parsed.name, false);
        p.desc = parsed.desc;
        p.shape = parsed.shape; p.icon = parsed.icon; p.font = parsed.font;
        p.folder = parsed.folder; p.transition = parsed.transition;
        p.backdrop = parsed.backdrop; p.clock = parsed.clock;
        p.bg = parsed.bg; p.surface = parsed.surface; p.accent = parsed.accent;
        p.fontId = fontId == null ? "" : fontId;
        presets.add(p);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            presets.remove(p);
            throw e;
        }
        return p;
    }

    private static String uniqueName(String name, boolean font) {
        java.util.Set<String> used = new java.util.HashSet<>();
        if (font) {
            for (InstalledFont f : fonts) used.add(f.name.toLowerCase(Locale.ROOT));
        } else {
            for (InstalledPreset p : presets) used.add(p.name.toLowerCase(Locale.ROOT));
            for (Appearance.Preset p : Appearance.PRESETS) {
                used.add(p.name.toLowerCase(Locale.ROOT));
            }
        }
        return uniqueCandidate(name, used, 40);
    }

    /** Nome único com teto: trunca a base antes do sufixo, senão
     *  "Nome bem longo… 2" passava do limite de 40. Puro/testável. */
    static String uniqueCandidate(String name,
                                  java.util.Set<String> usedLower,
                                  int maxLen) {
        String base = name == null ? "" : name.trim();
        if (base.length() > maxLen) base = base.substring(0, maxLen).trim();
        if (!usedLower.contains(base.toLowerCase(Locale.ROOT))) return base;
        for (int i = 2; i < 100; i++) {
            String suffix = " " + i;
            String trimmed = base;
            if (trimmed.length() + suffix.length() > maxLen) {
                trimmed = trimmed.substring(0,
                        Math.max(0, maxLen - suffix.length())).trim();
            }
            String candidate = trimmed + suffix;
            if (!usedLower.contains(candidate.toLowerCase(Locale.ROOT))) {
                return candidate;
            }
        }
        return base;
    }

    // ---- aplicar / remover -------------------------------------------

    static void applyPreset(MainActivity host, InstalledPreset p) {
        Appearance.shape = p.shape;
        Appearance.iconStyle = Appearance.ICON_CURRENT;
        Appearance.font = p.font;
        Appearance.installedFontId = p.fontId == null ? "" : p.fontId;
        Appearance.folder = p.folder;
        Appearance.transition = p.transition;
        Appearance.backdrop = p.backdrop;
        Appearance.splashClock = p.clock ? 1 : 0;
        Appearance.preset = -1;
        Appearance.readyThemeGrading = true;
        Appearance.installedPresetId = p.id;
        // installedIconPackId fica: pacote de ícones é dimensão
        // independente e combina com o tema que acabou de aplicar
        if (Appearance.backdrop != Appearance.BACKDROP_CURRENT) {
            ThemePhotoController.deactivateBackgroundImage(host);
        }
        Appearance.save(host);
        host.saveTheme(p.bg, p.surface, p.accent);
    }

    /** Remove fonte; se estiver em uso, volta para a fonte do sistema. */
    static synchronized void removeFont(MainActivity host, InstalledFont f)
            throws Exception {
        load(host);
        // remove por ID na lista vigente (objeto de lista antiga
        // não removia o item atual)
        int index = -1;
        InstalledFont current = null;
        for (int i = 0; i < fonts.size(); i++) {
            if (fonts.get(i).id.equals(f.id)) {
                index = i;
                current = fonts.get(i);
                break;
            }
        }
        if (current == null) return;
        fonts.remove(index);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            fonts.add(index, current);
            throw e;
        }
        new File(dir(host), current.file).delete();
        typefaceCache.remove(current.id);
        if (current.id.equals(Appearance.installedFontId)) {
            Appearance.installedFontId = "";
            Appearance.font = Appearance.FONT_SYSTEM;
            Appearance.installedPresetId = "";
            Appearance.save(host);
        }
    }

    /** Remove tema; se estiver aplicado, mantém o visual atual como
     *  mescla manual (nada muda na tela, só some da loja). */
    static synchronized void removePreset(MainActivity host, InstalledPreset p)
            throws Exception {
        load(host);
        int index = -1;
        InstalledPreset current = null;
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).id.equals(p.id)) {
                index = i;
                current = presets.get(i);
                break;
            }
        }
        if (current == null) return;
        presets.remove(index);
        try {
            saveRegistry(host);
        } catch (Exception e) {
            presets.add(index, current);
            throw e;
        }
        if (current.id.equals(Appearance.installedPresetId)) {
            Appearance.installedPresetId = "";
            Appearance.save(host);
        }
    }

    // ---- typeface ------------------------------------------------------

    static Typeface typeface(Context ctx, String fontId, boolean bold) {
        InstalledFont f = fontById(ctx, fontId);
        if (f == null) return null;
        synchronized (InstalledThemes.class) {
            Typeface[] slots = typefaceCache.get(fontId);
            if (slots == null) {
                slots = new Typeface[2];
                typefaceCache.put(fontId, slots);
            }
            int slot = bold ? 1 : 0;
            if (slots[slot] == null) {
                slots[slot] = loadTypefaceFile(new File(dir(ctx), f.file), bold);
                if (slots[slot] == null) slots[slot] = Typeface.DEFAULT;
            }
            return slots[slot] == Typeface.DEFAULT ? null : slots[slot];
        }
    }

    private static Typeface loadTypefaceFile(File file, boolean bold) {
        try {
            Typeface tf = new Typeface.Builder(file)
                    .setFontVariationSettings(bold ? "'wght' 700" : "'wght' 400")
                    .build();
            if (tf != null) return tf;
        } catch (Exception ignored) { }
        try {
            Typeface base = Typeface.createFromFile(file);
            if (base == null) return null;
            return bold ? Typeface.create(base, Typeface.BOLD) : base;
        } catch (Exception ignored) {
            return null;
        }
    }


    /**
     * Link colado de site de fontes: baixa e instala pelo app.
     * Arquivo direto (.ttf/.otf/.zip) vai pelo fluxo validado;
     * página do Google Fonts vira o download da família; página
     * comum é lida e só entram fontes .ttf/.otf/.zip ligadas nela.
     */
    static String installFromLink(MainActivity host, String rawUrl)
            throws Exception {
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (!url.startsWith("https://")) {
            throw new java.io.IOException(
                    "cole um link https de site de fontes");
        }
        String lower = url.toLowerCase(Locale.ROOT);
        String path = lower.split("[?#]")[0];
        if (path.endsWith(".ttf") || path.endsWith(".otf")
                || path.endsWith(".zip")
                || lower.contains("/download")) {
            return downloadAndInstall(host, url, null);
        }
        java.util.regex.Matcher gf = java.util.regex.Pattern.compile(
                "fonts\\.google\\.com/specimen/([^/?#]+)")
                .matcher(url);
        if (gf.find()) {
            String family = java.net.URLDecoder.decode(
                    gf.group(1).replace('+', ' '), "UTF-8");
            return downloadAndInstall(host,
                    "https://fonts.google.com/download?family="
                            + java.net.URLEncoder.encode(family, "UTF-8"),
                    family + ".zip");
        }
        // página comum: procura fontes ligadas nela
        String html = new String(downloadPageBytes(url,
                2 * 1024 * 1024), StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "(?:href|src)\\s*=\\s*\"([^\"]+\\.(?:ttf|otf|zip)"
                        + "(?:\\?[^\\\"]*)?)\"",
                java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(html);
        java.net.URL base = new java.net.URL(url);
        java.util.Set<String> seen = new java.util.HashSet<>();
        int installed = 0;
        String lastMessage = null;
        String firstError = null;
        while (m.find() && seen.size() < 12) {
            java.net.URL abs = new java.net.URL(base, m.group(1));
            if (!"https".equals(abs.getProtocol())) continue;
            if (!seen.add(abs.toString())) continue;
            try {
                lastMessage = downloadAndInstall(host,
                        abs.toString(), null);
                installed++;
            } catch (Exception e) {
                if (firstError == null) {
                    firstError = e.getMessage();
                }
            }
        }
        if (installed == 0) {
            throw new java.io.IOException("não achei fonte "
                    + "compatível (.ttf/.otf/.zip) nesse link"
                    + (firstError == null ? "" : " (" + firstError + ")")
                    + ". Cole o link direto do arquivo ou da página "
                    + "da fonte no Google Fonts.");
        }
        return installed == 1 && lastMessage != null ? lastMessage
                : installed + " fontes instaladas a partir do link. "
                        + "Elas já aparecem na dimensão Fonte da loja.";
    }

    private static byte[] downloadPageBytes(String url, long max)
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
            if (!conn.getURL().toString().startsWith("https://")) {
                throw new java.io.IOException(
                        "link redirecionou para fora do https");
            }
            try (InputStream in = conn.getInputStream()) {
                java.io.ByteArrayOutputStream out =
                        new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    if (out.size() > max) {
                        throw new java.io.IOException(
                                "página grande demais");
                    }
                }
                return out.toByteArray();
            }
        } finally {
            conn.disconnect();
        }
    }

    // ---- download online (Google Fonts) -------------------------------

    /** Baixa fonte/pacote https com teto e instala pelo mesmo fluxo
     *  validado do seletor. Devolve mensagem de sucesso. */
    static String downloadAndInstall(MainActivity host, String url,
                                     String suggestedName) throws Exception {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("https://")) {
            throw new java.io.IOException("download só por https");
        }
        File tmp = stagingFile(host, "download");
        // suggestedName pode vir como Content-Disposition cru do
        // listener de download: extrai o filename dele
        String name = suggestedName;
        if (name != null && name.toLowerCase(Locale.ROOT)
                .contains("filename")) {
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
                            ThemePack.MAX_PACK_BYTES, null);
                } finally {
                    conn.disconnect();
                }
                break;
            }
            if (name == null || name.isEmpty()) name = "tema.zip";
            // Google Fonts entrega ZIP com várias fontes dentro: se o
            // ZIP não for pacote de tema, instala as fontes dele. O
            // endpoint /download?family=… não traz .zip no nome, então
            // o conteúdo manda: fareja o magic antes de decidir
            String ext = FileUtil.extensionOf(name);
            byte[] head = readHead(tmp);
            if (ThemePack.isZipMagic(head)) {
                // o conteúdo manda: ZIP com icones.json é pacote de
                // ícones e delega ao caminho isolado dele ("+ ícones"),
                // sem passar pelo instalador de tema/fonte
                if (InstalledIconPacks.isIconPackZip(tmp)) {
                    return InstalledIconPacks.installDownloaded(
                            host, tmp, "icones.vcicones");
                }
                return isThemeZip(tmp)
                        ? installDownloaded(host, tmp, "tema.zip")
                        : installFontsFromZip(host, tmp);
            }
            if (!ThemePack.isFontExtension(ext)
                    && ThemePack.isFontMagic(head)) {
                // fonte solta sem extensão no nome (download direto)
                boolean otf = head.length >= 4 && head[0] == 'O'
                        && head[1] == 'T' && head[2] == 'T' && head[3] == 'O';
                return installDownloaded(host, tmp,
                        name + (otf ? ".otf" : ".ttf"));
            }
            return installDownloaded(host, tmp, name);
        } finally {
            tmp.delete();
        }
    }

    private static boolean isThemeZip(File tmp) {
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                if (en.nextElement().getName().toLowerCase(Locale.ROOT)
                        .equals("tema.json")) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** ZIP de fontes (ex.: download do Google Fonts): instala cada
     *  .ttf/.otf válido da raiz/subpasta rasa, com tetos; o resto do
     *  ZIP (licença, readme) é ignorado, nunca executado. */
    private static String installFontsFromZip(MainActivity host, File tmp)
            throws Exception {
        int installed = 0;
        String lastName = null;
        try (ZipFile zip = new ZipFile(tmp)) {
            java.util.Enumeration<? extends ZipEntry> en = zip.entries();
            int seen = 0;
            while (en.hasMoreElements() && seen < 64) {
                ZipEntry e = en.nextElement();
                seen++;
                if (e.isDirectory()) continue;
                String base = e.getName();
                int slash = base.lastIndexOf('/');
                if (slash >= 0) base = base.substring(slash + 1);
                String ext = FileUtil.extensionOf(base);
                if (!ThemePack.isFontExtension(ext)) continue;
                if (e.getSize() < 1024
                        || e.getSize() > ThemePack.MAX_FONT_BYTES) continue;
                File fontTmp = stagingFile(host, "font");
                try {
                    try (InputStream in = zip.getInputStream(e)) {
                        FileUtil.copyLimitedToFile(in, fontTmp,
                                ThemePack.MAX_FONT_BYTES, null);
                    }
                    InstalledFont f = installFont(host, fontTmp, base, ext);
                    installed++;
                    lastName = f.name;
                } catch (Exception ignored) {
                    // fonte inválida no ZIP não derruba as outras
                } finally {
                    fontTmp.delete();
                }
            }
        }
        if (installed == 0) {
            throw new java.io.IOException(
                    "nenhuma fonte válida dentro do arquivo baixado");
        }
        return installed == 1
                ? "Fonte instalada: " + lastName
                        + ". Ela já aparece na dimensão Fonte da loja."
                : installed + " fontes instaladas. Elas já aparecem na "
                        + "dimensão Fonte da loja.";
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

    /** Download do navegador interno é fonte/tema? Lógica pura no
     *  ThemePack (testável): cobre o endpoint sem extensão do
     *  Google Fonts, mime de fonte/ZIP e extensão .ttf/.otf/.zip. */
    static boolean looksLikeThemeDownload(String url, String disposition,
                                          String mime) {
        return ThemePack.looksLikeThemeDownload(url, disposition, mime);
    }

    private static byte[] readHead(File f) {
        byte[] head = new byte[4];
        try (FileInputStream in = new FileInputStream(f)) {
            int n = in.read(head);
            if (n < 4) return new byte[0];
        } catch (Exception e) {
            return new byte[0];
        }
        return head;
    }

    private static byte[] readAll(File f) throws Exception {
        try (InputStream in = new FileInputStream(f)) {
            return readLimited(in, ThemePack.MAX_JSON_BYTES);
        }
    }

    private static byte[] readLimited(InputStream in, long max)
            throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > max) throw new java.io.IOException("arquivo grande demais");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }
}
