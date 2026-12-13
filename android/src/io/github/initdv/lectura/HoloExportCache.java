package io.github.initdv.lectura;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import java.util.Locale;

/**
 * Hologramme de l’export, rafraîchi seulement toutes les N images de la vidéo. Entre deux rafraîchissements, la
 * dernière image rendue est réutilisée. N vient du coût mesuré du rafraîchissement et de la scène
 * ({@link FrameCadence#holoEvery}) : l’image entière garde sa cadence, et seul l’hologramme se rafraîchit moins souvent.
 *
 * Le rendu de la WebView se fait sur le fil d’interface, dans le même appel que la scène. Trois images tournent : une
 * image déjà posée dans un enregistrement n’est jamais réécrite tant que l’encodeur peut la lire.
 */
final class HoloExportCache {
    private static final int RING = 3;
    private static final double ALPHA = 0.25;

    private final HoloView view;
    private final int width, height;
    private final Bitmap[] ring = new Bitmap[RING];
    private int nextSlot, shownSlot = -1;
    private long frame;
    private boolean dirty = true;
    private int every = 1;
    private int fixedEvery;
    private double holoMs = -1, sceneMs = -1, slotMs = 1000.0 / 30;
    private double thisFrameHoloMs;
    private int refreshes, frames;

    HoloExportCache(HoloView view, int width, int height) {
        this.view = view;
        this.width = width;
        this.height = height;
    }

    HoloView view() { return view; }
    int width() { return width; }
    int height() { return height; }

    /** Nouvel hologramme affiché (ou effacé) : le prochain tour le rend à nouveau. */
    void invalidate() { dirty = true; }

    /** Expérience seulement : impose N au lieu de la décision automatique (0 = automatique). */
    void fixEvery(int n) { fixedEvery = Math.max(0, n); }

    /**
     * Dessine l’hologramme dans {@code c} à {@code (x, y)}, mis à l’échelle par {@code scale}. {@code slotMs} : durée
     * d’une image de l’export. Appelé sur le fil d’interface, dans l’enregistrement de la scène.
     */
    void draw(Canvas c, float x, float y, float scale, double slotMs) {
        this.slotMs = slotMs;
        frames++;
        boolean refresh = dirty || shownSlot < 0 || frame % every == 0;
        frame++;
        if (refresh) {
            int slot = nextSlot;
            nextSlot = (nextSlot + 1) % RING;
            if (ring[slot] == null) ring[slot] = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Bitmap target = ring[slot];
            target.eraseColor(Color.TRANSPARENT);
            Canvas own = new Canvas(target);
            long t0 = System.nanoTime();
            view.draw(own);
            double ms = (System.nanoTime() - t0) / 1e6;
            shownSlot = slot;
            dirty = false;
            refreshes++;
            thisFrameHoloMs = ms;
            holoMs = holoMs < 0 ? ms : holoMs + ALPHA * (ms - holoMs);
            decide();
        } else {
            thisFrameHoloMs = 0;
        }
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
        c.drawBitmap(ring[shownSlot], 0, 0, null);
        c.restore();
    }

    /**
     * Fin d’une image de la scène : {@code totalMs} est la durée complète de son enregistrement. La part de la scène
     * est ce qui reste sans le rafraîchissement de l’hologramme.
     */
    void frameDone(double totalMs) {
        double scene = Math.max(0, totalMs - thisFrameHoloMs);
        sceneMs = sceneMs < 0 ? scene : sceneMs + ALPHA * (scene - sceneMs);
        decide();
    }

    private void decide() {
        if (fixedEvery > 0) {
            every = fixedEvery;
            return;
        }
        every = FrameCadence.holoEvery(holoMs, sceneMs < 0 ? 0 : sceneMs, slotMs);
    }

    /** Images d’hologramme par seconde à la cadence de l’export, pour le diagnostic. */
    double refreshRate() {
        return 1000.0 / slotMs / every;
    }

    /** Résumé pour le diagnostic et les mesures. */
    String summary() {
        if (refreshes == 0) return "hologramme : aucun rafraîchissement";
        boolean fits = holoMs >= 0 && FrameCadence.holoFits(holoMs, sceneMs < 0 ? 0 : sceneMs, slotMs, every);
        return String.format(Locale.ROOT,
            "hologramme : une image sur %d (%.1f i/s), rafraîchissement %.1f ms, scène %.1f ms, %d rafraîchissements sur %d images%s",
            every, refreshRate(), holoMs, sceneMs < 0 ? 0 : sceneMs, refreshes, frames, fits ? "" : " · budget non tenu");
    }

    /** Durée du dernier rafraîchissement (ms), négative avant le premier. */
    double lastRefreshMs() { return thisFrameHoloMs; }

    int refreshes() { return refreshes; }
    int every() { return every; }
}
