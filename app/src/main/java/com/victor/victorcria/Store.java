package com.victor.victorcria;

import android.content.Context;
import com.victor.victorcria.StudyUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Store {
    private final File baseDir;
    private final File bookThumbsDir;
    private final File booksDir;
    private final File dataFile;
    private final File imagesDir;
    public int lastPurgedTrashCount;
    /** data.json ilegível na abertura (cópia guardada como
     *  data.json.corrompido-*): a UI deve avisar, nunca abrir vazio
     *  em silêncio como se fosse instalação nova. */
    public volatile boolean dataCorruptedOnLoad = false;
    /** data.json principal ilegível, mas o .tmp íntegro assumiu. */
    public volatile boolean dataRecoveredFromTmp = false;
    /** Journal de restauração não pôde ser desfeito/concluído na abertura. */
    public volatile boolean restoreRecoveryFailed = false;
    private final File thumbsDir;
    public final List<Topic> topics = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<Board> boards = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<Palette> palettes = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<Book> books = new java.util.concurrent.CopyOnWriteArrayList<>();
    public String profileName = "Victor";
    public String profileFocus = "";
    public final List<StudyItem> studyItems = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<FavoriteLesson> favoriteLessons = new java.util.concurrent.CopyOnWriteArrayList<>();
    public String pinterestUrl = "";
    public final List<SocialLink> socialLinks = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final Map<String, Integer> socialDenseGrid = new HashMap();
    public int folderSortMode = 0;
    public boolean miniPlayerEnabled = true;
    public float miniPlayerPosX = -1.0f;
    public float miniPlayerPosY = -1.0f;
    public boolean miniPlayerCollapsed = false;
    public boolean breakRemindersEnabled = true;
    public int breakIntervalMinutes = 25;
    public long nextBreakReminderAt = 0;
    public String breakBoardId = "";
    public String breakBoardName = "";
    public long breakSessionStartedAt = 0;
    public long breakPauseEndsAt = 0;
    public int breakSuggestionIndex = 0;
    public int breakSnoozeCount = 0;
    public String mascotId = "xereka"; // xereka | patoncio
    public String mascotPackId = ""; // pacote instalado em uso ("" = mascote atual)
    public String profileMascotId = ""; // legado: mascotes de perfil removidos; valor salvo e preservado e ignorado
    public int breakLastEntrySide = -1;
    public final List<StudyUtil.Entry> studyTime = new java.util.concurrent.CopyOnWriteArrayList<>();
    public boolean trashEnabled = true;
    public final List<TrashImage> trashImages = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<TrashTopic> trashTopics = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<TrashBoard> trashBoards = new java.util.concurrent.CopyOnWriteArrayList<>();
    public final List<TrashBook> trashBooks = new java.util.concurrent.CopyOnWriteArrayList<>();
    public String booksFolderUri = "";
    public String booksFolderName = "";
    public final List<String> excludedBookIds = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static final class Board {
        public String id;
        public String name;
        public float scale = 1.0f;
        public float tx = 0.0f;
        public float ty = 0.0f;
        public final List<BoardItem> items = new java.util.concurrent.CopyOnWriteArrayList<>();
        public final List<Connection> connections = new java.util.concurrent.CopyOnWriteArrayList<>();
        public long createdAt = System.currentTimeMillis();

        Board(String str, String str2) {
            this.id = str;
            this.name = str2;
        }

        public BoardItem findItem(String str) {
            for (BoardItem boardItem : this.items) {
                if (boardItem.id.equals(str)) {
                    return boardItem;
                }
            }
            return null;
        }

        public void removeItem(BoardItem boardItem) {
            this.items.remove(boardItem);
            for (int size = this.connections.size() - 1; size >= 0; size--) {
                Connection connection = this.connections.get(size);
                if (connection.fromId.equals(boardItem.id) || connection.toId.equals(boardItem.id)) {
                    this.connections.remove(size);
                }
            }
        }

        public boolean toggleConnection(String str, String str2) {
            for (int i = 0; i < this.connections.size(); i++) {
                Connection connection = this.connections.get(i);
                if ((connection.fromId.equals(str) && connection.toId.equals(str2)) || (connection.fromId.equals(str2) && connection.toId.equals(str))) {
                    this.connections.remove(i);
                    return false;
                }
            }
            this.connections.add(new Connection(str, str2));
            return true;
        }
    }

    public static final class BoardItem {
        public float h;
        public String id;
        public String imageId;
        public float w;
        public float x;
        public float y;

        BoardItem(String str, String str2, float f, float f2, float f3, float f4) {
            this.id = str;
            this.imageId = str2;
            this.x = f;
            this.y = f2;
            this.w = f3;
            this.h = f4;
        }
    }

    public static final class Book {
        public long addedAt;
        public String fileName;
        public long fileSize;
        public String id;
        public int lastPage;
        public int pageCount;
        public String title;
        public String uri = "";
        public String documentId = "";
        public String sourceFolderUri = "";
        public boolean titleCustom = false;
        public String folderPath = "";

        Book(String str, String str2, String str3, long j) {
            this.id = str;
            this.title = str2;
            this.fileName = str3;
            this.addedAt = j;
        }
    }

    public static final class Connection {
        public String fromId;
        public String toId;

        Connection(String str, String str2) {
            this.fromId = str;
            this.toId = str2;
        }
    }

    public static final class FavoriteLesson {
        public String videoId;
        public String title = "";
        public String channel = "";
        public String durationText = "";
        public String viewsText = "";
        public String thumbUrl = "";
        public String lang = "";
        public long savedAt = System.currentTimeMillis();

        FavoriteLesson(String str) {
            this.videoId = str;
        }
    }

    public static final class ImageItem {
        public long addedAt;
        public String fileName;
        public String id;
        public String note = "";
        public String title = "";
        public String sourceKey = "";
        public String sourceOrigin = ""; // "local:<uri do arquivo no celular/SD>" ou "web:<url da mídia no site>"
        // proporcao real p/ alvenaria Pinterest; 0 = ainda nao
        // conhecida (JSON antigo sem w/h continua valendo)
        public int width = 0;
        public int height = 0;

        ImageItem(String str, String str2, long j) {
            this.id = str;
            this.fileName = str2;
            this.addedAt = j;
        }

        public boolean hasNote() {
            String str = this.note;
            return (str == null || str.trim().isEmpty()) ? false : true;
        }

        public boolean hasTitle() {
            String str = this.title;
            return (str == null || str.trim().isEmpty()) ? false : true;
        }
    }

    public static final class Palette {
        public final List<String> colors = new java.util.concurrent.CopyOnWriteArrayList<>();
        public long createdAt = System.currentTimeMillis();
        public String id;
        public String name;

        Palette(String str, String str2) {
            this.id = str;
            this.name = str2;
        }
    }

    public static final class SocialLink {
        public String id;
        public String name;
        public String url;
        public String lastUrl = "";
        public long createdAt = System.currentTimeMillis();

        SocialLink(String str, String str2, String str3) {
            this.id = str;
            this.name = str2;
            this.url = str3;
        }
    }

    public static final class StudyItem {
        public static final int PRIORITY_HIGH = 0;
        public static final int PRIORITY_LOW = 2;
        public static final int PRIORITY_MEDIUM = 1;
        public long createdAt = System.currentTimeMillis();
        public String id;
        public int priority;
        public String title;

        StudyItem(String str, String str2, int i) {
            this.id = str;
            this.title = str2;
            this.priority = i;
        }
    }

    public static final class Topic {
        public long createdAt;
        public String id;
        public final List<ImageItem> images = new java.util.concurrent.CopyOnWriteArrayList<>();
        public String name;
        public long updatedAt;

        Topic(String str, String str2) {
            this.id = str;
            this.name = str2;
            long currentTimeMillis = System.currentTimeMillis();
            this.createdAt = currentTimeMillis;
            this.updatedAt = currentTimeMillis;
        }

        public void touch() {
            this.updatedAt = System.currentTimeMillis();
        }
    }

    public static final class TrashBoard {
        public Board board;
        public long deletedAt;

        TrashBoard(Board board, long j) {
            this.board = board;
            this.deletedAt = j;
        }
    }

    public static final class TrashBook {
        public Book book;
        public long deletedAt;

        TrashBook(Book book, long j) {
            this.book = book;
            this.deletedAt = j;
        }
    }

    public static final class TrashImage {
        public String boardPlacements = "";
        public long deletedAt;
        public ImageItem item;
        public String topicId;
        public String topicName;

        TrashImage(ImageItem imageItem, String str, String str2, long j) {
            this.topicId = "";
            this.topicName = "";
            this.item = imageItem;
            this.topicId = str == null ? "" : str;
            this.topicName = str2 == null ? "" : str2;
            this.deletedAt = j;
        }
    }

    public static final class TrashTopic {
        public String boardPlacements = "";
        public long deletedAt;
        public Topic topic;

        TrashTopic(Topic topic, long j) {
            this.topic = topic;
            this.deletedAt = j;
        }
    }

    public Store(Context context) {
        this.lastPurgedTrashCount = 0;
        File filesDir = context.getFilesDir();
        this.baseDir = filesDir;
        this.dataFile = new File(filesDir, "data.json");
        File file = new File(filesDir, "images");
        this.imagesDir = file;
        File file2 = new File(context.getCacheDir(), "thumbs");
        this.thumbsDir = file2;
        File file3 = new File(filesDir, "books");
        this.booksDir = file3;
        File file4 = new File(context.getCacheDir(), "book-thumbs");
        this.bookThumbsDir = file4;
        // crash no meio de uma restauração: journal decide desfazer ou
        // concluir ANTES de ler data.json/mídias (nunca estado misturado)
        try {
            this.restoreRecoveryFailed =
                    !BackupUtil.recoverInterruptedRestore(context, filesDir);
        } catch (Exception ignored) {
            this.restoreRecoveryFailed = true;
        }
        file.mkdirs();
        file2.mkdirs();
        file3.mkdirs();
        file4.mkdirs();
        load();
        this.lastPurgedTrashCount = purgeExpiredTrash();
    }

    private static void addSourceKey(Set<String> set, ImageItem imageItem) {
        if (imageItem.sourceKey == null || imageItem.sourceKey.isEmpty()) {
            return;
        }
        set.add(imageItem.sourceKey);
    }

    /** Float finito e dentro de faixa: NaN/Infinity de backup editado
     *  não pode travar a prancheta nem todos os saves futuros. */
    private static float finiteFloat(double v, float fallback, float min, float max) {
        return FileUtil.finiteFloat(v, fallback, min, max);
    }

    private static float finiteFloat(float v, float fallback, float min, float max) {
        return FileUtil.finiteFloat(v, fallback, min, max);
    }

    private static Board boardFromJson(JSONObject jSONObject) {
        String str;
        String str2;
        JSONArray jSONArray;
        String str3;
        String str4 = "id";
        Board board = new Board(jSONObject.optString("id", UUID.randomUUID().toString()), jSONObject.optString("name", "Prancheta"));
        board.createdAt = jSONObject.optLong("createdAt", board.createdAt);
        board.scale = finiteFloat(jSONObject.optDouble("scale", 1.0d), 1.0f, 0.15f, 5.0f);
        double d = 0.0d;
        board.tx = finiteFloat(jSONObject.optDouble("tx", 0.0d), 0.0f, -100000f, 100000f);
        board.ty = finiteFloat(jSONObject.optDouble("ty", 0.0d), 0.0f, -100000f, 100000f);
        JSONArray optJSONArray = jSONObject.optJSONArray("items");
        String str5 = "";
        if (optJSONArray != null) {
            int i = 0;
            while (i < optJSONArray.length()) {
                JSONObject optJSONObject = optJSONArray.optJSONObject(i);
                if (optJSONObject == null) {
                    jSONArray = optJSONArray;
                    str3 = str4;
                    str2 = str5;
                } else {
                    str2 = str5;
                    jSONArray = optJSONArray;
                    str3 = str4;
                    board.items.add(new BoardItem(optJSONObject.optString(str4, UUID.randomUUID().toString()), optJSONObject.optString("imageId", str5), finiteFloat(optJSONObject.optDouble("x", d), 0.0f, -100000f, 100000f), finiteFloat(optJSONObject.optDouble("y", d), 0.0f, -100000f, 100000f), finiteFloat(optJSONObject.optDouble("w", 220.0d), 220.0f, 1.0f, 10000f), finiteFloat(optJSONObject.optDouble("h", 220.0d), 220.0f, 1.0f, 10000f)));
                }
                i++;
                str5 = str2;
                str4 = str3;
                optJSONArray = jSONArray;
                d = 0.0d;
            }
        }
        String str6 = str5;
        JSONArray optJSONArray2 = jSONObject.optJSONArray("connections");
        if (optJSONArray2 != null) {
            int i2 = 0;
            while (i2 < optJSONArray2.length()) {
                JSONObject optJSONObject2 = optJSONArray2.optJSONObject(i2);
                if (optJSONObject2 == null) {
                    str = str6;
                } else {
                    str = str6;
                    board.connections.add(new Connection(optJSONObject2.optString("from", str), optJSONObject2.optString("to", str)));
                }
                i2++;
                str6 = str;
            }
        }
        return board;
    }

    private static JSONObject boardToJson(Board board) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", board.id);
        jSONObject.put("name", board.name);
        jSONObject.put("createdAt", board.createdAt);
        jSONObject.put("scale", finiteFloat(board.scale, 1.0f, 0.15f, 5.0f));
        jSONObject.put("tx", finiteFloat(board.tx, 0.0f, -100000f, 100000f));
        jSONObject.put("ty", finiteFloat(board.ty, 0.0f, -100000f, 100000f));
        JSONArray jSONArray = new JSONArray();
        for (BoardItem boardItem : board.items) {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("id", boardItem.id);
            jSONObject2.put("imageId", boardItem.imageId);
            jSONObject2.put("x", finiteFloat(boardItem.x, 0.0f, -100000f, 100000f));
            jSONObject2.put("y", finiteFloat(boardItem.y, 0.0f, -100000f, 100000f));
            jSONObject2.put("w", finiteFloat(boardItem.w, 220.0f, 1.0f, 10000f));
            jSONObject2.put("h", finiteFloat(boardItem.h, 220.0f, 1.0f, 10000f));
            jSONArray.put(jSONObject2);
        }
        jSONObject.put("items", jSONArray);
        JSONArray jSONArray2 = new JSONArray();
        for (Connection connection : board.connections) {
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("from", connection.fromId);
            jSONObject3.put("to", connection.toId);
            jSONArray2.put(jSONObject3);
        }
        jSONObject.put("connections", jSONArray2);
        return jSONObject;
    }

    private static Book bookFromJson(JSONObject jSONObject) {
        if (jSONObject == null) {
            return null;
        }
        String optString = jSONObject.optString("file", "");
        if (!optString.isEmpty() && !FileUtil.isSafeFlatFileName(optString)) {
            return null; // file com travessia não vira caminho
        }
        if (optString.isEmpty() && jSONObject.optString("uri", "").isEmpty()) {
            return null;
        }
        String bookId = jSONObject.optString("id", "");
        if (bookId.isEmpty() || bookId.length() > 4096) {
            bookId = optString.isEmpty() ? UUID.randomUUID().toString()
                    : idOf(new File(optString));
        }
        // id de livro externo é documentId (pode ter / e :): ele nunca
        // vira caminho — bookThumbFile usa hash p/ id não chapado
        Book book = new Book(bookId, jSONObject.optString("title", "Sem título"), optString, jSONObject.optLong("addedAt", 0L));
        book.pageCount = jSONObject.optInt("pageCount", 0);
        book.fileSize = jSONObject.optLong("fileSize", 0L);
        book.lastPage = Math.max(0, jSONObject.optInt("lastPage", 0));
        book.uri = jSONObject.optString("uri", "");
        book.documentId = jSONObject.optString("documentId", "");
        book.sourceFolderUri = jSONObject.optString("sourceFolderUri", "");
        book.titleCustom = jSONObject.optBoolean("titleCustom", false);
        book.folderPath = jSONObject.optString("folderPath", "");
        return book;
    }

    private static JSONObject bookToJson(Book book) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", book.id);
        jSONObject.put("title", book.title);
        jSONObject.put("file", book.fileName);
        jSONObject.put("addedAt", book.addedAt);
        jSONObject.put("pageCount", book.pageCount);
        jSONObject.put("fileSize", book.fileSize);
        jSONObject.put("lastPage", book.lastPage);
        jSONObject.put("uri", book.uri == null ? "" : book.uri);
        jSONObject.put("documentId", book.documentId == null ? "" : book.documentId);
        jSONObject.put("sourceFolderUri", book.sourceFolderUri == null ? "" : book.sourceFolderUri);
        jSONObject.put("titleCustom", book.titleCustom);
        jSONObject.put("folderPath", book.folderPath != null ? book.folderPath : "");
        return jSONObject;
    }

    private void deleteImageFiles(ImageItem imageItem) {
        imageFile(imageItem).delete();
        thumbFile(imageItem).delete();
    }

    public static String idOf(File file) {
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        return lastIndexOf > 0 ? name.substring(0, lastIndexOf) : name;
    }

    private static ImageItem imageFromJson(JSONObject jSONObject) {
        if (jSONObject == null) {
            return null;
        }
        String optString = jSONObject.optString("file", "");
        if (!FileUtil.isSafeFlatFileName(optString)) {
            return null;
        }
        String imageId = jSONObject.optString("id", idOf(new File(optString)));
        if (!FileUtil.isSafeFlatId(imageId)) {
            // id vira nome do thumb: id hostil não entra (nem como caminho)
            return null;
        }
        ImageItem imageItem = new ImageItem(imageId, optString, jSONObject.optLong("addedAt", 0L));
        imageItem.note = jSONObject.optString("note", "");
        imageItem.title = jSONObject.optString("title", "");
        imageItem.sourceKey = jSONObject.optString("sourceKey", "");
        imageItem.sourceOrigin = jSONObject.optString("sourceOrigin", "");
        imageItem.width = jSONObject.optInt("w", 0);
        imageItem.height = jSONObject.optInt("h", 0);
        return imageItem;
    }

    private static JSONObject imageToJson(ImageItem imageItem) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", imageItem.id);
        jSONObject.put("file", imageItem.fileName);
        jSONObject.put("addedAt", imageItem.addedAt);
        jSONObject.put("note", imageItem.note == null ? "" : imageItem.note);
        jSONObject.put("title", imageItem.title == null ? "" : imageItem.title);
        jSONObject.put("sourceKey", imageItem.sourceKey != null ? imageItem.sourceKey : "");
        jSONObject.put("sourceOrigin", imageItem.sourceOrigin != null ? imageItem.sourceOrigin : "");
        if (imageItem.width > 0 && imageItem.height > 0) {
            jSONObject.put("w", imageItem.width);
            jSONObject.put("h", imageItem.height);
        }
        return jSONObject;
    }

    /** Reset COMPLETO e consistente de todo o estado em memória:
     *  abertura, recuperação pelo .tmp e corrupção usam o mesmo —
     *  nenhum campo (mascote, miniplayer, grade, ordenação...) herda
     *  valor de uma leitura parcial que falhou no meio. */
    private void resetStateToDefaults() {
        this.topics.clear();
        this.boards.clear();
        this.palettes.clear();
        this.books.clear();
        this.excludedBookIds.clear();
        this.studyItems.clear();
        this.favoriteLessons.clear();
        this.socialLinks.clear();
        this.socialDenseGrid.clear();
        this.folderSortMode = 0;
        this.trashImages.clear();
        this.trashTopics.clear();
        this.trashBoards.clear();
        this.trashBooks.clear();
        this.studyTime.clear();
        this.breakRemindersEnabled = true;
        this.breakIntervalMinutes = 25;
        this.nextBreakReminderAt = 0L;
        this.breakBoardId = "";
        this.breakBoardName = "";
        this.breakSessionStartedAt = 0L;
        this.breakPauseEndsAt = 0L;
        this.breakSuggestionIndex = 0;
        this.breakSnoozeCount = 0;
        this.breakLastEntrySide = -1;
        this.mascotId = "xereka";
        this.mascotPackId = "";
        this.profileMascotId = "";
        this.trashEnabled = true;
        this.miniPlayerEnabled = true;
        this.miniPlayerPosX = -1.0f;
        this.miniPlayerPosY = -1.0f;
        this.miniPlayerCollapsed = false;
        this.pinterestUrl = "";
        this.profileName = "Victor";
        this.profileFocus = "";
        this.booksFolderUri = "";
        this.booksFolderName = "";
    }

    /** Duplicados id/file vindos de backup editado: a primeira
     *  ocorrência fica, as seguintes saem — dois itens com o mesmo
     *  arquivo fariam apagar um apagar a mídia do outro. */
    private void dedupeLoaded() {
        java.util.Set<String> topicIds = new HashSet<>();
        this.topics.removeIf(t -> t.id == null || !topicIds.add(t.id));
        java.util.Set<String> boardIds = new HashSet<>();
        this.boards.removeIf(b -> b.id == null || !boardIds.add(b.id));
        java.util.Set<String> paletteIds = new HashSet<>();
        this.palettes.removeIf(pl -> pl.id == null || !paletteIds.add(pl.id));
        java.util.Set<String> socialIds = new HashSet<>();
        this.socialLinks.removeIf(sl -> sl.id == null || !socialIds.add(sl.id));
        java.util.Set<String> imageIds = new HashSet<>();
        java.util.Set<String> imageFiles = new HashSet<>();
        for (Topic t : this.topics) {
            t.images.removeIf(im -> !imageIds.add(im.id)
                    || !imageFiles.add(im.fileName));
        }
        this.trashImages.removeIf(ti -> ti.item == null
                || !imageIds.add(ti.item.id)
                || !imageFiles.add(ti.item.fileName));
        for (TrashTopic tt : this.trashTopics) {
            if (tt.topic != null) {
                tt.topic.images.removeIf(im -> !imageIds.add(im.id)
                        || !imageFiles.add(im.fileName));
            }
        }
        java.util.Set<String> bookIds = new HashSet<>();
        java.util.Set<String> bookFiles = new HashSet<>();
        this.books.removeIf(b -> !bookIds.add(b.id)
                || (b.fileName != null && !b.fileName.isEmpty()
                        && !bookFiles.add(b.fileName)));
        this.trashBooks.removeIf(tb -> tb.book == null
                || !bookIds.add(tb.book.id)
                || (tb.book.fileName != null && !tb.book.fileName.isEmpty()
                        && !bookFiles.add(tb.book.fileName)));
        java.util.Set<String> excluded = new HashSet<>();
        this.excludedBookIds.removeIf(id -> id == null || id.isEmpty()
                || !excluded.add(id));
    }

    private void load() {
        JSONObject optJSONObject;
        Book bookFromJson;
        JSONObject optJSONObject2;
        JSONObject optJSONObject3;
        JSONObject optJSONObject4;
        ImageItem imageFromJson;
        Book bookFromJson2;
        resetStateToDefaults();
        int i = 1;
        File tmpFile = new File(this.dataFile.getParentFile(), "data.json.tmp");
        if (!this.dataFile.exists()) {
            // crash no meio da troca: o .tmp completo (com fsync) é a cópia boa
            if (tmpFile.exists() && tmpFile.length() > 2) {
                tmpFile.renameTo(this.dataFile);
            }
            if (!this.dataFile.exists()) return;
        }
        try {
            FileInputStream fileInputStream = new FileInputStream(this.dataFile);
            try {
                long fileLen = this.dataFile.length();
                if (fileLen <= 0 || fileLen > 64L * 1024 * 1024) {
                    throw new java.io.IOException("data.json tamanho inválido");
                }
                int length = (int) fileLen;
                byte[] bArr = new byte[length];
                int i2 = 0;
                while (i2 < length) {
                    int read = fileInputStream.read(bArr, i2, length - i2);
                    if (read < 0) {
                        break;
                    } else {
                        i2 += read;
                    }
                }
                fileInputStream.close();
                JSONObject jSONObject = new JSONObject(new String(bArr, StandardCharsets.UTF_8));
                JSONArray optJSONArray = jSONObject.optJSONArray("topics");
                if (optJSONArray != null) {
                    for (int i3 = 0; i3 < optJSONArray.length(); i3++) {
                        JSONObject optJSONObject5 = optJSONArray.optJSONObject(i3);
                        if (optJSONObject5 != null) {
                            this.topics.add(topicFromJson(optJSONObject5));
                        }
                    }
                }
                JSONArray optJSONArray2 = jSONObject.optJSONArray("boards");
                if (optJSONArray2 != null) {
                    for (int i4 = 0; i4 < optJSONArray2.length(); i4++) {
                        JSONObject optJSONObject6 = optJSONArray2.optJSONObject(i4);
                        if (optJSONObject6 != null) {
                            this.boards.add(boardFromJson(optJSONObject6));
                        }
                    }
                }
                JSONArray optJSONArray3 = jSONObject.optJSONArray("palettes");
                if (optJSONArray3 != null) {
                    for (int i5 = 0; i5 < optJSONArray3.length(); i5++) {
                        JSONObject jSONObject2 = optJSONArray3.optJSONObject(i5);
                        if (jSONObject2 == null) continue;
                        Palette palette = new Palette(jSONObject2.optString("id", UUID.randomUUID().toString()), jSONObject2.optString("name", "Paleta"));
                        palette.createdAt = jSONObject2.optLong("createdAt", palette.createdAt);
                        JSONArray optJSONArray4 = jSONObject2.optJSONArray("colors");
                        if (optJSONArray4 != null) {
                            for (int i6 = 0; i6 < optJSONArray4.length(); i6++) {
                                String optString = optJSONArray4.optString(i6, "");
                                if (!optString.isEmpty()) {
                                    palette.colors.add(optString);
                                }
                            }
                        }
                        this.palettes.add(palette);
                    }
                }
                JSONArray optJSONArray5 = jSONObject.optJSONArray("books");
                if (optJSONArray5 != null) {
                    for (int i7 = 0; i7 < optJSONArray5.length(); i7++) {
                        JSONObject optJSONObject7 = optJSONArray5.optJSONObject(i7);
                        if (optJSONObject7 != null && (bookFromJson2 = bookFromJson(optJSONObject7)) != null) {
                            this.books.add(bookFromJson2);
                        }
                    }
                }
                JSONObject optJSONObject8 = jSONObject.optJSONObject("profile");
                if (optJSONObject8 != null) {
                    this.profileName = optJSONObject8.optString("name", "");
                    this.profileFocus = optJSONObject8.optString("focus", "");
                    JSONArray optJSONArray6 = optJSONObject8.optJSONArray("studyItems");
                    if (optJSONArray6 != null) {
                        int i8 = 0;
                        while (i8 < optJSONArray6.length()) {
                            JSONObject jSONObject3 = optJSONArray6.optJSONObject(i8);
                            if (jSONObject3 == null) { i8++; continue; }
                            String trim = jSONObject3.optString("title", "").trim();
                            if (!trim.isEmpty()) {
                                StudyItem studyItem = new StudyItem(jSONObject3.optString("id", UUID.randomUUID().toString()), trim, Math.max(0, Math.min(2, jSONObject3.optInt("priority", i))));
                                studyItem.createdAt = jSONObject3.optLong("createdAt", studyItem.createdAt);
                                this.studyItems.add(studyItem);
                            }
                            i8++;
                            i = 1;
                        }
                    }
                }
                JSONArray optJSONArray7 = jSONObject.optJSONArray("favoriteLessons");
                if (optJSONArray7 != null) {
                    for (int i9 = 0; i9 < optJSONArray7.length(); i9++) {
                        JSONObject jSONObject4 = optJSONArray7.optJSONObject(i9);
                        if (jSONObject4 == null) continue;
                        String optString2 = jSONObject4.optString("videoId", "");
                        if (!optString2.isEmpty()) {
                            FavoriteLesson favoriteLesson = new FavoriteLesson(optString2);
                            favoriteLesson.title = jSONObject4.optString("title", "");
                            favoriteLesson.channel = jSONObject4.optString("channel", "");
                            favoriteLesson.durationText = jSONObject4.optString("durationText", "");
                            favoriteLesson.viewsText = jSONObject4.optString("viewsText", "");
                            favoriteLesson.thumbUrl = jSONObject4.optString("thumbUrl", "");
                            favoriteLesson.lang = jSONObject4.optString("lang", "");
                            favoriteLesson.savedAt = jSONObject4.optLong("savedAt", favoriteLesson.savedAt);
                            this.favoriteLessons.add(favoriteLesson);
                        }
                    }
                }
                this.pinterestUrl = jSONObject.optString("pinterestUrl", "");
                JSONArray optJSONArray8 = jSONObject.optJSONArray("socialLinks");
                if (optJSONArray8 != null) {
                    for (int i10 = 0; i10 < optJSONArray8.length(); i10++) {
                        JSONObject jSONObject5 = optJSONArray8.optJSONObject(i10);
                        if (jSONObject5 == null) continue;
                        String trim2 = jSONObject5.optString("url", "").trim();
                        if (!trim2.isEmpty()) {
                            SocialLink socialLink = new SocialLink(jSONObject5.optString("id", UUID.randomUUID().toString()), jSONObject5.optString("name", "Rede social"), trim2);
                            socialLink.createdAt = jSONObject5.optLong("createdAt", socialLink.createdAt);
                            socialLink.lastUrl = jSONObject5.optString("lastUrl", "");
                            this.socialLinks.add(socialLink);
                        }
                    }
                }
                this.socialDenseGrid.clear();
                JSONObject optJSONObject9 = jSONObject.optJSONObject("socialDenseGrid");
                if (optJSONObject9 != null) {
                    Iterator<String> keys = optJSONObject9.keys();
                    while (keys.hasNext()) {
                        String next = keys.next();
                        int optInt = optJSONObject9.optInt(next, 2);
                        if (optInt > 2) {
                            this.socialDenseGrid.put(next, Integer.valueOf(optInt));
                        }
                    }
                }
                this.folderSortMode = OrderUtil.normalizeFolderSortMode(jSONObject.optInt("folderSortMode", 0));
                this.trashEnabled = jSONObject.optBoolean("trashEnabled", true);
                this.breakRemindersEnabled = jSONObject.optBoolean("breakRemindersEnabled", true);
                this.breakIntervalMinutes = Math.max(1, Math.min(480, jSONObject.optInt("breakIntervalMinutes", 25)));
                this.nextBreakReminderAt = jSONObject.optLong("nextBreakReminderAt", 0L);
                this.breakBoardId = jSONObject.optString("breakBoardId", "");
                this.breakBoardName = jSONObject.optString("breakBoardName", "");
                this.breakSessionStartedAt = jSONObject.optLong("breakSessionStartedAt", 0L);
                this.breakPauseEndsAt = jSONObject.optLong("breakPauseEndsAt", 0L);
                this.breakSuggestionIndex = jSONObject.optInt("breakSuggestionIndex", 0);
                this.breakSnoozeCount = Math.max(0, jSONObject.optInt("breakSnoozeCount", 0));
                this.mascotId = jSONObject.optString("mascotId", "xereka");
                this.mascotPackId = jSONObject.optString("mascotPackId", "");
                // legado ignorado com seguranca: qualquer valor
                // antigo e mantido no arquivo, sem uso na tela
                this.profileMascotId =
                        jSONObject.optString("profileMascotId", "");
                this.breakLastEntrySide = jSONObject.optInt("breakLastEntrySide", -1);
                JSONArray optJSONArray9 = jSONObject.optJSONArray("studyTime");
                if (optJSONArray9 != null) {
                    for (int i11 = 0; i11 < optJSONArray9.length(); i11++) {
                        JSONObject optJSONObject10 = optJSONArray9.optJSONObject(i11);
                        if (optJSONObject10 != null) {
                            long optLong = optJSONObject10.optLong("seconds", 0L);
                            if (optLong > 0) {
                                this.studyTime.add(new StudyUtil.Entry(optJSONObject10.optString("day", ""), optJSONObject10.optString("boardId", ""), optJSONObject10.optString("boardName", ""), optLong));
                            }
                        }
                    }
                }
                this.miniPlayerEnabled = jSONObject.optBoolean("miniPlayerEnabled", true);
                this.miniPlayerPosX = finiteFloat(jSONObject.optDouble("miniPlayerPosX", -1.0d), -1.0f, -1.0f, 1.0f);
                this.miniPlayerPosY = finiteFloat(jSONObject.optDouble("miniPlayerPosY", -1.0d), -1.0f, -1.0f, 1.0f);
                this.miniPlayerCollapsed = jSONObject.optBoolean("miniPlayerCollapsed", false);
                long currentTimeMillis = System.currentTimeMillis();
                JSONArray optJSONArray10 = jSONObject.optJSONArray("trashImages");
                if (optJSONArray10 != null) {
                    for (int i12 = 0; i12 < optJSONArray10.length(); i12++) {
                        JSONObject optJSONObject11 = optJSONArray10.optJSONObject(i12);
                        if (optJSONObject11 != null && (optJSONObject4 = optJSONObject11.optJSONObject("image")) != null && (imageFromJson = imageFromJson(optJSONObject4)) != null) {
                            TrashImage loadedTrash = new TrashImage(imageFromJson, optJSONObject11.optString("topicId", ""), optJSONObject11.optString("topicName", ""), optJSONObject11.optLong("deletedAt", currentTimeMillis));
                            loadedTrash.boardPlacements = optJSONObject11.optString("boardPlacements", "");
                            this.trashImages.add(loadedTrash);
                        }
                    }
                }
                JSONArray optJSONArray11 = jSONObject.optJSONArray("trashTopics");
                if (optJSONArray11 != null) {
                    for (int i13 = 0; i13 < optJSONArray11.length(); i13++) {
                        JSONObject optJSONObject12 = optJSONArray11.optJSONObject(i13);
                        if (optJSONObject12 != null && (optJSONObject3 = optJSONObject12.optJSONObject("topic")) != null) {
                                                        TrashTopic loadedTopic = new TrashTopic(topicFromJson(optJSONObject3), optJSONObject12.optLong("deletedAt", currentTimeMillis));
                            loadedTopic.boardPlacements = optJSONObject12.optString("boardPlacements", "");
                            this.trashTopics.add(loadedTopic);
                        }
                    }
                }
                JSONArray optJSONArray12 = jSONObject.optJSONArray("trashBoards");
                if (optJSONArray12 != null) {
                    for (int i14 = 0; i14 < optJSONArray12.length(); i14++) {
                        JSONObject optJSONObject13 = optJSONArray12.optJSONObject(i14);
                        if (optJSONObject13 != null && (optJSONObject2 = optJSONObject13.optJSONObject("board")) != null) {
                            this.trashBoards.add(new TrashBoard(boardFromJson(optJSONObject2), optJSONObject13.optLong("deletedAt", currentTimeMillis)));
                        }
                    }
                }
                JSONArray optJSONArray13 = jSONObject.optJSONArray("trashBooks");
                if (optJSONArray13 != null) {
                    for (int i15 = 0; i15 < optJSONArray13.length(); i15++) {
                        JSONObject optJSONObject14 = optJSONArray13.optJSONObject(i15);
                        if (optJSONObject14 != null && (optJSONObject = optJSONObject14.optJSONObject("book")) != null && (bookFromJson = bookFromJson(optJSONObject)) != null) {
                            this.trashBooks.add(new TrashBook(bookFromJson, optJSONObject14.optLong("deletedAt", currentTimeMillis)));
                        }
                    }
                }
                this.booksFolderUri = jSONObject.optString("booksFolderUri", "");
                this.booksFolderName = jSONObject.optString("booksFolderName", "");
                JSONArray optJSONArray14 = jSONObject.optJSONArray("excludedBookIds");
                if (optJSONArray14 != null) {
                    for (int i16 = 0; i16 < optJSONArray14.length(); i16++) {
                        String optString3 = optJSONArray14.optString(i16, "");
                        if (!optString3.isEmpty()) {
                            this.excludedBookIds.add(optString3);
                        }
                    }
                }
                dedupeLoaded();
                pruneBoards();
            } finally {
            }
        } catch (Exception unused) {
            // antes de declarar corrupção: o .tmp pode ser a cópia boa
            File tmp2 = new File(this.dataFile.getParentFile(), "data.json.tmp");
            if (tmp2.exists() && tmp2.length() > 2
                    && tmp2.length() <= 64L * 1024 * 1024) {
                try {
                    String txt = new String(java.nio.file.Files.readAllBytes(
                            tmp2.toPath()), StandardCharsets.UTF_8);
                    new JSONObject(txt); // valida
                    this.dataFile.renameTo(new File(this.dataFile.getParentFile(),
                            "data.json.corrompido-" + System.currentTimeMillis()));
                    if (!tmp2.renameTo(this.dataFile)) {
                        throw new java.io.IOException("tmp não assumiu");
                    }
                    this.dataRecoveredFromTmp = true;
                    load();
                    return;
                } catch (Exception ignoredTmp) { }
            }
            try {
                if (this.dataFile.exists()) {
                    this.dataFile.renameTo(new File(this.dataFile.getParentFile(),
                            "data.json.corrompido-" + System.currentTimeMillis()));
                }
            } catch (Exception ignored) { }
            // sinaliza p/ UI avisar e reseta TUDO do mesmo jeito:
            // abrir vazio em silêncio fingiria instalação nova
            this.dataCorruptedOnLoad = true;
            resetStateToDefaults();
        }
    }

    /** Estado final ANTES do save: livro externo excluído entra em
     *  excludedBookIds junto com a remoção, no mesmo saveNow — nunca
     *  gravado depois (crash entre os dois ressuscitaria o livro). */
    private void preparePermanentDeleteBook(Book book) {
        if ((book.fileName == null || book.fileName.isEmpty())
                && !this.excludedBookIds.contains(book.id)) {
            this.excludedBookIds.add(book.id);
        }
    }

    /** Só arquivos, e só depois do save confirmado. */
    private void deleteBookFiles(Book book) {
        if (book.fileName != null && !book.fileName.isEmpty()) {
            bookFile(book).delete();
        }
        bookThumbFile(book).delete();
    }

    private static Topic topicFromJson(JSONObject jSONObject) {
        Topic topic = new Topic(jSONObject.optString("id", UUID.randomUUID().toString()), jSONObject.optString("name", "Sem nome"));
        topic.createdAt = jSONObject.optLong("createdAt", topic.createdAt);
        topic.updatedAt = jSONObject.optLong("updatedAt", topic.createdAt);
        JSONArray optJSONArray = jSONObject.optJSONArray("images");
        if (optJSONArray != null) {
            for (int i = 0; i < optJSONArray.length(); i++) {
                ImageItem imageFromJson = imageFromJson(optJSONArray.optJSONObject(i));
                if (imageFromJson != null) {
                    topic.images.add(imageFromJson);
                }
            }
        }
        return topic;
    }

    private static JSONObject topicToJson(Topic topic) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", topic.id);
        jSONObject.put("name", topic.name);
        jSONObject.put("createdAt", topic.createdAt);
        jSONObject.put("updatedAt", topic.updatedAt);
        JSONArray jSONArray = new JSONArray();
        Iterator<ImageItem> it = topic.images.iterator();
        while (it.hasNext()) {
            jSONArray.put(imageToJson(it.next()));
        }
        jSONObject.put("images", jSONArray);
        return jSONObject;
    }

    public Board addBoard(String str) {
        Board board = new Board(UUID.randomUUID().toString(), str);
        this.boards.add(board);
        save();
        return board;
    }

    public Palette addPalette(String str, List<String> list) {
        Palette palette = new Palette(UUID.randomUUID().toString(), str);
        palette.colors.addAll(list);
        this.palettes.add(palette);
        save();
        return palette;
    }

    public void addStudySeconds(Board board, long j, long j2) {
        if (board == null) {
            return;
        }
        StudyUtil.addSeconds(this.studyTime, board.id, board.name, j, j2);
    }

    public Topic addTopic(String str) {
        Topic topic = new Topic(UUID.randomUUID().toString(), str);
        this.topics.add(topic);
        save();
        return topic;
    }

    public File bookFile(Book book) {
        return new File(this.booksDir, book.fileName);
    }

    public File bookThumbFile(Book book) {
        return new File(this.bookThumbsDir, FileUtil.safeThumbFileName(book.id));
    }

    public void clearStudyTime() {
        this.studyTime.clear();
        save();
    }

    public void deleteBook(Book book) {
        this.books.remove(book);
        preparePermanentDeleteBook(book); // excluded no mesmo save
        // remoção persistida ANTES de apagar o arquivo; save falhou = fica
        // (retry grava a remoção; crash antes disso devolve o livro)
        if (saveNow()) deleteBookFiles(book);
    }

    public void deleteImage(Topic topic, ImageItem imageItem) {
        if (topic != null) {
            topic.images.remove(imageItem);
            topic.touch();
        }
        pruneBoards();
        if (saveNow()) deleteImageFiles(imageItem);
    }

    public void deleteTopic(Topic topic) {
        this.topics.remove(topic);
        pruneBoards();
        if (!saveNow()) return; // arquivos ficam até persistir
        Iterator<ImageItem> it = topic.images.iterator();
        while (it.hasNext()) {
            deleteImageFiles(it.next());
        }
    }

    public void deleteTrashBoardPermanently(TrashBoard trashBoard) {
        this.trashBoards.remove(trashBoard);
        save();
    }

    public void deleteTrashBookPermanently(TrashBook trashBook) {
        this.trashBooks.remove(trashBook);
        preparePermanentDeleteBook(trashBook.book);
        if (saveNow()) deleteBookFiles(trashBook.book);
    }

    public void deleteTrashImagePermanently(TrashImage trashImage) {
        this.trashImages.remove(trashImage);
        pruneBoards();
        if (saveNow()) deleteImageFiles(trashImage.item);
    }

    public void deleteTrashTopicPermanently(TrashTopic trashTopic) {
        this.trashTopics.remove(trashTopic);
        pruneBoards();
        if (!saveNow()) return;
        Iterator<ImageItem> it = trashTopic.topic.images.iterator();
        while (it.hasNext()) {
            deleteImageFiles(it.next());
        }
    }

    public int emptyTrash() {
        int trashCount = trashCount();
        java.util.List<TrashImage> deadImages =
                new java.util.ArrayList<>(this.trashImages);
        java.util.List<TrashTopic> deadTopics =
                new java.util.ArrayList<>(this.trashTopics);
        java.util.List<TrashBook> deadBooks =
                new java.util.ArrayList<>(this.trashBooks);
        this.trashImages.clear();
        this.trashTopics.clear();
        this.trashBoards.clear();
        this.trashBooks.clear();
        for (TrashBook t : deadBooks) preparePermanentDeleteBook(t.book);
        pruneBoards();
        // só apaga arquivo com a remoção persistida; falhou, tudo fica
        // em disco e o retry do save conclui a parte dos dados
        if (trashCount > 0 && !saveNow()) return trashCount;
        for (TrashImage t : deadImages) deleteImageFiles(t.item);
        for (TrashTopic t : deadTopics) {
            for (ImageItem im : t.topic.images) deleteImageFiles(im);
        }
        for (TrashBook t : deadBooks) deleteBookFiles(t.book);
        return trashCount;
    }

    public boolean hasProfilePhoto() {
        File profilePhotoFile = profilePhotoFile();
        return profilePhotoFile.exists() && profilePhotoFile.length() > 0;
    }

    public File imageFile(ImageItem imageItem) {
        return new File(this.imagesDir, imageItem.fileName);
    }

    public Map<String, ImageItem> imageIndex() {
        HashMap hashMap = new HashMap();
        Iterator<Topic> it = this.topics.iterator();
        while (it.hasNext()) {
            for (ImageItem imageItem : it.next().images) {
                hashMap.put(imageItem.id, imageItem);
            }
        }
        return hashMap;
    }

    public boolean isBookInTrash(String str) {
        Iterator<TrashBook> it = this.trashBooks.iterator();
        while (it.hasNext()) {
            if (it.next().book.id.equals(str)) {
                return true;
            }
        }
        return false;
    }

    public boolean isFavoriteLesson(String str) {
        Iterator<FavoriteLesson> it = this.favoriteLessons.iterator();
        while (it.hasNext()) {
            if (it.next().videoId.equals(str)) {
                return true;
            }
        }
        return false;
    }

    public int moveImage(Topic topic, int i, int i2) {
        if (topic == null) {
            return -1;
        }
        return OrderUtil.move(topic.images, i, i2);
    }

    public int moveTopic(int i, int i2) {
        return OrderUtil.move(this.topics, i, i2);
    }

    public File newBookFile() {
        return new File(this.booksDir, UUID.randomUUID().toString() + ".pdf");
    }

    public File newImageFile(String str) {
        return new File(this.imagesDir, UUID.randomUUID().toString() + "." + FileUtil.safeExtension(str));
    }

    public File profilePhotoFile() {
        return new File(this.baseDir, "profile-photo.img");
    }

    public File profileCoverFile() {
        return new File(this.baseDir, "profile-cover.img");
    }

    public File themePhotoFile() {
        return new File(this.baseDir, "theme-photo.img");
    }

    public boolean hasThemePhoto() {
        File f = themePhotoFile();
        return f.exists() && f.length() > 0;
    }

    public boolean hasProfileCover() {
        File f = profileCoverFile();
        return f.exists() && f.length() > 0;
    }

    /** Snapshot das posições da imagem nas pranchetas: boardId|itemId|imageId|x|y|w|h por linha. */
    private String snapshotPlacements(java.util.Set<String> imageIds) {
        StringBuilder sb = new StringBuilder();
        for (Board board : this.boards) {
            for (BoardItem item : board.items) {
                if (imageIds.contains(item.imageId)) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(board.id).append('|').append(item.id).append('|').append(item.imageId)
                      .append('|').append(finiteFloat(item.x, 0f, -100000f, 100000f))
                      .append('|').append(finiteFloat(item.y, 0f, -100000f, 100000f))
                      .append('|').append(finiteFloat(item.w, 220f, 1f, 10000f))
                      .append('|').append(finiteFloat(item.h, 220f, 1f, 10000f));
                }
            }
        }
        return sb.toString();
    }

    private void restorePlacements(String placements) {
        if (placements == null || placements.isEmpty()) return;
        Map<String, ImageItem> index = imageIndex();
        for (String line : placements.split("\n")) {
            String[] f = line.split("\\|");
            if (f.length != 7 || !index.containsKey(f[2])) continue;
            for (Board board : this.boards) {
                if (!board.id.equals(f[0]) || board.findItem(f[1]) != null) continue;
                try {
                    board.items.add(new BoardItem(f[1], f[2],
                            finiteFloat(Float.parseFloat(f[3]), 0f, -100000f, 100000f),
                            finiteFloat(Float.parseFloat(f[4]), 0f, -100000f, 100000f),
                            finiteFloat(Float.parseFloat(f[5]), 220f, 1f, 10000f),
                            finiteFloat(Float.parseFloat(f[6]), 220f, 1f, 10000f)));
                } catch (Exception ignored) { }
            }
        }
    }

    public void pruneBoards() {
        Map<String, ImageItem> imageIndex = imageIndex();
        // imagem na lixeira ainda existe: restaurar a prancheta antes dela
        // não pode apagar as posições para sempre
        for (TrashImage ti : this.trashImages) {
            if (ti.item != null) imageIndex.put(ti.item.id, ti.item);
        }
        for (TrashTopic tt : this.trashTopics) {
            if (tt.topic != null) {
                for (ImageItem item : tt.topic.images) imageIndex.put(item.id, item);
            }
        }
        for (Board board : this.boards) {
            for (int size = board.items.size() - 1; size >= 0; size--) {
                if (!imageIndex.containsKey(board.items.get(size).imageId)) {
                    board.removeItem(board.items.get(size));
                }
            }
        }
    }

    public int purgeExpiredTrash() {
        return purgeExpiredTrash(System.currentTimeMillis());
    }

    public int purgeExpiredTrash(long j) {
        // coleta e remove em memória, persiste, e SÓ ENTÃO apaga os
        // arquivos: purge que apagava antes do save deixava referência
        // viva apontando p/ arquivo morto se o processo caísse no meio
        java.util.List<TrashImage> deadImages = new ArrayList<>();
        java.util.List<TrashTopic> deadTopics = new ArrayList<>();
        java.util.List<TrashBoard> deadBoards = new ArrayList<>();
        java.util.List<TrashBook> deadBooks = new ArrayList<>();
        for (TrashImage t : this.trashImages) {
            if (TrashUtil.isExpired(t.deletedAt, j)) deadImages.add(t);
        }
        for (TrashTopic t : this.trashTopics) {
            if (TrashUtil.isExpired(t.deletedAt, j)) deadTopics.add(t);
        }
        for (TrashBoard t : this.trashBoards) {
            if (TrashUtil.isExpired(t.deletedAt, j)) deadBoards.add(t);
        }
        for (TrashBook t : this.trashBooks) {
            if (TrashUtil.isExpired(t.deletedAt, j)) deadBooks.add(t);
        }
        int i = deadImages.size() + deadTopics.size()
                + deadBoards.size() + deadBooks.size();
        if (i == 0) return 0;
        this.trashImages.removeAll(deadImages);
        this.trashTopics.removeAll(deadTopics);
        this.trashBoards.removeAll(deadBoards);
        this.trashBooks.removeAll(deadBooks);
        for (TrashBook t : deadBooks) preparePermanentDeleteBook(t.book);
        pruneBoards();
        if (!saveNow()) {
            // não persistiu: desfaz em memória também, nada foi apagado
            this.trashImages.addAll(deadImages);
            this.trashTopics.addAll(deadTopics);
            this.trashBoards.addAll(deadBoards);
            this.trashBooks.addAll(deadBooks);
            return 0;
        }
        for (TrashImage t : deadImages) deleteImageFiles(t.item);
        for (TrashTopic t : deadTopics) {
            for (ImageItem im : t.topic.images) deleteImageFiles(im);
        }
        for (TrashBook t : deadBooks) deleteBookFiles(t.book);
        return i;
    }

    public void restoreTrashBoard(TrashBoard trashBoard) {
        this.trashBoards.remove(trashBoard);
        this.boards.add(trashBoard.board);
        pruneBoards();
        save();
    }

    public void restoreTrashBook(TrashBook trashBook) {
        this.trashBooks.remove(trashBook);
        this.excludedBookIds.remove(trashBook.book.id);
        Iterator<Book> it = this.books.iterator();
        boolean z = false;
        while (it.hasNext()) {
            if (it.next().id.equals(trashBook.book.id)) {
                z = true;
            }
        }
        if (!z) {
            this.books.add(trashBook.book);
        }
        save();
    }

    public Topic restoreTrashImage(TrashImage trashImage) {
        Topic topic;
        this.trashImages.remove(trashImage);
        Iterator<Topic> it = this.topics.iterator();
        while (true) {
            if (!it.hasNext()) {
                topic = null;
                break;
            }
            topic = it.next();
            if (topic.id.equals(trashImage.topicId)) {
                break;
            }
        }
        if (topic == null) {
            topic = new Topic(trashImage.topicId.isEmpty() ? UUID.randomUUID().toString() : trashImage.topicId, trashImage.topicName.isEmpty() ? "Restauradas" : trashImage.topicName);
            this.topics.add(topic);
        }
        Iterator<ImageItem> it2 = topic.images.iterator();
        boolean z = false;
        while (it2.hasNext()) {
            if (it2.next().id.equals(trashImage.item.id)) {
                z = true;
            }
        }
        if (!z) {
            topic.images.add(trashImage.item);
        }
        restorePlacements(trashImage.boardPlacements);
        topic.touch();
        save();
        return topic;
    }

    public void restoreTrashTopic(TrashTopic trashTopic) {
        Topic topic;
        this.trashTopics.remove(trashTopic);
        Iterator<Topic> it = this.topics.iterator();
        while (true) {
            if (it.hasNext()) {
                topic = it.next();
                if (topic.id.equals(trashTopic.topic.id)) {
                    break;
                }
            } else {
                topic = null;
                break;
            }
        }
        if (topic == null) {
            trashTopic.topic.touch();
            this.topics.add(trashTopic.topic);
        } else {
            HashSet hashSet = new HashSet();
            Iterator<ImageItem> it2 = topic.images.iterator();
            while (it2.hasNext()) {
                hashSet.add(it2.next().id);
            }
            for (ImageItem imageItem : trashTopic.topic.images) {
                if (hashSet.add(imageItem.id)) {
                    topic.images.add(imageItem);
                }
            }
            topic.touch();
        }
        restorePlacements(trashTopic.boardPlacements);
        save();
    }

    private final java.util.concurrent.ScheduledExecutorService saveExecutor =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "victorcria-save");
                t.setDaemon(true);
                return t;
            });
    private java.util.concurrent.ScheduledFuture<?> pendingSave;
    private volatile boolean dirty = false;

    boolean isDirty() { return dirty || pendingSave != null; }
    void markDirty() { dirty = true; }

    void shutdown() {
        try { saveExecutor.shutdownNow(); } catch (Exception ignored) { }
    }
    private java.util.concurrent.ScheduledFuture<?> pendingRetry;
    private volatile boolean frozenForRestore = false;

    /** Congela gravações da Store antiga durante a restauração de backup:
     *  cancela save pendente E retry de save que falhou, e bloqueia
     *  save/flush/saveNowLocked até descongelar — nenhum caminho grava
     *  por cima dos dados recém-restaurados. Só descongela em falha da
     *  restauração; sucesso sem restart permanece congelada. */
    public synchronized void freezeForRestore() {
        frozenForRestore = true;
        if (this.pendingSave != null) { this.pendingSave.cancel(false); this.pendingSave = null; }
        if (this.pendingRetry != null) { this.pendingRetry.cancel(false); this.pendingRetry = null; }
    }

    /** Só p/ restauração que FALHOU antes de substituir os dados. */
    public synchronized void unfreezeAfterRestore() {
        frozenForRestore = false;
        save(); // volta a persistir o estado atual
    }

    /** Agenda a gravação agrupando chamadas seguidas (350 ms): salvar
     *  não trava mais a tela serializando o banco inteiro a cada toque. */
    public synchronized void save() {
        if (frozenForRestore) return;
        dirty = true;
        if (this.pendingSave != null) this.pendingSave.cancel(false);
        this.pendingSave = this.saveExecutor.schedule(
                () -> { synchronized (Store.this) { saveNowLocked(); } },
                350, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** Grava já, se houver pendência. True = nada pendente ou gravou;
     *  false = congelada ou gravação falhou (export deve abortar). */
    public synchronized boolean flushSave() {
        if (frozenForRestore) return false;
        if (this.pendingSave != null) {
            this.pendingSave.cancel(false);
            this.pendingSave = null;
        }
        if (this.pendingRetry != null) {
            this.pendingRetry.cancel(false);
            this.pendingRetry = null;
        }
        // dirty sem pendingSave (falha anterior aguardando
        // retry): gravar agora, nunca dizer que gravou sem
        // gravar — o shutdown matava o retry e a ultima
        // alteracao se perdia
        if (dirty) return saveNowLocked();
        return true;
    }

    /** Grava agora, mesmo sem pendência. Retorna sucesso/erro —
     *  chamadores antigos que ignoram o retorno continuam compilando;
     *  export/backup devem abortar com false em vez de sair atrasado. */
    public synchronized boolean saveNow() {
        if (frozenForRestore) return false;
        if (this.pendingSave != null) { this.pendingSave.cancel(false); this.pendingSave = null; }
        return saveNowLocked();
    }

    private synchronized boolean saveNowLocked() {
        // trava dentro do caminho de gravação, não só nos chamadores:
        // tarefa já enfileirada esperando o lock quando o freeze chegou
        // (cancel(false) não a alcança) para aqui, sem gravar
        if (frozenForRestore) return false;
        for (int attempt = 0; attempt < 4; attempt++) {
            if (frozenForRestore) return false;
            try {
                saveNowLockedOnce();
                dirty = false;
                return true;
            } catch (java.util.ConcurrentModificationException cme) {
                // mutação concorrente durante a serialização: tenta de novo
                try { Thread.sleep(40L); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt(); return false;
                }
            } catch (Exception e) {
                android.util.Log.e("VictorCria", "save falhou", e);
                if (this.pendingRetry == null && !frozenForRestore) {
                    this.pendingRetry = this.saveExecutor.schedule(() -> {
                        synchronized (Store.this) {
                            Store.this.pendingRetry = null;
                            if (!Store.this.frozenForRestore) saveNowLocked();
                        }
                    }, 2000, java.util.concurrent.TimeUnit.MILLISECONDS);
                }
                return false;
            }
        }
        save(); // reagenda agrupado; nunca perde em silêncio
        return false;
    }

    private synchronized void saveNowLockedOnce() {
        try {
            JSONObject jSONObject = new JSONObject();
            JSONArray jSONArray = new JSONArray();
            Iterator<Topic> it = this.topics.iterator();
            while (it.hasNext()) {
                jSONArray.put(topicToJson(it.next()));
            }
            jSONObject.put("topics", jSONArray);
            JSONArray jSONArray2 = new JSONArray();
            Iterator<Board> it2 = this.boards.iterator();
            while (it2.hasNext()) {
                jSONArray2.put(boardToJson(it2.next()));
            }
            jSONObject.put("boards", jSONArray2);
            JSONArray jSONArray3 = new JSONArray();
            for (Palette palette : this.palettes) {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("id", palette.id);
                jSONObject2.put("name", palette.name);
                jSONObject2.put("createdAt", palette.createdAt);
                JSONArray jSONArray4 = new JSONArray();
                Iterator<String> it3 = palette.colors.iterator();
                while (it3.hasNext()) {
                    jSONArray4.put(it3.next());
                }
                jSONObject2.put("colors", jSONArray4);
                jSONArray3.put(jSONObject2);
            }
            jSONObject.put("palettes", jSONArray3);
            JSONArray jSONArray5 = new JSONArray();
            Iterator<Book> it4 = this.books.iterator();
            while (it4.hasNext()) {
                jSONArray5.put(bookToJson(it4.next()));
            }
            jSONObject.put("books", jSONArray5);
            Object obj = this.booksFolderUri;
            if (obj == null) {
                obj = "";
            }
            jSONObject.put("booksFolderUri", obj);
            Object obj2 = this.booksFolderName;
            if (obj2 == null) {
                obj2 = "";
            }
            jSONObject.put("booksFolderName", obj2);
            JSONObject jSONObject3 = new JSONObject();
            Object obj3 = this.profileName;
            if (obj3 == null) {
                obj3 = "";
            }
            jSONObject3.put("name", obj3);
            Object obj4 = this.profileFocus;
            if (obj4 == null) {
                obj4 = "";
            }
            jSONObject3.put("focus", obj4);
            JSONArray jSONArray6 = new JSONArray();
            for (StudyItem studyItem : this.studyItems) {
                JSONObject jSONObject4 = new JSONObject();
                jSONObject4.put("id", studyItem.id);
                jSONObject4.put("title", studyItem.title);
                jSONObject4.put("priority", studyItem.priority);
                jSONObject4.put("createdAt", studyItem.createdAt);
                jSONArray6.put(jSONObject4);
            }
            jSONObject3.put("studyItems", jSONArray6);
            jSONObject.put("profile", jSONObject3);
            JSONArray jSONArray7 = new JSONArray();
            for (FavoriteLesson favoriteLesson : this.favoriteLessons) {
                JSONObject jSONObject5 = new JSONObject();
                jSONObject5.put("videoId", favoriteLesson.videoId);
                jSONObject5.put("title", favoriteLesson.title == null ? "" : favoriteLesson.title);
                jSONObject5.put("channel", favoriteLesson.channel == null ? "" : favoriteLesson.channel);
                jSONObject5.put("durationText", favoriteLesson.durationText == null ? "" : favoriteLesson.durationText);
                jSONObject5.put("viewsText", favoriteLesson.viewsText == null ? "" : favoriteLesson.viewsText);
                jSONObject5.put("thumbUrl", favoriteLesson.thumbUrl == null ? "" : favoriteLesson.thumbUrl);
                jSONObject5.put("lang", favoriteLesson.lang == null ? "" : favoriteLesson.lang);
                jSONObject5.put("savedAt", favoriteLesson.savedAt);
                jSONArray7.put(jSONObject5);
            }
            jSONObject.put("favoriteLessons", jSONArray7);
            Object obj5 = this.pinterestUrl;
            if (obj5 == null) {
                obj5 = "";
            }
            jSONObject.put("pinterestUrl", obj5);
            JSONArray jSONArray8 = new JSONArray();
            for (SocialLink socialLink : this.socialLinks) {
                JSONObject jSONObject6 = new JSONObject();
                jSONObject6.put("id", socialLink.id);
                jSONObject6.put("name", socialLink.name == null ? "" : socialLink.name);
                jSONObject6.put("url", socialLink.url == null ? "" : socialLink.url);
                jSONObject6.put("lastUrl", socialLink.lastUrl == null ? "" : socialLink.lastUrl);
                jSONObject6.put("createdAt", socialLink.createdAt);
                jSONArray8.put(jSONObject6);
            }
            jSONObject.put("socialLinks", jSONArray8);
            JSONObject jSONObject7 = new JSONObject();
            for (Map.Entry<String, Integer> entry : this.socialDenseGrid.entrySet()) {
                jSONObject7.put(entry.getKey(), entry.getValue() == null ? 2 : entry.getValue().intValue());
            }
            jSONObject.put("socialDenseGrid", jSONObject7);
            jSONObject.put("folderSortMode", this.folderSortMode);
            jSONObject.put("miniPlayerEnabled", this.miniPlayerEnabled);
            jSONObject.put("miniPlayerPosX", finiteFloat(this.miniPlayerPosX, -1f, -1f, 1f));
            jSONObject.put("miniPlayerPosY", finiteFloat(this.miniPlayerPosY, -1f, -1f, 1f));
            jSONObject.put("miniPlayerCollapsed", this.miniPlayerCollapsed);
            jSONObject.put("breakRemindersEnabled", this.breakRemindersEnabled);
            jSONObject.put("breakIntervalMinutes", this.breakIntervalMinutes);
            jSONObject.put("nextBreakReminderAt", this.nextBreakReminderAt);
            Object obj6 = this.breakBoardId;
            if (obj6 == null) {
                obj6 = "";
            }
            jSONObject.put("breakBoardId", obj6);
            Object obj7 = this.breakBoardName;
            if (obj7 == null) {
                obj7 = "";
            }
            jSONObject.put("breakBoardName", obj7);
            jSONObject.put("breakSessionStartedAt", this.breakSessionStartedAt);
            jSONObject.put("breakPauseEndsAt", this.breakPauseEndsAt);
            jSONObject.put("breakSuggestionIndex", this.breakSuggestionIndex);
            jSONObject.put("breakSnoozeCount", this.breakSnoozeCount);
            jSONObject.put("mascotId", this.mascotId);
            jSONObject.put("mascotPackId", this.mascotPackId);
            jSONObject.put("profileMascotId",
                    this.profileMascotId == null ? "" : this.profileMascotId);
            jSONObject.put("breakLastEntrySide", this.breakLastEntrySide);
            JSONArray jSONArray9 = new JSONArray();
            for (StudyUtil.Entry entry2 : this.studyTime) {
                JSONObject jSONObject8 = new JSONObject();
                jSONObject8.put("day", entry2.day == null ? "" : entry2.day);
                jSONObject8.put("boardId", entry2.boardId == null ? "" : entry2.boardId);
                jSONObject8.put("boardName", entry2.boardName == null ? "" : entry2.boardName);
                jSONObject8.put("seconds", entry2.seconds);
                jSONArray9.put(jSONObject8);
            }
            jSONObject.put("studyTime", jSONArray9);
            jSONObject.put("trashEnabled", this.trashEnabled);
            JSONArray jSONArray10 = new JSONArray();
            for (TrashImage trashImage : this.trashImages) {
                JSONObject jSONObject9 = new JSONObject();
                jSONObject9.put("deletedAt", trashImage.deletedAt);
                jSONObject9.put("topicId", trashImage.topicId);
                jSONObject9.put("topicName", trashImage.topicName);
                jSONObject9.put("image", imageToJson(trashImage.item));
                jSONObject9.put("boardPlacements", trashImage.boardPlacements == null ? "" : trashImage.boardPlacements);
                jSONArray10.put(jSONObject9);
            }
            jSONObject.put("trashImages", jSONArray10);
            JSONArray jSONArray11 = new JSONArray();
            for (TrashTopic trashTopic : this.trashTopics) {
                JSONObject jSONObject10 = new JSONObject();
                jSONObject10.put("deletedAt", trashTopic.deletedAt);
                jSONObject10.put("topic", topicToJson(trashTopic.topic));
                jSONObject10.put("boardPlacements", trashTopic.boardPlacements == null ? "" : trashTopic.boardPlacements);
                jSONArray11.put(jSONObject10);
            }
            jSONObject.put("trashTopics", jSONArray11);
            JSONArray jSONArray12 = new JSONArray();
            for (TrashBoard trashBoard : this.trashBoards) {
                JSONObject jSONObject11 = new JSONObject();
                jSONObject11.put("deletedAt", trashBoard.deletedAt);
                jSONObject11.put("board", boardToJson(trashBoard.board));
                jSONArray12.put(jSONObject11);
            }
            jSONObject.put("trashBoards", jSONArray12);
            JSONArray jSONArray13 = new JSONArray();
            for (TrashBook trashBook : this.trashBooks) {
                JSONObject jSONObject12 = new JSONObject();
                jSONObject12.put("deletedAt", trashBook.deletedAt);
                jSONObject12.put("book", bookToJson(trashBook.book));
                jSONArray13.put(jSONObject12);
            }
            jSONObject.put("trashBooks", jSONArray13);
            JSONArray jSONArray14 = new JSONArray();
            Iterator<String> it5 = this.excludedBookIds.iterator();
            while (it5.hasNext()) {
                jSONArray14.put(it5.next());
            }
            jSONObject.put("excludedBookIds", jSONArray14);
            File file = new File(this.dataFile.getParentFile(), "data.json.tmp");
            String jSONObject13 = jSONObject.toString();
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(jSONObject13.getBytes(StandardCharsets.UTF_8));
                fileOutputStream.getFD().sync();
                fileOutputStream.close();
                if (!file.renameTo(this.dataFile)) {
                    // nunca truncar o destino: guarda o velho, troca, apaga
                    File bak = new File(this.dataFile.getParentFile(), "data.json.bak");
                    bak.delete();
                    boolean movedOld = this.dataFile.renameTo(bak);
                    if (file.renameTo(this.dataFile)) {
                        bak.delete();
                    } else if (movedOld) {
                        bak.renameTo(this.dataFile);
                        throw new java.io.IOException("rename data.json falhou");
                    } else {
                        throw new java.io.IOException("rename data.json falhou");
                    }
                }
                FileUtil.syncDir(this.dataFile.getParentFile());
            } finally {
                try { fileOutputStream.close(); }
                catch (Exception ignored) { }
            }
        } catch (java.util.ConcurrentModificationException cme) {
            throw cme;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Set<String> sourceKeysFor(Topic topic) {
        HashSet hashSet = new HashSet();
        if (topic != null) {
            Iterator<ImageItem> it = topic.images.iterator();
            while (it.hasNext()) {
                addSourceKey(hashSet, it.next());
            }
        }
        Iterator<TrashImage> it2 = this.trashImages.iterator();
        while (it2.hasNext()) {
            addSourceKey(hashSet, it2.next().item);
        }
        Iterator<TrashTopic> it3 = this.trashTopics.iterator();
        while (it3.hasNext()) {
            Iterator<ImageItem> it4 = it3.next().topic.images.iterator();
            while (it4.hasNext()) {
                addSourceKey(hashSet, it4.next());
            }
        }
        return hashSet;
    }

    public File thumbFile(ImageItem imageItem) {
        return new File(this.thumbsDir, FileUtil.safeThumbFileName(imageItem.id));
    }

    public boolean toggleFavoriteLesson(FavoriteLesson favoriteLesson) {
        for (int i = 0; i < this.favoriteLessons.size(); i++) {
            if (this.favoriteLessons.get(i).videoId.equals(favoriteLesson.videoId)) {
                this.favoriteLessons.remove(i);
                save();
                return false;
            }
        }
        this.favoriteLessons.add(0, favoriteLesson);
        save();
        return true;
    }

    public void trashBoard(Board board) {
        this.boards.remove(board);
        this.trashBoards.add(0, new TrashBoard(board, System.currentTimeMillis()));
        save();
    }

    public void trashBook(Book book) {
        this.books.remove(book);
        this.trashBooks.add(0, new TrashBook(book, System.currentTimeMillis()));
        save();
    }

    public int trashCount() {
        return this.trashImages.size() + this.trashTopics.size() + this.trashBoards.size() + this.trashBooks.size();
    }

    public void trashImage(Topic topic, ImageItem imageItem) {
        if (topic != null) {
            topic.images.remove(imageItem);
            topic.touch();
        }
        TrashImage trashed = new TrashImage(imageItem, topic == null ? "" : topic.id, topic == null ? "" : topic.name, System.currentTimeMillis());
        trashed.boardPlacements = snapshotPlacements(new HashSet<>(java.util.Collections.singleton(imageItem.id)));
        this.trashImages.add(0, trashed);
        pruneBoards();
        save();
    }

    public void trashTopic(Topic topic) {
        this.topics.remove(topic);
        TrashTopic trashed = new TrashTopic(topic, System.currentTimeMillis());
        HashSet<String> ids = new HashSet<>();
        for (ImageItem img : topic.images) ids.add(img.id);
        trashed.boardPlacements = snapshotPlacements(ids);
        this.trashTopics.add(0, trashed);
        pruneBoards();
        save();
    }
}
