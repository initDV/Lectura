package io.github.initdv.lectura;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Chargement des phrases en mémoire : une tuile par phrase, sans plafond. Chaque tuile s’allume quand sa
 * phrase est prête, la phrase en cours pulse et un reflet balaie la grille. Les tuiles se resserrent
 * quand il y en a beaucoup, pour que la grille reste dans l’écran. Sans animation, les tuiles restent fixes.
 */
final class SentenceLoader extends View {
    private static final int MIN_COLUMNS = 10, MAX_ROWS = 16;
    private static final float MAX_HEIGHT_DP = 240f, TILE_DP = 14f, GAP_DP = 5f;
    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private int done, total;
    private int cols = 1, rows = 1;
    private float tile, gap;
    private float phase;
    private ValueAnimator animator;

    SentenceLoader(Context context, Ui ui, boolean animate) {
        super(context);
        this.ui = ui;
        if (animate) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(1400);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
    }

    /** n phrases prêtes sur count : le nombre de tuiles est exactement count. */
    void progress(long n, long count) {
        total = (int) Math.max(0, Math.min(count, Integer.MAX_VALUE));
        done = (int) Math.max(0, Math.min(n, total));
        // Le nombre de tuiles change avec le total : il faut recalculer la hauteur, pas seulement redessiner.
        requestLayout();
        invalidate();
    }

    private int count() { return Math.max(1, total); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int count = count();
        cols = Math.min(count, Math.max(MIN_COLUMNS, (count + MAX_ROWS - 1) / MAX_ROWS));
        rows = (count + cols - 1) / cols;
        float baseTile = ui.f(TILE_DP), baseGap = ui.f(GAP_DP);
        float byWidth = (width - (cols - 1) * baseGap) / cols;
        float byHeight = (ui.f(MAX_HEIGHT_DP) - (rows - 1) * baseGap) / rows;
        tile = Math.max(ui.f(3), Math.min(baseTile, Math.min(byWidth, byHeight)));
        gap = Math.min(baseGap, tile * 0.36f);
        setMeasuredDimension(width, Math.round(rows * tile + (rows - 1) * gap));
    }

    @Override protected void onDraw(Canvas canvas) {
        int count = count();
        int lit = Math.min(done, count);
        float pulse = (float) (0.55 + 0.45 * Math.abs(Math.sin(phase * Math.PI)));
        float sweep = phase * (cols + 2) - 1;
        float step = tile + gap;
        float radius = tile * 0.28f;
        // Centrer la grille quand elle est plus courte que la largeur disponible.
        float left = Math.max(0, (getWidth() - (cols * tile + (cols - 1) * gap)) / 2f);
        for (int i = 0; i < count; i++) {
            int row = i / cols, col = i % cols;
            float x = left + col * step, y = row * step;
            box.set(x, y, x + tile, y + tile);
            paint.setStyle(Paint.Style.FILL);
            if (i < lit) {
                paint.setColor(ui.accent);
                paint.setAlpha(255);
            } else if (i == lit && lit < count) {
                paint.setColor(ui.accent);
                paint.setAlpha(Math.round(255 * pulse));
            } else {
                paint.setColor(ui.surface2);
                paint.setAlpha(255);
            }
            canvas.drawRoundRect(box, radius, radius, paint);
            // Reflet blanc qui traverse la grille colonne par colonne.
            float distance = Math.abs(col - sweep);
            if (animator != null && i >= lit && distance < 1f) {
                paint.setColor(ui.white);
                paint.setAlpha(Math.round(90 * (1f - distance)));
                canvas.drawRoundRect(box, radius, radius, paint);
            }
        }
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }
}
