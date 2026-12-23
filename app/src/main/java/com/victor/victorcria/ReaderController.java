package com.victor.victorcria;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.UriPermission;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.PdfUtil;
import com.victor.victorcria.Store;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** Núcleo de Livros + leitor de PDF: aba de livros, importação,
 *  varredura da pasta, abertura/renderização de páginas (contínuo
 *  e página inteira) e estado reader*. Extraído da MainActivity
 *  sem mudar comportamento; a Activity mantém delegações finas. */
final class ReaderController {
    private final MainActivity host;

    ReaderController(MainActivity host) {
        this.host = host;
        this.readerSavePending = () -> host.saveStoreAsyncCoalesced();
    }

    BaseAdapter bookAdapter;

    TextView bookEmpty;

    Store.Book readerBook;

    ProgressBar readerLoading;

    Button readerNextButton;

    TextView readerPageLabel;

    Button readerPrevButton;

    PdfUtil.Session readerSession;

    ZoomImageView readerZoom;

    View readerTopBar;

    View readerBottomBar;

    View readerHint;

    int readerAdvanceFrom = -1;

    final List<Store.Book> filteredBooks = new ArrayList();

    int bookSortMode = 0;

    String bookFolderWarning = "";

    volatile int bookScanGeneration = 0;

    boolean readerOpen = false;

    boolean readerBuilt = false;

    int readerPage = 0;

    int readerPageCount = 0;

    int readerMode = 1; // rolagem contínua por padrão // 0 página inteira, 1 uma abaixo da outra, 2 lado a lado

    // Leitura contínua: geometria do composto (anterior+atual+próxima) e avanço sem corte

    int readerPrevSize = 0;

    int readerCurrStart = 0; // início da página atual dentro da faixa de 5

    int readerCurrCross = 0;

    int readerCurrSize = 0;

    int readerNextSize = 0;

    boolean readerAdvancing = false;

    final Runnable readerSavePending;

    volatile long lastReaderPanMs = 0L;

    // camada única estilo Xodo: faixa instalada é uma camada só;
    // avançar dentro dela não reinstala nem renderiza nada
    int stripCenterPage = -1;
    final int[] stripSlotSizes = new int[5];
    final int[] stripSlotStarts = new int[5];

    float pendingReaderShiftX = 0f;

    float pendingReaderShiftY = 0f;

    boolean pendingReaderSeamless = false;

    int pendingReaderOldOffset = 0; // início da página de origem na faixa antiga

    final java.util.Map<String, Bitmap> readerPageCache = new java.util.LinkedHashMap<>(16, 0.75f, true); // LRU: get renova, voltar não expulsa o trio

    volatile int readerRenderToken = 0;

    // fila dedicada do leitor: render de página não disputa com
    // Drive/miniaturas/busca no ioPool geral (era parte do
    // travamento ao rolar rápido)
    final java.util.concurrent.ExecutorService readerPool =
            java.util.concurrent.Executors.newFixedThreadPool(2);

    // Camada de detalhe do zoom: recortes nítidos da região visível
    // desenhados SOBRE a faixa base, na mesma geometria (a faixa não
    // muda de tamanho/escala, então não há snap nem perda de inércia:
    // quem rola/pinça é o ZoomImageView de sempre; o recorte só
    // troca o borrão por pixel de verdade quando o zoom assenta).
    View readerDetailOverlay;

    java.util.List<Bitmap> detailStripPages;

    int[] detailStripOffsets;

    int detailStripCenterPage = -1;

    boolean detailStripVertical = true;

    float detailContentW = 0f;

    float detailContentH = 0f;

    static final class DetailTile {
        int page;
        float[] region;
        float scale;
        Bitmap bmp;
        long installedAt;
    }

    final java.util.List<DetailTile> detailTiles = new java.util.ArrayList<>();

    volatile int detailGeneration = 0;

    final Runnable detailPending = () -> checkReaderDetail();

    /* JADX INFO: Access modifiers changed from: private */

    public void bookAddOptions() {

        host.themedDialog().setTitle("Adicionar livros").setItems(new String[]{"📁  Escolher pasta de PDFs", "+  Adicionar PDFs individuais"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda95

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i) {

                m35lambda$bookAddOptions$92$comvictorvictorcriaMainActivity(dialogInterface, i);

            }

        }).show();

    }

    /* JADX INFO: Access modifiers changed from: private */

    public int bookColumns() {

        return host.adaptiveColumns(3, 150, 5);

    }

    PdfUtil.FdSupplier bookFdSupplier(final Store.Book book) {

        return new PdfUtil.FdSupplier() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda247

            @Override // com.victor.victorcria.PdfUtil.FdSupplier

            public final ParcelFileDescriptor open() throws java.io.IOException {

                return m36lambda$bookFdSupplier$80$comvictorvictorcriaMainActivity(book);

            }

        };

    }

    void bookOptions(final Store.Book book) {

        boolean z = (book.sourceFolderUri == null || book.sourceFolderUri.isEmpty()) ? false : true;

        ArrayList arrayList = new ArrayList();

        arrayList.add("Abrir livro");

        if (book.lastPage > 0) {

            arrayList.add("Recomeçar do início");

        }

        arrayList.add("Renomear");

        arrayList.add(z ? "Remover da biblioteca" : "Excluir livro");

        host.themedDialog().setTitle(book.title).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda165

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i) {

                m38lambda$bookOptions$96$comvictorvictorcriaMainActivity(arrayList, book, dialogInterface, i);

            }

        }).show();

    }

    void closeReader() {

        Store.Book book = this.readerBook;

        if (book != null) {

            book.lastPage = this.readerPage;

            host.store.save();

        }

        closeReaderSession();

        this.readerOpen = false;

        this.readerBuilt = false;

        this.readerBook = null;

        host.tab = 3;

        host.render();

    }

    /** Fecha o leitor para trocar de aba pelo menu: salva a
     *  página e limpa a sessão sem renderizar a biblioteca no meio
     *  do caminho (quem renderiza é a aba escolhida). */
    void closeReaderForNavigation() {
        Store.Book book = this.readerBook;
        if (book != null) {
            book.lastPage = this.readerPage;
            host.store.save();
        }
        closeReaderSession();
        this.readerOpen = false;
        this.readerBuilt = false;
        this.readerBook = null;
    }

    void closeReaderSession() {

        this.readerAdvanceFrom = -1;

        this.readerPrevSize = 0;

        this.readerCurrSize = 0;

        this.readerNextSize = 0;

        this.readerRenderToken++;

        synchronized (this.readerPageCache) { this.readerPageCache.clear(); }

        this.detailGeneration++;
        this.detailTiles.clear();
        this.detailStripPages = null;
        this.detailStripOffsets = null;
        this.detailStripCenterPage = -1;
        host.mainHandler.removeCallbacks(this.detailPending);
        if (this.readerDetailOverlay != null) {
            this.readerDetailOverlay.invalidate();
        }

        this.readerAdvancing = false;

        this.pendingReaderShiftX = 0f;

        this.pendingReaderShiftY = 0f;

                this.pendingReaderSeamless = false;

        PdfUtil.Session session = this.readerSession;

        if (session != null) {

            this.readerSession = null;

            // fora da UI: nao espera render em curso na trava
            session.requestCloseAsync(readerPool);

        }

    }

    void confirmDeleteBook(final Store.Book book) {

        String str = null;

        boolean z = (book.sourceFolderUri == null || book.sourceFolderUri.isEmpty()) ? false : true;

        String str2 = z ? "Remover da biblioteca?" : "Excluir livro?";

        StringBuilder sb = new StringBuilder();

        if (z) {

            str = "\"" + book.title + "\" sai da biblioteca. O arquivo PDF na sua pasta NÃO é apagado.";

        } else {

            str = "\"" + book.title + "\" sai do app. O arquivo original no celular não é afetado.";

        }

        sb.append(str);

        sb.append(host.trashNote());

        String str3 = "";

        if (!host.store.trashEnabled && z) {

            str3 = " Ele não volta ao atualizar a pasta.";

        }

        sb.append(str3);

        host.confirmDelete(str2, sb.toString(), z ? "Remover" : "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda116

            @Override // java.lang.Runnable

            public final void run() {

                m52lambda$confirmDeleteBook$97$comvictorvictorcriaMainActivity(book);

            }

        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda117

            @Override // java.lang.Runnable

            public final void run() {

                m53lambda$confirmDeleteBook$98$comvictorvictorcriaMainActivity(book, z);

            }

        });

    }

    void confirmRemoveBookFolder() {

        host.themedDialog().setTitle("Remover pasta escolhida?").setMessage("Os livros dessa pasta saem da biblioteca. Nenhum arquivo é apagado do celular, e você pode escolher a pasta de novo quando quiser.").setPositiveButton("Remover", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda196

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i) {

                m58xb9ddcc6b(dialogInterface, i);

            }

        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();

    }

    void enrichPageCounts(int i, List<Store.Book> list) {

        int i2 = 0;

        for (Store.Book book : list) {

            if (i != this.bookScanGeneration) {

                return;

            }

            if (book.pageCount <= 0) {

                book.pageCount = PdfUtil.pageCount(bookFdSupplier(book));

                i2++;

                if (i2 % 20 == 0) {

                    host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda197

                        @Override // java.lang.Runnable

                        public final void run() {

                            m75lambda$enrichPageCounts$104$comvictorvictorcriaMainActivity();

                        }

                    });

                }

            }

        }

        if (i2 > 0) {

            synchronized (host.store) {

                host.store.save();

            }

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda198

                @Override // java.lang.Runnable

                public final void run() {

                    m76lambda$enrichPageCounts$105$comvictorvictorcriaMainActivity();

                }

            });

        }

    }

    void goToReaderPage(int i) {

        int i2 = this.readerPageCount;

        int max = i2 > 0 ? Math.max(0, Math.min(i, i2 - 1)) : Math.max(0, i);

        if (max == this.readerPage && this.readerSession != null) {

            updateReaderChrome();

            return;

        }

        this.readerPage = max;

        this.readerAdvanceFrom = -1;

        this.readerAdvancing = false;

        this.pendingReaderShiftX = 0f;

        this.pendingReaderShiftY = 0f;

                this.pendingReaderSeamless = false;

        Store.Book book = this.readerBook;

        if (book != null) {

            book.lastPage = max;

            host.saveStoreAsyncCoalesced();

        }

        renderReaderPage();

    }

    boolean hasBookFolderPermission() {

        if (host.store.booksFolderUri != null && !host.store.booksFolderUri.isEmpty()) {

            Uri parse = Uri.parse(host.store.booksFolderUri);

            for (UriPermission uriPermission : host.getContentResolver().getPersistedUriPermissions()) {

                if (uriPermission.isReadPermission() && parse.equals(uriPermission.getUri())) {

                    return true;

                }

            }

        }

        return false;

    }

    void importBooks(final List<Uri> list) {

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(0);

        linearLayout.setGravity(16);

        linearLayout.setPadding(host.dp(24), host.dp(24), host.dp(24), host.dp(24));

        linearLayout.addView(new ProgressBar(host));

        linearLayout.addView(host.text("  Importando livros…", 16.0f, Ui.TEXT, false));

        final AlertDialog create = host.themedDialog().setView(linearLayout).setCancelable(false).create();

        create.show();

        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda118

            @Override // java.lang.Runnable

            public final void run() {

                try { m90lambda$importBooks$107$comvictorvictorcriaMainActivity(list, create); }
                catch (Throwable e) {
                    host.runOnUiThread(() -> { create.dismiss();
                        host.toast("Não consegui importar os livros."); });
                }

            }

        });

    }

    /** Chave da capa com tamanho/paginas/mtime: PDF trocado por
     *  fora nao mostra capa velha. */
    static String bookThumbKey(String id, long fileSize,
            int pageCount, long mtime, long length) {
        return MenuNavigation.bookThumbKey(id, fileSize,
                pageCount, mtime, length);
    }

    private String bookThumbKey(Store.Book book) {
        long mtime = 0L;
        long length = 0L;
        try {
            if (book.fileName != null && !book.fileName.isEmpty()) {
                java.io.File file = host.store.bookFile(book);
                if (file.isFile()) {
                    mtime = file.lastModified();
                    length = file.length();
                }
            }
        } catch (Exception ignored) { }
        if (length == 0L && book.uri != null) {
            length = book.uri.hashCode();
        }
        return bookThumbKey(book.id, book.fileSize,
                book.pageCount, mtime, length);
    }

    /** Assinatura com titulo/capa/progresso: mudar qualquer um
     *  notifica/reconstrói a grade de livros. */
    static String bookListSignature(
            java.util.List<Store.Book> books) {
        StringBuilder sb = new StringBuilder();
        if (books != null) {
            for (Store.Book b : books) {
                sb.append(b.id).append(':')
                        .append(b.title == null ? "" : b.title)
                        .append(':').append(b.lastPage)
                        .append(':').append(b.pageCount)
                        .append(':').append(b.fileSize)
                        .append(':')
                        .append(b.folderPath == null
                                ? "" : b.folderPath)
                        .append(';');
            }
        }
        return sb.toString();
    }

    public void loadBookThumbInto(final ImageView imageView, final TextView textView, final Store.Book book) {
        loadBookThumbInto(imageView, textView, book, true);
    }

    private void loadBookThumbInto(final ImageView imageView,
            final TextView textView, final Store.Book book, boolean mayRetry) {

        String str = bookThumbKey(book);

        imageView.setTag(str);

        Bitmap bitmap = host.thumbCache.get(str);

        if (bitmap != null) {

            imageView.setImageBitmap(bitmap);

            textView.setVisibility(8);

        } else {

            imageView.setImageBitmap(null);

            textView.setVisibility(0);

            // espera com entrega garantida: capa que já carrega em
            // outra célula chega aqui e esconde o marcador; falha
            // da dona faz esta célula tentar uma vez
            if (!host.beginThumbLoad(str, imageView, str,
                    mayRetry ? () -> loadBookThumbInto(imageView, textView, book, false) : null,
                    () -> textView.setVisibility(8))) return;

            try { host.thumbPool.execute(() -> {

                try { m103lambda$loadBookThumbInto$94$comvictorvictorcriaMainActivity(book, str, imageView, textView); }

                finally { host.finishThumbLoad(str); }

            }); } catch (RuntimeException e) { host.finishThumbLoad(str); }

        }

    }

    void onBookFolderPicked(Uri uri) {

        String str = null;

        try {

            host.getContentResolver().takePersistableUriPermission(uri, 1);

        } catch (Exception unused) {

        }

        String str2 = host.store.booksFolderUri;

        if (str2 != null && !str2.isEmpty() && !str2.equals(uri.toString())) {

            try {

                host.getContentResolver().releasePersistableUriPermission(Uri.parse(str2), 1);

            } catch (Exception unused2) {

            }

        }

        if (str2 == null || !str2.equals(uri.toString())) {

            host.suppressGridRestore = true; // pasta nova: começa do início

        }

        host.store.booksFolderUri = uri.toString();

        try {

            str = host.displayName(DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri)));

        } catch (Exception unused3) {

            str = null;

        }

        Store store = host.store;

        if (str == null) {

            str = "Pasta de PDFs";

        }

        host.store.booksFolderName = str;

        this.bookFolderWarning = "";

        host.store.save();

        host.tab = 3;

        host.currentTopic = null;

        scanBookFolder();

    }

    // Leitor de PDF do aparelho: "sempre" abre direto no leitor
    // nativo, "perguntar" pergunta a cada abertura, "nao" usa o
    // leitor interno. Sem escolha ainda: pergunta na 1ª abertura.
    private String pdfExternoPref() {
        return host.getSharedPreferences("victorcria", 0)
                .getString("pdf_externo", "");
    }

    private void setPdfExternoPref(String value) {
        host.getSharedPreferences("victorcria", 0).edit()
                .putString("pdf_externo", value).apply();
    }

    /** Último leitor do aparelho que abriu: tentar ele primeiro
     *  poupa resolveActivity (IPC) nos demais a cada abertura. */
    private static volatile String lastExternalReaderPkg = "";

    /** URI do MediaStore para o arquivo real da pasta, quando o
     *  documentId SAF permite: é a mesma entrega da abertura fora
     *  do app (explorador -> leitor), que abre bem mais rápido.
     *  Pela URI da árvore SAF o leitor copia o PDF pesado antes
     *  de abrir. Consulta única, sem ler o arquivo; qualquer
     *  falha devolve null e segue a URI SAF de sempre. */
    private Uri mediaStoreUri(Store.Book book) {
        String path = PdfOpenPolicy.realPathFromDocumentId(book.documentId);
        if (path == null) return null;
        android.database.Cursor cursor = null;
        try {
            cursor = host.getContentResolver().query(
                    android.provider.MediaStore.Files
                            .getContentUri("external"),
                    new String[]{android.provider.MediaStore.Files
                            .FileColumns._ID,
                            android.provider.MediaStore.Files
                                    .FileColumns.SIZE},
                    android.provider.MediaStore.Files.FileColumns.DATA
                            + "=?",
                    new String[]{path}, null);
            if (cursor != null && cursor.moveToFirst()) {
                long size = cursor.isNull(1) ? 0 : cursor.getLong(1);
                if (book.fileSize <= 0 || size <= 0
                        || size == book.fileSize) {
                    return android.content.ContentUris.withAppendedId(
                            android.provider.MediaStore.Files
                                    .getContentUri("external"),
                            cursor.getLong(0));
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    /** Abre no leitor do aparelho no próximo quadro: lançar ainda
     *  dentro do clique (diálogo fechando, transição em curso)
     *  deixava a janela atual por cima do leitor da Xiaomi, que
     *  só aparecia depois de um voltar dispensar o que estava na
     *  frente. Postar para o quadro seguinte abre direto.
     *  Nada é copiado/reescrito antes: URI direta com permissão,
     *  sem varredura nem decode no caminho. */
    private void openPdfExternally(Store.Book book, Runnable onFail) {
        openPdfExternally(book, onFail, true);
    }

    private void openPdfExternally(Store.Book book, Runnable onFail,
            boolean useCache) {
        final Intent launch;
        final String[] chosenPkg = {""};
        try {
            Uri uri = mediaStoreUri(book);
            if (uri == null && book.uri != null
                    && book.uri.startsWith("content://")) {
                uri = Uri.parse(book.uri);
            } else if (uri == null && book.fileName != null
                    && !book.fileName.isEmpty()
                    && host.store.bookFile(book).isFile()) {
                uri = Uri.parse("content://com.victor.victorcria.novo.pdf/"
                        + Uri.encode(book.fileName));
            }
            if (uri == null) {
                if (onFail != null) onFail.run();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(android.content.ClipData
                    .newRawUri("pdf", uri));
            // Direto no leitor interno da Xiaomi/HyperOS, sem
            // seletor, quando presente: Mi Doc Viewer (WPS) e o
            // explorador de arquivos nativo, nessa ordem; o que
            // já funcionou vai primeiro.
            Intent chosen = null;
            for (String pkg : PdfOpenPolicy.readerOrder(
                    useCache ? lastExternalReaderPkg : "")) {
                Intent direct = new Intent(intent);
                direct.setPackage(pkg);
                if (!pkg.equals(lastExternalReaderPkg)
                        && direct.resolveActivity(
                                host.getPackageManager()) == null) {
                    continue;
                }
                // permissão explícita para o pacote leitor ler a URI
                try {
                    host.grantUriPermission(pkg, uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) { }
                chosen = direct;
                chosenPkg[0] = pkg;
                break;
            }
            if (chosen == null) {
                if (intent.resolveActivity(host.getPackageManager())
                        == null) {
                    if (onFail != null) onFail.run();
                    return;
                }
                chosen = Intent.createChooser(intent, "Abrir PDF com");
                chosen.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            launch = chosen;
        } catch (Exception e) {
            if (onFail != null) onFail.run();
            return;
        }
        if (PdfOpenPolicy.isHeavy(book.fileSize)) {
            host.toast("Abrindo PDF\u2026");
        }
        host.getWindow().getDecorView().post(() -> {
            try {
                host.startActivity(launch);
                if (!chosenPkg[0].isEmpty()) {
                    lastExternalReaderPkg = chosenPkg[0];
                }
            } catch (Exception e) {
                // leitor em cache sumiu: limpa e tenta resolvendo
                // de novo, uma vez, antes de cair no interno
                if (useCache && !chosenPkg[0].isEmpty()
                        && chosenPkg[0].equals(lastExternalReaderPkg)) {
                    lastExternalReaderPkg = "";
                    openPdfExternally(book, onFail, false);
                } else if (onFail != null) {
                    onFail.run();
                }
            }
        });
    }

    void openReader(Store.Book book) {
        String pref = pdfExternoPref();
        if ("sempre".equals(pref)) {
            openPdfExternally(book, () -> {
                host.toast("Nenhum leitor de PDF encontrado; abrindo aqui.");
                openReaderInternal(book);
            });
        } else if ("perguntar".equals(pref)) {
            host.themedDialog()
                    .setTitle(book.title)
                    .setMessage("Abrir com o leitor de PDF do aparelho "
                            + "ou com o leitor do Victor Cria?")
                    .setPositiveButton("Leitor do aparelho", (d, w) -> {
                        d.dismiss();
                        openPdfExternally(book, () -> {
                            host.toast("Nenhum leitor de PDF encontrado; "
                                    + "abrindo aqui.");
                            openReaderInternal(book);
                        });
                    })
                    .setNegativeButton("Victor Cria",
                            (d, w) -> openReaderInternal(book))
                    .show();
        } else {
            openReaderInternal(book);
        }
    }

    void openReaderInternal(Store.Book book) {

        closeReaderSession();

        this.readerBook = book;

        this.readerPage = Math.max(0, book.lastPage);

        this.readerPageCount = Math.max(0, book.pageCount);

        this.readerOpen = true;

        this.readerBuilt = false;

        host.render();

    }

    void openReaderSession() {

        final Store.Book book = this.readerBook;

        int i = this.readerRenderToken + 1;

        this.readerRenderToken = i;

        this.readerLoading.setVisibility(0);

        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda40

            @Override // java.lang.Runnable

            public final void run() {

                m116lambda$openReaderSession$117$comvictorvictorcriaMainActivity(book, i);

            }

        });

    }

    void pickBookFolder() {

        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");

        intent.addFlags(65);

        try {

            host.startActivityForResult(intent, host.REQ_PICK_BOOK_FOLDER);

        } catch (Exception unused) {

            host.toast("Nenhum seletor de pastas encontrado no celular.");

        }

    }

    void pickBooks() {

        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");

        intent.addCategory("android.intent.category.OPENABLE");

        intent.setType("application/pdf");

        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);

        try {

            host.startActivityForResult(intent, host.REQ_PICK_BOOKS);

        } catch (Exception unused) {

            host.toast("Nenhum seletor de arquivos encontrado no celular.");

        }

    }

    void promptGoToPage() {

        if (this.readerPageCount <= 0) {

            return;

        }

        final EditText editText = new EditText(host);

        editText.setInputType(2);

        editText.setHint("1 a " + this.readerPageCount);

        editText.setText(String.valueOf(this.readerPage + 1));

        editText.setSelection(editText.getText().length());

        FrameLayout frameLayout = new FrameLayout(host);

        frameLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), 0);

        frameLayout.addView(editText);

        host.themedDialog().setTitle("Ir para a página").setView(frameLayout).setPositiveButton("Ir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda154

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i) {

                m120lambda$promptGoToPage$120$comvictorvictorcriaMainActivity(editText, dialogInterface, i);

            }

        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();

    }

    void refreshFilteredBooks() {

        String beforeBooks = bookListSignature(this.filteredBooks);

        if (host.currentGridView != null && host.currentTopic == null

                && host.tab == host.TAB_BOOKS && !this.readerOpen) {

            host.currentGridKey = host.gridScrollKey();

        }

        this.filteredBooks.clear();

        String lowerCase = host.query.trim().toLowerCase(Locale.ROOT);

        synchronized (host.store) {

            for (Store.Book book : host.store.books) {

                if (lowerCase.isEmpty() || book.title.toLowerCase(Locale.ROOT).contains(lowerCase) || (book.folderPath != null && book.folderPath.toLowerCase(Locale.ROOT).contains(lowerCase))) {

                    this.filteredBooks.add(book);

                }

            }

        }

        int i = this.bookSortMode;

        if (i == 0) {

            Collections.sort(this.filteredBooks, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda36

                @Override // java.util.Comparator

                public final int compare(Object obj, Object obj2) {

                    int compare;

                    compare = Long.compare(((Store.Book) obj2).addedAt, ((Store.Book) obj).addedAt);

                    return compare;

                }

            });

        } else if (i == 1) {

            Collections.sort(this.filteredBooks, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda37

                @Override // java.util.Comparator

                public final int compare(Object obj, Object obj2) {

                    int compareToIgnoreCase;

                    compareToIgnoreCase = ((Store.Book) obj).title.compareToIgnoreCase(((Store.Book) obj2).title);

                    return compareToIgnoreCase;

                }

            });

        } else {

            Collections.sort(this.filteredBooks, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda38

                @Override // java.util.Comparator

                public final int compare(Object obj, Object obj2) {

                    int compare;

                    compare = Integer.compare(((Store.Book) obj2).pageCount, ((Store.Book) obj).pageCount);

                    return compare;

                }

            });

        }

        BaseAdapter baseAdapter = this.bookAdapter;

        // sem notify antes do primeiro layout: apagaria a posição
        // de restauração agendada e a grade voltaria ao início
        if (!beforeBooks.equals(bookListSignature(this.filteredBooks))
                && baseAdapter != null && host.currentGridView != null
                && host.currentGridView.getAdapter() == baseAdapter
                && GridScrollRestore.shouldNotifyAdapter(
                        host.currentGridView.getHeight())) {

            baseAdapter.notifyDataSetChanged();

        }

        TextView textView = this.bookEmpty;

        if (textView != null) {

            textView.setVisibility(this.filteredBooks.isEmpty() ? 0 : 8);

        }

    }

    void releaseTreePermission(Uri uri) {

        if (uri.toString().equals(host.store.booksFolderUri)) {

            return;

        }

        try {

            host.getContentResolver().releasePersistableUriPermission(uri, 1);

        } catch (Exception unused) {

        }

    }

    /** Rolagem contínua de verdade: ao passar da página atual, o composto avança

     *  uma página mantendo exatamente o mesmo ponto visual (sem corte nem volta). */

    void checkReaderContinuousEdge() {

        // todos os modos rolam livres (página inteira inclusive):
        // faixa de 5 páginas desenhada página a página, avanço
        // invisível bem antes de bater no fim da faixa

        if (this.readerAdvancing || !this.readerOpen

                || this.readerSession == null

                || this.readerZoom == null || this.readerCurrSize <= 0

                || this.readerZoom.isPinching()) return;

        float scale = this.readerZoom.currentScale();

        if (scale <= 0f) return;

        int gap = 24;

        boolean vertical = this.readerMode != 2;

        float top = (vertical ? -this.readerZoom.translationY() : -this.readerZoom.translationX()) / scale;

        int currStart = this.readerCurrStart;

        // limiares com histerese (a=0,35 avança, b=0,80 recua):
        // depois do avanço a posição fica longe do limiar oposto,
        // sem oscilar; e com 2 páginas de folga de cada lado a
        // renderização da próxima termina muito antes do fim da
        // faixa — a rolagem não bate em parede nem perde a inércia

        // limiares com histerese que levam em conta o tamanho da
        // página VIZINHA: depois do avanço, a posição fica a 0,65 da
        // página nova do limiar de recuo (0,80) e vice-versa — com
        // páginas de tamanhos muito diferentes (PDF misto), o limiar
        // fixo fazia avançar e recuar em seguida, repetindo a página
        // Regra abrangente para qualquer formato de página
        // (deitada, larga, estreita, mista): avança/recua quando
        // o CENTRO da tela cruza a fronteira da página atual.
        // Fração da página quebrava em página baixa/larga: o
        // limiar ficava inalcançável ou oscilava, e a rolagem
        // travava na borda nos dois sentidos.
        float viewport = (vertical ? this.readerZoom.getHeight()
                : this.readerZoom.getWidth()) / scale;
        float center = top + viewport / 2f;
        float advanceAt = currStart + this.readerCurrSize + gap / 2f + 40f; // histerese anti-oscilação
        float recedeAt = currStart - gap / 2f - 40f;

        // PDF desliza dentro da faixa: se a página vizinha já está
        // renderizada num slot da faixa instalada, só o marcador
        // anda — sem token novo, sem fila, sem reinstalar faixa.
        // Reinstalar a cada página (parcial + refill, com clamp no
        // meio) era o que travava a rolagem rápida, fazia páginas
        // irem/voltarem e deixava faixa preta nos slots nulos.
        // O avanço completo só entra ao sair da faixa (ou slot
        // ainda sem bitmap, ex.: refill não chegou).
        int slot = this.readerPage - this.stripCenterPage + 2;
        if (this.readerPage + 1 < this.readerPageCount
                && (this.readerNextSize > 0 || slot >= 4)
                && center >= advanceAt) {
            if (slot >= 0 && slot < 4
                    && this.detailStripPages != null
                    && slot + 1 < this.detailStripPages.size()
                    && this.detailStripPages.get(slot + 1) != null
                    && this.stripSlotSizes[slot + 1] > 0) {
                slideWithinStrip(slot + 1);
            } else {
                advanceReaderContinuous(1);
            }
        } else if (this.readerPage > 0
                && (this.readerPrevSize > 0 || slot <= 0)
                && center < recedeAt) {
            if (slot > 0 && slot <= 4
                    && this.detailStripPages != null
                    && slot - 1 < this.detailStripPages.size()
                    && this.detailStripPages.get(slot - 1) != null
                    && this.stripSlotSizes[slot - 1] > 0) {
                slideWithinStrip(slot - 1);
            } else {
                advanceReaderContinuous(-1);
            }
        }

    }

    /** Desliza o marcador de página dentro da camada já
     *  instalada: nenhuma renderização, nenhuma reinstalação —
     *  a rolagem segue como arquivo único. */
    private void slideWithinStrip(int slot) {
        this.readerPage = this.stripCenterPage + slot - 2;
        this.readerCurrStart = this.stripSlotStarts[slot];
        this.readerCurrSize = this.stripSlotSizes[slot];
        this.readerPrevSize = slot > 0 ? this.stripSlotSizes[slot - 1] : 0;
        this.readerNextSize = slot < 4 ? this.stripSlotSizes[slot + 1] : 0;
        if (this.readerBook != null) {
            this.readerBook.lastPage = this.readerPage;
            host.mainHandler.removeCallbacks(this.readerSavePending);
            host.mainHandler.postDelayed(this.readerSavePending, 1500L);
        }
        updateReaderChrome();
        // chegando perto da borda da faixa, já renderiza as
        // páginas da próxima faixa em segundo plano: quando o
        // avanço completo entrar, tudo já está em cache e a
        // instalação não espera render nenhum
        if (slot >= 3) prefetchStripEdge(1);
        else if (slot <= 1) prefetchStripEdge(-1);
        // na última página da faixa o centro da tela NUNCA cruza a
        // fronteira seguinte (não há página depois na faixa e o
        // clamp para meia tela antes): esperar o limiar prendia a
        // rolagem a cada ~2 páginas. Chegou na borda da faixa,
        // avança já — a faixa nova instala com o marcador na
        // página visual e ainda sobra uma página de folga.
        if (slot == 4 && this.readerPage + 1 < this.readerPageCount) {
            advanceReaderContinuous(1);
            return;
        }
        if (slot == 0 && this.readerPage > 0) {
            advanceReaderContinuous(-1);
            return;
        }
        checkReaderContinuousEdge();
    }

    private int lastPrefetchKey = Integer.MIN_VALUE;

    private void prefetchStripEdge(int direction) {
        int key = this.stripCenterPage * 2 + (direction > 0 ? 1 : 0);
        if (key == this.lastPrefetchKey) return;
        this.lastPrefetchKey = key;
        final PdfUtil.Session session = this.readerSession;
        if (session == null || !this.readerOpen) return;
        final int center = this.stripCenterPage;
        final int token = this.readerRenderToken;
        int wp = host.getResources().getDisplayMetrics().widthPixels;
        final int width = Math.min(840, Math.max(720, wp));
        readerPool.execute(() -> {
            for (int page : new int[]{center + direction * 3,
                    center + direction * 4, center + direction * 5}) {
                if (page < 0 || page >= readerPageCount) continue;
                if (token != readerRenderToken
                        || session != readerSession) return;
                ReaderPageCache.cachedPage(
                        readerPageCache, session, page, width);
            }
        });
    }

    void advanceReaderContinuous(int delta) {

        int target = this.readerPage + delta;

        if (target < 0 || (this.readerPageCount > 0 && target >= this.readerPageCount)) return;

        this.readerAdvancing = true;
        // avanço tem prioridade: recorte de detalhe em andamento
        // é cancelado para não segurar a sessão nem a fila
        this.detailGeneration++;
        // trava de segurança: se a renderização não voltar, o
        // avanço destrava sozinho em vez de congelar a rolagem
        final int watchdogToken = this.readerRenderToken + 1;
        host.mainHandler.postDelayed(() -> {
            if (this.readerAdvancing
                    && this.readerRenderToken == watchdogToken) {
                // só destrava: reavaliar a borda aqui pulava
                // página e o reset de seamless jogava o zoom
                // para o topo quando a faixa instalava
                this.readerAdvancing = false;
            }
        }, 4000L);

        this.readerAdvanceFrom = this.readerPage;

        this.pendingReaderSeamless = true;

        // o deslocamento NÃO é pré-calculado aqui: ele é a diferença
        // exata entre o início da página de origem na faixa antiga e
        // na faixa nova, calculada na instalação com a escala atual.
        // Pré-calcular com o tamanho da página anterior repetia a
        // página perto do início/fim do livro (faixa incompleta) e
        // com páginas de tamanhos diferentes.
        this.pendingReaderOldOffset = this.readerCurrStart;

        this.pendingReaderShiftX = 0f;

        this.pendingReaderShiftY = 0f;

        this.readerPage = target;

        if (this.readerBook != null) {
            this.readerBook.lastPage = target;
            // salva com atraso: gravar a cada avanço competia com
            // a renderização na mesma fila e travava a rolagem
            host.mainHandler.removeCallbacks(this.readerSavePending);
            host.mainHandler.postDelayed(this.readerSavePending, 1500L);
        }

        renderReaderPage(false);

    }

    void renderReaderPage() { renderReaderPage(true); }

    void renderReaderPage(boolean showLoading) {

        updateReaderChrome();

        final PdfUtil.Session session = this.readerSession;

        if (session == null) {

            return;

        }

        int i = this.readerPage;

        int i2 = this.readerRenderToken + 1;

        this.readerRenderToken = i2;

        if (showLoading) this.readerLoading.setVisibility(0);

        int wp = host.getResources().getDisplayMetrics().widthPixels;

        // largura perto da tela: página nova entra sem travar a
        // rolagem e 5 páginas cabem no teto de cache (RGB_565)

        final int min = Math.min(840, Math.max(720, wp));

        readerPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda238

            @Override // java.lang.Runnable

            public final void run() {

                m123lambda$renderReaderPage$119$comvictorvictorcriaMainActivity(session, i, min, i2);

            }

        });

    }

    void scanBookFolder() {

        if (host.store.booksFolderUri == null || host.store.booksFolderUri.isEmpty()) {

            pickBookFolder();

            return;

        }

        if (!hasBookFolderPermission()) {

            this.bookFolderWarning = "Perdi o acesso à pasta escolhida. Toque no ☰ e em \"Trocar pasta\" e escolha a pasta de novo.";

            host.render();

            host.toast("Sem acesso à pasta. Escolha a pasta de novo, por favor.");

            return;

        }

        final Uri parse = Uri.parse(host.store.booksFolderUri);

        int i = this.bookScanGeneration + 1;

        this.bookScanGeneration = i;

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(0);

        linearLayout.setGravity(16);

        linearLayout.setPadding(host.dp(24), host.dp(24), host.dp(24), host.dp(24));

        linearLayout.addView(new ProgressBar(host));

        linearLayout.addView(host.text("  Procurando PDFs na pasta…", 16.0f, Ui.TEXT, false));

        final AlertDialog create = host.themedDialog().setView(linearLayout).setCancelable(false).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda84

            @Override // android.content.DialogInterface.OnClickListener

            public final void onClick(DialogInterface dialogInterface, int i2) {

                m130lambda$scanBookFolder$100$comvictorvictorcriaMainActivity(dialogInterface, i2);

            }

        }).create();

        create.show();

        host.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda85

            @Override // java.lang.Runnable

            public final void run() {

                m133lambda$scanBookFolder$103$comvictorvictorcriaMainActivity(parse, i, create);

            }

        });

    }

    void showBookReader() {

        this.readerBuilt = true;

        host.clearContentFrame();

        FrameLayout frameLayout = new FrameLayout(host);

        frameLayout.setBackgroundColor(-16777216);

        ZoomImageView zoomImageView = new ZoomImageView(host);

        this.readerZoom = zoomImageView;

        this.readerZoom.setOnPanListener(() -> {
            lastReaderPanMs = android.os.SystemClock.uptimeMillis();
            checkReaderContinuousEdge();
            onReaderPanForDetail();
        });

        frameLayout.addView(zoomImageView, new FrameLayout.LayoutParams(-1, -1));

        // recorte nítido do zoom: transparente ao toque (quem recebe
        // dedo/pinça continua sendo o ZoomImageView embaixo)
        this.readerDetailOverlay = new View(host) {
            private final android.graphics.Paint detailPaint =
                    new android.graphics.Paint(
                            android.graphics.Paint.FILTER_BITMAP_FLAG);
            private final android.graphics.RectF detailDest =
                    new android.graphics.RectF();

            @Override
            protected void onDraw(Canvas canvas) {
                drawReaderDetail(canvas, detailPaint, detailDest);
            }
        };
        this.readerDetailOverlay.setClickable(false);
        this.readerDetailOverlay.setFocusable(false);
        frameLayout.addView(this.readerDetailOverlay,
                new FrameLayout.LayoutParams(-1, -1));

        final float[] fArr = new float[2];

        this.readerZoom.setOnTouchListener(new View.OnTouchListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda230

            @Override // android.view.View.OnTouchListener

            public final boolean onTouch(View view, MotionEvent motionEvent) {

                return m151lambda$showBookReader$109$comvictorvictorcriaMainActivity(fArr, view, motionEvent);

            }

        });

        this.readerLoading = new ProgressBar(host);

        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);

        layoutParams.gravity = 17;

        frameLayout.addView(this.readerLoading, layoutParams);

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(0);

        linearLayout.setGravity(16);

        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2);

        layoutParams2.gravity = 48;

        layoutParams2.setMargins(host.dp(16), host.dp(16), host.dp(16), 0);

        linearLayout.setLayoutParams(layoutParams2);

        Button bigButton = host.bigButton("‹", false);

        bigButton.setTextSize(26.0f);

        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(host.dp(52), host.dp(52));

        layoutParams3.rightMargin = host.dp(10);

        bigButton.setLayoutParams(layoutParams3);

        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda231

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m152lambda$showBookReader$110$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout.addView(bigButton);

        TextView text = host.text(this.readerBook.title, 15.0f, Ui.TEXT, true);

        text.setSingleLine(true);

        text.setEllipsize(TextUtils.TruncateAt.END);

        linearLayout.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));

        TextView text2 = host.text("…", 14.0f, Ui.TEXT_DIM, true);

        this.readerPageLabel = text2;

        text2.setPadding(host.dp(10), host.dp(8), host.dp(host.TAB_LESSONS), host.dp(8));

        this.readerPageLabel.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda232

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m153lambda$showBookReader$111$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout.addView(this.readerPageLabel);

        this.readerTopBar = linearLayout;

        linearLayout.setVisibility(8); // funções no submenu ☰

        frameLayout.addView(linearLayout);

        LinearLayout linearLayout2 = new LinearLayout(host);

        linearLayout2.setOrientation(0);

        linearLayout2.setGravity(16);

        FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -2);

        layoutParams4.gravity = 80;

        layoutParams4.setMargins(host.dp(16), 0, host.dp(16), host.dp(16));

        linearLayout2.setLayoutParams(layoutParams4);

        Button bigButton2 = host.bigButton("‹  Anterior", false);

        this.readerPrevButton = bigButton2;

        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda233

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m154lambda$showBookReader$112$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout2.addView(this.readerPrevButton, new LinearLayout.LayoutParams(0, host.dp(54), 1.0f));

        Button bigButton3 = host.bigButton("Ir para…", false);

        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-2, host.dp(54));

        layoutParams5.setMargins(host.dp(8), 0, host.dp(8), 0);

        bigButton3.setLayoutParams(layoutParams5);

        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda234

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m155lambda$showBookReader$113$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout2.addView(bigButton3);

        Button bigButton4 = host.bigButton("Próxima  ›", true);

        this.readerNextButton = bigButton4;

        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda235

            @Override // android.view.View.OnClickListener

            public final void onClick(View view) {

                m156lambda$showBookReader$114$comvictorvictorcriaMainActivity(view);

            }

        });

        linearLayout2.addView(this.readerNextButton, new LinearLayout.LayoutParams(0, host.dp(54), 1.0f));

        this.readerBottomBar = linearLayout2;

        linearLayout2.setVisibility(8);

        frameLayout.addView(linearLayout2);

        TextView text3 = host.text("Arraste para rolar as páginas sem corte · pinça para zoom · toque duplo alterna · toque no número da página para pular", 12.0f, Ui.TEXT_DIM, false);

        text3.setGravity(17);

        FrameLayout.LayoutParams layoutParams6 = new FrameLayout.LayoutParams(-1, -2);

        layoutParams6.gravity = 80;

        layoutParams6.setMargins(host.dp(16), 0, host.dp(16), host.dp(76));

        this.readerHint = text3;

        text3.setVisibility(8);

        frameLayout.addView(text3, layoutParams6);


        Button readerOptions = host.bigButton("📖", true);

        readerOptions.setTextSize(18.0f);

        FrameLayout.LayoutParams optLp = new FrameLayout.LayoutParams(host.dp(52), host.dp(52));

        optLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.START;

        optLp.setMargins(host.dp(14), 0, 0, host.dp(86));

        readerOptions.setLayoutParams(optLp);

        readerOptions.setOnClickListener(v -> showReaderOptions());

        frameLayout.addView(readerOptions);

        // ☰ sempre presente: volta à tela de navegação p/ outra aba
        Button readerMenu = host.bigButton("☰", false);
        readerMenu.setTextSize(20.0f);
        FrameLayout.LayoutParams menuLp =
                new FrameLayout.LayoutParams(host.dp(52), host.dp(52));
        menuLp.gravity = android.view.Gravity.TOP
                | android.view.Gravity.END;
        menuLp.setMargins(0, host.dp(16), host.dp(16), 0);
        readerMenu.setLayoutParams(menuLp);
        readerMenu.setOnClickListener(v -> host.showTabSubmenu());
        frameLayout.addView(readerMenu);

        host.contentFrame.addView(frameLayout);

        updateReaderChrome();

        openReaderSession();

    }

    /** Opções do leitor: modo de página + ir para página. Pinça = zoom em todos os modos. */

    void showReaderOptions() {

        LinearLayout box = new LinearLayout(host);

        box.setOrientation(1);

        box.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));

        final AlertDialog[] holder = new AlertDialog[1];

        String[] modes = {"📄 Página inteira", "⬇️ Uma abaixo da outra", "↔️ Uma ao lado da outra"};

        for (int m = 0; m < modes.length; m++) {

            final int mode = m;

            Button b = host.bigButton((this.readerMode == m ? "✓ " : "") + modes[m], this.readerMode == m);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(52));

            lp.bottomMargin = host.dp(6);

            b.setLayoutParams(lp);

            b.setOnClickListener(v -> {

                if (this.readerMode == mode) { // já ativo: não re-renderiza nem perde a posição

                    if (holder[0] != null) holder[0].dismiss();

                    return;

                }

                this.readerMode = mode;

                this.readerAdvanceFrom = -1;

                this.readerAdvancing = false;

                this.pendingReaderShiftX = 0f;

                this.pendingReaderShiftY = 0f;

                this.pendingReaderSeamless = false;

                if (holder[0] != null) holder[0].dismiss();

                renderReaderPage();

            });

            box.addView(b);

        }

        Button externalBtn = host.bigButton(
                "📱 Abrir no leitor do aparelho", false);
        externalBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(52)));
        externalBtn.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            if (this.readerBook == null) {
                host.toast("Nenhum leitor de PDF encontrado no aparelho.");
            } else {
                openPdfExternally(this.readerBook, () ->
                        host.toast("Nenhum leitor de PDF encontrado no aparelho."));
            }
        });
        box.addView(externalBtn);

        Button prefBtn = host.bigButton(
                "⚙️ Leitor do aparelho: " + ("sempre".equals(pdfExternoPref())
                        ? "sempre" : "perguntar".equals(pdfExternoPref())
                        ? "perguntar antes" : "não"), false);
        prefBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(52)));
        prefBtn.setOnClickListener(v -> {
            String cur = pdfExternoPref();
            setPdfExternoPref("sempre".equals(cur) ? "perguntar"
                    : "perguntar".equals(cur) ? "nao" : "sempre");
            if (holder[0] != null) holder[0].dismiss();
            host.toast("Leitor do aparelho: " + pdfExternoPref());
        });
        box.addView(prefBtn);

        Button goPage = host.bigButton("🔢 Selecionar página…", false);

        goPage.setLayoutParams(new LinearLayout.LayoutParams(-1, host.dp(52)));

        goPage.setOnClickListener(v -> {

            if (holder[0] != null) holder[0].dismiss();

            promptGoToPage();

        });

        box.addView(goPage);

        box.addView(host.text("Pinça na tela dá zoom em qualquer modo; arraste para passear pela página.", 12.0f, Ui.TEXT_DIM, false));

        holder[0] = host.themedDialog().setTitle("📖 Leitura").setView(box)

            .setNegativeButton("✕ Fechar", null).show();

    }

    private boolean pdfExternoAskedThisSession = false;

    private void maybeAskPdfExterno() {
        if (this.pdfExternoAskedThisSession
                || !pdfExternoPref().isEmpty()) return;
        this.pdfExternoAskedThisSession = true;
        host.themedDialog()
                .setTitle("Leitor de PDF do aparelho")
                .setMessage("Usar o leitor de PDF nativo do aparelho "
                        + "(ex.: o da Xiaomi) para abrir os livros? "
                        + "Ele costuma ser mais leve e rápido. "
                        + "Você pode mudar depois nas opções do leitor.")
                .setPositiveButton("Sempre",
                        (d, w) -> setPdfExternoPref("sempre"))
                .setNeutralButton("Perguntar antes",
                        (d, w) -> setPdfExternoPref("perguntar"))
                .setNegativeButton("Não",
                        (d, w) -> setPdfExternoPref("nao"))
                .show();
    }

    void showBooksTab() {

        maybeAskPdfExterno();

        boolean hasFolder = host.store.booksFolderUri != null
                && !host.store.booksFolderUri.isEmpty();
        if (hasFolder && !hasBookFolderPermission()
                && this.bookFolderWarning.isEmpty()) {
            this.bookFolderWarning = "Perdi o acesso à pasta escolhida. Toque no ☰ e em \"Trocar pasta\" e escolha a pasta de novo.";
        }
        String sig = host.retainedSignatureCore("livros|" + host.query + "|"
                + this.bookSortMode + "|" + host.store.booksFolderUri
                + "|" + host.store.booksFolderName
                + "|" + this.bookFolderWarning + "|" + host.openMenus.contains("livros")
                + "|" + bookListSignature(host.store.books));
        if (host.revealRetained("livros", sig)) return;

        host.clearContentFrame();

        LinearLayout screenLayout = host.screenLayout();

        screenLayout.addView(host.tabsHeader());

        if (host.openMenus.contains("livros") || !host.query.isEmpty()) screenLayout.addView(host.searchRow("Buscar nos seus livros", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda212

            @Override // java.lang.Runnable

            public final void run() {

                bookAddOptions();

            }

        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda213

            @Override // java.util.function.Consumer

            public final void accept(Object obj) {

                m157lambda$showBooksTab$84$comvictorvictorcriaMainActivity((String) obj);

            }

        }));

        boolean z = (host.store.booksFolderUri == null || host.store.booksFolderUri.isEmpty()) ? false : true;

        if (z && !hasBookFolderPermission() && this.bookFolderWarning.isEmpty()) {

            this.bookFolderWarning = "Perdi o acesso à pasta escolhida. Toque no ☰ e em \"Trocar pasta\" e escolha a pasta de novo.";

        }

        LinearLayout linearLayout = new LinearLayout(host);

        linearLayout.setOrientation(1);

        linearLayout.setPadding(host.dp(16), host.dp(2), host.dp(16), host.dp(8));

        if (z) {

            StringBuilder sb = new StringBuilder("📁  ");

            sb.append(host.store.booksFolderName.isEmpty() ? "Pasta de PDFs" : host.store.booksFolderName);

            TextView text = host.text(sb.toString(), 15.0f, Ui.TEXT, true);

            text.setSingleLine(true);

            text.setEllipsize(TextUtils.TruncateAt.END);

            linearLayout.addView(text);
        }

        if (!this.bookFolderWarning.isEmpty()) {

            TextView text2 = host.text("⚠  " + this.bookFolderWarning, 13.0f, Ui.SELECT, false);

            text2.setPadding(0, host.dp(host.TAB_PROFILE), 0, 0);

            linearLayout.addView(text2);

        }

        screenLayout.addView(linearLayout);

        FrameLayout frameLayout = new FrameLayout(host);

        GridView gridView = new ElasticGridView(host);

        gridView.setNumColumns(bookColumns());

        gridView.setHorizontalSpacing(host.dp(8));

        gridView.setVerticalSpacing(host.dp(12));

        gridView.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));

        gridView.setClipToPadding(false);

        gridView.setVerticalScrollBarEnabled(true);

        gridView.setScrollbarFadingEnabled(false);

        gridView.setScrollBarStyle(33554432);

        gridView.setFastScrollEnabled(true);

        BookGridAdapter bookGridAdapter = new BookGridAdapter(host);

        this.bookAdapter = bookGridAdapter;

        gridView.setAdapter((ListAdapter) bookGridAdapter);

        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda219

            @Override // android.widget.AdapterView.OnItemClickListener

            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {

                m163lambda$showBooksTab$90$comvictorvictorcriaMainActivity(adapterView, view, i, j);

            }

        });

        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda220

            @Override // android.widget.AdapterView.OnItemLongClickListener

            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {

                return m164lambda$showBooksTab$91$comvictorvictorcriaMainActivity(adapterView, view, i, j);

            }

        });

        frameLayout.addView(gridView, new FrameLayout.LayoutParams(-1, -1));

        host.registerGrid(gridView);

        TextView emptyMessage = host.emptyMessage(z ? "Nenhum PDF encontrado nesta pasta.\n\nSe você colocou livros novos nela, toque no ☰ e em \"↻ Atualizar\"." : "Nenhum livro ainda.\n\nToque no ☰ e em \"Escolher pasta\" e aponte para a pasta onde estão seus PDFs de arte — incluindo subpastas, sem limite de quantidade.");

        this.bookEmpty = emptyMessage;

        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));

        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        host.contentFrame.addView(screenLayout);

        refreshFilteredBooks();

        host.retainScreen("livros", sig, screenLayout, gridView,
                bookGridAdapter, emptyMessage, null,
                () -> refreshFilteredBooks());

    }

    void updateReaderChrome() {

        ReaderChrome.update(this.readerPageLabel, this.readerPrevButton,

                this.readerNextButton, this.readerPage, this.readerPageCount);

    }

    void scanBookFolderInner(Uri uri, final int i, final AlertDialog alertDialog) {

        Iterator<ViewHolders.ScannedBook> it;

        List<ViewHolders.ScannedBook> scanTree = BookScanner.scanTree(host, uri, () -> this.bookScanGeneration, i);

        if (i != this.bookScanGeneration) {

            Objects.requireNonNull(alertDialog);

            host.runOnUiThread(new MainActivity$$ExternalSyntheticLambda15(alertDialog));

            return;

        }

        if (scanTree == null) {

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda51

                @Override // java.lang.Runnable

                public final void run() {

                    m131lambda$scanBookFolder$101$comvictorvictorcriaMainActivity(alertDialog);

                }

            });

            return;

        }

        ArrayList arrayList = new ArrayList();

        synchronized (host.store) {

            HashMap hashMap = new HashMap();

            for (Store.Book book : host.store.books) {

                hashMap.put(book.id, book);

            }

            for (Store.Book book2 : host.store.books) {

                if (book2.sourceFolderUri == null || book2.sourceFolderUri.isEmpty()) {

                    arrayList.add(book2);

                }

            }

            Iterator<ViewHolders.ScannedBook> it2 = scanTree.iterator();

            while (it2.hasNext()) {

                ViewHolders.ScannedBook next = it2.next();

                if (!host.store.excludedBookIds.contains(next.id) && !host.store.isBookInTrash(next.id)) {

                    Store.Book book3 = (Store.Book) hashMap.get(next.id);

                    if (book3 == null) {

                        it = it2;

                        book3 = new Store.Book(next.id, next.title, "", next.modified > 0 ? next.modified : System.currentTimeMillis());

                    } else {

                        it = it2;

                        if (!book3.titleCustom) {

                            book3.title = next.title;

                        }

                    }

                    book3.fileName = "";

                    book3.uri = next.uri;

                    book3.documentId = next.documentId;

                    book3.sourceFolderUri = uri.toString();

                    book3.folderPath = next.folderPath;

                    book3.fileSize = next.size;

                    if (next.modified > 0) {

                        book3.addedAt = next.modified;

                    }

                    arrayList.add(book3);

                    it2 = it;

                }

            }

            host.store.books.clear();

            host.store.books.addAll(arrayList);

            host.store.save();

        }

        final int size = arrayList.size();

        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda52

            @Override // java.lang.Runnable

            public final void run() {

                m132lambda$scanBookFolder$102$comvictorvictorcriaMainActivity(alertDialog, i, size);

            }

        });

        enrichPageCounts(i, arrayList);

    }

    static /* synthetic */ void lambda$loadBookThumbInto$93(String str, ImageView imageView, Bitmap bitmap, TextView textView) {

        if (str.equals(imageView.getTag())) {

            imageView.setImageBitmap(bitmap);

            textView.setVisibility(8);

        }

    }

    /* renamed from: lambda$bookAddOptions$92$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m35lambda$bookAddOptions$92$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {

        if (i == 0) {

            pickBookFolder();

        } else {

            pickBooks();

        }

    }

    /* renamed from: lambda$bookFdSupplier$80$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ ParcelFileDescriptor m36lambda$bookFdSupplier$80$comvictorvictorcriaMainActivity(Store.Book book) throws IOException {

        if (book.uri == null || book.uri.isEmpty()) {

            return ParcelFileDescriptor.open(host.store.bookFile(book), 268435456);

        }

        ParcelFileDescriptor openFileDescriptor = host.getContentResolver().openFileDescriptor(Uri.parse(book.uri), "r");

        if (openFileDescriptor != null) {

            return openFileDescriptor;

        }

        throw new IOException("sem acesso ao arquivo");

    }

    /* renamed from: lambda$bookOptions$95$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m37lambda$bookOptions$95$comvictorvictorcriaMainActivity(Store.Book book, String str) {

        book.title = str;

        book.titleCustom = true;

        host.store.save();

        refreshFilteredBooks();

    }

    /* renamed from: lambda$bookOptions$96$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m38lambda$bookOptions$96$comvictorvictorcriaMainActivity(List list, final Store.Book book, DialogInterface dialogInterface, int i) {

        String str = (String) list.get(i);

        if (str.equals("Abrir livro")) {

            dialogInterface.dismiss();

            openReader(book);

            return;

        }

        if (str.equals("Recomeçar do início")) {

            book.lastPage = 0;

            host.store.save();

            refreshFilteredBooks();

        } else if (str.equals("Renomear")) {

            host.promptName("Renomear livro", book.title, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda50

                @Override // java.util.function.Consumer

                public final void accept(Object obj) {

                    m37lambda$bookOptions$95$comvictorvictorcriaMainActivity(book, (String) obj);

                }

            });

        } else {

            confirmDeleteBook(book);

        }

    }

    /* renamed from: lambda$confirmDeleteBook$97$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m52lambda$confirmDeleteBook$97$comvictorvictorcriaMainActivity(Store.Book book) {

        synchronized (host.store) {

            host.store.trashBook(book);

        }

        refreshFilteredBooks();

        host.toast("Livro movido para a lixeira (30 dias).");

    }

    /* renamed from: lambda$confirmDeleteBook$98$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m53lambda$confirmDeleteBook$98$comvictorvictorcriaMainActivity(Store.Book book, boolean z) {

        host.thumbLoader.invalidateBook(book.id);

        synchronized (host.store) {

            host.store.deleteBook(book);

        }

        refreshFilteredBooks();

        host.toast(z ? "Livro removido da biblioteca." : "Livro excluído.");

    }

    /* renamed from: lambda$enrichPageCounts$104$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m75lambda$enrichPageCounts$104$comvictorvictorcriaMainActivity() {

        if (host.tab != 3 || readerOpen) {

            return;

        }

        refreshFilteredBooks();

    }

    /* renamed from: lambda$enrichPageCounts$105$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m76lambda$enrichPageCounts$105$comvictorvictorcriaMainActivity() {

        if (host.tab != 3 || readerOpen) {

            return;

        }

        refreshFilteredBooks();

    }

    /* renamed from: lambda$importBooks$106$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m89lambda$importBooks$106$comvictorvictorcriaMainActivity(AlertDialog alertDialog, int i, int i2) {

        alertDialog.dismiss();

        host.tab = 3;

        host.currentTopic = null;

        host.render();

        if (i == 0) {

            StringBuilder sb = new StringBuilder();

            sb.append(i2);

            sb.append(i2 == 1 ? " livro adicionado." : " livros adicionados.");

            host.toast(sb.toString());

            return;

        }

        host.toast(i2 + " adicionados, " + i + " não abriram (protegido por senha, corrompido ou sem espaço livre).");

    }

    /* renamed from: lambda$importBooks$107$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m90lambda$importBooks$107$comvictorvictorcriaMainActivity(List list, final AlertDialog alertDialog) throws Exception {
        int i = 0;
        int i2 = 0;
        for (Object o : list) {
            Uri uri = (Uri) o;
            File newBookFile = host.store.newBookFile();
            boolean copied = false;
            // sem acesso a ESTE arquivo: conta falha e segue o lote,
            // sem travar o diálogo nem perder os já importados
            // streams por item: falha num livro não quebra o lote
            // nem reusa stream fechado do anterior
            try (InputStream in = host.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(newBookFile)) {
                if (in == null) throw new java.io.IOException("sem acesso");
                byte[] bArr = new byte[65536];
                int read;
                while ((read = in.read(bArr)) > 0) out.write(bArr, 0, read);
                out.flush();
                copied = true;
            } catch (Exception e) {
                newBookFile.delete();
                i2++;
                continue;
            }
            if (!copied) { newBookFile.delete(); i2++; continue; }
            int pageCount = PdfUtil.pageCount(newBookFile);
            if (pageCount <= 0) {
                newBookFile.delete();
                i2++;
            } else {
                Store.Book book = new Store.Book(Store.idOf(newBookFile),
                        FileUtil.stripPdfExtension(host.displayName(uri)),
                        newBookFile.getName(), System.currentTimeMillis());
                book.pageCount = pageCount;
                book.fileSize = newBookFile.length();
                synchronized (host.store) { host.store.books.add(book); }
                i++;
            }
        }
        synchronized (host.store) {

            host.store.save();

        }

        final int fi2b = i2; final int fib = i;

        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda223

            @Override // java.lang.Runnable

            public final void run() {

                m89lambda$importBooks$106$comvictorvictorcriaMainActivity(alertDialog, fi2b, fib);

            }

        });

    }

    /* renamed from: lambda$loadBookThumbInto$94$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m103lambda$loadBookThumbInto$94$comvictorvictorcriaMainActivity(Store.Book book, final String str, final ImageView imageView, final TextView textView) {

        final Bitmap loadOrCreateThumb = PdfUtil.loadOrCreateThumb(bookFdSupplier(book), host.store.bookThumbFile(book), 360);

        if (loadOrCreateThumb == null) {

            return;

        }

        host.thumbCache.put(str, loadOrCreateThumb);

        host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda86

            @Override // java.lang.Runnable

            public final void run() {

                lambda$loadBookThumbInto$93(str, imageView, loadOrCreateThumb, textView);

            }

        });

    }

    /* renamed from: lambda$openReaderSession$115$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m114lambda$openReaderSession$115$comvictorvictorcriaMainActivity(int i, Store.Book book, PdfUtil.Session session, int i2) {

        if (i != readerRenderToken || !readerOpen || readerBook != book) {

            session.close();

            return;

        }

        readerSession = session;

        readerPageCount = i2;

        book.pageCount = i2;

        readerPage = Math.min(readerPage, i2 - 1);

        renderReaderPage();

    }

    /* renamed from: lambda$openReaderSession$116$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m115lambda$openReaderSession$116$comvictorvictorcriaMainActivity(int i) {

        if (i == readerRenderToken && readerOpen) {

            readerLoading.setVisibility(8);

            host.toast("Não consegui abrir este PDF. Ele pode estar protegido por senha, corrompido ou ter sido movido da pasta.");

            closeReader();

        }

    }

    /* renamed from: lambda$openReaderSession$117$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m116lambda$openReaderSession$117$comvictorvictorcriaMainActivity(final Store.Book book, final int i) {

        PdfUtil.Session session = null;

        PdfUtil.Session session2 = null;

        try {

            session = new PdfUtil.Session(bookFdSupplier(book).open());

        } catch (Exception unused) {

        }

        try {

            final int pageCount = session.pageCount();

            if (pageCount <= 0) {

                throw new IOException("sem páginas");

            }

            final PdfUtil.Session fSession = session;

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda166

                @Override // java.lang.Runnable

                public final void run() {

                    m114lambda$openReaderSession$115$comvictorvictorcriaMainActivity(i, book, fSession, pageCount);

                }

            });

        } catch (Exception unused2) {

            session2 = session;

            if (session2 != null) {

                session2.close();

            }

            host.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda167

                @Override // java.lang.Runnable

                public final void run() {

                    m115lambda$openReaderSession$116$comvictorvictorcriaMainActivity(i);

                }

            });

        }

    }

    /* renamed from: lambda$promptGoToPage$120$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m120lambda$promptGoToPage$120$comvictorvictorcriaMainActivity(EditText editText, DialogInterface dialogInterface, int i) {

        try {

            int parseInt = Integer.parseInt(editText.getText().toString().trim());

            if (parseInt >= 1 && parseInt <= readerPageCount) {

                goToReaderPage(parseInt - 1);

                return;

            }

            host.toast("Digite uma página entre 1 e " + readerPageCount + ".");

        } catch (NumberFormatException unused) {

            host.toast("Digite o número da página.");

        }

    }

    /* renamed from: lambda$renderReaderPage$118$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(int i, Bitmap bitmap, int i2) {

        m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i, bitmap, i2, 0, 0);

    }

    /* renamed from: lambda$renderReaderPage$119$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m123lambda$renderReaderPage$119$comvictorvictorcriaMainActivity(PdfUtil.Session session, final int i, int i2, final int i3) {

        // render obsoleto (toque rápido em Próxima/troca de modo/livro):

        // nem começa, para não atrasar a página final nem poluir o cache

        if (i3 != readerRenderToken) return;

        final int mode = readerMode;

        boolean vertical = mode != 2;

        // faixa de 5 páginas (2 antes, atual, 2 depois), desenhada
        // página a página: sem bitmap composto gigante para alocar,
        // copiar e subir para a GPU a cada avanço — era isso que
        // fazia a rolagem travar e bater no fim do composto

        // instala já com atual + vizinhas: as distantes (i±2) não
        // seguram a instalação — o avanço não espera página que
        // ainda nem está visível. Elas entram logo depois, em
        // tarefa separada, preservando o ponto visual
        // (installReaderStripRefill)
        java.util.List<Bitmap> pages = new java.util.ArrayList<>(5);

        for (int k = 0; k < 5; k++) pages.add(null);

        Bitmap b = ReaderPageCache.cachedPage(readerPageCache, session, i, i2);

        if (b == null) {

            host.runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i3, null, i, 0, 0));

            return;

        }

        pages.set(2, b);

        if (i3 != readerRenderToken) return;

        if (i - 1 >= 0) pages.set(1,
                ReaderPageCache.cachedPage(readerPageCache, session, i - 1, i2));

        if (i3 != readerRenderToken) return;

        if (i + 1 < readerPageCount) pages.set(3,
                ReaderPageCache.cachedPage(readerPageCache, session, i + 1, i2));

        if (i3 != readerRenderToken) return;

        // faixa COMPLETA antes de instalar: instalar parcial e
        // completar depois (refill) encolhia/expandia o conteúdo,
        // mudava o clamp no meio do gesto e deixava faixa preta
        // nos slots nulos ao rolar rápido. Com pré-render, as
        // distantes quase sempre já estão em cache.
        if (i - 2 >= 0) pages.set(0,
                ReaderPageCache.cachedPage(readerPageCache, session, i - 2, i2));

        if (i3 != readerRenderToken) return;

        if (i + 2 < readerPageCount) pages.set(4,
                ReaderPageCache.cachedPage(readerPageCache, session, i + 2, i2));

        int gap = 24;

        // offsets exatos de cada página na faixa (mesma conta do
        // setPageStrip): é deles que sai o deslocamento do avanço
        int[] offsets = new int[pages.size()];

        int total = 0;

        boolean first = true;

        for (int k = 0; k < pages.size(); k++) {

            Bitmap p = pages.get(k);

            offsets[k] = total;

            if (p == null) continue;

            if (!first) { total += gap; offsets[k] = total; }

            first = false;

            total += vertical ? p.getHeight() : p.getWidth();

        }

        int currStart = offsets[2];

        Bitmap prev = pages.get(1);

        Bitmap next = pages.get(3);

        final int prevSize = prev == null ? 0 : (vertical ? prev.getHeight() : prev.getWidth());

        final int currSize = vertical ? b.getHeight() : b.getWidth();

        final int nextSize = next == null ? 0 : (vertical ? next.getHeight() : next.getWidth());

        final int currCross = vertical ? b.getWidth() : b.getHeight();

        final int startFinal = currStart;

        final int prevStart = offsets[1];

        final int nextStart = offsets[3];

        host.runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(

                i3, pages, i, prevSize, currSize, nextSize, startFinal, currCross,
                prevStart, nextStart));

        // distantes (i±2) + pré-render (i±3) em tarefa separada:
        // não bloqueiam este avanço nem o próximo (token velho
        // aborta; a instalação do próximo avanço só precisa da
        // atual ± vizinhas, já em cache)
        if (i3 == readerRenderToken) {

            readerPool.execute(
                    () -> prerenderReaderPages(session, i, i2, i3, false));

        }

    }

    /** Completa a faixa instalada (distantes i±2 e vizinha que tenha
     *  falhado) fora do caminho do avanço, e pré-renderiza i±3. */
    private void refillReaderStrip(PdfUtil.Session session, int i, int width,
                                   int token, int mode,
                                   java.util.List<Bitmap> partial) {
        if (token != readerRenderToken) return;
        // cópia: a lista parcial é a que está desenhando na tela
        java.util.List<Bitmap> pages = new java.util.ArrayList<>(partial);
        boolean filled = false;
        for (int slot : new int[]{0, 4, 1, 3}) {
            if (pages.get(slot) != null) continue;
            int page = i + slot - 2;
            if (page < 0 || page >= readerPageCount) continue;
            if (token != readerRenderToken) return;
            Bitmap d = ReaderPageCache.cachedPage(
                    readerPageCache, session, page, width);
            if (d != null) { pages.set(slot, d); filled = true; }
        }
        if (filled && token == readerRenderToken) {
            host.runOnUiThread(() -> installReaderStripRefill(token, i, mode, pages));
        }
        prerenderReaderPages(session, i, width, token, false);
    }

    /** Pré-render i±3: só com token atual, sem avanço pendente e
     *  com folga no cache (cheio, só despejaria página útil). */
    private void prerenderReaderPages(PdfUtil.Session session, int i, int width,
                                      int token, boolean retried) {
        if (token != readerRenderToken) return;
        if (readerAdvancing) {
            // instalação ainda a caminho: tenta uma vez depois dela
            if (!retried) {
                host.mainHandler.postDelayed(() -> readerPool.execute(
                        () -> prerenderReaderPages(session, i, width, token, true)),
                        150L);
            }
            return;
        }
        // só i±3: pré-render mais fundo que o teto do cache (9)
        // despejava página útil e forçava re-render no caminho
        // quente da rolagem
        for (int page : new int[]{i + 3, i - 3}) {
            if (page < 0 || page >= readerPageCount) continue;
            if (token != readerRenderToken || readerAdvancing) return;
            synchronized (readerPageCache) {
                long bytes = 0;
                for (Bitmap bmp : readerPageCache.values()) {
                    bytes += bmp.getByteCount();
                }
                int baseCount = 0;
                for (String k : readerPageCache.keySet()) {
                    if (!k.startsWith("d:")) baseCount++;
                }
                if (baseCount >= 15
                        || bytes >= CacheLimits.PDF_BYTES) return;
            }
            ReaderPageCache.cachedPage(readerPageCache, session, page, width);
        }
    }

    /** Instala a faixa completa sobre a parcial mantendo exatamente
     *  o mesmo ponto visual (desloca pela diferença do início da
     *  página atual entre as duas faixas). */
    private void installReaderStripRefill(int token, int page, int mode,
                                          java.util.List<Bitmap> pages) {
        // o marcador pode ter deslizado dentro da faixa (readerPage
        // != page): quem manda é a faixa instalada ser esta
        if (token != readerRenderToken || !readerOpen
                || page != stripCenterPage
                || readerAdvancing || readerZoom == null) return;
        int marker = readerPage - page + 2;
        if (marker < 0 || marker > 4) return;
        // pinça em curso: não instala no meio do gesto, mas também
        // não perde o refill (página distante ficava nula/preta ao
        // passear com zoom) — tenta de novo até a pinça soltar
        if (readerZoom.isPinching()
                || android.os.SystemClock.uptimeMillis()
                        - lastReaderPanMs < 220L) {
            // rolando: instalar faixa completa no meio do gesto
            // causava microtrava; espera assentar
            host.mainHandler.postDelayed(
                    () -> installReaderStripRefill(token, page, mode, pages),
                    250L);
            return;
        }
        Bitmap curr = pages.get(marker);
        if (curr == null) return;
        boolean vertical = mode != 2;
        int gap = 24;
        int[] offsets = new int[pages.size()];
        int total = 0;
        boolean first = true;
        for (int k = 0; k < pages.size(); k++) {
            Bitmap p = pages.get(k);
            offsets[k] = total;
            if (p == null) continue;
            if (!first) { total += gap; offsets[k] = total; }
            first = false;
            total += vertical ? p.getHeight() : p.getWidth();
        }
        Bitmap prev = marker > 0 ? pages.get(marker - 1) : null;
        Bitmap next = marker < 4 ? pages.get(marker + 1) : null;
        int oldCurrStart = readerCurrStart;
        readerPrevSize = prev == null ? 0
                : (vertical ? prev.getHeight() : prev.getWidth());
        readerCurrSize = vertical ? curr.getHeight() : curr.getWidth();
        readerNextSize = next == null ? 0
                : (vertical ? next.getHeight() : next.getWidth());
        readerCurrStart = offsets[marker];
        stripCenterPage = page;
        for (int k = 0; k < 5; k++) {
            Bitmap pk = pages.get(k);
            stripSlotSizes[k] = pk == null ? 0
                    : (vertical ? pk.getHeight() : pk.getWidth());
            stripSlotStarts[k] = offsets[k];
        }
        readerCurrCross = vertical ? curr.getWidth() : curr.getHeight();
        readerZoom.setContinuous(mode == 0 ? 3 : mode,
                mode == 2 ? offsets[marker] : 0f,
                mode != 2 ? offsets[marker] : 0f,
                readerCurrCross, readerCurrSize);
        readerZoom.setPageStrip(pages, mode != 2, gap);
        snapshotDetailStrip(pages, page, mode != 2);
        scheduleDetailCheck();
        float shift = (oldCurrStart - offsets[marker])
                * readerZoom.currentScale();
        readerZoom.keepViewWithShift(vertical ? 0f : shift,
                vertical ? shift : 0f);
        checkReaderContinuousEdge();
    }

    /* renamed from: lambda$scanBookFolder$100$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m130lambda$scanBookFolder$100$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {

        bookScanGeneration++;

    }

    /* renamed from: lambda$scanBookFolder$101$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m131lambda$scanBookFolder$101$comvictorvictorcriaMainActivity(AlertDialog alertDialog) {

        alertDialog.dismiss();

        bookFolderWarning = "Não consegui ler a pasta escolhida (ela pode ter sido movida ou apagada). Toque em \"Trocar pasta\" e escolha de novo.";

        host.tab = 3;

        host.render();

    }

    /* renamed from: lambda$scanBookFolder$102$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m132lambda$scanBookFolder$102$comvictorvictorcriaMainActivity(AlertDialog alertDialog, int i, int i2) {

        String sb = null;

        alertDialog.dismiss();

        if (i != bookScanGeneration) {

            return;

        }

        bookFolderWarning = "";

        host.tab = 3;

        host.currentTopic = null;

        host.render();

        if (i2 == 0) {

            sb = "Nenhum PDF encontrado nessa pasta.";

        } else {

            StringBuilder sb2 = new StringBuilder();

            sb2.append(i2);

            sb2.append(i2 == 1 ? " livro na biblioteca." : " livros na biblioteca.");

            sb = sb2.toString();

        }

        host.toast(sb);

    }

    /* renamed from: lambda$scanBookFolder$103$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m133lambda$scanBookFolder$103$comvictorvictorcriaMainActivity(Uri uri, final int i, final AlertDialog alertDialog) {

        try {

            scanBookFolderInner(uri, i, alertDialog);

        } catch (Throwable t) {

            host.runOnUiThread(() -> {

                try { alertDialog.dismiss(); } catch (Exception ignored) { }

                host.toast("Erro ao ler a pasta de PDFs. Tente uma pasta menor ou só com os PDFs.");

                host.render();

            });

        }

    }

    /* renamed from: lambda$showBookReader$109$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ boolean m151lambda$showBookReader$109$comvictorvictorcriaMainActivity(float[] fArr, View view, MotionEvent motionEvent) {

        if (motionEvent.getActionMasked() == 0) {

            fArr[0] = motionEvent.getX();

            fArr[1] = motionEvent.getY();

        } else if (motionEvent.getActionMasked() == 1 && false) { // rolagem livre em todos os modos, sem gesto de encaixe

            float x = motionEvent.getX() - fArr[0];

            float y = motionEvent.getY() - fArr[1];

            if (Math.abs(x) > host.dp(80) && Math.abs(y) < host.dp(70)) {

                goToReaderPage(readerPage + (x >= 0.0f ? -1 : 1));

            }

        }

        return false;

    }

    /* renamed from: lambda$showBookReader$110$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m152lambda$showBookReader$110$comvictorvictorcriaMainActivity(View view) {

        closeReader();

    }

    /* renamed from: lambda$showBookReader$111$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m153lambda$showBookReader$111$comvictorvictorcriaMainActivity(View view) {

        promptGoToPage();

    }

    /* renamed from: lambda$showBookReader$112$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m154lambda$showBookReader$112$comvictorvictorcriaMainActivity(View view) {

        goToReaderPage(readerPage - 1);

    }

    /* renamed from: lambda$showBookReader$113$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m155lambda$showBookReader$113$comvictorvictorcriaMainActivity(View view) {

        promptGoToPage();

    }

    /* renamed from: lambda$showBookReader$114$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m156lambda$showBookReader$114$comvictorvictorcriaMainActivity(View view) {

        goToReaderPage(readerPage + 1);

    }

    /* renamed from: lambda$showBooksTab$84$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m157lambda$showBooksTab$84$comvictorvictorcriaMainActivity(String str) {

        refreshFilteredBooks();

    }

    /* renamed from: lambda$showBooksTab$85$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m158lambda$showBooksTab$85$comvictorvictorcriaMainActivity(View view) {

        pickBookFolder();

    }

    /* renamed from: lambda$showBooksTab$86$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m159lambda$showBooksTab$86$comvictorvictorcriaMainActivity(View view) {

        scanBookFolder();

    }

    /* renamed from: lambda$showBooksTab$87$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m160lambda$showBooksTab$87$comvictorvictorcriaMainActivity(View view) {

        pickBooks();

    }

    /* renamed from: lambda$showBooksTab$88$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m161lambda$showBooksTab$88$comvictorvictorcriaMainActivity(View view) {

        confirmRemoveBookFolder();

    }

    /* renamed from: lambda$showBooksTab$89$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m162lambda$showBooksTab$89$comvictorvictorcriaMainActivity(Integer num) {

        bookSortMode = num.intValue();

        refreshFilteredBooks();

        host.render();

    }

    /* renamed from: lambda$showBooksTab$90$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m163lambda$showBooksTab$90$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {

        if (i < filteredBooks.size()) {

            host.captureCurrentGridScroll(); // voltar retorna nesta posição
            host.captureGridAnchor(filteredBooks.get(i).id);

            openReader(filteredBooks.get(i));

        }

    }

    /* renamed from: lambda$showBooksTab$91$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ boolean m164lambda$showBooksTab$91$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {

        if (i >= filteredBooks.size()) {

            return true;

        }

        bookOptions(filteredBooks.get(i));

        return true;

    }

    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
            int i, Bitmap bitmap, int i2, int prevSize, int currSize) {
        java.util.List<Bitmap> single = new java.util.ArrayList<>(5);
        single.add(null); single.add(null); single.add(bitmap);
        single.add(null); single.add(null);
        m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
                i, bitmap == null ? null : single, i2, prevSize, currSize, 0, 0, 0, 0, 0);
    }

    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
            int i, java.util.List<Bitmap> pages, int i2, int prevSize, int currSize,
            int nextSize, int currStart, int currCross, int prevStart, int nextStart) {
        if (i != readerRenderToken) {
            // renderização antiga: quem manda no estado é a mais nova; não
            // destravar nem apagar o deslocamento pendente dela
            return;
        }
        if (i == readerRenderToken && readerOpen) {
            readerLoading.setVisibility(8);
            if (pages == null) {
                // avanço falhou: volta p/ página de origem, não pula a que falhou
                if (readerAdvanceFrom >= 0 && readerAdvanceFrom != readerPage) {
                    readerPage = readerAdvanceFrom;
                    if (readerBook != null) {
                        readerBook.lastPage = readerPage;
                        host.saveStoreAsyncCoalesced();
                    }
                    updateReaderChrome();
                }
                readerAdvanceFrom = -1;
                readerAdvancing = false;
                pendingReaderShiftX = 0f;
                pendingReaderShiftY = 0f;
                pendingReaderSeamless = false;
                host.toast("Não consegui mostrar a página " + (i2 + 1) + " deste PDF.");
                return;
            }
            readerPrevSize = prevSize;
            readerCurrSize = currSize;
            readerNextSize = nextSize;
            readerCurrStart = currStart;
            stripCenterPage = i2;
            for (Bitmap pk2 : pages) {
                if (pk2 != null && !pk2.isRecycled()) pk2.prepareToDraw();
            }
            boolean verticalStrip = readerMode != 2;
            int stripTotal = 0;
            boolean stripFirst = true;
            for (int k = 0; k < 5; k++) {
                Bitmap pk = pages.get(k);
                stripSlotStarts[k] = stripTotal;
                stripSlotSizes[k] = pk == null ? 0
                        : (verticalStrip ? pk.getHeight() : pk.getWidth());
                if (pk == null) continue;
                if (!stripFirst) {
                    stripTotal += 24;
                    stripSlotStarts[k] = stripTotal;
                }
                stripFirst = false;
                stripTotal += stripSlotSizes[k];
            }
            readerCurrCross = currCross;
            boolean seamless = readerAdvancing && pendingReaderSeamless;
            float focus = currStart;
            // página inteira (0) vira rolagem vertical contínua com
            // escala de página inteira (fitMode 3), sem encaixe
            readerZoom.setContinuous(readerMode == 0 ? 3 : readerMode,
                    readerMode == 2 ? focus : 0f,
                    readerMode != 2 ? focus : 0f,
                    currCross, currSize);
            readerZoom.setPageStrip(pages, readerMode != 2, 24);
            snapshotDetailStrip(pages, i2, readerMode != 2);
            if (seamless) {
                // mesmo ponto visual, sem corte nem repetição: desloca
                // exatamente a diferença de início da página de origem
                // entre a faixa antiga e a nova, na escala de agora
                // (pinça durante a renderização não desalinha)
                int newOffset = readerAdvanceFrom == i2 - 1 ? prevStart
                        : readerAdvanceFrom == i2 + 1 ? nextStart
                        : pendingReaderOldOffset;
                float shift = (pendingReaderOldOffset - newOffset)
                        * readerZoom.currentScale();
                boolean vertical = readerMode != 2;
                readerZoom.keepViewWithShift(vertical ? 0f : shift,
                        vertical ? shift : 0f);
            } else {
                readerZoom.resetZoom();
                float f = host.pendingReaderZoom;
                if (f > 1.01f) {
                    readerZoom.m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(f);
                    host.pendingReaderZoom = 1.0f;
                }
            }
            if (seamless) {
                // marcador volta para a página VISUAL (slot 1 ou 3
                // da faixa nova), não fica no centro alvo: com o
                // marcador adiantado, a reavaliação imediata da
                // borda disparava recuo, depois avanço, em loop —
                // a página não saía do lugar em nenhum sentido
                int markerSlot = readerAdvanceFrom - i2 + 2;
                if (markerSlot >= 0 && markerSlot <= 4
                        && stripSlotSizes[markerSlot] > 0) {
                    readerPage = readerAdvanceFrom;
                    readerCurrStart = stripSlotStarts[markerSlot];
                    readerCurrSize = stripSlotSizes[markerSlot];
                    readerPrevSize = markerSlot > 0
                            ? stripSlotSizes[markerSlot - 1] : 0;
                    readerNextSize = markerSlot < 4
                            ? stripSlotSizes[markerSlot + 1] : 0;
                    if (readerBook != null) readerBook.lastPage = readerPage;
                    updateReaderChrome();
                }
            }
            readerAdvancing = false;
            readerAdvanceFrom = -1;
            pendingReaderShiftX = 0f;
            pendingReaderShiftY = 0f;
                pendingReaderSeamless = false;
            // se o dedo/inércia continuou durante a renderização, já reavalia
            checkReaderContinuousEdge();
            scheduleDetailCheck();
        }
    }

    /* renamed from: lambda$confirmRemoveBookFolder$99$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m58xb9ddcc6b(DialogInterface dialogInterface, int i) {
        bookScanGeneration++;
        try {
            host.getContentResolver().releasePersistableUriPermission(Uri.parse(host.store.booksFolderUri), 1);
        } catch (Exception unused) {
        }
        synchronized (host.store) {
            for (int size = host.store.books.size() - 1; size >= 0; size--) {
                Store.Book book = host.store.books.get(size);
                if (book.sourceFolderUri != null && !book.sourceFolderUri.isEmpty()) {
                    host.store.books.remove(size);
                }
            }
            host.store.booksFolderUri = "";
            host.store.booksFolderName = "";
            host.store.save();
        }
        bookFolderWarning = "";
        host.suppressGridRestore = true; // sem a pasta: começa do início
        host.render();
        host.toast("Pasta removida da biblioteca.");
    }

    /** Fotografa a geometria da faixa instalada (mesma conta do
     *  setPageStrip) para o recorte cair sobre a página certa mesmo
     *  depois de avanço contínuo/refill trocarem a faixa. */
    void snapshotDetailStrip(java.util.List<Bitmap> pages, int centerPage,
            boolean vertical) {
        this.detailStripPages = pages;
        this.detailStripCenterPage = centerPage;
        this.detailStripVertical = vertical;
        this.detailStripOffsets = new int[pages.size()];
        int total = 0;
        int cross = 0;
        boolean first = true;
        for (int k = 0; k < pages.size(); k++) {
            Bitmap b = pages.get(k);
            this.detailStripOffsets[k] = total;
            if (b == null) continue;
            if (!first) {
                total += 24;
                this.detailStripOffsets[k] = total;
            }
            first = false;
            total += vertical ? b.getHeight() : b.getWidth();
            cross = Math.max(cross, vertical ? b.getWidth() : b.getHeight());
        }
        this.detailContentW = vertical ? cross : total;
        this.detailContentH = vertical ? total : cross;
        if (this.readerDetailOverlay != null) {
            this.readerDetailOverlay.invalidate();
        }
    }

    /** Pan/pinça/inércia: o recorte acompanha o desenho na hora e o
     *  re-render só é agendado (debounce) — durante o gesto vale a
     *  página base ampliada, sem travar dedo nem inércia. */
    void onReaderPanForDetail() {
        if (this.readerDetailOverlay != null) {
            this.readerDetailOverlay.invalidate();
        }
        scheduleDetailCheck();
    }

    void scheduleDetailCheck() {
        // Runnable único reusado: pan/inércia chama isto a cada
        // quadro e não pode alocar nem enfileirar sem fim
        host.mainHandler.removeCallbacks(this.detailPending);
        // espera o gesto/inércia assentar: pan contínuo adia sempre
        host.mainHandler.postDelayed(this.detailPending, 170L);
    }

    /** Com zoom assentado, pede recorte nítido das páginas visíveis
     *  que ainda não estão cobertas. Render fora da UI, um recorte
     *  por página visível (no máximo 2), teto de pixels no cache. */
    void checkReaderDetail() {
        if (!this.readerOpen || this.readerSession == null
                || this.readerZoom == null || this.detailStripPages == null) {
            return;
        }
        if (this.readerZoom.isPinching() || this.readerAdvancing) {
            // dedo parado segurando o zoom não pode matar o recorte:
            // reagenda até assentar (soltar também reagenda via pan)
            scheduleDetailCheck();
            return;
        }
        float zoom = this.readerZoom.zoomFactor();
        if (zoom < ReaderPageCache.DETAIL_MIN_ZOOM) return;
        float scale = this.readerZoom.currentScale();
        if (!(scale > 0f) || this.readerZoom.getWidth() <= 0) return;
        float visLeft = -this.readerZoom.translationX() / scale;
        float visTop = -this.readerZoom.translationY() / scale;
        float visRight = visLeft + this.readerZoom.getWidth() / scale;
        float visBottom = visTop + this.readerZoom.getHeight() / scale;
        final PdfUtil.Session session = this.readerSession;
        final float detailScale = ReaderPageCache.detailScale(scale, zoom);
        if (!(detailScale > 0f)) return;
        java.util.List<Object[]> jobs = new java.util.ArrayList<>();
        for (int k = 0; k < this.detailStripPages.size(); k++) {
            Bitmap base = this.detailStripPages.get(k);
            if (base == null) continue;
            int page = this.detailStripCenterPage + k - 2;
            if (page < 0 || page >= this.readerPageCount) continue;
            float pageLeft = this.detailStripVertical
                    ? (this.detailContentW - base.getWidth()) / 2f
                    : this.detailStripOffsets[k];
            float pageTop = this.detailStripVertical
                    ? this.detailStripOffsets[k]
                    : (this.detailContentH - base.getHeight()) / 2f;
            float x0 = Math.max(visLeft, pageLeft);
            float y0 = Math.max(visTop, pageTop);
            float x1 = Math.min(visRight, pageLeft + base.getWidth());
            float y1 = Math.min(visBottom, pageTop + base.getHeight());
            if (x1 - x0 < 8f || y1 - y0 < 8f) continue;
            float rx = x0 - pageLeft;
            float ry = y0 - pageTop;
            float rw = x1 - x0;
            float rh = y1 - y0;
            boolean covered = false;
            for (DetailTile tile : this.detailTiles) {
                if (tile.page == page && tile.bmp != null
                        && !tile.bmp.isRecycled()
                        && ReaderPageCache.detailCovers(tile.region,
                                tile.scale, rx, ry, rw, rh, scale)) {
                    covered = true;
                    break;
                }
            }
            if (covered) continue;
            float[] region = ReaderPageCache.quantizeRegion(rx, ry, rw, rh,
                    base.getWidth(), base.getHeight());
            jobs.add(new Object[]{page, base.getWidth(), region});
        }
        if (jobs.isEmpty()) return;
        final int generation = ++this.detailGeneration;
        readerPool.execute(() -> {
            java.util.List<DetailTile> ready = new java.util.ArrayList<>();
            for (Object[] job : jobs) {
                // avanço de faixa tem prioridade: recorte espera a
                // próxima assentada em vez de segurar a sessão
                if (generation != this.detailGeneration
                        || session != this.readerSession
                        || this.readerAdvancing) return;
                int page = (Integer) job[0];
                int baseWidth = (Integer) job[1];
                float[] region = (float[]) job[2];
                Bitmap bmp = ReaderPageCache.cachedDetail(
                        this.readerPageCache, session, page, baseWidth,
                        region[0], region[1], region[2], region[3],
                        detailScale);
                if (bmp == null) continue;
                DetailTile tile = new DetailTile();
                tile.page = page;
                tile.region = region;
                tile.scale = detailScale;
                tile.bmp = bmp;
                ready.add(tile);
            }
            if (ready.isEmpty()) return;
            host.runOnUiThread(() -> {
                if (generation != this.detailGeneration
                        || session != this.readerSession
                        || !this.readerOpen) return;
                long now = android.os.SystemClock.uptimeMillis();
                for (DetailTile tile : ready) {
                    tile.installedAt = now;
                    this.detailTiles.removeIf(t -> t.page == tile.page);
                    this.detailTiles.add(tile);
                }
                // só os recortes recentes ficam: página longe do
                // centro não segura memória/textura
                while (this.detailTiles.size() > 3) {
                    this.detailTiles.remove(0);
                }
                if (this.readerDetailOverlay != null) {
                    this.readerDetailOverlay.invalidate();
                }
            });
        });
    }

    /** Desenha os recortes sobre a faixa, na geometria exata dela:
     *  mesma escala/translação do ZoomImageView, sem tocar nelas.
     *  Entrada com fade curto (só nitidez muda, nada se move). */
    void drawReaderDetail(Canvas canvas, android.graphics.Paint paint,
            android.graphics.RectF dest) {
        if (this.detailTiles.isEmpty() || this.readerZoom == null
                || this.detailStripPages == null
                || this.detailStripOffsets == null) return;
        // fade conforme o zoom: some suave entre 1,35x e 1,05x em
        // vez de desaparecer de corte seco perto do tamanho original
        int zoomAlpha = PinchZoom.detailAlpha(this.readerZoom.zoomFactor());
        if (zoomAlpha <= 0) return;
        float scale = this.readerZoom.currentScale();
        if (!(scale > 0f)) return;
        float tx = this.readerZoom.translationX();
        float ty = this.readerZoom.translationY();
        long now = android.os.SystemClock.uptimeMillis();
        boolean fading = false;
        for (DetailTile tile : this.detailTiles) {
            if (tile.bmp == null || tile.bmp.isRecycled()) continue;
            int slot = tile.page - this.detailStripCenterPage + 2;
            if (slot < 0 || slot >= this.detailStripPages.size()) continue;
            Bitmap base = this.detailStripPages.get(slot);
            if (base == null) continue;
            float pageLeft = this.detailStripVertical
                    ? (this.detailContentW - base.getWidth()) / 2f
                    : this.detailStripOffsets[slot];
            float pageTop = this.detailStripVertical
                    ? this.detailStripOffsets[slot]
                    : (this.detailContentH - base.getHeight()) / 2f;
            dest.set((pageLeft + tile.region[0]) * scale + tx,
                    (pageTop + tile.region[1]) * scale + ty,
                    (pageLeft + tile.region[0] + tile.region[2]) * scale + tx,
                    (pageTop + tile.region[1] + tile.region[3]) * scale + ty);
            if (dest.right < 0f || dest.bottom < 0f
                    || dest.left > canvas.getWidth()
                    || dest.top > canvas.getHeight()) continue;
            long age = now - tile.installedAt;
            int alpha = zoomAlpha;
            if (age < 110L) {
                alpha = alpha * (int) (255L * Math.max(0L, age) / 110L) / 255;
                fading = true;
            }
            paint.setAlpha(alpha);
            canvas.drawBitmap(tile.bmp, null, dest, paint);
        }
        paint.setAlpha(255);
        if (fading && this.readerDetailOverlay != null) {
            this.readerDetailOverlay.postInvalidateOnAnimation();
        }
    }
}
