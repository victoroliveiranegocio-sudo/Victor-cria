package com.victor.victorcria;

import android.graphics.Outline;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Tela de início: foto de perfil, nome, versão, data/hora e botão
 *  Iniciar sobre o app atual desfocado — o menu em tela cheia
 *  vigente (tema, fundo, foto/capa e layout de agora), já montado
 *  atrás da splash opaca. O app só entra ao tocar em Iniciar, sem
 *  piscar antes. Extraída da MainActivity na refatoração. */
final class SplashScreen {
    private SplashScreen() { }

    static void show(MainActivity host, FrameLayout root, Store store) {
        host.splashShowing = true;
        try {
            FrameLayout splash = new FrameLayout(host);
            // já nasce pronta e opaca no primeiro quadro (sem a tela
            // do app piscar antes); o fundo desfocado entra logo
            // depois do layout, atrás do conteúdo já visível
            splash.setBackgroundColor(Ui.BG);
            splash.setClickable(true);
            splash.setFocusable(true);
            // acima de menu/submenu/escolha (24dp) e das demais
            // camadas da raiz: sem isto o menu da abertura, mesmo
            // inserido abaixo, desenhava por cima da splash e ela
            // só aparecia ao fechar o menu, nunca dispensada
            splash.setElevation(host.dp(
                    MenuNavigation.SPLASH_ELEVATION_DP));
            host.splashView = splash;
            host.splashBackdropView = null;
            host.splashVeil = null;
    
            String versao = "";
            try {
                versao = "v" + host.getPackageManager()
                        .getPackageInfo(host.getPackageName(), 0).versionName;
            } catch (Exception ignored) { }
            TextView versionText = host.text(versao, 12.0f, Ui.TEXT_DIM, false);
            versionText.setGravity(17);
            FrameLayout.LayoutParams versionLp =
                    new FrameLayout.LayoutParams(-1, -2);
            versionLp.gravity = android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL;
            versionLp.topMargin = host.dp(28);
            splash.addView(versionText, versionLp);

            // relógio grande translúcido opcional (loja de temas,
            // inspirado nas referências): só estilo — foto, nome e
            // botão Iniciar continuam nos mesmos lugares e fluxo
            Appearance.load(host);
            if (Appearance.splashClock == 1) {
                java.text.SimpleDateFormat clockFmt = new java.text.SimpleDateFormat(
                        "HH:mm", new Locale("pt", "BR"));
                TextView clock = host.text(clockFmt.format(new java.util.Date()),
                        76.0f, Ui.TEXT, false);
                clock.setGravity(17);
                clock.setAlpha(0.55f);
                clock.setTypeface(android.graphics.Typeface.create(
                        "sans-serif-condensed", android.graphics.Typeface.NORMAL));
                FrameLayout.LayoutParams clockLp =
                        new FrameLayout.LayoutParams(-1, -2);
                clockLp.gravity = android.view.Gravity.TOP
                        | android.view.Gravity.CENTER_HORIZONTAL;
                clockLp.topMargin = host.dp(52);
                splash.addView(clock, clockLp);
            }
    
            LinearLayout center = new LinearLayout(host);
            center.setOrientation(1);
            center.setGravity(17);
            FrameLayout photo = new FrameLayout(host);
            photo.setTag("vc-splash-photo");
            // foto sem moldura: nenhum fundo/caixa atras dela; sem
            // foto, so a inicial sobre o vidro fosco tingido
            photo.setBackground(null);
            photo.setClipToOutline(true);
            photo.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(),
                            view.getHeight(), host.dp(28));
                }
            });
            String nome = store.profileName == null ? ""
                    : store.profileName.trim();
            TextView initial = host.text(nome.isEmpty() ? "?"
                    : nome.substring(0, 1).toUpperCase(Locale.ROOT),
                    64.0f, Ui.TEXT, true);
            initial.setGravity(17);
            photo.addView(initial, new FrameLayout.LayoutParams(-1, -1));
            ImageView photoImg = new ImageView(host);
            photoImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.addView(photoImg, new FrameLayout.LayoutParams(-1, -1));
            // entrada: foto de perfil comum, parada, sem mascote
            // nem animacao
            if (store.hasProfilePhoto()) {
            // foto atual do perfil, lida na hora: trocou no perfil,
            // a tela de início acompanha na próxima abertura
                android.graphics.Bitmap bmp = ImageUtil.decodeSampled(
                        store.profilePhotoFile(), 384);
                if (bmp != null) {
                    photoImg.setImageBitmap(bmp);
                    initial.setVisibility(8);
                }
            }
            LinearLayout.LayoutParams photoLp =
                    new LinearLayout.LayoutParams(host.dp(168), host.dp(168));
            photoLp.gravity = 17;
            center.addView(photo, photoLp);
    
            TextView appName = host.text("VICTOR CRIA", 15.0f, Ui.TEXT_DIM, true);
            appName.setGravity(17);
            appName.setLetterSpacing(0.18f);
            appName.setPadding(0, host.dp(20), 0, 0);
            center.addView(appName);
    
            TextView userName = host.text(nome.isEmpty() ? "Seu nome" : nome,
                    24.0f, Ui.TEXT, true);
            userName.setGravity(17);
            userName.setPadding(0, host.dp(6), 0, 0);
            center.addView(userName);
    
            FrameLayout.LayoutParams centerLp =
                    new FrameLayout.LayoutParams(-1, -2);
            centerLp.gravity = 17;
            splash.addView(center, centerLp);
    
            LinearLayout bottom = new LinearLayout(host);
            bottom.setOrientation(1);
            bottom.setGravity(17);
            Button startBtn = host.bigButton("Iniciar", true);
            startBtn.setTag("vc-splash-start");
            // Iniciar sem moldura: sem caixa/fundo de destaque, so
            // o texto solto sobre o fundo desfocado (ripple ao tocar)
            startBtn.setBackground(UiChrome.iconOnlyBg());
            startBtn.setElevation(0f);
            startBtn.setTextSize(20.0f);
            startBtn.setTextColor(ColorUtil.contrastText(Ui.BG));
            LinearLayout.LayoutParams btnLp =
                    new LinearLayout.LayoutParams(host.dp(200), host.dp(56));
            btnLp.gravity = 17;
            bottom.addView(startBtn, btnLp);
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "EEEE, d 'de' MMMM \u2022 HH:mm", new Locale("pt", "BR"));
            TextView dateText = host.text(fmt.format(new java.util.Date()),
                    12.0f, Ui.TEXT_DIM, false);
            dateText.setGravity(17);
            dateText.setPadding(0, host.dp(14), 0, 0);
            bottom.addView(dateText);
            FrameLayout.LayoutParams bottomLp =
                    new FrameLayout.LayoutParams(-1, -2);
            bottomLp.gravity = android.view.Gravity.BOTTOM
                    | android.view.Gravity.CENTER_HORIZONTAL;
            bottomLp.bottomMargin = host.dp(36);
            splash.addView(bottom, bottomLp);
    
            root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
            splash.bringToFront();
            final boolean[] dismissed = {false};
            // fundo = menu atual já montado atrás da splash opaca;
            // espera o render inicial e captura depois do layout
            // dele, sem piscar o app antes do Iniciar
            splash.post(() -> scheduleBackdrop(host, splash, dismissed,
                    0, true));
            // capa/foto do menu decodificam fora da UI: recaptura
            // atrás da splash quando entrarem, fundo sempre atual
            splash.postDelayed(() -> {
                if (!dismissed[0]) {
                    scheduleBackdrop(host, splash, dismissed, 0, false);
                }
            }, Motion.delay(550L));
            splash.postDelayed(() -> {
                if (!dismissed[0]) {
                    scheduleBackdrop(host, splash, dismissed, 0, false);
                }
            }, Motion.delay(1500L));
            Runnable dismiss = () -> {
                if (dismissed[0]) return;
                dismissed[0] = true;
                host.splashShowing = false;
                // durante o fade de saída a tela de início não engole
                // toques nem foco: o app atrás já recebe a interação
                splash.setClickable(false);
                splash.setFocusable(false);
                splash.setFocusableInTouchMode(false);
                startBtn.setClickable(false);
                // depois do Iniciar, sempre a tela de navegação —
                // a mesma já montada atrás, que o fundo desfocou
                host.openHomeMenuOnce();
                if (host.mainMenuOverlay != null) {
                    host.mainMenuOverlay.setImportantForAccessibility(
                            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
                }
                if (host.afterSplash != null) {
                    Runnable r = host.afterSplash; host.afterSplash = null;
                    host.mainHandler.postDelayed(r, Motion.delay(450L));
                }
                // saída da abertura na transição escolhida,
                // revelando o menu já assentado atrás
                TransitionAnim.applyExit(host, splash, -1, false, () -> {
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent()).removeView(splash);
                    }
                    if (host.splashView == splash) {
                        host.splashView = null;
                        host.splashBackdropView = null;
                        host.splashVeil = null;
                    }
                });
            };
            // o app só inicia ao tocar em Iniciar
            startBtn.setOnClickListener(v -> dismiss.run());
        } catch (Exception ignored) {
            // excecao no meio da montagem nao deixa a splash
            // clicavel presa na tela nem a flag assentada vazando
            host.menuSettledOnce = false;
            if (host.splashView != null
                    && host.splashView.getParent() instanceof ViewGroup) {
                ((ViewGroup) host.splashView.getParent())
                        .removeView(host.splashView);
            }
            host.splashShowing = false;
            host.splashView = null;
            host.splashBackdropView = null;
            host.splashVeil = null;
            if (host.mainMenuOverlay != null) {
                host.mainMenuOverlay.setImportantForAccessibility(
                        View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            }
            if (host.afterSplash != null) {
                Runnable r = host.afterSplash; host.afterSplash = null; r.run();
            }
        }
    }

    /** Recaptura o fundo após girar/redimensionar com a splash na
     *  tela: menu atual remontado atrás dela, fundo novo no lugar. */
    static void refreshBackdrop(MainActivity host) {
        FrameLayout splash = host.splashView;
        if (!host.splashShowing || splash == null
                || splash.getParent() == null) {
            return;
        }
        scheduleBackdrop(host, splash, new boolean[]{false}, 0, false);
    }

    private static void scheduleBackdrop(MainActivity host,
                                         FrameLayout splash,
                                         boolean[] dismissed,
                                         int attempt,
                                         boolean animateIn) {
        if (dismissed[0] || !host.splashShowing
                || host.splashView != splash) {
            return;
        }
        // menu vigente atrás da splash opaca, assentado: é ele que
        // o fundo mostra desfocado e que o Iniciar revela
        host.prepareHomeMenuBehindSplash();
        android.view.ViewTreeObserver observer =
                host.root == null ? null : host.root.getViewTreeObserver();
        if (observer != null && observer.isAlive()) {
            final boolean[] captured = {false};
            android.view.ViewTreeObserver.OnGlobalLayoutListener listener =
                    new android.view.ViewTreeObserver
                            .OnGlobalLayoutListener() {
                        @Override public void onGlobalLayout() {
                            if (captured[0]) return;
                            captured[0] = true;
                            android.view.ViewTreeObserver current =
                                    host.root == null ? null
                                            : host.root.getViewTreeObserver();
                            if (current != null && current.isAlive()) {
                                current.removeOnGlobalLayoutListener(this);
                            }
                            captureBackdrop(host, splash, dismissed,
                                    attempt, animateIn);
                        }
                    };
            observer.addOnGlobalLayoutListener(listener);
            // recaptura sem mudança de layout (capa/foto entrou):
            // prazo curto atrás da splash, sem ficar esperando
            splash.postDelayed(() -> {
                if (captured[0]) return;
                captured[0] = true;
                android.view.ViewTreeObserver current =
                        host.root == null ? null
                                : host.root.getViewTreeObserver();
                if (current != null && current.isAlive()) {
                    current.removeOnGlobalLayoutListener(listener);
                }
                captureBackdrop(host, splash, dismissed, attempt,
                        animateIn);
            }, Motion.delay(140L));
        } else {
            splash.post(() -> captureBackdrop(host, splash, dismissed,
                    attempt, animateIn));
        }
    }

    private static void captureBackdrop(MainActivity host,
                                        FrameLayout splash,
                                        boolean[] dismissed,
                                        int attempt,
                                        boolean animateIn) {
        if (dismissed[0] || !host.splashShowing
                || host.splashView != splash) {
            return;
        }
        android.graphics.Bitmap backdrop = host.captureSplashBackdrop();
        if (backdrop == null) {
            // layout ainda não assentou: tenta de novo atrás da
            // splash opaca, sem mostrar o app antes do Iniciar
            if (attempt < 12) {
                splash.postDelayed(() -> scheduleBackdrop(host, splash,
                        dismissed, attempt + 1, animateIn),
                        Motion.delay(60L));
            }
            return;
        }
        BlurUtil.boxBlur(backdrop, 5);
        ImageView backdropView = host.splashBackdropView;
        if (backdropView == null || backdropView.getParent() != splash) {
            backdropView = new ImageView(host);
            backdropView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            backdropView.setAlpha(animateIn
                    && TransitionAnim.enabled(host) ? 0f : 1f);
            splash.addView(backdropView, 0,
                    new FrameLayout.LayoutParams(-1, -1));
            host.splashBackdropView = backdropView;
        }
        android.graphics.drawable.Drawable old =
                backdropView.getDrawable();
        backdropView.setImageBitmap(backdrop);
        if (old instanceof android.graphics.drawable.BitmapDrawable) {
            android.graphics.Bitmap oldBmp =
                    ((android.graphics.drawable.BitmapDrawable) old)
                            .getBitmap();
            if (oldBmp != null && oldBmp != backdrop
                    && !oldBmp.isRecycled()) {
                oldBmp.recycle();
            }
        }
        // mesma coisa do cabecalho/menu: veu na cor media da
        // imagem de fundo desfocada atras, transparencia real
        int avg = BlurUtil.averageColor(backdrop, Ui.BG);
        int tint = FrostedGlass.tintFor(avg, Ui.BG);
        View veil = host.splashVeil;
        if (veil == null || veil.getParent() != splash) {
            veil = new View(host);
            veil.setAlpha(animateIn
                && TransitionAnim.enabled(host) ? 0f : 1f);
            splash.addView(veil, 1, new FrameLayout.LayoutParams(-1, -1));
            host.splashVeil = veil;
        }
        veil.setBackgroundColor(FrostedGlass.withAlpha(tint,
                FrostedGlass.SPLASH_VEIL_ALPHA));
        // texto legivel sobre o vidro tingido, sem moldura
        View start = splash.findViewWithTag("vc-splash-start");
        if (start instanceof Button) {
            ((Button) start).setTextColor(
                    ColorUtil.contrastText(tint));
        }
        View photoBox = splash.findViewWithTag("vc-splash-photo");
        if (photoBox instanceof FrameLayout
                && ((FrameLayout) photoBox).getChildCount() > 0) {
            View initialView = ((FrameLayout) photoBox).getChildAt(0);
            if (initialView instanceof TextView) {
                ((TextView) initialView).setTextColor(
                        ColorUtil.contrastText(tint));
            }
        }
        if (animateIn && TransitionAnim.enabled(host)) {
            backdropView.animate().cancel();
            backdropView.animate().alpha(1f)
                    .setDuration(Motion.duration(Motion.TAB_BASE_MS))
                    .setInterpolator(MotionCurves.OUT).start();
            veil.animate().cancel();
            veil.animate().alpha(1f).setDuration(Motion.duration(Motion.TAB_BASE_MS))
                    .setInterpolator(MotionCurves.OUT).start();
        } else {
            backdropView.setAlpha(1f);
            veil.setAlpha(1f);
        }
    }
}
