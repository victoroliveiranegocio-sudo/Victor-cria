package com.victor.victorcria;

import android.animation.AnimatorSet;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.media.ExifInterface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import com.victor.victorcria.BoardView;
import com.victor.victorcria.ColorWheelView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.Store;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;

public class MainActivity extends Activity {
    static final int REQ_PICK_BOOKS = 1003;
    static final int REQ_PICK_BOOK_FOLDER = 1004;
    static final int REQ_PICK_COLOR_IMAGE = 1002;
    static final int REQ_PICK_IMAGES = 1001;
    static final int REQ_PICK_IMAGES_FILES = 1007;
    static final int REQ_PICK_IMPORT_FOLDER = 1006;
    private static final int REQ_PICK_PROFILE_PHOTO = 1005;
    private static final int REQ_POST_NOTIFICATIONS = 1009;
    static final int REQ_WEB_FILE_CHOOSER = 1008;
    static final int REQ_EXPORT_BACKUP = 1010;
    static final int REQ_IMPORT_BACKUP = 1011;
    private static final int REQ_EXPORT_BACKUP_LEVE = 1012;
    static final int REQ_PHOTO_MATERIAL = 1013;
    static final int REQ_BOARD_PHONE = 1014;
    private static final int REQ_PICK_COVER = 1015;
    static final int REQ_PICK_THEME_PHOTO = 1016;
    static final int REQ_INSTALL_THEME = 1017;
    static final int REQ_INSTALL_ICONS = 1018;
    static final int REQ_INSTALL_MASCOT = 1019;
    static final int REQ_PICK_MASCOT_GIF = 1020;
    static final int REQ_INSTALL_ICON_FOLDER = 1021;
    static final int REQ_INSTALL_AI_BG = 1022;
    static final int REQ_PICK_AI_REF = 1023;
    static final int TAB_BOARD = 2;
    static final int TAB_BOOKS = 3;
    static final int TAB_COLORS = 5;
    static final int TAB_FOLDERS = 1;
    static final int TAB_IMAGES = 0;
    static final int THUMB_SIZE = 512;
    Store.Board activeStudyBoard;
    Button boardConnectButton;
    Button boardNotesButton;
    Button boardRemoveButton;
    BoardView boardView;
    FrameLayout contentFrame;
    private int transitionSeq = 0;
    // retrato da tela anterior p/ crossfade sincronizado da troca
    // de aba: some no mesmo relógio em que a nova assenta
    private ImageView transitionSnapshot;
    private Bitmap transitionSnapshotBitmap;
    private boolean lastRenderHeavy = false;
    private String lastTransitionKey = null;
    private boolean transitionAnimating = false;
    private int lastNavDepth = 0;
    private int lastColorsTopic = 0;
    FrameLayout mainMenuOverlay;
    // um único voltar por aperto (tecla + callback + onBackPressed
    // podem disparar juntos no mesmo aperto; ver BackGuard)
    final BackGuard backGuard = new BackGuard();
    AlertDialog exitDialog;
    LinearLayout mainMenuDrawer;
    View mainMenuScrim;
    Bitmap mainMenuBlurBitmap;
    boolean mainMenuClosing = false;
    // pilha de camadas do menu (submenu -> menu -> escolha) e
    // pilha de telas do app inteiro: todo retrocesso desce um
    // nível e retorna ao acesso anterior, nunca pula ao conteúdo
    final java.util.List<MainMenuViews.MenuFrame> menuFrames =
            new java.util.ArrayList<>();
    final MenuNavigation menuLevels = new MenuNavigation();
    final NavStack navStack = new NavStack();
    NavStack.Entry lastNavEntry = null;
    boolean suppressNavPush = false;
    // ação do menu que abre diálogo/seletor: o menu fica embaixo
    // como acesso anterior; voltar do diálogo revela o menu
    String menuStayNavKey = null;
    int menuStayDialogs = 0;
    // geração do fechamento STAY: postDelayed de 180ms de um
    // diálogo não fecha o menu de outro aberto depois
    int menuStayGeneration = 0;
    // busca aberta por ação do submenu: focar + teclado ao montar
    boolean focusSearchPending = false;
    boolean splashShowing = false;
    boolean splashShownOnce = false;
    // nova tela inicial: painel de abas aberto sobre o hero e
    // a acao de voltar um nivel dele (fecha o painel)
    boolean startPanelOpen = false;
    Runnable startBackAction = null;
    // modo da tela inicial sustentada (StartScreenPolicy):
    // abertura, camada sobre o submenu ou base da navegacao
    int startScreenMode = StartScreenPolicy.MODE_OPEN;
    boolean homeMenuShownOnOpen = false;
    Runnable afterSplash = null;
    // VICTOR 001 no hero: primeiro toque/deslize mostra a
    // previa da aba no espaco da capa; segundo toque no
    // mesmo icone entra nela expandindo a previa
    int wavePreviewTab = -1;
    // aba de onde voltou a tela inicial: a previa dela
    // nasce expandida e encolhe (reverso da expansao)
    int waveReverseTab = -1;
    java.util.function.Consumer<Integer> wavePreviewAction = null;
    java.util.function.Consumer<Integer> waveEnterTab = null;
    // abertura rastreável ao app atual: menu em tela cheia já
    // montado (assentado, sem animação de entrada) atrás da splash
    // opaca; o fundo desfocado captura esse menu vigente
    FrameLayout splashView;
    ImageView splashBackdropView;
    View splashVeil;
    boolean menuSettledOnce = false;
    // aviso interno de atualizacao tambem com o app em uso:
    // checagem periodica em primeiro plano (pop-up sem navegador)
    private final Runnable updateTicker = new Runnable() {
        @Override public void run() {
            if (appForeground && !splashShowing) {
                UpdateUtil.checkForUpdate(MainActivity.this, false);
            }
            mainHandler.postDelayed(this, UpdateCheckPolicy.AUTO_INTERVAL_MS);
        }
    };

    void startUpdateTicker() {
        mainHandler.removeCallbacks(updateTicker);
        mainHandler.postDelayed(updateTicker, UpdateCheckPolicy.AUTO_INTERVAL_MS);
    }
    volatile boolean restoringBackup = false;
    boolean socialPopupClosing = false;
    int socialRestoreGen = 0;
    /** Geração do congelamento de rolagem da página atrás da
     *  janela do site / grade de download (SocialScrollGuard). */
    int socialScrollGuardGen = 0;
    int popupScrollGuardGen = 0;
    Store.Board currentBoard;
    ScrollView currentScrollView;
    Store.Topic currentTopic;
    BaseAdapter denseGridAdapter;
    AlertDialog denseGridDialog;
    TextView denseGridHeader;
    GridView denseGridView;
    TextView denseIndicator;
    Runnable denseIndicatorHide;
    Button denseLoadMoreButton;
    BaseAdapter folderAdapter;
    BaseAdapter folderDetailAdapter;
    TextView folderEmpty;
    BaseAdapter imageAdapter;
    TextView imageEmpty;
    Store.Topic importFolderTarget;
    Store.Topic importTarget;
    ImageView mascotCardImage;
    LinearLayout mascotContent;
    AnimatorSet mascotIdleAnimator;
    FrameLayout mascotView;
    MediaController mediaController;
    MediaSessionManager mediaSessionManager;
    TextView miniPlayerArtist;
    ImageView miniPlayerCover;
    LinearLayout miniPlayerExpanded;
    Button miniPlayerNext;
    TextView miniPlayerPill;
    Button miniPlayerPlayPause;
    Button miniPlayerPrev;
    SeekBar miniPlayerSeek;
    TextView miniPlayerTime;
    TextView miniPlayerTitle;
    FrameLayout miniPlayerView;
    boolean miniPlayerHiding = false;
    FrameLayout root;
    TextView selectionCounterView;
    Button sendToBoardButton;
    Button socialDenseButton;
    View socialPopupOverlay;
    TextView socialPopupTitle;
    WebView socialPopupWebView;
    TextView socialWebDomain;
    Store.SocialLink socialWebLink;
    ProgressBar socialWebProgress;
    TextView socialWebTitle;
    WebView socialWebView;
    // Cada site/banco salvo tem a SUA aba (WebView, histórico, página e
    // rolagem próprios), como nos navegadores: abrir outro site não
    // sobrescreve nem perde o caminho do anterior. socialWebView aponta
    // sempre para a aba ativa; as demais ficam guardadas aqui.
    final java.util.Map<String, SocialTab> socialTabs =
            new java.util.LinkedHashMap<>();
    SocialTab activeSocialTab;
    Store store;
    // Núcleo do visualizador (estado viewer* mora no controlador)
    final ViewerController viewerController = new ViewerController(this);
    // Núcleo de aulas (estado lesson* mora no controlador)
    final LessonsController lessonsController = new LessonsController(this);
    // Núcleo de livros/leitor (estado reader* mora no controlador)
    final ReaderController readerController = new ReaderController(this);
    final ColorsController colorsController = new ColorsController(this);
    final TabsController tabsController = new TabsController(this);
    final ThumbLoader thumbLoader = new ThumbLoader(this);

    void showLessonsTab() { lessonsController.showLessonsTab(); }
    void showBooksTab() { readerController.showBooksTab(); }
    void showBookReader() { readerController.showBookReader(); }
    void closeReader() { readerController.closeReader(); }
    void closeReaderSession() { readerController.closeReaderSession(); }
    void importBooks(List<Uri> list) { readerController.importBooks(list); }
    void onBookFolderPicked(Uri uri) { readerController.onBookFolderPicked(uri); }
    public int bookColumns() { return readerController.bookColumns(); }
    boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag) {
        return thumbLoader.beginThumbLoad(key, imageView, expectedTag);
    }

    boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag,
            Runnable retry, Runnable onDelivered) {
        return thumbLoader.beginThumbLoad(key, imageView, expectedTag,
                retry, onDelivered);
    }

    boolean beginWarmThumbLoad(String key) {
        return thumbLoader.beginWarmLoad(key);
    }

    void finishThumbLoad(String key) {
        thumbLoader.finishThumbLoad(key);
    }

    public void loadThumbInto(final ImageView imageView, final Store.ImageItem imageItem) {
        thumbLoader.loadThumbInto(imageView, imageItem);
    }

    public void loadWebThumbInto(ImageView imageView, NetUtil.WebImage webImage, int i) {
        thumbLoader.loadWebThumbInto(imageView, webImage, i);
    }

    void loadWebThumbIntoTarget(final ImageView imageView, NetUtil.WebImage webImage, final int i) {
        thumbLoader.loadWebThumbIntoTarget(imageView, webImage, i);
    }

    public void loadBookThumbInto(ImageView imageView, TextView textView, Store.Book book) {
        readerController.loadBookThumbInto(imageView, textView, book);
    }
    void renderReaderPage() { readerController.renderReaderPage(); }
    void updateReaderChrome() { readerController.updateReaderChrome(); }
    void releaseTreePermission(Uri uri) { readerController.releaseTreePermission(uri); }
    ValueCallback<Uri[]> webFileCallback;
    static final int TAB_LESSONS = 4;
    static final int TAB_PROFILE = 6;
    static final int TAB_HELP = 8;
    private static final int TAB_PERSPECTIVE = 99; // Perspectiva pausada (2026-12-14): código guardado, fora do menu
    private static final int TAB_INSPIRATION = 7;
    static final int TAB_HISTORY = 9;
    static final int TAB_BACKUP = 10;
    static final int TAB_THEME_STORE = 11; // Loja de temas: aba própria do menu
    static final String[] PRIORITY_LABELS = {"Alta", "Média", "Baixa"};
    static final int[] PRIORITY_COLORS = {-1754827, -19712, -12345273};
    static final int[] PRIORITY_TEXT_COLORS = {-1, -16777216, -1};
    static final String[] HARMONY_NAMES = {"Complementar", "Análoga", "Triádica", "Tetrádica", "Comp. dividida", "Monocromática"};
    boolean mediaMonitoring = false;
    private boolean miniPlayerHasAccess = false;
    private boolean miniPlayerAccessKnown = false;
    boolean miniPlayerFallback = false;
    String miniPlayerDismissedKey = "";
    String miniPlayerTrackKey = "";
    boolean miniPlayerSeeking = false;
    boolean mascotShowing = false;
    boolean mascotPauseDoneMode = false;
    int currentMascotSide = 0;
    boolean mascotExiting = false;
    boolean appForeground = false;
    final Set<String> breakPromptedBoardIds = new HashSet();
    long lastStudyTickElapsed = 0;
    long studyRemainderMs = 0;
    long lastStudySaveElapsed = 0;
    boolean studyUnsaved = false;
    boolean miniPlayerPlaying = false;
    final java.util.Set<String> thumbLoading = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    int studyStatsPeriod = 1;
    private final Runnable studyTicker = new Runnable() { // from class: com.victor.victorcria.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.accumulateStudyTime();
            MainActivity.this.checkBreakDue();
            MainActivity.this.mainHandler.postDelayed(this, 15000L);
        }
    };
    final Handler mainHandler = new Handler(Looper.getMainLooper());
    final Runnable miniPlayerTicker = new Runnable() { // from class: com.victor.victorcria.MainActivity.2
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.refreshMiniPlayer();
            // 1s só com música tocando (barra de progresso); parado/sem música,
            // os callbacks de sessão avisam e o tick espaça para economizar
            MainActivity.this.mainHandler.postDelayed(this, MainActivity.this.miniPlayerPlaying ? 1000L : 12000L);
        }
    };
    final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener = new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override // android.media.session.MediaSessionManager.OnActiveSessionsChangedListener
        public final void onActiveSessionsChanged(List list) {
            MainActivity.this.m111lambda$new$0$comvictorvictorcriaMainActivity(list);
        }
    };
    final MediaController.Callback mediaCallback = new MediaController.Callback() { // from class: com.victor.victorcria.MainActivity.3
        @Override // android.media.session.MediaController.Callback
        public void onMetadataChanged(MediaMetadata mediaMetadata) {
            MainActivity.this.refreshMiniPlayer();
        }

        @Override // android.media.session.MediaController.Callback
        public void onPlaybackStateChanged(PlaybackState playbackState) {
            MainActivity.this.refreshMiniPlayer();
        }

        @Override // android.media.session.MediaController.Callback
        public void onSessionDestroyed() {
            MainActivity.this.refreshMiniPlayer();
        }
    };
    float pendingReaderZoom = 1.0f;
    String boardSelectedItemId = null;
    boolean boardConnectModeSaved = false;
    private int savedScrollY = 0;
    int tab = TAB_PROFILE; // abre por padrão na aba Perfil
    boolean boardOpen = false;
    String query = "";
    int sortMode = 0;
    boolean boardFullscreen = false;
    // prancheta em paisagem (botão do canto superior esquerdo):
    // trava só com a prancheta aberta; sair libera a orientação
    boolean boardLandscape = false;
    boolean boardOrientationLocked = false;
    private int boardOrientationApplied = BoardOrientation.MODE_AUTO;
    boolean appFullscreen = false;
    // Tabela numerada (Paletas do usuário): fonte, camadas e ajustes
    private int profileScrollY = 0;
    private boolean lastWasProfileScreen = false;
    int socialReturnTab = -1;
    Object socialReturnTopic;
    boolean socialReturnBoardOpen = false;
    final java.util.Map<String, Integer> socialScrollByUrl = new java.util.HashMap<>();
    boolean socialMainLoading = false;
    boolean denseGridWanted = false;
    GridView currentGridView;
    private int pendingGridPos = -1;
    private int pendingGridTop = 0;
    // Posição de rolagem memorizada por grade/contexto (Livros, Pastas,
    // Imagens e pasta aberta): voltar do leitor/visualizador retorna
    // de onde o usuário parou, sem recomeçar do início.
    private final java.util.Map<String, int[]> gridScrollByKey = new java.util.LinkedHashMap<>();
    private final java.util.Map<String, Integer> scrollByKey = new java.util.LinkedHashMap<>();
    private boolean gridRestorePending = false;
    // Âncora por ITEM clicado (id da pasta/imagem/livro), por
    // contexto: ao voltar, a grade rola até o item de onde o
    // usuário saiu, resolvendo o índice DEPOIS do refresh/layout.
    // Posição em pixels/índice sozinha falhava no aparelho: o
    // agendamento único (setSelectionFromTop/pre-draw) acontecia
    // antes de dados/altura assentarem e era descartado.
    private final java.util.Map<String, String> gridAnchorByKey =
            new java.util.LinkedHashMap<>();
    // índice da âncora no clique: se a lista mudar, o retorno
    // exato desloca junto (deslocamento em pixels não muda)
    private final java.util.Map<String, Integer> gridAnchorIndexByKey =
            new java.util.LinkedHashMap<>();
    // Telas vivas retidas (Pastas, Imagens, pasta aberta, Livros,
    // Perfil, Aulas, Cores): abrir pasta/imagem/livro ou trocar de
    // aba NÃO destrói a tela anterior; voltar revela a mesma vista
    // com rolagem/estado intactos. É a correção de raiz do retorno
    // bagunçado: render() reconstruindo tudo a cada troca perdia
    // estado e exigia restauração frágil. Teto LRU limita a
    // memória: abas fixas são protegidas, pastas abertas antigas
    // são despejadas primeiro; pressão de memória solta tudo que
    // não está na tela (dropRetainedScreens).
    private final java.util.Map<String, RetainedScreen> retainedScreens =
            new java.util.LinkedHashMap<>();
    private String currentRetainedKey = null;
    private static final int RETAINED_MAX = 10;
    // rolagem de ScrollView agendada e ainda não aplicada (pre-draw):
    // um render nesse meio-tempo não pode gravar o topo provisório
    private int scrollRestorePendingY = -1;
    private boolean pendingTransition = false;
    private int pendingTransitionDirection = 0;
    private boolean pendingTransitionHeavy = false;
    private boolean pendingTransitionSoft = false;
    String currentGridKey = null;
    boolean suppressGridRestore = false;
    android.graphics.Bitmap coverCache;
    long coverCacheStamp = -1L;
    // Tema por foto: foto do usuário como fundo do app, nítida ou
    // desfocada (barra de borrão 0-100), cores derivadas da foto.
    boolean themePhotoActive = false;
    boolean pickBackgroundOnly = false; // galeria p/ fundo (sem derivar cores do tema)
    int themePhotoBlur = 35;
    ImageView themePhotoView;
    android.graphics.Bitmap themePhotoBase;
    android.graphics.Bitmap themePhotoDisplay;
    long themePhotoStamp = -1L;
    int themePhotoBlurApplied = -1;
    boolean themePhotoLoadFailed = false;
    int themePhotoLoadGen = 0;
    final java.util.Set<String> openMenus = new java.util.HashSet<>();

    // Linguagem única de movimento: curvas e poses vêm de
    // Motion/MotionCurves (1x), iguais em ida e retorno
    private int navigationDepth() {
        int depth = 0;
        if (this.currentTopic != null || this.boardOpen) depth = Math.max(depth, 1);
        if (this.tab == TAB_COLORS && this.colorsController.colorsTopic > 0) depth = Math.max(depth, 1);
        if (this.trashOpen) depth = Math.max(depth, 2);
        if (this.viewerController.open || this.readerController.readerOpen || this.socialWebOpen) depth = 3;
        return depth;
    }

    private int menuPosition(int tabIndex) {
        java.util.List<Integer> order = menuOrder();
        int pos = order.indexOf(tabIndex);
        return pos >= 0 ? pos : tabIndex;
    }

    public void refreshMiniPlayer() { MiniPlayerController.refresh(this); }
    public void positionMiniPlayer() { MiniPlayerController.position(this); }
    public void setMiniPlayerCollapsed(boolean z) { MiniPlayerController.setCollapsed(this, z); }

    private void resetContentTransform() {
        this.contentFrame.setAlpha(1.0f);
        this.contentFrame.setTranslationX(0.0f);
        this.contentFrame.setTranslationY(0.0f);
        this.contentFrame.setScaleX(1.0f);
        this.contentFrame.setScaleY(1.0f);
        this.contentFrame.setRotationY(0.0f);
    }

    /** Conteúdo recua na pose da transição escolhida enquanto o
     *  menu entra e volta assentando enquanto ele sai: aba→menu
     *  e menu→aba são um movimento só, no mesmo relógio 1x
     *  da camada do menu. Site/PDF/visualizador nunca recebem
     *  transform (página congelada onde parou) — neles quem
     *  anima é a camada do menu e, na troca de tela, o retrato
     *  da tela anterior. Se a troca de aba já está animando o
     *  conteúdo, não cancela nem desencontra dela. */
    void animateContentForMenu(boolean entering, long durationMs) {
        if (this.contentFrame == null || this.transitionAnimating) return;
        boolean heavy = this.socialWebOpen
                || this.readerController.readerOpen
                || this.viewerController.open;
        if (heavy || !TransitionAnim.enabled(this)) {
            this.contentFrame.animate().cancel();
            resetContentTransform();
            return;
        }
        if (entering) {
            TransitionAnim.applyExit(this, this.contentFrame, 1, false, null);
            // recuo é parcial: não some, só assenta atrás do menu
            this.contentFrame.animate().alpha(0.94f);
        } else {
            TransitionAnim.applyEnter(this, this.contentFrame, -1, false);
        }
    }

    private void clearTransitionSnapshot() {
        if (this.transitionSnapshot != null) {
            this.transitionSnapshot.animate().cancel();
            if (this.transitionSnapshot.getParent() instanceof ViewGroup) {
                ((ViewGroup) this.transitionSnapshot.getParent())
                        .removeView(this.transitionSnapshot);
            }
            this.transitionSnapshot = null;
        }
        if (this.transitionSnapshotBitmap != null) {
            try { this.transitionSnapshotBitmap.recycle(); }
            catch (Exception ignored) { }
            this.transitionSnapshotBitmap = null;
        }
    }

    /** Retrato da tela que está saindo, capturado ANTES da troca:
     *  ele esmaece por cima da tela nova no mesmo relógio em que
     *  ela assenta — sem ele, a tela velha sumia num corte e a
     *  nova nascia deslocada/esmaecida (a piscada dura do vídeo).
     *  Metade da resolução: transitório, some em ~300 ms. */
    private void captureTransitionSnapshot() {
        clearTransitionSnapshot();
        if (this.root == null || this.contentFrame == null
                || this.contentFrame.getWidth() <= 0
                || this.contentFrame.getHeight() <= 0) return;
        try {
            int w = Math.max(24, this.contentFrame.getWidth() / 2);
            int h = Math.max(24, this.contentFrame.getHeight() / 2);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
            canvas.drawColor(Ui.BG);
            canvas.scale((float) w / this.contentFrame.getWidth(),
                    (float) h / this.contentFrame.getHeight());
            this.contentFrame.draw(canvas);
            ImageView shot = new ImageView(this);
            shot.setImageBitmap(bmp);
            shot.setScaleType(ImageView.ScaleType.FIT_XY);
            shot.setClickable(false);
            shot.setFocusable(false);
            shot.setElevation(dp(8));
            shot.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            this.transitionSnapshotBitmap = bmp;
            this.transitionSnapshot = shot;
            int index = Math.min(2, this.root.getChildCount());
            this.root.addView(shot, index,
                    new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) {
            clearTransitionSnapshot();
        }
    }

    /** Transição escolhida em TODA troca de tela/contexto.
     *  Tela comum: nasce na pose e assenta, com o retrato da
     *  anterior saindo no mesmo relógio/curva. Site/PDF/
     *  visualizador (heavy): a superfície viva nunca recebe
     *  transform (página congelada onde parou, sem tremular) —
     *  quem anima é só o retrato da tela anterior saindo na
     *  pose espelhada sobre a nova, revelando-a sincronizada. */
    private void animateContentTransition(int direction, boolean heavySurface, boolean soft) {
        if (this.contentFrame == null) return;
        if (Appearance.transition == Appearance.TRANS_NONE || animationsReduced()) {
            this.contentFrame.animate().cancel();
            clearTransitionSnapshot();
            resetContentTransform();
            this.transitionAnimating = false;
            return;
        }
        final int seq = ++this.transitionSeq;
        float[] pose = Motion.pose(Appearance.transition, direction, soft, false);
        if (pose[Motion.POSE_DURATION_BASE] <= 0f) {
            clearTransitionSnapshot();
            resetContentTransform();
            this.transitionAnimating = false;
            return;
        }
        final long durMs = Motion.duration(
                Math.round(pose[Motion.POSE_DURATION_BASE]));
        final android.view.animation.Interpolator curve =
                MotionCurves.forKind(Math.round(pose[Motion.POSE_CURVE]));
        this.transitionAnimating = true;
        // retrato da anterior sai no MESMO relógio/curva em que a
        // nova entra, na pose espelhada: crossfade único, sem
        // quadro fantasma parado nem corte seco
        if (this.transitionSnapshot != null) {
            ImageView shot = this.transitionSnapshot;
            float[] exitPose = Motion.pose(Appearance.transition,
                    -direction, soft, false);
            shot.setCameraDistance(dp(900));
            shot.animate().cancel();
            shot.animate().alpha(0.0f)
                    .translationX(dp(Math.round(exitPose[Motion.POSE_TX_DP])))
                    .translationY(dp(Math.round(exitPose[Motion.POSE_TY_DP])))
                    .scaleX(exitPose[Motion.POSE_SCALE])
                    .scaleY(exitPose[Motion.POSE_SCALE])
                    .rotationY(exitPose[Motion.POSE_ROT_Y])
                    .setDuration(durMs)
                    .setInterpolator(curve)
                    .withEndAction(() -> {
                        if (seq == this.transitionSeq) {
                            clearTransitionSnapshot();
                            if (heavySurface) {
                                this.transitionAnimating = false;
                            }
                        }
                    })
                    .start();
        } else if (heavySurface) {
            // sem retrato (captura falhou): nada de transform na
            // superfície viva; a troca já está assentada
            this.transitionAnimating = false;
        }
        if (heavySurface) {
            this.contentFrame.animate().cancel();
            resetContentTransform();
            return;
        }
        this.contentFrame.animate().cancel();
        this.contentFrame.setAlpha(pose[Motion.POSE_ALPHA]);
        this.contentFrame.setTranslationX(dp(Math.round(pose[Motion.POSE_TX_DP])));
        this.contentFrame.setTranslationY(dp(Math.round(pose[Motion.POSE_TY_DP])));
        this.contentFrame.setScaleX(pose[Motion.POSE_SCALE]);
        this.contentFrame.setScaleY(pose[Motion.POSE_SCALE]);
        this.contentFrame.setCameraDistance(dp(900));
        this.contentFrame.setRotationY(pose[Motion.POSE_ROT_Y]);
        // mesmo quadro do retrato que sai: o post antigo fazia
        // a tela nova comecar um quadro depois do retrato
        // (desencontro/piscada no inicio e no fim). A tela ja
        // esta construida aqui; sem bloqueador de toque.
        if (seq == this.transitionSeq && this.contentFrame != null) {
            this.contentFrame.animate()
                    .alpha(1.0f)
                    .translationX(0.0f)
                    .translationY(0.0f)
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .rotationY(0.0f)
                    .setDuration(durMs)
                    .setInterpolator(curve)
                    .withEndAction(() -> {
                        if (seq != this.transitionSeq || this.contentFrame == null) return;
                        resetContentTransform();
                        this.transitionAnimating = false;
                    })
                    .start();
        }
    }

    void animatePopupIn(View view) { UiChrome.animatePopupIn(this, view); }

    void dismissPopupAnimated(android.widget.PopupWindow popup, View content, Runnable after) { UiChrome.dismissPopupAnimated(this, popup, content, after); }

    void animateBarVisibility(View view, boolean show) { UiChrome.animateBarVisibility(this, view, show); }

    /** Botão flutuante ＋/✕ móvel: mostra/esconde os menus da tela (arrastar para posicionar). */
    Button floatingMenuToggle(String key) { return UiChrome.floatingMenuToggle(this, key); }

    void addFloatingToggle(FrameLayout parent, String key) { UiChrome.addFloatingToggle(this, parent, key); }
    int imageSortMode = 0; // 0 minha ordem, 1 A-Z, 2 Z-A, 3 criação crescente, 4 criação decrescente, 5 data crescente, 6 data decrescente
    boolean reorderFoldersMode = false;
    boolean reorderImagesMode = false;
    int dragFromPosition = -1;
    boolean dragChanged = false;
    float lastGridTouchX = 0.0f;
    float lastGridTouchY = 0.0f;
    boolean onlyWithNotes = false;
    boolean selectionMode = false;
    final Set<String> selectedIds = new HashSet();
    boolean trashOpen = false;
    boolean suppressNextTransition = false;

    /** Escala para a imagem exibida (com letterbox) casar exatamente
     *  com o retângulo da miniatura: sem isso ela assentava menor que
     *  a célula e a troca para a grade piscava. */
    final List<Store.Topic> filteredTopics = new ArrayList();
    final List<ImageRef> filteredImages = new ArrayList();
    private boolean savePending = false;
    volatile boolean importCancelled = false;
    boolean socialWebOpen = false;
    String socialWebName = "";
    String socialWebHomeUrl = "";
    String socialPopupUrl = "";
    int popupKeepScrollX = 0;
    int popupKeepScrollY = 0;
    String popupKeepUrl = null;
    volatile int collectGeneration = 0;
    // baixar imagens pedido no compartilhamento: coleta so
    // quando a pagina compartilhada termina de carregar
    volatile String pendingShareCollectUrl = "";
    volatile boolean collectPending = false;
    volatile int collectMode = 0;
    volatile boolean scrollCollectActive = false;
    volatile String scrollCollectUrl = "";
    Button scrollStopButton;
    volatile int scrollCollectGeneration = 0;
    final Set<String> denseCssFailedDomains = new HashSet();
    int denseVerifyGeneration = 0;
    final List<NetUtil.WebImage> denseGridImages = new ArrayList();
    boolean denseGridLoading = false;
    int denseGridColumns = TAB_PROFILE;
    final ExecutorService ioPool = Executors.newFixedThreadPool(3);
    final ExecutorService thumbPool = Executors.newFixedThreadPool(TAB_LESSONS);
    final LruCache<String, Bitmap> thumbCache = new LruCache<String, Bitmap>(CacheLimits.THUMB_BYTES) { // from class: com.victor.victorcria.MainActivity.4
        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.util.LruCache
        public int sizeOf(String str, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };

    /* JADX INFO: Access modifiers changed from: private */

    /* JADX INFO: Access modifiers changed from: private */


    /* JADX INFO: Access modifiers changed from: private */

    /* JADX INFO: Access modifiers changed from: private */


    /* JADX INFO: Access modifiers changed from: private */

    public void acceptBreakPause() { StudyController.acceptBreakPause(this); }


    public void accumulateStudyTime() { StudyController.accumulateStudyTime(this); }


    WebView activeSocialWebView() {
        return SocialBrowser.activeSocialWebView(this);
    }

    int adaptiveColumns(int i, int i2, int i3) {
        return (isLandscape() || isWide()) ? Math.min(i3, Math.max(i, (screenWidthDp() - 32) / Math.max(48, i2))) : i;
    }

    boolean isPatoncio() {
        return "patoncio".equals(this.store.mascotId);
    }

    String mascotName() {
        InstalledMascotPacks.Pack pack = store == null ? null
                : InstalledMascotPacks.packById(this, store.mascotPackId);
        if (pack != null) return pack.name;
        return isPatoncio() ? "PATÔNCIO" : "XEREKA";
    }

    void addBreakReminderSection(LinearLayout linearLayout) {
        ProfileTab.addBreakReminderSection(this, linearLayout);
    }

    void addFolderSelectionToBoard(Store.Topic topic, final List<Store.ImageItem> list) { BoardController.addFolderSelectionToBoard(this, topic, list); }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: addImageToBoard, reason: merged with bridge method [inline-methods] */


    void addImagesToBoardAndOpen(List<Store.ImageItem> list, Store.Board board, boolean z) { BoardController.addImagesToBoardAndOpen(this, list, board, z); }


    void addMiniPlayerSection(LinearLayout linearLayout) {
        ProfileTab.addMiniPlayerSection(this, linearLayout);
    }

    void addSocialLinksSection(LinearLayout linearLayout) {
        ProfileTab.addSocialLinksSection(this, linearLayout);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r7v1 */
    /* JADX WARN: Type inference failed for: r7v2, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r7v7 */
    void addStudyTimeSection(LinearLayout linearLayout) {
        ProfileTab.addStudyTimeSection(this, linearLayout);
    }

    void addTrashSection(LinearLayout linearLayout) {
        ProfileTab.addTrashSection(this, linearLayout);
    }


    /** Acessibilidade (Perfil): descrições faladas e alvos de toque
     *  ampliados. Padrão DESLIGADA ao atualizar; só liga se o usuário
     *  ligar no Perfil. Correções de texto/defeito valem sempre. */
    boolean accessibilityOn() {
        try {
            return getSharedPreferences("victorcria_ui", MODE_PRIVATE)
                    .getBoolean("accessibility", false);
        } catch (ClassCastException e) {
            return false; // pref com tipo errado (backup editado) não trava
        }
    }

    void setAccessibilityOn(boolean on) {
        getSharedPreferences("victorcria_ui", MODE_PRIVATE).edit()
                .putBoolean("accessibility", on).apply();
        renderPreservingScroll();
    }

    /** Altura de alvo de toque: ampliada só com acessibilidade ligada. */
    int touchDp(int normalDp) {
        return dp(accessibilityOn() ? Math.max(48, normalDp) : normalDp);
    }

    boolean animationsReduced() {
        try {
            return Settings.Global.getFloat(getContentResolver(), "animator_duration_scale", 1.0f) == 0.0f;
        } catch (Exception unused) {
            return false;
        }
    }

     public void applyDenseGridCss(int i) {
        SocialBrowser.applyDenseGridCss(this, i);
    }


    void askFolderAndDownload(final List<NetUtil.WebImage> list, final String str) { ImportController.askFolderAndDownload(this, list, str); }


    float aspectHeight(File file, float f) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);
            if (options.outWidth > 0 && options.outHeight > 0) {
                int i = options.outWidth;
                int i2 = options.outHeight;
                try {
                    int attributeInt = new ExifInterface(file.getAbsolutePath()).getAttributeInt("Orientation", 1);
                    if (attributeInt == TAB_PROFILE || attributeInt == 8 || attributeInt == 5 || attributeInt == 7) {
                        int tmpDim = i;
                        i = i2;
                        i2 = tmpDim;
                    }
                } catch (Exception unused) {
                }
                return Math.max(110.0f, Math.min(460.0f, (i2 * f) / i));
            }
        } catch (Exception unused2) {
        }
        return f;
    }


    FrameLayout avatarView(int i, float f) {
        return ProfileTab.avatarView(this, i, f);
    }


    Button bigButton(String str, boolean z) { return UiChrome.bigButton(this, str, z); }

    LinearLayout boardChooserRow(final Store.Board board, Map<String, Store.ImageItem> map, final Consumer<Store.Board> consumer) {
        return BoardViews.chooserRow(this, board, map, consumer, new BoardViews.RowHost() {
            @Override public void onOpen(Store.Board b) { openBoard(b); }
            @Override public void onOptions(Store.Board b) { boardOptions(b); }
        });
    }

    void boardOptions(final Store.Board board) { BoardController.boardOptions(this, board); }

    void boardPickerDialog(String str, final Consumer<Store.Board> consumer) {
        BoardViews.pickerDialog(this, str, consumer);
    }


    void buildMascotCard() { StudyController.buildMascotCard(this); }



    public void checkBreakDue() { StudyController.checkBreakDue(this); }


    /** Ícone desenhado (quadrado arredondado colorido + glifo branco, estilo
     *  ícone de app) no lugar do emoji do rótulo; texto fica limpo e padronizado. */
    /** Span que desenha o ícone desenhado inline, centrado na altura do texto.
     *  Com compound drawable o ícone ficava colado na borda e o texto
     *  centralizava sozinho (ícone deslocado/duplicado nas molduras). */

    CharSequence iconText(String label, int iconDp) { return UiChrome.iconText(this, label, iconDp); }

    void applyAppIcon(Button button, String label, int iconDp) { UiChrome.applyAppIcon(this, button, label, iconDp); }

    void applyAppIcon(Button button, String label, int iconDp, int bg) { UiChrome.applyAppIcon(this, button, label, iconDp, bg); }

    Button chip(String str, boolean z) { return UiChrome.chip(this, str, z); }

    View chipsRow(String[] strArr, int i, final Consumer<Integer> consumer) { return UiChrome.chipsRow(this, strArr, i, consumer); }

    void chooseBoardForImage(final Store.ImageItem imageItem) { BoardController.chooseBoardForImage(this, imageItem); }

    void chooseBoardForSelection(final Store.Topic topic) { BoardController.chooseBoardForSelection(this, topic); }

    void chooseBreakInterval(Store.Board board, int i) { StudyController.chooseBreakInterval(this, board, i); }



    void chooseDestinationFolder(final String str, final Consumer<Store.Topic> consumer) {
        FolderImageDialogs.chooseDestinationFolder(this, str, consumer);
    }

    private void confirmDeleteFolder(final Store.Topic topic) {
        FolderImageDialogs.confirmDeleteFolder(this, topic);
    }

    private void confirmDeleteImage(final Store.Topic topic, final Store.ImageItem imageItem) {
        FolderImageDialogs.confirmDeleteImage(this, topic, imageItem);
    }

    void folderOptions(final Store.Topic topic) {
        FolderImageDialogs.folderOptions(this, topic);
    }

    void imageOptions(final Store.Topic topic, final Store.ImageItem imageItem, boolean z) {
        FolderImageDialogs.imageOptions(this, topic, imageItem, z);
    }

    private void moveImage(final Store.Topic topic, final Store.ImageItem imageItem) {
        FolderImageDialogs.moveImage(this, topic, imageItem);
    }

    public void pickFolderThenImages() {
        FolderImageDialogs.pickFolderThenImages(this);
    }

    void chooseFolderImagesForBoard(final Store.Topic topic) { BoardController.chooseFolderImagesForBoard(this, topic); }

    void chooseNoBreakReminder(Store.Board board) { StudyController.chooseNoBreakReminder(this, board); }



    /* JADX INFO: Access modifiers changed from: private */


    void closeSocialBrowser() {
        SocialBrowser.closeSocialBrowser(this);
    }

    public void closeSocialPopup(boolean z) {
        SocialBrowser.closeSocialPopup(this, z);
    }

    void collectImagesFromPage() {
        SocialBrowser.collectImagesFromPage(this);
    }

    void collectImagesFromPageNow(int i) {
        SocialBrowser.collectImagesFromPageNow(this, i);
    }

    void collectImagesFromPage(int i) {
        SocialBrowser.collectImagesFromPage(this, i);
    }

    private void showScrollStopButton() {
        SocialBrowser.showScrollStopButton(this);
    }

    /** Cancela a leitura em andamento sem abrir a grade (sair do site). */
    void cancelScrollCollect() { cancelScrollCollect(true); }

    void cancelScrollCollect(boolean restoreScroll) {
        SocialBrowser.cancelScrollCollect(this, restoreScroll);
    }

    private void hideScrollStopButton() {
        SocialBrowser.hideScrollStopButton(this);
    }

    private void collectImagesFromPageInner(int i) {
        SocialBrowser.collectImagesFromPageInner(this, i);
    }

    void confirmDelete(String str, String str2, final String str3, final Runnable runnable, final Runnable runnable2) {
        AlertDialog.Builder negativeButton = themedDialog().setTitle(str).setMessage(str2).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (this.store.trashEnabled) {
            negativeButton.setPositiveButton("Mover para a lixeira", new DialogInterface.OnClickListener() {
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable.run();
                }
            });
            negativeButton.setNeutralButton("Excluir definitivamente", new DialogInterface.OnClickListener() {
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m51lambda$confirmDelete$23$comvictorvictorcriaMainActivity(str3, runnable2, dialogInterface, i);
                }
            });
        } else {
            negativeButton.setPositiveButton(str3, new DialogInterface.OnClickListener() {
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable2.run();
                }
            });
        }
        negativeButton.show();
    }


    void copyToClipboard(String str, String str2) {
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText(str, str2));
            toast(str2 + " copiado.");
        }
    }

    public WebView createSocialWebView(boolean z) {
        return SocialBrowser.createSocialWebView(this, z);
    }

    public WebView createSocialWebView(boolean z, final SocialTab tab) {
        return SocialBrowser.createSocialWebView(this, z, tab);
    }


    String currentSocialUrl() {
        return SocialBrowser.currentSocialUrl(this);
    }


    public int denseColumnsFor(String str) {
        return SocialBrowser.denseColumnsFor(this, str);
    }


    void disableBreakReminders(boolean z) { StudyController.disableBreakReminders(this, z); }



    /* JADX WARN: Code restructure failed: missing block: B:20:0x003b, code lost:
    
        if (r9 == null) goto L24;
     */
    /* JADX WARN: Code restructure failed: missing block: B:5:0x0030, code lost:
    
        if (r9 != null) goto L23;
     */
    /* JADX WARN: Code restructure failed: missing block: B:6:0x0040, code lost:
    
        return null;
     */
    /* JADX WARN: Code restructure failed: missing block: B:8:0x003d, code lost:
    
        r9.close();
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    java.lang.String displayName(android.net.Uri uri) {
        android.database.Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, new String[]{"_display_name"}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) return cursor.getString(0);
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */

    
    /** Leitor de tabelas/caixas: até ~800 cores, mantendo tons parecidos (limiar fino). */


    /* JADX INFO: Access modifiers changed from: private */
    public void m255xbdaf8d25(final Store.Topic topic, final NetUtil.PinterestPage pinterestPage) { ImportController.m255xbdaf8d25(this, topic, pinterestPage); }


    /* JADX INFO: Access modifiers changed from: private */
    public void m25x9459f12d(final Store.Topic topic, final List<NetUtil.WebImage> list, final String str) { ImportController.m25x9459f12d(this, topic, list, str); }


    /* JADX INFO: Access modifiers changed from: private */
    /** Escala adaptativa: referência Poco M6 Pro 4G (6,67" 1080x2400, ~393dp de largura).
     *  Em telas menores tudo encolhe proporcionalmente; em maiores cresce com teto. */
    public float uiScale() {
        int w = getResources().getConfiguration().screenWidthDp;
        if (w <= 0) return 1f;
        float scale = w / 393f;
        return Math.max(0.82f, Math.min(1.18f, scale));
    }

    public int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density * uiScale());
    }

    void editSocialLink(final Store.SocialLink socialLink, String str, String str2) {
        SocialBrowser.editSocialLink(this, socialLink, str, str2);
    }

    void editStudyItem(final Store.StudyItem studyItem) { StudyController.editStudyItem(this, studyItem); }


    TextView emptyMessage(String str) { return UiChrome.emptyMessage(this, str); }


    void ensureNotificationPermission() {
        if (hasNotificationPermission()) {
            return;
        }
        try {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_POST_NOTIFICATIONS);
        } catch (Exception unused) {
        }
    }

    void ensureSocialWebView() {
        SocialBrowser.ensureSocialWebView(this);
    }

    /** Identidade estável da aba: link salvo usa o id (não muda se o
     *  usuário editar nome/URL); banco de referência e links avulsos
     *  usam a URL inicial exata — nunca hashCode, que pode colidir. */


    /** A página salva de um site só é retomada se for do mesmo site
     *  (ou do redirecionador oficial dele, ex.: pin.it -> Pinterest).
     *  Isso também cura dados já contaminados pelo bug antigo, em que
     *  a página de um site era gravada no link de outro. */


    private SocialSessionStore socialSession;

    SocialSessionStore socialSession() {
        if (this.socialSession == null) {
            this.socialSession = new SocialSessionStore(this,
                    this.socialScrollByUrl,
                    () -> this.scrollCollectActive, () -> this.store);
        }
        return this.socialSession;
    }

    String savedSocialLastUrl(SocialTab tab) {
        return socialSession().savedLastUrl(tab);
    }

    int savedSocialScroll(SocialTab tab, String url) {
        return socialSession().savedScroll(tab, url);
    }

    /** Guarda página + rolagem DESTA aba, sem tocar nas outras. */
    void rememberSocialTab(SocialTab tab) {
        rememberSocialTab(tab, true);
    }

    void rememberSocialTab(SocialTab tab, boolean saveScroll) {
        socialSession().remember(tab, saveScroll);
    }

     void dropSocialTabForLink(Store.SocialLink link) {
        SocialBrowser.dropSocialTabForLink(this, link);
    }

    void trimSocialTabs() {
        SocialBrowser.trimSocialTabs(this);
    }


    void enterFolderReorder() {
        FolderImageSelection.enterFolderReorder(this);
    }

    void enterImageReorder(Store.Topic topic) {
        FolderImageSelection.enterImageReorder(this, topic);
    }

    void exitSelection() {
        FolderImageSelection.exitSelection(this);
    }

    void finishReorder() {
        FolderImageSelection.finishReorder(this);
    }

    void refreshFilteredImages() {
        FolderImageSelection.refreshFilteredImages(this);
    }

    void refreshFilteredTopics() {
        FolderImageSelection.refreshFilteredTopics(this);
    }

    LinearLayout reorderBanner(String str) {
        return FolderImageSelection.reorderBanner(this, str);
    }

    View.OnDragListener reorderDragListener(final GridView gridView, final BaseAdapter baseAdapter, final IntBinaryOperator intBinaryOperator) {
        return FolderImageSelection.reorderDragListener(this, gridView, baseAdapter, intBinaryOperator);
    }

    void startReorderDrag(View view, int i, BaseAdapter baseAdapter) {
        FolderImageSelection.startReorderDrag(this, view, i, baseAdapter);
    }



    void finishBreakPause(boolean z) { StudyController.finishBreakPause(this, z); }


    void finishImport(final ViewHolders.ImportProgress importProgress, final Store.Topic topic, final int i, final int i2, final int i3, final boolean z, final String str) { ImportController.finishImport(this, importProgress, topic, i, i2, i3, z, str); }



    /* JADX INFO: Access modifiers changed from: private */
    public int folderColumns() {
        if (Appearance.folderPanorama()) return 1;
        return adaptiveColumns(2, 230, TAB_LESSONS);
    }


    /* JADX INFO: Access modifiers changed from: private */


    float[] freeBoardPosition(Store.Board board, float f, float f2) {
        return BoardLayout.freePosition(board, f, f2);
    }


    void handleBreakIntent(Intent intent) { StudyController.handleBreakIntent(this, intent); }


    /** Acao do compartilhamento escolhida: sai da tela
     *  inicial (se ela estiver por cima) para o destino
     *  aparecer, e roda o pos-abertura uma vez so. */
    void dismissStartForShare() {
        // submenu aberto nao fica por cima do destino
        MainMenuViews.closeMainMenuImmediately(this);
        if (this.splashShowing) {
            this.splashShowing = false;
            this.startPanelOpen = false;
            this.startBackAction = null;
            this.homeMenuShownOnOpen = true;
            if (this.splashView != null
                    && this.splashView.getParent()
                            instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup)
                        this.splashView.getParent())
                        .removeView(this.splashView);
            }
            this.splashView = null;
            this.splashBackdropView = null;
            this.splashVeil = null;
        }
        if (this.afterSplash != null) {
            Runnable r = this.afterSplash;
            this.afterSplash = null;
            this.mainHandler.postDelayed(r, Motion.delay(450L));
        }
    }

    /** Salvar nos sites direto do compartilhamento, sem
     *  duplicar link ja salvo; fica onde esta. */
    void saveSharedSite(String normalized, String domain) {
        if (normalized == null || normalized.isEmpty()) {
            toast("Nao consegui ler esse link.");
            return;
        }
        for (Store.SocialLink link : this.store.socialLinks) {
            if (ShareOptions.sameSiteUrl(link.url, normalized)) {
                toast("Esse link ja esta salvo nos sites.");
                return;
            }
        }
        String name = domain == null || domain.isEmpty()
                ? "Site compartilhado" : domain;
        this.store.socialLinks.add(new Store.SocialLink(
                java.util.UUID.randomUUID().toString(),
                name, normalized));
        this.store.save();
        toast("Salvo nos sites: " + name);
    }

    private void handleShareIntent(Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if ("com.victor.victorcria.action.SHARE_SHORTCUT".equals(action)) {
            toast("Para guardar uma imagem aqui, compartilhe ela de outro app para o VICTOR CRIA.");
            return;
        }
        if ("android.intent.action.SEND".equals(action) || "android.intent.action.SEND_MULTIPLE".equals(action)) {
            final List<Uri> sharedImageUris = ShareUtil.sharedImageUris(intent);
            if (!sharedImageUris.isEmpty()) {
                chooseDestinationFolder(null, new Consumer() {
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        MainActivity.this.m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity((Store.Topic) obj, sharedImageUris);
                    }
                });
                return;
            }
            String extractFirstUrl = NetUtil.extractFirstUrl(ShareUtil.sharedText(intent));
            if (extractFirstUrl.isEmpty()) {
                return;
            }
            if (NetUtil.isDirectImageUrl(extractFirstUrl)) {
                NetUtil.WebImage webImageFromUrl = NetUtil.webImageFromUrl(extractFirstUrl);
                if (webImageFromUrl != null) {
                    // o seletor de pasta ja e a confirmacao
                    askFolderAndDownload(Collections.singletonList(webImageFromUrl), "Imagem compartilhada");
                }
                return;
            }
            // link vindo de outro app: opcoes diretas sobre
            // qualquer tela (inclusive a tela inicial), sem
            // exigir navegar antes; o dominio no titulo e a
            // confirmacao (intent forjado nao navega sozinho)
            final String sharedUrl = extractFirstUrl;
            String domain = UrlUtil.domainOf(sharedUrl);
            themedDialog().setTitle("Link compartilhado"
                            + (domain.isEmpty() ? ""
                                    : " \u00b7 " + domain))
                    .setItems(ShareOptions.LABELS, (d, which) -> {
                        String normalized =
                                NetUtil.normalizeSocialUrl(sharedUrl);
                        if (which == ShareOptions.SAVE_SITE) {
                            saveSharedSite(normalized, domain);
                            return;
                        }
                        dismissStartForShare();
                        if (which
                                == ShareOptions.DOWNLOAD_IMAGES
                                && NetUtil.isPinterestUrl(sharedUrl)) {
                            this.tab = TAB_PROFILE;
                            render();
                            startPinterestImport(sharedUrl);
                            return;
                        }
                        if (!normalized.isEmpty()) {
                            if (which
                                    == ShareOptions
                                            .DOWNLOAD_IMAGES) {
                                this.pendingShareCollectUrl =
                                        normalized;
                            }
                            openSocialUrl("Link compartilhado",
                                    normalized);
                            // aba ja viva nao recarrega: se a
                            // pagina compartilhada ja esta
                            // assentada, coleta sem esperar um
                            // onPageFinished que nao vem
                            if (which
                                            == ShareOptions
                                                    .DOWNLOAD_IMAGES
                                    && this.root != null) {
                                this.root.postDelayed(() -> {
                                    if (ShareOptions
                                                    .pendingCollectMatches(
                                                            this.pendingShareCollectUrl,
                                                            this.socialWebView
                                                                    == null
                                                                    ? ""
                                                                    : this.socialWebView
                                                                            .getUrl())
                                            && !this.socialMainLoading) {
                                        this.pendingShareCollectUrl
                                                = "";
                                        collectImagesFromPage();
                                    }
                                }, 900L);
                            }
                        }
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        }
    }

    public boolean handleSocialNavigation(WebView webView, String str) {
        return SocialBrowser.handleSocialNavigation(this, webView, str);
    }


    boolean hasNotificationPermission() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
    }


    /* JADX INFO: Access modifiers changed from: private */
    public int imageColumns() {
        return adaptiveColumns(3, 118, TAB_PROFILE);
    }

    GridView imageGrid() {
        GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(imageColumns());
        // miniaturas coladas, sem espaçamento entre elas
        gridView.setHorizontalSpacing(0);
        gridView.setVerticalSpacing(0);
        gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        gridView.setPadding(0, dp(8), 0, dp(16));
        gridView.setClipToPadding(false);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setSmoothScrollbarEnabled(true);
        gridView.setFastScrollEnabled(true);
        gridView.setOverScrollMode(0);
        return gridView;
    }


    /* JADX INFO: Access modifiers changed from: private */
    public void m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity(final Store.Topic topic, final List<Uri> list) { ImportController.m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity(this, topic, list); }


    void importImagesFromFolder(final Store.Topic topic, final Uri uri) { ImportController.importImagesFromFolder(this, topic, uri); }


    private void importProfilePhoto(final Uri uri) {
        this.ioPool.execute(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m98lambda$importProfilePhoto$124$comvictorvictorcriaMainActivity(uri);
            }
        });
    }


    boolean isLandscape() {
        return getResources().getConfiguration().orientation == 2;
    }

    /** Botão de rodar a prancheta (canto superior esquerdo):
     *  alterna paisagem/retrato só nela. O centro e o zoom são
     *  guardados antes de girar e reaplicados no novo tamanho;
     *  seleção, modo conectar e edição sobrevivem (mesma
     *  BoardView, render pelo onConfigurationChanged). */
    void toggleBoardLandscape() {
        boolean target = BoardOrientation.toggledLandscape(
                this.boardLandscape);
        if (this.boardView != null) {
            this.boardView.prepareForOrientationChange(
                    BoardOrientation.shouldCaptureCenter(
                            isLandscape(), target));
        }
        this.boardLandscape = target;
        this.boardOrientationLocked = true;
        applyBoardOrientation(BoardOrientation.modeFor(
                true, true, target));
        toast(target ? "Prancheta em paisagem."
                : "Prancheta em retrato.");
    }

    /** Sincroniza a trava com a tela atual a cada render: prancheta
     *  aberta mantém paisagem/retrato escolhido; lista de
     *  pranchetas ou outra aba libera a orientação do aparelho.
     *  Voltar à prancheta reaplica a escolha, com o centro guardado
     *  antes de girar de novo. */
    void syncBoardOrientation() {
        boolean boardContext = this.tab == TAB_BOARD && this.boardOpen
                && this.currentBoard != null;
        int mode = BoardOrientation.modeFor(boardContext,
                this.boardOrientationLocked, this.boardLandscape);
        if (mode == this.boardOrientationApplied) return;
        if (this.boardView != null && this.boardOrientationLocked) {
            boolean targetLandscape =
                    mode == BoardOrientation.MODE_LANDSCAPE;
            // sair libera a orientação (pode girar de volta) e
            // voltar reaplica a escolha: centro guardado nos dois
            this.boardView.prepareForOrientationChange(
                    mode == BoardOrientation.MODE_AUTO
                            || BoardOrientation.shouldCaptureCenter(
                                    isLandscape(), targetLandscape));
        }
        applyBoardOrientation(mode);
    }

    private void applyBoardOrientation(int mode) {
        this.boardOrientationApplied = mode;
        int requested;
        switch (mode) {
            case BoardOrientation.MODE_LANDSCAPE:
                // sensor: vale dos dois lados, sem prender num só
                requested = ActivityInfo
                        .SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
                break;
            case BoardOrientation.MODE_PORTRAIT:
                requested = ActivityInfo
                        .SCREEN_ORIENTATION_SENSOR_PORTRAIT;
                break;
            default:
                requested = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
                break;
        }
        if (getRequestedOrientation() != requested) {
            setRequestedOrientation(requested);
        }
    }

    boolean isOnline() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            if (connectivityManager == null) {
                return true;
            }
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null) {
                return false;
            }
            NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
            if (networkCapabilities != null) {
                if (networkCapabilities.hasCapability(12)) {
                    return true;
                }
            }
            return false;
        } catch (Exception unused) {
            return true;
        }
    }

    boolean isStudyingNow() { return StudyController.isStudyingNow(this); }


    boolean isWide() {
        return screenWidthDp() >= 600;
    }

    static /* synthetic */ void lambda$boardPickerDialog$58(AlertDialog[] alertDialogArr, Consumer consumer, Store.Board board) {
        AlertDialog alertDialog = alertDialogArr[0];
        if (alertDialog != null) {
            alertDialog.dismiss();
        }
        consumer.accept(board);
    }


    static /* synthetic */ void lambda$editStudyItem$156(int[] iArr, int i, Runnable runnable, View view) {
        iArr[0] = i;
        runnable.run();
    }


    static /* synthetic */ void lambda$loadProfilePhotoInto$121(String str, ImageView imageView, Bitmap bitmap, TextView textView) {
        if (str.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
            if (textView != null) {
                textView.setVisibility(8);
            }
        }
    }

    static /* synthetic */ void lambda$loadThumbInto$33(Store.ImageItem imageItem, ImageView imageView, Bitmap bitmap) {
        if (imageItem != null && imageItem.id != null
                && imageItem.id.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
        }
    }

    static /* synthetic */ void lambda$loadWebThumbIntoTarget$254(String str, ImageView imageView, Bitmap bitmap) {
        if (str.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
        }
    }


    void lambda$updateImportProgress$298(ViewHolders.ImportProgress importProgress, String str, int i, int i2) { ImportController.lambda$updateImportProgress$298(this, importProgress, str, i, i2); }



    /* JADX INFO: Access modifiers changed from: private */
    /** Dedup de thumbs em voo: rolagem rápida não enfileira o mesmo decode dezenas de vezes. */


    private void loadMoreDenseGrid() {
        SocialBrowser.loadMoreDenseGrid(this);
    }


    /* JADX INFO: Access modifiers changed from: private */

    /* JADX INFO: Access modifiers changed from: private */



    Button mascotButton(String str, boolean z, final Runnable runnable) {
        return MascotCard.button(this, str, z, runnable);
    }

    LinearLayout mascotCardHeader(String str, String str2) {
        return MascotCard.header(this, str, str2);
    }

    LinearLayout mascotCardHeader(String str, String str2, int i) {
        return MascotCard.header(this, str, str2, i);
    }

    LinearLayout mascotCardHeaderEmotion(String str, String str2,
                                         String emotion, int stage) {
        return MascotCard.headerEmotion(this, str, str2, emotion, stage);
    }

    ImageView mascotImageView(int i) {
        return MascotCard.imageView(this, i);
    }

    ImageView mascotImageView(int i, int i2) {
        return MascotCard.imageView(this, i, i2);
    }

    void animateMascotEntrance(LinearLayout linearLayout) {
        MascotCard.animateEntrance(this, linearLayout);
    }

    void hideMascotCard() {
        MascotCard.hide(this);
    }

    public void positionMascotCard() {
        MascotCard.position(this);
    }

    void shakeMascotCard(int i, final Runnable runnable) {
        MascotCard.shake(this, i, runnable);
    }

    private void startMascotIdle(View view) {
        MascotCard.startIdle(this, view);
    }

    private void stopMascotIdleAnimation() {
        MascotCard.stopIdle(this);
    }

    void loadProfilePhotoInto(final ImageView imageView, final TextView textView) {
        ProfileViews.loadPhotoInto(this, imageView, textView);
    }

    EditText profileInput(String str, String str2) { return UiChrome.profileInput(this, str, str2); }

    String trashNote() {
        return ProfileViews.trashNote(this);
    }


    java.io.File pendingThemePhotoFile() {
        return ThemePhotoFiles.pendingFile(this);
    }

    boolean hasPendingThemePhoto() {
        return ThemePhotoFiles.hasPending(this);
    }

    java.io.File themePhotoSourceFile() {
        return ThemePhotoFiles.sourceFile(this);
    }

    private boolean copyThemePhotoFromUri(Uri uri) {
        return ThemePhotoFiles.copyFromUri(this, uri);
    }

    boolean copyThemePhotoFromFile(java.io.File src) {
        return ThemePhotoFiles.copyFromFile(this, src);
    }

    boolean installPendingThemePhoto() {
        return ThemePhotoFiles.installPending(this);
    }

    void maybePromptBreakReminder(final Store.Board board) { StudyController.maybePromptBreakReminder(this, board); }



    void moveStudyItem(int i, int i2) { StudyController.moveStudyItem(this, i, i2); }



    public void onDenseImagesCollected(List<NetUtil.WebImage> list, boolean z) {
        SocialBrowser.onDenseImagesCollected(this, list, z);
    }

    void openBoard(Store.Board board) { BoardController.openBoard(this, board); }

    void openDenseNativeGrid() {
        SocialBrowser.openDenseNativeGrid(this);
    }

    void openDenseNativeGrid(int i) {
        SocialBrowser.openDenseNativeGrid(this, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openNotes(final Store.ImageItem imageItem, final Runnable runnable) { NotesDialog.open(this, imageItem, runnable); }

    android.widget.PopupWindow notesPopup;


    void openSocialLink(Store.SocialLink socialLink) {
        SocialBrowser.openSocialLink(this, socialLink);
    }

    void openSocialUrl(String str, String str2) {
        SocialBrowser.openSocialUrl(this, str, str2);
    }

    void openSocialUrl(String str, String str2, Store.SocialLink socialLink) {
        SocialBrowser.openSocialUrl(this, str, str2, socialLink);
    }

    void openUrl(String str) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception unused) {
            toast("Nenhum app encontrado para abrir este link.");
        }
    }

    /** Imagens da pasta na ordem exibida na grade (ordenação escolhida). */
    ArrayList<ImageRef> folderImageRefs(Store.Topic topic) {
        return ViewerSequence.folderRefs(topic, this.imageSortMode);
    }

    void openViewer(Store.Topic topic, Store.ImageItem imageItem) {
        openViewer(topic, imageItem, null);
    }

    void openViewer(Store.Topic topic, Store.ImageItem imageItem,
                    View fromView) {
        this.viewerController.open(topic, imageItem, fromView);
    }


    /* JADX INFO: Access modifiers changed from: private */


    void pickImagesFor(Store.Topic topic) { ImportController.pickImagesFor(this, topic); }


    void pickImagesFromFiles(Store.Topic topic) { ImportController.pickImagesFromFiles(this, topic); }


    /** Foto de capa: galeria, pastas do app ou sites salvos. */
    void askCoverSource() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        final AlertDialog[] holder = new AlertDialog[1];
        String[][] opts = {
            {"📱 Da galeria do celular", "phone"},
            {"🗂️ Das pastas do app", "folders"},
            {"🌐 Dos sites salvos no meu perfil", "sites"},
            {"🗑️ Remover capa", "remove"}
        };
        for (String[] o : opts) {
            Button b = bigButton(o[0], false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.bottomMargin = dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                if ("phone".equals(o[1])) pickCoverFromPhone();
                else if ("folders".equals(o[1])) askFolderForCover();
                else if ("sites".equals(o[1])) askSiteForCover();
                else {
                    try { this.store.profileCoverFile().delete(); } catch (Exception ignored) { }
                    renderPreservingScroll();
                }
            });
            box.addView(b);
        }
        holder[0] = themedDialog().setTitle("🖼️ Foto de capa").setView(box)
            .setNegativeButton("✕ Fechar", null).show();
    }

    private void pickCoverFromPhone() {
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.addFlags(1);
        try {
            startActivityForResult(intent, REQ_PICK_COVER);
        } catch (Exception unused) {
            Intent intent2 = new Intent("android.intent.action.OPEN_DOCUMENT");
            intent2.addCategory("android.intent.category.OPENABLE");
            intent2.setType("image/*");
            try { startActivityForResult(intent2, REQ_PICK_COVER); }
            catch (Exception unused2) { toast("Nenhum seletor de imagens encontrado no celular."); }
        }
    }

    private void setCoverFromFile(java.io.File src) {
        this.ioPool.execute(() -> {
            boolean ok = false;
            java.io.File tmp = new java.io.File(this.store.profileCoverFile().getParentFile(),
                    "profile-cover.tmp");
            try (java.io.InputStream in = new java.io.FileInputStream(src)) {
                FileUtil.copyLimitedToFile(in, tmp,
                        FileUtil.MAX_IMAGE_BYTES, null);
            } catch (Exception ignored) { }
            // só substitui a capa atual se a nova for imagem válida
            if (FileUtil.isDecodableImage(tmp)) {
                try {
                    FileUtil.atomicReplace(tmp,
                            this.store.profileCoverFile());
                    ok = true;
                } catch (Exception ignored) { }
            }
            if (!ok) tmp.delete();
            final boolean done = ok;
            runOnUiThread(() -> {
                toast(done ? "Capa atualizada 🖼️" : "Não consegui usar essa imagem como capa.");
                if (done) renderPreservingScroll();
            });
        });
    }

    private void askFolderForCover() {
        if (this.store.topics.isEmpty()) { toast("Nenhuma pasta ainda."); return; }
        String[] names = new String[this.store.topics.size()];
        for (int i = 0; i < names.length; i++) {
            Store.Topic tp = this.store.topics.get(i);
            names[i] = tp.name + " (" + tp.images.size() + ")";
        }
        themedDialog().setTitle("🗂️ Qual pasta?")
            .setItems(names, (d, which) -> askImageForCover(this.store.topics.get(which)))
            .setNegativeButton("✕ Fechar", null).show();
    }

    private void askImageForCover(Store.Topic topic) {
        if (topic.images.isEmpty()) { toast("Essa pasta está vazia."); return; }
        android.widget.GridView grid = new ElasticGridView(this);
        grid.setNumColumns(3);
        grid.setPadding(dp(10), dp(10), dp(10), dp(10));
        grid.setHorizontalSpacing(dp(6));
        grid.setVerticalSpacing(dp(6));
        grid.setAdapter(new android.widget.BaseAdapter() {
            @Override public int getCount() { return topic.images.size(); }
            @Override public Object getItem(int i) {
                return i >= 0 && topic.images != null && i < topic.images.size()
                        ? topic.images.get(i) : null;
            }
            @Override public long getItemId(int i) { return i; }
            @Override public android.view.View getView(int i, android.view.View cv, android.view.ViewGroup parent) {
                ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.GridView.LayoutParams(-1, dp(96)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                loadThumbInto(iv, i >= 0 && topic.images != null && i < topic.images.size()
                        ? topic.images.get(i) : null);
                return iv;
            }
        });
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < 0 || topic.images == null || pos >= topic.images.size()
                    || topic.images.get(pos) == null) return;
            if (holder[0] != null) holder[0].dismiss();
            setCoverFromFile(this.store.imageFile(topic.images.get(pos)));
        });
        holder[0] = themedDialog().setTitle("🖼️ Escolha a capa").setView(grid)
            .setNegativeButton("✕ Fechar", null).show();
    }

    private void askSiteForCover() {
        if (this.store.socialLinks.isEmpty()) {
            toast("Nenhum site salvo no Perfil ainda.");
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        final android.app.AlertDialog[] holder = new android.app.AlertDialog[1];
        for (Store.SocialLink link : this.store.socialLinks) {
            Button b = bigButton(link.name, false);
            b.setGravity(android.view.Gravity.START
                    | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, dp(52));
            lp.topMargin = dp(6);
            b.setLayoutParams(lp);
            SiteFavicons.applyToButton(this, b, link.url, true);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                toast("Abra a foto e use ⬇ Baixar imagens da tela: ela pergunta a pasta e vira capa se você escolher.");
                openSocialLink(link);
            });
            box.addView(b);
        }
        holder[0] = themedDialog().setTitle("🌐 Abrir qual site?")
            .setView(box)
            .setNegativeButton("✕ Fechar", null).show();
    }

    void pickProfilePhoto() {
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.addFlags(1);
        try {
            startActivityForResult(intent, REQ_PICK_PROFILE_PHOTO);
        } catch (Exception unused) {
            Intent intent2 = new Intent("android.intent.action.OPEN_DOCUMENT");
            intent2.addCategory("android.intent.category.OPENABLE");
            intent2.setType("image/*");
            try {
                startActivityForResult(intent2, REQ_PICK_PROFILE_PHOTO);
            } catch (Exception unused2) {
                toast("Nenhum seletor de imagens encontrado no celular.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */


    void presetSocialLink(String str, String str2, String str3) {
        for (Store.SocialLink socialLink : this.store.socialLinks) {
            if (socialLink.url.toLowerCase(Locale.ROOT).contains(str3)) {
                openSocialLink(socialLink);
                return;
            }
        }
        editSocialLink(null, str, str2);
    }

    TextView priorityBadge(int i, String str) {
        TextView text = text(str, 12.0f, PRIORITY_TEXT_COLORS[i], true);
        text.setGravity(17);
        text.setBackground(roundedBg(PRIORITY_COLORS[i], 15));
        text.setPadding(dp(12), dp(5), dp(12), dp(5));
        return text;
    }


    void promptCustomBreakInterval(final Store.Board board) { StudyController.promptCustomBreakInterval(this, board); }



    void promptName(String str, String str2, Consumer<String> consumer) {
        promptName(str, str2, false, consumer);
    }

    void promptName(String str, String str2, final boolean z, final Consumer<String> consumer) {
        ProfileTab.promptName(this, str, str2, z, consumer);
    }

    private void publishSharingShortcut() {
        try {
            ShortcutManager shortcutManager = (ShortcutManager) getSystemService(ShortcutManager.class);
            if (shortcutManager == null) {
                return;
            }
            Intent intent = new Intent("com.victor.victorcria.action.SHARE_SHORTCUT");
            intent.setClass(this, MainActivity.class);
            shortcutManager.pushDynamicShortcut(new ShortcutInfo.Builder(this, "guardar_imagem").setShortLabel("Guardar imagem").setLongLabel("Guardar imagem no VICTOR CRIA").setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher)).setIntent(intent).setCategories(new HashSet(Collections.singletonList("com.victor.victorcria.category.SHARE_IMAGE"))).setLongLived(true).build());
        } catch (Exception unused) {
        }
    }

    public void refreshDenseButton() {
        SocialBrowser.refreshDenseButton(this);
    }


    /* JADX INFO: Access modifiers changed from: private */


    void rememberSocialPage() {
        SocialBrowser.rememberSocialPage(this);
    }

    public void rememberSocialPage(String str) {
        SocialBrowser.rememberSocialPage(this, str);
    }


    /* JADX INFO: Access modifiers changed from: private */
    private int lastRenderTab = -1;
    private Object lastRenderTopic;

    private String lastRenderKey = null;

    private void removeDenseGridCss() {
        SocialBrowser.removeDenseGridCss(this);
    }

    private String currentRenderKey() {
        return this.tab + "|" + System.identityHashCode(this.currentTopic)
                + "|" + this.boardOpen + "|" + System.identityHashCode(this.currentBoard)
                + "|" + this.readerController.readerOpen + "|" + this.viewerController.open + "|" + this.trashOpen
                + "|" + this.socialWebOpen + "|" + this.colorsController.colorsTopic
                + "|" + this.appFullscreen + "|" + this.boardFullscreen;
    }

    /** Chave só da transição: mais larga que a de rolagem —
     *  busca aberta, seleção, ordenação, filtros e seção da
     *  loja também trocam de contexto e animam na transição
     *  escolhida, sem mexer na restauração de rolagem. */
    private String currentTransitionKey() {
        java.util.List<String> menus =
                new java.util.ArrayList<>(this.openMenus);
        java.util.Collections.sort(menus);
        return currentRenderKey()
                + "|" + menus
                + "|" + this.selectionMode
                + "|" + this.reorderImagesMode + this.reorderFoldersMode
                + "|" + this.imageSortMode + "," + this.sortMode
                + "|" + this.onlyWithNotes
                + "|" + this.lessonsController.prioritizePt
                + "," + this.lessonsController.showFavoriteLessons
                + "|" + ThemeStore.sectionKey()
                + "|" + (this.viewerController.image == null ? ""
                        : this.viewerController.image.id)
                + "|" + (this.readerController.readerBook == null ? ""
                        : System.identityHashCode(
                                this.readerController.readerBook))
                + "|" + this.socialWebName;
    }

    public void render() {
        // retrato da tela anterior antes de trocar, em TODA
        // troca de tela/contexto: aba, pasta, busca, seleção,
        // ordenação, seção, site, PDF e visualizador. Com o menu
        // fechando, o retrato e a aba nova animam no mesmo
        // relógio da saída dele; em site/PDF/visualizador quem
        // anima é o retrato, sem tocar na superfície viva.
        boolean willAnimate = this.lastTransitionKey != null
                && !currentTransitionKey().equals(this.lastTransitionKey)
                && !this.suppressNextTransition
                && Appearance.transition != Appearance.TRANS_NONE
                && !animationsReduced();
        if (willAnimate) captureTransitionSnapshot();
        renderNow();
        // últimos acessos da tela inicial acompanham toda
        // troca de tela/contexto; sem rodape, tela total
        HomeRecents.recordCurrent(this);
        // transição só com a tela nova já montada por baixo do
        // retrato da anterior: os dois lados andam juntos
        if (this.pendingTransition) {
            this.pendingTransition = false;
            animateContentTransition(this.pendingTransitionDirection,
                    this.pendingTransitionHeavy, this.pendingTransitionSoft);
        }
        // VICTOR 001: rodape ondulado acompanha a tela
        // (some em site/PDF/imagem/tela cheia/selecao e na
        // tela inicial; no estilo atual nao existe)
        WaveMenuBar.sync(this);
    }

    private void renderNow() {
        // em primeiro plano a tela fica acesa (preferência do usuário);
        // o cuidado é segundo plano, tratado no onPause
        getWindow().addFlags(
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        accumulateStudyTime();
        // pilha de navegação: avanço de tela guarda o acesso anterior
        trackNavAdvance();
        // paisagem/retrato travado só na prancheta aberta; sair
        // para lista/outra aba libera, voltar reaplica a escolha
        syncBoardOrientation();
        this.viewerController.clearPreviewsIfClosed();
        if ((this.socialWebOpen || this.readerController.readerOpen || this.viewerController.open) && this.root != null) {
            for (int i = this.root.getChildCount() - 1; i >= 0; i--) {
                Object tag = this.root.getChildAt(i).getTag();
                if ("vc-eye".equals(tag) || "vc-menu".equals(tag) || "vc-home".equals(tag)) {
                    this.root.removeViewAt(i);
                }
            }
        }
        // Transição só na troca de tela/contexto: atualizar a mesma tela
        // (selecionar, baixar, progresso) não anima nem apaga nada.
        // Avançar desliza de um lado, voltar do outro; sub-aba/menu/tema
        // usa um assentamento curto. Sem bloqueador de toque.
        String renderKey = currentRenderKey();
        String transitionKey = currentTransitionKey();
        boolean firstRender = this.lastRenderKey == null;
        int depth = navigationDepth();
        if (this.contentFrame != null && !firstRender
                && !transitionKey.equals(this.lastTransitionKey)) {
            int direction = 0;
            boolean soft = false;
            if (depth > this.lastNavDepth) {
                direction = 1;
            } else if (depth < this.lastNavDepth) {
                direction = -1;
                soft = true; // retorno suave, sem tranco ao sair de menu/tela
            } else if (this.tab != this.lastRenderTab) {
                direction = Integer.compare(menuPosition(this.tab), menuPosition(this.lastRenderTab));
                if (direction == 0) direction = 1;
            } else if (this.colorsController.colorsTopic != this.lastColorsTopic) {
                direction = Integer.compare(this.colorsController.colorsTopic, this.lastColorsTopic);
                soft = true;
            } else {
                soft = true;
            }
            // toda troca anima na transição escolhida, inclusive
            // com o menu fechando (mesmo relógio da saída dele:
            // sem soft, duração única da troca) e para/de site,
            // PDF e visualizador (heavy: só o retrato anima)
            if (!this.suppressNextTransition) {
                this.pendingTransition = true;
                this.pendingTransitionDirection = direction;
                // heavy só quando a tela NOVA é site/PDF/
                // visualizador; voltando deles, a aba nova
                // assenta na pose sob o retrato que sai
                this.pendingTransitionHeavy = this.socialWebOpen
                        || this.readerController.readerOpen
                        || this.viewerController.open;
                this.pendingTransitionSoft = soft
                        && this.menuFrames.isEmpty();
            }
        }
        this.suppressNextTransition = false;
        this.lastTransitionKey = transitionKey;
        this.lastRenderHeavy = this.socialWebOpen
                || this.readerController.readerOpen
                || this.viewerController.open;
        this.lastNavDepth = depth;
        this.lastColorsTopic = this.colorsController.colorsTopic;
        boolean sameScreen = renderKey.equals(this.lastRenderKey);
        // posição de rolagem por contexto de tela: voltar de pasta,
        // imagem, site ou outra aba retorna onde o usuário parou,
        // sem recomeçar do início (antes só o Perfil lembrava)
        if (this.currentScrollView != null && this.lastRenderKey != null
                && this.currentScrollView.getHeight() > 0
                && this.scrollRestorePendingY < 0) {
            int y = this.currentScrollView.getScrollY();
            this.scrollByKey.put(this.lastRenderKey, y);
            while (this.scrollByKey.size() > 64) {
                java.util.Iterator<String> it = this.scrollByKey.keySet().iterator();
                if (!it.hasNext()) break;
                it.next(); it.remove();
            }
            if (this.lastWasProfileScreen) this.profileScrollY = y;
        }
        this.lastRenderKey = renderKey;
        if (sameScreen) {
            if (this.scrollRestorePendingY >= 0) {
                // restauração ainda não aplicada: mantém o destino,
                // não o topo provisório da tela recém-montada
                this.pendingScrollY = this.scrollRestorePendingY;
            } else if (this.currentScrollView != null && this.pendingScrollY < 0) {
                this.pendingScrollY = this.currentScrollView.getScrollY();
            }
        } else {
            Integer savedY = this.scrollByKey.get(renderKey);
            this.pendingScrollY = savedY != null ? savedY
                    : (this.tab == TAB_PROFILE && !this.socialWebOpen && !this.trashOpen
                            ? this.profileScrollY : -1);
        }
        // Grades (Livros/Pastas/Imagens/pasta): memoriza onde o usuário
        // parou, por contexto (pasta/busca/ordenação). Abrir o leitor de
        // PDF ou o visualizador troca a tela, mas ao fechar a grade volta
        // para a mesma posição em vez de recomeçar do início. Na mesma
        // tela continua valendo o pending (restaura sem piscada).
        int[] capturedGrid = captureCurrentGridScroll();
        if (capturedGrid != null) {
            if (sameScreen && !this.suppressGridRestore) {
                this.pendingGridPos = capturedGrid[0];
                this.pendingGridTop = capturedGrid[1];
            } else {
                this.pendingGridPos = -1;
            }
        } else if (this.currentGridView != null && sameScreen
                && !this.suppressGridRestore) {
            // grade ainda sem layout (restauração pendente): não
            // sobrescrever a posição salva com o topo provisório
            int[] saved = this.gridScrollByKey.get(this.currentGridKey);
            this.pendingGridPos = saved == null ? -1 : saved[0];
            this.pendingGridTop = saved == null ? 0 : saved[1];
        } else {
            this.pendingGridPos = -1;
        }
        this.suppressGridRestore = false;
        // prancheta: seleção/modo conectar sobrevivem ao render
        if (this.boardOpen && this.tab == 2 && this.boardView != null) {
            this.boardSelectedItemId = this.boardView.selected == null ? null : this.boardView.selected.id;
            this.boardConnectModeSaved = this.boardView.connectMode;
        }
        this.lastRenderTab = this.tab;
        this.lastRenderTopic = this.currentTopic;
        this.lastWasProfileScreen = this.tab == TAB_PROFILE && !this.socialWebOpen
                && !this.trashOpen && this.currentTopic == null;
        this.currentScrollView = null;
        this.currentGridView = null;
        this.currentGridKey = null;
        if (!this.socialWebOpen) cancelScrollCollect();
        if (this.socialWebOpen && this.socialWebView != null) {
            showSocialBrowser();
            return;
        }
        if (this.readerController.readerOpen && this.readerController.readerBook != null) {
            if (this.readerController.readerBuilt) {
                return;
            }
            showBookReader();
            return;
        }
        if (this.viewerController.open && this.viewerController.image != null) {
            showViewer();
            return;
        }
        if (this.trashOpen) {
            tabsController.showTrashScreen();
            return;
        }
        if (this.currentTopic != null) {
            showFolderDetail();
            return;
        }
        int i = this.tab;
        if (i == 0) {
            showImagesTab();
            return;
        }
        if (i == 2) {
            showBoardTab();
            return;
        }
        if (i == 3) {
            showBooksTab();
            return;
        }
        if (i == TAB_LESSONS) {
            showLessonsTab();
            return;
        }
        if (i == TAB_PERSPECTIVE) {
            tabsController.showPerspectiveTab();
        } else if (i == TAB_INSPIRATION) {
            tabsController.showInspirationTab();
        } else if (i == TAB_HISTORY) {
            tabsController.showHistoryTab();
        } else if (i == TAB_HELP) {
            tabsController.showHelpTab();
        } else if (i == TAB_BACKUP) {
            showBackupTab();
        } else if (i == TAB_THEME_STORE) {
            ThemeStore.showTab(this);
        } else if (i == TAB_PROFILE) {
            showProfileTab();
        } else if (i == 5) {
            colorsController.showColorsTab();
        } else {
            showFoldersTab();
        }
    }

    private int pendingScrollY = -1;

    /** Chave do contexto da grade atual: trocar de pasta de PDFs, de
     *  busca ou de ordenação é outro contexto e não herda a posição. */
    String gridScrollKey() {
        String q = this.query == null ? "" : this.query.trim().toLowerCase(Locale.ROOT);
        if (this.currentTopic != null) {
            return "pasta:" + this.currentTopic.id + "|sort:" + this.imageSortMode;
        }
        if (this.tab == TAB_BOOKS) {
            String folder = this.store == null || this.store.booksFolderUri == null
                    ? "" : this.store.booksFolderUri;
            return "livros:" + folder + "|q:" + q + "|sort:" + this.readerController.bookSortMode;
        }
        if (this.tab == TAB_FOLDERS) {
            return "pastas|q:" + q + "|sort:" + this.sortMode;
        }
        if (this.tab == TAB_IMAGES) {
            return "imagens|q:" + q + "|notas:" + this.onlyWithNotes;
        }
        return "tab:" + this.tab;
    }

    private void rememberGridScroll(String key, int pos, int top) {
        if (key == null) return;
        this.gridScrollByKey.put(key, new int[]{pos, top});
        while (this.gridScrollByKey.size() > 96) {
            java.util.Iterator<String> it = this.gridScrollByKey.keySet().iterator();
            if (!it.hasNext()) break;
            it.next();
            it.remove();
        }
    }

    /** Salva a posição da grade atual agora (abrir pasta/imagem/
     *  livro e qualquer render): voltar retorna onde o usuário
     *  parou. Não captura com restauração pendente nem grade sem
     *  layout — o topo provisório não sobrescreve a posição real.
     *  Retorna {posição, deslocamento} ou null se não capturou. */
    int[] captureCurrentGridScroll() {
        if (this.currentGridView == null || this.currentGridKey == null
                || this.gridRestorePending
                || this.currentGridView.getHeight() == 0
                || this.currentGridView.getChildCount() == 0) {
            return null;
        }
        android.view.View firstChild = this.currentGridView.getChildAt(0);
        int pos = this.currentGridView.getFirstVisiblePosition();
        // setSelectionFromTop soma o paddingTop de novo: guardar o
        // deslocamento sem o inset do cabeçalho, senão a grade
        // volta deslocada e o topo "pula" a cada retorno
        int top = (firstChild == null ? 0 : firstChild.getTop())
                - this.currentGridView.getPaddingTop();
        rememberGridScroll(this.currentGridKey, pos, top);
        return new int[]{pos, top};
    }

    /** Âncora do item clicado: voltar rola até ele. */
    void captureGridAnchor(String itemId) {
        if (itemId == null || this.currentGridKey == null) return;
        this.gridAnchorByKey.put(this.currentGridKey, itemId);
        this.gridAnchorIndexByKey.put(this.currentGridKey,
                anchorIndex(this.currentGridKey, itemId));
        while (this.gridAnchorByKey.size() > 96) {
            java.util.Iterator<String> it = this.gridAnchorByKey.keySet().iterator();
            if (!it.hasNext()) break;
            it.next(); it.remove();
        }
    }

    /** Índice atual do item âncora neste contexto, ou -1. */
    private int anchorIndex(String key, String itemId) {
        if (key == null || itemId == null) return -1;
        if (key.startsWith("pastas")) {
            for (int i = 0; i < this.filteredTopics.size(); i++) {
                Store.Topic t = this.filteredTopics.get(i);
                if (t != null && itemId.equals(t.id)) return i;
            }
        } else if (key.startsWith("imagens")) {
            for (int i = 0; i < this.filteredImages.size(); i++) {
                ImageRef r = this.filteredImages.get(i);
                if (r != null && r.item != null && itemId.equals(r.item.id)) return i;
            }
        } else if (key.startsWith("pasta:") && this.currentTopic != null) {
            java.util.List refs = folderImageRefs(this.currentTopic);
            for (int i = 0; i < refs.size(); i++) {
                ImageRef r = (ImageRef) refs.get(i);
                if (r != null && r.item != null && itemId.equals(r.item.id)) return i;
            }
        } else if (key.startsWith("livros:")) {
            java.util.List<Store.Book> books = this.readerController.filteredBooks;
            for (int i = 0; i < books.size(); i++) {
                Store.Book b = books.get(i);
                if (b != null && itemId.equals(b.id)) return i;
            }
        }
        return -1;
    }

    /** Assinatura visual/estrutural: tema, aparência, fonte, cores,
     *  acessibilidade, largura/altura e tela cheia. Mudou => tela
     *  retida não serve, reconstrói. Dados (perfil, busca, paletas)
     *  ficam fora daqui: o refresh ao revelar atualiza no lugar. */
    String retainedSignatureCore(String extra) {
        return Appearance.shape + "," + Appearance.iconStyle + ":"
                + Appearance.installedIconPackId + ","
                + Appearance.font + ":" + Appearance.installedFontId + ","
                + Appearance.folder + ","
                + Appearance.backdrop + "," + Appearance.backdropBlurLevel
                + "," + Appearance.tabIconPercent
                + "," + Appearance.recentIconPercent
                + "," + Appearance.saturationPercent
                + "|" + Ui.BG + "," + Ui.SURFACE + "," + Ui.SURFACE_ALT
                + "," + Ui.ACCENT + "," + Ui.TEXT + "," + Ui.TEXT_DIM
                + "," + Ui.ACCENT_TEXT + "," + Ui.SELECT + "," + Ui.SEARCH_BG
                + "|" + getResources().getDisplayMetrics().widthPixels
                + "," + getResources().getDisplayMetrics().heightPixels
                + "," + getResources().getConfiguration().fontScale
                + "," + folderColumns() + "," + imageColumns() + "," + bookColumns()
                + "|" + accessibilityOn() + "|" + this.appFullscreen
                + "|" + this.themePhotoActive + "," + this.themePhotoBlur
                + "|" + extra;
    }

    /** Assinatura com identidade do perfil (nome/foto do cabeçalho):
     *  Pastas/Imagens/pasta/Livros reconstruem se ela mudar.
     *  Perfil/Aulas/Cores usam a core e remendam o avatar do
     *  cabeçalho no refresh, sem reconstruir por digitar o nome. */
    /** Remenda o avatar do cabeçalho (inicial + foto) de uma tela
     *  retida revelada, sem reconstruir a tela. */
    void refreshRetainedHeaderAvatar(android.view.View root) {
        if (root == null || this.store == null) return;
        android.view.View header = findViewWithTag(root,
                HeaderScreenLayout.HEADER_TAG);
        if (!(header instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup bar = (android.view.ViewGroup) header;
        for (int i = 0; i < bar.getChildCount(); i++) {
            android.view.View child = bar.getChildAt(i);
            if (!(child instanceof android.widget.FrameLayout)) continue;
            android.widget.FrameLayout avatar =
                    (android.widget.FrameLayout) child;
            // avatar antigo (ex.: mascote de perfil removido)
            // sem inicial+foto: remonta so com a foto comum
            boolean hasPhoto = false;
            for (int j = 0; j < avatar.getChildCount(); j++) {
                if (avatar.getChildAt(j) instanceof android.widget.ImageView) {
                    hasPhoto = true;
                }
            }
            if (!hasPhoto) {
                ProfileTab.fillAvatar(this, avatar, 18.0f);
                return;
            }
            android.widget.TextView initial = null;
            android.widget.ImageView photo = null;
            for (int j = 0; j < avatar.getChildCount(); j++) {
                android.view.View v = avatar.getChildAt(j);
                if (v instanceof android.widget.ImageView) {
                    photo = (android.widget.ImageView) v;
                } else if (v instanceof android.widget.TextView) {
                    initial = (android.widget.TextView) v;
                }
            }
            if (initial == null || photo == null) return;
            String name = this.store.profileName == null ? ""
                    : this.store.profileName.trim();
            initial.setText(name.isEmpty() ? "?"
                    : name.substring(0, 1).toUpperCase(Locale.ROOT));
            loadProfilePhotoInto(photo, initial);
            return;
        }
    }

    private android.view.View findViewWithTag(android.view.View v, Object tag) {
        if (v == null) return null;
        if (tag != null && tag.equals(v.getTag())) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View found = findViewWithTag(g.getChildAt(i), tag);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** onHide das telas com campo de texto: solta foco e teclado
     *  ao esconder, senão o teclado ficaria sobre a próxima aba e
     *  o foco voltaria sozinho ao revelar. O texto digitado fica
     *  na vista retida (rascunho não se perde). */
    Runnable retainedFocusHider(final android.view.View root) {
        return () -> {
            android.view.View focused = root == null ? null : root.findFocus();
            if (focused == null) return;
            focused.clearFocus();
            try {
                InputMethodManager imm = (InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
                }
            } catch (Exception ignored) { }
        };
    }

    /** Revela a tela viva retida, se a assinatura confere. A vista
     *  é a MESMA de antes: rolagem, seleção e estado intactos,
     *  revelação instantânea, sem reconstruir nem restaurar. */
    boolean revealRetained(String key, String signature) {
        RetainedScreen s = this.retainedScreens.remove(key);
        if (s == null || !s.reusableFor(signature)) {
            if (s != null) {
                s.runOnHide();
                if (s.root.getParent() instanceof android.view.ViewGroup) {
                    ((android.view.ViewGroup) s.root.getParent()).removeView(s.root);
                }
            }
            return false;
        }
        this.retainedScreens.put(key, s); // LRU: revelar renova
        // outras telas retidas só somem (continuam anexadas e
        // vivas); telas não retidas saem de vez
        for (int i = this.contentFrame.getChildCount() - 1; i >= 0; i--) {
            android.view.View child = this.contentFrame.getChildAt(i);
            if (child == s.root) continue;
            Object childTag = child.getTag();
            if (isRetainedRoot(child)
                    || (childTag instanceof String
                            && ((String) childTag)
                                    .startsWith("vc-social:"))) {
                // frame de site fica anexado e oculto igual ao
                // clearContentFrame: desanexar o WebView trazia
                // o quadro branco ao voltar ao site
                if (child.getVisibility() == android.view.View.VISIBLE) {
                    RetainedScreen hidden = retainedForRoot(child);
                    if (hidden != null) hidden.runOnHide();
                }
                child.setVisibility(android.view.View.GONE);
            } else {
                this.contentFrame.removeViewAt(i);
            }
        }
        if (s.root.getParent() != this.contentFrame) {
            if (s.root.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) s.root.getParent()).removeView(s.root);
            }
            this.contentFrame.addView(s.root);
        }
        s.root.setAlpha(1.0f);
        s.root.setTranslationX(0.0f);
        s.root.setTranslationY(0.0f);
        this.currentRetainedKey = key;
        this.currentGridView = s.grid;
        this.currentGridKey = s.grid == null ? null : gridScrollKey();
        this.currentScrollView = s.scroll;
        if ("pastas".equals(key)) {
            this.folderAdapter = s.adapter;
            this.folderEmpty = s.empty;
        } else if ("imagens".equals(key)) {
            this.imageAdapter = s.adapter;
            this.imageEmpty = s.empty;
        } else if (key.startsWith("pasta:")) {
            this.folderDetailAdapter = s.adapter;
        } else if ("livros".equals(key)) {
            this.readerController.bookAdapter = s.adapter;
            this.readerController.bookEmpty = s.empty;
        }
        // refresh ANTES de revelar (ponteiros já apontam para esta
        // tela): dado novo entra no mesmo quadro, sem piscar a
        // versão velha nem reconstruir; rolagem/estado intactos
        if (s.refresh != null) s.refresh.run();
        s.root.setVisibility(android.view.View.VISIBLE);
        // rolagem já está onde parou: nada de restauração pendente
        // vazando para a próxima montagem
        this.pendingScrollY = -1;
        this.scrollRestorePendingY = -1;
        return true;
    }

    /** Retém a tela recém-montada para o próximo retorno. */
    void retainScreen(String key, String signature, android.view.View root,
            GridView grid, BaseAdapter adapter, TextView empty,
            ScrollView scroll, Runnable refresh) {
        retainScreen(key, signature, root, grid, adapter, empty,
                scroll, refresh, null);
    }

    void retainScreen(String key, String signature, android.view.View root,
            GridView grid, BaseAdapter adapter, TextView empty,
            ScrollView scroll, Runnable refresh, Runnable onHide) {
        RetainedScreen old = this.retainedScreens.remove(key);
        if (old != null && old.root != root) {
            old.runOnHide();
            if (old.root.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) old.root.getParent()).removeView(old.root);
            }
        }
        this.retainedScreens.put(key, new RetainedScreen(
                root, signature, grid, adapter, empty, scroll, refresh, onHide));
        this.currentRetainedKey = key;
        // memória limitada: acima do teto, despeja a pasta aberta
        // menos recente (abas fixas e a atual nunca saem daqui)
        String evict;
        while ((evict = RetainedScreen.evictionCandidate(
                new java.util.ArrayList<>(this.retainedScreens.keySet()),
                this.currentRetainedKey, RETAINED_MAX)) != null) {
            RetainedScreen evicted = this.retainedScreens.remove(evict);
            if (evicted == null) break;
            evicted.runOnHide();
            if (evicted.root.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) evicted.root.getParent())
                        .removeView(evicted.root);
            }
        }
    }

    long profilePhotoStamp() {
        try {
            java.io.File f = this.store.profilePhotoFile();
            return f.exists() ? f.lastModified() + f.length() : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private boolean isRetainedRoot(android.view.View v) {
        return retainedForRoot(v) != null;
    }

    private RetainedScreen retainedForRoot(android.view.View v) {
        for (RetainedScreen r : this.retainedScreens.values()) {
            if (r.root == v) return r;
        }
        return null;
    }

    /** Limpa a área de conteúdo SEM destruir telas retidas: elas
     *  ficam anexadas e ocultas, com rolagem/estado intactos.
     *  Substitui contentFrame.removeAllViews() em todo o app. */
    void clearContentFrame() {
        this.currentRetainedKey = null;
        for (int i = this.contentFrame.getChildCount() - 1; i >= 0; i--) {
            android.view.View child = this.contentFrame.getChildAt(i);
            Object tag = child.getTag();
            if (isRetainedRoot(child)
                    || (tag instanceof String
                            && ((String) tag).startsWith("vc-social:"))) {
                // tela viva e frame de aba de site ficam anexados e
                // ocultos: WebView não desanexa/reanexa (quadro branco)
                if (child.getVisibility() == android.view.View.VISIBLE) {
                    RetainedScreen hidden = retainedForRoot(child);
                    if (hidden != null) hidden.runOnHide();
                }
                child.setVisibility(android.view.View.GONE);
            } else {
                this.contentFrame.removeViewAt(i);
            }
        }
    }

    /** Pressão de memória / dados restaurados: solta as telas
     *  retidas que não estão na tela. */
    void dropRetainedScreens(boolean keepCurrent) {
        java.util.Iterator<java.util.Map.Entry<String, RetainedScreen>> it =
                this.retainedScreens.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, RetainedScreen> e = it.next();
            if (keepCurrent && e.getKey().equals(this.currentRetainedKey)) continue;
            if (e.getValue().root.getVisibility() == android.view.View.VISIBLE
                    && e.getValue().root.getParent() == this.contentFrame) continue;
            e.getValue().runOnHide();
            if (e.getValue().root.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) e.getValue().root.getParent())
                        .removeView(e.getValue().root);
            }
            it.remove();
        }
    }

    /** Fecha overlay (visualizador) sem render: ponteiros voltam
     *  para a tela viva que ficou embaixo. */
    void restoreRetainedPointers() {
        RetainedScreen s = this.currentRetainedKey == null ? null
                : this.retainedScreens.get(this.currentRetainedKey);
        if (s == null) return;
        this.currentGridView = s.grid;
        this.currentGridKey = s.grid == null ? null : gridScrollKey();
        this.currentScrollView = s.scroll;
        if ("pastas".equals(this.currentRetainedKey)) {
            this.folderAdapter = s.adapter; this.folderEmpty = s.empty;
        } else if ("imagens".equals(this.currentRetainedKey)) {
            this.imageAdapter = s.adapter; this.imageEmpty = s.empty;
        } else if (this.currentRetainedKey.startsWith("pasta:")) {
            this.folderDetailAdapter = s.adapter;
        } else if ("livros".equals(this.currentRetainedKey)) {
            this.readerController.bookAdapter = s.adapter;
            this.readerController.bookEmpty = s.empty;
        }
        if (s.refresh != null) s.refresh.run();
    }

    void registerGrid(GridView gridView) {
        this.currentGridView = gridView;
        this.currentGridKey = gridScrollKey();
        final String key = this.currentGridKey;
        // Tela viva retida é o caminho normal de retorno: a grade
        // nunca foi destruída, a rolagem já está onde parou.
        // registerGrid só roda em montagem nova (primeira vez,
        // tema/estado mudou): aí posiciona uma vez, visível, sem
        // grade invisível nem tentativas agendadas — esse
        // mecanismo causava tela vazia/desfocada por segundos.
        int pos = this.pendingGridPos;
        int top = this.pendingGridTop;
        if (pos < 0) {
            int[] saved = this.gridScrollByKey.get(key);
            if (saved != null) {
                pos = saved[0];
                top = saved[1];
            }
        }
        this.pendingGridPos = -1;
        this.gridRestorePending = false;
        gridView.setAlpha(1.0f);
        gridView.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int state) { }
            @Override public void onScroll(AbsListView v, int first, int visible, int total) {
                if (v.getHeight() == 0 || visible == 0) return;
                android.view.View child = v.getChildAt(0);
                int t = (child == null ? 0 : child.getTop()) - v.getPaddingTop();
                rememberGridScroll(key, first, t);
            }
        });
        if (pos > 0 || (pos == 0 && top < 0)) {
            final int restorePos = pos;
            final int restoreTop = top;
            gridView.setSelectionFromTop(restorePos, restoreTop);
            // uma reafirmação pós-layout, visível e instantânea
            gridView.post(() -> {
                if (currentGridView == gridView
                        && gridView.getFirstVisiblePosition() == 0
                        && restorePos > 0) {
                    gridView.setSelectionFromTop(restorePos, restoreTop);
                }
            });
        }
    }

    void renderPreservingScroll() {
        ScrollView scrollView = this.currentScrollView;
        // guarda a posição e aplica ANTES da nova tela aparecer: sem piscada
        this.pendingScrollY = scrollView == null ? -1 : scrollView.getScrollY();
        render();
        if (this.currentScrollView == null) this.pendingScrollY = -1;
    }

    /** Descarta a rolagem pendente (seção da loja nasce no topo). */
    void consumePendingScroll() {
        this.pendingScrollY = -1;
        this.scrollRestorePendingY = -1;
    }

    void applyPendingScroll(ScrollView scrollView) {
        final int y = this.pendingScrollY;
        this.pendingScrollY = -1; // consome: não vaza para a próxima tela
        this.scrollRestorePendingY = -1;
        if (y <= 0) return;
        // visível e instantâneo: nada de nascer invisível esperando
        // pre-draw (tela vazia). ScrollView aceita scrollTo antes
        // do layout e o mantém ao medir.
        scrollView.setAlpha(1.0f);
        scrollView.scrollTo(0, y);
        scrollView.post(() -> {
            if (currentScrollView == scrollView && scrollView.getScrollY() == 0) {
                scrollView.scrollTo(0, y);
            }
        });
    }

    /** Fundo desfocado da tela atual de verdade: raiz inteira
     *  (foto/estampa de fundo, tema e layout vigentes), sem o menu
     *  nem a splash por cima. Antes capturava só o conteúdo, e a
     *  foto de fundo sumia do desfoque. */
    Bitmap captureBlurredBackdrop() {
        if (this.root == null) return null;
        java.util.List<View> excluded = new java.util.ArrayList<>();
        for (MainMenuViews.MenuFrame f : this.menuFrames) {
            if (f.overlay != null) excluded.add(f.overlay);
        }
        excluded.add(this.splashView);
        return BlurUtil.captureBlurredExcluding(this.root, Ui.BG,
                excluded.toArray(new View[0]));
    }

    /** Fundo da abertura: mesma raiz atual, mas COM o menu em tela
     *  cheia vigente dentro (é ele que aparece ao tocar em
     *  Iniciar) e só a splash fora — sem piscar o app antes. */
    Bitmap captureSplashBackdrop() {
        if (this.root == null) return null;
        return BlurUtil.captureBlurredExcluding(this.root, Ui.BG,
                this.splashView);
    }

    /** Monta já, atrás da splash opaca, o menu atual que a escolha
     *  vai revelar — assentado, sem animação de entrada e fora da
     *  acessibilidade até a splash sair. */
    void prepareHomeMenuBehindSplash() {
        // a tela inicial atual (capa/perfil + ultimos acessos)
        // ja nasce montada atras da splash opaca: o fundo
        // desfocado captura ela de verdade, sem piscar antes
        this.homeMenuShownOnOpen = false;
        openHomeMenuOnce();
        this.menuSettledOnce = false;
        if (this.contentFrame != null) {
            this.contentFrame.setPadding(0, 0, 0, 0);
        }
    }

    void recycleMenuBlur() {
        if (this.mainMenuBlurBitmap != null) {
            try { this.mainMenuBlurBitmap.recycle(); } catch (Exception ignored) { }
            this.mainMenuBlurBitmap = null;
        }
    }

    /** Foto do tema valendo na tela: ativa e carregou. Se o arquivo
     *  sumiu/corrompeu, volta o fundo opaco normal (sem véu sobre o
     *  fundo da janela deixando a tela cinza e o texto ilegível). */
    boolean themePhotoOn() { return UiChrome.themePhotoOn(this); }

    android.graphics.drawable.Drawable screenBg() { return UiChrome.screenBg(this); }

    android.graphics.drawable.Drawable monoGradient(int base, int cornerDp) {
        return ThemeApplier.monoGradient(this, base, cornerDp);
    }

    android.graphics.drawable.Drawable monoGradientExact(int base, int cornerDp) {
        return ThemeApplier.monoGradientExact(this, base, cornerDp);
    }

    android.graphics.drawable.Drawable glassGradient(int base, int cornerDp, int alpha) {
        return ThemeApplier.glassGradient(this, base, cornerDp, alpha);
    }

    void applySavedTheme() {
        Appearance.load(this); // estampa salva entra na conta do contraste
        int[] photo = ThemeApplier.applySaved(this);
        this.themePhotoActive = photo[0] != 0;
        this.themePhotoBlur = photo[1];
        // um nível de desfoque só: imagem ativa manda na barra do
        // Fundo (migra o borrão antigo do tema por foto sem salto)
        Appearance.load(this);
        if (this.themePhotoActive
                && Appearance.backdropBlurLevel != this.themePhotoBlur) {
            Appearance.setBackdropBlurLevel(this.themePhotoBlur);
            Appearance.save(this);
        }
    }

    void refreshFloatingThemeSurfaces() {
        ThemeApplier.refreshFloating(this);
        // VICTOR 001 acompanha tema/tamanho na hora
        WaveMenuBar.sync(this);
    }

    void saveTheme(String bg, String surface, String accent) {
        ThemeApplier.saveColorTheme(this, bg, surface, accent);
        Appearance.load(this);
        applySavedTheme();
        applyThemePhotoBackground();
        refreshFloatingThemeSurfaces();
    }

    public android.graphics.drawable.Drawable roundedBg(int i, int i2) { return UiChrome.roundedBg(this, i, i2); }
    android.graphics.drawable.Drawable actionButtonBg(int fill, int baseRadiusDp, boolean selected) {
        return UiChrome.actionButtonBg(this, fill, baseRadiusDp, selected);
    }

    private void saveDenseColumns(String str, int i) {
        SocialBrowser.saveDenseColumns(this, str, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /** Flush completo e síncrono: estudo pendente, página do leitor e
     *  save agrupado — usado antes de exportar (local/Drive/pasta) e no
     *  fim do onPause, para nenhum backup sair atrasado nem perder o
     *  trecho final se o processo morrer em segundo plano. */
    public boolean flushAllPendingSaves() {
        return flushAllPendingSaves(true);
    }

    /** force=false: so grava (serializa+fsync na UI) se algo
     *  mudou desde a ultima gravacao — o onPause chamava duas
     *  vezes e pagava o banco inteiro em dobro a cada pausa. */
    boolean flushAllPendingSaves(boolean force) {
        if (this.store == null || this.restoringBackup) return false;
        accumulateStudyTime();
        if (this.studyUnsaved) this.store.markDirty();
        this.studyUnsaved = false;
        if (this.readerController != null && this.readerController.readerOpen
                && this.readerController.readerBook != null
                && this.readerController.readerBook.lastPage
                        != this.readerController.readerPage) {
            this.readerController.readerBook.lastPage = this.readerController.readerPage;
            this.store.markDirty();
        }
        if (!force && !this.store.isDirty()) return true;
        return this.store.saveNow();
    }

    public void saveStoreAsyncCoalesced() {
        if (this.restoringBackup) return;
        synchronized (this.store) {
            if (this.savePending) {
                return;
            }
            this.savePending = true;
            this.ioPool.execute(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m126x12bb06b4();
                }
            });
        }
    }



    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r4v0 */
    /* JADX WARN: Type inference failed for: r4v1, types: [java.util.List<java.lang.String[]>] */
    /* JADX WARN: Type inference failed for: r4v11 */
    /* JADX WARN: Type inference failed for: r4v17 */
    /* JADX WARN: Type inference failed for: r4v2 */
    /* JADX WARN: Type inference failed for: r4v5 */
    List<String[]> scanImageTree(Uri uri) { return ImportController.scanImageTree(this, uri); }


    /* JADX WARN: Code restructure failed: missing block: B:123:0x01ce, code lost:
    
        if (r10 != null) goto L102;
     */
    /* JADX WARN: Code restructure failed: missing block: B:65:0x020e, code lost:
    
        if (r10 != null) goto L102;
     */
    /* JADX WARN: Code restructure failed: missing block: B:66:0x0210, code lost:
    
        r10.close();
     */
    /* JADX WARN: Code restructure failed: missing block: B:67:0x0213, code lost:
    
        r4 = r7.iterator();
     */
    /* JADX WARN: Code restructure failed: missing block: B:69:0x021b, code lost:
    
        if (r4.hasNext() == false) goto L158;
     */
    /* JADX WARN: Code restructure failed: missing block: B:70:0x021d, code lost:
    
        r3.push((java.lang.String[]) r4.next());
     */
    /* JADX WARN: Code restructure failed: missing block: B:72:0x0227, code lost:
    
        r9 = r2;
        r18 = false;
        r2 = r21;
        r5 = r22;
        r8 = r23;
        r7 = r24;
        r6 = r25;
        r4 = 0;
     */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:65:0x020e  */
    /* JADX WARN: Removed duplicated region for block: B:75:0x0207 A[SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r4v0 */
    /* JADX WARN: Type inference failed for: r4v1, types: [java.util.List<com.victor.victorcria.MainActivity$ViewHolders.ScannedBook>] */
    /* JADX WARN: Type inference failed for: r4v10 */
    /* JADX WARN: Type inference failed for: r4v11 */
    /* JADX WARN: Type inference failed for: r4v12 */
    /* JADX WARN: Type inference failed for: r4v13 */
    /* JADX WARN: Type inference failed for: r4v14 */
    /* JADX WARN: Type inference failed for: r4v2 */
    /* JADX WARN: Type inference failed for: r4v6 */
    /* JADX WARN: Type inference failed for: r4v8 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    /** Varre a pasta de PDFs (incl. subpastas), sem limite de quantidade. */

    void scheduleBreakAlarms() { StudyController.scheduleBreakAlarms(this); }


    private void scheduleDenseVerify(final int i, final String str) {
        SocialBrowser.scheduleDenseVerify(this, i, str);
    }

    private int screenHeightDp() {
        return Math.round(getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density);
    }

    LinearLayout screenLayout() { return UiChrome.screenLayout(this); }

    int screenWidthDp() {
        return Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
    }


    LinearLayout searchRow(String str, final Runnable runnable, final Consumer<String> consumer) { return UiChrome.searchRow(this, str, runnable, consumer); }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: sendSelectionToBoard, reason: merged with bridge method [inline-methods] */


    void setDenseColumns(int i, boolean z) {
        SocialBrowser.setDenseColumns(this, i, z);
    }


    boolean shouldReloadAfterPopup() {
        return SocialBrowser.shouldReloadAfterPopup(this);
    }


    void showBoardChooser(LinearLayout linearLayout) {
        ScrollView scrollView = BoardViews.chooser(this, linearLayout,
                () -> promptName("Nova prancheta", "",
                        name -> openBoard(this.store.addBoard(name))));
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
    }

    void showBoardHelp() {
        BoardViews.help(this);
    }

    /** Importar imagens das pastas do app para a prancheta: pergunta a pasta, depois as imagens. */
    void askFolderToImportToBoard(Store.Board board) { BoardController.askFolderToImportToBoard(this, board); }

    void askImagesToImportToBoard(Store.Board board, Store.Topic topic) { BoardController.askImagesToImportToBoard(this, board, topic); }

    void askImagesListToImportToBoard(Store.Board board, Store.Topic topic, java.util.List<Store.ImageItem> images, String title) { BoardController.askImagesListToImportToBoard(this, board, topic, images, title); }


    /** Fundo de popup na cor do tema, suave e arredondado. */
    android.graphics.drawable.Drawable popupBg() { return UiChrome.popupBg(this); }

    void prepareDialogWindow(AlertDialog dialog) { UiChrome.prepareDialogWindow(this, dialog); }

    /** Builder de diálogo já com o visual do app (arredondado, cor do tema). */
    AlertDialog.Builder themedDialog() { return UiChrome.themedDialog(this); }

    void stylePopup(AlertDialog dialog) { UiChrome.stylePopup(this, dialog); }

    /** Botão + da prancheta: de onde adicionar imagens. */
    void askAddImageSource(Store.Board board) { BoardController.askAddImageSource(this, board); }

    Store.Board pendingBoardImport;
    Store.Board pendingPinterestBoard;
    java.util.Set<String> pendingPinterestBeforeIds;

    void pickImagesForBoard(Store.Board board) { BoardController.pickImagesForBoard(this, board); }

    void askPinterestForBoard(Store.Board board) { BoardController.askPinterestForBoard(this, board); }

    void downloadPinterestToBoard(Store.Board board, String url) { BoardController.downloadPinterestToBoard(this, board, url); }

    void askSavedSiteForBoard(Store.Board board) { BoardController.askSavedSiteForBoard(this, board); }

    void importPhoneImagesToBoard(Store.Board board, java.util.List<android.net.Uri> uris) { BoardController.importPhoneImagesToBoard(this, board, uris); }

    void showBoardTab() { BoardController.showBoardTab(this); }


    /** Histórico de links: fontes das imagens baixadas, separadas por tipo. */


    /** Classifica o tipo da imagem pelo nome da pasta e pela URL. */



    void showBreakPrompt(final Store.Board board) { StudyController.showBreakPrompt(this, board); }


    public void showBreakReminderCard(boolean z) { StudyController.showBreakReminderCard(this, z); }



    void showDenseIndicator(int i) {
        SocialBrowser.showDenseIndicator(this, i);
    }

    void showDenseNativeGrid() {
        SocialBrowser.showDenseNativeGrid(this);
    }

    void showDensePreview(final NetUtil.WebImage webImage) {
        SocialBrowser.showDensePreview(this, webImage);
    }

    java.util.Set<String> currentTopicImageIds() {
        java.util.Set<String> ids = new java.util.HashSet<>();
        if (this.currentTopic != null) {
            for (Store.ImageItem img : this.currentTopic.images) ids.add(img.id);
        }
        return ids;
    }


    private void showFolderDetail() {
        FolderDetailViews.showFolderDetail(this);
    }

    void updateSendButton() {
        FolderDetailViews.updateSendButton(this);
    }

    private void showFoldersTab() {
        FolderImageTabs.showFoldersTab(this);
    }

    private void showImagesTab() {
        FolderImageTabs.showImagesTab(this);
    }


    void showPauseDoneCard() { StudyController.showPauseDoneCard(this); }






    /** Menu da articulação: janela popup embaixo, móvel (arrastar pelo título), com X para fechar. */



    /**
     * Busca online a paleta do kit em sites do fabricante e de vendas:
     * traz quantidade, tons (hex encontrados nas páginas) e nomes/numerações
     * citados, e oferece salvar na roda de cores (offline depois de salvo).
     */


    /**
     * Tabela gerada de 800 cores ordenada por famílias de tons:
     * 39 colunas de matiz (vermelhos, laranjas, amarelos, verdes, azuis,
     * roxos, rosas...) + 1 coluna de neutros (branco→preto), 20 tons por
     * coluna descendo do claro/pastel ao escuro/saturado. A referência do
     * Victor tinha 240; aqui completamos até 800 mantendo a disposição
     * em colunas por família, como na tabela impressa.
     */

    /** Ordena cores por família de tom (matiz) e, dentro dela, claro→escuro; neutros por último. */


    /** Tabela numerada + simulador de mistura/sobreposição (Paletas do usuário). */



    /** Aplica contraste/brilho/saturação dos deslizadores a uma cor da prévia. */

    /** Soma de pigmento das camadas, pesada pela intensidade de cada uma. */

    /** Sobreposição sequencial sobre papel branco: a ordem importa,
     *  camada de cima domina mais; intensidade vira força da camada. */










    boolean driveBusy = false;
    int pendingExportScope = BackupUtil.SCOPE_ALL;
    boolean pendingExportLeve = false;

    /** Aba Backup: local (completo/leve/pasta do celular/restaurar) + nuvem Drive. */
    private void showBackupTab() {
        clearContentFrame();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(dp(16), dp(8), dp(16), dp(32));
        content.addView(text("💾  Backup", 24.0f, Ui.TEXT, true));
        content.addView(text("Tudo num lugar só. Os mesmos botões continuam no Perfil — aqui é a casa oficial do backup, local e em nuvem.", 13.0f, Ui.TEXT_DIM, false));
        BackupViews.addSection(this, content);
        DriveViews.addSection(this, content);
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
    }


    private void showProfileTab() {
        ProfileTab.showProfileTab(this);
    }

    void showSocialBrowser() {
        SocialBrowser.showSocialBrowser(this);
    }

    void showSocialMenu() {
        SocialBrowser.showSocialMenu(this);
    }

    public void showSocialPopup(final WebView webView) {
        SocialBrowser.showSocialPopup(this, webView);
    }


    private void showViewer() {
        this.viewerController.show();
    }

    public void showWebImagePicker(final List<NetUtil.WebImage> list) {
        SocialBrowser.showWebImagePicker(this, list);
    }

    Button smallIconButton(String str, boolean z) { return UiChrome.smallIconButton(this, str, z); }

    /* JADX INFO: Access modifiers changed from: private */
    public void snapMiniPlayerToEdge() {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.miniPlayerView.getLayoutParams();
        int max = Math.max(0, this.root.getWidth() - this.miniPlayerView.getWidth());
        int i = layoutParams.leftMargin;
        if (layoutParams.leftMargin < dp(56)) {
            i = dp(8);
        } else if (max - layoutParams.leftMargin < dp(56)) {
            i = Math.max(0, max - dp(8));
        }
        int i2 = layoutParams.leftMargin;
        final int clampInt = MathUtil.clampInt(i, 0, max);
        if (clampInt == i2) {
            MiniPlayerController.persistPosition(this);
            return;
        }
        this.miniPlayerView.animate().cancel();
        this.miniPlayerView.setTranslationX(0.0f);
        this.miniPlayerView.animate().translationX(clampInt - i2).setDuration(Motion.duration(320L)).withEndAction(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m247x783a4475(clampInt);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void m169x123547fa(int i) { StudyController.m169x123547fa(this, i); }


    LinearLayout socialLinkRow(final Store.SocialLink socialLink) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(dp(12), dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(8);
        linearLayout.setLayoutParams(layoutParams);
        // ícone real do site (favicon em cache, offline depois de
        // baixado); sem ícone válido fica a letra, como antes
        linearLayout.addView(SiteFavicons.badgeView(
                this, socialLink.url, socialLink.name, 44));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(dp(12), 0, dp(TAB_LESSONS), 0);
        TextView text2 = text(socialLink.name, 17.0f, Ui.TEXT, true);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text2);
        TextView text3 = text(socialLink.url, 12.0f, Ui.TEXT_DIM, false);
        text3.setSingleLine(true);
        text3.setEllipsize(TextUtils.TruncateAt.END);
        text3.setPadding(0, dp(2), 0, 0);
        linearLayout2.addView(text3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button smallIconButton = smallIconButton("↗", true);
        smallIconButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m249lambda$socialLinkRow$210$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.addView(smallIconButton);
        Button smallIconButton2 = smallIconButton("✎", true);
        smallIconButton2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m250lambda$socialLinkRow$211$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.addView(smallIconButton2);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m251lambda$socialLinkRow$212$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() {
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m252lambda$socialLinkRow$213$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        return linearLayout;
    }

    private WebChromeClient socialWebChromeClient(boolean z) {
        return SocialBrowser.socialWebChromeClient(this, z);
    }

    private WebViewClient socialWebViewClient(final boolean z) {
        return SocialBrowser.socialWebViewClient(this, z);
    }

    private WebViewClient socialWebViewClient(final boolean z, final SocialTab tab) {
        return SocialBrowser.socialWebViewClient(this, z, tab);
    }

    void startFolderImagesImport() { ImportController.startFolderImagesImport(this); }



    void startPinterestImport(String str) { ImportController.startPinterestImport(this, str); }



    /* JADX INFO: Access modifiers changed from: private */


    LinearLayout studyItemRow(final Store.StudyItem studyItem, final int i) { return StudyController.studyItemRow(this, studyItem, i); }


    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r13v1, types: [android.view.View, android.widget.LinearLayout] */
    /* JADX WARN: Type inference failed for: r1v0, types: [android.widget.LinearLayout] */
    /* JADX WARN: Type inference failed for: r2v0 */
    /* JADX WARN: Type inference failed for: r2v1, types: [int] */
    /* JADX WARN: Type inference failed for: r2v2, types: [android.view.View, android.widget.HorizontalScrollView] */
    /* JADX WARN: Type inference failed for: r2v6 */
    /* JADX WARN: Type inference failed for: r3v4, types: [android.view.View, android.widget.LinearLayout] */
    /* JADX WARN: Type inference failed for: r4v1, types: [android.view.View, android.widget.LinearLayout] */
    /** Botão olho: tela cheia em todas as telas do app (esconde abas e barras do sistema). */
    /** Barras do sistema sempre ocultas, conteúdo até a área da câmera. */
    private void applySystemBars() {
        getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN,
                android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // diálogo/teclado/seletor podem trazer as barras de volta
        if (hasFocus) applySystemBars();
    }

    void toggleAppFullscreen() {
        this.appFullscreen = !this.appFullscreen;
        if (!this.appFullscreen && this.root != null) {
            for (int i = this.root.getChildCount() - 1; i >= 0; i--) {
                Object tag = this.root.getChildAt(i).getTag();
                if ("vc-eye".equals(tag) || "vc-menu".equals(tag) || "vc-home".equals(tag)) {
                    this.root.removeViewAt(i);
                }
            }
        }
        if (this.root != null) this.root.setPadding(0, 0, 0, 0);
        // As barras do sistema ficam sempre ocultas (app em 100% da tela);
        // o olho só esconde/mostra o cabeçalho. Antes, desligar o olho
        // limpava os LAYOUT_* e o conteúdo pulava/redimensionava.
        applySystemBars();
        if (this.appFullscreen) {
            toast("Tela cheia ligada. Toque no olho de novo para voltar.");
        }
        render();
    }

    LinearLayout tabsHeader() { return UiChrome.tabsHeader(this); }

    /** Confirmação de saída com o mascote escolhido. */
    void confirmExit() {
        ProfileTab.confirmExit(this);
    }

    @Override
    public void onBackPressed() {
        // NUNCA o voltar padrao da Activity: ele fecha o app em qualquer
        // tela interna (pasta aberta, prancheta, livro, site,
        // lixeira, cores...). O gesto de voltar do sistema e o
        // predictive back chamam onBackPressed/callback direto,
        // sem passar pelo dispatchKeyEvent — era o "app fecha ao
        // sair da pasta" do vídeo. Todo voltar passa por handleBack.
        handleBack();
    }

    /** Único caminho do voltar (tecla, gesto e predictive back):
     *  fecha a camada mais interna; na tela principal pergunta
     *  antes de sair. Retorna sempre true (consumido).
     *  O mesmo aperto pode chegar por vários caminhos (tecla,
     *  callback preditivo e onBackPressed): o BackGuard garante
     *  um único voltar por aperto — sem ele, o segundo disparo
     *  caía na tela principal logo após sair da pasta e abria a
     *  confirmação de saída por cima do render (fechamento/crash
     *  ao voltar da pasta no aparelho do usuário). */
    boolean handleBack() {
        if (!this.backGuard.onSystemBack(android.os.SystemClock.uptimeMillis())) {
            return true; // duplicata do mesmo aperto
        }
        return doHandleBack();
    }

    /** Foto da tela atual para a pilha de navegação. */
    NavStack.Entry navEntryNow() {
        // normalizada: prancheta so conta na aba Prancheta aberta
        // e topico de cores so na aba Cores — estado velho de
        // outra aba gerava niveis duplicados que o voltar
        // consumia sem mudanca visivel
        boolean boardHere = this.tab == TAB_BOARD && this.boardOpen
                && this.currentBoard != null;
        return new NavStack.Entry(this.tab,
                this.currentTopic == null ? null : this.currentTopic.id,
                boardHere ? this.currentBoard.id : null,
                boardHere, this.trashOpen,
                this.tab == TAB_COLORS
                        ? this.colorsController.colorsTopic : 0);
    }

    String navKeyNow() { return navEntryNow().key(); }

    /** Registra o avanço de tela: o acesso anterior entra na
     *  pilha para o voltar retornar exatamente a ele. Chamado
     *  pelo render quando a tela muda; retrocesso marca
     *  suppressNavPush para não empilhar a tela da qual saiu. */
    void trackNavAdvance() {
        NavStack.Entry now = navEntryNow();
        if (this.lastNavEntry != null && !this.suppressNavPush
                && !this.splashShowing) {
            this.navStack.push(this.lastNavEntry, now);
        }
        this.suppressNavPush = false;
        this.lastNavEntry = now;
        this.navStack.dropSameAs(now);
    }

    /** Retrocesso hierárquico único dos botões ‹ internos e das
     *  ações "Voltar…" do submenu: vai ao pai SEM empilhar a tela
     *  de origem (empilhar era o ping-pong: voltar retornava à
     *  pasta/prancheta/lixeira que o ‹ tinha fechado). A pilha
     *  continua valendo para o acesso anterior ao pai. */
    void hierarchicalBack(Runnable toParent) {
        this.suppressNavPush = true;
        if (toParent != null) toParent.run();
        this.navStack.hierarchicalBackTo(navEntryNow());
        this.lastNavEntry = navEntryNow();
    }

    /** Troca de aba não carrega busca: query/openMenus de uma aba
     *  vazavam para as outras (filtro fantasma + voltar comendo
     *  aperto) e o teclado ficava sobre a aba nova. */
    void clearSearchState() {
        this.query = "";
        this.openMenus.clear();
        this.focusSearchPending = false;
        hideKeyboard();
    }

    void hideKeyboard() {
        try {
            android.view.View focused = getCurrentFocus();
            if (focused != null) focused.clearFocus();
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null && this.root != null) {
                imm.hideSoftInputFromWindow(
                        this.root.getWindowToken(), 0);
            }
        } catch (Exception ignored) { }
    }

    /** Abrir busca pela ação do submenu: monta a linha já com
     *  foco e teclado (antes abria sem foco e o usuário tinha
     *  que tocar no campo). Tela retida revelada: acha o campo
     *  já montado pela tag. */
    void openSearch(String key) {
        this.openMenus.add(key);
        this.focusSearchPending = true;
        render();
        if (this.contentFrame != null) {
            this.contentFrame.post(this::focusPendingSearchField);
        }
    }

    void focusPendingSearchField() {
        if (!this.focusSearchPending || this.contentFrame == null) return;
        android.view.View field = findViewWithTag(
                this.contentFrame, "vc-search");
        if (field == null) return;
        this.focusSearchPending = false;
        field.requestFocus();
        try {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(field,
                        InputMethodManager.SHOW_IMPLICIT);
            }
        } catch (Exception ignored) { }
    }

    /** Girar/fechar menu de imediato: cancela o animador do
     *  conteúdo e desfaz o recuo — sem isso o conteúdo ficava
     *  recuado/esmaecido atrás de menu nenhum. */
    void resetContentAfterMenuClose() {
        this.transitionSeq++;
        if (this.contentFrame != null) {
            TransitionAnim.cancelPending(this.contentFrame);
            resetContentTransform();
        }
        clearTransitionSnapshot();
        this.transitionAnimating = false;
    }

    /** Um nível de retrocesso entre telas: restaura o acesso
     *  anterior da pilha (aba/pasta/prancheta/lixeira/cores),
     *  com a tela viva retida e a rolagem onde parou. */
    private boolean popNavStack() {
        NavStack.Entry prev = this.navStack.pop();
        if (prev == null) return false;
        // so a entrada-raiz (unica na pilha) e a base: Perfil
        // empilhado ao avancar continua sendo acesso anterior
        // comum, restaurado como tela
        if ((prev.isMenu() || (prev.tab == TAB_PROFILE
                && prev.topicId == null && prev.boardId == null
                && !prev.trashOpen)) && this.navStack.isEmpty()) {
            // acesso anterior era a raiz: voltar retorna a nova
            // tela inicial sustentada (hero), um nivel — nao ao
            // menu antigo nem direto a confirmacao de saida, que
            // so aparece voltando a partir do hero-base. O estado
            // de detalhe (lixeira/pasta/prancheta) limpa ANTES:
            // sem isso ele ficava aberto atras do hero e o
            // proximo voltar pedia saida em vez de retornar
            this.suppressNavPush = true;
            this.exitSelection();
            this.reorderImagesMode = false;
            this.reorderFoldersMode = false;
            this.appFullscreen = false;
            this.boardFullscreen = false;
            this.trashOpen = false;
            this.currentTopic = null;
            this.boardOpen = false;
            this.tab = TAB_PROFILE;
            render();
            showStartHubBase();
            return true;
        }
        this.suppressNavPush = true;
        this.exitSelection();
        this.reorderImagesMode = false;
        this.reorderFoldersMode = false;
        this.appFullscreen = false;
        this.boardFullscreen = false;
        this.tab = prev.tab;
        this.currentTopic = null;
        if (prev.topicId != null) {
            for (Store.Topic t : this.store.topics) {
                if (prev.topicId.equals(t.id)) {
                    this.currentTopic = t;
                    break;
                }
            }
            if (this.currentTopic == null) this.tab = TAB_FOLDERS;
        }
        if (prev.boardId == null) this.currentBoard = null;
        if (prev.boardId != null) {
            for (Store.Board b : this.store.boards) {
                if (prev.boardId.equals(b.id)) {
                    this.currentBoard = b;
                    break;
                }
            }
        }
        this.boardOpen = prev.boardOpen && this.currentBoard != null
                && this.store.boards.contains(this.currentBoard);
        this.trashOpen = prev.trashOpen;
        this.colorsController.colorsTopic = prev.colorsTopic;
        render();
        return true;
    }

    private boolean doHandleBack() {
        if (this.splashShowing) {
            // painel aberto desce um nivel ao hero; no hero vale
            // o modo da tela inicial (abertura nao age atras dela,
            // camada retorna ao acesso anterior, base confirma a
            // saida) — nunca age atras da tela inicial
            if (this.startBackAction != null) {
                this.startBackAction.run();
            }
            return true;
        }
        // camada visual mais interna primeiro, um nível por aperto:
        // pop-up de notas/junção (acima do menu, inclusive quando
        // aberto pelo submenu STAY) -> menu -> site/leitor/
        // visualizador -> modos da tela (reorganizar/seleção/tela
        // cheia) -> busca -> seção da loja -> pilha de telas.
        // Antes a busca vinha antes do visualizador/reorganizar/
        // tela cheia e comia o aperto de quem estava por cima.
        if (this.notesPopup != null && this.notesPopup.isShowing()) {
            this.notesPopup.dismiss();
            return true;
        }
        if (this.tabsController.jointPopup != null
                && this.tabsController.jointPopup.isShowing()) {
            this.tabsController.jointPopup.dismiss();
            return true;
        }
        if (this.mainMenuOverlay != null) {
            MainMenuViews.backMenuLevel(this);
            return true;
        }
        if (this.socialPopupClosing) {
            return true;
        }
        if (this.socialPopupOverlay != null) {
            WebView webView2 = this.socialPopupWebView;
            if (webView2 == null || !webView2.canGoBack()) {
                closeSocialPopup(shouldReloadAfterPopup());
            } else {
                this.socialPopupWebView.goBack();
            }
            return true;
        }
        if (this.socialWebOpen && this.socialWebView != null) {
            if (this.socialWebView.canGoBack()) {
                cancelScrollCollect(false);
                this.socialWebView.goBack();
            } else {
                closeSocialBrowser();
            }
            return true;
        }
        if (this.readerController.readerOpen) {
            closeReader();
            return true;
        }
        if (this.viewerController.open) {
            closeViewerAnimated();
            return true;
        }
        if (this.reorderImagesMode || this.reorderFoldersMode) {
            finishReorder();
            return true;
        }
        if (this.selectionMode) {
            exitSelection();
            render();
            return true;
        }
        // tela cheia: um modo por voltar, e só o que está valendo
        // nesta tela (pasta/lixeira têm cabeçalho próprio: flag
        // velha ali é limpa sem consumir o aperto)
        int fsTarget = MenuNavigation.fullscreenBackTarget(
                this.appFullscreen, this.boardFullscreen,
                this.tab == TAB_BOARD && this.boardOpen,
                this.currentTopic == null && !this.trashOpen);
        if (fsTarget != 0) {
            if (fsTarget == 2) this.boardFullscreen = false;
            else this.appFullscreen = false;
            render();
            return true;
        }
        this.boardFullscreen = false;
        this.appFullscreen = false;
        // busca aberta pelo submenu: voltar recolhe a busca e
        // retorna ao submenu (acesso anterior), não ao conteúdo
        if (!this.openMenus.isEmpty() && this.currentTopic == null
                && !this.trashOpen) {
            clearSearchState();
            this.refreshFilteredTopics();
            this.refreshFilteredImages();
            this.readerController.refreshFilteredBooks();
            render();
            showTabSubmenu();
            return true;
        }
        // seção aberta da Loja de temas: voltar retorna à lista
        // de funções da aba (um nível), sem sair da loja
        if (this.tab == TAB_THEME_STORE && ThemeStore.hasOpenSection()) {
            ThemeStore.backToSectionList(this);
            return true;
        }
        if (this.trashOpen) {
            if (popNavStack()) return true;
            hierarchicalBack(() -> {
                this.trashOpen = false;
                this.tab = TAB_PROFILE;
                render();
            });
            return true;
        }
        // entre telas: voltar sempre ao acesso anterior da pilha
        // (aba anterior, pasta, prancheta, lixeira, tópico), um
        // nível por aperto — nunca pula direto nem fecha
        if (popNavStack()) return true;
        if (this.currentTopic != null) {
            hierarchicalBack(() -> {
                this.currentTopic = null;
                this.tab = TAB_FOLDERS;
                render();
            });
            return true;
        }
        if (this.tab == TAB_BOARD && this.boardOpen) {
            hierarchicalBack(() -> {
                this.boardOpen = false;
                render();
            });
            return true;
        }
        if (this.tab == TAB_COLORS && this.colorsController.colorsTopic > 0) {
            hierarchicalBack(() -> {
                this.colorsController.colorsTopic = 0;
                render();
            });
            return true;
        }
        // raiz das telas: voltar de uma aba redireciona a nova
        // tela inicial sustentada (hero + painel de abas),
        // nunca ao menu antigo nem direto a confirmacao de
        // saida — ela so aparece voltando a partir do hero-base
        showStartHubBase();
        return true;
    }

    /** Menu ☰ estilo Telegram: gaveta com todas as abas; tocar abre a aba em tela cheia. */


    private java.util.List<Integer> menuOrder() {
        return MainMenuViews.menuOrder(this);
    }

    private void closeMainMenuImmediately() {
        MainMenuViews.closeMainMenuImmediately(this);
    }

    private void closeMainMenuAnimated(Runnable after) {
        MainMenuViews.closeMainMenuAnimated(this, after);
    }

    /** Menu antigo em tela cheia: so camada interna (reordenar
     *  abas/acoes), nao mais o padrao de navegacao. */
    void showMainMenu() {
        MainMenuViews.showMainMenu(this);
    }

    /** Voltar da raiz: hero da nova tela inicial como base;
     *  voltar dele pede a confirmacao de saida. */
    void showStartHubBase() {
        if (!this.splashShowing
                && MenuChromePolicy.waveFooter(
                        Appearance.menuStyle)) {
            this.waveReverseTab = this.tab;
        }
        SplashScreen.showHub(this, this.root, this.store,
                StartScreenPolicy.MODE_HUB_BASE, false);
    }

    void onMenuStayDialogClosed() {
        MainMenuViews.onMenuStayDialogClosed(this);
    }

    /** ☰/⋮ da aba: pop-up só com as funções da tela em uso
     *  (sem cascata de abas; casinha no fim do popup). */
    void showTabSubmenu() {
        MainMenuViews.showTabSubmenu(this);
    }

    /** Ao abrir o app (depois da abertura), cai na tela inicial:
     *  capa e foto de perfil como no exemplo, últimos acessos
     *  (limite de 4), sem menu no rodape. Uma vez so
     *  por abertura. */
    void openHomeMenuOnce() {
        if (this.homeMenuShownOnOpen) {
            // ja montada atras da splash: nada a remontar
            return;
        }
        this.homeMenuShownOnOpen = true;
        goHome();
    }

    /** Escolha na nova tela inicial: entra na aba atras da
     *  abertura opaca (a saida dela revela a aba assentada, sem
     *  piscar), com a home como raiz da pilha — voltar da aba
     *  retorna a ela, um nivel. expandSubmenu abre o submenu da
     *  aba selecionada logo depois da saida da abertura. */
    /** Prévia VICTOR 001 do mesmo jeito que abrir a aba:
     *  monta a PRÓPRIA tela da aba atrás da tela inicial
     *  (mesmo caminho de abertura: busca limpa, sem pasta,
     *  prancheta na lista, loja na lista de seções) e
     *  fotografa a tela inteira para recortar/escalar no
     *  espaço da capa. Nada de resumo montado. Recentes e
     *  pilha não registram com a tela inicial aberta, e
     *  confirmar a aba revela esta mesma tela viva. Com
     *  site/PDF abertos atrás do hub, estaciona a
     *  superfície viva retida só para a foto e restaura
     *  em seguida (página/rolagem/página do PDF intactas);
     *  só imagem/seleção abertas caem no último retrato. */
    /** Estaciona site/PDF abertos atrás do hub só para
     *  fotografar a prévia: a superfície viva fica retida e
     *  oculta (WebView não desanexa, página/rolagem intactas;
     *  PDF reabre na mesma página) e é restaurada logo depois
     *  da foto. Era por isso que, voltando dos links, as
     *  prévias sumiam e só a dos sites salvos aparecia: com o
     *  site aberto atrás, a prévia devolvia null para todas
     *  as abas sem retrato guardado. */
    private static final class ParkedHeavy {
        boolean social;
        boolean reader;
        int tab;
        Store.Topic topic;
        boolean trash;
        boolean boardOpen;
    }

    private ParkedHeavy parkHeavyForPreview() {
        ParkedHeavy parked = new ParkedHeavy();
        parked.social = this.socialWebOpen;
        parked.reader = this.readerController.readerOpen;
        parked.tab = this.tab;
        parked.topic = this.currentTopic;
        parked.trash = this.trashOpen;
        parked.boardOpen = this.boardOpen;
        if (parked.social) {
            SocialBrowser.rememberSocialPage(this);
            this.socialWebOpen = false;
        }
        if (parked.reader) {
            this.readerController.readerOpen = false;
        }
        return parked;
    }

    private void restoreParkedHeavy(ParkedHeavy parked) {
        if (parked == null || (!parked.social && !parked.reader)) {
            return;
        }
        this.tab = parked.tab;
        this.currentTopic = parked.topic;
        this.trashOpen = parked.trash;
        this.boardOpen = parked.boardOpen;
        this.socialWebOpen = parked.social;
        if (parked.reader) {
            this.readerController.readerOpen = true;
            // força remontar o leitor na mesma página atrás
            // do hub (readerBuilt=true faria o render sair
            // sem revelar o leitor de volta)
            this.readerController.readerBuilt = false;
        }
        this.suppressNextTransition = true;
        render();
    }

    Bitmap liveTabPreviewSnapshot(int tabIndex) {
        if (!this.splashShowing || this.contentFrame == null
                || this.contentFrame.getWidth() <= 0
                || this.contentFrame.getHeight() <= 0
                || this.viewerController.open
                || this.selectionMode
                || this.reorderImagesMode
                || this.reorderFoldersMode) {
            return null;
        }
        ParkedHeavy parked = parkHeavyForPreview();
        try {
            if (parked.social || parked.reader
                    || this.tab != tabIndex
                    || this.currentTopic != null
                    || this.trashOpen) {
                this.suppressNextTransition = true;
                this.clearSearchState();
                this.trashOpen = false;
                this.exitSelection();
                this.reorderImagesMode = false;
                this.reorderFoldersMode = false;
                if (tabIndex == TAB_THEME_STORE) {
                    ThemeStore.resetSection();
                }
                this.tab = tabIndex;
                this.currentTopic = null;
                if (tabIndex == TAB_BOARD) {
                    this.boardOpen = false;
                }
                render();
            }
            return drawContentFrameSnapshot();
        } finally {
            restoreParkedHeavy(parked);
        }
    }

    /** Segunda foto da mesma tela viva, depois que as
     *  miniaturas carregaram: a prévia troca o retrato
     *  sem remontar nada. Com site/PDF atrás do hub,
     *  estaciona de novo só para a foto. */
    Bitmap recaptureLiveTabPreview(int tabIndex) {
        if (!this.splashShowing
                || this.viewerController.open
                || this.selectionMode
                || this.contentFrame == null
                || this.contentFrame.getWidth() <= 0) {
            return null;
        }
        ParkedHeavy parked = parkHeavyForPreview();
        try {
            if (parked.social || parked.reader
                    || this.tab != tabIndex
                    || this.currentTopic != null
                    || this.trashOpen) {
                this.suppressNextTransition = true;
                this.trashOpen = false;
                this.tab = tabIndex;
                this.currentTopic = null;
                if (tabIndex == TAB_BOARD) {
                    this.boardOpen = false;
                }
                render();
            }
            return drawContentFrameSnapshot();
        } finally {
            restoreParkedHeavy(parked);
        }
    }

    private Bitmap drawContentFrameSnapshot() {
        try {
            int w = this.contentFrame.getWidth();
            int h = this.contentFrame.getHeight();
            // mesmo respiro do rodapé de quando a aba abre,
            // para o retrato ser a tela como ela fica aberta
            int pad = this.contentFrame.getPaddingBottom();
            int wantPad = MenuChromePolicy.waveFooter(
                    Appearance.menuStyle)
                    ? dp(MenuChromePolicy.waveBarHeightDp(
                            Design.navIconDp(true,
                                    Appearance.navIconPercent)))
                    : pad;
            if (pad != wantPad) {
                this.contentFrame.setPadding(0, 0, 0, wantPad);
            }
            this.contentFrame.measure(
                    View.MeasureSpec.makeMeasureSpec(w,
                            View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h,
                            View.MeasureSpec.EXACTLY));
            this.contentFrame.layout(
                    this.contentFrame.getLeft(),
                    this.contentFrame.getTop(),
                    this.contentFrame.getLeft() + w,
                    this.contentFrame.getTop() + h);
            int bw = 720;
            int bh = Math.max(1, Math.round(bw * (float) h / w));
            Bitmap bmp = Bitmap.createBitmap(bw, bh,
                    Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.scale((float) bw / w, (float) bh / h);
            this.contentFrame.draw(c);
            if (pad != wantPad) {
                this.contentFrame.setPadding(0, 0, 0, pad);
                this.contentFrame.requestLayout();
            }
            return bmp;
        } catch (Exception ignored) {
            return null;
        }
    }

    /** Cancelar a prévia (casinha): a tela atrás da tela
     *  inicial volta a ser o Perfil, como antes de
     *  pré-visualizar qualquer aba. */
    void restoreHomeBehindPreview() {
        if (!this.splashShowing || this.socialWebOpen
                || this.readerController.readerOpen
                || this.viewerController.open) return;
        if (this.tab == TAB_PROFILE && this.currentTopic == null
                && !this.trashOpen) return;
        this.suppressNextTransition = true;
        this.clearSearchState();
        this.trashOpen = false;
        this.tab = TAB_PROFILE;
        this.currentTopic = null;
        render();
    }

    void enterFromStartScreen(int tabIndex, boolean expandSubmenu) {
        this.homeMenuShownOnOpen = true;
        if (tabIndex == TAB_PROFILE) {
            goHome();
        } else {
            MainMenuViews.goTabFromBar(this, tabIndex);
        }
        if (expandSubmenu && this.root != null) {
            this.root.postDelayed(() -> {
                if (!this.splashShowing) showTabSubmenu();
            }, Motion.delay(Motion.TAB_BASE_MS));
        }
    }

    /** Tela inicial = aba Perfil redesenhada (capa + foto +
     *  últimos acessos), com a pilha reescrita para ela ser a
     *  raiz: voltar de qualquer aba retorna aqui, um nível. */
    void goHome() {
        this.suppressNavPush = true;
        this.navStack.resetToHome(TAB_PROFILE);
        this.clearSearchState();
        this.appFullscreen = false;
        this.boardFullscreen = false;
        if (this.viewerController.open) {
            this.viewerController.dismissOverlay();
        }
        if (this.readerController.readerOpen) {
            this.readerController.closeReaderForNavigation();
        }
        this.trashOpen = false;
        this.exitSelection();
        this.reorderImagesMode = false;
        this.reorderFoldersMode = false;
        if (this.socialWebOpen) {
            this.socialReturnTab = TAB_PROFILE;
            this.socialReturnTopic = null;
            this.socialReturnBoardOpen = false;
            SocialBrowser.closeSocialBrowser(this);
            return;
        }
        this.tab = TAB_PROFILE;
        this.currentTopic = null;
        render();
    }

    /** Loja de temas como aba própria: entra nela sem perder a
     *  seção aberta (retorno de seletor/download) e sem tocar na
     *  página do site — com site aberto, quem chamou só avisa e a
     *  página continua congelada onde parou. */
    void openThemeStoreTab() {
        if (this.socialWebOpen) return;
        if (this.viewerController.open) {
            this.viewerController.dismissOverlay();
        }
        if (this.readerController.readerOpen) {
            this.readerController.closeReaderForNavigation();
        }
        this.trashOpen = false;
        this.exitSelection();
        this.reorderImagesMode = false;
        this.reorderFoldersMode = false;
        clearSearchState();
        this.appFullscreen = false;
        this.boardFullscreen = false;
        this.tab = TAB_THEME_STORE;
        this.currentTopic = null;
        render();
    }

    /** Cor personalizada: matiz, saturação e exposição, com prévia ao vivo. */
    private void showCustomTheme() {
        ThemeDialogs.showCustomTheme(this);
    }


    // ---------- Tema por foto ----------
    // A foto escolhida vira o fundo do app (nítida ou desfocada, com
    // barra de nível do borrão) e as cores do tema são derivadas dela.
    // A foto é copiada para dentro do app (theme-photo.img), o nível de
    // desfoque fica nas preferências e os dois entram no backup de
    // todos os dados (prefs.json + theme-photo.img).

    /** Diálogo do tema por foto: prévia, nítida/desfocada e borrão. */
    void showPhotoTheme() {
        ThemeDialogs.showPhotoTheme(this);
    }

    void pickThemePhotoFromPhone() { ThemePhotoController.pickThemePhotoFromPhone(this); }


    void askFolderForThemePhoto() { ThemePhotoController.askFolderForThemePhoto(this); }


    private void askImageForThemePhoto(Store.Topic topic) { ThemePhotoController.askImageForThemePhoto(this, topic); }


    /** Aplica: deriva fundo/superfície/destaque da foto e salva tudo. */
    void applyPhotoTheme(final int blur) { ThemePhotoController.applyPhotoTheme(this, blur); }


    void removePhotoTheme() { ThemePhotoController.removePhotoTheme(this); }


    private void applyThemePhotoBackground() { ThemePhotoController.applyThemePhotoBackground(this); }


    /* JADX INFO: Access modifiers changed from: private */
    public TextView text(String str, float f, int i, boolean z) { return UiChrome.text(this, str, f, i, z); }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }

    void toggleDenseGrid() {
        SocialBrowser.toggleDenseGrid(this);
    }

    void trackGridTouch(GridView gridView) {
        gridView.setOnTouchListener(new View.OnTouchListener() {
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.this.m264lambda$trackGridTouch$7$comvictorvictorcriaMainActivity(view, motionEvent);
            }
        });
    }





    /* JADX INFO: Access modifiers changed from: private */
    public void updateBoardToolbar() {
        BoardViews.updateToolbar(this, this.boardView, this.boardNotesButton,
                this.boardRemoveButton, this.boardConnectButton);
    }

    /** Quadro de mescla: cor resultante, HEX e as cores de origem combinadas. */

    /* JADX INFO: Access modifiers changed from: private */

    void updateDenseHeader() {
        SocialBrowser.updateDenseHeader(this);
    }

    void updateDenseLoadMoreButton() {
        SocialBrowser.updateDenseLoadMoreButton(this);
    }


    public void updateSocialChrome(String str, String str2) {
        SocialBrowser.updateSocialChrome(this, str, str2);
    }

    public void updateSocialPopupTitle(String str, String str2) {
        SocialBrowser.updateSocialPopupTitle(this, str, str2);
    }


    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (keyEvent.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            // consome DOWN e UP: sem isso o Activity rastreia o DOWN
            // e o sistema chama onBackPressed depois do nosso UP,
            // fechando o app logo após voltar uma tela.
            // E um aperto só trata uma vez: se o callback preditivo
            // já tratou no DOWN, o UP não trata de novo (BackGuard).
            if (keyEvent.getAction() == KeyEvent.ACTION_DOWN) {
                // segurar: repetições do mesmo aperto não descem
                // nível nenhum (repeatCount > 0 é o mesmo aperto)
                this.backGuard.onKeyDown(keyEvent.getRepeatCount());
            } else if (keyEvent.getAction() == KeyEvent.ACTION_UP) {
                if (this.backGuard.onKeyUp(android.os.SystemClock.uptimeMillis())) {
                    doHandleBack();
                }
            }
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    /* renamed from: lambda$boardPickerDialog$56$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m33lambda$boardPickerDialog$56$comvictorvictorcriaMainActivity(Consumer consumer, String str) {
        consumer.accept(this.store.addBoard(str));
    }

    /* renamed from: lambda$boardPickerDialog$57$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m34lambda$boardPickerDialog$57$comvictorvictorcriaMainActivity(AlertDialog[] alertDialogArr, final Consumer consumer, View view) {
        AlertDialog alertDialog = alertDialogArr[0];
        if (alertDialog != null) {
            alertDialog.dismiss();
        }
        promptName("Nova prancheta", "", new Consumer() {
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m33lambda$boardPickerDialog$56$comvictorvictorcriaMainActivity(consumer, (String) obj);
            }
        });
    }


    /* renamed from: lambda$buildMiniPlayer$285$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m39lambda$buildMiniPlayer$285$comvictorvictorcriaMainActivity(View view) {
        MiniPlayerViews.skip(this, false);
    }

    /* renamed from: lambda$buildMiniPlayer$286$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m40lambda$buildMiniPlayer$286$comvictorvictorcriaMainActivity(View view) {
        MiniPlayerViews.playPause(this);
    }

    /* renamed from: lambda$buildMiniPlayer$287$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m41lambda$buildMiniPlayer$287$comvictorvictorcriaMainActivity(View view) {
        MiniPlayerViews.skip(this, true);
    }

    /* renamed from: lambda$buildMiniPlayer$288$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m42lambda$buildMiniPlayer$288$comvictorvictorcriaMainActivity(View view) {
        setMiniPlayerCollapsed(true);
    }

    /* renamed from: lambda$buildMiniPlayer$289$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m43lambda$buildMiniPlayer$289$comvictorvictorcriaMainActivity(View view) {
        this.miniPlayerDismissedKey = this.miniPlayerTrackKey;
        MiniPlayerController.hide(this);
    }


    /* renamed from: lambda$confirmDelete$23$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m51lambda$confirmDelete$23$comvictorvictorcriaMainActivity(String str, final Runnable runnable, DialogInterface dialogInterface, int i) {
        themedDialog().setTitle("Excluir definitivamente?").setMessage("Sem volta: não vai para a lixeira e não dá para restaurar depois.").setPositiveButton("Remover".equals(str) ? "Remover de vez" : "Excluir definitivamente", new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                runnable.run();
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }


    boolean m64xb7e48bee(ViewHolders.ImportProgress importProgress) { return ImportController.m64xb7e48bee(this, importProgress); }


    void m65x2c23c44d(NetUtil.PinImage pinImage, Set set, AtomicInteger atomicInteger, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ViewHolders.ImportProgress importProgress, int i, CountDownLatch countDownLatch) { ImportController.m65x2c23c44d(this, pinImage, set, atomicInteger, topic, atomicInteger2, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch); }


    void m66xa062fcac(final Store.Topic topic, NetUtil.PinterestPage pinterestPage, final ViewHolders.ImportProgress importProgress) { ImportController.m66xa062fcac(this, topic, pinterestPage, importProgress); }


    boolean m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(ViewHolders.ImportProgress importProgress) { return ImportController.m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(this, importProgress); }


    void m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(Set set, NetUtil.WebImage webImage, AtomicInteger atomicInteger, String str, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ViewHolders.ImportProgress importProgress, int i, CountDownLatch countDownLatch) { ImportController.m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(this, set, webImage, atomicInteger, str, topic, atomicInteger2, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch); }


    void m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(final Store.Topic topic, List list, final ViewHolders.ImportProgress importProgress, final String str, String str2) { ImportController.m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(this, topic, list, importProgress, str, str2); }



    /* synthetic */ void m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(int[] iArr, Button[] buttonArr) { StudyController.m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(this, iArr, buttonArr); }


    /* synthetic */ void m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(EditText editText, boolean z, int[] iArr, Store.StudyItem studyItem, DialogInterface dialogInterface, int i) { StudyController.m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(this, editText, z, iArr, studyItem, dialogInterface, i); }


    /* synthetic */ void m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(Store.StudyItem studyItem, DialogInterface dialogInterface, int i) { StudyController.m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(this, studyItem, dialogInterface, i); }



    /* renamed from: lambda$extractColors$189$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m77lambda$extractColors$189$comvictorvictorcriaMainActivity(List list) {
        if (list.isEmpty()) {
            toast("Não consegui extrair cores dessa imagem.");
            return;
        }
        this.colorsController.customColors = list;
        this.colorsController.colorsTopic = 0;
        float[] fArr = new float[3];
        Color.colorToHSV(((Integer) list.get(0)).intValue(), fArr);
        this.colorsController.baseHue = fArr[0];
        this.colorsController.baseSat = fArr[1];
        this.colorsController.baseVal = Math.max(0.05f, fArr[2]);
        this.tab = 5;
        this.currentTopic = null;
        render();
        toast("Paleta extraída da imagem. Salve se quiser guardar.");
    }

    /* renamed from: lambda$extractColors$190$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m78lambda$extractColors$190$comvictorvictorcriaMainActivity(Uri uri) {
        List arrayList = new ArrayList();
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i = 1;
            options.inJustDecodeBounds = true;
            InputStream openInputStream = getContentResolver().openInputStream(uri);
            try {
                BitmapFactory.decodeStream(openInputStream, null, options);
                if (openInputStream != null) {
                    openInputStream.close();
                }
                while (true) {
                    int i2 = i * 2;
                    if (Math.max(options.outWidth, options.outHeight) / i2 < 256) {
                        break;
                    } else {
                        i = i2;
                    }
                }
                BitmapFactory.Options options2 = new BitmapFactory.Options();
                options2.inSampleSize = i;
                openInputStream = getContentResolver().openInputStream(uri);
                try {
                    Bitmap decodeStream = BitmapFactory.decodeStream(openInputStream, null, options2);
                    if (openInputStream != null) {
                        openInputStream.close();
                    }
                    if (decodeStream != null) {
                        arrayList = ColorUtil.dominantColors(decodeStream, TAB_PROFILE);
                        decodeStream.recycle();
                    }
                } finally {
                }
            } finally {
            }
        } catch (Exception unused) {
        }
        final List fArrayList = arrayList;
        runOnUiThread(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m77lambda$extractColors$189$comvictorvictorcriaMainActivity(fArrayList);
            }
        });
    }

    void m79lambda$finishImport$299$comvictorvictorcriaMainActivity(Store.Topic topic, DialogInterface dialogInterface, int i) { ImportController.m79lambda$finishImport$299$comvictorvictorcriaMainActivity(this, topic, dialogInterface, i); }


    void m80lambda$finishImport$300$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) { ImportController.m80lambda$finishImport$300$comvictorvictorcriaMainActivity(this, dialogInterface, i); }


    void m81lambda$finishImport$301$comvictorvictorcriaMainActivity(ViewHolders.ImportProgress importProgress, boolean z, int i, final Store.Topic topic, int i2, int i3, String str) { ImportController.m81lambda$finishImport$301$comvictorvictorcriaMainActivity(this, importProgress, z, i, topic, i2, i3, str); }



    /* synthetic */ void m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(String str) { StudyController.m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(this, str); }



    void m91lambda$importImages$72$comvictorvictorcriaMainActivity(Uri uri, Store.Topic topic, AtomicInteger atomicInteger, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, final TextView textView, final int i, CountDownLatch countDownLatch) throws Exception { ImportController.m91lambda$importImages$72$comvictorvictorcriaMainActivity(this, uri, topic, atomicInteger, atomicInteger2, atomicInteger3, textView, i, countDownLatch); }


    void m92lambda$importImages$73$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Topic topic, int i, int i2) { ImportController.m92lambda$importImages$73$comvictorvictorcriaMainActivity(this, alertDialog, topic, i, i2); }


    void m93lambda$importImages$74$comvictorvictorcriaMainActivity(List list, final Store.Topic topic, final TextView textView, final AlertDialog alertDialog) { ImportController.m93lambda$importImages$74$comvictorvictorcriaMainActivity(this, list, topic, textView, alertDialog); }


    void m94x3c2b7c30(ViewHolders.ImportProgress importProgress) { ImportController.m94x3c2b7c30(this, importProgress); }


    /* JADX WARN: Code restructure failed: missing block: B:63:0x015b, code lost:
    
        return;
     */
    void m95xb06ab48f(String[] strArr, java.util.Set set, AtomicInteger dup, Store.Topic topic, AtomicInteger saved, AtomicInteger failed, AtomicInteger progress, ViewHolders.ImportProgress importProgress, int total, CountDownLatch countDownLatch) { ImportController.m95xb06ab48f(this, strArr, set, dup, topic, saved, failed, progress, importProgress, total, countDownLatch); }


    void m96x24a9ecee(Uri uri, final ViewHolders.ImportProgress importProgress, final Store.Topic topic) { ImportController.m96x24a9ecee(this, uri, importProgress, topic); }


    /* renamed from: lambda$importProfilePhoto$123$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m97lambda$importProfilePhoto$123$comvictorvictorcriaMainActivity(boolean z) {
        if (z) {
            toast("Foto de perfil atualizada.");
        } else {
            toast("Não consegui usar essa imagem como foto de perfil.");
        }
        this.tab = TAB_PROFILE;
        render();
    }

    /* renamed from: lambda$importProfilePhoto$124$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m98lambda$importProfilePhoto$124$comvictorvictorcriaMainActivity(Uri uri) {
        // copia com teto + troca atomica: falha nunca apaga a
        // foto antiga nem deixa arquivo gigante/truncado
        File profilePhotoFile = this.store.profilePhotoFile();
        File tmp = new File(profilePhotoFile.getParentFile(),
                "profile-photo.tmp");
        boolean ok = false;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("sem acesso");
            FileUtil.copyLimitedToFile(in, tmp,
                    FileUtil.MAX_IMAGE_BYTES, null);
            ok = tmp.length() > 0
                    && ImageUtil.decodeSampled(tmp, 128) != null;
            if (ok) FileUtil.atomicReplace(tmp, profilePhotoFile);
        } catch (Exception e) {
            ok = false;
        } finally {
            if (tmp.exists()) tmp.delete();
        }
        final boolean fz = ok;
        runOnUiThread(() ->
                m97lambda$importProfilePhoto$123$comvictorvictorcriaMainActivity(fz));
    }


    /* renamed from: lambda$loadProfilePhotoInto$122$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m106x318d2458(File file, final String str, final ImageView imageView, final TextView textView) {
        Bitmap decodeSampled = ImageUtil.decodeSampled(file, THUMB_SIZE);
        if (decodeSampled == null) {
            return;
        }
        this.thumbCache.put(str, decodeSampled);
        runOnUiThread(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadProfilePhotoInto$121(str, imageView, decodeSampled, textView);
            }
        });
    }

    /* renamed from: lambda$loadThumbInto$34$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$loadWebThumbIntoTarget$255$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* synthetic */ void m109x124a1b66(Store.Board board) { StudyController.m109x124a1b66(this, board); }



    /* renamed from: lambda$new$0$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m111lambda$new$0$comvictorvictorcriaMainActivity(List list) {
        refreshMiniPlayer();
    }

    /* renamed from: lambda$openNotes$64$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m112lambda$openNotes$64$comvictorvictorcriaMainActivity(Store.ImageItem imageItem, EditText editText, Runnable runnable, DialogInterface dialogInterface, int i) {
        imageItem.note = editText.getText().toString().trim();
        this.store.save();
        toast(imageItem.hasNote() ? "Nota salva." : "Nota apagada.");
        if (runnable != null) {
            runnable.run();
        }
    }

    /* renamed from: lambda$openNotes$65$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m113lambda$openNotes$65$comvictorvictorcriaMainActivity(Store.ImageItem imageItem, Runnable runnable, DialogInterface dialogInterface, int i) {
        imageItem.note = "";
        this.store.save();
        if (runnable != null) {
            runnable.run();
        }
    }


    /* synthetic */ void m119x20cb6f31(EditText editText, Store.Board board, DialogInterface dialogInterface, int i) { StudyController.m119x20cb6f31(this, editText, board, dialogInterface, i); }



    /* renamed from: lambda$saveStoreAsyncCoalesced$108$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m126x12bb06b4() {
        synchronized (this.store) {
            this.savePending = false;
            this.store.save();
        }
    }

    /* renamed from: lambda$savedPaletteRow$185$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m127lambda$savedPaletteRow$185$comvictorvictorcriaMainActivity(Store.Palette palette, DialogInterface dialogInterface, int i) {
        this.store.palettes.remove(palette);
        this.store.save();
        render();
        toast("Paleta excluída.");
    }

    /* renamed from: lambda$savedPaletteRow$186$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m128lambda$savedPaletteRow$186$comvictorvictorcriaMainActivity(final Store.Palette palette, View view) {
        themedDialog().setTitle("Excluir paleta?").setMessage("\"" + palette.name + "\" será apagada.").setPositiveButton("Excluir", new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m127lambda$savedPaletteRow$185$comvictorvictorcriaMainActivity(palette, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$savedPaletteRow$187$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m129lambda$savedPaletteRow$187$comvictorvictorcriaMainActivity(Store.Palette palette, View view) {
        ArrayList arrayList = new ArrayList();
        Iterator<String> it = palette.colors.iterator();
        while (it.hasNext()) {
            try {
                arrayList.add(Integer.valueOf(Color.parseColor(it.next())));
            } catch (Exception unused) {
            }
        }
        if (arrayList.isEmpty()) {
            return;
        }
        this.colorsController.customColors = arrayList;
        float[] fArr = new float[3];
        Color.colorToHSV(((Integer) arrayList.get(0)).intValue(), fArr);
        this.colorsController.baseHue = fArr[0];
        this.colorsController.baseSat = fArr[1];
        this.colorsController.baseVal = Math.max(0.05f, fArr[2]);
        this.colorsController.colorsTopic = 0;
        render();
        toast("Paleta \"" + palette.name + "\" carregada. Toque numa cor para copiar.");
    }


    /* renamed from: lambda$showBoardChooser$159$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m139lambda$showBoardChooser$159$comvictorvictorcriaMainActivity(String str) {
        openBoard(this.store.addBoard(str));
    }

    /* renamed from: lambda$showBoardChooser$160$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m140lambda$showBoardChooser$160$comvictorvictorcriaMainActivity(View view) {
        promptName("Nova prancheta", "", new Consumer() {
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m139lambda$showBoardChooser$159$comvictorvictorcriaMainActivity((String) obj);
            }
        });
    }


    /* synthetic */ void m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(Store.Board board, DialogInterface dialogInterface, int i) { StudyController.m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(this, board, dialogInterface, i); }


    /* synthetic */ void m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, int i, View view) { StudyController.m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(this, alertDialog, board, i, view); }


    /* synthetic */ void m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, View view) { StudyController.m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(this, alertDialog, board, view); }


    /* synthetic */ void m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, View view) { StudyController.m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(this, alertDialog, board, view); }


    /* synthetic */ void m170x86748059() { StudyController.m170x86748059(this); }


    /* synthetic */ void m171x83e35883() { StudyController.m171x83e35883(this); }


    /* renamed from: lambda$showColorsTab$179$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showColorsTab$180$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showColorsTab$181$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showColorsTab$182$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showColorsTab$183$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showColorsTab$184$com-victor-victorcria-MainActivity, reason: not valid java name */


    void m212lambda$showImportProgress$297$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) { ImportController.m212lambda$showImportProgress$297$comvictorvictorcriaMainActivity(this, dialogInterface, i); }



    /* synthetic */ void m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity() { StudyController.m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity(this); }


    /* synthetic */ void m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity() { StudyController.m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity(this); }


    /* synthetic */ void m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity() { StudyController.m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity(this); }



    /* renamed from: lambda$showTrashScreen$146$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showTrashScreen$147$com-victor-victorcria-MainActivity, reason: not valid java name */

    /* renamed from: lambda$showTrashScreen$148$com-victor-victorcria-MainActivity, reason: not valid java name */

    /** Remove só a camada do visualizador; a grade embaixo continua
     *  viva e intacta, sem recarregar. */
    private void dismissViewerOverlay() {
        this.viewerController.dismissOverlay();
    }

    /** Fecha encolhendo de volta para a miniatura de origem. */
    void closeViewerAnimated() {
        this.viewerController.closeAnimated();
    }

    /* renamed from: lambda$snapMiniPlayerToEdge$290$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m247x783a4475(int i) {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.miniPlayerView.getLayoutParams();
        layoutParams.leftMargin = i;
        this.miniPlayerView.setLayoutParams(layoutParams);
        this.miniPlayerView.setTranslationX(0.0f);
        MiniPlayerController.persistPosition(this);
    }

    /* renamed from: lambda$snoozeBreakReminder$274$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m248x16d140d8(String str) {
        hideMascotCard();
        toast(str);
    }

    /* renamed from: lambda$socialLinkRow$210$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m249lambda$socialLinkRow$210$comvictorvictorcriaMainActivity(Store.SocialLink socialLink, View view) {
        openUrl(socialLink.url);
    }

    /* renamed from: lambda$socialLinkRow$211$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m250lambda$socialLinkRow$211$comvictorvictorcriaMainActivity(Store.SocialLink socialLink, View view) {
        editSocialLink(socialLink, socialLink.name, socialLink.url);
    }

    /* renamed from: lambda$socialLinkRow$212$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m251lambda$socialLinkRow$212$comvictorvictorcriaMainActivity(Store.SocialLink socialLink, View view) {
        openSocialLink(socialLink);
    }

    /* renamed from: lambda$socialLinkRow$213$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m252lambda$socialLinkRow$213$comvictorvictorcriaMainActivity(Store.SocialLink socialLink, View view) {
        editSocialLink(socialLink, socialLink.name, socialLink.url);
        return true;
    }

    void m253xaab118b3(Store.Topic topic) { ImportController.m253xaab118b3(this, topic); }


    void m254x497054c6(ViewHolders.ImportProgress importProgress) { ImportController.m254x497054c6(this, importProgress); }


    void m256x31eec584(String str, final NetUtil.PinterestPage pinterestPage, DialogInterface dialogInterface, int i) { ImportController.m256x31eec584(this, str, pinterestPage, dialogInterface, i); }


    void m257xa62dfde3(ViewHolders.ImportProgress importProgress, final NetUtil.PinterestPage pinterestPage) { ImportController.m257xa62dfde3(this, importProgress, pinterestPage); }


    void m258x1a6d3642(String str, final ViewHolders.ImportProgress importProgress) { ImportController.m258x1a6d3642(this, str, importProgress); }


    /* synthetic */ void m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(int i, View view) { StudyController.m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(this, i, view); }


    /* synthetic */ void m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(int i, View view) { StudyController.m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(this, i, view); }


    /* synthetic */ void m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(Store.StudyItem studyItem, View view) { StudyController.m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(this, studyItem, view); }


    /* renamed from: lambda$tabsHeader$2$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m262lambda$tabsHeader$2$comvictorvictorcriaMainActivity(View view) {
        this.tab = TAB_PROFILE;
        this.trashOpen = false;
        this.currentTopic = null;
        exitSelection();
        this.reorderFoldersMode = false;
        this.reorderImagesMode = false;
        clearSearchState();
        render();
    }

    /* renamed from: lambda$tabsHeader$3$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m263lambda$tabsHeader$3$comvictorvictorcriaMainActivity(int i, View view) {
        this.tab = i;
        this.trashOpen = false;
        this.currentTopic = null;
        exitSelection();
        this.reorderFoldersMode = false;
        this.reorderImagesMode = false;
        clearSearchState();
        if (i == 2) {
            this.boardOpen = false;
        }
        render();
    }

    /* renamed from: lambda$trackGridTouch$7$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m264lambda$trackGridTouch$7$comvictorvictorcriaMainActivity(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 0) {
            return false;
        }
        this.lastGridTouchX = motionEvent.getX();
        this.lastGridTouchY = motionEvent.getY();
        return false;
    }

    /* renamed from: lambda$trashRowView$149$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m265lambda$trashRowView$149$comvictorvictorcriaMainActivity(ViewHolders.TrashRow trashRow, View view) {
        trashRow.restore.run();
        render();
        toast(trashRow.restoreToast);
    }

    /* renamed from: lambda$trashRowView$150$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m266lambda$trashRowView$150$comvictorvictorcriaMainActivity(ViewHolders.TrashRow trashRow, DialogInterface dialogInterface, int i) {
        trashRow.deletePermanently.run();
        render();
        toast("Excluído definitivamente.");
    }

    /* renamed from: lambda$trashRowView$151$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m267lambda$trashRowView$151$comvictorvictorcriaMainActivity(final ViewHolders.TrashRow trashRow, View view) {
        themedDialog().setTitle("Excluir definitivamente?").setMessage("\"" + trashRow.title + "\" será apagado de vez, sem volta.").setPositiveButton("Excluir de vez", new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m266lambda$trashRowView$150$comvictorvictorcriaMainActivity(trashRow, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$trashRows$137$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m268lambda$trashRows$137$comvictorvictorcriaMainActivity(Store.TrashImage trashImage) {
        this.store.restoreTrashImage(trashImage);
    }

    /* renamed from: lambda$trashRows$138$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m269lambda$trashRows$138$comvictorvictorcriaMainActivity(Store.TrashImage trashImage) {
        this.thumbLoader.invalidateImage(trashImage.item);
        this.store.deleteTrashImagePermanently(trashImage);
    }

    /* renamed from: lambda$trashRows$139$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m270lambda$trashRows$139$comvictorvictorcriaMainActivity(Store.TrashTopic trashTopic) {
        this.store.restoreTrashTopic(trashTopic);
    }

    /* renamed from: lambda$trashRows$140$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m271lambda$trashRows$140$comvictorvictorcriaMainActivity(Store.TrashTopic trashTopic) {
        this.store.deleteTrashTopicPermanently(trashTopic);
    }

    /* renamed from: lambda$trashRows$141$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m272lambda$trashRows$141$comvictorvictorcriaMainActivity(Store.TrashBoard trashBoard) {
        this.store.restoreTrashBoard(trashBoard);
    }

    /* renamed from: lambda$trashRows$142$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m273lambda$trashRows$142$comvictorvictorcriaMainActivity(Store.TrashBoard trashBoard) {
        this.store.deleteTrashBoardPermanently(trashBoard);
    }

    /* renamed from: lambda$trashRows$143$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m274lambda$trashRows$143$comvictorvictorcriaMainActivity(Store.TrashBook trashBook) {
        this.store.restoreTrashBook(trashBook);
    }

    /* renamed from: lambda$trashRows$144$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m275lambda$trashRows$144$comvictorvictorcriaMainActivity(Store.TrashBook trashBook) {
        this.thumbLoader.invalidateBook(trashBook.book.id);
        this.store.deleteTrashBookPermanently(trashBook);
    }

    /* renamed from: lambda$updateColorUi$188$com-victor-victorcria-MainActivity, reason: not valid java name */

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        handleActivityResult(i, i2, intent);
        // seletor aberto a partir do menu: cancelar retorna ao
        // menu (acesso anterior, ele ficou embaixo); concluir
        // fecha a pilha e revela a tela com o resultado
        if (!this.menuFrames.isEmpty() && i2 == RESULT_OK
                && this.menuStayDialogs <= 0) {
            MainMenuViews.closeMainMenuAnimated(this, null);
        }
    }

    private void handleActivityResult(int i, int i2, Intent intent) {
        Store.Topic topic;
        Uri[] uriArr;
        super.onActivityResult(i, i2, intent);
        if (i == REQ_WEB_FILE_CHOOSER) {
            if (this.webFileCallback != null) {
                if (i2 == -1 && intent != null) {
                    List<Uri> urisFrom = ShareUtil.urisFrom(intent);
                    if (!urisFrom.isEmpty()) {
                        uriArr = (Uri[]) urisFrom.toArray(new Uri[0]);
                        this.webFileCallback.onReceiveValue(uriArr);
                        this.webFileCallback = null;
                        return;
                    }
                }
                uriArr = null;
                this.webFileCallback.onReceiveValue(uriArr);
                this.webFileCallback = null;
                return;
            }
            return;
        }
        if (i == REQ_PICK_THEME_PHOTO && i2 != -1) {
            // cancelou na galeria: volta ao diálogo, tema atual intacto
            if (pickBackgroundOnly) {
                pickBackgroundOnly = false;
                ThemeStore.show(this);
            } else {
                showPhotoTheme();
            }
            return;
        }
        if (i == REQ_INSTALL_THEME && i2 != -1) {
            ThemeStore.show(this); // cancelou: volta à loja, nada muda
            return;
        }
        if ((i == REQ_INSTALL_AI_BG || i == REQ_PICK_AI_REF) && i2 != -1) {
            ThemeStore.show(this); // cancelou: volta à loja, nada muda
            return;
        }
        if ((i == REQ_INSTALL_ICONS || i == REQ_INSTALL_ICON_FOLDER)
                && i2 != -1) {
            ThemeStore.show(this); // cancelou: volta à loja, nada muda
            return;
        }
        if (i == REQ_INSTALL_MASCOT && i2 != -1) {
            return; // cancelou: nada muda
        }
        if (i == REQ_PICK_MASCOT_GIF && i2 != -1) {
            // cancelou na galeria: volta ao criador, rascunho intacto
            getWindow().getDecorView().post(
                    () -> ProfileTab.showMascotEmotions(this));
            return;
        }
        if (i2 != -1 || intent == null) {
            return;
        }
        if (i == REQ_INSTALL_AI_BG && intent.getData() != null) {
            final Uri aiUri = intent.getData();
            final String aiPrompt = getSharedPreferences("victorcria",
                    android.content.Context.MODE_PRIVATE)
                    .getString("ai_bg_prompt", "");
            this.ioPool.execute(() -> {
                String message;
                try {
                    message = InstalledAiBackgrounds
                            .installFromUri(this, aiUri, aiPrompt);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage());
                }
                final String done = message;
                runOnUiThread(() -> {
                    toast(done);
                    ThemeStore.show(this);
                });
            });
            return;
        }
        if (i == REQ_PICK_AI_REF && intent.getData() != null) {
            // imagem de referência + prompt vão para a conversa com
            // o Muse; geração acontece lá, nunca dentro do app
            String aiPrompt = getSharedPreferences("victorcria",
                    android.content.Context.MODE_PRIVATE)
                    .getString("ai_bg_prompt", "");
            String text = AiBackgrounds.requestText(aiPrompt, true);
            copyToClipboard("Pedido de fundo por IA", text);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/*");
            send.putExtra(Intent.EXTRA_STREAM, intent.getData());
            send.putExtra(Intent.EXTRA_TEXT, text);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(Intent.createChooser(
                        send, "Enviar referência ao Muse"));
            } catch (Exception e) {
                toast("Pedido copiado: cole na conversa com o Muse "
                        + "junto da imagem de referência.");
                ThemeStore.show(this);
            }
            return;
        }
        if (i == REQ_INSTALL_THEME && intent.getData() != null) {
            final Uri themeUri = intent.getData();
            this.ioPool.execute(() -> {
                String message;
                try {
                    message = InstalledThemes.install(this, themeUri);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                }
                final String done = message;
                runOnUiThread(() -> {
                    toast(done);
                    ThemeStore.show(this);
                });
            });
            return;
        }
        if ((i == REQ_INSTALL_ICONS || i == REQ_INSTALL_ICON_FOLDER)
                && intent.getData() != null) {
            final Uri iconsUri = intent.getData();
            final boolean folder = i == REQ_INSTALL_ICON_FOLDER;
            this.ioPool.execute(() -> {
                String message;
                try {
                    message = folder
                            ? InstalledIconPacks.installFolder(this, iconsUri)
                            : InstalledIconPacks.install(this, iconsUri);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                }
                final String done = message;
                runOnUiThread(() -> {
                    toast(done);
                    ThemeStore.show(this);
                });
            });
            return;
        }
        if (i == REQ_INSTALL_MASCOT && intent.getData() != null) {
            final android.net.Uri mascotUri = intent.getData();
            this.ioPool.execute(() -> {
                String message;
                try {
                    String name = displayName(mascotUri);
                    String ext = FileUtil.extensionOf(
                            name == null ? "" : name);
                    if ("gif".equals(ext) || "webp".equals(ext)) {
                        // GIF solto do celular: pergunta a emoção
                        byte[] data;
                        try (java.io.InputStream in =
                                     getContentResolver()
                                             .openInputStream(mascotUri)) {
                            java.io.ByteArrayOutputStream out =
                                    new java.io.ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while (in != null && (n = in.read(buf)) > 0) {
                                out.write(buf, 0, n);
                                if (out.size() > MascotPack.MAX_GIF_BYTES) {
                                    throw new java.io.IOException(
                                            "GIF grande demais");
                                }
                            }
                            data = out.toByteArray();
                        }
                        if (!MascotPack.animationOk(data)) {
                            throw new java.io.IOException("GIF inválido "
                                    + "ou sem fundo transparente");
                        }
                        runOnUiThread(() -> themedDialog()
                                .setTitle("Esse GIF é qual emoção?")
                                .setItems(MascotEmotions.LABELS, (d, w) -> {
                                    String emotion =
                                            MascotEmotions.KEYS[w];
                                    ioPool.execute(() -> {
                                        String msg;
                                        try {
                                            msg = InstalledMascotPacks
                                                    .installSingleGif(
                                                            this, data,
                                                            emotion);
                                            store.mascotPackId = "meus-gifs";
                                            store.save();
                                        } catch (Exception e) {
                                            msg = "Não instalei: "
                                                    + e.getMessage();
                                        }
                                        final String done = msg;
                                        runOnUiThread(() -> {
                                            toast(done);
                                            renderPreservingScroll();
                                        });
                                    });
                                })
                                .setNegativeButton("Cancelar", null)
                                .show());
                        return;
                    }
                    message = InstalledMascotPacks.install(this, mascotUri);
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "arquivo inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                }
                final String done = message;
                runOnUiThread(() -> {
                    toast(done);
                    renderPreservingScroll();
                });
            });
            return;
        }
        if (i == REQ_PICK_MASCOT_GIF && intent.getData() != null) {
            ProfileTab.onCreatorGifPicked(this, intent.getData());
            return;
        }
        if (i == REQ_PHOTO_MATERIAL && intent.getData() != null) {
            colorsController.createKitFromPhoto(intent.getData());
            return;
        }
        if (i == REQ_BOARD_PHONE && this.pendingBoardImport != null) {
            java.util.List<android.net.Uri> uris = new java.util.ArrayList<>();
            if (intent.getClipData() != null) {
                for (int k = 0; k < intent.getClipData().getItemCount(); k++) {
                    uris.add(intent.getClipData().getItemAt(k).getUri());
                }
            } else if (intent.getData() != null) {
                uris.add(intent.getData());
            }
            Store.Board board = this.pendingBoardImport;
            this.pendingBoardImport = null;
            importPhoneImagesToBoard(board, uris);
            return;
        }
        if (i == REQ_EXPORT_BACKUP && intent.getData() != null) {
            final int scope = this.pendingExportScope;
            final boolean leve = this.pendingExportLeve;
            new Thread(() -> {
                // flush ANTES de abrir/truncar o destino: se salvar
                // falhar, o backup anterior naquele arquivo fica intacto
                if (!this.flushAllPendingSaves()) {
                    runOnUiThread(() -> toast("Não consegui salvar os dados atuais; exportação cancelada para não gerar backup atrasado."));
                    return;
                }
                try (java.io.OutputStream out = getContentResolver().openOutputStream(intent.getData())) {
                    BackupUtil.exportBackup(this, out, scope, leve);
                    runOnUiThread(() -> toast("Backup exportado (" + BackupUtil.scopeLabel(scope)
                            + (leve ? ", leve" : "") + ")! Guarde esse arquivo."));
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Não consegui exportar o backup."));
                }
            }).start();
            return;
        }
        if (i == REQ_EXPORT_BACKUP_LEVE && intent.getData() != null) {
            new Thread(() -> {
                if (!this.flushAllPendingSaves()) {
                    runOnUiThread(() -> toast("Não consegui salvar os dados atuais; exportação cancelada para não gerar backup atrasado."));
                    return;
                }
                try (java.io.OutputStream out = getContentResolver().openOutputStream(intent.getData())) {
                    BackupUtil.exportBackup(this, out, true);
                    runOnUiThread(() -> toast("Backup leve exportado! Só caminhos e URLs: na restauração o app reimporta e baixa as mídias de novo."));
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Não consegui exportar o backup leve."));
                }
            }).start();
            return;
        }
        if (i == REQ_IMPORT_BACKUP && intent.getData() != null) {
            final android.net.Uri backupUri = intent.getData();
            themedDialog().setTitle("Restaurar este backup?")
                    .setMessage("A restauração respeita o escopo do arquivo: backup de todos os dados substitui tudo; apenas mídias ou apenas sites mexem só naquela parte, sem apagar o resto. Se quiser, faça um backup local antes. O ZIP de backup não tem senha: guarde-o em lugar seguro.")
                    .setPositiveButton("Restaurar",
                            (d, w) -> BackupRestore.restoreFrom(
                                    this, backupUri))
                    .setNegativeButton("Cancelar", null)
                    .show();
            return;
        }
        if (i == REQ_PICK_COLOR_IMAGE) {
            if (intent.getData() != null) {
                colorsController.extractColors(intent.getData());
                return;
            }
            return;
        }
        if (i == REQ_PICK_COVER) {
            if (intent.getData() != null) {
                final Uri coverUri = intent.getData();
                this.ioPool.execute(() -> {
                    boolean ok = false;
                    java.io.File tmp = new java.io.File(this.store.profileCoverFile().getParentFile(),
                            "profile-cover.tmp");
                    try (java.io.InputStream in = getContentResolver().openInputStream(coverUri)) {
                        if (in != null) {
                            FileUtil.copyLimitedToFile(in, tmp,
                                    FileUtil.MAX_IMAGE_BYTES, null);
                        }
                    } catch (Exception ignored) { }
                    if (FileUtil.isDecodableImage(tmp)) {
                        ok = tmp.renameTo(this.store.profileCoverFile());
                    }
                    if (!ok) tmp.delete();
                    final boolean done = ok;
                    runOnUiThread(() -> {
                        toast(done ? "Capa atualizada 🖼️" : "Não consegui usar essa imagem como capa.");
                        if (done) renderPreservingScroll();
                    });
                });
            }
            return;
        }
        if (i == REQ_PICK_THEME_PHOTO) {
            if (intent.getData() != null) {
                final Uri themeUri = intent.getData();
                this.ioPool.execute(() -> {
                    boolean ok = copyThemePhotoFromUri(themeUri);
                    runOnUiThread(() -> {
                        if (pickBackgroundOnly) {
                            pickBackgroundOnly = false;
                            if (ok) ThemePhotoController.applyBackgroundImage(this);
                            else {
                                toast("Não consegui usar essa imagem como fundo.");
                                ThemeStore.show(this);
                            }
                        } else if (ok) showPhotoTheme();
                        else toast("Não consegui usar essa foto como tema.");
                    });
                });
            }
            return;
        }
        if (i == REQ_PICK_PROFILE_PHOTO) {
            if (intent.getData() != null) {
                importProfilePhoto(intent.getData());
                return;
            }
            return;
        }
        if (i == REQ_PICK_BOOK_FOLDER) {
            try {
                if (intent != null && intent.getData() != null) {
                    onBookFolderPicked(intent.getData());
                }
            } catch (Throwable t) {
                toast("Não consegui usar essa pasta. Tente outra pasta de PDFs.");
                render();
            }
            return;
        }
        if (i == REQ_PICK_BOOKS) {
            List<Uri> urisFrom2 = ShareUtil.urisFrom(intent);
            if (urisFrom2.isEmpty()) {
                return;
            }
            importBooks(urisFrom2);
            return;
        }
        if (i == REQ_PICK_IMPORT_FOLDER) {
            if (intent.getData() == null || (topic = this.importFolderTarget) == null) {
                return;
            }
            importImagesFromFolder(topic, intent.getData());
            return;
        }
        if ((i == REQ_PICK_IMAGES || i == REQ_PICK_IMAGES_FILES) && this.importTarget != null) {
            List<Uri> urisFrom3 = ShareUtil.urisFrom(intent);
            if (!urisFrom3.isEmpty()) {
                m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity(this.importTarget, urisFrom3);
            } else if (i == REQ_PICK_IMAGES) {
                toast("A galeria não devolveu imagens. Abrindo o seletor de arquivos…");
                pickImagesFromFiles(this.importTarget);
            }
        }
    }

    @Override // android.app.Activity, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration configuration) {
        final int i;
        ZoomImageView zoomImageView;
        super.onConfigurationChanged(configuration);
        closeMainMenuImmediately();
        this.viewerController.saveZoomForRotation();
        if (this.readerController.readerOpen && (zoomImageView = this.readerController.readerZoom) != null) {
            this.pendingReaderZoom = zoomImageView.zoomFactor();
            closeReaderSession();
            this.readerController.readerBuilt = false;
        }
        // girar (botão, aparelho ou paisagem reversa): centro e
        // zoom guardados antes do render, reaplicados no novo
        // tamanho; seleção/conectar seguem o caminho de sempre
        if (this.tab == TAB_BOARD && this.boardOpen
                && this.boardView != null) {
            this.boardView.prepareForOrientationChange(true);
        }
        BoardView boardView = this.boardView;
        if (boardView != null && boardView.selected != null) {
            this.boardSelectedItemId = this.boardView.selected.id;
        }
        BoardView boardView2 = this.boardView;
        if (boardView2 != null) {
            this.boardConnectModeSaved = boardView2.connectMode;
        }
        ScrollView scrollView = this.currentScrollView;
        if (scrollView != null) {
            this.savedScrollY = scrollView.getScrollY();
        }
        render();
        positionMascotCard();
        final ScrollView scrollView2 = this.currentScrollView;
        if (scrollView2 != null && (i = this.savedScrollY) > 0) {
            scrollView2.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    scrollView2.scrollTo(0, i);
                }
            });
        }
        positionMiniPlayer();
        if (this.splashShowing && this.root != null) {
            // abertura continua rastreável ao menu atual no novo
            // tamanho, remontado atrás da splash opaca
            this.root.post(() -> SplashScreen.refreshBackdrop(this));
        }
    }


    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        // tela acesa é decidida no render() conforme a tela atual
        applySavedTheme();
        try {
            android.app.ActivityManager am = (android.app.ActivityManager)
                    getSystemService(ACTIVITY_SERVICE);
            int heapMb = am == null ? 256 : am.getMemoryClass();
            // cache de miniaturas folgado: 27MB despejava a
            // grade no meio da rolagem e redecodificava tudo
            int thumbMb = Math.max(16, Math.min(64, heapMb / 6));
            this.thumbCache.resize(thumbMb * 1024 * 1024);
        } catch (Exception ignored) { }
        Store store = new Store(this);
        this.store = store;
        // foto escolhida e não aplicada não sobrevive a fechar o app:
        // sem isso ela apareceria na prévia (e poderia ser aplicada
        // sem querer) numa abertura futura ou após restaurar backup
        try { pendingThemePhotoFile().delete(); } catch (Exception ignored) { }
        this.sortMode = store.folderSortMode;
        if (!this.store.boards.isEmpty()) {
            this.currentBoard = this.store.boards.get(0);
        }
        FrameLayout frameLayout = new FrameLayout(this);
        this.root = frameLayout;
        // raiz so cor solida: o fundo de verdade mora na tela
        // (screenLayout) sobre ela; camada reflexiva de tela
        // cheia atras era overdraw a cada quadro da rolagem
        frameLayout.setBackgroundColor(Ui.BG);
        // foto do tema atrás de tudo; o conteúdo entra por cima com véu
        ImageView themePhoto = new ImageView(this);
        themePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        themePhoto.setVisibility(android.view.View.GONE);
        this.themePhotoView = themePhoto;
        this.root.addView(themePhoto, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout frameLayout2 = new FrameLayout(this);
        this.contentFrame = frameLayout2;
        this.root.addView(frameLayout2, new FrameLayout.LayoutParams(-1, -1));
        applyThemePhotoBackground();
        MiniPlayerViews.build(this);
        buildMascotCard();
        setContentView(this.root);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            // gesto/predictive back: mesmo caminho da tecla voltar,
            // nunca fecha o app de uma tela interna
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    () -> handleBack());
        }
        // app preenche 100% da tela, inclusive a área da câmera (cutout)
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        applySystemBars();
        this.root.setPadding(0, 0, 0, 0);
        this.root.setBackgroundColor(Ui.BG);
        showSplashScreen();
        render();
        if (this.store.lastPurgedTrashCount > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(this.store.lastPurgedTrashCount);
            sb.append(this.store.lastPurgedTrashCount == 1 ? " item da lixeira completou 30 dias e foi apagado de vez." : " itens da lixeira completaram 30 dias e foram apagados de vez.");
            toast(sb.toString());
        }
        publishSharingShortcut();
        // diálogos só depois da abertura: nada abre por cima da splash
        this.afterSplash = () -> {
            openHomeMenuOnce();
            // dados corrompidos/recuperados nunca em silencio
            if (this.store.dataCorruptedOnLoad) {
                toast("Os dados salvos estavam corrompidos e foram preservados num arquivo de recuperação. Restaure um backup em Backup para recuperar tudo.");
            } else if (this.store.restoreRecoveryFailed) {
                toast("Uma restauração interrompida não pôde ser desfeita por completo. Confira seus dados e restaure um backup se algo faltar.");
            } else if (this.store.dataRecoveredFromTmp) {
                toast("Dados recuperados do salvamento interrompido.");
            }
            BackupRestore.checkAutoBackup(this);
            UpdateUtil.checkForUpdate(this, false);
            UpdateUtil.checkMuseUpdate(this, false);
            startUpdateTicker();
            if (!DriveViews.handleRedirect(this, getIntent())) {
                // compartilhamento ja foi tratado direto na
                // abertura, sobre a tela inicial
            }
            handleBreakIntent(getIntent());
        };
        if (!this.splashShowing) {
            Runnable r = this.afterSplash; this.afterSplash = null; r.run();
        }
        // link/imagem compartilhados: opcoes direto, sobre a
        // tela inicial, sem esperar o usuario navegar (antes
        // so apareciam ao abrir Perfil/Pastas)
        if (ShareOptions.isShareAction(
                getIntent() == null ? null
                        : getIntent().getAction())
                && this.root != null) {
            final Intent shareIntent = getIntent();
            this.root.post(() -> handleShareIntent(shareIntent));
        }
    }

    /** Nova tela inicial: capa e foto quadradas de cantos
     *  arredondados sobre o fundo desfocado, forma dividida na
     *  cor do tema e rodape loja/menu/backup que abre o painel
     *  de abas descendo de cima (ver SplashScreen). */
    private void showSplashScreen() {
        // só ao iniciar o app, uma vez por abertura: nenhuma
        // navegação (Perfil ou outra aba) reexibe a tela inicial
        if (this.splashShownOnce) return;
        this.splashShownOnce = true;
        SplashScreen.show(this, this.root, this.store);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        recycleMenuBlur();
        if (this.themePhotoDisplay != null && this.themePhotoDisplay != this.themePhotoBase) {
            try { this.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
        }
        if (this.themePhotoBase != null) {
            try { this.themePhotoBase.recycle(); } catch (Exception ignored) { }
        }
        this.themePhotoDisplay = null;
        this.themePhotoBase = null;
        try { if (this.notesPopup != null) this.notesPopup.dismiss(); } catch (Exception ignored) { }
        try { if (this.tabsController.jointPopup != null) this.tabsController.jointPopup.dismiss(); } catch (Exception ignored) { }
        stopMascotIdleAnimation();
        this.mainHandler.removeCallbacks(this.studyTicker);
        MiniPlayerController.stopMonitoring(this);
        rememberSocialPage();
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        // pilha de popups nunca sobrevive a esta Activity
        SocialBrowser.forceCloseAllPopups(this);
        for (SocialTab tab : new java.util.ArrayList<>(this.socialTabs.values())) {
            rememberSocialTab(tab);
            if (tab.webView != null) {
                try {
                    tab.webView.removeJavascriptInterface("VictorCriaImages");
                    tab.webView.stopLoading();
                    tab.webView.destroy();
                } catch (Exception ignored) { }
                tab.webView = null;
            }
        }
        this.socialTabs.clear();
        this.activeSocialTab = null;
        this.socialWebView = null;
        closeReaderSession();
        if (this.boardView != null) {
            this.boardView.release();
            this.boardView = null;
        }
        this.viewerController.shutdownPool();
        this.readerController.shutdownPool();
        try { this.store.flushSave(); } catch (Exception ignored) { }
        this.store.shutdown();
        super.onDestroy();
        this.ioPool.shutdownNow();
        this.thumbPool.shutdownNow();
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!DriveViews.handleRedirect(this, intent)) handleShareIntent(intent);
        handleBreakIntent(intent);
    }

    @Override // android.app.Activity
    protected void onPause() {
        Store.Book book;
        stopMascotIdleAnimation();
        this.lastStudySaveElapsed = 0;
        // app em segundo plano: nenhuma aba roda JS/mídia/timers
        for (SocialTab t : this.socialTabs.values()) {
            if (t.webView != null) {
                try { t.webView.onPause(); } catch (Exception ignored) { }
            }
        }
        if (this.socialWebView != null) {
            try { this.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        // todos os popups pausam, nao so o do topo
        SocialBrowser.pauseAllPopups(this);
        flushAllPendingSaves(); // acumula estudo ainda em primeiro plano
        this.appForeground = false;
        this.mainHandler.removeCallbacks(this.studyTicker);
        this.mainHandler.removeCallbacks(this.updateTicker);
        scheduleBreakAlarms();
        MiniPlayerController.stopMonitoring(this);
        super.onPause();
        rememberSocialPage();
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        // estudo + página do leitor acumulados ANTES do flush final síncrono
        flushAllPendingSaves(false);
    }

    @Override // android.app.Activity
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // pressão de memória: devolve caches em vez de esperar o sistema matar
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            dropRetainedScreens(true);
            this.viewerController.trimPreviews();
            ColorWheelView.clearCachedWheel();
            this.thumbCache.trimToSize(this.thumbCache.size() / 2);
            if (this.boardView != null) this.boardView.trimCache();
            InstalledIconPacks.trimCache();
            ArtisticGlyphs.trimCache();
            SiteFavicons.trimCache();
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            // pressão crítica: destrói abas inativas (página/rolagem
            // já salvas, reabrem no mesmo lugar)
            java.util.List<String> evict = new java.util.ArrayList<>();
            for (java.util.Map.Entry<String, SocialTab> e : this.socialTabs.entrySet()) {
                if (e.getValue() != this.activeSocialTab) evict.add(e.getKey());
            }
            for (String k : evict) {
                SocialTab t = this.socialTabs.remove(k);
                if (t != null && t.webView != null) {
                    rememberSocialTab(t);
                    SocialBrowser.removeTabFrame(this, t.webView);
                    try {
                        if (t.webView.getParent() instanceof ViewGroup) {
                            ((ViewGroup) t.webView.getParent()).removeView(t.webView);
                        }
                        t.webView.stopLoading();
                        t.webView.destroy();
                    } catch (Exception ignored) { }
                    t.webView = null;
                }
            }
            this.thumbCache.evictAll();
            synchronized (this.readerController.readerPageCache) { this.readerController.readerPageCache.clear(); }
            this.coverCache = null;
            this.coverCacheStamp = -1L;
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        ImageView imageView;
        super.onResume();
        applySystemBars();
        if (this.socialWebOpen && this.socialWebView != null) {
            try { this.socialWebView.onResume(); } catch (Exception ignored) { }
        }
        SocialBrowser.resumeTopPopup(this);
        this.appForeground = true;
        BreakReminderReceiver.cancel(this);
        this.lastStudyTickElapsed = SystemClock.elapsedRealtime();
        this.mainHandler.removeCallbacks(this.studyTicker);
        this.mainHandler.postDelayed(this.studyTicker, 15000L);
        if (this.mascotShowing && (imageView = this.mascotCardImage) != null && this.mascotIdleAnimator == null) {
            startMascotIdle(imageView);
        }
        checkBreakDue();
        MiniPlayerController.startMonitoring(this);
        boolean hasNotificationListenerAccess = MiniPlayerViews.hasNotificationListenerAccess(this);
        if (this.miniPlayerAccessKnown && hasNotificationListenerAccess != this.miniPlayerHasAccess && this.tab == TAB_PROFILE && this.currentTopic == null && !this.trashOpen && !this.socialWebOpen && !this.readerController.readerOpen && !this.viewerController.open) {
            render();
        }
        this.miniPlayerHasAccess = hasNotificationListenerAccess;
        this.miniPlayerAccessKnown = true;
        refreshMiniPlayer();
        // voltou de editor externo (Lightroom): arquivo pode ter
        // mudado por fora — invalida thumb/capa/prévia da imagem
        // do visualizador para não mostrar a versão velha
        if (this.viewerController.open
                && this.viewerController.image != null) {
            this.thumbLoader.invalidateImage(
                    this.viewerController.image);
            if (this.boardView != null) {
                this.boardView.invalidateImage(
                        this.viewerController.image.id);
            }
        }
        // voltou ao app: retoma a checagem periodica e confere ja
        // (com respiro interno, sem repetir pop-up da mesma versao)
        if (!this.splashShowing) {
            startUpdateTicker();
            UpdateUtil.resumePendingDownload(this);
            UpdateUtil.checkForUpdate(this, false);
        }
    }
}
