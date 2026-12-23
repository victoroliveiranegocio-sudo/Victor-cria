package com.victor.victorcria;

/** Política pura de abertura externa de PDF: caminho real a
 *  partir do documentId SAF, limiar de PDF pesado e ordem de
 *  tentativa dos leitores com o último que funcionou na frente.
 *  Sem Android aqui para poder testar na JVM. */
public final class PdfOpenPolicy {
    /** A partir daqui o usuário recebe retorno imediato. */
    public static final long HEAVY_BYTES = 8L * 1024L * 1024L;

    public static final String[] XIAOMI_READERS = {
            "cn.wps.xiaomi.abroad.lite",
            "com.android.fileexplorer",
            "com.mi.android.globalFileexplorer"};

    private PdfOpenPolicy() { }

    public static boolean isHeavy(long fileSize) {
        return fileSize >= HEAVY_BYTES;
    }

    /** documentId do ExternalStorageProvider
     *  ("primary:Download/livro.pdf", "1234-ABCD:Livros/x.pdf")
     *  vira caminho real; qualquer outro formato devolve null e
     *  a abertura segue pela URI SAF de sempre. */
    public static String realPathFromDocumentId(String documentId) {
        if (documentId == null) return null;
        int colon = documentId.indexOf(':');
        if (colon <= 0 || colon == documentId.length() - 1) return null;
        String volume = documentId.substring(0, colon);
        String rel = documentId.substring(colon + 1);
        if (rel.startsWith("/") || rel.contains("..")) return null;
        if ("primary".equals(volume)) {
            return "/storage/emulated/0/" + rel;
        }
        if (!volume.matches("[A-Za-z0-9_-]+")) return null;
        return "/storage/" + volume + "/" + rel;
    }

    /** Leitores a tentar: o que já funcionou primeiro (sem
     *  resolveActivity nos demais), depois a ordem conhecida. */
    public static String[] readerOrder(String cachedPackage) {
        if (cachedPackage == null || cachedPackage.isEmpty()) {
            return XIAOMI_READERS.clone();
        }
        String[] out = new String[XIAOMI_READERS.length + 1];
        out[0] = cachedPackage;
        int i = 1;
        for (String pkg : XIAOMI_READERS) {
            if (!pkg.equals(cachedPackage)) out[i++] = pkg;
        }
        return java.util.Arrays.copyOf(out, i);
    }
}
