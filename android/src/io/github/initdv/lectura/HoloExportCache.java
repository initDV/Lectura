package io.github.initdv.lectura;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import java.util.Locale;

/**
 * Hologramme de l’export, rafraîchi seulement une image sur {@link #EVERY} de la vidéo. Entre deux rafraîchissements, la
 * dernière image rendue est réutilisée. L’image entière garde sa cadence ; seul l’hologramme se rafraîchit moins souvent.
 * N = 2 est le choix validé par les mesures d’émulateur (run 49191240906) : plus de 30 % d’images de plus que sans cache.
 *
 * Le rendu de la WebView se fait sur le fil d’interface, dans le même appel que la scène. Trois images tournent : une
 * image déjà posée dans un enregistrement n’est jamais réécrite tant que l’encodeur peut la lire.
 */
final class HoloExportCache {
    /** Un rafraîchissement de l’hologramme toutes les EVERY images (N validé). */
    static final int EVERY = 2;
    private static final int RING = 3;
    private static final double ALPHA = 0.25;

    private final HoloView view;
    private final int width, height;
    private final Bitmap[] ring = new Bitmap[RING];
    private int nextSlot, shownSlot = -1;
    private long frame;
    private boolean dirty = true;
    private int every = EVERY;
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

    /** Expérience seulement : impose N au lieu de la valeur validée (0 = valeur validée, {@link #EVERY}). */
    void fixEvery(int n) { fixedEvery = Math.max(0, n); }

    /**
     * Dessine l’hologramme dans {@code c} à {@code (x, y)}, mis à l’échelle par {@code scale}. {@code slotMs} : durée
     * d’une image de l’export. Appelé sur le fil d’interface, dans l’enregistrement de la scène.
     */
    /** Diagnostic : images dessinées alors que la page de l’hologramme n’était pas encore affichée. */
    int waitingDraws() { return waiting; }
    private int waiting;

    void draw(Canvas c, float x, float y, float scale, double slotMs) {
        this.slotMs = slotMs;
        frames++;
        // La page n’est pas encore affichée (chargement ou redimensionnement) : ni ancien dessin, ni dessin vide.
        if (!view.pageReady()) {
            waiting++;
            frame++;
            thisFrameHoloMs = 0;
            return;
        }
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
        every = fixedEvery > 0 ? fixedEvery : EVERY;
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
