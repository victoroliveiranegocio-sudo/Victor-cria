package com.victor.victorcria;

import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;

/** ☰ inferior direito em TODAS as abas e telas (visualizador,
 *  leitor, lixeira, pasta aberta, prancheta, tela cheia):
 *  abre a folha deslizável de vidro 2x2 com as funções da
 *  tela. Só some na tela inicial (rodapé próprio), com a
 *  folha aberta e dentro de site (lá o ☰ empilha sobre o ⬇). */
final class GlassNavBar {
    private GlassNavBar() { }

    private static Button stripes;
    private static String signature = "";
    private static boolean wasVisible = false;
    static void sync(MainActivity host) {
        if (host == null || host.root == null) return;
        // ☰ global some só onde há ☰ próprio inferior
        // direito (site/visualizador/leitor), na tela
        // inicial e com a folha aberta
        boolean hidden = host.splashShowing || host.socialWebOpen
                || host.viewerController.open
                || host.readerController.readerOpen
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
        String sig = Appearance.themeSource + "|" + Appearance.uiMode + "|" + Appearance.victorGradient + "|" + Ui.BG + "|"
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
                            Motion.TAB_BASE_MS, Motion.CAT_TELAS))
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
        // ☰ canto inferior direito: abre a folha 2x2 da
        // aba em uso, tile elegante de vidro
        stripes = host.bigButton("☰", false);
        stripes.setTag("vc-stripes");
        stripes.setTextSize(26.0f);
        stripes.setBackground(UiChrome.buttonBg(null, Design.TILE_RADIUS_DP + 4, false, false));
        stripes.setContentDescription("Funções desta aba");
        stripes.setOnClickListener(v -> host.showTabSubmenu());
        FrameLayout.LayoutParams lp =
                new FrameLayout.LayoutParams(host.dp(64),
                        host.dp(64),
                        Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, host.dp(12), host.dp(12));
        // elevação acima de mascote (12), mini player (10) e
        // retrato de transição (8): nada cobre o ☰ em uso;
        // abaixo do overlay do menu (24) e da splash (32)
        stripes.setElevation(host.dp(20));
        host.root.addView(stripes, lp);
    }
}
