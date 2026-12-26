package com.victor.victorcria;

import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Rodapé de vidro da nova UI (referência pastel iridescente):
 *  pílula translúcida flutuante — esquerda Backup na tela
 *  inicial / casinha dentro de uma aba, centro abre o menu
 *  com todas as abas (na tela inicial) e vira o botão "+"
 *  dos submenus/funções da aba em uso, direita Loja de temas.
 *  Substitui o rodapé ondulado VICTOR 001, removido. */
final class GlassNavBar {
    private GlassNavBar() { }

    private static FrameLayout bar;
    private static String signature = "";
    private static final java.util.Map<Integer,
            android.graphics.Bitmap> snapshots =
            new java.util.HashMap<>();
    private static final java.util.Set<Integer> settled =
            new java.util.HashSet<>();
    static boolean snapshotSettled(int tab) {
        return settled.contains(tab) && snapshots.containsKey(tab);
    }
    static android.graphics.Bitmap snapshotFor(int tab) {
        return snapshots.get(tab);
    }
    static void cacheSnapshot(int tab,
            android.graphics.Bitmap bmp) {
        cacheSnapshot(tab, bmp, false);
    }
    static void cacheSnapshot(int tab,
            android.graphics.Bitmap bmp, boolean isSettled) {
        if (bmp == null || bmp.isRecycled()) return;
        if (!isSettled && snapshotSettled(tab)) return;
        snapshots.put(tab, bmp);
        if (isSettled) settled.add(tab); else settled.remove(tab);
    }

    static void onContentScroll(MainActivity host, int dy) {
        // rodapé de vidro fica sempre presente: nada oculta
        // funções atrás dele (respiro reservado no conteúdo)
    }

    static void sync(MainActivity host) {
        if (host == null || host.root == null) return;
        // site/PDF/imagem/tela cheia: rodapé oculto — os
        // ícones de retorno ao app já existem nessas telas
        boolean heavy = host.socialWebOpen
                || host.viewerController.open
                || host.readerController.readerOpen
                || host.appFullscreen || host.boardFullscreen;
        if (host.splashShowing || heavy) {
            if (bar != null) bar.setVisibility(View.GONE);
            if (heavy && host.contentFrame != null
                    && host.contentFrame.getPaddingBottom() != 0) {
                host.contentFrame.setPadding(0, 0, 0, 0);
            }
            return;
        }
        String sig = host.tab + "|" + Appearance.glassMode + "|"
                + Ui.BG + "|" + Ui.ACCENT + "|"
                + Appearance.navIconPercent + "|"
                + Appearance.installedIconPackId + "|"
                + Appearance.font + "|" + host.socialWebOpen;
        if (bar == null || bar.getParent() != host.root
                || !sig.equals(signature)) {
            signature = sig;
            rebuild(host);
        }
        bar.setVisibility(View.VISIBLE);
        bar.bringToFront();
        if (host.contentFrame != null) {
            int pad = host.dp(104);
            if (host.contentFrame.getPaddingBottom() != pad) {
                host.contentFrame.setPadding(0, 0, 0, pad);
            }
        }
    }

    private static void rebuild(MainActivity host) {
        if (bar != null && bar.getParent() == host.root) {
            host.root.removeView(bar);
        }
        bar = new FrameLayout(host);
        bar.setTag("vc-glass-nav");
        LinearLayout pill = new LinearLayout(host);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        // vidro esmaecendo nas bordas, sem recorte duro:
        // faixa externa e o gradiente de transparencia real
        pill.setPadding(host.dp(24), host.dp(18),
                host.dp(24), host.dp(18));
        pill.setBackground(UiChrome.glassFadeBg(host));
        pill.setClipToOutline(false);
        pill.setElevation(0f);

        pill.addView(cell(host, "🏠", "Início",
                v -> host.showStartHubBase()),
                new LinearLayout.LayoutParams(0, -2, 1f));

        // centro: "+" abre popup com submenus/funções da aba;
        // segurar abre o menu com todas as abas
        LinearLayout center = new LinearLayout(host);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        Button plus = host.bigButton("＋", true);
        plus.setBackground(UiChrome.iconOnlyBg());
        plus.setContentDescription(
                "Funções desta aba · segure para todas as abas");
        int centerDp = Math.max(56, Design.navIconDp(true,
                Appearance.navIconPercent));
        plus.setOnClickListener(v -> host.showTabSubmenu());
        plus.setOnLongClickListener(v -> {
            host.showMainMenu();
            return true;
        });
        center.addView(plus, new LinearLayout.LayoutParams(
                host.dp(centerDp), host.dp(centerDp)));
        TextView plusLabel = host.text(
                TabLabels.tabName(host.tab), 11.0f, Ui.TEXT, true);
        plusLabel.setGravity(Gravity.CENTER);
        center.addView(plusLabel);
        pill.addView(center,
                new LinearLayout.LayoutParams(0, -2, 1.2f));

        pill.addView(cell(host, "🛍️", "Loja de temas",
                v -> host.openThemeStoreTab()),
                new LinearLayout.LayoutParams(0, -2, 1f));

        FrameLayout.LayoutParams pillLp =
                new FrameLayout.LayoutParams(-1, -2);
        pillLp.setMargins(host.dp(6), 0, host.dp(6),
                host.dp(2));
        pillLp.gravity = Gravity.BOTTOM;
        bar.addView(pill, pillLp);
        FrameLayout.LayoutParams barLp =
                new FrameLayout.LayoutParams(-1, -2,
                        Gravity.BOTTOM);
        bar.setElevation(0f);
        host.root.addView(bar, barLp);
    }

    private static LinearLayout cell(MainActivity host,
            String icon, String label,
            View.OnClickListener click) {
        LinearLayout cell = new LinearLayout(host);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        Button btn = host.bigButton(icon, false);
        btn.setBackground(UiChrome.iconOnlyBg());
        btn.setContentDescription(label);
        btn.setOnClickListener(click);
        int dp = Math.max(48, Design.navIconDp(false,
                Appearance.navIconPercent));
        cell.addView(btn, new LinearLayout.LayoutParams(
                host.dp(dp), host.dp(dp)));
        TextView tv = host.text(label, 11.0f, Ui.TEXT_DIM, false);
        tv.setGravity(Gravity.CENTER);
        cell.addView(tv);
        return cell;
    }
}
