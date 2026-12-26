package com.victor.victorcria;

import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;

/** Navegacao da nova UI de vidro: na tela inicial o rodape
 *  Backup/Menu/Loja mora no SplashScreen; ao escolher uma
 *  aba ele recolhe e dentro das abas NAO ha rodape (nem em
 *  selecoes/submenus/site/PDF/imagem) — so o botao de
 *  3 listras no canto inferior direito, que abre os
 *  submenus da aba em uso. A casinha (texto Início) mora
 *  no fim do popup de submenus. */
final class GlassNavBar {
    private GlassNavBar() { }

    private static Button stripes;
    private static String signature = "";
    private static boolean wasVisible = false;
    static void sync(MainActivity host) {
        if (host == null || host.root == null) return;
        // rodape recolhido dentro das abas; 3 listras some
        // em tela inicial, site/PDF/imagem/tela cheia,
        // selecao/reorganizacao e com submenu aberto
        boolean heavy = host.socialWebOpen
                || host.viewerController.open
                || host.readerController.readerOpen
                || host.appFullscreen || host.boardFullscreen;
        boolean mode = host.selectionMode
                || host.reorderImagesMode
                || host.reorderFoldersMode;
        boolean hidden = host.splashShowing || heavy || mode
                || host.mainMenuOverlay != null;
        if (host.contentFrame != null
                && host.contentFrame.getPaddingBottom() != 0) {
            host.contentFrame.setPadding(0, 0, 0, 0);
        }
        if (hidden) {
            if (stripes != null) {
                stripes.setVisibility(View.GONE);
            }
            wasVisible = false;
            return;
        }
        String sig = Appearance.glassMode + "|" + Ui.BG + "|"
                + Ui.ACCENT + "|" + Appearance.font + "|"
                + Appearance.installedIconPackId;
        if (stripes == null || stripes.getParent() != host.root
                || !sig.equals(signature)) {
            signature = sig;
            rebuild(host);
        }
        boolean appearing = !wasVisible
                || stripes.getVisibility() != View.VISIBLE;
        stripes.setVisibility(View.VISIBLE);
        stripes.bringToFront();
        if (appearing && TransitionAnim.enabled(host)) {
            // recolhe o rodape, nasce o 3 listras: zoom+fade
            stripes.setAlpha(0f);
            stripes.setScaleX(0.72f);
            stripes.setScaleY(0.72f);
            stripes.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(Motion.duration(
                            Motion.TAB_BASE_MS))
                    .setInterpolator(MotionCurves.OUT)
                    .start();
        } else {
            stripes.setAlpha(1f);
            stripes.setScaleX(1f);
            stripes.setScaleY(1f);
        }
        wasVisible = true;
    }

    private static void rebuild(MainActivity host) {
        if (stripes != null && stripes.getParent() == host.root) {
            host.root.removeView(stripes);
        }
        // botao de 3 listras canto inferior direito: abre
        // os submenus da aba em uso, vidro esmaecido sem
        // recorte nem linha de borda
        stripes = host.bigButton("☰", false);
        stripes.setTag("vc-stripes");
        stripes.setTextSize(26.0f);
        stripes.setBackground(UiChrome.glassFadeBg(host));
        stripes.setContentDescription("Funções desta aba");
        stripes.setOnClickListener(v -> host.showTabSubmenu());
        FrameLayout.LayoutParams lp =
                new FrameLayout.LayoutParams(host.dp(64),
                        host.dp(64),
                        Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, host.dp(12), host.dp(12));
        stripes.setElevation(host.dp(4));
        host.root.addView(stripes, lp);
    }
}
