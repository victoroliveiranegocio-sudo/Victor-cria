package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.webkit.CookieManager;
import android.webkit.MimeTypeMap;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Importação e download de imagens: galeria/arquivos, pasta do
 *  celular, Pinterest e sites. Extraído da MainActivity sem mudar
 *  comportamento (progresso, cancelamento e duplicadas iguais). */
final class ImportController {
    private ImportController() { }

    /** Teto de dimensão/pixels da imagem importada: bounds gigante
     *  (bomba de descompressão) não entra, mesmo decodificável. */
    static final int MAX_IMAGE_SIDE = 16384;
    static final long MAX_IMAGE_PIXELS = 160_000_000L;

    static boolean imageDimensionsOk(int width, int height) {
        return width > 0 && height > 0
                && width <= MAX_IMAGE_SIDE && height <= MAX_IMAGE_SIDE
                && (long) width * (long) height <= MAX_IMAGE_PIXELS;
    }

    /** Bounds + teto (e piso opcional da maior dimensão) numa
     *  leitura só. minMaxDimension=0 aceita pequena (última
     *  candidata), mas nunca gigante. */
    private static boolean acceptableImageFile(File file, int minMaxDimension) {
        if (file == null || !file.isFile() || file.length() == 0) return false;
        android.graphics.BitmapFactory.Options options =
                new android.graphics.BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return imageDimensionsOk(options.outWidth, options.outHeight)
                && Math.max(options.outWidth, options.outHeight)
                        >= minMaxDimension;
    }

    // Claims de dedupe compartilhados por pasta: lotes sobrepostos
    // (web/Pinterest/pasta/galeria) usam o MESMO conjunto, então a
    // mesma imagem não entra duas vezes por snapshot separado.
    private static final class ClaimSet {
        final Set<String> keys = Collections.synchronizedSet(new HashSet<>());
        int refs;
    }

    private static final java.util.Map<String, ClaimSet> CLAIMS =
            new java.util.HashMap<>();

    private static String claimKey(Store.Topic topic) {
        return topic != null && topic.id != null && !topic.id.isEmpty()
                ? "topic:" + topic.id
                : "topic@" + System.identityHashCode(topic);
    }

    private static Set<String> acquireClaims(MainActivity host, Store.Topic topic) {
        Set<String> fresh;
        synchronized (host.store) {
            fresh = host.store.sourceKeysFor(topic);
        }
        synchronized (CLAIMS) {
            ClaimSet claim = CLAIMS.get(claimKey(topic));
            if (claim == null) {
                claim = new ClaimSet();
                CLAIMS.put(claimKey(topic), claim);
            }
            claim.refs++;
            claim.keys.addAll(fresh);
            return claim.keys;
        }
    }

    private static void releaseClaims(Store.Topic topic, Set<String> keys) {
        synchronized (CLAIMS) {
            ClaimSet claim = CLAIMS.get(claimKey(topic));
            if (claim != null && claim.keys == keys && --claim.refs <= 0) {
                CLAIMS.remove(claimKey(topic));
            }
        }
    }

    static void askFolderAndDownload(MainActivity host, final List<NetUtil.WebImage> list, final String str) {
        if (list == null || list.isEmpty()) {
            return;
        }
        host.chooseDestinationFolder((str == null || str.trim().isEmpty()) ? null : str.trim(), new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda158
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                host.m25x9459f12d((Store.Topic) obj, list, str);
            }
        });
    }

    /* renamed from: downloadPinterestImages, reason: merged with bridge method [inline-methods] */
    static void m255xbdaf8d25(MainActivity host, final Store.Topic topic, final NetUtil.PinterestPage pinterestPage) {
        final ViewHolders.ImportProgress showImportProgress = ImportProgressViews.show(host, "Baixando do Pinterest");
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda264
            @Override // java.lang.Runnable
            public final void run() {
                host.m66xa062fcac(topic, pinterestPage, showImportProgress);
            }
        });
    }

    /* renamed from: downloadWebImages, reason: merged with bridge method [inline-methods] */
    static void m25x9459f12d(MainActivity host, final Store.Topic topic, final List<NetUtil.WebImage> list, final String str) {
        final ViewHolders.ImportProgress showImportProgress = ImportProgressViews.show(host, "Baixando para \"" + topic.name + "\"");
        final String currentSocialUrl = host.currentSocialUrl();
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda290
            @Override // java.lang.Runnable
            public final void run() {
                host.m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(topic, list, showImportProgress, currentSocialUrl, str);
            }
        });
    }

    static void finishImport(MainActivity host, final ViewHolders.ImportProgress importProgress, final Store.Topic topic, final int i, final int i2, final int i3, final boolean z, final String str) {
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda187
            @Override // java.lang.Runnable
            public final void run() {
                host.m81lambda$finishImport$301$comvictorvictorcriaMainActivity(importProgress, z, i, topic, i2, i3, str);
            }
        });
    }

    /* renamed from: importImages, reason: merged with bridge method [inline-methods] */
    static void m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity(MainActivity host, final Store.Topic topic, final List<Uri> list) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(24), host.dp(24), host.dp(24), host.dp(24));
        linearLayout.addView(new ProgressBar(host));
        final TextView text = host.text("  Importando 0 de " + list.size() + "…", 16.0f, Ui.TEXT, false);
        linearLayout.addView(text);
        final AlertDialog create = host.themedDialog().setView(linearLayout).setCancelable(false).create();
        create.show();
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda162
            @Override // java.lang.Runnable
            public final void run() {
                host.m93lambda$importImages$74$comvictorvictorcriaMainActivity(list, topic, text, create);
            }
        });
    }

    static void importImagesFromFolder(MainActivity host, final Store.Topic topic, final Uri uri) {
        try {
            host.getContentResolver().takePersistableUriPermission(uri, 1);
        } catch (Exception unused) {
        }
        final ViewHolders.ImportProgress showImportProgress = ImportProgressViews.show(host, "Importando da pasta");
        ImportProgressViews.update(host, showImportProgress, "Procurando imagens na pasta e subpastas…", 0, 0);
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda168
            @Override // java.lang.Runnable
            public final void run() {
                host.m96x24a9ecee(uri, showImportProgress, topic);
            }
        });
    }

    static /* synthetic */ void lambda$updateImportProgress$298(MainActivity host, ViewHolders.ImportProgress importProgress, String str, int i, int i2) {
        importProgress.label.setText(str);
        if (i > 0) {
            importProgress.bar.setIndeterminate(false);
            importProgress.bar.setMax(i);
            importProgress.bar.setProgress(Math.min(i2, i));
        }
    }

    static void pickImagesFor(MainActivity host, Store.Topic topic) {
        host.importTarget = topic;
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        intent.addFlags(1);
        try {
            host.startActivityForResult(intent, host.REQ_PICK_IMAGES);
        } catch (Exception unused) {
            pickImagesFromFiles(host, topic);
        }
    }

    static void pickImagesFromFiles(MainActivity host, Store.Topic topic) {
        host.importTarget = topic;
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        intent.addFlags(1);
        try {
            host.startActivityForResult(intent, host.REQ_PICK_IMAGES_FILES);
        } catch (Exception unused) {
            host.toast("Nenhum seletor de imagens encontrado no celular.");
        }
    }

    /* JADX WARN: Type inference failed for: r4v8 */
    static List<String[]> scanImageTree(MainActivity host, Uri uri) {
        Cursor cursor = null;
        Cursor cursor2 = null;
        Uri uri2 = uri;
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        ArrayDeque arrayDeque = new ArrayDeque();
        List<String[]> r4 = arrayList;
        try {
            arrayDeque.push(DocumentsContract.getTreeDocumentId(uri));
            String[] strArr = {"document_id", "_display_name", "mime_type"};
            boolean z = true;
            // tetos de varredura: árvore gigante/hostil não enche a
            // memória nem roda para sempre; o lote importa até o teto
            int dirsSeen = 0;
            while (!arrayDeque.isEmpty() && !host.importCancelled
                    && dirsSeen < FileUtil.MAX_IMPORT_DIRS
                    && arrayList.size() < FileUtil.MAX_IMPORT_ITEMS) {
                dirsSeen++;
                String str = (String) arrayDeque.pop();
                if (hashSet.add(str)) {
                    try {
                        cursor2 = host.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(uri2, str), strArr, null, null, null);
                    } catch (Exception unused) {
                        cursor2 = null;
                    } catch (Throwable th) {
                        th = th;
                        cursor = null;
                    }
                    if (cursor2 != null) {
                        try {
                            try {
                                int columnIndex = cursor2.getColumnIndex("document_id");
                                int columnIndex2 = cursor2.getColumnIndex("_display_name");
                                int columnIndex3 = cursor2.getColumnIndex("mime_type");
                                String str2 = null;
                                while (cursor2.moveToNext()) {
                                    String string = columnIndex >= 0 ? cursor2.getString(columnIndex) : str2;
                                    String string2 = columnIndex2 >= 0 ? cursor2.getString(columnIndex2) : str2;
                                    if (columnIndex3 >= 0) {
                                        str2 = cursor2.getString(columnIndex3);
                                    }
                                    if (arrayList.size() >= FileUtil.MAX_IMPORT_ITEMS) {
                                        break;
                                    }
                                    if (string != null) {
                                        if ("vnd.android.document/directory".equals(str2)) {
                                            arrayDeque.push(string);
                                        } else if (FileUtil.isImageDocument(string2, str2)) {
                                            Uri buildDocumentUriUsingTree = DocumentsContract.buildDocumentUriUsingTree(uri2, string);
                                            String[] strArr2 = new String[host.TAB_LESSONS];
                                            strArr2[0] = buildDocumentUriUsingTree.toString();
                                            try {
                                                strArr2[1] = string;
                                                if (string2 == null) {
                                                    string2 = "";
                                                }
                                                strArr2[2] = string2;
                                                String str3 = str2;
                                                if (str2 == null) {
                                                    str3 = "";
                                                }
                                                strArr2[3] = str3;
                                                arrayList.add(strArr2);
                                                uri2 = uri;
                                            } catch (Exception unused2) {
                                                if (z) {
                                                    if (cursor2 == null) {
                                                        return null;
                                                    }
                                                    cursor2.close();
                                                    return null;
                                                }
                                                r4 = arrayList;
                                                r4 = arrayList;
                                                if (cursor2 != null) {
                                                    cursor2.close();
                                                }
                                                uri2 = uri;
                                                z = false;
                                            }
                                        }
                                        uri2 = uri;
                                    }
                                    str2 = null;
                                }
                                if (cursor2 != null) {
                                    cursor2.close();
                                }
                                r4 = arrayList;
                            } catch (Throwable th2) {
                                Throwable th = th2;
                                cursor = cursor2;
                                if (cursor != null) {
                                    cursor.close();
                                }
                                throw new RuntimeException(th);
                            }
                        } catch (Exception unused3) {
                        }
                        uri2 = uri;
                        z = false;
                    } else {
                        if (z) {
                            if (cursor2 != null) {
                                cursor2.close();
                            }
                            return r4;
                        }
                        if (cursor2 != null) {
                            cursor2.close();
                        }
                    }
                }
            }
            return arrayList;
        } catch (Exception unused4) {
            return null;
        }
    }

    static void startFolderImagesImport(MainActivity host) {
        host.chooseDestinationFolder(null, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda31
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                host.m253xaab118b3((Store.Topic) obj);
            }
        });
    }

    static void startPinterestImport(MainActivity host, String str) {
        final String normalizePinterestUrl = NetUtil.normalizePinterestUrl(str);
        if (normalizePinterestUrl.isEmpty() || !NetUtil.isPinterestUrl(normalizePinterestUrl)) {
            host.toast("Cole um link do Pinterest. Ex.: pinterest.com/seuusuario/minha-pasta/");
            return;
        }
        host.store.pinterestUrl = normalizePinterestUrl;
        host.store.save();
        if (!host.isOnline()) {
            host.themedDialog().setTitle("Sem internet").setMessage("Baixar do Pinterest precisa de internet. Depois de baixadas, as imagens ficam salvas no app e funcionam 100% offline, inclusive na Prancheta.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        final ViewHolders.ImportProgress showImportProgress = ImportProgressViews.show(host, "Pinterest");
        ImportProgressViews.update(host, showImportProgress, "Abrindo a página pública e procurando as imagens…", 0, 0);
        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda173
            @Override // java.lang.Runnable
            public final void run() {
                host.m258x1a6d3642(normalizePinterestUrl, showImportProgress);
            }
        });
    }

    /* renamed from: lambda$downloadPinterestImages$307$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ boolean m64xb7e48bee(MainActivity host, ViewHolders.ImportProgress importProgress) {
        return importProgress.cancelled;
    }

    /* renamed from: lambda$downloadPinterestImages$308$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m65x2c23c44d(MainActivity host, NetUtil.PinImage pinImage, Set set, AtomicInteger atomicInteger, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ViewHolders.ImportProgress importProgress, int i, CountDownLatch countDownLatch) {
        boolean z;
        int incrementAndGet;
        StringBuilder sb;
        try {
            if (importProgress.cancelled) {
                incrementAndGet = atomicInteger4.get();
                sb = new StringBuilder("Baixando ");
            } else {
                String str = "pin:" + pinImage.key;
                if (set.add(str)) {
                    int tried = 0;
                    for (String str2 : pinImage.candidateUrls) {
                        if (++tried > FileUtil.MAX_CANDIDATE_URLS) break;
                        if (importProgress.cancelled) {
                            break;
                        }
                        File newImageFile = host.store.newImageFile(UrlUtil.extensionOfUrl(str2));
                        try {
                            NetUtil.downloadToFile(str2, newImageFile, new NetUtil.CancelFlag() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda150
                                @Override // com.victor.victorcria.NetUtil.CancelFlag
                                public final boolean isCancelled() {
                                    return host.m64xb7e48bee(importProgress);
                                }
                            });
                        } catch (Exception unused) {
                            newImageFile.delete();
                        }
                        // gigante em pixels: tenta a próxima candidata menor
                        if (acceptableImageFile(newImageFile, 0)) {
                            Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
                            imageItem.sourceKey = str;
                            imageItem.sourceOrigin = "web:" + str2;
                            synchronized (host.store) {
                                topic.images.add(imageItem);
                            }
                            if (atomicInteger2.incrementAndGet() % 20 == 0) {
                                synchronized (host.store) {
                                    topic.touch();
                                    host.store.save();
                                }
                            }
                            z = true;
                            return;
                        }
                        newImageFile.delete();
                    }
                    z = false;
                    if (!z && !importProgress.cancelled) {
                        atomicInteger3.incrementAndGet();
                    }
                    return;
                }
                atomicInteger.incrementAndGet();
                incrementAndGet = atomicInteger4.get();
                sb = new StringBuilder("Baixando ");
            }
            sb.append(incrementAndGet);
            sb.append(" de ");
            sb.append(i);
            sb.append(" para \"");
            sb.append(topic.name);
            sb.append("\"…");
        } finally {
            int incrementAndGet2 = atomicInteger4.incrementAndGet();
            ImportProgressViews.update(host, importProgress, "Baixando " + incrementAndGet2 + " de " + i + " para \"" + topic.name + "\"…", incrementAndGet2, i);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$downloadPinterestImages$309$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m66xa062fcac(MainActivity host, final Store.Topic topic, NetUtil.PinterestPage pinterestPage, final ViewHolders.ImportProgress importProgress) {
        Set synchronizedSet = acquireClaims(host, topic);
        try {
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = Math.min(pinterestPage.images.size(), FileUtil.MAX_IMPORT_ITEMS);
        ImportProgressViews.update(host, importProgress, "Baixando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(host.TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        int submittedPin = 0;
        for (final NetUtil.PinImage pinImage : pinterestPage.images) {
            if (++submittedPin > size) break;
            final Set set = synchronizedSet;
            final CountDownLatch countDownLatch2 = countDownLatch;
            Set set2 = synchronizedSet;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    host.m65x2c23c44d(pinImage, set, atomicInteger2, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
                }
            });
            newFixedThreadPool = executorService;
            countDownLatch = countDownLatch2;
            synchronizedSet = set2;
            size = size;
        }
        ExecutorService executorService2 = newFixedThreadPool;
        try {
            countDownLatch.await();
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
        executorService2.shutdownNow();
        synchronized (host.store) {
            topic.touch();
            host.store.save();
        }
        finishImport(host, importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, "Pinterest");
        } finally {
            releaseClaims(topic, synchronizedSet);
        }
    }

    /* renamed from: lambda$downloadWebImages$257$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ boolean m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(MainActivity host, ViewHolders.ImportProgress importProgress) {
        return importProgress.cancelled;
    }

    /* renamed from: lambda$downloadWebImages$258$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(MainActivity host, Set set, NetUtil.WebImage webImage, AtomicInteger atomicInteger, String str, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ViewHolders.ImportProgress importProgress, int i, CountDownLatch countDownLatch) {
        String str2 = null;
        int incrementAndGet;
        StringBuilder sb;
        try {
            if (importProgress.cancelled) {
                incrementAndGet = atomicInteger4.get();
                sb = new StringBuilder("Baixando ");
            } else {
                // dedupe também pela chave legada (hashCode) já salva
                boolean legacyDup = webImage.legacySourceKey != null
                        && !webImage.legacySourceKey.isEmpty()
                        && set.contains(webImage.legacySourceKey);
                if (!legacyDup && set.add(webImage.sourceKey)) {
                    if (webImage.legacySourceKey != null
                            && !webImage.legacySourceKey.isEmpty()) {
                        set.add(webImage.legacySourceKey);
                    }
                    boolean z = false;
                    int i2 = 0;
                    while (i2 < webImage.candidateUrls.size()
                            && i2 < FileUtil.MAX_CANDIDATE_URLS) {
                        String str3 = webImage.candidateUrls.get(i2);
                        boolean z2 = i2 == webImage.candidateUrls.size() - 1;
                        if (importProgress.cancelled) {
                            break;
                        }
                        File newImageFile = host.store.newImageFile(webImage.extension());
                        try {
                            str2 = CookieManager.getInstance().getCookie(str3);
                        } catch (Exception unused) {
                            str2 = null;
                        }
                        try {
                            try {
                                NetUtil.downloadToFile(str3, newImageFile, new NetUtil.CancelFlag() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda35
                                    @Override // com.victor.victorcria.NetUtil.CancelFlag
                                    public final boolean isCancelled() {
                                        return host.m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(importProgress);
                                    }
                                }, str2, str);
                                // última candidata pequena entra; gigante nunca
                                if (acceptableImageFile(newImageFile, z2 ? 0 : 180)) {
                                    Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
                                    imageItem.sourceKey = webImage.sourceKey;
                                    imageItem.sourceOrigin = "web:" + str3;
                                    synchronized (host.store) {
                                        topic.images.add(imageItem);
                                    }
                                    if (atomicInteger2.incrementAndGet() % 20 == 0) {
                                        synchronized (host.store) {
                                            topic.touch();
                                            host.store.save();
                                        }
                                    }
                                    z = true;
                                    break;
                                }
                                newImageFile.delete();
                            } catch (Exception unused2) {
                                newImageFile.delete();
                            }
                        } catch (Exception unused3) {
                        }
                        i2++;
                    }
                    if (!z && !importProgress.cancelled) {
                        atomicInteger3.incrementAndGet();
                    }
                    return;
                }
                atomicInteger.incrementAndGet();
                incrementAndGet = atomicInteger4.get();
                sb = new StringBuilder("Baixando ");
            }
            sb.append(incrementAndGet);
            sb.append(" de ");
            sb.append(i);
            sb.append(" para \"");
            sb.append(topic.name);
            sb.append("\"…");
        } finally {
            int incrementAndGet2 = atomicInteger4.incrementAndGet();
            ImportProgressViews.update(host, importProgress, "Baixando " + incrementAndGet2 + " de " + i + " para \"" + topic.name + "\"…", incrementAndGet2, i);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$downloadWebImages$259$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(MainActivity host, final Store.Topic topic, List list, final ViewHolders.ImportProgress importProgress, final String str, String str2) {
        Set synchronizedSet = acquireClaims(host, topic);
        try {
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = Math.min(list.size(), FileUtil.MAX_IMPORT_ITEMS);
        ImportProgressViews.update(host, importProgress, "Baixando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(host.TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        Iterator it = list.iterator();
        int submittedWeb = 0;
        while (it.hasNext() && submittedWeb < size) {
            submittedWeb++;
            final NetUtil.WebImage webImage = (NetUtil.WebImage) it.next();
            final Set set = synchronizedSet;
            final CountDownLatch countDownLatch2 = countDownLatch;
            Set set2 = synchronizedSet;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda244
                @Override // java.lang.Runnable
                public final void run() {
                    host.m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(set, webImage, atomicInteger2, str, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
                }
            });
            newFixedThreadPool = executorService;
            countDownLatch = countDownLatch2;
            synchronizedSet = set2;
            size = size;
        }
        ExecutorService executorService2 = newFixedThreadPool;
        try {
            countDownLatch.await();
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
        executorService2.shutdownNow();
        synchronized (host.store) {
            topic.touch();
            host.store.save();
        }
        finishImport(host, importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, (str2 == null || str2.isEmpty()) ? "Redes sociais" : str2);
        } finally {
            releaseClaims(topic, synchronizedSet);
        }
    }

    /* renamed from: lambda$finishImport$299$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m79lambda$finishImport$299$comvictorvictorcriaMainActivity(MainActivity host, Store.Topic topic, DialogInterface dialogInterface, int i) {
        host.socialWebOpen = false;
        host.closeSocialPopup(false);
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (host.socialWebView != null) {
            try { host.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        host.currentTopic = topic;
        host.tab = 1;
        host.exitSelection();
        host.render();
    }

    /* renamed from: lambda$finishImport$300$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m80lambda$finishImport$300$comvictorvictorcriaMainActivity(MainActivity host, DialogInterface dialogInterface, int i) {
        // Dentro de um site, nao reconstruir a tela: o WebView fica onde
        // Victor estava (reconstruir jogava a pagina de volta ao topo).
        if (!host.socialWebOpen) {
            host.render();
        }
    }

    /* renamed from: lambda$finishImport$301$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m81lambda$finishImport$301$comvictorvictorcriaMainActivity(MainActivity host, ViewHolders.ImportProgress importProgress, boolean z, int i, final Store.Topic topic, int i2, int i3, String str) {
        importProgress.dialog.dismiss();
        StringBuilder sb = new StringBuilder();
        if (z) {
            sb.append("Importação cancelada.\n\n");
        }
        sb.append(i);
        sb.append(i == 1 ? " imagem baixada e salva" : " imagens baixadas e salvas");
        sb.append(" na pasta \"");
        sb.append(topic.name);
        sb.append("\".");
        if (i2 > 0) {
            sb.append("\n");
            sb.append(i2);
            sb.append(" já estavam na pasta (não duplicou).");
        }
        if (i3 > 0) {
            sb.append("\n");
            sb.append(i3);
            sb.append(" não deu para baixar/copiar.");
        }
        sb.append("\n\nElas já estão no celular: funcionam offline, dá para selecionar na pasta e enviar para a Prancheta, colar com outras ideias, notas e conexões.");
        final Store.Board pinBoard = host.pendingPinterestBoard;
        final java.util.Set<String> pinBefore = host.pendingPinterestBeforeIds;
        if (pinBoard != null) {
            host.pendingPinterestBoard = null;
            host.pendingPinterestBeforeIds = null;
        }
        if (pinBoard != null && "Pinterest".equals(str)) {
            java.util.List<Store.ImageItem> novas = new java.util.ArrayList<>();
            for (Store.ImageItem img : topic.images) {
                if (pinBefore == null || !pinBefore.contains(img.id)) novas.add(img);
            }
            if (!novas.isEmpty()) {
                sb.append("\n\nToque em \"Escolher pra prancheta\" para selecionar quais das novas entram na prancheta agora.");
                AlertDialog pinDialog = host.themedDialog().setTitle(str).setMessage(sb.toString())
                    .setPositiveButton("Escolher pra prancheta", (d, w) ->
                        host.askImagesListToImportToBoard(pinBoard, topic, novas,
                            "Imagens novas do Pinterest — toque nas que vão pra prancheta:"))
                    .setNeutralButton("Abrir a pasta", (d, w) ->
                        m79lambda$finishImport$299$comvictorvictorcriaMainActivity(host, topic, d, w))
                    .setNegativeButton("Agora não", null).show();
                host.stylePopup(pinDialog);
                return;
            }
        }
        host.themedDialog().setTitle(str).setMessage(sb.toString()).setPositiveButton("Abrir a pasta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda184
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i4) {
                host.m79lambda$finishImport$299$comvictorvictorcriaMainActivity(topic, dialogInterface, i4);
            }
        }).setNegativeButton("Agora não", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda185
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i4) {
                host.m80lambda$finishImport$300$comvictorvictorcriaMainActivity(dialogInterface, i4);
            }
        }).show();
    }

    /* renamed from: lambda$importImages$72$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m91lambda$importImages$72$comvictorvictorcriaMainActivity(MainActivity host, Uri uri, Store.Topic topic, AtomicInteger atomicInteger, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, final TextView textView, final int i, CountDownLatch countDownLatch) throws Exception {
        // um item ruim não quebra o lote nem conta duas vezes: cópia com
        // try-with-resources, parcial apagado no erro, falha contada uma
        // vez aqui (o chamador só conta se algo escapar daqui, o que não
        // acontece para erro de item) e progresso avançado uma vez só
        File newImageFile = null;
        Set<String> claims = acquireClaims(host, topic);
        try {
            String key = "local:" + uri.toString();
            if (!claims.add(key)) return; // já importada/duplicada no lote
            String type = host.getContentResolver().getType(uri);
            String extensionFromMimeType = type != null ? MimeTypeMap.getSingleton().getExtensionFromMimeType(type) : null;
            // extensão de fora nunca vira subcaminho no nome do arquivo
            extensionFromMimeType = FileUtil.safeExtension(extensionFromMimeType);
            newImageFile = host.store.newImageFile(extensionFromMimeType);
            try (InputStream openInputStream = host.getContentResolver().openInputStream(uri)) {
                if (openInputStream == null) throw new IllegalStateException("sem acesso");
                // streaming com teto: parcial é apagado no catch abaixo
                FileUtil.copyLimitedToFile(openInputStream, newImageFile,
                        FileUtil.MAX_IMAGE_BYTES, null);
            }
            if (!acceptableImageFile(newImageFile, 0)) {
                throw new IllegalStateException("não é imagem legível");
            }
            Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
            imageItem.sourceKey = key;
            imageItem.sourceOrigin = key;
            synchronized (host.store) {
                topic.images.add(imageItem);
            }
            newImageFile = null; // entrou na pasta: não é mais parcial
            atomicInteger.incrementAndGet();
        } catch (Exception unused) {
            if (newImageFile != null) newImageFile.delete();
            atomicInteger2.incrementAndGet();
        } finally {
            releaseClaims(topic, claims);
            final int done = atomicInteger3.incrementAndGet();
            host.runOnUiThread(() -> textView.setText("  Importando " + done + " de " + i + "…"));
        }
    }

    /* renamed from: lambda$importImages$73$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m92lambda$importImages$73$comvictorvictorcriaMainActivity(MainActivity host, AlertDialog alertDialog, Store.Topic topic, int i, int i2) {
        alertDialog.dismiss();
        host.socialWebOpen = false;
        host.closeSocialPopup(false);
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (host.socialWebView != null) {
            try { host.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        host.currentTopic = topic;
        host.tab = 1;
        host.render();
        if (i == 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(i2);
            sb.append(i2 == 1 ? " imagem adicionada." : " imagens adicionadas.");
            host.toast(sb.toString());
            return;
        }
        host.toast(i2 + " adicionadas, " + i + " falharam (talvez sem espaço livre).");
    }

    /* renamed from: lambda$importImages$74$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m93lambda$importImages$74$comvictorvictorcriaMainActivity(MainActivity host, List list, final Store.Topic topic, final TextView textView, final AlertDialog alertDialog) {
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        AtomicInteger atomicInteger3 = new AtomicInteger();
        final int size = list.size();
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(host.TAB_LESSONS);
        final CountDownLatch countDownLatch = new CountDownLatch(size);
        Iterator it = list.iterator();
        while (it.hasNext()) {
            final Uri uri = (Uri) it.next();
            final AtomicInteger atomicInteger4 = atomicInteger3;
            newFixedThreadPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda221
                @Override // java.lang.Runnable
                public final void run() {
                    try { host.m91lambda$importImages$72$comvictorvictorcriaMainActivity(uri, topic, atomicInteger, atomicInteger2, atomicInteger4, textView, size, countDownLatch); }
                    catch (Exception e) { atomicInteger2.incrementAndGet(); }
                    finally { countDownLatch.countDown(); }
                }
            });
            atomicInteger3 = atomicInteger3;
        }
        try {
            countDownLatch.await();
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
        newFixedThreadPool.shutdownNow();
        synchronized (host.store) {
            topic.touch();
            host.store.save();
        }
        int i = atomicInteger.get();
        int i2 = atomicInteger2.get();
        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda222
            @Override // java.lang.Runnable
            public final void run() {
                host.m92lambda$importImages$73$comvictorvictorcriaMainActivity(alertDialog, topic, i2, i);
            }
        });
    }

    /* renamed from: lambda$importImagesFromFolder$311$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m94x3c2b7c30(MainActivity host, ViewHolders.ImportProgress importProgress) {
        importProgress.dialog.dismiss();
        host.toast("Não consegui ler essa pasta. Tente escolher de novo.");
    }

    static /* synthetic */ void m95xb06ab48f(MainActivity host, String[] strArr, java.util.Set set, AtomicInteger dup, Store.Topic topic, AtomicInteger saved, AtomicInteger failed, AtomicInteger progress, ViewHolders.ImportProgress importProgress, int total, CountDownLatch countDownLatch) {
        File newImageFile = null;
        try {
            if (importProgress.cancelled) return;
            String uriStr = strArr != null && strArr.length > 0 ? strArr[0] : "";
            String key = "local:" + uriStr;
            if (!set.add(key)) { dup.incrementAndGet(); return; }
            Uri uri = Uri.parse(uriStr);
            String mime = strArr.length > 3 ? strArr[3] : "";
            String ext = mime != null && mime.contains("/") ? mime.substring(mime.lastIndexOf('/') + 1) : "jpg";
            ext = FileUtil.safeExtension(ext);
            newImageFile = host.store.newImageFile(ext);
            try (InputStream in = host.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("sem acesso");
                // teto + cancelamento durante a cópia (não só antes):
                // parcial apagado no catch, sem contar como falha
                FileUtil.copyLimitedToFile(in, newImageFile,
                        FileUtil.MAX_IMAGE_BYTES,
                        () -> importProgress.cancelled);
            }
            if (!acceptableImageFile(newImageFile, 0)) throw new IllegalStateException("não é imagem legível");
            Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
            imageItem.sourceKey = key;
            imageItem.sourceOrigin = key;
            synchronized (host.store) { topic.images.add(imageItem); }
            if (saved.incrementAndGet() % 20 == 0) {
                synchronized (host.store) { topic.touch(); host.store.save(); }
            }
            newImageFile = null;
        } catch (Exception e) {
            if (newImageFile != null) newImageFile.delete();
            if (!importProgress.cancelled) failed.incrementAndGet();
        } finally {
            int done = progress.incrementAndGet();
            ImportProgressViews.update(host, importProgress, "Copiando " + done + " de " + total + " para \"" + topic.name + "\"…", done, total);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$importImagesFromFolder$313$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m96x24a9ecee(MainActivity host, Uri uri, final ViewHolders.ImportProgress importProgress, final Store.Topic topic) {
        List<String[]> scanImageTree = scanImageTree(host, uri);
        if (scanImageTree == null) {
            host.releaseTreePermission(uri);
            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda272
                @Override // java.lang.Runnable
                public final void run() {
                    host.m94x3c2b7c30(importProgress);
                }
            });
            return;
        }
        final Set synchronizedSet = acquireClaims(host, topic);
        try {
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = scanImageTree.size();
        ImportProgressViews.update(host, importProgress, "Copiando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(host.TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        for (final String[] strArr : scanImageTree) {
            final CountDownLatch countDownLatch2 = countDownLatch;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda273
                @Override // java.lang.Runnable
                public final void run() {
                    host.m95xb06ab48f(strArr, synchronizedSet, atomicInteger2, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
                }
            });
            newFixedThreadPool = executorService;
            countDownLatch = countDownLatch2;
            size = size;
        }
        ExecutorService executorService2 = newFixedThreadPool;
        try {
            countDownLatch.await();
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
        executorService2.shutdownNow();
        synchronized (host.store) {
            topic.touch();
            host.store.save();
        }
        host.releaseTreePermission(uri);
        finishImport(host, importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, "Pasta do celular");
        } finally {
            releaseClaims(topic, synchronizedSet);
        }
    }

    /* renamed from: lambda$showImportProgress$297$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m212lambda$showImportProgress$297$comvictorvictorcriaMainActivity(MainActivity host, DialogInterface dialogInterface, int i) {
        host.importCancelled = true;
    }

    /* renamed from: lambda$startFolderImagesImport$310$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m253xaab118b3(MainActivity host, Store.Topic topic) {
        host.importFolderTarget = topic;
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");
        intent.addFlags(65);
        try {
            host.startActivityForResult(intent, host.REQ_PICK_IMPORT_FOLDER);
        } catch (Exception unused) {
            host.toast("Nenhum seletor de pastas encontrado no celular.");
        }
    }

    /* renamed from: lambda$startPinterestImport$302$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m254x497054c6(MainActivity host, ViewHolders.ImportProgress importProgress) {
        importProgress.dialog.dismiss();
        host.themedDialog().setTitle("Não consegui abrir esse link").setMessage("O Pinterest pode ter bloqueado a leitura ou o link não é de uma pasta pública. Confira se a pasta é pública e tente de novo — ou use \"Importar imagens de uma pasta do celular\", que é 100% offline.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$startPinterestImport$304$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m256x31eec584(MainActivity host, String str, final NetUtil.PinterestPage pinterestPage, DialogInterface dialogInterface, int i) {
        host.chooseDestinationFolder(str, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda121
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                host.m255xbdaf8d25((Store.Topic) obj, pinterestPage);
            }
        });
    }

    /* renamed from: lambda$startPinterestImport$305$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m257xa62dfde3(MainActivity host, ViewHolders.ImportProgress importProgress, final NetUtil.PinterestPage pinterestPage) {
        importProgress.dialog.dismiss();
        if (pinterestPage.images.isEmpty()) {
            host.themedDialog().setTitle("Nenhuma imagem encontrada").setMessage("Não achei imagens públicas nesse link. Pastas privadas/secretas não entram sem login (o app nunca pede sua senha). Se a pasta é pública, tente colar o link direto dela (board), não só o do perfil.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        final String boardNameFromUrl = pinterestPage.title.isEmpty() ? NetUtil.boardNameFromUrl(pinterestPage.finalUrl) : pinterestPage.title;
        String str = pinterestPage.profileUrl ? "\n\n⚠ Esse é link de perfil: vêm as imagens visíveis nele. Para uma pasta inteira, cole o link da pasta (board)." : "";
        host.themedDialog().setTitle("Baixar " + pinterestPage.images.size() + " imagens?").setMessage("As imagens serão BAIXADAS para dentro do app, na maior resolução que o link público permitir, e viram imagens normais da pasta escolhida — offline e usáveis na Prancheta.".concat(str)).setPositiveButton("Escolher pasta e baixar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda34
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                host.m256x31eec584(boardNameFromUrl, pinterestPage, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$startPinterestImport$306$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void m258x1a6d3642(MainActivity host, String str, final ViewHolders.ImportProgress importProgress) {
        try {
            final NetUtil.PinterestPage fetchPinterest = NetUtil.fetchPinterest(str);
            if (!importProgress.cancelled) {
                host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda16
                    @Override // java.lang.Runnable
                    public final void run() {
                        host.m257xa62dfde3(importProgress, fetchPinterest);
                    }
                });
                return;
            }
            AlertDialog alertDialog = importProgress.dialog;
            Objects.requireNonNull(alertDialog);
            host.runOnUiThread(new MainActivity$$ExternalSyntheticLambda15(alertDialog));
        } catch (Exception unused) {
            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    host.m254x497054c6(importProgress);
                }
            });
        }
    }
}
