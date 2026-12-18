package com.victor.victorcria;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Menu principal (gaveta estilo Telegram): ordem salva das abas,
 *  abrir/fechar animado e reordenar segurando e arrastando.
 *  Extraído da MainActivity sem mudar comportamento. */
final class MainMenuViews {
    private MainMenuViews() { }

    static java.util.List<Integer> menuOrder(MainActivity host) {
        java.util.List<Integer> order = new java.util.ArrayList<>();
        String saved = host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).getString("menu_order", "");
        if (saved != null && !saved.isEmpty()) {
            for (String part : saved.split(",")) {
                try { int v = Integer.parseInt(part.trim()); if (v >= 0 && v < 11 && !order.contains(v)) order.add(v); }
                catch (Exception ignored) {}
            }
        }
        for (int i = 0; i < 11; i++) if (!order.contains(i)) order.add(i);
        return order;
    }

    static void saveMenuOrder(MainActivity host, java.util.List<Integer> order) {
        StringBuilder sb = new StringBuilder();
        for (int v : order) { if (sb.length() > 0) sb.append(","); sb.append(v); }
        host.getSharedPreferences("victorcria", android.content.Context.MODE_PRIVATE).edit().putString("menu_order", sb.toString()).apply();
    }

    static void closeMainMenuImmediately(MainActivity host) {
        if (host.mainMenuOverlay != null && host.mainMenuOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) host.mainMenuOverlay.getParent()).removeView(host.mainMenuOverlay);
        }
        host.mainMenuOverlay = null;
        host.mainMenuDrawer = null;
        host.mainMenuScrim = null;
        host.mainMenuClosing = false;
        host.recycleMenuBlur();
    }

    static void closeMainMenuAnimated(MainActivity host, Runnable after) {
        if (host.mainMenuOverlay == null) {
            if (after != null) after.run();
            return;
        }
        if (host.mainMenuClosing) {
            if (after != null) host.mainHandler.postDelayed(after, 240L);
            return;
        }
        host.mainMenuClosing = true;
        final FrameLayout overlay = host.mainMenuOverlay;
        final LinearLayout drawer = host.mainMenuDrawer;
        final View scrim = host.mainMenuScrim;
        // a tela nova começa a assentar enquanto a gaveta sai por cima:
        // movimento coordenado, sem esperar a gaveta sumir para trocar
        if (after != null) host.mainHandler.postDelayed(after, 110L);
        if (scrim != null) {
            scrim.animate().cancel();
            scrim.animate().alpha(0.0f).setDuration(220L)
                    .setInterpolator(host.motionAccelerate()).start();
        }
        if (drawer == null) {
            closeMainMenuImmediately(host);
            return;
        }
        float outX = -(drawer.getWidth() > 0 ? drawer.getWidth()
                : host.getResources().getDisplayMetrics().widthPixels * 0.82f);
        drawer.animate().cancel();
        drawer.animate().translationX(outX).alpha(0.94f)
                .setDuration(230L).setInterpolator(host.motionAccelerate())
                .withEndAction(() -> {
                    if (overlay.getParent() instanceof ViewGroup) {
                        ((ViewGroup) overlay.getParent()).removeView(overlay);
                    }
                    if (host.mainMenuOverlay == overlay) {
                        host.mainMenuOverlay = null;
                        host.mainMenuDrawer = null;
                        host.mainMenuScrim = null;
                        host.mainMenuClosing = false;
                        host.recycleMenuBlur();
                    }
                }).start();
    }

    static void showMainMenu(MainActivity host) {
        if (host.mainMenuOverlay != null || host.root == null) return;
        String[] names = {"🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta", "📚  Livros", "🎓  Aulas",
                          "🌈  Cores", "👤  Perfil", "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
                          "💾  Backup"};
        LinearLayout drawer = new LinearLayout(host);
        drawer.setOrientation(1);
        drawer.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(16));
        android.graphics.drawable.GradientDrawable drawerBg = host.glassGradient(Ui.SURFACE, 0, 232);
        drawerBg.setCornerRadii(new float[]{0, 0, host.dp(32), host.dp(32), host.dp(32), host.dp(32), 0, 0});
        drawer.setBackground(drawerBg);
        LinearLayout head = new LinearLayout(host);
        head.setOrientation(0);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(host.avatarView(54, 22.0f));
        LinearLayout who = new LinearLayout(host);
        who.setOrientation(1);
        who.setPadding(host.dp(12), 0, 0, 0);
        who.addView(host.text(host.store.profileName == null || host.store.profileName.trim().isEmpty()
                ? "Victor" : host.store.profileName.trim(), 18.0f, Ui.TEXT, true));
        who.addView(host.text("VICTOR CRIA · segure e arraste para reordenar", 11.0f, Ui.TEXT_DIM, false));
        head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
        drawer.addView(head);
        View divider = new View(host);
        divider.setBackground(host.monoGradient(Ui.SURFACE_ALT, 1));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, host.dp(1));
        divLp.setMargins(0, host.dp(14), 0, host.dp(10));
        drawer.addView(divider, divLp);
        final java.util.List<Integer> order = menuOrder(host);
        final LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        ScrollView drawerScroll = new ElasticScrollView(host);
        drawerScroll.setVerticalScrollBarEnabled(false);
        drawerScroll.addView(listBox);
        drawer.addView(drawerScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            listBox.removeAllViews();
            for (int pos = 0; pos < order.size(); pos++) {
                final int tabIndex = order.get(pos);
                final int myPos = pos;
                Button item = host.bigButton(names[tabIndex], host.tab == tabIndex && host.currentTopic == null);
                item.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                item.setPadding(host.dp(16), 0, host.dp(16), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(50));
                lp.bottomMargin = host.dp(5);
                item.setLayoutParams(lp);
                item.setOnClickListener(v -> closeMainMenuAnimated(host, () -> {
                    host.tab = tabIndex;
                    host.currentTopic = null;
                    host.render();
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
                            if (!dragging && Math.abs(dy) > host.dp(24)) {
                                dragging = true;
                                v.animate().cancel();
                                v.setAlpha(0.88f);
                                v.setScaleX(1.015f);
                                v.setScaleY(1.015f);
                                v.setElevation(host.dp(6));
                                v.bringToFront();
                            }
                            if (dragging) {
                                lastDy = dy;
                                float maxDy = (order.size() - 1 - myPos) * host.dp(55);
                                float minDy = -myPos * host.dp(55);
                                v.setTranslationY(Math.max(minDy, Math.min(maxDy, dy)));
                                return true;
                            }
                        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP
                                || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                            if (dragging) {
                                boolean cancelled = e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL;
                                int shift = cancelled ? 0 : Math.round(lastDy / host.dp(55));
                                final int target = Math.max(0, Math.min(order.size() - 1, myPos + shift));
                                float settleY = (target - myPos) * host.dp(55);
                                v.animate().cancel();
                                v.animate().translationY(settleY).alpha(1.0f)
                                        .scaleX(1.0f).scaleY(1.0f)
                                        .setDuration(170L).setInterpolator(host.motionDecelerate())
                                        .withEndAction(() -> {
                                            v.setTranslationY(0f);
                                            v.setElevation(0f);
                                            if (target != myPos) {
                                                order.remove(myPos);
                                                order.add(target, tabIndex);
                                                saveMenuOrder(host, order);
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
        Button close = host.chip("✕ Fechar menu", false);
        close.setOnClickListener(v -> closeMainMenuAnimated(host, null));
        drawer.addView(close);
        int width = Math.min(host.dp(360), (int) (host.getResources().getDisplayMetrics().widthPixels * 0.82f));
        FrameLayout overlay = new FrameLayout(host);
        overlay.setElevation(host.dp(24));
        // fundo desfocado (vidro fosco): captura leve já borrada + véu escuro
        host.recycleMenuBlur();
        host.mainMenuBlurBitmap = host.captureBlurredBackdrop();
        if (host.mainMenuBlurBitmap != null) {
            ImageView blurBg = new ImageView(host);
            blurBg.setImageBitmap(host.mainMenuBlurBitmap);
            blurBg.setScaleType(ImageView.ScaleType.FIT_XY);
            blurBg.setAlpha(0.0f);
            overlay.addView(blurBg, new FrameLayout.LayoutParams(-1, -1));
            blurBg.animate().alpha(1.0f).setDuration(260L)
                    .setInterpolator(host.motionDecelerate()).start();
        }
        View scrim = new View(host);
        scrim.setBackgroundColor(0x4D000000);
        scrim.setAlpha(0.0f);
        scrim.setOnClickListener(v -> closeMainMenuAnimated(host, null));
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        drawer.setElevation(host.dp(16));
        drawer.setAlpha(0.96f);
        drawer.setTranslationX(-width);
        overlay.addView(drawer, new FrameLayout.LayoutParams(
                width, android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.Gravity.START | android.view.Gravity.TOP));
        host.mainMenuOverlay = overlay;
        host.mainMenuDrawer = drawer;
        host.mainMenuScrim = scrim;
        host.mainMenuClosing = false;
        host.root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        scrim.animate().alpha(1.0f).setDuration(260L)
                .setInterpolator(host.motionDecelerate()).start();
        drawer.animate().translationX(0.0f).alpha(1.0f)
                .setDuration(300L).setInterpolator(host.motionDecelerate()).start();
    }
}
