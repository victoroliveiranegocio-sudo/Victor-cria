package com.victor.victorcria;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Message;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.victor.victorcria.MainActivity;
import com.victor.victorcria.NetUtil;
import com.victor.victorcria.Store;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Núcleo do navegador de sites salvos: tela do navegador, janela
 *  (popup) aberta pelo site, criação/configuração das WebViews e
 *  clientes, navegação, coleta de imagens e grade densa nativa.
 *  Extraído da MainActivity sem mudar comportamento; estado continua
 *  na Activity (host): abas próprias por site sem contaminação,
 *  rolagem restaurada ao fechar janela, adblock e pausa de todas
 *  as abas em segundo plano. */
final class SocialBrowser {
    private SocialBrowser() { }

    /** Uma janela aberta pelo site (window.open). Login de verdade
     *  abre janela dentro da janela (OAuth -> provedor -> confirmação):
     *  cada uma é um quadro da pilha e fechar a de cima volta para a
     *  de baixo viva, sem destruir a página que chamou. Os campos
     *  socialPopup* do host espelham sempre o topo da pilha. */
    static final class PopupFrame {
        View overlay;
        WebView webView;
        TextView title;
        String url = "";
        boolean fromGesture = true;
    }

    private static final java.util.ArrayDeque<PopupFrame> POPUP_STACK =
            new java.util.ArrayDeque<>();

    // estado por WebView (fraco: some junto com a aba/janela)
    private static final java.util.WeakHashMap<WebView, String>
            LOADING_URL = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<WebView, String>
            PASSWORD_PAGE_URL = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<WebView, int[]>
            SCROLL_COLLECT_START = new java.util.WeakHashMap<>();
    // gesto de rolagem do usuário (toque arrastando): só ele pode
    // gravar o topo por cima de uma posição funda salva
    private static final java.util.WeakHashMap<WebView, Long>
            USER_SCROLL_UNTIL = new java.util.WeakHashMap<>();
    // restauração em curso: rolagem clampada/intermediária não grava
    private static final java.util.WeakHashMap<WebView, Long>
            SUPPRESS_SAVE_UNTIL = new java.util.WeakHashMap<>();
    // índice/tamanho do histórico por WebView: distingue voltar/
    // avançar do SPA (restaura) de navegação nova (não restaura)
    private static final java.util.WeakHashMap<WebView, int[]>
            HISTORY_STATE = new java.util.WeakHashMap<>();
    // congelamento ativo (janela/grade/picker/download): vale até
    // o usuário tocar na página, sair do site ou expirar — fechar
    // um diálogo da cadeia de download NÃO solta a página
    private static int activeGuardGen = -1;
    private static java.lang.ref.WeakReference<WebView> activeGuardView;
    // origem exata de onde a leitura/grade partiu: o picker e o
    // retorno da grade usam ela, não a posição já derivada/clampada
    private static java.lang.ref.WeakReference<WebView> collectOriginView;
    private static String collectOriginUrl;
    private static int collectOriginX;
    private static int collectOriginY;
    private static java.lang.ref.WeakReference<WebView> denseOriginView;
    private static String denseOriginUrl;
    private static int denseOriginX;
    private static int denseOriginY;

    static void markUserScroll(WebView webView) {
        if (webView != null) {
            USER_SCROLL_UNTIL.put(webView,
                    android.os.SystemClock.uptimeMillis() + 1800L);
        }
    }

    private static boolean userDrivenScroll(WebView webView) {
        Long until = USER_SCROLL_UNTIL.get(webView);
        return until != null
                && android.os.SystemClock.uptimeMillis() < until;
    }

    private static void suppressScrollSave(WebView webView, long ms) {
        if (webView != null) {
            SUPPRESS_SAVE_UNTIL.put(webView,
                    android.os.SystemClock.uptimeMillis() + ms);
        }
    }

    private static boolean scrollSaveSuppressed(WebView webView) {
        Long until = SUPPRESS_SAVE_UNTIL.get(webView);
        return until != null
                && android.os.SystemClock.uptimeMillis() < until;
    }

    private static void forgetWebViewState(WebView webView) {
        if (webView == null) return;
        LOADING_URL.remove(webView);
        PASSWORD_PAGE_URL.remove(webView);
        SCROLL_COLLECT_START.remove(webView);
        USER_SCROLL_UNTIL.remove(webView);
        SUPPRESS_SAVE_UNTIL.remove(webView);
        HISTORY_STATE.remove(webView);
    }

    static void clearCollectOrigin() {
        collectOriginView = null;
        collectOriginUrl = null;
        collectOriginX = 0;
        collectOriginY = 0;
    }

    private static void clearDenseOrigin() {
        denseOriginView = null;
        denseOriginUrl = null;
        denseOriginX = 0;
        denseOriginY = 0;
    }

    private static boolean originMatches(
            java.lang.ref.WeakReference<WebView> ref, WebView webView) {
        return ref != null && webView != null && ref.get() == webView;
    }

    /** Congela a página onde o usuário parou durante toda a cadeia
     *  por cima dela (grade de seleção, escolher pasta, progresso,
     *  diálogo final). Origem da leitura/grade manda sobre a
     *  posição atual derivada; sem origem, captura atual/salva. */
    static void holdPagePosition(MainActivity host) {
        if (!host.socialWebOpen) return;
        WebView webView = activeSocialWebView(host);
        if (webView == null) return;
        String url = webView.getUrl();
        int keepX = webView.getScrollX();
        int keepY;
        if (originMatches(denseOriginView, webView)) {
            keepX = denseOriginX;
            keepY = denseOriginY;
        } else if (originMatches(collectOriginView, webView)) {
            keepX = collectOriginX;
            keepY = collectOriginY;
        } else {
            keepY = SocialScrollGuard.captureKeepY(
                    webView.getScrollY(),
                    host.savedSocialScroll(host.activeSocialTab, url));
        }
        if (keepY > 0) {
            if (webView == host.socialWebView && url != null) {
                host.socialScrollByUrl.put(SocialUrlUtil
                        .socialScrollKey(host.activeSocialTab, url),
                        keepY);
            }
            startScrollGuard(host, webView, keepX, keepY);
        }
    }

    /** Restaura a posição salva com tentativas espaçadas (lista
     *  infinita/virtualizada cresce aos poucos e o primeiro
     *  scrollTo clampado não pode virar a posição gravada).
     *  Toque do usuário cancela (socialRestoreGen muda). */
    static void scheduleScrollRestore(MainActivity host, SocialTab tab,
            final WebView webView, final String url, final int targetY) {
        if (webView == null || url == null
                || targetY <= SocialScrollGuard.TOP_PX) return;
        final int restoreGen = host.socialRestoreGen;
        suppressScrollSave(webView, 3600L);
        for (long delay : new long[]{0L, 350L, 900L, 1800L, 3200L}) {
            webView.postDelayed(() -> {
                if (restoreGen != host.socialRestoreGen) return;
                if (tab != null && tab != host.activeSocialTab) return;
                if (!host.socialWebOpen) return;
                if (!url.equals(webView.getUrl())) return;
                if (SocialScrollGuard.shouldRestore(
                        webView.getScrollY(), targetY)) {
                    try {
                        webView.scrollTo(webView.getScrollX(), targetY);
                    } catch (Exception ignored) { }
                    try {
                        webView.evaluateJavascript(
                                "window.scrollTo(0," + targetY + ")",
                                null);
                    } catch (Exception ignored) { }
                }
            }, delay);
        }
    }

    /** Sair do site para a pasta após baixar: lembra página/
     *  rolagem e solta o congelamento antes de trocar de tela —
     *  reabrir o site volta exatamente onde ele parou. */
    static void leaveSocialToFolder(MainActivity host) {
        rememberSocialPage(host);
        stopActiveScrollGuard(host);
        clearCollectOrigin();
        clearDenseOrigin();
        host.socialWebOpen = false;
        closeSocialPopup(host, false);
        if (host.socialWebView != null) {
            try { host.socialWebView.onPause(); }
            catch (Exception ignored) { }
        }
    }

    // tokens da ponte JS: só a coleta que o app iniciou responde;
    // página não forja coleta nem encerra a leitura rolante
    private static final java.security.SecureRandom TOKEN_RANDOM =
            new java.security.SecureRandom();
    private static String collectToken = null;
    private static String scrollCollectToken = null;

    private static String newToken() {
        byte[] bytes = new byte[18];
        TOKEN_RANDOM.nextBytes(bytes);
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }

    static synchronized boolean consumeCollectToken(String token) {
        if (token == null || collectToken == null
                || !collectToken.equals(token)) return false;
        collectToken = null;
        return true;
    }

    static synchronized boolean consumeScrollCollectToken(String token) {
        if (token == null || scrollCollectToken == null
                || !scrollCollectToken.equals(token)) return false;
        scrollCollectToken = null;
        return true;
    }

    private static synchronized void invalidateCollectTokens() {
        collectToken = null;
        scrollCollectToken = null;
    }

    /** Restaura a posição exata de antes da leitura rolante, de
     *  forma síncrona em Java, antes de remember/captura/fechar. */
    static void restoreScrollCollectStart(MainActivity host) {
        java.util.List<java.util.Map.Entry<WebView, int[]>> entries =
                new java.util.ArrayList<>(SCROLL_COLLECT_START.entrySet());
        SCROLL_COLLECT_START.clear();
        for (java.util.Map.Entry<WebView, int[]> e : entries) {
            try {
                e.getKey().scrollTo(e.getValue()[0], e.getValue()[1]);
            } catch (Exception ignored) { }
        }
    }

    private static boolean isAuthOrPasswordPage(WebView webView,
                                                String url) {
        if (isAuthUrl(url)) return true;
        return webView != null && url != null
                && url.equals(PASSWORD_PAGE_URL.get(webView));
    }

    /** Página com campo de senha (login em URL comum): isenta de
     *  cosmético/grade, sem bloquear navegação nem conteúdo. */
    private static void checkPasswordField(final WebView webView,
                                           final String url) {
        if (webView == null || url == null || isAuthUrl(url)
                || url.equals(PASSWORD_PAGE_URL.get(webView))) return;
        try {
            webView.evaluateJavascript(
                    "(function(){try{return document.querySelector("
                            + "'input[type=\"password\"],"
                            + "input[autocomplete=\"current-password\"],"
                            + "input[autocomplete=\"new-password\"]')"
                            + "?'1':'0';}catch(e){return '0';}})();",
                    value -> {
                        if (value == null || !value.contains("1")) return;
                        if (!url.equals(webView.getUrl())) return;
                        PASSWORD_PAGE_URL.put(webView, url);
                        try {
                            webView.evaluateJavascript(
                                    "(function(){try{var s=document"
                                            + ".getElementById('vc-adblock');"
                                            + "if(s)s.remove();}catch(e){}})();",
                                    null);
                        } catch (Exception ignored) { }
                        DenseGridCss.remove(webView);
                    });
        } catch (Exception ignored) { }
    }

    private static void clearTabLoading(MainActivity host, SocialTab tab,
                                        WebView webView) {
        if (webView != null) LOADING_URL.remove(webView);
        if (tab != null) tab.loading = false;
        if (tab == null || tab == host.activeSocialTab) {
            host.socialMainLoading = false;
            if (host.socialWebProgress != null
                    && webView == host.socialWebView) {
                host.socialWebProgress.setVisibility(8);
            }
        }
    }

    private static PopupFrame topFrame() {
        return POPUP_STACK.peek();
    }

    private static PopupFrame frameFor(WebView webView) {
        for (PopupFrame frame : POPUP_STACK) {
            if (frame.webView == webView) return frame;
        }
        return null;
    }

    private static void syncHostToTop(MainActivity host) {
        PopupFrame top = topFrame();
        host.socialPopupOverlay = top == null ? null : top.overlay;
        host.socialPopupWebView = top == null ? null : top.webView;
        host.socialPopupTitle = top == null ? null : top.title;
        host.socialPopupUrl = top == null ? "" : top.url;
    }

    /** URL de login/autenticação: adblock (rede e cosmético) e grade
     *  densa ficam fora dela — bloquear script de captcha/SSO ou
     *  esconder campo do formulário quebra o login. */
    static boolean isAuthUrl(String url) {
        if (url == null) return false;
        String u = url.toLowerCase(Locale.ROOT);
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            return false;
        }
        String[] tokens = {"accounts.", "login", "signin", "sign-in",
                "oauth", "/auth", "auth.", "sso.", "/sso", "saml",
                "openid", "recaptcha", "captcha", "checkpoint",
                "two-factor", "two_factor", "/2fa", "appleid",
                "connect.facebook.", "challenge", "verify",
                "verification", "password", "session/new",
                "/entrar", "entrar.", "/acesso", "acesso.",
                "minha-conta", "minha_conta", "/conta/", "senha",
                "sessions/new", "idmsa", "securetoken"};
        for (String token : tokens) {
            if (u.contains(token)) return true;
        }
        return false;
    }

    /** Janela sem gesto do usuário: login assíncrono (window.open
     *  depois de um fetch/timer) precisa abrir; popunder de anúncio
     *  fecha sozinho ao navegar para domínio de anúncio conhecido.
     *  Com gesto, nunca fecha sozinha. */
    static boolean shouldAutoClosePopup(boolean fromGesture, String url) {
        return !fromGesture && url != null && !isAuthUrl(url)
                && AdBlock.shouldBlock(url, false);
    }

    private static void destroyFrame(PopupFrame frame) {
        if (frame == null) return;
        POPUP_STACK.remove(frame);
        if (frame.overlay != null
                && frame.overlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) frame.overlay.getParent())
                    .removeView(frame.overlay);
        }
        if (frame.webView != null) {
            forgetWebViewState(frame.webView);
            try {
                frame.webView.stopLoading();
                frame.webView.destroy();
            } catch (Exception ignored) {
            }
        }
    }

    /** Quadros de outra Activity (recriação): destrói e tira da
     *  pilha static, nunca revela WebView de contexto morto. */
    private static void cleanForeignPopups(MainActivity host) {
        for (PopupFrame frame : new java.util.ArrayList<>(POPUP_STACK)) {
            android.content.Context ctx = frame.webView != null
                    ? frame.webView.getContext()
                    : frame.overlay == null ? null
                            : frame.overlay.getContext();
            if (ctx != null && ctx != host) destroyFrame(frame);
        }
        syncHostToTop(host);
    }

    /** Fecha TODAS as janelas de forma síncrona e forçada.
     *  Chamável de MainActivity.onDestroy() (reportado à área
     *  dona): pilha static não sobrevive à Activity morta. */
    static void forceCloseAllPopups(MainActivity host) {
        cancelScrollCollect(host, false);
        while (!POPUP_STACK.isEmpty()) {
            destroyFrame(topFrame());
        }
        syncHostToTop(host);
        host.socialPopupClosing = false;
        stopActiveScrollGuard(host);
        clearCollectOrigin();
        clearDenseOrigin();
        hideScrollStopButton(host);
    }

    /** Pausa TODAS as janelas (inclusive as de baixo da pilha).
     *  Chamável de MainActivity.onPause() (reportado). */
    static void pauseAllPopups(MainActivity host) {
        cleanForeignPopups(host);
        for (PopupFrame frame : POPUP_STACK) {
            if (frame.webView != null) {
                try { frame.webView.onPause(); }
                catch (Exception ignored) { }
            }
        }
    }

    /** Retoma só a janela do topo. Chamável de
     *  MainActivity.onResume() (reportado), no lugar de retomar
     *  só o campo espelho socialPopupWebView. */
    static void resumeTopPopup(MainActivity host) {
        cleanForeignPopups(host);
        PopupFrame top = topFrame();
        if (top != null && top.webView != null) {
            try { top.webView.onResume(); }
            catch (Exception ignored) { }
        }
        syncHostToTop(host);
    }

    /** Se a animação de saída não voltar, força o fechamento:
     *  socialPopupClosing nunca fica preso. */
    private static void schedulePopupClosingWatchdog(
            MainActivity host, View overlay, Runnable finish) {
        host.mainHandler.postDelayed(() -> {
            if (host.socialPopupClosing && overlay != null
                    && overlay.getParent() instanceof ViewGroup) {
                finish.run();
            }
        }, 1500L);
    }

    /** Fecha todas as janelas (sair do navegador/importar/destruir):
     *  as de cima somem na hora e a de baixo fecha pelo caminho
     *  normal, que restaura a página principal e a rolagem. */
    static void closeAllPopups(MainActivity host, boolean reload) {
        cleanForeignPopups(host);
        if (host.isFinishing() || host.isDestroyed()
                || host.isChangingConfigurations()
                || host.socialPopupClosing) {
            forceCloseAllPopups(host);
            return;
        }
        while (POPUP_STACK.size() > 1) {
            destroyFrame(topFrame());
        }
        syncHostToTop(host);
        if (host.socialPopupOverlay != null) {
            closeSocialPopup(host, reload);
        }
    }

    static void closeSocialBrowser(MainActivity host) {
        if (host.socialPopupOverlay != null) closeAllPopups(host, false);
        // Sair do site no meio da leitura cancela a leitura: sem isso o botão
        // 🚫 ficava flutuando sobre as outras abas e a grade de seleção
        // aparecia do nada minutos depois, sobre outra tela.
        cancelScrollCollect(host, true);
        rememberSocialPage(host);
        stopActiveScrollGuard(host);
        clearDenseOrigin();
        host.socialWebOpen = false;
        // fora do site a página não roda JS/timers/mídia em segundo plano
        if (host.socialWebView != null) {
            try { host.socialWebView.onPause(); } catch (Exception ignored) { }
        }
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        // volta para onde o site foi aberto (Histórico, prancheta, Perfil)
        if (host.socialReturnTab >= 0) {
            host.tab = host.socialReturnTab;
            host.currentTopic = (Store.Topic) host.socialReturnTopic;
            host.boardOpen = host.socialReturnBoardOpen;
            host.socialReturnTab = -1;
            host.socialReturnTopic = null;
        } else {
            host.tab = MainActivity.TAB_PROFILE;
        }
        host.render();
    }

    /** Congela a rolagem da página coberta (janela do site ou grade
     *  de download por cima): qualquer desvio — site rolando ao topo
     *  ao abrir imagem, foco, resize — é corrigido em até 50 ms
     *  atrás da camada opaca, invisível. A página PERMANECE onde
     *  estava; nada de ir ao topo e voltar na frente do usuário.
     *  Retorna a geração, para parar só este congelamento. */
    static int startScrollGuard(MainActivity host, final WebView webView,
            final int keepX, final int keepY) {
        final int gen = ++host.socialScrollGuardGen;
        activeGuardGen = gen;
        activeGuardView = webView == null ? null
                : new java.lang.ref.WeakReference<>(webView);
        if (webView == null || keepY <= 0) {
            activeGuardGen = -1;
            activeGuardView = null;
            return gen;
        }
        final String keepUrl = webView.getUrl();
        final long deadline = android.os.SystemClock.uptimeMillis()
                + 15L * 60L * 1000L;
        final Runnable[] loop = new Runnable[1];
        loop[0] = () -> {
            if (gen != host.socialScrollGuardGen) return;
            // fora do site ou congelamento velho demais: morre,
            // nunca corrige página escondida nem briga para sempre
            if (!host.socialWebOpen
                    || android.os.SystemClock.uptimeMillis() > deadline) {
                stopScrollGuard(host, gen);
                return;
            }
            // página trocou (auth/SPA): não congela a página nova;
            // em segundo plano não gasta ciclo corrigindo
            if (host.appForeground
                    && (keepUrl == null || keepUrl.equals(webView.getUrl()))
                    && SocialScrollGuard.shouldCorrect(
                            webView.getScrollY(), keepY)) {
                try { webView.scrollTo(keepX, keepY); }
                catch (Exception ignored) { }
            }
            // 150ms basta atras da camada opaca; em segundo
            // plano nao reagenda (resume nao precisa: guard so
            // vale com janela/grade aberta em primeiro plano)
            if (host.appForeground) {
                host.mainHandler.postDelayed(loop[0], 150L);
            } else {
                host.mainHandler.postDelayed(loop[0], 1000L);
            }
        };
        loop[0].run();
        return gen;
    }

    static void stopScrollGuard(MainActivity host, int gen) {
        if (gen == host.socialScrollGuardGen) host.socialScrollGuardGen++;
        if (gen == activeGuardGen) {
            activeGuardGen = -1;
            activeGuardView = null;
        }
    }

    /** Usuário retomou a página (toque nela, sair, trocar de
     *  site): o congelamento acaba na hora, antes de rolar. */
    static void stopActiveScrollGuard(MainActivity host) {
        if (activeGuardGen >= 0) stopScrollGuard(host, activeGuardGen);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void closeSocialPopup(MainActivity host, boolean z) {
        cleanForeignPopups(host);
        if (host.socialPopupClosing) return;
        // sair do navegador (importação terminou), fechar o app ou
        // recriar a Activity: fecha a pilha inteira, não só o topo
        // (quadro órfão seguraria WebView da Activity morta)
        if (POPUP_STACK.size() > 1
                && (!host.socialWebOpen || host.isFinishing()
                        || host.isChangingConfigurations()
                        || host.isDestroyed())) {
            closeAllPopups(host, z);
            return;
        }
        if (POPUP_STACK.size() > 1) {
            // janela aninhada: fecha só a de cima e revela a de
            // baixo viva (página/rolagem dela intactas, sem reload
            // da principal e sem parar o congelamento de rolagem)
            cancelScrollCollect(host, false);
            final PopupFrame child = POPUP_STACK.pop();
            final PopupFrame parent = topFrame();
            try {
                CookieManager.getInstance().flush();
            } catch (Exception unused) {
            }
            Runnable revealParent = () -> {
                host.socialPopupClosing = false;
                destroyFrame(child);
                syncHostToTop(host);
                refreshDenseButton(host);
                if (parent != null && parent.webView != null) {
                    try { parent.webView.onResume(); }
                    catch (Exception ignored) { }
                    parent.webView.requestFocus();
                }
            };
            if (child.overlay != null && host.appForeground
                    && !host.isFinishing()
                    && child.overlay.getParent() instanceof ViewGroup) {
                host.socialPopupClosing = true;
                schedulePopupClosingWatchdog(host, child.overlay,
                        revealParent);
                TransitionAnim.applyExit(host, child.overlay,
                        -1, true, revealParent);
            } else {
                revealParent.run();
            }
            return;
        }
        cancelScrollCollect(host, false);
        WebView webView;
        View view = host.socialPopupOverlay;
        WebView webView2 = host.socialPopupWebView;
        POPUP_STACK.clear();
        host.socialPopupOverlay = null;
        host.socialPopupWebView = null;
        host.socialPopupTitle = null;
        host.socialPopupUrl = "";
        refreshDenseButton(host);
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) host.getSystemService("input_method");
            if (inputMethodManager != null && view != null) {
                inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        } catch (Exception unused) {
        }
        try {
            CookieManager.getInstance().flush();
        } catch (Exception unused2) {
        }
        host.socialPopupClosing = true;
        Runnable finishClose = () -> {
            host.socialPopupClosing = false;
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
        schedulePopupClosingWatchdog(host, view, finishClose);
        // A página principal ficou congelada na posição atrás da
        // janela (startScrollGuard). Ao fechar, corrige atrás da
        // janela ainda opaca e só revela já assentada: sem a antiga
        // barragem de scrollTo agendados que fazia a página voltar
        // visivelmente do topo até onde estava. Só recarrega quando
        // quem chama decidiu que é login/autenticação; fechar imagem
        // do mesmo site NÃO recarrega (zerava rolagem/lista infinita).
        final int guardGen = host.popupScrollGuardGen;
        final boolean keepPage = !z && host.socialWebOpen
                && host.socialWebView != null && host.popupKeepScrollY > 0
                && (host.popupKeepUrl == null
                        || host.popupKeepUrl.equals(host.socialWebView.getUrl()));
        final int kx = host.popupKeepScrollX;
        final int ky = host.popupKeepScrollY;
        Runnable reveal = () -> {
            stopScrollGuard(host, guardGen);
            if (keepPage && SocialScrollGuard.shouldCorrect(
                    host.socialWebView.getScrollY(), ky)) {
                host.socialWebView.scrollTo(kx, ky);
            }
            if (view != null && host.appForeground && !host.isFinishing()
                    && (view.getParent() instanceof ViewGroup)) {
                host.socialPopupClosing = true;
                // sai na transição escolhida sobre a página JÁ na
                // posição, revelando-a assentada onde parou
                TransitionAnim.applyExit(host, view, -1, true,
                        finishClose);
            } else {
                finishClose.run();
            }
        };
        if (keepPage) {
            if (SocialScrollGuard.shouldCorrect(
                    host.socialWebView.getScrollY(), ky)) {
                host.socialWebView.scrollTo(kx, ky);
            }
            // um respiro com a janela opaca para o WebView assentar
            // a correção antes de revelar (congelamento segue ativo)
            host.mainHandler.postDelayed(reveal, 90L);
        } else {
            reveal.run();
        }
        if (z && host.socialWebOpen && (webView = host.socialWebView) != null) {
            rememberSocialPage(host);
            final int keepY = webView.getScrollY();
            final String keepUrl = webView.getUrl();
            if (keepUrl != null && keepY > 0) {
                host.socialScrollByUrl.put(SocialUrlUtil.socialScrollKey(host.activeSocialTab, keepUrl), keepY);
            }
            // reload pós-auth com a barra de progresso visível desde
            // já (onPageStarted/onProgressChanged assumem daí)
            if (host.socialWebProgress != null) {
                host.socialWebProgress.setProgress(0);
                host.socialWebProgress.setVisibility(0);
            }
            webView.reload();
            host.socialWebView.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    host.socialWebView.requestFocus();
                }
            });
        }
    }

    static boolean shouldReloadAfterPopup(MainActivity host) {
        return SocialUrlUtil.shouldReloadAfterPopup(host.socialPopupUrl);
    }

    static void showSocialBrowser(MainActivity host) {
        if (host.socialWebView == null) return;
        // já montado: não desanexa/reanexa o WebView (frame em branco =
        // tremulação) nem recria botões a cada host.render
        String frameTag = "vc-social:"
                + System.identityHashCode(host.socialWebView);
        for (int i = 0; i < host.contentFrame.getChildCount(); i++) {
            android.view.View child = host.contentFrame.getChildAt(i);
            if (frameTag.equals(child.getTag())) {
                // frame da aba continuou vivo e oculto: só revela,
                // sem desanexar a WebView nem repintar do zero.
                // Se o site mexeu na rolagem enquanto oculto, corrige
                // ANTES de revelar — nunca depois, na frente dele
                host.clearContentFrame();
                child.setBackground(host.screenBg());
                int savedY = host.savedSocialScroll(host.activeSocialTab,
                        host.socialWebView.getUrl());
                if (SocialScrollGuard.shouldRestore(
                        host.socialWebView.getScrollY(), savedY)) {
                    host.socialWebView.scrollTo(
                            host.socialWebView.getScrollX(), savedY);
                }
                child.setVisibility(android.view.View.VISIBLE);
                // barra de progresso DESTE frame, conforme a aba ativa
                if (child instanceof ViewGroup) {
                    ViewGroup frameGroup = (ViewGroup) child;
                    for (int j = 0; j < frameGroup.getChildCount(); j++) {
                        View v = frameGroup.getChildAt(j);
                        if (v instanceof ProgressBar) {
                            host.socialWebProgress = (ProgressBar) v;
                            boolean loading = host.activeSocialTab != null
                                    ? host.activeSocialTab.loading
                                    : host.socialMainLoading;
                            v.setVisibility(loading ? 0 : 8);
                        }
                    }
                }
                try { host.socialWebView.onResume(); } catch (Exception ignored) { }
                updateSocialChrome(host, host.socialWebView.getUrl(),
                        host.socialWebView.getTitle());
                refreshDenseButton(host);
                return;
            }
        }
        final int keepScrollX = host.socialWebView == null ? 0 : host.socialWebView.getScrollX();
        final int keepScrollY = host.socialWebView == null ? 0 : host.socialWebView.getScrollY();
        host.clearContentFrame();
        FrameLayout frame = new FrameLayout(host);
        frame.setTag(frameTag);
        frame.setBackground(host.screenBg());
        if (host.socialWebView.getParent() instanceof ViewGroup) {
            ((ViewGroup) host.socialWebView.getParent()).removeView(host.socialWebView);
        }
        // site ocupa praticamente toda a tela; só ☰ menu e ⬇ download flutuam
        frame.addView(host.socialWebView, new FrameLayout.LayoutParams(-1, -1));
        try { host.socialWebView.onResume(); } catch (Exception ignored) { }
        ProgressBar progressBar = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
        host.socialWebProgress = progressBar;
        progressBar.setMax(100);
        boolean tabLoading = host.activeSocialTab != null
                ? host.activeSocialTab.loading : host.socialMainLoading;
        host.socialWebProgress.setVisibility(tabLoading ? 0 : 8);
        frame.addView(progressBar, new FrameLayout.LayoutParams(-1, host.dp(3), android.view.Gravity.TOP));
        // ☰ menu unificado (funções do site + abas do app)
        Button menu = host.chip("☰", true);
        menu.setBackground(UiChrome.buttonBg(null, Design.TILE_RADIUS_DP + 4, true, false));
        menu.setTextSize(20.0f);
        FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(host.dp(54), host.dp(54), android.view.Gravity.BOTTOM | android.view.Gravity.END);
        menuLp.setMargins(0, 0, host.dp(12), host.dp(80));
        menu.setLayoutParams(menuLp);
        // acima de mascote/mini player: ☰ do site nunca some
        menu.setElevation(host.dp(20));
        menu.setOnClickListener(v -> host.showTabSubmenu());
        frame.addView(menu);
        // ⬇ download
        Button dl = host.chip("⬇", true);
        dl.setBackground(UiChrome.buttonBg(null, Design.TILE_RADIUS_DP + 4, false, false));
        dl.setTextSize(20.0f);
        FrameLayout.LayoutParams dlLp = new FrameLayout.LayoutParams(host.dp(54), host.dp(54), android.view.Gravity.BOTTOM | android.view.Gravity.END);
        dlLp.setMargins(0, 0, host.dp(12), host.dp(16));
        dl.setLayoutParams(dlLp);
        dl.setElevation(host.dp(20));
        dl.setOnClickListener(v -> collectImagesFromPage(host));
        frame.addView(dl);
        // selo com o favicon real do site aberto (letra enquanto não
        // chega): identifica a aba sem ocupar a página
        FrameLayout badge = SiteFavicons.badgeView(host,
                host.socialWebHomeUrl, host.socialWebName, 40);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(
                host.dp(40), host.dp(40),
                android.view.Gravity.BOTTOM | android.view.Gravity.START);
        badgeLp.setMargins(host.dp(12), 0, 0, host.dp(16));
        badge.setLayoutParams(badgeLp);
        frame.addView(badge);
        host.contentFrame.addView(frame);
        updateSocialChrome(host, host.socialWebView.getUrl(), host.socialWebView.getTitle());
        // aba que terminou de carregar em segundo plano: aplica a grade
        // do domínio agora que ela voltou a ser a ativa
        int denseCols = denseColumnsFor(host, currentSocialUrl(host));
        if (denseCols > 2 && host.socialPopupWebView == null
                && !host.denseCssFailedDomains.contains(UrlUtil.denseDomainKey(currentSocialUrl(host)))) {
            applyDenseGridCss(host, denseCols);
        }
        refreshDenseButton(host);
        // dois dedos para cima/baixo rolam a página (pré-carrega imagens);
        // as vistas entram na grade de download ao baixar todas
        final DensePinchListener densePinch = new DensePinchListener(host, 
                () -> denseColumnsFor(host, currentSocialUrl(host)),
                num -> setDenseColumns(host, num.intValue(), true));
        host.socialWebView.setOnTouchListener(new View.OnTouchListener() {
            private float lastY = -1;
            private float downX = -1;
            private float downY = -1;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                // dedo na tela cancela restaurações de host.scroll pendentes:
                // nada de puxar o usuário de volta enquanto ele rola
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    host.socialRestoreGen++;
                    // usuário retomou a página: congelamento e
                    // supressão de gravação acabam antes de rolar
                    stopActiveScrollGuard(host);
                    SUPPRESS_SAVE_UNTIL.remove(host.socialWebView);
                    downX = e.getX();
                    downY = e.getY();
                    // usuário assumiu a rolagem: libera o salvamento já
                    host.socialMainLoading = false;
                    if (host.activeSocialTab != null) {
                        host.activeSocialTab.loading = false;
                    }
                } else if (e.getActionMasked()
                        == android.view.MotionEvent.ACTION_MOVE
                        && downX >= 0
                        && Math.hypot(e.getX() - downX,
                                e.getY() - downY) > host.dp(12)) {
                    // arrastar de verdade é gesto de rolagem dele:
                    // pode gravar até o topo; toque seco num post
                    // não marca e o reset do site não apaga a salva
                    markUserScroll(host.socialWebView);
                }
                // pinça muda colunas da grade densa; 2 dedos em paralelo rolam
                densePinch.onTouch(v, e);
                if (e.getPointerCount() == 2) {
                    float y = (e.getY(0) + e.getY(1)) / 2f;
                    if (e.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_DOWN) lastY = y;
                    else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE && lastY >= 0) {
                        int dy = Math.round(lastY - y);
                        if (dy != 0) {
                            markUserScroll(host.socialWebView);
                            host.socialWebView.scrollBy(0, dy);
                            lastY = y;
                        }
                    } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_POINTER_UP
                            || e.getActionMasked() == android.view.MotionEvent.ACTION_UP) lastY = -1;
                    return true;
                }
                lastY = -1;
                return false;
            }
        });
        if (keepScrollY > 0) {
            final String keepUrl = host.socialWebView.getUrl();
            final int restoreGen = host.socialRestoreGen;
            // aba viva já está na posição: uma tentativa só, e só
            // se estiver fora do lugar (barragem brigava com SPA)
            host.socialWebView.post(() -> {
                if (restoreGen != host.socialRestoreGen) return;
                if (keepUrl == null || !keepUrl.equals(host.socialWebView.getUrl())) return;
                if (Math.abs(host.socialWebView.getScrollY() - keepScrollY) > 40) {
                    host.socialWebView.scrollTo(keepScrollX, keepScrollY);
                }
            });
        }
        if (host.socialPopupOverlay == null) {
            host.socialWebView.post(() -> host.socialWebView.requestFocus());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void showSocialPopup(MainActivity host, final WebView webView) {
        showSocialPopup(host, webView, true);
    }

    static void showSocialPopup(MainActivity host, final WebView webView,
            boolean fromGesture) {
        cleanForeignPopups(host);
        // janela de baixo pausa enquanto a de cima está aberta
        PopupFrame previousTop = topFrame();
        if (previousTop != null && previousTop.webView != null) {
            try { previousTop.webView.onPause(); }
            catch (Exception ignored) { }
        }
        // só a primeira janela captura/congela a rolagem da página
        // principal; aninhada não sobrescreve a posição guardada
        if (POPUP_STACK.isEmpty() && host.socialWebView != null) {
            host.popupKeepScrollX = host.socialWebView.getScrollX();
            host.popupKeepUrl = host.socialWebView.getUrl();
            // se o site já zerou a rolagem entre o toque e a janela,
            // vale a última posição salva desta página
            host.popupKeepScrollY = SocialScrollGuard.captureKeepY(
                    host.socialWebView.getScrollY(),
                    host.savedSocialScroll(host.activeSocialTab,
                            host.popupKeepUrl));
            // congela a página onde estava durante toda a janela:
            // ela não rola ao topo atrás da imagem nem volta visível
            if (host.popupKeepScrollY > 0 && host.popupKeepUrl != null) {
                host.socialScrollByUrl.put(SocialUrlUtil
                        .socialScrollKey(host.activeSocialTab,
                                host.popupKeepUrl),
                        host.popupKeepScrollY);
            }
            host.popupScrollGuardGen = startScrollGuard(host,
                    host.socialWebView, host.popupKeepScrollX,
                    host.popupKeepScrollY);
        }
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(host.screenBg());
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(host.dp(8), host.dp(10), host.dp(8), host.dp(MainActivity.TAB_LESSONS));
        TextView text = host.text("Janela do site", 16.0f, Ui.TEXT, true);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final PopupFrame frame = new PopupFrame();
        frame.overlay = linearLayout;
        frame.webView = webView;
        frame.title = text;
        frame.fromGesture = fromGesture;
        Button bigButton = host.bigButton("Fechar", false);
        bigButton.setPadding(host.dp(18), host.dp(8), host.dp(18), host.dp(8));
        bigButton.setOnClickListener(view -> {
            if (frame == topFrame()) {
                closeSocialPopup(host, shouldReloadAfterPopup(host));
            } else {
                // botão de janela que não é o topo (não deveria ser
                // alcançável): fecha só ela, sem mexer nas outras
                destroyFrame(frame);
                syncHostToTop(host);
            }
        });
        linearLayout2.addView(bigButton);
        linearLayout.addView(linearLayout2);
        TextView text2 = host.text("Fechar volta para a página.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(host.dp(8), 0, host.dp(8), host.dp(MainActivity.TAB_PROFILE));
        linearLayout.addView(text2);
        linearLayout.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        POPUP_STACK.push(frame);
        syncHostToTop(host);
        linearLayout.setElevation(host.dp(13)); // acima de mascote(12)/mini player(10)
        host.root.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        linearLayout.bringToFront();
        // janela do site entra na transição escolhida, a 1x
        TransitionAnim.applyEnter(host, linearLayout, 1, true);
        host.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus();
        webView.post(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                webView.requestFocus(); webView.requestFocusFromTouch();
            }
        });
    }

    /** ⟳ do menu do navegador: recarrega cancelando a leitura. */
    static void reloadSocial(MainActivity host) {
        WebView webView = host.socialWebView;
        if (webView != null) {
            cancelScrollCollect(host, false);
            webView.reload();
        }
    }

    /** ↗ do menu do navegador: abre a página atual fora do app. */
    static void openSocialOutside(MainActivity host) {
        WebView webView = host.socialWebView;
        String url = webView == null ? host.socialWebHomeUrl : webView.getUrl();
        if (url == null) {
            url = host.socialWebHomeUrl;
        }
        host.openUrl(url);
    }

    static WebView activeSocialWebView(MainActivity host) {
        WebView webView = host.socialPopupWebView;
        return webView != null ? webView : host.socialWebView;
    }

    static String currentSocialUrl(MainActivity host) {
        WebView activeSocialWebView = activeSocialWebView(host);
        String url = activeSocialWebView == null ? null : activeSocialWebView.getUrl();
        return (url == null || url.isEmpty()) ? host.socialWebHomeUrl : url;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static int denseColumnsFor(MainActivity host, String str) {
        Integer num = host.store.socialDenseGrid.get(UrlUtil.denseDomainKey(str));
        if (num == null) {
            return 2;
        }
        return Math.max(2, Math.min(8, num.intValue()));
    }

    /* JADX INFO: Access modifiers changed from: private */

    static void applyDenseGridCss(MainActivity host, int i) {
        WebView webView = activeSocialWebView(host);
        if (webView == null
                || isAuthOrPasswordPage(webView, webView.getUrl())) return;
        DenseGridCss.apply(webView, i);
    }

    static void removeDenseGridCss(MainActivity host) {
        DenseGridCss.remove(activeSocialWebView(host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void refreshDenseButton(MainActivity host) {
        String str = null;
        if (host.socialDenseButton == null) {
            return;
        }
        int denseColumnsFor = denseColumnsFor(host, currentSocialUrl(host));
        Button button = host.socialDenseButton;
        if (denseColumnsFor > 2) {
            str = "▦  " + denseColumnsFor + " colunas";
        } else {
            str = "▦  Grade 6×6";
        }
        button.setText(str);
        host.socialDenseButton.setTextColor(UiChrome.looseInk(host, denseColumnsFor > 2));
        host.socialDenseButton.setTypeface(Appearance.typeface(denseColumnsFor > 2));
        host.socialDenseButton.setBackground(host.actionButtonBg(0, 18, denseColumnsFor > 2));
    }

    static void saveDenseColumns(MainActivity host, String str, int i) {
        if (i <= 2) {
            host.store.socialDenseGrid.remove(str);
        } else {
            host.store.socialDenseGrid.put(str, Integer.valueOf(i));
        }
        host.store.save();
    }

    static void scheduleDenseVerify(MainActivity host, final int i, final String str) {
        int i2 = host.denseVerifyGeneration + 1;
        host.denseVerifyGeneration = i2;
        final WebView activeSocialWebView = activeSocialWebView(host);
        if (activeSocialWebView == null) {
            return;
        }
        final String expectedUrl = activeSocialWebView.getUrl();
        activeSocialWebView.postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                denseVerify(host, i2, i, activeSocialWebView, str,
                        expectedUrl);
            }
        }, 1100L);
    }

    static void setDenseColumns(MainActivity host, int i, boolean z) {
        if (i > 2 && host.scrollCollectActive) {
            host.toast("Espere a leitura terminar (ou toque no 🚫) para mudar a grade.");
            return;
        }
        if (i > 2 && isAuthOrPasswordPage(activeSocialWebView(host),
                currentSocialUrl(host))) {
            host.toast("Grade desligada em página de login.");
            return;
        }
        String denseDomainKey = UrlUtil.denseDomainKey(currentSocialUrl(host));
        saveDenseColumns(host, denseDomainKey, i);
        refreshDenseButton(host);
        showDenseIndicator(host, i);
        if (i <= 2) {
            host.denseVerifyGeneration++;
            removeDenseGridCss(host);
        } else if (!host.denseCssFailedDomains.contains(denseDomainKey)) {
            applyDenseGridCss(host, i);
            scheduleDenseVerify(host, i, denseDomainKey);
        } else if (z) {
            openDenseNativeGrid(host, i);
        }
    }

    static void toggleDenseGrid(MainActivity host) {
        if (denseColumnsFor(host, currentSocialUrl(host)) > 2) {
            setDenseColumns(host, 2, false);
            host.toast("Grade desligada. Se o layout ficar estranho, toque em ⟳ para recarregar a página.");
        } else {
            host.denseCssFailedDomains.remove(UrlUtil.denseDomainKey(currentSocialUrl(host)));
            setDenseColumns(host, MainActivity.TAB_PROFILE, false);
        }
    }

    static void ensureSocialWebView(MainActivity host) {
        if (host.socialWebView != null) {
            return;
        }
        host.socialWebView = createSocialWebView(host, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static WebView createSocialWebView(MainActivity host, boolean z) {
        return createSocialWebView(host, z, null);
    }

    static WebView createSocialWebView(MainActivity host, boolean z, final SocialTab tab) {
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        final WebView webView = new WebView(host);
        cookieManager.setAcceptThirdPartyCookies(webView, true);
        webView.setImportantForAutofill(1);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.setDescendantFocusability(262144);
        final DensePinchListener densePinch = new DensePinchListener(
                host,
                () -> denseColumnsFor(host, currentSocialUrl(host)),
                obj -> setDenseColumns(host,
                        ((Integer) obj).intValue(), true));
        final float[] touchDown = {-1f, -1f};
        webView.setOnTouchListener((view, event) -> {
            if (event.getActionMasked()
                    == android.view.MotionEvent.ACTION_DOWN) {
                touchDown[0] = event.getX();
                touchDown[1] = event.getY();
                if (!z && host.socialPopupOverlay == null) {
                    stopActiveScrollGuard(host);
                    SUPPRESS_SAVE_UNTIL.remove(webView);
                    host.socialRestoreGen++;
                } else if (activeGuardView != null
                        && activeGuardView.get() == webView) {
                    // download a partir da janela: tocar nela de
                    // novo solta o congelamento dela
                    stopActiveScrollGuard(host);
                }
            } else if (event.getActionMasked()
                    == android.view.MotionEvent.ACTION_MOVE
                    && touchDown[0] >= 0
                    && Math.hypot(event.getX() - touchDown[0],
                            event.getY() - touchDown[1]) > host.dp(12)) {
                markUserScroll(webView);
            }
            return densePinch.onTouch(view, event);
        });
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
                // sites salvos não mistura as posições. Nunca grava:
                // leitura rolante, grade densa aberta (carregar mais
                // rola a página), restauração clampada, correção do
                // congelamento nem reset ao topo sem gesto dele —
                // qualquer um apagava onde ele parou
                boolean loading = tab != null ? tab.loading : host.socialMainLoading;
                if (loading || host.scrollCollectActive
                        || host.denseGridWanted
                        || scrollSaveSuppressed(webView)
                        || webView.getUrl() == null) return;
                boolean userDriven = userDrivenScroll(webView);
                if (!userDriven && activeGuardView != null
                        && activeGuardView.get() == webView) return;
                int saved = host.savedSocialScroll(tab,
                        webView.getUrl());
                if (!SocialScrollGuard.shouldRecordScroll(
                        saved, y, userDriven)) return;
                host.socialScrollByUrl.put(SocialUrlUtil
                        .socialScrollKey(tab, webView.getUrl()), y);
            });
        }
        webView.setBackground(host.screenBg());
        webView.addJavascriptInterface(new ImageCollectorBridge(host), "VictorCriaImages");
        webView.setWebViewClient(socialWebViewClient(host, z, tab));
        webView.setWebChromeClient(socialWebChromeClient(host, z, tab));
        webView.setDownloadListener(new DownloadListener() {
            @Override // android.webkit.DownloadListener
            public final void onDownloadStart(String str, String str2, String str3, String str4, long j) {
                onSocialDownload(host, str, str2, str3, str4, j);
            }
        });
        webView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return onSocialLongClick(host, webView, view);
            }
        });
        return webView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static boolean handleSocialNavigation(MainActivity host, WebView webView, String str) {
        if (str == null || str.isEmpty()) {
            return true;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (lowerCase.startsWith("http://") || lowerCase.startsWith("https://") || lowerCase.startsWith("about:") || lowerCase.startsWith("data:") || lowerCase.startsWith("blob:")) {
            return false;
        }
        if (lowerCase.startsWith("intent://")) {
            String intentFallbackUrl = SocialUrlUtil.intentFallbackUrl(str);
            if (intentFallbackUrl == null || !NetUtil.isHttpUrl(intentFallbackUrl)) {
                host.toast("Continuando aqui dentro do app. Para logar, use \"Continuar com o email\" e sua senha da rede.");
            } else {
                webView.loadUrl(intentFallbackUrl);
            }
            return true;
        }
        if (lowerCase.startsWith("market:") || lowerCase.contains("play.google.com/store")) {
            host.toast("Você não precisa baixar outro aplicativo: entre com email e senha aqui dentro do VICTOR CRIA.");
            return true;
        }
        String deepLinkToWeb = SocialUrlUtil.deepLinkToWeb(str);
        if (deepLinkToWeb != null) {
            webView.loadUrl(deepLinkToWeb);
            return true;
        }
        if (!lowerCase.startsWith("tel:") && !lowerCase.startsWith("mailto:") && !lowerCase.startsWith("sms:") && !lowerCase.startsWith("smsto:") && !lowerCase.startsWith("geo:")) {
            host.toast("Esse link tentou abrir outro aplicativo. Você continua aqui dentro — para logar, use email e senha da rede.");
            return true;
        }
        try {
            host.startActivity(new Intent("android.intent.action.VIEW", Uri.parse(str)));
        } catch (Exception unused) {
            host.toast("Não consegui abrir esse link fora do app.");
        }
        return true;
    }

    static WebChromeClient socialWebChromeClient(MainActivity host, boolean z) {
        return socialWebChromeClient(host, z, null);
    }

    static WebChromeClient socialWebChromeClient(MainActivity host,
                                                 boolean z, SocialTab tab) {
        return new SocialChromeClient(host, z, tab);
    }

    static WebViewClient socialWebViewClient(MainActivity host, final boolean z) {
        return socialWebViewClient(host, z, null);
    }

    static WebViewClient socialWebViewClient(MainActivity host, final boolean z, final SocialTab tab) {
        return new WebViewClient() { // from class: com.victor.victorcria.MainActivity.12
            @Override // android.webkit.WebViewClient
            public void onPageFinished(WebView webView, String str) {
                // login: nada de CSS cosmético escondendo campo nem
                // grade densa rearranjando o formulário
                checkPasswordField(webView, str);
                if (!isAuthOrPasswordPage(webView, str)) {
                    try {
                        webView.evaluateJavascript(AdBlock.COSMETIC_JS, null);
                    } catch (Exception ignored) { }
                }
                if (z) {
                    PopupFrame frame = frameFor(webView);
                    if (frame != null) frame.url = str == null ? "" : str;
                    if (webView == host.socialPopupWebView) {
                        host.socialPopupUrl = str == null ? "" : str;
                        updateSocialPopupTitle(host, str, webView.getTitle());
                        int denseColumnsFor = denseColumnsFor(host, str);
                        if (!isAuthOrPasswordPage(webView, str) && denseColumnsFor > 2 && !host.denseCssFailedDomains.contains(UrlUtil.denseDomainKey(str))) {
                            applyDenseGridCss(host, denseColumnsFor);
                        }
                    }
                } else {
                    boolean isActiveTab = tab == null
                            || tab == host.activeSocialTab;
                    // página desta aba fica salva NELA, mesmo se o usuário
                    // já trocou para outro site (sem sobrescrever o outro);
                    // sem gravar rolagem: ela ainda vai ser restaurada
                    if (tab != null) host.rememberSocialTab(tab, false);
                    if (!isActiveTab) {
                        clearTabLoading(host, tab, webView);
                        try { CookieManager.getInstance().flush(); } catch (Exception ignored) { }
                        return;
                    }
                    if (host.socialWebProgress != null) {
                        host.socialWebProgress.setVisibility(8);
                    }
                    updateSocialChrome(host, str, webView.getTitle());
                    refreshDenseButton(host);
                    int denseColumnsFor2 = denseColumnsFor(host, str);
                    if (!isAuthOrPasswordPage(webView, str) && denseColumnsFor2 > 2 && host.socialPopupWebView == null && !host.denseCssFailedDomains.contains(UrlUtil.denseDomainKey(str))) {
                        // grade ANTES de restaurar: o CSS muda a altura e o
                        // mesmo y passaria a ser outro conteúdo (salto)
                        applyDenseGridCss(host, denseColumnsFor2);
                    }
                    int savedScroll = host.savedSocialScroll(tab, str);
                    if (savedScroll > SocialScrollGuard.TOP_PX) {
                        final String forUrl = str;
                        // lista infinita/virtualizada cresce aos
                        // poucos: tentativas espaçadas até assentar,
                        // gravação suprimida enquanto isso (clamp
                        // não vira posição), toque dele cancela
                        scheduleScrollRestore(host, tab, webView,
                                str, savedScroll);
                        webView.postDelayed(() -> {
                            if (forUrl.equals(webView.getUrl())) {
                                clearTabLoading(host, tab, webView);
                                host.rememberSocialTab(tab);
                            }
                        }, 3400L);
                    } else {
                        clearTabLoading(host, tab, webView);
                    }
                    // baixar imagens pedido ao compartilhar o
                    // link: coleta quando a pagina dele assenta
                    // (login espera: nao coleta no formulario)
                    if (ShareOptions.pendingCollectMatches(
                                    host.pendingShareCollectUrl, str)
                            && !isAuthOrPasswordPage(webView, str)) {
                        host.pendingShareCollectUrl = "";
                        webView.postDelayed(
                                () -> collectImagesFromPage(host),
                                1200L);
                    }
                }
                try {
                    CookieManager.getInstance().flush();
                } catch (Exception unused) {
                }
            }

            @Override // android.webkit.WebViewClient
            public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
                if (!z) LOADING_URL.put(webView, str == null ? "" : str);
                checkPasswordField(webView, str);
                if (!z && tab != null && tab != host.activeSocialTab) {
                    tab.loading = true;
                    return;
                }
                if (!z && tab != null) tab.loading = true;
                if (!z && host.scrollCollectActive) {
                    // navegar/recarregar/voltar mata o intervalo JS da página
                    // antiga: sem cancelar, o estado ficava preso e a grade
                    // abria depois com imagens da página errada
                    cancelScrollCollect(host, false);
                }
                if (!z) host.socialMainLoading = true;
                if (!z && host.socialWebProgress != null) {
                    host.socialWebProgress.setVisibility(0);
                }
                // CSS cosmético + grade densa já no início (ambos
                // idempotentes; onPageFinished reforça): sem isto a
                // página nascia bagunçada e se rearranjava no fim
                if (!isAuthOrPasswordPage(webView, str)) {
                    try {
                        webView.evaluateJavascript(AdBlock.COSMETIC_JS, null);
                        int denseCols = denseColumnsFor(host, str);
                        if (denseCols > 2
                                && (z || host.socialPopupWebView == null)
                                && !host.denseCssFailedDomains.contains(
                                        UrlUtil.denseDomainKey(str))) {
                            DenseGridCss.apply(webView, denseCols);
                        }
                    } catch (Exception ignored) { }
                }
                if (!z) {
                    updateSocialChrome(host, str, webView.getTitle());
                    return;
                }
                PopupFrame frame = frameFor(webView);
                if (frame != null) frame.url = str == null ? "" : str;
                if (frame != null
                        && shouldAutoClosePopup(frame.fromGesture, str)) {
                    // popunder de anúncio sem gesto: fecha sozinho,
                    // sem tocar na página nem na rolagem guardada
                    webView.post(() -> {
                        if (frame == topFrame()) {
                            closeSocialPopup(host, false);
                        } else if (frameFor(webView) != null) {
                            destroyFrame(frame);
                            syncHostToTop(host);
                        }
                    });
                    return;
                }
                if (webView == host.socialPopupWebView) {
                    host.socialPopupUrl = str == null ? "" : str;
                    updateSocialPopupTitle(host, str, webView.getTitle());
                }
            }

            @Override // android.webkit.WebViewClient
            public void doUpdateVisitedHistory(WebView webView, String str, boolean z2) {
                checkPasswordField(webView, str);
                // URL trocou (SPA) durante o carregamento: loading
                // da página antiga não fica preso na nova
                if (!z && tab != null && tab.loading && str != null) {
                    String loadingUrl = LOADING_URL.get(webView);
                    if (loadingUrl != null && !loadingUrl.equals(str)) {
                        clearTabLoading(host, tab, webView);
                    }
                }
                // troca de tela SPA (pushState, ex.: Pinterest) nao dispara
                // host.onPageStarted: sem isto a leitura misturava duas pastas
                if (!z && tab == host.activeSocialTab && host.scrollCollectActive && str != null
                        && !str.equals(host.scrollCollectUrl)) {
                    cancelScrollCollect(host, false);
                }
                // voltar/avançar dentro do SPA (post -> perfil no
                // Instagram) não dispara onPageStarted: sem
                // restaurar aqui, ele caía no topo da grade mesmo
                // com a posição salva. Navegação nova não restaura
                if (!z && str != null) {
                    int histIndex = -1;
                    int histSize = 0;
                    try {
                        android.webkit.WebBackForwardList history =
                                webView.copyBackForwardList();
                        histIndex = history.getCurrentIndex();
                        histSize = history.getSize();
                    } catch (Exception ignored) { }
                    int[] prevHistory = HISTORY_STATE.get(webView);
                    boolean traversal = prevHistory != null
                            && SocialScrollGuard.isHistoryTraversal(
                                    prevHistory[0], prevHistory[1],
                                    histIndex, histSize);
                    HISTORY_STATE.put(webView,
                            new int[]{histIndex, histSize});
                    if (traversal && tab != null
                            && tab == host.activeSocialTab
                            && host.socialWebOpen) {
                        scheduleScrollRestore(host, tab, webView, str,
                                host.savedSocialScroll(tab, str));
                    }
                }
                // e sem isto o caminho SPA nunca era salvo: ao voltar, o
                // site reabria na página inicial em vez de onde parou.
                // Grava só na aba dona desta WebView.
                if (!z && tab != null && str != null && NetUtil.isHttpUrl(str)
                        && str.equals(webView.getUrl())) {
                    host.rememberSocialTab(tab, false);
                    if (tab == host.activeSocialTab) {
                        updateSocialChrome(host, str, webView.getTitle());
                    }
                }
            }

            @Override // android.webkit.WebViewClient
            public void onReceivedError(WebView webView, WebResourceRequest webResourceRequest, WebResourceError webResourceError) {
                if (webResourceRequest.isForMainFrame()) {
                    // erro do quadro principal destrava o loading,
                    // inclusive de aba inativa
                    if (!z) clearTabLoading(host, tab, webView);
                    if (!z && tab != null && tab != host.activeSocialTab)
                        return;
                    host.toast("Não consegui carregar a página. Confira a internet e toque em ⟳ para tentar de novo.");
                }
            }

            @Override // android.webkit.WebViewClient
            public boolean onRenderProcessGone(WebView webView,
                    android.webkit.RenderProcessGoneDetail detail) {
                // renderer morreu (OOM de pagina pesada): sem
                // isto o Android mata o processo inteiro e o
                // app cai com todas as abas. Recarrega a aba.
                try {
                    host.toast("A página travou e foi recarregada.");
                    webView.reload();
                } catch (Exception ignored) { }
                return true;
            }

            @Override // android.webkit.WebViewClient
            public void onReceivedSslError(WebView webView, SslErrorHandler sslErrorHandler, SslError sslError) {
                sslErrorHandler.cancel();
                if (!z) clearTabLoading(host, tab, webView);
                if (z || tab == null || tab == host.activeSocialTab) {
                    host.toast("A página apresentou um erro de segurança (SSL) e foi bloqueada.");
                }
            }

            @Override // android.webkit.WebViewClient
            public android.webkit.WebResourceResponse shouldInterceptRequest(
                    WebView webView, WebResourceRequest request) {
                try {
                    String requestUrl = request.getUrl().toString();
                    // login não perde script de captcha/SSO para o
                    // adblock: janela de auth (ou pedido de auth)
                    // passa inteiro
                    boolean authFlow = isAuthUrl(requestUrl)
                            || isAuthOrPasswordPage(webView,
                                    webView.getUrl());
                    if (!authFlow && AdBlock.shouldBlock(requestUrl,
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
                return handleSocialNavigation(host, webView, webResourceRequest.getUrl().toString());
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, String str) {
                return handleSocialNavigation(host, webView, str);
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void updateSocialChrome(MainActivity host, String str, String str2) {
        TextView textView = host.socialWebTitle;
        if (textView != null) {
            textView.setText((str2 == null || str2.trim().isEmpty()) ? host.socialWebName : str2.trim());
        }
        TextView textView2 = host.socialWebDomain;
        if (textView2 != null) {
            if (str == null) {
                str = host.socialWebHomeUrl;
            }
            textView2.setText(UrlUtil.domainOf(str));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void updateSocialPopupTitle(MainActivity host, String str, String str2) {
        if (host.socialPopupTitle == null) {
            return;
        }
        if (str == null) {
            str = "";
        }
        String domainOf = UrlUtil.domainOf(str);
        TextView textView = host.socialPopupTitle;
        if (domainOf.isEmpty()) {
            domainOf = "Janela do site";
        }
        textView.setText(domainOf);
    }

    /* renamed from: lambda$createSocialWebView$218$com-victor-victorcria-MainActivity, reason: not valid java name */
    private interface SocialDownloadWork {
        String run() throws Exception;
    }

    /** Download vindo do site: trava por link e conclusão sem
     *  arrancar o usuário da página/aba (ThemeStore.finishDownload
     *  só abre loja/diálogo no contexto da loja). */
    /** Pacote vindo do site so instala com confirmacao: pagina
     *  pode disparar download por JS sem clique do usuario. */
    private static void confirmSocialDownload(MainActivity host,
                                              String url, String title,
                                              SocialDownloadWork work) {
        holdPagePosition(host);
        String domain = UrlUtil.domainOf(url == null ? "" : url);
        host.themedDialog().setTitle(title)
                .setMessage("Baixar e instalar este pacote de "
                        + (domain.isEmpty() ? "um site" : domain)
                        + "? Ele entra validado, sem executar código.")
                .setPositiveButton("Baixar e instalar",
                        (d, w) -> runSocialDownload(
                                host, url, title, work))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static void runSocialDownload(MainActivity host, String url,
                                          String title,
                                          SocialDownloadWork work) {
        String key = "site:" + (url == null ? ""
                : url.toLowerCase(Locale.ROOT));
        if (!ThemeStore.beginDownload(host, key)) return;
        host.toast("Baixando e instalando…");
        try {
            host.ioPool.execute(() -> {
                String message;
                try {
                    message = work.run();
                } catch (Exception e) {
                    message = "Não instalei: " + (e.getMessage() == null
                            ? "download inválido" : e.getMessage())
                            + ". Nada foi alterado.";
                } finally {
                    ThemeStore.endDownload(key);
                }
                final String done = message;
                host.runOnUiThread(() ->
                        ThemeStore.finishDownload(host, title, done));
            });
        } catch (RuntimeException e) {
            ThemeStore.endDownload(key);
            host.toast("Não consegui iniciar o download agora.");
        }
    }

    static /* synthetic */ void onSocialDownload(MainActivity host, String str, String str2, String str3, String str4, long j) {
        // mascote baixado (.vcmascote ou GIF transparente de site de
        // stickers) cai no fluxo isolado do "+ mascotes", validado
        // igual; página congelada e imagem/grade intocadas abaixo
        if (MascotPack.looksLikeMascotDownload(str, str4)) {
            confirmSocialDownload(host, str, "Mascote",
                    () -> InstalledMascotPacks
                            .downloadAndInstall(host, str, str4));
            return;
        }
        // fundo gerado por IA (.vcfundo/geracao-ia) cai na pasta
        // GERAÇÃO POR IA, validado; página/imagem/grade intocadas
        if (AiBackgrounds.looksLikeAiBackgroundDownload(str, str4)) {
            confirmSocialDownload(host, str, "Fundo por IA",
                    () -> InstalledAiBackgrounds
                            .downloadAndInstall(host, str));
            return;
        }
        // pacote de ícones baixado (.vcicones) cai no fluxo isolado
        // do "+ ícones", validado igual ao seletor do celular. Só o
        // download é desviado: a página fica congelada onde parou,
        // sem recarregar, e imagem/grade seguem intocadas abaixo
        if (InstalledIconPacks.looksLikeIconDownload(str, str3, str4)) {
            confirmSocialDownload(host, str, "Ícones do link",
                    () -> InstalledIconPacks
                            .downloadAndInstall(host, str, str3));
            return;
        }
        // fonte/tema baixado (ex.: Google Fonts) cai no fluxo de
        // instalar do "+ fontes", validado igual ao seletor do celular
        // (ZIP com icones.json dentro delega aos ícones lá dentro)
        if (InstalledThemes.looksLikeThemeDownload(str, str3, str4)) {
            confirmSocialDownload(host, str, "Fontes e temas do link",
                    () -> InstalledThemes
                            .downloadAndInstall(host, str, str3));
            return;
        }
        NetUtil.WebImage webImageFromUrl;
        if (!NetUtil.isHttpUrl(str) || ((!NetUtil.isDirectImageUrl(str) && (str4 == null || !str4.startsWith("image/"))) || (webImageFromUrl = NetUtil.webImageFromUrl(str)) == null)) {
            host.toast("Download ignorado: não é uma imagem. Você continua aqui dentro do app.");
        } else {
            host.askFolderAndDownload(Collections.singletonList(webImageFromUrl), host.socialWebName);
        }
    }

    /* renamed from: lambda$createSocialWebView$219$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void onSocialImageChoice(MainActivity host, NetUtil.WebImage webImage, String str, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            host.askFolderAndDownload(Collections.singletonList(webImage), host.socialWebName);
        } else {
            host.copyToClipboard("Imagem", str);
        }
    }

    /* renamed from: lambda$createSocialWebView$220$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ boolean onSocialLongClick(MainActivity host, WebView webView, View view) {
        final NetUtil.WebImage webImageFromUrl;
        WebView.HitTestResult hitTestResult = webView.getHitTestResult();
        int type = hitTestResult.getType();
        final String extra = hitTestResult.getExtra();
        if ((type != 5 && type != 8) || extra == null || !NetUtil.isHttpUrl(extra) || (webImageFromUrl = NetUtil.webImageFromUrl(extra)) == null) {
            return false;
        }
        holdPagePosition(host);
        host.themedDialog().setTitle("Imagem da página").setItems(new String[]{"⬇  Baixar para uma pasta do app", "Copiar link da imagem"}, new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                onSocialImageChoice(host, webImageFromUrl, extra, dialogInterface, i);
            }
        }).show();
        return true;
    }

    /* renamed from: lambda$scheduleDenseVerify$234$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void denseVerify(MainActivity host, final int i, final int i2, final WebView webView, final String str, final String expectedUrl) {
        // geração + mesma WebView + mesma URL + mesmo domínio:
        // verify de página antiga não age na página atual
        if (i == host.denseVerifyGeneration && host.socialWebOpen
                && activeSocialWebView(host) == webView
                && expectedUrl != null
                && expectedUrl.equals(webView.getUrl())
                && str != null
                && str.equals(UrlUtil.denseDomainKey(webView.getUrl()))
                && denseColumnsFor(host, currentSocialUrl(host)) == i2) {
            webView.evaluateJavascript("(function(){try{var cards=document.querySelectorAll('.vc-pin');var lefts={};var total=0;for(var i=0;i<cards.length;i++){var r=cards[i].getBoundingClientRect();if(r.width<10)continue;total++;if(r.top<window.innerHeight*2&&r.bottom>0)lefts[Math.round(r.left/12)]=1;}var large=0;var imgs=document.images;for(var j=0;j<imgs.length;j++){if(imgs[j].naturalWidth>=200&&imgs[j].clientWidth>=40)large++;}return Object.keys(lefts).length+','+total+','+large;}catch(e){return '0,0,0';}})();", new ValueCallback() {
                @Override // android.webkit.ValueCallback
                public final void onReceiveValue(Object obj) {
                    denseVerifyResult(host, i2, i, str, (String) obj,
                            webView, expectedUrl);
                }
            });
        }
    }

    /* renamed from: lambda$scheduleDenseVerify$233$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void denseVerifyResult(MainActivity host, int i, int i2, String str, String str2, WebView webView, String expectedUrl) {
        if (i2 != host.denseVerifyGeneration || !host.socialWebOpen
                || activeSocialWebView(host) != webView
                || expectedUrl == null
                || !expectedUrl.equals(webView.getUrl())
                || str == null
                || !str.equals(UrlUtil.denseDomainKey(webView.getUrl()))) {
            return;
        }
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
        int i3 = i <= MainActivity.TAB_LESSONS ? i : i - 1;
        if ((parseInt2 >= 12 || parseInt3 >= 12) && parseInt < i3 && i2 == host.denseVerifyGeneration && host.socialWebOpen) {
            host.denseCssFailedDomains.add(str);
            removeDenseGridCss(host);
            host.toast("A grade na página não pegou aqui — abrindo a grade do app.");
            openDenseNativeGrid(host, i);
        }
    }

    /* renamed from: com.victor.victorcria.MainActivity$13, reason: invalid class host.name */
    static final class SocialChromeClient extends WebChromeClient {
        private final MainActivity host;
        private final SocialTab tab;
        final /* synthetic */ boolean val$popup;

        SocialChromeClient(MainActivity host, boolean z, SocialTab tab) {
            this.host = host;
            val$popup = z;
            this.tab = tab;
        }

        @Override // android.webkit.WebChromeClient
        public void onReceivedIcon(WebView webView, Bitmap icon) {
            // favicon real entregue pela própria página: guarda no
            // cache do site salvo, sem filtro — só não sobrescreve o
            // ícone do site com o de outro domínio navegado depois;
            // encurtador (pin.it) aceita o ícone do domínio final
            // (pinterest.com) sob a identidade do site salvo
            if (val$popup || icon == null) return;
            String siteUrl = tab != null && tab.link != null
                    ? tab.link.url
                    : tab != null ? tab.homeUrl : host.socialWebHomeUrl;
            String pageUrl = webView.getUrl();
            if (siteUrl == null || pageUrl == null) return;
            if (!SiteFavicon.receivedIconAccepted(siteUrl, pageUrl)) return;
            SiteFavicons.saveReceived(host, siteUrl, icon);
        }

        @Override // android.webkit.WebChromeClient
        public void onCloseWindow(WebView webView) {
            PopupFrame frame = frameFor(webView);
            if (frame == null) {
                return;
            }
            if (frame != topFrame()) {
                // janela de baixo se fechou (window.close do opener):
                // sai da pilha sem tocar na de cima nem na principal
                destroyFrame(frame);
                syncHostToTop(host);
                return;
            }
            // só recarrega a principal se foi janela de login/auth;
            // janela de imagem do mesmo site não zera a rolagem
            closeSocialPopup(host, shouldReloadAfterPopup(host));
        }

        @Override // android.webkit.WebChromeClient
        public boolean onCreateWindow(WebView webView, boolean z, boolean z2, Message message) {
            // com e sem gesto: login assíncrono chama window.open
            // depois de fetch/timer (sem gesto) e antes era recusado
            // (login travado). Popunder de anúncio sem gesto fecha
            // sozinho ao navegar (shouldAutoClosePopup).
            cleanForeignPopups(host);
            if (POPUP_STACK.size() >= 4) {
                // teto da pilha: recusa a nova janela, nunca
                // sequestra/reusa a janela do topo
                host.toast("Muitas janelas abertas. Feche uma para continuar.");
                return false;
            }
            cancelScrollCollect(host, true);
            WebView createSocialWebView = createSocialWebView(host, true);
            showSocialPopup(host, createSocialWebView, z2);
            ((WebView.WebViewTransport) message.obj).setWebView(createSocialWebView);
            message.sendToTarget();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsAlert(WebView webView, String str, String str2, final JsResult jsResult) {
            host.themedDialog().setTitle(UrlUtil.domainOf(str)).setMessage(str2).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda3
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
            host.themedDialog().setTitle(UrlUtil.domainOf(str)).setMessage(str2).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda0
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
            final EditText editText = new EditText(host);
            if (str3 == null) {
                str3 = "";
            }
            editText.setText(str3);
            host.themedDialog().setTitle(UrlUtil.domainOf(str)).setMessage(str2).setView(editText).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$13$$ExternalSyntheticLambda5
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
            if (val$popup || webView != host.socialWebView
                    || host.socialWebProgress == null) {
                return;
            }
            host.socialWebProgress.setProgress(i);
            host.socialWebProgress.setVisibility(i >= 100 ? 8 : 0);
        }

        @Override // android.webkit.WebChromeClient
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> valueCallback, WebChromeClient.FileChooserParams fileChooserParams) {
            if (host.webFileCallback != null) {
                host.webFileCallback.onReceiveValue(null);
            }
            host.webFileCallback = valueCallback;
            Intent intent = new Intent("android.intent.action.GET_CONTENT");
            intent.addCategory("android.intent.category.OPENABLE");
            intent.setType("*/*");
            String[] acceptTypes = fileChooserParams.getAcceptTypes();
            if (acceptTypes != null && acceptTypes.length == 1 && !acceptTypes[0].isEmpty() && acceptTypes[0].contains("/") && !acceptTypes[0].contains(",")) {
                intent.setType(acceptTypes[0]);
            }
            intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", fileChooserParams.getMode() == 1);
            try {
                host.startActivityForResult(intent, MainActivity.REQ_WEB_FILE_CHOOSER);
            } catch (Exception unused) {
                host.webFileCallback = null;
                valueCallback.onReceiveValue(null);
                host.toast("Nenhum seletor de arquivos encontrado.");
            }
            return true;
        }
    }

    static void collectImagesFromPage(MainActivity host) {
        collectImagesFromPage(host, 0);
    }

    static void collectImagesFromPageNow(MainActivity host, int i) {
        collectImagesFromPageInner(host, i);
    }

    static void collectImagesFromPage(MainActivity host, int i) {
        // Site de ícones: os desenhos são ícones (a coleta os ignora
        // e dizia "nenhuma imagem"). Orienta para o conjunto pronto
        // mapeado por função, sem tocar página/posição; quem quiser
        // imagens mesmo assim segue pelo botão neutro.
        if (IconCatalog.isIconSiteUrl(currentSocialUrl(host))) {
            host.themedDialog().setTitle("Site de ícones")
                    .setMessage("Aqui os desenhos são ícones, não "
                            + "imagens para a pasta. Para usar este "
                            + "estilo no app, baixe o conjunto pronto: "
                            + "só os ícones relacionados às funções, "
                            + "num toque, sem nada manual.")
                    .setPositiveButton("Baixar conjunto pronto",
                            (d, w) -> {
                                if (i != 0) {
                                    host.denseGridWanted = false;
                                    restoreDenseOrigin(host);
                                }
                                ThemeStore.showCatalogSets(host,
                                        () -> { });
                            })
                    .setNeutralButton("Baixar imagens mesmo assim",
                            (d, w) -> collectImagesFromPageForce(host, i))
                    .setNegativeButton("Cancelar", (d, w) -> {
                        if (i != 0) {
                            host.denseGridWanted = false;
                            restoreDenseOrigin(host);
                        }
                    })
                    .show();
            return;
        }
        collectImagesFromPageForce(host, i);
    }

    private static void collectImagesFromPageForce(MainActivity host, int i) {
        if (host.scrollCollectActive) {
            // Tocar no ⬇ de novo no meio da leitura reiniciava do zero e
            // apagava tudo que já tinha sido acumulado.
            host.toast("Já estou lendo a pasta… toque no 🚫 pra parar e abrir o que já foi lido.");
            return;
        }
        if (host.collectPending) {
            host.toast("Já estou coletando as imagens…");
            return;
        }
        WebView activeSocialWebView = activeSocialWebView(host);
        if (activeSocialWebView == null) {
            return;
        }
        if (!host.isOnline()) {
            host.toast("Sem internet agora. As imagens já baixadas seguem offline.");
            if (i != 0) {
                host.denseGridLoading = false;
                updateDenseLoadMoreButton(host);
                if (host.denseGridDialog == null
                        || !host.denseGridDialog.isShowing()) {
                    host.denseGridWanted = false;
                    restoreDenseOrigin(host);
                }
                return;
            }
            return;
        }
        host.collectMode = i;
        if (i == 0) {
            host.toast("Carregando todas as fotos da pasta…");
            // Leitura da pasta inteira: acumula cada imagem que passa pela tela
            // (o Pinterest descarta as de cima ao rolar). Passos menores e espera
            // longa no fim, porque ele entrega o restante sob demanda; parar no
            // primeiro "fim" aparente cortava a pasta (268 de 361 no teste).
            // __vcSeen nasce vazio a cada leitura para nao misturar pastas.
            final int scrollGen = ++host.scrollCollectGeneration;
            host.scrollCollectActive = true;
            host.scrollCollectUrl = activeSocialWebView.getUrl() == null ? "" : activeSocialWebView.getUrl();
            // posição exata em Java, antes de a leitura rolar: ela
            // é a origem que o picker/download congelam depois,
            // mesmo se a página virtualizada derivar no retorno
            stopActiveScrollGuard(host);
            collectOriginView = new java.lang.ref.WeakReference<>(
                    activeSocialWebView);
            collectOriginUrl = activeSocialWebView.getUrl();
            collectOriginX = activeSocialWebView.getScrollX();
            collectOriginY = SocialScrollGuard.captureKeepY(
                    activeSocialWebView.getScrollY(),
                    host.savedSocialScroll(host.activeSocialTab,
                            collectOriginUrl));
            if (collectOriginY > 0 && collectOriginUrl != null
                    && activeSocialWebView == host.socialWebView) {
                host.socialScrollByUrl.put(SocialUrlUtil
                        .socialScrollKey(host.activeSocialTab,
                                collectOriginUrl), collectOriginY);
            }
            SCROLL_COLLECT_START.put(activeSocialWebView, new int[]{
                    collectOriginX, collectOriginY});
            String token;
            synchronized (SocialBrowser.class) {
                scrollCollectToken = newToken();
                token = scrollCollectToken;
            }
            showScrollStopButton(host);
            activeSocialWebView.evaluateJavascript(
                SocialCollectScripts.SCROLL_COLLECT_JS.replace(
                        "VictorCriaImages.onScrollDone()",
                        "VictorCriaImages.onScrollDone('" + token + "')"),
                null);
            // Rede de seguranca so se a pagina nunca avisar que terminou; com a
            // trava de geracao ela nao reabre a janela depois da leitura normal.
            activeSocialWebView.postDelayed(() -> {
                if (host.scrollCollectActive && host.scrollCollectGeneration == scrollGen) {
                    host.scrollCollectActive = false;
                    synchronized (SocialBrowser.class) {
                        scrollCollectToken = null;
                    }
                    activeSocialWebView.evaluateJavascript(
                        SocialCollectScripts.STOP_AND_GRAB_JS,
                        value -> {
                            restoreScrollCollectStart(host);
                            collectImagesFromPageNow(host, i);
                        });
                }
            }, 300000L);
            return;
        }
        collectImagesFromPageInner(host, i);
    }

    static void showScrollStopButton(MainActivity host) {
        hideScrollStopButton(host);
        Button stop = host.chip("🚫", false);
        host.applyAppIcon(stop, "🚫", 38, 0xFFFFFFFF); // glifo solto sobre a página: escuro, sem caixa branca
        stop.setTextSize(22.0f);
        stop.setTextColor(-16777216);
        stop.setAllCaps(false);
        stop.setBackground(UiChrome.buttonBg(null, Design.TILE_RADIUS_DP, false, false));
        // 🚫 da leitura acima de mascote/mini player/transição
        stop.setElevation(host.dp(20));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(host.dp(54), host.dp(54),
                android.view.Gravity.BOTTOM | android.view.Gravity.END);
        lp.setMargins(0, 0, host.dp(12), host.dp(144));
        stop.setLayoutParams(lp);
        stop.setOnClickListener(v -> {
            host.scrollCollectActive = false;
            host.scrollCollectGeneration++;
            synchronized (SocialBrowser.class) {
                scrollCollectToken = null;
            }
            hideScrollStopButton(host);
            host.toast("Leitura interrompida. Abrindo o que já foi lido…");
            WebView wv = activeSocialWebView(host);
            if (wv != null) {
                // Última coleta do que está na tela e volta pra onde o
                // usuário estava antes da leitura (antes a página ficava
                // parada lá embaixo, onde a leitura foi interrompida).
                wv.evaluateJavascript(SocialCollectScripts.STOP_AND_GRAB_JS,
                        value -> {
                            restoreScrollCollectStart(host);
                            collectImagesFromPageNow(host, 0);
                        });
            } else {
                restoreScrollCollectStart(host);
                collectImagesFromPageNow(host, 0);
            }
        });
        host.scrollStopButton = stop;
        host.root.addView(stop);
    }

    static void cancelScrollCollect(MainActivity host, boolean restoreScroll) {
        clearCollectOrigin();
        host.collectPending = false;
        host.collectMode = 0;
        host.denseGridLoading = false;
        invalidateCollectTokens();
        // restauração síncrona em Java ANTES de qualquer remember/
        // captura/fechamento de quem chamou
        if (restoreScroll) restoreScrollCollectStart(host);
        else SCROLL_COLLECT_START.clear();
        if (!host.scrollCollectActive && host.scrollStopButton == null) return;
        host.scrollCollectActive = false;
        host.scrollCollectGeneration++;
        hideScrollStopButton(host);
        String js = "if(window.__vcIv){clearInterval(window.__vcIv);window.__vcIv=null;}"
                + "window.__vcSeen={};"
                + (restoreScroll ? "window.scrollTo(0,window.__vcStartY||0);" : "");
        if (host.socialWebView != null) {
            try { host.socialWebView.evaluateJavascript(js, null); } catch (Exception ignored) { }
        }
        if (host.socialPopupWebView != null && host.socialPopupWebView != host.socialWebView) {
            try { host.socialPopupWebView.evaluateJavascript(js, null); } catch (Exception ignored) { }
        }
    }

    static void hideScrollStopButton(MainActivity host) {
        if (host.scrollStopButton != null && host.scrollStopButton.getParent() instanceof ViewGroup) {
            ((ViewGroup) host.scrollStopButton.getParent()).removeView(host.scrollStopButton);
        }
        host.scrollStopButton = null;
    }

    static void collectImagesFromPageInner(MainActivity host, int i) {
        hideScrollStopButton(host);
        WebView activeSocialWebView = activeSocialWebView(host);
        if (activeSocialWebView == null) return;
        int i2 = host.collectGeneration + 1;
        host.collectGeneration = i2;
        host.collectPending = true;
        String token;
        synchronized (SocialBrowser.class) {
            collectToken = newToken();
            token = collectToken;
        }
        activeSocialWebView.evaluateJavascript(("(function(){try{var out=[];var cutY=1e9;var heads=document.querySelectorAll('h1,h2,h3,h4');for(var h=0;h<heads.length;h++){var t=(heads[h].textContent||'').trim().toLowerCase();if(t.length<60&&(/related|relacionad|you may also|more like|recomendad|suggested|sugerid/.test(t))){var r=heads[h].getBoundingClientRect();var yy=r.top+window.scrollY;if(yy>200&&yy<cutY)cutY=yy;}}function badEl(el,url){var rect=el.getBoundingClientRect();if(rect.top+window.scrollY>=cutY)return true;var blob=(url+' '+(el.alt||'')+' '+(el.className||'')).toLowerCase();if(/\\blive\\b|\\bads?\\b|advert|banner|promo|sponsored|patrocinad/.test(blob))return true;var a=el.closest?el.closest('a'):null;if(a&&a.href){try{var base=function(x){var q=x.split('.');return q.slice(-2).join('.');};if(base(new URL(a.href).hostname)!==base(location.hostname))return true;}catch(e){}}return false;}function abs(u){try{return new URL(u,document.baseURI).href}catch(e){return u||''}}function srcset(s){var r=[];if(!s)return r;var parts=s.split(',');for(var i=0;i<parts.length;i++){var bits=parts[i].trim().split(/\\s+/);if(bits[0]){var w=0;if(bits[1]&&bits[1].slice(-1)=='w')w=parseInt(bits[1])||0;else if(bits[1]&&bits[1].slice(-1)=='x')w=Math.round((parseFloat(bits[1])||0)*1000);r.push({u:abs(bits[0]),w:w});}}return r;}var imgs=document.images;for(var i=0;i<imgs.length;i++){var im=imgs[i];if(badEl(im,im.currentSrc||im.src||''))continue;var urls=[];if(im.currentSrc)urls.push({u:abs(im.currentSrc),w:im.naturalWidth||0});if(im.src)urls.push({u:abs(im.src),w:0});urls=urls.concat(srcset(im.getAttribute('srcset')));urls=urls.concat(srcset(im.getAttribute('data-srcset')));var full=['data-full','data-full-src','data-large','data-hires','data-zoom','data-zoom-src','data-original','data-image','data-big'];for(var j=0;j<full.length;j++){var fv=im.getAttribute(full[j]);if(fv)urls.push({u:abs(fv),w:90000});}var lazy=['data-src','data-lazy-src','data-thumb-src'];for(var j=0;j<lazy.length;j++){var v=im.getAttribute(lazy[j]);if(v)urls.push({u:abs(v),w:0});}var pic=im.closest?im.closest('picture'):null;if(pic){var sources=pic.querySelectorAll('source');for(var k=0;k<sources.length;k++)urls=urls.concat(srcset(sources[k].getAttribute('srcset')));}var anchor=im.closest?im.closest('a'):null;if(anchor&&/\\.(jpe?g|png|webp|gif|avif)(\\?|#|$)/i.test(anchor.href))urls.push({u:anchor.href,w:100000});out.push({urls:urls,w:im.naturalWidth||0,h:im.naturalHeight||0,dw:im.clientWidth||0,dh:im.clientHeight||0,alt:im.alt||'',href:anchor?anchor.href:''});}var videos=document.querySelectorAll('video[poster]');for(var i=0;i<videos.length;i++){var vd=videos[i];if(badEl(vd,vd.poster||''))continue;out.push({urls:[{u:abs(vd.poster),w:vd.videoWidth||0}],w:vd.videoWidth||0,h:vd.videoHeight||0,dw:vd.clientWidth||0,dh:vd.clientHeight||0,alt:''});}var els=document.querySelectorAll('div,a,span,section,article,li');var scanned=0;for(var i=0;i<els.length&&scanned<4000;i++){scanned++;var el=els[i];var rect=el.getBoundingClientRect();if(rect.width<80||rect.height<80)continue;var bg=getComputedStyle(el).backgroundImage;if(!bg||bg.indexOf('url(')<0)continue;if(badEl(el,bg))continue;var m=bg.match(/url\\([\"']?([^\"')]+)[\"']?\\)/);if(m)out.push({urls:[{u:abs(m[1]),w:0}],w:0,h:0,dw:Math.round(rect.width),dh:Math.round(rect.height),alt:'',href:el.tagName=='A'?el.href:''});}if(window.__vcSeen){for(var su in window.__vcSeen){out.push({urls:[{u:su,w:0}],w:0,h:0,dw:200,dh:200,alt:'',href:''});}}window.__vcSeen={};VictorCriaImages.onImages(JSON.stringify(out),'__VC_TOKEN__');}catch(e){window.__vcSeen={};VictorCriaImages.onImages('[]','__VC_TOKEN__');}})();").replace("__VC_TOKEN__", token), null);
        activeSocialWebView.postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                collectTimeout(host, i2);
            }
        }, 6000L);
    }

    /* renamed from: lambda$collectImagesFromPage$246$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void collectTimeout(MainActivity host, int i) {
        if (i == host.collectGeneration && host.collectPending) {
            host.collectPending = false;
            synchronized (SocialBrowser.class) {
                collectToken = null;
            }
            if (host.collectMode != 0) {
                host.collectMode = 0;
                host.denseGridLoading = false;
                updateDenseLoadMoreButton(host);
                if (host.denseGridDialog == null
                        || !host.denseGridDialog.isShowing()) {
                    host.denseGridWanted = false;
                    restoreDenseOrigin(host);
                }
            } else {
                holdPagePosition(host);
                clearCollectOrigin();
            }
            if (host.socialWebOpen) host.toast("A página não respondeu à coleta. Role para carregar as imagens e tente de novo.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void onDenseImagesCollected(MainActivity host, List<NetUtil.WebImage> list, boolean z) {
        int i = 0;
        host.denseGridLoading = false;
        if (!host.denseGridWanted) return; // fechou enquanto coletava: não reabre
        updateDenseLoadMoreButton(host);
        HashSet hashSet = new HashSet();
        Iterator<NetUtil.WebImage> it = host.denseGridImages.iterator();
        while (it.hasNext()) {
            hashSet.add(it.next().sourceKey);
        }
        for (NetUtil.WebImage webImage : list) {
            if (hashSet.add(webImage.sourceKey)) {
                host.denseGridImages.add(webImage);
                i++;
            }
        }
        AlertDialog alertDialog = host.denseGridDialog;
        if (alertDialog == null || !alertDialog.isShowing()) {
            if (host.denseGridImages.isEmpty()) {
                host.denseGridWanted = false;
                restoreDenseOrigin(host);
                host.themedDialog().setTitle("Nenhuma imagem nesta tela").setMessage("Não achei imagens aproveitáveis já carregadas aqui. Role a página para carregar as imagens, abra a pasta/perfil e tente a grade de novo.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
                return;
            } else {
                showDenseNativeGrid(host);
                return;
            }
        }
        BaseAdapter baseAdapter = host.denseGridAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateDenseHeader(host);
        if (z) {
            host.toast(i > 0 ? i + " imagens novas (" + host.denseGridImages.size() + " no total)" : "Nenhuma imagem nova por enquanto — role mais a página ou tente de novo.");
        }
    }

    static void openDenseNativeGrid(MainActivity host) {
        int denseColumnsFor = denseColumnsFor(host, currentSocialUrl(host));
        if (denseColumnsFor <= 2) {
            denseColumnsFor = MainActivity.TAB_PROFILE;
        }
        openDenseNativeGrid(host, denseColumnsFor);
    }

    static void openDenseNativeGrid(MainActivity host, int i) {
        host.denseGridWanted = true;
        host.denseGridColumns = i;
        AlertDialog alertDialog = host.denseGridDialog;
        if (alertDialog != null && alertDialog.isShowing()) {
            GridView gridView = host.denseGridView;
            if (gridView != null) {
                gridView.setNumColumns(i);
            }
            BaseAdapter baseAdapter = host.denseGridAdapter;
            if (baseAdapter != null) {
                baseAdapter.notifyDataSetChanged();
            }
            updateDenseHeader(host);
            return;
        }
        if (host.scrollCollectActive || host.collectPending) {
            host.denseGridWanted = false;
            host.toast("Espere a leitura terminar (ou toque no 🚫) para abrir a grade.");
            return;
        }
        if (!host.isOnline()) {
            host.denseGridWanted = false;
            host.toast("Sem internet agora. As imagens já baixadas seguem offline.");
            return;
        }
        // origem exata antes de carregar mais rolar a página
        // atrás da grade: fechar volta para cá, não para onde a
        // leitura parou lá embaixo
        WebView denseWebView = activeSocialWebView(host);
        stopActiveScrollGuard(host);
        denseOriginView = denseWebView == null ? null
                : new java.lang.ref.WeakReference<>(denseWebView);
        denseOriginUrl = denseWebView == null ? null
                : denseWebView.getUrl();
        denseOriginX = denseWebView == null ? 0
                : denseWebView.getScrollX();
        denseOriginY = denseWebView == null ? 0
                : SocialScrollGuard.captureKeepY(
                        denseWebView.getScrollY(),
                        host.savedSocialScroll(host.activeSocialTab,
                                denseOriginUrl));
        host.denseGridImages.clear();
        host.toast("Montando a grade de " + i + " colunas…");
        collectImagesFromPage(host, 1);
    }

    static void loadMoreDenseGrid(MainActivity host) {
        stopActiveScrollGuard(host);
        WebView activeSocialWebView = activeSocialWebView(host);
        if (host.denseGridLoading || activeSocialWebView == null) {
            return;
        }
        if (!host.isOnline()) {
            host.toast("Sem internet agora.");
            return;
        }
        host.denseGridLoading = true;
        updateDenseLoadMoreButton(host);
        activeSocialWebView.evaluateJavascript("window.scrollBy(0,Math.round(window.innerHeight*2.2));'ok'", null);
        activeSocialWebView.postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                loadMoreDenseGridCollect(host);
            }
        }, 1600L);
    }

    /* renamed from: lambda$loadMoreDenseGrid$242$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void loadMoreDenseGridCollect(MainActivity host) {
        AlertDialog alertDialog;
        if (host.socialWebOpen && (alertDialog = host.denseGridDialog) != null && alertDialog.isShowing()) {
            collectImagesFromPage(host, 2);
        } else {
            host.denseGridLoading = false;
            updateDenseLoadMoreButton(host);
        }
    }

    static void showDenseIndicator(MainActivity host, int i) {
        String str = null;
        if (host.denseIndicator == null) {
            TextView text = host.text("", 15.0f, Ui.TEXT, true);
            host.denseIndicator = text;
            text.setGravity(17);
            host.denseIndicator.setPadding(host.dp(18), host.dp(10), host.dp(18), host.dp(10));
            host.denseIndicator.setBackground(host.roundedBg(-433444299, 22));
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
            layoutParams.gravity = 49;
            layoutParams.topMargin = host.dp(84);
            host.root.addView(host.denseIndicator, layoutParams);
        }
        TextView textView = host.denseIndicator;
        if (i <= 2) {
            str = "2 colunas (normal)";
        } else {
            str = i + " colunas";
        }
        textView.setText(str);
        host.denseIndicator.setVisibility(0);
        host.denseIndicator.setAlpha(1.0f);
        host.denseIndicator.animate().cancel();
        Runnable runnable = host.denseIndicatorHide;
        if (runnable != null) {
            host.mainHandler.removeCallbacks(runnable);
        }
        Runnable runnable2 = new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                denseIndicatorFade(host);
            }
        };
        host.denseIndicatorHide = runnable2;
        host.mainHandler.postDelayed(runnable2, 900L);
    }

    /* renamed from: lambda$showDenseIndicator$231$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void denseIndicatorGone(MainActivity host) {
        TextView textView = host.denseIndicator;
        if (textView != null) {
            textView.setVisibility(8);
        }
    }

    /* renamed from: lambda$showDenseIndicator$232$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void denseIndicatorFade(MainActivity host) {
        TextView textView = host.denseIndicator;
        if (textView != null) {
            textView.animate().alpha(0.0f).setDuration(Motion.duration(Motion.WINDOW_FADE_BASE_MS, Motion.CAT_JANELAS)).withEndAction(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    denseIndicatorGone(host);
                }
            }).start();
        }
    }

    static void showDenseNativeGrid(MainActivity host) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        TextView text = host.text("", 17.0f, Ui.TEXT, true);
        host.denseGridHeader = text;
        linearLayout.addView(text);
        TextView text2 = host.text("Pinça muda as colunas. Toque para ver maior.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(MainActivity.TAB_LESSONS), 0, host.dp(8));
        linearLayout.addView(text2);
        GridView gridView = new ElasticGridView(host);
        host.denseGridView = gridView;
        gridView.setNumColumns(host.denseGridColumns);
        host.denseGridView.setHorizontalSpacing(0);
        host.denseGridView.setVerticalSpacing(0);
        host.denseGridView.setStretchMode(2);
        host.denseGridView.setVerticalScrollBarEnabled(true);
        host.denseGridView.setScrollbarFadingEnabled(false);
        host.denseGridView.setFastScrollEnabled(true);
        host.denseGridView.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout.addView(host.denseGridView);
        BaseAdapter baseAdapter = new BaseAdapter() { // from class: com.victor.victorcria.MainActivity.14
            @Override // android.widget.Adapter
            public int getCount() {
                return host.denseGridImages.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return i >= 0 && i < host.denseGridImages.size()
                        ? host.denseGridImages.get(i) : null;
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                ImageView imageView;
                if (view instanceof GradientImageView) {
                    imageView = (ImageView) view;
                } else {
                    imageView = new GradientImageView(host);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                }
                imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, MainActivity.TAB_PROFILE));
                // recorte no desenho, raio a cada bind (outline
                // falhava em vista reciclada: miniatura quadrada)
                ((GradientImageView) imageView).setCornerRadiusPx(
                        host.dp(Math.min(Appearance.radiusFor(10), 16)));
                imageView.setLayoutParams(new AbsListView.LayoutParams(-1, Math.max(host.dp(48), (host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) / host.denseGridColumns)));
                if (i >= 0 && i < host.denseGridImages.size()
                        && host.denseGridImages.get(i) != null) {
                    host.loadWebThumbInto(imageView, host.denseGridImages.get(i), host.denseGridColumns);
                } else {
                    imageView.setTag(null);
                    imageView.setImageBitmap(null);
                }
                return imageView;
            }
        };
        host.denseGridAdapter = baseAdapter;
        host.denseGridView.setAdapter((ListAdapter) baseAdapter);
        host.denseGridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                onDenseGridItemClick(host, i);
            }
        });
        host.denseGridView.setOnTouchListener(new DensePinchListener(host, new Supplier() {
            @Override // java.util.function.Supplier
            public final Object get() {
                return Integer.valueOf(host.denseGridColumns);
            }
        }, new Consumer() {
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                denseGridPinchColumns(host, (Integer) obj);
            }
        }));
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, host.dp(8), 0, 0);
        Button bigButton = host.bigButton("Fechar", false);
        linearLayout2.addView(bigButton, new LinearLayout.LayoutParams(0, host.dp(52), 1.0f));
        host.denseLoadMoreButton = host.bigButton("Carregar mais", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, host.dp(52), 1.3f);
        layoutParams.leftMargin = host.dp(8);
        host.denseLoadMoreButton.setLayoutParams(layoutParams);
        linearLayout2.addView(host.denseLoadMoreButton);
        Button bigButton2 = host.bigButton("⬇  Baixar", true);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, host.dp(52), 1.0f);
        layoutParams2.leftMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams2);
        linearLayout2.addView(bigButton2);
        linearLayout.addView(linearLayout2);
        updateDenseHeader(host);
        updateDenseLoadMoreButton(host);
        host.denseGridDialog = host.themedDialog().setView(linearLayout).create();
        bigButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                restoreDenseOrigin(host);
                host.denseGridDialog.dismiss();
            }
        });
        host.denseLoadMoreButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                loadMoreDenseGrid(host);
            }
        });
        bigButton2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                denseGridDownloadAll(host);
            }
        });
        host.denseGridDialog.setOnCancelListener(
                dialog -> restoreDenseOrigin(host));
        host.denseGridDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                denseGridDismissed(host);
            }
        });
        NotesDialog.showSmooth(host.denseGridDialog, -1,
                (int) (host.getResources().getDisplayMetrics().heightPixels * 0.94f),
                null);
    }

    /* renamed from: lambda$showDenseNativeGrid$237$com-victor-victorcria-MainActivity, reason: not valid java name */
    static /* synthetic */ void denseGridPinchColumns(MainActivity host, Integer num) {
        host.denseGridColumns = num.intValue();
        saveDenseColumns(host, UrlUtil.denseDomainKey(currentSocialUrl(host)), num.intValue());
        refreshDenseButton(host);
        GridView gridView = host.denseGridView;
        if (gridView != null) {
            gridView.setNumColumns(num.intValue());
        }
        BaseAdapter baseAdapter = host.denseGridAdapter;
        if (baseAdapter != null) {
            baseAdapter.notifyDataSetChanged();
        }
        updateDenseHeader(host);
        showDenseIndicator(host, num.intValue());
    }

    static void showDensePreview(MainActivity host, final NetUtil.WebImage webImage) {
        Button button;
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(16));
        ImageView imageView = new ImageView(host);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
        linearLayout.addView(imageView, new LinearLayout.LayoutParams(-1, (int) (host.getResources().getDisplayMetrics().heightPixels * 0.55f)));
        host.loadWebThumbIntoTarget(imageView, webImage, 900);
        if (webImage.alt != null && !webImage.alt.trim().isEmpty()) {
            TextView text = host.text(webImage.alt.trim(), 13.0f, Ui.TEXT_DIM, false);
            text.setPadding(0, host.dp(8), 0, 0);
            linearLayout.addView(text);
        }
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, host.dp(8), 0, 0);
        Button bigButton = host.bigButton("Fechar", false);
        linearLayout2.addView(bigButton, new LinearLayout.LayoutParams(0, host.dp(52), 1.0f));
        Button bigButton2 = host.bigButton("⬇  Baixar esta", true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, host.dp(52), 1.3f);
        layoutParams.leftMargin = host.dp(8);
        bigButton2.setLayoutParams(layoutParams);
        linearLayout2.addView(bigButton2);
        if (webImage.pageUrl == null || !NetUtil.isHttpUrl(webImage.pageUrl)) {
            button = null;
        } else {
            button = host.bigButton("Abrir pin", false);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, host.dp(52), 1.0f);
            layoutParams2.leftMargin = host.dp(8);
            button.setLayoutParams(layoutParams2);
            linearLayout2.addView(button);
        }
        linearLayout.addView(linearLayout2);
        final AlertDialog create = host.themedDialog().setView(linearLayout).create();
        bigButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                densePreviewDownload(host, create, webImage, view);
            }
        });
        if (button != null) {
            button.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    densePreviewOpenPin(host, create, webImage, view);
                }
            });
        }
        NotesDialog.showSmooth(create, -1, -2, null);
    }

    /* renamed from: lambda$showDensePreview$244$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void densePreviewDownload(MainActivity host, AlertDialog alertDialog, NetUtil.WebImage webImage, View view) {
        alertDialog.dismiss();
        host.askFolderAndDownload(Collections.singletonList(webImage), host.socialWebName);
    }

    /* renamed from: lambda$showDensePreview$245$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void densePreviewOpenPin(MainActivity host, AlertDialog alertDialog, NetUtil.WebImage webImage, View view) {
        // navegar para o post é intencional: a origem da grade
        // fica salva para o voltar restaurar, sem o fechamento da
        // grade puxar a página de volta por cima da navegação
        if (denseOriginY > 0 && denseOriginUrl != null) {
            host.socialScrollByUrl.put(SocialUrlUtil.socialScrollKey(
                    host.activeSocialTab, denseOriginUrl),
                    denseOriginY);
        }
        clearDenseOrigin();
        clearCollectOrigin();
        stopActiveScrollGuard(host);
        alertDialog.dismiss();
        AlertDialog alertDialog2 = host.denseGridDialog;
        if (alertDialog2 != null) {
            alertDialog2.dismiss();
        }
        WebView activeSocialWebView = activeSocialWebView(host);
        if (activeSocialWebView != null) {
            activeSocialWebView.loadUrl(webImage.pageUrl);
        }
    }

    static void updateDenseHeader(MainActivity host) {
        TextView textView = host.denseGridHeader;
        if (textView != null) {
            StringBuilder sb = new StringBuilder("▦  Grade de ");
            sb.append(host.denseGridColumns);
            sb.append(" colunas — ");
            sb.append(host.denseGridImages.size());
            sb.append(host.denseGridImages.size() == 1 ? " imagem" : " imagens");
            textView.setText(sb.toString());
        }
    }

    static void updateDenseLoadMoreButton(MainActivity host) {
        Button button = host.denseLoadMoreButton;
        if (button != null) {
            button.setEnabled(!host.denseGridLoading);
            host.denseLoadMoreButton.setAlpha(host.denseGridLoading ? 0.5f : 1.0f);
            host.denseLoadMoreButton.setText(host.denseGridLoading ? "Carregando…" : "Carregar mais");
        }
    }

    static void openSocialLink(MainActivity host, Store.SocialLink socialLink) {
        openSocialUrl(host, socialLink.name, socialLink.url, socialLink);
    }

    static void openSocialUrl(MainActivity host, String str, String str2) {
        openSocialUrl(host, str, str2, null);
    }

    static void openSocialUrl(MainActivity host, String str, String str2, Store.SocialLink socialLink) {
        // link salvo antigo em http é promovido (misto bloqueava)
        str2 = NetUtil.promoteHttps(str2);
        if (str == null || str.isEmpty()) {
            str = "Rede social";
        }
        // Aba própria por site/banco: só link SALVO usa o id como
        // identidade; banco de referência (link efêmero, id novo a cada
        // toque) usa a URL inicial, então reabre a mesma aba/caminho.
        boolean savedLink = socialLink != null
                && host.store.socialLinks.contains(socialLink);
        String key = savedLink ? SocialUrlUtil.socialTabKey(str2, socialLink)
                : "url:" + (str2 == null ? "" : str2);
        SocialTab existing = host.socialTabs.get(key);
        boolean liveTab = existing != null && existing.webView != null;
        if (!host.isOnline() && !liveTab) {
            host.themedDialog().setTitle("Sem internet").setMessage("Abrir as redes sociais precisa de internet. As imagens que você já baixou e o resto do app continuam funcionando offline.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
            return;
        }
        // aba viva reabre offline, exatamente onde parou, sem
        // recarregar; trocar de site cancela coleta em andamento:
        // a resposta da aba antiga não pode abrir a grade na nova
        cancelScrollCollect(host, false);
        stopActiveScrollGuard(host);
        clearDenseOrigin();
        rememberSocialPage(host);
        if (!host.socialWebOpen) {
            host.socialReturnTab = host.tab;
            host.socialReturnTopic = host.currentTopic;
            host.socialReturnBoardOpen = host.boardOpen;
        }
        host.socialWebName = str;
        host.socialWebOpen = true;
        host.tab = MainActivity.TAB_PROFILE;
        host.currentTopic = null;
        host.exitSelection();
        SocialTab tab = host.socialTabs.remove(key); // remove+put = mais recente
        if (tab == null) {
            tab = new SocialTab(key, str2, socialLink);
        } else {
            tab.homeUrl = str2;
            if (socialLink != null) tab.link = socialLink;
        }
        host.socialTabs.put(key, tab);
        // pausa a aba anterior sem destruir: ela continua onde estava
        if (host.activeSocialTab != null && host.activeSocialTab != tab) {
            host.rememberSocialTab(host.activeSocialTab);
            if (host.activeSocialTab.webView != null) {
                try { host.activeSocialTab.webView.onPause(); } catch (Exception ignored) { }
            }
        }
        host.activeSocialTab = tab;
        // favicon do site em segundo plano: identificar a aba/perfil
        // pelo ícone real; falha aqui não toca navegação nem rolagem
        SiteFavicons.ensure(host, str2, null);
        host.socialWebLink = socialLink;
        host.socialWebHomeUrl = str2;
        if (tab.webView == null) {
            tab.webView = createSocialWebView(host, false, tab);
            String target = host.savedSocialLastUrl(tab);
            if (target == null || !NetUtil.isHttpUrl(target)) target = str2;
            tab.loading = true;
            host.socialMainLoading = true;
            tab.webView.loadUrl(target);
        }
        // aba já viva: NÃO recarrega nem troca a URL — volta exatamente
        // para a página, histórico e rolagem onde o usuário parou
        host.socialWebView = tab.webView;
        host.socialMainLoading = tab.loading;
        trimSocialTabs(host);
        host.render();
    }

    /** saveScroll=false nos callbacks de navegação: a página acabou de
     *  abrir (rolagem ainda 0/clampada) e gravar isso apagaria a
     *  posição salva que ainda vai ser restaurada. */

    /** Link editado (URL nova) ou removido: a aba antiga não pode
     *  reabrir o caminho do endereço anterior. */
    /** Remove o frame retido/oculto da aba (tag vc-social:),
     *  para não vazar vista de WebView destruída. */
    static void removeTabFrame(MainActivity host, WebView webView) {
        if (webView == null) return;
        forgetWebViewState(webView);
        String frameTag = "vc-social:"
                + System.identityHashCode(webView);
        for (int i = host.contentFrame.getChildCount() - 1; i >= 0; i--) {
            View child = host.contentFrame.getChildAt(i);
            if (frameTag.equals(child.getTag())) {
                host.contentFrame.removeView(child);
            }
        }
    }

    static void dropSocialTabForLink(MainActivity host, Store.SocialLink link) {
        if (link == null || link.id == null) return;
        SocialTab tab = host.socialTabs.remove("link:" + link.id);
        if (tab == null) return;
        host.getSharedPreferences("victorcria_ui", android.content.Context.MODE_PRIVATE).edit()
                .remove("lasturl_v2_" + tab.key).apply();
        if (tab.webView != null) {
            removeTabFrame(host, tab.webView);
            try {
                if (tab.webView.getParent() instanceof ViewGroup) {
                    ((ViewGroup) tab.webView.getParent()).removeView(tab.webView);
                }
                tab.webView.stopLoading();
                tab.webView.destroy();
            } catch (Exception ignored) { }
            tab.webView = null;
        }
        if (host.activeSocialTab == tab) {
            stopActiveScrollGuard(host);
            clearCollectOrigin();
            clearDenseOrigin();
            host.activeSocialTab = null;
            host.socialWebView = null;
            host.socialWebOpen = false;
        }
    }

    /** Limita abas vivas (memória): fecha a menos recente que não é a
     *  ativa, mas a página/rolagem dela já ficam salvas para reabrir
     *  exatamente onde estava. */
    static void trimSocialTabs(MainActivity host) {
        while (host.socialTabs.size() > 4) {
            String evictKey = null;
            for (java.util.Map.Entry<String, SocialTab> e : host.socialTabs.entrySet()) {
                if (e.getValue() != host.activeSocialTab) { evictKey = e.getKey(); break; }
            }
            if (evictKey == null) return;
            SocialTab evicted = host.socialTabs.remove(evictKey);
            if (evicted != null && evicted.webView != null) {
                host.rememberSocialTab(evicted);
                removeTabFrame(host, evicted.webView);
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

    static void rememberSocialPage(MainActivity host) {
        host.rememberSocialTab(host.activeSocialTab);
        // grade densa aberta: a página física está onde carregar
        // mais rolou, mas a posição dele é a origem da grade —
        // background/sair para a pasta não gravam o lugar errado
        if (denseOriginY > 0 && denseOriginUrl != null
                && originMatches(denseOriginView, host.socialWebView)) {
            host.socialScrollByUrl.put(SocialUrlUtil.socialScrollKey(
                    host.activeSocialTab, denseOriginUrl),
                    denseOriginY);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void rememberSocialPage(MainActivity host, String str) {
        // compatibilidade: só grava se a URL é mesmo da aba ativa;
        // callback atrasado de outra aba nunca sobrescreve esta
        if (host.activeSocialTab == null || host.activeSocialTab.webView == null
                || str == null || !str.equals(host.activeSocialTab.webView.getUrl())) {
            return;
        }
        host.rememberSocialTab(host.activeSocialTab);
    }

    static void editSocialLink(MainActivity host, final Store.SocialLink socialLink, String str, String str2) {
        boolean z = socialLink == null;
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(16), host.dp(8), host.dp(16), 0);
        linearLayout.addView(host.text("Nome", 14.0f, Ui.TEXT_DIM, true));
        final EditText profileInput = host.profileInput("Ex.: Pinterest", str);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = host.dp(MainActivity.TAB_PROFILE);
        profileInput.setLayoutParams(layoutParams);
        linearLayout.addView(profileInput);
        TextView text = host.text("Link do site", 14.0f, Ui.TEXT_DIM, true);
        text.setPadding(0, host.dp(14), 0, 0);
        linearLayout.addView(text);
        final EditText profileInput2 = host.profileInput("Ex.: pinterest.com/seuusuario/", str2);
        profileInput2.setInputType(16);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = host.dp(MainActivity.TAB_PROFILE);
        profileInput2.setLayoutParams(layoutParams2);
        linearLayout.addView(profileInput2);
        TextView text2 = host.text("Qualquer site pode ser salvo e aberto aqui dentro. O link fica salvo só neste celular.", 12.0f, Ui.TEXT_DIM, false);
        text2.setPadding(0, host.dp(8), 0, 0);
        linearLayout.addView(text2);
        final boolean z2 = z;
        AlertDialog.Builder negativeButton = host.themedDialog().setTitle(z ? "Adicionar site / rede" : "Editar site / rede").setView(linearLayout).setPositiveButton(z ? "Salvar e abrir" : "Salvar", new DialogInterface.OnClickListener() {
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                editSocialLinkSave(host, profileInput, profileInput2, z2, socialLink, dialogInterface, i);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null);
        if (!z) {
            negativeButton.setNeutralButton("Excluir", new DialogInterface.OnClickListener() {
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    editSocialLinkDelete(host, socialLink, dialogInterface, i);
                }
            });
        }
        negativeButton.show();
    }

    /** Toque numa imagem da grade densa: abre a prévia maior. */
    static void onDenseGridItemClick(MainActivity host, int i) {
        if (i < 0 || i >= host.denseGridImages.size()) {
            return;
        }
        showDensePreview(host, host.denseGridImages.get(i));
    }

    /** ⬇ da grade densa: baixa todas as imagens coletadas. */
    static void denseGridDownloadAll(MainActivity host) {
        if (host.denseGridImages.isEmpty()) {
            return;
        }
        showWebImagePicker(host, new ArrayList(host.denseGridImages));
    }

    /** Grade densa fechada: limpa o estado para não reabrir sozinha. */
    /** Volta a página para onde a grade densa partiu e congela
     *  ali até o toque dele. Idempotente: fechar pelo botão já
     *  restaurou antes de revelar, o dismiss não repete. */
    static void restoreDenseOrigin(MainActivity host) {
        if (denseOriginView == null) return;
        WebView webView = denseOriginView.get();
        String url = denseOriginUrl;
        int keepX = denseOriginX;
        int keepY = denseOriginY;
        clearDenseOrigin();
        if (webView == null || !host.socialWebOpen) return;
        if (url != null && !url.equals(webView.getUrl())) return;
        try { webView.scrollTo(keepX, keepY); }
        catch (Exception ignored) { }
        if (keepY > 0) startScrollGuard(host, webView, keepX, keepY);
    }

    static void denseGridDismissed(MainActivity host) {
        restoreDenseOrigin(host);
        host.denseGridWanted = false;
        host.denseGridDialog = null;
        host.denseGridView = null;
        host.denseGridAdapter = null;
        host.denseGridHeader = null;
        host.denseLoadMoreButton = null;
        host.denseGridLoading = false;
    }

    static void pickerUpdateCount(TextView textView, Set set, Button button) {
        StringBuilder sb = new StringBuilder();
        sb.append(set.size());
        sb.append(set.size() == 1 ? " selecionada" : " selecionadas");
        textView.setText(sb.toString());
        button.setText("Baixar selecionadas (" + set.size() + ")");
        button.setEnabled(set.isEmpty() ^ true);
        button.setAlpha(set.isEmpty() ? 0.45f : 1.0f);
    }

    static void pickerToggle(Set set, BaseAdapter baseAdapter, Runnable runnable, AdapterView adapterView, View view, int i, long j) {
        if (set.contains(Integer.valueOf(i))) {
            set.remove(Integer.valueOf(i));
        } else {
            set.add(Integer.valueOf(i));
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void pickerSelectAll(List list, Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        for (int i = 0; i < list.size(); i++) {
            set.add(Integer.valueOf(i));
        }
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void pickerClear(Set set, BaseAdapter baseAdapter, Runnable runnable, View view) {
        set.clear();
        baseAdapter.notifyDataSetChanged();
        runnable.run();
    }

    static void pickerToggleColumns(int[] iArr, int i, int i2, Button button, GridView gridView, BaseAdapter baseAdapter, View view) {
        if (iArr[0] == i) {
            i = i2;
        }
        iArr[0] = i;
        button.setText("Grade: " + iArr[0]);
        gridView.setNumColumns(iArr[0]);
        baseAdapter.notifyDataSetChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void showWebImagePicker(MainActivity host, final List<NetUtil.WebImage> list) {
        final HashSet hashSet = new HashSet();
        int i = !host.isLandscape() ? MainActivity.TAB_PROFILE : host.screenWidthDp() >= 900 ? 10 : 8;
        int i2 = !host.isLandscape() ? MainActivity.TAB_LESSONS : MainActivity.TAB_PROFILE;
        final int[] iArr = {i};
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(10), host.dp(Design.PAGE_PAD_DP), host.dp(10));
        StringBuilder sb = new StringBuilder();
        sb.append(list.size());
        sb.append(list.size() == 1 ? " imagem nesta tela" : " imagens nesta tela");
        linearLayout.addView(host.text(sb.toString(), 17.0f, Ui.TEXT, true));
        TextView text = host.text("Baixa para uma pasta do app, offline depois.", 12.0f, Ui.TEXT_DIM, false);
        text.setPadding(0, host.dp(MainActivity.TAB_LESSONS), 0, host.dp(8));
        linearLayout.addView(text);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        Button chip = host.chip("Selecionar todas", false);
        Button chip2 = host.chip("Limpar", false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams.leftMargin = host.dp(8);
        chip2.setLayoutParams(layoutParams);
        final Button chip3 = host.chip("Grade: " + iArr[0], false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams2.leftMargin = host.dp(8);
        chip3.setLayoutParams(layoutParams2);
        final TextView text2 = host.text("0 selecionadas", 13.0f, Ui.TEXT_DIM, true);
        text2.setGravity(8388613);
        linearLayout2.addView(chip);
        linearLayout2.addView(chip2);
        linearLayout2.addView(chip3);
        linearLayout2.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        final GridView gridView = new ElasticGridView(host);
        gridView.setNumColumns(iArr[0]);
        gridView.setHorizontalSpacing(host.dp(MainActivity.TAB_LESSONS));
        gridView.setVerticalSpacing(host.dp(MainActivity.TAB_LESSONS));
        gridView.setStretchMode(2);
        gridView.setVerticalScrollBarEnabled(true);
        gridView.setScrollbarFadingEnabled(false);
        gridView.setFastScrollEnabled(true);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        layoutParams3.topMargin = host.dp(8);
        gridView.setLayoutParams(layoutParams3);
        linearLayout.addView(gridView);
        final Button bigButton = host.bigButton("⬇  Baixar selecionadas", true);
        final Runnable runnable = new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                pickerUpdateCount(text2, hashSet, bigButton);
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
                    frameLayout = new FrameLayout(host);
                    imageView = new ImageView(host);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setBackground(host.roundedBg(Ui.SURFACE_ALT, 8));
                    frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                    view2 = new View(host);
                    view2.setBackgroundColor(1426063360);
                    frameLayout.addView(view2, new FrameLayout.LayoutParams(-1, -1));
                    text3 = host.text("✓", 16.0f, Ui.ACCENT_TEXT, true);
                    text3.setGravity(17);
                    text3.setBackground(host.roundedBg(Ui.SELECT, 14));
                    FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(host.dp(28), host.dp(28));
                    layoutParams4.gravity = 8388661;
                    layoutParams4.setMargins(0, host.dp(MainActivity.TAB_LESSONS), host.dp(MainActivity.TAB_LESSONS), 0);
                    frameLayout.addView(text3, layoutParams4);
                    frameLayout.setTag(new Object[]{imageView, text3, view2});
                }
                frameLayout.setLayoutParams(new AbsListView.LayoutParams(-1, Math.max(host.dp(56), (host.getResources().getDisplayMetrics().widthPixels - host.dp(32)) / iArr[0])));
                boolean contains = hashSet.contains(Integer.valueOf(i3));
                text3.setVisibility(contains ? 0 : 8);
                view2.setVisibility(contains ? 0 : 8);
                frameLayout.setPadding(contains ? host.dp(3) : 0, contains ? host.dp(3) : 0, contains ? host.dp(3) : 0, contains ? host.dp(3) : 0);
                frameLayout.setBackground(contains ? host.roundedBg(Ui.SELECT, 10) : null);
                host.loadWebThumbInto(imageView, (NetUtil.WebImage) list.get(i3), iArr[0]);
                return frameLayout;
            }
        };
        gridView.setAdapter((ListAdapter) baseAdapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i3, long j) {
                pickerToggle(hashSet, baseAdapter, runnable, adapterView, view, i3, j);
            }
        });
        chip.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                pickerSelectAll(list, hashSet, baseAdapter, runnable, view);
            }
        });
        chip2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                pickerClear(hashSet, baseAdapter, runnable, view);
            }
        });
        chip3.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                pickerToggleColumns(iArr, i, i2, chip3, gridView, baseAdapter, view);
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, host.dp(8), 0, 0);
        Button bigButton2 = host.bigButton("Cancelar", false);
        linearLayout3.addView(bigButton2, new LinearLayout.LayoutParams(0, host.dp(52), 1.0f));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, host.dp(52), 1.6f);
        layoutParams4.leftMargin = host.dp(8);
        bigButton.setLayoutParams(layoutParams4);
        linearLayout3.addView(bigButton);
        linearLayout.addView(linearLayout3);
        runnable.run();
        final AlertDialog create = host.themedDialog().setView(linearLayout).create();
        bigButton2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                create.dismiss();
            }
        });
        bigButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                pickerDownload(host, hashSet, list, create, view);
            }
        });
        // A página fica congelada onde o usuário estava — origem
        // exata da leitura, não só a rolagem salva (que podia estar
        // zerada/velha) nem x=0. O congelamento NÃO solta ao
        // fechar o picker: ele atravessa escolher pasta, progresso
        // e diálogo final, e só acaba no toque dele na página,
        // ao sair do site ou ao expirar
        holdPagePosition(host);
        clearCollectOrigin();
        NotesDialog.showSmooth(create, -1,
                (int) (host.getResources().getDisplayMetrics().heightPixels * 0.92f),
                null);
    }

    /* renamed from: lambda$showWebImagePicker$253$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void pickerDownload(MainActivity host, Set set, List list, AlertDialog alertDialog, View view) {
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
        host.askFolderAndDownload(arrayList, host.socialWebName);
    }

    /* renamed from: lambda$editSocialLink$214$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void editSocialLinkSave(MainActivity host, EditText editText, EditText editText2, boolean z, Store.SocialLink socialLink, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        String normalizeSocialUrl = NetUtil.normalizeSocialUrl(editText2.getText().toString());
        if (trim.isEmpty()) {
            host.toast("Dê um nome para o site.");
            return;
        }
        if (normalizeSocialUrl.isEmpty()) {
            host.toast("Cole um link válido. Ex.: pinterest.com/seuusuario/");
            return;
        }
        if (z) {
            socialLink = new Store.SocialLink(UUID.randomUUID().toString(), trim, normalizeSocialUrl);
            host.store.socialLinks.add(socialLink);
        } else {
            if (!normalizeSocialUrl.equals(socialLink.url)) {
                socialLink.lastUrl = "";
                dropSocialTabForLink(host, socialLink);
                if (host.socialWebLink == socialLink) host.socialWebLink = null;
            }
            socialLink.name = trim;
            socialLink.url = normalizeSocialUrl;
        }
        host.store.save();
        SiteFavicons.ensure(host, socialLink.url, null);
        if (z) {
            openSocialLink(host, socialLink);
        } else {
            host.render();
        }
    }

    /* renamed from: lambda$editSocialLink$215$com-victor-victorcria-MainActivity, reason: not valid java name */
    static void editSocialLinkDelete(MainActivity host, Store.SocialLink socialLink, DialogInterface dialogInterface, int i) {
        host.store.socialLinks.remove(socialLink);
        dropSocialTabForLink(host, socialLink);
        if (host.socialWebLink == socialLink) {
            host.socialWebLink = null;
        }
        host.store.save();
        host.render();
        host.toast("Rede removida do perfil.");
    }
}
