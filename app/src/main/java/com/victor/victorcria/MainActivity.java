package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.ExifInterface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.MimeTypeMap;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.victor.victorcria.BoardView;
import com.victor.victorcria.ColorWheelView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.PdfUtil;
import com.victor.victorcria.Store;
import com.victor.victorcria.StudyUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

/* loaded from: classes.dex */
public class MainActivity extends Activity {
    private static final int COLLECT_DENSE = 1;
    private static final int COLLECT_DENSE_MORE = 2;
    private static final int COLLECT_PICKER = 0;
    private static final int REQ_PICK_BOOKS = 1003;
    private static final int REQ_PICK_BOOK_FOLDER = 1004;
    private static final int REQ_PICK_COLOR_IMAGE = 1002;
    private static final int REQ_PICK_IMAGES = 1001;
    private static final int REQ_PICK_IMAGES_FILES = 1007;
    private static final int REQ_PICK_IMPORT_FOLDER = 1006;
    private static final int REQ_PICK_PROFILE_PHOTO = 1005;
    private static final int REQ_POST_NOTIFICATIONS = 1009;
    private static final int REQ_WEB_FILE_CHOOSER = 1008;
    private static final int REQ_EXPORT_BACKUP = 1010;
    private static final int REQ_IMPORT_BACKUP = 1011;
    private static final int REQ_EXPORT_BACKUP_LEVE = 1012;
    private static final int REQ_PHOTO_MATERIAL = 1013;
    private static final int REQ_BOARD_PHONE = 1014;
    private static final int REQ_PICK_COVER = 1015;
    private static final int REQ_PICK_THEME_PHOTO = 1016;
    private static final int TAB_BOARD = 2;
    private static final int TAB_BOOKS = 3;
    private static final int TAB_COLORS = 5;
    private static final int TAB_FOLDERS = 1;
    private static final int TAB_IMAGES = 0;
    private static final int THUMB_SIZE = 512;
    private static final int VIEWER_MAX_SIZE = 2560;
    private Store.Board activeStudyBoard;
    private Button boardConnectButton;
    private Button boardNotesButton;
    private Button boardRemoveButton;
    private BoardView boardView;
    private BaseAdapter bookAdapter;
    private TextView bookEmpty;
    private TextView colorInfo;
    private LinearLayout colorSwatchRow;
    private TextView harmonyMixTitle;
    private LinearLayout harmonyMixRow;
    private ColorWheelView colorWheel;
    private FrameLayout contentFrame;
    private int transitionSeq = 0;
    private int lastNavDepth = 0;
    private int lastColorsTopic = 0;
    private FrameLayout mainMenuOverlay;
    private LinearLayout mainMenuDrawer;
    private View mainMenuScrim;
    private Bitmap mainMenuBlurBitmap;
    private boolean mainMenuClosing = false;
    private volatile boolean restoringBackup = false;
    private boolean socialPopupClosing = false;
    private int socialRestoreGen = 0;
    private int chartGridScrollX = 0;
    private Store.Board currentBoard;
    private ScrollView currentScrollView;
    private Store.Topic currentTopic;
    private List<Integer> customColors;
    private BaseAdapter denseGridAdapter;
    private AlertDialog denseGridDialog;
    private TextView denseGridHeader;
    private GridView denseGridView;
    private TextView denseIndicator;
    private Runnable denseIndicatorHide;
    private Button denseLoadMoreButton;
    private BaseAdapter folderAdapter;
    private BaseAdapter folderDetailAdapter;
    private TextView folderEmpty;
    private BaseAdapter imageAdapter;
    private TextView imageEmpty;
    private Store.Topic importFolderTarget;
    private Store.Topic importTarget;
    private ImageView mascotCardImage;
    private LinearLayout mascotContent;
    private AnimatorSet mascotIdleAnimator;
    private FrameLayout mascotView;
    private MediaController mediaController;
    private MediaSessionManager mediaSessionManager;
    private TextView miniPlayerArtist;
    private ImageView miniPlayerCover;
    private LinearLayout miniPlayerExpanded;
    private Button miniPlayerNext;
    private TextView miniPlayerPill;
    private Button miniPlayerPlayPause;
    private Button miniPlayerPrev;
    private SeekBar miniPlayerSeek;
    private TextView miniPlayerTime;
    private TextView miniPlayerTitle;
    private FrameLayout miniPlayerView;
    private Store.Book readerBook;
    private ProgressBar readerLoading;
    private Button readerNextButton;
    private TextView readerPageLabel;
    private Button readerPrevButton;
    private PdfUtil.Session readerSession;
    private ZoomImageView readerZoom;
    private FrameLayout root;
    private TextView selectionCounterView;
    private Button sendToBoardButton;
    private Button socialDenseButton;
    private View socialPopupOverlay;
    private TextView socialPopupTitle;
    private WebView socialPopupWebView;
    private TextView socialWebDomain;
    private Store.SocialLink socialWebLink;
    private ProgressBar socialWebProgress;
    private TextView socialWebTitle;
    private WebView socialWebView;
    // Cada site/banco salvo tem a SUA aba (WebView, histórico, página e
    // rolagem próprios), como nos navegadores: abrir outro site não
    // sobrescreve nem perde o caminho do anterior. socialWebView aponta
    // sempre para a aba ativa; as demais ficam guardadas aqui.
    private static final class SocialTab {
        final String key;
        String homeUrl;
        Store.SocialLink link;
        WebView webView;
        boolean loading;
        SocialTab(String key, String homeUrl, Store.SocialLink link) {
            this.key = key;
            this.homeUrl = homeUrl;
            this.link = link;
        }
    }
    private final java.util.Map<String, SocialTab> socialTabs =
            new java.util.LinkedHashMap<>();
    private SocialTab activeSocialTab;
    private Store store;
    private Store.ImageItem viewerImage;
    private Store.Topic viewerTopic;
    private ZoomImageView viewerZoom;
    // Deslize próxima/anterior no visualizador: sequência na ordem da
    // grade de onde abriu (pasta ordenada ou aba Imagens filtrada).
    private final List<ImageRef> viewerList = new ArrayList();
    private int viewerIndex = -1;
    private int viewerEnterDirection = 0;
    private String viewerEnterBitmapId = null;
    // Prévias das vizinhas (1280px) reveladas durante o deslize; só as
    // da imagem atual e vizinhas ficam guardadas.
    private final java.util.Map<String, Bitmap> viewerPreviewCache =
            new java.util.LinkedHashMap<>();
    private ValueCallback<Uri[]> webFileCallback;
    private static final int TAB_LESSONS = 4;
    private static final int TAB_PROFILE = 6;
    private static final int TAB_HELP = 8;
    private static final int TAB_PERSPECTIVE = 99; // Perspectiva pausada (2026-12-14): código guardado, fora do menu
    private static final int TAB_INSPIRATION = 7;
    private static final int TAB_HISTORY = 9;
    private static final int TAB_BACKUP = 10;
    private static final int[] DENSE_LEVELS = {2, 3, TAB_LESSONS, TAB_PROFILE, 8};
    private static final String[] PRIORITY_LABELS = {"Alta", "Média", "Baixa"};
    private static final int[] PRIORITY_COLORS = {-1754827, -19712, -12345273};
    private static final int[] PRIORITY_TEXT_COLORS = {-1, -16777216, -1};
    private static final String[] HARMONY_NAMES = {"Complementar", "Análoga", "Triádica", "Tetrádica", "Comp. dividida", "Monocromática"};
    private boolean mediaMonitoring = false;
    private boolean miniPlayerHasAccess = false;
    private boolean miniPlayerAccessKnown = false;
    private boolean miniPlayerFallback = false;
    private String miniPlayerDismissedKey = "";
    private String miniPlayerTrackKey = "";
    private boolean miniPlayerSeeking = false;
    private boolean mascotShowing = false;
    private boolean mascotPauseDoneMode = false;
    private int currentMascotSide = 0;
    private boolean mascotExiting = false;
    private boolean appForeground = false;
    private final Set<String> breakPromptedBoardIds = new HashSet();
    private long lastStudyTickElapsed = 0;
    private long studyRemainderMs = 0;
    private long lastStudySaveElapsed = 0;
    private boolean studyUnsaved = false;
    private boolean miniPlayerPlaying = false;
    private final java.util.Set<String> thumbLoading = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    private int studyStatsPeriod = 1;
    private final Runnable studyTicker = new Runnable() { // from class: com.victor.victorcria.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.accumulateStudyTime();
            MainActivity.this.checkBreakDue();
            MainActivity.this.mainHandler.postDelayed(this, 15000L);
        }
    };
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable miniPlayerTicker = new Runnable() { // from class: com.victor.victorcria.MainActivity.2
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.refreshMiniPlayer();
            // 1s só com música tocando (barra de progresso); parado/sem música,
            // os callbacks de sessão avisam e o tick espaça para economizar
            MainActivity.this.mainHandler.postDelayed(this, MainActivity.this.miniPlayerPlaying ? 1000L : 12000L);
        }
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener = new MediaSessionManager.OnActiveSessionsChangedListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda210
        @Override // android.media.session.MediaSessionManager.OnActiveSessionsChangedListener
        public final void onActiveSessionsChanged(List list) {
            MainActivity.this.m111lambda$new$0$comvictorvictorcriaMainActivity(list);
        }
    };
    private final MediaController.Callback mediaCallback = new MediaController.Callback() { // from class: com.victor.victorcria.MainActivity.3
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
    private float pendingViewerZoom = 1.0f;
    private float currentViewerZoom = 1.0f;
    private float pendingReaderZoom = 1.0f;
    private String boardSelectedItemId = null;
    private boolean boardConnectModeSaved = false;
    private int savedScrollY = 0;
    private int tab = TAB_PROFILE; // abre por padrão na aba Perfil
    private boolean boardOpen = false;
    private String query = "";
    private int sortMode = 0;
    private boolean boardFullscreen = false;
    private boolean appFullscreen = false;
    private boolean perspectiveControlsOpen = false;
    private int colorsTopic = 0; // Cores abre na roda
    // Tabela numerada (Paletas do usuário): fonte, camadas e ajustes
    private String chartPaletteId = null; // null/"__800" = tabela gerada de 800 cores
    private java.util.List<Integer> chartColors = new java.util.ArrayList<>();
    private final java.util.List<Integer> chartLayers = new java.util.ArrayList<>(); // índices, na ordem de sobreposição
    private final java.util.List<Integer> chartWeights = new java.util.ArrayList<>(); // intensidade % por camada
    private int chartContrast = 0;
    private int chartBrightness = 0;
    private int chartSaturation = 0;
    private ColorChartView chartView;
    private LinearLayout chartLayersBox;
    private LinearLayout chartResultBox;
    private java.util.List<Integer> chartGenerated800;
    private int profileScrollY = 0;
    private boolean lastWasProfileScreen = false;
    private int socialReturnTab = -1;
    private Object socialReturnTopic;
    private boolean socialReturnBoardOpen = false;
    private View readerTopBar;
    private View readerBottomBar;
    private View readerHint;
    private final java.util.List<Button> harmonyChips = new java.util.ArrayList<>();
    private TextView paletteLoadedLabel;
    private String inspirationTopic = "";
    private int colorsChipsScrollX = 0;
    private int harmonyChipsScrollX = 0;
    private final java.util.Map<String, Integer> socialScrollByUrl = new java.util.HashMap<>();
    private boolean socialMainLoading = false;
    private boolean denseGridWanted = false;
    private GridView currentGridView;
    private int pendingGridPos = -1;
    private int pendingGridTop = 0;
    // Posição de rolagem memorizada por grade/contexto (Livros, Pastas,
    // Imagens e pasta aberta): voltar do leitor/visualizador retorna
    // de onde o usuário parou, sem recomeçar do início.
    private final java.util.Map<String, int[]> gridScrollByKey = new java.util.LinkedHashMap<>();
    private String currentGridKey = null;
    private boolean suppressGridRestore = false;
    private int readerAdvanceFrom = -1;
    private android.graphics.Bitmap coverCache;
    private long coverCacheStamp = -1L;
    // Tema por foto: foto do usuário como fundo do app, nítida ou
    // desfocada (barra de borrão 0-100), cores derivadas da foto.
    private boolean themePhotoActive = false;
    private int themePhotoBlur = 35;
    private ImageView themePhotoView;
    private android.graphics.Bitmap themePhotoBase;
    private android.graphics.Bitmap themePhotoDisplay;
    private long themePhotoStamp = -1L;
    private int themePhotoBlurApplied = -1;
    private boolean themePhotoLoadFailed = false;
    private int themePhotoLoadGen = 0;
    private final java.util.Set<String> openMenus = new java.util.HashSet<>();

    // Linguagem única de movimento (aparência): curta, direcional e sem
    // bloquear o toque — deslize + fade coordenados, como nos apps sociais.
    private android.view.animation.Interpolator motionDecelerate() {
        return new PathInterpolator(0.2f, 0.0f, 0.0f, 1.0f);
    }

    private android.view.animation.Interpolator motionAccelerate() {
        return new PathInterpolator(0.3f, 0.0f, 1.0f, 1.0f);
    }

    private int navigationDepth() {
        int depth = 0;
        if (this.currentTopic != null || this.boardOpen) depth = Math.max(depth, 1);
        if (this.tab == TAB_COLORS && this.colorsTopic > 0) depth = Math.max(depth, 1);
        if (this.trashOpen) depth = Math.max(depth, 2);
        if (this.viewerOpen || this.readerOpen || this.socialWebOpen) depth = 3;
        return depth;
    }

    private int menuPosition(int tabIndex) {
        java.util.List<Integer> order = menuOrder();
        int pos = order.indexOf(tabIndex);
        return pos >= 0 ? pos : tabIndex;
    }

    private void animateContentTransition(int direction, boolean heavySurface, boolean soft) {
        if (this.contentFrame == null) return;
        final int seq = ++this.transitionSeq;
        this.contentFrame.animate().cancel();
        // A tela nova já nasce deslocada/esmaecida e assenta no lugar.
        // Site/PDF só deslizam (alpha sobre WebView/página tremulava).
        this.contentFrame.setAlpha(heavySurface ? 1.0f : (soft ? 0.82f : 0.35f));
        this.contentFrame.setTranslationX(soft ? 0.0f : direction * dp(heavySurface ? 22 : 30));
        this.contentFrame.setTranslationY(soft ? dp(8) : 0.0f);
        float startScale = (heavySurface || soft) ? 1.0f : 0.992f;
        this.contentFrame.setScaleX(startScale);
        this.contentFrame.setScaleY(startScale);
        // post: anima depois de a tela ser construída, sem comer o relógio
        // da animação nem piscar. Sem bloqueador: o toque já funciona.
        this.contentFrame.post(() -> {
            if (seq != this.transitionSeq || this.contentFrame == null) return;
            this.contentFrame.animate()
                    .alpha(1.0f)
                    .translationX(0.0f)
                    .translationY(0.0f)
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(soft ? 220L : 320L)
                    .setInterpolator(motionDecelerate())
                    .withEndAction(() -> {
                        if (seq != this.transitionSeq || this.contentFrame == null) return;
                        this.contentFrame.setAlpha(1.0f);
                        this.contentFrame.setTranslationX(0.0f);
                        this.contentFrame.setTranslationY(0.0f);
                        this.contentFrame.setScaleX(1.0f);
                        this.contentFrame.setScaleY(1.0f);
                    })
                    .start();
        });
    }

    private void animatePopupIn(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.setAlpha(0.0f);
        view.setTranslationY(dp(18));
        view.setScaleX(0.985f);
        view.setScaleY(0.985f);
        view.animate().alpha(1.0f).translationY(0.0f).scaleX(1.0f).scaleY(1.0f)
                .setDuration(240L).setInterpolator(motionDecelerate()).start();
    }

    private void dismissPopupAnimated(android.widget.PopupWindow popup, View content, Runnable after) {
        if (popup == null || !popup.isShowing() || content == null) {
            if (popup != null) popup.dismiss();
            if (after != null) after.run();
            return;
        }
        content.animate().cancel();
        content.animate().alpha(0.0f).translationY(dp(12)).scaleX(0.985f).scaleY(0.985f)
                .setDuration(180L).setInterpolator(motionAccelerate())
                .withEndAction(() -> {
                    popup.dismiss();
                    content.setAlpha(1.0f);
                    content.setTranslationY(0.0f);
                    content.setScaleX(1.0f);
                    content.setScaleY(1.0f);
                    if (after != null) after.run();
                }).start();
    }

    private void animateBarVisibility(View view, boolean show) {
        if (view == null) return;
        view.animate().cancel();
        if (show) {
            if (view.getVisibility() == View.VISIBLE && view.getAlpha() >= 1.0f) return;
            view.setVisibility(View.VISIBLE);
            view.setAlpha(0.0f);
            view.setTranslationY(-dp(8));
            view.animate().alpha(1.0f).translationY(0.0f)
                    .setDuration(220L).setInterpolator(motionDecelerate()).start();
        } else {
            if (view.getVisibility() != View.VISIBLE) return;
            view.animate().alpha(0.0f).translationY(-dp(8))
                    .setDuration(180L).setInterpolator(motionAccelerate())
                    .withEndAction(() -> {
                        view.setVisibility(View.GONE);
                        view.setAlpha(1.0f);
                        view.setTranslationY(0.0f);
                    }).start();
        }
    }

    /** Botão flutuante ＋/✕ móvel: mostra/esconde os menus da tela (arrastar para posicionar). */
    private Button floatingMenuToggle(String key) {
        boolean open = this.openMenus.contains(key);
        Button b = bigButton(open ? "✕" : "＋", true);
        b.setTextSize(20.0f);
        final float[] down = new float[4];
        final boolean[] moved = {false};
        b.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX(); down[1] = e.getRawY();
                    down[2] = v.getX(); down[3] = v.getY();
                    moved[0] = false;
                    v.animate().cancel();
                    v.animate().scaleX(0.92f).scaleY(0.92f).alpha(0.92f)
                            .setDuration(90L).setInterpolator(motionDecelerate()).start();
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - down[0], dy = e.getRawY() - down[1];
                    if (Math.hypot(dx, dy) > 14) moved[0] = true;
                    if (moved[0]) { v.setX(down[2] + dx); v.setY(down[3] + dy); }
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                            .setDuration(140L).setInterpolator(motionDecelerate()).start();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    v.animate().cancel();
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                            .setDuration(160L).setInterpolator(motionDecelerate()).start();
                    if (moved[0]) {
                        // Guarda onde o usuário deixou o botão, para ele não voltar ao canto ao abrir/fechar.
                        getSharedPreferences("victorcria_ui", MODE_PRIVATE).edit()
                                .putFloat("toggle_" + key + "_x", Math.max(0, v.getX()))
                                .putFloat("toggle_" + key + "_y", Math.max(0, v.getY()))
                                .apply();
                    } else {
                        if (this.openMenus.contains(key)) this.openMenus.remove(key);
                        else this.openMenus.add(key);
                        applyAppIcon((Button) v, this.openMenus.contains(key) ? "✕" : "＋", 28);
                        if (key.equals("livro") && this.readerOpen) {
                            // render() retorna cedo com readerBuilt: alterna a
                            // visibilidade das barras sem reabrir a sessão do PDF
                            boolean showBars = this.openMenus.contains(key);
                            animateBarVisibility(this.readerTopBar, showBars);
                            animateBarVisibility(this.readerBottomBar, showBars);
                            animateBarVisibility(this.readerHint, showBars);
                        } else {
                            render();
                        }
                    }
                    return true;
            }
            return false;
        });
        return b;
    }

    private void addFloatingToggle(FrameLayout parent, String key) {
        Button b = floatingMenuToggle(key);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(52), dp(52));
        android.content.SharedPreferences prefs = getSharedPreferences("victorcria_ui", MODE_PRIVATE);
        if (prefs.contains("toggle_" + key + "_x")) {
            lp.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
            int maxX = Math.max(0, getResources().getDisplayMetrics().widthPixels - dp(52));
            int maxY = Math.max(0, getResources().getDisplayMetrics().heightPixels - dp(52));
            lp.setMargins(Math.min(maxX, (int) prefs.getFloat("toggle_" + key + "_x", 0)),
                    Math.min(maxY, (int) prefs.getFloat("toggle_" + key + "_y", 0)), 0, 0);
        } else {
            lp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
            lp.setMargins(0, 0, dp(14), dp(86));
        }
        parent.addView(b, lp);
    }
    private int imageSortMode = 0; // 0 minha ordem, 1 A-Z, 2 Z-A, 3 criação crescente, 4 criação decrescente, 5 data crescente, 6 data decrescente
    private boolean reorderFoldersMode = false;
    private boolean reorderImagesMode = false;
    private int dragFromPosition = -1;
    private boolean dragChanged = false;
    private float lastGridTouchX = 0.0f;
    private float lastGridTouchY = 0.0f;
    private boolean onlyWithNotes = false;
    private boolean selectionMode = false;
    private final Set<String> selectedIds = new HashSet();
    private boolean trashOpen = false;
    private boolean viewerOpen = false;
    // Abertura da imagem com zoom a partir da miniatura + fundo
    // desfocado (mesmo vidro fosco do menu): retângulo de origem na
    // grade, captura borrada da tela anterior e miniatura para a
    // animação começar já com a imagem visível.
    private android.graphics.Rect viewerFromRect = null;
    private Bitmap viewerBackdropBitmap = null;
    private Bitmap viewerFromBitmap = null;
    private boolean viewerOpenAnimPending = false;
    private ImageView viewerBackdropView = null;
    private View viewerVeilView = null;
    private FrameLayout viewerOverlay = null;
    private boolean suppressNextTransition = false;
    private View viewerTopBar = null;
    private View viewerHint = null;

    /** Escala para a imagem exibida (com letterbox) casar exatamente
     *  com o retângulo da miniatura: sem isso ela assentava menor que
     *  a célula e a troca para a grade piscava. */
    private float[] viewerThumbScale(ZoomImageView zv,
            android.graphics.Rect from) {
        int w = zv.getWidth();
        int h = zv.getHeight();
        float dispW = w;
        float dispH = h;
        android.graphics.drawable.Drawable d = zv.getDrawable();
        if (d != null && d.getIntrinsicWidth() > 0
                && d.getIntrinsicHeight() > 0) {
            float aspect = (float) d.getIntrinsicWidth()
                    / d.getIntrinsicHeight();
            dispW = Math.min(w, h * aspect);
            dispH = dispW / aspect;
        }
        return new float[]{
                Math.max(0.05f, from.width() / Math.max(1f, dispW)),
                Math.max(0.05f, from.height() / Math.max(1f, dispH))};
    }
    private float baseHue = 40.0f;
    private float baseSat = 0.85f;
    private float baseVal = 0.95f;
    private int harmonyIndex = 2;
    private final List<Store.Topic> filteredTopics = new ArrayList();
    private final List<ImageRef> filteredImages = new ArrayList();
    private final List<Store.Book> filteredBooks = new ArrayList();
    private int bookSortMode = 0;
    private String bookFolderWarning = "";
    private volatile int bookScanGeneration = 0;
    private boolean readerOpen = false;
    private boolean readerBuilt = false;
    private int readerPage = 0;
    private int readerPageCount = 0;
    private int readerMode = 1; // rolagem contínua por padrão // 0 página inteira, 1 uma abaixo da outra, 2 lado a lado
    // Leitura contínua: geometria do composto (anterior+atual+próxima) e avanço sem corte
    private int readerPrevSize = 0;
    private int readerCurrSize = 0;
    private int readerNextSize = 0;
    private boolean readerAdvancing = false;
    private float pendingReaderShiftX = 0f;
    private float pendingReaderShiftY = 0f;
    private boolean pendingReaderSeamless = false;
    private final java.util.Map<String, Bitmap> readerPageCache = new java.util.LinkedHashMap<>(16, 0.75f, true); // LRU: get renova, voltar não expulsa o trio
    private volatile int readerRenderToken = 0;
    private boolean savePending = false;
    private String lessonQuery = "";
    private final List<NetUtil.Video> lessonResults = new ArrayList();
    private String lessonStatus = "";
    private boolean lessonSearching = false;
    private boolean prioritizePt = true;
    private boolean showFavoriteLessons = false;
    private volatile int lessonSearchGeneration = 0;
    private volatile boolean importCancelled = false;
    private boolean socialWebOpen = false;
    private String socialWebName = "";
    private String socialWebHomeUrl = "";
    private String socialPopupUrl = "";
    private volatile int collectGeneration = 0;
    private volatile boolean collectPending = false;
    private volatile int collectMode = 0;
    private volatile boolean scrollCollectActive = false;
    private volatile String scrollCollectUrl = "";
    private Button scrollStopButton;
    private volatile int scrollCollectGeneration = 0;
    private final Set<String> denseCssFailedDomains = new HashSet();
    private int denseVerifyGeneration = 0;
    private final List<NetUtil.WebImage> denseGridImages = new ArrayList();
    private boolean denseGridLoading = false;
    private int denseGridColumns = TAB_PROFILE;
    private final ExecutorService ioPool = Executors.newFixedThreadPool(3);
    private final ExecutorService thumbPool = Executors.newFixedThreadPool(TAB_LESSONS);
    private final LruCache<String, Bitmap> thumbCache = new LruCache<String, Bitmap>(CacheLimits.THUMB_BYTES) { // from class: com.victor.victorcria.MainActivity.4
        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.util.LruCache
        public int sizeOf(String str, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };

    /* renamed from: com.victor.victorcria.MainActivity$10, reason: invalid class name */
    class AnonymousClass10 implements BoardView.Listener {
        AnonymousClass10() {
        }

        /* renamed from: lambda$onOpenNotes$0$com-victor-victorcria-MainActivity$10, reason: not valid java name */
        /* synthetic */ void m277lambda$onOpenNotes$0$comvictorvictorcriaMainActivity$10() {
            if (MainActivity.this.boardView != null) {
                MainActivity.this.boardView.refreshIndex();
            }
        }

        @Override // com.victor.victorcria.BoardView.Listener
        public void onChanged() {
            // assíncrono e coalescido: gesto na prancheta não serializa o
            // data.json inteiro na thread de UI
            MainActivity.this.saveStoreAsyncCoalesced();
        }

        @Override // com.victor.victorcria.BoardView.Listener
        public void onOpenNotes(Store.ImageItem imageItem) {
            MainActivity.this.openNotes(imageItem, new Runnable() { // from class: com.victor.victorcria.MainActivity$10$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.AnonymousClass10.this.m277lambda$onOpenNotes$0$comvictorvictorcriaMainActivity$10();
                }
            });
        }

        @Override // com.victor.victorcria.BoardView.Listener
        public void onSelectionChanged(Store.BoardItem boardItem) {
            MainActivity.this.updateBoardToolbar();
        }
    }

    /* renamed from: com.victor.victorcria.MainActivity$13, reason: invalid class name */
    class AnonymousClass13 extends WebChromeClient {
        final /* synthetic */ boolean val$popup;

        AnonymousClass13(boolean z) {
            this.val$popup = z;
        }

        @Override // android.webkit.WebChromeClient
        public void onCloseWindow(WebView webView) {
            if (MainActivity.this.socialPopupOverlay == null || webView != MainActivity.this.socialPopupWebView) {
                return;
            }
            // só recarrega a principal se foi janela de login/auth;
            // janela de imagem do mesmo site não zera a rolagem
            MainActivity.this.closeSocialPopup(MainActivity.this.shouldReloadAfterPopup());
        }

        @Override // android.webkit.WebChromeClient
        public boolean onCreateWindow(WebView webView, boolean z, boolean z2, Message message) {
            if (!z2) {
                return false;
            }
            if (MainActivity.this.socialPopupOverlay != null) {
                MainActivity.this.closeSocialPopup(false);
            }
            MainActivity.this.cancelScrollCollect();
            WebView createSocialWebView = MainActivity.this.createSocialWebView(true);
            MainActivity.this.socialPopupWebView = createSocialWebView;
            MainActivity.this.showSocialPopup(createSocialWebView);
            ((WebView.WebViewTransport) message.obj).setWebView(createSocialWebView);
            message.sendToTarget();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsAlert(WebView webView, String str, String str2, final JsResult jsResult) {
            themedDialog().setTitle(MainActivity.domainOf(str)).setMessage(str2).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda3
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    jsResult.confirm();
                }
            }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda4
                @Override // android.content.DialogInterface.OnCancelListener
                public final void onCancel(DialogInterface dialogInterface) {
                    jsResult.cancel();
                }
            }).show();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsConfirm(WebView webView, String str, String str2, final JsResult jsResult) {
            themedDialog().setTitle(MainActivity.domainOf(str)).setMessage(str2).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    jsResult.confirm();
                }
            }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda1
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    jsResult.cancel();
                }
            }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda2
                @Override // android.content.DialogInterface.OnCancelListener
                public final void onCancel(DialogInterface dialogInterface) {
                    jsResult.cancel();
                }
            }).show();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsPrompt(WebView webView, String str, String str2, String str3, final JsPromptResult jsPromptResult) {
            final EditText editText = new EditText(MainActivity.this);
            if (str3 == null) {
                str3 = "";
            }
            editText.setText(str3);
            themedDialog().setTitle(MainActivity.domainOf(str)).setMessage(str2).setView(editText).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda5
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    jsPromptResult.confirm(editText.getText().toString());
                }
            }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda6
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    jsPromptResult.cancel();
                }
            }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda7
                @Override // android.content.DialogInterface.OnCancelListener
                public final void onCancel(DialogInterface dialogInterface) {
                    jsPromptResult.cancel();
                }
            }).show();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public void onProgressChanged(WebView webView, int i) {
            if (this.val$popup || webView != MainActivity.this.socialWebView
                    || MainActivity.this.socialWebProgress == null) {
                return;
            }
            MainActivity.this.socialWebProgress.setProgress(i);
            MainActivity.this.socialWebProgress.setVisibility(i >= 100 ? 8 : 0);
        }

        @Override // android.webkit.WebChromeClient
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> valueCallback, WebChromeClient.FileChooserParams fileChooserParams) {
            if (MainActivity.this.webFileCallback != null) {
                MainActivity.this.webFileCallback.onReceiveValue(null);
            }
            MainActivity.this.webFileCallback = valueCallback;
            Intent intent = new Intent("android.intent.action.GET_CONTENT");
            intent.addCategory("android.intent.category.OPENABLE");
            intent.setType("*/*");
            String[] acceptTypes = fileChooserParams.getAcceptTypes();
            if (acceptTypes != null && acceptTypes.length == 1 && !acceptTypes[0].isEmpty() && acceptTypes[0].contains("/") && !acceptTypes[0].contains(",")) {
                intent.setType(acceptTypes[0]);
            }
            intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", fileChooserParams.getMode() == 1);
            try {
                MainActivity.this.startActivityForResult(intent, MainActivity.REQ_WEB_FILE_CHOOSER);
            } catch (Exception unused) {
                MainActivity.this.webFileCallback = null;
                valueCallback.onReceiveValue(null);
                MainActivity.this.toast("Nenhum seletor de arquivos encontrado.");
            }
            return true;
        }
    }

    private class BookGridAdapter extends BaseAdapter {
        private BookGridAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return MainActivity.this.filteredBooks.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return MainActivity.this.filteredBooks.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            LinearLayout linearLayout;
            BookHolder bookHolder;
            int bookColumns = MainActivity.this.bookColumns();
            int dp = ((MainActivity.this.getResources().getDisplayMetrics().widthPixels - MainActivity.this.dp(32)) - MainActivity.this.dp((bookColumns - 1) * 8)) / bookColumns;
            int i2 = (dp * MainActivity.TAB_LESSONS) / 3;
            if ((view instanceof LinearLayout) && (view.getTag() instanceof BookHolder)) {
                linearLayout = (LinearLayout) view;
                bookHolder = (BookHolder) view.getTag();
            } else {
                linearLayout = new LinearLayout(MainActivity.this);
                linearLayout.setOrientation(1);
                bookHolder = new BookHolder();
                FrameLayout frameLayout = new FrameLayout(MainActivity.this);
                frameLayout.setBackground(MainActivity.this.roundedBg(Ui.SURFACE_ALT, 10));
                bookHolder.placeholder = MainActivity.this.text("PDF", 20.0f, Ui.TEXT_DIM, true);
                bookHolder.placeholder.setGravity(17);
                frameLayout.addView(bookHolder.placeholder, new FrameLayout.LayoutParams(-1, -1));
                bookHolder.cover = new ImageView(MainActivity.this);
                bookHolder.cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                frameLayout.addView(bookHolder.cover, new FrameLayout.LayoutParams(-1, -1));
                linearLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, i2));
                bookHolder.title = MainActivity.this.text("", 13.0f, Ui.TEXT, true);
                bookHolder.title.setMaxLines(2);
                bookHolder.title.setEllipsize(TextUtils.TruncateAt.END);
                bookHolder.title.setPadding(0, MainActivity.this.dp(MainActivity.TAB_PROFILE), 0, 0);
                linearLayout.addView(bookHolder.title, new LinearLayout.LayoutParams(-1, MainActivity.this.dp(40)));
                bookHolder.meta = MainActivity.this.text("", 11.0f, Ui.TEXT_DIM, false);
                bookHolder.meta.setSingleLine(true);
                bookHolder.meta.setEllipsize(TextUtils.TruncateAt.END);
                linearLayout.addView(bookHolder.meta);
                linearLayout.setTag(bookHolder);
            }
            linearLayout.setLayoutParams(new AbsListView.LayoutParams(dp, i2 + MainActivity.this.dp(62)));
            Store.Book book = (Store.Book) MainActivity.this.filteredBooks.get(i);
            bookHolder.title.setText(book.title);
            StringBuilder sb = new StringBuilder();
            if (book.pageCount > 0) {
                sb.append(book.pageCount);
                sb.append(book.pageCount == 1 ? " pág." : " págs.");
            } else if (book.pageCount < 0) {
                sb.append("não abriu");
            } else {
                sb.append("PDF");
            }
            if (book.lastPage > 0 && book.pageCount > 1) {
                sb.append(" · pág. ");
                sb.append(book.lastPage + 1);
                sb.append("/");
                sb.append(book.pageCount);
            } else if (book.fileSize > 0) {
                sb.append(" · ");
                sb.append(MainActivity.formatSize(book.fileSize));
            }
            if (book.folderPath != null && !book.folderPath.isEmpty() && book.lastPage == 0) {
                sb.append(" · ");
                sb.append(book.folderPath);
            }
            bookHolder.meta.setText(sb.toString());
            MainActivity.this.loadBookThumbInto(bookHolder.cover, bookHolder.placeholder, book);
            return linearLayout;
        }
    }

    private static final class BookHolder {
        ImageView cover;
        TextView meta;
        TextView placeholder;
        TextView title;

        private BookHolder() {
        }
    }

    private final class DensePinchListener implements View.OnTouchListener {
        private final Supplier<Integer> currentColumns;
        private final ScaleGestureDetector detector;
        private final Consumer<Integer> onColumns;
        private boolean pinching = false;
        private float startSpan = 0.0f;

        DensePinchListener(Supplier<Integer> supplier, Consumer<Integer> consumer) {
            this.currentColumns = supplier;
            this.onColumns = consumer;
            this.detector = new ScaleGestureDetector(MainActivity.this, new ScaleGestureDetector.SimpleOnScaleGestureListener() { // from class: com.victor.victorcria.MainActivity.DensePinchListener.1
                @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
                public boolean onScale(ScaleGestureDetector scaleGestureDetector) {
                    if (DensePinchListener.this.startSpan <= 0.0f) {
                        DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                        return true;
                    }
                    float currentSpan = scaleGestureDetector.getCurrentSpan() / DensePinchListener.this.startSpan;
                    if (currentSpan < 0.8f) {
                        DensePinchListener.this.step(1);
                        DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                    } else if (currentSpan > 1.25f) {
                        DensePinchListener.this.step(-1);
                        DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                    }
                    return true;
                }

                @Override // android.view.ScaleGestureDetector.SimpleOnScaleGestureListener, android.view.ScaleGestureDetector.OnScaleGestureListener
                public boolean onScaleBegin(ScaleGestureDetector scaleGestureDetector) {
                    DensePinchListener.this.startSpan = scaleGestureDetector.getCurrentSpan();
                    return true;
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void step(int i) {
            int intValue = this.currentColumns.get().intValue();
            int stepDenseLevel = MainActivity.stepDenseLevel(intValue, i);
            if (stepDenseLevel != intValue) {
                this.onColumns.accept(Integer.valueOf(stepDenseLevel));
            }
        }

        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View view, MotionEvent motionEvent) {
            if (motionEvent.getActionMasked() == 0 && !view.hasFocus()) {
                view.requestFocus();
            }
            this.detector.onTouchEvent(motionEvent);
            if (motionEvent.getPointerCount() >= 2) {
                if (!this.pinching) {
                    this.pinching = true;
                    MotionEvent obtain = MotionEvent.obtain(motionEvent.getDownTime(), motionEvent.getEventTime(), 3, motionEvent.getX(), motionEvent.getY(), motionEvent.getMetaState());
                    view.onTouchEvent(obtain);
                    obtain.recycle();
                }
                return true;
            }
            if (!this.pinching) {
                return false;
            }
            int actionMasked = motionEvent.getActionMasked();
            if (actionMasked == 1 || actionMasked == 3) {
                this.pinching = false;
            }
            return true;
        }
    }

    private class FolderAdapter extends BaseAdapter {
        private FolderAdapter() {
        }

        private ImageView collageImage() {
            ImageView imageView = new ImageView(MainActivity.this);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
            return imageView;
        }

        private void loadCover(ImageView imageView, Store.Topic topic, int i) {
            if (i < topic.images.size()) {
                MainActivity.this.loadThumbInto(imageView, topic.images.get(i));
            } else {
                imageView.setTag(null);
                imageView.setImageBitmap(null);
            }
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return MainActivity.this.filteredTopics.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return MainActivity.this.filteredTopics.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            LinearLayout linearLayout;
            FolderHolder folderHolder;
            float f = 1.0f;
            if ((view instanceof LinearLayout) && (view.getTag() instanceof FolderHolder)) {
                linearLayout = (LinearLayout) view;
                folderHolder = (FolderHolder) view.getTag();
            } else {
                linearLayout = new LinearLayout(MainActivity.this);
                linearLayout.setOrientation(1);
                folderHolder = new FolderHolder();
                LinearLayout linearLayout2 = new LinearLayout(MainActivity.this);
                linearLayout2.setOrientation(0);
                linearLayout2.setBackground(monoGradient(Ui.SURFACE_ALT, 18));
                linearLayout2.setClipToOutline(true);
                linearLayout2.setOutlineProvider(new ViewOutlineProvider() { // from class: com.victor.victorcria.MainActivity.FolderAdapter.1
                    @Override // android.view.ViewOutlineProvider
                    public void getOutline(View view2, Outline outline) {
                        outline.setRoundRect(0, 0, view2.getWidth(), view2.getHeight(), MainActivity.this.dp(18));
                    }
                });
                int folderColumns = MainActivity.this.folderColumns();
                int dp = ((MainActivity.this.getResources().getDisplayMetrics().widthPixels - MainActivity.this.dp(32)) - MainActivity.this.dp((folderColumns - 1) * 12)) / folderColumns;
                linearLayout2.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
                folderHolder.big = collageImage();
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -1, 2.0f);
                layoutParams.rightMargin = MainActivity.this.dp(2);
                folderHolder.big.setLayoutParams(layoutParams);
                linearLayout2.addView(folderHolder.big);
                LinearLayout linearLayout3 = new LinearLayout(MainActivity.this);
                linearLayout3.setOrientation(1);
                folderHolder.top = collageImage();
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
                layoutParams2.bottomMargin = MainActivity.this.dp(2);
                folderHolder.top.setLayoutParams(layoutParams2);
                linearLayout3.addView(folderHolder.top);
                folderHolder.bottom = collageImage();
                folderHolder.bottom.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
                linearLayout3.addView(folderHolder.bottom);
                linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -1, 1.0f));
                FrameLayout frameLayout = new FrameLayout(MainActivity.this);
                frameLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, (int) (dp * 0.82f)));
                frameLayout.addView(linearLayout2);
                folderHolder.dragBadge = MainActivity.this.text("⠿", 18.0f, Ui.ACCENT_TEXT, true);
                folderHolder.dragBadge.setGravity(17);
                folderHolder.dragBadge.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 20));
                FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(MainActivity.this.dp(36), MainActivity.this.dp(36));
                layoutParams3.gravity = 8388661;
                layoutParams3.setMargins(0, MainActivity.this.dp(MainActivity.TAB_PROFILE), MainActivity.this.dp(MainActivity.TAB_PROFILE), 0);
                folderHolder.dragBadge.setLayoutParams(layoutParams3);
                frameLayout.addView(folderHolder.dragBadge);
                linearLayout.addView(frameLayout);
                folderHolder.name = MainActivity.this.text("", 15.0f, Ui.TEXT, true);
                folderHolder.name.setSingleLine(true);
                folderHolder.name.setEllipsize(TextUtils.TruncateAt.END);
                folderHolder.name.setPadding(0, MainActivity.this.dp(8), 0, 0);
                linearLayout.addView(folderHolder.name);
                folderHolder.count = MainActivity.this.text("", 13.0f, Ui.TEXT_DIM, false);
                linearLayout.addView(folderHolder.count);
                linearLayout.setTag(folderHolder);
            }
            Store.Topic topic = (Store.Topic) MainActivity.this.filteredTopics.get(i);
            folderHolder.name.setText(topic.name.toUpperCase(Locale.ROOT));
            int size = topic.images.size();
            TextView textView = folderHolder.count;
            StringBuilder sb = new StringBuilder();
            sb.append(size);
            sb.append(size == 1 ? " imagem" : " imagens");
            sb.append(" · ");
            sb.append(MainActivity.relativeTime(topic.updatedAt));
            textView.setText(sb.toString());
            loadCover(folderHolder.big, topic, 0);
            loadCover(folderHolder.top, topic, 1);
            loadCover(folderHolder.bottom, topic, 2);
            folderHolder.dragBadge.setVisibility(MainActivity.this.reorderFoldersMode ? 0 : 8);
            if (MainActivity.this.reorderFoldersMode && i == MainActivity.this.dragFromPosition) {
                f = 0.35f;
            }
            linearLayout.setAlpha(f);
            linearLayout.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return linearLayout;
        }
    }

    private static final class FolderHolder {
        ImageView big;
        ImageView bottom;
        TextView count;
        TextView dragBadge;
        TextView name;
        ImageView top;

        private FolderHolder() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class ImageCollectorBridge {
        private ImageCollectorBridge() {
        }

        /* renamed from: lambda$onImages$0$com-victor-victorcria-MainActivity$ImageCollectorBridge, reason: not valid java name */
        /* synthetic */ void m278xd3a9452e(String str) {
            if (!MainActivity.this.collectPending) return; // resposta tardia pos-timeout
            MainActivity.this.collectPending = false;
            int i = MainActivity.this.collectMode;
            MainActivity.this.collectMode = 0;
            if (MainActivity.this.socialWebOpen) {
                List<NetUtil.WebImage> parseCollectedImages = NetUtil.parseCollectedImages(str);
                if (i == 1 || i == 2) {
                    MainActivity.this.onDenseImagesCollected(parseCollectedImages, i == 2);
                } else if (parseCollectedImages.isEmpty()) {
                    themedDialog().setTitle("Nenhuma imagem nesta tela").setMessage("Não achei imagens aproveitáveis já carregadas aqui (ícones e avatares são ignorados). Role a página para carregar as imagens, abra a pasta/perfil que você quer e toque em \"Baixar imagens desta tela\" de novo.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
                } else {
                    MainActivity.this.showWebImagePicker(parseCollectedImages);
                }
            }
        }

        @JavascriptInterface
        public void onScrollDone() {
            MainActivity.this.runOnUiThread(() -> {
                if (!MainActivity.this.scrollCollectActive) return;
                MainActivity.this.scrollCollectActive = false;
                MainActivity.this.collectImagesFromPageNow(0);
            });
        }

        @JavascriptInterface
        public void onImages(final String str) {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$ImageCollectorBridge$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.ImageCollectorBridge.this.m278xd3a9452e(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ImageGridAdapter extends BaseAdapter {
        private final List<ImageRef> refs;
        private final boolean selectable;

        ImageGridAdapter(List<ImageRef> list, boolean z) {
            this.refs = list;
            this.selectable = z;
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return this.refs.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return this.refs.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            FrameLayout frameLayout;
            ImageHolder imageHolder;
            int imageColumns = (this.selectable && MainActivity.this.selectionMode) ? MainActivity.TAB_LESSONS : MainActivity.this.imageColumns();
            int dp = ((MainActivity.this.getResources().getDisplayMetrics().widthPixels - MainActivity.this.dp(MainActivity.TAB_PROFILE)) - MainActivity.this.dp((imageColumns - 1) * 3)) / imageColumns;
            int min = (this.selectable && MainActivity.this.selectionMode) ? Math.min(dp, Math.max(MainActivity.this.dp(56), ((int) (MainActivity.this.getResources().getDisplayMetrics().heightPixels * 0.62f)) / MainActivity.TAB_LESSONS)) : dp;
            int i2 = 8;
            if ((view instanceof FrameLayout) && (view.getTag() instanceof ImageHolder)) {
                frameLayout = (FrameLayout) view;
                imageHolder = (ImageHolder) view.getTag();
            } else {
                frameLayout = new FrameLayout(MainActivity.this);
                imageHolder = new ImageHolder();
                imageHolder.image = new ImageView(MainActivity.this);
                imageHolder.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageHolder.image.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
                frameLayout.addView(imageHolder.image, new FrameLayout.LayoutParams(-1, -1));
                imageHolder.check = MainActivity.this.text("✓", 18.0f, Ui.ACCENT_TEXT, true);
                imageHolder.check.setGravity(17);
                imageHolder.check.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 20));
                FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(MainActivity.this.dp(34), MainActivity.this.dp(34));
                layoutParams.gravity = 8388661;
                layoutParams.setMargins(0, MainActivity.this.dp(MainActivity.TAB_PROFILE), MainActivity.this.dp(MainActivity.TAB_PROFILE), 0);
                imageHolder.check.setLayoutParams(layoutParams);
                frameLayout.addView(imageHolder.check);
                imageHolder.noteBadge = MainActivity.this.text("✎", 15.0f, Ui.ACCENT_TEXT, true);
                imageHolder.noteBadge.setGravity(17);
                imageHolder.noteBadge.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 16));
                FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(MainActivity.this.dp(28), MainActivity.this.dp(28));
                layoutParams2.gravity = 8388659;
                layoutParams2.setMargins(MainActivity.this.dp(MainActivity.TAB_PROFILE), MainActivity.this.dp(MainActivity.TAB_PROFILE), 0, 0);
                imageHolder.noteBadge.setLayoutParams(layoutParams2);
                frameLayout.addView(imageHolder.noteBadge);
                imageHolder.titleLabel = MainActivity.this.text("", 12.0f, Ui.TEXT, true);
                imageHolder.titleLabel.setSingleLine(true);
                imageHolder.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
                imageHolder.titleLabel.setPadding(MainActivity.this.dp(8), MainActivity.this.dp(3), MainActivity.this.dp(8), MainActivity.this.dp(3));
                imageHolder.titleLabel.setBackground(MainActivity.this.roundedBg(-1291845632, 8));
                FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(-2, -2);
                layoutParams3.gravity = 8388691;
                layoutParams3.setMargins(MainActivity.this.dp(MainActivity.TAB_PROFILE), 0, MainActivity.this.dp(MainActivity.TAB_PROFILE), MainActivity.this.dp(MainActivity.TAB_PROFILE));
                imageHolder.titleLabel.setLayoutParams(layoutParams3);
                frameLayout.addView(imageHolder.titleLabel);
                imageHolder.dragBadge = MainActivity.this.text("⠿", 17.0f, Ui.ACCENT_TEXT, true);
                imageHolder.dragBadge.setGravity(17);
                imageHolder.dragBadge.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 18));
                FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(MainActivity.this.dp(32), MainActivity.this.dp(32));
                layoutParams4.gravity = 8388661;
                layoutParams4.setMargins(0, MainActivity.this.dp(MainActivity.TAB_PROFILE), MainActivity.this.dp(MainActivity.TAB_PROFILE), 0);
                imageHolder.dragBadge.setLayoutParams(layoutParams4);
                frameLayout.addView(imageHolder.dragBadge);
                frameLayout.setTag(imageHolder);
            }
            frameLayout.setLayoutParams(new AbsListView.LayoutParams(dp, min));
            ImageRef imageRef = this.refs.get(i);
            MainActivity.this.loadThumbInto(imageHolder.image, imageRef.item);
            imageHolder.noteBadge.setVisibility(imageRef.item.hasNote() ? 0 : 8);
            if (imageRef.item.hasTitle()) {
                imageHolder.titleLabel.setText(imageRef.item.title.trim());
                imageHolder.titleLabel.setVisibility(0);
            } else {
                imageHolder.titleLabel.setVisibility(8);
            }
            boolean z = this.selectable && MainActivity.this.selectionMode && MainActivity.this.selectedIds.contains(imageRef.item.id);
            imageHolder.check.setVisibility(z ? 0 : 8);
            boolean z2 = this.selectable && MainActivity.this.reorderImagesMode && i == MainActivity.this.dragFromPosition;
            TextView textView = imageHolder.dragBadge;
            if (this.selectable && MainActivity.this.reorderImagesMode) {
                i2 = 0;
            }
            textView.setVisibility(i2);
            imageHolder.image.setAlpha(z2 ? 0.35f : (MainActivity.this.selectionMode && this.selectable && !z) ? 0.55f : 1.0f);
            return frameLayout;
        }
    }

    private static final class ImageHolder {
        TextView check;
        TextView dragBadge;
        ImageView image;
        TextView noteBadge;
        TextView titleLabel;

        private ImageHolder() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class ImageRef {
        final Store.ImageItem item;
        final Store.Topic topic;

        ImageRef(Store.Topic topic, Store.ImageItem imageItem) {
            this.topic = topic;
            this.item = imageItem;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class ImportProgress {
        volatile boolean cancelled = false;
        ProgressBar bar;
        AlertDialog dialog;
        TextView label;

        private ImportProgress() {
        }
    }

    private final class MiniPlayerDragListener implements View.OnTouchListener {
        private float downRawX;
        private float downRawY;
        private final boolean isPill;
        private boolean moved;
        private int startLeft;
        private int startTop;

        MiniPlayerDragListener(boolean z) {
            this.isPill = z;
        }

        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View view, MotionEvent motionEvent) {
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) MainActivity.this.miniPlayerView.getLayoutParams();
            int actionMasked = motionEvent.getActionMasked();
            if (actionMasked == 0) {
                this.downRawX = motionEvent.getRawX();
                this.downRawY = motionEvent.getRawY();
                this.startLeft = layoutParams.leftMargin;
                this.startTop = layoutParams.topMargin;
                this.moved = false;
                return true;
            }
            if (actionMasked != 1) {
                if (actionMasked == 2) {
                    float rawX = motionEvent.getRawX() - this.downRawX;
                    float rawY = motionEvent.getRawY() - this.downRawY;
                    if (!this.moved && Math.hypot(rawX, rawY) > MainActivity.this.dp(8)) {
                        this.moved = true;
                    }
                    if (this.moved) {
                        int max = Math.max(0, MainActivity.this.root.getWidth() - MainActivity.this.miniPlayerView.getWidth());
                        int max2 = Math.max(0, MainActivity.this.root.getHeight() - MainActivity.this.miniPlayerView.getHeight());
                        layoutParams.leftMargin = MainActivity.clampInt(Math.round(this.startLeft + rawX), 0, max);
                        layoutParams.topMargin = MainActivity.clampInt(Math.round(this.startTop + rawY), 0, max2);
                        MainActivity.this.miniPlayerView.setLayoutParams(layoutParams);
                    }
                    return true;
                }
                if (actionMasked != 3) {
                    return false;
                }
            }
            if (this.moved) {
                MainActivity.this.snapMiniPlayerToEdge();
            } else if (this.isPill && motionEvent.getActionMasked() == 1) {
                MainActivity.this.setMiniPlayerCollapsed(false);
            }
            return true;
        }
    }

    private static final class ReorderShadowBuilder extends View.DragShadowBuilder {
        private final int touchX;
        private final int touchY;

        ReorderShadowBuilder(View view, int i, int i2) {
            super(view);
            this.touchX = i;
            this.touchY = i2;
        }

        @Override // android.view.View.DragShadowBuilder
        public void onDrawShadow(Canvas canvas) {
            View view = getView();
            float alpha = view.getAlpha();
            view.setAlpha(1.0f);
            view.draw(canvas);
            view.setAlpha(alpha);
        }

        @Override // android.view.View.DragShadowBuilder
        public void onProvideShadowMetrics(Point point, Point point2) {
            View view = getView();
            point.set(view.getWidth(), view.getHeight());
            point2.set(Math.max(0, Math.min(view.getWidth(), this.touchX)), Math.max(0, Math.min(view.getHeight(), this.touchY)));
        }
    }

    private static final class ScannedBook {
        String documentId = null;
        String folderPath = null;
        String id = null;
        long modified;
        long size;
        String title = null;
        String uri = null;

        private ScannedBook() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class TrashRow {
        Runnable deletePermanently;
        long deletedAt;
        String emoji = null;
        Runnable restore;
        String restoreToast = null;
        String subtitle = null;
        Store.Book thumbBook;
        Store.ImageItem thumbImage;
        String title = null;

        private TrashRow() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acceptBreakPause() {
        accumulateStudyTime();
        long currentTimeMillis = System.currentTimeMillis();
        this.store.breakPauseEndsAt = StudyUtil.pauseEndsAt(currentTimeMillis);
        Store store = this.store;
        store.nextBreakReminderAt = StudyUtil.nextAfterPause(store.breakPauseEndsAt, this.store.breakIntervalMinutes);
        Store store2 = this.store;
        store2.breakSessionStartedAt = store2.breakPauseEndsAt;
        this.store.breakSnoozeCount = 0;
        this.store.save();
        this.activeStudyBoard = null;
        hideMascotCard();
        scheduleBreakAlarms();
        toast("Pausa de 5 min, safado 💧 Eu te chamo quando acabar.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void accumulateStudyTime() {
        if (this.store == null) {
            return;
        }
        long elapsedRealtime = SystemClock.elapsedRealtime();
        long j = this.lastStudyTickElapsed;
        if (j == 0) {
            this.lastStudyTickElapsed = elapsedRealtime;
            this.activeStudyBoard = isStudyingNow() ? this.currentBoard : null;
            return;
        }
        long j2 = elapsedRealtime - j;
        this.lastStudyTickElapsed = elapsedRealtime;
        if (this.activeStudyBoard == null || !this.appForeground || j2 <= 0 || this.store.breakPauseEndsAt > System.currentTimeMillis()) {
            this.studyRemainderMs = 0L;
        } else {
            long j3 = j2 + this.studyRemainderMs;
            long j4 = j3 / 1000;
            this.studyRemainderMs = j3 % 1000;
            if (j4 > 0) {
                this.store.addStudySeconds(this.activeStudyBoard, j4, System.currentTimeMillis());
                // não reescreve o data.json inteiro a cada 15s: persiste a
                // cada 90s e no onPause (que força zerando lastStudySaveElapsed)
                this.studyUnsaved = true;
                if (elapsedRealtime - this.lastStudySaveElapsed >= 90000L) {
                    this.lastStudySaveElapsed = elapsedRealtime;
                    this.studyUnsaved = false;
                    saveStoreAsyncCoalesced();
                }
            }
        }
        this.activeStudyBoard = isStudyingNow() ? this.currentBoard : null;
    }

    private WebView activeSocialWebView() {
        WebView webView = this.socialPopupWebView;
        return webView != null ? webView : this.socialWebView;
    }

    private int adaptiveColumns(int i, int i2, int i3) {
        return (isLandscape() || isWide()) ? Math.min(i3, Math.max(i, (screenWidthDp() - 32) / Math.max(48, i2))) : i;
    }

    private boolean isPatoncio() {
        return "patoncio".equals(this.store.mascotId);
    }

    private String mascotName() {
        return isPatoncio() ? "PATÔNCIO" : "XEREKA";
    }

    private void addBreakReminderSection(LinearLayout linearLayout) {
        String str = null;
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(0, dp(30), 0, dp(TAB_PROFILE));
        if (isPatoncio()) {
            GifView gv = new GifView(this, "mascotes/patoncio-timer.gif");
            gv.setLayoutParams(new LinearLayout.LayoutParams(dp(84), dp(84)));
            linearLayout2.addView(gv);
        } else {
            linearLayout2.addView(mascotImageView(84));
        }
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(12), 0, 0, 0);
        linearLayout3.addView(text("🕐  Mascote de pausas — " + mascotName(), 22.0f, Ui.TEXT, true));
        TextView text = text(isPatoncio() ? "Sou eu, o PATÔNCIO 🦆 Apareço de tempos em tempos pra te lembrar de pausar, beber água e relaxar." : "Sou eu, a XEREKA 😏 Apareço de tempos em tempos pra te lembrar de pausar, beber água e relaxar.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_LESSONS), 0, 0);
        linearLayout3.addView(text);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        LinearLayout mascotRow = new LinearLayout(this);
        mascotRow.setOrientation(0);
        mascotRow.setPadding(0, dp(6), 0, dp(6));
        Button xerekaBtn = chip("🐸 XEREKA", !isPatoncio());
        xerekaBtn.setOnClickListener(v -> { this.store.mascotId = "xereka"; this.store.save(); renderPreservingScroll(); });
        mascotRow.addView(xerekaBtn);
        Button patoncioBtn = chip("🦆 PATÔNCIO", isPatoncio());
        patoncioBtn.setOnClickListener(v -> { this.store.mascotId = "patoncio"; this.store.save(); renderPreservingScroll(); });
        mascotRow.addView(patoncioBtn);
        linearLayout.addView(mascotRow);
        Switch r0 = new Switch(this);
        r0.setText("Lembretes de pausa");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(this.store.breakRemindersEnabled);
        linearLayout.addView(r0);
        long currentTimeMillis = System.currentTimeMillis();
        if (!this.store.breakRemindersEnabled) {
            str = "Desativados: eu não apareço. Liga aqui ou escolhe um tempo ao abrir uma prancheta.";
        } else if (this.store.breakPauseEndsAt > currentTimeMillis) {
            str = "Você está de pausa até " + clockTime(this.store.breakPauseEndsAt) + ". Depois eu te lembro de novo em " + this.store.breakIntervalMinutes + " min.";
        } else if (this.store.nextBreakReminderAt > currentTimeMillis) {
            StringBuilder sb = new StringBuilder("Próximo lembrete em ");
            sb.append(StudyUtil.minutesUntil(this.store.nextBreakReminderAt, currentTimeMillis));
            sb.append(" min (");
            sb.append(clockTime(this.store.nextBreakReminderAt));
            sb.append(")");
            sb.append((this.store.breakBoardName == null || this.store.breakBoardName.isEmpty()) ? "." : ", estudando \"" + this.store.breakBoardName + "\".");
            str = sb.toString();
        } else {
            str = "Nenhum lembrete agendado agora: ao abrir uma prancheta eu pergunto em quanto tempo devo aparecer.";
        }
        TextView text2 = text(str, 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        TextView text3 = text("Intervalo padrão", 15.0f, Ui.TEXT, true);
        text3.setPadding(0, dp(14), 0, dp(TAB_PROFILE));
        linearLayout.addView(text3);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        int[] iArr = {15, 25, 45, 60};
        for (int i = 0; i < TAB_LESSONS; i++) {
            int i2 = iArr[i];
            Button chip = chip(i2 + " min", i2 == this.store.breakIntervalMinutes);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
            layoutParams.rightMargin = dp(8);
            chip.setLayoutParams(layoutParams);
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda313
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m4x19ddd2b(i2, view);
                }
            });
            linearLayout4.addView(chip);
        }
        Button chip2 = chip("Outro…", false);
        chip2.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(38)));
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda314
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m5x75dd158a(view);
            }
        });
        linearLayout4.addView(chip2);
        linearLayout.addView(linearLayout4);
        Button bigButton = bigButton("😏  Chamar a mascote agora (testar)", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams2.topMargin = dp(14);
        bigButton.setLayoutParams(layoutParams2);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda315
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m6xea1c4de9(view);
            }
        });
        linearLayout.addView(bigButton);
        if (!hasNotificationPermission()) {
            Button bigButton2 = bigButton("🔔  Permitir notificações de pausa", true);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(54));
            layoutParams3.topMargin = dp(8);
            bigButton2.setLayoutParams(layoutParams3);
            bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda316
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m7xe78b2613(view);
                }
            });
            linearLayout.addView(bigButton2);
            TextView text4 = text("Sem a permissão, eu só apareço com o app aberto. Com ela, aviso também em segundo plano.", 12.0f, Ui.TEXT_DIM, false);
            text4.setPadding(0, dp(8), 0, 0);
            linearLayout.addView(text4);
        }
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda317
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m8x5bca5e72(compoundButton, z);
            }
        });
    }

    private void addFolderSelectionToBoard(Store.Topic topic, final List<Store.ImageItem> list) {
        if (list.isEmpty()) {
            return;
        }
        if (this.store.boards.size() == 1) {
            addImagesToBoardAndOpen(list, this.store.boards.get(0), true);
        } else if (this.store.boards.size() > 1) {
            boardPickerDialog("Adicionar a qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda128
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m9xec34a6df(list, (Store.Board) obj);
                }
            });
        } else {
            promptName("Nova prancheta", topic.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda129
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m10x6073df3e(list, (String) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: addImageToBoard, reason: merged with bridge method [inline-methods] */
    public void m44lambda$chooseBoardForImage$59$comvictorvictorcriaMainActivity(Store.ImageItem imageItem, final Store.Board board) {
        Iterator<Store.BoardItem> it = board.items.iterator();
        while (it.hasNext()) {
            if (it.next().imageId.equals(imageItem.id)) {
                themedDialog().setTitle("Já está lá").setMessage("Esta imagem já está na prancheta \"" + board.name + "\", então não dupliquei.").setPositiveButton("Abrir prancheta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda181
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i) {
                        MainActivity.this.m11lambda$addImageToBoard$60$comvictorvictorcriaMainActivity(board, dialogInterface, i);
                    }
                }).setNegativeButton("Continuar aqui", (DialogInterface.OnClickListener) null).show();
                return;
            }
        }
        float aspectHeight = aspectHeight(this.store.imageFile(imageItem), 240.0f);
        float[] freeBoardPosition = freeBoardPosition(board, 240.0f, aspectHeight);
        board.items.add(new Store.BoardItem(UUID.randomUUID().toString(), imageItem.id, freeBoardPosition[0], freeBoardPosition[1], 240.0f, aspectHeight));
        this.store.save();
        themedDialog().setTitle("Adicionada à prancheta").setMessage("Imagem adicionada à prancheta \"" + board.name + "\".").setPositiveButton("Abrir prancheta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda182
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m12lambda$addImageToBoard$61$comvictorvictorcriaMainActivity(board, dialogInterface, i);
            }
        }).setNegativeButton("Continuar aqui", (DialogInterface.OnClickListener) null).show();
    }

    private void addImagesToBoardAndOpen(List<Store.ImageItem> list, Store.Board board, boolean z) {
        String str = null;
        float f;
        HashSet hashSet = new HashSet();
        float f2 = 40.0f;
        float f3 = 40.0f;
        for (Store.BoardItem boardItem : board.items) {
            hashSet.add(boardItem.imageId);
            f3 = Math.max(f3, boardItem.y + boardItem.h + 40.0f);
        }
        ArrayList arrayList = new ArrayList();
        int i = 0;
        for (Store.ImageItem imageItem : list) {
            if (hashSet.contains(imageItem.id)) {
                i++;
            } else {
                arrayList.add(imageItem);
                hashSet.add(imageItem.id);
            }
        }
        float f4 = f3;
        int i2 = 0;
        float f5 = 0.0f;
        while (i2 < arrayList.size()) {
            if (i2 <= 0 || i2 % TAB_LESSONS != 0) {
                f = f5;
            } else {
                f4 += f5 + f2;
                f = 0.0f;
            }
            Store.ImageItem imageItem2 = (Store.ImageItem) arrayList.get(i2);
            float aspectHeight = aspectHeight(this.store.imageFile(imageItem2), 240.0f);
            board.items.add(new Store.BoardItem(UUID.randomUUID().toString(), imageItem2.id, ((i2 % TAB_LESSONS) * 280.0f) + f2, f4, 240.0f, aspectHeight));
            f5 = Math.max(f, aspectHeight);
            i2++;
            f2 = 40.0f;
        }
        if (z && !arrayList.isEmpty()) {
            float min = Math.min(1.0f, Math.max(0.35f, (getResources().getDisplayMetrics().widthPixels - dp(32)) / 1120.0f));
            board.scale = min;
            board.tx = dp(16) - (40.0f * min);
            board.ty = dp(16) - (f3 * min);
        }
        this.store.save();
        exitSelection();
        this.viewerOpen = false;
        this.currentTopic = null;
        openBoard(board);
        StringBuilder sb = new StringBuilder();
        sb.append(arrayList.size());
        sb.append(arrayList.size() == 1 ? " imagem adicionada" : " imagens adicionadas");
        sb.append(" à prancheta \"");
        sb.append(board.name);
        sb.append("\".");
        if (i > 0) {
            StringBuilder sb2 = new StringBuilder(" ");
            sb2.append(i);
            sb2.append(i == 1 ? " já estava lá." : " já estavam lá.");
            str = sb2.toString();
        } else {
            str = "";
        }
        sb.append(str);
        toast(sb.toString());
    }

    private void addLessonCards(LinearLayout linearLayout, List<NetUtil.Video> list) {
        if (!isWide()) {
            Iterator<NetUtil.Video> it = list.iterator();
            while (it.hasNext()) {
                linearLayout.addView(lessonCard(it.next()));
            }
            return;
        }
        for (int i = 0; i < list.size(); i += 2) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.addView(lessonCard(list.get(i)), new LinearLayout.LayoutParams(0, -2, 1.0f));
            int i2 = i + 1;
            if (i2 < list.size()) {
                LinearLayout lessonCard = lessonCard(list.get(i2));
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                layoutParams.leftMargin = dp(12);
                linearLayout2.addView(lessonCard, layoutParams);
            } else {
                linearLayout2.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
            }
            linearLayout.addView(linearLayout2);
        }
    }

    private void addBackupSection(LinearLayout linearLayout) {
        TextView title = text("💾  Backup do perfil", 22.0f, Ui.TEXT, true);
        title.setPadding(0, dp(30), 0, dp(10));
        linearLayout.addView(title);
        linearLayout.addView(text("Ao salvar, você escolhe o que entra: todos os dados e configurações (100% do app: foto/capa de perfil, paletas, pranchetas com os arquivos, pastas, imagens, livros, aulas, sites salvos, tema, ordem do menu, posições dos botões, mascote e estudo), apenas mídias, ou apenas sites e redes sociais. Restaurar respeita o escopo do arquivo: backup parcial não apaga o resto.", 13.0f, Ui.TEXT_DIM, false));
        Button exportBtn = chip("⬆ Exportar backup…", true);
        exportBtn.setOnClickListener(v -> showBackupScopeDialog("Exportar backup", (scope, leve) -> {
            this.pendingExportScope = scope;
            this.pendingExportLeve = leve;
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            intent.putExtra(Intent.EXTRA_TITLE, BackupUtil.fileNameFor(scope, leve));
            startActivityForResult(intent, REQ_EXPORT_BACKUP);
        }));
        linearLayout.addView(exportBtn);
        Button importBtn = chip("⬇ Importar backup e restaurar", false);
        importBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            startActivityForResult(intent, REQ_IMPORT_BACKUP);
        });
        linearLayout.addView(importBtn);
        Button autoBtn = chip("📁 Backup de todos os dados na pasta do celular", false);
        autoBtn.setOnClickListener(v -> new Thread(() -> {
            String path = BackupUtil.autoBackupToPhone(this);
            runOnUiThread(() -> toast(path != null
                    ? "Backup salvo em " + path + " — essa pasta fica mesmo se desinstalar o app."
                    : "Não consegui salvar o backup na pasta do celular."));
        }).start());
        linearLayout.addView(autoBtn);
        linearLayout.addView(text("Salva todos os dados (versão leve, só caminhos/URLs) na pasta Download/VICTOR CRIA do celular, que continua lá mesmo se desinstalar o app. Faça quando quiser — sem avisos automáticos.", 13.0f, Ui.TEXT_DIM, false));
        Button updateBtn = chip("🔄 Verificar atualização (GitHub)", false);
        updateBtn.setOnClickListener(v -> UpdateUtil.checkForUpdate(this, true));
        linearLayout.addView(updateBtn);
        Button museUpdateBtn = chip("🔄 Verificar atualização (Muse)", false);
        museUpdateBtn.setOnClickListener(v -> UpdateUtil.checkMuseUpdate(this, true));
        linearLayout.addView(museUpdateBtn);
        linearLayout.addView(text("Dois canais de atualização: GitHub e Muse. Se um mudar de diretrizes ou sair do ar, o outro continua funcionando.", 13.0f, Ui.TEXT_DIM, false));
        Button clearCacheBtn = chip("🧹 Limpar cache", false);
        clearCacheBtn.setOnClickListener(v -> askClearCache());
        linearLayout.addView(clearCacheBtn);
        linearLayout.addView(text("O cache é só cópia temporária para abrir rápido (miniaturas, páginas de PDF, prancheta e capa), com teto travado de ~100 MB no total: ao encher, o app despeja o que não usa há mais tempo, sem travar e sem perder nada seu. Limpar apaga só essas cópias — pastas, pranchetas, paletas e backups ficam intactos; a próxima abertura só fica um pouquinho mais lenta enquanto ele recria.", 13.0f, Ui.TEXT_DIM, false));
    }

    /** Bytes dos caches em memória (miniaturas + PDF + prancheta + capa + roda). */
    private long memoryCacheBytes() {
        long total = this.thumbCache.size() + ColorWheelView.cachedWheelBytes();
        synchronized (this.readerPageCache) {
            for (Bitmap b : this.readerPageCache.values()) total += b.getByteCount();
        }
        if (this.boardView != null) total += this.boardView.cacheBytes();
        if (this.coverCache != null) total += this.coverCache.getByteCount();
        if (this.themePhotoBase != null) total += this.themePhotoBase.getByteCount();
        if (this.themePhotoDisplay != null && this.themePhotoDisplay != this.themePhotoBase)
            total += this.themePhotoDisplay.getByteCount();
        return total;
    }

    /** Pastas de cache temporário em disco (miniaturas recriáveis). */
    private java.io.File[] diskCacheDirs() {
        java.io.File base = getCacheDir();
        return new java.io.File[]{
                new java.io.File(base, "thumbs"),
                new java.io.File(base, "book-thumbs"),
                new java.io.File(base, "yt-thumbs"),
                new java.io.File(base, "web-thumbs")};
    }

    private static long dirBytes(java.io.File dir) {
        long total = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            total += f.isDirectory() ? dirBytes(f) : f.length();
        }
        return total;
    }

    private static long deleteDirContents(java.io.File dir) {
        long freed = 0;
        java.io.File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return 0;
        for (java.io.File f : files) {
            if (f.isDirectory()) {
                freed += deleteDirContents(f);
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) freed += len;
            }
        }
        return freed;
    }

    private static String formatMb(long bytes) {
        return String.format(java.util.Locale.forLanguageTag("pt-BR"),
                "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /** 🧹 Limpar cache: confirma, apaga só caches temporários (memória +
     *  miniaturas em disco) e avisa quanto liberou. Nunca toca em pastas,
     *  pranchetas, paletas, livros, dados nem backups do usuário. */
    private void askClearCache() {
        long memory = memoryCacheBytes();
        themedDialog().setTitle("🧹 Limpar cache?")
                .setMessage("Apaga só as cópias temporárias (miniaturas, páginas de PDF, prancheta e capa — teto de ~100 MB; agora ocupando cerca de "
                        + formatMb(memory) + " na memória, mais as miniaturas guardadas no celular).\n\nSuas pastas, pranchetas, paletas, livros e backups NÃO são apagados. A próxima abertura fica um pouquinho mais lenta enquanto o app recria as cópias.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Limpar", (dialog, which) -> {
                    long before = memoryCacheBytes();
                    this.thumbCache.evictAll();
                    synchronized (this.readerPageCache) { this.readerPageCache.clear(); }
                    if (this.boardView != null) this.boardView.clearCache();
                    this.coverCache = null;
                    this.coverCacheStamp = -1L;
                    ColorWheelView.clearCachedWheel();
                    for (SocialTab tab : new java.util.ArrayList<>(this.socialTabs.values())) {
                        if (tab.webView != null) {
                            try { tab.webView.clearCache(true); } catch (Exception ignored) { }
                        }
                    }
                    if (this.socialWebView != null && this.socialTabs.isEmpty()) {
                        try { this.socialWebView.clearCache(true); } catch (Exception ignored) { }
                    }
                    long freedMemory = Math.max(0, before - memoryCacheBytes());
                    new Thread(() -> {
                        long freedDisk = 0;
                        for (java.io.File dir : diskCacheDirs()) {
                            freedDisk += deleteDirContents(dir);
                            dir.mkdirs();
                        }
                        long total = freedMemory + freedDisk;
                        runOnUiThread(() -> toast(total > 0
                                ? "🧹 Cache limpo: " + formatMb(total) + " liberados. Seus dados continuam intactos."
                                : "🧹 Cache já estava limpo."));
                    }).start();
                })
                .show();
    }

    private void addMiniPlayerSection(LinearLayout linearLayout) {
        addBackupSection(linearLayout);
        TextView text = text("🎵  Mini player de música", 22.0f, Ui.TEXT, true);
        text.setPadding(0, dp(30), 0, dp(TAB_PROFILE));
        linearLayout.addView(text);
        Switch r0 = new Switch(this);
        r0.setText("Mini player discreto");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(this.store.miniPlayerEnabled);
        linearLayout.addView(r0);
        final boolean hasNotificationListenerAccess = hasNotificationListenerAccess();
        final TextView text2 = text("", 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda57
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m13x16901482(text2, hasNotificationListenerAccess);
            }
        };
        runnable.run();
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda58
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m14x8acf4ce1(runnable, compoundButton, z);
            }
        });
        TextView text3 = text("O acesso é o de \"ouvinte de notificações\" do Android — é a chave que o sistema exige para liberar a sessão de mídia. O VICTOR CRIA não lê, não guarda e não usa o conteúdo das suas notificações; o serviço declarado é mínimo e vazio. Você pode revogar quando quiser nas configurações do Android.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, dp(8), 0, 0);
        linearLayout.addView(text3);
        if (hasNotificationListenerAccess) {
            TextView text4 = text("✓  Acesso concedido. Toque uma música em outro app e volte para cá: o mini player aparece sozinho.", 13.0f, Ui.SELECT, true);
            text4.setPadding(0, dp(10), 0, 0);
            linearLayout.addView(text4);
        } else {
            Button bigButton = bigButton("🎵  Conceder acesso ao mini player", true);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(54));
            layoutParams.topMargin = dp(12);
            bigButton.setLayoutParams(layoutParams);
            bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda59
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m15xff0e8540(view);
                }
            });
            linearLayout.addView(bigButton);
        }
    }

    private void addSocialLinksSection(LinearLayout linearLayout) {
        TextView text = text("Redes sociais", 22.0f, Ui.TEXT, true);
        text.setPadding(0, dp(30), 0, dp(TAB_PROFILE));
        linearLayout.addView(text);
        linearLayout.addView(text("Guarde o link de qualquer site — Pinterest, Instagram, galeria de referências ou outro — e abra aqui dentro do app, como um extensor, sem filtro de sites. Navegando por lá, toque em \"⬇ Baixar imagens desta tela\": você escolhe uma, várias ou todas as imagens carregadas — sem limite de quantidade — e elas são baixadas para a pasta do app que você escolher (dá para criar a pasta na hora), não para a galeria do celular. Depois funcionam offline e na Prancheta, coladas com suas outras ideias. Para ver muito mais imagens de uma vez, use o botão \"▦ Grade 6×6\" ou o gesto de pinça lá dentro: pinçar fechando aumenta as colunas (até 8), abrindo diminui.", 13.0f, Ui.TEXT_DIM, false));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(12), 0, 0);
        Button chip = chip("📌 Pinterest", false);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda133
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m16x93e2321f(view);
            }
        });
        linearLayout2.addView(chip);
        Button chip2 = chip("📷 Instagram", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams.leftMargin = dp(8);
        chip2.setLayoutParams(layoutParams);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda134
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m17x8216a7e(view);
            }
        });
        linearLayout2.addView(chip2);
        Button chip3 = chip("+ Outra rede", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams2.leftMargin = dp(8);
        chip3.setLayoutParams(layoutParams2);
        chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda135
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m18x7c60a2dd(view);
            }
        });
        linearLayout2.addView(chip3);
        linearLayout.addView(linearLayout2);
        if (this.store.socialLinks.isEmpty()) {
            TextView text2 = text("Nenhuma rede salva ainda. Toque em Pinterest ou Instagram acima e cole o link do seu perfil.", 13.0f, Ui.TEXT_DIM, false);
            text2.setPadding(0, dp(12), 0, 0);
            linearLayout.addView(text2);
        } else {
            Iterator<Store.SocialLink> it = this.store.socialLinks.iterator();
            while (it.hasNext()) {
                linearLayout.addView(socialLinkRow(it.next()));
            }
        }
        // bancos de referência prontos para estudo
        TextView refTitle = text("🎯 Bancos de referência", 15.0f, Ui.TEXT, true);
        refTitle.setPadding(0, dp(16), 0, dp(6));
        linearLayout.addView(refTitle);
        String[][] refs = {
            {"🧍 Poses gestuais", "https://www.posemaniacs.com/"},
            {"✋ Mãos e anatomia", "https://www.pinterest.com/search/pins/?q=hand%20anatomy%20reference"},
            {"🙂 Rostos e expressões", "https://www.pinterest.com/search/pins/?q=face%20expressions%20reference%20drawing"},
            {"🦴 Anatomia humana", "https://www.pinterest.com/search/pins/?q=human%20anatomy%20reference%20art"},
            {"👗 Roupas e dobras", "https://www.pinterest.com/search/pins/?q=clothing%20folds%20reference%20drawing"},
            {"🏙️ Perspectiva e cenários", "https://www.pinterest.com/search/pins/?q=perspective%20background%20reference%20anime"}
        };
        for (String[] r : refs) {
            Button rb = chip(r[0], false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, dp(44));
            rlp.bottomMargin = dp(6);
            rb.setLayoutParams(rlp);
            rb.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            rb.setPadding(dp(14), 0, dp(14), 0);
            rb.setOnClickListener(v -> {
                Store.SocialLink link = new Store.SocialLink(
                        java.util.UUID.randomUUID().toString(), r[0], r[1]);
                openSocialLink(link);
            });
            linearLayout.addView(rb);
        }
        TextView text3 = text("Precisa de internet para abrir as redes; as imagens já baixadas e o resto do app seguem offline. Você pode logar aqui dentro, na página oficial da rede: a sessão fica salva pelos cookies, como num navegador, para voltar logado — o app não guarda sua senha. Se o login com Google for bloqueado pelo próprio Google neste navegador embutido, entre com o email e a senha da rede (ex.: Pinterest) aqui dentro. O app não contorna CAPTCHA nem verificações.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, dp(10), 0, 0);
        linearLayout.addView(text3);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r7v1 */
    /* JADX WARN: Type inference failed for: r7v2, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r7v7 */
    private void addStudyTimeSection(LinearLayout linearLayout) {
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(0, dp(30), 0, dp(8));
        linearLayout2.addView(mascotImageView(64));
        LinearLayout linearLayout3 = new LinearLayout(this);
        int r7 = 1;
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(12), 0, 0, 0);
        linearLayout3.addView(text("📊  Tempo de estudo", 22.0f, Ui.TEXT, true));
        TextView text = text("Quanto você se dedicou a cada prancheta/tópico.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_LESSONS), 0, 0);
        linearLayout3.addView(text);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        String[] strArr = {"Hoje", "7 dias", "Total"};
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        int i = 0;
        while (i < 3) {
            Button chip = chip(strArr[i], i == this.studyStatsPeriod);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
            layoutParams.rightMargin = dp(8);
            chip.setLayoutParams(layoutParams);
            final int fi = i;
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda319
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m19xc69325b6(fi, view);
                }
            });
            linearLayout4.addView(chip);
            i++;
        }
        linearLayout.addView(linearLayout4);
        HashMap hashMap = new HashMap();
        for (Store.Board board : this.store.boards) {
            hashMap.put(board.id, board.name);
        }
        ArrayList arrayList = new ArrayList();
        for (StudyUtil.Entry entry : this.store.studyTime) {
            arrayList.add(new StudyUtil.Entry(entry.day, entry.boardId, hashMap.containsKey(entry.boardId) ? (String) hashMap.get(entry.boardId) : entry.boardName, entry.seconds));
        }
        List<StudyUtil.Total> aggregate = StudyUtil.aggregate(arrayList, this.studyStatsPeriod, System.currentTimeMillis());
        if (aggregate.isEmpty()) {
            linearLayout.addView(emptyMessage("Ainda não registrei tempo de estudo neste período, safado.\n\nAbra uma prancheta e estude um pouco: eu conto o tempo com ela aberta e o app em primeiro plano (a pausa não conta)."));
            return;
        }
        TextView text2 = text("Total do período: " + StudyUtil.formatDuration(StudyUtil.totalSeconds(aggregate)), 15.0f, Ui.TEXT, true);
        text2.setPadding(0, dp(12), 0, dp(TAB_LESSONS));
        linearLayout.addView(text2);
        int[] iArr = {-19712, -11549705, -8271996, -749647, -4560696, -30107, -11684180, -6190977};
        long max = Math.max(1L, aggregate.get(0).seconds);
        int i2 = 0;
        while (i2 < aggregate.size()) {
            StudyUtil.Total total = aggregate.get(i2);
            LinearLayout linearLayout5 = new LinearLayout(this);
            linearLayout5.setOrientation(r7);
            linearLayout5.setPadding(0, dp(10), 0, 0);
            LinearLayout linearLayout6 = new LinearLayout(this);
            linearLayout6.setOrientation(0);
            linearLayout6.setGravity(16);
            TextView text3 = text((total.boardName == null || total.boardName.isEmpty()) ? "Prancheta" : total.boardName, 14.0f, Ui.TEXT, true);
            text3.setSingleLine(true);
            text3.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout6.addView(text3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout6.addView(text(StudyUtil.formatDuration(total.seconds), 14.0f, Ui.TEXT_DIM, true));
            linearLayout5.addView(linearLayout6);
            LinearLayout linearLayout7 = new LinearLayout(this);
            linearLayout7.setOrientation(0);
            linearLayout7.setBackground(roundedBg(Ui.SURFACE_ALT, 8));
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(16));
            layoutParams2.topMargin = dp(5);
            linearLayout7.setLayoutParams(layoutParams2);
            float max2 = Math.max(0.02f, total.seconds / max);
            View view = new View(this);
            view.setBackground(roundedBg(iArr[i2 % 8], 8));
            linearLayout7.addView(view, new LinearLayout.LayoutParams(0, -1, max2));
            linearLayout7.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1.0f - max2));
            linearLayout5.addView(linearLayout7);
            linearLayout.addView(linearLayout5);
            i2++;
            r7 = 1;
        }
        TextView text4 = text("Conta só o tempo com a prancheta aberta e o app em primeiro plano; a pausa do mascote fica de fora.", 12.0f, Ui.TEXT_DIM, false);
        text4.setPadding(0, dp(12), 0, 0);
        linearLayout.addView(text4);
        Button chip2 = chip("Zerar estatísticas", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams3.topMargin = dp(10);
        chip2.setLayoutParams(layoutParams3);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda320
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                MainActivity.this.m21xaf119674(view2);
            }
        });
        linearLayout.addView(chip2);
    }

    private void addTrashSection(LinearLayout linearLayout) {
        TextView text = text("🗑  Lixeira (30 dias)", 22.0f, Ui.TEXT, true);
        text.setPadding(0, dp(30), 0, dp(TAB_PROFILE));
        linearLayout.addView(text);
        Switch r0 = new Switch(this);
        r0.setText("Lixeira por 30 dias");
        r0.setTextSize(16.0f);
        r0.setTextColor(Ui.TEXT);
        r0.setChecked(this.store.trashEnabled);
        linearLayout.addView(r0);
        String str = "";
        final TextView text2 = text("", 13.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(TAB_PROFILE), 0, 0);
        linearLayout.addView(text2);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda81
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m22lambda$addTrashSection$134$comvictorvictorcriaMainActivity(text2);
            }
        };
        runnable.run();
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda82
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m23lambda$addTrashSection$135$comvictorvictorcriaMainActivity(runnable, compoundButton, z);
            }
        });
        int trashCount = this.store.trashCount();
        StringBuilder sb = new StringBuilder("🗑  Abrir lixeira");
        if (trashCount > 0) {
            StringBuilder sb2 = new StringBuilder(" (");
            sb2.append(trashCount);
            sb2.append(trashCount == 1 ? " item)" : " itens)");
            str = sb2.toString();
        }
        sb.append(str);
        Button bigButton = bigButton(sb.toString(), false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams.topMargin = dp(12);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda83
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m24lambda$addTrashSection$136$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        TextView text3 = text("Entram na lixeira: imagens, pastas, pranchetas e livros. Paletas e itens de \"Estudando agora\" são excluídos direto. Sem limite de quantidade.", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, dp(8), 0, 0);
        linearLayout.addView(text3);
    }

    private void animateMascotEntrance(LinearLayout linearLayout) {
        stopMascotIdleAnimation();
        this.mascotExiting = false;
        int i = this.store.breakLastEntrySide == 0 ? 1 : 0;
        this.currentMascotSide = i;
        this.store.breakLastEntrySide = i;
        this.store.save();
        if (animationsReduced() || this.mascotView == null) {
            return;
        }
        float width = (this.currentMascotSide == 0 ? -1.0f : 1.0f) * ((this.root.getWidth() * 0.75f) + dp(80));
        this.mascotView.setAlpha(0.0f);
        this.mascotView.setTranslationX(width);
        this.mascotView.setTranslationY(dp(44));
        this.mascotView.setRotation(this.currentMascotSide == 0 ? -3.0f : 3.0f);
        this.mascotView.animate().alpha(1.0f).translationX(0.0f).translationY(0.0f).rotation(0.0f).setDuration(640L).setInterpolator(new OvershootInterpolator(1.25f)).start();
        if (linearLayout == null || linearLayout.getChildCount() < 2) {
            return;
        }
        View childAt = linearLayout.getChildAt(0);
        View childAt2 = linearLayout.getChildAt(1);
        childAt2.setScaleX(0.82f);
        childAt2.setScaleY(0.82f);
        childAt2.setAlpha(0.0f);
        childAt2.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setStartDelay(140L).setDuration(380L).setInterpolator(new OvershootInterpolator(2.2f)).start();
        startMascotIdle(childAt);
    }

    private boolean animationsReduced() {
        try {
            return Settings.Global.getFloat(getContentResolver(), "animator_duration_scale", 1.0f) == 0.0f;
        } catch (Exception unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyDenseGridCss(int i) {
        WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView == null) {
            return;
        }
        // grade estável ocupando 100% da largura da tela (Poco M6 Pro 4G e outros)
        String pct = String.format(Locale.US, "%.4f", 100.0d / i);
        String css = "html,body{width:100%!important;max-width:100vw!important;overflow-x:hidden!important;margin:0!important;padding:0!important}"
            + ".vc-grid{display:flex!important;flex-wrap:wrap!important;height:auto!important;min-height:0!important;position:relative!important;align-items:flex-start!important;width:100vw!important;max-width:100vw!important;margin:0!important;padding:0!important;box-sizing:border-box!important}"
            + ".vc-grid>.vc-pin{position:relative!important;left:auto!important;right:auto!important;top:auto!important;bottom:auto!important;transform:none!important;width:" + pct + "vw!important;max-width:" + pct + "vw!important;flex:0 0 " + pct + "vw!important;height:auto!important;min-height:0!important;margin:0!important;padding:1.5px!important;box-sizing:border-box!important;overflow:hidden!important}"
            + ".vc-pin img{width:100%!important;height:auto!important;max-height:none!important;position:static!important;display:block!important}"
            + ".vc-pin div:has(>img){padding-bottom:0!important;height:auto!important;position:relative!important;width:100%!important}"
            + ".vc-pin a{display:block!important;width:100%!important}"
            + ".vc-pin button{display:none!important}"
            + ".vc-pin [data-test-id=\"pinrep-title\"],.vc-pin [data-test-id=\"pin-title\"],.vc-pin [data-test-id=\"description\"],.vc-pin [data-test-id=\"pinrep-footer\"],.vc-pin [data-test-id=\"pin-footer\"]{display:none!important}";
        String js = "(function(){try{"
            + "var style=document.getElementById('vc-dense-style');"
            + "if(!style){style=document.createElement('style');style.id='vc-dense-style';(document.head||document.documentElement).appendChild(style);}"
            + "style.textContent='" + css + "';"
            + "if(window.__vcDense&&window.__vcDense.on){window.__vcDense.classify();return 'on';}"
            + "function cardOf(im){var c=im.closest?im.closest('[data-test-id=\"pin\"],[data-test-id=\"pinWrapper\"],[data-test-id=\"pinrep-image\"]'):null;"
            + "if(c){var p=c.parentElement;while(p&&p.children.length<6&&c.parentElement&&c.parentElement.parentElement&&c.parentElement.tagName!=='BODY'){c=c.parentElement;p=c.parentElement;}return c.parentElement?c:null;}"
            + "var el=im;for(var i=0;i<9&&el.parentElement;i++){el=el.parentElement;var par=el.parentElement;if(!par)break;"
            + "if(par.children.length>=6&&el.clientWidth>=70){var withImg=0;for(var j=0;j<par.children.length&&j<24;j++){if(par.children[j].querySelector&&par.children[j].querySelector('img'))withImg++;}if(withImg>=6)return el;}}return null;}"
            + "function classify(){var imgs=document.images;for(var i=0;i<imgs.length;i++){var im=imgs[i];"
            + "if(im.clientWidth<60||im.clientHeight<40)continue;var card=cardOf(im);if(!card||!card.parentElement)continue;"
            + "if(card.classList.contains('vc-pin'))continue;card.classList.add('vc-pin');card.parentElement.classList.add('vc-grid');}}"
            + "var timer=null;var obs=new MutationObserver(function(){if(timer)return;timer=setTimeout(function(){timer=null;classify();},350);});"
            + "obs.observe(document.documentElement,{childList:true,subtree:true});"
            + "window.__vcDense={on:true,obs:obs,classify:classify};classify();return 'ok';}catch(e){return 'err';}})();";
        activeSocialWebView.evaluateJavascript(js, null);
    }

    private void applyMiniPlayerCollapsed() {
        if (this.miniPlayerExpanded == null) {
            return;
        }
        Store store = this.store;
        boolean z = store != null && store.miniPlayerCollapsed;
        this.miniPlayerExpanded.setVisibility(z ? 8 : 0);
        this.miniPlayerPill.setVisibility(z ? 0 : 8);
    }

    private void askFolderAndDownload(final List<NetUtil.WebImage> list, final String str) {
        if (list == null || list.isEmpty()) {
            return;
        }
        chooseDestinationFolder((str == null || str.trim().isEmpty()) ? null : str.trim(), new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda158
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m25x9459f12d((Store.Topic) obj, list, str);
            }
        });
    }

    private float aspectHeight(File file, float f) {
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

    private void attachMediaController(MediaController mediaController) {
        MediaController mediaController2 = this.mediaController;
        if (mediaController2 == mediaController) {
            return;
        }
        if (mediaController2 != null) {
            try {
                mediaController2.unregisterCallback(this.mediaCallback);
            } catch (Exception unused) {
            }
        }
        this.mediaController = mediaController;
        if (mediaController != null) {
            try {
                mediaController.registerCallback(this.mediaCallback, this.mainHandler);
            } catch (Exception unused2) {
            }
        }
    }

    private FrameLayout avatarView(int i, float f) {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackground(roundedBg(Ui.SURFACE_ALT, i / 2));
        frameLayout.setClipToOutline(true);
        frameLayout.setOutlineProvider(new ViewOutlineProvider() { // from class: com.victor.victorcria.MainActivity.7
            @Override // android.view.ViewOutlineProvider
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        String trim = this.store.profileName == null ? "" : this.store.profileName.trim();
        TextView text = text(trim.isEmpty() ? "?" : trim.substring(0, 1).toUpperCase(Locale.ROOT), f, Ui.TEXT, true);
        text.setGravity(17);
        frameLayout.addView(text, new FrameLayout.LayoutParams(-1, -1));
        ImageView imageView = new ImageView(this);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
        loadProfilePhotoInto(imageView, text);
        frameLayout.setLayoutParams(new LinearLayout.LayoutParams(dp(i), dp(i)));
        return frameLayout;
    }

    private int baseColor() {
        return Color.HSVToColor(new float[]{this.baseHue, this.baseSat, this.baseVal});
    }

    private Button bigButton(String str, boolean z) {
        Button button = new Button(this);
        applyAppIcon(button, str, 28);
        button.setTextSize(16.0f);
        button.setAllCaps(false);
        button.setTextColor(z ? Ui.ACCENT_TEXT : Ui.TEXT);
        button.setBackground(roundedBg(z ? Ui.ACCENT : Ui.SURFACE_ALT, 18));
        button.setElevation(dp(2));
        button.setStateListAnimator(null);
        button.setMinHeight(dp(56));
        button.setPadding(dp(16), 0, dp(16), 0);
        return button;
    }

    private LinearLayout boardChooserRow(final Store.Board board, Map<String, Store.ImageItem> map, final Consumer<Store.Board> consumer) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 18));
        int i = 8;
        linearLayout.setPadding(dp(10), dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(10);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setBackground(roundedBg(Ui.SURFACE_ALT, 12));
        linearLayout2.setPadding(dp(TAB_LESSONS), dp(TAB_LESSONS), dp(TAB_LESSONS), dp(TAB_LESSONS));
        int i2 = 0;
        for (Store.BoardItem boardItem : board.items) {
            if (i2 >= 3) {
                break;
            }
            Store.ImageItem imageItem = map.get(boardItem.imageId);
            if (imageItem != null) {
                ImageView imageView = new ImageView(this);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageView.setBackground(roundedBg(Ui.SURFACE, i));
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(34), dp(52));
                if (i2 > 0) {
                    layoutParams2.leftMargin = dp(TAB_LESSONS);
                }
                imageView.setLayoutParams(layoutParams2);
                linearLayout2.addView(imageView);
                loadThumbInto(imageView, imageItem);
                i2++;
                i = 8;
            }
        }
        if (i2 == 0) {
            TextView text = text("vazia", 12.0f, Ui.TEXT_DIM, false);
            text.setGravity(17);
            text.setLayoutParams(new LinearLayout.LayoutParams(dp(110), dp(52)));
            linearLayout2.addView(text);
        }
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(12), 0, dp(TAB_LESSONS), 0);
        TextView text2 = text(board.name, 17.0f, Ui.TEXT, true);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout3.addView(text2);
        StringBuilder sb = new StringBuilder();
        sb.append(board.items.size());
        sb.append(board.items.size() == 1 ? " imagem" : " imagens");
        String sb2 = sb.toString();
        if (!board.connections.isEmpty()) {
            StringBuilder sb3 = new StringBuilder();
            sb3.append(sb2);
            sb3.append(" · ");
            sb3.append(board.connections.size());
            sb3.append(board.connections.size() == 1 ? " ligação" : " ligações");
            sb2 = sb3.toString();
        }
        TextView text3 = text(sb2 + " · criada " + relativeTime(board.createdAt), 12.0f, Ui.TEXT_DIM, false);
        text3.setSingleLine(true);
        text3.setEllipsize(TextUtils.TruncateAt.END);
        text3.setPadding(0, dp(TAB_LESSONS), 0, 0);
        linearLayout3.addView(text3);
        linearLayout.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (consumer == null) {
            Button smallIconButton = smallIconButton("⋮", true);
            smallIconButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda240
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m26lambda$boardChooserRow$161$comvictorvictorcriaMainActivity(board, view);
                }
            });
            linearLayout.addView(smallIconButton);
            linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda241
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m27lambda$boardChooserRow$162$comvictorvictorcriaMainActivity(board, view);
                }
            });
            linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda242
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view) {
                    return MainActivity.this.m28lambda$boardChooserRow$163$comvictorvictorcriaMainActivity(board, view);
                }
            });
        } else {
            linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda243
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    consumer.accept(board);
                }
            });
        }
        return linearLayout;
    }

    private void boardOptions(final Store.Board board) {
        themedDialog().setTitle(board.name).setItems(new String[]{"Renomear prancheta", "Como usar (gestos)", "Excluir prancheta"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda225
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m32lambda$boardOptions$178$comvictorvictorcriaMainActivity(board, dialogInterface, i);
            }
        }).show();
    }

    private void boardPickerDialog(String str, final Consumer<Store.Board> consumer) {
        ScrollView scrollView = new ElasticScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), dp(16));
        scrollView.addView(linearLayout);
        final AlertDialog[] alertDialogArr = new AlertDialog[1];
        Button bigButton = bigButton("+  Nova prancheta", true);
        bigButton.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(54)));
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda269
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m34lambda$boardPickerDialog$57$comvictorvictorcriaMainActivity(alertDialogArr, consumer, view);
            }
        });
        linearLayout.addView(bigButton);
        if (this.store.boards.isEmpty()) {
            TextView text = text("Nenhuma prancheta ainda. Crie a primeira acima e a imagem já entra nela.", 13.0f, Ui.TEXT_DIM, false);
            text.setGravity(17);
            text.setPadding(0, dp(16), 0, dp(8));
            linearLayout.addView(text);
        } else {
            Map<String, Store.ImageItem> imageIndex = this.store.imageIndex();
            Iterator<Store.Board> it = this.store.boards.iterator();
            while (it.hasNext()) {
                linearLayout.addView(boardChooserRow(it.next(), imageIndex, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda270
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        MainActivity.lambda$boardPickerDialog$58(alertDialogArr, consumer, (Store.Board) obj);
                    }
                }));
            }
        }
        alertDialogArr[0] = themedDialog().setTitle(str).setView(scrollView).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bookAddOptions() {
        themedDialog().setTitle("Adicionar livros").setItems(new String[]{"📁  Escolher pasta de PDFs", "+  Adicionar PDFs individuais"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda95
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m35lambda$bookAddOptions$92$comvictorvictorcriaMainActivity(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int bookColumns() {
        return adaptiveColumns(3, 150, 5);
    }

    private PdfUtil.FdSupplier bookFdSupplier(final Store.Book book) {
        return new PdfUtil.FdSupplier() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda247
            @Override // com.victor.victorcria.PdfUtil.FdSupplier
            public final ParcelFileDescriptor open() throws java.io.IOException {
                return MainActivity.this.m36lambda$bookFdSupplier$80$comvictorvictorcriaMainActivity(book);
            }
        };
    }

    private void bookOptions(final Store.Book book) {
        boolean z = (book.sourceFolderUri == null || book.sourceFolderUri.isEmpty()) ? false : true;
        ArrayList arrayList = new ArrayList();
        arrayList.add("Abrir livro");
        if (book.lastPage > 0) {
            arrayList.add("Recomeçar do início");
        }
        arrayList.add("Renomear");
        arrayList.add(z ? "Remover da biblioteca" : "Excluir livro");
        themedDialog().setTitle(book.title).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda165
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m38lambda$bookOptions$96$comvictorvictorcriaMainActivity(arrayList, book, dialogInterface, i);
            }
        }).show();
    }

    private void buildMascotCard() {
        FrameLayout frameLayout = new FrameLayout(this);
        this.mascotView = frameLayout;
        frameLayout.setVisibility(8);
        this.mascotView.setElevation(dp(12));
        LinearLayout linearLayout = new LinearLayout(this);
        this.mascotContent = linearLayout;
        linearLayout.setOrientation(1);
        this.mascotContent.setBackground(glassGradient(Ui.SURFACE, 26, 242));
        this.mascotContent.setPadding(dp(14), dp(12), dp(14), dp(12));
        this.mascotView.addView(this.mascotContent, new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 81);
        layoutParams.bottomMargin = dp(84);
        this.root.addView(this.mascotView, layoutParams);
    }

    private void buildMiniPlayer() {
        FrameLayout frameLayout = new FrameLayout(this);
        this.miniPlayerView = frameLayout;
        frameLayout.setVisibility(8);
        this.miniPlayerView.setElevation(dp(10));
        LinearLayout linearLayout = new LinearLayout(this);
        this.miniPlayerExpanded = linearLayout;
        linearLayout.setOrientation(1);
        this.miniPlayerExpanded.setBackground(glassGradient(Ui.SURFACE, 24, 242));
        this.miniPlayerExpanded.setPadding(dp(8), dp(TAB_PROFILE), dp(8), dp(TAB_LESSONS));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        ImageView imageView = new ImageView(this);
        this.miniPlayerCover = imageView;
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.miniPlayerCover.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
        linearLayout3.addView(this.miniPlayerCover, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(1);
        linearLayout4.setPadding(dp(10), 0, dp(TAB_PROFILE), 0);
        TextView text = text("", 14.0f, Ui.TEXT, true);
        this.miniPlayerTitle = text;
        text.setSingleLine(true);
        this.miniPlayerTitle.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout4.addView(this.miniPlayerTitle);
        TextView text2 = text("", 12.0f, Ui.TEXT_DIM, false);
        this.miniPlayerArtist = text2;
        text2.setSingleLine(true);
        this.miniPlayerArtist.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout4.addView(this.miniPlayerArtist);
        linearLayout3.addView(linearLayout4, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout3.setOnTouchListener(new MiniPlayerDragListener(false));
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button miniPlayerButton = miniPlayerButton("⏮");
        this.miniPlayerPrev = miniPlayerButton;
        miniPlayerButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda302
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m39lambda$buildMiniPlayer$285$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(this.miniPlayerPrev, new LinearLayout.LayoutParams(dp(44), dp(44)));
        Button miniPlayerButton2 = miniPlayerButton("⏸");
        this.miniPlayerPlayPause = miniPlayerButton2;
        miniPlayerButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda303
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m40lambda$buildMiniPlayer$286$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        layoutParams.leftMargin = dp(TAB_LESSONS);
        linearLayout2.addView(this.miniPlayerPlayPause, layoutParams);
        Button miniPlayerButton3 = miniPlayerButton("⏭");
        this.miniPlayerNext = miniPlayerButton3;
        miniPlayerButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda304
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m41lambda$buildMiniPlayer$287$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(44), dp(44));
        layoutParams2.leftMargin = dp(TAB_LESSONS);
        linearLayout2.addView(this.miniPlayerNext, layoutParams2);
        Button miniPlayerButton4 = miniPlayerButton("▾");
        miniPlayerButton4.setTextSize(14.0f);
        miniPlayerButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda305
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m42lambda$buildMiniPlayer$288$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(dp(36), dp(44));
        layoutParams3.leftMargin = dp(2);
        linearLayout2.addView(miniPlayerButton4, layoutParams3);
        Button miniPlayerButton5 = miniPlayerButton("✕");
        miniPlayerButton5.setTextSize(13.0f);
        miniPlayerButton5.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda306
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m43lambda$buildMiniPlayer$289$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(miniPlayerButton5, new LinearLayout.LayoutParams(dp(36), dp(44)));
        this.miniPlayerExpanded.addView(linearLayout2);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        linearLayout5.setGravity(16);
        SeekBar seekBar = new SeekBar(this);
        this.miniPlayerSeek = seekBar;
        seekBar.setMax(1000);
        this.miniPlayerSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.victor.victorcria.MainActivity.17
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i, boolean z) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
                MainActivity.this.miniPlayerSeeking = true;
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
                MainActivity.this.miniPlayerSeeking = false;
                if (MainActivity.this.mediaController == null || MainActivity.this.miniPlayerFallback) {
                    return;
                }
                MediaMetadata metadata = MainActivity.this.mediaController.getMetadata();
                long j = metadata == null ? 0L : metadata.getLong("android.media.metadata.DURATION");
                if (j > 0) {
                    MainActivity.this.mediaController.getTransportControls().seekTo((j * seekBar2.getProgress()) / 1000);
                }
            }
        });
        linearLayout5.addView(this.miniPlayerSeek, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView text3 = text("", 11.0f, Ui.TEXT_DIM, false);
        this.miniPlayerTime = text3;
        text3.setPadding(dp(TAB_PROFILE), 0, dp(2), 0);
        linearLayout5.addView(this.miniPlayerTime);
        this.miniPlayerExpanded.addView(linearLayout5);
        this.miniPlayerView.addView(this.miniPlayerExpanded, new FrameLayout.LayoutParams(-1, -2));
        TextView text4 = text("♪", 20.0f, Ui.TEXT, true);
        this.miniPlayerPill = text4;
        text4.setGravity(17);
        this.miniPlayerPill.setBackground(glassGradient(Ui.SURFACE, 26, 242));
        this.miniPlayerPill.setPadding(dp(14), dp(8), dp(14), dp(10));
        this.miniPlayerPill.setOnTouchListener(new MiniPlayerDragListener(true));
        this.miniPlayerView.addView(this.miniPlayerPill, new FrameLayout.LayoutParams(-2, -2));
        this.root.addView(this.miniPlayerView, new FrameLayout.LayoutParams(-2, -2, 8388659));
        applyMiniPlayerCollapsed();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkBreakDue() {
        if (this.store == null || !this.appForeground || this.mascotShowing) {
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (this.store.breakPauseEndsAt > 0 && currentTimeMillis >= this.store.breakPauseEndsAt) {
            showPauseDoneCard();
        } else if (this.store.breakRemindersEnabled && StudyUtil.isDue(this.store.nextBreakReminderAt, currentTimeMillis)) {
            showBreakReminderCard(false);
        }
    }

    /** Ícone desenhado (quadrado arredondado colorido + glifo branco, estilo
     *  ícone de app) no lugar do emoji do rótulo; texto fica limpo e padronizado. */
    /** Span que desenha o ícone desenhado inline, centrado na altura do texto.
     *  Com compound drawable o ícone ficava colado na borda e o texto
     *  centralizava sozinho (ícone deslocado/duplicado nas molduras). */
    private static final class IconSpan extends android.text.style.ReplacementSpan {
        private final android.graphics.drawable.Drawable icon;
        private final int gapPx;
        IconSpan(android.graphics.drawable.Drawable icon, int gapPx) {
            this.icon = icon; this.gapPx = gapPx;
        }
        @Override public int getSize(android.graphics.Paint paint, CharSequence text,
                int start, int end, android.graphics.Paint.FontMetricsInt fm) {
            if (fm != null) {
                int half = icon.getBounds().height() / 2;
                fm.ascent = Math.min(fm.ascent, -half);
                fm.descent = Math.max(fm.descent, half);
                fm.top = Math.min(fm.top, fm.ascent);
                fm.bottom = Math.max(fm.bottom, fm.descent);
            }
            return icon.getBounds().width() + gapPx;
        }
        @Override public void draw(android.graphics.Canvas canvas, CharSequence text,
                int start, int end, float x, int top, int y, int bottom,
                android.graphics.Paint paint) {
            int h = icon.getBounds().height();
            int cy = (top + bottom) / 2;
            icon.setBounds((int) x, cy - h / 2, (int) x + icon.getBounds().width(), cy + h / 2);
            icon.draw(canvas);
        }
    }

    private CharSequence iconText(String label, int iconDp) {
        String clean = AppIcons.clean(label);
        android.graphics.drawable.Drawable icon = AppIcons.forLabel(label, dp(iconDp));
        if (icon == null) return clean;
        android.text.SpannableString ss =
                new android.text.SpannableString("\uFFFC" + clean);
        ss.setSpan(new IconSpan(icon, clean.isEmpty() ? 0 : dp(10)),
                0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ss;
    }

    private void applyAppIcon(Button button, String label, int iconDp) {
        button.setCompoundDrawables(null, null, null, null);
        button.setGravity(android.view.Gravity.CENTER);
        button.setText(iconText(label, iconDp));
    }

    private Button chip(String str, boolean z) {
        Button button = new Button(this);
        applyAppIcon(button, str, 20);
        button.setTextSize(13.0f);
        button.setAllCaps(false);
        button.setTextColor(z ? Ui.ACCENT_TEXT : Ui.TEXT);
        button.setBackground(roundedBg(z ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
        button.setElevation(dp(1));
        button.setStateListAnimator(null);
        button.setMinHeight(dp(38));
        button.setPadding(dp(14), 0, dp(14), 0);
        return button;
    }

    private View chipsRow(String[] strArr, int i, final Consumer<Integer> consumer) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(dp(16), dp(TAB_LESSONS), dp(16), dp(8));
        int i2 = 0;
        while (i2 < strArr.length) {
            Button chip = chip(strArr[i2], i2 == i);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
            layoutParams.rightMargin = dp(8);
            chip.setLayoutParams(layoutParams);
            final int fi2 = i2;
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda151
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    consumer.accept(Integer.valueOf(fi2));
                }
            });
            linearLayout.addView(chip);
            i2++;
        }
        HorizontalScrollView horizontalScrollView = new ElasticHorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.addView(linearLayout);
        return horizontalScrollView;
    }

    private void chooseBoardForImage(final Store.ImageItem imageItem) {
        boardPickerDialog("Adicionar a qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda111
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m44lambda$chooseBoardForImage$59$comvictorvictorcriaMainActivity(imageItem, (Store.Board) obj);
            }
        });
    }

    private void chooseBoardForSelection(final Store.Topic topic) {
        if (this.selectedIds.isEmpty()) {
            return;
        }
        boardPickerDialog("Enviar para qual prancheta?", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda180
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m45x9c82491f(topic, (Store.Board) obj);
            }
        });
    }

    private void chooseBreakInterval(Store.Board board, int i) {
        long currentTimeMillis = System.currentTimeMillis();
        this.store.breakRemindersEnabled = true;
        this.store.breakIntervalMinutes = i;
        this.store.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, i);
        this.store.breakBoardId = board == null ? "" : board.id;
        this.store.breakBoardName = board != null ? board.name : "";
        this.store.breakSessionStartedAt = currentTimeMillis;
        this.store.breakPauseEndsAt = 0L;
        this.store.breakSnoozeCount = 0;
        this.store.save();
        scheduleBreakAlarms();
        ensureNotificationPermission();
        toast("Combinado, safado 😏 Apareço em " + i + " min pra te lembrar da pausa.");
    }

    private void chooseDestinationFolder(final String str, final Consumer<Store.Topic> consumer) {
        ArrayList arrayList = new ArrayList();
        for (Store.Topic topic : this.store.topics) {
            arrayList.add(topic.name + "  (" + topic.images.size() + " imagens)");
        }
        final int size = this.store.topics.size();
        boolean z = (str == null || str.trim().isEmpty()) ? false : true;
        if (z) {
            arrayList.add("＋ Nova pasta: " + str.trim());
        }
        arrayList.add("＋ Nova pasta com outro nome…");
        themedDialog().setTitle("Colocar as imagens em qual pasta?").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda239
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m47x6b5f2e5e(size, consumer, z, str, dialogInterface, i);
            }
        }).show();
    }

    private void chooseFolderImagesForBoard(final Store.Topic topic) {
        if (topic.images.isEmpty()) {
            toast("Esta pasta ainda não tem imagens.");
            return;
        }
        ArrayList arrayList = new ArrayList(topic.images);
        final HashSet hashSet = new HashSet();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(screenBg());
        linearLayout.setPadding(dp(16), dp(16), dp(16), dp(8));
        linearLayout.addView(text("Adicionar à prancheta", 20.0f, Ui.TEXT, true));
        StringBuilder sb = new StringBuilder();
        sb.append(topic.name);
        sb.append(" · ");
        sb.append(arrayList.size());
        sb.append(arrayList.size() == 1 ? " imagem" : " imagens");
        sb.append("\nToque curto seleciona · arraste para rolar.");
        TextView text = text(sb.toString(), 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_LESSONS), 0, dp(10));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        Button chip = chip("Selecionar todas", false);
        Button chip2 = chip("Nenhuma", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams.leftMargin = dp(8);
        chip2.setLayoutParams(layoutParams);
        TextView text2 = text("↕ rolar", 12.0f, Ui.TEXT_DIM, true);
        text2.setGravity(8388613);
        linearLayout2.addView(chip);
        linearLayout2.addView(chip2);
        linearLayout2.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        final int min = Math.min(Math.max(dp(56), ((getResources().getDisplayMetrics().widthPixels - dp(32)) - dp(12)) / TAB_LESSONS), Math.max(dp(36), (Math.max(dp(156), ((int) (getResources().getDisplayMetrics().heightPixels * 0.96f)) - dp(208)) - dp(12)) / TAB_LESSONS));
        int min2 = Math.min(TAB_LESSONS, (arrayList.size() + 3) / TAB_LESSONS);
        GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(TAB_LESSONS);
        gridView.setHorizontalSpacing(dp(TAB_LESSONS));
        gridView.setVerticalSpacing(dp(TAB_LESSONS));
        gridView.setStretchMode(2);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setSmoothScrollbarEnabled(true);
        gridView.setFastScrollEnabled(true);
        gridView.setOverScrollMode(0);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, (min2 * min) + (Math.max(0, min2 - 1) * dp(TAB_LESSONS)));
        layoutParams2.topMargin = dp(8);
        gridView.setLayoutParams(layoutParams2);
        linearLayout.addView(gridView);
        final TextView text3 = text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
        text3.setGravity(16);
        final Button bigButton = bigButton("OK", true);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda252
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$chooseFolderImagesForBoard$48(text3, hashSet, bigButton);
            }
        };
        final BaseAdapter baseAdapter = new BaseAdapter() { // from class: com.victor.victorcria.MainActivity.6
            @Override // android.widget.Adapter
            public int getCount() {
                return arrayList.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return arrayList.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                FrameLayout frameLayout;
                ImageView imageView;
                View view2;
                TextView text4;
                String str = null;
                if ((view instanceof FrameLayout) && (view.getTag() instanceof Object[])) {
                    frameLayout = (FrameLayout) view;
                    Object[] objArr = (Object[]) frameLayout.getTag();
                    imageView = (ImageView) objArr[0];
                    text4 = (TextView) objArr[1];
                    view2 = (View) objArr[2];
                } else {
                    frameLayout = new FrameLayout(MainActivity.this);
                    imageView = new ImageView(MainActivity.this);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackground(MainActivity.this.roundedBg(Ui.SURFACE_ALT, 8));
                    frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                    view2 = new View(MainActivity.this);
                    view2.setBackgroundColor(1426063360);
                    frameLayout.addView(view2, new FrameLayout.LayoutParams(-1, -1));
                    text4 = MainActivity.this.text("✓", 16.0f, Ui.ACCENT_TEXT, true);
                    text4.setGravity(17);
                    text4.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 14));
                    FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(MainActivity.this.dp(28), MainActivity.this.dp(28));
                    layoutParams3.gravity = 8388661;
                    layoutParams3.setMargins(0, MainActivity.this.dp(MainActivity.TAB_LESSONS), MainActivity.this.dp(MainActivity.TAB_LESSONS), 0);
                    frameLayout.addView(text4, layoutParams3);
                    frameLayout.setTag(new Object[]{imageView, text4, view2});
                }
                frameLayout.setLayoutParams(new AbsListView.LayoutParams(-1, min));
                Store.ImageItem imageItem = (Store.ImageItem) arrayList.get(i);
                boolean contains = hashSet.contains(imageItem.id);
                MainActivity.this.loadThumbInto(imageView, imageItem);
                imageView.setAlpha(contains ? 1.0f : 0.72f);
                view2.setVisibility(contains ? 8 : 0);
                text4.setVisibility(contains ? 0 : 8);
                frameLayout.setPadding(contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0);
                frameLayout.setBackground(contains ? MainActivity.this.roundedBg(Ui.SELECT, 10) : null);
                StringBuilder sb2 = new StringBuilder();
                sb2.append(contains ? "Imagem selecionada" : "Imagem não selecionada");
                if (imageItem.hasTitle()) {
                    str = ": " + imageItem.title.trim();
                } else {
                    str = "";
                }
                sb2.append(str);
                frameLayout.setContentDescription(sb2.toString());
                return frameLayout;
            }
        };
        gridView.setAdapter((ListAdapter) baseAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda253
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.lambda$chooseFolderImagesForBoard$49(arrayList, hashSet, baseAdapter, runnable, adapterView, view, i, j);
            }
        });
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda254
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$chooseFolderImagesForBoard$50(arrayList, hashSet, baseAdapter, runnable, view);
            }
        });
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda255
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$chooseFolderImagesForBoard$51(hashSet, baseAdapter, runnable, view);
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        linearLayout3.setPadding(0, dp(8), 0, 0);
        linearLayout3.addView(text3, new LinearLayout.LayoutParams(-2, dp(52)));
        Button bigButton2 = bigButton("Cancelar", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
        layoutParams3.leftMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams3);
        linearLayout3.addView(bigButton2);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
        layoutParams4.leftMargin = dp(8);
        bigButton.setLayoutParams(layoutParams4);
        linearLayout3.addView(bigButton);
        linearLayout.addView(linearLayout3);
        runnable.run();
        final AlertDialog create = themedDialog().setView(linearLayout).create();
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda256
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda257
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m48xf2727206(hashSet, arrayList, create, topic, view);
            }
        });
        create.show();
        if (create.getWindow() != null) {
            create.getWindow().setLayout(-1, -2);
        }
    }

    private void chooseNoBreakReminder(Store.Board board) {
        this.store.nextBreakReminderAt = 0L;
        this.store.breakBoardId = board == null ? "" : board.id;
        this.store.breakBoardName = board != null ? board.name : "";
        this.store.breakPauseEndsAt = 0L;
        this.store.breakSnoozeCount = 0;
        this.store.save();
        BreakReminderReceiver.cancel(this);
        toast("Sem lembrete agora. Bons estudos, safado 🎨");
    }

    private static float clampFloat(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int clampInt(int i, int i2, int i3) {
        return Math.max(i2, Math.min(i3, i));
    }

    private static String clockTime(long j) {
        return new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(j));
    }

    private void closeReader() {
        Store.Book book = this.readerBook;
        if (book != null) {
            book.lastPage = this.readerPage;
            this.store.save();
        }
        closeReaderSession();
        this.readerOpen = false;
        this.readerBuilt = false;
        this.readerBook = null;
        this.tab = 3;
        render();
    }

    private void closeReaderSession() {
        this.readerAdvanceFrom = -1;
        this.readerPrevSize = 0;
        this.readerCurrSize = 0;
        this.readerNextSize = 0;
        this.readerRenderToken++;
        synchronized (this.readerPageCache) { this.readerPageCache.clear(); }
        this.readerAdvancing = false;
        this.pendingReaderShiftX = 0f;
        this.pendingReaderShiftY = 0f;
                this.pendingReaderSeamless = false;
        PdfUtil.Session session = this.readerSession;
        if (session != null) {
            session.close();
            this.readerSession = null;
        }
    }

    private void closeSocialBrowser() {
        if (this.socialPopupOverlay != null) closeSocialPopup(false);
        // Sair do site no meio da leitura cancela a leitura: sem isso o botão
        // 🚫 ficava flutuando sobre as outras abas e a grade de seleção
        // aparecia do nada minutos depois, sobre outra tela.
        cancelScrollCollect();
        rememberSocialPage();
        this.socialWebOpen = false;
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (this.socialWebView != null) {
            try { this.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        // volta para onde o site foi aberto (Histórico, prancheta, Perfil)
        if (this.socialReturnTab >= 0) {
            this.tab = this.socialReturnTab;
            this.currentTopic = (Store.Topic) this.socialReturnTopic;
            this.boardOpen = this.socialReturnBoardOpen;
            this.socialReturnTab = -1;
            this.socialReturnTopic = null;
        } else {
            this.tab = TAB_PROFILE;
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeSocialPopup(boolean z) {
        if (this.socialPopupClosing) return;
        cancelScrollCollect(false);
        WebView webView;
        View view = this.socialPopupOverlay;
        WebView webView2 = this.socialPopupWebView;
        this.socialPopupOverlay = null;
        this.socialPopupWebView = null;
        this.socialPopupTitle = null;
        String popupUrlFechada = this.socialPopupUrl == null ? "" : this.socialPopupUrl;
        this.socialPopupUrl = "";
        refreshDenseButton();
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            if (inputMethodManager != null && view != null) {
                inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        } catch (Exception unused) {
        }
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused2) {
        }
        Runnable finishClose = () -> {
            this.socialPopupClosing = false;
            if (view != null && (view.getParent() instanceof ViewGroup)) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            if (webView2 != null) {
                try {
                    webView2.stopLoading();
                    webView2.destroy();
                } catch (Exception ignored) {
                }
            }
        };
        if (view != null && this.appForeground && !isFinishing()
                && (view.getParent() instanceof ViewGroup)) {
            this.socialPopupClosing = true;
            view.animate().cancel();
            view.animate().alpha(0.0f).translationY(dp(24))
                    .setDuration(200L).setInterpolator(motionAccelerate())
                    .withEndAction(finishClose).start();
        } else {
            finishClose.run();
        }
        // Só recarrega a página principal quando quem chama decidiu que é
        // login/autenticação (shouldReloadAfterPopup/onCloseWindow com
        // domínio de auth). Fechar uma imagem/janela do mesmo site NÃO
        // recarrega: recarregar zerava a rolagem e a lista infinita.
        if (z && this.socialWebOpen && (webView = this.socialWebView) != null) {
            rememberSocialPage();
            final int keepY = webView.getScrollY();
            final String keepUrl = webView.getUrl();
            if (keepUrl != null && keepY > 0) {
                this.socialScrollByUrl.put(socialScrollKey(this.activeSocialTab, keepUrl), keepY);
            }
            webView.reload();
            this.socialWebView.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda120
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m49lambda$closeSocialPopup$223$comvictorvictorcriaMainActivity();
                }
            });
        }
    }

    private void collectImagesFromPage() {
        collectImagesFromPage(0);
    }

    private void collectImagesFromPageNow(int i) {
        collectImagesFromPageInner(i);
    }

    private void collectImagesFromPage(int i) {
        if (this.scrollCollectActive) {
            // Tocar no ⬇ de novo no meio da leitura reiniciava do zero e
            // apagava tudo que já tinha sido acumulado.
            toast("Já estou lendo a pasta… toque no 🚫 pra parar e abrir o que já foi lido.");
            return;
        }
        if (this.collectPending) {
            toast("Já estou coletando as imagens…");
            return;
        }
        WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView == null) {
            return;
        }
        if (!isOnline()) {
            toast("Sem internet agora. As imagens já baixadas seguem offline.");
            if (i != 0) {
                this.denseGridLoading = false;
                updateDenseLoadMoreButton();
                return;
            }
            return;
        }
        this.collectMode = i;
        if (i == 0) {
            toast("Carregando todas as fotos da pasta…");
            // Leitura da pasta inteira: acumula cada imagem que passa pela tela
            // (o Pinterest descarta as de cima ao rolar). Passos menores e espera
            // longa no fim, porque ele entrega o restante sob demanda; parar no
            // primeiro "fim" aparente cortava a pasta (268 de 361 no teste).
            // __vcSeen nasce vazio a cada leitura para nao misturar pastas.
            final int scrollGen = ++this.scrollCollectGeneration;
            this.scrollCollectActive = true;
            this.scrollCollectUrl = activeSocialWebView.getUrl() == null ? "" : activeSocialWebView.getUrl();
            showScrollStopButton();
            activeSocialWebView.evaluateJavascript(
                "(function(){if(window.__vcIv)clearInterval(window.__vcIv);window.__vcSeen={};var startY=window.scrollY;window.__vcStartY=startY;"
                + "function grab(){var ims=document.images;var cutY=1e9;"
                + "var heads=document.querySelectorAll('h1,h2,h3,h4');"
                + "for(var h=0;h<heads.length;h++){var t=(heads[h].textContent||'').trim().toLowerCase();"
                + "if(t.length<60&&(/related|relacionad|you may also|more like|recomendad|suggested|sugerid/.test(t))){"
                + "var r=heads[h].getBoundingClientRect();var yy=r.top+window.scrollY;if(yy>200&&yy<cutY)cutY=yy;}}"
                + "for(var k=0;k<ims.length;k++){var im=ims[k];var u=im.currentSrc||im.src;"
                + "if(!u||im.clientWidth<80)continue;"
                + "var ir=im.getBoundingClientRect();if(ir.top+window.scrollY>=cutY)continue;"
                + "var blob=(u+' '+(im.alt||'')+' '+(im.className||'')).toLowerCase();"
                + "if(/\\blive\\b|\\bads?\\b|advert|banner|promo|sponsored|patrocinad/.test(blob))continue;"
                + "var a=im.closest?im.closest('a'):null;"
                + "if(a&&a.href){try{var ah=new URL(a.href).hostname;var ch=location.hostname;"
                + "var base=function(x){var p=x.split('.');return p.slice(-2).join('.');};"
                + "if(base(ah)!==base(ch))continue;}catch(e){}}"
                + "window.__vcSeen[u]=1;}}"
                + "function seenCount(){var n=0;for(var u in window.__vcSeen)n++;return n;}"
                + "window.__vcGrab=grab;grab();var y=0;var step=Math.max(300,window.innerHeight*0.45);var rounds=0;var lastH=0;var lastCount=0;var stable=0;"
                + "window.__vcIv=setInterval(function(){grab();rounds++;"
                + "var h=document.body.scrollHeight;var count=seenCount();"
                + "var atBottom=(y+window.innerHeight>=h-50);"
                + "if(atBottom){if(h===lastH&&count===lastCount)stable++;else stable=0;"
                + "lastH=h;lastCount=count;window.scrollTo(0,h);}"
                + "else{y+=step;window.scrollTo(0,y);stable=0;lastH=h;lastCount=count;}"
                + "if((atBottom&&stable>=12)||rounds>700){clearInterval(window.__vcIv);window.__vcIv=null;grab();"
                + "setTimeout(function(){window.scrollTo(0,startY);"
                + "if(window.VictorCriaImages&&VictorCriaImages.onScrollDone)VictorCriaImages.onScrollDone();},800);}},850);})();", null);
            // Rede de seguranca so se a pagina nunca avisar que terminou; com a
            // trava de geracao ela nao reabre a janela depois da leitura normal.
            activeSocialWebView.postDelayed(() -> {
                if (this.scrollCollectActive && this.scrollCollectGeneration == scrollGen) {
                    this.scrollCollectActive = false;
                    activeSocialWebView.evaluateJavascript(
                        "if(window.__vcIv){clearInterval(window.__vcIv);window.__vcIv=null;}"
                        + "if(window.__vcGrab)window.__vcGrab();"
                        + "window.scrollTo(0,window.__vcStartY||0);",
                        value -> collectImagesFromPageNow(i));
                }
            }, 300000L);
            return;
        }
        collectImagesFromPageInner(i);
    }

    private void showScrollStopButton() {
        hideScrollStopButton();
        Button stop = new Button(this);
        applyAppIcon(stop, "🚫", 34);
        stop.setTextSize(22.0f);
        stop.setTextColor(-16777216);
        stop.setAllCaps(false);
        stop.setBackground(roundedBg(-1, 20));
        stop.setElevation(dp(16));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(54), dp(54),
                android.view.Gravity.BOTTOM | android.view.Gravity.END);
        lp.setMargins(0, 0, dp(12), dp(144));
        stop.setLayoutParams(lp);
        stop.setOnClickListener(v -> {
            this.scrollCollectActive = false;
            this.scrollCollectGeneration++;
            hideScrollStopButton();
            toast("Leitura interrompida. Abrindo o que já foi lido…");
            WebView wv = activeSocialWebView();
            if (wv != null) {
                // Última coleta do que está na tela e volta pra onde o
                // usuário estava antes da leitura (antes a página ficava
                // parada lá embaixo, onde a leitura foi interrompida).
                wv.evaluateJavascript("if(window.__vcIv){clearInterval(window.__vcIv);window.__vcIv=null;}"
                        + "if(window.__vcGrab)window.__vcGrab();"
                        + "window.scrollTo(0,window.__vcStartY||0);",
                        value -> collectImagesFromPageNow(0));
            } else {
                collectImagesFromPageNow(0);
            }
        });
        this.scrollStopButton = stop;
        this.root.addView(stop);
    }

    /** Cancela a leitura em andamento sem abrir a grade (sair do site). */
    private void cancelScrollCollect() { cancelScrollCollect(true); }

    private void cancelScrollCollect(boolean restoreScroll) {
        this.collectPending = false;
        this.collectMode = 0;
        this.denseGridLoading = false;
        if (!this.scrollCollectActive && this.scrollStopButton == null) return;
        this.scrollCollectActive = false;
        this.scrollCollectGeneration++;
        hideScrollStopButton();
        String js = "if(window.__vcIv){clearInterval(window.__vcIv);window.__vcIv=null;}"
                + "window.__vcSeen={};"
                + (restoreScroll ? "window.scrollTo(0,window.__vcStartY||0);" : "");
        if (this.socialWebView != null) {
            try { this.socialWebView.evaluateJavascript(js, null); } catch (Exception ignored) { }
        }
        if (this.socialPopupWebView != null && this.socialPopupWebView != this.socialWebView) {
            try { this.socialPopupWebView.evaluateJavascript(js, null); } catch (Exception ignored) { }
        }
    }

    private void hideScrollStopButton() {
        if (this.scrollStopButton != null && this.scrollStopButton.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.scrollStopButton.getParent()).removeView(this.scrollStopButton);
        }
        this.scrollStopButton = null;
    }

    private void collectImagesFromPageInner(int i) {
        hideScrollStopButton();
        WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView == null) return;
        int i2 = this.collectGeneration + 1;
        this.collectGeneration = i2;
        this.collectPending = true;
        activeSocialWebView.evaluateJavascript("(function(){try{var out=[];var cutY=1e9;var heads=document.querySelectorAll('h1,h2,h3,h4');for(var h=0;h<heads.length;h++){var t=(heads[h].textContent||'').trim().toLowerCase();if(t.length<60&&(/related|relacionad|you may also|more like|recomendad|suggested|sugerid/.test(t))){var r=heads[h].getBoundingClientRect();var yy=r.top+window.scrollY;if(yy>200&&yy<cutY)cutY=yy;}}function badEl(el,url){var rect=el.getBoundingClientRect();if(rect.top+window.scrollY>=cutY)return true;var blob=(url+' '+(el.alt||'')+' '+(el.className||'')).toLowerCase();if(/\\blive\\b|\\bads?\\b|advert|banner|promo|sponsored|patrocinad/.test(blob))return true;var a=el.closest?el.closest('a'):null;if(a&&a.href){try{var base=function(x){var q=x.split('.');return q.slice(-2).join('.');};if(base(new URL(a.href).hostname)!==base(location.hostname))return true;}catch(e){}}return false;}function abs(u){try{return new URL(u,document.baseURI).href}catch(e){return u||''}}function srcset(s){var r=[];if(!s)return r;var parts=s.split(',');for(var i=0;i<parts.length;i++){var bits=parts[i].trim().split(/\\s+/);if(bits[0]){var w=0;if(bits[1]&&bits[1].slice(-1)=='w')w=parseInt(bits[1])||0;else if(bits[1]&&bits[1].slice(-1)=='x')w=Math.round((parseFloat(bits[1])||0)*1000);r.push({u:abs(bits[0]),w:w});}}return r;}var imgs=document.images;for(var i=0;i<imgs.length;i++){var im=imgs[i];if(badEl(im,im.currentSrc||im.src||''))continue;var urls=[];if(im.currentSrc)urls.push({u:abs(im.currentSrc),w:im.naturalWidth||0});if(im.src)urls.push({u:abs(im.src),w:0});urls=urls.concat(srcset(im.getAttribute('srcset')));urls=urls.concat(srcset(im.getAttribute('data-srcset')));var full=['data-full','data-full-src','data-large','data-hires','data-zoom','data-zoom-src','data-original','data-image','data-big'];for(var j=0;j<full.length;j++){var fv=im.getAttribute(full[j]);if(fv)urls.push({u:abs(fv),w:90000});}var lazy=['data-src','data-lazy-src','data-thumb-src'];for(var j=0;j<lazy.length;j++){var v=im.getAttribute(lazy[j]);if(v)urls.push({u:abs(v),w:0});}var pic=im.closest?im.closest('picture'):null;if(pic){var sources=pic.querySelectorAll('source');for(var k=0;k<sources.length;k++)urls=urls.concat(srcset(sources[k].getAttribute('srcset')));}var anchor=im.closest?im.closest('a'):null;if(anchor&&/\\.(jpe?g|png|webp|gif|avif)(\\?|#|$)/i.test(anchor.href))urls.push({u:anchor.href,w:100000});out.push({urls:urls,w:im.naturalWidth||0,h:im.naturalHeight||0,dw:im.clientWidth||0,dh:im.clientHeight||0,alt:im.alt||'',href:anchor?anchor.href:''});}var videos=document.querySelectorAll('video[poster]');for(var i=0;i<videos.length;i++){var vd=videos[i];if(badEl(vd,vd.poster||''))continue;out.push({urls:[{u:abs(vd.poster),w:vd.videoWidth||0}],w:vd.videoWidth||0,h:vd.videoHeight||0,dw:vd.clientWidth||0,dh:vd.clientHeight||0,alt:''});}var els=document.querySelectorAll('div,a,span,section,article,li');var scanned=0;for(var i=0;i<els.length&&scanned<4000;i++){scanned++;var el=els[i];var rect=el.getBoundingClientRect();if(rect.width<80||rect.height<80)continue;var bg=getComputedStyle(el).backgroundImage;if(!bg||bg.indexOf('url(')<0)continue;if(badEl(el,bg))continue;var m=bg.match(/url\\([\"']?([^\"')]+)[\"']?\\)/);if(m)out.push({urls:[{u:abs(m[1]),w:0}],w:0,h:0,dw:Math.round(rect.width),dh:Math.round(rect.height),alt:'',href:el.tagName=='A'?el.href:''});}if(window.__vcSeen){for(var su in window.__vcSeen){out.push({urls:[{u:su,w:0}],w:0,h:0,dw:200,dh:200,alt:'',href:''});}}window.__vcSeen={};VictorCriaImages.onImages(JSON.stringify(out));}catch(e){window.__vcSeen={};VictorCriaImages.onImages('[]');}})();", null);
        activeSocialWebView.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda157
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m50x4b0c5063(i2);
            }
        }, 6000L);
    }

    private void confirmDelete(String str, String str2, final String str3, final Runnable runnable, final Runnable runnable2) {
        AlertDialog.Builder negativeButton = themedDialog().setTitle(str).setMessage(str2).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (this.store.trashEnabled) {
            negativeButton.setPositiveButton("Mover para a lixeira", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda226
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable.run();
                }
            });
            negativeButton.setNeutralButton("Excluir definitivamente", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda227
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m51lambda$confirmDelete$23$comvictorvictorcriaMainActivity(str3, runnable2, dialogInterface, i);
                }
            });
        } else {
            negativeButton.setPositiveButton(str3, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda228
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable2.run();
                }
            });
        }
        negativeButton.show();
    }

    private void confirmDeleteBook(final Store.Book book) {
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
        sb.append(trashNote());
        String str3 = "";
        if (!this.store.trashEnabled && z) {
            str3 = " Ele não volta ao atualizar a pasta.";
        }
        sb.append(str3);
        confirmDelete(str2, sb.toString(), z ? "Remover" : "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda116
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m52lambda$confirmDeleteBook$97$comvictorvictorcriaMainActivity(book);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda117
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m53lambda$confirmDeleteBook$98$comvictorvictorcriaMainActivity(book, z);
            }
        });
    }

    private void confirmDeleteFolder(final Store.Topic topic) {
        confirmDelete("Excluir pasta?", "\"" + topic.name + "\" e suas " + topic.images.size() + " imagens saem do app (inclusive da prancheta)." + trashNote() + " As fotos originais da galeria não são afetadas.", "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda131
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m54lambda$confirmDeleteFolder$25$comvictorvictorcriaMainActivity(topic);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda132
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m55lambda$confirmDeleteFolder$26$comvictorvictorcriaMainActivity(topic);
            }
        });
    }

    private void confirmDeleteImage(final Store.Topic topic, final Store.ImageItem imageItem) {
        confirmDelete("Excluir imagem?", "Ela sai da pasta e da prancheta." + trashNote() + " A foto original da galeria não é afetada.", "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda207
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m56lambda$confirmDeleteImage$67$comvictorvictorcriaMainActivity(topic, imageItem);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda208
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m57lambda$confirmDeleteImage$68$comvictorvictorcriaMainActivity(imageItem, topic);
            }
        });
    }

    private void confirmRemoveBookFolder() {
        themedDialog().setTitle("Remover pasta escolhida?").setMessage("Os livros dessa pasta saem da biblioteca. Nenhum arquivo é apagado do celular, e você pode escolher a pasta de novo quando quiser.").setPositiveButton("Remover", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda196
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m58xb9ddcc6b(dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    private void copyToClipboard(String str, String str2) {
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText(str, str2));
            toast(str2 + " copiado.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WebView createSocialWebView(boolean z) {
        return createSocialWebView(z, null);
    }

    public WebView createSocialWebView(boolean z, final SocialTab tab) {
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        final WebView webView = new WebView(this);
        cookieManager.setAcceptThirdPartyCookies(webView, true);
        webView.setImportantForAutofill(1);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.setDescendantFocusability(262144);
        webView.setOnTouchListener(new DensePinchListener(new Supplier() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda175
            @Override // java.util.function.Supplier
            public final Object get() {
                return MainActivity.this.m59x781d32eb();
            }
        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda176
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m60xec5c6b4a((Integer) obj);
            }
        }));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setCacheMode(-1);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMixedContentMode(2);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        String userAgentString = settings.getUserAgentString();
        if (userAgentString == null || !userAgentString.contains("Chrome/")) {
            settings.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        } else {
            settings.setUserAgentString(userAgentString.replace("; wv", "").replace("Version/4.0 ", ""));
        }
        if (!z) {
            webView.setOnScrollChangeListener((v, x, y, ox, oy) -> {
                // rolagem guardada por aba + página: a mesma URL em dois
                // sites salvos não mistura as posições
                boolean loading = tab != null ? tab.loading : this.socialMainLoading;
                if (!loading && !this.scrollCollectActive && webView.getUrl() != null) {
                    this.socialScrollByUrl.put(socialScrollKey(tab, webView.getUrl()), y);
                }
            });
        }
        webView.setBackground(screenBg());
        webView.addJavascriptInterface(new ImageCollectorBridge(), "VictorCriaImages");
        webView.setWebViewClient(socialWebViewClient(z, tab));
        webView.setWebChromeClient(socialWebChromeClient(z));
        webView.setDownloadListener(new DownloadListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda177
            @Override // android.webkit.DownloadListener
            public final void onDownloadStart(String str, String str2, String str3, String str4, long j) {
                MainActivity.this.m61x609ba3a9(str, str2, str3, str4, j);
            }
        });
        webView.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda178
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m63xd249b432(webView, view);
            }
        });
        return webView;
    }

    private List<Integer> currentPaletteColors() {
        if (this.customColors != null) {
            return new ArrayList(this.customColors);
        }
        ArrayList arrayList = new ArrayList();
        int i = this.harmonyIndex;
        if (i != 5) {
            for (float f : i != 0 ? i != 1 ? i != 2 ? i != 3 ? new float[]{0.0f, 150.0f, 210.0f} : new float[]{0.0f, 90.0f, 180.0f, 270.0f} : new float[]{0.0f, 120.0f, 240.0f} : new float[]{-60.0f, -30.0f, 0.0f, 30.0f, 60.0f} : new float[]{0.0f, 180.0f}) {
                arrayList.add(Integer.valueOf(Color.HSVToColor(new float[]{(((this.baseHue + f) % 360.0f) + 360.0f) % 360.0f, this.baseSat, this.baseVal})));
            }
            return arrayList;
        }
        float f2 = this.baseSat;
        float f3 = this.baseVal;
        float[] fArr = {f2, f3};
        float[] fArr2 = {f2 * 0.55f, Math.min(1.0f, f3 * 1.05f)};
        float f4 = this.baseSat;
        float f5 = this.baseVal;
        float[][] fArr3 = {fArr, fArr2, new float[]{0.28f * f4, 0.96f}, new float[]{f4, 0.62f * f5}, new float[]{f4 * 0.75f, f5 * 0.38f}};
        for (int i2 = 0; i2 < 5; i2++) {
            float[] fArr4 = fArr3[i2];
            arrayList.add(Integer.valueOf(Color.HSVToColor(new float[]{this.baseHue, fArr4[0], fArr4[1]})));
        }
        return arrayList;
    }

    private String currentSocialUrl() {
        WebView activeSocialWebView = activeSocialWebView();
        String url = activeSocialWebView == null ? null : activeSocialWebView.getUrl();
        return (url == null || url.isEmpty()) ? this.socialWebHomeUrl : url;
    }

    private static String deepLinkToWeb(String str) {
        try {
            Uri parse = Uri.parse(str);
            String str2 = "";
            String lowerCase = parse.getScheme() == null ? "" : parse.getScheme().toLowerCase(Locale.ROOT);
            String host = parse.getHost() == null ? "" : parse.getHost();
            if (parse.getPath() != null) {
                str2 = parse.getPath();
            }
            if (!"pinterest".equals(lowerCase)) {
                if (!"instagram".equals(lowerCase)) {
                    return null;
                }
                StringBuilder sb = new StringBuilder("https://www.instagram.com");
                if (str2.isEmpty()) {
                    str2 = "/";
                }
                sb.append(str2);
                return sb.toString();
            }
            StringBuilder sb2 = new StringBuilder("https://www.pinterest.com");
            if (str2.isEmpty()) {
                str2 = "/" + host + "/";
            }
            sb2.append(str2);
            return sb2.toString();
        } catch (Exception unused) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int denseColumnsFor(String str) {
        Integer num = this.store.socialDenseGrid.get(denseDomainKey(str));
        if (num == null) {
            return 2;
        }
        return Math.max(2, Math.min(8, num.intValue()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String denseDomainKey(String str) {
        if (str == null) {
            str = "";
        }
        String domainOf = domainOf(str);
        return domainOf.contains("pinterest.") ? "pinterest.com" : domainOf.contains("instagram.") ? "instagram.com" : domainOf;
    }

    private void disableBreakReminders(boolean z) {
        this.store.breakRemindersEnabled = false;
        this.store.nextBreakReminderAt = 0L;
        this.store.breakPauseEndsAt = 0L;
        this.store.breakSnoozeCount = 0;
        this.store.save();
        BreakReminderReceiver.cancel(this);
        hideMascotCard();
        if (z) {
            toast("Lembretes de pausa desativados. Dá para religar em Perfil → Mascote de pausas.");
        }
    }

    private void dispatchMediaKey(int i) {
        AudioManager audioManager = (AudioManager) getSystemService("audio");
        if (audioManager == null) {
            return;
        }
        audioManager.dispatchMediaKeyEvent(new KeyEvent(0, i));
        audioManager.dispatchMediaKeyEvent(new KeyEvent(1, i));
    }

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
    private java.lang.String displayName(android.net.Uri uri) {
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
    public static String domainOf(String str) {
        try {
            String host = new URL(str).getHost();
            return host == null ? "" : host.replaceFirst("^www\\.", "");
        } catch (Exception unused) {
            return "";
        }
    }

    
    /** Leitor de tabelas/caixas: até ~800 cores, mantendo tons parecidos (limiar fino). */
    private static List<Integer> dominantColorsFine(Bitmap bitmap, int maxColors) {
        java.util.HashMap<Integer, long[]> buckets = new java.util.HashMap<>();
        int grid = maxColors > 400 ? 650 : 400;
        int stepX = Math.max(1, bitmap.getWidth() / grid);
        int stepY = Math.max(1, bitmap.getHeight() / grid);
        for (int y = 0; y < bitmap.getHeight(); y += stepY) {
            for (int x = 0; x < bitmap.getWidth(); x += stepX) {
                int pixel = bitmap.getPixel(x, y);
                int r = Color.red(pixel), g = Color.green(pixel), b = Color.blue(pixel);
                int key = ((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3);
                long[] arr = buckets.get(key);
                if (arr == null) { arr = new long[4]; buckets.put(key, arr); }
                arr[0]++; arr[1] += r; arr[2] += g; arr[3] += b;
            }
        }
        java.util.List<long[]> list = new java.util.ArrayList<>(buckets.values());
        list.sort((a, b) -> Long.compare(b[0], a[0]));
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (long[] arr : list) {
            int r = (int) (arr[1] / arr[0]), g = (int) (arr[2] / arr[0]), b = (int) (arr[3] / arr[0]);
            boolean tooClose = false;
            for (int c : out) {
                int dr = r - Color.red(c), dg = g - Color.green(c), db = b - Color.blue(c);
                if (dr * dr + dg * dg + db * db < (maxColors > 400 ? 36 : 64)) { tooClose = true; break; }
            }
            if (!tooClose) {
                out.add(Color.rgb(r, g, b));
                if (out.size() >= maxColors) break;
            }
        }
        return out;
    }

    private static List<Integer> dominantColors(Bitmap bitmap, int i) {
        boolean z;
        HashMap hashMap = new HashMap();
        int max = Math.max(1, bitmap.getWidth() / 160);
        int max2 = Math.max(1, bitmap.getHeight() / 160);
        int i2 = 0;
        int i3 = 0;
        while (i3 < bitmap.getHeight()) {
            int i4 = i2;
            while (i4 < bitmap.getWidth()) {
                int pixel = bitmap.getPixel(i4, i3);
                int red = Color.red(pixel);
                int green = Color.green(pixel);
                int blue = Color.blue(pixel);
                int i5 = ((red >> 5) << TAB_PROFILE) | ((green >> 5) << 3) | (blue >> 5);
                long[] jArr = (long[]) hashMap.get(Integer.valueOf(i5));
                if (jArr == null) {
                    jArr = new long[TAB_LESSONS];
                    hashMap.put(Integer.valueOf(i5), jArr);
                }
                jArr[i2] = jArr[i2] + 1;
                jArr[1] = jArr[1] + red;
                jArr[2] = jArr[2] + green;
                jArr[3] = jArr[3] + blue;
                i4 += max;
                i3 = i3;
                i2 = 0;
            }
            i3 += max2;
            i2 = 0;
        }
        ArrayList<long[]> arrayList = new ArrayList(hashMap.values());
        Collections.sort(arrayList, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda274
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Long.compare(((long[]) obj2)[0], ((long[]) obj)[0]);
                return compare;
            }
        });
        ArrayList arrayList2 = new ArrayList();
        for (long[] jArr2 : arrayList) {
            long j = jArr2[1];
            long j2 = jArr2[0];
            int i6 = (int) (j / j2);
            int i7 = (int) (jArr2[2] / j2);
            int i8 = (int) (jArr2[3] / j2);
            Iterator it = arrayList2.iterator();
            while (true) {
                if (!it.hasNext()) {
                    z = false;
                    break;
                }
                int intValue = ((Integer) it.next()).intValue();
                int red2 = i6 - Color.red(intValue);
                int green2 = i7 - Color.green(intValue);
                int blue2 = i8 - Color.blue(intValue);
                if ((red2 * red2) + (green2 * green2) + (blue2 * blue2) < 3600) {
                    z = true;
                    break;
                }
            }
            if (!z) {
                arrayList2.add(Integer.valueOf(Color.rgb(i6, i7, i8)));
                if (arrayList2.size() >= i) {
                    break;
                }
            }
        }
        return arrayList2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: downloadPinterestImages, reason: merged with bridge method [inline-methods] */
    public void m255xbdaf8d25(final Store.Topic topic, final NetUtil.PinterestPage pinterestPage) {
        final ImportProgress showImportProgress = showImportProgress("Baixando do Pinterest");
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda264
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m66xa062fcac(topic, pinterestPage, showImportProgress);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: downloadWebImages, reason: merged with bridge method [inline-methods] */
    public void m25x9459f12d(final Store.Topic topic, final List<NetUtil.WebImage> list, final String str) {
        final ImportProgress showImportProgress = showImportProgress("Baixando para \"" + topic.name + "\"");
        final String currentSocialUrl = currentSocialUrl();
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda290
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(topic, list, showImportProgress, currentSocialUrl, str);
            }
        });
    }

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

    private void editSocialLink(final Store.SocialLink socialLink, String str, String str2) {
        boolean z = socialLink == null;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), 0);
        linearLayout.addView(text("Nome", 14.0f, Ui.TEXT_DIM, true));
        final EditText profileInput = profileInput("Ex.: Pinterest", str);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(TAB_PROFILE);
        profileInput.setLayoutParams(layoutParams);
        linearLayout.addView(profileInput);
        TextView text = text("Link do site", 14.0f, Ui.TEXT_DIM, true);
        text.setPadding(0, dp(14), 0, 0);
        linearLayout.addView(text);
        final EditText profileInput2 = profileInput("Ex.: pinterest.com/seuusuario/", str2);
        profileInput2.setInputType(16);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(TAB_PROFILE);
        profileInput2.setLayoutParams(layoutParams2);
        linearLayout.addView(profileInput2);
        TextView text2 = text("Qualquer site pode ser salvo e aberto aqui dentro. O link fica salvo só neste celular.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(8), 0, 0);
        linearLayout.addView(text2);
        final boolean z2 = z;
        AlertDialog.Builder negativeButton = themedDialog().setTitle(z ? "Adicionar site / rede" : "Editar site / rede").setView(linearLayout).setPositiveButton(z ? "Salvar e abrir" : "Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda267
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m70lambda$editSocialLink$214$comvictorvictorcriaMainActivity(profileInput, profileInput2, z2, socialLink, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (!z) {
            negativeButton.setNeutralButton("Excluir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda268
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m71lambda$editSocialLink$215$comvictorvictorcriaMainActivity(socialLink, dialogInterface, i);
                }
            });
        }
        negativeButton.show();
    }

    private void editStudyItem(final Store.StudyItem studyItem) {
        boolean z = studyItem == null;
        final int[] iArr = new int[1];
        iArr[0] = z ? 1 : studyItem.priority;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), 0);
        final EditText profileInput = profileInput("Ex.: Gestual, Perspectiva, Rosto…", z ? "" : studyItem.title);
        linearLayout.addView(profileInput);
        float f = 14.0f;
        TextView text = text("Prioridade de estudo", 14.0f, Ui.TEXT_DIM, true);
        text.setPadding(0, dp(16), 0, dp(8));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        int i = 3;
        final Button[] buttonArr = new Button[3];
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(iArr, buttonArr);
            }
        };
        int i2 = 0;
        while (i2 < i) {
            Button button = new Button(this);
            button.setTextSize(f);
            button.setAllCaps(false);
            button.setMinHeight(dp(46));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(46), 1.0f);
            if (i2 > 0) {
                layoutParams.leftMargin = dp(8);
            }
            button.setLayoutParams(layoutParams);
            final int fi2 = i2;
            button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda92
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.lambda$editStudyItem$156(iArr, fi2, runnable, view);
                }
            });
            buttonArr[i2] = button;
            linearLayout2.addView(button);
            i2++;
            i = 3;
            f = 14.0f;
        }
        runnable.run();
        linearLayout.addView(linearLayout2);
        final boolean z2 = z;
        AlertDialog.Builder negativeButton = themedDialog().setTitle(z ? "Novo estudo" : "Editar estudo").setView(linearLayout).setPositiveButton(z ? "Adicionar" : "Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda93
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                MainActivity.this.m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(profileInput, z2, iArr, studyItem, dialogInterface, i3);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (!z) {
            negativeButton.setNeutralButton("Excluir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda94
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i3) {
                    MainActivity.this.m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(studyItem, dialogInterface, i3);
                }
            });
        }
        negativeButton.show();
    }

    private TextView emptyMessage(String str) {
        TextView text = text(str, 15.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        text.setPadding(dp(28), dp(28), dp(28), dp(28));
        return text;
    }

    private void enrichPageCounts(int i, List<Store.Book> list) {
        int i2 = 0;
        for (Store.Book book : list) {
            if (i != this.bookScanGeneration) {
                return;
            }
            if (book.pageCount == 0) {
                book.pageCount = PdfUtil.pageCount(bookFdSupplier(book));
                i2++;
                if (i2 % 20 == 0) {
                    runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda197
                        @Override // java.lang.Runnable
                        public final void run() {
                            MainActivity.this.m75lambda$enrichPageCounts$104$comvictorvictorcriaMainActivity();
                        }
                    });
                }
            }
        }
        if (i2 > 0) {
            synchronized (this.store) {
                this.store.save();
            }
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda198
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m76lambda$enrichPageCounts$105$comvictorvictorcriaMainActivity();
                }
            });
        }
    }

    private void ensureNotificationPermission() {
        if (hasNotificationPermission()) {
            return;
        }
        try {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_POST_NOTIFICATIONS);
        } catch (Exception unused) {
        }
    }

    private void ensureSocialWebView() {
        if (this.socialWebView != null) {
            return;
        }
        this.socialWebView = createSocialWebView(false);
    }

    /** Identidade estável da aba: link salvo usa o id (não muda se o
     *  usuário editar nome/URL); banco de referência e links avulsos
     *  usam a URL inicial exata — nunca hashCode, que pode colidir. */
    private static String socialTabKey(String homeUrl, Store.SocialLink link) {
        if (link != null && link.id != null && !link.id.isEmpty()
                && link.url != null && link.url.equals(homeUrl)) {
            // id de banco efêmero é aleatório a cada toque; ele só vale
            // como identidade se o link estiver salvo (checado no open)
            return "link:" + link.id;
        }
        return "url:" + (homeUrl == null ? "" : homeUrl);
    }

    private static String socialScrollKey(SocialTab tab, String url) {
        return (tab == null ? "" : tab.key) + "\n" + (url == null ? "" : url);
    }

    /** A página salva de um site só é retomada se for do mesmo site
     *  (ou do redirecionador oficial dele, ex.: pin.it -> Pinterest).
     *  Isso também cura dados já contaminados pelo bug antigo, em que
     *  a página de um site era gravada no link de outro. */
    private static boolean plausibleResumeUrl(String homeUrl, String url) {
        if (url == null || !NetUtil.isHttpUrl(url)) return false;
        String home = domainOf(homeUrl == null ? "" : homeUrl).toLowerCase(Locale.ROOT);
        String host = domainOf(url).toLowerCase(Locale.ROOT);
        if (home.isEmpty() || host.isEmpty()) return true;
        if (host.equals(home) || host.endsWith("." + home) || home.endsWith("." + host)) {
            return true;
        }
        if (home.equals("pin.it") && host.contains("pinterest.")) return true;
        if (home.contains("pinterest.") && host.equals("pin.it")) return true;
        return false;
    }

    private String savedSocialLastUrl(SocialTab tab) {
        if (tab == null) return null;
        android.content.SharedPreferences prefs =
                getSharedPreferences("victorcria_ui", MODE_PRIVATE);
        String saved = prefs.getString("lasturl_v2_" + tab.key, null);
        if (plausibleResumeUrl(tab.homeUrl, saved)) return saved;
        if (tab.link != null && plausibleResumeUrl(tab.homeUrl, tab.link.lastUrl)) {
            return tab.link.lastUrl;
        }
        // migração suave da chave antiga (hashCode da URL inicial)
        if (tab.homeUrl != null) {
            saved = prefs.getString("lasturl_" + tab.homeUrl.hashCode(), null);
            if (plausibleResumeUrl(tab.homeUrl, saved)) return saved;
        }
        return null;
    }

    private int savedSocialScroll(SocialTab tab, String url) {
        if (url == null) return 0;
        Integer inMemory = this.socialScrollByUrl.get(socialScrollKey(tab, url));
        if (inMemory != null) return inMemory;
        int saved = getSharedPreferences("victorcria_ui", MODE_PRIVATE)
                .getInt("tabscroll_v2_" + socialScrollKey(tab, url), 0);
        if (saved > 0) {
            this.socialScrollByUrl.put(socialScrollKey(tab, url), saved);
        }
        return saved;
    }

    /** Guarda página + rolagem DESTA aba, sem tocar nas outras. */
    private void rememberSocialTab(SocialTab tab) {
        rememberSocialTab(tab, true);
    }

    /** saveScroll=false nos callbacks de navegação: a página acabou de
     *  abrir (rolagem ainda 0/clampada) e gravar isso apagaria a
     *  posição salva que ainda vai ser restaurada. */
    private void rememberSocialTab(SocialTab tab, boolean saveScroll) {
        if (tab == null || tab.webView == null) return;
        String url = tab.webView.getUrl();
        if (url == null || !NetUtil.isHttpUrl(url)) return;
        android.content.SharedPreferences.Editor editor =
                getSharedPreferences("victorcria_ui", MODE_PRIVATE).edit();
        editor.putString("lasturl_v2_" + tab.key, url);
        if (saveScroll) {
            int scrollY = tab.webView.getScrollY();
            if (!tab.loading && !this.scrollCollectActive) {
                this.socialScrollByUrl.put(socialScrollKey(tab, url), scrollY);
            } else {
                Integer known = this.socialScrollByUrl.get(socialScrollKey(tab, url));
                if (known != null) scrollY = known;
                else scrollY = savedSocialScroll(tab, url);
            }
            editor.putInt("tabscroll_v2_" + socialScrollKey(tab, url), scrollY);
        }
        editor.apply();
        if (tab.link != null && !url.equals(tab.link.lastUrl)) {
            tab.link.lastUrl = url;
            if (this.store != null && this.store.socialLinks.contains(tab.link)) {
                this.store.save();
            }
        }
    }

    /** Link editado (URL nova) ou removido: a aba antiga não pode
     *  reabrir o caminho do endereço anterior. */
    private void dropSocialTabForLink(Store.SocialLink link) {
        if (link == null || link.id == null) return;
        SocialTab tab = this.socialTabs.remove("link:" + link.id);
        if (tab == null) return;
        getSharedPreferences("victorcria_ui", MODE_PRIVATE).edit()
                .remove("lasturl_v2_" + tab.key).apply();
        if (tab.webView != null) {
            try {
                if (tab.webView.getParent() instanceof ViewGroup) {
                    ((ViewGroup) tab.webView.getParent()).removeView(tab.webView);
                }
                tab.webView.stopLoading();
                tab.webView.destroy();
            } catch (Exception ignored) { }
            tab.webView = null;
        }
        if (this.activeSocialTab == tab) {
            this.activeSocialTab = null;
            this.socialWebView = null;
            this.socialWebOpen = false;
        }
    }

    /** Limita abas vivas (memória): fecha a menos recente que não é a
     *  ativa, mas a página/rolagem dela já ficam salvas para reabrir
     *  exatamente onde estava. */
    private void trimSocialTabs() {
        while (this.socialTabs.size() > 4) {
            String evictKey = null;
            for (java.util.Map.Entry<String, SocialTab> e : this.socialTabs.entrySet()) {
                if (e.getValue() != this.activeSocialTab) { evictKey = e.getKey(); break; }
            }
            if (evictKey == null) return;
            SocialTab evicted = this.socialTabs.remove(evictKey);
            if (evicted != null && evicted.webView != null) {
                rememberSocialTab(evicted);
                try {
                    if (evicted.webView.getParent() instanceof ViewGroup) {
                        ((ViewGroup) evicted.webView.getParent()).removeView(evicted.webView);
                    }
                    evicted.webView.stopLoading();
                    evicted.webView.destroy();
                } catch (Exception ignored) { }
                evicted.webView = null;
            }
        }
    }

    private void enterFolderReorder() {
        this.query = "";
        this.sortMode = 3;
        this.store.folderSortMode = 3;
        this.store.save();
        exitSelection();
        this.reorderImagesMode = false;
        this.reorderFoldersMode = true;
        this.currentTopic = null;
        this.tab = 1;
        render();
        toast("Segure e arraste as pastas para reorganizar.");
    }

    private void enterImageReorder(Store.Topic topic) {
        this.imageSortMode = 0;
        exitSelection();
        this.reorderFoldersMode = false;
        this.reorderImagesMode = true;
        this.currentTopic = topic;
        this.tab = 1;
        render();
        toast("Segure e arraste as imagens para reorganizar.");
    }

    private void exitSelection() {
        this.selectionMode = false;
        this.selectedIds.clear();
    }

    private static String extensionOfUrl(String str) {
        int lastIndexOf = str.lastIndexOf(46);
        if (lastIndexOf < 0) {
            return "jpg";
        }
        String lowerCase = str.substring(lastIndexOf + 1).toLowerCase(Locale.ROOT);
        int indexOf = lowerCase.indexOf(63);
        if (indexOf >= 0) {
            lowerCase = lowerCase.substring(0, indexOf);
        }
        if (lowerCase.equals("jpeg")) {
            lowerCase = "jpg";
        }
        return (lowerCase.equals("jpg") || lowerCase.equals("png") || lowerCase.equals("webp") || lowerCase.equals("gif")) ? lowerCase : "jpg";
    }

    private void extractColors(final Uri uri) {
        toast("Extraindo cores da imagem…");
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda119
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m78lambda$extractColors$190$comvictorvictorcriaMainActivity(uri);
            }
        });
    }

    private Store.FavoriteLesson favoriteFromVideo(NetUtil.Video video) {
        Store.FavoriteLesson favoriteLesson = new Store.FavoriteLesson(video.id);
        favoriteLesson.title = video.title;
        favoriteLesson.channel = video.channel;
        favoriteLesson.durationText = video.durationText;
        favoriteLesson.viewsText = video.viewsText;
        favoriteLesson.thumbUrl = video.thumbUrl;
        favoriteLesson.lang = video.lang;
        return favoriteLesson;
    }

    private void finishBreakPause(boolean z) {
        long currentTimeMillis = System.currentTimeMillis();
        if (z) {
            this.store.breakPauseEndsAt = StudyUtil.pauseEndsAt(currentTimeMillis);
            Store store = this.store;
            store.nextBreakReminderAt = StudyUtil.nextAfterPause(store.breakPauseEndsAt, this.store.breakIntervalMinutes);
            Store store2 = this.store;
            store2.breakSessionStartedAt = store2.breakPauseEndsAt;
            toast("Mais 5 min de pausa, safado.");
        } else {
            this.store.breakPauseEndsAt = 0L;
            this.store.breakSessionStartedAt = currentTimeMillis;
            Store store3 = this.store;
            store3.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, store3.breakIntervalMinutes);
            toast("Bora criar, safado 🎨");
        }
        this.store.save();
        hideMascotCard();
        this.lastStudyTickElapsed = SystemClock.elapsedRealtime();
        this.activeStudyBoard = isStudyingNow() ? this.currentBoard : null;
        scheduleBreakAlarms();
    }

    private void finishImport(final ImportProgress importProgress, final Store.Topic topic, final int i, final int i2, final int i3, final boolean z, final String str) {
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda187
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m81lambda$finishImport$301$comvictorvictorcriaMainActivity(importProgress, z, i, topic, i2, i3, str);
            }
        });
    }

    private void finishReorder() {
        boolean z = this.reorderFoldersMode || this.reorderImagesMode;
        this.reorderFoldersMode = false;
        this.reorderImagesMode = false;
        this.dragFromPosition = -1;
        this.dragChanged = false;
        this.store.save();
        render();
        if (z) {
            toast("Ordem salva.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int folderColumns() {
        return adaptiveColumns(2, 230, TAB_LESSONS);
    }

    private void folderOptions(final Store.Topic topic) {
        themedDialog().setTitle(topic.name).setItems(new String[]{"Abrir pasta", "Adicionar à prancheta", "Renomear", "Reorganizar", "Apagar"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda287
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m83lambda$folderOptions$20$comvictorvictorcriaMainActivity(topic, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String formatSize(long j) {
        if (j <= 0) {
            return "";
        }
        if (j < 1024) {
            return j + " B";
        }
        double d = j / 1024.0d;
        if (d < 1024.0d) {
            return String.format(Locale.ROOT, "%.0f KB", Double.valueOf(d));
        }
        double d2 = d / 1024.0d;
        return d2 < 1024.0d ? String.format(Locale.ROOT, "%.1f MB", Double.valueOf(d2)) : String.format(Locale.ROOT, "%.2f GB", Double.valueOf(d2 / 1024.0d));
    }

    private static String formatTrackTime(long j) {
        long max = Math.max(0L, j / 1000);
        return String.format(Locale.ROOT, "%d:%02d", Long.valueOf(max / 60), Long.valueOf(max % 60));
    }

    private float[] freeBoardPosition(Store.Board board, float f, float f2) {
        boolean z;
        for (int i = 0; i < 200; i++) {
            for (int i2 = 0; i2 < TAB_LESSONS; i2++) {
                float f3 = (i2 * 280.0f) + 40.0f;
                float f4 = (i * 340.0f) + 40.0f;
                Iterator<Store.BoardItem> it = board.items.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = true;
                        break;
                    }
                    Store.BoardItem next = it.next();
                    if (f3 < next.x + next.w + 16.0f && f3 + f + 16.0f > next.x && f4 < next.y + next.h + 16.0f && f4 + f2 + 16.0f > next.y) {
                        z = false;
                        break;
                    }
                }
                if (z) {
                    return new float[]{f3, f4};
                }
            }
        }
        float f5 = 40.0f;
        for (Store.BoardItem boardItem : board.items) {
            f5 = Math.max(f5, boardItem.y + boardItem.h + 40.0f);
        }
        return new float[]{40.0f, f5};
    }

    private void goToReaderPage(int i) {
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
            saveStoreAsyncCoalesced();
        }
        renderReaderPage();
    }

    private void handleBreakIntent(Intent intent) {
        String stringExtra = null;
        if (intent == null || (stringExtra = intent.getStringExtra(BreakReminderReceiver.EXTRA_KIND)) == null) {
            return;
        }
        intent.removeExtra(BreakReminderReceiver.EXTRA_KIND);
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
            if (notificationManager != null) {
                notificationManager.cancel(BreakReminderReceiver.NOTIFICATION_REMINDER);
                notificationManager.cancel(BreakReminderReceiver.NOTIFICATION_PAUSE_DONE);
            }
        } catch (Exception unused) {
        }
        final String fStringExtra = stringExtra;
        this.mainHandler.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(fStringExtra);
            }
        }, 350L);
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
            final List<Uri> sharedImageUris = sharedImageUris(intent);
            if (!sharedImageUris.isEmpty()) {
                chooseDestinationFolder(null, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda17
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        MainActivity.this.m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity((Store.Topic) obj, sharedImageUris);
                    }
                });
                return;
            }
            String extractFirstUrl = NetUtil.extractFirstUrl(sharedText(intent));
            if (extractFirstUrl.isEmpty()) {
                return;
            }
            if (NetUtil.isPinterestUrl(extractFirstUrl) && !NetUtil.isDirectImageUrl(extractFirstUrl)) {
                this.tab = TAB_PROFILE;
                render();
                startPinterestImport(extractFirstUrl);
            } else {
                if (NetUtil.isDirectImageUrl(extractFirstUrl)) {
                    NetUtil.WebImage webImageFromUrl = NetUtil.webImageFromUrl(extractFirstUrl);
                    if (webImageFromUrl != null) {
                        askFolderAndDownload(Collections.singletonList(webImageFromUrl), "Imagem compartilhada");
                        return;
                    }
                    return;
                }
                String normalizeSocialUrl = NetUtil.normalizeSocialUrl(extractFirstUrl);
                if (normalizeSocialUrl.isEmpty()) {
                    return;
                }
                openSocialUrl("Link compartilhado", normalizeSocialUrl);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSocialNavigation(WebView webView, String str) {
        if (str == null || str.isEmpty()) {
            return true;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (lowerCase.startsWith("http://") || lowerCase.startsWith("https://") || lowerCase.startsWith("about:") || lowerCase.startsWith("data:") || lowerCase.startsWith("blob:")) {
            return false;
        }
        if (lowerCase.startsWith("intent://")) {
            String intentFallbackUrl = intentFallbackUrl(str);
            if (intentFallbackUrl == null || !NetUtil.isHttpUrl(intentFallbackUrl)) {
                toast("Continuando aqui dentro do app. Para logar, use \"Continuar com o email\" e sua senha da rede.");
            } else {
                webView.loadUrl(intentFallbackUrl);
            }
            return true;
        }
        if (lowerCase.startsWith("market:") || lowerCase.contains("play.google.com/store")) {
            toast("Você não precisa baixar outro aplicativo: entre com email e senha aqui dentro do VICTOR CRIA.");
            return true;
        }
        String deepLinkToWeb = deepLinkToWeb(str);
        if (deepLinkToWeb != null) {
            webView.loadUrl(deepLinkToWeb);
            return true;
        }
        if (!lowerCase.startsWith("tel:") && !lowerCase.startsWith("mailto:") && !lowerCase.startsWith("sms:") && !lowerCase.startsWith("smsto:") && !lowerCase.startsWith("geo:")) {
            toast("Esse link tentou abrir outro aplicativo. Você continua aqui dentro — para logar, use email e senha da rede.");
            return true;
        }
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception unused) {
            toast("Não consegui abrir esse link fora do app.");
        }
        return true;
    }

    private boolean hasBookFolderPermission() {
        if (this.store.booksFolderUri != null && !this.store.booksFolderUri.isEmpty()) {
            Uri parse = Uri.parse(this.store.booksFolderUri);
            for (UriPermission uriPermission : getContentResolver().getPersistedUriPermissions()) {
                if (uriPermission.isReadPermission() && parse.equals(uriPermission.getUri())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasNotificationListenerAccess() {
        String string = null;
        try {
            string = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        } catch (Exception unused) {
        }
        if (string == null) {
            return false;
        }
        ComponentName componentName = new ComponentName(this, (Class<?>) MediaListenerService.class);
        for (String str : string.split(":")) {
            if (componentName.equals(ComponentName.unflattenFromString(str))) {
                return true;
            }
        }
        return false;
    }

    private boolean hasNotificationPermission() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
    }

    private static String hexOf(int i) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", Integer.valueOf(Color.red(i)), Integer.valueOf(Color.green(i)), Integer.valueOf(Color.blue(i)));
    }

    private void hideMascotCard() {
        this.mascotShowing = false;
        stopMascotIdleAnimation();
        FrameLayout frameLayout = this.mascotView;
        if (frameLayout == null || frameLayout.getVisibility() != 0) {
            return;
        }
        if (!animationsReduced() && !this.mascotExiting) {
            this.mascotExiting = true;
            float width = (this.currentMascotSide == 0 ? -1.0f : 1.0f) * ((this.root.getWidth() * 0.75f) + dp(80));
            this.mascotView.animate().cancel();
            this.mascotView.animate().translationX(width).translationY(dp(36)).alpha(0.0f).setDuration(420L).setInterpolator(new AccelerateDecelerateInterpolator()).withEndAction(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda286
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m86lambda$hideMascotCard$260$comvictorvictorcriaMainActivity();
                }
            }).start();
            return;
        }
        this.mascotExiting = false;
        this.mascotView.animate().cancel();
        this.mascotView.setTranslationX(0.0f);
        this.mascotView.setTranslationY(0.0f);
        this.mascotView.setAlpha(1.0f);
        this.mascotView.setVisibility(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int imageColumns() {
        return adaptiveColumns(3, 118, TAB_PROFILE);
    }

    private GridView imageGrid() {
        GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(imageColumns());
        gridView.setHorizontalSpacing(dp(3));
        gridView.setVerticalSpacing(dp(3));
        gridView.setPadding(dp(3), dp(8), dp(3), dp(16));
        gridView.setClipToPadding(false);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setSmoothScrollbarEnabled(true);
        gridView.setFastScrollEnabled(true);
        gridView.setOverScrollMode(0);
        return gridView;
    }

    private static int imageMaxDimension(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return 0;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return Math.max(options.outWidth, options.outHeight);
    }

    private void imageOptions(final Store.Topic topic, final Store.ImageItem imageItem, boolean z) {
        AlertDialog.Builder title = themedDialog().setTitle(imageItem.hasTitle() ? imageItem.title.trim() : "Imagem");
        String[] strArr = new String[7];
        strArr[0] = "Ver em tela cheia";
        strArr[1] = "Adicionar à prancheta";
        strArr[2] = "Renomear";
        strArr[3] = z ? "Reorganizar" : "Reorganizar na pasta";
        strArr[TAB_LESSONS] = imageItem.hasNote() ? "Ver / editar notas ✎" : "Adicionar notas";
        strArr[5] = "Mover para outra pasta";
        strArr[TAB_PROFILE] = "Apagar";
        title.setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda312
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m88lambda$imageOptions$63$comvictorvictorcriaMainActivity(topic, imageItem, dialogInterface, i);
            }
        }).show();
    }

    private void importBooks(final List<Uri> list) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(24), dp(24), dp(24), dp(24));
        linearLayout.addView(new ProgressBar(this));
        linearLayout.addView(text("  Importando livros…", 16.0f, Ui.TEXT, false));
        final AlertDialog create = themedDialog().setView(linearLayout).setCancelable(false).create();
        create.show();
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda118
            @Override // java.lang.Runnable
            public final void run() {
                try { MainActivity.this.m90lambda$importBooks$107$comvictorvictorcriaMainActivity(list, create); } catch (Exception e) { }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: importImages, reason: merged with bridge method [inline-methods] */
    public void m85lambda$handleShareIntent$294$comvictorvictorcriaMainActivity(final Store.Topic topic, final List<Uri> list) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(24), dp(24), dp(24), dp(24));
        linearLayout.addView(new ProgressBar(this));
        final TextView text = text("  Importando 0 de " + list.size() + "…", 16.0f, Ui.TEXT, false);
        linearLayout.addView(text);
        final AlertDialog create = themedDialog().setView(linearLayout).setCancelable(false).create();
        create.show();
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda162
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m93lambda$importImages$74$comvictorvictorcriaMainActivity(list, topic, text, create);
            }
        });
    }

    private void importImagesFromFolder(final Store.Topic topic, final Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, 1);
        } catch (Exception unused) {
        }
        final ImportProgress showImportProgress = showImportProgress("Importando da pasta");
        updateImportProgress(showImportProgress, "Procurando imagens na pasta e subpastas…", 0, 0);
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda168
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m96x24a9ecee(uri, showImportProgress, topic);
            }
        });
    }

    private void importProfilePhoto(final Uri uri) {
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda164
            @Override // java.lang.Runnable
            public final void run() {
                try { MainActivity.this.m98lambda$importProfilePhoto$124$comvictorvictorcriaMainActivity(uri); } catch (Exception e) { }
            }
        });
    }

    private static String intentFallbackUrl(String str) {
        try {
            String queryParameter = Uri.parse(str).getQueryParameter("browser_fallback_url");
            if (queryParameter != null) {
                if (!queryParameter.isEmpty()) {
                    return queryParameter;
                }
            }
        } catch (Exception unused) {
        }
        try {
            String stringExtra = Intent.parseUri(str, 1).getStringExtra("browser_fallback_url");
            if (stringExtra == null) {
                return null;
            }
            if (stringExtra.isEmpty()) {
                return null;
            }
            return stringExtra;
        } catch (Exception unused2) {
            return null;
        }
    }

    private static boolean isDecodableImage(File file) {
        if (file == null || !file.exists() || file.length() == 0) {
            return false;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return options.outWidth > 0 && options.outHeight > 0;
    }

    private static boolean isImageDocument(String str, String str2) {
        if (str2 != null && str2.startsWith("image/")) {
            return true;
        }
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        return lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg") || lowerCase.endsWith(".png") || lowerCase.endsWith(".webp") || lowerCase.endsWith(".gif") || lowerCase.endsWith(".heic") || lowerCase.endsWith(".heif") || lowerCase.endsWith(".bmp");
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation == 2;
    }

    private boolean isOnline() {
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

    private boolean isStudyingNow() {
        return this.appForeground && this.tab == 2 && this.boardOpen && this.currentBoard != null && this.currentTopic == null && !this.socialWebOpen && !this.readerOpen && !this.viewerOpen && !this.trashOpen && this.store.breakPauseEndsAt <= System.currentTimeMillis();
    }

    private boolean isWide() {
        return screenWidthDp() >= 600;
    }

    static /* synthetic */ void lambda$boardPickerDialog$58(AlertDialog[] alertDialogArr, Consumer consumer, Store.Board board) {
        AlertDialog alertDialog = alertDialogArr[0];
        if (alertDialog != null) {
            alertDialog.dismiss();
        }
        consumer.accept(board);
    }

    static /* synthetic */ void lambda$chooseFolderImagesForBoard$48(TextView textView, Set set, Button button) {
        StringBuilder sb = new StringBuilder();
        sb.append(set.size());
        sb.append(set.size() == 1 ? " selecionada" : " selecionadas");
        textView.setText(sb.toString());
        button.setEnabled(!set.isEmpty());
        button.setAlpha(set.isEmpty() ? 0.45f : 1.0f);
    }

    static /* synthetic */ void lambda$chooseFolderImagesForBoard$49(List list, Set set, BaseAdapter baseAdapter, Runnable runnable, AdapterView adapterView, View view, int i, long j) {
        String str = ((Store.ImageItem) list.get(i)).id;
        if (!set.remove(str)) {
            set.add(str);
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$chooseFolderImagesForBoard$50(List list, Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        Iterator it = list.iterator();
        while (it.hasNext()) {
            set.add(((Store.ImageItem) it.next()).id);
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$chooseFolderImagesForBoard$51(Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        set.clear();
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$editStudyItem$156(int[] iArr, int i, Runnable runnable, View view) {
        iArr[0] = i;
        runnable.run();
    }

    static /* synthetic */ void lambda$loadBookThumbInto$93(String str, ImageView imageView, Bitmap bitmap, TextView textView) {
        if (str.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
            textView.setVisibility(8);
        }
    }

    static /* synthetic */ void lambda$loadLessonThumbInto$202(String str, ImageView imageView, Bitmap bitmap) {
        if (str.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
        }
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
        if (imageItem.id.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
        }
    }

    static /* synthetic */ void lambda$loadWebThumbIntoTarget$254(String str, ImageView imageView, Bitmap bitmap) {
        if (str.equals(imageView.getTag())) {
            imageView.setImageBitmap(bitmap);
        }
    }

    static /* synthetic */ void lambda$showSocialPopup$222(WebView webView) {
        webView.requestFocus();
        webView.requestFocusFromTouch();
    }

    static /* synthetic */ void lambda$showWebImagePicker$247(TextView textView, Set set, Button button) {
        StringBuilder sb = new StringBuilder();
        sb.append(set.size());
        sb.append(set.size() == 1 ? " selecionada" : " selecionadas");
        textView.setText(sb.toString());
        button.setText("Baixar selecionadas (" + set.size() + ")");
        button.setEnabled(set.isEmpty() ^ true);
        button.setAlpha(set.isEmpty() ? 0.45f : 1.0f);
    }

    static /* synthetic */ void lambda$showWebImagePicker$248(Set set, BaseAdapter baseAdapter, Runnable runnable, AdapterView adapterView, View view, int i, long j) {
        if (set.contains(Integer.valueOf(i))) {
            set.remove(Integer.valueOf(i));
        } else {
            set.add(Integer.valueOf(i));
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$showWebImagePicker$249(List list, Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        for (int i = 0; i < list.size(); i++) {
            set.add(Integer.valueOf(i));
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$showWebImagePicker$250(Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        set.clear();
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static /* synthetic */ void lambda$showWebImagePicker$251(int[] iArr, int i, int i2, Button button, GridView gridView, BaseAdapter baseAdapter, View view) {
        if (iArr[0] == i) {
            i = i2;
        }
        iArr[0] = i;
        button.setText("Grade: " + iArr[0]);
        gridView.setNumColumns(iArr[0]);
        baseAdapter.notifyDataSetChanged();
    }

    static /* synthetic */ void lambda$updateImportProgress$298(ImportProgress importProgress, String str, int i, int i2) {
        importProgress.label.setText(str);
        if (i > 0) {
            importProgress.bar.setIndeterminate(false);
            importProgress.bar.setMax(i);
            importProgress.bar.setProgress(Math.min(i2, i));
        }
    }

    private LinearLayout lessonCard(final NetUtil.Video video) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 18));
        linearLayout.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(10);
        linearLayout.setLayoutParams(layoutParams);
        ImageView imageView = new ImageView(this);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(144), dp(81)));
        linearLayout.addView(imageView);
        loadLessonThumbInto(imageView, video);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(dp(12), 0, dp(TAB_LESSONS), 0);
        TextView text = text(video.title, 15.0f, Ui.TEXT, true);
        text.setMaxLines(3);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text);
        if (!video.channel.isEmpty()) {
            TextView text2 = text(video.channel, 13.0f, Ui.TEXT_DIM, false);
            text2.setSingleLine(true);
            text2.setEllipsize(TextUtils.TruncateAt.END);
            text2.setPadding(0, dp(TAB_LESSONS), 0, 0);
            linearLayout2.addView(text2);
        }
        StringBuilder sb = new StringBuilder();
        if (!video.durationText.isEmpty()) {
            sb.append("⏱ ");
            sb.append(video.durationText);
        }
        if (!video.viewsText.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("  ·  ");
            }
            sb.append(video.viewsText);
        }
        if (sb.length() > 0) {
            TextView text3 = text(sb.toString(), 12.0f, Ui.TEXT_DIM, false);
            text3.setSingleLine(true);
            text3.setEllipsize(TextUtils.TruncateAt.END);
            text3.setPadding(0, dp(TAB_LESSONS), 0, 0);
            linearLayout2.addView(text3);
        }
        if ("pt".equals(video.lang) || "en".equals(video.lang)) {
            TextView text4 = text("pt".equals(video.lang) ? "🇧🇷 em português" : "🌎 gringo · veja dublagem/legenda", 12.0f, "pt".equals(video.lang) ? Ui.TEXT : Ui.SELECT, true);
            text4.setPadding(0, dp(TAB_PROFILE), 0, 0);
            linearLayout2.addView(text4);
        }
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        boolean isFavoriteLesson = this.store.isFavoriteLesson(video.id);
        Button button = new Button(this);
        applyAppIcon(button, "★", 26);
        button.setAlpha(isFavoriteLesson ? 1.0f : 0.45f);
        button.setTextSize(24.0f);
        button.setTextColor(isFavoriteLesson ? Ui.SELECT : Ui.TEXT_DIM);
        button.setBackground(roundedBg(Ui.SURFACE_ALT, 14));
        button.setPadding(0, 0, 0, 0);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(52)));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda137
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m99lambda$lessonCard$198$comvictorvictorcriaMainActivity(video, view);
            }
        });
        linearLayout.addView(button);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda138
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m100lambda$lessonCard$199$comvictorvictorcriaMainActivity(video, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda139
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m102lambda$lessonCard$201$comvictorvictorcriaMainActivity(video, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /** Dedup de thumbs em voo: rolagem rápida não enfileira o mesmo decode dezenas de vezes. */
    private boolean beginThumbLoad(String key, ImageView imageView, Object expectedTag) {
        if (this.thumbLoading.add(key)) return true;
        // outra célula já está carregando: quando terminar, preenche esta do cache
        this.mainHandler.postDelayed(() -> {
            Bitmap b = this.thumbCache.get(key);
            if (b != null && expectedTag.equals(imageView.getTag())) imageView.setImageBitmap(b);
        }, 700L);
        return false;
    }

    public void loadBookThumbInto(final ImageView imageView, final TextView textView, final Store.Book book) {
        String str = "book:" + book.id;
        imageView.setTag(str);
        Bitmap bitmap = this.thumbCache.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            textView.setVisibility(8);
        } else {
            imageView.setImageBitmap(null);
            textView.setVisibility(0);
            if (!beginThumbLoad(str, imageView, str)) return;
            this.thumbPool.execute(() -> {
                try { m103lambda$loadBookThumbInto$94$comvictorvictorcriaMainActivity(book, str, imageView, textView); }
                finally { this.thumbLoading.remove(str); }
            });
        }
    }

    private void loadLessonThumbInto(final ImageView imageView, final NetUtil.Video video) {
        String str = "yt:" + video.id;
        imageView.setTag(str);
        Bitmap bitmap = this.thumbCache.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            return;
        }
        imageView.setImageBitmap(null);
        if (video.thumbUrl == null || video.thumbUrl.isEmpty()) {
            return;
        }
        if (!beginThumbLoad(str, imageView, str)) return;
        this.thumbPool.execute(() -> {
            try { m104xd9fd2865(video, str, imageView); }
            finally { this.thumbLoading.remove(str); }
        });
    }

    private void loadMoreDenseGrid() {
        WebView activeSocialWebView = activeSocialWebView();
        if (this.denseGridLoading || activeSocialWebView == null) {
            return;
        }
        if (!isOnline()) {
            toast("Sem internet agora.");
            return;
        }
        this.denseGridLoading = true;
        updateDenseLoadMoreButton();
        activeSocialWebView.evaluateJavascript("window.scrollBy(0,Math.round(window.innerHeight*2.2));'ok'", null);
        activeSocialWebView.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda156
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m105lambda$loadMoreDenseGrid$242$comvictorvictorcriaMainActivity();
            }
        }, 1600L);
    }

    private void loadProfilePhotoInto(final ImageView imageView, final TextView textView) {
        if (!this.store.hasProfilePhoto()) {
            imageView.setImageBitmap(null);
            if (textView != null) {
                textView.setVisibility(0);
                return;
            }
            return;
        }
        final File profilePhotoFile = this.store.profilePhotoFile();
        String str = "profile:" + profilePhotoFile.lastModified() + ":" + profilePhotoFile.length();
        imageView.setTag(str);
        Bitmap bitmap = this.thumbCache.get(str);
        if (bitmap == null) {
            // avatar é pequeno: decodifica na hora em 256px em vez de
            // esperar atrás da fila de miniaturas da grade (era por
            // isso que a foto só aparecia bem depois de abrir o app)
            bitmap = ImageUtil.decodeSampled(profilePhotoFile, 256);
            if (bitmap != null) this.thumbCache.put(str, bitmap);
        }
        if (bitmap == null) {
            if (textView != null) textView.setVisibility(0);
            return;
        }
        imageView.setImageBitmap(bitmap);
        if (textView != null) {
            textView.setVisibility(8);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadThumbInto(final ImageView imageView, final Store.ImageItem imageItem) {
        imageView.setTag(imageItem.id);
        final String key = imageItem.id + ":" + this.store.imageFile(imageItem).lastModified();
        Bitmap bitmap = this.thumbCache.get(key);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageBitmap(null);
            if (!beginThumbLoad(key, imageView, imageItem.id)) return;
            this.thumbPool.execute(() -> {
                try { m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(imageItem, imageView); }
                finally { this.thumbLoading.remove(key); }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadWebThumbInto(ImageView imageView, NetUtil.WebImage webImage, int i) {
        loadWebThumbIntoTarget(imageView, webImage, i >= 8 ? 192 : i >= TAB_PROFILE ? 256 : 384);
    }

    private void loadWebThumbIntoTarget(final ImageView imageView, NetUtil.WebImage webImage, final int i) {
        String str = "web:" + webImage.sourceKey + ":" + i;
        imageView.setTag(str);
        Bitmap bitmap = this.thumbCache.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            return;
        }
        imageView.setImageBitmap(null);
        final String bestUrl = webImage.thumbUrl.isEmpty() ? webImage.bestUrl() : webImage.thumbUrl;
        if (bestUrl.isEmpty()) {
            return;
        }
        final String currentSocialUrl = currentSocialUrl();
        if (!beginThumbLoad(str, imageView, str)) return;
        this.thumbPool.execute(() -> {
            try { m108xd4e4fd8d(str, i, bestUrl, currentSocialUrl, imageView); }
            finally { this.thumbLoading.remove(str); }
        });
    }

    private Button mascotButton(String str, boolean z, final Runnable runnable) {
        Button bigButton = bigButton(str, z);
        bigButton.setTextSize(14.0f);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda291
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        return bigButton;
    }

    private LinearLayout mascotCardHeader(String str, String str2) {
        return mascotCardHeader(str, str2, R.drawable.mascot);
    }

    private LinearLayout mascotCardHeader(String str, String str2, int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        if (isPatoncio()) {
            String gif = i == R.drawable.mascot_angry ? "mascotes/patoncio-bravo.gif"
                    : i == R.drawable.mascot_annoyed ? "mascotes/patoncio-impaciente.gif"
                    : i == R.drawable.mascot_worried ? "mascotes/patoncio-impaciente.gif"
                    : "mascotes/patoncio-cafe.gif";
            GifView gv = new GifView(this, gif);
            int mh = isLandscape() ? 118 : 148;
            gv.setLayoutParams(new LinearLayout.LayoutParams(dp(Math.round(mh * 0.9f)), dp(mh)));
            linearLayout.addView(gv);
        } else {
            ImageView mascotImageView = mascotImageView(isLandscape() ? 118 : 148, i);
            this.mascotCardImage = mascotImageView;
            linearLayout.addView(mascotImageView);
        }
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(roundedBg(Ui.SURFACE_ALT, 16));
        linearLayout2.setPadding(dp(14), dp(12), dp(14), dp(12));
        linearLayout2.addView(text(str, 18.0f, Ui.TEXT, true));
        TextView text = text(str2, 14.0f, Ui.TEXT, false);
        text.setPadding(0, dp(TAB_PROFILE), 0, 0);
        linearLayout2.addView(text);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return linearLayout;
    }

    private ImageView mascotImageView(int i) {
        return mascotImageView(i, R.drawable.mascot);
    }

    private ImageView mascotImageView(int i, int i2) {
        ImageView imageView = new ImageView(this);
        imageView.setImageResource(i2);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(Math.round(i * 0.72f)), dp(i)));
        return imageView;
    }

    private void maybePromptBreakReminder(final Store.Board board) {
        if (StudyUtil.shouldPrompt(this.store.breakRemindersEnabled, board.id, this.breakPromptedBoardIds, this.store.nextBreakReminderAt, this.store.breakBoardId, System.currentTimeMillis())) {
            this.breakPromptedBoardIds.add(board.id);
            this.mainHandler.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda30
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m109x124a1b66(board);
                }
            }, 400L);
        }
    }

    private Button miniPlayerButton(String str) {
        Button button = new Button(this);
        applyAppIcon(button, str, 24);
        button.setTextSize(17.0f);
        button.setAllCaps(false);
        button.setTextColor(Ui.TEXT);
        button.setBackground(roundedBg(Ui.SURFACE_ALT, 22));
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        return button;
    }

    private void miniPlayerPlayPause() {
        MediaController mediaController;
        if (this.miniPlayerFallback || (mediaController = this.mediaController) == null) {
            dispatchMediaKey(85);
            return;
        }
        PlaybackState playbackState = mediaController.getPlaybackState();
        if (playbackState != null && playbackState.getState() == 3) {
            this.mediaController.getTransportControls().pause();
        } else {
            this.mediaController.getTransportControls().play();
        }
        this.mainHandler.postDelayed(new MainActivity$$ExternalSyntheticLambda88(this), 350L);
    }

    private void miniPlayerSkip(boolean z) {
        MediaController mediaController;
        if (this.miniPlayerFallback || (mediaController = this.mediaController) == null) {
            dispatchMediaKey(z ? 87 : 88);
            return;
        }
        if (z) {
            mediaController.getTransportControls().skipToNext();
        } else {
            mediaController.getTransportControls().skipToPrevious();
        }
        this.mainHandler.postDelayed(new MainActivity$$ExternalSyntheticLambda88(this), 450L);
    }

    private void moveImage(final Store.Topic topic, final Store.ImageItem imageItem) {
        ArrayList arrayList = new ArrayList();
        for (Store.Topic topic2 : this.store.topics) {
            if (topic2 != topic) {
                arrayList.add(topic2);
            }
        }
        if (arrayList.isEmpty()) {
            toast("Crie outra pasta primeiro para mover a imagem.");
            return;
        }
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((Store.Topic) arrayList.get(i)).name;
        }
        themedDialog().setTitle("Mover para…").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.m110lambda$moveImage$66$comvictorvictorcriaMainActivity(topic, imageItem, arrayList, dialogInterface, i2);
            }
        }).show();
    }

    private void moveStudyItem(int i, int i2) {
        int i3 = i2 + i;
        if (i < 0 || i >= this.store.studyItems.size() || i3 < 0 || i3 >= this.store.studyItems.size()) {
            return;
        }
        Collections.swap(this.store.studyItems, i, i3);
        this.store.save();
        render();
    }

    private void onBookFolderPicked(Uri uri) {
        String str = null;
        try {
            getContentResolver().takePersistableUriPermission(uri, 1);
        } catch (Exception unused) {
        }
        String str2 = this.store.booksFolderUri;
        if (str2 != null && !str2.isEmpty() && !str2.equals(uri.toString())) {
            try {
                getContentResolver().releasePersistableUriPermission(Uri.parse(str2), 1);
            } catch (Exception unused2) {
            }
        }
        if (str2 == null || !str2.equals(uri.toString())) {
            this.suppressGridRestore = true; // pasta nova: começa do início
        }
        this.store.booksFolderUri = uri.toString();
        try {
            str = displayName(DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri)));
        } catch (Exception unused3) {
            str = null;
        }
        Store store = this.store;
        if (str == null) {
            str = "Pasta de PDFs";
        }
        store.booksFolderName = str;
        this.bookFolderWarning = "";
        this.store.save();
        this.tab = 3;
        this.currentTopic = null;
        scanBookFolder();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDenseImagesCollected(List<NetUtil.WebImage> list, boolean z) {
        int i = 0;
        this.denseGridLoading = false;
        if (!this.denseGridWanted) return; // fechou enquanto coletava: não reabre
        updateDenseLoadMoreButton();
        HashSet hashSet = new HashSet();
        Iterator<NetUtil.WebImage> it = this.denseGridImages.iterator();
        while (it.hasNext()) {
            hashSet.add(it.next().sourceKey);
        }
        for (NetUtil.WebImage webImage : list) {
            if (hashSet.add(webImage.sourceKey)) {
                this.denseGridImages.add(webImage);
                i++;
            }
        }
        AlertDialog alertDialog = this.denseGridDialog;
        if (alertDialog == null || !alertDialog.isShowing()) {
            if (this.denseGridImages.isEmpty()) {
                themedDialog().setTitle("Nenhuma imagem nesta tela").setMessage("Não achei imagens aproveitáveis já carregadas aqui. Role a página para carregar as imagens, abra a pasta/perfil e tente a grade de novo.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
                return;
            } else {
                showDenseNativeGrid();
                return;
            }
        }
        BaseAdapter baseAdapter = this.denseGridAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateDenseHeader();
        if (z) {
            toast(i > 0 ? i + " imagens novas (" + this.denseGridImages.size() + " no total)" : "Nenhuma imagem nova por enquanto — role mais a página ou tente de novo.");
        }
    }

    private void openBoard(Store.Board board) {
        if (board == null) {
            return;
        }
        this.currentBoard = board;
        this.boardOpen = true;
        this.tab = 2;
        render();
        maybePromptBreakReminder(board);
    }

    private void openDenseNativeGrid() {
        int denseColumnsFor = denseColumnsFor(currentSocialUrl());
        if (denseColumnsFor <= 2) {
            denseColumnsFor = TAB_PROFILE;
        }
        openDenseNativeGrid(denseColumnsFor);
    }

    private void openDenseNativeGrid(int i) {
        this.denseGridWanted = true;
        this.denseGridColumns = i;
        AlertDialog alertDialog = this.denseGridDialog;
        if (alertDialog != null && alertDialog.isShowing()) {
            GridView gridView = this.denseGridView;
            if (gridView != null) {
                gridView.setNumColumns(i);
            }
            BaseAdapter baseAdapter = this.denseGridAdapter;
            if (baseAdapter != null) {
                baseAdapter.notifyDataSetChanged();
            }
            updateDenseHeader();
            return;
        }
        if (this.scrollCollectActive || this.collectPending) {
            toast("Espere a leitura terminar (ou toque no 🚫) para abrir a grade.");
            return;
        }
        if (!isOnline()) {
            toast("Sem internet agora. As imagens já baixadas seguem offline.");
            return;
        }
        this.denseGridImages.clear();
        toast("Montando a grade de " + i + " colunas…");
        collectImagesFromPage(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openNotes(final Store.ImageItem imageItem, final Runnable runnable) {
        final EditText editText = new EditText(this);
        editText.setHint("Escreva suas observações e ideias sobre esta imagem…");
        editText.setText(imageItem.note == null ? "" : imageItem.note);
        editText.setSelection(editText.getText().length());
        editText.setMinLines(5);
        editText.setGravity(48);
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.TEXT_DIM);
        android.graphics.drawable.GradientDrawable fieldBg = monoGradient(Ui.SURFACE_ALT, 16);
        editText.setBackground(fieldBg);
        editText.setPadding(dp(12), dp(10), dp(12), dp(10));
        // Janela popup móvel embaixo, com ✕ para fechar (mesmo padrão do menu da articulação):
        // a imagem/prancheta continua visível atrás enquanto ele anota.
        if (this.notesPopup != null && this.notesPopup.isShowing()) this.notesPopup.dismiss();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(14));
        android.graphics.drawable.GradientDrawable bg = monoGradient(Ui.SURFACE, 26);
        box.setBackground(bg);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.addView(text("⠿  ✎ Notas da imagem", 16.0f, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button close = chip("✕", false);
        header.addView(close);
        box.addView(header);
        box.addView(editText);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        if (imageItem.hasNote()) {
            Button delete = chip("Apagar nota", false);
            actions.addView(delete);
            delete.setOnClickListener(v -> {
                imageItem.note = "";
                this.store.save();
                toast("Nota apagada.");
                dismissPopupAnimated(this.notesPopup, box, runnable);
            });
        }
        Button cancel = chip("Cancelar", false);
        actions.addView(cancel);
        Button save = chip("Salvar", true);
        actions.addView(save);
        box.addView(actions);
        box.addView(text("Arraste pelo título para deixar a janela onde quiser. Toque no ✕ para fechar sem salvar.", 11.0f, Ui.TEXT_DIM, false));
        int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
        android.widget.PopupWindow popup = new android.widget.PopupWindow(
                box, width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setOutsideTouchable(false);
        popup.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        close.setOnClickListener(v -> dismissPopupAnimated(popup, box, null));
        cancel.setOnClickListener(v -> dismissPopupAnimated(popup, box, null));
        save.setOnClickListener(v -> {
            imageItem.note = editText.getText().toString().trim();
            this.store.save();
            toast(imageItem.hasNote() ? "Nota salva." : "Nota apagada.");
            dismissPopupAnimated(popup, box, runnable);
        });
        final float[] drag = new float[4];
        header.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - drag[0]);
                    int dy = (int) (e.getRawY() - drag[1]);
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    popup.update((int) drag[2] + dx, (int) drag[3] + dy, -1, -1);
                    drag[2] += dx; drag[3] += dy;
                    break;
            }
            return true;
        });
        int xOff = (getResources().getDisplayMetrics().widthPixels - width) / 2;
        int yOff = (int) (getResources().getDisplayMetrics().heightPixels * 0.55f);
        drag[2] = xOff;
        drag[3] = yOff;
        popup.showAtLocation(this.contentFrame, android.view.Gravity.TOP | android.view.Gravity.START, xOff, yOff);
        this.notesPopup = popup;
        animatePopupIn(box);
        editText.requestFocus();
    }

    private android.widget.PopupWindow notesPopup;

    private void openReader(Store.Book book) {
        closeReaderSession();
        this.readerBook = book;
        this.readerPage = Math.max(0, book.lastPage);
        this.readerPageCount = Math.max(0, book.pageCount);
        this.readerOpen = true;
        this.readerBuilt = false;
        render();
    }

    private void openReaderSession() {
        final Store.Book book = this.readerBook;
        int i = this.readerRenderToken + 1;
        this.readerRenderToken = i;
        this.readerLoading.setVisibility(0);
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m116lambda$openReaderSession$117$comvictorvictorcriaMainActivity(book, i);
            }
        });
    }

    private void openSocialLink(Store.SocialLink socialLink) {
        openSocialUrl(socialLink.name, socialLink.url, socialLink);
    }

    private void openSocialUrl(String str, String str2) {
        openSocialUrl(str, str2, null);
    }

    private void openSocialUrl(String str, String str2, Store.SocialLink socialLink) {
        if (!isOnline()) {
            themedDialog().setTitle("Sem internet").setMessage("Abrir as redes sociais precisa de internet. As imagens que você já baixou e o resto do app continuam funcionando offline.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        rememberSocialPage();
        if (!this.socialWebOpen) {
            this.socialReturnTab = this.tab;
            this.socialReturnTopic = this.currentTopic;
            this.socialReturnBoardOpen = this.boardOpen;
        }
        if (str == null || str.isEmpty()) {
            str = "Rede social";
        }
        this.socialWebName = str;
        this.socialWebOpen = true;
        this.tab = TAB_PROFILE;
        this.currentTopic = null;
        exitSelection();
        // Aba própria por site/banco: só link SALVO usa o id como
        // identidade; banco de referência (link efêmero, id novo a cada
        // toque) usa a URL inicial, então reabre a mesma aba/caminho.
        boolean savedLink = socialLink != null
                && this.store.socialLinks.contains(socialLink);
        String key = savedLink ? socialTabKey(str2, socialLink)
                : "url:" + (str2 == null ? "" : str2);
        SocialTab tab = this.socialTabs.remove(key); // remove+put = mais recente
        if (tab == null) {
            tab = new SocialTab(key, str2, socialLink);
        } else {
            tab.homeUrl = str2;
            if (socialLink != null) tab.link = socialLink;
        }
        this.socialTabs.put(key, tab);
        // pausa a aba anterior sem destruir: ela continua onde estava
        if (this.activeSocialTab != null && this.activeSocialTab != tab) {
            rememberSocialTab(this.activeSocialTab);
            if (this.activeSocialTab.webView != null) {
                try { this.activeSocialTab.webView.onPause(); } catch (Exception ignored) { }
            }
        }
        this.activeSocialTab = tab;
        this.socialWebLink = socialLink;
        this.socialWebHomeUrl = str2;
        if (tab.webView == null) {
            tab.webView = createSocialWebView(false, tab);
            String target = savedSocialLastUrl(tab);
            if (target == null || !NetUtil.isHttpUrl(target)) target = str2;
            tab.loading = true;
            this.socialMainLoading = true;
            tab.webView.loadUrl(target);
        }
        // aba já viva: NÃO recarrega nem troca a URL — volta exatamente
        // para a página, histórico e rolagem onde o usuário parou
        this.socialWebView = tab.webView;
        this.socialMainLoading = tab.loading;
        trimSocialTabs();
        render();
    }

    private void openUrl(String str) {
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception unused) {
            toast("Nenhum app encontrado para abrir este link.");
        }
    }

    /** Imagens da pasta na ordem exibida na grade (ordenação escolhida). */
    private ArrayList<ImageRef> folderImageRefs(Store.Topic topic) {
        ArrayList<ImageRef> refs = new ArrayList();
        for (Store.ImageItem item : topic.images) refs.add(new ImageRef(topic, item));
        if (this.imageSortMode != 0) {
            java.util.Collections.sort(refs, (a, b) -> {
                Store.ImageItem ia = a.item, ib = b.item;
                String na = ia.title == null || ia.title.isEmpty() ? ia.fileName : ia.title;
                String nb = ib.title == null || ib.title.isEmpty() ? ib.fileName : ib.title;
                switch (this.imageSortMode) {
                    case 1: return na.compareToIgnoreCase(nb);
                    case 2: return nb.compareToIgnoreCase(na);
                    case 3: case 5: return Long.compare(ia.addedAt, ib.addedAt);
                    default: return Long.compare(ib.addedAt, ia.addedAt);
                }
            });
        }
        return refs;
    }

    private void openViewer(Store.Topic topic, Store.ImageItem imageItem) {
        openViewer(topic, imageItem, null);
    }

    private void openViewer(Store.Topic topic, Store.ImageItem imageItem, View fromView) {
        // captura ANTES de trocar de tela: fundo desfocado + origem
        this.viewerFromRect = null;
        this.viewerFromBitmap = null;
        if (this.viewerBackdropBitmap != null) {
            try { this.viewerBackdropBitmap.recycle(); } catch (Exception ignored) { }
            this.viewerBackdropBitmap = null;
        }
        this.viewerBackdropBitmap = captureBlurredBackdrop();
        if (fromView != null && this.contentFrame != null
                && fromView.getWidth() > 0 && fromView.getHeight() > 0) {
            int[] loc = new int[2];
            int[] base = new int[2];
            fromView.getLocationOnScreen(loc);
            this.contentFrame.getLocationOnScreen(base);
            this.viewerFromRect = new android.graphics.Rect(
                    loc[0] - base[0], loc[1] - base[1],
                    loc[0] - base[0] + fromView.getWidth(),
                    loc[1] - base[1] + fromView.getHeight());
            if (fromView.getTag() instanceof ImageHolder) {
                android.graphics.drawable.Drawable d =
                        ((ImageHolder) fromView.getTag()).image.getDrawable();
                if (d instanceof android.graphics.drawable.BitmapDrawable) {
                    this.viewerFromBitmap =
                            ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
                }
            }
        }
        this.viewerOpenAnimPending = true;
        this.viewerTopic = topic;
        this.viewerImage = imageItem;
        // sequência do deslize: mesma ordem da grade de onde abriu
        this.viewerList.clear();
        if (this.currentTopic != null && topic == this.currentTopic) {
            this.viewerList.addAll(folderImageRefs(topic));
        } else if (this.tab == TAB_IMAGES && !this.filteredImages.isEmpty()) {
            this.viewerList.addAll(this.filteredImages);
        } else if (topic != null) {
            for (Store.ImageItem item : topic.images) {
                this.viewerList.add(new ImageRef(topic, item));
            }
        }
        this.viewerIndex = -1;
        for (int i = 0; i < this.viewerList.size(); i++) {
            if (this.viewerList.get(i).item == imageItem) { this.viewerIndex = i; break; }
        }
        if (this.viewerIndex < 0) {
            this.viewerList.clear();
            this.viewerList.add(new ImageRef(topic, imageItem));
            this.viewerIndex = 0;
        }
        this.viewerEnterDirection = 0;
        this.viewerEnterBitmapId = null;
        this.viewerOpen = true;
        render();
    }

    /** Troca para a próxima/anterior ao fim do deslize, sem piscada:
     *  a prévia já está no lugar e vira a imagem enquanto a versão
     *  em alta resolução carrega por cima. */
    private void viewerSwipeTo(int direction) {
        int target = this.viewerIndex + direction;
        if (target < 0 || target >= this.viewerList.size()) return;
        ImageRef ref = this.viewerList.get(target);
        this.viewerIndex = target;
        this.viewerTopic = ref.topic;
        this.viewerImage = ref.item;
        this.viewerEnterDirection = direction;
        this.viewerEnterBitmapId = this.viewerPreviewCache.containsKey(ref.item.id)
                ? ref.item.id : null;
        render();
    }

    /** Carrega (1280px) as prévias da anterior/próxima e poda o cache
     *  para só atual + vizinhas, sem estourar o teto de memória. */
    private void loadViewerPreviews(final ImageView prevPreview,
                                    final ImageView nextPreview) {
        final String currentId = this.viewerImage.id;
        java.util.Set<String> keep = new java.util.HashSet<>();
        keep.add(currentId);
        for (int direction = -1; direction <= 1; direction += 2) {
            int target = this.viewerIndex + direction;
            if (target < 0 || target >= this.viewerList.size()) continue;
            final ImageRef ref = this.viewerList.get(target);
            keep.add(ref.item.id);
            final ImageView preview = direction < 0 ? prevPreview : nextPreview;
            Bitmap cached = this.viewerPreviewCache.get(ref.item.id);
            if (cached != null) {
                preview.setImageBitmap(cached);
                continue;
            }
            this.thumbPool.execute(() -> {
                Bitmap bitmap = ImageUtil.decodeSampled(
                        this.store.imageFile(ref.item), 1280);
                if (bitmap == null) return;
                runOnUiThread(() -> {
                    if (!this.viewerOpen || this.viewerImage == null
                            || !currentId.equals(this.viewerImage.id)) return;
                    this.viewerPreviewCache.put(ref.item.id, bitmap);
                    preview.setImageBitmap(bitmap);
                });
            });
        }
        this.viewerPreviewCache.keySet().retainAll(keep);
    }

    private void persistMiniPlayerPosition() {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.miniPlayerView.getLayoutParams();
        int max = Math.max(1, this.root.getWidth() - this.miniPlayerView.getWidth());
        int max2 = Math.max(1, this.root.getHeight() - this.miniPlayerView.getHeight());
        this.store.miniPlayerPosX = clampFloat(layoutParams.leftMargin / max);
        this.store.miniPlayerPosY = clampFloat(layoutParams.topMargin / max2);
        this.store.save();
    }

    private MediaController pickActiveSession() {
        MediaSessionManager mediaSessionManager = this.mediaSessionManager;
        MediaController mediaController = null;
        if (mediaSessionManager == null) {
            return null;
        }
        try {
            int i = -1;
            for (MediaController mediaController2 : mediaSessionManager.getActiveSessions(new ComponentName(this, (Class<?>) MediaListenerService.class))) {
                if (!getPackageName().equals(mediaController2.getPackageName())) {
                    PlaybackState playbackState = mediaController2.getPlaybackState();
                    int state = playbackState == null ? 0 : playbackState.getState();
                    if (state != 1 && state != 0 && state != 7) {
                        int i2 = state == 3 ? 100 : state == TAB_PROFILE ? 80 : 40;
                        MediaMetadata metadata = mediaController2.getMetadata();
                        if (metadata != null && metadata.getString("android.media.metadata.TITLE") != null) {
                            i2 += 10;
                        }
                        if (i2 > i) {
                            mediaController = mediaController2;
                            i = i2;
                        }
                    }
                }
            }
        } catch (Exception unused) {
        }
        return mediaController;
    }

    private void pickBookFolder() {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");
        intent.addFlags(65);
        try {
            startActivityForResult(intent, REQ_PICK_BOOK_FOLDER);
        } catch (Exception unused) {
            toast("Nenhum seletor de pastas encontrado no celular.");
        }
    }

    private void pickBooks() {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("application/pdf");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        try {
            startActivityForResult(intent, REQ_PICK_BOOKS);
        } catch (Exception unused) {
            toast("Nenhum seletor de arquivos encontrado no celular.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pickFolderThenImages() {
        if (this.store.topics.isEmpty()) {
            promptName("Nova pasta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda171
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m117xbf131f4b((String) obj);
                }
            });
            return;
        }
        String[] strArr = new String[this.store.topics.size()];
        for (int i = 0; i < this.store.topics.size(); i++) {
            strArr[i] = this.store.topics.get(i).name;
        }
        themedDialog().setTitle("Adicionar em qual pasta?").setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda172
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.m118xbc81f775(dialogInterface, i2);
            }
        }).show();
    }

    private void pickImageForColors() {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        try {
            startActivityForResult(intent, REQ_PICK_COLOR_IMAGE);
        } catch (Exception unused) {
            toast("Nenhum seletor de imagens encontrado no celular.");
        }
    }

    private void pickImagesFor(Store.Topic topic) {
        this.importTarget = topic;
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        intent.addFlags(1);
        try {
            startActivityForResult(intent, REQ_PICK_IMAGES);
        } catch (Exception unused) {
            pickImagesFromFiles(topic);
        }
    }

    private void pickImagesFromFiles(Store.Topic topic) {
        this.importTarget = topic;
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        intent.addFlags(1);
        try {
            startActivityForResult(intent, REQ_PICK_IMAGES_FILES);
        } catch (Exception unused) {
            toast("Nenhum seletor de imagens encontrado no celular.");
        }
    }

    /** Foto de capa: galeria, pastas do app ou sites salvos. */
    private void askCoverSource() {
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
            try (java.io.InputStream in = new java.io.FileInputStream(src);
                 java.io.OutputStream out = new java.io.FileOutputStream(this.store.profileCoverFile())) {
                byte[] buf = new byte[65536]; int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            } catch (Exception ignored) { }
            runOnUiThread(() -> { toast("Capa atualizada 🖼️"); renderPreservingScroll(); });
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
            @Override public Object getItem(int i) { return topic.images.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public android.view.View getView(int i, android.view.View cv, android.view.ViewGroup parent) {
                ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.GridView.LayoutParams(-1, dp(96)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                loadThumbInto(iv, topic.images.get(i));
                return iv;
            }
        });
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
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
        String[] names = new String[this.store.socialLinks.size()];
        for (int i = 0; i < names.length; i++) names[i] = this.store.socialLinks.get(i).name;
        themedDialog().setTitle("🌐 Abrir qual site?")
            .setItems(names, (d, which) -> {
                toast("Abra a foto e use ⬇ Baixar imagens da tela: ela pergunta a pasta e vira capa se você escolher.");
                openSocialLink(this.store.socialLinks.get(which));
            })
            .setNegativeButton("✕ Fechar", null).show();
    }

    private void pickProfilePhoto() {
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
    public void positionMascotCard() {
        FrameLayout frameLayout;
        if (this.mascotView == null || (frameLayout = this.root) == null) {
            return;
        }
        if (frameLayout.getWidth() == 0) {
            this.root.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda136
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.positionMascotCard();
                }
            });
            return;
        }
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.mascotView.getLayoutParams();
        layoutParams.width = Math.min(dp(isLandscape() ? 560 : 460), this.root.getWidth() - dp(16));
        layoutParams.height = -2;
        layoutParams.gravity = 81;
        layoutParams.bottomMargin = dp(isLandscape() ? 64 : 84);
        this.mascotView.setLayoutParams(layoutParams);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void positionMiniPlayer() {
        FrameLayout frameLayout;
        if (this.miniPlayerView == null || (frameLayout = this.root) == null) {
            return;
        }
        if (frameLayout.getWidth() == 0 || this.root.getHeight() == 0) {
            this.root.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.positionMiniPlayer();
                }
            });
            return;
        }
        int dp = this.store.miniPlayerCollapsed ? dp(64) : Math.min(dp(430), this.root.getWidth() - dp(16));
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.miniPlayerView.getLayoutParams();
        layoutParams.width = dp;
        layoutParams.height = -2;
        layoutParams.gravity = 8388659;
        this.miniPlayerView.setLayoutParams(layoutParams);
        this.miniPlayerView.measure(View.MeasureSpec.makeMeasureSpec(dp, 1073741824), View.MeasureSpec.makeMeasureSpec(0, 0));
        int measuredHeight = this.miniPlayerView.getMeasuredHeight();
        int max = Math.max(0, this.root.getWidth() - dp);
        int max2 = Math.max(0, this.root.getHeight() - measuredHeight);
        int round = Math.round(clampFloat(this.store.miniPlayerPosX < 0.0f ? 0.5f : this.store.miniPlayerPosX) * max);
        int max3 = this.store.miniPlayerPosY < 0.0f ? Math.max(dp(8), max2 - dp(92)) : Math.round(clampFloat(this.store.miniPlayerPosY) * max2);
        layoutParams.leftMargin = clampInt(round, 0, max);
        layoutParams.topMargin = clampInt(max3, 0, max2);
        this.miniPlayerView.setLayoutParams(layoutParams);
    }

    private void presetSocialLink(String str, String str2, String str3) {
        for (Store.SocialLink socialLink : this.store.socialLinks) {
            if (socialLink.url.toLowerCase(Locale.ROOT).contains(str3)) {
                openSocialLink(socialLink);
                return;
            }
        }
        editSocialLink(null, str, str2);
    }

    private TextView priorityBadge(int i, String str) {
        TextView text = text(str, 12.0f, PRIORITY_TEXT_COLORS[i], true);
        text.setGravity(17);
        text.setBackground(roundedBg(PRIORITY_COLORS[i], 15));
        text.setPadding(dp(12), dp(5), dp(12), dp(5));
        return text;
    }

    private EditText profileInput(String str, String str2) {
        EditText editText = new EditText(this);
        editText.setHint(str);
        editText.setHintTextColor(Ui.TEXT_DIM);
        editText.setTextColor(Ui.TEXT);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(roundedBg(Ui.SEARCH_BG, 16));
        editText.setPadding(dp(16), dp(13), dp(16), dp(13));
        if (str2 != null) {
            editText.setText(str2);
            editText.setSelection(editText.getText().length());
        }
        return editText;
    }

    private void promptCustomBreakInterval(final Store.Board board) {
        final EditText profileInput = profileInput("Minutos (1 a 480)", String.valueOf(this.store.breakIntervalMinutes));
        profileInput.setInputType(2);
        profileInput.setSelection(profileInput.getText().length());
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(20), dp(8), dp(20), 0);
        linearLayout.addView(profileInput);
        themedDialog().setTitle("Em quantos minutos eu apareço, safado?").setView(linearLayout).setPositiveButton("Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda298
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m119x20cb6f31(profileInput, board, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    private void promptGoToPage() {
        if (this.readerPageCount <= 0) {
            return;
        }
        final EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setHint("1 a " + this.readerPageCount);
        editText.setText(String.valueOf(this.readerPage + 1));
        editText.setSelection(editText.getText().length());
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setPadding(dp(16), dp(8), dp(16), 0);
        frameLayout.addView(editText);
        themedDialog().setTitle("Ir para a página").setView(frameLayout).setPositiveButton("Ir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda154
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m120lambda$promptGoToPage$120$comvictorvictorcriaMainActivity(editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    private void promptName(String str, String str2, Consumer<String> consumer) {
        promptName(str, str2, false, consumer);
    }

    private void promptName(String str, String str2, final boolean z, final Consumer<String> consumer) {
        final EditText editText = new EditText(this);
        editText.setHint("Nome");
        editText.setSingleLine(true);
        editText.setText(str2);
        editText.setSelection(str2.length());
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setPadding(dp(16), dp(8), dp(16), 0);
        frameLayout.addView(editText);
        themedDialog().setTitle(str).setView(frameLayout).setPositiveButton("Salvar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m121lambda$promptName$27$comvictorvictorcriaMainActivity(editText, z, consumer, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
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

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshDenseButton() {
        String str = null;
        if (this.socialDenseButton == null) {
            return;
        }
        int denseColumnsFor = denseColumnsFor(currentSocialUrl());
        Button button = this.socialDenseButton;
        if (denseColumnsFor > 2) {
            str = "▦  " + denseColumnsFor + " colunas";
        } else {
            str = "▦  Grade 6×6";
        }
        button.setText(str);
        this.socialDenseButton.setTextColor(denseColumnsFor > 2 ? Ui.ACCENT_TEXT : Ui.TEXT);
        this.socialDenseButton.setBackground(roundedBg(denseColumnsFor > 2 ? Ui.ACCENT : Ui.SURFACE_ALT, 18));
    }

    private void refreshFilteredBooks() {
        if (this.currentGridView != null && this.currentTopic == null
                && this.tab == TAB_BOOKS && !this.readerOpen) {
            this.currentGridKey = gridScrollKey();
        }
        this.filteredBooks.clear();
        String lowerCase = this.query.trim().toLowerCase(Locale.ROOT);
        synchronized (this.store) {
            for (Store.Book book : this.store.books) {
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
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        TextView textView = this.bookEmpty;
        if (textView != null) {
            textView.setVisibility(this.filteredBooks.isEmpty() ? 0 : 8);
        }
    }

    private void refreshFilteredImages() {
        if (this.currentGridView != null && this.currentTopic == null
                && this.tab == TAB_IMAGES && !this.viewerOpen) {
            this.currentGridKey = gridScrollKey();
        }
        this.filteredImages.clear();
        String lowerCase = this.query.trim().toLowerCase(Locale.ROOT);
        ArrayList<ImageRef> arrayList = new ArrayList();
        for (Store.Topic topic : this.store.topics) {
            Iterator<Store.ImageItem> it = topic.images.iterator();
            while (it.hasNext()) {
                arrayList.add(new ImageRef(topic, it.next()));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda318
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Long.compare(((MainActivity.ImageRef) obj2).item.addedAt, ((MainActivity.ImageRef) obj).item.addedAt);
                return compare;
            }
        });
        for (ImageRef imageRef : arrayList) {
            if (!this.onlyWithNotes || imageRef.item.hasNote()) {
                if (lowerCase.isEmpty() || imageRef.topic.name.toLowerCase(Locale.ROOT).contains(lowerCase) || ((imageRef.item.title != null && imageRef.item.title.toLowerCase(Locale.ROOT).contains(lowerCase)) || (imageRef.item.note != null && imageRef.item.note.toLowerCase(Locale.ROOT).contains(lowerCase)))) {
                    this.filteredImages.add(imageRef);
                }
            }
        }
        BaseAdapter baseAdapter = this.imageAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        TextView textView = this.imageEmpty;
        if (textView != null) {
            textView.setVisibility(this.filteredImages.isEmpty() ? 0 : 8);
        }
    }

    private void refreshFilteredTopics() {
        if (this.currentGridView != null && this.currentTopic == null
                && this.tab == TAB_FOLDERS) {
            this.currentGridKey = gridScrollKey();
        }
        this.filteredTopics.clear();
        String lowerCase = this.query.trim().toLowerCase(Locale.ROOT);
        for (Store.Topic topic : this.store.topics) {
            if (lowerCase.isEmpty() || topic.name.toLowerCase(Locale.ROOT).contains(lowerCase)) {
                this.filteredTopics.add(topic);
            }
        }
        int i = this.sortMode;
        if (i == 0) {
            Collections.sort(this.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda159
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    compare = Long.compare(((Store.Topic) obj2).updatedAt, ((Store.Topic) obj).updatedAt);
                    return compare;
                }
            });
        } else if (i == 1) {
            Collections.sort(this.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda160
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compareToIgnoreCase;
                    compareToIgnoreCase = ((Store.Topic) obj).name.compareToIgnoreCase(((Store.Topic) obj2).name);
                    return compareToIgnoreCase;
                }
            });
        } else if (i == 2) {
            Collections.sort(this.filteredTopics, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda161
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    compare = Integer.compare(((Store.Topic) obj2).images.size(), ((Store.Topic) obj).images.size());
                    return compare;
                }
            });
        }
        BaseAdapter baseAdapter = this.folderAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        TextView textView = this.folderEmpty;
        if (textView != null) {
            textView.setVisibility(this.filteredTopics.isEmpty() ? 0 : 8);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshMiniPlayer() {
        Store store;
        if (this.miniPlayerView == null || (store = this.store) == null) {
            return;
        }
        if (!store.miniPlayerEnabled) {
            this.miniPlayerPlaying = false;
            this.miniPlayerView.setVisibility(8);
            attachMediaController(null);
            return;
        }
        boolean hasNotificationListenerAccess = hasNotificationListenerAccess();
        if (hasNotificationListenerAccess && !this.mediaMonitoring) {
            startMediaMonitoring();
        }
        MediaController pickActiveSession = hasNotificationListenerAccess ? pickActiveSession() : null;
        attachMediaController(pickActiveSession);
        if (pickActiveSession == null) {
            AudioManager audioManager = (AudioManager) getSystemService("audio");
            boolean z = audioManager != null && audioManager.isMusicActive();
            this.miniPlayerPlaying = z && !hasNotificationListenerAccess;
            if (hasNotificationListenerAccess || !z) {
                this.miniPlayerFallback = false;
                this.miniPlayerTrackKey = "";
                if ("fallback".equals(this.miniPlayerDismissedKey)) {
                    this.miniPlayerDismissedKey = "";
                }
                this.miniPlayerView.setVisibility(8);
                return;
            }
            this.miniPlayerFallback = true;
            this.miniPlayerTrackKey = "fallback";
            if ("fallback".equals(this.miniPlayerDismissedKey)) {
                this.miniPlayerView.setVisibility(8);
                return;
            }
            this.miniPlayerCover.setImageBitmap(null);
            this.miniPlayerTitle.setText("Música tocando");
            this.miniPlayerArtist.setText("Controles rápidos · conceda o acesso no Perfil para ver título e capa");
            applyAppIcon(this.miniPlayerPlayPause, "⏸", 24);
            this.miniPlayerPrev.setEnabled(true);
            this.miniPlayerPrev.setAlpha(1.0f);
            this.miniPlayerNext.setEnabled(true);
            this.miniPlayerNext.setAlpha(1.0f);
            this.miniPlayerSeek.setVisibility(8);
            this.miniPlayerTime.setVisibility(8);
            showMiniPlayer();
            return;
        }
        this.miniPlayerFallback = false;
        MediaMetadata metadata = pickActiveSession.getMetadata();
        PlaybackState playbackState = pickActiveSession.getPlaybackState();
        String string = metadata == null ? null : metadata.getString("android.media.metadata.TITLE");
        if (string == null || string.trim().isEmpty()) {
            string = metadata == null ? null : metadata.getString("android.media.metadata.DISPLAY_TITLE");
        }
        String string2 = metadata == null ? null : metadata.getString("android.media.metadata.ARTIST");
        if (string2 == null || string2.trim().isEmpty()) {
            string2 = metadata == null ? null : metadata.getString("android.media.metadata.ALBUM_ARTIST");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(pickActiveSession.getPackageName());
        sb.append("|");
        sb.append(string == null ? "" : string);
        sb.append("|");
        sb.append(string2 == null ? "" : string2);
        String sb2 = sb.toString();
        if (!sb2.equals(this.miniPlayerTrackKey)) {
            this.miniPlayerTrackKey = sb2;
            Bitmap bitmap = metadata != null ? metadata.getBitmap("android.media.metadata.ALBUM_ART") : null;
            if (bitmap == null && metadata != null) {
                bitmap = metadata.getBitmap("android.media.metadata.ART");
            }
            if (bitmap == null && metadata != null) {
                bitmap = metadata.getBitmap("android.media.metadata.DISPLAY_ICON");
            }
            this.miniPlayerCover.setImageBitmap(bitmap);
        }
        if (sb2.equals(this.miniPlayerDismissedKey)) {
            this.miniPlayerView.setVisibility(8);
            return;
        }
        this.miniPlayerTitle.setText((string == null || string.trim().isEmpty()) ? "Tocando agora" : string.trim());
        this.miniPlayerArtist.setText(string2 != null ? string2.trim() : "");
        boolean z2 = playbackState != null && playbackState.getState() == 3;
        this.miniPlayerPlaying = z2;
        applyAppIcon(this.miniPlayerPlayPause, z2 ? "⏸" : "▶", 24);
        long actions = playbackState == null ? 0L : playbackState.getActions();
        this.miniPlayerPrev.setEnabled((16 & actions) != 0);
        Button button = this.miniPlayerPrev;
        button.setAlpha(button.isEnabled() ? 1.0f : 0.4f);
        this.miniPlayerNext.setEnabled((32 & actions) != 0);
        Button button2 = this.miniPlayerNext;
        button2.setAlpha(button2.isEnabled() ? 1.0f : 0.4f);
        long j = metadata == null ? 0L : metadata.getLong("android.media.metadata.DURATION");
        boolean z3 = j > 0 && (actions & 256) != 0;
        this.miniPlayerSeek.setVisibility(j > 0 ? 0 : 8);
        this.miniPlayerTime.setVisibility(j > 0 ? 0 : 8);
        this.miniPlayerSeek.setEnabled(z3);
        if (j > 0 && playbackState != null) {
            long position = playbackState.getPosition();
            if (z2 && playbackState.getLastPositionUpdateTime() > 0) {
                position += (long) ((SystemClock.elapsedRealtime() - playbackState.getLastPositionUpdateTime()) * playbackState.getPlaybackSpeed());
            }
            long max = Math.max(0L, Math.min(position, j));
            if (!this.miniPlayerSeeking) {
                this.miniPlayerSeek.setProgress((int) ((1000 * max) / j));
            }
            this.miniPlayerTime.setText(formatTrackTime(max) + " / " + formatTrackTime(j));
        }
        showMiniPlayer();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String relativeTime(long j) {
        long currentTimeMillis = System.currentTimeMillis() - j;
        if (currentTimeMillis < StudyUtil.MINUTE_MS) {
            return "agora";
        }
        long j2 = currentTimeMillis / StudyUtil.MINUTE_MS;
        if (j2 < 60) {
            return j2 + "min";
        }
        long j3 = j2 / 60;
        if (j3 < 24) {
            return j3 + "h";
        }
        long j4 = j3 / 24;
        if (j4 < 7) {
            return j4 + "d";
        }
        long j5 = j4 / 7;
        if (j5 < 5) {
            return j5 + "sem";
        }
        long j6 = j4 / 30;
        if (j6 < 12) {
            StringBuilder sb = new StringBuilder();
            sb.append(j6);
            sb.append("mês");
            sb.append(j6 > 1 ? "es" : "");
            return sb.toString();
        }
        StringBuilder sb2 = new StringBuilder();
        long j7 = j4 / 365;
        sb2.append(j7);
        sb2.append("ano");
        sb2.append(j7 > 1 ? "s" : "");
        return sb2.toString();
    }

    private void releaseTreePermission(Uri uri) {
        if (uri.toString().equals(this.store.booksFolderUri)) {
            return;
        }
        try {
            getContentResolver().releasePersistableUriPermission(uri, 1);
        } catch (Exception unused) {
        }
    }

    private void rememberSocialPage() {
        rememberSocialTab(this.activeSocialTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rememberSocialPage(String str) {
        // compatibilidade: só grava se a URL é mesmo da aba ativa;
        // callback atrasado de outra aba nunca sobrescreve esta
        if (this.activeSocialTab == null || this.activeSocialTab.webView == null
                || str == null || !str.equals(this.activeSocialTab.webView.getUrl())) {
            return;
        }
        rememberSocialTab(this.activeSocialTab);
    }

    private void removeDenseGridCss() {
        WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView == null) {
            return;
        }
        activeSocialWebView.evaluateJavascript("(function(){try{if(window.__vcDense){window.__vcDense.obs.disconnect();window.__vcDense=null;}var s=document.getElementById('vc-dense-style');if(s)s.remove();var els=document.querySelectorAll('.vc-pin,.vc-grid');for(var i=0;i<els.length;i++){els[i].classList.remove('vc-pin','vc-grid');}return 'off';}catch(e){return 'err';}})();", null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    private int lastRenderTab = -1;
    private Object lastRenderTopic;

    private String lastRenderKey = null;

    public void render() {
        accumulateStudyTime();
        if (!this.viewerOpen && !this.viewerPreviewCache.isEmpty()) {
            this.viewerPreviewCache.clear(); // prévias só vivem no visualizador
        }
        if ((this.socialWebOpen || this.readerOpen || this.viewerOpen) && this.root != null) {
            for (int i = this.root.getChildCount() - 1; i >= 0; i--) {
                if ("vc-eye".equals(this.root.getChildAt(i).getTag())) this.root.removeViewAt(i);
            }
        }
        // Transição só na troca de tela/contexto: atualizar a mesma tela
        // (selecionar, baixar, progresso) não anima nem apaga nada.
        // Avançar desliza de um lado, voltar do outro; sub-aba/menu/tema
        // usa um assentamento curto. Sem bloqueador de toque.
        String renderKey = this.tab + "|" + System.identityHashCode(this.currentTopic)
                + "|" + this.boardOpen + "|" + System.identityHashCode(this.currentBoard)
                + "|" + this.readerOpen + "|" + this.viewerOpen + "|" + this.trashOpen
                + "|" + this.socialWebOpen + "|" + this.colorsTopic
                + "|" + this.appFullscreen + "|" + this.boardFullscreen;
        boolean firstRender = this.lastRenderKey == null;
        int depth = navigationDepth();
        if (this.contentFrame != null && !firstRender && !renderKey.equals(this.lastRenderKey)) {
            int direction = 0;
            boolean soft = false;
            if (depth > this.lastNavDepth) {
                direction = 1;
            } else if (depth < this.lastNavDepth) {
                direction = -1;
            } else if (this.tab != this.lastRenderTab) {
                direction = Integer.compare(menuPosition(this.tab), menuPosition(this.lastRenderTab));
                if (direction == 0) direction = 1;
            } else if (this.colorsTopic != this.lastColorsTopic) {
                direction = Integer.compare(this.colorsTopic, this.lastColorsTopic);
                soft = true;
            } else {
                soft = true;
            }
            // site (WebView) e leitor de PDF só deslizam: alpha sobre eles
            // tremulava/engasgava; as demais telas deslizam + esmaecem
            if (!this.viewerOpen && !this.suppressNextTransition) {
                animateContentTransition(direction, this.socialWebOpen || this.readerOpen, soft);
            }
            this.suppressNextTransition = false;
        }
        this.lastNavDepth = depth;
        this.lastColorsTopic = this.colorsTopic;
        boolean sameScreen = renderKey.equals(this.lastRenderKey);
        this.lastRenderKey = renderKey;
        if (!sameScreen) {
            // trocar de tela/sub-aba abre no topo; a posição do Perfil fica
            // guardada à parte para voltar do site/lixeira onde estava
            if (this.lastWasProfileScreen && this.currentScrollView != null) {
                this.profileScrollY = this.currentScrollView.getScrollY();
            }
            this.pendingScrollY = -1;
            if (this.tab == TAB_PROFILE && !this.socialWebOpen && !this.trashOpen) {
                this.pendingScrollY = this.profileScrollY;
            }
        }
        // mesma tela: mantém onde o usuário estava (sem voltar ao início)
        if (sameScreen && this.currentScrollView != null && this.pendingScrollY < 0) {
            this.pendingScrollY = this.currentScrollView.getScrollY();
        }
        // Grades (Livros/Pastas/Imagens/pasta): memoriza onde o usuário
        // parou, por contexto (pasta/busca/ordenação). Abrir o leitor de
        // PDF ou o visualizador troca a tela, mas ao fechar a grade volta
        // para a mesma posição em vez de recomeçar do início. Na mesma
        // tela continua valendo o pending (restaura sem piscada).
        if (this.currentGridView != null && this.currentGridKey != null) {
            android.view.View firstChild = this.currentGridView.getChildAt(0);
            int gridPos = this.currentGridView.getFirstVisiblePosition();
            int gridTop = firstChild == null ? 0 : firstChild.getTop();
            rememberGridScroll(this.currentGridKey, gridPos, gridTop);
            if (sameScreen && !this.suppressGridRestore) {
                this.pendingGridPos = gridPos;
                this.pendingGridTop = gridTop;
            } else {
                this.pendingGridPos = -1;
            }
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
        if (this.readerOpen && this.readerBook != null) {
            if (this.readerBuilt) {
                return;
            }
            showBookReader();
            return;
        }
        if (this.viewerOpen && this.viewerImage != null) {
            showViewer();
            return;
        }
        if (this.trashOpen) {
            showTrashScreen();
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
            showPerspectiveTab();
        } else if (i == TAB_INSPIRATION) {
            showInspirationTab();
        } else if (i == TAB_HISTORY) {
            showHistoryTab();
        } else if (i == TAB_HELP) {
            showHelpTab();
        } else if (i == TAB_BACKUP) {
            showBackupTab();
        } else if (i == TAB_PROFILE) {
            showProfileTab();
        } else if (i == 5) {
            showColorsTab();
        } else {
            showFoldersTab();
        }
    }

    private int pendingScrollY = -1;

    /** Chave do contexto da grade atual: trocar de pasta de PDFs, de
     *  busca ou de ordenação é outro contexto e não herda a posição. */
    private String gridScrollKey() {
        String q = this.query == null ? "" : this.query.trim().toLowerCase(Locale.ROOT);
        if (this.currentTopic != null) {
            return "pasta:" + this.currentTopic.id + "|sort:" + this.imageSortMode;
        }
        if (this.tab == TAB_BOOKS) {
            String folder = this.store == null || this.store.booksFolderUri == null
                    ? "" : this.store.booksFolderUri;
            return "livros:" + folder + "|q:" + q + "|sort:" + this.bookSortMode;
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

    private void registerGrid(GridView gridView) {
        this.currentGridView = gridView;
        this.currentGridKey = gridScrollKey();
        int pos = this.pendingGridPos;
        int top = this.pendingGridTop;
        if (pos < 0) {
            // voltando de outra tela (leitor/visualizador/aba): restaura
            // a posição memorizada deste contexto, se houver
            int[] saved = this.gridScrollByKey.get(this.currentGridKey);
            if (saved != null) {
                pos = saved[0];
                top = saved[1];
            }
        } else {
            rememberGridScroll(this.currentGridKey, pos, top);
        }
        if (pos > 0 || (pos == 0 && top < 0)) {
            final int restorePos = pos;
            final int restoreTop = top;
            gridView.post(() -> {
                int count = gridView.getAdapter() == null ? 0 : gridView.getAdapter().getCount();
                if (count > 0) {
                    gridView.setSelectionFromTop(Math.min(restorePos, count - 1), restoreTop);
                }
            });
        }
        this.pendingGridPos = -1;
    }

    private void renderPreservingScroll() {
        ScrollView scrollView = this.currentScrollView;
        // guarda a posição e aplica ANTES da nova tela aparecer: sem piscada
        this.pendingScrollY = scrollView == null ? -1 : scrollView.getScrollY();
        render();
        if (this.currentScrollView == null) this.pendingScrollY = -1;
    }

    private void applyPendingScroll(ScrollView scrollView) {
        final int y = this.pendingScrollY;
        this.pendingScrollY = -1; // consome: não vaza para a próxima tela
        if (y <= 0) {
            return;
        }
        // aplica já e de novo após o layout, antes do primeiro desenho visível
        scrollView.scrollTo(0, y);
        scrollView.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                scrollView.getViewTreeObserver().removeOnPreDrawListener(this);
                scrollView.scrollTo(0, y);
                return true;
            }
        });
    }

    /** Página do cache (anterior/atual já renderizadas não são refeitas no avanço). */
    private Bitmap cachedReaderPage(PdfUtil.Session session, int page, int width) {
        String key = System.identityHashCode(session) + ":" + page + "x" + width;
        synchronized (this.readerPageCache) {
            Bitmap hit = this.readerPageCache.get(key);
            if (hit != null) return hit;
        }
        Bitmap bmp = session.renderPage(page, width, 3072, 3000000L);
        if (bmp != null) {
            synchronized (this.readerPageCache) {
                this.readerPageCache.put(key, bmp);
                // teto por bytes (CacheLimits.PDF_BYTES), não só por contagem de páginas
                long cacheBytes = 0;
                for (Bitmap b : this.readerPageCache.values()) cacheBytes += b.getByteCount();
                while (this.readerPageCache.size() > 6 || cacheBytes > CacheLimits.PDF_BYTES) {
                    java.util.Iterator<java.util.Map.Entry<String, Bitmap>> it = this.readerPageCache.entrySet().iterator();
                    if (!it.hasNext()) break;
                    cacheBytes -= it.next().getValue().getByteCount();
                    it.remove();
                }
            }
        }
        return bmp;
    }

    /** Rolagem contínua de verdade: ao passar da página atual, o composto avança
     *  uma página mantendo exatamente o mesmo ponto visual (sem corte nem volta). */
    private void checkReaderContinuousEdge() {
        if (this.readerMode == 0 || this.readerAdvancing || !this.readerOpen
                || this.readerSession == null
                || this.readerZoom == null || this.readerCurrSize <= 0
                || this.readerZoom.isPinching()) return;
        float scale = this.readerZoom.currentScale();
        if (scale <= 0f) return;
        int gap = 24;
        boolean vertical = this.readerMode == 1;
        float top = (vertical ? -this.readerZoom.translationY() : -this.readerZoom.translationX()) / scale;
        float viewSize = (vertical ? this.readerZoom.getHeight() : this.readerZoom.getWidth()) / scale;
        int currStart = this.readerPrevSize + (this.readerPrevSize > 0 ? gap : 0);
        int nextSize = this.readerNextSize > 0 ? this.readerNextSize : this.readerCurrSize;
        // A tela do POCO é mais alta que uma página: o limiar antigo (topo a 75%
        // da página atual) ficava além do fim da rolagem do composto de 3 páginas,
        // então o avanço nunca disparava e a rolagem morria no fim do composto.
        // Agora o avanço dispara num ponto alcançável (a) e o retorno bem antes
        // (b), com a+b>1 para não oscilar entre avançar e voltar.
        float a = (this.readerCurrSize + nextSize + gap - viewSize) / (float) this.readerCurrSize - 0.40f; // margem maior: render termina antes de bater no fim do composto (inércia não morre)
        a = Math.max(0.15f, Math.min(0.6f, a));
        float b = Math.min(1.15f - a, currStart / (float) this.readerCurrSize); // limiar de recuo sempre alcançável (>=0)
        if (this.readerPage + 1 < this.readerPageCount
                && top >= currStart + a * this.readerCurrSize) {
            float shift = (this.readerPrevSize + (this.readerPrevSize > 0 ? gap : 0)) * scale;
            advanceReaderContinuous(1, vertical ? 0f : shift, vertical ? shift : 0f);
        } else if (this.readerPage > 0 && this.readerPrevSize > 0
                && top <= currStart - b * this.readerCurrSize) {
            // voltando p/ a página 1 o composto novo começa nela: deslocamento zero
            float shift = this.readerPage - 1 == 0 ? 0f : -(this.readerPrevSize + gap) * scale;
            advanceReaderContinuous(-1, vertical ? 0f : shift, vertical ? shift : 0f);
        }
    }

    private void advanceReaderContinuous(int delta, float shiftX, float shiftY) {
        int target = this.readerPage + delta;
        if (target < 0 || (this.readerPageCount > 0 && target >= this.readerPageCount)) return;
        this.readerAdvancing = true;
        this.readerAdvanceFrom = this.readerPage;
        this.pendingReaderSeamless = true;
        this.pendingReaderShiftX = shiftX;
        this.pendingReaderShiftY = shiftY;
        this.readerPage = target;
        if (this.readerBook != null) {
            this.readerBook.lastPage = target;
            saveStoreAsyncCoalesced();
        }
        renderReaderPage(false);
    }

    private void renderReaderPage() { renderReaderPage(true); }

    private void renderReaderPage(boolean showLoading) {
        updateReaderChrome();
        final PdfUtil.Session session = this.readerSession;
        if (session == null) {
            return;
        }
        int i = this.readerPage;
        int i2 = this.readerRenderToken + 1;
        this.readerRenderToken = i2;
        if (showLoading) this.readerLoading.setVisibility(0);
        int wp = getResources().getDisplayMetrics().widthPixels;
        // contínuo: resolução um pouco menor = página nova entra sem travar a rolagem
        final int min = this.readerMode == 0
                ? Math.min(2048, Math.max(800, wp * 2))
                : Math.min(1280, Math.max(900, wp * 3 / 2));
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda238
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m123lambda$renderReaderPage$119$comvictorvictorcriaMainActivity(session, i, min, i2);
            }
        });
    }

    private LinearLayout reorderBanner(String str) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(16), dp(10), dp(16), dp(8));
        linearLayout.addView(text(str, 14.0f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = bigButton("Concluir", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(48));
        layoutParams.leftMargin = dp(8);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda149
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m124lambda$reorderBanner$6$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        return linearLayout;
    }

    private View.OnDragListener reorderDragListener(final GridView gridView, final BaseAdapter baseAdapter, final IntBinaryOperator intBinaryOperator) {
        return new View.OnDragListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda237
            @Override // android.view.View.OnDragListener
            public final boolean onDrag(View view, DragEvent dragEvent) {
                return MainActivity.this.m125lambda$reorderDragListener$8$comvictorvictorcriaMainActivity(gridView, intBinaryOperator, baseAdapter, view, dragEvent);
            }
        };
    }

    private static float[] rgbToHsl(int i) {
        float f;
        float f2 = 0.0f;
        float red = Color.red(i) / 255.0f;
        float green = Color.green(i) / 255.0f;
        float blue = Color.blue(i) / 255.0f;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float f3 = max + min;
        float f4 = f3 / 2.0f;
        float r8 = 0.0f;
        if (max != min) {
            float f5 = max - min;
            if (f4 > 0.5f) {
                f3 = (2.0f - max) - min;
            }
            f = f5 / f3;
            if (max == red) {
                f2 = ((green - blue) / f5) + (green < blue ? 6.0f : 0.0f);
            } else if (max == green) {
                f2 = ((blue - red) / f5) + 2.0f;
            } else {
                f2 = ((red - green) / f5) + 4.0f;
            }
            r8 = f2 * 60.0f;
        } else {
            f = 0.0f;
        }
        return new float[]{r8, f, f4};
    }

    /* JADX INFO: Access modifiers changed from: private */
    /** Tom da própria cor: mesmo matiz/saturação, só a luminosidade HSL
     *  muda um pouco. Nunca mistura preto nem branco na cor do tema. */
    private static int toneOf(int base, float lightnessDelta) {
        float[] hsl = rgbToHsl(base);
        float h = ((hsl[0] % 360.0f) + 360.0f) % 360.0f;
        float sat = hsl[1];
        float lig = Math.max(0.0f, Math.min(1.0f, hsl[2] + lightnessDelta));
        float c = (1.0f - Math.abs(2.0f * lig - 1.0f)) * sat;
        float x = c * (1.0f - Math.abs((h / 60.0f) % 2.0f - 1.0f));
        float m = lig - c / 2.0f;
        float r, g, b;
        if (h < 60.0f)       { r = c; g = x; b = 0.0f; }
        else if (h < 120.0f) { r = x; g = c; b = 0.0f; }
        else if (h < 180.0f) { r = 0.0f; g = c; b = x; }
        else if (h < 240.0f) { r = 0.0f; g = x; b = c; }
        else if (h < 300.0f) { r = x; g = 0.0f; b = c; }
        else                 { r = c; g = 0.0f; b = x; }
        return Color.argb(Color.alpha(base),
                Math.round((r + m) * 255.0f),
                Math.round((g + m) * 255.0f),
                Math.round((b + m) * 255.0f));
    }

    /** Gradiente monocromático do tom escuro da própria cor até o tom
     *  base, sem incidência de preto em nenhum ponto: escurecer é só
     *  reduzir o brilho (luminosidade HSL) da cor do tema, nunca
     *  misturar preto. Parte escura com pouca intensidade e transição
     *  suave/clara em vez de cor chapada. */
    private GradientDrawable monoGradient(int base, int cornerDp) {
        boolean light = luminance(base) > 0.55f;
        float down = light ? 0.040f : 0.045f; // quanto o tom escuro desce do base
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{
                        toneOf(base, -down), toneOf(base, -down * 0.75f),
                        toneOf(base, -down * 0.5f), toneOf(base, -down * 0.25f),
                        base});
        gd.setCornerRadius(dp(cornerDp));
        return gd;
    }

    /** Vidro fosco estilo iOS: mesmo gradiente de tons do tema,
     *  translúcido, para popups e gaveta deixarem o fundo desfocado
     *  aparecer atrás. */
    private GradientDrawable glassGradient(int base, int cornerDp, int alpha) {
        boolean light = luminance(base) > 0.55f;
        float down = light ? 0.040f : 0.045f;
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{
                        withAlpha(toneOf(base, -down), alpha),
                        withAlpha(toneOf(base, -down * 0.75f), alpha),
                        withAlpha(toneOf(base, -down * 0.5f), alpha),
                        withAlpha(toneOf(base, -down * 0.25f), alpha),
                        withAlpha(base, alpha)});
        gd.setCornerRadius(dp(cornerDp));
        return gd;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** Captura leve do conteúdo atrás (1/6 da resolução) já desfocada, para
     *  o efeito vidro fosco da gaveta sem custo contínuo de GPU/memória:
     *  ~180x400 px, reciclada ao fechar. */
    private Bitmap captureBlurredBackdrop() {
        try {
            View src = this.contentFrame != null ? this.contentFrame : this.root;
            if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) return null;
            int w = Math.max(24, src.getWidth() / 8);
            int h = Math.max(24, src.getHeight() / 8);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Ui.BG);
            canvas.scale((float) w / src.getWidth(), (float) h / src.getHeight());
            src.draw(canvas);
            boxBlur(bmp, 3);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Box blur simples sobre bitmap pequeno (2 passadas = desfoque suave). */
    private static void boxBlur(Bitmap bmp, int radius) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int xx = Math.max(0, Math.min(w - 1, x + k));
                    int c = px[y * w + xx];
                    a += Color.alpha(c); r += Color.red(c);
                    g += Color.green(c); b += Color.blue(c); n++;
                }
                tmp[y * w + x] = Color.argb(a / n, r / n, g / n, b / n);
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int yy = Math.max(0, Math.min(h - 1, y + k));
                    int c = tmp[yy * w + x];
                    a += Color.alpha(c); r += Color.red(c);
                    g += Color.green(c); b += Color.blue(c); n++;
                }
                px[y * w + x] = Color.argb(a / n, r / n, g / n, b / n);
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
    }

    private void recycleMenuBlur() {
        if (this.mainMenuBlurBitmap != null) {
            try { this.mainMenuBlurBitmap.recycle(); } catch (Exception ignored) { }
            this.mainMenuBlurBitmap = null;
        }
    }

    /** Foto do tema valendo na tela: ativa e carregou. Se o arquivo
     *  sumiu/corrompeu, volta o fundo opaco normal (sem véu sobre o
     *  fundo da janela deixando a tela cinza e o texto ilegível). */
    private boolean themePhotoOn() {
        return this.themePhotoActive && !this.themePhotoLoadFailed;
    }

    private GradientDrawable screenBg() {
        // com foto de tema, o fundo da tela vira um véu translúcido na
        // cor derivada da foto: a foto aparece atrás e o texto continua
        // legível (véu mais forte se a foto está nítida, mais leve se
        // está desfocada, porque o borrão já suaviza o contraste).
        // Alphas 180/150: com 168/118 o texto direto no fundo sumia
        // sobre trecho claro da foto (tema escuro) ou escuro (claro).
        if (themePhotoOn()) {
            return glassGradient(Ui.BG, 0, this.themePhotoBlur <= 0 ? 180 : 150);
        }
        return monoGradient(Ui.BG, 0);
    }

    public GradientDrawable roundedBg(int i, int i2) {
        // cantos contínuos generosos estilo iOS recente
        int radius = i2 <= 0 ? 0 : Math.min(30, i2 + (i2 >= 14 ? 6 : 3));
        // superfícies do tema ganham gradiente monocromático; amostras de
        // cor/prioridade (outras cores) continuam chapadas para não
        // distorcer o tom mostrado
        if (i == Ui.BG || i == Ui.SURFACE || i == Ui.SURFACE_ALT
                || i == Ui.SEARCH_BG || i == Ui.ACCENT || i == Ui.SELECT) {
            // superfícies translúcidas sobre a foto do tema (vidro iOS);
            // destaque continua opaco para o botão principal não sumir
            if (themePhotoOn() && i != Ui.ACCENT && i != Ui.SELECT) {
                return glassGradient(i, radius, 226);
            }
            return monoGradient(i, radius);
        }
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(radius));
        return gradientDrawable;
    }

    private void saveDenseColumns(String str, int i) {
        if (i <= 2) {
            this.store.socialDenseGrid.remove(str);
        } else {
            this.store.socialDenseGrid.put(str, Integer.valueOf(i));
        }
        this.store.save();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveStoreAsyncCoalesced() {
        if (this.restoringBackup) return;
        synchronized (this.store) {
            if (this.savePending) {
                return;
            }
            this.savePending = true;
            this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda299
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m126x12bb06b4();
                }
            });
        }
    }

    private LinearLayout savedPaletteRow(final Store.Palette palette) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 18));
        linearLayout.setPadding(dp(12), dp(10), dp(12), dp(12));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = dp(10);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView text = text(palette.name, 16.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button chip = chip("Excluir", false);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda288
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m128lambda$savedPaletteRow$186$comvictorvictorcriaMainActivity(palette, view);
            }
        });
        linearLayout2.addView(chip);
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(8), 0, dp(TAB_LESSONS));
        int shownSwatches = 0;
        for (String str : palette.colors) {
            if (shownSwatches >= 48) break;
            shownSwatches++;
            View view = new View(this);
            try {
                view.setBackgroundColor(Color.parseColor(str));
            } catch (Exception unused) {
                view.setBackgroundColor(Ui.SURFACE_ALT);
            }
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
            layoutParams2.rightMargin = dp(2);
            view.setLayoutParams(layoutParams2);
            linearLayout3.addView(view);
        }
        linearLayout.addView(linearLayout3);
        StringBuilder sb = new StringBuilder();
        int shownHex = 0;
        for (String str2 : palette.colors) {
            if (shownHex >= 12) break;
            shownHex++;
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(str2);
        }
        if (palette.colors.size() > shownHex) {
            sb.append("  +").append(palette.colors.size() - shownHex).append(" cores (toque para abrir na roda; a grade numerada fica em Paletas do usuário)");
        }
        linearLayout.addView(text(sb.toString(), 12.0f, Ui.TEXT_DIM, false));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda289
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                MainActivity.this.m129lambda$savedPaletteRow$187$comvictorvictorcriaMainActivity(palette, view2);
            }
        });
        return linearLayout;
    }

    private void scanBookFolder() {
        if (this.store.booksFolderUri == null || this.store.booksFolderUri.isEmpty()) {
            pickBookFolder();
            return;
        }
        if (!hasBookFolderPermission()) {
            this.bookFolderWarning = "Perdi o acesso à pasta escolhida. Toque em \"Trocar pasta\" e escolha a pasta de novo.";
            render();
            toast("Sem acesso à pasta. Escolha a pasta de novo, por favor.");
            return;
        }
        final Uri parse = Uri.parse(this.store.booksFolderUri);
        int i = this.bookScanGeneration + 1;
        this.bookScanGeneration = i;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(24), dp(24), dp(24), dp(24));
        linearLayout.addView(new ProgressBar(this));
        linearLayout.addView(text("  Procurando PDFs na pasta…", 16.0f, Ui.TEXT, false));
        final AlertDialog create = themedDialog().setView(linearLayout).setCancelable(false).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda84
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.m130lambda$scanBookFolder$100$comvictorvictorcriaMainActivity(dialogInterface, i2);
            }
        }).create();
        create.show();
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda85
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m133lambda$scanBookFolder$103$comvictorvictorcriaMainActivity(parse, i, create);
            }
        });
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r4v0 */
    /* JADX WARN: Type inference failed for: r4v1, types: [java.util.List<java.lang.String[]>] */
    /* JADX WARN: Type inference failed for: r4v11 */
    /* JADX WARN: Type inference failed for: r4v17 */
    /* JADX WARN: Type inference failed for: r4v2 */
    /* JADX WARN: Type inference failed for: r4v5 */
    /* JADX WARN: Type inference failed for: r4v8 */
    private List<String[]> scanImageTree(Uri uri) {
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
            while (!arrayDeque.isEmpty() && !this.importCancelled) {
                String str = (String) arrayDeque.pop();
                if (hashSet.add(str)) {
                    try {
                        cursor2 = getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(uri2, str), strArr, null, null, null);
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
                                    if (string != null) {
                                        if ("vnd.android.document/directory".equals(str2)) {
                                            arrayDeque.push(string);
                                        } else if (isImageDocument(string2, str2)) {
                                            Uri buildDocumentUriUsingTree = DocumentsContract.buildDocumentUriUsingTree(uri2, string);
                                            String[] strArr2 = new String[TAB_LESSONS];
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
    /* JADX WARN: Type inference failed for: r4v1, types: [java.util.List<com.victor.victorcria.MainActivity$ScannedBook>] */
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
    private java.util.List<ScannedBook> scanTree(android.net.Uri treeUri, int generation) {
        java.util.List<ScannedBook> result = new java.util.ArrayList<>();
        java.util.ArrayDeque<String[]> stack = new java.util.ArrayDeque<>();
        try {
            stack.push(new String[]{DocumentsContract.getTreeDocumentId(treeUri), ""});
        } catch (Exception e) {
            return result;
        }
        java.util.Set<String> visited = new java.util.HashSet<>();
        String[] cols = {"document_id", "_display_name", "mime_type", "_size", "last_modified"};
        while (!stack.isEmpty()) {
            if (generation != this.bookScanGeneration) return null;
            String[] cur = stack.pop();
            String docId = cur[0], path = cur[1];
            if (!visited.add(docId)) continue;
            android.database.Cursor cursor = null;
            try {
                cursor = getContentResolver().query(
                    DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId),
                    cols, null, null, null);
                if (cursor == null) continue;
                while (cursor.moveToNext()) {
                    String childId = cursor.getString(0);
                    String name = cursor.getString(1);
                    String mime = cursor.getString(2);
                    if (childId == null || name == null) continue;
                    if ("vnd.android.document/directory".equals(mime)) {
                        stack.push(new String[]{childId, path.isEmpty() ? name : path + "/" + name});
                    } else if ("application/pdf".equals(mime) || name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
                        ScannedBook b = new ScannedBook();
                        b.documentId = childId;
                        b.id = childId;
                        b.title = name.replaceAll("(?i)\\.pdf$", "");
                        b.uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString();
                        b.folderPath = path;
                        try { b.size = cursor.isNull(3) ? 0 : cursor.getLong(3); } catch (Exception ignored) { }
                        try { b.modified = cursor.isNull(4) ? 0 : cursor.getLong(4); } catch (Exception ignored) { }
                        result.add(b);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        result.sort((a, b) -> a.title.compareToIgnoreCase(b.title));
        return result;
    }

    private void scheduleBreakAlarms() {
        if (this.store == null || this.appForeground) {
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (this.store.breakPauseEndsAt > currentTimeMillis) {
            BreakReminderReceiver.schedule(this, this.store.breakPauseEndsAt, BreakReminderReceiver.KIND_PAUSE_DONE, this.store.breakBoardName, "");
        }
        if (!this.store.breakRemindersEnabled || this.store.nextBreakReminderAt <= currentTimeMillis) {
            return;
        }
        BreakReminderReceiver.schedule(this, this.store.nextBreakReminderAt, BreakReminderReceiver.KIND_REMINDER, this.store.breakBoardName, StudyUtil.suggestion(this.store.breakSuggestionIndex));
    }

    private void scheduleDenseVerify(final int i, final String str) {
        int i2 = this.denseVerifyGeneration + 1;
        this.denseVerifyGeneration = i2;
        final WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView == null) {
            return;
        }
        activeSocialWebView.postDelayed(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda245
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m135x938a36fe(i2, i, activeSocialWebView, str);
            }
        }, 1100L);
    }

    private int screenHeightDp() {
        return Math.round(getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density);
    }

    private LinearLayout screenLayout() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(screenBg());
        return linearLayout;
    }

    private int screenWidthDp() {
        return Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
    }

    private void searchLessons(String str) {
        final String trim = str == null ? "" : str.trim();
        if (trim.isEmpty()) {
            toast("Digite o assunto da aula. Ex.: fundamentos do desenho");
            return;
        }
        this.lessonQuery = trim;
        this.showFavoriteLessons = false;
        if (!isOnline()) {
            this.lessonSearching = false;
            this.lessonStatus = "⚠ Sem internet agora. A busca de aulas precisa de internet — o resto do app (pastas, prancheta, livros, cores) continua funcionando offline, e suas aulas favoritas ficam listadas no botão ★ Favoritas.";
            this.tab = TAB_LESSONS;
            this.currentTopic = null;
            render();
            return;
        }
        this.lessonSearching = true;
        this.lessonStatus = "Pesquisando aulas de \"" + trim + "\" no YouTube…";
        this.tab = TAB_LESSONS;
        this.currentTopic = null;
        render();
        int i = this.lessonSearchGeneration + 1;
        this.lessonSearchGeneration = i;
        boolean z = this.prioritizePt;
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda246
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m138lambda$searchLessons$206$comvictorvictorcriaMainActivity(trim, z, i);
            }
        });
    }

    private LinearLayout searchRow(String str, final Runnable runnable, final Consumer<String> consumer) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(16), dp(14), dp(16), dp(8));
        EditText editText = new EditText(this);
        editText.setHint(str);
        editText.setCompoundDrawables(AppIcons.forGlyph(AppIcons.SEARCH, dp(22)), null, null, null);
        editText.setCompoundDrawablePadding(dp(10));
        editText.setHintTextColor(Ui.TEXT_DIM);
        editText.setTextColor(Ui.TEXT);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(roundedBg(Ui.SEARCH_BG, 26));
        editText.setPadding(dp(18), dp(12), dp(18), dp(12));
        if (!this.query.isEmpty()) {
            editText.setText(this.query);
        }
        editText.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.5
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.query = editable.toString();
                consumer.accept(MainActivity.this.query);
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, dp(52), 1.0f));
        Button button = new Button(this);
        applyAppIcon(button, "+", 26);
        button.setTextSize(28.0f);
        button.setTextColor(Ui.ACCENT_TEXT);
        button.setBackground(roundedBg(Ui.ACCENT, 26));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams.leftMargin = dp(10);
        button.setLayoutParams(layoutParams);
        button.setPadding(0, 0, 0, 0);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda195
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        linearLayout.addView(button);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: sendSelectionToBoard, reason: merged with bridge method [inline-methods] */
    public void m45x9c82491f(Store.Topic topic, Store.Board board) {
        ArrayList arrayList = new ArrayList();
        for (Store.ImageItem imageItem : topic.images) {
            if (this.selectedIds.contains(imageItem.id)) {
                arrayList.add(imageItem);
            }
        }
        addImagesToBoardAndOpen(arrayList, board, false);
    }

    private void setDenseColumns(int i, boolean z) {
        if (i > 2 && this.scrollCollectActive) {
            toast("Espere a leitura terminar (ou toque no 🚫) para mudar a grade.");
            return;
        }
        String denseDomainKey = denseDomainKey(currentSocialUrl());
        saveDenseColumns(denseDomainKey, i);
        refreshDenseButton();
        showDenseIndicator(i);
        if (i <= 2) {
            this.denseVerifyGeneration++;
            removeDenseGridCss();
        } else if (!this.denseCssFailedDomains.contains(denseDomainKey)) {
            applyDenseGridCss(i);
            scheduleDenseVerify(i, denseDomainKey);
        } else if (z) {
            openDenseNativeGrid(i);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setMiniPlayerCollapsed(boolean z) {
        this.store.miniPlayerCollapsed = z;
        this.store.save();
        applyMiniPlayerCollapsed();
        positionMiniPlayer();
    }

    private void shakeMascotCard(int i, final Runnable runnable) {
        FrameLayout frameLayout;
        if (animationsReduced() || (frameLayout = this.mascotView) == null || frameLayout.getVisibility() != 0) {
            runnable.run();
            return;
        }
        float dp = dp((i * 5) + 5);
        float f = -dp;
        ObjectAnimator ofFloat = ObjectAnimator.ofFloat(this.mascotView, "translationX", 0.0f, f, dp, f * 0.7f, dp * 0.7f, f * 0.35f, 0.0f);
        ofFloat.setDuration((i * 90) + 340);
        ofFloat.addListener(new AnimatorListenerAdapter() { // from class: com.victor.victorcria.MainActivity.16
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                runnable.run();
            }
        });
        ofFloat.start();
    }

    private static List<Uri> sharedImageUris(Intent intent) {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        try {
            Parcelable parcelableExtra = intent.getParcelableExtra("android.intent.extra.STREAM");
            if (parcelableExtra instanceof Uri) {
                linkedHashSet.add((Uri) parcelableExtra);
            }
        } catch (Exception unused) {
        }
        try {
            ArrayList parcelableArrayListExtra = intent.getParcelableArrayListExtra("android.intent.extra.STREAM");
            if (parcelableArrayListExtra != null) {
                Iterator it = parcelableArrayListExtra.iterator();
                while (it.hasNext()) {
                    Uri uri = (Uri) it.next();
                    if (uri != null) {
                        linkedHashSet.add(uri);
                    }
                }
            }
        } catch (Exception unused2) {
        }
        ClipData clipData = intent.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                Uri uri2 = clipData.getItemAt(i).getUri();
                if (uri2 != null) {
                    linkedHashSet.add(uri2);
                }
            }
        }
        if (linkedHashSet.isEmpty() && intent.getData() != null && intent.getType() != null && intent.getType().startsWith("image/")) {
            linkedHashSet.add(intent.getData());
        }
        return new ArrayList(linkedHashSet);
    }

    private static String sharedText(Intent intent) {
        String stringExtra = intent.getStringExtra("android.intent.extra.TEXT");
        if (stringExtra == null || stringExtra.trim().isEmpty()) {
            stringExtra = intent.getStringExtra("android.intent.extra.HTML_TEXT");
        }
        if ((stringExtra != null && !stringExtra.trim().isEmpty()) || intent.getClipData() == null) {
            return stringExtra;
        }
        ClipData clipData = intent.getClipData();
        for (int i = 0; i < clipData.getItemCount(); i++) {
            CharSequence text = clipData.getItemAt(i).getText();
            if (text != null && text.length() > 0) {
                return text.toString();
            }
        }
        return stringExtra;
    }

    private boolean shouldReloadAfterPopup() {
        String str = this.socialPopupUrl;
        if (str == null) {
            str = "";
        }
        String lowerCase = domainOf(str).toLowerCase(Locale.ROOT);
        if (lowerCase.isEmpty()) {
            return false;
        }
        if (lowerCase.contains("accounts.google.") || lowerCase.contains("facebook.") || lowerCase.contains("appleid.apple.") || lowerCase.contains("login.") || lowerCase.contains("auth.") || lowerCase.contains("oauth")) {
            return true;
        }
        // Janela do mesmo site (abrir imagem, por exemplo) NÃO recarrega
        // a página principal: era isso que fazia a rolagem voltar ao topo
        // e a lista infinita recomeçar ao fechar a imagem.
        return false;
    }

    private void showAppHelp() {
        themedDialog().setTitle("Como usar · offline").setMessage("Funciona 100% OFFLINE: Imagens, Pastas, Prancheta, Livros, Cores e Perfil. Suas imagens, notas, paletas, livros e perfil ficam salvos no celular.\n\nPrecisa de internet só para:\n• Aulas — pesquisar vídeos no YouTube (as aulas favoritas ficam listadas offline, mas assistir é no YouTube);\n• Trazer do Pinterest — baixar as imagens. Depois de baixadas, elas são imagens normais do app: offline, selecionáveis na pasta e enviáveis para a Prancheta;\n• Redes sociais (no Perfil) — abrir seu Pinterest/Instagram dentro do app, como um extensor, e baixar as imagens da tela para uma pasta do app (não para a galeria). Você pode logar aqui dentro, na página oficial da rede: a sessão fica salva pelos cookies, como num navegador, e cada rede reabre onde você estava — o app não guarda sua senha. Se o login com Google for bloqueado pelo próprio Google neste navegador embutido, entre com email e senha da rede aqui dentro.\n\nDownloads e importações não têm limite de quantidade: selecione uma, várias ou todas — a fila inteira baixa em paralelo, com progresso e sem duplicar. Na grade de seleção são 6 colunas em retrato e 8/10 em paisagem para caber mais por tela (botão \"Grade\" alterna para uma grade maior).\n\nMini player de música (no Perfil): com uma música tocando em outro app, um player discreto aparece aqui dentro para pausar e pular de faixa sem sair do VICTOR CRIA. Arraste pela capa/título para mover (ele lembra o lugar, inclusive ao girar a tela), ▾ recolhe numa pílula ♪ e ✕ fecha até a próxima faixa. Para ver título e capa, conceda o acesso que o Android pede em Perfil → Mini player — o app não lê suas notificações.\n\nO layout se adapta à orientação: girar o aparelho aproveita a tela larga (grades com mais colunas, Perfil e Cores em duas colunas) sem perder pasta, prancheta, página do livro nem login da rede social.\n\nMascote de pausas: ao abrir uma prancheta, a XEREKA anime pergunta em quanto tempo deve aparecer para lembrar da pausa (água, olhos, andar, alongar). Dá para adiar 5/10/20 min, aceitar a pausa de 5 min ou desativar em Perfil → Mascote de pausas; em segundo plano ela avisa por notificação, se você permitir. O tempo com a prancheta aberta vira o gráfico em Perfil → Tempo de estudo (hoje/7 dias/total), sem contar a pausa.\n\nLixeira de 30 dias (no Perfil): com ela ativada, excluir imagem, pasta, prancheta ou livro manda para a lixeira por 30 dias, com opção de excluir definitivamente na hora; dá para restaurar ou esvaziar em Perfil → Lixeira. Desativada, excluir apaga de vez na hora (o que já estava na lixeira continua lá até restaurar ou vencer o prazo).\n\nCompartilhar de outro app: envie uma imagem ou link para o VICTOR CRIA e ele pergunta em qual pasta guardar (dá para criar a pasta na hora).\n\nA aba Prancheta sempre pergunta qual prancheta abrir; dentro dela, \"‹ Pranchetas\" volta para a lista.\n\nAdicionar imagens abre a galeria padrão do seu aparelho. Se o seu Android mostrar o seletor de fotos do sistema, é o padrão dele; o botão \"Arquivos\" na pasta é a alternativa para selecionar várias de uma vez.\n\nVídeo gringo com áudio em português: abra o vídeo e toque na engrenagem ⚙ do YouTube → Faixa de áudio → Português, quando o vídeo tem a dublagem automática do YouTube. Nem todo vídeo tem; nesse caso, ative as legendas em português. O app já abre pedindo legenda em pt.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
    }

    private void showBoardChooser(LinearLayout linearLayout) {
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(dp(16), dp(8), dp(16), dp(32));
        scrollView.addView(linearLayout2);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout2.addView(text("Qual prancheta você quer abrir?", 22.0f, Ui.TEXT, true));
        TextView text = text(this.store.boards.isEmpty() ? "Você pode criar várias pranchetas, uma para cada estudo, e montar sua árvore de ideias em cada uma." : "Toque numa prancheta para abrir. Você pode ter várias, uma para cada estudo.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_PROFILE), 0, dp(TAB_LESSONS));
        linearLayout2.addView(text);
        Button bigButton = bigButton("+  Nova prancheta", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams.topMargin = dp(8);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda90
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m140lambda$showBoardChooser$160$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(bigButton);
        if (this.store.boards.isEmpty()) {
            linearLayout2.addView(emptyMessage("Nenhuma prancheta ainda.\n\nCrie a primeira, depois abra uma pasta, toque em \"Selecionar\", escolha as imagens e envie para ela."));
            return;
        }
        Map<String, Store.ImageItem> imageIndex = this.store.imageIndex();
        if (isWide()) {
            for (int i = 0; i < this.store.boards.size(); i += 2) {
                LinearLayout linearLayout3 = new LinearLayout(this);
                linearLayout3.setOrientation(0);
                linearLayout3.addView(boardChooserRow(this.store.boards.get(i), imageIndex, null), new LinearLayout.LayoutParams(0, -2, 1.0f));
                int i2 = i + 1;
                if (i2 < this.store.boards.size()) {
                    LinearLayout boardChooserRow = boardChooserRow(this.store.boards.get(i2), imageIndex, null);
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams2.leftMargin = dp(12);
                    linearLayout3.addView(boardChooserRow, layoutParams2);
                } else {
                    linearLayout3.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
                }
                linearLayout2.addView(linearLayout3);
            }
        } else {
            Iterator<Store.Board> it = this.store.boards.iterator();
            while (it.hasNext()) {
                linearLayout2.addView(boardChooserRow(it.next(), imageIndex, null));
            }
        }
        TextView text2 = text("Segure numa prancheta (ou toque em ⋮) para renomear ou excluir.", 12.0f, Ui.TEXT_DIM, false);
        text2.setGravity(17);
        text2.setPadding(0, dp(14), 0, 0);
        linearLayout2.addView(text2);
    }

    private void showBoardHelp() {
        themedDialog().setTitle("Como usar a prancheta").setMessage("• Um dedo arrastando uma imagem: move só ela de lugar.\n• Pinça (aproximar/afastar os dedos): só zoom, suave.\n• Dois dedos arrastando juntos: passeia pela tela sem tirar as imagens do lugar.\n• Toque numa imagem para selecionar; arraste a alça ⤡ no canto para aumentar/diminuir só ela.\n• Botão +: adicionar imagens das pastas do app, do celular, do Pinterest ou dos sites salvos no Perfil.\n• Toque duplo numa imagem (ou botão ✎ Notas): abre as notas dela numa janela popup móvel com ✕.\n• Botão Conectar: toque numa imagem e depois em outra para criar a linha da árvore de ideias. Repetir o par remove a linha.\n• Botão Tirar: remove a imagem selecionada da prancheta (ela continua na pasta).\n• Botão ⌖: volta o zoom/posição ao normal.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
    }

    /** Importar imagens das pastas do app para a prancheta: pergunta a pasta, depois as imagens. */
    private void askFolderToImportToBoard(Store.Board board) {
        if (this.store.topics.isEmpty()) { toast("Você ainda não tem pastas de imagens."); return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.setBackground(popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(text("De qual pasta você quer importar?", 15.0f, Ui.TEXT, true));
        for (Store.Topic topic : this.store.topics) {
            Button b = bigButton("🗂️ " + topic.name + " (" + topic.images.size() + " imagens)", false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.topMargin = dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                askImagesToImportToBoard(board, topic);
            });
            box.addView(b);
        }
        holder[0] = themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).show();
        stylePopup(holder[0]);
    }

    private void askImagesToImportToBoard(Store.Board board, Store.Topic topic) {
        askImagesListToImportToBoard(board, topic, topic.images,
            "Toque nas imagens de \"" + topic.name + "\" para selecionar:");
    }

    private void askImagesListToImportToBoard(Store.Board board, Store.Topic topic,
            java.util.List<Store.ImageItem> images, String title) {
        if (images.isEmpty()) { toast("Nenhuma imagem nova para escolher."); return; }
        java.util.Set<String> selected = new java.util.HashSet<>();
        ScrollView scroll = new ElasticScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.setBackground(popupBg());
        box.addView(text(title, 15.0f, Ui.TEXT, true));
        LinearLayout row = null;
        for (int i = 0; i < images.size(); i++) {
            if (i % 3 == 0) { row = new LinearLayout(this); row.setOrientation(0); box.addView(row); }
            Store.ImageItem img = images.get(i);
            // thumb assíncrona com cache (antes: decode da pasta inteira na
            // thread de UI, retendo todos os bitmaps no diálogo)
            FrameLayout cell = new FrameLayout(this);
            ImageView cellImg = new ImageView(this);
            cellImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cellImg.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
            cell.addView(cellImg, new FrameLayout.LayoutParams(-1, -1));
            loadThumbInto(cellImg, img);
            TextView cellCheck = text("", 28.0f, Ui.ACCENT, true);
            cellCheck.setGravity(17);
            cell.addView(cellCheck, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(110), 1.0f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            cell.setLayoutParams(lp);
            cell.setOnClickListener(v -> {
                if (selected.contains(img.id)) { selected.remove(img.id); cellCheck.setText(""); }
                else { selected.add(img.id); cellCheck.setText("✓"); }
            });
            row.addView(cell);
        }
        scroll.addView(box);
        AlertDialog dialog = themedDialog().setView(scroll)
            .setPositiveButton("Importar selecionadas", (d, w) -> {
                int added = 0;
                for (Store.ImageItem img : images) {
                    if (!selected.contains(img.id)) continue;
                    float[] pos = freeBoardPosition(board, 240.0f, 240.0f);
                    board.items.add(new Store.BoardItem(java.util.UUID.randomUUID().toString(), img.id, pos[0], pos[1], 240.0f, 240.0f));
                    added++;
                }
                if (added > 0) {
                    this.store.save();
                    toast(added + " imagem(ns) importada(s) para a prancheta!");
                } else {
                    toast("Nenhuma imagem selecionada.");
                }
                render();
            })
            .setNegativeButton("✕ Cancelar", null).show();
        stylePopup(dialog);
    }


    /** Fundo de popup na cor do tema, suave e arredondado. */
    private android.graphics.drawable.GradientDrawable popupBg() {
        // vidro fosco: translúcido para o desfoque de fundo aparecer
        return glassGradient(Ui.SURFACE, 30, 224);
    }

    private void prepareDialogWindow(AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                // fundo vidro já antes do primeiro frame (sem flash)
                dialog.getWindow().setBackgroundDrawable(popupBg());
                // entrada e saída animadas pela janela: vale para botão,
                // toque fora e voltar, sem cada tela precisar lembrar
                dialog.getWindow().setWindowAnimations(R.style.VcDialogWindowAnimation);
                // desfoque leve do conteúdo atrás do popup (vidro fosco iOS);
                // feito pelo sistema, sem custo de cache do app
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    dialog.getWindow().addFlags(
                            android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                    // blurBehindRadius via reflexão: o android.jar do build
                    // manual não expõe o campo, mas ele existe no aparelho
                    try {
                        android.view.WindowManager.LayoutParams attrs =
                                dialog.getWindow().getAttributes();
                        attrs.getClass().getField("blurBehindRadius")
                                .setInt(attrs, dp(28));
                        dialog.getWindow().setAttributes(attrs);
                    } catch (Exception ignored2) { }
                    dialog.getWindow().setDimAmount(0.28f);
                }
            }
        } catch (Exception ignored) { }
    }

    /** Builder de diálogo já com o visual do app (arredondado, cor do tema). */
    private AlertDialog.Builder themedDialog() {
        return new AlertDialog.Builder(this, luminance(Ui.BG) > 0.55f
                    ? android.R.style.Theme_Material_Light_Dialog_Alert
                    : android.R.style.Theme_Material_Dialog_Alert) {
            @Override
            public AlertDialog.Builder setTitle(CharSequence title) {
                return super.setTitle(title == null ? null : AppIcons.clean(title.toString()));
            }

            @Override
            public AlertDialog.Builder setItems(CharSequence[] items,
                    DialogInterface.OnClickListener listener) {
                CharSequence[] clean = new CharSequence[items.length];
                for (int i = 0; i < items.length; i++) {
                    clean[i] = items[i] == null ? null : AppIcons.clean(items[i].toString());
                }
                return super.setItems(clean, listener);
            }

            @Override
            public AlertDialog.Builder setPositiveButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setPositiveButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNegativeButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setNegativeButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNeutralButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setNeutralButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog show() {
                AlertDialog d = super.create();
                prepareDialogWindow(d);
                d.show();
                stylePopup(d);
                return d;
            }

            @Override
            public AlertDialog create() {
                AlertDialog d = super.create();
                prepareDialogWindow(d);
                d.setOnShowListener(dlg -> stylePopup(d));
                return d;
            }
        };
    }

    private void stylePopup(AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(popupBg());
            }
        } catch (Exception ignored) { }
    }

    /** Botão + da prancheta: de onde adicionar imagens. */
    private void askAddImageSource(Store.Board board) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.setBackground(popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(text("Adicionar imagens de onde?", 16.0f, Ui.TEXT, true));
        String[][] options = {
            {"🗂️ Das pastas do app", "folders"},
            {"📱 Do celular (galeria/arquivos)", "phone"},
            {"📌 Do Pinterest", "pinterest"},
            {"🌐 Dos sites salvos no meu perfil", "sites"},
            {"➕ Nova prancheta", "newboard"}
        };
        for (String[] opt : options) {
            Button b = bigButton(opt[0], false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(54));
            lp.topMargin = dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                switch (opt[1]) {
                    case "folders": askFolderToImportToBoard(board); break;
                    case "phone": pickImagesForBoard(board); break;
                    case "pinterest": askPinterestForBoard(board); break;
                    case "sites": askSavedSiteForBoard(board); break;
                    default: m144lambda$showBoardTab$168$comvictorvictorcriaMainActivity(null); break;
                }
            });
            box.addView(b);
        }
        holder[0] = themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).show();
        stylePopup(holder[0]);
    }

    private Store.Board pendingBoardImport;
    private Store.Board pendingPinterestBoard;
    private java.util.Set<String> pendingPinterestBeforeIds;

    private void pickImagesForBoard(Store.Board board) {
        this.pendingBoardImport = board;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, "Imagens do celular"), REQ_BOARD_PHONE);
    }

    private void askPinterestForBoard(Store.Board board) {
        EditText input = profileInput("Cole o link do perfil/álbum do Pinterest", this.store.pinterestUrl);
        AlertDialog dialog = themedDialog()
            .setTitle("📌 Pinterest")
            .setMessage("Cole o link e as imagens serão baixadas para uma pasta e adicionadas a esta prancheta.")
            .setView(input)
            .setPositiveButton("Baixar", (d, w) -> {
                String url = input.getText().toString().trim();
                if (url.isEmpty()) { toast("Cole o link do Pinterest."); return; }
                toast("Baixando do Pinterest... ao terminar, você escolhe quais vão pra prancheta.");
                downloadPinterestToBoard(board, url);
            })
            .setNegativeButton("✕ Cancelar", null).show();
        stylePopup(dialog);
    }

    private void downloadPinterestToBoard(Store.Board board, String url) {
        // reaproveita o fluxo existente: baixa para pasta "Pinterest"
        Store.Topic topic = null;
        for (Store.Topic t : this.store.topics) {
            if ("Pinterest".equalsIgnoreCase(t.name)) { topic = t; break; }
        }
        if (topic == null) {
            topic = new Store.Topic(java.util.UUID.randomUUID().toString(), "Pinterest");
            this.store.topics.add(topic);
            this.store.save();
        }
        final Store.Topic target = topic;
        this.pendingPinterestBoard = board;
        this.pendingPinterestBeforeIds = new java.util.HashSet<>();
        for (Store.ImageItem img : target.images) this.pendingPinterestBeforeIds.add(img.id);
        toast("Baixando para a pasta Pinterest...");
        this.ioPool.execute(() -> {
            try {
                NetUtil.PinterestPage page = NetUtil.fetchPinterest(url);
                runOnUiThread(() -> m255xbdaf8d25(target, page));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    this.pendingPinterestBoard = null;
                    this.pendingPinterestBeforeIds = null;
                    toast("Não consegui baixar do Pinterest: " + e.getMessage());
                });
            }
        });
    }

    private void askSavedSiteForBoard(Store.Board board) {
        if (this.store.socialLinks.isEmpty()) {
            toast("Nenhum site salvo no perfil ainda. Salve em Perfil → redes sociais.");
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.setBackground(popupBg());
        final AlertDialog[] holder = new AlertDialog[1];
        box.addView(text("Qual site salvo você quer abrir?", 15.0f, Ui.TEXT, true));
        box.addView(text("Ao abrir, baixe as imagens da tela para uma pasta e depois importe com 📥 Pastas.", 13.0f, Ui.TEXT_DIM, false));
        for (Store.SocialLink link : this.store.socialLinks) {
            Button b = bigButton("🌐 " + link.name, false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.topMargin = dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                openSocialLink(link);
            });
            box.addView(b);
        }
        holder[0] = themedDialog().setView(box)
            .setNegativeButton("✕ Cancelar", null).show();
        stylePopup(holder[0]);
    }

    private void importPhoneImagesToBoard(Store.Board board, java.util.List<android.net.Uri> uris) {
        if (uris.isEmpty()) return;
        // garante pasta "Do celular" para as imagens importadas
        Store.Topic topic = null;
        for (Store.Topic t : this.store.topics) {
            if ("Do celular".equalsIgnoreCase(t.name)) { topic = t; break; }
        }
        if (topic == null) {
            topic = new Store.Topic(java.util.UUID.randomUUID().toString(), "Do celular");
            this.store.topics.add(topic);
        }
        final Store.Topic target = topic;
        this.ioPool.execute(() -> {
            int added = 0;
            for (android.net.Uri uri : uris) {
                try {
                    String id = java.util.UUID.randomUUID().toString();
                    Store.ImageItem item = new Store.ImageItem(id, id + ".img", System.currentTimeMillis());
                    item.sourceOrigin = "local:" + uri.toString();
                    java.io.File dest = this.store.imageFile(item);
                    dest.getParentFile().mkdirs();
                    try (java.io.InputStream in = getContentResolver().openInputStream(uri);
                         java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    synchronized (this.store) {
                        target.images.add(item);
                        float[] pos = freeBoardPosition(board, 240.0f, 240.0f);
                        board.items.add(new Store.BoardItem(java.util.UUID.randomUUID().toString(), id, pos[0], pos[1], 240.0f, 240.0f));
                    }
                    added++;
                } catch (Exception ignored) { }
            }
            synchronized (this.store) { this.store.save(); }
            final int total = added;
            runOnUiThread(() -> {
                toast(total + " imagem(ns) do celular adicionada(s) à prancheta!");
                render();
            });
        });
    }

    private void showBoardTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        if (!this.boardFullscreen) screenLayout.addView(tabsHeader());
        if (!this.boardOpen || this.currentBoard == null || !this.store.boards.contains(this.currentBoard)) {
            this.boardOpen = false;
            showBoardChooser(screenLayout);
            this.contentFrame.addView(screenLayout);
            return;
        }
        final Store.Board board = this.currentBoard;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(16), dp(12), dp(16), dp(8));
        Button bigButton = bigButton("‹ Pranchetas", false);
        bigButton.setTextSize(14.0f);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda199
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m141lambda$showBoardTab$165$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton, new LinearLayout.LayoutParams(-2, dp(52)));
        Button bigButton2 = bigButton(board.name + "  ▾", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
        layoutParams.leftMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda200
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m142lambda$showBoardTab$166$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton2);
        Button bigButton3 = bigButton("+", true);
        bigButton3.setTextSize(24.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams2.leftMargin = dp(8);
        bigButton3.setLayoutParams(layoutParams2);
        bigButton3.setOnClickListener(v -> askAddImageSource(board));
        linearLayout.addView(bigButton3);
        Button bigButton4 = bigButton("⋮", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams3.leftMargin = dp(8);
        bigButton4.setLayoutParams(layoutParams3);
        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda202
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m145lambda$showBoardTab$169$comvictorvictorcriaMainActivity(board, view);
            }
        });
        linearLayout.addView(bigButton4);
        Button fsButton = bigButton(this.boardFullscreen ? "⛶ Sair da tela cheia" : "⛶ Tela cheia", false);
        fsButton.setTextSize(14.0f);
        LinearLayout.LayoutParams fsParams = new LinearLayout.LayoutParams(-2, dp(52));
        fsParams.leftMargin = dp(8);
        fsButton.setLayoutParams(fsParams);
        fsButton.setOnClickListener(v -> { this.boardFullscreen = !this.boardFullscreen; render(); });
        linearLayout.addView(fsButton);
        if (!this.boardFullscreen && this.openMenus.contains("prancheta")) screenLayout.addView(linearLayout);
        FrameLayout frameLayout = new FrameLayout(this);
        // reutiliza a mesma BoardView entre renders: sem vazar pool de
        // threads a cada render e sem perder o cache de thumbs
        if (this.boardView == null) this.boardView = new BoardView(this);
        if (this.boardView.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.boardView.getParent()).removeView(this.boardView);
        }
        BoardView boardView = this.boardView;
        boardView.setBoard(this.store, board, new AnonymousClass10());
        frameLayout.addView(this.boardView, new FrameLayout.LayoutParams(-1, -1));
        String str = this.boardSelectedItemId;
        if (str != null || this.boardConnectModeSaved) {
            this.boardView.restoreSelection(str, this.boardConnectModeSaved);
            this.boardSelectedItemId = null;
            this.boardConnectModeSaved = false;
        }
        if (board.items.isEmpty()) {
            TextView emptyMessage = emptyMessage("Prancheta vazia.\n\nAbra uma pasta, toque em \"Selecionar\", escolha as imagens e envie para esta prancheta.");
            emptyMessage.setClickable(false);
            FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -2);
            layoutParams4.gravity = 17;
            frameLayout.addView(emptyMessage, layoutParams4);
        }
        if (this.boardFullscreen) {
            Button exitFs = bigButton("⛶", true);
            exitFs.setTextSize(18.0f);
            FrameLayout.LayoutParams exitParams = new FrameLayout.LayoutParams(dp(52), dp(52));
            exitParams.gravity = 53;
            exitParams.setMargins(0, dp(12), dp(12), 0);
            exitFs.setLayoutParams(exitParams);
            exitFs.setOnClickListener(v -> { this.boardFullscreen = false; render(); });
            frameLayout.addView(exitFs);
        }
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView text = text("Um dedo move a imagem · dois dedos passeiam pela tela · pinça = zoom · alça ⤡ redimensiona · toque duplo = notas", 12.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        text.setPadding(dp(16), dp(TAB_PROFILE), dp(16), 0);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(dp(16), dp(8), dp(16), dp(16));
        Button bigButton5 = bigButton("✎ Notas", false);
        this.boardNotesButton = bigButton5;
        bigButton5.setTextSize(14.0f);
        this.boardNotesButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda203
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m147lambda$showBoardTab$171$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(this.boardNotesButton, new LinearLayout.LayoutParams(0, dp(52), 1.0f));
        Button bigButton6 = bigButton("🔗 Conectar", false);
        this.boardConnectButton = bigButton6;
        bigButton6.setTextSize(14.0f);
        this.boardConnectButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda204
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m148lambda$showBoardTab$172$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(52), 1.2f);
        layoutParams5.leftMargin = dp(8);
        this.boardConnectButton.setLayoutParams(layoutParams5);
        linearLayout2.addView(this.boardConnectButton);
        Button importFromFolders = bigButton("📥 Pastas", false);
        importFromFolders.setTextSize(14.0f);
        importFromFolders.setOnClickListener(v -> askFolderToImportToBoard(board));
        LinearLayout.LayoutParams importLp = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
        importLp.leftMargin = dp(8);
        importFromFolders.setLayoutParams(importLp);
        linearLayout2.addView(importFromFolders);
        Button bigButton7 = bigButton("Tirar", false);
        this.boardRemoveButton = bigButton7;
        bigButton7.setTextSize(14.0f);
        this.boardRemoveButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda205
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m149lambda$showBoardTab$173$comvictorvictorcriaMainActivity(board, view);
            }
        });
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, dp(52), 0.8f);
        layoutParams6.leftMargin = dp(8);
        this.boardRemoveButton.setLayoutParams(layoutParams6);
        linearLayout2.addView(this.boardRemoveButton);
        Button bigButton8 = bigButton("⌖", false);
        bigButton8.setTextSize(20.0f);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams7.leftMargin = dp(8);
        bigButton8.setLayoutParams(layoutParams7);
        bigButton8.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda206
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m150lambda$showBoardTab$174$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(bigButton8);
        if (!this.boardFullscreen && this.openMenus.contains("prancheta")) {
            screenLayout.addView(text);
            screenLayout.addView(linearLayout2);
        }
        addFloatingToggle(frameLayout, "prancheta");
        this.contentFrame.addView(screenLayout);
        updateBoardToolbar();
    }

    private void showBookReader() {
        this.readerBuilt = true;
        this.contentFrame.removeAllViews();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(-16777216);
        ZoomImageView zoomImageView = new ZoomImageView(this);
        this.readerZoom = zoomImageView;
        this.readerZoom.setOnPanListener(() -> checkReaderContinuousEdge());
        frameLayout.addView(zoomImageView, new FrameLayout.LayoutParams(-1, -1));
        final float[] fArr = new float[2];
        this.readerZoom.setOnTouchListener(new View.OnTouchListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda230
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.this.m151lambda$showBookReader$109$comvictorvictorcriaMainActivity(fArr, view, motionEvent);
            }
        });
        this.readerLoading = new ProgressBar(this);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 17;
        frameLayout.addView(this.readerLoading, layoutParams);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams2.gravity = 48;
        layoutParams2.setMargins(dp(16), dp(16), dp(16), 0);
        linearLayout.setLayoutParams(layoutParams2);
        Button bigButton = bigButton("‹", false);
        bigButton.setTextSize(26.0f);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams3.rightMargin = dp(10);
        bigButton.setLayoutParams(layoutParams3);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda231
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m152lambda$showBookReader$110$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        TextView text = text(this.readerBook.title, 15.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView text2 = text("…", 14.0f, Ui.TEXT_DIM, true);
        this.readerPageLabel = text2;
        text2.setPadding(dp(10), dp(8), dp(TAB_LESSONS), dp(8));
        this.readerPageLabel.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda232
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m153lambda$showBookReader$111$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(this.readerPageLabel);
        this.readerTopBar = linearLayout;
        linearLayout.setVisibility(this.openMenus.contains("livro") ? 0 : 8);
        frameLayout.addView(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams4.gravity = 80;
        layoutParams4.setMargins(dp(16), 0, dp(16), dp(16));
        linearLayout2.setLayoutParams(layoutParams4);
        Button bigButton2 = bigButton("‹  Anterior", false);
        this.readerPrevButton = bigButton2;
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda233
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m154lambda$showBookReader$112$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(this.readerPrevButton, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
        Button bigButton3 = bigButton("Ir para…", false);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-2, dp(54));
        layoutParams5.setMargins(dp(8), 0, dp(8), 0);
        bigButton3.setLayoutParams(layoutParams5);
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda234
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m155lambda$showBookReader$113$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(bigButton3);
        Button bigButton4 = bigButton("Próxima  ›", true);
        this.readerNextButton = bigButton4;
        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda235
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m156lambda$showBookReader$114$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(this.readerNextButton, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
        this.readerBottomBar = linearLayout2;
        linearLayout2.setVisibility(this.openMenus.contains("livro") ? 0 : 8);
        frameLayout.addView(linearLayout2);
        TextView text3 = text("Arraste para rolar as páginas sem corte · pinça para zoom · toque duplo alterna · toque no número da página para pular", 12.0f, Ui.TEXT_DIM, false);
        text3.setGravity(17);
        FrameLayout.LayoutParams layoutParams6 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams6.gravity = 80;
        layoutParams6.setMargins(dp(16), 0, dp(16), dp(76));
        this.readerHint = text3;
        text3.setVisibility(this.openMenus.contains("livro") ? 0 : 8);
        frameLayout.addView(text3, layoutParams6);
        addFloatingToggle(frameLayout, "livro");
        Button readerOptions = bigButton("📖", true);
        readerOptions.setTextSize(18.0f);
        FrameLayout.LayoutParams optLp = new FrameLayout.LayoutParams(dp(52), dp(52));
        optLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.START;
        optLp.setMargins(dp(14), 0, 0, dp(86));
        readerOptions.setLayoutParams(optLp);
        readerOptions.setOnClickListener(v -> showReaderOptions());
        frameLayout.addView(readerOptions);
        this.contentFrame.addView(frameLayout);
        updateReaderChrome();
        openReaderSession();
    }

    /** Opções do leitor: modo de página + ir para página. Pinça = zoom em todos os modos. */
    private void showReaderOptions() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        final AlertDialog[] holder = new AlertDialog[1];
        String[] modes = {"📄 Página inteira", "⬇️ Uma abaixo da outra", "↔️ Uma ao lado da outra"};
        for (int m = 0; m < modes.length; m++) {
            final int mode = m;
            Button b = bigButton((this.readerMode == m ? "✓ " : "") + modes[m], this.readerMode == m);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.bottomMargin = dp(6);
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
        Button goPage = bigButton("🔢 Selecionar página…", false);
        goPage.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        goPage.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            promptGoToPage();
        });
        box.addView(goPage);
        box.addView(text("Pinça na tela dá zoom em qualquer modo; arraste para passear pela página.", 12.0f, Ui.TEXT_DIM, false));
        holder[0] = themedDialog().setTitle("📖 Leitura").setView(box)
            .setNegativeButton("✕ Fechar", null).show();
    }

    /** Histórico de links: fontes das imagens baixadas, separadas por tipo. */
    private void showHistoryTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scroll = new ElasticScrollView(this);
        this.currentScrollView = scroll;
        applyPendingScroll(scroll);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(12), dp(16), dp(32));
        box.addView(text("🔗 Histórico de links", 22.0f, Ui.TEXT, true));
        TextView sub = text("De onde vieram suas imagens baixadas, separadas por tipo. Toque num link para abrir a fonte dentro do app.", 13.0f, Ui.TEXT_DIM, false);
        sub.setPadding(0, dp(6), 0, dp(10));
        box.addView(sub);
        // coleta imagens com fonte web, agrupadas por tipo
        java.util.Map<String, java.util.List<String[]>> groups = new java.util.LinkedHashMap<>();
        for (Store.Topic topic : this.store.topics) {
            for (Store.ImageItem item : topic.images) {
                if (item.sourceOrigin == null || !item.sourceOrigin.startsWith("web:")) continue;
                String url = item.sourceOrigin.substring(4);
                String type = classifyLink(topic.name + " " + url);
                groups.computeIfAbsent(type, k -> new java.util.ArrayList<>())
                        .add(new String[]{url, topic.name});
            }
        }
        if (groups.isEmpty()) {
            box.addView(text("Nenhum link ainda. Baixe imagens pelos sites salvos e elas aparecem aqui, separadas por tipo.", 14.0f, Ui.TEXT_DIM, false));
        }
        String[] order = {"👗 Moda", "🔞 Nudez / gestual", "👩 Mulher", "👨 Homem", "🐾 Animais",
                          "🎌 Anime", "🎨 Arte", "🏛️ Arquitetura", "📦 Outros"};
        for (String type : order) {
            java.util.List<String[]> links = groups.get(type);
            if (links == null || links.isEmpty()) continue;
            java.util.Set<String> uniq = new java.util.HashSet<>();
            for (String[] l : links) uniq.add(l[0]);
            TextView h = text(type + "  (" + uniq.size() + ")", 17.0f, Ui.TEXT, true);
            h.setPadding(0, dp(16), 0, dp(6));
            box.addView(h);
            java.util.Set<String> seen = new java.util.HashSet<>();
            int shownLinks = 0;
            for (String[] link : links) {
                if (!seen.add(link[0])) continue;
                if (++shownLinks > 200) {
                    box.addView(text("… e mais " + (uniq.size() - 200) + " links deste tipo (mostrando os 200 primeiros).", 12.0f, Ui.TEXT_DIM, false));
                    break;
                }
                Button b = bigButton("🔗 " + shortUrl(link[0]) + "  ·  " + link[1], false);
                b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                b.setPadding(dp(14), 0, dp(14), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(50));
                lp.bottomMargin = dp(6);
                b.setLayoutParams(lp);
                final String url = link[0];
                b.setOnClickListener(v -> {
                    Store.SocialLink sl = new Store.SocialLink(
                            java.util.UUID.randomUUID().toString(), "Histórico", url);
                    openSocialLink(sl);
                });
                box.addView(b);
            }
        }
        scroll.addView(box);
        screenLayout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
    }

    private String shortUrl(String url) {
        try {
            java.net.URI uri = new java.net.URI(url);
            String host = uri.getHost() == null ? url : uri.getHost();
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (path.length() > 28) path = path.substring(0, 28) + "…";
            return host + path;
        } catch (Exception e) {
            return url.length() > 42 ? url.substring(0, 42) + "…" : url;
        }
    }

    /** Classifica o tipo da imagem pelo nome da pasta e pela URL. */
    private String classifyLink(String text) {
        String t = text.toLowerCase(java.util.Locale.ROOT);
        if (containsAny(t, "moda", "fashion", "roupa", "vestido", "outfit", "estilo")) return "👗 Moda";
        if (containsAny(t, "nudez", "nu ", "nude", "gestual", "anatomia", "pose", "corpo")) return "🔞 Nudez / gestual";
        if (containsAny(t, "mulher", "woman", "girl", "feminino", "ela")) return "👩 Mulher";
        if (containsAny(t, "homem", "man ", "boy", "masculino", "ele")) return "👨 Homem";
        if (containsAny(t, "animal", "gato", "cachorro", "cat", "dog", "cavalo", "passaro", "pássaro")) return "🐾 Animais";
        if (containsAny(t, "anime", "manga", "mangá", "otaku")) return "🎌 Anime";
        if (containsAny(t, "arquitetura", "architecture", "predio", "prédio", "casa", "cenario", "cenário", "perspectiva")) return "🏛️ Arquitetura";
        if (containsAny(t, "arte", "art", "desenho", "pintura", "ilustra")) return "🎨 Arte";
        return "📦 Outros";
    }

    private boolean containsAny(String text, String... words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }

    private void showBooksTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        screenLayout.addView(searchRow("Buscar nos seus livros", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda212
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.bookAddOptions();
            }
        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda213
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m157lambda$showBooksTab$84$comvictorvictorcriaMainActivity((String) obj);
            }
        }));
        boolean z = (this.store.booksFolderUri == null || this.store.booksFolderUri.isEmpty()) ? false : true;
        if (z && !hasBookFolderPermission() && this.bookFolderWarning.isEmpty()) {
            this.bookFolderWarning = "Perdi o acesso à pasta escolhida. Toque em \"Trocar pasta\" e escolha a pasta de novo.";
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(2), dp(16), dp(8));
        if (z) {
            StringBuilder sb = new StringBuilder("📁  ");
            sb.append(this.store.booksFolderName.isEmpty() ? "Pasta de PDFs" : this.store.booksFolderName);
            TextView text = text(sb.toString(), 15.0f, Ui.TEXT, true);
            text.setSingleLine(true);
            text.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout.addView(text);
        } else {
            linearLayout.addView(text("Escolha a pasta onde seus PDFs já estão no celular. Eles são lidos direto de lá, sem copiar nem ocupar espaço extra.", 13.0f, Ui.TEXT_DIM, false));
        }
        if (!this.bookFolderWarning.isEmpty()) {
            TextView text2 = text("⚠  " + this.bookFolderWarning, 13.0f, Ui.SELECT, false);
            text2.setPadding(0, dp(TAB_PROFILE), 0, 0);
            linearLayout.addView(text2);
        }
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(8), 0, 0);
        Button bigButton = bigButton(z ? "📁  Trocar pasta" : "📁  Escolher pasta", true);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda214
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m158lambda$showBooksTab$85$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(bigButton, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
        if (z) {
            Button bigButton2 = bigButton("↻  Atualizar", false);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(54));
            layoutParams.leftMargin = dp(8);
            bigButton2.setLayoutParams(layoutParams);
            bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda215
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m159lambda$showBooksTab$86$comvictorvictorcriaMainActivity(view);
                }
            });
            linearLayout2.addView(bigButton2);
        }
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(8), 0, 0);
        Button chip = chip("+ PDFs individuais", false);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda216
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m160lambda$showBooksTab$87$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout3.addView(chip);
        if (z) {
            Button chip2 = chip("Remover pasta", false);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
            layoutParams2.leftMargin = dp(8);
            chip2.setLayoutParams(layoutParams2);
            chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda217
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m161lambda$showBooksTab$88$comvictorvictorcriaMainActivity(view);
                }
            });
            linearLayout3.addView(chip2);
        }
        linearLayout.addView(linearLayout3);
        screenLayout.addView(linearLayout);
        screenLayout.addView(chipsRow(new String[]{"Recentes", "A–Z", "Mais páginas"}, this.bookSortMode, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda218
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m162lambda$showBooksTab$89$comvictorvictorcriaMainActivity((Integer) obj);
            }
        }));
        FrameLayout frameLayout = new FrameLayout(this);
        GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(bookColumns());
        gridView.setHorizontalSpacing(dp(8));
        gridView.setVerticalSpacing(dp(12));
        gridView.setPadding(dp(16), dp(8), dp(16), dp(16));
        gridView.setClipToPadding(false);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setScrollBarStyle(33554432);
        gridView.setFastScrollEnabled(true);
        BookGridAdapter bookGridAdapter = new BookGridAdapter();
        this.bookAdapter = bookGridAdapter;
        gridView.setAdapter((ListAdapter) bookGridAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda219
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.this.m163lambda$showBooksTab$90$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda220
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return MainActivity.this.m164lambda$showBooksTab$91$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        frameLayout.addView(gridView, new FrameLayout.LayoutParams(-1, -1));
        registerGrid(gridView);
        TextView emptyMessage = emptyMessage(z ? "Nenhum PDF encontrado nesta pasta.\n\nSe você colocou livros novos nela, toque em \"↻ Atualizar\"." : "Nenhum livro ainda.\n\nToque em \"Escolher pasta\" e aponte para a pasta onde estão seus PDFs de arte — incluindo subpastas, sem limite de quantidade.");
        this.bookEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
        refreshFilteredBooks();
    }

    private void showBreakPrompt(final Store.Board board) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(20), dp(16), dp(20), dp(8));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(mascotImageView(isLandscape() ? 110 : 150));
        TextView text = text("E aí, safado 😏\n\nDaqui a quanto tempo você quer que eu apareça pra te lembrar de pausar, beber água e relaxar um pouco?\n\nPrancheta: \"" + board.name + "\"", 15.0f, Ui.TEXT, false);
        text.setBackground(roundedBg(Ui.SURFACE_ALT, 16));
        text.setPadding(dp(14), dp(12), dp(14), dp(12));
        linearLayout2.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        ScrollView scrollView = new ElasticScrollView(this);
        scrollView.addView(linearLayout);
        final AlertDialog create = themedDialog().setView(scrollView).setNegativeButton("Agora não", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda294
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(board, dialogInterface, i);
            }
        }).create();
        int[] iArr = {15, 25, 45, 60};
        for (int i = 0; i < TAB_LESSONS; i++) {
            int i2 = iArr[i];
            StringBuilder sb = new StringBuilder("🕐  Em ");
            sb.append(i2);
            sb.append(" min");
            sb.append(i2 == this.store.breakIntervalMinutes ? "  ·  seu padrão" : "");
            Button bigButton = bigButton(sb.toString(), i2 == this.store.breakIntervalMinutes);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(52));
            layoutParams.topMargin = dp(8);
            bigButton.setLayoutParams(layoutParams);
            bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda295
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(create, board, i2, view);
                }
            });
            linearLayout.addView(bigButton);
        }
        Button bigButton2 = bigButton("Outro tempo…", false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(52));
        layoutParams2.topMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams2);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda296
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(create, board, view);
            }
        });
        linearLayout.addView(bigButton2);
        Button bigButton3 = bigButton("Sem lembrete agora", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(52));
        layoutParams3.topMargin = dp(8);
        bigButton3.setLayoutParams(layoutParams3);
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda297
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(create, board, view);
            }
        });
        linearLayout.addView(bigButton3);
        TextView text2 = text("Dá para mudar o padrão e desligar quando quiser em Perfil → Mascote de pausas. Se você sair do app, eu aviso por notificação (se você permitir).", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(10), 0, 0);
        linearLayout.addView(text2);
        create.show();
    }

    private void showBreakReminderCard(boolean z) {
        String str = null;
        if (this.mascotView == null) {
            return;
        }
        this.mascotShowing = true;
        this.mascotPauseDoneMode = false;
        String suggestion = StudyUtil.suggestion(this.store.breakSuggestionIndex);
        if (!z) {
            this.store.breakSuggestionIndex++;
            this.store.save();
        }
        long currentTimeMillis = System.currentTimeMillis();
        if (this.store.breakSessionStartedAt > 0) {
            long max = Math.max(1L, (currentTimeMillis - this.store.breakSessionStartedAt) / StudyUtil.MINUTE_MS);
            StringBuilder sb = new StringBuilder("\n\n🕐 Você está há ");
            sb.append(max);
            sb.append(" min nesse trecho de estudo");
            sb.append((this.store.breakBoardName == null || this.store.breakBoardName.isEmpty()) ? "." : " em \"" + this.store.breakBoardName + "\".");
            str = sb.toString();
        } else {
            str = "";
        }
        int moodForSnoozes = StudyUtil.moodForSnoozes(this.store.breakSnoozeCount);
        int i = moodForSnoozes == 2 ? R.drawable.mascot_angry : moodForSnoozes == 1 ? R.drawable.mascot_annoyed : R.drawable.mascot_worried;
        this.mascotContent.removeAllViews();
        LinearLayout mascotCardHeader = mascotCardHeader(StudyUtil.reminderTitle(this.store.breakSnoozeCount), StudyUtil.reminderOpening(this.store.breakSnoozeCount) + suggestion + str, i);
        this.mascotContent.addView(mascotCardHeader);
        Button mascotButton = mascotButton("Ok, pausar (5 min)", true, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda61
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.acceptBreakPause();
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(52));
        layoutParams.topMargin = dp(10);
        mascotButton.setLayoutParams(layoutParams);
        this.mascotContent.addView(mascotButton);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(0, dp(8), 0, 0);
        int[] iArr = {5, 10, 20};
        for (int i2 = 0; i2 < 3; i2++) {
            int i3 = iArr[i2];
            Button mascotButton2 = mascotButton("Adiar " + i3 + " min", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda62
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m169x123547fa(i3);
                }
            });
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(48), 1.0f);
            if (i2 > 0) {
                layoutParams2.leftMargin = dp(8);
            }
            mascotButton2.setLayoutParams(layoutParams2);
            linearLayout.addView(mascotButton2);
        }
        this.mascotContent.addView(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(8), 0, 0);
        linearLayout2.addView(mascotButton("Desativar lembretes", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda63
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m170x86748059();
            }
        }), new LinearLayout.LayoutParams(0, dp(48), 1.4f));
        Button mascotButton3 = mascotButton("✕ Fechar", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda64
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m171x83e35883();
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, dp(48), 1.0f);
        layoutParams3.leftMargin = dp(8);
        mascotButton3.setLayoutParams(layoutParams3);
        linearLayout2.addView(mascotButton3);
        this.mascotContent.addView(linearLayout2);
        this.mascotView.setVisibility(0);
        positionMascotCard();
        this.mascotView.bringToFront();
        animateMascotEntrance(mascotCardHeader);
    }

    private void showColorsTab() {
        LinearLayout linearLayout;
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        // Sub-abas por tópicos, igual às abas principais
        LinearLayout topicChips = new LinearLayout(this);
        topicChips.setOrientation(0);
        topicChips.setPadding(dp(12), dp(8), dp(12), dp(4));
        String[] topics = {"🎡 Roda", "🎨 Paletas salvas", "👤 Paletas do usuário", "✏️ Meu material", "🧪 Mesclar"};
        final ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        for (int ti = 0; ti < topics.length; ti++) {
            final int topicIndex = ti;
            Button chipBtn = chip(topics[ti], this.colorsTopic == ti);
            chipBtn.setOnClickListener(v -> {
                // sub-aba selecionada ganha enquadramento de tela cheia (só ela)
                this.colorsTopic = (this.colorsTopic == topicIndex) ? -1 : topicIndex;
                render();
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, -2);
            chipLp.rightMargin = dp(6);
            chipBtn.setLayoutParams(chipLp);
            topicChips.addView(chipBtn);
        }
        HorizontalScrollView topicsScroll = new ElasticHorizontalScrollView(this);
        topicsScroll.setHorizontalScrollBarEnabled(false);
        topicsScroll.addView(topicChips);
        topicsScroll.post(() -> topicsScroll.scrollTo(this.colorsChipsScrollX, 0));
        topicsScroll.setOnScrollChangeListener((v, x, y, ox, oy) -> this.colorsChipsScrollX = x);
        screenLayout.addView(topicsScroll);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(dp(16), dp(8), dp(16), dp(16));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        int i = -2;
        if (isWide()) {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = dp(28);
            linearLayout2.addView(linearLayout, layoutParams);
        } else {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            linearLayout = null;
        }
        int max = isWide() ? Math.max(dp(220), Math.min(dp(360), Math.min((getResources().getDisplayMetrics().widthPixels / 2) - dp(32), getResources().getDisplayMetrics().heightPixels - dp(190)))) : Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(360));
        ColorWheelView colorWheelView = new ColorWheelView(this);
        this.colorWheel = colorWheelView;
        colorWheelView.setBase(this.baseHue, this.baseSat, this.baseVal);
        this.colorWheel.setListener(new ColorWheelView.Listener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda307
            @Override // com.victor.victorcria.ColorWheelView.Listener
            public final void onBaseChanged(float f, float f2) {
                MainActivity.this.m172lambda$showColorsTab$179$comvictorvictorcriaMainActivity(f, f2);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(max, max);
        layoutParams2.gravity = 1;
        this.colorWheel.setLayoutParams(layoutParams2);
        linearLayout3.addView(this.colorWheel);
        TextView text = text("Toque/arraste na roda: matiz e saturação da cor base", 12.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        text.setPadding(0, dp(TAB_PROFILE), 0, dp(2));
        linearLayout3.addView(text);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(16);
        linearLayout4.addView(text("Brilho", 14.0f, Ui.TEXT, true));
        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(100);
        seekBar.setProgress(Math.round(this.baseVal * 100.0f));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.victor.victorcria.MainActivity.11
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i2, boolean z) {
                MainActivity.this.baseVal = Math.max(0.05f, i2 / 100.0f);
                if (MainActivity.this.colorWheel != null) {
                    MainActivity.this.colorWheel.setValue(MainActivity.this.baseVal);
                }
                MainActivity.this.customColors = null;
                MainActivity.this.updateColorUi();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.leftMargin = dp(10);
        seekBar.setLayoutParams(layoutParams3);
        linearLayout4.addView(seekBar);
        linearLayout3.addView(linearLayout4);
        TextView text2 = text("", 14.0f, Ui.TEXT_DIM, false);
        this.colorInfo = text2;
        text2.setGravity(17);
        this.colorInfo.setPadding(0, dp(TAB_LESSONS), 0, dp(8));
        this.colorInfo.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda308
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m173lambda$showColorsTab$180$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout3.addView(this.colorInfo);
        LinearLayout linearLayout5 = linearLayout3;
        if (linearLayout != null) {
            linearLayout5 = linearLayout;
        }
        // harmonias/swatches/mescla/salvar num container da roda: em tela
        // larga eles iam para a coluna direita e vazavam p/ outras sub-abas
        LinearLayout wheelSection = new LinearLayout(this);
        wheelSection.setOrientation(1);
        if (this.colorsTopic != -1 && this.colorsTopic != 0) {
            wheelSection.setVisibility(android.view.View.GONE);
            if (linearLayout != null) linearLayout3.setVisibility(android.view.View.GONE);
        }
        linearLayout5.addView(wheelSection);
        LinearLayout wheelHost = linearLayout5;
        linearLayout5 = wheelSection;
        this.harmonyChips.clear();
        HorizontalScrollView horizontalScrollView = new ElasticHorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        int i2 = 0;
        while (true) {
            String[] strArr = HARMONY_NAMES;
            if (i2 >= strArr.length) {
                break;
            }
            Button chip = chip(strArr[i2], this.customColors == null && this.harmonyIndex == i2);
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(i, dp(38));
            layoutParams4.rightMargin = dp(8);
            chip.setLayoutParams(layoutParams4);
            final int fi2 = i2;
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda309
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m174lambda$showColorsTab$181$comvictorvictorcriaMainActivity(fi2, view);
                }
            });
            linearLayout6.addView(chip);
            this.harmonyChips.add(chip);
            i2++;
            i = -2;
        }
        horizontalScrollView.addView(linearLayout6);
        horizontalScrollView.post(() -> horizontalScrollView.scrollTo(this.harmonyChipsScrollX, 0));
        horizontalScrollView.setOnScrollChangeListener((v, x, y, ox, oy) -> this.harmonyChipsScrollX = x);
        linearLayout5.addView(horizontalScrollView);
        TextView text3 = text("Paleta atual (toque numa harmonia para voltar à roda)", 12.0f, Ui.SELECT, true);
        text3.setPadding(0, dp(8), 0, 0);
        text3.setVisibility(this.customColors != null ? 0 : 8);
        this.paletteLoadedLabel = text3;
        linearLayout5.addView(text3);
        LinearLayout linearLayout7 = new LinearLayout(this);
        this.colorSwatchRow = linearLayout7;
        linearLayout7.setOrientation(0);
        this.colorSwatchRow.setPadding(0, dp(12), 0, dp(TAB_LESSONS));
        linearLayout5.addView(this.colorSwatchRow);
        TextView text4 = text("Toque numa cor para copiar o HEX", 12.0f, Ui.TEXT_DIM, false);
        text4.setGravity(17);
        linearLayout5.addView(text4);
        // Mescla ao vivo: updateColorUi() recalcula a cada giro da roda, brilho e troca de combinação
        this.harmonyMixTitle = text("🧪 Mesclas desta combinação", 15.0f, Ui.TEXT, true);
        this.harmonyMixTitle.setPadding(0, dp(10), 0, dp(6));
        linearLayout5.addView(this.harmonyMixTitle);
        this.harmonyMixRow = new LinearLayout(this);
        this.harmonyMixRow.setOrientation(1);
        this.harmonyMixRow.setPadding(0, dp(4), 0, dp(10));
        linearLayout5.addView(this.harmonyMixRow);
        LinearLayout linearLayout8 = new LinearLayout(this);
        linearLayout8.setOrientation(0);
        linearLayout8.setPadding(0, dp(14), 0, dp(TAB_PROFILE));
        Button bigButton = bigButton("Salvar paleta", true);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda310
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m176lambda$showColorsTab$183$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
        Button bigButton2 = bigButton("Extrair de imagem", false);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(54), 1.0f);
        layoutParams5.leftMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams5);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda311
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m177lambda$showColorsTab$184$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton2);
        linearLayout5.addView(linearLayout8);
        linearLayout5 = wheelHost;
        if (this.colorsTopic != -1 && this.colorsTopic != 0 && linearLayout == null) {
            for (int ci = 0; ci < linearLayout3.getChildCount(); ci++) {
                if (linearLayout3.getChildAt(ci) != wheelSection) {
                    linearLayout3.getChildAt(ci).setVisibility(android.view.View.GONE);
                }
            }
        }
        LinearLayout savedSection = new LinearLayout(this);
        savedSection.setOrientation(1);
        if (this.colorsTopic != -1 && this.colorsTopic != 1) savedSection.setVisibility(android.view.View.GONE);
        TextView text5 = text("Paletas salvas", 18.0f, Ui.TEXT, true);
        text5.setPadding(0, dp(16), 0, dp(8));
        savedSection.addView(text5);
        boolean hasVisibleSaved = false;
        for (Store.Palette pal : this.store.palettes) {
            if (!(this.colorsTopic == -1 && pal.name != null && pal.name.startsWith("👤"))) {
                hasVisibleSaved = true;
                break;
            }
        }
        if (!hasVisibleSaved && this.colorsTopic == -1 && !this.store.palettes.isEmpty()) {
            savedSection.setVisibility(android.view.View.GONE);
        } else if (!hasVisibleSaved) {
            savedSection.addView(emptyMessage("Nenhuma paleta salva ainda.\nMonte uma harmonia na roda e toque em \"Salvar paleta\"."));
        } else {
            Iterator<Store.Palette> it = this.store.palettes.iterator();
            while (it.hasNext()) {
                Store.Palette pal = it.next();
                // no modo "tudo" as 👤 já aparecem na seção do usuário abaixo
                if (this.colorsTopic == -1 && pal.name != null && pal.name.startsWith("👤")) continue;
                savedSection.addView(savedPaletteRow(pal));
            }
        }
        linearLayout5.addView(savedSection);
        // Paletas do usuário: rodas criadas das fotos de paletas/caixas (sem limite)
        LinearLayout userSection = new LinearLayout(this);
        userSection.setOrientation(1);
        if (this.colorsTopic != -1 && this.colorsTopic != 2) userSection.setVisibility(android.view.View.GONE);
        TextView userPalTitle = text("🎡 Paletas do usuário", 18.0f, Ui.TEXT, true);
        userPalTitle.setPadding(0, dp(20), 0, dp(4));
        userSection.addView(userPalTitle);
        userSection.addView(text("Tabelas de cores lidas das suas fotos de paletas, caixas de lápis e tabelas impressas: o app coleta até 800 cores da imagem e monta a grade numerada. Sem limite de paletas salvas. Funcionam offline e entram no backup.", 13.0f, Ui.TEXT_DIM, false));
        Button photoPaletteBtn = chip("📷 Ler tabela/caixa de uma foto (até 800 cores)", true);
        photoPaletteBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(Intent.createChooser(intent, "Foto da paleta ou caixa de lápis"), REQ_PHOTO_MATERIAL);
        });
        userSection.addView(photoPaletteBtn);
        boolean hasUserPal = false;
        for (Store.Palette pal : this.store.palettes) {
            if (pal.name != null && pal.name.startsWith("👤")) {
                hasUserPal = true;
                userSection.addView(savedPaletteRow(pal));
            }
        }
        if (!hasUserPal) {
            userSection.addView(emptyMessage("Nenhuma paleta sua ainda.\nEnvie a foto de uma tabela de cores, paleta de anúncio ou da sua caixa de lápis: o app lê até 800 cores e monta a grade numerada pra você nomear."));
        }
        if (this.colorsTopic == -1 || this.colorsTopic == 2) addColorChartSection(userSection); // não monta 800 cores ocultas nas outras sub-abas
        linearLayout5.addView(userSection);
        if (this.colorsTopic == -1 || this.colorsTopic == 3 || this.colorsTopic == 4) {
            addBrandAndMixSection(linearLayout5);
        }
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
        updateColorUi();
    }

    private void showDenseIndicator(int i) {
        String str = null;
        if (this.denseIndicator == null) {
            TextView text = text("", 15.0f, Ui.TEXT, true);
            this.denseIndicator = text;
            text.setGravity(17);
            this.denseIndicator.setPadding(dp(18), dp(10), dp(18), dp(10));
            this.denseIndicator.setBackground(roundedBg(-433444299, 22));
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
            layoutParams.gravity = 49;
            layoutParams.topMargin = dp(84);
            this.root.addView(this.denseIndicator, layoutParams);
        }
        TextView textView = this.denseIndicator;
        if (i <= 2) {
            str = "2 colunas (normal)";
        } else {
            str = i + " colunas";
        }
        textView.setText(str);
        this.denseIndicator.setVisibility(0);
        this.denseIndicator.setAlpha(1.0f);
        this.denseIndicator.animate().cancel();
        Runnable runnable = this.denseIndicatorHide;
        if (runnable != null) {
            this.mainHandler.removeCallbacks(runnable);
        }
        Runnable runnable2 = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda271
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m179lambda$showDenseIndicator$232$comvictorvictorcriaMainActivity();
            }
        };
        this.denseIndicatorHide = runnable2;
        this.mainHandler.postDelayed(runnable2, 900L);
    }

    private void showDenseNativeGrid() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), dp(8));
        TextView text = text("", 17.0f, Ui.TEXT, true);
        this.denseGridHeader = text;
        linearLayout.addView(text);
        TextView text2 = text("Imagens já carregadas na página, em grade densa. Pinça muda as colunas, toque vê maior. \"Carregar mais\" rola a página por baixo e traz mais, sem duplicar.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, dp(TAB_LESSONS), 0, dp(8));
        linearLayout.addView(text2);
        GridView gridView = new ElasticGridView(this);
        this.denseGridView = gridView;
        gridView.setNumColumns(this.denseGridColumns);
        this.denseGridView.setHorizontalSpacing(dp(3));
        this.denseGridView.setVerticalSpacing(dp(3));
        this.denseGridView.setStretchMode(2);
        this.denseGridView.setVerticalScrollBarEnabled(true);
        this.denseGridView.setScrollbarFadingEnabled(false);
        this.denseGridView.setFastScrollEnabled(true);
        this.denseGridView.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout.addView(this.denseGridView);
        BaseAdapter baseAdapter = new BaseAdapter() { // from class: com.victor.victorcria.MainActivity.14
            @Override // android.widget.Adapter
            public int getCount() {
                return MainActivity.this.denseGridImages.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return MainActivity.this.denseGridImages.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                ImageView imageView;
                if (view instanceof ImageView) {
                    imageView = (ImageView) view;
                } else {
                    imageView = new ImageView(MainActivity.this);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackground(MainActivity.this.roundedBg(Ui.SURFACE_ALT, MainActivity.TAB_PROFILE));
                }
                imageView.setLayoutParams(new AbsListView.LayoutParams(-1, Math.max(MainActivity.this.dp(48), (MainActivity.this.getResources().getDisplayMetrics().widthPixels - MainActivity.this.dp(32)) / MainActivity.this.denseGridColumns)));
                MainActivity mainActivity = MainActivity.this;
                mainActivity.loadWebThumbInto(imageView, (NetUtil.WebImage) mainActivity.denseGridImages.get(i), MainActivity.this.denseGridColumns);
                return imageView;
            }
        };
        this.denseGridAdapter = baseAdapter;
        this.denseGridView.setAdapter((ListAdapter) baseAdapter);
        this.denseGridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda188
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.this.m180xdceed33f(adapterView, view, i, j);
            }
        });
        this.denseGridView.setOnTouchListener(new DensePinchListener(new Supplier() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda189
            @Override // java.util.function.Supplier
            public final Object get() {
                return MainActivity.this.m181x512e0b9e();
            }
        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda190
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m182xc56d43fd((Integer) obj);
            }
        }));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(8), 0, 0);
        Button bigButton = bigButton("Fechar", false);
        linearLayout2.addView(bigButton, new LinearLayout.LayoutParams(0, dp(52), 1.0f));
        this.denseLoadMoreButton = bigButton("Carregar mais", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(52), 1.3f);
        layoutParams.leftMargin = dp(8);
        this.denseLoadMoreButton.setLayoutParams(layoutParams);
        linearLayout2.addView(this.denseLoadMoreButton);
        Button bigButton2 = bigButton("⬇  Baixar", true);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
        layoutParams2.leftMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams2);
        linearLayout2.addView(bigButton2);
        linearLayout.addView(linearLayout2);
        updateDenseHeader();
        updateDenseLoadMoreButton();
        this.denseGridDialog = themedDialog().setView(linearLayout).create();
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda191
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m183x39ac7c5c(view);
            }
        });
        this.denseLoadMoreButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda192
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m184xadebb4bb(view);
            }
        });
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda193
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m185xab5a8ce5(view);
            }
        });
        this.denseGridDialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda194
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                MainActivity.this.m186x1f99c544(dialogInterface);
            }
        });
        this.denseGridDialog.show();
        if (this.denseGridDialog.getWindow() != null) {
            this.denseGridDialog.getWindow().setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.94f));
        }
    }

    private void showDensePreview(final NetUtil.WebImage webImage) {
        Button button;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), dp(16));
        ImageView imageView = new ImageView(this);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackground(roundedBg(Ui.SURFACE_ALT, 10));
        linearLayout.addView(imageView, new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.55f)));
        loadWebThumbIntoTarget(imageView, webImage, 900);
        if (webImage.alt != null && !webImage.alt.trim().isEmpty()) {
            TextView text = text(webImage.alt.trim(), 13.0f, Ui.TEXT_DIM, false);
            text.setPadding(0, dp(8), 0, 0);
            linearLayout.addView(text);
        }
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(8), 0, 0);
        Button bigButton = bigButton("Fechar", false);
        linearLayout2.addView(bigButton, new LinearLayout.LayoutParams(0, dp(52), 1.0f));
        Button bigButton2 = bigButton("⬇  Baixar esta", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(52), 1.3f);
        layoutParams.leftMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams);
        linearLayout2.addView(bigButton2);
        if (webImage.pageUrl == null || !NetUtil.isHttpUrl(webImage.pageUrl)) {
            button = null;
        } else {
            button = bigButton("Abrir pin", false);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(52), 1.0f);
            layoutParams2.leftMargin = dp(8);
            button.setLayoutParams(layoutParams2);
            linearLayout2.addView(button);
        }
        linearLayout.addView(linearLayout2);
        final AlertDialog create = themedDialog().setView(linearLayout).create();
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda78
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda79
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m187lambda$showDensePreview$244$comvictorvictorcriaMainActivity(create, webImage, view);
            }
        });
        if (button != null) {
            button.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda80
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m188lambda$showDensePreview$245$comvictorvictorcriaMainActivity(create, webImage, view);
                }
            });
        }
        create.show();
        if (create.getWindow() != null) {
            create.getWindow().setLayout(-1, -2);
        }
    }

    private java.util.Set<String> currentTopicImageIds() {
        java.util.Set<String> ids = new java.util.HashSet<>();
        if (this.currentTopic != null) {
            for (Store.ImageItem img : this.currentTopic.images) ids.add(img.id);
        }
        return ids;
    }

    private void showFolderDetail() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        final Store.Topic topic = this.currentTopic;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(16), dp(14), dp(16), dp(8));
        Button bigButton = bigButton("‹", false);
        bigButton.setTextSize(26.0f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams.rightMargin = dp(10);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda99
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m189lambda$showFolderDetail$35$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        TextView text = text(topic.name.toUpperCase(Locale.ROOT), 22.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text);
        int size = topic.images.size();
        StringBuilder sb = new StringBuilder();
        sb.append(size);
        sb.append(size == 1 ? " imagem" : " imagens");
        sb.append(this.reorderImagesMode ? " · reorganizando" : " · segure numa imagem para opções");
        linearLayout2.addView(text(sb.toString(), 13.0f, Ui.TEXT_DIM, false));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton2 = bigButton("⋮", false);
        bigButton2.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda102
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m190lambda$showFolderDetail$36$comvictorvictorcriaMainActivity(topic, view);
            }
        });
        linearLayout.addView(bigButton2);
        screenLayout.addView(linearLayout);
        if (this.reorderImagesMode) {
            screenLayout.addView(reorderBanner("Reorganizando imagens\nSegure e arraste para mover"));
        }
        screenLayout.addView(chipsRow(new String[]{"Minha ordem", "A–Z", "Z–A", "Criação ↑", "Criação ↓", "Data ↑", "Data ↓"}, this.imageSortMode, (Consumer<Integer>) mode -> {
            this.imageSortMode = mode;
            render();
        }));
        ArrayList arrayList = folderImageRefs(topic);
        if (arrayList.isEmpty()) {
            screenLayout.addView(emptyMessage("Esta pasta ainda não tem imagens.\n\nToque em \"Adicionar imagens\" para abrir a galeria padrão do seu celular e escolher quantas quiser. Elas são copiadas para o app e ficam disponíveis offline (inclusive na Prancheta)."), new LinearLayout.LayoutParams(-1, 0, 1.0f));
        } else {
            GridView imageGrid = imageGrid();
            if (this.selectionMode) {
                imageGrid.setNumColumns(TAB_LESSONS);
            }
            final ImageGridAdapter imageGridAdapter = new ImageGridAdapter(arrayList, true);
            this.folderDetailAdapter = imageGridAdapter;
            imageGrid.setAdapter((ListAdapter) imageGridAdapter);
            registerGrid(imageGrid);
            trackGridTouch(imageGrid);
            imageGrid.setOnDragListener(reorderDragListener(imageGrid, imageGridAdapter, new IntBinaryOperator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda103
                @Override // java.util.function.IntBinaryOperator
                public final int applyAsInt(int i, int i2) {
                    return MainActivity.this.m191lambda$showFolderDetail$37$comvictorvictorcriaMainActivity(topic, arrayList, i, i2);
                }
            }));
            imageGrid.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda104
                @Override // android.widget.AdapterView.OnItemClickListener
                public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                    MainActivity.this.m192lambda$showFolderDetail$38$comvictorvictorcriaMainActivity(arrayList, imageGridAdapter, adapterView, view, i, j);
                }
            });
            imageGrid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda105
                @Override // android.widget.AdapterView.OnItemLongClickListener
                public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                    return MainActivity.this.m193lambda$showFolderDetail$39$comvictorvictorcriaMainActivity(imageGridAdapter, arrayList, adapterView, view, i, j);
                }
            });
            screenLayout.addView(imageGrid, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        }
        if (!this.reorderImagesMode) {
            if (this.selectionMode) {
                LinearLayout linearLayout3 = new LinearLayout(this);
                linearLayout3.setOrientation(1);
                linearLayout3.setPadding(dp(16), dp(TAB_LESSONS), dp(16), dp(16));
                LinearLayout linearLayout4 = new LinearLayout(this);
                linearLayout4.setOrientation(0);
                linearLayout4.setGravity(16);
                TextView text2 = text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
                this.selectionCounterView = text2;
                linearLayout4.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                Button chip = chip("Selecionar todas", false);
                chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda106
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m194lambda$showFolderDetail$40$comvictorvictorcriaMainActivity(topic, view);
                    }
                });
                linearLayout4.addView(chip);
                Button chip2 = chip("Nenhuma", false);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
                layoutParams2.leftMargin = dp(8);
                chip2.setLayoutParams(layoutParams2);
                chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda107
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m195lambda$showFolderDetail$41$comvictorvictorcriaMainActivity(view);
                    }
                });
                linearLayout4.addView(chip2);
                linearLayout3.addView(linearLayout4);
                TextView text3 = text("Toque curto seleciona · arraste para rolar", 12.0f, Ui.TEXT_DIM, false);
                text3.setGravity(17);
                text3.setPadding(0, dp(2), 0, 0);
                linearLayout3.addView(text3);
                LinearLayout linearLayout5 = new LinearLayout(this);
                linearLayout5.setOrientation(0);
                linearLayout5.setPadding(0, dp(8), 0, 0);
                Button bigButton3 = bigButton("Cancelar", false);
                bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda108
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m196lambda$showFolderDetail$42$comvictorvictorcriaMainActivity(view);
                    }
                });
                linearLayout5.addView(bigButton3, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
                this.sendToBoardButton = bigButton("", true);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, dp(54), 1.4f);
                layoutParams3.leftMargin = dp(8);
                this.sendToBoardButton.setLayoutParams(layoutParams3);
                updateSendButton();
                this.sendToBoardButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda109
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m197lambda$showFolderDetail$43$comvictorvictorcriaMainActivity(topic, view);
                    }
                });
                linearLayout5.addView(this.sendToBoardButton);
                linearLayout3.addView(linearLayout5);
                screenLayout.addView(linearLayout3);
            } else {
                LinearLayout linearLayout6 = new LinearLayout(this);
                linearLayout6.setOrientation(0);
                linearLayout6.setPadding(dp(16), dp(8), dp(16), dp(16));
                Button bigButton4 = bigButton("+  Adicionar imagens", true);
                bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda110
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m198lambda$showFolderDetail$44$comvictorvictorcriaMainActivity(topic, view);
                    }
                });
                linearLayout6.addView(bigButton4, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
                Button bigButton5 = bigButton("Arquivos", false);
                LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-2, dp(54));
                layoutParams4.leftMargin = dp(8);
                bigButton5.setLayoutParams(layoutParams4);
                bigButton5.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda100
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m199lambda$showFolderDetail$45$comvictorvictorcriaMainActivity(topic, view);
                    }
                });
                linearLayout6.addView(bigButton5);
                if (!arrayList.isEmpty()) {
                    Button bigButton6 = bigButton("Selecionar", false);
                    LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-2, dp(54));
                    layoutParams5.leftMargin = dp(8);
                    bigButton6.setLayoutParams(layoutParams5);
                    bigButton6.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda101
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m200lambda$showFolderDetail$46$comvictorvictorcriaMainActivity(view);
                        }
                    });
                    linearLayout6.addView(bigButton6);
                }
                screenLayout.addView(linearLayout6);
            }
        }
        this.contentFrame.addView(screenLayout);
    }

    private void showFoldersTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        if (this.reorderFoldersMode) {
            screenLayout.addView(reorderBanner("Reorganizando pastas\nSegure e arraste para mover"));
        } else {
            if (this.openMenus.contains("pastas")) screenLayout.addView(searchRow("Buscar nas suas pastas", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity();
                }
            }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda25
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m203lambda$showFoldersTab$14$comvictorvictorcriaMainActivity((String) obj);
                }
            }));
            if (this.openMenus.contains("pastas")) screenLayout.addView(chipsRow(new String[]{"Recentes", "A–Z", "Mais imagens", "Minha ordem"}, this.sortMode, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda26
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m204lambda$showFoldersTab$15$comvictorvictorcriaMainActivity((Integer) obj);
                }
            }));
        }
        FrameLayout frameLayout = new FrameLayout(this);
        GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(folderColumns());
        gridView.setHorizontalSpacing(dp(12));
        gridView.setVerticalSpacing(dp(18));
        gridView.setPadding(dp(16), dp(8), dp(16), dp(16));
        gridView.setClipToPadding(false);
        FolderAdapter folderAdapter = new FolderAdapter();
        this.folderAdapter = folderAdapter;
        gridView.setAdapter((ListAdapter) folderAdapter);
        registerGrid(gridView);
        trackGridTouch(gridView);
        gridView.setOnDragListener(reorderDragListener(gridView, this.folderAdapter, new IntBinaryOperator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda27
            @Override // java.util.function.IntBinaryOperator
            public final int applyAsInt(int i, int i2) {
                return MainActivity.this.m205lambda$showFoldersTab$16$comvictorvictorcriaMainActivity(i, i2);
            }
        }));
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda28
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.this.m206lambda$showFoldersTab$17$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        gridView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda29
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return MainActivity.this.m207lambda$showFoldersTab$18$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        frameLayout.addView(gridView, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = emptyMessage(this.store.topics.isEmpty() ? "Nenhuma pasta ainda.\n\nToque no + para criar sua primeira pasta e encher de referências da galeria." : "Nenhuma pasta encontrada para essa busca.");
        this.folderEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        addFloatingToggle(frameLayout, "pastas");
        this.contentFrame.addView(screenLayout);
        refreshFilteredTopics();
    }

    private void showImagesTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        if (this.openMenus.contains("imagens")) screenLayout.addView(searchRow("Buscar imagens ou notas", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.pickFolderThenImages();
            }
        }, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda10
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m208lambda$showImagesTab$29$comvictorvictorcriaMainActivity((String) obj);
            }
        }));
        boolean z = this.onlyWithNotes;
        if (this.openMenus.contains("imagens")) screenLayout.addView(chipsRow(new String[]{"Todas", "Com notas"}, z ? 1 : 0, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda11
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m209lambda$showImagesTab$30$comvictorvictorcriaMainActivity((Integer) obj);
            }
        }));
        FrameLayout frameLayout = new FrameLayout(this);
        GridView imageGrid = imageGrid();
        ImageGridAdapter imageGridAdapter = new ImageGridAdapter(this.filteredImages, false);
        this.imageAdapter = imageGridAdapter;
        imageGrid.setAdapter((ListAdapter) imageGridAdapter);
        registerGrid(imageGrid);
        imageGrid.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda12
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.this.m210lambda$showImagesTab$31$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        imageGrid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda13
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return MainActivity.this.m211lambda$showImagesTab$32$comvictorvictorcriaMainActivity(adapterView, view, i, j);
            }
        });
        frameLayout.addView(imageGrid, new FrameLayout.LayoutParams(-1, -1));
        TextView emptyMessage = emptyMessage("Nenhuma imagem ainda.\n\nCrie uma pasta na aba Pastas e adicione imagens da sua galeria — sem limite de quantidade.");
        this.imageEmpty = emptyMessage;
        frameLayout.addView(emptyMessage, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        addFloatingToggle(frameLayout, "imagens");
        this.contentFrame.addView(screenLayout);
        refreshFilteredImages();
    }

    private ImportProgress showImportProgress(String str) {
        this.importCancelled = false; // só scan/fetch; lotes antigos têm cancelled próprio
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(24), dp(20), dp(24), dp(8));
        TextView text = text("Preparando…", 15.0f, Ui.TEXT, false);
        linearLayout.addView(text);
        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(14);
        progressBar.setLayoutParams(layoutParams);
        linearLayout.addView(progressBar);
        final ImportProgress importProgress = new ImportProgress();
        importProgress.label = text;
        importProgress.bar = progressBar;
        importProgress.dialog = themedDialog().setTitle(str).setView(linearLayout).setCancelable(false).setNegativeButton("Cancelar", null).create();
        importProgress.dialog.show();
        // cancelar não dispensa o diálogo: o lote termina os itens em voo
        // e um segundo lote simultâneo baixaria duplicadas
        Button cancelBtn = importProgress.dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE);
        if (cancelBtn != null) {
            cancelBtn.setOnClickListener(v -> {
                importProgress.cancelled = true;
                this.importCancelled = true;
                cancelBtn.setEnabled(false);
                cancelBtn.setText("Cancelando…");
            });
        }
        return importProgress;
    }

    private void showLessonsTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), dp(32));
        scrollView.addView(linearLayout);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout.addView(text("Aulas em vídeo", 22.0f, Ui.TEXT, true));
        TextView text = text("Digite um assunto e o app recomenda aulas do YouTube sobre ele — em português primeiro (se você quiser) e também vídeos gringos bons do mesmo tema. Esta aba precisa de internet; o resto do app continua offline.", 13.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_PROFILE), 0, dp(12));
        linearLayout.addView(text);
        final EditText profileInput = profileInput("Ex.: fundamentos do desenho", this.lessonQuery);
        linearLayout.addView(profileInput);
        Button bigButton = bigButton(this.lessonSearching ? "Pesquisando…" : "🔎  Pesquisar por aulas", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams.topMargin = dp(8);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setEnabled(!this.lessonSearching);
        bigButton.setAlpha(this.lessonSearching ? 0.6f : 1.0f);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda122
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m213lambda$showLessonsTab$192$comvictorvictorcriaMainActivity(profileInput, view);
            }
        });
        linearLayout.addView(bigButton);
        profileInput.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda123
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return MainActivity.this.m214lambda$showLessonsTab$193$comvictorvictorcriaMainActivity(profileInput, textView, i, keyEvent);
            }
        });
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(10), 0, dp(TAB_LESSONS));
        Button chip = chip((this.prioritizePt ? "✓ " : "").concat("Priorizar português"), this.prioritizePt);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda124
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m215lambda$showLessonsTab$194$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(chip);
        StringBuilder sb = new StringBuilder();
        sb.append(this.showFavoriteLessons ? "✓ " : "");
        sb.append("★ Favoritas (");
        sb.append(this.store.favoriteLessons.size());
        sb.append(")");
        Button chip2 = chip(sb.toString(), this.showFavoriteLessons);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams2.leftMargin = dp(8);
        chip2.setLayoutParams(layoutParams2);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda125
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m216lambda$showLessonsTab$195$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(chip2);
        linearLayout.addView(linearLayout2);
        if (!this.lessonStatus.isEmpty()) {
            TextView text2 = text(this.lessonStatus, 13.0f, Ui.SELECT, false);
            text2.setPadding(0, dp(8), 0, dp(TAB_LESSONS));
            linearLayout.addView(text2);
        }
        TextView text3 = text("🎧 Vídeo gringo em português: abra o vídeo e toque na engrenagem ⚙ do YouTube → Faixa de áudio → Português, quando o vídeo tem a dublagem automática (IA) do próprio YouTube. Nem todo vídeo tem essa faixa — aí, ative as legendas em português (o app já abre pedindo legenda em pt).", 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, dp(8), 0, dp(8));
        linearLayout.addView(text3);
        if (this.showFavoriteLessons) {
            if (this.store.favoriteLessons.isEmpty()) {
                linearLayout.addView(emptyMessage("Nenhuma aula favoritada ainda.\n\nPesquise um assunto e toque na ★ de uma aula para ela ficar listada aqui, mesmo offline."));
            } else {
                List<NetUtil.Video> arrayList = new ArrayList<>();
                Iterator<Store.FavoriteLesson> it = this.store.favoriteLessons.iterator();
                while (it.hasNext()) {
                    arrayList.add(videoFromFavorite(it.next()));
                }
                addLessonCards(linearLayout, arrayList);
            }
        } else if (!this.lessonResults.isEmpty()) {
            addLessonCards(linearLayout, this.lessonResults);
        } else if (!this.lessonSearching) {
            TextView text4 = text("Ideias para pesquisar", 15.0f, Ui.TEXT, true);
            text4.setPadding(0, dp(10), 0, dp(8));
            linearLayout.addView(text4);
            String[] strArr = {"fundamentos do desenho", "anatomia para desenho", "perspectiva no desenho", "desenho gestual", "teoria das cores", "pintura digital para iniciantes"};
            for (int i = 0; i < TAB_PROFILE; i++) {
                String str = strArr[i];
                Button chip3 = chip(str, false);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, dp(38));
                layoutParams3.bottomMargin = dp(8);
                chip3.setLayoutParams(layoutParams3);
                chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda126
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m217lambda$showLessonsTab$196$comvictorvictorcriaMainActivity(str, view);
                    }
                });
                linearLayout.addView(chip3);
            }
        }
        if (!this.lessonQuery.trim().isEmpty()) {
            Button bigButton2 = bigButton("Abrir esta busca direto no YouTube", false);
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(54));
            layoutParams4.topMargin = dp(14);
            bigButton2.setLayoutParams(layoutParams4);
            bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda127
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m218lambda$showLessonsTab$197$comvictorvictorcriaMainActivity(view);
                }
            });
            linearLayout.addView(bigButton2);
        }
        this.contentFrame.addView(screenLayout);
    }

    private void showMiniPlayer() {
        boolean z = this.miniPlayerView.getVisibility() != 0;
        this.miniPlayerView.setVisibility(0);
        applyMiniPlayerCollapsed();
        if (z) {
            positionMiniPlayer();
        }
    }

    private void showPauseDoneCard() {
        if (this.mascotView == null) {
            return;
        }
        this.mascotShowing = true;
        this.mascotPauseDoneMode = true;
        this.mascotContent.removeAllViews();
        LinearLayout mascotCardHeader = mascotCardHeader("Pausa feita, safado 🎨", "Seus 5 min acabaram. Bora voltar pra prancheta? Eu te lembro de novo em " + this.store.breakIntervalMinutes + " min.", R.drawable.mascot);
        this.mascotContent.addView(mascotCardHeader);
        Button mascotButton = mascotButton("Voltar ao estudo", true, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda249
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity();
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(52));
        layoutParams.topMargin = dp(10);
        mascotButton.setLayoutParams(layoutParams);
        this.mascotContent.addView(mascotButton);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(0, dp(8), 0, 0);
        linearLayout.addView(mascotButton("+5 min de pausa", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda250
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity();
            }
        }), new LinearLayout.LayoutParams(0, dp(48), 1.0f));
        Button mascotButton2 = mascotButton("Desativar lembretes", false, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda251
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity();
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(48), 1.2f);
        layoutParams2.leftMargin = dp(8);
        mascotButton2.setLayoutParams(layoutParams2);
        linearLayout.addView(mascotButton2);
        this.mascotContent.addView(linearLayout);
        this.mascotView.setVisibility(0);
        positionMascotCard();
        this.mascotView.bringToFront();
        animateMascotEntrance(mascotCardHeader);
    }

    private void createKitFromPhoto(android.net.Uri uri) {
        new Thread(() -> {
            try {
                android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (java.io.InputStream bin = getContentResolver().openInputStream(uri)) {
                    android.graphics.BitmapFactory.decodeStream(bin, null, bounds);
                }
                int sample = 1;
                while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2;
                android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
                opts.inSampleSize = sample;
                opts.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
                android.graphics.Bitmap bmp;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
                }
                if (bmp == null) { runOnUiThread(() -> toast("Não consegui ler essa foto.")); return; }
                // coleta até 800 tons da tabela/caixa e ordena pelo matiz
                java.util.List<Integer> colors = dominantColorsFine(bmp, 800);
                colors.sort((a, b) -> {
                    float[] ha = new float[3], hb = new float[3];
                    android.graphics.Color.colorToHSV(a, ha);
                    android.graphics.Color.colorToHSV(b, hb);
                    int cmp = Float.compare(ha[0], hb[0]);
                    return cmp != 0 ? cmp : Float.compare(hb[2], ha[2]);
                });
                java.util.List<String> hex = new java.util.ArrayList<>();
                for (int c : colors) hex.add(String.format("#%06X", c & 0xFFFFFF));
                runOnUiThread(() -> {
                    final android.widget.EditText nameInput = new android.widget.EditText(this);
                    nameInput.setHint("Marca + modelo + quantidade (ex.: Kalour Soft 72 cores)");
                    themedDialog()
                        .setTitle("🔢 Tabela de cores da foto")
                        .setMessage("Li e coletei " + hex.size() + " cores da imagem (até 800). Dê um nome a essa tabela: ela fica salva em Cores → Paletas do usuário como grade numerada estilo caixa de lápis, funciona offline, entra no backup e dá para tocar nas cores e simular misturas e sobreposições.")
                        .setView(nameInput)
                        .setPositiveButton("Salvar tabela numerada", (d, w) -> {
                            String name = nameInput.getText().toString().trim();
                            if (name.isEmpty()) name = "Minha paleta (" + hex.size() + " cores)";
                            Store.Palette savedPal;
                            synchronized (this.store) { savedPal = this.store.addPalette("👤 " + name, hex); }
                            this.chartPaletteId = savedPal.id;
                            this.chartLayers.clear();
                            this.chartWeights.clear();
                            this.colorsTopic = 2;
                            toast("Tabela \"" + name + "\" salva! Toque nas cores numeradas para simular a mistura.");
                            render();
                        })
                        .setNeutralButton("Salvar + buscar online", (d, w) -> {
                            String name = nameInput.getText().toString().trim();
                            if (name.isEmpty()) name = "Minha paleta (" + hex.size() + " cores)";
                            Store.Palette savedPal2;
                            synchronized (this.store) { savedPal2 = this.store.addPalette("👤 " + name, hex); }
                            this.chartPaletteId = savedPal2.id;
                            this.chartLayers.clear();
                            this.chartWeights.clear();
                            this.colorsTopic = 2;
                            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://www.google.com/search?q=" +
                                    android.net.Uri.encode(name + " cores lápis paleta numeração nome das cores"))));
                            render();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Não consegui processar essa foto."));
            }
        }).start();
    }

    private PerspectiveView perspectiveView;

    private void showPerspectiveTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        if (this.perspectiveView == null) this.perspectiveView = new PerspectiveView(this);
        PerspectiveView pv = this.perspectiveView;
        if (pv.getParent() != null) ((android.view.ViewGroup) pv.getParent()).removeView(pv);
        screenLayout.addView(pv, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // Funções recolhidas: botão + mostra, ✕ esconde (modelo ocupa a tela)
        LinearLayout controlsBar = new LinearLayout(this);
        controlsBar.setOrientation(0);
        controlsBar.setGravity(android.view.Gravity.END);
        Button toggleControls = chip(this.perspectiveControlsOpen ? "✕" : "＋", this.perspectiveControlsOpen);
        toggleControls.setOnClickListener(v -> { this.perspectiveControlsOpen = !this.perspectiveControlsOpen; render(); });
        controlsBar.addView(toggleControls);
        screenLayout.addView(controlsBar);
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(1);
        controls.setVisibility(this.perspectiveControlsOpen ? android.view.View.VISIBLE : android.view.View.GONE);
        if (!this.appFullscreen) controls.addView(text("Arraste o fundo = girar câmera · pinça = zoom · toque num ponto de ancoragem e arraste para posar · arraste o sol para mover a luz", 12.0f, Ui.TEXT_DIM, false));
        LinearLayout row1 = new LinearLayout(this); row1.setOrientation(0);
        String[][] adds = {{"🧊 Cubo","cubo"},{"⚪ Esfera","esfera"},{"🛢️ Cilindro","cilindro"}};
        for (String[] a : adds) {
            Button b = chip(a[0], false);
            final String type = a[1];
            b.setOnClickListener(v -> pv.addShape(type));
            row1.addView(b);
        }
        controls.addView(row1);
        LinearLayout row2 = new LinearLayout(this); row2.setOrientation(0);
        String[][] mans = {{"🧍 Homem","manequim-homem"},{"🧍‍♀️ Mulher","manequim-mulher"},{"🧒 Garoto","manequim-garoto"},{"👧 Garota","manequim-garota"}};
        for (String[] a : mans) {
            Button b = chip(a[0], false);
            final String type = a[1];
            b.setOnClickListener(v -> pv.addShape(type));
            row2.addView(b);
        }
        controls.addView(row2);
        LinearLayout rowPoses = new LinearLayout(this); rowPoses.setOrientation(0);
        String[][] poses = {{"🏃 Correndo","correndo"},{"🥊 Lutando","lutando"},{"🤸 Pulando","pulando"},{"🪑 Sentado","sentado"}};
        for (String[] a : poses) {
            Button b = chip(a[0], false);
            final String pose = a[1];
            b.setOnClickListener(v -> pv.applyPose(pose));
            rowPoses.addView(b);
        }
        controls.addView(rowPoses);
        if (!this.appFullscreen) controls.addView(text("Toque numa articulação (ponto azul) para abrir o menu de movimento nos eixos X, Y e Z — os membros se movem sem esticar. A linha laranja é a linha de ação gestual.", 12.0f, Ui.TEXT_DIM, false));
        pv.jointListener = (shape, joint) -> showJointMenu(pv, shape, joint);
        LinearLayout row3 = new LinearLayout(this); row3.setOrientation(0);
        Button guides = chip("📐 Guias: " + (pv.showGuides ? "ligadas" : "desligadas"), pv.showGuides);
        guides.setOnClickListener(v -> { pv.showGuides = !pv.showGuides; pv.invalidate(); render(); });
        row3.addView(guides);
        Button vp = chip("Pontos de fuga: " + pv.vanishingPoints, false);
        vp.setOnClickListener(v -> { pv.vanishingPoints = pv.vanishingPoints % 3 + 1; pv.invalidate(); render(); });
        row3.addView(vp);
        Button lock = chip("🔒 Travar/destravar última", false);
        lock.setOnClickListener(v -> {
            if (!pv.shapes.isEmpty()) {
                PerspectiveView.Shape3D last = pv.shapes.get(pv.shapes.size() - 1);
                last.locked = !last.locked;
                toast(last.locked ? "Travado no lugar (amarelo)." : "Destravado.");
                pv.invalidate();
            }
        });
        row3.addView(lock);
        controls.addView(row3);
        LinearLayout row4 = new LinearLayout(this); row4.setOrientation(0);
        Button bigger = chip("＋ Maior", false);
        bigger.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { PerspectiveView.Shape3D l = pv.shapes.get(pv.shapes.size()-1); l.w *= 1.15f; l.h *= 1.15f; l.d *= 1.15f; pv.invalidate(); } });
        row4.addView(bigger);
        Button smaller = chip("－ Menor", false);
        smaller.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { PerspectiveView.Shape3D l = pv.shapes.get(pv.shapes.size()-1); l.w /= 1.15f; l.h /= 1.15f; l.d /= 1.15f; pv.invalidate(); } });
        row4.addView(smaller);
        Button wider = chip("↔ Largura", false);
        wider.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.get(pv.shapes.size()-1).w *= 1.2f; pv.invalidate(); } });
        row4.addView(wider);
        Button taller = chip("↕ Altura", false);
        taller.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.get(pv.shapes.size()-1).h *= 1.2f; pv.invalidate(); } });
        row4.addView(taller);
        Button remove = chip("🗑️ Remover última", false);
        remove.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.remove(pv.shapes.size()-1); pv.invalidate(); } });
        row4.addView(remove);
        controls.addView(row4);
        LinearLayout rowLight = new LinearLayout(this); rowLight.setOrientation(0);
        Button lightToggle = chip("💡 Ponto de luz: " + (pv.showLight ? "ligado" : "desligado"), pv.showLight);
        lightToggle.setOnClickListener(v -> { pv.showLight = !pv.showLight; pv.invalidate(); render(); });
        rowLight.addView(lightToggle);
        Button lightFront = chip("☀️ Luz na frente", false);
        lightFront.setOnClickListener(v -> { pv.lightX = 0; pv.lightY = 2.2f; pv.lightZ = 3f; pv.invalidate(); });
        rowLight.addView(lightFront);
        Button lightSide = chip("🌗 Luz lateral", false);
        lightSide.setOnClickListener(v -> { pv.lightX = -3f; pv.lightY = 1.5f; pv.lightZ = 0.5f; pv.invalidate(); });
        rowLight.addView(lightSide);
        Button lightBack = chip("🌑 Contraluz", false);
        lightBack.setOnClickListener(v -> { pv.lightX = 0.5f; pv.lightY = 2.5f; pv.lightZ = -3f; pv.invalidate(); });
        rowLight.addView(lightBack);
        controls.addView(rowLight);
        if (!this.appFullscreen) controls.addView(text("💡 Arraste o sol amarelo para mover o ponto de luz — o sombreamento do corpo e das formas acompanha. Intensidade:", 12.0f, Ui.TEXT_DIM, false));
        android.widget.SeekBar intensity = new android.widget.SeekBar(this);
        intensity.setMax(200);
        intensity.setProgress((int) (pv.lightIntensity * 100));
        intensity.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar sb, int progress, boolean fromUser) {
                pv.lightIntensity = progress / 100f;
                pv.invalidate();
            }
            public void onStartTrackingTouch(android.widget.SeekBar sb) {}
            public void onStopTrackingTouch(android.widget.SeekBar sb) {}
        });
        controls.addView(intensity);
        screenLayout.addView(controls);
        this.contentFrame.addView(screenLayout);
    }

    private android.widget.PopupWindow jointPopup;

    /** Menu da articulação: janela popup embaixo, móvel (arrastar pelo título), com X para fechar. */
    private void showJointMenu(PerspectiveView pv, PerspectiveView.Shape3D shape, int joint) {
        if (this.jointPopup != null && this.jointPopup.isShowing()) this.jointPopup.dismiss();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(14));
        android.graphics.drawable.GradientDrawable bg = monoGradient(Ui.SURFACE, 26);
        box.setBackground(bg);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView title = text("⠿  🦴 " + PerspectiveView.JOINT_NAMES[joint], 16.0f, Ui.TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button reset = chip("↺ Pose inicial", false);
        reset.setOnClickListener(v -> { pv.resetJoints(shape); pv.invalidate(); });
        header.addView(reset);
        Button close = chip("✕", false);
        header.addView(close);
        box.addView(header);
        String[][] axes = {
            {"↔ Direita / Esquerda (X)", "0"},
            {"↕ Cima / Baixo (Y)", "1"},
            {"⤢ Frente / Trás (Z)", "2"}
        };
        for (String[] a : axes) {
            final int axis = Integer.parseInt(a[1]);
            box.addView(text(a[0], 13.0f, Ui.TEXT, true));
            android.widget.SeekBar bar = new android.widget.SeekBar(this);
            bar.setMax(100);
            bar.setProgress(50);
            final int[] last = {50};
            bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(android.widget.SeekBar sb, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    pv.moveJoint(shape, joint, axis, (progress - last[0]) * 0.02f);
                    last[0] = progress;
                }
                public void onStartTrackingTouch(android.widget.SeekBar sb) { last[0] = sb.getProgress(); }
                public void onStopTrackingTouch(android.widget.SeekBar sb) { sb.setProgress(50); last[0] = 50; }
            });
            box.addView(bar);
        }
        box.addView(text("Arraste pelo título para deixar a janela onde quiser. Toque no ✕ para fechar.", 11.0f, Ui.TEXT_DIM, false));
        int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
        android.widget.PopupWindow popup = new android.widget.PopupWindow(
            box, width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, false);
        popup.setOutsideTouchable(false);
        close.setOnClickListener(v -> popup.dismiss());
        // arrastar a janela pelo cabeçalho
        final float[] drag = new float[4];
        header.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - drag[0]);
                    int dy = (int) (e.getRawY() - drag[1]);
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    popup.update((int) drag[2] + dx, (int) drag[3] + dy, -1, -1);
                    drag[2] += dx; drag[3] += dy;
                    break;
            }
            return true;
        });
        int xOff = (getResources().getDisplayMetrics().widthPixels - width) / 2;
        int yOff = (int) (getResources().getDisplayMetrics().heightPixels * 0.55f);
        drag[2] = xOff;
        drag[3] = yOff;
        popup.showAtLocation(this.contentFrame, android.view.Gravity.TOP | android.view.Gravity.START, xOff, yOff);
        this.jointPopup = popup;
    }

    private void showInspirationTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(dp(16), dp(16), dp(16), dp(32));
        content.addView(text("💡  Inspiração", 24.0f, Ui.TEXT, true));
        content.addView(text("Digite um tópico e receba sugestões de busca como norte para procurar imagens nas suas redes sociais e sites (aba Perfil) e baixar as que quiser.", 14.0f, Ui.TEXT_DIM, false));
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Ex.: poses de luta, armaduras, floresta mágica...");
        input.setText(this.inspirationTopic);
        input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Ui.TEXT_DIM);
        content.addView(input);
        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(1);
        Button search = bigButton("Buscar inspiração", true);
        search.setOnClickListener(v -> {
            String topic = input.getText().toString().trim();
            if (topic.isEmpty()) { toast("Digite um tópico primeiro."); return; }
            this.inspirationTopic = topic;
            results.removeAllViews();
            String[] ideas = {topic + " referência desenho", topic + " concept art", topic + " pose referência",
                topic + " character design", topic + " anatomia estudo", topic + " paleta de cores",
                topic + " manga referência", topic + " ilustração detalhada"};
            results.addView(text("Sugestões para \"" + topic + "\":", 16.0f, Ui.TEXT, true));
            for (String idea : ideas) {
                Button b = chip("🔍 " + idea, false);
                b.setOnClickListener(v2 -> {
                    String q = android.net.Uri.encode(idea);
                    openUrl("https://www.pinterest.com/search/pins/?q=" + q);
                });
                results.addView(b);
            }
            Button google = chip("🌐 Buscar no Google Imagens", false);
            google.setOnClickListener(v2 -> openUrl(
                "https://www.google.com/search?tbm=isch&q=" + android.net.Uri.encode(topic)));
            results.addView(google);
        });
        content.addView(search);
        content.addView(results);
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
    }

    private final java.util.List<Integer> mixSelection = new java.util.ArrayList<>();

    /**
     * Busca online a paleta do kit em sites do fabricante e de vendas:
     * traz quantidade, tons (hex encontrados nas páginas) e nomes/numerações
     * citados, e oferece salvar na roda de cores (offline depois de salvo).
     */
    private void searchPaletteOnline(String brand, String model, String qty, LinearLayout results) {
        if (brand.isEmpty()) { toast("Digite a marca primeiro."); return; }
        results.removeAllViews();
        results.addView(text("Buscando online em sites do fabricante e de vendas...", 13.0f, Ui.TEXT_DIM, false));
        final String kitName = (brand + " " + model + " " + qty + " cores").trim();
        new Thread(() -> {
            java.util.LinkedHashSet<String> hexes = new java.util.LinkedHashSet<>();
            java.util.List<String> snippets = new java.util.ArrayList<>();
            String[] queries = {
                brand + " " + model + " " + qty + " cores tabela de cores numeração",
                brand + " " + model + " color chart " + qty + " colors names",
                brand + " " + model + " " + qty + " cores comprar paleta"
            };
            for (String q : queries) {
                try {
                    String url = "https://html.duckduckgo.com/html/?q=" + java.net.URLEncoder.encode(q, "UTF-8");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) VictorCria");
                    StringBuilder sb = new StringBuilder();
                    try (java.io.BufferedReader r = new java.io.BufferedReader(
                            new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = r.readLine()) != null) sb.append(line).append('\n');
                    }
                    String html = sb.toString();
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[0-9A-Fa-f]{6}").matcher(html);
                    while (m.find() && hexes.size() < 120) {
                        String h = m.group().toUpperCase(java.util.Locale.ROOT);
                        if (!h.equals("#FFFFFF") && !h.equals("#000000")) hexes.add(h);
                    }
                    java.util.regex.Matcher sm = java.util.regex.Pattern
                        .compile("class=\"result__snippet\"[^>]*>(.*?)</a>", java.util.regex.Pattern.DOTALL).matcher(html);
                    while (sm.find() && snippets.size() < 6) {
                        String t = sm.group(1).replaceAll("<[^>]+>", "").trim();
                        if (!t.isEmpty()) snippets.add(t);
                    }
                } catch (Exception ignored) { }
            }
            runOnUiThread(() -> {
                results.removeAllViews();
                if (!snippets.isEmpty()) {
                    results.addView(text("Informações encontradas online:", 13.0f, Ui.TEXT, true));
                    for (String t : snippets) results.addView(text("• " + t, 12.0f, Ui.TEXT_DIM, false));
                }
                if (hexes.isEmpty()) {
                    results.addView(text("Não encontrei os tons exatos nas páginas. Abrindo a busca para você conferir no fabricante/loja:", 13.0f, Ui.TEXT_DIM, false));
                    Button open = chip("🌐 Abrir busca online", false);
                    open.setOnClickListener(v -> startActivity(new android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://www.google.com/search?q=" +
                            android.net.Uri.encode(kitName + " tabela de cores numeração fabricante")))));
                    results.addView(open);
                    return;
                }
                final String[] colors = hexes.toArray(new String[0]);
                results.addView(text(colors.length + " tons encontrados online para " + kitName + ":", 13.0f, Ui.TEXT, true));
                results.addView(colorSwatches(colors));
                Button save = chip("➕ Salvar " + kitName + " na roda de cores (offline)", true);
                save.setOnClickListener(v -> {
                    synchronized (this.store) {
                        this.store.addPalette(kitName, java.util.Arrays.asList(colors));
                    }
                    toast(kitName + " salvo! Agora funciona offline.");
                    render();
                });
                results.addView(save);
                Button open = chip("🌐 Conferir no fabricante/loja", false);
                open.setOnClickListener(v -> startActivity(new android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://www.google.com/search?q=" +
                        android.net.Uri.encode(kitName + " tabela de cores numeração fabricante")))));
                results.addView(open);
            });
        }).start();
    }


    /**
     * Tabela gerada de 800 cores ordenada por famílias de tons:
     * 39 colunas de matiz (vermelhos, laranjas, amarelos, verdes, azuis,
     * roxos, rosas...) + 1 coluna de neutros (branco→preto), 20 tons por
     * coluna descendo do claro/pastel ao escuro/saturado. A referência do
     * Victor tinha 240; aqui completamos até 800 mantendo a disposição
     * em colunas por família, como na tabela impressa.
     */
    private java.util.List<Integer> generatedChart800() {
        if (this.chartGenerated800 != null) return this.chartGenerated800;
        java.util.List<Integer> out = new java.util.ArrayList<>(800);
        for (int h = 0; h < 39; h++) {
            float hue = h * (360f / 39f);
            for (int j = 0; j < 20; j++) {
                float t = j / 19f;
                float val = 0.98f - 0.73f * t;   // claro -> escuro
                float sat = 0.15f + 0.85f * t;   // pastel -> saturado
                out.add(Color.HSVToColor(new float[]{hue, sat, val}));
            }
        }
        for (int j = 0; j < 20; j++) {
            float val = 1f - (j / 19f);
            out.add(Color.HSVToColor(new float[]{0f, 0f, val}));
        }
        this.chartGenerated800 = out;
        return out;
    }

    /** Ordena cores por família de tom (matiz) e, dentro dela, claro→escuro; neutros por último. */
    private java.util.List<Integer> sortByToneFamily(java.util.List<Integer> colors) {
        java.util.List<Integer> out = new java.util.ArrayList<>(colors);
        out.sort((a, b) -> {
            float[] ha = new float[3], hb = new float[3];
            Color.colorToHSV(a, ha);
            Color.colorToHSV(b, hb);
            boolean na = ha[1] < 0.12f, nb = hb[1] < 0.12f;
            if (na != nb) return na ? 1 : -1;
            if (!na) {
                int famA = (int) (ha[0] / (360f / 39f)), famB = (int) (hb[0] / (360f / 39f));
                if (famA != famB) return Integer.compare(famA, famB);
            }
            return Float.compare(hb[2], ha[2]); // claro -> escuro
        });
        return out;
    }

    private java.util.List<Integer> chartSourceColors() {
        if (this.chartPaletteId != null && !this.chartPaletteId.equals("__800")) {
            synchronized (this.store) {
                for (Store.Palette pal : this.store.palettes) {
                    if (pal.id != null && pal.id.equals(this.chartPaletteId)) {
                        java.util.List<Integer> out = new java.util.ArrayList<>();
                        for (String c : pal.colors) {
                            try { out.add(Color.parseColor(c)); } catch (Exception ignored) { }
                            if (out.size() >= 800) break;
                        }
                        if (!out.isEmpty()) return sortByToneFamily(out);
                        break;
                    }
                }
            }
            // paleta sumiu (excluída/restaurada sem ela): volta pra tabela
            // 800 SEM carregar as camadas, que apontariam p/ cores erradas
            this.chartPaletteId = null;
            this.chartLayers.clear();
            this.chartWeights.clear();
        }
        return new java.util.ArrayList<>(generatedChart800());
    }

    /** Tabela numerada + simulador de mistura/sobreposição (Paletas do usuário). */
    private void addColorChartSection(LinearLayout parent) {
        this.chartColors = chartSourceColors();
        // poda camadas que não existem mais na fonte atual
        for (int i = this.chartLayers.size() - 1; i >= 0; i--) {
            if (this.chartLayers.get(i) < 0 || this.chartLayers.get(i) >= this.chartColors.size()) {
                this.chartLayers.remove(i);
                if (i < this.chartWeights.size()) this.chartWeights.remove(i);
            }
        }
        while (this.chartWeights.size() < this.chartLayers.size()) this.chartWeights.add(100);

        TextView title = text("🔢 Tabela numerada e simulador de mistura", 18.0f, Ui.TEXT, true);
        title.setPadding(0, dp(22), 0, dp(4));
        parent.addView(title);
        parent.addView(text("Grade estilo tabela de caixa de lápis, ordenada por famílias de tons: cada coluna é uma família (vermelhos, laranjas, amarelos, verdes, azuis, roxos, rosas e neutros no fim), com os tons descendo do claro ao escuro e a numeração descendo por cada coluna. Toque nas cores para montar as camadas da mistura — o selo mostra a ordem de sobreposição. Role a grade para o lado para ver todas as famílias.", 13.0f, Ui.TEXT_DIM, false));

        // fonte da tabela: gerada 800 ou uma paleta do usuário
        HorizontalScrollView srcScroll = new ElasticHorizontalScrollView(this);
        srcScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout srcRow = new LinearLayout(this);
        srcRow.setOrientation(0);
        srcRow.setPadding(0, dp(8), 0, dp(8));
        boolean generated = this.chartPaletteId == null || this.chartPaletteId.equals("__800");
        Button genBtn = chip("Tabela 800 cores", generated);
        genBtn.setOnClickListener(v -> {
            if (generated) return; // re-tocar a fonte atual não apaga a seleção
            this.chartPaletteId = "__800";
            this.chartLayers.clear();
            this.chartWeights.clear();
            renderPreservingScroll();
        });
        LinearLayout.LayoutParams genLp = new LinearLayout.LayoutParams(-2, dp(38));
        genLp.rightMargin = dp(6);
        genBtn.setLayoutParams(genLp);
        srcRow.addView(genBtn);
        synchronized (this.store) {
            for (Store.Palette pal : this.store.palettes) {
                if (pal.name == null || !pal.name.startsWith("👤")) continue;
                final String pid = pal.id;
                String label = pal.name.replace("👤 ", "") + " (" + Math.min(800, pal.colors.size()) + ")";
                Button b = chip(label, pid != null && pid.equals(this.chartPaletteId));
                b.setOnClickListener(v -> {
                    if (pid != null && pid.equals(this.chartPaletteId)) return;
                    this.chartPaletteId = pid;
                    this.chartLayers.clear();
                    this.chartWeights.clear();
                    renderPreservingScroll();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(38));
                lp.rightMargin = dp(6);
                b.setLayoutParams(lp);
                srcRow.addView(b);
            }
        }
        srcScroll.addView(srcRow);
        parent.addView(srcScroll);

        if (generated) {
            boolean alreadySaved = false;
            synchronized (this.store) {
                for (Store.Palette pal : this.store.palettes) {
                    if ("👤 Tabela 800 cores".equals(pal.name)) { alreadySaved = true; break; }
                }
            }
            if (!alreadySaved) {
                Button saveTable = chip("💾 Salvar tabela 800 como paleta (entra no backup)", false);
                saveTable.setOnClickListener(v -> {
                    java.util.List<String> hex = new java.util.ArrayList<>();
                    for (int c : generatedChart800()) hex.add(hexOf(c));
                    Store.Palette saved;
                    synchronized (this.store) { saved = this.store.addPalette("👤 Tabela 800 cores", hex); }
                    this.chartPaletteId = saved.id;
                    toast("Tabela 800 salva em Paletas do usuário! Offline e no backup.");
                    renderPreservingScroll();
                });
                parent.addView(saveTable);
            }
        }

        // grade numerada por famílias: cada COLUNA é uma família de tom
        // (vermelhos, amarelos, azuis... neutros), tons descendo claro→escuro,
        // como na tabela impressa. Tabela 800 = 40 colunas x 20; rola na
        // horizontal dentro da janela (não empurra o simulador pra longe).
        int cols = Math.max(1, (int) Math.ceil(this.chartColors.size() / 20.0));
        int[] colorArr = new int[this.chartColors.size()];
        for (int i = 0; i < colorArr.length; i++) colorArr[i] = this.chartColors.get(i);
        this.chartView = new ColorChartView(this);
        this.chartView.setCellWidthPx(dp(58));
        this.chartView.setChart(colorArr, this.chartLayers, cols, dp(21), dp(11),
                Ui.TEXT, Ui.SELECT, Color.BLACK);
        this.chartView.setListener(index -> toggleChartLayer(index));
        final HorizontalScrollView gridScroll = new ElasticHorizontalScrollView(this);
        gridScroll.setBackground(roundedBg(Ui.SURFACE, 16));
        gridScroll.setPadding(dp(8), dp(8), dp(8), dp(8));
        gridScroll.addView(this.chartView, new FrameLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(-1, dp(436));
        gridLp.topMargin = dp(6);
        gridScroll.setLayoutParams(gridLp);
        gridScroll.post(() -> gridScroll.scrollTo(this.chartGridScrollX, 0));
        gridScroll.setOnScrollChangeListener((v, x, y, ox, oy) -> this.chartGridScrollX = x);
        parent.addView(gridScroll);
        parent.addView(text(this.chartColors.size() + " cores · toque numa cor para adicionar/remover da mistura. O número identifica a cor na tabela.", 12.0f, Ui.TEXT_DIM, false));

        // camadas selecionadas (ordem + intensidade)
        TextView layersTitle = text("🎚️ Camadas da mistura (ordem de sobreposição)", 15.0f, Ui.TEXT, true);
        layersTitle.setPadding(0, dp(14), 0, dp(4));
        parent.addView(layersTitle);
        this.chartLayersBox = new LinearLayout(this);
        this.chartLayersBox.setOrientation(1);
        parent.addView(this.chartLayersBox);

        // controles gráficos aplicados à prévia/resultado
        TextView adjTitle = text("🎛️ Ajustes da prévia", 15.0f, Ui.TEXT, true);
        adjTitle.setPadding(0, dp(14), 0, dp(2));
        parent.addView(adjTitle);
        parent.addView(chartSliderRow("Contraste", -50, 50, this.chartContrast,
                v -> { this.chartContrast = v; updateChartResult(); }));
        parent.addView(chartSliderRow("Brilho", -50, 50, this.chartBrightness,
                v -> { this.chartBrightness = v; updateChartResult(); }));
        parent.addView(chartSliderRow("Saturação", -100, 100, this.chartSaturation,
                v -> { this.chartSaturation = v; updateChartResult(); }));
        Button resetAdj = chip("Zerar ajustes", false);
        resetAdj.setOnClickListener(v -> {
            this.chartContrast = 0;
            this.chartBrightness = 0;
            this.chartSaturation = 0;
            renderPreservingScroll();
        });
        parent.addView(resetAdj);

        TextView resultTitle = text("🧪 Resultado da simulação", 15.0f, Ui.TEXT, true);
        resultTitle.setPadding(0, dp(14), 0, dp(4));
        parent.addView(resultTitle);
        this.chartResultBox = new LinearLayout(this);
        this.chartResultBox.setOrientation(1);
        parent.addView(this.chartResultBox);

        updateChartLayers();
        updateChartResult();
    }

    private LinearLayout chartSliderRow(String label, int min, int max, int value,
                                        java.util.function.IntConsumer onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setGravity(16);
        TextView name = text(label, 13.0f, Ui.TEXT, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(dp(92), -2));
        row.addView(name);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        final TextView val = text((value > 0 ? "+" : "") + value, 13.0f, Ui.TEXT_DIM, true);
        val.setLayoutParams(new LinearLayout.LayoutParams(dp(44), -2));
        val.setGravity(5);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int v = min + progress;
                val.setText((v > 0 ? "+" : "") + v);
                onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.addView(val);
        return row;
    }

    private void toggleChartLayer(int index) {
        int pos = this.chartLayers.indexOf(index);
        if (pos >= 0) {
            this.chartLayers.remove(pos);
            if (pos < this.chartWeights.size()) this.chartWeights.remove(pos);
        } else {
            this.chartLayers.add(index);
            this.chartWeights.add(100);
        }
        if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
        updateChartLayers();
        updateChartResult();
    }

    private void updateChartLayers() {
        if (this.chartLayersBox == null) return;
        this.chartLayersBox.removeAllViews();
        if (this.chartLayers.isEmpty()) {
            this.chartLayersBox.addView(text("Nenhuma cor selecionada. Toque nas cores da grade acima: a primeira que tocar é a primeira camada (embaixo), as próximas vão por cima.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(0);
        Button invert = chip("⇅ Inverter ordem", false);
        invert.setOnClickListener(v -> {
            java.util.Collections.reverse(this.chartLayers);
            java.util.Collections.reverse(this.chartWeights);
            if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
            updateChartLayers();
            updateChartResult();
        });
        actions.addView(invert);
        Button clear = chip("Limpar seleção", false);
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(-2, dp(38));
        clearLp.leftMargin = dp(6);
        clear.setLayoutParams(clearLp);
        clear.setOnClickListener(v -> {
            this.chartLayers.clear();
            this.chartWeights.clear();
            if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
            updateChartLayers();
            updateChartResult();
        });
        actions.addView(clear);
        this.chartLayersBox.addView(actions);

        for (int i = 0; i < this.chartLayers.size(); i++) {
            final int layerPos = i;
            int colorIndex = this.chartLayers.get(i);
            int color = this.chartColors.get(colorIndex);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(1);
            card.setBackground(roundedBg(Ui.SURFACE, 14));
            card.setPadding(dp(10), dp(8), dp(10), dp(8));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = dp(6);
            card.setLayoutParams(cardLp);
            LinearLayout head = new LinearLayout(this);
            head.setOrientation(0);
            head.setGravity(16);
            View sw = new View(this);
            sw.setBackground(roundedBg(color, 6));
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(34), dp(24));
            swLp.rightMargin = dp(8);
            sw.setLayoutParams(swLp);
            head.addView(sw);
            String layerLabel = (i + 1) + "ª camada · nº "
                    + String.format(java.util.Locale.ROOT, "%03d", colorIndex + 1)
                    + " · " + hexOf(color) + (i == 0 ? " (embaixo)" : i == this.chartLayers.size() - 1 ? " (por cima)" : "");
            head.addView(text(layerLabel, 13.0f, Ui.TEXT, true),
                    new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button up = chip("↑", false);
            up.setEnabled(i > 0);
            up.setAlpha(i > 0 ? 1f : 0.4f);
            up.setOnClickListener(v -> moveChartLayer(layerPos, -1));
            head.addView(up);
            Button down = chip("↓", false);
            down.setEnabled(i < this.chartLayers.size() - 1);
            down.setAlpha(i < this.chartLayers.size() - 1 ? 1f : 0.4f);
            LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(-2, dp(38));
            downLp.leftMargin = dp(4);
            down.setLayoutParams(downLp);
            down.setOnClickListener(v -> moveChartLayer(layerPos, 1));
            head.addView(down);
            Button remove = chip("✕", false);
            LinearLayout.LayoutParams remLp = new LinearLayout.LayoutParams(-2, dp(38));
            remLp.leftMargin = dp(4);
            remove.setLayoutParams(remLp);
            remove.setOnClickListener(v -> toggleChartLayer(colorIndex));
            head.addView(remove);
            card.addView(head);
            int weight = layerPos < this.chartWeights.size() ? this.chartWeights.get(layerPos) : 100;
            card.addView(chartSliderRow("Intensidade", 10, 200, weight, v -> {
                if (layerPos < this.chartWeights.size()) this.chartWeights.set(layerPos, v);
                updateChartResult();
            }));
            this.chartLayersBox.addView(card);
        }
    }

    private void moveChartLayer(int pos, int delta) {
        int target = pos + delta;
        if (target < 0 || target >= this.chartLayers.size()) return;
        java.util.Collections.swap(this.chartLayers, pos, target);
        if (pos < this.chartWeights.size() && target < this.chartWeights.size()) {
            java.util.Collections.swap(this.chartWeights, pos, target);
        }
        if (this.chartView != null) this.chartView.refreshSelection(this.chartLayers);
        updateChartLayers();
        updateChartResult();
    }

    /** Aplica contraste/brilho/saturação dos deslizadores a uma cor da prévia. */
    private int applyChartAdjust(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(0f, Math.min(1f, hsv[1] * (1f + this.chartSaturation / 100f)));
        hsv[2] = Math.max(0f, Math.min(1f, hsv[2] * (1f + this.chartBrightness / 100f)));
        int adjusted = Color.HSVToColor(hsv);
        float factor = (100f + this.chartContrast) / 100f;
        int r = Math.max(0, Math.min(255, Math.round((Color.red(adjusted) - 128) * factor + 128)));
        int g = Math.max(0, Math.min(255, Math.round((Color.green(adjusted) - 128) * factor + 128)));
        int b = Math.max(0, Math.min(255, Math.round((Color.blue(adjusted) - 128) * factor + 128)));
        return Color.rgb(r, g, b);
    }

    /** Soma de pigmento das camadas, pesada pela intensidade de cada uma. */
    private int chartPigmentColor() {
        int n = this.chartLayers.size();
        int[] cols = new int[n];
        float[] weights = new float[n];
        for (int i = 0; i < n; i++) {
            cols[i] = this.chartColors.get(this.chartLayers.get(i));
            weights[i] = (i < this.chartWeights.size() ? this.chartWeights.get(i) : 100) / 100f;
        }
        return Color.parseColor(BrandColors.mix(cols, weights));
    }

    /** Sobreposição sequencial sobre papel branco: a ordem importa,
     *  camada de cima domina mais; intensidade vira força da camada. */
    private int chartOverlayColor() {
        int current = Color.WHITE;
        for (int i = 0; i < this.chartLayers.size(); i++) {
            int layer = this.chartColors.get(this.chartLayers.get(i));
            float intensity = (i < this.chartWeights.size() ? this.chartWeights.get(i) : 100) / 100f;
            float alpha = Math.max(0.08f, Math.min(0.92f, 0.18f + 0.62f * intensity));
            current = Color.parseColor(BrandColors.mix(
                    new int[]{current, layer}, new float[]{1f - alpha, alpha}));
        }
        return current;
    }

    private LinearLayout chartResultCard(String label, int rawColor) {
        int adjusted = applyChartAdjust(rawColor);
        final String hex = hexOf(adjusted);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setBackground(roundedBg(Ui.SURFACE, 14));
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        cardLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        card.setLayoutParams(cardLp);
        View swatch = new View(this);
        swatch.setBackground(roundedBg(adjusted, 10));
        swatch.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(64)));
        card.addView(swatch);
        TextView hexView = text(hex, 15.0f, Ui.TEXT, true);
        hexView.setPadding(0, dp(6), 0, 0);
        card.addView(hexView);
        card.addView(text(label, 12.0f, Ui.TEXT, true));
        if (adjusted != rawColor) {
            card.addView(text("sem ajustes: " + hexOf(rawColor), 11.0f, Ui.TEXT_DIM, false));
        }
        card.setOnClickListener(v -> copyToClipboard("Cor", hex));
        return card;
    }

    private void updateChartResult() {
        if (this.chartResultBox == null) return;
        this.chartResultBox.removeAllViews();
        if (this.chartLayers.isEmpty()) {
            this.chartResultBox.addView(text("Selecione uma ou várias cores na grade para simular a mistura, a sobreposição na ordem das camadas e o efeito dos ajustes.", 13.0f, Ui.TEXT_DIM, false));
            return;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.addView(chartResultCard("Soma de pigmento (mistura)", chartPigmentColor()));
        row.addView(chartResultCard("Sobreposição na ordem (camadas no papel)", chartOverlayColor()));
        this.chartResultBox.addView(row);
        StringBuilder recipe = new StringBuilder("Receita: ");
        for (int i = 0; i < this.chartLayers.size(); i++) {
            if (i > 0) recipe.append(" → ");
            recipe.append("nº ").append(String.format(java.util.Locale.ROOT, "%03d", this.chartLayers.get(i) + 1));
            int w = i < this.chartWeights.size() ? this.chartWeights.get(i) : 100;
            if (w != 100) recipe.append(" (").append(w).append("%)");
        }
        recipe.append(". Toque num quadro para copiar o HEX já com os ajustes aplicados.");
        this.chartResultBox.addView(text(recipe.toString(), 12.0f, Ui.TEXT_DIM, false));
        Button save = chip("💾 Salvar resultado como paleta (entra no backup)", true);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-2, dp(38));
        saveLp.topMargin = dp(8);
        save.setLayoutParams(saveLp);
        save.setOnClickListener(v -> saveChartResult());
        this.chartResultBox.addView(save);
    }

    private void saveChartResult() {
        if (this.chartLayers.isEmpty()) return;
        String overlayHex = hexOf(applyChartAdjust(chartOverlayColor()));
        String pigmentHex = hexOf(applyChartAdjust(chartPigmentColor()));
        java.util.List<String> colors = new java.util.ArrayList<>();
        colors.add(overlayHex);
        if (!pigmentHex.equals(overlayHex)) colors.add(pigmentHex);
        StringBuilder name = new StringBuilder("👤 Mistura ");
        for (int i = 0; i < this.chartLayers.size() && i < 4; i++) {
            if (i > 0) name.append("+");
            name.append("nº").append(String.format(java.util.Locale.ROOT, "%03d", this.chartLayers.get(i) + 1));
        }
        if (this.chartLayers.size() > 4) name.append("+…");
        synchronized (this.store) { this.store.addPalette(name.toString(), colors); }
        toast("Resultado salvo em Paletas do usuário! Offline e no backup.");
        renderPreservingScroll();
    }

    private void addBrandAndMixSection(LinearLayout content) {
        boolean showBrand = this.colorsTopic == -1 || this.colorsTopic == 3;
        boolean showMix = this.colorsTopic == -1 || this.colorsTopic == 4;
        if (showBrand) {
        TextView title = text("✏️  Cores do meu material", 20.0f, Ui.TEXT, true);
        title.setPadding(0, dp(26), 0, dp(6));
        content.addView(title);
        content.addView(text("Pesquise a marca dos seus lápis/marcadores/tintas, adicione o kit à sua roda de cores (fica salvo com nome da marca e quantidade) e use Mesclar para descobrir a cor e o tom que surgem da mistura.", 13.0f, Ui.TEXT_DIM, false));
        final android.widget.EditText brandInput = new android.widget.EditText(this);
        brandInput.setHint("Marca do material (ex.: Kalour, Faber-Castell...)");
        brandInput.setTextColor(Ui.TEXT);
        brandInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(brandInput);
        final android.widget.EditText modelInput = new android.widget.EditText(this);
        modelInput.setHint("Modelo/linha (ex.: Soft Touch, EcoLápis, Aquarelável...)");
        modelInput.setTextColor(Ui.TEXT);
        modelInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(modelInput);
        final android.widget.EditText qtyInput = new android.widget.EditText(this);
        qtyInput.setHint("Quantidade de cores do kit (ex.: 72)");
        qtyInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        qtyInput.setTextColor(Ui.TEXT);
        qtyInput.setHintTextColor(Ui.TEXT_DIM);
        content.addView(qtyInput);
        final LinearLayout brandResults = new LinearLayout(this);
        brandResults.setOrientation(1);
        Button brandSearch = chip("🔍 Buscar paleta da marca", true);
        brandSearch.setOnClickListener(v -> {
            String q = brandInput.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            brandResults.removeAllViews();
            boolean found = false;
            for (java.util.Map.Entry<String, String[]> e : BrandColors.KITS.entrySet()) {
                if (!q.isEmpty() && !e.getKey().toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
                found = true;
                final String kitName = e.getKey();
                final String[] colors = e.getValue();
                Button add = chip("➕ Adicionar " + kitName + " à roda de cores", false);
                add.setOnClickListener(v2 -> {
                    synchronized (this.store) {
                        this.store.addPalette(kitName, java.util.Arrays.asList(colors));
                    }
                    toast(kitName + " salvo na sua roda de cores!");
                    render();
                });
                brandResults.addView(add);
                brandResults.addView(colorSwatches(colors));
            }
            if (!found) {
                brandResults.addView(text("Marca não encontrada na lista. Buscar online:", 13.0f, Ui.TEXT_DIM, false));
                Button online = chip("🌐 Buscar paleta online", false);
                online.setOnClickListener(v2 -> {
                    String query = (brandInput.getText().toString().trim() + " " +
                        modelInput.getText().toString().trim() + " " +
                        qtyInput.getText().toString().trim() + " cores lápis paleta numeração").trim();
                    startActivity(new android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://www.google.com/search?q=" + android.net.Uri.encode(query))));
                });
                brandResults.addView(online);
            }
        });
        content.addView(brandSearch);
        Button onlinePalette = chip("🌐 Buscar paleta online (fabricante/lojas)", false);
        onlinePalette.setOnClickListener(v -> searchPaletteOnline(
            brandInput.getText().toString().trim(),
            modelInput.getText().toString().trim(),
            qtyInput.getText().toString().trim(), brandResults));
        content.addView(onlinePalette);
        Button photoBtn = chip("📷 Fotografar meu material (caixa de lápis etc.)", false);
        photoBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(Intent.createChooser(intent, "Fotografar ou escolher foto do material"), REQ_PHOTO_MATERIAL);
        });
        content.addView(photoBtn);
        content.addView(text("Fotografe a caixa ou os lápis enfileirados: o app extrai as cores da foto, busca online as informações do kit (nome/numeração dos lápis) e gera sua roda de cores funcional, salva e utilizável offline.", 13.0f, Ui.TEXT_DIM, false));
        content.addView(brandResults);
        }
        if (!showMix) return;
        // Mesclar: selecionar cores dos kits salvos e ver o resultado
        TextView mixTitle = text("🧪  Mesclar", 18.0f, Ui.TEXT, true);
        mixTitle.setPadding(0, dp(20), 0, dp(6));
        content.addView(mixTitle);
        content.addView(text("Toque nas cores do seu material para selecionar (toque de novo para tirar). O resultado mostra a nova cor, o tom, e sugestões de ordem e intensidade.", 13.0f, Ui.TEXT_DIM, false));
        final LinearLayout mixResult = new LinearLayout(this);
        mixResult.setOrientation(1);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        java.util.List<String> allColors = new java.util.ArrayList<>();
        synchronized (this.store) {
            for (Store.Palette pal : this.store.palettes) {
                // paletas do usuário (tabela 800/foto/mistura) ficam no
                // simulador; aqui só material, senão viram centenas de botões
                if (pal.name != null && pal.name.startsWith("👤")) continue;
                for (String c : pal.colors) {
                    if (allColors.size() >= 240) break;
                    try {
                        int parsed = android.graphics.Color.parseColor(c);
                        if (seen.add(parsed)) allColors.add(c);
                    } catch (Exception ignored) { }
                }
            }
        }
        this.mixSelection.retainAll(seen);
        if (allColors.isEmpty()) {
            content.addView(text("Adicione um kit de marca acima para começar a mesclar.", 13.0f, Ui.TEXT_DIM, false));
        } else {
            content.addView(mixSwatches(allColors.toArray(new String[0]), mixResult));
        }
        content.addView(mixResult);
    }

    private LinearLayout colorSwatches(String[] colors) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setPadding(0, dp(4), 0, dp(10));
        for (String c : colors) {
            View sw = new View(this);
            try { sw.setBackgroundColor(android.graphics.Color.parseColor(c)); } catch (Exception ignored) { }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(22));
            lp.rightMargin = dp(3);
            sw.setLayoutParams(lp);
            row.addView(sw);
        }
        return row;
    }

    private LinearLayout mixSwatches(String[] colors, LinearLayout mixResult) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(1);
        LinearLayout row = null;
        int availDp = (isWide() && this.colorsTopic == -1)
                ? (screenWidthDp() - 60) / 2 : screenWidthDp() - 32;
        int perRow = Math.max(4, Math.min(8, availDp / 42));
        for (int i = 0; i < colors.length; i++) {
            if (i % perRow == 0) { row = new LinearLayout(this); row.setOrientation(0); wrap.addView(row); }
            final int colorInt;
            try { colorInt = android.graphics.Color.parseColor(colors[i]); } catch (Exception e) { continue; }
            Button sw = new Button(this);
            sw.setText(this.mixSelection.contains(colorInt) ? "✓" : "");
            double lum = (0.299 * Color.red(colorInt) + 0.587 * Color.green(colorInt)
                    + 0.114 * Color.blue(colorInt)) / 255.0;
            sw.setTextColor(lum > 0.6 ? Color.BLACK : Color.WHITE);
            sw.setBackgroundColor(colorInt);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(38), dp(38));
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            sw.setLayoutParams(lp);
            sw.setOnClickListener(v -> {
                if (this.mixSelection.contains(colorInt)) {
                    this.mixSelection.remove((Integer) colorInt);
                    sw.setText("");
                } else {
                    this.mixSelection.add(colorInt);
                    sw.setText("✓");
                }
                updateMixResult(mixResult);
            });
            row.addView(sw);
        }
        updateMixResult(mixResult);
        return wrap;
    }

    private void updateMixResult(LinearLayout mixResult) {
        mixResult.removeAllViews();
        if (this.mixSelection.size() >= 2) {
            int[] cols = new int[this.mixSelection.size()];
            for (int i = 0; i < cols.length; i++) cols[i] = this.mixSelection.get(i);
            float[] heavyFirst = new float[cols.length];
            float[] heavyLast = new float[cols.length];
            for (int i = 0; i < cols.length; i++) { heavyFirst[i] = i == 0 ? 2f : 1f; heavyLast[i] = i == cols.length - 1 ? 2f : 1f; }
            TextView mixCardsTitle = text("🧪 Quatro possibilidades desta mistura", 15.0f, Ui.TEXT, true);
            mixCardsTitle.setPadding(0, dp(10), 0, dp(6));
            mixResult.addView(mixCardsTitle);
            LinearLayout mixRow1 = new LinearLayout(this);
            mixRow1.setOrientation(0);
            mixRow1.addView(harmonyMixCard("Todas · partes iguais", cols, null));
            mixRow1.addView(harmonyMixCard("Primeira dobrada", cols, heavyFirst));
            mixResult.addView(mixRow1);
            LinearLayout mixRow2 = new LinearLayout(this);
            mixRow2.setOrientation(0);
            mixRow2.addView(harmonyMixCard("Última dobrada", cols, heavyLast));
            if (cols.length >= 3) {
                mixRow2.addView(harmonyMixCard("Primeira + última",
                        new int[]{cols[0], cols[cols.length - 1]}, null));
            } else {
                mixRow2.addView(harmonyMixCard("Primeira triplicada", cols, new float[]{3f, 1f}));
            }
            mixResult.addView(mixRow2);
            mixResult.addView(text("Cada quadro mostra quais cores do seu material foram combinadas; toque num quadro para copiar o HEX. Ordem e intensidade: aplique primeiro a cor mais clara e intensifique com a mais escura por cima. Camadas leves e repetidas dão tom mais limpo que uma camada forte.", 13.0f, Ui.TEXT_DIM, false));
            Button clear = chip("Limpar seleção", false);
            clear.setOnClickListener(v -> { this.mixSelection.clear(); renderPreservingScroll(); });
            mixResult.addView(clear);
        } else if (this.mixSelection.size() == 1) {
            mixResult.addView(text("Selecione pelo menos mais uma cor para ver a mistura.", 13.0f, Ui.TEXT_DIM, false));
        }
    }

    private void showHelpTab() {
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(dp(16), dp(16), dp(16), dp(32));
        String[][] sections = {
            {"🎨 O que é o VICTOR CRIA", "Seu estúdio de referências de desenho no celular. Funciona quase todo OFFLINE: imagens, pastas, prancheta, livros, cores e perfil ficam salvos no aparelho. Internet só para aulas do YouTube, baixar do Pinterest/redes sociais e verificar atualização."},
            {"🖼️ Aba Imagens", "Todas as suas imagens juntas. Toque para abrir em tela cheia com zoom; no visualizador, deslize o dedo para o lado para passar para a próxima ou anterior (na ordem da grade, também dentro das pastas) — com zoom, arrastar move a imagem. Segure para selecionar várias e enviar para uma pasta ou prancheta, ou excluir."},
            {"📁 Aba Pastas", "Organize referências por tema (anatomia, poses, roupas...). Dentro da pasta: adicione imagens da galeria ou de arquivos, importe uma pasta inteira do celular, baixe do Pinterest colando o link do perfil/álbum, reordene arrastando e selecione várias de uma vez. Grade de 6 colunas (botão Grade alterna o tamanho)."},
            {"📌 Aba Prancheta", "Seu quadro de estudos: monte colagens com as referências. Arraste para mover, pinça para redimensionar, conecte imagens com linhas, adicione notas de texto (toque duplo ou botão ✎ Notas abre uma janela popup embaixo, móvel pelo título e com ✕ para fechar, sem esconder a prancheta) e organize como quiser. O tempo com a prancheta aberta conta como tempo de estudo. A mascote XEREKA lembra você de fazer pausas."},
            {"📚 Aba Livros", "Importe PDFs de desenho do celular (arquivos ou pasta inteira, sem limite) e leia dentro do app, com capa, número de páginas e marcador de onde parou. No leitor, o botão de leitura abre as opções: página inteira, uma abaixo da outra ou uma ao lado da outra — nos modos contínuos você arrasta e as páginas rolam sem corte, uma atrás da outra (vertical ou horizontal), ou selecionar a página pelo número. O app abre na aba Perfil e as trocas de tela/menu/pasta deslizam e esmaecem rapidinho, na direção de avançar/voltar; no menu ☰, segure um item e arraste para reordenar (fica salvo). Pinça dá zoom (arraste acompanha o dedo, com inércia) e o ＋ mostra/esconde os menus."},
            {"🎬 Aba Aulas", "Pesquise aulas de desenho no YouTube (em português primeiro), favorite as melhores e assista sem sair do app. Vídeo gringo: engrenagem do YouTube → faixa de áudio ou legendas em português."},
            {"🌈 Aba Cores", "Roda de cores com harmonias (complementar, análoga, tríade...), paletas salvas e extrair cores de uma imagem. Logo abaixo das cores da combinação ficam as 🧪 Mesclas desta combinação: quatro quadros com possibilidades de mistura daquelas cores (todas em partes iguais, primeira dobrada, última dobrada e primeira + última), cada um mostrando quais cores foram combinadas, acompanhando ao vivo quando você gira a roda, muda o brilho ou troca a combinação. Na monocromática os quadros não aparecem, pois é só variação tonal da mesma cor. Toque num quadro para copiar o HEX."},
            {"👤 Aba Perfil", "Foto de capa personalizável (botão 🖼️ Capa: galeria do celular, pastas do app ou sites salvos), seu nome e foto, tempo de estudo (hoje/7 dias/total), redes sociais dentro do app (Pinterest/Instagram com login salvo, baixar imagens da tela para uma pasta), bancos de referência de desenho, mini player de música, mascote de pausas, lixeira de 30 dias e backup. O botão 🚪 ao lado do ☰ sai do app (o mascote confirma antes)."},
            {"💾 Aba Backup", "Tudo de backup num lugar só (os botões também continuam no Perfil). Ao exportar ou salvar no Drive você escolhe o escopo: Todos os dados e configurações salva 100% do app (foto/capa de perfil, paletas, pranchetas com os arquivos, pastas, imagens, livros, aulas, sites salvos, tema, ordem do menu, posições dos botões, mascote e tempo de estudo), com as mídias ou na versão leve (ZIP pequeno só com dados e caminhos/URLs — na restauração o app reimporta e baixa as mídias de novo); Apenas mídias salva imagens, livros, pastas e pranchetas com os arquivos; Apenas sites e redes sociais salva links salvos, histórico de fontes, bancos de referência e aulas favoritas (login/senha dos sites não vão no arquivo). Restaurar respeita o escopo: backup parcial mexe só naquela parte e não apaga o resto; o de todos os dados substitui tudo. O botão da pasta do celular salva todos os dados (leve) em Download/VICTOR CRIA, que fica mesmo se desinstalar, e ao abrir o app vazio ele pergunta se quer reinstalar. Na mesma aba fica a nuvem: dá para adicionar VÁRIAS contas Google Drive, escolher em qual salvar e tocar em Salvar backup no Drive quando quiser (nada automático), listar os backups da conta e restaurar. A nuvem já está configurada neste app: é só adicionar sua conta Google e salvar quando quiser. Na mesma seção fica o botão Limpar cache: o cache (miniaturas, páginas de PDF, prancheta e capa) tem teto travado de ~100 MB e despeja o menos usado ao encher, sem perder nada seu; limpar apaga só essas cópias temporárias e avisa quanto liberou."},
            {"🔄 Atualização", "No Perfil há dois canais: GitHub e Muse. O GitHub procura versão nova e, se houver, abre o download do APK para instalar por cima, sem perder nada. O canal Muse por enquanto chega por link direto no WhatsApp."},
            {"📤 Compartilhar para o app", "Em qualquer outro app, compartilhe uma imagem ou link para o VICTOR CRIA e ele pergunta em qual pasta guardar (dá para criar a pasta na hora)."},
            {"🗑️ Lixeira", "Com a lixeira ativada (Perfil), excluir manda para lá por 30 dias. Dá para restaurar ou apagar de vez antes do prazo."},
            {"🐸 Mascotes de pausa", "Em Perfil → Mascote de pausas você escolhe entre a XEREKA e o PATÔNCIO 🦆 — o nome muda junto em todo o app. Ao abrir uma prancheta, o mascote pergunta em quanto tempo lembrar da pausa (água, olhos, alongar), com animação própria para cada fase: setar o tempo, lembrar com café, impaciência ao prolongar e braveza ao adiar demais. Dá para adiar 5/10/20 min ou desativar no Perfil."},
            {"💡 Aba Inspiração", "Digite um tópico e receba sugestões de busca como norte para procurar nas redes sociais/sites e baixar o que quiser."},
            {"✏️ Cores do meu material e Mesclar", "Na aba Cores, informe marca, modelo/linha e quantidade (busca online mais assertiva) ou fotografe seu material para extrair as cores reais da foto. A roda fica salva com nome e quantidade e funciona offline. No Mesclar: selecione cores do seu material e veja quatro quadros de possibilidades da mistura (todas em partes iguais, primeira dobrada, última dobrada e primeira + última), cada um mostrando quais cores foram combinadas, com sugestões de ordem/intensidade. Toque num quadro para copiar o HEX."},
            {"⛶ Gestos da prancheta", "Um dedo move a imagem de lugar. Pinça é só zoom (suave). Dois dedos arrastando juntos passeiam pela tela sem tirar as imagens do lugar. O botão ➕ adiciona imagens das pastas do app, do celular, do Pinterest (ao terminar o download você escolhe quais entram) ou dos sites salvos no Perfil."},
            {"🔀 Ordenar dentro da pasta", "Dentro de cada pasta há filtro: Minha ordem, A–Z, Z–A, criação crescente/decrescente e data crescente/decrescente."},
            {"👁️ Botão olho", "O olho ativa a tela cheia em todas as telas do app, escondendo abas e barras para visualizar melhor. Toque de novo para voltar. Janelas popup têm ✕ para fechar."},
            {"➕ Menus escondidos", "No leitor de PDF (Livros), na Prancheta, em Pastas e em Imagens, os menus ficam escondidos para o conteúdo ocupar a tela toda. Toque no botão flutuante ＋ para mostrar e no ✕ para esconder de novo. Arraste o botão para deixar onde quiser: ele fica guardado naquele lugar em cada tela."},
            {"📱 Layout e temas", "Foto de perfil no canto superior esquerdo leva ao Perfil. O ☰ abre o menu com todas as abas; tocar numa aba abre ela em tela cheia. O ícone de paleta muda as cores do app inteiro (18 temas, cor personalizada com matiz/saturação/exposição e tema por foto: escolha uma foto da galeria ou das pastas do app, ela vira o fundo nítida ou desfocada com barra de nível do borrão, e as cores do app combinam com ela; fica salvo e entra no backup) e os popups e o menu ☰ acompanham o tema, arredondados. O layout se adapta ao tamanho da tela do aparelho."},
            {"🎡 Paletas do usuário e sub-abas de Cores", "Em Cores há sub-abas por tópico: Roda, Paletas salvas, Paletas do usuário, Meu material e Mesclar — tocar numa abre só ela em tela cheia. Em Paletas do usuário, envie a foto da tabela de cores/caixa/anúncio: o app lê e coleta até 800 cores (mesmo tons parecidos), monta a grade numerada estilo tabela de caixa de lápis, pede um nome e salva offline, sem limite de paletas. Também há uma Tabela 800 cores pronta, que dá para salvar como paleta. Tudo entra no backup."},
            {"🔢 Tabela numerada e simulador de mistura", "Em Cores → Paletas do usuário, a grade mostra as cores numeradas em colunas, como na tabela impressa da caixa (a numeração desce por cada coluna). Escolha a fonte: Tabela 800 cores ou uma paleta sua lida de foto. Toque numa ou várias cores para montar as camadas — o selo na grade mostra a ordem de sobreposição. Em Camadas da mistura você reordena com ↑/↓ (ou inverte tudo), remove com ✕ e regula a intensidade de cada camada. Os deslizadores de contraste, brilho e saturação ajustam a prévia. O resultado mostra dois quadros: a soma de pigmento da mistura e a sobreposição sequencial das camadas sobre o papel (a ordem muda o resultado), com a receita pelos números; toque num quadro para copiar o HEX com os ajustes, ou salve o resultado como paleta (entra no backup). É uma noção do resultado: no papel, marca, pressão e camada mudam o tom final."},
            {"🎵 Mini player", "Com música tocando em outro app, um player discreto aparece para pausar e pular de faixa sem sair do VICTOR CRIA. Arraste para mover, recolha na pílula ♪ ou feche no ✕."},
            {"🌐 Sites dentro do app e qualidade máxima", "Navegue nos sites salvos (Pinterest e outros) sem sair do app. Os botões ☰ e ⬇ ficam empilhados no canto inferior direito. Ao tocar em ⬇, o app rola a pasta/página inteira acumulando todas as imagens (pasta grande leva um tempinho lendo) e abre a grade para selecionar isoladamente ou todas de uma vez, baixando direto para a pasta escolhida. Durante a leitura aparece o botão 🚫 acima deles: tocar nele para a leitura na hora e abre a grade com o que já foi lido, voltando a página pra onde você estava. Ele força a melhor qualidade disponível (Pinterest original, sem cortes do Instagram/Facebook, original do WordPress) e não baixa duplicadas: se a imagem já está numa pasta, ela não entra de novo."},
            {"🔗 Histórico de links", "Guarda a fonte de cada imagem baixada pelos sites, separada por tipo (moda, nudez/gestual, mulher, homem, animais, anime, arte, arquitetura...). A classificação usa o nome da pasta + a URL, então nomear as pastas por tema deixa a separação mais certeira. Toque num link para voltar à fonte dentro do app."},
            {"🔆 Tela sempre ligada", "Com o app aberto, a tela não esmaece nem bloqueia pelo tempo do celular — só apaga quando você bloquear manualmente ou sair. Bom para desenhar com a referência aberta; lembre que gasta mais bateria."}
        };
        content.addView(text("❓  Guia de uso", 24.0f, Ui.TEXT, true));
        for (String[] section : sections) {
            TextView title = text(section[0], 18.0f, Ui.TEXT, true);
            title.setPadding(0, dp(22), 0, dp(6));
            content.addView(title);
            content.addView(text(section[1], 14.0f, Ui.TEXT_DIM, false));
        }
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
    }


    private boolean driveBusy = false;
    private int pendingExportScope = BackupUtil.SCOPE_ALL;
    private boolean pendingExportLeve = false;

    /** Aba Backup: local (completo/leve/pasta do celular/restaurar) + nuvem Drive. */
    private void showBackupTab() {
        this.contentFrame.removeAllViews();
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
        addBackupSection(content);
        addDriveSection(content);
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.contentFrame.addView(screenLayout);
    }

    /** Escolha do escopo ao salvar: todos (completo/leve), mídias ou sites. */
    private void showBackupScopeDialog(String title,
            java.util.function.BiConsumer<Integer, Boolean> onPick) {
        themedDialog().setTitle(title)
                .setItems(new String[]{
                        "🌐 Todos os dados e configurações (100%, com as mídias)",
                        "🪶 Todos os dados e configurações — leve (só caminhos/URLs)",
                        "🖼️ Apenas mídias (imagens, livros e pranchetas)",
                        "🔗 Apenas sites e redes sociais (links e histórico)"},
                        (d, w) -> {
                            if (w == 0) onPick.accept(BackupUtil.SCOPE_ALL, false);
                            else if (w == 1) onPick.accept(BackupUtil.SCOPE_ALL, true);
                            else if (w == 2) onPick.accept(BackupUtil.SCOPE_MEDIA, false);
                            else onPick.accept(BackupUtil.SCOPE_SITES, false);
                        })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** ☁️ Google Drive com várias contas. Nada automático: só por toque. */
    private void addDriveSection(LinearLayout content) {
        TextView title = text("☁️  Backup em nuvem (Google Drive)", 22.0f, Ui.TEXT, true);
        title.setPadding(0, dp(30), 0, dp(10));
        content.addView(title);
        content.addView(text("Adicione quantas contas Google quiser, escolha em qual salvar e toque em Salvar backup no Drive quando quiser — nada é enviado sozinho. Os backups vão para a pasta \"VICTOR CRIA Backup\" do Drive da conta escolhida, e dá para listar e restaurar de lá.", 13.0f, Ui.TEXT_DIM, false));
        if (!DriveBackup.isConfigured()) {
            TextView warn = text("⚠️ A nuvem ainda não está configurada neste app: falta o Client ID do Google (criado no Google Cloud Console para este app). Sem ele o login do Google não abre — o backup local acima funciona normalmente. Assim que o Client ID for colocado no app, esta seção passa a funcionar sem mudar nada aqui.", 13.0f, Ui.TEXT, true);
            warn.setPadding(0, dp(10), 0, dp(6));
            content.addView(warn);
        }
        java.util.List<DriveBackup.Account> accounts = DriveBackup.accounts(this);
        DriveBackup.Account selected = DriveBackup.selectedAccount(this);
        if (accounts.isEmpty()) {
            content.addView(text("Nenhuma conta Google adicionada ainda.", 13.0f, Ui.TEXT_DIM, false));
        } else {
            content.addView(text("Contas adicionadas (toque para escolher onde salvar):", 14.0f, Ui.TEXT, true));
            for (DriveBackup.Account a : accounts) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(0);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                boolean isSel = selected != null && a.email.equals(selected.email);
                Button pick = chip((isSel ? "✓ " : "") + a.email, isSel);
                pick.setOnClickListener(v -> {
                    DriveBackup.selectAccount(this, a.email);
                    toast("Conta escolhida para o backup: " + a.email);
                    renderPreservingScroll();
                });
                row.addView(pick, new LinearLayout.LayoutParams(0, -2, 1.0f));
                Button remove = chip("Remover", false);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
                rlp.leftMargin = dp(8);
                remove.setLayoutParams(rlp);
                remove.setOnClickListener(v -> themedDialog()
                        .setTitle("Remover conta?")
                        .setMessage("Remover " + a.email + " deste aparelho? Os backups já salvos no Drive dela continuam lá; só o acesso deste app é revogado.")
                        .setPositiveButton("Remover", (d, w) -> {
                            this.ioPool.execute(() -> {
                                DriveBackup.removeAccount(this, a.email);
                                runOnUiThread(() -> { toast("Conta removida: " + a.email); renderPreservingScroll(); });
                            });
                        })
                        .setNegativeButton("Cancelar", null)
                        .show());
                row.addView(remove);
                content.addView(row);
            }
        }
        Button addBtn = chip("➕ Adicionar conta Google", accounts.isEmpty());
        addBtn.setOnClickListener(v -> {
            if (!DriveBackup.isConfigured()) { driveNotConfiguredDialog(); return; }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse(DriveBackup.authorizationUrl(this)));
                startActivity(intent);
                toast("Escolha a conta Google no navegador e autorize — você volta para cá sozinho.");
            } catch (Exception e) {
                toast("Não consegui abrir o login do Google.");
            }
        });
        content.addView(addBtn);
        Button saveBtn = chip("☁️ Salvar backup no Drive", true);
        saveBtn.setOnClickListener(v -> {
            DriveBackup.Account a = DriveBackup.selectedAccount(this);
            if (!DriveBackup.isConfigured()) { driveNotConfiguredDialog(); return; }
            if (a == null) { toast("Adicione uma conta Google primeiro."); return; }
            showBackupScopeDialog("Salvar no Drive de " + a.email,
                    (scope, leve) -> saveBackupToDrive(a, scope, leve));
        });
        content.addView(saveBtn);
        Button listBtn = chip("📋 Backups salvos no Drive (listar e restaurar)", false);
        listBtn.setOnClickListener(v -> {
            DriveBackup.Account a = DriveBackup.selectedAccount(this);
            if (!DriveBackup.isConfigured()) { driveNotConfiguredDialog(); return; }
            if (a == null) { toast("Adicione uma conta Google primeiro."); return; }
            listDriveBackups(a);
        });
        content.addView(listBtn);
        content.addView(text("O app só enxerga os arquivos que ele mesmo criou no Drive (permissão mínima do Google). Os dados de login ficam só neste aparelho e não entram no arquivo de backup.", 12.0f, Ui.TEXT_DIM, false));
    }

    private void driveNotConfiguredDialog() {
        themedDialog().setTitle("☁️ Nuvem ainda não configurada")
                .setMessage("Falta o Client ID do Google neste app. Ele é criado uma vez no Google Cloud Console (OAuth, tipo Android, pacote com.victor.victorcria.novo, com a Drive API ativada) e colado no código (DriveBackup.CLIENT_ID). Sem isso o Google não abre o login — por isso nada aqui finge funcionar. O backup local (completo, leve e pasta do celular) já funciona normalmente.")
                .setPositiveButton("Entendi", null)
                .show();
    }

    private void saveBackupToDrive(DriveBackup.Account account, int scope, boolean leve) {
        if (this.driveBusy) { toast("Já tem uma operação no Drive em andamento…"); return; }
        this.driveBusy = true;
        toast("Enviando backup (" + BackupUtil.scopeLabel(scope) + ") para o Drive de " + account.email + "…");
        this.ioPool.execute(() -> {
            try {
                String name = DriveBackup.uploadBackup(this, account, scope, leve);
                runOnUiThread(() -> toast("Backup salvo no Drive ☁️ " + name));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Não consegui salvar no Drive: " + e.getMessage()));
            } finally {
                this.driveBusy = false;
            }
        });
    }

    private void listDriveBackups(DriveBackup.Account account) {
        if (this.driveBusy) { toast("Já tem uma operação no Drive em andamento…"); return; }
        this.driveBusy = true;
        toast("Buscando backups no Drive de " + account.email + "…");
        this.ioPool.execute(() -> {
            try {
                java.util.List<DriveBackup.DriveFile> files = DriveBackup.listBackups(this, account);
                runOnUiThread(() -> {
                    this.driveBusy = false;
                    if (isFinishing() || isDestroyed()) return;
                    if (files.isEmpty()) {
                        themedDialog().setTitle("☁️ Backups no Drive")
                                .setMessage("Nenhum backup do Victor Cria no Drive de " + account.email + " ainda. Toque em Salvar backup no Drive para criar o primeiro.")
                                .setPositiveButton("Entendi", null).show();
                        return;
                    }
                    String[] labels = new String[files.size()];
                    for (int i = 0; i < files.size(); i++) {
                        DriveBackup.DriveFile f = files.get(i);
                        String when = f.modifiedTime == null ? "" : f.modifiedTime.replace('T', ' ').replaceAll("\\..*$", "");
                        labels[i] = f.name + "\n" + when + " · " + Math.max(1, f.size / 1024) + " KB";
                    }
                    themedDialog().setTitle("☁️ Restaurar de " + account.email)
                            .setItems(labels, (d, w) -> {
                                DriveBackup.DriveFile f = files.get(w);
                                themedDialog().setTitle("Restaurar este backup?")
                                        .setMessage(f.name + "\n\nA restauração respeita o escopo do arquivo: backup de todos os dados substitui tudo; apenas mídias ou apenas sites mexem só naquela parte, sem apagar o resto. Se quiser, faça um backup local antes.")
                                        .setPositiveButton("Restaurar", (d2, w2) -> restoreFromDrive(account, f))
                                        .setNegativeButton("Cancelar", null)
                                        .show();
                            })
                            .setNegativeButton("✕ Fechar", null)
                            .show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    this.driveBusy = false;
                    toast("Não consegui listar o Drive: " + e.getMessage());
                });
            }
        });
    }

    private void restoreFromDrive(DriveBackup.Account account, DriveBackup.DriveFile file) {
        if (this.driveBusy) { toast("Já tem uma operação no Drive em andamento…"); return; }
        this.driveBusy = true;
        toast("Baixando " + file.name + " do Drive…");
        this.ioPool.execute(() -> {
            try {
                java.io.File tmp = DriveBackup.downloadBackup(this, account, file);
                runOnUiThread(() -> {
                    this.driveBusy = false;
                    restoreBackupFrom(Uri.fromFile(tmp));
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    this.driveBusy = false;
                    toast("Não consegui baixar do Drive: " + e.getMessage());
                });
            }
        });
    }

    /** Retorno do login Google (redirect OAuth). True se era ele. */
    private boolean handleDriveRedirect(Intent intent) {
        if (intent == null || !DriveBackup.isRedirect(intent.getData())) return false;
        Uri uri = intent.getData();
        this.tab = TAB_BACKUP;
        this.currentTopic = null;
        render();
        toast("Confirmando a conta Google…");
        this.ioPool.execute(() -> {
            try {
                String email = DriveBackup.handleRedirect(this, uri);
                runOnUiThread(() -> {
                    toast("Conta Google adicionada ☁️ " + email);
                    if (this.tab == TAB_BACKUP) renderPreservingScroll();
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Login Google não concluído: " + e.getMessage()));
            }
        });
        return true;
    }

    private void showProfileTab() {
        LinearLayout linearLayout;
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        screenLayout.addView(tabsHeader());
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(dp(16), dp(16), dp(16), dp(32));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        if (isWide()) {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = dp(28);
            linearLayout2.addView(linearLayout, layoutParams);
        } else {
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            linearLayout = null;
        }
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(1);
        linearLayout4.setGravity(1);
        FrameLayout avatarView = avatarView(128, 52.0f);
        avatarView.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda276
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m222lambda$showProfileTab$125$comvictorvictorcriaMainActivity(view);
            }
        });
        // foto de capa personalizável
        FrameLayout coverFrame = new FrameLayout(this);
        coverFrame.setBackground(roundedBg(Ui.SURFACE, 18));
        coverFrame.setClipToOutline(true);
        coverFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(18));
            }
        });
        LinearLayout.LayoutParams coverLp = new LinearLayout.LayoutParams(-1, dp(150));
        coverLp.bottomMargin = dp(-46);
        coverFrame.setLayoutParams(coverLp);
        ImageView coverImg = new ImageView(this);
        coverImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (this.store.hasProfileCover()) {
            try {
                java.io.File coverFile = this.store.profileCoverFile();
                long stamp = coverFile.lastModified() ^ coverFile.length();
                if (this.coverCache != null && this.coverCacheStamp == stamp) {
                    coverImg.setImageBitmap(this.coverCache);
                } else {
                    // decode fora da thread de UI (não trava a abertura do Perfil)
                    coverImg.setBackground(monoGradient(Ui.SURFACE, 0));
                    this.thumbPool.execute(() -> {
                        android.graphics.Bitmap bmp = ImageUtil.decodeSampled(coverFile, 720);
                        if (bmp == null) return;
                        // teto da capa dentro do orçamento de cache (~100 MB)
                        while (bmp.getByteCount() > CacheLimits.COVER_BYTES
                                && bmp.getWidth() > 64 && bmp.getHeight() > 64) {
                            android.graphics.Bitmap menor = android.graphics.Bitmap.createScaledBitmap(
                                    bmp, Math.max(64, bmp.getWidth() * 3 / 4),
                                    Math.max(64, bmp.getHeight() * 3 / 4), true);
                            if (menor == bmp) break;
                            bmp.recycle();
                            bmp = menor;
                        }
                        final android.graphics.Bitmap capaFinal = bmp;
                        runOnUiThread(() -> {
                            this.coverCache = capaFinal;
                            this.coverCacheStamp = stamp;
                            coverImg.setImageBitmap(capaFinal);
                        });
                    });
                }
            } catch (Exception ignored) { }
        } else {
            this.coverCache = null;
            this.coverCacheStamp = -1L;
            coverImg.setBackground(monoGradient(Ui.SURFACE, 0));
        }
        coverFrame.addView(coverImg, new FrameLayout.LayoutParams(-1, -1));
        Button coverBtn = chip("🖼️ Capa", false);
        FrameLayout.LayoutParams coverBtnLp = new FrameLayout.LayoutParams(-2, -2);
        coverBtnLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        coverBtnLp.setMargins(0, 0, dp(10), dp(54));
        coverBtn.setLayoutParams(coverBtnLp);
        coverBtn.setOnClickListener(v -> askCoverSource());
        coverFrame.addView(coverBtn);
        linearLayout3.addView(coverFrame);
        linearLayout4.addView(avatarView);
        TextView text = text((this.store.profileName == null || this.store.profileName.trim().isEmpty()) ? "Seu nome" : this.store.profileName.trim(), 24.0f, Ui.TEXT, true);
        text.setGravity(17);
        text.setPadding(0, dp(12), 0, 0);
        linearLayout4.addView(text);
        if (this.store.profileFocus != null && !this.store.profileFocus.trim().isEmpty()) {
            TextView text2 = text(this.store.profileFocus.trim(), 14.0f, Ui.TEXT_DIM, false);
            text2.setGravity(17);
            text2.setPadding(dp(12), dp(TAB_LESSONS), dp(12), 0);
            linearLayout4.addView(text2);
        }
        linearLayout3.addView(linearLayout4);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        linearLayout5.setGravity(17);
        linearLayout5.setPadding(0, dp(12), 0, 0);
        Button chip = chip(this.store.hasProfilePhoto() ? "Trocar foto" : "Adicionar foto", false);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda277
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m223lambda$showProfileTab$126$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout5.addView(chip);
        if (this.store.hasProfilePhoto()) {
            Button chip2 = chip("Remover foto", false);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
            layoutParams2.leftMargin = dp(8);
            chip2.setLayoutParams(layoutParams2);
            chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda278
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m224lambda$showProfileTab$127$comvictorvictorcriaMainActivity(view);
                }
            });
            linearLayout5.addView(chip2);
        }
        linearLayout3.addView(linearLayout5);
        TextView text3 = text("Nome", 15.0f, Ui.TEXT, true);
        text3.setPadding(0, dp(22), 0, dp(TAB_PROFILE));
        linearLayout3.addView(text3);
        EditText profileInput = profileInput("Seu nome", this.store.profileName);
        profileInput.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.8
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.store.profileName = editable.toString();
                MainActivity.this.saveStoreAsyncCoalesced();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout3.addView(profileInput);
        TextView text4 = text("Foco / objetivo atual", 15.0f, Ui.TEXT, true);
        text4.setPadding(0, dp(16), 0, dp(TAB_PROFILE));
        linearLayout3.addView(text4);
        EditText profileInput2 = profileInput("Ex.: dominar gestual e perspectiva este mês", this.store.profileFocus);
        profileInput2.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.9
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.store.profileFocus = editable.toString();
                MainActivity.this.saveStoreAsyncCoalesced();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout3.addView(profileInput2);
        TextView text5 = text("Nome e foco são salvos automaticamente.", 12.0f, Ui.TEXT_DIM, false);
        text5.setPadding(0, dp(TAB_PROFILE), 0, 0);
        linearLayout3.addView(text5);
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        linearLayout6.setGravity(16);
        linearLayout6.setPadding(0, dp(26), 0, dp(8));
        linearLayout6.addView(text("Estudando agora", 22.0f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = bigButton("+  Adicionar", true);
        bigButton.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(48)));
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda279
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m225lambda$showProfileTab$128$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout6.addView(bigButton);
        linearLayout3.addView(linearLayout6);
        if (this.store.studyItems.isEmpty()) {
            linearLayout3.addView(emptyMessage("Nada por aqui ainda.\n\nAdicione o que você está estudando — ex.: Gestual, Perspectiva, Rosto — e marque a prioridade de cada um com cor."));
        } else {
            int[] iArr = new int[3];
            Iterator<Store.StudyItem> it = this.store.studyItems.iterator();
            while (it.hasNext()) {
                int i = it.next().priority;
                iArr[i] = iArr[i] + 1;
            }
            LinearLayout linearLayout7 = new LinearLayout(this);
            linearLayout7.setOrientation(0);
            int i2 = 0;
            for (int i3 = 3; i2 < i3; i3 = 3) {
                if (iArr[i2] != 0) {
                    TextView priorityBadge = priorityBadge(i2, iArr[i2] + " " + PRIORITY_LABELS[i2].toLowerCase(Locale.ROOT));
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, dp(30));
                    layoutParams3.rightMargin = dp(8);
                    priorityBadge.setLayoutParams(layoutParams3);
                    linearLayout7.addView(priorityBadge);
                }
                i2++;
            }
            Button chip3 = chip("Ordenar por prioridade", false);
            chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda280
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m226lambda$showProfileTab$130$comvictorvictorcriaMainActivity(view);
                }
            });
            linearLayout7.addView(chip3);
            linearLayout3.addView(linearLayout7);
            for (int i4 = 0; i4 < this.store.studyItems.size(); i4++) {
                linearLayout3.addView(studyItemRow(this.store.studyItems.get(i4), i4));
            }
            TextView text6 = text("Use ↑ ↓ para reordenar · toque num item para editar", 12.0f, Ui.TEXT_DIM, false);
            text6.setGravity(17);
            text6.setPadding(0, dp(10), 0, 0);
            linearLayout3.addView(text6);
        }
        addStudyTimeSection(linearLayout3);
        LinearLayout linearLayout8 = linearLayout3;
        if (linearLayout != null) {
            linearLayout8 = linearLayout;
        }
        addBreakReminderSection(linearLayout8);
        addMiniPlayerSection(linearLayout8);
        addSocialLinksSection(linearLayout8);
        TextView text7 = text("Trazer do Pinterest", 22.0f, Ui.TEXT, true);
        text7.setPadding(0, dp(30), 0, dp(TAB_PROFILE));
        linearLayout8.addView(text7);
        linearLayout8.addView(text("Cole o link público do seu perfil ou de uma pasta (board) do Pinterest e escolha em qual pasta do app as imagens entram. O app BAIXA as imagens para dentro do celular, na maior resolução que o link público permitir — não são só links nem miniaturas. Depois elas viram imagens normais da pasta: funcionam 100% offline, dá para selecionar e enviar para a Prancheta e colar/arranjar junto com outras ideias, com notas e conexões.", 13.0f, Ui.TEXT_DIM, false));
        final EditText profileInput3 = profileInput("Ex.: pinterest.com/seuusuario/minha-pasta/", this.store.pinterestUrl);
        profileInput3.setInputType(16);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = dp(10);
        profileInput3.setLayoutParams(layoutParams4);
        linearLayout8.addView(profileInput3);
        Button bigButton2 = bigButton("📌  Baixar imagens do Pinterest", true);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams5.topMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams5);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda281
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m227lambda$showProfileTab$131$comvictorvictorcriaMainActivity(profileInput3, view);
            }
        });
        linearLayout8.addView(bigButton2);
        TextView text8 = text("Sem limite de quantidade: baixa a fila inteira em paralelo. Precisa de internet só para baixar. Funciona com pastas públicas, sem login e sem senha. O Pinterest pode entregar só parte dos pins por vez (aí é só repetir a importação — o app não duplica o que já baixou) e pastas privadas/secretas não entram. Link de perfil traz as imagens visíveis nele; para trazer uma pasta inteira, cole o link da pasta (board).", 12.0f, Ui.TEXT_DIM, false);
        text8.setPadding(0, dp(8), 0, 0);
        linearLayout8.addView(text8);
        Button bigButton3 = bigButton("📁  Importar imagens de uma pasta do celular", false);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams6.topMargin = dp(14);
        bigButton3.setLayoutParams(layoutParams6);
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda282
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m228lambda$showProfileTab$132$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton3);
        TextView text9 = text("Alternativa 100% offline: escolha uma pasta do celular (inclui subpastas) e só as imagens dela são copiadas para a pasta do app que você escolher.", 12.0f, Ui.TEXT_DIM, false);
        text9.setPadding(0, dp(8), 0, 0);
        linearLayout8.addView(text9);
        addTrashSection(linearLayout8);
        Button bigButton4 = bigButton("Como usar · o que funciona offline", false);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, dp(54));
        layoutParams7.topMargin = dp(22);
        bigButton4.setLayoutParams(layoutParams7);
        bigButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda283
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m229lambda$showProfileTab$133$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout8.addView(bigButton4);
        this.contentFrame.addView(screenLayout);
    }

    private void showSocialBrowser() {
        // já montado: não desanexa/reanexa o WebView (frame em branco =
        // tremulação) nem recria botões a cada render
        if (this.socialWebView != null && this.socialWebView.getParent() instanceof ViewGroup
                && ((ViewGroup) this.socialWebView.getParent()).getParent() == this.contentFrame) {
            try { this.socialWebView.onResume(); } catch (Exception ignored) { }
            return;
        }
        final int keepScrollX = this.socialWebView == null ? 0 : this.socialWebView.getScrollX();
        final int keepScrollY = this.socialWebView == null ? 0 : this.socialWebView.getScrollY();
        this.contentFrame.removeAllViews();
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(screenBg());
        if (this.socialWebView.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.socialWebView.getParent()).removeView(this.socialWebView);
        }
        // site ocupa praticamente toda a tela; só ☰ menu e ⬇ download flutuam
        frame.addView(this.socialWebView, new FrameLayout.LayoutParams(-1, -1));
        try { this.socialWebView.onResume(); } catch (Exception ignored) { }
        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.socialWebProgress = progressBar;
        progressBar.setMax(100);
        this.socialWebProgress.setVisibility(8);
        frame.addView(progressBar, new FrameLayout.LayoutParams(-1, dp(3), android.view.Gravity.TOP));
        // ☰ menu (voltar/recarregar/abrir fora/grade)
        Button menu = chip("☰", true);
        menu.setElevation(dp(14));
        menu.setTextSize(20.0f);
        FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(dp(54), dp(54), android.view.Gravity.BOTTOM | android.view.Gravity.END);
        menuLp.setMargins(0, 0, dp(12), dp(80));
        menu.setLayoutParams(menuLp);
        menu.setOnClickListener(v -> showSocialMenu());
        frame.addView(menu);
        // ⬇ download
        Button dl = chip("⬇", true);
        dl.setElevation(dp(14));
        dl.setTextSize(20.0f);
        FrameLayout.LayoutParams dlLp = new FrameLayout.LayoutParams(dp(54), dp(54), android.view.Gravity.BOTTOM | android.view.Gravity.END);
        dlLp.setMargins(0, 0, dp(12), dp(16));
        dl.setLayoutParams(dlLp);
        dl.setOnClickListener(v -> m235lambda$showSocialBrowser$229$comvictorvictorcriaMainActivity(v));
        frame.addView(dl);
        this.contentFrame.addView(frame);
        updateSocialChrome(this.socialWebView.getUrl(), this.socialWebView.getTitle());
        // aba que terminou de carregar em segundo plano: aplica a grade
        // do domínio agora que ela voltou a ser a ativa
        int denseCols = denseColumnsFor(currentSocialUrl());
        if (denseCols > 2 && this.socialPopupWebView == null
                && !this.denseCssFailedDomains.contains(denseDomainKey(currentSocialUrl()))) {
            applyDenseGridCss(denseCols);
        }
        refreshDenseButton();
        // dois dedos para cima/baixo rolam a página (pré-carrega imagens);
        // as vistas entram na grade de download ao baixar todas
        final DensePinchListener densePinch = new DensePinchListener(
                () -> denseColumnsFor(currentSocialUrl()),
                num -> setDenseColumns(num.intValue(), true));
        this.socialWebView.setOnTouchListener(new View.OnTouchListener() {
            private float lastY = -1;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                // dedo na tela cancela restaurações de scroll pendentes:
                // nada de puxar o usuário de volta enquanto ele rola
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    MainActivity.this.socialRestoreGen++;
                    // usuário assumiu a rolagem: libera o salvamento já
                    MainActivity.this.socialMainLoading = false;
                    if (MainActivity.this.activeSocialTab != null) {
                        MainActivity.this.activeSocialTab.loading = false;
                    }
                }
                // pinça muda colunas da grade densa; 2 dedos em paralelo rolam
                densePinch.onTouch(v, e);
                if (e.getPointerCount() == 2) {
                    float y = (e.getY(0) + e.getY(1)) / 2f;
                    if (e.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_DOWN) lastY = y;
                    else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE && lastY >= 0) {
                        int dy = Math.round(lastY - y);
                        if (dy != 0) { MainActivity.this.socialWebView.scrollBy(0, dy); lastY = y; }
                    } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_UP
                            || e.getActionMasked() == android.view.MotionEvent.ACTION_UP) lastY = -1;
                    return true;
                }
                lastY = -1;
                return false;
            }
        });
        if (keepScrollY > 0) {
            final String keepUrl = this.socialWebView.getUrl();
            final int restoreGen = this.socialRestoreGen;
            for (long delay : new long[]{0L, 150L, 350L, 700L, 1200L, 2000L}) {
                this.socialWebView.postDelayed(() -> {
                    // não puxa página nova nem briga com o dedo do usuário
                    if (restoreGen != this.socialRestoreGen) return;
                    if (keepUrl == null || !keepUrl.equals(this.socialWebView.getUrl())) return;
                    this.socialWebView.scrollTo(keepScrollX, keepScrollY);
                    this.socialWebView.evaluateJavascript("window.scrollTo(" + keepScrollX + "," + keepScrollY + ")", null);
                }, delay);
            }
        }
        if (this.socialPopupOverlay == null) {
            this.socialWebView.post(() -> m236lambda$showSocialBrowser$230$comvictorvictorcriaMainActivity());
        }
    }

    /** ☰ do navegador de sites: voltar, recarregar, abrir fora e grade. */
    private void showSocialMenu() {
        String[] opts = {"✕  Voltar ao app", "⟳  Recarregar", "↗  Abrir no navegador", "▦  Grade (quantidade de colunas)"};
        themedDialog().setTitle(this.socialWebName == null ? "Site" : this.socialWebName)
            .setItems(opts, (d, w) -> {
                if (w == 0) m230lambda$showSocialBrowser$224$comvictorvictorcriaMainActivity(null);
                else if (w == 1) m231lambda$showSocialBrowser$225$comvictorvictorcriaMainActivity(null);
                else if (w == 2) m232lambda$showSocialBrowser$226$comvictorvictorcriaMainActivity(null);
                else m233lambda$showSocialBrowser$227$comvictorvictorcriaMainActivity(null);
            }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showSocialPopup(final WebView webView) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(screenBg());
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(dp(8), dp(10), dp(8), dp(TAB_LESSONS));
        TextView text = text("Janela do site", 16.0f, Ui.TEXT, true);
        this.socialPopupTitle = text;
        text.setSingleLine(true);
        this.socialPopupTitle.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(this.socialPopupTitle, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = bigButton("Fechar", false);
        bigButton.setPadding(dp(18), 0, dp(18), 0);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m237lambda$showSocialPopup$221$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(bigButton);
        linearLayout.addView(linearLayout2);
        TextView text2 = text("Janela aberta pelo site (login, confirmação ou anúncio) — Fechar volta para a página. Se o Google travar o login, feche e entre com o e-mail e a senha da própria rede na página principal.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(dp(8), 0, dp(8), dp(TAB_PROFILE));
        linearLayout.addView(text2);
        linearLayout.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.socialPopupOverlay = linearLayout;
        linearLayout.setElevation(dp(13)); // acima de mascote(12)/mini player(10)
        linearLayout.setAlpha(0.82f);
        linearLayout.setTranslationY(dp(28));
        this.root.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        linearLayout.bringToFront();
        linearLayout.animate().alpha(1.0f).translationY(0.0f)
                .setDuration(260L).setInterpolator(motionDecelerate()).start();
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus();
        webView.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showSocialPopup$222(webView);
            }
        });
    }

    private void showTrashScreen() {
        int purgeExpiredTrash = this.store.purgeExpiredTrash();
        if (purgeExpiredTrash > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(purgeExpiredTrash);
            sb.append(purgeExpiredTrash == 1 ? " item completou 30 dias e foi apagado de vez." : " itens completaram 30 dias e foram apagados de vez.");
            toast(sb.toString());
        }
        this.contentFrame.removeAllViews();
        LinearLayout screenLayout = screenLayout();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(dp(16), dp(14), dp(16), dp(8));
        Button bigButton = bigButton("‹", false);
        bigButton.setTextSize(26.0f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(52), dp(52));
        layoutParams.rightMargin = dp(10);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda65
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m238lambda$showTrashScreen$146$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.addView(text("🗑  Lixeira", 22.0f, Ui.TEXT, true));
        final int trashCount = this.store.trashCount();
        StringBuilder sb2 = new StringBuilder();
        sb2.append(trashCount);
        sb2.append(trashCount == 1 ? " item" : " itens");
        sb2.append(" · apaga de vez depois de 30 dias");
        linearLayout2.addView(text(sb2.toString(), 13.0f, Ui.TEXT_DIM, false));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (trashCount > 0) {
            Button chip = chip("Esvaziar", false);
            chip.setTextColor(Ui.DANGER);
            chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda66
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m240lambda$showTrashScreen$148$comvictorvictorcriaMainActivity(trashCount, view);
                }
            });
            linearLayout.addView(chip);
        }
        screenLayout.addView(linearLayout);
        ScrollView scrollView = new ElasticScrollView(this);
        this.currentScrollView = scrollView;
        applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(dp(16), dp(8), dp(16), dp(32));
        scrollView.addView(linearLayout3);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout3.addView(text("Restaurar devolve o item para onde estava (imagem volta para a pasta de origem; se a pasta não existir mais, ela é recriada). Imagem restaurada não volta sozinha para a prancheta. Depois de 30 dias aqui, apaga definitivamente.", 13.0f, Ui.TEXT_DIM, false));
        List<TrashRow> trashRows = trashRows();
        if (trashRows.isEmpty()) {
            linearLayout3.addView(emptyMessage("A lixeira está vazia.\n\n".concat(this.store.trashEnabled ? "Quando você excluir uma imagem, pasta, prancheta ou livro, ele fica aqui por 30 dias antes de apagar de vez." : "A lixeira está desativada no Perfil: excluir apaga definitivamente na hora.")));
        } else {
            Iterator<TrashRow> it = trashRows.iterator();
            while (it.hasNext()) {
                linearLayout3.addView(trashRowView(it.next()));
            }
        }
        this.contentFrame.addView(screenLayout);
    }

    private void showViewer() {
        String str = null;
        // camada sobre a grade VIVA: fechar só remove a camada e a
        // grade já está lá, sem reconstruir/recarregar tudo (era a
        // pausa/travada ao fechar a imagem)
        if (this.viewerOverlay != null
                && this.viewerOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.viewerOverlay.getParent())
                    .removeView(this.viewerOverlay);
        }
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setClickable(true);
        frameLayout.setFocusable(true);
        this.viewerOverlay = frameLayout;
        frameLayout.setBackgroundColor(-16777216);
        // Fundo: tela anterior desfocada (vidro fosco do menu) com véu
        // escuro, em vez de preto seco — a imagem abre "sobre" a grade.
        final ImageView viewerBackdrop = new ImageView(this);
        if (this.viewerBackdropBitmap != null
                && !this.viewerBackdropBitmap.isRecycled()) {
            viewerBackdrop.setImageBitmap(this.viewerBackdropBitmap);
            viewerBackdrop.setScaleType(ImageView.ScaleType.FIT_XY);
            frameLayout.addView(viewerBackdrop,
                    new FrameLayout.LayoutParams(-1, -1));
            this.viewerBackdropView = viewerBackdrop;
            View veil = new View(this);
            this.viewerVeilView = veil;
            veil.setBackgroundColor(0x66000000);
            frameLayout.addView(veil, new FrameLayout.LayoutParams(-1, -1));
            if (this.viewerOpenAnimPending) {
                viewerBackdrop.setAlpha(0f);
                veil.setAlpha(0f);
                viewerBackdrop.animate().alpha(1f).setDuration(300L).start();
                veil.animate().alpha(1f).setDuration(300L).start();
            }
        }
        // Prévias da anterior/próxima atrás da atual: são reveladas
        // conforme o deslize, como nos apps sociais.
        final ImageView prevPreview = new ImageView(this);
        prevPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        prevPreview.setVisibility(8);
        // camada de hardware: deslize só translada, sem redesenhar a
        // imagem a cada quadro (era uma fonte da tremulação)
        prevPreview.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        frameLayout.addView(prevPreview, new FrameLayout.LayoutParams(-1, -1));
        final ImageView nextPreview = new ImageView(this);
        nextPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        nextPreview.setVisibility(8);
        nextPreview.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        frameLayout.addView(nextPreview, new FrameLayout.LayoutParams(-1, -1));
        final ZoomImageView zoomImageView = new ZoomImageView(this);
        this.viewerZoom = zoomImageView;
        frameLayout.addView(zoomImageView, new FrameLayout.LayoutParams(-1, -1));
        zoomImageView.setOnSwipePageListener(new ZoomImageView.OnSwipePageListener() {
            @Override public boolean canSwipe(int direction) {
                int target = MainActivity.this.viewerIndex + direction;
                return target >= 0 && target < MainActivity.this.viewerList.size();
            }
            @Override public void onSwipeProgress(float dx) {
                int width = zoomImageView.getWidth();
                if (width == 0 || dx == 0f) {
                    if (prevPreview.getVisibility() != 8) prevPreview.setVisibility(8);
                    if (nextPreview.getVisibility() != 8) nextPreview.setVisibility(8);
                } else if (dx < 0) {
                    if (prevPreview.getVisibility() != 8) prevPreview.setVisibility(8);
                    if (nextPreview.getVisibility() != 0) nextPreview.setVisibility(0);
                    nextPreview.setTranslationX(width + dx);
                } else {
                    if (nextPreview.getVisibility() != 8) nextPreview.setVisibility(8);
                    if (prevPreview.getVisibility() != 0) prevPreview.setVisibility(0);
                    prevPreview.setTranslationX(-width + dx);
                }
            }
            @Override public void onSwipePage(int direction) {
                MainActivity.this.viewerSwipeTo(direction);
            }
        });
        final ProgressBar progressBar = new ProgressBar(this);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 17;
        frameLayout.addView(progressBar, layoutParams);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams2.gravity = 48;
        layoutParams2.setMargins(dp(16), dp(16), dp(16), 0);
        linearLayout.setLayoutParams(layoutParams2);
        if (this.viewerImage.hasTitle()) {
            str = this.viewerImage.title.trim();
        } else {
            Store.Topic topic = this.viewerTopic;
            str = topic != null ? topic.name : "";
        }
        TextView text = text(str, 14.0f, Ui.TEXT_DIM, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button bigButton = bigButton("+ Prancheta", false);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, dp(52));
        layoutParams3.rightMargin = dp(8);
        bigButton.setLayoutParams(layoutParams3);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda112
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m241lambda$showViewer$75$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        Button bigButton2 = bigButton(this.viewerImage.hasNote() ? "✎ Notas" : "+ Notas", false);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-2, dp(52));
        layoutParams4.rightMargin = dp(8);
        bigButton2.setLayoutParams(layoutParams4);
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda113
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m242lambda$showViewer$76$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton2);
        Button bigButton3 = bigButton("✕ Fechar", false);
        bigButton3.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(52)));
        bigButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda114
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m243lambda$showViewer$77$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton3);
        frameLayout.addView(linearLayout);
        this.viewerTopBar = linearLayout;
        String hint = this.viewerList.size() > 1
                ? "Deslize para próxima/anterior · pinça para zoom · toque duplo alterna · "
                        + (this.viewerIndex + 1) + " de " + this.viewerList.size()
                : "Pinça para zoom · arraste para mover · toque duplo alterna";
        TextView text2 = text(hint, 13.0f, Ui.TEXT_DIM, false);
        text2.setGravity(17);
        FrameLayout.LayoutParams layoutParams5 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams5.gravity = 80;
        layoutParams5.setMargins(dp(16), 0, dp(16), dp(16));
        frameLayout.addView(text2, layoutParams5);
        this.viewerHint = text2;
        this.contentFrame.addView(frameLayout);
        // Prévia já no lugar (veio do deslize): mostra na hora, sem
        // piscada, enquanto a alta resolução carrega por cima.
        Bitmap enterBitmap = this.viewerEnterBitmapId != null
                && this.viewerEnterBitmapId.equals(this.viewerImage.id)
                ? this.viewerPreviewCache.get(this.viewerEnterBitmapId) : null;
        if (enterBitmap != null) {
            zoomImageView.setImageBitmap(enterBitmap);
            zoomImageView.resetZoom();
            progressBar.setVisibility(8);
            this.viewerEnterBitmapId = null;
            this.viewerEnterDirection = 0;
        } else if (this.viewerOpenAnimPending && this.viewerFromBitmap != null
                && !this.viewerFromBitmap.isRecycled()) {
            // miniatura já visível para o zoom de abertura não começar
            // vazio; a alta resolução entra por cima quando carregar
            zoomImageView.setImageBitmap(this.viewerFromBitmap);
            zoomImageView.resetZoom();
            progressBar.setVisibility(8);
        }
        if (this.viewerOpenAnimPending) {
            this.viewerOpenAnimPending = false;
            final android.graphics.Rect from = this.viewerFromRect;
            linearLayout.setAlpha(0f);
            text2.setAlpha(0f);
            linearLayout.animate().alpha(1f).setDuration(320L).start();
            text2.animate().alpha(1f).setDuration(320L).start();
            zoomImageView.post(() -> {
                int w = zoomImageView.getWidth();
                int h = zoomImageView.getHeight();
                if (w <= 0 || h <= 0) return;
                if (from != null && from.width() > 0 && from.height() > 0) {
                    // nasce no tamanho/posição da miniatura e cresce
                    // até o espaço natural da imagem na tela
                    zoomImageView.setPivotX(w / 2f);
                    zoomImageView.setPivotY(h / 2f);
                    float[] sc = viewerThumbScale(zoomImageView, from);
                    zoomImageView.setScaleX(sc[0]);
                    zoomImageView.setScaleY(sc[1]);
                    zoomImageView.setTranslationX(from.centerX() - w / 2f);
                    zoomImageView.setTranslationY(from.centerY() - h / 2f);
                } else {
                    zoomImageView.setScaleX(0.92f);
                    zoomImageView.setScaleY(0.92f);
                    zoomImageView.setAlpha(0f);
                }
                zoomImageView.animate()
                        .scaleX(1f).scaleY(1f)
                        .translationX(0f).translationY(0f).alpha(1f)
                        .setDuration(340L)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
                        .start();
            });
        }
        loadViewerPreviews(prevPreview, nextPreview);
        final Store.ImageItem decodeItem = this.viewerImage;
        this.thumbPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda115
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m245lambda$showViewer$79$comvictorvictorcriaMainActivity(progressBar, zoomImageView, decodeItem);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showWebImagePicker(final List<NetUtil.WebImage> list) {
        final HashSet hashSet = new HashSet();
        int i = !isLandscape() ? TAB_PROFILE : screenWidthDp() >= 900 ? 10 : 8;
        int i2 = !isLandscape() ? TAB_LESSONS : TAB_PROFILE;
        final int[] iArr = {i};
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(16), dp(8), dp(16), dp(8));
        StringBuilder sb = new StringBuilder();
        sb.append(list.size());
        sb.append(list.size() == 1 ? " imagem nesta tela" : " imagens nesta tela");
        linearLayout.addView(text(sb.toString(), 17.0f, Ui.TEXT, true));
        TextView text = text("Toque para selecionar. Sem limite de quantidade: uma, várias ou todas de uma vez. Elas baixam para uma pasta do app (não para a galeria) e funcionam offline e na Prancheta.", 12.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, dp(TAB_LESSONS), 0, dp(8));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        Button chip = chip("Selecionar todas", false);
        Button chip2 = chip("Limpar", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams.leftMargin = dp(8);
        chip2.setLayoutParams(layoutParams);
        final Button chip3 = chip("Grade: " + iArr[0], false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams2.leftMargin = dp(8);
        chip3.setLayoutParams(layoutParams2);
        final TextView text2 = text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
        text2.setGravity(8388613);
        linearLayout2.addView(chip);
        linearLayout2.addView(chip2);
        linearLayout2.addView(chip3);
        linearLayout2.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        final GridView gridView = new ElasticGridView(this);
        gridView.setNumColumns(iArr[0]);
        gridView.setHorizontalSpacing(dp(TAB_LESSONS));
        gridView.setVerticalSpacing(dp(TAB_LESSONS));
        gridView.setStretchMode(2);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setFastScrollEnabled(true);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        layoutParams3.topMargin = dp(8);
        gridView.setLayoutParams(layoutParams3);
        linearLayout.addView(gridView);
        final Button bigButton = bigButton("⬇  Baixar selecionadas", true);
        final Runnable runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showWebImagePicker$247(text2, hashSet, bigButton);
            }
        };
        final BaseAdapter baseAdapter = new BaseAdapter() { // from class: com.victor.victorcria.MainActivity.15
            @Override // android.widget.Adapter
            public int getCount() {
                return list.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i3) {
                return list.get(i3);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i3) {
                return i3;
            }

            @Override // android.widget.Adapter
            public View getView(int i3, View view, ViewGroup viewGroup) {
                FrameLayout frameLayout;
                ImageView imageView;
                View view2;
                TextView text3;
                if (view instanceof FrameLayout) {
                    frameLayout = (FrameLayout) view;
                    Object[] objArr = (Object[]) frameLayout.getTag();
                    imageView = (ImageView) objArr[0];
                    text3 = (TextView) objArr[1];
                    view2 = (View) objArr[2];
                } else {
                    frameLayout = new FrameLayout(MainActivity.this);
                    imageView = new ImageView(MainActivity.this);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackground(MainActivity.this.roundedBg(Ui.SURFACE_ALT, 8));
                    frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                    view2 = new View(MainActivity.this);
                    view2.setBackgroundColor(1426063360);
                    frameLayout.addView(view2, new FrameLayout.LayoutParams(-1, -1));
                    text3 = MainActivity.this.text("✓", 16.0f, Ui.ACCENT_TEXT, true);
                    text3.setGravity(17);
                    text3.setBackground(MainActivity.this.roundedBg(Ui.SELECT, 14));
                    FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(MainActivity.this.dp(28), MainActivity.this.dp(28));
                    layoutParams4.gravity = 8388661;
                    layoutParams4.setMargins(0, MainActivity.this.dp(MainActivity.TAB_LESSONS), MainActivity.this.dp(MainActivity.TAB_LESSONS), 0);
                    frameLayout.addView(text3, layoutParams4);
                    frameLayout.setTag(new Object[]{imageView, text3, view2});
                }
                frameLayout.setLayoutParams(new AbsListView.LayoutParams(-1, Math.max(MainActivity.this.dp(56), (MainActivity.this.getResources().getDisplayMetrics().widthPixels - MainActivity.this.dp(32)) / iArr[0])));
                boolean contains = hashSet.contains(Integer.valueOf(i3));
                text3.setVisibility(contains ? 0 : 8);
                view2.setVisibility(contains ? 0 : 8);
                frameLayout.setPadding(contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0, contains ? MainActivity.this.dp(3) : 0);
                frameLayout.setBackground(contains ? MainActivity.this.roundedBg(Ui.SELECT, 10) : null);
                MainActivity.this.loadWebThumbInto(imageView, (NetUtil.WebImage) list.get(i3), iArr[0]);
                return frameLayout;
            }
        };
        gridView.setAdapter((ListAdapter) baseAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda44
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i3, long j) {
                MainActivity.lambda$showWebImagePicker$248(hashSet, baseAdapter, runnable, adapterView, view, i3, j);
            }
        });
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$showWebImagePicker$249(list, hashSet, baseAdapter, runnable, view);
            }
        });
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$showWebImagePicker$250(hashSet, baseAdapter, runnable, view);
            }
        });
        chip3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$showWebImagePicker$251(iArr, i, i2, chip3, gridView, baseAdapter, view);
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(8), 0, 0);
        Button bigButton2 = bigButton("Cancelar", false);
        linearLayout3.addView(bigButton2, new LinearLayout.LayoutParams(0, dp(52), 1.0f));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, dp(52), 1.6f);
        layoutParams4.leftMargin = dp(8);
        bigButton.setLayoutParams(layoutParams4);
        linearLayout3.addView(bigButton);
        linearLayout.addView(linearLayout3);
        runnable.run();
        final AlertDialog create = themedDialog().setView(linearLayout).create();
        bigButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m246lambda$showWebImagePicker$253$comvictorvictorcriaMainActivity(hashSet, list, create, view);
            }
        });
        // Ao fechar a grade de download, volta para a rolagem de onde o
        // usuário estava nesta aba/página (a leitura automática e sites
        // de lista infinita às vezes deixavam a página no topo).
        final SocialTab pickerTab = this.activeSocialTab;
        final WebView pickerWebView = activeSocialWebView();
        final String pickerUrl = pickerWebView == null ? null : pickerWebView.getUrl();
        final int pickerScrollY = savedSocialScroll(pickerTab, pickerUrl);
        create.setOnDismissListener(dialog -> {
            if (pickerWebView == null || pickerUrl == null || pickerScrollY <= 0) return;
            if (pickerTab != null && pickerTab != this.activeSocialTab) return;
            if (!pickerUrl.equals(pickerWebView.getUrl())) return;
            if (pickerWebView.getScrollY() >= pickerScrollY - dp(48)) return;
            final int restoreGen = this.socialRestoreGen;
            for (long delay : new long[]{0L, 250L, 600L, 1200L, 2000L}) {
                pickerWebView.postDelayed(() -> {
                    if (restoreGen != this.socialRestoreGen) return;
                    if (!pickerUrl.equals(pickerWebView.getUrl())) return;
                    if (pickerWebView.getScrollY() >= pickerScrollY) return;
                    pickerWebView.scrollTo(0, pickerScrollY);
                    pickerWebView.evaluateJavascript(
                            "window.scrollTo(0," + pickerScrollY + ")", null);
                }, delay);
            }
        });
        create.show();
        if (create.getWindow() != null) {
            create.getWindow().setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.92f));
        }
    }

    private Button smallIconButton(String str, boolean z) {
        Button button = new Button(this);
        applyAppIcon(button, str, 22);
        button.setTextSize(16.0f);
        button.setTextColor(Ui.TEXT);
        button.setBackground(roundedBg(Ui.SURFACE_ALT, 14));
        button.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(40), dp(44));
        layoutParams.leftMargin = dp(TAB_PROFILE);
        button.setLayoutParams(layoutParams);
        button.setEnabled(z);
        button.setAlpha(z ? 1.0f : 0.35f);
        return button;
    }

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
        final int clampInt = clampInt(i, 0, max);
        if (clampInt == i2) {
            persistMiniPlayerPosition();
            return;
        }
        this.miniPlayerView.animate().cancel();
        this.miniPlayerView.setTranslationX(0.0f);
        this.miniPlayerView.animate().translationX(clampInt - i2).setDuration(180L).withEndAction(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda155
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m247x783a4475(clampInt);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: snoozeBreakReminder, reason: merged with bridge method [inline-methods] */
    public void m169x123547fa(int i) {
        String str = null;
        long currentTimeMillis = System.currentTimeMillis();
        this.store.breakRemindersEnabled = true;
        this.store.nextBreakReminderAt = StudyUtil.snoozeAt(currentTimeMillis, i);
        this.store.breakPauseEndsAt = 0L;
        this.store.breakSnoozeCount++;
        this.store.save();
        int moodForSnoozes = StudyUtil.moodForSnoozes(this.store.breakSnoozeCount);
        this.mascotShowing = false;
        scheduleBreakAlarms();
        if (moodForSnoozes == 2) {
            str = "Tá bom, safado… mas volto em " + i + " min e volto brava 😡";
        } else if (moodForSnoozes == 1) {
            str = "Hmm… volto em " + i + " min, safado 😤";
        } else {
            str = "Beleza, volto em " + i + " min 😏";
        }
        final String fStr = str;
        shakeMascotCard(moodForSnoozes, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda183
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m248x16d140d8(fStr);
            }
        });
    }

    private LinearLayout socialLinkRow(final Store.SocialLink socialLink) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(dp(12), dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(8);
        linearLayout.setLayoutParams(layoutParams);
        TextView text = text(socialLink.name.isEmpty() ? "?" : socialLink.name.substring(0, 1).toUpperCase(Locale.ROOT), 18.0f, Ui.ACCENT_TEXT, true);
        text.setGravity(17);
        text.setBackground(roundedBg(Ui.SELECT, 22));
        text.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        linearLayout.addView(text);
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
        smallIconButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m249lambda$socialLinkRow$210$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.addView(smallIconButton);
        Button smallIconButton2 = smallIconButton("✎", true);
        smallIconButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m250lambda$socialLinkRow$211$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.addView(smallIconButton2);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m251lambda$socialLinkRow$212$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda21
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return MainActivity.this.m252lambda$socialLinkRow$213$comvictorvictorcriaMainActivity(socialLink, view);
            }
        });
        return linearLayout;
    }

    private WebChromeClient socialWebChromeClient(boolean z) {
        return new AnonymousClass13(z);
    }

    private WebViewClient socialWebViewClient(final boolean z) {
        return socialWebViewClient(z, null);
    }

    private WebViewClient socialWebViewClient(final boolean z, final SocialTab tab) {
        return new WebViewClient() { // from class: com.victor.victorcria.MainActivity.12
            @Override // android.webkit.WebViewClient
            public void onPageFinished(WebView webView, String str) {
                try {
                    webView.evaluateJavascript(AdBlock.COSMETIC_JS, null);
                } catch (Exception ignored) { }
                if (z) {
                    MainActivity.this.socialPopupUrl = str == null ? "" : str;
                    MainActivity.this.updateSocialPopupTitle(str, webView.getTitle());
                    int denseColumnsFor = MainActivity.this.denseColumnsFor(str);
                    if (denseColumnsFor > 2 && !MainActivity.this.denseCssFailedDomains.contains(MainActivity.denseDomainKey(str))) {
                        MainActivity.this.applyDenseGridCss(denseColumnsFor);
                    }
                } else {
                    boolean isActiveTab = tab == null
                            || tab == MainActivity.this.activeSocialTab;
                    // página desta aba fica salva NELA, mesmo se o usuário
                    // já trocou para outro site (sem sobrescrever o outro);
                    // sem gravar rolagem: ela ainda vai ser restaurada
                    if (tab != null) MainActivity.this.rememberSocialTab(tab, false);
                    if (!isActiveTab) {
                        if (tab != null) tab.loading = false;
                        try { CookieManager.getInstance().flush(); } catch (Exception ignored) { }
                        return;
                    }
                    if (MainActivity.this.socialWebProgress != null) {
                        MainActivity.this.socialWebProgress.setVisibility(8);
                    }
                    MainActivity.this.updateSocialChrome(str, webView.getTitle());
                    MainActivity.this.refreshDenseButton();
                    int denseColumnsFor2 = MainActivity.this.denseColumnsFor(str);
                    if (denseColumnsFor2 > 2 && MainActivity.this.socialPopupWebView == null && !MainActivity.this.denseCssFailedDomains.contains(MainActivity.denseDomainKey(str))) {
                        // grade ANTES de restaurar: o CSS muda a altura e o
                        // mesmo y passaria a ser outro conteúdo (salto)
                        MainActivity.this.applyDenseGridCss(denseColumnsFor2);
                    }
                    int savedScroll = MainActivity.this.savedSocialScroll(tab, str);
                    if (savedScroll > 0) {
                        final int sy = savedScroll;
                        final String forUrl = str;
                        final int restoreGen = MainActivity.this.socialRestoreGen;
                        // lista infinita cresce aos poucos: tenta por mais
                        // tempo, mas qualquer toque do usuário cancela
                        // (socialRestoreGen muda no ACTION_DOWN)
                        for (long delay : new long[]{0L, 200L, 500L, 1000L, 1800L, 2800L}) {
                            webView.postDelayed(() -> {
                                if (restoreGen != MainActivity.this.socialRestoreGen) return;
                                if (tab != null && tab != MainActivity.this.activeSocialTab) return;
                                if (!forUrl.equals(webView.getUrl())) return;
                                if (webView.getScrollY() >= sy) return;
                                webView.scrollTo(0, sy);
                                webView.evaluateJavascript("window.scrollTo(0," + sy + ")", null);
                            }, delay);
                        }
                        // só libera o salvamento contínuo depois do restore,
                        // senão scrollTo clampado sobrescreve a posição salva
                        webView.postDelayed(() -> {
                            if (forUrl.equals(webView.getUrl())) {
                                if (tab != null) tab.loading = false;
                                MainActivity.this.socialMainLoading = false;
                                MainActivity.this.rememberSocialTab(tab);
                            }
                        }, 2900L);
                    } else {
                        if (tab != null) tab.loading = false;
                        MainActivity.this.socialMainLoading = false;
                    }
                }
                try {
                    CookieManager.getInstance().flush();
                } catch (Exception unused) {
                }
            }

            @Override // android.webkit.WebViewClient
            public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
                if (!z && tab != null && tab != MainActivity.this.activeSocialTab) {
                    tab.loading = true;
                    return;
                }
                if (!z && tab != null) tab.loading = true;
                if (!z && MainActivity.this.scrollCollectActive) {
                    // navegar/recarregar/voltar mata o intervalo JS da página
                    // antiga: sem cancelar, o estado ficava preso e a grade
                    // abria depois com imagens da página errada
                    MainActivity.this.cancelScrollCollect(false);
                }
                if (!z) MainActivity.this.socialMainLoading = true;
                if (!z && MainActivity.this.socialWebProgress != null) {
                    MainActivity.this.socialWebProgress.setVisibility(0);
                }
                if (!z) {
                    MainActivity.this.updateSocialChrome(str, webView.getTitle());
                    return;
                }
                MainActivity.this.socialPopupUrl = str == null ? "" : str;
                MainActivity.this.updateSocialPopupTitle(str, webView.getTitle());
            }

            @Override // android.webkit.WebViewClient
            public void doUpdateVisitedHistory(WebView webView, String str, boolean z2) {
                // troca de tela SPA (pushState, ex.: Pinterest) nao dispara
                // onPageStarted: sem isto a leitura misturava duas pastas
                if (!z && MainActivity.this.scrollCollectActive && str != null
                        && !str.equals(MainActivity.this.scrollCollectUrl)) {
                    MainActivity.this.cancelScrollCollect(false);
                }
                // e sem isto o caminho SPA nunca era salvo: ao voltar, o
                // site reabria na página inicial em vez de onde parou.
                // Grava só na aba dona desta WebView.
                if (!z && tab != null && str != null && NetUtil.isHttpUrl(str)
                        && str.equals(webView.getUrl())) {
                    MainActivity.this.rememberSocialTab(tab, false);
                    if (tab == MainActivity.this.activeSocialTab) {
                        MainActivity.this.updateSocialChrome(str, webView.getTitle());
                    }
                }
            }

            @Override // android.webkit.WebViewClient
            public void onReceivedError(WebView webView, WebResourceRequest webResourceRequest, WebResourceError webResourceError) {
                if (!z && tab != null && tab != MainActivity.this.activeSocialTab) return;
                if (webResourceRequest.isForMainFrame()) {
                    MainActivity.this.toast("Não consegui carregar a página. Confira a internet e toque em ⟳ para tentar de novo.");
                }
            }

            @Override // android.webkit.WebViewClient
            public void onReceivedSslError(WebView webView, SslErrorHandler sslErrorHandler, SslError sslError) {
                sslErrorHandler.cancel();
                MainActivity.this.toast("A página apresentou um erro de segurança (SSL) e foi bloqueada.");
            }

            @Override // android.webkit.WebViewClient
            public android.webkit.WebResourceResponse shouldInterceptRequest(
                    WebView webView, WebResourceRequest request) {
                try {
                    if (AdBlock.shouldBlock(request.getUrl().toString(),
                            request.isForMainFrame())) {
                        return new android.webkit.WebResourceResponse(
                                "text/plain", "utf-8",
                                new java.io.ByteArrayInputStream(new byte[0]));
                    }
                } catch (Exception ignored) { }
                return super.shouldInterceptRequest(webView, request);
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
                return MainActivity.this.handleSocialNavigation(webView, webResourceRequest.getUrl().toString());
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, String str) {
                return MainActivity.this.handleSocialNavigation(webView, str);
            }
        };
    }

    private void startFolderImagesImport() {
        chooseDestinationFolder(null, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda31
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m253xaab118b3((Store.Topic) obj);
            }
        });
    }

    private void startMascotIdle(View view) {
        stopMascotIdleAnimation();
        if (animationsReduced() || view == null) {
            return;
        }
        ObjectAnimator ofFloat = ObjectAnimator.ofFloat(view, "translationY", 0.0f, -dp(7), 0.0f);
        ofFloat.setDuration(1700L);
        ofFloat.setRepeatCount(-1);
        ofFloat.setInterpolator(new AccelerateDecelerateInterpolator());
        ObjectAnimator ofFloat2 = ObjectAnimator.ofFloat(view, "rotation", -1.6f, 1.6f, -1.6f);
        ofFloat2.setDuration(2300L);
        ofFloat2.setRepeatCount(-1);
        ofFloat2.setInterpolator(new AccelerateDecelerateInterpolator());
        AnimatorSet animatorSet = new AnimatorSet();
        this.mascotIdleAnimator = animatorSet;
        animatorSet.playTogether(ofFloat, ofFloat2);
        this.mascotIdleAnimator.setStartDelay(480L);
        this.mascotIdleAnimator.start();
    }

    private void startMediaMonitoring() {
        if (this.mediaSessionManager == null) {
            this.mediaSessionManager = (MediaSessionManager) getSystemService("media_session");
        }
        this.mainHandler.removeCallbacks(this.miniPlayerTicker);
        this.mainHandler.post(this.miniPlayerTicker);
        if (this.mediaSessionManager == null || this.mediaMonitoring || !hasNotificationListenerAccess()) {
            return;
        }
        try {
            this.mediaSessionManager.addOnActiveSessionsChangedListener(this.sessionsListener, new ComponentName(this, (Class<?>) MediaListenerService.class), this.mainHandler);
            this.mediaMonitoring = true;
        } catch (Exception unused) {
            this.mediaMonitoring = false;
        }
    }

    private void startPinterestImport(String str) {
        final String normalizePinterestUrl = NetUtil.normalizePinterestUrl(str);
        if (normalizePinterestUrl.isEmpty() || !NetUtil.isPinterestUrl(normalizePinterestUrl)) {
            toast("Cole um link do Pinterest. Ex.: pinterest.com/seuusuario/minha-pasta/");
            return;
        }
        this.store.pinterestUrl = normalizePinterestUrl;
        this.store.save();
        if (!isOnline()) {
            themedDialog().setTitle("Sem internet").setMessage("Baixar do Pinterest precisa de internet. Depois de baixadas, as imagens ficam salvas no app e funcionam 100% offline, inclusive na Prancheta.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        final ImportProgress showImportProgress = showImportProgress("Pinterest");
        updateImportProgress(showImportProgress, "Abrindo a página pública e procurando as imagens…", 0, 0);
        this.ioPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda173
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m258x1a6d3642(normalizePinterestUrl, showImportProgress);
            }
        });
    }

    private void startReorderDrag(View view, int i, BaseAdapter baseAdapter) {
        this.dragFromPosition = i;
        this.dragChanged = false;
        view.performHapticFeedback(0);
        if (view.startDragAndDrop(ClipData.newPlainText("reorganizar", ""), new ReorderShadowBuilder(view, Math.round(this.lastGridTouchX - view.getLeft()), Math.round(this.lastGridTouchY - view.getTop())), Integer.valueOf(i), 0)) {
            baseAdapter.notifyDataSetChanged();
        } else {
            this.dragFromPosition = -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int stepDenseLevel(int i, int i2) {
        int i3 = 0;
        int i4 = 0;
        while (true) {
            int[] iArr = DENSE_LEVELS;
            if (i3 >= iArr.length) {
                return iArr[Math.max(0, Math.min(iArr.length - 1, i4 + i2))];
            }
            if (iArr[i3] <= i) {
                i4 = i3;
            }
            i3++;
        }
    }

    private void stopMascotIdleAnimation() {
        AnimatorSet animatorSet = this.mascotIdleAnimator;
        if (animatorSet != null) {
            animatorSet.cancel();
            this.mascotIdleAnimator = null;
        }
    }

    private void stopMediaMonitoring() {
        this.mainHandler.removeCallbacks(this.miniPlayerTicker);
        MediaSessionManager mediaSessionManager = this.mediaSessionManager;
        if (mediaSessionManager != null && this.mediaMonitoring) {
            try {
                mediaSessionManager.removeOnActiveSessionsChangedListener(this.sessionsListener);
            } catch (Exception unused) {
            }
            this.mediaMonitoring = false;
        }
        attachMediaController(null);
    }

    private static String stripPdfExtension(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "Sem título";
        }
        String trim = str.trim();
        if (trim.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            trim = trim.substring(0, trim.length() - 4).trim();
        }
        return trim.isEmpty() ? "Sem título" : trim;
    }

    private LinearLayout studyItemRow(final Store.StudyItem studyItem, final int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(dp(12), dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(8);
        linearLayout.setLayoutParams(layoutParams);
        View view = new View(this);
        view.setBackground(roundedBg(PRIORITY_COLORS[studyItem.priority], TAB_LESSONS));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(TAB_PROFILE), dp(44));
        layoutParams2.rightMargin = dp(12);
        view.setLayoutParams(layoutParams2);
        linearLayout.addView(view);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        TextView text = text(studyItem.title, 17.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text);
        StringBuilder sb = new StringBuilder("Prioridade ");
        String[] strArr = PRIORITY_LABELS;
        sb.append(strArr[studyItem.priority].toLowerCase(Locale.ROOT));
        linearLayout2.addView(text(sb.toString(), 12.0f, Ui.TEXT_DIM, false));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(priorityBadge(studyItem.priority, strArr[studyItem.priority]));
        Button smallIconButton = smallIconButton("↑", i > 0);
        smallIconButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda261
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                MainActivity.this.m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(i, view2);
            }
        });
        linearLayout.addView(smallIconButton);
        Button smallIconButton2 = smallIconButton("↓", i < this.store.studyItems.size() - 1);
        smallIconButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda262
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                MainActivity.this.m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(i, view2);
            }
        });
        linearLayout.addView(smallIconButton2);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda263
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                MainActivity.this.m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(studyItem, view2);
            }
        });
        return linearLayout;
    }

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

    private void toggleAppFullscreen() {
        this.appFullscreen = !this.appFullscreen;
        if (!this.appFullscreen && this.root != null) {
            for (int i = this.root.getChildCount() - 1; i >= 0; i--) {
                if ("vc-eye".equals(this.root.getChildAt(i).getTag())) this.root.removeViewAt(i);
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

    private LinearLayout tabsHeader() {
        if (this.appFullscreen) {
            // sem barra: o 🙈 flutua sobre o conteúdo (prancheta em 100% da tela)
            this.root.post(() -> {
                if (!this.appFullscreen) return; // desligou antes do post rodar
                // mesmo 👁️, na mesma posição, com 50% de opacidade no tela cheia
                for (int i = this.root.getChildCount() - 1; i >= 0; i--) {
                    if ("vc-eye".equals(this.root.getChildAt(i).getTag())) this.root.removeViewAt(i);
                }
                Button eyeOff = chip("👁️", true);
                eyeOff.setTag("vc-eye");
                eyeOff.setAlpha(0.5f);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(54), dp(54),
                        android.view.Gravity.TOP | android.view.Gravity.END);
                lp.setMargins(0, dp(10), dp(12), 0);
                eyeOff.setLayoutParams(lp);
                eyeOff.setOnClickListener(v -> toggleAppFullscreen());
                this.root.addView(eyeOff);
            });
            LinearLayout empty = new LinearLayout(this);
            empty.setLayoutParams(new LinearLayout.LayoutParams(-1, 0));
            return empty;
        }
        // Layout estilo Telegram: foto de perfil + ☰ menu + título da aba + 🎨 tema + 👁️
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(0);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        android.graphics.drawable.GradientDrawable barBg = themePhotoOn()
                ? glassGradient(Ui.SURFACE, 0, 226) : monoGradient(Ui.SURFACE, 0);
        barBg.setCornerRadii(new float[]{0, 0, 0, 0, dp(24), dp(24), dp(24), dp(24)});
        bar.setBackground(barBg);
        bar.setElevation(dp(3));
        FrameLayout avatar = avatarView(42, 18.0f);
        avatar.setOnClickListener(v -> { this.tab = TAB_PROFILE; this.currentTopic = null; render(); });
        bar.addView(avatar);
        Button menu = chip("☰", false);
        menu.setTextSize(20.0f);
        LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(dp(52), dp(52));
        menuLp.leftMargin = dp(10);
        menu.setLayoutParams(menuLp);
        menu.setOnClickListener(v -> showMainMenu());
        bar.addView(menu);
        if (this.tab == TAB_PROFILE) {
            Button exit = chip("🚪", false);
            exit.setTextSize(20.0f);
            LinearLayout.LayoutParams exitLp = new LinearLayout.LayoutParams(dp(52), dp(52));
            exitLp.leftMargin = dp(8);
            exit.setLayoutParams(exitLp);
            exit.setOnClickListener(v -> confirmExit());
            bar.addView(exit);
        }
        String[] names = {"Imagens", "Pastas", "Prancheta", "Livros", "Aulas", "Cores", "Perfil", "Inspiração", "Ajuda", "Histórico de links", "Backup"};
        String title = (this.tab >= 0 && this.tab < names.length) ? names[this.tab] : "VICTOR CRIA";
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(1);
        titleBox.setPadding(dp(12), 0, 0, 0);
        titleBox.addView(text(title, 19.0f, Ui.TEXT, true));
        titleBox.addView(text("VICTOR CRIA", 11.0f, Ui.TEXT_DIM, true));
        bar.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button palette = chip("🎨", false);
        palette.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        palette.setOnClickListener(v -> showThemePicker());
        bar.addView(palette);
        Button eye = chip("👁️", false);
        eye.setOnClickListener(v -> toggleAppFullscreen());
        LinearLayout.LayoutParams eyeLp = new LinearLayout.LayoutParams(dp(52), dp(52));
        eyeLp.leftMargin = dp(8);
        eye.setLayoutParams(eyeLp);
        bar.addView(eye);
        return bar;
    }

    /** Confirmação de saída com o mascote escolhido. */
    private void confirmExit() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(6));
        if (isPatoncio()) {
            GifView gv = new GifView(this, "mascotes/patoncio-sair.gif");
            gv.setLayoutParams(new LinearLayout.LayoutParams(dp(170), dp(170)));
            box.addView(gv);
        } else {
            box.addView(mascotImageView(170));
        }
        TextView q = text(isPatoncio()
                ? "Tem certeza que quer sair? 🦆"
                : "Tem certeza que quer sair, safado? 😏", 17.0f, Ui.TEXT, true);
        q.setGravity(android.view.Gravity.CENTER);
        q.setPadding(0, dp(10), 0, 0);
        box.addView(q);
        themedDialog().setView(box)
            .setPositiveButton("Sim", (d, w) -> finish())
            .setNegativeButton("Não", null)
            .show();
    }

    @Override
    public void onBackPressed() {
        if (this.viewerOpen) {
            closeViewerAnimated();
            return;
        }
        if (this.mainMenuOverlay != null) {
            closeMainMenuAnimated(null);
            return;
        }
        // voltar na tela principal = sair: pergunta com o mascote
        if (this.currentTopic == null && !this.readerOpen && !this.viewerOpen
                && !this.trashOpen && !this.socialWebOpen && !this.boardOpen) {
            confirmExit();
        } else {
            super.onBackPressed();
        }
    }

    /** Menu ☰ estilo Telegram: gaveta com todas as abas; tocar abre a aba em tela cheia. */
    private java.util.List<Integer> menuOrder() {
        java.util.List<Integer> order = new java.util.ArrayList<>();
        String saved = getSharedPreferences("victorcria", MODE_PRIVATE).getString("menu_order", "");
        if (saved != null && !saved.isEmpty()) {
            for (String part : saved.split(",")) {
                try { int v = Integer.parseInt(part.trim()); if (v >= 0 && v < 11 && !order.contains(v)) order.add(v); }
                catch (Exception ignored) {}
            }
        }
        for (int i = 0; i < 11; i++) if (!order.contains(i)) order.add(i);
        return order;
    }

    private void saveMenuOrder(java.util.List<Integer> order) {
        StringBuilder sb = new StringBuilder();
        for (int v : order) { if (sb.length() > 0) sb.append(","); sb.append(v); }
        getSharedPreferences("victorcria", MODE_PRIVATE).edit().putString("menu_order", sb.toString()).apply();
    }

    private void closeMainMenuImmediately() {
        if (this.mainMenuOverlay != null && this.mainMenuOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.mainMenuOverlay.getParent()).removeView(this.mainMenuOverlay);
        }
        this.mainMenuOverlay = null;
        this.mainMenuDrawer = null;
        this.mainMenuScrim = null;
        this.mainMenuClosing = false;
        recycleMenuBlur();
    }

    private void closeMainMenuAnimated(Runnable after) {
        if (this.mainMenuOverlay == null) {
            if (after != null) after.run();
            return;
        }
        if (this.mainMenuClosing) {
            if (after != null) this.mainHandler.postDelayed(after, 240L);
            return;
        }
        this.mainMenuClosing = true;
        final FrameLayout overlay = this.mainMenuOverlay;
        final LinearLayout drawer = this.mainMenuDrawer;
        final View scrim = this.mainMenuScrim;
        // a tela nova começa a assentar enquanto a gaveta sai por cima:
        // movimento coordenado, sem esperar a gaveta sumir para trocar
        if (after != null) this.mainHandler.postDelayed(after, 110L);
        if (scrim != null) {
            scrim.animate().cancel();
            scrim.animate().alpha(0.0f).setDuration(220L)
                    .setInterpolator(motionAccelerate()).start();
        }
        if (drawer == null) {
            closeMainMenuImmediately();
            return;
        }
        float outX = -(drawer.getWidth() > 0 ? drawer.getWidth()
                : getResources().getDisplayMetrics().widthPixels * 0.82f);
        drawer.animate().cancel();
        drawer.animate().translationX(outX).alpha(0.94f)
                .setDuration(230L).setInterpolator(motionAccelerate())
                .withEndAction(() -> {
                    if (overlay.getParent() instanceof ViewGroup) {
                        ((ViewGroup) overlay.getParent()).removeView(overlay);
                    }
                    if (this.mainMenuOverlay == overlay) {
                        this.mainMenuOverlay = null;
                        this.mainMenuDrawer = null;
                        this.mainMenuScrim = null;
                        this.mainMenuClosing = false;
                        recycleMenuBlur();
                    }
                }).start();
    }

    private void showMainMenu() {
        if (this.mainMenuOverlay != null || this.root == null) return;
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
                          "💾  Backup"};
        LinearLayout drawer = new LinearLayout(this);
        drawer.setOrientation(1);
        drawer.setPadding(dp(16), dp(16), dp(16), dp(16));
        android.graphics.drawable.GradientDrawable drawerBg = glassGradient(Ui.SURFACE, 0, 232);
        drawerBg.setCornerRadii(new float[]{0, 0, dp(32), dp(32), dp(32), dp(32), 0, 0});
        drawer.setBackground(drawerBg);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(0);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(avatarView(54, 22.0f));
        LinearLayout who = new LinearLayout(this);
        who.setOrientation(1);
        who.setPadding(dp(12), 0, 0, 0);
        who.addView(text(this.store.profileName == null || this.store.profileName.trim().isEmpty()
                ? "Victor" : this.store.profileName.trim(), 18.0f, Ui.TEXT, true));
        who.addView(text("VICTOR CRIA · segure e arraste para reordenar", 11.0f, Ui.TEXT_DIM, false));
        head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
        drawer.addView(head);
        View divider = new View(this);
        divider.setBackground(monoGradient(Ui.SURFACE_ALT, 1));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, dp(1));
        divLp.setMargins(0, dp(14), 0, dp(10));
        drawer.addView(divider, divLp);
        final java.util.List<Integer> order = menuOrder();
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(1);
        ScrollView drawerScroll = new ElasticScrollView(this);
        drawerScroll.setVerticalScrollBarEnabled(false);
        drawerScroll.addView(listBox);
        drawer.addView(drawerScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            listBox.removeAllViews();
            for (int pos = 0; pos < order.size(); pos++) {
                final int tabIndex = order.get(pos);
                final int myPos = pos;
                Button item = bigButton(names[tabIndex], this.tab == tabIndex && this.currentTopic == null);
                item.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                item.setPadding(dp(16), 0, dp(16), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(50));
                lp.bottomMargin = dp(5);
                item.setLayoutParams(lp);
                item.setOnClickListener(v -> closeMainMenuAnimated(() -> {
                    this.tab = tabIndex;
                    this.currentTopic = null;
                    render();
                }));
                // segurar e arrastar para cima/baixo reordena (salvo ao soltar;
                // reconstruir a lista no meio do toque matava o gesto)
                item.setOnTouchListener(new View.OnTouchListener() {
                    private float startY; private float lastDy; private boolean dragging;
                    @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                            startY = e.getRawY(); lastDy = 0f; dragging = false;
                        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                            float dy = e.getRawY() - startY;
                            if (!dragging && Math.abs(dy) > dp(24)) {
                                dragging = true;
                                v.animate().cancel();
                                v.setAlpha(0.88f);
                                v.setScaleX(1.015f);
                                v.setScaleY(1.015f);
                                v.setElevation(dp(6));
                                v.bringToFront();
                            }
                            if (dragging) {
                                lastDy = dy;
                                float maxDy = (order.size() - 1 - myPos) * dp(55);
                                float minDy = -myPos * dp(55);
                                v.setTranslationY(Math.max(minDy, Math.min(maxDy, dy)));
                                return true;
                            }
                        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP
                                || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                            if (dragging) {
                                boolean cancelled = e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL;
                                int shift = cancelled ? 0 : Math.round(lastDy / dp(55));
                                final int target = Math.max(0, Math.min(order.size() - 1, myPos + shift));
                                float settleY = (target - myPos) * dp(55);
                                v.animate().cancel();
                                v.animate().translationY(settleY).alpha(1.0f)
                                        .scaleX(1.0f).scaleY(1.0f)
                                        .setDuration(170L).setInterpolator(motionDecelerate())
                                        .withEndAction(() -> {
                                            v.setTranslationY(0f);
                                            v.setElevation(0f);
                                            if (target != myPos) {
                                                order.remove(myPos);
                                                order.add(target, tabIndex);
                                                saveMenuOrder(order);
                                            }
                                            rebuild[0].run();
                                        }).start();
                                dragging = false;
                                return true;
                            }
                            v.setAlpha(1.0f);
                            v.setTranslationY(0f);
                        }
                        return false;
                    }
                });
                listBox.addView(item);
            }
        };
        rebuild[0].run();
        Button close = chip("✕ Fechar menu", false);
        close.setOnClickListener(v -> closeMainMenuAnimated(null));
        drawer.addView(close);
        int width = Math.min(dp(360), (int) (getResources().getDisplayMetrics().widthPixels * 0.82f));
        FrameLayout overlay = new FrameLayout(this);
        overlay.setElevation(dp(24));
        // fundo desfocado (vidro fosco): captura leve já borrada + véu escuro
        recycleMenuBlur();
        this.mainMenuBlurBitmap = captureBlurredBackdrop();
        if (this.mainMenuBlurBitmap != null) {
            ImageView blurBg = new ImageView(this);
            blurBg.setImageBitmap(this.mainMenuBlurBitmap);
            blurBg.setScaleType(ImageView.ScaleType.FIT_XY);
            blurBg.setAlpha(0.0f);
            overlay.addView(blurBg, new FrameLayout.LayoutParams(-1, -1));
            blurBg.animate().alpha(1.0f).setDuration(260L)
                    .setInterpolator(motionDecelerate()).start();
        }
        View scrim = new View(this);
        scrim.setBackgroundColor(0x4D000000);
        scrim.setAlpha(0.0f);
        scrim.setOnClickListener(v -> closeMainMenuAnimated(null));
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        drawer.setElevation(dp(16));
        drawer.setAlpha(0.96f);
        drawer.setTranslationX(-width);
        overlay.addView(drawer, new FrameLayout.LayoutParams(
                width, android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.Gravity.START | android.view.Gravity.TOP));
        this.mainMenuOverlay = overlay;
        this.mainMenuDrawer = drawer;
        this.mainMenuScrim = scrim;
        this.mainMenuClosing = false;
        this.root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        scrim.animate().alpha(1.0f).setDuration(260L)
                .setInterpolator(motionDecelerate()).start();
        drawer.animate().translationX(0.0f).alpha(1.0f)
                .setDuration(300L).setInterpolator(motionDecelerate()).start();
    }

    /** 🎨 Paleta do app: cores de fundo, superfícies/abas e destaque. */
    private void showThemePicker() {
        String[][] themes = {
            {"⚫ Preto clássico", "#000000", "#161616", "#FFFFFF"},
            {"🟣 Roxo necromante", "#12081F", "#241040", "#B388FF"},
            {"🔵 Azul Telegram", "#0E1621", "#17212B", "#2AABEE"},
            {"🟢 Verde menta", "#071410", "#10231B", "#3DDC97"},
            {"🟠 Laranja quente", "#170D05", "#2A1A0C", "#FF9800"},
            {"🔴 Vermelho vinho", "#170608", "#2A1014", "#EF5350"},
            {"⚪ Claro papel", "#F5F1E8", "#FFFFFF", "#5D4037"},
            {"🌸 Rosa suave", "#1A0B14", "#2E1524", "#F48FB1"},
            {"🩵 Ciano gelo", "#04141A", "#0B2630", "#4DD0E1"},
            {"🟡 Amarelo mostarda", "#171204", "#2B2108", "#FFCA28"},
            {"🟤 Marrom café", "#140B06", "#28180E", "#BCAAA4"},
            {"🩶 Cinza grafite", "#101114", "#1E2026", "#B0BEC5"},
            {"🟪 Magenta neon", "#18041C", "#2E0A36", "#E040FB"},
            {"🌊 Oceano profundo", "#020D1A", "#07203A", "#40C4FF"},
            {"🌿 Floresta", "#061206", "#10240F", "#69F0AE"},
            {"🍑 Pêssego claro", "#FFF3E8", "#FFFFFF", "#E65100"},
            {"🪻 Lavanda clara", "#EDE7F6", "#FFFFFF", "#5E35B1"},
            {"❄️ Branco gelo", "#ECEFF1", "#FFFFFF", "#0277BD"}
        };
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        final AlertDialog[] holder = new AlertDialog[1];
        for (String[] t : themes) {
            Button b = bigButton(t[0], false);
            b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            b.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.bottomMargin = dp(6);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                saveTheme(t[1], t[2], t[3]);
                if (holder[0] != null) holder[0].dismiss();
                toast("Tema aplicado: " + t[0]);
                render();
            });
            box.addView(b);
        }
        Button photoTheme = bigButton(this.themePhotoActive
                ? "🖼️ Tema por foto (ativo)" : "🖼️ Tema por foto", true);
        LinearLayout.LayoutParams photoLp = new LinearLayout.LayoutParams(-1, dp(52));
        photoLp.bottomMargin = dp(6);
        photoTheme.setLayoutParams(photoLp);
        photoTheme.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            showPhotoTheme();
        });
        box.addView(photoTheme);
        Button custom = bigButton("🎛️ Cor personalizada (saturação e exposição)", true);
        custom.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            showCustomTheme();
        });
        box.addView(custom);
        box.addView(text("O tema muda fundo, abas, sub-abas e botões do app inteiro e fica salvo. No tema por foto, a foto vira o fundo (nítida ou desfocada, você regula o borrão) e as cores combinam com ela.", 12.0f, Ui.TEXT_DIM, false));
        ScrollView themeScroll = new ElasticScrollView(this);
        themeScroll.addView(box);
        holder[0] = themedDialog()
            .setTitle("🎨 Cores do app")
            .setView(themeScroll)
            .setNegativeButton("✕ Fechar", null)
            .show();
    }

    /** Cor personalizada: matiz, saturação e exposição, com prévia ao vivo. */
    private void showCustomTheme() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(18), dp(10), dp(18), dp(10));
        final float[] hsv = {265f, 0.75f, 0.85f};
        View preview = new View(this);
        preview.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(64)));
        box.addView(preview);
        TextView info = text("", 13.0f, Ui.TEXT_DIM, false);
        info.setPadding(0, dp(8), 0, dp(4));
        box.addView(info);
        String[] labels = {"Matiz (cor)", "Saturação", "Exposição (brilho)"};
        int[] maxes = {360, 100, 100};
        Runnable[] refresh = new Runnable[1];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            box.addView(text(labels[i], 14.0f, Ui.TEXT, true));
            android.widget.SeekBar bar = new android.widget.SeekBar(this);
            bar.setMax(maxes[i]);
            bar.setProgress(idx == 0 ? 265 : idx == 1 ? 75 : 85);
            bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                    hsv[idx] = idx == 0 ? prog : prog / 100f;
                    refresh[0].run();
                }
                @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { }
                @Override public void onStopTrackingTouch(android.widget.SeekBar sb) { }
            });
            box.addView(bar);
        }
        refresh[0] = () -> {
            int accent = android.graphics.Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
            int bg = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.85f), hsv[2] * 0.14f});
            int surface = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.8f), hsv[2] * 0.26f});
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{bg, surface, accent});
            gd.setCornerRadius(dp(16));
            preview.setBackground(gd);
            info.setText(String.format(java.util.Locale.US,
                "Matiz %.0f° · Saturação %.0f%% · Exposição %.0f%%", hsv[0], hsv[1] * 100, hsv[2] * 100));
        };
        refresh[0].run();
        themedDialog()
            .setTitle("🎛️ Cor personalizada")
            .setView(box)
            .setPositiveButton("Aplicar tema", (d, w) -> {
                int accent = android.graphics.Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
                int bg = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.85f), hsv[2] * 0.14f});
                int surface = android.graphics.Color.HSVToColor(new float[]{hsv[0], Math.min(1f, hsv[1] * 0.8f), hsv[2] * 0.26f});
                saveTheme(String.format("#%06X", bg & 0xFFFFFF),
                          String.format("#%06X", surface & 0xFFFFFF),
                          String.format("#%06X", accent & 0xFFFFFF));
                toast("Tema personalizado aplicado 🎨");
                render();
            })
            .setNegativeButton("✕ Cancelar", null)
            .show();
    }

    private void saveTheme(String bg, String surface, String accent) {
        // tema de cor (pronto ou personalizado) desliga a foto de fundo
        getSharedPreferences("victorcria", MODE_PRIVATE).edit()
            .putString("theme_bg", bg).putString("theme_surface", surface)
            .putString("theme_accent", accent)
            .putBoolean("theme_photo", false).apply();
        applySavedTheme();
        applyThemePhotoBackground();
        refreshFloatingThemeSurfaces();
    }

    private void refreshFloatingThemeSurfaces() {
        if (this.root != null) this.root.setBackground(screenBg());
        if (this.miniPlayerExpanded != null)
            this.miniPlayerExpanded.setBackground(glassGradient(Ui.SURFACE, 24, 242));
        if (this.miniPlayerPill != null)
            this.miniPlayerPill.setBackground(glassGradient(Ui.SURFACE, 26, 242));
        if (this.mascotContent != null)
            this.mascotContent.setBackground(glassGradient(Ui.SURFACE, 26, 242));
        if (this.miniPlayerTitle != null) this.miniPlayerTitle.setTextColor(Ui.TEXT);
        if (this.miniPlayerArtist != null) this.miniPlayerArtist.setTextColor(Ui.TEXT_DIM);
        if (this.miniPlayerTime != null) this.miniPlayerTime.setTextColor(Ui.TEXT_DIM);
        if (this.miniPlayerPill != null) this.miniPlayerPill.setTextColor(Ui.TEXT);
    }

    private void applySavedTheme() {
        android.content.SharedPreferences prefs = getSharedPreferences("victorcria", MODE_PRIVATE);
        this.themePhotoActive = prefs.getBoolean("theme_photo", false);
        this.themePhotoBlur = Math.max(0, Math.min(100, prefs.getInt("theme_photo_blur", 35)));
        String bg = prefs.getString("theme_bg", null);
        if (bg == null) return;
        String surface = prefs.getString("theme_surface", "#161616");
        String accent = prefs.getString("theme_accent", "#FFFFFF");
        try {
            Ui.BG = android.graphics.Color.parseColor(bg);
            Ui.SURFACE = android.graphics.Color.parseColor(surface);
            Ui.ACCENT = android.graphics.Color.parseColor(accent);
        } catch (Exception e) {
            return; // tema salvo corrompido: mantém o padrão, não trava a abertura
        }
        Ui.SURFACE_ALT = blend(Ui.SURFACE, Ui.BG, 0.45f);
        Ui.SEARCH_BG = Ui.SURFACE_ALT;
        Ui.SELECT = Ui.ACCENT;
        boolean light = luminance(Ui.BG) > 0.55f;
        Ui.TEXT = light ? android.graphics.Color.parseColor("#1A1A1A") : android.graphics.Color.WHITE;
        Ui.TEXT_DIM = light ? android.graphics.Color.parseColor("#5A5A5A") : android.graphics.Color.parseColor("#A8A8A8");
        Ui.ACCENT_TEXT = luminance(Ui.ACCENT) > 0.55f ? android.graphics.Color.BLACK : android.graphics.Color.WHITE;
    }


    // ---------- Tema por foto ----------
    // A foto escolhida vira o fundo do app (nítida ou desfocada, com
    // barra de nível do borrão) e as cores do tema são derivadas dela.
    // A foto é copiada para dentro do app (theme-photo.img), o nível de
    // desfoque fica nas preferências e os dois entram no backup de
    // todos os dados (prefs.json + theme-photo.img).

    /** Diálogo do tema por foto: prévia, nítida/desfocada e borrão. */
    private void showPhotoTheme() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(18), dp(10), dp(18), dp(10));
        final int[] blur = {this.themePhotoActive ? this.themePhotoBlur : 35};
        final android.graphics.Bitmap[] previewBase = {null};
        final android.graphics.Bitmap[] previewShown = {null};
        final int[] previewBg = {Ui.BG};
        final boolean[] dismissed = {false};
        // 0 = fechou sem aplicar (descarta a foto pendente);
        // 1 = foi escolher foto (pendente fica); 2 = aplicou/removeu
        final int[] outcome = {0};
        FrameLayout previewFrame = new FrameLayout(this);
        previewFrame.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(190)));
        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setBackground(roundedBg(Ui.SURFACE_ALT, 18));
        previewFrame.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        // véu igual ao da tela por cima da prévia: o que ele vê aqui é
        // o contraste que vai ter no app, não a foto crua
        View previewVeil = new View(this);
        previewVeil.setVisibility(android.view.View.GONE);
        previewFrame.addView(previewVeil, new FrameLayout.LayoutParams(-1, -1));
        box.addView(previewFrame);
        TextView info = text("", 13.0f, Ui.TEXT_DIM, false);
        info.setPadding(0, dp(8), 0, dp(4));
        box.addView(info);
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(0);
        final android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(100);
        bar.setProgress(blur[0]);
        Button sharpBtn = chip("Nítida", blur[0] <= 0);
        Button blurBtn = chip("Desfocada", blur[0] > 0);
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(0, dp(48), 1.0f);
        modeLp.rightMargin = dp(6);
        sharpBtn.setLayoutParams(modeLp);
        blurBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1.0f));
        modeRow.addView(sharpBtn);
        modeRow.addView(blurBtn);
        box.addView(modeRow);
        box.addView(text("Nível do borrão", 14.0f, Ui.TEXT, true));
        box.addView(bar);
        final AlertDialog[] holder = new AlertDialog[1];
        final Runnable[] refreshPreview = new Runnable[1];
        final Runnable[] pendingRefresh = new Runnable[1];
        refreshPreview[0] = () -> {
            sharpBtn.setBackground(roundedBg(blur[0] <= 0 ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
            sharpBtn.setTextColor(blur[0] <= 0 ? Ui.ACCENT_TEXT : Ui.TEXT);
            blurBtn.setBackground(roundedBg(blur[0] > 0 ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
            blurBtn.setTextColor(blur[0] > 0 ? Ui.ACCENT_TEXT : Ui.TEXT);
            info.setText(!hasPendingThemePhoto() && !this.store.hasThemePhoto()
                    ? "Escolha uma foto: ela vira o fundo do app e as cores combinam com ela."
                    : blur[0] <= 0
                        ? "Foto nítida como fundo do tema."
                        : "Foto desfocada · borrão " + blur[0] + "%");
            if (previewBase[0] == null) return;
            android.graphics.Bitmap shown = makeBlurredDisplay(previewBase[0], blur[0]);
            if (previewShown[0] != null && previewShown[0] != previewBase[0]
                    && previewShown[0] != shown) {
                try { previewShown[0].recycle(); } catch (Exception ignored) { }
            }
            previewShown[0] = shown;
            preview.setImageBitmap(shown);
            previewVeil.setBackground(glassGradient(previewBg[0], 24,
                    blur[0] <= 0 ? 180 : 150));
            previewVeil.setVisibility(android.view.View.VISIBLE);
        };
        sharpBtn.setOnClickListener(v -> bar.setProgress(0));
        blurBtn.setOnClickListener(v -> bar.setProgress(blur[0] > 0 ? blur[0] : 35));
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar sb, int prog, boolean user) {
                blur[0] = prog;
                info.setText(prog <= 0 ? "Foto nítida como fundo do tema."
                        : "Foto desfocada · borrão " + prog + "%");
                // prévia com pequena espera: arrastar a barra não gera
                // um borrão novo a cada pixel do dedo
                if (pendingRefresh[0] != null) {
                    MainActivity.this.mainHandler.removeCallbacks(pendingRefresh[0]);
                }
                pendingRefresh[0] = () -> refreshPreview[0].run();
                MainActivity.this.mainHandler.postDelayed(pendingRefresh[0], 90L);
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                refreshPreview[0].run();
            }
        });
        Button galleryBtn = bigButton("📱 Escolher da galeria", false);
        galleryBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(52)));
        galleryBtn.setOnClickListener(v -> {
            outcome[0] = 1;
            if (holder[0] != null) holder[0].dismiss();
            pickThemePhotoFromPhone();
        });
        box.addView(galleryBtn);
        Button foldersBtn = bigButton("🗂️ Das pastas do app", false);
        LinearLayout.LayoutParams foldersLp = new LinearLayout.LayoutParams(-1, dp(52));
        foldersLp.topMargin = dp(6);
        foldersBtn.setLayoutParams(foldersLp);
        foldersBtn.setOnClickListener(v -> {
            outcome[0] = 1;
            if (holder[0] != null) holder[0].dismiss();
            askFolderForThemePhoto();
        });
        box.addView(foldersBtn);
        if (hasPendingThemePhoto() || this.store.hasThemePhoto()) {
            final java.io.File previewFile = themePhotoSourceFile();
            this.ioPool.execute(() -> {
                android.graphics.Bitmap bmp =
                        ImageUtil.decodeSampled(previewFile, 720);
                final int[] derived = bmp != null ? deriveThemeColors(bmp) : null;
                runOnUiThread(() -> {
                    if (dismissed[0]) {
                        if (bmp != null) {
                            try { bmp.recycle(); } catch (Exception ignored) { }
                        }
                        return;
                    }
                    if (derived != null) previewBg[0] = derived[0];
                    previewBase[0] = bmp;
                    refreshPreview[0].run();
                });
            });
        }
        refreshPreview[0].run();
        AlertDialog.Builder builder = themedDialog()
            .setTitle("🖼️ Tema por foto")
            .setView(box)
            .setPositiveButton("Aplicar tema", (d, w) -> {
                outcome[0] = 2;
                applyPhotoTheme(blur[0]);
            })
            .setNegativeButton("✕ Fechar", null);
        if (this.themePhotoActive) {
            builder.setNeutralButton("Remover foto", (d, w) -> {
                outcome[0] = 2;
                removePhotoTheme();
            });
        }
        holder[0] = builder.show();
        holder[0].setOnDismissListener(d -> {
            dismissed[0] = true;
            if (pendingRefresh[0] != null) {
                this.mainHandler.removeCallbacks(pendingRefresh[0]);
            }
            // fechou sem aplicar: a foto escolhida era só pendente e
            // não troca a do tema (nem no próximo abrir, nem no backup)
            if (outcome[0] == 0) {
                try { pendingThemePhotoFile().delete(); } catch (Exception ignored) { }
            }
            preview.setImageBitmap(null);
            if (previewShown[0] != null && previewShown[0] != previewBase[0]) {
                try { previewShown[0].recycle(); } catch (Exception ignored) { }
            }
            if (previewBase[0] != null) {
                try { previewBase[0].recycle(); } catch (Exception ignored) { }
            }
            previewShown[0] = null;
            previewBase[0] = null;
        });
    }

    private void pickThemePhotoFromPhone() {
        Intent intent = new Intent("android.intent.action.PICK");
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        intent.addFlags(1);
        try {
            startActivityForResult(intent, REQ_PICK_THEME_PHOTO);
        } catch (Exception unused) {
            Intent intent2 = new Intent("android.intent.action.OPEN_DOCUMENT");
            intent2.addCategory("android.intent.category.OPENABLE");
            intent2.setType("image/*");
            try { startActivityForResult(intent2, REQ_PICK_THEME_PHOTO); }
            catch (Exception unused2) { toast("Nenhum seletor de imagens encontrado no celular."); }
        }
    }

    private void askFolderForThemePhoto() {
        if (this.store.topics.isEmpty()) {
            toast("Nenhuma pasta ainda.");
            showPhotoTheme();
            return;
        }
        String[] names = new String[this.store.topics.size()];
        for (int i = 0; i < names.length; i++) {
            Store.Topic tp = this.store.topics.get(i);
            names[i] = tp.name + " (" + tp.images.size() + ")";
        }
        themedDialog().setTitle("🗂️ Qual pasta?")
            .setItems(names, (d, which) -> askImageForThemePhoto(this.store.topics.get(which)))
            .setNegativeButton("✕ Fechar", (d, w) -> showPhotoTheme()).show();
    }

    private void askImageForThemePhoto(Store.Topic topic) {
        if (topic.images.isEmpty()) {
            toast("Essa pasta está vazia.");
            showPhotoTheme();
            return;
        }
        android.widget.GridView grid = new ElasticGridView(this);
        grid.setNumColumns(3);
        grid.setPadding(dp(10), dp(10), dp(10), dp(10));
        grid.setHorizontalSpacing(dp(6));
        grid.setVerticalSpacing(dp(6));
        grid.setAdapter(new android.widget.BaseAdapter() {
            @Override public int getCount() { return topic.images.size(); }
            @Override public Object getItem(int i) { return topic.images.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public android.view.View getView(int i, android.view.View cv, android.view.ViewGroup parent) {
                ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.GridView.LayoutParams(-1, dp(96)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                loadThumbInto(iv, topic.images.get(i));
                return iv;
            }
        });
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (holder[0] != null) holder[0].dismiss();
            final java.io.File src = this.store.imageFile(topic.images.get(pos));
            this.ioPool.execute(() -> {
                boolean ok = copyThemePhotoFromFile(src);
                runOnUiThread(() -> {
                    if (ok) showPhotoTheme();
                    else toast("Não consegui usar essa foto como tema.");
                });
            });
        });
        holder[0] = themedDialog().setTitle("🖼️ Escolha a foto do tema").setView(grid)
            .setNegativeButton("✕ Fechar", (d, w) -> showPhotoTheme()).show();
    }

    /** Foto escolhida e ainda não aplicada: fica separada da foto do
     *  tema, então fechar o diálogo sem aplicar (ou fechar o app)
     *  não troca o tema por baixo, nem entra no backup. */
    private java.io.File pendingThemePhotoFile() {
        return new java.io.File(getFilesDir(), "theme-photo-pending.img");
    }

    private boolean hasPendingThemePhoto() {
        java.io.File f = pendingThemePhotoFile();
        return f.exists() && f.length() > 0;
    }

    private java.io.File themePhotoSourceFile() {
        return hasPendingThemePhoto() ? pendingThemePhotoFile()
                : this.store.themePhotoFile();
    }

    /** Copia para arquivo temporário, valida que é imagem e só então
     *  guarda como foto pendente (foto ruim não apaga a anterior;
     *  quem substitui a foto do tema é o botão Aplicar). */
    private boolean installThemePhoto(java.io.File tmp) {
        try {
            android.graphics.Bitmap probe = ImageUtil.decodeSampled(tmp, 256);
            if (probe == null) {
                tmp.delete();
                return false;
            }
            try { probe.recycle(); } catch (Exception ignored) { }
            java.io.File dest = pendingThemePhotoFile();
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                try (java.io.InputStream in = new java.io.FileInputStream(tmp);
                     java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                    byte[] buf = new byte[65536]; int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                }
                tmp.delete();
            }
            return true;
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
    }

    private boolean copyThemePhotoFromUri(Uri uri) {
        java.io.File tmp = new java.io.File(getFilesDir(), "theme-photo.tmp");
        try (java.io.InputStream in = getContentResolver().openInputStream(uri);
             java.io.OutputStream out = new java.io.FileOutputStream(tmp)) {
            if (in == null) return false;
            byte[] buf = new byte[65536]; int r;
            while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return installThemePhoto(tmp);
    }

    private boolean copyThemePhotoFromFile(java.io.File src) {
        java.io.File tmp = new java.io.File(getFilesDir(), "theme-photo.tmp");
        try (java.io.InputStream in = new java.io.FileInputStream(src);
             java.io.OutputStream out = new java.io.FileOutputStream(tmp)) {
            byte[] buf = new byte[65536]; int r;
            while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) { }
            return false;
        }
        return installThemePhoto(tmp);
    }

    /** Aplica: deriva fundo/superfície/destaque da foto e salva tudo. */
    private void applyPhotoTheme(final int blur) {
        if (!hasPendingThemePhoto() && !this.store.hasThemePhoto()) {
            toast("Escolha uma foto primeiro.");
            showPhotoTheme();
            return;
        }
        this.ioPool.execute(() -> {
            android.graphics.Bitmap small =
                    ImageUtil.decodeSampled(themePhotoSourceFile(), 320);
            final int[] colors = small != null ? deriveThemeColors(small) : null;
            if (small != null) {
                try { small.recycle(); } catch (Exception ignored) { }
            }
            // cores lidas: a pendente vira a foto do tema de verdade
            boolean moved = colors != null && installPendingThemePhoto();
            final int[] finalColors = moved ? colors : null;
            runOnUiThread(() -> {
                if (finalColors == null) {
                    toast("Não consegui ler as cores dessa foto.");
                    return;
                }
                final int[] colors2 = finalColors;
                getSharedPreferences("victorcria", MODE_PRIVATE).edit()
                    .putString("theme_bg", String.format("#%06X", colors2[0] & 0xFFFFFF))
                    .putString("theme_surface", String.format("#%06X", colors2[1] & 0xFFFFFF))
                    .putString("theme_accent", String.format("#%06X", colors2[2] & 0xFFFFFF))
                    .putBoolean("theme_photo", true)
                    .putInt("theme_photo_blur", Math.max(0, Math.min(100, blur)))
                    .apply();
                this.themePhotoStamp = -1L;
                this.themePhotoLoadFailed = false;
                applySavedTheme();
                applyThemePhotoBackground();
                refreshFloatingThemeSurfaces();
                toast(blur <= 0 ? "Tema por foto aplicado, nítido 🖼️"
                        : "Tema por foto aplicado, borrão " + blur + "% 🖼️");
                render();
            });
        });
    }

    /** Move a foto pendente para o lugar da foto do tema. */
    private boolean installPendingThemePhoto() {
        if (!hasPendingThemePhoto()) return true;
        try {
            java.io.File src = pendingThemePhotoFile();
            java.io.File dest = this.store.themePhotoFile();
            if (dest.exists()) dest.delete();
            if (src.renameTo(dest)) return true;
            try (java.io.InputStream in = new java.io.FileInputStream(src);
                 java.io.OutputStream out = new java.io.FileOutputStream(dest)) {
                byte[] buf = new byte[65536]; int r;
                while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
            }
            src.delete();
            return dest.exists() && dest.length() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void removePhotoTheme() {
        getSharedPreferences("victorcria", MODE_PRIVATE).edit()
            .putBoolean("theme_photo", false).apply();
        try { this.store.themePhotoFile().delete(); } catch (Exception ignored) { }
        try { pendingThemePhotoFile().delete(); } catch (Exception ignored) { }
        this.themePhotoStamp = -1L;
        this.themePhotoLoadFailed = false;
        applySavedTheme();
        applyThemePhotoBackground();
        refreshFloatingThemeSurfaces();
        toast("Foto do tema removida; as cores dela ficaram como tema.");
        render();
    }

    /** Mostra/esconde a foto atrás do conteúdo, no nível de borrão
     *  salvo. Decode amostrado com teto de bytes (CacheLimits) e
     *  borrão sobre cópia reduzida: não estoura a memória. */
    private void applyThemePhotoBackground() {
        if (this.themePhotoView == null || this.store == null) return;
        // qualquer pedido novo invalida decode anterior ainda em voo:
        // sem isso, aplicar duas vezes rápido podia terminar mostrando
        // a foto/borrão anterior com as preferências já na nova
        final int gen = ++this.themePhotoLoadGen;
        if (!this.themePhotoActive || !this.store.hasThemePhoto()) {
            // ativa mas sem arquivo: fundo opaco normal, sem véu cinza
            this.themePhotoLoadFailed = this.themePhotoActive;
            this.themePhotoView.setVisibility(android.view.View.GONE);
            this.themePhotoView.setImageBitmap(null);
            if (this.themePhotoDisplay != null && this.themePhotoDisplay != this.themePhotoBase) {
                try { this.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
            }
            if (this.themePhotoBase != null) {
                try { this.themePhotoBase.recycle(); } catch (Exception ignored) { }
            }
            this.themePhotoDisplay = null;
            this.themePhotoBase = null;
            this.themePhotoStamp = -1L;
            this.themePhotoBlurApplied = -1;
            return;
        }
        java.io.File file = this.store.themePhotoFile();
        final long stamp = file.lastModified() ^ file.length();
        final int blur = this.themePhotoBlur;
        if (this.themePhotoBase != null && this.themePhotoStamp == stamp
                && this.themePhotoBlurApplied == blur) {
            this.themePhotoLoadFailed = false;
            this.themePhotoView.setVisibility(android.view.View.VISIBLE);
            return;
        }
        this.ioPool.execute(() -> {
            android.graphics.Bitmap base = ImageUtil.decodeSampled(file, 1600);
            if (base != null) {
                while (base.getByteCount() > CacheLimits.THEME_PHOTO_BYTES
                        && base.getWidth() > 240 && base.getHeight() > 240) {
                    android.graphics.Bitmap smaller = android.graphics.Bitmap.createScaledBitmap(
                            base, Math.max(1, (int) (base.getWidth() * 0.8f)),
                            Math.max(1, (int) (base.getHeight() * 0.8f)), true);
                    if (smaller == base) break;
                    base.recycle();
                    base = smaller;
                }
            }
            final android.graphics.Bitmap baseFinal = base;
            final android.graphics.Bitmap display =
                    baseFinal != null ? makeBlurredDisplay(baseFinal, blur) : null;
            runOnUiThread(() -> {
                if (gen != this.themePhotoLoadGen) {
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
                if (!this.themePhotoActive || this.themePhotoView == null) {
                    if (this.themePhotoView != null) {
                        this.themePhotoView.setVisibility(android.view.View.GONE);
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
                if (curStamp != stamp || blur != this.themePhotoBlur) {
                    if (display != null && display != baseFinal) {
                        try { display.recycle(); } catch (Exception ignored) { }
                    }
                    if (baseFinal != null) {
                        try { baseFinal.recycle(); } catch (Exception ignored) { }
                    }
                    applyThemePhotoBackground();
                    return;
                }
                if (baseFinal == null) {
                    // foto corrompida/ilegível: some o fundo de foto e
                    // volta o tema opaco (cores derivadas ficam), em
                    // vez de véu translúcido sobre a janela
                    this.themePhotoLoadFailed = true;
                    this.themePhotoView.setImageBitmap(null);
                    this.themePhotoView.setVisibility(android.view.View.GONE);
                    if (this.themePhotoDisplay != null
                            && this.themePhotoDisplay != this.themePhotoBase) {
                        try { this.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
                    }
                    if (this.themePhotoBase != null) {
                        try { this.themePhotoBase.recycle(); } catch (Exception ignored) { }
                    }
                    this.themePhotoDisplay = null;
                    this.themePhotoBase = null;
                    this.themePhotoStamp = -1L;
                    this.themePhotoBlurApplied = -1;
                    refreshFloatingThemeSurfaces();
                    render();
                    return;
                }
                this.themePhotoLoadFailed = false;
                if (this.themePhotoDisplay != null
                        && this.themePhotoDisplay != this.themePhotoBase
                        && this.themePhotoDisplay != display) {
                    try { this.themePhotoDisplay.recycle(); } catch (Exception ignored) { }
                }
                if (this.themePhotoBase != null && this.themePhotoBase != baseFinal
                        && this.themePhotoBase != display) {
                    try { this.themePhotoBase.recycle(); } catch (Exception ignored) { }
                }
                // desfocada, quem fica é só a cópia pequena borrada: a
                // base grande (até 5 MB) não precisa morar na memória,
                // trocar o borrão relê do arquivo. Nítida: base=display.
                if (display != null && display != baseFinal) {
                    try { baseFinal.recycle(); } catch (Exception ignored) { }
                    this.themePhotoBase = display;
                } else {
                    this.themePhotoBase = baseFinal;
                }
                this.themePhotoDisplay = display;
                this.themePhotoStamp = stamp;
                this.themePhotoBlurApplied = blur;
                this.themePhotoView.setImageBitmap(display);
                this.themePhotoView.setVisibility(android.view.View.VISIBLE);
            });
        });
    }

    /** Borrão leve: reduz a cópia conforme o nível e passa box blur;
     *  ao esticar para a tela o próprio Android suaviza o resto.
     *  Nível 0 devolve a foto nítida, sem cópia. */
    private static android.graphics.Bitmap makeBlurredDisplay(
            android.graphics.Bitmap base, int blur) {
        if (base == null || blur <= 0) return base;
        int maxDim = Math.max(120, 720 - blur * 5);
        float scale = Math.min(1.0f, (float) maxDim
                / Math.max(base.getWidth(), base.getHeight()));
        android.graphics.Bitmap small = scale < 1.0f
                ? android.graphics.Bitmap.createScaledBitmap(base,
                        Math.max(1, Math.round(base.getWidth() * scale)),
                        Math.max(1, Math.round(base.getHeight() * scale)), true)
                : base.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        if (small == null) return base;
        int radius = 1 + blur / 12;
        boxBlur(small, radius);
        boxBlur(small, radius);
        return small;
    }

    /** Cor com matiz da base, saturação e luminosidade escolhidas. */
    private static int hslColor(float hue, float sat, float lig) {
        float h = ((hue % 360.0f) + 360.0f) % 360.0f;
        float c = (1.0f - Math.abs(2.0f * lig - 1.0f)) * sat;
        float x = c * (1.0f - Math.abs((h / 60.0f) % 2.0f - 1.0f));
        float m = lig - c / 2.0f;
        float r, g, b;
        if (h < 60.0f)       { r = c; g = x; b = 0.0f; }
        else if (h < 120.0f) { r = x; g = c; b = 0.0f; }
        else if (h < 180.0f) { r = 0.0f; g = c; b = x; }
        else if (h < 240.0f) { r = 0.0f; g = x; b = c; }
        else if (h < 300.0f) { r = x; g = 0.0f; b = c; }
        else                 { r = c; g = 0.0f; b = x; }
        return android.graphics.Color.rgb(
                Math.round((r + m) * 255.0f),
                Math.round((g + m) * 255.0f),
                Math.round((b + m) * 255.0f));
    }

    /** Fundo, superfície e destaque derivados da foto: média da foto
     *  manda no claro/escuro e no tom do fundo; a cor viva mais
     *  presente vira o destaque. Texto segue a luminância do fundo
     *  (applySavedTheme), então continua legível. */
    private int[] deriveThemeColors(android.graphics.Bitmap bmp) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 96);
        long sumR = 0, sumG = 0, sumB = 0, count = 0;
        double[] hueWeight = new double[12];
        double[] hueSat = new double[12];
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int c = bmp.getPixel(x, y);
                sumR += android.graphics.Color.red(c);
                sumG += android.graphics.Color.green(c);
                sumB += android.graphics.Color.blue(c);
                count++;
                float[] hsl = rgbToHsl(c);
                if (hsl[1] > 0.25f && hsl[2] > 0.15f && hsl[2] < 0.9f) {
                    int bucket = (int) (hsl[0] / 30.0f) % 12;
                    hueWeight[bucket] += hsl[1];
                    hueSat[bucket] += hsl[1] * hsl[1];
                }
            }
        }
        if (count == 0) return null;
        int avg = android.graphics.Color.rgb(
                (int) (sumR / count), (int) (sumG / count), (int) (sumB / count));
        float[] avgHsl = rgbToHsl(avg);
        boolean light = luminance(avg) > 0.55f;
        int best = -1;
        for (int i = 0; i < 12; i++) {
            if (hueWeight[i] > 0 && (best < 0 || hueWeight[i] > hueWeight[best])) best = i;
        }
        float accentHue = best >= 0 ? best * 30.0f + 15.0f : avgHsl[0];
        float accentSat = best >= 0
                ? (float) Math.max(0.45, Math.min(0.85, hueSat[best] / hueWeight[best]))
                : Math.min(0.35f, avgHsl[1]);
        float bgSat = Math.min(0.55f, avgHsl[1] * 0.8f);
        int bg = hslColor(avgHsl[0], bgSat, light ? 0.93f : 0.09f);
        int surface = hslColor(avgHsl[0], bgSat, light ? 0.98f : 0.17f);
        int accent = hslColor(accentHue, accentSat, light ? 0.42f : 0.62f);
        return new int[]{bg, surface, accent};
    }

    private static int blend(int a, int b, float t) {
        return android.graphics.Color.rgb(
            (int) (android.graphics.Color.red(a) * (1 - t) + android.graphics.Color.red(b) * t),
            (int) (android.graphics.Color.green(a) * (1 - t) + android.graphics.Color.green(b) * t),
            (int) (android.graphics.Color.blue(a) * (1 - t) + android.graphics.Color.blue(b) * t));
    }

    private static float luminance(int c) {
        return (0.299f * android.graphics.Color.red(c)
              + 0.587f * android.graphics.Color.green(c)
              + 0.114f * android.graphics.Color.blue(c)) / 255f;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public TextView text(String str, float f, int i, boolean z) {
        TextView textView = new TextView(this);
        if (f >= 14.5f && AppIcons.hasLeadingIcon(str)) {
            textView.setText(iconText(str, Math.round(f * 1.35f)));
        } else {
            textView.setText(str);
        }
        textView.setTextSize(f * uiScale());
        if (f >= 17.0f) textView.setLetterSpacing(-0.015f);
        textView.setTextColor(i);
        if (z) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return textView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        Toast.makeText(this, str, 0).show();
    }

    private void toggleDenseGrid() {
        if (denseColumnsFor(currentSocialUrl()) > 2) {
            setDenseColumns(2, false);
            toast("Grade desligada. Se o layout ficar estranho, toque em ⟳ para recarregar a página.");
        } else {
            this.denseCssFailedDomains.remove(denseDomainKey(currentSocialUrl()));
            setDenseColumns(TAB_PROFILE, false);
        }
    }

    private void trackGridTouch(GridView gridView) {
        gridView.setOnTouchListener(new View.OnTouchListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda60
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.this.m264lambda$trackGridTouch$7$comvictorvictorcriaMainActivity(view, motionEvent);
            }
        });
    }

    private String trashNote() {
        return this.store.trashEnabled ? " Na lixeira, fica guardado por 30 dias e dá para restaurar no Perfil → Lixeira." : "";
    }

    private LinearLayout trashRowView(final TrashRow trashRow) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(10);
        linearLayout.setLayoutParams(layoutParams);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackground(roundedBg(Ui.SURFACE_ALT, 12));
        frameLayout.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(64)));
        TextView text = text(trashRow.emoji, 26.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        frameLayout.addView(text, new FrameLayout.LayoutParams(-1, -1));
        ImageView imageView = new ImageView(this);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
        if (trashRow.thumbImage != null) {
            loadThumbInto(imageView, trashRow.thumbImage);
        } else if (trashRow.thumbBook != null) {
            loadBookThumbInto(imageView, text, trashRow.thumbBook);
        }
        linearLayout.addView(frameLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(dp(12), 0, dp(8), 0);
        TextView text2 = text(trashRow.title, 16.0f, Ui.TEXT, true);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text2);
        TextView text3 = text(trashRow.subtitle, 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, dp(3), 0, dp(8));
        linearLayout2.addView(text3);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        Button chip = chip("↩ Restaurar", true);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m265lambda$trashRowView$149$comvictorvictorcriaMainActivity(trashRow, view);
            }
        });
        linearLayout3.addView(chip);
        Button chip2 = chip("Excluir de vez", false);
        chip2.setTextColor(Ui.DANGER);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, dp(38));
        layoutParams2.leftMargin = dp(8);
        chip2.setLayoutParams(layoutParams2);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda42
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m267lambda$trashRowView$151$comvictorvictorcriaMainActivity(trashRow, view);
            }
        });
        linearLayout3.addView(chip2);
        linearLayout2.addView(linearLayout3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return linearLayout;
    }

    private List<TrashRow> trashRows() {
        ArrayList arrayList = new ArrayList();
        Map<String, Store.ImageItem> imageIndex = this.store.imageIndex();
        Iterator<Store.TrashImage> it = this.store.trashImages.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            final Store.TrashImage next = it.next();
            TrashRow trashRow = new TrashRow();
            trashRow.deletedAt = next.deletedAt;
            trashRow.emoji = "🖼";
            trashRow.thumbImage = next.item;
            trashRow.title = next.item.hasTitle() ? next.item.title.trim() : next.item.hasNote() ? next.item.note.trim().split("\n")[0] : "Imagem";
            trashRow.subtitle = trashSubtitle("Imagem da pasta \"" + next.topicName + "\"", next.deletedAt);
            trashRow.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda69
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m268lambda$trashRows$137$comvictorvictorcriaMainActivity(next);
                }
            };
            trashRow.restoreToast = "Imagem restaurada para \"" + next.topicName + "\".";
            trashRow.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda70
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m269lambda$trashRows$138$comvictorvictorcriaMainActivity(next);
                }
            };
            arrayList.add(trashRow);
        }
        Iterator<Store.TrashTopic> it2 = this.store.trashTopics.iterator();
        while (true) {
            String str = " imagem";
            if (!it2.hasNext()) {
                break;
            }
            final Store.TrashTopic next2 = it2.next();
            TrashRow trashRow2 = new TrashRow();
            trashRow2.deletedAt = next2.deletedAt;
            trashRow2.emoji = "📁";
            if (!next2.topic.images.isEmpty()) {
                trashRow2.thumbImage = next2.topic.images.get(0);
            }
            trashRow2.title = next2.topic.name;
            StringBuilder sb = new StringBuilder("Pasta com ");
            sb.append(next2.topic.images.size());
            if (next2.topic.images.size() != 1) {
                str = " imagens";
            }
            sb.append(str);
            trashRow2.subtitle = trashSubtitle(sb.toString(), next2.deletedAt);
            trashRow2.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda71
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m270lambda$trashRows$139$comvictorvictorcriaMainActivity(next2);
                }
            };
            trashRow2.restoreToast = "Pasta \"" + next2.topic.name + "\" restaurada.";
            trashRow2.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda72
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m271lambda$trashRows$140$comvictorvictorcriaMainActivity(next2);
                }
            };
            arrayList.add(trashRow2);
        }
        for (final Store.TrashBoard trashBoard : this.store.trashBoards) {
            TrashRow trashRow3 = new TrashRow();
            trashRow3.deletedAt = trashBoard.deletedAt;
            trashRow3.emoji = "📌";
            Iterator<Store.BoardItem> it3 = trashBoard.board.items.iterator();
            while (true) {
                if (!it3.hasNext()) {
                    break;
                }
                Store.ImageItem imageItem = imageIndex.get(it3.next().imageId);
                if (imageItem != null) {
                    trashRow3.thumbImage = imageItem;
                    break;
                }
            }
            trashRow3.title = trashBoard.board.name;
            StringBuilder sb2 = new StringBuilder("Prancheta com ");
            sb2.append(trashBoard.board.items.size());
            sb2.append(trashBoard.board.items.size() == 1 ? " imagem" : " imagens");
            trashRow3.subtitle = trashSubtitle(sb2.toString(), trashBoard.deletedAt);
            trashRow3.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda73
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m272lambda$trashRows$141$comvictorvictorcriaMainActivity(trashBoard);
                }
            };
            trashRow3.restoreToast = "Prancheta \"" + trashBoard.board.name + "\" restaurada.";
            trashRow3.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda74
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m273lambda$trashRows$142$comvictorvictorcriaMainActivity(trashBoard);
                }
            };
            arrayList.add(trashRow3);
        }
        for (final Store.TrashBook trashBook : this.store.trashBooks) {
            TrashRow trashRow4 = new TrashRow();
            trashRow4.deletedAt = trashBook.deletedAt;
            trashRow4.emoji = "📕";
            trashRow4.thumbBook = trashBook.book;
            trashRow4.title = trashBook.book.title;
            trashRow4.subtitle = trashSubtitle("Livro PDF", trashBook.deletedAt);
            trashRow4.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda75
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m274lambda$trashRows$143$comvictorvictorcriaMainActivity(trashBook);
                }
            };
            trashRow4.restoreToast = "Livro restaurado para a biblioteca.";
            trashRow4.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda76
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m275lambda$trashRows$144$comvictorvictorcriaMainActivity(trashBook);
                }
            };
            arrayList.add(trashRow4);
        }
        Collections.sort(arrayList, Comparator.comparingLong(new ToLongFunction() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda77
            @Override // java.util.function.ToLongFunction
            public final long applyAsLong(Object obj) {
                long j;
                j = ((MainActivity.TrashRow) obj).deletedAt;
                return j;
            }
        }).reversed());
        return arrayList;
    }

    private String trashSubtitle(String str, long j) {
        String str2 = null;
        String format = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(new Date(j));
        long daysRemaining = TrashUtil.daysRemaining(j, System.currentTimeMillis());
        if (daysRemaining <= 0) {
            str2 = "vence hoje";
        } else if (daysRemaining == 1) {
            str2 = "resta 1 dia";
        } else {
            str2 = "restam " + daysRemaining + " dias";
        }
        return str + " · excluído em " + format + " · " + str2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBoardToolbar() {
        BoardView boardView;
        BoardView boardView2 = this.boardView;
        boolean z = (boardView2 == null || boardView2.selected == null) ? false : true;
        Button button = this.boardNotesButton;
        if (button != null) {
            button.setEnabled(z);
            this.boardNotesButton.setAlpha(z ? 1.0f : 0.45f);
        }
        Button button2 = this.boardRemoveButton;
        if (button2 != null) {
            button2.setEnabled(z);
            this.boardRemoveButton.setAlpha(z ? 1.0f : 0.45f);
        }
        if (this.boardConnectButton == null || (boardView = this.boardView) == null) {
            return;
        }
        boolean z2 = boardView.connectMode;
        applyAppIcon(this.boardConnectButton, z2 ? "🔗 Conectando…" : "🔗 Conectar", 20);
        this.boardConnectButton.setBackground(roundedBg(z2 ? Ui.SELECT : Ui.SURFACE_ALT, 18));
        this.boardConnectButton.setTextColor(z2 ? Ui.ACCENT_TEXT : Ui.TEXT);
    }

    /** Quadro de mescla: cor resultante, HEX e as cores de origem combinadas. */
    private LinearLayout harmonyMixCard(String label, int[] cols, float[] weights) {
        final String mixed = BrandColors.mix(cols, weights);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setBackground(roundedBg(Ui.SURFACE, 14));
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        cardLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        card.setLayoutParams(cardLp);
        View swatch = new View(this);
        try { swatch.setBackground(roundedBg(Color.parseColor(mixed), 10)); } catch (Exception ignored) { }
        swatch.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(44)));
        card.addView(swatch);
        TextView hex = text(mixed, 14.0f, Ui.TEXT, true);
        hex.setPadding(0, dp(6), 0, 0);
        card.addView(hex);
        card.addView(text(label, 12.0f, Ui.TEXT, true));
        LinearLayout originRow = new LinearLayout(this);
        originRow.setOrientation(0);
        originRow.setPadding(0, dp(6), 0, dp(4));
        StringBuilder originHex = new StringBuilder();
        int shownOrigins = Math.min(cols.length, 6);
        for (int oi = 0; oi < shownOrigins; oi++) {
            int i = (cols.length > 6 && oi == shownOrigins - 1) ? cols.length - 1 : oi;
            View mini = new View(this);
            mini.setBackground(roundedBg(cols[i], 5));
            int miniDp = (isWide() && this.colorsTopic == -1 && shownOrigins > 4) ? 13 : 18;
            LinearLayout.LayoutParams miniLp = new LinearLayout.LayoutParams(dp(miniDp), dp(miniDp));
            miniLp.rightMargin = dp(4);
            mini.setLayoutParams(miniLp);
            originRow.addView(mini);
            float w = weights != null && i < weights.length ? weights[i] : 1f;
            if (i > 0) originHex.append(" + ");
            if (w != 1f) originHex.append(Math.round(w)).append("×");
            originHex.append(hexOf(cols[i]));
        }
        if (cols.length > shownOrigins) {
            int rest = cols.length - shownOrigins;
            originHex.append(" +").append(rest).append(rest == 1 ? " cor" : " cores");
        }
        card.addView(originRow);
        card.addView(text(originHex.toString(), 10.0f, Ui.TEXT_DIM, false));
        card.setOnClickListener(v -> copyToClipboard("Cor", mixed));
        return card;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateColorUi() {
        List<Integer> currentPaletteColors = currentPaletteColors();
        ColorWheelView colorWheelView = this.colorWheel;
        if (colorWheelView != null) {
            colorWheelView.setBase(this.baseHue, this.baseSat, this.baseVal);
            this.colorWheel.setMarkerColors(currentPaletteColors);
        }
        if (this.colorInfo != null) {
            int baseColor = baseColor();
            float[] rgbToHsl = rgbToHsl(baseColor);
            this.colorInfo.setText("Base " + hexOf(baseColor) + " · RGB " + Color.red(baseColor) + ", " + Color.green(baseColor) + ", " + Color.blue(baseColor) + " · HSL " + Math.round(rgbToHsl[0]) + "°, " + Math.round(rgbToHsl[1] * 100.0f) + "%, " + Math.round(rgbToHsl[2] * 100.0f) + "%  (toque para copiar)");
        }
        if (this.paletteLoadedLabel != null) {
            this.paletteLoadedLabel.setVisibility(this.customColors != null ? 0 : 8);
        }
        for (int ci = 0; ci < this.harmonyChips.size(); ci++) {
            boolean sel = this.customColors == null && this.harmonyIndex == ci;
            this.harmonyChips.get(ci).setBackground(roundedBg(sel ? Ui.ACCENT : Ui.SURFACE_ALT, 20));
            this.harmonyChips.get(ci).setTextColor(sel ? Ui.ACCENT_TEXT : Ui.TEXT);
        }
        // Mesclas da combinação acompanham roda, brilho e harmonia em tempo real:
        // 4 quadros com possibilidades diferentes. Monocromática não mostra
        // (é só variação tonal da mesma cor).
        if (this.harmonyMixTitle != null && this.harmonyMixRow != null) {
            boolean monochromatic = this.harmonyIndex == 5 && this.customColors == null;
            if (!monochromatic && currentPaletteColors.size() >= 2) {
                // paleta carregada de um tom só (ex.: monocromática salva) e
                // centro da roda (saturação 0) também não têm o que mesclar
                // amplitude circular real: o maior vazio entre matizes
                // vizinhos define o arco ocupado (0/180/355 nao e monocromatica)
                java.util.List<Float> hues = new java.util.ArrayList<>();
                float maxSat = 0f;
                for (int c : currentPaletteColors) {
                    float[] hsv = new float[3];
                    Color.colorToHSV(c, hsv);
                    if (hsv[1] > 0.08f) hues.add(hsv[0]);
                    maxSat = Math.max(maxSat, hsv[1]);
                }
                float spread = 0f;
                if (hues.size() > 1) {
                    java.util.Collections.sort(hues);
                    float maxGap = 0f;
                    for (int hi = 0; hi < hues.size(); hi++) {
                        float gap = (hi + 1 < hues.size())
                                ? hues.get(hi + 1) - hues.get(hi)
                                : hues.get(0) + 360f - hues.get(hi);
                        maxGap = Math.max(maxGap, gap);
                    }
                    spread = 360f - maxGap;
                }
                monochromatic = maxSat <= 0.08f || spread <= 12f;
            }
            // Paleta carregada grande (foto de caixa pode ter até 800 cores):
            // quadros só até 6 cores, senão viram centenas de miniaturas/HEX.
            boolean bigLoadedPalette = this.customColors != null && currentPaletteColors.size() > 6;
            if (currentPaletteColors.size() >= 2 && !monochromatic && !bigLoadedPalette
                    && (this.colorsTopic == -1 || this.colorsTopic == 0)) {
                int n = currentPaletteColors.size();
                int[] mixCols = new int[n];
                for (int mi = 0; mi < n; mi++) mixCols[mi] = currentPaletteColors.get(mi);
                float[] firstDouble = new float[n];
                float[] lastDouble = new float[n];
                for (int mi = 0; mi < n; mi++) {
                    firstDouble[mi] = mi == 0 ? 2f : 1f;
                    lastDouble[mi] = mi == n - 1 ? 2f : 1f;
                }
                this.harmonyMixTitle.setVisibility(0);
                this.harmonyMixRow.setVisibility(0);
                this.harmonyMixTitle.setText("Mesclas desta combinação");
                this.harmonyMixRow.removeAllViews();
                LinearLayout mixRow1 = new LinearLayout(this);
                mixRow1.setOrientation(0);
                mixRow1.addView(harmonyMixCard("Todas · partes iguais", mixCols, null));
                mixRow1.addView(harmonyMixCard("Primeira dobrada", mixCols, firstDouble));
                this.harmonyMixRow.addView(mixRow1);
                LinearLayout mixRow2 = new LinearLayout(this);
                mixRow2.setOrientation(0);
                mixRow2.addView(harmonyMixCard("Última dobrada", mixCols, lastDouble));
                if (n >= 3) {
                    mixRow2.addView(harmonyMixCard("Primeira + última",
                            new int[]{mixCols[0], mixCols[n - 1]}, null));
                } else {
                    mixRow2.addView(harmonyMixCard("Primeira triplicada", mixCols, new float[]{3f, 1f}));
                }
                this.harmonyMixRow.addView(mixRow2);
                TextView mixHint = text("Quatro possibilidades misturando as cores da opção selecionada (análoga, triádica, complementar...) como pigmento. Cada quadro mostra quais cores foram combinadas. Gira a roda ou troca a combinação que as mesclas acompanham. Toque num quadro para copiar o HEX.", 12.0f, Ui.TEXT_DIM, false);
                mixHint.setPadding(0, dp(8), 0, 0);
                this.harmonyMixRow.addView(mixHint);
            } else {
                this.harmonyMixTitle.setVisibility(8);
                this.harmonyMixRow.setVisibility(8);
            }
        }
        LinearLayout linearLayout = this.colorSwatchRow;
        if (linearLayout == null) {
            return;
        }
        linearLayout.removeAllViews();
        Iterator<Integer> it = currentPaletteColors.iterator();
        int shownWheelSwatches = 0;
        while (it.hasNext() && shownWheelSwatches < 24) {
            shownWheelSwatches++;
            final int intValue = it.next().intValue();
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(1);
            View view = new View(this);
            view.setBackground(roundedBg(intValue, 12));
            view.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(72)));
            linearLayout2.addView(view);
            TextView text = text(hexOf(intValue), 12.0f, Ui.TEXT, true);
            text.setPadding(0, dp(5), 0, 0);
            linearLayout2.addView(text);
            linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda229
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    MainActivity.this.m276lambda$updateColorUi$188$comvictorvictorcriaMainActivity(intValue, view2);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.rightMargin = dp(TAB_LESSONS);
            linearLayout2.setLayoutParams(layoutParams);
            this.colorSwatchRow.addView(linearLayout2);
        }
    }

    private void updateDenseHeader() {
        TextView textView = this.denseGridHeader;
        if (textView != null) {
            StringBuilder sb = new StringBuilder("▦  Grade de ");
            sb.append(this.denseGridColumns);
            sb.append(" colunas — ");
            sb.append(this.denseGridImages.size());
            sb.append(this.denseGridImages.size() == 1 ? " imagem" : " imagens");
            textView.setText(sb.toString());
        }
    }

    private void updateDenseLoadMoreButton() {
        Button button = this.denseLoadMoreButton;
        if (button != null) {
            button.setEnabled(!this.denseGridLoading);
            this.denseLoadMoreButton.setAlpha(this.denseGridLoading ? 0.5f : 1.0f);
            this.denseLoadMoreButton.setText(this.denseGridLoading ? "Carregando…" : "Carregar mais");
        }
    }

    private void updateImportProgress(final ImportProgress importProgress, final String str, final int i, final int i2) {
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$updateImportProgress$298(importProgress, str, i2, i);
            }
        });
    }

    private void updateReaderChrome() {
        String str = null;
        TextView textView = this.readerPageLabel;
        boolean z = true;
        if (textView != null) {
            if (this.readerPageCount > 0) {
                str = "página " + (this.readerPage + 1) + " de " + this.readerPageCount;
            } else {
                str = "…";
            }
            textView.setText(str);
        }
        Button button = this.readerPrevButton;
        if (button != null) {
            boolean z2 = this.readerPage > 0;
            button.setEnabled(z2);
            this.readerPrevButton.setAlpha(z2 ? 1.0f : 0.45f);
        }
        Button button2 = this.readerNextButton;
        if (button2 != null) {
            int i = this.readerPageCount;
            if (i != 0 && this.readerPage >= i - 1) {
                z = false;
            }
            button2.setEnabled(z);
            this.readerNextButton.setAlpha(z ? 1.0f : 0.45f);
        }
    }

    private void updateSendButton() {
        TextView textView = this.selectionCounterView;
        if (textView != null) {
            StringBuilder sb = new StringBuilder();
            this.selectedIds.retainAll(currentTopicImageIds());
            sb.append(this.selectedIds.size());
            sb.append(this.selectedIds.size() == 1 ? " selecionada" : " selecionadas");
            textView.setText(sb.toString());
        }
        Button button = this.sendToBoardButton;
        if (button != null) {
            button.setText("Enviar para prancheta (" + this.selectedIds.size() + ")");
            this.sendToBoardButton.setEnabled(true ^ this.selectedIds.isEmpty());
            this.sendToBoardButton.setAlpha(this.selectedIds.isEmpty() ? 0.5f : 1.0f);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSocialChrome(String str, String str2) {
        TextView textView = this.socialWebTitle;
        if (textView != null) {
            textView.setText((str2 == null || str2.trim().isEmpty()) ? this.socialWebName : str2.trim());
        }
        TextView textView2 = this.socialWebDomain;
        if (textView2 != null) {
            if (str == null) {
                str = this.socialWebHomeUrl;
            }
            textView2.setText(domainOf(str));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSocialPopupTitle(String str, String str2) {
        if (this.socialPopupTitle == null) {
            return;
        }
        if (str == null) {
            str = "";
        }
        String domainOf = domainOf(str);
        TextView textView = this.socialPopupTitle;
        if (domainOf.isEmpty()) {
            domainOf = "Janela do site";
        }
        textView.setText(domainOf);
    }

    private static List<Uri> urisFrom(Intent intent) {
        ArrayList arrayList = new ArrayList();
        ClipData clipData = intent.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                Uri uri = clipData.getItemAt(i).getUri();
                if (uri != null) {
                    arrayList.add(uri);
                }
            }
        } else if (intent.getData() != null) {
            arrayList.add(intent.getData());
        }
        return arrayList;
    }

    private NetUtil.Video videoFromFavorite(Store.FavoriteLesson favoriteLesson) {
        NetUtil.Video video = new NetUtil.Video();
        video.id = favoriteLesson.videoId;
        video.title = favoriteLesson.title;
        video.channel = favoriteLesson.channel;
        video.durationText = favoriteLesson.durationText;
        video.viewsText = favoriteLesson.viewsText;
        video.thumbUrl = favoriteLesson.thumbUrl;
        video.lang = favoriteLesson.lang;
        return video;
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        WebView webView;
        if (keyEvent.getKeyCode() == TAB_LESSONS && keyEvent.getAction() == 1) {
            if (this.mainMenuOverlay != null) {
                closeMainMenuAnimated(null);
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
            if (this.socialWebOpen && (webView = this.socialWebView) != null) {
                if (webView.canGoBack()) {
                    cancelScrollCollect(false);
                    this.socialWebView.goBack();
                } else {
                    closeSocialBrowser();
                }
                return true;
            }
            if (this.readerOpen) {
                closeReader();
                return true;
            }
            if (this.trashOpen) {
                this.trashOpen = false;
                this.tab = TAB_PROFILE;
                render();
                return true;
            }
            if (this.viewerOpen) {
                this.viewerOpen = false;
                render();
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
            if (this.currentTopic != null) {
                this.currentTopic = null;
                this.tab = 1;
                render();
                return true;
            }
            if (this.tab == 2 && this.boardOpen) {
                this.boardOpen = false;
                render();
                return true;
            }
            if (this.notesPopup != null && this.notesPopup.isShowing()) {
                this.notesPopup.dismiss();
                return true;
            }
            if (this.appFullscreen || this.boardFullscreen) {
                this.appFullscreen = false;
                this.boardFullscreen = false;
                render();
                return true;
            }
            if (this.tab == TAB_COLORS && this.colorsTopic > 0) {
                this.colorsTopic = 0;
                render();
                return true;
            }
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    /* renamed from: lambda$addBreakReminderSection$277$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m4x19ddd2b(int i, View view) {
        this.store.breakIntervalMinutes = i;
        if (this.store.breakRemindersEnabled && this.store.nextBreakReminderAt > System.currentTimeMillis()) {
            long currentTimeMillis = System.currentTimeMillis();
            this.store.nextBreakReminderAt = StudyUtil.nextReminderAt(currentTimeMillis, i);
            this.store.breakSessionStartedAt = currentTimeMillis;
        }
        this.store.save();
        toast("Intervalo padrão: " + i + " min.");
        renderPreservingScroll();
    }

    /* renamed from: lambda$addBreakReminderSection$278$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m5x75dd158a(View view) {
        promptCustomBreakInterval(this.currentBoard);
    }

    /* renamed from: lambda$addBreakReminderSection$279$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m6xea1c4de9(View view) {
        showBreakReminderCard(true);
    }

    /* renamed from: lambda$addBreakReminderSection$280$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m7xe78b2613(View view) {
        ensureNotificationPermission();
    }

    /* renamed from: lambda$addBreakReminderSection$281$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m8x5bca5e72(CompoundButton compoundButton, boolean z) {
        if (z) {
            this.store.breakRemindersEnabled = true;
            this.store.save();
            ensureNotificationPermission();
            toast("Lembretes ligados, safado 😏");
        } else {
            disableBreakReminders(false);
            toast("Lembretes de pausa desativados.");
        }
        renderPreservingScroll();
    }

    /* renamed from: lambda$addFolderSelectionToBoard$54$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m9xec34a6df(List list, Store.Board board) {
        addImagesToBoardAndOpen(list, board, true);
    }

    /* renamed from: lambda$addFolderSelectionToBoard$55$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m10x6073df3e(List list, String str) {
        addImagesToBoardAndOpen(list, this.store.addBoard(str), true);
    }

    /* renamed from: lambda$addImageToBoard$60$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m11lambda$addImageToBoard$60$comvictorvictorcriaMainActivity(Store.Board board, DialogInterface dialogInterface, int i) {
        this.viewerOpen = false;
        this.currentTopic = null;
        openBoard(board);
    }

    /* renamed from: lambda$addImageToBoard$61$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m12lambda$addImageToBoard$61$comvictorvictorcriaMainActivity(Store.Board board, DialogInterface dialogInterface, int i) {
        this.viewerOpen = false;
        this.currentTopic = null;
        openBoard(board);
    }

    /* renamed from: lambda$addMiniPlayerSection$291$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m13x16901482(TextView textView, boolean z) {
        textView.setText(!this.store.miniPlayerEnabled ? "Desligado: nenhum player aparece dentro do app." : z ? "Ligado e com acesso concedido: quando uma música estiver tocando em outro app (Spotify, YouTube Music, player do aparelho…), um mini player discreto aparece aqui dentro com título, capa e botões de pausar/pular — sem sair do VICTOR CRIA e sem perder o foco. Arraste pela capa/título para mover (ele lembra o lugar), ▾ recolhe e ✕ fecha até a próxima faixa." : "Ligado, mas falta o acesso que o Android pede para o app enxergar a música tocando em outro app. Sem ele, o mini player mostra só controles rápidos (pausar/pular pelas teclas de mídia do sistema), sem título nem capa.");
    }

    /* renamed from: lambda$addMiniPlayerSection$292$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m14x8acf4ce1(Runnable runnable, CompoundButton compoundButton, boolean z) {
        this.store.miniPlayerEnabled = z;
        this.store.save();
        runnable.run();
        if (z) {
            this.miniPlayerDismissedKey = "";
            startMediaMonitoring();
        }
        refreshMiniPlayer();
        toast(z ? "Mini player ligado." : "Mini player desligado.");
    }

    /* renamed from: lambda$addMiniPlayerSection$293$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m15xff0e8540(View view) {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            toast("Ative o \"Mini player do VICTOR CRIA\" e volte.");
        } catch (Exception unused) {
            toast("Não consegui abrir as configurações. Procure por \"Acesso a notificações\" nas configurações do Android e ative o VICTOR CRIA.");
        }
    }

    /* renamed from: lambda$addSocialLinksSection$207$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m16x93e2321f(View view) {
        presetSocialLink("Pinterest", "https://www.pinterest.com/", "pinterest.");
    }

    /* renamed from: lambda$addSocialLinksSection$208$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m17x8216a7e(View view) {
        presetSocialLink("Instagram", "https://www.instagram.com/", "instagram.");
    }

    /* renamed from: lambda$addSocialLinksSection$209$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m18x7c60a2dd(View view) {
        editSocialLink(null, "", "");
    }

    /* renamed from: lambda$addStudyTimeSection$282$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m19xc69325b6(int i, View view) {
        this.studyStatsPeriod = i;
        renderPreservingScroll();
    }

    /* renamed from: lambda$addStudyTimeSection$283$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m20x3ad25e15(DialogInterface dialogInterface, int i) {
        this.store.clearStudyTime();
        toast("Estatísticas zeradas.");
        renderPreservingScroll();
    }

    /* renamed from: lambda$addStudyTimeSection$284$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m21xaf119674(View view) {
        themedDialog().setTitle("Zerar o tempo de estudo?").setMessage("Apaga todo o histórico do gráfico (hoje, 7 dias e total). Suas pranchetas e imagens não são tocadas.").setPositiveButton("Zerar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda140
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m20x3ad25e15(dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$addTrashSection$134$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m22lambda$addTrashSection$134$comvictorvictorcriaMainActivity(TextView textView) {
        textView.setText(this.store.trashEnabled ? "Ativada: ao excluir imagem, pasta, prancheta ou livro, ele vai para a lixeira e fica guardado por 30 dias para você restaurar se mudar de ideia. No diálogo de exclusão também dá para excluir definitivamente na hora. Passados os 30 dias, apaga de vez sozinho." : "Desativada: excluir apaga definitivamente na hora, sem passar pela lixeira. O que já estava na lixeira continua lá até você restaurar, excluir de vez ou vencer os 30 dias.");
    }

    /* renamed from: lambda$addTrashSection$135$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m23lambda$addTrashSection$135$comvictorvictorcriaMainActivity(Runnable runnable, CompoundButton compoundButton, boolean z) {
        this.store.trashEnabled = z;
        this.store.save();
        runnable.run();
        toast(z ? "Lixeira ativada (30 dias)." : "Lixeira desativada: excluir apaga na hora.");
    }

    /* renamed from: lambda$addTrashSection$136$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m24lambda$addTrashSection$136$comvictorvictorcriaMainActivity(View view) {
        this.trashOpen = true;
        render();
    }

    /* renamed from: lambda$boardChooserRow$161$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m26lambda$boardChooserRow$161$comvictorvictorcriaMainActivity(Store.Board board, View view) {
        boardOptions(board);
    }

    /* renamed from: lambda$boardChooserRow$162$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m27lambda$boardChooserRow$162$comvictorvictorcriaMainActivity(Store.Board board, View view) {
        openBoard(board);
    }

    /* renamed from: lambda$boardChooserRow$163$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m28lambda$boardChooserRow$163$comvictorvictorcriaMainActivity(Store.Board board, View view) {
        boardOptions(board);
        return true;
    }

    /* renamed from: lambda$boardOptions$175$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m29lambda$boardOptions$175$comvictorvictorcriaMainActivity(Store.Board board, String str) {
        board.name = str;
        this.store.save();
        render();
    }

    /* renamed from: lambda$boardOptions$176$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m30lambda$boardOptions$176$comvictorvictorcriaMainActivity(Store.Board board) {
        this.store.trashBoard(board);
        if (this.currentBoard == board) {
            this.currentBoard = null;
        }
        this.boardOpen = false;
        render();
        toast("Prancheta movida para a lixeira (30 dias).");
    }

    /* renamed from: lambda$boardOptions$177$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m31lambda$boardOptions$177$comvictorvictorcriaMainActivity(Store.Board board) {
        this.store.boards.remove(board);
        this.store.save();
        if (this.currentBoard == board) {
            this.currentBoard = null;
        }
        this.boardOpen = false;
        render();
        toast("Prancheta excluída.");
    }

    /* renamed from: lambda$boardOptions$178$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m32lambda$boardOptions$178$comvictorvictorcriaMainActivity(final Store.Board board, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            promptName("Renomear prancheta", board.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda96
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m29lambda$boardOptions$175$comvictorvictorcriaMainActivity(board, (String) obj);
                }
            });
            return;
        }
        if (i == 1) {
            showBoardHelp();
            return;
        }
        confirmDelete("Excluir prancheta?", "\"" + board.name + "\" sai do app. As imagens continuam nas pastas." + trashNote(), "Excluir", new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m30lambda$boardOptions$176$comvictorvictorcriaMainActivity(board);
            }
        }, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda98
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m31lambda$boardOptions$177$comvictorvictorcriaMainActivity(board);
            }
        });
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
        promptName("Nova prancheta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda53
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m33lambda$boardPickerDialog$56$comvictorvictorcriaMainActivity(consumer, (String) obj);
            }
        });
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
            return ParcelFileDescriptor.open(this.store.bookFile(book), 268435456);
        }
        ParcelFileDescriptor openFileDescriptor = getContentResolver().openFileDescriptor(Uri.parse(book.uri), "r");
        if (openFileDescriptor != null) {
            return openFileDescriptor;
        }
        throw new IOException("sem acesso ao arquivo");
    }

    /* renamed from: lambda$bookOptions$95$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m37lambda$bookOptions$95$comvictorvictorcriaMainActivity(Store.Book book, String str) {
        book.title = str;
        book.titleCustom = true;
        this.store.save();
        refreshFilteredBooks();
    }

    /* renamed from: lambda$bookOptions$96$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m38lambda$bookOptions$96$comvictorvictorcriaMainActivity(List list, final Store.Book book, DialogInterface dialogInterface, int i) {
        String str = (String) list.get(i);
        if (str.equals("Abrir livro")) {
            openReader(book);
            return;
        }
        if (str.equals("Recomeçar do início")) {
            book.lastPage = 0;
            this.store.save();
            refreshFilteredBooks();
        } else if (str.equals("Renomear")) {
            promptName("Renomear livro", book.title, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda50
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m37lambda$bookOptions$95$comvictorvictorcriaMainActivity(book, (String) obj);
                }
            });
        } else {
            confirmDeleteBook(book);
        }
    }

    /* renamed from: lambda$buildMiniPlayer$285$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m39lambda$buildMiniPlayer$285$comvictorvictorcriaMainActivity(View view) {
        miniPlayerSkip(false);
    }

    /* renamed from: lambda$buildMiniPlayer$286$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m40lambda$buildMiniPlayer$286$comvictorvictorcriaMainActivity(View view) {
        miniPlayerPlayPause();
    }

    /* renamed from: lambda$buildMiniPlayer$287$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m41lambda$buildMiniPlayer$287$comvictorvictorcriaMainActivity(View view) {
        miniPlayerSkip(true);
    }

    /* renamed from: lambda$buildMiniPlayer$288$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m42lambda$buildMiniPlayer$288$comvictorvictorcriaMainActivity(View view) {
        setMiniPlayerCollapsed(true);
    }

    /* renamed from: lambda$buildMiniPlayer$289$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m43lambda$buildMiniPlayer$289$comvictorvictorcriaMainActivity(View view) {
        this.miniPlayerDismissedKey = this.miniPlayerTrackKey;
        this.miniPlayerView.setVisibility(8);
    }

    /* renamed from: lambda$chooseDestinationFolder$295$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m46xf71ff5ff(Consumer consumer, String str) {
        consumer.accept(this.store.addTopic(str));
    }

    /* renamed from: lambda$chooseDestinationFolder$296$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m47x6b5f2e5e(int i, final Consumer consumer, boolean z, String str, DialogInterface dialogInterface, int i2) {
        if (i2 < i) {
            consumer.accept(this.store.topics.get(i2));
        } else if (z && i2 == i) {
            consumer.accept(this.store.addTopic(str.trim()));
        } else {
            promptName("Nova pasta", z ? str.trim() : "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda39
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m46xf71ff5ff(consumer, (String) obj);
                }
            });
        }
    }

    /* renamed from: lambda$chooseFolderImagesForBoard$53$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m48xf2727206(Set set, List list, AlertDialog alertDialog, Store.Topic topic, View view) {
        if (set.isEmpty()) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Store.ImageItem imageItem = (Store.ImageItem) it.next();
            if (set.contains(imageItem.id)) {
                arrayList.add(imageItem);
            }
        }
        alertDialog.dismiss();
        addFolderSelectionToBoard(topic, arrayList);
    }

    /* renamed from: lambda$closeSocialPopup$223$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m49lambda$closeSocialPopup$223$comvictorvictorcriaMainActivity() {
        this.socialWebView.requestFocus();
    }

    /* renamed from: lambda$collectImagesFromPage$246$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m50x4b0c5063(int i) {
        if (i == this.collectGeneration && this.collectPending) {
            this.collectPending = false;
            if (this.collectMode != 0) {
                this.collectMode = 0;
                this.denseGridLoading = false;
                updateDenseLoadMoreButton();
            }
            if (this.socialWebOpen) toast("A página não respondeu à coleta. Role para carregar as imagens e tente de novo.");
        }
    }

    /* renamed from: lambda$confirmDelete$23$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m51lambda$confirmDelete$23$comvictorvictorcriaMainActivity(String str, final Runnable runnable, DialogInterface dialogInterface, int i) {
        themedDialog().setTitle("Excluir definitivamente?").setMessage("Sem volta: não vai para a lixeira e não dá para restaurar depois.").setPositiveButton("Remover".equals(str) ? "Remover de vez" : "Excluir definitivamente", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda285
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                runnable.run();
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$confirmDeleteBook$97$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m52lambda$confirmDeleteBook$97$comvictorvictorcriaMainActivity(Store.Book book) {
        synchronized (this.store) {
            this.store.trashBook(book);
        }
        refreshFilteredBooks();
        toast("Livro movido para a lixeira (30 dias).");
    }

    /* renamed from: lambda$confirmDeleteBook$98$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m53lambda$confirmDeleteBook$98$comvictorvictorcriaMainActivity(Store.Book book, boolean z) {
        this.thumbCache.remove("book:" + book.id);
        synchronized (this.store) {
            this.store.deleteBook(book);
        }
        refreshFilteredBooks();
        toast(z ? "Livro removido da biblioteca." : "Livro excluído.");
    }

    /* renamed from: lambda$confirmDeleteFolder$25$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m54lambda$confirmDeleteFolder$25$comvictorvictorcriaMainActivity(Store.Topic topic) {
        this.store.trashTopic(topic);
        if (this.currentTopic == topic) {
            this.currentTopic = null;
        }
        render();
        toast("Pasta movida para a lixeira (30 dias).");
    }

    /* renamed from: lambda$confirmDeleteFolder$26$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m55lambda$confirmDeleteFolder$26$comvictorvictorcriaMainActivity(Store.Topic topic) {
        this.store.deleteTopic(topic);
        if (this.currentTopic == topic) {
            this.currentTopic = null;
        }
        render();
        toast("Pasta excluída.");
    }

    /* renamed from: lambda$confirmDeleteImage$67$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m56lambda$confirmDeleteImage$67$comvictorvictorcriaMainActivity(Store.Topic topic, Store.ImageItem imageItem) {
        this.store.trashImage(topic, imageItem);
        this.viewerOpen = false;
        render();
        toast("Imagem movida para a lixeira (30 dias).");
    }

    /* renamed from: lambda$confirmDeleteImage$68$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m57lambda$confirmDeleteImage$68$comvictorvictorcriaMainActivity(Store.ImageItem imageItem, Store.Topic topic) {
        this.thumbCache.remove(imageItem.id);
        this.store.deleteImage(topic, imageItem);
        this.viewerOpen = false;
        render();
        toast("Imagem excluída.");
    }

    /* renamed from: lambda$confirmRemoveBookFolder$99$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m58xb9ddcc6b(DialogInterface dialogInterface, int i) {
        this.bookScanGeneration++;
        try {
            getContentResolver().releasePersistableUriPermission(Uri.parse(this.store.booksFolderUri), 1);
        } catch (Exception unused) {
        }
        synchronized (this.store) {
            for (int size = this.store.books.size() - 1; size >= 0; size--) {
                Store.Book book = this.store.books.get(size);
                if (book.sourceFolderUri != null && !book.sourceFolderUri.isEmpty()) {
                    this.store.books.remove(size);
                }
            }
            this.store.booksFolderUri = "";
            this.store.booksFolderName = "";
            this.store.save();
        }
        this.bookFolderWarning = "";
        this.suppressGridRestore = true; // sem a pasta: começa do início
        render();
        toast("Pasta removida da biblioteca.");
    }

    /* renamed from: lambda$createSocialWebView$216$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ Integer m59x781d32eb() {
        return Integer.valueOf(denseColumnsFor(currentSocialUrl()));
    }

    /* renamed from: lambda$createSocialWebView$217$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m60xec5c6b4a(Integer num) {
        setDenseColumns(num.intValue(), true);
    }

    /* renamed from: lambda$createSocialWebView$218$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m61x609ba3a9(String str, String str2, String str3, String str4, long j) {
        NetUtil.WebImage webImageFromUrl;
        if (!NetUtil.isHttpUrl(str) || ((!NetUtil.isDirectImageUrl(str) && (str4 == null || !str4.startsWith("image/"))) || (webImageFromUrl = NetUtil.webImageFromUrl(str)) == null)) {
            toast("Download ignorado: não é uma imagem. Você continua aqui dentro do app.");
        } else {
            askFolderAndDownload(Collections.singletonList(webImageFromUrl), this.socialWebName);
        }
    }

    /* renamed from: lambda$createSocialWebView$219$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m62xd4dadc08(NetUtil.WebImage webImage, String str, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            askFolderAndDownload(Collections.singletonList(webImage), this.socialWebName);
        } else {
            copyToClipboard("Imagem", str);
        }
    }

    /* renamed from: lambda$createSocialWebView$220$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m63xd249b432(WebView webView, View view) {
        final NetUtil.WebImage webImageFromUrl;
        WebView.HitTestResult hitTestResult = webView.getHitTestResult();
        int type = hitTestResult.getType();
        final String extra = hitTestResult.getExtra();
        if ((type != 5 && type != 8) || extra == null || !NetUtil.isHttpUrl(extra) || (webImageFromUrl = NetUtil.webImageFromUrl(extra)) == null) {
            return false;
        }
        themedDialog().setTitle("Imagem da página").setItems(new String[]{"⬇  Baixar para uma pasta do app", "Copiar link da imagem"}, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda169
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m62xd4dadc08(webImageFromUrl, extra, dialogInterface, i);
            }
        }).show();
        return true;
    }

    /* renamed from: lambda$downloadPinterestImages$307$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m64xb7e48bee(ImportProgress importProgress) {
        return importProgress.cancelled;
    }

    /* renamed from: lambda$downloadPinterestImages$308$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m65x2c23c44d(NetUtil.PinImage pinImage, Set set, AtomicInteger atomicInteger, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ImportProgress importProgress, int i, CountDownLatch countDownLatch) {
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
                    for (String str2 : pinImage.candidateUrls) {
                        if (importProgress.cancelled) {
                            break;
                        }
                        File newImageFile = this.store.newImageFile(extensionOfUrl(str2));
                        try {
                            NetUtil.downloadToFile(str2, newImageFile, new NetUtil.CancelFlag() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda150
                                @Override // com.victor.victorcria.NetUtil.CancelFlag
                                public final boolean isCancelled() {
                                    return MainActivity.this.m64xb7e48bee(importProgress);
                                }
                            });
                        } catch (Exception unused) {
                            newImageFile.delete();
                        }
                        if (isDecodableImage(newImageFile)) {
                            Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
                            imageItem.sourceKey = str;
                            imageItem.sourceOrigin = "web:" + str2;
                            synchronized (this.store) {
                                topic.images.add(imageItem);
                            }
                            if (atomicInteger2.incrementAndGet() % 20 == 0) {
                                synchronized (this.store) {
                                    topic.touch();
                                    this.store.save();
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
            updateImportProgress(importProgress, "Baixando " + incrementAndGet2 + " de " + i + " para \"" + topic.name + "\"…", incrementAndGet2, i);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$downloadPinterestImages$309$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m66xa062fcac(final Store.Topic topic, NetUtil.PinterestPage pinterestPage, final ImportProgress importProgress) {
        Set<String> sourceKeysFor;
        synchronized (this.store) {
            sourceKeysFor = this.store.sourceKeysFor(topic);
        }
        Set synchronizedSet = Collections.synchronizedSet(sourceKeysFor);
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = pinterestPage.images.size();
        updateImportProgress(importProgress, "Baixando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        for (final NetUtil.PinImage pinImage : pinterestPage.images) {
            final Set set = synchronizedSet;
            final CountDownLatch countDownLatch2 = countDownLatch;
            Set set2 = synchronizedSet;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m65x2c23c44d(pinImage, set, atomicInteger2, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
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
        synchronized (this.store) {
            topic.touch();
            this.store.save();
        }
        finishImport(importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, "Pinterest");
    }

    /* renamed from: lambda$downloadWebImages$257$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(ImportProgress importProgress) {
        return importProgress.cancelled;
    }

    /* renamed from: lambda$downloadWebImages$258$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(Set set, NetUtil.WebImage webImage, AtomicInteger atomicInteger, String str, Store.Topic topic, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, AtomicInteger atomicInteger4, ImportProgress importProgress, int i, CountDownLatch countDownLatch) {
        String str2 = null;
        int incrementAndGet;
        StringBuilder sb;
        try {
            if (importProgress.cancelled) {
                incrementAndGet = atomicInteger4.get();
                sb = new StringBuilder("Baixando ");
            } else {
                if (set.add(webImage.sourceKey)) {
                    boolean z = false;
                    int i2 = 0;
                    while (i2 < webImage.candidateUrls.size()) {
                        String str3 = webImage.candidateUrls.get(i2);
                        boolean z2 = i2 == webImage.candidateUrls.size() - 1;
                        if (importProgress.cancelled) {
                            break;
                        }
                        File newImageFile = this.store.newImageFile(webImage.extension());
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
                                        return MainActivity.this.m67lambda$downloadWebImages$257$comvictorvictorcriaMainActivity(importProgress);
                                    }
                                }, str2, str);
                                if (isDecodableImage(newImageFile) && (z2 || imageMaxDimension(newImageFile) >= 180)) {
                                    Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
                                    imageItem.sourceKey = webImage.sourceKey;
                                    imageItem.sourceOrigin = "web:" + str3;
                                    synchronized (this.store) {
                                        topic.images.add(imageItem);
                                    }
                                    if (atomicInteger2.incrementAndGet() % 20 == 0) {
                                        synchronized (this.store) {
                                            topic.touch();
                                            this.store.save();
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
            updateImportProgress(importProgress, "Baixando " + incrementAndGet2 + " de " + i + " para \"" + topic.name + "\"…", incrementAndGet2, i);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$downloadWebImages$259$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m69lambda$downloadWebImages$259$comvictorvictorcriaMainActivity(final Store.Topic topic, List list, final ImportProgress importProgress, final String str, String str2) {
        Set<String> sourceKeysFor;
        synchronized (this.store) {
            sourceKeysFor = this.store.sourceKeysFor(topic);
        }
        Set synchronizedSet = Collections.synchronizedSet(sourceKeysFor);
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = list.size();
        updateImportProgress(importProgress, "Baixando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        Iterator it = list.iterator();
        while (it.hasNext()) {
            final NetUtil.WebImage webImage = (NetUtil.WebImage) it.next();
            final Set set = synchronizedSet;
            final CountDownLatch countDownLatch2 = countDownLatch;
            Set set2 = synchronizedSet;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda244
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m68lambda$downloadWebImages$258$comvictorvictorcriaMainActivity(set, webImage, atomicInteger2, str, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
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
        synchronized (this.store) {
            topic.touch();
            this.store.save();
        }
        finishImport(importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, (str2 == null || str2.isEmpty()) ? "Redes sociais" : str2);
    }

    /* renamed from: lambda$editSocialLink$214$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m70lambda$editSocialLink$214$comvictorvictorcriaMainActivity(EditText editText, EditText editText2, boolean z, Store.SocialLink socialLink, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        String normalizeSocialUrl = NetUtil.normalizeSocialUrl(editText2.getText().toString());
        if (trim.isEmpty()) {
            toast("Dê um nome para o site.");
            return;
        }
        if (normalizeSocialUrl.isEmpty()) {
            toast("Cole um link válido. Ex.: pinterest.com/seuusuario/");
            return;
        }
        if (z) {
            socialLink = new Store.SocialLink(UUID.randomUUID().toString(), trim, normalizeSocialUrl);
            this.store.socialLinks.add(socialLink);
        } else {
            if (!normalizeSocialUrl.equals(socialLink.url)) {
                socialLink.lastUrl = "";
                dropSocialTabForLink(socialLink);
                if (this.socialWebLink == socialLink) this.socialWebLink = null;
            }
            socialLink.name = trim;
            socialLink.url = normalizeSocialUrl;
        }
        this.store.save();
        if (z) {
            openSocialLink(socialLink);
        } else {
            render();
        }
    }

    /* renamed from: lambda$editSocialLink$215$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m71lambda$editSocialLink$215$comvictorvictorcriaMainActivity(Store.SocialLink socialLink, DialogInterface dialogInterface, int i) {
        this.store.socialLinks.remove(socialLink);
        dropSocialTabForLink(socialLink);
        if (this.socialWebLink == socialLink) {
            this.socialWebLink = null;
        }
        this.store.save();
        render();
        toast("Rede removida do perfil.");
    }

    /* renamed from: lambda$editStudyItem$155$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m72lambda$editStudyItem$155$comvictorvictorcriaMainActivity(int[] iArr, Button[] buttonArr) {
        int i = 0;
        while (i < 3) {
            boolean z = iArr[0] == i;
            buttonArr[i].setBackground(roundedBg(z ? PRIORITY_COLORS[i] : Ui.SURFACE_ALT, 18));
            buttonArr[i].setTextColor(z ? PRIORITY_TEXT_COLORS[i] : Ui.TEXT_DIM);
            Button button = buttonArr[i];
            StringBuilder sb = new StringBuilder();
            sb.append(z ? "● " : "○ ");
            sb.append(PRIORITY_LABELS[i]);
            button.setText(sb.toString());
            i++;
        }
    }

    /* renamed from: lambda$editStudyItem$157$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m73lambda$editStudyItem$157$comvictorvictorcriaMainActivity(EditText editText, boolean z, int[] iArr, Store.StudyItem studyItem, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        if (trim.isEmpty()) {
            toast("Dê um nome ao estudo.");
            return;
        }
        if (z) {
            this.store.studyItems.add(new Store.StudyItem(UUID.randomUUID().toString(), trim, iArr[0]));
        } else {
            studyItem.title = trim;
            studyItem.priority = iArr[0];
        }
        this.store.save();
        render();
    }

    /* renamed from: lambda$editStudyItem$158$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m74lambda$editStudyItem$158$comvictorvictorcriaMainActivity(Store.StudyItem studyItem, DialogInterface dialogInterface, int i) {
        this.store.studyItems.remove(studyItem);
        this.store.save();
        render();
        toast("Estudo removido.");
    }

    /* renamed from: lambda$enrichPageCounts$104$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m75lambda$enrichPageCounts$104$comvictorvictorcriaMainActivity() {
        if (this.tab != 3 || this.readerOpen) {
            return;
        }
        refreshFilteredBooks();
    }

    /* renamed from: lambda$enrichPageCounts$105$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m76lambda$enrichPageCounts$105$comvictorvictorcriaMainActivity() {
        if (this.tab != 3 || this.readerOpen) {
            return;
        }
        refreshFilteredBooks();
    }

    /* renamed from: lambda$extractColors$189$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m77lambda$extractColors$189$comvictorvictorcriaMainActivity(List list) {
        if (list.isEmpty()) {
            toast("Não consegui extrair cores dessa imagem.");
            return;
        }
        this.customColors = list;
        this.colorsTopic = 0;
        float[] fArr = new float[3];
        Color.colorToHSV(((Integer) list.get(0)).intValue(), fArr);
        this.baseHue = fArr[0];
        this.baseSat = fArr[1];
        this.baseVal = Math.max(0.05f, fArr[2]);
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
                        arrayList = dominantColors(decodeStream, TAB_PROFILE);
                        decodeStream.recycle();
                    }
                } finally {
                }
            } finally {
            }
        } catch (Exception unused) {
        }
        final List fArrayList = arrayList;
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda211
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m77lambda$extractColors$189$comvictorvictorcriaMainActivity(fArrayList);
            }
        });
    }

    /* renamed from: lambda$finishImport$299$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m79lambda$finishImport$299$comvictorvictorcriaMainActivity(Store.Topic topic, DialogInterface dialogInterface, int i) {
        this.socialWebOpen = false;
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (this.socialWebView != null) {
            try { this.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        this.currentTopic = topic;
        this.tab = 1;
        exitSelection();
        render();
    }

    /* renamed from: lambda$finishImport$300$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m80lambda$finishImport$300$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {
        // Dentro de um site, nao reconstruir a tela: o WebView fica onde
        // Victor estava (reconstruir jogava a pagina de volta ao topo).
        if (!this.socialWebOpen) {
            render();
        }
    }

    /* renamed from: lambda$finishImport$301$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m81lambda$finishImport$301$comvictorvictorcriaMainActivity(ImportProgress importProgress, boolean z, int i, final Store.Topic topic, int i2, int i3, String str) {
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
        final Store.Board pinBoard = this.pendingPinterestBoard;
        final java.util.Set<String> pinBefore = this.pendingPinterestBeforeIds;
        if (pinBoard != null) {
            this.pendingPinterestBoard = null;
            this.pendingPinterestBeforeIds = null;
        }
        if (pinBoard != null && "Pinterest".equals(str)) {
            java.util.List<Store.ImageItem> novas = new java.util.ArrayList<>();
            for (Store.ImageItem img : topic.images) {
                if (pinBefore == null || !pinBefore.contains(img.id)) novas.add(img);
            }
            if (!novas.isEmpty()) {
                sb.append("\n\nToque em \"Escolher pra prancheta\" para selecionar quais das novas entram na prancheta agora.");
                AlertDialog pinDialog = themedDialog().setTitle(str).setMessage(sb.toString())
                    .setPositiveButton("Escolher pra prancheta", (d, w) ->
                        askImagesListToImportToBoard(pinBoard, topic, novas,
                            "Imagens novas do Pinterest — toque nas que vão pra prancheta:"))
                    .setNeutralButton("Abrir a pasta", (d, w) ->
                        m79lambda$finishImport$299$comvictorvictorcriaMainActivity(topic, d, w))
                    .setNegativeButton("Agora não", null).show();
                stylePopup(pinDialog);
                return;
            }
        }
        themedDialog().setTitle(str).setMessage(sb.toString()).setPositiveButton("Abrir a pasta", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda184
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i4) {
                MainActivity.this.m79lambda$finishImport$299$comvictorvictorcriaMainActivity(topic, dialogInterface, i4);
            }
        }).setNegativeButton("Agora não", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda185
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i4) {
                MainActivity.this.m80lambda$finishImport$300$comvictorvictorcriaMainActivity(dialogInterface, i4);
            }
        }).show();
    }

    /* renamed from: lambda$folderOptions$19$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m82lambda$folderOptions$19$comvictorvictorcriaMainActivity(Store.Topic topic, String str) {
        topic.name = str;
        this.store.save();
        render();
    }

    /* renamed from: lambda$folderOptions$20$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m83lambda$folderOptions$20$comvictorvictorcriaMainActivity(final Store.Topic topic, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            this.currentTopic = topic;
            exitSelection();
            render();
        } else {
            if (i == 1) {
                chooseFolderImagesForBoard(topic);
                return;
            }
            if (i == 2) {
                promptName("Renomear pasta", topic.name, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda2
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        MainActivity.this.m82lambda$folderOptions$19$comvictorvictorcriaMainActivity(topic, (String) obj);
                    }
                });
            } else if (i == 3) {
                enterFolderReorder();
            } else {
                confirmDeleteFolder(topic);
            }
        }
    }

    /* renamed from: lambda$handleBreakIntent$275$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m84lambda$handleBreakIntent$275$comvictorvictorcriaMainActivity(String str) {
        if (this.appForeground) {
            if (BreakReminderReceiver.KIND_PAUSE_DONE.equals(str)) {
                showPauseDoneCard();
            } else {
                showBreakReminderCard(false);
            }
        }
    }

    /* renamed from: lambda$hideMascotCard$260$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m86lambda$hideMascotCard$260$comvictorvictorcriaMainActivity() {
        this.mascotExiting = false;
        this.mascotView.setVisibility(8);
        this.mascotView.setTranslationX(0.0f);
        this.mascotView.setTranslationY(0.0f);
        this.mascotView.setAlpha(1.0f);
    }

    /* renamed from: lambda$imageOptions$62$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m87lambda$imageOptions$62$comvictorvictorcriaMainActivity(Store.ImageItem imageItem, String str) {
        String str2 = null;
        imageItem.title = str;
        this.store.save();
        render();
        if (str.isEmpty()) {
            str2 = "Título removido.";
        } else {
            str2 = "Imagem renomeada para \"" + str + "\".";
        }
        toast(str2);
    }

    /* renamed from: lambda$imageOptions$63$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m88lambda$imageOptions$63$comvictorvictorcriaMainActivity(Store.Topic topic, final Store.ImageItem imageItem, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            openViewer(topic, imageItem);
            return;
        }
        if (i == 1) {
            chooseBoardForImage(imageItem);
            return;
        }
        if (i == 2) {
            promptName("Renomear imagem", imageItem.title == null ? "" : imageItem.title, true, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda55
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    MainActivity.this.m87lambda$imageOptions$62$comvictorvictorcriaMainActivity(imageItem, (String) obj);
                }
            });
            return;
        }
        if (i == 3) {
            enterImageReorder(topic);
            return;
        }
        if (i == TAB_LESSONS) {
            openNotes(imageItem, new MainActivity$$ExternalSyntheticLambda56(this));
        } else if (i == 5) {
            moveImage(topic, imageItem);
        } else {
            confirmDeleteImage(topic, imageItem);
        }
    }

    /* renamed from: lambda$importBooks$106$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m89lambda$importBooks$106$comvictorvictorcriaMainActivity(AlertDialog alertDialog, int i, int i2) {
        alertDialog.dismiss();
        this.tab = 3;
        this.currentTopic = null;
        render();
        if (i == 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(i2);
            sb.append(i2 == 1 ? " livro adicionado." : " livros adicionados.");
            toast(sb.toString());
            return;
        }
        toast(i2 + " adicionados, " + i + " não abriram (protegido por senha, corrompido ou sem espaço livre).");
    }

    /* renamed from: lambda$importBooks$107$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m90lambda$importBooks$107$comvictorvictorcriaMainActivity(List list, final AlertDialog alertDialog) throws Exception {
        InputStream openInputStream = null;
        FileOutputStream fileOutputStream = null;
        Iterator it = list.iterator();
        int i = 0;
        int i2 = 0;
        while (it.hasNext()) {
            Uri uri = (Uri) it.next();
            File newBookFile = this.store.newBookFile();
            try {
                openInputStream = getContentResolver().openInputStream(uri);
                try {
                    fileOutputStream = new FileOutputStream(newBookFile);
                } finally {
                }
            } catch (Exception unused) {
                newBookFile.delete();
            }
            if (openInputStream == null) {
                throw new IllegalStateException("sem acesso");
            }
            try {
                byte[] bArr = new byte[65536];
                while (true) {
                    int read = openInputStream.read(bArr);
                    if (read <= 0) {
                        break;
                    } else {
                        fileOutputStream.write(bArr, 0, read);
                    }
                }
                fileOutputStream.close();
                if (openInputStream != null) {
                    openInputStream.close();
                }
                int pageCount = PdfUtil.pageCount(newBookFile);
                if (pageCount <= 0) {
                    newBookFile.delete();
                    i2++;
                } else {
                    Store.Book book = new Store.Book(Store.idOf(newBookFile), stripPdfExtension(displayName(uri)), newBookFile.getName(), System.currentTimeMillis());
                    book.pageCount = pageCount;
                    book.fileSize = newBookFile.length();
                    synchronized (this.store) {
                        this.store.books.add(book);
                    }
                    i++;
                }
            } finally {
            }
        }
        synchronized (this.store) {
            this.store.save();
        }
        final int fi2b = i2; final int fib = i;
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda223
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m89lambda$importBooks$106$comvictorvictorcriaMainActivity(alertDialog, fi2b, fib);
            }
        });
    }

    /* renamed from: lambda$importImages$72$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m91lambda$importImages$72$comvictorvictorcriaMainActivity(Uri uri, Store.Topic topic, AtomicInteger atomicInteger, AtomicInteger atomicInteger2, AtomicInteger atomicInteger3, final TextView textView, final int i, CountDownLatch countDownLatch) throws Exception {
        Runnable runnable;
        File newImageFile = null;
        InputStream openInputStream = null;
        FileOutputStream fileOutputStream = null;
        File file = null;
        try {
            try {
                String type = getContentResolver().getType(uri);
                String extensionFromMimeType = type != null ? MimeTypeMap.getSingleton().getExtensionFromMimeType(type) : null;
                if (extensionFromMimeType == null || extensionFromMimeType.isEmpty()) {
                    extensionFromMimeType = "jpg";
                }
                newImageFile = this.store.newImageFile(extensionFromMimeType);
                openInputStream = getContentResolver().openInputStream(uri);
                try {
                    fileOutputStream = new FileOutputStream(newImageFile);
                    try {
                    } finally {
                    }
                } catch (Throwable th) {
                    if (openInputStream != null) {
                        try {
                            openInputStream.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw new RuntimeException(th);
                }
            } catch (Throwable th3) {
                final int incrementAndGet = atomicInteger3.incrementAndGet();
                runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda186
                    @Override // java.lang.Runnable
                    public final void run() {
                        textView.setText("  Importando " + incrementAndGet + " de " + i + "…");
                    }
                });
                countDownLatch.countDown();
                throw th3;
            }
        } catch (Exception unused) {
            if (0 != 0) {
                file.delete();
            }
            atomicInteger2.incrementAndGet();
            final int incrementAndGet2 = atomicInteger3.incrementAndGet();
            runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda186
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText("  Importando " + incrementAndGet2 + " de " + i + "…");
                }
            };
        }
        if (openInputStream == null) {
            throw new IllegalStateException("sem acesso");
        }
        byte[] bArr = new byte[65536];
        while (true) {
            int read = openInputStream.read(bArr);
            if (read <= 0) {
                break;
            } else {
                fileOutputStream.write(bArr, 0, read);
            }
        }
        fileOutputStream.close();
        if (openInputStream != null) {
            openInputStream.close();
        }
        if (!isDecodableImage(newImageFile)) {
            newImageFile.delete();
            atomicInteger2.incrementAndGet();
            int doneBad = atomicInteger3.incrementAndGet();
            runOnUiThread(() -> textView.setText("  Importando " + doneBad + " de " + i + "…"));
            countDownLatch.countDown();
            return;
        }
        Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
        imageItem.sourceOrigin = "local:" + uri.toString();
        synchronized (this.store) {
            topic.images.add(imageItem);
        }
        atomicInteger.incrementAndGet();
        final int incrementAndGet3 = atomicInteger3.incrementAndGet();
        runnable = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda186
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText("  Importando " + incrementAndGet3 + " de " + i + "…");
            }
        };
        runOnUiThread(runnable);
        countDownLatch.countDown();
    }

    /* renamed from: lambda$importImages$73$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m92lambda$importImages$73$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Topic topic, int i, int i2) {
        alertDialog.dismiss();
        this.socialWebOpen = false;
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (this.socialWebView != null) {
            try { this.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        this.currentTopic = topic;
        this.tab = 1;
        render();
        if (i == 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(i2);
            sb.append(i2 == 1 ? " imagem adicionada." : " imagens adicionadas.");
            toast(sb.toString());
            return;
        }
        toast(i2 + " adicionadas, " + i + " falharam (talvez sem espaço livre).");
    }

    /* renamed from: lambda$importImages$74$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m93lambda$importImages$74$comvictorvictorcriaMainActivity(List list, final Store.Topic topic, final TextView textView, final AlertDialog alertDialog) {
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        AtomicInteger atomicInteger3 = new AtomicInteger();
        final int size = list.size();
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(TAB_LESSONS);
        final CountDownLatch countDownLatch = new CountDownLatch(size);
        Iterator it = list.iterator();
        while (it.hasNext()) {
            final Uri uri = (Uri) it.next();
            final AtomicInteger atomicInteger4 = atomicInteger3;
            newFixedThreadPool.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda221
                @Override // java.lang.Runnable
                public final void run() {
                    try { MainActivity.this.m91lambda$importImages$72$comvictorvictorcriaMainActivity(uri, topic, atomicInteger, atomicInteger2, atomicInteger4, textView, size, countDownLatch); } catch (Exception e) { }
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
        synchronized (this.store) {
            topic.touch();
            this.store.save();
        }
        int i = atomicInteger.get();
        int i2 = atomicInteger2.get();
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda222
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m92lambda$importImages$73$comvictorvictorcriaMainActivity(alertDialog, topic, i2, i);
            }
        });
    }

    /* renamed from: lambda$importImagesFromFolder$311$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m94x3c2b7c30(ImportProgress importProgress) {
        importProgress.dialog.dismiss();
        toast("Não consegui ler essa pasta. Tente escolher de novo.");
    }

    /* JADX WARN: Code restructure failed: missing block: B:63:0x015b, code lost:
    
        return;
     */
    /* renamed from: lambda$importImagesFromFolder$312$com-victor-victorcria-MainActivity, reason: not valid java name */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    /* synthetic */ void m95xb06ab48f(String[] strArr, java.util.Set set, AtomicInteger dup, Store.Topic topic, AtomicInteger saved, AtomicInteger failed, AtomicInteger progress, ImportProgress importProgress, int total, CountDownLatch countDownLatch) {
        File newImageFile = null;
        try {
            if (importProgress.cancelled) return;
            String uriStr = strArr != null && strArr.length > 0 ? strArr[0] : "";
            String key = "local:" + uriStr;
            if (!set.add(key)) { dup.incrementAndGet(); return; }
            Uri uri = Uri.parse(uriStr);
            String mime = strArr.length > 3 ? strArr[3] : "";
            String ext = mime != null && mime.contains("/") ? mime.substring(mime.lastIndexOf('/') + 1) : "jpg";
            if (ext.isEmpty() || ext.length() > 5) ext = "jpg";
            newImageFile = this.store.newImageFile(ext);
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(newImageFile)) {
                if (in == null) throw new IllegalStateException("sem acesso");
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            if (!isDecodableImage(newImageFile)) throw new IllegalStateException("não é imagem legível");
            Store.ImageItem imageItem = new Store.ImageItem(Store.idOf(newImageFile), newImageFile.getName(), System.currentTimeMillis());
            imageItem.sourceKey = key;
            imageItem.sourceOrigin = key;
            synchronized (this.store) { topic.images.add(imageItem); }
            if (saved.incrementAndGet() % 20 == 0) {
                synchronized (this.store) { topic.touch(); this.store.save(); }
            }
            newImageFile = null;
        } catch (Exception e) {
            if (newImageFile != null) newImageFile.delete();
            if (!importProgress.cancelled) failed.incrementAndGet();
        } finally {
            int done = progress.incrementAndGet();
            updateImportProgress(importProgress, "Copiando " + done + " de " + total + " para \"" + topic.name + "\"…", done, total);
            countDownLatch.countDown();
        }
    }

    /* renamed from: lambda$importImagesFromFolder$313$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m96x24a9ecee(Uri uri, final ImportProgress importProgress, final Store.Topic topic) {
        Set<String> sourceKeysFor;
        List<String[]> scanImageTree = scanImageTree(uri);
        if (scanImageTree == null) {
            releaseTreePermission(uri);
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda272
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m94x3c2b7c30(importProgress);
                }
            });
            return;
        }
        synchronized (this.store) {
            sourceKeysFor = this.store.sourceKeysFor(topic);
        }
        final Set synchronizedSet = Collections.synchronizedSet(sourceKeysFor);
        final AtomicInteger atomicInteger = new AtomicInteger();
        final AtomicInteger atomicInteger2 = new AtomicInteger();
        final AtomicInteger atomicInteger3 = new AtomicInteger();
        final AtomicInteger atomicInteger4 = new AtomicInteger();
        int size = scanImageTree.size();
        updateImportProgress(importProgress, "Copiando 0 de " + size + " para \"" + topic.name + "\"…", 0, size);
        ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(TAB_LESSONS);
        CountDownLatch countDownLatch = new CountDownLatch(size);
        for (final String[] strArr : scanImageTree) {
            final CountDownLatch countDownLatch2 = countDownLatch;
            ExecutorService executorService = newFixedThreadPool;
            int i = size;
            executorService.execute(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda273
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m95xb06ab48f(strArr, synchronizedSet, atomicInteger2, topic, atomicInteger, atomicInteger3, atomicInteger4, importProgress, i, countDownLatch2);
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
        synchronized (this.store) {
            topic.touch();
            this.store.save();
        }
        releaseTreePermission(uri);
        finishImport(importProgress, topic, atomicInteger.get(), atomicInteger2.get(), atomicInteger3.get(), importProgress.cancelled, "Pasta do celular");
    }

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
    /* synthetic */ void m98lambda$importProfilePhoto$124$comvictorvictorcriaMainActivity(Uri uri) throws Exception {
        InputStream openInputStream = null;
        FileOutputStream fileOutputStream = null;
        File profilePhotoFile = this.store.profilePhotoFile();
        File file = new File(profilePhotoFile.getParentFile(), "profile-photo.tmp");
        boolean z = false;
        try {
            openInputStream = getContentResolver().openInputStream(uri);
            try {
                fileOutputStream = new FileOutputStream(file);
                try {
                } finally {
                }
            } catch (Throwable th) {
                if (openInputStream != null) {
                    try {
                        openInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw new RuntimeException(th);
            }
        } catch (Exception unused) {
            if (file.exists()) {
                file.delete();
            }
        } catch (Throwable th3) {
            if (file.exists()) {
                file.delete();
            }
            throw th3;
        }
        if (openInputStream == null) {
            throw new IllegalStateException("sem acesso");
        }
        byte[] bArr = new byte[65536];
        while (true) {
            int read = openInputStream.read(bArr);
            if (read <= 0) {
                break;
            } else {
                fileOutputStream.write(bArr, 0, read);
            }
        }
        boolean z2 = file.length() > 0 && ImageUtil.decodeSampled(file, 128) != null;
        if (z2) {
            if (profilePhotoFile.exists()) {
                profilePhotoFile.delete();
            }
            z2 = file.renameTo(profilePhotoFile);
        }
        fileOutputStream.close();
        if (openInputStream != null) {
            openInputStream.close();
        }
        if (file.exists()) {
            file.delete();
        }
        z = z2;
        final boolean fz = z;
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda152
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m97lambda$importProfilePhoto$123$comvictorvictorcriaMainActivity(fz);
            }
        });
    }

    /* renamed from: lambda$lessonCard$198$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m99lambda$lessonCard$198$comvictorvictorcriaMainActivity(NetUtil.Video video, View view) {
        toast(this.store.toggleFavoriteLesson(favoriteFromVideo(video)) ? "Aula favoritada. Ela fica listada aqui mesmo offline." : "Aula removida das favoritas.");
        render();
    }

    /* renamed from: lambda$lessonCard$199$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m100lambda$lessonCard$199$comvictorvictorcriaMainActivity(NetUtil.Video video, View view) {
        openUrl(video.watchUrl());
    }

    /* renamed from: lambda$lessonCard$200$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m101lambda$lessonCard$200$comvictorvictorcriaMainActivity(NetUtil.Video video, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            openUrl(video.watchUrl());
            return;
        }
        if (i == 1) {
            this.store.toggleFavoriteLesson(favoriteFromVideo(video));
            render();
        } else {
            copyToClipboard("Vídeo", "https://www.youtube.com/watch?v=" + video.id);
        }
    }

    /* renamed from: lambda$lessonCard$201$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m102lambda$lessonCard$201$comvictorvictorcriaMainActivity(final NetUtil.Video video, View view) {
        AlertDialog.Builder title = themedDialog().setTitle(video.title);
        String[] strArr = new String[3];
        strArr[0] = "▶  Assistir no YouTube";
        strArr[1] = this.store.isFavoriteLesson(video.id) ? "★  Tirar das favoritas" : "☆  Favoritar aula";
        strArr[2] = "Copiar link do vídeo";
        title.setItems(strArr, new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda130
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m101lambda$lessonCard$200$comvictorvictorcriaMainActivity(video, dialogInterface, i);
            }
        }).show();
        return true;
    }

    /* renamed from: lambda$loadBookThumbInto$94$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m103lambda$loadBookThumbInto$94$comvictorvictorcriaMainActivity(Store.Book book, final String str, final ImageView imageView, final TextView textView) {
        final Bitmap loadOrCreateThumb = PdfUtil.loadOrCreateThumb(bookFdSupplier(book), this.store.bookThumbFile(book), 360);
        if (loadOrCreateThumb == null) {
            return;
        }
        this.thumbCache.put(str, loadOrCreateThumb);
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda86
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadBookThumbInto$93(str, imageView, loadOrCreateThumb, textView);
            }
        });
    }

    /* renamed from: lambda$loadLessonThumbInto$203$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m104xd9fd2865(NetUtil.Video video, final String str, final ImageView imageView) {
        File file = new File(getCacheDir(), "yt-thumbs");
        file.mkdirs();
        File file2 = new File(file, video.id + ".jpg");
        Bitmap decodeSampled = (!file2.exists() || file2.length() <= 0) ? null : ImageUtil.decodeSampled(file2, 480);
        if (decodeSampled == null && isOnline()) {
            try {
                NetUtil.downloadToFile(video.thumbUrl, file2, null);
                decodeSampled = ImageUtil.decodeSampled(file2, 480);
            } catch (Exception unused) {
            }
        }
        if (decodeSampled == null) {
            return;
        }
        this.thumbCache.put(str, decodeSampled);
        final Bitmap fDecode = decodeSampled;
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda321
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadLessonThumbInto$202(str, imageView, fDecode);
            }
        });
    }

    /* renamed from: lambda$loadMoreDenseGrid$242$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m105lambda$loadMoreDenseGrid$242$comvictorvictorcriaMainActivity() {
        AlertDialog alertDialog;
        if (this.socialWebOpen && (alertDialog = this.denseGridDialog) != null && alertDialog.isShowing()) {
            collectImagesFromPage(2);
        } else {
            this.denseGridLoading = false;
            updateDenseLoadMoreButton();
        }
    }

    /* renamed from: lambda$loadProfilePhotoInto$122$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m106x318d2458(File file, final String str, final ImageView imageView, final TextView textView) {
        Bitmap decodeSampled = ImageUtil.decodeSampled(file, THUMB_SIZE);
        if (decodeSampled == null) {
            return;
        }
        this.thumbCache.put(str, decodeSampled);
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda248
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadProfilePhotoInto$121(str, imageView, decodeSampled, textView);
            }
        });
    }

    /* renamed from: lambda$loadThumbInto$34$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m107lambda$loadThumbInto$34$comvictorvictorcriaMainActivity(final Store.ImageItem imageItem, final ImageView imageView) {
        final Bitmap loadOrCreateThumb = ImageUtil.loadOrCreateThumb(this.store.imageFile(imageItem), this.store.thumbFile(imageItem), THUMB_SIZE);
        if (loadOrCreateThumb == null) {
            return;
        }
        this.thumbCache.put(imageItem.id + ":" + this.store.imageFile(imageItem).lastModified(), loadOrCreateThumb);
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda153
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadThumbInto$33(imageItem, imageView, loadOrCreateThumb);
            }
        });
    }

    /* renamed from: lambda$loadWebThumbIntoTarget$255$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m108xd4e4fd8d(final String str, int i, String str2, String str3, final ImageView imageView) {
        String str4 = null;
        File file = new File(getCacheDir(), "web-thumbs");
        file.mkdirs();
        File file2 = new File(file, Integer.toHexString(str.hashCode()) + ".jpg");
        Bitmap decodeSampled = (!file2.exists() || file2.length() <= 0) ? null : ImageUtil.decodeSampled(file2, i);
        if (decodeSampled == null && isOnline()) {
            try {
                str4 = CookieManager.getInstance().getCookie(str2);
            } catch (Exception unused) {
                str4 = null;
            }
            try {
                NetUtil.downloadToFile(str2, file2, null, str4, str3);
                decodeSampled = ImageUtil.decodeSampled(file2, i);
                if (decodeSampled == null) {
                    file2.delete();
                }
            } catch (Exception unused2) {
            }
        }
        if (decodeSampled == null) {
            return;
        }
        this.thumbCache.put(str, decodeSampled);
        final Bitmap fDecode2 = decodeSampled;
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda32
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$loadWebThumbIntoTarget$254(str, imageView, fDecode2);
            }
        });
    }

    /* renamed from: lambda$maybePromptBreakReminder$261$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m109x124a1b66(Store.Board board) {
        if (this.appForeground && this.boardOpen && this.currentBoard == board && this.tab == 2 && !this.mascotShowing) {
            showBreakPrompt(board);
        }
    }

    /* renamed from: lambda$moveImage$66$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m110lambda$moveImage$66$comvictorvictorcriaMainActivity(Store.Topic topic, Store.ImageItem imageItem, List list, DialogInterface dialogInterface, int i) {
        topic.images.remove(imageItem);
        topic.touch();
        ((Store.Topic) list.get(i)).images.add(imageItem);
        ((Store.Topic) list.get(i)).touch();
        this.store.save();
        render();
        toast("Imagem movida para \"" + ((Store.Topic) list.get(i)).name + "\".");
    }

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

    /* renamed from: lambda$openReaderSession$115$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m114lambda$openReaderSession$115$comvictorvictorcriaMainActivity(int i, Store.Book book, PdfUtil.Session session, int i2) {
        if (i != this.readerRenderToken || !this.readerOpen || this.readerBook != book) {
            session.close();
            return;
        }
        this.readerSession = session;
        this.readerPageCount = i2;
        book.pageCount = i2;
        this.readerPage = Math.min(this.readerPage, i2 - 1);
        renderReaderPage();
    }

    /* renamed from: lambda$openReaderSession$116$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m115lambda$openReaderSession$116$comvictorvictorcriaMainActivity(int i) {
        if (i == this.readerRenderToken && this.readerOpen) {
            this.readerLoading.setVisibility(8);
            toast("Não consegui abrir este PDF. Ele pode estar protegido por senha, corrompido ou ter sido movido da pasta.");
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
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda166
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m114lambda$openReaderSession$115$comvictorvictorcriaMainActivity(i, book, fSession, pageCount);
                }
            });
        } catch (Exception unused2) {
            session2 = session;
            if (session2 != null) {
                session2.close();
            }
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda167
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m115lambda$openReaderSession$116$comvictorvictorcriaMainActivity(i);
                }
            });
        }
    }

    /* renamed from: lambda$pickFolderThenImages$69$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m117xbf131f4b(String str) {
        pickImagesFor(this.store.addTopic(str));
    }

    /* renamed from: lambda$pickFolderThenImages$70$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m118xbc81f775(DialogInterface dialogInterface, int i) {
        pickImagesFor(this.store.topics.get(i));
    }

    /* renamed from: lambda$promptCustomBreakInterval$266$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m119x20cb6f31(EditText editText, Store.Board board, DialogInterface dialogInterface, int i) {
        int i2;
        try {
            i2 = Integer.parseInt(editText.getText().toString().trim());
        } catch (Exception unused) {
            i2 = 0;
        }
        if (i2 < 1 || i2 > 480) {
            toast("Escolha de 1 a 480 minutos.");
            return;
        }
        if (board != null && this.tab == 2 && this.boardOpen) {
            chooseBreakInterval(board, i2);
            return;
        }
        this.store.breakIntervalMinutes = i2;
        this.store.save();
        toast("Intervalo padrão: " + i2 + " min.");
        renderPreservingScroll();
    }

    /* renamed from: lambda$promptGoToPage$120$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m120lambda$promptGoToPage$120$comvictorvictorcriaMainActivity(EditText editText, DialogInterface dialogInterface, int i) {
        try {
            int parseInt = Integer.parseInt(editText.getText().toString().trim());
            if (parseInt >= 1 && parseInt <= this.readerPageCount) {
                goToReaderPage(parseInt - 1);
                return;
            }
            toast("Digite uma página entre 1 e " + this.readerPageCount + ".");
        } catch (NumberFormatException unused) {
            toast("Digite o número da página.");
        }
    }

    /* renamed from: lambda$promptName$27$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m121lambda$promptName$27$comvictorvictorcriaMainActivity(EditText editText, boolean z, Consumer consumer, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        if (!trim.isEmpty() || z) {
            consumer.accept(trim);
        } else {
            toast("Dê um nome.");
        }
    }

    /* renamed from: lambda$renderReaderPage$118$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(int i, Bitmap bitmap, int i2) {
        m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i, bitmap, i2, 0, 0);
    }

    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
            int i, Bitmap bitmap, int i2, int prevSize, int currSize) {
        m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i, bitmap, i2, prevSize, currSize, 0);
    }

    /* synthetic */ void m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
            int i, Bitmap bitmap, int i2, int prevSize, int currSize, int nextSize) {
        if (i != this.readerRenderToken) {
            // renderização antiga: quem manda no estado é a mais nova; não
            // destravar nem apagar o deslocamento pendente dela
            return;
        }
        if (i == this.readerRenderToken && this.readerOpen) {
            this.readerLoading.setVisibility(8);
            if (bitmap == null) {
                // avanço falhou: volta p/ página de origem, não pula a que falhou
                if (this.readerAdvanceFrom >= 0 && this.readerAdvanceFrom != this.readerPage) {
                    this.readerPage = this.readerAdvanceFrom;
                    if (this.readerBook != null) {
                        this.readerBook.lastPage = this.readerPage;
                        saveStoreAsyncCoalesced();
                    }
                    updateReaderChrome();
                }
                this.readerAdvanceFrom = -1;
                this.readerAdvancing = false;
                this.pendingReaderShiftX = 0f;
                this.pendingReaderShiftY = 0f;
                this.pendingReaderSeamless = false;
                toast("Não consegui mostrar a página " + (i2 + 1) + " deste PDF.");
                return;
            }
            this.readerPrevSize = prevSize;
            this.readerCurrSize = currSize;
            this.readerNextSize = nextSize;
            boolean seamless = this.readerAdvancing && this.pendingReaderSeamless;
            float focus = prevSize > 0 ? prevSize + 24 : 0;
            this.readerZoom.setContinuous(this.readerMode,
                    this.readerMode == 2 ? focus : 0f,
                    this.readerMode == 1 ? focus : 0f);
            this.readerZoom.setImageBitmap(bitmap);
            if (seamless) {
                // mesmo ponto visual, sem corte: só desloca o composto novo
                this.readerZoom.keepViewWithShift(this.pendingReaderShiftX, this.pendingReaderShiftY);
            } else {
                this.readerZoom.resetZoom();
                float f = this.pendingReaderZoom;
                if (f > 1.01f) {
                    this.readerZoom.m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(f);
                    this.pendingReaderZoom = 1.0f;
                }
            }
            this.readerAdvancing = false;
            this.readerAdvanceFrom = -1;
            this.pendingReaderShiftX = 0f;
            this.pendingReaderShiftY = 0f;
                this.pendingReaderSeamless = false;
            // se o dedo/inércia continuou durante a renderização, já reavalia
            checkReaderContinuousEdge();
        }
    }

    /* renamed from: lambda$renderReaderPage$119$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m123lambda$renderReaderPage$119$comvictorvictorcriaMainActivity(PdfUtil.Session session, final int i, int i2, final int i3) {
        // render obsoleto (toque rápido em Próxima/troca de modo/livro):
        // nem começa, para não atrasar a página final nem poluir o cache
        if (i3 != this.readerRenderToken) return;
        final int mode = this.readerMode;
        if (mode == 0) {
            final Bitmap single = session.renderPage(i, i2, 3072, 7000000L);
            runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i3, single, i, 0, 0));
            return;
        }
        boolean vertical = mode == 1;
        // anterior só existe se houver página anterior (a 1ª página não se duplica)
        Bitmap a = i > 0 ? cachedReaderPage(session, i - 1, i2) : null;
        if (i3 != this.readerRenderToken) return;
        Bitmap b = cachedReaderPage(session, i, i2);
        if (i3 != this.readerRenderToken) return;
        Bitmap c3 = cachedReaderPage(session, i + 1, i2);
        if (b == null) {
            runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i3, null, i, 0, 0));
            return;
        }
        Bitmap[] parts = {a, b, c3};
        int gap = 24;
        int total = 0, cross = 0, count = 0;
        for (Bitmap p : parts) {
            if (p == null) continue;
            total += (vertical ? p.getHeight() : p.getWidth()) + (count > 0 ? gap : 0);
            cross = Math.max(cross, vertical ? p.getWidth() : p.getHeight());
            count++;
        }
        final Bitmap composite;
        try {
            composite = Bitmap.createBitmap(
                    vertical ? cross : total, vertical ? total : cross, Bitmap.Config.RGB_565);
        } catch (OutOfMemoryError oom) {
            synchronized (this.readerPageCache) { this.readerPageCache.clear(); }
            runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(i3, null, i, 0, 0));
            return;
        }
        android.graphics.Canvas cv = new android.graphics.Canvas(composite);
        cv.drawColor(-16777216);
        int pos = 0;
        for (Bitmap p : parts) {
            if (p == null) continue;
            if (vertical) {
                cv.drawBitmap(p, (cross - p.getWidth()) / 2f, pos, null);
                pos += p.getHeight() + gap;
            } else {
                cv.drawBitmap(p, pos, (cross - p.getHeight()) / 2f, null);
                pos += p.getWidth() + gap;
            }
        }
        final int prevSize = a == null ? 0 : (vertical ? a.getHeight() : a.getWidth());
        final int currSize = vertical ? b.getHeight() : b.getWidth();
        final int nextSize = c3 == null ? 0 : (vertical ? c3.getHeight() : c3.getWidth());
        runOnUiThread(() -> m122lambda$renderReaderPage$118$comvictorvictorcriaMainActivity(
                i3, composite, i, prevSize, currSize, nextSize));
    }

    /* renamed from: lambda$reorderBanner$6$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m124lambda$reorderBanner$6$comvictorvictorcriaMainActivity(View view) {
        finishReorder();
    }

    /* renamed from: lambda$reorderDragListener$8$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m125lambda$reorderDragListener$8$comvictorvictorcriaMainActivity(GridView gridView, IntBinaryOperator intBinaryOperator, BaseAdapter baseAdapter, View view, DragEvent dragEvent) {
        int i;
        int applyAsInt;
        int action = dragEvent.getAction();
        if (action != 2) {
            if (action == 3) {
                if (this.dragChanged) {
                    this.store.save();
                }
                return true;
            }
            if (action != TAB_LESSONS) {
                return true;
            }
            if (this.dragChanged) {
                this.store.save();
            }
            this.dragFromPosition = -1;
            this.dragChanged = false;
            baseAdapter.notifyDataSetChanged();
            return true;
        }
        float y = dragEvent.getY();
        if (y < dp(72)) {
            gridView.scrollListBy(-dp(26));
        } else if (y > gridView.getHeight() - dp(72)) {
            gridView.scrollListBy(dp(26));
        }
        int pointToPosition = gridView.pointToPosition((int) dragEvent.getX(), (int) dragEvent.getY());
        if (pointToPosition != -1 && (i = this.dragFromPosition) >= 0 && pointToPosition != i && (applyAsInt = intBinaryOperator.applyAsInt(i, pointToPosition)) >= 0) {
            this.dragFromPosition = applyAsInt;
            this.dragChanged = true;
            gridView.performHapticFeedback(TAB_LESSONS);
            baseAdapter.notifyDataSetChanged();
        }
        return true;
    }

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
        themedDialog().setTitle("Excluir paleta?").setMessage("\"" + palette.name + "\" será apagada.").setPositiveButton("Excluir", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda67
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
        this.customColors = arrayList;
        float[] fArr = new float[3];
        Color.colorToHSV(((Integer) arrayList.get(0)).intValue(), fArr);
        this.baseHue = fArr[0];
        this.baseSat = fArr[1];
        this.baseVal = Math.max(0.05f, fArr[2]);
        this.colorsTopic = 0;
        render();
        toast("Paleta \"" + palette.name + "\" carregada. Toque numa cor para copiar.");
    }

    /* renamed from: lambda$scanBookFolder$100$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m130lambda$scanBookFolder$100$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {
        this.bookScanGeneration++;
    }

    /* renamed from: lambda$scanBookFolder$101$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m131lambda$scanBookFolder$101$comvictorvictorcriaMainActivity(AlertDialog alertDialog) {
        alertDialog.dismiss();
        this.bookFolderWarning = "Não consegui ler a pasta escolhida (ela pode ter sido movida ou apagada). Toque em \"Trocar pasta\" e escolha de novo.";
        this.tab = 3;
        render();
    }

    /* renamed from: lambda$scanBookFolder$102$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m132lambda$scanBookFolder$102$comvictorvictorcriaMainActivity(AlertDialog alertDialog, int i, int i2) {
        String sb = null;
        alertDialog.dismiss();
        if (i != this.bookScanGeneration) {
            return;
        }
        this.bookFolderWarning = "";
        this.tab = 3;
        this.currentTopic = null;
        render();
        if (i2 == 0) {
            sb = "Nenhum PDF encontrado nessa pasta.";
        } else {
            StringBuilder sb2 = new StringBuilder();
            sb2.append(i2);
            sb2.append(i2 == 1 ? " livro na biblioteca." : " livros na biblioteca.");
            sb = sb2.toString();
        }
        toast(sb);
    }

    /* renamed from: lambda$scanBookFolder$103$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m133lambda$scanBookFolder$103$comvictorvictorcriaMainActivity(Uri uri, final int i, final AlertDialog alertDialog) {
        try {
            scanBookFolderInner(uri, i, alertDialog);
        } catch (Throwable t) {
            runOnUiThread(() -> {
                try { alertDialog.dismiss(); } catch (Exception ignored) { }
                toast("Erro ao ler a pasta de PDFs. Tente uma pasta menor ou só com os PDFs.");
                render();
            });
        }
    }

    private void scanBookFolderInner(Uri uri, final int i, final AlertDialog alertDialog) {
        Iterator<ScannedBook> it;
        List<ScannedBook> scanTree = scanTree(uri, i);
        if (i != this.bookScanGeneration) {
            Objects.requireNonNull(alertDialog);
            runOnUiThread(new MainActivity$$ExternalSyntheticLambda15(alertDialog));
            return;
        }
        if (scanTree == null) {
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda51
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m131lambda$scanBookFolder$101$comvictorvictorcriaMainActivity(alertDialog);
                }
            });
            return;
        }
        ArrayList arrayList = new ArrayList();
        synchronized (this.store) {
            HashMap hashMap = new HashMap();
            for (Store.Book book : this.store.books) {
                hashMap.put(book.id, book);
            }
            for (Store.Book book2 : this.store.books) {
                if (book2.sourceFolderUri == null || book2.sourceFolderUri.isEmpty()) {
                    arrayList.add(book2);
                }
            }
            Iterator<ScannedBook> it2 = scanTree.iterator();
            while (it2.hasNext()) {
                ScannedBook next = it2.next();
                if (!this.store.excludedBookIds.contains(next.id) && !this.store.isBookInTrash(next.id)) {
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
            this.store.books.clear();
            this.store.books.addAll(arrayList);
            this.store.save();
        }
        final int size = arrayList.size();
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda52
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m132lambda$scanBookFolder$102$comvictorvictorcriaMainActivity(alertDialog, i, size);
            }
        });
        enrichPageCounts(i, arrayList);
    }

    /* renamed from: lambda$scheduleDenseVerify$233$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m134x1f4afe9f(int i, int i2, String str, String str2) {
        String str3 = "";
        if (str2 != null) {
            try {
                str3 = str2.replace("\"", "").trim();
            } catch (Exception unused) {
                return;
            }
        }
        String[] split = str3.split(",");
        int parseInt, parseInt2, parseInt3;
        try {
            if (split.length < 3) return;
            parseInt = Integer.parseInt(split[0].trim());
            parseInt2 = Integer.parseInt(split[1].trim());
            parseInt3 = Integer.parseInt(split[2].trim());
        } catch (Exception unused) {
            return;
        }
        int i3 = i <= TAB_LESSONS ? i : i - 1;
        if ((parseInt2 >= 12 || parseInt3 >= 12) && parseInt < i3 && i2 == this.denseVerifyGeneration && this.socialWebOpen) {
            this.denseCssFailedDomains.add(str);
            removeDenseGridCss();
            toast("A grade na página não pegou aqui — abrindo a grade do app.");
            openDenseNativeGrid(i);
        }
    }

    /* renamed from: lambda$scheduleDenseVerify$234$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m135x938a36fe(final int i, final int i2, WebView webView, final String str) {
        if (i == this.denseVerifyGeneration && this.socialWebOpen && activeSocialWebView() != null && denseColumnsFor(currentSocialUrl()) == i2) {
            webView.evaluateJavascript("(function(){try{var cards=document.querySelectorAll('.vc-pin');var lefts={};var total=0;for(var i=0;i<cards.length;i++){var r=cards[i].getBoundingClientRect();if(r.width<10)continue;total++;if(r.top<window.innerHeight*2&&r.bottom>0)lefts[Math.round(r.left/12)]=1;}var large=0;var imgs=document.images;for(var j=0;j<imgs.length;j++){if(imgs[j].naturalWidth>=200&&imgs[j].clientWidth>=40)large++;}return Object.keys(lefts).length+','+total+','+large;}catch(e){return '0,0,0';}})();", new ValueCallback() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda0
                @Override // android.webkit.ValueCallback
                public final void onReceiveValue(Object obj) {
                    MainActivity.this.m134x1f4afe9f(i2, i, str, (String) obj);
                }
            });
        }
    }

    /* renamed from: lambda$searchLessons$204$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m136lambda$searchLessons$204$comvictorvictorcriaMainActivity(int i, List list, String str) {
        String str2 = null;
        if (i != this.lessonSearchGeneration) {
            return;
        }
        this.lessonSearching = false;
        this.lessonResults.clear();
        this.lessonResults.addAll(list);
        if (list.isEmpty()) {
            str2 = "Não achei aulas para \"" + str + "\" agora. Tente outras palavras ou abra a busca direto no YouTube no botão abaixo.";
        } else {
            str2 = list.size() + " aulas recomendadas para \"" + str + "\" — toque numa para assistir.";
        }
        this.lessonStatus = str2;
        render();
    }

    /* renamed from: lambda$searchLessons$205$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m137lambda$searchLessons$205$comvictorvictorcriaMainActivity(int i) {
        if (i != this.lessonSearchGeneration) {
            return;
        }
        this.lessonSearching = false;
        this.lessonResults.clear();
        this.lessonStatus = "⚠ Não consegui buscar no YouTube agora (sem conexão ou o YouTube bloqueou a busca). Use o botão abaixo para abrir a mesma busca direto no YouTube — o resto do app segue offline.";
        render();
    }

    /* renamed from: lambda$searchLessons$206$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m138lambda$searchLessons$206$comvictorvictorcriaMainActivity(final String str, boolean z, final int i) {
        try {
            final List<NetUtil.Video> searchLessons = NetUtil.searchLessons(str, z);
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda258
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m136lambda$searchLessons$204$comvictorvictorcriaMainActivity(i, searchLessons, str);
                }
            });
        } catch (Exception unused) {
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda259
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m137lambda$searchLessons$205$comvictorvictorcriaMainActivity(i);
                }
            });
        }
    }

    /* renamed from: lambda$showBoardChooser$159$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m139lambda$showBoardChooser$159$comvictorvictorcriaMainActivity(String str) {
        openBoard(this.store.addBoard(str));
    }

    /* renamed from: lambda$showBoardChooser$160$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m140lambda$showBoardChooser$160$comvictorvictorcriaMainActivity(View view) {
        promptName("Nova prancheta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda284
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m139lambda$showBoardChooser$159$comvictorvictorcriaMainActivity((String) obj);
            }
        });
    }

    /* renamed from: lambda$showBoardTab$165$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m141lambda$showBoardTab$165$comvictorvictorcriaMainActivity(View view) {
        this.boardOpen = false;
        render();
    }

    /* renamed from: lambda$showBoardTab$166$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m142lambda$showBoardTab$166$comvictorvictorcriaMainActivity(View view) {
        this.boardOpen = false;
        render();
    }

    /* renamed from: lambda$showBoardTab$167$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m143lambda$showBoardTab$167$comvictorvictorcriaMainActivity(String str) {
        openBoard(this.store.addBoard(str));
    }

    /* renamed from: lambda$showBoardTab$168$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m144lambda$showBoardTab$168$comvictorvictorcriaMainActivity(View view) {
        promptName("Nova prancheta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda148
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m143lambda$showBoardTab$167$comvictorvictorcriaMainActivity((String) obj);
            }
        });
    }

    /* renamed from: lambda$showBoardTab$169$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m145lambda$showBoardTab$169$comvictorvictorcriaMainActivity(Store.Board board, View view) {
        boardOptions(board);
    }

    /* renamed from: lambda$showBoardTab$170$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m146lambda$showBoardTab$170$comvictorvictorcriaMainActivity() {
        BoardView boardView = this.boardView;
        if (boardView != null) {
            boardView.refreshIndex();
        }
    }

    /* renamed from: lambda$showBoardTab$171$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m147lambda$showBoardTab$171$comvictorvictorcriaMainActivity(View view) {
        BoardView boardView = this.boardView;
        if (boardView == null || boardView.selected == null) {
            toast("Toque numa imagem para selecionar primeiro.");
            return;
        }
        Store.ImageItem imageItem = this.store.imageIndex().get(this.boardView.selected.imageId);
        if (imageItem != null) {
            openNotes(imageItem, new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda179
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m146lambda$showBoardTab$170$comvictorvictorcriaMainActivity();
                }
            });
        }
    }

    /* renamed from: lambda$showBoardTab$172$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m148lambda$showBoardTab$172$comvictorvictorcriaMainActivity(View view) {
        BoardView boardView = this.boardView;
        boolean z = (boardView == null || boardView.connectMode) ? false : true;
        BoardView boardView2 = this.boardView;
        if (boardView2 != null) {
            boardView2.setConnectMode(z);
        }
        updateBoardToolbar();
        toast(z ? "Modo conectar: toque numa imagem e depois em outra." : "Modo conectar desligado.");
    }

    /* renamed from: lambda$showBoardTab$173$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m149lambda$showBoardTab$173$comvictorvictorcriaMainActivity(Store.Board board, View view) {
        BoardView boardView = this.boardView;
        if (boardView == null || boardView.selected == null) {
            toast("Toque numa imagem para selecionar primeiro.");
            return;
        }
        board.removeItem(this.boardView.selected);
        this.store.save();
        this.boardView.clearSelection();
        this.boardView.invalidate();
        updateBoardToolbar();
        toast("Imagem tirada da prancheta (continua na pasta).");
    }

    /* renamed from: lambda$showBoardTab$174$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m150lambda$showBoardTab$174$comvictorvictorcriaMainActivity(View view) {
        BoardView boardView = this.boardView;
        if (boardView != null) {
            boardView.resetView();
        }
    }

    /* renamed from: lambda$showBookReader$109$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m151lambda$showBookReader$109$comvictorvictorcriaMainActivity(float[] fArr, View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 0) {
            fArr[0] = motionEvent.getX();
            fArr[1] = motionEvent.getY();
        } else if (motionEvent.getActionMasked() == 1 && this.readerMode == 0 && !this.readerZoom.isZoomed()) {
            float x = motionEvent.getX() - fArr[0];
            float y = motionEvent.getY() - fArr[1];
            if (Math.abs(x) > dp(80) && Math.abs(y) < dp(70)) {
                goToReaderPage(this.readerPage + (x >= 0.0f ? -1 : 1));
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
        goToReaderPage(this.readerPage - 1);
    }

    /* renamed from: lambda$showBookReader$113$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m155lambda$showBookReader$113$comvictorvictorcriaMainActivity(View view) {
        promptGoToPage();
    }

    /* renamed from: lambda$showBookReader$114$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m156lambda$showBookReader$114$comvictorvictorcriaMainActivity(View view) {
        goToReaderPage(this.readerPage + 1);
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
        this.bookSortMode = num.intValue();
        refreshFilteredBooks();
        render();
    }

    /* renamed from: lambda$showBooksTab$90$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m163lambda$showBooksTab$90$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        if (i < this.filteredBooks.size()) {
            openReader(this.filteredBooks.get(i));
        }
    }

    /* renamed from: lambda$showBooksTab$91$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m164lambda$showBooksTab$91$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        if (i >= this.filteredBooks.size()) {
            return true;
        }
        bookOptions(this.filteredBooks.get(i));
        return true;
    }

    /* renamed from: lambda$showBreakPrompt$262$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m165lambda$showBreakPrompt$262$comvictorvictorcriaMainActivity(Store.Board board, DialogInterface dialogInterface, int i) {
        chooseNoBreakReminder(board);
    }

    /* renamed from: lambda$showBreakPrompt$263$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m166lambda$showBreakPrompt$263$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, int i, View view) {
        alertDialog.dismiss();
        chooseBreakInterval(board, i);
    }

    /* renamed from: lambda$showBreakPrompt$264$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m167lambda$showBreakPrompt$264$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, View view) {
        alertDialog.dismiss();
        promptCustomBreakInterval(board);
    }

    /* renamed from: lambda$showBreakPrompt$265$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m168lambda$showBreakPrompt$265$comvictorvictorcriaMainActivity(AlertDialog alertDialog, Store.Board board, View view) {
        alertDialog.dismiss();
        chooseNoBreakReminder(board);
    }

    /* renamed from: lambda$showBreakReminderCard$269$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m170x86748059() {
        disableBreakReminders(true);
    }

    /* renamed from: lambda$showBreakReminderCard$270$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m171x83e35883() {
        m169x123547fa(5);
    }

    /* renamed from: lambda$showColorsTab$179$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m172lambda$showColorsTab$179$comvictorvictorcriaMainActivity(float f, float f2) {
        this.baseHue = f;
        this.baseSat = f2;
        this.customColors = null;
        updateColorUi();
    }

    /* renamed from: lambda$showColorsTab$180$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m173lambda$showColorsTab$180$comvictorvictorcriaMainActivity(View view) {
        copyToClipboard("Cor", hexOf(baseColor()));
    }

    /* renamed from: lambda$showColorsTab$181$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m174lambda$showColorsTab$181$comvictorvictorcriaMainActivity(int i, View view) {
        this.harmonyIndex = i;
        this.customColors = null;
        renderPreservingScroll();
    }

    /* renamed from: lambda$showColorsTab$182$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m175lambda$showColorsTab$182$comvictorvictorcriaMainActivity(List list, String str) {
        this.store.addPalette(str, list);
        toast("Paleta \"" + str + "\" salva.");
        render();
    }

    /* renamed from: lambda$showColorsTab$183$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m176lambda$showColorsTab$183$comvictorvictorcriaMainActivity(View view) {
        ArrayList arrayList = new ArrayList();
        Iterator<Integer> it = currentPaletteColors().iterator();
        while (it.hasNext()) {
            arrayList.add(hexOf(it.next().intValue()));
        }
        promptName("Nome da paleta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda89
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m175lambda$showColorsTab$182$comvictorvictorcriaMainActivity(arrayList, (String) obj);
            }
        });
    }

    /* renamed from: lambda$showColorsTab$184$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m177lambda$showColorsTab$184$comvictorvictorcriaMainActivity(View view) {
        pickImageForColors();
    }

    /* renamed from: lambda$showDenseIndicator$231$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m178lambda$showDenseIndicator$231$comvictorvictorcriaMainActivity() {
        TextView textView = this.denseIndicator;
        if (textView != null) {
            textView.setVisibility(8);
        }
    }

    /* renamed from: lambda$showDenseIndicator$232$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m179lambda$showDenseIndicator$232$comvictorvictorcriaMainActivity() {
        TextView textView = this.denseIndicator;
        if (textView != null) {
            textView.animate().alpha(0.0f).setDuration(250L).withEndAction(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda174
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m178lambda$showDenseIndicator$231$comvictorvictorcriaMainActivity();
                }
            }).start();
        }
    }

    /* renamed from: lambda$showDenseNativeGrid$235$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m180xdceed33f(AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= this.denseGridImages.size()) {
            return;
        }
        showDensePreview(this.denseGridImages.get(i));
    }

    /* renamed from: lambda$showDenseNativeGrid$236$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ Integer m181x512e0b9e() {
        return Integer.valueOf(this.denseGridColumns);
    }

    /* renamed from: lambda$showDenseNativeGrid$237$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m182xc56d43fd(Integer num) {
        this.denseGridColumns = num.intValue();
        saveDenseColumns(denseDomainKey(currentSocialUrl()), num.intValue());
        refreshDenseButton();
        GridView gridView = this.denseGridView;
        if (gridView != null) {
            gridView.setNumColumns(num.intValue());
        }
        BaseAdapter baseAdapter = this.denseGridAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateDenseHeader();
        showDenseIndicator(num.intValue());
    }

    /* renamed from: lambda$showDenseNativeGrid$238$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m183x39ac7c5c(View view) {
        this.denseGridDialog.dismiss();
    }

    /* renamed from: lambda$showDenseNativeGrid$239$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m184xadebb4bb(View view) {
        loadMoreDenseGrid();
    }

    /* renamed from: lambda$showDenseNativeGrid$240$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m185xab5a8ce5(View view) {
        if (this.denseGridImages.isEmpty()) {
            return;
        }
        showWebImagePicker(new ArrayList(this.denseGridImages));
    }

    /* renamed from: lambda$showDenseNativeGrid$241$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m186x1f99c544(DialogInterface dialogInterface) {
        this.denseGridWanted = false;
        this.denseGridDialog = null;
        this.denseGridView = null;
        this.denseGridAdapter = null;
        this.denseGridHeader = null;
        this.denseLoadMoreButton = null;
        this.denseGridLoading = false;
    }

    /* renamed from: lambda$showDensePreview$244$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m187lambda$showDensePreview$244$comvictorvictorcriaMainActivity(AlertDialog alertDialog, NetUtil.WebImage webImage, View view) {
        alertDialog.dismiss();
        askFolderAndDownload(Collections.singletonList(webImage), this.socialWebName);
    }

    /* renamed from: lambda$showDensePreview$245$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m188lambda$showDensePreview$245$comvictorvictorcriaMainActivity(AlertDialog alertDialog, NetUtil.WebImage webImage, View view) {
        alertDialog.dismiss();
        AlertDialog alertDialog2 = this.denseGridDialog;
        if (alertDialog2 != null) {
            alertDialog2.dismiss();
        }
        WebView activeSocialWebView = activeSocialWebView();
        if (activeSocialWebView != null) {
            activeSocialWebView.loadUrl(webImage.pageUrl);
        }
    }

    /* renamed from: lambda$showFolderDetail$35$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m189lambda$showFolderDetail$35$comvictorvictorcriaMainActivity(View view) {
        if (this.reorderImagesMode) {
            finishReorder();
            return;
        }
        this.currentTopic = null;
        exitSelection();
        this.tab = 1;
        render();
    }

    /* renamed from: lambda$showFolderDetail$36$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m190lambda$showFolderDetail$36$comvictorvictorcriaMainActivity(Store.Topic topic, View view) {
        folderOptions(topic);
    }

    /* renamed from: lambda$showFolderDetail$37$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ int m191lambda$showFolderDetail$37$comvictorvictorcriaMainActivity(Store.Topic topic, List list, int i, int i2) {
        int moveImage = this.store.moveImage(topic, i, i2);
        if (moveImage >= 0) {
            OrderUtil.move(list, i, i2);
        }
        return moveImage;
    }

    /* renamed from: lambda$showFolderDetail$38$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m192lambda$showFolderDetail$38$comvictorvictorcriaMainActivity(List list, ImageGridAdapter imageGridAdapter, AdapterView adapterView, View view, int i, long j) {
        if (this.reorderImagesMode) {
            return;
        }
        ImageRef imageRef = (ImageRef) list.get(i);
        if (!this.selectionMode) {
            openViewer(imageRef.topic, imageRef.item, view);
            return;
        }
        if (!this.selectedIds.remove(imageRef.item.id)) {
            this.selectedIds.add(imageRef.item.id);
        }
        imageGridAdapter.notifyDataSetChanged();
        updateSendButton();
    }

    /* renamed from: lambda$showFolderDetail$39$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m193lambda$showFolderDetail$39$comvictorvictorcriaMainActivity(ImageGridAdapter imageGridAdapter, List list, AdapterView adapterView, View view, int i, long j) {
        if (this.reorderImagesMode) {
            startReorderDrag(view, i, imageGridAdapter);
        } else if (!this.selectionMode) {
            ImageRef imageRef = (ImageRef) list.get(i);
            imageOptions(imageRef.topic, imageRef.item, true);
        }
        return true;
    }

    /* renamed from: lambda$showFolderDetail$40$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m194lambda$showFolderDetail$40$comvictorvictorcriaMainActivity(Store.Topic topic, View view) {
        Iterator<Store.ImageItem> it = topic.images.iterator();
        while (it.hasNext()) {
            this.selectedIds.add(it.next().id);
        }
        BaseAdapter baseAdapter = this.folderDetailAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateSendButton();
    }

    /* renamed from: lambda$showFolderDetail$41$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m195lambda$showFolderDetail$41$comvictorvictorcriaMainActivity(View view) {
        this.selectedIds.clear();
        BaseAdapter baseAdapter = this.folderDetailAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateSendButton();
    }

    /* renamed from: lambda$showFolderDetail$42$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m196lambda$showFolderDetail$42$comvictorvictorcriaMainActivity(View view) {
        exitSelection();
        render();
    }

    /* renamed from: lambda$showFolderDetail$43$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m197lambda$showFolderDetail$43$comvictorvictorcriaMainActivity(Store.Topic topic, View view) {
        chooseBoardForSelection(topic);
    }

    /* renamed from: lambda$showFolderDetail$44$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m198lambda$showFolderDetail$44$comvictorvictorcriaMainActivity(Store.Topic topic, View view) {
        pickImagesFor(topic);
    }

    /* renamed from: lambda$showFolderDetail$45$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m199lambda$showFolderDetail$45$comvictorvictorcriaMainActivity(Store.Topic topic, View view) {
        pickImagesFromFiles(topic);
    }

    /* renamed from: lambda$showFolderDetail$46$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m200lambda$showFolderDetail$46$comvictorvictorcriaMainActivity(View view) {
        this.selectionMode = true;
        this.selectedIds.clear();
        render();
    }

    /* renamed from: lambda$showFoldersTab$12$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m201lambda$showFoldersTab$12$comvictorvictorcriaMainActivity(String str) {
        this.currentTopic = this.store.addTopic(str);
        render();
    }

    /* renamed from: lambda$showFoldersTab$13$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m202lambda$showFoldersTab$13$comvictorvictorcriaMainActivity() {
        promptName("Nova pasta", "", new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m201lambda$showFoldersTab$12$comvictorvictorcriaMainActivity((String) obj);
            }
        });
    }

    /* renamed from: lambda$showFoldersTab$14$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m203lambda$showFoldersTab$14$comvictorvictorcriaMainActivity(String str) {
        refreshFilteredTopics();
    }

    /* renamed from: lambda$showFoldersTab$15$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m204lambda$showFoldersTab$15$comvictorvictorcriaMainActivity(Integer num) {
        this.sortMode = num.intValue();
        this.store.folderSortMode = num.intValue();
        this.store.save();
        render();
    }

    /* renamed from: lambda$showFoldersTab$16$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ int m205lambda$showFoldersTab$16$comvictorvictorcriaMainActivity(int i, int i2) {
        if (this.filteredTopics.size() != this.store.topics.size()) {
            return -1;
        }
        int moveTopic = this.store.moveTopic(i, i2);
        if (moveTopic >= 0) {
            OrderUtil.move(this.filteredTopics, i, i2);
        }
        return moveTopic;
    }

    /* renamed from: lambda$showFoldersTab$17$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m206lambda$showFoldersTab$17$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        if (this.reorderFoldersMode) {
            return;
        }
        this.currentTopic = this.filteredTopics.get(i);
        exitSelection();
        render();
    }

    /* renamed from: lambda$showFoldersTab$18$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m207lambda$showFoldersTab$18$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        if (this.reorderFoldersMode) {
            startReorderDrag(view, i, this.folderAdapter);
            return true;
        }
        folderOptions(this.filteredTopics.get(i));
        return true;
    }

    /* renamed from: lambda$showImagesTab$29$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m208lambda$showImagesTab$29$comvictorvictorcriaMainActivity(String str) {
        refreshFilteredImages();
    }

    /* renamed from: lambda$showImagesTab$30$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m209lambda$showImagesTab$30$comvictorvictorcriaMainActivity(Integer num) {
        this.onlyWithNotes = num.intValue() == 1;
        render();
    }

    /* renamed from: lambda$showImagesTab$31$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m210lambda$showImagesTab$31$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        ImageRef imageRef = this.filteredImages.get(i);
        openViewer(imageRef.topic, imageRef.item, view);
    }

    /* renamed from: lambda$showImagesTab$32$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m211lambda$showImagesTab$32$comvictorvictorcriaMainActivity(AdapterView adapterView, View view, int i, long j) {
        ImageRef imageRef = this.filteredImages.get(i);
        imageOptions(imageRef.topic, imageRef.item, false);
        return true;
    }

    /* renamed from: lambda$showImportProgress$297$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m212lambda$showImportProgress$297$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {
        this.importCancelled = true;
    }

    /* renamed from: lambda$showLessonsTab$192$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m213lambda$showLessonsTab$192$comvictorvictorcriaMainActivity(EditText editText, View view) {
        searchLessons(editText.getText().toString());
    }

    /* renamed from: lambda$showLessonsTab$193$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m214lambda$showLessonsTab$193$comvictorvictorcriaMainActivity(EditText editText, TextView textView, int i, KeyEvent keyEvent) {
        searchLessons(editText.getText().toString());
        return true;
    }

    /* renamed from: lambda$showLessonsTab$194$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m215lambda$showLessonsTab$194$comvictorvictorcriaMainActivity(View view) {
        this.prioritizePt = !this.prioritizePt;
        if (!this.lessonResults.isEmpty()) {
            List<NetUtil.Video> filterAndRank = NetUtil.filterAndRank(new ArrayList(this.lessonResults), this.lessonQuery, this.prioritizePt);
            this.lessonResults.clear();
            this.lessonResults.addAll(filterAndRank);
        }
        render();
    }

    /* renamed from: lambda$showLessonsTab$195$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m216lambda$showLessonsTab$195$comvictorvictorcriaMainActivity(View view) {
        this.showFavoriteLessons = !this.showFavoriteLessons;
        render();
    }

    /* renamed from: lambda$showLessonsTab$196$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m217lambda$showLessonsTab$196$comvictorvictorcriaMainActivity(String str, View view) {
        searchLessons(str);
    }

    /* renamed from: lambda$showLessonsTab$197$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m218lambda$showLessonsTab$197$comvictorvictorcriaMainActivity(View view) {
        openUrl(NetUtil.youtubeSearchFallbackUrl(this.lessonQuery));
    }

    /* renamed from: lambda$showPauseDoneCard$271$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m219lambda$showPauseDoneCard$271$comvictorvictorcriaMainActivity() {
        finishBreakPause(false);
    }

    /* renamed from: lambda$showPauseDoneCard$272$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m220lambda$showPauseDoneCard$272$comvictorvictorcriaMainActivity() {
        finishBreakPause(true);
    }

    /* renamed from: lambda$showPauseDoneCard$273$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m221lambda$showPauseDoneCard$273$comvictorvictorcriaMainActivity() {
        disableBreakReminders(true);
    }

    /* renamed from: lambda$showProfileTab$125$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m222lambda$showProfileTab$125$comvictorvictorcriaMainActivity(View view) {
        pickProfilePhoto();
    }

    /* renamed from: lambda$showProfileTab$126$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m223lambda$showProfileTab$126$comvictorvictorcriaMainActivity(View view) {
        pickProfilePhoto();
    }

    /* renamed from: lambda$showProfileTab$127$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m224lambda$showProfileTab$127$comvictorvictorcriaMainActivity(View view) {
        this.store.profilePhotoFile().delete();
        render();
        toast("Foto removida.");
    }

    /* renamed from: lambda$showProfileTab$128$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m225lambda$showProfileTab$128$comvictorvictorcriaMainActivity(View view) {
        editStudyItem(null);
    }

    /* renamed from: lambda$showProfileTab$130$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m226lambda$showProfileTab$130$comvictorvictorcriaMainActivity(View view) {
        Collections.sort(this.store.studyItems, new Comparator() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda300
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Integer.compare(((Store.StudyItem) obj).priority, ((Store.StudyItem) obj2).priority);
                return compare;
            }
        });
        this.store.save();
        render();
    }

    /* renamed from: lambda$showProfileTab$131$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m227lambda$showProfileTab$131$comvictorvictorcriaMainActivity(EditText editText, View view) {
        startPinterestImport(editText.getText().toString());
    }

    /* renamed from: lambda$showProfileTab$132$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m228lambda$showProfileTab$132$comvictorvictorcriaMainActivity(View view) {
        startFolderImagesImport();
    }

    /* renamed from: lambda$showProfileTab$133$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m229lambda$showProfileTab$133$comvictorvictorcriaMainActivity(View view) {
        this.tab = TAB_HELP;
        this.currentTopic = null;
        render();
    }

    /* renamed from: lambda$showSocialBrowser$224$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m230lambda$showSocialBrowser$224$comvictorvictorcriaMainActivity(View view) {
        closeSocialBrowser();
    }

    /* renamed from: lambda$showSocialBrowser$225$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m231lambda$showSocialBrowser$225$comvictorvictorcriaMainActivity(View view) {
        WebView webView = this.socialWebView;
        if (webView != null) {
            cancelScrollCollect(false);
            webView.reload();
        }
    }

    /* renamed from: lambda$showSocialBrowser$226$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m232lambda$showSocialBrowser$226$comvictorvictorcriaMainActivity(View view) {
        WebView webView = this.socialWebView;
        String url = webView == null ? this.socialWebHomeUrl : webView.getUrl();
        if (url == null) {
            url = this.socialWebHomeUrl;
        }
        openUrl(url);
    }

    /* renamed from: lambda$showSocialBrowser$227$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m233lambda$showSocialBrowser$227$comvictorvictorcriaMainActivity(View view) {
        toggleDenseGrid();
    }

    /* renamed from: lambda$showSocialBrowser$228$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m234lambda$showSocialBrowser$228$comvictorvictorcriaMainActivity(View view) {
        openDenseNativeGrid();
        return true;
    }

    /* renamed from: lambda$showSocialBrowser$229$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m235lambda$showSocialBrowser$229$comvictorvictorcriaMainActivity(View view) {
        collectImagesFromPage();
    }

    /* renamed from: lambda$showSocialBrowser$230$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m236lambda$showSocialBrowser$230$comvictorvictorcriaMainActivity() {
        this.socialWebView.requestFocus();
    }

    /* renamed from: lambda$showSocialPopup$221$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m237lambda$showSocialPopup$221$comvictorvictorcriaMainActivity(View view) {
        closeSocialPopup(shouldReloadAfterPopup());
    }

    /* renamed from: lambda$showTrashScreen$146$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m238lambda$showTrashScreen$146$comvictorvictorcriaMainActivity(View view) {
        this.trashOpen = false;
        this.tab = TAB_PROFILE;
        render();
    }

    /* renamed from: lambda$showTrashScreen$147$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m239lambda$showTrashScreen$147$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {
        int emptyTrash = this.store.emptyTrash();
        render();
        StringBuilder sb = new StringBuilder("Lixeira esvaziada (");
        sb.append(emptyTrash);
        sb.append(emptyTrash == 1 ? " item)." : " itens).");
        toast(sb.toString());
    }

    /* renamed from: lambda$showTrashScreen$148$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m240lambda$showTrashScreen$148$comvictorvictorcriaMainActivity(int i, View view) {
        themedDialog().setTitle("Esvaziar a lixeira?").setMessage("Todos os " + i + " itens serão apagados definitivamente, sem volta.").setPositiveButton("Esvaziar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda54
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.m239lambda$showTrashScreen$147$comvictorvictorcriaMainActivity(dialogInterface, i2);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$showViewer$75$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m241lambda$showViewer$75$comvictorvictorcriaMainActivity(View view) {
        chooseBoardForImage(this.viewerImage);
    }

    /* renamed from: lambda$showViewer$76$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m242lambda$showViewer$76$comvictorvictorcriaMainActivity(View view) {
        openNotes(this.viewerImage, new MainActivity$$ExternalSyntheticLambda56(this));
    }

    /* renamed from: lambda$showViewer$77$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m243lambda$showViewer$77$comvictorvictorcriaMainActivity(View view) {
        closeViewerAnimated();
    }

    /** Remove só a camada do visualizador; a grade embaixo continua
     *  viva e intacta, sem recarregar. */
    private void dismissViewerOverlay() {
        this.viewerOpen = false;
        this.suppressNextTransition = true;
        if (this.viewerOverlay != null
                && this.viewerOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) this.viewerOverlay.getParent())
                    .removeView(this.viewerOverlay);
        }
        this.viewerOverlay = null;
        this.viewerBackdropView = null;
        this.viewerVeilView = null;
    }

    /** Fecha encolhendo de volta para a miniatura de origem. */
    private void closeViewerAnimated() {
        final ZoomImageView zv = this.viewerZoom;
        final android.graphics.Rect from = this.viewerFromRect;
        if (zv == null || from == null || zv.getWidth() <= 0
                || zv.getTranslationX() != 0f) {
            dismissViewerOverlay();
            return;
        }
        int w = zv.getWidth();
        int h = zv.getHeight();
        // encolhe a miniatura leve, não o bitmap em alta resolução:
        // escalar o grande a cada quadro era a travada do fechamento
        if (this.viewerFromBitmap != null
                && !this.viewerFromBitmap.isRecycled()) {
            zv.setImageBitmap(this.viewerFromBitmap);
            zv.resetZoom();
        }
        zv.setPivotX(w / 2f);
        zv.setPivotY(h / 2f);
        // sem alpha na imagem (transparência em bitmap grande é o que
        // mais pesa) e fundo desfocado saindo junto: a travada era a
        // combinação de fade + reconstrução da grade no mesmo quadro
        zv.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (this.viewerTopBar != null) this.viewerTopBar.setVisibility(8);
        if (this.viewerHint != null) this.viewerHint.setVisibility(8);
        // fundo NÃO esmaece: esmaecer revelava o preto atrás e a tela
        // piscava; a camada sai de uma vez com a imagem já assentada
        // exatamente sobre a miniatura
        float[] sc = viewerThumbScale(zv, from);
        zv.animate()
                .scaleX(sc[0])
                .scaleY(sc[1])
                .translationX(from.centerX() - w / 2f)
                .translationY(from.centerY() - h / 2f)
                .setDuration(220L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f))
                .withEndAction(() -> dismissViewerOverlay())
                .start();
    }

    /* renamed from: lambda$showViewer$78$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m244lambda$showViewer$78$comvictorvictorcriaMainActivity(ProgressBar progressBar, Bitmap bitmap, ZoomImageView zoomImageView, Store.ImageItem decodeItem) {
        // deslize rápido troca a imagem: decode atrasado não sobrescreve
        if (!this.viewerOpen || decodeItem != this.viewerImage
                || zoomImageView != this.viewerZoom) return;
        progressBar.setVisibility(8);
        if (bitmap == null) {
            toast("Não consegui abrir esta imagem.");
            this.viewerOpen = false;
            render();
            return;
        }
        zoomImageView.replaceBitmapPreservingFit(bitmap);
        if (this.viewerEnterDirection != 0) {
            // sem prévia pronta: entra deslizando do lado certo
            zoomImageView.animateEnterFrom(this.viewerEnterDirection);
            this.viewerEnterDirection = 0;
        }
        float f = this.pendingViewerZoom;
        if (f > 1.01f) {
            zoomImageView.m279lambda$restoreZoomFactor$0$comvictorvictorcriaZoomImageView(f);
            this.pendingViewerZoom = 1.0f;
        }
        this.currentViewerZoom = zoomImageView.zoomFactor();
    }

    /* renamed from: lambda$showViewer$79$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m245lambda$showViewer$79$comvictorvictorcriaMainActivity(final ProgressBar progressBar, final ZoomImageView zoomImageView, final Store.ImageItem decodeItem) {
        Bitmap decodeSampled = ImageUtil.decodeSampled(this.store.imageFile(decodeItem), VIEWER_MAX_SIZE);
        runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda163
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m244lambda$showViewer$78$comvictorvictorcriaMainActivity(progressBar, decodeSampled, zoomImageView, decodeItem);
            }
        });
    }

    /* renamed from: lambda$showWebImagePicker$253$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m246lambda$showWebImagePicker$253$comvictorvictorcriaMainActivity(Set set, List list, AlertDialog alertDialog, View view) {
        if (set.isEmpty()) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < list.size(); i++) {
            if (set.contains(Integer.valueOf(i))) {
                arrayList.add((NetUtil.WebImage) list.get(i));
            }
        }
        alertDialog.dismiss();
        askFolderAndDownload(arrayList, this.socialWebName);
    }

    /* renamed from: lambda$snapMiniPlayerToEdge$290$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m247x783a4475(int i) {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.miniPlayerView.getLayoutParams();
        layoutParams.leftMargin = i;
        this.miniPlayerView.setLayoutParams(layoutParams);
        this.miniPlayerView.setTranslationX(0.0f);
        persistMiniPlayerPosition();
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

    /* renamed from: lambda$startFolderImagesImport$310$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m253xaab118b3(Store.Topic topic) {
        this.importFolderTarget = topic;
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");
        intent.addFlags(65);
        try {
            startActivityForResult(intent, REQ_PICK_IMPORT_FOLDER);
        } catch (Exception unused) {
            toast("Nenhum seletor de pastas encontrado no celular.");
        }
    }

    /* renamed from: lambda$startPinterestImport$302$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m254x497054c6(ImportProgress importProgress) {
        importProgress.dialog.dismiss();
        themedDialog().setTitle("Não consegui abrir esse link").setMessage("O Pinterest pode ter bloqueado a leitura ou o link não é de uma pasta pública. Confira se a pasta é pública e tente de novo — ou use \"Importar imagens de uma pasta do celular\", que é 100% offline.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$startPinterestImport$304$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m256x31eec584(String str, final NetUtil.PinterestPage pinterestPage, DialogInterface dialogInterface, int i) {
        chooseDestinationFolder(str, new Consumer() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda121
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.m255xbdaf8d25((Store.Topic) obj, pinterestPage);
            }
        });
    }

    /* renamed from: lambda$startPinterestImport$305$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m257xa62dfde3(ImportProgress importProgress, final NetUtil.PinterestPage pinterestPage) {
        importProgress.dialog.dismiss();
        if (pinterestPage.images.isEmpty()) {
            themedDialog().setTitle("Nenhuma imagem encontrada").setMessage("Não achei imagens públicas nesse link. Pastas privadas/secretas não entram sem login (o app nunca pede sua senha). Se a pasta é pública, tente colar o link direto dela (board), não só o do perfil.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        final String boardNameFromUrl = pinterestPage.title.isEmpty() ? NetUtil.boardNameFromUrl(pinterestPage.finalUrl) : pinterestPage.title;
        String str = pinterestPage.profileUrl ? "\n\n⚠ Esse é link de perfil: vêm as imagens visíveis nele. Para uma pasta inteira, cole o link da pasta (board)." : "";
        themedDialog().setTitle("Baixar " + pinterestPage.images.size() + " imagens?").setMessage("As imagens serão BAIXADAS para dentro do app, na maior resolução que o link público permitir, e viram imagens normais da pasta escolhida — offline e usáveis na Prancheta.".concat(str)).setPositiveButton("Escolher pasta e baixar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda34
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m256x31eec584(boardNameFromUrl, pinterestPage, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: lambda$startPinterestImport$306$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m258x1a6d3642(String str, final ImportProgress importProgress) {
        try {
            final NetUtil.PinterestPage fetchPinterest = NetUtil.fetchPinterest(str);
            if (!importProgress.cancelled) {
                runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda16
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.m257xa62dfde3(importProgress, fetchPinterest);
                    }
                });
                return;
            }
            AlertDialog alertDialog = importProgress.dialog;
            Objects.requireNonNull(alertDialog);
            runOnUiThread(new MainActivity$$ExternalSyntheticLambda15(alertDialog));
        } catch (Exception unused) {
            runOnUiThread(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m254x497054c6(importProgress);
                }
            });
        }
    }

    /* renamed from: lambda$studyItemRow$152$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m259lambda$studyItemRow$152$comvictorvictorcriaMainActivity(int i, View view) {
        moveStudyItem(i, -1);
    }

    /* renamed from: lambda$studyItemRow$153$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m260lambda$studyItemRow$153$comvictorvictorcriaMainActivity(int i, View view) {
        moveStudyItem(i, 1);
    }

    /* renamed from: lambda$studyItemRow$154$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m261lambda$studyItemRow$154$comvictorvictorcriaMainActivity(Store.StudyItem studyItem, View view) {
        editStudyItem(studyItem);
    }

    /* renamed from: lambda$tabsHeader$2$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m262lambda$tabsHeader$2$comvictorvictorcriaMainActivity(View view) {
        this.tab = TAB_PROFILE;
        this.trashOpen = false;
        this.currentTopic = null;
        exitSelection();
        this.reorderFoldersMode = false;
        this.reorderImagesMode = false;
        this.query = "";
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
        this.query = "";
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
    /* synthetic */ void m265lambda$trashRowView$149$comvictorvictorcriaMainActivity(TrashRow trashRow, View view) {
        trashRow.restore.run();
        render();
        toast(trashRow.restoreToast);
    }

    /* renamed from: lambda$trashRowView$150$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m266lambda$trashRowView$150$comvictorvictorcriaMainActivity(TrashRow trashRow, DialogInterface dialogInterface, int i) {
        trashRow.deletePermanently.run();
        render();
        toast("Excluído definitivamente.");
    }

    /* renamed from: lambda$trashRowView$151$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m267lambda$trashRowView$151$comvictorvictorcriaMainActivity(final TrashRow trashRow, View view) {
        themedDialog().setTitle("Excluir definitivamente?").setMessage("\"" + trashRow.title + "\" será apagado de vez, sem volta.").setPositiveButton("Excluir de vez", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda236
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
        this.thumbCache.remove(trashImage.item.id);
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
        this.thumbCache.remove("book:" + trashBook.book.id);
        this.store.deleteTrashBookPermanently(trashBook);
    }

    /* renamed from: lambda$updateColorUi$188$com-victor-victorcria-MainActivity, reason: not valid java name */
    /* synthetic */ void m276lambda$updateColorUi$188$comvictorvictorcriaMainActivity(int i, View view) {
        copyToClipboard("Cor", hexOf(i));
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        Store.Topic topic;
        Uri[] uriArr;
        super.onActivityResult(i, i2, intent);
        if (i == REQ_WEB_FILE_CHOOSER) {
            if (this.webFileCallback != null) {
                if (i2 == -1 && intent != null) {
                    List<Uri> urisFrom = urisFrom(intent);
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
            showPhotoTheme();
            return;
        }
        if (i2 != -1 || intent == null) {
            return;
        }
        if (i == REQ_PHOTO_MATERIAL && intent.getData() != null) {
            createKitFromPhoto(intent.getData());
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
                try (java.io.OutputStream out = getContentResolver().openOutputStream(intent.getData())) {
                    this.store.flushSave(); BackupUtil.exportBackup(this, out, scope, leve);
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
                try (java.io.OutputStream out = getContentResolver().openOutputStream(intent.getData())) {
                    this.store.flushSave(); BackupUtil.exportBackup(this, out, true);
                    runOnUiThread(() -> toast("Backup leve exportado! Só caminhos e URLs: na restauração o app reimporta e baixa as mídias de novo."));
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Não consegui exportar o backup leve."));
                }
            }).start();
            return;
        }
        if (i == REQ_IMPORT_BACKUP && intent.getData() != null) {
            restoreBackupFrom(intent.getData());
            return;
        }
        if (i == REQ_PICK_COLOR_IMAGE) {
            if (intent.getData() != null) {
                extractColors(intent.getData());
                return;
            }
            return;
        }
        if (i == REQ_PICK_COVER) {
            if (intent.getData() != null) {
                final Uri coverUri = intent.getData();
                this.ioPool.execute(() -> {
                    try (java.io.InputStream in = getContentResolver().openInputStream(coverUri);
                         java.io.OutputStream out = new java.io.FileOutputStream(this.store.profileCoverFile())) {
                        byte[] buf = new byte[65536]; int r;
                        while (in != null && (r = in.read(buf)) > 0) out.write(buf, 0, r);
                    } catch (Exception ignored) { }
                    runOnUiThread(() -> { toast("Capa atualizada 🖼️"); renderPreservingScroll(); });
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
                        if (ok) showPhotoTheme();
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
            List<Uri> urisFrom2 = urisFrom(intent);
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
            List<Uri> urisFrom3 = urisFrom(intent);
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
        if (this.viewerOpen && this.viewerImage != null) {
            ZoomImageView zoomImageView2 = this.viewerZoom;
            this.pendingViewerZoom = zoomImageView2 != null ? zoomImageView2.zoomFactor() : this.currentViewerZoom;
        }
        if (this.readerOpen && (zoomImageView = this.readerZoom) != null) {
            this.pendingReaderZoom = zoomImageView.zoomFactor();
            closeReaderSession();
            this.readerBuilt = false;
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
            scrollView2.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda68
                @Override // java.lang.Runnable
                public final void run() {
                    scrollView2.scrollTo(0, i);
                }
            });
        }
        positionMiniPlayer();
    }

    private void restoreBackupFrom(android.net.Uri uri) {
        this.restoringBackup = true;
        final AlertDialog restoring = themedDialog().setTitle("Restaurando backup 💾")
                .setMessage("Restaurando seus dados e reimportando as mídias… não feche o app.")
                .setCancelable(false).show();
        new Thread(() -> {
            try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                int n = BackupUtil.importBackup(this, in);
                Store restored = new Store(this);
                java.util.List<Store.ImageItem> allItems = new java.util.ArrayList<>();
                for (Store.Topic topic : restored.topics) allItems.addAll(topic.images);
                for (Store.TrashTopic tt : restored.trashTopics) {
                    if (tt.topic != null) allItems.addAll(tt.topic.images);
                }
                for (Store.TrashImage ti : restored.trashImages) {
                    if (ti.item != null) allItems.add(ti.item);
                }
                for (Store.ImageItem item : allItems) {
                    {
                        java.io.File dest = restored.imageFile(item);
                        if (dest.exists() || item.sourceOrigin == null || item.sourceOrigin.isEmpty()) continue;
                        if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
                        try {
                            if (item.sourceOrigin.startsWith("local:")) {
                                try (java.io.InputStream src = getContentResolver().openInputStream(
                                        android.net.Uri.parse(item.sourceOrigin.substring(6)));
                                     java.io.OutputStream dst = new java.io.FileOutputStream(dest)) {
                                    byte[] buf = new byte[65536]; int r;
                                    while ((r = src.read(buf)) > 0) dst.write(buf, 0, r);
                                }
                            } else if (item.sourceOrigin.startsWith("web:")) {
                                NetUtil.downloadToFile(item.sourceOrigin.substring(4), dest, null);
                            }
                        } catch (Exception ignored) { }
                    }
                }
                runOnUiThread(() -> {
                    toast("Backup restaurado: " + n + " arquivos. Reiniciando o app…");
                    android.content.Intent restart = new android.content.Intent(this, MainActivity.class);
                    restart.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(restart);
                    finish();
                });
            } catch (Exception e) {
                this.restoringBackup = false;
                runOnUiThread(() -> {
                    restoring.dismiss();
                    toast("Não consegui restaurar esse backup.");
                });
            }
        }).start();
    }

    private void checkAutoBackup() {
        // Checagem ao abrir: há backup salvo do usuário (pasta do celular
        // ou pasta externa do app)? Se o app está vazio (reinstalação ou
        // atualização), pergunta se quer reinstalar os dados do backup.
        boolean empty = this.store.topics.isEmpty() && this.store.boards.isEmpty()
                && this.store.palettes.isEmpty() && this.store.books.isEmpty()
                && this.store.socialLinks.isEmpty() && this.store.trashImages.isEmpty()
                && this.store.trashTopics.isEmpty() && this.store.trashBoards.isEmpty();
        if (!empty) return;
        android.net.Uri phone = BackupUtil.findPhoneBackup(this);
        java.io.File auto = BackupUtil.findAutoBackup(this);
        android.net.Uri found = phone != null ? phone
                : (auto != null ? android.net.Uri.fromFile(auto) : null);
        if (found == null) return;
        themedDialog()
            .setTitle("Backup encontrado 💾")
            .setMessage("Fiz uma checagem e encontrei um backup salvo dos seus dados do VICTOR CRIA (perfil, configurações, pastas, pranchetas e mídias).\n\nQuer reinstalar esses dados agora? As mídias serão reimportadas dos caminhos salvos e baixadas de novo das URLs, automaticamente.")
            .setPositiveButton("Reinstalar meus dados", (d, w) -> restoreBackupFrom(found))
            .setNegativeButton("Agora não", null)
            .show();
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        // tela sempre ativa enquanto o app estiver aberto (só apaga se o usuário bloquear)
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applySavedTheme();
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
        frameLayout.setBackground(screenBg());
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
        buildMiniPlayer();
        buildMascotCard();
        setContentView(this.root);
        // app preenche 100% da tela, inclusive a área da câmera (cutout)
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        applySystemBars();
        this.root.setPadding(0, 0, 0, 0);
        this.root.setBackground(screenBg());
        showSplashScreen();
        render();
        if (this.store.lastPurgedTrashCount > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(this.store.lastPurgedTrashCount);
            sb.append(this.store.lastPurgedTrashCount == 1 ? " item da lixeira completou 30 dias e foi apagado de vez." : " itens da lixeira completaram 30 dias e foram apagados de vez.");
            toast(sb.toString());
        }
        publishSharingShortcut();
        checkAutoBackup();
        UpdateUtil.checkForUpdate(this, false);
        UpdateUtil.checkMuseUpdate(this, false);
        if (!handleDriveRedirect(getIntent())) handleShareIntent(getIntent());
        handleBreakIntent(getIntent());
    }

    /** Tela de início: surge esmaecida e uniforme por ~2 s (ou até
     *  tocar em Iniciar), com foto de perfil quadrada arredondada,
     *  VICTOR CRIA, nome do usuário, versão no topo e data/hora
     *  discretas embaixo, estilo barra do sistema. */
    private void showSplashScreen() {
        try {
            FrameLayout splash = new FrameLayout(this);
            // já nasce pronta e opaca no primeiro quadro (sem a tela
            // do app piscar antes); o fundo desfocado entra logo
            // depois do layout, atrás do conteúdo já visível
            splash.setBackgroundColor(Ui.BG);
            splash.setClickable(true);
            splash.setFocusable(true);

            String versao = "";
            try {
                versao = "v" + getPackageManager()
                        .getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception ignored) { }
            TextView versionText = text(versao, 12.0f, Ui.TEXT_DIM, false);
            versionText.setGravity(17);
            FrameLayout.LayoutParams versionLp =
                    new FrameLayout.LayoutParams(-1, -2);
            versionLp.gravity = android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL;
            versionLp.topMargin = dp(28);
            splash.addView(versionText, versionLp);

            LinearLayout center = new LinearLayout(this);
            center.setOrientation(1);
            center.setGravity(17);
            FrameLayout photo = new FrameLayout(this);
            photo.setBackground(roundedBg(Ui.SURFACE_ALT, 28));
            photo.setClipToOutline(true);
            photo.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(),
                            view.getHeight(), dp(28));
                }
            });
            String nome = this.store.profileName == null ? ""
                    : this.store.profileName.trim();
            TextView initial = text(nome.isEmpty() ? "?"
                    : nome.substring(0, 1).toUpperCase(Locale.ROOT),
                    64.0f, Ui.TEXT, true);
            initial.setGravity(17);
            photo.addView(initial, new FrameLayout.LayoutParams(-1, -1));
            ImageView photoImg = new ImageView(this);
            photoImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.addView(photoImg, new FrameLayout.LayoutParams(-1, -1));
            // foto atual do perfil, lida na hora: trocou no perfil,
            // a tela de início acompanha na próxima abertura
            if (this.store.hasProfilePhoto()) {
                android.graphics.Bitmap bmp = ImageUtil.decodeSampled(
                        this.store.profilePhotoFile(), 384);
                if (bmp != null) {
                    photoImg.setImageBitmap(bmp);
                    initial.setVisibility(8);
                }
            }
            LinearLayout.LayoutParams photoLp =
                    new LinearLayout.LayoutParams(dp(168), dp(168));
            photoLp.gravity = 17;
            center.addView(photo, photoLp);

            TextView appName = text("VICTOR CRIA", 15.0f, Ui.TEXT_DIM, true);
            appName.setGravity(17);
            appName.setLetterSpacing(0.18f);
            appName.setPadding(0, dp(20), 0, 0);
            center.addView(appName);

            TextView userName = text(nome.isEmpty() ? "Seu nome" : nome,
                    24.0f, Ui.TEXT, true);
            userName.setGravity(17);
            userName.setPadding(0, dp(6), 0, 0);
            center.addView(userName);

            FrameLayout.LayoutParams centerLp =
                    new FrameLayout.LayoutParams(-1, -2);
            centerLp.gravity = 17;
            splash.addView(center, centerLp);

            LinearLayout bottom = new LinearLayout(this);
            bottom.setOrientation(1);
            bottom.setGravity(17);
            Button startBtn = bigButton("Iniciar", true);
            LinearLayout.LayoutParams btnLp =
                    new LinearLayout.LayoutParams(dp(200), dp(56));
            btnLp.gravity = 17;
            bottom.addView(startBtn, btnLp);
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "EEEE, d 'de' MMMM \u2022 HH:mm", new Locale("pt", "BR"));
            TextView dateText = text(fmt.format(new java.util.Date()),
                    12.0f, Ui.TEXT_DIM, false);
            dateText.setGravity(17);
            dateText.setPadding(0, dp(14), 0, 0);
            bottom.addView(dateText);
            FrameLayout.LayoutParams bottomLp =
                    new FrameLayout.LayoutParams(-1, -2);
            bottomLp.gravity = android.view.Gravity.BOTTOM
                    | android.view.Gravity.CENTER_HORIZONTAL;
            bottomLp.bottomMargin = dp(36);
            splash.addView(bottom, bottomLp);

            this.root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
            splash.post(() -> {
                android.graphics.Bitmap backdrop = captureBlurredBackdrop();
                if (backdrop == null) return;
                boxBlur(backdrop, 5);
                ImageView backdropView = new ImageView(this);
                backdropView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                backdropView.setImageBitmap(backdrop);
                backdropView.setAlpha(0f);
                splash.addView(backdropView, 0,
                        new FrameLayout.LayoutParams(-1, -1));
                View veil = new View(this);
                veil.setBackgroundColor(0x59000000);
                veil.setAlpha(0f);
                splash.addView(veil, 1, new FrameLayout.LayoutParams(-1, -1));
                backdropView.animate().alpha(1f).setDuration(350L).start();
                veil.animate().alpha(1f).setDuration(350L).start();
            });

            final boolean[] dismissed = {false};
            Runnable dismiss = () -> {
                if (dismissed[0]) return;
                dismissed[0] = true;
                splash.animate().alpha(0f).setDuration(400L)
                        .withEndAction(() -> {
                            if (splash.getParent() instanceof ViewGroup) {
                                ((ViewGroup) splash.getParent()).removeView(splash);
                            }
                        }).start();
            };
            // o app só inicia ao tocar em Iniciar
            startBtn.setOnClickListener(v -> dismiss.run());
        } catch (Exception ignored) { }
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
        try { if (this.jointPopup != null) this.jointPopup.dismiss(); } catch (Exception ignored) { }
        stopMascotIdleAnimation();
        this.mainHandler.removeCallbacks(this.studyTicker);
        stopMediaMonitoring();
        rememberSocialPage();
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        if (this.socialPopupOverlay != null) {
            closeSocialPopup(false);
        }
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
        super.onDestroy();
        this.ioPool.shutdownNow();
        this.thumbPool.shutdownNow();
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!handleDriveRedirect(intent)) handleShareIntent(intent);
        handleBreakIntent(intent);
    }

    @Override // android.app.Activity
    protected void onPause() {
        Store.Book book;
        if (this.store != null) this.store.flushSave();
        stopMascotIdleAnimation();
        this.lastStudySaveElapsed = 0;
        accumulateStudyTime();
        if (this.studyUnsaved) {
            this.studyUnsaved = false;
            saveStoreAsyncCoalesced();
        }
        // app em segundo plano: página do site não roda JS/mídia
        if (this.socialWebView != null) {
            try { this.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        if (this.socialPopupWebView != null) {
            try { this.socialPopupWebView.onPause(); } catch (Exception ignored) { }
        }
        this.appForeground = false;
        this.mainHandler.removeCallbacks(this.studyTicker);
        scheduleBreakAlarms();
        stopMediaMonitoring();
        super.onPause();
        rememberSocialPage();
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        if (!this.readerOpen || (book = this.readerBook) == null) {
            return;
        }
        book.lastPage = this.readerPage;
        this.store.save();
    }

    @Override // android.app.Activity
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // pressão de memória: devolve caches em vez de esperar o sistema matar
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            this.thumbCache.trimToSize(this.thumbCache.size() / 2);
            if (this.boardView != null) this.boardView.trimCache();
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
            synchronized (this.readerPageCache) { this.readerPageCache.clear(); }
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
        if (this.socialPopupWebView != null) {
            try { this.socialPopupWebView.onResume(); } catch (Exception ignored) { }
        }
        this.appForeground = true;
        BreakReminderReceiver.cancel(this);
        this.lastStudyTickElapsed = SystemClock.elapsedRealtime();
        this.mainHandler.removeCallbacks(this.studyTicker);
        this.mainHandler.postDelayed(this.studyTicker, 15000L);
        if (this.mascotShowing && (imageView = this.mascotCardImage) != null && this.mascotIdleAnimator == null) {
            startMascotIdle(imageView);
        }
        checkBreakDue();
        startMediaMonitoring();
        boolean hasNotificationListenerAccess = hasNotificationListenerAccess();
        if (this.miniPlayerAccessKnown && hasNotificationListenerAccess != this.miniPlayerHasAccess && this.tab == TAB_PROFILE && this.currentTopic == null && !this.trashOpen && !this.socialWebOpen && !this.readerOpen && !this.viewerOpen) {
            render();
        }
        this.miniPlayerHasAccess = hasNotificationListenerAccess;
        this.miniPlayerAccessKnown = true;
        refreshMiniPlayer();
    }
}
