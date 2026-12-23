package com.victor.victorcria;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/* loaded from: classes.dex */
public final class NetUtil {
    private static final long MAX_IMAGE_BYTES = 83886080;
    private static final int MAX_PAGE_BYTES = 8388608;
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final Pattern FALLBACK_VIDEO = Pattern.compile("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_\\-]{6,})\"");
    private static final Pattern FALLBACK_TITLE = Pattern.compile("\"(?:title|headline)\"\\s*:\\s*\\{\\s*\"runs\"\\s*:\\s*\\[\\s*\\{\\s*\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final String[] PT_WORDS = {" aula", " aulas", " desenho", " como ", " para ", " fundamentos", " aprenda", " curso", " completo", " iniciantes", " passo a passo", " pintura", " anatomia", " perspectiva", " você", " não", " são", "ção", "ões", "ã", "õ", "ç"};
    private static final String[] EN_WORDS = {" how to", " drawing", " tutorial", " for beginners", " lesson", " fundamentals", " learn", " complete guide", " step by step", " anatomy", " perspective", " painting", " the ", " and ", " with "};
    private static final String[] LESSON_WORDS = {"aula", "tutorial", "curso", "completo", "complete", "fundamentos", "fundamentals", "aprenda", "learn", "lesson", "passo a passo", "step by step", "iniciantes", "beginner", "guia", "guide", "masterclass", "workshop", "lecture", "do zero", "from scratch"};
    private static final Pattern PIN_IMAGE = Pattern.compile("https?://i\\.pinimg\\.com/([A-Za-z0-9_\\-]+)/([0-9a-f]{2})/([0-9a-f]{2})/([0-9a-f]{2})/([0-9a-f]{16,})\\.(jpg|jpeg|png|webp|gif)", 2);

    public interface CancelFlag {
        boolean isCancelled();
    }

    public static final class FetchedPage {
        public String text = "";
        public String finalUrl = "";
    }

    static final class JsonParser {
        private int pos;
        private int depth;
        private final String s;

        JsonParser(String str) {
            this.s = str;
        }

        private void expect(String str) {
            if (this.s.regionMatches(this.pos, str, 0, str.length())) {
                this.pos += str.length();
            } else {
                throw new IllegalArgumentException("JSON inválido em " + this.pos);
            }
        }

        private List<Object> readArray() {
            ArrayList arrayList = new ArrayList();
            this.pos++;
            skipSpaces();
            if (this.pos < this.s.length() && this.s.charAt(this.pos) == ']') {
                this.pos++;
                return arrayList;
            }
            while (this.pos < this.s.length()) {
                arrayList.add(readValue());
                skipSpaces();
                if (this.pos >= this.s.length() || this.s.charAt(this.pos) != ',') {
                    if (this.pos < this.s.length() && this.s.charAt(this.pos) == ']') {
                        this.pos++;
                    }
                    return arrayList;
                }
                this.pos++;
            }
            return arrayList;
        }

        private Number readNumber() {
            int i = this.pos;
            while (this.pos < this.s.length() && "-+0123456789.eE".indexOf(this.s.charAt(this.pos)) >= 0) {
                this.pos++;
            }
            try {
                return Double.valueOf(Double.parseDouble(this.s.substring(i, this.pos)));
            } catch (Exception unused) {
                return 0;
            }
        }

        private Map<String, Object> readObject() {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            this.pos++;
            skipSpaces();
            if (this.pos < this.s.length() && this.s.charAt(this.pos) == '}') {
                this.pos++;
                return linkedHashMap;
            }
            while (this.pos < this.s.length()) {
                skipSpaces();
                String readString = readString();
                skipSpaces();
                if (this.pos < this.s.length() && this.s.charAt(this.pos) == ':') {
                    this.pos++;
                }
                linkedHashMap.put(readString, readValue());
                skipSpaces();
                if (this.pos >= this.s.length() || this.s.charAt(this.pos) != ',') {
                    if (this.pos < this.s.length() && this.s.charAt(this.pos) == '}') {
                        this.pos++;
                    }
                    return linkedHashMap;
                }
                this.pos++;
            }
            return linkedHashMap;
        }

        private String readString() {
            StringBuilder sb = new StringBuilder();
            this.pos++;
            while (this.pos < this.s.length()) {
                String str = this.s;
                int i = this.pos;
                this.pos = i + 1;
                char charAt = str.charAt(i);
                if (charAt == '\"') {
                    break;
                }
                if (charAt != '\\' || this.pos >= this.s.length()) {
                    sb.append(charAt);
                } else {
                    String str2 = this.s;
                    int i2 = this.pos;
                    this.pos = i2 + 1;
                    char charAt2 = str2.charAt(i2);
                    if (charAt2 == 'b') {
                        sb.append('\b');
                    } else if (charAt2 == 'f') {
                        sb.append('\f');
                    } else if (charAt2 == 'n') {
                        sb.append('\n');
                    } else if (charAt2 == 'r') {
                        sb.append('\r');
                    } else if (charAt2 == 't') {
                        sb.append('\t');
                    } else if (charAt2 != 'u') {
                        sb.append(charAt2);
                    } else if (this.pos + 4 <= this.s.length()) {
                        try {
                            String str3 = this.s;
                            int i3 = this.pos;
                            sb.append((char) Integer.parseInt(str3.substring(i3, i3 + 4), 16));
                        } catch (NumberFormatException unused) {
                        }
                        this.pos += 4;
                    }
                }
            }
            return sb.toString();
        }

        private Object readValue() {
            skipSpaces();
            if (this.pos >= this.s.length()) {
                return null;
            }
            char charAt = this.s.charAt(this.pos);
            if (charAt == '{' || charAt == '[') {
                // JSON forjado profundamente aninhado não estoura a pilha
                if (++this.depth > 64) throw new IllegalArgumentException("JSON fundo demais");
                try {
                    return charAt == '{' ? readObject() : readArray();
                } finally {
                    this.depth--;
                }
            }
            if (charAt == '\"') {
                return readString();
            }
            if (charAt == 't') {
                expect("true");
                return Boolean.TRUE;
            }
            if (charAt == 'f') {
                expect("false");
                return Boolean.FALSE;
            }
            if (charAt != 'n') {
                return readNumber();
            }
            expect("null");
            return null;
        }

        private void skipSpaces() {
            while (this.pos < this.s.length() && Character.isWhitespace(this.s.charAt(this.pos))) {
                this.pos++;
            }
        }

        Object parse() {
            Object readValue = readValue();
            skipSpaces();
            return readValue;
        }
    }

    public static final class PinImage {
        public String key = "";
        public final List<String> candidateUrls = new ArrayList();

        public String bestUrl() {
            return this.candidateUrls.isEmpty() ? "" : this.candidateUrls.get(0);
        }

        public String extension() {
            String bestUrl = bestUrl();
            int lastIndexOf = bestUrl.lastIndexOf(46);
            if (lastIndexOf < 0) {
                return "jpg";
            }
            String lowerCase = bestUrl.substring(lastIndexOf + 1).toLowerCase(Locale.ROOT);
            int indexOf = lowerCase.indexOf(63);
            if (indexOf >= 0) {
                lowerCase = lowerCase.substring(0, indexOf);
            }
            if (lowerCase.equals("jpeg")) {
                lowerCase = "jpg";
            }
            return (lowerCase.equals("jpg") || lowerCase.equals("png") || lowerCase.equals("webp") || lowerCase.equals("gif")) ? lowerCase : "jpg";
        }
    }

    public static final class PinterestPage {
        public String title = "";
        public String finalUrl = "";
        public boolean profileUrl = false;
        public final List<PinImage> images = new ArrayList();
    }

    public static final class Video {
        public String id = "";
        public String title = "";
        public String channel = "";
        public String durationText = "";
        public int durationSec = -1;
        public String viewsText = "";
        public long views = -1;
        public String thumbUrl = "";
        public String lang = "";
        public double score = 0.0d;
        public int sourceOrder = 0;

        public String watchUrl() {
            return "https://www.youtube.com/watch?v=" + this.id + "&hl=pt-BR&cc_load_policy=1&cc_lang_pref=pt";
        }
    }

    public static final class WebImage {
        public String sourceKey = "";
        /** Chave antiga (hashCode 32 bits), só p/ dedupe não
         *  duplicar o que já foi importado antes da troca p/ SHA. */
        public String legacySourceKey = "";
        public String thumbUrl = "";
        public final List<String> candidateUrls = new ArrayList();
        public int width = 0;
        public int height = 0;
        public String alt = "";
        public String pageUrl = "";

        public String bestUrl() {
            return this.candidateUrls.isEmpty() ? "" : this.candidateUrls.get(0);
        }

        public String extension() {
            String bestUrl = bestUrl();
            int indexOf = bestUrl.indexOf(63);
            if (indexOf >= 0) {
                bestUrl = bestUrl.substring(0, indexOf);
            }
            int lastIndexOf = bestUrl.lastIndexOf(46);
            if (lastIndexOf < 0) {
                return "jpg";
            }
            String lowerCase = bestUrl.substring(lastIndexOf + 1).toLowerCase(Locale.ROOT);
            if (lowerCase.equals("jpeg")) {
                lowerCase = "jpg";
            }
            return (lowerCase.equals("jpg") || lowerCase.equals("png") || lowerCase.equals("webp") || lowerCase.equals("gif") || lowerCase.equals("avif")) ? lowerCase : "jpg";
        }
    }

    private NetUtil() {
    }

    private static int balancedEnd(String str, int i) {
        boolean z = false;
        boolean z2 = false;
        int i2 = 0;
        while (i < str.length()) {
            char charAt = str.charAt(i);
            if (z) {
                if (z2) {
                    z2 = false;
                } else if (charAt == '\\') {
                    z2 = true;
                } else if (charAt == '\"') {
                    z = false;
                }
            } else if (charAt == '\"') {
                z = true;
            } else if (charAt == '{' || charAt == '[') {
                i2++;
            } else if (charAt == '}' || charAt == ']') {
                if (--i2 <= 0) return i + 1;
            }
            i++;
        }
        return -1;
    }

    private static String bestThumbnail(Object obj) {
        String str = "";
        if (!(obj instanceof Map)) {
            return "";
        }
        Object obj2 = ((Map) obj).get("thumbnails");
        if (!(obj2 instanceof List)) {
            return "";
        }
        double d = -1.0d;
        for (Object obj3 : (List) obj2) {
            if (obj3 instanceof Map) {
                Map map = (Map) obj3;
                Object obj4 = map.get("url");
                Object obj5 = map.get("width");
                double doubleValue = obj5 instanceof Number ? ((Number) obj5).doubleValue() : 0.0d;
                if ((obj4 instanceof String) && doubleValue >= d) {
                    str = (String) obj4;
                    d = doubleValue;
                }
            }
        }
        return str;
    }

    public static String boardNameFromUrl(String str) {
        try {
            String[] split = new URL(str).getPath().split("/");
            for (int length = split.length - 1; length >= 0; length--) {
                if (!split[length].isEmpty()) {
                    String trim = split[length].replace('-', ' ').replace('_', ' ').trim();
                    if (!trim.isEmpty()) {
                        return Character.toUpperCase(trim.charAt(0)) + trim.substring(1);
                    }
                }
            }
            return "Pinterest";
        } catch (Exception unused) {
            return "Pinterest";
        }
    }

    private static WebImage buildWebImage(List<String[]> list, int i, int i2, int i3, int i4, String str) {
        ArrayList<String[]> arrayList = new ArrayList();
        Iterator<String[]> it = list.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String[] next = it.next();
            String str2 = next[0];
            String replace = str2 != null ? str2.trim().replace("\\/", "/").replace("&amp;", "&") : "";
            if (replace.startsWith("//")) {
                replace = "https:" + replace;
            }
            if (isHttpUrl(replace)) {
                Iterator it2 = arrayList.iterator();
                boolean z = false;
                while (it2.hasNext()) {
                    if (((String[]) it2.next())[0].equals(replace)) {
                        z = true;
                    }
                }
                if (!z) {
                    arrayList.add(new String[]{replace, next[1]});
                }
            }
        }
        if (arrayList.isEmpty()) {
            return null;
        }
        Iterator it3 = arrayList.iterator();
        String str3 = "";
        while (it3.hasNext()) {
            str3 = str3 + ((String[]) it3.next())[0] + " ";
        }
        String lowerCase = str3.toLowerCase(Locale.ROOT);
        if (lowerCase.contains("profile_pic") || lowerCase.contains("profilepic") || lowerCase.contains("/avatar") || lowerCase.contains("avatar.") || lowerCase.contains("sprite") || lowerCase.contains("favicon") || lowerCase.contains("/logo") || lowerCase.contains("logo.") || lowerCase.contains("/emoji") || lowerCase.contains("/icons/") || lowerCase.contains("icon-") || lowerCase.contains("/icon.")) {
            return null;
        }
        if (i > 0 && i2 > 0 && Math.max(i, i2) < 180) {
            return null;
        }
        if ((i == 0 || i2 == 0) && i3 > 0 && i4 > 0 && Math.max(i3, i4) < 64) {
            return null;
        }
        if (i > 0 && i2 > 0 && (i > i2 * 10 || i2 > i * 10)) {
            return null;
        }
        WebImage webImage = new WebImage();
        webImage.width = i;
        webImage.height = i2;
        webImage.alt = str != null ? str.trim() : "";
        Matcher matcher = PIN_IMAGE.matcher(str3);
        if (!matcher.find()) {
            Collections.sort(arrayList, new Comparator<String[]>() { // from class: com.victor.victorcria.NetUtil.2
                @Override // java.util.Comparator
                public int compare(String[] strArr, String[] strArr2) {
                    return Integer.compare(NetUtil.parseIntSafe(strArr2[1]), NetUtil.parseIntSafe(strArr[1]));
                }
            });
            String str4 = ((String[]) arrayList.get(0))[0];
            webImage.thumbUrl = str4;
            int size = arrayList.size() - 1;
            while (true) {
                if (size < 0) {
                    break;
                }
                if (parseIntSafe(((String[]) arrayList.get(size))[1]) >= 200) {
                    webImage.thumbUrl = ((String[]) arrayList.get(size))[0];
                    break;
                }
                size--;
            }
            for (String str5 : upgradedCandidates(str4)) {
                if (!webImage.candidateUrls.contains(str5)) {
                    webImage.candidateUrls.add(str5);
                }
            }
            for (String[] strArr : arrayList) {
                if (!webImage.candidateUrls.contains(strArr[0])) {
                    webImage.candidateUrls.add(strArr[0]);
                }
            }
            while (webImage.candidateUrls.size() > 10) {
                webImage.candidateUrls.remove(webImage.candidateUrls.size() - 1);
            }
            webImage.sourceKey = webSourceKey(str4);
            webImage.legacySourceKey = legacyWebSourceKey(str4);
            return webImage;
        }
        String lowerCase2 = matcher.group(5).toLowerCase(Locale.ROOT);
        String str6 = matcher.group(2) + "/" + matcher.group(3) + "/" + matcher.group(4) + "/" + lowerCase2 + "." + matcher.group(6).toLowerCase(Locale.ROOT);
        String lowerCase3 = matcher.group(1).toLowerCase(Locale.ROOT);
        if (sizeRank(lowerCase3) < 0 && i == 0) {
            return null;
        }
        webImage.sourceKey = "pin:" + str6;
        webImage.candidateUrls.add("https://i.pinimg.com/originals/" + str6);
        webImage.candidateUrls.add("https://i.pinimg.com/736x/" + str6);
        webImage.candidateUrls.add("https://i.pinimg.com/564x/" + str6);
        String str7 = "https://i.pinimg.com/" + lowerCase3 + "/" + str6;
        if (!webImage.candidateUrls.contains(str7)) {
            webImage.candidateUrls.add(str7);
        }
        if (sizeRank(lowerCase3) < 0) {
            str7 = "https://i.pinimg.com/736x/" + str6;
        }
        webImage.thumbUrl = str7;
        return webImage;
    }

    private static void collectVideos(Object obj, List<Video> list) {
        Video videoFromRenderer;
        if (!(obj instanceof Map)) {
            if (obj instanceof List) {
                Iterator it = ((List) obj).iterator();
                while (it.hasNext()) {
                    collectVideos(it.next(), list);
                }
                return;
            }
            return;
        }
        Map map = (Map) obj;
        String[] strArr = {"videoRenderer", "videoWithContextRenderer", "compactVideoRenderer"};
        for (int i = 0; i < 3; i++) {
            Object obj2 = map.get(strArr[i]);
            if ((obj2 instanceof Map) && (videoFromRenderer = videoFromRenderer((Map) obj2)) != null) {
                list.add(videoFromRenderer);
            }
        }
        Iterator it2 = map.values().iterator();
        while (it2.hasNext()) {
            collectVideos(it2.next(), list);
        }
    }

    private static String decodeJsString(String str, int i, char c) {
        int i2;
        int i3;
        StringBuilder sb = new StringBuilder();
        while (true) {
            i++;
            if (i >= str.length()) {
                return null;
            }
            char charAt = str.charAt(i);
            if (charAt == c) {
                return sb.toString();
            }
            if (charAt != '\\' || (i2 = i + 1) >= str.length()) {
                sb.append(charAt);
            } else {
                char charAt2 = str.charAt(i2);
                if (charAt2 == 'x' && (i3 = i + 3) < str.length()) {
                    try {
                        sb.append((char) Integer.parseInt(str.substring(i + 2, i + 4), 16));
                        i = i3;
                    } catch (NumberFormatException unused) {
                        sb.append(charAt2);
                        i = i2;
                    }
                } else if (charAt2 == 'u' && (i3 = i + 5) < str.length()) {
                    try {
                        sb.append((char) Integer.parseInt(str.substring(i + 2, i + 6), 16));
                        i = i3;
                    } catch (NumberFormatException unused2) {
                        sb.append(charAt2);
                        i = i2;
                    }
                } else if (charAt2 == 'n') {
                    sb.append('\n');
                    i = i2;
                } else if (charAt2 == 't') {
                    sb.append('\t');
                    i = i2;
                } else if (charAt2 == 'r') {
                    sb.append('\r');
                    i = i2;
                } else {
                    sb.append(charAt2);
                    i = i2;
                }
            }
        }
    }

    static String dedupBaseOf(String str) {
        try {
            URL url = new URL(str);
            String lowerCase = url.getHost().toLowerCase(Locale.ROOT);
            String path = url.getPath();
            if (!lowerCase.contains("fbcdn") && !lowerCase.contains("instagram") && !lowerCase.contains("cdninstagram")) {
                String replaceFirst = path.replaceFirst("^/[0-9]{2,4}/", "/").replaceFirst("(?i)/(thumbs|thumb|thumbnails|previews|preview|small|medium|mini)/", "/").replaceFirst("(?i)[-_]\\d{2,4}x\\d{2,4}(\\.[a-z0-9]+)$", "$1").replaceFirst("(?i)[-_](thumb|thumbnail|preview|small|medium|mini|scaled)(\\.[a-z0-9]+)$", "$2");
                return lowerCase.replaceFirst("^(thumbs|thumb|preview)\\.", "") + replaceFirst.toLowerCase(Locale.ROOT);
            }
            int lastIndexOf = path.lastIndexOf(47);
            if (lastIndexOf >= 0) {
                path = path.substring(lastIndexOf + 1);
            }
            return lowerCase + "/" + path;
        } catch (Exception unused) {
            return str;
        }
    }

    /** sourceKey web: SHA-256 truncado da base de dedupe
     *  (hashCode de 32 bits colidia entre imagens diferentes). */
    static String webSourceKey(String url) {
        String base = dedupBaseOf(url == null ? "" : url);
        try {
            byte[] digest = java.security.MessageDigest
                    .getInstance("SHA-256")
                    .digest(base.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("web:");
            for (int i = 0; i < 12 && i < digest.length; i++) {
                sb.append(String.format(Locale.ROOT, "%02x", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return "web:" + Integer.toHexString(base.hashCode());
        }
    }

    static String legacyWebSourceKey(String url) {
        return "web:" + Integer.toHexString(
                dedupBaseOf(url == null ? "" : url).hashCode());
    }

    /** http salvo vira https: http puro fica bloqueado/misto no
     *  WebView e a página salva não abre direito depois. */
    static String promoteHttps(String url) {
        if (url == null) return "";
        String u = url.trim();
        if (u.toLowerCase(Locale.ROOT).startsWith("http://")) {
            return "https://" + u.substring(7);
        }
        return u;
    }

    public static long downloadToFile(String str, File file, CancelFlag cancelFlag) throws IOException {
        return downloadToFile(str, file, cancelFlag, null, null);
    }

    public static long downloadToFile(String str, File file, CancelFlag cancelFlag, String str2, String str3) throws IOException {
        // atômico: baixa para <arquivo>.part e só renomeia para o nome
        // final depois de completo e decodificável; cancelamento, teto,
        // rede cortada ou conteúdo que não é imagem apagam o parcial e
        // lançam — quem chamou nunca vê meia imagem como se fosse boa
        if (file == null) throw new IOException("sem destino");
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        File part = new File(parent, file.getName() + ".part");
        String hostOf = hostOf(str);
        String url = str;
        for (int i = 0; i <= 5; i++) {
            if (!isHttpUrl(url)) {
                throw new IOException("URL não permitida");
            }
            if (cancelFlag != null && cancelFlag.isCancelled()) {
                part.delete();
                throw new IOException("cancelado");
            }
            HttpURLConnection open = open(url, null,
                    hostOf.equalsIgnoreCase(hostOf(url)) ? str2 : null, str3, false);
            open.setInstanceFollowRedirects(false);
            open.setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8");
            int responseCode = open.getResponseCode();
            if (responseCode >= 300 && responseCode < 400) {
                String headerField = open.getHeaderField("Location");
                open.disconnect();
                if (headerField == null || headerField.isEmpty() || i == 5) {
                    throw new IOException("redirect sem destino");
                }
                String next = new URL(new URL(url), headerField).toString();
                // sem downgrade: https não vira http no meio (cookie e
                // conteúdo não descem para texto puro)
                if (url.toLowerCase(Locale.ROOT).startsWith("https://")
                        && !next.toLowerCase(Locale.ROOT).startsWith("https://")) {
                    throw new IOException("redirect inseguro recusado");
                }
                url = next;
                continue;
            }
            if (responseCode >= 400) {
                open.disconnect();
                throw new IOException("HTTP " + responseCode);
            }
            String contentType = open.getContentType();
            if (contentType != null) {
                String lowerCase = contentType.toLowerCase(Locale.ROOT);
                if (lowerCase.startsWith("text/")
                        || lowerCase.contains("application/json")
                        || lowerCase.contains("application/xml")) {
                    open.disconnect();
                    throw new IOException("não é imagem (" + contentType + ")");
                }
            }
            long declared = open.getContentLengthLong();
            if (declared > MAX_IMAGE_BYTES) {
                open.disconnect();
                throw new IOException("arquivo grande demais");
            }
            InputStream inputStream = open.getInputStream();
            String contentEncoding = open.getContentEncoding();
            if (contentEncoding != null
                    && contentEncoding.toLowerCase(Locale.ROOT).contains("gzip")) {
                inputStream = new GZIPInputStream(inputStream);
            }
            try {
                long total;
                try {
                    total = FileUtil.copyLimitedToFile(inputStream, part,
                            MAX_IMAGE_BYTES,
                            cancelFlag == null ? null : cancelFlag::isCancelled);
                } finally {
                    try { inputStream.close(); } catch (Exception ignored) { }
                }
                if (total == 0) throw new IOException("arquivo vazio");
                if (declared > 0 && total != declared
                        && (contentEncoding == null
                                || !contentEncoding.toLowerCase(Locale.ROOT)
                                        .contains("gzip"))) {
                    throw new IOException("download truncado");
                }
                // valida que é imagem de verdade (não página de erro)
                android.graphics.BitmapFactory.Options bo =
                        new android.graphics.BitmapFactory.Options();
                bo.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeFile(part.getAbsolutePath(), bo);
                if (bo.outWidth <= 0 || bo.outHeight <= 0) {
                    throw new IOException("não é imagem válida");
                }
                // completo e válido: entra no nome final de uma vez
                // (troca com rollback se já havia arquivo ali)
                FileUtil.atomicReplace(part, file);
                return total;
            } catch (Throwable th) {
                open.disconnect();
                part.delete();
                if (th instanceof IOException) throw (IOException) th;
                throw new IOException(th);
            }
        }
        part.delete();
        throw new IOException("redirects demais");
    }

    public static String extractFirstUrl(String str) {
        if (str == null) {
            return "";
        }
        Matcher matcher = Pattern.compile("https?://[^\\s\"'<>]+", 2).matcher(str);
        if (!matcher.find()) {
            return "";
        }
        String group = matcher.group(0);
        while (!group.isEmpty() && ").,;!?".indexOf(group.charAt(group.length() - 1)) >= 0) {
            group = group.substring(0, group.length() - 1);
        }
        return group;
    }

    static String extractInitialDataJson(String str) {
        int indexOf;
        String decodeJsString;
        int indexOf2 = str.indexOf("ytInitialData");
        if (indexOf2 < 0 || (indexOf = str.indexOf(61, indexOf2)) < 0) {
            return null;
        }
        do {
            indexOf++;
            if (indexOf >= str.length()) {
                break;
            }
        } while (Character.isWhitespace(str.charAt(indexOf)));
        if (indexOf >= str.length()) {
            return null;
        }
        char charAt = str.charAt(indexOf);
        if (charAt == '{') {
            int balancedEnd = balancedEnd(str, indexOf);
            if (balancedEnd > indexOf) {
                return str.substring(indexOf, balancedEnd);
            }
            return null;
        }
        if ((charAt == '\'' || charAt == '\"') && (decodeJsString = decodeJsString(str, indexOf, charAt)) != null && decodeJsString.trim().startsWith("{")) {
            return decodeJsString;
        }
        return null;
    }

    private static String extractPageTitle(String str) {
        Matcher matcher = Pattern.compile("property=\"og:title\"[^>]*content=\"([^\"]+)\"").matcher(str);
        String group = matcher.find() ? matcher.group(1) : "";
        if (group.isEmpty()) {
            Matcher matcher2 = Pattern.compile("content=\"([^\"]+)\"[^>]*property=\"og:title\"").matcher(str);
            if (matcher2.find()) {
                group = matcher2.group(1);
            }
        }
        if (group.isEmpty()) {
            Matcher matcher3 = Pattern.compile("<title>([^<]+)</title>").matcher(str);
            if (matcher3.find()) {
                group = matcher3.group(1);
            }
        }
        String trim = unescapeHtml(group).trim().replaceAll("\\s*[|—-]\\s*Pinterest\\s*$", "").trim().replaceAll("\\s*\\([^)]*\\)\\s*[—-]\\s*Perfil\\s*$", "").trim();
        return trim.equalsIgnoreCase("Pinterest") ? "" : trim;
    }

    public static FetchedPage fetchPage(String str, String str2) throws IOException {
        HttpURLConnection open = open(str, str2);
        int responseCode = open.getResponseCode();
        if (responseCode < 400) {
            FetchedPage fetchedPage = new FetchedPage();
            fetchedPage.finalUrl = open.getURL().toString();
            fetchedPage.text = readBody(open, MAX_PAGE_BYTES);
            return fetchedPage;
        }
        open.disconnect();
        throw new IOException("HTTP " + responseCode + " em " + hostOf(str));
    }

    public static PinterestPage fetchPinterest(String str) throws IOException {
        FetchedPage fetchPage = fetchPage(normalizePinterestUrl(str), "pt-BR,pt;q=0.9,en;q=0.5");
        PinterestPage parsePinterestPage = parsePinterestPage(fetchPage.text);
        parsePinterestPage.finalUrl = fetchPage.finalUrl;
        parsePinterestPage.profileUrl = isProfileUrl(fetchPage.finalUrl);
        if (parsePinterestPage.title.isEmpty()) {
            parsePinterestPage.title = boardNameFromUrl(fetchPage.finalUrl);
        }
        return parsePinterestPage;
    }

    public static String fetchText(String str, String str2) throws IOException {
        return fetchPage(str, str2).text;
    }

    /* JADX WARN: Removed duplicated region for block: B:50:0x00b8  */
    /* JADX WARN: Removed duplicated region for block: B:53:0x00d3  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    /** Filtra e ordena aulas: relevância do título + português primeiro (se pedido). */
    public static java.util.List<Video> filterAndRank(java.util.List<Video> videos, String query, boolean prioritizePt) {
        java.util.List<Video> out = new java.util.ArrayList<>();
        if (videos == null) return out;
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        String[] words = q.isEmpty() ? new String[0] : q.split("\s+");
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Video v : videos) {
            if (v == null || v.id == null || v.id.isEmpty() || !seen.add(v.id)) continue;
            String title = v.title == null ? "" : v.title.toLowerCase(Locale.ROOT);
            double score = 0;
            for (String w : words) if (title.contains(w)) score += 10;
            if (prioritizePt && "pt".equals(v.lang)) score += 25;
            if (v.views > 0) score += Math.min(10, Math.log10(v.views));
            v.score = score;
            out.add(v);
        }
        out.sort((a, b) -> Double.compare(b.score, a.score));
        return out;
    }

    public static String guessLang(String str, String str2) {
        StringBuilder sb = new StringBuilder(" ");
        sb.append(str == null ? "" : str.toLowerCase(Locale.ROOT));
        sb.append(" ");
        sb.append(str2 == null ? "" : str2.toLowerCase(Locale.ROOT));
        sb.append(" ");
        String sb2 = sb.toString();
        int i = 0;
        for (String str3 : PT_WORDS) {
            if (sb2.contains(str3)) {
                i++;
            }
        }
        int i2 = 0;
        for (String str4 : EN_WORDS) {
            if (sb2.contains(str4)) {
                i2++;
            }
        }
        return (i <= i2 || i < 1) ? (i2 <= i || i2 < 1) ? "" : "en" : "pt";
    }

    private static boolean hasSignatureParams(String str) {
        String str2 = "&" + str.toLowerCase(Locale.ROOT) + "&";
        String[] strArr = {"&oh=", "&sig=", "&signature=", "&token=", "&expires=", "&policy=", "&key-pair-id=", "&x-amz-", "&auth=", "&hash="};
        for (int i = 0; i < 10; i++) {
            if (str2.contains(strArr[i])) {
                return true;
            }
        }
        return false;
    }

    private static String hostOf(String str) {
        try {
            return new URL(str).getHost();
        } catch (Exception unused) {
            return str;
        }
    }

    private static int intOf(Object obj) {
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        return 0;
    }

    public static boolean isDirectImageUrl(String str) {
        if (!isHttpUrl(str)) {
            return false;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (lowerCase.contains("i.pinimg.com/")) {
            return true;
        }
        int indexOf = lowerCase.indexOf(63);
        if (indexOf >= 0) {
            lowerCase = lowerCase.substring(0, indexOf);
        }
        return lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg") || lowerCase.endsWith(".png") || lowerCase.endsWith(".webp") || lowerCase.endsWith(".gif") || lowerCase.endsWith(".avif");
    }

    public static boolean isHttpUrl(String str) {
        if (str == null || str.length() > 8192) {
            return false;
        }
        String lowerCase = str.trim().toLowerCase(Locale.ROOT);
        if (!lowerCase.startsWith("https://") && !lowerCase.startsWith("http://")) {
            return false;
        }
        try {
            URL u = new URL(str.trim());
            // host de verdade e sem credencial embutida na URL
            // (user:senha@host vazaria para log/origem salva)
            return u.getHost() != null && !u.getHost().isEmpty()
                    && u.getUserInfo() == null;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isPinterestUrl(String str) {
        String lowerCase = str == null ? "" : str.toLowerCase(Locale.ROOT);
        return lowerCase.contains("pinterest.") || lowerCase.contains("pin.it/");
    }

    public static boolean isProfileUrl(String str) {
        try {
            int i = 0;
            for (String str2 : new URL(str).getPath().split("/")) {
                if (!str2.isEmpty()) {
                    i++;
                }
            }
            return i <= 1;
        } catch (Exception unused) {
            return false;
        }
    }

    public static String normalizePinterestUrl(String str) {
        if (str == null) {
            return "";
        }
        String trim = str.trim();
        Matcher matcher = Pattern.compile("(https?://[^\\s]+|(?:[a-z]{2}\\.)?pinterest\\.[a-z.]+/[^\\s]*|pin\\.it/[^\\s]+)", 2).matcher(trim);
        if (matcher.find()) {
            trim = matcher.group(1);
        }
        if (trim.toLowerCase(Locale.ROOT).startsWith("http")) {
            return promoteHttps(trim);
        }
        return "https://" + trim;
    }

    public static String normalizeSocialUrl(String str) {
        if (str == null) {
            return "";
        }
        Matcher matcher = Pattern.compile("(https?://[^\\s\"'<>]+|(?:www\\.)?[a-z0-9\\-]+(?:\\.[a-z0-9\\-]+)+(?:/[^\\s\"'<>]*)?)", 2).matcher(str.trim());
        if (!matcher.find()) {
            return "";
        }
        String group = matcher.group(1);
        while (!group.isEmpty() && ").,;!?".indexOf(group.charAt(group.length() - 1)) >= 0) {
            group = group.substring(0, group.length() - 1);
        }
        if (!isHttpUrl(group)) {
            group = "https://" + group;
        }
        group = promoteHttps(group);
        try {
            String host = new URL(group).getHost();
            if (host != null) {
                if (host.contains(".")) {
                    return group;
                }
            }
        } catch (Exception unused) {
        }
        return "";
    }

    private static HttpURLConnection open(String str, String str2) throws IOException {
        return open(str, str2, null, null, true);
    }

    private static HttpURLConnection open(String str, String str2, String str3, String str4, boolean z) throws IOException {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
        httpURLConnection.setConnectTimeout(15000);
        httpURLConnection.setReadTimeout(20000);
        httpURLConnection.setInstanceFollowRedirects(true);
        httpURLConnection.setRequestProperty("User-Agent", USER_AGENT);
        httpURLConnection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
        if (str2 != null && !str2.isEmpty()) {
            httpURLConnection.setRequestProperty("Accept-Language", str2);
        }
        if (str3 != null && !str3.isEmpty()) {
            httpURLConnection.setRequestProperty("Cookie", str3);
        } else if (z) {
            httpURLConnection.setRequestProperty("Cookie", "CONSENT=YES+cb.20240101-00-p0.en+FX+1; SOCS=CAI");
        }
        if (str4 != null && !str4.isEmpty()) {
            httpURLConnection.setRequestProperty("Referer", str4);
        }
        return httpURLConnection;
    }

    private static String overlayDuration(Object obj) {
        if (!(obj instanceof List)) {
            return "";
        }
        for (Object obj2 : (List) obj) {
            if (obj2 instanceof Map) {
                Object obj3 = ((Map) obj2).get("thumbnailOverlayTimeStatusRenderer");
                if (obj3 instanceof Map) {
                    String textOf = textOf(((Map) obj3).get("text"));
                    if (!textOf.isEmpty()) {
                        return textOf;
                    }
                } else {
                    continue;
                }
            }
        }
        return "";
    }

    public static List<WebImage> parseCollectedImages(String str) {
        ArrayList arrayList = new ArrayList();
        if (str != null && !str.isEmpty() && str.length() <= MAX_PAGE_BYTES) {
            try {
                Object parse = new JsonParser(str).parse();
                if (!(parse instanceof List)) {
                    return arrayList;
                }
                LinkedHashMap linkedHashMap = new LinkedHashMap();
                for (Object obj : (List) parse) {
                    if (obj instanceof Map) {
                        Map map = (Map) obj;
                        ArrayList arrayList2 = new ArrayList();
                        Object obj2 = map.get("urls");
                        if (obj2 instanceof List) {
                            for (Object obj3 : (List) obj2) {
                                if (obj3 instanceof Map) {
                                    Map map2 = (Map) obj3;
                                    Object obj4 = map2.get("u");
                                    if (obj4 instanceof String) {
                                        arrayList2.add(new String[]{(String) obj4, String.valueOf(intOf(map2.get("w")))});
                                    }
                                } else if (obj3 instanceof String) {
                                    arrayList2.add(new String[]{(String) obj3, "0"});
                                }
                            }
                        }
                        WebImage buildWebImage = buildWebImage(arrayList2, intOf(map.get("w")), intOf(map.get("h")), intOf(map.get("dw")), intOf(map.get("dh")), map.get("alt") instanceof String ? (String) map.get("alt") : "");
                        if (buildWebImage != null) {
                            Object obj5 = map.get("href");
                            if (obj5 instanceof String) {
                                String str2 = (String) obj5;
                                if (isHttpUrl(str2)) {
                                    buildWebImage.pageUrl = str2;
                                }
                            }
                            WebImage webImage = (WebImage) linkedHashMap.get(buildWebImage.sourceKey);
                            if (webImage == null) {
                                linkedHashMap.put(buildWebImage.sourceKey, buildWebImage);
                                arrayList.add(buildWebImage);
                            } else {
                                for (String str3 : buildWebImage.candidateUrls) {
                                    if (!webImage.candidateUrls.contains(str3)) {
                                        webImage.candidateUrls.add(str3);
                                    }
                                }
                                sortCandidates(webImage);
                                if (buildWebImage.width * buildWebImage.height > webImage.width * webImage.height) {
                                    webImage.width = buildWebImage.width;
                                    webImage.height = buildWebImage.height;
                                }
                                if (webImage.pageUrl.isEmpty() && !buildWebImage.pageUrl.isEmpty()) {
                                    webImage.pageUrl = buildWebImage.pageUrl;
                                }
                            }
                        }
                    }
                }
            } catch (Throwable unused) {
            }
        }
        return arrayList;
    }

    public static int parseDurationSec(String str) {
        if (str == null) {
            return -1;
        }
        Matcher matcher = Pattern.compile("(\\d+):(\\d{2})(?::(\\d{2}))?").matcher(str.trim());
        if (!matcher.matches()) {
            return -1;
        }
        try {
            return matcher.group(3) != null ? (Integer.parseInt(matcher.group(1)) * 3600) + (Integer.parseInt(matcher.group(2)) * 60) + Integer.parseInt(matcher.group(3)) : (Integer.parseInt(matcher.group(1)) * 60) + Integer.parseInt(matcher.group(2));
        } catch (NumberFormatException unused) {
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int parseIntSafe(String str) {
        try {
            return Integer.parseInt(str);
        } catch (Exception unused) {
            return 0;
        }
    }

    public static PinterestPage parsePinterestPage(String str) {
        PinterestPage pinterestPage = new PinterestPage();
        if (str != null && !str.isEmpty()) {
            pinterestPage.title = extractPageTitle(str);
            String replace = str.replaceAll("(?is)<style[^>]*>.*?</style>", " ").replace("\\/", "/").replace("\\u002F", "/").replace("&amp;", "&");
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            HashMap hashMap = new HashMap();
            Matcher matcher = PIN_IMAGE.matcher(replace);
            while (matcher.find()) {
                String lowerCase = matcher.group(1).toLowerCase(Locale.ROOT);
                int sizeRank = sizeRank(lowerCase);
                if (sizeRank >= 0) {
                    String lowerCase2 = matcher.group(5).toLowerCase(Locale.ROOT);
                    String str2 = "https://i.pinimg.com/" + lowerCase + "/" + (matcher.group(2) + "/" + matcher.group(3) + "/" + matcher.group(4) + "/" + lowerCase2 + "." + matcher.group(6).toLowerCase(Locale.ROOT));
                    PinImage pinImage = (PinImage) linkedHashMap.get(lowerCase2);
                    if (pinImage == null) {
                        pinImage = new PinImage();
                        pinImage.key = lowerCase2;
                        linkedHashMap.put(lowerCase2, pinImage);
                        hashMap.put(lowerCase2, new HashMap());
                    }
                    if (!pinImage.candidateUrls.contains(str2)) {
                        pinImage.candidateUrls.add(str2);
                        ((Map) hashMap.get(lowerCase2)).put(str2, Integer.valueOf(sizeRank));
                    }
                }
            }
            for (Object pinObj : linkedHashMap.values()) { PinImage pinImage2 = (PinImage) pinObj;
                final Map map = (Map) hashMap.get(pinImage2.key);
                String str3 = pinImage2.candidateUrls.get(0);
                String[] strArr = {"originals", "736x", "564x"};
                for (int i = 0; i < 3; i++) {
                    String str4 = strArr[i];
                    String replaceFirst = str3.replaceFirst("i\\.pinimg\\.com/[^/]+/", "i.pinimg.com/" + str4 + "/");
                    if (!pinImage2.candidateUrls.contains(replaceFirst)) {
                        pinImage2.candidateUrls.add(replaceFirst);
                        map.put(replaceFirst, Integer.valueOf(sizeRank(str4) - 1));
                    }
                }
                Collections.sort(pinImage2.candidateUrls, new Comparator<String>() { // from class: com.victor.victorcria.NetUtil.3
                    @Override // java.util.Comparator
                    public int compare(String str5, String str6) {
                        Integer num = (Integer) map.get(str5);
                        Integer num2 = (Integer) map.get(str6);
                        return Integer.compare(num2 == null ? 0 : num2.intValue(), num != null ? num.intValue() : 0);
                    }
                });
                pinterestPage.images.add(pinImage2);
            }
        }
        return pinterestPage;
    }

    public static long parseViews(String str) {
        double parseDouble;
        if (str == null || str.trim().isEmpty()) {
            return -1L;
        }
        Matcher matcher = Pattern.compile("([0-9][0-9.,]*)\\s*([a-zçõ]*)").matcher(str.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return -1L;
        }
        String group = matcher.group(1);
        String group2 = matcher.group(2) == null ? "" : matcher.group(2);
        double d = 1000.0d;
        if ((!group2.startsWith("mil") || group2.startsWith("milh")) && !group2.equals("k")) {
            d = (group2.startsWith("mi") || group2.equals("m") || group2.startsWith("milh")) ? 1000000.0d : (group2.startsWith("bi") || group2.equals("b")) ? 1.0E9d : 1.0d;
        }
        try {
            if (d > 1.0d) {
                parseDouble = Double.parseDouble(group.replace(".", "").replace(",", "."));
                if (group.contains(".") && !group.contains(",") && group.length() - group.indexOf(46) <= 3) {
                    parseDouble = Double.parseDouble(group);
                }
            } else {
                parseDouble = Double.parseDouble(group.replace(".", "").replace(",", "."));
            }
            return Math.round(parseDouble * d);
        } catch (NumberFormatException unused) {
            return -1L;
        }
    }

    static List<Video> parseYouTubeFallback(String str) {
        String replace = str.replace("\\u0026", "&");
        ArrayList arrayList = new ArrayList();
        Matcher matcher = FALLBACK_VIDEO.matcher(replace);
        while (matcher.find()) {
            String group = matcher.group(1);
            Matcher matcher2 = FALLBACK_TITLE.matcher(replace.substring(Math.max(0, matcher.start() - 4000), Math.min(replace.length(), matcher.end() + 4000)));
            if (matcher2.find()) {
                Video video = new Video();
                video.id = group;
                video.title = unescapeJson(matcher2.group(1)).trim();
                if (!video.title.isEmpty()) {
                    video.thumbUrl = "https://i.ytimg.com/vi/" + group + "/hqdefault.jpg";
                    video.lang = guessLang(video.title, "");
                    arrayList.add(video);
                }
            }
        }
        return arrayList;
    }

    public static List<Video> parseYouTubeResults(String str) {
        List<Video> arrayList = new ArrayList();
        if (str == null || str.isEmpty()) {
            return arrayList;
        }
        String extractInitialDataJson = extractInitialDataJson(str);
        if (extractInitialDataJson != null) {
            try {
                collectVideos(new JsonParser(extractInitialDataJson).parse(), arrayList);
            } catch (Exception unused) {
                arrayList.clear();
            }
        }
        if (arrayList.isEmpty()) {
            arrayList = parseYouTubeFallback(str);
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Video video : arrayList) {
            if (video.id != null && video.id.length() >= 6 && !linkedHashMap.containsKey(video.id)) {
                linkedHashMap.put(video.id, video);
            }
        }
        return new ArrayList(linkedHashMap.values());
    }

    private static String readBody(HttpURLConnection httpURLConnection, int i) throws IOException {
        InputStream inputStream = httpURLConnection.getInputStream();
        String contentEncoding = httpURLConnection.getContentEncoding();
        if (contentEncoding != null && contentEncoding.toLowerCase(Locale.ROOT).contains("gzip")) {
            inputStream = new GZIPInputStream(inputStream);
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[65536];
        do {
            try {
                int read = inputStream.read(bArr);
                if (read <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, read);
            } catch (Throwable th) {
                inputStream.close();
                throw th;
            }
        } while (byteArrayOutputStream.size() <= i);
        inputStream.close();
        return new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8);
    }

    private static final java.util.Map<String, Object[]> lessonCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static List<Video> searchLessons(String str, boolean z) throws IOException {
        String trim = str.trim();
        String cacheKey = trim.toLowerCase(Locale.ROOT) + "|" + z;
        Object[] cached = lessonCache.get(cacheKey);
        if (cached != null
                && System.currentTimeMillis() - (Long) cached[0] < 10 * 60 * 1000L) {
            return new ArrayList<>((List<Video>) cached[1]);
        }
        ArrayList arrayList = new ArrayList();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        String[][] strArr = {new String[]{trim + " aula tutorial", "pt-BR", "BR", "pt-BR,pt;q=0.9,en;q=0.5"}, new String[]{trim + " tutorial lesson", "en", "US", "en-US,en;q=0.9,pt;q=0.5"}};
        IOException e = null;
        int i = 0;
        // pt e en em paralelo: metade do tempo de espera da busca
        final List<Video>[] fetched = new List[2];
        final IOException[] fetchErr = new IOException[2];
        Thread[] threads = new Thread[2];
        for (int t = 0; t < 2; t++) {
            final int idx = t;
            threads[t] = new Thread(() -> {
                try {
                    fetched[idx] = parseYouTubeResults(fetchText(
                            youtubeSearchUrl(strArr[idx][0], strArr[idx][1], strArr[idx][2]),
                            strArr[idx][3]));
                } catch (Throwable ex) {
                    fetchErr[idx] = ex instanceof IOException
                            ? (IOException) ex : new IOException(ex);
                }
            });
            threads[t].start();
        }
        for (Thread th : threads) {
            try { th.join(30000); }
            catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
        }
        for (int i2 = 0; i2 < 2; i2++) {
            if (fetchErr[i2] != null) e = fetchErr[i2];
            try {
                for (Video video : fetched[i2] == null
                        ? java.util.Collections.<Video>emptyList() : fetched[i2]) {
                    if (!linkedHashMap.containsKey(video.id)) {
                        int i3 = i + 1;
                        try {
                            video.sourceOrder = i;
                            linkedHashMap.put(video.id, video);
                            arrayList.add(video);
                            i = i3;
                        } catch (Exception e2) {
                            e = e2 instanceof IOException ? (IOException) e2 : new IOException(e2);
                            i = i3;
                        }
                    }
                }
            } catch (Exception e3) {
                if (e3 instanceof IOException) e = (IOException) e3;
            }
        }
        if (!arrayList.isEmpty() || e == null) {
            List<Video> ranked = filterAndRank(arrayList, trim, z);
            // resultado parcial (um lado falhou) não entra no cache:
            // repetir a busca tenta de novo o lado que faltou
            if (!ranked.isEmpty() && e == null) {
                if (lessonCache.size() > 40) lessonCache.clear();
                lessonCache.put(cacheKey,
                        new Object[]{System.currentTimeMillis(), ranked});
            }
            return ranked;
        }
        throw e;
    }

    static int sizeRank(String str) {
        int parseInt;
        if (str.equals("originals")) {
            return 100;
        }
        if (str.contains("_rs") || str.contains("custom")) {
            return -1;
        }
        Matcher matcher = Pattern.compile("^(\\d+)x").matcher(str);
        if (!matcher.find() || (parseInt = Integer.parseInt(matcher.group(1))) < 236) {
            return -1;
        }
        int min = Math.min(90, parseInt / 16);
        return str.contains("webp") ? min - 2 : min;
    }

    private static void sortCandidates(WebImage webImage) {
        if (webImage.sourceKey.startsWith("pin:")) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        for (String str : webImage.candidateUrls) {
            if (!arrayList.contains(str)) {
                arrayList.add(str);
            }
        }
        webImage.candidateUrls.clear();
        webImage.candidateUrls.addAll(arrayList);
    }

    private static String stripResizeParams(String str) {
        String[] strArr = {"w", "h", "width", "height", "quality", "q", "fit", "crop", "resize", "rs", "sz", "size", "imwidth", "imheight", "maxwidth", "maxheight", "thumb", "thumbnail"};
        StringBuilder sb = new StringBuilder();
        for (String str2 : str.split("&")) {
            if (!str2.isEmpty()) {
                int indexOf = str2.indexOf(61);
                String substring = indexOf >= 0 ? str2.substring(0, indexOf) : str2;
                boolean z = false;
                for (int i = 0; i < 18; i++) {
                    if (substring.equalsIgnoreCase(strArr[i])) {
                        z = true;
                    }
                }
                if (!z) {
                    if (sb.length() > 0) {
                        sb.append('&');
                    }
                    sb.append(str2);
                }
            }
        }
        return sb.toString();
    }

    static String textOf(Object obj) {
        if (obj instanceof String) {
            return ((String) obj).trim();
        }
        if (!(obj instanceof Map)) {
            return "";
        }
        Map map = (Map) obj;
        Object obj2 = map.get("simpleText");
        if (obj2 instanceof String) {
            return ((String) obj2).trim();
        }
        Object obj3 = map.get("runs");
        if (!(obj3 instanceof List)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Object obj4 : (List) obj3) {
            if (obj4 instanceof Map) {
                Object obj5 = ((Map) obj4).get("text");
                if (obj5 instanceof String) {
                    sb.append((String) obj5);
                }
            }
        }
        return sb.toString().trim();
    }

    static String unescapeHtml(String str) {
        return str == null ? "" : str.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">");
    }

    static String unescapeJson(String str) {
        int i;
        int i2;
        StringBuilder sb = new StringBuilder();
        int i3 = 0;
        while (i3 < str.length()) {
            char charAt = str.charAt(i3);
            if (charAt != '\\' || (i = i3 + 1) >= str.length()) {
                sb.append(charAt);
            } else {
                char charAt2 = str.charAt(i);
                if (charAt2 == 'u' && (i2 = i3 + 5) < str.length()) {
                    try {
                        sb.append((char) Integer.parseInt(str.substring(i3 + 2, i3 + 6), 16));
                        i3 = i2;
                    } catch (NumberFormatException unused) {
                    }
                }
                if (charAt2 == 'n') {
                    sb.append('\n');
                } else if (charAt2 == 't') {
                    sb.append('\t');
                } else {
                    sb.append(charAt2);
                }
                i3 = i;
            }
            i3++;
        }
        return sb.toString();
    }

    /* JADX WARN: Removed duplicated region for block: B:31:0x00ce A[Catch: Exception -> 0x02f1, TryCatch #0 {Exception -> 0x02f1, blocks: (B:6:0x0019, B:10:0x0036, B:12:0x0056, B:13:0x0068, B:16:0x0073, B:19:0x007a, B:20:0x0088, B:22:0x00a0, B:24:0x00a6, B:26:0x00ac, B:29:0x00c6, B:31:0x00ce, B:33:0x00de, B:34:0x00e4, B:36:0x00ea, B:38:0x010e, B:39:0x0114, B:41:0x0126, B:45:0x013a, B:46:0x018e, B:49:0x01ca, B:53:0x01d4, B:54:0x0244, B:56:0x024a, B:58:0x0265, B:60:0x026d, B:62:0x0275, B:65:0x02aa, B:67:0x02b0, B:69:0x02b6, B:71:0x02c2, B:74:0x02e7, B:76:0x02d6, B:94:0x027d, B:95:0x0250, B:51:0x0238, B:100:0x00b8, B:104:0x0032), top: B:5:0x0019 }] */
    /* JADX WARN: Removed duplicated region for block: B:36:0x00ea A[Catch: Exception -> 0x02f1, TryCatch #0 {Exception -> 0x02f1, blocks: (B:6:0x0019, B:10:0x0036, B:12:0x0056, B:13:0x0068, B:16:0x0073, B:19:0x007a, B:20:0x0088, B:22:0x00a0, B:24:0x00a6, B:26:0x00ac, B:29:0x00c6, B:31:0x00ce, B:33:0x00de, B:34:0x00e4, B:36:0x00ea, B:38:0x010e, B:39:0x0114, B:41:0x0126, B:45:0x013a, B:46:0x018e, B:49:0x01ca, B:53:0x01d4, B:54:0x0244, B:56:0x024a, B:58:0x0265, B:60:0x026d, B:62:0x0275, B:65:0x02aa, B:67:0x02b0, B:69:0x02b6, B:71:0x02c2, B:74:0x02e7, B:76:0x02d6, B:94:0x027d, B:95:0x0250, B:51:0x0238, B:100:0x00b8, B:104:0x0032), top: B:5:0x0019 }] */
    /* JADX WARN: Removed duplicated region for block: B:41:0x0126 A[Catch: Exception -> 0x02f1, TryCatch #0 {Exception -> 0x02f1, blocks: (B:6:0x0019, B:10:0x0036, B:12:0x0056, B:13:0x0068, B:16:0x0073, B:19:0x007a, B:20:0x0088, B:22:0x00a0, B:24:0x00a6, B:26:0x00ac, B:29:0x00c6, B:31:0x00ce, B:33:0x00de, B:34:0x00e4, B:36:0x00ea, B:38:0x010e, B:39:0x0114, B:41:0x0126, B:45:0x013a, B:46:0x018e, B:49:0x01ca, B:53:0x01d4, B:54:0x0244, B:56:0x024a, B:58:0x0265, B:60:0x026d, B:62:0x0275, B:65:0x02aa, B:67:0x02b0, B:69:0x02b6, B:71:0x02c2, B:74:0x02e7, B:76:0x02d6, B:94:0x027d, B:95:0x0250, B:51:0x0238, B:100:0x00b8, B:104:0x0032), top: B:5:0x0019 }] */
    /* JADX WARN: Removed duplicated region for block: B:49:0x01ca A[Catch: Exception -> 0x02f1, TryCatch #0 {Exception -> 0x02f1, blocks: (B:6:0x0019, B:10:0x0036, B:12:0x0056, B:13:0x0068, B:16:0x0073, B:19:0x007a, B:20:0x0088, B:22:0x00a0, B:24:0x00a6, B:26:0x00ac, B:29:0x00c6, B:31:0x00ce, B:33:0x00de, B:34:0x00e4, B:36:0x00ea, B:38:0x010e, B:39:0x0114, B:41:0x0126, B:45:0x013a, B:46:0x018e, B:49:0x01ca, B:53:0x01d4, B:54:0x0244, B:56:0x024a, B:58:0x0265, B:60:0x026d, B:62:0x0275, B:65:0x02aa, B:67:0x02b0, B:69:0x02b6, B:71:0x02c2, B:74:0x02e7, B:76:0x02d6, B:94:0x027d, B:95:0x0250, B:51:0x0238, B:100:0x00b8, B:104:0x0032), top: B:5:0x0019 }] */
    /* JADX WARN: Removed duplicated region for block: B:71:0x02c2 A[Catch: Exception -> 0x02f1, TryCatch #0 {Exception -> 0x02f1, blocks: (B:6:0x0019, B:10:0x0036, B:12:0x0056, B:13:0x0068, B:16:0x0073, B:19:0x007a, B:20:0x0088, B:22:0x00a0, B:24:0x00a6, B:26:0x00ac, B:29:0x00c6, B:31:0x00ce, B:33:0x00de, B:34:0x00e4, B:36:0x00ea, B:38:0x010e, B:39:0x0114, B:41:0x0126, B:45:0x013a, B:46:0x018e, B:49:0x01ca, B:53:0x01d4, B:54:0x0244, B:56:0x024a, B:58:0x0265, B:60:0x026d, B:62:0x0275, B:65:0x02aa, B:67:0x02b0, B:69:0x02b6, B:71:0x02c2, B:74:0x02e7, B:76:0x02d6, B:94:0x027d, B:95:0x0250, B:51:0x0238, B:100:0x00b8, B:104:0x0032), top: B:5:0x0019 }] */
    /* JADX WARN: Removed duplicated region for block: B:80:0x0300  */
    /* JADX WARN: Removed duplicated region for block: B:96:0x0242 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:98:0x0112  */
    /* JADX WARN: Removed duplicated region for block: B:99:0x00e2  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    /** Força a melhor qualidade: gera URLs candidatas em resolução máxima por site. */
    static java.util.List<java.lang.String> upgradedCandidates(java.lang.String url) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (url == null || url.isEmpty()) return out;
        String u = url;
        try {
            // Pinterest: qualquer tamanho -> originals
            java.util.regex.Matcher pin = PIN_IMAGE.matcher(u);
            if (pin.find()) {
                String rest = pin.group(2) + "/" + pin.group(3) + "/" + pin.group(4) + "/"
                        + pin.group(5).toLowerCase(Locale.ROOT) + "." + pin.group(6).toLowerCase(Locale.ROOT);
                out.add("https://i.pinimg.com/originals/" + rest);
                out.add("https://i.pinimg.com/736x/" + rest);
                return out;
            }
            // Instagram/Facebook CDN: remove parâmetros de corte/redimensionamento
            if (u.contains("cdninstagram") || u.contains("fbcdn")) {
                String clean = u.replaceAll("([?&])(stp|_nc_ht|_nc_cat|_nc_sid|oh|oe)=[^&]*", "$1")
                        .replaceAll("[?&]+$", "").replaceAll("\\?&", "?");
                // remove sufixo de tamanho tipo s150x150 / p1080x1080 no caminho
                clean = clean.replaceAll("/[sp][0-9]+x[0-9]+/", "/");
                if (!clean.equals(u)) out.add(clean);
            }
            // WordPress: imagem-300x200.jpg -> imagem.jpg (original)
            String wp = u.replaceAll("-[0-9]+x[0-9]+(\\.(jpe?g|png|webp|gif))", "$1");
            if (!wp.equals(u)) out.add(wp);
            // parâmetros comuns de largura/qualidade -> máximos
            String q = u.replaceAll("([?&])(w|width)=[0-9]+", "$1$2=2400")
                    .replaceAll("([?&])(h|height)=[0-9]+", "$1$2=2400")
                    .replaceAll("([?&])(q|quality)=[0-9]+", "$1$2=100")
                    .replaceAll("([?&])fit=crop", "$1fit=max");
            if (!q.equals(u) && !out.contains(q)) out.add(q);
            // sufixos de thumbnail comuns
            String thumb = u.replaceAll("(_thumb|_small|_medium|_preview|\\.thumb)(\\.(jpe?g|png|webp))", "$2");
            if (!thumb.equals(u) && !out.contains(thumb)) out.add(thumb);
        } catch (Exception ignored) { }
        return out;
    }

    private static Video videoFromRenderer(Map<String, Object> map) {
        Object obj = map.get("videoId");
        if (!(obj instanceof String)) {
            return null;
        }
        Video video = new Video();
        video.id = (String) obj;
        video.title = textOf(map.get("title"));
        if (video.title.isEmpty()) {
            video.title = textOf(map.get("headline"));
        }
        video.channel = textOf(map.get("ownerText"));
        if (video.channel.isEmpty()) {
            video.channel = textOf(map.get("longBylineText"));
        }
        if (video.channel.isEmpty()) {
            video.channel = textOf(map.get("shortBylineText"));
        }
        video.durationText = textOf(map.get("lengthText"));
        if (video.durationText.isEmpty()) {
            video.durationText = overlayDuration(map.get("thumbnailOverlays"));
        }
        video.durationSec = parseDurationSec(video.durationText);
        video.viewsText = textOf(map.get("viewCountText"));
        if (video.viewsText.isEmpty()) {
            video.viewsText = textOf(map.get("shortViewCountText"));
        }
        video.views = parseViews(video.viewsText);
        video.thumbUrl = bestThumbnail(map.get("thumbnail"));
        if (video.thumbUrl.isEmpty()) {
            video.thumbUrl = "https://i.ytimg.com/vi/" + video.id + "/hqdefault.jpg";
        }
        video.lang = guessLang(video.title, video.channel);
        if (video.title.isEmpty()) {
            return null;
        }
        return video;
    }

    public static WebImage webImageFromUrl(String str) {
        if (!isHttpUrl(str)) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(new String[]{str.trim(), "0"});
        return buildWebImage(arrayList, 0, 0, 0, 0, "");
    }

    public static String youtubeSearchFallbackUrl(String str) {
        return youtubeSearchUrl(str.trim() + " aula tutorial", "pt-BR", "BR");
    }

    public static String youtubeSearchUrl(String str, String str2, String str3) {
        try {
            return "https://www.youtube.com/results?search_query=" + URLEncoder.encode(str, "UTF-8") + "&hl=" + str2 + "&gl=" + str3 + "&sp=EgIQAQ%3D%3D";
        } catch (Exception unused) {
            return "https://www.youtube.com/results?search_query=" + str;
        }
    }
}
