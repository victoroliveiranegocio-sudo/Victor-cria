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

    static final int BAR_HEIGHT_DP =
            MenuChromePolicy.FOOTER_BAR_HEIGHT_DP;
    static final int BAR_MARGIN_DP =
            MenuChromePolicy.FOOTER_BAR_MARGIN_DP;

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
                + "|" + Appearance.profileBorderColor
                + "|" + host.tab
                + "|" + host.splashShowing
                + "|" + (host.mainMenuOverlay != null)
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
        bar.setBackground(barBackground(host));
        bar.setElevation(host.dp(
                MenuChromePolicy.FOOTER_ELEVATION_DP));
        bar.setTag("vc-telegram-bar");
        // rodape Pinterest (ref-13) com funcoes do Victor:
        // casa=menu+inicio, backup, +=funcoes extras da aba
        // (segurar=inserir midia), loja de temas, foto=perfil
        bar.addView(homeItem(host));
        bar.addView(item(host, "Backup", 10, 0.3f));
        bar.addView(plusItem(host));
        bar.addView(item(host, "Loja de temas", 11, 0.7f));
        bar.addView(profileItem(host));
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

    private static android.graphics.drawable.Drawable
            barBackground(MainActivity host) {
        boolean claro = Appearance.themeSource
                == UiPalette.SOURCE_BASE
                && Appearance.uiMode == UiPalette.UI_BRANCO_FRIO;
        if (claro) {
            // pilula de vidro com degrade pastel (ref-16)
            android.graphics.drawable.GradientDrawable g =
                    new android.graphics.drawable.GradientDrawable(
                            android.graphics.drawable.GradientDrawable
                                    .Orientation.LEFT_RIGHT,
                            new int[]{0xD69BE7F2, 0xD6B9C8FF,
                                    0xD6FFC7E3});
            g.setCornerRadius(host.dp(34));
            return g;
        }
        boolean amoled = Appearance.themeSource
                == UiPalette.SOURCE_BASE
                && Appearance.uiMode == UiPalette.UI_PRETO_AMOLED;
        // AMOLED: preto puro, icones neon soltos, sem tile/borda
        return new GlassDrawable(GlassDrawable.CARD,
                host.dp(34), amoled ? 0xFF000000 : Ui.SURFACE,
                amoled ? 235 : 225, false);
    }

    private static View item(MainActivity host, String label,
            int tabIndex, float origin) {
        LinearLayout box = itemBox(host, label,
                host.tab == tabIndex && host.currentTopic == null
                        && !host.splashShowing);
        box.setContentDescription(label);
        box.setOnClickListener(v -> {
            host.footerOriginFraction = origin;
            if (host.splashShowing
                    && host.startDismissToTab != null) {
                host.startDismissToTab.accept(tabIndex);
                return;
            }
            if (host.mainMenuOverlay != null) {
                MainMenuViews.closeMainMenuImmediately(host);
            }
            MainMenuViews.goTabFromBar(host, tabIndex);
        });
        return box;
    }

    /** Sair da tela inicial ficando na aba atual, para a
     *  lista de abas/caixa de funcoes abrirem na frente. */
    private static void leaveSplashStaying(MainActivity host) {
        if (host.splashShowing && host.startDismissStay != null) {
            host.startDismissStay.run();
        }
    }

    private static View homeItem(MainActivity host) {
        LinearLayout box = itemBox(host, "Início", false);
        box.setContentDescription(
                "Menu de abas; segurar volta a tela inicial");
        box.setOnClickListener(v -> {
            host.footerOriginFraction = 0.1f;
            leaveSplashStaying(host);
            if (host.mainMenuOverlay != null) {
                // alternar: fecha a camada aberta e abre a lista
                MainMenuViews.closeMainMenuImmediately(host);
            }
            host.showMainMenu();
        });
        box.setOnLongClickListener(v -> {
            host.footerOriginFraction = 0.1f;
            if (host.mainMenuOverlay != null) {
                MainMenuViews.closeMainMenuImmediately(host);
            }
            if (!host.splashShowing) host.showStartHubBase();
            return true;
        });
        return box;
    }

    private static View plusItem(MainActivity host) {
        LinearLayout box = itemBox(host, "+", false);
        box.setContentDescription(
                "Funcoes extras da aba; segurar insere midia");
        box.setOnClickListener(v -> {
            host.footerOriginFraction = 0.5f;
            leaveSplashStaying(host);
            if (host.mainMenuOverlay != null) {
                MainMenuViews.closeMainMenuImmediately(host);
            }
            host.showTabSubmenu();
        });
        box.setOnLongClickListener(v -> {
            host.footerOriginFraction = 0.5f;
            leaveSplashStaying(host);
            if (host.mainMenuOverlay != null) {
                MainMenuViews.closeMainMenuImmediately(host);
            }
            MainMenuViews.insertMediaContextual(host);
            return true;
        });
        return box;
    }

    private static View profileItem(MainActivity host) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(host.dp(2), host.dp(4),
                host.dp(2), host.dp(4));
        boolean selected = host.tab == MainActivity.TAB_PROFILE
                && host.currentTopic == null
                && !host.splashShowing;
        FrameLayout avatar = host.avatarView(
                MenuChromePolicy.FOOTER_AVATAR_DP, 16.0f);
        box.addView(avatar, new LinearLayout.LayoutParams(
                host.dp(MenuChromePolicy.FOOTER_AVATAR_DP),
                host.dp(MenuChromePolicy.FOOTER_AVATAR_DP)));
        TextView text = host.text("Perfil",
                MenuChromePolicy.FOOTER_LABEL_SP,
                selected ? Ui.TEXT : Ui.TEXT_DIM, selected);
        text.setGravity(Gravity.CENTER);
        text.setSingleLine(true);
        box.addView(text);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        box.setContentDescription("Perfil");
        box.setOnClickListener(v -> {
            host.footerOriginFraction = 0.9f;
            if (host.splashShowing
                    && host.startDismissToTab != null) {
                host.startDismissToTab.accept(
                        MainActivity.TAB_PROFILE);
                return;
            }
            if (host.mainMenuOverlay != null) {
                MainMenuViews.closeMainMenuImmediately(host);
            }
            MainMenuViews.goTabFromBar(host,
                    MainActivity.TAB_PROFILE);
        });
        return box;
    }

    private static LinearLayout itemBox(MainActivity host,
            String label, boolean selected) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(host.dp(2), host.dp(4),
                host.dp(2), host.dp(4));
        // sem caixa atras do item: selecionado e negrito +
        // tinta cheia, icone monocromatico branco/preto
        ImageView icon = new ImageView(host);
        icon.setImageDrawable(AppIcons.forLabel(label,
                host.dp(MenuChromePolicy.FOOTER_ICON_DP),
                Ui.LIGHT ? 0xFFFFFFFF : 0xFF000000));
        box.addView(icon, new LinearLayout.LayoutParams(
                host.dp(MenuChromePolicy.FOOTER_ICON_DP),
                host.dp(MenuChromePolicy.FOOTER_ICON_DP)));
        TextView text = host.text(
                label.equals("+") ? "Funções"
                        : label.equals("Loja de temas")
                                ? "Loja" : label,
                MenuChromePolicy.FOOTER_LABEL_SP,
                selected ? Ui.TEXT : Ui.TEXT_DIM, selected);
        text.setGravity(Gravity.CENTER);
        text.setSingleLine(true);
        box.addView(text);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        return box;
    }
}
