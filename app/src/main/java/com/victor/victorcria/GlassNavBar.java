package com.victor.victorcria;

import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Barra inferior estilo Telegram (reformulacao
 *  Pinterest+Telegram): destinos principais sempre a um
 *  toque (Imagens, Pastas, Inspiracao, Perfil), o ☰ de
 *  "Funções desta aba" integrado no centro e "Abas" com
 *  todas as abas/funcoes. Some onde ha chrome proprio
 *  (inicio, menu, site, visualizador, leitor) e em
 *  imersao (tela cheia/prancheta cheia/selecao), onde o
 *  ☰ solto continua acessivel. Temas vestem a barra com
 *  as cores/estilo de botao ativos, adaptados a nova UI. */
final class GlassNavBar {
    private GlassNavBar() { }

    static final int BAR_HEIGHT_DP = 68;
    static final int BAR_MARGIN_DP = 10;

    private static LinearLayout bar;
    private static Button stripes;
    private static String signature = "";
    private static boolean wasVisible = false;

    static void sync(MainActivity host) {
        if (host == null || host.root == null) return;
        boolean selecting = host.selectionMode
                || host.reorderImagesMode
                || host.reorderFoldersMode;
        boolean barVisible = MenuChromePolicy.telegramBarVisible(
                host.splashShowing, host.mainMenuOverlay != null,
                host.socialWebOpen, host.viewerController.open,
                host.readerController.readerOpen,
                host.appFullscreen, host.boardFullscreen,
                selecting);
        // ☰ solto so quando a barra some por imersao; nos
        // demais casos ha ☰ proprio ou o da barra
        boolean stripesVisible = !barVisible
                && !host.splashShowing
                && host.mainMenuOverlay == null
                && !host.socialWebOpen
                && !host.viewerController.open
                && !host.readerController.readerOpen;
        int pad = barVisible
                ? host.dp(BAR_HEIGHT_DP + BAR_MARGIN_DP * 2) : 0;
        if (host.contentFrame != null
                && host.contentFrame.getPaddingBottom() != pad) {
            host.contentFrame.setPadding(0, 0, 0, pad);
        }
        String sig = Appearance.themeSource + "|" + Appearance.uiMode
                + "|" + Appearance.victorGradient + "|" + Ui.BG
                + "|" + Ui.SURFACE + "|" + Ui.SURFACE_ALT
                + "|" + Ui.ACCENT + "|" + Ui.TEXT
                + "|" + Appearance.font
                + "|" + Appearance.installedIconPackId
                + "|" + Appearance.buttonStyle
                + "|" + Appearance.buttonShape
                + "|" + Appearance.buttonTransparencyPercent
                + "|" + Appearance.tabIconPercent
                + "|" + Appearance.buttonIconPercent
                + "|" + host.tab
                + "|" + (host.currentTopic != null);
        if (bar == null || bar.getParent() != host.root
                || stripes == null || stripes.getParent() != host.root
                || !sig.equals(signature)) {
            signature = sig;
            rebuild(host);
        }
        boolean appearing = barVisible && !wasVisible;
        bar.setVisibility(barVisible ? View.VISIBLE : View.GONE);
        stripes.setVisibility(stripesVisible
                ? View.VISIBLE : View.GONE);
        if (barVisible) bar.bringToFront();
        if (stripesVisible) stripes.bringToFront();
        if (appearing && TransitionAnim.enabled(host)) {
            bar.setAlpha(0f);
            bar.setTranslationY(host.dp(18));
            bar.animate().alpha(1f).translationY(0f)
                    .setDuration(Motion.duration(
                            Motion.TAB_BASE_MS, Motion.CAT_TELAS))
                    .setInterpolator(MotionCurves.OUT)
                    .start();
        } else {
            bar.setAlpha(1f);
            bar.setTranslationY(0f);
        }
        wasVisible = barVisible;
    }

    private static void rebuild(MainActivity host) {
        if (bar != null && bar.getParent() == host.root) {
            host.root.removeView(bar);
        }
        if (stripes != null && stripes.getParent() == host.root) {
            host.root.removeView(stripes);
        }
        bar = new LinearLayout(host);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(host.dp(6), host.dp(6),
                host.dp(6), host.dp(6));
        bar.setBackground(new GlassDrawable(GlassDrawable.TILE,
                host.dp(28), Ui.SURFACE, 235, false));
        bar.setElevation(host.dp(20));
        bar.setTag("vc-telegram-bar");
        bar.addView(item(host, "Imagens", MainActivity.TAB_IMAGES));
        bar.addView(item(host, "Pastas", MainActivity.TAB_FOLDERS));
        bar.addView(functionsItem(host));
        bar.addView(item(host, "Inspiração", 7));
        bar.addView(item(host, "Perfil", MainActivity.TAB_PROFILE));
        bar.addView(allTabsItem(host));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                host.dp(BAR_HEIGHT_DP),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(host.dp(BAR_MARGIN_DP), 0,
                host.dp(BAR_MARGIN_DP), host.dp(BAR_MARGIN_DP));
        host.root.addView(bar, lp);

        stripes = UiChrome.stripesButton(host,
                Design.STRIPES_SIZE_DP, "Funções desta aba");
        stripes.setTag("vc-stripes");
        stripes.setOnClickListener(v -> host.showTabSubmenu());
        FrameLayout.LayoutParams slp =
                new FrameLayout.LayoutParams(
                        host.dp(Design.STRIPES_SIZE_DP),
                        host.dp(Design.STRIPES_SIZE_DP),
                        Gravity.BOTTOM | Gravity.END);
        slp.setMargins(0, 0, host.dp(Design.STRIPES_MARGIN_DP),
                host.dp(Design.STRIPES_MARGIN_DP));
        host.root.addView(stripes, slp);
    }

    private static View item(MainActivity host, String label,
            int tabIndex) {
        LinearLayout box = itemBox(host, label,
                host.tab == tabIndex && host.currentTopic == null);
        box.setOnClickListener(v ->
                MainMenuViews.goTabFromBar(host, tabIndex));
        return box;
    }

    private static View functionsItem(MainActivity host) {
        LinearLayout box = itemBox(host, "Funções", false);
        box.setContentDescription("Funções desta aba");
        box.setOnClickListener(v -> host.showTabSubmenu());
        return box;
    }

    private static View allTabsItem(MainActivity host) {
        LinearLayout box = itemBox(host, "Abas", false);
        box.setContentDescription("Todas as abas do app");
        box.setOnClickListener(v -> host.showMainMenu());
        return box;
    }

    private static LinearLayout itemBox(MainActivity host,
            String label, boolean selected) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(host.dp(2), host.dp(4),
                host.dp(2), host.dp(4));
        if (selected) {
            box.setBackground(host.roundedBg(Ui.SURFACE_ALT, 20));
        }
        ImageView icon = new ImageView(host);
        icon.setImageDrawable(AppIcons.forLabel(label,
                host.dp(26)));
        box.addView(icon, new LinearLayout.LayoutParams(
                host.dp(26), host.dp(26)));
        TextView text = host.text(label, 10.0f,
                selected ? Ui.TEXT : Ui.TEXT_DIM, selected);
        text.setGravity(Gravity.CENTER);
        text.setSingleLine(true);
        box.addView(text);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        return box;
    }
}
