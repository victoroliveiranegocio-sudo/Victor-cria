package com.victor.victorcria;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Cartão do mascote de pausas: cabeçalho com imagem/GIF e balão,
 *  botão, animação ociosa (ciclos finitos, depois descansa),
 *  entrada/saída deslizando, tremida e posicionamento. Extraído da
 *  MainActivity sem mudar comportamento. */
final class MascotCard {
    private MascotCard() { }

    static Button button(MainActivity host, String str, boolean z, final Runnable runnable) {
        Button bigButton = host.bigButton(str, z);
        bigButton.setTextSize(14.0f);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda291
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        return bigButton;
    }

    static LinearLayout header(MainActivity host, String str, String str2) {
        return header(host, str, str2, R.drawable.mascot);
    }

    static LinearLayout header(MainActivity host, String str, String str2, int i) {
        return headerEmotion(host, str, str2, emotionForDrawable(i), 0);
    }

    private static String emotionForDrawable(int i) {
        if (i == R.drawable.mascot_angry) return MascotEmotions.BRAVO;
        if (i == R.drawable.mascot_annoyed) return MascotEmotions.IMPACIENTE;
        if (i == R.drawable.mascot_worried) return MascotEmotions.CHAMANDO;
        return MascotEmotions.FELIZ;
    }

    /**
     * Cabeçalho com a emoção pedida: GIF do pacote instalado se
     * houver, senão o GIF gerado do mascote atual (mesmo personagem
     * em todas as emoções, fundo transparente), senão a imagem
     * estática de sempre. stage acelera a animação (paciência).
     */
    static LinearLayout headerEmotion(MainActivity host, String str,
                                      String str2, String emotion,
                                      int stage) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        int mh = host.isLandscape() ? 118 : 148;
        GifView gv = emotionGif(host, emotion);
        if (gv != null) {
            gv.setSpeed(MascotEmotions.speedForStage(stage));
            gv.setLayoutParams(new LinearLayout.LayoutParams(
                    host.dp(Math.round(mh * 0.9f)), host.dp(mh)));
            host.mascotCardImage = null;
            linearLayout.addView(gv);
        } else {
            ImageView mascotImageView = imageView(host, mh);
            host.mascotCardImage = mascotImageView;
            linearLayout.addView(mascotImageView);
        }
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(host.roundedBg(Ui.SURFACE_ALT, 16));
        linearLayout2.setPadding(host.dp(14), host.dp(12), host.dp(14), host.dp(12));
        linearLayout2.addView(host.text(str, 18.0f, Ui.TEXT, true));
        TextView text = host.text(str2, 14.0f, Ui.TEXT, false);
        text.setPadding(0, host.dp(MainActivity.TAB_PROFILE), 0, 0);
        linearLayout2.addView(text);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return linearLayout;
    }

    static ImageView imageView(MainActivity host, int i) {
        return imageView(host, i, R.drawable.mascot);
    }

    static ImageView imageView(MainActivity host, int i, int i2) {
        ImageView imageView = new ImageView(host);
        imageView.setImageResource(i2);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(host.dp(Math.round(i * 0.72f)), host.dp(i)));
        return imageView;
    }

    static void animateEntrance(MainActivity host, LinearLayout linearLayout) {
        stopIdle(host);
        host.mascotExiting = false;
        int i = host.store.breakLastEntrySide == 0 ? 1 : 0;
        host.currentMascotSide = i;
        host.store.breakLastEntrySide = i;
        host.store.save();
        if (host.animationsReduced() || host.mascotView == null) {
            return;
        }
        float width = (host.currentMascotSide == 0 ? -1.0f : 1.0f) * ((host.root.getWidth() * 0.75f) + host.dp(80));
        host.mascotView.setAlpha(0.0f);
        host.mascotView.setTranslationX(width);
        host.mascotView.setTranslationY(host.dp(44));
        host.mascotView.setRotation(host.currentMascotSide == 0 ? -3.0f : 3.0f);
        host.mascotView.animate().alpha(1.0f).translationX(0.0f).translationY(0.0f).rotation(0.0f).setDuration(Motion.duration(Motion.TAB_BASE_MS)).setInterpolator(MotionCurves.POP).start();
        if (linearLayout == null || linearLayout.getChildCount() < 2) {
            return;
        }
        View childAt = linearLayout.getChildAt(0);
        View childAt2 = linearLayout.getChildAt(1);
        childAt2.setScaleX(0.82f);
        childAt2.setScaleY(0.82f);
        childAt2.setAlpha(0.0f);
        childAt2.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setStartDelay(Motion.delay(100L)).setDuration(Motion.duration(Motion.TAB_SOFT_BASE_MS)).setInterpolator(MotionCurves.POP_STRONG).start();
        startIdle(host, childAt);
    }

    static void hide(MainActivity host) {
        host.mascotShowing = false;
        stopIdle(host);
        FrameLayout frameLayout = host.mascotView;
        if (frameLayout == null || frameLayout.getVisibility() != 0) {
            return;
        }
        if (!host.animationsReduced() && !host.mascotExiting) {
            host.mascotExiting = true;
            float width = (host.currentMascotSide == 0 ? -1.0f : 1.0f) * ((host.root.getWidth() * 0.75f) + host.dp(80));
            host.mascotView.animate().cancel();
            host.mascotView.animate().translationX(width).translationY(host.dp(36)).alpha(0.0f).setDuration(Motion.duration(Motion.TAB_SOFT_BASE_MS)).setInterpolator(MotionCurves.STANDARD).withEndAction(() -> {
                    host.mascotExiting = false;
                    host.mascotView.setVisibility(8);
                    host.mascotView.setTranslationX(0.0f);
                    host.mascotView.setTranslationY(0.0f);
                    host.mascotView.setAlpha(1.0f);
                }).start();
            return;
        }
        host.mascotExiting = false;
        host.mascotView.animate().cancel();
        host.mascotView.setTranslationX(0.0f);
        host.mascotView.setTranslationY(0.0f);
        host.mascotView.setAlpha(1.0f);
        host.mascotView.setVisibility(8);
    }

    static void position(MainActivity host) {
        FrameLayout frameLayout;
        if (host.mascotView == null || (frameLayout = host.root) == null) {
            return;
        }
        if (frameLayout.getWidth() == 0) {
            host.root.post(() -> position(host));
            return;
        }
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) host.mascotView.getLayoutParams();
        layoutParams.width = Math.min(host.dp(host.isLandscape() ? 560 : 460), host.root.getWidth() - host.dp(16));
        layoutParams.height = -2;
        layoutParams.gravity = 81;
        layoutParams.bottomMargin = host.dp(host.isLandscape() ? 64 : 84);
        host.mascotView.setLayoutParams(layoutParams);
    }

    static void shake(MainActivity host, int i, final Runnable runnable) {
        FrameLayout frameLayout;
        if (host.animationsReduced() || (frameLayout = host.mascotView) == null || frameLayout.getVisibility() != 0) {
            runnable.run();
            return;
        }
        float dp = host.dp((i * 5) + 5);
        float f = -dp;
        ObjectAnimator ofFloat = ObjectAnimator.ofFloat(host.mascotView, "translationX", 0.0f, f, dp, f * 0.7f, dp * 0.7f, f * 0.35f, 0.0f);
        ofFloat.setDuration(Motion.duration((i * 90L) + 340L));
        ofFloat.setInterpolator(MotionCurves.STANDARD);
        ofFloat.addListener(new AnimatorListenerAdapter() { // from class: com.victor.victorcria.MainActivity.16
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                runnable.run();
            }
        });
        ofFloat.start();
    }

    static void startIdle(MainActivity host, View view) {
        stopIdle(host);
        if (host.animationsReduced() || view == null) {
            return;
        }
        ObjectAnimator ofFloat = ObjectAnimator.ofFloat(view, "translationY", 0.0f, -host.dp(7), 0.0f);
        ofFloat.setDuration(Motion.duration(2125L));
        ofFloat.setRepeatCount(5);
        ofFloat.setInterpolator(MotionCurves.STANDARD);
        ObjectAnimator ofFloat2 = ObjectAnimator.ofFloat(view, "rotation", -1.6f, 1.6f, -1.6f);
        ofFloat2.setDuration(Motion.duration(2875L));
        ofFloat2.setRepeatCount(4);
        ofFloat2.setInterpolator(MotionCurves.STANDARD);
        AnimatorSet animatorSet = new AnimatorSet();
        host.mascotIdleAnimator = animatorSet;
        animatorSet.playTogether(ofFloat, ofFloat2);
        host.mascotIdleAnimator.setStartDelay(Motion.delay(600L));
        host.mascotIdleAnimator.start();
    }

    static void stopIdle(MainActivity host) {
        AnimatorSet animatorSet = host.mascotIdleAnimator;
        if (animatorSet != null) {
            animatorSet.cancel();
            host.mascotIdleAnimator = null;
        }
    }

    /** GIF da emoção: pacote instalado > gerado do mascote atual. */
    static GifView emotionGif(MainActivity host, String emotion) {
        if (!MascotEmotions.isEmotion(emotion)) {
            emotion = MascotEmotions.FELIZ;
        }
        java.io.File packFile = InstalledMascotPacks.emotionFile(
                host, host.store.mascotPackId, emotion);
        if (packFile != null) {
            GifView gv = new GifView(host, packFile);
            if (gv.hasMovie()) return gv;
        }
        String who = host.isPatoncio() ? "patoncio" : "xereka";
        GifView gv = new GifView(host,
                "mascotes/" + who + "/" + emotion + ".gif");
        return gv.hasMovie() ? gv : null;
    }
}
