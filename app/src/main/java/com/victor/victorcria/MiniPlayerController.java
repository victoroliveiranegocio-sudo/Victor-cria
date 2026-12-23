package com.victor.victorcria;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;

/** Mini player: sessão de mídia ativa, atualização de título/capa/
 *  progresso, posição arrastável persistida e monitoramento (para
 *  no onPause — segundo plano rigoroso). Extraído da MainActivity
 *  sem mudar comportamento. */
final class MiniPlayerController {
    private MiniPlayerController() { }

    static void attach(MainActivity host, MediaController mediaController) {
        MediaController mediaController2 = host.mediaController;
        if (mediaController2 == mediaController) {
            return;
        }
        if (mediaController2 != null) {
            try {
                mediaController2.unregisterCallback(host.mediaCallback);
            } catch (Exception unused) {
            }
        }
        host.mediaController = mediaController;
        if (mediaController != null) {
            try {
                mediaController.registerCallback(host.mediaCallback, host.mainHandler);
            } catch (Exception unused2) {
            }
        }
    }

    static void persistPosition(MainActivity host) {
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) host.miniPlayerView.getLayoutParams();
        int max = Math.max(1, host.root.getWidth() - host.miniPlayerView.getWidth());
        int max2 = Math.max(1, host.root.getHeight() - host.miniPlayerView.getHeight());
        host.store.miniPlayerPosX = MathUtil.clampFloat((float) layoutParams.leftMargin / max);
        host.store.miniPlayerPosY = MathUtil.clampFloat((float) layoutParams.topMargin / max2);
        host.store.save();
    }

    static MediaController pickActiveSession(MainActivity host) {
        MediaSessionManager mediaSessionManager = host.mediaSessionManager;
        MediaController mediaController = null;
        if (mediaSessionManager == null) {
            return null;
        }
        try {
            int i = -1;
            for (MediaController mediaController2 : mediaSessionManager.getActiveSessions(new ComponentName(host, (Class<?>) MediaListenerService.class))) {
                if (!host.getPackageName().equals(mediaController2.getPackageName())) {
                    PlaybackState playbackState = mediaController2.getPlaybackState();
                    int state = playbackState == null ? 0 : playbackState.getState();
                    if (state != 1 && state != 0 && state != 7) {
                        int i2 = state == 3 ? 100 : state == MainActivity.TAB_PROFILE ? 80 : 40;
                        MediaMetadata metadata = mediaController2.getMetadata();
                        if (metadata != null && metadata.getString("android.media.metadata.TITLE") != null) {
                            i2 += 10;
                        }
                        if (i2 > i) {
                            mediaController = mediaController2;
                            i = i2;
                        }
                    }
                }
            }
        } catch (Exception unused) {
        }
        return mediaController;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void position(MainActivity host) {
        FrameLayout frameLayout;
        if (host.miniPlayerView == null || (frameLayout = host.root) == null) {
            return;
        }
        if (frameLayout.getWidth() == 0 || host.root.getHeight() == 0) {
            host.root.post(new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    position(host);
                }
            });
            return;
        }
        int dp = host.store.miniPlayerCollapsed ? host.dp(64) : Math.min(host.dp(430), host.root.getWidth() - host.dp(16));
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) host.miniPlayerView.getLayoutParams();
        layoutParams.width = dp;
        layoutParams.height = -2;
        layoutParams.gravity = 8388659;
        host.miniPlayerView.setLayoutParams(layoutParams);
        host.miniPlayerView.measure(View.MeasureSpec.makeMeasureSpec(dp, 1073741824), View.MeasureSpec.makeMeasureSpec(0, 0));
        int measuredHeight = host.miniPlayerView.getMeasuredHeight();
        int max = Math.max(0, host.root.getWidth() - dp);
        int max2 = Math.max(0, host.root.getHeight() - measuredHeight);
        int round = Math.round(MathUtil.clampFloat(host.store.miniPlayerPosX < 0.0f ? 0.5f : host.store.miniPlayerPosX) * max);
        int max3 = host.store.miniPlayerPosY < 0.0f ? Math.max(host.dp(8), max2 - host.dp(92)) : Math.round(MathUtil.clampFloat(host.store.miniPlayerPosY) * max2);
        layoutParams.leftMargin = MathUtil.clampInt(round, 0, max);
        layoutParams.topMargin = MathUtil.clampInt(max3, 0, max2);
        host.miniPlayerView.setLayoutParams(layoutParams);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void refresh(MainActivity host) {
        if (!host.appForeground) return; // refresh atrasado não ressuscita em 2º plano
        Store store;
        if (host.miniPlayerView == null || (store = host.store) == null) {
            return;
        }
        if (!store.miniPlayerEnabled) {
            host.miniPlayerPlaying = false;
            hide(host);
            attach(host, null);
            return;
        }
        boolean hasNotificationListenerAccess = MiniPlayerViews.hasNotificationListenerAccess(host);
        if (hasNotificationListenerAccess && !host.mediaMonitoring) {
            startMonitoring(host);
        }
        MediaController pickActiveSession = hasNotificationListenerAccess ? pickActiveSession(host) : null;
        attach(host, pickActiveSession);
        if (pickActiveSession == null) {
            AudioManager audioManager = (AudioManager) host.getSystemService("audio");
            boolean z = audioManager != null && audioManager.isMusicActive();
            host.miniPlayerPlaying = z && !hasNotificationListenerAccess;
            if (hasNotificationListenerAccess || !z) {
                host.miniPlayerFallback = false;
                host.miniPlayerTrackKey = "";
                if ("fallback".equals(host.miniPlayerDismissedKey)) {
                    host.miniPlayerDismissedKey = "";
                }
                hide(host);
                return;
            }
            host.miniPlayerFallback = true;
            host.miniPlayerTrackKey = "fallback";
            if ("fallback".equals(host.miniPlayerDismissedKey)) {
                hide(host);
                return;
            }
            host.miniPlayerCover.setImageBitmap(null);
            host.miniPlayerTitle.setText("Música tocando");
            host.miniPlayerArtist.setText("Controles rápidos · conceda o acesso no Perfil para ver título e capa");
            host.applyAppIcon(host.miniPlayerPlayPause, "⏸", 24);
            host.miniPlayerPrev.setEnabled(true);
            host.miniPlayerPrev.setAlpha(1.0f);
            host.miniPlayerNext.setEnabled(true);
            host.miniPlayerNext.setAlpha(1.0f);
            host.miniPlayerSeek.setVisibility(8);
            host.miniPlayerTime.setVisibility(8);
            show(host);
            return;
        }
        host.miniPlayerFallback = false;
        MediaMetadata metadata = pickActiveSession.getMetadata();
        PlaybackState playbackState = pickActiveSession.getPlaybackState();
        String string = metadata == null ? null : metadata.getString("android.media.metadata.TITLE");
        if (string == null || string.trim().isEmpty()) {
            string = metadata == null ? null : metadata.getString("android.media.metadata.DISPLAY_TITLE");
        }
        String string2 = metadata == null ? null : metadata.getString("android.media.metadata.ARTIST");
        if (string2 == null || string2.trim().isEmpty()) {
            string2 = metadata == null ? null : metadata.getString("android.media.metadata.ALBUM_ARTIST");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(pickActiveSession.getPackageName());
        sb.append("|");
        sb.append(string == null ? "" : string);
        sb.append("|");
        sb.append(string2 == null ? "" : string2);
        String sb2 = sb.toString();
        if (!sb2.equals(host.miniPlayerTrackKey)) {
            host.miniPlayerTrackKey = sb2;
            Bitmap bitmap = metadata != null ? metadata.getBitmap("android.media.metadata.ALBUM_ART") : null;
            if (bitmap == null && metadata != null) {
                bitmap = metadata.getBitmap("android.media.metadata.ART");
            }
            if (bitmap == null && metadata != null) {
                bitmap = metadata.getBitmap("android.media.metadata.DISPLAY_ICON");
            }
            host.miniPlayerCover.setImageBitmap(bitmap);
        }
        if (sb2.equals(host.miniPlayerDismissedKey)) {
            hide(host);
            return;
        }
        host.miniPlayerTitle.setText((string == null || string.trim().isEmpty()) ? "Tocando agora" : string.trim());
        host.miniPlayerArtist.setText(string2 != null ? string2.trim() : "");
        boolean z2 = playbackState != null && playbackState.getState() == 3;
        host.miniPlayerPlaying = z2;
        host.applyAppIcon(host.miniPlayerPlayPause, z2 ? "⏸" : "▶", 24);
        long actions = playbackState == null ? 0L : playbackState.getActions();
        host.miniPlayerPrev.setEnabled((16 & actions) != 0);
        Button button = host.miniPlayerPrev;
        button.setAlpha(button.isEnabled() ? 1.0f : 0.4f);
        host.miniPlayerNext.setEnabled((32 & actions) != 0);
        Button button2 = host.miniPlayerNext;
        button2.setAlpha(button2.isEnabled() ? 1.0f : 0.4f);
        long j = metadata == null ? 0L : metadata.getLong("android.media.metadata.DURATION");
        boolean z3 = j > 0 && (actions & 256) != 0;
        host.miniPlayerSeek.setVisibility(j > 0 ? 0 : 8);
        host.miniPlayerTime.setVisibility(j > 0 ? 0 : 8);
        host.miniPlayerSeek.setEnabled(z3);
        if (j > 0 && playbackState != null) {
            long position = playbackState.getPosition();
            if (z2 && playbackState.getLastPositionUpdateTime() > 0) {
                position += (long) ((SystemClock.elapsedRealtime() - playbackState.getLastPositionUpdateTime()) * playbackState.getPlaybackSpeed());
            }
            long max = Math.max(0L, Math.min(position, j));
            if (!host.miniPlayerSeeking) {
                host.miniPlayerSeek.setProgress((int) ((1000 * max) / j));
            }
            host.miniPlayerTime.setText(FormatUtil.formatTrackTime(max) + " / " + FormatUtil.formatTrackTime(j));
        }
        show(host);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static void setCollapsed(MainActivity host, boolean z) {
        host.store.miniPlayerCollapsed = z;
        host.store.save();
        MiniPlayerViews.applyCollapsed(host);
        position(host);
    }

    static void show(MainActivity host) {
        boolean z = host.miniPlayerView.getVisibility() != 0;
        if (host.miniPlayerHiding) {
            // show durante a saida: cancela a saida e assenta,
            // senao o endAction escondia o player recem-mostrado
            TransitionAnim.cancelPending(host.miniPlayerView);
            TransitionAnim.reset(host.miniPlayerView);
            z = false;
        }
        host.miniPlayerHiding = false;
        host.miniPlayerView.setVisibility(0);
        MiniPlayerViews.applyCollapsed(host);
        if (z) {
            position(host);
            TransitionAnim.applyEnter(host, host.miniPlayerView,
                    1, true);
        }
    }

    /** Some na transição escolhida, sem o refresh periódico
     *  reiniciar a saída a cada chamada. */
    static void hide(MainActivity host) {
        if (host.miniPlayerView == null
                || host.miniPlayerView.getVisibility() != 0
                || host.miniPlayerHiding) {
            return;
        }
        host.miniPlayerHiding = true;
        TransitionAnim.applyExit(host, host.miniPlayerView,
                -1, true, () -> {
                    host.miniPlayerHiding = false;
                    host.miniPlayerView.setVisibility(8);
                    TransitionAnim.reset(host.miniPlayerView);
                });
    }

    static void startMonitoring(MainActivity host) {
        if (!host.appForeground) return;
        if (host.mediaSessionManager == null) {
            host.mediaSessionManager = (MediaSessionManager) host.getSystemService("media_session");
        }
        host.mainHandler.removeCallbacks(host.miniPlayerTicker);
        host.mainHandler.post(host.miniPlayerTicker);
        if (host.mediaSessionManager == null || host.mediaMonitoring || !MiniPlayerViews.hasNotificationListenerAccess(host)) {
            return;
        }
        try {
            host.mediaSessionManager.addOnActiveSessionsChangedListener(host.sessionsListener, new ComponentName(host, (Class<?>) MediaListenerService.class), host.mainHandler);
            host.mediaMonitoring = true;
        } catch (Exception unused) {
            host.mediaMonitoring = false;
        }
    }

    static void stopMonitoring(MainActivity host) {
        host.mainHandler.removeCallbacks(host.miniPlayerTicker);
        MediaSessionManager mediaSessionManager = host.mediaSessionManager;
        if (mediaSessionManager != null && host.mediaMonitoring) {
            try {
                mediaSessionManager.removeOnActiveSessionsChangedListener(host.sessionsListener);
            } catch (Exception unused) {
            }
            host.mediaMonitoring = false;
        }
        attach(host, null);
    }
}
