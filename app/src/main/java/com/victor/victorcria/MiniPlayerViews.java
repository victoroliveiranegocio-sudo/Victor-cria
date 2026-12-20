package com.victor.victorcria;

import android.content.ComponentName;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Mini player de música: construção da view (expandido + pílula),
 *  botões, play/pause/pular (sessão de mídia ou tecla de mídia) e
 *  checagem do acesso de ouvinte de notificações. Extraído da
 *  MainActivity sem mudar comportamento. */
final class MiniPlayerViews {
    private MiniPlayerViews() { }

    static void applyCollapsed(MainActivity host) {
        if (host.miniPlayerExpanded == null) {
            return;
        }
        Store store = host.store;
        boolean z = store != null && store.miniPlayerCollapsed;
        host.miniPlayerExpanded.setVisibility(z ? 8 : 0);
        host.miniPlayerPill.setVisibility(z ? 0 : 8);
    }

    static void build(MainActivity host) {
        FrameLayout frameLayout = new FrameLayout(host);
        host.miniPlayerView = frameLayout;
        frameLayout.setVisibility(8);
        host.miniPlayerView.setElevation(host.dp(10));
        LinearLayout linearLayout = new LinearLayout(host);
        host.miniPlayerExpanded = linearLayout;
        linearLayout.setOrientation(1);
        host.miniPlayerExpanded.setBackground(host.glassGradient(Ui.SURFACE, 24, 242));
        host.miniPlayerExpanded.setPadding(host.dp(8), host.dp(MainActivity.TAB_PROFILE), host.dp(8), host.dp(MainActivity.TAB_LESSONS));
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        ImageView imageView = new ImageView(host);
        host.miniPlayerCover = imageView;
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        host.miniPlayerCover.setBackground(host.roundedBg(Ui.SURFACE_ALT, 10));
        linearLayout3.addView(host.miniPlayerCover, new LinearLayout.LayoutParams(host.dp(44), host.dp(44)));
        LinearLayout linearLayout4 = new LinearLayout(host);
        linearLayout4.setOrientation(1);
        linearLayout4.setPadding(host.dp(10), 0, host.dp(MainActivity.TAB_PROFILE), 0);
        TextView text = host.text("", 14.0f, Ui.TEXT, true);
        host.miniPlayerTitle = text;
        text.setSingleLine(true);
        host.miniPlayerTitle.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout4.addView(host.miniPlayerTitle);
        TextView text2 = host.text("", 12.0f, Ui.TEXT_DIM, false);
        host.miniPlayerArtist = text2;
        text2.setSingleLine(true);
        host.miniPlayerArtist.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout4.addView(host.miniPlayerArtist);
        linearLayout3.addView(linearLayout4, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout3.setOnTouchListener(new MiniPlayerDragListener(host, false));
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button miniPlayerButton = button(host, "⏮");
        host.miniPlayerPrev = miniPlayerButton;
        miniPlayerButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda302
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m39lambda$buildMiniPlayer$285$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(host.miniPlayerPrev, new LinearLayout.LayoutParams(host.touchDp(44), host.touchDp(44)));
        Button miniPlayerButton2 = button(host, "⏸");
        host.miniPlayerPlayPause = miniPlayerButton2;
        miniPlayerButton2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda303
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m40lambda$buildMiniPlayer$286$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(host.dp(48), host.dp(48));
        layoutParams.leftMargin = host.dp(MainActivity.TAB_LESSONS);
        linearLayout2.addView(host.miniPlayerPlayPause, layoutParams);
        Button miniPlayerButton3 = button(host, "⏭");
        host.miniPlayerNext = miniPlayerButton3;
        miniPlayerButton3.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda304
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m41lambda$buildMiniPlayer$287$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(host.touchDp(44), host.touchDp(44));
        layoutParams2.leftMargin = host.dp(MainActivity.TAB_LESSONS);
        linearLayout2.addView(host.miniPlayerNext, layoutParams2);
        Button miniPlayerButton4 = button(host, "▾");
        miniPlayerButton4.setTextSize(14.0f);
        miniPlayerButton4.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda305
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m42lambda$buildMiniPlayer$288$comvictorvictorcriaMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(host.touchDp(36), host.touchDp(44));
        layoutParams3.leftMargin = host.dp(2);
        linearLayout2.addView(miniPlayerButton4, layoutParams3);
        Button miniPlayerButton5 = button(host, "✕");
        miniPlayerButton5.setTextSize(13.0f);
        miniPlayerButton5.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda306
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m43lambda$buildMiniPlayer$289$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout2.addView(miniPlayerButton5, new LinearLayout.LayoutParams(host.touchDp(36), host.touchDp(44)));
        host.miniPlayerExpanded.addView(linearLayout2);
        LinearLayout linearLayout5 = new LinearLayout(host);
        linearLayout5.setOrientation(0);
        linearLayout5.setGravity(16);
        SeekBar seekBar = new SeekBar(host);
        host.miniPlayerSeek = seekBar;
        seekBar.setMax(1000);
        seekBar.setContentDescription(host.accessibilityOn() ? "Posição da música" : null);
        host.miniPlayerSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.victor.victorcria.MainActivity.17
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i, boolean z) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
                host.miniPlayerSeeking = true;
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
                host.miniPlayerSeeking = false;
                if (host.mediaController == null || host.miniPlayerFallback) {
                    return;
                }
                MediaMetadata metadata = host.mediaController.getMetadata();
                long j = metadata == null ? 0L : metadata.getLong("android.media.metadata.DURATION");
                if (j > 0) {
                    host.mediaController.getTransportControls().seekTo((j * seekBar2.getProgress()) / 1000);
                }
            }
        });
        linearLayout5.addView(host.miniPlayerSeek, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView text3 = host.text("", 11.0f, Ui.TEXT_DIM, false);
        host.miniPlayerTime = text3;
        text3.setPadding(host.dp(MainActivity.TAB_PROFILE), 0, host.dp(2), 0);
        linearLayout5.addView(host.miniPlayerTime);
        host.miniPlayerExpanded.addView(linearLayout5);
        host.miniPlayerView.addView(host.miniPlayerExpanded, new FrameLayout.LayoutParams(-1, -2));
        TextView text4 = host.text("♪", 20.0f, Ui.TEXT, true);
        host.miniPlayerPill = text4;
        text4.setGravity(17);
        host.miniPlayerPill.setBackground(host.glassGradient(Ui.SURFACE, 26, 242));
        host.miniPlayerPill.setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(10));
        host.miniPlayerPill.setOnTouchListener(new MiniPlayerDragListener(host, true));
        host.miniPlayerView.addView(host.miniPlayerPill, new FrameLayout.LayoutParams(-2, -2));
        host.root.addView(host.miniPlayerView, new FrameLayout.LayoutParams(-2, -2, 8388659));
        applyCollapsed(host);
    }

    static Button button(MainActivity host, String str) {
        Button button = host.chip(str, false);
        host.applyAppIcon(button, str, 28, Ui.SURFACE); // glifo solto sobre a pílula, sem caixa própria
        button.setTextSize(17.0f);
        button.setAllCaps(false);
        button.setTextColor(Ui.TEXT);
        button.setBackground(UiChrome.iconOnlyBg());
        button.setElevation(0);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        return button;
    }

    static void playPause(MainActivity host) {
        MediaController mediaController;
        if (host.miniPlayerFallback || (mediaController = host.mediaController) == null) {
            dispatchMediaKey(host, 85);
            return;
        }
        PlaybackState playbackState = mediaController.getPlaybackState();
        if (playbackState != null && playbackState.getState() == 3) {
            host.mediaController.getTransportControls().pause();
        } else {
            host.mediaController.getTransportControls().play();
        }
        host.mainHandler.postDelayed(new MainActivity$$ExternalSyntheticLambda88(host), 350L);
    }

    static void skip(MainActivity host, boolean z) {
        MediaController mediaController;
        if (host.miniPlayerFallback || (mediaController = host.mediaController) == null) {
            dispatchMediaKey(host, z ? 87 : 88);
            return;
        }
        if (z) {
            mediaController.getTransportControls().skipToNext();
        } else {
            mediaController.getTransportControls().skipToPrevious();
        }
        host.mainHandler.postDelayed(new MainActivity$$ExternalSyntheticLambda88(host), 450L);
    }

    static void dispatchMediaKey(MainActivity host, int i) {
        AudioManager audioManager = (AudioManager) host.getSystemService("audio");
        if (audioManager == null) {
            return;
        }
        audioManager.dispatchMediaKeyEvent(new KeyEvent(0, i));
        audioManager.dispatchMediaKeyEvent(new KeyEvent(1, i));
    }

    static boolean hasNotificationListenerAccess(MainActivity host) {
        String string = null;
        try {
            string = Settings.Secure.getString(host.getContentResolver(), "enabled_notification_listeners");
        } catch (Exception unused) {
        }
        if (string == null) {
            return false;
        }
        ComponentName componentName = new ComponentName(host, (Class<?>) MediaListenerService.class);
        for (String str : string.split(":")) {
            if (componentName.equals(ComponentName.unflattenFromString(str))) {
                return true;
            }
        }
        return false;
    }
}
