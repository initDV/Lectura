package io.github.initdv.lectura;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * Ouverture de l’application : « Lectura » s’écrit lettre par lettre, un trait rouge s’étend dessous,
 * puis le voile se dissout. Touchez l’écran pour passer. Le studio se prépare derrière le voile.
 */
final class Intro {
    static final String TAG = "lectura-intro";
    private static final long STEP = 70, LETTER = 280, HOLD = 380, FADE = 320;

    private Intro() {}

    static void play(FrameLayout root, Ui ui, Runnable done) {
        FrameLayout layer = new FrameLayout(root.getContext());
        layer.setBackgroundColor(ui.bg);
        layer.setClickable(true);
        layer.setTag(TAG);
        layer.setElevation(ui.f(20));
        LinearLayout column = ui.col();
        column.setGravity(Gravity.CENTER);
        LinearLayout word = ui.row();
        word.setGravity(Gravity.CENTER);
        List<View> letters = new ArrayList<>();
        for (char c : "Lectura".toCharArray()) {
            TextView t = ui.text(String.valueOf(c), 44, ui.white, 800);
            t.setAlpha(0f);
            t.setTranslationY(ui.f(14));
            letters.add(t);
            word.addView(t);
        }
        View line = new View(root.getContext());
        line.setBackground(ui.shape(ui.accent, 99, 0, 0));
        line.setScaleX(0f);
        column.addView(word);
        column.addView(line, ui.lp(96, 3));
        layer.addView(column, ui.fp(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(layer, ui.fp(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.TOP));

        List<android.animation.Animator> running = new ArrayList<>();
        long writeEnd = 0;
        for (int i = 0; i < letters.size(); i++) {
            View t = letters.get(i);
            long delay = i * STEP;
            ObjectAnimator fade = ObjectAnimator.ofFloat(t, View.ALPHA, 0f, 1f);
            fade.setStartDelay(delay);
            fade.setDuration(LETTER);
            fade.setInterpolator(new DecelerateInterpolator());
            ObjectAnimator rise = ObjectAnimator.ofFloat(t, View.TRANSLATION_Y, ui.f(14), 0f);
            rise.setStartDelay(delay);
            rise.setDuration(LETTER);
            rise.setInterpolator(new DecelerateInterpolator());
            running.add(fade);
            running.add(rise);
            writeEnd = Math.max(writeEnd, delay + LETTER);
        }
        ObjectAnimator sweep = ObjectAnimator.ofFloat(line, View.SCALE_X, 0f, 1f);
        sweep.setStartDelay(writeEnd - 80);
        sweep.setDuration(480);
        sweep.setInterpolator(new AccelerateDecelerateInterpolator());
        running.add(sweep);

        ValueAnimator fadeOut = ValueAnimator.ofFloat(1f, 0f);
        fadeOut.setStartDelay(writeEnd + 480 + HOLD);
        fadeOut.setDuration(FADE);
        fadeOut.addUpdateListener(a -> layer.setAlpha((float) a.getAnimatedValue()));
        running.add(fadeOut);

        final boolean[] finished = {false};
        Runnable finish = () -> {
            if (finished[0]) return;
            finished[0] = true;
            for (android.animation.Animator a : running) a.cancel();
            if (layer.getParent() instanceof FrameLayout) ((FrameLayout) layer.getParent()).removeView(layer);
            done.run();
        };
        fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) { finish.run(); }
        });
        layer.setOnClickListener(v -> finish.run());
        for (android.animation.Animator a : running) a.start();
    }
}
