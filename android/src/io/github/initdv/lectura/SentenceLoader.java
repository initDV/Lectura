package io.github.initdv.lectura;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Chargement des phrases en mémoire : une tuile par phrase. Chaque tuile s’allume quand sa phrase est prête,
 * la phrase en cours pulse et un reflet balaie la grille. Sans animation, les tuiles restent fixes.
 */
final class SentenceLoader extends View {
    private static final int MAX_TILES = 80, COLUMNS = 10;
    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float tile, gap;
    private int done, total;
    private float phase;
    private ValueAnimator animator;

    SentenceLoader(Context context, Ui ui, boolean animate) {
        super(context);
        this.ui = ui;
        tile = ui.f(14);
        gap = ui.f(5);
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

    void progress(long n, long count) {
        total = (int) Math.max(0, Math.min(count, Integer.MAX_VALUE));
        done = (int) Math.max(0, Math.min(n, total));
        invalidate();
    }

    private int tiles() { return Math.max(1, Math.min(total, MAX_TILES)); }

    private int columns() { return Math.min(COLUMNS, tiles()); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int rows = (tiles() + columns() - 1) / columns();
        int height = Math.round(rows * tile + Math.max(0, rows - 1) * gap);
        setMeasuredDimension(width, height);
    }

    @Override protected void onDraw(Canvas canvas) {
        int count = tiles(), cols = columns();
        int lit = total == 0 ? 0 : Math.round(done * count / (float) total);
        float pulse = (float) (0.55 + 0.45 * Math.abs(Math.sin(phase * Math.PI)));
        float sweep = phase * (cols + 2) - 1;
        float rowStep = tile + gap, colStep = tile + gap;
        // Centrer la grille quand elle est plus courte que la largeur disponible.
        float left = Math.max(0, (getWidth() - (cols * tile + (cols - 1) * gap)) / 2f);
        for (int i = 0; i < count; i++) {
            int row = i / cols, col = i % cols;
            float x = left + col * colStep, y = row * rowStep;
            box.set(x, y, x + tile, y + tile);
            float radius = ui.f(4);
            if (i < lit) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(ui.accent);
                paint.setAlpha(255);
            } else if (i == lit && lit < count) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(ui.accent);
                paint.setAlpha(Math.round(255 * pulse));
            } else {
                paint.setStyle(Paint.Style.FILL);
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
