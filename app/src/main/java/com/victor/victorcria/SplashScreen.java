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
 *  Iniciar sobre o app desfocado. O app só entra ao tocar em
 *  Iniciar. Extraída da MainActivity na refatoração. */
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
            photo.setBackground(host.roundedBg(Ui.SURFACE_ALT, 28));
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
            // foto atual do perfil, lida na hora: trocou no perfil,
            // a tela de início acompanha na próxima abertura
            if (store.hasProfilePhoto()) {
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
            splash.post(() -> {
                android.graphics.Bitmap backdrop = host.captureBlurredBackdrop();
                if (backdrop == null) return;
                BlurUtil.boxBlur(backdrop, 5);
                ImageView backdropView = new ImageView(host);
                backdropView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                backdropView.setImageBitmap(backdrop);
                backdropView.setAlpha(0f);
                splash.addView(backdropView, 0,
                        new FrameLayout.LayoutParams(-1, -1));
                View veil = new View(host);
                veil.setBackgroundColor(0x59000000);
                veil.setAlpha(0f);
                splash.addView(veil, 1, new FrameLayout.LayoutParams(-1, -1));
                backdropView.animate().alpha(1f).setDuration(Motion.duration(350L))
                        .setInterpolator(MotionCurves.OUT).start();
                veil.animate().alpha(1f).setDuration(Motion.duration(350L))
                        .setInterpolator(MotionCurves.OUT).start();
            });
    
            final boolean[] dismissed = {false};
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
                // depois do Iniciar, sempre a tela de navegação
                host.openHomeMenuOnce();
                if (host.afterSplash != null) {
                    Runnable r = host.afterSplash; host.afterSplash = null;
                    host.mainHandler.postDelayed(r, Motion.delay(450L));
                }
                splash.animate().alpha(0f).setDuration(Motion.duration(400L))
                        .setInterpolator(MotionCurves.STANDARD)
                        .withEndAction(() -> {
                            if (splash.getParent() instanceof ViewGroup) {
                                ((ViewGroup) splash.getParent()).removeView(splash);
                            }
                        }).start();
            };
            // o app só inicia ao tocar em Iniciar
            startBtn.setOnClickListener(v -> dismiss.run());
        } catch (Exception ignored) {
            host.splashShowing = false;
            if (host.afterSplash != null) {
                Runnable r = host.afterSplash; host.afterSplash = null; r.run();
            }
        }
    }
}
